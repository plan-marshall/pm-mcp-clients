#
# Copyright © 2026-present Oliver Wolff
#
# SPDX-License-Identifier: LicenseRef-Proprietary
#
# All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
# No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
# the root of this repository.
#
"""One simulated plan run and what the runtime would answer about it at any instant.

The run is a list of visits, tasks, jobs, waits, holds and spans in seconds since its start. Every answer of the
scenario (the process, the timeline, the bounds, the time) is a cut of that one list at an instant, so the answers
cannot contradict each other. The units and their state names are those of the engine's state catalogue.
"""
import contextlib
import datetime
import random

START = datetime.datetime(2026, 11, 2, 7, 5, tzinfo=datetime.UTC)

# The groups in the order the engine counts them: an instant belongs to the first one that covers it (pm-mcp-core,
# PLAN-CL-111). The runtime's own time is what is left where nothing waits.
GROUPS = ["asleep", "operator", "paused", "external", "build", "other_work", "models", "runtime"]
GROUP_OF = {
    "operator_wait": "operator", "integrity_hold": "operator", "paused": "paused", "asleep": "asleep",
    "model_job": "models", "build": "build", "ci": "external", "merge_queue": "external",
    "review_bot_window": "external", "provider_rate_limit": "external", "merge_mutex": "other_work",
    "prerequisite": "other_work", "git": "runtime", "server_retry": "runtime",
}
# The reasons nothing records yet: such a wait is known while it is open, and its time is unmeasured once it is over.
UNRECORDED = frozenset(("ci", "merge_queue", "merge_mutex", "provider_rate_limit", "prerequisite", "review_bot_window"))

GIT = """inspect-worktree detect-artifacts artifact-escalate artifact-review:tasks resolve-message compose-message:tasks
template-message stage-and-commit commit-fix:tasks evaluate-push-policy verify-freshness freshness-blocked
freshness-build-running:job check-branch-parity execute-push push-with-lease push-retry-wait:waits sync-required
resolve-conflicts:tasks continue-rebase done stepped-out"""


def _unit(prefix, text):
    """Reads `name[:kind[:unit]]` words; the kind defaults to a server step."""
    states = []
    for word in text.split():
        name, _, rest = word.partition(":")
        kind, _, unit = rest.partition(":")
        states.append((f"{prefix}.{name}" if prefix else name, kind or "state", unit or None))
    return states


def _remediation(name, own, tail="resolved waived exhausted fix-requested"):
    return _unit(f"remediation-{name}", f"{own} {tail}")


