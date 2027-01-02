<script lang="ts" module>
  /** One field of the identity the person changed and another client recorded first. */
  export interface UnsentField {
    /** The field's name, as its step shows it. */
    label: string;
    /** What was recorded, or `null` where the run does not say it. */
    recorded: string | null;
    /** What the person typed. */
    yours: string;
  }
</script>

<script lang="ts">
  import { t } from '../i18n';
  import Button from './Button.svelte';

  /**
   * The identity a person typed at ② while another client recorded one and moved the run on, or
   * that ended under the page (project-onboarding.adoc): each field that differs with what was
   * recorded, to take over or to drop, so the words are never only the reason of a question.
   */
  interface Props {
    /** The fields that differ from what was recorded. */
    fields: readonly UnsentField[];
    /** Whether another client recorded an identity first, which the card then says. */
    isOvertaken: boolean;
    /** Whether the way back to ② runs. */
    taking: boolean;
    /** Whether the acts wait for another act of the page. */
    disabled: boolean;
    /** Goes back to ② with what was typed; left out where the run offers no way back. */
    ontake?: () => void;
    /** Drops what was typed. */
    ondrop: () => void;
  }

  let { fields, isOvertaken, taking, disabled, ontake, ondrop }: Props = $props();
</script>

<section
  class="unsent-identity"
  aria-labelledby="unsent-identity"
  data-testid="project-identity-unsent"
>
  <h3 class="unsent-identity__title" id="unsent-identity">{$t('project.identity.unsent.title')}</h3>
  {#if isOvertaken}
    <p class="unsent-identity__line" role="status">{$t('project.identity.unsent.line')}</p>
  {/if}
  <ul class="unsent-identity__fields">
    {#each fields as field (field.label)}
      <li data-testid="project-identity-unsent-row">
        <p class="unsent-identity__label">{field.label}</p>
        {#if field.recorded !== null}
          <p class="unsent-identity__line">
            {$t('project.identity.unsent.recorded')}: {field.recorded}
          </p>
        {/if}
        <p class="unsent-identity__line">{$t('common.conflict.yours')}: {field.yours}</p>
      </li>
    {/each}
  </ul>
  <div class="unsent-identity__acts">
    {#if ontake}
      <Button
        variant="secondary"
        loading={taking}
        {disabled}
        onclick={ontake}
        data-testid="project-identity-unsent-take"
      >
        {$t('project.identity.unsent.take')}
      </Button>
    {/if}
    <Button
      variant="ghost"
      disabled={disabled || taking}
      onclick={ondrop}
      data-testid="project-identity-unsent-drop"
    >
      {$t('project.identity.unsent.drop')}
    </Button>
  </div>
</section>

<style>
  .unsent-identity {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding: var(--space-3);
    border: 1px solid var(--color-attention);
    border-radius: var(--radius-md);
    background-color: var(--color-attention-subtle);
  }

  .unsent-identity__title,
  .unsent-identity__label,
  .unsent-identity__line {
    margin: 0;
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    overflow-wrap: anywhere;
  }

  .unsent-identity__title,
  .unsent-identity__label {
    font-weight: var(--weight-semibold);
  }

  .unsent-identity__fields {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .unsent-identity__acts {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
  }
</style>
