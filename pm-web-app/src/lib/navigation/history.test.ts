import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { Address } from '../routes';
import { formatAddress, parseAddress } from '../routes';
import {
  APP_MARK,
  APP_POSITION,
  addressOf,
  adoptHistoryPosition,
  applyDeferredAddressWrite,
  carriesAppMark,
  currentAddress,
  currentHistoryPosition,
  discardDeferredAddressWrite,
  intentFor,
  levelOf,
  lensOf,
  parentOf,
  positionOfState,
  resetHistoryPosition,
  setAddressWriteGuard,
  switchTab,
  writeAddress,
  writeEndedPage,
} from './history';

/** The plan of a project, the object every case of the plan's own column starts from. */
const PLAN: Address = { route: 'plan', planId: 'fix-relay' };

/** The overview of the Running work lens. */
const OVERVIEW: Address = { route: 'overview', project: 'pm-mcp-clients' };

describe('the writer of the address', () => {
  beforeEach(() => {
    window.history.replaceState(null, '', '/');
  });

  it('marks every entry it writes', () => {
    expect(writeAddress(PLAN, 'push')).toBe(true);
    expect(carriesAppMark()).toBe(true);
    expect(window.history.state).toMatchObject({ path: '/plans/fix-relay', [APP_MARK]: true });

    expect(writeAddress({ ...PLAN, tab: 'intent' }, 'replace')).toBe(true);
    expect(carriesAppMark()).toBe(true);
    expect(window.history.state).toMatchObject({ [APP_MARK]: true });
  });

  it('reads the mark of a load the app did not create as absent', () => {
    // A typed address, a bookmark or a new tab: the app has written nothing yet.
    expect(carriesAppMark()).toBe(false);
    expect(carriesAppMark({ path: '/plans/fix-relay' })).toBe(false);
    expect(carriesAppMark({ [APP_MARK]: true })).toBe(true);
  });

  it('leaves the bar alone when it already shows the address', () => {
    expect(writeAddress(PLAN, 'push')).toBe(true);
    expect(writeAddress(PLAN, 'push')).toBe(false);
    expect(writeAddress(PLAN, 'replace')).toBe(false);
  });

  it('never writes the pairing code in the fragment', () => {
    window.location.hash = '#code=abc-123';
    writeAddress(PLAN, 'push');

    // The address the writer stores is path and query only: the code lives in the fragment, is
    // redeemed before the first write, and never reaches the history.
    expect(window.history.state).toMatchObject({ path: '/plans/fix-relay' });
    expect(JSON.stringify(window.history.state)).not.toContain('code=');
  });

  it('keeps every pushed selection readable, so back and forward restore it', () => {
    // Each entry carries the path of the selection it holds: the popstate handler reads it back
    // into the store, so the browser's back and forward move through the selections.
    writeAddress(OVERVIEW, 'replace');
    writeAddress(PLAN, 'push');
    const task: Address = { route: 'task', planId: 'fix-relay', taskId: 'TASK-4' };
    writeAddress(task, 'push');

    expect(addressOf('/plans/fix-relay/tasks/TASK-4')).toEqual(task);
    expect(addressOf('/plans/fix-relay')).toEqual({
      route: 'plan',
      planId: 'fix-relay',
    });
    expect(addressOf('/overview?project=pm-mcp-clients')).toEqual({
      route: 'overview',
      project: 'pm-mcp-clients',
    });
  });

  it('reports the address the bar shows', () => {
    window.history.replaceState(null, '', '/plans/fix-relay?tab=intent');
    expect(currentAddress()).toEqual({ route: 'plan', planId: 'fix-relay', tab: 'intent' });
    // The root is the list of what waits, an address of the scheme like any other.
    window.history.replaceState(null, '', '/');
    expect(currentAddress()).toEqual({ route: 'inbox' });
    window.history.replaceState(null, '', '/nowhere');
    expect(currentAddress()).toBeNull();
  });
});

