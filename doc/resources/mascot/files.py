"""Write the picture files of all poses, with one command:

    python3 files.py

For each pose: `mascot-<pose>-full` and `mascot-<pose>-bust`, each at `1x` and `2x`, among the files of the app, and one
lossless master in `masters/`. The bust is seen by a camera of its own. `--to` writes everything into another folder, and
names of poses after the options draw only those. It needs Blender and `cwebp` on the path, and nothing else.
"""

import argparse
import json
import subprocess
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from scene import Scene, poses

HERE = Path(__file__).resolve().parent
APP = HERE.parents[2] / 'pm-web-app/src/lib/assets/mascot'
FULL = (-0.90, 14.20)  # from below a clipboard on the floor to above the highest hat; the same scale and ground for all
TOP = 14.20
SIZES = {'full': 360, 'bust': 200}  # the height at 1x
CAP = 60 * 1024  # bytes a file of the app may have
QUALITY = (80, 70, 60, 50, 40)  # the first one that stays under the cap
RUNS = 3  # how many times Blender runs side by side


def frames(scene: Scene) -> dict[str, tuple[float, float, float, float]]:
    """What the camera sees of a pose: left, low, wide, high."""
    left, right = scene.wide
    return {'full': (left, FULL[0], right - left, FULL[1] - FULL[0]), 'bust': (left, scene.bust, right - left, TOP - scene.bust)}


def draw(names: list[str], folder: Path) -> None:
    """Let Blender draw the poses, four times as high as the 1x files."""
    known = poses()
    jobs = [{'pose': name, 'out': str(folder / f'{name}-{crop}.png'), 'high': 4 * SIZES[crop], 'frame': frame}
            for name in names for crop, frame in frames(known[name]).items()]

    def run(part: int) -> None:
        file = folder / f'jobs-{part}.json'
        file.write_text(json.dumps(jobs[part::RUNS]), encoding='utf-8')
        subprocess.run(['blender', '-b', '--factory-startup', '--python-exit-code', '1', '--python', str(HERE / 'stage.py'), '--',
                        '--jobs', str(file)], check=True, capture_output=True, text=True)

    with ThreadPoolExecutor(RUNS) as pool:
        list(pool.map(run, range(min(RUNS, len(jobs)))))
    missing = [job['out'] for job in jobs if not Path(job['out']).exists()]
    if missing:
        raise FileNotFoundError(f'Blender left out {missing}')


def webp(source: Path, target: Path, options: list[str]) -> int:
    """Turn a picture into a WebP file and return its size."""
    subprocess.run(['cwebp', '-quiet', *options, str(source), '-o', str(target)], check=True)
    return target.stat().st_size


def write(name: str, drawn: Path, app: Path, masters: Path) -> list[str]:
    """Write the four files and the master of a pose and return a line about each."""
    size = webp(drawn / f'{name}-full.png', masters / f'mascot-{name}.webp', ['-z', '6'])
    lines = [f'mascot-{name}: master {size // 1024} KB']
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


def main() -> None:
    """Read the command line, draw and write."""
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('names', nargs='*', help='poses; without a name all of them but the spare ones')
    parser.add_argument('--to', type=Path, help='a folder for everything, instead of the places in the repository')
    options = parser.parse_args()
    names = options.names or sorted(poses(spare=False))
    app, masters = (options.to, options.to) if options.to else (APP, HERE / 'masters')
    masters.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as drawn:
        draw(names, Path(drawn))
        with ThreadPoolExecutor(RUNS) as pool:
            for lines in pool.map(lambda name: write(name, Path(drawn), app, masters), names):
                print('\n'.join(lines))


if __name__ == '__main__':
    main()
