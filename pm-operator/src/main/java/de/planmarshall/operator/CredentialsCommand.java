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
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.ConsentKind;
import de.planmarshall.api.onboarding.MachineSettingsRecord;
import de.planmarshall.operator.tui.Glyphs;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator credentials}: the operator's credential acts (02-operator-channel.adoc#operator-credential-cli).
 * {@code rotate <credential_key>} replaces the secret of an existing entry and keeps its kind and
 * its other fields; {@code set <credential_key>} writes an entry of another kind under the same key;
 * {@code status} reports an entry without revealing the secret; {@code remove} retires it.
 *
 * <p>A secret is read with the echo off into a {@code char[]} ({@link SecretReader}) that is cleared
 * after the request and never reaches an argument, the history or a log. {@code putSecret} converts it
 * at one place: the request body is JSON text, and neither the {@code String} nor the body can be cleared.
 */
@Command(name = "credentials", description = "The operator's credential acts.",
                    subcommands = {
                                        CredentialsCommand.RotateCommand.class,
                                        CredentialsCommand.SetCommand.class,
                                        CredentialsCommand.StatusCommand.class,
                                        CredentialsCommand.RemoveCommand.class,
                                        CredentialsCommand.VerifyCommand.class,
                                        CredentialsCommand.MigrateCommand.class
                    })
@OperatorVerb
@SuppressWarnings("java:S1075")
public final class CredentialsCommand implements Callable<Integer> {

    static final String PATH = "/api/v1/credentials/";
    /** What Ctrl+C at one of the prompts names. */
    private static final String LABEL = "operator.dialogue.label.credentials";
    private static final String SECRET = "secret";
    private static final String KIND = "kind";
    private static final String PROJECT = "project";
    private static final String STATUS = "status";
    private static final String MODE = "mode";
    private static final String ROTATE = "rotate";
    private static final String CREDENTIALS = "credentials";
    private static final String KEY = "key";
    private static final String STORED = "operator.credentials.stored";
    private static final String REMOVED = "operator.credentials.removed";
    private static final String FAILED = "operator.credentials.failed";
    private static final String READ_FAILED = "operator.credentials.read_failed";
    private static final String SECRET_EMPTY = "operator.credentials.secret_empty";
    private static final String NOT_PRESENT = "operator.credentials.not_present";
    private static final String REASON = "reason";
    private static final String COUNT = "count";
    private static final String KIND_LABEL = "operator.credentials.kind";
    private static final String NO_EXPIRY = "operator.settings.tokens.no_expiry";

    /** The verb label a refusal of {@code credentials remove} names. */
    private static final String VERB_REMOVE = "credentials remove";

    private final OperatorContext context;

    @Spec
    CommandSpec spec = CommandSpec.create();

    /** The kind of the entry, for {@code set}; {@code null} keeps the entry's own. */
    @Nullable
    String entryKind;

    /** The project scope, or {@code null} for the machine. */
    @Nullable
    String projectScope;

    /** Non-interactive run. */
    boolean noInput;

    /** Whether the status read was refused: its line is already on stderr and the verb exits 1. */
    private boolean statusFailed;

    CredentialsCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() {
        spec.commandLine().usage(spec.commandLine().getOut());
        return 0;
    }

    private String locale() {
        return context.clientEnvironment().locale();
    }

    private static String path(String key) {
        return PATH + OperatorUrlUtil.encodePathSegment(key);
    }

    /**
     * Reads the entry's status. A refused read prints its line, with the refusal's text as the
     * cause, on stderr and marks the read as failed, so the verb exits instead of reading the
     * refusal as an absent entry.
     *
     * @param err the verb's error output
     * @param key the credential key
     * @return the status, or {@code null} when the entry is absent or the read failed
     * @throws IOException on transport failure
     */
    @Nullable
    private Map<String, Object> readStatus(PrintWriter err, String key) throws IOException {
        var response = context.runtime(true).send(HttpRequest.get(path(key)));
        if (response.status() == 200) {
            return JsonTree.asObject(JsonTree.parse(response.body()));
        }
        if (response.status() == 404) {
            return null;
        }
        var locale = locale();
        err.println(MessageCatalogue.format(locale, "operator.credentials.status_failed",
                            Map.of(KEY, key, REASON, new OperatorRefusedException(CREDENTIALS, response)
                                                .message(locale))));
        err.flush();
        statusFailed = true;
        return null;
    }

