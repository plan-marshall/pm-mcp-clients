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
    expect(mark.getAttribute('style')).toContain('--identity-fill: var(--color-id-indigo-tone-1)');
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
    expect(mark.getAttribute('style')).toContain('--identity-fill: var(--color-id-indigo-tone-1)');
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

  it.each<[string, { hue?: string; tone?: unknown; size?: unknown; projectHue?: string }, string]>([
    ['a hue no list names', { hue: 'teal' }, 'teal'],
    ['a hue that would leave the style attribute', { hue: 'rust); color: red; --x: (' }, 'rust)'],
    ['a tone no list names', { tone: 7 }, 'tone-7'],
    ['a tone of zero', { tone: 0 }, 'tone-0'],
    ['a tone that would leave the style attribute', { tone: '1); color: red; --x: (' }, 'red'],
    ['a size no list names', { size: 17 }, '17px'],
    ['a size that would leave the style attribute', { size: '24px; color: red' }, 'red'],
    ['a project hue no list names', { projectHue: 'teal' }, 'teal'],
  ])('refuses %s and writes it into no style', (_name, given, carried) => {
    vi.spyOn(console, 'warn').mockImplementation(() => {});
    const { container } = render(EpicMark, {
      props: {
        mark: {
          hue: (given.hue ?? 'rust') as never,
          letters: 'RH',
          ...('tone' in given ? { tone: given.tone as never } : {}),
        },
        project: { hue: (given.projectHue ?? 'indigo') as never, letters: 'CL' },
        size: (given.size ?? 24) as never,
      },
    });

    const refused = container.querySelector('[data-refused]') as HTMLElement;
    expect(refused).toHaveClass('epic-mark--refused');
    expect(container.querySelector('.epic-mark__front')).toBeNull();
    for (const styled of container.querySelectorAll('[style]')) {
      expect(styled.getAttribute('style')).not.toContain(carried);
    }
    expect(refused.getAttribute('style')).toBe('--identity-size: 24px;');
  });

  it('names the mark by its letters, and is hidden from the accessibility tree when decorative', () => {
    const named = render(EpicMark, {
      props: { mark: { hue: 'indigo', letters: 'RH', tone: 1 }, project: PROJECT },
    });
    const namedMark = named.container.querySelector('.epic-mark') as HTMLElement;
    expect(namedMark.getAttribute('role')).toBe('img');
    expect(namedMark.getAttribute('aria-label')).toBe('RH');
    expect(namedMark.hasAttribute('aria-hidden')).toBe(false);
    named.unmount();

    const { container } = render(EpicMark, {
      props: {
        mark: { hue: 'indigo', letters: 'RH', tone: 1 },
        project: PROJECT,
        decorative: true,
      },
    });
    const mark = container.querySelector('.epic-mark') as HTMLElement;

    expect(mark.getAttribute('aria-hidden')).toBe('true');
    expect(mark.hasAttribute('role')).toBe(false);
    expect(mark.hasAttribute('aria-label')).toBe(false);
    expect(screen.queryByRole('img')).toBeNull();
    expect(mark).toHaveTextContent('RH');
  });

  it('separates the front tile from the back tile by a ring in the ground colour, never an identity colour', () => {
    const style = stylesheetOf(path.resolve(__dirname, 'EpicMark.svelte'));
    const front = ruleOf(style, '.epic-mark__front');

    expect(front).toContain('box-shadow: 0 0 0 max(1px, calc(var(--identity-size) * 0.06))');
    expect(front).toContain('var(--identity-ring, var(--color-bg-surface))');
    expect(front).not.toContain('--color-id-');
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
