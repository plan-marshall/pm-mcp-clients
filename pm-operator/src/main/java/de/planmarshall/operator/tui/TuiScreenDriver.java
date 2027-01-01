/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.tui;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import org.jline.keymap.BindingReader;
import org.jline.keymap.KeyMap;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.utils.AttributedString;
import org.jline.utils.AttributedStyle;
import org.jline.utils.Display;
import org.jline.utils.InfoCmp;
import org.jline.utils.NonBlockingReader;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.OperatorContext;

/**
 * Drives a full-screen view on a JLine 4 terminal: it enters the alternate screen, hides the
 * cursor, sets the keypad application mode, reads keys with {@link BindingReader} and a
 * {@link KeyMap}, draws through {@link Display}, and handles the resize signal.
 *
 * <p>Everything it changes is restored in a {@code finally}, also when the renderer or a handler
 * throws: the terminal's attributes, the keypad mode, the cursor, and the alternate screen. A
 * terminal is never left in the alternate screen or with the cursor hidden. While the alternate
 * screen is open a shutdown hook restores it as well, so an interrupt, a {@code SIGTERM}, or any
 * other shutdown that skips the {@code finally} does not leave the operator's terminal unreadable;
 * the two paths are idempotent and may race.
 *
 * <p>The driver knows nothing about the content of a view. A {@link Renderer} supplies the
 * {@link TuiScreen} to draw; a {@link KeyHandler} receives the actions and returns {@code false}
 * to leave. Filtering is read in a filter bar inside the view, {@code Esc} cancels it, {@code Ctrl+Z}
 * restores the terminal before suspending and redraws on resume, and {@code Ctrl+C} returns
 * {@link Result#INTERRUPTED}.
 */
public final class TuiScreenDriver {

    /** The longest wait for a key before the view looks for a changed model again. */
    static final long POLL_MILLIS = 250L;

    /** How long an {@code Esc} waits for the rest of a terminal sequence before it acts. */
    static final long AMBIGUOUS_TIMEOUT_MILLIS = 100L;

    private static final int INTERRUPT_KEY = 3;
    private static final int ESCAPE_KEY = 27;
    private static final String ESCAPE = "\u001b";
    private static final String MENU_CLOSE = "\u0000close";
    private static final String MENU_UP = "\u0000up";
    private static final String MENU_DOWN = "\u0000down";
    private static final String MENU_ENTER = "\u0000enter";
    private static final String MENU_IGNORE = "\u0000ignore";

    /** What a run of the driver ended with. */
    public enum Result {
        /** The handler asked to leave the view. */
        LEFT,
        /** The terminal is narrower than {@link TuiLayout#MIN_COLUMNS}; nothing was drawn. */
        TOO_NARROW,
        /** The terminal is shorter than {@link TuiLayout#MIN_ROWS}; nothing was drawn. */
        TOO_SMALL,
        /** The operator interrupted the view with {@code Ctrl+C}. */
        INTERRUPTED
    }

    /** Supplies what the next drawing shows. */
    @FunctionalInterface
    public interface Renderer {
        /**
         * @return the screen to draw
         */
        TuiScreen screen();
    }

    /** Receives the keys of the view. */
    public interface KeyHandler {
        /**
         * @param action the action of the key
         * @return {@code true} to keep the view open, {@code false} to leave it
         */
        boolean handle(TuiKeyAction action);

        /**
         * Receives a mnemonic of the modal actions menu while it is open. The menu owns the keys:
         * only its mnemonics, the arrows with {@code Enter}, and {@code a} or {@code Esc} arrive
         * here, and none of the level's keys is dispatched until the menu is closed.
         *
         * @param trigger the mnemonic, or the empty string when the operator closed the menu
         * @return {@code true} to keep the view open, {@code false} to leave it
         */
        default boolean menu(String trigger) {
            return true;
        }

        /**
         * Moves the modal menu's own selection; the level's row selection does not move while the
         * menu is open.
         *
         * @param delta {@code -1} for up, {@code 1} for down
         * @return {@code true} to keep the view open
         */
        default boolean menuNavigate(int delta) {
            return true;
        }

        /**
         * Receives the text the operator typed at the filter bar.
         *
         * @param text the filter text, never {@code null}
         */
        default void filter(String text) {
            // A level that does not filter ignores the text.
        }
    }

