"""What a pose says: where the paws are, how the body is turned, what the face does, what lies about.

Places are `(x, z)` in the picture of the marshal, 1 unit is 100 px of the source picture: `x` goes right from the middle,
`z` up from the ground. "Left" and "right" mean the left and the right of the picture.
"""

import importlib.util
from dataclasses import dataclass, field
from pathlib import Path

POSES = Path(__file__).resolve().parent / 'poses'


@dataclass(frozen=True, slots=True)
class Face:
    """What the face does, and what is ticked on the plan; the defaults are the calm smile of the source picture."""

    look: tuple[float, float] = (0.0, 0.0)  # where the eyes go: right, up
    lids: float = 0.0  # 1 is half closed
    brow_left: tuple[float, float] = (0.0, 0.0)  # raised by, tipped by
    brow_right: tuple[float, float] = (0.0, 0.0)
    brow_len: float = 1.0
    smile: float = 1.0  # below 0 the corners hang
    mouth_width: float = 1.0
    mouth_open: float = 0.0  # above 0 a small round mouth
    mouth_tip: float = 0.0
    ticks: int = 4  # how many of the six steps of the plan are done


@dataclass(frozen=True, slots=True)
class Paw:
    """Where an arm bends, where its paw is and which shape the paw has."""

    elbow: tuple[float, float]
    at: tuple[float, float]  # the wrist
    shape: str = 'hold'  # a name of `limbs.PAWS`
    turn: float = -90  # where the fingers point: 0 is right, 90 is up
    flip: bool = False  # the thumb on the other side
    size: float = 1.0
    front: bool = False  # before the head and a clipboard held up; otherwise only before the body
    paw_front: bool = False  # only the paw is before them


@dataclass(frozen=True, slots=True)
class Board:
    """Where the clipboard is; `turn` is (yaw, roll, pitch), and a yaw of 180 shows its back."""

    at: tuple[float, float, float]  # to the right, toward the back, up
    turn: tuple[float, float, float] = (0, 0, 0)
    size: float = 0.9
    over: float = 0  # how far it is drawn before where it is: 6 lies over the chin


@dataclass(frozen=True, slots=True)
class Scene:
    """One pose; turns are (yaw, roll, pitch): to the right, tipped to the right, bowed forward, in degrees."""

    left: Paw
    right: Paw
    face: Face = field(default_factory=Face)
    board: Board | None = None
    spine: tuple[float, float, float] = (0, 0, 0)
    chest: tuple[float, float, float] = (0, 0, 0)
    head: tuple[float, float, float] = (0, 0, 0)
    hat: tuple[float, float, float] = (0, 0, 0)
    hat_shift: tuple[float, float, float] = (0, 0, 0)
    star: bool = True  # the star on the hat
    holster: bool = True  # a clipboard held on that side hides it
    marks: tuple[tuple[str, float, float, float, float], ...] = ()  # comic marks: name, x, z, size, tipped by
    wide: tuple[float, float] = (-5.6, 4.6)  # what a picture shows, from the left to the right
    bust: float = 4.25  # how far down the bust goes


def poses(spare: bool = True) -> dict[str, Scene]:
    """Read every pose by its name, a file each; the spare ones lie in a folder of their own."""
    found = {}
    for file in sorted(POSES.glob('**/*.py' if spare else '*.py')):
        spec = importlib.util.spec_from_file_location(f'pose_{file.stem}', file)
        module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        found[file.stem.replace('_', '-')] = module.SCENE
    return found
