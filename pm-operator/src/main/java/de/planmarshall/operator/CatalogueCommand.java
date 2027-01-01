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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.dialogue.PromptKeys;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator catalogue}: the catalogue acts of the operator channel (candidate wire
 * contract against the mock runtime; the runtime's own mechanism follows in pm-mcp-core).
 */
@Command(name = "catalogue",
                    description = "Changes catalogue records at the machine's or a project's operator level.")
@OperatorVerb
@SuppressWarnings("java:S1075")
public final class CatalogueCommand implements Callable<Integer>, ChecksItsLine {

    static final String PATH = "/api/v1/catalogues";
    private static final String KEY_RECORDS = "records";
    private static final String KEY_MEMBERS = "members";
    private static final String KEY_KEY = "key";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_NAME = "name";
    private static final String KEY_LEVEL = "level";
    private static final String KEY_OVERRIDES = "overrides";
    private static final String KEY_HOST_DECIDING = "host_deciding";
    private static final String KEY_VALUE = "value";
    private static final String KEY_REVISION = "revision";
    private static final String KEY_CONFIRMED = "confirmed";
    private static final String KEY_FINDINGS = "findings";
    private static final String KEY_POINTER = "pointer";
    private static final String KEY_REASON = "reason";
    private static final String KEY_OVERWRITTEN = "overwritten";
    private static final String KEY_ACTION = "action";
    private static final String KEY_CATALOGUE = "catalogue";
    private static final String KEY_MEMBER = "member";
    private static final String ARGUMENTS_KEY = "operator.catalogue.arguments";

    /**
     * The actions of the verb: the word that is typed, the candidates of the completion, the list a
     * refusal names and the dispatch come from here.
     */
    enum Action {
        SHOW(0), SET(3), UNSET(2), ENABLE(1), DISABLE(1);

        /** How many arguments follow the action. */
        private final int arguments;

        Action(int arguments) {
            this.arguments = arguments;
        }

        /** @return the word that is typed for the action */
        String word() {
            return name().toLowerCase(Locale.ROOT);
        }

        /**
         * @param word a word the parser took from the closed set of the actions
         * @return its action
         */
        static Action of(String word) {
            return valueOf(word.toUpperCase(Locale.ROOT));
        }
    }

    private final OperatorContext context;

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Parameters(index = "0", description = "Name of the catalogue, for example models")
    String catalogue = "";

    @Parameters(index = "1", paramLabel = "<action>", converter = ClosedSet.CatalogueActions.class,
                        completionCandidates = ClosedSet.CatalogueActions.class,
                        description = "Action: show, set, unset, enable or disable")
    String action = "";

    @Parameters(index = "2..*", arity = "0..*", description = "<key> [<member> <value>]")
    List<String> args = List.of();

    @Option(names = "--project", description = "Read and write the project's own level, by the project's id")
    @Nullable
    String project;

    @Option(names = {"-y", "--yes"}, description = "Accept the displayed confirmation")
    boolean yes;

    CatalogueCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() throws IOException {
        var locale = context.clientEnvironment().locale();
        var out = spec.commandLine().getOut();
        var err = spec.commandLine().getErr();
        refuseTheLine();
        return switch (Action.of(action)) {
            case SHOW -> show(locale, out);
            case SET -> set(locale, out, err);
            case UNSET -> unset(locale, out, err);
            case ENABLE -> switchRecord(locale, out, err, true);
            case DISABLE -> switchRecord(locale, out, err, false);
        };
    }

    record MemberView(String name, @Nullable Object value, String level, @Nullable String overrides,
    boolean hostDeciding) {
    }

    record RecordView(String key, boolean enabled, long revision, List<MemberView> members) {
    }

    record ShowResult(String catalogue, List<RecordView> records) {

        Optional<RecordView> recordFor(String key) {
            return records.stream().filter(recordView -> recordView.key().equals(key)).findFirst();
        }
    }

    private ShowResult fetchShow(String catalogue, @Nullable String project) throws IOException {
        var path = OperatorUrlUtil.appendScope(PATH + "/" + OperatorUrlUtil.encodePathSegment(catalogue), project,
                            null);
        var response = context.runtime(true).send(HttpRequest.get(path));
        if (response.status() != 200) {
            throw new OperatorRefusedException("catalogue show", response).about("operator.catalogue.not_found",
                                Map.of("id", catalogue));
        }
        try {
            return parseShow(response.bodyText());
        } catch (IOException _) {
            throw new OperatorRefusedException(MessageCatalogue.format(context.locale(),
                                "operator.catalogue.show.unreadable", Map.of()));
        }
    }

    private static ShowResult parseShow(String body) throws IOException {
        var map = JsonTree.asObject(JsonTree.parse(body));
        if (map == null) {
            throw new IOException("not an object");
        }
        var catalogue = Objects.toString(JsonTree.string(map, KEY_CATALOGUE), "");
        var recordsArray = JsonTree.asArray(map.get(KEY_RECORDS));
        var records = new ArrayList<RecordView>();
        if (recordsArray != null) {
            for (var element : recordsArray) {
                var recordView = parseRecord(element);
                if (recordView != null) {
                    records.add(recordView);
                }
            }
        }
        return new ShowResult(catalogue, List.copyOf(records));
    }

    private static @Nullable RecordView parseRecord(@Nullable Object element) throws IOException {
        var recordNode = JsonTree.asObject(element);
        if (recordNode == null) {
            return null;
        }
        var key = Objects.toString(JsonTree.string(recordNode, KEY_KEY), "");
        var enabled = Boolean.TRUE.equals(recordNode.get(KEY_ENABLED));
        var revision = JsonTree.integralNumber(recordNode, KEY_REVISION, 0, Long.MAX_VALUE);
        var membersArray = JsonTree.asArray(recordNode.get(KEY_MEMBERS));
        var members = new ArrayList<MemberView>();
        if (membersArray != null) {
            for (var memberElement : membersArray) {
                var memberView = parseMember(memberElement);
                if (memberView != null) {
                    members.add(memberView);
                }
            }
        }
        return new RecordView(key, enabled, revision, List.copyOf(members));
    }

    private static @Nullable MemberView parseMember(@Nullable Object element) {
        var member = JsonTree.asObject(element);
        if (member == null) {
            return null;
        }
        return new MemberView(
                            Objects.toString(JsonTree.string(member, KEY_NAME), ""),
                            member.get(KEY_VALUE),
                            Objects.toString(JsonTree.string(member, KEY_LEVEL), ""),
                            JsonTree.string(member, KEY_OVERRIDES),
                            Boolean.TRUE.equals(member.get(KEY_HOST_DECIDING)));
    }

    private int show(String locale, PrintWriter out) throws IOException {
        var result = fetchShow(catalogue, project);
        out.println(MessageCatalogue.format(locale, "operator.catalogue.show.title",
                            Map.of(KEY_CATALOGUE, result.catalogue().isEmpty() ? catalogue : result.catalogue())));
        if (result.records().isEmpty()) {
            out.println(MessageCatalogue.format(locale, "operator.catalogue.show.empty",
                                Map.of(KEY_CATALOGUE, catalogue)));
        }
        for (var recordView : result.records()) {
            var state = MessageCatalogue.format(locale,
                                recordView.enabled() ? "operator.catalogue.state.enabled"
                                                    : "operator.catalogue.state.disabled",
                                Map.of());
            out.println(MessageCatalogue.format(locale, "operator.catalogue.show.record", Map.of(
                                KEY_KEY, recordView.key(), "state", state)));
            for (var member : recordView.members()) {
                var line = MessageCatalogue.format(locale, "operator.catalogue.show.member", Map.of(
                                    KEY_NAME, member.name(), KEY_VALUE, display(member.value()),
                                    KEY_LEVEL, member.level()));
                if (member.overrides() != null) {
                    line += "  " + MessageCatalogue.format(locale, "operator.catalogue.show.overrides",
                                        Map.of(KEY_OVERWRITTEN, member.overrides()));
                }
                if (member.hostDeciding()) {
                    line += "  " + MessageCatalogue.format(locale, "operator.catalogue.host_deciding", Map.of());
                }
                out.println(line);
            }
        }
        out.flush();
        return 0;
    }

    /** A wrong count of arguments is a usage error, refused before the operator is checked. */
    @Override
    public void refuseTheLine() {
        if (args.size() != Action.of(action).arguments) {
            throw Usage.refuse(spec, context.locale(), ARGUMENTS_KEY, Map.of(KEY_ACTION, action));
        }
    }

    private int set(String locale, PrintWriter out, PrintWriter err) throws IOException {
        context.gate().verify();
        var key = args.get(0);
        var member = args.get(1);
        var value = args.get(2);
        var current = fetchShow(catalogue, project);
        var recordView = current.recordFor(key).orElse(null);
        var memberView = recordView == null ? null
                            : recordView.members().stream().filter(m -> m.name().equals(member)).findFirst()
                            .orElse(null);
        var parsed = parseValue(value);
        var shown = display(parsed);
        // Confirmed is what the operator confirmed: with --yes, or at the question a host-deciding
        // member raises. A member the read did not list was never shown, so nothing was confirmed.
        var confirmed = yes;
        if (!yes && memberView != null && memberView.hostDeciding()) {
            if (!confirm(out, locale, key, member, shown)) {
                out.println(MessageCatalogue.format(locale, "operator.catalogue.not_confirmed", Map.of()));
                out.flush();
                return 0;
            }
            confirmed = true;
        }
        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_VALUE, parsed);
        body.put(KEY_REVISION, recordView == null ? 0L : recordView.revision());
        body.put(KEY_CONFIRMED, confirmed);
        var response = context.runtime(true).send(HttpRequest.json("PUT",
                            OperatorUrlUtil.appendScope(actPath(key) + "/members/"
                                                + OperatorUrlUtil.encodePathSegment(member), project, null),
                            JsonTree.write(body)));
        if (response.status() != 200) {
            refuse("catalogue set", response, err, locale);
        }
        out.println(OperatorStyle.done(MessageCatalogue.format(locale, "operator.catalogue.set.done", Map.of(
                            KEY_CATALOGUE, catalogue, KEY_KEY, key, KEY_MEMBER, member, KEY_VALUE, shown)), OperatorStyle.of(context)));
        out.flush();
        return 0;
    }

    private int unset(String locale, PrintWriter out, PrintWriter err) throws IOException {
        context.gate().verify();
        var key = args.get(0);
        var member = args.get(1);
        var current = fetchShow(catalogue, project);
        var revision = current.recordFor(key).map(RecordView::revision).orElse(0L);
        var response = context.runtime(true).send(HttpRequest.json("DELETE",
                            OperatorUrlUtil.appendScope(actPath(key) + "/members/"
                                                + OperatorUrlUtil.encodePathSegment(member), project, null),
                            JsonTree.write(Map.of(KEY_REVISION, revision))));
        if (response.status() != 200) {
            refuse("catalogue unset", response, err, locale);
        }
        out.println(OperatorStyle.done(MessageCatalogue.format(locale, "operator.catalogue.unset.done", Map.of(
                            KEY_CATALOGUE, catalogue, KEY_KEY, key, KEY_MEMBER, member)), OperatorStyle.of(context)));
        out.flush();
        return 0;
    }

    private int switchRecord(String locale, PrintWriter out, PrintWriter err, boolean enabled) throws IOException {
        context.gate().verify();
        var key = args.get(0);
        var current = fetchShow(catalogue, project);
        var revision = current.recordFor(key).map(RecordView::revision).orElse(0L);
        var response = context.runtime(true).send(HttpRequest.json("POST",
                            OperatorUrlUtil.appendScope(actPath(key) + "/actions/"
                                                + (enabled ? Action.ENABLE : Action.DISABLE).word(), project, null),
                            JsonTree.write(Map.of(KEY_REVISION, revision))));
        if (response.status() != 200) {
            refuse(enabled ? "catalogue enable" : "catalogue disable", response, err, locale);
        }
        out.println(OperatorStyle.done(MessageCatalogue.format(locale,
                            enabled ? "operator.catalogue.enable.done" : "operator.catalogue.disable.done",
                            Map.of(KEY_CATALOGUE, catalogue, KEY_KEY, key)), OperatorStyle.of(context)));
        out.flush();
        return 0;
    }

    private String actPath(String key) {
        return PATH + "/" + OperatorUrlUtil.encodePathSegment(catalogue)
                            + "/records/" + OperatorUrlUtil.encodePathSegment(key);
    }

    private boolean confirm(PrintWriter out, String locale, String key, String member, String value)
                        throws IOException {
        try (var lease = context.openTerminal()) {
            var question = MessageCatalogue.format(locale, "operator.catalogue.confirm", Map.of(
                                KEY_CATALOGUE, catalogue, KEY_KEY, key, KEY_MEMBER, member, KEY_VALUE, value));
            var yesKey = MessageCatalogue.format(locale, "operator.key.yes", Map.of());
            var keys = PromptKeys.of(locale).lead(question)
                                .key(yesKey, MessageCatalogue.format(locale, "operator.dialogue.yes", Map.of()))
                                .onEnter(MessageCatalogue.format(locale, "operator.key.no", Map.of()),
                                                    MessageCatalogue.format(locale, "operator.dialogue.no", Map.of()));
            return yesKey.equals(StartPrompt.on(context, out, lease.terminal(), locale).askOnce(keys,
                                "operator.dialogue.label.act",
                                MessageCatalogue.format(locale, "operator.dialogue.no_explanation", Map.of())));
        }
    }

    private static void refuse(String verb, HttpResponse response, PrintWriter err, String locale) throws IOException {
        if (response.status() == 400) {
            try {
                var body = JsonTree.asObject(JsonTree.parse(response.bodyText()));
                var findings = body == null ? null : JsonTree.asArray(body.get(KEY_FINDINGS));
                if (findings != null) {
                    for (var element : findings) {
                        var finding = JsonTree.asObject(element);
                        if (finding != null) {
                            err.println(MessageCatalogue.format(locale, "operator.catalogue.finding", Map.of(
                                                KEY_POINTER, Objects.toString(JsonTree.string(finding, KEY_POINTER), ""),
                                                KEY_REASON, Objects.toString(JsonTree.string(finding, KEY_REASON), ""))));
                        }
                    }
                    err.flush();
                }
            } catch (IOException _) {
                // the refusal below carries the response's code
            }
        }
        throw new OperatorRefusedException(verb, response);
    }

    private static @Nullable Object parseValue(String raw) {
        var trimmed = raw.trim();
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length() >= 2) {
            try {
                var decoded = JsonTree.parse(trimmed);
                if (decoded instanceof String text) {
                    return text;
                }
            } catch (IOException _) {
                return raw;
            }
            return raw;
        }
        if ("true".equals(trimmed) || "false".equals(trimmed) || "null".equals(trimmed)
                            || trimmed.startsWith("[") || trimmed.startsWith("{")
                            || trimmed.matches("-?\\d+(\\.\\d+)?")) {
            try {
                return JsonTree.parse(trimmed);
            } catch (IOException _) {
                return raw;
            }
        }
        return raw;
    }

    private static String display(@Nullable Object value) {
        if (value instanceof String text) {
            return text;
        }
        if (value instanceof JsonNumber(String text)) {
            return text;
        }
        return JsonTree.write(value);
    }
}
