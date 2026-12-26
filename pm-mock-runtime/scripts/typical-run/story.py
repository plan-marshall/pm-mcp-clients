#
# Copyright © 2026-present Oliver Wolff
#
# SPDX-License-Identifier: LicenseRef-Proprietary
#
# All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
# No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
# the root of this repository.
#
"""The invented work of the scenario `typical-run`: the epic `offline-bookings` and the story of each of its plans."""
from simulation import Run

MINUTE = 60
PULL_REQUEST = "https://github.com/example/ferry-booking/pull/{}"

# The eight deliverables of the large plan, each with its title and its tasks of the plan: (role, title, minutes).
DELIVERABLES = [
    ("Store a booking on the device", [
        ("implement", "Add the table of waiting bookings", 9), ("module-tester", "Test the table with a full device", 7)]),
    ("Send waiting bookings when the line is back", [
        ("implement", "Send the waiting bookings in their order", 12), ("module-tester", "Test a line that drops twice", 9)]),
    ("Show that a booking is waiting", [
        ("implement", "Mark a waiting booking in the list", 8), ("implement", "Say on the ticket that it is not confirmed", 6)]),
    ("Refuse a sailing that is full", [
        ("implement", "Give the seat back when the sailing is full", 10), ("module-tester", "Test two devices and one seat", 9)]),
    ("Keep payments out of the waiting list", [
        ("implement", "Hold the payment until the booking is confirmed", 11)]),
    ("Expire what waits too long", [
        ("implement", "Expire a waiting booking at departure", 7), ("module-tester", "Test the expiry over midnight", 6)]),
    ("Report the waiting bookings to the harbour", [
        ("implement", "Send the harbour the number of waiting bookings", 8), ("module-tester", "Test the harbour's report", 6)]),
    ("Describe the offline mode", [
        ("document", "Write the page for travellers", 7), ("document", "Write the page for the harbour", 5)]),
]

# The nine loop-backs of the landing: what sent the plan back, why, and the tasks it made (deliverable, role, title, min).
LOOP_BACKS = [
    ("ci", "2 checks failed: the Android build, the test of the ferry list", [
        (1, "implement", "Raise the schema version for Android", 6), (3, "implement", "Sort waiting bookings after confirmed ones", 5),
        (3, "module-tester", "Test the order of the ferry list", 5)]),
    ("review", "4 comments of the reviewers", [
        (2, "implement", "Stop sending after the third refusal", 7), (2, "module-tester", "Test three refusals", 5),
        (4, "implement", "Name the sailing in the refusal", 4), (8, "document", "Say what happens to a refused booking", 3)]),
    ("analysis", "3 findings of the analysis", [
        (1, "implement", "Close the statement in every path", 4), (5, "implement", "Split the method that holds the payment", 6),
        (5, "module-tester", "Cover the payment that times out", 6)]),
    ("review", "5 comments of the reviewers", [
        (2, "implement", "Send in one transaction", 8), (2, "module-tester", "Test a crash between two bookings", 7),
        (6, "implement", "Take the time zone of the harbour", 5), (6, "module-tester", "Test the change to summer time", 5),
        (7, "implement", "Leave out names in the harbour's report", 4)]),
    ("ci", "1 check failed: the end-to-end test of the ticket", [
        (3, "implement", "Wait for the ticket before it is read", 5), (3, "module-tester", "Test the ticket on a slow device", 6),
        (3, "document", "Correct the picture of the ticket", 3)]),
    ("analysis", "2 findings of the analysis", [
        (4, "implement", "Compare the seats without a lock", 6), (4, "module-tester", "Cover the seat that is given back twice", 6),
        (7, "implement", "Remove the unused harbour code", 3)]),
    ("review", "3 comments of the reviewers", [
        (5, "implement", "Say why a payment is held", 5), (5, "module-tester", "Test the text of a held payment", 4),
        (8, "document", "Link the page of the payments", 3)]),
    ("analysis", "coverage of new code below the limit", [
        (6, "module-tester", "Cover the expiry of a cancelled sailing", 6), (7, "module-tester", "Cover a harbour that does not answer", 6),
        (1, "module-tester", "Cover the full device", 5)]),
    ("queue", "the merge queue dropped the change: 1 check failed on the merged state", [
        (4, "implement", "Take the new seat map into account", 7), (4, "module-tester", "Test the new seat map", 6),
        (1, "implement", "Follow the renamed column", 4)]),
]


