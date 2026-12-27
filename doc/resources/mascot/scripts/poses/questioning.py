"""Asks you something: a finger at the chin, one brow raised."""

from scene import Board, Face, Paw, Scene

SCENE = Scene(
    left=Paw(elbow=(-3.38, 4.94), at=(-1.95, 6.05), shape='point', turn=50, front=True),
    right=Paw(elbow=(3.40, 5.05), at=(3.10, 3.80), shape='hold', turn=-97, flip=True),
    board=Board(at=(2.75, -2.55, 3.0), turn=(180, 4, 0), size=0.70),
    holster=False,
    head=(0, 7, 0),
    face=Face(look=(0.3, 0.5), smile=0.35, mouth_width=0.7, mouth_tip=0.05, brow_len=1.35, brow_left=(0.16, 0.02), brow_right=(0.02, -0.05)),
    marks=(('?', -4.6, 11.6, 0.8, -14), ('?', 5.0, 11.7, 1.05, 12)),
    wide=(-5.45, 6.05),
)
