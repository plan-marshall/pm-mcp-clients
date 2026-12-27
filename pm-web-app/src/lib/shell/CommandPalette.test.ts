import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/svelte';
import FilterInput from '../components/FilterInput.svelte';
import { registerShortcut } from '../components/shortcuts';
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
        expect(optionOf('plan').querySelector('.identity-mark')).toHaveAttribute('aria-label', 'C2'),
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
      openPalette({ text: 'rel', matches: [PROJECT_MATCH, EPIC_MATCH, PLAN_MATCH], status: 'done' });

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
