#
# Copyright © 2026-present Oliver Wolff
#
# SPDX-License-Identifier: LicenseRef-Proprietary
#
# All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
# No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
# the root of this repository.
#
"""The large plan `offline-queue`, and the pieces every plan of the scenario is told with."""
import contextlib

from simulation import MINUTE, Run
from texts import CONFLICT, DELIVERABLES, FAILED_BUILD, PLAN, PULL_REQUEST, PULLS, ROUNDS

# What the unit `git.commit_and_push` does with a clean tree, with changes, and with commits that are to be pushed.
CLEAN = "inspect-worktree[clean_skip_push] done"
COMMIT = ("inspect-worktree[dirty] detect-artifacts[clean_or_safe_deleted] resolve-message[needs_interactive] "
          "compose-message[valid]:0.5 stage-and-commit[committed]:0.05")
KEEP = "evaluate-push-policy[skip_push] done"
UNPUSHED = "inspect-worktree[clean_needs_push_check]"
MAY_PUSH = "evaluate-push-policy[push_required] verify-freshness[fresh_or_exempt]"
PUSH = "check-branch-parity[{}] execute-push[pushed]:0.1 done"
SETTLE = "finalize.settle-commit"
# How long CI, the analysis and a reviewer usually take, in minutes.
USUAL = {"checks": 15, "analysis": 20, "review": 10, "queue": 20}


def git(run, call, steps):
    with run.call(call):
        run.play("git", steps)


def route(run, lane=""):
    """Between two phases: the plan asks nothing of its own accord, and the router calls the next phase."""
    with run.call(f"phases.ask{lane}"):
        run.play("ask-questions-only", "pass done")
    run.state(f"phases.route{lane}")


def init(run, minutes, lane="deep"):
    with run.call("phases.init"):
        run.play("init", "classify[options_open]")
        with run.within("init.options"):
            with run.wait("operator_wait", run.subject("plan", run.plan_id)):
                run.tick(minutes * MINUTE)
            run.event("override")
        run.play("init", f"classify[-] ready[{lane}]")
    route(run, "" if lane == "deep" else f"-{lane}")


def ask(run, call, decision, waiting):
    """A question that goes to the operator. `waiting` moves the clock, by minutes or as it needs."""
    with run.call(call) as visit:
        run.play("adjudicate", "check[ineligible] escalated")
        run.play("decision", "open[deliver] announce")
        asked = run.now
        with run.within("decision.answer", "complete"), run.wait("operator_wait", run.subject("decision", decision)):
            if callable(waiting):
                waiting()
            else:
                run.tick(waiting * MINUTE)
        run.play("decision", "record closed")
    run.decided(decision, visit, asked, "operator")


def quorum(run, call, decision):
    """A question two models decided without the operator."""
    with run.call(call) as visit:
        asked = run.now
        run.play("adjudicate", "check[eligible] vote[collected]:2 decide[agreed] decided")
        run.play("decision", "open[decided] closed")
    run.decided(decision, visit, asked, "quorum")


def refine(run, decision=None, waiting=0):
    """The goal is read and judged; what it leaves open is asked first."""
    with run.call("phases.refine"):
        if decision:
            run.play("refine", "analyze[ask]:6")
            ask(run, "refine.awaiting_answers", decision, waiting)
        run.play("refine", "analyze[builder_check]:4 builder-check[continue]:3 ready")
    route(run)


def outline(run, decision, waiting, reworked=False):
    """The outline is written around one question. Where its check finds something, it is written once more."""
    with run.call("phases.outline"):
        run.play("outline", "deep[ask]:9")
        ask(run, "outline.awaiting_answers", decision, waiting)
        run.play("outline", f"deep[accepted]:12 {'qgate[blocking]:5' if reworked else 'qgate[clean]:4 gate[pass]'}")
        if reworked:
            remediate(run, "outline.remediate-qgate",
                      "gather[failures] budget-check[budget_left] decide[fix] fix-requested")
    if reworked:
        with run.call("phases.outline-rework"):
            run.play("outline", "deep[accepted]:6 qgate[clean]:4 gate[pass]")
    run.event("outline")
    route(run)


