/**
 * The shape of a form (components-fields.adoc, One Form Shape, Checking and Errors, Submitting).
 *
 * Every form is a <form>. A form with a submit button is submitted by Enter in a one-line field
 * through the browser's own submission, which never fires for the Enter that confirms an IME
 * composition; `createFormKeyboard` gives the same to a form that listens itself. Ctrl+Enter
 * (Cmd+Enter) submits a text area. Format and range are checked on blur and submit (never on
 * input). The unsaved-changes guard asks before a route change, a close or a reload while the form
 * is changed.
 */

import { derived, writable } from 'svelte/store';
import { t } from '../i18n';
import {
  adoptHistoryPosition,
  applyDeferredAddressWrite,
  currentHistoryIndex,
  currentHistoryPosition,
  discardDeferredAddressWrite,
  indexOfState,
  positionOfState,
  setAddressWriteGuard,
} from '../navigation/history';

/**
 * Finds the control of the first invalid field: the element that carries the field key as its
 * name, its id or its test id, the first in document order inside the form that was submitted.
 * Two forms of one page may hold a field of the same key, so the lookup never leaves that form;
 * only a submit that names no form looks through the page.
 *
 * A field key is the operator's data, not a CSS identifier: `2fa`, `a.b` and `a"b` are ordinary
 * keys. A selector built from them unescaped either throws (`a"b`, and `2fa` as an id) before the
 * error is shown, or silently matches another element (`#a.b` is the id `a` with the class `b`).
 * The lookup compares the attributes themselves, so no key can break it and no escaping is needed.
 *
 * @param key the field's key
 * @param within the form that was submitted
 * @returns the control, or null when nothing carries the key
 */
function controlForKey(key: string, within: ParentNode): HTMLElement | null {
  const candidates = within.querySelectorAll<HTMLElement>('[name], [id], [data-testid]');
  for (const candidate of candidates) {
    if (
      candidate.getAttribute('name') === key ||
      candidate.id === key ||
      candidate.dataset.testid === key
    ) {
      return candidate;
    }
  }
  return null;
}

/** The keyboard listeners of one one-line form, attached to the form element itself. */
export interface FormKeyboard {
  /** The form's `keydown` listener: Enter submits. */
  keydown: (e: KeyboardEvent) => void;
  /** The form's `keyup` listener: ends the window of a composition's confirming Enter. */
  keyup: () => void;
  /** The form's `compositionend` listener: opens the window of a composition's confirming Enter. */
  compositionend: () => void;
}

/**
 * Keyboard listeners for a one-line form: Enter submits.
 *
 * The Enter that confirms an IME composition only ends the composition, and an Enter on a checkbox
 * or radio is not a submit: neither submits the form. Browsers order the confirming Enter
 * differently: Chromium and Firefox fire its `keydown` with `isComposing` set and `compositionend`
 * after it, Safari fires `compositionend` first and the `keydown` with `isComposing` cleared. So a
 * `compositionend` marks the composition as just ended: the next Enter `keydown` is the confirming
 * one and does not submit, and the next `keyup` or other key ends the mark, so in the Chromium order
 * (whose confirming `keydown` came before `compositionend`) the next genuine Enter submits.
 *
 * @param onSubmit called for an Enter that submits
 * @returns the listeners to attach to the form's `keydown`, `keyup` and `compositionend`
 */
export function createFormKeyboard(onSubmit: () => void): FormKeyboard {
  /** Whether a composition has just ended and the Enter that may have confirmed it is still due. */
  let compositionJustEnded = false;
  return {
    keydown(e: KeyboardEvent): void {
      const confirmsComposition = compositionJustEnded;
      compositionJustEnded = false;
      if (e.key !== 'Enter' || e.isComposing || confirmsComposition) return;
      const target = e.target as HTMLElement | null;
      if (target?.tagName === 'TEXTAREA' || target?.tagName === 'BUTTON') return;
      if (
        target instanceof HTMLInputElement &&
        (target.type === 'checkbox' || target.type === 'radio')
      ) {
        return;
      }
      e.preventDefault();
      onSubmit();
    },
    keyup(): void {
      compositionJustEnded = false;
    },
    compositionend(): void {
      compositionJustEnded = true;
    },
  };
}

