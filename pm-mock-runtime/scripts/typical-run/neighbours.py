#
# Copyright © 2026-present Oliver Wolff
#
# SPDX-License-Identifier: LicenseRef-Proprietary
#
# All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
# No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
# the root of this repository.
#
"""The plans beside the large one, told with the same pieces. They share its machine and wait for its build slot."""
import story
from simulation import MINUTE, Machine, Run
from texts import CACHE, CONFLICT, PULL_REQUEST, PULLS, SMALL, SYNC

HOUR = 60 * MINUTE
FIRST = -11 * HOUR


def work_through(run, deliverables, sweep, lane=""):
    """The first run of `execute` where nothing goes wrong, and the sanity check behind it."""
    with run.call(f"phases.execute{lane}"):
        run.play("execute", "worktree-init:0.1")
        for tasks in deliverables:
            story.envelope(run, "chain_tail", *tasks)
            story.close_deliverable(run, 5)
        story.nothing_left(run)
        story.leave_execute(run, sweep)
    story.check_sanity(run, lane)


def land(run, queue, **answers):
    """A landing that needs one round."""
    with story.landing(run):
        story.settle(run, first=True)
        story.checks(run, "all_green", **answers)
        story.reach_the_queue(run)
        story.merge_queue(run, queue, "merged")
        story.close(run)
    run.state("completed")


def seat_cache(machine):
    """The first plan of the epic: it has landed before the large one starts."""
    run = Run(CACHE, machine, FIRST, seed=44, pace=0.7)
    story.init(run, 4)
    story.refine(run)
    story.outline(run, "Q-022", 70)
    work_through(run, story.plan_tasks(run), 15)
    land(run, 14, ci=14, analysis=22, aster=8, birch=11)
    return run


def conflict_rules(machine, mutex):
    """Asks over the night and lands right before the large plan, which waits for it: `mutex` is that wait.

    The runtime's own steps end between two seconds here, as they do on a real machine: figures in seconds then have
    decimals, and a client that expects whole ones fails.
    """
    run = Run(CONFLICT, machine, 50 * MINUTE, seed=45, pace=0.8, own_steps=(0.582, 1.418))
    story.init(run, 3)
    story.refine(run, "Q-037", 22)
    story.outline(run, "Q-038", 85)
    work_through(run, story.plan_tasks(run), 20)
    with story.landing(run):
        story.settle(run, first=True)
        story.checks(run, "findings_open", ci=17, analysis=19, aster=8, birch=16)
        tasks = story.send_back(run, "review", "round 1: 2 comments of the reviewers", [
            (1, "Refuse a confirmed booking with its reason", 12), (2, "Test the reason in two languages", 8)])

    def over_the_night(made):
        story.envelope(run, "question_pending", (made[0], 4, "asked"))
        story.ask(run, "execute.task-question", "Q-045", lambda: run.until(mutex[0] - 95 * MINUTE))
        story.envelope(run, "remediation_chain_tail", *made)

    def slow_server():
        """The provider asks to come back later; the merge is prepared again when the time is over."""
        with run.wait("server_retry"):
            run.until(mutex[1] - 2)

    story.execute_again(run, tasks, over_the_night)
    with story.landing(run):
        story.settle(run)
        story.checks(run, "all_green", lambda waiting: waiting.ci_until(mutex[0] - 7 * MINUTE),
                     ci=15, analysis=19, aster=8, birch=9)
        story.reach_the_queue(run, sync=slow_server)
        story.merge_queue(run, 12, "merged")
        story.close(run)
    run.state("completed")
    return run


def sync_status_view(machine, landed):
    """Finds out half way that it needs what `conflict-rules` builds, and waits for hours until that has landed."""
    run = Run(SYNC, machine, 265 * MINUTE, seed=46, pace=0.8)
    story.init(run, 2)
    story.refine(run)
    story.outline(run, "Q-042", 95)
    first, *others = story.plan_tasks(run)
    with run.call("phases.execute"):
        run.play("execute", "worktree-init:0.1")
        story.envelope(run, "chain_tail", *first)
        story.close_deliverable(run, 5)
        story.envelope(run, "infeasible_pending", (others[0][0], 5, "infeasible"))
        with run.call("execute.replan"):
            run.play("replan", "gather[review] review[wait_for_prerequisite]:4")
            with run.within("replan.await-prerequisite", "landed"), run.wait(
                    "prerequisite", run.subject("plan", CONFLICT, CONFLICT)):
                run.until(landed)
            run.play("replan", "integrate-base[rebased]:0.1 done")
        run.replanned("a task needs what another plan builds", "the plan waited until that plan had landed")
        for tasks in others:
            story.envelope(run, "chain_tail", *tasks)
            story.close_deliverable(run, 5)
        story.nothing_left(run)
        story.leave_execute(run, 20)
    story.check_sanity(run)
    land(run, 15, ci=16, analysis=21, aster=9, birch=12)
    return run


def ticket_text(machine):
    """A small plan of no epic, in the light lane. It waits for a reviewer longer than its models work."""
    run = Run(SMALL, machine, 28 * HOUR + 20 * MINUTE, seed=47, pace=0.4)
    lane = "-light"
    story.init(run, 2, "light")
    with run.call(f"phases.outline{lane}"):
        run.play("outline", "light[accepted]:8 light-gate[pass] gate[pass]")
    run.event("outline")
    story.route(run, lane)
    (task,), = story.plan_tasks(run, lane)
    with run.call(f"phases.execute{lane}"):
        run.play("execute", "worktree-init:0.1")
        story.envelope(run, "question_pending", (task, 5, "asked"))
        story.ask(run, "execute.task-question", "Q-054", 8)
        story.envelope(run, "chain_tail", task)
        story.close_deliverable(run, 4)
        story.nothing_left(run)
        story.leave_execute(run, 9)
    story.check_sanity(run, lane)
    number = PULLS[SMALL]
    with story.landing(run, lane):
        story.settle(run, first=True, audits=False)
        story.checks(run, "bot_refused_awaitable", ci=12, analysis=18, aster=7, birch=2)
        with run.within("finalize.review-window-wait", "succeeded"), run.wait(
                "review_bot_window", run.subject("review", PULL_REQUEST.format(number), "reviewer Birch")):
            run.tick(44 * MINUTE)
        run.play("finalize", "review-retrigger[triggered]")
        story.checks(run, "all_green", birch=11)
        story.reach_the_queue(run)
        story.merge_queue(run, 23, "merged")
        story.close(run, in_epic=False)
    run.state("completed")
    return run


def every_plan(handed_back=False):
    """The plans of the scenario on one machine, with one of the two ends of the large plan, which comes first."""
    machine = Machine()
    large = story.large_plan(machine, handed_back)
    mutex = next((wait["start"], wait["end"]) for wait in large.waits if wait["reason"] == "merge_mutex")
    first, second = seat_cache(machine), conflict_rules(machine, mutex)
    return [large, first, second, sync_status_view(machine, second.now), ticket_text(machine)]
