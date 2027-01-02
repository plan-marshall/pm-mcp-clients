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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.entry.PairingVerb;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.tui.Glyphs;

import picocli.CommandLine.Model.CommandSpec;

/**
 * {@code web enable --lan}: opens the network listener only after the operator said yes.
 * <p>
 * The verb first says what the listener serves, which certificate it shows, what that means and how
 * to undo it, and asks with <em>no</em> as the answer of {@code Enter}: an exposure to the network
 * is never the answer of a key pressed in passing ({@code 05-transcripts-entry.adoc}, <em>Another
 * Device</em>). Until the operator says yes no request is sent, so the port the question names is
 * read from the machine configuration and not asked of the runtime. After a yes the verb opens the
 * listener, issues a pairing code and shows it with the listener's own URL, because the URL the
 * runtime answers a pairing with is the one of the loopback listener, which no other device reaches.
 * <p>
 * Every way that ends without the listener, or with the listener and without a code, says so: a
 * listener whose port is taken names the cause and the key that moves it, and a code the runtime
 * did not issue is reported with the runtime's reason.
 */
final class LanListenerOpening {

    /** The port of the LAN listener where the machine configuration names none ({@code web.lan_port}). */
    static final int DEFAULT_LAN_PORT = 7421;

    private static final String KEY = "operator.web.enable_lan.";
    /** The refusal of a listener that is open while no pairing code can be shown. */
    private static final String NO_CODE = "no_code";
    /** The refusal where the runtime leaves out what the way in needs: another run issues no code either. */
    private static final String NOT_REPORTED = "not_reported";

    /** The rows of the question: the catalogue name of each and the number of its lines. */
    private static final List<Row> ROWS = List.of(new Row("serves", 2), new Row("certificate", 1),
                        new Row("means", 2), new Row("undo", 2));

    /** The bytes of the fingerprint shown on one line: a SHA-256 fingerprint takes two lines. */
    private static final int FINGERPRINT_BYTES_PER_LINE = 16;

    private static final String LOOPBACK_URL_PREFIX = "http://127.0.0.1:";
    /** The highest port a listener can have. */
    static final int MAX_PORT = 65_535;

    private final OperatorContext context;
    private final CommandSpec spec;
    private final int port;
    private final String locale;

    /**
     * @param context the operator context
     * @param spec    the spec of the verb, for its two writers
     * @param port    the port of the loopback listener, which stays open beside the LAN listener
     */
    LanListenerOpening(OperatorContext context, CommandSpec spec, int port) {
        this.context = context;
        this.spec = spec;
        this.port = port;
        this.locale = context.clientEnvironment().locale();
    }

    /**
     * Asks, and opens the listener after a yes.
     *
     * @param yes {@code true} when {@code --yes} answered the question
     * @return the exit code of the verb
     * @throws IOException            on a transport failure, or when the runtime refuses the listener for
     *                                another reason than its port
     * @throws StartPrompt.StartLeftException when the operator left the question
     */
    int run(boolean yes) throws IOException {
        var out = spec.commandLine().getOut();
        try {
            context.gate().verify();
        } catch (OperatorSecurityException refused) {
            nothingOpened(spec.commandLine().getErr());
            throw refused;
        }
        if (!yes && !confirmed(out)) {
            nothingOpened(out);
            return 0;
        }
        Boolean open;
        try {
            open = WebAccess.answered(WebCommand.put(context, spec, true, true, port))
                                .networkOpenOrRead(context.runtime(true));
        } catch (OperatorRefusedException refusal) {
            if (refusal.code() != ApiErrorCode.WEB_LISTENER_CONFLICT) {
                throw refusal;
            }
            refuse("not_opened", conflictCause(refusal));
            return PmOperator.EXIT_FAILURE;
        }
        if (!Boolean.TRUE.equals(open)) {
            return WebCommand.contradicted(context, spec, KEY + (open == null ? "not_confirmed" : "still_closed"), Map.of());
        }
        showWayIn(out);
        return 0;
    }

