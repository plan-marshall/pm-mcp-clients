import { readFileSync } from 'node:fs';
import path from 'node:path';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { tick } from 'svelte';
import { render, screen, fireEvent, waitFor } from '@testing-library/svelte';
import type * as AppNavigation from '$app/navigation';
import UnsavedChangesGuard from './UnsavedChangesGuard.svelte';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import {
  browserStepInFlight,
  passesBrowserStep,
  passesLeaveGuards,
  resetLeaveGuards,
} from './index';
import {
  APP_MARK,
  APP_POSITION,
  adoptHistoryPosition,
  currentHistoryPosition,
  positionOfState,
  resetHistoryPosition,
  writeAddress,
} from '../navigation/history';

/** The navigation SvelteKit hands a `beforeNavigate` callback. */
type BeforeNavigate = Parameters<Parameters<typeof AppNavigation.beforeNavigate>[0]>[0];

/**
 * `UnsavedChangesGuard` (components-fields.adoc, Submitting): a route change while the form holds
 * unsaved changes is cancelled and asked through a ConfirmDialog with the catalogue's texts; a
 * reload or a closed tab is asked through the browser's own beforeunload prompt.
 *
 * The app's navigation module is mocked: the test holds the callback the guard registers and plays
 * the navigations SvelteKit would hand it.
 */
const navigation = vi.hoisted(() => ({
  callbacks: [] as Array<(nav: BeforeNavigate) => void>,
  goto: vi.fn<(url: URL) => Promise<void>>(),
  /** The navigations `goto` played through the guard, as SvelteKit's router does. */
  played: [] as BeforeNavigate[],
}));

vi.mock('$app/navigation', () => ({
  beforeNavigate: (callback: (nav: BeforeNavigate) => void) => {
    navigation.callbacks.push(callback);
  },
  goto: (url: URL) => navigation.goto(url),
}));

/** The address a route change in these tests leads to. */
const TARGET = new URL('http://localhost/projects');

/**
 * @param type the kind of navigation
 * @param to where it leads, or `null` where it leads nowhere SvelteKit knows
 * @param willUnload whether the navigation unloads the page (a same-tab link to another site)
 * @returns a navigation as SvelteKit hands it to `beforeNavigate`, with its cancel spied
 */
function navigationTo(
  type: BeforeNavigate['type'],
  to: URL | null,
  willUnload = type === 'leave',
): BeforeNavigate {
  return {
    type,
    from: null,
    to: to === null ? null : { url: to, params: {}, route: { id: null } },
    willUnload,
    cancel: vi.fn(),
    complete: Promise.resolve(),
  } as unknown as BeforeNavigate;
}

/** @param nav the navigation to play through the guard's registered callback */
function navigate(nav: BeforeNavigate): void {
  const callback = navigation.callbacks.at(-1);
  expect(callback, 'the guard registers a beforeNavigate callback').toBeDefined();
  callback?.(nav);
}

