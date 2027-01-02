<script lang="ts">
  import { onDestroy, tick, untrack } from 'svelte';
  import { t, currentLocale, hasMessage } from '../i18n';
  import { formatTime } from '../display/format';
  import Button from '../components/Button.svelte';
  import Icon from '../components/Icon.svelte';
  import ErrorState from '../components/ErrorState.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import TextField from '../components/TextField.svelte';
  import CheckField from '../components/CheckField.svelte';
  import IdentityMarkChoice from '../components/IdentityMarkChoice.svelte';
  import UnsentIdentity, { type UnsentField } from '../components/UnsentIdentity.svelte';
  import { focusOpenedHeading } from '../navigation/openedHeading';
  import ConfirmDialog from '../components/ConfirmDialog.svelte';
  import Dialog from '../components/Dialog.svelte';
  import CopyCommand from '../components/CopyCommand.svelte';
  import RowMenu, { type RowMenuItem } from '../components/RowMenu.svelte';
  import ActionBar, { type ActionBarAct } from '../components/ActionBar.svelte';
  import Link from '../components/Link.svelte';
  import UnsavedChangesGuard from '../forms/UnsavedChangesGuard.svelte';
  import { actsFor } from '../actions/byState';
  import { pathForRoute } from '../routes';
  import { openStartWork } from '../stores/start';
  import { actFailureText, errorCodeOf } from '../api/errors';
  import {
    apiClient,
    identityMarkRefusalIn,
    identityMarkRefusalOf,
    type IdentityMarkRecord,
    type IdentityMarkRefusal,
  } from '../api/client';
  import type {
    BeingAddedProject,
    ProjectBuildEnvironment,
    ProjectOnboardingState,
    ProjectOnboardingStep,
    ProjectOnboardingStepStatus,
    StartStateResource,
  } from '../api/client';
  import { chatDisabledReasonKey } from '../display/chatDisabledReason';
  import { otherProjectMarks, sameMark } from '../display/identityMark';
  import { navigateTo, runtimeStore } from '../stores/runtime';
  import { refreshesEntry } from '../stores/refreshEvents';
  import {
    PROJECT_STEPS,
    projectStepKeyOfNumber,
    projectStepLabelOfNumber,
    type ProjectStepDefinition,
  } from './projectSteps';

  /**
   * A project's onboarding (UC-PRJ-1): its ten steps, the build environment the terminal client
   * last captured, a value changed in another client meanwhile, and the setup's question chat.
   *
   * A run is driven by the runtime's setup state. Before its enrolment a run has no project id;
   * the explorer reports it under `being_added`, and the screen shows the step it waits at from
   * that report.
   */
  interface Props {
    projectId?: string | null;
    onboardingId?: string | null;
  }

  let { projectId = null, onboardingId = null }: Props = $props();

  /** The state of a run whose setup is complete. */
  const COMPLETED_STATE = 'project.completed';

  /** The act of recording the step's values, as `runningAct` names it. */
  const SET_ACT = 'set';

  /** The way from the enrolment back to the identity, as the run's link and `runningAct` name it. */
  const BACK_ACT = 'back';

  /** The state that follows the identity, the one from which a run leads back to it. */
  const ENROLMENT_STATE = 'project.enrolment';

  /** The question to the setup's role, as `runningAct` names it. */
  const CHAT_ACT = 'chat';

  /** The sentence for a question that could not be sent. */
  const CHAT_FAILED = 'project.chat.send_failed';

  /** The id of the identity's form, which its submit act at the card's foot names. */
  const IDENTITY_FORM = 'project-identity-form';

  /** The acts the view offers itself: a link of the same id is never drawn as a second button. */
  const OWN_ACTS: ReadonlySet<string> = new Set(['set', 'chat']);

  /** The command that captures the build environment, where the run names none. */
  const CAPTURE_COMMAND = 'pm-operator project add';

  /** A value the operator wanted to change while another client changed it first. */
  interface OnboardingConflict {
    currentValue: string;
    wantedValue: string;
    step: string;
    /** The body the refused step sent, so its retry replays the same fields. */
    body: Record<string, unknown>;
  }

  let isLoading = $state(true);
  let loadError = $state<string | null>(null);
  /** Whether this page has shown a run, so a later failure is an arrival. */
  let hasShownRun = $state(false);
  let run = $state<ProjectOnboardingState | null>(null);
  let beingAdded = $state<BeingAddedProject | null>(null);
  /** The checkout path or entry id of a run started from the checkout form in this mount. */
  let startedRunTarget = $state<string | null>(null);
  let checkoutDraft = $state('');
  let isStarting = $state(false);
  let isSubmitting = $state(false);
  /** Whether a "Check again" is reading the state, so its own button carries the busy state. */
  let isRefreshing = $state(false);
  /** Whether the run is being abandoned: its question stays, busy, and the act is not sent twice. */
  let isAbandoning = $state(false);
  /**
   * The name of a run that is gone: the page showed it or its address names it, and the runtime
   * lists it no longer. The page then says so and leads to the projects; it starts no setup.
   */
  let goneRun = $state<string | null>(null);
  /** The checkout of the run being added that the page shows, by which a run that is gone is named. */
  let shownBeingAdded: string | null = null;
  /** The step act that is running, so only its own button carries the busy state. */
  let runningAct = $state<string | null>(null);
  let error = $state('');
  let conflict = $state<OnboardingConflict | null>(null);
  let chatOpen = $state(false);
  let chatDraft = $state('');
  let isChatting = $state(false);
  /** Why the last question was not sent, said in the chat itself. */
  let chatError = $state('');
  /** Whether an act of the operator leaves the page: what the forms hold is then given up. */
  let leftByAct = $state(false);
  /** The run the page was last asked for, as its two names. */
  let namedRun: string | null = null;
  /**
   * The number of the run the page shows, counted up whenever the page is given another one: an
   * act that was pressed for the run before finds another number when it is answered, and writes
   * nothing.
   */
  let runNumber = 0;
  /**
   * Whether the person changed a field of the mark (letters, colour, glyph, a free pair taken by
   * its button). The proposal the page writes into the fields raises no event and is no change.
   */
  let markTouched = $state(false);
  /** Whether the person typed the checkout path, and the page did not write it from a run. */
  let checkoutTyped = $state(false);
  /**
   * Remembers the run an act is pressed for. Every act of the view calls it before its first wait
   * and asks it after every wait: an act of the run before writes nothing and sends nothing.
   *
   * @returns whether the page still shows the run the act was pressed for
   */
  function pressedForThisRun(): () => boolean {
    const pressedAt = runNumber;
    return () => pressedAt === runNumber;
  }

  /** The entry whose stream the page follows while its run is before its enrolment. */
  let followedEntry = '';
  /** The entry whose event stream ended permanently, so it is not followed by a new stream. */
  let entryStreamEnded = '';
  let entryUnsubscribe: (() => void) | null = null;

  // A page that was left shows no run any more: an act or a read still under way writes nothing
  // and moves nobody who has gone elsewhere.
  onDestroy(() => {
    runNumber += 1;
    loadSequence += 1;
    entryUnsubscribe?.();
    entryUnsubscribe = null;
    followedEntry = '';
    entryStreamEnded = '';
  });

  // Before its enrolment a run is an entry: the page follows its stream, so the step the terminal
  // reached shows here without a reload.
  $effect(() => {
    const id = run && !activeProjectId ? (run.onboarding_id ?? '') : '';
    untrack(() => {
      if (id === followedEntry) return;
      followedEntry = id;
      entryStreamEnded = '';
      entryUnsubscribe?.();
      entryUnsubscribe = null;
      if (!id) return;
      entryUnsubscribe = apiClient.subscribeEntryEvents(
        id,
        (event) => {
          if (refreshesEntry(event)) void load();
        },
        {
          onEnd: () => {
            // The run went away or this browser may no longer follow it: read what became of it
            // once, keep the entry remembered as ended so no new stream starts in a loop, and let
            // the focus fallback read again.
            if (followedEntry !== id || entryStreamEnded === id) return;
            entryStreamEnded = id;
            void load();
          },
        },
      );
    });
  });

  /** Where a pre-enrolment run has no live stream, a window that gets the focus reads it again. */
  function refreshOnFocus(): void {
    if (followedEntry !== '' && entryStreamEnded !== followedEntry) return;
    if (activeProjectId !== null) return;
    if (run === null && beingAdded === null) return;
    if (isLoading || isSubmitting || isStarting || isAbandoning) return;
    void load();
  }

  /** The number of the read under way: the answer of an earlier one is dropped. */
  let loadSequence = 0;
  /**
   * The element the focus returns to when the chat closes. The view passes the opener itself when
   * `document.activeElement` is not it — a mouse click in Safari leaves the focus on the body — so
   * the focus still goes back to _Ask about this step_.
   */
  let chatReturnFocus = $state<HTMLElement | null>(null);
  let confirmAbandon = $state(false);

  /** The identity of step 2, as its fields show it and as it is sent. */
  interface IdentityDraft {
    id: string;
    name: string;
    pilot: boolean;
  }

  /**
   * The fields of the identity the person typed, and no other: `null` until the first edit. What
   * was not typed is always the run's, also when another client changes it under the open page.
   */
  let identityDraft = $state.raw<Partial<IdentityDraft> | null>(null);
  /** The run that was read last: a failed read or a run that is gone leaves it as it was. */
  let lastRun = $state.raw<ProjectOnboardingState | null>(null);
  /** The project the mark was read for. */
  let markProject: string | null = null;
  /** Whether the identity on screen is being recorded by this page. */
  let recordingIdentity = $state(false);
  /** Whether the run waited at the identity step when its mark was read last. */
  let wasAtIdentity = false;
  /**
   * The mark the person changed, kept beside its fields: they leave the page when another client
   * moves the run on, and open on it again when the run comes back.
   */
  let typedMark = $state.raw<ReturnType<IdentityMarkChoice['park']>>(null);

  /**
   * The mark fields of step 2, asked for the mark when the identity is sent: they wait for a
   * proposal that is still on its way, so a quick press never sends the step without its mark.
   */
  let markChoice = $state<IdentityMarkChoice | undefined>(undefined);
  /** The pair the runtime refused as in use, with its holder and the free pairs. */
  let markRefusal = $state<IdentityMarkRefusal | null>(null);
  /** Whether a submit was held back for the mark's letters, which the field then names. */
  let markErrors = $state(false);
  /**
   * The mark an enrolled project holds, read from the project itself because the onboarding run
   * carries none: `undefined` until it is read and where the read failed, `null` for a project
   * without one. Without a read no field is drawn and no mark is sent: a mark the project may hold
   * is never replaced by the proposal.
   */
  let heldMark = $state<IdentityMarkRecord | null | undefined>(undefined);
  /** Whether that read failed: the step then says so and offers the read again. */
  let heldMarkFailed = $state(false);
  let heldMarkReading = $state(false);
  /** Whether a press on the identity's save waits for the mark's proposal; a second press does nothing. */
  let awaitingMark = $state(false);
  /**
   * Whether the identity's fields are held still: while the act that records them runs, what the
   * fields show is what was sent, and while a conflict of that act stands no act on its card
   * replaces what was typed.
   */
  const identityHeld = $derived(isSubmitting || awaitingMark || conflict !== null);
  /**
   * The marks of the other active projects, from the explorer the being-added run was found in;
   * `undefined` where the screen read no explorer, and the mark's fields read them.
   */
  let otherMarks = $state.raw<IdentityMarkRecord[] | undefined>(undefined);

  const currentStep = $derived(stepOf(run));
  /**
   * The project the step actions address: the one the page was opened for, or — after a reload at
   * the run's own address, which names the run and not the project — the one the loaded run reports.
   */
  const activeProjectId = $derived(projectId ?? run?.project_id ?? null);
  const isNewRun = $derived(!projectId && !run);
  const isComplete = $derived(run?.state === COMPLETED_STATE);
  const chatOffered = $derived(Boolean(activeProjectId) && run?.chat_available !== false);
  const chatReason = $derived($t(chatReasonKey(run?.chat_disabled_reason)));
  // A complete run waits at no step: every step of its line is done.
  const stepRows = $derived(
    buildStepRows(run, isComplete ? PROJECT_STEPS.length + 1 : currentStep),
  );

  /**
   * The identity of the run, from the state where it publishes one and from the checkout otherwise
   * (`15-project-onboarding.adoc:65`: the id proposed from the remote's name, the display name from
   * its owner and name), with the fields the person typed while the run waits at its step. At any
   * other step it is the recorded one: what was typed and not sent names nothing.
   */
  const identity = $derived<IdentityDraft>({
    ...identityProposal(run),
    ...(currentStep === 2 ? identityDraft : null),
  });

  // The trail names the project this onboarding run is for, never the run's id.
  $effect(() => {
    const title = run || beingAdded || projectId ? identity.name || null : null;
    if ($runtimeStore.currentOnboardingProjectName !== title) {
      runtimeStore.update((s) => ({ ...s, currentOnboardingProjectName: title }));
    }
  });

  /**
   * Whether step 3 waits for something only the terminal can give it: the build environment of
   * the machine, which the terminal client captures (`project-onboarding.adoc#build-environment`).
   */
  const needsTerminal = $derived(
    run !== null && currentStep === 3 && !run.build_environment?.captured_at,
  );
  const canSave = $derived(Boolean(activeProjectId || run?.links?.set));
  /**
   * The name the ready card calls the project by: its recorded name, else its checkout, else its
   * id; empty where the run names none of them, and the card then names no project.
   */
  const readyName = $derived(identity.name || run?.checkout_path || activeProjectId || '');
  /** The title of the ready card: with the project's name, or the sentence that needs none. */
  const readyTitle = $derived(
    readyName ? $t('project.ready.title', { project: readyName }) : $t('project.completed.title'),
  );
  /**
   * The menu of the step: abandoning a run being added is a destructive act, so it is an entry of
   * the menu and asks before it runs (`interaction-affordances.adoc#acts`).
   */
  const stepMenuItems = $derived<RowMenuItem[]>(
    beingAdded
      ? [
          {
            id: 'abandon',
            label: $t('project.adding.offer_abandon'),
            destructive: true,
            onclick: () => {
              confirmAbandon = true;
            },
          },
        ]
      : [],
  );

  /**
   * @param before a run of the setup
   * @param after the run read after it
   * @returns whether both are the same run; its enrolment gives it a project and keeps its checkout
   */
  function isSameRun(before: ProjectOnboardingState, after: ProjectOnboardingState): boolean {
    // The enrolled run may carry an id of its own, so either of the two names the run.
    const members = (['onboarding_id', 'checkout_path'] as const).filter(
      (member) => before[member] && after[member],
    );
    if (members.length > 0) return members.some((member) => before[member] === after[member]);
    return (before.project_id ?? null) === (after.project_id ?? null);
  }

  // Another run starts without what was typed for the one before. A step another client took, a
  // read that failed and the run's own enrolment keep it: only the person gives it up. A run that
  // reaches the identity step under the open page has its mark read then.
  $effect(() => {
    const shown = run;
    const atIdentity = currentStep === 2;
    const project = activeProjectId;
    untrack(() => {
      if (shown === null) {
        // A read of the mark that answers without its run is dropped: it is made again with it.
        if (heldMarkReading) markProject = null;
        return;
      }
      const isKept = lastRun !== null && isSameRun(lastRun, shown);
      const isMarkRead = isKept && atIdentity === wasAtIdentity && project === markProject;
      lastRun = shown;
      wasAtIdentity = atIdentity;
      markProject = project;
      if (!isKept) {
        identityDraft = null;
        markRefusal = null;
        markErrors = false;
        markTouched = false;
      }
      if (!isMarkRead) readHeldMark();
    });
  });

  // The run the page names is read when the page opens, and again when the page names another
  // one: nothing of the run before stays on screen, and no act addresses the new project with it.
  $effect(() => {
    const named = `${projectId ?? ''}|${onboardingId ?? ''}`;
    untrack(() => {
      if (namedRun !== null && namedRun !== named) forgetRun();
      namedRun = named;
      return load();
    });
  });

  /** Gives up everything the page holds of the run it showed. */
  function forgetRun(): void {
    runNumber += 1;
    // An act of the run before is still under way: it neither holds the acts of this run nor asks
    // its questions here.
    isSubmitting = false;
    runningAct = null;
    isChatting = false;
    awaitingMark = false;
    recordingIdentity = false;
    isStarting = false;
    isAbandoning = false;
    isRefreshing = false;
    confirmAbandon = false;
    goneRun = null;
    shownBeingAdded = null;
    markRefusal = null;
    markErrors = false;
    checkoutTyped = false;
    markTouched = false;
    run = null;
    lastRun = null;
    beingAdded = null;
    startedRunTarget = null;
    conflict = null;
    error = '';
    hasShownRun = false;
    identityDraft = null;
    checkoutDraft = '';
    chatDraft = '';
    chatError = '';
    chatOpen = false;
  }

  /** The step line's own element, measured to decide whether it can be scrolled at all. */
  let stepLine = $state<HTMLElement | null>(null);

  /** Whether the step line is wider than its box, and therefore needs the keyboard to scroll. */
  let stepLineOverflows = $state(false);

  /**
   * Takes the Tab stop only while the step line actually overflows: a focusable box with nothing to
   * scroll is one stop the keyboard cannot use (accessibility audit: scrollable-region-focusable).
   */
  function measureStepLine(): void {
    stepLineOverflows = stepLine ? stepLine.scrollWidth > stepLine.clientWidth : false;
  }

  // The line is measured whenever its own box or the box of its list changes: the window's size is
  // only one cause of that, the rail folding in or a font arriving are others.
  $effect(() => {
    const line = stepLine;
    if (!line) return;
    const observer = new ResizeObserver(measureStepLine);
    observer.observe(line);
    if (line.firstElementChild) observer.observe(line.firstElementChild);
    return () => observer.disconnect();
  });

  // The line's width follows its rows and the words of the language on screen, so both are
  // measured again — a language switch that makes the labels longer must not leave the line
  // overflowing without its Tab stop.
  $effect(() => {
    void stepRows;
    void $currentLocale;
    // The labels themselves are catalogue texts: a loaded catalogue can change the line's width.
    void $t;
    measureStepLine();
  });

  /**
   * @param value the run, or `null` while none is loaded
   * @returns the identity the operator starts from
   */
  function identityProposal(value: ProjectOnboardingState | null): IdentityDraft {
    const publishedId = typeof value?.id === 'string' ? value.id : '';
    const publishedName = typeof value?.name === 'string' ? value.name : '';
    const derived = idFromCheckout(value?.checkout_path);
    return {
      id: publishedId || derived,
      name: publishedName || derived,
      pilot: value?.pilot === true,
    };
  }

  /**
   * @param checkoutPath the checkout of the run
   * @returns an id the identifier grammar accepts, proposed from the checkout's own name
   */
  function idFromCheckout(checkoutPath?: string | null): string {
    const name = (checkoutPath ?? '').split('/').filter(Boolean).pop() ?? '';
    const folded = name
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-+|-+$/g, '');
    if (!folded) return '';
    return /^[a-z]/.test(folded) ? folded : `p-${folded}`;
  }

  /**
   * Writes one field of the identity the operator edits.
   *
   * @param field the field changed
   * @param value its new value
   */
  function setIdentityField(field: keyof IdentityDraft, value: string | boolean): void {
    // A conflict card holds the fields still: no act on it replaces what was typed.
    if (conflict !== null) return;
    identityDraft = { ...identityDraft, [field]: value };
  }

  /** The number of the newest read of the mark: an older answer never replaces a later one. */
  let heldMarkSequence = 0;

  /**
   * Reads the mark of the project the run is for. A project that is only being added holds none
   * yet, so its fields open on the proposal.
   */
  function readHeldMark(): void {
    const sequence = ++heldMarkSequence;
    const id = activeProjectId;
    if (currentStep !== 2 || !id) {
      heldMark = currentStep === 2 ? null : undefined;
      heldMarkFailed = false;
      heldMarkReading = false;
      return;
    }
    heldMark = undefined;
    heldMarkReading = true;
    const isShown = (): boolean =>
      sequence === heldMarkSequence && activeProjectId === id && currentStep === 2;
    void apiClient
      .getProjectDetail(id)
      .then((detail) => {
        if (!isShown()) return;
        heldMark = detail.mark ?? null;
        heldMarkFailed = false;
      })
      // A failed read leaves the step without mark fields: it says so and offers the read again.
      .catch(() => {
        if (isShown()) heldMarkFailed = true;
      })
      .finally(() => {
        if (isShown()) heldMarkReading = false;
      });
  }

  /**
   * The words for the reason the setup's chat is not offered. A question the setup raised itself
   * has no planning role (`no_planning_role`), which the setup says in its own sentence, as it does
   * where the run names no reason; every other reason is the contract's closed code with its
   * sentence, and a served value is never handed to the catalogue as a key.
   *
   * @param reason the reason the run serves
   * @returns the catalogue key of its sentence
   */
  function chatReasonKey(reason: string | null | undefined): string {
    const key = chatDisabledReasonKey(reason);
    if (!reason?.trim() || key === 'start.chat.disabled.no_planning_role') {
      return 'project.chat.disabled.no_role';
    }
    return key;
  }

  /**
   * The run after the act that completed it. The act's answer is the run's state: the explorer
   * lists a completed run no longer, so reading it there would find nothing and offer to start
   * the setup again. Only wire facts are taken; the answer's summary is the runtime's own sentence
   * and is not shown.
   *
   * @param answer the answer of the act
   * @param recorded the identity the act recorded
   * @returns the completed run, with the project it names where it names one
   */
  function completedRunOf(
    answer: ProjectOnboardingState,
    recorded: IdentityDraft,
  ): ProjectOnboardingState {
    return {
      id: recorded.id,
      name: recorded.name,
      project_id: typeof answer.project_id === 'string' ? answer.project_id : null,
      onboarding_id: run?.onboarding_id,
      checkout_path: run?.checkout_path,
      state: COMPLETED_STATE,
      step: PROJECT_STEPS.length,
      total_steps: answer.total_steps ?? PROJECT_STEPS.length,
      steps: Array.isArray(answer.steps) ? answer.steps : undefined,
      chat_available: false,
      links: {},
    };
  }

  /**
   * What each action of the ready card does (`project-onboarding.adoc`, ✓ Ready), as the project's
   * row does it. The card draws the acts of a ready project that stand here, with the labels and
   * roles of the row's table, and no other: an act the table gains is not drawn before it has its
   * handler, and the view's test names every visible act of the table that has none.
   */
  const READY_HANDLERS: Readonly<Record<string, (project: string) => void>> = {
    // The project's page opens on its running work.
    open_running_work: (project) => navigateTo('project', { projectId: project }),
    add_plan: (project) => openStartWork(project, 'plan'),
    add_epic: (project) => openStartWork(project, 'epic'),
  };

  const readyActs = $derived<ActionBarAct[]>(
    actsFor('project', 'ready')
      .filter((act) => Object.hasOwn(READY_HANDLERS, act.id))
      .map((act) => ({
        id: act.id,
        label: $t(act.labelKey),
        advisory: act.advisoryKey ? $t(act.advisoryKey) : undefined,
        role: act.role,
      })),
  );

  /**
   * Runs one of the ready card's actions; an act without a handler runs nothing.
   *
   * @param act the act chosen
   */
  function runReadyAct(act: string): void {
    if (!activeProjectId || !Object.hasOwn(READY_HANDLERS, act)) return;
    READY_HANDLERS[act]?.(activeProjectId);
  }

  /**
   * The steps the run skipped, which the ready card names, each with the reason the run gives for
   * it or, without one, with the word alone (`project-onboarding.adoc`, ✓ Ready).
   */
  const skippedSteps = $derived(
    (run?.steps ?? []).filter(
      (step) => step.status === 'skipped' && step.step >= 1 && step.step <= PROJECT_STEPS.length,
    ),
  );

  /**
   * @param step a step the run skipped
   * @returns what the ready card says of it: `skipped` with its reason, or the word alone
   */
  function skippedText(step: ProjectOnboardingStep): string {
    const reason = step.reason?.trim();
    return reason
      ? $t('project.step.skipped', { reason })
      : $t('project.step.skipped_without_reason');
  }

  /**
   * Whether the person typed an identity that differs from the run's and is not recorded yet.
   */
  const identityChanged = $derived.by(() => {
    if (!lastRun || identityDraft === null) return false;
    const ofRun = identityProposal(lastRun);
    return Object.entries(identityDraft).some(
      ([field, typed]) => typed !== ofRun[field as keyof IdentityDraft],
    );
  });

  /**
   * What was typed at ② and not sent when another client moved the run past it or ended it, each
   * field with what was recorded where the run says it: a run that is gone says nothing any more.
   */
  const unsentIdentity = $derived.by<UnsentField[]>(() => {
    if (!lastRun || isComplete || recordingIdentity) return [];
    if (goneRun === null && (!run || currentStep <= 2)) return [];
    const fields: UnsentField[] = [];
    const ofRun = identityProposal(lastRun);
    for (const field of ['id', 'name'] as const) {
      const typed = identityDraft?.[field];
      if (typed === undefined || typed === ofRun[field]) continue;
      fields.push({
        label: $t(`project.identity.${field}`),
        recorded: typeof run?.[field] === 'string' ? run[field] : null,
        yours: typed,
      });
    }
    const pilot = identityDraft?.pilot;
    if (pilot !== undefined && pilot !== ofRun.pilot) {
      fields.push({
        label: $t('project.identity.pilot'),
        recorded: typeof run?.pilot === 'boolean' ? pilotText(run.pilot) : null,
        yours: pilotText(pilot),
      });
    }
    if (markTouched && typedMark) {
      fields.push({
        label: $t('common.mark.title'),
        recorded: null,
        yours: markText(typedMark.mark),
      });
    }
    return fields;
  });

  /**
   * @param runsPlans the pilot choice
   * @returns what it means, in words
   */
  function pilotText(runsPlans: boolean): string {
    return $t(
      runsPlans ? 'project.identity.unsent.runs_plans' : 'project.identity.unsent.runs_no_plans',
    );
  }

  /**
   * @param mark a mark of a project
   * @returns its letters, its colour and its glyph, in words
   */
  function markText(mark: IdentityMarkRecord): string {
    return [
      mark.letters,
      $t(`common.mark.colour.${mark.colour}`),
      ...(mark.glyph ? [$t(`common.mark.glyph.${mark.glyph}`)] : []),
    ].join(' · ');
  }

  /** The way back to ② the run offers, which only its enrolment does. */
  const backLink = $derived.by(() => {
    if (run?.state !== ENROLMENT_STATE) return null;
    const link = run.links?.back;
    return (typeof link === 'string' ? link : link?.href) || null;
  });

  /** Goes back to ② with what was typed there: its fields show it, and its own act sends it. */
  async function takeUnsentIdentity(): Promise<void> {
    if (!backLink || isSubmitting) return;
    if (activeProjectId) {
      await applyStep(BACK_ACT);
    } else {
      const isShown = pressedForThisRun();
      isSubmitting = true;
      runningAct = BACK_ACT;
      error = '';
      try {
        await apiClient.actByHref(backLink);
        if (isShown()) await load(run?.checkout_path ?? undefined);
      } catch (err: unknown) {
        if (isShown()) error = actFailureText(err, $t('project.settings.update_failed'));
      } finally {
        if (isShown()) {
          isSubmitting = false;
          runningAct = null;
        }
      }
    }
    await tick();
    await focusOpenedHeading({ onlyIfLost: true });
  }

  /** Gives up what was typed at ②: what was recorded stands. */
  async function dropUnsentIdentity(): Promise<void> {
    identityDraft = null;
    markTouched = false;
    await tick();
    await focusOpenedHeading({ onlyIfLost: true });
  }

  /**
   * Whether a form of the setup holds text that leaving the page would lose: a checkout path not
   * started, a changed identity not recorded, a question not sent (`components-fields.adoc#submit`).
   */
  const holdsTypedText = $derived(
    // A setup that is complete has nothing left to send: its ready card is left without a question,
    // also where a question about a step was typed and never sent.
    !leftByAct &&
      !isComplete &&
      (identityChanged ||
        markTouched ||
        // A run that is gone takes no path and no question any more; its identity is still shown.
        (goneRun === null &&
          ((isNewRun && checkoutTyped && checkoutDraft.trim() !== '') || chatDraft.trim() !== ''))),
  );

  /**
   * Records the identity from its form, which Enter in a field submits as the act at the card's
   * foot does.
   *
   * @param event the form's submit
   */
  function submitIdentity(event: SubmitEvent): void {
    event.preventDefault();
    if (!identity.id.trim() || !identity.name.trim() || !canSave) return;
    void recordIdentity();
  }

  /** Records the identity; until the act answered, what was typed is not overtaken but on its way. */
  async function recordIdentity(): Promise<void> {
    if (recordingIdentity) return;
    const isShown = pressedForThisRun();
    recordingIdentity = true;
    try {
      await saveIdentity();
    } finally {
      if (isShown()) recordingIdentity = false;
    }
  }

  /** Records the identity with its mark and moves the run on. */
  async function saveIdentity(): Promise<void> {
    if (isSubmitting || awaitingMark) return;
    // `undefined` without a mark field, `null` while the letters are no pair.
    let chosenMark: IdentityMarkRecord | null | undefined;
    // The run and the project the press was for: the wait below may outlast both.
    const isShown = pressedForThisRun();
    const pressedFor = activeProjectId;
    awaitingMark = true;
    try {
      chosenMark = markChoice ? await markChoice.settled() : undefined;
    } finally {
      if (isShown()) awaitingMark = false;
    }
    // The identity on screen is the one of the run it was read for: it is never sent to another
    // run or project the view was given while the press waited, with the mark of the one before.
    if (!isShown() || pressedFor !== activeProjectId) return;
    if (chosenMark === null) {
      // The letters are no pair: the field names it and nothing is sent.
      markErrors = true;
      return;
    }
    markErrors = false;
    // What is sent is what the answer is about: the fields are held still while the act runs, and
    // the ready card names this identity, never one the fields took meanwhile.
    const sent: IdentityDraft = { ...identity };
    const payload: Record<string, unknown> = { id: sent.id, name: sent.name, pilot: sent.pilot };
    // The runtime assigns no mark by itself, so the step sends the one its fields show. A mark the
    // project holds and the fields show unchanged is left out: sent again, it would be written
    // over a change that was made elsewhere since the step was opened.
    if (chosenMark && !sameMark(chosenMark, heldMark)) payload['mark'] = chosenMark;
    if (activeProjectId) {
      await applyStep(SET_ACT, payload);
      return;
    }
    const entryId = run?.onboarding_id || onboardingId;
    const setLink = run?.links?.set;
    const setHref = typeof setLink === 'string' ? setLink : setLink?.href;
    if (entryId && setHref) {
      isSubmitting = true;
      runningAct = SET_ACT;
      error = '';
      try {
        // The `set` link's own href is what the runtime publishes for this act; the client never
        // rebuilds it (project-onboarding.adoc#entry).
        const answer = await apiClient.actByHref<ProjectOnboardingState | null>(setHref, payload);
        if (!isShown()) return;
        if (answer?.state === COMPLETED_STATE) {
          identityDraft = null;
          takeAnswer(completedRunOf(answer, sent));
          beingAdded = null;
          shownBeingAdded = null;
          return;
        }
        // The mark and the identity were recorded: neither is an unsent change any more.
        markTouched = false;
        identityDraft = null;
        // The reload selects the same being-added run this screen shows, by its checkout, so a run
        // started from the checkout form (which has no `onboardingId`) stays on screen.
        await load(run?.checkout_path ?? undefined);
      } catch (err: unknown) {
        if (!isShown()) return;
        // A pair in use is said in its field, with the free pairs; the step stays where it was.
        markRefusal = identityMarkRefusalOf(err);
        if (!markRefusal) error = actFailureText(err, $t('project.settings.update_failed'));
      } finally {
        if (isShown()) {
          isSubmitting = false;
          runningAct = null;
        }
      }
    }
  }

  /**
   * @param value the run, or `null` while none is loaded
   * @returns the step the run waits at, 1 to 10
   */
  function stepOf(value: ProjectOnboardingState | null): number {
    const step = Number(value?.step);
    if (Number.isInteger(step) && step >= 1 && step <= PROJECT_STEPS.length) {
      return step;
    }
    return 1;
  }

  /**
   * Turns the runtime's step list into rows, or derives them from the one step the run reports.
   *
   * @param value the run
   * @param active the step the run waits at
   * @returns one row per step
   */
  function buildStepRows(
    value: ProjectOnboardingState | null,
    active: number,
  ): Array<ProjectStepDefinition & { status: ProjectOnboardingStepStatus }> {
    const reported = new Map<number, ProjectOnboardingStep>();
    for (const step of value?.steps ?? []) {
      reported.set(step.step, step);
    }
    return PROJECT_STEPS.map((definition) => {
      const entry = reported.get(definition.step);
      const status = entry?.status ?? statusOf(definition.step, active);
      return { ...definition, status };
    });
  }

  /**
   * @param step the step's number
   * @param active the step the run waits at
   * @returns its status from the run's position
   */
  function statusOf(step: number, active: number): ProjectOnboardingStepStatus {
    if (step < active) return 'done';
    if (step === active) return 'current';
    return 'waiting';
  }

  /**
   * @param status a step's status
   * @returns the catalogue key of the status' label
   */
  function statusKey(status: ProjectOnboardingStepStatus): string {
    switch (status) {
      case 'done':
        return 'project.onboarding.step_done';
      case 'skipped':
        return 'project.onboarding.step_skipped';
      case 'waiting':
      case 'needs_repair':
        return 'project.onboarding.step_waiting';
      default:
        return 'project.onboarding.step_current';
    }
  }

  /**
   * @param step a step's number
   * @returns the catalogue key of its name
   */
  function stepKey(step: number): string {
    return projectStepKeyOfNumber(step);
  }

  /**
   * Reads the run: by its project id once enrolled, otherwise from the explorer's being-added
   * report. With neither, the screen asks for a checkout path and starts a new run.
   *
   * @param startedPath the checkout a run was just started at, when the screen started one
   */
  async function load(startedPath?: string): Promise<void> {
    // A busy abandon dialog keeps its target until the act settles; automatic refreshes wait for it.
    if (isAbandoning && startedPath === undefined) return;
    loadSequence += 1;
    const sequence = loadSequence;
    // The page may be asked for another run while this read is on its way: its answer is then
    // not the run on screen.
    const isCurrent = (): boolean => sequence === loadSequence;
    // A check that reads the state again keeps the card on screen: only a first read shows the
    // skeleton, so the button that started the check keeps its busy state.
    if (!run) {
      isLoading = true;
    }
    loadError = null;
    error = '';
    beingAdded = null;
    try {
      if (projectId) {
        await readEnrolledRun(projectId, isCurrent);
        if (!isCurrent() || !run) {
          return;
        }
      } else {
        await loadBeingAdded(isCurrent, startedPath);
        if (!isCurrent()) {
          return;
        }
      }
      hasShownRun = run !== null || beingAdded !== null;
    } catch (err: unknown) {
      if (isCurrent()) loadError = errorCodeOf(err);
    } finally {
      if (isCurrent()) isLoading = false;
    }
  }

  /**
   * Takes the run an act answered with. The answer is newer than any read that started before it:
   * such a read is retired, so its late answer never puts an older step back on screen. A retired
   * read ends none of what it began, so its skeleton goes here, and so does the failure of a read
   * that ended before the answer: the run on screen is the one the act brought.
   *
   * @param answered the run as the act answered it
   */
  function takeAnswer(answered: ProjectOnboardingState): void {
    loadSequence += 1;
    // A read beside the act may have missed the run already: the act's answer has it.
    goneRun = null;
    run = answered;
    isLoading = false;
    loadError = null;
  }

  /**
   * Reads the run of an enrolled project; a failed read leaves no run and names its code.
   *
   * @param id the project
   * @param isCurrent whether this read is still the one the page waits for
   */
  async function readEnrolledRun(id: string, isCurrent: () => boolean): Promise<void> {
    try {
      const read = await apiClient.getProjectOnboarding(id);
      if (isCurrent()) run = read;
    } catch (err: unknown) {
      if (isCurrent()) {
        run = null;
        loadError = errorCodeOf(err);
      }
    }
  }

  /** Reads the state again from the "Check again" of a step that waits on the terminal. */
  async function checkAgain(): Promise<void> {
    const isShown = pressedForThisRun();
    isRefreshing = true;
    try {
      await load();
    } finally {
      if (isShown()) isRefreshing = false;
    }
  }

  /**
   * Reads the explorer's being-added report, for the run this screen was opened at.
   *
   * @param isCurrent whether this read is still the one the page waits for
   * @param startedPath the checkout a run was just started at, when the screen started one
   */
  async function loadBeingAdded(isCurrent: () => boolean, startedPath?: string): Promise<void> {
    const wanted = onboardingId?.trim() || startedPath?.trim() || startedRunTarget?.trim();
    if (!wanted) {
      // No selection is a new run: the screen asks for its checkout path.
      beingAdded = null;
      return;
    }
    const explorer = await apiClient.getProjectExplorer();
    if (!isCurrent()) return;
    otherMarks = otherProjectMarks(explorer.all_projects ?? [], activeProjectId ?? '');
    const match = explorer.being_added.find(
      (entry) => entry.checkout_path === wanted || entryOnboardingId(entry) === wanted,
    );
    beingAdded = match ?? null;
    if (match) {
      if (!onboardingId?.trim()) {
        startedRunTarget = match.checkout_path;
      }
      // The explorer's row carries six fields; the run's own link surface and its facts are the
      // entry's (the mock serves them on `GET /api/v1/entries/{id}`), so the screen reads it instead
      // of inventing `links` or `build_environment` on the row. A row whose link names no entry is
      // shown from its own six facts: no link, no guess.
      const entryId = entryOnboardingId(match);
      const entry = entryId ? await apiClient.getEntry(entryId) : ({} as StartStateResource);
      if (!isCurrent()) return;
      run = runOfBeingAdded(match, entry);
      shownBeingAdded = match.checkout_path;
      checkoutDraft = match.checkout_path;
      checkoutTyped = false;
      return;
    }
    const isEnrolled = [...explorer.all_projects, ...explorer.favourites, ...explorer.recent].some(
      (p) => p.project_id === wanted,
    );
    if (isEnrolled) {
      // A failed read reaches `load`'s catch, so it shows the error with its retry and never the
      // form that starts another run.
      const read = await apiClient.getProjectOnboarding(wanted);
      if (isCurrent()) {
        run = read;
        shownBeingAdded = null;
      }
      return;
    }
    startedRunTarget = null;
    // The explorer no longer lists the run this page showed, or the one its address names: the
    // terminal enrolled or abandoned it. The page says so, whether or not a read failed in between,
    // and shows neither a step that no longer exists nor the form that starts another setup. A
    // checkout that was only typed here and never became a run keeps its form.
    if (shownBeingAdded !== null || onboardingId?.trim()) {
      goneRun = shownBeingAdded ?? wanted;
      shownBeingAdded = null;
      run = null;
    }
  }

  /**
   * @param entry a being-added run
   * @returns the id the entry addresses the run by
   */
  function entryOnboardingId(entry: BeingAddedProject): string {
    // The explorer's row publishes its run through `continue_link` only; the entry's own `links`
    // are read from `GET /api/v1/entries/{id}`, never from the row.
    const linkStr = entry.continue_link ?? '';
    const match = /\/entries\/([^/]+)\//.exec(linkStr);
    if (match?.[1]) {
      try {
        return decodeURIComponent(match[1]);
      } catch {
        return match[1];
      }
    }
    // No entry id is parsed: the row's checkout is no address for the entry route, so the caller
    // reads no entry and shows the run from the row's own facts.
    return '';
  }

  /**
   * @param entry a being-added run
   * @param entryState the entry the runtime serves for it
   * @returns the run, in the shape the enrolled run reports, from wire facts only
   */
  function runOfBeingAdded(
    entry: BeingAddedProject,
    entryState: StartStateResource,
  ): ProjectOnboardingState {
    const rawLinks: Record<string, any> = {
      ...((entryState.links as Record<string, any> | undefined) ?? {}),
    };
    if (entry.continue_link && !rawLinks.continue) {
      rawLinks.continue = entry.continue_link;
    }
    if (entry.abandon_link && !rawLinks.abandon) {
      rawLinks.abandon = entry.abandon_link;
    }
    const links: Record<string, any> = {};
    for (const [k, v] of Object.entries(rawLinks)) {
      if (typeof v === 'string') {
        links[k] = { href: v, method: 'POST' };
      } else if (v && typeof v === 'object') {
        links[k] = v;
      }
    }
    const step = Number(entryState.step ?? entry.step_number);
    return {
      // The entry's published identity, when it names one: a checkout name is a proposal, never a
      // replacement for the identity the runtime already holds.
      id: typeof entryState.id === 'string' ? entryState.id : undefined,
      name: typeof entryState.name === 'string' ? entryState.name : undefined,
      onboarding_id: entryOnboardingId(entry),
      checkout_path: entry.checkout_path,
      step,
      total_steps: Number(entryState.total_steps ?? entry.total_steps),
      state: String(entryState.state ?? PROJECT_STEPS[step - 1]?.state ?? 'project.checkout'),
      summary: entry.current_step,
      chat_available: false,
      build_environment:
        (entryState.build_environment as ProjectBuildEnvironment | null | undefined) ?? null,
      // The entry publishes `pilot` or it does not: only a published boolean offers the checkbox.
      pilot: typeof entryState.pilot === 'boolean' ? entryState.pilot : undefined,
      links,
    };
  }

  /** Starts a new run at the checkout the operator named. */
  async function startRun(): Promise<void> {
    if (!checkoutDraft.trim() || isStarting) return;
    const isShown = pressedForThisRun();
    isStarting = true;
    error = '';
    try {
      const checkout = checkoutDraft.trim();
      await apiClient.startProjectOnboarding(checkout);
      if (!isShown()) return;
      startedRunTarget = checkout;
      await load(checkout);
    } catch (err: unknown) {
      if (isShown()) error = actFailureText(err, $t('project.adding.start_failed'));
    } finally {
      if (isShown()) isStarting = false;
    }
  }

  /**
   * Applies one step of the run, and opens the conflict card instead of overwriting a value that
   * changed in another client.
   *
   * @param step the step's id
   * @param body the step's values
   */
  async function applyStep(step: string, body: Record<string, unknown> = {}): Promise<void> {
    const pressedFor = activeProjectId;
    if (!pressedFor || isSubmitting) return;
    const isPressedRun = pressedForThisRun();
    // The answer belongs to the run and the project the act was pressed for, never to another one
    // the page was given meanwhile.
    const isShown = (): boolean => isPressedRun() && pressedFor === activeProjectId;
    isSubmitting = true;
    runningAct = step;
    error = '';
    conflict = null;
    try {
      const result = await apiClient.stepProjectOnboarding(pressedFor, step, body);
      if (!isShown()) return;
      // The step answers its `409` as a body: a pair in use is no state of the run to show.
      const refusal = identityMarkRefusalIn(result);
      if (refusal) {
        markRefusal = refusal;
        return;
      }
      if (result.conflict) {
        // A step that sent fields replays them; a step the link itself answered replays the value
        // the runtime named as wanted.
        const retryBody =
          Object.keys(body).length > 0 ? body : { value: result.wanted_value ?? '' };
        conflict = {
          currentValue: result.current_value ?? '',
          wantedValue: result.wanted_value ?? String(body.value ?? ''),
          step,
          body: retryBody,
        };
        return;
      }
      // A mark and an identity that were recorded with the step's values are no unsent change any more.
      if (step === SET_ACT) {
        markTouched = false;
        identityDraft = null;
      }
      takeAnswer(result);
    } catch (err: unknown) {
      if (isShown()) error = actFailureText(err, $t('project.settings.update_failed'));
    } finally {
      if (isPressedRun()) {
        isSubmitting = false;
        runningAct = null;
      }
    }
  }

  /** Applies the operator's own choice again, on the revision the other client left behind. */
  async function applyConflictAgain(): Promise<void> {
    if (!conflict) return;
    const { step, body } = conflict;
    conflict = null;
    await applyStep(step, body);
  }

  /**
   * Keeps the other client's value and closes the card, without writing anything. Where the
   * refused act carried the identity, the person's own text and mark are given up with it: the
   * fields take what the run holds, and the next act sends that.
   */
  async function keepCurrentValue(): Promise<void> {
    const gaveUpIdentity = conflict?.step === SET_ACT;
    conflict = null;
    if (gaveUpIdentity) {
      identityDraft = null;
      markTouched = false;
      markRefusal = null;
      markErrors = false;
      readHeldMark();
    }
    if (activeProjectId) {
      await load();
    }
  }

  /** A link of the step, drawn as an act of its own. */
  interface StepLink {
    id: string;
    label: string;
  }

  /**
   * The links the runtime offers for this step that are acts of their own: the view's own acts
   * (recording the step's values, the question) are never repeated as a button of the same id.
   */
  const stepLinks = $derived<StepLink[]>(
    linkIds(run)
      .filter((id) => !OWN_ACTS.has(id))
      .map((id) => ({ id, label: linkLabel(id) })),
  );

  /**
   * @param value the run
   * @returns the ids of the links the runtime offers for its step
   */
  function linkIds(value: ProjectOnboardingState | null): string[] {
    const raw = value?.links;
    return raw && typeof raw === 'object' ? Object.keys(raw) : [];
  }

  /**
   * @param id the link's id
   * @returns its name from the catalogue: the enrolment's own act, or the name the setup's links
   *     share; a link the catalogue does not name yet keeps its id as words
   */
  function linkLabel(id: string): string {
    if (id === 'enrol') return $t('project.enrolment.action', { project: readyName });
    const key = `onboard.link.${id}`;
    return hasMessage(key) ? $t(key) : id.replaceAll('_', ' ');
  }

  /** Abandons a pre-enrolment run, after the operator confirmed that nothing was enrolled. */
  async function abandonRun(): Promise<void> {
    if (!beingAdded || isAbandoning) return;
    const isShown = pressedForThisRun();
    // The question stays while the act runs, busy: it is the control that shows the act running,
    // and a second confirmation sends nothing.
    isAbandoning = true;
    try {
      await apiClient.abandonOnboarding(beingAdded.abandon_link || beingAdded.checkout_path);
      if (!isShown()) return;
      // The run is given up, and with it what its forms hold: leaving asks nothing.
      leftByAct = true;
      await tick();
      if (!isShown()) return;
      navigateTo('projects');
    } catch (err: unknown) {
      if (isShown()) error = actFailureText(err, $t('project.adding.abandon_failed'));
    } finally {
      if (isShown()) {
        isAbandoning = false;
        confirmAbandon = false;
      }
    }
  }

  /**
   * Opens the chat, remembering the act that opened it when the browser did not focus that act
   * itself (a mouse click in Safari), so the focus goes back there when the dialog closes.
   *
   * @param event the click on _Ask about this step_
   */
  function openChat(event: MouseEvent): void {
    const opener = event.currentTarget as HTMLElement | null;
    chatReturnFocus = opener !== null && document.activeElement !== opener ? opener : null;
    chatOpen = true;
  }

  /**
   * Sends the operator's question to the setup's role. A question that was not sent stays in its
   * field, and the chat itself says why: the page behind the dialog is not where the operator reads.
   *
   * @param event the submit of the chat's form
   */
  async function sendChat(event: SubmitEvent): Promise<void> {
    event.preventDefault();
    const askedFor = activeProjectId;
    const text = chatDraft.trim();
    // A question and a step act both answer with the run: only one of them is under way at a time,
    // so the answer that arrives later is never the older state.
    if (!text || isChatting || isSubmitting || !askedFor) return;
    const isAskedRun = pressedForThisRun();
    const isShown = (): boolean => isAskedRun() && askedFor === activeProjectId;
    isChatting = true;
    // The question holds the acts back and names itself as the act that runs: no other act is
    // painted busy for it.
    isSubmitting = true;
    runningAct = CHAT_ACT;
    chatError = '';
    try {
      const answer = await apiClient.stepProjectOnboarding(askedFor, 'chat', { text });
      if (!isShown()) return;
      if (answer.conflict || identityMarkRefusalIn(answer)) {
        // A refusal the step answers as a body is no run to show and no turn of the chat.
        chatError = $t(CHAT_FAILED);
        return;
      }
      takeAnswer(answer);
      chatDraft = '';
    } catch (err: unknown) {
      if (isShown()) chatError = actFailureText(err, $t(CHAT_FAILED));
    } finally {
      if (isAskedRun()) {
        isChatting = false;
        isSubmitting = false;
        runningAct = null;
      }
    }
  }

  /**
   * @param environment the captured environment
   * @returns who captured it, in the interface language
   */
  function captureSource(environment: ProjectBuildEnvironment | null | undefined): string {
    if (environment?.source === 'web') {
      return $t('project.onboarding.build_env.source.web');
    }
    return $t('project.enrolment.build_env.login');
  }

  /**
   * @param rawDate an ISO timestamp
   * @returns the moment to the minute, in the interface language
   */
  function formatCapturedAt(rawDate?: string | null): string {
    return formatTime(rawDate, 'short', $currentLocale);
  }