/**
 * Keyboard handler for text areas: Ctrl+Enter (and Cmd+Enter on Mac) submits. Plain Enter adds a line,
 * and the Enter that confirms an IME composition (`isComposing`) never submits.
 */
export function handleTextAreaKeyDown(e: KeyboardEvent, onSubmit: () => void): void {
  if (e.isComposing) return;
  if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) {
    e.preventDefault();
    onSubmit();
  }
}

export interface FieldConfig<T = unknown> {
  initial: T;
  required?: boolean;
  requiredReason?: string;
  validate?: (value: T) => string | null | undefined;
}

export interface FormConfig<T extends Record<string, unknown>> {
  fields: {
    [K in keyof T]: FieldConfig<T[K]>;
  };
  onSubmit?: (values: T) => void | Promise<void>;
}

/** What a form holds at one moment: the values as typed and the errors its checks produced. */
export interface FormState<T extends Record<string, unknown>> {
  values: T;
  errors: Record<string, string | null>;
}

/**
 * @param val a field value
 * @returns whether a required field holding it counts as empty
 */
function isEmptyValue(val: unknown): boolean {
  return val === null || val === undefined || (typeof val === 'string' && val.trim() === '');
}

/**
 * Stands for the catalogue's default required reason in the errors a form holds. It is resolved
 * only when the errors are read, so a shown error follows the locale the screen shows then.
 */
const DEFAULT_REQUIRED_REASON = Symbol('web.form.required');

/** The catalogue key of the default required reason. */
const REQUIRED_REASON_KEY = 'web.form.required';

/** An error as a form holds it: a message, the unresolved default required reason, or none. */
type HeldError = string | typeof DEFAULT_REQUIRED_REASON | null;

/** The catalogue lookup of the active locale, as the `t` store hands it. */
type Translate = (key: string) => string;

/**
 * @param field the field's configuration
 * @returns the reason a required-empty field names: its own, or the catalogue's default, unresolved
 */
function heldRequiredReasonOf(
  field: Pick<FieldConfig, 'requiredReason'>,
): string | typeof DEFAULT_REQUIRED_REASON {
  return field.requiredReason ?? DEFAULT_REQUIRED_REASON;
}

/**
 * @param error an error as the form holds it
 * @param translate the catalogue lookup of the locale the screen shows
 * @returns the error as a reader shows it
 */
function resolveError(error: HeldError, translate: Translate): string | null {
  return error === DEFAULT_REQUIRED_REASON ? translate(REQUIRED_REASON_KEY) : error;
}

/**
 * @param errors the errors as the form holds them
 * @param translate the catalogue lookup of the locale the screen shows
 * @returns the errors as a reader shows them
 */
function resolveErrors(
  errors: Record<string, HeldError>,
  translate: Translate,
): Record<string, string | null> {
  const resolved: Record<string, string | null> = {};
  for (const [key, error] of Object.entries(errors)) {
    resolved[key] = resolveError(error, translate);
  }
  return resolved;
}

/**
 * Manages form state, blur checking, required-empty reason, and first invalid focus.
 *
 * The values and errors are held in a store the form exposes with `subscribe`, so a component that
 * reads it re-renders on input, blur, submit and a finished save. A shown catalogue reason is read in
 * the active locale whenever the errors are read, so it follows a language switch; the store follows
 * the locale only while it has a subscriber. A submit whose save succeeded makes the submitted values
 * the new baseline `isDirty` compares against.
 */