    private final Terminal terminal;
    private final TuiLayout layout;
    private final String locale;
    private final AtomicBoolean alternateActive = new AtomicBoolean();
    private final AtomicBoolean restored = new AtomicBoolean(true);
    private final AtomicBoolean stopping = new AtomicBoolean();
    private @Nullable Display activeDisplay;
    private final AtomicReference<@Nullable Attributes> savedAttributes = new AtomicReference<>();
    private final AtomicReference<@Nullable Thread> shutdownHook = new AtomicReference<>();
    private final AtomicBoolean suspended = new AtomicBoolean();
    private final AtomicBoolean redrawRequested = new AtomicBoolean();
    private final AtomicBoolean interruptRequested = new AtomicBoolean();
    private final AtomicBoolean stoppingForSignal = new AtomicBoolean();
    private List<TuiLayout.PlacedLink> drawnLinks = List.of();
    private boolean filterMode;
    private final StringBuilder filterBuffer = new StringBuilder();
    private Runnable suspender = TuiScreenDriver::suspendProcess;

    /**
     * @param terminal the terminal to draw on
     * @param locale   the interface locale
     */
    public TuiScreenDriver(Terminal terminal, String locale) {
        this(terminal, locale, false, Style.enabled());
    }

    /**
     * @param terminal the terminal to draw on
     * @param locale   the interface locale
     * @param ascii    whether the locale is not UTF-8, so the view renders the ASCII table
     */
    public TuiScreenDriver(Terminal terminal, String locale, boolean ascii) {
        this(terminal, locale, ascii, Style.enabled());
    }

    /**
     * @param terminal the terminal to draw on
     * @param locale   the interface locale
     * @param ascii    whether the locale is not UTF-8, so the view renders the ASCII table
     * @param style    the colour roles and weights the terminal and its environment allow
     */
    public TuiScreenDriver(Terminal terminal, String locale, boolean ascii, Style style) {
        this.terminal = Objects.requireNonNull(terminal, "terminal");
        this.locale = MessageCatalogue.normalizeLocale(locale);
        this.layout = new TuiLayout(this.locale, ascii, Objects.requireNonNull(style, "style"));
    }