describe('UnsavedChangesGuard', () => {
  beforeEach(() => {
    resetLeaveGuards();
    navigation.callbacks.length = 0;
    navigation.played.length = 0;
    navigation.goto.mockReset();
    // Like SvelteKit's goto, the repeated navigation passes beforeNavigate before it resolves.
    navigation.goto.mockImplementation((url) => {
      const repeated = navigationTo('goto', url);
      navigation.played.push(repeated);
      navigate(repeated);
      return Promise.resolve();
    });
  });

  it('asks in German with acts in the du form (review R12)', async () => {
    currentLocale.set('de');
    messagesStore.set(loadMessages('de'));
    try {
      render(UnsavedChangesGuard, { props: { dirty: true } });

      navigate(navigationTo('link', TARGET));

      const dialog = await screen.findByRole('dialog');
      expect(dialog).toHaveTextContent('Diese Seite verlassen?');
      expect(screen.getByTestId('confirm-dialog-confirm')).toHaveTextContent('Verlasse die Seite');
      expect(screen.getByTestId('confirm-dialog-cancel')).toHaveTextContent('Bleib auf der Seite');
    } finally {
      currentLocale.set('en');
      messagesStore.set(loadMessages('en'));
    }
  });

  it('cancels a route change with unsaved changes and asks through the dialog', async () => {
    render(UnsavedChangesGuard, { props: { dirty: true } });
    const nav = navigationTo('link', TARGET);

    navigate(nav);

    expect(nav.cancel).toHaveBeenCalledOnce();
    const dialog = await screen.findByRole('dialog');
    expect(dialog).toHaveTextContent('Leave this page?');
    expect(dialog).toHaveTextContent('Your changes are not saved. If you leave, they are lost.');
    expect(screen.getByTestId('confirm-dialog-confirm')).toHaveTextContent('Leave the page');
    expect(screen.getByTestId('confirm-dialog-cancel')).toHaveTextContent('Stay on the page');
  });

  it('navigates to the target once leaving is confirmed, and asks no second time', async () => {
    render(UnsavedChangesGuard, { props: { dirty: true } });
    navigate(navigationTo('link', TARGET));

    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

    await waitFor(() => expect(navigation.goto).toHaveBeenCalledWith(TARGET));
    expect(screen.queryByRole('dialog')).toBeNull();
    // The repeated navigation passes the guard without a second question.
    expect(navigation.played).toHaveLength(1);
    expect(navigation.played[0].cancel).not.toHaveBeenCalled();
    expect(navigation.goto).toHaveBeenCalledOnce();
  });

  it('asks again on the next route change when a confirmed leave did not navigate', async () => {
    navigation.goto.mockResolvedValue(undefined);
    render(UnsavedChangesGuard, { props: { dirty: true } });
    navigate(navigationTo('link', TARGET));
    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));
    await waitFor(() => expect(navigation.goto).toHaveBeenCalledWith(TARGET));
    // The navigation settled without passing beforeNavigate (cancelled elsewhere, or the same page).
    await navigation.goto.mock.results[0]?.value;

    const next = navigationTo('link', TARGET);
    navigate(next);

    expect(next.cancel).toHaveBeenCalledOnce();
    expect(await screen.findByRole('dialog')).toBeInTheDocument();
  });

  it('handles a confirmed leave whose navigation fails, and asks on the next route change', async () => {
    navigation.goto.mockRejectedValue(new Error('navigation failed'));
    render(UnsavedChangesGuard, { props: { dirty: true } });
    navigate(navigationTo('link', TARGET));
    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));
    await waitFor(() => expect(navigation.goto).toHaveBeenCalledWith(TARGET));
    await expect(navigation.goto.mock.results[0]?.value).rejects.toThrow('navigation failed');

    const next = navigationTo('link', TARGET);
    navigate(next);

    expect(next.cancel).toHaveBeenCalledOnce();
    expect(await screen.findByRole('dialog')).toBeInTheDocument();
  });

  it('asks for an unload between a confirmed leave and its route replay, and keeps the leave for the replay', async () => {
    // The repeated navigation stays pending and has not passed beforeNavigate yet.
    navigation.goto.mockReturnValue(new Promise<void>(() => {}));
    render(UnsavedChangesGuard, { props: { dirty: true } });
    navigate(navigationTo('link', TARGET));
    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));
    await waitFor(() => expect(navigation.goto).toHaveBeenCalledWith(TARGET));

    // A reload or a closed tab is a departure of its own: the browser's prompt asks for it.
    const unload = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(unload);
    expect(unload.defaultPrevented).toBe(true);

    const replay = navigationTo('goto', TARGET);
    navigate(replay);

    expect(replay.cancel).not.toHaveBeenCalled();
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  it('cancels a further navigation while the question is on screen, and leaves to the first target', async () => {
    render(UnsavedChangesGuard, { props: { dirty: true } });
    navigate(navigationTo('link', TARGET));
    await screen.findByRole('dialog');

    const elsewhere = new URL('http://localhost/settings');
    const further = navigationTo('link', elsewhere);
    navigate(further);
    expect(further.cancel).toHaveBeenCalledOnce();

    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    await waitFor(() => expect(navigation.goto).toHaveBeenCalledWith(TARGET));
    expect(navigation.goto).toHaveBeenCalledOnce();
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  it('leaves a link that unloads the page to the browser prompt, without cancelling it or a dialog', () => {
    render(UnsavedChangesGuard, { props: { dirty: true } });
    const external = navigationTo('link', new URL('https://example.org/docs'), true);

    navigate(external);

    expect(external.cancel).not.toHaveBeenCalled();
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  it('keeps the page when the operator stays', async () => {
    render(UnsavedChangesGuard, { props: { dirty: true } });
    navigate(navigationTo('link', TARGET));

    await fireEvent.click(await screen.findByTestId('confirm-dialog-cancel'));

    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
    expect(navigation.goto).not.toHaveBeenCalled();
  });

  it('lets a route change through without a dialog when nothing is unsaved', () => {
    render(UnsavedChangesGuard, { props: { dirty: false } });
    const nav = navigationTo('link', TARGET);

    navigate(nav);

    expect(nav.cancel).not.toHaveBeenCalled();
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  it.each([
    ['leave', TARGET],
    ['goto', null],
  ] as const)(
    'leaves a %s navigation to the browser and SvelteKit, without a dialog',
    (type, to) => {
      render(UnsavedChangesGuard, { props: { dirty: true } });
      const nav = navigationTo(type, to);

      navigate(nav);

      expect(nav.cancel).not.toHaveBeenCalled();
      expect(screen.queryByRole('dialog')).toBeNull();
    },
  );

  it('prevents a beforeunload with unsaved changes, and not once the form is saved', async () => {
    const { rerender } = render(UnsavedChangesGuard, { props: { dirty: true } });

    const dirtyUnload = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(dirtyUnload);
    expect(dirtyUnload.defaultPrevented).toBe(true);

    await rerender({ dirty: false });
    const savedUnload = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(savedUnload);
    expect(savedUnload.defaultPrevented).toBe(false);
  });

  it('asks again whenever the form is dirty again, without a word from the form', async () => {
    const { rerender } = render(UnsavedChangesGuard, { props: { dirty: true } });

    await rerender({ dirty: false });
    await rerender({ dirty: true });

    const nav = navigationTo('link', TARGET);
    navigate(nav);
    expect(nav.cancel).toHaveBeenCalledOnce();
    const unload = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(unload);
    expect(unload.defaultPrevented).toBe(true);
  });

  it('lets a route change through on a clean form, and asks once the form is edited', async () => {
    const { rerender } = render(UnsavedChangesGuard, { props: { dirty: false } });
    const clean = navigationTo('link', TARGET);
    navigate(clean);
    expect(clean.cancel).not.toHaveBeenCalled();

    await rerender({ dirty: true });

    const edited = navigationTo('link', TARGET);
    navigate(edited);
    expect(edited.cancel).toHaveBeenCalledOnce();
  });

  it('removes its beforeunload listener when it is destroyed', () => {
    const { unmount } = render(UnsavedChangesGuard, { props: { dirty: true } });

    unmount();

    const unload = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(unload);
    expect(unload.defaultPrevented).toBe(false);
  });

  describe('the app’s own navigation', () => {
    it('holds a route change of the app while the form is changed, and asks', async () => {
      render(UnsavedChangesGuard, { props: { dirty: true } });
      const repeat = vi.fn();

      expect(passesLeaveGuards(repeat)).toBe(false);

      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
      expect(repeat).not.toHaveBeenCalled();
    });

    it('lets a route change of the app pass while the form is unchanged', () => {
      render(UnsavedChangesGuard, { props: { dirty: false } });

      expect(passesLeaveGuards(vi.fn())).toBe(true);
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
    });

    it('repeats the route change once leaving is confirmed, and the repeated one passes unasked', async () => {
      render(UnsavedChangesGuard, { props: { dirty: true } });
      const passed: boolean[] = [];
      const repeat = vi.fn(() => {
        passed.push(passesLeaveGuards(vi.fn()));
      });
      passesLeaveGuards(repeat);

      await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

      await waitFor(() => expect(repeat).toHaveBeenCalledOnce());
      expect(passed).toEqual([true]);
      // The app repeats its own change: the question is gone, and no navigation of SvelteKit is made.
      expect(screen.queryByRole('dialog')).toBeNull();
      expect(navigation.goto).not.toHaveBeenCalled();
      // The confirmed leave was for that one change: the next is asked again.
      expect(passesLeaveGuards(vi.fn())).toBe(false);
    });

    it('stays, repeats nothing and asks again for the next route change', async () => {
      render(UnsavedChangesGuard, { props: { dirty: true } });
      const repeat = vi.fn();
      passesLeaveGuards(repeat);

      await fireEvent.click(await screen.findByTestId('confirm-dialog-cancel'));

      await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      expect(repeat).not.toHaveBeenCalled();
      expect(passesLeaveGuards(vi.fn())).toBe(false);
      // The next change is not only held: its question is on screen again.
      expect(await screen.findByRole('dialog')).toBeInTheDocument();
    });

    it('keeps the target of the question when a further route change comes while it is asked', async () => {
      render(UnsavedChangesGuard, { props: { dirty: true } });
      const first = vi.fn();
      const second = vi.fn();
      passesLeaveGuards(first);

      expect(passesLeaveGuards(second)).toBe(false);
      // The further change asks nothing new: one question stands.
      expect(await screen.findAllByRole('dialog')).toHaveLength(1);
      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

      await waitFor(() => expect(first).toHaveBeenCalledOnce());
      expect(second).not.toHaveBeenCalled();
    });

    it('asks one question when two changed forms stand on the page, and Leave leaves (review R3)', async () => {
      render(UnsavedChangesGuard, { props: { dirty: true } });
      render(UnsavedChangesGuard, { props: { dirty: true } });
      const route = { current: 'plan' };
      const change = vi.fn(() => {
        if (passesLeaveGuards(change)) route.current = 'projects';
      });

      change();
      expect(route.current).toBe('plan');
      expect(await screen.findAllByTestId('unsaved-changes-dialog')).toHaveLength(1);
      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

      await waitFor(() => expect(route.current).toBe('projects'));
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
      expect(change).toHaveBeenCalledTimes(2);
    });

    it('keeps both forms when the one question is answered with Stay (review R3)', async () => {
      render(UnsavedChangesGuard, { props: { dirty: true } });
      render(UnsavedChangesGuard, { props: { dirty: true } });
      const repeat = vi.fn();
      passesLeaveGuards(repeat);

      await fireEvent.click(await screen.findByTestId('confirm-dialog-cancel'));

      await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      expect(repeat).not.toHaveBeenCalled();
    });

    it('takes its guard away with itself', () => {
      const { unmount } = render(UnsavedChangesGuard, { props: { dirty: true } });
      unmount();

      expect(passesLeaveGuards(vi.fn())).toBe(true);
    });

    it('leaves no question behind when it is unmounted while asking: the held change is dropped, the next passes', async () => {
      const { unmount } = render(UnsavedChangesGuard, { props: { dirty: true } });
      const held = vi.fn();
      expect(passesLeaveGuards(held)).toBe(false);
      await screen.findByTestId('unsaved-changes-dialog');
      const settled = vi.fn();
      navigation.goto.mockImplementation(() => Promise.resolve());

      unmount();
      await Promise.resolve();
      await Promise.resolve();

      // Nobody chose to leave: the held change does not happen by itself.
      expect(held).not.toHaveBeenCalled();
      expect(screen.queryByRole('dialog')).toBeNull();
      expect(passesLeaveGuards(settled)).toBe(true);
      expect(settled).not.toHaveBeenCalled();
    });
  });

  describe('two changed forms on SvelteKit’s path (second reading T8)', () => {
    /** @param nav the navigation every guard on the page is handed, as SvelteKit does */
    function navigateAll(nav: BeforeNavigate): void {
      for (const callback of [...navigation.callbacks]) callback(nav);
    }

    beforeEach(() => {
      navigation.goto.mockImplementation((url) => {
        const repeated = navigationTo('goto', url);
        navigation.played.push(repeated);
        navigateAll(repeated);
        return Promise.resolve();
      });
    });

    it('asks one question, and the navigation made again after Leave passes both forms', async () => {
      render(UnsavedChangesGuard, { props: { dirty: true } });
      render(UnsavedChangesGuard, { props: { dirty: true } });
      const first = navigationTo('link', TARGET);

      navigateAll(first);

      expect(first.cancel).toHaveBeenCalled();
      expect(await screen.findAllByTestId('unsaved-changes-dialog')).toHaveLength(1);
      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

      await waitFor(() => expect(navigation.goto).toHaveBeenCalledExactlyOnceWith(TARGET));
      expect(navigation.played[0].cancel).not.toHaveBeenCalled();
      await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
    });

    it('asks again for the next navigation: the leave was for the one made again', async () => {
      render(UnsavedChangesGuard, { props: { dirty: true } });
      render(UnsavedChangesGuard, { props: { dirty: true } });
      navigateAll(navigationTo('link', TARGET));
      await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));
      await waitFor(() => expect(navigation.goto).toHaveBeenCalledOnce());
      await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      const next = navigationTo('link', TARGET);

      navigateAll(next);

      expect(next.cancel).toHaveBeenCalled();
      expect(await screen.findAllByTestId('unsaved-changes-dialog')).toHaveLength(1);
    });

    it('asks again after a confirmed leave whose navigation never settles (a native load the person cancelled)', async () => {
      render(UnsavedChangesGuard, { props: { dirty: true } });
      render(UnsavedChangesGuard, { props: { dirty: true } });
      // SvelteKit hands a navigation it cannot make itself to the browser and never settles.
      navigation.goto.mockImplementation((url) => {
        const repeated = navigationTo('goto', url);
        navigation.played.push(repeated);
        navigateAll(repeated);
        return new Promise<void>(() => {});
      });
      navigateAll(navigationTo('link', TARGET));
      await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));
      await waitFor(() => expect(navigation.goto).toHaveBeenCalledOnce());
      expect(navigation.played[0].cancel).not.toHaveBeenCalled();
      await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      await Promise.resolve();

      // The page is still there with its changed forms: the next change of either kind is asked.
      expect(passesLeaveGuards(vi.fn())).toBe(false);
      await fireEvent.click(await screen.findByTestId('confirm-dialog-cancel'));
      await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      const next = navigationTo('link', TARGET);
      navigateAll(next);
      expect(next.cancel).toHaveBeenCalled();
    });

    it('holds a navigation of SvelteKit while the question of another form stands, without a second question', async () => {
      render(UnsavedChangesGuard, { props: { dirty: true } });
      render(UnsavedChangesGuard, { props: { dirty: true } });
      const repeat = vi.fn();
      // The app's own navigation asks through the first form.
      expect(passesLeaveGuards(repeat)).toBe(false);
      await screen.findByTestId('unsaved-changes-dialog');
      const further = navigationTo('link', TARGET);

      // Only the second form's callback: the one whose own question is not on screen.
      navigate(further);
      await tick();

      expect(further.cancel).toHaveBeenCalled();
      expect(screen.getAllByTestId('unsaved-changes-dialog')).toHaveLength(1);
      expect(repeat).not.toHaveBeenCalled();
    });
  });

  describe('a question that outlives its reason (second reading T11)', () => {
    it('closes when the form is saved while it stands, goes where the person asked, and asks nothing after', async () => {
      const { rerender } = render(UnsavedChangesGuard, { props: { dirty: true } });
      const repeat = vi.fn();
      passesLeaveGuards(repeat);
      await screen.findByTestId('unsaved-changes-dialog');

      // The save that was under way when the person left has ended: nothing is lost by leaving.
      await rerender({ dirty: false });

      await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      await waitFor(() => expect(repeat).toHaveBeenCalledTimes(1));
      expect(passesLeaveGuards(vi.fn())).toBe(true);
    });

    it('asks the other changed form of the page when the question closed by itself (a link)', async () => {
      const first = render(UnsavedChangesGuard, { props: { dirty: true } });
      const firstCallback = navigation.callbacks.at(-1);
      render(UnsavedChangesGuard, { props: { dirty: true } });
      const secondCallback = navigation.callbacks.at(-1);
      // Like SvelteKit, every guard of the page hears of a navigation.
      const toAll = (nav: BeforeNavigate) => {
        firstCallback?.(nav);
        secondCallback?.(nav);
      };
      navigation.goto.mockImplementation((url) => {
        const repeated = navigationTo('goto', url);
        navigation.played.push(repeated);
        toAll(repeated);
        return Promise.resolve();
      });
      toAll(navigationTo('link', TARGET));
      await screen.findByTestId('unsaved-changes-dialog');

      // The first form was saved: nobody chose to leave, so the second form is asked for itself.
      await first.rerender({ dirty: false });

      await waitFor(() => expect(navigation.played).toHaveLength(1));
      expect(navigation.played[0].cancel).toHaveBeenCalled();
      expect(await screen.findAllByTestId('unsaved-changes-dialog')).toHaveLength(1);
    });

    it('asks the other changed form of the page when the question closed by itself (store path)', async () => {
      const first = render(UnsavedChangesGuard, { props: { dirty: true } });
      render(UnsavedChangesGuard, { props: { dirty: true } });
      const route = { current: 'plan' };
      const change = vi.fn(() => {
        if (passesLeaveGuards(change)) route.current = 'projects';
      });
      change();
      await screen.findByTestId('unsaved-changes-dialog');

      // The first form was saved: nobody chose to leave, so the second form is asked for itself.
      await first.rerender({ dirty: false });

      await waitFor(() => expect(change).toHaveBeenCalledTimes(2));
      expect(route.current).toBe('plan');
      expect(await screen.findAllByTestId('unsaved-changes-dialog')).toHaveLength(1);
      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
      await waitFor(() => expect(route.current).toBe('projects'));
    });

    it('lets a form that is no route close once it is saved while its question stands', async () => {
      const { component, rerender } = render(UnsavedChangesGuard, { props: { dirty: true } });
      const closing = component.canLeave();
      await screen.findByTestId('unsaved-changes-dialog');

      await rerender({ dirty: false });

      await expect(closing).resolves.toBe(true);
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
    });
  });

  describe('closing a form that is no route', () => {
    it('answers at once for an unchanged form', async () => {
      const { component } = render(UnsavedChangesGuard, { props: { dirty: false } });

      await expect(component.canLeave()).resolves.toBe(true);
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
    });

    it('asks for a changed form and answers with the operator’s choice', async () => {
      const { component } = render(UnsavedChangesGuard, { props: { dirty: true } });

      const staying = component.canLeave();
      await fireEvent.click(await screen.findByTestId('confirm-dialog-cancel'));
      await expect(staying).resolves.toBe(false);

      const leaving = component.canLeave();
      await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));
      await expect(leaving).resolves.toBe(true);
    });
  });

  describe('the browser’s own question (WC-192)', () => {
    it('listens for the unload through the window element of the component, not in an effect', () => {
      const source = readFileSync(path.resolve(__dirname, 'UnsavedChangesGuard.svelte'), 'utf8');

      expect(source).toContain('<svelte:window onbeforeunload={');
      expect(source).not.toContain("addEventListener('beforeunload'");
      // The one effect of the guard closes a question whose form was saved; it listens to nothing.
      expect(source).not.toContain('window.onbeforeunload');
      expect(source.match(/\$effect\(/g) ?? []).toHaveLength(1);
    });

    it('asks while the form is changed, and not while it is not', async () => {
      const { rerender } = render(UnsavedChangesGuard, { props: { dirty: false } });
      const clean = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(clean);
      expect(clean.defaultPrevented).toBe(false);

      await rerender({ dirty: true });
      const changed = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(changed);
      expect(changed.defaultPrevented).toBe(true);
    });

    it('stops listening with the component', () => {
      const { unmount } = render(UnsavedChangesGuard, { props: { dirty: true } });
      unmount();

      const later = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(later);
      expect(later.defaultPrevented).toBe(false);
    });
  });

  it("lets SvelteKit's own popstate navigation pass (an entry the app did not write)", async () => {
    render(UnsavedChangesGuard, { props: { dirty: true } });
    const back = navigationTo('popstate', TARGET);

    navigate(back);

    expect(back.cancel).not.toHaveBeenCalled();
    expect(screen.queryByRole('dialog')).toBeNull();
    // A link is still asked afterwards.
    const link = navigationTo('link', TARGET);
    navigate(link);
    expect(link.cancel).toHaveBeenCalledOnce();
  });
});

