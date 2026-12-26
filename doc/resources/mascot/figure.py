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

LIGHT = np.array([-0.46, -0.68, 0.57]) / np.linalg.norm([-0.46, -0.68, 0.57])


@dataclass(slots=True)
class Part:
    """One mesh with the name of its colour."""

    mesh: Mesh
    colour: str
    shell: bool = True  # drawn round by the thin line
    outer: bool = True  # drawn round by the thick line of its group


@dataclass(slots=True)
class Group:
    """Parts that share one outline."""

    name: str
    parts: list[Part] = field(default_factory=list)

    def add(self, mesh: Mesh, colour: str, shell: bool = True, outer: bool = True) -> Mesh:
        """Add a mesh; the shade follows from the direction of its surface unless it was set by hand."""
        if mesh.tone is None:
            mesh.tone = mesh.normals @ LIGHT
        self.parts.append(Part(mesh, colour, shell, outer))
        return mesh

    def line(self, mesh: Mesh) -> None:
        """Add a pen line."""
        mesh.tone = np.zeros(len(mesh.verts))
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

    def group(self, name: str) -> Group:
        """Return a group by name, a new one when there is none yet."""
        return self.groups.setdefault(name, Group(name))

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
        skull = shapes.move(skull, self.head)
        skull.tone = skull.normals @ LIGHT
        # the brim darkens the brow: a shade laid by hand, along the line of the brim
        brim = v['hat_z'] * v['head_h'] - 0.22 * v['hat_size'] + 0.5 * (np.abs(local[:, 0]) / 2.0) ** 2.2
        skull.tone = np.minimum(skull.tone, np.where(local[:, 1] < 0.3, (brim - local[:, 2]) * 4, 1))
        skull.tone = np.minimum(skull.tone, 0.7)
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
                top, low = np.array([x - side * 0.10, z + 0.75 * size]), np.array([x - side * 0.22, z - 0.50 * size])
                upper = shapes.spline([top, (top + tip) / 2 + [-side * 0.10 * size, -0.06 * size], tip], 14)
                lower = shapes.spline([tip, (low + tip) / 2 + [-side * 0.04 * size, -0.10 * size], low], 14)
                outline = np.vstack([upper, lower[1:], [[x - side * 0.5, z]]])
                mesh = shapes.puff(outline)
                mesh.verts[:, 1] += 0.0
                mesh.tone = np.full(len(mesh.verts), 0.3 if side < 0 else -0.05)
                moved = shapes.move(mesh, self.head)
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
            inside = middle + (path - middle) * 0.66 + np.array([-side * 0.06, -0.60, -0.06])
            inner = shapes.tube(inside, np.maximum(thick * 0.62, 0.01), flat=0.12, count=110, cap=0.0)
            inner = shapes.move(inner, self.head)
            inner.tone = np.full(len(inner.verts), 0.3)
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
        g.add(self.decal(nose, 0, nz, lift, 0.18), 'nose', outer=False)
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
        else:
            g.line(shapes.stroke(self.on_face(points, lift), self.pen * 1.25, (0.8, 0.8)))
        for side in (-1, 1):  # the small creases that end the smile
            if v['cleft'] > 0.15:
                break
            x, z = side * half, low + rise + side * tip
            g.line(shapes.stroke(self.on_face([(x - side * 0.10, z + 0.07), (x + side * 0.02, z + 0.06),
                                               (x + side * 0.07, z - 0.05)], lift, 10), self.pen, (0.6, 0.6)))
        if v['cleft'] < 0.6:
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
            mesh.tone = np.full(len(mesh.verts), 0.3)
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
            light.tone = np.full(len(light.verts), 0.3)
            g.add(light, 'white', shell=False, outer=False)
            if v['brow_len'] > 0.05:
                bz = z + v['eye_h'] + v['brow_gap'] * 0.85 + up
                half = v['brow_len'] / 2
                bx = x * 1.12
                rise = 0.32 * v['brow_len']
                arch = [(bx - side * half, bz - 0.10 * rise + tip), (bx - side * 0.1 * half, bz + 0.18 * rise),
                        (bx + side * half, bz - 0.95 * rise - tip)]
                g.line(shapes.stroke(self.on_face(arch, 0.24), v['brow_w'], (0.5, 0.5), 28))

    # --- the hat --------------------------------------------------------------------------------------------------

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
        lobe = np.array([(-1.78, 0.93), (-2.12, 1.20), (-2.46, 1.42), (-2.86, 1.47), (-3.21, 1.35), (-3.44, 1.05),
                         (-3.48, 0.70), (-3.38, 0.30), (-3.11, -0.15), (-2.76, -0.45), (-2.36, -0.55), (-1.6, -0.2)])
        lift = np.radians(v['brim_up'])
        turn = np.array([[np.cos(lift), np.sin(lift)], [-np.sin(lift), np.cos(lift)]])
        for side in (-1, 1):
            o = (lobe - [-1.8, 0.45]) * [v['brim_w'], 1]
            o = (o @ turn.T + [-1.8, 0.45]) * [-side, 1]
            mesh = shapes.puff(shapes.spline(o, 90, closed=True), 0.55)
            mesh.verts[:, 1] += 0.4
            back.add(shapes.move(mesh, self.hat), 'hat')

        g = self.group('hat')
        t = np.linspace(0, np.pi / 2, 46)
        tall = 2.42 * v['hat_tall']
        rise = np.sin(t) ** (2 / 5)
        wide = (1.93 - 0.34 * rise) * np.maximum(np.cos(t), 0) ** (2 / 5)
        z = 0.36 + tall * rise
        crown = shapes.loft(z, wide, wide * 0.88, 2.0, cols=160)
        x, height = crown.verts[:, 0], (crown.verts[:, 2] - 0.36) / tall
        crown.verts[:, 2] -= v['hat_dent'] * np.exp(-((x / 0.46) ** 2)) * np.clip((height - 0.55) / 0.45, 0, 1) ** 1.5
        crown.verts[:, 2] -= 0.10 * np.clip((np.abs(x) - 0.95) / 0.6, 0, 1) ** 2 * height
        crown = shapes.grid(crown.verts.reshape(46, 160, 3))
        g.add(shapes.move(crown, self.hat), 'hat', shell=False)
        around = np.linspace(-np.pi, np.pi, 100)
        ring = np.stack([np.column_stack([1.97 * w * np.sin(around), -1.97 * 0.88 * w * np.cos(around),
                                          np.full(100, h) + 0.28 * np.abs(np.sin(around)) ** 2.2])
                         for h, w in ((0.30, 1.0), (0.74, 0.975))])
        band = shapes.move(shapes.grid(ring, around=False), self.hat)
        band.tone = np.full(len(band.verts), 0.3)
        g.add(band, 'band', shell=False, outer=False)
        g.line(shapes.move(shapes.stroke(ring[1][18:82] * [1.005, 1.02, 1], self.pen * 0.8, count=70), self.hat))
        bow = np.radians(np.linspace(-128, 128, 41))
        away = np.clip((np.abs(np.degrees(bow)) - 60) / 60, 0, 1)
        edge = np.column_stack([2.10 * np.sin(bow), -2.0 * np.cos(bow),
                                0.20 + 0.60 * np.minimum(1 - np.cos(bow), 1.25) ** 1.5])
        brim = shapes.tube(edge, 0.19 - 0.11 * away, flat=1.2, count=100)
        g.add(shapes.move(brim, self.hat), 'hat')
        bridge = np.array([(-2.05, 0.70), (-2.05, 0.94), (-2.20, 1.08), (-2.36, 1.10), (-2.38, 0.92), (-2.22, 0.74)])
        for side in (-1, 1):  # the front of the brim runs on into its sides without a line between them
            o = (bridge - [-1.8, 0.45]) * [v['brim_w'], 1]
            o = (o @ turn.T + [-1.8, 0.45]) * [-side, 1]
            mesh = shapes.puff(shapes.spline(o, 60, closed=True))
            mesh.verts[:, 1] -= 1.9
            mesh.tone = np.full(len(mesh.verts), 0.3)
            g.add(shapes.move(mesh, self.hat), 'hat', shell=False, outer=False)
        if self.pose.star_on_hat:
            base = self.hat
            self.build_star(self.group('star'), base, np.array([-0.02, -2.2, 1.36 * v['hat_tall']]), v['star'])

    def build_star(self, g: Group, base: Array, spot: Array, size: float) -> None:
        """The gold star MARSHALL."""
        turn = np.pi / 2 + np.arange(10) * np.pi / 5
        far = np.where(np.arange(10) % 2 == 0, size, 0.57 * size)
        tips = np.column_stack([far * np.cos(turn), far * np.sin(turn)])
        outline = shapes.rounded(tips, 0.05 * size, 5)
        scale = np.linalg.norm(base[:3, 0])
        body = self.decal(outline * scale, 0, 0, 0.1, 0.10, base, spot)
        body.tone = np.full(len(body.verts), 0.3)
        g.add(body, 'gold')
        ring = np.linspace(0, 2 * np.pi, 40, endpoint=False)
        ball = np.column_stack([np.cos(ring), np.sin(ring)]) * 0.115 * size
        for tip in tips[::2]:
            g.add(self.decal((ball + tip) * scale, 0, 0, 0.25, 0.10 * size, base, spot), 'gold')
        wide = letters.width('MARSHALL')
        high = 1.26 * size / wide
        for curved, points in letters.strokes('MARSHALL'):
            p = np.array(points, float) * [high, 0.30 * size]
            p[:, 0] -= 0.63 * size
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
        at = self.bones.wrist(self.bones.shoulder(side), side, arm)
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
        v = self.v
        sides = _curve([(-0.45, 0.72 * v['hip_w']), (-0.2, 0.95 * v['hip_w']), (0.0, v['hip_w']),
                        (max(v['belly_low'], 0.05), v['belly_w']), (0.80, v['shoulder_w']),
                        (0.93, 0.82 * v['shoulder_w']), (1.03, 0.50 * v['shoulder_w'])])
        return sides(np.asarray(share, float))

    def on_body(self, x: float, share: float, out: float = 0.0) -> Array:
        """The point of the front of the body over a place in the picture."""
        wide = float(self.body_width(share)) + out
        y = -0.8 * wide * max(0.0, 1 - min(1.0, abs(x) / wide) ** 2.2) ** (1 / 2.2)
        return shapes.apply(self.bones.body, (x, y, self.bones.hip + share * self.v['torso_h']))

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
        place = [self.on_body(x, z / tall)[1] for x, z in zip(mesh.verts[:, 0], mesh.verts[:, 2])]
        m = self.bones.body
        mesh.verts = (mesh.verts + [0, 0, self.bones.hip]) @ m[:3, :3].T + m[:3, 3]
        mesh.verts[:, 1] = np.asarray(place) - lift + 0.02 * (mesh.normals[:, 1] > -0.5)
        mesh.tone = np.full(len(mesh.verts), 0.3)
        return g.add(mesh, colour, outer=False)

    def build_belt(self, g: Group) -> None:
        v = self.v
        hip, tall = self.bones.hip, v['torso_h']
        high = min(0.62, 0.14 * tall)
        z = np.linspace(-0.04, high, 8)
        wide = self.body_width(z / tall) + 0.10
        belt = shapes.loft(hip + z, wide, 0.8 * wide, 2.2, cols=160)
        g.add(shapes.move(belt, self.bones.body), 'belt', shell=False)
        for level in (0, high):
            path = [self.on_body(x, level / tall, 0.20) for x in np.linspace(-0.97, 0.97, 41) * wide[0]]
            g.line(shapes.stroke(path, self.pen * 1.3, (1, 1), 70))
        for x in (0.95, 1.35, 1.75):
            at = self.on_body(x, 0.5 * high / tall, 0.25)
            g.line(shapes.ellipsoid(at, (0.05, 0.03, 0.05), rows=10, cols=16))
        half = high * 0.62
        outer = shapes.rounded([(-0.50, -half), (0.50, -half), (0.50, half), (-0.50, half)], 0.12)
        for size, colour, lift in ((1.0, 'gold', 0.30), (0.58, 'belt', 0.42)):
            mesh = shapes.puff(outer * [size, size])
            mesh.tone = np.full(len(mesh.verts), 0.3)
            at = self.on_body(0.0, 0.5 * high / tall, 0.10)
            mesh.verts = mesh.verts + at - [0, lift, 0]
            g.add(mesh, colour, outer=size == 1.0)

    def build_holster(self) -> None:
        """The holster on the belt."""
        v = self.v
        if v['holster'] < 0.5 or v['belt'] < 0.5:
            return
        g = self.group('holster')
        side = float(self.body_width(0.02))
        base = shapes.apply(self.bones.body, (side - 0.12, 0, self.bones.hip + 0.45))
        grip = shapes.spline([(-0.42, -0.10), (-0.38, 0.42), (0.05, 0.62), (0.42, 0.50), (0.46, 0.18), (0.10, 0.02)], 50,
                             closed=True)
        pocket = shapes.spline([(-0.50, -0.02), (0.02, 0.06), (0.46, -0.06), (0.42, -0.70), (0.30, -1.38), (0.02, -1.55),
                                (-0.22, -1.36), (-0.40, -0.70)], 70, closed=True)
        for outline, colour, y in ((grip, 'grip', 0.0), (pocket, 'holster', -0.3)):
            mesh = shapes.puff(outline, 0.25)
            mesh.verts = mesh.verts + base + [0, y, 0]
            g.add(mesh, colour)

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
            crease = [(0.0, -3, bones.hip - 0.10 * v['leg_len']), (0.04, -3, bones.hip - 0.24 * v['leg_len']),
                      (-0.02, -3, bones.hip - 0.40 * v['leg_len'])]
            g.line(shapes.move(shapes.stroke(crease, self.pen, (0.4, 1)), whole))
        for side in (-1, 1):
            shift = self.pose.feet[0 if side < 0 else 1]
            x = side * apart + shift
            ankle = 0.72 * v['foot_h']
            path = [(side * apart, 0, top), (x, 0, (top + ankle) / 2), (x, 0, ankle)]
            leg = shapes.tube(path, (v['leg_w'], v['leg_w'], v['leg_w'] * 0.98), flat=0.9, count=40, cap=0.12)
            g.add(shapes.move(leg, whole), cloth, shell=False)
            foot = self.group('feet')
            fx = x + side * 0.17 * v['foot_w']
            h, w = v['foot_h'], v['foot_w']
            outline = np.array([(-0.98, 0.10), (-0.99, 0.42), (-0.66, 0.86), (0.0, 1.0), (0.66, 0.86), (0.99, 0.42),
                                (0.98, 0.10), (0.6, 0.0), (0, -0.02), (-0.6, 0.0)]) * [w, h]
            mesh = shapes.puff(shapes.spline(outline, 90, closed=True), 1.0)
            mesh.verts = mesh.verts + [fx, 0, v['line_w']]
            foot.add(shapes.move(mesh, whole), 'fur')
            for toe in (-0.34, 0.22):
                tx = fx + side * toe * w * 1.0 + side * 0.12 * w
                line = [(tx + 0.10 * w * np.sign(tx - fx), -1.4, 0.50 * h), (tx + 0.02 * w, -1.4, 0.28 * h),
                        (tx, -1.4, 0.05 * h)]
                foot.line(shapes.move(shapes.stroke(line, self.pen * 1.1, (0.4, 0.9), 20), whole))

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
        shoulder = self.bones.shoulder(side)
        if arm.grip:
            frame, size = self.board_frame()
            wrist = shapes.apply(frame, (arm.at[0] * 2.1 * size, 0, arm.at[1] * 2.87 * size))
            turn = arm.turn - self.pose.board.roll
        else:
            wrist, turn = self.bones.wrist(shoulder, side, arm), arm.turn
        elbow = self.bones.elbow(shoulder, wrist, side, arm)
        thick = v['arm_w']
        g = self.group(f'arm_{name}')
        sleeved = v['shirt'] >= 0.5
        aim = np.array([np.cos(np.radians(turn)), 0, np.sin(np.radians(turn))])
        end = wrist + aim * (0.55 if arm.grip else -0.10) * v['paw']
        cloth = 'shirt' if sleeved else 'fur'
        upper = shapes.tube([shoulder, elbow], (0.88 * thick, thick), flat=0.8, count=30, cap=1.0)
        lower = shapes.tube([elbow, end], (thick, 0.76 * thick), flat=0.8, count=30, cap=1.0)
        lower.verts[:, 1] -= 0.05
        for mesh in (upper, lower):
            mesh.tone = np.minimum(mesh.normals @ LIGHT, 0.7)
            g.add(mesh, cloth, shell=False)
        if not arm.grip:
            self.build_fold(g, shoulder, elbow, end, thick)
        if sleeved and not arm.grip:
            cuff = shapes.tube([end - aim * 0.30 * thick, end + aim * 0.16 * thick], (0.84 * thick, 0.88 * thick),
                               flat=0.9, count=8, cap=0.12)
            cuff.verts[:, 1] -= 0.10
            g.add(cuff, 'shirt')
        hand = self.group(f'paw_{name}')
        meshes = paws.place(paws.paw(arm.paw, v['paw'], arm.flip), wrist + aim * 0.12 * v['paw'], turn)
        colour = 'dark' if side > 0 and v['patch'] > 0.7 else 'fur'
        for mesh in meshes:
            mesh.tone = np.minimum(mesh.normals @ LIGHT, 0.7)
            hand.add(mesh, colour)

    def build_fold(self, g: Group, shoulder: Array, elbow: Array, end: Array, thick: float) -> None:
        """The crease on the inside of a bent arm."""
        a, b = shoulder - elbow, end - elbow
        a, b = a / max(np.linalg.norm(a), 1e-6), b / max(np.linalg.norm(b), 1e-6)
        if a @ b < -0.75:
            return
        inward = a + b
        inward /= max(np.linalg.norm(inward), 1e-6)
        opening = np.sqrt(max((1 - a @ b) / 2, 0.05))
        start = elbow + inward * min(0.96 * thick / opening, 1.7 * thick)
        across = np.array([-inward[2], 0, inward[0]])
        path = [start, start - inward * 0.32 * thick + across * 0.05, start - inward * 0.62 * thick + across * 0.14]
        g.line(shapes.stroke(np.array(path) - [0, 1.6, 0], self.pen, (1, 0.3), 20))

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
        return [self.groups[name] for name in self.order() if name in self.groups]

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
