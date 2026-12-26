"""Draw the marshal from its skeleton: as a drawing, as a clay figure, or with its bones.

    blender -b --factory-startup --python stage.py -- --jobs jobs.json

A job is `{"scene": name, "out": file, "high": px, "view": "drawing" | "clay" | "bones", "spin": degrees, "blend": file}`.
"""

import argparse
import importlib.util
import json
import sys
from pathlib import Path

import bpy
import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
sys.dont_write_bytecode = True

import look  # noqa: E402
import marks  # noqa: E402
import model  # noqa: E402
import render  # noqa: E402
import shapes  # noqa: E402
from figure import LIGHT  # noqa: E402
from scene import Scene  # noqa: E402
from shapes import Array  # noqa: E402

HERE = Path(__file__).resolve().parent
CURLS = {  # how far a finger bends at its two joints: index, middle, small, thumb; then how far the fingers spread
    'relax': ((22, 30), (26, 34), (32, 38), (12, 18), 0),
    'open': ((2, 4), (0, 2), (2, 6), (-6, 2), 8),
    'flat': ((4, 4), (4, 4), (6, 6), (4, 6), 0),
    'fist': ((82, 88), (84, 88), (84, 88), (38, 48), 0),
    'point': ((2, 4), (84, 88), (86, 88), (42, 50), 0),
    'grip': ((58, 62), (62, 64), (66, 66), (14, 30), 0),
    'chin': ((8, 16), (84, 88), (86, 88), (-34, 0), 0),
    'thumb': ((84, 88), (86, 88), (88, 88), (-16, -10), 0),
    'cup': ((16, 22), (18, 24), (20, 28), (4, 14), 0),
}


class Skin(look.Look):
    """The look of the drawing on a surface that bends: the shade follows from where the surface points now."""

    alive = ''  # 'yes' for a part that bends, 'paw' for a paw, which has a stronger rim and shade

    def material(self, colour: str, marks: tuple[str, ...]) -> bpy.types.Material:
        if not self.alive:
            return super().material(colour, marks)
        key = f'{colour} skin {self.alive}'
        if key not in self.materials:
            plain = '+'.join((colour, *marks))
            kept = self.materials.pop(plain, None)  # the still parts of this colour keep their own
            made = super().material(colour, marks)
            self.materials.pop(plain)
            if kept:
                self.materials[plain] = kept
            made.name = key
            self.enliven(made)
            self.materials[key] = made
        return self.materials[key]

    def enliven(self, material: bpy.types.Material) -> None:
        """Replace the stored numbers by ones that follow from the surface."""
        nodes, links = material.node_tree.nodes, material.node_tree.links
        normal = nodes.new('ShaderNodeNewGeometry').outputs['Normal']

        def math(kind: str, *inputs) -> bpy.types.NodeSocket:
            node = nodes.new('ShaderNodeMath')
            node.operation = kind
            for slot, value in zip(node.inputs, inputs):
                if isinstance(value, (int, float)):
                    slot.default_value = value
                else:
                    links.new(value, slot)
            return node.outputs[0]

        def toward(way: Array) -> bpy.types.NodeSocket:
            node = nodes.new('ShaderNodeVectorMath')
            node.operation = 'DOT_PRODUCT'
            links.new(normal, node.inputs[0])
            node.inputs[1].default_value = tuple(way)
            return node.outputs['Value']

        aside = toward(np.array([0.50, 0.0, -0.87]))
        place = nodes.new('ShaderNodeNewGeometry')
        noise = nodes.new('ShaderNodeTexNoise')
        noise.inputs['Scale'].default_value = 1.3
        links.new(place.outputs['Position'], noise.inputs['Vector'])
        wave = math('MULTIPLY_ADD', noise.outputs[0], 0.22, -0.11)
        cut = (0.55 if self.alive == 'paw' else 0.80) - 0.45 * (self.v['shade'] - 0.5)
        tone = math('MULTIPLY', math('ADD', math('SUBTRACT', cut, aside), wave), 2.6)
        tone = math('MAXIMUM', math('MINIMUM', tone, 0.3), -1.2 if self.alive == 'paw' else -0.35)
        facing = toward(np.array([0.0, -1.0, 0.0]))
        lit = math('MULTIPLY', math('ADD', toward(np.array([-0.55, 0.0, 0.83])), -0.35), 0.12)
        rim = math('SUBTRACT', 0.40, facing) if self.alive == 'paw' else math('MINIMUM', math('SUBTRACT', 0.20, facing), lit)
        numbers = {'tone': tone, 'form': toward(LIGHT), 'rim': rim}
        for node in [n for n in nodes if n.type == 'ATTRIBUTE']:
            if node.attribute_name in numbers:
                for link in list(node.outputs['Fac'].links):
                    links.new(numbers[node.attribute_name], link.to_socket)


