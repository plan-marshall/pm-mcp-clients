"""Points down at the act that begins the work."""

from scene import Board, Face, Paw, Scene

SCENE = Scene(
    left=Paw(elbow=(-3.90, 7.50), at=(-4.16, 6.55), shape='point', turn=-86, size=0.88),
    right=Paw(elbow=(3.40, 5.05), at=(3.10, 3.80), shape='hold', turn=-97, flip=True),
    board=Board(at=(2.75, -2.55, 3.0), turn=(180, 4, 0), size=0.70),
    holster=False,
    head=(-5, -4, 0),
    face=Face(smile=1.05, brow_left=(0.12, 0), brow_right=(0.12, 0)),
    wide=(-5.3, 4.6),
)
