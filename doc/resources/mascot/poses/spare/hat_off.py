"""Spare, no state uses it yet: lifts his hat to you, the other paw open."""

from scene import Face, Paw, Scene

SCENE = Scene(
    left=Paw(elbow=(-3.50, 5.15), at=(-4.30, 5.85), shape='offer', turn=168, flip=True),
    right=Paw(elbow=(3.79, 7.72), at=(3.80, 9.80), shape='fist', turn=96, front=True),
    head=(0, -4, 3),
    hat=(0, 14, 0),
    hat_shift=(0.6, 0, 0.75),
    face=Face(smile=1.2, brow_left=(0.1, 0), brow_right=(0.1, 0)),
    wide=(-6.7, 5.05),
)