UNITS = {
    "git.commit_and_push": _unit("git", GIT),
    "adjudicate.decisions": _unit("adjudicate", "check vote:tasks decide decided escalated"),
    "decision": _unit("decision", """open announce answer:waits interpret:tasks read-back:waits clarify:waits
        chat:waits withdraw confirm:waits record closed withdrawn"""),
    "remediation.ci-failure": _remediation("ci", """gather:job screen:tasks budget-check decide choose:tasks conservative
        rerun await-ci:waits apply-fix:tasks commit-fix:call:git.commit_and_push waiver-wait:waits"""),
    "remediation.analysis": _remediation("analysis", """gather:job screen:tasks budget-check decide choose:tasks
        conservative rerun await-analysis:waits apply-fix:tasks commit-fix:call:git.commit_and_push waiver-wait:waits"""),
    "remediation.review-findings": _remediation("review", """gather:job screen:tasks triage:tasks budget-check decide
        choose:tasks conservative rerun await-review:waits apply-fix:tasks commit-fix:call:git.commit_and_push
        waiver-wait:waits"""),
    "remediation.build-failure": _remediation("build", """gather:job budget-check decide choose:tasks conservative rerun
        await-build:job waiver-wait:waits"""),
    "remediation.merge-conflict": _remediation("merge", """gather:job budget-check decide choose:tasks conservative
        rerun:job apply-fix:tasks continue waiver-wait:waits"""),
    "remediation.qgate-findings": _remediation("qgate", """gather budget-check decide choose:tasks conservative
        waiver-wait:waits"""),
    "replan": _unit("replan", """gather review:tasks conservative apply await-prerequisite:waits integrate-base
        resolve-conflict:call:remediation.merge-conflict done reentered reauthor hand-back"""),
    "sanity-check": _unit("sanity", """run:job retry-wait:waits question:waits apply fix:tasks
        commit:call:git.commit_and_push passed passed-committed stepped-out"""),
    "ask.key-points": _unit("ask-key-points", "pass done"),
    "method.test-first": _unit("method-test-first", "order done"),
    "phase-1-init": _unit("init", "classify options:waits ready"),
    "phase-2-refine": _unit("refine", """analyze:tasks awaiting_answers:call:question builder-check:tasks
        hypothesis-refuted:tasks apply-narrowing qgate:tasks remediate-qgate:call:remediation.qgate-findings ready"""),
    "phase-3-outline": _unit("outline", """deep:tasks light:tasks light-gate awaiting_answers:call:question qgate:tasks
        remediate-qgate:call:remediation.qgate-findings gate review:call:question route-review"""),
    "phase-4-plan": _unit("plan", """derive-tasks order-tasks:call:method.test-first describe-tasks:tasks qgate:tasks
        remediate-qgate:call:remediation.qgate-findings revise-tasks:tasks"""),
    "phase-5-execute": _unit("execute", """worktree-init envelope-ready:tasks task-question:call:question
        chain-tail-commit:call:git.commit_and_push deliverable-build:job replan-check
        remediate-build:call:remediation.build-failure route-build-cause allocate-remediation
        remediation-commit:call:git.commit_and_push route-commit-cause replan:call:replan verify-sweep:job
        localise-sweep:job exit-barrier land:call:land"""),
    "phase-sanity-check": _unit("sanity", "check:call:sanity-check"),
    "phase-6-finalize": _unit("finalize", """adopt-pr adopt-blocked:waits settle-commit:call:git.commit_and_push next-step
        sync-baseline:job remediate-sync-conflict:call:remediation.merge-conflict simplify:tasks simplify-apply:tasks
        security-audit:tasks remediate-security-audit:call:remediation.review-findings self-review:tasks
        self-review-code:tasks remediate-self-review:call:remediation.review-findings architecture-refresh:job
        architecture-judgment:tasks pre-push-quality-gate:job remediate-build:call:remediation.build-failure
        push-barrier:call:git.commit_and_push create-pr:tasks open-pr:job concurrent-wait:waits restart-watch
        remediate-ci:call:remediation.ci-failure remediate-analysis:call:remediation.analysis
        remediate-review:call:remediation.review-findings review-window-wait:waits review-retrigger review-full-trigger
        allocate-remediation replan:call:replan step-failed adr-propose adr-author:tasks merge-gate
        sanity-recheck:call:sanity-check merge-lease:waits merge-lease-interrupted merge-sync
        remediate-merge-conflict:call:remediation.merge-conflict merge-evidence-wait:waits merge-barrier
        remediate-barrier:call:remediation.review-findings remediate-barrier-ci:call:remediation.ci-failure merge-dispatch
        merge-refused merge-queue-wait:waits merge-queue-exit land-message:tasks land-main:job land-files hand-back
        lessons-capture lessons-author:tasks plan-retrospective record-metrics print-phase-breakdown emit-landing
        emit-landing-failed archive-plan archive-unobserved:waits merged no-change handed-back returned reenter-execute
        loop-back-outline"""),
}
ROOT = _unit("phases", """init:phase:phase-1-init refine:phase:phase-2-refine outline:phase:phase-3-outline
    outline-rework:phase:phase-3-outline plan:phase:phase-4-plan execute:phase:phase-5-execute
    execute-land:phase:phase-5-execute execute-reentry:phase:phase-5-execute sanity-check:phase:phase-sanity-check
    finalize:phase:phase-6-finalize finalize-adopt:phase:phase-6-finalize finalize-hand-back:phase:phase-6-finalize
    finalize-post-run:phase:phase-6-finalize outline-light:phase:phase-3-outline
    outline-rework-light:phase:phase-3-outline plan-light:phase:phase-4-plan execute-light:phase:phase-5-execute
    execute-reentry-light:phase:phase-5-execute sanity-check-light:phase:phase-sanity-check
    finalize-light:phase:phase-6-finalize ask:call:ask.key-points ask-light:call:ask.key-points route
    route-light""") + _unit("", "completed handed_back returned plan.aborted")

