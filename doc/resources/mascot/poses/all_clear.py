"""Nothing waits: leans on the finished plan as on a fence."""

from scene import Board, Face, Paw, Scene

SCENE = Scene(
    left=Paw(elbow=(-3.71, 5.27), at=(-3.10, 3.95), shape='hold', turn=-32),
    right=Paw(elbow=(3.90, 7.05), at=(4.75, 6.42), shape='hold', turn=-84, front=True),
    board=Board(at=(4.6, -2.6, 2.65), turn=(0, 4, 0), size=0.98),
    head=(0, 6, 0),
    face=Face(ticks=6, smile=1.1),
    wide=(-4.85, 7.15),
    bust=3.4,
)
