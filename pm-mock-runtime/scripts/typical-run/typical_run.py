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

Change the story (`story.py`, `neighbours.py`, `texts.py`) or the answers (`answers.py` and here), never the JSON file.
"""
import argparse
import json
import pathlib

import answers
from cut import GROUP_OF, UNRECORDED, Cut, covered, instant
from neighbours import FIRST, HOUR, every_plan
from texts import (CACHE, CONFLICT, DELIVERABLES, DOCS, EPIC, EPIC_TITLE, MACHINE, PLAN, PROJECT, PULL_REQUEST, PULLS,
                   SYNC, TITLES)

SCENARIO = pathlib.Path(__file__).resolve().parents[2] / "src/main/resources/scenarios/typical-run.json"
HANDED_BACK, UNMEASURED = "ended.handed-back", "time.unmeasured"
# The states of the scenario: what is cut, what it is called, and what one looks at in it.
STATES = {
    "execute.early": "The third task of the plan runs",
    "execute.build-running": "A local build runs, 17 of 45 minutes",
    "decision.while-build-runs": "A question waits for hours while a build a worker started runs on",
    "finalize.concurrent-wait": "CI, the analysis and two reviewers are open at once",
    "plan.paused": "Paused by the operator while the checks ran",
    "plan.paused-with-question": "Paused by the operator, and a question of the plan is open",
    "loop-back.third": "In execute again, sent back for the third time",
    "machine.slept": "The machine slept over night and woke four minutes ago",
    "plan.held": "Held: a file of the plan's store was changed outside the runtime",
    "merge.mutex": "Waits for the merge mutex that another plan holds",
    "ended.merged": "Ended after ten rounds of the landing, merged",
    HANDED_BACK: "Ended: a check stays red on the merged state and the operator took the change over",
    UNMEASURED: "The merged plan and a small one, without a record of what they waited for outside",
    "time.unmeasured-running": "The eighth round waits for its checks and no writer records that wait: no wait "
                               "names it, the state says unmeasured; the epic's first plan was deleted",
}
ENDS = frozenset(("ended.merged", HANDED_BACK, UNMEASURED))
# What a cleanup deleted before a state, and when.
DELETED = {"time.unmeasured-running": {CACHE: 26 * HOUR}}
# The epic's workstreams and their plans. The last plan waits for the large one all the time.
WORKSTREAMS = (("WS-1", "Queue", (CACHE, PLAN)), ("WS-2", "Harbour", (CONFLICT, SYNC, DOCS)))
STATUS = {"running": "running", "waiting_for_you": "waiting for you", "paused": "paused", "held": "held"}
ENDED = {"merged": "shipped", "handed_back": "handed back"}


# --- the epic


def epic_time(plans, at, deleted):
    """The time of an epic: its own span, when a plan of it waited for the operator, and the parts of each plan.

    Nothing is added up over the plans. A deleted plan has left no figures: it is not among the plans, and what waited
    for the operator is a minimum.
    """
    asked = [(wait["start"], wait["end"]) for plan in plans for wait in plan.rows()
             if GROUP_OF[wait["reason"]] == "operator"]
    of_plans = [{"plan_id": plan.run.plan_id, "total_seconds": plan.total,
                 **plan.divided([(plan.run.start, plan.at)])} for plan in plans]
    return {"started_at": instant(FIRST), "as_of": instant(at), "total_seconds": at - FIRST,
            "operator_seconds": covered(asked), "at_least": bool(deleted), "plans": of_plans}


def epic_rows(plans, deleted):
    """A row for each plan of the epic, also for one that has not started and for one that was deleted."""
    rows = {name: {"plan_id": name, "title": TITLES[name], "status": "staged"}
            for _, _, names in WORKSTREAMS for name in names}
    for plan in plans:
        rows[plan.run.plan_id] |= {"status": ENDED[plan.ended] if plan.ended else STATUS[answers.activity(plan)],
                                   **answers.pull_request(plan)}
    for name in deleted:
        rows[name] |= {"status": "shipped", "pull_request_number": PULLS[name],
                       "pull_request_url": PULL_REQUEST.format(PULLS[name])}
    rows[DOCS] |= {"objective": "describe the offline mode", "deliverables": ["the handbook"],
                   "surface": ["doc/handbook"]}
    if rows[PLAN]["status"] != "shipped":
        rows[DOCS] |= {"wait_reason": "dependency", "wait_plan_id": PLAN, "wait_since": instant(FIRST)}
    return rows


def epic_tokens(plans):
    figures, of_plans = ("total", "input", "output", "tasks_total", "tasks_measured"), [plan.tokens() for plan in plans]
    tokens = {name: sum(each[name] for each in of_plans) for name in figures}
    return tokens | {"floor": tokens["tasks_measured"] < tokens["tasks_total"], "none_yet": False,
                     "not_measured": False}


def epic_process(plans, rows):
    shown = ("plan_id", "title", "current_phase", "phase_state", "tasks_done", "tasks_total")
    return {"epic_id": EPIC, "project": PROJECT, "title": EPIC_TITLE, "state": "running",
            "running_plans": [{name: answers.row(plan)[name] for name in shown} | {"running": True}
                              for plan in plans if not plan.ended],
            "staged_plans": [{"plan_id": name, "title": TITLES[name], "current_phase": "init", "phase_state": "staged",
                              "tasks_done": 0, "tasks_total": 0, "running": False} for name in staged(rows)],
            "tokens_so_far": epic_tokens(plans), "review_ready": False}


def staged(rows):
    return [name for name, each in rows.items() if each["status"] == "staged"]


def token_figure(tokens):
    """The tokens of a plan or of all plans of the epic, as the epic's resource writes a figure."""
    return {"total": tokens["total"], "input": tokens["input"], "output": tokens["output"], "measured": True,
            "floor": tokens["floor"], "measured_tasks": tokens["tasks_measured"],
            "not_measured_tasks": tokens["tasks_total"] - tokens["tasks_measured"]}


