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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.chat.ChatResource;
import de.planmarshall.api.chat.ChatStatus;
import de.planmarshall.api.chat.TurnStatus;
import de.planmarshall.api.decision.AnswerType;
import de.planmarshall.api.decision.DecisionEnvelope;
import de.planmarshall.api.decision.DecisionInterpretation;
import de.planmarshall.api.decision.DecisionOption;
import de.planmarshall.api.decision.DecisionPart;
import de.planmarshall.api.decision.DecisionScope;
import de.planmarshall.api.decision.InterpretationType;
import de.planmarshall.api.decision.QuorumBand;
import de.planmarshall.api.decision.QuorumSupport;
import de.planmarshall.api.decision.QuorumVote;
import de.planmarshall.api.decision.Reversibility;
import de.planmarshall.api.display.Display;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.runtime.InsecureRuntimeFileException;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.api.runtime.RuntimeUnavailableException;
import de.planmarshall.api.runtime.UnauthorizedException;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.dialogue.LineReaders;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.dialogue.PromptWrap;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator answer <id> [<option>]}: answers an open question, decision, or waiver request (UC-PLN-2).
 */
@Command(name = "answer", description = "Answers an open question or decision.")
@OperatorVerb
public final class AnswerCommand implements Callable<Integer>, ChecksItsLine {

    private static final String ACTION_KEY = "action";
    private static final String REASON_KEY = "reason";
    private static final String CHANNEL_KEY = "channel";
    private static final String CHANNEL_CLI = "cli";
    private static final String LOCALE_DE = "de";
    private static final String GATE_KEY = "gate";
    private static final String PLAN_KEY = "plan";
    private static final String OPTION_KEY = "option";
    private static final String ROLE_KEY = "role";
    private static final String SCOPE_KEY = "scope";
    private static final String ID_KEY = "id";
    private static final String ADDRESS_KEY = "address";
    private static final String HINT_KEY = "hint";
    private static final String EVIDENCE_KEY = "evidence";
    private static final String RANGE_KEY = "range";
    private static final String PROJECT_KEY = "project";
    private static final String WORDS_KEY = "words";
    private static final String PART_ANSWERS_KEY = "part_answers";
    private static final String KEY_CHAT_WAIT = "operator.decision.chat_wait";
    private static final String CHAT_OPTION_KEY = "operator.decision.prompt.chat";
    private static final String CHAT_KEY_KEY = "operator.actions.key.chat";
    private static final String REASON_REPLY = "reply";
    private static final String REASON_PROPOSAL = "proposal";
    private static final int SERVER_ERROR = 500;
    private static final int NOT_FOUND = 404;
    private static final String CLOSED_MEANWHILE_KEY = "operator.decision.closed_meanwhile";
    private static final String CHAT_CLOSED_KEY = "operator.decision.chat_closed";
    private static final String BLOCKS_KEY = "blocks";
    private static final String REVERSIBILITY_KEY = "reversibility";
    private static final String ACTION_WAIVE = "waive";
    private static final String ACTION_DECLINE = "decline";
    private static final String ACTION_LATER = "later";
    private static final String ACTION_WITHDRAW = "withdraw";
    private static final String ACTION_ANSWER = "answer";
    /** The catalogue parameter that carries the label of a part's answer. */
    private static final String ANSWER_PARAM = ACTION_ANSWER;
    private static final String KEY_OWN_WORDS = "w";
    private static final String KEY_NONE_FITS = "x";
    private static final String KEY_CHOOSE_OPTION = "o";
    private static final String KEY_HELP = "?";
    private static final String PROMPT_BACK = "operator.decision.prompt.back";
    private static final String KEY_RECOMMENDATION = "?r";
    private static final String KEY_ENTER = "Enter";
    /** What separates a part's question from what it depends on. */
    private static final String PART_GAP = "          ";
    /** How a prompt names what {@code Enter} takes. */
    private static final String ENTER_MARK = "[Enter]";
    private static final String EVIDENCE_FILE = "file";
    private static final String EVIDENCE_LINES = "lines";
    private static final String EVIDENCE_SUMMARY = "summary";
    private static final String EVIDENCE_RUN = "run";
    private static final String EVIDENCE_TEST = "test";
    private static final String NO_DEFAULT_KEY = "operator.dialogue.enter_no_default";
    private static final String FOLLOWS_KEY = "operator.decision.follows";
    private static final String CONFIRM_PROMPT_KEY = "operator.decision.confirm_prompt";
    private static final String CONSEQUENCE_PARAM = "consequence";
    private static final String NEEDS_REASON_KEY = "operator.decision.needs_reason";
    /** The mark of an answer or a note the operator can still change. */
    private static final String EDIT_MARK = Glyphs.EDITABLE;
    /** The acts a waiver request offers ({@code doc/design/shared/decisions.adoc#waiver}). */
    private static final List<String> WAIVER_ACTIONS = List.of(ACTION_WAIVE, ACTION_DECLINE, ACTION_LATER);
    /** The acts a decision offers besides its options: later and none fits. */
    private static final List<String> DECISION_ACTIONS = List.of(ACTION_ANSWER, ACTION_LATER, ACTION_WITHDRAW);
    /** Every act {@code --action} takes: what a decision and a waiver request offer between them. */
    static final List<String> ACTIONS = Stream.concat(DECISION_ACTIONS.stream(), WAIVER_ACTIONS.stream())
                        .distinct().toList();

    private static final String API_V1_PLANS = "/api/v1/plans/";
    private static final String PATH_ANSWER = "/answer";
    private static final String PATH_WITHDRAW = "/withdraw";
    private static final String PATH_INTERPRET = "/interpret";
    private static final String LABEL_KEY = "label";
    private static final String NOTE_KEY = "note";
    private static final String REVISION_KEY = "revision";

    /**
     * How often the interpreting role may ask back about own words: the shipped value of the unit's
     * {@code clarify_max}, which the contract does not carry
     * ({@code pm-mcp-core/doc/specification/model-work/06-envelopes-questions-deadlines.adoc#own-words}).
     */
    private static final int CLARIFY_MAX = 2;
    /** The role that reads own words, as the design names it. */
    private static final String ROLE_INTERPRET = "interpret";

    private final OperatorContext context;

    /** The path of the decision below the scope that asked it, set before anything about it is sent. */
    private String decisionPath = "";

    /** Whether the operator named the scope too: what is printed to type again then names it as well. */
    private boolean scopeNamed;

    /** The id of the scope that asked, as the decision's address names it. */
    private String scopeId = "";

    /** The terminal of the dialogue once one opened: every block is laid out for its width at that time. */
    private @Nullable Terminal terminal;

    /** The decision a dialogue asks, whose end elsewhere ends the prompt that is open, or {@code null}. */
    private @Nullable DecisionEnvelope openDecision;

    /** What the command line answers already, until the dialogue took it. */
    private @Nullable Given given;

    /**
     * Why the decision's answers are held since the operator left the chat while it still wrote or held a
     * proposal, or {@code null}: they wait until the reply finished or the proposal was decided
     * ({@code 14-transcripts-decisions.adoc#t-decision-chat}).
     */
    private @Nullable String chatHold;
    /** Whether a message was sent in the decision's chat in this run: leaving then does not say that nothing was. */
    private boolean chatSent;

    /** What stood at the held prompt when it ended without a key: it stands at the next prompt. */
    private String halfTyped = "";

    /** The words that were typed and led to no answer, per part: they are offered again. */
    private final Map<String, String> unsentWords = new HashMap<>();

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Parameters(index = "0", description = "Question ID (e.g. Q-007 or WR-2)")
    String questionId = "";

    @Parameters(index = "1", arity = "0..1", description = "The option to choose, by its letter or number in the question")
    @Nullable
    String option;

    @Option(names = "--words", description = "Answer in operator's own words")
    @Nullable
    String words;

    @Option(names = "--note", description = "Note to accompany the answer")
    @Nullable
    String note;

    @Option(names = "--reason", description = "Reason for waiver or decline")
    @Nullable
    String reason;

    @Option(names = "--action", converter = ClosedSet.AnswerActions.class,
                        completionCandidates = ClosedSet.AnswerActions.class,
                        description = "What to do with the question: answer, later or withdraw; for a waiver: waive, decline or later")
    @Nullable
    String action;

    @Option(names = "--plan", description = "Scope plan ID")
    @Nullable
    String plan;

    @Option(names = {"-i", "--interactive"}, description = "Interactive prompt mode")
    boolean interactive;

    @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
    boolean noInput;

    AnswerCommand(OperatorContext context) {
        this.context = context;
    }

    @Override
    public Integer call() throws IOException {
        refuseTheLine();
        context.gate().verify();
        var out = new SanitizingPrintWriter(spec.commandLine().getOut());
        var runtime = context.runtime(true);
        var locale = MessageCatalogue.normalizeLocale(context.clientEnvironment().locale());
        if (!resolveAddress(runtime, locale)) {
            return 1;
        }
        try {
            return isDirectAnswer() ? submitAnswer(runtime, out, locale) : showDecision(runtime, out, locale);
        } catch (ActUnknownException _) {
            out.flush();
            var err = spec.commandLine().getErr();
            err.println(MessageCatalogue.format(locale, "operator.decision.act_unknown",
                                Map.of(ID_KEY, TerminalSanitizer.sanitizeLine(questionId))));
            err.flush();
            return 1;
        }
    }

    /**
     * Refuses a line that answers twice: an option beside own words, or either beside another act. The
     * line itself shows it, so it is a usage error before the operator is checked and anything is read.
     */
    @Override
    public void refuseTheLine() {
        if (option != null && words != null) {
            throw Usage.refuse(spec, context.locale(), "operator.decision.option_or_words", Map.of());
        }
        if ((option != null || words != null) && action != null && !ACTION_ANSWER.equals(action)) {
            throw Usage.refuse(spec, context.locale(), "operator.decision.option_or_action",
                                Map.of(ACTION_KEY, TerminalSanitizer.sanitizeLine(action)));
        }
    }

    /**
     * The answer the command line gave, which the dialogue takes in place of its first prompt.
     *
     * @param option the option's key, or {@code null}
     * @param words  the operator's own words, or {@code null}; neither stands for none fits
     */
    private record Given(@Nullable String option, @Nullable String words) {
    }

