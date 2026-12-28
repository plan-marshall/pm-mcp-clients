import { describe, it, expect, vi } from 'vitest';
import path from 'node:path';
import { createRawSnippet } from 'svelte';
import { fireEvent, render, screen } from '@testing-library/svelte';
import RowLink from './RowLink.svelte';
import { AUTHORITY_FORM } from '../../test/appPathAuthorityForms';
import { ruleOf, rulesOf, styleOf } from '../../test/templateStyle';
import { ruleOf as stylesheetRuleOf, stylesheetOf } from '../test/stylesheet';

/**
 * `RowLink` (components.adoc, RowLink): a row that opens the object it stands for. The title is the
 * link and its target is stretched over the whole row, so the row takes the hover, the pointer and
 * the focus ring; the controls inside lie above it as separate targets.
 */

const STYLE = styleOf(path.resolve(__dirname, 'RowLink.svelte'));

/** The row's slots, as a caller hands them in. */
const KIND = createRawSnippet(() => ({ render: () => '<span data-testid="row-kind">Plan</span>' }));
const TAGS = createRawSnippet(() => ({
  render: () => '<span data-testid="row-tags">running</span>',
}));

/** The row's nested controls, as a caller hands them in. */
const ACTS = createRawSnippet(() => ({
  render: () => '<button type="button" data-testid="row-menu">More</button>',
}));

