"""Arms and paws as a cartoon draws them: flat shapes with one outline, laid over the joints of the skeleton.

A shape is a function that gives each point of the picture its distance to the edge, negative inside. Rounded bars are
joined softly to one form, so a paw has one line from the wrist to the finger tips. The same function gives the ink
round the form (a little farther out) and the shade in it (where a point, moved away from the light, falls outside).

A paw is drawn with its wrist at the origin, the fingers along `+x`, the thumb on the side of `+z`.
"""

from collections.abc import Callable, Sequence
from dataclasses import dataclass

import numpy as np

import shapes
from figure import BASE, Part
from shapes import Array, Mesh

Field = Callable[[Array], Array]
Bar = tuple[tuple[float, float], tuple[float, float], float, float]  # from, to, radius at both ends
STEP = 0.024  # the grid a shape is cut from
SHADE = np.array([0.50, -0.87])  # away from the light

PAWS: dict[str, tuple[list[Bar], list[list[tuple[float, float]]]]] = {
    'wave': ([((0.10, 0.0), (0.45, 0.0), 0.42, 0.52), ((0.55, 0.0), (0.72, 0.0), 0.60, 0.56),
              ((0.90, 0.34), (1.52, 0.60), 0.26, 0.225), ((0.95, 0.0), (1.74, 0.03), 0.27, 0.23),
              ((0.88, -0.34), (1.44, -0.56), 0.26, 0.22), ((0.42, 0.42), (0.70, 0.98), 0.27, 0.22)],
             [[(1.26, 0.22), (1.10, 0.18), (0.92, 0.10)], [(1.24, -0.22), (1.08, -0.20), (0.90, -0.14)],
              [(0.84, 0.62), (0.72, 0.50), (0.56, 0.42)]]),
    'offer': ([((0.10, 0.0), (0.45, 0.02), 0.42, 0.52), ((0.55, 0.0), (0.72, 0.02), 0.56, 0.52),
               ((0.95, 0.20), (1.78, 0.30), 0.28, 0.225), ((0.90, -0.22), (1.46, -0.22), 0.32, 0.27),
               ((0.45, 0.36), (0.80, 0.80), 0.28, 0.235)],
              [[(1.66, 0.04), (1.44, 0.10), (1.16, 0.02)], [(0.98, 0.56), (0.84, 0.44), (0.66, 0.40)]]),
    'fist': ([((0.10, -0.03), (0.60, -0.06), 0.42, 0.50), ((0.78, -0.02), (0.92, 0.08), 0.48, 0.42),
              ((0.80, 0.38), (0.90, 0.36), 0.29, 0.29), ((0.46, 0.40), (0.50, 0.42), 0.25, 0.25)],
             [[(1.16, 0.44), (0.98, 0.34), (0.76, 0.24)], [(0.66, 0.62), (0.62, 0.44), (0.52, 0.26)]]),
    'point': ([((0.10, 0.0), (0.50, 0.0), 0.42, 0.52), ((0.60, 0.0), (0.72, 0.0), 0.56, 0.52),
               ((0.80, 0.30), (1.66, 0.33), 0.26, 0.21), ((0.98, -0.12), (1.02, -0.12), 0.26, 0.25),
               ((0.84, -0.42), (0.88, -0.42), 0.24, 0.23)],
              [[(1.26, 0.08), (1.10, 0.12), (0.88, 0.11)], [(1.12, -0.34), (0.98, -0.30), (0.78, -0.26)]]),
    'thumb': ([((0.10, 0.0), (0.45, 0.0), 0.42, 0.52), ((0.55, -0.04), (0.72, -0.04), 0.54, 0.52),
               ((0.98, 0.24), (1.04, 0.24), 0.24, 0.24), ((1.02, -0.10), (1.10, -0.10), 0.23, 0.23),
               ((0.94, -0.42), (1.00, -0.42), 0.22, 0.22), ((0.52, 0.30), (0.60, 0.98), 0.28, 0.235)],
              [[(1.32, 0.07), (1.08, 0.08), (0.82, 0.07)], [(1.28, -0.26), (1.06, -0.26), (0.82, -0.25)],
               [(0.92, 0.52), (0.78, 0.44), (0.62, 0.42)]]),
    'hold': ([((0.10, 0.0), (0.45, 0.0), 0.42, 0.52), ((0.55, 0.0), (0.72, 0.0), 0.58, 0.56),
              ((0.90, 0.33), (1.10, 0.35), 0.255, 0.24), ((0.95, 0.0), (1.22, 0.0), 0.255, 0.245),
              ((0.88, -0.33), (1.06, -0.35), 0.25, 0.235)],
             [[(1.34, 0.18), (1.14, 0.17), (0.90, 0.14)], [(1.32, -0.18), (1.12, -0.17), (0.90, -0.14)]]),
    'flat': ([((0.10, 0.0), (0.45, 0.0), 0.42, 0.50), ((0.55, 0.0), (0.72, 0.0), 0.52, 0.48),
              ((0.90, 0.20), (1.56, 0.12), 0.27, 0.235), ((0.88, -0.20), (1.40, -0.26), 0.27, 0.235),
              ((0.42, 0.36), (0.82, 0.62), 0.25, 0.215)],
             [[(1.60, -0.08), (1.36, -0.05), (1.02, -0.02)], [(1.04, 0.48), (0.88, 0.40), (0.66, 0.32)]]),
}


