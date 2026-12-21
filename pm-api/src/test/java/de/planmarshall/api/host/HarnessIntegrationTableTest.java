/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import de.planmarshall.api.json.JsonTree;

/**
 * PM-WATCH-CLIENT-25: the Harness Integration Table is a rendered view of the shipped profiles.
 * Per ADR 002 a test reads no documentation file, so the specification's current table cells are
 * carried here as the literal expectation; the comparison renders the profile side and fails when a
 * row of the expectation drifts from the shipped profiles. A review of the specification checks
 * that the literals below still match the table, and the comparison is exercised on a changed row.
 */
@DisplayName("Harness Integration Table vs shipped profiles")
class HarnessIntegrationTableTest {

    private static final Map<String, String> SPECIFICATION_ROWS = rowsOf("""
            |`claude`
            |`CLAUDE_CODE_SESSION_ID` present (set in the shell and in the environment of its MCP servers; its value is the session id); secondary: `CLAUDECODE=1`, `AI_AGENT` with the prefix `claude-code`; process-id marker `CLAUDE_PID` _(provisional)_; `detection.reaches: ["command", "serve"]`
            |`opencode`
            |`OPENCODE` or `OPENCODE_PID` present (the harness also sets a generic `AGENT=1`, which is no signal); process-id marker `OPENCODE_PID`; `detection.reaches: ["command", "serve"]`
            |`antigravity`
            |`ANTIGRAVITY_AGENT` present, visible to the commands the harness runs only (`detection.reaches: ["command", "serve"]`; <<antigravity-environment>>)
            |`codex`
            |`CODEX_THREAD_ID`, `CODEX_CI=1`, or `CODEX_SANDBOX` (`seatbelt` when sandboxed) present, visible to the commands the harness runs only (`detection.reaches: ["command", "serve"]`; <<codex-environment>>) _(provisional)_
            """);

    private static final Map<String, String[]> IDENTITY_ROWS = Map.of(
            "claude", new String[]{"[\"claude\",\"--version\"]", "(\\d+(?:\\.\\d+)+)"},
            "opencode", new String[]{"[\"opencode\",\"--version\"]", "(\\d+(?:\\.\\d+)+)"},
            "antigravity", new String[]{"[\"agy\",\"--version\"]", "(\\d+(?:\\.\\d+)+)"},
            "codex", new String[]{"[\"codex\",\"--version\"]", "(\\d+(?:\\.\\d+)+)"});

    private static Map<String, String> rowsOf(String table) {
        var rows = new LinkedHashMap<String, String>();
        var lines = table.lines().toList();
        for (var i = 0; i < lines.size() - 1; i += 2) {
            var profile = lines.get(i).strip();
            var id = profile.substring(2, profile.length() - 1);
            var detection = lines.get(i + 1).strip();
            rows.put(id, detection.substring(1));
        }
        return rows;
    }

    private static List<String> identityMismatches() {
        var mismatches = new ArrayList<String>();
        for (var profile : ProfileDocumentReader.readShippedProfiles()) {
            var row = IDENTITY_ROWS.get(profile.clientId());
            if (row == null) {
                mismatches.add("no identity row for " + profile.clientId());
                continue;
            }
            var expectedProbe = JsonTree.write(profile.identity().versionProbe());
            if (!row[0].equals(expectedProbe)) {
                mismatches.add(profile.clientId() + " version_probe mismatch: " + expectedProbe);
            }
            if (!row[1].equals(profile.identity().versionPattern())) {
                mismatches.add(profile.clientId() + " version_pattern mismatch: "
                        + profile.identity().versionPattern());
            }
        }
        return mismatches;
    }

