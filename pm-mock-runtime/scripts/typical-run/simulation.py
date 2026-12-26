#
# Copyright © 2026-present Oliver Wolff
#
# SPDX-License-Identifier: LicenseRef-Proprietary
#
# All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
# No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
# the root of this repository.
#
"""A plan that runs: its states are played one after the other, each only where the engine's list allows it.

What is played is recorded as visits, tasks, jobs, waits, holds and firings, in seconds since the start of the large
plan. Every answer of the scenario is a cut of that one record at an instant (`cut.py`), so the answers cannot
contradict each other. All plans run on one machine: they share its build slot and its night.
"""
import contextlib
import datetime
import hashlib
import itertools
import random
import re

from catalogue import ENTRIES, STATES

START = datetime.datetime(2026, 11, 2, 7, 5, tzinfo=datetime.UTC)
MINUTE = 60

# The states in which the runtime runs a job that has a record: its kind and its budget in minutes. A job of the list
# that is not named here only waits, or is a few calls of the runtime.
JOBS = {
    "execute.deliverable-build": ("build", 20), "execute.verify-sweep": ("build", 45), "sanity.run": ("build", 15),
    "finalize.pre-push-quality-gate": ("build", 30), "finalize.sync-baseline": ("git", 10),
}
FAILED = frozenset(("failed", "red"))

OPUS, SONNET, HAIKU = ("claude", "opus-5.6"), ("claude", "sonnet-5.6"), ("claude", "haiku-5.5")
CODEX = ("codex", "gpt-5.3")
# Who works in a role. The harness of the second reader and of the second vote reports no tokens.
WORKERS = {
    "implement": SONNET, "pr-author": SONNET, "lessons": SONNET, "review-simplify": SONNET, "commit-message": HAIKU,
    "screener": HAIKU, "review-code": CODEX, "quorum-b": CODEX,
}



def exact(seconds):
    """Seconds with at most three decimals, as the wire has them, and without any where the instant is a whole one."""
    seconds = round(seconds, 3)
    return int(seconds) if seconds == int(seconds) else seconds


_STEP = re.compile(r"([a-z-]+)(?:\[([a-z_-]+)\])?(?::([\d.]+))?")


class Machine:
    """What the plans share: one build slot, and the night in which the machine sleeps."""

    def __init__(self):
        self.builds, self.night = [], None

    def slot(self, at, seconds):
        """When a build of this length gets the slot: at once, or in the first gap that is long enough for it."""
        start = at
        for low, high in sorted(self.builds):
            if start + seconds <= low:
                break
            start = max(start, high)
        self.builds.append((start, start + seconds))
        return start