describe('a step of the browser over a changed form', () => {
  /** @param position the position of the entry the browser moved to @returns its popstate event */
  function popTo(position: number | null): PopStateEvent {
    return new PopStateEvent('popstate', {
      state:
        position === null
          ? null
          : {
              path: '/x',
              [APP_MARK]: true,
              [APP_POSITION]: position,
            },
    });
  }

  beforeEach(() => {
    window.history.replaceState(null, '', '/');
    resetHistoryPosition();
    resetLeaveGuards();
    vi.restoreAllMocks();
  });

  it('takes the step back by the difference of the positions and asks, staying leaves all as it was', async () => {
    writeAddress({ route: 'overview' }, 'replace');
    writeAddress({ route: 'start' }, 'push');
    writeAddress({ route: 'settings' }, 'push');
    const go = vi.spyOn(window.history, 'go').mockImplementation(() => {});
    const adopt = vi.fn();
    render(UnsavedChangesGuard, { props: { dirty: true } });

    expect(passesBrowserStep(popTo(1), adopt)).toBe(false);
    await vi.waitFor(() => expect(go).toHaveBeenCalledWith(1));
    expect(adopt).not.toHaveBeenCalled();
    const dialog = await screen.findByTestId('unsaved-changes-dialog');
    expect(dialog).toHaveTextContent('Leave this page?');

    await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));
    await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
    expect(go).toHaveBeenCalledTimes(1);
    expect(adopt).not.toHaveBeenCalled();

    // A second Back asks again, once the browser is back on the entry of the form.
    expect(passesBrowserStep(popTo(2), adopt)).toBe(false);
    expect(passesBrowserStep(popTo(1), adopt)).toBe(false);
    await vi.waitFor(() => expect(go).toHaveBeenCalledTimes(2));
    expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
  });

  it('takes the same step once on Leave, and adopts the target entry when the browser arrives', async () => {
    writeAddress({ route: 'overview' }, 'replace');
    writeAddress({ route: 'start' }, 'push');
    const go = vi.spyOn(window.history, 'go').mockImplementation(() => {});
    const adopt = vi.fn();
    render(UnsavedChangesGuard, { props: { dirty: true } });

    passesBrowserStep(popTo(0), adopt);
    await vi.waitFor(() => expect(go).toHaveBeenCalledWith(1));
    await screen.findByTestId('unsaved-changes-dialog');
    // The restore reaches the origin before the operator answers.
    expect(passesBrowserStep(popTo(1), adopt)).toBe(false);
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    await waitFor(() => expect(go).toHaveBeenCalledWith(-1));
    expect(adopt).not.toHaveBeenCalled();

    expect(passesBrowserStep(popTo(0), adopt)).toBe(true);
    expect(adopt).toHaveBeenCalledOnce();
  });

  it('keeps the latest destination of two quick steps, takes one restore step and asks one question', async () => {
    writeAddress({ route: 'overview' }, 'replace');
    writeAddress({ route: 'projects' }, 'push');
    writeAddress({ route: 'start' }, 'push');
    const go = vi.spyOn(window.history, 'go').mockImplementation(() => {});
    const adopt = vi.fn();
    render(UnsavedChangesGuard, { props: { dirty: true } });

    passesBrowserStep(popTo(1), adopt);
    // The second press arrives before the restore step was taken: one step goes from the entry
    // the presses reached, entry 0, straight to the origin at 2.
    passesBrowserStep(popTo(0), adopt);
    expect(go).not.toHaveBeenCalled();
    expect(await screen.findAllByTestId('unsaved-changes-dialog')).toHaveLength(1);
    await vi.waitFor(() => expect(go).toHaveBeenCalledTimes(1));
    expect(go).toHaveBeenLastCalledWith(2);
    expect(passesBrowserStep(popTo(2), adopt)).toBe(false);
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    await waitFor(() => expect(go).toHaveBeenLastCalledWith(-2));
    expect(passesBrowserStep(popTo(0), adopt)).toBe(true);
    expect(adopt).toHaveBeenCalledOnce();
  });

  it('does not overshoot into forward entries when a double Back lands behind a restore step', async () => {
    writeAddress({ route: 'overview' }, 'replace');
    writeAddress({ route: 'reports' }, 'push');
    writeAddress({ route: 'start' }, 'push');
    writeAddress({ route: 'projects' }, 'push');
    writeAddress({ route: 'settings' }, 'push');
    // Back to the start: entries 3 and 4 stand ahead in its forward stack.
    await new Promise<void>((arrived) => {
      window.addEventListener('popstate', () => arrived(), { once: true });
      window.history.go(-2);
    });
    expect(positionOfState()).toBe(2);
    adoptHistoryPosition(2);
    const go = vi.spyOn(window.history, 'go').mockImplementation(() => {});
    const adopt = vi.fn();
    render(UnsavedChangesGuard, { props: { dirty: true } });

    passesBrowserStep(popTo(1), adopt);
    passesBrowserStep(popTo(0), adopt);
    await vi.waitFor(() => expect(go).toHaveBeenCalledTimes(1));
    expect(go).toHaveBeenLastCalledWith(2);
    expect(passesBrowserStep(popTo(2), adopt)).toBe(false);
    expect(go).toHaveBeenCalledTimes(1);
    await screen.findByTestId('unsaved-changes-dialog');
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    await waitFor(() => expect(go).toHaveBeenLastCalledWith(-2));
    expect(passesBrowserStep(popTo(0), adopt)).toBe(true);
    expect(adopt).toHaveBeenCalledOnce();
  });

  it('holds a background address write during the restore and applies it only to the entry it belongs to', async () => {
    writeAddress({ route: 'overview' }, 'replace');
    writeAddress({ route: 'start' }, 'push');
    const go = vi.spyOn(window.history, 'go').mockImplementation(() => {});
    const adopt = vi.fn();
    render(UnsavedChangesGuard, { props: { dirty: true } });

    expect(passesBrowserStep(popTo(0), adopt)).toBe(false);
    await vi.waitFor(() => expect(go).toHaveBeenCalledWith(1));
    // A background Changes refresh writes the changed form's address while the restore runs.
    expect(writeAddress({ route: 'settings' }, 'replace')).toBe(false);
    expect(window.history.state).toMatchObject({ path: '/start' });
    expect(currentHistoryPosition()).toBe(1);

    // The restore reaches the entry the write belonged to; the held write lands there, and Leave
    // still takes the step to overview without changing that entry's address.
    expect(passesBrowserStep(popTo(1), adopt)).toBe(false);
    expect(window.history.state).toMatchObject({ path: '/settings' });
    expect(currentHistoryPosition()).toBe(1);
    await screen.findByTestId('unsaved-changes-dialog');
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    await waitFor(() => expect(go).toHaveBeenLastCalledWith(-1));
    expect(passesBrowserStep(popTo(0), adopt)).toBe(true);
    expect(adopt).toHaveBeenCalledOnce();
  });

  it('waits for the restore before replaying a Leave confirmed while the restore runs', async () => {
    writeAddress({ route: 'overview' }, 'replace');
    writeAddress({ route: 'start' }, 'push');
    writeAddress({ route: 'settings' }, 'push');
    const go = vi.spyOn(window.history, 'go').mockImplementation(() => {});
    const adopt = vi.fn();
    render(UnsavedChangesGuard, { props: { dirty: true } });

    passesBrowserStep(popTo(1), adopt);
    passesBrowserStep(popTo(0), adopt);
    await vi.waitFor(() => expect(go).toHaveBeenCalledTimes(1));
    expect(go).toHaveBeenLastCalledWith(2);
    await screen.findByTestId('unsaved-changes-dialog');
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    // The restore is still on its way: the confirmed step is replayed only once it arrives.
    expect(go).toHaveBeenCalledTimes(1);
    expect(adopt).not.toHaveBeenCalled();

    // The restore reaches the origin at 2 and replays the confirmed step to entry 0.
    expect(passesBrowserStep(popTo(2), adopt)).toBe(false);
    await waitFor(() => expect(go).toHaveBeenLastCalledWith(-2));
    expect(adopt).not.toHaveBeenCalled();

    expect(passesBrowserStep(popTo(0), adopt)).toBe(true);
    expect(adopt).toHaveBeenCalledOnce();
  });

  it('serializes a double Back that reaches the browser after the restore step was queued', async () => {
    writeAddress({ route: 'overview' }, 'replace');
    writeAddress({ route: 'start' }, 'push');
    writeAddress({ route: 'settings' }, 'push');
    const go = vi.spyOn(window.history, 'go').mockImplementation(() => {});
    const adopt = vi.fn();
    render(UnsavedChangesGuard, { props: { dirty: true } });

    expect(passesBrowserStep(popTo(1), adopt)).toBe(false);
    await vi.waitFor(() => expect(go).toHaveBeenCalledTimes(1));
    expect(go).toHaveBeenLastCalledWith(1);
    // The second Back reaches entry 0 before the queued restore step ran: no second step is
    // queued, and the queued step's landing moves with the entry the browser is on.
    expect(passesBrowserStep(popTo(0), adopt)).toBe(false);
    expect(go).toHaveBeenCalledTimes(1);
    expect(passesBrowserStep(popTo(1), adopt)).toBe(false);
    await vi.waitFor(() => expect(go).toHaveBeenCalledTimes(2));
    expect(go).toHaveBeenLastCalledWith(1);
    expect(passesBrowserStep(popTo(2), adopt)).toBe(false);
    expect(adopt).not.toHaveBeenCalled();

    await screen.findByTestId('unsaved-changes-dialog');
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    await waitFor(() => expect(go).toHaveBeenLastCalledWith(-2));
    expect(passesBrowserStep(popTo(0), adopt)).toBe(true);
    expect(adopt).toHaveBeenCalledOnce();
  });

  it('adopts an entry without position or index when a restore cannot reach its origin', () => {
    writeAddress({ route: 'overview' }, 'replace');
    writeAddress({ route: 'start' }, 'push');
    const go = vi.spyOn(window.history, 'go').mockImplementation(() => {});
    const adopt = vi.fn();
    render(UnsavedChangesGuard, { props: { dirty: true } });

    expect(passesBrowserStep(popTo(0), adopt)).toBe(false);
    expect(passesBrowserStep(popTo(null), adopt)).toBe(true);
    expect(adopt).toHaveBeenCalledOnce();
    // The step is settled: no later Leave waits for a restore that cannot arrive.
    expect(browserStepInFlight()).toBe(false);
    expect(go).not.toHaveBeenCalled();
  });

  it.each([
    ['Back to', { route: 'reports' }, { route: 'start' }, 0, 1],
    ['Forward from', { route: 'start' }, { route: 'reports' }, 1, -1],
  ] as const)(
    'asks at %s the entry a load opened on',
    async (_step, opened, pushed, target, restores) => {
      // The load opened on an entry whose address the bar shows already: the app writes nothing.
      window.history.replaceState({ __sveltekit: {} }, '', `/${opened.route}`);
      resetHistoryPosition();
      writeAddress(opened, 'replace');
      const first = window.history.state as unknown;
      writeAddress(pushed, 'push');
      const second = window.history.state as unknown;
      if (target === 1) {
        window.history.replaceState(first, '', `/${opened.route}`);
        adoptHistoryPosition(positionOfState(first));
      }
      const go = vi.spyOn(window.history, 'go').mockImplementation(() => {});
      const adopt = vi.fn();
      render(UnsavedChangesGuard, { props: { dirty: true } });

      const event = new PopStateEvent('popstate', { state: target === 0 ? first : second });
      expect(passesBrowserStep(event, adopt)).toBe(false);

      await vi.waitFor(() => expect(go).toHaveBeenCalledWith(restores));
      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
      expect(adopt).not.toHaveBeenCalled();
    },
  );

  it.each([
    ['its guard goes', 'unmount'],
    ['the person stays', 'stay'],
  ])('finishes the way back of a step when %s before it arrived', async (_case, how) => {
    writeAddress({ route: 'overview' }, 'replace');
    writeAddress({ route: 'start' }, 'push');
    const go = vi.spyOn(window.history, 'go').mockImplementation(() => {});
    const adopt = vi.fn();
    const { unmount } = render(UnsavedChangesGuard, { props: { dirty: true } });

    expect(passesBrowserStep(popTo(0), adopt)).toBe(false);
    if (how === 'unmount') {
      unmount();
      await tick();
    } else {
      await fireEvent.click(await screen.findByTestId('confirm-dialog-cancel'));
    }

    await vi.waitFor(() => expect(go).toHaveBeenCalledWith(1));
    // The address is the page's own again only once the browser is back on its entry.
    expect(browserStepInFlight()).toBe(true);
    expect(passesBrowserStep(popTo(1), adopt)).toBe(false);
    expect(browserStepInFlight()).toBe(false);
    expect(go).toHaveBeenCalledTimes(1);
    expect(adopt).not.toHaveBeenCalled();
  });

  it('leaves an unchanged form without a question', () => {
    writeAddress({ route: 'overview' }, 'replace');
    writeAddress({ route: 'start' }, 'push');
    const go = vi.spyOn(window.history, 'go').mockImplementation(() => {});
    const adopt = vi.fn();
    render(UnsavedChangesGuard, { props: { dirty: false } });

    expect(passesBrowserStep(popTo(0), adopt)).toBe(true);
    expect(adopt).toHaveBeenCalledOnce();
    expect(go).not.toHaveBeenCalled();
    expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
  });

  it('leaves a step to an entry the app did not write unasked', () => {
    adoptHistoryPosition(2);
    const adopt = vi.fn();
    render(UnsavedChangesGuard, { props: { dirty: true } });

    expect(passesBrowserStep(popTo(null), adopt)).toBe(true);
    expect(adopt).toHaveBeenCalledOnce();
    expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
  });

  it('goes on to the step when the form is saved while the question stands', async () => {
    writeAddress({ route: 'overview' }, 'replace');
    writeAddress({ route: 'start' }, 'push');
    const go = vi.spyOn(window.history, 'go').mockImplementation(() => {});
    const adopt = vi.fn();
    const { rerender } = render(UnsavedChangesGuard, { props: { dirty: true } });

    passesBrowserStep(popTo(0), adopt);
    await screen.findByTestId('unsaved-changes-dialog');
    await vi.waitFor(() => expect(go).toHaveBeenCalledWith(1));
    await rerender({ dirty: false });
    await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
    // The confirmed step waits for the restore to reach the origin.
    expect(go).toHaveBeenLastCalledWith(1);
    expect(passesBrowserStep(popTo(1), adopt)).toBe(false);

    await waitFor(() => expect(go).toHaveBeenLastCalledWith(-1));
    expect(passesBrowserStep(popTo(0), adopt)).toBe(true);
    expect(adopt).toHaveBeenCalledOnce();
  });
});