def commit(run, call, push=False):
    with run.state(call):
        run.auto("git.inspect-worktree", "git.detect-artifacts", "git.resolve-message")
        if not push:
            run.model("git.compose-message", "commit-message", 0.5, model="haiku-5.5")
            run.auto("git.stage-and-commit", seconds=3)
        run.auto("git.evaluate-push-policy")
        if push:
            run.auto("git.verify-freshness", "git.check-branch-parity")
            run.auto("git.execute-push", seconds=7)
        run.auto("git.done")


def ask(run, call, question, minutes, marks=(), paused=None):
    """A question that goes to the operator, because its kind is declared `ask`; `minutes` is how long it waited.

    The operator may have paused the plan meanwhile: `paused` holds after how many minutes, and for how many.
    """
    with run.state(call, "answered"):
        run.auto("adjudicate.check", "adjudicate.escalated", "decision.open", "decision.announce")
        with run.state("decision.answer", "complete"):
            for name, after in marks:
                run.mark(name, after * MINUTE)
            with run.wait("operator_wait", run.subject("decision", question)):
                if paused:
                    run.open_wait("paused", paused[1], after=paused[0])
                run.tick(minutes * MINUTE)
        run.auto("decision.record", "decision.closed")


def quorum(run, call):
    """A question three roles decided without the operator."""
    with run.state(call, "answered"):
        run.auto("adjudicate.check")
        run.model("adjudicate.vote", "quorum", 2, model="opus-5.6")
        run.auto("adjudicate.decide", "adjudicate.decided", "decision.open", "decision.closed")


def route(run):
    """Between two phases: the variant of asking lets the plan go on, the router calls the next phase."""
    with run.state("phases.ask", "continue"):
        run.auto("ask-key-points.pass", "ask-key-points.done")
    run.auto("phases.route")


def tasks_of(run, root, origin, made):
    """Allocates tasks: they stand in the envelope of the run that will do them."""
    first = sum(len(tasks) for _, tasks in run.allocated) + 1
    tasks = [{"id": f"TASK-{first + i:03d}", "node": f"{root}/execute.envelope-ready", "role": role, "title": title,
              "deliverable": f"D{deliverable}", "origin": origin, "minutes": minutes}
             for i, (deliverable, role, title, minutes) in enumerate(made)]
    run.allocate(tasks)
    return tasks


def work(run, tasks, marks=None):
    with run.state("execute.envelope-ready", "submitted"):
        for task in tasks:
            if marks and task["id"] in marks:
                run.mark(marks[task["id"]], 4 * MINUTE)
            facts = {"task_id": task["id"], "title": task["title"], "deliverable": task["deliverable"], "origin": task["origin"]}
            attempt = task.get("attempt", 1)
            if task["id"] == "TASK-024":
                run.task(task["role"], 3, attempts=attempt, lost=True, **facts)
                attempt += 1
            run.task(task["role"], task["minutes"], attempts=attempt, **facts)


def build(run, state, minutes, budget, outcome="succeeded", mark=None, **facts):
    with run.state(state, outcome):
        if mark:
            run.mark(mark[0], mark[1] * MINUTE)
        run.job(state.partition(".")[2], minutes, budget, "success" if outcome == "succeeded" else "failure", **facts)


def sanity(run, call="sanity.check", question=None):
    with run.state(call, "passed"):
        build(run, "sanity.run", 3, 15)
        if question:
            with run.state("sanity.question", "keep"), run.wait("operator_wait", run.subject("decision", question)):
                run.tick(6 * MINUTE)
            run.auto("sanity.apply")
        run.auto("sanity.passed")