def plan_tasks(run, lane=""):
    """The tasks of the deliverables, a list for each. They stand in the first run of `execute`."""
    made = [(number, *task) for number, (_, tasks) in enumerate(DELIVERABLES[run.plan_id], 1) for task in tasks]
    with run.call(f"phases.plan{lane}"):
        run.play("plan", "derive-tasks[derived]:0.05")
        tasks = run.allocate(f"phases.execute{lane}", "plan", made)
        with run.call("plan.order-tasks"):
            run.play("method-test-first", "order done")
        run.play("plan", f"describe-tasks[described]:{2 + len(made) / 3:.1f} qgate[clean]:{1 + len(made) / 7:.1f}")
        run.event("plan")
    route(run, lane)
    return [[task for task in tasks if task["deliverable"] == f"D{number + 1}"] for number in range(made[-1][0])]


def envelope(run, outcome, *pieces):
    """One worker with tasks of the plan, each as the task alone or as (task, minutes, how it ended)."""
    with run.within("execute.envelope-ready", outcome):
        run.work_on(*[piece if isinstance(piece, tuple) else (piece, piece["minutes"], "submitted")
                      for piece in pieces])


def close_deliverable(run, minutes):
    """What a deliverable ends with: its commit and its build, which may have to wait for the build slot."""
    git(run, "execute.chain-tail-commit", f"{COMMIT} {KEEP}")
    run.play("execute", f"deliverable-build[succeeded]:{minutes} replan-check")


def nothing_left(run):
    with run.within("execute.envelope-ready", "all_complete"):
        run.tick(1)


def leave_execute(run, sweep, mark=None):
    run.event("realized")
    if mark:
        run.mark(*mark)
    run.play("execute", f"verify-sweep[all_green]:{sweep} exit-barrier[pass]")


def check_sanity(run, lane="", asks=None):
    """The sanity check behind a run of `execute`, which may ask."""
    route(run, lane)
    with run.call(f"phases.sanity-check{lane}"):
        sanity(run, "sanity.check", asks)
    route(run, lane)


def sanity(run, call, asks=None):
    """The sanity check: a build that may find something to ask about."""
    with run.call(call):
        if asks:
            run.play("sanity", "run[items]:3")
            with run.within("sanity.question") as visit, run.wait("operator_wait", run.subject("decision", asks)):
                asked = run.now
                run.tick(6 * MINUTE)
            run.decided(asks, visit, asked, "operator")
            run.play("sanity", "apply[settled]")
        run.play("sanity", "run[clean]:3 passed")


def remediate(run, call, steps, commits=None):
    """One call of a unit that repairs. `commits` is the way of a fix in the branch: commit, push and a new check."""
    with run.call(call):
        prefix = "remediation-" + call.rpartition("remediate-")[2].replace("self-review", "review")
        run.play(prefix, steps)
        if commits:
            commits(prefix)


@contextlib.contextmanager
def landing(run, lane=""):
    """One run of the landing, which begins with a clean tree."""
    with run.call(f"phases.finalize{lane}"):
        git(run, SETTLE, CLEAN)
        yield


def next_step(run):
    run.state("finalize.next-step", "-")


def refused_push(run):
    """The server refuses a push, and the runtime waits a minute before it tries again."""
    run.play("git", "check-branch-parity[refire] execute-push[push_failed]:0.1")
    with run.within("git.push-retry-wait", "retry"), run.wait("server_retry"):
        run.tick(MINUTE)


def simplify(run, first, simplified):
    """The change is searched for what can be simpler, and what was found is applied and committed."""
    with run.step("finalize-step-simplify"):
        if first:
            run.play("finalize", "simplify[proposals]:7 simplify-apply[applied]:4")
        elif simplified:
            run.play("finalize", "simplify[proposals]:3 simplify-apply[applied]:2")
        else:
            run.play("finalize", "simplify[no_proposals]:3")
    if first or simplified:
        git(run, SETTLE, f"{COMMIT} {KEEP}")


def self_review(run, first):
    """The change is reviewed before anyone outside sees it. The first review has findings, and none needs a fix."""
    with run.step("pre-submission-self-review"):
        if first:
            run.play("finalize", "self-review[reviewed]:10 self-review-code[findings]:6")
            remediate(run, "finalize.remediate-self-review",
                      "gather[failures_screened]:0.1 triage[triaged_without_fix]:4 resolved")
        else:
            run.play("finalize", "self-review[reviewed]:2 self-review-code[clean_delta]:2 "
                                 "self-review[reviewed]:2 self-review-code[clean_full]:2")