    private static boolean isPresent(@Nullable Map<String, Object> status) {
        if (status == null) {
            return false;
        }
        var wire = JsonTree.string(status, STATUS);
        return "present".equalsIgnoreCase(wire) || "verified".equalsIgnoreCase(wire)
                            || "unverified".equalsIgnoreCase(wire) || "expiring".equalsIgnoreCase(wire);
    }

    private void printHeader(PrintWriter out, String key, String mode, @Nullable Map<String, Object> status) {
        var locale = locale();
        var title = MessageCatalogue.format(locale, "onboard.settings.credential.title",
                            Map.of("mode", mode, "key", key));
        out.println(MessageCatalogue.format(locale, "operator.credentials.header", Map.of("title", title)));
        out.println("  " + pad(MessageCatalogue.format(locale, "operator.credentials.entry", Map.of()))
                            + MessageCatalogue.format(locale, "operator.credentials.entry_value",
                            Map.of(KEY, key, "providers", providerHint(status, locale))));
        out.println("  " + pad(MessageCatalogue.format(locale, ROTATE.equals(mode)
                            ? "operator.credentials.rotate" : "operator.credentials.replace", Map.of()))
                            + MessageCatalogue.format(locale, ROTATE.equals(mode)
                                                ? "operator.credentials.rotate_value" : "operator.credentials.replace_value",
                            Map.of()));
        out.println("  " + pad(MessageCatalogue.format(locale, "operator.credentials.now", Map.of()))
                            + MessageCatalogue.format(locale, "operator.credentials.now_value",
                            Map.of("kind", kindOf(status, locale),
                                                "expiry", OperatorStyle.paintWarning(expiryOf(status, locale),
                                                                    OperatorStyle.of(context)))));
        out.println("  " + MessageCatalogue.format(locale, "operator.credentials.store_hint",
                            Map.of("store", storeHint(status, locale))));
        out.flush();
    }

    private static String pad(String label) {
        return String.format("%-12s", label);
    }

    private static String kindOf(@Nullable Map<String, Object> status, String locale) {
        var kind = status != null ? JsonTree.string(status, "kind") : null;
        return kind != null && !kind.isBlank() ? kind : MessageCatalogue.format(locale, "common.none", Map.of());
    }

    private String expiryOf(@Nullable Map<String, Object> status, String locale) {
        if (status == null) {
            return MessageCatalogue.format(locale, NO_EXPIRY, Map.of());
        }
        if (Boolean.TRUE.equals(JsonTree.bool(status, "expired"))) {
            return expiredText(status, locale);
        }
        var expiry = JsonTree.string(status, "expiry");
        if (expiry != null && !expiry.isBlank()) {
            return expiryValueText(status, expiry, locale);
        }
        var days = JsonTree.integer(status, "expires_in_days");
        if (days != null) {
            return MessageCatalogue.format(locale, "operator.settings.tokens.expires", Map.of("days", days));
        }
        return MessageCatalogue.format(locale, NO_EXPIRY, Map.of());
    }

    private String expiryValueText(Map<String, Object> status, String expiry, String locale) {
        try {
            var remaining = Duration.between(context.clock().instant(), Instant.parse(expiry));
            if (remaining.isNegative() || remaining.isZero()) {
                return expiredText(status, locale);
            }
            var days = Math.max(1, (remaining.toSeconds() + 86_399) / 86_400);
            return MessageCatalogue.format(locale, "operator.settings.tokens.expires", Map.of("days", days));
        } catch (DateTimeParseException _) {
            return MessageCatalogue.format(locale, NO_EXPIRY, Map.of());
        }
    }

    private static String expiredText(Map<String, Object> status, String locale) {
        var held = JsonTree.integer(status, "held_plans");
        var text = held != null
                            ? MessageCatalogue.format(locale, "operator.settings.tokens.expired",
                            Map.of(COUNT, held))
                            : MessageCatalogue.format(locale, "operator.settings.tokens.expired_unknown", Map.of());
        return MessageCatalogue.format(locale, "operator.settings.tokens.warned", Map.of("text", text));
    }