def epic_resource(plans, rows, at, deleted):
    tokens = epic_tokens(plans)
    not_measured = tokens["tasks_total"] - tokens["tasks_measured"]
    figure = token_figure(tokens)
    none = dict.fromkeys(("total", "input", "output", "measured_tasks", "not_measured_tasks"), 0)
    nothing = {"new": 0, "open": 0, "kept": 0}
    return {"epic_id": EPIC, "project_id": PROJECT, "display_name": PROJECT, **running_epic(plans),
            "workstreams": [{"id": ident, "name": title, "open": True, "rows": [rows[name] for name in names]}
                            for ident, title, names in WORKSTREAMS],
            "sources": ["1 document"], "landings": shipped(rows), "findings": nothing, "watches": nothing,
            "tokens": {"total": figure, "own": figure | none | {"floor": False},
                       "plans": [{"plan_id": plan.run.plan_id, "figure": token_figure(plan.tokens())}
                                 for plan in plans],
                       "not_measured": False,
                       "not_measured_count": not_measured},
            "events": [], "time": epic_time(plans, at, deleted)}


def running_epic(plans):
    """The epic runs and starts nothing on its own: the operator starts each plan."""
    return {"state": "running", "auto_start": False, "overlap_max_files": 0, "scope": 3,
            "running": sum(not plan.ended for plan in plans)}


def shipped(rows):
    return sum(each["status"] == "shipped" for each in rows.values())


def archive_check(rows):
    """Why the epic cannot be archived yet: its plans still run."""
    def line(label, passed, **facts):
        return {"label": f"control.archive.{label}", "passed": passed, **facts}
    return {"epic_id": EPIC, "lines": [
        line("no_plan_active", False), line("rows_ended", False, note=f"{shipped(rows)} shipped"),
        line("open_findings", True), line("ledger_landed", False), line("completion_reviewed", False),
        line("carried", True)],
        "carried_findings": 0, "carried_watches": 0, "completion_review_first": False, "passed": False}


# --- one state


def cuts(name, runs):
    """The plans that have started by the instant of a state, the large one first, and what was deleted before."""
    large, deleted = runs[0], DELETED.get(name, {})
    at = large.now if name in ENDS else large.marks[name]
    unrecorded = UNRECORDED if name.startswith(UNMEASURED) else frozenset()
    plans = {run.plan_id: Cut(run, at, unrecorded) for run in runs if run.start <= at}
    gone = {ident: (plans.pop(ident), when) for ident, when in deleted.items()}
    check(name, list(plans.values()))
    return at, list(plans.values()), gone