def remediate(run, call, name, cause, outcome="fix_requested"):
    """One call of a remediation unit; the shared states carry the name of the unit's class."""
    prefix = f"remediation-{name}"
    with run.state(call, outcome):
        if name in ("review", "qgate", "build"):
            run.auto(f"{prefix}.gather", seconds=4)
        else:
            with run.state(f"{prefix}.gather", "gathered"):
                run.job("gather", 0.5, 10, reason="git")
        if name in ("ci", "analysis", "review"):
            run.model(f"{prefix}.screen", "screen", 1, model="haiku-5.5")
        if name == "review":
            run.model(f"{prefix}.triage", "triage", 4, model="opus-5.6")
        run.auto(f"{prefix}.budget-check", f"{prefix}.decide")
        if outcome == "waived":
            return
        run.auto(f"{prefix}.exhausted" if outcome == "exhausted" else f"{prefix}.fix-requested")


def step(run, name=None):
    run.auto("finalize.next-step")
    if name:
        run.step(name)


def concurrent_wait(run, number, ci, reviews, analysis, outcome, mark=None, before=None):
    """CI, the analysis and two reviewers at once; the step ends when the last of them has answered."""
    link = PULL_REQUEST.format(number)
    with run.state("finalize.concurrent-wait", outcome):
        last_answer = run.now + max(ci, analysis, *reviews) * MINUTE
        for reason, kind, title, minutes, expected in (
                ("ci", "checks", f"CI of #{number}", ci, 15), ("ci", "analysis", f"analysis of #{number}", analysis, 20),
                ("review_bot_window", "review", "reviewer Aster", reviews[0], 10),
                ("review_bot_window", "review", "reviewer Birch", reviews[1], 10)):
            run.open_wait(reason, minutes, run.subject(kind, link, title), expected * MINUTE, minutes * 0.4 * MINUTE)
        if mark:
            run.mark(mark[0], mark[1] * MINUTE)
        if before:
            before(run)
        run.tick(max(0, last_answer - run.now))


def finalize_until_waits(run, round_number):
    """From the entry of `finalize` to the pushed change; the first round reviews the whole change and opens the request."""
    if round_number > 1:
        commit(run, "finalize.settle-commit")
    step(run)
    build(run, "finalize.sync-baseline", 0.7, 10, reason="git")
    step(run, "finalize-step-sync-baseline")
    if round_number == 1:
        run.model("finalize.simplify", "simplify", 7)
        run.model("finalize.simplify-apply", "implement", 4)
        step(run, "finalize-step-simplify")
        run.model("finalize.security-audit", "security", 9, model="opus-5.6")
        step(run, "finalize-step-security-audit")
    run.model("finalize.self-review", "review", 10 if round_number == 1 else 3, model="opus-5.6")
    if round_number in (1, 4):
        run.model("finalize.self-review-code", "review", 6, model="gpt-5.3", harness="codex")
        remediate(run, "finalize.remediate-self-review", "review", "2 findings of the second reading")
    step(run, "pre-submission-self-review")
    build(run, "finalize.pre-push-quality-gate", 11 if round_number == 1 else 8, 30)
    step(run, "pre-push-quality-gate")
    commit(run, "finalize.push-barrier", push=True)
    step(run, "push")
    if round_number == 1:
        run.model("finalize.create-pr", "document", 2)
        build(run, "finalize.open-pr", 0.3, 5, reason="git")
        step(run, "create-pr")


def merge(run, number, waits_for_lease, in_queue, dropped, marks=None):
    """The merge path from the gate to the queue's answer."""
    run.auto("finalize.merge-gate")
    sanity(run, "finalize.sanity-recheck")
    with run.state("finalize.merge-lease", "acquired"):
        for name, after in (marks or {}).items():
            run.mark(name, after * MINUTE)
        with run.wait("merge_mutex", run.subject("plan", "conflict-rules", "conflict-rules"), last_change=0):
            run.tick(waits_for_lease * MINUTE)
    run.auto("finalize.merge-sync", seconds=5)
    with run.state("finalize.merge-evidence-wait", "green"):
        link = PULL_REQUEST.format(number)
        with run.wait("ci", run.subject("checks", link, f"CI of #{number}"), 15 * MINUTE):
            run.tick(12 * MINUTE)
    run.auto("finalize.merge-barrier", "finalize.merge-dispatch")
    with run.state("finalize.merge-queue-wait", "dropped" if dropped else "merged"):
        with run.wait("merge_queue", run.subject("queue", link, f"merge queue, #{number}"), 20 * MINUTE):
            run.tick(in_queue * MINUTE)
    if dropped:
        run.auto("finalize.merge-queue-exit")
    else:
        step(run, "branch-cleanup")


