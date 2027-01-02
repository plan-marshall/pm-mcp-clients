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

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.terminal.impl.DumbTerminal;
import org.jline.terminal.spi.SystemStream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.PmVersion;
import de.planmarshall.api.runtime.RuntimeAccess;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.operator.layout.OperatorLayout;

/**
 * What an operator command takes from its process: the environment and the user's home directory,
 * whether the process is attached to an interactive terminal, the client environment, the security
 * gate, the operator state directory, and the runtime clients built from them. Tests pass their own.
 */
public final class OperatorContext {

    /** Supplies or builds a JLine terminal. */
    @FunctionalInterface
    public interface TerminalProvider {
        /**
         * @return the terminal instance
         * @throws IOException on terminal creation failure
         */
        Terminal createTerminal() throws IOException;
    }

    /** Opens an external browser window or tab. */
    @FunctionalInterface
    public interface BrowserOpener {
        /**
         * @param uri the URI to open
         * @throws IOException on failure
         */
        void open(URI uri) throws IOException;
    }

    private final Map<String, String> environment;
    private final Path userHome;
    private final boolean interactiveTerminal;
    private final ClientEnvironment clientEnvironment;
    private final OperatorGate gate;
    private final OperatorStateDirectory stateDirectory;
    private final DirectFileAccess directFiles;
    private final TerminalProvider terminalProvider;
    private final AtomicInteger measuredColumns = new AtomicInteger();
    private final BrowserOpener browserOpener;
    private final boolean browserInjected;
    private final Clock clock;
    private final Path workingDirectory;
    private final ConsoleNoticeBuffer noticeBuffer = new ConsoleNoticeBuffer();
    private final ConsoleNoticeHold noticeHold = new ConsoleNoticeHold();
    private final List<Consumer<EntryFlow.PairingCode>> pairingHolders = new CopyOnWriteArrayList<>();
    private final NeedsListSession needsListSession = new NeedsListSession();
    private final AtomicBoolean consoleActive = new AtomicBoolean(false);
    private final Deque<Terminal> scopedTerminals = new ArrayDeque<>();

    /**
     * Creates an operator context assuming an interactive terminal and capturing client environment.
     *
     * @param environment the process environment
     * @param userHome    the user's home directory
     */
    public OperatorContext(Map<String, String> environment, Path userHome) {
        this(environment, userHome, true);
    }

    /**
     * Creates an operator context with explicit terminal interactivity flag.
     *
     * @param environment         the process environment
     * @param userHome            the user's home directory
     * @param interactiveTerminal {@code true} if attached to an interactive terminal
     */
    public OperatorContext(Map<String, String> environment, Path userHome, boolean interactiveTerminal) {
        this(environment, userHome, interactiveTerminal, ClientEnvironment.capture(environment));
    }

    /**
     * Creates an operator context with full explicit configuration.
     *
     * @param environment         the process environment
     * @param userHome            the user's home directory
     * @param interactiveTerminal {@code true} if attached to an interactive terminal
     * @param clientEnvironment   the captured client environment
     */
    public OperatorContext(Map<String, String> environment, Path userHome, boolean interactiveTerminal,
                        ClientEnvironment clientEnvironment) {
        this(environment, userHome, interactiveTerminal, clientEnvironment, null, null, null);
    }

    /**
     * Creates an operator context with terminal provider and browser opener injection.
     *
     * @param environment         the process environment
     * @param userHome            the user's home directory
     * @param interactiveTerminal {@code true} if attached to an interactive terminal
     * @param clientEnvironment   the captured client environment
     * @param terminalProvider    provider for JLine terminal, {@code null} for default
     * @param browserOpener       browser opener, {@code null} for default
     */
    public OperatorContext(Map<String, String> environment, Path userHome, boolean interactiveTerminal,
                        ClientEnvironment clientEnvironment, @Nullable TerminalProvider terminalProvider, @Nullable BrowserOpener browserOpener) {
        this(environment, userHome, interactiveTerminal, clientEnvironment, terminalProvider, browserOpener, Clock.systemDefaultZone());
    }

