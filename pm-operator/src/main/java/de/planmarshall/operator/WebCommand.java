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
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.entry.ListenerKind;
import de.planmarshall.api.entry.PairingRequest;
import de.planmarshall.api.entry.PairingVerb;
import de.planmarshall.api.entry.RuntimeEntryResource;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.operator.dialogue.PromptKeys;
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
                                        WebCommand.OpenCommand.class,
                                        WebCommand.PairCommand.class,
                                        WebCommand.EnableCommand.class,
                                        WebCommand.DisableCommand.class,
                                        WebCommand.DevicesCommand.class,
                                        WebCommand.QrCommand.class
                    })
@OperatorVerb
public final class WebCommand implements Callable<Integer> {

    /** The default port of the web listener ({@code machine-config.json}, {@code web.port}). */
    static final int DEFAULT_PORT = 7420;

    private final OperatorContext context;
    private static final String LOOPBACK_URL_PREFIX = "http://127.0.0.1:";
    private static final String LABEL = "label";

    /** The blanks between two columns of a printed row. */
    private static final String COLUMN_GAP = "   ";
    private static final String INDEX = "index";
    private static final String LOOPBACK = "loopback";
    private static final String ENABLED = "enabled";
    private static final String POSITION = "position";
    private static final String COUNT = "count";
    private static final String ROW_PLAIN = "operator.devices.row_plain";
    private static final String PORT = "port";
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
        this.context = Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() {
        var out = spec.commandLine().getOut();
        // The list only: the address, the paired browser and the open code are the console's to show,
        // which holds the code, and a list starts no runtime.
        ConsoleWebVerbs.printCommands(context, out, spec.subcommands().keySet());
        out.flush();
        return 0;
    }

    @Command(name = "enable", description = "Opens the web listener (loopback, or all interfaces with --lan).")
    @OperatorVerb
    static final class EnableCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--lan", descriptionKey = "operator.web.option.lan", description = "HTTPS on all interfaces.")
        boolean lan;

        @Option(names = "--port", paramLabel = "N", defaultValue = "" + DEFAULT_PORT,
                            descriptionKey = "operator.web.option.port", description = "TCP port, default ${DEFAULT-VALUE}.")
        int port;

        @Option(names = {"-y", "--yes"}, descriptionKey = "operator.web.option.yes_lan",
                            description = "With --lan: opens the network listener without asking.")
        boolean yes;

        EnableCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            requirePort(context, spec, port);
            if (lan) {
                return new LanListenerOpening(context, spec, port).run(yes);
            }
            context.gate().verify();
            // The listener for the network is not named here: it is sent as it stands.
            var runtime = context.runtime(true);
            var web = put(context, spec, true, Boolean.TRUE.equals(WebAccess.read(runtime).lan()), port);
            var open = WebAccess.answered(web).openOrRead(runtime);
            if (!Boolean.TRUE.equals(open)) {
                return unproven(context, spec, open, "operator.web.not_open", Map.of());
            }
            var served = servedPort(web, port);
            return done(context, spec, "operator.entry.web_access", Map.of("url", LOOPBACK_URL_PREFIX + served));
        }
    }

    @Command(name = "disable", description = "Closes the web listener.")
    @OperatorVerb
    static final class DisableCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--port", paramLabel = "N", defaultValue = "" + DEFAULT_PORT,
                            descriptionKey = "operator.web.option.port", description = "TCP port, default ${DEFAULT-VALUE}.")
        int port;

        DisableCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            requirePort(context, spec, port);
            context.gate().verify();
            var web = put(context, spec, false, false, port);
            var open = WebAccess.answered(web).openOrRead(context.runtime(true));
            if (!Boolean.FALSE.equals(open)) {
                return unproven(context, spec, open, "operator.web.still_open",
                                    Map.of(PORT, String.valueOf(servedPort(web, port))));
            }
            return done(context, spec, "operator.web.closed", Map.of());
        }
    }

    @Command(name = "pair", description = "Issues a pairing code, its URL, and prints its QR code.")
    @OperatorVerb
    static final class PairCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--label", descriptionKey = "operator.web.option.label", description = "Device label to record with pairing")
        @Nullable
        String label;

        PairCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var runtime = context.runtime(true);
            var response = runtime.send(HttpRequest.json("POST", "/api/v1/web/pairings",
                                new PairingRequest(PairingVerb.PAIR, label).toJson()));
            var out = spec.commandLine().getOut();
            if (response.status() == 200 || response.status() == 201) {
                var json = JsonTree.asObject(JsonTree.parse(response.body()));
                // only the runtime issues a code: an answer without one is refused, never shown as a made-up code
                if (json == null || !(json.get("code") instanceof String issued) || issued.isBlank()) {
                    return contradicted(context, spec, "operator.web.no_code", Map.of());
                }
                var url = json.get("url") instanceof String u && !u.isBlank()
                                    ? u
                                    : LOOPBACK_URL_PREFIX + DEFAULT_PORT + "/pair#code=" + issued;
                // The validity is the runtime's: the time that follows from its answer, now.
                var pairing = EntryFlow.PairingCode.issued(issued, url,
                                    JsonTree.integer(json, "expires_in_seconds"), context.clock());
                context.pairingIssued(pairing);

                var locale = localeFor(context);
                var validUntil = pairing.validUntil(context.clock());
                var named = label != null && !label.isBlank()
                                    ? MessageCatalogue.format(locale, "operator.web.pair_code_for",
                                    Map.of(LABEL, TerminalSanitizer.sanitizeLine(label), "code", pairing.code(),
                                                        "time", validUntil))
                                    : MessageCatalogue.format(locale, "operator.web.pair_code",
                                    Map.of("code", pairing.code(), "time", validUntil));
                out.println(OperatorStyle.paintByLeadingGlyph(named, OperatorStyle.of(context)));
                if (refusedAddress(context, spec.commandLine().getErr(), pairing)) {
                    out.flush();
                    return PmOperator.EXIT_FAILURE;
                }
                // the code and the address as the record holds them: without the answer's control sequences
                out.println(MessageCatalogue.format(locale, "operator.web.pair_url", Map.of("url", pairing.url())));
                out.println();
                QrCodePrinter.print(context, out, pairing, List.of());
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

        @Option(names = "--pair", descriptionKey = "operator.web.option.pair",
                            description = "Force new pairing code even if browser already paired")
        boolean pair;

        @Option(names = {"-y", "--yes"}, descriptionKey = "operator.web.option.yes_open",
                            description = "Opens a closed listener and issues a pairing code without asking.")
        boolean yes;

        @Option(names = "--no-input", descriptionKey = "operator.web.option.no_input_open",
                            description = "Never ask; without --yes nothing is opened")
        boolean noInput;

        OpenCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var runtime = context.runtime(true);
            var status = StatusCommand.fetch(runtime);
            var port = EntryFlow.getWebPort(status);
            var out = spec.commandLine().getOut();
            var flow = new EntryFlow(context);
            // A closed listener pairs, as a browser of this machine that is not paired and --pair do
            // (01-cli-and-installer.adoc, web open).
            var before = WebAccess.of(status);
            var closed = !Boolean.TRUE.equals(before.open());
            var needsCode = pair || closed || flow.findPairedBrowser(runtime) == null;
            // Opening a closed listener or issuing a code asks when the verb runs as one shell command.
            if (needsCode && !yes && !context.isConsoleActive()) {
                if (noInput) {
                    out.println(MessageCatalogue.format(localeFor(context), "operator.common.needs_choice",
                                        Map.of("option", "--yes")));
                    out.flush();
                    return StartDialogue.EXIT_MISSING_INPUT;
                }
                if (!confirmed(out, closed)) {
                    nothingOpened(out);
                    return 0;
                }
            }
            if (closed) {
                // A listener the runtime does not open ends the verb with that refusal: a code for a
                // closed listener, and a browser opened on it, would say that it worked.
                var open = WebAccess.openLoopback(runtime, before, port);
                if (!Boolean.TRUE.equals(open)) {
                    return unproven(context, spec, open, "operator.web.not_open", Map.of());
                }
            }
            var url = needsCode ? flow.issuePairingCode(runtime, port, PairingVerb.OPEN).url() : LOOPBACK_URL_PREFIX + port;

            // The address is the runtime's text and goes to the program that opens the browser: only
            // a web address is handed over, a file or an option of that program never.
            var address = WebAddress.of(url);
            if (address.isEmpty()) {
                RefusalRenderer.local(spec.commandLine().getErr(), context, "operator.web.open_refused",
                                    Map.of("url", url));
                return PmOperator.EXIT_FAILURE;
            }
            try {
                context.openBrowser(address.get());
                out.println(OperatorStyle.done(MessageCatalogue.format(localeFor(context),
                                    "operator.web.browser_opened", Map.of("url", url)), OperatorStyle.of(context)));
            } catch (IOException e) {
                var locale = localeFor(context);
                out.println(MessageCatalogue.format(locale, "operator.web.no_browser",
                                    Map.of("reason", TerminalSanitizer.sanitize(e.getMessage()))));
                out.println(MessageCatalogue.format(locale, "operator.web.open_manually", Map.of("url", url)));
            }
            out.flush();
            return 0;
        }

        /**
         * Says what the verb is about to do and asks; {@code Enter} answers no, as it does at the
         * question of {@code web enable --lan}.
         *
         * @return whether the operator said yes
         */
        private boolean confirmed(PrintWriter out, boolean closed) throws IOException {
            var locale = localeFor(context);
            out.println(text(locale, closed ? "operator.web.open_ask.listener" : "operator.web.open_ask.code"));
            out.flush();
            try (var lease = context.openTerminal()) {
                var yesKey = text(locale, "operator.key.yes");
                var keys = PromptKeys.of(locale).lead(text(locale, "operator.web.open_ask.prompt"))
                                    .key(yesKey, text(locale, "operator.dialogue.yes"))
                                    .onEnter(text(locale, "operator.key.no"), text(locale, "operator.dialogue.no"));
                return yesKey.equals(StartPrompt.on(context, out, lease.terminal(), locale).askOnce(keys,
                                    "operator.dialogue.label.web_open", text(locale, "operator.dialogue.no_explanation")));
            } catch (StartPrompt.StartLeftException | IOException failure) {
                nothingOpened(out);
                throw failure;
            }
        }

        private void nothingOpened(PrintWriter out) {
            out.println("  " + text(localeFor(context), "operator.web.enable_lan.nothing_opened"));
            out.flush();
        }

        private static String text(String locale, String key) {
            return MessageCatalogue.format(locale, key, Map.of());
        }
    }

    /**
     * {@code web qr} in the shell. The QR code of the open code is the console's to show, which
     * holds the code; the runtime keeps only its digest, so the shell has nothing to show and
     * issues no code in its place, which would end the one another device is about to use. The verb
     * stays registered so that the console completes it, and answers in the shell with what to do
     * instead (01-commands.adoc, <em>In the console only</em>).
     */
    @Command(name = "qr", description = "In the console: the QR code of the open pairing code again.")
    static final class QrCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        QrCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() {
            RefusalRenderer.renderParts(spec.commandLine().getErr(), context, "operator.web.qr_shell", Map.of());
            return PmOperator.EXIT_FAILURE;
        }
    }

    @Command(name = "devices", description = "Lists, renames, or revokes paired devices.")
    @OperatorVerb
    static final class DevicesCommand implements Callable<Integer> {

        /** The action of the verb without one, as the annotation of the parameter names it. */
        private static final String LIST = "list";

        /**
         * The actions of the verb: a closed set, so that a mistyped one is never read as the list.
         * The word that is typed, the candidates of the completion, the list a refusal names and the
         * handler of each come from here and from the switch over it, which the compiler holds
         * complete.
         */
        private enum Action {
            LIST_DEVICES(LIST), RENAME("rename"), REVOKE("revoke"), LISTENER_OFF("listener-off");

            private final String word;

            Action(String word) {
                this.word = word;
            }

            /** @return the action that is typed with the word, or {@code null} for any other word */
            static @Nullable Action of(@Nullable String typed) {
                for (var action : values()) {
                    if (action.word.equals(typed)) {
                        return action;
                    }
                }
                return null;
            }

            /** @return the words of the actions, in their order */
            static List<String> words() {
                return Arrays.stream(values()).map(action -> action.word).toList();
            }
        }

        private static final String OPTION_OTHERS = "--others";

        private static final String OPTION_ALL = "--all";

        /** The actions as the candidates of the shell's completion. */
        static final class Actions implements Iterable<String> {

            @Override
            public Iterator<String> iterator() {
                return Action.words().iterator();
            }
        }

        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", arity = "0..1", defaultValue = LIST, completionCandidates = Actions.class,
                            descriptionKey = "operator.web.option.device_action", description = "Action: ${COMPLETION-CANDIDATES}")
        @Nullable
        String action;

        @Parameters(index = "1", arity = "0..1", descriptionKey = "operator.web.option.device_id",
                            description = "Device ID for rename or revoke")
        @Nullable
        String deviceId;

        @Parameters(index = "2", arity = "0..1", descriptionKey = "operator.web.option.device_label",
                            description = "New label for rename; for revoke <n>, the id the list showed at that position")
        @Nullable
        String newLabel;

        @Option(names = OPTION_OTHERS, descriptionKey = "operator.web.option.others", description = "With revoke: all other paired devices")
        boolean others;

        @Option(names = OPTION_ALL, descriptionKey = "operator.web.option.all", description = "With revoke: all paired devices")
        boolean all;

        @Option(names = {"-y", "--yes"}, descriptionKey = "operator.web.option.yes_devices",
                            description = "Confirm without prompting")
        boolean yes;

        DevicesCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            var chosen = requireGrammar();
            // The list itself is a read and runs without the operator checks.
            if (chosen != Action.LIST_DEVICES) {
                context.gate().verify();
            }
            var runtime = context.runtime(true);
            var out = spec.commandLine().getOut();
            // Every refusal of this verb goes to stderr, --interactive or not, the acts of the
            // dialogue after a listed set included: it runs as one shell command (03-dialogues.adoc).
            var failures = spec.commandLine().getErr();

            int code = switch (chosen) {
                case RENAME -> handleRename(runtime, out, failures);
                case REVOKE -> handleRevoke(runtime, out, failures);
                case LISTENER_OFF -> handleListenerOff(runtime, out, failures);
                case LIST_DEVICES -> handleList(runtime, out, failures);
            };
            out.flush();
            return code;
        }

        /**
         * Refuses what the line itself shows to be wrong, before the operator is checked and before
         * anything is sent: an action outside the four, the two scopes together, a scope beside
         * another action than {@code revoke}, a device beside a scope, which would be read as the
         * wider revoke, a rename or a revocation that names no device, and a word the action does not
         * take, which would be dropped.
         *
         * @return the action the line names
         */
        private Action requireGrammar() {
            var locale = context.clientEnvironment().locale();
            var chosen = Action.of(action);
            if (chosen == null) {
                var words = Action.words();
                throw usage(locale, "operator.devices.unknown_action",
                                    Map.of("action", TerminalSanitizer.sanitizeLine(String.valueOf(action)),
                                                        "actions", String.join(", ", words.subList(0, words.size() - 1)),
                                                        "last", words.getLast()));
            }
            if (others && all) {
                throw usage(locale, "operator.actions.flags.exclusive",
                                    Map.of("first", OPTION_OTHERS, "second", OPTION_ALL));
            }
            if ((others || all) && chosen != Action.REVOKE) {
                throw usage(locale, "operator.devices.scope_revoke_only", Map.of());
            }
            if ((others || all) && deviceId != null) {
                throw usage(locale, "operator.devices.scope_no_device", Map.of());
            }
            if (chosen == Action.RENAME && (deviceId == null || newLabel == null)) {
                throw usage(locale, "operator.devices.rename_usage", Map.of());
            }
            if (chosen == Action.REVOKE && !others && !all && (deviceId == null || deviceId.isEmpty())) {
                throw usage(locale, "operator.devices.revoke_usage", Map.of());
            }
            refuseSpareWord(chosen, locale);
            return chosen;
        }

        /** Refuses a word behind an action that takes none, and a second device behind a revocation by id. */
        private void refuseSpareWord(Action chosen, String locale) {
            var takesNone = chosen == Action.LIST_DEVICES || chosen == Action.LISTENER_OFF;
            if (takesNone && deviceId != null) {
                throw usage(locale, "operator.devices.no_further_word",
                                    Map.of("action", chosen.word, "word", TerminalSanitizer.sanitizeLine(deviceId)));
            }
            // Behind a list position the second word is the id the list showed there.
            if (chosen == Action.REVOKE && newLabel != null && deviceId != null && !isPosition(deviceId)) {
                throw usage(locale, "operator.devices.one_device",
                                    Map.of("word", TerminalSanitizer.sanitizeLine(newLabel)));
            }
        }

        private static boolean isPosition(String typed) {
            return typed.chars().allMatch(Character::isDigit);
        }

        private CommandLine.ParameterException usage(String locale, String key, Map<String, Object> params) {
            return Usage.refuse(spec, locale, key, params);
        }

        private int handleRename(RuntimeClient runtime, PrintWriter out, PrintWriter failures) throws IOException {
            var locale = context.clientEnvironment().locale();
            var cleanLabel = TerminalSanitizer.sanitizeLine(Objects.requireNonNull(newLabel));
            var body = JsonTree.write(Map.of(LABEL, cleanLabel));
            var response = runtime.send(HttpRequest.json("PUT", "/api/v1/web/devices/"
                                + OperatorUrlUtil.encodePathSegment(Objects.requireNonNull(deviceId)), body));
            if (response.status() == 200 || response.status() == 204) {
                out.println(OperatorStyle.done(
                                    MessageCatalogue.format(locale, "operator.devices.renamed", Map.of(LABEL, cleanLabel)),
                                    OperatorStyle.of(context)));
                return 0;
            }
            return refused(failures, response);
        }

        private int handleRevoke(RuntimeClient runtime, PrintWriter out, PrintWriter failures) throws IOException {
            var locale = context.clientEnvironment().locale();
            boolean byId = !others && !all;
            RevokeTarget target = null;
            int listedCount = 0;
            if (byId) {
                var outcome = resolveTarget(runtime, failures, locale);
                if (outcome.target() == null) {
                    return outcome.exitCode();
                }
                target = outcome.target();
            } else if (!yes) {
                var listResponse = runtime.send(HttpRequest.get(ConfigCommand.webDevicesPath()));
                if (listResponse.status() != 200) {
                    return refused(failures, listResponse);
                }
                listedCount = parseDevices(listResponse.body()).size();
            }
            // Every revocation asks, since it cannot be undone; --yes answers it in a script
            // (08-transcripts-later.adoc#t-devices). The operator checks admit an interactive
            // terminal only, so the question can be asked.
            if (!yes && !confirm(target, listedCount, out)) {
                return 0;
            }
            var scope = others ? "others" : "all";
            var path = target != null
                                ? ConfigCommand.webDevicesPath() + '/' + OperatorUrlUtil.encodePathSegment(target.id())
                                : ConfigCommand.webDevicesPath() + "?scope=" + scope;
            var response = runtime.send(new HttpRequest("DELETE", path, Map.of(), new byte[0]));
            if (response.status() == 200 || response.status() == 204) {
                printRevocation(out, locale, response.body(), target);
                return 0;
            }
            return refused(failures, response);
        }

        private TargetOutcome resolveTarget(RuntimeClient runtime, PrintWriter failures, String locale)
                            throws IOException {
            var listResponse = runtime.send(HttpRequest.get(ConfigCommand.webDevicesPath()));
            if (listResponse.status() != 200) {
                return new TargetOutcome(null, refused(failures, listResponse));
            }
            var listed = parseDevices(listResponse.body());
            var requested = Objects.requireNonNull(deviceId);
            if (isPosition(requested)) {
                var position = revokePosition(requested, listed.size());
                if (position == 0) {
                    // The list is the runtime's state: a number past it is no usage error, and the
                    // refusal names the number as typed and what the list holds.
                    RefusalRenderer.renderParts(failures, context, "operator.web.no_device_position",
                                        Map.of(POSITION, requested, COUNT, listed.size()));
                    failures.flush();
                    return new TargetOutcome(null, PmOperator.EXIT_FAILURE);
                }
                var chosen = listed.get(position - 1);
                var shownId = shownId();
                if (shownId != null && !chosen.id().equals(shownId)) {
                    var expected = TerminalSanitizer.sanitizeLine(shownId);
                    var actual = TerminalSanitizer.sanitizeLine(chosen.id());
                    var named = TerminalSanitizer.sanitizeLine(chosen.label());
                    failures.println(OperatorStyle.refused(CommandWords.here(context, MessageCatalogue.format(locale,
                                        "operator.devices.revoke_position_changed",
                                        Map.of(POSITION, position, "expected", expected, "actual", actual, LABEL, named)),
                                        List.of(expected, actual, named))));
                    failures.flush();
                    return new TargetOutcome(null, 1);
                }
                if (shownId == null && yes) {
                    failures.println(OperatorStyle.refused(CommandWords.here(context, MessageCatalogue.format(locale,
                                        "operator.devices.revoke_position_needs_id", Map.of(POSITION, position)))));
                    failures.flush();
                    return new TargetOutcome(null, 1);
                }
                return new TargetOutcome(new RevokeTarget(chosen.id(), chosen.label()), 0);
            }
            var match = listed.stream().filter(item -> item.id().equals(requested)).findFirst().orElse(null);
            return new TargetOutcome(new RevokeTarget(requested, match != null ? match.label() : requested), 0);
        }

        private @Nullable String shownId() {
            return newLabel == null || newLabel.isBlank() ? null : newLabel;
        }

        /**
         * @param requested the typed digits
         * @param size      the size of the list
         * @return the position, or {@code 0} when the list has none of that number
         */
        private static int revokePosition(String requested, int size) {
            try {
                var position = Integer.parseInt(requested);
                return position >= 1 && position <= size ? position : 0;
            } catch (NumberFormatException _) {
                // Digits that overflow name no position of any list.
                return 0;
            }
        }

        /** A device to revoke: its wire id and the label the confirmation names. */
        private record RevokeTarget(String id, String label) {
        }

        /** The resolved target, or the exit code of the refused device listing. */
        private record TargetOutcome(@Nullable RevokeTarget target, int exitCode) {
        }

        private static List<DeviceInfo> parseDevices(byte[] body) throws IOException {
            var parsed = JsonTree.parse(body);
            if (!(parsed instanceof List<?> list)) {
                return List.of();
            }
            var result = new ArrayList<DeviceInfo>();
            int index = 1;
            for (var item : list) {
                result.add(extractDeviceInfo(item, index++));
            }
            return List.copyOf(result);
        }

        private void printRevocation(PrintWriter out, String locale, byte[] body, @Nullable RevokeTarget revoked) {
            String label = null;
            Integer revokedCount = null;
            try {
                var json = JsonTree.asObject(JsonTree.parse(body));
                if (json != null) {
                    label = JsonTree.string(json, LABEL);
                    revokedCount = JsonTree.integer(json, "revoked_count");
                }
            } catch (IOException _) {
                // a body-less 204 revokes the one entry named on the command line
            }
            if (revoked != null) {
                var shownLabel = label != null ? label : revoked.label();
                out.println(OperatorStyle.done(MessageCatalogue.format(locale, "operator.devices.revoked",
                                                        Map.of(LABEL, TerminalSanitizer.sanitizeLine(shownLabel),
                                                                            "id", TerminalSanitizer.sanitizeLine(revoked.id()))),
                                    OperatorStyle.of(context)));
            } else {
                // A runtime that names no count is given none.
                var line = revokedCount != null && revokedCount >= 0
                                    ? MessageCatalogue.format(locale, "operator.devices.revoked_all", Map.of(COUNT, revokedCount))
                                    : MessageCatalogue.format(locale, "operator.devices.revoked_all_uncounted", Map.of());
                out.println(OperatorStyle.done(CommandWords.here(context, line), OperatorStyle.of(context)));
            }
        }

        private int handleListenerOff(RuntimeClient runtime, PrintWriter out, PrintWriter failures) throws IOException {
            var locale = context.clientEnvironment().locale();
            // devices.listener-off closes the network listener alone (paired-devices.adoc#listener-off)
            var response = runtime.send(new HttpRequest("DELETE", "/api/v1/web/listeners/lan", Map.of(), new byte[0]));
            if (response.status() == 200 || response.status() == 204) {
                out.println(OperatorStyle.done(
                                    MessageCatalogue.format(locale, "operator.devices.listener_off_done", Map.of()),
                                    OperatorStyle.of(context)));
                return 0;
            }
            return refused(failures, response);
        }

        /**
         * Renders the refusal of a device act with its cause.
         *
         * @param failures the writer the verb's failures go to
         * @param response the refused answer
         * @return the exit code of a refusal
         */
        private int refused(PrintWriter failures, HttpResponse response) {
            var refusal = new OperatorRefusedException("web devices", response);
            RefusalRenderer.render(failures, context, refusal);
            return refusal.exitCode();
        }

        private int handleList(RuntimeClient runtime, PrintWriter out, PrintWriter failures) throws IOException {
            var locale = context.clientEnvironment().locale();
            var response = runtime.send(HttpRequest.get(ConfigCommand.webDevicesPath()));
            if (response.status() != 200) {
                return refused(failures, response);
            }

            renderDevices(response.body(), out, locale, networkListenerState(runtime), context.clock());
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

        private void renderDevices(byte[] body, PrintWriter out, String locale, String listenerState, Clock clock)
                            throws IOException {
            var parsed = JsonTree.parse(body);
            if (parsed instanceof List<?> list && !list.isEmpty()) {
                out.println(MessageCatalogue.format(locale, "devices.list.title", Map.of())
                                    + Glyphs.SEP
                                    + MessageCatalogue.format(locale, "devices.list.subtitle", Map.of()));
                printDevices(out, list, locale, clock);
                out.println(MessageCatalogue.format(locale, "operator.devices.console_not_listed",
                                    Map.of("state", listenerState)));
            } else {
                out.println(MessageCatalogue.format(locale, "operator.devices.none", Map.of()));
            }
            out.println(CommandWords.here(context, MessageCatalogue.format(locale, "operator.devices.act_on_one", Map.of())));
        }

        /** The cells of one device: its label, its id, and, where the runtime names them, the pairing and the last use. */
        private record DeviceRow(String label, String id, @Nullable String paired, @Nullable String used) {
        }

        /**
         * Prints the devices in columns as wide as their longest cell. Where a row does not fit the
         * terminal, the pairing and the last use of every row hang whole on a line below the label, and
         * where that line does not fit either, on a line each, so a row never breaks inside a date or an age ({@code 08-transcripts-later.adoc#t-devices}).
         */
        private static void printDevices(PrintWriter out, List<?> list, String locale, Clock clock) {
            var rows = new ArrayList<DeviceRow>();
            for (var item : list) {
                rows.add(deviceRow(rows.size() + 1, item, locale, clock));
            }
            int indexWidth = String.valueOf(rows.size()).length();
            int labelWidth = PrintedColumns.width(out, rows.stream().map(DeviceRow::label).toList());
            int idWidth = PrintedColumns.width(out, rows.stream().map(DeviceRow::id).toList());
            int pairedWidth = PrintedColumns.width(out,
                                rows.stream().map(row -> row.paired() != null ? row.paired() : "").toList());
            var heads = new ArrayList<String>();
            var whole = new ArrayList<String>();
            for (var row : rows) {
                var index = AsciiOutput.padLeft(out, String.valueOf(heads.size() + 1), indexWidth);
                var label = AsciiOutput.pad(out, row.label(), labelWidth);
                heads.add(MessageCatalogue.format(locale, ROW_PLAIN,
                                    Map.of(INDEX, index, LABEL, label, "id", row.id())));
                var head = MessageCatalogue.format(locale, ROW_PLAIN,
                                    Map.of(INDEX, index, LABEL, label, "id", AsciiOutput.pad(out, row.id(), idWidth)));
                whole.add(row.paired() == null ? heads.getLast()
                                    : head + COLUMN_GAP + when(out, row, pairedWidth));
            }
            int columns = AsciiOutput.wrapColumns(out);
            boolean hanging = columns > 0 && whole.stream().anyMatch(line -> AsciiOutput.cells(out, line) > columns);
            // Below the label: behind the indentation, the number and its bracket.
            var below = " ".repeat(AsciiOutput.cells(out, MessageCatalogue.format(locale, ROW_PLAIN,
                                Map.of(INDEX, " ".repeat(indexWidth), LABEL, "", "id", "")).stripTrailing()) + 1);
            boolean apart = hanging && rows.stream().filter(row -> row.paired() != null)
                                .anyMatch(row -> AsciiOutput.cells(out, below + when(out, row, pairedWidth)) > columns);
            for (int index = 0; index < rows.size(); index++) {
                var row = rows.get(index);
                if (!hanging || row.paired() == null) {
                    out.println(whole.get(index));
                } else {
                    out.println(heads.get(index));
                    printBelow(out, row, below, apart, pairedWidth);
                }
            }
        }

        private static void printBelow(PrintWriter out, DeviceRow row, String below, boolean apart, int pairedWidth) {
            if (apart) {
                out.println(below + row.paired());
                out.println(below + row.used());
            } else {
                out.println(below + when(out, row, pairedWidth));
            }
        }

        private static String when(PrintWriter out, DeviceRow row, int pairedWidth) {
            return AsciiOutput.pad(out, Objects.requireNonNull(row.paired(), "paired"), pairedWidth) + COLUMN_GAP
                                + row.used();
        }

        private static DeviceRow deviceRow(int idx, Object item, String locale, Clock clock) {
            if (!(item instanceof Map<?, ?> dev)) {
                return new DeviceRow(TerminalSanitizer.sanitizeLine(String.valueOf(item)), String.valueOf(idx), null, null);
            }
            var rawLabel = dev.get(LABEL);
            var labelVal = rawLabel != null
                                ? TerminalSanitizer.sanitizeLine(rawLabel.toString())
                                : MessageCatalogue.format(locale, "operator.devices.unnamed", Map.of());
            var idObj = dev.get("device_id");
            var idVal = TerminalSanitizer.sanitizeLine(idObj != null ? idObj.toString() : String.valueOf(idx));
            var pairedFrom = dev.get("paired_from");
            var fromStr = MessageCatalogue.format(locale, "operator.devices.from_network", Map.of());
            if (LOOPBACK.equals(pairedFrom)) {
                fromStr = MessageCatalogue.format(locale, "operator.devices.from_loopback", Map.of());
            } else if (pairedFrom != null && !"network".equals(pairedFrom) && !"lan".equals(pairedFrom)) {
                fromStr = TerminalSanitizer.sanitizeLine(pairedFrom.toString());
            }
            return new DeviceRow(labelVal, idVal,
                                MessageCatalogue.format(locale, "operator.devices.paired",
                                                    Map.of("date", formatPairedDate(dev.get("created_at"), locale, clock),
                                                                        "from", fromStr)),
                                MessageCatalogue.format(locale, "operator.devices.last_used",
                                                    Map.of("last_used", formatLastUsed(locale, dev.get("last_used_at"), clock))));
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

        private boolean confirm(@Nullable RevokeTarget target, int listedCount, PrintWriter out) {
            try (var lease = context.openTerminal()) {
                var locale = context.clientEnvironment().locale();
                if (target != null) {
                    out.println(MessageCatalogue.format(locale, "operator.devices.revoke_confirm",
                                        Map.of(LABEL, TerminalSanitizer.sanitizeLine(target.label()),
                                                            "id", TerminalSanitizer.sanitizeLine(target.id()))));
                    out.flush();
                } else if (!others && !all) {
                    // no bulk mode: nothing to confirm here
                } else {
                    out.println(MessageCatalogue.format(locale, "operator.devices.revoke_others_title",
                                        Map.of(COUNT, listedCount)));
                    out.flush();
                }
                var back = MessageCatalogue.format(locale, "operator.key.back", Map.of());
                return PromptKeys.BY_ENTER.equals(StartPrompt.on(context, out, lease.terminal(), locale).askOnce(
                                    PromptKeys.of(locale)
                                                        .asking(MessageCatalogue.format(locale, "operator.devices.revoke_prompt",
                                                                            Map.of()))
                                                        .key(back, MessageCatalogue.format(locale, "operator.dialogue.back",
                                                                            Map.of())),
                                    "operator.dialogue.label.revoke",
                                    MessageCatalogue.format(locale, "operator.devices.revoke_help", Map.of("back", back))));
            }
            catch (IOException _) {
                // A terminal that cannot be read cannot confirm.
                return false;
            }
        }
    }

    /**
     * Sets the {@code web} object and prints the state the runtime answers.
     *
     * @return the {@code web} object the runtime answered, or {@code null} for an answer without one
     * @throws IOException on a transport failure or a refusal
     */
    static @Nullable Map<String, Object> put(OperatorContext context, CommandSpec spec, boolean enabled, boolean lan,
                        int port) throws IOException {
        var response = context.runtime(true).send(WebAccess.request(enabled, lan, port));
        if (response.status() != 200) {
            throw new OperatorRefusedException("web", response);
        }
        var web = JsonTree.asObject(JsonTree.parse(response.body()));
        // An answer that does not say what is enabled has no state to print.
        if (web != null && JsonTree.bool(web, ENABLED) != null) {
            var out = spec.commandLine().getOut();
            out.println(MessageCatalogue.format(context.clientEnvironment().locale(), "operator.web.status_line",
                                Map.of("state", describe(context.clientEnvironment().locale(), web))));
            out.flush();
        }
        return web;
    }

    /**
     * Refuses a port no listener can have, when the line is read and before anything is sent.
     *
     * @throws CommandLine.ParameterException for a port outside 1 to 65535
     */
    private static void requirePort(OperatorContext context, CommandSpec spec, int port) {
        if (port < 1 || port > LanListenerOpening.MAX_PORT) {
            throw Usage.refuse(spec, localeFor(context), "operator.web.port_range", Map.of("value", String.valueOf(port)));
        }
    }

    /**
     * Ends an act whose result is not proven: with the state the runtime names instead, or, where it
     * names none, as not confirmed.
     *
     * @param open           what the runtime says of the listener, or {@code null} where it says nothing
     * @param contradictedBy the catalogue key of the state that contradicts the act
     * @param params         the parameters of that text
     * @return exit {@code 1}
     */
    private static int unproven(OperatorContext context, CommandSpec spec, @Nullable Boolean open, String contradictedBy,
                        Map<String, Object> params) {
        return open == null ? contradicted(context, spec, "operator.web.not_confirmed", Map.of())
                            : contradicted(context, spec, contradictedBy, params);
    }

    /**
     * Refuses an address of the runtime that is no web address, before it is shown, copied or drawn: a
     * file or an option of a program is never handed out as the way into the web app.
     *
     * @param context  the operator context
     * @param failures where the refusal is printed
     * @param pairing  the issued code with its address
     * @return whether the address was refused
     */
    static boolean refusedAddress(OperatorContext context, PrintWriter failures, EntryFlow.PairingCode pairing) {
        if (WebAddress.of(pairing.url()).isPresent()) {
            return false;
        }
        RefusalRenderer.local(failures, context, "operator.web.address_refused", Map.of("url", pairing.url()));
        failures.flush();
        return true;
    }

    /** @return the port the runtime answered, or the one asked for where the answer names none */
    private static int servedPort(@Nullable Map<String, Object> web, int asked) {
        var served = web != null ? JsonTree.number(web, PORT) : null;
        return served != null ? served.intValue() : asked;
    }

    /** Prints the line that says what the verb did. */
    private static int done(OperatorContext context, CommandSpec spec, String key, Map<String, Object> params) {
        var out = spec.commandLine().getOut();
        out.println(OperatorStyle.paintByLeadingGlyph(text(localeFor(context), key, params), OperatorStyle.of(context)));
        out.flush();
        return 0;
    }

    /** Prints the line of an answer that contradicts the verb: a state of the runtime, exit {@code 1}. */
    static int contradicted(OperatorContext context, CommandSpec spec, String key, Map<String, Object> params) {
        var err = spec.commandLine().getErr();
        err.println(OperatorStyle.paintByLeadingGlyph(OperatorStyle.refused(
                            CommandWords.here(context, text(localeFor(context), key, params))), OperatorStyle.of(context)));
        err.flush();
        return PmOperator.EXIT_FAILURE;
    }

    private static String text(String locale, String key, Map<String, Object> params) {
        return MessageCatalogue.format(locale, key, params);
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
        if (!Boolean.TRUE.equals(web.get(ENABLED))) {
            return MessageCatalogue.format(locale, "operator.web.state.disabled", Map.of());
        }
        var mode = Boolean.TRUE.equals(web.get("lan")) ? "operator.web.mode.lan" : "operator.web.mode.loopback";
        var open = Boolean.TRUE.equals(web.get("open")) ? "operator.web.open.yes" : "operator.web.open.no";
        return MessageCatalogue.format(locale, "operator.web.state.enabled", Map.of(
                            "mode", MessageCatalogue.format(locale, mode, Map.of()),
                            PORT, web.get(PORT) != null ? web.get(PORT)
                                                : MessageCatalogue.format(locale, "common.unknown", Map.of()),
                            "open", MessageCatalogue.format(locale, open, Map.of())));
    }
}
