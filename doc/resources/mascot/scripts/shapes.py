"""The building blocks of the figure: lofts, tubes, puffs and strokes as plain arrays.

The camera looks along `+y`: `x` points right, `z` up, and a smaller `y` is nearer to the viewer. Everything here is
numpy only; Blender receives the finished meshes.
"""

from collections.abc import Sequence
from dataclasses import dataclass, field

import numpy as np

Array = np.ndarray


@dataclass(slots=True)
class Mesh:
    """Vertices with their normals, the four-cornered faces, and the numbers the material reads."""

    verts: Array
    normals: Array
    faces: Array
    tone: Array | None = None
    marks: dict[str, Array] = field(default_factory=dict)
    swell: Array | None = None  # how much of the line each point takes; None is all of it
    flat: bool = False  # a flat piece without a back
    form: Array | None = None  # how much a point faces the light, for the swell of a form
    rim: Array | None = None  # positive close inside the outline
    inside: Array | None = None  # flat pieces: 0 in the middle, 1 at the rim


def spline(points: Sequence[Sequence[float]] | Array, count: int, closed: bool = False) -> Array:
    """Draw a smooth line through points (centripetal-like Catmull-Rom, evenly spaced along its length)."""
    p = np.asarray(points, float)
    if len(p) == 2 and not closed:
        t = np.linspace(0, 1, count)[:, None]
        return p[0] * (1 - t) + p[1] * t
    ring = np.vstack([p[-1], p, p[0], p[1]]) if closed else np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    fine = []
    u = np.linspace(0, 1, 24, endpoint=False)[:, None]
    for k in range(1, len(ring) - 2):
        a, b, c, d = ring[k - 1 : k + 3]
        fine.append(0.5 * (2 * b + (c - a) * u + (2 * a - 5 * b + 4 * c - d) * u**2 + (3 * b - a - 3 * c + d) * u**3))
    line = np.vstack([*fine, ring[-2][None]])
    length = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(line, axis=0), axis=1))])
    at = np.linspace(0, length[-1], count, endpoint=not closed)
    return np.stack([np.interp(at, length, line[:, k]) for k in range(line.shape[1])], axis=1)


def _unit(vectors: Array) -> Array:
    size = np.linalg.norm(vectors, axis=-1, keepdims=True)
    return vectors / np.where(size < 1e-12, 1, size)


def grid(points: Array, around: bool = True) -> Mesh:
    """Join rows of points to a surface.

    Args:
        points: `rows x columns x 3`.
        around: The last column joins the first one.
    """
    rows, cols, _ = points.shape
    index = np.arange(rows * cols).reshape(rows, cols)
    right = np.roll(index, -1, axis=1) if around else index[:, 1:]
    left = index if around else index[:, :-1]
    faces = np.stack([left[:-1], right[:-1], right[1:], left[1:]], axis=-1).reshape(-1, 4)
    verts = points.reshape(-1, 3)
    a, b, c, d = (verts[faces[:, k]] for k in range(4))
    flat = np.cross(c - a, d - b)
    normals = np.zeros_like(verts)
    for k in range(4):
        np.add.at(normals, faces[:, k], flat)
    normals = normals.reshape(rows, cols, 3)
    for row in (0, rows - 1):  # a row that is one point has one normal
        if np.ptp(points[row], axis=0).max() < 1e-6:
            normals[row] = normals[row].sum(axis=0)
    return Mesh(verts, _unit(normals.reshape(-1, 3)), faces)


