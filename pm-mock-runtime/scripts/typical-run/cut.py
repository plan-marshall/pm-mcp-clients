#
# Copyright © 2026-present Oliver Wolff
#
# SPDX-License-Identifier: LicenseRef-Proprietary
#
# All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
# No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
# the root of this repository.
#
"""What the runtime answers about a run at one instant: its process, time, bounds, tokens and timeline."""
import datetime
import hashlib

from catalogue import LEFT_OUT, STATES, UNITS, owner
from simulation import START, exact

# The groups in the order the engine counts them: an instant belongs to the first one that covers it (pm-mcp-core,
# PLAN-CL-111). The runtime's own time is what is left where nothing waits.
GROUPS = ("asleep", "operator", "paused", "external", "build", "other_work", "models", "runtime")
GROUP_OF = {
    "asleep": "asleep", "operator_wait": "operator", "integrity_hold": "operator", "condition_hold": "operator",
    "stalled": "operator", "paused": "paused", "ci": "external",
    "merge_queue": "external", "review_bot_window": "external", "provider_rate_limit": "external", "build": "build",
    "merge_mutex": "other_work", "prerequisite": "other_work", "model_job": "models", "git": "runtime",
    "server_retry": "runtime",
}
# The kinds the contract of the local API gives what a wait waits for, where the story names it otherwise:
# the checks, the analysis and the merge queue are those of a pull request, and a review is its reviewer's.
SUBJECT_KIND = {"checks": "pr", "analysis": "pr", "queue": "pr", "review": "reviewer"}
# The reasons the runtime writes no record for yet: no wait names such a one, also while it is open. The state then
# says `unmeasured`, and its time is unmeasured from the first second.
UNRECORDED = frozenset(("ci", "merge_queue", "merge_mutex", "provider_rate_limit", "prerequisite", "review_bot_window"))
# Two more ways into the landing, for a plan that is given up before it, and the phases of the other lane, which stand
# in the process until the lane is chosen: nothing below them is served before one is entered.
CLOSED = frozenset(("phases.finalize-hand-back", "phases.finalize-post-run", *LEFT_OUT["outline"]))

# The repairs by the class of the failure, with the name their unit has in its states, and how often a plan may try each
# one again and fix it. The calls of `review-findings` differ in the first, which then has no cap for the whole plan.
REPAIRS = (
    ("analysis", "analysis", {"retry": 1, "fix": 3}), ("build-failure", "build", {"retry": 1, "fix": 3}),
    ("ci-failure", "ci", {"retry": 2, "fix": 3}), ("merge-conflict", "merge", {"retry": 0, "fix": 2}),
    ("qgate-findings", "qgate", {"retry": 0, "fix": 3}), ("review-findings", "review", {"retry": None, "fix": 3}),
)
ONE_REPAIR = {"retry": ("rerun",), "fix": ("fix-requested", "apply-fix")}
# Why the engine names no cap, in its own words.
NO_COMMON_CAP = "no single remediation.{} call in force binds {}_budget in the plan instance"
NO_STORED_CAP = "the re-offer budget is a runtime call argument and is not stored in the plan's status"


# The machine's own time of the day, an hour ahead of UTC in November.
HERE = datetime.timezone(datetime.timedelta(hours=1))


def instant(seconds):
    moment = START + datetime.timedelta(seconds=seconds)
    return moment.isoformat(timespec="milliseconds" if moment.microsecond else "seconds").replace("+00:00", "Z")


def milliseconds(seconds):
    return round(seconds * 1000)


def local_time(seconds):
    return (START + datetime.timedelta(seconds=seconds)).astimezone(HERE).strftime("%H:%M")


