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
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.resource.HarnessEnrolmentResource;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.LineReaders;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator enrol-harness <client>}: records one machine-wide harness enrolment
 * (CLI &amp; Security § Harness Enrolment; PM-EXEC-1).
 * <p>
 * It is an operator verb (PM-SEC-3): the {@link OperatorGate} refuses it outside an interactive
 * terminal or inside a coding-agent environment before the executable is probed. The verb shows
 * the executable path, the version the probe reports, and the SHA-256 digest side by side with any
 * recorded values, and records nothing before the operator confirms the displayed facts. A changed
 * digest is the re-baseline of a tampered or self-updated enrolment, never a silent overwrite.
 */
@Command(name = "enrol-harness",
                    description = "Enrols the headless CLI of a client profile after showing path, version "
                                        + "and SHA-256.")
@OperatorVerb
@SuppressWarnings("java:S1075")
public final class EnrolHarnessCommand implements Callable<Integer> {

    private static final String PATH_HARNESSES = "/api/v1/harnesses/";
    private static final String SUFFIX_ENROL = "/enrol";
    private static final String ERR_HARNESS_VERSION_UNSUPPORTED = "harness_version_unsupported";
    private static final String KEY_REASON = "reason";

    /** The indentation of the recorded and the detected value below the name of what is compared. */
    private static final String VALUE_INDENT = "  ";

    private final OperatorContext context;

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Parameters(index = "0", paramLabel = "<harness_id>",
                        description = "Harness client id: claude, opencode, codex, or antigravity")
    String client = "";

    @Option(names = {"-y", "--yes"},
                        description = "Record the displayed enrolment without the interactive confirmation")
    boolean yes;

    @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
    boolean noInput;

    EnrolHarnessCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() throws IOException {
        var locale = context.clientEnvironment().locale();
        var safeClient = OutputSafety.stripControlSequences(client);
        // The harnesses are the machine's profiles, a set no parser knows: a word outside it is still
        // a usage error, refused before the operator is checked (01-commands.adoc#exit-codes).
        if (!HarnessDiscovery.isSupported(client, context.environment())) {
            throw Usage.refuse(spec, locale, "enrolment.harness.unsupported_client",
                                Map.of(HarnessEnrolmentResource.FIELD_CLIENT, safeClient));
        }
        context.gate().verify();
        var out = spec.commandLine().getOut();
        var err = spec.commandLine().getErr();

        HarnessDiscovery.Harness harness;
        try {
            harness = HarnessDiscovery.discover(client, context.environment());
        } catch (HarnessDiscovery.HarnessNotFoundException _) {
            err.println(MessageCatalogue.format(locale, "enrolment.harness.not_found",
                                Map.of(HarnessEnrolmentResource.FIELD_CLIENT, safeClient)));
            err.flush();
            return 1;
        } catch (HarnessDiscovery.HarnessProbeException e) {
            err.println(MessageCatalogue.format(locale, "enrolment.harness.probe_failed",
                                Map.of(HarnessEnrolmentResource.FIELD_CLIENT, safeClient,
                                                    KEY_REASON, e.reasonText(locale))));
            err.flush();
            return 1;
        }

        var recorded = fetchRecorded(client);
        render(out, locale, safeClient, recorded, harness);

        if (!yes) {
            if (noInput) {
                out.println(MessageCatalogue.get(locale, "enrolment.harness.confirm"));
                out.println(MessageCatalogue.format(locale, "operator.common.needs_choice", Map.of("option", "--yes")));
                out.flush();
                return StartPrompt.EXIT_NOT_FINISHED;
            }
            if (!confirm(out, locale)) {
                out.println(MessageCatalogue.get(locale, "enrolment.harness.declined"));
                out.flush();
                return 0;
            }
        }

        return sendEnrolment(out, err, locale, safeClient, recorded, harness);
    }

    private int sendEnrolment(PrintWriter out, PrintWriter err, String locale, String safeClient,
                        @Nullable HarnessEnrolmentResource recorded, HarnessDiscovery.Harness harness)
                        throws IOException {
        var requested = new HarnessEnrolmentResource(client, harness.executable().toString(),
                            harness.version(), harness.sha256Digest(),
                            HarnessEnrolmentResource.Status.DETECTED);
        var target = PATH_HARNESSES + OperatorUrlUtil.encodePathSegment(client) + SUFFIX_ENROL;
        var response = context.runtime(true).send(HttpRequest.json("POST", target, requested.toJson()));

        if (response.status() == 200 || response.status() == 201) {
            printEnrolmentResult(out, locale, safeClient, harness,
                                recordedStatus(recorded, harness) == HarnessEnrolmentResource.Status.UPDATED);
            return 0;
        }

        var reason = refusalReason(response.bodyText());
        if (response.status() == 400 || response.status() == 404 || response.status() == 409) {
            if (ERR_HARNESS_VERSION_UNSUPPORTED.equals(reason)) {
                err.println(MessageCatalogue.format(locale, "enrolment.harness.version_unsupported",
                                    Map.of(HarnessEnrolmentResource.FIELD_CLIENT, safeClient,
                                                        HarnessEnrolmentResource.FIELD_VERSION,
                                                        OutputSafety.stripControlSequences(harness.version()))));
            } else {
                err.println(MessageCatalogue.format(locale, "enrolment.harness.invalid",
                                    Map.of(HarnessEnrolmentResource.FIELD_CLIENT, safeClient,
                                                        KEY_REASON, OutputSafety.stripControlSequences(reason))));
            }
            err.flush();
            return 1;
        }
        throw new OperatorRefusedException("enrol-harness " + safeClient, response);
    }

