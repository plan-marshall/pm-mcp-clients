"""The skeleton: where the joints of a candidate lie, and the settings that make a pose.

"Left" and "right" mean the left and the right of the picture. Places of a pose are given in shares of the body, so
that one pose fits every candidate: `x` in half widths of the belly from the middle, `z` from 0 at the hips to 1 at the
neck.
"""

import importlib.util
from collections.abc import Mapping
from dataclasses import dataclass, field
from pathlib import Path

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
    hang: float | None = None  # instead of `at`: the upper arm hangs, this many degrees away from the body
    bend: float = 24.0  # with `hang`: how far the forearm turns back toward the body
    near: float = 0.0  # how far the wrist comes toward the viewer, in units; the arm then looks shorter
    elbow: float | None = None  # where the elbow points in the picture: 0 right, 90 up; without it down and outward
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
    brow_len: float = 1.0
    smile: float = 1.0
    mouth_width: float = 1.0
    mouth_open: float = 0.0
    mouth_tip: float = 0.0
    feet: tuple[float, float] = (0.0, 0.0)


SOURCE_POSE = Pose(
    left=Arm(at=(-1.18, 0.0), paw='grip', turn=0, grip=True),
    right=Arm(at=(0.47, 0.42), paw='point', turn=176, flip=True),
    turn=-6,
    head_turn=6,
    head_tip=2,
)
PLAIN_POSE = Pose(
    left=Arm(hang=20, paw='relax', turn=-82),
    right=Arm(hang=20, paw='relax', turn=-98, flip=True),
    board=None,
)


def poses(more: Path | None = None) -> dict[str, Pose]:
    """Return every pose by its name; `more` is a second folder with poses that are only tried."""
    found = {'source': SOURCE_POSE, 'plain': PLAIN_POSE}
    tried = more.glob('*.py') if more else ()
    for file in sorted([*(Path(__file__).resolve().parent / 'poses').glob('*.py'), *tried]):
        spec = importlib.util.spec_from_file_location(f'pose_{file.stem}', file)
        module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        found[file.stem.replace('_', '-')] = module.POSE
    return found


class Skeleton:
    """The joints of one candidate in one pose."""

    def __init__(self, v: Mapping[str, float], pose: Pose) -> None:
        self.v = v
        self.pose = pose
        self.hip = v['leg_len']
        self.missing: dict[int, float] = {}  # by how much an arm is too short for its pose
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

    def shoulder(self, side: int, wrist: Array | None = None) -> Array:
        """The joint of an arm; `side` is -1 on the left and 1 on the right. A raised arm lifts it a little."""
        x = side * (self.v['shoulder_w'] + 0.24 * self.v['arm_w'])
        z = self.neck - 0.10 * self.v['torso_h'] - 0.75 * self.v['arm_w'] + self.pose.shoulders
        joint = shapes.apply(self.body, (x, 0, z))
        if wrist is not None:
            raised = float(np.clip((wrist[2] - joint[2]) / self.v['arm_len'], 0, 0.6))
            joint = joint + np.array([side * 0.45 * raised, 0, 0.65 * raised])
        return joint

    def arm(self, side: int, wrist: Array | None = None) -> tuple[Array, Array, Array]:
        """Shoulder, elbow and wrist of an arm.

        Upper arm and forearm are equally long in every pose. The elbow follows from the wrist, on the side it can
        bend to; a wrist that lies too far away is drawn in until the arm reaches it.

        Args:
            side: -1 for the left arm, 1 for the right one.
            wrist: Where the wrist is, for a paw that holds the clipboard by its edge.
        """
        arm = self.pose.left if side < 0 else self.pose.right
        half = self.v['arm_len'] / 2
        if arm.hang is not None and wrist is None:
            shoulder = self.shoulder(side)
            out = np.radians([arm.hang, arm.hang - arm.bend]) + side * np.radians(self.pose.lean)
            down = np.column_stack([side * np.sin(out), np.zeros(2), -np.cos(out)]) * half
            down[1] = down[1] * 0.80 - [0, 0.60 * half, 0]  # a relaxed forearm comes toward the viewer
            return shoulder, shoulder + down[0], shoulder + down[0] + down[1]
        if wrist is None and arm.to_head:
            z = self.chin + arm.at[1] * self.v['head_h']
            wrist = shapes.apply(self.head_still, (arm.at[0] * self.v['head_w'], 0, z))
        elif wrist is None:
            wrist = self.place(arm.at)
        wrist = np.array([wrist[0], -arm.near, wrist[2]])
        shoulder = self.shoulder(side, wrist) * [1, 0, 1]
        way = wrist - shoulder
        far = float(np.linalg.norm(way))
        way = way / max(far, 1e-6)
        self.missing[side] = max(0.0, far - 2 * half)
        far = min(far, 1.985 * half)
        wrist = shoulder + way * far
        angle = np.radians(arm.elbow if arm.elbow is not None else -90 + side * 42)
        aside = np.array([np.cos(angle), 0, np.sin(angle)])
        aside -= way * (aside @ way)
        aside /= max(float(np.linalg.norm(aside)), 1e-6)
        return shoulder, shoulder + way * far / 2 + aside * np.sqrt(half**2 - (far / 2) ** 2), wrist