def _thing(name: str, verts: Array, faces: Array, material: bpy.types.Material, mesh: shapes.Mesh | None,
           weights: model.Weights, bones: bpy.types.Object, soft: bool, behind: float = 0, most: str = '') -> bpy.types.Object:
    """Create an object that the skeleton moves."""
    look._object(name, verts, faces, material, mesh)
    made = bpy.data.objects[name]
    if soft:
        made.data.polygons.foreach_set('use_smooth', np.ones(len(faces), dtype=bool))
    for bone, strong in weights.items():
        group = made.vertex_groups.new(name=bone)
        if np.all(strong > 0.999):
            group.add(range(len(verts)), 1.0, 'REPLACE')
            continue
        for step in np.unique(np.round(strong, 2)):
            if step > 0:
                group.add(np.flatnonzero(np.round(strong, 2) == step).tolist(), float(step), 'REPLACE')
    follow = made.modifiers.new('skeleton', 'ARMATURE')
    follow.object = bones
    made.parent = bones
    if behind:
        back = made.modifiers.new('behind', 'DISPLACE')
        back.direction, back.space, back.mid_level, back.strength = 'Y', 'GLOBAL', 0.0, behind
        back.vertex_group = most
    return made


def dress(marshal: model.Marshal, bones: bpy.types.Object, skin: Skin, scene: Scene, ink: bool = True) -> None:
    """Hang all parts on the skeleton, each with its line.

    The camera looks along `y` without perspective, so a part can be moved toward it unseen. A drawing puts the head over
    the collar and a paw over the sleeve; here they come forward by that much, and their lines stay whole.
    """
    v = marshal.v
    near = {'head': 1.2, 'hat': 1.2, 'star': 1.2, 'board': scene.board_over, 'paw.L': scene.left.over, 'paw.R': scene.right.over}
    for group, parts in marshal.build().items():
        lower = f'forearm.{group[-1]}' if group.startswith('sleeve') else ''
        for number, (part, weights, live) in enumerate(parts):
            mesh, name = part.mesh, f'{group} {number}'
            front = 0.0 if not ink else -near.get(group, 0.0)
            if lower and lower in weights and ink:
                front = -1.4
            most = lower if lower in weights else ''

            def hang(title: str, verts: Array, faces: Array, material: bpy.types.Material, kept: shapes.Mesh | None,
                     away: float, soft: bool = False) -> None:
                _thing(title, verts, faces, material, kept, weights, bones, soft, away, most if away == front else '')

            skin.alive = 'paw' if group.startswith('paw') else 'yes' if live else ''
            hang(name, mesh.verts, mesh.faces, skin.material(part.colour, tuple(mesh.marks)), mesh, front, True)
            skin.alive = ''
            if not ink or part.colour == 'cream':
                continue
            if group.startswith('paw'):
                if part.outer:  # one line round the whole paw, and a fine one where its fingers lie over each other
                    hang(f'{name} round', skin.swollen(mesh, v['line_w'], whole=True), mesh.faces, skin.material('ink', ()), None, front + 1.3)
                    hang(f'{name} line', skin.swollen(mesh, 0.6 * v['line_in']), mesh.faces[:, ::-1], skin.shell(), None, front + 0.10)
            elif (part.shell or part.outer) and not any(mesh is one for one in marshal.quiet):
                width = 0.88 * v['line_w'] if part.outer else v['line_in']
                if mesh.flat:
                    hang(f'{name} line', skin.swollen(mesh, width) + [0, 1.6 * v['line_in'], 0], mesh.faces, skin.material('ink', ()), None, front)
                else:
                    if group == 'head' and part.outer:  # the line round the head lies over ears and collar
                        hang(f'{name} round', skin.swollen(mesh, v['line_w'], whole=True), mesh.faces, skin.material('ink', ()), None, front + 0.75)
                    hang(f'{name} line', skin.swollen(mesh, width), mesh.faces[:, ::-1], skin.shell(), None, front)
            if part.outer:
                hang(f'{name} outline', skin.swollen(mesh, v['line_w'], whole=True), mesh.faces, skin.material('ink', ()), None, model.FAR)