    /**
     * Creates an operator context with full injection including clock.
     *
     * @param environment         the process environment
     * @param userHome            the user's home directory
     * @param interactiveTerminal {@code true} if attached to an interactive terminal
     * @param clientEnvironment   the captured client environment
     * @param terminalProvider    provider for JLine terminal, {@code null} for default
     * @param browserOpener       browser opener, {@code null} for default
     * @param clock               the clock to use, {@code null} for {@link Clock#systemDefaultZone()}
     */
    public OperatorContext(Map<String, String> environment, Path userHome, boolean interactiveTerminal,
                        ClientEnvironment clientEnvironment, @Nullable TerminalProvider terminalProvider,
                        @Nullable BrowserOpener browserOpener, @Nullable Clock clock) {
        this(environment, userHome, interactiveTerminal, clientEnvironment,
                            new Seams(terminalProvider, browserOpener, clock));
    }

    /**
     * What a test injects into a context: the terminal, the browser and the clock.
     *
     * @param terminalProvider provider for JLine terminal, {@code null} for default
     * @param browserOpener    browser opener, {@code null} for default
     * @param clock            the clock to use, {@code null} for {@link Clock#systemDefaultZone()}
     * @param workingDirectory the directory the verb treats as the working directory, {@code null}
     *                         for the process working directory
     */
    record Seams(@Nullable TerminalProvider terminalProvider, @Nullable BrowserOpener browserOpener,
    @Nullable Clock clock, @Nullable Path workingDirectory) {

        Seams(@Nullable TerminalProvider terminalProvider, @Nullable BrowserOpener browserOpener,
                            @Nullable Clock clock) {
            this(terminalProvider, browserOpener, clock, null);
        }
    }

    OperatorContext(Map<String, String> environment, Path userHome, boolean interactiveTerminal,
                        ClientEnvironment clientEnvironment, Seams seams) {
        var injectedTerminal = seams.terminalProvider();
        var injectedBrowser = seams.browserOpener();
        var injectedClock = seams.clock();
        this.environment = Map.copyOf(Objects.requireNonNull(environment, "environment"));
        this.userHome = Objects.requireNonNull(userHome, "userHome");
        this.interactiveTerminal = interactiveTerminal;
        this.clientEnvironment = Objects.requireNonNull(clientEnvironment, "clientEnvironment");
        this.gate = new OperatorGate(this);
        this.stateDirectory = OperatorStateDirectory.resolve(environment, userHome);
        this.directFiles = new DirectFileAccess(paths());
        this.terminalProvider = injectedTerminal != null ? injectedTerminal
                            : () -> defaultTerminal(interactiveTerminal);
        this.browserInjected = injectedBrowser != null;
        this.browserOpener = injectedBrowser != null ? injectedBrowser : OperatorContext::defaultBrowserOpen;
        this.clock = injectedClock != null ? injectedClock : Clock.systemDefaultZone();
        this.workingDirectory = seams.workingDirectory() != null ? seams.workingDirectory().toAbsolutePath().normalize()
                            : Path.of("").toAbsolutePath();
    }

    /** @return the context of the running process */
    static OperatorContext system() {
        var console = System.console();
        var interactive = console != null && console.isTerminal();
        var context = new OperatorContext(System.getenv(), Path.of(System.getProperty("user.home")), interactive);
        if (interactive) {
            context.measureTerminal();
        }
        return context;
    }

    /**
     * Reads the width of the process's terminal once, from the stream itself and without opening a
     * terminal: a terminal opened only to be measured asks the emulator for its modes and starts a
     * reader on the standard input, which takes the first key typed at the prompt of the terminal
     * that a verb or the console opens afterwards.
     */
    void measureTerminal() {
        measureTerminal(OperatorContext::systemStreamWidth);
    }

    /**
     * @param streamWidth what reports the columns of the terminal behind the standard output, or a
     *                    value below one where there is none
     */
    void measureTerminal(IntSupplier streamWidth) {
        measuredColumns.set(Math.max(0, streamWidth.getAsInt()));
    }

