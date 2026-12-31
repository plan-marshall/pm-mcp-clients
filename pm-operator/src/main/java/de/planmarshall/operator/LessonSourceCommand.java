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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.source.lesson.LessonPremiseCheckResult;
import de.planmarshall.api.source.lesson.LessonPremiseEvidence;
import de.planmarshall.api.source.lesson.LessonReleaseResult;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator lesson}: verify a lesson's premise before a plan starts from it (UC-STA-8), and
 * hand a lesson about a shipped component to the operator as an issue ({@code PM-ARCH-2}).
 * <p>
 * {@code lesson check <lesson_id>} runs the premise check of a lesson against the repository tree
 * and prints what no longer holds. A plan starts from a lesson with {@code plan add --lesson <id>},
 * whose start offers the recovery of a broken premise ({@code use it anyway}, {@code retire},
 * {@code remove}) as states of the runtime (18-starting.adoc).
 */
@Command(name = "lesson", description = "Checks a lesson's premise, or prints a lesson as the issue you file.",
                    subcommands = {LessonSourceCommand.CheckCommand.class, LessonSourceCommand.ReleaseCommand.class})
@OperatorVerb
@SuppressWarnings("java:S1075")
public final class LessonSourceCommand implements Callable<Integer> {

    private static final String PATH_PROJECTS_PREFIX = "/api/v1/projects/";
    private static final String SEGMENT_SOURCES_LESSONS = "/sources/lessons/";
    private static final String SUFFIX_PREMISE_CHECK = "/premise-check";
    /** Where an issue about a shipped component is filed; the runtime writes to no tracker and names none. */
    private static final String TRACKER = "https://github.com/plan-marshall/plan-marshall-mcp/issues";
    private static final String ACTION_RELEASE = "/actions/lesson_release";
    private static final String RELEASE_REFUSED = "lesson_source.release.refused";
    private static final String NONE = "none";
    private static final String PARAM_LESSON = "lesson";

    @Spec
    CommandSpec spec = CommandSpec.create();

