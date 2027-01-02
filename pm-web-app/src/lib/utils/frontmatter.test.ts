import { describe, it, expect } from 'vitest';
import { CORE_EXAMPLE, coreRefusal } from '../../test/coreFrontmatter';
import {
  caretAfterStamp,
  editFrontmatter,
  frontmatterLines,
  hasSignature,
  isUnclosed,
  parseUnit,
  touchFrontmatter,
  unitNameOf,
  withDescriptions,
} from './frontmatter';

const unit = [
  '---',
  'name: Finalize',
  'description: Settles the plan.',
  'type: subworkflow',
  'icon: phase.finalize',
  'entry: start',
  'entry_description: The execute phase ended.',
  'exit: merged',
  'reads_fact: push_remote',
  'input: attempts',
  'input_type: int[1..5]',
  'input_default: 2',
  'modification_date: 2026-10-14',
  'version: 0.9.0',
  'author: Oliver Wolff',
  'signature: sha256:abc',
  'custom: kept',
  '---',
  'workflow phase-6-finalize version 5 format 1',
  'state finalize.review',
  '',
].join('\n');

describe('frontmatter', () => {
  it('reads the fields from the first line of the file and the name from the header below', () => {
    const { fields, hasFrontmatter } = parseUnit(unit);

    expect(unitNameOf(unit)).toBe('phase-6-finalize');
    expect(hasFrontmatter).toBe(true);
    expect(fields).toEqual({
      displayName: 'Finalize',
      description: 'Settles the plan.',
      type: 'subworkflow',
      icon: 'phase.finalize',
      entries: [{ id: 'start', description: 'The execute phase ended.' }],
      exits: [{ id: 'merged' }],
      author: 'Oliver Wolff',
      modified: '2026-10-14',
      release: '0.9.0',
      signature: 'sha256:abc',
    });
  });

  it("reads the example of core's guide and changes only the line an edit names", () => {
    expect(coreRefusal(CORE_EXAMPLE)).toBeNull();
    expect(unitNameOf(CORE_EXAMPLE)).toBe('git.commit_and_push');
    expect(parseUnit(CORE_EXAMPLE).fields.exits).toHaveLength(1);

    const same = editFrontmatter(CORE_EXAMPLE, () => {});
    const described = editFrontmatter(CORE_EXAMPLE, (fields) => {
      fields.exits[0].description = 'All is pushed.';
    });

    expect(same).toBe(CORE_EXAMPLE);
    expect(described).toBe(
      CORE_EXAMPLE.replace(/exit_description: .*/, 'exit_description: All is pushed.'),
    );
  });

  it('refuses a modification date that does not exist on the calendar', () => {
    const impossible = unit.replace(
      'modification_date: 2026-10-14',
      'modification_date: 2026-02-30',
    );

    expect(coreRefusal(impossible)?.reason).toBe('the field modification_date');
  });

  it('takes the old form, a block below the header, for no frontmatter', () => {
    const old = 'workflow x version 1 format 1\n---\nname: Old\n---\nstate a\n';

    expect(parseUnit(old).hasFrontmatter).toBe(false);
    expect(unitNameOf(old)).toBe('x');
    expect(editFrontmatter(old, (fields) => void (fields.displayName = 'New'))).toBe(old);
  });

  it('finds the header behind comments and blank lines, as the lexer of core drops them', () => {
    expect(unitNameOf('\n# a note\nworkflow a.b version 1 format 1')).toBe('a.b');
    expect(unitNameOf('state a\nworkflow a.b version 1 format 1')).toBeNull();
    expect(unitNameOf('---\nname: A\n---\n\nworkflow a.b version 1 format 1')).toBe('a.b');
  });

  it('adds no second block to one that is not closed', () => {
    const open = '---\nname: Open\nworkflow x version 1 format 1\n';

    expect(isUnclosed(open)).toBe(true);
    expect(isUnclosed(unit)).toBe(false);
    expect(isUnclosed('workflow x version 1 format 1')).toBe(false);
    expect(parseUnit(open).hasFrontmatter).toBe(false);
    expect(unitNameOf(open)).toBe('x');
    expect(editFrontmatter(open, (fields) => void (fields.displayName = 'X'), true)).toBe(open);
  });

  it('adds a frontmatter above the header of a unit that has none', () => {
    const bare = 'workflow new-unit version 1 format 1\nstate start\n';

    const added = editFrontmatter(
      bare,
      (fields) => {
        fields.displayName = 'New unit';
        fields.description = 'It is new.';
        fields.type = 'recipe';
        fields.entries = [{ id: 'start', description: 'It starts.' }];
        fields.exits = [{ id: 'done' }];
        fields.modified = '2026-10-21';
        fields.release = '0.10.0';
        fields.author = 'Ada';
      },
      true,
    );

    expect(added).toBe(
      [
        '---',
        'name: New unit',
        'description: It is new.',
        'type: recipe',
        'icon: workflow.default',
        'entry: start',
        'entry_description: It starts.',
        'exit: done',
        'modification_date: 2026-10-21',
        'version: 0.10.0',
        'author: Ada',
        '---',
        bare,
      ].join('\n'),
    );
    expect(coreRefusal(added)).toBeNull();
  });

  it('keeps every line it does not edit, an unknown key and a comment included', () => {
    const odd = unit.replace('custom: kept', '# a comment\n\n  indented: line\ncustom: kept');

    const edited = editFrontmatter(odd, (fields) => {
      fields.release = '0.10.0';
    });

    expect(edited).toBe(odd.replace('version: 0.9.0', 'version: 0.10.0'));
  });

  it('takes no indented line for a field, whatever it begins with (WC-047)', () => {
    const odd = unit.replace('signature: sha256:abc', '  signature: sha256:abc');

    expect(hasSignature(odd)).toBe(false);
    expect(touchFrontmatter(odd, '2026-10-14', '0.9.0')).toBe(odd);
  });

  it.each([
    ['a colon and a blank', 'Land: then push', 'name: "Land: then push"'],
    ['a comment sign', 'Land #2', 'name: "Land #2"'],
    ['an indicator at the start', '- Land', 'name: "- Land"'],
    ['a quote at the start', '"Land" it', 'name: "\\"Land\\" it"'],
    ['a trailing blank', 'Land ', 'name: "Land "'],
    ['a backslash beside a quote reason', 'a\\b: c', 'name: "a\\\\b: c"'],
    ['nothing of it', "Land's #2-fold a:b", null],
  ])('quotes a value with %s and reads it back', (_case, value, line) => {
    const edited = editFrontmatter(unit, (fields) => {
      fields.displayName = value;
    });

    expect(parseUnit(edited).fields.displayName).toBe(value);
    expect(edited.split('\n')[1]).toBe(line ?? (value.includes(' #') ? `name: "${value}"` : ''));
    expect(coreRefusal(edited)?.reason).toBe('the unknown key custom');
  });

  it('writes a description of several lines on its one line', () => {
    const edited = editFrontmatter(unit, (fields) => {
      fields.description = 'First.\nSecond.\r\n\tThird.';
      fields.entries[0].description = 'One\nTwo';
    });

    expect(edited).toContain('\ndescription: First. Second. Third.\n');
    expect(edited).toContain('\nentry_description: One Two\n');
  });

  it('keeps a quoted value that is written wrong as it stands, for the check to refuse', () => {
    const broken = unit.replace('name: Finalize', 'name: "Finalize');

    expect(parseUnit(broken).fields.displayName).toBe('"Finalize');
    expect(editFrontmatter(broken, (fields) => void (fields.icon = 'a.b'))).toContain(
      'name: "Finalize\n',
    );
  });

  it('writes an emptied field back empty so the check can refuse it', () => {
    const emptied = editFrontmatter(unit, (fields) => {
      fields.icon = '';
    });

    expect(emptied).toBe(unit.replace('icon: phase.finalize', 'icon:'));
    expect(parseUnit(emptied).fields.icon).toBe('');
  });

  it('adds a required field without a line on the first edit', () => {
    const withoutIcon = unit.replace('icon: phase.finalize\n', '');

    const edited = editFrontmatter(withoutIcon, (fields) => {
      fields.release = '0.10.0';
    });

    expect(parseUnit(withoutIcon).fields.icon).toBe('workflow.default');
    expect(edited).toContain('\nicon: workflow.default\n');
  });

  it('reads the first of a repeated field, whose line an edit writes', () => {
    const twice = unit.replace('name: Finalize', 'name: Finalize\nname: Second');

    expect(parseUnit(twice).fields.displayName).toBe('Finalize');
    expect(editFrontmatter(twice, (fields) => void (fields.displayName = 'Third'))).toBe(
      twice.replace('name: Finalize', 'name: Third'),
    );
  });

  describe('the entries and the exits', () => {
    it('adds, renames and removes a row beside lines of other fields', () => {
      const added = editFrontmatter(unit, (fields) => {
        fields.entries.push({ id: 'adopt', description: 'A plan of source pr.' });
        fields.exits.push({ id: 'closed' });
      });

      expect(added).toBe(
        unit
          .replace(
            'exit: merged',
            'entry: adopt\nentry_description: A plan of source pr.\nexit: merged',
          )
          .replace('exit: merged', 'exit: merged\nexit: closed'),
      );
      expect(
        editFrontmatter(added, (fields) => {
          fields.entries.pop();
          fields.exits.pop();
        }),
      ).toBe(unit);
    });

    it('leaves rows apart from each other where they stand', () => {
      const apart = unit.replace(
        'custom: kept',
        'custom: kept\nexit: late\nexit_description: Late.',
      );

      const edited = editFrontmatter(apart, (fields) => {
        fields.exits[0].id = 'landed';
      });

      expect(edited).toBe(apart.replace('exit: merged', 'exit: landed'));
    });

    it('puts a first row behind the icon, never into the block of an input', () => {
      const bare = unit.replace(/entry: start\nentry_description: .*\nexit: merged\n/, '');

      const edited = editFrontmatter(bare, (fields) => {
        fields.exits = [{ id: 'merged' }];
        fields.entries = [{ id: 'start' }];
      });

      expect(edited).toBe(
        bare.replace('icon: phase.finalize', 'icon: phase.finalize\nentry: start\nexit: merged'),
      );
    });

    it('drops the line of an emptied description', () => {
      const edited = editFrontmatter(unit, (fields) => {
        fields.entries[0].description = '';
      });

      expect(edited).toBe(unit.replace('entry_description: The execute phase ended.\n', ''));
    });

    it('reads no description that stands below another line', () => {
      const astray = unit.replace('exit: merged', 'exit_description: Astray.\nexit: merged');

      expect(parseUnit(astray).fields.exits).toEqual([{ id: 'merged' }]);
      expect(editFrontmatter(astray, (fields) => void (fields.icon = 'a.b'))).toContain('Astray.');
    });
  });

  describe('which row a typed list keeps the descriptions of', () => {
    const rows = [
      { id: 'start', description: 'D1' },
      { id: 'adopt', description: 'D2' },
      { id: 'resume', description: 'D3' },
    ];

    it.each([
      ['a letter of an id', ['start', 'adop', 'resume'], ['D1', 'D2', 'D3']],
      [
        'an id that becomes another one for a moment',
        ['start', 'start', 'resume'],
        ['D1', 'D2', 'D3'],
      ],
      ['the rows in another order', ['resume', 'start', 'adopt'], ['D3', 'D1', 'D2']],
      ['a row more in between', ['start', 'x', 'adopt', 'resume'], ['D1', undefined, 'D2', 'D3']],
      ['a row less', ['start', 'resume'], ['D1', 'D3']],
      ['a row less and another renamed', ['star', 'resume'], ['D1', 'D3']],
      ['no row', [], []],
    ])('%s', (_case, ids, expected) => {
      const kept = withDescriptions(rows, ids);

      expect(kept.map((row) => row.id)).toEqual(ids);
      expect(kept.map((row) => row.description)).toEqual(expected);
    });
  });

  it('writes reordered interface rows in the requested order and keeps their descriptions', () => {
    const base = unit.replace(
      'entry: start\nentry_description: The execute phase ended.',
      'entry: start\nentry_description: D1\nentry: adopt\nentry_description: D2\nentry: resume\nentry_description: D3',
    );
    const edited = editFrontmatter(base, (fields) => {
      fields.entries = withDescriptions(fields.entries, ['resume', 'start', 'adopt']);
    });

    expect(edited).toContain(
      'entry: resume\nentry_description: D3\nentry: start\nentry_description: D1\nentry: adopt\nentry_description: D2',
    );
  });

  it('maps quoted interface ids to the decoded id', () => {
    const quoted = unit.replace('entry: start', 'entry: "start"');

    expect(frontmatterLines(quoted)?.fields['entry:start']).toBe(6);
  });

  it('names the line of each field and row, counted from the first line of the file', () => {
    expect(frontmatterLines(unit)).toEqual({
      from: 1,
      to: 18,
      fields: {
        displayName: 2,
        description: 3,
        type: 4,
        icon: 5,
        'entry:start': 6,
        'entry:start:description': 7,
        'exit:merged': 8,
        modified: 13,
        release: 14,
        author: 15,
        signature: 16,
      },
    });
    expect(frontmatterLines('workflow x version 1 format 1')).toBeNull();

    const crossed = unit.replace(
      'entry_description: The execute phase ended.',
      'exit_description: Misplaced.\nentry_description: Still not adjacent.',
    );
    expect(frontmatterLines(crossed)?.fields).not.toHaveProperty('entry:start:description');
  });

  describe('the stamp of a first change', () => {
    it('sets the date and the release, drops the signature and leaves the rest', () => {
      const touched = touchFrontmatter(unit, '2026-10-21', '0.10.0');

      expect(touched).toBe(
        unit
          .replace('2026-10-14', '2026-10-21')
          .replace('version: 0.9.0', 'version: 0.10.0')
          .replace('signature: sha256:abc\n', ''),
      );
    });

    it("gives a text core reads, also for the example of core's guide", () => {
      const touched = touchFrontmatter(CORE_EXAMPLE, '2026-10-21', '0.10.0');

      expect(coreRefusal(touched)).toBeNull();
      expect(touched.split('\n')).toHaveLength(CORE_EXAMPLE.split('\n').length);
    });

    it('takes a signature line without a value for no signature', () => {
      const empty = unit.replace('signature: sha256:abc', 'signature:');

      expect(hasSignature(empty)).toBe(false);
      expect(hasSignature(unit)).toBe(true);
      expect(touchFrontmatter(empty, '2026-10-21', '0.9.0')).toContain('\nsignature:\n');
    });
  });

  describe('where the caret stands after the stamp (WC-038)', () => {
    const stamped = touchFrontmatter(unit, '2026-10-21', '0.10.0');
    /** Maps the caret before a mark of the text and returns what follows it after the stamp. */
    function behindCaret(mark: string, offset = 0): string {
      const caret = caretAfterStamp(unit, stamped, unit.indexOf(mark) + offset);
      return stamped.slice(caret).split('\n', 1)[0];
    }

    it.each([
      { place: 'in the body', mark: 'finalize.review', behind: 'finalize.review' },
      { place: 'above the changed lines', mark: 'Finalize\n', behind: 'Finalize' },
      { place: 'on a changed line', mark: '2026-10-14', behind: '2026-10-21' },
      { place: 'below the dropped signature', mark: 'custom: kept', behind: 'custom: kept' },
      { place: 'on the dropped signature', mark: 'sha256:abc', behind: 'custom: kept' },
    ])('$place', ({ mark, behind }) => {
      expect(behindCaret(mark)).toBe(behind);
    });

    it('keeps the end of the text at the end', () => {
      expect(caretAfterStamp(unit, stamped, unit.length)).toBe(stamped.length);
    });

    it('stays inside a line that became shorter', () => {
      const shorter = touchFrontmatter(unit, '2026', '1');
      const caret = caretAfterStamp(unit, shorter, unit.indexOf('2026-10-14') + 10);
      expect(shorter.slice(0, caret).endsWith('modification_date: 2026')).toBe(true);
    });
  });
});
