import { describe, it, expect, vi, beforeEach } from 'vitest';
import { get } from 'svelte/store';
import { render } from '@testing-library/svelte';
import DecompositionPage from './+page.svelte';
import { runtimeStore } from '../../../../lib/stores/runtime';
import { makeRuntimeState } from '../../../../lib/test/runtimeState';

/**
 * The page of `/epics/{id}/decomposition` reads its address through the one parser, as every other
 * route page does (`navigation/history.ts`): the epic's id is decoded there, and an address that
 * cannot be decoded names no page instead of breaking the mount.
 */
vi.mock('../../../../lib/views/AppRouter.svelte', async () => ({
  default: (await import('../../../../test/fixtures/RouteStub.svelte')).default,
}));

describe('the page of an epic’s decomposition', () => {
  beforeEach(() => {
    runtimeStore.set(makeRuntimeState({ isInitialized: true, isPaired: true, isOnboarded: true }));
  });

  it('names the epic of its address, decoded', () => {
    window.history.replaceState(null, '', '/epics/relay%20hardening/decomposition');

    render(DecompositionPage);

    expect(get(runtimeStore).currentRoute).toBe('decomposition');
    expect(get(runtimeStore).selectedEpicId).toBe('relay hardening');
  });

  it('leads nowhere for an escape that cannot be decoded, and does not throw (WC-255)', () => {
    window.history.replaceState(null, '', '/epics/%E0%A4%A/decomposition');

    expect(() => render(DecompositionPage)).not.toThrow();

    expect(get(runtimeStore).currentRoute).toBe('nowhere');
  });
});
