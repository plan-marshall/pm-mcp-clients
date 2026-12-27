"""Greets someone who has just arrived: waves, the clipboard under the arm."""

from scene import Board, Face, Paw, Scene

SCENE = Scene(
    left=Paw(elbow=(-3.55, 5.10), at=(-4.10, 6.70), shape='wave', turn=98, flip=True, front=True),
    right=Paw(elbow=(3.40, 5.05), at=(3.10, 3.80), shape='hold', turn=-97, flip=True),
    board=Board(at=(2.75, -2.55, 3.0), turn=(180, 4, 0), size=0.70),
    holster=False,
    head=(0, -3, 0),
    face=Face(smile=1.1, brow_left=(0.1, 0), brow_right=(0.1, 0)),
    wide=(-5.5, 4.6),
)
