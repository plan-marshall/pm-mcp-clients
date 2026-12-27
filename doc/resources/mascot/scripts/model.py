"""The marshal as a Blender model: a skeleton of bones, and the parts that follow them.

All parts lie in one space. `x` points right in the picture, `z` up, and a smaller `y` is nearer to the viewer. The bear
is built once, standing straight; a pose then moves the bones. The arms are not here: a cartoon draws them, in `limbs.py`.
"""

from collections.abc import Mapping, Sequence

import bpy
import numpy as np
from mathutils import Matrix, Vector
from mathutils.bvhtree import BVHTree

import limbs
import shapes
from figure import BASE, FOOT, TOES, Figure, Part
from scene import Face
from shapes import Array, Mesh

FORWARD = 1.15  # how far the head sits in front of the neck
SIDES = {-1: 'L', 1: 'R'}  # left and right in the picture
FAR = 60.0  # how far behind the figure its outline lies
HAT = 3.5  # how wide the brim is on each side
OVER = {'ink': 0.05, 'white': 0.12, 'gold': 0.07}  # what is drawn over what on a surface
Weights = dict[str, Array]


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


def blurred(values: Array, wide: float) -> Array:
    """A row of numbers without its corners; `wide` is counted in numbers."""
    far = int(3 * wide)
    bell = np.exp(-0.5 * (np.arange(-far, far + 1) / wide) ** 2)
    return np.convolve(np.pad(values, far, mode='reflect', reflect_type='odd'), bell / bell.sum(), mode='valid')


def looks(spin: float, deep: float) -> float:
    """How wide a body looks when it is turned, as a share of its width; `deep` is its depth as such a share."""
    a, power = np.radians(spin), 2.2 / 1.2  # its section is a rounded box to the power 2.2
    return float((np.abs(np.cos(a)) ** power + np.abs(deep * np.sin(a)) ** power) ** (1 / power))


def outward(mesh: Mesh) -> Mesh:
    """Let the normals of a closed form point away from its middle."""
    if np.sum(mesh.normals * (mesh.verts - mesh.verts.mean(axis=0))) < 0:
        mesh.normals, mesh.faces = -mesh.normals, mesh.faces[:, ::-1]
    return mesh


