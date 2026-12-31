import { describe, it, expect } from 'vitest';
import {
  caretAfterStamp,
  editFrontmatter,
  hasSignature,
  parseUnit,
  serialiseUnit,
  touchFrontmatter,
  unitNameOf,
} from './frontmatter';

const unit = [
  'workflow phase-6-finalize version 5 format 1',
  '---',
  'name: Finalize',
  'description: Settles the plan.',
  'type: subworkflow',
  'icon: phase.finalize',
  'entry start',
  '  The execute phase ended.',
  'exit merged',
  'author: Oliver Wolff',
  'modified: 2026-10-14',
  'release: 0.9.0',
  'signature: sha256:abc',
  'custom: kept',
  '---',
  'state finalize.review',
  '',
].join('\n');

describe('frontmatter', () => {
  it('reads the header, the interface, and the fields', () => {
    expect(unitNameOf(unit)).toBe('phase-6-finalize');

    const parsed = parseUnit(unit);
    expect(parsed.hasFrontmatter).toBe(true);
    expect(parsed.fields.displayName).toBe('Finalize');
    expect(parsed.fields.type).toBe('subworkflow');
    expect(parsed.fields.icon).toBe('phase.finalize');
    expect(parsed.fields.entries).toEqual([
      { id: 'start', description: 'The execute phase ended.' },
    ]);
    expect(parsed.fields.exits).toEqual([{ id: 'merged' }]);
    expect(parsed.fields.extras).toEqual([['custom', 'kept']]);
  });

  it('round-trips a unit without losing its body or unknown fields', () => {
    const parsed = parseUnit(unit);
    const rendered = serialiseUnit(parsed);
    expect(rendered).toContain('custom: kept');
    expect(rendered).toContain('state finalize.review');
    expect(parseUnit(rendered).fields.signature).toBe('sha256:abc');
  });

  it('writes a field edit into the text', () => {
    const edited = editFrontmatter(unit, (fields) => {
      fields.displayName = 'Settled';
    });
    expect(edited).toContain('name: Settled');
    expect(edited).toContain('state finalize.review');
  });

  it('does not mistake a delimiter pair in the body for a frontmatter', () => {
    const text = 'workflow x version 1 format 1\nstate a\n---\nnot: frontmatter\n---\n';
    expect(parseUnit(text).hasFrontmatter).toBe(false);
    expect(parseUnit(text).body).toEqual(['state a', '---', 'not: frontmatter', '---', '']);
  });

  it('keeps comments and an unmodelled description across an edit', () => {
    const withComment = unit
      .replace('custom: kept', '# a comment\ncustom: kept')
      .replace('  The execute phase ended.', '  The execute phase ended.\n  A second line.');
    const edited = editFrontmatter(withComment, (fields) => {
      fields.release = '0.10.0';
    });

    expect(edited).toContain('# a comment');
    expect(edited).toContain('  The execute phase ended.\n  A second line.');
    expect(edited).toContain('release: 0.10.0');
    expect(edited).toContain('custom: kept');
  });

  it('keeps the lines after a changed interface', () => {
    const edited = editFrontmatter(unit, (fields) => {
      fields.entries.push({ id: 'adopt', description: 'A plan of source pr.' });
    });

    expect(edited).toContain('entry adopt\n  A plan of source pr.');
    expect(edited).toContain('author: Oliver Wolff');
    expect(edited).toContain('custom: kept');
    expect(edited).toContain('state finalize.review');
  });

  it('adds a frontmatter to a unit that has none', () => {
    const bare = 'workflow new-unit version 1 format 1\nstate start\n';
    expect(parseUnit(bare).hasFrontmatter).toBe(false);

    const added = editFrontmatter(
      bare,
      (fields) => {
        fields.displayName = 'New';
        fields.type = 'recipe';
      },
      true,
    );

    const parsed = parseUnit(added);
    expect(parsed.hasFrontmatter).toBe(true);
    expect(parsed.fields.displayName).toBe('New');
    expect(added.split('\n')[1]).toBe('---');
    expect(added).toContain('state start');
  });

  it('sets the modification date and release on an edit and drops the signature', () => {
    const touched = touchFrontmatter(unit, '2026-10-21', '0.10.0');
    const fields = parseUnit(touched).fields;
    expect(fields.modified).toBe('2026-10-21');
    expect(fields.release).toBe('0.10.0');
    expect(fields.signature).toBe('');
    expect(touched).not.toContain('signature:');
  });

  it('keeps an unknown icon id as the icon value, not as an extra field', () => {
    const unknown = unit.replace('icon: phase.finalize', 'icon: future.unknown');
    const parsed = parseUnit(unknown);

    expect(parsed.fields.icon).toBe('future.unknown');
    expect(parsed.fields.extras).toEqual([['custom', 'kept']]);
  });

  it('writes an empty icon back as empty so validation can refuse it', () => {
    const emptied = editFrontmatter(unit, (fields) => {
      fields.icon = '';
    });

    expect(parseUnit(emptied).fields.icon).toBe('');
    expect(emptied).toContain('icon:');
  });

  it('adds the required icon when a frontmatter that lacks one is edited', () => {
    const withoutIcon = unit.replace('icon: phase.finalize\n', '');
    expect(parseUnit(withoutIcon).fields.icon).toBe('workflow.default');

    const edited = editFrontmatter(withoutIcon, (fields) => {
      fields.release = '0.10.0';
    });

    expect(parseUnit(edited).fields.icon).toBe('workflow.default');
    expect(edited).toContain('icon: workflow.default');
  });

  it('keeps an indented line below a field, changed or not (WC-047)', () => {
    const wrapped = unit
      .replace(
        'description: Settles the plan.',
        'description: Settles the plan.\n  and lands its change',
      )
      .replace('modified: 2026-10-14', 'modified: 2026-10-14\n  # set by hand');

    const touched = touchFrontmatter(wrapped, '2026-10-21', '0.10.0');

    expect(touched).toContain('description: Settles the plan.\n  and lands its change\n');
    expect(touched).toContain('modified: 2026-10-21\n  # set by hand\n');
  });

  it('takes no indented line for a field, also where it begins like one (WC-047)', () => {
    const described = unit
      .replace(
        'description: Settles the plan.',
        'description: Settles the plan.\n  release: see the wiki',
      )
      .replace('  The execute phase ended.', '  signature: is checked here');

    const touched = touchFrontmatter(described, '2026-10-21', '0.10.0');

    expect(touched).toBe(
      described
        .replace('modified: 2026-10-14', 'modified: 2026-10-21')
        .replace('release: 0.9.0', 'release: 0.10.0')
        .replace('signature: sha256:abc\n', ''),
    );
    const before = described.indexOf('2026-10-14');
    expect(touched.slice(caretAfterStamp(described, touched, before))).toMatch(/^2026-10-21\n/);
  });

  it('takes no indented line for an entry or an exit (WC-047)', () => {
    const described = unit.replace('exit merged', 'exit merged\n  exit early');

    expect(parseUnit(described).fields.exits).toEqual([
      { id: 'merged', description: 'exit early' },
    ]);
    const edited = editFrontmatter(described, (fields) => {
      fields.entries[0].description = 'It starts here.';
    });
    expect(edited).toBe(described.replace('The execute phase ended.', 'It starts here.'));
  });

  it('replaces a description with the lines behind a blank one', () => {
    const text =
      'workflow u version 1 format 1\n---\nname: U\nexit merged\n  A\n\n  B\nrelease: 1\n---\n';

    const edited = editFrontmatter(text, (fields) => {
      fields.exits[0]!.description = `${fields.exits[0]!.description}!`;
    });

    expect(edited.match(/^ {2}B/gm)).toHaveLength(1);
    expect(edited).toContain('  B!');
  });

  it('drops a signature whose value stands on the indented line below, and moves the caret with it', () => {
    const folded = unit.replace('signature: sha256:abc', 'signature:\n  sha256:abc');

    const touched = touchFrontmatter(folded, '2026-10-21', '0.9.0');

    expect(hasSignature(folded)).toBe(true);
    expect(touched).not.toContain('signature:');
    expect(touched).not.toContain('sha256:abc');
    const caret = caretAfterStamp(folded, touched, folded.indexOf('custom: kept'));
    expect(touched.slice(caret).split('\n', 1)[0]).toBe('custom: kept');
  });

  it('takes a signature line without a value for no signature', () => {
    const empty = unit.replace('signature: sha256:abc', 'signature:');

    expect(hasSignature(empty)).toBe(false);
    expect(hasSignature(unit)).toBe(true);
    expect(touchFrontmatter(empty, '2026-10-21', '0.9.0')).toContain('\nsignature:\n');
  });

  it('drops a signature with its second line, which would become an exit’s description', () => {
    const wrapped = unit
      .replace('exit merged\n', '')
      .replace('signature: sha256:abc', 'exit merged\nsignature: sha256:abc\n  def\n\n  ghi');

    const touched = touchFrontmatter(wrapped, '2026-10-21', '0.10.0');

    expect(touched).not.toMatch(/def|ghi/);
    expect(parseUnit(touched).fields.exits).toEqual([{ id: 'merged' }]);
    const behind = (mark: string): string =>
      touched.slice(caretAfterStamp(wrapped, touched, wrapped.indexOf(mark))).split('\n', 1)[0];
    expect(behind('custom: kept')).toBe('custom: kept');
    expect(behind('ef\n')).toBe('custom: kept');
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
      expect(shorter.slice(0, caret).endsWith('modified: 2026')).toBe(true);
    });
  });
});
