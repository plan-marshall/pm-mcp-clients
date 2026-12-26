"""Tests of the finish. They need numpy, which Blender's own Python has: see README."""

import unittest

try:
    import numpy as np

    from finish import NAMES, finish
except ModuleNotFoundError as missing:
    raise unittest.SkipTest('run with the Python of Blender') from missing


def figure() -> np.ndarray:
    """An orange disc with a dark line round it, on nothing."""
    y, x = np.mgrid[:280, :280]
    far = np.hypot(y - 140, x - 140)
    picture = np.zeros((280, 280, 4))
    picture[..., :3] = np.where((far > 104)[..., None], (0.12, 0.08, 0.04), (0.9, 0.5, 0.1))
    picture[..., 3] = far < 115
    return picture


class Finish(unittest.TestCase):
    """What a finish may do to a picture, and what it may not."""

    def test_leaves_the_picture_alone_without_a_finish(self) -> None:
        self.assertTrue(np.array_equal(finish(figure(), {}), figure()))

    def test_gives_the_same_picture_twice(self) -> None:
        every = dict.fromkeys(NAMES, 0.7)
        self.assertTrue(np.array_equal(finish(figure(), every), finish(figure(), every)))

    def test_changes_the_picture_with_each_setting(self) -> None:
        for name in set(NAMES) - {'f_edge', 'f_through'}:  # these two say how the wear looks
            with self.subTest(name):
                self.assertGreater(np.abs(finish(figure(), {name: 1.0}) - figure()).max(), 0.05)

    def test_draws_nothing_outside_the_figure(self) -> None:
        corner = finish(figure(), dict.fromkeys(NAMES, 1.0))[:20, :20, 3]
        self.assertEqual(0, corner.max())


if __name__ == '__main__':
    unittest.main()