def _spin(turn: tuple[float, float, float]) -> Array:
    return shapes.matrix(yaw=turn[0], roll=turn[1], pitch=turn[2])


def _space(bones: bpy.types.Object, name: str) -> Array:
    """How a bone has moved from where it stands."""
    bone = bones.pose.bones[name]
    return np.array(bone.matrix @ bone.bone.matrix_local.inverted())


def pose(marshal: model.Marshal, bones: bpy.types.Object, scene: Scene) -> None:
    """Move the bones as the scene says."""
    for name in ('root', 'spine', 'chest', 'head'):
        model.turn(bones, name, _spin(getattr(scene, name)))
    model.turn(bones, 'hat', _spin(scene.hat), scene.hat_shift)
    for side, name, up in ((-1, 'L', scene.shoulders[0]), (1, 'R', scene.shoulders[1])):
        model.turn(bones, f'shoulder.{name}', shapes.matrix(roll=-side * up))
    bpy.context.view_layer.update()
    board = np.eye(4)
    if scene.board:
        spot, turn, size = scene.board
        rest = np.array(bones.data.bones['board'].matrix_local)
        board = shapes.matrix(shift=spot, yaw=turn[0], roll=turn[1], pitch=turn[2], scale=size)
        home = shapes.matrix(shift=-marshal.bones['board'][0])
        model.place(bones, 'board', board @ home @ rest)
    for side, name in model.SIDES.items():
        paw = scene.left if side < 0 else scene.right
        moved = {'chest': _space(bones, 'chest'), 'head': _space(bones, 'head'), 'board': board, 'world': np.eye(4)}[
            paw.space if paw.at else 'chest']
        chest = moved if not paw.at else _space(bones, 'chest')
        at = paw.at or (side * 3.05, -0.75, marshal.hip + 0.55)
        aim = np.array(paw.aim if paw.at else (-side * 0.10, -0.12, -1.0), float)
        back = np.array(paw.back if paw.at else (side * 0.80, -0.60, 0.0), float)
        if paw.space != 'world':
            aim, back = (moved[:3, :3] @ way for way in (aim, back))
        aim /= np.linalg.norm(aim)
        back -= aim * (back @ aim)
        back /= np.linalg.norm(back)
        fore0, thumb0, back0 = marshal.axes[side]
        hand = np.sign(np.linalg.det(np.column_stack([fore0, thumb0, back0])))
        turned = np.column_stack([aim, hand * np.cross(back, aim), back]) @ np.column_stack([fore0, thumb0, back0]).T
        rest = np.array(bones.data.bones[f'paw_handle.{name}'].matrix_local)
        whole = np.eye(4)
        whole[:3, :3] = turned @ rest[:3, :3]
        whole[:3, 3] = shapes.apply(moved, at)
        model.place(bones, f'paw_handle.{name}', whole)
        away = np.array(paw.elbow or (side * 0.75, 0.45, -0.8), float)
        middle = shapes.apply(chest, marshal.bones[f'arm.{name}'][0])
        pole = np.array(bones.data.bones[f'elbow_handle.{name}'].matrix_local)
        pole[:3, 3] = (middle + whole[:3, 3]) / 2 + 6 * away / np.linalg.norm(away)
        model.place(bones, f'elbow_handle.{name}', pole)
        *fingers, spread = CURLS[paw.curl]
        for finger, bends in zip(('index', 'middle', 'small', 'thumb'), fingers):
            for joint, bend in enumerate(bends, 1):
                axis = thumb0 if finger != 'thumb' else fore0 * 0.45 + thumb0 * 0.2 + back0 * 0.35 * hand
                axis = axis / np.linalg.norm(axis)
                way = np.cross(axis, fore0) @ back0  # bend toward the inside of the paw
                turn = _about(axis, -np.sign(way or 1) * bend)
                if joint == 1 and spread and finger in ('index', 'small'):
                    turn = _about(back0, (1 if finger == 'index' else -1) * spread * hand) @ turn
                model.turn(bones, f'{finger}.{joint}.{name}', turn)
            if finger in {'point': ('index',), 'chin': ('index',), 'thumb': ('thumb',)}.get(paw.curl, ()):  # what shows is drawn longer
                bones.pose.bones[f'{finger}.1.{name}'].scale = (1.0, 1.15, 1.0)
    bpy.context.view_layer.update()


