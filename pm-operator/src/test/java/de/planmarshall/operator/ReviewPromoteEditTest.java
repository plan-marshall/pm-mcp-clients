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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * PLAN-24 D4: the findings review offers the acts its item shows a proposal for. Promote, edit and
 * accept the remaining are offered and sent (TE-162), the keys read as the design's words (TE-192),
 * the prompt names its leave key and {@code ?} (TE-191), and the item line names the disposition in
 * the catalogue's word without repeating the statement (TE-201).
 */
@DisplayName("the findings review: promote, edit and accept")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class ReviewPromoteEditTest {

    private static final String EPIC = "e";

    private static final String PROMOTE = "/review/items/F-1/promote";
    private static final String EDIT = "/review/items/F-1/edit";
    private static final String STAGE = "/review/plan/stage";
    private static final String ACCEPT = "/review/read-back/accept";
    private static final String DISCARD = "/review/read-back/discard";

    private RuntimeFixture fixture;
    private VirtualScreenTerminal virtual;
    private StringWriter out;
    private String statement;
    private String rule;
    private String ruleAfter;
    private String draftedPlan;
    private String deliverable;
    private String deliverableAfter;
    private String origin;
    private String objective;
    private String surface;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
        fixture.writeToken("test-token");
        virtual = VirtualScreenTerminal.create(160, 40);
        out = new StringWriter();
        statement = Generators.letterStrings(30, 30).next();
        rule = Generators.letterStrings(12, 24).next();
        ruleAfter = rule + " " + Generators.letterStrings(8, 24).next();
        draftedPlan = Generators.letterStrings(8, 16).next();
        deliverable = Generators.letterStrings(12, 24).next();
        deliverableAfter = deliverable + " " + Generators.letterStrings(4, 12).next();
        origin = words();
        objective = words();
        surface = words();
    }

    @AfterEach
    void tearDown() throws Exception {
        virtual.close();
        fixture.close();
    }

    private String item(String state) {
        return """
                            {"item_id":"F-1","register":"findings","statement":"%s",
                             "rules":["%s"],"origin":"%s",
                             "trust":"trusted","state":"%s",
                             "proposal":{"kind":"promote","rationale":"two modules"}}"""
                            .formatted(statement, rule, origin, state);
    }

    /** The plan the planning role drafted from the item. */
    private String draft() {
        return """
                            ,"drafted_plan":{"plan_id":"%s","objective":"%s",
                              "deliverables":["%s"],"surface":["%s"],"dependencies":[]}"""
                            .formatted(draftedPlan, objective, deliverable, surface);
    }

    /** The read-back of a redrafted plan: its deliverable before and after the instruction. */
    private String planReadBack() {
        return """
                            ,"read_back":{"kind":"plan","before":"%s",
                              "after":"%s"}""".formatted(deliverable, deliverableAfter);
    }

    /** The read-back of an edited item: its rule before and after the instruction. */
    private String itemReadBack() {
        return """
                            ,"read_back":{"kind":"rules","before":"%s",
                              "after":"%s"}""".formatted(rule, ruleAfter);
    }

    private String review(String state, String extra) {
        var open = "open".equals(state);
        return "{\"review_id\":\"R-1\",\"epic_id\":\"e\",\"register\":\"findings\",\"state\":\"open\",\"decided\":"
                            + (open ? 0 : 1) + ",\"total\":1,\"items\":[" + item(state) + "]" + extra + "}";
    }

    /** Serves the open review, and for each act the review the runtime answers it with. */
    private FakeRuntimeServer serve() throws IOException {
        var drafted = new AtomicBoolean();
        return fixture.start((request, response) -> {
            var path = request.target();
            if (path.endsWith(PROMOTE)) {
                drafted.set(true);
                response.json(200, review("open", request.bodyText().contains("instruction")
                                    ? draft() + planReadBack() : draft()));
            } else if (path.endsWith(EDIT)) {
                response.json(200, review("open", itemReadBack()));
            } else if (path.endsWith(ACCEPT) || path.endsWith(DISCARD)) {
                response.json(200, review("open", drafted.get() ? draft() : ""));
            } else if (path.endsWith(STAGE)) {
                response.json(200, review("promoted", ""));
            } else if (path.contains("/disposition")) {
                response.json(200, review("kept", ""));
            } else if (path.contains("/review?")) {
                response.json(200, review("open", ""));
            } else {
                response.send(404, null, "");
            }
        });
    }

    @Test
    @DisplayName("a promote the runtime answers without a draft says so and stages nothing")
    void promoteWithoutADraftIsSaid() throws Exception {
        var server = fixture.start((request, response) -> response.json(200, review("open", "")));

        run("en", "p\nq\n");

        assertAll(
                            () -> assertTrue(out.toString().contains("The planning role returned no draft; nothing is "
                                                + "staged, and the item stays open."), out.toString()),
                            () -> assertTrue(acts(server).stream().noneMatch(act -> act.startsWith(STAGE)),
                                                acts(server).toString()));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {"en | d | q | The reason is required.",
                        "de | l | v | Der Grund ist erforderlich."})
    @DisplayName("a drop without a reason is asked again, and only the reason is sent (TE-167)")
    void dropNeedsAReason(String locale, String drop, String leave, String line) throws Exception {
        var reason = Generators.letterStrings(8, 20).next();
        var server = serve();

        run(locale, drop + "\n  \n" + reason + "\n" + leave + "\n");

        assertAll(
                            () -> assertTrue(out.toString().contains(line), out.toString()),
                            () -> assertEquals(1, acts(server).stream().filter(act -> act.contains("/disposition")).count(),
                                                acts(server).toString()),
                            () -> assertTrue(acts(server).stream().anyMatch(act -> act.contains(reason)),
                                                acts(server).toString()));
    }

    @Test
    @DisplayName("a refused stage is said and keeps the draft: the next promote asks to stage it and drafts nothing new")
    void refusedStageKeepsTheDraft() throws Exception {
        var refusals = new AtomicInteger();
        var server = fixture.start((request, response) -> {
            var path = request.target();
            if (path.endsWith(PROMOTE)) {
                response.json(200, review("open", draft()));
            } else if (path.endsWith(STAGE) && refusals.getAndIncrement() == 0) {
                response.json(409, "{\"error\":{\"code\":\"conflict\",\"message\":\"the ledger moved\"}}");
            } else if (path.endsWith(STAGE)) {
                response.json(200, review("promoted", ""));
            } else {
                response.json(200, review("open", ""));
            }
        });

        run("en", "p\n\np\n\nq\n");

        var sent = acts(server).stream().map(act -> act.substring(0, act.indexOf(' '))).toList();
        assertAll(
                            () -> assertEquals(List.of(PROMOTE, STAGE, STAGE), sent, out.toString()),
                            () -> assertTrue(out.toString().contains("F-1 promoted"), out.toString()));
    }

    @Test
    @DisplayName("a draft that waited before this promote is named as such, and staging names the plan, not the item")
    void waitingDraftIsNotClaimedForTheItem() throws Exception {
        var server = fixture.start((request, response) -> response.json(200,
                            review(request.target().endsWith(STAGE) ? "promoted" : "open", draft())));

        run("en_US.UTF-8", "p\n\nq\n");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(List.of(STAGE + " {\"register\":\"findings\"}"), acts(server), text),
                            () -> assertTrue(text.contains("A plan drafted before is still waiting: "), text),
                            () -> assertTrue(text.contains(" staged"), text),
                            () -> assertFalse(text.contains("F-1 promoted"), text));
    }

    @ParameterizedTest(name = "{0} at the instruction prompt after {1}")
    @CsvSource({"en_US.UTF-8,q,e", "de_DE.UTF-8,v,i", "en_US.UTF-8,q,p|e", "de_DE.UTF-8,v,p|i"})
    @DisplayName("the leave key at an instruction prompt leaves, and no instruction is sent")
    void leaveKeyAtTheInstructionPromptSendsNothing(String lang, String leave, String way) throws Exception {
        var server = serve();

        assertEquals(0, run(lang, way.replace('|', '\n') + "\n" + leave + "\n"));

        assertTrue(acts(server).stream().noneMatch(act -> act.contains("instruction")), acts(server).toString());
    }

    @Test
    @DisplayName("a refused redraft is said and keeps the draft that stands: Enter stages it")
    void refusedRedraftKeepsTheDraft() throws Exception {
        var server = fixture.start((request, response) -> {
            var path = request.target();
            if (path.endsWith(PROMOTE) && request.bodyText().contains("instruction")) {
                response.json(409, "{\"error\":{\"code\":\"conflict\",\"message\":\"the ledger moved\"}}");
            } else if (path.endsWith(STAGE)) {
                response.json(200, review("promoted", ""));
            } else {
                response.json(200, review("open", path.endsWith(PROMOTE) ? draft() : ""));
            }
        });

        run("en_US.UTF-8", "p\ne\n" + words() + "\n\nq\n");

        var sent = acts(server).stream().map(act -> act.substring(0, act.indexOf(' '))).toList();
        assertAll(
                            () -> assertEquals(List.of(PROMOTE, PROMOTE, STAGE), sent, out.toString()),
                            () -> assertTrue(out.toString().contains("F-1 promoted"), out.toString()));
    }

    @Test
    @DisplayName("every prompt of the promote ends in one mark")
    void promptsEndInOneMark() throws Exception {
        serve();

        run("en_US.UTF-8", "p\ne\n" + words() + "\n\nb\nq\n");

        var plain = out.toString().replaceAll("\u001B\\[[0-9;]*m", "").replaceAll("\\s+", " ");
        assertAll(
                            () -> assertTrue(plain.contains("Stage it? [Enter]"), plain),
                            () -> assertFalse(plain.contains("\u203a \u203a"), plain));
    }

    private int run(String lang, String keys) throws IOException {
        return run(lang, "findings", keys);
    }

    private int run(String lang, String register, String keys) throws IOException {
        virtual.type(keys);
        virtual.endOfInput();
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", lang);
        var context = new OperatorContext(env, fixture.base().getParent(), true, ClientEnvironment.capture(env),
                            virtual::terminal, null);
        return ReviewDialogue.run(context, new PrintWriter(out), EPIC, register, false);
    }

    /** What was printed, without the styles. */
    private String plain() {
        return out.toString().replaceAll("\u001b\\[[0-9;]*m", "");
    }

    /** The acts sent, each as the end of its path and its body. */
    private static List<String> acts(FakeRuntimeServer server) {
        return server.requests().stream().filter(request -> "POST".equals(request.method()))
                            .map(request -> request.target().substring(request.target().indexOf("/review"))
                                                + " " + request.bodyText())
                            .toList();
    }

    private static String words() {
        return Generators.letterStrings(8, 20).next();
    }

    @Nested
    @DisplayName("the item and its prompt")
    class ItemAndPrompt {

        @Test
        @DisplayName("the prompt offers promote, edit and accept in the design's words, a leave key and ? (TE-162, TE-191, TE-192)")
        void promptNamesItsKeys() throws Exception {
            serve();

            assertEquals(0, run("en_US.UTF-8", "q\n"));

            assertTrue(out.toString().contains("k) keep   d) drop   p) promote ←   e) edit   h) chat   "
                                + "r) accept the remaining 1   f) finish   q) leave   ?   › "), out.toString());
        }

        @Test
        @DisplayName("the German prompt offers the same acts")
        void germanPromptNamesItsKeys() throws Exception {
            serve();

            assertEquals(0, run("de_DE.UTF-8", "v\n"));

            assertTrue(out.toString().contains("h) behalte   l) verwirf   p) mach einen Plan daraus ←   i) bearbeite   "
                                                    + "t) chatte   r) nimm den übrigen an   f) schließe ab   v) verlassen   ?   › "),
                                out.toString());
        }

        @Test
        @DisplayName("the item line names the disposition in the catalogue's word and not the statement again (TE-201)")
        void itemLineNamesTheDisposition() throws Exception {
            serve();

            assertEquals(0, run("de_DE.UTF-8", "v\n"));

            var lines = out.toString().lines().toList();
            assertAll(
                                () -> assertTrue(lines.contains("F-1   offen"), lines.toString()),
                                () -> assertEquals(1, lines.stream()
                                                                        .filter(line -> line.contains(statement)).count(),
                                                    lines.toString()));
        }

        @Test
        @DisplayName("Enter alone does not leave the review: it is answered and the prompt asked again")
        void enterDoesNotLeave() throws Exception {
            var server = serve();

            assertEquals(0, run("en_US.UTF-8", "\nq\n"));

            assertAll(
                                () -> assertTrue(out.toString().contains("Enter does nothing here; type one of the keys."),
                                                    out.toString()),
                                () -> assertEquals(List.of(), acts(server)));
        }

        @Test
        @DisplayName("? explains the review and asks again")
        void helpExplains() throws Exception {
            var server = serve();

            assertEquals(0, run("en_US.UTF-8", "?\nq\n"));

            assertAll(
                                () -> assertTrue(out.toString().contains("Each key decides this item; nothing is written to "
                                                                        + "the ledger before you finish. q leaves, and what you decided stays."),
                                                    out.toString()),
                                () -> assertFalse(out.toString().contains("is not offered here"), out.toString()),
                                () -> assertEquals(List.of(), acts(server)));
        }

        @Test
        @DisplayName("an input that is no key is answered with the keys offered")
        void notOffered() throws Exception {
            serve();

            assertEquals(0, run("en_US.UTF-8", "z\nq\n"));

            assertTrue(out.toString().contains("z is not offered here: k, d, p, e, h, r, f, ?, q"), out.toString());
        }

    }

    @Nested
    @DisplayName("accept the remaining")
    class AcceptTheRemaining {

        private final Map<String, String> rationales = new LinkedHashMap<>();
        private final Map<String, String> states = new LinkedHashMap<>();
        private final Map<String, String> kinds = new LinkedHashMap<>();
        private final Set<String> refused = new HashSet<>();
        private final AtomicInteger refusedFinishes = new AtomicInteger();

        /** Puts an open item with its proposal into the review; {@code null} is an item without one. */
        private void open(String id, String kind) {
            states.put(id, "open");
            kinds.put(id, kind);
            rationales.put(id, words());
        }

        /** One open item of each proposal core makes, one with a proposal of another name, and one without. */
        private void openOneOfEach() {
            open("F-1", "keep");
            open("F-2", "drop");
            open("F-3", "move_to_watches");
            open("F-4", "promote");
            open("F-5", "merge");
            open("F-6", null);
        }

        private String remaining(String register) {
            var items = states.keySet().stream().map(id -> """
                                {"item_id":"%s","register":"%s","statement":"%s","rules":[],"origin":"%s",
                                 "trust":"trusted","state":"%s"%s}""".formatted(id, register, statement, origin,
                                states.get(id), kinds.get(id) == null ? ""
                                                    : ",\"proposal\":{\"kind\":\"%s\",\"rationale\":\"%s\"}"
                                                                        .formatted(kinds.get(id), rationales.get(id)))).toList();
            var decided = states.values().stream().filter(state -> !"open".equals(state)).count();
            return "{\"review_id\":\"R-1\",\"epic_id\":\"e\",\"register\":\"" + register
                                + "\",\"state\":\"item\",\"decided\":" + decided + ",\"total\":" + states.size()
                                + ",\"items\":[" + String.join(",", items) + "]}";
        }

        /** Serves the items; an item named refused is refused once, as when another client decided. */
        private FakeRuntimeServer serveItems(String register) throws IOException {
            return fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/disposition")) {
                    var id = path.substring(path.indexOf("/review/") + 8, path.lastIndexOf('/'));
                    if (refused.remove(id)) {
                        response.json(409, "{\"error\":{\"code\":\"conflict\",\"message\":\"the ledger moved\"}}");
                        return;
                    }
                    states.put(id, "kept");
                }
                if (path.endsWith("/review/commit") && refusedFinishes.getAndDecrement() > 0) {
                    response.json(409, "{\"error\":{\"code\":\"conflict\",\"message\":\"the ledger moved\"}}");
                    return;
                }
                response.json(200, remaining(register));
            });
        }

        @Test
        @DisplayName("does what was proposed for each item, leaves the one proposed for a plan open and counts it")
        void acceptRemainingIsSent() throws Exception {
            openOneOfEach();
            var server = serveItems("findings");

            assertEquals(0, run("en_US.UTF-8", "r\ny\nq\n"));

            var text = out.toString();
            assertAll(
                                () -> assertEquals(List.of("/review/F-1/disposition {\"disposition\":\"kept\"}",
                                                    "/review/F-2/disposition {\"disposition\":\"dropped\",\"reason\":\""
                                                                        + rationales.get("F-2") + "\"}",
                                                    "/review/F-3/disposition {\"disposition\":\"watch\"}"), acts(server), text),
                                () -> assertTrue(text.contains("F-1 kept as a finding"), text),
                                () -> assertTrue(text.contains("F-2 dropped"), text),
                                () -> assertTrue(text.contains("F-3 moved to the watches"), text),
                                () -> assertTrue(text.contains("1 item is proposed for a plan and stays open: "
                                                    + "read its draft first."), text),
                                () -> assertTrue(text.contains("2 items have no proposal to take and stay open."), text),
                                () -> assertTrue(text.lines().toList().contains("F-4   open"), text),
                                () -> assertFalse(plain().contains("›   ›"), "one prompt mark ends a prompt: " + plain()));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en_US.UTF-8 | r | q | keep | drop | move to the watches | promote to a plan | no proposal | stays open | Take the proposal for these 3 items?",
                            "de_DE.UTF-8 | r | v | behalten | verwerfen | zu den Beobachtungen verschieben | zu einem Plan machen | kein Vorschlag | bleibt offen | Den Vorschlag für diese 3 Einträge übernehmen?"})
        @DisplayName("the confirmation lists each item with its proposal, and a no sends nothing")
        void confirmationShowsTheProposals(String lang, String key, String leave, String keep, String drop, String move,
                            String promote, String none, String stays, String question) throws Exception {
            openOneOfEach();
            var server = serveItems("findings");

            assertEquals(0, run(lang, key + "\nn\n" + leave + "\n"));

            var lines = out.toString().lines().map(String::strip).toList();
            assertAll(
                                () -> assertTrue(lines.contains(keep + " · " + rationales.get("F-1")), lines.toString()),
                                () -> assertTrue(lines.contains(drop + " · " + rationales.get("F-2")), lines.toString()),
                                () -> assertTrue(lines.contains(move + " · " + rationales.get("F-3")), lines.toString()),
                                () -> assertTrue(lines.contains(promote + " · " + stays + " · " + rationales.get("F-4")),
                                                    lines.toString()),
                                () -> assertEquals(2, lines.stream().filter((none + " · " + stays)::equals).count(),
                                                    lines.toString()),
                                () -> assertTrue(lines.stream().anyMatch(line -> line.contains(question)), lines.toString()),
                                () -> assertEquals(List.of(), acts(server)));
        }

        @Test
        @DisplayName("keeps a watch as a watch and leaves a watch open that is proposed for the watches")
        void acceptTheRemainingWatches() throws Exception {
            open("W-1", "keep");
            open("W-2", "move_to_watches");
            var server = serveItems("watches");

            assertEquals(0, run("en_US.UTF-8", "watches", "r\ny\nq\n"));

            assertEquals(List.of("/review/W-1/disposition {\"disposition\":\"watch\"}"), acts(server));
        }

        @Test
        @DisplayName("asks nothing where no proposal can be taken, and says why the items stay open")
        void nothingToTake() throws Exception {
            open("F-1", "promote");
            var server = serveItems("findings");

            assertEquals(0, run("en_US.UTF-8", "r\nq\n"));

            assertAll(
                                () -> assertFalse(out.toString().contains("Take the proposal"), out.toString()),
                                () -> assertTrue(out.toString().contains("1 item is proposed for a plan and stays open"),
                                                    out.toString()),
                                () -> assertEquals(List.of(), acts(server)));
        }

        @ParameterizedTest(name = "with the proposal {0}")
        @CsvSource({"keep, f", "'', y"})
        @DisplayName("a refused Finish is said and leaves the review open, also where every item is decided")
        void refusedFinishDoesNotEndTheReview(String kind, String first) throws Exception {
            open("F-1", "keep");
            if (kind.isEmpty()) {
                states.put("F-1", "kept");
            }
            refusedFinishes.set(1);
            var server = serveItems("findings");
            var again = "f".equals(first) ? "f\ny\n" : "y\n";

            assertEquals(0, run("en_US.UTF-8", again + again));

            var text = out.toString();
            assertAll(
                                () -> assertEquals(2, server.requests().stream()
                                                    .filter(request -> request.target().endsWith("/review/commit")).count(), text),
                                () -> assertTrue(text.contains("The review act did not go through: "), text),
                                () -> assertEquals(1, text.lines().filter(line -> line.contains("written to the ledger")).count(),
                                                    text));
        }

        @Test
        @DisplayName("a no after a refused Finish leaves the review")
        void noAfterARefusedFinishLeaves() throws Exception {
            open("F-1", "keep");
            states.put("F-1", "kept");
            refusedFinishes.set(1);
            serveItems("findings");

            assertEquals(0, run("en_US.UTF-8", "y\nn\n"));

            assertFalse(out.toString().contains("written to the ledger"), out.toString());
        }

        @Test
        @DisplayName("prints why an act was refused, goes on with the next item, and asks the refused one again")
        void refusedActDoesNotEndTheReview() throws Exception {
            open("F-1", "keep");
            open("F-2", "keep");
            refused.add("F-1");
            var server = serveItems("findings");

            assertEquals(0, run("en_US.UTF-8", "r\ny\nq\n"));

            var text = out.toString();
            assertAll(
                                () -> assertEquals(2, acts(server).size(), text),
                                () -> assertTrue(text.contains("F-1: the review act did not go through: "), text),
                                () -> assertFalse(text.contains("F-1 kept"), text),
                                () -> assertTrue(text.contains("F-2 kept as a finding"), text),
                                () -> assertTrue(text.contains("1 of 2 decided"), text));
        }

        @Test
        @DisplayName("a refused drop leaves the review open and offers the typed reason again")
        void refusedDropOffersTheReasonAgain() throws Exception {
            open("F-1", "keep");
            refused.add("F-1");
            var server = serveItems("findings");
            var reason = words();

            assertEquals(0, run("en_US.UTF-8", "d\n" + reason + "\nd\n\nn\n"));

            var text = out.toString();
            var act = "/review/F-1/disposition {\"disposition\":\"dropped\",\"reason\":\"" + reason + "\"}";
            assertAll(
                                () -> assertEquals(List.of(act, act), acts(server), text),
                                () -> assertTrue(text.contains("F-1: the review act did not go through: "), text),
                                () -> assertTrue(text.contains("Why do you drop it? [" + reason + "]"), text),
                                () -> assertTrue(text.contains("F-1 dropped"), text));
        }

        @Test
        @DisplayName("a refused keep leaves the review open and asks the item again")
        void refusedKeepAsksAgain() throws Exception {
            open("F-1", "keep");
            refused.add("F-1");
            var server = serveItems("findings");

            assertEquals(0, run("en_US.UTF-8", "k\n\nk\n\nn\n"));

            assertAll(
                                () -> assertEquals(2, acts(server).size(), out.toString()),
                                () -> assertTrue(out.toString().contains("F-1 kept as a finding"), out.toString()),
                                () -> assertFalse(plain().contains("›   ›"), "one prompt mark ends a prompt: " + plain()));
        }
    }

    @Nested
    @DisplayName("promote to a plan")
    class Promote {

        @Test
        @DisplayName("p drafts the plan, shows it, and Enter stages it")
        void promoteStages() throws Exception {
            var server = serve();

            assertEquals(0, run("en_US.UTF-8", "p\n\nn\n"));

            var text = out.toString();
            assertAll(
                                () -> assertEquals(List.of(PROMOTE + " {\"register\":\"findings\"}",
                                                    STAGE + " {\"register\":\"findings\"}"), acts(server)),
                                () -> assertTrue(text.contains("the planning role drafts the plan"), text),
                                () -> assertTrue(text.contains("Plan " + draftedPlan), text),
                                () -> assertTrue(text.contains("Stage it? [Enter]   e) edit   b) back   ?   › "), text),
                                () -> assertTrue(text.contains("F-1 promoted: " + draftedPlan + " staged"), text));
        }

        @Test
        @DisplayName("b leaves the draft unstaged and returns to the item")
        void backStagesNothing() throws Exception {
            var server = serve();

            assertEquals(0, run("en_US.UTF-8", "p\nb\nq\n"));

            assertEquals(List.of(PROMOTE + " {\"register\":\"findings\"}"), acts(server));
        }

        @Test
        @DisplayName("e instructs the draft, the read-back shows old against new, and Enter takes it")
        void editTheDraft() throws Exception {
            var server = serve();
            var words = words();

            assertEquals(0, run("en_US.UTF-8", "p\ne\n" + words + "\n\n\nn\n"));

            var text = out.toString();
            assertAll(
                                () -> assertEquals(List.of(PROMOTE + " {\"register\":\"findings\"}",
                                                    PROMOTE + " {\"register\":\"findings\",\"instruction\":\"" + words + "\"}",
                                                    ACCEPT + " {\"register\":\"findings\"}",
                                                    STAGE + " {\"register\":\"findings\"}"), acts(server)),
                                () -> assertTrue(text.contains("What should change in the drafted plan?"), text),
                                () -> assertTrue(text.contains("the planning role drafts the plan again"), text),
                                () -> assertTrue(text.contains("  - " + deliverable), text),
                                () -> assertTrue(text.contains("  + " + deliverableAfter), text),
                                () -> assertTrue(text.contains("Accept? [Enter]   i) instruct again   x) discard   ?   › "),
                                                    text));
        }

        @Test
        @DisplayName("x discards the new draft and i instructs again")
        void discardAndInstructAgain() throws Exception {
            var server = serve();
            var first = words();
            var second = words();

            assertEquals(0, run("en_US.UTF-8", "p\ne\n" + first + "\ni\n" + second + "\nx\nb\nq\n"));

            assertEquals(List.of(PROMOTE + " {\"register\":\"findings\"}",
                                PROMOTE + " {\"register\":\"findings\",\"instruction\":\"" + first + "\"}",
                                PROMOTE + " {\"register\":\"findings\",\"instruction\":\"" + second + "\"}",
                                DISCARD + " {\"register\":\"findings\"}"), acts(server));
        }

        @Test
        @DisplayName("words left empty send no instruction")
        void emptyWordsSendNothing() throws Exception {
            var server = serve();

            assertEquals(0, run("en_US.UTF-8", "p\ne\n\nb\nq\n"));

            assertEquals(List.of(PROMOTE + " {\"register\":\"findings\"}"), acts(server));
        }
    }

    @Nested
    @DisplayName("edit an item")
    class Edit {

        @Test
        @DisplayName("e sends the operator's words, the read-back shows old against new, and Enter applies it")
        void editApplies() throws Exception {
            var server = serve();
            var words = words();

            assertEquals(0, run("en_US.UTF-8", "e\n" + words + "\n\nq\n"));

            var text = out.toString();
            assertAll(
                                () -> assertEquals(List.of(
                                                    EDIT + " {\"register\":\"findings\",\"instruction\":\"" + words + "\"}",
                                                    ACCEPT + " {\"register\":\"findings\"}"), acts(server)),
                                () -> assertTrue(text.contains("What should change?"), text),
                                () -> assertTrue(text.contains("the planning role rewrites F-1"), text),
                                () -> assertTrue(text.contains("  - " + rule), text),
                                () -> assertTrue(text.contains("  + " + ruleAfter), text));
        }

        @Test
        @DisplayName("x leaves the item unchanged")
        void editDiscarded() throws Exception {
            var server = serve();
            var words = words();

            assertEquals(0, run("en_US.UTF-8", "e\n" + words + "\nx\nq\n"));

            assertEquals(List.of(EDIT + " {\"register\":\"findings\",\"instruction\":\"" + words + "\"}",
                                DISCARD + " {\"register\":\"findings\"}"), acts(server));
        }

        @Test
        @DisplayName("an act the runtime refuses is named and the item asked again")
        void refusedActIsNamed() throws Exception {
            fixture.start((request, response) -> {
                if (request.target().endsWith(EDIT)) {
                    response.json(409, "{\"error\":\"act_not_available\",\"message\":\"the review is closed\"}");
                } else {
                    response.json(200, review("open", ""));
                }
            });

            assertEquals(0, run("en_US.UTF-8", "e\n" + words() + "\nq\n"));

            assertTrue(out.toString().contains("The review act did not go through: "), out.toString());
        }
    }
}