    private static String providerHint(@Nullable Map<String, Object> status, String locale) {
        var provider = status != null ? JsonTree.string(status, "provider") : null;
        if (provider != null && !provider.isBlank()) {
            return provider;
        }
        var tokenPath = status != null ? JsonTree.string(status, "token_path") : null;
        return tokenPath != null && !tokenPath.isBlank()
                            ? tokenPath
                            : MessageCatalogue.format(locale, "common.none", Map.of());
    }

    private static String storeWire(@Nullable Map<String, Object> status) {
        var path = status != null ? JsonTree.string(status, "token_path") : null;
        return path == null || path.isBlank() ? "os" : path;
    }

    private static String storeHint(@Nullable Map<String, Object> status, String locale) {
        var wire = storeWire(status);
        if ("os".equalsIgnoreCase(wire)) {
            return MessageCatalogue.format(locale, "operator.credentials.store_os", Map.of());
        }
        return wire;
    }

    private int store(PrintWriter out, PrintWriter err, String key, String mode, boolean yes,
                        @Nullable Map<String, Object> status) throws IOException {
        var locale = locale();
        if (noInput) {
            // The secret is read at the terminal, never from an argument: no input is no store.
            out.println(MessageCatalogue.format(locale, "operator.credentials.no_input", Map.of()));
            out.flush();
            return ConfigAspectRun.EXIT_MISSING_INPUT;
        }
        try (var lease = context.openTerminal()) {
            var terminal = lease.terminal();
            if (!ROTATE.equals(mode) && (entryKind == null || entryKind.isBlank())) {
                entryKind = askKind(terminal, out);
                if (entryKind == null) {
                    return notStored(out, locale);
                }
            }
            return readAndStore(out, err, new StoreRequest(key, mode, yes, status, locale), terminal);
        }
    }

    private record StoreRequest(String key, String mode, boolean yes,
    @Nullable Map<String, Object> status, String locale) {
    }

    private static int notStored(PrintWriter out, String locale) {
        out.println(MessageCatalogue.format(locale, "operator.credentials.store_not_stored", Map.of()));
        out.flush();
        return ConfigAspectRun.EXIT_MISSING_INPUT;
    }

    private int readAndStore(PrintWriter out, PrintWriter err, StoreRequest request, Terminal terminal)
                        throws IOException {
        var locale = request.locale();
        char[] secret;
        try {
            secret = SecretReader.read(terminal, out, locale);
        } catch (UserInterruptException _) {
            // The interrupt at the secret prompt is the exit-code table's 130 as well.
            throw StartPrompt.InterruptException.announcedAt(out, locale, LABEL);
        } catch (IOException e) {
            return ConfigCommand.refuse(err, MessageCatalogue.format(locale, READ_FAILED,
                                Map.of(REASON, TerminalSanitizer.sanitize(e.getMessage()))));
        }
        try {
            if (secret == null) {
                return notStored(out, locale);
            }
            if (secret.length == 0) {
                return ConfigCommand.refuse(err, MessageCatalogue.format(locale, READ_FAILED,
                                    Map.of(REASON, MessageCatalogue.format(locale, SECRET_EMPTY, Map.of()))));
            }
            var stopped = request.yes() ? null : confirmStore(out, terminal, locale);
            if (stopped != null) {
                return stopped;
            }
            return putSecret(out, err, request, terminal, secret);
        } finally {
            SecretReader.dispose(secret);
        }
    }

    private @Nullable Integer confirmStore(PrintWriter out, Terminal terminal, String locale) {
        var confirmation = confirm(out, terminal,
                            MessageCatalogue.format(locale, "operator.credentials.store_confirm", Map.of()));
        if (confirmation == Confirmation.NO_INPUT) {
            out.println(MessageCatalogue.format(locale, "operator.credentials.store_stopped", Map.of()));
            out.flush();
            return ConfigAspectRun.EXIT_MISSING_INPUT;
        }
        if (confirmation == Confirmation.BACK) {
            out.println(MessageCatalogue.format(locale, "operator.credentials.store_not_stored", Map.of()));
            out.flush();
            return 0;
        }
        return null;
    }

