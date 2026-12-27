"""Does not get on: the head tilted, one paw at the temple, one near the chin."""

from scene import Face, Paw, Scene

SCENE = Scene(
    left=Paw(elbow=(-3.75, 6.10), at=(-3.05, 7.75), shape='fist', turn=82, flip=True, front=True),
    right=Paw(elbow=(3.39, 4.94), at=(2.05, 6.20), shape='fist', turn=118, front=True),
    head=(0, -14, 0),
    hat=(0, 5, 0),
    hat_shift=(0.1, 0, 0.30),
    face=Face(look=(0.0, 0.2), smile=-0.75, mouth_width=0.72, mouth_tip=0.10, brow_len=1.5, brow_left=(0.05, 0.17), brow_right=(0.08, -0.13)),
    marks=(('whirl', 4.95, 12.4, 1.0, 0), ('!', 5.0, 9.6, 0.95, 14)),
    wide=(-4.9, 6.1),
)
