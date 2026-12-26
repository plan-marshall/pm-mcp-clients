#!/usr/bin/env python3
#
# Copyright © 2026-present Oliver Wolff
#
# SPDX-License-Identifier: LicenseRef-Proprietary
#
# All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
# No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
# the root of this repository.
#
"""Writes the mock scenario `typical-run`: the answers about one simulated plan run, cut at the instants a design needs.

    python3 pm-mock-runtime/scripts/typical-run/typical_run.py            # rewrites the scenario of the module
    python3 pm-mock-runtime/scripts/typical-run/typical_run.py --out FILE # writes it elsewhere

Change the story (`story.py`) or the answers (here and in `simulation.py`), never the JSON file.
"""
import argparse
import json
import pathlib

import story
from simulation import GROUP_OF, UNRECORDED, Cut, _covered, instant, phase_name

SCENARIO = pathlib.Path(__file__).resolve().parents[2] / "src/main/resources/scenarios/typical-run.json"
PROJECT, EPIC, PLAN = "ferry-booking", "offline-bookings", "offline-queue"
# A small plan of the project that belongs to no epic.
SMALL = "ticket-text"
EPIC_TITLE = "Bookings without a connection"
TITLES = {PLAN: "Bookings survive a lost connection", "conflict-rules": "Two devices, one seat",
          "sync-status-view": "See what is not sent yet", "seat-cache": "Keep the seat map on the device",
          "offline-docs": "Handbook of the offline mode", SMALL: "Name the harbour on the ticket"}
PULLS = {PLAN: 412, "conflict-rules": 409, "sync-status-view": 415, "seat-cache": 398, SMALL: 421}
EPIC_START = -11 * 3600
QUESTIONS = {
    "Q-036": ("Is the outline of “Bookings survive a lost connection” right?", "Outline",
              [("Accept it", "The plan goes on"), ("Rework it", "The outline is written again with your note")], "1"),
    "Q-041": ("Which booking wins when two devices took the last seat?", "Seat conflict",
              [("The first one the harbour received", "Fair by the harbour's clock; a traveller may lose a seat already shown"),
               ("The first one a traveller made", "Follows the traveller; needs the clocks of the devices to agree"),
               ("Ask the harbour each time", "Always right; a booking then waits for a person")], "1"),
    "Q-037": ("Is the outline of “Two devices, one seat” right?", "Outline",
              [("Accept it", "The plan goes on"), ("Rework it", "The outline is written again with your note")], "1"),
    "Q-040": ("Is the outline of “See what is not sent yet” right?", "Outline",
              [("Accept it", "The plan goes on"), ("Rework it", "The outline is written again with your note")], "1"),
    "Q-043": ("May the harbour refuse a booking that was confirmed offline?", "Refusal",
              [("Yes, with a reason", "The traveller is told why"), ("No", "The sailing can be overbooked by one seat")], "1"),
    "Q-044": ("Where does the list of unsent bookings stand?", "Place of the list",
              [("On the start page", "Seen at once"), ("Below the tickets", "Quieter, found later")], "1"),
}
# The states of the scenario: what is cut, what it is called, and what one looks at in it.
STATES = {
    "execute.early": "The third task of the plan runs",
    "execute.build-running": "A local build runs, 17 of 45 minutes",
    "decision.while-build-runs": "A question waits for hours while a build of the same plan runs",
    "finalize.concurrent-wait": "CI, the analysis and two reviewers are open at once",
    "plan.paused": "Paused by the operator while the checks ran",
    "plan.paused-with-question": "Paused by the operator, and a question of the plan is open",
    "loop-back.third": "In execute again, sent back for the third time",
    "machine.slept": "The machine slept over night and woke four minutes ago",
    "plan.held": "Held: a file of the plan's store was changed outside the runtime",
    "merge.mutex": "Waits for the merge mutex that another plan holds",
    "ended.merged": "Ended after nine loop-backs, merged",
    "ended.handed-back": "Ended: the budget of the repairs is spent and the operator took the change over",
    "time.unmeasured": "The merged plan and a small one as the runtime records them today, without what they waited for outside",
    "time.unmeasured-running": "The eighth round waits for its checks, recorded as today; the epic's first plan was deleted",
}
# What the cleanup deleted before a state, and when.
DELETED = {"time.unmeasured-running": {"seat-cache": 26 * 3600}}


