import { describe, it, expect, beforeEach, vi } from 'vitest';
import { get } from 'svelte/store';
import { navigateTo, navigationEpochOf, runtimeStore } from './runtime';
import { openStartEntry, openStartWork } from './start';
import { makeRuntimeState } from '../test/runtimeState';

describe('opening the start screen', () => {
  beforeEach(() => {
    runtimeStore.set(makeRuntimeState());
  });

  it.each([
    ['a plan by default', undefined, 'plan'],
    ['a plan', 'plan', 'plan'],
    ['an epic', 'epic', 'epic'],
  ] as const)('starts %s in the project and drops an open entry', (_case, kind, expected) => {
    // Arrange: an entry of another project was open
    runtimeStore.update((state) => ({ ...state, startEntryId: 'ent-1', startProjectId: 'old' }));

    // Act
    openStartWork('pm-mcp-clients', kind);

    // Assert
    expect(get(runtimeStore)).toMatchObject({
      currentRoute: 'start',
      startProjectId: 'pm-mcp-clients',
      startEntryId: null,
      startKind: expected,
    });
  });

  it('starts a plan where the start is addressed by its project and names no kind, whatever was started last', () => {
    // Arrange: an epic was started, and its entry is open
    openStartWork('pm-mcp-clients', 'epic');
    runtimeStore.update((state) => ({ ...state, startEntryId: 'ent-1', startKind: 'epic' }));

    // Act
    navigateTo('start', { projectId: 'pm-mcp-clients' });

    // Assert
    expect(get(runtimeStore)).toMatchObject({
      currentRoute: 'start',
      startProjectId: 'pm-mcp-clients',
      startEntryId: null,
      startKind: 'plan',
    });
  });

  it('keeps the kind of the entry an address names', () => {
    // Arrange
    runtimeStore.update((state) => ({ ...state, startKind: 'epic' }));

    // Act
    openStartEntry('ent-7', 'pm-mcp-clients');

    // Assert
    expect(get(runtimeStore).startKind).toBe('epic');
  });

  it.each([
    ['the project the caller names', 'pm-mcp-core', 'pm-mcp-core'],
    ['the project already on the start screen', undefined, 'pm-mcp-clients'],
  ])('opens an open entry under %s', (_case, projectId, expected) => {
    // Arrange
    runtimeStore.update((state) => ({ ...state, startProjectId: 'pm-mcp-clients' }));

    // Act
    openStartEntry('ent-7', projectId);

    // Assert
    expect(get(runtimeStore)).toMatchObject({
      currentRoute: 'start',
      startProjectId: expected,
      startEntryId: 'ent-7',
    });
  });

  it.each([
    ['a start', () => openStartWork('pm-mcp-clients', 'epic'), '/projects/pm-mcp-clients/start'],
    ['an open entry', () => openStartEntry('ent-7', 'pm-mcp-clients'), '/entries/ent-7'],
  ])(
    'pushes an entry for %s, so Back returns to the view it was opened from (WC-005)',
    (_case, open, path) => {
      // Arrange: Running work with a tab and an object opened in place
      window.history.replaceState(null, '', '/overview');
      runtimeStore.update((state) => ({ ...state, currentRoute: 'overview' }));
      const push = vi.spyOn(window.history, 'pushState');
      const epoch = navigationEpochOf();

      // Act
      open();

      // Assert
      expect(push).toHaveBeenCalledOnce();
      expect(push.mock.calls[0][2]).toBe(path);
      expect(navigationEpochOf()).toBe(epoch + 1);
      push.mockRestore();
    },
  );

  it('leaves the tab and the object opened in place with the view a start was opened from (WC-005)', () => {
    // Arrange
    window.history.replaceState(null, '', '/overview');
    runtimeStore.update((state) => ({
      ...state,
      objectTab: 'changes',
      openObject: { kind: 'decision', id: 'Q-1' },
    }));

    // Act
    openStartWork('pm-mcp-clients');

    // Assert
    expect(get(runtimeStore)).toMatchObject({ objectTab: null, openObject: null });
  });

  it('opens an open entry without a project when none is known', () => {
    // Arrange
    runtimeStore.update((state) => ({ ...state, startProjectId: null }));

    // Act
    openStartEntry('ent-7');

    // Assert
    expect(get(runtimeStore)).toMatchObject({ startProjectId: null, startEntryId: 'ent-7' });
  });
});
