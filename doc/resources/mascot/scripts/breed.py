"""Breed the mascot in generations.

    python3 breed.py start --family DIR --hand first.json      the first generation, written by hand
    python3 breed.py next --family DIR --choice choice.txt     the next one, from the text the page copied
    python3 breed.py page --family DIR                         write the pages again

The family lives in one folder: `family.json` holds every candidate ever shown and every choice, `gNN/` the pictures.
Nothing in it is ever deleted. This file needs neither Blender nor numpy; it starts Blender to draw.
"""

import argparse
import contextlib
import fcntl
import json
import random
import re
import secrets
import subprocess
import tempfile
from collections.abc import Iterator, Mapping, Sequence
from concurrent.futures import ThreadPoolExecutor
from dataclasses import asdict, dataclass, field, replace
from pathlib import Path

import page
import traits
from traits import ASPECTS, TRAITS

SWITCHES = tuple(name for name, trait in TRAITS.items() if trait.switch)
VISIBLE = 1.0  # two candidates nearer than this look the same at 200 px
AMOUNTS = (0.05, 0.09, 0.07, 0.12)
BOLD = 0.24
TRIES = 200  # for one candidate; by then every value has long reached the ends of its range
RUNS = 4  # Blender runs side by side


@dataclass(frozen=True, slots=True)
class Candidate:
    """One version of the mascot: nothing but a value for each trait, and where it comes from."""

    number: int
    generation: int
    line: str
    parents: tuple[int, ...]
    values: dict[str, float]
    note: str = ''


@dataclass(frozen=True, slots=True)
class Choice:
    """What the operator chose on the page of a generation."""

    generation: int
    favourite: int | None = None
    keep: tuple[int, ...] = ()
    out: tuple[int, ...] = ()
    take: dict[str, int] = field(default_factory=dict)
    push: dict[str, int] = field(default_factory=dict)
    freeze: tuple[str, ...] = ()
    open: tuple[str, ...] = ()
    words: str = ''
    family: str = ''
    after: int = 0  # how many choices the family had when the page was written


def read_choice(text: str) -> Choice:
    """Read the short text the page copies.

    Args:
        text: The text as it was pasted.

    Returns:
        The choice.

    Raises:
        ValueError: A line is neither a list of candidates nor an aspect.
    """
    lines = text.strip().splitlines()
    head = re.fullmatch(r'\s*MARSHAL generation (\d+) of family (\w+) after (\d+) choices\s*', lines[0]) if lines else None
    if not head:
        raise ValueError('The text does not begin with "MARSHAL generation <number> of family <name> after <number> choices"')
    numbers: dict[str, tuple[int, ...]] = {}
    take: dict[str, int] = {}
    push: dict[str, int] = {}
    marks: dict[str, list[str]] = {'freeze': [], 'open': []}
    words = ''
    for at, line in enumerate(lines[1:], start=1):
        name, _, rest = (part.strip() for part in line.partition(':'))
        if name == 'words':
            words = '\n'.join([rest, *lines[at + 1 :]]).strip()
            break
        if name in ('favourite', 'keep', 'out'):
            numbers[name] = tuple(int(number) for number in re.findall(r'\d+', rest))
        elif name in ASPECTS:
            for wish in (part.strip() for part in rest.split(',')):
                if origin := re.fullmatch(r'from (\d+)', wish):
                    take[name] = int(origin[1])
                elif wish in ('more', 'less'):
                    push[name] = 1 if wish == 'more' else -1
                elif wish in marks:
                    marks[wish].append(name)
                else:
                    raise ValueError(f'Not understood: {line!r}')
        elif line.strip():
            raise ValueError(f'Not understood: {line!r}')
    favourite = numbers.get('favourite', ())
    return Choice(int(head[1]), favourite[0] if favourite else None, numbers.get('keep', ()), numbers.get('out', ()),
                  take, push, tuple(marks['freeze']), tuple(marks['open']), words, head[2], int(head[3]))


def _aspect(name: str) -> list[str]:
    return [trait for trait, about in TRAITS.items() if about.aspect == name]


