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
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.entry.WebCredentialResource;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.ConsentKind;
import de.planmarshall.api.onboarding.MachineCredentialStatus;
import de.planmarshall.api.onboarding.MachineSettingsRecord;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.LineReaders;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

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

    /** The cells of the label column of the header block. */
    private static final int LABEL_COLUMNS = 12;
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
    private static final String KIND_OPTION = "--kind";
    /** The kinds asked for where the runtime names none for the key. */
    private static final List<String> GITHUB_KINDS = List.of("fine-grained", "classic");
    private static final String KIND_LABEL = "operator.credentials.kind";
    private static final String NO_EXPIRY = "operator.settings.tokens.no_expiry";
    private static final String TOKEN_EXPIRES = "operator.settings.tokens.expires";
    private static final String TOKEN_EXPIRED = "operator.settings.tokens.expired";
    private static final String TOKEN_EXPIRED_PLAN = "operator.settings.tokens.expired_plan";
    private static final String TOKEN_EXPIRED_UNKNOWN = "operator.settings.tokens.expired_unknown";
    private static final String EXPIRY = "expiry";
    private static final String VERIFIED = "verified";
    private static final String STATE_FIELD = "state";
    private static final String STORE_FIELD = "store";
    private static final String PROVIDER_FIELD = "provider";
    private static final String DAYS = "days";
    private static final String UNKNOWN_STATE = "operator.credentials.state.unknown";
    private static final String EXPIRED_FIELD = "expired";
    private static final String HELD_PLAN_FIELD = "held_plan";
    private static final String EXPIRES_IN_DAYS_FIELD = "expires_in_days";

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
    public Integer call() throws IOException {
        context.gate().verify();
        var out = spec.commandLine().getOut();
        var err = spec.commandLine().getErr();
        var locale = locale();
        var response = context.runtime(true).send(HttpRequest.get("/api/v1/machine/settings"));
        if (response.status() != 200) {
            throw new OperatorRefusedException(CREDENTIALS, response);
        }
        MachineSettingsRecord settings;
        try {
            settings = MachineSettingsRecord.fromJson(response.bodyText());
        } catch (IOException _) {
            RefusalRenderer.local(err, context, "operator.config.show.unreadable", Map.of());
            return PmOperator.EXIT_FAILURE;
        }
        if (settings.credentials().isEmpty()) {
            out.println(MessageCatalogue.format(locale, "operator.credentials.list.none", Map.of()));
            out.flush();
            return 0;
        }
        var printed = false;
        var unreadable = false;
        for (var entry : settings.credentials()) {
            statusFailed = false;
            var status = readStatus(err, entry.key());
            if (statusFailed) {
                // Its line stands on stderr; the row says what the settings know, and the list goes on.
                status = Map.of();
                unreadable = true;
            }
            if (status == null || isNotFound(status)) {
                continue;
            }
            if (!printed) {
                out.println(OperatorStyle.of(context).paint(Style.Role.PLACE,
                                    MessageCatalogue.format(locale, "operator.credentials.list.title", Map.of())));
                printed = true;
            }
            addCredentialRow(out, locale, entry, status);
        }
        if (!printed) {
            out.println(MessageCatalogue.format(locale, "operator.credentials.list.none", Map.of()));
        }
        out.flush();
        return unreadable ? PmOperator.EXIT_FAILURE : 0;
    }

    private void addCredentialRow(PrintWriter out, String locale, MachineCredentialStatus entry,
                        Map<String, Object> status) {
        var provider = preferStatus(JsonTree.string(status, PROVIDER_FIELD), entry.provider());
        var kind = preferStatus(JsonTree.string(status, KIND), entry.kind());
        out.println(MessageCatalogue.format(locale, "operator.credentials.list.row", Map.of(
                            KEY, TerminalSanitizer.sanitizeLine(entry.key()),
                            PROVIDER_FIELD, TerminalSanitizer.sanitizeLine(provider),
                            KIND, TerminalSanitizer.sanitizeLine(kind),
                            STATE_FIELD, stateText(status, locale),
                            STORE_FIELD, storeText(status, locale),
                            EXPIRY, expiryOf(locale, entry, status).text(),
                            "command", renewCommand(locale, entry.key()))));
    }

    private static String preferStatus(@Nullable String statusValue, String fallback) {
        return statusValue != null && !statusValue.isBlank() ? statusValue : fallback;
    }

    private static String renewCommand(String locale, String key) {
        return MessageCatalogue.format(locale, "operator.credentials.renew_command",
                            Map.of(KEY, shellQuote(key)));
    }

    /**
     * @param value a credential key as runtime or operator text
     * @return the key as a shell word: unquoted when safe, double-quoted with the POSIX specials
     *         escaped otherwise, which Windows Command Prompt also accepts as quoting
     */
    static String shellQuote(String value) {
        var safe = TerminalSanitizer.sanitizeLine(value);
        if (safe.matches("[A-Za-z0-9._-]+")) {
            return safe;
        }
        var escaped = safe.replace("\\", "\\\\")
                            .replace("\"", "\\\"")
                            .replace("$", "\\$")
                            .replace("`", "\\`");
        return "\"" + escaped + "\"";
    }

    private static boolean isNotFound(Map<String, Object> status) {
        return "not_found".equalsIgnoreCase(JsonTree.string(status, STATUS));
    }

    /** How long a token still holds, in words, and whether that is over. */
    private record Expiry(String text, boolean expired) {

        /** @return the words as a state of one token shows them: marked where the token has expired */
        private String marked(String locale) {
            return expired ? MessageCatalogue.format(locale, "operator.settings.tokens.warned", Map.of("text", text)) : text;
        }
    }

    /**
     * The expiry of a token, the same for the list, the status and the head of a new token.
     *
     * @param locale the interface locale
     * @param entry  what the settings say about the token since its last check, or {@code null} where they say
     *               nothing; it counts only where the status says nothing about the expiry
     * @param status what the token's own status says, which comes first
     * @return the expiry
     */
    private Expiry expiryOf(String locale, @Nullable MachineCredentialStatus entry, Map<String, Object> status) {
        var statusExpired = JsonTree.bool(status, EXPIRED_FIELD);
        var days = remainingDays(JsonTree.string(status, EXPIRY));
        if (days == null) {
            days = JsonTree.integer(status, EXPIRES_IN_DAYS_FIELD);
        }
        if (Boolean.TRUE.equals(statusExpired) || days != null && days <= 0) {
            return new Expiry(expiredPlanText(locale, entry, status), true);
        }
        if (days == null && entry != null) {
            // A status that denies the expiry, or a check that passed, is newer than what the last check found.
            var holds = statusExpired != null || VERIFIED.equalsIgnoreCase(JsonTree.string(status, STATUS));
            if (entry.expired() && !holds) {
                return new Expiry(expiredPlanText(locale, entry, status), true);
            }
            days = entry.expired() ? null : entry.expiresInDays();
        }
        return new Expiry(days != null ? MessageCatalogue.format(locale, TOKEN_EXPIRES, Map.of(DAYS, days))
                            : MessageCatalogue.format(locale, NO_EXPIRY, Map.of()), false);
    }

    /** @return the days until the time, a begun one counted whole; 0 when it is over, {@code null} when it cannot be read */
    private @Nullable Integer remainingDays(@Nullable String expiry) {
        if (expiry == null || expiry.isBlank()) {
            return null;
        }
        try {
            var remaining = Duration.between(context.clock().instant(), Instant.parse(expiry));
            return remaining.isNegative() || remaining.isZero() ? 0
                                : Math.toIntExact(Math.max(1, (remaining.toSeconds() + 86_399) / 86_400));
        } catch (DateTimeParseException | ArithmeticException _) {
            return null;
        }
    }

    private static String expiredPlanText(String locale, @Nullable MachineCredentialStatus entry,
                        Map<String, Object> status) {
        var held = nonBlank(JsonTree.string(status, HELD_PLAN_FIELD));
        if (held != null) {
            return MessageCatalogue.format(locale, TOKEN_EXPIRED_PLAN,
                                Map.of("plan", TerminalSanitizer.sanitizeLine(held)));
        }
        var count = JsonTree.integer(status, "held_plans");
        if (count != null && count > 0) {
            return MessageCatalogue.format(locale, TOKEN_EXPIRED, Map.of(COUNT, count));
        }
        var entryHeld = entry != null ? nonBlank(entry.heldPlan()) : null;
        if (entryHeld != null) {
            return MessageCatalogue.format(locale, TOKEN_EXPIRED_PLAN,
                                Map.of("plan", TerminalSanitizer.sanitizeLine(entryHeld)));
        }
        return MessageCatalogue.format(locale, TOKEN_EXPIRED_UNKNOWN, Map.of());
    }

    /**
     * @param key the credential key
     * @return what the machine's settings say about it, or {@code null} where they cannot be read or do not name it:
     *         they only add to the token's own status
     */
    private @Nullable MachineCredentialStatus settingsEntry(String key) {
        try {
            var settings = new ConfigCommand(context).readSettingsQuiet();
            return settings == null ? null : settings.credentials().stream()
                                .filter(entry -> key.equals(entry.key())).findFirst().orElse(null);
        } catch (IOException _) {
            return null;
        }
    }

    private static @Nullable String nonBlank(@Nullable String value) {
        return value == null || value.isBlank() ? null : value;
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
        var locale = locale();
        var response = context.runtime(true).send(HttpRequest.get(path(key)));
        if (response.status() == 200) {
            try {
                var parsed = JsonTree.asObject(JsonTree.parse(response.body()));
                if (parsed != null) {
                    return parsed;
                }
            } catch (IOException _) {
                // falls through to the malformed-answer refusal
            }
            reportStatusFailure(err, key, MessageCatalogue.format(locale,
                                "operator.credentials.status_malformed", Map.of()));
            return null;
        }
        if (response.status() == 404) {
            return null;
        }
        reportStatusFailure(err, key, new OperatorRefusedException(CREDENTIALS, response).message(locale));
        return null;
    }

    private void reportStatusFailure(PrintWriter err, String key, String reason) {
        var locale = locale();
        err.println(OperatorStyle.refused(MessageCatalogue.format(locale, "operator.credentials.status_failed",
                            Map.of(KEY, TerminalSanitizer.sanitizeLine(key), REASON, reason))));
        err.flush();
        statusFailed = true;
    }

    static String stateText(@Nullable Map<String, Object> status, String locale) {
        var wire = status != null ? JsonTree.string(status, STATUS) : null;
        if (wire == null || wire.isBlank()) {
            return MessageCatalogue.format(locale, UNKNOWN_STATE, Map.of());
        }
        var known = switch (wire.toLowerCase(Locale.ROOT)) {
            case "present" -> "operator.credentials.state.present";
            case VERIFIED -> "operator.credentials.state.verified";
            case "unverified" -> "operator.credentials.state.unverified";
            case "expiring" -> "operator.credentials.state.expiring";
            default -> null;
        };
        return known != null ? MessageCatalogue.format(locale, known, Map.of())
                            : TerminalSanitizer.sanitizeLine(wire);
    }

    private static boolean isPresent(@Nullable Map<String, Object> status) {
        if (status == null) {
            return false;
        }
        var wire = JsonTree.string(status, STATUS);
        return "present".equalsIgnoreCase(wire) || VERIFIED.equalsIgnoreCase(wire)
                            || "unverified".equalsIgnoreCase(wire) || "expiring".equalsIgnoreCase(wire);
    }

    private void printHeader(PrintWriter out, String key, String mode, @Nullable Map<String, Object> status) {
        var locale = locale();
        var expiry = expiryOf(locale, settingsEntry(key), status != null ? status : Map.of());
        var title = MessageCatalogue.format(locale, "onboard.settings.credential.title",
                            Map.of("mode", mode, KEY, key));
        out.println(MessageCatalogue.format(locale, "operator.credentials.header", Map.of("title", title)));
        out.println("  " + pad(out, MessageCatalogue.format(locale, "operator.credentials.entry", Map.of()))
                            + MessageCatalogue.format(locale, "operator.credentials.entry_value",
                            Map.of(KEY, key, "providers", providerHint(status, locale))));
        out.println("  " + pad(out, MessageCatalogue.format(locale, ROTATE.equals(mode)
                            ? "operator.credentials.rotate" : "operator.credentials.replace", Map.of()))
                            + MessageCatalogue.format(locale, ROTATE.equals(mode)
                                                ? "operator.credentials.rotate_value" : "operator.credentials.replace_value",
                            Map.of()));
        out.println("  " + pad(out, MessageCatalogue.format(locale, "operator.credentials.now", Map.of()))
                            + MessageCatalogue.format(locale, "operator.credentials.now_value",
                            Map.of(KIND, kindOf(status, locale),
                                                EXPIRY, OperatorStyle.paintWarning(expiry.marked(locale),
                                                                    OperatorStyle.of(context)))));
        out.println("  " + (storeKey(status) != null
                            ? MessageCatalogue.format(locale, "onboard.providers.credentials.stored_note",
                            Map.of(STORE_FIELD, storeText(status, locale)))
                            : MessageCatalogue.format(locale, "onboard.providers.credentials.stored_note_unnamed", Map.of())));
        out.flush();
    }

    private static String pad(PrintWriter out, String label) {
        return AsciiOutput.pad(out, label, LABEL_COLUMNS);
    }

    private static String kindOf(@Nullable Map<String, Object> status, String locale) {
        var kind = status != null ? JsonTree.string(status, KIND) : null;
        return TerminalSanitizer.sanitizeLine(kind != null && !kind.isBlank() ? kind
                            : MessageCatalogue.format(locale, "common.none", Map.of()));
    }

    private static String providerHint(@Nullable Map<String, Object> status, String locale) {
        var provider = status != null ? JsonTree.string(status, PROVIDER_FIELD) : null;
        return provider != null && !provider.isBlank() ? TerminalSanitizer.sanitizeLine(provider)
                            : MessageCatalogue.format(locale, "common.none", Map.of());
    }

    /**
     * @param status the token's status
     * @return the key of the name of the store the token lies in, or {@code null} where the status names none this
     *         client knows
     */
    private static @Nullable String storeKey(@Nullable Map<String, Object> status) {
        var store = status != null ? WebCredentialResource.Store.fromWireOrNull(JsonTree.string(status, STORE_FIELD)) : null;
        return switch (store) {
            case KEYCHAIN -> "operator.credentials.store.keychain";
            case SECRET_SERVICE -> "operator.credentials.store.secret_service";
            case FILE -> "onboard.value.file";
            case null -> null;
        };
    }

    private static String storeText(@Nullable Map<String, Object> status, String locale) {
        var key = storeKey(status);
        return MessageCatalogue.format(locale, key != null ? key : UNKNOWN_STATE, Map.of());
    }

    private int store(PrintWriter out, PrintWriter err, String key, String mode, boolean yes)
                        throws IOException {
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
                entryKind = askKind(terminal, out, acceptedKinds(key));
            }
            return readAndStore(out, err, new StoreRequest(key, mode, yes, locale), terminal);
        }
    }

    private record StoreRequest(String key, String mode, boolean yes, String locale) {
    }

    /**
     * Says that nothing was stored.
     *
     * @param code what the verb ends with: the act was declined, or its input is missing
     */
    private static int notStored(PrintWriter out, String locale, int code) {
        out.println(MessageCatalogue.format(locale, "operator.credentials.store_not_stored", Map.of()));
        out.flush();
        return code;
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
                return notStored(out, locale, ConfigAspectRun.EXIT_MISSING_INPUT);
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
        return confirm(out, terminal, MessageCatalogue.format(locale, "operator.credentials.store_confirm", Map.of()))
                            ? null : notStored(out, locale, 0);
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
        return reportStored(out, err, request.key(), response, projectScope, terminal);
    }

    /**
     * Asks the token's kind before the secret where {@code --kind} was not given.
     *
     * @param terminal the terminal to ask on
     * @param out      the verb's output
     * @param accepted the kinds the provider accepts
     * @return the chosen kind
     */
    private String askKind(Terminal terminal, PrintWriter out, List<String> accepted) {
        var locale = locale();
        var kinds = accepted.isEmpty() ? GITHUB_KINDS : accepted;
        var keys = PromptKeys.of(locale);
        for (var index = 0; index < kinds.size(); index++) {
            keys.key(String.valueOf(index + 1), TerminalSanitizer.sanitizeLine(kinds.get(index)));
        }
        var chosen = prompt(out, terminal)
                            .title(MessageCatalogue.format(locale, "operator.credentials.kind_prompt", Map.of()))
                            .explanation(MessageCatalogue.format(locale, "operator.credentials.kind_explain", Map.of()))
                            .askKeys(keys, KIND_OPTION);
        var kind = kinds.get(Integer.parseInt(chosen) - 1);
        out.println(MessageCatalogue.format(locale, KIND_LABEL, Map.of()) + "  " + TerminalSanitizer.sanitizeLine(kind));
        out.flush();
        return kind;
    }

    /**
     * @param key a credential key
     * @return the kinds the machine settings name for the key's provider; none where they name none
     * @throws IOException on transport failure
     */
    private List<String> acceptedKinds(String key) throws IOException {
        var response = context.runtime(true).send(HttpRequest.get("/api/v1/machine/settings"));
        if (response.status() != 200) {
            return List.of();
        }
        var settings = JsonTree.asObject(JsonTree.parse(response.body()));
        var entries = settings == null ? null : JsonTree.asArray(settings.get(CREDENTIALS));
        for (var item : entries == null ? List.of() : entries) {
            var entry = JsonTree.asObject(item);
            if (entry != null && key.equals(JsonTree.string(entry, KEY))
                                && entry.get("accepted_kinds") instanceof List<?> kinds) {
                return kinds.stream().filter(String.class::isInstance).map(String.class::cast).toList();
            }
        }
        return List.of();
    }

    /** Refuses a kind the key's provider does not accept, before the token is asked for. */
    private boolean refusesKind(PrintWriter err, String key) throws IOException {
        if (entryKind == null || entryKind.isBlank()) {
            return false;
        }
        var named = acceptedKinds(key);
        // The settings name the kinds of an entry they have; GitHub's are the same for its first one.
        var accepted = named.isEmpty() && key.startsWith("github") ? GITHUB_KINDS : named;
        if (accepted.isEmpty() || accepted.contains(entryKind)) {
            return false;
        }
        ConfigCommand.refuse(err, MessageCatalogue.format(locale(), "operator.config.value_not_offered",
                            Map.of("option", KIND_OPTION, "value", TerminalSanitizer.sanitizeLine(entryKind),
                                                "allowed", String.join(", ", accepted))));
        return true;
    }

    private ChoicePrompt prompt(PrintWriter out, Terminal terminal) {
        var locale = locale();
        return new ChoicePrompt(LineReaders.on(terminal), out, locale, CREDENTIALS).besideASecret()
                            .leaveLabel(MessageCatalogue.format(locale, LABEL, Map.of()));
    }

    private int reportStored(PrintWriter out, PrintWriter err, String key, HttpResponse response,
                        @Nullable String project, Terminal terminal) throws IOException {
        var locale = locale();
        if (response.status() != 200 && response.status() != 201 && response.status() != 204) {
            err.println(OperatorStyle.refused(MessageCatalogue.format(locale, FAILED,
                                Map.of(KEY, key, REASON, new OperatorRefusedException(CREDENTIALS, response)
                                                    .message(locale)))));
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
        out.println(OperatorStyle.done(MessageCatalogue.format(locale, STORED,
                            Map.of(KEY, key, COUNT, dropped)), OperatorStyle.of(context)));
        out.flush();
        if (project != null && !project.isBlank()) {
            // A project's token is checked where its project work runs; the machine check is not it.
            return 0;
        }
        return verifyProviders(out, err, key, null, terminal);
    }

    /**
     * Runs the provider check the design follows a stored token with
     * ({@code 08-transcripts-later.adoc:262-273}) through the machine onboarding's later run: the
     * providers that use the key report their lines, and the last line names the plans that go on.
     * A check that fails prints the failure and leaves the hold as it is.
     *
     * @param out   the verb's output
     * @param key   the credential key whose providers are checked
     * @return the exit code
     * @throws IOException on transport failure
     */
    private int verifyProviders(PrintWriter out, PrintWriter err, String key,
                        @Nullable String project, Terminal terminal) throws IOException {
        var locale = locale();
        var hasConsent = hasVerifyConsent(err, locale);
        if (hasConsent == null) {
            return PmOperator.EXIT_FAILURE;
        }
        if (hasConsent) {
            printRememberedConsent(out, locale);
        }
        var outcome = ConfigAspectRun.runFor(context, out, err, ConfigAspectRun.CHECK_PROVIDERS, project,
                            new ConfigAspectRun.Answers(Map.of(KEY, key), hasConsent ? List.of(ConfigAspectRun.CHECK_PROVIDERS) : List.of(),
                                                false, false, false, noInput),
                            terminal);
        if (outcome.left()) {
            // The provider check asked for consent and the operator left: nothing was verified.
            out.println(MessageCatalogue.format(locale, "operator.credentials.verify_stopped", Map.of(KEY, key)));
            out.flush();
        }
        if (outcome.exitCode() != 0) {
            return outcome.exitCode();
        }
        var reported = outcome.facts();
        ProviderChecks.printed(locale, reported, context.clock(), OperatorStyle.of(context)).forEach(out::println);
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
            RefusalRenderer.render(err, context, e);
            return null;
        }
        return settings != null
                            && settings.consents().stream().anyMatch(c -> c.knownKind() == ConsentKind.VERIFY_PROVIDERS);
    }

    private void printRememberedConsent(PrintWriter out, String locale) {
        out.println(OperatorStyle.done(MessageCatalogue.format(locale, "common.consent.remembered",
                            Map.of("action", MessageCatalogue.format(locale,
                                                "common.consent.kind.verify_providers", Map.of()))), OperatorStyle.of(context)));
        out.flush();
    }

    private static @Nullable String verificationFailure(ConfigAspectRun.Outcome outcome,
                        Map<String, Object> reported, String key, String locale) {
        if ("providers.failed".equals(outcome.lastStateId())
                            || Boolean.TRUE.equals(reported.get("failed"))
                            || reported.containsKey("cause")) {
            // A failed check is the verb's refusal: it goes to stderr with its cause; stdout has the single checks.
            // A check that names no cause still gets one: the catalogue's, never an empty reason.
            var cause = TerminalSanitizer.sanitize(Objects.toString(reported.get("cause"), "")).strip();
            return cause.isEmpty()
                                ? MessageCatalogue.format(locale, "operator.credentials.verify_no_cause", Map.of())
                                : cause;
        }
        if (reported.get(KEY) instanceof String subject && !subject.isBlank()
                            && !subject.equalsIgnoreCase(key)) {
            return MessageCatalogue.format(locale, "operator.credentials.verify_wrong_key",
                                Map.of("reported", subject, KEY, key));
        }
        if (!"providers.verified".equals(outcome.lastStateId())
                            && !Boolean.TRUE.equals(reported.get(VERIFIED))
                            && !Boolean.TRUE.equals(reported.get("ready"))) {
            return MessageCatalogue.format(locale, "operator.credentials.verify_no_result", Map.of());
        }
        if (ProviderChecks.anyNotReady(reported)) {
            var cause = ProviderChecks.cause(reported);
            return cause == null ? MessageCatalogue.format(locale, "operator.credentials.verify_no_cause", Map.of()) : cause;
        }
        return null;
    }

    private void printVerified(PrintWriter out, String locale, String key, Map<String, Object> reported) {
        var plans = reported.get("plans") instanceof String text ? TerminalSanitizer.sanitizeLine(text) : "";
        var line = new StringBuilder(MessageCatalogue.format(locale,
                            "onboard.settings.credential.verified", Map.of(KEY, key)));
        if (!plans.isBlank()) {
            line.append(' ').append(MessageCatalogue.format(locale,
                                "onboard.settings.credential.plans_go_on",
                                Map.of(COUNT, plans.split(",").length, "plans", plans)));
        }
        out.println(OperatorStyle.done(line.toString(), OperatorStyle.of(context)));
        out.flush();
    }

    private static int refusedVerify(PrintWriter err, String locale, String reason) {
        return ConfigCommand.refuse(err, Glyphs.CROSS + " " + MessageCatalogue.format(locale,
                            "operator.credentials.verify_failed", Map.of(REASON, reason)));
    }

    private boolean confirm(PrintWriter out, Terminal terminal, String question) {
        return prompt(out, terminal).consentPromptLabel(question).askConsent();
    }

    @Command(name = "rotate", description = "Replaces the secret of an existing credential entry.")
    @OperatorVerb
    static final class RotateCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = HelpTexts.CREDENTIAL_KEY)
        String key = "";

        @Option(names = "--project", description = HelpTexts.CREDENTIAL_PROJECT)
        @Nullable
        String project;

        @Option(names = {"-y", "--yes"}, description = "Store without the confirmation")
        boolean yes;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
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
                RefusalRenderer.local(spec.commandLine().getErr(), context, NOT_PRESENT, Map.of(KEY, key));
                return PmOperator.EXIT_FAILURE;
            }
            command.printHeader(out, key, ROTATE, status);
            return command.store(out, spec.commandLine().getErr(), key, ROTATE, yes);
        }
    }

    @Command(name = "set", description = "Writes an entry of another kind under the same key.")
    @OperatorVerb
    static final class SetCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = HelpTexts.CREDENTIAL_KEY)
        String key = "";

        @Option(names = "--kind", description = "Kind of the token, e.g. fine-grained")
        @Nullable
        String kind;

        @Option(names = "--project", description = HelpTexts.CREDENTIAL_PROJECT)
        @Nullable
        String project;

        @Option(names = {"-y", "--yes"}, description = "Store without the confirmation")
        boolean yes;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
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
            if (command.refusesKind(spec.commandLine().getErr(), key)) {
                return PmOperator.EXIT_FAILURE;
            }
            command.printHeader(out, key, "set", status);
            if (kind != null && !kind.isBlank()) {
                out.println(MessageCatalogue.format(command.locale(), KIND_LABEL, Map.of())
                                    + "  " + TerminalSanitizer.sanitize(kind));
            }
            out.flush();
            return command.store(out, spec.commandLine().getErr(), key, "set", yes);
        }
    }

    @Command(name = "status", description = "Reports an entry without revealing the secret.")
    @OperatorVerb
    static final class StatusCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = HelpTexts.CREDENTIAL_KEY)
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
                RefusalRenderer.local(spec.commandLine().getErr(), context, NOT_PRESENT, Map.of(KEY, key));
                return PmOperator.EXIT_FAILURE;
            }
            var locale = command.locale();
            out.println(MessageCatalogue.format(locale, "operator.credentials.header", Map.of(
                                "title", TerminalSanitizer.sanitizeLine(key))));
            out.println("  " + pad(out, MessageCatalogue.format(locale, "operator.credentials.entry", Map.of()))
                                + MessageCatalogue.format(locale, "operator.credentials.entry_value",
                                Map.of(KEY, TerminalSanitizer.sanitizeLine(key), "providers", providerHint(status, locale))));
            out.println("  " + pad(out, MessageCatalogue.format(locale, "operator.credentials.state_label", Map.of()))
                                + stateText(status, locale));
            out.println("  " + pad(out, MessageCatalogue.format(locale, KIND_LABEL, Map.of()))
                                + TerminalSanitizer.sanitizeLine(kindOf(status, locale)));
            out.println("  " + pad(out, MessageCatalogue.format(locale, "operator.credentials.expiry_label", Map.of()))
                                + command.expiryOf(locale, command.settingsEntry(key), status).marked(locale));
            out.println("  " + pad(out, MessageCatalogue.format(locale, "operator.credentials.store_label", Map.of()))
                                + storeText(status, locale));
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

        @Parameters(index = "0", description = HelpTexts.CREDENTIAL_KEY)
        String key = "";

        @Option(names = {"-y", "--yes"}, description = "Remove without the confirmation")
        boolean yes;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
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
                out.println(OperatorStyle.done(MessageCatalogue.format(context.clientEnvironment().locale(),
                                    REMOVED, Map.of(KEY, key)), OperatorStyle.of(context)));
                out.flush();
                return 0;
            }
            var err = spec.commandLine().getErr();
            var locale = context.clientEnvironment().locale();
            err.println(OperatorStyle.refused(MessageCatalogue.format(locale, "operator.credentials.remove_failed",
                                Map.of(KEY, key, REASON, new OperatorRefusedException(VERB_REMOVE, response)
                                                    .message(locale)))));
            err.flush();
            return PmOperator.EXIT_FAILURE;
        }

        private @Nullable Integer confirmRemoval(PrintWriter out) throws IOException {
            var locale = context.clientEnvironment().locale();
            if (noInput) {
                return notRemoved(out, locale, ConfigAspectRun.EXIT_MISSING_INPUT);
            }
            try (var lease = context.openTerminal()) {
                var confirmed = new CredentialsCommand(context).confirm(out, lease.terminal(),
                                    MessageCatalogue.format(locale, "operator.credentials.remove_confirm",
                                                        Map.of(KEY, TerminalSanitizer.sanitizeLine(key))));
                return confirmed ? null : notRemoved(out, locale, 0);
            }
        }

        /** Says that nothing was removed; without input the exit code tells a script that the act waits for an answer. */
        private static int notRemoved(PrintWriter out, String locale, int code) {
            out.println(MessageCatalogue.format(locale, "operator.credentials.not_removed", Map.of()));
            out.flush();
            return code;
        }
    }

    @Command(name = "verify", description = "Verifies the providers that use a credential entry.")
    @OperatorVerb
    static final class VerifyCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = HelpTexts.CREDENTIAL_KEY)
        String key = "";

        @Option(names = "--project", description = HelpTexts.CREDENTIAL_PROJECT)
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
                RefusalRenderer.local(err, context, NOT_PRESENT, Map.of(KEY, key));
                return PmOperator.EXIT_FAILURE;
            }
            try (var lease = context.openTerminal()) {
                return command.verifyProviders(out, err, key, command.projectScope,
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

        @Parameters(index = "0", paramLabel = "<store>", converter = ClosedSet.Stores.class,
                            completionCandidates = ClosedSet.Stores.class, description = "Target store: os or file")
        String store = "";

        @Option(names = {"-y", "--yes"}, description = "Move the tokens without the confirmation")
        boolean yes;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = "--consent", description = "Consent for this run only: the kind the stopped run names, such as scan_harnesses")
        @Nullable
        List<String> consent;

        MigrateCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var facts = new LinkedHashMap<String, String>();
            facts.put("current", store);
            var out = spec.commandLine().getOut();
            var answers = new ConfigAspectRun.Answers(facts,
                                consent != null ? consent : List.of(), false, false, yes, noInput).offering(spec);
            var outcome = ConfigAspectRun.runFor(context, out,
                                spec.commandLine().getErr(), CREDENTIALS, answers);
            return outcome.exitCode();
        }
    }
}
