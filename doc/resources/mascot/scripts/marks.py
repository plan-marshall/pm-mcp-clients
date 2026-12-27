"""Comic marks beside the head: an exclamation mark, a question mark, a whirl."""

import numpy as np

import shapes
from figure import BASE, Part
from shapes import Array, Mesh

HOOK = [(-0.42, 0.42), (-0.34, 0.74), (0.0, 0.90), (0.36, 0.74), (0.42, 0.42), (0.22, 0.12), (0.02, -0.08), (0.0, -0.34)]


def _flat(mesh: Mesh, place: Array, y: float = 0.0) -> Mesh:
    mesh = shapes.move(mesh, place)
    mesh.verts = mesh.verts + [0, y, 0]
    return mesh


def _band(path: Array, wide: Array, place: Array, colour: str, y: float, more: float = 0.0, count: int = 90) -> Part:
    mesh = _flat(shapes.tube(path, np.asarray(wide) + more, flat=0.2, count=count, cols=24), place, y)
    n = len(mesh.verts)
    mesh.tone, mesh.form, mesh.rim = np.full(n, 0.0 if colour == 'ink' else BASE), np.full(n, 0.5), np.full(n, -1.0)
    return Part(mesh, colour, shell=False, outer=False)


def build(marks: tuple[tuple[str, float, float, float, float], ...]) -> list[Part]:
    """Build the marks, each a golden stroke with an ink line round it, so that they stand on a light and on a dark page."""
    parts = []
    for name, x, z, size, roll in marks:
        place = shapes.matrix(shift=(x, 0, z), roll=roll, scale=size)
        edge = 0.14 / size
        if name == 'whirl':
            turn = np.linspace(0.4, 3.7 * np.pi, 80)
            far = 0.098 * turn
            path = np.column_stack([far * np.cos(turn), np.zeros(80), 0.80 * far * np.sin(turn)])
            wide = np.interp(turn, [0, 9, 11.6], [0.07, 0.115, 0.05])
            parts.append(_band(path, wide, place, 'ink', 0.5, 0.10 / size, 400))
            parts.append(_band(path, wide, place, 'gold', 0, count=400))
            continue
        if name == '?':
            path = np.array([(a, 0, b) for a, b in HOOK])
            wide = np.linspace(0.15, 0.17, len(path))
        else:
            path = np.array([(0, 0, 0.92), (0, 0, 0.3), (0, 0, -0.34)])
            wide = np.array([0.25, 0.19, 0.11])
        dot = np.array([(-0.01, 0, -0.80), (0.01, 0, -0.80)])
        for line, thick in ((path, wide), (dot, np.array([0.18, 0.18]))):
            parts.append(_band(line, thick, place, 'ink', 0.5, edge))
            parts.append(_band(line, thick, place, 'gold', 0))
    return parts