# What the composition of this plan leaves out, with the engine's prune reason.
PRUNED = {
    **{f"phases.{name}": "other_lane" for name in (
        "execute-land", "finalize-adopt", "outline-light", "outline-rework-light", "plan-light", "execute-light",
        "execute-reentry-light", "sanity-check-light", "finalize-light", "ask-light", "route-light")},
    "outline.light": "other_lane", "outline.light-gate": "other_lane", "execute.land": "land_lane",
    "finalize.adopt-pr": "adopt", "finalize.adopt-blocked": "adopt", "finalize.land-message": "plan_default",
    "finalize.land-main": "plan_default", "finalize.land-files": "plan_default",
    "finalize.architecture-refresh": "posture", "finalize.architecture-judgment": "posture",
}
# Call sites of a phase that this plan never enters. The runtime expands them like every call; here they are served closed,
# because each of them repeats the whole phase (466 steps for `finalize`) without a figure in it.
NEVER_CALLED = {"phases.outline-rework", "phases.finalize-hand-back", "phases.finalize-post-run"}
FAILED_TERMINALS = {"git.stepped-out", "sanity.stepped-out", "finalize.handed-back", "finalize.returned", "handed_back",
                    "returned", "plan.aborted", "replan.hand-back"}
PHASE_OF = {"phases.outline-rework": "outline", "phases.execute-reentry": "execute"}


def phase_name(root_id):
    return PHASE_OF.get(root_id, root_id.removeprefix("phases."))


def instant(seconds):
    return (START + datetime.timedelta(seconds=seconds)).strftime("%Y-%m-%dT%H:%M:%SZ")


