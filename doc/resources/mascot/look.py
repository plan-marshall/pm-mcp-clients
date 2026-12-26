"""The look of a drawing: flat colours in hard steps, and an ink line round every part.

Nothing here is lit. A material picks one of up to three colours by a number that `figure.py` gave each point, and the
line is a shell of ink: a thick one behind each group, a thin one round the parts inside it.
"""

import colorsys
from collections.abc import Mapping

import bpy
import numpy as np

from figure import Group, Part
from shapes import Array, Mesh

LAYER = 40.0  # room between two groups, along the line of sight
FIXED = {
    'ink': '1F130A', 'white': 'FFFFFF', 'tooth': 'FFF9EC', 'cream': 'F6D9A4', 'nose': 'CC6A58', 'hat': '6E330B',
    'band': '43200C', 'gold': 'F2A833', 'shirt': 'D6A86C', 'vest': '6D310A', 'belt': '7A3A14', 'holster': 'A14C1A',
    'grip': '86431D', 'trousers': '2C4456', 'board': '84421A', 'paper': 'F8DFB4', 'steel': '9B948D',
}  # fmt: skip


def _rgb(code: str) -> tuple[float, float, float]:
    return tuple(int(code[k : k + 2], 16) / 255 for k in (0, 2, 4))


def _linear(rgb: tuple[float, float, float]) -> tuple[float, float, float, float]:
    return tuple(c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in rgb) + (1.0,)


def _shift(rgb: tuple[float, float, float], light: float, hue: float = 0.0, sat: float = 1.0) -> tuple:
    h, l, s = colorsys.rgb_to_hls(*rgb)
    return colorsys.hls_to_rgb((h + hue) % 1, min(1, max(0, l * light)), min(1, s * sat))


def palette(v: Mapping[str, float]) -> dict[str, tuple[float, float, float]]:
    """Return the flat colour of every part."""
    colours = {name: _rgb(code) for name, code in FIXED.items()}
    colours['fur'] = colorsys.hls_to_rgb(v['fur_hue'] / 360, v['fur_light'], v['fur_sat'])
    colours['ear_in'] = _shift(colours['fur'], 0.82, -0.012)
    colours['ear_dark'] = _rgb('C98468')
    dark = 0.44 - 0.27 * v['patch_dark']
    colours['dark'] = colorsys.hls_to_rgb((v['fur_hue'] - 6) / 360, dark, 0.62)
    colours['light'] = _rgb('FBE6C2')
    colours['gold_line'] = _shift(colours['gold'], 0.82)
    colours['vest_line'] = _shift(colours['vest'], 0.60)
    colours['shirt_line'] = _shift(colours['shirt'], 0.66, -0.008, 0.62)
    return colours