describe('RowLink', () => {
  it('draws exactly one anchor per row, over the title', () => {
    const { container } = render(RowLink, {
      props: { href: '/plans/fix-relay', title: 'Fix Relay Transport', kind: KIND, tags: TAGS },
    });
    const anchors = container.querySelectorAll('a');

    expect(anchors).toHaveLength(1);
    expect(anchors[0]).toHaveAttribute('href', '/plans/fix-relay');
    expect(anchors[0]).toHaveClass('row-link__title');
    expect(anchors[0]).toHaveTextContent('Fix Relay Transport');
  });

  it('keeps the controls outside the anchor, as targets of their own', () => {
    const { container } = render(RowLink, {
      props: {
        href: '/plans/fix-relay',
        title: 'Fix Relay Transport',
        acts: ACTS,
      },
    });
    const anchor = container.querySelector('a') as HTMLAnchorElement;
    const menu = screen.getByTestId('row-menu');

    expect(anchor.contains(menu)).toBe(false);
    expect(container.querySelector('.row-link__acts')).toContainElement(menu);
  });

  it('marks the current row on its anchor, never on the wrapper', () => {
    const plain = render(RowLink, { props: { href: '/plans/a', title: 'A' } });
    expect(plain.container.querySelector('.row-link')).not.toHaveAttribute('aria-current');
    expect(plain.container.querySelector('a')).not.toHaveAttribute('aria-current');
    plain.unmount();

    const current = render(RowLink, { props: { href: '/plans/a', title: 'A', current: true } });
    expect(current.container.querySelector('.row-link')).not.toHaveAttribute('aria-current');
    expect(current.container.querySelector('a')).toHaveAttribute('aria-current', 'page');
    expect(current.container.querySelector('.row-link')).toHaveClass('row-link--current');
  });

  it('keeps the row menu the last element of the row markup', () => {
    const detail = createRawSnippet(() => ({
      render: () => '<span data-testid="row-detail">pm-mcp-clients › Relay Hardening</span>',
    }));
    const menu = createRawSnippet(() => ({
      render: () => '<button type="button" data-testid="row-menu">⋯</button>',
    }));
    const { container } = render(RowLink, {
      props: { href: '/plans/a', title: 'A', tags: TAGS, detail, acts: menu },
    });

    const row = container.querySelector('.row-link') as HTMLElement;
    const elements = Array.from(row.querySelectorAll('*'));
    expect(elements[elements.length - 1]).toBe(screen.getByTestId('row-menu'));
  });

  it('opens the object on a click on the title', async () => {
    const onAnchor = vi.fn();
    const { container } = render(RowLink, { props: { href: '/plans/a', title: 'A' } });
    const anchor = container.querySelector('a') as HTMLAnchorElement;
    anchor.addEventListener('click', onAnchor);

    const notPrevented = await fireEvent.click(anchor);

    expect(notPrevented).toBe(true);
    expect(onAnchor).toHaveBeenCalledTimes(1);
  });

  it('opens nothing on a click on a nested control', async () => {
    const onAnchor = vi.fn();
    const onMenu = vi.fn();
    const { container } = render(RowLink, {
      props: { href: '/plans/a', title: 'A', acts: ACTS },
    });
    const anchor = container.querySelector('a') as HTMLAnchorElement;
    anchor.addEventListener('click', onAnchor);
    const menu = screen.getByTestId('row-menu');
    menu.addEventListener('click', onMenu);

    await fireEvent.click(menu);

    expect(onMenu).toHaveBeenCalledTimes(1);
    expect(onAnchor).not.toHaveBeenCalled();
  });

  it.each(AUTHORITY_FORM)('draws %j (%s) as text with no anchor', (href) => {
    const { container } = render(RowLink, { props: { href, title: 'Fix Relay Transport' } });

    expect(container.querySelector('a')).toBeNull();
    expect(container.querySelector('[href]')).toBeNull();
    expect(container.querySelector('.row-link__title')).toHaveTextContent('Fix Relay Transport');
  });

  it.each([
    ['https://evil.example/x', 'a foreign origin'],
    ['javascript:alert(1)', 'a script address'],
    ['plans/relay', 'a relative address'],
  ])('draws %j (%s) as text with no anchor', (href, _why) => {
    const { container } = render(RowLink, { props: { href, title: 'Fix Relay Transport' } });

    expect(container.querySelector('a')).toBeNull();
    expect(container.querySelector('[href]')).toBeNull();
    expect(container.querySelector('.row-link__title')).toHaveTextContent('Fix Relay Transport');
  });

  it('takes the hover, the pointer and the focus ring on the whole row it opens', () => {
    expect(ruleOf(STYLE, '.row-link--opens:not(.row-link--current):hover')).toContain(
      'background-color',
    );
    expect(ruleOf(STYLE, '.row-link--opens')).toContain('cursor: pointer');
    // The ring follows the anchor's own keyboard focus, never a mouse click into a nested control.
    expect(ruleOf(STYLE, '.row-link:has(a:focus-visible)')).toContain(
      'box-shadow: var(--focus-ring)',
    );
    expect(ruleOf(STYLE, '.row-link:focus-within')).toBe('');
  });

  it('wraps a second line below the title, inside the row', () => {
    const detail = createRawSnippet(() => ({
      render: () => '<span data-testid="row-detail">pm-mcp-clients › Relay Hardening</span>',
    }));
    const { container } = render(RowLink, {
      props: { href: '/plans/a', title: 'A', detail },
    });

    const line = container.querySelector('.row-link__detail');
    expect(line).not.toBeNull();
    expect(line).toHaveTextContent('pm-mcp-clients › Relay Hardening');
    // The second line is text, not a target of its own: one anchor per row stays the rule.
    expect(container.querySelectorAll('a')).toHaveLength(1);
    expect(ruleOf(STYLE, '.row-link__detail')).toContain('grid-column: 1 / -1');
  });

  it('lifts and points on no row that opens nothing', () => {
    const { container } = render(RowLink, {
      props: { href: '//evil.example/x', title: 'Fix Relay Transport' },
    });

    expect(container.querySelector('.row-link')).not.toHaveClass('row-link--opens');
    expect(ruleOf(STYLE, '.row-link')).not.toContain('cursor: pointer');
    // No stretched target is emitted for a row that opens nothing.
    expect(ruleOf(STYLE, '.row-link__title::after')).toBe('');
  });

  it('keeps the selected row’s ground under the pointer', () => {
    expect(ruleOf(STYLE, '.row-link--opens:not(.row-link--current):hover')).not.toBe('');
    expect(ruleOf(STYLE, '.row-link--opens:hover')).toBe('');
    expect(ruleOf(STYLE, '.row-link--current')).toContain(
      'background-color: var(--color-brand-subtle)',
    );
  });

  it('stretches the title link over the row without a numeric layer', () => {
    expect(ruleOf(STYLE, 'a.row-link__title::after')).toContain('position: absolute');
    expect(ruleOf(STYLE, 'a.row-link__title::after')).toContain('inset: 0');
    expect(STYLE).not.toMatch(/z-index/);
  });

  it('lets the title wrap before it is cut: it is never shortened to make room for a tag (WR2-079)', () => {
    const title = ruleOf(STYLE, '.row-link__title');
    expect(title).toContain('overflow-wrap: anywhere');
    expect(title).toContain('min-inline-size: 0');
    expect(title).not.toContain('white-space: nowrap');
    expect(title).not.toContain('text-overflow: ellipsis');
    // The title keeps its whole width as its base, so the line breaks before the tags, not in it.
    expect(ruleOf(STYLE, '.row-link__head')).toContain('flex: 0 1 auto');
  });

  it('puts the title first and the facts after it on one wrapping line, the state last (WR2-149)', () => {
    const { container } = render(RowLink, {
      props: {
        href: '/plans/a',
        title: 'Fix Relay Transport',
        kind: KIND,
        tags: TAGS,
        acts: ACTS,
      },
    });

    const main = container.querySelector('.row-link__main') as HTMLElement;
    expect(main).not.toBeNull();
    // Kind mark and title are one piece that never parts; the tags follow it and may take the
    // line below, flush to the same right end, so the state dots of a list keep one edge.
    expect(Array.from(main.children).map((child) => child.className.split(' ')[0])).toEqual([
      'row-link__head',
      'row-link__tags',
    ]);
    const head = main.querySelector('.row-link__head') as HTMLElement;
    expect(head).toContainElement(screen.getByTestId('row-kind'));
    expect(head.querySelector('.row-link__title')).toHaveTextContent('Fix Relay Transport');
    expect(main).not.toContainElement(screen.getByTestId('row-menu'));

    const rule = ruleOf(STYLE, '.row-link__main');
    expect(rule).toContain('display: flex');
    expect(rule).toContain('flex-wrap: wrap');
    expect(rule).toContain('justify-content: space-between');
    expect(ruleOf(STYLE, '.row-link__head')).toContain('flex-wrap: nowrap');
    const tags = ruleOf(STYLE, '.row-link__tags');
    expect(tags).toContain('margin-inline-start: auto');
    expect(tags).toContain('justify-content: flex-end');
  });

  it('keeps the acts on the first line at every width: no width turns the row round (WR2-035)', () => {
    // The tags wrap where they do not fit beside the title; no container rule moves them below the
    // acts in a row that has room for both.
    expect(STYLE).not.toContain('@container');
    const grid = ruleOf(STYLE, '.row-link__grid');
    expect(grid).toContain('grid-template-columns: minmax(0, 1fr) auto');
    expect(grid).toContain("grid-template-areas: 'main acts'");
    expect(grid).toContain('align-items: start');
    expect(ruleOf(STYLE, '.row-link__main')).toContain('grid-area: main');
    expect(ruleOf(STYLE, '.row-link__acts')).toContain('grid-area: acts');
  });

  it('draws the rule straight and centres the row between two rules (WR2-283)', () => {
    const row = ruleOf(STYLE, '.row-link');
    // A radius on the element that carries the rule bends the rule's ends upwards.
    expect(row).not.toContain('border-radius');
    expect(row).toContain('border-block-end: 1px solid var(--color-border)');
    expect(row).toContain('display: grid');
    expect(row).toContain('align-content: center');
    // The first line has one height for the title and for the acts, so both stand on one axis.
    expect(ruleOf(STYLE, '.row-link__head')).toContain('min-block-size: var(--space-8)');
    expect(ruleOf(STYLE, '.row-link__acts')).toContain('min-block-size: var(--space-8)');
  });

  it('draws the selected row on the brand-subtle ground', () => {
    expect(ruleOf(STYLE, '.row-link--current')).toContain(
      'background-color: var(--color-brand-subtle)',
    );
  });

  it('draws a row of 40 px, 32 px compact and 44 px on a phone', () => {
    expect(ruleOf(STYLE, '.row-link')).toContain('min-block-size: 40px');
    expect(ruleOf(STYLE, '.row-link--compact')).toContain('min-block-size: 32px');
    expect(rulesOf(STYLE, '.row-link').join('\n')).toContain('min-block-size: 44px');
    expect(rulesOf(STYLE, '.row-link__acts').join('\n')).toContain('position: relative');
  });

  it('lets the row wrap on a narrow screen instead of overflowing it', () => {
    expect(ruleOf(STYLE, '.row-link__grid')).toContain('grid-template-areas');
    expect(ruleOf(STYLE, '.row-link__title')).toContain('min-inline-size: 0');
    expect(ruleOf(STYLE, '.row-link__tags')).toContain('flex-wrap: wrap');
    expect(ruleOf(STYLE, '.row-link__tags')).toContain('min-inline-size: 0');
  });

  it('keeps a copy chip in the tags slot above the stretched target', () => {
    expect(ruleOf(STYLE, '.row-link__tags :global(.chip)')).toContain('position: relative');
  });

  it('separates the row with a 1px rule in --color-border', () => {
    const { container } = render(RowLink, {
      props: { href: '/plans/a', title: 'A' },
    });
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'RowLink.svelte'));

    expect(container.querySelector('.row-link')).not.toBeNull();
    expect(stylesheetRuleOf(stylesheet, '.row-link')).toContain(
      'border-block-end: 1px solid var(--color-border)',
    );
  });

  it('draws no second rule inside a DataTable cell (D7)', () => {
    expect(ruleOf(STYLE, ':global(.data-table) .row-link')).toContain('border-block-end: 0');
  });
});
