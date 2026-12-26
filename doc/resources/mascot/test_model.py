"""Tests of the skeleton. They need Blender: blender -b --factory-startup --python-exit-code 1 --python test_model.py"""

import json
import sys
import unittest
from pathlib import Path

import numpy as np

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
sys.dont_write_bytecode = True

import model  # noqa: E402
import render  # noqa: E402
import stage  # noqa: E402
from rig import Pose  # noqa: E402
from scene import Paw, Scene  # noqa: E402

VALUES = json.loads((HERE / 'marshal.json').read_text(encoding='utf-8'))['values']


class SkeletonTest(unittest.TestCase):
    """The arm follows the paw, and nothing comes apart."""

    def setUp(self) -> None:
        render.scene(64)
        self.marshal = model.Marshal(VALUES, Pose())
        self.bones = model.armature(self.marshal)

    def end(self, bone: str, which: str = 'head') -> np.ndarray:
        """Where a joint is now."""
        return np.array(getattr(self.bones.pose.bones[bone], which))

    def test_paw_reaches_its_place_and_the_arm_keeps_its_length(self) -> None:
        half = VALUES['arm_len'] / 2
        for at in ((3.6, -1.2, 7.3), (2.8, -3.0, 4.2), (3.9, -0.8, 4.6), (2.0, -3.2, 6.2)):
            for side, name in model.SIDES.items():
                with self.subTest(at=at, side=name):
                    spot = (side * at[0], *at[1:])
                    paw = Paw(at=spot, aim=(0, 0, 1), space='world')
                    stage.pose(self.marshal, self.bones, Scene(**{'left' if side < 0 else 'right': paw}))
                    np.testing.assert_allclose(self.end(f'hand.{name}'), spot, atol=0.03)
                    for bone in (f'arm.{name}', f'forearm.{name}'):
                        self.assertAlmostEqual(np.linalg.norm(self.end(bone, 'tail') - self.end(bone)), half, delta=0.02)

    def test_paw_stays_in_its_cuff_when_it_cannot_reach(self) -> None:
        stage.pose(self.marshal, self.bones, Scene(right=Paw(at=(9, 0, 12), space='world')))
        np.testing.assert_allclose(self.end('hand.R'), self.end('forearm.R', 'tail'), atol=1e-3)

    def test_every_point_of_the_skin_hangs_on_the_bones(self) -> None:
        for group, parts in self.marshal.build().items():
            for part, weights, _ in parts:
                with self.subTest(group=group, colour=part.colour):
                    self.assertTrue(set(weights) <= set(self.marshal.bones))
                    np.testing.assert_allclose(sum(weights.values()), 1.0, atol=1e-9)


if __name__ == '__main__':
    unittest.main(argv=['test_model.py'])