def settle(run, first=False, simplified=False, refused=False, audits=True):
    """From the entry of the landing to the pull request: the change is reviewed, built, pushed and described."""
    next_step(run)
    with run.step("finalize-step-sync-baseline"):
        run.play("finalize", "sync-baseline[up_to_date]:0.7")
    next_step(run)
    simplify(run, first, simplified)
    next_step(run)
    if audits:
        with run.step("finalize-step-security-audit"):
            run.play("finalize", f"security-audit[clean]:{9 if first else 3}")
        next_step(run)
    self_review(run, first)
    next_step(run)
    with run.step("architecture-refresh"):
        run.play("finalize", "architecture-refresh[unchanged]:0.5")
    next_step(run)
    with run.step("pre-push-quality-gate"):
        run.play("finalize", f"pre-push-quality-gate[passed]:{11 if first else 7}")
    git(run, SETTLE, CLEAN)
    next_step(run)
    with run.step("push"), run.call("finalize.push-barrier"):
        run.play("git", f"{UNPUSHED} {MAY_PUSH}")
        if refused:
            refused_push(run)
        run.play("git", PUSH.format("first_push" if first else "refire"))
    next_step(run)
    with run.step("create-pr"):
        run.play("finalize", f"create-pr[submitted]:{2 if first else 1.2} "
                             f"open-pr[{'opened' if first else 'pr_exists'}]:0.3")
    next_step(run)


class Checks:
    """CI, the analysis and two reviewers look at one head of the pull request at once; `answers` are their minutes."""

    WHO = (("ci", "ci", "checks", "CI of #{}"), ("analysis", "ci", "analysis", "analysis of #{}"),
           ("aster", "review_bot_window", "review", "reviewer Aster"),
           ("birch", "review_bot_window", "review", "reviewer Birch"))

    def __init__(self, run, outcome, answers):
        self.run, link = run, PULL_REQUEST.format(PULLS[run.plan_id])
        # The step ends with the first class that fails: CI at once, the analysis after CI, and then the reviews.
        self.needed = {"ci_failed": ("ci",), "analysis_failed": ("ci", "analysis")}.get(outcome, tuple(answers))
        self.waits = {
            who: run.beside(reason, run.now, run.now + answers[who] * MINUTE,
                            run.subject(kind, link, title.format(PULLS[run.plan_id])), USUAL[kind] * MINUTE,
                            int(answers[who] * 0.4 * MINUTE))
            for who, reason, kind, title in self.WHO if who in answers}

    def ci_until(self, seconds):
        """CI takes until this instant."""
        self.waits["ci"]["end"] = seconds

    def unseen(self, since, seconds=0):
        """The plan stood still since an instant: what happened outside meanwhile is taken in when it goes on.

        Until then such a check is open, and its last change is one from before.
        """
        for wait in self.waits.values():
            if wait["end"] > since:
                wait["end"] = max(wait["end"], self.run.now + seconds)
                wait["last_change"] %= since - wait["start"]

    def settle(self):
        """The step goes on once it has its answer; what has not answered by then is given up."""
        self.run.until(max(self.run.now, *(self.waits[who]["end"] for who in self.needed)))
        for wait in self.waits.values():
            wait["end"] = min(wait["end"], self.run.now)


def checks(run, outcome, meanwhile=None, state="finalize.concurrent-wait", **answers):
    """The checks of a pushed head. `meanwhile` is what stops the plan or the machine while they run."""
    steps = {"ci": ("ci-verify", "ci_failed"), "aster": ("automatic-review", "findings_open"),
             "birch": ("automatic-review", "findings_open"), "analysis": ("analysis-roundtrip", "analysis_failed")}
    with contextlib.ExitStack() as firings:
        for step, failure in dict.fromkeys(facts for who, facts in steps.items() if who in answers):
            firings.enter_context(run.step(step, "failed" if outcome == failure else "done"))
        with run.within(state, outcome):
            waiting = Checks(run, outcome, answers)
            if meanwhile:
                meanwhile(waiting)
            waiting.settle()


def pause(run, minutes, mark, after):
    """The operator pauses the plan. What runs outside runs on, and nobody looks at it."""
    run.mark(mark, after)
    with run.wait("paused"):
        run.tick(minutes * MINUTE)


