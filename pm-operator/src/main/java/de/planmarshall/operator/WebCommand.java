/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.entry.ListenerKind;
import de.planmarshall.api.entry.RuntimeEntryResource;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.operator.tui.Glyphs;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator web}: manages the web listener, pairing codes, QR rendering, and devices
 * (01-commands.adoc#commands, 03-web-server.adoc).
 */
@Command(name = "web", description = "Enables, pairs, or configures the runtime's web access.",
                    subcommands = {
                                        WebCommand.EnableCommand.class,
                                        WebCommand.DisableCommand.class,
                                        WebCommand.PairCommand.class,
                                        WebCommand.OpenCommand.class,
                                        WebCommand.QrCommand.class,
                                        WebCommand.DevicesCommand.class
                    })
@OperatorVerb
public final class WebCommand implements Callable<Integer> {

    /** The default port of the web listener ({@code machine-config.json}, {@code web.port}). */
    static final int DEFAULT_PORT = 7420;
    private static final String LOOPBACK_URL_PREFIX = "http://127.0.0.1:";
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final String LABEL = "label";
    private static final String STATUS = "status";
    private static final String INDEX = "index";
    private static final String LOOPBACK = "loopback";
    /** The network listener's state where the status cannot be read: never drawn as on. */
    private static final String LISTENER_UNKNOWN = "unknown";

    private static String localeFor(OperatorContext context) {
        return context.clientEnvironment().locale();
    }

    /**
     * Reads the network listener's state from the runtime status as its contract carries it: the
     * {@code listeners} array, or the legacy {@code web} object it is derived from
     * ({@link RuntimeEntryResource}). A status that cannot be read, or names no network listener,
     * is {@code unknown}, never drawn as on (paired-devices.adoc#listener-off).
     *
     * @param runtime the runtime client
     * @return {@code on}, {@code off}, or {@code unknown}
     */
    static String networkListenerState(RuntimeClient runtime) {
        try {
            var status = runtime.send(HttpRequest.get("/api/v1/status"));
            if (status.status() != 200) {
                return LISTENER_UNKNOWN;
            }
            return RuntimeEntryResource.fromJson(status.bodyText()).listeners().stream()
                                .filter(listener -> listener.listener() == ListenerKind.LAN)
                                .findFirst()
                                .map(listener -> listener.isOpen() ? "on" : "off")
                                .orElse(LISTENER_UNKNOWN);
        } catch (IOException _) {
            return LISTENER_UNKNOWN;
        }
    }

    @Spec
    CommandSpec spec = CommandSpec.create();

    WebCommand(OperatorContext context) {
        Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() {
        spec.commandLine().usage(spec.commandLine().getOut());
        return 0;
    }

    @Command(name = "enable", description = "Opens the web listener (loopback, or all interfaces with --lan).")
    @OperatorVerb
    static final class EnableCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--lan", description = "HTTPS on all interfaces.")
        boolean lan;

        @Option(names = "--port", paramLabel = "N", defaultValue = "" + DEFAULT_PORT,
                            description = "TCP port, default ${DEFAULT-VALUE}.")
        int port;

        EnableCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            int code = put(context, spec, true, lan, port);
            if (lan) {
                printLanDetails(context, spec, port);
            }
            return code;
        }
    }

    @Command(name = "disable", description = "Closes the web listener.")
    @OperatorVerb
    static final class DisableCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--port", paramLabel = "N", defaultValue = "" + DEFAULT_PORT,
                            description = "TCP port, default ${DEFAULT-VALUE}.")
        int port;

        DisableCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            return put(context, spec, false, false, port);
        }
    }

    @Command(name = "pair", description = "Issues a pairing code, its URL, and prints its QR code.")
    @OperatorVerb
    static final class PairCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--label", description = "Device label to record with pairing")
        @Nullable
        String label;

        PairCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var runtime = context.runtime(true);
            var body = new LinkedHashMap<String, Object>();
            if (label != null) body.put(LABEL, label);

            var response = runtime.send(HttpRequest.json("POST", "/api/v1/web/pairings", JsonTree.write(body)));
            var out = spec.commandLine().getOut();
            if (response.status() == 200 || response.status() == 201) {
                var json = JsonTree.asObject(JsonTree.parse(response.body()));
                // only the runtime issues a code: an answer without one is refused, never shown as a made-up code
                if (json == null || !(json.get("code") instanceof String issued) || issued.isBlank()) {
                    throw new IOException(MessageCatalogue.format(localeFor(context), "operator.entry.no_code",
                                        Map.of(STATUS, response.status())));
                }
                var code = issued;
                var url = json.get("url") instanceof String u && !u.isBlank()
                                    ? u
                                    : LOOPBACK_URL_PREFIX + DEFAULT_PORT + "/pair#code=" + code;
                var validUntil = LocalTime.now(context.clock()).plusMinutes(10).format(TIME_FORMATTER);

                var locale = localeFor(context);
                out.println(MessageCatalogue.format(locale, "operator.web.pair_code",
                                    Map.of("code", code, "time", validUntil)));
                out.println(MessageCatalogue.format(locale, "operator.web.pair_url", Map.of("url", url)) + "\n");
                var sideLines = List.of(url, MessageCatalogue.format(locale, "operator.web.code_valid_until",
                                    Map.of("code", code, "time", validUntil)));
                out.println(QrCodeRenderer.render(url, sideLines, Glyphs.asciiMode(
                                    context.clientEnvironment().buildEnvironment())));
                out.flush();
                return 0;
            }
            throw new OperatorRefusedException("web pair", response);
        }
    }

    @Command(name = "open", description = "Opens the web app in the local browser.")
    @OperatorVerb
    static final class OpenCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--pair", description = "Force new pairing code even if browser already paired")
        boolean pair;

        OpenCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var runtime = context.runtime(true);
            var status = StatusCommand.fetch(runtime);
            var port = EntryFlow.getWebPort(status);
            new EntryFlow(context).ensureLoopbackListener(runtime, port);

            String url = LOOPBACK_URL_PREFIX + port;
            if (pair) {
                var pairing = new EntryFlow(context).issuePairingCode(runtime, port);
                url = pairing.url();
            } else {
                var paired = new EntryFlow(context).findPairedBrowser(runtime);
                if (paired == null) {
                    var pairing = new EntryFlow(context).issuePairingCode(runtime, port);
                    url = pairing.url();
                }
            }

            var out = spec.commandLine().getOut();
            try {
                context.openBrowser(URI.create(url));
                out.println(MessageCatalogue.format(localeFor(context), "operator.web.browser_opened", Map.of("url", url)));
            } catch (IOException e) {
                var locale = localeFor(context);
                out.println(MessageCatalogue.format(locale, "operator.web.no_browser",
                                    Map.of("reason", TerminalSanitizer.sanitize(e.getMessage()))));
                out.println(MessageCatalogue.format(locale, "operator.web.open_manually", Map.of("url", url)));
            }
            out.flush();
            return 0;
        }
    }

    @Command(name = "qr", description = "Displays QR code for active web pairing.")
    @OperatorVerb
    static final class QrCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        QrCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var runtime = context.runtime(true);
            var status = StatusCommand.fetch(runtime);
            var port = EntryFlow.getWebPort(status);
            var pairing = new EntryFlow(context).issuePairingCode(runtime, port);
            var validUntil = LocalTime.now(context.clock()).plusMinutes(10).format(TIME_FORMATTER);
            var sideLines = List.of(pairing.url(), MessageCatalogue.format(localeFor(context),
                                "operator.web.code_valid_until", Map.of("code", pairing.code(), "time", validUntil)));
            var out = spec.commandLine().getOut();
            out.println(QrCodeRenderer.render(pairing.url(), sideLines,
                                Glyphs.asciiMode(context.clientEnvironment().buildEnvironment())));
            out.flush();
            return 0;
        }
    }

    @Command(name = "devices", description = "Lists, renames, or revokes paired devices.")
    @OperatorVerb
    static final class DevicesCommand implements Callable<Integer> {

        private static final String RENAME = "rename";

        private static final String REVOKE = "revoke";

        private static final String LISTENER_OFF = "listener-off";

        private static final String LISTENER_OFF_ALT = "listener_off";

        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", arity = "0..1", defaultValue = "list",
                            description = "Action: list, rename, revoke, listener-off")
        @Nullable
        String action;

        @Parameters(index = "1", arity = "0..1", description = "Device ID for rename or revoke")
        @Nullable
        String deviceId;

        @Parameters(index = "2", arity = "0..1", description = "New label for rename")
        @Nullable
        String newLabel;

        @Option(names = "--others", description = "Revoke all other paired devices")
        boolean others;

        @Option(names = "--all", description = "Revoke all paired devices")
        boolean all;

        @Option(names = {"-y", "--yes"}, description = "Confirm without prompting")
        boolean yes;

        @Option(names = {"-i", "--interactive"}, description = "Interactive mode")
        boolean interactive;

        DevicesCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            if (changesADevice() || interactive) {
                context.gate().verify();
            }
            var runtime = context.runtime(true);
            var out = spec.commandLine().getOut();
            // Every refusal of this verb goes to stderr, --interactive or not, the acts of the
            // dialogue after a listed set included: it runs as one shell command (03-dialogues.adoc).
            var failures = spec.commandLine().getErr();

            int code = 0;
            if (isRename()) {
                code = handleRename(runtime, out, failures);
            } else if (isRevoke()) {
                code = handleRevoke(runtime, out, failures);
            } else if (isListenerOff()) {
                code = handleListenerOff(runtime, out, failures);
            } else {
                code = handleList(runtime, out, failures);
            }
            out.flush();
            return code;
        }

        /**
         * @return {@code true} when the action renames, revokes, or closes the listener: the list
         *         itself is a read and runs without the operator checks
         */
        private boolean changesADevice() {
            return isRename() || isRevoke() || isListenerOff();
        }

        private boolean isRename() {
            return RENAME.equalsIgnoreCase(action);
        }

        private boolean isRevoke() {
            return REVOKE.equalsIgnoreCase(action) || others || all;
        }

        private boolean isListenerOff() {
            return LISTENER_OFF.equalsIgnoreCase(action) || LISTENER_OFF_ALT.equalsIgnoreCase(action);
        }

        private int handleRename(RuntimeClient runtime, PrintWriter out, PrintWriter failures) throws IOException {
            var locale = context.clientEnvironment().locale();
            if (deviceId == null || newLabel == null) {
                throw new CommandLine.ParameterException(spec.commandLine(),
                                    MessageCatalogue.format(locale, "operator.devices.rename_usage", Map.of()));
            }
            var cleanLabel = TerminalSanitizer.sanitizeLine(newLabel);
            var body = JsonTree.write(Map.of(LABEL, cleanLabel));
            var response = runtime.send(HttpRequest.json("PUT",
                                "/api/v1/web/devices/" + OperatorUrlUtil.encodePathSegment(deviceId), body));
            if (response.status() == 200 || response.status() == 204) {
                out.println(MessageCatalogue.format(locale, "operator.devices.renamed", Map.of(LABEL, cleanLabel)));
                return 0;
            }
            return refused(failures, locale, response);
        }

        private int handleRevoke(RuntimeClient runtime, PrintWriter out, PrintWriter failures) throws IOException {
            var locale = context.clientEnvironment().locale();
            if (!others && !all && deviceId == null) {
                throw new CommandLine.ParameterException(spec.commandLine(),
                                    MessageCatalogue.format(locale, "operator.devices.revoke_usage", Map.of()));
            }

            // Every revocation asks, since it cannot be undone; --yes answers it in a script
            // (08-transcripts-later.adoc#t-devices). The operator checks admit an interactive
            // terminal only, so the question can be asked.
            if (!yes && !confirm()) {
                return 0;
            }

            var scope = others ? "others" : "all";
            var path = deviceId != null
                                ? "/api/v1/web/devices/" + OperatorUrlUtil.encodePathSegment(deviceId)
                                : "/api/v1/web/devices?scope=" + scope;
            var response = runtime.send(new HttpRequest("DELETE", path, Map.of(), new byte[0]));
            if (response.status() == 200 || response.status() == 204) {
                printRevocation(out, locale, response.body());
                return 0;
            }
            return refused(failures, locale, response);
        }

        private void printRevocation(PrintWriter out, String locale, byte[] body) {
            String label = null;
            int revokedCount = 1;
            try {
                var json = JsonTree.asObject(JsonTree.parse(body));
                if (json != null) {
                    label = JsonTree.string(json, LABEL);
                    var count = JsonTree.integer(json, "revoked_count");
                    if (count != null && count > 0) {
                        revokedCount = count;
                    }
                }
            } catch (IOException _) {
                // a body-less 204 revokes the one entry named on the command line
            }
            if (deviceId != null && !all) {
                out.println(MessageCatalogue.format(locale, "operator.devices.revoked_this",
                                    Map.of(LABEL, TerminalSanitizer.sanitizeLine(label != null ? label : deviceId))));
            } else {
                out.println(MessageCatalogue.format(locale, "operator.devices.revoked_all",
                                    Map.of("count", revokedCount)));
            }
        }

        private int handleListenerOff(RuntimeClient runtime, PrintWriter out, PrintWriter failures) throws IOException {
            var locale = context.clientEnvironment().locale();
            // devices.listener-off closes the network listener alone (paired-devices.adoc#listener-off)
            var response = runtime.send(new HttpRequest("DELETE", "/api/v1/web/listeners/lan", Map.of(), new byte[0]));
            if (response.status() == 200 || response.status() == 204) {
                out.println(MessageCatalogue.format(locale, "operator.devices.listener_off_done", Map.of()));
                return 0;
            }
            return refused(failures, locale, response);
        }

        /**
         * Renders the refusal of a device act with its cause.
         *
         * @param failures the writer the verb's failures go to
         * @param locale   the operator's locale
         * @param response the refused answer
         * @return the exit code of a refusal
         */
        private static int refused(PrintWriter failures, String locale, HttpResponse response) {
            var refusal = new OperatorRefusedException("web devices", response);
            RefusalRenderer.render(failures, locale, refusal);
            return refusal.exitCode();
        }

        private int handleList(RuntimeClient runtime, PrintWriter out, PrintWriter failures) throws IOException {
            var locale = context.clientEnvironment().locale();
            var response = runtime.send(HttpRequest.get("/api/v1/web/devices"));
            if (response.status() != 200) {
                return refused(failures, locale, response);
            }

            renderDevices(response.body(), out, locale, networkListenerState(runtime), context.clock());
            if (interactive && context.isInteractiveTerminal()) {
                var parsed = JsonTree.parse(response.body());
                if (parsed instanceof List<?> list && !list.isEmpty()) {
                    return handleInteractive(runtime, out, failures, list);
                }
            }
            return 0;
        }

        private int handleInteractive(RuntimeClient runtime, PrintWriter out, PrintWriter failures, List<?> list) {
            var locale = context.clientEnvironment().locale();
            try (var lease = context.openTerminal()) {
                var reader = LineReaderBuilder.builder().terminal(lease.terminal()).build();
                var prompt = MessageCatalogue.format(locale, "operator.devices.act_prompt",
                                    Map.of("range", "1-" + list.size()))
                                    + MessageCatalogue.format(locale, "operator.devices.act_options",
                                    Map.of("others", MessageCatalogue.format(locale,
                                                                            "operator.devices.others", Map.of()),
                                                        LISTENER_OFF_ALT, MessageCatalogue.format(locale,
                                                                            "operator.devices.listener_off", Map.of()),
                                                        "leave", MessageCatalogue.format(locale,
                                                                            "operator.devices.leave", Map.of())));
                var line = reader.readLine(AsciiOutput.text(context, prompt));
                if (line != null) {
                    return processInteractiveChoice(runtime, out, failures, reader, list, line.trim());
                }
                return 0;
            }
            catch (EndOfFileException _) {
                // Ctrl+D at a device prompt leaves with 0, as `q`/`leave` and the revoke
                // confirmation already do: an end of input is not a failed act.
                return 0;
            }
            catch (UserInterruptException interrupt) {
                // Ctrl+C at the device prompt is the exit-code table's 130, never a swallowed read.
                throw interrupt;
            }
            catch (IOException _) {
                // The act did not run: say so on stderr and leave with the failure, never a silent 0.
                out.flush();
                failures.println(MessageCatalogue.format(locale, "operator.devices.act_failed", Map.of()));
                failures.flush();
                return PmOperator.EXIT_FAILURE;
            }
        }

        private int processInteractiveChoice(RuntimeClient runtime, PrintWriter out, PrintWriter failures,
                            LineReader reader, List<?> list, String choice) throws IOException {
            if ("q".equalsIgnoreCase(choice) || "leave".equalsIgnoreCase(choice) || choice.isEmpty()) {
                return 0;
            }
            if ("o".equalsIgnoreCase(choice)) {
                this.others = true;
                return handleRevoke(runtime, out, failures);
            }
            if ("n".equalsIgnoreCase(choice)) {
                return handleListenerOff(runtime, out, failures);
            }
            return processDeviceIndexChoice(runtime, out, failures, reader, list, choice);
        }

        private int processDeviceIndexChoice(RuntimeClient runtime, PrintWriter out, PrintWriter failures,
                            LineReader reader, List<?> list, String choice) throws IOException {
            var locale = context.clientEnvironment().locale();
            int num;
            try {
                num = Integer.parseInt(choice);
            } catch (NumberFormatException _) {
                return 0;
            }
            if (num < 1 || num > list.size()) {
                return 0;
            }
            var item = list.get(num - 1);
            var devInfo = extractDeviceInfo(item, num);
            out.println(MessageCatalogue.format(locale, "operator.devices.selected",
                                Map.of(INDEX, num, LABEL, devInfo.label())));
            out.flush();
            var actLine = reader.readLine(AsciiOutput.text(context,
                                MessageCatalogue.format(locale,
                                                    "operator.devices.rename_or_revoke_prompt", Map.of())));
            if (actLine == null) {
                return 0;
            }
            var act = actLine.trim();
            if ("r".equalsIgnoreCase(act) || RENAME.equalsIgnoreCase(act)) {
                var newLbl = reader.readLine(AsciiOutput.text(context,
                                    MessageCatalogue.format(locale, "operator.devices.label_input",
                                                        Map.of(LABEL, devInfo.label()))));
                if (newLbl != null && !newLbl.trim().isEmpty()) {
                    this.deviceId = devInfo.id();
                    this.newLabel = newLbl.trim();
                    return handleRename(runtime, out, failures);
                }
                return 0;
            }
            if ("x".equalsIgnoreCase(act) || REVOKE.equalsIgnoreCase(act)) {
                this.deviceId = devInfo.id();
                return handleRevoke(runtime, out, failures);
            }
            return 0;
        }

        private record DeviceInfo(String id, String label) {
        }

        private static DeviceInfo extractDeviceInfo(Object item, int fallbackIdx) {
            String label = "device " + fallbackIdx;
            String id = String.valueOf(fallbackIdx);
            if (item instanceof Map<?, ?> map) {
                var rawLabel = map.get(LABEL);
                if (rawLabel != null) {
                    label = TerminalSanitizer.sanitizeLine(rawLabel.toString());
                }
                var idObj = map.get("device_id");
                if (idObj != null) {
                    id = idObj.toString();
                }
            }
            return new DeviceInfo(id, label);
        }

        private static void renderDevices(byte[] body, PrintWriter out, String locale, String listenerState, Clock clock)
                            throws IOException {
            var parsed = JsonTree.parse(body);
            if (parsed instanceof List<?> list && !list.isEmpty()) {
                out.println(MessageCatalogue.format(locale, "devices.list.title", Map.of())
                                    + Glyphs.SEP
                                    + MessageCatalogue.format(locale, "devices.list.subtitle", Map.of()));
                int idx = 1;
                for (var item : list) {
                    printDevice(out, idx++, item, locale, clock);
                }
                out.println();
                out.println(MessageCatalogue.format(locale, "operator.devices.console_not_listed",
                                    Map.of("state", listenerState)));
            } else {
                out.println(MessageCatalogue.format(locale, "operator.devices.none", Map.of()));
            }
        }

        private static void printDevice(PrintWriter out, int idx, Object item, String locale, Clock clock) {
            if (item instanceof Map<?, ?> dev) {
                var rawLabel = dev.get(LABEL);
                var labelVal = rawLabel != null
                                    ? TerminalSanitizer.sanitizeLine(rawLabel.toString())
                                    : MessageCatalogue.format(locale, "operator.devices.unnamed", Map.of());
                var pairedFrom = dev.get("paired_from");
                var fromStr = MessageCatalogue.format(locale, "operator.devices.from_network", Map.of());
                if (LOOPBACK.equals(pairedFrom)) {
                    fromStr = LOOPBACK;
                } else if (pairedFrom != null) {
                    fromStr = TerminalSanitizer.sanitizeLine(pairedFrom.toString());
                }
                var pairedDate = formatPairedDate(dev.get("created_at"), locale, clock);
                var lastUsed = formatLastUsed(locale, dev.get("last_used_at"), clock);

                out.println(MessageCatalogue.format(locale, "operator.devices.row",
                                    Map.of(INDEX, idx, LABEL, labelVal, "date", pairedDate,
                                                        "from", fromStr, "last_used", lastUsed)));
            } else {
                out.println(MessageCatalogue.format(locale, "operator.devices.row_plain",
                                    Map.of(INDEX, idx, LABEL, TerminalSanitizer.sanitizeLine(String.valueOf(item)))));
            }
        }

        private static String formatPairedDate(@Nullable Object raw, String locale, Clock clock) {
            if (raw == null) {
                return MessageCatalogue.format(locale, "common.time.unknown", Map.of());
            }
            var s = raw.toString();
            try {
                var instant = Instant.parse(s);
                var german = locale.toLowerCase(Locale.ROOT).startsWith("de");
                return DateTimeFormatter.ofPattern(german ? "d. MMM" : "d MMM", german ? Locale.GERMAN : Locale.ENGLISH)
                                    .withZone(clock.getZone())
                                    .format(instant);
            } catch (DateTimeParseException _) {
                return s;
            }
        }

        static String formatLastUsed(String locale, @Nullable Object raw, Clock clock) {
            if (raw == null) {
                return MessageCatalogue.format(locale, "common.time.never", Map.of());
            }
            try {
                return Display.time(locale, Instant.parse(raw.toString()), clock);
            } catch (DateTimeParseException _) {
                return raw.toString();
            }
        }

        private boolean confirm() {
            try (var lease = context.openTerminal()) {
                var termOut = lease.terminal().writer();
                var reader = LineReaderBuilder.builder().terminal(lease.terminal()).build();
                var locale = context.clientEnvironment().locale();
                var prompt = AsciiOutput.text(context,
                                    MessageCatalogue.format(locale, "operator.devices.revoke_prompt", Map.of()));
                while (true) {
                    var answer = reader.readLine(prompt);
                    if (answer == null) {
                        return false;
                    }
                    var trimmed = answer.trim();
                    if (trimmed.isEmpty()) {
                        return true;
                    }
                    if ("b".equalsIgnoreCase(trimmed) || "back".equalsIgnoreCase(trimmed)) {
                        return false;
                    }
                    termOut.println(AsciiOutput.text(context,
                                        MessageCatalogue.format(locale, "operator.devices.revoke_help", Map.of())));
                    termOut.flush();
                }
            }
            catch (UserInterruptException interrupt) {
                // The interrupt must not confirm the destructive revoke.
                throw interrupt;
            }
            catch (IOException | EndOfFileException _) {
                // A read that failed or ran out of input cannot confirm; it leaves the way "b"
                // does, with 0.
                return false;
            }
        }
    }

    static int put(OperatorContext context, CommandSpec spec, boolean enabled, boolean lan, int port)
                        throws IOException {
        var body = new LinkedHashMap<String, Object>();
        body.put("enabled", enabled);
        body.put("lan", lan);
        body.put("port", port);
        var response = context.runtime(true).send(HttpRequest.json("PUT", "/api/v1/web", JsonTree.write(body)));
        if (response.status() != 200) {
            throw new OperatorRefusedException("web", response);
        }
        var out = spec.commandLine().getOut();
        out.println(MessageCatalogue.format(context.clientEnvironment().locale(), "operator.web.status_line",
                            Map.of("state", describe(context.clientEnvironment().locale(),
                                                JsonTree.asObject(JsonTree.parse(response.body()))))));
        out.flush();
        return 0;
    }

    /**
     * Reports the LAN listener's URL and certificate fingerprint after it was opened, so the
     * operator can compare the fingerprint with the browser's certificate details
     * (03-web-server.adoc#web-listener).
     *
     * @param context      the operator context
     * @param spec         the command spec, for its output
     * @param loopbackPort the loopback port that stays open beside the LAN listener
     */
    static void printLanDetails(OperatorContext context, CommandSpec spec, int loopbackPort) {
        var out = spec.commandLine().getOut();
        var locale = context.clientEnvironment().locale();
        try {
            var response = context.runtime(true).send(HttpRequest.get("/api/v1/status/connection"));
            if (response.status() != 200) {
                return;
            }
            var json = JsonTree.asObject(JsonTree.parse(response.body()));
            if (json == null) {
                return;
            }
            var lanUrl = JsonTree.string(json, "lan_url");
            if (lanUrl == null) {
                return;
            }
            out.println("  " + MessageCatalogue.format(locale, "entry.listener.lan_open", Map.of(
                                "url", lanUrl,
                                LOOPBACK, LOOPBACK_URL_PREFIX + loopbackPort)));
            var fingerprint = JsonTree.string(json, "lan_fingerprint");
            if (fingerprint != null) {
                out.println("  " + MessageCatalogue.format(locale, "entry.listener.fingerprint", Map.of())
                                    + "  " + fingerprint);
            }
            out.flush();
        } catch (IOException _) {
            // best-effort fingerprint report
        }
    }

    /**
     * @param web the {@code web} object of the status, may be {@code null}
     * @return a readable line
     */
    static String describe(@Nullable Map<String, Object> web) {
        return describe("en", web);
    }

    static String describe(String locale, @Nullable Map<String, Object> web) {
        if (web == null) {
            return MessageCatalogue.format(locale, "operator.web.state.empty", Map.of());
        }
        if (!Boolean.TRUE.equals(web.get("enabled"))) {
            return MessageCatalogue.format(locale, "operator.web.state.disabled", Map.of());
        }
        var mode = Boolean.TRUE.equals(web.get("lan")) ? "operator.web.mode.lan" : "operator.web.mode.loopback";
        var open = Boolean.TRUE.equals(web.get("open")) ? "operator.web.open.yes" : "operator.web.open.no";
        return MessageCatalogue.format(locale, "operator.web.state.enabled", Map.of(
                            "mode", MessageCatalogue.format(locale, mode, Map.of()),
                            "port", web.get("port"),
                            "open", MessageCatalogue.format(locale, open, Map.of())));
    }
}
