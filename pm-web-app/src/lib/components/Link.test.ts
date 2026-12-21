import { describe, it, expect, vi } from 'vitest';
import path from 'node:path';
import { createRawSnippet } from 'svelte';
import { render, screen, fireEvent, waitFor } from '@testing-library/svelte';
import Link from './Link.svelte';
import {
  clearAllShortcuts,
  formatAriaKeyShortcuts,
  formatShortcutHint,
  registerShortcut,
  setSingleKeyShortcutsEnabled,
} from './shortcuts';
import { AUTHORITY_FORM } from '../../test/appPathAuthorityForms';
import { ruleOf, rulesOf, styleOf } from '../../test/templateStyle';

/**
 * `Link` (components.adoc, Link): an `<a href>` to a place of the app in one of three looks — text,
 * the secondary button look, or the chip look — never brand-coloured and never `href="#"`. Only a
 * path of the app becomes an anchor.
 */

const STYLE = styleOf(path.resolve(__dirname, 'Link.svelte'));

/** A stand-in icon, so the test sees where the snippet lands. */
const ICON = createRawSnippet(() => ({ render: () => '<span data-testid="link-icon"></span>' }));

describe('Link', () => {
  it('goes to its real href and names its destination', () => {
    render(Link, { props: { href: '/plans/fix-relay/report', label: 'Completion report' } });
    const link = screen.getByRole('link', { name: 'Completion report' });

    expect(link).toHaveAttribute('href', '/plans/fix-relay/report');
    expect(link).not.toHaveAttribute('target');
  });

  it.each(['text', 'button', 'chip'] as const)('draws the %s look', (look) => {
    render(Link, { props: { href: '/settings', label: 'Settings', look } });

    expect(screen.getByRole('link')).toHaveClass('link', `link--${look}`);
  });

  it('draws the text look when no look is asked for', () => {
    render(Link, { props: { href: '/settings', label: 'Settings' } });

    expect(screen.getByRole('link')).toHaveClass('link--text');
  });

  it.each(['', '#'])('draws a link without a known URL (%j) as text, never href="#"', (href) => {
    const { container } = render(Link, { props: { href, label: 'Settings' } });

    expect(screen.queryByRole('link')).toBeNull();
    expect(container.querySelector('a')).toBeNull();
    expect(container).toHaveTextContent('Settings');
  });

  it.each([
    'javascript:alert(1)',
    ' JaVaScRiPt:alert(1)',
    'data:text/html,<b>x</b>',
    'https://evil.example/login',
    '//evil.example/login',
    '/\\evil.example/login',
    '/\t/evil.example/login',
    '/\n/evil.example/login',
    'plans/relay',
  ])('draws %j, which is no path of the app, as text and never as an anchor', (href) => {
    const { container } = render(Link, { props: { href, label: 'Settings' } });

    expect(container.querySelector('a')).toBeNull();
    expect(container).toHaveTextContent('Settings');
  });

  describe('an address in authority form (finding ecc39d)', () => {
    it.each(AUTHORITY_FORM)('draws %j (%s) as text, with no anchor and no href', (href) => {
      const { container } = render(Link, { props: { href, label: 'Settings' } });

      expect(container.querySelector('a')).toBeNull();
      expect(container.querySelector('[href]')).toBeNull();
      expect(container.querySelector('span.link-text')).toHaveTextContent('Settings');
    });

    it.each([
      '/settings',
      '/projects',
      '/projects/relay',
      '/plans/fix-relay/report?tab=open#summary',
      '/a//b',
      '/?next=//app.invalid',
      '  /projects/relay\t',
    ])('keeps the path of the app %j as an anchor with the trimmed address as its href', (href) => {
      render(Link, { props: { href, label: 'Place' } });

      expect(screen.getByRole('link', { name: 'Place' })).toHaveAttribute('href', href.trim());
    });
  });

  it.each(['/settings', '/plans/fix-relay/report?tab=open#summary', ' /projects '])(
    'draws the path of the app %j as an anchor',
    (href) => {
      render(Link, { props: { href, label: 'Place' } });

      // The anchor carries the address that was checked, without the white space around it.
      expect(screen.getByRole('link', { name: 'Place' })).toHaveAttribute('href', href.trim());
    },
  );

  it('draws a fragment of this document as an anchor', () => {
    render(Link, { props: { href: '#deliverable-2', label: 'Intent tab' } });

    expect(screen.getByRole('link', { name: 'Intent tab' })).toHaveAttribute(
      'href',
      '#deliverable-2',
    );
  });

  it('follows a fragment by a replace, so the link adds no history entry', async () => {
    const target = document.createElement('section');
    target.id = 'deliverable-2';
    document.body.appendChild(target);
    const lengthBefore = window.history.length;

    render(Link, { props: { href: '#deliverable-2', label: 'Intent tab' } });
    await fireEvent.click(screen.getByRole('link', { name: 'Intent tab' }));

    expect(window.location.hash).toBe('#deliverable-2');
    expect(window.history).toHaveLength(lengthBefore);
    target.remove();
  });

  it('takes a plain click over when the caller acts itself and keeps the href for a modified click', async () => {
    const onactivate = vi.fn();
    render(Link, { props: { href: '/plans/fix-relay', label: 'Open', onactivate } });
    const link = screen.getByRole('link', { name: 'Open' });

    // The plain click is cancelled: the caller's push is the only navigation.
    expect(await fireEvent.click(link)).toBe(false);
    expect(onactivate).toHaveBeenCalledTimes(1);
    expect(link).toHaveAttribute('href', '/plans/fix-relay');

    await fireEvent.click(link, { metaKey: true });
    expect(onactivate).toHaveBeenCalledTimes(1);
  });

  it('puts the icon snippet before the label', () => {
    render(Link, { props: { href: '/designer', label: 'Process designer', icon: ICON } });
    const link = screen.getByRole('link');
    const icon = screen.getByTestId('link-icon');
    const label = link.querySelector('.link__label') as HTMLElement;

    expect(link).toContainElement(icon);
    expect(icon.compareDocumentPosition(label) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it('keeps the focus ring on every look', () => {
    expect(ruleOf(STYLE, '.link:focus-visible')).toContain('box-shadow: var(--focus-ring)');
  });

  it('takes the colour of the text around it and never the brand', () => {
    expect(ruleOf(STYLE, '.link--text')).toContain('color: inherit');
    expect(STYLE).not.toContain('--color-brand');
  });

  it('underlines a link in a sentence and a standing link only on hover', () => {
    expect(ruleOf(STYLE, '.link--text')).toContain('text-decoration: none');
    expect(ruleOf(STYLE, '.link--text:hover')).toContain('text-decoration: underline');
    expect(STYLE).toMatch(
      /:global\(:is\(p, li, dd, td, figcaption, blockquote\)\) > \.link--text\s*\{\s*text-decoration: underline/,
    );
  });

  it('draws the button look as the secondary Button', () => {
    const rule = ruleOf(STYLE, '.link--button');

    expect(rule).toContain('background-color: var(--color-bg-surface)');
    expect(rule).toContain('border: 1px solid var(--color-border-strong)');
    expect(rule).toContain('color: var(--color-text-primary)');
    expect(rule).toContain('border-radius: var(--radius-md)');
    expect(ruleOf(STYLE, '.link--button:hover')).toContain(
      'background-color: var(--color-bg-subtle)',
    );
  });

  it('gives every look a target of at least 24 px, and 44 px on a phone', () => {
    const [desktop, phone] = rulesOf(STYLE, '.link');

    expect(desktop).toContain('min-width: 24px');
    expect(desktop).toContain('min-height: 24px');
    expect(phone).toContain('min-width: 44px');
    expect(phone).toContain('min-height: 44px');
  });

  it('exempts only the inline text link of a sentence from the target size', () => {
    const running = ':global(:is(p, li, dd, td, figcaption, blockquote)) > .link--text';
    const [desktop, phone] = rulesOf(STYLE, running);

    for (const rule of [desktop, phone]) {
      expect(rule).toContain('min-width: 0');
      expect(rule).toContain('min-height: 0');
    }
    expect(STYLE.match(/min-width: 0/g)).toHaveLength(2);
  });

  it('draws the chip look on the subtle ground with the small radius', () => {
    const rule = ruleOf(STYLE, '.link--chip');

    expect(rule).toContain('background-color: var(--color-bg-subtle)');
    expect(rule).toContain('border-radius: var(--radius-sm)');
  });
});

describe('Link composite content and bare look', () => {
  /** A composite row body, the way a task row carries id, role and state. */
  const TASK = createRawSnippet(() => ({
    render: () =>
      '<span><span data-testid="task-id">TASK-1</span><span data-testid="task-role">impl</span></span>',
  }));

  /** @param element the rendered anchor @returns its classes without the component's own scope hash */
  function viewClasses(element: Element): string[] {
    return [...element.classList].filter((name) => !name.startsWith('svelte-'));
  }

  it('renders composite children as the whole link text instead of the label', () => {
    render(Link, {
      props: { href: '/plans/p1/report/task-1', label: 'TASK-1', children: TASK },
    });
    const link = screen.getByRole('link');

    expect(link.querySelector('[data-testid="task-id"]')).not.toBeNull();
    expect(link.querySelector('[data-testid="task-role"]')).not.toBeNull();
    expect(link.querySelector('.link__label')).toBeNull();
  });

  it('keeps the composite children when the address is no path of the app', () => {
    const { container } = render(Link, { props: { href: '', label: 'TASK-1', children: TASK } });

    expect(container.querySelector('a')).toBeNull();
    expect(container.querySelector('[data-testid="task-id"]')).not.toBeNull();
  });

  it('draws no look of its own in the bare look: the caller class is the whole class of the anchor', () => {
    render(Link, {
      props: { href: '/plans/p1/report/task-1', label: 'TASK-1', look: 'bare', class: 'task-row' },
    });

    expect(viewClasses(screen.getByRole('link'))).toEqual(['task-row']);
  });

  it('forwards the attributes a view passes in the bare look', () => {
    render(Link, {
      props: {
        href: '/plans/p1/report/task-1',
        label: 'TASK-1',
        look: 'bare',
        class: 'task-row',
        'aria-current': 'page',
        'data-advisory': 'Opens the task',
      },
    });
    const link = screen.getByRole('link');

    expect(link).toHaveAttribute('aria-current', 'page');
    expect(link).toHaveAttribute('data-advisory', 'Opens the task');
  });

  it('sets aria-keyshortcuts and hint from shortcut prop, and removes both when single-key shortcuts are off', async () => {
    clearAllShortcuts();
    setSingleKeyShortcutsEnabled(true);
    registerShortcut({
      id: 'nav.lens.3',
      scope: 'global',
      keys: 'g 3',
      labelKey: 'project.explorer.title',
      handler: vi.fn(),
    });

    render(Link, {
      props: { href: '/projects', label: 'Projects', advisory: 'Open projects', shortcut: 'nav.lens.3' },
    });
    const link = screen.getByRole('link', { name: 'Projects' });
    // Sequential chords are omitted from aria-keyshortcuts (WAI-ARIA 1.2) while hints remain visible.
    expect(formatAriaKeyShortcuts('g 3')).toBe('');
    expect(link).not.toHaveAttribute('aria-keyshortcuts');
    expect(link.getAttribute('title')).toContain(formatShortcutHint('g 3'));

    setSingleKeyShortcutsEnabled(false);
    await waitFor(() => {
      expect(link).not.toHaveAttribute('aria-keyshortcuts');
      expect(link.getAttribute('title')).toBe('Open projects');
    });

    clearAllShortcuts();
    setSingleKeyShortcutsEnabled(true);
  });
});