    /**
     * Decides whether a full-screen view may open on this terminal and under this machine
     * configuration, and names the reason when it may not.
     *
     * <p>It opens only on an interactive terminal whose type is not {@code dumb}, when
     * {@code console.full_screen} of {@code machine-config.json} is not {@code false} (the default
     * is {@code true}), and when the terminal is at least {@code minColumns} wide. {@code NO_COLOR}
     * does not keep the view from opening: it switches only the role colours off, leaving bold and
     * reverse video to the rows and the faint rule. A role colour is drawn only on a one- or
     * two-cell glyph, every text runs in the default foreground, and the selected row is plain
     * reverse video.
     *
     * <p>The reasons are checked in the order the operator can act on them: the process's terminal
     * attachment, the terminal's type, the machine configuration, and its width. The same verdict
     * decides the greeting's hint, the console hand-off, and the refusal line of a requested verb.
     *
     * @param context    the operator context
     * @param terminal   the terminal the view would draw on
     * @param minColumns the narrowest width the view accepts
     * @return the verdict, with the first applicable reason when the view may not open
     */
    public static FullScreenAvailability availability(OperatorContext context, Terminal terminal,
                        int minColumns) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(terminal, "terminal");
        if (!context.isInteractiveTerminal()) {
            return FullScreenAvailability.refused(FullScreenAvailability.Reason.NON_INTERACTIVE);
        }
        var type = terminal.getType();
        var capability = TerminalCapability.forEnvironment(context.isInteractiveTerminal(),
                            context.environment(), type);
        if (type == null || !capability.attributesEnabled()) {
            return FullScreenAvailability.refused(FullScreenAvailability.Reason.DUMB_TERMINAL);
        }
        if (!fullScreenConfigured(context)) {
            return FullScreenAvailability.refused(FullScreenAvailability.Reason.CONFIGURED_OFF);
        }
        if (terminal.getColumns() < minColumns) {
            return FullScreenAvailability.refused(FullScreenAvailability.Reason.TOO_NARROW);
        }
        if (terminal.getRows() < TuiLayout.MIN_ROWS) {
            return FullScreenAvailability.refused(FullScreenAvailability.Reason.TOO_SMALL);
        }
        return FullScreenAvailability.open();
    }

    /**
     * Decides whether a full-screen view may open.
     *
     * @param context    the operator context
     * @param terminal   the terminal the view would draw on
     * @param minColumns the narrowest width the view accepts
     * @return {@code true} when the view may open
     */
    public static boolean canOpenFullScreen(OperatorContext context, Terminal terminal, int minColumns) {
        return availability(context, terminal, minColumns).available();
    }

    /**
     * Prints the one catalogue line naming why a requested full-screen view cannot open. The caller
     * keeps the scrollback output; the line only tells the operator that the fallback is not a
     * broken view but a terminal or configuration verdict.
     *
     * @param context      the operator context
     * @param err          the writer of the refusal line
     * @param availability the verdict of {@link #availability}
     */
    public static void printUnavailable(OperatorContext context, PrintWriter err,
                        FullScreenAvailability availability, TuiLayout.View view, int actualColumns) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(err, "err");
        Objects.requireNonNull(availability, "availability");
        err.println(unavailableLine(context.clientEnvironment().locale(), view, availability, actualColumns));
        err.flush();
    }

    /**
     * Formats the refusal line of one full-screen view on this terminal: a too-narrow line names
     * the width the view needs and the width the terminal has; every other reason uses its own
     * catalogue line.
     *
     * @param locale        the interface locale
     * @param view          the full-screen view
     * @param availability  the verdict
     * @param actualColumns the terminal's width in cells
     * @return the refusal line
     */
    public static String unavailableLine(String locale, TuiLayout.View view, FullScreenAvailability availability,
                        int actualColumns) {
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(view, "view");
        Objects.requireNonNull(availability, "availability");
        if (availability.reason() != FullScreenAvailability.Reason.TOO_NARROW) {
            return MessageCatalogue.format(locale, availability.messageKey(), Map.of());
        }
        var key = switch (view) {
            case SYSTEM -> "operator.system.too_narrow";
            case OVERVIEW -> "operator.overview.too_narrow";
            default -> "operator.tui.unavailable.too_narrow";
        };
        return MessageCatalogue.format(locale, key, Map.of(
                            "needed", TuiLayout.needed(view), "actual", Math.max(0, actualColumns)));
    }

    /**
     * Reads {@code console.full_screen} from {@code machine-config.json}. A missing file, a
     * malformed file, or a value that is not a boolean falls back to the default {@code true}.
     *
     * @param context the operator context
     * @return the configured value, or {@code true}
     */
    static boolean fullScreenConfigured(OperatorContext context) {
        try {
            var raw = context.directFiles().readMachineConfig();
            if (raw.isEmpty()) {
                return true;
            }
            var root = JsonTree.asObject(JsonTree.parse(raw.get()));
            if (root != null && root.get("console") instanceof Map<?, ?> console) {
                return !(console.get("full_screen") instanceof Boolean enabled) || enabled;
            }
        }
        catch (IOException _) {
            // An unreadable or malformed machine configuration keeps the compiled default.
        }
        return true;
    }

    /**
     * Runs the drawing loop until the handler returns {@code false} or the input ends.
     *
     * @param renderer the source of the next screen
     * @param handler  the receiver of the keys
     * @return how the run ended
     * @throws IOException if the terminal cannot be written or read
     */
    public Result run(Renderer renderer, KeyHandler handler) throws IOException {
        Objects.requireNonNull(renderer, "renderer");
        Objects.requireNonNull(handler, "handler");
        if (terminal.getColumns() < TuiLayout.needed(TuiLayout.View.OVERVIEW)) {
            terminal.writer().println(layout.text(unavailableLine(locale, TuiLayout.View.OVERVIEW,
                                FullScreenAvailability.refused(FullScreenAvailability.Reason.TOO_NARROW),
                                terminal.getColumns())));
            terminal.writer().flush();
            return Result.TOO_NARROW;
        }
        if (terminal.getRows() < TuiLayout.MIN_ROWS) {
            terminal.writer().println(layout.text(layout.style().paint(Style.Role.ATTENTION,
                                MessageCatalogue.format(locale, "operator.tui.unavailable.too_small", Map.of()))));
            terminal.writer().flush();
            return Result.TOO_SMALL;
        }

        var previousAttributes = terminal.enterRawMode();
        savedAttributes.set(previousAttributes);
        var previousWinch = terminal.handle(Terminal.Signal.WINCH, _ -> {
            // The loop resizes and redraws on its next turn; the handler only has to exist so the
            // signal does not reach the default, which would interrupt the process.
        });
        var previousTstp = terminal.handle(Terminal.Signal.TSTP, _ -> suspendOnSignal());
        boolean alternate = false;
        try {
            alternate = true;
            stopping.set(false);
            interruptRequested.set(false);
            enterAlternate();
            var display = new Display(terminal, true);
            activeDisplay = display;
            var reader = new BindingReader(terminal.reader());
            TuiLevel.@Nullable Kind keyMapKind = null;
            KeyMap<TuiKeyAction> keyMap = keyMap(TuiLevel.Kind.OVERVIEW);
            TuiScreen previous = null;
            int previousColumns = -1;
            int previousRows = -1;
            boolean running = true;
            while (running && !stopping.get()) {
                if (redrawRequested.getAndSet(false)) {
                    previous = null;
                    display.reset();
                }
                display.resize(terminal);
                var screen = renderer.screen().withFilterEditing(filterMode);
                if (screen.kind() != keyMapKind) {
                    keyMap = keyMap(screen.kind());
                    keyMapKind = screen.kind();
                }
                int columns = terminal.getColumns();
                int rows = terminal.getRows();
                previous = renderIfChanged(display, screen, previous, previousColumns, previousRows);
                previousColumns = columns;
                previousRows = rows;
                int peeked = terminal.reader().peek(POLL_MILLIS);
                if (peeked != NonBlockingReader.READ_EXPIRED) {
                    var turn = readInput(peeked, reader, screen, keyMap, handler, previous);
                    previous = turn.previous();
                    running = turn.running();
                }
            }
        } finally {
            activeDisplay = null;
            if (alternate) {
                restore();
            }
            terminal.setAttributes(previousAttributes);
            terminal.handle(Terminal.Signal.WINCH, previousWinch);
            terminal.handle(Terminal.Signal.TSTP, previousTstp);
            terminal.flush();
        }
        return interruptRequested.get() ? Result.INTERRUPTED : Result.LEFT;
    }

    private Turn readInput(int peeked, BindingReader reader, TuiScreen screen, KeyMap<TuiKeyAction> keyMap,
                        KeyHandler handler, TuiScreen previous) throws IOException {
        if (peeked == NonBlockingReader.EOF) {
            return new Turn(previous, false);
        }
        if (filterMode) {
            return readFilterTurn(reader, handler);
        }
        if (peeked == 3) {
            var consumed = terminal.reader().read();
            interruptRequested.set(consumed == 3);
            return new Turn(previous, consumed < 0);
        }
        if (peeked == 26) {
            var consumed = terminal.reader().read();
            if (consumed != 26) {
                return new Turn(previous, consumed >= 0);
            }
            leaveForSuspend();
            suspender.run();
            resumeAfterSuspend();
            return new Turn(null, true);
        }
        return readTurn(reader, screen, keyMap, handler, previous);
    }

    private void leaveForSuspend() {
        terminal.puts(InfoCmp.Capability.keypad_local);
        terminal.puts(InfoCmp.Capability.cursor_normal);
        terminal.puts(InfoCmp.Capability.exit_ca_mode);
        terminal.flush();
        alternateActive.set(false);
        restoreAttributes();
    }

    private void resumeAfterSuspend() {
        var raw = terminal.enterRawMode();
        savedAttributes.set(raw);
        enterAlternate();
        var display = activeDisplay;
        if (display != null) {
            display.reset();
        }
        redrawRequested.set(true);
    }

    private void suspendOnSignal() {
        if (!stoppingForSignal.compareAndSet(false, true)) {
            return;
        }
        try {
            leaveForSuspend();
            terminal.handle(Terminal.Signal.TSTP, Terminal.SignalHandler.SIG_DFL);
            suspender.run();
        } finally {
            terminal.handle(Terminal.Signal.TSTP, _ -> suspendOnSignal());
            resumeAfterSuspend();
            stoppingForSignal.set(false);
        }
    }

    private Turn readFilterTurn(BindingReader reader, KeyHandler handler) throws IOException {
        int character = reader.readCharacter();
        if (character == 3) {
            filterMode = false;
            interruptRequested.set(true);
            return new Turn(null, false);
        }
        if (character == 26) {
            filterMode = false;
            handler.filter("");
            leaveForSuspend();
            suspender.run();
            resumeAfterSuspend();
            return new Turn(null, true);
        }
        if (character == 27) {
            return filterEscapeTurn(handler);
        }
        if (character == '\r' || character == '\n') {
            filterMode = false;
            handler.filter(filterBuffer.toString());
            return new Turn(null, true);
        }
        if (character == 127 || character == 8) {
            deleteFilterCharacter(handler);
            return new Turn(null, true);
        }
        if (character >= 32) {
            filterBuffer.appendCodePoint(character);
            handler.filter(filterBuffer.toString());
        }
        return new Turn(null, true);
    }

    private Turn filterEscapeTurn(KeyHandler handler) throws IOException {
        if (terminal.reader().peek(20) >= 0) {
            consumeEscapeSequence();
            return new Turn(null, true);
        }
        filterMode = false;
        handler.filter("");
        return new Turn(null, true);
    }

    private void deleteFilterCharacter(KeyHandler handler) {
        if (filterBuffer.isEmpty()) {
            return;
        }
        filterBuffer.deleteCharAt(filterBuffer.length() - 1);
        if (!filterBuffer.isEmpty()
                            && Character.isHighSurrogate(filterBuffer.charAt(filterBuffer.length() - 1))) {
            filterBuffer.deleteCharAt(filterBuffer.length() - 1);
        }
        handler.filter(filterBuffer.toString());
    }

    private void consumeEscapeSequence() throws IOException {
        var first = terminal.reader().read();
        if (first != '[' && first != 'O') {
            return;
        }
        while (terminal.reader().peek(20) >= 0) {
            var next = terminal.reader().read();
            if (next >= 64 && next <= 126) {
                return;
            }
        }
    }

    /**
     * Reads and dispatches one turn of the view: an open menu owns the keys, otherwise the level's
     * key map does. A handler that suspends the view draws a full frame next.
     *
     * @param reader   the binding reader of the terminal
     * @param screen   the screen of the turn
     * @param keyMap   the key map of the level
     * @param handler  the receiver of the keys
     * @param previous the screen drawn before, or {@code null}
     * @return the screen to remember and whether the view stays open
     */
    private Turn readTurn(BindingReader reader, TuiScreen screen,
                        KeyMap<TuiKeyAction> keyMap, KeyHandler handler, @Nullable TuiScreen previous) {
        var menu = screen.menu();
        if (menu != null) {
            var binding = reader.readBinding(menuKeyMap(menu), null, false);
            if (binding == null) {
                return new Turn(previous, true);
            }
            suspended.set(false);
            boolean keep = dispatchMenu(handler, menu, binding);
            return new Turn(suspended.get() ? null : previous, keep);
        }
        var action = reader.readBinding(keyMap, null, false);
        if (action == null || action == TuiKeyAction.IGNORE || !boundOn(screen.kind(), action)) {
            return new Turn(previous, true);
        }
        if (action == TuiKeyAction.FILTER) {
            filterMode = true;
            filterBuffer.setLength(0);
            filterBuffer.append(screen.filter());
            return new Turn(null, true);
        }
        suspended.set(false);
        boolean keep = handler.handle(action);
        return new Turn(suspended.get() ? null : previous, keep);
    }

    /**
     * What one turn of the view decided.
     *
     * @param previous the screen to remember for the next diff, or {@code null} to draw a full frame
     * @param running  whether the view stays open
     */
    private record Turn(@Nullable TuiScreen previous, boolean running) {
    }

    private @Nullable TuiScreen renderIfChanged(Display display, TuiScreen screen,
                        @Nullable TuiScreen previous, int previousColumns, int previousRows) {
        int columns = terminal.getColumns();
        int rows = terminal.getRows();
        if (screen.equals(previous) && columns == previousColumns && rows == previousRows) {
            return previous;
        }
        var frame = layout.frame(screen, columns, rows);
        // A level that loses or gains rows (a closed node, a hidden token panel) must redraw every
        // line: Display's diff only moves the tail and would leave the old, longer body in place.
        // The same holds for a level change: the new level's rows, footer and header have nothing
        // in common with the previous one, so the whole frame is written again. A reset makes the
        // next update a full frame.
        if (previous == null || previous.kind() != screen.kind()
                            || previous.rows().size() != screen.rows().size()
                            || previous.help() != screen.help()
                            || !Objects.equals(previous.menu(), screen.menu())
                            // The diff leaves a cell that reads the same as it is, its link included.
                            || !samePlaces(frame.links(), drawnLinks)) {
            display.reset();
        }
        display.update(frame.lines(), 0);
        clearBehindTheSelection(frame.lines(), columns);
        drawLinks(frame.links());
        return screen;
    }

    /** The selection changes the attributes of a linked word, which is written anew with every frame anyway. */
    private static boolean samePlaces(List<TuiLayout.PlacedLink> links, List<TuiLayout.PlacedLink> drawn) {
        return places(links).equals(places(drawn));
    }

    private static List<List<Object>> places(List<TuiLayout.PlacedLink> links) {
        return links.stream().map(link -> List.<Object>of(link.line(), link.column(), link.text().toString(), link.url())).toList();
    }

    /**
     * Clears the last column behind every inverted line. The layout leaves that column empty, and
     * {@link Display} goes to the next line with a blank there in the attributes of the line: behind the
     * selected row it is inverted, and as no line owns it, it stayed when the selection went on (CR2-351).
     */
    private void clearBehindTheSelection(List<AttributedString> lines, int columns) {
        terminal.writer().write("\u001b7");
        terminal.puts(InfoCmp.Capability.exit_attribute_mode);
        for (int index = 0; index < lines.size(); index++) {
            var line = lines.get(index);
            if (line.length() > 0 && AttributedStyle.DEFAULT.inverse().equals(line.styleAt(line.length() - 1))) {
                terminal.puts(InfoCmp.Capability.cursor_address, index, columns - 1);
                terminal.puts(InfoCmp.Capability.clr_eol);
            }
        }
        terminal.writer().write("\u001b8");
        terminal.flush();
    }

    /**
     * Writes the words that are links once more, as hyperlinks (OSC 8). {@link Display} knows no links and
     * counts their sequence as text, so they are written beside it, and the cursor returns to where it left it.
     */
    private void drawLinks(List<TuiLayout.PlacedLink> links) {
        drawnLinks = links;
        if (links.isEmpty() || !layout.linksEnabled()) {
            return;
        }
        var out = terminal.writer();
        out.write("\u001b7");
        for (var link : links) {
            terminal.puts(InfoCmp.Capability.cursor_address, link.line(), link.column());
            out.write("\u001b]8;;" + link.url() + "\u001b\\" + link.text().toAnsi(terminal) + "\u001b]8;;\u001b\\");
        }
        out.write("\u001b8");
        terminal.flush();
    }

    private void enterAlternate() {
        if (alternateActive.compareAndSet(false, true)) {
            restored.set(false);
            registerShutdownHook();
        }
        terminal.puts(InfoCmp.Capability.enter_ca_mode);
        terminal.puts(InfoCmp.Capability.cursor_invisible);
        terminal.puts(InfoCmp.Capability.keypad_xmit);
        terminal.flush();
    }

    private void suspend(Display display) {
        terminal.puts(InfoCmp.Capability.keypad_local);
        terminal.puts(InfoCmp.Capability.cursor_normal);
        terminal.puts(InfoCmp.Capability.exit_ca_mode);
        terminal.flush();
        // The alternate screen is left here; a later restore must not leave it a second time.
        alternateActive.set(false);
        display.reset();
    }

    private void resume(Display display) {
        enterAlternate();
        display.reset();
    }

    private void restore() {
        restoreImmediately();
        removeShutdownHook();
    }

    /**
     * Leaves the alternate screen, shows the cursor again, restores the keypad mode, and restores
     * the terminal attributes the raw mode replaced. This is the path the shutdown hook runs on the
     * JVM's shutdown thread, so it is idempotent: the normal exit and the hook may race, and the
     * closed terminal's failure to take the attributes back is swallowed rather than turning a
     * clean exit into a failed one.
     *
     * <p>The flag is the idempotence latch: the first caller writes the sequences, every later
     * caller returns without touching the terminal. A run that opens the alternate screen again
     * clears the latch.
     */
    void restoreImmediately() {
        if (!restored.compareAndSet(false, true)) {
            return;
        }
        stopping.set(true);
        try {
            // A suspended view already left the alternate screen: writing the sequences again would
            // send exit_ca_mode twice for one screen.
            if (alternateActive.compareAndSet(true, false)) {
                terminal.puts(InfoCmp.Capability.keypad_local);
                terminal.puts(InfoCmp.Capability.cursor_normal);
                terminal.puts(InfoCmp.Capability.exit_ca_mode);
            }
            terminal.flush();
        } finally {
            restoreAttributes();
        }
    }

    private void restoreAttributes() {
        var attributes = savedAttributes.get();
        if (attributes == null) {
            return;
        }
        try {
            terminal.setAttributes(attributes);
        } catch (IllegalStateException _) {
            // The terminal was already closed; there is no attribute state left to restore.
        }
    }

    /**
     * Registers the shutdown hook that restores the terminal when the process is interrupted or
     * terminated with {@code SIGINT} or {@code SIGTERM}. A hook cannot be added while the JVM is
     * already shutting down; the {@code finally} of {@link #run} still restores the terminal in
     * that case.
     */
    private void registerShutdownHook() {
        // A view that resumes registers again; the previous hook must not stay registered.
        removeShutdownHook();
        var hook = new Thread(this::restoreImmediately, "tui-terminal-restore");
        shutdownHook.set(hook);
        try {
            Runtime.getRuntime().addShutdownHook(hook);
        } catch (IllegalStateException _) {
            shutdownHook.set(null);
        }
    }

    /**
     * Removes the shutdown hook after a clean exit. The JVM refuses the removal while it shuts
     * down, and then the hook is already running or has run; the idempotence latch keeps the two
     * paths from writing the sequences twice.
     */
    private void removeShutdownHook() {
        var hook = shutdownHook.getAndSet(null);
        if (hook == null) {
            return;
        }
        try {
            Runtime.getRuntime().removeShutdownHook(hook);
        } catch (IllegalStateException _) {
            // The JVM is already shutting down; the hook restores, or has restored, the terminal.
        }
    }

    /**
     * @return {@code true} while the shutdown hook of an open view is registered
     */
    boolean shutdownHookRegistered() {
        return shutdownHook.get() != null;
    }

    private static boolean boundOn(TuiLevel.Kind kind, TuiKeyAction action) {
        return TuiKeyRegistry.bindings(kind).stream().anyMatch(binding -> binding.action() == action);
    }

    /**
     * Runs a dialogue while the view is suspended: the alternate screen is left, the cursor is
     * shown again, and the dialogue owns the terminal; on return the view enters the alternate
     * screen again and the next turn draws a full frame, because the screen's content is gone.
     * A dialogue that ended the view through {@link #stop()} is not re-entered: the run restores the
     * terminal itself.
     *
     * <p>The handler calls this from inside {@link KeyHandler#handle(TuiKeyAction)} or
     * {@link KeyHandler#menu(String)}. Outside a running view the task simply runs.
     *
     * <p>What the dialogue left on the screen stays until a key is pressed; one that printed nothing
     * returns to the view at once.
     *
     * @param task the dialogue; it answers whether it printed something the person has to read
     */
    public void suspendFor(BooleanSupplier task) {
        Objects.requireNonNull(task, "task");
        var display = activeDisplay;
        if (display == null) {
            task.getAsBoolean();
            return;
        }
        suspend(display);
        var printed = false;
        try {
            printed = task.getAsBoolean();
        } finally {
            suspended.set(true);
            if (printed && !stopping.get()) {
                waitForKey();
            }
            if (!stopping.get()) {
                resume(display);
            }
        }
    }

    /**
     * Keeps what a suspended act printed on the screen until a key is pressed, because the view covers it
     * when it returns, and says so. The rest of a key that sends several characters is taken with it, so
     * that none of them reaches the view; a key pressed after it is the view's.
     */
    private void waitForKey() {
        terminal.writer().println(layout.text(MessageCatalogue.format(locale, "operator.tui.press_key", Map.of())));
        terminal.flush();
        try {
            var reader = terminal.reader();
            int key = reader.read();
            if (key == INTERRUPT_KEY) {
                interruptRequested.set(true);
                stopping.set(true);
                return;
            }
            if (key == ESCAPE_KEY) {
                skipEscapeSequence(reader);
            }
        } catch (IOException _) {
            // The terminal ended: there is nothing left to hold for.
        }
    }

    /**
     * Takes the rest of one key that began with Escape: after {@code [} up to the final character of the
     * sequence, after {@code O} the one character behind it, else the character Alt was pressed with.
     * An interrupt is no part of a key and ends the view.
     */
    private void skipEscapeSequence(NonBlockingReader reader) throws IOException {
        int introducer = nextPart(reader);
        if (introducer == ESCAPE_KEY) {
            // Alt with an arrow key, as some terminals send it.
            introducer = nextPart(reader);
        }
        if (introducer == 'O') {
            nextPart(reader);
            return;
        }
        int part = introducer == '[' ? nextPart(reader) : -1;
        if (part == '[') {
            // A function key of the Linux console.
            nextPart(reader);
            return;
        }
        while (part >= ' ' && part < '@') {
            part = nextPart(reader);
        }
    }

    /**
     * @return the next character of the key, or a negative value when none follows or an interrupt does,
     *         which stays unread
     */
    private static int nextPart(NonBlockingReader reader) throws IOException {
        int next = reader.peek(AMBIGUOUS_TIMEOUT_MILLIS);
        return next < 0 || next == INTERRUPT_KEY ? -1 : reader.read(AMBIGUOUS_TIMEOUT_MILLIS);
    }

    /**
     * Leaves the view after the turn that is running: a dialogue the operator interrupted ends the
     * program instead of returning to the view it was opened from, so the interrupt status of the
     * exit-code table reaches the shell.
     */
    public void stop() {
        stopping.set(true);
    }

    /**
     * @return whether the view is being left, so that nothing needs to be read for it any more
     */
    public boolean isStopping() {
        return stopping.get();
    }

    private KeyMap<String> menuKeyMap(TuiMenu menu) {
        var map = new KeyMap<String>();
        map.setAmbiguousTimeout(AMBIGUOUS_TIMEOUT_MILLIS);
        bindMenuCapability(map, MENU_UP, InfoCmp.Capability.key_up);
        bindMenuCapability(map, MENU_DOWN, InfoCmp.Capability.key_down);
        for (var entry : menu.entries()) {
            map.bindIfNotBound(entry.trigger(), entry.trigger());
        }
        bindAltSequences(map, MENU_IGNORE);
        map.bind(MENU_CLOSE, ESCAPE);
        map.bindIfNotBound(MENU_CLOSE, "a");
        map.bind(MENU_ENTER, "\r");
        map.bindIfNotBound(MENU_ENTER, "\n");
        return map;
    }

    private static void bindAltSequences(KeyMap<String> map, String ignored) {
        for (char letter = 'a'; letter <= 'z'; letter++) {
            map.bind(ignored, ESCAPE + letter);
            map.bind(ignored, ESCAPE + Character.toUpperCase(letter));
        }
    }

    private static void bindAltSequences(TuiKeyAction ignored, KeyMap<TuiKeyAction> map) {
        for (char letter = 'a'; letter <= 'z'; letter++) {
            map.bind(ignored, ESCAPE + letter);
            map.bind(ignored, ESCAPE + Character.toUpperCase(letter));
        }
    }

    private void bindMenuCapability(KeyMap<String> map, String target, InfoCmp.Capability capability) {
        var sequence = KeyMap.key(terminal, capability);
        if (sequence != null && !sequence.isEmpty()) {
            map.bind(target, sequence);
        }
    }

    private static boolean dispatchMenu(KeyHandler handler, TuiMenu menu, String binding) {
        return switch (binding) {
            case MENU_CLOSE -> handler.menu("");
            case MENU_UP -> handler.menuNavigate(-1);
            case MENU_DOWN -> handler.menuNavigate(1);
            case MENU_IGNORE -> true;
            case MENU_ENTER -> {
                var selected = menu.selected();
                yield selected == null || handler.menu(selected.trigger());
            }
            default -> handler.menu(binding);
        };
    }

    KeyMap<TuiKeyAction> keyMap(TuiLevel.Kind kind) {
        var map = new KeyMap<TuiKeyAction>();
        // A lone Esc is also the prefix of the arrow and page sequences; the terminal sends a
        // sequence in one write, so a short wait tells them apart without a visible lag on Esc.
        map.setAmbiguousTimeout(AMBIGUOUS_TIMEOUT_MILLIS);
        // The capability sequences come first: a lone Esc is their prefix, and a binding that is
        // already a prefix would keep bindIfNotBound from adding the longer arrow sequence.
        bindCapability(map, TuiKeyAction.MOVE_UP, InfoCmp.Capability.key_up);
        bindCapability(map, TuiKeyAction.MOVE_DOWN, InfoCmp.Capability.key_down);
        bindCapability(map, TuiKeyAction.PAGE_UP, InfoCmp.Capability.key_ppage);
        bindCapability(map, TuiKeyAction.PAGE_DOWN, InfoCmp.Capability.key_npage);
        bindCapability(map, TuiKeyAction.OPEN, InfoCmp.Capability.key_enter);
        bindCapability(map, TuiKeyAction.BACK, InfoCmp.Capability.key_left);
        bindCapability(map, TuiKeyAction.OPEN, InfoCmp.Capability.key_right);
        for (var binding : TuiKeyRegistry.bindings(kind)) {
            map.bindIfNotBound(binding.action(), binding.trigger());
        }
        bindAltSequences(TuiKeyAction.IGNORE, map);
        return map;
    }

    private void bindCapability(KeyMap<TuiKeyAction> map, TuiKeyAction action, InfoCmp.Capability capability) {
        var sequence = KeyMap.key(terminal, capability);
        if (sequence != null && !sequence.isEmpty()) {
            map.bind(action, sequence);
        }
    }

    /**
     * Replaces the suspend action of {@code Ctrl+Z}, which by default stops this process with
     * {@code SIGTSTP} and returns when the operator resumes it with {@code fg}.
     *
     * @param suspender the suspend action
     */
    void setSuspender(Runnable suspender) {
        this.suspender = Objects.requireNonNull(suspender, "suspender");
    }

    private static void suspendProcess() {
        try {
            new ProcessBuilder("/bin/kill", "-TSTP", String.valueOf(ProcessHandle.current().pid()))
                                .inheritIO().start().waitFor();
        } catch (IOException | InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * @return the terminal the driver draws on
     */
    public Terminal terminal() {
        return terminal;
    }

    /**
     * @return the layout of the driver
     */
    public TuiLayout layout() {
        return layout;
    }
}