describe('the push and replace rule', () => {
  it('pushes every change of depth', () => {
    // A child opened and Up are both depth changes, so both push.
    expect(intentFor(OVERVIEW, PLAN)).toBe('push');
    expect(intentFor(PLAN, OVERVIEW)).toBe('push');
    expect(intentFor(PLAN, { route: 'task', planId: 'fix-relay', taskId: 'TASK-4' })).toBe('push');
    expect(intentFor({ route: 'task', planId: 'p', taskId: 't' }, { route: 'plan', planId: 'p' })).toBe(
      'push',
    );
  });

  it('pushes between an epic and its plan, in both directions', () => {
    // A plan is the child of its epic (lens › project › epic › plan › task): Back from the plan
    // returns to the epic, and from an epic reached from its plan to the plan.
    const epic: Address = { route: 'epic', epicId: 'relay-hardening' };
    expect(intentFor(epic, PLAN)).toBe('push');
    expect(intentFor(PLAN, epic)).toBe('push');
    // Two epics stay siblings of one column.
    expect(intentFor(epic, { route: 'epic', epicId: 'next' })).toBe('replace');
  });

  it('pushes every change of lens', () => {
    expect(intentFor(PLAN, { route: 'decisions' })).toBe('push');
    expect(intentFor({ route: 'decisions' }, { route: 'reports' })).toBe('push');
    expect(intentFor({ route: 'projects' }, OVERVIEW)).toBe('push');
  });

  it('pushes an object opened in place', () => {
    const opened: Address = { ...PLAN, open: { kind: 'decision', id: 'Q-007' } };
    expect(intentFor(PLAN, opened)).toBe('push');
  });

  it('replaces a sibling in the same column', () => {
    expect(intentFor(PLAN, { ...PLAN, planId: 'fix-landing' })).toBe('replace');
    expect(intentFor(OVERVIEW, { ...OVERVIEW, project: 'other' })).toBe('replace');
    expect(intentFor({ route: 'decisions' }, { route: 'decisions' })).toBe('replace');
  });

  it('replaces a tab, a node, a mode, a scope and the chat', () => {
    expect(intentFor(PLAN, { ...PLAN, tab: 'changes' })).toBe('replace');
    expect(intentFor(PLAN, { ...PLAN, node: 'execute/land' })).toBe('replace');
    expect(intentFor(PLAN, { ...PLAN, mode: 'ended' })).toBe('replace');
    expect(intentFor(OVERVIEW, { ...OVERVIEW, group: 'epic' })).toBe('replace');
    expect(intentFor(PLAN, { ...PLAN, chat: true })).toBe('replace');
  });

  it('replaces the first write of a load', () => {
    expect(intentFor(null, PLAN)).toBe('replace');
  });

  it('orders the objects of a lens by level', () => {
    expect(levelOf({ route: null, lens: 'waits' })).toBe(0);
    expect(levelOf(OVERVIEW)).toBe(1);
    expect(levelOf({ route: 'epic', epicId: 'e' })).toBe(2);
    expect(levelOf(PLAN)).toBe(3);
    expect(levelOf({ route: 'task', planId: 'p', taskId: 't' })).toBe(4);
    expect(lensOf(PLAN)).toBe('running');
    expect(lensOf({ route: 'project', projectId: 'p' })).toBe('projects');
    expect(lensOf({ route: 'decision', decisionId: 'Q-1' })).toBe('decisions');
    expect(lensOf({ route: 'report', reportId: 'r-1' })).toBe('reports');
  });
});

describe('an object deleted while it is shown', () => {
  it('falls back to its parent in the chain', () => {
    expect(parentOf({ route: 'task', planId: 'fix-relay', taskId: 'TASK-4' })).toEqual({
      route: 'plan',
      planId: 'fix-relay',
    });
    expect(parentOf(PLAN)).toEqual({ route: 'overview' });
    expect(parentOf({ ...PLAN, project: 'pm-mcp-clients' })).toEqual({
      route: 'overview',
      project: 'pm-mcp-clients',
    });
    expect(parentOf({ route: 'decision', decisionId: 'Q-007' })).toEqual({ route: 'decisions' });
    expect(parentOf({ route: 'report', reportId: 'r-42' })).toEqual({ route: 'reports' });
    expect(parentOf({ route: 'project', projectId: 'p' })).toEqual({ route: 'projects' });
    expect(parentOf({ route: 'overview' })).toBeNull();
  });

  it('replaces the address instead of pushing, so Back never returns to it', () => {
    const parent = parentOf({ route: 'task', planId: 'fix-relay', taskId: 'TASK-4' })!;
    window.history.replaceState({ path: '/plans/fix-relay/tasks/TASK-4', [APP_MARK]: true }, '', '/plans/fix-relay/tasks/TASK-4');
    writeAddress(parent, 'replace');

    expect(window.location.pathname).toBe('/plans/fix-relay');
    expect(parseAddress(window.location.pathname)).toEqual({
      route: 'plan',
      planId: 'fix-relay',
    });
  });
});

