<script lang="ts">
  import { t } from '../i18n';
  import Button from './Button.svelte';
  import WizardFooter from '../templates/WizardFooter.svelte';
  import { uniqueId } from '../utils/uniqueId';

  /**
   * The one consent pattern of the onboarding (shared with the terminal client). It fills the wizard's
   * card and draws the wizard's footer; the surface is the template's.
   *
   * It adds nothing the server did not state: each field is shown only when the consent kind
   * states it, the remember choice is a choice inside the screen (so the primary button stays one
   * action), and a consent that is never remembered says so instead of offering the choice. A
   * consent with one answer draws no choice at all: a lone radio button chooses nothing.
   */

  /** One of several consents a state asks at once, each with what it runs and its tokens. */
  interface ConsentItem {
    /** The consent's kind, the item's key. */
    kind: string;
    /** What the consent allows, as a line. */
    title: string;
    runs?: string;
    tokens?: string;
  }

  /** An optional consent among the items: its own answer, yes or without it. */
  interface OptionalAnswer {
    /** The kind of the item the answer belongs to. */
    kind: string;
    /** The words of the answer that goes on without it. */
    withoutLabel: string;
    /** Whether the operator chose to go on without it. */
    without: boolean;
    onChange: (without: boolean) => void;
  }

  export let title: string;
  /** The runtime's summary: the heading where the catalogue title is unusable, otherwise the sentence under it. */
  export let summary: string | undefined = undefined;
  export let looksFor: string | undefined = undefined;
  export let inDir: string | undefined = undefined;
  export let runs: string | undefined = undefined;
  /** Where what the consent allows sends data, for the kinds that send any. */
  export let sends: string | undefined = undefined;
  /** What the consent installs, where it installs anything. */
  export let installs: string | undefined = undefined;
  /** What the consent fetches over the network, where it fetches anything. */
  export let fetches: string | undefined = undefined;
  export let never: string | undefined = undefined;
  export let tokens: string | undefined = undefined;
  export let canRemember = true;
  export let primaryLabel: string | undefined = undefined;
  export let declineLabel: string | undefined = undefined;
  export let busy = false;
  /** Why the consent cannot be given; the accept act is then disabled with this reason. */
  export let acceptNotOffered: string | undefined = undefined;
  /** Why the consent cannot be declined; the decline act is then disabled with this reason. */
  export let declineNotOffered: string | undefined = undefined;
  /** A kind that only accepts the remembered grant offers no one-run choice. */
  export let rememberedOnly = false;

  export let onAccept: (remember: boolean) => void = () => {};
  export let onDecline: () => void = () => {};
  /**
   * A third answer the state offers beside yes and no (`no_advice` on the catalogue consent): the
   * label and the act, shown only where the state states it.
   */
  export let declineWithoutAdviceLabel: string | undefined = undefined;
  export let onDeclineWithoutAdvice: (() => void) | undefined = undefined;

  /**
   * The way back the state offers beside its answers (_Back to the settings_ on a later run): the
   * label and the act, drawn at the start of the row only where the state has the link.
   */
  export let backLabel: string | undefined = undefined;
  export let onBack: (() => void) | undefined = undefined;

  /** Whether the last act was this consent's decline and the state stayed: nothing was done. */
  export let nothingDone = false;
  /** The consents of a state that asks several at once; empty for a state that asks one. */
  export let items: readonly ConsentItem[] = [];
  /** The answer of the optional consent among the items, where the state has one. */
  export let optional: OptionalAnswer | undefined = undefined;

  let remember = rememberedOnly;

  /** The name of the optional answer's group, so two boxes on a page never share one. */
  const optionalName = uniqueId('consent-optional');

  $: optionalItem = optional ? items.find((item) => item.kind === optional?.kind) : undefined;
</script>

