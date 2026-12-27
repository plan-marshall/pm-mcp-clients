"""The figure: every part of the mascot, built from the values of a candidate and a pose.

`build` returns groups in the order they are drawn, the farthest first. Each group is drawn on a layer of its own, so
parts of different groups never cut through each other; within a group the parts lie in real space.
"""

from collections.abc import Callable, Mapping, Sequence
from dataclasses import dataclass, field

import numpy as np

import letters
import paws
import shapes
from rig import Pose, Skeleton
from shapes import Array, Mesh

BASE = 0.3
# the left foot of the source picture, in halves of its length and in its height, and the lines between its toes
FOOT = [(-1.0, 0.40), (-0.94, 0.62), (-0.81, 0.81), (-0.61, 0.95), (-0.34, 1.0), (-0.04, 0.95), (0.26, 0.83), (0.55, 0.71),
        (0.82, 0.63), (0.97, 0.58), (1.0, 0.43), (0.94, 0.30), (0.75, 0.18), (0.42, 0.07), (0.02, 0.02), (-0.20, 0.0),
        (-0.40, 0.01), (-0.48, 0.05), (-0.62, 0.03), (-0.78, 0.07), (-0.85, 0.12), (-0.96, 0.22)]
# the holster of the source picture, from the middle of its opening: the rim, the pocket below it, the grip above
POCKET_RIM = [(-0.42, 0.12), (-0.26, -0.01), (-0.04, -0.08), (0.19, -0.07), (0.41, 0.03)]
POCKET = [(0.41, 0.03), (0.42, -0.27), (0.38, -0.65), (0.33, -1.0), (0.25, -1.22), (0.11, -1.31), (-0.06, -1.29),
          (-0.19, -1.18), (-0.30, -0.89), (-0.365, -0.39), (-0.42, 0.12)]
GRIP = [(-0.10, 0.54), (0.15, 0.66), (0.33, 0.78), (0.48, 0.84), (0.56, 0.68), (0.50, 0.47), (0.38, 0.34), (0.28, 0.20),
        (0.26, -0.10), (-0.12, -0.10), (-0.10, 0.27)]
TOES = [[(-0.87, 0.08), (-0.83, 0.32), (-0.62, 0.62)], [(-0.48, 0.0), (-0.45, 0.22), (-0.27, 0.52)]]
LIGHT = np.array([-0.46, -0.68, 0.57]) / np.linalg.norm([-0.46, -0.68, 0.57])


@dataclass(slots=True)
class Part:
    """One mesh with the name of its colour."""

    mesh: Mesh
    colour: str
    shell: bool = True  # drawn round by the thin line
    outer: bool = True  # drawn round by the thick line of its group
    ear: bool = False  # stays behind the head
    laid: bool = False  # a line that already lies on its surface
    ahead: float = 0.0  # how far it is drawn before the parts of its group
    faced: bool = False  # drawn for the viewer: it keeps facing them when the figure is turned


@dataclass(slots=True)
class Group:
    """Parts that share one outline."""

    name: str
    dusk: float = 0.0  # where the shade begins
    rim: float = 0.0  # how wide the light rim is
    parts: list[Part] = field(default_factory=list)

    def add(self, mesh: Mesh, colour: str, shell: bool = True, outer: bool = True) -> Mesh:
        """Add a mesh; the shade follows from the direction of its surface unless it was set by hand.

        A tone below 0 lies in the shade; `BASE` is the plain colour.
        """
        n = mesh.normals
        if mesh.tone is None:
            mesh.tone = n @ LIGHT - self.dusk
        if mesh.form is None:
            mesh.form = np.full(len(n), 0.35) if mesh.flat and mesh.verts[:, 1].std() < 0.05 else n @ LIGHT
        if mesh.rim is None:
            size = min(np.ptp(mesh.verts[:, 0]), np.ptp(mesh.verts[:, 2])) / 2
            aside = np.hypot(n[:, 0], n[:, 2])
            if mesh.flat:
                deep = (1 - mesh.inside) * size
                middle = mesh.verts.mean(axis=0)
                way = mesh.verts - middle
                way = way / np.maximum(np.linalg.norm(way, axis=1, keepdims=True), 1e-6)
            else:
                deep = np.where(n[:, 1] < 0.02, size * (1 - np.minimum(aside, 1)), 9)
                way = n / np.maximum(aside, 1e-6)[:, None]
            lit = way @ np.array([-0.55, 0, 0.83])
            mesh.rim = np.minimum(self.rim - deep, 0.12 * (lit + 0.25))
        self.parts.append(Part(mesh, colour, shell, outer))
        return mesh

    def line(self, mesh: Mesh) -> None:
        """Add a pen line."""
        mesh.tone = mesh.form = mesh.rim = np.zeros(len(mesh.verts))
        self.parts.append(Part(mesh, 'ink', shell=False, outer=False))


def _curve(points: Sequence[tuple[float, float]]) -> Callable[[Array], Array]:
    """A smooth function through points, given by rising place."""
    line = shapes.spline(points, 200)
    keep = np.concatenate([[True], np.diff(np.maximum.accumulate(line[:, 0])) > 0])
    return lambda at: np.interp(at, line[keep, 0], line[keep, 1])