class Run:
    """The record of one plan.

    A frame per open unit holds the states that may come next and the outcome the unit ended with.
    """

    def __init__(self, plan_id, machine, start=0, seed=43, pace=1, own_steps=(1,)):
        self.plan_id, self.machine, self.start, self.now = plan_id, machine, start, start
        # How long the steps the runtime takes itself last, one after the other.
        self.own_steps = itertools.cycle(own_steps)
        # A small change is read and judged faster than the large one.
        self.pace = pace
        # The queue has a sequence of its own, so that a wait for a model slot changes nothing else of the run.
        self.random, self.slots = random.Random(seed), random.Random(seed + 1)
        self.visits, self.history, self.tasks, self.attempts, self.jobs, self.waits = [], [], [], [], [], []
        self.firings, self.holds, self.allocated, self.decisions, self.replans = [], [], [], [], []
        self.marks, self.marks_in_task, self.outcome = {}, {}, None
        self._path, self._frames, self._named = [], [{"next": ENTRIES["plan"], "ended": None}], 0
        self.phase, self.events, self._is_composed = None, [(start, "start")], True

    # --- the clock

    def tick(self, seconds):
        """Moves the clock. What waits while the machine sleeps takes the night longer."""
        night = self.machine.night
        if night and self.now <= night[0] < self.now + seconds:
            self._sleeps(night)
            seconds += night[1] - night[0]
        self.now = exact(self.now + seconds)

    def until(self, instant):
        """Waits up to an instant, through the night where it lies between."""
        if instant < self.now:
            raise ValueError(f"{self.plan_id} is {self.now - instant} s late at {self.place}")
        night = self.machine.night
        if night and self.now <= night[0] < instant:
            self._sleeps(night)
        self.now = exact(instant)

    def sleep(self, hour, minute):
        """The machine falls asleep and wakes at this time of the day (UTC); every plan on it sleeps with it."""
        now = START + datetime.timedelta(seconds=self.now)
        wakes = now.replace(hour=hour, minute=minute, second=0)
        wakes += datetime.timedelta(days=wakes <= now)
        self.machine.night = (self.now, self.now + int((wakes - now).total_seconds()))
        self._sleeps(self.machine.night)
        self.now = self.machine.night[1]

    def _sleeps(self, night):
        self.beside("asleep", *night)

    def _busy(self, seconds):
        """Moves the clock for work: nothing that works reaches into the night."""
        night = self.machine.night
        if night and self.now < night[1] and self.now + seconds > night[0]:
            raise ValueError(f"{self.plan_id} works while the machine sleeps, at {self.place}")
        self.now = exact(self.now + seconds)

    def mark(self, name, minutes=0):
        """Names an instant a state of the scenario is cut at."""
        self.marks[name] = self.now + int(minutes * MINUTE)

    # --- the states

    def _enter(self, name):
        allowed = self._frames[-1]["next"]
        if name not in allowed:
            raise ValueError(f"{self.plan_id}: {name} cannot follow in {self.place}, only {allowed}")
        self._path.append(name)
        self._find_phase()
        visit = {"node": self.place, "name": name, "start": self.now, "end": None, "outcome": None}
        self.visits.append(visit)
        self._log("entered", visit)
        if not self._is_composed:
            self._compose()
        return visit

    def _find_phase(self):
        """The phase the engine files the records of the plan under: the one it runs, between two phases the last one.

        The step that calls a phase belongs to it where it has its name, as `phases.execute` does. A step of another
        name, as `phases.execute-reentry`, still belongs to the phase before; the states it calls do not.
        """
        root = STATES[self._path[0]]
        if root.phase and (len(self._path) > 1 or root.name == f"phases.{root.phase}"):
            self.phase = root.detail

    def _leave(self, visit, outcome):
        exits = STATES[visit["name"]].exits
        if outcome is None and len(exits) == 1:
            outcome = next(iter(exits))
        if outcome not in exits:
            raise ValueError(f"{self.plan_id}: {visit['node']} cannot leave with {outcome}, only with {list(exits)}")
        ended = next((target[1:] for target in exits[outcome] if target.startswith("=")), None)
        self._frames[-1] |= {"next": [] if ended else exits[outcome], "ended": ended}
        visit |= {"outcome": None if outcome == "-" else outcome}
        self._path.pop()
        if ended and not self._path:
            # The last state of the plan is entered and never left.
            self.outcome = ended
            return
        visit["end"] = self.now
        self._log("left", visit, visit["outcome"], self.now - visit["start"])

    def _log(self, kind, visit, outcome=None, seconds=None):
        self.history.append({"kind": kind, "at": self.now, "node": visit["node"], "phase": self.phase,
                             "outcome": outcome, "seconds": seconds})

    @contextlib.contextmanager
    def within(self, name, outcome=None):
        """A state in which the plan waits: what happens inside moves the clock."""
        visit = self._enter(name)
        yield visit
        self._leave(visit, outcome)

    @contextlib.contextmanager
    def call(self, name):
        """A state that calls a unit. It leaves with the outcome the unit ended with."""
        visit = self._enter(name)
        self._log("called", visit)
        self._frames.append({"next": ENTRIES[STATES[name].units[0]], "ended": None})
        yield visit
        frame = self._frames.pop()
        if frame["ended"] is None:
            raise ValueError(f"{self.plan_id}: {visit['node']} has not ended, one of {frame['next']} would follow")
        self._find_phase()
        self._log("returned", visit, frame["ended"])
        self._leave(visit, frame["ended"])

    def state(self, name, outcome=None, minutes=None):
        """One visit of a state that calls nothing: a model works, a job runs, or the runtime itself is busy."""
        with self.within(name, outcome):
            if STATES[name].kind == "model":
                self.work(STATES[name].detail.split(","), minutes)
            elif name in JOBS:
                self.job(*JOBS[name], minutes, failed=outcome in FAILED)
            else:
                self.tick(int(minutes * MINUTE) if minutes else next(self.own_steps))

    def play(self, prefix, steps):
        """Plays states of one unit, each as `name[outcome]:minutes`, without the outcome where there is only one."""
        for step in steps.split():
            name, outcome, minutes = _STEP.fullmatch(step).groups()
            self.state(f"{prefix}.{name}", outcome, float(minutes) if minutes else None)

    @contextlib.contextmanager
    def step(self, name, outcome="done"):
        """One firing of a step of the landing: it opens with the first state of the step and names what ran in it."""
        firing = {"step": f"default:{name}", "start": self.now, "end": None, "outcome": outcome, "by": {},
                  "loop_back": sum(visit["name"].startswith("phases.execute-reentry") for visit in self.visits)}
        self.firings.append(firing)
        jobs, attempts = len(self.jobs), len(self.attempts)
        yield firing
        ran = [{"job_id": job["id"]} for job in self.jobs[jobs:jobs + 1]]
        ran += [{"queue_task_id": attempt["id"]} for attempt in self.attempts[attempts:attempts + 1]]
        firing |= {"end": self.now, "by": {key: ident for member in ran for key, ident in member.items()}}

    def event(self, name):
        """The composition of the plan changes: its instance has a new version from now on.

        The timeline shows it at once where the operator made the change, else with the next state the plan enters.
        """
        self.events.append((self.now, name))
        self._is_composed = False
        if name == "override":
            self._compose()

    def _compose(self):
        self._is_composed = True
        self._log("instance", {"node": "/".join([*self._path[:-1], "plan"])})

    def decided(self, decision, visit, asked, by):
        """A question is answered. The state that asked it says in which role."""
        self.decisions.append({"id": decision, "node": visit["node"], "asked": asked, "answered": self.now, "by": by})

    def replanned(self, trigger, change):
        self.replans.append({"trigger": trigger, "at": self.now, "change": change})

    @property
    def place(self):
        """Where the plan stands."""
        return "/".join(self._path)

    # --- work, jobs and waits

    def _name(self, prefix):
        self._named += 1
        return f"{prefix}-{hashlib.sha256(f'{self.plan_id}:{prefix}:{self._named}'.encode()).hexdigest()[:16]}"

    def _seconds(self, minutes):
        return max(20, int(minutes * self.pace * MINUTE * self.random.uniform(0.85, 1.15)))

    def _slot_wait(self, seconds):
        """The plans beside it hold the model slots now and then: the task then waits before a worker takes it."""
        return min(150, int(seconds * self.slots.uniform(0.1, 0.4))) if self.slots.random() < 0.4 else 0

    def _task(self, task_id, role, seconds, taken, result, **facts):
        harness, model = WORKERS.get(role, OPUS)
        tokens = int(seconds / MINUTE * self.random.uniform(5200, 8800))
        task = {"id": task_id, "node": self.place, "role": role, "harness": harness, "model": model, "attempt": 1,
                "offered": self.now, "start": exact(taken), "end": exact(taken + seconds), "result": result,
                "tokens": None if harness == "codex" else tokens, **facts}
        self.tasks.append(task)
        return task

    def work(self, roles, minutes):
        """A model works in the current state, two at once where the state has two roles; the plan waits for them."""
        seconds = self._seconds(minutes)
        taken = self.now + self._slot_wait(seconds)
        tasks = [self._task(self._name("qt"), role, seconds, taken, "submitted") for role in roles]
        self.attempts += [task | {"re_offers": 0} for task in tasks]
        with self.wait("model_job", self.subject("task", tasks[0]["id"])):
            self._busy(taken + seconds - self.now)

    def work_on(self, *pieces):
        """One worker does tasks of the plan one after the other, each as (task, minutes, result).

        A worker that is lost is replaced: the queue offers the same task again. With a question or a task that
        cannot be done its work ends, and it goes on in a task of its own.
        """
        name, re_offers, began, free = self._name("qt"), 0, self.now, None
        for task, minutes, result in pieces:
            seconds = self._seconds(minutes)
            taken = free or self.now + self._slot_wait(seconds)
            tries = sum(done["id"] == task["id"] for done in self.tasks) + 1
            shown = {key: task[key] for key in ("title", "deliverable", "origin")}
            done = self._task(task["id"], "implement", seconds, taken, result, **shown | {"attempt": tries})
            if task["id"] in self.marks_in_task:
                state, after = self.marks_in_task.pop(task["id"])
                self.marks[state] = taken + after * MINUTE
            with self.wait("model_job", self.subject("task", task["id"])):
                self._busy(taken + seconds - self.now)
            free = self.now
            if result == "lost" or pieces[-1][0] is task:
                self.attempts.append(done | {"id": name, "offered": began, "re_offers": re_offers})
                began, free, re_offers = self.now, None, re_offers + 1
        return done

    def job(self, kind, budget, minutes, failed=False):
        """A job of the current state. A build first waits for the slot; its budget runs from its start."""
        seconds = int(minutes * MINUTE)
        start = self.machine.slot(self.now, seconds) if kind == "build" else self.now
        job = self._job(kind, budget, self.now, start, start + seconds, failed)
        with self.wait(kind, self.subject("job", job["id"], kind)):
            self._busy(job["end"] - self.now)

    def build_of(self, task, after, minutes, budget):
        """A build the worker of a task started. It is a job of its own and runs on when the task has ended."""
        queued = task["start"] + after * MINUTE
        start = self.machine.slot(queued, minutes * MINUTE)
        return self._job("build", budget, queued, start, start + minutes * MINUTE, node=task["node"], beside=True)

    def _job(self, kind, budget, queued, start, end, failed=False, **facts):
        job = {"id": self._name(kind[0]), "node": self.place, "kind": kind, "queued": queued, "start": exact(start),
               "end": exact(end), "budget": budget * MINUTE, "failed": failed, "beside": False, **facts}
        self.jobs.append(job)
        return job

    @contextlib.contextmanager
    def wait(self, reason, subject=None, expected=None, last_change=None):
        wait = self.beside(reason, self.now, None, subject, expected, last_change)
        yield wait
        wait["end"] = self.now

    def beside(self, reason, start, end, subject=None, expected=None, last_change=None):
        """A wait with a span of its own, beside whatever else happens."""
        wait = {"id": f"W-{len(self.waits) + 1:03d}", "reason": reason, "node": self.place, "start": exact(start),
                "end": None if end is None else exact(end), "phase": self.phase, "subject": subject,
                "expected": expected, "last_change": last_change}
        self.waits.append(wait)
        return wait

    def subject(self, kind, ident, title=None):
        """What a wait waits for: its kind and its address, and a title where the id says nothing."""
        own = f"/api/v1/plans/{self.plan_id}"
        # A job has no address of its own: it stands in the process of its plan.
        links = {"job": f"{own}/process", "decision": f"/api/v1/decisions/{ident}", "hold": f"{own}/holds",
                 "task": f"{own}/tasks/{ident}/activity", "plan": f"/api/v1/plans/{ident}"}
        return {"kind": kind, "id": ident, "link": links.get(kind, ident)} | ({"title": title} if title else {})

    def allocate(self, root, origin, made):
        """New tasks of the plan, each as (deliverable, title, minutes), in the envelope of the run that does them."""
        first = sum(len(tasks) for _, tasks in self.allocated) + 1
        harness, model = WORKERS["implement"]
        shared = {"node": f"{root}/execute.envelope-ready", "origin": origin, "role": "implement", "harness": harness,
                  "model": model}
        tasks = [shared | {"id": f"TASK-{first + index:03d}", "title": title, "deliverable": f"D{deliverable}",
                           "minutes": minutes} for index, (deliverable, title, minutes) in enumerate(made)]
        self.allocated.append((self.now, tasks))
        return tasks
