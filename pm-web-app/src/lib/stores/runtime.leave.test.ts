import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { get } from 'svelte/store';
import {
  navigateTo,
  openAddress,
  openEndedPlanView,
  openEpicDecomposition,
  openEpicView,
  openOnboardingStep,
  openPlanView,
  openProjectOnboarding,
  openStartPage,
  openTaskLevel,
  replaceAddress,
  runtimeStore,
} from './runtime';
import { createUnsavedChangesGuard, registerLeaveGuard } from '../forms';
import { apiClient } from '../api/client';
import { makeRuntimeState } from '../test/runtimeState';
import { readRememberedPlace } from '../navigation/rememberedPlace';

/**
 * The app's own route changes and a form with unsaved changes (`components-fields.adoc`,
 * Submitting): every push of a route asks a mounted guard first and happens only on _Leave_. An
 * opener that writes more than the push (a selection in the store, a second address) writes
 * nothing of it while the question stands.
 */
describe("the app's own route changes ask a form with unsaved changes", () => {
  /** Settles the question on screen; `null` while none is asked. */
  let answer: ((leave: boolean) => void) | null = null;
  let unmount: () => void = () => {};
  let dirty = true;

  /** @param leave the operator's answer to the question on screen */
  async function settle(leave: boolean): Promise<void> {
    const resolve = answer;
    answer = null;
    resolve?.(leave);
    await Promise.resolve();
    await Promise.resolve();
  }

  /** @returns the address the bar shows */
  function bar(): string {
    return `${window.location.pathname}${window.location.search}`;
  }

  beforeEach(() => {
    localStorage.clear();
    window.history.replaceState(null, '', '/start');
    runtimeStore.set(makeRuntimeState({ currentRoute: 'start' }));
    dirty = true;
    answer = null;
    const guard = createUnsavedChangesGuard({
      isDirty: () => dirty,
      ask: () =>
        new Promise<boolean>((resolve) => {
          answer = resolve;
        }),
    });
    unmount = registerLeaveGuard({ guard, asking: () => answer !== null });
  });

  afterEach(() => {
    unmount();
    vi.restoreAllMocks();
  });

  it('holds a route change back until Leave, and keeps route and address on Stay', async () => {
    navigateTo('projects');

    expect(answer).not.toBeNull();
    expect(get(runtimeStore).currentRoute).toBe('start');
    expect(bar()).toBe('/start');

    await settle(false);
    expect(get(runtimeStore).currentRoute).toBe('start');
    expect(bar()).toBe('/start');

    navigateTo('projects');
    await settle(true);

    expect(get(runtimeStore).currentRoute).toBe('projects');
    expect(bar()).not.toBe('/start');
  });

  it('asks for an address opened by a push (a breadcrumb, Up), and not for a replace', async () => {
    openAddress({ route: 'projects' });

    expect(answer).not.toBeNull();
    expect(get(runtimeStore).currentRoute).toBe('start');
    await settle(true);
    expect(get(runtimeStore).currentRoute).toBe('projects');

    runtimeStore.set(makeRuntimeState({ currentRoute: 'start' }));
    replaceAddress({ route: 'projects' });

    expect(answer).toBeNull();
    expect(get(runtimeStore).currentRoute).toBe('projects');
  });

  it('writes nothing of an opener while the question stands, and all of it on Leave', async () => {
    const before = get(runtimeStore).selectedOnboardingId;

    openProjectOnboarding('ent-cui');

    expect(get(runtimeStore).selectedOnboardingId).toBe(before);
    expect(get(runtimeStore).currentRoute).toBe('start');
    expect(bar()).toBe('/start');

    await settle(true);

    expect(get(runtimeStore).currentRoute).toBe('project-onboarding');
    expect(get(runtimeStore).selectedOnboardingId).toBe('ent-cui');
    expect(answer).toBeNull();
  });

  /** What an opener writes besides the route, as one comparable value. */
  const store = (): ReturnType<typeof makeRuntimeState> => get(runtimeStore);

  it.each([
    [
      'openPlanView',
      'plan',
      () => openPlanView('relay-auth-v2'),
      () => [store().rememberedNode ?? null, readRememberedPlace().planId ?? null],
    ],
    [
      'openTaskLevel',
      'task',
      () => openTaskLevel('relay-auth-v2', 'TASK-1'),
      () => [store().lensFollow, store().rememberedNode ?? null],
    ],
    [
      'openEndedPlanView',
      'plan',
      () => openEndedPlanView({ plan_id: 'relay-auth-v2' } as never),
      () => [store().selectedPlanEnded ?? null],
    ],
    [
      'openEpicView',
      'epic',
      () => openEpicView('relay-hardening'),
      () => [readRememberedPlace().epicId ?? null],
    ],
    [
      'openEpicDecomposition',
      'decomposition',
      () => openEpicDecomposition('relay-hardening', 'pm-mcp-clients'),
      () => [store().selectedProjectId ?? null],
    ],
  ])(
    '%s writes neither its fields nor the route on Stay, and both once on Leave',
    async (_name, route, open, written) => {
      runtimeStore.set(
        makeRuntimeState({
          currentRoute: 'start',
          lensFollow: true,
          rememberedNode: { planId: 'other-plan', nodeId: 'execute' },
          selectedProjectId: 'other-project',
        }),
      );
      const before = JSON.stringify(written());
      const pushed = vi.spyOn(window.history, 'pushState');

      open();
      expect(answer).not.toBeNull();
      await settle(false);

      expect(JSON.stringify(written())).toBe(before);
      expect(store().currentRoute).toBe('start');
      expect(bar()).toBe('/start');
      expect(pushed).not.toHaveBeenCalled();

      open();
      await settle(true);

      expect(store().currentRoute).toBe(route);
      expect(JSON.stringify(written())).not.toBe(before);
      expect(pushed).toHaveBeenCalledOnce();
      expect(answer).toBeNull();
    },
  );

  it('leaves the step of the machine onboarding unwritten on Stay', async () => {
    const before = get(runtimeStore).onboardingStep;

    openOnboardingStep(4);
    await settle(false);

    expect(get(runtimeStore).onboardingStep).toBe(before);
    expect(get(runtimeStore).currentRoute).toBe('start');
    expect(bar()).toBe('/start');
  });

  it('asks before the brand of the rail opens the start page: Stay keeps the route, Leave goes once', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    runtimeStore.set(
      makeRuntimeState({ currentRoute: 'start', isPaired: true, isOnboarded: true }),
    );
    const projects = vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });

    await openStartPage();

    expect(answer).not.toBeNull();
    // Nothing is read for a change that is held back.
    expect(projects).not.toHaveBeenCalled();
    await settle(false);
    expect(get(runtimeStore).currentRoute).toBe('start');
    expect(bar()).toBe('/start');

    await openStartPage();
    await settle(true);

    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).not.toBe('start'));
    expect(projects).toHaveBeenCalledOnce();
    expect(answer).toBeNull();
  });

  it("opens a start by a pushed address as a plan's, whatever kind was open last", async () => {
    dirty = false;
    runtimeStore.set(makeRuntimeState({ currentRoute: 'projects', startKind: 'epic' }));

    openAddress({ route: 'start', projectId: 'pm-mcp-clients' });

    expect(get(runtimeStore).currentRoute).toBe('start');
    expect(get(runtimeStore).startKind).toBe('plan');
  });

  it('changes the route unasked once the form is clean', () => {
    dirty = false;

    navigateTo('projects');

    expect(answer).toBeNull();
    expect(get(runtimeStore).currentRoute).toBe('projects');
  });
});
