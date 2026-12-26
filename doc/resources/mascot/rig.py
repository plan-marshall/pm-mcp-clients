"""The skeleton: where the joints of a candidate lie, and the settings that make a pose.

"Left" and "right" mean the left and the right of the picture. Places of a pose are given in shares of the body, so
that one pose fits every candidate: `x` in half widths of the belly from the middle, `z` from 0 at the hips to 1 at the
neck.
"""

from collections.abc import Mapping
from dataclasses import dataclass, field

import numpy as np

import shapes
from shapes import Array


@dataclass(frozen=True, slots=True)
class Arm:
    """How one arm is held."""

    at: tuple[float, float] = (1.1, 0.02)  # the wrist, in shares of the body
    paw: str = 'relax'  # a shape of paws.SHAPES
    turn: float = -90.0  # where the fingers point: 0 right, 90 up, 180 left
    flip: bool = False  # the thumb on the other side
    to_head: bool = False  # `at` is in shares of the head: half its width, and its height from the chin
    hang: float | None = None  # instead of `at`: the arm hangs, this many degrees away from the body
    reach: float = 1.0  # below 1 the arm comes toward the viewer and looks shorter
    elbow: float = 1.0  # 1 bends away from the body, -1 toward it
    front: bool = True  # in front of the body, or behind it
    over_head: bool = False  # the paw lies over the head
    grip: bool = False  # the paw holds the edge of the clipboard; `at` is then in halves of the clipboard


@dataclass(frozen=True, slots=True)
class Board:
    """How the clipboard is held."""

    at: tuple[float, float] = (-0.82, 0.47)
    roll: float = -5.0
    back: bool = False  # its back faces the viewer
    ticks: int = 4
    size: float = 1.0
    squeeze: float = 1.0  # below 1 it is turned away and looks narrower
    behind_arm: bool = False
    behind_body: bool = False


@dataclass(frozen=True, slots=True)
class Pose:
    """All settings of one pose; the defaults are the source picture's."""

    left: Arm = field(default_factory=Arm)
    right: Arm = field(default_factory=Arm)
    board: Board | None = field(default_factory=Board)
    turn: float = 0.0
    lean: float = 0.0
    bow: float = 0.0
    shoulders: float = 0.0
    head_turn: float = 0.0
    head_tip: float = 0.0
    head_bow: float = 0.0
    hat_tip: float = 0.0
    hat_shift: tuple[float, float] = (0.0, 0.0)
    star_on_hat: bool = True
    star_in_paw: str = ''  # 'left' or 'right'
    look: tuple[float, float] = (0.0, 0.0)
    lids: float = 0.0
    brow_left: tuple[float, float] = (0.0, 0.0)  # raised by, tipped by
    brow_right: tuple[float, float] = (0.0, 0.0)
    smile: float = 1.0
    mouth_width: float = 1.0
    mouth_open: float = 0.0
    mouth_tip: float = 0.0
    feet: tuple[float, float] = (0.0, 0.0)


SOURCE_POSE = Pose(
    left=Arm(at=(-1.18, 0.0), paw='grip', turn=0, elbow=0.0, grip=True),
    right=Arm(at=(0.47, 0.42), paw='point', turn=176, flip=True, reach=0.67),
    turn=-6,
    head_turn=6,
    head_tip=2,
)
PLAIN_POSE = Pose(
    left=Arm(hang=17, paw='relax', turn=-80, reach=0.88),
    right=Arm(hang=17, paw='relax', turn=-100, flip=True, reach=0.88),
    board=None,
)


class Skeleton:
    """The joints of one candidate in one pose."""

    def __init__(self, v: Mapping[str, float], pose: Pose) -> None:
        self.v = v
        self.pose = pose
        self.hip = v['leg_len']
        self.neck = self.hip + v['torso_h']
        self.chin = self.neck - v['sink']
        self.whole = shapes.matrix(yaw=pose.turn)
        self.body = self.whole @ shapes.matrix(roll=pose.lean, pitch=pose.bow, about=(0, 0, self.hip))
        self.head = self.body @ shapes.matrix(
            yaw=pose.head_turn, roll=pose.head_tip, pitch=pose.head_bow, about=(0, 0, self.chin + 0.25 * v['head_h'])
        )

        # a cartoon cheats: drawn parts follow a turn to the side by sliding, and keep their form
        self.slide = float(np.sin(np.radians(pose.turn + pose.head_turn)))
        self.head_still = shapes.matrix(roll=pose.lean, pitch=pose.bow, about=(0, 0, self.hip)) @ shapes.matrix(
            roll=pose.head_tip, pitch=pose.head_bow, about=(0, 0, self.chin + 0.25 * v['head_h'])
        )

    def place(self, at: tuple[float, float]) -> Array:
        """Turn a place in shares of the body into one in the picture."""
        return shapes.apply(self.body, (at[0] * self.v['belly_w'], 0, self.hip + at[1] * self.v['torso_h']))

    def shoulder(self, side: int) -> Array:
        """The joint of an arm; `side` is -1 on the left and 1 on the right."""
        x = side * (self.v['shoulder_w'] + 0.12 * self.v['arm_w'])
        z = self.neck - 0.10 * self.v['torso_h'] - 0.55 * self.v['arm_w'] + self.pose.shoulders
        return shapes.apply(self.body, (x, 0, z))

    def wrist(self, shoulder: Array, side: int, arm: Arm) -> Array:
        """The joint of a paw that does not hold the clipboard."""
        if arm.to_head:
            z = self.chin + arm.at[1] * self.v['head_h']
            return shapes.apply(self.head, (arm.at[0] * self.v['head_w'], 0, z))
        if arm.hang is None:
            return self.place(arm.at)
        angle = np.radians(arm.hang) + side * np.radians(self.pose.lean)
        return shoulder + self.v['arm_len'] * arm.reach * 0.955 * np.array([side * np.sin(angle), 0, -np.cos(angle)])

    def elbow(self, shoulder: Array, wrist: Array, side: int, arm: Arm) -> Array:
        """Bend the arm between two joints; an arm that is too short stretches, as in a cartoon."""
        reach = wrist - shoulder
        reach[1] = 0
        far = float(np.linalg.norm(reach))
        half = self.v['arm_len'] * arm.reach / 2
        out = np.sqrt(max(half**2 - (far / 2) ** 2, 0.0))
        out = min(out, 0.95 * half)
        away = np.array([-reach[2], 0, reach[0]]) / max(far, 1e-6)
        if away[0] * side < 0:
            away = -away
        return (shoulder + wrist) / 2 + away * out * arm.elbow
