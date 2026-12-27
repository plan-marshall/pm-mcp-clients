"""Draw the marshal in his poses, without a window.

    blender -b --factory-startup --python-exit-code 1 --python stage.py -- --pose welcome --out welcome.png

`--blend marshal.blend` also saves the figure as a file of Blender, to look at it there. Several pictures go into one run
with `--jobs jobs.json`, a list of `{"pose": name, "out": file}`, each with these if wanted: `"high"`, the height in px;
`"frame"`, what the camera sees, as `[left, low, wide, high]` in units of the figure; `"spin"`, the whole figure turned by
that many degrees; `"values"`, the values of another candidate; `"whole"`, to fail when an edge of the picture cuts the
figure or its line has a gap; `"blend"`.
"""

import argparse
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
import shapes  # noqa: E402
import traits  # noqa: E402
from figure import LIGHT, Part  # noqa: E402
from scene import Scene, poses  # noqa: E402
from shapes import Array  # noqa: E402

HERE = Path(__file__).resolve().parent
MARSHAL = json.loads((HERE / 'marshal.json').read_text(encoding='utf-8'))['values']
FRAME = (-8.13, -0.95, 16.26, 16.26)  # what the camera sees when a job does not say it
HEAD = 4.0  # how far the head is drawn before where it is
ELBOW_OUT, WRIST_OUT = 0.6, 1.6  # how far before the shoulder both joints are, seen when the figure turns
EAR_BACK = 2.4  # how far an ear stays behind the line round the head when the figure turns
ARM, ARM_FRONT = 3.2, 11.0  # how far before the body an arm is drawn, and one that lies over the head


class Skin(look.Look):
    """The look of the drawing on a surface that bends: the shade follows from where the surface points now."""

    alive = False

    def material(self, colour: str, marks: tuple[str, ...]) -> bpy.types.Material:
        if not self.alive:
            return super().material(colour, marks)
        key = f'{colour} skin'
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
        cut = 0.80 - 0.45 * (self.v['shade'] - 0.5)
        tone = math('MULTIPLY', math('ADD', math('SUBTRACT', cut, aside), wave), 2.6)
        tone = math('MAXIMUM', math('MINIMUM', tone, 0.3), -0.35)
        facing = toward(np.array([0.0, -1.0, 0.0]))
        lit = math('MULTIPLY', math('ADD', toward(np.array([-0.55, 0.0, 0.83])), -0.35), 0.12)
        rim = math('MINIMUM', math('SUBTRACT', 0.20, facing), lit)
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


def faced(part: Part, spin: float, ahead: float) -> None:
    """Keep a drawn part facing the viewer when the figure is turned; its middle slides toward where the figure looks."""
    mesh, middle, turned = part.mesh, np.array([0, -ahead, 0]), np.sin(np.radians(spin))
    back = shapes.matrix(yaw=-spin)[:3, :3]
    verts = mesh.verts - middle
    x = verts[:, 0]
    uneven = 0.22 if part.faced == model.HAT else 0  # the brim is a little wider on the near side, narrower on the far
    verts[:, 0] = x * (1 - uneven * turned * np.clip(x, -1, 1)) + 0.6 * turned * np.clip(1 - (x / part.faced) ** 2, 0, 1)
    mesh.verts, mesh.normals = verts @ back.T + middle, mesh.normals @ back.T


def dress(marshal: model.Marshal, bones: bpy.types.Object, skin: Skin, scene: Scene, spin: float = 0.0) -> None:
    """Hang all parts on the skeleton, each with its line.

    The fur of the cheeks and the brim of the hat are drawn for the viewer and keep facing them when the figure is turned
    by `spin`, as a cartoon does it.

    The camera looks along `y` without perspective, so a part can be moved toward it unseen. A drawing puts the head over
    the collar; here it comes forward by that much, and its line stays whole.
    """
    v = marshal.v
    near = {'head': HEAD, 'hat': HEAD, 'star': HEAD, 'board': scene.board.over if scene.board else 0, 'legs': -3.0, 'holster': 0.9}
    built = marshal.build()
    built['head'] += [(part, marshal.rigid(part.mesh, 'head'), False) for part in marshal.tufts(spin + scene.head[0])]
    built['body'] += [(part, marshal.trunk(part.mesh.verts), False) for part in marshal.waist(spin)]
    for group, parts in built.items():
        base = -near.get(group, 0.0)
        for number, (part, weights, live) in enumerate(parts):
            front = base - part.ahead + (abs(np.sin(np.radians(spin))) * EAR_BACK if part.ear else 0)
            mesh, name = part.mesh, f'{group} {number}'
            if spin and part.faced:
                faced(part, spin, 0 if group in ('legs', 'feet', 'body', 'holster') else model.FORWARD)

            def hang(title: str, verts: Array, faces: Array, material: bpy.types.Material, kept: shapes.Mesh | None,
                     away: float, soft: bool = False) -> None:
                _thing(title, verts, faces, material, kept, weights, bones, soft, away)

            skin.alive = live
            hang(name, mesh.verts, mesh.faces, skin.material(part.colour, tuple(mesh.marks)), mesh, front, True)
            skin.alive = False
            if part.colour == 'cream':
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