class Run:
    """Records a run. A `with` block is one visit of a state; what happens inside moves the clock."""

    def __init__(self, plan_id, start=0, seed=43):
        self.plan_id = plan_id
        # The queue has a sequence of its own, so that a wait for a slot moves nothing else of the run.
        self.random, self.slots = random.Random(seed), random.Random(seed + 1)
        self.start = self.now = start
        self.path = []
        self.visits, self.tasks, self.jobs, self.waits, self.steps = [], [], [], [], []
        self.holds, self.allocated, self.marks = [], [], {}
        self._queue = 0

    def tick(self, seconds):
        self.now += int(seconds)

    def mark(self, name, offset=0):
        self.marks[name] = self.now + int(offset)

    @contextlib.contextmanager
    def state(self, name, outcome="done", seconds=1):
        self.path.append(name)
        visit = {"node": "/".join(self.path), "name": name, "start": self.now, "end": None, "outcome": outcome}
        self.visits.append(visit)
        yield visit
        self.tick(seconds)
        visit["end"] = self.now
        self.path.pop()

    def auto(self, *names, seconds=1, outcome="done"):
        for name in names:
            with self.state(name, outcome, seconds):
                pass

    @contextlib.contextmanager
    def wait(self, reason, subject=None, expected=None, last_change=None):
        wait = {"id": f"W-{len(self.waits) + 1:03d}", "reason": reason, "node": "/".join(self.path), "start": self.now,
                "end": None, "subject": subject, "expected": expected, "last_change": last_change}
        self.waits.append(wait)
        yield wait
        wait["end"] = self.now

    def open_wait(self, reason, minutes, subject=None, expected=None, last_change=None, after=0):
        """A wait beside what follows: it starts `after` minutes from now and ends later."""
        with self.wait(reason, subject, expected, last_change) as wait:
            pass
        wait["start"] += after * 60
        wait["end"] = wait["start"] + int(minutes * 60)
        return wait

    def subject(self, kind, ident, title=None):
        """What a wait waits for: its kind and its address, and a title where the id says nothing."""
        links = {"job": f"/api/v1/plans/{self.plan_id}/jobs/{ident}", "decision": f"/api/v1/decisions/{ident}",
                 "task": f"/api/v1/plans/{self.plan_id}/tasks/{ident}/activity", "plan": f"/api/v1/plans/{ident}",
                 "hold": f"/api/v1/plans/{self.plan_id}/holds"}
        return {"kind": kind, "id": ident, "link": links.get(kind, ident)} | ({"title": title} if title else {})

    def job_beside(self, state, name, minutes, budget, wait_slot=0):
        """A job whose state the plan has left for other work: it runs on, and its node with it."""
        with self.state(state, "succeeded", 0) as visit:
            job = self.job(name, minutes, budget, wait_slot=wait_slot, advance=False)
        visit |= {"end": job["end"], "beside": True}
        return job

    def job(self, name, minutes, budget, outcome="success", reason="build", wait_slot=0, advance=True):
        """A job of the current state. With `advance=False` it runs beside what follows."""
        start, length = self.now, int((minutes + wait_slot) * 60)
        job = {"id": f"J-{len(self.jobs) + 1:03d}", "node": "/".join(self.path), "name": name, "start": start,
               "end": start + length, "budget": budget * 60, "outcome": outcome, "slot_until": start + int(wait_slot * 60)}
        self.jobs.append(job)
        if reason:
            self.waits.append({"id": f"W-{len(self.waits) + 1:03d}", "reason": reason, "node": job["node"], "start": start,
                               "end": start + length, "subject": self.subject("job", job["id"], name), "expected": None,
                               "last_change": None})
        if advance:
            self.now += length
        return job

    def task(self, role, minutes, model="sonnet-5.6", harness="claude", task_id=None, attempts=1, tokens=None, **facts):
        """One queue task of the current state, with the wait of the plan for it."""
        self._queue += 1
        minutes = max(0.3, minutes * self.random.uniform(0.85, 1.15))
        length = int(minutes * 60)
        used = tokens if tokens is not None else int(minutes * self.random.uniform(5200, 8800))
        # The plans beside it hold the slots now and then: the task then stands in the queue before a worker takes it.
        queued = min(150, int(length * self.slots.uniform(0.1, 0.4))) if self.slots.random() < 0.4 else 0
        task = {"id": task_id or f"QT-{self._queue:04d}", "node": "/".join(self.path), "role": role, "model": model,
                "harness": harness, "start": self.now, "end": self.now + length, "queued": self.now + queued,
                "attempts": attempts, "tokens": used, "measured": harness != "codex", **facts}
        self.tasks.append(task)
        with self.wait("model_job", self.subject("task", task["id"])):
            self.tick(length)
        return task

    def model(self, name, role, minutes, outcome="submitted", **facts):
        with self.state(name, outcome):
            self.task(role, minutes, **facts)

    def step(self, name, outcome="done"):
        self.steps.append({"step": f"default:{name}", "node": "/".join(self.path), "at": self.now, "outcome": outcome})

    def allocate(self, tasks):
        """The plan's tasks known from now on."""
        self.allocated.append((self.now, tasks))


