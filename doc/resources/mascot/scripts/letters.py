"""The few letters the mascot carries, as pen strokes of our own, so that no font is needed or shipped.

A letter is `(width, strokes)`: each stroke is a list of points, `y` from 0 at the foot line to 1 at the height of a
capital. A stroke marked `True` is drawn as a curve, else with straight sides.
"""

from collections.abc import Sequence

Stroke = tuple[bool, Sequence[tuple[float, float]]]

LETTERS: dict[str, tuple[float, list[Stroke]]] = {
    ' ': (0.35, []),
    'A': (0.62, [(False, [(0, 0), (0.31, 1), (0.62, 0)]), (False, [(0.12, 0.34), (0.50, 0.34)])]),
    'H': (0.58, [(False, [(0, 0), (0, 1)]), (False, [(0.58, 0), (0.58, 1)]), (False, [(0, 0.5), (0.58, 0.5)])]),
    'I': (0.0, [(False, [(0, 0), (0, 1)])]),
    'L': (0.44, [(False, [(0, 1), (0, 0), (0.44, 0)])]),
    'M': (0.72, [(False, [(0, 0), (0.05, 1), (0.36, 0.38), (0.67, 1), (0.72, 0)])]),
    'N': (0.58, [(False, [(0, 0), (0, 1), (0.58, 0), (0.58, 1)])]),
    'P': (0.50, [(False, [(0, 0), (0, 1)]),
                 (True, [(0, 1), (0.34, 0.98), (0.50, 0.75), (0.34, 0.50), (0, 0.47)])]),
    'R': (0.54, [(False, [(0, 0), (0, 1)]),
                 (True, [(0, 1), (0.34, 0.98), (0.50, 0.76), (0.34, 0.53), (0, 0.50)]),
                 (False, [(0.24, 0.50), (0.54, 0)])]),
    'S': (0.50, [(True, [(0.48, 0.84), (0.30, 1.0), (0.06, 0.88), (0.08, 0.64), (0.40, 0.42), (0.48, 0.18),
                         (0.26, 0.0), (0.0, 0.14)])]),
    'T': (0.60, [(False, [(0, 1), (0.60, 1)]), (False, [(0.30, 1), (0.30, 0)])]),
    'V': (0.60, [(False, [(0, 1), (0.30, 0), (0.60, 1)])]),
    'e': (0.42, [(True, [(0.02, 0.34), (0.40, 0.36), (0.34, 0.58), (0.16, 0.62), (0.01, 0.36), (0.12, 0.04),
                         (0.40, 0.08)])]),
    'f': (0.32, [(True, [(0.34, 0.94), (0.18, 0.96), (0.13, 0.70), (0.13, 0.0)]), (False, [(0, 0.60), (0.30, 0.60)])]),
    'h': (0.40, [(False, [(0, 0), (0, 1)]), (True, [(0, 0.42), (0.20, 0.63), (0.38, 0.46), (0.40, 0)])]),
    'i': (0.0, [(False, [(0, 0), (0, 0.62)]), (False, [(0, 0.84), (0, 0.88)])]),
    'l': (0.0, [(False, [(0, 0), (0, 1)])]),
    'm': (0.66, [(False, [(0, 0), (0, 0.62)]), (True, [(0, 0.42), (0.17, 0.63), (0.32, 0.46), (0.33, 0)]),
                 (True, [(0.33, 0.42), (0.50, 0.63), (0.65, 0.46), (0.66, 0)])]),
    'n': (0.40, [(False, [(0, 0), (0, 0.62)]), (True, [(0, 0.42), (0.20, 0.63), (0.38, 0.46), (0.40, 0)])]),
    'o': (0.44, [(True, [(0.22, 0.62), (0.02, 0.44), (0.04, 0.12), (0.24, 0.0), (0.43, 0.18), (0.40, 0.50),
                         (0.22, 0.62)])]),
    'p': (0.44, [(False, [(0, 0.62), (0, -0.30)]),
                 (True, [(0, 0.46), (0.22, 0.63), (0.43, 0.40), (0.34, 0.06), (0.0, 0.08)])]),
    'r': (0.28, [(False, [(0, 0), (0, 0.62)]), (True, [(0, 0.38), (0.12, 0.60), (0.28, 0.58)])]),
    's': (0.34, [(True, [(0.33, 0.52), (0.16, 0.63), (0.03, 0.48), (0.30, 0.22), (0.22, 0.0), (0.0, 0.08)])]),
    't': (0.34, [(True, [(0.14, 0.86), (0.14, 0.20), (0.22, 0.01), (0.34, 0.06)]),
                 (False, [(0, 0.60), (0.32, 0.60)])]),
    'u': (0.40, [(True, [(0, 0.62), (0.01, 0.18), (0.18, 0.0), (0.38, 0.18)]), (False, [(0.40, 0.62), (0.40, 0)])]),
    'y': (0.42, [(False, [(0, 0.62), (0.22, 0.04)]), (True, [(0.42, 0.62), (0.20, -0.04), (0.02, -0.28)])]),
}

GAP = 0.20


def width(text: str) -> float:
    """Return the width of a line of text, one capital high."""
    return sum(LETTERS[letter][0] + GAP for letter in text) - GAP


def strokes(text: str) -> list[tuple[bool, list[tuple[float, float]]]]:
    """Return the pen strokes of a line of text, starting at the left end of its foot line."""
    result = []
    at = 0.0
    for letter in text:
        wide, lines = LETTERS[letter]
        result.extend((curved, [(x + at, y) for x, y in points]) for curved, points in lines)
        at += wide + GAP
    return result