def hold(run, minutes, mark, after):
    """A file of the plan's store was changed outside the runtime: the plan is held until the operator resolves it."""
    held = {"id": "H-0007", "kind": "integrity_hold", "node": run.place, "start": run.now, "end": None, "tried": 1}
    run.holds.append(held)
    run.mark(mark, after)
    with run.wait("integrity_hold", run.subject("hold", held["id"])):
        run.tick(minutes * MINUTE)
    held["end"] = run.now


def send_back(run, cause, reason, made):
    """The landing gives the plan new tasks and leaves; `execute` does them in a run of its own."""
    found, choice = {"review": ("gather[failures_unscreened]:0.3 screen[clean]:1 triage[triaged_with_fix]:4", 2),
                     "ci": ("gather[failures]:0.5", 5)}[cause]
    remediate(run, f"finalize.remediate-{cause}",
              f"{found} budget-check[budget_left] decide[choice] choose[loop_back]:{choice} fix-requested")
    run.play("finalize", "allocate-remediation")
    tasks = run.allocate("phases.execute-reentry", reason, made)
    run.play("finalize", "reenter-execute")
    return tasks


def fix_in_the_branch(run, waits=12):
    """The findings of the analysis are repaired without leaving the landing: a fix, its push and a new analysis."""
    def commits(prefix):
        git(run, f"{prefix}.commit-fix", f"{COMMIT} {MAY_PUSH} {PUSH.format('refire')}")
        number = PULLS[run.plan_id]
        with run.within(f"{prefix}.await-analysis", "passed"), run.wait(
                "ci", run.subject("analysis", PULL_REQUEST.format(number), f"analysis of #{number}"),
                USUAL["analysis"] * MINUTE, int(waits * 0.4 * MINUTE)):
            run.tick(waits * MINUTE)
        run.play(prefix, "resolved")

    remediate(run, "finalize.remediate-analysis",
              "gather[failures_unscreened]:0.5 screen[clean]:1 budget-check[budget_left] decide[fix] "
              "apply-fix[fixed]:6", commits)


def execute_again(run, tasks, work=None, asks=None):
    """`execute` once more with the tasks of a repair, and the sanity check after it, which may ask."""
    with run.call("phases.execute-reentry"):
        run.play("execute", "worktree-init:0.1")
        if work:
            work(tasks)
        else:
            envelope(run, "remediation_chain_tail", *tasks)
        git(run, "execute.remediation-commit", f"{COMMIT} {KEEP}")
        run.play("execute", "route-commit-cause[sweep]")
        leave_execute(run, 6)
    check_sanity(run, asks=asks)


def reach_the_queue(run, lease=None, sync=None, outcome="not_required"):
    """The way of a green pull request to the merge queue, or to new checks where it had to be rebased.

    `lease` is what the plan waits for the merge mutex, `sync` what it does with it before the change is queued.
    """
    run.play("finalize", "merge-gate[ready]")
    sanity(run, "finalize.sanity-recheck")
    for state, left_with, waiting in (("merge-lease", "succeeded", lease), ("merge-sync", outcome, sync)):
        with run.within(f"finalize.{state}", left_with):
            if waiting:
                waiting()
            else:
                run.tick(3)
    if outcome == "not_required":
        run.play("finalize", "merge-barrier[pass] merge-dispatch[enqueued]")


def merge_queue(run, minutes, outcome):
    number = PULLS[run.plan_id]
    queue = run.subject("queue", PULL_REQUEST.format(number), f"merge queue, #{number}")
    with run.within("finalize.merge-queue-wait", outcome), run.wait("merge_queue", queue, USUAL["queue"] * MINUTE):
        run.tick(minutes * MINUTE)


def close(run, outcome="merged", in_epic=True):
    """The steps after the landing, up to the end of the plan's last phase."""
    next_step(run)
    with run.step("lessons-capture"):
        run.play("finalize", "lessons-capture[signal] lessons-author[submitted]:4")
    next_step(run)
    for step, state in (("record-metrics", "record-metrics"),
                        ("finalize-step-print-phase-breakdown", "print-phase-breakdown"),
                        ("emit-landing", f"emit-landing[{'verified' if in_epic else 'not_orchestrated'}]")):
        with run.step(step):
            run.play("finalize", f"{state}:0.05")
        next_step(run)
    with run.step("archive-plan"):
        run.play("finalize", f"archive-plan[{outcome}]:0.05")
    run.play("finalize", outcome.replace("_", "-"))


