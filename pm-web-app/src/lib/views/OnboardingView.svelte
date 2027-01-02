<script lang="ts">
  import { SETTINGS_TABS } from '../routes';
  import { onDestroy, onMount, tick } from 'svelte';
  import { hasMessage, humanizeKey, t } from '../i18n';
  import Button from '../components/Button.svelte';
  import StepBar from '../components/StepBar.svelte';
  import {
    MACHINE_STEP_COUNT,
    MACHINE_STEP_KEYS,
    isLaterRun,
    servesLaterRun,
    stepOfRunState,
    stepOfState,
  } from '../machineSteps';
  import WizardFooter from '../templates/WizardFooter.svelte';
  import WizardPage from '../templates/WizardPage.svelte';
  import ProjectOnboardingView from './ProjectOnboardingView.svelte';
  import ScreenHost from './onboarding/ScreenHost.svelte';
  import {
    preselectedLinkId,
    screenFor,
    screenNameFor,
    type OfferedLink,
    type OnboardingScreenContext,
    type OnboardingState,
  } from './onboarding/screens';
  import {
    runtimeStore,
    loadOnboardingState,
    stepOnboarding,
    startOnboardingAuto,
    completedStepNumbers,
    navigateTo,
    openMachineAspect,
    replaceAddress,
  } from '../stores/runtime';

  /**
   * The onboarding frame: the step bar, the frame's own header on a phone, and the one screen the
   * registry names for the current state (`./onboarding/screens.ts`). A state no screen claims
   * draws the fallback, which names the terminal command and never prints the state's id.
   *
   * This view holds no chain of `{:else if}` per state any more: a new state is a new screen in the
   * registry, and the registry test fails the build for a state of the mock no screen claims.
   */

  let isSubmitting = false;
  let selectedStep: number | null = null;
  let loadFailed = false;
  /** The page's own content, where a recovered step's heading is looked for. */
  let page: HTMLElement | undefined;
  /** The newest state read, so an older answer never replaces a newer screen with the error card. */
  let readSeq = 0;

  onMount(async () => {
    // Pull the state the runtime reports; a machine that is not paired keeps the local one.
    const seq = ++readSeq;
    // The read that opens the setup: what moved while it was not open was not answered elsewhere.
    const state = await loadOnboardingState({ opening: true });
    // A Back or Retry that answered first owns the screen: this older mount read must not hide it.
    if (seq === readSeq) loadFailed = state === null && $runtimeStore.isPaired;
    // The mount read has answered: a settings state from here on is a fresh return, not the stale
    // one the store still held while a Change opened its later run.
    stateSettled = true;
  });

  // The line *Answered elsewhere* and the word that a step did not open belong to one visit of
  // this page: an earlier visit's line, or one a read set while the page was closed, is gone
  // before the page draws, and both leave with it.
  runtimeStore.update((s) => (s.onboardingMoved ? { ...s, onboardingMoved: false } : s));
  onDestroy(() =>
    runtimeStore.update((s) => ({
      ...s,
      onboardingUnopened: null,
      onboardingUnopenedWorking: false,
      onboardingMoved: false,
    })),
  );

  $: isProjectOnboarding = $runtimeStore.currentRoute === 'project-onboarding';

  $: onboardingState = $runtimeStore.onboarding;
  $: currentState = onboardingState ?? $runtimeStore.currentState;
  $: stateId = currentState?.state || 'onboard.mode';
  // A state answered in the terminal or on another device replaced the one that was open here.
  $: answeredElsewhere = $runtimeStore.onboardingMoved === true;
  // The bar marks the step of the state on screen, read from the state's id alone.
  $: activeStep = stepOfState(stateId);
  // The bar alone follows the automatic run's lines; what a later run reads stays the state's id.
  $: barStep = stepOfRunState(currentState);
  $: doneSteps = completedStepNumbers($runtimeStore.completedSteps, currentState);

  // The one screen of the current state; `null` draws the fallback.
  $: screen = screenFor(stateId);

  /**
   * A later run from the machine settings: the machine is set up, and the page shows one aspect run
   * again (`machine-settings.adoc`, The Aspects). The bar then shows that aspect alone.
   */
  $: laterRun = isLaterRun($runtimeStore.isOnboarded, stateId);
  $: laterRunStep =
    laterRun && activeStep >= 1 && activeStep <= MACHINE_STEP_COUNT ? activeStep : null;

  /**
   * Whether the screens draw a later run: a later run from the settings, or a step opened from the
   * automatic run's result to change it, which this browser marked when it opened it and which the
   * state says itself where it serves its aspect (a page loaded again has only that). The bar keeps
   * every step in the second case: the first run is not over there.
   */
  $: laterRunScreen =
    laterRunStep !== null ||
    servesLaterRun(currentState) ||
    ($runtimeStore.onboardingChange === true &&
      activeStep >= 1 &&
      activeStep <= MACHINE_STEP_COUNT);

  /** The aspect a Change asked for and that did not open, or `null`. */
  $: unopenedAspect = $runtimeStore.onboardingUnopened ?? null;

  /**
   * Whether the later run cannot be shown: its step did not open, or the runtime stands in a state
   * no screen of the setup draws. A state the terminal answers keeps the terminal's sentence.
   */
  $: cannotOpen =
    unopenedAspect !== null ||
    (laterRun && !stateId.startsWith('entry.') && screenNameFor(stateId) === 'missing');

  $: offeredLinks = getLinks(currentState);

  /**
   * Reads the links a state offers, keeping the order the runtime reported.
   *
   * The primary act is the link the runtime marks `preselected` in the state's operator envelope
   * (`operator.links[]`), wherever it stands; a state that marks none has no primary act.
   *
   * @param state the state to read
   * @returns the links
   */
  function getLinks(state: typeof currentState): OfferedLink[] {
    if (!state) return [];
    const rawLinks = onboardingState?.links ?? state.links ?? state._links;
    if (!rawLinks || typeof rawLinks !== 'object') return [];

    const preselected = preselectedLinkId(onboardingState ?? state);
    return Object.keys(rawLinks).map((id) => ({ id, isPrimary: id === preselected }));
  }

  /**
   * The label of a link, from the catalogue. A link id the catalogue does not know reads as words,
   * never as the raw id: the id is the wire's, and no wire token belongs on screen.
   *
   * A later run's implicit `step_out` (and a `back` that leaves the run) is the design's *Back to
   * the settings*, not a generic step back. The way back of a screen inside the run, as the
   * dictation methods' to the roles, stays a step back.
   *
   * @param id the link's id
   * @returns its label
   */
  function linkLabel(id: string): string {
    if ((id === 'step_out' || id === 'back') && laterRunScreen && leavesTheRun(id)) {
      return $t('web.settings.back');
    }
    const key = `onboard.link.${id}`;
    const label = $t(key);
    return label === key ? humanizeKey(id) : label;
  }

  /**
   * Whether a link of a later run leaves the run: the state it leads to is of no step. A link that
   * names no state it leads to is the run's own way out, as the runtime offers it.
   *
   * @param id the link's id
   * @returns whether the link leads out of the aspect's run
   */
  function leavesTheRun(id: string): boolean {
    const link: unknown = (onboardingState?.links ?? currentState?.links)?.[id];
    const next = typeof link === 'object' && link !== null ? (link as { next?: unknown }).next : '';
    if (typeof next !== 'string' || next === '') return true;
    const step = stepOfState(next);
    return step < 1 || step > MACHINE_STEP_COUNT;
  }

  /**
   * @param ids the link ids, in the order they are preferred
   * @returns the first of them the state offers, or `undefined`
   */
  function linkBy(...ids: string[]): OfferedLink | undefined {
    for (const id of ids) {
      const found = offeredLinks.find((l) => l.id === id);
      if (found) return found;
    }
    return undefined;
  }

  /** The settings state whose frame the view returned to, so its own answer is not replayed. */
  let returnedFromOnboarding = '';

  /**
   * Whether the mount read has answered. A stale settings state the store still holds must not drive
   * the return: the requested step of a Change opens before that state is replaced.
   */
  let stateSettled = false;

  /** Whether the state belongs to the settings frame, whose own view draws it. */
  $: isSettingsState = stateId.startsWith('settings.') && unopenedAspect === null;

  // A state of the settings frame belongs to the settings view: the onboarding answered a Change
  // (its `set`) or its `back`, so the app returns to the settings rather than drawing a fallback with
  // no screen of its own (`machine-settings.adoc:65`). Only a state that arrives after the mount read
  // counts, and only on the onboarding's own route: the entry is replaced, so Back never replays the
  // navigation into a loop.
  // While a Change is under way it may pass the settings on its way out of another aspect's run: the
  // page then waits for the state the Change ends in.
  $: if (
    stateSettled &&
    isSettingsState &&
    !$runtimeStore.onboardingOpening &&
    $runtimeStore.currentRoute === 'onboarding' &&
    returnedFromOnboarding !== stateId
  ) {
    returnedFromOnboarding = stateId;
    // The tab the Change started on, where it is one of the settings': the first tab otherwise.
    const tab = SETTINGS_TABS.find((id) => id === $runtimeStore.onboardingReturnTab);
    runtimeStore.update((s) => ({ ...s, onboardingReturnTab: null }));
    replaceAddress(tab ? { route: 'settings', tab } : { route: 'settings' });
  }

  /**
   * Takes the step a link names; a refused step leaves the state as it is (the store's own rule).
   *
   * @param id the link's id
   * @param body what the step records
   * @returns whether the runtime took the step, or nothing where no step was sent
   */
  async function handleLinkClick(
    id: string,
    body: Record<string, unknown> = {},
  ): Promise<boolean | undefined> {
    if (isSubmitting) return undefined;
    isSubmitting = true;
    declinedConsent = null;
    try {
      return await stepOnboarding(id, body);
    } finally {
      isSubmitting = false;
    }
  }

  /**
   * The consent state whose *Not now* was the last act, or `null`. The screen that follows says that
   * nothing was done (`consents.adoc`, What no does); the next act forgets it.
   */
  let declinedConsent: string | null = null;

  /**
   * Declines a consent: takes the link, and keeps which state was declined.
   *
   * @param id the link that declines
   * @param body what the step records
   */
  async function handleDecline(id: string, body: Record<string, unknown> = {}): Promise<void> {
    if (isSubmitting) return;
    const declined = stateId;
    await handleLinkClick(id, body);
    declinedConsent = declined;
  }

  /** Asks again for the step that did not open, or reads the state again where none was asked. */
  async function retryLaterRun(): Promise<void> {
    if (unopenedAspect === null) {
      await readAgain();
      return;
    }
    if (isSubmitting) return;
    isSubmitting = true;
    try {
      await openMachineAspect(unopenedAspect);
    } finally {
      isSubmitting = false;
    }
  }

  async function handleAuto() {
    if (isSubmitting) return;
    isSubmitting = true;
    declinedConsent = null;
    try {
      await startOnboardingAuto();
    } finally {
      isSubmitting = false;
    }
  }

  /**
   * Reads the state again and moves the focus to the step it recovers.
   *
   * Used by the fallback's Back and by the error card's Retry. A read that fails keeps the error
   * card, so a failed read is never silent. A read that succeeds focuses the recovered step's
   * heading: the screen host that mounts here has never seen a state, so its own first-render rule
   * would otherwise leave the focus on the page.
   */
  async function readAgain(): Promise<void> {
    const seq = ++readSeq;
    const state = await loadOnboardingState();
    // A newer read has answered since this one started: its screen wins, so this answer is dropped.
    if (seq !== readSeq) return;
    loadFailed = state === null && $runtimeStore.isPaired;
    if (loadFailed) return;
    await tick();
    // The screen's own heading, in the card: an open summary of a done step stands before the card
    // and has a heading too.
    const heading = page?.querySelector<HTMLElement>(
      '.wizard-page__card h1, .wizard-page__card h2',
    );
    if (!heading) return;
    if (!heading.hasAttribute('tabindex')) heading.setAttribute('tabindex', '-1');
    heading.focus();
  }

  /**
   * Leaves a state the app cannot draw: the runtime's state is read again.
   *
   * The fallback's Back never touches the browser history: `history.length > 1` counts pages that
   * are not this app at all (a pairing page, another origin), so stepping back could leave the app
   * or bounce. Re-reading the state keeps the operator on the fallback's own step.
   */
  function goBack(): void {
    void readAgain();
  }

  /** The summaries of the done steps, as the runtime reports them per aspect. */
  $: stepSummaries = buildStepSummaries(onboardingState);

  function buildStepSummaries(state: typeof onboardingState): Record<string, string> {
    const summaries: Record<string, string> = {};
    const reported = state?.step_summaries;
    if (reported && typeof reported === 'object') {
      for (const [step, value] of Object.entries(reported as Record<string, unknown>)) {
        summaries[String(step)] = String(value);
      }
    }
    const aspects = state?.aspects ?? state?.completed_aspects;
    if (Array.isArray(aspects)) {
      for (const aspect of aspects as Array<Record<string, unknown>>) {
        const step = aspect.step ?? aspect.number;
        const summary = aspect.summary ?? aspect.value;
        if (step !== undefined && summary !== undefined) {
          summaries[String(step)] = String(summary);
        }
      }
    }
    return summaries;
  }

  function selectStep(step: number): void {
    selectedStep = step === 0 ? null : step;
  }

  function stringField(name: string): string | undefined {
    const value = currentState?.[name];
    return typeof value === 'string' && value.length > 0 ? value : undefined;
  }

  // Shared frozen sentinel so absent array fields keep reference identity across store updates.
  const EMPTY_ARRAY: readonly unknown[] = Object.freeze([]);

  function arrayField<T>(name: string): readonly T[] {
    const value = currentState?.[name];
    return Array.isArray(value) ? (value as readonly T[]) : (EMPTY_ARRAY as readonly T[]);
  }

  /**
   * The harness scan the run has seen, kept while the onboarding stays mounted.
   *
   * `catalogue.select` publishes the model rows and nothing else, so a harness that cannot list its
   * models — and therefore has no row — is named by no fact of that state. The scan of the
   * harness step is the one fact that names it, and keeping it here gives that harness its group
   * and its text field instead of dropping it silently (PLAN-59 D5; the engine's row publishes no
   * fact naming a harness with zero rows, which the landing records as a contract gap).
   */
  let scannedHarnesses: ReadonlyArray<Record<string, unknown>> = [];

  $: if (Array.isArray(currentState?.harnesses) && currentState.harnesses.length > 0) {
    scannedHarnesses = currentState.harnesses as Array<Record<string, unknown>>;
  }

  /**
   * The names of the harnesses the onboarding knows: the state's own `harnesses[]` where it names
   * any, else the scan the run saw.
   *
   * @param stateHarnesses the state's `harnesses[]`, when it carries one
   * @param scanned the harnesses the scan listed
   * @returns the display name per harness id
   */
  function harnessNamesFrom(
    stateHarnesses: unknown,
    scanned: ReadonlyArray<Record<string, unknown>>,
  ): Record<string, string> {
    const names: Record<string, string> = Object.create(null);
    const listed =
      Array.isArray(stateHarnesses) && stateHarnesses.length > 0 ? stateHarnesses : scanned;
    for (const harness of listed as Array<Record<string, unknown>>) {
      const label = harness.display_name ?? harness.name;
      if (harness.harness_id && label) {
        names[String(harness.harness_id)] = String(label);
      }
    }
    return names;
  }

  $: harnessNameMap = harnessNamesFrom(currentState?.harnesses, scannedHarnesses);

  /**
   * The action the consent's primary button names: the act of the state's own question where the
   * catalogue has one (`onboard.<state>.action`), since two states may ask under one kind; else
   * the act of the kind the runtime reports; a kind without a catalogue entry falls back to the
   * link's own label.
   *
   * @param rememberedOnly whether the screen offers the remembered answer alone, as it reads it
   *   from the state: the act is then never the one-run answer
   * @returns the words of the act
   */
  function consentAction(rememberedOnly = false): string {
    const own = `onboard.${stateId}.action`;
    if (hasMessage(own)) return $t(own);
    const kind = stringField('kind') ?? '';
    if (kind) {
      const key = `onboard.consent.action.${kind}`;
      if (hasMessage(key)) return $t(key);
    }
    const primary =
      (rememberedOnly ? undefined : offeredLinks.find((l) => l.id === 'yes')) ??
      offeredLinks.find((l) => l.id === 'remember' || l.id === 'yes_remember') ??
      offeredLinks.find((l) => l.isPrimary);
    return primary ? linkLabel(primary.id) : $t('common.consent.yes');
  }

  /** The step numbers the overview lists: the one list the intro's count comes from. */
  const MACHINE_STEPS = MACHINE_STEP_KEYS.map((_, index) => index + 1);

  /**
   * @param step the step number, 1-based
   * @returns the catalogue key suffix of the step's name
   */
  function stepKey(step: number): string {
    return MACHINE_STEP_KEYS[step - 1] ?? 'done';
  }

  // Everything a screen reads and reports: the runtime conversation stays with this view.
  $: view = {
    state: (currentState ?? null) as OnboardingState | null,
    links: offeredLinks,
    busy: isSubmitting,
    doneSteps,
    laterRun: laterRunScreen,
    summaries: stepSummaries,
    machineSteps: MACHINE_STEPS,
    onLink: (id: string, body: Record<string, unknown> = {}) => handleLinkClick(id, body),
    onDecline: (id: string, body: Record<string, unknown> = {}) => void handleDecline(id, body),
    declinedConsent,
    onAuto: () => void handleAuto(),
    onBack: goBack,
    refusal: $runtimeStore.onboardingRefusal ?? null,
    unopened: cannotOpen
      ? {
          onRetry: () => void retryLaterRun(),
          onSettings: () => navigateTo('settings'),
          working: unopenedAspect !== null && $runtimeStore.onboardingUnopenedWorking === true,
        }
      : undefined,
    stepKey,
    field: stringField,
    arrayField,
    linkLabel,
    consentAction,
    harnessNames: harnessNameMap,
    linkBy,
  } satisfies OnboardingScreenContext;
