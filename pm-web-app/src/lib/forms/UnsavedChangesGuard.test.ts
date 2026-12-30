import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/svelte';
import type * as AppNavigation from '$app/navigation';
import UnsavedChangesGuard from './UnsavedChangesGuard.svelte';
import { passesLeaveGuards } from './index';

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

  it("does not cancel the browser's Back or Forward: the shell adopts their address whatever is answered", async () => {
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

  describe("the app's own route changes, which no navigation of SvelteKit carries", () => {
    it('holds the change back, asks through the dialog and repeats it once on Leave', async () => {
      render(UnsavedChangesGuard, { props: { dirty: true } });
      const change = vi.fn();

      expect(passesLeaveGuards(change)).toBe(false);

      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
      // A further change while the question is on screen is held back and asks nothing new.
      expect(passesLeaveGuards(vi.fn())).toBe(false);
      expect(screen.getAllByRole('dialog')).toHaveLength(1);

      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

      await waitFor(() => expect(change).toHaveBeenCalledOnce());
      expect(screen.queryByRole('dialog')).toBeNull();
      expect(navigation.goto).not.toHaveBeenCalled();
    });

    it('keeps the page on Stay and asks again at the next change', async () => {
      render(UnsavedChangesGuard, { props: { dirty: true } });
      const change = vi.fn();
      passesLeaveGuards(change);

      await fireEvent.click(await screen.findByTestId('confirm-dialog-cancel'));

      await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
      expect(change).not.toHaveBeenCalled();
      expect(passesLeaveGuards(change)).toBe(false);
      expect(await screen.findByRole('dialog')).toBeInTheDocument();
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

    it('lets the change pass on a clean form and once the guard is gone', () => {
      const { unmount } = render(UnsavedChangesGuard, { props: { dirty: false } });
      expect(passesLeaveGuards(vi.fn())).toBe(true);
      unmount();

      const gone = render(UnsavedChangesGuard, { props: { dirty: true } });
      gone.unmount();

      expect(passesLeaveGuards(vi.fn())).toBe(true);
    });
  });
});