def distance(one: Mapping[str, float], two: Mapping[str, float]) -> float:
    """How far two sets of values lie apart: the sum of their differences, each as a share of its range."""
    return sum(abs(one[name] - two[name]) / (trait.high - trait.low) for name, trait in TRAITS.items())


def cross(parents: Sequence[Candidate], take: Mapping[str, int], rng: random.Random) -> dict[str, float]:
    """Mix parents aspect by aspect.

    Args:
        parents: The parents to choose from.
        take: The candidate an aspect must come from, by its number.
        rng: The source of chance.

    Returns:
        The values of the child. An aspect comes whole from one parent, or now and then from the middle of two.
    """
    by_number = {parent.number: parent for parent in parents}
    values: dict[str, float] = {}
    for aspect in ASPECTS:
        names = _aspect(aspect)
        if aspect in take:
            values |= {name: by_number[take[aspect]].values[name] for name in names}
            continue
        one, two = rng.choice(parents), rng.choice(parents)
        share = 0.5 if rng.random() < 0.3 else 0.0
        for name in names:
            mixed = one.values[name] * (1 - share) + two.values[name] * share
            values[name] = one.values[name] if name in SWITCHES else mixed
    return values


def vary(values: Mapping[str, float], amount: float, rng: random.Random, frozen: Sequence[str] = ()) -> dict[str, float]:
    """Change values by chance.

    Args:
        values: The values to begin with.
        amount: How far a value moves, as a share of its range.
        rng: The source of chance.
        frozen: Aspects that stay as they are.
    """
    result = dict(values)
    for name, trait in TRAITS.items():
        chance, step = rng.random(), rng.gauss(0, 1)
        if trait.aspect in frozen:
            continue
        if name in SWITCHES:
            if chance < amount / 3:
                result[name] = 1.0 - round(values[name])
        elif chance < 0.6:
            moved = values[name] + step * amount * (trait.high - trait.low)
            result[name] = min(trait.high, max(trait.low, moved))
    return result


def push(values: Mapping[str, float], base: Mapping[str, float], aspects: Mapping[str, int]) -> dict[str, float]:
    """Go further in the direction in which a candidate differs from a base, or back toward it.

    Args:
        values: The values of the candidate.
        base: What it is compared with, as a rule the first figure.
        aspects: 1 for more and -1 for less, by aspect.
    """
    result = dict(values)
    for aspect, way in aspects.items():
        for name in _aspect(aspect):
            if name not in SWITCHES:
                moved = values[name] + way * 0.4 * (values[name] - base[name])
                result[name] = min(TRAITS[name].high, max(TRAITS[name].low, moved))
    return result


def settle(choice: Choice, frozen: Mapping[str, int]) -> dict[str, int]:
    """Say which candidate each frozen aspect comes from, once a choice has opened some and frozen others.

    Raises:
        ValueError: An aspect is frozen, but the choice names no candidate it could come from.
    """
    result = {aspect: number for aspect, number in frozen.items() if aspect not in choice.open}
    best = choice.favourite or next(iter(choice.keep), None)
    for aspect in choice.freeze:
        origin = choice.take.get(aspect, best)
        if origin is None:
            raise ValueError(f'To freeze {aspect}, choose a favourite or say which candidate it comes from')
        result[aspect] = origin
    return result