def check(name, plans):
    """What holds on one machine with one build slot, whatever the story tells."""
    builds = [job for plan in plans for job in plan.running_jobs() if job["kind"] == "build"]
    queued = [job for plan in plans for job in plan.queued_jobs()]
    asked = [wait["subject"]["kind"] for plan in plans for wait in plan.operator_waits()]
    unfinished = [plan.run.plan_id for plan in plans if plan.ended and len(plan.tasks_done()) < len(plan.known_tasks())]
    for wrong, found in ((len(builds) > 1, f"{len(builds)} builds run in one slot"),
                         (queued and not builds, "a build waits for a slot that is free"),
                         ("plan" in asked, "a plan waits for its options, for which no question is served"),
                         (unfinished, f"ended with an open task: {unfinished}")):
        if wrong:
            raise ValueError(f"{name}: {found}")


def machine_status(plans):
    """The machine: who works on it and which of its build slots are taken."""
    return {"status": "ready", "version": "0.9.1", "listener": "unix", "machine": {"name": MACHINE, "onboarded": True},
            "running_since": "06:58", "workers_count": sum(len(plan.running_tasks()) for plan in plans),
            "build_slots_used": sum(job["kind"] == "build" for plan in plans for job in plan.running_jobs()),
            "build_slots_total": 1, "web": {"enabled": True, "lan": False, "port": 7420, "open": True}}


def state(name, runs):
    """One state of the scenario: every answer about the project, the epic and its plans at one instant."""
    at, plans, gone = cuts(name, runs)
    deleted = {ident: when for ident, (_, when) in gone.items()}
    running = [plan for plan in plans if not plan.ended]
    ended = sorted((plan for plan in plans if plan.ended), key=lambda plan: -plan.at)
    of_the_epic = [plan for plan in plans if answers.in_epic(plan)]
    rows = epic_rows(of_the_epic, deleted)
    items = sorted((item for plan in running for item in answers.needs_operator(plan)), key=lambda item: item["since"])
    waiting = answers.needs(items)
    summary = {"project_id": PROJECT, "display_name": PROJECT, "active_plans_count": len(running),
               "active_epics_count": 1, "needs_operator_count": len(items),
               "needs_operator_summary": waiting.get("needs_operator_kind"), "setup_needs_operator": False,
               "last_activity_at": instant(at)}
    counts = {"running_plans_count": sum(not plan.ended for plan in of_the_epic),
              "staged_plans_count": len(staged(rows))}
    epic = {"epic_id": EPIC, "title": EPIC_TITLE, "created_at": instant(FIRST), "running_since": instant(FIRST),
            **counts, "plans_done": sum(each["status"] in ENDED.values() for each in rows.values()),
            "plans_total": len(rows),
            "plans": [answers.row(plan) for plan in of_the_epic if not plan.ended],
            **answers.needs([item for item in items if "epic" in item])}
    routes = {
        "/api/v1/status": machine_status(plans), "/api/v1/overview": {"projects": [summary]},
        "/api/v1/projects": {"projects": [summary]},
        # What waits in a plan is nothing the machine itself needs.
        "/api/v1/machine": {"name": MACHINE, "onboarded": True, "needs_operator": {"count": 0, "items": []}},
        "/api/v1/machine/needs-operator": {"items": items},
        "/api/v1/plans": {"plans": [{"id": plan.run.plan_id, "title": TITLES[plan.run.plan_id], "project": PROJECT,
                                     "phase": plan.phase, "state": answers.activity(plan)} for plan in running]},
        "/api/v1/epics": {"epics": [{"id": EPIC, "title": EPIC_TITLE, "project": PROJECT, **counts}]},
        f"/api/v1/projects/{PROJECT}": {"project_id": PROJECT, "display_name": PROJECT,
                                        "plans": [answers.row(plan) for plan in running], "epics": [epic]},
        f"/api/v1/projects/{PROJECT}/ended": {
            "project_id": PROJECT, "page": 1, "total_pages": 1, "has_newer": False, "has_older": False,
            "items": [{"id": plan.run.plan_id, "kind": "plan", "title": TITLES[plan.run.plan_id], "outcome": plan.ended,
                       **answers.pull_request(plan), "ended_at": instant(plan.at)} for plan in ended]},
        f"/api/v1/epics/{EPIC}/process": epic_process(of_the_epic, rows),
        f"/api/v1/plans/{PLAN}/timeline": plans[0].timeline()}
    for plan in plans:
        address = f"/api/v1/plans/{plan.run.plan_id}"
        routes |= {address: answers.resource(plan),
                   f"{address}/process": answers.process(plan, brief=plan is not plans[0])}
        routes |= answers.task_activity(plan)
    for ident, (plan, when) in gone.items():
        address = f"/api/v1/plans/{ident}"
        routes |= dict.fromkeys((address, f"{address}/process", f"{address}/completion"),
                                answers.tombstone(plan, when))
    control = {"plans": [{"plan_id": plan.run.plan_id, "state": answers.activity(plan).removesuffix("_for_you"),
                          **answers.in_epic(plan)} for plan in plans],
               "epics": [{"epic_id": EPIC, **running_epic(of_the_epic), "archive_check": archive_check(rows),
                          "resource": epic_resource(of_the_epic, rows, at, deleted)}],
               "holds": [hold for plan in running for hold in answers.holds(plan)]}
    runtime = {"routes": {f"GET {path}": body for path, body in routes.items()}, "control": control,
               "decisions": [decision for plan in running for decision in answers.decisions(plan)],
               "reports": [report_of_the_end(plan) for plan in ended],
               "completion_reports": [answers.completion(plan) for plan in ended]}
    return {"representation": {"scope": {"kind": "workspace", "project_id": PROJECT}, "state": {"state_id": name},
                               "facts": {"summary": STATES[name], "runtime": runtime}, "links": []},
            "links": {}, "events": []}