    private int putSecret(PrintWriter out, PrintWriter err, StoreRequest request, Terminal terminal,
                        char[] secret) throws IOException {
        var body = new LinkedHashMap<String, Object>();
        body.put(MODE, request.mode());
        body.put(SECRET, new String(secret));
        if (entryKind != null && !entryKind.isBlank()) {
            body.put(KIND, entryKind);
        }
        if (projectScope != null && !projectScope.isBlank()) {
            body.put(PROJECT, projectScope);
        }
        var response = context.runtime(true).send(
                            HttpRequest.json("PUT", path(request.key()), JsonTree.write(body)));
        return reportStored(out, err, request.key(), response, storeWire(request.status()), projectScope, terminal);
    }

    /**
     * Asks the token's kind before the secret where {@code --kind} was not given.
     *
     * @param terminal the terminal to ask on
     * @param out      the verb's output
     * @return {@code fine-grained} or {@code classic}, or {@code null} when the input ended
     */
    private @Nullable String askKind(Terminal terminal, PrintWriter out) {
        var reader = LineReaderBuilder.builder().terminal(terminal).build();
        var locale = locale();
        var prompt = AsciiOutput.text(context,
                            MessageCatalogue.format(locale, "operator.credentials.kind_prompt", Map.of()));
        for (int attempt = 0; attempt < 3; attempt++) {
            String line;
            try {
                line = reader.readLine(prompt);
            } catch (UserInterruptException _) {
                throw StartPrompt.InterruptException.announcedAt(out, locale, LABEL);
            } catch (EndOfFileException _) {
                return null;
            }
            if (line == null) {
                return null;
            }
            var answer = line.trim();
            if ("1".equals(answer) || "fine-grained".equalsIgnoreCase(answer)) {
                out.println(MessageCatalogue.format(locale, KIND_LABEL, Map.of()) + "  "
                                    + MessageCatalogue.format(locale, "operator.credentials.kind_fine_grained",
                                    Map.of()));
                out.flush();
                return "fine-grained";
            }
            if ("2".equals(answer) || "classic".equalsIgnoreCase(answer)) {
                out.println(MessageCatalogue.format(locale, KIND_LABEL, Map.of()) + "  "
                                    + MessageCatalogue.format(locale, "operator.credentials.kind_classic",
                                    Map.of()));
                out.flush();
                return "classic";
            }
        }
        return null;
    }

    private int reportStored(PrintWriter out, PrintWriter err, String key, HttpResponse response, String store,
                        @Nullable String project, Terminal terminal) throws IOException {
        var locale = locale();
        if (response.status() != 200 && response.status() != 201 && response.status() != 204) {
            err.println(MessageCatalogue.format(locale, FAILED,
                                Map.of(KEY, key, REASON, new OperatorRefusedException(CREDENTIALS, response)
                                                    .message(locale))));
            err.flush();
            return PmOperator.EXIT_FAILURE;
        }
        var dropped = 0;
        try {
            var json = JsonTree.asObject(JsonTree.parse(response.body()));
            var count = json != null ? JsonTree.integer(json, "derived_tokens_dropped") : null;
            dropped = count != null ? count : 0;
        } catch (IOException _) {
            // a body-less 204 is fine
        }
        out.println(MessageCatalogue.format(locale, STORED,
                            Map.of(KEY, key, COUNT, dropped)));
        out.flush();
        if (project != null && !project.isBlank()) {
            // A project's token is checked where its project work runs; the machine check is not it.
            return 0;
        }
        return verifyProviders(out, err, key, store, null, terminal);
    }