export function createForm<T extends Record<string, unknown>>(config: FormConfig<T>) {
  const fields = config.fields;
  const values = {} as T;
  const errors: Record<string, HeldError> = {};

  for (const [key, fieldConfig] of Object.entries(fields)) {
    values[key as keyof T] = (fieldConfig as FieldConfig<T[keyof T]>).initial;
  }

  let baseline: T = { ...values };
  /** The number of the latest save handed to `onSubmit`. */
  let latestSave = 0;
  /** The number of the newest save that has succeeded; only a newer success moves the baseline. */
  let appliedSave = 0;
  const held = writable<{ values: T; errors: Record<string, HeldError> }>({
    values: { ...values },
    errors: { ...errors },
  });
  const state = derived(
    [held, t],
    ([$held, $t]): FormState<T> => ({
      values: $held.values,
      errors: resolveErrors($held.errors, $t),
    }),
  );

  /** Hands the current values and errors to every subscriber. */
  function publish(): void {
    held.set({ values: { ...values }, errors: { ...errors } });
  }

  function validateFieldValue(key: string, val: unknown): HeldError {
    const f = fields[key as keyof T];
    if (!f) return null;
    if (f.required && isEmptyValue(val)) {
      return heldRequiredReasonOf(f);
    }
    if (f.validate) {
      return (f.validate as (value: unknown) => string | null | undefined)(val) ?? null;
    }
    return null;
  }

  function onFieldInput(field: keyof T & string, val: unknown): void {
    values[field] = val as T[keyof T & string];
    if (errors[field] && !validateFieldValue(field, val)) {
      errors[field] = null;
    }
    publish();
  }

  function onFieldBlur(field: keyof T & string): void {
    errors[field] = validateFieldValue(field, values[field]);
    publish();
  }

  /**
   * Values are compared by identity (`Object.is`), so a field value is replaced, never mutated: a
   * caller that changes an array or an object field in place and reports the same reference through
   * `onFieldInput` is not seen as a change. Every field this repository passes through a form is a
   * scalar.
   *
   * @returns whether a value differs from the one the form started with or last submitted
   */
  function isDirty(): boolean {
    return Object.keys(fields).some((key) => !Object.is(values[key], baseline[key]));
  }

  /**
   * Checks every field and, when all pass, hands the values to `onSubmit`. The values become the
   * baseline `isDirty` compares against only once the save has succeeded: while an async save is
   * pending and after a save that rejects or throws, the form stays dirty, so the unsaved-changes
   * guard still asks. Of saves that overlap, the newest one that has succeeded holds the baseline,
   * whatever order they resolve in: an older save that succeeds first moves the baseline to its
   * values (the values typed since stay dirty), and it stays there when a newer save fails; an
   * older save that succeeds after a newer one has succeeded leaves the baseline alone.
   *
   * @param within the form that was submitted, where the first invalid field is looked for; left
   *          out, the page
   * @returns a promise of `false` for a refused submit (the first invalid field takes the focus),
   *          of `true` once the save has succeeded, superseded or not; it rejects with the error of
   *          a failed save
   */
  async function submit(within?: ParentNode | null): Promise<boolean> {
    let firstInvalid: string | null = null;

    for (const key of Object.keys(fields)) {
      const err = validateFieldValue(key, values[key as keyof T]);
      errors[key] = err;
      if (err && !firstInvalid) {
        firstInvalid = key;
      }
    }

    if (firstInvalid) {
      if (typeof document !== 'undefined') {
        controlForKey(firstInvalid, within ?? document)?.focus();
      }
      publish();
      return false;
    }

    const submitted = { ...values };
    const sequence = ++latestSave;
    publish();
    // onSubmit gets its own copy: one that keeps and changes its argument never moves the baseline.
    await config.onSubmit?.({ ...submitted });
    // A success moves the baseline only when no newer save has succeeded yet: an older success
    // resolving after a newer one never moves the baseline back to the values that one replaced.
    if (sequence > appliedSave) {
      appliedSave = sequence;
      baseline = submitted;
    }
    publish();
    return true;
  }

  /**
   * Shows other values as the ones the form holds unchanged: the values a read of the record
   * brought, or, without an argument, the ones it started with or last saved. The errors go with
   * the values they belonged to, and a save still on its way no longer moves the baseline.
   *
   * @param next the values the record holds now; left out, the baseline itself is shown again
   */
  function reset(next?: Partial<T>): void {
    if (next) {
      baseline = { ...baseline, ...next };
      appliedSave = latestSave;
    }
    for (const key of Object.keys(fields)) {
      values[key as keyof T] = baseline[key as keyof T];
      errors[key] = null;
    }
    publish();
  }

  return {
    subscribe: state.subscribe,
    reset,
    onFieldInput,
    onFieldBlur,
    isDirty,
    submit,
  };
}

