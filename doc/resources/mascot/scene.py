"""What a pose says: where the paws are, how the body is turned, what the face does, what lies about."""

from dataclasses import dataclass, field

from rig import Pose


@dataclass(frozen=True, slots=True)
class Paw:
    """Where a paw is and how it is held."""

    at: tuple[float, float, float] | None = None  # the wrist; without it the arm hangs
    aim: tuple[float, float, float] = (0, 0, -1)  # where the fingers point
    back: tuple[float, float, float] = (0, -1, 0)  # where the back of the paw faces; -y is the viewer
    curl: str = 'relax'
    space: str = 'chest'  # `at` moves with 'chest', 'head' or 'board', or stands in the 'world'
    elbow: tuple[float, float, float] | None = None  # where the elbow points
    over: float = 2.4  # how far the paw is drawn in front of where it is, so that its line stays whole


@dataclass(frozen=True, slots=True)
class Scene:
    """One pose of the skeleton; angles are (yaw, roll, pitch): to the right, tipped to the right, bowed forward."""

    left: Paw = field(default_factory=Paw)
    right: Paw = field(default_factory=Paw)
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
