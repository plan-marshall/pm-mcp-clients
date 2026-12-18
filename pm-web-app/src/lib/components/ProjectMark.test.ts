import { afterEach, describe, expect, it, vi } from 'vitest';
import path from 'node:path';
import { render, screen } from '@testing-library/svelte';
import ProjectMark from './ProjectMark.svelte';
import { identityGlyphUrl } from '../icons/identity/identityIcons';
import { blockOf, stylesheetOf } from '../test/stylesheet';

/**
 * `ProjectMark` (components-identity.adoc, The Two Marks): a tile in the project's identity
 * colour with its two letters, or its chosen glyph in place of them; the letters are always the
 * accessible name, and a mark given no letters is refused.
 */

afterEach(() => {
  vi.restoreAllMocks();
});

describe('ProjectMark', () => {
  it('draws the project tile with its letters as the accessible name', () => {
    const { container } = render(ProjectMark, {
      props: { mark: { hue: 'indigo', letters: 'CL' }, size: 24 },
    });
    const mark = screen.getByRole('img', { name: 'CL' });

    expect(mark).toHaveClass('identity-mark');
    expect(mark).toHaveTextContent('CL');
    expect(mark.getAttribute('style')).toContain('--identity-fill: var(--color-id-indigo)');
    expect(mark.getAttribute('style')).toContain('--identity-ink: var(--color-on-id)');
    expect(mark.getAttribute('style')).toContain('--identity-size: 24px');
    expect(container.querySelector('.identity-mark__letters')).not.toBeNull();
  });

  it.each([20, 24, 32, 48] as const)('draws the tile at %i px', (size) => {
    const { container } = render(ProjectMark, {
      props: { mark: { hue: 'ocean', letters: 'CL' }, size },
    });
    const mark = container.querySelector('.identity-mark') as HTMLElement;
    const style = stylesheetOf(path.resolve(__dirname, 'ProjectMark.svelte'));

    expect(mark.getAttribute('style')).toContain(`--identity-size: ${size}px`);
    expect(blockOf(style, '.identity-mark')).toContain('inline-size: var(--identity-size)');
    expect(blockOf(style, '.identity-mark')).toContain('block-size: var(--identity-size)');
  });

  it('shows the chosen glyph in place of the letters and keeps the letters as the accessible name', () => {
    const { container } = render(ProjectMark, {
      props: { mark: { hue: 'indigo', letters: 'CL', glyph: 'feather' }, size: 32 },
    });
    const mark = screen.getByRole('img', { name: 'CL' });
    const glyph = container.querySelector('.identity-mark__glyph') as HTMLElement;
    const glyphRule = blockOf(
      stylesheetOf(path.resolve(__dirname, 'ProjectMark.svelte')),
      '.identity-mark__glyph',
    );

    expect(mark).toBe(container.querySelector('.identity-mark'));
    expect(container.querySelector('.identity-mark__letters')).toBeNull();
    expect(glyph).not.toBeNull();
    expect(glyph.getAttribute('aria-hidden')).toBe('true');
    expect(glyph.getAttribute('style')).toContain(`url("${identityGlyphUrl('feather')}")`);
    expect(glyphRule).toContain('mask-image: var(--identity-glyph-url)');
    expect(mark).not.toHaveTextContent('CL');
  });

  it('refuses letters that are not two letters', () => {
    vi.spyOn(console, 'warn').mockImplementation(() => {});
    const { container } = render(ProjectMark, {
      props: { mark: { hue: 'indigo', letters: 'ABC' }, size: 24 },
    });

    expect(container.querySelector('[data-refused]')).not.toBeNull();
  });

  it('counts combining letter marks as graphemes', () => {
    render(ProjectMark, {
      props: { mark: { hue: 'indigo', letters: 'A\u0308B' }, size: 24 },
    });

    expect(screen.getByRole('img', { name: 'A\u0308B' })).toBeInTheDocument();
  });

  it('refuses a mark given no letters and never draws an empty tile', () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => {});
    const { container } = render(ProjectMark, {
      props: { mark: { hue: 'indigo', letters: '' }, size: 24 },
    });

    const refused = container.querySelector('[data-refused]');
    expect(refused).not.toBeNull();
    expect(refused).toHaveClass('identity-mark--refused');
    expect(container.querySelector('.identity-mark__letters')).toBeNull();
    expect(screen.getByRole('img', { name: '!' })).toBe(refused);
    expect(warn).toHaveBeenCalledWith(expect.stringContaining('no letters'));
  });

  it('refuses a mark whose letters are only white space', () => {
    vi.spyOn(console, 'warn').mockImplementation(() => {});
    const { container } = render(ProjectMark, {
      props: { mark: { hue: 'indigo', letters: '   ' }, size: 24 },
    });

    expect(container.querySelector('[data-refused]')).not.toBeNull();
  });

  it('draws the tile from the identity tokens and in outline in forced colours and print', () => {
    const style = stylesheetOf(path.resolve(__dirname, 'ProjectMark.svelte'));
    const forced = blockOf(style, '@media (forced-colors: active)');
    const print = blockOf(style, '@media print');

    expect(style).toContain('background-color: var(--identity-fill)');
    expect(style).toContain('color: var(--identity-ink)');
    expect(forced).toContain('outline:');
    expect(forced).toContain('background-color: transparent');
    expect(forced).toContain('color: CanvasText');
    expect(print).toContain('background-color: transparent');
    expect(print).toContain('color: var(--color-mascot-outline)');
    expect(print).toContain('outline: 1px solid var(--color-mascot-outline)');
    expect(print).toContain('print-color-adjust: exact');
  });
});