@dataclass(frozen=True, slots=True)
class Drawn:
    """A part of a limb: what it is made of, how deep it lies among the parts of its limb, and its name."""

    name: str
    part: Part
    layer: float


def bar(p: Array, one: Array, two: Array, thick: float, thin: float) -> Array:
    """The distance to a bar with round ends, whose straight sides touch both rounds."""
    way, lose = two - one, thick - thin
    long = np.linalg.norm(way)
    if long <= abs(lose) + 1e-6:  # the smaller round lies in the larger one
        return np.linalg.norm(p - (one if lose > 0 else two), axis=1) - max(thick, thin)
    lean = lose / long
    up = np.sqrt(1 - lean**2)
    along = (p - one) @ way / long
    aside = np.abs((p - one) @ np.array([-way[1], way[0]]) / long)
    at = along * up - aside * lean
    side = aside * up + along * lean - thick
    return np.where(at < 0, np.hypot(aside, along) - thick, np.where(at > long * up, np.hypot(aside, along - long) - thin, side))


def closed(outline: Array) -> Field:
    """A form given by its outline."""
    return lambda p: shapes.outside(p, outline)


def join(a: Array, b: Array, soft: float) -> Array:
    """Two forms as one, with a soft inner corner."""
    h = np.clip(0.5 + 0.5 * (b - a) / soft, 0, 1)
    return b + (a - b) * h - soft * h * (1 - h)


def both(a: Array, b: Array) -> Array:
    """Where two forms overlap; ink round the corner they make is round."""
    return np.minimum(np.maximum(a, b), 0) + np.hypot(np.maximum(a, 0), np.maximum(b, 0))


def cut(field: Field, low: Array, high: Array, grow: float = 0.0) -> Mesh:
    """Cut a flat piece out of the plane where the field is below `grow`."""
    low, high = low - grow - 2 * STEP, high + grow + 2 * STEP
    x, z = (np.arange(a, b + STEP, STEP) for a, b in zip(low, high))
    points = np.stack(np.meshgrid(x, z, indexing='ij'), axis=-1).reshape(-1, 2)
    value = field(points) - grow
    index = np.arange(len(points)).reshape(len(x), len(z))
    faces = np.stack([index[:-1, :-1], index[1:, :-1], index[1:, 1:], index[:-1, 1:]], axis=-1).reshape(-1, 4)
    faces = faces[(value[faces] < 0).any(axis=1)]
    used, faces = np.unique(faces, return_inverse=True)
    p, faces = points[used], faces.reshape(-1, 4)
    out = value[used] > 0
    for _ in range(5):  # the points outside move onto the edge
        q = p[out]
        d, e = field(q) - grow, 1e-3
        slope = np.column_stack([field(q + [e, 0]) - field(q - [e, 0]), field(q + [0, e]) - field(q - [0, e])]) / (2 * e)
        p[out] = q - (d / np.maximum(np.sum(slope**2, axis=1), 0.2))[:, None] * slope
    n = len(p)
    mesh = Mesh(np.column_stack([p[:, 0], np.zeros(n), p[:, 1]]), np.tile([0.0, -1.0, 0.0], (n, 1)), faces, flat=True)
    mesh.tone, mesh.form, mesh.rim = np.full(n, BASE), np.full(n, 0.40), np.full(n, -1.0)
    return mesh


def coloured(field: Field, low: Array, high: Array, colour: str, shade: float, rim: float) -> Part:
    """A piece with a crescent of shade away from the light and a thin bright edge toward it."""
    mesh = cut(field, low, high)
    p = mesh.verts[:, [0, 2]]
    mesh.tone = np.clip(-3 * field(p + shade * SHADE), -0.3, BASE)
    mesh.rim = field(p - rim * SHADE) if rim else mesh.rim
    return Part(mesh, colour, shell=False, outer=False)


def ink(mesh: Mesh) -> Part:
    """A line, or the ink behind a piece."""
    mesh.tone = mesh.form = mesh.rim = np.zeros(len(mesh.verts))
    return Part(mesh, 'ink', shell=False, outer=False)


def pen(path: Array, width: float, colour: str = 'ink') -> Part:
    """A line that begins thick and runs out."""
    mesh = shapes.wedge(np.column_stack([path[:, 0], np.zeros(len(path)), path[:, 1]]), width)
    part = ink(mesh)
    if colour != 'ink':
        mesh.tone, part.colour = np.full(len(mesh.verts), BASE), colour
    return part


