import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import path from 'node:path';
import { fireEvent, render, screen, within } from '@testing-library/svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import IdentityMarkField, { lettersOf, markToSend } from './IdentityMarkField.svelte';
import { IDENTITY_HUES, IDENTITY_TONES } from './ProjectMark.svelte';
import type { IdentityMarkRecord } from '../api/client';
import { IDENTITY_GLYPH_IDS } from '../icons/identity/identityIcons';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * The fields a person chooses an identity mark with (project-onboarding.adoc and starting-work.adoc,
 * the identity mark): the proposal shown, the emptied field restored, a taken pair refused with its
 * alternatives, the glyph in place of the letters, and an epic's colour over its project's tile.
 */

/**
 * Loads the real catalogue of a locale into the stores the texts are read from.
 *
 * @param locale the locale to show
 */
function useCatalogue(locale: 'en' | 'de'): void {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
}

describe('the names of the colours and the glyphs in the catalogue', () => {
  /**
   * @param messages the messages of one locale
   * @param prefix the prefix of a family of names
   * @returns the last part of every key of that family that names one member, sorted
   */
  function namedBy(messages: Record<string, string>, prefix: string): string[] {
    return Object.keys(messages)
      .filter((key) => key.startsWith(prefix))
      .map((key) => key.slice(prefix.length))
      .filter((name) => !name.includes('.') && name !== 'proposed')
      .sort((one, other) => one.localeCompare(other));
  }

  it.each(['en', 'de'] as const)(
    'names every colour and every glyph the registries hold, and no other, in %s',
    (locale) => {
      const messages = loadMessages(locale);

      // The registries are what the field offers: a member added to one of them needs its name.
      expect(namedBy(messages, 'common.mark.colour.')).toEqual(
        [...IDENTITY_HUES].sort((one, other) => one.localeCompare(other)),
      );
      expect(namedBy(messages, 'common.mark.glyph.')).toEqual(
        [...IDENTITY_GLYPH_IDS].sort((one, other) => one.localeCompare(other)),
      );
    },
  );
});

const PROPOSAL = { letters: 'CL', colour: 'ocean' };
const PROJECT = { letters: 'CL', colour: 'indigo' };

/** @returns the Letters field */
function lettersField(): HTMLInputElement {
  return screen.getByRole('textbox', { name: 'Letters' }) as HTMLInputElement;
}

/** @returns the tiles of the preview at the four sizes */
function previewTiles(): HTMLElement[] {
  return Array.from(
    screen.getByTestId('mark-field-preview').querySelectorAll<HTMLElement>('.mark-field__size'),
  );
}