def _about(axis: Array, degrees: float) -> Array:
    x, y, z = axis
    a = np.radians(degrees)
    k = np.array([[0, -z, y], [z, 0, -x], [-y, x, 0]])
    return np.eye(3) + np.sin(a) * k + (1 - np.cos(a)) * k @ k


def clay(bones: bool) -> None:
    """Show the bare form in one grey, and the bones on top if asked."""
    grey = bpy.data.materials.new('clay')
    grey.use_nodes = True
    nodes, links = grey.node_tree.nodes, grey.node_tree.links
    nodes.clear()
    normal, dot = nodes.new('ShaderNodeNewGeometry'), nodes.new('ShaderNodeVectorMath')
    dot.operation = 'DOT_PRODUCT'
    links.new(normal.outputs['Normal'], dot.inputs[0])
    dot.inputs[1].default_value = tuple(LIGHT)
    ramp = nodes.new('ShaderNodeMapRange')
    ramp.inputs['From Min'].default_value, ramp.inputs['From Max'].default_value = -0.8, 1.0
    ramp.inputs['To Min'].default_value, ramp.inputs['To Max'].default_value = 0.10, 0.72
    glow, out = nodes.new('ShaderNodeEmission'), nodes.new('ShaderNodeOutputMaterial')
    links.new(dot.outputs['Value'], ramp.inputs['Value'])
    links.new(ramp.outputs[0], glow.inputs['Color'])
    links.new(glow.outputs[0], out.inputs['Surface'])
    for thing in [t for t in bpy.data.objects if t.type == 'MESH']:
        if thing.name.endswith(('line', 'outline')):
            bpy.data.objects.remove(thing)
        else:
            thing.data.materials.clear()
            thing.data.materials.append(grey)
    if not bones:
        return
    paints = {}
    for name, code in (('body', (0.02, 0.25, 0.9, 1)), ('arm', (0.95, 0.25, 0.02, 1)), ('finger', (0.95, 0.75, 0.02, 1)), ('edge', (0, 0, 0, 1))):
        paint = bpy.data.materials.new(name)
        paint.use_nodes = True
        paint.node_tree.nodes.clear()
        glow, out = paint.node_tree.nodes.new('ShaderNodeEmission'), paint.node_tree.nodes.new('ShaderNodeOutputMaterial')
        glow.inputs['Color'].default_value = code
        paint.node_tree.links.new(glow.outputs[0], out.inputs['Surface'])
        paints[name] = paint
    skeleton = bpy.data.objects['skeleton']
    for bone in skeleton.pose.bones:
        if 'handle' in bone.name or bone.name == 'board':
            continue
        a, b = (np.array(skeleton.matrix_basis @ end) for end in (bone.head, bone.tail))
        kind = 'finger' if '.1.' in bone.name or '.2.' in bone.name else 'arm' if bone.name[:3] in ('arm', 'for', 'han', 'sho') else 'body'
        thick = 0.045 if kind == 'finger' else 0.10
        for paint, extra, near in ((paints['edge'], 0.03, 80.0), (paints[kind], 0.0, 82.0)):
            stick = shapes.tube([a, a + (b - a) * 0.2, b], [0.4 * thick + extra, 1.4 * thick + extra, 0.35 * thick + extra], count=16, cols=10)
            look._object(f'{bone.name} stick {near}', stick.verts - [0, near, 0], stick.faces, paint)
            joint = shapes.ellipsoid(a, [1.5 * thick + extra] * 3, rows=12, cols=16)
            look._object(f'{bone.name} joint {near}', joint.verts - [0, near + 0.5, 0], joint.faces, paint)