</script>

<div class="project-onboarding" data-testid="project-onboarding-view">
  <div class="project-onboarding__frame">
    <header class="project-onboarding__header">
      <div>
        <h1 class="project-onboarding__title">
          {#if run?.checkout_path}
            {$t('project.onboarding.title', { project: run.checkout_path })}
          {:else}
            {$t('project.onboarding.title_new')}
          {/if}
        </h1>
        {#if run && !isComplete}
          <p class="project-onboarding__progress">
            {$t('project.adding.step', {
              step: currentStep,
              total: run.total_steps ?? PROJECT_STEPS.length,
              name: projectStepLabelOfNumber(currentStep, $t),
            })}
          </p>
        {/if}
      </div>
    </header>

    <!-- The step line wraps from tablet width up; only a phone scrolls it sideways, with a fade at
         the right edge as the visible scroll cue. While it is wider than its box it takes the Tab
         stop so the keyboard can scroll it (accessibility audit: scrollable-region-focusable).
         `nav` is not an interactive element, which is what the compiler's rule below objects to. -->
    <div class="step-line-wrap">
      <!-- svelte-ignore a11y_no_noninteractive_tabindex -->
      <nav
        class="step-line"
        tabindex={stepLineOverflows ? 0 : -1}
        bind:this={stepLine}
        aria-label={$t('project.onboarding.steps')}
      >
        <ol class="step-line__list">
          {#each stepRows as step (step.step)}
            <li
              class="step-line__item"
              class:step-line__item--current={step.status === 'current'}
              class:step-line__item--done={step.status === 'done'}
              class:step-line__item--skipped={step.status === 'skipped'}
              data-testid="project-step-{step.step}"
              aria-current={step.status === 'current' ? 'step' : undefined}
            >
              <span class="step-line__indicator" aria-hidden="true">
                {#if step.status === 'done'}<Icon
                    name="state.check"
                    size={16}
                  />{:else}{step.step}{/if}
              </span>
              <span class="step-line__label">{$t(stepKey(step.step))}</span>
              <span class="step-line__status sr-only">{$t(statusKey(step.status))}</span>
            </li>
          {/each}
        </ol>
      </nav>
      <span class="step-line__cue" aria-hidden="true"></span>
    </div>

    <main class="project-onboarding__main">
      {#if isLoading}
        <div class="state-card" role="status">
          <Skeleton shape="card" rows={3} label={$t('project.onboarding.loading')} />
        </div>
      {:else if loadError !== null || (projectId && !run)}
        <div class="state-card" data-testid="project-onboarding-error">
          <ErrorState
            code={loadError}
            params={{ project_id: activeProjectId ?? '…' }}
            actionLabel={$t('common.action.retry')}
            onAct={() => load()}
            titleLevel={2}
            announce={hasShownRun}
          />
        </div>
      {:else if goneRun !== null}
        <!-- The run is gone: the page says so and leads to the projects; it starts no other setup. -->
        <div class="state-card" data-testid="project-onboarding-gone">
          <div class="state-card__header">
            <h2 class="state-card__title">{$t('web.nav.gone', { name: goneRun })}</h2>
          </div>
          {#if unsentIdentity.length > 0}
            <!-- The explorer does not say whether the run was enrolled or abandoned: no reason here. -->
            <UnsentIdentity
              fields={unsentIdentity}
              isOvertaken={false}
              taking={false}
              disabled={false}
              ondrop={() => void dropUnsentIdentity()}
            />
          {/if}
          <div class="state-card__actions">
            <Button
              variant="secondary"
              on:click={() => navigateTo('projects')}
              data-testid="project-gone-to-projects"
            >
              {$t('project.ready.to_projects')}
            </Button>
          </div>
        </div>
      {:else if isComplete}
        <div class="state-card" data-testid="project-onboarding-complete">
          <div class="state-card__header">
            <span class="badge-success" aria-hidden="true"
              ><Icon name="state.check" size={16} /></span
            >
            <h2 class="state-card__title">
              {#if activeProjectId}
                <Link
                  href={pathForRoute('project', { projectId: activeProjectId }) ?? ''}
                  label={readyTitle}
                />
              {:else}
                {readyTitle}
              {/if}
            </h2>
            <!-- The run's `summary` is the runtime's own sentence and is not printed: a run that was
               read draws the card a run answered by its last act draws. -->
          </div>
          {#if skippedSteps.length > 0}
            <!-- What the run skipped, each with the reason the runtime gives, or the word alone. -->
            <dl class="ready-skipped" data-testid="project-ready-skipped">
              {#each skippedSteps as step (step.step)}
                <div class="ready-skipped__step">
                  <dt class="ready-skipped__name">{$t(stepKey(step.step))}</dt>
                  <dd class="ready-skipped__reason">{skippedText(step)}</dd>
                </div>
              {/each}
            </dl>
          {/if}
          <!-- The three actions of the project; a run that names no project leads to the projects. -->
          <div class="state-card__actions">
            {#if activeProjectId}
              <ActionBar acts={readyActs} onAct={runReadyAct} />
            {:else}
              <Button
                variant="secondary"
                on:click={() => navigateTo('projects')}
                data-testid="project-ready-to-projects"
              >
                {$t('project.ready.to_projects')}
              </Button>
            {/if}
          </div>
        </div>
      {:else if isNewRun}
        <!-- A form, so Enter in its one field presses the act, as it does for the pairing code. -->
        <form
          class="state-card"
          data-testid="project-checkout-step"
          novalidate
          onsubmit={(event) => {
            event.preventDefault();
            void startRun();
          }}
        >
          <div class="state-card__header">
            <h2 class="state-card__title">{$t('project.checkout.title')}</h2>
            <p class="state-card__summary">{$t('project.adding.path_hint')}</p>
          </div>
          <TextField
            id="project-checkout-path"
            label={$t('project.checkout.path')}
            placeholder={$t('project.adding.path_placeholder')}
            mono
            bind:value={checkoutDraft}
            readonly={isStarting}
            oninput={() => (checkoutTyped = true)}
            testid="project-checkout-path"
          />
          {#if error}
            <p class="error-text" role="alert">{error}</p>
          {/if}
          <div class="state-card__actions">
            <Button
              variant="primary"
              loading={isStarting}
              disabled={!checkoutDraft.trim()}
              type="submit"
              data-testid="project-checkout-start"
            >
              {$t('project.onboarding.start')}
            </Button>
          </div>
        </form>
      {:else if run}
        <div class="state-card" data-testid="project-onboarding-step">
          <div class="state-card__header">
            <!-- The run's summary names the current step ("Identity"), which the heading already
               names in the operator's language; printing both repeats the step (CC-F-05). -->
            <h2 class="state-card__title">{$t(stepKey(currentStep))}</h2>
            {#if run.checkout_path}
              <p class="state-card__scope mono">{run.checkout_path}</p>
            {/if}
            {#if !activeProjectId && currentStep !== 2}
              <p class="state-card__text" data-testid="project-step-in-terminal">
                {$t('project.adding.in_terminal')}
              </p>
            {/if}
          </div>

          {#if currentStep === 2}
            <!-- A form, so Enter in a field presses the step's main act, which stands at the card's
               foot and names this form. -->
            <form
              class="identity"
              id={IDENTITY_FORM}
              data-testid="project-identity-step"
              novalidate
              onsubmit={submitIdentity}
            >
              <h3 class="identity__title">{$t('project.identity.title')}</h3>
              <TextField
                label={$t('project.identity.id')}
                value={identity.id}
                mono
                autocomplete="off"
                spellcheck={false}
                hint={$t('project.identity.id_hint')}
                readonly={identityHeld}
                testid="project-identity-id"
                oninput={(event) =>
                  setIdentityField('id', (event.currentTarget as HTMLInputElement).value)}
              />
              <TextField
                label={$t('project.identity.name')}
                value={identity.name}
                autocomplete="off"
                readonly={identityHeld}
                testid="project-identity-name"
                oninput={(event) =>
                  setIdentityField('name', (event.currentTarget as HTMLInputElement).value)}
              />
              {#if typeof run?.pilot === 'boolean'}
                <CheckField
                  label={$t('project.identity.pilot')}
                  description={$t('project.identity.pilot_hint')}
                  checked={identity.pilot}
                  disabled={identityHeld}
                  testid="project-identity-pilot"
                  onchange={(checked) => setIdentityField('pilot', checked)}
                />
              {/if}
              {#if heldMarkFailed}
                <div class="identity-mark-unread" data-testid="project-identity-mark-unread">
                  <p class="identity-mark-unread__text" role="status">
                    {$t('common.mark.held_failed')}
                  </p>
                  <Button
                    variant="secondary"
                    size="sm"
                    loading={heldMarkReading}
                    on:click={readHeldMark}
                    data-testid="project-identity-mark-read-again"
                  >
                    {$t('common.action.retry')}
                  </Button>
                </div>
              {:else if heldMark !== undefined}
                <!-- A field of the mark the person changed is unsent text of this step. The proposal the
                   page writes into the fields raises no event, so it is never counted as a change. -->
                <div
                  class="identity__mark"
                  role="presentation"
                  oninput={() => {
                    if (conflict === null) markTouched = true;
                  }}
                  onchange={() => {
                    if (conflict === null) markTouched = true;
                  }}
                >
                  <IdentityMarkChoice
                    bind:this={markChoice}
                    subject="project"
                    projectId={identity.id}
                    current={heldMark}
                    restored={markTouched ? typedMark : null}
                    onchange={() => {
                      const shown = markChoice?.park();
                      if (shown?.touched) typedMark = shown;
                    }}
                    others={otherMarks}
                    refusal={markRefusal}
                    showErrors={markErrors}
                    disabled={identityHeld}
                    testid="project-identity-mark"
                  />
                </div>
              {/if}
            </form>
          {/if}

          {#if unsentIdentity.length > 0}
            <UnsentIdentity
              fields={unsentIdentity}
              isOvertaken
              taking={runningAct === BACK_ACT}
              disabled={isSubmitting && runningAct !== BACK_ACT}
              ontake={backLink ? () => void takeUnsentIdentity() : undefined}
              ondrop={() => void dropUnsentIdentity()}
            />
          {/if}

          {#if needsTerminal}
            <!-- A step that waits on the terminal says what is missing, the command that supplies it,
               how the run goes on, and offers the check that reads the machine again before the
               operator leaves the browser (PLAN-59 D3). -->
            <section class="needs-terminal" data-testid="project-needs-terminal">
              <h3 class="needs-terminal__title">
                <Icon name="state.alert" size={16} />
                {$t('project.needs_terminal.title')}
              </h3>
              <p class="needs-terminal__line">
                {$t('project.needs_terminal.missing', {
                  what: $t('project.needs_terminal.what'),
                })}
              </p>
              <p class="needs-terminal__command-label">{$t('project.needs_terminal.command')}</p>
              <span data-testid="project-needs-terminal-command">
                <CopyCommand command={run.build_environment?.command ?? CAPTURE_COMMAND} />
              </span>
              <p class="needs-terminal__line">{$t('project.needs_terminal.after')}</p>
            </section>
          {:else if currentStep === 3 && run.build_environment?.captured_at}
            <!-- The build environment belongs to the enrolment (project-onboarding.adoc#build-environment);
               while none is captured, the step above says what is missing and how to supply it. -->
            <section class="build-env" data-testid="project-build-environment">
              <h3 class="build-env__title">{$t('project.onboarding.build_env.title')}</h3>
              <p class="build-env__line">
                {$t('project.enrolment.build_env.captured', {
                  time: formatCapturedAt(run.build_environment.captured_at),
                })}
                · {captureSource(run.build_environment)}
              </p>
              {#if run.build_environment.variables}
                <details class="build-env__details">
                  <summary>{$t('project.onboarding.build_env.variables')}</summary>
                  <dl class="build-env__variables">
                    {#each Object.entries(run.build_environment.variables) as [name, value] (name)}
                      <div class="build-env__variable">
                        <dt class="mono">{name}</dt>
                        <dd class="mono">{value}</dd>
                      </div>
                    {/each}
                  </dl>
                </details>
              {/if}
            </section>
          {/if}

          {#if run.detected_domains?.length}
            <p class="state-card__text">
              {$t('project.architecture.domains', { list: run.detected_domains.join(', ') })}
            </p>
          {/if}
          {#if run.discovered_modules?.length}
            <p class="state-card__text">
              {$t('project.architecture.modules', {
                count: run.discovered_modules.length,
                build_systems: '',
              })}
            </p>
          {/if}

          {#if conflict}
            <section class="conflict" role="alert" data-testid="project-conflict">
              <h3 class="conflict__title">
                {$t('common.conflict.changed', { value: conflict.currentValue })}
              </h3>
              <p class="conflict__line">{$t('common.conflict.yours')}: {conflict.wantedValue}</p>
              <div class="conflict__actions">
                <Button
                  variant="ghost"
                  on:click={keepCurrentValue}
                  data-testid="project-conflict-keep"
                >
                  {$t('common.conflict.keep')}
                </Button>
                <Button
                  variant="primary"
                  on:click={applyConflictAgain}
                  data-testid="project-conflict-apply"
                >
                  {$t('common.conflict.apply_again')}
                </Button>
              </div>
            </section>
          {/if}

          {#if error}
            <p class="error-text" role="alert">{error}</p>
          {/if}

          <div class="state-card__actions">
            <div class="state-card__chat">
              <Button
                variant="ghost"
                disabled={!chatOffered}
                on:click={openChat}
                data-testid="project-chat-open"
              >
                {$t('project.onboarding.open_chat')}
              </Button>
              {#if !chatOffered}
                <span class="step-chat__reason" data-testid="project-chat-disabled"
                  >{chatReason}</span
                >
              {/if}
            </div>
            <!-- The main act first, then the other acts, then the menu; a phone stacks them in this
               order, so the act that discards the run is never the first one. -->
            <div class="state-card__acts">
              {#if currentStep === 2}
                <Button
                  variant="primary"
                  loading={runningAct === SET_ACT || awaitingMark}
                  disabled={!identity.id.trim() ||
                    !identity.name.trim() ||
                    !canSave ||
                    (isSubmitting && runningAct !== SET_ACT)}
                  disabledReason={!canSave ? $t('project.identity.enrol_in_terminal') : undefined}
                  type="submit"
                  form={IDENTITY_FORM}
                  data-testid="project-identity-save"
                >
                  {$t('project.identity.save')}
                </Button>
              {/if}
              {#if needsTerminal}
                <Button
                  variant="secondary"
                  loading={isRefreshing}
                  on:click={checkAgain}
                  data-testid="project-needs-terminal-check"
                >
                  {$t('project.needs_terminal.check_again')}
                </Button>
              {/if}
              {#if activeProjectId}
                {#each stepLinks as link (link.id)}
                  <Button
                    variant="secondary"
                    loading={runningAct === link.id}
                    disabled={isSubmitting && runningAct !== link.id}
                    on:click={() => applyStep(link.id)}
                    data-testid="project-step-link-{link.id}"
                  >
                    {link.label}
                  </Button>
                {/each}
              {/if}
              <RowMenu
                items={stepMenuItems}
                label={$t('project.action.more_for', { project: readyName })}
                advisory={$t('web.common.more.title')}
                confirmDestructive={false}
                data-testid="project-step-menu"
              />
            </div>
          </div>
        </div>
      {/if}
    </main>
  </div>
</div>

{#if chatOpen}
  <Dialog
    open={chatOpen}
    title={$t('project.chat.title')}
    onClose={() => (chatOpen = false)}
    testid="project-chat-drawer"
    returnFocusElement={chatReturnFocus}
  >
    <div class="chat-drawer__turns">
      {#if !run?.chat?.length}
        <p class="chat-drawer__empty">{$t('project.chat.no_turns')}</p>
      {/if}
      {#each run?.chat ?? [] as turn}
        <article class="chat-turn" class:chat-turn--untrusted={turn.untrusted}>
          <p class="chat-turn__role">{turn.role}</p>
          <p class="chat-turn__text">{turn.text}</p>
          {#if turn.untrusted}
            <p class="chat-turn__untrusted">{$t('project.chat.untrusted')}</p>
          {/if}
        </article>
      {/each}
    </div>

    <!-- A form, so Enter in the field sends the question as the act beside it does. -->
    <form class="chat-drawer__compose" novalidate onsubmit={sendChat}>
      <TextField
        label={$t('project.chat.question')}
        bind:value={chatDraft}
        readonly={isChatting}
        testid="project-chat-input"
      />
      <Button
        variant="primary"
        loading={isChatting}
        disabled={!chatDraft.trim() || !activeProjectId || (isSubmitting && !isChatting)}
        type="submit"
        data-testid="project-chat-send"
      >
        {$t('project.chat.send')}
      </Button>
    </form>
    {#if chatError}
      <p class="error-text" role="alert" data-testid="project-chat-error">{chatError}</p>
    {/if}
    {#if isChatting}
      <p class="chat-drawer__waiting">{$t('project.chat.waiting')}</p>
    {/if}

    <svelte:fragment slot="footer">
      <Button variant="ghost" on:click={() => (chatOpen = false)} data-testid="project-chat-close">
        {$t('project.chat.close')}
      </Button>
    </svelte:fragment>
  </Dialog>
{/if}

<svelte:window onfocus={refreshOnFocus} />

<!-- Leaving the page asks first while a form of the setup holds text that was not sent. -->
<UnsavedChangesGuard dirty={holdsTypedText} />

{#if confirmAbandon && beingAdded}
  <ConfirmDialog
    open={true}
    title={$t('project.adding.abandon_title', { path: beingAdded.checkout_path })}
    consequences={[$t('project.adding.abandon_confirm')]}
    actionLabel={$t('project.adding.abandon')}
    cancelLabel={$t('common.action.cancel')}
    busy={isAbandoning}
    testid="project-abandon-modal"
    onConfirm={abandonRun}
    onClose={() => (confirmAbandon = false)}
  />
{/if}

<style>
  .ready-skipped {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    margin: 0;
    font-size: var(--text-sm);
  }

  .ready-skipped__name {
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
  }

  .ready-skipped__reason {
    margin: 0;
    color: var(--color-text-secondary);
  }

  .identity {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    padding-block: var(--space-4);
    border-block-start: 1px solid var(--color-border);
  }

  .identity-mark-unread {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
  }

  .identity-mark-unread__text {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .identity__title {
    font-size: var(--text-base);
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
    margin: 0;
  }

  .needs-terminal {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-2);
    padding: var(--space-3);
    border: 1px solid var(--color-attention);
    border-radius: var(--radius-md);
    background-color: var(--color-attention-subtle);
  }

  .needs-terminal__title {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    font-size: var(--text-base);
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
    margin: 0;
  }

  .needs-terminal__line,
  .needs-terminal__command-label {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
    margin: 0;
  }

  .project-onboarding {
    min-height: 100vh;
    background-color: var(--color-bg-app);
    display: flex;
    flex-direction: column;
  }

  /* The frame is the one page column: the header, the step line and the card share its left edge. */
  .project-onboarding__frame {
    display: flex;
    flex: 1;
    flex-direction: column;
    inline-size: 100%;
    max-inline-size: 50rem;
    margin-inline: auto;
    padding-inline: var(--space-4);
  }

  .project-onboarding__header {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-3);
    align-items: flex-start;
    justify-content: space-between;
    padding-block: var(--space-6) var(--space-4);
  }

  .project-onboarding__title {
    font-size: var(--text-2xl);
    font-weight: 700;
    color: var(--color-text-primary);
  }

  .project-onboarding__progress {
    margin-top: var(--space-1);
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .step-line-wrap {
    position: relative;
    /* The horizontal scroll of the step line stays inside its own bar; the clip keeps a little
       room so the bar's focus ring is not cut. */
    overflow: clip;
    overflow-clip-margin: 4px;
  }

  .step-line {
    padding-block: var(--space-3);
    background-color: var(--color-bg-surface);
    border-block: 1px solid var(--color-border);
  }

  .step-line__list {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    min-inline-size: 0;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .step-line__cue {
    display: none;
  }

  .step-line__item {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    padding-block-end: var(--space-1);
    border-block-end: 1px solid var(--color-border);
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .step-line__item--current {
    color: var(--color-brand);
    font-weight: 600;
  }

  .step-line__item--done {
    color: var(--color-success);
  }

  .step-line__item--skipped {
    color: var(--color-attention-text);
  }

  .step-line__indicator {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 1.5rem;
    height: 1.5rem;
    border-radius: 50%;
    border: 1px solid currentColor;
  }

  .step-line__item--current .step-line__indicator {
    background-color: var(--color-brand);
    color: var(--color-on-brand);
    border-color: var(--color-brand);
  }

  .step-line__status {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .project-onboarding__main {
    flex: 1;
    width: 100%;
    padding-block: var(--space-8);
  }

  .state-card {
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-lg);
    padding: var(--space-6);
    box-shadow: var(--shadow-1);
  }

  .state-card__header {
    margin-bottom: var(--space-5);
  }

  .state-card__title {
    font-size: var(--text-xl);
    font-weight: 700;
    color: var(--color-text-primary);
  }

  .state-card__summary,
  .state-card__scope,
  .state-card__text {
    margin-top: var(--space-2);
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
    overflow-wrap: anywhere;
  }

  .state-card__scope {
    color: var(--color-text-muted);
  }

  .state-card__actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-3);
    margin-top: var(--space-5);
    border-top: 1px solid var(--color-border);
    padding-top: var(--space-4);
  }

  .state-card__chat {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
  }

  .state-card__acts {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: flex-end;
    gap: var(--space-3);
  }

  .build-env {
    margin-bottom: var(--space-4);
    padding-block: var(--space-4);
    border-block-start: 1px solid var(--color-border);
  }

  .build-env__title {
    font-size: var(--text-sm);
    font-weight: 600;
    color: var(--color-text-primary);
  }

  .build-env__line {
    margin-top: var(--space-1);
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
    overflow-wrap: anywhere;
  }

  .build-env__details {
    margin-top: var(--space-2);
    font-size: var(--text-sm);
  }

  .build-env__variables {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    margin-top: var(--space-2);
    max-height: 14rem;
    overflow-y: auto;
  }

  .build-env__variable {
    display: grid;
    grid-template-columns: minmax(8rem, 1fr) 2fr;
    gap: var(--space-3);
    font-size: var(--text-xs);
    overflow-wrap: anywhere;
  }

  .build-env__variable dt {
    color: var(--color-text-secondary);
  }

  .conflict {
    margin-top: var(--space-4);
    padding: var(--space-4);
    background-color: var(--color-attention-subtle);
    border: 1px solid var(--color-attention);
    border-radius: var(--radius-md);
  }

  .conflict__title {
    font-size: var(--text-base);
    font-weight: 600;
    color: var(--color-attention-text);
  }

  .conflict__line {
    margin-top: var(--space-1);
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .conflict__actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: var(--space-3);
    margin-top: var(--space-3);
  }

  .step-chat__reason {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .error-text {
    margin-top: var(--space-3);
    color: var(--color-danger);
    font-size: var(--text-sm);
  }

  .badge-success {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 3rem;
    height: 3rem;
    border-radius: 50%;
    background-color: var(--color-success);
    color: var(--color-on-brand);
    font-size: 1.5rem;
    font-weight: bold;
    margin-bottom: var(--space-3);
  }

  .chat-drawer__turns {
    flex: 1;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }

  .chat-drawer__empty {
    font-size: var(--text-sm);
    color: var(--color-text-muted);
  }

  .chat-turn {
    padding: var(--space-3);
    background-color: var(--color-bg-subtle);
    border-radius: var(--radius-md);
  }

  .chat-turn--untrusted {
    border-left: 3px solid var(--color-attention);
  }

  .chat-turn__role {
    font-size: var(--text-xs);
    font-weight: 600;
    color: var(--color-text-secondary);
  }

  .chat-turn__text {
    margin-top: var(--space-1);
    font-size: var(--text-sm);
    color: var(--color-text-primary);
    white-space: pre-wrap;
    overflow-wrap: anywhere;
  }

  .chat-turn__untrusted {
    margin-top: var(--space-1);
    font-size: var(--text-xs);
    color: var(--color-attention-text);
  }

  .chat-drawer__compose {
    display: flex;
    gap: var(--space-2);
    align-items: flex-end;
  }

  .chat-drawer__waiting {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  @media (max-width: 767px) {
    .step-line {
      overflow-x: auto;
    }

    .step-line__list {
      flex-wrap: nowrap;
      min-inline-size: max-content;
    }

    /* The visible scroll cue of the phone: a fade at the right edge of the step line. */
    .step-line__cue {
      display: block;
      position: absolute;
      inset-block: 0;
      inset-inline-end: 0;
      inline-size: 2rem;
      pointer-events: none;
      background: linear-gradient(to right, transparent, var(--color-bg-surface));
    }
  }

  @media (max-width: 640px) {
    .project-onboarding__frame {
      padding-inline: var(--space-3);
    }

    .project-onboarding__main {
      padding-block: var(--space-4);
    }

    .state-card {
      padding: var(--space-4);
    }

    .state-card__actions,
    .conflict__actions {
      flex-direction: column-reverse;
      align-items: stretch;
    }

    .state-card__acts {
      flex-direction: column;
      align-items: stretch;
    }

    .build-env__variable {
      grid-template-columns: 1fr;
      gap: 0;
    }
  }
</style>