def report_of_the_end(plan):
    name = plan.run.plan_id
    return {"id": f"rep-{PULLS[name]:04d}", "from": {"project_id": PROJECT, **answers.in_epic(plan), "plan_id": name},
            "kind": "plan.ended", "subject": f"ended: {plan.ended.replace('_', ' ')}",
            "subject_params": {"plan": name, "outcome": plan.ended}, "created_at": instant(plan.at),
            "sent_at": instant(plan.at), "detail": f"/api/v1/plans/{name}/completion"}


# --- the file


def fixed_routes():
    """What does not change over the run."""
    outline = {"plan_id": PLAN, "revision": 3,
               "summary": "Keep bookings on the device and send them when the line is back.",
               "deliverables": [{"number": number, "title": title, "intent_gloss": f"{title}.", "affected_files": [
                   {"path": f"app/src/booking/Part{number}.kt", "intent": "write-new"}],
                   "depends_on": [number - 1] if number > 1 else [], "satisfies": [f"AC-{(number + 1) // 2:03d}"]}
                   for number, (title, _) in enumerate(DELIVERABLES[PLAN], 1)]}
    texts = ["When the line is lost, the app shall keep every booking made on the device.",
             "When two devices took one seat, the app shall tell the traveller which booking holds.",
             "The app shall not take a payment for a booking that waits.",
             "The harbour shall see how many bookings wait."]
    other = "Change a booking without a connection."
    intent = {"plan_id": PLAN, "revision": 2, "goal": "A traveller can book on the ferry, without a connection.",
              "criteria": [{"id": f"AC-{number:03d}", "text": text, "satisfies": [2 * number - 1, 2 * number]}
                           for number, text in enumerate(texts, 1)],
              "non_goals": [{"id": "NG-1", "text": other}], "decisions": []}
    epic_intent = {"epic_id": EPIC, "destination": "A lost connection costs no traveller a booking.",
                   "done_when": [{"text": text, "verdict": "pending", "evidence": []} for text in texts],
                   "non_goals": [other], "not_yet_specified": [],
                   "plans": [{"plan_id": PLAN, "title": TITLES[PLAN], "done_when": texts[:3]}]}
    return {f"GET /api/v1/{path}": {"representation": body} for path, body in (
        (f"plans/{PLAN}/outline", outline), (f"plans/{PLAN}/intent", intent), (f"epics/{EPIC}/intent", epic_intent))}


def scenario():
    merged, handed_back = every_plan(), every_plan(handed_back=True)
    states = {name: state(name, handed_back if name == HANDED_BACK else merged) for name in STATES}
    return {"format_version": 1, "name": "typical-run",
            "description": "One epic with a plan of the size, depth and length of a real one. "
                           "Written by scripts/typical-run.",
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
        small = {name: each for name, each in value.items()
                 if indent and (not isinstance(each, (dict, list)) or len(json.dumps(each)) <= 60)}
        parts = [json.dumps(small, ensure_ascii=False)[1:-1]] if small else []
        parts += [f"{json.dumps(name)}: {lines(each, indent + 1)}" for name, each in value.items() if name not in small]
        return "{" + f",\n{pad} ".join(parts) + "}"
    rows = []
    for item in (lines(each, indent + 1) for each in value):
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