    /**
     * @return the columns of the terminal behind the standard output as the system reports them, or
     *         {@code 0} where it is none or no provider can ask
     */
    private static int systemStreamWidth() {
        for (var name : List.of(TerminalBuilder.PROP_PROVIDER_FFM, TerminalBuilder.PROP_PROVIDER_EXEC)) {
            try {
                var provider = org.jline.terminal.spi.TerminalProvider.load(name);
                var width = provider.isSystemStream(SystemStream.Output)
                                    ? provider.systemStreamWidth(SystemStream.Output)
                                    : 0;
                if (width > 0) {
                    return width;
                }
            } catch (IOException | LinkageError | UnsupportedOperationException | IllegalCallerException _) {
                // This provider cannot ask on this platform: the next one, else COLUMNS or no width.
            }
        }
        return 0;
    }

    /**
     * The width printed lines are wrapped to ({@code 03-dialogues.adoc#terminal}): that of the
     * terminal lent to this context, else the one measured at the start of the process, else what
     * {@code COLUMNS} names.
     *
     * @return the width in cells, or {@code 0} when none is known: the writer then keeps every line
     *         whole, and only a caller that needs a number takes 80 ({@code AsciiOutput.columns})
     */
    public int printedColumns() {
        var scoped = scopedTerminal();
        if (scoped != null && scoped.getColumns() > 0) {
            return scoped.getColumns();
        }
        var measured = measuredColumns.get();
        return measured > 0 ? measured : AsciiOutput.columns(environment);
    }

    /**
     * The height of the terminal a printed block must fit, as {@link #printedColumns()} gives its
     * width: that of the terminal lent to this context, else what {@code LINES} names. The process's
     * terminal is not measured for it: the stream reports its width alone, and a terminal opened to
     * be measured takes the first key typed afterwards ({@link #measureTerminal()}).
     *
     * @return the height in rows, or {@code 0} when none is known: a pipe has no screen
     */
    public int printedRows() {
        var scoped = scopedTerminal();
        if (scoped != null && scoped.getRows() > 0) {
            return scoped.getRows();
        }
        return AsciiOutput.named(environment, "LINES");
    }

    /** @return the process environment */
    public Map<String, String> environment() {
        return environment;
    }

    /** @return the user's home directory */
    public Path userHome() {
        return userHome;
    }

    /** @return {@code true} if attached to an interactive terminal */
    public boolean isInteractiveTerminal() {
        return interactiveTerminal;
    }

    /** @return the captured client environment */
    public ClientEnvironment clientEnvironment() {
        return clientEnvironment;
    }

    /** @return the operator gate for security verifications */
    public OperatorGate gate() {
        return gate;
    }

    /** @return the state directory manager */
    public OperatorStateDirectory stateDirectory() {
        return stateDirectory;
    }

    /** @return the buffer holding notices while a full-screen view is active */
    public ConsoleNoticeBuffer noticeBuffer() {
        return noticeBuffer;
    }

    /**
     * @return {@code true} when running inside an interactive PmConsole session
     */
    public boolean isConsoleActive() {
        return consoleActive.get();
    }

    /**
     * @param active whether a PmConsole session is running
     */
    public void setConsoleActive(boolean active) {
        consoleActive.set(active);
    }

    /** @return the direct file access enforcer */
    public DirectFileAccess directFiles() {
        return directFiles;
    }

    /** @return the machine paths */
    public MachinePaths paths() {
        return MachinePaths.resolve(environment, userHome, MachinePaths.Os.current());
    }

    /** @return the clock of this context */
    public Clock clock() {
        return clock;
    }

    /**
     * Names one who holds the open pairing code: a console, whose own {@code web} commands show and
     * copy it. Outside a console nobody holds it. Every console of this context is told, so a second
     * one, started from the first, takes nothing away from it.
     *
     * @param holder told every pairing code a verb of this context issues
     */
    void onPairingIssued(Consumer<EntryFlow.PairingCode> holder) {
        pairingHolders.add(Objects.requireNonNull(holder, "holder"));
    }

