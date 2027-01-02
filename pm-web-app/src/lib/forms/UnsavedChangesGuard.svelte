<script lang="ts">
  import { onMount, type Snippet } from 'svelte';
  import { beforeNavigate, goto } from '$app/navigation';
  import ConfirmDialog from '../components/ConfirmDialog.svelte';
  import { t } from '../i18n';
  import {
    confirmLeaveTo,
    createUnsavedChangesGuard,
    endConfirmedLeave,
    leaveQuestionStands,
    registerLeaveGuard,
    takesConfirmedLeave,
  } from './index';

  /**
   * The unsaved-changes guard of one form (components-fields.adoc, Submitting).
   *
   * A route change while the form holds unsaved changes is cancelled and asked through a
   * ConfirmDialog with the catalogue's texts: leaving repeats the navigation, which passes unasked
   * once, and staying keeps the page; while a question is on screen, this form's or another's, a
   * further route change is cancelled and the question keeps its target, and a leave that was
   * confirmed passes every form of the page. The app changes most of its routes itself, without
   * a navigation of SvelteKit (`pushRoute` of the runtime store): the mounted guard registers
   * itself, and such a change asks it the same way and is repeated on _Leave_. The browser's Back
   * and Forward over an entry the app showed ask the same mounted guards through their positions
   * (`passesBrowserStep` in `forms/index.ts`): the step is taken back by the difference of the
   * positions, the question asks, _Stay_ leaves page, address, text and history as they were and
   * _Leave_ takes the same step once. A step to an entry the app never showed (no position) is
   * never asked. SvelteKit runs a navigation of type `popstate` for an entry it made itself (the
   * first load, a plain link) only once the position let the step pass: the layout keeps a held
   * step from the router, so this guard never asks a second time. A guard
   * unmounted while its question is on screen closes the question as _Stay_: nobody chose to leave. A question whose form is saved, or its text dropped, while it stands closes and
   * the change it held goes on: nothing is left to ask about. Closing a form that is no route of its own (a dialog, a
   * step of the same view) asks through `canLeave`, and the question then names what is left
   * (`closes`), not a page. A reload, a closed tab or a link that unloads the
   * page is asked through the browser's own `beforeunload` prompt, which no page can word. The
   * guard asks whenever `dirty` holds, so the form tells it nothing when it submits: `dirty` is
   * measured against the last successful save.
   */
  interface Props {
    /** Whether the form holds changes that are not saved. */
    dirty: boolean;
    /**
     * Whether closing just this form (`canLeave`) loses what `dirty` holds. Left out, the same as
     * `dirty`: a route change always asks while `dirty` holds. A view that also guards words that
     * wait for another form keeps `dirty` true for leaving the page while its own form is clean.
     */
    dirtyWhenClosing?: boolean;
    /**
     * What `canLeave` leaves: the dialogue the form stands in, or the step that goes on without
     * what was typed. A route change always leaves the page, whatever this says.
     */
    closes?: Left;
    /** The form the guard watches. */
    children?: Snippet;
  }

  /** What a question is about: the page, a dialogue, or a step of the same view. */
  type Left = 'page' | 'dialogue' | 'step';

  let { dirty, dirtyWhenClosing, closes = 'page', children }: Props = $props();

  /** What the question on screen is about. */
  let left = $state<Left>('page');

  /** Whether the question is on screen. */
  let open = $state(false);
  /** Nothing to settle: no question is on screen. */
  const UNASKED = (): void => {};
  /** Settles the question that is on screen, with `true` to leave. */
  let answer: (leave: boolean) => void = UNASKED;
  /** A repeated navigation that failed leaves the page as it is, and the guard asks again. */
  const STAYED = (): void => {};

  const guard = createUnsavedChangesGuard({
    isDirty: () => dirty,
    ask: () =>
      new Promise<boolean>((resolve) => {
        answer = resolve;
        open = true;
      }),
  });

  /** The guard as a route change asks it: its question is then about the page. */
  const routeGuard = {
    shouldAsk: () => guard.shouldAsk(),
    canLeave: (): Promise<boolean> => {
      left = 'page';
      return guard.canLeave();
    },
  };

  /** @param leave whether the operator chose to leave the page */
  function settle(leave: boolean): void {
    open = false;
    const resolve = answer;
    answer = UNASKED;
    resolve(leave);
  }

  beforeNavigate((navigation) => {
    // Unloading the page (reload, closed tab, a link to another site) is asked by the browser's own
    // prompt, which the window's `onbeforeunload` below raises.
    if (navigation.willUnload || !navigation.to) return;
    // A popstate navigation reaches the router only after passesBrowserStep let the step pass: it
    // was asked there, once, and a held one never gets here.
    if (navigation.type === 'popstate') return;
    // A leave the operator confirmed, in this form or in another of the page, is not asked again.
    if (takesConfirmedLeave(navigation.to.url)) {
      // The form that asked gives up the leave it was allowed; another form has none to give up.
      guard.shouldAsk();
      return;
    }
    if (leaveQuestionStands()) {
      // One question at a time, over every form of the page: a further navigation while one is on
      // screen (a second link) is cancelled and the open question keeps its target.
      navigation.cancel();
      return;
    }
    if (!guard.shouldAsk()) return;
    navigation.cancel();
    const target = navigation.to.url;
    void routeGuard.canLeave().then((leave) => {
      if (!leave) return;
      if (!dirty) {
        // The question closed because the form is no longer changed: nobody chose to leave, so
        // the navigation is made again as a new one, and another changed form of the page is asked.
        void goto(target).catch(STAYED);
        return;
      }
      // Only the repeated navigation passes unasked; once it has settled, the guard asks again.
      guard.allowLeave();
      confirmLeaveTo(target);
      void goto(target)
        .finally(() => {
          guard.endLeave();
          endConfirmedLeave();
        })
        .catch(STAYED);
    });
  });

  // The app's own route changes ask the guard while its form is mounted.
  onMount(() => {
    const unregister = registerLeaveGuard({ guard: routeGuard, asking: () => open });
    return () => {
      unregister();
      // A question still on screen goes with its form, answered as Stay.
      settle(false);
    };
  });

  // A question whose form is no longer changed while it stands (saved, or its text dropped by the
  // view) has nothing left to ask about: it closes, and the change it held goes on, because
  // nothing is lost by it any more. A save that was under way
  // when the person left would otherwise keep them on the page without a word.
  $effect(() => {
    if (!dirty && open) settle(true);
  });

  /**
   * Asks before a changed form is closed where closing is no route change (a dialog, a step of
   * the same view).
   *
   * @param act what the act leaves, where it is another thing than closing the form: an act that
   *   goes on over everything the page holds asks as a step, whatever the form itself holds
   * @returns a promise of `true` when the form may close: it is unchanged, or the operator chose
   *          to leave; of `false` while the question is already on screen
   */
  export function canLeave(act?: 'step'): Promise<boolean> {
    if (leaveQuestionStands()) return Promise.resolve(false);
    // Closing this form loses only what it holds itself, never words waiting for another form.
    if (!(act ? dirty : (dirtyWhenClosing ?? dirty))) return Promise.resolve(true);
    left = act ?? closes;
    return guard.canLeave();
  }
</script>

<!-- The browser's own question for a reload or a closed tab: asked only while the form is changed. -->
<svelte:window onbeforeunload={(event) => guard.handleBeforeUnload(event)} />

{@render children?.()}

<ConfirmDialog
  {open}
  title={$t('web.form.unsaved.title', { left })}
  consequences={[$t('web.form.unsaved.body', { left })]}
  actionLabel={$t('web.form.unsaved.leave', { left })}
  cancelLabel={$t('web.form.unsaved.stay', { left })}
  testid="unsaved-changes-dialog"
  onConfirm={() => settle(true)}
  onClose={() => settle(false)}
/>
