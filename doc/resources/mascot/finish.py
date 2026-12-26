"""The finish of a picture: grain, wear and print, laid over the drawing when it is done.

Every pattern is fixed to the picture and not to its pixels: the same finish comes out at every size, and two runs give
the same picture. Nothing here moves the outline of the figure by more than a hair, and nothing lies outside it.
"""

from collections.abc import Mapping

import numpy as np

from shapes import Array

NAMES = ('f_grain', 'f_worn', 'f_edge', 'f_through', 'f_dots', 'f_shift', 'f_fade', 'f_rough')
PAPER = np.array([0.965, 0.885, 0.735])
WIDTH = 1402.0  # the patterns are described in px of the source picture


def noise(shape: tuple[int, int], cell: float, seed: int, stretch: float = 1.0) -> Array:
    """Soft random numbers from 0 to 1, one hill per `cell` px of the source picture."""
    high, wide = shape
    rng = np.random.default_rng(seed)
    rows, cols = int(WIDTH / cell) + 3, int(WIDTH / (cell * stretch)) + 3
    grid = rng.random((rows, cols))
    y = np.arange(high) * (WIDTH / high / cell)
    x = np.arange(wide) * (WIDTH / high / (cell * stretch))
    x = np.minimum(x, cols - 2.001)
    top, left = y.astype(int), x.astype(int)
    down, right = (y - top)[:, None], (x - left)[None]
    down, right = down * down * (3 - 2 * down), right * right * (3 - 2 * right)
    upper = grid[top][:, left] * (1 - right) + grid[top][:, left + 1] * right
    lower = grid[top + 1][:, left] * (1 - right) + grid[top + 1][:, left + 1] * right
    return upper * (1 - down) + lower * down


def _sample(picture: Array, dy: Array | float, dx: Array | float) -> Array:
    """Read a picture at shifted places."""
    high, wide = picture.shape[:2]
    y = np.clip(np.arange(high)[:, None] + dy, 0, high - 1.001) * np.ones((1, wide))
    x = np.clip(np.arange(wide)[None] + dx, 0, wide - 1.001) * np.ones((high, 1))
    top, left = y.astype(int), x.astype(int)
    down, right = (y - top)[..., None], (x - left)[..., None]
    return ((picture[top, left] * (1 - right) + picture[top, left + 1] * right) * (1 - down)
            + (picture[top + 1, left] * (1 - right) + picture[top + 1, left + 1] * right) * down)


def _near_edge(alpha: Array, reach: int) -> Array:
    """How close a place lies to the outline of the figure: 1 at it, 0 from `reach` px inward."""
    soft = alpha
    for axis in (0, 1):
        pad = [(0, 0), (0, 0)]
        pad[axis] = (reach + 1, reach)
        total = np.cumsum(np.pad(soft, pad), axis=axis)
        size = alpha.shape[axis]
        ahead, behind = np.arange(size) + 2 * reach + 1, np.arange(size)
        soft = (np.take(total, ahead, axis) - np.take(total, behind, axis)) / (2 * reach + 1)
    return np.clip(2 * (1 - soft), 0, 1)


def _spread(mark: Array, reach: int) -> Array:
    """Widen a mark by a few px to every side."""
    for axis in (0, 1):
        mark = np.max([np.roll(mark, step, axis) for step in range(-reach, reach + 1)], axis=0)
    return mark


def _ramp(value: Array, low: float, high: float) -> Array:
    share = np.clip((value - low) / (high - low), 0, 1)
    return share * share * (3 - 2 * share)


def _without_ink(colour: Array, ink: Array, rounds: int) -> Array:
    """Let the colours grow under the lines, as a printer's colour plates do."""
    weight = (1 - ink)[..., None]
    total = colour * weight
    for _ in range(rounds):
        grown, share = total.copy(), weight.copy()
        for axis in (0, 1):
            for step in (-1, 1):
                grown += np.roll(total, step, axis)
                share += np.roll(weight, step, axis)
        mean = grown / np.maximum(share, 1e-6)
        empty = weight < 0.05
        total = np.where(empty, mean * (share > 0.05), total)
        weight = np.where(empty, (share > 0.05) * 1.0, weight)
    return total / np.maximum(weight, 1e-6)


