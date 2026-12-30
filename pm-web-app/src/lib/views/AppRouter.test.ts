import { describe, it, expect, vi, beforeEach } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/svelte';
import { tick } from 'svelte';
import { get } from 'svelte/store';
import AppRouter from './AppRouter.svelte';
import { navigateTo, runtimeStore, type RuntimeState } from '../stores/runtime';
import { openStartWork } from '../stores/start';
import { apiClient } from '../api/client';
import { currentLocale, messagesStore } from '../i18n';
import { makeRuntimeState } from '../test/runtimeState';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * Every view the router dispatches to is replaced by a stand-in that names it and shows the props
 * it received, so the tests read the dispatcher's decision and not the views' own loads.
 */
const { stubFor } = vi.hoisted(() => ({
  stubFor: async (view: string) => {
    const { default: RouteStub } = await import('../../test/fixtures/RouteStub.svelte');
    const mount = RouteStub as unknown as (anchor: unknown, props: Record<string, unknown>) => void;
    return {
      default: (anchor: unknown, props: Record<string, unknown>) =>
        mount(anchor, { ...props, view }),
    };
  },
}));

vi.mock('./PairingView.svelte', () => stubFor('PairingView'));
vi.mock('./OnboardingView.svelte', () => stubFor('OnboardingView'));
vi.mock('./SettingsView.svelte', () => stubFor('SettingsView'));
vi.mock('./MachineSettingsView.svelte', () => stubFor('MachineSettingsView'));
vi.mock('./ProcessDesigner.svelte', () => stubFor('ProcessDesigner'));
vi.mock('./ListenerOffView.svelte', () => stubFor('ListenerOffView'));
vi.mock('./OverviewView.svelte', () => stubFor('OverviewView'));
vi.mock('./ReportsView.svelte', () => stubFor('ReportsView'));
vi.mock('./DecisionView.svelte', () => stubFor('DecisionView'));
vi.mock('./SystemView.svelte', () => stubFor('SystemView'));
vi.mock('./CleanupView.svelte', () => stubFor('CleanupView'));
vi.mock('./ProjectExplorerView.svelte', () => stubFor('ProjectExplorerView'));
vi.mock('./PlanView.svelte', () => stubFor('PlanView'));
vi.mock('./EpicView.svelte', () => stubFor('EpicView'));
vi.mock('./EpicDecompositionView.svelte', () => stubFor('EpicDecompositionView'));
vi.mock('./StartView.svelte', () => stubFor('StartView'));

/** @returns the view the router shows */
function shownView(): string | null {
  return screen.getByTestId('route-view').getAttribute('data-view');
}

/** @returns the props the shown view received */
function shownProps(): Record<string, unknown> {
  return JSON.parse(screen.getByTestId('route-view').textContent ?? '{}') as Record<
    string,
    unknown
  >;
}

