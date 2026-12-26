"""Draw a candidate, without a window.

    blender -b --factory-startup --python render.py -- --values candidate.json --pose source --out bear.png

`--values` is a file with a `values` table (or the table itself); without it the bear of the source picture is drawn.
Several jobs go into one run with `--jobs jobs.json`, a list of `{"values": ..., "pose": ..., "out": ...}`.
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

import figure  # noqa: E402
import finish  # noqa: E402
import look  # noqa: E402
import rig  # noqa: E402
import traits  # noqa: E402

FRAME = (14.02, 14.02)  # as high as the source picture, and wide enough for ears and elbows


def poses() -> dict[str, rig.Pose]:
    """Return every pose by its name."""
    found = {'source': rig.SOURCE_POSE, 'plain': rig.PLAIN_POSE}
    for file in sorted((Path(__file__).resolve().parent / 'poses').glob('*.py')):
        spec = importlib.util.spec_from_file_location(f'pose_{file.stem}', file)
        module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        found[file.stem.replace('_', '-')] = module.POSE
    return found


def height_of(values: dict[str, float]) -> float:
    """How tall the figure stands, from the feet to the top of the hat."""
    chin = values['leg_len'] + values['torso_h'] - values['sink']
    return chin + values['hat_z'] * values['head_h'] + (0.36 + 2.42 * values['hat_tall']) * values['hat_size']


def scene(high: int) -> bpy.types.Scene:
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
    s.render.resolution_y = high
    s.render.resolution_x = round(high * FRAME[0] / FRAME[1])
    camera = bpy.data.cameras.new('camera')
    camera.type = 'ORTHO'
    camera.clip_end = 5000
    camera.sensor_fit = 'VERTICAL'
    holder = bpy.data.objects.new('camera', camera)
    holder.rotation_euler = (np.pi / 2, 0, 0)
    s.collection.objects.link(holder)
    s.camera = holder
    return s


def read(file: Path) -> np.ndarray:
    """Read a picture as numbers from 0 to 1, the first row on top, the colours not multiplied."""
    image = bpy.data.images.load(str(file), check_existing=False)
    image.colorspace_settings.name = 'Non-Color'
    image.alpha_mode = 'CHANNEL_PACKED'
    wide, high = image.size
    pixels = np.empty(wide * high * 4, np.float32)
    image.pixels.foreach_get(pixels)
    bpy.data.images.remove(image)
    return pixels.reshape(high, wide, 4)[::-1].astype(float)


def write(picture: np.ndarray, file: Path) -> None:
    """Write a picture `read` gave as PNG."""
    high, wide = picture.shape[:2]
    image = bpy.data.images.new('finished', wide, high, alpha=True)
    image.colorspace_settings.name = 'Non-Color'
    image.alpha_mode = 'CHANNEL_PACKED'
    image.pixels.foreach_set(picture[::-1].astype(np.float32).ravel())
    image.filepath_raw, image.file_format = str(file), 'PNG'
    image.save()
    bpy.data.images.remove(image)


def draw(values: dict[str, float], pose: rig.Pose, out: Path, high: int, keep: Path | None = None) -> None:
    """Draw one picture.

    Args:
        values: The complete values of the candidate.
        pose: The pose.
        out: The PNG file written.
        high: Height of the picture in px.
        keep: A Blender file to save the figure in, to look at it there.
    """
    s = scene(high)
    look.Look(values).draw(figure.build(values, pose))
    share = height_of(values) / 13.62
    s.camera.data.ortho_scale = FRAME[1] * share
    s.camera.location = (0, -2500, (FRAME[1] / 2 - 0.22) * share)
    s.render.filepath = str(out)
    bpy.ops.render.render(write_still=True)
    if keep:
        bpy.ops.wm.save_as_mainfile(filepath=str(keep))


def main(arguments: list[str]) -> None:
    """Read the command line and draw."""
    parser = argparse.ArgumentParser(prog='render.py', description=__doc__)
    parser.add_argument('--values', type=Path)
    parser.add_argument('--pose', default='source')
    parser.add_argument('--out', type=Path)
    parser.add_argument('--high', type=int, default=1402)
    parser.add_argument('--jobs', type=Path)
    parser.add_argument('--blend', type=Path)
    options = parser.parse_args(arguments)
    known = poses()
    if options.jobs:
        jobs = json.loads(options.jobs.read_text(encoding='utf-8'))
    else:
        given = json.loads(options.values.read_text(encoding='utf-8')) if options.values else {}
        jobs = [{'values': given.get('values', given), 'pose': options.pose, 'out': str(options.out.resolve())}]
    drawn: dict[tuple, np.ndarray] = {}
    for job in jobs:
        values, out, high = traits.complete(job['values']), Path(job['out']), job.get('high', options.high)
        # candidates that differ in their finish only share one drawing
        key = (job['pose'], high, *(value for name, value in values.items() if name not in finish.NAMES))
        if key not in drawn:
            draw(values, known[job['pose']], out, high, options.blend)
            drawn = {key: read(out)}
        write(finish.finish(drawn[key], values), out)


if __name__ == '__main__':
    main(sys.argv[sys.argv.index('--') + 1 :] if '--' in sys.argv else [])