<section class="consent-box" data-testid="consent-box">
  <h2 class="consent-box__title" tabindex="-1">{title}</h2>
  {#if summary}
    <p class="consent-box__summary">{summary}</p>
  {/if}
  <!-- The place stands before its line does, so the line's arrival is announced. -->
  <div class="consent-box__nothing" role="status">
    {#if nothingDone}
      <p>{$t('common.consent.nothing_done')}</p>
    {/if}
  </div>

  {#if items.length > 0}
    <ol class="consent-box__items">
      {#each items as item (item.kind)}
        <li class="consent-box__item" data-testid="consent-item">
          <p class="consent-box__item-title">{item.title}</p>
          <dl class="consent-box__fields consent-box__fields--item">
            {#if item.runs}
              <div class="consent-box__row">
                <dt class="consent-box__label">{$t('common.consent.field.runs')}</dt>
                <dd class="consent-box__value mono">{item.runs}</dd>
              </div>
            {/if}
            {#if item.tokens}
              <div class="consent-box__row">
                <dt class="consent-box__label">{$t('common.consent.field.tokens')}</dt>
                <dd class="consent-box__value">{item.tokens}</dd>
              </div>
            {/if}
          </dl>
        </li>
      {/each}
    </ol>
  {/if}

  <dl class="consent-box__fields">
    {#if looksFor}
      <div class="consent-box__row">
        <dt class="consent-box__label">{$t('common.consent.field.looks_for')}</dt>
        <dd class="consent-box__value">{looksFor}</dd>
      </div>
    {/if}
    {#if inDir}
      <div class="consent-box__row">
        <dt class="consent-box__label">{$t('common.consent.field.in')}</dt>
        <dd class="consent-box__value mono">{inDir}</dd>
      </div>
    {/if}
    {#if runs}
      <div class="consent-box__row">
        <dt class="consent-box__label">{$t('common.consent.field.runs')}</dt>
        <dd class="consent-box__value mono">{runs}</dd>
      </div>
    {/if}
    {#if sends}
      <div class="consent-box__row">
        <dt class="consent-box__label">{$t('common.consent.field.sends')}</dt>
        <dd class="consent-box__value">{sends}</dd>
      </div>
    {/if}
    {#if installs}
      <div class="consent-box__row">
        <dt class="consent-box__label">{$t('common.consent.field.installs')}</dt>
        <dd class="consent-box__value">{installs}</dd>
      </div>
    {/if}
    {#if fetches}
      <div class="consent-box__row">
        <dt class="consent-box__label">{$t('common.consent.field.fetches')}</dt>
        <dd class="consent-box__value">{fetches}</dd>
      </div>
    {/if}
    {#if never}
      <div class="consent-box__row">
        <dt class="consent-box__label">{$t('common.consent.field.never')}</dt>
        <dd class="consent-box__value">{never}</dd>
      </div>
    {/if}
    {#if tokens}
      <div class="consent-box__row">
        <dt class="consent-box__label">{$t('common.consent.field.tokens')}</dt>
        <dd class="consent-box__value">{tokens}</dd>
      </div>
    {/if}
  </dl>

  {#if optional && optionalItem}
    <fieldset class="consent-box__choice" role="radiogroup" aria-label={optionalItem.title}>
      <legend class="consent-box__legend">{optionalItem.title}</legend>
      <label class="consent-box__option">
        <input
          type="radio"
          name={optionalName}
          checked={!optional.without}
          onchange={() => optional?.onChange(false)}
        />
        <span>{$t('common.consent.yes')}</span>
      </label>
      <label class="consent-box__option">
        <input
          type="radio"
          name={optionalName}
          checked={optional.without}
          onchange={() => optional?.onChange(true)}
        />
        <span>{optional.withoutLabel}</span>
      </label>
    </fieldset>
  {/if}

  {#if rememberedOnly}
    <!-- One answer, the remembered one: the act names it, and this line says where it is taken back. -->
    <p class="consent-box__once">{$t('common.consent.withdraw_hint')}</p>
  {:else if canRemember}
    <fieldset class="consent-box__choice">
      <legend class="sr-only">{$t('common.consent.yes')}</legend>
      <label class="consent-box__option">
        <input
          type="radio"
          name="consent-remember"
          checked={!remember}
          onchange={() => (remember = false)}
        />
        <span>{$t('common.consent.yes')}</span>
      </label>
      <label class="consent-box__option">
        <input
          type="radio"
          name="consent-remember"
          checked={remember}
          onchange={() => (remember = true)}
          data-testid="consent-remember"
        />
        <span>{$t('common.consent.yes_remember')}</span>
        <span class="consent-box__hint">{$t('common.consent.withdraw_hint')}</span>
      </label>
    </fieldset>
  {:else}
    <p class="consent-box__once">{$t('common.consent.once_only')}</p>
  {/if}

  <WizardFooter class="consent-box__actions">
    {#snippet back()}
      {#if onBack}
        <Button variant="secondary" on:click={onBack} disabled={busy} data-testid="consent-back">
          {backLabel ?? $t('common.action.back')}
        </Button>
      {/if}
      <Button
        variant="ghost"
        on:click={onDecline}
        disabled={busy || declineNotOffered !== undefined}
        disabledReason={declineNotOffered}
        data-testid="consent-decline"
      >
        {declineLabel ?? $t('common.consent.no')}
      </Button>
    {/snippet}
    {#if onDeclineWithoutAdvice}
      <Button
        variant="secondary"
        on:click={onDeclineWithoutAdvice}
        disabled={busy}
        data-testid="consent-no-advice"
      >
        {declineWithoutAdviceLabel ?? $t('common.consent.no')}
      </Button>
    {/if}
    <Button
      variant="primary"
      on:click={() => onAccept(remember)}
      loading={busy}
      disabled={acceptNotOffered !== undefined}
      disabledReason={acceptNotOffered}
      data-testid="consent-accept"
    >
      {primaryLabel ?? $t('common.consent.yes')}
    </Button>
  </WizardFooter>
</section>

<style>
  .consent-box__title {
    font-size: var(--text-lg);
    font-weight: var(--weight-semibold);
    margin-bottom: var(--space-4);
    color: var(--color-text-primary);
  }

  .consent-box__summary {
    font-size: var(--text-base);
    color: var(--color-text-secondary);
    margin-bottom: var(--space-4);
  }

  /* Nothing was done: one quiet line under the title, never the look of an error. */
  .consent-box__nothing > p {
    margin-bottom: var(--space-4);
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .consent-box__items {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    margin-bottom: var(--space-5);
    padding-inline-start: var(--space-6);
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .consent-box__item-title {
    margin-bottom: var(--space-2);
  }

  .consent-box__fields--item {
    margin-bottom: 0;
  }

  .consent-box__legend {
    margin-bottom: var(--space-2);
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .consent-box__fields {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    margin-bottom: var(--space-5);
  }

  .consent-box__row {
    display: grid;
    grid-template-columns: 8rem 1fr;
    gap: var(--space-4);
    font-size: var(--text-sm);
  }

  .consent-box__label {
    font-weight: var(--weight-medium);
    color: var(--color-text-secondary);
  }

  .consent-box__value {
    color: var(--color-text-primary);
    overflow-wrap: anywhere;
  }

  .consent-box__choice {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    border: none;
    margin-bottom: var(--space-5);
  }

  .consent-box__option {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .consent-box__hint {
    color: var(--color-text-muted);
    font-size: var(--text-xs);
  }

  .consent-box__once {
    margin-bottom: var(--space-5);
    font-size: var(--text-sm);
    color: var(--color-text-muted);
  }

  @media (max-width: 767px) {
    .consent-box__row {
      grid-template-columns: 1fr;
      gap: var(--space-1);
    }
  }
</style>