describe('IdentityMarkField', () => {
  beforeEach(() => {
    useCatalogue('en');
  });

  afterEach(() => {
    useCatalogue('en');
  });

  describe('a project', () => {
    it('shows the proposal in every field: its letters, Letters as the mark and its colour marked', () => {
      render(IdentityMarkField, { subject: 'project', value: { ...PROPOSAL }, proposal: PROPOSAL });

      expect(lettersField()).toHaveValue('CL');
      expect(screen.getByRole('radio', { name: 'Letters' })).toBeChecked();
      expect(screen.queryByTestId('mark-field-glyphs')).toBeNull();
      // The ten colours in their order, the proposed one chosen and named as the proposal.
      const hues = within(screen.getByTestId('mark-field-hues')).getAllByRole('radio');
      expect(hues.map((hue) => (hue as HTMLInputElement).value)).toEqual([...IDENTITY_HUES]);
      expect(screen.getByRole('radio', { name: 'Ocean (proposed)' })).toBeChecked();
      expect(screen.getByRole('radio', { name: 'Indigo' })).not.toBeChecked();
      // A project has no tones and no tile behind.
      expect(screen.queryByTestId('mark-field-tones')).toBeNull();
      expect(screen.queryByTestId('mark-field-epic-back')).toBeNull();
    });

    it('previews the mark at 20, 24, 32 and 48 px', () => {
      render(IdentityMarkField, { subject: 'project', value: { ...PROPOSAL }, proposal: PROPOSAL });

      const tiles = previewTiles().map(
        (tile) => tile.querySelector('.identity-mark') as HTMLElement,
      );
      expect(tiles.map((tile) => tile.getAttribute('data-size'))).toEqual(['20', '24', '32', '48']);
      for (const tile of tiles) {
        expect(tile).toHaveAttribute('title', 'CL');
        expect(tile).toHaveAttribute('data-hue', 'ocean');
      }
    });

    it('draws the marks of the other active projects beside the preview, each named by its letters', () => {
      render(IdentityMarkField, {
        subject: 'project',
        value: { ...PROPOSAL },
        proposal: PROPOSAL,
        others: [
          { letters: 'CR', colour: 'rust' },
          { letters: 'PM', colour: 'plum' },
        ],
      });

      const others = screen.getByTestId('mark-field-others');
      expect(within(others).getByRole('img', { name: 'CR' })).toHaveAttribute('data-hue', 'rust');
      expect(within(others).getByRole('img', { name: 'PM' })).toHaveAttribute('data-hue', 'plum');
    });

    it('reports the letters as they are typed, in upper case and two characters at most', async () => {
      const onchange = vi.fn();
      render(IdentityMarkField, {
        subject: 'project',
        value: { ...PROPOSAL },
        proposal: PROPOSAL,
        onchange,
      });

      await fireEvent.input(lettersField(), { target: { value: 'c2x' } });

      expect(lettersField()).toHaveValue('C2');
      expect(onchange).toHaveBeenLastCalledWith({ letters: 'C2', colour: 'ocean' });
      expect(previewTiles()[0].querySelector('.identity-mark')).toHaveAttribute('title', 'C2');
    });

    it('takes the proposal again when the emptied field is left', async () => {
      const onchange = vi.fn();
      render(IdentityMarkField, {
        subject: 'project',
        value: { letters: 'XY', colour: 'ocean' },
        proposal: PROPOSAL,
        onchange,
      });

      await fireEvent.input(lettersField(), { target: { value: '' } });
      // The preview keeps a mark while the field is empty: the proposal's letters.
      expect(previewTiles()[0].querySelector('.identity-mark')).toHaveAttribute('title', 'CL');
      await fireEvent.blur(lettersField());

      expect(lettersField()).toHaveValue('CL');
      expect(onchange).toHaveBeenLastCalledWith({ letters: 'CL', colour: 'ocean' });
      expect(screen.queryByRole('alert')).toBeNull();
    });

    it('names an unfinished pair only once the field was left, never while it is typed', async () => {
      render(IdentityMarkField, { subject: 'project', value: { ...PROPOSAL }, proposal: PROPOSAL });

      await fireEvent.input(lettersField(), { target: { value: 'c' } });
      expect(screen.queryByRole('alert')).toBeNull();
      expect(lettersField()).not.toHaveAttribute('aria-invalid');
      await fireEvent.blur(lettersField());

      expect(screen.getByRole('alert')).toHaveTextContent(
        'Enter a letter, then a letter or a digit.',
      );
      expect(lettersField()).toHaveAttribute('aria-invalid', 'true');
    });

    it('refuses a taken pair with its holder and the free pairs, and takes the one that is pressed', async () => {
      const onchange = vi.fn();
      render(IdentityMarkField, {
        subject: 'project',
        value: { letters: 'CR', colour: 'ocean' },
        proposal: PROPOSAL,
        refusal: { holder: 'pm-mcp-core', pair: 'CR', free_pairs: ['CI', 'CN', 'C2'] },
        onchange,
      });

      expect(screen.getByRole('alert')).toHaveTextContent(
        'pm-mcp-core uses CR. Free pairs: CI, CN, C2.',
      );
      expect(lettersField()).toHaveAttribute('aria-invalid', 'true');
      const free = within(screen.getByTestId('mark-field-free-pairs')).getAllByRole('button');
      expect(free.map((button) => button.textContent?.trim())).toEqual([
        'Take CI',
        'Take CN',
        'Take C2',
      ]);

      await fireEvent.click(free[1]);

      expect(onchange).toHaveBeenLastCalledWith({ letters: 'CN', colour: 'ocean' });
      expect(lettersField()).toHaveValue('CN');
      // The refusal named CR: with another pair in the field it is no longer said.
      expect(screen.queryByRole('alert')).toBeNull();
      expect(screen.queryByTestId('mark-field-free-pairs')).toBeNull();
      // The pressed button left with the list: the focus stands in the field that holds the pair.
      expect(lettersField()).toHaveFocus();
    });

    it('reports a free pair taken by its button as a change of the person, as typed letters are', async () => {
      const view = render(IdentityMarkField, {
        subject: 'project',
        value: { letters: 'CR', colour: 'ocean' },
        proposal: PROPOSAL,
        refusal: { holder: 'pm-mcp-core', pair: 'CR', free_pairs: ['CI', 'CN'] },
      });
      const changed = vi.fn();
      view.container.addEventListener('change', changed);

      await fireEvent.click(
        within(screen.getByTestId('mark-field-free-pairs')).getByRole('button', {
          name: 'Take CN',
        }),
      );

      // The event comes from the field that now holds the pair, once, and rises to the form.
      expect(changed).toHaveBeenCalledTimes(1);
      expect(changed.mock.calls[0][0].target).toBe(lettersField());
      expect(lettersField()).toHaveValue('CN');
    });

    it('reports Letters and Glyph as a change of the person, as typed letters are', async () => {
      const view = render(IdentityMarkField, {
        subject: 'project',
        value: { letters: 'CR', colour: 'ocean', glyph: 'anchor' },
        proposal: PROPOSAL,
      });
      const changed = vi.fn();
      view.container.addEventListener('change', changed);

      await fireEvent.click(screen.getByRole('radio', { name: 'Letters' }));

      expect(changed).toHaveBeenCalledTimes(1);
      expect(changed.mock.calls[0][0].target).toBe(lettersField());
      expect(lettersField()).toHaveValue('CR');

      await fireEvent.click(screen.getByRole('radio', { name: 'Glyph' }));

      expect(changed).toHaveBeenCalledTimes(2);
      expect(changed.mock.calls[1][0].target).toBe(lettersField());
    });

    it('disables Letters and Glyph while the form is disabled', () => {
      const onchange = vi.fn();
      render(IdentityMarkField, {
        subject: 'project',
        value: { letters: 'CR', colour: 'ocean', glyph: 'anchor' },
        proposal: PROPOSAL,
        disabled: true,
        onchange,
      });

      // A disabled option takes no press: the browser sends it none, and the choice stands.
      expect(screen.getByRole('radio', { name: 'Letters' })).toBeDisabled();
      expect(screen.getByRole('radio', { name: 'Glyph' })).toBeDisabled();
      expect(onchange).not.toHaveBeenCalled();
      expect(screen.getByRole('radio', { name: 'Glyph' })).toBeChecked();
      expect(screen.getByTestId('mark-field-glyphs')).toBeInTheDocument();
    });

    it('says a taken pair without alternatives in its own sentence', () => {
      render(IdentityMarkField, {
        subject: 'project',
        value: { letters: 'CR', colour: 'ocean' },
        proposal: PROPOSAL,
        refusal: { holder: 'pm-mcp-core', pair: 'CR', free_pairs: [] },
      });

      expect(screen.getByRole('alert')).toHaveTextContent('pm-mcp-core uses CR.');
      expect(screen.getByRole('alert')).not.toHaveTextContent('Free pairs');
      expect(screen.queryByTestId('mark-field-free-pairs')).toBeNull();
    });

    it('offers the 24 glyphs on Glyph and draws the picked one in place of the letters in the preview', async () => {
      const onchange = vi.fn();
      render(IdentityMarkField, {
        subject: 'project',
        value: { ...PROPOSAL },
        proposal: PROPOSAL,
        onchange,
      });

      await fireEvent.click(screen.getByRole('radio', { name: 'Glyph' }));
      // Nothing proposes a glyph: opening the grid picks none.
      expect(onchange).not.toHaveBeenCalled();
      const glyphs = within(screen.getByTestId('mark-field-glyphs')).getAllByRole('radio');
      expect(glyphs.map((glyph) => (glyph as HTMLInputElement).value)).toEqual([
        ...IDENTITY_GLYPH_IDS,
      ]);
      expect(glyphs.some((glyph) => (glyph as HTMLInputElement).checked)).toBe(false);

      await fireEvent.click(screen.getByRole('radio', { name: 'Anchor' }));

      expect(onchange).toHaveBeenLastCalledWith({
        letters: 'CL',
        colour: 'ocean',
        glyph: 'anchor',
      });
      for (const tile of previewTiles()) {
        expect(tile.querySelector('.identity-mark__glyph')).not.toBeNull();
        expect(tile.querySelector('.identity-mark__letters')).toBeNull();
        // The letters stay the mark's name.
        expect(tile.querySelector('.identity-mark')).toHaveAttribute('title', 'CL');
      }
    });

    it('drops the glyph on Letters and brings the same one back on Glyph', async () => {
      const onchange = vi.fn();
      render(IdentityMarkField, {
        subject: 'project',
        value: { letters: 'CR', colour: 'ocean', glyph: 'anchor' },
        proposal: PROPOSAL,
        onchange,
      });
      // A mark that holds a glyph opens on it.
      expect(screen.getByRole('radio', { name: 'Glyph' })).toBeChecked();
      expect(screen.getByRole('radio', { name: 'Anchor' })).toBeChecked();

      await fireEvent.click(screen.getByRole('radio', { name: 'Letters' }));
      expect(onchange).toHaveBeenLastCalledWith({ letters: 'CR', colour: 'ocean' });
      expect(previewTiles()[0].querySelector('.identity-mark__letters')).toHaveTextContent('CR');

      await fireEvent.click(screen.getByRole('radio', { name: 'Glyph' }));
      expect(onchange).toHaveBeenLastCalledWith({
        letters: 'CR',
        colour: 'ocean',
        glyph: 'anchor',
      });
    });

    it('reports the colour a person chooses', async () => {
      const onchange = vi.fn();
      render(IdentityMarkField, {
        subject: 'project',
        value: { ...PROPOSAL },
        proposal: PROPOSAL,
        onchange,
      });

      await fireEvent.click(screen.getByRole('radio', { name: 'Rust' }));

      expect(onchange).toHaveBeenLastCalledWith({ letters: 'CL', colour: 'rust' });
      expect(previewTiles()[3].querySelector('.identity-mark')).toHaveAttribute('data-hue', 'rust');
    });

    it('names the fields in German', () => {
      useCatalogue('de');
      render(IdentityMarkField, { subject: 'project', value: { ...PROPOSAL }, proposal: PROPOSAL });

      expect(screen.getByRole('textbox', { name: 'Buchstaben' })).toHaveValue('CL');
      expect(screen.getByRole('radio', { name: 'Symbol' })).not.toBeChecked();
      expect(screen.getByRole('radio', { name: 'Ozean (vorgeschlagen)' })).toBeChecked();
      expect(screen.getByRole('group', { name: 'Farbe' })).toBeInTheDocument();
    });
  });

  describe('an epic', () => {
    const EPIC: IdentityMarkRecord = { letters: 'RH', colour: 'tone:1' };

    it('offers the six tones of the project’s colour first, then the other colours, and no glyph', () => {
      render(IdentityMarkField, {
        subject: 'epic',
        value: { ...EPIC },
        proposal: EPIC,
        projectMark: PROJECT,
      });

      const colours = within(screen.getByTestId('mark-field-colours')).getAllByRole('radio');
      expect(colours.map((colour) => (colour as HTMLInputElement).value)).toEqual([
        ...IDENTITY_TONES.map((tone) => `tone:${tone}`),
        ...IDENTITY_HUES,
      ]);
      expect(
        screen.getByRole('group', { name: "Tones of the project's colour" }),
      ).toBeInTheDocument();
      expect(screen.getByRole('group', { name: 'Other colours' })).toBeInTheDocument();
      expect(screen.getByRole('radio', { name: 'Tone 1 (proposed)' })).toBeChecked();
      expect(screen.getByTestId('mark-field-epic-back')).toHaveTextContent(
        "The tile behind always takes the project's colour.",
      );
      // An epic's mark holds letters and a colour: the Mark field with its Glyph tab is a project's.
      expect(screen.queryByRole('radio', { name: 'Glyph' })).toBeNull();
    });

    it('keeps the project’s tile behind a colour of the epic’s own', async () => {
      const onchange = vi.fn();
      render(IdentityMarkField, {
        subject: 'epic',
        value: { ...EPIC },
        proposal: EPIC,
        projectMark: PROJECT,
        onchange,
      });
      const tile = (): HTMLElement => previewTiles()[3].querySelector('.epic-mark') as HTMLElement;
      const BACK = '--identity-back-fill: var(--color-id-indigo);';
      expect(tile().getAttribute('style')).toContain(BACK);
      expect(tile().getAttribute('style')).toContain(
        '--identity-fill: var(--color-id-indigo-tone-1);',
      );

      await fireEvent.click(screen.getByRole('radio', { name: 'Plum' }));

      expect(onchange).toHaveBeenLastCalledWith({ letters: 'RH', colour: 'plum' });
      expect(tile()).toHaveAttribute('title', 'RH');
      expect(tile()).toHaveAttribute('data-hue', 'plum');
      expect(tile().getAttribute('style')).toContain('--identity-fill: var(--color-id-plum);');
      // The tile behind is the project's, whatever the epic's colour.
      expect(tile().getAttribute('style')).toContain(BACK);
    });

    it('draws the other active epics of the project beside the preview', () => {
      render(IdentityMarkField, {
        subject: 'epic',
        value: { ...EPIC },
        proposal: EPIC,
        projectMark: PROJECT,
        others: [{ letters: 'U2', colour: 'tone:2' }],
      });

      expect(
        within(screen.getByTestId('mark-field-others')).getByRole('img', { name: 'U2' }),
      ).toBeInTheDocument();
    });
  });

  describe('an epic of a project without a mark (WR2-132)', () => {
    const OWN: IdentityMarkRecord = { letters: 'RH', colour: 'plum' };

    it('says what is missing for the tile in place of an empty preview', () => {
      render(IdentityMarkField, { subject: 'epic', value: { ...OWN }, proposal: OWN });

      const preview = screen.getByTestId('mark-field-preview');
      expect(within(preview).getByTestId('mark-field-preview-missing')).toHaveTextContent(
        "The project holds no mark yet: the epic's tile and the tones of the project's colour cannot be drawn.",
      );
      // No box of four empty places is drawn where no tile can stand.
      expect(preview.querySelectorAll('.mark-field__size')).toHaveLength(0);
    });

    it('calls its only group of colours just Colour and marks the proposed one', () => {
      render(IdentityMarkField, { subject: 'epic', value: { ...OWN }, proposal: OWN });

      expect(screen.queryByText('Other colours')).toBeNull();
      expect(screen.queryByRole('group', { name: 'Other colours' })).toBeNull();
      expect(screen.getByRole('group', { name: 'Colour' })).toBeInTheDocument();
      expect(screen.getByRole('radio', { name: 'Plum (proposed)' })).toBeChecked();
    });

    it('says nothing is missing while the mark of the project is not read yet', () => {
      render(IdentityMarkField, {
        subject: 'epic',
        value: { ...OWN },
        proposal: OWN,
        projectMarkKnown: false,
      });

      expect(screen.queryByTestId('mark-field-preview-missing')).toBeNull();
    });

    it('keeps the group Other colours where the project holds a mark', () => {
      render(IdentityMarkField, {
        subject: 'epic',
        value: { ...OWN },
        proposal: OWN,
        projectMark: PROJECT,
      });

      expect(screen.getByRole('group', { name: 'Other colours' })).toBeInTheDocument();
      expect(screen.queryByTestId('mark-field-preview-missing')).toBeNull();
    });
  });

  // Reads the style source: jsdom lays nothing out. A legend is no item of its field set's flex
  // row, so the gap does not reach it and the ring of the chosen colour touched the word above.
  it('keeps the label of a group off its first option (WR2-153, style source)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'IdentityMarkField.svelte'));
    expect(ruleOf(sheet, '.mark-field__group > .mark-field__label')).toMatch(
      /margin-block-end:\s*var\(--space-2\);/,
    );
  });

  describe('the letters a field can hold', () => {
    it.each([
      ['cl', 'CL'],
      ['c2', 'C2'],
      ['2c', 'C'],
      ['c-l', 'CL'],
      ['clx', 'CL'],
      ['  ', ''],
      ['99', ''],
    ])('reads %j as %j', (typed, letters) => {
      expect(lettersOf(typed)).toBe(letters);
    });
  });

  describe('the mark a form sends', () => {
    it('sends the mark as the field holds it', () => {
      expect(markToSend({ letters: 'C2', colour: 'rust', glyph: 'key' }, PROPOSAL)).toEqual({
        letters: 'C2',
        colour: 'rust',
        glyph: 'key',
      });
    });

    it('sends the proposal’s letters for a field emptied and not left yet', () => {
      expect(markToSend({ letters: '', colour: 'rust' }, PROPOSAL)).toEqual({
        letters: 'CL',
        colour: 'rust',
      });
    });

    it.each([
      ['an unfinished pair', { letters: 'C', colour: 'rust' }, PROPOSAL],
      ['an emptied field without a proposal', { letters: '', colour: 'rust' }, null],
      ['no mark', null, PROPOSAL],
    ])('sends nothing for %s', (_name, mark, proposal) => {
      expect(markToSend(mark, proposal)).toBeNull();
    });
  });
});
