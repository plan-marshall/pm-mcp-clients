/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.http;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;


import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.resource.ApiErrorCode;

/**
 * The mock's catalogue acts (candidate wire contract, written nowhere the plan was staged from):
 * <ul>
 *   <li>{@code GET /api/v1/catalogues/{catalogue}[?project=...]}: the effective records;</li>
 *   <li>{@code PUT /api/v1/catalogues/{catalogue}/records/{key}/members/{member}[?project=...]}:
 *       set a member, body {@code {"value":..,"revision":N,"confirmed":true|false}};</li>
 *   <li>{@code DELETE /api/v1/catalogues/{catalogue}/records/{key}/members/{member}[?project=...]}:
 *       unset a member, body {@code {"revision":N}};</li>
 *   <li>{@code POST /api/v1/catalogues/{catalogue}/records/{key}/actions/enable|disable[?project=...]}:
 *       switch a record, body {@code {"revision":N}}.</li>
 * </ul>
 * A host-deciding member is written only with {@code confirmed: true}; an invalid effective record
 * answers {@code 400 invalid_arguments} with its finding detail; an unknown catalogue, record or
 * member answers {@code 404 target_not_found}; a stale revision answers {@code 409 conflict}.
 */
@SuppressWarnings("java:S1075")
public final class MockCatalogueRoutes {

    /** The path prefix of the catalogue routes. */
    public static final String PATH = "/api/v1/catalogues";

    private static final String KEY_ERROR = "error";
    private static final String KEY_MESSAGE = "message";
    private static final String KEY_CONFLICT = "conflict";
    private static final String KEY_FINDINGS = "findings";
    private static final String KEY_VALUE = "value";
    private static final String KEY_REVISION = "revision";
    private static final String KEY_CONFIRMED = "confirmed";
    private static final String KEY_CATALOGUE = "catalogue";
    private static final String KEY_KEY = "key";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_RECORDS = "records";
    private static final String KEY_MEMBERS = "members";
    private static final String KEY_NAME = "name";
    private static final String KEY_LEVEL = "level";
    private static final String KEY_OVERRIDES = "overrides";
    private static final String KEY_HOST_DECIDING = "host_deciding";
    private static final String SHIPPED = "shipped";
    private static final String MACHINE = "machine";
    private static final String PROJECT = "project";
    private static final String DOMAINS = "domains";
    private static final String UNKNOWN_RECORD = "unknown catalogue record: ";
    private static final String REVISION_NEEDED = "The catalogue write needs a revision";
    private static final Set<String> ECOSYSTEMS = Set.of("java", "python", "node");

    private static final class MemberState {
        Object value;
        String level;
        @Nullable
        String overrides;
        final boolean hostDeciding;

        MemberState(Object value, String level, @Nullable String overrides, boolean hostDeciding) {
            this.value = value;
            this.level = level;
            this.overrides = overrides;
            this.hostDeciding = hostDeciding;
        }

        Map<String, Object> toMap(String name) {
            var map = new LinkedHashMap<String, Object>();
            map.put(KEY_NAME, name);
            map.put(KEY_VALUE, value);
            map.put(KEY_LEVEL, level);
            map.put(KEY_OVERRIDES, overrides);
            map.put(KEY_HOST_DECIDING, hostDeciding);
            return map;
        }
    }

    private static final class RecordState {
        boolean enabled;
        long revision;
        final LinkedHashMap<String, MemberState> members;

        RecordState(boolean enabled, long revision, LinkedHashMap<String, MemberState> members) {
            this.enabled = enabled;
            this.revision = revision;
            this.members = members;
        }

        RecordState copy() {
            var copy = new LinkedHashMap<String, MemberState>();
            members.forEach((name, member) -> copy.put(name,
                    new MemberState(member.value, member.level, member.overrides, member.hostDeciding)));
            return new RecordState(enabled, revision, copy);
        }

