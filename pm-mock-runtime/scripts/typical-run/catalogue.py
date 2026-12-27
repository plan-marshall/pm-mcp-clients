#
# Copyright © 2026-present Oliver Wolff
#
# SPDX-License-Identifier: LicenseRef-Proprietary
#
# All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
# No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
# the root of this repository.
#
"""The states of the engine, read from the list the test checks the scenario against (`engine-state-catalogue.txt`)."""
import pathlib
import re
from typing import NamedTuple

LIST = pathlib.Path(__file__).resolve().parents[2] / "src/test/resources/engine-state-catalogue.txt"
# Jobs of the engine that do nothing but wait and whose name does not say so.
WAITING_JOBS = frozenset(("merge-lease", "adopt-blocked", "archive-unobserved"))


class State(NamedTuple):
    """One state: `detail` is the unit a call runs, the roles of a model, or the class of a terminal."""
    name: str
    unit: str
    kind: str
    detail: str
    exits: dict

    @property
    def units(self):
        """The units that run in a call. A question is adjudicated before it is asked."""
        if self.kind != "call":
            return ()
        return ("adjudicate.decisions", "decision") if self.detail == "decision" else (self.detail,)

    @property
    def phase(self):
        """The phase a state of the plan runs, and none for the steps between two phases."""
        found = re.fullmatch(r"phase-(?:\d-)?(.+)", self.detail)
        return found and found[1]

    @property
    def node_kind(self):
        """What a node of this state is for the clients (`ProcessNode`)."""
        if self.kind == "call":
            return "phase" if self.phase else "sub_workflow"
        if self.kind in ("job", "composite_job"):
            job = self.name.partition(".")[2]
            waits = job in WAITING_JOBS or job.endswith("-wait") or job.startswith("await-") and job != "await-build"
            return "waits" if waits else "job"
        return {"model": "tasks", "operator_wait": "waits"}.get(self.kind, "state")


def _read():
    """The states of each unit in their order, and the states each unit is entered at."""
    units, entries = {}, {}
    for line in LIST.read_text(encoding="utf-8").splitlines():
        if not line or line.startswith("#"):
            continue
        cells = line.split(" | ")
        if line.startswith("unit "):
            unit = cells[0].removeprefix("unit ")
            units[unit], entries[unit] = [], cells[1].split()
        else:
            kind, _, detail = cells[1].partition(" ")
            ways = (way.partition(">") for way in cells[2].split(" ; "))
            exits = {outcome: targets.split(",") for outcome, _, targets in ways}
            units[unit].append(State(cells[0], unit, kind, detail, exits))
    return units, entries


UNITS, ENTRIES = _read()
STATES = {state.name: state for states in UNITS.values() for state in states}

# What the composition of the large plan leaves out, with the engine's reason: from its start on what the plan was set
# to go without and the variants it does not take, and once its outline stands the parts of the ways it did not take.
LEFT_OUT = {
    "start": {
        "finalize.land-files": "plan_default", "finalize.adr-propose": "posture", "finalize.adr-author": "posture",
        "finalize.plan-retrospective": "posture", "outline.review": "plan_default",
        "phases.ask/ask.every-phase": "plan_default", "phases.ask/ask.key-points": "plan_default",
        "plan.order-tasks/method.tests-after": "plan_default"},
    "outline": dict.fromkeys((
        "phases.execute-land", "phases.finalize-adopt", "phases.outline-light", "phases.outline-rework-light",
        "phases.plan-light", "phases.execute-light", "phases.execute-reentry-light", "phases.sanity-check-light",
        "phases.finalize-light", "phases.ask-light", "phases.route-light", "outline.light", "outline.light-gate",
        "execute.land", "finalize.adopt-pr", "finalize.adopt-blocked"), "other_lane")}


def owner(name):
    """The unit that declares a part: a variant that is not taken is named by its call and itself."""
    return STATES[name].unit if name in STATES else name.rpartition("/")[2]