# --- the large plan


def execute(run, deliverables):
    """The fifteen tasks of the plan, deliverable by deliverable: one build fails, two tasks ask."""
    run.marks_in_task["TASK-003"] = ("execute.early", 4)
    with run.call("phases.execute"):
        run.play("execute", "worktree-init:0.15")
        for number, tasks in enumerate(deliverables, 1):
            if number == 4:
                ask_beside_a_build(run, *tasks)
            elif number == 7:
                envelope(run, "question_pending", (tasks[0], 3, "asked"))
                quorum(run, "execute.task-question", "Q-043")
                envelope(run, "chain_tail", *tasks)
            else:
                envelope(run, "chain_tail", *tasks)
            if number == 2:
                repair_build(run)
            else:
                close_deliverable(run, 4 + number % 3)
        nothing_left(run)
        leave_execute(run, 26, ("execute.build-running", 17))


def ask_beside_a_build(run, seat, test):
    """A worker starts a long build, asks a question and ends; its build runs on while the question waits for hours."""
    envelope(run, "question_pending", (seat, 4, "asked"))
    run.build_of(run.tasks[-1], 3, 165, 180)

    def waiting():
        run.mark("decision.while-build-runs", 150)
        run.tick(176 * MINUTE)

    ask(run, "execute.task-question", "Q-041", waiting)
    envelope(run, "chain_tail", seat, test)


def repair_build(run):
    """The build of a deliverable fails: the repair is a task of its own, done before the build runs again."""
    git(run, "execute.chain-tail-commit", f"{COMMIT} {KEEP}")
    run.play("execute", "deliverable-build[failed]:5")
    remediate(run, "execute.remediate-build",
              "gather[failures]:0.1 budget-check[budget_left] decide[fix] fix-requested")
    run.play("execute", "allocate-remediation")
    fix = run.allocate("phases.execute", *FAILED_BUILD)
    envelope(run, "remediation_chain_tail", *fix)
    git(run, "execute.remediation-commit", f"{COMMIT} {KEEP}")
    run.play("execute", "route-commit-cause[deliverable] deliverable-build[succeeded]:5 replan-check")


def land(run, handed_back):
    """Ten rounds in seven runs of the landing.

    A round ends with what its checks found: a loop-back or a fix in the branch.
    """
    with landing(run):
        settle(run, first=True)
        checks(run, "ci_failed", lambda _: run.mark("finalize.concurrent-wait", 7),
               ci=27, analysis=19, aster=9, birch=12)
        tasks = round_back(run, "ci", 1)
    execute_again(run, tasks)
    with landing(run):
        settle(run)
        checks(run, "findings_open", lambda waiting: paused(run, waiting), ci=18, analysis=20, aster=14, birch=21)
        tasks = round_back(run, "review", 2)
    # The worker of the third task is lost, and the queue offers the task again.
    execute_again(run, tasks, lambda made: envelope(
            run, "remediation_chain_tail", *made[:2], (made[2], 2, "lost"), *made[2:]))
    with landing(run):
        settle(run)
        checks(run, "findings_open", ci=21, analysis=26, aster=8, birch=11)
        tasks = round_back(run, "review", 3)
    run.marks_in_task[tasks[1]["id"]] = ("loop-back.third", 4)
    execute_again(run, tasks)
    with landing(run):
        base_moved(run)
        settle(run)
        checks(run, "analysis_failed", ci=19, analysis=20, aster=12, birch=24)
        fix_in_the_branch(run)
        settle(run, simplified=True)
        checks(run, "ci_failed", lambda waiting: asleep(run, waiting), ci=28, analysis=18, aster=9, birch=10)
        tasks = round_back(run, "ci", 5, lambda: run.mark("machine.slept", 4))
    execute_again(run, tasks)
    with landing(run):
        settle(run)
        checks(run, "analysis_failed", ci=18, analysis=23, aster=8, birch=9)
        fix_in_the_branch(run)
        settle(run, simplified=True)
        checks(run, "findings_open", lambda waiting: held(run, waiting), ci=20, analysis=19, aster=11, birch=22)
        tasks = round_back(run, "review", 7)
    execute_again(run, tasks, asks="Q-047")
    with landing(run):
        settle(run)
        checks(run, "analysis_failed", lambda _: run.mark("time.unmeasured-running", 6),
               ci=19, analysis=24, aster=7, birch=9)
        fix_in_the_branch(run)
        settle(run, simplified=True)
        checks(run, "all_green", ci=21, analysis=20, aster=8, birch=12)
        dropped_by_the_queue(run)
        if handed_back:
            give_up(run)
            return
        tasks = round_back(run, "ci", 9)
    execute_again(run, tasks)
    with landing(run):
        settle(run)
        checks(run, "all_green", ci=20, analysis=19, aster=9, birch=9)
        reach_the_queue(run)
        merge_queue(run, 19, "merged")
        close(run)


