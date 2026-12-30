import { describe, it, expect, vi, beforeEach } from 'vitest';
import path from 'node:path';
import { get } from 'svelte/store';
import { render, screen, fireEvent, waitFor } from '@testing-library/svelte';
import { loadMessages } from '../../test/catalogue-fixture';
import { ruleOf, styleOf } from '../../test/templateStyle';
import FilterInput from '../components/FilterInput.svelte';
import { registerShortcut, shortcutsStore } from '../components/shortcuts';
import { tick } from 'svelte';
import CommandPalette from './CommandPalette.svelte';
import { apiClient } from '../api/client';
import { runtimeStore } from '../stores/runtime';
import {
  commandPaletteOpen,
  searchIndexStore,
  type FindMatch,
  type SearchIndexState,
} from '../stores/searchIndex';

/**
 * The command palette's listbox (UX-P-02, UC-PLN-8).
 *
 * The panel is one combobox over one listbox: the listbox holds options and groups of options and
 * nothing else, the empty text and the failed-read `Retry` sit beside it, a group is named once by
 * its heading, `aria-expanded` follows the rows, `aria-activedescendant` never names an id that is
 * not in the document, and the selected option is brought into view when the selection moves.
 */

const PROJECT_MATCH: FindMatch = {
  kind: 'project',
  id: 'pm-mcp-core',
  title: 'pm-mcp-core',
  project: { id: 'pm-mcp-core', title: 'pm-mcp-core' },
  epic: null,
  plan: null,
  ended: false,
  outcome: null,
};

const EPIC_MATCH: FindMatch = {
  kind: 'epic',
  id: 'relay-hardening',
  title: 'Relay Hardening',
  project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients' },
  epic: null,
  plan: null,
  ended: false,
  outcome: null,
};

const PLAN_MATCH: FindMatch = {
  kind: 'plan',
  id: 'fix-relay',
  title: 'Fix Relay Transport',
  project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients' },
  epic: { id: 'relay-hardening', title: 'Relay Hardening' },
  plan: null,
  ended: true,
  outcome: 'done',
};

/** The mark of the project the matches below belong to. */
const CL_MARK = { letters: 'CL', colour: 'indigo' };

/**
 * Opens the panel in one state.
 *
 * @param state the search index state the palette draws
 */
function openPalette(state: SearchIndexState): void {
  searchIndexStore.set(state);
  commandPaletteOpen.set(true);
}

/** @param box the listbox @returns its element children, in document order */
function childrenOf(box: HTMLElement): HTMLElement[] {
  return Array.from(box.children) as HTMLElement[];
}

/**
 * Asserts that every child of the listbox is an option or a group of options, and that neither the
 * children nor their descendants carry focusable or editable content.
 *
 * @param box the listbox
 */
function expectOptionsAndGroupsOnly(box: HTMLElement): void {
  const focusable =
    'button, a[href], input, select, textarea, iframe, object, summary, [contenteditable]:not([contenteditable="false"]), [tabindex]:not([tabindex="-1"])';
  for (const child of childrenOf(box)) {
    const role = child.getAttribute('role');
    expect(['option', 'group']).toContain(role);
    if (role === 'group') {
      expect(child.querySelectorAll('[role="option"]').length).toBeGreaterThan(0);
      for (const heading of Array.from(child.querySelectorAll('h1, h2, h3, h4, h5, h6'))) {
        expect(heading).toHaveAttribute('role', 'presentation');
      }
    }
    expect(child.matches(focusable)).toBe(false);
    for (const element of Array.from(child.querySelectorAll('*'))) {
      const optionAncestor = element.parentElement?.closest('[role="option"]') ?? null;
      const insideOption = optionAncestor !== null;
      const elementRole = element.getAttribute('role');
      if (!insideOption) {
        if (elementRole === null) {
          expect(['DIV', 'SPAN']).toContain(element.tagName);
        } else {
          expect(['presentation', 'option']).toContain(elementRole);
        }
      }
      expect(element.matches(focusable)).toBe(false);
    }
  }
}

