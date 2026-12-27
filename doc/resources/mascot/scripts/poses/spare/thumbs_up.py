"""Spare, no state uses it yet: a thumb up, the other paw on the hip."""

from scene import Face, Paw, Scene

SCENE = Scene(
    left=Paw(elbow=(-3.71, 5.27), at=(-3.10, 3.95), shape='hold', turn=-32),
    right=Paw(elbow=(3.39, 4.94), at=(2.45, 5.50), shape='thumb', turn=172, flip=True),
    head=(4, 6, 0),
    face=Face(smile=1.25, mouth_width=1.1, brow_left=(0.08, 0), brow_right=(0.16, 0)),
    wide=(-4.85, 4.5),
)