def round_back(run, cause, number, meanwhile=None):
    reason, made = ROUNDS[number]
    if meanwhile:
        meanwhile()
    return send_back(run, cause, f"round {number}: {reason}", made)


def paused(run, waiting):
    run.tick(5 * MINUTE)
    since = run.now
    pause(run, 47, "plan.paused", 31)
    waiting.unseen(since)


def held(run, waiting):
    run.tick(3 * MINUTE)
    since = run.now
    hold(run, 38, "plan.held", 33)
    waiting.unseen(since)


def asleep(run, waiting):
    """The machine sleeps from the evening until the morning. CI failed meanwhile, which the runtime sees then."""
    run.tick(6 * MINUTE)
    since = run.now
    run.sleep(6, 40)
    waiting.unseen(since, 5)


def base_moved(run):
    """The trial merge finds that the base moved: the plan reviews what is left, rebases and resolves one conflict."""
    next_step(run)
    with run.step("finalize-step-sync-baseline"):
        run.play("finalize", "sync-baseline[replan]:0.7")
    with run.call("finalize.replan"):
        run.play("replan", "gather[review] review[rebase_and_reverify_only]:4 integrate-base[conflict]:0.1")
        with run.call("replan.resolve-conflict"):
            run.play("remediation-merge", "gather[failures]:0.3 budget-check[budget_left] decide[fix] "
                                          "apply-fix[fixed]:5 continue[rebased] resolved")
        run.play("replan", "done")
    run.replanned("the base moved", "no task changed; the change was rebased and is checked again")


def dropped_by_the_queue(run):
    """The green change waits for the merge mutex and is queued; the queue drops it, and so does CI after the rebase."""
    def mutex():
        run.mark("merge.mutex", 4.5)
        with run.wait("merge_mutex", run.subject("plan", CONFLICT, CONFLICT), last_change=0):
            run.tick(7 * MINUTE)

    reach_the_queue(run, lease=mutex)
    merge_queue(run, 17, "ejected")
    run.play("finalize", "merge-queue-exit[re_enter]")
    reach_the_queue(run, outcome="rebased")
    checks(run, "ci_failed", state="finalize.merge-evidence-wait", ci=12, analysis=18, aster=9, birch=14)


def give_up(run):
    """The operator declines to merge with a red check: the repairs are used up, and the plan hands its change back."""
    with run.call("finalize.remediate-ci"):
        run.play("remediation-ci", "gather[failures]:0.5 budget-check[budget_left] decide[choice] "
                                   "choose[request_waiver]:3")
        asked = run.now
        with run.within("remediation-ci.waiver-wait", "declined") as visit, run.wait(
                "operator_wait", run.subject("decision", "Q-052")):
            run.tick(41 * MINUTE)
        run.decided("Q-052", visit, asked, "operator")
        run.play("remediation-ci", "exhausted")
    with run.call("finalize.replan"):
        run.play("replan", "gather[review] review[hand_back]:4 hand-back")
    run.replanned("a check stays red on the merged state", "the plan is handed back")
    run.event("fallback")
    run.play("finalize", "hand-back[handed_back]")
    close(run, "handed_back")


def large_plan(machine, handed_back=False):
    """The plan `offline-queue`: more than thirty hours, ten rounds of the landing, and one of two ends."""
    run = Run(PLAN, machine)

    def paused_meanwhile():
        run.mark("plan.paused-with-question", 38)
        run.beside("paused", run.now + 20 * MINUTE, run.now + 50 * MINUTE)
        run.tick(58 * MINUTE)

    init(run, 2)
    refine(run, "Q-033", 14)
    outline(run, "Q-036", paused_meanwhile, reworked=True)
    execute(run, plan_tasks(run))
    check_sanity(run)
    land(run, handed_back)
    run.state("handed_back" if handed_back else "completed")
    return run