describe('the command palette listbox', () => {
  beforeEach(() => {
    commandPaletteOpen.set(false);
    searchIndexStore.set({ text: '', matches: [], status: 'idle' });
  });

  it('holds nothing but options and groups of options while the field is empty', () => {
    openPalette({ text: '', matches: [], status: 'idle' });

    render(CommandPalette);

    const box = screen.getByRole('listbox');
    expect(childrenOf(box)).toEqual([]);
    expect(screen.getByTestId('command-palette-field')).toHaveAttribute('aria-expanded', 'false');
    expect(screen.queryByTestId('command-palette-empty')).not.toBeInTheDocument();
    expect(screen.queryByTestId('command-palette-retry')).not.toBeInTheDocument();
  });

  it('holds nothing but options and groups of options when matches arrive', () => {
    openPalette({
      text: 'rel',
      matches: [PROJECT_MATCH, EPIC_MATCH, PLAN_MATCH],
      status: 'done',
    });

    render(CommandPalette);

    const box = screen.getByRole('listbox');
    expect(childrenOf(box).length).toBeGreaterThan(0);
    expectOptionsAndGroupsOnly(box);
    expect(screen.getByTestId('command-palette-field')).toHaveAttribute('aria-expanded', 'true');
  });

  it('rejects a focusable element inside an option, so an embedded frame or disclosure cannot take the keyboard into the listbox', () => {
    // The palette itself never renders these; the case exists so the assertion above keeps
    // catching one if a future match renders richer content inside an option.
    for (const tag of ['iframe', 'object', 'summary']) {
      const box = document.createElement('div');
      box.setAttribute('role', 'listbox');
      const option = document.createElement('div');
      option.setAttribute('role', 'option');
      option.appendChild(document.createElement(tag));
      box.appendChild(option);

      expect(() => expectOptionsAndGroupsOnly(box)).toThrow();
    }
  });

  it('names a group once, through the heading its aria-labelledby points at', () => {
    openPalette({
      text: 'rel',
      matches: [PROJECT_MATCH, EPIC_MATCH, PLAN_MATCH],
      status: 'done',
    });

    render(CommandPalette);

    const groups = Array.from(
      screen.getByRole('listbox').querySelectorAll('[role="group"]'),
    ) as HTMLElement[];
    expect(groups.length).toBeGreaterThan(0);
    for (const group of groups) {
      const labelledBy = group.getAttribute('aria-labelledby');
      expect(labelledBy).toBeTruthy();
      expect(group).not.toHaveAttribute('aria-label');
      const heading = labelledBy ? document.getElementById(labelledBy) : null;
      expect(heading).not.toBeNull();
      expect(heading?.textContent?.trim().length).toBeGreaterThan(0);
    }
  });

  it('lists one entry per object, each with its KindMark', () => {
    const duplicateEpic = { ...EPIC_MATCH, title: 'Relay Hardening (again)' };
    openPalette({
      text: 'rel',
      matches: [PROJECT_MATCH, EPIC_MATCH, duplicateEpic, PLAN_MATCH],
      status: 'done',
    });

    render(CommandPalette);

    const options = Array.from(
      screen.getByRole('listbox').querySelectorAll('[data-testid="command-palette-match"]'),
    ) as HTMLElement[];
    expect(options).toHaveLength(3);
    const epicOptions = options.filter((option) => option.getAttribute('data-kind') === 'epic');
    expect(epicOptions).toHaveLength(1);
    for (const option of options) {
      const mark = option.querySelector('.kind-mark');
      expect(mark).not.toBeNull();
      expect(mark?.getAttribute('data-kind')).toBe(option.getAttribute('data-kind'));
    }
  });

  it('lists the decisions of two plans that share an id, and opens the chosen one', async () => {
    const decision = { ...PLAN_MATCH, kind: 'decision' as const, id: 'Q-001' };
    openPalette({
      text: 'which',
      matches: [
        { ...decision, title: 'Which store?', plan: { id: 'fix-relay', title: 'Fix Relay' } },
        { ...decision, title: 'Which port?', plan: { id: 'storage-v2', title: 'Storage' } },
      ],
      status: 'done',
    });
    render(CommandPalette);
    expect(screen.getAllByTestId('command-palette-match')).toHaveLength(2);

    await fireEvent.click(screen.getByText('Which port?'));

    expect(window.location.pathname).toBe('/decisions/storage-v2%2FQ-001');
  });

  it.each([
    ['an epic', { epic: { id: 'relay-hardening', title: 'Relay' } }, 'relay-hardening%2FQ-001'],
    ['a setup', { project: { id: 'pm-mcp-clients', title: null } }, 'pm-mcp-clients%2FQ-001'],
    ['the machine', {}, 'machine%2FQ-001'],
  ])('opens a decision of %s by the scope its match names', async (_name, scope, address) => {
    const decision = { ...PLAN_MATCH, kind: 'decision' as const, id: 'Q-001' };
    openPalette({
      text: 'which',
      matches: [
        { ...decision, title: 'Which cut?', project: null, epic: null, plan: null, ...scope },
      ],
      status: 'done',
    });
    render(CommandPalette);

    await fireEvent.click(screen.getByText('Which cut?'));

    expect(window.location.pathname).toBe(`/decisions/${address}`);
  });

  describe('the groups, the places and the lines of the matches', () => {
    const style = styleOf(path.resolve(__dirname, './CommandPalette.svelte'));
    const ENDED_EPIC: FindMatch = {
      ...EPIC_MATCH,
      id: 'relay-docs',
      title: 'Relay Docs',
      ended: true,
      outcome: 'abandoned',
    };

    /** @returns the visible headings of the groups, in the order drawn */
    function headings(): string[] {
      return Array.from(screen.getByRole('listbox').querySelectorAll('h3'))
        .filter((heading) => !heading.classList.contains('sr-only'))
        .map((heading) => heading.textContent?.trim() ?? '');
    }

    /** @param title a match's title @returns its option */
    function optionTitled(title: string): HTMLElement {
      return screen.getByText(title).closest('[role="option"]') as HTMLElement;
    }

    it('heads each kind once and the ended matches of every kind "ended" (WR2-051)', () => {
      openPalette({
        text: 'rel',
        matches: [
          EPIC_MATCH,
          { ...PLAN_MATCH, ended: false, outcome: null },
          ENDED_EPIC,
          PLAN_MATCH,
        ],
        status: 'done',
      });

      render(CommandPalette);

      expect(headings()).toEqual(['epic', 'plan', 'ended']);
      expect(screen.getByRole('listbox').querySelectorAll('h3')).toHaveLength(3);
      expectOptionsAndGroupsOnly(screen.getByRole('listbox'));
    });

    it('shows the kind of an ended match in words, because its heading no longer says it (WR2-051)', () => {
      openPalette({ text: 'rel', matches: [EPIC_MATCH, ENDED_EPIC, PLAN_MATCH], status: 'done' });

      render(CommandPalette);

      const running = optionTitled('Relay Hardening').querySelector('.kind-mark__word');
      const endedEpic = optionTitled('Relay Docs').querySelector('.kind-mark__word');
      const endedPlan = optionTitled('Fix Relay Transport').querySelector('.kind-mark__word');
      expect(running).toHaveClass('sr-only');
      expect(endedEpic).toHaveTextContent('epic');
      expect(endedEpic).not.toHaveClass('sr-only');
      expect(endedPlan).toHaveTextContent('plan');
      expect(endedPlan).not.toHaveClass('sr-only');
      // The heading says "ended"; the row adds the outcome and does not repeat the word.
      expect(
        optionTitled('Relay Docs')
          .querySelector('.command-palette__match-ended')
          ?.textContent?.trim(),
      ).toBe('abandoned');
    });

    it.each([
      ['an epic', { kind: 'epic' as const, project: { id: 'pm-mcp-clients' } }, 'pm-mcp-clients'],
      [
        'a decision',
        { kind: 'decision' as const, project: { id: 'pm-mcp-clients' }, plan: { id: 'fix-relay' } },
        'pm-mcp-clients › fix-relay',
      ],
      [
        'a report',
        {
          kind: 'report' as const,
          project: { id: 'pm-mcp-clients', title: 'PM MCP Clients' },
          epic: { id: 'relay-hardening', title: null },
        },
        'PM MCP Clients › relay-hardening',
      ],
    ])(
      'shows the place of %s, by its id where the runtime serves no title (WR2-051)',
      (_name, served, place) => {
        const match: FindMatch = {
          ...EPIC_MATCH,
          id: 'M-1',
          title: 'The match',
          epic: null,
          plan: null,
          ...served,
        };
        openPalette({ text: 'match', matches: [match], status: 'done' });

        render(CommandPalette);

        expect(
          optionTitled('The match').querySelector('.command-palette__match-location'),
        ).toHaveTextContent(place);
      },
    );

    it('shows at the edge of the list that it goes on, without an element in the listbox (WR2-051)', () => {
      expect(ruleOf(style, '.command-palette__results')).toContain('container-type: scroll-state');
      expect(ruleOf(style, '.command-palette__results::after')).toContain('inset-block-end: 0');
      expect(style).toContain('position: sticky');
      expect(style).toContain('@container scroll-state(scrollable: block-end)');
      expect(style).toContain(
        '@supports (not (container-type: scroll-state)) and (animation-timeline: scroll())',
      );
    });

    it('keeps tile, icon and title on one line and lets a long title wrap beside its icon (WR2-300)', () => {
      openPalette({
        text: 'rel',
        matches: [
          {
            ...PLAN_MATCH,
            project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients', mark: CL_MARK },
          },
        ],
        status: 'done',
      });

      render(CommandPalette);

      const option = optionTitled('Fix Relay Transport');
      const [marks, text] = Array.from(option.children) as HTMLElement[];
      expect(option.children).toHaveLength(2);
      expect(marks).toHaveClass('command-palette__match-marks');
      expect(marks?.querySelector('.identity-mark')).not.toBeNull();
      expect(marks?.querySelector('.kind-mark')).not.toBeNull();
      expect(text).toHaveClass('command-palette__match-text');
      expect(text).toHaveTextContent('Fix Relay Transport');
      expect(text?.querySelector('.command-palette__match-location')).not.toBeNull();

      const row = ruleOf(style, '.command-palette__row');
      expect(row).not.toContain('flex-wrap');
      expect(row).toContain('align-items: flex-start');
      expect(ruleOf(style, '.command-palette__match-marks')).toContain('flex: 0 0 auto');
      expect(ruleOf(style, '.command-palette__match-marks')).toContain('min-block-size: 1lh');
      expect(ruleOf(style, '.command-palette__match-text')).toContain('min-inline-size: 0');
    });

    it('leads a decision with the tile of its project, before the diamond (WR2-301)', () => {
      openPalette({
        text: 'waiver',
        matches: [
          {
            ...EPIC_MATCH,
            kind: 'decision',
            id: 'WR-2',
            title: 'fix-relay asks for a waiver',
            project: { id: 'pm-mcp-clients', mark: CL_MARK },
            plan: { id: 'fix-relay' },
          },
        ],
        status: 'done',
      });

      render(CommandPalette);

      const option = optionTitled('fix-relay asks for a waiver');
      const tile = option.querySelector('.identity-mark') as HTMLElement;
      const diamond = option.querySelector('.kind-mark[data-kind="decision"]') as HTMLElement;
      expect(tile).toHaveAttribute('aria-label', 'CL');
      expect(tile.compareDocumentPosition(diamond) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    });
  });

  it('says that the search did not work, before the act that tries it again (WR2-061)', () => {
    openPalette({ text: 'relay', matches: [], status: 'failed' });

    render(CommandPalette);

    const said = screen.getByText('The search did not work.');
    const retry = screen.getByTestId('command-palette-retry');
    expect(screen.getByRole('listbox').contains(said)).toBe(false);
    expect(said.compareDocumentPosition(retry) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(said.closest('[role="alert"]')).not.toBeNull();
  });

  it('lists / once in the help: the filter of a view that has one, the search elsewhere (WR2-052)', async () => {
    render(CommandPalette);
    const slash = (): string[] =>
      get(shortcutsStore)
        .filter((binding) => binding.keys === '/' && (!binding.when || binding.when()))
        .map((binding) => `${binding.scope}:${binding.labelKey}`);

    expect(slash()).toEqual(['global:shortcuts.action.find_or_filter']);

    const filter = render(FilterInput, { label: 'Filter plans', onchange: vi.fn() });
    await tick();

    expect(slash()).toEqual(['lens:shortcuts.action.find_or_filter']);

    filter.unmount();
    await tick();

    expect(slash()).toEqual(['global:shortcuts.action.find_or_filter']);
  });

  it.each([
    ['en', 'Filter the list, or search where there is none', 'Open the search'],
    ['de', 'Filtere die Liste oder suche, wo es keine gibt', 'Öffne die Suche'],
  ] as const)(
    'names / and the search in the app’s own words in %s (WR2-052)',
    (locale, slash, search) => {
      const messages = loadMessages(locale);

      expect(messages['shortcuts.action.find_or_filter']).toBe(slash);
      expect(messages['shortcuts.action.palette']).toBe(search);
      expect(messages['shortcuts.action.filter']).toBeUndefined();
    },
  );

  describe('the identity marks of the matches', () => {
    const CR = { letters: 'CR', colour: 'ocean' };
    const CL = { letters: 'CL', colour: 'indigo' };
    const RH = { letters: 'RH', colour: 'tone:1' };

    /** @param kind a kind of match @returns the option of the one match of that kind */
    function optionOf(kind: string): HTMLElement {
      return screen
        .getByRole('listbox')
        .querySelector(`[data-testid="command-palette-match"][data-kind="${kind}"]`) as HTMLElement;
    }

    it('draws the mark of a project and of an epic in place of the kind icon, and keeps the kind’s word', () => {
      openPalette({
        text: 'rel',
        matches: [
          { ...PROJECT_MATCH, project: { id: 'pm-mcp-core', title: 'pm-mcp-core', mark: CR } },
          {
            ...EPIC_MATCH,
            project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients', mark: CL },
            epic: { id: 'relay-hardening', title: 'Relay Hardening', mark: RH },
          },
        ],
        status: 'done',
      });

      render(CommandPalette);

      const project = optionOf('project');
      expect(project.querySelector('.identity-mark')).toHaveAttribute('title', 'CR');
      expect(project.querySelector('.kind-mark')).toBeNull();
      // Kinds mix in the matches: the word stays with the mark, hidden as it was beside the icon.
      expect(project.querySelector('.subject-mark')).toHaveTextContent('project');
      const epic = optionOf('epic');
      expect(epic.querySelector('.epic-mark')).toHaveAttribute('title', 'RH');
      expect(epic.querySelector('.kind-mark')).toBeNull();
      expect(epic.querySelector('.subject-mark')).toHaveTextContent('epic');
      expectOptionsAndGroupsOnly(screen.getByRole('listbox'));
    });

    it('puts the project’s mark first in a match of a plan, named by its letters, before the plan’s icon', () => {
      openPalette({
        text: 'rel',
        matches: [
          { ...PLAN_MATCH, project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients', mark: CL } },
        ],
        status: 'done',
      });

      render(CommandPalette);

      const plan = optionOf('plan');
      const mark = plan.querySelector('.identity-mark') as HTMLElement;
      expect(mark).toHaveAttribute('aria-label', 'CL');
      expect(plan.firstElementChild?.contains(mark)).toBe(true);
      const icon = plan.querySelector('.kind-mark') as HTMLElement;
      expect(icon).toHaveAttribute('data-kind', 'plan');
      expect(mark.compareDocumentPosition(icon) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    });

    it('reads the text of the open palette again when a mark changed, and draws the new mark', async () => {
      openPalette({
        text: 'rel',
        matches: [
          { ...PLAN_MATCH, project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients', mark: CL } },
        ],
        status: 'done',
      });
      const find = vi.spyOn(apiClient, 'findWork').mockResolvedValue({
        matches: [
          {
            ...PLAN_MATCH,
            project: {
              id: 'pm-mcp-clients',
              title: 'pm-mcp-clients',
              mark: { letters: 'C2', colour: 'rust' },
            },
          },
        ],
      } as never);
      render(CommandPalette);
      expect(optionOf('plan').querySelector('.identity-mark')).toHaveAttribute('aria-label', 'CL');

      runtimeStore.update((s) => ({ ...s, identityMarkChanges: (s.identityMarkChanges ?? 0) + 1 }));

      await waitFor(() =>
        expect(optionOf('plan').querySelector('.identity-mark')).toHaveAttribute(
          'aria-label',
          'C2',
        ),
      );
      expect(find).toHaveBeenCalledTimes(1);
      expect(find.mock.calls[0][0]).toBe('rel');
    });

    it('keeps the rows and the selected one while a changed mark reads the text again, and when that read fails', async () => {
      openPalette({
        text: 'rel',
        matches: [PROJECT_MATCH, EPIC_MATCH, PLAN_MATCH],
        status: 'done',
      });
      let answer: (page: { matches: unknown[] }) => void = () => {};
      const find = vi
        .spyOn(apiClient, 'findWork')
        .mockImplementationOnce(
          () =>
            new Promise((resolve) => {
              answer = resolve as typeof answer;
            }),
        )
        .mockRejectedValue(new Error('offline'));
      render(CommandPalette);
      const field = screen.getByTestId('command-palette-field');
      await fireEvent.keyDown(field, { key: 'ArrowDown' });
      await waitFor(() => expect(optionOf('epic')).toHaveAttribute('aria-selected', 'true'));

      runtimeStore.update((s) => ({ ...s, identityMarkChanges: (s.identityMarkChanges ?? 0) + 1 }));
      await waitFor(() => expect(find).toHaveBeenCalledTimes(1));

      // The read is on its way: the rows of the last answer stand, with the row that was selected.
      expect(screen.getAllByTestId('command-palette-match')).toHaveLength(3);
      expect(optionOf('epic')).toHaveAttribute('aria-selected', 'true');
      answer({ matches: [PROJECT_MATCH, EPIC_MATCH, PLAN_MATCH] });
      await find.mock.results[0]?.value;
      await tick();
      expect(optionOf('epic')).toHaveAttribute('aria-selected', 'true');

      // A read again that fails leaves the rows: nothing the operator typed changed.
      runtimeStore.update((s) => ({ ...s, identityMarkChanges: (s.identityMarkChanges ?? 0) + 1 }));
      await waitFor(() => expect(find).toHaveBeenCalledTimes(2));
      await find.mock.results[1]?.value.catch(() => undefined);
      await tick();
      expect(screen.getAllByTestId('command-palette-match')).toHaveLength(3);
      expect(optionOf('epic')).toHaveAttribute('aria-selected', 'true');
      expect(document.querySelector('.command-palette__failed')).toBeNull();
    });

    it('draws the kind icon, and no mark, for matches whose records carry none', () => {
      openPalette({
        text: 'rel',
        matches: [PROJECT_MATCH, EPIC_MATCH, PLAN_MATCH],
        status: 'done',
      });

      render(CommandPalette);

      expect(screen.getByRole('listbox').querySelector('.identity-mark, .epic-mark')).toBeNull();
      for (const kind of ['project', 'epic', 'plan']) {
        expect(optionOf(kind).querySelector('.kind-mark')).toHaveAttribute('data-kind', kind);
      }
    });
  });

  it('keeps the empty text outside the listbox when nothing matches', () => {
    openPalette({ text: 'relayy', matches: [], status: 'done' });

    render(CommandPalette);

    const box = screen.getByRole('listbox');
    const empty = screen.getByTestId('command-palette-empty');
    expect(box.contains(empty)).toBe(false);
    expect(empty).toHaveTextContent('Nothing matches');
    expect(childrenOf(box)).toEqual([]);
    expect(screen.getByTestId('command-palette-field')).toHaveAttribute('aria-expanded', 'false');
  });

  it('keeps Retry outside the listbox after a failed read and sends the query again', async () => {
    const findWork = vi.spyOn(apiClient, 'findWork').mockRejectedValue(new Error('unavailable'));
    openPalette({ text: 'relay', matches: [], status: 'failed' });

    render(CommandPalette);

    const box = screen.getByRole('listbox');
    const field = screen.getByTestId('command-palette-field') as HTMLInputElement;
    expect(box.contains(screen.getByTestId('command-palette-retry'))).toBe(false);

    // The field holds the failed text; the read fails again, and Retry sends the same query.
    await fireEvent.input(field, { target: { value: 'relay' } });
    await waitFor(() => expect(findWork).toHaveBeenCalledTimes(1));

    const retry = await screen.findByTestId('command-palette-retry');
    expect(box.contains(retry)).toBe(false);
    expect(retry.tagName).toBe('BUTTON');
    expect(retry).not.toHaveAttribute('tabindex');
    expect(field).toHaveAttribute('aria-expanded', 'false');

    await fireEvent.click(retry);
    await waitFor(() => expect(findWork).toHaveBeenCalledTimes(2));
    expect(findWork).toHaveBeenLastCalledWith('relay', expect.anything());
  });

  it('names an option that is in the document after the answer changes', async () => {
    openPalette({
      text: 'rel',
      matches: [PROJECT_MATCH, EPIC_MATCH, PLAN_MATCH],
      status: 'done',
    });

    render(CommandPalette);

    const field = screen.getByTestId('command-palette-field');
    const first = field.getAttribute('aria-activedescendant');
    expect(first).toBeTruthy();
    expect(document.getElementById(first ?? '')?.getAttribute('role')).toBe('option');
    const ids = Array.from(
      screen.getByRole('listbox').querySelectorAll('[role="option"]'),
      (option) => option.id,
    );
    expect(ids.length).toBeGreaterThan(1);
    expect(new Set(ids).size).toBe(ids.length);

    searchIndexStore.set({ text: 'fix', matches: [PLAN_MATCH], status: 'done' });

    await waitFor(() => {
      const changed = field.getAttribute('aria-activedescendant');
      expect(changed).toBeTruthy();
      const option = document.getElementById(changed ?? '');
      expect(option?.getAttribute('role')).toBe('option');
      expect(option?.textContent).toContain('Fix Relay Transport');
    });
  });

  describe('the row the operator moved to (needs-and-find.adoc, Enter opens the first match)', () => {
    /** @returns the text of the option the field names as selected */
    function selectedText(): string {
      const id = screen.getByTestId('command-palette-field').getAttribute('aria-activedescendant');
      return document.getElementById(id ?? '')?.textContent ?? '';
    }

    /** Opens the panel on three matches and moves to the second, the epic. */
    async function moveToTheEpic(): Promise<void> {
      openPalette({
        text: 'rel',
        matches: [PROJECT_MATCH, EPIC_MATCH, PLAN_MATCH],
        status: 'done',
      });
      render(CommandPalette);
      await fireEvent.keyDown(screen.getByTestId('command-palette-field'), { key: 'ArrowDown' });
      await waitFor(() => expect(selectedText()).toContain('Relay Hardening'));
    }

    it('is forgotten with the query: another search that answers the same row selects its first match', async () => {
      await moveToTheEpic();

      searchIndexStore.set({ text: 'fix', matches: [PLAN_MATCH, EPIC_MATCH], status: 'done' });

      // The plan is the first match of the new answer; the epic, chosen before, stands second.
      await waitFor(() => expect(selectedText()).toContain('Fix Relay Transport'));
    });

    it('is not taken up again when the first query is typed once more', async () => {
      await moveToTheEpic();
      searchIndexStore.set({ text: 'fix', matches: [PLAN_MATCH, EPIC_MATCH], status: 'done' });
      await waitFor(() => expect(selectedText()).toContain('Fix Relay Transport'));

      searchIndexStore.set({
        text: 'rel',
        matches: [PLAN_MATCH, PROJECT_MATCH, EPIC_MATCH],
        status: 'done',
      });
      await waitFor(() =>
        expect(screen.getAllByRole('option')[0]?.textContent).toContain('Fix Relay Transport'),
      );
      await waitFor(() => expect(screen.getAllByRole('option').length).toBeGreaterThan(2));

      // The epic was chosen in the first search for "rel"; this one starts at its first match.
      expect(selectedText()).toContain('Fix Relay Transport');
    });

    it('stays for an answer to the same query', async () => {
      await moveToTheEpic();

      searchIndexStore.set({
        text: 'rel',
        matches: [PLAN_MATCH, PROJECT_MATCH, EPIC_MATCH],
        status: 'done',
      });
      // The list is drawn in the new order once its first option is the plan.
      await waitFor(() =>
        expect(screen.getAllByRole('option')[0]?.textContent).toContain('Fix Relay Transport'),
      );

      expect(selectedText()).toContain('Relay Hardening');
    });

    it('is forgotten when the panel closes', async () => {
      await moveToTheEpic();

      await fireEvent.keyDown(screen.getByTestId('command-palette-field'), { key: 'Escape' });
      await waitFor(() => expect(screen.queryByTestId('command-palette-field')).toBeNull());
      openPalette({
        text: 'rel',
        matches: [PROJECT_MATCH, EPIC_MATCH, PLAN_MATCH],
        status: 'done',
      });

      await waitFor(() => expect(screen.getByTestId('command-palette-field')).toBeInTheDocument());
      expect(selectedText()).not.toContain('Relay Hardening');
    });
  });

  it('names the next option in aria-activedescendant when ArrowDown moves the selection', async () => {
    openPalette({
      text: 'rel',
      matches: [PROJECT_MATCH, EPIC_MATCH, PLAN_MATCH],
      status: 'done',
    });

    render(CommandPalette);

    const field = screen.getByTestId('command-palette-field');
    const first = field.getAttribute('aria-activedescendant');
    expect(first).toBeTruthy();

    await fireEvent.keyDown(field, { key: 'ArrowDown' });

    await waitFor(() => {
      const active = field.getAttribute('aria-activedescendant');
      expect(active).toBeTruthy();
      expect(active).not.toBe(first);
      const option = document.getElementById(active ?? '');
      expect(option?.getAttribute('role')).toBe('option');
      // The next row is the epic, not any other option the field happens to name.
      expect(option?.textContent).toContain('Relay Hardening');
      expect(option?.textContent).not.toContain('Fix Relay Transport');
    });
  });

  it('walks the panel’s Tab stops through Close, the field, Retry and shortcut help', async () => {
    openPalette({ text: 'relay', matches: [], status: 'failed' });

    render(CommandPalette);

    const field = screen.getByTestId('command-palette-field');
    const close = screen.getByTestId('command-palette-close');
    const retry = screen.getByTestId('command-palette-retry');
    const help = screen.getByTestId('command-palette-shortcut-help');
    expect(document.activeElement).toBe(field);

    await fireEvent.keyDown(field, { key: 'Tab' });
    expect(document.activeElement).toBe(retry);

    await fireEvent.keyDown(retry, { key: 'Tab' });
    expect(document.activeElement).toBe(help);

    await fireEvent.keyDown(help, { key: 'Tab' });
    expect(document.activeElement).toBe(close);

    await fireEvent.keyDown(close, { key: 'Tab' });
    expect(document.activeElement).toBe(field);

    // The walk wraps in both directions.
    await fireEvent.keyDown(field, { key: 'Tab', shiftKey: true });
    expect(document.activeElement).toBe(close);
  });

  it('takes Tab back into the panel when the focus stands on the page behind it (WC-052)', async () => {
    const behind = document.createElement('button');
    behind.textContent = 'Behind';
    document.body.appendChild(behind);
    try {
      openPalette({ text: '', matches: [], status: 'idle' });
      render(CommandPalette);
      const field = screen.getByTestId('command-palette-field');
      const panel = screen.getByRole('dialog');
      // The focus left the panel, as after a press on something that takes none.
      field.blur();
      expect(panel.contains(document.activeElement)).toBe(false);

      const tab = new KeyboardEvent('keydown', { key: 'Tab', bubbles: true, cancelable: true });
      document.body.dispatchEvent(tab);

      expect(tab.defaultPrevented).toBe(true);
      expect(panel.contains(document.activeElement)).toBe(true);

      // Also from a control of the page behind, should the focus ever stand there.
      behind.focus();
      const back = new KeyboardEvent('keydown', {
        key: 'Tab',
        shiftKey: true,
        bubbles: true,
        cancelable: true,
      });
      behind.dispatchEvent(back);

      expect(back.defaultPrevented).toBe(true);
      expect(panel.contains(document.activeElement)).toBe(true);
    } finally {
      behind.remove();
    }
  });

  it('closes on a click outside the panel and gives the focus back to its opener (WC-052)', async () => {
    const opener = document.createElement('button');
    opener.textContent = 'Search';
    document.body.appendChild(opener);
    opener.focus();
    try {
      openPalette({ text: '', matches: [], status: 'idle' });
      render(CommandPalette);
      const backdrop = screen.getByTestId('command-palette');

      // A press that began in the field and ended outside it selects text; it is no click outside.
      await fireEvent.mouseDown(screen.getByTestId('command-palette-field'));
      await fireEvent.click(backdrop);
      expect(get(commandPaletteOpen)).toBe(true);

      await fireEvent.mouseDown(backdrop);
      await fireEvent.click(backdrop);

      await waitFor(() => expect(screen.queryByTestId('command-palette')).toBeNull());
      expect(document.activeElement).toBe(opener);
    } finally {
      opener.remove();
    }
  });

  it('opens nothing on the Enter that confirms an input-method composition (WC-053)', async () => {
    openPalette({ text: 'fix', matches: [PLAN_MATCH], status: 'done' });
    render(CommandPalette);
    const field = screen.getByTestId('command-palette-field');

    await fireEvent.keyDown(field, { key: 'Enter', isComposing: true });
    expect(get(commandPaletteOpen)).toBe(true);
    // Safari: the confirming Enter comes after the composition ended, marked by the key code.
    await fireEvent.keyDown(field, { key: 'Enter', keyCode: 229 });
    expect(get(commandPaletteOpen)).toBe(true);

    // The Enter of no composition opens the match and closes the panel.
    await fireEvent.keyDown(field, { key: 'Enter' });
    expect(get(commandPaletteOpen)).toBe(false);
  });

  it('says "Nothing matches" in a status region that stood before the answer (WC-054)', async () => {
    openPalette({ text: 'relayy', matches: [], status: 'searching' });
    render(CommandPalette);
    const region = screen.getByTestId('command-palette-empty-status');
    expect(region).toHaveAttribute('role', 'status');
    expect(region).toBeEmptyDOMElement();
    expect(screen.getByRole('listbox').contains(region)).toBe(false);

    searchIndexStore.set({ text: 'relayy', matches: [], status: 'done' });

    await waitFor(() => expect(region).toHaveTextContent('Nothing matches'));
    // The failed read stays an alert of its own, outside the status region.
    searchIndexStore.set({ text: 'relayy', matches: [], status: 'failed' });
    const retry = await screen.findByTestId('command-palette-retry');
    expect(region.contains(retry)).toBe(false);
    expect(region).toBeEmptyDOMElement();
  });

  it('returns the focus to the field when Try again takes its own button away', async () => {
    const findWork = vi.spyOn(apiClient, 'findWork').mockRejectedValue(new Error('unavailable'));
    openPalette({ text: 'relay', matches: [], status: 'failed' });
    render(CommandPalette);
    const field = screen.getByTestId('command-palette-field') as HTMLInputElement;
    await fireEvent.input(field, { target: { value: 'relay' } });
    await waitFor(() => expect(findWork).toHaveBeenCalledTimes(1));
    const retry = await screen.findByTestId('command-palette-retry');
    retry.focus();

    await fireEvent.click(retry);

    // The read is under way and the button is gone with the failure it belonged to.
    await waitFor(() => expect(screen.queryByTestId('command-palette-retry')).toBeNull());
    expect(document.activeElement).toBe(field);
    await waitFor(() => expect(findWork).toHaveBeenCalledTimes(2));
  });

  it('brings the selected option into view when ArrowDown moves the selection', async () => {
    const scrolled: Element[] = [];
    const scroll = vi.fn(function (this: Element) {
      scrolled.push(this);
    });
    const original = Element.prototype.scrollIntoView;
    Element.prototype.scrollIntoView = scroll as unknown as typeof Element.prototype.scrollIntoView;

    try {
      openPalette({
        text: 'rel',
        matches: [PROJECT_MATCH, EPIC_MATCH, PLAN_MATCH],
        status: 'done',
      });

      render(CommandPalette);

      const field = screen.getByTestId('command-palette-field');
      scroll.mockClear();
      scrolled.length = 0;
      await fireEvent.keyDown(field, { key: 'ArrowDown' });

      await waitFor(() => {
        const active = field.getAttribute('aria-activedescendant');
        expect(active).toBeTruthy();
        expect(scrolled.at(-1)).toBe(document.getElementById(active ?? ''));
      });
    } finally {
      Element.prototype.scrollIntoView = original;
    }
  });

  it('starts a plan by the act of a project, also after an epic was started in the tab', async () => {
    // The kind is no part of the address: the tab still holds the kind of the start before.
    runtimeStore.update((state) => ({ ...state, startKind: 'epic', startEntryId: 'ent-epic' }));
    openPalette({ text: 'pm', matches: [PROJECT_MATCH], status: 'done' });
    render(CommandPalette);

    await fireEvent.click(screen.getByTestId('command-palette-act'));

    const opened = get(runtimeStore);
    expect(opened.currentRoute).toBe('start');
    expect(opened.startProjectId).toBe('pm-mcp-core');
    expect(opened.startEntryId).toBeNull();
    expect(opened.startKind).toBe('plan');
  });

  it('moves focus to the opened view heading after Enter opens a result (VA-49)', async () => {
    const opener = document.createElement('button');
    opener.textContent = 'Search';
    const main = document.createElement('main');
    main.id = 'main-content';
    const heading = document.createElement('h1');
    heading.textContent = 'Fix Relay Transport';
    main.appendChild(heading);
    document.body.appendChild(opener);
    document.body.appendChild(main);
    opener.focus();

    try {
      openPalette({
        text: 'fix',
        matches: [PLAN_MATCH],
        status: 'done',
      });
      render(CommandPalette);

      const field = screen.getByTestId('command-palette-field');
      await fireEvent.keyDown(field, { key: 'Enter' });

      await waitFor(() => {
        expect(screen.queryByTestId('command-palette')).toBeNull();
        expect(document.activeElement).toBe(heading);
      });
    } finally {
      opener.remove();
      main.remove();
    }
  });

  it('moves focus to a heading that mounts asynchronously after palette Enter (VA-49)', async () => {
    const main = document.createElement('main');
    main.id = 'main-content';
    document.body.appendChild(main);

    try {
      openPalette({
        text: 'fix',
        matches: [PLAN_MATCH],
        status: 'done',
      });
      render(CommandPalette);

      const field = screen.getByTestId('command-palette-field');
      await fireEvent.keyDown(field, { key: 'Enter' });

      await waitFor(() => {
        expect(screen.queryByTestId('command-palette')).toBeNull();
      });

      const heading = document.createElement('h1');
      heading.textContent = 'Fix Relay Transport';
      main.appendChild(heading);

      await waitFor(() => {
        expect(document.activeElement).toBe(heading);
      });
    } finally {
      main.remove();
    }
  });

  it('focuses the plan error title when a palette navigation ends in a failed load (VA-49)', async () => {
    const main = document.createElement('main');
    main.id = 'main-content';
    document.body.appendChild(main);

    try {
      openPalette({
        text: 'fix',
        matches: [PLAN_MATCH],
        status: 'done',
      });
      render(CommandPalette);

      const field = screen.getByTestId('command-palette-field');
      await fireEvent.keyDown(field, { key: 'Enter' });

      await waitFor(() => {
        expect(screen.queryByTestId('command-palette')).toBeNull();
      });

      const errorWrap = document.createElement('div');
      errorWrap.dataset.testid = 'plan-error';
      const title = document.createElement('h2');
      title.className = 'error-state__title';
      title.tabIndex = -1;
      title.textContent = 'Plan could not be loaded';
      errorWrap.appendChild(title);
      main.appendChild(errorWrap);

      await waitFor(() => {
        expect(document.activeElement).toBe(title);
      });
    } finally {
      main.remove();
    }
  });

  it('opens on physical KeyK even when event.key is non-Latin', async () => {
    render(CommandPalette);

    await fireEvent.keyDown(document.body, { key: 'л', code: 'KeyK', ctrlKey: true });

    expect(await screen.findByTestId('command-palette')).toBeInTheDocument();
  });

  it('offers the keyboard shortcuts command with its binding in the palette', () => {
    const unregister = registerShortcut({
      id: 'global.help',
      scope: 'global',
      keys: '?',
      labelKey: 'shortcuts.help.open',
      handler: vi.fn(),
    });
    try {
      openPalette({ text: '', matches: [], status: 'idle' });
      render(CommandPalette);

      const entry = screen.getByTestId('command-palette-shortcut-help');
      expect(entry).toHaveTextContent('Show keyboard shortcuts');
      expect(entry).toHaveTextContent('?');
    } finally {
      unregister();
    }
  });

  it('keeps / inside the open palette when a FilterInput is mounted behind it', async () => {
    const filter = render(FilterInput, {
      label: 'Filter items',
      onchange: vi.fn(),
    });
    const filterInput = filter.getByRole('searchbox');

    openPalette({ text: '', matches: [], status: 'idle' });
    render(CommandPalette);

    const dialog = screen.getByRole('dialog');
    const field = screen.getByTestId('command-palette-field');
    const closeBtn = screen.getByTestId('command-palette-close');
    closeBtn.focus();
    expect(document.activeElement).toBe(closeBtn);

    await fireEvent.keyDown(dialog, { key: '/', code: 'Slash' });
    expect(document.activeElement).toBe(field);
    expect(document.activeElement).not.toBe(filterInput);
  });
});