def next_generation(family: Sequence[Candidate], choice: Choice, frozen: Mapping[str, int], seed: int,
                    size: int = 7) -> list[Candidate]:
    """Breed the next generation; the same seed gives the same one.

    Args:
        family: Every candidate so far.
        choice: What the operator chose.
        frozen: The candidate each frozen aspect comes from.
        seed: The start of chance.
        size: How many candidates.

    Returns:
        The best one unchanged, children of the chosen parents, and a bold one last.

    Raises:
        ValueError: The choice names an unknown candidate or leaves none, every aspect is frozen, or the open ones leave too
            little room for candidates that differ.
    """
    if set(frozen) >= set(ASPECTS):
        raise ValueError('Every aspect is frozen, so nothing is left to vary; open one')
    rng = random.Random(seed)
    known = {candidate.number: candidate for candidate in family}
    kept = [number for number in dict.fromkeys((choice.favourite, *choice.keep)) if number is not None]
    strange = {*kept, *choice.take.values(), *frozen.values()} - set(known)
    if strange:
        raise ValueError(f'No such candidate: {", ".join(map(str, sorted(strange)))}')
    if not kept:
        kept = [c.number for c in family if c.generation == choice.generation and c.number not in choice.out]
    if not kept:
        raise ValueError(f'Every candidate of generation {choice.generation} is out; keep at least one')
    best = known[kept[0]]
    take = {**choice.take, **frozen}
    held = {name: known[number].values[name] for aspect, number in frozen.items() for name in _aspect(aspect)}
    first = max(known) + 1
    generation = max(candidate.generation for candidate in family) + 1
    children = [replace(best, number=first, generation=generation, parents=tuple(dict.fromkeys((best.number, *frozen.values()))),
                        values={**best.values, **held}, note='the favourite, unchanged')]

    def child(rank: int, amount: float, bold: bool) -> Candidate:
        pair = [best.number, kept[1 + rank % (len(kept) - 1)]] if len(kept) > 1 else [best.number]
        parents = [known[number] for number in dict.fromkeys([*pair, *take.values()])]
        values = cross(parents, take, rng)
        values = push(values, traits.source_values(), choice.push)
        values = {**vary(values, amount, rng, tuple(frozen)), **held}
        origin = tuple(parent.number for parent in parents)
        return Candidate(first + 1 + rank, generation, 'bold' if bold else best.line, origin, values)

    for rank in range(size - 1):
        bold = rank == size - 2
        amount = BOLD if bold else AMOUNTS[rank % len(AMOUNTS)]
        for _ in range(TRIES):
            candidate = child(rank, amount, bold)
            apart = [distance(candidate.values, other.values) for other in children]
            reach = max((distance(children[0].values, other.values) for other in children), default=0)
            if min(apart) >= VISIBLE and (not bold or apart[0] > reach):
                break
            amount *= 1.15
        else:
            raise ValueError(f'The open aspects leave too little room for {size} candidates that differ; open another one')
        children.append(candidate)
    return children


# --- the family on disk -----------------------------------------------------------------------------------------------


@contextlib.contextmanager
def alone(folder: Path) -> Iterator[None]:
    """Keep other commands away from a family, from reading it to writing it; the lock ends with the command.

    Raises:
        BlockingIOError: Another command works on this family.
    """
    folder.mkdir(parents=True, exist_ok=True)
    with (folder / 'family.lock').open('w', encoding='utf-8') as lock:
        try:
            fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        except BlockingIOError as error:
            raise BlockingIOError(f'Another command works on the family in {folder}; wait for it') from error
        yield