def _bars(bars: Sequence[tuple[Array, Array, float, float]], soft: float) -> tuple[Field, Array, Array]:
    ends = np.array([end - r for one, two, a, b in bars for end, r in ((one, a), (two, b))])
    tops = np.array([end + r for one, two, a, b in bars for end, r in ((one, a), (two, b))])

    def field(p: Array) -> Array:
        whole = bar(p, *bars[0])
        for one in bars[1:]:
            whole = join(whole, bar(p, *one), soft)
        return whole

    return field, ends.min(axis=0), tops.max(axis=0)


def paw(shape: str, wrist: Array, turn: float, flip: bool, size: float, line: float) -> list[Drawn]:
    """A paw on its wrist, the fingers toward `turn` degrees (0 is right, 90 is up)."""
    bars, creases = PAWS[shape]
    a = np.radians(turn)
    place = size * np.array([[np.cos(a), -np.sin(a)], [np.sin(a), np.cos(a)]]) @ np.diag([1.0, -1.0 if flip else 1.0])

    def at(points: Sequence[Sequence[float]]) -> Array:
        return np.asarray(points, float) @ place.T + wrist

    field, low, high = _bars([(at([one])[0], at([two])[0], thick * size, thin * size) for one, two, thick, thin in bars], 0.05 * size)
    return [Drawn('paw ink', ink(cut(field, low, high, line)), 1.0),
            Drawn('paw', coloured(field, low, high, 'fur', 0.17, 0.05), 1.1),
            *(Drawn(f'paw crease {k}', pen(at(path), 0.95 * line), 1.25) for k, path in enumerate(creases))]


def sleeve(shoulder: Array, elbow: Array, wrist: Array, hole: Array, side: int, thick: float, line: float,
           bare: bool = False) -> list[Drawn]:
    """A sleeve from the armhole over the elbow to a rolled cuff.

    Args:
        shoulder: The joint in the body.
        elbow: Where the arm bends.
        wrist: Where the paw begins.
        hole: The edge of the vest where the sleeve comes out, and the side of the body below.
        side: -1 is left in the picture.
        thick: The radius of the arm.
        line: The width of the ink.
        bare: There is no shirt: the arm is fur down to the paw.
    """
    fore = (wrist - elbow) / np.linalg.norm(wrist - elbow)
    upper = (elbow - shoulder) / np.linalg.norm(elbow - shoulder)
    end = wrist - (0 if bare else 0.75) * fore
    order = np.argsort(hole[:, 1])

    def field(p: Array) -> Array:
        top = bar(p, shoulder, elbow, 1.04 * thick, 0.92 * thick)
        edge = np.interp(p[:, 1], hole[order, 1], hole[order, 0] * side)
        top = both(top, 0.94 * (edge - p[:, 0] * side))  # it comes out of the vest there
        return join(top, bar(p, elbow, end, 0.92 * thick, 0.78 * thick), 0.30)

    joints = np.array([shoulder, elbow, end])
    low, high = joints.min(axis=0) - 1.1 * thick, joints.max(axis=0) + 1.1 * thick
    across = np.array([-fore[1], fore[0]])
    middle = wrist - 0.45 * fore  # the cuff reaches round the end of the paw, which lies in it
    wide = 0.74 * thick
    fold = middle - 0.09 * fore
    band = [(middle - wide * across, fold, 0.32, 0.36), (fold, middle + wide * across, 0.36, 0.32)]
    roll, roll_low, roll_high = _bars(band, 0.05)
    parts = [Drawn('sleeve ink', ink(cut(field, low, high, line)), 0.0),
             Drawn('sleeve', coloured(field, low, high, 'fur' if bare else 'shirt', 0.20, 0.05), 0.1)]
    if bare:
        return parts
    bend = fore - upper
    if np.linalg.norm(bend) > 0.5:  # folds that run from the inner side of the elbow
        inner = bend / np.linalg.norm(bend)
        ray = elbow + np.linspace(0, 3 * thick, 90)[:, None] * inner
        start = ray[int(np.argmax(field(ray) > 0)) or -1]  # on the edge, in the corner of the bend
        path = np.array([start - thick * (a * inner + b * upper) for a, b in ((0, 0), (0.35, 0.06), (0.72, 0.24))])
        if roll(path[1:2])[0] > 2 * line:  # not where only its tip would look out from under the cuff
            parts.append(Drawn('sleeve fold', pen(path, 0.8 * line), 0.3))
    parts += [Drawn('cuff ink', ink(cut(roll, roll_low, roll_high, line)), 0.5),
              Drawn('cuff', coloured(roll, roll_low, roll_high, 'shirt', 0.13, 0.04), 0.6)]
    for k, share in enumerate((-0.45, 0.35)):
        from_here = middle + share * thick * across - 0.24 * fore
        path = np.array([from_here + a * fore + b * across for a, b in ((0, 0), (0.16, 0.05), (0.30, 0.02))])
        parts.append(Drawn(f'cuff fold {k}', pen(path, 0.55 * line, 'shirt_line'), 0.8))
    return parts
