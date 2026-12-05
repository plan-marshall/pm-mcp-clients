import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/svelte';
import { tick } from 'svelte';
import { get } from 'svelte/store';
import fs from 'node:fs';
import path from 'node:path';
import ObjectPageFixture from '../../test/fixtures/ObjectPageFixture.svelte';
import { reportBox } from '../../lib/test/resizeObserver';
import { styleOf, ruleOf, rulesOf } from '../../test/templateStyle';
import { sideColumnStore } from '../stores/sideColumn';

/**
 * `ObjectPage` (UX-P-03, template B): the head with kind, title, id, state and the acts, an
 * attention strip when the state asks for something, the tabs and the body. The page is capped at
 * 1440 px and centred on a page of its own; inside a column engine its `compact` form draws the head
 * of a list column only, with no cap and no path. Standing on its own it docks the chat's side
 * column through `side`, `sideOpen` and `onHideSide`.
 */

const SOURCE = path.resolve(__dirname, './ObjectPage.svelte');

const PROPS = {
  kind: 'Plan',
  title: 'Web: Four Page Templates',
  idChip: 'PLAN-43',
  state: 'Running, three tasks left',
  primaryAct: 'Open the decision',
  secondaryAct: 'Chat',
  overflowAct: 'More',
  attention: 'Waiting for your answer',
  tabs: 'Overview · Tasks',
  body: 'Tabs body',
};

