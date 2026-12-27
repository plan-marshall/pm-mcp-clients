"""Tests of the breeding: `python3 -m unittest test_breed` in this folder; needs neither Blender nor numpy."""

import argparse
import itertools
import json
import random
import tempfile
import unittest
from pathlib import Path
from unittest import mock

import breed
import traits
from breed import Candidate, Choice

EARS = [name for name, trait in traits.TRAITS.items() if trait.aspect == 'ears']
EYES = [name for name, trait in traits.TRAITS.items() if trait.aspect == 'eyes']


def candidate(number: int, share: float, generation: int = 1) -> Candidate:
    """A candidate whose values all lie at one share of their ranges."""
    values = {name: min(trait.high, trait.low + share * (trait.high - trait.low)) for name, trait in traits.TRAITS.items()}
    return Candidate(number, generation, 'close', (), values)


class CrossTest(unittest.TestCase):
    def test_takes_an_aspect_from_the_parent_that_was_named(self) -> None:
        one, two = candidate(1, 0.2), candidate(2, 0.8)
        for seed in range(12):
            child = breed.cross([one, two], {'ears': 1, 'eyes': 2}, random.Random(seed))
            self.assertEqual({n: one.values[n] for n in EARS}, {n: child[n] for n in EARS})
            self.assertEqual({n: two.values[n] for n in EYES}, {n: child[n] for n in EYES})

    def test_mixes_whole_aspects_and_stays_between_the_parents(self) -> None:
        one, two = candidate(1, 0.2), candidate(2, 0.8)
        origins = set()
        for seed in range(20):
            child = breed.cross([one, two], {}, random.Random(seed))
            for name in traits.TRAITS:
                low, high = sorted((one.values[name], two.values[name]))
                self.assertTrue(low <= child[name] <= high, name)
            origins.add(tuple(child[n] == one.values[n] for n in ('head_w', 'ear_len', 'eye_x', 'muz_w', 'star')))
        self.assertGreater(len(origins), 3)


class VaryTest(unittest.TestCase):
    def test_leaves_a_frozen_aspect_unchanged(self) -> None:
        one = candidate(1, 0.5)
        child = breed.vary(one.values, 0.3, random.Random(3), frozen=('ears',))
        self.assertEqual({n: one.values[n] for n in EARS}, {n: child[n] for n in EARS})
        self.assertNotEqual({n: one.values[n] for n in EYES}, {n: child[n] for n in EYES})

    def test_varies_a_lot_more_with_a_larger_amount(self) -> None:
        one = candidate(1, 0.5)
        small = breed.vary(one.values, 0.04, random.Random(5))
        large = breed.vary(one.values, 0.30, random.Random(5))
        self.assertGreater(breed.distance(one.values, large), 3 * breed.distance(one.values, small))

    def test_keeps_every_value_in_its_range_and_a_switch_whole(self) -> None:
        whole = ('shirt', 'trousers', 'belt', 'holster', 'holster_in')
        self.assertEqual(set(whole), set(breed.SWITCHES))
        for share, seed in itertools.product((0.0, 1.0), range(9)):
            child = breed.vary(candidate(1, share).values, 0.6, random.Random(seed))
            self.assertEqual(child, traits.complete(child))
            for name in whole:
                self.assertIn(child[name], (0.0, 1.0), name)


class PushTest(unittest.TestCase):
    def test_more_goes_further_from_the_source_and_less_goes_back(self) -> None:
        base = traits.source_values()
        values = {**base, 'ear_len': base['ear_len'] + 0.4}
        self.assertGreater(breed.push(values, base, {'ears': 1})['ear_len'], values['ear_len'])
        less = breed.push(values, base, {'ears': -1})['ear_len']
        self.assertTrue(base['ear_len'] < less < values['ear_len'])


class ChoiceTest(unittest.TestCase):
    def test_reads_the_text_of_the_page(self) -> None:
        text = (
            'MARSHAL generation 2 of family 3fa9c1 after 1 choices\nfavourite: 11\nkeep: 11, 9\nout: 12\nears: from 9, more\neyes: freeze\n'
            'shape: from 11, less, freeze\nhat: open\nwords: the nose\nis too big\n'
        )
        choice = breed.read_choice(text)
        self.assertEqual(
            Choice(2, 11, (11, 9), (12,), {'ears': 9, 'shape': 11}, {'ears': 1, 'shape': -1}, ('eyes', 'shape'),
                   ('hat',), 'the nose\nis too big', '3fa9c1', 1),
            choice,
        )

    def test_names_a_line_it_does_not_understand(self) -> None:
        with self.assertRaisesRegex(ValueError, 'tail'):
            breed.read_choice('MARSHAL generation 2 of family 3fa9c1 after 1 choices\ntail: from 9\n')