describe('a tab switch', () => {
  it('writes the chosen tab and drops the other tab’s key', () => {
    const changes: Address = { ...PLAN, tab: 'changes', file: 'pm-relay/pom.xml' };
    const process = switchTab(changes, 'process');

    expect(process.tab).toBe('process');
    expect(process.file).toBeUndefined();
    expect(process.node).toBeUndefined();
    expect(formatAddress(process)).toBe('/plans/fix-relay');

    const back = switchTab(process, 'changes');
    expect(back.node).toBeUndefined();
  });

  it('replaces the address rather than pushing', () => {
    expect(intentFor(PLAN, switchTab(PLAN, 'intent'))).toBe('replace');
  });
});

describe('the mark of a load', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    window.history.replaceState(null, '', '/');
    vi.resetModules();
  });

  it('treats a load without the mark as opened from outside and writes none', async () => {
    const { openedFromOutside } = await import('./history');

    expect(openedFromOutside()).toBe(true);
    expect(window.history.state).toBeNull();
  });

  it('answers the app’s own for an entry that still carries the mark', async () => {
    window.history.replaceState({ path: '/overview', [APP_MARK]: true }, '', '/overview');

    const { openedFromOutside } = await import('./history');

    expect(openedFromOutside()).toBe(false);
  });

  it.each(['reload', 'back_forward'] as const)(
    're-applies the mark the framework dropped on hydration of a %s, by a replace',
    async (type) => {
      window.history.replaceState({ path: '/overview', [APP_MARK]: true }, '', '/overview');
      vi.spyOn(performance, 'getEntriesByType').mockReturnValue([
        { type } as unknown as PerformanceNavigationTiming,
      ]);
      const { openedFromOutside } = await import('./history');

      const replaceSpy = vi.spyOn(window.history, 'replaceState');
      const pushSpy = vi.spyOn(window.history, 'pushState');
      // SvelteKit replaces `history.state` on client hydration, so the mark is gone from the entry.
      window.history.replaceState({ from: 'sveltekit' }, '', '/overview');
      replaceSpy.mockClear();

      expect(openedFromOutside()).toBe(false);
      expect(window.history.state).toMatchObject({
        from: 'sveltekit',
        path: '/overview',
        [APP_MARK]: true,
      });
      // The address does not change: the entry is the same one, marked again.
      expect(replaceSpy).toHaveBeenCalledTimes(1);
      expect(pushSpy).not.toHaveBeenCalled();
    },
  );

  it('keeps a fresh navigation’s answer even after the app writes the mark', async () => {
    const { openedFromOutside, writeAddress: write } = await import('./history');

    expect(openedFromOutside()).toBe(true);
    write(OVERVIEW, 'replace');

    expect(carriesAppMark()).toBe(true);
    expect(openedFromOutside()).toBe(true);
  });

  it('returns the answer to the load’s own state after a reset', async () => {
    window.history.replaceState({ path: '/overview', [APP_MARK]: true }, '', '/overview');
    vi.spyOn(performance, 'getEntriesByType').mockReturnValue([
      { type: 'reload' } as unknown as PerformanceNavigationTiming,
    ]);
    const { openedFromOutside, resetOpenedFromOutside } = await import('./history');
    expect(openedFromOutside()).toBe(false);

    // The framework dropped the mark, and a test asks for another load of the app: the load began
    // as a reload of the app's own entry, so it still answers so.
    window.history.replaceState({ from: 'sveltekit' }, '', '/overview');
    resetOpenedFromOutside();

    expect(openedFromOutside()).toBe(false);
  });

  it('keeps the place inside a view when the same address is written again, and never a pairing code', () => {
    window.history.replaceState(null, '', '/system#disks');
    expect(writeAddress({ route: 'system' }, 'replace')).toBe(false);
    expect(window.location.hash).toBe('#disks');

    // Another address leaves the place of the view before it behind.
    expect(writeAddress({ route: 'cleanup' }, 'replace')).toBe(true);
    expect(window.location.hash).toBe('');

    window.history.replaceState(null, '', '/system#code=abc-123');
    expect(writeAddress({ route: 'system' }, 'replace')).toBe(true);
    expect(window.location.hash).toBe('');
  });
});

