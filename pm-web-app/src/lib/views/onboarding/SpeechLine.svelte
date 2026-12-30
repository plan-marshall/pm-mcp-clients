<script lang="ts">
  import type { SpeechMethodState } from '../../api/client';
  import Button from '../../components/Button.svelte';
  import { t } from '../../i18n';
  import { uniqueId } from '../../utils/uniqueId';
  import { listRole } from './listRole';
  import { checkLinesOf, methodsInUse } from './speech';

  /**
   * The line of the speech role below the roles overview (onboarding-steps-4-7.adoc, The Speech
   * Role): the methods in use by their short names or `Off`, what the role does, the line each
   * check left, and the act that opens the choice of methods.
   */
  interface Props {
    /** The methods of the role, as the runtime names them. */
    methods: readonly SpeechMethodState[];
    /** Whether a step is in flight. */
    busy?: boolean;
    /** Opens the choice of methods; without it the line is read-only. */
    onChoose?: () => void;
  }

  let { methods, busy = false, onChoose }: Props = $props();

  const titleId = uniqueId('speech-line');

  const inUse = $derived(methodsInUse(methods));

  /** The short names of the methods in use, as the catalogue lists them. */
  const names = $derived(
    inUse
      .map((method) => $t('common.transcribe.method_short', { method: method.method }))
      .join(', '),
  );

  /**
   * Where the audio of each method in use goes, as the choice said it. The role names a provider by
   * its id only, so the line of a provider is the one that names none.
   */
  const destinations = $derived(
    inUse.map((method) => ({
      method: method.method,
      text: `${$t('common.transcribe.method_short', { method: method.method })}: ${$t(
        'common.transcribe.where',
        { method: method.method, provider: 'none' },
      )}`,
    })),
  );

  /** The check lines with their text: the outcome, a provider's under its short name, and English only. */
  const checks = $derived(
    checkLinesOf(methods).map((check) => ({
      method: check.method,
      ok: check.ok,
      text: [
        check.method === 'provider'
          ? `${$t('common.transcribe.method_short', { method: check.method })}: `
          : '',
        $t(check.key, check.params),
        check.englishOnly ? ` · ${$t('onboard.roles.speech.english_only')}` : '',
      ].join(''),
    })),
  );
</script>

<section class="speech-line" aria-labelledby={titleId} data-testid="speech-line">
  <div class="speech-line__head">
    <h2 class="speech-line__title" id={titleId}>{$t('onboard.roles.speech.title')}</h2>
    <span class="speech-line__status" data-testid="speech-line-status">
      {$t('onboard.roles.speech.allowed', { count: inUse.length, methods: names })}
    </span>
  </div>
  <p class="speech-line__text">{$t('onboard.roles.speech.text')}</p>
  {#if destinations.length > 0}
    <ul class="speech-line__where" {...listRole}>
      {#each destinations as destination (destination.method)}
        <li data-testid={`speech-where-${destination.method}`}>{destination.text}</li>
      {/each}
    </ul>
  {/if}
  {#if checks.length > 0}
    <ul class="speech-line__checks" {...listRole}>
      {#each checks as check (check.method)}
        <li
          class={['speech-line__check', !check.ok && 'speech-line__check--failed']}
          data-testid={`speech-check-${check.method}`}
        >
          <span aria-hidden="true">{check.ok ? '✓' : '✗'}</span>
          <span>{check.text}</span>
        </li>
      {/each}
    </ul>
  {/if}
  {#if onChoose}
    <div class="speech-line__actions">
      <Button variant="secondary" loading={busy} onclick={onChoose} data-testid="speech-choose">
        {$t('onboard.roles.speech.choose')}
      </Button>
    </div>
  {/if}
</section>

<style>
  .speech-line {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    margin-top: var(--space-6);
    padding-top: var(--space-4);
    border-top: 1px solid var(--color-border);
  }

  .speech-line__head {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    justify-content: space-between;
    gap: var(--space-2);
  }

  .speech-line__title {
    font-size: var(--text-base);
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
  }

  .speech-line__status {
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .speech-line__text {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .speech-line__where {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    margin: 0;
    padding: 0;
    list-style: none;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .speech-line__checks {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .speech-line__check {
    display: flex;
    gap: var(--space-2);
    font-size: var(--text-sm);
    color: var(--color-text-primary);
    overflow-wrap: anywhere;
  }

  .speech-line__check--failed {
    color: var(--color-danger);
  }

  .speech-line__actions {
    display: flex;
    justify-content: flex-end;
  }
</style>