    private boolean confirmed(PrintWriter out) throws IOException {
        printQuestion(out);
        try (var lease = context.openTerminal()) {
            var yesKey = text("operator.key.yes");
            var keys = PromptKeys.of(locale).lead(text(KEY + "prompt")).key(yesKey, text("operator.dialogue.yes"))
                                .onEnter(text("operator.key.no"), text(KEY + "keep"));
            return yesKey.equals(StartPrompt.on(context, out, lease.terminal(), locale).askOnce(keys,
                                "operator.dialogue.label.network", text("operator.dialogue.no_explanation")));
        } catch (StartPrompt.StartLeftException | IOException failure) {
            nothingOpened(out);
            throw failure;
        }
    }

    private void printQuestion(PrintWriter out) {
        var params = Map.<String, Object>of("lan_port", String.valueOf(configuredLanPort()),
                            "loopback", LOOPBACK_URL_PREFIX + port);
        var labels = ROWS.stream().map(row -> text(KEY + row.name() + ".label")).toList();
        var width = labels.stream().mapToInt(String::length).max().orElse(0) + 1;
        out.println(text(KEY + "question"));
        for (int index = 0; index < ROWS.size(); index++) {
            var row = ROWS.get(index);
            for (int line = 1; line <= row.lines(); line++) {
                var label = line == 1 ? labels.get(index) : "";
                out.println("  " + label + " ".repeat(width - label.length())
                                    + MessageCatalogue.format(locale, KEY + row.name() + "." + line, params));
            }
        }
        out.println();
        out.flush();
    }

    /**
     * Reads {@code web.lan_port} of the machine configuration, which the question names before any
     * request is sent.
     *
     * @return the configured port, or the compiled default where the file is missing, cannot be read
     *         as one JSON object or names no port
     */
    int configuredLanPort() {
        try {
            var raw = context.directFiles().readMachineConfig();
            if (raw.isPresent()) {
                var config = JsonTree.asObject(JsonTree.parse(raw.get()));
                var web = config != null ? JsonTree.object(config, "web") : null;
                var configured = web != null ? JsonTree.integer(web, "lan_port") : null;
                if (configured != null && configured >= 1 && configured <= MAX_PORT) {
                    return configured;
                }
            }
        } catch (IOException _) {
            // a configuration that cannot be read names no port: the default is what the runtime opens
            return DEFAULT_LAN_PORT;
        }
        return DEFAULT_LAN_PORT;
    }

    /**
     * Shows the open listener: its address, a pairing code with the listener's URL and its QR code,
     * and the fingerprint of its certificate.
     */
    private void showWayIn(PrintWriter out) {
        Listener listener;
        try {
            listener = listener();
        } catch (IOException failure) {
            refuse(NO_CODE, OperatorRefusedException.screenText(failure, locale));
            return;
        }
        if (listener == null) {
            refuse(NOT_REPORTED, text(KEY + "no_address"));
            return;
        }
        out.println(OperatorStyle.paintByLeadingGlyph(Glyphs.CHECK + " " + MessageCatalogue.format(locale,
                            "entry.listener.lan_open",
                            Map.of("url", listener.url(), "loopback", LOOPBACK_URL_PREFIX + port)),
                            OperatorStyle.of(context)));
        var fingerprint = listener.fingerprint();
        if (fingerprint == null || fingerprint.isBlank()) {
            // The operator checks the listener's certificate by its fingerprint: without one to
            // compare, no code that pairs through this listener is handed out.
            out.flush();
            refuse(NOT_REPORTED, text(KEY + "no_fingerprint"));
            return;
        }
        try {
            // The issue tells a console the code with the address of this machine. The network link is
            // shown here only, with the fingerprint to check it by: a console repeats neither.
            var pairing = new EntryFlow(context).issuePairingCode(context.runtime(true), port, PairingVerb.PAIR)
                                .at(listener.url());
            out.println();
            // The fingerprint stands below the code: the screen must hold its lines too.
            QrCodePrinter.print(context, out, pairing, fingerprintBlock(fingerprint));
            printFingerprint(out, fingerprint);
            out.flush();
        } catch (IOException failure) {
            printFingerprint(out, fingerprint);
            out.flush();
            refuse(NO_CODE, OperatorRefusedException.screenText(failure, locale));
        }
    }