def after_the_merge(run):
    run.auto("finalize.lessons-capture")
    run.model("finalize.lessons-author", "document", 4)
    step(run, "lessons-capture")
    run.auto("finalize.plan-retrospective", "finalize.record-metrics", "finalize.print-phase-breakdown", seconds=3)
    run.auto("finalize.emit-landing", "finalize.archive-plan", "finalize.merged")


def until_clock(run, hour, minute):
    """Minutes from now to the next time the clock shows this, in the hours of the simulated machine."""
    from simulation import START, datetime
    now = START + datetime.timedelta(seconds=run.now)
    then = now.replace(hour=hour, minute=minute, second=0)
    return ((then - now).total_seconds() % 86400) / 60


def execute_first_run(run):
    """The tasks of the plan, deliverable by deliverable."""
    run.auto("execute.worktree-init", seconds=9)
    made = [(number, *task) for number, (_, tasks) in enumerate(DELIVERABLES, 1) for task in tasks]
    tasks = tasks_of(run, "phases.execute", "plan", made)
    for number in range(1, len(DELIVERABLES) + 1):
        mine = [task for task in tasks if task["deliverable"] == f"D{number}"]
        work(run, mine, {"TASK-003": "execute.early"})
        commit(run, "execute.chain-tail-commit")
        if number == 5:
            # The build of the native packages waits for the machine, then runs long; the question is asked meanwhile.
            run.job_beside("execute.deliverable-build", "native packages", 72, 120, wait_slot=108)
            ask(run, "execute.task-question", "Q-041", 186, [("decision.while-build-runs", 152)])
        elif number == 2:
            build(run, "execute.deliverable-build", 5, 20, "red")
            run.auto("execute.route-build-cause")
            remediate(run, "execute.remediate-build", "build", "1 test failed")
            work(run, [{"id": "TASK-004", "role": "implement", "minutes": 4, "title": "Test a line that drops twice",
                        "deliverable": "D2", "origin": "plan", "attempt": 2}])
            build(run, "execute.deliverable-build", 5, 20)
        else:
            build(run, "execute.deliverable-build", 4 + number % 3, 20)
        run.auto("execute.replan-check")
        if number == 3:
            with run.state("execute.replan", "reentered"):
                run.auto("replan.gather")
                run.model("replan.review", "planner", 4, model="opus-5.6")
                run.auto("replan.apply", "replan.integrate-base", "replan.reentered")
        if number == 7:
            quorum(run, "execute.task-question")
    build(run, "execute.verify-sweep", 26, 45, mark=("execute.build-running", 17))
    run.auto("execute.exit-barrier")


def loop_back(run, round_number):
    """`execute` again, with the tasks the landing made."""
    cause, reason, made = LOOP_BACKS[round_number - 1]
    route(run)
    with run.state("phases.execute-reentry", "exit"):
        run.auto("execute.worktree-init", seconds=4)
        tasks = tasks_of(run, "phases.execute-reentry", f"loop-back {round_number}: {reason}", made)
        work(run, tasks, {tasks[1]["id"]: "loop-back.third"} if round_number == 3 else None)
        commit(run, "execute.chain-tail-commit")
        build(run, "execute.deliverable-build", 4, 20)
        run.auto("execute.replan-check")
        build(run, "execute.verify-sweep", 6, 45)
        run.auto("execute.exit-barrier")
    route(run)
    with run.state("phases.sanity-check", "passed"):
        sanity(run, question="Q-046" if round_number == 6 else None)
    route(run)


