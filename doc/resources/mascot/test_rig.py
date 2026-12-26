"""Tests of the arms. They need numpy, which the Python of Blender has: run them with that one."""

import json
import unittest
from dataclasses import replace
from pathlib import Path

try:
    import numpy as np

    from figure import Figure
    from rig import PLAIN_POSE, Arm, Skeleton, poses
except ModuleNotFoundError as missing:
    raise unittest.SkipTest(f'run with the Python of Blender: {missing}') from missing

HERE = Path(__file__).resolve().parent
MARSHAL = json.loads((HERE / 'marshal.json').read_text(encoding='utf-8'))['values']


class Arms(unittest.TestCase):
    """An arm is two bones with an elbow, in every pose."""

    def bones(self, pose, side: int) -> tuple[float, float, Skeleton]:
        skeleton = Skeleton(MARSHAL, pose)
        shoulder, elbow, wrist = skeleton.arm(side)
        return float(np.linalg.norm(elbow - shoulder)), float(np.linalg.norm(wrist - elbow)), skeleton

    def test_keeps_the_length_of_both_bones(self) -> None:
        half = MARSHAL['arm_len'] / 2
        for name, pose in poses().items():
            for side, arm in ((-1, pose.left), (1, pose.right)):
                if not arm.grip:
                    with self.subTest(pose=name, side=side):
                        upper, fore, _ = self.bones(pose, side)
                        self.assertAlmostEqual(half, upper, places=6)
                        self.assertAlmostEqual(half, fore, places=6)

    def test_reaches_the_place_of_the_paw(self) -> None:
        for name, pose in poses().items():
            for side, arm in ((-1, pose.left), (1, pose.right)):
                if not arm.grip:
                    with self.subTest(pose=name, side=side):
                        self.assertEqual(0, self.bones(pose, side)[2].missing.get(side, 0))

    def test_draws_a_wrist_in_that_lies_too_far_away(self) -> None:
        pose = replace(PLAIN_POSE, left=Arm(at=(-4.0, 1.0)))
        upper, fore, skeleton = self.bones(pose, -1)
        self.assertAlmostEqual(upper, fore, places=6)
        self.assertGreater(skeleton.missing[-1], 0)


class Shoulders(unittest.TestCase):
    """A sleeve grows out of the armhole of the vest and has no loose end, in every pose."""

    def test_joins_the_armhole_and_the_upper_arm(self) -> None:
        for name, pose in poses().items():
            for side, arm in ((-1, pose.left), (1, pose.right)):
                if not arm.grip:
                    with self.subTest(pose=name, side=side):
                        figure = Figure(MARSHAL, pose)
                        shoulder, elbow, _ = figure.bones.arm(side)
                        bone = np.linspace(shoulder, shoulder + 0.6 * (elbow - shoulder), 6)
                        rings = figure.build_shoulder(side, bone, 0.8).verts.reshape(-1, 48, 3)[:, :, [0, 2]]
                        hole = figure.armhole(side)[:, [0, 2]]
                        np.testing.assert_allclose(rings[0, 0], hole[0], atol=1e-6)
                        np.testing.assert_allclose(rings[0, 24], hole[-1], atol=1e-6)
                        np.testing.assert_allclose(rings[-1].mean(axis=0), bone[-1][[0, 2]], atol=1e-6)


if __name__ == '__main__':
    unittest.main()