def height_of(v: dict[str, float]) -> float:
    """How tall a candidate stands, from the feet to the top of the hat."""
    chin = v['leg_len'] + v['torso_h'] - v['sink']
    return chin + v['hat_z'] * v['head_h'] + (0.36 + 2.42 * v['hat_tall']) * v['hat_size']


def fit(v: dict[str, float], place: tuple[float, float]) -> tuple[float, float]:
    """Where a place of a pose lies on another candidate: poses are written for the marshal."""
    neck, his = (one['leg_len'] + one['torso_h'] for one in (v, MARSHAL))
    return place[0] * v['shoulder_w'] / MARSHAL['shoulder_w'], neck + (place[1] - his) * v['torso_h'] / MARSHAL['torso_h']


def draw_arms(marshal: model.Marshal, bones: bpy.types.Object, skin: Skin, scene: Scene, spin: float = 0.0) -> None:
    """Draw both arms over the joints of the skeleton, as they lie in the picture once the figure is turned by `spin`."""
    v, around = marshal.v, shapes.matrix(yaw=spin)
    chest = around @ _space(bones, 'chest')
    for side, arm in ((-1, scene.left), (1, scene.right)):
        hole = marshal.vest_side(side, chest)
        shoulder = shapes.apply(chest, marshal.shoulder(side))[[0, 2]]
        board = scene.board  # a paw at the clipboard is as far before the body as the clipboard, and stays with it
        by_it = board and np.hypot(arm.at[0] - board.at[0], arm.at[1] - board.at[2]) < 4.8 * board.size
        joints = ((fit(v, arm.elbow), ELBOW_OUT), (fit(v, arm.at), -board.at[1] if by_it else WRIST_OUT))
        elbow, wrist = (shapes.apply(around, np.array([x, -out, z]))[[0, 2]] for (x, z), out in joints)
        drawn = limbs.sleeve(shoulder, elbow, wrist, hole, side, v['arm_w'], v['line_w'], bare=v['shirt'] < 0.5)
        if spin:  # the fold starts in the bend of the elbow only where it is seen from the front
            drawn = [one for one in drawn if one.name != 'sleeve fold']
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
    for name in ('spine', 'chest', 'head'):
        model.turn(bones, name, _spin(getattr(scene, name)))
    model.turn(bones, 'hat', _spin(scene.hat), scene.hat_shift)
    bpy.context.view_layer.update()
    if scene.board:
        turn, size = scene.board.turn, scene.board.size
        x, z = fit(marshal.v, scene.board.at[::2])
        spot = (x, scene.board.at[1], z)
        rest = np.array(bones.data.bones['board'].matrix_local)
        home = shapes.matrix(shift=-marshal.bones['board'][0])
        model.place(bones, 'board', shapes.matrix(shift=spot, yaw=turn[0], roll=turn[1], pitch=turn[2], scale=size) @ home @ rest)


def camera(high: int, frame: tuple[float, float, float, float]) -> bpy.types.Scene:
    """An empty scene with flat colours and a camera without perspective."""
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s = bpy.context.scene
    s.render.engine = 'BLENDER_EEVEE'
    s.eevee.taa_render_samples = 32
    s.render.film_transparent = True
    s.render.filter_size = 1.2
    s.view_settings.view_transform = 'Standard'
    s.render.image_settings.file_format = 'PNG'
    s.render.image_settings.color_mode = 'RGBA'
    left, low, wide, tall = frame
    s.render.resolution_y = high
    s.render.resolution_x = round(high * wide / tall)
    eye = bpy.data.cameras.new('camera')
    eye.type = 'ORTHO'
    eye.clip_end = 5000
    eye.sensor_fit = 'VERTICAL'
    eye.ortho_scale = tall
    holder = bpy.data.objects.new('camera', eye)
    holder.rotation_euler = (np.pi / 2, 0, 0)
    holder.location = (left + wide / 2, -2500, low + tall / 2)
    s.collection.objects.link(holder)
    s.camera = holder
    return s


