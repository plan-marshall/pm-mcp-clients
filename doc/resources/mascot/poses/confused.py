"""Something went wrong, and the marshal reads its own list again."""

from rig import Arm, Board, Pose

POSE = Pose(
    left=Arm(at=(-1.32, 0.45), to_head=True, paw='relax', turn=46, flip=True, over_head=True, elbow=190),
    right=Arm(at=(1.10, -0.25), paw='grip', turn=180, grip=True),
    board=Board(at=(0.10, 0.36), roll=5, back=True, size=0.80),
    shoulders=0.15,
    head_tip=-8,
    hat_tip=7,
    hat_shift=(0.12, 0.16),
    look=(0.3, -0.9),
    brow_left=(0.16, 0.05),
    brow_right=(-0.06, -0.08),
    smile=0.35,
    mouth_width=0.62,
    mouth_tip=0.07,
)
