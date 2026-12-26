"""What a pose says: where the paws are, how the body is turned, what the face does, what lies about."""

from dataclasses import dataclass, field

from rig import Pose


@dataclass(frozen=True, slots=True)
class Paw:
    """Where an arm bends, where its paw is and which shape the paw has; places are `(x, z)` in the picture."""

    elbow: tuple[float, float]
    at: tuple[float, float]  # the wrist
    shape: str = 'hold'  # a name of `limbs.PAWS`
    turn: float = -90  # where the fingers point: 0 is right, 90 is up
    flip: bool = False  # the thumb on the other side
    size: float = 1.0
    front: bool = False  # before the head and a clipboard held up; otherwise only before the body
    paw_front: bool = False  # only the paw is before them


@dataclass(frozen=True, slots=True)
class Scene:
    """One pose of the skeleton; angles are (yaw, roll, pitch): to the right, tipped to the right, bowed forward."""

    left: Paw
    right: Paw
    face: Pose = field(default_factory=Pose)
    board: tuple[tuple[float, float, float], tuple[float, float, float], float] | None = None  # place, turn, size
    board_over: float = 0  # the same for the clipboard
    root: tuple[float, float, float] = (0, 0, 0)
    spine: tuple[float, float, float] = (0, 0, 0)
    chest: tuple[float, float, float] = (0, 0, 0)
    head: tuple[float, float, float] = (0, 0, 0)
    hat: tuple[float, float, float] = (0, 0, 0)
    hat_shift: tuple[float, float, float] = (0, 0, 0)
    shoulders: tuple[float, float] = (0, 0)  # raised by, in degrees
    star: bool = True  # the star on the hat
    holster: bool = True  # a clipboard held on that side hides it
    marks: tuple[tuple[str, float, float, float, float], ...] = ()  # comic marks: name, x, z, size, tipped by
