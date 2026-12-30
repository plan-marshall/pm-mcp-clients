#
# Copyright © 2026-present Oliver Wolff
#
# SPDX-License-Identifier: LicenseRef-Proprietary
#
# All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
# No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
# the root of this repository.
#
"""The answers about one plan at an instant, each built from the same cut of its run."""
from catalogue import STATES
from cut import instant, local_time
from texts import DELIVERABLES, EPIC, EPIC_TITLE, OWN_CALLS, PROJECT, PULL_REQUEST, PULLS, QUESTIONS, SMALL, TITLES

# Who asks in a state, and why the question could not be answered without the operator.
ASKS = {"refine.awaiting_answers": ("refine", "the goal leaves it open"),
        "outline.awaiting_answers": ("outline", "both outlines are possible"),
        "execute.task-question": ("implement", "the outline leaves it open")}
END = {"merged": "the pull request #{} was merged into main",
       "handed_back": "1 check fails on the merged state and you declined to merge with it; "
                      "the change is yours to finish"}
# The waits that give a running plan another state than `running`, the one that says it in front. A paused plan is
# paused also where a question of it is open: the question is counted beside its state.
STOPS = {"paused": "paused", "integrity_hold": "held", "condition_hold": "held", "stalled": "held",
         "operator_wait": "waiting_for_you"}
# What waits for the operator, in the order of the contract: a summary names the first kind.
KINDS = ("decision", "waiver_request", "operator_wait", "stalled", "condition", "integrity_hold")
# A hold that blocks is an open wait for the operator; what waits for the operator names the kind of the hold,
# which is the reason of the wait but for a condition.
HOLD_KINDS = {"condition_hold": "condition"}
# The states that ask for something else than the answer to a question.
NO_QUESTION = {"init.options": "operator_wait", "remediation-ci.waiver-wait": "waiver_request"}
# What an attempt that ended without a product stands for in the report, by how it ended.
CAUSES = {"asked": "benign", "infeasible": "benign", "lost": "stall"}


def activity(plan):
    if plan.ended:
        return "ended"
    waits = [wait["reason"] for wait in plan.open_waits()]
    return next((state for reason, state in STOPS.items() if reason in waits), "running")


def pull_request(plan):
    """The pull request, once the plan has opened it."""
    if not any(visit["name"] == "finalize.open-pr" and plan.is_over(visit) for visit in plan.visits):
        return {}
    number = PULLS[plan.run.plan_id]
    return {"pull_request_number": number, "pull_request_url": PULL_REQUEST.format(number)}


