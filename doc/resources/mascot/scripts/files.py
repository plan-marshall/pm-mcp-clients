"""Write everything that is drawn from the model, with one command:

    python3 files.py

For each pose: one lossless picture in `images/`, and for the app `mascot-<pose>-full` and `mascot-<pose>-bust`, each at
`1x` and `2x`, among its files. The bust is seen by a camera of its own. The default marshal is also drawn turned to both
sides, and saved in `blend/` as a file of Blender. Spare poses get no files for the app. The list of the poses in `gallery.html` is written, too.

`--images` leaves the files of the app alone, `--to` writes everything into another folder, and names of poses after the
options draw only those. It needs Blender, `cwebp` and `zstd` on the path, and nothing else.
"""

import argparse
import json
import re
import subprocess
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from scene import Scene, poses

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
APP = HERE.parents[3] / 'pm-web-app/src/lib/assets/mascot'
FULL = (-0.90, 14.20)  # from below a clipboard on the floor to above the highest hat; the same scale and ground for all
SIZES = {'full': 360, 'bust': 200}  # the height at 1x
CAP = 60 * 1024  # bytes a file of the app may have
QUALITY = (80, 70, 60, 50, 40)  # the first one that stays under the cap
DEFAULT = 'source'  # the pose that is also turned and saved as a file of Blender
TURNED = {'right': 25, 'left': -25}  # degrees
ROOM = (-6.05, 4.75)  # from left to right, for a turned figure
RUNS = 3  # how many times Blender runs side by side


def frames(scene: Scene) -> dict[str, tuple[float, float, float, float]]:
    """What the camera sees of a pose: left, low, wide, high."""
    left, right = scene.wide
    return {'full': (left, FULL[0], right - left, FULL[1] - FULL[0]), 'bust': (left, scene.bust, right - left, FULL[1] - scene.bust)}


def draw(names: list[str], small: list[str], folder: Path) -> None:
    """Let Blender draw the poses, four times as high as the 1x files; a bust only for those in `small`."""
    known = poses()
    jobs = [{'pose': name, 'out': str(folder / f'{name}-{crop}.png'), 'high': 4 * SIZES[crop], 'frame': frame,
             'whole': crop == 'full'}
            for name in names for crop, frame in frames(known[name]).items() if crop == 'full' or name in small]
    if DEFAULT in names:
        next(job for job in jobs if job['pose'] == DEFAULT)['blend'] = str(folder / 'marshal.blend')
        around = (ROOM[0], FULL[0], ROOM[1] - ROOM[0], FULL[1] - FULL[0])
        jobs += [{'pose': DEFAULT, 'out': str(folder / f'{DEFAULT}-{side}.png'), 'high': 4 * SIZES['full'], 'frame': around,
                  'spin': spin, 'whole': True} for side, spin in TURNED.items()]

    def run(part: int) -> None:
        file = folder / f'jobs-{part}.json'
        file.write_text(json.dumps(jobs[part::RUNS]), encoding='utf-8')
        done = subprocess.run(['blender', '-b', '--factory-startup', '--python-exit-code', '1', '--python', str(HERE / 'stage.py'),
                               '--', '--jobs', str(file)], check=False, capture_output=True, text=True)
        if done.returncode:
            raise RuntimeError(f'Blender stopped:\n{done.stderr[-1500:]}')

    with ThreadPoolExecutor(RUNS) as pool:
        list(pool.map(run, range(min(RUNS, len(jobs)))))
    missing = [job['out'] for job in jobs if not Path(job['out']).exists()]
    if missing:
        raise FileNotFoundError(f'Blender left out {missing}')


def webp(source: Path, target: Path, options: list[str]) -> int:
    """Turn a picture into a WebP file and return its size."""
    subprocess.run(['cwebp', '-quiet', *options, str(source), '-o', str(target)], check=True)
    return target.stat().st_size


def keep(source: Path, target: Path) -> str:
    """Write a picture without loss and return a line about it."""
    return f'{target.name}: {webp(source, target, ["-lossless", "-z", "6"]) // 1024} KB, lossless'


def squeeze(source: Path, target: Path) -> None:
    """Pack a file of Blender tighter than Blender does; it opens the same."""
    with subprocess.Popen(['zstd', '-q', '-dc', str(source)], stdout=subprocess.PIPE) as whole:
        subprocess.run(['zstd', '-q', '-19', '-T4', '-f', '-o', str(target)], stdin=whole.stdout, check=True)
    if whole.returncode:
        raise subprocess.CalledProcessError(whole.returncode, whole.args)


def write(name: str, drawn: Path, app: Path) -> list[str]:
    """Write the four files of a pose for the app and return a line about each."""
    lines = []
    for crop, high in SIZES.items():
        for times in (1, 2):
            target = app / f'mascot-{name}-{crop}-{times}x.webp'
            for quality in QUALITY:
                options = ['-m', '6', '-q', str(quality), '-alpha_q', '100', '-resize', '0', str(high * times)]
                size = webp(drawn / f'{name}-{crop}.png', target, options)
                if size <= CAP:
                    break
            else:
                raise ValueError(f'{target.name} stays above {CAP} bytes')
            lines.append(f'{target.name}: {size / 1024:.1f} KB at quality {quality}')
    return lines


def list_poses(gallery: Path) -> None:
    """Tell the gallery which poses there are, and how wide the bust of each is for its height; 0 is a spare pose."""
    small = poses(spare=False)
    shapes = {name: 0 for name in poses()}
    for name, scene in small.items():
        _, _, wide, high = frames(scene)['bust']
        shapes[name] = round(wide / high, 4)
    page = gallery.read_text(encoding='utf-8')
    new, found = re.subn(r'const BUSTS = .*?;', lambda _: f'const BUSTS = {json.dumps(shapes)};', page)
    if found != 1:
        raise ValueError(f'{gallery} has no line "const BUSTS = …;"')
    gallery.write_text(new, encoding='utf-8')


def main() -> None:
    """Read the command line, draw and write."""
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('names', nargs='*', help='poses; without a name all of them')
    parser.add_argument('--images', action='store_true', help='leave the files of the app alone')
    parser.add_argument('--to', type=Path, help='a folder for everything, instead of the places in the repository')
    options = parser.parse_args()
    names = options.names or sorted(poses())
    small = [] if options.images else [name for name in names if name in poses(spare=False)]
    app, images, blend = (options.to,) * 3 if options.to else (APP, ROOT / 'images', ROOT / 'blend')
    for folder in {app, images, blend}:
        folder.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as folder:
        drawn = Path(folder)
        draw(names, small, drawn)
        pictures = [(f'{name}-full', name) for name in names]
        if DEFAULT in names:
            pictures += [(f'{DEFAULT}-{side}', f'{DEFAULT}-turned-{side}') for side in TURNED]
            squeeze(drawn / 'marshal.blend', blend / 'marshal.blend')
        with ThreadPoolExecutor(RUNS) as pool:
            print('\n'.join(pool.map(lambda one: keep(drawn / f'{one[0]}.png', images / f'mascot-{one[1]}.webp'), pictures)))
            for lines in pool.map(lambda name: write(name, drawn, app), small):
                print('\n'.join(lines))
    if not options.to:
        list_poses(ROOT / 'gallery.html')


if __name__ == '__main__':
    main()
