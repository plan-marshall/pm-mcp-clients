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
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.entry.PairingVerb;
import de.planmarshall.api.message.MessageCatalogue;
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

    private static final String VERB_QR = "qr";

    /**
     * The console's own commands of {@code web}: the words {@link #run} answers itself. The list of
     * the ways in names each of them the shell's list does not name.
     */
    enum Own {
        /** Shows the code's QR code again. */
        QR(VERB_QR),
        /** Copies the URL or the ssh command. */
        COPY(VERB_COPY),
        /** Issues a new code and holds it. */
        PAIR(VERB_PAIR);

        private final String word;

        Own(String word) {
            this.word = word;
        }

        /**
         * @param word a typed word
         * @return the console's command of that word, or {@code null} for a verb's
         */
        static @Nullable Own of(String word) {
            for (var own : values()) {
                if (own.word.equals(word)) {
                    return own;
                }
            }
            return null;
        }
    }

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
        var own = Own.of(args.get(1));
        var handled = own != null && switch (own) {
            case QR -> showQrCode(out);
            case COPY -> copy(rest, out, terminal);
            case PAIR -> pair(rest, out);
        };
        out.flush();
        return handled;
    }

    /**
     * Shows the ways into the web app again, as the entry did
     * ({@code 01-commands.adoc}, <em>{@code web} shows the ways in again</em>): the address with the
     * browser of this machine that is paired, the code the console holds while it is valid and the
     * operator checks pass, and the commands, one to a line.
     *
     * @param out the console's writer
     */
    void showWaysIn(PrintWriter out) {
        var locale = locale();
        var access = readWebAccess();
        out.println(OperatorStyle.paintByLeadingGlyph(accessLine(locale, access), OperatorStyle.of(context)));
        var pairing = open.get();
        if (pairing != null && !pairing.expired(context.clock()) && context.gate().permits()) {
            out.println(MessageCatalogue.format(locale, "operator.entry.code",
                                Map.of(PARAM_CODE, pairing.code(), PARAM_TIME, pairing.validUntil(context.clock()))));
        }
        printCommands(context, out, registeredVerbs());
        out.flush();
    }

    /**
     * @return the verbs registered for {@code web}, in the order of their registration
     */
    private List<String> registeredVerbs() {
        var sink = new PrintWriter(Writer.nullWriter());
        return List.copyOf(PmOperator.rootCommandLine(context, sink, sink).getSubcommands().get(WEB)
                            .getSubcommands().keySet());
    }

    /**
     * The commands the list of the ways in names, in its order: every verb registered for
     * {@code web} but {@code qr}, which the shell refuses, and in the console its own commands that
     * are not among them.
     *
     * @param registered the verbs registered for {@code web}, in the order of their registration
     * @param console    whether the list is printed in the console
     * @return the words of the list
     */
    static List<String> ways(Collection<String> registered, boolean console) {
        var names = new ArrayList<String>();
        for (var verb : registered) {
            if (!VERB_QR.equals(verb)) {
                names.add(verb);
            }
        }
        if (console) {
            for (var own : Own.values()) {
                if (!names.contains(own.word)) {
                    names.add(own.word);
                }
            }
        }
        return names;
    }

    /**
     * Prints the {@code web} commands, one to a line, as they are typed where the operator is: with
     * the program's name in the shell, and with the console's own commands in the console.
     *
     * @param context    the operator context
     * @param out        the writer
     * @param registered the verbs registered for {@code web}, in the order of their registration
     */
    static void printCommands(OperatorContext context, PrintWriter out, Collection<String> registered) {
        var locale = context.clientEnvironment().locale();
        var names = new ArrayList<>(List.of("title"));
        names.addAll(ways(registered, context.isConsoleActive()));
        for (var name : names) {
            out.println(CommandWords.here(context, MessageCatalogue.format(locale, "operator.web.ways." + name, Map.of())));
        }
    }

    /** @return the line of web access: where it is reached, that it is closed, or that the runtime does not say it */
    private String accessLine(String locale, WebAccess access) {
        if (access.open() == null) {
            return CommandWords.here(context, MessageCatalogue.format(locale, "operator.web.not_confirmed", Map.of()));
        }
        if (Boolean.FALSE.equals(access.open())) {
            return MessageCatalogue.format(locale, "operator.web.is_closed", Map.of());
        }
        var paired = pairedBrowser();
        return paired != null
                            ? MessageCatalogue.format(locale, "operator.entry.web_app_paired",
                            Map.of("url", appUrl(), "label", TerminalSanitizer.sanitizeLine(paired)))
                            : MessageCatalogue.format(locale, "operator.entry.web_access", Map.of("url", appUrl()));
    }

    /**
     * Reads the listener as it is now: {@code web enable --port} may have moved it since the entry, and
     * {@code web disable} closed it. A status that cannot be read leaves the port of the entry.
     */
    private WebAccess readWebAccess() {
        try {
            var status = StatusCommand.fetch(context.runtime(true));
            webPort = EntryFlow.getWebPort(status);
            return WebAccess.of(status);
        } catch (IOException _) {
            return WebAccess.UNKNOWN;
        }
    }

    /** @return the label of the browser of this machine that is paired, or {@code null} */
    private @Nullable String pairedBrowser() {
        try {
            return new EntryFlow(context).findPairedBrowser(context.runtime(true));
        } catch (IOException _) {
            // Without the runtime nothing is known of a pairing: the address is shown without one.
            return null;
        }
    }

    private boolean showQrCode(PrintWriter out) {
        var pairing = open.get();
        if (pairing == null) {
            var url = appUrl();
            QrCodePrinter.print(context, out, url, List.of(url), List.of());
        } else if (!saidExpired(pairing, out) && !WebCommand.refusedAddress(context, out, pairing)) {
            QrCodePrinter.print(context, out, pairing, List.of());
        }
        return true;
    }

    private boolean copy(List<String> rest, PrintWriter out, Terminal terminal) {
        if (rest.isEmpty()) {
            var pairing = open.get();
            if (pairing == null) {
                copyText(appUrl(), out, terminal);
            } else if (!saidExpired(pairing, out) && !WebCommand.refusedAddress(context, out, pairing)) {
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
            out.println(OperatorStyle.done(MessageCatalogue.format(locale(), "operator.console.copy_done", Map.of()),
                                OperatorStyle.of(context)));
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
            out.println(OperatorStyle.done(MessageCatalogue.format(locale, "operator.console.new_code",
                                                    Map.of(PARAM_CODE, pairing.code(), PARAM_TIME, pairing.validUntil(context.clock()))),
                                OperatorStyle.of(context)));
            if (!WebCommand.refusedAddress(context, out, pairing)) {
                QrCodePrinter.print(context, out, pairing, List.of());
            }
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

    private String appUrl() {
        return "http://127.0.0.1:" + webPort;
    }

    private String locale() {
        return context.clientEnvironment().locale();
    }
}