class SettleTest(unittest.TestCase):
    def test_freezes_from_the_named_one_or_the_best_one_and_opens_again(self) -> None:
        choice = Choice(1, favourite=4, keep=(6,), take={'ears': 6}, freeze=('ears', 'eyes'), open=('hat',))
        self.assertEqual({'line': 2, 'ears': 6, 'eyes': 4}, breed.settle(choice, {'line': 2, 'hat': 3}))

    def test_says_that_a_frozen_aspect_needs_a_candidate(self) -> None:
        with self.assertRaisesRegex(ValueError, 'eyes'):
            breed.settle(Choice(1, freeze=('eyes',)), {})


class FamilyTest(unittest.TestCase):
    def test_reads_a_candidate_with_a_trait_that_is_gone_and_without_one_that_is_new(self) -> None:
        with tempfile.TemporaryDirectory() as folder:
            family = breed.Family(Path(folder), [candidate(1, 0.5)])
            family.save()
            file = Path(folder) / 'family.json'
            data = json.loads(file.read_text(encoding='utf-8'))
            values = data['candidates'][0]['values']
            values['gone'] = 1.0
            del values['ear_len']
            file.write_text(json.dumps(data), encoding='utf-8')
            read = breed.Family.load(Path(folder)).candidates[0].values
        self.assertEqual(read, traits.complete(read))
        self.assertEqual(traits.TRAITS['ear_len'].low, read['ear_len'])

    def test_keeps_its_name_and_no_other_family_has_it(self) -> None:
        with tempfile.TemporaryDirectory() as one, tempfile.TemporaryDirectory() as two:
            family = breed.Family.load(Path(one))
            family.save()
            self.assertEqual(family.name, breed.Family.load(Path(one)).name)
            self.assertNotEqual(family.name, breed.Family.load(Path(two)).name)

    def test_refuses_a_choice_made_for_another_family_or_on_an_old_page(self) -> None:
        with tempfile.TemporaryDirectory() as folder:
            family = breed.Family(Path(folder), [candidate(1, 0.3), candidate(2, 0.6)], name='aaaaaa')
            file = Path(folder) / 'choice.txt'
            options = argparse.Namespace(choice=file, hand=None, seed=1, size=7)
            for head, reason in (('bbbbbb after 0', 'bbbbbb'), ('aaaaaa after 1', 'load it again')):
                file.write_text(f'MARSHAL generation 1 of family {head} choices\nfavourite: 1\n', encoding='utf-8')
                with self.subTest(head=head), self.assertRaisesRegex(ValueError, reason):
                    breed._next(family, options)
                self.assertEqual((2, []), (len(family.candidates), family.choices))

    def test_pictures_reach_their_place_only_when_all_are_drawn(self) -> None:
        with tempfile.TemporaryDirectory() as folder:
            family = breed.Family(Path(folder), [candidate(1, 0.3), candidate(2, 0.6)])
            place = Path(folder) / 'g01'

            def blender(command: list[str], **_: object) -> None:
                for job in json.loads(Path(command[-1]).read_text(encoding='utf-8')):
                    self.assertNotEqual(place, Path(job['out']).parent)
                    Path(job['out']).write_text('picture', encoding='utf-8')

            with mock.patch.object(breed.subprocess, 'run', blender):
                family.draw(1)
            names = [f'c{number:03d}-{pose}.png' for number in (1, 2) for pose in ('source', 'welcome')]
            self.assertEqual(names, sorted(file.name for file in place.iterdir()))
            self.assertEqual(['g01'], [file.name for file in Path(folder).iterdir()])

    def test_begins_a_family_only_once(self) -> None:
        with tempfile.TemporaryDirectory() as folder:
            hand = Path(folder) / 'first.json'
            hand.write_text('[{"line": "bear", "values": {}}]', encoding='utf-8')
            family = breed.Family(Path(folder))
            self.assertEqual(1, breed._start(family, hand))
            with self.assertRaisesRegex(ValueError, 'already'):
                breed._start(family, hand)
            self.assertEqual(1, len(family.candidates))

    def test_only_one_command_at_a_time_works_on_a_family(self) -> None:
        with tempfile.TemporaryDirectory() as folder:
            with breed.alone(Path(folder)):
                with self.assertRaisesRegex(BlockingIOError, 'Another command'):
                    with breed.alone(Path(folder)):
                        self.fail('two at a time')
            with breed.alone(Path(folder)):
                pass