    /**
     * Runs the provider check the design follows a stored token with
     * ({@code 08-transcripts-later.adoc:262-273}) through the machine onboarding's later run: the
     * providers that use the key report their lines, and the last line names the plans that go on.
     * A check that fails prints the failure and leaves the hold as it is.
     *
     * @param out   the verb's output
     * @param key   the credential key whose providers are checked
     * @param store the store the secret was written to
     * @return the exit code
     * @throws IOException on transport failure
     */
    private int verifyProviders(PrintWriter out, PrintWriter err, String key, String store,
                        @Nullable String project, Terminal terminal) throws IOException {
        var locale = locale();
        var hasConsent = hasVerifyConsent(err, locale);
        if (hasConsent == null) {
            return PmOperator.EXIT_FAILURE;
        }
        if (hasConsent) {
            printRememberedConsent(out, locale);
        }
        var facts = new LinkedHashMap<String, String>();
        facts.put("current", store);
        facts.put("key", key);
        var outcome = ConfigAspectRun.runFor(context, out, err, CREDENTIALS, project,
                            new ConfigAspectRun.Answers(facts, hasConsent ? List.of("verify_providers") : List.of(),
                                                false, false, false, noInput),
                            terminal);
        if (outcome.exitCode() != 0) {
            return outcome.exitCode();
        }
        if (outcome.left()) {
            // The provider check asked for consent and the operator left: nothing was verified.
            out.println(MessageCatalogue.format(locale, "operator.credentials.verify_stopped", Map.of(KEY, key)));
            out.flush();
            return ConfigAspectRun.EXIT_MISSING_INPUT;
        }
        var reported = outcome.facts();
        var failure = verificationFailure(outcome, reported, key, locale);
        if (failure != null) {
            return refusedVerify(err, locale, failure);
        }
        printVerified(out, locale, key, reported);
        return 0;
    }

    private @Nullable Boolean hasVerifyConsent(PrintWriter err, String locale) throws IOException {
        MachineSettingsRecord settings;
        try {
            settings = new ConfigCommand(context).readSettingsQuiet();
        } catch (OperatorRefusedException e) {
            RefusalRenderer.render(err, locale, e, OperatorStyle.of(context));
            return null;
        }
        return settings != null
                            && settings.consents().stream().anyMatch(c -> c.kind() == ConsentKind.VERIFY_PROVIDERS);
    }

    private static void printRememberedConsent(PrintWriter out, String locale) {
        out.println(Glyphs.CHECK + " " + MessageCatalogue.format(locale, "common.consent.remembered",
                            Map.of("action", MessageCatalogue.format(locale,
                                                "common.consent.kind.verify_providers", Map.of()))));
        out.flush();
    }

    private static @Nullable String verificationFailure(ConfigAspectRun.Outcome outcome,
                        Map<String, Object> reported, String key, String locale) {
        if ("providers.failed".equals(outcome.lastStateId())
                            || Boolean.TRUE.equals(reported.get("failed"))
                            || reported.containsKey("cause")) {
            // A failed check is the verb's refusal: it goes to stderr with its cause, stdout carries none.
            // A check that names no cause still gets one: the catalogue's, never an empty reason.
            var cause = TerminalSanitizer.sanitize(Objects.toString(reported.get("cause"), "")).strip();
            return cause.isEmpty()
                                ? MessageCatalogue.format(locale, "operator.credentials.verify_no_cause", Map.of())
                                : cause;
        }
        if (reported.get("key") instanceof String subject && !subject.isBlank()
                            && !subject.equalsIgnoreCase(key)) {
            return MessageCatalogue.format(locale, "operator.credentials.verify_wrong_key",
                                Map.of("reported", subject, KEY, key));
        }
        if (!"providers.verified".equals(outcome.lastStateId())
                            && !Boolean.TRUE.equals(reported.get("verified"))
                            && !Boolean.TRUE.equals(reported.get("ready"))) {
            return MessageCatalogue.format(locale, "operator.credentials.verify_no_result", Map.of());
        }
        return null;
    }

    private static void printVerified(PrintWriter out, String locale, String key, Map<String, Object> reported) {
        var plans = reported.get("plans") instanceof String text ? TerminalSanitizer.sanitizeLine(text) : "";
        var line = new StringBuilder(Glyphs.CHECK + " ").append(MessageCatalogue.format(locale,
                            "onboard.settings.credential.verified", Map.of(KEY, key)));
        if (!plans.isBlank()) {
            line.append(' ').append(MessageCatalogue.format(locale,
                                "onboard.settings.credential.plans_go_on",
                                Map.of(COUNT, plans.split(",").length, "plans", plans)));
        }
        out.println(line);
        out.flush();
    }

    private static int refusedVerify(PrintWriter err, String locale, String reason) {
        return ConfigCommand.refuse(err, Glyphs.CROSS + " " + MessageCatalogue.format(locale,
                            "operator.credentials.verify_failed", Map.of(REASON, reason)));
    }