def cut(run, at, **facts):
    """A plan at an instant; `None` before it started."""
    if at < run.start:
        return None
    return Cut(run, min(at, run.now), ended=facts.pop("ended", "merged") if at >= run.now else None, **facts)


def activity(plan):
    if plan.ended:
        return "ended"
    waits = [w["reason"] for w in plan.open_waits()]
    return ("held" if "integrity_hold" in waits else "waiting_for_you" if "operator_wait" in waits
            else "paused" if "paused" in waits else "running")


def pull_request(plan):
    """The pull request, once the plan has opened it."""
    opened = plan.run.plan_id != PLAN or any(v["name"] == "finalize.open-pr" for v in plan.visits)
    if not opened or plan.phase != "finalize" and plan.run.plan_id != PLAN:
        return {}
    number = PULLS[plan.run.plan_id]
    return {"pull_request_number": number, "pull_request_url": story.PULL_REQUEST.format(number)}


def change(plan):
    if plan.run.plan_id == SMALL:
        return {"files": 2, "insertions": 9, "deletions": 4, "unplanned": 0}
    done, _ = plan.task_counts()
    return {"files": 4 + 2 * done, "insertions": 180 + 71 * done, "deletions": 12 + 9 * done, "unplanned": done // 15}


def tasks(plan):
    """The tasks done and known; a neighbour's envelope is one task of six."""
    if plan.run.plan_id == PLAN:
        return plan.task_counts()
    return (6 if plan.phase in ("sanity-check", "finalize") else 3 if plan.phase == "execute" else 0), 6


def operator_waits(plan):
    return [w for w in plan.open_waits() if GROUP_OF[w["reason"]] == "operator"]


def row(plan):
    """The row of running work, with the short form of the time."""
    done, total = tasks(plan)
    result = {"plan_id": plan.run.plan_id, "title": TITLES[plan.run.plan_id], "current_phase": plan.phase,
              "phase_state": activity(plan), "running_since": instant(plan.run.start),
              "phase_entered_at": instant(plan.phase_entered), "tasks_done": done, "tasks_total": total, "epic_id": EPIC,
              "epic_title": EPIC_TITLE, **pull_request(plan), "change": change(plan), "time": plan.short_time()}
    waits = operator_waits(plan)
    if waits:
        result |= {"needs_operator_kind": "decision" if waits[0]["reason"] == "operator_wait" else "integrity_hold",
                   "needs_operator_count": len(waits)}
    return result


def process(plan):
    big = plan.run.plan_id == PLAN
    current = plan.current
    result = {"plan_id": plan.run.plan_id, "title": TITLES[plan.run.plan_id],
              "project": {"project_id": PROJECT, "display_name": PROJECT, "link": f"/api/v1/projects/{PROJECT}"},
              **({"epic": {"epic_id": EPIC, "title": EPIC_TITLE, "link": f"/api/v1/epics/{EPIC}/process"}} if in_epic(plan) else {}),
              "current_phase": plan.phase, "phase_state": activity(plan), "needs_operator": bool(operator_waits(plan)),
              "instance_version": 1, "tokens_so_far": plan.tokens(), "change": change(plan), **pull_request(plan),
              "duration_seconds": plan.at - plan.run.start, "current_position_path": plan.path}
    if plan.ended:
        result["ended"] = {"outcome": plan.ended, "reason": end_of(plan), "ended_at": instant(plan.at)}
    else:
        result["activity"] = current["name"]
    nodes = plan.nodes(brief=not big)
    link_running_tasks(nodes, plan.run.plan_id)
    result["nodes"] = nodes
    return result


END = {"merged": "the pull request #{} was merged into main",
       "handed_back": "the checks failed on the merged state for the third time and the repairs are used up; you took the change over"}


def end_of(plan):
    return END[plan.ended].format(PULLS[plan.run.plan_id])


def link_running_tasks(nodes, plan_id):
    for node in nodes:
        for task in node.get("leaf_tasks", []):
            if task["status"] == "running":
                task["activity_link"] = f"/api/v1/plans/{plan_id}/tasks/{task['task_id']}/activity"
        link_running_tasks(node.get("sub_nodes", []), plan_id)


def in_epic(plan):
    return {} if plan.run.plan_id == SMALL else {"epic_id": EPIC}


def plan_resource(plan):
    result = {"plan_id": plan.run.plan_id, "title": TITLES[plan.run.plan_id], "project_id": PROJECT, **in_epic(plan),
              "current_phase": plan.phase, "phase_state": activity(plan), "created_at": instant(plan.run.start),
              "phase_entered_at": instant(plan.phase_entered), "time": plan.time()}
    return result if plan.ended else result | {"bounds": plan.bounds()}


def needs_operator(plans):
    items = []
    for plan in plans:
        name = plan.run.plan_id
        for wait in operator_waits(plan):
            decision = wait["reason"] == "operator_wait"
            items.append({"kind": "decision" if decision else "integrity_hold",
                          "link": wait["subject"]["link"] if decision else f"/api/v1/plans/{name}",
                          "project": {"id": PROJECT, "title": PROJECT}, "epic": {"id": EPIC, "title": EPIC_TITLE},
                          "plan": {"id": name, "title": TITLES[name]}, "since": instant(wait["start"]), "blocks": "plan"})
    return sorted(items, key=lambda item: item["since"])


def decisions(plans):
    result = []
    for plan in plans:
        for wait in operator_waits(plan):
            if wait["reason"] != "operator_wait":
                continue
            question, header, options, recommended = QUESTIONS[wait["subject"]["id"]]
            result.append({
                "id": wait["subject"]["id"], "revision": 1, "title": question, "header": header,
                "subject": f"plan {plan.run.plan_id}", "scope": "plan", "asking_phase": plan.phase,
                "asking_role": "implement", "blocks": "plan", "reversibility": "reversible", "description": question,
                "evidence": {"summary": "the outline leaves it open"}, "delivered_at": instant(wait["start"]),
                "is_waiver": False, "plan": plan.run.plan_id, "project": PROJECT,
                "parts": [{"part_id": "1", "question": question, "answer_type": "one_option",
                           "options": [{"key": str(i), "label": label, "tradeoff_description": text}
                                       for i, (label, text) in enumerate(options, 1)],
                           "recommendation": recommended, "recommendation_rationale": options[0][1],
                           "recommending_role": "implement", "allow_own_words": True, "allow_note": True}]})
    return result


def epic_time(plans, at, deleted):
    """The time of an epic: its own span, when a plan of it waited for the operator, and the split of each plan.

    Nothing is added up over the plans. A deleted plan has left no waits, so what waited for the operator is a minimum.
    """
    marks = [(row["start"], row["end"]) for plan in plans for row in plan.rows() if GROUP_OF[row["reason"]] == "operator"]
    return {"started_at": instant(EPIC_START), "as_of": instant(at), "total_seconds": at - EPIC_START,
            "operator_seconds": _covered(marks), **({"operator_is_floor": True} if deleted else {}),
            "plans": [{"plan_id": p.run.plan_id, "total_seconds": p.at - p.run.start, "split": p.time()["split"]}
                      for p in plans]
            + [{"plan_id": plan_id, "deleted_at": instant(when)} for plan_id, when in deleted.items()]}


def archive_check(ended):
    """Why the epic cannot be archived yet: its plans still run."""
    def line(label, passed, **facts):
        return {"label": f"control.archive.{label}", "passed": passed, **facts}
    return {"epic_id": EPIC, "lines": [
        line("no_plan_active", False), line("rows_ended", False, note=f"{len(ended)} shipped"), line("open_findings", True),
        line("ledger_landed", False), line("completion_reviewed", False), line("carried", True)],
        "carried_findings": 0, "carried_watches": 0, "completion_review_first": False, "passed": False}


def epic_answers(plans, at, deleted):
    running, ended = [p for p in plans if not p.ended], [p for p in plans if p.ended]
    total = [p.tokens() for p in plans]
    tokens = {k: sum(t[k] for t in total) for k in ("total", "input", "output", "tasks_total", "tasks_measured")}
    figure = {"total": tokens["total"], "input": tokens["input"], "output": tokens["output"], "measured": True,
              "floor": tokens["tasks_measured"] < tokens["tasks_total"], "measured_tasks": tokens["tasks_measured"],
              "not_measured_tasks": tokens["tasks_total"] - tokens["tasks_measured"]}
    process_answer = {
        "epic_id": EPIC, "project": PROJECT, "title": EPIC_TITLE, "state": "running",
        "running_plans": [{k: row(p)[k] for k in ("plan_id", "title", "current_phase", "phase_state", "tasks_done",
                                                  "tasks_total")} | {"running": True} for p in running],
        "staged_plans": [{"plan_id": "offline-docs", "title": TITLES["offline-docs"], "current_phase": "init",
                          "phase_state": "staged", "tasks_done": 0, "tasks_total": 0, "running": False}],
        "tokens_so_far": tokens | {"floor": figure["floor"], "none_yet": False, "not_measured": False},
        "review_ready": False, "time": epic_time(plans, at, deleted)}
    status = {"running": "running", "waiting_for_you": "waiting for you", "paused": "paused", "held": "held"}

    def line(plan):
        done = {"status": "shipped" if plan.ended == "merged" else "handed back"}
        return {"plan_id": plan.run.plan_id, "title": TITLES[plan.run.plan_id],
                **(done if plan.ended else {"status": status[activity(plan)]}), **pull_request(plan)}
    lines = {p.run.plan_id: line(p) for p in plans}
    lines |= {name: {"plan_id": name, "title": TITLES[name], "status": "shipped", "pull_request_number": PULLS[name],
                     "pull_request_url": story.PULL_REQUEST.format(PULLS[name])} for name in deleted}
    waiting = {"plan_id": "offline-docs", "title": TITLES["offline-docs"], "status": "staged", "wait_reason": "dependency",
               "wait_plan_id": PLAN, "wait_since": instant(EPIC_START), "objective": "describe the offline mode",
               "deliverables": ["the handbook"], "surface": ["doc/handbook"]}
    resource = {
        "epic_id": EPIC, "project_id": PROJECT, "display_name": PROJECT, "state": "running", "auto_start": True,
        "overlap_max_files": 0, "scope": 3, "running": len(running),
        "workstreams": [
            {"id": "WS-1", "name": "Queue", "open": True, "rows": [lines[n] for n in ("seat-cache", PLAN) if n in lines]},
            {"id": "WS-2", "name": "Harbour", "open": True,
             "rows": [*(lines[n] for n in ("conflict-rules", "sync-status-view") if n in lines), waiting]}],
        "sources": ["1 document"], "landings": len(ended) + len(deleted), "findings": {"new": 0, "open": 0, "kept": 0},
        "watches": {"new": 0, "open": 0, "kept": 0},
        "tokens": {"total": figure, "own": {**figure, "total": 0, "input": 0, "output": 0, "measured_tasks": 0,
                                            "not_measured_tasks": 0, "floor": False},
                   "plans": [], "not_measured": False, "not_measured_count": figure["not_measured_tasks"]},
        "events": []}
    return process_answer, resource


OUTLINE_ACCEPTED = {"question": "The outline", "answer": "accepted", "by": "operator", "channel": "web", "device": "laptop"}
DELIVERED = {PLAN: [name for name, _ in story.DELIVERABLES], SMALL: ["Name the harbour on the ticket"]}
REPORTED = {
    PLAN: {
        "replanning_records": [{"trigger": "the base moved", "time": "10:52", "change": "TASK-007 follows the new list"}],
        "decision_records": [{"id": "Q-036", **OUTLINE_ACCEPTED},
                             {"id": "Q-041", "question": QUESTIONS["Q-041"][0], "answer": QUESTIONS["Q-041"][2][0][0],
                              "by": "operator", "channel": "cli", "device": "laptop"}],
        "own_calls": [{"kind": "design", "description": "a waiting booking has no number until the harbour gives one",
                       "judgment": "consistent"}]},
    SMALL: {"replanning_records": [], "decision_records": [{"id": "Q-049", **OUTLINE_ACCEPTED}], "own_calls": []}}


def completion(plan):
    """The completion report, its figures those of the same cut."""
    def usage(label, chosen):
        measured = [t for t in chosen if t["measured"]]
        total = sum(t["tokens"] for t in measured)
        return {"label": label, "tokens": total, "input_tokens": total - total * 9 // 100, "output_tokens": total * 9 // 100,
                "unmeasured_tasks": len(chosen) - len(measured), "is_floor": len(measured) < len(chosen)}

    def by(key):
        groups = {}
        for task in plan.run.tasks:
            groups.setdefault(key(task), []).append(task)
        return [usage(label, chosen) for label, chosen in groups.items()]
    name = plan.run.plan_id
    done, total = plan.task_counts()
    tokens, time = plan.tokens(), plan.time(report=True)
    paused = sum(p["seconds"] for p in time["split"] if p["group"] == "paused")
    merged = plan.ended == "merged"
    result = {
        "plan_id": name, "title": TITLES[name], "from": {"project_id": PROJECT, **in_epic(plan), "plan_id": name},
        "outcome": plan.ended, "terminal_reason": end_of(plan), **pull_request(plan), "reason": "—",
        "started_at": time["started_at"], "ended_at": time["ended_at"], "duration_seconds": time["total_seconds"],
        "paused_seconds": paused, "paused_by": "you", "change": change(plan), **REPORTED[name],
        "deliverables": [{"name": title, "state": "done" if merged or i != 4 else "open"}
                         for i, title in enumerate(DELIVERED[name], 1)],
        "token_usage": {
            "total_tokens": tokens["total"], "input_tokens": tokens["input"], "output_tokens": tokens["output"],
            "duration_seconds": time["total_seconds"], "workers_count": len(plan.run.tasks),
            "models_count": len({t["model"] for t in plan.run.tasks}),
            "tasks_measured": tokens["tasks_measured"], "tasks_total": tokens["tasks_total"], "is_floor": tokens["floor"],
            "unmeasured_reason": "the harness reports no usage",
            "by_phase": by(lambda t: phase_name(t["node"].split("/")[0])), "by_role": by(lambda t: t["role"]),
            "by_model": by(lambda t: f"{t['harness']}:{t['model']}"), "waste_records": []},
        "time": time}
    assert done == total or not merged, "a merged plan has no open task"
    return result


def running_task_routes(plan):
    routes = {}
    for task in plan.started(plan.run.tasks):
        if not plan._is_open(task):
            continue
        shown, steps = plan._task(task), []
        for index, (kind, facts) in enumerate((
                ("text", {"text": f"Starting: {task.get('title', task['role'])}."}),
                ("tool_call", {"tool": {"name": "read", "target": "app/src/booking/WaitingBookings.kt"}}),
                ("tool_result", {"result": {"bytes": 6120, "failed": False}}),
                ("tool_call", {"tool": {"name": "bash", "target": "./gradlew :app:testBooking"}})), 1):
            at = task["start"] + index * (plan.at - task["start"]) // 5
            steps.append({"format_version": 1, "seq": index, "attempt": task["attempts"], "source": "harness", "kind": kind,
                          "at": instant(at), **facts})
        link = f"/api/v1/plans/{plan.run.plan_id}/tasks/{task['id']}/activity"
        routes[f"GET {link}"] = {k: shown[k] for k in ("task_id", "role", "harness", "model", "attempt", "duration_seconds",
                                                      "tokens_so_far")} | {"entries": steps}
    return routes


ENDS = {"ended.merged": "merged", "ended.handed-back": "handed_back", "time.unmeasured": "merged"}


def cuts(name, large, beside):
    """The plans at the instant of a state: those of the epic, the large one first, and the small one where it has a part."""
    at, deleted = large.now if name in ENDS else large.marks[name], DELETED.get(name, {})
    facts = {"unrecorded": UNRECORDED} if name.startswith("time.unmeasured") else {}
    plans = [cut(large, at, **facts, **({"ended": ENDS[name]} if name in ENDS else {}))]
    plans += [p for p in (cut(run, at, **facts) for run in beside if run.plan_id not in deleted) if p]
    alone = [cut(story.small_plan(at - 17 * 60), at, **facts)] if name == "time.unmeasured" else []
    return at, plans, alone, deleted


def state(name, large, beside):
    """One state of the scenario: every answer about the project, the epic and its plans at one instant."""
    at, plans, alone, deleted = cuts(name, large, beside)
    big = plans[0]
    running, over = [p for p in plans if not p.ended], [p for p in plans if p.ended]
    items = needs_operator(running)
    epic_process, epic_resource = epic_answers(plans, at, deleted)
    summary = {"project_id": PROJECT, "display_name": PROJECT, "active_plans_count": len(running), "active_epics_count": 1,
               "needs_operator_count": len(items), "needs_operator_summary": items[0]["kind"] if items else None,
               "setup_needs_operator": False, "last_activity_at": instant(at)}
    epic = {"epic_id": EPIC, "title": EPIC_TITLE, "running_since": instant(EPIC_START), "running_plans_count": len(running),
            "staged_plans_count": 1, "plans_done": len(over) + len(deleted), "plans_total": 5,
            "plans": [row(p) for p in running]}
    everywhere = sorted(over + alone, key=lambda p: -p.at)
    history = [{"id": p.run.plan_id, "kind": "plan", "title": TITLES[p.run.plan_id], "outcome": p.ended,
                **pull_request(p), "ended_at": instant(p.at)} for p in everywhere]
    machine = {"name": "harbour-laptop", "onboarded": True, "needs_operator": {"count": len(items), "items": items}}
    routes = {
        "GET /api/v1/overview": {"projects": [summary]}, "GET /api/v1/projects": {"projects": [summary]},
        "GET /api/v1/machine": machine, "GET /api/v1/machine/needs-operator": {"items": items},
        "GET /api/v1/plans": {"plans": [{"id": p.run.plan_id, "title": TITLES[p.run.plan_id], "project": PROJECT,
                                         "phase": p.phase, "state": activity(p)} for p in running]},
        "GET /api/v1/epics": {"epics": [{"id": EPIC, "title": EPIC_TITLE, "project": PROJECT,
                                         "running_plans_count": len(running), "staged_plans_count": 1}]},
        f"GET /api/v1/projects/{PROJECT}": {"project_id": PROJECT, "display_name": PROJECT,
                                            "plans": [row(p) for p in running], "epics": [epic]},
        f"GET /api/v1/projects/{PROJECT}/ended": {"project_id": PROJECT, "page": 1, "total_pages": 1, "has_newer": False,
                                                  "has_older": False, "items": history},
        f"GET /api/v1/epics/{EPIC}/process": epic_process,
        f"GET /api/v1/plans/{PLAN}/timeline": big.timeline()}
    for plan in plans + alone:
        routes[f"GET /api/v1/plans/{plan.run.plan_id}"] = plan_resource(plan)
        routes[f"GET /api/v1/plans/{plan.run.plan_id}/process"] = process(plan)
        routes |= running_task_routes(plan)
    holds = [{"hold_id": h["id"], "subject_id": PLAN, "subject_kind": "plan", "kind": h["kind"],
              "cause": "the plan's store file references.json changed outside the runtime", "attempts": h["tried"],
              "file_path": "references.json", "recorded_size": 4812, "recorded_digest": "3f9a6b2cc21e", "current_size": 5034,
              "current_digest": "b70d41aa9a44", "acts": ["retry", "accept", "abort"]}
             for h in big.started(big.run.holds) if big._is_open(h)]
    listed = {"running": "running", "waiting_for_you": "waiting", "paused": "paused", "held": "held", "ended": "ended"}
    control = {"plans": [{"plan_id": p.run.plan_id, "state": listed[activity(p)], **in_epic(p)} for p in plans + alone],
               "epics": [{"epic_id": EPIC, "state": "running", "auto_start": True, "scope": 3, "running": len(running),
                          "overlap_max_files": 0, "resource": epic_resource, "archive_check": archive_check(over)}],
               "holds": holds}
    reports = [{"id": f"rep-{PULLS[p.run.plan_id]:04d}", "from": {"project_id": PROJECT, **in_epic(p), "plan_id": p.run.plan_id},
                "kind": "plan.ended", "subject": f"ended: {p.ended.replace('_', ' ')}",
                "subject_params": {"plan": p.run.plan_id, "outcome": p.ended}, "created_at": instant(p.at),
                "sent_at": instant(p.at), "detail_link": f"/api/v1/plans/{p.run.plan_id}/completion"} for p in everywhere]
    runtime = {"routes": routes, "control": control, "decisions": decisions(running), "reports": reports,
               "completion_reports": [completion(p) for p in (big, *alone) if p.ended]}
    return {"representation": {"scope": {"kind": "workspace", "project_id": PROJECT}, "state": {"state_id": name},
                               "facts": {"summary": STATES[name], "runtime": runtime}, "links": []},
            "links": {}, "events": []}


def fixed_routes():
    """What does not change over the run."""
    words = story.DELIVERABLES
    outline = {"plan_id": PLAN, "revision": 3, "summary": "Keep bookings on the device and send them when the line is back.",
               "deliverables": [{"number": i, "title": title, "intent_gloss": f"{title}.", "affected_files": [
                   {"path": f"app/src/booking/Part{i}.kt", "intent": "write-new"}], "depends_on": [i - 1] if i > 1 else [],
                   "satisfies": [f"AC-{(i + 1) // 2:03d}"]} for i, (title, _) in enumerate(words, 1)]}
    texts = ["When the line is lost, the app shall keep every booking made on the device.",
             "When two devices took one seat, the app shall tell the traveller which booking holds.",
             "The app shall not take a payment for a booking that waits.",
             "The harbour shall see how many bookings wait."]
    intent = {"plan_id": PLAN, "revision": 2, "goal": "A traveller can book on the ferry, without a connection.",
              "criteria": [{"id": f"AC-{i:03d}", "text": text, "satisfies": [2 * i - 1, 2 * i]}
                           for i, text in enumerate(texts, 1)],
              "non_goals": [{"id": "NG-1", "text": "Change a booking without a connection."}], "decisions": []}
    epic_intent = {"epic_id": EPIC, "destination": "A lost connection costs no traveller a booking.",
                   "done_when": [{"text": text, "verdict": "pending", "evidence": []} for text in texts],
                   "non_goals": ["Change a booking without a connection."], "not_yet_specified": [],
                   "plans": [{"plan_id": PLAN, "title": TITLES[PLAN], "done_when": texts[:3]}]}
    status = {"status": "ready", "version": "0.9.1", "listener": "unix", "machine": {"name": "harbour-laptop", "onboarded": True},
              "running_since": "06:58", "workers_count": 3, "build_slots_used": 1, "build_slots_total": 1,
              "web": {"enabled": True, "lan": False, "port": 7420, "open": True}}
    return {"GET /api/v1/status": {"representation": status}, f"GET /api/v1/plans/{PLAN}/outline": {"representation": outline},
            f"GET /api/v1/plans/{PLAN}/intent": {"representation": intent},
            f"GET /api/v1/epics/{EPIC}/intent": {"representation": epic_intent}}


def scenario():
    merged, handed_back = story.large_plan(), story.large_plan(handed_back=True)
    spans = {w["reason"]: (w["start"], w["end"]) for w in reversed(merged.waits)}
    beside = story.neighbours(spans["merge_mutex"], spans["asleep"])
    states = {name: state(name, handed_back if name == "ended.handed-back" else merged, beside) for name in STATES}
    return {"format_version": 1, "name": "typical-run",
            "description": "One epic with a plan of the size, depth and length of a real one. Written by scripts/typical-run.",
            "start": "execute.early", "pairing_code": "482913", "routes": fixed_routes(), "states": states}


def lines(value, indent=0, width=900):
    """JSON whose lines follow its structure: a node that holds others opens a line, small neighbours share one.

    Each member of the file itself has a line of its own: start.sh reads the description from it.
    """
    pad = " " * indent
    text = json.dumps(value, ensure_ascii=False)
    if len(text) <= width // 4 or not isinstance(value, (dict, list)):
        return text
    if isinstance(value, dict):
        small = {k: v for k, v in value.items()
                 if indent and (not isinstance(v, (dict, list)) or len(json.dumps(v)) <= 60)}
        parts = [json.dumps(small, ensure_ascii=False)[1:-1]] if small else []
        parts += [f"{json.dumps(k)}: {lines(v, indent + 1)}" for k, v in value.items() if k not in small]
        return "{" + f",\n{pad} ".join(parts) + "}"
    rows = []
    for item in (lines(v, indent + 1) for v in value):
        if rows and "\n" not in rows[-1] + item and len(rows[-1]) + len(item) < width:
            rows[-1] += ", " + item
        else:
            rows.append(item)
    return "[" + f",\n{pad} ".join(rows) + "]"


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--out", type=pathlib.Path, default=SCENARIO)
    target = parser.parse_args().out
    target.write_text(lines(scenario()) + "\n", encoding="utf-8")
    print(f"{target}: {target.stat().st_size // 1024} KiB")
