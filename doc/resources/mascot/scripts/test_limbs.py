"""Tests of the drawn arms and paws. They need numpy, not Blender itself: run them with the Python inside Blender."""

import json
import sys
import unittest
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
sys.dont_write_bytecode = True

import limbs  # noqa: E402
from scene import poses  # noqa: E402

LINE, THICK = 0.15, 0.84
HOLE = np.array([[2.2, 8.0], [2.0, 7.0], [2.3, 6.0]])
SHOULDER, ELBOW = np.array([2.3, 7.3]), np.array([3.6, 5.2])
WRISTS = {'up': (4.1, 6.8), 'across': (2.5, 4.4), 'out': (4.9, 5.6), 'down': (3.2, 3.9)}


def flat(drawn: list[limbs.Drawn], name: str) -> limbs.Drawn:
    """The part of that name."""
    return next(one for one in drawn if one.name == name)


def points(drawn: list[limbs.Drawn], name: str) -> np.ndarray:
    """The points of a part in the picture."""
    return flat(drawn, name).part.mesh.verts[:, [0, 2]]


def pieces(faces: np.ndarray, count: int) -> int:
    """How many separate pieces the faces make."""
    root = np.arange(count)
    while True:
        low = root[faces].min(axis=1)
        new = root.copy()
        np.minimum.at(new, faces.ravel(), np.repeat(low, faces.shape[1]))
        if (new == root).all():
            return len(np.unique(root))
        root = new


class PawTest(unittest.TestCase):
    """A paw is one form, and it stays in its cuff."""

    def test_paw_is_one_piece_with_ink_all_round(self) -> None:
        for shape in limbs.PAWS:
            with self.subTest(shape=shape):
                drawn = limbs.paw(shape, np.zeros(2), 0, False, 1.0, LINE)
                mesh = flat(drawn, 'paw').part.mesh
                self.assertEqual(pieces(mesh.faces, len(mesh.verts)), 1)
                inner, outer = points(drawn, 'paw'), points(drawn, 'paw ink')
                np.testing.assert_allclose(inner.min(axis=0) - outer.min(axis=0), LINE, atol=0.03)
                np.testing.assert_allclose(outer.max(axis=0) - inner.max(axis=0), LINE, atol=0.03)

    def test_lines_between_fingers_begin_at_the_edge_and_run_into_the_paw(self) -> None:
        for shape, (bars, creases) in limbs.PAWS.items():
            field, _, _ = limbs._bars([(np.array(a), np.array(b), r, s) for a, b, r, s in bars], 0.05)
            for number, crease in enumerate(creases):
                with self.subTest(shape=shape, crease=number):
                    start, *_, end = field(np.array(crease, float))
                    self.assertGreater(start, -LINE)
                    self.assertLess(start, LINE)  # not outside the ink
                    self.assertLess(end, -LINE / 2)  # between two fingers the field gives less than the true depth

    def test_no_end_of_the_paw_shows_behind_the_cuff(self) -> None:
        for name, wrist in WRISTS.items():
            wrist = np.array(wrist)
            fore = (wrist - ELBOW) / np.linalg.norm(wrist - ELBOW)
            cuff = points(limbs.sleeve(SHOULDER, ELBOW, wrist, HOLE, 1, THICK, LINE), 'cuff ink')
            for bend in (-70, 0, 70):
                with self.subTest(wrist=name, bend=bend):
                    turn = np.degrees(np.arctan2(fore[1], fore[0])) + bend
                    paw = points(limbs.paw('hold', wrist, turn, False, 1.1, LINE), 'paw ink')
                    self.assertGreaterEqual(((paw - wrist) @ fore).min(), ((cuff - wrist) @ fore).min())


class SleeveTest(unittest.TestCase):
    """A sleeve is one form from the armhole to the cuff."""

    def test_an_arm_without_a_shirt_is_fur_down_to_the_paw(self) -> None:
        for name, wrist in WRISTS.items():
            with self.subTest(wrist=name):
                wrist = np.array(wrist)
                arm = limbs.sleeve(SHOULDER, ELBOW, wrist, HOLE, 1, THICK, LINE, bare=True)
                self.assertEqual({'ink', 'fur'}, {one.part.colour for one in arm})
                self.assertEqual(['sleeve ink', 'sleeve'], [one.name for one in arm])
                self.assertLess(np.linalg.norm(points(arm, 'sleeve') - wrist, axis=1).min(), 2 * limbs.STEP)

    def test_sleeve_is_one_piece_from_armhole_to_wrist(self) -> None:
        for name, wrist in WRISTS.items():
            with self.subTest(wrist=name):
                mesh = flat(limbs.sleeve(SHOULDER, ELBOW, np.array(wrist), HOLE, 1, THICK, LINE), 'sleeve').part.mesh
                self.assertEqual(pieces(mesh.faces, len(mesh.verts)), 1)
                p = mesh.verts[:, [0, 2]]
                upper = p[p[:, 1] > 6.6]
                edge = np.interp(upper[:, 1], HOLE[::-1, 1], HOLE[::-1, 0])
                self.assertGreater((upper[:, 0] - edge).min(), -0.05)  # it does not run over the vest


LONGEST = 2.1  # half an arm


class PosesTest(unittest.TestCase):
    """No pose stretches an arm."""

    def test_no_part_of_an_arm_is_longer_than_the_arm_allows(self) -> None:
        v = json.loads((Path(__file__).resolve().parent / 'marshal.json').read_text(encoding='utf-8'))['values']
        joint = np.array([0.90 * v['shoulder_w'], v['leg_len'] + 0.735 * v['torso_h']])
        for name, scene in poses().items():
            for side, arm in ((-1, scene.left), (1, scene.right)):
                elbow, wrist = np.array(arm.elbow), np.array(arm.at)
                with self.subTest(pose=name, side=side):
                    self.assertLessEqual(np.linalg.norm(elbow - joint * [side, 1]), LONGEST + 0.005)
                    self.assertLessEqual(np.linalg.norm(wrist - elbow), LONGEST + 0.005)


if __name__ == '__main__':
    unittest.main()