def scenes(folders: list[Path]) -> dict[str, Scene]:
    """Read every scene by its name."""
    found = {'stand': Scene()}
    for folder in folders:
        for file in sorted(folder.glob('*.py')):
            spec = importlib.util.spec_from_file_location(f'scene_{file.stem}', file)
            module = importlib.util.module_from_spec(spec)
            spec.loader.exec_module(module)
            found[file.stem.replace('_', '-')] = module.SCENE
    return found


def draw(values: dict[str, float], scene: Scene, job: dict) -> None:
    """Draw one picture."""
    stage = render.scene(job.get('high', 900))
    marshal = model.Marshal(values, scene.face)
    bones = model.armature(marshal)
    view = job.get('view', 'drawing')
    skin = Skin(values)
    dress(marshal, bones, skin, scene, view == 'drawing')
    away = [name for name, there in (('board ', scene.board), ('star ', scene.star), ('holster ', scene.holster)) if not there]
    for thing in [t for t in bpy.data.objects if t.name.startswith(tuple(away))]:
        bpy.data.objects.remove(thing)
    pose(marshal, bones, scene)
    bones.rotation_euler = (0, 0, np.radians(job.get('spin', 0)))
    if view == 'drawing':
        for number, part in enumerate(marks.build(scene.marks)):
            skin.part(f'mark {number}', part, -model.FAR)
    else:
        clay(view == 'bones')
    stage.camera.data.ortho_scale = render.FRAME[1] * 1.16
    stage.camera.location = (0, -2500, render.FRAME[1] * 0.58 - 0.95)
    stage.render.filepath = job['out']
    bpy.ops.render.render(write_still=True)
    if job.get('blend'):
        ready(bones)
        bpy.ops.wm.save_as_mainfile(filepath=job['blend'])


def ready(bones: bpy.types.Object) -> None:
    """Let the file open as the drawing, seen by the camera, with the handles of the paws ready to be pulled."""
    bpy.context.view_layer.objects.active = bones
    bones.select_set(True)
    bpy.ops.object.mode_set(mode='POSE')
    for screen in bpy.data.screens:
        for area in (area for area in screen.areas if area.type == 'VIEW_3D'):
            view = area.spaces.active
            view.shading.type = 'RENDERED'
            view.region_3d.view_perspective = 'CAMERA'


def main(arguments: list[str]) -> None:
    """Read the command line and draw."""
    parser = argparse.ArgumentParser(prog='stage.py', description=__doc__)
    parser.add_argument('--jobs', type=Path, required=True)
    parser.add_argument('--scenes', type=Path, action='append', default=[])
    options = parser.parse_args(arguments)
    values = json.loads((HERE / 'marshal.json').read_text(encoding='utf-8'))['values']
    known = scenes(options.scenes)
    for job in json.loads(options.jobs.read_text(encoding='utf-8')):
        draw(values, known[job['scene']], job)


if __name__ == '__main__':
    main(sys.argv[sys.argv.index('--') + 1 :] if '--' in sys.argv else [])