describe('AppRouter', () => {
  beforeEach(() => {
    runtimeStore.set(makeRuntimeState());
  });

  it.each<[RuntimeState['currentRoute'], string]>([
    ['projects', 'ProjectExplorerView'],
    ['reports', 'ReportsView'],
    ['decisions', 'DecisionView'],
    ['settings', 'SettingsView'],
    ['system', 'SystemView'],
    ['cleanup', 'CleanupView'],
    ['plan', 'PlanView'],
    ['epic', 'EpicView'],
    ['decomposition', 'EpicDecompositionView'],
    ['overview', 'OverviewView'],
    ['onboarding', 'OnboardingView'],
    ['project-onboarding', 'OnboardingView'],
  ])('shows the route %s of a paired, onboarded machine as %s', (route, view) => {
    runtimeStore.set(makeRuntimeState({ currentRoute: route }));

    render(AppRouter);

    expect(shownView()).toBe(view);
  });

  it.each<[string, Partial<RuntimeState>, string]>([
    [
      'a revoked browser, whatever else holds',
      { currentRoute: 'revoked', isPaired: false },
      'PairingView',
    ],
    [
      'a closed network listener',
      { currentRoute: 'listener-off', isListenerClosed: true },
      'ListenerOffView',
    ],
    [
      'the listener page once the listener is open again',
      { currentRoute: 'listener-off' },
      'OverviewView',
    ],
    ['an unpaired browser on any route', { currentRoute: 'plan', isPaired: false }, 'PairingView'],
    [
      'a machine not onboarded, on any route',
      { currentRoute: 'plan', isOnboarded: false },
      'OnboardingView',
    ],
    [
      'a machine not onboarded that does not answer, on the route it named',
      { currentRoute: 'plan', isOnboarded: false, isOffline: true },
      'PlanView',
    ],
    [
      'a machine that answers again and was never read, on the route it named',
      { currentRoute: 'plan', isOnboarded: false, statusOwed: true },
      'PlanView',
    ],
  ])('shows %s', (_case, state, view) => {
    runtimeStore.set(makeRuntimeState(state));

    render(AppRouter);

    expect(shownView()).toBe(view);
  });

  it.each([
    [
      'en',
      'There is no such page',
      'Check the address, or begin with what waits for you.',
      'What waits',
    ],
    [
      'de',
      'Diese Seite gibt es nicht',
      'Prüfe die Adresse, oder beginne mit dem, was auf dich wartet.',
      'Was wartet',
    ],
  ] as const)(
    'says in %s that an address leads nowhere, and offers what waits',
    async (locale, title, sentence, act) => {
      currentLocale.set(locale);
      messagesStore.set(loadMessages(locale));
      vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
      runtimeStore.set(makeRuntimeState({ currentRoute: 'nowhere' }));

      render(AppRouter);

      expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(title);
      expect(screen.getByText(sentence)).toBeInTheDocument();
      expect(screen.getByTestId('mascot-figure')).toHaveAttribute('data-pose', 'questioning');
      expect(screen.getAllByRole('button')).toHaveLength(1);
      await fireEvent.click(screen.getByRole('button', { name: act }));
      expect(get(runtimeStore).currentRoute).toBe('inbox');

      currentLocale.set('en');
      messagesStore.set(loadMessages('en'));
    },
  );

  it('opens the start of an unpaired browser too, with its project, entry and kind', () => {
    runtimeStore.set(
      makeRuntimeState({
        currentRoute: 'start',
        isPaired: false,
        startProjectId: 'pm-mcp-clients',
        startEntryId: 'entry-1',
        startKind: 'epic',
      }),
    );

    render(AppRouter);

    expect(shownView()).toBe('StartView');
    expect(shownProps()).toEqual({ projectId: 'pm-mcp-clients', entryId: 'entry-1', kind: 'epic' });
  });

  it('opens a new start when the project of the start changes', async () => {
    runtimeStore.set(makeRuntimeState({ currentRoute: 'start', startProjectId: 'a' }));
    render(AppRouter);
    expect(shownProps()).toEqual({ projectId: 'a', entryId: null, kind: 'plan' });

    runtimeStore.update((s) => ({ ...s, startProjectId: 'b' }));
    await tick();

    expect(shownProps()).toEqual({ projectId: 'b', entryId: null, kind: 'plan' });
  });

  it('keeps the one start mounted when it writes the project its entry names into the store, after a cold open of the entry (WC-064)', async () => {
    runtimeStore.set(makeRuntimeState({ currentRoute: 'start', startEntryId: 'entry-1' }));
    render(AppRouter);
    const mounted = screen.getByTestId('route-view');

    runtimeStore.update((s) => ({ ...s, startProjectId: 'pm-mcp-clients' }));
    // The router has drawn what the store holds once the tick is over: a second start stands by then.
    await tick();

    expect(screen.getByTestId('route-view')).toBe(mounted);
  });

  it('opens a new start when another kind is started in the project of an open entry', async () => {
    runtimeStore.set(
      makeRuntimeState({ currentRoute: 'start', startProjectId: 'a', startEntryId: 'entry-1' }),
    );
    render(AppRouter);
    const mounted = screen.getByTestId('route-view');

    runtimeStore.update((s) => ({ ...s, startEntryId: null, startKind: 'epic' }));
    await tick();

    expect(shownProps()).toEqual({ projectId: 'a', entryId: null, kind: 'epic' });
    expect(screen.getByTestId('route-view')).not.toBe(mounted);
  });

  it("opens a plan's start for a start addressed by its project alone, after an epic's entry was open", async () => {
    // An epic is started, and its start writes the entry it opened and the kind that entry has.
    openStartWork('a', 'epic');
    render(AppRouter);
    expect(shownProps()).toEqual({ projectId: 'a', entryId: null, kind: 'epic' });
    runtimeStore.update((s) => ({ ...s, startEntryId: 'entry-1', startKind: 'epic' }));
    await tick();
    const kinds: unknown[] = [];
    const stop = runtimeStore.subscribe((s) => kinds.push(s.startEntryId ?? s.startKind));

    // A report's act addresses the start by its project and names no kind.
    navigateTo('start', { projectId: 'a' });
    await tick();
    stop();

    expect(shownProps()).toEqual({ projectId: 'a', entryId: null, kind: 'plan' });
    // No state between stood without an entry and with the kind of the entry before: no start of
    // an epic was asked for.
    expect(kinds.slice(1)).not.toContain('epic');
  });

  it('opens a new start when the same kind is started again in the project of an open entry', async () => {
    runtimeStore.set(makeRuntimeState({ currentRoute: 'start', startProjectId: 'a' }));
    render(AppRouter);
    // The start writes the entry it opened into the store.
    runtimeStore.update((s) => ({ ...s, startEntryId: 'entry-1' }));
    await tick();
    const mounted = screen.getByTestId('route-view');

    // The find panel's act pushes the project's start: the address names no entry any more.
    runtimeStore.update((s) => ({ ...s, startEntryId: null }));
    await tick();

    expect(shownProps()).toEqual({ projectId: 'a', entryId: null, kind: 'plan' });
    expect(screen.getByTestId('route-view')).not.toBe(mounted);
  });

  it('keeps the one start mounted when it writes the entry it opened into the store', async () => {
    runtimeStore.set(makeRuntimeState({ currentRoute: 'start', startProjectId: 'a' }));
    render(AppRouter);
    const mounted = screen.getByTestId('route-view');

    runtimeStore.update((s) => ({ ...s, startEntryId: 'entry-1' }));
    await tick();

    expect(screen.getByTestId('route-view')).toBe(mounted);
  });

  it('opens the designer for the project the address named, or for the machine', () => {
    runtimeStore.set(makeRuntimeState({ currentRoute: 'designer', designerProjectId: 'core' }));
    const { unmount } = render(AppRouter);
    expect(shownView()).toBe('ProcessDesigner');
    expect(shownProps()).toEqual({ projectId: 'core', unitId: null, level: null });
    unmount();

    runtimeStore.set(makeRuntimeState({ currentRoute: 'designer' }));
    render(AppRouter);
    expect(shownProps()).toEqual({ projectId: null, unitId: null, level: null });
  });
});