def finish(picture: Array, values: Mapping[str, float]) -> Array:
    """Lay the finish over a picture.

    Args:
        picture: Red, green, blue and opacity from 0 to 1, not multiplied, the first row on top.
        values: The values of the candidate; those of `NAMES` are read.

    Returns:
        The finished picture, in the same form.
    """
    v = {name: float(values.get(name, 0.0)) for name in NAMES}
    if not any(value > 0.01 for value in v.values()):
        return picture
    shape = picture.shape[:2]
    px = shape[0] / WIDTH
    if v['f_rough'] > 0.01:  # an outline cut or pressed by hand
        far = 5.0 * v['f_rough'] * px
        flat = np.dstack([picture[..., :3] * picture[..., 3:], picture[..., 3:]])
        flat = _sample(flat, (noise(shape, 11, 1) - 0.5) * 2 * far, (noise(shape, 11, 2) - 0.5) * 2 * far)
        picture = np.dstack([flat[..., :3] / np.maximum(flat[..., 3:], 1e-6), flat[..., 3:]])
    colour, alpha = picture[..., :3].copy(), picture[..., 3].copy()
    light = colour @ np.array([0.30, 0.59, 0.11])
    ink = 1 - _ramp(light, 0.13, 0.24)
    black = np.array([0.122, 0.075, 0.039])
    if v['f_shift'] > 0.01:  # colour plate and line plate do not quite meet
        plate = _without_ink(colour, np.maximum(ink, alpha < 0.5), max(3, round(16 * px)))
        moved = _sample(plate, -7 * v['f_shift'] * px, -9 * v['f_shift'] * px)
        inside = _sample(alpha[..., None], -7 * v['f_shift'] * px, -9 * v['f_shift'] * px)[..., 0]
        base = PAPER * (1 - inside[..., None]) + moved * inside[..., None]
        colour = base * (1 - ink[..., None]) + black * ink[..., None]
    if v['f_dots'] > 0.01:  # the screen of an old comic: dots that grow with the shade
        size = 11.0 * px
        y, x = np.mgrid[: shape[0], : shape[1]]
        a, b = (x + y) / np.sqrt(2) / size, (x - y) / np.sqrt(2) / size
        wave = (np.cos(2 * np.pi * a) + np.cos(2 * np.pi * b)) / 4 + 0.5
        dark = np.clip(0.95 - light, 0, 1) * 0.75
        dot = _ramp(dark + wave - 1, -0.05, 0.07) * (1 - ink)
        colour *= 1 - (0.30 * v['f_dots'] * dot)[..., None]
        colour += (0.06 * v['f_dots'] * (1 - dot) * (1 - ink))[..., None]
    if v['f_fade'] > 0.01:  # years in the sun
        grey = (colour @ np.array([0.30, 0.59, 0.11]))[..., None]
        faded = grey + (colour - grey) * (1 - 0.45 * v['f_fade'])
        colour = faded * (1 - 0.30 * v['f_fade']) + PAPER * (0.24 * v['f_fade'] + 0.06 * v['f_fade'] * grey)
    if v['f_grain'] > 0.01:
        fine, soft = noise(shape, 2.2, 3) - 0.5, noise(shape, 6.0, 4) - 0.5
        fibre = noise(shape, 3.0, 5, 6.0) - 0.5
        cloud = noise(shape, 90, 6) - 0.5
        rough = 0.62 * fine + 0.34 * soft + 0.22 * fibre + 0.16 * cloud
        strong = v['f_grain'] * (0.46 - 0.26 * ink)
        colour *= (1 + rough * strong * 1.5)[..., None]
        colour += (np.maximum(rough, 0) * strong * 0.22)[..., None]
    if v['f_worn'] > 0.01:  # colour that has come off: flecks, rubbed patches and a few scratches
        patch = 0.6 * noise(shape, 150, 7) + 0.4 * noise(shape, 48, 8)
        speck = 0.55 * noise(shape, 5.5, 9) + 0.30 * noise(shape, 2.6, 10) + 0.15 * noise(shape, 14, 11)
        near = _near_edge(alpha, max(2, round(42 * px)))
        where = 0.62 * (patch - 0.5) + v['f_edge'] * (0.26 * near - 0.10)
        gone = _ramp(speck + where, 0.76 - 0.13 * v['f_worn'], 0.80 - 0.13 * v['f_worn'])
        y, x = np.mgrid[: shape[0], : shape[1]] / shape[0]
        rng = np.random.default_rng(12)
        for _ in range(int(26 * v['f_worn'])):
            (cx, cy), turn, long = rng.random(2), rng.normal(1.1, 0.35), rng.uniform(0.03, 0.13)
            along = (x - cx) * np.cos(turn) + (y - cy) * np.sin(turn)
            across = (x - cx) * -np.sin(turn) + (y - cy) * np.cos(turn) + 0.10 * along**2
            line = _ramp(1 - np.abs(across) * WIDTH / rng.uniform(1.0, 2.2), 0, 0.7) * (np.abs(along) < long / 2)
            gone = np.maximum(gone, line * (speck > 0.40))
        gone *= 1 - 0.92 * _ramp(1 - near, 0.55, 0.8) * _spread(ink, max(1, round(2.5 * px)))  # eyes and letters stay
        if v['f_through'] >= 0.5:  # the page shows where the colour is gone
            alpha *= 1 - gone
        else:
            colour = colour * (1 - 0.88 * gone[..., None]) + PAPER * 0.88 * gone[..., None]
    return np.clip(np.dstack([colour, alpha]), 0, 1)
