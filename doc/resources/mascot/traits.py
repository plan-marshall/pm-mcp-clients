"""The traits of the mascot: every feature that may vary, as a named number with its range.

A candidate is nothing but a value for each trait. The first value of a trait is the one of the source picture, so an
empty set of values draws the source bear. Lengths are in units of 100 px of the source picture (`1122` x `1402`).

This file needs neither Blender nor numpy.
"""

from collections.abc import Mapping
from dataclasses import dataclass

ASPECTS: dict[str, str] = {
    'shape': 'Shape',
    'ears': 'Ears',
    'eyes': 'Eyes and brows',
    'muzzle': 'Muzzle and mouth',
    'hat': 'Hat',
    'clothes': 'Clothes',
    'line': 'Line',
    'shade': 'Shade',
    'colours': 'Colours and coat',
    'finish': 'Finish: grain, wear, print',
}


@dataclass(frozen=True, slots=True)
class Trait:
    """One feature that may vary."""

    aspect: str
    source: float
    low: float
    high: float
    less: str
    more: str


def _t(aspect: str, source: float, low: float, high: float, less: str, more: str) -> Trait:
    return Trait(aspect, source, low, high, less, more)


TRAITS: dict[str, Trait] = {
    # Shape: head, body, limbs
    'head_w': _t('shape', 2.38, 2.0, 3.5, 'narrower head', 'wider head'),
    'head_h': _t('shape', 4.90, 3.8, 5.8, 'lower head', 'taller head'),
    'head_low': _t('shape', 0.39, 0.25, 0.55, 'cheeks sit lower', 'cheeks sit higher'),
    'head_top': _t('shape', 1.85, 1.5, 3.2, 'head narrows to the top', 'head stays wide to the top'),
    'head_jaw': _t('shape', 2.25, 1.7, 3.6, 'rounder jaw', 'blunter, squarer jaw'),
    'sink': _t('shape', 0.45, 0.0, 2.0, 'head sits higher on the body', 'no neck, head sinks into the body'),
    'shoulder_w': _t('shape', 2.30, 1.6, 3.2, 'narrower shoulders', 'wider shoulders'),
    'belly_w': _t('shape', 2.62, 2.1, 3.7, 'slimmer belly', 'fuller belly'),
    'belly_low': _t('shape', 0.35, 0.05, 0.6, 'belly hangs lower', 'belly sits higher'),
    'hip_w': _t('shape', 2.55, 1.9, 3.5, 'narrower hips', 'wider hips'),
    'torso_h': _t('shape', 4.90, 2.8, 6.2, 'shorter body', 'longer body'),
    'leg_len': _t('shape', 2.95, 1.3, 4.2, 'shorter legs', 'longer legs'),
    'leg_w': _t('shape', 1.06, 0.6, 1.4, 'thinner legs', 'thicker legs'),
    'foot_w': _t('shape', 1.20, 0.8, 1.8, 'smaller feet', 'bigger feet'),
    'foot_h': _t('shape', 0.98, 0.5, 1.4, 'flatter feet', 'higher feet'),
    'arm_w': _t('shape', 0.84, 0.5, 1.2, 'thinner arms', 'thicker arms'),
    'arm_len': _t('shape', 4.10, 2.4, 5.6, 'shorter arms', 'longer arms'),
    'paw': _t('shape', 1.00, 0.6, 1.3, 'smaller paws', 'bigger paws'),
    'tuft': _t('shape', 0.60, 0.0, 1.0, 'smaller cheek tufts', 'bigger cheek tufts'),
    # Ears
    'ear_len': _t('ears', 1.25, 0.6, 2.8, 'shorter ears', 'longer ears'),
    'ear_w': _t('ears', 0.66, 0.35, 1.2, 'narrower ears', 'wider ears'),
    'ear_z': _t('ears', 0.665, 0.4, 0.9, 'lower ears', 'higher ears'),
    'ear_angle': _t('ears', 32.0, -80.0, 80.0, 'hanging ears', 'upright ears'),
    'ear_bend': _t('ears', 0.0, -70.0, 70.0, 'ear tips bent down', 'ear tips bent up'),
    'ear_petal': _t('ears', 0.5, 0.25, 0.75, 'ears widest at the root', 'ears widest near the tip'),
    # Eyes and brows
    'eye_x': _t('eyes', 0.87, 0.6, 2.2, 'eyes closer together', 'eyes further out'),
    'eye_z': _t('eyes', 0.50, 0.35, 0.7, 'lower eyes', 'higher eyes'),
    'eye_w': _t('eyes', 0.25, 0.15, 0.6, 'narrower eyes', 'wider eyes'),
    'eye_h': _t('eyes', 0.34, 0.15, 0.65, 'lower eyes in height', 'taller eyes'),
    'eye_light': _t('eyes', 0.25, 0.15, 0.5, 'smaller light in the eye', 'bigger light in the eye'),
    'brow_len': _t('eyes', 0.45, 0.0, 0.8, 'shorter brows', 'longer brows'),
    'brow_w': _t('eyes', 0.13, 0.05, 0.2, 'thinner brows', 'thicker brows'),
    'brow_gap': _t('eyes', 0.42, 0.2, 0.7, 'brows closer to the eyes', 'brows higher above the eyes'),
    # Muzzle and mouth
    'muz_w': _t('muzzle', 1.27, 0.8, 2.0, 'narrower muzzle', 'wider muzzle'),
    'muz_h': _t('muzzle', 0.90, 0.5, 1.4, 'lower muzzle', 'taller muzzle'),
    'muz_z': _t('muzzle', 0.255, 0.15, 0.45, 'muzzle sits lower', 'muzzle sits higher'),
    'muz_out': _t('muzzle', 0.45, 0.1, 1.2, 'flatter, blunter face', 'longer snout'),
    'nose_w': _t('muzzle', 0.41, 0.15, 0.65, 'smaller nose', 'bigger nose'),
    'nose_h': _t('muzzle', 0.25, 0.1, 0.45, 'flatter nose', 'taller nose'),
    'nose_z': _t('muzzle', 0.75, 0.2, 1.0, 'nose sits lower', 'nose sits higher'),
    'mouth_w': _t('muzzle', 0.78, 0.35, 1.2, 'smaller mouth', 'wider mouth'),
    'smile': _t('muzzle', 0.45, 0.05, 0.9, 'calmer smile', 'bigger smile'),
    'cleft': _t('muzzle', 0.0, 0.0, 1.0, 'one curved mouth', 'split upper lip'),
    'teeth': _t('muzzle', 0.0, 0.0, 0.6, 'smaller front teeth', 'bigger front teeth'),
    # Hat
    'hat_size': _t('hat', 1.00, 0.6, 1.3, 'smaller hat', 'bigger hat'),
    'hat_z': _t('hat', 0.695, 0.55, 0.95, 'hat sits deeper', 'hat sits higher'),
    'hat_tall': _t('hat', 1.00, 0.6, 1.4, 'lower crown', 'taller crown'),
    'hat_dent': _t('hat', 0.32, 0.0, 0.7, 'smoother crown', 'deeper dent in the crown'),
    'brim_w': _t('hat', 1.00, 0.7, 1.4, 'narrower brim', 'wider brim'),
    'brim_up': _t('hat', 0.0, -40.0, 45.0, 'brim hangs lower', 'brim turned up more'),
    'hat_tilt': _t('hat', 0.0, -14.0, 14.0, 'hat tipped to the left', 'hat tipped to the right'),
    'star': _t('hat', 1.18, 0.8, 1.6, 'smaller star', 'bigger star'),
    # Clothes
    'vest_open': _t('clothes', 0.48, 0.2, 1.8, 'vest closer together', 'vest more open'),
    'shirt': _t('clothes', 1.0, 0.0, 1.0, 'no shirt, the coat shows', 'a shirt'),
    'trousers': _t('clothes', 1.0, 0.0, 1.0, 'no trousers, the coat shows', 'trousers'),
    'belt': _t('clothes', 1.0, 0.0, 1.0, 'no belt', 'a belt'),
    'holster': _t('clothes', 1.0, 0.0, 1.0, 'no holster', 'a holster'),
    'scarf': _t('clothes', 0.0, 0.0, 1.0, 'no neckerchief', 'a neckerchief'),
    'buckle': _t('clothes', 0.5, 0.0, 1.0, 'thinner line round the buckle', 'thicker line round the buckle'),
    'holster_size': _t('clothes', 1.10, 0.8, 1.4, 'smaller holster', 'bigger holster'),
    'holster_x': _t('clothes', 0.0, 0.0, 1.0, 'holster at the side', 'holster further to the front'),
    'holster_in': _t('clothes', 0.0, 0.0, 1.0, 'a grip in the holster', 'a rolled plan in the holster'),
    'board': _t('clothes', 1.0, 0.6, 1.1, 'smaller clipboard', 'bigger clipboard'),
    # Line
    'line_w': _t('line', 0.125, 0.07, 0.26, 'thinner outline', 'thicker outline'),
    'line_in': _t('line', 0.08, 0.03, 0.14, 'thinner lines inside', 'thicker lines inside'),
    'line_swell': _t('line', 0.15, 0.0, 0.7, 'more even line', 'line swells more on the shaded side'),
    'detail': _t('line', 1.0, 0.0, 1.0, 'fewer seams and folds', 'more seams and folds'),
    # Shade
    'shade': _t('shade', 0.50, 0.0, 1.0, 'less shade', 'more shade'),
    'light': _t('shade', 0.25, 0.0, 1.0, 'fewer light areas', 'more light areas'),
    'shade_deep': _t('shade', 0.5, 0.1, 1.0, 'paler shade', 'darker shade'),
    'chin': _t('shade', 0.4, 0.0, 1.0, 'less shade under the chin', 'more shade under the chin'),
    'cast': _t('shade', 0.5, 0.0, 1.0, 'less shade where parts meet', 'more shade where parts meet'),
    'volume': _t('shade', 0.45, 0.0, 1.0, 'flatter colours', 'rounder, fuller forms'),
    'core': _t('shade', 0.6, 0.0, 1.0, 'one shade only', 'a darker core inside the shade'),
    'rim': _t('shade', 0.5, 0.0, 1.0, 'no light rim inside the line', 'a light rim inside the line'),
    'soft': _t('shade', 0.25, 0.0, 1.0, 'harder edge of the shade', 'softer edge of the shade'),
    'grain': _t('shade', 0.4, 0.0, 1.0, 'smoother colour', 'more paper grain'),
    # Colours and coat
    'fur_hue': _t('colours', 30.0, 14.0, 42.0, 'redder coat', 'more yellow coat'),
    'fur_sat': _t('colours', 0.88, 0.4, 1.0, 'calmer orange', 'stronger orange'),
    'fur_light': _t('colours', 0.515, 0.4, 0.72, 'darker orange', 'lighter orange'),
    'blaze': _t('colours', 0.0, 0.0, 1.0, 'narrower light stripe on the face', 'wider light stripe on the face'),
    'patch': _t('colours', 0.0, 0.0, 1.0, 'smaller dark patch', 'bigger dark patch'),
    'patch_dark': _t('colours', 0.5, 0.0, 1.0, 'lighter patch colour', 'darker patch colour'),
    'whorl': _t('colours', 0.0, 0.0, 1.0, 'no whorl in the coat', 'a whorl in the coat'),
    # Finish, laid over the finished picture (finish.py)
    'f_grain': _t('finish', 0.0, 0.0, 1.0, 'smoother print', 'coarser print grain'),
    'f_worn': _t('finish', 0.0, 0.0, 1.0, 'as new', 'colour worn off'),
    'f_edge': _t('finish', 0.0, 0.0, 1.0, 'wear everywhere alike', 'wear mostly along the edges'),
    'f_through': _t('finish', 0.0, 0.0, 1.0, 'paper shows in the worn places', 'the page shows through the worn places'),
    'f_dots': _t('finish', 0.0, 0.0, 1.0, 'no dots', 'the dots of an old comic'),
    'f_shift': _t('finish', 0.0, 0.0, 1.0, 'colours meet the lines', 'colours printed beside the lines'),
    'f_fade': _t('finish', 0.0, 0.0, 1.0, 'fresh colours', 'colours faded by the sun'),
    'f_rough': _t('finish', 0.0, 0.0, 1.0, 'clean edge', 'rough edge as cut by hand'),
}