export interface UnsavedChangesGuardOptions {
  /** Whether the form holds changes that are not saved. */
  isDirty: () => boolean;
  /** Asks the operator whether to leave anyway; resolves `true` to leave, `false` to stay. */
  ask: () => Promise<boolean>;
}

/**
 * Guards against losing unsaved changes on navigation, closing or reload.
 *
 * Whether to ask is the form's own dirty state, read at each navigation: a form is dirty while a
 * value differs from the one last saved, and a successful submit moves that baseline itself, so a
 * submit never tells the guard anything and edits made while a save is pending are still asked for.
 * A route change asks through the caller's `ask` (the view's ConfirmDialog); a reload or a closed
 * tab is asked through the browser's own `beforeunload` prompt.
 *
 * The one thing the guard holds is a confirmed leave: `allowLeave()` lets the very next route check
 * pass unasked — the navigation the confirmed leave repeats — and that check consumes it; `endLeave()`
 * withdraws it once that navigation has settled, so a leave that did not happen never lets a later
 * navigation through. A `beforeunload` is not a route check and leaves the confirmed leave alone.
 */
export function createUnsavedChangesGuard(options: UnsavedChangesGuardOptions) {
  const { ask } = options;
  let leaving = false;

  /** @returns whether this navigation is to be asked for; consumes a confirmed leave */
  function shouldAsk(): boolean {
    if (leaving) {
      leaving = false;
      return false;
    }
    return options.isDirty();
  }

  return {
    shouldAsk,

    /** Lets the next navigation pass unasked: the operator confirmed leaving. */
    allowLeave(): void {
      leaving = true;
    },

    /** Withdraws a confirmed leave the next navigation has not consumed. */
    endLeave(): void {
      leaving = false;
    },

    async canLeave(): Promise<boolean> {
      if (!shouldAsk()) return true;
      return ask();
    },

    /**
     * Asks through the browser's prompt whenever the form is dirty. An unload is a departure of its
     * own, so it neither uses nor consumes a confirmed leave: that stays for the route change it
     * repeats.
     */
    handleBeforeUnload(e: BeforeUnloadEvent): void {
      if (!options.isDirty()) return;
      e.preventDefault();
    },
  };
}

/** One mounted guard, as the app's own navigation asks it. */
export interface MountedLeaveGuard {
  /** The guard of the form. */
  guard: Pick<ReturnType<typeof createUnsavedChangesGuard>, 'shouldAsk' | 'canLeave'>;
  /** Whether the guard's question is on screen. */
  asking: () => boolean;
}

/**
 * The guards of the forms that are mounted. The app changes its route itself (`pushRoute` writes
 * the address with `history.pushState`), so no navigation of SvelteKit runs and `beforeNavigate`
 * never hears of it: the route change asks the guards here instead.
 */
const mountedLeaveGuards = new Set<MountedLeaveGuard>();

/** Whether a route change the operator confirmed is being repeated: it passes every check. */
let repeatingConfirmedLeave = false;

/**
 * Registers the guard of a mounted form for the app's own route changes.
 *
 * @param mounted the guard and whether its question is on screen
 * @returns the function that takes it out again, for the form's unmount
 */
export function registerLeaveGuard(mounted: MountedLeaveGuard): () => void {
  mountedLeaveGuards.add(mounted);
  return () => {
    mountedLeaveGuards.delete(mounted);
  };
}

/** The position of the browser step whose question stands, or `null` when no step waits. */
let pendingStepTarget: number | null = null;
/** The position a step taken back by the guard returns to; its popstate adopts nothing. */
let restoringTo: number | null = null;
/** Whether the browser step the operator confirmed is being taken. */
let takingStep = false;
/** Whether the confirmed step waits for the restore to reach the entry it returns to. */
let replayAfterRestore = false;
/** Whether a relative restore step this guard queued is still on its way through the browser. */
let restoreGoPending = false;
/** The relative step the guard queued to restore the origin entry. */
let restoreStepDelta = 0;
/** The history index the queued restore step reaches when no other traversal runs before it. */
let restoreStepExpectedIndex: number | null = null;
/** The history index of the entry the restore last saw the browser on. */
let restoreReachedIndex: number | null = null;
/** The pending tick that takes one restore step once the browser's own traversals settled. */
let restoreTimer: ReturnType<typeof setTimeout> | null = null;

