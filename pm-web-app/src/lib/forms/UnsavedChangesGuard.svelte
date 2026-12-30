<script lang="ts">
  import type { Snippet } from 'svelte';
  import { beforeNavigate, goto } from '$app/navigation';
  import ConfirmDialog from '../components/ConfirmDialog.svelte';
  import { t } from '../i18n';
  import { createUnsavedChangesGuard, registerLeaveGuard } from './index';

  /**
   * The unsaved-changes guard of one form (components-fields.adoc, Submitting).
   *
   * A route change while the form holds unsaved changes is cancelled and asked through a
   * ConfirmDialog with the catalogue's texts: leaving repeats the navigation, which passes unasked
   * once, and staying keeps the page; while the question is on screen a further route change is
   * cancelled and the question keeps its target. The app changes most of its routes itself, without
   * a navigation of SvelteKit (`pushRoute` of the runtime store): the mounted guard registers
   * itself, and such a change asks it the same way and is repeated on _Leave_. The browser's Back
   * and Forward are never asked. The shell adopts the address in its own `popstate` listener
   * (`routes/+layout.svelte`), whatever this guard answers, so the view and its form go with the
   * event; for an entry SvelteKit made itself (the first load, a plain link) SvelteKit also runs a
   * navigation of type `popstate`, which this guard lets pass: cancelling it makes SvelteKit step
   * the history back, the shell adopts that too, and the question would stand over a form that
   * was mounted anew and is empty. A guard unmounted while its question is on screen closes the question as _Stay_: nobody
   * chose to leave. A reload, a closed tab or a link that unloads the
   * page is asked through the browser's own `beforeunload` prompt, which no page can word. The
   * guard asks whenever `dirty` holds, so the form tells it nothing when it submits: `dirty` is
   * measured against the last successful save.
   */
  interface Props {
    /** Whether the form holds changes that are not saved. */
    dirty: boolean;
    /** The form the guard watches. */
    children?: Snippet;
  }

  let { dirty, children }: Props = $props();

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

  /** @param leave whether the operator chose to leave the page */
  function settle(leave: boolean): void {
    open = false;
    const resolve = answer;
    answer = UNASKED;
    resolve(leave);
  }

  beforeNavigate((navigation) => {
    // Unloading the page (reload, closed tab, a link to another site) is asked by the browser's own
    // prompt, which the beforeunload listener below raises.
    if (navigation.willUnload || !navigation.to) return;
    // Back and Forward are not asked: the shell adopts their address whatever is answered here.
    if (navigation.type === 'popstate') return;
    if (open) {
      // One question at a time: a further navigation while it is on screen (a second link) is
      // cancelled and the open question keeps its target.
      navigation.cancel();
      return;
    }
    if (!guard.shouldAsk()) return;
    navigation.cancel();
    const target = navigation.to.url;
    void guard.canLeave().then((leave) => {
      if (!leave) return;
      // Only the repeated navigation passes unasked; once it has settled, the guard asks again.
      guard.allowLeave();
      void goto(target)
        .finally(() => guard.endLeave())
        .catch(STAYED);
    });
  });

  /** @param event the browser's beforeunload */
  function handleBeforeUnload(event: BeforeUnloadEvent): void {
    guard.handleBeforeUnload(event);
  }

  $effect(() => {
    window.addEventListener('beforeunload', handleBeforeUnload);
    return () => window.removeEventListener('beforeunload', handleBeforeUnload);
  });

  // The app's own route changes ask the guard while its form is mounted.
  $effect(() => {
    const unregister = registerLeaveGuard({ guard, asking: () => open });
    return () => {
      unregister();
      // A question still on screen goes with its form, answered as Stay.
      settle(false);
    };
  });
</script>

{@render children?.()}

<ConfirmDialog
  {open}
  title={$t('web.form.unsaved.title')}
  consequences={[$t('web.form.unsaved.body')]}
  actionLabel={$t('web.form.unsaved.leave')}
  cancelLabel={$t('web.form.unsaved.stay')}
  testid="unsaved-changes-dialog"
  onConfirm={() => settle(true)}
  onClose={() => settle(false)}
/>
