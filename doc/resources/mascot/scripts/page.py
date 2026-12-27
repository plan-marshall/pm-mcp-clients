"""The pages to choose on: one for each generation, and the family tree. They open from disk, without a server."""

import html
import json
import shutil
from collections.abc import Mapping, Sequence
from pathlib import Path

import traits

TEMPLATE = Path(__file__).resolve().parent / 'page.html'


def _words(candidate: Mapping, known: Mapping[int, Mapping]) -> tuple[str, list[str]]:
    """Say what a candidate is compared with, and what differs."""
    if candidate['parents']:
        parent = candidate['parents'][0]
        return f'Compared with {parent}', traits.in_words(known[parent]['values'], candidate['values'])
    return 'Compared with the source picture', traits.in_words(traits.source_values(), candidate['values'])


def _fill(target: Path, data: Mapping, title: str) -> None:
    text = TEMPLATE.read_text(encoding='utf-8')
    safe = json.dumps(data).replace('<', '\\u003c')
    target.write_text(text.replace('__TITLE__', html.escape(title)).replace('__DATA__', safe), encoding='utf-8')


def write(folder: Path, candidates: Sequence[Mapping], choices: Sequence[Mapping], frozen: Mapping[str, int],
          picture: Path | None, name: str) -> None:
    """Write all pages.

    Args:
        folder: The folder of the family.
        candidates: Every candidate ever shown.
        choices: The choices so far, as text.
        frozen: The candidate each frozen aspect comes from.
        picture: A picture to compare with; it is copied into the folder once. Without one the pages leave it out.
        name: The name of the family, which every choice carries.
    """
    if picture and not (folder / 'source.png').exists():
        shutil.copyfile(picture, folder / 'source.png')
    known = {candidate['number']: candidate for candidate in candidates}
    shown = []
    for candidate in candidates:
        base, words = _words(candidate, known)
        shown.append({'number': candidate['number'], 'generation': candidate['generation'], 'line': candidate['line'],
                      'parents': candidate['parents'], 'note': candidate['note'], 'base': base, 'words': words,
                      'folder': f'g{candidate["generation"]:02d}'})
    last = max((candidate['generation'] for candidate in candidates), default=0)
    common = {'family': name, 'source': (folder / 'source.png').exists(), 'candidates': shown, 'choices': list(choices), 'frozen': dict(frozen), 'aspects': traits.ASPECTS,
              'last': last}
    for generation in range(1, last + 1):
        _fill(folder / f'generation-{generation}.html', {**common, 'generation': generation},
              f'Marshal, generation {generation}')
    _fill(folder / 'index.html', {**common, 'generation': 0}, 'Marshal, family tree')