def source_values() -> dict[str, float]:
    """Return the values of the bear of the source picture."""
    return {name: trait.source for name, trait in TRAITS.items()}


def complete(values: Mapping[str, float]) -> dict[str, float]:
    """Fill a set of values with those of the source picture and check it.

    Args:
        values: Values by trait name; a trait that is left out takes the source's value.

    Returns:
        A value for every trait.

    Raises:
        ValueError: A name is no trait, or a value lies outside the range of its trait.
    """
    unknown = sorted(set(values) - set(TRAITS))
    if unknown:
        raise ValueError(f'No such trait: {", ".join(unknown)}')
    result = source_values()
    for name, value in values.items():
        trait = TRAITS[name]
        if not trait.low <= value <= trait.high:
            raise ValueError(f'{name} = {value} lies outside {trait.low} to {trait.high}')
        result[name] = float(value)
    return result


def in_words(before: Mapping[str, float], after: Mapping[str, float], at_most: int = 6) -> list[str]:
    """Say what changed from one set of values to another, the largest change first.

    Args:
        before: The complete values compared with.
        after: The complete values described.
        at_most: How many changes are named.

    Returns:
        Short phrases, empty when nothing changed enough to be named.
    """
    changes: list[tuple[float, str]] = []
    for name, trait in TRAITS.items():
        share = (after[name] - before[name]) / (trait.high - trait.low)
        if abs(share) >= 0.04:
            changes.append((abs(share), trait.more if share > 0 else trait.less))
    changes.sort(key=lambda change: -change[0])
    return [words for _, words in changes[:at_most]]