class Cut:
    """What the runtime answers about a run at an instant; `unrecorded` names the reasons it writes no record for."""

    def __init__(self, run, at, ended=None, unrecorded=frozenset()):
        self.run, self.at, self.ended, self.unrecorded = run, at, ended, unrecorded
        self.visits = [v for v in run.visits if v["start"] <= at]
        self.open = [v for v in self.visits if v["end"] > at and "beside" not in v] if ended is None else []
        self.path = [v["node"] for v in self.open]
        self.by_node = {}
        for visit in self.visits:
            self.by_node.setdefault(visit["node"], []).append(visit)

    # --- shared helpers

    def _end(self, item):
        return self.at if item["end"] is None or item["end"] > self.at else item["end"]

    def _is_open(self, item):
        return self.ended is None and (item["end"] is None or item["end"] > self.at)

    def started(self, items):
        return [i for i in items if i["start"] <= self.at]

    def open_waits(self):
        return sorted((w for w in self.started(self.run.waits) if self._is_open(w)),
                      key=lambda w: (GROUPS.index(GROUP_OF[w["reason"]]), w["start"]))

    @property
    def current(self):
        return self.open[-1] if self.open else self.visits[-1]

    @property
    def phase(self):
        roots = [v for v in self.visits if "/" not in v["node"] and v["name"].startswith("phases.")
                 and dict((n, k) for n, k, _ in ROOT)[v["name"]] == "phase"]
        return phase_name(roots[-1]["name"])

    @property
    def phase_entered(self):
        return max(v["start"] for v in self.visits if "/" not in v["node"]
                   and v["name"].startswith("phases.") and phase_name(v["name"]) == self.phase)

    # --- the time of the plan (entry T-1; its form on the wire is still open)

    def rows(self):
        """The waits as they are recorded: the sleep of the machine stands in place of the wait it interrupts."""
        waits = self.started(self.run.waits)
        nights = [(w["start"], self._end(w)) for w in waits if w["reason"] == "asleep"]
        return [w | {"start": start, "end": end, "open": self._is_open(w)} for w in waits
                for start, end in _without((w["start"], self._end(w)), nights if w["reason"] != "asleep" else [])]

    def is_recorded(self, row):
        """A wait that is open is read from the state the plan stands in, whether or not a record will follow."""
        return row["open"] or row["reason"] not in self.unrecorded

    def split(self, spans):
        """Cuts the spans into their parts: each second counted once, in the first group that covers it.

        What only a wait without a record covers is `unmeasured` and names the reasons, never the runtime's own time.
        """
        queues = [(t["start"], min(t["queued"], self.at)) for t in self.started(self.run.tasks)]
        rows, seconds, queued, missing = self.rows(), dict.fromkeys([*GROUPS, "unmeasured"], 0), 0, set()
        for low, high in spans:
            inside = [r for r in rows if r["start"] < high and r["end"] > low]
            edges = {e for r in inside for e in (r["start"], r["end"])} | {e for queue in queues for e in queue}
            edges = sorted({low, high, *(e for e in edges if low < e < high)})
            for left, right in zip(edges, edges[1:]):
                over = [r for r in inside if r["start"] <= left and r["end"] >= right]
                known = [GROUPS.index(GROUP_OF[r["reason"]]) for r in over if self.is_recorded(r)]
                group = GROUPS[min(known)] if known else "unmeasured" if over else "runtime"
                seconds[group] += right - left
                if group == "unmeasured":
                    missing |= {r["reason"] for r in over}
                if group == "models" and any(start <= left and end >= right for start, end in queues):
                    queued += right - left
        more = {"models": {"queued_seconds": queued}, "unmeasured": {"reasons": sorted(missing)}}
        return [{"group": g, "seconds": s} | more.get(g, {}) for g, s in seconds.items() if s]

    def time(self, report=False):
        result = {"started_at": instant(self.run.start)}
        if self.ended is not None:
            result["ended_at"] = instant(self.at)
        result |= {"as_of": instant(self.at), "total_seconds": self.at - self.run.start}
        if not report and self.ended is None:
            result["now"] = {"node_id": self.current["node"], "entered_at": instant(self.current["start"]),
                             "waits": [self._wait(w) for w in self.open_waits()]}
        result["split"] = self.split([(self.run.start, self.at)])
        reasons = {}
        for row in filter(self.is_recorded, self.rows()):
            reasons.setdefault(row["reason"], []).append(row)
        result["reasons"] = [{"reason": reason, "seconds": _covered((r["start"], r["end"]) for r in rows),
                              "count": len({r["id"] for r in rows})} for reason, rows in reasons.items()]
        phases, spans = {}, []
        roots = [v for v in self.visits if "/" not in v["node"]]
        for index, visit in enumerate(roots):
            # The router and the asking variant between two phases belong to the phase that ended.
            is_phase = visit["name"].startswith("phases.") and visit["name"] not in ("phases.ask", "phases.route")
            name = phase_name(visit["name"]) if is_phase else spans[-1][0]
            end = roots[index + 1]["start"] if index + 1 < len(roots) else self.at
            spans.append((name, visit["start"], end, is_phase))
        for name, start, end, is_phase in spans:
            entry = phases.setdefault(name, {"runs": 0, "spans": []})
            entry["runs"] += is_phase
            entry["spans"].append((start, end))
        result["phases"] = [{"phase": n, "runs": p["runs"], "total_seconds": sum(e - s for s, e in p["spans"]),
                             "split": self.split(p["spans"])} for n, p in phases.items()]
        return result

    def _wait(self, wait):
        result = {"group": GROUP_OF[wait["reason"]], "reason": wait["reason"], "since": instant(wait["start"])}
        if wait["expected"]:
            result["expected_seconds"] = wait["expected"]
        if wait["last_change"] is not None:
            result["last_change"] = instant(min(self.at, wait["start"] + wait["last_change"]))
        if wait["subject"]:
            result["subject"] = wait["subject"]
        return result

    def short_time(self):
        """The short form for a row of running work."""
        waits = self.open_waits()
        result = {"state_entered_at": instant(self.current["start"])}
        if waits:
            first = self._wait(waits[0])
            result["wait"] = {k: first[k] for k in ("group", "reason", "since", "expected_seconds") if k in first}
        return result

    # --- the process

    def nodes(self, brief=False):
        """The process; the brief form of a neighbour holds only what the plan has entered."""
        kept = [s for s in ROOT if s[0] not in PRUNED]
        states = [s for s in kept if s[1] == "phase" and s[0] not in NEVER_CALLED] if brief else kept
        self.brief = brief
        nodes = [self._node((), state, root=True) for state in states]
        return nodes if brief else nodes + self._left_out()

    @staticmethod
    def _left_out():
        """What the composition left out. The engine lists it behind the root's own states, each part by its bare name."""
        owners = {state[0]: unit for unit, states in [("plan", ROOT), *UNITS.items()] for state in states}
        return [{"node_id": name, "title": name, "kind": "state", "unit": owners[name], "state": "not_in_plan",
                 "run_count": 0, "prune_reason": reason} for name, reason in PRUNED.items()]

    def _left_terminal(self, unit_path):
        """Whether the called unit ended, so that what it did not enter is not taken any more."""
        if not unit_path:
            return self.ended is not None
        visits = self.by_node.get("/".join(unit_path), [])
        return bool(visits) and not self._is_open(visits[-1])

    def _children(self, unit):
        if unit == "question":
            return UNITS["adjudicate.decisions"] + UNITS["decision"]
        return [state for state in UNITS.get(unit, []) if state[0] not in PRUNED]

    def _node(self, prefix, state, root=False, ended=False):
        name, kind, unit = state
        path = (*prefix, name)
        node_id = "/".join(path)
        visits = self.by_node.get(node_id, [])
        shown = {"call": "sub_workflow"}.get(kind, kind)
        node = {"node_id": node_id, "title": phase_name(name) if kind == "phase" else name, "kind": shown}
        if visits:
            node |= self._ran(name, visits)
        else:
            unreachable = ended or (root and self.ended is not None)
            node |= {"state": "not_taken" if unreachable else "planned", "run_count": 0}
        # A task tried again stands once, at its first place, with its last attempt.
        tasks = list({t["id"]: self._task(t) for t in self.started(self.run.tasks) if t["node"] == node_id}.values())
        tasks += self._waiting_tasks(node_id)
        if tasks:
            node["leaf_tasks"] = tasks
        jobs = [j for j in self.started(self.run.jobs) if j["node"] == node_id]
        if jobs:
            node["leaf_job"] = self._leaf_job(jobs[-1])
        waits = [w for w in self.open_waits() if w["node"] == node_id and GROUP_OF[w["reason"]] in ("external", "other_work")]
        if waits:
            node["waits_for"] = " · ".join(w["subject"]["title"] for w in waits)
        if unit and name not in NEVER_CALLED:
            over = self._left_terminal(path)
            children = [c for c in self._children(unit) if not self.brief or "/".join((*path, c[0])) in self.by_node]
            node["sub_nodes"] = [self._node(path, child, ended=over or ended) for child in children]
        return node

    def _ran(self, name, visits):
        last, open_now = visits[-1], self._is_open(visits[-1])
        if open_now:
            # Only the step that asks waits for the operator; the calls above it run on, as the engine derives it.
            waiting = any(w["reason"] == "operator_wait" and w["node"] == last["node"] for w in self.open_waits())
            state = "waiting_for_operator" if waiting else "running"
        else:
            state = "failed" if name in FAILED_TERMINALS or last["outcome"] in ("failed", "lost") else "done"
        result = {"state": state, "run_count": len(visits), "current_run": len(visits) if open_now else 0,
                  "duration_seconds": sum(self._end(v) - v["start"] for v in visits),
                  "first_entered_at": instant(visits[0]["start"]), "last_entered_at": instant(last["start"])}
        if len(visits) > 1 or not open_now:
            result["first_exited_at"] = instant(visits[0]["end"])
        if not open_now:
            result |= {"last_exited_at": instant(last["end"]), "outcome": last["outcome"]}
        return result

    def _task(self, task):
        running, lost = self._is_open(task), task.get("lost", False)
        result = {"task_id": task["id"], "role": task["role"], "harness": task["harness"], "model": task["model"],
                  "attempt": task["attempts"], "status": "running" if running else "failed" if lost else "done",
                  "duration_seconds": self._end(task) - task["start"],
                  "tokens_so_far": int(task["tokens"] * (self._end(task) - task["start"]) / (task["end"] - task["start"]))}
        if not running:
            result["outcome"] = "failure" if lost else "success"
        for member in ("title", "deliverable", "origin"):
            if member in task:
                result[member] = task[member]
        return result

    def _waiting_tasks(self, node_id):
        """The allocated tasks no worker has taken yet stand in the envelope of the run they belong to."""
        started = {t["id"] for t in self.started(self.run.tasks)}
        waiting = []
        for at, tasks in self.run.allocated:
            for task in tasks:
                if at <= self.at and self.ended is None and task["id"] not in started and task["node"] == node_id:
                    waiting.append({"task_id": task["id"], "role": task["role"], "harness": "claude", "model": "sonnet-5.6",
                                    "attempt": 0, "status": "planned", "title": task["title"],
                                    "deliverable": task["deliverable"], "origin": task["origin"]})
        return waiting

    def _leaf_job(self, job):
        running = self._is_open(job)
        result = {"kind": job["name"], "status": "running" if running else "done" if job["outcome"] == "success" else "failed",
                  "duration_seconds": self._end(job) - job["start"], "budget_seconds": job["budget"], "job_id": job["id"]}
        if running and job["slot_until"] > self.at:
            result |= {"status": "waits_slot", "waits_slot": True}
        if not running:
            result["outcome"] = "success" if job["outcome"] == "success" else "failure"
        return result

    # --- tasks, tokens, bounds, timeline

    def task_counts(self):
        """The tasks done and all of them, as the process shows them: a task tried again counts by its last attempt."""
        known = {t["id"] for at, tasks in self.run.allocated if at <= self.at for t in tasks}
        last = {t["id"]: self._task(t)["status"] for t in self.started(self.run.tasks)}
        return sum(last.get(task_id) == "done" for task_id in known), len(known)

    def tokens(self):
        tasks = self.started(self.run.tasks)
        measured = [t for t in tasks if t["measured"]]
        total = sum(self._task(t)["tokens_so_far"] for t in measured)
        output = total * 9 // 100
        return {"total": total, "input": total - output, "output": output, "floor": len(measured) < len(tasks),
                "tasks_total": len(tasks), "tasks_measured": len(measured), "none_yet": not tasks, "not_measured": False}

    def bounds(self):
        """The counters with their caps, and the open job and CI waits against their bounds."""
        def runs(suffix):
            return sum(1 for v in self.visits if v["node"].endswith(suffix))
        counters = [
            {"counter": "remediation.ci-failure.fix", "node_id": "phases.finalize/finalize.remediate-ci",
             "value": runs("finalize.remediate-ci/remediation-ci.fix-requested"), "cap": 3},
            {"counter": "remediation.ci-failure.retry", "node_id": "phases.finalize/finalize.remediate-ci",
             "value": runs("finalize.remediate-ci/remediation-ci.rerun"), "cap": 2},
            {"counter": "remediation.analysis.fix", "node_id": "phases.finalize/finalize.remediate-analysis",
             "value": runs("finalize.remediate-analysis/remediation-analysis.fix-requested"), "cap": 3},
            {"counter": "remediation.review-findings.loop_back", "node_id": "phases.finalize/finalize.remediate-review",
             "value": runs("finalize.remediate-review/remediation-review.fix-requested"), "cap": 3},
            {"counter": "outline_loop_back", "node_id": "phases.outline-rework", "value": runs("phases.outline-rework"),
             "cap": 2},
            {"counter": "replan", "node_id": "phases.execute/execute.replan", "value": runs("execute.replan"), "cap": 2},
        ]
        result = {"counters": counters}
        jobs = [j for j in self.started(self.run.jobs) if self._is_open(j)]
        if jobs:
            result["running_jobs"] = [{"job_id": j["id"], "node_id": j["node"], "kind": j["name"],
                                       "elapsed_seconds": self.at - j["start"], "budget_seconds": j["budget"]} for j in jobs]
        waits = [w for w in self.open_waits() if w["expected"]]
        if waits:
            result["open_waits"] = [{"wait_id": w["id"], "node_id": w["node"], "reason": w["reason"],
                                     "elapsed_seconds": self.at - w["start"], "expected_seconds": w["expected"]}
                                    for w in waits]
        return result

    def timeline(self, page=60):
        """The newest page. An entry of something open stands at its start and says so."""
        entries = []

        def add(at, kind, node, **members):
            entries.append((at, {"at": instant(at), "kind": kind, "node_id": node, **members}))

        for visit in self.visits:
            if self._is_open(visit):
                add(visit["start"], "state", visit["node"], open=True)
            else:
                add(visit["end"], "state", visit["node"], outcome=visit["outcome"],
                    duration_seconds=visit["end"] - visit["start"])
        for step in self.run.steps:
            if step["at"] <= self.at:
                add(step["at"], "step", step["node"], step=step["step"], outcome=step["outcome"])
        for job in self.started(self.run.jobs):
            facts = {"job_id": job["id"], "job": job["name"], "budget_seconds": job["budget"]}
            if self._is_open(job):
                add(job["start"], "job", job["node"], open=True, **facts)
            else:
                add(job["end"], "job", job["node"], outcome=job["outcome"], duration_seconds=job["end"] - job["start"], **facts)
        for task in self.started(self.run.tasks):
            facts = {"queue_task_id": task["id"], "role": task["role"], "attempt": task["attempts"]}
            if self._is_open(task):
                add(task["start"], "task", task["node"], open=True, **facts)
            else:
                add(task["end"], "task", task["node"], outcome="lost" if task.get("lost") else "submitted",
                    duration_seconds=task["end"] - task["start"], **facts)
        for wait in self.open_waits():
            add(wait["start"], "wait", wait["node"], open=True, **_wait_facts(wait))
        for row in filter(self.is_recorded, self.rows()):
            if not row["open"]:
                add(row["end"], "wait", row["node"], duration_seconds=row["end"] - row["start"], **_wait_facts(row))
        for hold in self.started(self.run.holds):
            add(hold["start"], "hold", hold["node"], hold_id=hold["id"], hold=hold["kind"], change="opened", tried=hold["tried"])
            if not self._is_open(hold):
                add(hold["end"], "hold", hold["node"], hold_id=hold["id"], hold=hold["kind"], change="closed",
                    duration_seconds=hold["end"] - hold["start"])
        entries.sort(key=lambda entry: entry[0])
        newest = entries[-page:]
        kept = {id(entry) for entry in newest}
        # What is open stays on the newest page however long ago it began.
        ahead = [entry for entry in entries if entry[1].get("open") and id(entry) not in kept]
        result = {"entries": [entry for _, entry in ahead + newest], "total": len(entries)}
        if len(entries) > len(ahead) + len(newest):
            result["older"] = f"before-{len(entries) - len(newest):04d}"
        return result


def _wait_facts(wait):
    expected = {"expected_seconds": wait["expected"]} if wait["expected"] else {}
    return {"wait_id": wait["id"], "reason": wait["reason"], **expected}


def _covered(spans):
    """The seconds at least one of the spans covers."""
    total, reach = 0, float("-inf")
    for start, end in sorted(spans):
        start = max(start, reach)
        if end > start:
            total += end - start
            reach = end
    return total


def _without(span, holes):
    """The parts of a span that lie outside the holes."""
    parts, (low, high) = [], span
    for start, end in sorted(holes):
        if start < high and end > low:
            parts.append((low, start))
            low = end
    return [(start, end) for start, end in [*parts, (low, high)] if end > start]