class Look:
    """Turns the groups of a figure into what Blender draws."""

    def __init__(self, v: Mapping[str, float]) -> None:
        self.v = v
        self.colours = palette(v)
        self.materials: dict[str, bpy.types.Material] = {}

    def steps(self, colour: str) -> list[tuple[float, tuple[float, float, float]]]:
        """The colours of a part from shade to light, each with the number it begins at."""
        v, base = self.v, self.colours[colour]
        if colour in ('ink', 'white', 'tooth'):
            return [(-9.0, base)]
        if colour == 'paper':
            return [(-9.0, _shift(base, 0.88, -0.006, 0.62)), (0.0, base)]
        deep = 1 - 0.34 * v['shade_deep']
        dusk = -0.95 + 1.20 * v['shade']
        result = [(-9.0, _shift(base, deep, -0.010)), (0.0, base)]
        if v['core'] > 0.05:
            result.insert(0, (-9.0, _shift(base, deep * (1 - 0.30 * v['core']), -0.018)))
            result[1] = (-0.42, result[1][1])
        if v['light'] > 0.03 and colour not in ('cream', 'steel', 'band', 'ear_in', 'ear_dark', 'light'):
            result.append((1.02 - 0.22 * v['light'] - dusk, _shift(base, 1.10, 0.006)))
        return result

    def material(self, colour: str, marks: tuple[str, ...]) -> bpy.types.Material:
        """The material of a colour, with the marks of the coat that lie on it."""
        key = '+'.join((colour, *marks))
        if key in self.materials:
            return self.materials[key]
        material = bpy.data.materials.new(key)
        material.use_nodes = True
        nodes, links = material.node_tree.nodes, material.node_tree.links
        nodes.clear()
        tone = nodes.new('ShaderNodeAttribute')
        tone.attribute_name = 'tone'
        result = self.ramp(nodes, links, tone, colour)
        for mark in marks:
            where = nodes.new('ShaderNodeAttribute')
            where.attribute_name = f'mark_{mark}'
            inside = nodes.new('ShaderNodeMath')
            inside.operation = 'GREATER_THAN'
            inside.inputs[1].default_value = 0.0
            links.new(where.outputs['Fac'], inside.inputs[0])
            mix = nodes.new('ShaderNodeMix')
            mix.data_type = 'RGBA'
            links.new(inside.outputs[0], mix.inputs['Factor'])
            links.new(result, mix.inputs[6])
            links.new(self.ramp(nodes, links, tone, mark), mix.inputs[7])
            result = mix.outputs[2]
        if colour not in ('ink', 'white', 'tooth'):
            result = self.body(nodes, links, result, colour)
        glow = nodes.new('ShaderNodeEmission')
        links.new(result, glow.inputs['Color'])
        out = nodes.new('ShaderNodeOutputMaterial')
        links.new(glow.outputs[0], out.inputs['Surface'])
        self.materials[key] = material
        return material

    def body(self, nodes, links, result, colour: str):
        """The rim of light, the swell of the form and the grain of the paper, each as strong as its trait."""
        v = self.v

        def math(kind: str, *inputs):
            node = nodes.new('ShaderNodeMath')
            node.operation = kind
            for slot, value in zip(node.inputs, inputs):
                if isinstance(value, (int, float)):
                    slot.default_value = value
                else:
                    links.new(value, slot)
            return node.outputs[0]

        def number(name: str):
            node = nodes.new('ShaderNodeAttribute')
            node.attribute_name = name
            return node.outputs['Fac']

        if v['rim'] > 0.05 and colour != 'paper':
            mix = nodes.new('ShaderNodeMix')
            mix.data_type = 'RGBA'
            links.new(math('MULTIPLY', math('GREATER_THAN', number('rim'), 0.0), 0.30 + 0.35 * v['rim']),
                      mix.inputs['Factor'])
            links.new(result, mix.inputs[6])
            mix.inputs[7].default_value = _linear(_shift(self.colours[colour], 1.22, 0.012))
            result = mix.outputs[2]
        swell = math('MULTIPLY_ADD', number('form'), 0.42 * v['volume'], 1 - 0.20 * v['volume'])
        place = nodes.new('ShaderNodeNewGeometry')
        for size, strong in ((1.1, 0.26), (16.0, 0.20)):
            noise = nodes.new('ShaderNodeTexNoise')
            noise.inputs['Scale'].default_value = size
            noise.inputs['Detail'].default_value = 3.0
            links.new(place.outputs['Position'], noise.inputs['Vector'])
            swell = math('MULTIPLY', swell, math('MULTIPLY_ADD', noise.outputs[0], strong * v['grain'],
                                                 1 - 0.5 * strong * v['grain']))
        tint = nodes.new('ShaderNodeVectorMath')
        tint.operation = 'SCALE'
        links.new(result, tint.inputs[0])
        links.new(swell, tint.inputs['Scale'])
        return tint.outputs[0]

    def ramp(self, nodes, links, tone, colour: str):
        """Hard steps between the colours of a part."""
        steps = self.steps(colour)
        ramp = nodes.new('ShaderNodeValToRGB')
        ramp.color_ramp.interpolation = 'LINEAR' if self.v['soft'] > 0.04 else 'CONSTANT'
        elements = ramp.color_ramp.elements
        while len(elements) > 1:
            elements.remove(elements[-1])
        elements[0].position, elements[0].color = 0.0, _linear(steps[0][1])
        before = steps[0][1]
        blur = 0.05 * self.v['soft']
        for begin, rgb in steps[1:]:
            at = (begin + 2) / 4
            if blur > 0.002:
                elements.new(min(1.0, max(0.0, at - blur))).color = _linear(before)
            elements.new(min(1.0, max(0.0, at + blur))).color = _linear(rgb)
            before = rgb
        scale = nodes.new('ShaderNodeMath')
        scale.operation = 'MULTIPLY_ADD'
        scale.inputs[1].default_value, scale.inputs[2].default_value = 0.25, 0.5  # tones from -2 to 2
        links.new(tone.outputs['Fac'], scale.inputs[0])
        links.new(scale.outputs[0], ramp.inputs['Fac'])
        return ramp.outputs['Color']

    def shell(self) -> bpy.types.Material:
        """Ink that is seen from behind only, so that a shell shows as a line round its part."""
        if 'shell' not in self.materials:
            material = self.material('ink', ()).copy()
            material.use_backface_culling = True
            self.materials['shell'] = material
        return self.materials['shell']

    def draw(self, groups: list[Group]) -> None:
        """Create the objects of all groups, the first one farthest away."""
        for rank, group in enumerate(groups):
            away = -rank * LAYER
            for number, part in enumerate(group.parts):
                self.part(f'{group.name}.{number}', part, away)

    def part(self, name: str, part: Part, away: float) -> None:
        """Create one part with its lines."""
        mesh, v = part.mesh, self.v
        shift = np.array([0, away, 0])
        _object(name, mesh.verts + shift, mesh.faces, self.material(part.colour, tuple(mesh.marks)), mesh)
        if part.shell:
            if mesh.flat or mesh.swell is not None:  # an ink shape close behind the part
                _object(f'{name}.in', self.swollen(mesh, v['line_in']) + shift + [0, 1.6 * v['line_in'], 0], mesh.faces,
                        self.material('ink', ()))
            else:
                _object(f'{name}.in', self.swollen(mesh, v['line_in']) + shift, mesh.faces[:, ::-1], self.shell())
        if part.outer:
            behind = shift + [0, 0.4 * LAYER, 0]
            _object(f'{name}.out', self.swollen(mesh, v['line_w'], whole=True) + behind, mesh.faces, self.material('ink', ()))

    def swollen(self, mesh: Mesh, width: float, whole: bool = False) -> Array:
        """Push a surface outward by the width of the line, a little more on the shaded side.

        Args:
            mesh: The surface.
            width: The width of the line.
            whole: Give every point the full line, also where the part lets it fade.
        """
        n = mesh.normals
        aside = np.hypot(n[:, 0], n[:, 2])
        lower_right = (0.62 * n[:, 0] - 0.78 * n[:, 2]) / np.maximum(aside, 1e-6)
        take = width * (1 + self.v['line_swell'] * lower_right)
        if mesh.flat:  # only the rim moves, within the picture
            n = np.where(mesh.swell[:, None] >= 1, n, 0)
        elif mesh.swell is not None and not whole:
            take = take * mesh.swell
        return mesh.verts + n * take[:, None]


def _object(name: str, verts: Array, faces: Array, material: bpy.types.Material, mesh: Mesh | None = None) -> None:
    data = bpy.data.meshes.new(name)
    data.vertices.add(len(verts))
    data.vertices.foreach_set('co', verts.astype(np.float32).ravel())
    data.loops.add(faces.size)
    data.loops.foreach_set('vertex_index', faces.astype(np.int32).ravel())
    data.polygons.add(len(faces))
    data.polygons.foreach_set('loop_start', np.arange(0, faces.size, 4, dtype=np.int32))
    if mesh is not None:
        for key, numbers in {'tone': mesh.tone, 'form': mesh.form, 'rim': mesh.rim, **{f'mark_{k}': m for k, m in mesh.marks.items()}}.items():
            data.attributes.new(key, 'FLOAT', 'POINT').data.foreach_set('value', numbers.astype(np.float32))
    data.update(calc_edges=True)
    data.materials.append(material)
    thing = bpy.data.objects.new(name, data)
    bpy.context.scene.collection.objects.link(thing)