@dataclass(slots=True)
class Family:
    """Every candidate, every choice and what is frozen."""

    folder: Path
    candidates: list[Candidate] = field(default_factory=list)
    choices: list[dict] = field(default_factory=list)
    frozen: dict[str, int] = field(default_factory=dict)
    name: str = field(default_factory=lambda: secrets.token_hex(3))  # a choice names it, so that it reaches no other family

    @classmethod
    def load(cls, folder: Path) -> 'Family':
        """Read the family, an empty one when there is none yet."""
        file = folder / 'family.json'
        if not file.exists():
            return cls(folder)
        data = json.loads(file.read_text(encoding='utf-8'))
        # a trait that is younger than a candidate had no effect on it, which is its lowest value; one that is gone is left out
        young = {name: trait.low for name, trait in TRAITS.items()}
        people = [Candidate(**{**entry, 'parents': tuple(entry['parents']), 'values': {**young, **{k: v for k, v in entry['values'].items() if k in young}}})
                  for entry in data['candidates']]
        return cls(folder, people, data['choices'], data['frozen'], data['name'])

    def save(self) -> None:
        """Write the family; the old file is replaced in one step."""
        data = {'name': self.name, 'candidates': [asdict(c) for c in self.candidates], 'choices': self.choices, 'frozen': self.frozen}
        draft = self.folder / 'family.json.new'
        draft.write_text(json.dumps(data, indent=1), encoding='utf-8')
        draft.replace(self.folder / 'family.json')

    def draw(self, generation: int, poses: Sequence[str] = ('source', 'welcome'), high: int = 1100) -> None:
        """Draw the pictures of a generation in a few runs of Blender at a time."""
        folder = self.folder / f'g{generation:02d}'
        folder.mkdir(parents=True, exist_ok=True)
        # each attempt has a folder of its own, so a run of Blender left over from a broken one cannot change a picture
        with tempfile.TemporaryDirectory(dir=self.folder) as drafts:
            self._draw_into(Path(drafts), generation, poses, high)
            for picture in Path(drafts).glob('*.png'):
                picture.replace(folder / picture.name)

    def _draw_into(self, folder: Path, generation: int, poses: Sequence[str], high: int) -> None:
        jobs = [{'values': c.values, 'pose': pose, 'out': str(folder / f'c{c.number:03d}-{pose}.png'), 'high': high}
                for c in self.candidates if c.generation == generation for pose in poses]
        script = Path(__file__).resolve().parent / 'stage.py'

        def run(part: int) -> None:
            file = folder / f'jobs-{part}.json'
            file.write_text(json.dumps(jobs[part::RUNS]), encoding='utf-8')
            command = ['blender', '-b', '--factory-startup', '--python-exit-code', '1', '--python', str(script), '--',
                       '--jobs', str(file)]
            subprocess.run(command, check=True, capture_output=True, text=True)

        with ThreadPoolExecutor(RUNS) as pool:
            list(pool.map(run, range(min(RUNS, len(jobs)))))
        missing = [job['out'] for job in jobs if not Path(job['out']).exists()]
        if missing:
            raise FileNotFoundError(f'Blender left out {missing}')

    def write_pages(self, picture: Path | None) -> None:
        """Write the page of each generation and the family tree."""
        page.write(self.folder, [asdict(c) for c in self.candidates], self.choices, self.frozen, picture, self.name)


def _start(family: Family, hand: Path) -> int:
    if family.candidates:  # as after a run that broke off once the family was saved; `page` then writes its pages
        raise ValueError(f'The family in {family.folder} already has candidates; go on with "next", or write its pages with "page"')
    entries = json.loads(hand.read_text(encoding='utf-8'))
    for number, entry in enumerate(entries, start=1):
        family.candidates.append(Candidate(number, 1, entry['line'], (), traits.complete(entry['values']), entry.get('note', '')))
    return 1


def _next(family: Family, options: argparse.Namespace) -> int:
    text = options.choice.read_text(encoding='utf-8')
    choice = read_choice(text)
    if choice.family != family.name:
        raise ValueError(f'The choice was made for the family {choice.family}, and this is {family.name}')
    if choice.after != len(family.choices):
        raise ValueError('The page is older than the family, so it may show aspects frozen that are not; load it again')
    family.frozen = settle(choice, family.frozen)
    children = next_generation(family.candidates, choice, family.frozen, options.seed, options.size)
    if options.hand:  # changes by hand, by the place in the generation: what the words of the choice ask for
        for place, change in json.loads(options.hand.read_text(encoding='utf-8')).items():
            old = children[int(place)]
            children[int(place)] = replace(old, values=traits.complete({**old.values, **change.get('values', {})}),
                                           note=change.get('note', old.note), line=change.get('line', old.line),
                                           parents=tuple(change.get('parents', old.parents)))
    family.choices.append({'generation': choice.generation, 'text': text, 'seed': options.seed})
    family.candidates.extend(children)
    return children[0].generation


def main() -> None:
    """Read the command line, breed, draw and write the pages."""
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('step', choices=('start', 'next', 'page'))
    parser.add_argument('--family', type=Path, required=True)
    parser.add_argument('--hand', type=Path, help='values written by hand')
    parser.add_argument('--choice', type=Path, help='the text the page copied')
    parser.add_argument('--picture', type=Path, help='a picture to compare with, shown beside the candidates')
    parser.add_argument('--seed', type=int, default=1)
    parser.add_argument('--size', type=int, default=7)
    options = parser.parse_args()
    with alone(options.family):
        family = Family.load(options.family)
        if options.step != 'page':
            generation = _start(family, options.hand) if options.step == 'start' else _next(family, options)
            family.draw(generation)
            family.save()
        family.write_pages(options.picture)


if __name__ == '__main__':
    main()