    private static List<String> mismatches(Map<String, String> rows) {
        var profiles = ProfileDocumentReader.readShippedProfiles();
        var expectedIds = new HashSet<>(profiles.stream().map(ProfileDocumentReader.Profile::clientId).toList());
        var actualIds = new HashSet<>(rows.keySet());
        var mismatches = new ArrayList<String>();
        if (!expectedIds.equals(actualIds)) {
            mismatches.add("rows " + actualIds + " != profiles " + expectedIds);
        }
        for (var profile : profiles) {
            var cell = rows.get(profile.clientId());
            if (cell == null) {
                mismatches.add("no row for " + profile.clientId());
                continue;
            }
            var detection = profile.detection();
            for (var signal : detection.primarySignals()) {
                if (!mentionsSignal(cell, signal.variable())) {
                    mismatches.add(profile.clientId() + " primary signal missing: " + signal.variable());
                }
                if (signal.requiredValue() != null
                        && !cell.contains(signal.variable() + "=" + signal.requiredValue())) {
                    mismatches.add(profile.clientId() + " signal value missing: " + signal.variable() + "="
                            + signal.requiredValue());
                }
            }
            for (var signal : detection.secondarySignals()) {
                if (!mentionsSignal(cell, signal.variable())) {
                    mismatches.add(profile.clientId() + " secondary signal missing: " + signal.variable());
                }
                if (signal.requiredValue() != null
                        && !cell.contains(signal.variable() + "=" + signal.requiredValue())) {
                    mismatches.add(profile.clientId() + " secondary value missing: " + signal.variable() + "="
                            + signal.requiredValue());
                }
            }
            for (var marker : rawDetection(profile.clientId(), "process_markers")) {
                if (!cell.contains(marker)) {
                    mismatches.add(profile.clientId() + " process marker missing: " + marker);
                }
            }
            var reaches = rawDetection(profile.clientId(), "reaches");
            if (!reaches.isEmpty()) {
                var expected = "detection.reaches: [\"" + String.join("\", \"", reaches) + "\"]";
                if (!cell.contains(expected)) {
                    mismatches.add(profile.clientId() + " reaches missing: " + expected);
                }
            }
            var knownVariables = new HashSet<String>();
            detection.primarySignals().forEach(signal -> knownVariables.add(signal.variable()));
            detection.secondarySignals().forEach(signal -> knownVariables.add(signal.variable()));
            knownVariables.addAll(rawDetection(profile.clientId(), "process_markers"));
            // The table names the shared AI_AGENT variable and explicitly notes AGENT as no signal.
            knownVariables.add("AI_AGENT");
            for (var variable : backtickVariables(cell)) {
                if (!knownVariables.contains(variable) && !"AGENT".equals(variable)) {
                    mismatches.add(profile.clientId() + " mentions an unknown signal: " + variable);
                }
            }
        }
        return mismatches;
    }

    private static Set<String> backtickVariables(String cell) {
        var variables = new HashSet<String>();
        var matcher = Pattern.compile("`([A-Z][A-Z0-9_]+)(?:=[^`]*)?`").matcher(cell);
        while (matcher.find()) {
            variables.add(matcher.group(1));
        }
        return variables;
    }

    private static boolean mentionsSignal(String cell, String variable) {
        return cell.contains("`" + variable + "`") || cell.contains("`" + variable + "=");
    }

    @SuppressWarnings("unchecked")
    private static List<String> rawDetection(String clientId, String member) {
        try (var input = HarnessIntegrationTableTest.class.getClassLoader()
                     .getResourceAsStream("profiles/" + clientId + ".json")) {
            var document = (Map<String, Object>) JsonTree.parse(input.readAllBytes());
            var detection = (Map<String, Object>) document.get("detection");
            var values = (List<String>) detection.get(member);
            return values == null ? List.of() : values;
        } catch (IOException e) {
            throw new IllegalStateException("cannot read profile " + clientId, e);
        }
    }

    @Test
    @DisplayName("the table matches the shipped profiles cell for cell")
    void matchesShippedProfiles() {
        var mismatches = new ArrayList<>(mismatches(SPECIFICATION_ROWS));
        mismatches.addAll(identityMismatches());

        assertTrue(mismatches.isEmpty(), () -> "table drift: " + mismatches);
        assertEquals(4, SPECIFICATION_ROWS.size());
    }

    @Test
    @DisplayName("a changed row of the specification fails the comparison")
    void changedRowFails() {
        var changed = new LinkedHashMap<>(SPECIFICATION_ROWS);
        changed.put("claude", changed.get("claude").replace("CLAUDE_CODE_SESSION_ID",
                "CLAUDE_CODE_SESSION_ID_CHANGED"));

        assertFalse(mismatches(changed).isEmpty());
    }
}
