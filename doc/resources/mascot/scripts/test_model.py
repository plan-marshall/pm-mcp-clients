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
import stage  # noqa: E402
from scene import Face  # noqa: E402

VALUES = json.loads((HERE / 'marshal.json').read_text(encoding='utf-8'))['values']


class SkeletonTest(unittest.TestCase):
    """Nothing of the skin is left behind when a bone moves."""

    def setUp(self) -> None:
        stage.camera(64, stage.FRAME)
        self.marshal = model.Marshal(VALUES, Face())
        model.armature(self.marshal)

    def test_every_point_of_the_skin_hangs_on_the_bones(self) -> None:
        for group, parts in self.marshal.build().items():
            for part, weights, _ in parts:
                with self.subTest(group=group, colour=part.colour):
                    self.assertTrue(set(weights) <= set(self.marshal.bones))
                    np.testing.assert_allclose(sum(weights.values()), 1.0, atol=1e-9)


if __name__ == '__main__':
    unittest.main(argv=['test_model.py'])
