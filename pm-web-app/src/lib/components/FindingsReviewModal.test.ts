import { describe, it, expect, vi, beforeEach } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import FindingsReviewModal from './FindingsReviewModal.svelte';
import { apiClient, type ReviewResource } from '../api/client';
import type { ChatResource } from '../chat/types';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { allowDictation } from '../test/voice';

describe('FindingsReviewModal component', () => {
  const review: ReviewResource = {
    review_id: 'R-0001',
    epic_id: 'relay-hardening',
    register: 'findings',
    decided: 2,
    total: 3,
    state: 'item',
    items: [
      {
        item_id: 'F-0004',
        register: 'findings',
        statement: 'Reconnect loses the last event',
        rules: ['a fix must hold for every transport'],
        origin: 'landing of relay-reconnect (#211)',
        trust: 'trusted',
        disposition: 'open',
        version: 'sha256:4',
        proposal: { kind: 'promote', rationale: 'it needs a change across two modules' },
      },
      {
        item_id: 'F-0005',
        register: 'findings',
        statement: 'The retry count is not bounded',
        rules: [],
        origin: 'review comment of #212',
        trust: 'untrusted',
        disposition: 'kept',
      },
    ],
  };

  it('shows the register, its progress, and every item', () => {
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', register: 'findings', review, open: true },
    });

    const dialog = screen.getByRole('dialog', { name: 'relay-hardening · findings review' });

    expect(dialog).toHaveTextContent('2 of 3 decided');
    expect(screen.getByTestId('review-progress')).toHaveTextContent('2 of 3 decided');
    expect(screen.getByTestId('review-open-count')).toHaveTextContent('1 open');
    expect(screen.getByTestId('review-item-F-0004')).toHaveTextContent(
      'Reconnect loses the last event',
    );
    expect(screen.getByTestId('review-item-F-0005')).toHaveTextContent('kept');
  });

  it('holds the focus inside the dialog and wraps its acts with Tab', async () => {
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', register: 'findings', review, open: true },
    });
    const dialog = screen.getByRole('dialog', { name: 'relay-hardening · findings review' });

    expect(dialog.contains(document.activeElement)).toBe(true);

    const focusables = dialog.querySelectorAll<HTMLElement>(
      'a[href], button:not([disabled]), textarea:not([disabled]), input:not([disabled]), select:not([disabled]), [tabindex]:not([tabindex="-1"])',
    );
    expect(focusables.length).toBeGreaterThan(1);
    const first = focusables[0];
    const last = focusables[focusables.length - 1];

    first.focus();
    expect(document.activeElement).toBe(first);

    // Shift-Tab from the first act wraps to the last: the press is the dialog's to handle.
    const shiftTab = new KeyboardEvent('keydown', {
      key: 'Tab',
      shiftKey: true,
      bubbles: true,
      cancelable: true,
    });
    first.dispatchEvent(shiftTab);
    expect(shiftTab.defaultPrevented).toBe(true);
    expect(document.activeElement).toBe(last);

    // Tab from the last act wraps back to the first.
    const tab = new KeyboardEvent('keydown', { key: 'Tab', bubbles: true, cancelable: true });
    last.dispatchEvent(tab);
    expect(tab.defaultPrevented).toBe(true);
    expect(document.activeElement).toBe(first);
  });

  it('draws every item and every act through the design vocabulary', () => {
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', register: 'findings', review, open: true },
    });

    // The rows are Buttons, and the disposition beside the item is the state label of the design.
    for (const id of ['F-0004', 'F-0005']) {
      const row = screen.getByTestId(`review-item-${id}`);

      expect(row.className).toContain('btn');
      expect(row.querySelector('.status-label')).not.toBeNull();
      expect(within(row).getByText(/open|kept/)).toBeInTheDocument();
    }
    // What still waits for the operator carries the attention tone.
    expect(
      screen.getByTestId('review-item-F-0004').querySelector('.status-label--attention'),
    ).not.toBeNull();
    // In a list the state takes the fixed slot, so the dots stand one under the other.
    expect(
      screen.getByTestId('review-item-F-0004').querySelector('.status-label--fixed'),
    ).not.toBeNull();
    expect(document.querySelectorAll('.btn--secondary').length).toBeGreaterThanOrEqual(5);
    // One primary act: Finish.
    const primaries = document.querySelectorAll('.btn--primary');
    expect(primaries).toHaveLength(1);
    expect(primaries[0]).toBe(screen.getByTestId('review-commit'));
  });

  it('opens on its first open item again after a parent closed it', async () => {
    // The parent closes the modal (as the epic's commit does) and the item it had selected is
    // decided by the time it reopens: the next open must be the one selected, not the old one.
    const both: ReviewResource = {
      ...review,
      items: [
        {
          item_id: 'F-0004',
          register: 'findings',
          statement: 'Reconnect loses the last event',
          rules: [],
          origin: 'landing of relay-reconnect (#211)',
          trust: 'trusted',
          disposition: 'open',
        },
        {
          item_id: 'F-0005',
          register: 'findings',
          statement: 'The retry count is not bounded',
          rules: [],
          origin: 'review comment of #212',
          trust: 'trusted',
          disposition: 'open',
        },
      ],
    };
    const decided: ReviewResource = {
      ...both,
      items: [{ ...both.items[0], disposition: 'kept' }, both.items[1]],
    };

    const { rerender } = render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review: both, open: true },
    });
    expect(screen.getByTestId('review-item-F-0004')).toHaveAttribute('aria-current', 'true');

    await rerender({ epicId: 'relay-hardening', review: decided, open: false });
    await rerender({ epicId: 'relay-hardening', review: decided, open: true });

    expect(screen.getByTestId('review-item-F-0005')).toHaveAttribute('aria-current', 'true');
    expect(screen.getByTestId('review-item-F-0004')).not.toHaveAttribute('aria-current');
  });

  it('opens on its first open item, never on a decided one', () => {
    // The first item is decided: the panel opens on F-0005, the first one still open.
    const decidedFirst: ReviewResource = {
      ...review,
      items: [
        {
          item_id: 'F-0003',
          register: 'findings',
          statement: 'The retry count is not bounded',
          rules: [],
          origin: 'review comment of #212',
          trust: 'trusted',
          disposition: 'kept',
        },
        {
          item_id: 'F-0004',
          register: 'findings',
          statement: 'Reconnect loses the last event',
          rules: [],
          origin: 'landing of relay-reconnect (#211)',
          trust: 'trusted',
          disposition: 'open',
        },
      ],
    };

    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review: decidedFirst, open: true },
    });

    expect(screen.getByTestId('review-statement')).toHaveTextContent(
      'Reconnect loses the last event',
    );
    expect(screen.getByTestId('review-item-F-0004')).toHaveAttribute('aria-current', 'true');
  });

  it('shows the item, its rules, origin, and proposal', async () => {
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review, open: true },
    });

    await fireEvent.click(screen.getByTestId('review-item-F-0004'));

    expect(screen.getByTestId('review-statement')).toHaveTextContent(
      'Reconnect loses the last event',
    );
    expect(screen.getByTestId('review-rules')).toHaveTextContent(
      'a fix must hold for every transport',
    );
    expect(screen.getByTestId('review-origin')).toHaveTextContent(
      'landing of relay-reconnect (#211)',
    );
    expect(screen.getByTestId('review-proposal')).toHaveTextContent(
      'promote to a plan · it needs a change across two modules',
    );
  });

  it('marks an item from outside the machine and shows its text only', async () => {
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review, open: true },
    });

    await fireEvent.click(screen.getByTestId('review-item-F-0005'));

    expect(screen.getByTestId('review-untrusted')).toHaveTextContent('untrusted');
    expect(screen.getByTestId('review-rules')).toHaveTextContent('no rules named');
  });

  it('draws the selected row of the register in the brand colours', () => {
    const content = fs.readFileSync(
      path.resolve(__dirname, './FindingsReviewModal.svelte'),
      'utf-8',
    );

    expect(content).toMatch(
      /\.review-modal__row :global\(\.btn\[aria-current='true'\]\)\s*\{[^}]*border-color:\s*var\(--color-brand\)/,
    );
  });

  it('keeps an item as a finding, or moves it to the watches with what makes it be checked again', async () => {
    const onKeep = vi.fn();
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review, open: true, onKeep },
    });

    await fireEvent.click(screen.getByTestId('review-item-F-0004'));
    await fireEvent.click(screen.getByTestId('review-keep'));
    await fireEvent.click(screen.getByTestId('review-move'));
    expect(onKeep.mock.calls).toEqual([['F-0004', 'finding']]);
    expect(screen.getByTestId('review-trigger')).toHaveTextContent('When is it checked again?');
    await fireEvent.click(screen.getByTestId('review-trigger-landing'));
    expect(screen.queryByTestId('review-trigger')).not.toBeInTheDocument();
    await fireEvent.click(screen.getByTestId('review-move'));
    await fireEvent.click(screen.getByTestId('review-trigger-base_advanced'));

    expect(onKeep.mock.calls.slice(1)).toEqual([
      ['F-0004', 'watch', 'landing'],
      ['F-0004', 'watch', 'base_advanced'],
    ]);
  });

  it('asks for no trigger where a watch stays one or moves to the findings', async () => {
    const onKeep = vi.fn();
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', register: 'watches', review, open: true, onKeep },
    });

    await fireEvent.click(screen.getByTestId('review-keep'));
    await fireEvent.click(screen.getByTestId('review-move'));

    expect(onKeep.mock.calls).toEqual([
      ['F-0004', 'watch'],
      ['F-0004', 'finding'],
    ]);
  });

  it('forgets the question for the trigger when another item is selected', async () => {
    render(FindingsReviewModal, { props: { epicId: 'relay-hardening', review, open: true } });
    await fireEvent.click(screen.getByTestId('review-move'));

    await fireEvent.click(screen.getByTestId('review-item-F-0005'));

    expect(screen.queryByTestId('review-trigger')).not.toBeInTheDocument();
  });

  it('drops an item only once the reason is given', async () => {
    const onDrop = vi.fn();
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review, open: true, onDrop },
    });

    await fireEvent.click(screen.getByTestId('review-item-F-0004'));
    expect(screen.getByTestId('review-drop')).toBeDisabled();
    await fireEvent.input(screen.getByTestId('review-drop-reason'), {
      target: { value: 'covered by another finding' },
    });
    await fireEvent.click(screen.getByTestId('review-drop'));

    expect(onDrop).toHaveBeenCalledWith('F-0004', 'covered by another finding');
  });

  it('asks the planning role to promote or edit an item', async () => {
    const onPromote = vi.fn();
    const onInstruct = vi.fn();
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review, open: true, onPromote, onInstruct },
    });

    await fireEvent.click(screen.getByTestId('review-item-F-0004'));
    await fireEvent.click(screen.getByTestId('review-promote'));
    expect(onPromote).toHaveBeenCalledWith('F-0004');

    await fireEvent.click(screen.getByTestId('review-edit'));
    await fireEvent.input(screen.getByTestId('review-instruction'), {
      target: { value: 'name the transport' },
    });
    await fireEvent.click(screen.getByTestId('review-instruct'));
    expect(onInstruct).toHaveBeenCalledWith('F-0004', 'name the transport');
  });

  it.each([
    ['an item', 'review-instruction', review],
    [
      'a drafted plan',
      'review-plan-instruction',
      {
        ...review,
        drafted_plan: {
          plan_id: 'relay-cursor-fix',
          objective: 'fix the cursor order',
          deliverables: [],
          surface: [],
          dependencies: [],
        },
      },
    ],
  ])(
    'takes a dictation into the instruction of %s, for its project',
    async (_what, field, shown) => {
      const { sentFrom } = allowDictation();
      const onInstruct = vi.fn();
      const onPromote = vi.fn();
      render(FindingsReviewModal, {
        props: {
          epicId: 'relay-hardening',
          onPromote,
          project: 'pm-relay',
          review: shown,
          open: true,
          onInstruct,
        },
      });
      await fireEvent.click(screen.getByTestId('review-item-F-0004'));
      const act = field === 'review-instruction' ? 'review-edit' : 'review-promote';
      await fireEvent.click(screen.getByTestId(act));
      onPromote.mockClear();

      expect(await sentFrom(await screen.findByTestId(field))).toMatchObject({
        project: 'pm-relay',
      });
      expect(onInstruct).not.toHaveBeenCalled();
      expect(onPromote).not.toHaveBeenCalled();
    },
  );

  it('drops a typed instruction when the review replaces the item it belonged to', async () => {
    const { rerender } = render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review, open: true },
    });

    await fireEvent.click(screen.getByTestId('review-item-F-0004'));
    await fireEvent.click(screen.getByTestId('review-edit'));
    await fireEvent.input(screen.getByTestId('review-instruction'), {
      target: { value: 'name the transport' },
    });

    // The review refreshes and the item the person was editing is no longer carried: the item that
    // takes the selection must not inherit the words typed for the other one.
    await rerender({
      epicId: 'relay-hardening',
      review: {
        ...review,
        items: [
          { ...review.items[1], item_id: 'F-0006', statement: 'A newer finding', disposition: 'open' },
          review.items[1],
        ],
      },
      open: true,
    });

    expect(screen.queryByTestId('review-instruction')).not.toBeInTheDocument();
    await fireEvent.click(screen.getByTestId('review-edit'));
    expect(screen.getByTestId('review-instruction')).toHaveValue('');
  });

  it('reads back an edit old against new', () => {
    render(FindingsReviewModal, {
      props: {
        epicId: 'relay-hardening',
        review: {
          ...review,
          read_back: {
            kind: 'statement',
            before: 'Reconnect loses the last event',
            after: 'Reconnect loses the last event on SSE',
          },
        },
        open: true,
      },
    });

    fireEvent.click(screen.getByTestId('review-item-F-0004'));

    expect(screen.getByTestId('review-read-back')).toHaveTextContent(
      'Reconnect loses the last event on SSE',
    );
    expect(screen.getByTestId('review-read-back-accept')).toBeInTheDocument();
    expect(screen.getByTestId('review-read-back-discard')).toBeInTheDocument();
  });

  /** The review with a plan drafted for its first item. */
  const drafted: ReviewResource = {
    ...review,
    drafted_plan: {
      plan_id: 'relay-cursor-fix',
      objective: 'fix the cursor order',
      deliverables: ['the cursor order'],
      surface: ['pm-relay/src'],
      dependencies: [],
    },
  };

  it('asks the planning role to draft the plan again only with the operator’s words', async () => {
    const onInstruct = vi.fn();
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review: drafted, open: true, onInstruct },
    });
    await fireEvent.click(screen.getByTestId('review-promote'));
    expect(await screen.findByTestId('review-drafted-plan')).toBeInTheDocument();

    // An empty redraft sends nothing: the act was disabled before the restyle and stays inert.
    await fireEvent.click(screen.getByTestId('review-plan-redraft'));
    expect(onInstruct).not.toHaveBeenCalled();

    await fireEvent.input(screen.getByTestId('review-plan-instruction'), {
      target: { value: 'name the transport' },
    });
    await fireEvent.click(screen.getByTestId('review-plan-redraft'));

    expect(onInstruct).toHaveBeenCalledWith('F-0004', 'name the transport');
  });

  it('shows a draft that waits without asking for a new one, and tells the runtime of the way back', async () => {
    const onPromote = vi.fn();
    const onBack = vi.fn();
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review: drafted, open: true, onPromote, onBack },
    });

    await fireEvent.click(screen.getByTestId('review-promote'));
    expect(screen.getByTestId('review-drafted-plan')).toHaveTextContent('relay-cursor-fix');
    await fireEvent.click(screen.getByTestId('review-plan-back'));

    expect(onPromote).not.toHaveBeenCalled();
    expect(onBack.mock.calls).toEqual([['F-0004']]);
    expect(screen.queryByTestId('review-drafted-plan')).not.toBeInTheDocument();
  });

  it('reads a change back at the item it was asked for only, and names it in each act', async () => {
    const onAcceptReadBack = vi.fn();
    const onDiscardReadBack = vi.fn();
    const twoOpen = { ...review, items: review.items.map((item) => ({ ...item, disposition: 'open' })) };
    const props = {
      epicId: 'relay-hardening',
      review: twoOpen as ReviewResource,
      open: true,
      onAcceptReadBack,
      onDiscardReadBack,
    };
    const { rerender } = render(FindingsReviewModal, { props });
    await fireEvent.click(screen.getByTestId('review-edit'));
    await fireEvent.input(screen.getByTestId('review-instruction'), {
      target: { value: 'name the transport' },
    });
    await fireEvent.click(screen.getByTestId('review-instruct'));
    await rerender({
      ...props,
      review: { ...twoOpen, read_back: { kind: 'statement', before: 'before', after: 'after' } },
    });

    await fireEvent.click(screen.getByTestId('review-item-F-0005'));
    expect(screen.queryByTestId('review-read-back')).not.toBeInTheDocument();
    await fireEvent.click(screen.getByTestId('review-item-F-0004'));
    await fireEvent.click(screen.getByTestId('review-read-back-accept'));
    await fireEvent.click(screen.getByTestId('review-read-back-discard'));

    expect(onAcceptReadBack.mock.calls).toEqual([['F-0004']]);
    expect(onDiscardReadBack.mock.calls).toEqual([['F-0004']]);
  });

  it('keeps a read-back at its item when the review is closed and opened again, and in its register', async () => {
    const twoOpen = {
      ...review,
      items: review.items.map((item) => ({ ...item, disposition: 'open' })),
      read_back: { kind: 'statement', before: 'before', after: 'after' },
    } as ReviewResource;
    const props = { epicId: 'relay-hardening', review: twoOpen, open: true };
    const { rerender } = render(FindingsReviewModal, { props });
    await fireEvent.click(screen.getByTestId('review-item-F-0005'));
    await fireEvent.click(screen.getByTestId('review-edit'));
    await fireEvent.input(screen.getByTestId('review-instruction'), {
      target: { value: 'name the transport' },
    });
    await fireEvent.click(screen.getByTestId('review-instruct'));

    await rerender({ ...props, open: false });
    await rerender(props);
    expect(screen.getByTestId('review-item-F-0004')).toHaveAttribute('aria-current', 'true');
    expect(screen.queryByTestId('review-read-back')).not.toBeInTheDocument();
    await fireEvent.click(screen.getByTestId('review-item-F-0005'));
    expect(screen.getByTestId('review-read-back')).toBeInTheDocument();

    await rerender({ ...props, open: false });
    await rerender({ ...props, register: 'watches' });
    expect(screen.getByTestId('review-item-F-0004')).toHaveAttribute('aria-current', 'true');
    expect(screen.getByTestId('review-read-back')).toBeInTheDocument();
  });

  it('leaves the draft and the read-back at their item where an act on another one is refused', async () => {
    const twoOpen = { ...drafted, items: review.items.map((item) => ({ ...item, disposition: 'open' })) };
    const props = {
      epicId: 'relay-hardening',
      review: twoOpen as ReviewResource,
      open: true,
      onPromote: vi.fn().mockResolvedValueOnce(true).mockResolvedValue(false),
      onInstruct: vi.fn().mockResolvedValue(false),
    };
    const { rerender } = render(FindingsReviewModal, {
      props: { ...props, review: { ...twoOpen, drafted_plan: null } as ReviewResource },
    });
    await fireEvent.click(screen.getByTestId('review-promote'));
    await rerender(props);
    expect(await screen.findByTestId('review-drafted-plan')).toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('review-item-F-0005'));
    await fireEvent.click(screen.getByTestId('review-promote'));
    expect(props.onPromote).toHaveBeenLastCalledWith('F-0005');
    await waitFor(() =>
      expect(screen.queryByTestId('review-drafted-plan')).not.toBeInTheDocument(),
    );
    await fireEvent.click(screen.getByTestId('review-edit'));
    await fireEvent.input(screen.getByTestId('review-instruction'), {
      target: { value: 'name the transport' },
    });
    await fireEvent.click(screen.getByTestId('review-instruct'));

    await fireEvent.click(screen.getByTestId('review-item-F-0004'));
    await fireEvent.click(screen.getByTestId('review-promote'));
    expect(screen.getByTestId('review-drafted-plan')).toBeInTheDocument();
    expect(props.onPromote).toHaveBeenCalledTimes(2);
  });

  it('takes no second answer to a read-back while the first is under way', async () => {
    render(FindingsReviewModal, {
      props: {
        epicId: 'relay-hardening',
        review: { ...review, read_back: { kind: 'statement', before: 'before', after: 'after' } },
        open: true,
        busy: true,
      },
    });

    for (const answer of ['accept', 'instruct', 'discard']) {
      expect(screen.getByTestId(`review-read-back-${answer}`)).toBeDisabled();
    }
  });

  it.each(['review-keep', 'review-drop', 'review-promote', 'review-edit', 'review-move'])(
    'takes back the question for the trigger at %s',
    async (act) => {
      render(FindingsReviewModal, { props: { epicId: 'relay-hardening', review, open: true } });
      await fireEvent.input(screen.getByTestId('review-drop-reason'), {
        target: { value: 'covered elsewhere' },
      });
      await fireEvent.click(screen.getByTestId('review-move'));
      expect(screen.getByTestId('review-trigger')).toBeInTheDocument();

      await fireEvent.click(screen.getByTestId(act));

      expect(screen.queryByTestId('review-trigger')).not.toBeInTheDocument();
    },
  );

  it('stages a drafted plan after a promotion', async () => {
    const onStagePlan = vi.fn();
    render(FindingsReviewModal, {
      props: {
        epicId: 'relay-hardening',
        review: {
          ...review,
          drafted_plan: {
            plan_id: 'relay-cursor-fix',
            objective: 'fix the cursor order',
            deliverables: ['the cursor order'],
            surface: ['pm-relay/src'],
            dependencies: [],
          },
        },
        open: true,
        onStagePlan,
      },
    });

    await fireEvent.click(screen.getByTestId('review-item-F-0004'));
    await fireEvent.click(screen.getByTestId('review-promote'));
    expect(await screen.findByTestId('review-drafted-plan')).toHaveTextContent('relay-cursor-fix');
    await fireEvent.click(screen.getByTestId('review-plan-stage'));

    expect(onStagePlan).toHaveBeenCalledWith('F-0004');
  });

  /** The review with one open item of each proposal, one of an unknown kind and one without. */
  function reviewOfEach(): ReviewResource {
    const kinds = ['keep', 'drop', 'move_to_watches', 'promote', 'merge', null];
    return {
      ...review,
      items: kinds.map((kind, index) => ({
        ...review.items[0],
        item_id: `F-000${index}`,
        statement: `statement ${index}`,
        proposal: kind === null ? null : { kind, rationale: `rationale ${index}` },
      })),
    };
  }

  it.each([
    [
      'en',
      [
        'F-0000 statement 0 keep · rationale 0',
        'F-0001 statement 1 drop · rationale 1',
        'F-0002 statement 2 move to the watches · stays open · rationale 2',
        'F-0003 statement 3 promote to a plan · stays open · rationale 3',
        'F-0004 statement 4 no proposal · stays open',
        'F-0005 statement 5 no proposal · stays open',
      ],
      'Take the proposal for these 2 items?',
    ],
    [
      'de',
      [
        'F-0000 statement 0 behalten · rationale 0',
        'F-0001 statement 1 verwerfen · rationale 1',
        'F-0002 statement 2 zu den Beobachtungen verschieben · bleibt offen · rationale 2',
        'F-0003 statement 3 zu einem Plan machen · bleibt offen · rationale 3',
        'F-0004 statement 4 kein Vorschlag · bleibt offen',
        'F-0005 statement 5 kein Vorschlag · bleibt offen',
      ],
      'Den Vorschlag für diese 2 Einträge übernehmen?',
    ],
  ] as Array<['en' | 'de', string[], string]>)(
    'lists each remaining item with its proposal before the one confirmation (%s)',
    async (locale, lines, question) => {
      currentLocale.set(locale);
      messagesStore.set(loadMessages(locale));
      try {
        render(FindingsReviewModal, {
          props: { epicId: 'relay-hardening', review: reviewOfEach(), open: true },
        });

        await fireEvent.click(screen.getByTestId('review-accept-remaining'));

        const confirm = screen.getByTestId('review-remaining-confirm');
        const rows = within(confirm).getAllByRole('listitem');
        expect(rows.map((row) => row.textContent?.replace(/\s+/g, ' ').trim())).toEqual(lines);
        expect(confirm).toHaveTextContent(question);
      } finally {
        currentLocale.set('en');
        messagesStore.set(loadMessages('en'));
      }
    },
  );

  it('asks nothing where the only proposal is a plan, and says that its draft is read first', async () => {
    render(FindingsReviewModal, { props: { epicId: 'relay-hardening', review, open: true } });

    await fireEvent.click(screen.getByTestId('review-accept-remaining'));

    expect(screen.getByTestId('review-remaining-confirm')).toHaveTextContent(
      '1 proposal needs a drafted plan or a trigger: its item stays open.',
    );
    expect(screen.queryByTestId('review-remaining-yes')).not.toBeInTheDocument();
  });

  it('offers the reason of a refused drop again when its item is selected again', async () => {
    const twoOpen = { ...review, items: review.items.map((item) => ({ ...item, disposition: 'open' })) };
    render(FindingsReviewModal, {
      props: {
        epicId: 'relay-hardening',
        review: twoOpen,
        open: true,
        onDrop: vi.fn().mockResolvedValue(false),
      },
    });
    await fireEvent.input(screen.getByTestId('review-drop-reason'), {
      target: { value: 'fixed with the last landing' },
    });
    await fireEvent.click(screen.getByTestId('review-drop'));

    await fireEvent.click(screen.getByTestId('review-item-F-0005'));
    expect(screen.getByTestId('review-drop-reason')).toHaveValue('');
    await fireEvent.click(screen.getByTestId('review-item-F-0004'));

    expect(screen.getByTestId('review-drop-reason')).toHaveValue('fixed with the last landing');
  });

  it('takes no confirmation of the remaining proposals while an act is under way', async () => {
    const keepable: ReviewResource = {
      ...review,
      items: [{ ...review.items[0], proposal: { kind: 'keep', rationale: 'it still holds' } }],
    };
    const onAcceptRemaining = vi.fn();
    const props = { epicId: 'relay-hardening', review: keepable, open: true, onAcceptRemaining };
    const { rerender } = render(FindingsReviewModal, { props });
    await fireEvent.click(screen.getByTestId('review-accept-remaining'));
    await rerender({ ...props, busy: true });

    expect(screen.getByTestId('review-remaining-yes')).toBeDisabled();
  });

  it('keeps the typed reason of a drop that was refused, and forgets it once the drop was taken', async () => {
    const onDrop = vi.fn().mockResolvedValueOnce(false).mockResolvedValueOnce(true);
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review, open: true, onDrop },
    });
    const field = screen.getByTestId('review-drop-reason');
    await fireEvent.input(field, { target: { value: 'fixed with the last landing' } });

    await fireEvent.click(screen.getByTestId('review-drop'));
    await waitFor(() => expect(onDrop).toHaveBeenCalledTimes(1));
    expect(field).toHaveValue('fixed with the last landing');

    await fireEvent.click(screen.getByTestId('review-drop'));
    await waitFor(() => expect(field).toHaveValue(''));
    expect(onDrop).toHaveBeenLastCalledWith('F-0004', 'fixed with the last landing');
  });

  it('confirms which remaining proposals are accepted and commits the review', async () => {
    const onAcceptRemaining = vi.fn();
    const onCommit = vi.fn();
    const one: ReviewResource = {
      ...review,
      items: [{ ...review.items[0], proposal: { kind: 'keep', rationale: 'still true' } }],
    };
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review: one, open: true, onAcceptRemaining, onCommit },
    });

    await fireEvent.click(screen.getByTestId('review-accept-remaining'));
    expect(screen.getByTestId('review-remaining-confirm')).toHaveTextContent(
      'Take the proposal for this item?',
    );
    await fireEvent.click(screen.getByTestId('review-remaining-yes'));
    expect(onAcceptRemaining).toHaveBeenCalled();

    await fireEvent.click(screen.getByTestId('review-commit'));
    expect(onCommit).toHaveBeenCalled();
  });

  it('renders nothing while it is closed', () => {
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review, open: false },
    });
    expect(screen.queryByTestId('review-modal')).not.toBeInTheDocument();
  });

  it('closes on Escape', async () => {
    const onClose = vi.fn();
    render(FindingsReviewModal, {
      props: { epicId: 'relay-hardening', review, open: true, onClose },
    });

    await fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' });

    expect(onClose).toHaveBeenCalledTimes(1);
  });

  describe('the chat of the review', () => {
    const ITEM_CHAT = '/api/v1/epics/relay-hardening/registers/findings/items/F-0004/chat';

    /** A chat as the runtime answers a read of one, about whatever the address names. */
    function chatAt(path: string, overrides: Partial<ChatResource> = {}): ChatResource {
      return {
        id: `chat:${path}`,
        subject: { kind: 'epic', id: path },
        role: { name: 'decompose', model: 'sonnet' },
        scope: path.includes('/items/') ? 'item' : 'register',
        state: 'chat.open',
        context: { knows: [], as_of: '2026-12-29T10:00:00Z' },
        proposal: null,
        turns: [],
        before: null,
        ...overrides,
      };
    }

    /** Answers every request with the chat of its address and lists the addresses that were read. */
    function answerChats(chatOf: (path: string) => ChatResource = chatAt): () => string[] {
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      const request = vi
        .spyOn(apiClient, 'request')
        .mockImplementation(async (_method, path) => chatOf(String(path).replace(/\/chat.*$/, '/chat')));
      return () => request.mock.calls.filter(([method]) => method === 'GET').map(([, path]) => path);
    }

    beforeEach(() => {
      localStorage.clear();
      vi.restoreAllMocks();
    });

    it('opens the chat about the item that is shown, at the address of the item', async () => {
      const read = answerChats();
      render(FindingsReviewModal, {
        props: { epicId: 'relay-hardening', register: 'findings', review, open: true },
      });

      await fireEvent.click(screen.getByTestId('review-chat'));

      await waitFor(() => expect(read()).toEqual([ITEM_CHAT]));
      const column = screen.getByTestId('side-column');
      expect(screen.getByRole('dialog')).toContainElement(column);
      expect(within(column).getByTestId('chat')).toHaveTextContent('F-0004');
      expect(apiClient.subscribePathEvents).toHaveBeenCalledWith(
        '/api/v1/epics/relay-hardening/events',
        expect.anything(),
        undefined,
        expect.anything(),
        expect.anything(),
      );
    });

    it('opens the chat about the whole register where no item is shown', async () => {
      const read = answerChats();
      render(FindingsReviewModal, {
        props: {
          epicId: 'relay-hardening',
          register: 'watches',
          review: { ...review, register: 'watches', items: [] },
          open: true,
        },
      });

      await fireEvent.click(screen.getByTestId('review-chat'));

      await waitFor(() =>
        expect(read()).toEqual(['/api/v1/epics/relay-hardening/registers/watches/chat']),
      );
      expect(within(screen.getByTestId('side-column')).getByTestId('chat')).toHaveTextContent(
        'the whole register',
      );
    });

    it('shows another chat for another item', async () => {
      const read = answerChats();
      render(FindingsReviewModal, {
        props: { epicId: 'relay-hardening', register: 'findings', review, open: true },
      });
      await fireEvent.click(screen.getByTestId('review-chat'));
      await waitFor(() => expect(read()).toEqual([ITEM_CHAT]));

      await fireEvent.click(screen.getByTestId('review-item-F-0005'));

      await waitFor(() =>
        expect(read()).toEqual([
          ITEM_CHAT,
          '/api/v1/epics/relay-hardening/registers/findings/items/F-0005/chat',
        ]),
      );
      const chat = within(screen.getByTestId('side-column')).getByTestId('chat');
      expect(chat).toHaveTextContent('F-0005');
      expect(chat).not.toHaveTextContent('F-0004');
    });

    it('hides the chat on Escape in the chat and leaves the review open', async () => {
      answerChats();
      const onClose = vi.fn();
      render(FindingsReviewModal, {
        props: { epicId: 'relay-hardening', register: 'findings', review, open: true, onClose },
      });
      const opener = screen.getByTestId('review-chat');
      await fireEvent.click(opener);
      const field = await within(screen.getByTestId('side-column')).findByRole('textbox');
      field.focus();

      await fireEvent.keyDown(field, { key: 'Escape' });

      await waitFor(() => expect(screen.queryByTestId('side-column')).not.toBeInTheDocument());
      expect(onClose).not.toHaveBeenCalled();
      expect(screen.getByRole('dialog')).toBeInTheDocument();
      await waitFor(() => expect(document.activeElement).toBe(opener));
    });

    it('closes the reference list on Escape first, and keeps the chat', async () => {
      answerChats();
      const onClose = vi.fn();
      render(FindingsReviewModal, {
        props: { epicId: 'relay-hardening', register: 'findings', review, open: true, onClose },
      });
      await fireEvent.click(screen.getByTestId('review-chat'));
      const column = await screen.findByTestId('side-column');
      const field = await within(column).findByRole('textbox');
      field.focus();
      await fireEvent.input(field, { target: { value: 'Compare #' } });
      expect(within(column).getByRole('listbox')).toBeInTheDocument();

      await fireEvent.keyDown(field, { key: 'Escape' });

      await waitFor(() => expect(within(column).queryByRole('listbox')).toBeNull());
      expect(screen.getByTestId('side-column')).toBeInTheDocument();
      expect(onClose).not.toHaveBeenCalled();

      // With no list open, Escape hides the chat as before.
      await fireEvent.keyDown(field, { key: 'Escape' });
      await waitFor(() => expect(screen.queryByTestId('side-column')).not.toBeInTheDocument());
      expect(onClose).not.toHaveBeenCalled();
    });

    it('closes the review on Escape outside the chat, the chat with it', async () => {
      answerChats();
      const onClose = vi.fn();
      render(FindingsReviewModal, {
        props: { epicId: 'relay-hardening', register: 'findings', review, open: true, onClose },
      });
      await fireEvent.click(screen.getByTestId('review-chat'));
      await screen.findByTestId('side-column');
      const row = screen.getByTestId('review-item-F-0004');
      row.focus();

      await fireEvent.keyDown(row, { key: 'Escape' });

      expect(onClose).toHaveBeenCalledTimes(1);
      await waitFor(() => expect(screen.queryByTestId('side-column')).not.toBeInTheDocument());
    });

    it('returns to the item with Hide the chat', async () => {
      answerChats();
      render(FindingsReviewModal, {
        props: { epicId: 'relay-hardening', register: 'findings', review, open: true },
      });
      await fireEvent.click(screen.getByTestId('review-chat'));
      const column = await screen.findByTestId('side-column');

      await fireEvent.click(within(column).getByRole('button', { name: 'Hide the chat' }));

      await waitFor(() => expect(screen.queryByTestId('side-column')).not.toBeInTheDocument());
      expect(screen.getByTestId('review-statement')).toBeVisible();
    });

    /**
     * Answers the item's chat with an open proposal, which the accept applies.
     *
     * @param kind the kind of the proposal
     */
    function answerWithProposal(kind: 'item' | 'draft'): void {
      const proposal = {
        turn_id: 'T-0002',
        reply_turn_id: 'T-0001',
        kind,
        summary: 'Watch it instead of fixing it now.',
        before: 'open',
        after: 'watch',
        state: 'open' as const,
      };
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) =>
        chatAt(ITEM_CHAT, {
          state: method === 'POST' ? 'chat.turn' : 'chat.read-back',
          turns: [
            {
              turn_id: 'T-0002',
              kind: 'proposal',
              author: 'decompose',
              status: 'complete',
              format: 'markdown',
              untrusted: false,
              text: proposal.summary,
              steps: [],
              refs: [],
              at: '2026-12-29T10:00:00Z',
            },
          ],
          proposal: {
            ...proposal,
            state: String(path).endsWith('/proposal/accept') ? 'applied' : 'open',
          },
        }),
      );
    }

    it('tells the review that an accepted proposal changed the item, and marks the item', async () => {
      answerWithProposal('item');
      const onChatApplied = vi.fn();
      render(FindingsReviewModal, {
        props: {
          epicId: 'relay-hardening',
          register: 'findings',
          review,
          open: true,
          onChatApplied,
        },
      });
      await fireEvent.click(screen.getByTestId('review-chat'));
      const column = await screen.findByTestId('side-column');
      expect(screen.queryByTestId('review-changed-F-0004')).not.toBeInTheDocument();

      await fireEvent.click(await within(column).findByRole('button', { name: 'Accept' }));

      await waitFor(() => expect(onChatApplied).toHaveBeenCalledTimes(1));
      expect(apiClient.request).toHaveBeenCalledWith('POST', `${ITEM_CHAT}/proposal/accept`, {
        turn_id: 'T-0002',
      });
      expect(screen.getByTestId('review-changed-F-0004')).toHaveTextContent(
        'changed in the chat',
      );
      expect(screen.queryByTestId('review-changed-F-0005')).not.toBeInTheDocument();
    });

    it('reads the review again but marks no item for a proposal that is not about the item', async () => {
      answerWithProposal('draft');
      const onChatApplied = vi.fn();
      render(FindingsReviewModal, {
        props: {
          epicId: 'relay-hardening',
          register: 'findings',
          review,
          open: true,
          onChatApplied,
        },
      });
      await fireEvent.click(screen.getByTestId('review-chat'));
      const column = await screen.findByTestId('side-column');

      await fireEvent.click(await within(column).findByRole('button', { name: 'Accept' }));

      await waitFor(() => expect(onChatApplied).toHaveBeenCalledTimes(1));
      expect(screen.queryByTestId('review-changed-F-0004')).not.toBeInTheDocument();
    });

    it('marks the item the accept was for when another item is shown before the answer', async () => {
      const proposal = {
        turn_id: 'T-0002',
        reply_turn_id: 'T-0001',
        kind: 'item' as const,
        summary: 'Watch it instead of fixing it now.',
        before: 'open',
        after: 'watch',
      };
      let answerAccept: (() => void) | null = null;
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      vi.spyOn(apiClient, 'request').mockImplementation((_method, path) => {
        const address = String(path);
        const about = address.includes('/items/F-0005/') ? 'F-0005' : 'F-0004';
        const chat = (state: 'open' | 'applied' | null) =>
          chatAt(`/api/v1/epics/relay-hardening/registers/findings/items/${about}/chat`, {
            id: `C-${about}`,
            state: state === 'open' ? 'chat.read-back' : 'chat.turn',
            turns:
              state === null
                ? []
                : [
                    {
                      turn_id: 'T-0002',
                      kind: 'proposal',
                      author: 'decompose',
                      status: 'complete',
                      format: 'markdown',
                      untrusted: false,
                      text: proposal.summary,
                      steps: [],
                      refs: [],
                      at: '2026-12-29T10:00:00Z',
                    },
                  ],
            proposal: state === null ? null : { ...proposal, state },
          });
        if (!address.endsWith('/proposal/accept')) {
          return Promise.resolve(chat(about === 'F-0004' ? 'open' : null)) as never;
        }
        return new Promise((resolve) => {
          answerAccept = () => resolve(chat('applied'));
        }) as never;
      });
      const onChatApplied = vi.fn();
      render(FindingsReviewModal, {
        props: { epicId: 'relay-hardening', register: 'findings', review, open: true, onChatApplied },
      });
      await fireEvent.click(screen.getByTestId('review-chat'));
      const column = await screen.findByTestId('side-column');
      await fireEvent.click(await within(column).findByRole('button', { name: 'Accept' }));
      await waitFor(() => expect(answerAccept).not.toBeNull());

      await fireEvent.click(screen.getByTestId('review-item-F-0005'));
      await waitFor(() =>
        expect(apiClient.request).toHaveBeenCalledWith(
          'GET',
          '/api/v1/epics/relay-hardening/registers/findings/items/F-0005/chat',
        ),
      );
      answerAccept!();

      await waitFor(() => expect(onChatApplied).toHaveBeenCalledTimes(1));
      expect(screen.getByTestId('review-changed-F-0004')).toBeInTheDocument();
      expect(screen.queryByTestId('review-changed-F-0005')).not.toBeInTheDocument();
    });

    it('holds one stream while items are worked through, and none after the review closed', async () => {
      let opened = 0;
      let closed = 0;
      vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation(() => {
        opened += 1;
        return () => {
          closed += 1;
        };
      });
      vi.spyOn(apiClient, 'request').mockImplementation(
        (_method, path) => Promise.resolve(chatAt(String(path))) as never,
      );
      const { rerender } = render(FindingsReviewModal, {
        props: { epicId: 'relay-hardening', register: 'findings', review, open: true },
      });
      const chatOf = (item: string) =>
        `/api/v1/epics/relay-hardening/registers/findings/items/${item}/chat`;
      await fireEvent.click(screen.getByTestId('review-chat'));
      const column = await screen.findByTestId('side-column');
      await within(column).findByTestId('chat');
      await waitFor(() => expect(opened).toBeGreaterThan(0));
      const perChat = opened;

      await fireEvent.click(screen.getByTestId('review-item-F-0005'));

      await waitFor(() =>
        expect(apiClient.request).toHaveBeenCalledWith('GET', chatOf('F-0005')),
      );
      await waitFor(() => expect(opened).toBe(2 * perChat));
      // The stream of the item shown before is closed: what is open is the shown chat's alone.
      expect(opened - closed).toBe(perChat);

      await rerender({ epicId: 'relay-hardening', register: 'findings', review, open: false });

      await waitFor(() => expect(opened - closed).toBe(0));
    });

    it('hides the chat, not the review, on Escape after Accept took the focused act away', async () => {
      answerWithProposal('item');
      const onClose = vi.fn();
      render(FindingsReviewModal, {
        props: { epicId: 'relay-hardening', register: 'findings', review, open: true, onClose },
      });
      await fireEvent.click(screen.getByTestId('review-chat'));
      const column = await screen.findByTestId('side-column');
      const accept = await within(column).findByRole('button', { name: 'Accept' });
      accept.focus();
      await fireEvent.click(accept);
      await within(column).findByTestId('proposal-folded');
      // The act is gone and the focus fell to the dialog itself, which is not the review's part.
      const dialog = screen.getByRole('dialog');
      dialog.focus();

      await fireEvent.keyDown(dialog, { key: 'Escape' });

      await waitFor(() => expect(screen.queryByTestId('side-column')).not.toBeInTheDocument());
      expect(onClose).not.toHaveBeenCalled();
      expect(screen.getByTestId('review-changed-F-0004')).toBeInTheDocument();
    });

    it('keeps Tab inside the chat while the chat takes the space of the dialog', async () => {
      answerChats();
      const width = vi.spyOn(HTMLElement.prototype, 'clientWidth', 'get').mockReturnValue(342);
      try {
        render(FindingsReviewModal, {
          props: { epicId: 'relay-hardening', register: 'findings', review, open: true },
        });
        await fireEvent.click(screen.getByTestId('review-chat'));
        const column = await screen.findByTestId('side-column');
        await waitFor(() => expect(column).toHaveClass('side-column--taken'));
        // The review's own acts are not drawn under the chat.
        expect(screen.queryByTestId('review-close')).not.toBeInTheDocument();
        const dialog = screen.getByRole('dialog');
        const stops = Array.from(
          dialog.querySelectorAll<HTMLElement>('button:not([disabled]), textarea, [href]'),
        ).filter((element) => element.closest('[hidden]') === null);
        const first = stops[0];
        const last = stops[stops.length - 1];
        expect(column).toContainElement(last);

        last.focus();
        await fireEvent.keyDown(last, { key: 'Tab' });
        expect(document.activeElement).toBe(first);
        expect(screen.getByTestId('review-object-column')).not.toContainElement(first);

        await fireEvent.keyDown(first, { key: 'Tab', shiftKey: true });
        expect(document.activeElement).toBe(last);
      } finally {
        width.mockRestore();
      }
    });

    it('lets the chat take the space of the dialog where both do not fit', async () => {
      answerChats();
      const width = vi.spyOn(HTMLElement.prototype, 'clientWidth', 'get').mockReturnValue(342);
      try {
        render(FindingsReviewModal, {
          props: { epicId: 'relay-hardening', register: 'findings', review, open: true },
        });
        await fireEvent.click(screen.getByTestId('review-chat'));

        const column = await screen.findByTestId('side-column');
        await waitFor(() => expect(column).toHaveClass('side-column--taken'));
        expect(screen.getByTestId('review-object-column')).not.toBeVisible();

        await fireEvent.click(within(column).getByRole('button', { name: 'Hide the chat' }));

        await waitFor(() => expect(screen.getByTestId('review-object-column')).toBeVisible());
      } finally {
        width.mockRestore();
      }
    });
  });

  it('stacks its body columns from a container query instead of a viewport breakpoint', async () => {
    const { blockOf, ruleOf, stylesheetOf } = await import('../test/stylesheet');
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'FindingsReviewModal.svelte'));

    expect(stylesheet).not.toMatch(/@media\s*\([^)]*768px/);
    expect(ruleOf(stylesheet, '.review-modal__host')).toMatch(/container-type:\s*inline-size\s*;/);

    const narrow = blockOf(stylesheet, '@container (max-width: 30rem)');
    expect(ruleOf(narrow, '.review-modal__body')).toMatch(/grid-template-columns:\s*1fr\s*;/);
    expect(
      ruleOf(
        narrow,
        `.review-modal__items,
    .review-modal__detail`,
      ),
    ).toMatch(/max-block-size:\s*none\s*;/);
  });
});