describe('ObjectPage', () => {
  it('renders every part of the head through its slots', () => {
    render(ObjectPageFixture, { props: PROPS });

    expect(screen.getByTestId('object-page-kind')).toHaveTextContent('Plan');
    expect(
      screen.getByRole('heading', { name: 'Web: Four Page Templates', level: 1 }),
    ).toBeInTheDocument();
    expect(screen.getByTestId('object-page-id')).toHaveTextContent('PLAN-43');
    expect(screen.getByTestId('object-page-state')).toHaveTextContent('Running, three tasks left');
    expect(screen.getByRole('button', { name: 'Open the decision' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Chat' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'More' })).toBeInTheDocument();
  });

  it('renders the attention strip, the tabs and the body through their slots', () => {
    render(ObjectPageFixture, { props: PROPS });

    expect(screen.getByTestId('object-page-attention')).toHaveTextContent(
      'Waiting for your answer',
    );
    expect(screen.getByTestId('object-page-tabs')).toHaveTextContent('Overview · Tasks');
    expect(screen.getByTestId('object-page-body')).toHaveTextContent('Tabs body');
  });

  it('draws the compact head of a list column, and nothing below it', () => {
    render(ObjectPageFixture, { props: { ...PROPS, compact: true } });

    expect(screen.getByTestId('object-page-kind')).toHaveTextContent('Plan');
    expect(
      screen.getByRole('heading', { name: 'Web: Four Page Templates', level: 2 }),
    ).toBeInTheDocument();
    expect(screen.getByTestId('object-page-state')).toHaveTextContent('Running, three tasks left');
    // The main act is the view's secondary button; the id chip, the strip, the tabs and the body go.
    expect(screen.getByRole('button', { name: 'Open the decision' })).toBeInTheDocument();
    expect(screen.queryByTestId('object-page-id')).toBeNull();
    expect(screen.queryByTestId('object-page-attention')).toBeNull();
    expect(screen.queryByTestId('object-page-tabs')).toBeNull();
    expect(screen.queryByTestId('object-page-body')).toBeNull();
  });

  it('caps a page of its own at 1440 px and centres it, with no cap inside a column', () => {
    const style = styleOf(SOURCE);

    expect(ruleOf(style, '.object-page')).toContain('max-width: 1440px');
    expect(ruleOf(style, '.object-page')).toContain('margin-inline: auto');
    expect(rulesOf(style, '.object-page--compact').join('\n')).toContain('max-width: none');
    expect(rulesOf(style, '.object-page--in-column').join('\n')).toContain('max-width: none');
    expect(rulesOf(style, '.object-page--in-column').join('\n')).toContain('padding: 0');
  });

  it('draws its full head inside a column without the page cap', () => {
    render(ObjectPageFixture, { props: { ...PROPS, inColumn: true } });

    expect(screen.getByTestId('object-page')).toHaveClass('object-page--in-column');
    // The full head stays: the id chip, the attention strip, the tabs and the body.
    expect(screen.getByTestId('object-page-id')).toHaveTextContent('PLAN-43');
    expect(screen.getByTestId('object-page-attention')).toBeInTheDocument();
    expect(screen.getByTestId('object-page-tabs')).toBeInTheDocument();
  });

  it('carries no path slot, and docks the side column through its own props', () => {
    const source = fs.readFileSync(SOURCE, 'utf-8');

    expect(source).not.toContain('name="path"');
    expect(source).not.toContain('object-page-path');
    expect(source).toContain('export let side: Snippet');
    expect(source).toContain('export let sideOpen');
    expect(source).toContain('export let onHideSide');
  });

  it('keeps the page cap while the chat is docked', () => {
    const style = styleOf(SOURCE);

    expect(ruleOf(style, '.object-page--side .object-page__main')).toContain(
      'max-inline-size: 1440px',
    );
  });

  it('adds no second surface around the strip and the tabs', () => {
    const style = styleOf(SOURCE);

    expect(style).not.toMatch(/\.object-page__attention\s*\{/);
    expect(style).not.toMatch(/\.object-page__tabs\s*\{/);
  });

  it('takes the 12 px inset on the phone', () => {
    const style = styleOf(SOURCE);
    const index = style.indexOf('@media (max-width: 480px)');

    expect(index).toBeGreaterThanOrEqual(0);
    const phone = style.slice(index);
    expect(phone).toMatch(/padding: var\(--space-3\)/);
    // A column of the engine brings its own inset: the phone rule leaves it at `padding: 0`.
    expect(phone).toContain(':not(.object-page--compact)');
    expect(phone).toContain(':not(.object-page--in-column)');
  });
});

describe('the side column of the object page', () => {
  /**
   * @returns the width the side column takes from its bound custom property
   */
  function sideWidth(): number {
    return Number.parseFloat(
      screen.getByTestId('side-column').style.getPropertyValue('--side-width'),
    );
  }

  /**
   * Renders a page of its own with the chat, at a remembered container width.
   *
   * @param container the container's width in px
   * @param sideOpen whether the chat is open
   * @param onHideSide the act the side column reports
   */
  async function renderSide(container: number, sideOpen = true, onHideSide = () => {}) {
    render(ObjectPageFixture, {
      props: { ...PROPS, sideBody: 'The chat', sideOpen, onHideSide },
    });
    reportBox(screen.getByTestId('object-page'), container, 800);
    await tick();
  }

  it('draws no side column while the chat is closed', async () => {
    await renderSide(1440, false);

    expect(screen.queryByTestId('side-column')).toBeNull();
    expect(screen.getByTestId('object-page-body')).toHaveTextContent('Tabs body');
  });

  it('docks the chat at 480 px where the object keeps its room', async () => {
    await renderSide(1440);

    expect(sideWidth()).toBe(480);
    expect(screen.getByTestId('side-column')).not.toHaveClass('side-column--taken');
  });

  it('narrows the chat to 400 px where 480 would drop the object below its minimum', async () => {
    await renderSide(960);

    expect(sideWidth()).toBe(400);
    expect(screen.getByTestId('side-column')).not.toHaveClass('side-column--taken');
  });

  it('lets the chat take the space where the object, the gap and the chat no longer fit', async () => {
    await renderSide(928);

    expect(screen.getByTestId('side-column')).toHaveClass('side-column--taken');
  });

  it('lets the chat take the space on a phone, the page behind it inert', async () => {
    await renderSide(390);

    expect(screen.getByTestId('side-column')).toHaveClass('side-column--taken');
    expect(screen.getByTestId('object-page-main')).toHaveAttribute('inert');
    expect(ruleOf(styleOf(SOURCE), '.object-page__main[inert]')).toContain('display: none');
  });

  it('takes no inert on the page once the chat is hidden', async () => {
    const props = { ...PROPS, sideBody: 'The chat', sideOpen: true };
    const rendered = render(ObjectPageFixture, { props });
    reportBox(screen.getByTestId('object-page'), 390, 800);
    await tick();
    expect(screen.getByTestId('object-page-main')).toHaveAttribute('inert');

    await rendered.rerender({ ...props, sideOpen: false });
    await tick();

    expect(screen.queryByTestId('side-column')).toBeNull();
    expect(screen.getByTestId('object-page-main')).not.toHaveAttribute('inert');
    expect(screen.getByTestId('object-page-main')).toBeVisible();
  });

  it('tells the shell whether its chat takes the screen', async () => {
    const before = get(sideColumnStore);
    const props = { ...PROPS, sideBody: 'The chat', sideOpen: true };
    const rendered = render(ObjectPageFixture, { props });
    reportBox(screen.getByTestId('object-page'), 1440, 800);
    await tick();
    expect(get(sideColumnStore)).toEqual({ shown: before.shown + 1, taken: before.taken });

    reportBox(screen.getByTestId('object-page'), 390, 800);
    await tick();
    expect(get(sideColumnStore)).toEqual({ shown: before.shown + 1, taken: before.taken + 1 });

    await rendered.rerender({ ...props, sideOpen: false });
    await tick();
    expect(get(sideColumnStore)).toEqual({ shown: before.shown, taken: before.taken });
  });

  it('uses the layer token and no viewport unit on the phone', () => {
    const column = fs.readFileSync(path.resolve(__dirname, './SideColumn.svelte'), 'utf-8');
    const taken = /\.side-column--taken\s*\{([^}]*)\}/.exec(column)?.[1] ?? '';

    expect(taken).toContain('z-index: var(--layer-menu)');
    expect(taken).not.toContain('100vw');
    expect(taken).not.toContain('100vh');
    expect(taken).toContain('inset: 0');
    // `inset: 0` fills the screen only while the template's own width does not narrow it.
    expect(taken).toContain('inline-size: auto');
  });

  it('hides the chat on its own act and on Escape', async () => {
    const onHideSide = vi.fn();
    await renderSide(1440, true, onHideSide);

    await fireEvent.click(screen.getByRole('button', { name: 'Hide the chat' }));
    expect(onHideSide).toHaveBeenCalledOnce();

    await fireEvent.keyDown(screen.getByTestId('side-column'), { key: 'Escape' });
    expect(onHideSide).toHaveBeenCalledTimes(2);
  });

  it('draws no side column inside the engine', async () => {
    render(ObjectPageFixture, {
      props: { ...PROPS, sideBody: 'The chat', sideOpen: true, inColumn: true },
    });
    reportBox(screen.getByTestId('object-page'), 1440, 800);
    await tick();

    expect(screen.queryByTestId('side-column')).toBeNull();
  });

  it('draws no side column in a list column', async () => {
    render(ObjectPageFixture, {
      props: { ...PROPS, sideBody: 'The chat', sideOpen: true, compact: true },
    });
    reportBox(screen.getByTestId('object-page'), 1440, 800);
    await tick();

    expect(screen.queryByTestId('side-column')).toBeNull();
  });

  it('returns the focus to the control that opened a docked chat when it is hidden', async () => {
    const props = { ...PROPS, sideBody: 'The chat', sideOpen: true };
    const rendered = render(ObjectPageFixture, { props });
    reportBox(screen.getByTestId('object-page'), 1440, 800);
    await tick();
    const opener = screen.getByRole('button', { name: 'Open the decision' });
    opener.focus();

    await rendered.rerender({ ...props, sideOpen: false });
    await tick();

    expect(document.activeElement).toBe(opener);
  });

  it('keeps the focus in a docked chat the person is typing in when it takes the screen', async () => {
    const props = { ...PROPS, sideBody: 'The chat', sideOpen: true };
    render(ObjectPageFixture, { props });
    reportBox(screen.getByTestId('object-page'), 1440, 800);
    await tick();
    expect(screen.getByTestId('side-column')).not.toHaveClass('side-column--taken');
    const editor = screen.getByRole('textbox', { name: 'Side field' });
    editor.focus();

    reportBox(screen.getByTestId('object-page'), 390, 800);
    await tick();

    expect(screen.getByTestId('side-column')).toHaveClass('side-column--taken');
    expect(document.activeElement).toBe(editor);
  });

  it('returns the focus to the control that opened the chat', async () => {
    const props = { ...PROPS, sideBody: 'The chat', sideOpen: false };
    const rendered = render(ObjectPageFixture, { props });
    reportBox(screen.getByTestId('object-page'), 1440, 800);
    await tick();
    const opener = screen.getByRole('button', { name: 'Open the decision' });
    opener.focus();

    await rendered.rerender({ ...props, sideOpen: true });
    reportBox(screen.getByTestId('object-page'), 390, 800);
    await tick();
    expect(screen.getByTestId('side-column')).toHaveClass('side-column--taken');
    expect(document.activeElement).toHaveTextContent('Hide the chat');

    await rendered.rerender({ ...props, sideOpen: false });
    await tick();

    expect(document.activeElement).toBe(opener);
  });

  it('returns the focus to the object head where no control was remembered', async () => {
    const props = { ...PROPS, sideBody: 'The chat', sideOpen: false };
    const rendered = render(ObjectPageFixture, { props });
    reportBox(screen.getByTestId('object-page'), 1440, 800);
    await tick();
    (document.activeElement as HTMLElement | null)?.blur();

    await rendered.rerender({ ...props, sideOpen: true });
    reportBox(screen.getByTestId('object-page'), 390, 800);
    await tick();
    await rendered.rerender({ ...props, sideOpen: false });
    await tick();

    expect(document.activeElement).not.toBe(document.body);
    expect(document.activeElement).toHaveTextContent('Web: Four Page Templates');
  });

  it('never takes the focus from a docked chat that only stops taking the space', async () => {
    const props = { ...PROPS, sideBody: 'The chat', sideOpen: true };
    const rendered = render(ObjectPageFixture, { props });
    reportBox(screen.getByTestId('object-page'), 390, 800);
    await tick();
    expect(screen.getByTestId('side-column')).toHaveClass('side-column--taken');

    const editor = screen.getByRole('textbox', { name: 'Side field' });
    editor.focus();

    reportBox(screen.getByTestId('object-page'), 1440, 800);
    await tick();

    expect(screen.getByTestId('side-column')).not.toHaveClass('side-column--taken');
    expect(document.activeElement).toBe(editor);
    rendered.unmount();
  });
});