class Cut:
    """A run at an instant; `unrecorded` names the reasons the runtime writes no record for."""

    def __init__(self, run, at, unrecorded=frozenset()):
        self.run, self.at, self.unrecorded = run, min(at, run.now), unrecorded
        self.ended = run.outcome if at >= run.now else None
        if at > run.now and not run.outcome:
            raise ValueError(f"the story of {run.plan_id} is over before the scenario")
        self.visits = self.started(run.visits)
        self.open = [v for v in self.visits if self.is_open(v)]
        self.path = [v["node"] for v in self.open]
        self.by_node = {}
        for visit in self.visits:
            self.by_node.setdefault(visit["node"], []).append(visit)

    # --- what is open and what is over

    def started(self, items):
        return [item for item in items if item["start"] <= self.at]

    def is_open(self, item):
        return self.ended is None and (item["end"] is None or item["end"] > self.at)

    def _end(self, item):
        return self.at if item["end"] is None else min(item["end"], self.at)

    def open_waits(self):
        """The waits open now, the group that counts the present second first."""
        return sorted((w for w in self.started(self.run.waits) if self.is_open(w)),
                      key=lambda w: (GROUPS.index(GROUP_OF[w["reason"]]), w["start"]))

    def known_waits(self):
        """The open waits a writer recorded: what `now` and a row name."""
        return [w for w in self.open_waits() if w["reason"] not in self.unrecorded]

    def waits_unrecorded(self):
        """Whether the wait that counts the present second has no record: no wait then names it."""
        waits = self.open_waits()
        return bool(waits) and waits[0]["reason"] in self.unrecorded

    def operator_waits(self):
        return [w for w in self.open_waits() if GROUP_OF[w["reason"]] == "operator"]

    @property
    def current(self):
        return self.open[-1] if self.open else self.visits[-1]

    @property
    def _phase(self):
        return [v for v in self.visits if "/" not in v["node"] and STATES[v["name"]].phase][-1]

    @property
    def phase(self):
        return STATES[self._phase["name"]].phase

    @property
    def phase_entered(self):
        return self._phase["start"]

    @property
    def version(self):
        """The version of the instance: one for the start, one more for each change of its composition."""
        return sum(at <= self.at for at, _ in self.run.events)

    # --- the time of the plan (Runtime & Interaction Model Specification, Where the Time Went)

    def rows(self):
        """The waits as they are recorded: the sleep of the machine stands in place of the wait it interrupts."""
        waits = self.started(self.run.waits)
        nights = [(w["start"], self._end(w)) for w in waits if w["reason"] == "asleep"]
        return [w | {"start": start, "end": end, "open": self.is_open(w)} for w in waits
                for start, end in _without((w["start"], self._end(w)), nights if w["reason"] != "asleep" else [])]

    def is_recorded(self, row):
        """A wait a writer recorded. One without a record counts as unmeasured from its first second."""
        return row["reason"] not in self.unrecorded

    def divided(self, spans):
        """The spans in their parts: each instant counted once, in the first group that covers it.

        What only a wait without a record covers belongs to no group, nor to the runtime's own time: it stands beside
        the groups as `unmeasured` and names the reasons.
        """
        seconds, queued, missing = dict.fromkeys([*GROUPS, "unmeasured"], 0), 0, set()
        for length, group, offered, reasons in self._pieces(spans):
            seconds[group] += length
            if group == "unmeasured":
                missing |= reasons
            if group == "models" and offered:
                queued += length
        nobody, more = exact(seconds.pop("unmeasured")), {"models": {"queued_seconds": exact(queued)}}
        split = [{"group": g, "seconds": exact(s)} | more.get(g, {}) for g, s in seconds.items() if s]
        return {"split": split} | ({"unmeasured": {"seconds": nobody, "reasons": sorted(missing)}} if missing else {})

    def _pieces(self, spans):
        """The spans, cut wherever a wait or a queue begins or ends.

        Of each piece its length, its group, whether a task was offered to a model in it and not started, and the
        reasons of the waits that cover it.
        """
        queues = [(t["offered"], min(t["start"], self.at)) for t in self.run.tasks if t["offered"] <= self.at]
        rows = self.rows()
        for low, high in spans:
            inside = [r for r in rows if r["start"] < high and r["end"] > low]
            edges = {e for r in inside for e in (r["start"], r["end"])} | {e for queue in queues for e in queue}
            edges = sorted({low, high, *(e for e in edges if low < e < high)})
            for left, right in zip(edges, edges[1:]):
                over = [r for r in inside if r["start"] <= left and r["end"] >= right]
                offered = any(start <= left and end >= right for start, end in queues)
                yield right - left, self._group(over), offered, {r["reason"] for r in over}

    def _group(self, over):
        """The group an instant counts to that these waits cover."""
        known = [GROUPS.index(GROUP_OF[r["reason"]]) for r in over if self.is_recorded(r)]
        if known:
            return GROUPS[min(known)]
        return "unmeasured" if over else "runtime"

    @property
    def total(self):
        return exact(self.at - self.run.start)

    def time(self):
        """The whole time of the plan, what it waits for now, and where the time went, by reason and by phase."""
        result = {"started_at": instant(self.run.start)}
        if self.ended:
            result["ended_at"] = instant(self.at)
        result |= {"as_of": instant(self.at), "total_seconds": self.total}
        if not self.ended:
            result["now"] = {"node_id": self.current["node"], "entered_at": instant(self.current["start"]),
                             **self._unmeasured(), "waits": [self._wait(w) for w in self.known_waits()]}
        return result | self.divided([(self.run.start, self.at)]) | {"reasons": self._reasons(),
                                                                     "phases": self._phases()}

    def _reasons(self):
        """The plain sum of each reason and how often it occurred: here two waits at once count twice."""
        reasons = {}
        for row in filter(self.is_recorded, self.rows()):
            seconds, waits = reasons.setdefault(row["reason"], [0, set()])
            reasons[row["reason"]][0] = seconds + row["end"] - row["start"]
            waits.add(row["id"])
        return [{"reason": reason, "seconds": exact(seconds), "count": len(waits)}
                for reason, (seconds, waits) in reasons.items()]

    def _phases(self):
        """The time of each phase over all its runs. The steps between two phases belong to the phase that ended."""
        roots, phases = [v for v in self.visits if "/" not in v["node"]], {}
        for visit, following in zip(roots, [*roots[1:], None]):
            name = STATES[visit["name"]].phase or name
            phase = phases.setdefault(name, {"runs": 0, "spans": []})
            phase["runs"] += STATES[visit["name"]].phase is not None
            phase["spans"].append((visit["start"], following["start"] if following else self.at))
        return [{"phase": name, "runs": phase["runs"],
                 "total_seconds": exact(sum(high - low for low, high in phase["spans"])),
                 **self.divided(phase["spans"])} for name, phase in phases.items()]

    def _wait(self, wait):
        result = {"group": GROUP_OF[wait["reason"]], "reason": wait["reason"], "since": instant(wait["start"])}
        if wait["expected"]:
            result["expected_seconds"] = wait["expected"]
        if wait["last_change"] is not None:
            result["last_change"] = instant(min(self.at, wait["start"] + wait["last_change"]))
        if wait["subject"]:
            result["subject"] = self._subject(wait["subject"])
        return result

    @staticmethod
    def _subject(subject):
        """What a wait waits for, as the contract names it: its kind, its address, and a label where it has a name."""
        kind = SUBJECT_KIND.get(subject["kind"], subject["kind"])
        label = subject.get("title", "").removeprefix("reviewer ")
        return {"kind": kind, "address": subject["link"]} | ({"label": label} if label else {})

    def short_time(self):
        """The short form for a row of running work."""
        waits, result = self.known_waits(), {"state_entered_at": instant(self.current["start"])}
        if waits:
            first = self._wait(waits[0])
            result["wait"] = {name: first[name] for name in ("group", "reason", "since")}
        return result | self._unmeasured()

    def _unmeasured(self):
        return {"unmeasured": True} if self.waits_unrecorded() else {}

    # --- the process

    def nodes(self, brief=False):
        """The process: every state of every unit, and behind them the parts the plan goes without.

        The brief form for a plan beside the large one holds what it has entered and what its next tasks stand in.
        """
        gone = {} if brief else self._left_out()
        nodes = self._level(UNITS["plan"], (), gone, brief, self.ended is not None)
        return nodes + [{"node_id": name, "title": name.rpartition("/")[2], "kind": "state", "unit": owner(name),
                         "state": "not_in_plan", "run_count": 0, "prune_reason": reason}
                        for name, reason in gone.items()]

    def _left_out(self):
        """What the composition leaves out, with the reason, in the order the engine appends it."""
        changed = {name for at, name in self.run.events if at <= self.at}
        return {name: reason for event, parts in LEFT_OUT.items() if event in changed for name, reason in parts.items()}

    def _level(self, states, prefix, gone, brief, over):
        nodes = [self._node(state, prefix, gone, brief, over) for state in states if state.name not in gone]
        if not brief:
            return nodes
        return [node for node in nodes if node["run_count"] or "leaf_tasks" in node or node.get("sub_nodes")]

    def _node(self, state, prefix, gone, brief, over):
        """One node. What a unit that has ended did not enter is not taken any more."""
        path = (*prefix, state.name)
        node_id, visits = "/".join(path), self.by_node.get("/".join(path), [])
        node = {"node_id": node_id, "title": state.phase or state.name,
                "kind": state.node_kind}
        node |= self._ran(state, visits) if visits else {"state": "not_taken" if over else "planned", "run_count": 0}
        tasks = self._leaf_tasks(node_id)
        if tasks:
            node["leaf_tasks"] = tasks
        jobs = [j for j in self.run.jobs if j["node"] == node_id and j["queued"] <= self.at and not j["beside"]]
        if jobs:
            node["leaf_job"] = self._leaf_job(jobs[-1])
        subjects = [wait["subject"] or {} for wait in self.known_waits() if wait["node"] == node_id]
        waits = [subject["title"] for subject in subjects if "title" in subject]
        if waits:
            node["waits_for"] = " · ".join(waits)
        if visits or state.name not in CLOSED:
            below = [below for unit in state.units for below in UNITS.get(unit, [])]
            ended = over or bool(visits) and not self.is_open(visits[-1])
            nodes = self._level(below, path, gone, brief, ended)
            if nodes:
                node["sub_nodes"] = nodes
        return node

    def _ran(self, state, visits):
        first, last = visits[0], visits[-1]
        result = {"state": "done", "run_count": len(visits), "current_run": 0,
                  "duration_seconds": int(sum(self._end(v) - v["start"] for v in visits)),
                  "first_entered_at": instant(first["start"]), "last_entered_at": instant(last["start"])}
        if self.is_open(last):
            # Only the step that asks waits for the operator; the calls above it run on.
            asks = state.kind == "operator_wait"
            result |= {"state": "waiting_for_operator" if asks else "running", "current_run": len(visits)}
        elif state.detail == "failure":
            result["state"] = "failed"
        if first["end"] is not None and first["end"] <= self.at:
            result["first_exited_at"] = instant(first["end"])
        if not self.is_open(last):
            result |= {"outcome": last["outcome"]} if last["outcome"] else {}
            result |= {"last_exited_at": instant(last["end"])} if last["end"] is not None else {}
        return result

    # --- tasks and jobs

    def _tried(self):
        """The tasks a worker has begun, each with all its attempts."""
        tasks = {}
        for attempt in self.started(self.run.tasks):
            tasks.setdefault(attempt["id"], []).append(attempt)
        return tasks

    def _leaf_tasks(self, node_id):
        """The tasks of a state: those a worker has begun, and behind them those of the plan nobody has taken yet."""
        tried = self._tried()
        begun = [self.leaf_task(attempts) for attempts in tried.values() if attempts[0]["node"] == node_id]
        return begun + [self._facts(task) | {"attempt": 0, "status": "planned"} for task in self.known_tasks()
                        if task["node"] == node_id and task["id"] not in tried]

    def leaf_task(self, attempts):
        """A task as the process shows it: its last attempt, with the time and the tokens of all of them."""
        last = attempts[-1]
        running = self.is_open(last)
        status, outcome = ("running", None) if running else {
            "submitted": ("done", "success"), "lost": ("failed", "failure")}.get(last["result"], ("waiting", None))
        result = self._facts(last) | {"attempt": last["attempt"], "status": status,
                                      "duration_seconds": int(sum(self._end(a) - a["start"] for a in attempts))}
        if self._is_measured(attempts):
            result["tokens_so_far"] = sum(self._tokens(a) for a in attempts)
        if outcome:
            result["outcome"] = outcome
        if running:
            result["activity_link"] = self.run.subject("task", last["id"])["link"]
        return result

    @staticmethod
    def _facts(task):
        shown = ("role", "harness", "model", "title", "deliverable", "origin")
        return {"task_id": task["id"]} | {name: task[name] for name in shown if name in task}

    @staticmethod
    def _is_measured(attempts):
        return all(attempt["tokens"] is not None for attempt in attempts)

    def _tokens(self, attempt):
        return int(attempt["tokens"] * (self._end(attempt) - attempt["start"]) / (attempt["end"] - attempt["start"]))

    def known_tasks(self):
        """The tasks of the plan and of its repairs that exist by now."""
        return [task for at, tasks in self.run.allocated if at <= self.at for task in tasks]

    def tasks_done(self):
        """The tasks that are done, as the process shows them: a task tried again counts by its last attempt."""
        tried = self._tried()
        return [task for task in self.known_tasks()
                if task["id"] in tried and self.leaf_task(tried[task["id"]])["status"] == "done"]

    def _leaf_job(self, job):
        """A job as the process shows it. Its time runs from its start, not from the moment it stood in the queue."""
        result = {"job_id": job["id"], "kind": job["kind"], "status": "waits_slot", "duration_seconds": 0,
                  "budget_seconds": job["budget"]}
        if job["start"] > self.at:
            return result | {"waits_slot": True}
        result |= {"status": "running", "duration_seconds": int(self._end(job) - job["start"])}
        if not self.is_open(job):
            status, outcome = ("failed", "failure") if job["failed"] else ("done", "success")
            result |= {"status": status, "outcome": outcome}
        return result

    def running_jobs(self):
        return [job for job in self.started(self.run.jobs) if self.is_open(job)]

    def queued_jobs(self):
        return [job for job in self.run.jobs if job["queued"] <= self.at < job["start"]]

    def running_tasks(self):
        return [attempts for attempts in self._tried().values() if self.is_open(attempts[-1])]

    def tokens(self):
        """The tokens so far. A harness that reports none leaves its tasks out, and the sum is a minimum then."""
        tasks = list(self._tried().values())
        total, output, measured = self._used(tasks)
        return {"total": total, "input": total - output, "output": output, "floor": measured < len(tasks),
                "tasks_total": len(tasks), "tasks_measured": measured, "none_yet": not tasks, "not_measured": False}

    def usage(self, label, tasks):
        """The tokens of some tasks of an ended plan, as one line of its report."""
        total, output, measured = self._used(tasks)
        return {"label": label, "tokens": total, "input_tokens": total - output, "output_tokens": output,
                "unmeasured_tasks": len(tasks) - measured, "is_floor": measured < len(tasks)}

    def _used(self, tasks):
        """All tokens of some tasks, those of them that are output, and how many of the tasks were measured.

        The output is rounded for each attempt, so that every division of the same tasks has the same sum.
        """
        measured = [attempts for attempts in tasks if self._is_measured(attempts)]
        used = [self._tokens(attempt) for attempts in measured for attempt in attempts]
        return sum(used), sum((tokens * 9 + 50) // 100 for tokens in used), len(measured)

    def usage_by(self, key):
        """The tokens of an ended plan by a property of its tasks, in the order the property first occurs."""
        groups = {}
        for attempts in self._tried().values():
            groups.setdefault(key(attempts[-1]), []).append(attempts)
        return [self.usage(label, tasks) for label, tasks in groups.items()]

    # --- the bounds

    def is_over(self, item):
        return not self.is_open(item)

    def counters(self):
        """The counters of the engine in its order, each at the node it counts; those of a repair once it was made."""
        result = []
        for name, unit, caps in REPAIRS:
            made = {action: self._entered(*(f"remediation-{unit}.{state}" for state in states))
                    for action, states in ONE_REPAIR.items()}
            if any(made.values()):
                call = max(sum(made.values(), []), key=lambda visit: visit["start"])["node"].rpartition("/")[0]
                result += [_counter(f"policy.{name}.{action}_used", len(visits), caps[action], call,
                                    NO_COMMON_CAP.format(name, action)) for action, visits in made.items()]
        checks, outlines = self._entered("finalize.concurrent-wait"), [
            v for v in self.visits if "/" not in v["node"] and STATES[v["name"]].phase == "outline"]
        result.append(_counter("watch_restarts", 0, 2, checks[-1]["node"] if checks else None))
        result += [_counter(f"re_offers.{attempt['id']}", attempt["re_offers"], None, attempt["node"], NO_STORED_CAP)
                   for attempt in sorted(self.run.attempts, key=lambda each: each["id"])
                   if attempt["offered"] <= self.at and self.is_open(attempt)]
        # The plan went back to its outline: a second version its own check asked for is none.
        back = sum(self.is_over(v) and v["outcome"] == "loop_back_outline" for v in self.visits)
        return [*result, _counter("outline_loop_backs", back, 1, outlines[0]["node"] if outlines else None),
                _counter("replan_budget", len(self._entered("replan.gather")), 3)]

    def _entered(self, *names):
        return [visit for visit in self.visits if visit["name"] in names]

    def bounds(self):
        """The counters with their caps, the running jobs with their budgets and the open checks with what is usual."""
        result = {"counters": self.counters()}
        jobs = [{"job_id": job["id"], "node_id": job["node"], "kind": job["kind"],
                 "elapsed_seconds": int(self.at - job["start"]), "budget_seconds": job["budget"]}
                for job in self.running_jobs()]
        waits = [{"wait_id": wait["id"], "node_id": wait["node"], "reason": wait["reason"],
                  "elapsed_seconds": int(self.at - wait["start"]), "expected_seconds": wait["expected"]}
                 for wait in self.known_waits() if wait["expected"]]
        return result | ({"running_jobs": jobs} if jobs else {}) | ({"open_waits": waits} if waits else {})

    # --- the timeline

    def timeline(self, size=60):
        """The newest entries of the timeline, as if there were no others: the mock answers with them for every page.

        They stand as the engine orders them: by the instant a thing began, while `at` is the one it ended at once it
        has. The engine writes a wait into the timeline when it is over. What is open stands here besides, with its
        node, however long ago it began: older ones ahead of the others.
        """
        sources = (self._history, self._firings, self._jobs, self._attempts, self._waits, self._holds)
        entries = sorted((entry for source in sources for entry in source()), key=lambda entry: entry[:3])
        entries = [{"seq": _seq(source, facts["kind"], key), **facts} for _, source, key, facts in entries]
        newest = entries[-size:]
        ahead = [entry for entry in entries[:-size] if entry.get("open")]
        return {"entries": ahead + newest, "page": 1, "total_pages": 1, "has_newer": False, "has_older": False}

    def _history(self):
        for number, line in enumerate(self.run.history):
            if line["at"] <= self.at:
                facts = {"at": instant(line["at"]), "kind": f"history.{line['kind']}", "node_id": line["node"],
                         "detail": line["phase"]}
                if line["outcome"]:
                    facts["outcome"] = line["outcome"]
                if line["seconds"] is not None:
                    facts["duration_ms"] = milliseconds(line["seconds"])
                yield line["at"], 0, f"{number:010d}", facts

    def _firings(self):
        for number, firing in enumerate(self.started(self.run.firings)):
            running = self.is_open(firing)
            yield firing["start"], 1, f"step:{firing['step']}:{number:04d}", {
                "at": instant(firing["start"]), "kind": "step.firing", "step_id": firing["step"],
                "outcome": "running" if running else firing["outcome"], **({} if running else firing["by"]),
                "detail": f"loop_back_iteration={firing['loop_back']}"}

    def _jobs(self):
        for job in self.run.jobs:
            if job["queued"] > self.at:
                continue
            facts = {"at": instant(job["queued"]), "kind": "job", "job_id": job["id"], "budget_seconds": job["budget"],
                     "detail": job["kind"], "outcome": "running" if job["start"] <= self.at else "queued"}
            if job["start"] <= self.at and not self.is_open(job):
                facts |= {"at": instant(job["end"]), "outcome": "failed" if job["failed"] else "succeeded",
                          "duration_ms": milliseconds(job["end"] - job["start"])}
            yield job["queued"], 2, job["id"], facts

    def _attempts(self):
        offered = [attempt for attempt in self.run.attempts if attempt["offered"] <= self.at]
        for attempt in offered:
            again = max(other["re_offers"] for other in offered if other["id"] == attempt["id"])
            worker = _worker(attempt)
            facts = {"at": instant(attempt["offered"]), "kind": "queue_attempt", "queue_task_id": attempt["id"],
                     "job_id": worker, "generation_id": worker, "outcome": "open", "re_offer_count": again,
                     "detail": f"attempt={attempt['re_offers'] + 1}"}
            if not self.is_open(attempt):
                facts |= {"at": instant(attempt["end"]),
                          "duration_ms": milliseconds(attempt["end"] - attempt["offered"]),
                          "outcome": "worker_lost" if attempt["result"] == "lost" else "closed"}
            yield attempt["offered"], 3, f"{attempt['id']}#{attempt['re_offers'] + 1}", facts

    def _waits(self):
        for wait in self.known_waits():
            yield wait["start"], 4, wait["id"], {
                "at": instant(wait["start"]), "kind": "wait", "node_id": wait["node"], "reason": wait["reason"],
                "open": True}
        for number, row in enumerate(filter(self.is_recorded, self.rows())):
            if not row["open"]:
                yield row["start"], 4, f"{row['id']}:{number:04d}", {
                    "at": instant(row["start"]), "kind": "wait", "reason": row["reason"], "detail": row["phase"],
                    "duration_ms": milliseconds(row["end"] - row["start"])}

    def _holds(self):
        for hold in self.started(self.run.holds):
            facts = {"node_id": hold["node"], "reason": hold["kind"], "detail": hold["id"]}
            yield hold["start"], 5, f"{hold['id']}#0open", {
                "at": instant(hold["start"]), "kind": "hold.opened", **facts}
            if not self.is_open(hold):
                yield hold["end"], 5, f"{hold['id']}#1closed", {
                    "at": instant(hold["end"]), "kind": "hold.closed", **facts,
                    "duration_ms": milliseconds(hold["end"] - hold["start"])}


def _counter(name, value, cap, node=None, uncapped=None):
    """A counter with its cap, or with the reason why it has none."""
    return {"name": name, "value": value, **({"uncapped_reason": uncapped} if cap is None else {"cap": cap}),
            **({"node_id": node} if node else {})}


def _worker(attempt):
    """The worker that took an attempt. The engine starts it as a job, whose id names the attempt as well."""
    name = f"{attempt['id']}#{attempt['re_offers']}"
    return f"l-{hashlib.sha256(name.encode()).hexdigest()[:16]}"


def _seq(source, kind, key):
    """The number the engine gives an entry: the first 63 bits of the digest of what identifies it."""
    return int.from_bytes(hashlib.sha256(f"{source}:{kind}:{key}".encode()).digest()[:8]) & (1 << 63) - 1


def covered(spans):
    """The seconds at least one of the spans covers."""
    total, reach = 0, float("-inf")
    for start, end in sorted(spans):
        start = max(start, reach)
        if end > start:
            total += end - start
            reach = end
    return exact(total)


def _without(span, holes):
    """The parts of a span that lie outside the holes."""
    parts, (low, high) = [], span
    for start, end in sorted(holes):
        if start < high and end > low:
            parts.append((low, start))
            low = end
    return [(start, end) for start, end in [*parts, (low, high)] if end > start]