    /**
     * Tells the holders of the open pairing code that a verb issued one: the runtime keeps one open
     * code, so the one before it no longer works.
     *
     * @param pairing the code just issued, with the URL it was shown with
     */
    void pairingIssued(EntryFlow.PairingCode pairing) {
        pairingHolders.forEach(holder -> holder.accept(pairing));
    }

    /** @return the hold of what the event stream prints while a line dialogue of the console reads */
    ConsoleNoticeHold noticeHold() {
        return noticeHold;
    }

    /** @return the console session's memory of the last printed needs list */
    public NeedsListSession needsListSession() {
        return needsListSession;
    }

    /** @return the directory the verb treats as its working directory */
    public Path workingDirectory() {
        return workingDirectory;
    }

    /**
     * @param startOnDemand {@code true} to start the runtime when none answers
     * @return the runtime client of this command
     * @throws IOException if the client cannot be set up
     */
    public RuntimeClient runtime(boolean startOnDemand) throws IOException {
        var headers = Map.of(
                            "User-Agent", "pm-operator/" + PmVersion.current(),
                            "Accept-Language", clientEnvironment.locale());
        return RuntimeAccess.local(environment, userHome, headers, startOnDemand,
                            () -> OperatorLayout.current(environment).runtimeExecutable());
    }

    /**
     * @return the normalized client locale
     */
    public String locale() {
        return clientEnvironment.locale();
    }

    /**
     * Creates or returns the JLine terminal.
     *
     * <p>While a scoped terminal is set, this is that terminal: the console, and every full-screen
     * verb, lend their terminal to the commands they dispatch, so a nested verb and the dialogues it
     * opens draw and read on the terminal that already owns the process instead of opening a second
     * one (which JLine falls back to a dumb terminal for, and which a typed {@code Ctrl+C} never
     * reaches). Every direct CLI run has no scope and gets the provider's terminal as before.
     *
     * @return the terminal instance
     * @throws IOException on creation failure
     */
    public Terminal createTerminal() throws IOException {
        var scoped = scopedTerminal();
        return scoped != null ? scoped : terminalProvider.createTerminal();
    }

    /**
     * Lends a terminal to the commands dispatched until {@link #clearTerminal(Terminal)}: the caller
     * keeps ownership and closes it, the commands only draw on it. The scopes nest, because a view
     * that a
     * console dispatched lends the same terminal to the dialogue it opens.
     *
     * @param terminal the terminal the nested commands use
     */
    public void useTerminal(Terminal terminal) {
        Objects.requireNonNull(terminal, "terminal");
        synchronized (scopedTerminals) {
            scopedTerminals.push(terminal);
        }
    }

    /**
     * Withdraws the innermost scoped terminal, which must be the one the caller lent:
     * {@link #createTerminal()} uses the next one, or the provider when no scope remains.
     *
     * @param terminal the terminal the caller set with {@link #useTerminal(Terminal)}
     * @throws IllegalStateException when the innermost scope is another terminal: popping it would
     *                               hand the caller's terminal to whoever comes next
     */
    public void clearTerminal(Terminal terminal) {
        synchronized (scopedTerminals) {
            if (scopedTerminals.peek() != terminal) {
                throw new IllegalStateException("the terminal to withdraw is not the innermost scope");
            }
            scopedTerminals.poll();
        }
    }

    /**
     * A terminal a nested command draws on, closed only when this context owns it. A command inside
     * a console or a full-screen view gets the lent terminal and leaves it open for the caller that
     * owns it; a command run on its own gets a terminal of its own, which the lease closes.
     */
    public final class TerminalLease implements AutoCloseable {

        private final Terminal leased;

        private TerminalLease(Terminal leased) {
            this.leased = leased;
        }

        /** @return the terminal to draw on */
        public Terminal terminal() {
            return leased;
        }

