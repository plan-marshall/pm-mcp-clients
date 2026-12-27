"""Looks out under the brim, a paw above the eyes."""

from scene import Board, Face, Paw, Scene

SCENE = Scene(
    left=Paw(elbow=(-3.40, 5.05), at=(-3.10, 3.80), shape='hold', turn=-83),
    right=Paw(elbow=(3.80, 7.70), at=(3.66, 9.74), shape='flat', turn=154, front=True),
    board=Board(at=(-2.75, -2.55, 3.0), turn=(180, -4, 0), size=0.70),
    head=(5, 2, 0),
    face=Face(look=(0.7, 0.1), smile=0.0, mouth_open=0.75, brow_len=1.35, brow_left=(0.06, 0.05), brow_right=(0.0, -0.06)),
    wide=(-4.65, 4.95),
)