/** Forgets the queued restore step whose target was reached or is no longer waited for. */
function clearRestore(): void {
  if (restoreTimer !== null) {
    clearTimeout(restoreTimer);
    restoreTimer = null;
  }
  restoreGoPending = false;
  restoreStepDelta = 0;
  restoreStepExpectedIndex = null;
  restoreReachedIndex = null;
}

/** Forgets the mounted guards and a leave being repeated, for a test that starts another page. */
export function resetLeaveGuards(): void {
  mountedLeaveGuards.clear();
  repeatingConfirmedLeave = false;
  confirmedTarget = null;
  pendingStepTarget = null;
  restoringTo = null;
  takingStep = false;
  replayAfterRestore = false;
  clearRestore();
  discardDeferredAddressWrite();
}

/**
 * @returns whether the question of a mounted guard is on screen: a page asks one question, however
 *          many of its forms are changed
 */
export function leaveQuestionStands(): boolean {
  for (const mounted of mountedLeaveGuards) {
    if (mounted.asking()) return true;
  }
  return false;
}

/**
 * @returns whether a route change of the app the operator confirmed is being repeated right now:
 *          no guard asks then
 */
export function leaveIsRepeated(): boolean {
  return repeatingConfirmedLeave;
}

/** The address of a navigation of the router the operator confirmed, until that navigation came. */
let confirmedTarget: string | null = null;

/**
 * Notes that the operator confirmed leaving for a navigation of the router (SvelteKit's `goto`),
 * which is made again right after.
 *
 * @param target the address the navigation leads to
 */
export function confirmLeaveTo(target: URL): void {
  confirmedTarget = target.href;
}

/** Withdraws a confirmation whose navigation has settled or failed without being asked about. */
export function endConfirmedLeave(): void {
  confirmedTarget = null;
}

/**
 * Whether a navigation of the router is the one the operator confirmed: every guard of the page
 * then lets it pass. The confirmation ends with the turn in which the first guard was asked, so
 * all guards of the page see it and no later navigation does; it does not wait for the navigation
 * to settle, which one handed to the browser never does.
 *
 * @param target the address the navigation leads to
 * @returns `true` for the confirmed navigation
 */
export function takesConfirmedLeave(target: URL): boolean {
  if (confirmedTarget === null) return false;
  const confirmed = confirmedTarget === target.href;
  queueMicrotask(() => {
    confirmedTarget = null;
  });
  return confirmed;
}

/**
 * Makes a held route change again. It runs after the answer, with no caller left to hear of a
 * failure, which is reported here instead of ending as a rejection nobody handles.
 *
 * @param repeat the route change to make again
 */
function repeatReporting(repeat: () => void): void {
  try {
    repeat();
  } catch (error_: unknown) {
    console.error('[forms] the route change repeated after its question failed', error_);
  }
}

/**
 * Asks the mounted guards before the app changes its route.
 *
 * A form with unsaved changes holds the change back and asks: on _Leave_ the change is repeated
 * once, and every check inside that repetition passes unasked; on _Stay_ nothing happens. While a
 * question is on screen a further change is held back and the question keeps its target. A guard
 * that is unmounted while it asks takes its question with it: the held change is dropped, because
 * nobody chose to leave, and the next change is asked anew by whatever guard is mounted then.
 *
 * @param repeat repeats the route change that is asked about
 * @returns `true` where the change may go on now, `false` where it is held back
 */
