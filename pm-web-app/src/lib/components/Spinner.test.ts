import fs from 'node:fs';
import path from 'node:path';
import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/svelte';
import { blockOf, ruleOf, stylesheetOf, withoutBlocks } from '../test/stylesheet';
import Spinner from './Spinner.svelte';

/**
 * Spinner (components.adoc § #supporting).
 *
 * Tests the single-line wait spinner, required label, and reduced-motion presentation.
 */

const COMPONENT_PATH = path.resolve(__dirname, 'Spinner.svelte');

describe('Spinner', () => {
  const source = fs.readFileSync(COMPONENT_PATH, 'utf-8');
  const stylesheet = stylesheetOf(COMPONENT_PATH);

  it('requires label via Svelte 5 $props() with no Loading… fallback', () => {
    expect(source).toContain('$props()');
    expect(source).not.toContain('Loading…');
    expect(source).not.toContain('export let ');
  });

  it('renders with role="status", ring, and visible/sr label text', () => {
    render(Spinner, { props: { label: 'Please wait…' } });
    const spinner = screen.getByRole('status');
    expect(spinner).toBeInTheDocument();
    expect(spinner).toHaveAttribute('aria-label', 'Please wait…');
    expect(spinner.querySelector('.spinner__ring')).not.toBeNull();
    expect(spinner.querySelector('.spinner__label')).toHaveTextContent('Please wait…');
  });

  it('supports custom sizes including 1.5rem', () => {
    expect(stylesheet).toContain("[data-size='1.5rem']");
    render(Spinner, { props: { size: '1.5rem', label: 'Saving…' } });
    const spinner = screen.getByRole('status');
    expect(spinner).toHaveAttribute('data-size', '1.5rem');
    expect(spinner).toHaveAttribute('aria-label', 'Saving…');
  });

  it('runs spin animation only under prefers-reduced-motion: no-preference', () => {
    const outsideMotion = withoutBlocks(stylesheet, '@media (prefers-reduced-motion: no-preference)');
    expect(outsideMotion).not.toMatch(/\banimation\s*:/);

    const motionBlock = blockOf(stylesheet, '@media (prefers-reduced-motion: no-preference)');
    expect(ruleOf(motionBlock, '.spinner__ring')).toMatch(/\banimation\s*:\s*spin\b/);
  });

  it('shows the label visibly beside the still ring under prefers-reduced-motion: reduce', () => {
    const reduceBlock = blockOf(stylesheet, '@media (prefers-reduced-motion: reduce)');
    const labelRule = ruleOf(reduceBlock, '.spinner__label');

    expect(labelRule).toMatch(/position\s*:\s*static\s*;/);
    expect(labelRule).toMatch(/width\s*:\s*auto\s*;/);
    expect(labelRule).toMatch(/height\s*:\s*auto\s*;/);
    expect(labelRule).toMatch(/overflow\s*:\s*visible\s*;/);
    expect(labelRule).toMatch(/clip-path\s*:\s*none\s*;/);
    expect(labelRule).not.toMatch(/1px|\bclip\s*:/);
  });
});
