package de.planmarshall.operator.dialogue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

/** Scratch: writes every screen for the design documents; never committed. */
class SetupDumpTest {

    @Test
    void dump() throws Exception {
        for (var locale : new String[]{"en", "de"}) {
            var text = new StringBuilder();
            for (var entry : SetupScreens.states().entrySet()) {
                if (entry.getValue().links().isEmpty()) {
                    continue;
                }
                var source = new SetupScreens.Served(entry.getValue());
                source.later = entry.getKey().contains("@later");
                text.append("##### ").append(entry.getKey()).append('\n');
                try {
                    text.append(SetupScreens.run(source, locale, "?\n"));
                } catch (RuntimeException e) {
                    text.append(e);
                }
                text.append('\n');
            }
            Files.writeString(Path.of("/private/tmp/claude-501/s/430175972568/scratchpad/screens-" + locale + ".txt"),
                                text.toString().replaceAll("\u001b\\[[0-9;]*m", ""));
        }
    }
}
