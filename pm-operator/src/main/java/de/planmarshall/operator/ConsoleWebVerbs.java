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
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.entry.PairingVerb;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TerminalCapability;

/**
 * The console's own {@code web} commands, which work on the pairing code the console holds:
 * {@code web qr} shows its QR code again, {@code web copy} and {@code web copy ssh} copy its URL
 * and the ssh command, and {@code web pair} replaces it
 * ({@code doc/design/terminal-client/01-commands.adoc}, <em>In the console only</em>).
 *
 * <p>The console is the only place that still knows an open code: the runtime keeps its digest
 * only. The validity shown is the one the runtime named when it issued the code
 * ({@link EntryFlow.PairingCode}), so a code that has expired is never shown as valid.
 */
final class ConsoleWebVerbs {

    private static final String WEB = "web";
    private static final String VERB_PAIR = "pair";
    private static final String VERB_COPY = "copy";
    private static final String LABEL_OPTION = "--label";
    private static final String LABEL_ASSIGNED = LABEL_OPTION + "=";
    private static final String PARAM_CODE = "code";
    private static final String PARAM_TIME = "time";
    private static final String OSC_52_START = "\u001B]52;c;";
    private static final String OSC_END = "\u0007";

    private final OperatorContext context;
    private final AtomicReference<EntryFlow.@Nullable PairingCode> open = new AtomicReference<>();
    private volatile int webPort = EntryFlow.DEFAULT_WEB_PORT;

    ConsoleWebVerbs(OperatorContext context) {
        this.context = context;
        // A verb the console hands on (web enable --lan, web open) issues a code too: it is the open one
        // then, held with the address of this machine as the runtime answers it.
        context.onPairingIssued(open::set);
    }

    /**
     * @param pairing the code the console holds from now on, or {@code null} when it holds none
     */
    void hold(EntryFlow.@Nullable PairingCode pairing) {
        open.set(pairing);
    }

    /**
     * @param port the port of the loopback listener, as the status names it
     */
    void webPort(int port) {
        webPort = port;
    }

    /**
     * Issues a new code, which the console holds from then on; the code before it no longer works.
     * The console shows it for the next device and opens no browser with it, so its verb is
     * {@code pair}, also where it replaces a redeemed one.
     *
     * @param label the label of the device, or {@code null} when the operator named none
     * @return the issued code
     * @throws IOException on transport failure, or when the runtime issues no code
     */
    EntryFlow.PairingCode issue(@Nullable String label) throws IOException {
        var pairing = new EntryFlow(context).issuePairingCode(context.runtime(true), webPort, PairingVerb.PAIR, label);
        open.set(pairing);
        return pairing;
    }

    /**
     * Runs the typed line when it is one of the console's own commands.
     *
     * @param line     the typed line, which begins with {@code web}
     * @param out      the console's writer
     * @param terminal the console's terminal
     * @return whether the line was run here; a line that was not is the verb's
     */
    boolean run(String line, PrintWriter out, Terminal terminal) {
        var args = PmConsole.parseArgs(line);
        if (args.size() < 2 || !WEB.equals(args.getFirst())) {
            return false;
        }
        var rest = args.subList(2, args.size());
        var handled = switch (args.get(1)) {
            case "qr" -> showQrCode(out);
            case VERB_COPY -> copy(rest, out, terminal);
            case VERB_PAIR -> pair(rest, out);
            default -> false;
        };
        out.flush();
        return handled;
    }

    private boolean showQrCode(PrintWriter out) {
        var pairing = open.get();
        if (pairing == null) {
            var url = appUrl();
            printQrCode(out, QrCodeRenderer.render(url, List.of(url), asciiMode()));
            out.println();
        } else if (!saidExpired(pairing, out)) {
            printQrCode(out, qrCode(context, pairing));
            out.println();
        }
        return true;
    }

    private boolean copy(List<String> rest, PrintWriter out, Terminal terminal) {
        if (rest.isEmpty()) {
            var pairing = open.get();
            if (pairing == null) {
                copyText(appUrl(), out, terminal);
            } else if (!saidExpired(pairing, out)) {
                copyText(pairing.url(), out, terminal);
            }
            return true;
        }
        if (rest.size() == 1 && "ssh".equals(rest.getFirst())) {
            copyText(new EntryFlow(context).sshCommand(locale(), webPort), out, terminal);
            return true;
        }
        return false;
    }