    /** The decision was closed while the dialogue asked it; the line says how. */
    private static final class ClosedElsewhereException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        ClosedElsewhereException(String line) {
            super(line, null, false, false);
        }
    }

    /** An act was sent and its answer did not arrive: the runtime may have taken it or not. */
    private static final class ActUnknownException extends IOException {

        private static final long serialVersionUID = 1L;

        ActUnknownException(IOException cause) {
            super(cause);
        }
    }

    /**
     * Sends an act on the decision.
     *
     * @param path what follows the decision's path
     * @param body the body
     * @return the answer of the runtime
     * @throws ActUnknownException where the connection broke after the act was sent
     * @throws IOException         where nothing was sent
     */
    private HttpResponse sendAct(RuntimeClient runtime, String path, String body) throws IOException {
        try {
            return runtime.send(HttpRequest.json("POST", decisionPath + path, body));
        } catch (RuntimeUnavailableException | RuntimeClient.CredentialUnreadableException | UnauthorizedException
                            | InsecureRuntimeFileException notTaken) {
            throw notTaken;
        } catch (IOException broken) {
            throw new ActUnknownException(broken);
        }
    }

    /**
     * Resolves the address of the decision ({@code 04-console.adoc#answering}). Everything about a decision
     * goes below the scope that asked it, and only the open decisions say which one that is: {@code --plan}
     * names it, a full address and a short id are looked up. No scope is guessed: where the open decisions
     * cannot be read, name none or several, or name a scope this version does not know, nothing is sent.
     *
     * @return {@code false} when the address names no single decision; that is said and nothing is sent
     */
    private boolean resolveAddress(RuntimeClient runtime, String locale) {
        if (plan != null) {
            // An address says its scope too, as the number of a row does; only one of that plan is meant then.
            var address = questionId;
            var end = address.lastIndexOf('/');
            if (end > 0 && !plan.equals(address.substring(0, end))) {
                notFound(address);
                return false;
            }
            questionId = end > 0 ? address.substring(end + 1) : address;
            scopeId = plan;
            scopeNamed = true;
            decisionPath = API_V1_PLANS + OperatorUrlUtil.encodePathSegment(plan) + "/decisions/"
                                + OperatorUrlUtil.encodePathSegment(questionId);
            return true;
        }
        var typed = questionId;
        var slash = typed.lastIndexOf('/');
        var scope = slash > 0 ? typed.substring(0, slash) : null;
        scopeNamed = scope != null;
        questionId = slash > 0 ? typed.substring(slash + 1) : typed;
        var listed = DecisionAddress.openDecisions(runtime);
        if (listed == null) {
            notRead(locale);
            return false;
        }
        var named = listed.stream()
                            .filter(open -> open.id().equals(questionId) && (scope == null || open.scopeId().equals(scope)))
                            .distinct().toList();
        if (named.isEmpty()) {
            notFound(typed);
            return false;
        }
        if (named.size() > 1) {
            printAmbiguous(named, scope != null, locale);
            return false;
        }
        return goesTo(named.getFirst(), locale);
    }

    private boolean goesTo(DecisionAddress named, String locale) {
        var path = named.path();
        if (path != null) {
            scopeId = named.scopeId();
            decisionPath = path;
            return true;
        }
        if (named.scope() != null) {
            notRead(locale);
            return false;
        }
        var err = spec.commandLine().getErr();
        err.println(MessageCatalogue.format(locale, "operator.decision.unknown_scope",
                            Map.of(ID_KEY, TerminalSanitizer.sanitizeLine(questionId))));
        err.flush();
        return false;
    }

    private void printAmbiguous(List<DecisionAddress> named, boolean byFullAddress, String locale) {
        var err = spec.commandLine().getErr();
        if (byFullAddress) {
            err.println(MessageCatalogue.format(locale, "operator.decision.ambiguous_scope",
                                Map.of(ADDRESS_KEY, TerminalSanitizer.sanitizeLine(named.getFirst().address()))));
            named.stream().filter(DecisionAddress::ofPlan)
                                .forEach(open -> printCandidate(err, locale, open.id() + " --plan " + open.scopeId()));
        } else {
            err.println(MessageCatalogue.format(locale, "operator.decision.ambiguous", Map.of(ID_KEY, questionId)));
            named.forEach(open -> printCandidate(err, locale, open.address()));
        }
        err.flush();
    }

    /** Says that no open decision has the address, so that nothing was sent. */
    private void notFound(String address) {
        RefusalRenderer.renderParts(spec.commandLine().getErr(), context, "operator.answer.not_found",
                            Map.of(ID_KEY, TerminalSanitizer.sanitizeLine(address)));
    }

    private static void printCandidate(PrintWriter err, String locale, String address) {
        err.println(MessageCatalogue.format(locale, "operator.decision.candidate",
                            Map.of(ADDRESS_KEY, TerminalSanitizer.sanitizeLine(address))));
    }

    /** Says that the decision could not be read, so that nothing was sent. */
    private void notRead(String locale) {
        var err = spec.commandLine().getErr();
        err.println(MessageCatalogue.format(locale, "operator.decision.unreadable",
                            Map.of(ID_KEY, TerminalSanitizer.sanitizeLine(questionId))));
        err.flush();
    }

    private boolean isDirectAnswer() {
        return option != null || (words != null && !words.isBlank()) || (action != null && !action.isBlank());
    }

    private int showDecision(RuntimeClient runtime, PrintWriter out, String locale) throws IOException {
        HttpResponse qResponse;
        try {
            qResponse = runtime.send(HttpRequest.get(decisionPath));
        } catch (IOException _) {
            // a read that never reached an answer is as unreadable as one the runtime refused
            return unreadable(out, locale);
        }
        if (qResponse.status() == 404) {
            return handleNotFound(qResponse, out, locale);
        }
        var envelope = qResponse.status() == 200 ? identified(qResponse) : null;
        if (envelope == null) {
            // Any other first read is a failed read: its body is no decision to show or answer.
            return unreadable(out, locale);
        }
        if (noInput) {
            return printNoInput(out, envelope, locale);
        }
        if (interactive || context.isInteractiveTerminal()) {
            return handleInteractive(runtime, out, envelope, locale);
        }
        printDecisionDetail(out, envelope, locale);
        out.flush();
        return 0;
    }

    private int handleNotFound(HttpResponse qResponse, PrintWriter out, String locale) {
        // A body that names its cause words the refusal, as `plan <id>` does; a bare 404 keeps
        // the decision's own line on stderr.
        out.flush();
        var verb = ACTION_ANSWER + " " + questionId;
        var refusal = new OperatorRefusedException(verb, qResponse);
        if (refusal.code() == ApiErrorCode.SCOPE_NOT_FOUND
                            || "scope_not_found".equals(refusal.rawCode())) {
            notFound(questionId);
            return 1;
        }
        if (refusal.rawCode() != null || refusal.serverMessage() != null) {
            return PlanCommand.refuseRead(spec.commandLine().getErr(), locale, verb, qResponse);
        }
        var err = spec.commandLine().getErr();
        err.println(MessageCatalogue.format(locale, "operator.decision.not_found", Map.of(ID_KEY, questionId)));
        err.flush();
        return 1;
    }

    /**
     * The decision as a command names it: with its scope where the operator named the scope, and with
     * {@code --plan} where the operator gave it, since a plan and an epic can share an id and only the option
     * says which of the two is meant.
     */
    private String address() {
        return plan != null ? named() + " --plan " + TerminalSanitizer.sanitizeLine(plan) : named();
    }

    /** The decision as a sentence names it. */
    private String named() {
        return TerminalSanitizer.sanitizeLine(scopeNamed && !scopeId.isEmpty() ? scopeId + "/" + questionId : questionId);
    }

    /** Prints the decision and the command that answers it; the exit code says that a choice is missing. */
    private int printNoInput(PrintWriter out, DecisionEnvelope envelope, String locale) {
        printDecisionDetail(out, envelope, locale);
        if (anyTakesSeveral(envelope)) {
            return refused(typeUnknown(locale));
        }
        if (envelope.isWaiver()) {
            out.println(MessageCatalogue.format(locale, NEEDS_REASON_KEY, Map.of(ID_KEY, address())));
        } else if (envelope.parts().size() > 1) {
            out.println(MessageCatalogue.format(locale, "operator.decision.needs_dialogue",
                                Map.of(ID_KEY, address(), "name", named(), "count", envelope.parts().size())));
        } else {
            out.println(MessageCatalogue.format(locale, "operator.decision.needs_option",
                                Map.of(ID_KEY, address(), "offered", String.join("|", directValues(envelope)))));
        }
        out.flush();
        return StartPrompt.EXIT_NOT_FINISHED;
    }

    /** What the command line takes in place of the option: the options, then the acts the decision offers. */
    private List<String> directValues(DecisionEnvelope envelope) {
        if (envelope.isWaiver()) {
            return WAIVER_ACTIONS;
        }
        var values = new ArrayList<String>();
        var part = effectiveParts(envelope).getFirst();
        part.options().stream().map(DecisionOption::key).forEach(values::add);
        // Own words are read back before they are recorded, which --no-input cannot do; a value is sent as typed.
        if (takesValue(part) || part.allowOwnWords() && !noInput) {
            values.add("--words <text>");
        }
        values.add(ACTION_LATER);
        if (offersNoneFits(envelope)) {
            values.add(ACTION_WITHDRAW);
        }
        return values;
    }

    private void printDecisionDetail(PrintWriter out, DecisionEnvelope envelope, String locale) {
        if (envelope.isWaiver()) {
            printWaiverDetail(out, envelope, locale);
        } else {
            printQuestionDetail(out, envelope, locale);
            var parts = effectiveParts(envelope);
            for (int i = 0; i < parts.size(); i++) {
                var part = parts.get(i);
                printPartPosition(out, envelope, i, locale);
                renderOptions(out, part, stakeOf(envelope, part), locale, null);
            }
        }
        out.flush();
    }

    /**
     * Prints a line in a role. The dialogue's writer removes every control sequence, so the text is
     * sanitized first and the painted line goes to the writer behind it.
     */
    private void styled(PrintWriter out, Style.Role role, String text) {
        painted(out, OperatorStyle.of(context).paint(role, TerminalSanitizer.sanitizeLine(text)));
    }

    /** Prints a line whose texts are sanitized and whose only sequences are the style's own. */
    private static void painted(PrintWriter out, String line) {
        out.flush();
        var target = out instanceof SanitizingPrintWriter sanitizing ? sanitizing.delegate() : out;
        target.println(line);
        target.flush();
    }

    /**
     * Prints a header in bold; where the decision cannot be undone, the words follow a red glyph and
     * stay plain ({@code 03-dialogues.adoc}, the colour rule).
     */
    private void printHeader(PrintWriter out, DecisionEnvelope envelope, String header, String locale) {
        var style = OperatorStyle.of(context);
        var clean = TerminalSanitizer.sanitizeLine(header);
        var irreversible = getMessage(locale, "decision.reversibility." + Reversibility.IRREVERSIBLE.value());
        if (envelope.reversibility() != Reversibility.IRREVERSIBLE || !clean.endsWith(irreversible)) {
            painted(out, style.paint(Style.Role.PLACE, clean));
            return;
        }
        painted(out, style.paint(Style.Role.PLACE, clean.substring(0, clean.length() - irreversible.length()))
                            + style.paint(Style.Role.DANGER, Glyphs.WARN + " " + irreversible));
    }

    private void printWaiverDetail(PrintWriter out, DecisionEnvelope envelope, String locale) {
        styled(out, Style.Role.PLACE, MessageCatalogue.format(locale, "operator.decision.header.waiver", Map.of(
                            ID_KEY, envelope.id(),
                            SCOPE_KEY, decisionSubject(envelope, locale),
                            GATE_KEY, waiverGate(envelope, locale)
        )));
        if (envelope.waiverReason() != null) {
            out.println("  " + OutputSafety.stripControlSequences(envelope.waiverReason()));
        }
        printEvidenceHintIfPresent(out, envelope.evidence(), locale);
    }

    private void printQuestionDetail(PrintWriter out, DecisionEnvelope envelope, String locale) {
        // blocks and reversibility are never null in an envelope, and every reversibility has its text.
        var blocksMsg = DecisionBlockWords.text(locale, envelope.blocks());
        var revMsg = getMessage(locale, "decision.reversibility." + envelope.reversibility().value());

        var phase = decisionPhase(envelope.askingPhase(), locale);
        var headerKey = phase != null
                            ? "operator.decision.header.question"
                            : "operator.decision.header.question_short";
        var params = new LinkedHashMap<String, Object>();
        params.put(ID_KEY, envelope.id());
        params.put(SCOPE_KEY, decisionSubject(envelope, locale));
        if (phase != null) {
            params.put("phase", phase);
        }
        params.put(BLOCKS_KEY, blocksMsg);
        params.put(REVERSIBILITY_KEY, revMsg);
        printHeader(out, envelope, MessageCatalogue.format(locale, headerKey, params), locale);

        var description = DecisionText.description(envelope);
        if (!description.isBlank()) {
            // A decision of one part that asks what the description says prints it once, as its question.
            var asked = envelope.parts().size() == 1 && sameText(description, envelope.parts().getFirst().question());
            if (asked) {
                styled(out, Style.Role.PLACE, "  " + description);
            } else {
                out.println("  " + OutputSafety.stripControlSequences(description));
            }
        }
        printEvidenceHintIfPresent(out, envelope.evidence(), locale);
    }

    private static boolean sameText(String text, String other) {
        return TerminalSanitizer.sanitizeLine(text).strip().equals(TerminalSanitizer.sanitizeLine(other).strip());
    }

    private static void printEvidenceHintIfPresent(PrintWriter out, @Nullable Map<String, Object> evidence, String locale) {
        if (evidence != null && !evidence.isEmpty()) {
            var hint = formatEvidenceHint(evidence);
            if (!hint.isBlank()) {
                out.println("  " + MessageCatalogue.format(locale, "operator.decision.evidence_hint", Map.of(HINT_KEY, hint)));
            }
        }
    }

    static String formatEvidenceHint(@Nullable Map<String, Object> evidence) {
        if (evidence == null || evidence.isEmpty()) {
            return "";
        }
        var file = getEvidenceString(evidence, EVIDENCE_FILE);
        var lines = getEvidenceString(evidence, EVIDENCE_LINES);
        var summary = getEvidenceString(evidence, EVIDENCE_SUMMARY);
        if (file != null) {
            return formatFileEvidence(file, lines, summary);
        }
        var run = getEvidenceString(evidence, EVIDENCE_RUN);
        var test = getEvidenceString(evidence, EVIDENCE_TEST);
        if (run != null && test != null) {
            return test + " (" + run + ")";
        }
        if (summary != null) {
            return summary;
        }
        return formatFallbackEvidence(evidence);
    }

    /** The fields the one-line hint of an evidence names, so that its details name the others. */
    private static Set<String> hintedFields(Map<String, Object> evidence) {
        if (getEvidenceString(evidence, EVIDENCE_FILE) != null) {
            return Set.of(EVIDENCE_FILE, EVIDENCE_LINES, EVIDENCE_SUMMARY);
        }
        if (getEvidenceString(evidence, EVIDENCE_RUN) != null && getEvidenceString(evidence, EVIDENCE_TEST) != null) {
            return Set.of(EVIDENCE_RUN, EVIDENCE_TEST);
        }
        // Without any of these the hint names every value but not whose it is.
        return getEvidenceString(evidence, EVIDENCE_SUMMARY) != null ? Set.of(EVIDENCE_SUMMARY) : Set.of();
    }

    private static @Nullable String getEvidenceString(Map<String, Object> evidence, String key) {
        var val = evidence.get(key);
        return val != null ? String.valueOf(val) : null;
    }

    private static String formatFileEvidence(String file, @Nullable String lines, @Nullable String summary) {
        if (lines != null && summary != null) {
            return file + ":" + lines + " (" + summary + ")";
        }
        if (lines != null) {
            return file + ":" + lines;
        }
        if (summary != null) {
            return file + " (" + summary + ")";
        }
        return file;
    }

    private static String formatFallbackEvidence(Map<String, Object> evidence) {
        return evidence.values().stream()
                            .filter(Objects::nonNull)
                            .map(Object::toString)
                            .filter(s -> !s.isBlank())
                            .collect(Collectors.joining(", "));
    }

    private static String formatRationale(@Nullable DecisionOption recommendedOpt, String rationale) {
        if (recommendedOpt != null && !rationale.startsWith(recommendedOpt.label())) {
            return recommendedOpt.label() + ". " + rationale;
        }
        return rationale;
    }

    private int submitAnswer(RuntimeClient runtime, PrintWriter out, String locale) throws IOException {
        var envelope = readEnvelope(runtime);
        if (envelope == null) {
            return unreadable(out, locale);
        }
        var effectiveAction = namedAction(envelope);
        if (!isOffered(envelope, effectiveAction)) {
            return notOffered(envelope, effectiveAction, locale);
        }
        if (isWaiveOrDecline(effectiveAction)) {
            return submitWaiverAct(runtime, out, envelope, effectiveAction, locale);
        }
        if (ACTION_LATER.equals(effectiveAction)) {
            return submitLater(runtime, out, envelope, locale);
        }
        if (ACTION_WITHDRAW.equals(effectiveAction)) {
            return noInput ? submitWithdraw(runtime, out, envelope, locale)
                                : answerInDialogue(runtime, out, envelope, new Given(null, null), locale);
        }
        return submitDecision(runtime, out, envelope, locale);
    }

    private int submitWaiverAct(RuntimeClient runtime, PrintWriter out, DecisionEnvelope envelope, String act,
                        String locale) throws IOException {
        if (!notBlank(reason)) {
            out.println(getMessage(locale, "operator.decision.reason_required"));
            out.println(MessageCatalogue.format(locale, NEEDS_REASON_KEY, Map.of(ID_KEY, address())));
            out.flush();
            return StartPrompt.EXIT_NOT_FINISHED;
        }
        return submitAnswerPayload(runtime, out, envelope, act, locale);
    }

    /**
     * Answers with the option or the own words of the command line. Only what the dialogue would send
     * without a further question is sent at once: an answer that is costly or cannot be undone asks its
     * confirmation, and own words are read back first ({@code 14-transcripts-decisions.adoc}).
     */
    private int submitDecision(RuntimeClient runtime, PrintWriter out, DecisionEnvelope envelope, String locale)
                        throws IOException {
        if (envelope.parts().size() > 1) {
            out.println(MessageCatalogue.format(locale, "operator.decision.parts_direct_refused", Map.of(
                                ID_KEY, named(),
                                "count", envelope.parts().size())));
            out.flush();
            return StartPrompt.EXIT_NOT_FINISHED;
        }
        if (anyTakesSeveral(envelope)) {
            return refused(typeUnknown(locale));
        }
        var sentAsTyped = option != null || takesValue(effectiveParts(envelope).getFirst());
        if (sentAsTyped && (noInput || envelope.reversibility() == Reversibility.REVERSIBLE)) {
            return submitAnswerPayload(runtime, out, envelope, ACTION_ANSWER, locale);
        }
        if (noInput) {
            out.println(MessageCatalogue.format(locale, "operator.decision.words_need_dialogue",
                                Map.of(ID_KEY, address())));
            out.flush();
            return StartPrompt.EXIT_NOT_FINISHED;
        }
        return answerInDialogue(runtime, out, envelope, new Given(option, words), locale);
    }

    private int answerInDialogue(RuntimeClient runtime, PrintWriter out, DecisionEnvelope envelope, Given answer,
                        String locale) throws IOException {
        given = answer;
        return handleInteractive(runtime, out, envelope, locale);
    }

    /** Says on the error stream why nothing was sent. */
    private int refused(String line) {
        spec.commandLine().getOut().flush();
        var err = spec.commandLine().getErr();
        err.println(line);
        err.flush();
        return 1;
    }

    /** @return whether the decision takes the act the command line names, with what it brings for it */
    private boolean isOffered(DecisionEnvelope envelope, String act) {
        if (envelope.isWaiver()) {
            return WAIVER_ACTIONS.contains(act);
        }
        if (ACTION_WITHDRAW.equals(act)) {
            return offersNoneFits(envelope);
        }
        if (!ACTION_ANSWER.equals(act)) {
            return ACTION_LATER.equals(act);
        }
        if (envelope.parts().size() > 1) {
            // Which part it would answer is not known; that is said, with the way to answer it.
            return true;
        }
        if (option != null) {
            return isOptionKey(envelope, option);
        }
        var part = effectiveParts(envelope).getFirst();
        return notBlank(words) && (takesValue(part) || part.allowOwnWords());
    }

    private int submitLater(RuntimeClient runtime, PrintWriter out, DecisionEnvelope envelope,
                        String locale) throws IOException {
        var laterPayload = payloadFor(envelope);
        laterPayload.put(ACTION_KEY, ACTION_LATER);
        var response = sendAct(runtime, PATH_ANSWER, JsonTree.write(laterPayload));
        if (isAccepted(response.status())) {
            printLaterDone(out, envelope, locale);
            return 0;
        }
        var refusal = new OperatorRefusedException("later " + questionId, response);
        if (isDecisionRefusal(refusal.code())) {
            return handleDecisionRefusal(runtime, out, spec.commandLine().getErr(), envelope, refusal, locale);
        }
        if (refusal.status() == NOT_FOUND) {
            // It was read a moment ago, so it was closed since; it is not one that never was.
            return refused(MessageCatalogue.format(locale, CLOSED_MEANWHILE_KEY, Map.of(ID_KEY, envelope.id())));
        }
        throw refusal;
    }

    private int submitWithdraw(RuntimeClient runtime, PrintWriter out, DecisionEnvelope envelope,
                        String locale) throws IOException {
        var response = sendAct(runtime, PATH_WITHDRAW, withdrawal(envelope, note));
        if (isAccepted(response.status())) {
            answeredHere();
            printNoneFitsDone(out, envelope, locale);
            return 0;
        }
        var refusal = new OperatorRefusedException("withdraw " + questionId, response);
        if (isDecisionRefusal(refusal.code())) {
            return handleDecisionRefusal(runtime, out, spec.commandLine().getErr(), envelope, refusal, locale);
        }
        if (refusal.status() == NOT_FOUND) {
            // It was read a moment ago, so it was closed since; it is not one that never was.
            return refused(MessageCatalogue.format(locale, CLOSED_MEANWHILE_KEY, Map.of(ID_KEY, envelope.id())));
        }
        throw refusal;
    }

    /**
     * What the direct form asks for. {@code --action} names an act; a positional value is the
     * decision's option, and only a value that is no option of it names an act. The values are the
     * same in every language ({@code doc/design/terminal-client/01-commands.adoc#language}): the
     * dialogue's one-letter keys are no values of the command line, so an option keyed {@code l},
     * {@code x}, {@code y} or {@code d} is answered as that option.
     *
     * @return the act, or {@link #ACTION_ANSWER} for an answer with the option or the own words
     */
    private String namedAction(DecisionEnvelope envelope) {
        if (action != null && !action.isBlank()) {
            return action.trim().toLowerCase(Locale.ROOT);
        }
        if (option != null && !isOptionKey(envelope, option)) {
            var acts = envelope.isWaiver() ? WAIVER_ACTIONS : DECISION_ACTIONS;
            for (var act : acts) {
                if (act.equalsIgnoreCase(option)) {
                    return act;
                }
            }
        }
        return ACTION_ANSWER;
    }

    private static boolean isOptionKey(DecisionEnvelope envelope, String value) {
        return envelope.parts().stream().anyMatch(part -> pickOption(part, value) != null);
    }

    /**
     * A direct answer the request does not offer: the line of the dialogue names what was given and what is
     * offered. Nothing is sent.
     */
    private int notOffered(DecisionEnvelope envelope, String act, String locale) {
        var typed = option != null ? option : words;
        return refused(notOfferedLine(locale, typed != null && ACTION_ANSWER.equals(act) ? typed : act,
                            directValues(envelope)));
    }

    private int submitAnswerPayload(RuntimeClient runtime, PrintWriter out, DecisionEnvelope envelope,
                        String effectiveAction, String locale) throws IOException {
        var response = sendAct(runtime, PATH_ANSWER, JsonTree.write(directPayload(envelope, effectiveAction)));
        if (isAccepted(response.status())) {
            answeredHere();
            printAnswerSuccess(out, envelope, effectiveAction, locale);
            return 0;
        }
        var refusal = new OperatorRefusedException("answer " + questionId, response);
        if (isDecisionRefusal(refusal.code())) {
            return handleDecisionRefusal(runtime, out, spec.commandLine().getErr(), envelope, refusal, locale);
        }
        if (refusal.status() == NOT_FOUND) {
            // It was read a moment ago, so it was closed since; it is not one that never was.
            return refused(MessageCatalogue.format(locale, CLOSED_MEANWHILE_KEY, Map.of(ID_KEY, envelope.id())));
        }
        throw refusal;
    }

    /** @return the key of the option the command line names, or the value that was given in place of one */
    private String sentDirectly(DecisionPart part) {
        return option != null ? ownKey(part, option) : Objects.requireNonNull(words).trim();
    }

    /** The option's key as the decision writes it: the case it was typed in is no other option. */
    private static String ownKey(DecisionPart part, String typed) {
        var picked = pickOption(part, typed);
        return picked != null ? picked.key() : typed;
    }

    private LinkedHashMap<String, Object> directPayload(DecisionEnvelope envelope, String effectiveAction) {
        var payload = payloadFor(envelope);
        if (isWaiveOrDecline(effectiveAction)) {
            payload.put(ACTION_KEY, effectiveAction);
            payload.put(REASON_KEY, reason);
        } else {
            var part = effectiveParts(envelope).getFirst();
            if (takesValue(part)) {
                payload.put(PART_ANSWERS_KEY, Map.of(part.partId(), sentDirectly(part)));
            } else {
                payload.put(OPTION_KEY, sentDirectly(part));
            }
        }
        if (note != null) {
            payload.put(NOTE_KEY, note);
        }
        return payload;
    }

    /**
     * The start of every body that answers: the channel, and the revision the answer was made for, by which
     * the runtime refuses an answer to a question that has changed since.
     */
    private static LinkedHashMap<String, Object> payloadFor(DecisionEnvelope envelope) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put(REVISION_KEY, envelope.revision());
        payload.put(CHANNEL_KEY, CHANNEL_CLI);
        return payload;
    }

    private static boolean isWaiveOrDecline(@Nullable String action) {
        return action != null && (ACTION_WAIVE.equalsIgnoreCase(action) || ACTION_DECLINE.equalsIgnoreCase(action));
    }

    /**
     * Tells the console that this verb's own answer was accepted, so that a notice about the same
     * decision that arrived while the dialogue was open is not printed after it. Outside a console
     * dialogue nothing is held and nothing is recorded.
     */
    private void answeredHere() {
        context.noticeHold().answered(decisionPath);
    }

    /**
     * Reads the decision the request names before anything is sent. A decision the runtime does not
     * know is its refusal; any other read that returns no decision of the id asked for fails closed.
     *
     * @return the decision, or {@code null} when the read failed or returned another decision
     */
    private @Nullable DecisionEnvelope readEnvelope(RuntimeClient runtime) throws IOException {
        HttpResponse response;
        try {
            response = runtime.send(HttpRequest.get(decisionPath));
        } catch (IOException _) {
            // the submission is not part of this catch: a failed write is not "nothing was sent"
            return null;
        }
        if (response.status() == 404) {
            throw new OperatorRefusedException("answer " + questionId, response).about("operator.answer.not_found",
                                Map.of(ID_KEY, questionId));
        }
        return response.status() == 200 ? identified(response) : null;
    }

    /**
     * The id of the request is authoritative: a body that is no decision, has no id, or names another
     * decision is never shown or answered as the decision that was asked for.
     *
     * @return the decision, or {@code null} when the body is no decision of the id asked for
     */
    private @Nullable DecisionEnvelope identified(HttpResponse response) {
        try {
            var envelope = DecisionEnvelope.fromJson(response.bodyText());
            return questionId.equals(envelope.id()) ? envelope : null;
        } catch (IOException _) {
            return null;
        }
    }

    /**
     * Says that the decision could not be read, so that it is not known what it holds and nothing was
     * sent. A failed first read is a failure of the one-shot verb, so its line goes to stderr; whatever
     * stdout already holds is flushed first so that the two streams keep their order.
     *
     * @return the exit code of a failed read
     */
    private int unreadable(PrintWriter out, String locale) {
        out.flush();
        var err = spec.commandLine().getErr();
        err.println(MessageCatalogue.format(locale, "operator.decision.parts_unreadable", Map.of(ID_KEY, questionId)));
        err.flush();
        return 1;
    }

    private void printAnswerSuccess(PrintWriter out, DecisionEnvelope envelope, String effectiveAction,
                        String locale) {
        if (ACTION_WAIVE.equals(effectiveAction)) {
            printWaiverDone(out, envelope, ACTION_WAIVE, locale);
        } else if (ACTION_DECLINE.equals(effectiveAction)) {
            printWaiverDone(out, envelope, ACTION_DECLINE, locale);
        } else {
            printDirectAnswerSuccess(out, envelope, locale);
        }
        out.flush();
    }

    private void printDirectAnswerSuccess(PrintWriter out, DecisionEnvelope envelope, String locale) {
        var label = findOptionLabel(envelope, sentDirectly(effectiveParts(envelope).getFirst()));
        styled(out, Style.Role.DONE, MessageCatalogue.format(locale, "operator.decision.answered", Map.of(
                            ID_KEY, questionId,
                            LABEL_KEY, label
        )));
    }

    private void printWaiverDone(PrintWriter out, DecisionEnvelope envelope, String act, String locale) {
        styled(out, Style.Role.DONE, ACTION_DECLINE.equals(act)
                            ? MessageCatalogue.format(locale, "operator.decision.declined", Map.of(ID_KEY, envelope.id()))
                            : MessageCatalogue.format(locale, "operator.decision.waived", Map.of(
                            GATE_KEY, waiverGate(envelope, locale),
                            PLAN_KEY, planNoun(envelope, locale))));
    }

    /**
     * Reads one answer line. The end of the input at any prompt leaves the dialogue as {@code q}
     * does: {@code handleInteractive} prints the {@code Left} line and says that it is not finished.
     */
    private String readLineSafe(LineReader reader, Map<String, String> environment, String prompt) {
        return readLineSafe(reader, environment, prompt, "");
    }

    /**
     * Reads one answer line behind which something stands already.
     *
     * @param prefill what the operator typed before and can edit or enter again, or empty
     */
    private String readLineSafe(LineReader reader, Map<String, String> environment, String prompt, String prefill) {
        var row = promptRow(reader, environment, prompt);
        var open = openDecision;
        var kind = open == null ? null : followedKind(open);
        if (open != null && kind != null && !reader.getTerminal().getType().startsWith(Terminal.TYPE_DUMB)) {
            return readWhileOpen(open, kind, reader, row, prefill);
        }
        try {
            return Objects.requireNonNullElse(prefill.isEmpty()
                                ? reader.readLine(PromptKeys.drawn(row))
                                : reader.readLine(PromptKeys.drawn(row), null, (Character) null, prefill), "");
        } catch (UserInterruptException _) {
            // The interrupt is the exit-code table's 130, never an unanswered question.
            throw new StartPrompt.InterruptException();
        } catch (EndOfFileException _) {
            throw new StartPrompt.StartLeftException();
        }
    }

    /**
     * Reads a line of the operator's own: the prompt names the leave key and {@code ?} beside its label,
     * the leave key ends the dialogue and {@code ?} explains and asks again
     * ({@code 03-dialogues.adoc#keys}).
     *
     * @param label   the key of the prompt's label
     * @param prefill what the operator typed before and can edit or enter again, or empty
     * @return the line, empty where Enter was typed alone
     */
    private String readField(DialogueSession session, String label, String prefill) {
        var locale = session.locale();
        var prompt = String.join(PromptWrap.SEPARATOR, getMessage(locale, label), leaveSegment(locale), KEY_HELP)
                            + StartPrompt.SUFFIX;
        while (true) {
            var line = readLineSafe(session.reader(), session.environment(), prompt, prefill);
            if (isQuitChoice(line.trim(), locale)) {
                throw new StartPrompt.StartLeftException();
            }
            if (!KEY_HELP.equals(line.trim())) {
                return line;
            }
            session.out().println(getMessage(locale, "operator.dialogue.field_explain"));
            session.out().flush();
        }
    }

    /**
     * Reads a line while the decision is open. Once it is answered or withdrawn elsewhere, the prompt ends
     * without a key and what was typed is dropped ({@code shared/decisions.adoc#outcomes}).
     */
    private String readWhileOpen(DecisionEnvelope open, String kind, LineReader reader, String row, String prefill) {
        var closing = new AtomicReference<@Nullable Map<String, Object>>();
        var gone = new AtomicBoolean();
        var outcome = HeldPrompt.askWhileOpen(new WorkActionsClient(context), kind, scopeId + "/" + open.id(),
                            new HeldPrompt.Row(reader, row, prefill), closing, () -> closing.get() != null || isGone(gone));
        var typed = outcome.line();
        if (typed != null) {
            return typed;
        }
        var locale = MessageCatalogue.normalizeLocale(context.clientEnvironment().locale());
        TypedAhead.discard(reader.getTerminal());
        var by = answeredBy(open, closing.get(), locale);
        if (by == null) {
            throw new ClosedElsewhereException(
                                MessageCatalogue.format(locale, CLOSED_MEANWHILE_KEY, Map.of(ID_KEY, open.id())));
        }
        // The line names who answered, so the console's notice of the same answer would only repeat it.
        answeredHere();
        throw new ClosedElsewhereException(by);
    }

    private boolean isGone(AtomicBoolean gone) {
        try {
            gone.set(context.runtime(false).send(HttpRequest.get(decisionPath)).status() == NOT_FOUND);
        } catch (IOException _) {
            // Whether it is still open is not known, so it is asked on; the runtime checks the answer.
        }
        return gone.get();
    }

    /** @return the line that names the channel, or {@code null} where the event names none or this one */
    private static @Nullable String answeredBy(DecisionEnvelope open, @Nullable Map<String, Object> event,
                        String locale) {
        var channel = event == null ? null : JsonTree.string(event, CHANNEL_KEY);
        return notBlank(channel) && !CHANNEL_CLI.equalsIgnoreCase(channel)
                            ? ConsoleNotice.answeredElsewhere(locale, open.id(), channel)
                            : null;
    }

    /** @return the subject whose stream tells the decision's end, or {@code null} for one of the machine */
    private static @Nullable String followedKind(DecisionEnvelope envelope) {
        return switch (envelope.scope()) {
            case PLAN -> "plan-decision";
            case EPIC -> "epic-decision";
            case ENTRY -> "entry-decision";
            case PROJECT_SETUP -> "workspace-decision";
            case MACHINE -> null;
        };
    }

    /** The prompt as it is drawn: wrapped between its keys, its primary act painted. */
    private String promptRow(LineReader reader, Map<String, String> environment, String prompt) {
        var row = AsciiOutput.text(environment, TerminalSanitizer.sanitizeLine(prompt));
        var wrapped = PromptWrap.betweenKeys(row, reader.getTerminal().getColumns());
        // The primary act carries the weight: what Enter takes, up to and with its key.
        var enter = wrapped.indexOf(ENTER_MARK);
        if (enter < 0) {
            return wrapped;
        }
        var end = enter + ENTER_MARK.length();
        return OperatorStyle.of(context, reader.getTerminal())
                            .paint(Style.Role.PLACE, wrapped.substring(0, end)) + wrapped.substring(end);
    }

    private record DialogueSession(RuntimeClient runtime, PrintWriter out, LineReader reader, String locale,
    Map<String, String> environment) {
    }

    private enum DecisionStake {
        /** Reversible, the votes agree or there is no quorum: the recommendation is preselected. */
        CONSENSUS,
        /** Reversible, the votes are split or have no consensus: nothing is preselected. */
        SPLIT,
        /** Costly or irreversible: the recommendation waits behind {@code ?r}. */
        COSTLY
    }

    private enum PartSignal {
        ANSWER,
        NOTE,
        BACK,
        /** The options are printed again and the part is asked anew. */
        REPEAT,
        /** The decision is read again and printed as it stands. */
        REFRESH,
        /** The runtime refused the act because the decision changed: it says so and is read again. */
        REFUSED,
        DONE
    }

    /**
     * The answer of a part.
     *
     * @param value     what is sent: the option's key, or the words as the operator typed them
     * @param ownWords  whether the operator answered in own words
     * @param reading   what the words were read as, shown in place of them, or {@code null}
     * @param ownOption whether the reading is an option of the operator's own
     * @param afterChat whether a chat proposed the words
     */
    private record PartAnswer(String value, boolean ownWords, @Nullable String reading, boolean ownOption,
    boolean afterChat) {

        static PartAnswer option(String key) {
            return new PartAnswer(key, false, null, false, false);
        }

        PartAnswer proposedInChat() {
            return new PartAnswer(value, ownWords, reading, ownOption, true);
        }
    }

    /** Where the operator stands in a decision: the part asked, the note, and the answers so far. */
    private static final class Walk {

        private int index;
        private @Nullable String note;
        private final Map<Integer, PartAnswer> answers = new LinkedHashMap<>();
        /** The answers a change of a part put aside: they return where the part is answered as before. */
        private final Map<Integer, PartAnswer> aside = new TreeMap<>();
        private @Nullable PartAnswer changed;

        /** Opens a part again from the confirmation: it and every later part lose their answers. */
        void reopen(int part) {
            index = part;
            changed = answers.get(part);
            aside.clear();
            answers.forEach((key, value) -> {
                if (key > part) {
                    aside.put(key, value);
                }
            });
            answers.keySet().removeIf(key -> key >= part);
        }

        /**
         * Goes back to the part before. From a part that was opened again, that part is the one opened
         * again now: what it held waits with the later answers.
         */
        void back() {
            if (index == 0) {
                return;
            }
            var opened = changed;
            if (opened != null) {
                aside.put(index, opened);
                changed = answers.get(index - 1);
            }
            index--;
        }

        /** Asks every part again from the first; the note stays. */
        void restart() {
            index = 0;
            answers.clear();
            aside.clear();
            changed = null;
        }
    }

    private record PartOutcome(PartSignal signal, @Nullable PartAnswer answer, @Nullable String note, int exitCode) {
    }

    private record ConfirmOutcome(boolean submit, @Nullable Integer reopenIndex, int exitCode) {
    }

    private record PartContext(DecisionPart part, int index, DecisionStake stake,
    @Nullable DecisionOption recommended, @Nullable PartAnswer previous,
    @Nullable String currentNote, boolean noneFits) {

        /** @return whether the recommendation waits behind {@code ?r}, so the prompt names the key */
        boolean recommendationHidden() {
            return stake == DecisionStake.COSTLY && recommended != null;
        }
    }

    private int handleInteractive(RuntimeClient runtime, PrintWriter out, DecisionEnvelope envelope,
                        String locale) throws IOException {
        try (var lease = context.openTerminal()) {
            var opened = lease.terminal();
            TypedAhead.discard(opened);
            terminal = opened;
            openDecision = envelope;
            chatSent = false;
            var reader = LineReaders.on(opened);
            var session = new DialogueSession(runtime, out, reader, locale, context.environment());
            if (envelope.isWaiver()) {
                return runInteractiveWaiver(session, envelope);
            }
            return runInteractiveDecision(session, envelope);
        } catch (StartPrompt.InterruptException interrupt) {
            // Ctrl+C leaves with the exit-code table's 130, and says that nothing was sent.
            printLeftDialogue(out, envelope.id(), locale, chatSent);
            throw interrupt;
        } catch (StartPrompt.StartLeftException _) {
            // The input ended at a prompt: nothing more was sent, the decision stays open.
            printLeftDialogue(out, envelope.id(), locale, chatSent);
            return StartPrompt.EXIT_NOT_FINISHED;
        } catch (ClosedElsewhereException closed) {
            if (isDirectAnswer()) {
                // The answer the command line gave was not recorded, as where it is refused.
                return refused(closed.getMessage());
            }
            out.println(closed.getMessage());
            out.flush();
            return 0;
        } catch (OperatorRefusedException | ActUnknownException | RuntimeUnavailableException
                            | RuntimeClient.CredentialUnreadableException | UnauthorizedException | InsecureRuntimeFileException noInputError) {
            // An act that was refused, not taken, or whose answer did not arrive is no input error.
            throw noInputError;
        } catch (IOException e) {
            // A one-shot refusal names its cause on stderr, as not_found and parts_unreadable do.
            out.flush();
            var err = spec.commandLine().getErr();
            err.println(MessageCatalogue.format(locale, "operator.decision.input_error",
                                Map.of("message", TerminalSanitizer.sanitizeLine(e.getMessage()))));
            err.flush();
            return 1;
        }
    }

    /** The width of the terminal at the time a block is printed. */
    private int columns() {
        var open = terminal;
        return open != null && open.getColumns() > 0 ? open.getColumns() : PromptWrap.DEFAULT_WIDTH;
    }

    /** A waiver request as it was read last, with the reasons typed for acts that were not taken. */
    private static final class OpenWaiver {

        private DecisionEnvelope envelope;
        /** By act: the reason for a waive is none for a decline. */
        private final Map<String, String> reasons = new HashMap<>();

        OpenWaiver(DecisionEnvelope envelope) {
            this.envelope = envelope;
        }
    }

    private void showWaiver(DialogueSession session, DecisionEnvelope envelope) {
        printWaiverDetail(session.out(), envelope, session.locale());
        session.out().println();
        session.out().flush();
    }

    private int runInteractiveWaiver(DialogueSession session, DecisionEnvelope first) throws IOException {
        var waiver = new OpenWaiver(first);
        showWaiver(session, first);

        var prompt = getMessage(session.locale(), "operator.decision.waiver_prompt_full");
        while (true) {
            var choice = readLineSafe(session.reader(), session.environment(), prompt);
            if (choice.isBlank()) {
                session.out().println(getMessage(session.locale(), NO_DEFAULT_KEY));
                session.out().flush();
                continue;
            }
            choice = choice.trim();

            if (isQuitChoice(choice, session.locale())) {
                throw new StartPrompt.StartLeftException();
            }
            if (isLaterChoice(choice, session.locale())) {
                later(session, waiver.envelope, CLOSED_MEANWHILE_KEY);
                return 0;
            }
            var exit = waiverChoice(session, waiver, choice);
            if (exit.isPresent()) {
                return exit.getAsInt();
            }
        }
    }

    /**
     * Takes one answer to the waiver prompt that neither leaves nor postpones: the evidence, an act,
     * or an input the prompt does not offer.
     *
     * @return the exit code once an act ended the dialogue, or empty while the prompt is asked again
     */
    private OptionalInt waiverChoice(DialogueSession session, OpenWaiver waiver, String choice)
                        throws IOException {
        var keys = Keys.of(session.locale());
        if (KEY_HELP.equals(choice)) {
            printEvidenceDetails(session.out(), waiver.envelope.evidence(), session.locale());
            return OptionalInt.empty();
        }
        if (keys.waive().equalsIgnoreCase(choice)) {
            return executeWaiverAct(session, waiver, ACTION_WAIVE);
        }
        if (keys.decline().equalsIgnoreCase(choice)) {
            return executeWaiverAct(session, waiver, ACTION_DECLINE);
        }
        printNotOffered(session.out(), session.locale(), choice,
                            List.of(keys.waive(), keys.decline(), keys.later(), KEY_HELP, keys.leave()));
        return OptionalInt.empty();
    }

    /**
     * The keys of the decision dialogue in the interface language
     * ({@code doc/design/terminal-client/03-dialogues.adoc#keys}): a key is the mnemonic of its
     * label, so it follows the language, and a key of the other language is not offered. Own words
     * ({@code w}), none fits ({@code x}) and choose an option instead ({@code o}) are the same in
     * both.
     *
     * @param leave   leave the dialogue
     * @param back    back to the previous part, or from a confirmation
     * @param note    add a note
     * @param later   leave the decision open
     * @param waive   waive the gate
     * @param decline decline the waiver request
     * @param edit    edit the own words at the read-back
     */
    private record Keys(String leave, String back, String note, String later, String waive, String decline,
    String edit) {

        private static final Keys ENGLISH = new Keys("q", "b", "m", "l", "y", "d", "e");
        private static final Keys GERMAN = new Keys("v", "z", "n", "s", "w", "a", "b");

        static Keys of(String locale) {
            return LOCALE_DE.equals(locale) ? GERMAN : ENGLISH;
        }
    }

    private static boolean isQuitChoice(String choice, String locale) {
        return Keys.of(locale).leave().equalsIgnoreCase(choice);
    }

    /**
     * @param chatted whether a message went to the role in the decision's chat in this run: the line then
     *                says only that the decision was left
     */
    private static void printLeftDialogue(PrintWriter out, String id, String locale, boolean chatted) {
        out.println(MessageCatalogue.format(locale, chatted ? "operator.dialogue.left_done" : "operator.dialogue.left",
                            Map.of("state", id)));
        out.flush();
    }

    private static void printLaterDone(PrintWriter out, DecisionEnvelope envelope, String locale) {
        out.println(MessageCatalogue.format(locale, "operator.decision.later_done", Map.of(
                            ID_KEY, envelope.id(),
                            SCOPE_KEY, scopeSelector(envelope),
                            PROJECT_KEY, projectNoun(envelope, locale)
        )));
        out.flush();
    }

    /**
     * Leaves the decision open, unless it was closed meanwhile or cannot be read, which is told in place
     * of it.
     *
     * @param closedKey the text for a closed decision
     */
    private void later(DialogueSession session, DecisionEnvelope envelope, String closedKey) {
        try {
            if (readAgain(session.runtime(), envelope) == null) {
                printClosed(session, envelope, closedKey);
                return;
            }
        } catch (IOException _) {
            // Whether it is still open is not known, so neither is said.
            session.out().flush();
            notRead(session.locale());
            return;
        }
        printLaterDone(session.out(), envelope, session.locale());
    }

    private static void printClosed(DialogueSession session, DecisionEnvelope envelope, String key) {
        session.out().println(MessageCatalogue.format(session.locale(), key, Map.of(ID_KEY, envelope.id())));
        session.out().flush();
    }

    private static boolean isLaterChoice(String choice, String locale) {
        return Keys.of(locale).later().equalsIgnoreCase(choice);
    }

    /**
     * Asks the reason of a waive or a decline and sends the act with it. The reason of an act that was
     * refused is offered when the act is chosen again.
     *
     * @return the exit code, or empty when the waiver's prompt is asked again
     */
    private OptionalInt executeWaiverAct(DialogueSession session, OpenWaiver waiver, String act)
                        throws IOException {
        var reqReason = promptWaiverReason(session, waiver, act);
        if (reqReason.back()) {
            return OptionalInt.empty();
        }
        var typed = Objects.requireNonNull(reqReason.reason());
        try {
            return OptionalInt.of(sendWaiverAnswer(session.runtime(), session.out(), waiver.envelope, act, typed,
                                session.locale()));
        } catch (OperatorRefusedException refused) {
            waiver.reasons.put(act, typed);
            // Only an answer that came too late ends the request; any other refusal asks again.
            if (printedRefusal(session, refused)) {
                return OptionalInt.of(1);
            }
            if (refused.code() == ApiErrorCode.CONFLICT || refused.status() == NOT_FOUND) {
                return showAsItStands(session, waiver);
            }
            // The refused answer is not sent again by what was typed before the refusal stood there.
            discardTyped(session);
            return OptionalInt.empty();
        }
    }

    /** Shows what was printed and drops what was typed before it stood there. */
    private static void discardTyped(DialogueSession session) {
        session.out().flush();
        TypedAhead.discard(session.reader().getTerminal());
    }

    /**
     * Reads a waiver request that changed again and prints it, so that the next act is made on what is shown.
     *
     * @return empty when it is asked again, or the exit code when it is closed or cannot be read
     */
    private OptionalInt showAsItStands(DialogueSession session, OpenWaiver waiver) {
        try {
            var current = readAgain(session.runtime(), waiver.envelope);
            if (current == null) {
                return OptionalInt.of(closedMeanwhile(session, waiver.envelope, true));
            }
            waiver.envelope = current;
            showWaiver(session, current);
            // What was typed for the request as it was is no act on the one that is shown now.
            discardTyped(session);
            return OptionalInt.empty();
        } catch (IOException _) {
            // The runtime said that the request shown is outdated: it is not asked again.
            session.out().flush();
            notRead(session.locale());
            return OptionalInt.of(1);
        }
    }

    /**
     * Prints a refusal of an act inside the dialogue. A failure of the runtime is no refusal of the
     * act and leaves the dialogue as the refusal of the verb.
     *
     * @return whether the decision was answered meanwhile, so that there is nothing left to ask
     * @throws OperatorRefusedException where the runtime failed
     */
    private boolean printedRefusal(DialogueSession session, OperatorRefusedException refused)
                        throws OperatorRefusedException {
        var locale = session.locale();
        if (refused.status() == NOT_FOUND) {
            // The decision was closed meanwhile, whatever the body says: reading it again says so.
            return false;
        }
        if (refused.code() == null || refused.code().status() >= 500) {
            throw refused;
        }
        var text = isDecisionRefusal(refused.code())
                            ? refusalText(refused, null, null, locale)
                            : OutputSafety.stripControlSequences(refused.message(locale));
        session.out().println(text);
        session.out().flush();
        return refused.code() == ApiErrorCode.ALREADY_ANSWERED;
    }

    /**
     * What the reason prompt of a waiver returned.
     *
     * @param reason the reason typed, or {@code null} when the operator went back
     * @param back   whether the operator went back to the waiver's prompt
     */
    private record WaiverReason(@Nullable String reason, boolean back) {
    }

    /**
     * Reads the reason a waive or a decline is recorded with. The dialogue's own keys stay its keys
     * here: back returns to the waiver's prompt, leave leaves the dialogue, {@code ?} explains, a blank
     * line is asked again, and none of them is ever sent as the reason.
     */
    private WaiverReason promptWaiverReason(DialogueSession session, OpenWaiver waiver, String act) {
        var locale = session.locale();
        var prompt = getMessage(locale, "operator.decision.reason_prompt") + PromptWrap.SEPARATOR
                            + getMessage(locale, PROMPT_BACK) + PromptWrap.SEPARATOR
                            + leaveSegment(locale) + PromptWrap.SEPARATOR + KEY_HELP + StartPrompt.SUFFIX;
        while (true) {
            var line = readLineSafe(session.reader(), session.environment(), prompt,
                                waiver.reasons.getOrDefault(act, "")).trim();
            if (isBackChoice(line, locale)) {
                return new WaiverReason(null, true);
            }
            if (isQuitChoice(line, locale)) {
                throw new StartPrompt.StartLeftException();
            }
            var help = KEY_HELP.equals(line);
            if (!line.isEmpty() && !help) {
                return new WaiverReason(line, false);
            }
            session.out().println(getMessage(locale, help ? "operator.decision.reason_explain"
                                : "operator.decision.reason_required"));
            session.out().flush();
        }
    }

    private int sendWaiverAnswer(RuntimeClient runtime, PrintWriter out, DecisionEnvelope envelope,
                        String act, String reqReason, String locale) throws IOException {
        var payload = payloadFor(envelope);
        payload.put(ACTION_KEY, act);
        payload.put(REASON_KEY, reqReason);

        var ansRes = sendAct(runtime, PATH_ANSWER, JsonTree.write(payload));
        if (isAccepted(ansRes.status())) {
            answeredHere();
            printWaiverDone(out, envelope, act, locale);
            return 0;
        }
        throw new OperatorRefusedException("answer " + envelope.id(), ansRes);
    }

    /**
     * Shows the evidence one step further than the head's line: every field on lines of its own, and for a
     * file the command that opens it, since the decision carries its place and not its text.
     */
    private static void printEvidenceDetails(PrintWriter out, @Nullable Map<String, Object> evidence, String locale) {
        var ev = formatEvidenceHint(evidence);
        if (evidence == null || ev.isBlank()) {
            out.println(getMessage(locale, "operator.decision.evidence_none"));
            out.flush();
            return;
        }
        out.println(MessageCatalogue.format(locale, "operator.decision.evidence_details", Map.of(EVIDENCE_KEY, ev)));
        var hinted = hintedFields(evidence);
        evidence.forEach((name, value) -> {
            if (value != null && !hinted.contains(name)) {
                String.valueOf(value).lines().forEach(line -> out.println("  " + name + "   " + line));
            }
        });
        var file = getEvidenceString(evidence, EVIDENCE_FILE);
        if (file != null) {
            var lines = getEvidenceString(evidence, EVIDENCE_LINES);
            var first = lines == null ? "" : lines.replaceFirst("(?s)\\D.*", "");
            out.println("  " + MessageCatalogue.format(locale, "operator.decision.evidence_open",
                                Map.of("command", "less " + (first.isEmpty() ? "" : "+" + first + " ") + OutputSafety.shellArgument(file))));
        }
        out.flush();
    }

    /**
     * What one showing of the decision ended with.
     *
     * @param exitCode the exit code, or empty when the decision is read again
     * @param refused  whether an answer was refused as made against an older revision
     */
    private record Showing(OptionalInt exitCode, boolean refused) {

        static Showing left(int exitCode) {
            return new Showing(OptionalInt.of(exitCode), false);
        }
    }

    private int runInteractiveDecision(DialogueSession session, DecisionEnvelope first) throws IOException {
        var envelope = first;
        var walk = new Walk();
        walk.note = notBlank(note) ? note : null;
        var shownBefore = false;
        while (true) {
            printQuestionDetail(session.out(), envelope, session.locale());
            session.out().println();
            if (shownBefore) {
                // What was typed while the decision was read again answered nothing that is shown.
                discardTyped(session);
            }
            shownBefore = true;
            var showing = askAndConfirm(session, envelope, walk);
            if (showing.exitCode().isPresent()) {
                return showing.exitCode().getAsInt();
            }
            try {
                var current = readAgain(session.runtime(), envelope);
                if (current == null) {
                    return closedMeanwhile(session, envelope, showing.refused());
                }
                keepWhatStillApplies(envelope, current);
                if (sayWhatChanged(session, envelope, current, showing.refused())) {
                    walk.restart();
                }
                envelope = current;
            } catch (IOException _) {
                if (showing.refused()) {
                    // The runtime said that the decision shown is outdated: it is not asked again.
                    session.out().flush();
                    notRead(session.locale());
                    return 1;
                }
                // After a chat the decision is asked as it was shown; the runtime checks the answer.
            }
        }
    }

    private static int closedMeanwhile(DialogueSession session, DecisionEnvelope envelope, boolean refused) {
        printClosed(session, envelope, refused ? CLOSED_MEANWHILE_KEY : CHAT_CLOSED_KEY);
        return refused ? 1 : 0;
    }

    private static boolean hasChanged(DecisionEnvelope shown, DecisionEnvelope current) {
        return current.revision() != shown.revision() || !current.parts().equals(shown.parts());
    }

    /**
     * Drops what was typed for the decision as it was, where it changed: only the words of a part that stands
     * unchanged stay.
     */
    private void keepWhatStillApplies(DecisionEnvelope shown, DecisionEnvelope current) {
        if (!hasChanged(shown, current)) {
            return;
        }
        halfTyped = "";
        var unchanged = effectiveParts(current).stream().filter(effectiveParts(shown)::contains)
                            .map(DecisionPart::partId).toList();
        unsentWords.keySet().retainAll(unchanged);
    }

    /** @return whether the decision is asked from its start: it changed, or the answer to it was refused */
    private static boolean sayWhatChanged(DialogueSession session, DecisionEnvelope shown, DecisionEnvelope current,
                        boolean refused) {
        if (hasChanged(shown, current)) {
            session.out().println(MessageCatalogue.format(session.locale(), "decision.outcome.revised",
                                Map.of("change", DecisionText.changes(session.locale(), shown, current))));
            return true;
        }
        if (refused) {
            session.out().println(getMessage(session.locale(), "decision.refused.conflict"));
        }
        return refused;
    }

    /**
     * Reads the decision again after a chat, or after a refusal that says it changed.
     *
     * @return the decision as it stands, or {@code null} when the runtime does not know it any more:
     *         it is closed
     * @throws IOException when the read fails or returns no decision of that id
     */
    private @Nullable DecisionEnvelope readAgain(RuntimeClient runtime, DecisionEnvelope shown) throws IOException {
        var response = runtime.send(HttpRequest.get(decisionPath));
        if (response.status() == 404) {
            return null;
        }
        var current = response.status() == 200 ? identified(response) : null;
        if (current == null) {
            throw new OperatorRefusedException(MessageCatalogue.format(context.clientEnvironment().locale(),
                                "operator.decision.unreadable", Map.of(ID_KEY, shown.id())));
        }
        return current;
    }

    private Showing askAndConfirm(DialogueSession session, DecisionEnvelope envelope, Walk walk) throws IOException {
        while (true) {
            var asked = askRemaining(session, envelope, walk);
            if (asked != null) {
                return asked;
            }
            try {
                var exit = processConfirmation(session, envelope, walk);
                if (exit.isPresent()) {
                    return Showing.left(exit.getAsInt());
                }
            } catch (OperatorRefusedException refused) {
                offerAgain(effectiveParts(envelope), walk.answers);
                var refusal = handleInteractiveRefusal(session, envelope, walk.answers, refused);
                if (refusal != null) {
                    return refusal;
                }
                // The refusal names no part the client can point at, so every answer is asked again
                // from the first: without this the loop re-sends the same answers and never asks.
                walk.restart();
                // What was typed meanwhile was meant for no part that is asked again.
                discardTyped(session);
            }
        }
    }

    /** Keeps the own words of answers that are asked again, so that they stand at the prompt of their part. */
    private void offerAgain(List<DecisionPart> parts, Map<Integer, PartAnswer> answers) {
        answers.forEach((index, answer) -> {
            if (answer.ownWords()) {
                unsentWords.put(parts.get(index).partId(), answer.value());
            }
        });
    }

    /**
     * Confirms the answers where the decision asks for it and sends them.
     *
     * @return the exit code, or empty when a part was opened again
     */
    private OptionalInt processConfirmation(DialogueSession session, DecisionEnvelope envelope, Walk walk)
                        throws IOException {
        var parts = effectiveParts(envelope);
        if (parts.size() > 1 || envelope.reversibility() != Reversibility.REVERSIBLE) {
            var confirm = confirmAnswers(session, envelope, parts, walk.answers);
            var reopened = confirm.reopenIndex();
            if (reopened != null) {
                offerAgain(parts, walk.answers);
                walk.reopen(reopened);
                return OptionalInt.empty();
            }
            if (!confirm.submit()) {
                return OptionalInt.of(confirm.exitCode());
            }
        }
        return OptionalInt.of(submitAnswers(session, envelope, parts, walk.answers, walk.note));
    }

    /**
     * @return what the refusal ends this showing with, or {@code null} when the parts are asked again
     */
    private @Nullable Showing handleInteractiveRefusal(DialogueSession session, DecisionEnvelope envelope,
                        Map<Integer, PartAnswer> answers, OperatorRefusedException refused)
                        throws OperatorRefusedException {
        if (refused.code() == ApiErrorCode.CONFLICT || refused.status() == NOT_FOUND) {
            return new Showing(OptionalInt.empty(), true);
        }
        if (refused.code() == ApiErrorCode.INVALID_ANSWER || refused.code() == ApiErrorCode.DEPENDENCY_UNANSWERED) {
            session.out().println(refusalText(refused, effectiveParts(envelope), answers, session.locale()));
            session.out().flush();
            return null;
        }
        if (refused.code() == ApiErrorCode.ALREADY_ANSWERED) {
            return Showing.left(handleDecisionRefusal(session.runtime(), session.out(), session.out(), envelope,
                                refused, session.locale()));
        }
        throw refused;
    }

    /**
     * The text of a refused answer. An answer the other client gave first is named with its channel,
     * its device and the answer where the refusal carries them ({@code 04-console.adoc#answered-elsewhere}).
     */
    private String refusalText(OperatorRefusedException refusal, @Nullable List<DecisionPart> parts,
                        @Nullable Map<Integer, PartAnswer> answers, String locale) {
        var channel = refusal.arguments().get(CHANNEL_KEY);
        var answer = refusal.arguments().get(ANSWER_PARAM);
        // An answer over the console's own channel may be one this console sent: no line about it says
        // that nothing was sent from here.
        if (refusal.code() == ApiErrorCode.ALREADY_ANSWERED && notBlank(channel) && notBlank(answer)
                            && !CHANNEL_CLI.equalsIgnoreCase(channel)) {
            return ConsoleNotice.answeredElsewhere(locale, questionId, channel, refusal.arguments().get("device"),
                                answer);
        }
        return MessageCatalogue.format(locale, refusalKey(refusal, parts, answers),
                            refusalTextArguments(refusal, parts, answers));
    }

    /**
     * @param refusal the refusal of an answer
     * @param parts   the parts of the decision, or {@code null} where the run sends one answer at once
     * @param answers the answers given so far, or {@code null}
     * @return the catalogue key that says what happened, with the part the refusal names
     */
    private static String refusalKey(OperatorRefusedException refusal, @Nullable List<DecisionPart> parts,
                        @Nullable Map<Integer, PartAnswer> answers) {
        var code = refusal.code();
        if (code == ApiErrorCode.DEPENDENCY_UNANSWERED) {
            return partOf(refusal, parts, answers) != null
                                ? "decision.refused.dependency_unanswered"
                                : "decision.refused.dependency_unanswered_unnamed";
        }
        if (code == ApiErrorCode.INVALID_ANSWER) {
            return reasonOf(refusal) != null
                                ? "decision.refused.invalid_answer"
                                : "decision.refused.invalid_answer_no_reason";
        }
        if (code == ApiErrorCode.ALREADY_ANSWERED) {
            return "decision.refused.already_answered";
        }
        return "decision.refused.conflict";
    }

    private static Map<String, Object> refusalTextArguments(OperatorRefusedException refusal,
                        @Nullable List<DecisionPart> parts, @Nullable Map<Integer, PartAnswer> answers) {
        var part = partOf(refusal, parts, answers);
        var reason = reasonOf(refusal);
        if (refusal.code() == ApiErrorCode.DEPENDENCY_UNANSWERED) {
            return part != null ? Map.of("n", part) : Map.of();
        }
        if (reason == null) {
            return Map.of();
        }
        return part != null
                            ? Map.of(REASON_KEY, reason, "n", part)
                            : Map.of(REASON_KEY, reason);
    }

    /**
     * @param refusal the refusal
     * @param parts   the parts of the decision, or {@code null}
     * @param answers the answers given so far, or {@code null}
     * @return the part the refusal names or the first part still unanswered, or {@code null} when
     *         neither the body nor the dialogue can name it
     */
    private static @Nullable Integer partOf(OperatorRefusedException refusal, @Nullable List<DecisionPart> parts,
                        @Nullable Map<Integer, PartAnswer> answers) {
        for (var name : List.of("part", "n")) {
            var named = refusal.arguments().get(name);
            if (named == null || !named.matches("\\d+")) {
                continue;
            }
            try {
                return Integer.parseInt(named);
            } catch (NumberFormatException _) {
                // A part this client cannot represent names nothing it can point at.
            }
        }
        if (parts == null || answers == null) {
            return null;
        }
        for (int i = 0; i < parts.size(); i++) {
            if (!answers.containsKey(i)) {
                return i + 1;
            }
        }
        return null;
    }

    private static @Nullable String reasonOf(OperatorRefusedException refusal) {
        var reason = refusal.serverMessage();
        if (reason == null || reason.isBlank() || reason.equals(refusal.rawCode())) {
            return null;
        }
        return reason;
    }

    /**
     * Asks every part that has no answer yet.
     *
     * @return {@code null} once all are answered, or what ended the showing before
     */
    private @Nullable Showing askRemaining(DialogueSession session, DecisionEnvelope envelope, Walk walk)
                        throws IOException {
        var withdraws = given != null && given.option() == null && given.words() == null;
        if (!withdraws && anyTakesSeveral(envelope)) {
            // Before the first question: an answer to another part would be asked for nothing.
            session.out().println(typeUnknown(session.locale()));
            session.out().flush();
            return Showing.left(1);
        }
        var parts = effectiveParts(envelope);
        while (walk.index < parts.size()) {
            var outcome = askOrTake(session, envelope, walk, walk.index);
            switch (outcome.signal()) {
                case DONE -> {
                    return Showing.left(outcome.exitCode());
                }
                case REFRESH -> {
                    return new Showing(OptionalInt.empty(), false);
                }
                case REFUSED -> {
                    return new Showing(OptionalInt.empty(), true);
                }
                case REPEAT -> {
                    // The loop prints the options of the same part again.
                }
                case NOTE -> walk.note = outcome.note();
                case BACK -> walk.back();
                case ANSWER -> take(session, parts, walk, Objects.requireNonNull(outcome.answer()));
            }
        }
        return null;
    }

    /**
     * Whether a part takes several options at once: the contract names it, and no body of it carries more
     * than one.
     */
    private static boolean anyTakesSeveral(DecisionEnvelope envelope) {
        return effectiveParts(envelope).stream().anyMatch(part -> part.answerType() == AnswerType.SEVERAL_OPTIONS);
    }

    private String typeUnknown(String locale) {
        return MessageCatalogue.format(locale, "operator.decision.type_unknown", Map.of(ID_KEY, address()));
    }

    /** A part that asks for a value: it is sent as typed, since no model reads it. */
    private static boolean takesValue(DecisionPart part) {
        return part.answerType() == AnswerType.VALUE;
    }

    /** The answer of the command line in place of the first prompt, else the part with its options and its prompt. */
    private PartOutcome askOrTake(DialogueSession session, DecisionEnvelope envelope, Walk walk, int index)
                        throws IOException {
        var part = effectiveParts(envelope).get(index);
        var direct = given;
        given = null;
        if (direct != null) {
            return takeGiven(session, envelope, part, direct);
        }
        var stake = stakeOf(envelope, part);
        printPartPosition(session.out(), envelope, index, session.locale());
        renderOptions(session.out(), part, stake, session.locale(), walk.answers.get(index));
        return askPart(session, envelope, new PartContext(part, index, stake, recommendedOption(part),
                            walk.answers.get(index), walk.note, offersNoneFits(envelope)));
    }

    private PartOutcome takeGiven(DialogueSession session, DecisionEnvelope envelope, DecisionPart part, Given direct)
                        throws IOException {
        var repeat = new PartOutcome(PartSignal.REPEAT, null, note, 0);
        var chosen = direct.option();
        if (chosen != null) {
            return new PartOutcome(PartSignal.ANSWER, PartAnswer.option(ownKey(part, chosen)), note, 0);
        }
        if (direct.words() == null) {
            var withdrawn = withdraw(session, envelope, note);
            return withdrawn == null ? repeat : withdrawn;
        }
        var answer = takesValue(part) ? PartAnswer.option(direct.words().trim())
                            : readOwnWords(session, envelope, part, direct.words());
        return answer == null ? repeat : new PartOutcome(PartSignal.ANSWER, answer, note, 0);
    }

    /**
     * Takes the answer of the part asked. A part opened again from the confirmation and answered as
     * before gives the later answers back; answered otherwise, it names every later part it opened.
     */
    private static void take(DialogueSession session, List<DecisionPart> parts, Walk walk, PartAnswer answer) {
        var index = walk.index;
        var before = walk.answers.put(index, answer);
        walk.index = index + 1;
        if (walk.changed == null) {
            if (before != null && !before.equals(answer)) {
                // The later answers stand as proposals; one that rests on this part is asked for a reason.
                walk.answers.keySet().stream()
                                    .filter(later -> later > index
                                                        && DecisionText.dependsOn(parts.get(later).dependency(), index + 1))
                                    .sorted().forEach(later -> printReopened(session, later, index));
                session.out().flush();
            }
            return;
        }
        if (answer.equals(walk.changed)) {
            walk.answers.putAll(walk.aside);
            walk.index = index + 1 + walk.aside.size();
        } else {
            walk.aside.keySet().forEach(later -> printReopened(session, later, index));
            session.out().flush();
        }
        walk.changed = null;
        walk.aside.clear();
    }

    private static void printReopened(DialogueSession session, int later, int changed) {
        session.out().println(MessageCatalogue.format(session.locale(), "decision.part.reopened",
                            Map.of("n", later + 1, "m", changed + 1)));
    }

    private PartOutcome askPart(DialogueSession session, DecisionEnvelope envelope, PartContext context) throws IOException {
        var target = chatTarget(envelope);
        while (true) {
            var outcome = askPartOnce(session, envelope, context, target);
            if (outcome != null) {
                return outcome;
            }
        }
    }

    /**
     * One attempt at the part: the held prompt while the chat holds the decision, else the part's own
     * prompt with the chat's key.
     *
     * @return the outcome, or {@code null} to ask again
     */
    private @Nullable PartOutcome askPartOnce(DialogueSession session, DecisionEnvelope envelope,
                        PartContext context, @Nullable DecisionChatTarget target) throws IOException {
        if (chatHold != null) {
            chatHold = target == null ? null : heldChatReason(target, chatHold);
            if (chatHold != null) {
                return askHeld(session, envelope, context, target, chatHold);
            }
            // The hold ended: the decision is read again and printed with every answer, or told as closed.
            return new PartOutcome(PartSignal.REFRESH, null, context.currentNote(), 0);
        }
        var chatOption = MessageCatalogue.format(session.locale(), CHAT_OPTION_KEY, Map.of());
        var prompt = buildPartPrompt(context, session.locale(), chatOption);
        var choice = readLineSafe(session.reader(), session.environment(), prompt, takeHalfTyped()).trim();
        if (pickOption(context.part(), choice) != null) {
            // An option's key comes from the workflow: it wins over a key of the dialogue, as in the direct form.
            return pickOutcome(session, context, new Typed(choice, chatOption));
        }
        if (isChatChoice(choice, session.locale())) {
            return runDecisionChat(session, envelope, target, context);
        }
        if (handleInfo(session, envelope, context, choice)) {
            return null;
        }
        return answerOrLeave(session, envelope, context, new Typed(choice, chatOption));
    }

    /**
     * What the operator typed at a part's prompt.
     *
     * @param choice      the trimmed input
     * @param chatOption the chat as the prompt offered it; the line of an input that is not offered names its
     *                   key among the others
     */
    private record Typed(String choice, String chatOption) {
    }

    /**
     * @return whether the decision offers none fits: only where a role of a plan, an epic or a start that
     *         asked it can ask anew, or
     *         where a quorum is declared that can vote again; a decision a server rule raised, a
     *         quorum escalated or the setup's workflow asked, with no quorum declared, offers none
     *         ({@code doc/design/shared/decisions.adoc})
     */
    private static boolean offersNoneFits(DecisionEnvelope envelope) {
        var asksAnew = envelope.scope() != DecisionScope.PROJECT_SETUP && envelope.scope() != DecisionScope.MACHINE
                            && notBlank(envelope.askingRole());
        return asksAnew || envelope.parts().stream()
                            .flatMap(part -> part.options().stream())
                            .anyMatch(option -> option.quorumSupport() != null);
    }

    /**
     * The prompt while the decision's chat still writes or holds a proposal: the answers are held, so
     * it offers the chat, later and the help alone ({@code 14-transcripts-decisions.adoc#t-decision-chat}).
     * Once the reply finished, the proposal was decided or the decision was closed, it ends without a key.
     *
     * @return the outcome, or {@code null} to ask again (the help was shown, or the input is not offered)
     */
    private @Nullable PartOutcome askHeld(DialogueSession session, DecisionEnvelope envelope, PartContext context,
                        DecisionChatTarget target, String reason) throws IOException {
        var locale = session.locale();
        session.out().println(MessageCatalogue.format(locale, KEY_CHAT_WAIT, Map.of(REASON_KEY, reason)));
        session.out().flush();
        var prompt = MessageCatalogue.format(locale, CHAT_OPTION_KEY, Map.of()) + "   "
                            + getMessage(locale, "operator.decision.prompt.later") + "   "
                            + getMessage(locale, "operator.decision.prompt.help") + "   " + Glyphs.CHEVRON + " ";
        var line = readHeld(session, target, reason, prompt);
        if (line == null) {
            chatHold = heldChatReason(target, reason);
            // What was typed at the held prompt is no answer to the prompt that follows it.
            TypedAhead.discard(session.reader().getTerminal());
            return new PartOutcome(PartSignal.REFRESH, null, context.currentNote(), 0);
        }
        var choice = line.trim();
        if (isChatChoice(choice, locale)) {
            return runDecisionChat(session, envelope, target, context);
        }
        if (isLaterChoice(choice, locale)) {
            later(session, envelope, CHAT_CLOSED_KEY);
            return done(context.currentNote());
        }
        if (isQuitChoice(choice, locale)) {
            throw new StartPrompt.StartLeftException();
        }
        if (KEY_HELP.equals(choice)) {
            printEvidenceDetails(session.out(), envelope.evidence(), locale);
        } else if (choice.isEmpty()) {
            session.out().println(getMessage(locale, NO_DEFAULT_KEY));
            session.out().flush();
        } else {
            var keys = Keys.of(locale);
            printNotOffered(session.out(), locale, choice, List.of(
                                MessageCatalogue.format(locale, CHAT_KEY_KEY, Map.of()), keys.later(), KEY_HELP,
                                keys.leave()));
        }
        return null;
    }

    /**
     * Reads the held prompt. A dumb terminal is read alone: its input is a script, which cannot wait for
     * the end of a reply.
     *
     * @return the line, or {@code null} when the hold ended first
     */
    private @Nullable String readHeld(DialogueSession session, DecisionChatTarget target, String reason,
                        String prompt) {
        var reader = session.reader();
        if (reader.getTerminal().getType().startsWith(Terminal.TYPE_DUMB)) {
            return readLineSafe(reader, session.environment(), prompt);
        }
        var outcome = HeldPrompt.ask(new WorkActionsClient(context), target.kind(), target.subjectId(), reader,
                            promptRow(reader, session.environment(), prompt), takeHalfTyped(),
                            () -> !reason.equals(heldChatReason(target, reason)));
        halfTyped = outcome.halfTyped();
        return outcome.line();
    }

    private String takeHalfTyped() {
        var typed = halfTyped;
        halfTyped = "";
        return typed;
    }

    /**
     * Opens the decision's chat and returns what it left for the answer dialogue: the answer the
     * operator accepted, the end of a decision that was answered or closed meanwhile, or the decision
     * to be printed again.
     *
     * @return the outcome, or {@code null} to ask again where no chat was opened
     */
    private @Nullable PartOutcome runDecisionChat(DialogueSession session, DecisionEnvelope envelope,
                        @Nullable DecisionChatTarget target, PartContext part) throws IOException {
        var locale = session.locale();
        if (target == null) {
            session.out().println(getMessage(locale, envelope.scope() == DecisionScope.MACHINE
                                ? "decision.chat.none_for_machine" : "decision.chat.no_role"));
            session.out().flush();
            return null;
        }
        var prompt = StartPrompt.sharing(context, session.out(), session.reader(), locale);
        try {
            var outcome = WorkChatDialogue.runOutcome(context, prompt, target.kind(), target.subjectId(),
                                target.scopeId(), envelope.id());
            chatSent |= outcome.sent();
            var openTarget = outcome.openTarget();
            if (openTarget != null) {
                ActionSupport.open(context, session.out(), session.reader().getTerminal(), openTarget);
            }
            if (outcome.decisionClosed()) {
                return done(part.currentNote());
            }
            // The reply can go on where the chat just left cannot be read.
            chatHold = heldChatReason(target, chatHold == null ? REASON_REPLY : chatHold);
            var proposed = outcome.proposedAnswer();
            var answer = proposed == null ? null : readOwnWords(session, envelope, part.part(), proposed);
            return answer == null
                                ? new PartOutcome(PartSignal.REFRESH, null, part.currentNote(), 0)
                                : new PartOutcome(PartSignal.ANSWER, answer.proposedInChat(), part.currentNote(), 0);
        } catch (OperatorRefusedException refused) {
            session.out().println(OutputSafety.stripControlSequences(refused.message(locale)));
            session.out().flush();
            return null;
        }
    }

    /**
     * The scope a decision's chat is addressed below, the one that asked it
     * ({@code 01-processes-and-transport.adoc#chat-routes}).
     *
     * @param kind      the chat's subject kind
     * @param subjectId the chat's subject id, {@code <scope id>/<question id>}
     * @param scopeId   the id the chat's head names
     */
    private record DecisionChatTarget(String kind, String subjectId, String scopeId) {
    }

    /**
     * @return where the decision's chat is addressed, or {@code null} for a decision no role can chat about: a
     *         question the setup's workflow raised itself, and one of the machine. The key is offered there
     *         too and refused with its reason ({@code shared/decisions.adoc#chat})
     */
    private @Nullable DecisionChatTarget chatTarget(DecisionEnvelope envelope) {
        var kind = switch (envelope.scope()) {
            case PLAN -> "plan-decision";
            case EPIC -> "epic-decision";
            case ENTRY -> "entry-decision";
            case PROJECT_SETUP -> notBlank(envelope.askingRole()) ? "workspace-decision" : null;
            case MACHINE -> null;
        };
        return kind == null ? null : new DecisionChatTarget(kind, scopeId + "/" + envelope.id(), scopeId);
    }

    private static boolean notBlank(@Nullable String value) {
        return value != null && !value.isBlank();
    }

    private static boolean isChatChoice(String choice, String locale) {
        return MessageCatalogue.format(locale, CHAT_KEY_KEY, Map.of()).equalsIgnoreCase(choice);
    }

    /**
     * @param target where the decision's chat is addressed
     * @param unread what holds the answers where the chat cannot be read
     * @return why the decision's answers are held right now: {@code proposal} while the chat holds an
     *         open proposal, {@code reply} while the role writes, or {@code null} when neither does. A chat
     *         that cannot be read holds what is given: its reply can go on
     */
    private @Nullable String heldChatReason(DecisionChatTarget target, String unread) {
        try {
            ChatResource chat = new WorkActionsClient(context).watchedChat(target.kind(), target.subjectId());
            if (chat.state().isEnded()) {
                // An ended chat holds nothing, whatever it left open.
                return null;
            }
            if (chat.proposal() != null && chat.proposal().isOpen()) {
                return REASON_PROPOSAL;
            }
            if (chat.state() == ChatStatus.REPLY
                                || chat.turns().stream().anyMatch(turn -> turn.status() == TurnStatus.STREAMING)) {
                return REASON_REPLY;
            }
        } catch (OperatorRefusedException refused) {
            // Only a failure of the runtime leaves the chat unknown; a chat that is refused is gone.
            return refused.status() >= SERVER_ERROR ? unread : null;
        } catch (IOException _) {
            return unread;
        }
        return null;
    }

    /**
     * Answering a decision ends its chat ({@code 14-transcripts-decisions.adoc#t-decision-chat}); a
     * chat that is gone, ended or unreadable needs nothing.
     */
    private void endChatIfPresent(DecisionEnvelope envelope) {
        var target = chatTarget(envelope);
        if (target == null) {
            return;
        }
        var client = new WorkActionsClient(context);
        try {
            if (client.chat(target.kind(), target.subjectId()).state().isEnded()) {
                return;
            }
            client.endChat(target.kind(), target.subjectId());
        } catch (IOException _) {
            // No chat to end is the answered decision's normal case on a subject without one.
        }
    }

    private static boolean handleInfo(DialogueSession session, DecisionEnvelope envelope,
                        PartContext context, String choice) {
        var out = session.out();
        var locale = session.locale();
        if (KEY_HELP.equals(choice)) {
            printEvidenceDetails(out, envelope.evidence(), locale);
            return true;
        }
        if (KEY_RECOMMENDATION.equalsIgnoreCase(choice)) {
            printRationaleAndDissent(out, context.part(), context.recommended(), locale);
            return true;
        }
        if (isVoteView(choice, context.part())) {
            printVotes(out, context.part(), choice.substring(1), locale);
            return true;
        }
        return false;
    }

    private @Nullable PartOutcome answerOrLeave(DialogueSession session, DecisionEnvelope envelope,
                        PartContext context, Typed typed) throws IOException {
        var locale = session.locale();
        var choice = typed.choice();
        if (context.index() > 0 && isBackChoice(choice, locale)) {
            return new PartOutcome(PartSignal.BACK, null, context.currentNote(), 0);
        }
        if (Keys.of(locale).note().equalsIgnoreCase(choice) && context.part().allowNote()) {
            return new PartOutcome(PartSignal.NOTE, null,
                                promptNote(session, context.currentNote()), 0);
        }
        if (KEY_OWN_WORDS.equalsIgnoreCase(choice) && takesValue(context.part())) {
            return readValue(session, context);
        }
        if (KEY_OWN_WORDS.equalsIgnoreCase(choice) && context.part().allowOwnWords()) {
            var answer = readOwnWords(session, envelope, context.part(), null);
            return new PartOutcome(answer == null ? PartSignal.REPEAT : PartSignal.ANSWER, answer,
                                context.currentNote(), 0);
        }
        if (KEY_NONE_FITS.equalsIgnoreCase(choice) && context.noneFits()) {
            return withdraw(session, envelope, context.currentNote());
        }
        var leave = leaveOutcome(session, envelope, choice, context.currentNote());
        return leave != null ? leave : pickOutcome(session, context, typed);
    }

    /** Reads the value a part asks for; it is sent as typed, since no model reads it. */
    private PartOutcome readValue(DialogueSession session, PartContext context) {
        var typed = readField(session, "operator.decision.value_prompt", "").trim();
        return typed.isEmpty() ? new PartOutcome(PartSignal.REPEAT, null, context.currentNote(), 0)
                            : new PartOutcome(PartSignal.ANSWER, PartAnswer.option(typed), context.currentNote(), 0);
    }

    private @Nullable PartOutcome leaveOutcome(DialogueSession session, DecisionEnvelope envelope,
                        String choice, @Nullable String note) {
        var locale = session.locale();
        if (isQuitChoice(choice, locale)) {
            throw new StartPrompt.StartLeftException();
        }
        if (isLaterChoice(choice, locale)) {
            later(session, envelope, CLOSED_MEANWHILE_KEY);
            return done(note);
        }
        return null;
    }

    private @Nullable PartOutcome pickOutcome(DialogueSession session, PartContext context, Typed typed) {
        var choice = typed.choice();
        if (choice.isEmpty()) {
            return emptyChoice(session, context);
        }
        var picked = pickOption(context.part(), choice);
        if (picked != null) {
            return new PartOutcome(PartSignal.ANSWER, PartAnswer.option(picked.key()), context.currentNote(), 0);
        }
        printNotOffered(session.out(), session.locale(), choice,
                            partKeys(context, session.locale(), typed.chatOption()));
        return null;
    }

    /**
     * Answers an input the prompt does not offer with the input and the keys that are offered
     * ({@code doc/design/terminal-client/03-dialogues.adoc#keys}); nothing is sent.
     */
    private static void printNotOffered(PrintWriter out, String locale, String input, List<String> offered) {
        out.println(notOfferedLine(locale, input, offered));
        out.flush();
    }

    private static String notOfferedLine(String locale, String input, List<String> offered) {
        return MessageCatalogue.format(locale, "operator.dialogue.not_offered", Map.of(
                            "input", TerminalSanitizer.sanitizeLine(input),
                            "offered", String.join(", ", offered)));
    }

    /**
     * @return the keys a part's prompt offers, in the order the prompt names them, the leave key last;
     *         they are read from what the prompt is built from, so the two cannot differ
     */
    private static List<String> partKeys(PartContext context, String locale, String chatOption) {
        var offered = new ArrayList<String>();
        for (var offer : partOffers(context, locale, chatOption)) {
            if (offer.key() != null) {
                offered.add(offer.key());
            }
        }
        offered.add(Keys.of(locale).leave());
        return offered;
    }

    private static @Nullable PartOutcome emptyChoice(DialogueSession session, PartContext context) {
        if (context.previous() != null) {
            return new PartOutcome(PartSignal.ANSWER, context.previous(), context.currentNote(), 0);
        }
        if (context.stake() == DecisionStake.CONSENSUS && context.recommended() != null) {
            return new PartOutcome(PartSignal.ANSWER,
                                PartAnswer.option(context.recommended().key()), context.currentNote(), 0);
        }
        session.out().println(getMessage(session.locale(), NO_DEFAULT_KEY));
        session.out().flush();
        return null;
    }

    private static PartOutcome done(@Nullable String note) {
        return new PartOutcome(PartSignal.DONE, null, note, 0);
    }

    private void printPartPosition(PrintWriter out, DecisionEnvelope envelope, int index, String locale) {
        var parts = effectiveParts(envelope);
        var part = parts.get(index);
        var question = TerminalSanitizer.sanitizeLine(part.question());
        if (parts.size() > 1) {
            var head = "[" + MessageCatalogue.format(locale, "decision.part.position",
                                Map.of("n", index + 1, "total", parts.size())) + "] " + question;
            var wire = part.dependency();
            var dependency = wire == null || wire.isBlank() ? "" : DecisionText.dependency(locale, wire);
            var style = OperatorStyle.of(context);
            if (dependency.isEmpty()) {
                painted(out, style.paint(Style.Role.PLACE, head));
            } else if (TuiLayout.displayWidth(head + PART_GAP + dependency) <= columns()) {
                painted(out, style.paint(Style.Role.PLACE, head) + PART_GAP + dependency);
            } else {
                painted(out, style.paint(Style.Role.PLACE, head));
                out.println(PART_GAP + dependency);
            }
        } else if (!question.isBlank() && !sameText(question, DecisionText.description(envelope))) {
            styled(out, Style.Role.PLACE, "  " + question);
        }
        out.flush();
    }

    /**
     * Prints the options of a part. The recommended option carries its mark unless the recommendation
     * waits behind {@code ?r}; the answer given before the operator went back carries the edit mark,
     * since {@code Enter} keeps it.
     *
     * @param previous the answer the part already has, or {@code null}
     */
    private void renderOptions(PrintWriter out, DecisionPart part, DecisionStake stake, String locale,
                        @Nullable PartAnswer previous) {
        var recommended = recommendedOption(part);
        var ascii = AsciiOutput.isConverting(out);
        var options = new ArrayList<DecisionText.OptionRow>();
        for (var opt : part.options()) {
            var isRec = stake != DecisionStake.COSTLY
                                && recommended != null && opt.key().equalsIgnoreCase(recommended.key());
            options.add(new DecisionText.OptionRow("    " + TerminalSanitizer.sanitizeLine(opt.key()) + ") " + optionLabel(opt, previous, ascii),
                                formatOptionSupport(opt, isRec, part, locale, ascii), optionDetail(opt, locale)));
        }
        var arrow = recommendedArrow(ascii);
        var painted = OperatorStyle.of(context).paint(Style.Role.RUNNING, arrow);
        for (var row : DecisionText.optionRows(options, columns())) {
            var at = row.lastIndexOf(arrow + " " + getMessage(locale, "operator.decision.recommended"));
            if (at < 0) {
                out.println(row);
            } else {
                painted(out, row.substring(0, at) + painted + row.substring(at + arrow.length()));
            }
        }
        if (previous != null && previous.ownWords()) {
            out.println("    " + EDIT_MARK + " " + answerLabel(part, previous));
        }
        printRecommendation(out, part, stake, recommended, locale);
        out.println();
        out.flush();
    }

    private static String recommendedArrow(boolean ascii) {
        return ascii ? Glyphs.ascii(Glyphs.ARROW_LEFT) : Glyphs.ARROW_LEFT;
    }

    /**
     * What an option trades and what follows from it, in that order: each is shown where the decision
     * carries it, and its place is left out where it does not ({@code shared/decisions.adoc}).
     */
    private static List<String> optionDetail(DecisionOption option, String locale) {
        var details = new ArrayList<String>();
        if (notBlank(option.tradeoffDescription())) {
            details.add(TerminalSanitizer.sanitizeLine(option.tradeoffDescription()));
        }
        if (notBlank(option.consequences())) {
            details.add(MessageCatalogue.format(locale, FOLLOWS_KEY,
                                Map.of(CONSEQUENCE_PARAM, TerminalSanitizer.sanitizeLine(option.consequences()))));
        }
        return details;
    }

    /** The label of an option, with the edit mark where it is the answer the part already has. */
    private static String optionLabel(DecisionOption opt, @Nullable PartAnswer previous, boolean ascii) {
        var label = TerminalSanitizer.sanitizeLine(opt.label());
        if (previous != null && !previous.ownWords() && opt.key().equalsIgnoreCase(previous.value())) {
            label = label + " " + EDIT_MARK;
        }
        return ascii ? Glyphs.ascii(label) : label;
    }

    /**
     * What stands below the options: the recommendation with what speaks against it, or, for a
     * costly decision, the line that keeps it one step away.
     */
    private static void printRecommendation(PrintWriter out, DecisionPart part, DecisionStake stake,
                        @Nullable DecisionOption recommended, String locale) {
        if (stake != DecisionStake.COSTLY) {
            if (stake == DecisionStake.SPLIT) {
                out.println("  " + votesLine(part, locale));
            }
            printRationaleIfPresent(out, part, recommended, locale);
            printDissentIfPresent(out, part, recommended, locale);
            return;
        }
        if (recommended != null) {
            var votes = votesLine(part, locale);
            out.println("  " + (votes.isEmpty() ? "" : votes + " ") + getMessage(locale, "operator.decision.recommendation_hidden"));
        }
    }

    /**
     * What stands beside an option: the mark of the recommended one, with the role that recommends it where
     * nobody voted on the part; then its votes, with the band where the option has the majority the band
     * speaks of.
     */
    private static String formatOptionSupport(DecisionOption opt, boolean isRec, DecisionPart part, String locale,
                        boolean ascii) {
        var support = new ArrayList<String>();
        if (isRec) {
            var role = part.recommendingRole();
            var voted = part.options().stream().anyMatch(other -> other.quorumSupport() != null);
            support.add(recommendedArrow(ascii) + " " + (role == null || voted
                                ? getMessage(locale, "operator.decision.recommended")
                                : MessageCatalogue.format(locale, "operator.decision.recommended_by",
                                Map.of(ROLE_KEY, TerminalSanitizer.sanitizeLine(role)))));
        }
        var qs = opt.quorumSupport();
        if (qs != null) {
            support.add(MessageCatalogue.format(locale, "decision.support.votes", Map.of(
                                "votes", qs.votesCount(),
                                "total", qs.totalVotes(),
                                "models", qs.modelsCount())));
            if (hasMajority(opt)) {
                support.add(getMessage(locale, "decision.support.band." + qs.band().value()));
            }
        }
        return String.join(PromptWrap.SEPARATOR, support);
    }

    /** @return whether more than half of the votes are for the option */
    private static boolean hasMajority(@Nullable DecisionOption option) {
        var support = option == null ? null : option.quorumSupport();
        return support != null && support.votesCount() * 2 > support.totalVotes();
    }

    private static void printRationaleIfPresent(PrintWriter out, DecisionPart part,
                        @Nullable DecisionOption recommendedOpt, String locale) {
        var role = part.recommendingRole();
        var rationale = part.recommendationRationale();
        if (role != null && rationale != null) {
            var rationaleOption = formatRationale(recommendedOpt, rationale);
            out.println("  " + MessageCatalogue.format(locale, "decision.recommendation.by", Map.of(
                                ROLE_KEY, role,
                                OPTION_KEY, TerminalSanitizer.sanitizeLine(rationaleOption)
            )));
        }
    }

    private record Dissent(String role, String reason) {
    }

    private static void printDissentIfPresent(PrintWriter out, DecisionPart part,
                        @Nullable DecisionOption recommendedOpt, String locale) {
        var dissent = dissentOf(part, recommendedOpt);
        if (dissent == null) {
            return;
        }
        out.println("  " + MessageCatalogue.format(locale, "decision.dissent", Map.of(
                            ROLE_KEY, TerminalSanitizer.sanitizeLine(dissent.role()),
                            REASON_KEY, TerminalSanitizer.sanitizeLine(dissent.reason())
        )));
    }

    private static @Nullable Dissent dissentOf(DecisionPart part, @Nullable DecisionOption recommendedOpt) {
        if (recommendedOpt == null) {
            return null;
        }
        // The runtime's own dissent summary wins, whichever option carries it; the role is a vote
        // that disagrees with the recommendation, never an invented placeholder role.
        var summary = recommendedOpt.quorumSupport() != null
                            ? recommendedOpt.quorumSupport().dissentSummary() : null;
        var matched = summary != null ? dissentForSummary(part, recommendedOpt, summary) : null;
        var carried = matched != null ? matched : dissentFromAnotherOption(part, recommendedOpt);
        return carried != null ? carried : dissentFromVoteReason(part, recommendedOpt);
    }

    /**
     * The voter of a dissent summary: the disagreeing vote whose reason is the summary names it; only
     * when no disagreeing reason matches does the first disagreeing vote with a reason stand in. A
     * vote for the recommended option is never the voter, even when it carries the same reason.
     */
    private static @Nullable Dissent dissentForSummary(DecisionPart part, DecisionOption recommendedOpt,
                        String summary) {
        var matched = disagreeingVotes(part, recommendedOpt).stream()
                            .filter(vote -> vote.reason() != null && vote.reason().trim().equalsIgnoreCase(summary.trim()))
                            .map(vote -> new Dissent(vote.role(), summary))
                            .findFirst();
        if (matched.isPresent()) {
            return matched.get();
        }
        var fallback = dissentFromVoteReason(part, recommendedOpt);
        return fallback == null ? null : new Dissent(fallback.role(), summary);
    }

    private static @Nullable Dissent dissentFromAnotherOption(DecisionPart part, DecisionOption recommendedOpt) {
        return part.options().stream()
                            .filter(opt -> !opt.key().equalsIgnoreCase(recommendedOpt.key()))
                            .map(AnswerCommand::dissentFromOption)
                            .filter(Objects::nonNull)
                            .findFirst().orElse(null);
    }

    private static @Nullable Dissent dissentFromOption(DecisionOption option) {
        var support = option.quorumSupport();
        if (support == null) {
            return null;
        }
        var summary = support.dissentSummary();
        if (summary == null) {
            return null;
        }
        var role = firstVoteRole(support);
        return role == null ? null : new Dissent(role, summary);
    }

    private static @Nullable Dissent dissentFromVoteReason(DecisionPart part, DecisionOption recommendedOpt) {
        return disagreeingVotes(part, recommendedOpt).stream()
                            .filter(vote -> vote.reason() != null && !vote.reason().isBlank())
                            .findFirst()
                            .map(vote -> new Dissent(vote.role(), vote.reason()))
                            .orElse(null);
    }

    private static @Nullable String firstVoteRole(QuorumSupport support) {
        return support.votes().stream()
                            .filter(vote -> vote.reason() != null && !vote.reason().isBlank())
                            .map(QuorumVote::role)
                            .findFirst().orElse(null);
    }

    /** The votes attached to every option other than the recommended one: the votes against it. */
    private static List<QuorumVote> disagreeingVotes(DecisionPart part, DecisionOption recommendedOpt) {
        return part.options().stream()
                            .filter(opt -> !opt.key().equalsIgnoreCase(recommendedOpt.key()))
                            .map(DecisionOption::quorumSupport)
                            .filter(Objects::nonNull)
                            .flatMap(support -> support.votes().stream())
                            .toList();
    }

    private static void printRationaleAndDissent(PrintWriter out, DecisionPart part,
                        @Nullable DecisionOption recommendedOpt, String locale) {
        printRationaleIfPresent(out, part, recommendedOpt, locale);
        printDissentIfPresent(out, part, recommendedOpt, locale);
        out.flush();
    }

    private static void printVotes(PrintWriter out, DecisionPart part, String key, String locale) {
        var option = pickOption(part, key);
        if (option == null) {
            return;
        }
        var support = option.quorumSupport();
        if (support == null || support.votes().isEmpty()) {
            out.println("  " + MessageCatalogue.format(locale, "operator.decision.vote_none", Map.of(
                                OPTION_KEY, option.key(), LABEL_KEY, TerminalSanitizer.sanitizeLine(option.label()))));
            out.flush();
            return;
        }
        out.println("  " + MessageCatalogue.format(locale, "operator.decision.votes_for", Map.of(
                            OPTION_KEY, option.key(), LABEL_KEY, TerminalSanitizer.sanitizeLine(option.label()))));
        for (var vote : support.votes()) {
            var reason = vote.reason() != null ? TerminalSanitizer.sanitizeLine(vote.reason()) : "";
            out.println(MessageCatalogue.format(locale, "operator.decision.vote_line", Map.of(
                                ROLE_KEY, TerminalSanitizer.sanitizeLine(vote.role()),
                                "model", TerminalSanitizer.sanitizeLine(vote.model()),
                                REASON_KEY, reason)));
            if (vote.confidencePercent() != null) {
                out.println("    " + MessageCatalogue.format(locale, "decision.support.self_reported",
                                    Map.of("value", vote.confidencePercent())));
            }
        }
        out.flush();
    }

    private static boolean isVoteView(String choice, DecisionPart part) {
        return choice.length() > 1 && choice.charAt(0) == '?'
                            && !KEY_RECOMMENDATION.equalsIgnoreCase(choice)
                            && pickOption(part, choice.substring(1)) != null;
    }

    private static boolean isBackChoice(String choice, String locale) {
        return Keys.of(locale).back().equalsIgnoreCase(choice);
    }

    /**
     * The prompt of a part: what {@code Enter} takes first — the answer given before the operator went
     * back, else the recommendation where the votes agree and the decision can be undone — then every
     * key the part offers ({@code 14-transcripts-decisions.adoc}).
     */
    private static String buildPartPrompt(PartContext context, String locale, String chatOption) {
        return String.join(PromptWrap.SEPARATOR,
                            partOffers(context, locale, chatOption).stream().map(Offer::segment).toList());
    }

    /**
     * One segment of a part's prompt.
     *
     * @param key     the key the segment offers, or {@code null} where it offers none
     * @param segment the segment as the prompt shows it
     */
    private record Offer(@Nullable String key, String segment) {
    }

    /** What a part's prompt offers, in its order: the one source of the prompt and of the keys named beside it. */
    private static List<Offer> partOffers(PartContext context, String locale, String chatOption) {
        var part = context.part();
        var keys = Keys.of(locale);
        var range = optionRange(part);
        var rangeKey = range.isEmpty() ? null : range;
        var offers = new ArrayList<Offer>();
        var onEnter = enterLabel(context);
        var asksValue = takesValue(part);
        if (onEnter == null && !(asksValue && range.isEmpty())) {
            offers.add(new Offer(rangeKey,
                                MessageCatalogue.format(locale, "operator.decision.prompt.choose", Map.of(RANGE_KEY, range))));
        } else if (onEnter != null) {
            offers.add(new Offer(KEY_ENTER, onEnter + "? " + ENTER_MARK));
            if (part.options().size() > 1) {
                offers.add(new Offer(rangeKey,
                                    MessageCatalogue.format(locale, "operator.decision.prompt.other", Map.of(RANGE_KEY, range))));
            }
        }
        offers.addAll(textOffers(context, locale));
        if (context.index() > 0) {
            offers.add(new Offer(keys.back(), getMessage(locale, PROMPT_BACK)));
        }
        offers.add(new Offer(getMessage(locale, CHAT_KEY_KEY), chatOption));
        if (context.noneFits()) {
            offers.add(new Offer(KEY_NONE_FITS, getMessage(locale, "operator.decision.prompt.none_fits")));
        }
        offers.add(new Offer(keys.later(), getMessage(locale, "operator.decision.prompt.later")));
        if (context.recommendationHidden()) {
            offers.add(new Offer(KEY_RECOMMENDATION, getMessage(locale, "operator.decision.prompt.recommendation")));
        }
        offers.add(new Offer(KEY_HELP, getMessage(locale, "operator.decision.prompt.help")));
        // A key an option has is that option's.
        offers.removeIf(offer -> offer.key() != null && !Objects.equals(offer.key(), rangeKey)
                            && pickOption(part, offer.key()) != null);
        offers.add(new Offer(null, Glyphs.CHEVRON + " "));
        return offers;
    }

    /** What a part takes as text: a value or own words, and a note. */
    private static List<Offer> textOffers(PartContext context, String locale) {
        var part = context.part();
        var offers = new ArrayList<Offer>();
        if (takesValue(part)) {
            offers.add(new Offer(KEY_OWN_WORDS, getMessage(locale, "operator.decision.prompt.value")));
        } else if (part.allowOwnWords()) {
            offers.add(new Offer(KEY_OWN_WORDS, getMessage(locale, "operator.decision.prompt.own_words")));
        }
        if (part.allowNote()) {
            var noteKey = Keys.of(locale).note();
            offers.add(new Offer(noteKey, context.currentNote() != null
                                ? noteKey + ") " + getMessage(locale, "operator.decision.note_set")
                                : getMessage(locale, "operator.decision.prompt.add_note")));
        }
        return offers;
    }

    /**
     * @return the label {@code Enter} answers the part with: the earlier answer after back, else the
     *         recommendation where it is preselected, or {@code null} where {@code Enter} takes nothing
     */
    private static @Nullable String enterLabel(PartContext context) {
        var previous = context.previous();
        if (previous != null) {
            return answerLabel(context.part(), previous);
        }
        var recommended = context.recommended();
        return context.stake() == DecisionStake.CONSENSUS && recommended != null
                            ? TerminalSanitizer.sanitizeLine(recommended.label()) : null;
    }

    /** @return the line that names the band of votes without a majority, or empty where they have one */
    private static String votesLine(DecisionPart part, String locale) {
        var band = dividedBand(part);
        if (band == null) {
            return "";
        }
        return getMessage(locale, band == QuorumBand.NO_CONSENSUS
                            ? "operator.decision.votes_no_consensus" : "operator.decision.votes_split");
    }

    /**
     * @return the band of votes that are split or reached no consensus, as the runtime names it, or
     *         {@code null} for any other
     */
    private static @Nullable QuorumBand dividedBand(DecisionPart part) {
        // The band is the runtime's word for the whole part. Where an option has more than half of the
        // votes, its own band says it, whatever the others carry.
        var majority = part.options().stream().filter(AnswerCommand::hasMajority).toList();
        return (majority.isEmpty() ? part.options() : majority).stream()
                            .map(DecisionOption::quorumSupport)
                            .filter(Objects::nonNull)
                            .map(QuorumSupport::band)
                            .filter(band -> band == QuorumBand.SPLIT || band == QuorumBand.NO_CONSENSUS)
                            .findFirst().orElse(null);
    }

    private static String optionRange(DecisionPart part) {
        var keys = part.options().stream().map(DecisionOption::key).toList();
        if (keys.isEmpty()) {
            return "";
        }
        // Bounded as the confirmation's part number is: ten digits and more are no int, so no range.
        var allNumeric = keys.stream().allMatch(key -> key.matches("\\d{1,9}"));
        if (!allNumeric) {
            return String.join(", ", keys);
        }
        var numbers = keys.stream().map(Integer::parseInt).sorted().toList();
        var consecutive = true;
        for (int i = 1; i < numbers.size(); i++) {
            if (numbers.get(i) != numbers.get(i - 1) + 1) {
                consecutive = false;
                break;
            }
        }
        if (consecutive) {
            return numbers.size() == 1 ? String.valueOf(numbers.get(0))
                                : numbers.get(0) + "-" + numbers.get(numbers.size() - 1);
        }
        return String.join(", ", keys);
    }

    private static List<DecisionPart> effectiveParts(DecisionEnvelope envelope) {
        if (!envelope.parts().isEmpty()) {
            return envelope.parts();
        }
        // The description or title is already printed above, so the synthetic part adds no question.
        return List.of(new DecisionPart("1", "", AnswerType.ONE_OPTION,
                            List.of(), null, null, null, null, true, true));
    }

    private static DecisionStake stakeOf(DecisionEnvelope envelope, DecisionPart part) {
        if (envelope.reversibility() != Reversibility.REVERSIBLE) {
            return DecisionStake.COSTLY;
        }
        return dividedBand(part) != null ? DecisionStake.SPLIT : DecisionStake.CONSENSUS;
    }

    private static @Nullable DecisionOption recommendedOption(DecisionPart part) {
        var key = part.recommendation();
        if (key == null) {
            return null;
        }
        return part.options().stream()
                            .filter(opt -> opt.key().equalsIgnoreCase(key))
                            .findFirst().orElse(null);
    }

    /** The option with exactly this key, else the first whose key differs in case only. */
    private static @Nullable DecisionOption pickOption(DecisionPart part, String key) {
        return part.options().stream().filter(opt -> opt.key().equals(key)).findFirst()
                            .or(() -> part.options().stream().filter(opt -> opt.key().equalsIgnoreCase(key)).findFirst())
                            .orElse(null);
    }

    private @Nullable String promptNote(DialogueSession session, @Nullable String currentNote) {
        var noteInput = readField(session, "operator.decision.note_prompt", "");
        if (!noteInput.isBlank()) {
            return noteInput.trim();
        }
        return currentNote;
    }

    private ConfirmOutcome confirmAnswers(DialogueSession session, DecisionEnvelope envelope,
                        List<DecisionPart> parts, Map<Integer, PartAnswer> answers) {
        if (parts.size() == 1 && pickedOption(parts.getFirst(), answers.get(0)) != null) {
            return confirmSingle(session, envelope, parts.get(0), answers.get(0));
        }
        return confirmMultipart(session, envelope, parts, answers);
    }

    /** @return the option an answer names, or {@code null} for own words and for a value */
    private static @Nullable DecisionOption pickedOption(DecisionPart part, PartAnswer answer) {
        return answer.ownWords() ? null : pickOption(part, answer.value());
    }

    private ConfirmOutcome confirmSingle(DialogueSession session, DecisionEnvelope envelope,
                        DecisionPart part, PartAnswer answer) {
        var picked = Objects.requireNonNull(pickOption(part, answer.value()));
        return confirmNonReversible(session.reader(), session.environment(), session.out(), envelope, picked,
                            session.locale());
    }

    private ConfirmOutcome confirmMultipart(DialogueSession session, DecisionEnvelope envelope,
                        List<DecisionPart> parts, Map<Integer, PartAnswer> answers) {
        var out = session.out();
        var locale = session.locale();
        while (true) {
            printDecisionConfirmation(out, envelope, parts, answers, locale);
            var prompt = parts.size() > 1
                                ? MessageCatalogue.format(locale, "operator.decision.confirm_parts_prompt",
                                Map.of(RANGE_KEY, "1-" + parts.size()))
                                : getMessage(locale, CONFIRM_PROMPT_KEY);
            var line = readLineSafe(session.reader(), session.environment(), prompt);
            var result = confirmChoice(line.trim(), parts, out, envelope, locale);
            if (result != null) {
                return result;
            }
        }
    }

    private static @Nullable ConfirmOutcome confirmChoice(String choice, List<DecisionPart> parts,
                        PrintWriter out, DecisionEnvelope envelope, String locale) {
        if (choice.isEmpty()) {
            return new ConfirmOutcome(true, null, 0);
        }
        if (KEY_HELP.equals(choice)) {
            printEvidenceDetails(out, envelope.evidence(), locale);
            return null;
        }
        if (isQuitChoice(choice, locale)) {
            throw new StartPrompt.StartLeftException();
        }
        if (parts.size() == 1 && isBackChoice(choice, locale)) {
            return new ConfirmOutcome(false, 0, 0);
        }
        if (choice.matches("\\d{1,9}") && parts.size() > 1) {
            int reopened = Integer.parseInt(choice);
            if (reopened >= 1 && reopened <= parts.size()) {
                return new ConfirmOutcome(false, reopened - 1, 0);
            }
        }
        var offered = new ArrayList<String>(List.of(KEY_ENTER));
        offered.add(parts.size() > 1 ? "1-" + parts.size() : Keys.of(locale).back());
        offered.add(Keys.of(locale).leave());
        offered.add(KEY_HELP);
        printNotOffered(out, locale, choice, offered);
        return null;
    }

    private void printDecisionConfirmation(PrintWriter out, DecisionEnvelope envelope,
                        List<DecisionPart> parts, Map<Integer, PartAnswer> answers, String locale) {
        if (parts.size() > 1) {
            printHeader(out, envelope, confirmTitle(envelope, locale), locale);
            for (int i = 0; i < parts.size(); i++) {
                out.println(MessageCatalogue.format(locale, "operator.decision.part_answer_line", Map.of(
                                    "n", i + 1,
                                    ANSWER_PARAM, answerLabel(parts.get(i), answers.get(i)))));
                var answer = answers.get(i);
                if (!answer.ownWords()) {
                    var picked = pickOption(parts.get(i), answer.value());
                    if (picked != null && picked.consequences() != null) {
                        out.println("  " + MessageCatalogue.format(locale, FOLLOWS_KEY,
                                            Map.of(CONSEQUENCE_PARAM, TerminalSanitizer.sanitizeLine(picked.consequences()))));
                    }
                }
            }
        } else {
            printHeader(out, envelope, confirmTitle(envelope, locale), locale);
            var answer = answers.get(0);
            out.println("  " + answerLabel(parts.get(0), answer));
        }
        out.println();
        out.flush();
    }

    private static String answerLabel(DecisionPart part, PartAnswer answer) {
        if (answer.ownWords()) {
            return TerminalSanitizer.sanitizeLine(answer.reading() != null ? answer.reading() : answer.value());
        }
        var option = pickOption(part, answer.value());
        return option != null ? TerminalSanitizer.sanitizeLine(option.label())
                            : TerminalSanitizer.sanitizeLine(answer.value());
    }

    private int submitAnswers(DialogueSession session, DecisionEnvelope envelope,
                        List<DecisionPart> parts, Map<Integer, PartAnswer> answers,
                        @Nullable String note) throws IOException {
        if (parts.size() > 1 || takesValue(parts.getFirst())) {
            return submitPartAnswers(session, envelope, parts, answers, note);
        }
        var answer = answers.get(0);
        if (answer.ownWords()) {
            return submitOwnWordsAnswer(session, envelope, answer, note);
        }
        return submitChoice(session, envelope, pickOption(parts.get(0), answer.value()), answer.value(), note);
    }

    private int submitPartAnswers(DialogueSession session, DecisionEnvelope envelope,
                        List<DecisionPart> parts, Map<Integer, PartAnswer> answers,
                        @Nullable String note) throws IOException {
        var partAnswers = new LinkedHashMap<String, Object>();
        for (int i = 0; i < parts.size(); i++) {
            partAnswers.put(parts.get(i).partId(), answers.get(i).value());
        }
        var payload = payloadFor(envelope);
        payload.put(PART_ANSWERS_KEY, partAnswers);
        if (note != null) {
            payload.put(NOTE_KEY, note);
        }
        var response = sendAct(session.runtime(), PATH_ANSWER, JsonTree.write(payload));
        if (isAccepted(response.status())) {
            answeredHere();
            styled(session.out(), Style.Role.DONE, MessageCatalogue.format(session.locale(),
                                "operator.decision.answered_parts", Map.of(ID_KEY, envelope.id())));
            endChatIfPresent(envelope);
            return 0;
        }
        throw new OperatorRefusedException("answer " + envelope.id(), response);
    }

    /**
     * Sends the words as the operator typed them: the read-back is what the operator confirmed, never
     * what is recorded in place of the words.
     */
    private int submitOwnWordsAnswer(DialogueSession session, DecisionEnvelope envelope, PartAnswer answer,
                        @Nullable String note) throws IOException {
        var payload = payloadFor(envelope);
        payload.put(WORDS_KEY, answer.value());
        if (note != null) {
            payload.put(NOTE_KEY, note);
        }
        var response = sendAct(session.runtime(), PATH_ANSWER, JsonTree.write(payload));
        if (isAccepted(response.status())) {
            answeredHere();
            var read = answer.reading();
            var reading = read == null ? answer.value() : read;
            var line = answer.ownOption()
                                ? MessageCatalogue.format(session.locale(), "operator.decision.answered_own_words",
                                Map.of(ID_KEY, envelope.id()))
                                : MessageCatalogue.format(session.locale(), "operator.decision.answered", Map.of(
                                ID_KEY, envelope.id(),
                                LABEL_KEY, withoutFinalStop(reading)));
            if (answer.afterChat()) {
                line = MessageCatalogue.format(session.locale(), "operator.decision.answered_after_chat", Map.of(
                                    ID_KEY, envelope.id(),
                                    ANSWER_PARAM, reading));
            }
            styled(session.out(), Style.Role.DONE, line);
            endChatIfPresent(envelope);
            return 0;
        }
        throw new OperatorRefusedException("answer " + envelope.id(), response);
    }

    /** The text without its closing full stop, for a line that ends with its own. */
    private static String withoutFinalStop(String text) {
        var clean = text.strip();
        return clean.endsWith(".") && !clean.endsWith("..") ? clean.substring(0, clean.length() - 1) : clean;
    }

    /**
     * Confirms none fits and withdraws the decision, with the note added before.
     *
     * @return the end of the dialogue, or {@code null} to ask again: the operator went back, or the
     *         runtime refused the act
     */
    private @Nullable PartOutcome withdraw(DialogueSession session, DecisionEnvelope envelope,
                        @Nullable String note) throws IOException {
        var out = session.out();
        var locale = session.locale();
        var confirmPrompt = MessageCatalogue.format(locale, "operator.decision.none_fits_confirm", Map.of(
                            SCOPE_KEY, scopeSelector(envelope),
                            PROJECT_KEY, projectNoun(envelope, locale)
        )) + " " + ENTER_MARK + PromptWrap.SEPARATOR + getMessage(locale, PROMPT_BACK) + PromptWrap.SEPARATOR
                            + leaveSegment(locale) + PromptWrap.SEPARATOR + KEY_HELP + PromptWrap.SEPARATOR
                            + Glyphs.CHEVRON + " ";
        while (true) {
            var choice = readLineSafe(session.reader(), session.environment(), confirmPrompt).trim();
            if (isBackChoice(choice, locale)) {
                return null;
            }
            if (isQuitChoice(choice, locale)) {
                throw new StartPrompt.StartLeftException();
            }
            if (choice.isEmpty()) {
                // Enter alone withdraws the decision.
                return sendWithdrawal(session, envelope, note);
            }
            if (KEY_HELP.equals(choice)) {
                printEvidenceDetails(out, envelope.evidence(), locale);
            } else {
                printNotOffered(out, locale, choice, confirmKeys(locale));
            }
        }
    }

    /** Sends the withdrawal and says what became of it; {@code null} asks the part again after a refusal. */
    private @Nullable PartOutcome sendWithdrawal(DialogueSession session, DecisionEnvelope envelope,
                        @Nullable String note) throws IOException {
        var response = sendAct(session.runtime(), PATH_WITHDRAW, withdrawal(envelope, note));
        if (isAccepted(response.status())) {
            answeredHere();
            printNoneFitsDone(session.out(), envelope, session.locale());
            return done(note);
        }
        var refused = new OperatorRefusedException("withdraw " + envelope.id(), response);
        if (refused.code() == ApiErrorCode.CONFLICT || refused.status() == NOT_FOUND) {
            return new PartOutcome(PartSignal.REFUSED, null, note, 0);
        }
        return printedRefusal(session, refused) ? new PartOutcome(PartSignal.DONE, null, note, 1) : null;
    }

    /** @return the body of a withdrawal: the revision it is made for, and the note where the operator gave one */
    private static String withdrawal(DecisionEnvelope envelope, @Nullable String note) {
        return JsonTree.write(note == null || note.isBlank()
                            ? Map.of(REVISION_KEY, envelope.revision())
                            : Map.of(REVISION_KEY, envelope.revision(), NOTE_KEY, note));
    }

    private void printNoneFitsDone(PrintWriter out, DecisionEnvelope envelope, String locale) {
        // The dialogue's writer removes every sequence, the mark's own too: the text is sanitized here,
        // and the painted line goes to the writer behind it.
        var line = TerminalSanitizer.sanitizeLine(MessageCatalogue.format(locale, "operator.decision.none_fits_done", Map.of(
                            ID_KEY, envelope.id(),
                            SCOPE_KEY, scopeSelector(envelope),
                            PROJECT_KEY, projectNoun(envelope, locale)
        )));
        painted(out, OperatorStyle.done(line, OperatorStyle.of(context)));
    }

    /**
     * {@code decision.confirm} of a decision that is not reversible: {@code Enter} decides, the back
     * key returns to the part, {@code ?} shows the evidence, and every other input is not offered.
     */
    private ConfirmOutcome confirmNonReversible(LineReader reader, Map<String, String> environment,
                        PrintWriter out, DecisionEnvelope envelope, DecisionOption picked,
                        String locale) {
        out.println();
        printHeader(out, envelope, confirmTitle(envelope, locale), locale);
        out.println("  " + OutputSafety.stripControlSequences(picked.label()));
        if (picked.consequences() != null) {
            out.println("  " + MessageCatalogue.format(locale, FOLLOWS_KEY, Map.of(CONSEQUENCE_PARAM, OutputSafety.stripControlSequences(picked.consequences()))));
        }
        // The prompt goes to the terminal by itself: what it confirms must be there before it.
        out.flush();
        while (true) {
            var confirm = readLineSafe(reader, environment, getMessage(locale, CONFIRM_PROMPT_KEY));
            var choice = confirm.trim();
            if (choice.isEmpty()) {
                return new ConfirmOutcome(true, null, 0);
            }
            if (isBackChoice(choice, locale)) {
                return new ConfirmOutcome(false, 0, 0);
            }
            if (isQuitChoice(choice, locale)) {
                throw new StartPrompt.StartLeftException();
            }
            if (KEY_HELP.equals(choice)) {
                printEvidenceDetails(out, envelope.evidence(), locale);
            } else {
                printNotOffered(out, locale, choice, confirmKeys(locale));
            }
        }
    }

    /** @return the keys a confirmation with a way back offers, in the order its prompt shows them */
    private static List<String> confirmKeys(String locale) {
        var keys = Keys.of(locale);
        return List.of(KEY_ENTER, keys.back(), keys.leave(), KEY_HELP);
    }

    /** @return the leave key with its word, as a prompt shows it */
    private static String leaveSegment(String locale) {
        return Keys.of(locale).leave() + ") " + getMessage(locale, "operator.dialogue.leave");
    }

    private record ReadBack(boolean repeat, @Nullable PartAnswer answer) {
    }

    /**
     * Reads the operator's own words, or starts from words already spoken in a chat's proposal, and
     * returns the answer the read-back confirmed. Words that led to no answer are offered again.
     *
     * @param part       the part the words answer
     * @param firstWords the words the chat proposed and the operator accepted, or {@code null} to ask
     */
    private @Nullable PartAnswer readOwnWords(DialogueSession session, DecisionEnvelope envelope, DecisionPart part,
                        @Nullable String firstWords) {
        var locale = session.locale();
        var wordsInput = firstWords;
        while (true) {
            if (wordsInput == null) {
                wordsInput = readField(session, "operator.decision.own_words_prompt",
                                    unsentWords.getOrDefault(part.partId(), "")).trim();
                if (wordsInput.isEmpty()) {
                    unsentWords.remove(part.partId());
                    return null;
                }
            }
            var spoken = new StringBuilder(wordsInput);
            var readBack = interpretAndConfirm(session, envelope, spoken, locale);
            if (readBack == null || readBack.repeat()) {
                unsentWords.put(part.partId(), spoken.toString());
            } else {
                unsentWords.remove(part.partId());
            }
            if (readBack == null) {
                return null;
            }
            if (!readBack.repeat()) {
                return readBack.answer();
            }
            wordsInput = null;
        }
    }

    /**
     * Interprets the operator's words, clarifies them where the reading is unclear, and reads the
     * read-back.
     *
     * @param spoken the words, to which every reply is added
     * @return the read-back, or {@code null} when the words stayed unclear or could not be interpreted
     */
    private @Nullable ReadBack interpretAndConfirm(DialogueSession session, DecisionEnvelope envelope,
                        StringBuilder spoken, String locale) {
        var interp = interpreted(session, envelope, spoken.toString());
        for (int asked = 0; interp != null && interp.interpretationType() == InterpretationType.UNCLEAR; asked++) {
            var question = interp.clarificationQuestion();
            if (question == null || asked == CLARIFY_MAX) {
                // Words that stay unclear are never posted as understood: the options return.
                printUnclear(session, locale);
                return null;
            }
            spoken.append(". ").append(clarified(session, question, locale));
            interp = interpreted(session, envelope, spoken.toString());
        }
        return interp == null ? null : readBack(session, interp, spoken.toString(), locale);
    }

    /**
     * Interprets words. A refusal or a failure is printed with its reason: nothing was recorded, and the
     * decision is still open.
     *
     * @return the reading, or {@code null} when there is none
     */
    private @Nullable DecisionInterpretation interpreted(DialogueSession session, DecisionEnvelope envelope,
                        String words) {
        String cause;
        try {
            return interpret(session, envelope, words);
        } catch (OperatorRefusedException refused) {
            cause = withoutFinalStop(OutputSafety.stripControlSequences(refused.message(session.locale())));
        } catch (IOException _) {
            cause = getMessage(session.locale(), "operator.decision.interpret_no_answer");
        }
        session.out().println(MessageCatalogue.format(session.locale(), "operator.decision.interpret_failed",
                            Map.of(REASON_KEY, cause)));
        session.out().flush();
        return null;
    }

    private ReadBack readBack(DialogueSession session, DecisionInterpretation interp, String wordsInput,
                        String locale) {
        var out = session.out();
        out.println();
        var readBackText = interp.readBackText();
        final String reading = readBackText != null ? readBackText : wordsInput;
        var understood = MessageCatalogue.format(locale, "decision.readback.understood",
                            Map.of("reading", TerminalSanitizer.sanitizeLine(reading)));
        out.println(understood);
        DecisionText.markedWords(getMessage(locale, "operator.decision.your_words"), wordsInput,
                            interp.underlyingPassages(), columns()).forEach(out::println);
        out.flush();
        while (true) {
            var answer = readLineSafe(session.reader(), session.environment(),
                                getMessage(locale, "operator.decision.readback_confirm")).trim();
            if (KEY_CHOOSE_OPTION.equalsIgnoreCase(answer)) {
                // The operator chooses an option instead: nothing is recorded.
                return new ReadBack(false, null);
            }
            if (answer.isEmpty()) {
                return new ReadBack(false, new PartAnswer(wordsInput, true, reading,
                                    interp.interpretationType() == InterpretationType.OWN_OPTION, false));
            }
            if (Keys.of(locale).edit().equalsIgnoreCase(answer)) {
                return new ReadBack(true, null);
            }
            if (isQuitChoice(answer, locale)) {
                throw new StartPrompt.StartLeftException();
            }
            // ? repeats what was understood; any other input is not offered at the read-back.
            if (KEY_HELP.equals(answer)) {
                out.println(understood);
                out.flush();
            } else {
                printNotOffered(out, locale, answer,
                                    List.of(KEY_ENTER, Keys.of(locale).edit(), KEY_CHOOSE_OPTION,
                                                        Keys.of(locale).leave(), KEY_HELP));
            }
        }
    }

    /** Asks the operator the one question of the interpreting role and returns the reply. */
    private String clarified(DialogueSession session, String question, String locale) {
        session.out().println(MessageCatalogue.format(locale, "decision.clarify.asks", Map.of(
                            ROLE_KEY, ROLE_INTERPRET,
                            "question", TerminalSanitizer.sanitizeLine(question)
        )));
        session.out().flush();
        while (true) {
            var reply = readField(session, "operator.decision.reply_prompt", "").trim();
            if (!reply.isEmpty()) {
                return reply;
            }
            // An empty reply answers nothing, and asking the role again would use up one of its questions.
            session.out().println(getMessage(locale, "operator.decision.reply_required"));
            session.out().flush();
        }
    }

    private static void printUnclear(DialogueSession session, String locale) {
        session.out().println(MessageCatalogue.format(locale, "decision.interpret.unclear_bound", Map.of(
                            REASON_KEY, getMessage(locale, "decision.interpret.unclear_reason"))));
        session.out().flush();
    }

    private DecisionInterpretation interpret(DialogueSession session, DecisionEnvelope envelope,
                        String words) throws IOException {
        var out = session.out();
        out.flush();
        var target = out instanceof SanitizingPrintWriter sanitizing ? sanitizing.delegate() : out;
        var type = session.reader().getTerminal().getType();
        var interpPath = decisionPath + PATH_INTERPRET;
        // The line stands before the request leaves: a model reads the words, which takes its time.
        try (var _ = WorkingLine.show(target, OperatorStyle.of(context), MessageCatalogue.format(session.locale(),
                                                     "decision.interpret.working", Map.of(ROLE_KEY, ROLE_INTERPRET)),
                                 !type.startsWith(Terminal.TYPE_DUMB))) {
            var interpRes = session.runtime().send(HttpRequest.json("POST", interpPath,
                                JsonTree.write(Map.of(WORDS_KEY, words))));
            if (interpRes.status() != 200) {
                throw new OperatorRefusedException("interpret " + envelope.id(), interpRes);
            }
            return DecisionInterpretation.fromJson(interpRes.bodyText());
        }
    }

    private int submitChoice(DialogueSession session, DecisionEnvelope envelope, @Nullable DecisionOption option,
                        String key, @Nullable String noteText) throws IOException {
        var locale = session.locale();
        var payload = payloadFor(envelope);
        payload.put(OPTION_KEY, key);
        if (noteText != null) {
            payload.put(NOTE_KEY, noteText);
        }

        var ansRes = sendAct(session.runtime(), PATH_ANSWER, JsonTree.write(payload));
        if (!isAccepted(ansRes.status())) {
            throw new OperatorRefusedException("answer " + envelope.id(), ansRes);
        }
        answeredHere();
        var goesOn = hasMajority(option)
                            ? MessageCatalogue.format(locale, "operator.decision.goes_on", Map.of(
                            SCOPE_KEY, scopeSelector(envelope),
                            PROJECT_KEY, projectNoun(envelope, locale)))
                            : "";
        styled(session.out(), Style.Role.DONE, MessageCatalogue.format(locale, "operator.decision.answered_goes_on", Map.of(
                            ID_KEY, envelope.id(),
                            LABEL_KEY, option != null ? option.label() : key,
                            NOTE_KEY, notBlank(noteText) ? " " + getMessage(locale, "operator.decision.with_note") : "",
                            "goes_on", goesOn)).stripTrailing());
        endChatIfPresent(envelope);
        return 0;
    }

    private static String findOptionLabel(DecisionEnvelope envelope, String key) {
        for (var part : envelope.parts()) {
            var opt = pickOption(part, key);
            if (opt != null) {
                return OutputSafety.stripControlSequences(opt.label());
            }
        }
        return key;
    }

    /**
     * The decision's subject as the operator reads it: the kind of a plan or epic scope comes from
     * the shared catalogue ({@code Plan fix-relay}), and a setup or start keeps its own phrase.
     *
     * @param envelope the decision envelope
     * @param locale   the interface locale
     * @return the subject with its kind rendered from the catalogue
     */
    private static String decisionSubject(DecisionEnvelope envelope, String locale) {
        var subject = envelope.subject();
        if (subject.startsWith("plan ")) {
            return MessageCatalogue.format(locale, "common.kind.plan", Map.of()) + subject.substring(4);
        }
        if (subject.startsWith("epic ")) {
            return MessageCatalogue.format(locale, "common.kind.epic", Map.of()) + subject.substring(4);
        }
        if (subject.startsWith("setup of ")) {
            return MessageCatalogue.format(locale, "operator.decision.subject.setup",
                                Map.of("name", subject.substring("setup of ".length())));
        }
        if (subject.startsWith("start in ")) {
            return MessageCatalogue.format(locale, "operator.decision.subject.entry",
                                Map.of("name", subject.substring("start in ".length())));
        }
        return subject;
    }

    /**
     * @param phase  the wire phase or setup step that asked the decision
     * @param locale the interface locale
     * @return the catalogue word of the phase or step, or {@code null} where there is none: its place is left
     *         out, never filled with a guess ({@code shared/decisions.adoc#structure})
     */
    private static @Nullable String decisionPhase(@Nullable String phase, String locale) {
        if (!notBlank(phase)) {
            return null;
        }
        var phaseKey = "phase.name." + phase;
        if (MessageCatalogue.hasKey(locale, phaseKey)) {
            return MessageCatalogue.format(locale, phaseKey, Map.of());
        }
        var stepKey = "project.step." + phase;
        if (MessageCatalogue.hasKey(locale, stepKey)) {
            return MessageCatalogue.format(locale, stepKey, Map.of());
        }
        return null;
    }

    /**
     * The selector value the catalogue's noun templates branch on. It comes from the envelope's
     * scope and blocks, never from the subject text: an entry decision selects {@code entry}, an
     * epic one {@code epic}, a project setup {@code setup}, everything else {@code plan}.
     *
     * @param envelope the decision envelope
     * @return the selector value
     */
    private static String scopeSelector(DecisionEnvelope envelope) {
        if ("entry".equalsIgnoreCase(envelope.blocks())) {
            return "entry";
        }
        return switch (envelope.scope()) {
            case EPIC -> "epic";
            case PROJECT_SETUP -> "setup";
            default -> PLAN_KEY;
        };
    }

    private static String projectNoun(DecisionEnvelope envelope, String locale) {
        var project = envelope.project();
        if (project != null && !project.isBlank()) {
            return project;
        }
        return getMessage(locale, "decision.project.fallback");
    }

    private String planNoun(DecisionEnvelope envelope, String locale) {
        var planId = envelope.plan();
        if (planId != null && !planId.isBlank()) {
            return planId;
        }
        if (plan != null && !plan.isBlank()) {
            return plan;
        }
        return getMessage(locale, "decision.waiver.plan_fallback");
    }

    private static String waiverGate(DecisionEnvelope envelope, String locale) {
        if (envelope.waiverGate() != null && !envelope.waiverGate().isBlank()) {
            return Display.gate(locale, envelope.waiverGate());
        }
        return getMessage(locale, "decision.waiver.gate_fallback");
    }

    private static boolean isAccepted(int status) {
        return status == 200 || status == 202 || status == 204;
    }

    /**
     * The title of the confirmation names the stake: costly, cannot be undone, or — only a
     * reversible decision of several parts is confirmed at all — no stake.
     */
    private static String confirmTitle(DecisionEnvelope envelope, String locale) {
        return MessageCatalogue.format(locale, confirmTitleKey(envelope), Map.of(ID_KEY, envelope.id()));
    }

    private static String confirmTitleKey(DecisionEnvelope envelope) {
        if (envelope.reversibility() == Reversibility.COSTLY) {
            return "operator.decision.confirm_title_costly";
        }
        if (envelope.reversibility() == Reversibility.REVERSIBLE) {
            return "operator.decision.confirm_title_parts";
        }
        return "operator.decision.confirm_title";
    }

    private static boolean isDecisionRefusal(@Nullable ApiErrorCode code) {
        return code == ApiErrorCode.CONFLICT
                            || code == ApiErrorCode.ALREADY_ANSWERED
                            || code == ApiErrorCode.INVALID_ANSWER
                            || code == ApiErrorCode.DEPENDENCY_UNANSWERED;
    }

    /** Prints a refused act with the decision as it stands; one that is closed or unreadable is left out. */
    private int handleDecisionRefusal(RuntimeClient runtime, PrintWriter out, PrintWriter refusalWriter,
                        DecisionEnvelope envelope, OperatorRefusedException refusal, String locale) {
        try {
            var current = readAgain(runtime, envelope);
            if (current != null) {
                printDecisionDetail(out, current, locale);
            }
        } catch (IOException _) {
            // The decision read before the act is outdated by now, so it is not shown in its place.
        }
        refusalWriter.println(refusalText(refusal, null, null, locale));
        refusalWriter.flush();
        return 1;
    }

    private static String getMessage(String locale, String key) {
        return MessageCatalogue.format(locale, key, Map.of());
    }
}