export function passesLeaveGuards(repeat: () => void): boolean {
  if (repeatingConfirmedLeave) return true;
  for (const mounted of mountedLeaveGuards) {
    if (mounted.asking()) return false;
    if (!mounted.guard.shouldAsk()) continue;
    void mounted.guard.canLeave().then((leave) => {
      if (!leave) {
        const atOrigin = restoringTo === null;
        pendingStepTarget = null;
        restoringTo = null;
        replayAfterRestore = false;
        clearRestore();
        if (atOrigin) applyDeferredAddressWrite(currentHistoryPosition());
        return;
      }
      if (!mounted.guard.shouldAsk()) {
        // The question closed because its form is no longer changed: nobody chose to leave, so
        // the change is made again as a new one, and another changed form of the page is asked.
        repeatReporting(repeat);
        return;
      }
      repeatingConfirmedLeave = true;
      try {
        repeatReporting(repeat);
      } finally {
        repeatingConfirmedLeave = false;
      }
    });
    return false;
  }
  return true;
}

/**
 * Whether a browser step is taken back or still stands as a question.
 *
 * While it does, the browser may transiently show an entry the question is about; the app must not
 * write the address it shows over that entry (a store update of the page would do so otherwise).
 *
 * @returns `true` while a guarded browser step is restored, held or taken
 */
export function browserStepInFlight(): boolean {
  return pendingStepTarget !== null || restoringTo !== null || takingStep || replayAfterRestore;
}

// A background address write while a guarded browser step stands would overwrite the entry the
// browser transiently shows and the tracked position of the entry the step left.
setAddressWriteGuard(browserStepInFlight);

/** Takes the browser step the operator confirmed, once the restore reached its origin. */
function takePendingBrowserStep(): void {
  if (restoringTo !== null) {
    replayAfterRestore = true;
    return;
  }
  const target = pendingStepTarget;
  pendingStepTarget = null;
  if (target === null) return;
  const shown = currentHistoryPosition();
  if (shown === null) return;
  applyDeferredAddressWrite(shown);
  const origin = currentHistoryPosition();
  if (origin === null || target === origin) return;
  takingStep = true;
  window.history.go(target - origin);
}

/**
 * Starts restoring the origin entry from the entry the browser reached, letting the browser's own
 * queued traversals arrive first.
 *
 * @param reachedIndex the index of the entry the browser reached, or `null`
 */
function startRestore(reachedIndex: number | null): void {
  restoreReachedIndex = reachedIndex;
  if (restoreTimer !== null) clearTimeout(restoreTimer);
  restoreTimer = setTimeout(runRestoreStep, 0);
}

/**
 * Takes one relative step from the entry the browser is on to the origin entry, unless the browser
 * still runs an earlier restore step of this guard.
 */
function runRestoreStep(): void {
  restoreTimer = null;
  if (restoringTo === null || restoreGoPending) return;
  const originIndex = currentHistoryIndex() ?? restoringTo;
  const reachedIndex = restoreReachedIndex;
  if (originIndex === null || reachedIndex === null) return;
  const delta = originIndex - reachedIndex;
  if (delta === 0) return;
  restoreGoPending = true;
  restoreStepDelta = delta;
  restoreStepExpectedIndex = reachedIndex + delta;
  window.history.go(delta);
}

/**
 * Asks the mounted guards before the browser's Back or Forward takes a changed form away.
 *
 * Every app-written entry carries its position in `history.state`. A step whose target carries a
 * position is taken back by the difference of the positions, the app's own dialog asks through the
 * same guards and the same one question as every other leave, and _Leave_ takes the same step once.
 * A question whose form is saved while it stands goes on to the step, as on every other leave. No
 * question is asked for a form without changes, for a step to an entry the app did not write (no
 * position, so nothing can be taken back) or for a step out of the app (the browser's own prompt
 * has it). While a browser-step question stands, a second step is taken back and its destination
 * kept, so the one question ends at the entry the later step led to; a step pressed during another
 * question is taken back and dropped with that question's target. The restore lets the browser's
 * own queued traversals arrive first and then takes at most one relative step at a time from the
 * entry the browser reached, so two quick presses never queue overlapping steps.
 *
 * @param event the browser's popstate event, whose state is the entry the browser moved to
 * @param adopt takes the address the browser moved to into the app
 * @returns `true` when the address was adopted, `false` while the step was taken back or held
 */