def change(plan):
    """The size of the change so far; it is absent before the first task is done, never zero."""
    done = plan.tasks_done()
    minutes = sum(task["minutes"] for task in done)
    size = {"files": 1 + len(done) + minutes // 12, "insertions": 12 * minutes + 3 * len(done),
            "deletions": 2 * minutes, "unplanned": len(done) // 15}
    return {"change": size} if done else {}


def in_epic(plan):
    return {} if plan.run.plan_id == SMALL else {"epic_id": EPIC}


def row(plan):
    """The row of running work, with the short form of the time. Its start stands under two names: `created_at` is the
    contract's, `running_since` the one the clients read today."""
    name = plan.run.plan_id
    result = {"plan_id": name, "title": TITLES[name], "current_phase": plan.phase, "phase_state": activity(plan),
              "created_at": instant(plan.run.start), "running_since": instant(plan.run.start),
              "phase_entered_at": instant(plan.phase_entered),
              "tasks_done": len(plan.tasks_done()), "tasks_total": len(plan.known_tasks())}
    if in_epic(plan):
        result |= {"epic_id": EPIC, "epic_title": EPIC_TITLE}
    return result | {**pull_request(plan), **change(plan), **plan.short_time(), **needs(needs_operator(plan))}


def kind_of(wait):
    if wait["reason"] != "operator_wait":
        return HOLD_KINDS.get(wait["reason"], wait["reason"])
    return NO_QUESTION.get(wait["node"].rpartition("/")[2], "decision")


def needs(items):
    """What a row says of the items that wait below it, and nothing where none does."""
    kinds = sorted((item["kind"] for item in items), key=KINDS.index)
    return {"needs_operator_kind": kinds[0], "needs_operator_count": len(kinds)} if kinds else {}


def process(plan, brief):
    name = plan.run.plan_id
    result = {"plan_id": name, "title": TITLES[name],
              "project": {"project_id": PROJECT, "display_name": PROJECT, "link": f"/api/v1/projects/{PROJECT}"}}
    if in_epic(plan):
        result["epic"] = {"epic_id": EPIC, "title": EPIC_TITLE, "link": f"/api/v1/epics/{EPIC}/process"}
    result |= {"current_phase": plan.phase, "phase_state": activity(plan),
               "needs_operator": bool(plan.operator_waits()), "instance_version": plan.version,
               "tokens_so_far": plan.tokens(), **change(plan), **pull_request(plan),
               "duration_seconds": int(plan.total), "current_position_path": plan.path}
    if plan.ended:
        result["ended"] = {"outcome": plan.ended, "reason": end_of(plan), "ended_at": instant(plan.at)}
    else:
        result["activity"] = plan.current["name"]
    return result | {"nodes": plan.nodes(brief)}


def end_of(plan):
    return END[plan.ended].format(PULLS[plan.run.plan_id])


def resource(plan):
    """A plan with its time and, while it runs, its bounds."""
    name = plan.run.plan_id
    result = {"plan_id": name, "title": TITLES[name], "project_id": PROJECT, **in_epic(plan),
              "current_phase": plan.phase, "phase_state": activity(plan), "created_at": instant(plan.run.start),
              "phase_entered_at": instant(plan.phase_entered), "time": plan.time()}
    return result if plan.ended else result | {"bounds": plan.bounds()}


def tombstone(plan, deleted_at):
    """What is left of a plan after a cleanup."""
    name = plan.run.plan_id
    return {"plan_id": name, "title": TITLES[name], "state": "deleted", "outcome": plan.ended,
            "ended_at": instant(plan.at), "deleted_at": instant(deleted_at)}


def needs_operator(plan):
    """What of the plan waits for the operator; only a question has a title of its own."""
    name = plan.run.plan_id
    epic = {"epic": {"id": EPIC, "title": EPIC_TITLE}} if in_epic(plan) else {}
    return [{"kind": kind_of(wait),
             **({"link": wait["subject"]["link"], "title": QUESTIONS[wait["subject"]["id"]][0]}
                if kind_of(wait) == "decision" else {"link": f"/api/v1/plans/{name}"}),
             "project": {"id": PROJECT, "title": PROJECT}, **epic, "plan": {"id": name, "title": TITLES[name]},
             "since": instant(wait["start"]), "blocks": "plan"} for wait in plan.operator_waits()]


def decisions(plan):
    """The questions of the plan that wait for an answer, each as its own page shows it."""
    result = []
    for wait in filter(lambda each: each["reason"] == "operator_wait", plan.operator_waits()):
        ident = wait["subject"]["id"]
        question, header, options = QUESTIONS[ident]
        role, why = ASKS[wait["node"].split("/")[1]]
        result.append({
            "id": ident, "revision": 1, "title": question, "header": header, "subject": f"plan {plan.run.plan_id}",
            "scope": "plan", "asking_phase": plan.phase, "asking_role": role, "blocks": "plan",
            "reversibility": "reversible", "description": question, "evidence": {"summary": why},
            "delivered_at": instant(wait["start"]), "is_waiver": False, "plan": plan.run.plan_id, "project": PROJECT,
            "parts": [{"part_id": "1", "question": question, "answer_type": "one_option",
                       "options": [{"key": str(key), "label": label, "tradeoff_description": text}
                                   for key, (label, text) in enumerate(options, 1)],
                       "recommendation": "1", "recommendation_rationale": options[0][1], "recommending_role": role,
                       "allow_own_words": True, "allow_note": True}]})
    return result


def holds(plan):
    return [{"hold_id": hold["id"], "subject_id": plan.run.plan_id, "subject_kind": "plan", "kind": hold["kind"],
             "cause": "the plan's store file references.json changed outside the runtime", "attempts": hold["tried"],
             "file_path": "references.json", "recorded_size": 4812, "recorded_digest": "3f9a6b2cc21e",
             "current_size": 5034, "current_digest": "b70d41aa9a44", "acts": ["retry", "accept", "abort"]}
            for hold in plan.started(plan.run.holds) if plan.is_open(hold)]


def task_activity(plan):
    """What the workers of the plan do right now, by the address a running task names."""
    found = {}
    for attempts in plan.running_tasks():
        task, began = plan.leaf_task(attempts), attempts[-1]["start"]
        entries = [
            ("text", {"text": f"Starting: {task.get('title', task['role'])}."}),
            ("tool_call", {"tool": {"name": "read", "target": "app/src/booking/WaitingBookings.kt"}}),
            ("tool_result", {"result": {"bytes": 6120, "failed": False}}),
            ("tool_call", {"tool": {"name": "bash", "target": "./gradlew :app:testBooking"}})]
        facts = ("task_id", "role", "harness", "model", "attempt", "duration_seconds", "tokens_so_far")
        found[task["activity_link"]] = {name: task[name] for name in facts if name in task} | {"entries": [
            {"format_version": 1, "seq": index, "attempt": task["attempt"], "source": "harness", "kind": kind,
             "at": instant(began + index * (plan.at - began) // 5), **what}
            for index, (kind, what) in enumerate(entries, 1)]}
    return found


# --- the completion report


def completion(plan):
    """The report of a plan that has ended, its figures those of the same cut."""
    name, time, tokens = plan.run.plan_id, plan.time(), plan.tokens()
    done = {task["id"] for task in plan.tasks_done()}
    still_open = {task["deliverable"] for task in plan.known_tasks() if task["id"] not in done}
    paused = int(sum(part["seconds"] for part in time["split"] if part["group"] == "paused"))
    return {
        "plan_id": name, "title": TITLES[name], "from": {"project_id": PROJECT, **in_epic(plan), "plan_id": name},
        "outcome": plan.ended, "terminal_reason": end_of(plan), **pull_request(plan), "reason": "—",
        "started_at": time["started_at"], "ended_at": time["ended_at"], "duration_seconds": int(plan.total),
        **({"paused_seconds": paused, "paused_by": "you"} if paused else {}), **change(plan),
        "deliverables": [{"name": title, "state": "open" if f"D{number}" in still_open else "done"}
                         for number, (title, _) in enumerate(DELIVERABLES[name], 1)],
        "replanning_records": [{"trigger": record["trigger"], "time": local_time(record["at"]),
                                "change": record["change"]} for record in plan.run.replans],
        "decision_records": [decided(record) for record in plan.run.decisions], "own_calls": OWN_CALLS[name],
        "token_usage": {
            "total_tokens": tokens["total"], "input_tokens": tokens["input"], "output_tokens": tokens["output"],
            "duration_seconds": int(plan.total), "workers_count": len(plan.run.attempts),
            "models_count": len({task["model"] for task in plan.run.tasks}),
            "tasks_measured": tokens["tasks_measured"], "tasks_total": tokens["tasks_total"],
            "is_floor": tokens["floor"], "unmeasured_reason": "not_reported_by_harness",
            "by_phase": plan.usage_by(lambda task: STATES[task["node"].split("/")[0]].phase),
            "by_role": plan.usage_by(lambda task: task["role"]),
            "by_model": plan.usage_by(lambda task: f"{task['harness']}:{task['model']}"),
            **waste(plan, tokens["total"])},
        "time": time}


def decided(record):
    """A question of the plan with its answer: the first option was chosen. An answer in the terminal has no device."""
    question, _, options = QUESTIONS[record["id"]]
    result = {"id": record["id"], "question": question, "answer": options[0][0], "by": record["by"]}
    if record["by"] == "operator":
        result |= {"channel": "cli"} if int(record["id"][-1]) % 2 else {"channel": "web", "device": "laptop"}
    return result


def waste(plan, total):
    """The tokens that brought nothing, of second attempts and of repairs, each attempt counted once."""
    lost = {task["id"] for task in plan.run.tasks if task["result"] == "lost"}
    classes = {"no_product": {}, "retries": {}, "remediation": {}}
    for task in plan.run.tasks:
        if task["result"] in CAUSES:
            found, cause = "no_product", CAUSES[task["result"]]
        elif task["id"] in lost:
            found, cause = "retries", "stall"
        elif task.get("origin", "plan") != "plan":
            found, cause = "remediation", "returned with findings"
        else:
            continue
        classes[found].setdefault(cause, []).append(task["tokens"] or 0)
    records = [waste_record(name, causes, total) for name, causes in classes.items() if causes]
    tokens = sum(record["tokens"] for record in records)
    return {"waste_records": records, "total_waste_tokens": tokens, "waste_share_percent": round(100 * tokens / total)}


def waste_record(name, causes, total):
    """One class of waste; `causes` holds the tokens of its attempts by what caused them."""
    tokens = sum(sum(attempts) for attempts in causes.values())
    return {"waste_class": name, "tokens": tokens, "share_percent": round(100 * tokens / total),
            "tasks_count": sum(len(attempts) for attempts in causes.values()),
            "cause_summary": " · ".join(f"{cause} {len(attempts)}" for cause, attempts in sorted(causes.items()))}
