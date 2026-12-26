"""The marshal as a Blender model: a skeleton of bones, and a skin that follows them.

All parts lie in one space. `x` points right in the picture, `z` up, and a smaller `y` is nearer to the viewer. The bear
is built once, standing with its arms held away from the body; a pose then only moves bones. The forearm follows the
hand by inverse kinematics, so in Blender a paw can be pulled where it should be and the arm comes along.
"""

from collections.abc import Mapping, Sequence

import bpy
import numpy as np
from mathutils import Matrix, Vector
from mathutils.bvhtree import BVHTree

import shapes
from figure import BASE, FOOT, TOES, Figure, Part
from rig import Board, Pose
from shapes import Array, Mesh

FORWARD = 1.15  # how far the head sits in front of the neck
SIDES = {-1: 'L', 1: 'R'}  # left and right in the picture
FAR = 60.0  # how far behind the figure its outline lies
Weights = dict[str, Array]

# a finger: where it begins on the palm (along the paw, toward the thumb), its direction, its length, its thickness
FINGERS = {
    'index': ((0.98, 0.40), (1.0, 0.10), 0.84, (0.285, 0.235)),
    'middle': ((1.06, 0.00), (1.0, 0.00), 0.88, (0.295, 0.24)),
    'small': ((0.96, -0.39), (1.0, -0.12), 0.72, (0.27, 0.22)),
    'thumb': ((0.42, 0.42), (0.62, 0.80), 0.80, (0.275, 0.23)),
}


def smooth(low: float, high: float, at: Array | float) -> Array:
    """0 below `low`, 1 above `high`, a soft step between."""
    t = np.clip((np.asarray(at, float) - low) / (high - low), 0, 1)
    return t * t * (3 - 2 * t)


def cushion(outline: Array, front: float, back: float, rings: int = 26) -> Mesh:
    """A body with volume over a closed outline of the picture, as deep as given on both sides."""
    o = shapes._dense(np.asarray(outline, float))
    if np.sum(o[:, 0] * np.roll(o[:, 1], -1) - np.roll(o[:, 0], -1) * o[:, 1]) < 0:
        o = o[::-1]
    middle = o.mean(axis=0)
    rows = []
    for turn in np.linspace(0.001, np.pi - 0.001, 2 * rings):
        flat = middle + (o - middle) * np.sin(turn) ** 0.8
        deep = -front * np.cos(turn) if turn < np.pi / 2 else -back * np.cos(turn)
        rows.append(np.column_stack([flat[:, 0], np.full(len(o), deep), flat[:, 1]]))
    return outward(shapes.grid(np.stack(rows)))


def rimmed(mesh: Mesh, width: float) -> Array:
    """A flat piece made larger by the width of its line."""
    return mesh.verts + np.where(mesh.swell[:, None] >= 1, mesh.normals, 0) * width


def outward(mesh: Mesh) -> Mesh:
    """Let the normals of a closed form point away from its middle."""
    if np.sum(mesh.normals * (mesh.verts - mesh.verts.mean(axis=0))) < 0:
        mesh.normals, mesh.faces = -mesh.normals, mesh.faces[:, ::-1]
    return mesh