export function passesBrowserStep(event: PopStateEvent, adopt: () => void): boolean {
  const target = positionOfState(event.state);
  const origin = currentHistoryPosition();
  if (restoringTo !== null && target === restoringTo) return finishRestore();
  if (takingStep) return adoptBrowserStep(target, adopt);
  if (restoringTo !== null) return continueRestore(event, target, origin, adopt);
  return passesNewBrowserStep(event, target, origin, adopt);
}

/** Ends a restore that reached its origin, replaying a Leave the operator confirmed meanwhile. */
function finishRestore(): boolean {
  const origin = restoringTo;
  restoringTo = null;
  clearRestore();
  applyDeferredAddressWrite(origin);
  if (replayAfterRestore) {
    replayAfterRestore = false;
    takePendingBrowserStep();
  }
  return false;
}

/**
 * @param target the entry the browser reached
 * @param adopt takes its address into the app
 * @returns `true` for the adopted entry
 */
function adoptBrowserStep(target: number | null, adopt: () => void): boolean {
  takingStep = false;
  clearRestore();
  adoptHistoryPosition(target);
  applyDeferredAddressWrite(target);
  adopt();
  return true;
}

/**
 * @param target the entry the browser reached
 * @param origin the position of the entry the restore returns to
 */
function rememberDestination(target: number | null, origin: number | null): void {
  if (target === null) return;
  if (
    pendingStepTarget === null ||
    origin === null ||
    Math.abs(target - origin) > Math.abs(pendingStepTarget - origin)
  ) {
    pendingStepTarget = target;
  }
}

/**
 * Continues a restore that passes an entry, or a further press of the operator during it.
 *
 * @param event the popstate event
 * @param target the position of the entry it reached, or `null`
 * @param origin the position of the entry the restore returns to
 * @param adopt takes the address into the app when no way back can be computed
 * @returns `true` when the entry was adopted
 */
function continueRestore(
  event: PopStateEvent,
  target: number | null,
  origin: number | null,
  adopt: () => void,
): boolean {
  rememberDestination(target, origin);
  const originIndex = currentHistoryIndex() ?? origin;
  const targetIndex = indexOfState(event.state) ?? target;
  if (restoreGoPending) {
    if (targetIndex !== null && targetIndex !== restoreStepExpectedIndex) {
      // A traversal the app did not queue ran before the restore step: the queued step runs from
      // this entry, so its landing moves with it and no second step is queued meanwhile.
      restoreStepExpectedIndex = targetIndex + restoreStepDelta;
      return false;
    }
    if (targetIndex !== null) restoreGoPending = false;
  }
  if (originIndex === null || targetIndex === null) {
    // The restore cannot compute a way back from this entry: adopt the entry the browser shows
    // instead, so nothing waits for a restore that cannot arrive.
    restoringTo = null;
    pendingStepTarget = null;
    replayAfterRestore = false;
    return adoptBrowserStep(target, adopt);
  }
  startRestore(targetIndex);
  return false;
}

/**
 * Handles a browser step no restore is running for.
 *
 * @param event the popstate event
 * @param target the position of the entry the browser moved to, or `null`
 * @param origin the position of the entry it left, or `null`
 * @param adopt takes the address into the app
 * @returns `true` when the address was adopted
 */
function passesNewBrowserStep(
  event: PopStateEvent,
  target: number | null,
  origin: number | null,
  adopt: () => void,
): boolean {
  if (origin === null || target === null || target === origin) {
    return adoptBrowserStep(target, adopt);
  }
  const targetIndex = indexOfState(event.state) ?? target;
  if (pendingStepTarget !== null) {
    pendingStepTarget = target;
    restoringTo = origin;
    startRestore(targetIndex);
    return false;
  }
  if (leaveQuestionStands()) {
    restoringTo = origin;
    startRestore(targetIndex);
    return false;
  }
  const repeatBrowserStep = (): void => {
    // A form that closed its question because it became clean asks the other changed forms of the
    // page first, as every leave does; the step goes on once none holds it back.
    if (!passesLeaveGuards(repeatBrowserStep)) return;
    takePendingBrowserStep();
  };
  if (passesLeaveGuards(repeatBrowserStep)) return adoptBrowserStep(target, adopt);
  pendingStepTarget = target;
  restoringTo = origin;
  startRestore(targetIndex);
  return false;
}
