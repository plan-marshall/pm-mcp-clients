package de.planmarshall.operator;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import de.planmarshall.mock.StandardScenarios;

/** Scratch: writes the output of the verbs for the design documents; never committed. */
class SetupVerbDumpTest {

    private record Run(String scenario, String input, String line) {
    }

    @Test
    void dump() throws Exception {
        var full = StandardScenarios.FULLY_ONBOARDED;
        var projects = StandardScenarios.PROJECTS_AND_START;
        var text = new StringBuilder();
        for (var run : List.of(new Run(full, "", "config plan-defaults --landing main --yes"),
                            new Run(full, "", "config roles --set outline=claude:sonnet-5.5:high --yes"),
                            new Run(full, "", "config providers --verify --yes"),
                            new Run(full, "", "config providers --verify"),
                            new Run(full, "?\nq\n", "config"),
                            new Run(full, "?5\n1\n\nq\n", "config consents"),
                            new Run(full, "1\n\n", "config documents"),
                            new Run(full, "", "config documents --mode copy --yes"),
                            new Run(full, "y\n", "credentials verify github"),
                            new Run(full, "geheim\n\ny\n", "credentials rotate github"),
                            new Run(full, "", "config credentials --store file --yes"),
                            new Run(full, "q\n", "config roles"),
                            new Run(full, "", "config language --interface xx --no-input"),
                            new Run(projects, "?\nq\n", "project setup pm-mcp-core"),
                            new Run(projects, "q\n", "project setup pm-mcp-core landing"),
                            new Run(projects, "q\n", "project setup cui-parent"),
                            new Run(projects, "", "project setup cui-parent landing"))) {
            text.append("$ pm-operator ").append(run.line()).append('\n');
            var outcome = StartTestSupport.runIn("en_US.UTF-8", run.scenario(), run.input(), run.line().split(" "));
            text.append(TestText.plain(outcome.rendered())).append("\n--- ").append(outcome.code()).append("\n\n");
        }
        Files.writeString(Path.of("/private/tmp/claude-501/s/430175972568/scratchpad/verbs.txt"), text.toString());
    }
}