def draw(values: dict[str, float], scene: Scene, job: dict) -> None:
    """Draw one picture."""
    spin = job.get('spin', 0)
    share = height_of(values) / height_of(MARSHAL)
    stage = camera(job.get('high', 900), job.get('frame', tuple(share * side for side in FRAME)))
    marshal = model.Marshal(values, scene.face)
    bones = model.armature(marshal)
    skin = Skin(values)
    dress(marshal, bones, skin, scene, spin)
    away = [name for name, there in (('board ', scene.board), ('star ', scene.star), ('holster ', scene.holster)) if not there]
    for thing in [t for t in bpy.data.objects if t.name.startswith(tuple(away))]:
        bpy.data.objects.remove(thing)
    pose(marshal, bones, scene)
    draw_arms(marshal, bones, skin, scene, spin)
    bones.rotation_euler = (0, 0, np.radians(spin))
    for number, part in enumerate(marks.build(scene.marks)):
        skin.part(f'mark {number}', part, -model.FAR)
    stage.render.filepath = job['out']
    bpy.ops.render.render(write_still=True)
    if job.get('whole') and (wrong := flaw(job['out'])):
        raise ValueError(f"{job['pose']} {wrong}")
    if job.get('blend'):
        ready(bones)
        bpy.ops.wm.save_as_mainfile(filepath=job['blend'], compress=True)


def flaw(file: str) -> str:
    """What is wrong at the edge of a figure: an edge of the picture cuts it, or its line has a gap."""
    picture = bpy.data.images.load(file)
    wide, high = picture.size
    seen = np.empty(wide * high * 4, dtype=np.float32)
    picture.pixels.foreach_get(seen)
    bpy.data.images.remove(picture)
    seen = seen.reshape(high, wide, 4)  # from the lowest row up
    soft = (seen[:, :, 3] > 0.03) & (seen[:, :, 3] < 0.97)
    if bright := np.count_nonzero(seen[soft][:, :3].max(axis=1) > 0.31):
        return f'has {bright} bright pixels at its edge, where a line should run'
    seen = seen[:, :, 3] > 0.03
    edges = {'left': seen[:, 0], 'right': seen[:, -1], 'bottom': seen[0], 'top': seen[-1]}
    cut = ' and the '.join(name for name, edge in edges.items() if edge.any())
    return f'is cut off at the {cut}: change its `wide`, or lower what stands out' if cut else ''


def ready(bones: bpy.types.Object) -> None:
    """Let the file open as the drawing, seen by the camera, with its bones ready to be turned; it is small and names no folder."""
    bpy.context.view_layer.objects.active = bones
    bones.select_set(True)
    bpy.ops.object.mode_set(mode='POSE')
    for mesh in bpy.data.meshes:  # rounded to a thousandth of a pixel of the source, numbers take less room
        for name in ('position', 'tone', 'form', 'rim'):
            if layer := mesh.attributes.get(name):
                key = 'vector' if name == 'position' else 'value'
                values = np.empty(len(layer.data) * (3 if name == 'position' else 1), dtype=np.float32)
                layer.data.foreach_get(key, values)
                layer.data.foreach_set(key, np.round(values * 4096) / 4096)
    for place in ('-' * 1000, '//marshal.png'):  # a text writes over what stood there and not only before it
        bpy.context.scene.render.filepath = place
    for screen in bpy.data.screens:
        for area in screen.areas:
            view = area.spaces.active
            if view.type == 'VIEW_3D':
                view.shading.type = 'RENDERED'
                view.region_3d.view_perspective = 'CAMERA'
            for space in area.spaces:
                if space.type == 'FILE_BROWSER' and space.params:
                    space.params.directory = b'-' * 1000
                    space.params.directory = b'//'


def main(arguments: list[str]) -> None:
    """Read the command line and draw."""
    parser = argparse.ArgumentParser(prog='stage.py', description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--jobs', type=Path)
    parser.add_argument('--pose', default='source')
    parser.add_argument('--out', type=Path)
    parser.add_argument('--blend', type=Path)
    parser.add_argument('--high', type=int, default=1440)
    options = parser.parse_args(arguments)
    if options.jobs:
        jobs = json.loads(options.jobs.read_text(encoding='utf-8'))
    elif options.out:
        jobs = [{'pose': options.pose, 'out': str(options.out.resolve()), 'high': options.high,
                 'blend': str(options.blend.resolve()) if options.blend else ''}]
    else:
        parser.error('say where the picture goes: --out, or --jobs')
    known = poses()
    for job in jobs:
        draw(traits.complete(job.get('values', MARSHAL)), known[job['pose']], job)


if __name__ == '__main__':
    main(sys.argv[sys.argv.index('--') + 1 :] if '--' in sys.argv else [])
