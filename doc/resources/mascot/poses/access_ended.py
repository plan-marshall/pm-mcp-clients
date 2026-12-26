"""The star is handed back, politely."""

from rig import Arm, Board, Pose

POSE = Pose(
    left=Arm(hang=16, bend=26, paw='relax', turn=-60),
    right=Arm(at=(1.62, 0.46), paw='up', turn=8, elbow=-95),
    board=Board(at=(-1.02, 0.30), roll=8, back=True, size=0.80, squeeze=0.62, behind_arm=True),
    turn=8,
    head_turn=4,
    star_on_hat=False,
    star_in_paw='right',
    smile=0.7,
    mouth_width=0.8,
)