def loft(z: Array, wide: Array, deep: Array, power: float = 2.2, x: Array | None = None, y: Array | None = None,
         cols: int = 128) -> Mesh:
    """Stack rounded cross-sections: half width and half depth at each height, from the bottom up."""
    turn = np.linspace(0, 2 * np.pi, cols, endpoint=False)
    c, s = np.cos(turn), np.sin(turn)
    ex = np.sign(c) * np.abs(c) ** (2 / power)
    ey = np.sign(s) * np.abs(s) ** (2 / power)
    px = np.outer(wide, ex) + (0 if x is None else np.asarray(x)[:, None])
    py = np.outer(deep, ey) + (0 if y is None else np.asarray(y)[:, None])
    pz = np.repeat(np.asarray(z)[:, None], cols, axis=1)
    return grid(np.stack([px, py, pz], axis=-1))


def ellipsoid(centre: Sequence[float], radii: Sequence[float], power: float = 2.0, rows: int = 48,
              cols: int = 96) -> Mesh:
    """A ball, stretched, or squared with a power above 2."""
    lat = np.linspace(-np.pi / 2, np.pi / 2, rows)
    ring = np.maximum(np.cos(lat), 0) ** (2 / power)
    rise = np.sign(np.sin(lat)) * np.abs(np.sin(lat)) ** (2 / power)
    mesh = loft(rise * radii[2], ring * radii[0], ring * radii[1], power, cols=cols)
    mesh.verts = mesh.verts + np.asarray(centre, float)
    return mesh


def tube(path: Sequence[Sequence[float]] | Array, radii: Sequence[float] | Array, flat: float = 1.0, count: int = 64,
         cols: int = 40, cap: float = 1.0) -> Mesh:
    """A round body along a line, with rounded ends.

    Args:
        path: Points of the line.
        radii: The radius at each of them.
        flat: Depth toward the viewer as a share of the radius.
        count: Rings along the line.
        cols: Points round it.
        cap: How far the ends bulge, as a share of the radius; 0 cuts them flat.
    """
    p = np.asarray(path, float)
    joined = spline(np.column_stack([p, np.asarray(radii, float)]), count)
    line, r = joined[:, :3], joined[:, 3]
    step = _unit(np.gradient(line, axis=0))
    bend = np.linspace(0, np.pi / 2, 9)[1:]
    head = [line[0] - step[0] * r[0] * cap * np.sin(b) for b in bend[::-1]]
    tail = [line[-1] + step[-1] * r[-1] * cap * np.sin(b) for b in bend]
    r = np.concatenate([r[0] * np.cos(bend[::-1]), r, r[-1] * np.cos(bend)])
    line = np.vstack([head, line, tail])
    step = np.vstack([np.repeat(step[:1], 8, 0), step, np.repeat(step[-1:], 8, 0)])
    toward = np.array([0.0, -1.0, 0.0])
    side = np.cross(step, toward)
    weak = np.linalg.norm(side, axis=1) < 0.15
    for k in np.flatnonzero(weak):  # a line that runs toward the viewer keeps the side it had
        near = np.flatnonzero(~weak)
        side[k] = side[near[np.argmin(np.abs(near - k))]] if len(near) else np.array([1.0, 0, 0])
    side = _unit(side)
    front = _unit(np.cross(side, step))
    turn = np.linspace(0, 2 * np.pi, cols, endpoint=False)
    ring = np.cos(turn)[None, :, None] * side[:, None, :] + flat * np.sin(turn)[None, :, None] * front[:, None, :]
    return _outward(grid(line[:, None, :] + r[:, None, None] * ring), line)


def _outward(mesh: Mesh, line: Array) -> Mesh:
    cols = len(mesh.verts) // len(line)
    if np.sum(mesh.normals * (mesh.verts - np.repeat(line, cols, 0))) < 0:
        mesh.normals = -mesh.normals
        mesh.faces = mesh.faces[:, ::-1]
    return mesh


def _dense(outline: Array, step: float = 0.14) -> Array:
    """Add points on long edges, so that a shade across a flat piece keeps a clean edge."""
    out = []
    for here, ahead in zip(outline, np.roll(outline, -1, 0)):
        count = max(1, int(np.ceil(np.linalg.norm(ahead - here) / step)))
        out.extend(here + (ahead - here) * k / count for k in range(count))
    return np.array(out)