</script>

{#snippet stepBar()}
  <!-- A later run shows its own aspect alone; where it has none to show, the bar is not drawn. -->
  {#if !laterRun || laterRunStep !== null}
    <StepBar
      activeStep={barStep}
      completedSteps={doneSteps}
      {selectedStep}
      summaries={stepSummaries}
      onSelectStep={selectStep}
      only={laterRunStep}
    />
  {/if}
{/snippet}

{#if isProjectOnboarding}
  <ProjectOnboardingView
    projectId={$runtimeStore.selectedProjectId ?? null}
    onboardingId={$runtimeStore.selectedOnboardingId ?? null}
  />
{:else}
  <div class="onboarding" data-testid="onboarding-view">
    <main class="onboarding__main" bind:this={page}>
      {#if isSettingsState && !loadFailed}
        <!-- The settings frame draws this state; the app is on its way there (`machine-settings.adoc:65`). -->
        {@render stepBar()}
      {:else}
        <WizardPage>
          <svelte:fragment slot="steps">{@render stepBar()}</svelte:fragment>
          {#if loadFailed}
            <div class="state-card" role="alert">
              <h1 class="state-card__title">{$t('onboard.error.no_state')}</h1>
              <WizardFooter class="state-card__actions">
                <Button variant="secondary" on:click={readAgain}>
                  {$t('onboard.error.retry')}
                </Button>
              </WizardFooter>
            </div>
          {:else}
            {#if $runtimeStore.onboardingRefusal}
              <p class="onboarding__refusal" role="alert" data-testid="onboarding-refusal">
                {$runtimeStore.onboardingRefusal}
              </p>
            {/if}
            <!-- The place stands before its line does, so the line's arrival is announced. -->
            <div class="onboarding__moved" role="status" data-testid="onboarding-moved">
              {#if answeredElsewhere}
                <p>{$t('web.onboard.state_moved')}</p>
              {/if}
            </div>
            <ScreenHost screen={cannotOpen ? null : screen} {view} />
          {/if}
        </WizardPage>
      {/if}
    </main>
  </div>
{/if}

<style>
  .onboarding {
    display: flex;
    flex-direction: column;
    /* The page stands below the top bar: it fills the frame's band, never the window's height. */
    min-block-size: 100%;
    background-color: var(--color-bg-app);
  }

  .onboarding__main {
    flex: 1;
  }

  /* Answered elsewhere: one quiet line above the state the server moved to. */
  .onboarding__moved > p {
    margin-bottom: var(--space-4);
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .onboarding__refusal {
    margin-bottom: var(--space-4);
    padding: var(--space-3) var(--space-4);
    border: 1px solid var(--color-border-strong);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-subtle);
    color: var(--color-text-primary);
    font-size: var(--text-sm);
  }
</style>