    /** What the operator answered at a confirmation; everything but the literal yes is no yes. */
    private enum Confirmation {
        YES, BACK, NO_INPUT
    }

    private Confirmation confirm(PrintWriter out, Terminal terminal, String question) {
        var locale = locale();
        var reader = LineReaderBuilder.builder().terminal(terminal).build();
        try {
            var line = reader.readLine(AsciiOutput.text(context, question));
            if (line == null) {
                return Confirmation.NO_INPUT;
            }
            var yes = MessageCatalogue.format(locale, "operator.key.yes", Map.of());
            return yes.equalsIgnoreCase(line.trim()) ? Confirmation.YES : Confirmation.BACK;
        } catch (UserInterruptException _) {
            // The interrupt is the exit-code table's 130, not a declined confirmation.
            throw StartPrompt.InterruptException.announcedAt(out, locale, LABEL);
        } catch (EndOfFileException _) {
            return Confirmation.NO_INPUT;
        }
    }

    @Command(name = "rotate", description = "Replaces the secret of an existing credential entry.")
    @OperatorVerb
    static final class RotateCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Credential key")
        String key = "";

        @Option(names = "--project", description = "Project scope")
        @Nullable
        String project;

        @Option(names = {"-y", "--yes"}, description = "Store without the confirmation")
        boolean yes;

        @Option(names = "--no-input", description = "Non-interactive run")
        boolean noInput;

        RotateCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            var command = new CredentialsCommand(context);
            command.noInput = noInput;
            command.projectScope = project;
            var status = command.readStatus(spec.commandLine().getErr(), key);
            if (command.statusFailed) {
                return PmOperator.EXIT_FAILURE;
            }
            if (!isPresent(status)) {
                return ConfigCommand.refuse(spec.commandLine().getErr(),
                                    MessageCatalogue.format(command.locale(), NOT_PRESENT, Map.of(KEY, key)));
            }
            command.printHeader(out, key, ROTATE, status);
            return command.store(out, spec.commandLine().getErr(), key, ROTATE, yes, status);
        }
    }

    @Command(name = "set", description = "Writes an entry of another kind under the same key.")
    @OperatorVerb
    static final class SetCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Credential key")
        String key = "";

        @Option(names = "--kind", description = "Kind of the token, e.g. fine-grained")
        @Nullable
        String kind;

        @Option(names = "--project", description = "Project scope")
        @Nullable
        String project;

        @Option(names = {"-y", "--yes"}, description = "Store without the confirmation")
        boolean yes;

        @Option(names = "--no-input", description = "Non-interactive run")
        boolean noInput;

        SetCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            var command = new CredentialsCommand(context);
            command.noInput = noInput;
            command.entryKind = kind;
            command.projectScope = project;
            var status = command.readStatus(spec.commandLine().getErr(), key);
            if (command.statusFailed) {
                return PmOperator.EXIT_FAILURE;
            }
            command.printHeader(out, key, "set", status);
            if (kind != null && !kind.isBlank()) {
                out.println(MessageCatalogue.format(command.locale(), KIND_LABEL, Map.of())
                                    + "  " + TerminalSanitizer.sanitize(kind));
            }
            out.flush();
            return command.store(out, spec.commandLine().getErr(), key, "set", yes, status);
        }
    }

    @Command(name = "status", description = "Reports an entry without revealing the secret.")
    @OperatorVerb
    static final class StatusCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Credential key")
        String key = "";

        StatusCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            var out = spec.commandLine().getOut();
            var command = new CredentialsCommand(context);
            var status = command.readStatus(spec.commandLine().getErr(), key);
            if (command.statusFailed) {
                return PmOperator.EXIT_FAILURE;
            }
            if (!isPresent(status)) {
                return ConfigCommand.refuse(spec.commandLine().getErr(),
                                    MessageCatalogue.format(command.locale(), NOT_PRESENT, Map.of(KEY, key)));
            }
            out.println(MessageCatalogue.format(command.locale(), "operator.credentials.entry",
                                Map.of()) + "  " + providerHint(status, command.locale()));
            out.flush();
            return 0;
        }
    }

    @Command(name = "remove", description = "Retires a credential entry.")
    @OperatorVerb
    static final class RemoveCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Credential key")
        String key = "";

        @Option(names = {"-y", "--yes"}, description = "Remove without the confirmation")
        boolean yes;

        @Option(names = "--no-input", description = "Non-interactive run")
        boolean noInput;

        RemoveCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            if (!yes) {
                var stopped = confirmRemoval(out);
                if (stopped != null) {
                    return stopped;
                }
            }
            var response = context.runtime(true).send(new HttpRequest("DELETE", path(key), Map.of(), new byte[0]));
            if (response.status() == 200 || response.status() == 204) {
                out.println(MessageCatalogue.format(context.clientEnvironment().locale(),
                                    REMOVED, Map.of(KEY, key)));
                out.flush();
                return 0;
            }
            var err = spec.commandLine().getErr();
            var locale = context.clientEnvironment().locale();
            err.println(MessageCatalogue.format(locale, "operator.credentials.remove_failed",
                                Map.of(KEY, key, REASON, new OperatorRefusedException(VERB_REMOVE, response)
                                                    .message(locale))));
            err.flush();
            return PmOperator.EXIT_FAILURE;
        }

        private @Nullable Integer confirmRemoval(PrintWriter out) throws IOException {
            var locale = context.clientEnvironment().locale();
            if (noInput) {
                return notRemoved(out, locale, ConfigAspectRun.EXIT_MISSING_INPUT);
            }
            Confirmation confirmation;
            try (var lease = context.openTerminal()) {
                confirmation = new CredentialsCommand(context).confirm(out, lease.terminal(),
                                    MessageCatalogue.format(locale, "operator.credentials.remove_confirm",
                                                        Map.of(KEY, TerminalSanitizer.sanitizeLine(key))));
            }
            if (confirmation == Confirmation.YES) {
                return null;
            }
            return notRemoved(out, locale, confirmation == Confirmation.NO_INPUT ? ConfigAspectRun.EXIT_MISSING_INPUT : 0);
        }

        private static int notRemoved(PrintWriter out, String locale, int exitCode) {
            out.println(MessageCatalogue.format(locale, "operator.credentials.not_removed", Map.of()));
            out.flush();
            return exitCode;
        }
    }

    @Command(name = "verify", description = "Verifies the providers that use a credential entry.")
    @OperatorVerb
    static final class VerifyCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Credential key")
        String key = "";

        @Option(names = "--project", description = "Project scope")
        @Nullable
        String project;

        VerifyCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            var err = spec.commandLine().getErr();
            var command = new CredentialsCommand(context);
            command.projectScope = project;
            var status = command.readStatus(err, key);
            if (command.statusFailed) {
                return PmOperator.EXIT_FAILURE;
            }
            if (!isPresent(status)) {
                return ConfigCommand.refuse(err,
                                    MessageCatalogue.format(command.locale(), NOT_PRESENT, Map.of(KEY, key)));
            }
            try (var lease = context.openTerminal()) {
                return command.verifyProviders(out, err, key, storeWire(status), command.projectScope,
                                    lease.terminal());
            }
        }
    }

    @Command(name = "migrate", description = "Moves the credential store to os or file.")
    @OperatorVerb
    static final class MigrateCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Target store: os or file")
        String store = "";

        @Option(names = "--no-input", description = "Non-interactive run")
        boolean noInput;

        MigrateCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            if (!"os".equals(store) && !"file".equals(store)) {
                var err = spec.commandLine().getErr();
                err.println(MessageCatalogue.format(context.clientEnvironment().locale(),
                                    "operator.credentials.migrate_usage", Map.of()));
                err.flush();
                return 2;
            }
            var facts = new LinkedHashMap<String, String>();
            facts.put("current", store);
            var answers = new ConfigAspectRun.Answers(facts, List.of(), false, false, false, noInput);
            var outcome = ConfigAspectRun.runFor(context, spec.commandLine().getOut(),
                                spec.commandLine().getErr(), CREDENTIALS, answers);
            return outcome.left() ? ConfigAspectRun.EXIT_MISSING_INPUT : outcome.exitCode();
        }
    }
}