        Map<String, Object> toMap(String key) {
            var map = new LinkedHashMap<String, Object>();
            map.put(KEY_KEY, key);
            map.put(KEY_ENABLED, enabled);
            map.put(KEY_REVISION, revision);
            var memberRows = new ArrayList<Map<String, Object>>();
            members.forEach((name, member) -> memberRows.add(member.toMap(name)));
            map.put(KEY_MEMBERS, memberRows);
            return map;
        }
    }

    private final Map<String, Map<String, Map<String, RecordState>>> scopes = new LinkedHashMap<>();

    /** Forgets every write, restoring the scenario of the catalogue records. */
    public synchronized void clear() {
        scopes.clear();
    }

    /**
     * @param request  the request
     * @param response the response
     * @return whether this request is one of the catalogue routes
     * @throws IOException on write failure
     */
    public synchronized boolean handle(MockHttpRequest request, MockHttpResponse response) throws IOException {
        if (!PATH.equals(request.path()) && !request.path().startsWith(PATH + "/")) {
            return false;
        }
        var segments = segments(request.path());
        if (segments.isEmpty()) {
            return false;
        }
        var catalogue = segments.getFirst();
        if (!scope().containsKey(catalogue)) {
            notFound(response, "unknown catalogue: " + catalogue);
            return true;
        }
        if (dispatch(request, response, segments, catalogue)) {
            return true;
        }
        response.json(400, Map.of(KEY_ERROR, ApiErrorCode.INVALID_ARGUMENTS.wire(),
                KEY_MESSAGE, "Unsupported catalogue route " + request.method() + " " + request.path()));
        return true;
    }

    private boolean dispatch(MockHttpRequest request, MockHttpResponse response, List<String> segments,
            String catalogue) throws IOException {
        var method = request.method();
        if ("GET".equals(method) && segments.size() == 1) {
            show(response, catalogue, scopeOf(scopeOf(request)));
            return true;
        }
        if (segments.size() < 5 || !KEY_RECORDS.equals(segments.get(1))) {
            return false;
        }
        var key = segments.get(2);
        if (KEY_MEMBERS.equals(segments.get(3))) {
            var member = segments.get(4);
            switch (method) {
                case "PUT" -> {
                    setMember(request, response, catalogue, key, member, scopeOf(request));
                    return true;
                }
                case "DELETE" -> {
                    unsetMember(request, response, catalogue, key, member, scopeOf(request));
                    return true;
                }
                default -> {
                    // fall through to the unsupported-route refusal
                }
            }
        }
        var action = segments.get(4);
        if ("actions".equals(segments.get(3)) && "POST".equals(method)
                && ("enable".equals(action) || "disable".equals(action))) {
            switchRecord(request, response, catalogue, key, "enable".equals(action), scopeOf(request));
            return true;
        }
        return false;
    }

    private static List<String> segments(String path) {
        var rest = path.substring(PATH.length());
        var segments = new ArrayList<String>();
        for (var segment : rest.split("/")) {
            if (!segment.isBlank()) {
                segments.add(segment);
            }
        }
        return segments;
    }

    private @Nullable String scopeOf(MockHttpRequest request) {
        var query = request.query();
        if (query == null) {
            return null;
        }
        for (var pair : query.split("&")) {
            var separator = pair.indexOf('=');
            if (separator > 0 && PROJECT.equals(pair.substring(0, separator))) {
                var project = pair.substring(separator + 1);
                return project.isBlank() ? null : PROJECT + ":" + project;
            }
        }
        return null;
    }

    private Map<String, Map<String, RecordState>> scope() {
        return scopes.computeIfAbsent("", _ -> scenario());
    }

    private Map<String, Map<String, RecordState>> scopeOf(@Nullable String scopeKey) {
        return scopes.computeIfAbsent(scopeKey == null ? "" : scopeKey, _ -> scenario());
    }