def request_fix(run, cause, reason):
    name = {"ci": "ci", "queue": "ci", "review": "review", "analysis": "analysis"}[cause]
    remediate(run, f"finalize.remediate-{name}", name, reason)
    run.auto("finalize.allocate-remediation", "finalize.reenter-execute")


def interruption(round_number):
    """What stops the machine or the plan while the round waits for its checks."""
    def paused(run):
        run.tick(5 * MINUTE)
        run.mark("plan.paused", 31 * MINUTE)
        run.open_wait("paused", 47)
        run.tick(47 * MINUTE)

    def asleep(run):
        run.tick(6 * MINUTE)
        minutes = until_clock(run, 6, 40)
        run.open_wait("asleep", minutes)
        run.tick(minutes * MINUTE)
        # The checks ended while the machine slept; the analysis had expired and is asked for again.
        run.mark("machine.slept", 4 * MINUTE)
        with run.wait("ci", run.subject("analysis", PULL_REQUEST.format(412), "analysis of #412"), 20 * MINUTE, 2 * MINUTE):
            run.tick(9 * MINUTE)

    def held(run):
        run.tick(3 * MINUTE)
        hold = {"id": "H-0007", "kind": "integrity_hold", "node": "/".join(run.path), "start": run.now, "tried": 1}
        run.mark("plan.held", 33 * MINUTE)
        with run.wait("integrity_hold", run.subject("hold", "H-0007")):
            run.tick(38 * MINUTE)
        run.holds.append(hold | {"end": run.now})

    return {2: paused, 5: asleep, 7: held}.get(round_number)


def large_plan(handed_back=False):
    """The plan `offline-queue`: thirty hours, ten rounds of the landing, and one of two ends."""
    run = Run("offline-queue")
    with run.state("phases.init", "deep"):
        run.auto("init.classify")
        with run.state("init.options", "confirm"), run.wait("operator_wait", run.subject("decision", "Q-031")):
            run.tick(2 * MINUTE)
        run.auto("init.ready")
    route(run)
    with run.state("phases.refine", "ready"):
        run.model("refine.analyze", "analyst", 6, model="opus-5.6")
        ask(run, "refine.awaiting_answers", "Q-033", 14)
        run.model("refine.builder-check", "builder", 3)
        run.model("refine.qgate", "review", 2, model="opus-5.6")
        run.auto("refine.ready")
    route(run)
    with run.state("phases.outline", "passed"):
        run.model("outline.deep", "planner", 16, model="opus-5.6")
        run.model("outline.qgate", "review", 5, model="opus-5.6")
        remediate(run, "outline.remediate-qgate", "qgate", "1 finding blocks")
        run.model("outline.deep", "planner", 6, model="opus-5.6")
        run.model("outline.qgate", "review", 4, model="opus-5.6")
        run.auto("outline.gate")
        ask(run, "outline.review", "Q-036", 58, [("plan.paused-with-question", 38)], paused=(20, 30))
        run.auto("outline.route-review")
    route(run)
    with run.state("phases.plan", "ready"):
        run.auto("plan.derive-tasks", seconds=3)
        with run.state("plan.order-tasks"):
            run.auto("method-test-first.order", "method-test-first.done")
        run.model("plan.describe-tasks", "planner", 7, model="opus-5.6")
        run.model("plan.qgate", "review", 3, model="opus-5.6")
    route(run)
    with run.state("phases.execute", "exit"):
        execute_first_run(run)
    route(run)
    with run.state("phases.sanity-check", "passed"):
        sanity(run)
    route(run)
    number = 412
    rounds = [(27, (9, 12), 19), (18, (14, 21), 20), (21, (8, 11), 26), (19, (12, 24), 20), (28, (9, 10), 18),
              (18, (8, 9), 23), (20, (11, 22), 19), (19, (7, 9), 24), (21, (8, 12), 20), (20, (9, 9), 19)]
    marks = {1: ("finalize.concurrent-wait", 7), 8: ("time.unmeasured-running", 6)}
    for round_number, (ci, reviews, analysis) in enumerate(rounds, 1):
        cause, reason, _ = LOOP_BACKS[round_number - 1] if round_number <= len(LOOP_BACKS) else ("merged", "", [])
        given_up = handed_back and cause == "queue"
        with run.state("phases.finalize", "handed_back" if given_up else {"merged": "merged"}.get(cause, "reenter_execute")):
            finalize_until_waits(run, round_number)
            concurrent_wait(run, number, ci, reviews, analysis, {"ci": "ci_failed", "queue": "green"}.get(cause, "findings")
                            if cause != "merged" else "green", marks.get(round_number), interruption(round_number))
            if cause == "queue":
                merge(run, number, 44, 17, True, {"merge.mutex": 29})
                if given_up:
                    hand_back(run)
                    break
                request_fix(run, cause, reason)
            elif cause == "merged":
                step(run, "automatic-review")
                merge(run, number, 3, 19, False)
                after_the_merge(run)
            else:
                request_fix(run, cause, reason)
        if cause != "merged":
            loop_back(run, round_number)
    run.auto("handed_back" if handed_back else "completed", seconds=0)
    return run


