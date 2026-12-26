"""The shapes of a paw, each one drawn outline with the pen lines that part its fingers.

A paw lies in the plane of the picture, as a cartoon draws a hand: its wrist at the origin, its fingers along `+x`, the
thumb or the pointing finger on the `+z` side; `-y` is toward the viewer. `grip` and `point` are measured from the
source picture. The others are built from a palm and fingers, whose common outline is taken.
"""

import numpy as np

import shapes
from shapes import Array, Mesh

# the outline in runs that meet in a corner, and the wedges that leave the line there and run into the paw
DRAWN: dict[str, dict[str, list]] = {
    'grip': {
        'runs': [
            [(0.67, -0.28), (0.66, -0.4), (0.63, -0.51), (0.54, -0.62), (0.4, -0.66), (0.25, -0.64), (0.08, -0.53),
             (-0.06, -0.3), (-0.12, -0.02), (-0.12, 0.21), (-0.04, 0.41), (0.09, 0.57), (0.28, 0.66), (0.45, 0.63),
             (0.58, 0.53), (0.63, 0.41), (0.63, 0.25)],
            [(0.63, 0.25), (0.68, 0.11), (0.7, -0.01), (0.69, -0.14), (0.67, -0.28)],
        ],
        'wedges': [
            [(0.67, 0.25), (0.42, 0.26), (0.19, 0.22)],
            [(0.71, -0.29), (0.45, -0.29), (0.23, -0.31)],
        ],
    },
    'point': {
        'runs': [
            [(1.33, 0.2), (1.49, 0.23), (1.62, 0.24), (1.74, 0.3), (1.8, 0.39), (1.79, 0.48), (1.71, 0.58),
             (1.52, 0.64), (1.23, 0.68), (0.94, 0.68), (0.65, 0.65), (0.42, 0.57), (0.22, 0.46), (0.08, 0.32),
             (-0.01, 0.14), (-0.07, -0.04), (-0.09, -0.25), (-0.05, -0.42), (0.06, -0.56), (0.22, -0.63),
             (0.42, -0.66), (0.59, -0.64), (0.77, -0.65)],
            [(0.77, -0.65), (0.85, -0.68), (0.97, -0.65), (1.08, -0.56), (1.16, -0.42), (1.24, -0.3)],
            [(1.24, -0.3), (1.32, -0.19), (1.37, -0.03), (1.37, 0.09), (1.33, 0.2)],
        ],
        'wedges': [
            [(1.53, 0.18), (1.36, 0.2), (1.24, 0.26), (1.16, 0.3)],
            [(1.19, -0.49), (1.25, -0.33), (1.21, -0.23), (1.14, -0.18)],
            [(0.55, -0.7), (0.72, -0.65), (0.82, -0.58), (0.92, -0.55)],
        ],
    },
}

# a palm (middle, half length, half width) and the fingers in their order round it (from, to, radius at both ends)
BUILT: dict[str, dict] = {
    'open': {
        'palm': ((0.62, 0.0), (0.72, 0.66)),
        'fingers': [
            ((0.80, -0.36), (1.50, -0.62), 0.27, 0.23),
            ((0.90, 0.00), (1.74, 0.02), 0.28, 0.24),
            ((0.80, 0.36), (1.52, 0.62), 0.27, 0.23),
            ((0.35, 0.40), (0.70, 1.02), 0.27, 0.22),
        ],
    },
    'relax': {
        'palm': ((0.58, 0.0), (0.74, 0.68)),
        'fingers': [
            ((0.75, -0.42), (1.30, -0.42), 0.29, 0.27),
            ((0.85, 0.00), (1.45, 0.00), 0.29, 0.28),
            ((0.75, 0.42), (1.30, 0.40), 0.29, 0.26),
            ((0.30, 0.50), (0.84, 0.84), 0.27, 0.22),
        ],
    },
    'up': {
        'palm': ((0.62, -0.08), (0.78, 0.42)),
        'fingers': [
            ((0.80, -0.26), (1.44, -0.12), 0.24, 0.20),
            ((0.90, 0.02), (1.72, 0.20), 0.26, 0.21),
            ((0.30, 0.10), (0.56, 0.52), 0.24, 0.19),
        ],
    },
    'flat': {
        'palm': ((0.58, 0.0), (0.72, 0.46)),
        'fingers': [
            ((0.50, -0.24), (0.98, -0.50), 0.23, 0.19),
            ((0.80, -0.16), (1.70, -0.18), 0.25, 0.20),
            ((0.80, 0.14), (1.88, 0.14), 0.26, 0.20),
        ],
    },
}
SHAPES = (*DRAWN, *BUILT)


def _drawn(shape: str) -> tuple[Array, list[Array]]:
    spec = DRAWN[shape]
    runs = [shapes.spline(run, 14 * len(run)) for run in spec['runs']]
    return np.vstack([run[:-1] for run in runs]), [np.array(wedge, float) for wedge in spec['wedges']]


def _built(shape: str) -> tuple[Array, list[Array]]:
    """The common outline of palm and fingers, seen from the middle of the palm."""
    spec = BUILT[shape]
    middle, radii = np.array(spec['palm'][0]), np.array(spec['palm'][1])
    turn = np.linspace(-np.pi, np.pi, 360, endpoint=False)
    ray = np.column_stack([np.cos(turn), np.sin(turn)])
    far = 1 / np.hypot(ray[:, 0] / radii[0], ray[:, 1] / radii[1])
    for start, end, thick, thin in spec['fingers']:
        for t in np.linspace(0, 1, 50):
            away = np.array(start) * (1 - t) + np.array(end) * t - middle
            radius = thick * (1 - t) + thin * t
            along = ray @ away
            off = radius**2 - (away @ away - along**2)
            far = np.maximum(far, np.where(off > 0, along + np.sqrt(np.maximum(off, 0)), 0))
    tips = [int(np.argmax(ray @ (np.array(f[1]) - middle) / np.linalg.norm(np.array(f[1]) - middle)))
            for f in spec['fingers']]
    wedges = []
    for one, two in zip(tips, tips[1:]):
        low, high = sorted((one, two))
        notch = low + int(np.argmin(far[low : high + 1]))
        base = middle + ray[notch] * far[notch]
        aim = -(ray[one] + ray[two]) / np.linalg.norm(ray[one] + ray[two])
        bend = np.array([-aim[1], aim[0]]) * (0.05 if ray[notch][1] > 0 else -0.05)
        wedges.append(np.array([base, base + aim * 0.20 + bend, base + aim * 0.38]))
    soft = np.array([1, 2, 3, 2, 1]) / 9
    far = np.convolve(np.concatenate([far[-2:], far, far[:2]]), soft, mode='valid')
    return middle + ray * far[:, None], wedges


def paw(shape: str, size: float, flip: bool) -> tuple[Mesh, list[Array]]:
    """Build a paw at the origin.

    Args:
        shape: A name of `SHAPES`.
        size: How big it is; 1 is the source's paw.
        flip: Put the thumb on the other side.

    Returns:
        The paw and the middle lines of the wedges between its fingers, each from the outline inward.
    """
    outline, wedges = _drawn(shape) if shape in DRAWN else _built(shape)
    turn = np.array([1.0, -1.0 if flip else 1.0]) * size
    mesh = shapes.puff(outline * turn, 0.36 * size, rings=54)
    return mesh, [np.column_stack([w[:, 0] * turn[0], np.full(len(w), -1.4), w[:, 1] * turn[1]]) for w in wedges]
