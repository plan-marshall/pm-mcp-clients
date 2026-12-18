import { afterEach, describe, expect, it, vi } from 'vitest';
import path from 'node:path';
import { render, screen } from '@testing-library/svelte';
import EpicMark from './EpicMark.svelte';
import { identityGlyphUrl } from '../icons/identity/identityIcons';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';

/**
 * `EpicMark` (components-identity.adoc, The Two Marks): a stacked tile whose back tile is always
 * the project's colour and whose front tile takes a tone of the project's hue or a chosen identity
 * colour; the letters are the accessible name, a glyph replaces them by choice, and a mark given no
 * letters is refused.
 */

const PROJECT = { hue: 'indigo' as const, letters: 'CL' };

afterEach(() => {
  vi.restoreAllMocks();
});

describe('EpicMark', () => {
  it('draws the stack with the project colour behind and the first tone in front', () => {
    const { container } = render(EpicMark, {
      props: { mark: { hue: 'indigo', letters: 'RH', tone: 1 }, project: PROJECT, size: 32 },
    });
    const mark = screen.getByRole('img', { name: 'RH' });

    expect(mark).toHaveClass('epic-mark');
    expect(mark).toHaveTextContent('RH');
    expect(mark.getAttribute('data-mark')).toBe('epic');
    expect(mark.getAttribute('style')).toContain('--identity-back-fill: var(--color-id-indigo)');
    expect(mark.getAttribute('style')).toContain(
      '--identity-fill: var(--color-id-indigo-tone-1)',
    );
    expect(mark.getAttribute('style')).toContain('--identity-ink: var(--color-on-id-tone-1)');
    expect(mark.getAttribute('style')).toContain('--identity-size: 32px');
    expect(container.querySelector('.epic-mark__back')).not.toBeNull();
    expect(container.querySelector('.epic-mark__front')).not.toBeNull();
  });

  it('draws a chosen identity colour in front when the mark carries no tone', () => {
    render(EpicMark, {
      props: { mark: { hue: 'rust', letters: 'RH' }, project: PROJECT, size: 24 },
    });
    const mark = screen.getByRole('img', { name: 'RH' });

    expect(mark.getAttribute('style')).toContain('--identity-back-fill: var(--color-id-indigo)');
    expect(mark.getAttribute('style')).toContain('--identity-fill: var(--color-id-rust)');
    expect(mark.getAttribute('style')).toContain('--identity-ink: var(--color-on-id)');
  });

  it('draws a tone of the project hue even when the mark names another hue', () => {
    render(EpicMark, {
      props: { mark: { hue: 'rust', letters: 'RH', tone: 1 }, project: PROJECT, size: 24 },
    });
    const mark = screen.getByRole('img', { name: 'RH' });

    expect(mark.getAttribute('data-hue')).toBe('indigo');
    expect(mark.getAttribute('style')).toContain(
      '--identity-fill: var(--color-id-indigo-tone-1)',
    );
  });

  it.each([20, 24, 32, 48] as const)('draws the stack at %i px', (size) => {
    const { container } = render(EpicMark, {
      props: { mark: { hue: 'indigo', letters: 'RH', tone: 2 }, project: PROJECT, size },
    });
    const mark = container.querySelector('.epic-mark') as HTMLElement;
    const style = stylesheetOf(path.resolve(__dirname, 'EpicMark.svelte'));

    expect(mark.getAttribute('style')).toContain(`--identity-size: ${size}px`);
    expect(blockOf(style, '.epic-mark__front')).toContain('inline-size: var(--identity-size)');
    expect(blockOf(style, '.epic-mark__front')).toContain('block-size: var(--identity-size)');
  });

  it('shows the chosen glyph in place of the letters and keeps the letters as the accessible name', () => {
    const { container } = render(EpicMark, {
      props: {
        mark: { hue: 'indigo', letters: 'RH', tone: 1, glyph: 'lantern' },
        project: PROJECT,
        size: 32,
      },
    });
    const mark = screen.getByRole('img', { name: 'RH' });
    const glyph = container.querySelector('.epic-mark__glyph') as HTMLElement;
    const glyphRule = blockOf(
      stylesheetOf(path.resolve(__dirname, 'EpicMark.svelte')),
      '.epic-mark__glyph',
    );

    expect(mark).toBe(container.querySelector('.epic-mark'));
    expect(container.querySelector('.epic-mark__letters')).toBeNull();
    expect(glyph).not.toBeNull();
    expect(glyph.getAttribute('aria-hidden')).toBe('true');
    expect(glyph.getAttribute('style')).toContain(`url("${identityGlyphUrl('lantern')}")`);
    expect(glyphRule).toContain('mask-image: var(--identity-glyph-url)');
    expect(mark).not.toHaveTextContent('RH');
  });

  it('refuses letters that are not two letters', () => {
    vi.spyOn(console, 'warn').mockImplementation(() => {});
    const { container } = render(EpicMark, {
      props: { mark: { hue: 'indigo', letters: 'ABC' }, project: PROJECT, size: 24 },
    });

    expect(container.querySelector('[data-refused]')).not.toBeNull();
  });

  it('counts combining letter marks as graphemes', () => {
    render(EpicMark, {
      props: {
        mark: { hue: 'indigo', letters: 'A\u0308B', tone: 1 },
        project: PROJECT,
        size: 24,
      },
    });

    expect(screen.getByRole('img', { name: 'A\u0308B' })).toBeInTheDocument();
  });

  it('refuses a mark given no letters and draws no empty stack', () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => {});
    const { container } = render(EpicMark, {
      props: { mark: { hue: 'indigo', letters: '' }, project: PROJECT, size: 24 },
    });

    const refused = container.querySelector('[data-refused]');
    expect(refused).not.toBeNull();
    expect(refused).toHaveClass('epic-mark--refused');
    expect(container.querySelector('.epic-mark__front')).toBeNull();
    expect(screen.getByRole('img', { name: '!' })).toBe(refused);
    expect(warn).toHaveBeenCalledWith(expect.stringContaining('no letters'));
  });

  it('draws both tiles in outline in forced colours and print, so the stack keeps its second edge', () => {
    const style = stylesheetOf(path.resolve(__dirname, 'EpicMark.svelte'));
    const forced = blockOf(style, '@media (forced-colors: active)');
    const print = blockOf(style, '@media print');

    for (const block of [forced, print]) {
      expect(block).toContain('.epic-mark__back');
      expect(block).toContain('.epic-mark__front');
      expect(block).toContain('outline:');
      expect(block).toContain('background-color: transparent');
    }
    expect(forced).toContain('color: CanvasText');
    expect(print).toContain('outline: 1px solid var(--color-mascot-outline)');
    expect(ruleOf(print, '.epic-mark__front')).toContain('color: var(--color-mascot-outline)');
    expect(print).toContain('print-color-adjust: exact');
    expect(style).toContain('background-color: var(--identity-back-fill)');
    expect(style).toContain('background-color: var(--identity-fill)');
    expect(style).toContain('color: var(--identity-ink)');
  });
});
