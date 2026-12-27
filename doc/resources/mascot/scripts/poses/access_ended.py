"""Does not know why the door is shut: open paws, the clipboard on the floor."""

from scene import Board, Face, Paw, Scene

SCENE = Scene(
    left=Paw(elbow=(-3.40, 5.30), at=(-3.86, 6.26), shape='offer', turn=163, flip=True),
    right=Paw(elbow=(3.40, 5.30), at=(3.86, 6.26), shape='offer', turn=17),
    board=Board(at=(4.2, -3.2, 1.5), turn=(0, 20, -36), size=0.74),
    head=(3, 8, 0),
    hat_shift=(0, 0, 0.28),
    face=Face(look=(0.1, 0.1), smile=0.0, mouth_open=1.0, brow_len=1.45, brow_left=(0.14, 0.05), brow_right=(0.14, 0.05)),
    marks=(('?', 5.0, 11.7, 0.95, 14),),
    wide=(-6.2, 6.5),
)