class Marshal:
    """The parts of the bear with their bones, before Blender sees them."""

    def __init__(self, v: Mapping[str, float], pose: Pose) -> None:
        self.v = v
        still = Pose(board=Board(at=(0.0, 0.5), roll=0, ticks=pose.board.ticks if pose.board else 4),
                     look=pose.look, lids=pose.lids, brow_left=pose.brow_left, brow_right=pose.brow_right,
                     smile=pose.smile, mouth_width=pose.mouth_width, mouth_open=pose.mouth_open, mouth_tip=pose.mouth_tip)
        self.figure = Figure(v, still)
        self.hip, self.neck = self.figure.bones.hip, self.figure.bones.neck
        self.parts: dict[str, list[tuple[Part, Weights, bool]]] = {}
        self.bones: dict[str, tuple[Array, Array, str]] = {}
        self.axes: dict[int, tuple[Array, Array, Array]] = {}
        self.quiet: list[Mesh] = []  # what has an outline only against the background
        self.build_bones()

    # --- the skeleton ---------------------------------------------------------------------------------------------

    def build_bones(self) -> None:
        """Name every bone with its head, its tail and its parent."""
        v, hip, neck = self.v, self.hip, self.neck
        bone = self.bones
        bone['root'] = (np.array([0, 0, 0.0]), np.array([0, 0, 1.0]), '')
        bone['hips'] = (np.array([0, 0, hip]), np.array([0, 0, hip + 1.1]), 'root')
        bone['spine'] = (bone['hips'][1], np.array([0, 0, hip + 2.6]), 'hips')
        bone['chest'] = (bone['spine'][1], np.array([0, 0, neck - 0.35]), 'spine')
        chin = self.figure.bones.chin
        bone['head'] = (np.array([0, -0.3 * FORWARD, chin + 0.45]), np.array([0, -FORWARD, chin + 0.68 * v['head_h']]), 'chest')
        bone['hat'] = (np.array([0, -FORWARD, chin + v['hat_z'] * v['head_h']]),
                       np.array([0, -FORWARD, chin + v['hat_z'] * v['head_h'] + 2.2]), 'head')
        bone['star'] = (np.array([0.12, -FORWARD - 2.2, bone['hat'][0][2] + 1.36 * v['hat_tall']]),
                        np.array([0.12, -FORWARD - 2.2, bone['hat'][0][2] + 1.36 * v['hat_tall'] + 0.9]), 'hat')
        bone['board'] = (np.array([0, -4.0, hip + 0.5 * v['torso_h']]), np.array([0, -4.0, hip + 0.5 * v['torso_h'] + 1.5]), 'root')
        half = v['arm_len'] / 2
        for side, name in SIDES.items():
            shoulder = np.array([side * 0.90 * v['shoulder_w'], 0.0, hip + 0.735 * v['torso_h']])
            down = np.array([side * np.sin(np.radians(48)), 0.10, -np.cos(np.radians(48))])
            down /= np.linalg.norm(down)
            fore = np.array([side * np.sin(np.radians(44)), -0.16, -np.cos(np.radians(44))])
            fore /= np.linalg.norm(fore)
            elbow = shoulder + down * half
            wrist = elbow + fore * half
            bone[f'shoulder.{name}'] = (np.array([side * 0.5, 0, neck - 0.6]), shoulder, 'chest')
            bone[f'arm.{name}'] = (shoulder, elbow, f'shoulder.{name}')
            bone[f'forearm.{name}'] = (elbow, wrist, f'arm.{name}')
            back = np.array([side * np.cos(np.radians(44)), 0, np.sin(np.radians(44))])  # the back of the paw
            back -= fore * (back @ fore)
            back /= np.linalg.norm(back)
            thumb = np.cross(back, fore)
            thumb *= -np.sign(thumb[1])  # the thumbs point forward
            self.axes[side] = (fore, thumb, back)
            size = v['paw']
            bone[f'hand.{name}'] = (wrist, wrist + fore * 0.8 * size, f'forearm.{name}')
            for finger, (start, aim, long, _) in FINGERS.items():
                a = wrist + (fore * start[0] + thumb * start[1]) * size
                way = fore * aim[0] + thumb * aim[1]
                way /= np.linalg.norm(way)
                b, c = a + way * 0.5 * long * size, a + way * long * size
                bone[f'{finger}.1.{name}'] = (a, b, f'hand.{name}')
                bone[f'{finger}.2.{name}'] = (b, c, f'{finger}.1.{name}')
            leg = max(0.97 * v['hip_w'] - v['leg_w'], v['leg_w'] + 0.12) * side
            bone[f'leg.{name}'] = (np.array([leg, 0, hip]), np.array([leg, -0.05, 0.55 * hip]), 'root')
            bone[f'shin.{name}'] = (bone[f'leg.{name}'][1], np.array([leg, 0, 0.6 * v['foot_h']]), f'leg.{name}')
            bone[f'foot.{name}'] = (bone[f'shin.{name}'][1], np.array([leg, -1.6, 0.3]), f'shin.{name}')

    # --- the skin -------------------------------------------------------------------------------------------------

    def add(self, group: str, part: Part, weights: Weights, live: bool = False) -> None:
        """Keep a part with the bones it follows; a `live` part is shaded by where its surface points."""
        n = len(part.mesh.verts)
        for key in ('tone', 'form', 'rim'):
            if getattr(part.mesh, key) is None:
                setattr(part.mesh, key, np.full(n, BASE if key == 'tone' else 0.35 if key == 'form' else -1.0))
        self.parts.setdefault(group, []).append((part, weights, live))

    @staticmethod
    def rigid(mesh: Mesh, bone: str) -> Weights:
        """A part that follows one bone."""
        return {bone: np.ones(len(mesh.verts))}

    def trunk(self, points: Array) -> Weights:
        """The weights of the body, from the hips up to the chest."""
        z = points[:, 2] - self.hip
        spine, chest = smooth(0.3, 1.5, z), smooth(1.7, 3.2, z)
        return {'hips': 1 - spine, 'spine': spine * (1 - chest), 'chest': spine * chest}

    @staticmethod
    def drape(parts: list[Part], ground: list[Mesh], near: float = 0.45, line: float = 0.095) -> None:
        """Lay drawn lines and flat pieces on the surface behind them, one over the other."""
        verts = np.vstack([mesh.verts for mesh in ground])
        starts = np.cumsum([0, *(len(mesh.verts) for mesh in ground)])
        faces = np.vstack([mesh.faces + start for mesh, start in zip(ground, starts)])
        tree = BVHTree.FromPolygons(verts.tolist(), faces.tolist())
        lift = 0.03
        for part in list(parts):
            mesh = part.mesh
            if any(mesh is one for one in ground) or not (mesh.flat or part.colour == 'ink' or not part.shell and not part.outer):
                continue
            layers = [mesh]
            if mesh.flat and part.shell:  # its line is a piece of its own, which lies on the surface as well
                edge = Mesh(rimmed(mesh, line), mesh.normals, mesh.faces, flat=True, swell=mesh.swell, inside=mesh.inside)
                parts.insert(next(k for k, one in enumerate(parts) if one is part), Marshal.ink(edge))
                part.shell = part.outer = False
                layers.insert(0, edge)
            for layer in layers:
                lift += 0.024 if layer.flat and part.colour in ('gold', 'ink') else 0.012
                hits = [tree.ray_cast(Vector((x, -60.0, z)), Vector((0, 1, 0)))[0] for x, _, z in layer.verts]
                deep = np.array([hit.y if hit else np.nan for hit in hits])
                if np.isnan(deep).all():
                    continue
                floats = np.nan_to_num(layer.verts[:, 1] < deep + near, nan=False)
                over = lift + (0 if layer.flat else 0.05 if part.colour == 'ink' else 0.12 if part.colour == 'white' else 0.07 if part.colour == 'gold' else 0) + 0.02 * np.maximum(0, -layer.normals[:, 1])
                lost = np.isnan(deep) & floats.any()
                layer.verts[:, 1] = np.where(floats, deep - over, layer.verts[:, 1])
                layer.verts[lost, 1] = np.nanmax(deep) - lift

    def build(self) -> dict[str, list[tuple[Part, Weights, bool]]]:
        """Build all parts."""
        v, f = self.v, self.figure
        f.build_hat()
        f.build_head()
        f.build_legs()
        f.build_body()
        f.build_holster()
        f.lay_shades()  # where parts lie over each other in every pose: chin, belt, holster
        for part in f.groups['body'].parts:  # the neck is less deep than the belly, so that the chin lies before it
            mesh = part.mesh
            mesh.verts[:, 1] *= 1 - 0.30 * smooth(0.70, 1.0, (mesh.verts[:, 2] - self.hip) / v['torso_h'])
        f.build_board()
        parts = f.groups['head'].parts
        self.drape(parts, [p.mesh for p in parts if p.colour in ('fur', 'cream')])
        parts = f.groups['ears'].parts
        self.drape(parts, [p.mesh for p in parts if p.colour == 'fur'])
        parts = f.groups['body'].parts
        self.drape(parts, [p.mesh for p in parts if p.colour in ('vest', 'shirt', 'belt') and not p.mesh.flat])
        parts = f.groups['legs'].parts
        self.drape(parts, [p.mesh for p in parts if p.colour != 'ink'])
        ahead = np.array([0, -FORWARD, 0])
        for name in ('head', 'ears'):
            for part in f.groups[name].parts:
                part.mesh.verts = part.mesh.verts + ahead + [0, 0.95 if name == 'ears' else 0, 0]
                self.add('head', part, self.rigid(part.mesh, 'head'))
        for part in f.groups['hat'].parts:
            part.mesh.verts = part.mesh.verts + ahead
            self.add('hat', part, self.rigid(part.mesh, 'hat'))
        self.build_brim()
        for part in f.groups['star'].parts:
            part.mesh.verts = part.mesh.verts + ahead + [0, -0.50, 0]
            self.add('star', part, self.rigid(part.mesh, 'star'))
        for part in f.groups['body'].parts:
            self.add('body', part, self.trunk(part.mesh.verts))
        self.build_holster()
        self.build_legs()
        self.build_board()
        for side in SIDES:
            self.build_sleeve(side)
            self.build_paw(side)
        return self.parts

    def build_holster(self) -> None:
        """The holster hangs on the belt and has a thickness."""
        parts, whole = self.figure.groups['holster'].parts, []
        for part in parts:
            if part.colour in ('grip', 'holster', 'paper'):
                middle = part.mesh.verts[:, 1].mean()
                mesh = cushion(shapes.rim_of(part.mesh), 0.30, 0.25)
                mesh.verts = mesh.verts + [0, middle - 0.55, 0]
                part.mesh = mesh
                whole.append(mesh)
        self.drape(parts, whole, 2.0)
        for part in parts:
            solid = any(part.mesh is mesh for mesh in whole)
            self.add('holster', part, self.rigid(part.mesh, 'hips'), live=solid)

    def build_brim(self) -> None:
        """The brim of the hat: one surface, high at the front of each side and low behind."""
        v, f = self.v, self.figure
        edge = np.array([(0.0, -2.05, 0.32), (1.0, -1.95, 0.42), (1.95, -1.65, 0.86), (2.55, -0.70, 1.26), (2.90, 0.0, 1.46),
                         (3.24, 0.50, 1.30), (3.44, 0.90, 0.92), (3.44, 1.20, 0.45), (3.20, 1.50, -0.05),
                         (2.75, 1.80, -0.42), (1.80, 2.15, -0.50), (0.0, 2.50, -0.45)])
        whole = np.vstack([edge, edge[-2:0:-1] * [-1, 1, 1]])
        flat = f.brim(whole[:, [0, 2]])
        ring = shapes.spline(np.column_stack([flat[:, 0], whole[:, 1], flat[:, 1]]), 180, closed=True)
        turn = np.arctan2(ring[:, 0], -ring[:, 1])
        base = np.column_stack([1.80 * np.sin(turn), -1.60 * np.cos(turn), 0.45 + 0.25 * np.abs(np.sin(turn)) ** 2])
        rows = []
        for t in np.linspace(0, 1, 24):
            rows.append(base * (1 - t) + ring * t - np.array([0, 0, 0.25 * np.sin(np.pi * t)]))
        top = shapes.grid(np.stack(rows))
        under = shapes.grid(np.stack([row - np.array([0, 0, 0.10 * np.sin(np.pi * min(1.0, 0.5 + t / 2))])
                                      for t, row in zip(np.linspace(0, 1, 24), rows)]))
        for mesh, up in ((top, 1.0), (under, -1.0)):
            if mesh.normals[:, 2].mean() * up < 0:
                mesh.normals, mesh.faces = -mesh.normals, mesh.faces[:, ::-1]
            share = np.repeat(np.linspace(0, 1, 24), 180)
            place = f.hat_still
            mesh = shapes.move(mesh, place)
            mesh.verts = mesh.verts + [0, -FORWARD, 0]
            mesh.tone = np.clip(BASE - 6 * (0.90 - share), -0.2, BASE) if up < 0 else np.clip(BASE - 4 * (0.8 - share), -0.2, BASE)
            mesh.rim = np.where(share > 0.93, 0.02, -1.0)
            self.quiet.append(mesh)
            self.add('hat', Part(mesh, 'hat'), self.rigid(mesh, 'hat'))

    def build_legs(self) -> None:
        """Trousers and feet; the feet are full bodies here."""
        v, f = self.v, self.figure
        for part in f.groups['legs'].parts:
            z = part.mesh.verts[:, 2]
            part.mesh.verts[:, :2] *= (1 - 0.05 * smooth(self.hip - 0.12, self.hip + 0.05, z))[:, None]
            aside = part.mesh.verts[:, 0]
            top = smooth(0.45 * self.hip, 0.95 * self.hip, z)
            right = smooth(-0.35, 0.35, aside)
            shin = 1 - smooth(0.35 * self.hip, 0.65 * self.hip, z)
            weights = {'root': top}
            for name, share in (('L', 1 - right), ('R', right)):
                weights[f'leg.{name}'] = (1 - top) * share * (1 - shin)
                weights[f'shin.{name}'] = (1 - top) * share * shin
            self.add('legs', part, weights)
        for side, name in SIDES.items():
            x = self.bones[f'leg.{name}'][0][0] + side * 0.17 * v['foot_w']
            out, low = np.array([-side * v['foot_w'], v['foot_h']]), np.array([x, v['line_w']])
            mesh = cushion(shapes.spline(np.array(FOOT) * out, 150, closed=True) + low, 1.7, 0.9)
            self.add('feet', Part(mesh, 'fur'), self.rigid(mesh, f'foot.{name}'), live=True)
            for toe in TOES:
                line = np.array(toe) * out + low
                line = np.column_stack([line[:, 0], np.full(len(line), -1.75), line[:, 1]])
                stroke = shapes.wedge(line, 1.15 * v['line_w'])
                self.drape([self.ink(stroke)], [mesh])
                self.add('feet', self.ink(stroke), self.rigid(stroke, f'foot.{name}'))

    @staticmethod
    def ink(mesh: Mesh) -> Part:
        """A pen line."""
        mesh.tone = mesh.form = mesh.rim = np.zeros(len(mesh.verts))
        return Part(mesh, 'ink', shell=False, outer=False)

    def build_board(self) -> None:
        """The clipboard with a front and a back, one behind the other."""
        f = self.figure
        frame, _ = f.board_frame()
        home = self.bones['board'][0]
        back = Figure(self.v, Pose(board=Board(at=(0.0, 0.5), roll=0, back=True)))
        back.build_board()
        away, _ = back.board_frame()
        plate = f.groups['board'].parts[0].mesh
        o = shapes.apply_all(np.linalg.inv(frame), plate.verts[plate.inside >= 1][: int(np.sum(plate.inside >= 1)) // 2])
        rows = [np.column_stack([o[:, 0] * k, np.full(len(o), y), o[:, 2] * k])
                for k, y in ((0.02, -0.15), (0.985, -0.15), (1, -0.12), (1, 0.12), (0.985, 0.15), (0.02, 0.15))]
        slab = outward(shapes.grid(np.stack(rows)))
        slab.verts = slab.verts + home
        self.add('board', Part(slab, 'board'), self.rigid(slab, 'board'))
        for source, start, turn in ((f, frame, 0), (back, away, 180)):
            place = shapes.matrix(shift=home, yaw=turn) @ np.linalg.inv(start)
            layer = 0.17
            for part in source.groups['board'].parts:
                pieces = [part]
                if part.colour == 'steel':  # the clip has its own line
                    pieces.insert(0, self.ink(Mesh(rimmed(part.mesh, self.v['line_in']), part.mesh.normals, part.mesh.faces)))
                for piece in pieces:
                    layer += 0.006
                    piece.mesh.verts[:, 1] = -layer - 0.004 * np.maximum(0, -piece.mesh.normals[:, 1])
                    mesh = shapes.move(piece.mesh, place)
                    self.add('board', Part(mesh, piece.colour, False, False), self.rigid(mesh, 'board'))

    def armhole(self, side: int, count: int = 48) -> Array:
        """The edge of the vest a sleeve comes out of, all the way round, on the surface of the body."""
        v, f = self.v, self.figure
        turn = np.linspace(0, 2 * np.pi, count, endpoint=False)
        share = 0.7175 + 0.1875 * np.cos(turn)
        y = -1.12 * np.sin(turn)
        wide = f.body_width(share) + 0.07
        x = wide * np.maximum(0, 1 - np.abs(y / (0.8 * wide)) ** 2.2) ** (1 / 2.2)
        return np.column_stack([side * x, y, self.hip + share * v['torso_h']])

    def build_sleeve(self, side: int) -> None:
        """The sleeve, one skin from the armhole over the elbow to the hem, and its cuff."""
        v, name, thick = self.v, SIDES[side], self.v['arm_w']
        shoulder, elbow, _ = self.bones[f'arm.{name}']
        elbow, wrist = self.bones[f'forearm.{name}'][:2]
        down, fore = elbow - shoulder, wrist - elbow
        half = float(np.linalg.norm(fore))
        count = 48
        turn = np.linspace(0, 2 * np.pi, count, endpoint=False)

        def ring(at: Array, way: Array, radius: float) -> Array:
            way = way / np.linalg.norm(way)
            up = np.array([side * 1.0, 0, 1.0])
            up = up - way * (up @ way)
            up /= np.linalg.norm(up)
            front = np.cross(way, up)
            front *= -np.sign(front[1])
            return at + radius * (np.cos(turn)[:, None] * up + 0.94 * np.sin(turn)[:, None] * front)

        start = self.armhole(side, count)
        first = 0.60
        stop = ring(shoulder + down * first, down, 0.96 * thick)
        leave = np.array([side * 0.75, 0, 0]) + 0.55 * down / half
        leave = leave + np.cos(turn)[:, None] * np.array([side * 0.10, 0, -0.10])
        far = np.linalg.norm(stop - start, axis=1)[:, None]
        rows, along = [], []
        for t in np.linspace(0, 1, 16):
            rows.append((2 * t**3 - 3 * t**2 + 1) * start + (t**3 - 2 * t**2 + t) * leave * far
                        + (3 * t**2 - 2 * t**3) * stop + (t**3 - t**2) * down / half * far)
            along.append(t * first)
        for s in np.linspace(first, 1.90, 40)[1:]:
            at = shoulder + down * min(s, 1) + fore * max(s - 1, 0)
            way = down * (1 - float(smooth(0.8, 1.2, s))) + fore * float(smooth(0.8, 1.2, s))
            rows.append(ring(at, way, thick * float(np.interp(s, [first, 0.95, 1.2, 1.9], [0.96, 1.03, 1.02, 0.80]))))
            along.append(s)
        mesh = shapes._outward(shapes.grid(np.stack(rows)), np.stack(rows).mean(axis=1))
        s = np.repeat(along, count)
        lower, free = smooth(0.62, 1.38, s), smooth(0.0, 0.62, s)
        weights = {'chest': 1 - free, f'arm.{name}': free * (1 - lower), f'forearm.{name}': free * lower}
        self.add(f'sleeve.{name}', Part(mesh, 'shirt'), weights, live=True)
        edge = np.vstack([start, start[:1]]) + [side * 0.02, 0, 0]
        line = shapes.tube(edge, np.full(count + 1, 0.075), count=110, cols=12)
        self.add(f'sleeve.{name}', self.ink(line), self.rigid(line, 'chest'))

        rows = [ring(elbow + fore * (s - 1), fore, r * thick) for s, r in
                ((1.76, 0.70), (1.77, 0.90), (1.80, 0.93), (1.92, 0.92), (2.05, 0.92), (2.09, 0.89), (2.09, 0.60), (2.00, 0.35))]
        cuff = shapes._outward(shapes.grid(np.stack(rows)), np.repeat(np.mean(rows[3], axis=0)[None], len(rows), 0))
        self.add(f'sleeve.{name}', Part(cuff, 'shirt'), self.rigid(cuff, f'forearm.{name}'), live=True)
        edge = ring(elbow + fore * 1.09, fore, 0.72 * thick)
        line = shapes.tube(np.vstack([edge, edge[:1]]), np.full(count + 1, 0.05), count=100, cols=10)
        self.add(f'sleeve.{name}', self.ink(line), self.rigid(line, f'forearm.{name}'))

    def build_paw(self, side: int) -> None:
        """A paw of a palm, three fingers and a thumb; its wrist reaches into the cuff."""
        v, name, size = self.v, SIDES[side], self.v['paw']
        fore, thumb, back = self.axes[side]
        wrist = self.bones[f'hand.{name}'][0]
        place = np.eye(4)
        place[:3, :3] = np.column_stack([fore, -back, thumb])
        place[:3, 3] = wrist
        group = f'paw.{name}'

        def put(mesh: Mesh, weights: Weights) -> None:
            turn = place[:3, :3]
            verts = mesh.verts * size @ turn.T + wrist
            normals = mesh.normals @ turn.T
            faces = mesh.faces[:, ::-1] if np.linalg.det(turn) < 0 else mesh.faces
            self.add(group, Part(Mesh(verts, normals, faces), 'fur'), weights, live=True)

        palm = shapes.ellipsoid((0.66, 0.0, -0.02), (0.74, 0.44, 0.64), 2.15, rows=40, cols=64)
        put(palm, self.rigid(palm, f'hand.{name}'))
        ground = [palm]
        stub = shapes.tube([(-0.55, 0, 0), (0.0, 0, 0), (0.5, 0, 0)], [0.42, 0.47, 0.50], flat=0.85, count=20, cap=0.3)
        put(stub, self.rigid(stub, f'hand.{name}'))
        for finger, (start, aim, long, (thick, thin)) in FINGERS.items():
            way = np.array([aim[0], 0, aim[1]]) / np.hypot(*aim)
            root = np.array([start[0], 0, start[1]])
            along = np.linspace(-0.35, long - 0.8 * thin, 5)  # even steps: uneven ones fold the skin near the tip
            wide = np.interp(along, [-0.35, 0.5 * long, long - 0.8 * thin], [0.95 * thick, thick, thin])
            mesh = shapes.tube(root + along[:, None] * way, wide, flat=0.95, count=44, cols=36)
            t = (mesh.verts - root) @ way / long
            tip = smooth(0.32, 0.68, t)
            base = smooth(-0.25, 0.10, t)
            ground.append(mesh)
            put(mesh, {f'hand.{name}': 1 - base, f'{finger}.1.{name}': base * (1 - tip), f'{finger}.2.{name}': base * tip})
        for path in ([(1.40, 0.24), (1.16, 0.20), (0.94, 0.17)], [(1.40, -0.21), (1.16, -0.20), (0.94, -0.18)],
                     [(0.84, 0.66), (0.72, 0.52), (0.58, 0.40)]):
            for way in (1, -1):  # on the back of the paw and on its inside
                stroke = shapes.wedge([(a, -3.0, b) for a, b in path], 0.85 * v['line_w'])
                under = [Mesh(mesh.verts * [1, way, 1], mesh.normals, mesh.faces) for mesh in ground]
                self.drape([self.ink(stroke)], under)
                stroke.verts = (stroke.verts + [0, 0.05, 0]) * [1, way, 1]
                turn = place[:3, :3]
                stroke = Mesh(stroke.verts * size @ turn.T + wrist, stroke.normals @ turn.T, stroke.faces)
                self.add(group, self.ink(stroke), self.rigid(stroke, f'hand.{name}'))


def armature(marshal: Marshal) -> bpy.types.Object:
    """Create the skeleton, with a handle for each paw that the arm follows."""
    data = bpy.data.armatures.new('skeleton')
    thing = bpy.data.objects.new('skeleton', data)
    bpy.context.scene.collection.objects.link(thing)
    bpy.context.view_layer.objects.active = thing
    bpy.ops.object.mode_set(mode='EDIT')
    for name, (head, tail, parent) in marshal.bones.items():
        bone = data.edit_bones.new(name)
        bone.head, bone.tail = Vector(head), Vector(tail)
        if parent:
            bone.parent = data.edit_bones[parent]
    for side, name in SIDES.items():
        head, tail, _ = marshal.bones[f'hand.{name}']
        grip = data.edit_bones.new(f'paw_handle.{name}')
        grip.head, grip.tail = Vector(head), Vector(tail)
        grip.roll = data.edit_bones[f'hand.{name}'].roll
        grip.use_deform = False
        elbow = marshal.bones[f'arm.{name}'][1]
        pole = data.edit_bones.new(f'elbow_handle.{name}')
        pole.head = Vector(elbow + np.array([side * 1.2, 3.0, -1.2]))
        pole.tail = pole.head + Vector((0, 0, 0.6))
        pole.use_deform = False
    bpy.ops.object.mode_set(mode='POSE')
    for name in SIDES.values():
        fore = thing.pose.bones[f'forearm.{name}']
        follow = fore.constraints.new('IK')
        follow.target, follow.subtarget = thing, f'paw_handle.{name}'
        follow.pole_target, follow.pole_subtarget = thing, f'elbow_handle.{name}'
        follow.chain_count = 2
        follow.pole_angle = _pole_angle(data.bones[f'arm.{name}'], data.bones[f'forearm.{name}'],
                                        data.bones[f'elbow_handle.{name}'].head_local)
        turn = thing.pose.bones[f'hand.{name}'].constraints.new('COPY_ROTATION')
        turn.target, turn.subtarget = thing, f'paw_handle.{name}'
    bpy.ops.object.mode_set(mode='OBJECT')
    data.display_type = 'OCTAHEDRAL'
    thing.show_in_front = True
    return thing


def _pole_angle(upper: bpy.types.Bone, lower: bpy.types.Bone, pole: Vector) -> float:
    """The angle at which the elbow of the standing figure already points at its handle."""
    along = upper.tail_local - upper.head_local
    normal = (lower.tail_local - upper.head_local).cross(pole - upper.head_local)
    aim = normal.cross(along)
    x = upper.matrix_local.to_3x3() @ Vector((1, 0, 0))
    angle = x.angle(aim)
    return -angle if x.cross(aim).angle(along) < 1 else angle


def place(thing: bpy.types.Object, name: str, matrix: Array) -> None:
    """Put a handle or a held thing at a place in the space of the figure."""
    thing.pose.bones[name].matrix = Matrix(np.asarray(matrix, float).tolist())
    bpy.context.view_layer.update()


def turn(thing: bpy.types.Object, name: str, matrix: Array, shift: Sequence[float] = (0, 0, 0)) -> None:
    """Turn a bone about its joint; the turn is given along the axes of the standing figure."""
    bone = thing.pose.bones[name]
    rest = bone.bone.matrix_local.to_3x3()
    spin = rest.inverted() @ Matrix(np.asarray(matrix, float)[:3, :3].tolist()) @ rest
    bone.matrix_basis = Matrix.Translation(rest.inverted() @ Vector(shift)) @ spin.to_4x4()