class Marshal:
    """The parts of the bear with their bones, before Blender sees them."""

    def __init__(self, v: Mapping[str, float], face: Face) -> None:
        self.v = v
        self.figure = Figure(v, face)
        self.hip, self.neck = self.figure.hip, self.figure.neck
        self.parts: dict[str, list[tuple[Part, Weights, bool]]] = {}
        self.bones: dict[str, tuple[Array, Array, str]] = {}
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
        chin = self.figure.chin
        bone['head'] = (np.array([0, -0.3 * FORWARD, chin + 0.45]), np.array([0, -FORWARD, chin + 0.68 * v['head_h']]), 'chest')
        bone['hat'] = (np.array([0, -FORWARD, chin + v['hat_z'] * v['head_h']]),
                       np.array([0, -FORWARD, chin + v['hat_z'] * v['head_h'] + 2.2]), 'head')
        bone['star'] = (np.array([0.12, -FORWARD - 2.2, bone['hat'][0][2] + 1.36 * v['hat_tall']]),
                        np.array([0.12, -FORWARD - 2.2, bone['hat'][0][2] + 1.36 * v['hat_tall'] + 0.9]), 'hat')
        bone['board'] = (np.array([0, -4.0, hip + 0.5 * v['torso_h']]), np.array([0, -4.0, hip + 0.5 * v['torso_h'] + 1.5]), 'root')
        for side, name in SIDES.items():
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
            drawn = mesh.flat or part.colour == 'ink' or not part.shell and not part.outer
            if part.laid or not drawn or any(mesh is one for one in ground):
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
                over = lift + (0 if layer.flat else OVER.get(part.colour, 0)) + 0.02 * np.maximum(0, -layer.normals[:, 1])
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
            if part.colour == 'vest':  # no light along the shoulder, where the shade of the chin would cut it to bits
                mesh.tone = np.minimum(mesh.tone, BASE)
                mesh.rim = np.where(mesh.verts[:, 2] > self.hip + 0.7 * v['torso_h'], -1.0, mesh.rim)
            mesh.verts[:, 1] *= 1 - 0.30 * smooth(0.70, 1.0, (mesh.verts[:, 2] - self.hip) / v['torso_h'])
        f.build_board()
        parts = f.groups['head'].parts
        self.drape(parts, [p.mesh for p in parts if p.colour in ('fur', 'cream') and not p.mesh.flat])
        for part in parts:
            mesh = part.mesh
            if part.colour in ('fur', 'cream'):
                mesh.form, mesh.rim = np.full(len(mesh.verts), 0.40), np.full(len(mesh.verts), -1.0)
        for part in (*parts, *f.groups['ears'].parts):  # broad cheeks, less wide under the hat
            mesh = part.mesh
            mesh.verts[:, 0] *= self.cheeks((mesh.verts[:, 2] - f.chin) / v['head_h'])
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
                part.ear = name == 'ears'
                self.add('head', part, self.rigid(part.mesh, 'head'))
        for number, part in enumerate(f.groups['hat'].parts):
            part.mesh.verts = part.mesh.verts + ahead
            part.faced = HAT if number > 2 else 0  # the front of the brim with its two lines; crown and band turn
            if number == 3:  # its outline runs out where it meets the sides of the brim
                part.mesh.normals = part.mesh.normals * np.tile(smooth(0.0, 0.2, 1 - np.abs(np.linspace(-1, 1, 81))), 9)[:, None]
            self.add('hat', part, self.rigid(part.mesh, 'hat'))
        self.build_brim()
        for part in f.groups['star'].parts:
            part.mesh.verts = part.mesh.verts + ahead + [0, -0.70, 0]
            part.faced = HAT
            self.add('star', part, self.rigid(part.mesh, 'star'))
        for part in f.groups['body'].parts:
            self.add('body', part, self.trunk(part.mesh.verts))
        self.build_holster()
        self.build_legs()
        self.build_board()
        return self.parts

    def build_holster(self) -> None:
        """The holster hangs on the belt and has a thickness; a candidate can be without one."""
        if 'holster' not in self.figure.groups:
            return
        parts, whole, pocket = self.figure.groups['holster'].parts, [], False
        for part in parts:
            if part.colour in ('grip', 'holster', 'paper'):
                middle = part.mesh.verts[:, 1].mean()
                mesh = cushion(shapes.rim_of(part.mesh), 0.30, 0.25)
                mesh.verts = mesh.verts + [0, middle - 0.55, 0]
                part.mesh = mesh
                whole.append(mesh)
                pocket = pocket or part.colour == 'holster'
            part.ahead = 0.9 if pocket else 0.0
        self.drape(parts, whole, 2.0)
        for part in parts:
            part.faced = 2 * self.v['hip_w']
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
        ring = shapes.spline(np.column_stack([flat[:, 0], whole[:, 1], flat[:, 1]]), 320, closed=True)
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
            share = np.repeat(np.linspace(0, 1, 24), 320)
            place = f.hat
            mesh = shapes.move(mesh, place)
            mesh.verts = mesh.verts + [0, -FORWARD, 0]
            mesh.tone = np.clip(BASE - 6 * (0.90 - share), -0.2, BASE) if up < 0 else np.clip(BASE - 4 * (0.8 - share), -0.2, BASE)
            mesh.rim = np.where(share > 0.93, 0.02, -1.0)
            self.quiet.append(mesh)
            self.add('hat', Part(mesh, 'hat', faced=HAT), self.rigid(mesh, 'hat'))
        # where the edge is highest it faces the viewer, and a line grown along its normals would run out there
        line = shapes.move(shapes.stroke(np.vstack([ring, ring[:1]]), 1.9 * v['line_w'], (1.0, 1.0), 321), f.hat)
        line.verts = line.verts + [0, -FORWARD, 0]
        self.add('hat', Part(line, 'ink', shell=False, outer=False, ahead=-2 * FAR, faced=HAT), self.rigid(line, 'hat'))

    def build_legs(self) -> None:
        """Trousers and feet; the feet are drawn for the viewer, as the paws are."""
        v, f = self.v, self.figure
        for part in f.groups['legs'].parts:
            z = part.mesh.verts[:, 2]
            part.mesh.verts[:, :2] *= (1 - 0.015 * smooth(self.hip - 0.12, self.hip + 0.05, z))[:, None]
            aside = part.mesh.verts[:, 0]
            top = smooth(0.45 * self.hip, 0.95 * self.hip, z)
            right = smooth(-0.35, 0.35, aside)
            shin = 1 - smooth(0.35 * self.hip, 0.65 * self.hip, z)
            weights = {'root': top}
            for name, share in (('L', 1 - right), ('R', right)):
                weights[f'leg.{name}'] = (1 - top) * share * (1 - shin)
                weights[f'shin.{name}'] = (1 - top) * share * shin
            part.faced = 1.1 * v['hip_w']
            self.add('legs', part, weights)
        for side, name in SIDES.items():
            x = self.bones[f'leg.{name}'][0][0] + side * 0.17 * v['foot_w']
            out, low = np.array([-side * v['foot_w'], v['foot_h']]), np.array([x, v['line_w']])
            outline = shapes.spline(np.array(FOOT) * out, 150, closed=True) + low
            field, near, far = limbs.closed(outline), outline.min(axis=0), outline.max(axis=0)
            pieces = [limbs.ink(limbs.cut(field, near, far, v['line_w'])), limbs.coloured(field, near, far, 'fur', 0.17, 0.05),
                      *(limbs.pen(np.array(toe) * out + low, 1.15 * v['line_w']) for toe in TOES)]
            for part, ahead in zip(pieces, (1.4, 1.5, 1.6, 1.6)):
                part.mesh.verts = part.mesh.verts - [0, ahead, 0]
                part.faced = 1.1 * v['hip_w'] + v['foot_w']
                self.add('feet', part, self.rigid(part.mesh, f'foot.{name}'))

    def waist(self, spin: float) -> list[Part]:
        """The outline from the trousers over the belt to the vest runs through, without a step where one ends.

        It is drawn for the viewer: as wide as the body looks when it is turned by `spin`.
        """
        v, f, tall = self.v, self.figure, self.v['torso_h']
        if v['belt'] < 0.5 or v['trousers'] < 0.5:
            return []
        belt = min(0.62, 0.14 * tall)
        z = np.arange(-0.7, belt + 0.7, 0.02)
        legs = np.vstack([part.mesh.verts for part, *_ in self.parts['legs'] if part.colour != 'ink'])
        heights = np.round((legs[:, 2] - self.hip) / 0.1).astype(int)
        steps = [k for k in range(-8, 1) if (heights == k).any()]
        wide = np.interp(z, [0.1 * k for k in steps], [np.abs(legs[heights == k, 0]).max() for k in steps])
        body = f.body_width(np.maximum(z, 0) / tall) * (1 - (1 - looks(spin, 0.8)) * smooth(0.1, belt + 0.45, z))
        wide = np.where(z > -0.04, np.maximum(np.where(z < 0.02, wide, 0), body + 0.05), wide)
        wide = np.where(z >= min(0.55, 0.13 * tall), body + 0.07, wide)
        near = np.lib.stride_tricks.sliding_window_view(np.pad(wide, 6, mode='edge'), 13).max(axis=1)
        wide = np.maximum(wide, blurred(near, 5))
        under = np.interp(z, [0.1 * k for k in steps], [np.abs(legs[heights == k, 0]).max() for k in steps])
        wide = under - 0.25 + (wide - under + 0.25) * smooth(-0.70, -0.05, z)  # it runs out behind the line of the trousers
        wide = wide - 0.12 * smooth(belt + 0.25, belt + 0.70, z)  # and behind the line of the vest
        mesh = shapes.loft(self.hip + z, wide, 0.8 * wide, 2.2, cols=160)
        mesh.tone = np.zeros(len(mesh.verts))
        mesh.form, mesh.rim = np.full(len(mesh.verts), 0.35), np.full(len(mesh.verts), -1.0)
        return [Part(mesh, 'ink', shell=False, ahead=-6.0, faced=1.1 * v['hip_w'])]

    def cheeks(self, share: Array) -> Array:
        """How much wider or narrower the head is than its plain form; 0 is the chin."""
        return 1.02 - 0.09 * smooth(0.40, 0.90, share)

    def tufts(self, spin: float) -> list[Part]:
        """The fur of the cheeks, drawn for the viewer: it grows out of the edge the head has when it is turned by `spin`."""
        v, f = self.v, self.figure
        size, a = v['tuft'], np.radians(spin)
        if size < 0.05:
            return []
        seen = looks(spin, 0.85)

        def edge(share: Array | float) -> Array:
            return seen * f.head_width(np.asarray(share) * v['head_h']) * self.cheeks(np.asarray(share))

        parts, back = [], shapes.matrix(shift=(0, -FORWARD, 0)) @ shapes.matrix(yaw=-spin) @ f.head
        for side in (-1, 1):
            near = 1 - 0.8 * side * np.sin(a)  # longer on the cheek that is turned to the viewer
            forms = []
            for share, long in ((0.47, 1.0), (0.36, 0.9)):
                z, x = share * v['head_h'], side * float(edge(share))
                tip = np.array([x + side * 0.50 * size * long * near, z - 0.38 * size])
                top, low = np.array([x - side * 0.26, z + 0.75 * size]), np.array([x - side * 0.22, z - 0.50 * size])
                upper = shapes.spline([top, (top + tip) / 2 + [-side * 0.10 * size, -0.06 * size], tip], 24)
                lower = shapes.spline([tip, (low + tip) / 2 + [-side * 0.04 * size, -0.10 * size], low], 24)
                forms.append(limbs.closed(np.vstack([upper, lower[1:], [[x - side * 0.5, z]]])))

            def fur(p: Array, side: int = side, forms: tuple = tuple(forms)) -> Array:
                inside = edge(np.clip(p[:, 1] / v['head_h'], 0, 1)) - side * p[:, 0]  # it ends just within the head
                return np.maximum(np.minimum(forms[0](p), forms[1](p)), inside - 0.03)

            def line(p: Array, side: int = side, near: float = near, forms: tuple = tuple(forms)) -> Array:
                inside = edge(np.clip(p[:, 1] / v['head_h'], 0, 1)) - side * p[:, 0]
                thick = v['line_w'] * (1 + 0.62 * side * v['line_swell'])
                thick = thick * (1 - 0.45 * np.clip(-inside / (0.5 * size * near), 0, 1))  # the pen lifts toward the tip
                return np.maximum(np.minimum(forms[0](p), forms[1](p)) - thick, inside + 0.10)

            middle = np.array([side * seen * v['head_w'], 0.42 * v['head_h']])
            low, high = middle - [1.6, 1.8 * size + 0.6], middle + [1.6, 1.8 * size + 0.6]
            colour = 'dark' if side > 0 and v['patch'] > 0.45 else 'fur'
            piece = Part(limbs.cut(fur, low, high), colour, shell=False, outer=False)
            if side > 0 and spin < 8:
                piece.mesh.tone = np.full(len(piece.mesh.verts), -0.3)  # away from the light, as the edge of the head there
            for part, away in ((limbs.ink(limbs.cut(line, low, high)), 0.05), (piece, 0.0)):
                part.mesh.verts = part.mesh.verts + [0, away - 0.90 * v['head_w'], 0]
                part.mesh = shapes.move(part.mesh, back)
                parts.append(part)
        return parts

    @staticmethod
    def ink(mesh: Mesh) -> Part:
        """A pen line."""
        mesh.tone = mesh.form = mesh.rim = np.zeros(len(mesh.verts))
        return Part(mesh, 'ink', shell=False, outer=False)

    def build_board(self) -> None:
        """The clipboard with a front and a back, one behind the other."""
        f = self.figure
        home = self.bones['board'][0]
        f.build_board(back=True)
        plate = f.groups['board'].parts[0].mesh
        o = plate.verts[plate.inside >= 1][: int(np.sum(plate.inside >= 1)) // 2]
        rows = [np.column_stack([o[:, 0] * k, np.full(len(o), y), o[:, 2] * k])
                for k, y in ((0.02, -0.15), (0.985, -0.15), (1, -0.12), (1, 0.12), (0.985, 0.15), (0.02, 0.15))]
        slab = outward(shapes.grid(np.stack(rows)))
        slab.verts = slab.verts + home
        self.add('board', Part(slab, 'board'), self.rigid(slab, 'board'))
        for group, turn in (('board', 0), ('board back', 180)):
            place = shapes.matrix(shift=home, yaw=turn)
            layer = 0.17
            for part in f.groups[group].parts:
                pieces = [part]
                if part.colour == 'steel':  # the clip has its own line
                    pieces.insert(0, self.ink(Mesh(rimmed(part.mesh, self.v['line_in']), part.mesh.normals, part.mesh.faces)))
                for piece in pieces:
                    layer += 0.006
                    piece.mesh.verts[:, 1] = -layer - 0.004 * np.maximum(0, -piece.mesh.normals[:, 1])
                    mesh = shapes.move(piece.mesh, place)
                    self.add('board', Part(mesh, piece.colour, False, False), self.rigid(mesh, 'board'))

    def shoulder(self, side: int) -> Array:
        """The joint of an arm; `side` is -1 on the left and 1 on the right."""
        return np.array([side * 0.90 * self.v['shoulder_w'], 0.0, self.hip + 0.735 * self.v['torso_h']])

    def vest_side(self, side: int, view: Array) -> Array:
        """The edge a sleeve comes out of, in the picture: the armhole, and below it the side of the body.

        Args:
            side: -1 on the left and 1 on the right.
            view: How the chest is moved and turned toward the viewer.
        """
        hole = self.armhole(side)
        hole = shapes.apply_all(view, hole[hole[:, 1] <= 0.01])[:, [0, 2]]
        turn = np.linspace(0, 2 * np.pi, 120, endpoint=False)
        ring = np.column_stack([np.sign(np.cos(turn)) * np.abs(np.cos(turn)) ** (2 / 2.2),
                                0.8 * np.sign(np.sin(turn)) * np.abs(np.sin(turn)) ** (2 / 2.2)])
        below = []
        for share in np.linspace(0.05, 0.53, 25):
            wide = float(self.figure.body_width(share)) + 0.07
            points = shapes.apply_all(view, np.column_stack([wide * ring, np.full(120, self.hip + share * self.v['torso_h'])]))
            below.append(points[np.argmax(side * points[:, 0])][[0, 2]])
        below = np.array(below)
        edge = np.vstack([below[below[:, 1] < hole[:, 1].min()], hole])
        edge = edge[np.argsort(edge[:, 1])]
        z = np.arange(edge[0, 1], edge[-1, 1] - 0.15, 0.02)  # without the corner at the top
        x = np.interp(z, edge[:, 1], edge[:, 0])
        above = np.arange(1, 50)
        z, x = np.append(z, z[-1] + 0.02 * above), np.append(x, x[-1] + (x[-1] - x[-16]) / 15 * above)
        return np.column_stack([blurred(x, 9), z])

    def armhole(self, side: int, count: int = 48) -> Array:
        """The edge of the vest a sleeve comes out of, all the way round, on the surface of the body."""
        v, f = self.v, self.figure
        turn = np.linspace(0, 2 * np.pi, count, endpoint=False)
        share = 0.7175 + 0.1875 * np.cos(turn)
        y = -1.12 * np.sin(turn)
        wide = f.body_width(share) + 0.07
        x = wide * np.maximum(0, 1 - np.abs(y / (0.8 * wide)) ** 2.2) ** (1 / 2.2)
        return np.column_stack([side * x, y, self.hip + share * v['torso_h']])


def armature(marshal: Marshal) -> bpy.types.Object:
    """Create the skeleton."""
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
    bpy.ops.object.mode_set(mode='OBJECT')
    thing.show_in_front = True
    return thing


def place(thing: bpy.types.Object, name: str, matrix: Array) -> None:
    """Put a held thing at a place in the space of the figure."""
    thing.pose.bones[name].matrix = Matrix(np.asarray(matrix, float).tolist())
    bpy.context.view_layer.update()


def turn(thing: bpy.types.Object, name: str, matrix: Array, shift: Sequence[float] = (0, 0, 0)) -> None:
    """Turn a bone about its joint; the turn is given along the axes of the standing figure."""
    bone = thing.pose.bones[name]
    rest = bone.bone.matrix_local.to_3x3()
    spin = rest.inverted() @ Matrix(np.asarray(matrix, float)[:3, :3].tolist()) @ rest
    bone.matrix_basis = Matrix.Translation(rest.inverted() @ Vector(shift)) @ spin.to_4x4()