    private void printEnrolmentResult(PrintWriter out, String locale, String safeClient,
                        HarnessDiscovery.Harness harness, boolean updated) {
        var key = updated ? "enrolment.harness.updated" : "enrolment.harness.done";
        out.println(OperatorStyle.done(MessageCatalogue.format(locale, key, Map.of(
                            HarnessEnrolmentResource.FIELD_CLIENT, safeClient,
                            HarnessEnrolmentResource.FIELD_EXECUTABLE_PATH,
                            OutputSafety.stripControlSequences(harness.executable().toString()),
                            HarnessEnrolmentResource.FIELD_VERSION,
                            OutputSafety.stripControlSequences(harness.version()))), OperatorStyle.of(context)));
        out.flush();
    }

    private @Nullable HarnessEnrolmentResource fetchRecorded(String clientId) throws IOException {
        var target = PATH_HARNESSES + OperatorUrlUtil.encodePathSegment(clientId);
        var response = context.runtime(true).send(HttpRequest.get(target));
        if (response.status() == 404) {
            return null;
        }
        if (response.status() != 200) {
            throw new OperatorRefusedException("enrol-harness " + OutputSafety.stripControlSequences(clientId),
                                response);
        }
        if (response.bodyText().isBlank()) {
            return null;
        }
        return HarnessEnrolmentResource.fromJson(response.bodyText());
    }

    private static HarnessEnrolmentResource.Status recordedStatus(
                        @Nullable HarnessEnrolmentResource recorded, HarnessDiscovery.Harness harness) {
        if (recorded != null && !recorded.sha256Digest().equals(harness.sha256Digest())) {
            return HarnessEnrolmentResource.Status.UPDATED;
        }
        return HarnessEnrolmentResource.Status.ENROLLED;
    }

    private static void render(PrintWriter out, String locale, String client,
                        @Nullable HarnessEnrolmentResource recorded, HarnessDiscovery.Harness harness) {
        out.println(MessageCatalogue.format(locale, "enrolment.harness.title",
                            Map.of(HarnessEnrolmentResource.FIELD_CLIENT, client)));
        // Recorded above detected, for the path, the version and the digest: beside each other two
        // digests are wider than any terminal, and a value that is cut cannot be compared.
        // The labels are measured as they are written: under LANG=C an umlaut is two letters.
        var recordedWord = MessageCatalogue.get(locale, "enrolment.harness.recorded");
        var detectedWord = MessageCatalogue.get(locale, "enrolment.harness.detected");
        var labelColumns = Math.max(AsciiOutput.cells(out, recordedWord), AsciiOutput.cells(out, detectedWord)) + 1;
        var labels = new Labels(VALUE_INDENT + AsciiOutput.pad(out, recordedWord, labelColumns),
                            VALUE_INDENT + AsciiOutput.pad(out, detectedWord, labelColumns));

        var notRecorded = MessageCatalogue.get(locale, "enrolment.harness.not_recorded");
        printPair(out, labels, MessageCatalogue.get(locale, "enrolment.harness.path"),
                            recorded != null ? recorded.executablePath() : notRecorded, harness.executable().toString());
        printPair(out, labels, MessageCatalogue.get(locale, "enrolment.harness.version"),
                            recorded != null ? recorded.version() : notRecorded, harness.version());
        printPair(out, labels, MessageCatalogue.get(locale, "enrolment.harness.sha256"),
                            recorded != null ? recorded.sha256Digest() : notRecorded, harness.sha256Digest());
        out.flush();
    }

    /** The two labels of a compared value, indented and padded to one width. */
    private record Labels(String recorded, String detected) {
    }

    /** One compared value: its name, then the recorded and the detected value below each other, whole. */
    private static void printPair(PrintWriter out, Labels labels, String name, @Nullable String recorded,
                        @Nullable String detected) {
        out.println(name);
        out.println(labels.recorded() + safe(recorded));
        out.println(labels.detected() + safe(detected));
    }

    private static String safe(@Nullable String value) {
        return OutputSafety.stripControlSequences(value == null ? "" : value);
    }

    private boolean confirm(PrintWriter out, String locale) throws IOException {
        try (var lease = context.openTerminal()) {
            var reader = LineReaders.on(lease.terminal());
            return new ChoicePrompt(reader, out, locale, "enrol-harness")
                                .title(MessageCatalogue.get(locale, "enrolment.harness.confirm"))
                                .leaveLabel(MessageCatalogue.get(locale, "operator.dialogue.label.enrol_harness"))
                                .askConsent();
        }
    }

    private static String refusalReason(String body) {
        try {
            var map = JsonTree.asObject(JsonTree.parse(body));
            var reason = JsonTree.string(map, KEY_REASON);
            if (reason == null) {
                reason = JsonTree.string(map, "error");
            }
            if (reason == null) {
                reason = JsonTree.string(map, "code");
            }
            return reason != null ? reason : "";
        } catch (IOException _) {
            return "";
        }
    }
}
