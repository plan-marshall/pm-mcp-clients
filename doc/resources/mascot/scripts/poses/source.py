"""The marshal as he usually stands: the plan held up, four of its six steps done."""

from scene import Board, Paw, Scene

SCENE = Scene(
    left=Paw(elbow=(-3.95, 5.67), at=(-4.72, 4.55), shape='hold', turn=-10, paw_front=True),
    right=Paw(elbow=(3.53, 5.07), at=(2.70, 4.20), shape='point', turn=174, flip=True, front=True),
    board=Board(at=(-1.55, -2.6, 4.9), turn=(0, -5, 0), size=0.90, over=6),
    head=(4, 2, 0),
    wide=(-5.6, 4.65),
    bust=6.0,
)
