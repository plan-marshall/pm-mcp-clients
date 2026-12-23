import { describe, expect, it } from 'vitest';
import {
  epicMarkOf,
  epicMarkRecord,
  isMarkLetters,
  otherProjectMarks,
  projectMarkOf,
  projectMarkRecord,
  sameMark,
  toneOf,
} from './identityMark';

/**
 * The mapping between the mark of the wire (`IdentityMark` of `pm-api`: letters, a colour name and,
 * for a project, a glyph name) and what `ProjectMark` and `EpicMark` draw. A value this client does
 * not know reads as no mark, so the place falls back to the kind icon.
 */

describe('projectMarkOf', () => {
  it('reads letters and a hue', () => {
    expect(projectMarkOf({ letters: 'CL', colour: 'indigo' })).toEqual({
      hue: 'indigo',
      letters: 'CL',
    });
  });

  it('reads a glyph of the design set', () => {
    expect(projectMarkOf({ letters: 'CR', colour: 'ocean', glyph: 'anchor' })).toEqual({
      hue: 'ocean',
      letters: 'CR',
      glyph: 'anchor',
    });
  });

  it('reads a null glyph as none', () => {
    expect(projectMarkOf({ letters: 'C2', colour: 'slate', glyph: null })).toEqual({
      hue: 'slate',
      letters: 'C2',
    });
  });

  it.each([
    ['no record', undefined],
    ['a null record', null],
    ['a colour no list names', { letters: 'CL', colour: 'teal' }],
    ['a tone, which only an epic takes', { letters: 'CL', colour: 'tone:1' }],
    ['a glyph the design set does not hold', { letters: 'CL', colour: 'indigo', glyph: 'star' }],
    ['lower-case letters', { letters: 'cl', colour: 'indigo' }],
    ['a digit first', { letters: '2C', colour: 'indigo' }],
    ['three letters', { letters: 'CLI', colour: 'indigo' }],
    ['no letters', { colour: 'indigo' }],
  ])('answers no mark for %s', (_name, record) => {
    expect(projectMarkOf(record as never)).toBeNull();
  });
});

describe('epicMarkOf', () => {
  const PROJECT = { letters: 'CL', colour: 'indigo' };

  it('reads a tone as a tone of the project hue, with the project mark behind', () => {
    expect(epicMarkOf({ letters: 'RH', colour: 'tone:1' }, PROJECT)).toEqual({
      mark: { hue: 'indigo', letters: 'RH', tone: 1 },
      project: { hue: 'indigo', letters: 'CL' },
    });
  });

  it('reads a chosen hue as the front colour and keeps the project mark behind', () => {
    expect(epicMarkOf({ letters: 'RH', colour: 'rust' }, PROJECT)).toEqual({
      mark: { hue: 'rust', letters: 'RH' },
      project: { hue: 'indigo', letters: 'CL' },
    });
  });

  it('keeps the glyph of the project mark behind', () => {
    const read = epicMarkOf(
      { letters: 'RH', colour: 'tone:6' },
      { letters: 'CR', colour: 'ocean', glyph: 'anchor' },
    );

    expect(read?.project).toEqual({ hue: 'ocean', letters: 'CR', glyph: 'anchor' });
    expect(read?.mark).toEqual({ hue: 'ocean', letters: 'RH', tone: 6 });
  });

  it.each([
    ['no epic mark', undefined, PROJECT],
    ['no project mark', { letters: 'RH', colour: 'tone:1' }, undefined],
    [
      'a project mark this client does not know',
      { letters: 'RH', colour: 'rust' },
      { letters: 'CL', colour: 'teal' },
    ],
    ['a seventh tone', { letters: 'RH', colour: 'tone:7' }, PROJECT],
    ['a tone of zero', { letters: 'RH', colour: 'tone:0' }, PROJECT],
    ['a colour no list names', { letters: 'RH', colour: 'teal' }, PROJECT],
    [
      'a glyph, which an epic never takes',
      { letters: 'RH', colour: 'tone:1', glyph: 'anchor' },
      PROJECT,
    ],
    ['letters outside the grammar', { letters: 'rh', colour: 'tone:1' }, PROJECT],
  ])('answers no mark for %s', (_name, record, project) => {
    expect(epicMarkOf(record as never, project as never)).toBeNull();
  });
});

describe('the wire form of a chosen mark', () => {
  it('writes a project mark with its hue, and its glyph only when one is chosen', () => {
    expect(projectMarkRecord({ hue: 'pine', letters: 'DC' })).toEqual({
      letters: 'DC',
      colour: 'pine',
    });
    expect(projectMarkRecord({ hue: 'pine', letters: 'DC', glyph: 'leaf' })).toEqual({
      letters: 'DC',
      colour: 'pine',
      glyph: 'leaf',
    });
  });

  it('writes an epic mark with a tone or a hue', () => {
    expect(epicMarkRecord('RH', 2)).toEqual({ letters: 'RH', colour: 'tone:2' });
    expect(epicMarkRecord('RH', 'brick')).toEqual({ letters: 'RH', colour: 'brick' });
  });

  it('reads back what it wrote', () => {
    expect(toneOf(epicMarkRecord('RH', 5).colour)).toBe(5);
    expect(toneOf('indigo')).toBeNull();
    expect(isMarkLetters('C2')).toBe(true);
    expect(isMarkLetters('2C')).toBe(false);
  });
});

describe('otherProjectMarks', () => {
  it('keeps the marks of the other projects that are not released, in the list’s order', () => {
    const marks = otherProjectMarks(
      [
        { project_id: 'pm-mcp-clients', mark: { letters: 'CL', colour: 'indigo' } },
        { project_id: 'pm-mcp-core', is_released: false, mark: { letters: 'CR', colour: 'ocean' } },
        { project_id: 'plan-marshall', is_released: false },
        { project_id: 'legacy', is_released: true, mark: { letters: 'LG', colour: 'slate' } },
        { project_id: 'docs', mark: { letters: 'DC', colour: 'pine' } },
      ],
      'pm-mcp-clients',
    );

    expect(marks).toEqual([
      { letters: 'CR', colour: 'ocean' },
      { letters: 'DC', colour: 'pine' },
    ]);
  });
});

describe('sameMark', () => {
  it.each([
    [
      'the same letters and colour',
      { letters: 'CL', colour: 'indigo' },
      { letters: 'CL', colour: 'indigo' },
      true,
    ],
    [
      'a glyph that is absent or null',
      { letters: 'CL', colour: 'indigo' },
      { letters: 'CL', colour: 'indigo', glyph: null },
      true,
    ],
    ['two absent marks', null, undefined, true],
    [
      'other letters',
      { letters: 'CL', colour: 'indigo' },
      { letters: 'CR', colour: 'indigo' },
      false,
    ],
    [
      'another colour',
      { letters: 'CL', colour: 'indigo' },
      { letters: 'CL', colour: 'rust' },
      false,
    ],
    [
      'a glyph on one of them',
      { letters: 'CL', colour: 'indigo', glyph: 'key' },
      { letters: 'CL', colour: 'indigo' },
      false,
    ],
    ['one absent mark', { letters: 'CL', colour: 'indigo' }, null, false],
  ])('reads %s as %s', (_name, one, other, same) => {
    expect(sameMark(one, other)).toBe(same);
  });
});
