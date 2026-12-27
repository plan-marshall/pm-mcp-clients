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

import limbs  # noqa: E402
import look  # noqa: E402
import marks  # noqa: E402
import model  # noqa: E402
import render  # noqa: E402
import shapes  # noqa: E402
from figure import LIGHT  # noqa: E402
from scene import Scene  # noqa: E402
from shapes import Array  # noqa: E402

HERE = Path(__file__).resolve().parent
HEAD = 4.0  # how far the head is drawn before where it is
ELBOW_OUT, WRIST_OUT = 0.6, 1.6  # how far before the shoulder both joints are, seen when the figure turns
EAR_BACK = 2.4  # how far an ear stays behind the line round the head when the figure turns
ARM, ARM_FRONT = 3.2, 11.0  # how far before the body an arm is drawn, and one that lies over the head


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


def faced(mesh: shapes.Mesh, spin: float) -> None:
    """Keep a drawn part facing the viewer when the figure is turned: a little wider on the near side, narrower on the far."""
    middle = np.array([0, -model.FORWARD, 0])
    back = shapes.matrix(yaw=-spin)[:3, :3]
    verts = mesh.verts - middle
    x, turned = verts[:, 0], np.sin(np.radians(spin))
    verts[:, 0] = x * (1 - 0.22 * turned * np.clip(x, -1, 1)) + 0.6 * turned * np.clip(1 - (x / 3.5) ** 2, 0, 1)
    mesh.verts, mesh.normals = verts @ back.T + middle, mesh.normals @ back.T


def dress(marshal: model.Marshal, bones: bpy.types.Object, skin: Skin, scene: Scene, ink: bool = True, spin: float = 0.0) -> None:
    """Hang all parts on the skeleton, each with its line.

    The fur of the cheeks and the brim of the hat are drawn for the viewer and keep facing them when the figure is turned
    by `spin`, as a cartoon does it.

    The camera looks along `y` without perspective, so a part can be moved toward it unseen. A drawing puts the head over
    the collar; here it comes forward by that much, and its line stays whole.
    """
    v = marshal.v
    near = {'head': HEAD, 'hat': HEAD, 'star': HEAD, 'board': scene.board_over, 'legs': -3.0, 'holster': 0.9}
    for group, parts in marshal.build().items():
        base = -near.get(group, 0.0) if ink else 0.0
        for number, (part, weights, live) in enumerate(parts):
            front = base - (part.ahead if ink else 0) + (abs(np.sin(np.radians(spin))) * EAR_BACK if part.ear else 0)
            mesh, name = part.mesh, f'{group} {number}'
            if spin and part.faced:
                faced(mesh, spin)

            def hang(title: str, verts: Array, faces: Array, material: bpy.types.Material, kept: shapes.Mesh | None,
                     away: float, soft: bool = False) -> None:
                _thing(title, verts, faces, material, kept, weights, bones, soft, away)

            skin.alive = 'yes' if live else ''
            hang(name, mesh.verts, mesh.faces, skin.material(part.colour, tuple(mesh.marks)), mesh, front, True)
            skin.alive = ''
            if not ink or part.colour == 'cream':
                continue
            if (part.shell or part.outer) and not any(mesh is one for one in marshal.quiet):
                width = 0.88 * v['line_w'] if part.outer else v['line_in']
                if group == 'head' and part.outer:  # the line round the head lies over ears and collar
                    whole = skin.swollen(mesh, v['line_w'], whole=True)
                    hang(f'{name} round', whole, mesh.faces, skin.material('ink', ()), None, front + (0.45 if mesh.flat else 0.75))
                if mesh.flat and group != 'head':
                    hang(f'{name} line', skin.swollen(mesh, width) + [0, 1.6 * v['line_in'], 0], mesh.faces, skin.material('ink', ()), None, front)
                elif live:  # a form with dents: its line is the whole form, larger and farther back
                    hang(f'{name} line', skin.swollen(mesh, width, whole=True), mesh.faces, skin.material('ink', ()), None, front + 0.7)
                elif not mesh.flat:
                    hang(f'{name} line', skin.swollen(mesh, width), mesh.faces[:, ::-1], skin.shell(), None, front)
            if part.outer:
                hang(f'{name} outline', skin.swollen(mesh, v['line_w'], whole=True), mesh.faces, skin.material('ink', ()), None, model.FAR)


def draw_arms(marshal: model.Marshal, bones: bpy.types.Object, skin: Skin, scene: Scene, spin: float = 0.0) -> None:
    """Draw both arms over the joints of the skeleton, as they lie in the picture once the figure is turned by `spin`."""
    v, around = marshal.v, shapes.matrix(yaw=spin)
    chest = around @ _space(bones, 'chest')
    for side, arm in ((-1, scene.left), (1, scene.right)):
        hole = marshal.armhole(side)
        hole = shapes.apply_all(chest, hole[hole[:, 1] <= 0.01])[:, [0, 2]]
        shoulder = shapes.apply(chest, marshal.bones[f'arm.{model.SIDES[side]}'][0])[[0, 2]]
        elbow, wrist = (shapes.apply(around, np.array([x, -out, z]))[[0, 2]] for (x, z), out in ((arm.elbow, ELBOW_OUT), (arm.at, WRIST_OUT)))
        drawn = limbs.sleeve(shoulder, elbow, wrist, hole, side, v['arm_w'], v['line_w'])
        drawn += limbs.paw(arm.shape, wrist, arm.turn, arm.flip, 1.1 * arm.size * v['paw'], v['line_w'])
        for one in drawn:
            before = arm.front or arm.paw_front and one.name.startswith(('paw', 'cuff'))
            one.part.mesh.verts = one.part.mesh.verts + [0, -(ARM_FRONT if before else ARM) - 0.12 * one.layer, 0]
            skin.part(f'arm {side} {one.name}', one.part, 0.0)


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
    bpy.context.view_layer.update()
    if scene.board:
        spot, turn, size = scene.board
        rest = np.array(bones.data.bones['board'].matrix_local)
        home = shapes.matrix(shift=-marshal.bones['board'][0])
        model.place(bones, 'board', shapes.matrix(shift=spot, yaw=turn[0], roll=turn[1], pitch=turn[2], scale=size) @ home @ rest)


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
    found = {}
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
    dress(marshal, bones, skin, scene, view == 'drawing', job.get('spin', 0))
    away = [name for name, there in (('board ', scene.board), ('star ', scene.star), ('holster ', scene.holster)) if not there]
    for thing in [t for t in bpy.data.objects if t.name.startswith(tuple(away))]:
        bpy.data.objects.remove(thing)
    pose(marshal, bones, scene)
    draw_arms(marshal, bones, skin, scene, job.get('spin', 0))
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