def hand_back(run):
    """The budget of the repairs is spent; the operator takes the change over."""
    with run.state("finalize.remediate-ci", "exhausted"):
        with run.state("remediation-ci.gather", "gathered"):
            run.job("gather", 0.5, 10, reason="git")
        run.model("remediation-ci.screen", "screen", 1, model="haiku-5.5")
        run.auto("remediation-ci.budget-check", "remediation-ci.decide")
        with run.state("remediation-ci.waiver-wait", "refused"):
            with run.wait("operator_wait", run.subject("decision", "Q-052")):
                run.tick(41 * MINUTE)
        run.auto("remediation-ci.exhausted")
    run.auto("finalize.hand-back", "finalize.record-metrics", "finalize.print-phase-breakdown", "finalize.emit-landing",
             "finalize.archive-plan", "finalize.handed-back")


def neighbour(plan_id, start, segments, seed, night=(0, 0)):
    """A plan beside the large one, told by its phases and longest steps: (phase, [(step, reason, minutes, subject)]).

    The machine is the same one, so what a step does over the night takes the night longer.
    """
    run = Run(plan_id, start, seed)

    def advance(minutes):
        seconds = int(minutes * MINUTE)
        if run.now < night[0] < run.now + seconds:
            asleep = run.open_wait("asleep", 0)
            asleep |= {"start": night[0], "end": night[1]}
            seconds += night[1] - night[0]
        run.tick(seconds)

    for phase, steps in segments:
        with run.state(f"phases.{phase}"):
            for name, reason, minutes, subject in steps:
                with run.state(name):
                    if reason == "model_job":
                        pieces = max(1, round(minutes / 24))
                        for _ in range(pieces):
                            task = run.task(subject, 0.3)
                            task_wait = run.waits[-1]
                            advance(minutes / pieces)
                            task["end"] = task_wait["end"] = run.now
                            task["tokens"] = int(minutes / pieces * 6900)
                    elif reason == "build":
                        run.job(name.partition(".")[2], minutes, 45)
                    else:
                        with run.wait(reason, subject and run.subject(*subject), 15 * MINUTE if reason == "ci" else None):
                            advance(minutes)
    run.auto("completed", seconds=0)
    return run


def small_plan(end):
    """A plan of one task beside the epic: most of its time it waits for what stands outside the machine."""
    link = PULL_REQUEST.format(421)
    steps = [
        ("init", [("init.options", "operator_wait", 1, ("decision", "Q-048"))]),
        ("refine", [("refine.analyze", "model_job", 3, "analyst")]),
        ("outline", [("outline.deep", "model_job", 5, "planner"), ("outline.review", "operator_wait", 6, ("decision", "Q-049"))]),
        ("plan", [("plan.describe-tasks", "model_job", 3, "planner")]),
        ("execute", [("execute.envelope-ready", "model_job", 9, "implement"), ("execute.verify-sweep", "build", 6, None)]),
        ("sanity-check", [("sanity.check", "build", 3, None)]),
        ("finalize", [("finalize.concurrent-wait", "ci", 31, ("checks", link, "CI of #421")),
                      ("finalize.review-window-wait", "review_bot_window", 44, ("review", link, "reviewer Birch")),
                      ("finalize.merge-queue-wait", "merge_queue", 23, ("queue", link, "merge queue, #421"))])]
    minutes = sum(minutes for _, inside in steps for _, _, minutes, _ in inside)
    return neighbour("ticket-text", end - minutes * MINUTE, steps, 17)