    /**
     * @return the address and the fingerprint of the open LAN listener, or {@code null} when the
     *         runtime reports no address for it
     * @throws IOException on a transport failure, or when the runtime refuses the read
     */
    private @Nullable Listener listener() throws IOException {
        var response = context.runtime(true).send(HttpRequest.get("/api/v1/status/connection"));
        if (response.status() != 200) {
            // A refused read is that refusal, with the runtime's reason: it is not an address the
            // runtime left out.
            throw new OperatorRefusedException("web enable --lan", response);
        }
        var json = JsonTree.asObject(JsonTree.parse(response.body()));
        var url = json != null ? JsonTree.string(json, "lan_url") : null;
        if (url == null || url.isBlank()) {
            return null;
        }
        var fingerprint = JsonTree.string(json, "lan_fingerprint");
        return new Listener(TerminalSanitizer.sanitizeLine(url).strip(),
                            fingerprint != null ? TerminalSanitizer.sanitizeLine(fingerprint).strip() : null);
    }

    /**
     * Prints the fingerprint in full, since the operator compares every byte of it with what the
     * browser shows, on as many lines as keep each within 80 columns.
     */
    private void printFingerprint(PrintWriter out, String fingerprint) {
        fingerprintBlock(fingerprint).forEach(out::println);
    }

    /** @return the lines of the fingerprint as they are printed: its title and its bytes below it */
    private List<String> fingerprintBlock(String fingerprint) {
        var block = new ArrayList<String>();
        block.add("  " + text("entry.listener.fingerprint"));
        fingerprintLines(fingerprint).forEach(line -> block.add("    " + line));
        return block;
    }

    /**
     * @param fingerprint the bytes of a fingerprint, separated by colons
     * @return the fingerprint in lines of {@value #FINGERPRINT_BYTES_PER_LINE} bytes
     */
    static List<String> fingerprintLines(String fingerprint) {
        var bytes = Arrays.asList(fingerprint.split(":"));
        var lines = new ArrayList<String>();
        for (int from = 0; from < bytes.size(); from += FINGERPRINT_BYTES_PER_LINE) {
            lines.add(String.join(":", bytes.subList(from, Math.min(bytes.size(), from + FINGERPRINT_BYTES_PER_LINE))));
        }
        return lines;
    }

    /**
     * @param refusal the runtime's refusal of the listener
     * @return the runtime's own words for the taken port, which name the port and the interface, or
     *         the catalogue's where the refusal carries none
     */
    private String conflictCause(OperatorRefusedException refusal) {
        var message = refusal.serverMessage();
        return message != null && !message.isBlank() ? message : text("error.web_listener_conflict.cause");
    }

    /** Prints one of the verb's own refusals, written to the three-text rule, with its cause. */
    private void refuse(String name, String cause) {
        var err = spec.commandLine().getErr();
        RefusalRenderer.renderParts(err, context, KEY + name, Map.of("cause", cause));
        err.flush();
    }

    private void nothingOpened(PrintWriter writer) {
        writer.println("  " + text(KEY + "nothing_opened"));
        writer.flush();
    }

    private String text(String key) {
        return MessageCatalogue.format(locale, key, Map.of());
    }

    /** A row of the question: its catalogue name and the number of its lines. */
    private record Row(String name, int lines) {
    }

    /** The open LAN listener: its address and the fingerprint of its certificate, where it has one. */
    private record Listener(String url, @Nullable String fingerprint) {
    }
}
