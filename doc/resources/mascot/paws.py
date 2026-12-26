"""The shapes of a paw: a palm, three fingers and a thumb.

A paw is built with its wrist at the origin and its fingers along `+x`; the thumb is on the `+z` side. `-y` is toward
the viewer.
"""

import numpy as np

import shapes
from shapes import Array, Mesh

# each finger: its points, and the radius at each of them
PAWS: dict[str, dict] = {
    'grip': {
        'palm': ((0.22, 0, 0), (0.56, 0.42, 0.74)),
        'fingers': [
            ([(0.25, -0.35, 0.46), (0.52, -0.45, 0.48), (0.68, -0.40, 0.46)], (0.30, 0.29, 0.25)),
            ([(0.25, -0.42, 0.00), (0.56, -0.55, 0.00), (0.76, -0.50, 0.00)], (0.30, 0.29, 0.26)),
            ([(0.25, -0.35, -0.46), (0.50, -0.45, -0.48), (0.66, -0.40, -0.46)], (0.29, 0.28, 0.25)),
        ],
        'lines': [[(0.78, 0.24), (0.5, 0.22), (0.26, 0.26)], [(0.8, -0.24), (0.5, -0.23), (0.26, -0.27)]],
    },
    'point': {
        'palm': ((0.62, 0, -0.02), (0.86, 0.50, 0.72)),
        'fingers': [
            ([(0.80, -0.20, 0.30), (1.40, -0.28, 0.36), (1.98, -0.25, 0.30)], (0.36, 0.28, 0.22)),
            ([(0.95, -0.30, -0.22), (1.22, -0.42, -0.30)], (0.34, 0.32)),
            ([(0.62, -0.30, -0.44), (0.86, -0.42, -0.56)], (0.33, 0.31)),
        ],
        'lines': [[(1.5, 0.1), (1.24, 0.1), (1.02, 0.0)], [(1.12, -0.56), (1.06, -0.42), (0.92, -0.34)], [(0.52, -0.78), (0.58, -0.62), (0.52, -0.5)]],
    },
    'open': {
        'palm': ((0.66, 0, 0), (0.82, 0.42, 0.74)),
        'fingers': [
            ([(0.95, 0.05, 0.42), (1.45, 0.05, 0.60), (1.70, 0.05, 0.68)], (0.31, 0.29, 0.25)),
            ([(1.05, 0.05, 0.00), (1.65, 0.05, 0.02), (1.90, 0.05, 0.02)], (0.31, 0.30, 0.26)),
            ([(0.95, 0.05, -0.42), (1.42, 0.05, -0.58), (1.64, 0.05, -0.66)], (0.31, 0.28, 0.24)),
            ([(0.40, 0.05, 0.45), (0.72, 0.05, 0.92), (0.84, 0.05, 1.08)], (0.32, 0.27, 0.23)),
        ],
        'lines': [[(1.32, 0.27), (1.1, 0.2)], [(1.32, -0.25), (1.1, -0.18)]],
    },
    'relax': {
        'palm': ((0.58, 0, 0), (0.78, 0.45, 0.66)),
        'fingers': [
            ([(0.85, -0.10, 0.34), (1.20, -0.15, 0.34)], (0.29, 0.26)),
            ([(0.90, -0.15, 0.00), (1.32, -0.20, 0.00)], (0.29, 0.26)),
            ([(0.85, -0.10, -0.34), (1.18, -0.15, -0.34)], (0.29, 0.26)),
            ([(0.35, -0.30, 0.50), (0.78, -0.45, 0.62)], (0.27, 0.24)),
        ],
        'lines': [[(1.3, 0.17), (1.08, 0.17), (0.92, 0.15)], [(1.3, -0.17), (1.08, -0.17), (0.92, -0.15)], [(0.96, 0.44), (0.76, 0.34), (0.46, 0.32)]],
    },
    'up': {
        'palm': ((0.70, 0, -0.10), (0.92, 0.50, 0.40)),
        'fingers': [
            ([(0.95, -0.15, -0.12), (1.55, -0.20, -0.02), (1.85, -0.20, 0.20)], (0.30, 0.26, 0.21)),
            ([(0.70, -0.35, -0.22), (1.25, -0.42, -0.20), (1.55, -0.42, 0.00)], (0.28, 0.25, 0.20)),
            ([(0.30, -0.30, 0.10), (0.52, -0.40, 0.42), (0.60, -0.40, 0.58)], (0.26, 0.23, 0.19)),
        ],
        'lines': [[(1.45, -0.16), (1.15, -0.14)], [(0.58, 0.24), (0.4, 0.02)]],
    },
    'flat': {
        'palm': ((0.62, 0, 0), (0.80, 0.40, 0.46)),
        'fingers': [
            ([(0.80, -0.10, 0.10), (1.90, -0.10, 0.12)], (0.30, 0.22)),
            ([(0.80, -0.20, -0.14), (1.72, -0.22, -0.18)], (0.29, 0.22)),
            ([(0.45, -0.30, -0.24), (0.95, -0.42, -0.50)], (0.25, 0.21)),
        ],
        'lines': [[(1.72, -0.04), (1.25, -0.03), (0.95, -0.02)], [(0.98, -0.34), (0.72, -0.24)]],
    },
}


def paw(shape: str, size: float, flip: bool) -> list[Mesh]:
    """Build a paw at the origin.

    Args:
        shape: A name of `PAWS`.
        size: How big it is; 1 is the source's paw.
        flip: Put the thumb on the other side.
    """
    spec = PAWS[shape]
    side = -1.0 if flip else 1.0
    turn = np.array([1.0, 1.0, side])
    centre, radii = spec['palm']
    parts = [shapes.ellipsoid(np.multiply(centre, turn) * size, np.multiply(radii, size))]
    for points, thick in spec['fingers']:
        path = np.asarray(points, float) * turn * size
        finger = shapes.tube(path, np.multiply(thick, size), count=24, cols=36)
        rings = len(finger.verts) // 36
        finger.swell = np.repeat(np.clip(np.linspace(-0.3, 1.7, rings), 0, 1), 36)  # 0 at the palm, 1 at the tip
        parts.append(finger)
    return parts


def creases(shape: str, size: float, flip: bool) -> list[Array]:
    """The pen lines between the fingers, each from the open end into the palm."""
    side = -1.0 if flip else 1.0
    return [np.array([(x, -1.4, z * side) for x, z in line]) * size for line in PAWS[shape]['lines']]


def place(meshes: list[Mesh], wrist: Array, turn: float) -> list[Mesh]:
    """Turn a paw in the picture and put its wrist in place."""
    m = shapes.matrix(shift=wrist, roll=-turn)
    return [shapes.move(mesh, m) for mesh in meshes]