def neighbours(mutex, night):
    """The other plans of the epic. `conflict-rules` holds the merge mutex while the large plan waits for it."""
    pull = PULL_REQUEST.format
    seat_cache = neighbour("seat-cache", -11 * 3600, [
        ("init", [("init.options", "operator_wait", 4, ("decision", "Q-020"))]),
        ("refine", [("refine.analyze", "model_job", 6, "analyst")]),
        ("outline", [("outline.deep", "model_job", 14, "planner"), ("outline.review", "operator_wait", 31, ("decision", "Q-022"))]),
        ("plan", [("plan.describe-tasks", "model_job", 6, "planner")]),
        ("execute", [("execute.envelope-ready", "model_job", 74, "implement"), ("execute.verify-sweep", "build", 22, None)]),
        ("sanity-check", [("sanity.check", "build", 3, None)]),
        ("finalize", [("finalize.concurrent-wait", "ci", 34, ("checks", pull(398), "CI of #398")),
                      ("finalize.merge-queue-wait", "merge_queue", 18, ("queue", pull(398), "merge queue, #398"))]),
    ], 7)

    def conflict_rules(fitted):
        return neighbour("conflict-rules", 50 * MINUTE, [
            ("init", [("init.options", "operator_wait", 3, ("decision", "Q-034"))]),
            ("refine", [("refine.analyze", "model_job", 8, "analyst"),
                        ("refine.awaiting_answers", "operator_wait", 22, ("decision", "Q-035"))]),
            ("outline", [("outline.deep", "model_job", 19, "planner"),
                         ("outline.review", "operator_wait", 47, ("decision", "Q-037"))]),
            ("plan", [("plan.describe-tasks", "model_job", 9, "planner")]),
            ("execute", [("execute.envelope-ready", "model_job", 310, "implement"), ("execute.verify-sweep", "build", 31, None),
                         ("execute.task-question", "operator_wait", 505, ("decision", "Q-043")),
                         ("execute.envelope-ready", "model_job", fitted, "implement"),
                         ("execute.verify-sweep", "build", 29, None)]),
            ("sanity-check", [("sanity.check", "build", 3, None)]),
            ("finalize", [("finalize.concurrent-wait", "ci", 26, ("checks", pull(409), "CI of #409")),
                          ("finalize.merge-queue-wait", "merge_queue", (mutex[1] - mutex[0]) / MINUTE + 6,
                           ("queue", pull(409), "merge queue, #409"))])], 11, night)
    # Its last tasks are fitted, so that it is in the merge queue exactly while the large plan waits for the mutex.
    short = conflict_rules(60)
    conflict = conflict_rules(60 + (mutex[1] - short.now) / MINUTE)
    sync_view = neighbour("sync-status-view", 4 * 3600 + 25 * MINUTE, [
        ("init", [("init.options", "operator_wait", 2, ("decision", "Q-039"))]),
        ("refine", [("refine.analyze", "model_job", 5, "analyst")]),
        ("outline", [("outline.deep", "model_job", 12, "planner"), ("outline.review", "operator_wait", 95, ("decision", "Q-040"))]),
        ("plan", [("plan.describe-tasks", "model_job", 5, "planner")]),
        ("execute", [("execute.envelope-ready", "model_job", 360, "implement"),
                     ("execute.task-question", "operator_wait", 245, ("decision", "Q-044")),
                     ("execute.envelope-ready", "model_job", 700, "implement")]),
    ], 13, night)
    return [seat_cache, conflict, sync_view]