def puff(outline: Array, height: float = 0.0, thick: float = 0.05, rings: int = 26) -> Mesh:
    """A cushion over a closed outline in the picture plane, the outline exactly kept.

    Args:
        outline: Points `(x, z)` round the shape, which must be seen whole from its middle.
        height: How far the middle rises toward the viewer.
        thick: Depth of the rim.
        rings: Steps from the middle to the rim.
    """
    o = _dense(np.asarray(outline, float))
    area = np.roll(o, -1, 0)
    if np.sum(o[:, 0] * area[:, 1] - area[:, 0] * o[:, 1]) < 0:
        o = o[::-1]
    middle = o.mean(axis=0)
    share = np.sin(np.linspace(0, np.pi / 2, rings))
    rows = []
    for s in share:
        flat = middle + (o - middle) * s
        rows.append(np.column_stack([flat[:, 0], np.full(len(o), -height * np.sqrt(max(0.0, 1 - s * s))), flat[:, 1]]))
    rows.append(np.column_stack([o[:, 0], np.full(len(o), thick), o[:, 1]]))
    mesh = grid(np.stack(rows))
    ahead, behind = np.roll(o, -1, 0), np.roll(o, 1, 0)
    along = _unit(_unit(ahead - o) + _unit(o - behind))
    out = np.column_stack([along[:, 1], np.zeros(len(o)), -along[:, 0]])
    n = mesh.normals.reshape(len(rows), len(o), 3)
    if n[: rings // 2, :, 1].mean() > 0:
        n *= -1
        mesh.faces = mesh.faces[:, ::-1]
    mesh.tone = None
    n[-1] = out
    if height <= 0:
        n[-2] = out
    mesh.normals = n.reshape(-1, 3)
    mesh.inside = np.repeat([*share.tolist(), 1.0], len(o))
    mesh.swell = mesh.inside**4
    mesh.flat = True
    return mesh


def stroke(path: Sequence[Sequence[float]] | Array, width: float, ends: tuple[float, float] = (0.55, 0.55),
           count: int = 48) -> Mesh:
    """A pen line through points in space, a little thinner at its ends."""
    line = spline(path, count)
    at = np.linspace(0, 1, count)
    swell = np.minimum(1, np.minimum(ends[0] + (1 - ends[0]) * at / 0.3, ends[1] + (1 - ends[1]) * (1 - at) / 0.3))
    return tube(line, swell * width / 2, flat=0.35, count=count, cols=14)


def rounded(corners: Sequence[Sequence[float]], radius: float | Sequence[float], steps: int = 8) -> Array:
    """Round the corners of a polygon."""
    p = np.asarray(corners, float)
    r = np.broadcast_to(np.asarray(radius, float), len(p))
    out = []
    for k in range(len(p)):
        before, here, after = p[k - 1], p[k], p[(k + 1) % len(p)]
        a, b = before - here, after - here
        cut = min(r[k], 0.48 * np.linalg.norm(a), 0.48 * np.linalg.norm(b))
        start, end = here + _unit(a) * cut, here + _unit(b) * cut
        for t in np.linspace(0, 1, steps):
            out.append((1 - t) ** 2 * start + 2 * t * (1 - t) * here + t * t * end)
    return np.array(out)


def hull(points: Array) -> Array:
    """The rubber band round points of the picture, counter-clockwise."""
    p = np.unique(np.round(points, 3), axis=0)
    if len(p) > 900:
        p = p[:: len(p) // 900]
    rows = [tuple(q) for q in p]

    def half(run: list[tuple[float, float]]) -> list[tuple[float, float]]:
        band: list[tuple[float, float]] = []
        for x, z in run:
            while len(band) > 1:
                (ax, az), (bx, bz) = band[-2:]
                if (bx - ax) * (z - az) - (bz - az) * (x - ax) > 0:
                    break
                band.pop()
            band.append((x, z))
        return band[:-1]

    return np.array(half(rows) + half(rows[::-1]))


def outside(points: Array, outline: Array) -> Array:
    """How far points lie outside a closed outline of any form; negative inside."""
    if len(outline) > 150:  # an outline is drawn finer than its distance has to be known
        outline = outline[:: len(outline) // 110]
    points, outline = points.astype(np.float32), outline.astype(np.float32)
    ahead = np.roll(outline, -1, 0)
    along = ahead - outline
    result = np.empty(len(points))
    for first in range(0, len(points), 1500):  # in parts, so that the memory stays small
        p = points[first : first + 1500, None]
        away = p - outline[None]
        share = np.clip((away * along).sum(-1) / np.maximum((along**2).sum(-1), 1e-12), 0, 1)
        far = np.sqrt((((away - share[..., None] * along)) ** 2).sum(-1).min(axis=1))
        between = (outline[:, 1] > p[..., 1]) != (ahead[:, 1] > p[..., 1])
        rise = np.where(np.abs(along[:, 1]) < 1e-12, 1e-12, along[:, 1])
        right = p[..., 0] < outline[:, 0] + along[:, 0] * (p[..., 1] - outline[:, 1]) / rise
        within = (between & right).sum(axis=1) % 2 == 1
        result[first : first + 1500] = np.where(within, -far, far)
    return result


def rim_of(mesh: Mesh) -> Array:
    """The outline of a flat piece where it is now, in the plane of the picture."""
    return mesh.verts[-int(np.sum(mesh.inside == mesh.inside[-1])) // 2 :][:, [0, 2]]


def wedge(path: Sequence[Sequence[float]] | Array, width: float, count: int = 26) -> Mesh:
    """A pen line that is broad where it leaves the outline and runs out in a point."""
    at = np.linspace(0, 1, count)
    return tube(spline(path, count), width / 2 * (1 - 0.80 * at**1.6), flat=0.35, count=count, cols=14)


def move(mesh: Mesh, matrix: Array) -> Mesh:
    """Place a mesh with a `4 x 4` matrix of turns and shifts."""
    turn = matrix[:3, :3]
    return Mesh(mesh.verts @ turn.T + matrix[:3, 3], _unit(mesh.normals @ turn.T), mesh.faces, mesh.tone, mesh.marks, mesh.swell,
                mesh.flat, mesh.form, mesh.rim, mesh.inside)


def matrix(shift: Sequence[float] = (0, 0, 0), yaw: float = 0, roll: float = 0, pitch: float = 0,
           scale: float = 1, about: Sequence[float] = (0, 0, 0)) -> Array:
    """Turn about a point, then shift; angles in degrees.

    `yaw` turns to the right of the picture, `roll` tips to the right of the picture, `pitch` bows toward the viewer.
    """
    a, b, c = np.radians([yaw, roll, pitch])
    turn_z = np.array([[np.cos(a), -np.sin(a), 0], [np.sin(a), np.cos(a), 0], [0, 0, 1]])
    turn_y = np.array([[np.cos(b), 0, np.sin(b)], [0, 1, 0], [-np.sin(b), 0, np.cos(b)]])
    turn_x = np.array([[1, 0, 0], [0, np.cos(c), -np.sin(c)], [0, np.sin(c), np.cos(c)]])
    m = np.eye(4)
    m[:3, :3] = scale * turn_y @ turn_z @ turn_x
    m[:3, 3] = np.asarray(about, float) + np.asarray(shift, float) - m[:3, :3] @ np.asarray(about, float)
    return m


def apply_all(m: Array, points: Array) -> Array:
    """Move many points."""
    return points @ m[:3, :3].T + m[:3, 3]


def apply(m: Array, point: Sequence[float]) -> Array:
    """Move one point."""
    return m[:3, :3] @ np.asarray(point, float) + m[:3, 3]