    /**
     * Prints the text and sends it to the clipboard where the terminal takes the sequence. The text
     * is printed on every terminal, because whether a terminal honours the sequence cannot be read;
     * where none is sent, the line claims no copy (03-dialogues.adoc, <em>Copying</em>).
     */
    private void copyText(String text, PrintWriter out, Terminal terminal) {
        // What is selected above its line is one logical line: the writer never breaks it.
        var whole = AsciiOutput.verbatim(out);
        whole.println(text);
        whole.flush();
        if (TerminalCapability.forEnvironment(context.isInteractiveTerminal(), context.environment(),
                            terminal.getType()).oscEnabled()) {
            out.print(OSC_52_START + Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8))
                                + OSC_END);
            out.println(MessageCatalogue.format(locale(), "operator.console.copy_done", Map.of()));
        } else {
            out.println(MessageCatalogue.format(locale(), "operator.console.copy_shown", Map.of()));
        }
    }

    private boolean pair(List<String> rest, PrintWriter out) {
        var label = labelOf(rest);
        if (label == null && !rest.isEmpty()) {
            // An option the console does not read is the verb's to refuse or to run.
            return false;
        }
        var locale = locale();
        try {
            var pairing = issue(label);
            out.println(MessageCatalogue.format(locale, "operator.console.new_code",
                                Map.of(PARAM_CODE, pairing.code(), PARAM_TIME, pairing.validUntil(context.clock()))));
            printQrCode(out, qrCode(context, pairing));
            out.println();
        } catch (IOException e) {
            out.println(MessageCatalogue.format(locale, "operator.console.code_failed",
                                Map.of("reason",
                                                    TerminalSanitizer.sanitize(OperatorRefusedException.screenText(e, locale)))));
        }
        return true;
    }

    /**
     * @param rest the arguments after {@code web pair}
     * @return the label of {@code --label <label>} or {@code --label=<label>} when that is all the
     *         arguments say, else {@code null}
     */
    private static @Nullable String labelOf(List<String> rest) {
        if (rest.size() == 2 && LABEL_OPTION.equals(rest.getFirst())) {
            return rest.get(1);
        }
        if (rest.size() == 1 && rest.getFirst().startsWith(LABEL_ASSIGNED)) {
            return rest.getFirst().substring(LABEL_ASSIGNED.length());
        }
        return null;
    }

    /**
     * Says that the code has expired, when it has.
     *
     * @return whether it has expired, so that nothing of it is shown or copied
     */
    private boolean saidExpired(EntryFlow.PairingCode pairing, PrintWriter out) {
        if (!pairing.expired(context.clock())) {
            return false;
        }
        out.println(MessageCatalogue.format(locale(), "operator.web.code_expired",
                            Map.of(PARAM_CODE, pairing.code(), PARAM_TIME, pairing.validUntil(context.clock()))));
        return true;
    }

    /**
     * The QR code of a pairing code with its URL and its validity beside it, as {@code web pair}
     * prints it in the shell and in the console and {@code web qr} in the console.
     *
     * @param context the operator context
     * @param pairing the code
     * @return the rendered lines
     */
    static String qrCode(OperatorContext context, EntryFlow.PairingCode pairing) {
        var sideLines = List.of(pairing.url(), MessageCatalogue.format(context.clientEnvironment().locale(),
                            "operator.web.code_valid_until",
                            Map.of(PARAM_CODE, pairing.code(), PARAM_TIME, pairing.validUntil(context.clock()))));
        return QrCodeRenderer.render(pairing.url(), sideLines,
                            Glyphs.asciiMode(context.clientEnvironment().buildEnvironment()));
    }

    /**
     * Prints a drawn code as it is: its rows are a picture, and the writer of printed lines would
     * break a row that is wider than the terminal between the code and the text beside it
     * ({@code 03-dialogues.adoc#terminal}).
     *
     * @param out      the writer the verb prints on
     * @param rendered the rows of {@link #qrCode(OperatorContext, EntryFlow.PairingCode)} or of
     *                 {@link QrCodeRenderer}
     */
    static void printQrCode(PrintWriter out, String rendered) {
        var rows = AsciiOutput.verbatim(out);
        rows.print(rendered);
        rows.flush();
    }

    private String appUrl() {
        return "http://127.0.0.1:" + webPort;
    }

    private boolean asciiMode() {
        return Glyphs.asciiMode(context.clientEnvironment().buildEnvironment());
    }

    private String locale() {
        return context.clientEnvironment().locale();
    }
}