describe('the position of an entry', () => {
  beforeEach(() => {
    window.history.replaceState(null, '', '/');
    resetHistoryPosition();
  });

  it('numbers every pushed entry and keeps the number on a replace', () => {
    writeAddress(OVERVIEW, 'replace');
    expect(positionOfState()).toBe(0);
    writeAddress(PLAN, 'push');
    expect(positionOfState()).toBe(1);
    writeAddress({ ...PLAN, tab: 'intent' }, 'replace');
    expect(positionOfState()).toBe(1);
    writeAddress({ route: 'task', planId: 'fix-relay', taskId: 'TASK-4' }, 'push');
    expect(positionOfState()).toBe(2);
    expect(currentHistoryPosition()).toBe(2);
  });

  it('reads no position from an entry the app never showed, and keeps the one of the entry it shows', () => {
    writeAddress(OVERVIEW, 'replace');
    writeAddress(PLAN, 'push');
    window.history.pushState({ from: 'outside' }, '', '/');
    expect(positionOfState()).toBeNull();
    expect(currentHistoryPosition()).toBe(1);
  });

  it('gives the entry a load opened on its position, also where the bar already shows its address', () => {
    window.history.replaceState({ __sveltekit: { historyIndex: 9 } }, '', '/reports');
    resetHistoryPosition();

    expect(writeAddress({ route: 'reports' }, 'replace')).toBe(false);

    expect(positionOfState()).toBe(0);
    expect(currentHistoryPosition()).toBe(0);
    // What the framework keeps in the entry stays, and so does the answer of a later load.
    expect(window.history.state).toMatchObject({ __sveltekit: { historyIndex: 9 } });
    expect(carriesAppMark()).toBe(false);
    writeAddress({ route: 'decisions' }, 'push');
    expect(positionOfState()).toBe(1);
  });

  it('gives the entry a load opened on its position before the first push leaves it', () => {
    window.history.replaceState(null, '', '/reports');
    resetHistoryPosition();
    const replaced = vi.spyOn(window.history, 'replaceState');

    writeAddress({ route: 'decisions' }, 'push');

    expect(replaced).toHaveBeenCalledOnce();
    expect(positionOfState(replaced.mock.calls[0]?.[0])).toBe(0);
    expect(positionOfState()).toBe(1);
    replaced.mockRestore();
  });

  it('keeps the position of an entry a reload opened when the framework dropped its state', async () => {
    vi.resetModules();
    window.history.replaceState({ [APP_POSITION]: 3 }, '', '/reports');
    const loaded = await import('./history');
    window.history.replaceState({ from: 'sveltekit' }, '', '/reports');

    expect(loaded.writeAddress({ route: 'reports' }, 'replace')).toBe(false);

    expect(loaded.positionOfState()).toBe(3);
    expect(loaded.currentHistoryPosition()).toBe(3);
  });

  it('follows a framework entry and keeps the distance to the entries behind it', () => {
    writeAddress(OVERVIEW, 'replace');
    writeAddress(PLAN, 'push');
    expect(positionOfState()).toBe(1);
    // A plain link of the framework pushes its own state without a position: the app shows it, so
    // it takes the next one.
    window.history.pushState({ __sveltekit: { historyIndex: 9 } }, '', '/reports');
    expect(writeAddress({ route: 'reports' }, 'replace')).toBe(false);
    expect(currentHistoryPosition()).toBe(2);
    expect(positionOfState()).toBe(2);

    // A push after it lies two indices after the plan of position 1, so it gets position 3.
    writeAddress({ route: 'decisions' }, 'push');
    expect(positionOfState()).toBe(3);
    expect(currentHistoryPosition()).toBe(3);
  });

  it('numbers a replace on a framework entry by its index after the entries behind it', () => {
    writeAddress(OVERVIEW, 'replace');
    writeAddress(PLAN, 'push');
    window.history.pushState({ __sveltekit: { historyIndex: 9 } }, '', '/reports');
    expect(writeAddress({ route: 'reports' }, 'replace')).toBe(false);

    // The framework entry sits at index 2: replacing it with a sibling entry keeps that index.
    expect(writeAddress({ route: 'decisions' }, 'replace')).toBe(true);
    expect(positionOfState()).toBe(2);
    expect(currentHistoryPosition()).toBe(2);
  });

  it('numbers an entry a step of the browser adopts that carries no position', () => {
    writeAddress(OVERVIEW, 'replace');
    // A fragment the browser followed by itself makes an entry of its own and fires `popstate`.
    window.history.pushState(null, '', `${window.location.pathname}#place`);

    adoptHistoryPosition(null);

    expect(positionOfState()).toBe(1);
    expect(currentHistoryPosition()).toBe(1);
  });

  it('keeps the true distance after a Back to a framework entry and a new push', () => {
    writeAddress(OVERVIEW, 'replace');
    window.history.pushState({ __sveltekit: { historyIndex: 9 } }, '', '/reports');
    expect(writeAddress({ route: 'reports' }, 'replace')).toBe(false);
    writeAddress({ route: 'decisions' }, 'push');
    expect(positionOfState()).toBe(2);

    // Back adopts the framework entry, which took position 1, then a push lies at 2.
    window.history.replaceState(
      { __sveltekit: { historyIndex: 9 }, [APP_POSITION]: 1 },
      '',
      '/reports',
    );
    adoptHistoryPosition(1);
    writeAddress({ route: 'start' }, 'push');

    expect(positionOfState()).toBe(2);
    expect(currentHistoryPosition()).toBe(2);
  });

  it('numbers a push after a step back right after the entry it leaves, keeping positions adjacent', () => {
    writeAddress(OVERVIEW, 'replace');
    writeAddress(PLAN, 'push');
    writeAddress({ route: 'task', planId: 'fix-relay', taskId: 'TASK-4' }, 'push');
    expect(positionOfState()).toBe(2);

    // The browser stepped back to the plan: the task entry and its position went away on the push.
    window.history.replaceState({ path: '/plans/fix-relay', [APP_MARK]: true, [APP_POSITION]: 1 }, '', '/plans/fix-relay');
    adoptHistoryPosition(1);
    writeAddress({ route: 'decisions' }, 'push');

    expect(positionOfState()).toBe(2);
    expect(currentHistoryPosition()).toBe(2);
  });

  it('holds writes and same-address tracking during a guarded step and applies them to their own entry', () => {
    let held = false;
    setAddressWriteGuard(() => held);
    try {
      writeAddress(OVERVIEW, 'replace');
      writeAddress(PLAN, 'push');
      held = true;
      // The browser transiently shows the entry at 0 while the app tracks the entry it left at 1.
      window.history.replaceState(
        { path: formatAddress(OVERVIEW), [APP_MARK]: true, [APP_POSITION]: 0 },
        '',
        formatAddress(OVERVIEW),
      );
      expect(writeAddress(OVERVIEW, 'replace')).toBe(false);
      expect(currentHistoryPosition()).toBe(1);

      // The restore returns to the origin entry at 1; a write held for it lands there.
      window.history.replaceState(
        { path: formatAddress(PLAN), [APP_MARK]: true, [APP_POSITION]: 1 },
        '',
        formatAddress(PLAN),
      );
      expect(writeAddress({ route: 'settings' }, 'replace')).toBe(false);
      applyDeferredAddressWrite(1);
      expect(currentHistoryPosition()).toBe(1);
      expect(window.history.state).toMatchObject({ path: '/settings', [APP_POSITION]: 1 });

      // A write held for one entry is dropped when another entry is shown.
      held = true;
      expect(writeAddress(PLAN, 'replace')).toBe(false);
      applyDeferredAddressWrite(0);
      expect(window.history.state).toMatchObject({ path: '/settings', [APP_POSITION]: 1 });

      // Discarding a held write leaves the address untouched.
      expect(writeAddress(PLAN, 'replace')).toBe(false);
      discardDeferredAddressWrite();
      applyDeferredAddressWrite(1);
      expect(window.history.state).toMatchObject({ path: '/settings', [APP_POSITION]: 1 });
    } finally {
      setAddressWriteGuard(() => false);
    }
  });

  it('keeps the position when the ended-work page is written into the entry', () => {
    writeAddress(OVERVIEW, 'push');
    const position = positionOfState();
    writeEndedPage(2);
    expect(positionOfState()).toBe(position);
    expect(window.history.state).toMatchObject({ endedPage: 2, [APP_MARK]: true });
  });

  it('gives a position with the mark when the ended-work page is the first write of the load', () => {
    writeEndedPage(2);
    expect(positionOfState()).toBe(0);
    expect(currentHistoryPosition()).toBe(0);
  });

  it('keeps the position when the framework drops the state on a reload and it is marked again', async () => {
    vi.resetModules();
    window.history.replaceState({ path: '/overview', [APP_POSITION]: 4, [APP_MARK]: true }, '', '/overview');
    vi.spyOn(performance, 'getEntriesByType').mockReturnValue([
      { type: 'reload' } as unknown as PerformanceNavigationTiming,
    ]);
    const { openedFromOutside, positionOfState: positionOf } = await import('./history');
    expect(positionOf()).toBe(4);

    window.history.replaceState({ from: 'sveltekit' }, '', '/overview');
    expect(openedFromOutside()).toBe(false);
    expect(positionOf()).toBe(4);
    expect(window.history.state).toMatchObject({ from: 'sveltekit', [APP_POSITION]: 4 });
  });
});
