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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.decomposition.DecompositionCommitResult;
import de.planmarshall.api.decomposition.DecompositionInstructRequest;
import de.planmarshall.api.decomposition.EpicDecomposition;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.project.EnrolledProject;
import de.planmarshall.api.project.ProjectExplorer;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.source.git.LocalChangesPreview;
import de.planmarshall.api.source.lesson.UnclaimedLessonSummary;
import de.planmarshall.api.start.EntryOpenRequest;
import de.planmarshall.api.start.StartStateResource;

/**
 * The HTTP surface of the start contract a terminal dialogue drives (design <em>Starting Work</em>):
 * the entry opened under its project, its acts, its chat, the enrolled projects, and the epic's
 * decomposition. The recipes a start offers come with its state, never from the machine's list.
 */
final class StartApi {

    private static final String PROJECTS = "/api/v1/projects/";
    private static final String ENTRIES = "/api/v1/entries/";
    private static final String LINKS = "/links/";
    private static final String DECOMPOSITION = "/decomposition";
    private static final Pattern LINK_ID = Pattern.compile("[A-Za-z0-9:_-]+");

    private final OperatorContext context;

    /**
     * @param context the operator context
     */
    StartApi(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    /**
     * Opens an entry under its project.
     *
     * @param project the project id
     * @param request the opening request
     * @return the opened entry's state
     * @throws IOException on transport failure
     */
    StartStateResource open(String project, EntryOpenRequest request) throws IOException {
        var response = send(HttpRequest.json("POST",
                            PROJECTS + OperatorUrlUtil.encodePathSegment(project) + "/entries", request.toJson()));
        return state(response, "start " + request.kind().wireValue());
    }

    /**
     * @param entryId the entry
     * @return the entry's current state
     * @throws IOException on transport failure
     */
    StartStateResource fetch(String entryId) throws IOException {
        return state(send(HttpRequest.get(ENTRIES + OperatorUrlUtil.encodePathSegment(entryId))), "start");
    }

    /**
     * Applies one operator act of an entry.
     *
     * @param entryId the entry
     * @param linkId  the link id ({@code add_issue}, {@code remove:src-1}, …)
     * @param body    the act's body
     * @return the entry's new state
     * @throws IOException       on transport failure
     * @throws StartActException if the runtime refuses the act
     */
    StartStateResource act(String entryId, String linkId, Map<String, Object> body)
                        throws IOException {
        if (!LINK_ID.matcher(linkId).matches()) {
            throw new IllegalArgumentException("The link id names no operator act: " + linkId);
        }
        var response = send(HttpRequest.json("POST",
                            ENTRIES + OperatorUrlUtil.encodePathSegment(entryId) + LINKS + linkId,
                            JsonTree.write(body)));
        if (response.status() == 200) {
            return understood(response);
        }
        throw new StartActException(linkId, response);
    }

    /**
     * Previews the uncommitted changes of a project's checkout. The read records nothing.
     *
     * @param project the project id
     * @return the preview
     * @throws IOException on transport failure, or when the runtime refuses the read
     */
    LocalChangesPreview previewLocalChanges(String project) throws IOException {
        var response = send(HttpRequest.get(PROJECTS + OperatorUrlUtil.encodePathSegment(project)
                            + "/sources/local-changes/preview"));
        if (response.status() != 200) {
            throw new OperatorRefusedException("start", response);
        }
        return LocalChangesPreview.fromJson(response.bodyText());
    }

    /**
     * Reads the enrolled projects as the explorer reports them, through the explorer's own record,
     * so the start resolves its project from the same answer {@code --project ?} lists. A refused
     * read is no project; an answer that is not the explorer's is refused as a broken contract.
     *
     * @return the ids of the enrolled projects, or an empty list where the runtime refused the read
     * @throws IOException on transport failure or an answer that is not the explorer's
     */
    List<String> projects() throws IOException {
        var response = send(HttpRequest.get("/api/v1/projects"));
        if (response.status() != 200) {
            return List.of();
        }
        return ProjectExplorer.fromJson(response.bodyText()).allProjects().stream()
                            .map(EnrolledProject::projectId).toList();
    }

    /**
     * Reads the lessons of a project that no plan has claimed and none has retired, newest first, as
     * the lesson source offers them to choose from (UC-STA-8).
     *
     * @param project the project
     * @return the unclaimed lessons, in the runtime's order
     * @throws IOException on transport failure, a refused read, or an answer that is not the list
     */
    List<UnclaimedLessonSummary> unclaimedLessons(String project) throws IOException {
        var response = send(HttpRequest.get(PROJECTS + OperatorUrlUtil.encodePathSegment(project)
                            + "/sources/lessons"));
        if (response.status() != 200) {
            throw new OperatorRefusedException("unclaimed lessons", response);
        }
        var body = JsonTree.asObject(JsonTree.parse(response.bodyText()));
        var listed = body == null ? null : JsonTree.asArray(body.get("lessons"));
        if (listed == null) {
            throw new JsonFormatException("The runtime's answer lists no lessons");
        }
        var lessons = new ArrayList<UnclaimedLessonSummary>();
        for (var lesson : listed) {
            var fields = JsonTree.asObject(lesson);
            if (fields == null) {
                throw new JsonFormatException("A listed lesson is no object");
            }
            lessons.add(UnclaimedLessonSummary.fromMap(fields));
        }
        return lessons;
    }

    /**
     * @param project the project
     * @param epicId  the epic
     * @return the epic's decomposition, or {@code null} while none is drafted
     * @throws IOException on transport failure
     */
    @Nullable
    EpicDecomposition decomposition(String project, String epicId) throws IOException {
        var response = send(HttpRequest.get(decompositionPath(project, epicId)));
        if (response.status() == 404) {
            return null;
        }
        if (response.status() != 200) {
            throw new OperatorRefusedException("epic decomposition", response);
        }
        return EpicDecomposition.fromJson(response.bodyText());
    }

    /**
     * @param project the project
     * @param epicId  the epic
     * @return the decomposition with its checks run
     * @throws IOException on transport failure
     */
    @Nullable
    EpicDecomposition checkDecomposition(String project, String epicId) throws IOException {
        var response = send(HttpRequest.json("POST", decompositionPath(project, epicId) + "/check", "{}"));
        if (response.status() == 404) {
            return null;
        }
        if (response.status() != 200) {
            throw new OperatorRefusedException("epic decomposition", response);
        }
        return EpicDecomposition.fromJson(response.bodyText());
    }

    /**
     * @param project the project
     * @param epicId  the epic
     * @param request the operator's words
     * @return the rewritten decomposition
     * @throws IOException on transport failure
     */
    EpicDecomposition instruct(String project, String epicId, DecompositionInstructRequest request)
                        throws IOException {
        var response = send(HttpRequest.json("POST", decompositionPath(project, epicId) + "/instruct",
                            request.toJson()));
        if (response.status() != 200) {
            throw new OperatorRefusedException("epic decomposition", response);
        }
        return EpicDecomposition.fromJson(response.bodyText());
    }

    /**
     * @param project the project
     * @param epicId  the epic
     * @return the commit result, or {@code null} where a check still fails
     * @throws IOException on transport failure
     */
    @Nullable
    DecompositionCommitResult commit(String project, String epicId) throws IOException {
        var response = send(HttpRequest.json("POST", decompositionPath(project, epicId) + "/commit", "{}"));
        if (response.status() == 200) {
            return DecompositionCommitResult.fromJson(response.bodyText());
        }
        if (response.status() == 409) {
            return null;
        }
        throw new OperatorRefusedException("epic decomposition", response);
    }

    private static String decompositionPath(String project, String epicId) {
        return PROJECTS + OperatorUrlUtil.encodePathSegment(project) + "/epics/"
                            + OperatorUrlUtil.encodePathSegment(epicId) + DECOMPOSITION;
    }

    private HttpResponse send(HttpRequest request) throws IOException {
        return context.runtime(true).send(request);
    }

    private static StartStateResource state(HttpResponse response, String verb) throws IOException {
        if (response.status() == 200 || response.status() == 201) {
            return understood(response);
        }
        throw new OperatorRefusedException(verb, response);
    }

    private static StartStateResource understood(HttpResponse response) throws IOException {
        try {
            return StartStateResource.fromJson(response.bodyText());
        } catch (JsonFormatException unknown) {
            throw new AnswerNotUnderstoodException(unknown);
        }
    }

    /**
     * An answer of the runtime that is no state of the start this client knows; the dialogue says so in
     * the operator's locale and never takes it for a start.
     */
    static final class AnswerNotUnderstoodException extends IOException {
        private static final long serialVersionUID = 1L;

        private AnswerNotUnderstoodException(JsonFormatException cause) {
            super(cause);
        }
    }

    /**
     * An act the runtime refused; the dialogue prints {@link #message(String)} in the operator's locale
     * and asks again.
     */
    static final class StartActException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private static final String KEY_MESSAGE = "message";
        /** The member of an error body that names its code. */
        private static final String KEY_ERROR = "error";

        private final String linkId;
        private final @Nullable String bodyMessage;
        private final OperatorRefusedException refusal;
        private final @Nullable ApiErrorCode code;

        /**
         * @param linkId   the refused act's link id
         * @param response the runtime's refusal
         */
        StartActException(String linkId, HttpResponse response) {
            this.linkId = linkId;
            this.refusal = new OperatorRefusedException(KEY_ERROR, response);
            this.bodyMessage = checkedBodyMessage(response, refusal);
            this.code = codeOf(response);
        }

        /**
         * The body's message as the refusal's own parser read it: checked and capped, so a stack trace
         * or an over-long text never reaches a screen. A body that names no message member, or whose
         * message the parser rejected (an unreadable refusal, or a trace beside a code), has none.
         *
         * @param response the runtime's refusal
         * @param refusal  the refusal parsed from the same response
         * @return the checked message, or {@code null} when the screen takes the refusal's own text
         */
        private static @Nullable String checkedBodyMessage(HttpResponse response, OperatorRefusedException refusal) {
            if (bodyMember(response, KEY_MESSAGE) == null) {
                return null;
            }
            var checked = refusal.serverMessage();
            return checked == null || checked.isBlank() ? null : checked;
        }

        /**
         * The refusal's one line as a screen shows it: the refused act's link id, then the
         * catalogue's text of its error code in the operator's locale when the code is known, or
         * else the message the body names as the refusal's parser checked and capped it, or else the
         * refusal's own text, never a stack trace and never the bare HTTP status.
         *
         * @param locale the operator's locale (e.g. {@code "en"} or {@code "de"}), or {@code null} for the
         *               default locale
         * @return the text a screen shows for this refusal
         */
        String message(@Nullable String locale) {
            if (refusal.code() != null) {
                return linkId + ": " + refusal.message(locale);
            }
            return linkId + ": " + (bodyMessage != null ? bodyMessage : refusal.message(locale));
        }

        /**
         * The default-locale text of the refusal, for diagnostics only; a screen shows
         * {@link #message(String)} in the operator's locale instead.
         *
         * @return the refusal's text in the default locale
         */
        @Override
        public String getMessage() {
            return message(null);
        }

        /**
         * @return the error code of the refusal's body, or {@code null} when the body carries no known one
         */
        @Nullable
        ApiErrorCode code() {
            return code;
        }

        private static @Nullable ApiErrorCode codeOf(HttpResponse response) {
            var wire = bodyMember(response, KEY_ERROR);
            return wire == null ? null : ApiErrorCode.fromWireOrNull(wire);
        }

        /** @return the string member of an error body, or {@code null} when the body has none or is no JSON */
        private static @Nullable String bodyMember(HttpResponse response, String key) {
            try {
                var map = JsonTree.asObject(JsonTree.parse(response.bodyText()));
                return map == null ? null : JsonTree.string(map, key);
            } catch (IOException _) {
                return null;
            }
        }
    }
}