class Figure:
    """Builds the groups of one candidate in one pose."""

    def __init__(self, v: Mapping[str, float], pose: Pose) -> None:
        self.v = v
        self.pose = pose
        self.bones = Skeleton(v, pose)
        self.groups: dict[str, Group] = {}
        self.pen = v['line_in']
        self.sides = _curve([(-0.45, 0.72 * v['hip_w']), (-0.2, 0.95 * v['hip_w']), (0.0, v['hip_w']),
                             (max(v['belly_low'], 0.05), v['belly_w']), (0.80, v['shoulder_w']),
                             (0.92, 0.92 * v['shoulder_w']), (1.03, 0.56 * v['shoulder_w'])])
        self.dusk = -0.95 + 1.20 * v['shade']

    def group(self, name: str) -> Group:
        """Return a group by name, a new one when there is none yet."""
        return self.groups.setdefault(name, Group(name, self.dusk, 0.05 * self.v['rim']))

    def plain(self, mesh: Mesh) -> Array:
        """The shade of a form without a light spot."""
        return np.minimum(mesh.normals @ LIGHT - self.dusk, 0.99 - self.dusk - 0.25)

    def crescent(self, points: Array, outline: Array, reach: float, ticks: float = 1.0,
                 way: tuple[float, float] = (0.50, -0.87)) -> Array:
        """A shade along the lower right edge of a form, with a hard edge and the small ticks of a pen.

        Args:
            points: Places in the picture.
            outline: The form, in the picture.
            reach: How broad the shade is.
            ticks: How strongly its edge is broken; 0 leaves it smooth.
            way: Where the shade lies.
        """
        middle = outline.mean(axis=0)
        angle = np.arctan2(points[:, 1] - middle[1], points[:, 0] - middle[0])
        saw = (angle * 9 / (2 * np.pi) + 0.35 * np.sin(2 * angle + 0.7)) % 1
        edge = 1 + 0.14 * np.sin(5 * angle + 1) + ticks * 0.55 * np.maximum(0, 1 - saw / 0.16)
        size = reach * (0.55 + 0.9 * self.v['shade'])
        moved = points + np.array(way) * (size * edge)[:, None]
        return np.clip(-4 * shapes.outside(moved, outline), -1.2, BASE)

    def lower(self, mesh: Mesh, line: Array, thick: Array, cut: float) -> Array:
        """The same shade on a round body along a line: what lies farther to the lower right than `cut` radii."""
        p = mesh.verts
        fine, rough = np.linspace(0, 1, 160), np.linspace(0, 1, len(line))
        thick = np.interp(fine, rough, thick)
        line = np.column_stack([np.interp(fine, rough, line[:, k]) for k in range(3)])
        gap = np.linalg.norm(p[:, None, [0, 2]] - line[None][:, :, [0, 2]], axis=-1)
        near = gap.argmin(axis=1)
        aside = ((p - line[near])[:, [0, 2]] @ np.array([0.50, -0.87])) / thick[near]
        along = near / len(line) + 0.02 * p[:, 0]
        tick = 0.16 * np.maximum(0, 1 - ((along * 4.3 + 0.35) % 1) / 0.14)
        wave = 0.05 * np.sin(11 * along + 0.6) - tick
        return np.clip(2.6 * (cut - 0.45 * (self.v['shade'] - 0.5) - aside + wave), -1.2, BASE)

    # --- the head -------------------------------------------------------------------------------------------------

    def head_width(self, z: Array | float) -> Array:
        """Half the width of the head at a height over the chin."""
        v = self.v
        middle = v['head_low'] * v['head_h']
        z = np.asarray(z, float)
        below = np.clip((middle - z) / middle, 0, 1)
        above = np.clip((z - middle) / (v['head_h'] - middle), 0, 1)
        lower = np.maximum(0, 1 - below ** v['head_jaw']) ** (1 / v['head_jaw'])
        upper = np.maximum(0, 1 - above ** v['head_top']) ** (1 / v['head_top'])
        return v['head_w'] * np.where(z < middle, lower, upper)

    def face(self, x: float, z: float, lift: float = 0.0) -> Array:
        """The point of the face over a place in the picture, in the space of the head."""
        v = self.v
        wide = float(self.head_width(z))
        y = -0.85 * wide * max(0.0, 1 - min(1.0, abs(x) / max(wide, 1e-6)) ** 2.2) ** (1 / 2.2)
        rise = 1 - (x / v['muz_w']) ** 2 - ((z - self.muzzle_z) / v['muz_h']) ** 2
        if rise > 0:
            y = min(y, self.muzzle_y - v['muz_out'] * 1.6 * rise**0.5)
        return np.array([x, y - lift, z])

    @property
    def muzzle_z(self) -> float:
        """The height of the middle of the muzzle over the chin."""
        return self.v['muz_z'] * self.v['head_h']

    @property
    def muzzle_y(self) -> float:
        """How far in front of the middle of the head the muzzle begins."""
        return -0.85 * float(self.head_width(self.muzzle_z)) * 0.93 + 0.35 * self.v['muz_out']

    def on_face(self, points: Sequence[tuple[float, float]], lift: float = 0.10, count: int = 24) -> Array:
        """Lay a line of the picture on the face."""
        line = shapes.spline(points, count)
        return np.array([shapes.apply(self.head, self.face(x, z, lift)) for x, z in line])

    @property
    def head(self) -> Array:
        """The space of the head: the chin at the origin."""
        return self.bones.head @ shapes.matrix(shift=(0, 0, self.bones.chin))

    def decal(self, outline: Array, x: float, z: float, lift: float, height: float = 0.0,
              base: Array | None = None, spot: Array | None = None) -> Mesh:
        """A flat shape on the head that keeps its form when the head turns, as a cartoon does."""
        frame = self.head if base is None else base
        middle = shapes.apply(frame, self.face(x, z, 0) if spot is None else spot)
        turned = frame[:3, :3]
        up = np.array([turned[0, 2], turned[2, 2]])
        up /= np.linalg.norm(up)
        across = np.array([up[1], -up[0]])
        narrow = 0.55 + 0.45 * min(1.0, np.hypot(turned[0, 0], turned[2, 0]))
        o = np.asarray(outline, float)
        flat = np.outer(o[:, 0] * narrow, across) + np.outer(o[:, 1], up)
        mesh = shapes.puff(flat, height)
        mesh.verts = mesh.verts + middle - np.array([0, lift, 0])
        return mesh

    def build_head(self) -> None:
        """The head with its ears and its face."""
        v, g = self.v, self.group('head')
        z = v['head_h'] * (1 - np.cos(np.linspace(0, np.pi, 110))) / 2
        wide = self.head_width(z)
        skull = shapes.loft(z, wide, wide * 0.85, 2.2, cols=160)
        skull.marks = self.coat(skull.verts)
        local = skull.verts
        skull = shapes.move(skull, self.head_still)
        skull.verts[:, 1] += 2.5 * abs(self.bones.slide)  # behind the face, which does turn
        skull.tone = self.plain(skull)
        if v['core'] > 0.05:
            side = np.column_stack([wide, z])[1:-1]
            whole = np.vstack([side, side[::-1] * [-1, 1]])
            skull.tone = self.crescent(local[:, [0, 2]], whole, 0.14 + 0.32 * v['chin'], way=(0.42, -0.91))
            if v['chin'] < 0.7:  # no darker core there
                skull.tone = np.maximum(skull.tone, -0.35)
        # the brim darkens the brow: a shade laid by hand, along the line of the brim
        brim = v['hat_z'] * v['head_h'] - (0.16 + 0.34 * v['cast']) * v['hat_size'] + 0.42 * (np.abs(local[:, 0]) / 1.9) ** 2
        skull.tone = np.minimum(skull.tone, np.where(local[:, 1] < 0.3, (brim - local[:, 2]) * 3, 1))
        g.add(skull, 'fur', shell=False)
        self.build_tufts(g)
        self.build_ears()
        self.build_muzzle(g)
        self.build_eyes(g)

    def coat(self, p: Array) -> dict[str, Array]:
        """Where the light stripe and the dark patch lie, positive inside."""
        v = self.v
        marks: dict[str, Array] = {}
        x, z = p[:, 0], p[:, 2] / v['head_h']
        front = np.where(p[:, 1] < 0, 0.0, -1.0)
        if v['blaze'] > 0.02:
            half = v['blaze'] * v['head_w'] * (0.30 + 0.45 * np.clip(0.62 - z, 0, 1) ** 1.2)
            marks['light'] = half - np.abs(x + 0.10 * np.sin(z * 9)) + front
        if v['patch'] > 0.02:
            middle = 0.95 * v['head_w']
            wave = 0.10 * np.sin(5 * z * v['head_h'] / 2 + 1.0)
            reach = np.hypot((x - middle) / (1.55 * v['patch'] * v['head_w'] * 0.75),
                             (z - 0.60) / (0.55 * v['patch'] ** 0.5))
            marks['dark'] = 1 - reach + wave
        return marks

    def build_tufts(self, g: Group) -> None:
        v = self.v
        if v['tuft'] < 0.05:
            return
        size = v['tuft']
        for side in (-1, 1):
            for share, long in ((0.47, 1.0), (0.36, 0.9)):
                z = share * v['head_h']
                x = side * float(self.head_width(z))
                tip = np.array([x + side * 0.50 * size * long, z - 0.38 * size])
                top, low = np.array([x - side * 0.26, z + 0.75 * size]), np.array([x - side * 0.22, z - 0.50 * size])
                upper = shapes.spline([top, (top + tip) / 2 + [-side * 0.10 * size, -0.06 * size], tip], 14)
                lower = shapes.spline([tip, (low + tip) / 2 + [-side * 0.04 * size, -0.10 * size], low], 14)
                outline = np.vstack([upper, lower[1:], [[x - side * 0.5, z]]])
                mesh = shapes.puff(outline)
                mesh.verts[:, 1] += 0.0
                mesh.tone = np.full(len(mesh.verts), BASE)
                moved = shapes.move(mesh, self.head_still)
                moved.verts[:, 1] += 2.5 * abs(self.bones.slide)
                g.add(moved, 'dark' if side > 0 and v['patch'] > 0.45 else 'fur', shell=False)

    def build_ears(self) -> None:
        """Two ears of one shape, from a round bear's ear to a hanging petal."""
        v = self.v
        g = self.group('ears')
        z = v['ear_z'] * v['head_h']
        for side in (-1, 1):
            root = np.array([side * (float(self.head_width(z)) - 0.30), z])
            at = np.sin(np.linspace(0, np.pi / 2, 40))
            widest = v['ear_petal']
            rise = np.sqrt(np.maximum(0, 1 - ((widest - at) / (widest + 0.35)) ** 2))
            fall = np.sqrt(np.maximum(0, 1 - ((at - widest) / (1 - widest)) ** 2))
            thick = v['ear_w'] * np.where(at < widest, rise, fall)
            angle = np.radians(v['ear_angle'] + v['ear_bend'] * at)
            step = np.diff(at, prepend=0.0) * v['ear_len']
            line = np.column_stack([np.cumsum(side * np.cos(angle) * step), np.cumsum(np.sin(angle) * step)]) + root
            path = np.column_stack([line[:, 0], np.full(40, -0.1), line[:, 1]])
            outer = shapes.tube(path, np.maximum(thick, 0.01), flat=0.4, count=110, cap=0.0)
            colour = 'dark' if side > 0 and v['patch'] > 0.45 else 'fur'
            g.add(shapes.move(outer, self.head), colour)
            middle = path[int(np.searchsorted(at, widest))]
            inside = middle + (path - middle) * 0.74 + np.array([-side * 0.20, -0.60, -0.08])
            inner = shapes.tube(inside, np.maximum(thick * 0.62, 0.01), flat=0.12, count=110, cap=0.0)
            inner = shapes.move(inner, self.head)
            inner.tone = np.full(len(inner.verts), BASE)
            if v['detail'] >= 0.3:
                curl = np.array([(0.02, 0.22), (0.24, 0.27), (0.40, 0.10)]) * v['ear_w'] * 1.15
                lobe = np.array([(-0.10, -0.02), (0.12, 0.08), (0.16, -0.12), (-0.02, -0.22)]) * v['ear_w'] * 1.15
                for bow in (curl, lobe):
                    where = np.column_stack([root[0] + side * (bow[:, 0] + 0.36), np.full(len(bow), -0.95),
                                             root[1] + bow[:, 1] + 0.10])
                    g.line(shapes.move(shapes.stroke(where, self.pen * 1.1, (0.7, 0.5), 24), self.head))
            g.add(inner, 'ear_in' if colour == 'fur' else 'ear_dark', shell=False, outer=False)

    def build_muzzle(self, g: Group) -> None:
        """Muzzle, nose, mouth and teeth."""
        v, pose = self.v, self.pose
        mz = self.muzzle_z
        ball = shapes.ellipsoid((0, self.muzzle_y, mz), (v['muz_w'], v['muz_out'] * 1.6, v['muz_h']))
        g.add(shapes.move(ball, self.head), 'cream', shell=False)
        nz = mz + v['nose_z'] * v['muz_h']
        turn = np.linspace(0, 2 * np.pi, 72, endpoint=False)
        c, s = np.cos(turn), np.sin(turn)
        point = np.where(s < 0, 1 - 0.32 * np.abs(s) ** 1.5, 1.0)
        nose = np.column_stack([v['nose_w'] * np.sign(c) * np.abs(c) ** 0.85 * point, v['nose_h'] * s])
        lift = 0.30
        nose = self.decal(nose, 0, nz, lift, 0.18)
        g.add(nose, 'nose', outer=False)
        low = mz - 0.36 * v['muz_h']
        half = v['mouth_w'] * pose.mouth_width
        rise = v['smile'] * pose.smile
        join = low + v['cleft'] * 0.34 * v['muz_h']
        tip = pose.mouth_tip
        self.build_teeth(g, join, low)
        g.line(shapes.stroke(self.on_face([(0, nz - 1.15 * v['nose_h']), (0, join)], lift + 0.02), self.pen * 1.15,
                             (1, 1)))
        bow = np.linspace(-1, 1, 11)
        points = [(b * half, join + rise * abs(b) ** 2.3 + tip * b) for b in bow]
        if v['cleft'] > 0.15:
            for side in (-1, 1):  # two small bows that meet under the nose
                b = np.linspace(0, 1, 13)
                bow = join - v['cleft'] * 0.20 * v['muz_h'] * np.sin(np.pi * b) + 0.55 * rise * b**3 + side * tip * b
                g.line(shapes.stroke(self.on_face(np.column_stack([side * half * b, bow]), lift), self.pen * 1.15,
                                     (1, 0.7)))
        elif pose.mouth_open <= 0:
            g.line(shapes.stroke(self.on_face(points, lift), self.pen * (1.25 if pose.smile >= 0.3 else 1.5), (0.8, 0.8)))
        if pose.mouth_open > 0:  # a small round mouth
            round_ = np.column_stack([0.19 * c, 0.27 * s]) * pose.mouth_open
            hole = self.decal(round_, 0, join - 0.16 * pose.mouth_open, lift + 0.05)
            hole.tone = np.zeros(len(hole.verts))
            g.add(hole, 'ink', shell=False, outer=False)
        for side in (-1, 1):  # the small creases that end the smile
            if v['cleft'] > 0.15 or pose.smile < 0.3:
                break
            x, z = side * half, low + rise + side * tip
            g.line(shapes.stroke(self.on_face([(x - side * 0.10, z + 0.07), (x + side * 0.02, z + 0.06),
                                               (x + side * 0.07, z - 0.05)], lift, 10), self.pen, (0.6, 0.6)))
        if v['cleft'] < 0.6 and pose.smile >= 0.3:
            chin = low - 0.24 * v['muz_h']
            g.line(shapes.stroke(self.on_face([(-0.20, chin + 0.03), (0, chin), (0.20, chin + 0.03)], lift, 10),
                                 self.pen * 0.8, (0.4, 0.4)))

    def build_teeth(self, g: Group, join: float, low: float) -> None:
        size = self.v['teeth']
        if size < 0.06:
            return
        wide, tall = 0.62 * size, size
        for side in (-1, 1):
            box = shapes.rounded([(-wide / 2, 0), (wide / 2, 0), (wide / 2 * 0.92, -tall), (-wide / 2 * 0.92, -tall)],
                                 [0.03, 0.03, 0.3 * wide, 0.3 * wide])
            box[:, 0] += side * wide * 0.52
            mesh = self.decal(box, 0, join - 0.02, 0.42)
            mesh.tone = np.full(len(mesh.verts), BASE)
            g.add(mesh, 'tooth', outer=False)

    def build_eyes(self, g: Group) -> None:
        """Eyes, their light, lids and brows."""
        v, pose = self.v, self.pose
        turn = np.linspace(0, 2 * np.pi, 64, endpoint=False)
        ring = np.column_stack([np.cos(turn), np.sin(turn)])
        z = v['eye_z'] * v['head_h']
        for side, (up, tip) in ((-1, pose.brow_left), (1, pose.brow_right)):
            x = side * v['eye_x']
            shape = ring * [v['eye_w'], v['eye_h'] * (1 - 0.5 * pose.lids)]
            eye = self.decal(shape + [pose.look[0] * 0.10, pose.look[1] * 0.10], x, z, 0.22)
            eye.tone = np.zeros(len(eye.verts))
            g.add(eye, 'ink', shell=False, outer=False)
            small = v['eye_light'] * 1.15 * min(v['eye_w'], v['eye_h'])
            at = [0.22 * v['eye_w'] + pose.look[0] * 0.55 * v['eye_w'],
                  (0.34 + 0.55 * pose.look[1]) * v['eye_h'] * (1 - 0.5 * pose.lids)]
            light = self.decal(ring * [small, small * 1.3] + at, x, z, 0.30)
            light.tone = np.full(len(light.verts), BASE)
            g.add(light, 'white', shell=False, outer=False)
            if v['brow_len'] > 0.05:
                bz = z + v['eye_h'] + v['brow_gap'] * 0.85 + up
                half = v['brow_len'] * pose.brow_len / 2
                bx = x * 1.12
                rise = 0.32 * v['brow_len']
                arch = [(bx - side * half, bz - 0.10 * rise + tip), (bx - side * 0.1 * half, bz + 0.18 * rise),
                        (bx + side * half, bz - 0.95 * rise - tip)]
                g.line(shapes.stroke(self.on_face(arch, 0.24), v['brow_w'] * (1 + 0.7 * (pose.brow_len - 1)), (0.6, 0.6), 28))

    # --- the hat --------------------------------------------------------------------------------------------------

    @property
    def head_still(self) -> Array:
        """The space of the head without its turn to the side, for what keeps its form."""
        return self.bones.head_still @ shapes.matrix(shift=(0, 0, self.bones.chin))

    @property
    def hat_still(self) -> Array:
        """The space of the hat without its turn to the side."""
        return self.head_still @ np.linalg.inv(self.head) @ self.hat

    def slid(self, x: Array) -> Array:
        """Where a place of the hat goes when the head turns: the middle slides most, the far side draws in."""
        return x + self.bones.slide * (0.60 * np.clip(1 - (x / 3.5) ** 2, 0, 1) - 0.14 * np.abs(x))

    @property
    def hat(self) -> Array:
        """The space of the hat: the middle of the front brim's lower edge at the origin."""
        v, pose = self.v, self.pose
        at = (0.14 + pose.hat_shift[0], 0, v['hat_z'] * v['head_h'] + pose.hat_shift[1])
        return self.head @ shapes.matrix(shift=at, roll=v['hat_tilt'] + pose.hat_tip, scale=v['hat_size'])

    def build_hat(self) -> None:
        """Crown, band, brim and star."""
        v = self.v
        back = self.group('hat_back')
        lobe = np.array([(-1.70, 0.80), (-1.95, 0.96), (-2.36, 1.24), (-2.80, 1.45), (-3.17, 1.36), (-3.41, 1.05),
                         (-3.46, 0.70), (-3.36, 0.30), (-3.10, -0.15), (-2.76, -0.45), (-2.36, -0.55), (-1.6, -0.2)])
        for side in (-1, 1):
            o = shapes.spline(self.brim(lobe) * [-side, 1], 90, closed=True)
            o[:, 0] = self.slid(o[:, 0])
            mesh = shapes.puff(o, 0.55)
            mesh.verts[:, 1] += 0.4
            edge = mesh.verts - mesh.verts.mean(axis=0)
            outer = edge[:, 0] * side + 0.35 * edge[:, 2]
            mesh.tone = np.where(mesh.inside > 0, BASE - 6 * (0.875 - mesh.inside), -1)  # a rolled edge, lit
            mesh.tone = np.clip(np.minimum(mesh.tone, 2.0 * (outer + 0.35)), -0.2, BASE)
            back.add(shapes.move(mesh, self.hat_still), 'hat')

        g = self.group('hat')
        t = np.linspace(0, np.pi / 2, 46)
        tall = 2.42 * v['hat_tall']
        rise = np.sin(t) ** (2 / 5)
        wide = (1.93 - 0.34 * rise) * np.maximum(np.cos(t), 0) ** (2 / 5)
        z = 0.36 + tall * rise
        crown = shapes.loft(z, wide, wide * 0.88, 2.0, cols=160)
        x, height = crown.verts[:, 0], (crown.verts[:, 2] - 0.36) / tall
        crown.verts[:, 2] -= v['hat_dent'] * np.exp(-(((x - 0.6 * self.bones.slide) / 0.46) ** 2)) * np.clip((height - 0.55) / 0.45, 0, 1) ** 1.5
        crown.verts[:, 2] -= 0.10 * np.clip((np.abs(x) - 0.95) / 0.6, 0, 1) ** 2 * height
        foot = np.interp(np.abs(crown.verts[:, 0]), [0, 0.95, 1.93], [0.30, 0.36, 0.86])
        crown.verts[:, 2] = np.maximum(crown.verts[:, 2], foot)
        crown = shapes.grid(crown.verts.reshape(46, 160, 3))
        x, height, front = crown.verts[:, 0], crown.verts[:, 2] / tall, crown.verts[:, 1] < 0
        crown = shapes.move(crown, self.hat_still)
        crown.tone = crown.normals @ LIGHT - self.dusk
        if v['core'] > 0.05:  # the two dents of a felt hat, and the shade that runs down its right side
            for at, lean in ((-1.12, 0.32), (1.16, -0.32)):
                u = (x - at - 0.9 * self.bones.slide - lean * (height - 0.72)) / 0.21
                dent = np.hypot(u, (height - 0.72) / 0.24) + 0.10 * np.sin(14 * height)
                crown.tone = np.where(front, np.minimum(crown.tone, np.clip(3 * (dent - 1), -0.35, 2)), crown.tone)
        g.add(crown, 'hat', shell=False)
        around = np.linspace(-np.pi, np.pi, 100)
        ring = np.stack([np.column_stack([1.97 * w * np.sin(around), -1.97 * 0.88 * w * np.cos(around),
                                          np.full(100, h) + 0.34 * np.abs(np.sin(around)) ** 2.2])
                         for h, w in ((0.30, 1.0), (0.74, 0.975))])
        band = shapes.move(shapes.grid(ring, around=False), self.hat_still)
        band.tone = np.full(len(band.verts), BASE)
        g.add(band, 'band', shell=False, outer=False)
        g.line(shapes.move(shapes.stroke(ring[1][18:82] * [1.005, 1.02, 1], self.pen * 0.8, count=70), self.hat_still))
        self.build_brim(g)
        if self.pose.star_on_hat:
            base = self.hat
            self.build_star(self.group('star'), base, np.array([-0.02, -1.5, 1.36 * v['hat_tall']]), v['star'])

    def brim(self, points: Array) -> Array:
        """Widen and turn up what lies outside the crown; points of the left side or of both."""
        v = self.v
        p = np.asarray(points, float)
        side = np.where(p[:, 0] < 0, -1.0, 1.0)
        far = np.maximum(np.abs(p[:, 0]) - 1.8, 0)
        lift = np.radians(v['brim_up']) * np.minimum(far / 0.8, 1)
        out = far * v['brim_w']
        high = p[:, 1] - 0.45
        x = np.where(far > 0, out * np.cos(lift) - high * np.sin(lift) * (far > 0), 0)
        z = np.where(far > 0, out * np.sin(lift) + high * np.cos(lift), high)
        return np.column_stack([side * (np.minimum(np.abs(p[:, 0]), 1.8) + x), z + 0.45])

    def build_brim(self, g: Group) -> None:
        """The front of the brim: a ribbon that runs into both sides."""
        low = [(-2.62, 1.06), (-2.36, 0.90), (-1.75, 0.50), (-0.87, 0.16), (0, 0.04)]
        top = [(-2.86, 1.42), (-2.38, 1.19), (-1.93, 0.92), (-0.95, 0.42), (0, 0.34)]
        lines = []
        for half in (low, top):
            whole = np.array(half + [(-x, z) for x, z in half[-2::-1]])
            line = self.brim(shapes.spline(whole, 81))
            y = -2.15 * np.sqrt(np.maximum(0.06, 1 - (line[:, 0] / (2.95 * max(1.0, self.v['brim_w']))) ** 2))
            lines.append(np.column_stack([self.slid(line[:, 0]), y, line[:, 1]]))
        rows = [lines[0] * (1 - t) + lines[1] * t - [0, 0.12 * np.sin(np.pi * t), 0] for t in np.linspace(0, 1, 9)]
        mesh = shapes.grid(np.stack(rows), around=False)
        share = np.repeat(np.linspace(0, 1, 9), 81)
        mesh.tone = BASE - 1.6 * np.clip(share - 0.80, 0, 1) - 1.0 * np.clip(0.18 - share, 0, 1)
        mesh.form = 0.55 - 0.8 * np.abs(share - 0.55)
        mesh.rim = (0.16 - np.abs(share - 0.16)) * self.v['rim']
        g.add(shapes.move(mesh, self.hat_still), 'hat', shell=False)
        width = 1.15 * self.v['line_w']
        g.line(shapes.move(shapes.stroke(lines[0] - [0, 0.2, 0], width, (0.25, 0.25), 90), self.hat_still))
        g.line(shapes.move(shapes.stroke(lines[1][14:67] - [0, 0.2, 0], self.pen * 1.1, (0.7, 0.7), 80), self.hat_still))

    def bevel(self, mesh: Mesh, edge: float = 0.86) -> None:
        """Give a flat piece a cut edge: light at the upper left, dark at the lower right."""
        if self.v['volume'] < 0.05:
            return
        around = int(np.sum(mesh.inside == 0))
        way = np.tile(mesh.normals[-around:] @ np.array([-0.55, 0, 0.83]), len(mesh.verts) // around)
        on = np.clip((mesh.inside - edge) / (0.985 - edge), 0, 1)
        mesh.tone = BASE + np.where(way > 0, 1.6 * np.minimum(way * 3, 1), 1.2 * np.maximum(way * 2, -0.6)) * on

    def build_star(self, g: Group, base: Array, spot: Array, size: float) -> None:
        """The gold star MARSHALL."""
        turn = np.pi / 2 + np.arange(10) * np.pi / 5
        far = np.where(np.arange(10) % 2 == 0, size, 0.60 * size)
        tips = np.column_stack([far * np.cos(turn), far * np.sin(turn)])
        outline = shapes.rounded(tips, 0.05 * size, 5)
        scale = np.linalg.norm(base[:3, 0])
        body = self.decal(outline * scale, 0, 0, 0.1, 0.10, base, spot)
        body.tone = np.full(len(body.verts), BASE)
        self.bevel(body, 0.80 - 0.10 * self.v['core'])
        g.add(body, 'gold')
        if self.v['detail'] >= 0.3:
            round_ = np.linspace(0, 2 * np.pi, 41)
            badge = np.column_stack([np.cos(round_), np.sin(round_)]) * 0.40 * size * scale
            mesh = self.pen_on(badge, True, 0.035 * size * scale, base, spot, 0.30)
            mesh.tone = np.full(len(mesh.verts), BASE)
            g.add(mesh, 'gold_line', shell=False, outer=False)
        ring = np.linspace(0, 2 * np.pi, 40, endpoint=False)
        ball = np.column_stack([np.cos(ring), np.sin(ring)]) * 0.115 * size
        for tip in tips[::2]:
            g.add(self.decal((ball + tip) * scale, 0, 0, 0.25, 0.10 * size, base, spot), 'gold')
            if self.v['rim'] > 0.1:
                spark = self.decal((ball * 0.34 + tip + np.array([-0.030, 0.035]) * size) * scale, 0, 0, 0.45, 0, base,
                                   spot)
                spark.tone = np.full(len(spark.verts), BASE)
                g.add(spark, 'white', shell=False, outer=False)
        wide = letters.width('MARSHALL')
        high = 1.28 * size / wide
        for curved, points in letters.strokes('MARSHALL'):
            p = np.array(points, float) * [high, 0.30 * size]
            p[:, 0] -= 0.64 * size
            p[:, 1] += -0.10 * size + 0.03 * size * (1 - (p[:, 0] / (0.67 * size)) ** 2)
            g.line(self.pen_on(p * scale, curved, 0.052 * size * scale, base, spot, 0.42))

    def build_star_in_paw(self) -> None:
        """The star of the hat, resting on an open paw."""
        name = self.pose.star_in_paw
        if not name:
            return
        side, arm = (-1, self.pose.left) if name == 'left' else (1, self.pose.right)
        v = self.v
        size = v['star'] * v['hat_size'] * 0.92
        aim = np.radians(arm.turn)
        at = self.bones.arm(side)[2] * [1, 0, 1]
        at = at + np.array([np.cos(aim), 0, np.sin(aim)]) * 0.98 * v['paw'] + [0, 0, 0.20 * v['paw'] + 0.80 * size]
        self.build_star(self.group('star_paw'), shapes.matrix(shift=at, roll=4), np.zeros(3), size)

    def pen_on(self, points: Array, curved: bool, width: float, base: Array, spot: Array, lift: float) -> Mesh:
        """A pen stroke on a flat thing; straight strokes keep their corners."""
        if curved:
            line = shapes.spline(points, 30)
        else:
            line = np.vstack([np.linspace(a, b, 10) for a, b in zip(points[:-1], points[1:])])
        middle = shapes.apply(base, spot)
        turned = base[:3, :3]
        up = np.array([turned[0, 2], turned[2, 2]])
        up /= np.linalg.norm(up)
        narrow = 0.55 + 0.45 * min(1.0, np.hypot(turned[0, 0], turned[2, 0]) / np.linalg.norm(turned[:, 0]))
        flat = np.outer(line[:, 0] * narrow, [up[1], -up[0]]) + np.outer(line[:, 1], up)
        path = np.column_stack([flat[:, 0], np.zeros(len(flat)), flat[:, 1]]) + middle - np.array([0, lift, 0])
        keep = np.concatenate([[True], np.linalg.norm(np.diff(path, axis=0), axis=1) > 1e-6])
        return shapes.tube(path[keep], np.full(int(keep.sum()), width / 2), flat=0.3, count=60, cols=12)

    # --- the body -------------------------------------------------------------------------------------------------

    def body_width(self, share: Array | float) -> Array:
        """Half the width of the body; 0 is the hips, 1 the neck."""
        return self.sides(np.asarray(share, float))

    def on_body(self, x: float, share: float, out: float = 0.0) -> Array:
        """The point of the front of the body over a place in the picture."""
        wide = float(self.body_width(share)) + out
        y = -0.8 * wide * max(0.0, 1 - min(1.0, abs(x) / wide) ** 2.2) ** (1 / 2.2)
        return shapes.apply(self.bones.body, (x, y, self.bones.hip + share * self.v['torso_h']))

    def front(self, x: float, share: float) -> float:
        """How far the front of the body lies before its middle, in the space of the body."""
        wide = float(self.body_width(share))
        return -0.8 * wide * max(0.0, 1 - min(1.0, abs(x) / wide) ** 2.2) ** (1 / 2.2)

    def build_body(self) -> None:
        """The trunk with shirt, vest and belt."""
        v, g = self.v, self.group('body')
        hip, tall = self.bones.hip, v['torso_h']
        dressed = v['trousers'] >= 0.5
        low = 0.0 if dressed else -(hip - 0.30) / tall
        share = low + (1.02 - low) * (1 - np.cos(np.linspace(0, np.pi / 2, 100)))
        wide = self.body_width(share)
        if not dressed:
            seat = np.clip((share - low) / 0.30, 0, 1)
            wide = wide * np.sqrt(np.maximum(0, 1 - (1 - seat) ** 2.6))
        trunk = shapes.loft(hip + share * tall, wide, 0.8 * wide, 2.2, cols=160)
        shirt = v['shirt'] >= 0.5
        if not shirt and v['blaze'] > 0.02:
            x, z = trunk.verts[:, 0], (trunk.verts[:, 2] - hip) / tall
            trunk.marks['light'] = 1 - np.hypot(x / (0.72 * v['belly_w']), (z - 0.32) / 0.62) + np.where(
                trunk.verts[:, 1] < 0, 0, -9)
        g.add(shapes.move(trunk, self.bones.body), 'shirt' if shirt else 'fur', shell=False)
        self.build_vest(g)
        if shirt:
            self.build_shirt(g)
        if v['belt'] >= 0.5:
            self.build_belt(g)

    def vest_edge(self, share: Array | float) -> Array:
        """How far from the middle the vest begins, wider toward the neck."""
        v = self.v
        share = np.asarray(share, float)
        flare = 0.0 if v['belt'] >= 0.5 else 0.45 * np.clip((0.22 - share) / 0.22, 0, 1) ** 2
        return v['vest_open'] + flare + 1.05 * np.clip((share - 0.62) / 0.38, 0, 1) ** 1.1 * v['shoulder_w'] / 2.3

    def build_vest(self, g: Group) -> None:
        v = self.v
        hip, tall = self.bones.hip, v['torso_h']
        share = np.linspace(min(0.55 / tall, 0.13) if v['belt'] >= 0.5 else 0.0, 1.0, 60)
        wide = self.body_width(share) + 0.07
        begin = np.arcsin(np.clip(self.vest_edge(share) / wide, 0, 0.98) ** (2.2 / 2))
        cols = 120
        rows = []
        for k, s in enumerate(share):
            turn = np.linspace(begin[k], 2 * np.pi - begin[k], cols)
            c, sn = np.sin(turn), np.cos(turn)
            rows.append(np.column_stack([wide[k] * np.sign(c) * np.abs(c) ** (2 / 2.2),
                                         -0.8 * wide[k] * np.sign(sn) * np.abs(sn) ** (2 / 2.2),
                                         np.full(cols, hip + s * tall)]))
        points = np.stack(rows)
        mesh = shapes.grid(points, around=False)
        if mesh.normals[len(mesh.normals) // 2 + cols // 4] @ mesh.verts[len(mesh.verts) // 2 + cols // 4] < 0:
            mesh.normals, mesh.faces = -mesh.normals, mesh.faces[:, ::-1]
        g.add(shapes.move(mesh, self.bones.body), 'vest', shell=False)
        for edge in (points[:, 0], points[:, -1]):
            path = np.array([shapes.apply(self.bones.body, p) for p in edge[::3]]) - [0, 0.12, 0]
            g.line(shapes.stroke(path, self.pen * 1.3, (1, 1), 60))
        if v['detail'] >= 0.3:
            for at in (7, -8):
                path = np.array([shapes.apply(self.bones.body, p) for p in points[:, at][2:-3:3]]) - [0, 0.10, 0]
                self.seam(g, path, 'vest_line')
        if v['belt'] < 0.5:
            path = np.array([shapes.apply(self.bones.body, p) for p in points[0]]) - [0, 0.12, 0]
            for piece in (path[: cols // 4 + 2 : 2], path[: -cols // 4 - 2 : -2]):
                g.line(shapes.stroke(piece, self.pen * 1.3, (1, 1)))

    def build_shirt(self, g: Group) -> None:
        """The opening of the shirt, its collar and its buttons."""
        v = self.v
        wide = min(v['vest_open'], 0.6)
        placket = [self.on_body(0.16, s, 0.10) for s in np.linspace(0.03, 0.80, 16)]
        g.line(shapes.stroke(placket, self.pen * 0.8, (0.8, 0.5)))
        ring = np.linspace(0, 2 * np.pi, 30, endpoint=False)
        for s in (0.24, 0.46, 0.68):
            at = self.on_body(-0.06 * wide, s, 0.2)
            path = at + 0.055 * np.column_stack([np.cos(ring), np.zeros(30), np.sin(ring)])
            g.line(shapes.tube(np.vstack([path, path[:1]]), np.full(31, 0.028), count=40, cols=8))
        top = v['shoulder_w'] / 2.3
        fur = np.array([(-0.55, 1.06), (0.55, 1.06), (0.0, 0.80)]) * [top, 1]
        self.on_front(g, fur, 'fur', 0.22, 0.05)
        for side in (-1, 1):
            flap = np.array([(0.42, 1.05), (1.25, 1.02), (1.02, 0.80), (0.62, 0.70), (0.03, 0.80)]) * [side * top, 1]
            self.on_front(g, flap, 'shirt', 0.32, 0.06)

    def on_front(self, g: Group, corners: Array, colour: str, lift: float, radius: float) -> Mesh:
        """A flat piece of cloth on the front of the body; `z` of the corners in shares of the body."""
        tall = self.v['torso_h']
        o = shapes.rounded(np.asarray(corners, float) * [1, tall], radius, 6)
        mesh = shapes.puff(o)
        mesh.verts[:, 1] = [self.front(x, z / tall) for x, z in zip(mesh.verts[:, 0], mesh.verts[:, 2])]
        m = self.bones.body
        mesh.verts = (mesh.verts + [0, 0, self.bones.hip]) @ m[:3, :3].T + m[:3, 3]
        mesh.verts[:, 1] += 0.02 * (mesh.normals[:, 1] > -0.5) - lift
        mesh.tone = np.full(len(mesh.verts), BASE)
        return g.add(mesh, colour, outer=False)

    def build_belt(self, g: Group) -> None:
        v = self.v
        hip, tall = self.bones.hip, v['torso_h']
        high = min(0.62, 0.14 * tall)
        z = np.linspace(-0.04, high, 8)
        wide = self.body_width(z / tall) + 0.05
        belt = shapes.loft(hip + z, wide, 0.8 * wide, 2.2, cols=160)
        g.add(shapes.move(belt, self.bones.body), 'belt', shell=False)
        for ring in (0, -1):  # a line all round along the lower and the upper edge, as wide as the belt is there
            around = np.full(4, wide[ring] + 0.04)
            line = shapes.loft(hip + z[ring] + 0.65 * self.pen * np.linspace(-1, 1, 4), around, 0.8 * around, 2.2, cols=160)
            g.line(shapes.move(line, self.bones.body))
            g.parts[-1].laid = True
        for x in (0.95, 1.35, 1.75):
            at = self.on_body(x, 0.5 * high / tall, 0.25)
            g.line(shapes.ellipsoid(at, (0.05, 0.03, 0.05), rows=10, cols=16))
        half = high * 0.62
        outer = shapes.rounded([(-0.50, -half), (0.50, -half), (0.50, half), (-0.50, half)], 0.12)
        at = self.on_body(0.0, 0.5 * high / tall, 0.10)
        edge = 0.05 + 0.09 * v['buckle']  # ink outside the frame and round its opening
        opening = outer * [0.56, 0.52]
        for shape, colour, lift in ((outer * (1 + edge / np.array([0.50, half])), 'ink', 0.26), (outer, 'gold', 0.30),
                                    (opening * (1 + 0.8 * edge / np.array([0.28, 0.52 * half])), 'ink', 0.40),
                                    (opening, 'belt', 0.44)):
            mesh = shapes.puff(shape)
            mesh.tone = np.full(len(mesh.verts), BASE)
            if colour == 'gold':
                self.bevel(mesh, 0.72)
            mesh.verts = mesh.verts + at - [0, lift, 0]
            if colour == 'ink':
                g.line(mesh)
            else:
                g.add(mesh, colour, shell=False, outer=False)
        pin = [at + [x, -0.62, 0] for x in (-0.36, 0.06)]  # the pin of the buckle
        g.line(shapes.stroke(np.array(pin) + [0, 0.10, 0], 0.15, (1, 1), 12))
        metal = shapes.stroke(pin, 0.075, (1, 1), 12)
        metal.tone = np.full(len(metal.verts), BASE)
        g.add(metal, 'gold', shell=False, outer=False)

    def build_holster(self) -> None:
        """The holster on the belt."""
        v = self.v
        if v['holster'] < 0.5 or v['belt'] < 0.5:
            return
        g = self.group('holster')
        side = float(self.body_width(0.02))
        x = side - 0.10 - 0.75 * v['holster_x']
        base = shapes.apply(self.bones.body, (x, 0.8 * self.front(x, 0.05), self.bones.hip + 0.42))
        size = v['holster_size']

        def lay(points: Sequence[tuple[float, float]], y: float) -> Array:
            flat = np.array(points) * size
            return np.column_stack([flat[:, 0], np.full(len(flat), y), flat[:, 1]]) + base

        def piece(points: Sequence[tuple[float, float]], colour: str, y: float, closed: Array | None = None) -> None:
            outline = shapes.spline(np.array(points) * size, 90, closed=True) if closed is None else closed * size
            mesh = shapes.puff(outline, 0.22, rings=40)
            mesh.verts = mesh.verts + base + [0, y, 0]
            self.lay_flat(mesh, 0.13, 0.4)
            g.add(mesh, colour)

        if v['holster_in'] < 0.5:
            piece(GRIP, 'grip', 0.0)
            g.line(shapes.stroke(lay([(0.08, 0.60), (0.20, 0.42), (0.17, 0.20)], -0.5), self.pen * 0.8, (0.5, 0.5), 20))
        else:  # a rolled plan
            roll = shapes.rounded([(-0.17, -0.10), (0.25, -0.10), (0.44, 0.92), (0.02, 1.00)], 0.06)
            piece(roll, 'paper', 0.0, roll)
            g.line(shapes.stroke(lay([(0.10, 0.88), (0.24, 0.93), (0.33, 0.85), (0.22, 0.80), (0.17, 0.87)], -0.5),
                                 self.pen * 0.7, (0.6, 0.6), 30))
            g.line(shapes.stroke(lay([(0.02, 0.62), (0.05, 0.10)], -0.5), self.pen * 0.6, (0.5, 0.5), 12))
        outline = np.vstack([shapes.spline(POCKET_RIM, 30)[:-1], shapes.spline(POCKET, 90)[:-1]])
        piece(outline, 'holster', -0.4, outline)
        g.line(shapes.wedge(lay([(-0.27, -0.02), (-0.24, -0.45), (-0.16, -1.02)], -1.0), self.pen * 1.1))
        g.line(shapes.ellipsoid(lay([(0.23, -0.30)], -1.0)[0], (0.075 * size, 0.03, 0.085 * size), rows=12, cols=20))
        spark = shapes.ellipsoid(lay([(0.21, -0.27)], -1.05)[0], (0.026 * size, 0.02, 0.026 * size), rows=8, cols=12)
        spark.tone = np.full(len(spark.verts), BASE)
        g.add(spark, 'white', shell=False, outer=False)
        g.line(shapes.stroke(lay([(0.10, -0.42), (0.20, -0.52), (0.36, -0.44)], -1.0), self.pen, (0.4, 0.8), 20))

    def build_legs(self) -> None:
        """Legs and feet, with or without trousers."""
        v, bones = self.v, self.bones
        dressed = v['trousers'] >= 0.5
        cloth = 'trousers' if dressed else 'fur'
        g = self.group('legs')
        apart = max(0.97 * v['hip_w'] - v['leg_w'], v['leg_w'] + 0.12) - (0 if dressed else 0.35)
        top = bones.hip + 0.25
        whole = bones.whole
        if dressed:
            z = np.linspace(-0.42 * v['leg_len'], 0.3, 30)
            wide = np.maximum(self.body_width(z / v['torso_h']), apart + v['leg_w'] * 0.9)
            fade = np.sqrt(np.clip((z + 0.42 * v['leg_len']) / 0.5, 0, 1))
            seat = shapes.loft(bones.hip + z, wide * (0.8 + 0.2 * fade), 0.75 * wide * (0.3 + 0.7 * fade), 2.6, cols=120)
            aside = seat.verts[:, 0] / wide.max()
            seat = shapes.move(seat, whole)
            seat.tone = 0.3 - 2.0 * np.clip(aside - 0.55, 0, 1)
            g.add(seat, cloth, shell=False)
            crease = [(0.0, -0.9, bones.hip - 0.10 * v['leg_len']), (0.04, -0.9, bones.hip - 0.24 * v['leg_len']),
                      (-0.02, -0.9, bones.hip - 0.40 * v['leg_len'])]
            fly = shapes.move(shapes.stroke(crease, self.pen, (0.4, 1)), whole)
            fly.verts[:, 1] -= 2.5
            g.line(fly)
        for side in (-1, 1):
            shift = self.pose.feet[0 if side < 0 else 1]
            x = side * apart + shift
            ankle = 0.72 * v['foot_h']
            # a foot and the folds are drawn: they follow the leg when the figure turns, and keep their form
            still = shapes.matrix(shift=shapes.apply(whole, (x, 0, 0)) - [x, 0, 0])
            path = [(side * apart, 0, top), (x, 0, (top + ankle) / 2), (x, 0, ankle)]
            path = [*path[:2], (x, 0, ankle + 0.42 * v['foot_h']), (x, 0, ankle + 0.16 * v['foot_h']), path[2]]
            hem = 1.05 if dressed else 0.98
            leg = shapes.tube(path, np.array([1, 0.99, 0.96, hem, hem * 0.98]) * v['leg_w'], flat=0.9, count=50,
                              cap=0.12)
            g.add(shapes.move(leg, whole), cloth, shell=False)
            if dressed and v['detail'] >= 0.3:
                for edge, long in ((-1, 0.55), (1, 0.42)):
                    at = x + edge * 0.97 * v['leg_w']
                    z = ankle + (0.52 if edge * side > 0 else 0.60) * v['foot_h']
                    fold = [(at, -3, z), (at - edge * long * 0.5, -3, z + 0.07), (at - edge * long, -3, z + 0.02)]
                    g.line(shapes.move(shapes.stroke(fold, self.pen, (1, 0.2), 16), still))
            foot = self.group('feet')
            fx = x + side * 0.17 * v['foot_w']
            h, w = v['foot_h'], v['foot_w']
            out = np.array([-side * w, h])  # drawn as the left foot of the picture
            low = np.array([fx, v['line_w']])
            mesh = shapes.puff(shapes.spline(np.array(FOOT) * out, 150, closed=True) + low, 0.8, rings=54)
            p = (mesh.verts[:, [0, 2]] - low) / out
            mesh = shapes.move(mesh, still)
            self.lay_flat(mesh, 0.13 * h)
            heel = 1 - np.hypot((p[:, 0] + 0.31) / 0.84, (p[:, 1] - 0.55) / 0.62)
            mesh.tone = np.where(p[:, 0] > -0.31, np.minimum(mesh.tone, np.clip(3 * heel, -0.35, BASE)), mesh.tone)
            foot.add(mesh, 'fur', shell=False)
            for toe in TOES:
                line = np.array(toe) * out + low
                line = np.column_stack([line[:, 0], np.full(len(line), -1.4), line[:, 1]])
                foot.line(shapes.move(shapes.wedge(line, 1.15 * v['line_w']), still))
        if dressed and v['cast'] >= 0.05:
            self.shape_trousers(g, apart)

    def shape_trousers(self, g: Group, apart: float) -> None:
        """The light on the trousers: one island on each leg and one over the seat, shade between them."""
        v, hip = self.v, self.bones.hip
        tall = hip - 0.72 * v['foot_h']
        back = np.linalg.inv(self.bones.whole)
        for part in g.parts:
            if part.colour == 'ink':
                continue
            p = part.mesh.verts @ back[:3, :3].T + back[:3, 3]
            side = np.where(p[:, 0] < 0, -1.0, 1.0)
            u = (np.abs(p[:, 0]) - apart) * side / v['leg_w']
            middle = hip - 0.68 * tall
            rise = np.maximum(p[:, 2] - middle, 0) / (0.36 * tall)
            island = 1 - np.hypot((u + 0.06) / 0.76, rise)
            seat = np.minimum(p[:, 2] - (hip - 0.20 * tall + 0.05 * np.sin(4 * p[:, 0])), 0.86 * v['hip_w'] - p[:, 0])
            light = np.maximum(island * 1.5, seat * 2)
            part.mesh.tone = np.clip(light + 0.6 * (0.5 - v['cast']), -0.2, BASE)

    # --- arms, paws and the clipboard -----------------------------------------------------------------------------

    def board_frame(self) -> tuple[Array, float]:
        """Where the clipboard is, and its scale."""
        board = self.pose.board
        size = self.v['board'] * board.size
        spot = self.bones.place(board.at)
        if not board.back:  # the plan never hides the face
            spot[2] = min(spot[2], self.bones.chin + 0.22 * self.v['head_h'] - 2.87 * size)
            spot[2] = max(spot[2], 2.87 * size + 0.5)
        return shapes.matrix(shift=spot, roll=board.roll + self.pose.lean), size

    def build_arm(self, side: int) -> None:
        """One arm with its sleeve and its paw."""
        v = self.v
        arm = self.pose.left if side < 0 else self.pose.right
        name = 'left' if side < 0 else 'right'
        wrist, turn = None, arm.turn
        if arm.grip:
            frame, size = self.board_frame()
            wrist = shapes.apply(frame, (arm.at[0] * 2.1 * size, 0, arm.at[1] * 2.87 * size))
            turn = arm.turn - self.pose.board.roll
        shoulder, elbow, wrist = self.bones.arm(side, wrist)
        thick = v['arm_w']
        g = self.group(f'arm_{name}')
        sleeved = v['shirt'] >= 0.5
        aim = np.array([np.cos(np.radians(turn)), 0, np.sin(np.radians(turn))])
        fore = (wrist - elbow) * [1, 0, 1]  # the forearm as the picture shows it; the cuff sits square on it
        seen = float(np.linalg.norm(fore))
        fore = fore / seen if seen > 0.35 * v['arm_len'] / 2 else aim
        end = wrist - fore * 0.10 * v['paw']
        cloth = 'shirt' if sleeved else 'fur'
        hem = end - fore * 0.40 * thick if sleeved else end
        upper, lower = (shoulder - elbow) * [1, 0, 1], (hem - elbow) * [1, 0, 1]
        upper, lower = upper / max(np.linalg.norm(upper), 1e-6), lower / max(np.linalg.norm(lower), 1e-6)
        sharp = min(1.0, float(np.linalg.norm(upper + lower)))  # 0 for a straight arm, 1 for a well bent one
        line, share = self.sleeve_line(shoulder, elbow, hem, 1 - sharp)
        thickness = thick * np.interp(share, [0, 0.35, 0.8, 1.2, 2], [0.92, 0.96, 1.04, 1.04, 0.80])
        first = int(np.searchsorted(share, 0.62))
        pit = shapes.apply(self.bones.body, (0, 0, self.bones.hip + 0.53 * v['torso_h']))
        near = (share > 0.6) & (share < 1.2) & (line[:, 2] < pit[2] + 0.3)  # an upper arm close to the body draws the armpit in
        inner = np.min(side * (line[near, 0] - pit[0]) - thickness[near], initial=9.0) / v['shoulder_w']
        low = float(np.clip(inner + 0.05, 0.72, 0.90))
        joint = self.build_shoulder(side, line[: first + 1], thickness[first], low)
        parts = [joint] + [shapes.tube(line[k : k + 2], thickness[k : k + 2], flat=0.8, count=4, cols=48)
                 for k in range(first, len(line) - 1)]
        rings = joint.verts.reshape(-1, 48, 3)  # the shade follows the middle of the joint, not of the bone inside it
        middle = np.vstack([rings.mean(axis=1), line[first + 1 :]])
        around = np.concatenate([np.linalg.norm(rings[:, 0] - rings[:, 24], axis=1) / 2, thickness[first + 1 :]])
        hangs = np.clip((line[0, 2] - line[first, 2]) / np.linalg.norm(line[first] - line[0]) / 0.4 - 1, 0, 1)
        for k, mesh in enumerate(parts, first - 1):
            cut = 0.66 + 0.7 * hangs * np.clip((1.05 - share[k]) / 0.3, 0, 1)  # no shade under the armpit of an arm that hangs
            mesh.tone = self.lower(mesh, middle, around, cut) if v['core'] > 0.05 else self.plain(mesh)
            g.add(mesh, cloth, shell=False)
        forms = [np.vstack([rings[:, 0], rings[::-1, 24]])[:, [0, 2]], *(shapes.hull(m.verts[:, [0, 2]]) for m in parts[1:])]
        self.build_fold(g, shoulder, elbow, end, thick, forms)
        if sleeved:
            up = np.array([-fore[2], 0, fore[0]])
            b = np.linspace(-1, 1, 15)[:, None]
            bow = 0.10 * (1 - b * b)
            front = end + thick * (fore * (0.16 + bow) + up * 0.86 * b)
            back = end + thick * (fore * (bow - 0.46) + up * 0.86 * b)
            cuff = shapes.puff(np.vstack([front, back[::-1]])[:, [0, 2]], 0.80 * thick, rings=40)
            cuff.verts[:, 1] += min(elbow[1], wrist[1]) - 0.10
            self.lay_flat(cuff, 0.30 * thick, 0, (0.10, -0.99))
            g.add(cuff, 'shirt', shell=False)
            hole = self.armhole(side, 60, low) * [1, 0, 1]
            step = np.gradient(hole, axis=0)
            beside = np.column_stack([step[:, 2], np.zeros(60), -step[:, 0]]) * side  # toward the chest, as the outline lies
            hole = hole + beside / np.linalg.norm(beside, axis=1)[:, None] * 0.5 * v['line_w'] * np.linspace(0, 1, 60)[:, None]
            over = [shapes.outside(hole[:, [0, 2]], form) < -0.03 for form in (*forms[1:], shapes.rim_of(cuff))]
            hidden = np.flatnonzero(np.any(over, axis=0)[10:])  # an arm across the body covers the rest of the armhole
            hole = hole[: hidden[0] + 10] if len(hidden) else hole
            g.line(shapes.stroke(hole - [0, 1.5, 0], self.pen * 1.5, (1, 0.8), 50))
            if v['detail'] >= 0.3:
                ahead = [0, min(elbow[1], wrist[1]) - 1.3, 0]
                self.seam(g, back * [1, 0, 1] + ahead, 'shirt_line')
                low = up if up[2] < 0 else -up
                if abs(up[2]) > 0.4:  # the button sits on the lower edge
                    g.line(shapes.ellipsoid((end - fore * 0.12 * thick + low * 0.62 * thick) * [1, 0, 1] + ahead,
                                            (0.065, 0.03, 0.05), rows=10, cols=16))
        hand = self.group(f'paw_{name}')
        mesh, wedges = paws.paw(arm.paw, v['paw'], arm.flip)
        frame = shapes.matrix(shift=(wrist + aim * 0.12 * v['paw']) * [1, 0, 1], roll=-turn)
        mesh = shapes.move(mesh, frame)
        self.lay_flat(mesh, 0.19 * v['paw'])
        hand.add(mesh, 'dark' if side > 0 and v['patch'] > 0.7 else 'fur', shell=False)
        for line in wedges:
            hand.line(shapes.move(shapes.wedge(line, 1.10 * v['line_w']), frame))

    def armhole(self, side: int, count: int = 25, low: float = 0.90) -> Array:
        """The edge of the vest a sleeve comes out of, on the body, from the strap down to the armpit.

        Args:
            side: -1 for the left arm, 1 for the right one.
            count: How many points.
            low: How far out the armpit lies, in shares of the shoulder.
        """
        wide, tall = self.v['shoulder_w'], self.v['torso_h']
        points = []
        for across, share in ((None, 0.905), (0.85, 0.80), (min(0.80, low + 0.02), 0.68), (low, 0.53)):
            edge = float(self.body_width(share)) + 0.07
            x = edge if across is None else across * wide
            points.append(shapes.apply(self.bones.body, (side * x, self.front(x, share), self.bones.hip + share * tall)))
        return shapes.spline(points, count)

    def build_shoulder(self, side: int, bone: Array, radius: float, low: float = 0.90) -> Mesh:
        """The sleeve from the armhole to the upper arm, one surface that ends exactly in both.

        Args:
            side: -1 for the left arm, 1 for the right one.
            bone: The middle of the upper arm, from the joint to where the round sleeve begins.
            radius: Half the width of the sleeve there.
            low: Where the armpit lies, as `armhole` takes it.
        """
        way = (bone[-1] - bone[-2]) * [1, 0, 1]
        way /= np.linalg.norm(way)
        up = np.array([-way[2], 0, way[0]]) * side
        turn = np.linspace(0, 2 * np.pi, 48, endpoint=False)
        a = np.cos(turn)
        hole = self.armhole(side, 41, low) * [1, 0, 1]
        start = np.column_stack([np.interp(-a, np.linspace(-1, 1, 41), hole[:, k]) for k in range(3)])
        stop = bone[-1] * [1, 0, 1] + a[:, None] * up * radius
        lean = shapes.apply(self.bones.body, (0, 0, 1)) - shapes.apply(self.bones.body, (0, 0, 0))
        out = np.array([lean[2], 0, -lean[0]]) * side
        top, low = 0.9 * out - 0.35 * lean + 0.7 * way, 0.4 * out + 0.9 * way
        top, low = top / np.linalg.norm(top), low / np.linalg.norm(low)
        leave = (top * (1 + a[:, None]) + low * (1 - a[:, None])) / 2
        far = np.linalg.norm(stop - start, axis=1)[:, None]
        rows = []
        for t in np.linspace(0, 1, 22):
            flat = ((2 * t**3 - 3 * t**2 + 1) * start + (t**3 - 2 * t**2 + t) * leave * far
                    + (3 * t**2 - 2 * t**3) * stop + (t**3 - t**2) * way * far)
            depth = np.array([0, 1, 0]) * (bone[-1][1] * t - 0.8 * radius * np.sin(turn)[:, None])
            rows.append(flat + depth)
        mesh = shapes.grid(np.stack(rows))
        middle = np.repeat(np.stack(rows).mean(axis=1), 48, 0)
        if np.sum(mesh.normals * (mesh.verts - middle)) < 0:
            mesh.normals, mesh.faces = -mesh.normals, mesh.faces[:, ::-1]
        return mesh

    @staticmethod
    def sleeve_line(shoulder: Array, elbow: Array, hem: Array, soft: float) -> tuple[Array, Array]:
        """The middle of a sleeve: two straight bones, and a curve from one to the other where the arm bends little.

        Args:
            shoulder: The joint at the body.
            elbow: The elbow.
            hem: The end of the sleeve.
            soft: How much of each bone the curve takes, from 0 to 1.

        Returns:
            The points, and where each lies: 0 at the shoulder, 1 at the elbow, 2 at the hem.
        """
        ways = [shoulder - elbow, hem - elbow]
        long = [max(float(np.linalg.norm(way)), 1e-6) for way in ways]
        cut = [(0.04 + 0.8 * soft) * size for size in long]
        start, stop = (elbow + way / size * c for way, size, c in zip(ways, long, cut))
        t = np.linspace(0, 1, 13)[:, None]
        round_it = (1 - t) ** 2 * start + 2 * t * (1 - t) * elbow + t**2 * stop
        s = np.linspace(0, 1, 9)[:-1, None]
        line = np.vstack([shoulder + (start - shoulder) * s, round_it, (stop + (hem - stop) * (1 - s[::-1]))])
        share = np.concatenate([s[:, 0] * (1 - cut[0] / long[0]),
                                np.linspace(1 - cut[0] / long[0], 1 + cut[1] / long[1], 13),
                                1 + cut[1] / long[1] + (1 - cut[1] / long[1]) * (1 - s[::-1, 0])])
        return line, share

    def lay_flat(self, mesh: Mesh, reach: float, ticks: float = 0.7,
                 way: tuple[float, float] = (0.50, -0.87)) -> None:
        """Shade and light rim of a piece that is drawn as one outline."""
        outline, spots = shapes.rim_of(mesh), mesh.verts[:, [0, 2]]
        mesh.tone = self.crescent(spots, outline, reach, ticks, way)
        mesh.rim = 0.035 * self.v['rim'] + shapes.outside(spots, outline)

    def build_fold(self, g: Group, shoulder: Array, elbow: Array, end: Array, thick: float, forms: list[Array]) -> None:
        """The crease on the inside of a bent arm; `forms` are the outlines of the pieces of its sleeve."""
        a, b = (shoulder - elbow) * [1, 0, 1], (end - elbow) * [1, 0, 1]  # as the picture shows them
        if np.linalg.norm(b) < 0.36 * self.v['arm_len']:  # the forearm comes toward the viewer and hides the crease
            return
        elbow = elbow * [1, 0, 1]
        a, b = a / max(np.linalg.norm(a), 1e-6), b / max(np.linalg.norm(b), 1e-6)
        if a @ b < -0.75:
            return
        inward = a + b
        inward /= max(np.linalg.norm(inward), 1e-6)
        ways = np.linspace(0, 2.6 * thick, 80)  # from the elbow inward to where the sleeve ends in the picture
        covered = np.any([shapes.outside((elbow + ways[:, None] * inward)[:, [0, 2]], form) < 0 for form in forms], axis=0)
        start = elbow + inward * ways[len(ways) - 1 if covered.all() else max(int(np.argmin(covered)) - 1, 0)]
        reach = float(np.linalg.norm((end - elbow) * [1, 0, 1])) - 0.46 * thick
        if (start - elbow) @ b > 0.80 * reach:  # a folded arm: the crease is the upper edge of the forearm
            aside = inward - b * (inward @ b)
            aside /= max(float(np.linalg.norm(aside)), 1e-6)
            path = [elbow + b * reach * t + aside * thick * w for t, w in ((1 + 0.74 * thick / reach, 0.90), (1.0, 0.86), (0.72, 0.86), (0.42, 0.72))]
            g.line(shapes.stroke(np.array(path) - [0, 1.6, 0], self.pen * 1.3, (1, 0.3), 24))
            if self.v['detail'] >= 0.3:
                self.seam(g, np.array(path[2:]) - aside * 0.26 * thick - [0, 1.5, 0], 'shirt_line')
            return
        across = np.array([-inward[2], 0, inward[0]])
        path = [start, start - inward * 0.32 * thick + across * 0.05, start - inward * 0.62 * thick + across * 0.14]
        g.line(shapes.stroke(np.array(path) - [0, 1.6, 0], self.pen * 1.2, (1, 0.3), 20))
        if self.v['detail'] >= 0.3 and self.v['shirt'] >= 0.5:
            for turn, long in ((0.36, 0.62), (-0.34, 0.78)):
                fold = [start - inward * 0.10 * thick + across * turn * 0.7 * thick,
                        start - inward * 0.55 * long * thick + across * turn * 1.0 * thick,
                        start - inward * 1.10 * long * thick + across * turn * 1.05 * thick]
                self.seam(g, np.array(fold) - [0, 1.5, 0], 'shirt_line')

    def seam(self, g: Group, path: Array, colour: str) -> None:
        """A seam or a fold: a thin line in a darker tone of the cloth."""
        mesh = shapes.stroke(path, self.pen * 0.75, (0.35, 0.35), 30)
        mesh.tone = np.full(len(mesh.verts), BASE)
        g.add(mesh, colour, shell=False, outer=False)

    def build_board(self) -> None:
        """The clipboard, its front with the plan or its back."""
        board = self.pose.board
        if board is None:
            return
        g = self.group('board')
        frame, size = self.board_frame()
        spot = np.zeros(3)
        squeeze = np.array([size * board.squeeze, size])

        def flat(outline: Array, colour: str, lift: float, tone: float = 0.3, shell: bool = True) -> None:
            mesh = shapes.move(shapes.puff(np.asarray(outline, float) * squeeze), frame)
            mesh.verts[:, 1] -= lift
            mesh.tone = np.full(len(mesh.verts), tone)
            if colour != 'paper':
                self.bevel(mesh, 0.93 if colour == 'board' else 0.80)
            g.add(mesh, colour, shell)

        def pen(points: Array, curved: bool, width: float) -> None:
            g.line(self.pen_on(np.asarray(points, float) * squeeze, curved, width * size, frame, spot, 0.9))

        flat(shapes.rounded([(-2.1, -2.87), (2.1, -2.87), (2.1, 2.87), (-2.1, 2.87)], 0.24), 'board', 0.0)
        if not board.back:
            flat(shapes.rounded([(-1.78, -2.52), (1.78, -2.52), (1.78, 2.45), (-1.78, 2.45)], 0.05), 'paper', 0.2)
        dome = [(-0.98, 2.42), (0.98, 2.42), (0.98, 2.76), (0.86, 2.88), (0.50, 2.90), (0.42, 3.22), (0.16, 3.42),
                (-0.16, 3.42), (-0.42, 3.22), (-0.50, 2.90), (-0.86, 2.88), (-0.98, 2.76)]
        flat(shapes.rounded(dome, 0.12), 'steel', 0.4 if not board.back else -0.3)
        if board.back:
            return
        ring = np.linspace(0, 2 * np.pi, 25)
        pen(np.column_stack([0.11 * np.cos(ring), 3.10 + 0.11 * np.sin(ring)]), True, 0.07)
        self.write(pen, 'PLAN', -0.68, 1.55, 0.46, 0.085)
        pen([(-0.92, 1.36), (0.92, 1.42)], False, 0.045)
        for k, word in enumerate(('Solution', 'Implement', 'Test', 'Verify', 'Push', 'Report')):
            z = 0.76 - 0.62 * k
            x = -1.28 + 0.0 * k
            pen([(x, z), (x + 0.38, z), (x + 0.38, z + 0.38), (x, z + 0.38), (x, z)], False, 0.045)
            if k < board.ticks:
                pen([(x + 0.08, z + 0.20), (x + 0.17, z + 0.08), (x + 0.44, z + 0.46)], False, 0.06)
            self.write(pen, word, x + 0.66, z + 0.05, 0.34, 0.05)

    @staticmethod
    def write(pen: Callable[[Array, bool, float], None], text: str, x: float, z: float, high: float,
              width: float) -> None:
        """Write a word on the paper."""
        for curved, points in letters.strokes(text):
            pen(np.array(points, float) * [high * 0.95, high] + [x, z], curved, width)

    def build(self) -> list[Group]:
        """Build everything and put it in the order it is drawn, the farthest first."""
        self.build_hat()
        self.build_head()
        self.build_legs()
        self.build_body()
        self.build_holster()
        self.build_arm(-1)
        self.build_arm(1)
        self.build_board()
        self.build_star_in_paw()
        self.lay_shades()
        return [self.groups[name] for name in self.order() if name in self.groups]

    def lay_shades(self) -> None:
        """The shades where parts meet, laid as in the source picture: short, hard, to the lower right."""
        if self.v['cast'] < 0.05:
            return
        reach = 0.16 + 0.44 * self.v['cast']
        slant, down = np.array([-0.55, 0.83]), np.array([0.0, 1.0])
        self.shade(('head',), ('body', 'arm_left', 'arm_right', 'ears'), down * reach * (0.6 + 0.6 * self.v['chin']))
        self.shade(('arm_left', 'arm_right'), ('body', 'holster', 'legs'), slant * reach * 0.8)
        self.shade(('body',), ('legs',), down * reach * 0.8)
        self.shade(('holster',), ('legs',), slant * reach * 0.7)
        self.shade(('legs',), ('feet',), down * reach * 0.6)
        self.shade(('star',), ('hat',), slant * reach * 0.35)
        if self.pose.board:
            self.shade(('board',), ('body', 'legs', 'arm_right', 'head'), slant * reach * 0.7)
        self.shade(('paw_left', 'paw_right'), ('board', 'body', 'legs'), slant * reach * 0.5)

    def shade(self, over: Sequence[str], under: Sequence[str], shift: Array) -> None:
        """Darken what lies close behind the outline of other groups."""
        order = self.order()
        for name in over:
            if name not in self.groups:
                continue
            parts = [p for p in self.groups[name].parts if p.outer]
            if name.startswith('arm'):  # a sleeve is a chain of short pieces that overlap
                parts = parts[::5] + parts[-1:]
            bands = [shapes.rim_of(p.mesh) if name.startswith('paw') else shapes.hull(p.mesh.verts[:, [0, 2]])
                     for p in parts]
            for target in under:
                if target not in self.groups or order.index(target) > order.index(name):
                    continue
                for part in self.groups[target].parts:
                    if part.colour == 'ink':
                        continue
                    spots = part.mesh.verts[:, [0, 2]] + shift
                    far = np.full(len(spots), 9.0)
                    for band in bands:  # only points close to an outline can lie in its shade
                        near = np.all((spots > band.min(axis=0) - 0.4) & (spots < band.max(axis=0) + 0.4), axis=1)
                        if near.any():
                            far[near] = np.minimum(far[near], shapes.outside(spots[near], band))
                    part.mesh.tone = np.minimum(part.mesh.tone, np.clip(3 * far, -0.2, None))

    def order(self) -> list[str]:
        """The layers of this pose, the farthest first."""
        pose = self.pose
        behind, middle, front, top = [], [], [], []
        for name, arm in (('left', pose.left), ('right', pose.right)):
            sleeve, paw = f'arm_{name}', f'paw_{name}'
            if arm.grip:
                behind.append(sleeve)
                top.append(paw)
            elif arm.over_head:
                top.extend((sleeve, paw))
            elif arm.hang is not None:  # a hanging paw comes out of its sleeve
                middle.extend((paw, sleeve))
            elif arm.front:
                middle.append(sleeve)
                front.append(paw)
            else:
                behind.extend((sleeve, paw))
        board = ['board'] if pose.board else []
        order = ['hat_back', 'ears']
        if pose.board and pose.board.behind_body:
            order += board
            board = []
        order += [name for name in behind if name.startswith('arm') and not self.held(name)]
        order += ['legs', 'feet', 'body', 'holster'] if self.v['trousers'] >= 0.5 else ['legs', 'body', 'feet']
        order += [name for name in behind if name not in order]
        if pose.board and pose.board.behind_arm:
            order += board
            board = []
        order += [*middle, 'head', 'hat', 'star', *board, 'star_paw', *front, *top]
        return order

    def held(self, name: str) -> bool:
        """Whether an arm holds the clipboard by its edge."""
        arm = self.pose.left if name.endswith('left') else self.pose.right
        return arm.grip


def build(values: Mapping[str, float], pose: Pose) -> list[Group]:
    """Build the figure of a candidate in a pose."""
    return Figure(values, pose).build()