class GenerationTest(unittest.TestCase):
    def setUp(self) -> None:
        self.family = [candidate(number, 0.1 * number) for number in range(1, 9)]
        self.choice = Choice(1, favourite=4, keep=(4, 6), take={'ears': 6}, freeze=('eyes',))

    def test_keeps_the_best_one_unchanged_and_first(self) -> None:
        children = breed.next_generation(self.family, self.choice, {'eyes': 4}, seed=7)
        self.assertEqual(self.family[3].values, children[0].values)
        self.assertEqual((4,), children[0].parents)

    def test_numbers_go_on_and_parents_are_the_chosen_ones(self) -> None:
        children = breed.next_generation(self.family, self.choice, {'eyes': 4}, seed=7, size=7)
        self.assertEqual(list(range(9, 16)), [child.number for child in children])
        self.assertEqual({2}, {child.generation for child in children})
        for child in children:
            self.assertLessEqual(set(child.parents), {4, 6})

    def test_a_frozen_aspect_is_the_same_in_every_child_and_the_last_one_is_bold(self) -> None:
        children = breed.next_generation(self.family, self.choice, {'eyes': 4}, seed=7)
        for child in children:
            self.assertEqual({n: self.family[3].values[n] for n in EYES}, {n: child.values[n] for n in EYES})
        self.assertEqual('bold', children[-1].line)
        far = [breed.distance(children[0].values, child.values) for child in children[1:]]
        self.assertEqual(max(far), far[-1])

    def test_no_two_are_nearly_the_same(self) -> None:
        children = breed.next_generation(self.family, self.choice, {'eyes': 4}, seed=7)
        self.assertEqual(7, len(children))
        for k, one in enumerate(children):
            for two in children[k + 1 :]:
                self.assertGreaterEqual(breed.distance(one.values, two.values), breed.VISIBLE)

    def test_names_the_candidate_a_frozen_aspect_comes_from_as_a_parent(self) -> None:
        children = breed.next_generation(self.family, Choice(1, favourite=4), {'eyes': 6}, seed=7)
        for child in children:
            self.assertEqual((4, 6), child.parents)

    def test_says_that_every_candidate_is_out(self) -> None:
        with self.assertRaisesRegex(ValueError, 'at least one'):
            breed.next_generation(self.family, Choice(1, out=tuple(range(1, 9))), {}, seed=7)

    def test_names_a_candidate_that_does_not_exist(self) -> None:
        with self.assertRaisesRegex(ValueError, '77'):
            breed.next_generation(self.family, Choice(1, favourite=77), {}, seed=7)

    def test_says_that_nothing_is_left_to_vary_when_all_is_frozen(self) -> None:
        with self.assertRaisesRegex(ValueError, 'frozen'):
            breed.next_generation(self.family, self.choice, dict.fromkeys(traits.ASPECTS, 4), seed=7)

    def test_says_that_the_open_aspects_leave_too_little_room(self) -> None:
        frozen = {aspect: 4 for aspect in traits.ASPECTS if aspect != 'line'}
        room = sum(trait.aspect == 'line' for trait in traits.TRAITS.values())  # no two can be further apart than this
        for seed in range(3):
            with (self.subTest(seed=seed), mock.patch.object(breed, 'VISIBLE', room + 1),
                  self.assertRaisesRegex(ValueError, 'too little room')):
                breed.next_generation(self.family, self.choice, frozen, seed=seed)

    def test_the_same_seed_gives_the_same_generation(self) -> None:
        first = breed.next_generation(self.family, self.choice, {'eyes': 4}, seed=7)
        self.assertEqual(first, breed.next_generation(self.family, self.choice, {'eyes': 4}, seed=7))
        self.assertNotEqual(first, breed.next_generation(self.family, self.choice, {'eyes': 4}, seed=8))


if __name__ == '__main__':
    unittest.main()