    private static Map<String, Map<String, RecordState>> scenario() {
        var catalogues = new LinkedHashMap<String, Map<String, RecordState>>();
        var domains = new LinkedHashMap<String, RecordState>();
        var javaMembers = new LinkedHashMap<String, MemberState>();
        javaMembers.put("implementation", new MemberState("maven", SHIPPED, null, true));
        javaMembers.put("ecosystem", new MemberState("java", SHIPPED, null, false));
        domains.put("java", new RecordState(true, 1, javaMembers));
        catalogues.put(DOMAINS, domains);
        var reviewBots = new LinkedHashMap<String, RecordState>();
        var coderabbitMembers = new LinkedHashMap<String, MemberState>();
        coderabbitMembers.put("author_login", new MemberState("coderabbitai[bot]", SHIPPED, null, false));
        coderabbitMembers.put("trigger_comment", new MemberState("@coderabbitai review", SHIPPED, null, false));
        reviewBots.put("coderabbit", new RecordState(true, 1, coderabbitMembers));
        catalogues.put("review-bots", reviewBots);
        return catalogues;
    }

    private void show(MockHttpResponse response, String catalogue, Map<String, Map<String, RecordState>> scope)
            throws IOException {
        var records = new ArrayList<Map<String, Object>>();
        scope.get(catalogue).forEach((key, recordState) -> records.add(recordState.toMap(key)));
        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_CATALOGUE, catalogue);
        body.put(KEY_RECORDS, records);
        body.put(KEY_FINDINGS, List.of());
        response.json(200, body);
    }

    private @Nullable RecordState recordOf(@Nullable Map<String, RecordState> catalogue, String key) {
        return catalogue == null ? null : catalogue.get(key);
    }

    private void setMember(MockHttpRequest request, MockHttpResponse response, String catalogue, String key,
            String member, @Nullable String scopeKey) throws IOException {
        var scope = scopeOf(scopeKey);
        var recordState = recordOf(scope.get(catalogue), key);
        if (recordState == null) {
            notFound(response, UNKNOWN_RECORD + key);
            return;
        }
        var state = recordState.members.get(member);
        if (state == null) {
            notFound(response, "unknown catalogue member: " + member);
            return;
        }
        var body = bodyOf(request);
        if (body == null) {
            invalid(response, "The catalogue write needs a JSON object body", List.of());
            return;
        }
        var revision = revisionOf(body);
        if (revision == null) {
            invalid(response, REVISION_NEEDED, List.of());
            return;
        }
        if (revision != recordState.revision) {
            conflict(response, catalogue, key, recordState);
            return;
        }
        if (state.hostDeciding && !Boolean.TRUE.equals(body.get(KEY_CONFIRMED))) {
            invalid(response, "A host-deciding member needs interactive confirmation",
                    List.of(finding(catalogue, "/records/" + key + "/" + member,
                            "host_deciding_confirmation_required")));
            return;
        }
        if (!body.containsKey(KEY_VALUE)) {
            invalid(response, "The member write needs a value", List.of());
            return;
        }
        var value = body.get(KEY_VALUE);
        if (!valid(catalogue, member, value)) {
            invalid(response, "invalid effective record: unknown ecosystem",
                    List.of(finding(catalogue, "/records/" + key + "/" + member, "unknown_ecosystem")));
            return;
        }
        if (SHIPPED.equals(state.level)) {
            state.overrides = String.valueOf(state.value);
        }
        state.value = value;
        state.level = scopeKey == null ? MACHINE : PROJECT;
        recordState.revision++;
        response.json(200, changed(catalogue, key, recordState));
    }

    private void unsetMember(MockHttpRequest request, MockHttpResponse response, String catalogue, String key,
            String member, @Nullable String scopeKey) throws IOException {
        var scope = scopeOf(scopeKey);
        var recordState = recordOf(scope.get(catalogue), key);
        if (recordState == null) {
            notFound(response, UNKNOWN_RECORD + key);
            return;
        }
        var state = recordState.members.get(member);
        if (state == null) {
            notFound(response, "unknown catalogue member: " + member);
            return;
        }
        if (SHIPPED.equals(state.level)) {
            notFound(response, "no level holds the member: " + member);
            return;
        }
        var body = bodyOf(request);
        var revision = body == null ? null : revisionOf(body);
        if (revision == null) {
            invalid(response, REVISION_NEEDED, List.of());
            return;
        }
        if (revision != recordState.revision) {
            conflict(response, catalogue, key, recordState);
            return;
        }
        var base = scenario().get(catalogue).get(key).members.get(member);
        state.value = base.value;
        state.level = SHIPPED;
        state.overrides = null;
        recordState.revision++;
        response.json(200, changed(catalogue, key, recordState));
    }

    private void switchRecord(MockHttpRequest request, MockHttpResponse response, String catalogue, String key,
            boolean enabled, @Nullable String scopeKey) throws IOException {
        var scope = scopeOf(scopeKey);
        var recordState = recordOf(scope.get(catalogue), key);
        if (recordState == null) {
            notFound(response, UNKNOWN_RECORD + key);
            return;
        }
        var body = bodyOf(request);
        var revision = body == null ? null : revisionOf(body);
        if (revision == null) {
            invalid(response, REVISION_NEEDED, List.of());
            return;
        }
        if (revision != recordState.revision) {
            conflict(response, catalogue, key, recordState);
            return;
        }
        recordState.enabled = enabled;
        recordState.revision++;
        response.json(200, changed(catalogue, key, recordState));
    }

    private static boolean valid(String catalogue, String member, @Nullable Object value) {
        if (DOMAINS.equals(catalogue) && "ecosystem".equals(member)) {
            return value instanceof String text && ECOSYSTEMS.contains(text);
        }
        if (DOMAINS.equals(catalogue) && "implementation".equals(member)) {
            return value instanceof String text && !text.isBlank();
        }
        return value != null;
    }

    private static Map<String, Object> finding(String catalogue, String pointer, String reason) {
        var finding = new LinkedHashMap<String, Object>();
        finding.put("file", "catalogues/" + catalogue + ".json");
        finding.put("pointer", pointer);
        finding.put("reason", reason);
        finding.put("class", "refuse_use");
        return finding;
    }

    private static Map<String, Object> changed(String catalogue, String key, RecordState recordState) {
        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_CATALOGUE, catalogue);
        body.put(KEY_RECORDS, List.of(recordState.toMap(key)));
        return body;
    }

    private static @Nullable Map<String, Object> bodyOf(MockHttpRequest request) {
        try {
            return JsonTree.asObject(JsonTree.parse(request.bodyText()));
        } catch (IOException _) {
            return null;
        }
    }

    private static @Nullable Long revisionOf(Map<String, Object> body) {
        if (!body.containsKey(KEY_REVISION)) {
            return null;
        }
        try {
            return JsonTree.integralNumber(body, KEY_REVISION, 0, Long.MAX_VALUE);
        } catch (IOException | IllegalArgumentException _) {
            return null;
        }
    }

    private static void conflict(MockHttpResponse response, String catalogue, String key, RecordState recordState)
            throws IOException {
        var body = new LinkedHashMap<String, Object>(changed(catalogue, key, recordState));
        body.put(KEY_ERROR, KEY_CONFLICT);
        response.json(409, body);
    }

    private static void invalid(MockHttpResponse response, String message, List<Map<String, Object>> findings)
            throws IOException {
        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_ERROR, ApiErrorCode.INVALID_ARGUMENTS.wire());
        body.put(KEY_MESSAGE, message);
        body.put(KEY_FINDINGS, findings);
        response.json(400, body);
    }

    private static void notFound(MockHttpResponse response, String message) throws IOException {
        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_ERROR, ApiErrorCode.TARGET_NOT_FOUND.wire());
        body.put(KEY_MESSAGE, message);
        response.json(404, body);
    }
}