        @Override
        public void close() throws IOException {
            if (ownsTerminal(leased)) {
                leased.close();
            }
        }
    }

    /**
     * Opens the terminal a nested command reads from, with the ownership guard its closer needs.
     *
     * @return the lease, to be closed with the command
     * @throws IOException on terminal creation failure
     */
    public TerminalLease openTerminal() throws IOException {
        return new TerminalLease(createTerminal());
    }

    /**
     * @return the innermost scoped terminal, or {@code null} when no scope is set
     */
    @Nullable
    Terminal scopedTerminal() {
        synchronized (scopedTerminals) {
            return scopedTerminals.peek();
        }
    }

    /**
     * @return the terminal type of the innermost terminal lent to this context, or {@code null}
     *         when no terminal is scoped
     */
    @Nullable
    String activeTerminalType() {
        var scoped = scopedTerminal();
        return scoped != null ? scoped.getType() : null;
    }

    /**
     * Tells whether this context created the terminal and must close it, as opposed to one lent by
     * {@link #useTerminal(Terminal)}. Every {@code finally} that closes a terminal consults this
     * predicate, so a nested verb never closes the console's or a view's terminal.
     *
     * @param terminal the terminal a command obtained from {@link #createTerminal()}
     * @return {@code true} when the caller owns the terminal and must close it
     */
    public boolean ownsTerminal(@Nullable Terminal terminal) {
        if (terminal == null) {
            return false;
        }
        synchronized (scopedTerminals) {
            // Every scope counts, not only the innermost: a terminal an outer scope lent is
            // still not this context's to close.
            return !scopedTerminals.contains(terminal);
        }
    }

    /**
     * @return the browser opener instance
     */
    public BrowserOpener browserOpener() {
        return browserOpener;
    }

    /**
     * Opens the given URI in an external browser.
     *
     * @param uri the URI to open
     * @throws IOException on failure
     */
    public void openBrowser(URI uri) throws IOException {
        browserOpener.open(uri);
    }

    private static Terminal defaultTerminal(boolean interactive) throws IOException {
        if (!interactive) {
            // JLine 4.7 short-circuits provider loading and does not retry a non-system terminal
            // without streams; build the headless dumb terminal directly.
            return new DumbTerminal("pm-operator", Terminal.TYPE_DUMB, InputStream.nullInputStream(),
                                OutputStream.nullOutputStream(), StandardCharsets.UTF_8);
        }
        return TerminalBuilder.builder()
                            .system(true)
                            .ffm(true)
                            .dumb(true)
                            .encoding(StandardCharsets.UTF_8)
                            .stdinEncoding(StandardCharsets.UTF_8)
                            .stdoutEncoding(StandardCharsets.UTF_8)
                            .stderrEncoding(StandardCharsets.UTF_8)
                            .build();
    }

    /**
     * @return whether a browser can open here as far as the client knows before it tries: never on a
     *         machine without a screen
     */
    boolean canOpenBrowser() {
        return browserInjected || !withoutScreen();
    }

    private static boolean withoutScreen() {
        return Boolean.getBoolean("pm.test.no.browser")
                            || System.getenv("PM_TEST_NO_BROWSER") != null
                            || GraphicsEnvironment.isHeadless();
    }

    static void defaultBrowserOpen(URI uri) throws IOException {
        if (withoutScreen()) {
            throw new IOException("Headless or non-desktop environment: browser not supported");
        }
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(uri);
            return;
        }
        var os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("mac")) {
            new ProcessBuilder("/usr/bin/open", uri.toString()).start();
        } else if (os.contains("win")) {
            var systemRoot = System.getenv("SystemRoot");
            var rundll = systemRoot != null ? systemRoot + "\\System32\\rundll32.exe" : "C:\\Windows\\System32\\rundll32.exe";
            new ProcessBuilder(rundll, "url.dll,FileProtocolHandler", uri.toString()).start();
        } else {
            new ProcessBuilder("/usr/bin/xdg-open", uri.toString()).start();
        }
    }
}