    LessonSourceCommand(OperatorContext context) {
        Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() {
        // A group verb without its sub-verb is a usage error: the usage on stderr, exit code 2.
        return Usage.missingSubcommand(spec);
    }

    /**
     * Verifies a lesson's premise against the repository tree.
     *
     * @param context   the operator context
     * @param projectId the project the lesson belongs to
     * @param lessonId  the lesson to check
     * @return the premise check result
     * @throws IOException on transport error or a refused check
     */
    static LessonPremiseCheckResult checkPremise(OperatorContext context, String projectId, String lessonId)
                        throws IOException {
        var response = context.runtime(true).send(HttpRequest.json("POST", lessonPath(projectId, lessonId,
                            SUFFIX_PREMISE_CHECK), "{}"));
        requireOk("lesson check", response);
        return LessonPremiseCheckResult.fromJson(response.bodyText());
    }

    /**
     * Prints the outcome of a premise check, with the missing files and symbols of a broken one.
     *
     * @param out   the client's output
     * @param check the premise check result
     */
    static void printCheck(PrintWriter out, String locale, LessonPremiseCheckResult check) {
        var lesson = safe(check.lessonId());
        switch (check.status()) {
            case LessonPremiseCheckResult.STATUS_HOLDS ->
                out.println(MessageCatalogue.format(locale, "lesson_source.check.holds", Map.of(PARAM_LESSON, lesson)));
            case LessonPremiseCheckResult.STATUS_UNAVAILABLE -> out.println(MessageCatalogue.format(locale,
                                "lesson_source.check.unavailable",
                                Map.of(PARAM_LESSON, lesson, "cause", safe(check.cause()))));
            default -> {
                out.println(MessageCatalogue.format(locale, "lesson_source.check.broken", Map.of(PARAM_LESSON, lesson)));
                printEvidence(out, locale, check);
            }
        }
        out.flush();
    }

    private static void printEvidence(PrintWriter out, String locale, LessonPremiseCheckResult check) {
        out.println("  " + MessageCatalogue.format(locale, "lesson_source.broken.title",
                            Map.of(PARAM_LESSON, safe(check.lessonId()), "count", check.evidence().size())));
        for (var evidence : check.evidence()) {
            out.println("    " + MessageCatalogue.format(locale, "lesson_source.evidence.line",
                                evidenceParams(locale, evidence)));
        }
    }

    private static Map<String, Object> evidenceParams(String locale, LessonPremiseEvidence evidence) {
        var params = new LinkedHashMap<String, Object>();
        params.put("kind", MessageCatalogue.get(locale, "lesson_source.evidence." + evidence.kind().wireValue()));
        params.put("name", safe(evidence.name()));
        params.put("path", evidence.expectedPath() == null ? NONE : safe(evidence.expectedPath()));
        params.put("commit", evidence.lastVerifiedCommit() == null ? NONE : safe(evidence.lastVerifiedCommit()));
        return params;
    }

    private static String lessonPath(String projectId, String lessonId, String suffix) {
        return PATH_PROJECTS_PREFIX + OperatorUrlUtil.encodePathSegment(projectId) + SEGMENT_SOURCES_LESSONS
                            + OperatorUrlUtil.encodePathSegment(lessonId) + suffix;
    }

    private static void requireOk(String verb, HttpResponse response) throws IOException {
        if (response.status() < 200 || response.status() >= 300) {
            throw new OperatorRefusedException(verb, response);
        }
    }

    private static String safe(@Nullable String value) {
        return OutputSafety.stripControlSequences(value == null ? "" : value);
    }

    @Command(name = "check", description = "Verifies a lesson's premise against the repository.")
    @OperatorVerb
    static final class CheckCommand implements Callable<Integer>, ChecksItsLine {

        @Spec
        CommandSpec spec = CommandSpec.create();

        @Parameters(index = "0", paramLabel = "<lesson_id>", description = HelpTexts.LESSON_ID)
        String lesson = "";

        @Option(names = "--project", descriptionKey = HelpTexts.PROJECT_OPTION_KEY,
                            description = HelpTexts.PROJECT_OPTION)
        @Nullable
        String projectOption;

        private final OperatorContext context;

        CheckCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public void refuseTheLine() {
            refuseBlankLesson(context, spec, lesson);
        }

        @Override
        public Integer call() throws IOException {
            refuseTheLine();
            var out = spec.commandLine().getOut();
            var locale = context.clientEnvironment().locale();
            var projectId = projectOf(context, spec, projectOption);
            if (projectId == null) {
                return 1;
            }
            var check = checkPremise(context, projectId, lesson);
            printCheck(out, locale, check);
            return check.holds() ? 0 : 1;
        }
    }

    /**
     * @param context the operator context
     * @param spec    the verb
     * @param lesson  the lesson the line names
     * @throws picocli.CommandLine.ParameterException the usage error of a blank id, which names no lesson
     */
    private static void refuseBlankLesson(OperatorContext context, CommandSpec spec, String lesson) {
        if (lesson.isBlank()) {
            throw Usage.refuse(spec, context.locale(), "lesson_source.action.lesson_required", Map.of());
        }
    }

    /**
     * @param context the operator context
     * @param spec    the verb
     * @param named   the value of {@code --project}, or {@code null}
     * @return the project named, else the enrolled project of the working directory, or {@code null}
     *         when there is none: the refusal is printed
     */
    private static @Nullable String projectOf(OperatorContext context, CommandSpec spec, @Nullable String named) {
        return named != null && !named.isBlank() ? named
                            : ProjectSelector.ofWorkingDirectory(context, spec.commandLine().getErr(),
                            context.clientEnvironment().locale());
    }

    /**
     * {@code lesson release --lesson <lesson_id>}: prints the issue body the runtime renders from the
     * stored lesson, for the operator to read and file ({@code PM-ARCH-2}). Nothing is sent to a
     * tracker, neither by the runtime nor by this client.
     */
    @Command(name = "release", description = "Prints a lesson as the issue you file on the tracker of plan-marshall.")
    @OperatorVerb
    static final class ReleaseCommand implements Callable<Integer>, ChecksItsLine {

        @Spec
        CommandSpec spec = CommandSpec.create();

        @Option(names = "--lesson", required = true, paramLabel = "<lesson_id>", description = HelpTexts.LESSON_ID)
        String lesson = "";

        @Option(names = "--project", descriptionKey = HelpTexts.PROJECT_OPTION_KEY,
                            description = HelpTexts.PROJECT_OPTION)
        @Nullable
        String projectOption;

        private final OperatorContext context;

        ReleaseCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public void refuseTheLine() {
            refuseBlankLesson(context, spec, lesson);
        }

        @Override
        public Integer call() throws IOException {
            refuseTheLine();
            context.gate().verify();
            var projectId = projectOf(context, spec, projectOption);
            if (projectId == null) {
                return 1;
            }
            var response = context.runtime(true).send(HttpRequest.json("POST",
                                PATH_PROJECTS_PREFIX + OperatorUrlUtil.encodePathSegment(projectId) + ACTION_RELEASE,
                                JsonTree.write(Map.of("lesson_id", lesson))));
            var result = refusal(response);
            if (result == null) {
                requireOk("lesson release", response);
                result = LessonReleaseResult.fromJson(response.bodyText());
            }
            return print(result);
        }

        /**
         * @param response the runtime's answer
         * @return the refused release a {@code 409} describes, or {@code null} for every other answer
         */
        private static @Nullable LessonReleaseResult refusal(HttpResponse response) {
            if (response.status() != 409) {
                return null;
            }
            try {
                var result = LessonReleaseResult.fromJson(response.bodyText());
                return LessonReleaseResult.STATUS_REFUSED.equals(result.status()) ? result : null;
            } catch (IOException _) {
                // A refusal that is no release result is rendered by its own code.
                return null;
            }
        }

        private int print(LessonReleaseResult result) throws IOException {
            var out = spec.commandLine().getOut();
            var locale = context.clientEnvironment().locale();
            var id = Map.of(PARAM_LESSON, safe(result.lessonId()));
            switch (result.status()) {
                case LessonReleaseResult.STATUS_RELEASED -> {
                    out.println(MessageCatalogue.format(locale, "lesson_source.release.title", id));
                    out.println();
                    out.println(safe(result.issueBody()));
                    out.println();
                    out.println(MessageCatalogue.format(locale, "lesson_source.release.next",
                                        Map.of(PARAM_LESSON, safe(result.lessonId()), "tracker", TRACKER)));
                }
                case LessonReleaseResult.STATUS_ALREADY_PROMOTED -> {
                    out.println(MessageCatalogue.format(locale, "lesson_source.release.already", id));
                    var body = result.issueBody();
                    if (body != null && !body.isBlank()) {
                        out.println();
                        out.println(safe(body));
                    }
                }
                case LessonReleaseResult.STATUS_REFUSED -> {
                    return ConfigCommand.refuse(spec.commandLine().getErr(), refusedLine(locale, result));
                }
                default -> throw new JsonFormatException("The release of a lesson has no status "
                                    + safe(result.status()));
            }
            out.flush();
            return 0;
        }

        private static String refusedLine(String locale, LessonReleaseResult result) {
            var key = RELEASE_REFUSED + "." + result.reason();
            var reason = MessageCatalogue.format(locale,
                                MessageCatalogue.hasKey(locale, key) ? key : RELEASE_REFUSED + ".other",
                                Map.of("duplicates", safe(String.join(", ", result.duplicates()))));
            return MessageCatalogue.format(locale, RELEASE_REFUSED,
                                Map.of(PARAM_LESSON, safe(result.lessonId()), "reason", reason));
        }
    }
}
