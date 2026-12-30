<script lang="ts">
  import Button from '../../components/Button.svelte';
  import { harnessUsageText, type HarnessTokenInfo } from '../../display/harnessUsage';
  import { t } from '../../i18n';
  import { uniqueId } from '../../utils/uniqueId';
  import { dropHarnessAddDraft } from './harnessAdd';
  import { keyedRows } from './keyedRows';
  import { listRole } from './listRole';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** One harness to enrol, or the one whose profile is installed, with what the state serves. */
  interface Entry extends HarnessTokenInfo {
    harness_id?: string;
    name?: string;
    path?: string;
    version?: string;
    /** The SHA-256 of the program. */
    digest?: string;
    default?: boolean;
    /** Where the verified profile is installed. */
    profile_path?: string;
    worker_eligible?: boolean;
  }

  /**
   * The confirmation of the harnesses (`harness.confirm`) and of a verified profile
   * (`harness.add-confirm`): each harness by its name — never by its wire id — with what the state
   * serves of it, and an act that names the number and the default.
   */
  let { view }: ScreenProps = $props();

  /** Whether the screen confirms the profile of one added harness. */
  const adding = $derived(view.state?.state === 'harness.add-confirm');

  // The harness passed its verification: what was typed into its form is not needed again.
  $effect(() => {
    if (adding) dropHarnessAddDraft();
  });

  /** The one harness of `harness.add-confirm`, from the state's own members. */
  const added = $derived.by((): Entry[] => {
    const workers = view.state?.worker_eligible;
    const entry: Entry = {
      harness_id: view.field('client_id'),
      name: view.field('name'),
      profile_path: view.field('profile_path'),
      worker_eligible: typeof workers === 'boolean' ? workers : undefined,
      token_usage: view.field('token_usage'),
    };
    return Object.values(entry).some((value) => value !== undefined) ? [entry] : [];
  });

  const entries = $derived(adding ? added : view.arrayField<Entry>('harnesses'));

  /** The id of the default, as a row marks it or as the state names it. */
  const defaultId = $derived(
    entries.find((entry) => entry.default)?.harness_id ?? view.field('default'),
  );

  /** @param entry a harness @returns its name, as the state or the scan gives it */
  function nameOf(entry: Entry): string {
    return entry.name ?? view.harnessNames[entry.harness_id ?? ''] ?? '';
  }

  /** The default by its name; empty where no source names it. */
  const defaultName = $derived.by(() => {
    if (defaultId === undefined) return '';
    const listed = entries.find((entry) => entry.harness_id === defaultId);
    return listed ? nameOf(listed) : (view.harnessNames[defaultId] ?? '');
  });

  const uid = uniqueId('harness-confirm');

  /** The digests shown in full, by the key of their row. */
  let inFull = $state<Record<string, boolean>>({});

  /** @param digest a SHA-256 @returns its first and last four characters */
  function shortened(digest: string): string {
    return digest.length > 12 ? `${digest.slice(0, 4)}…${digest.slice(-4)}` : digest;
  }

  /** @param id a link of the state @returns its words: enrolling names the number and the default */
  function label(id: string): string {
    return id === 'confirm' && entries.length > 0 && defaultName
      ? $t('onboard.harness.confirm.primary', { count: entries.length, default: defaultName })
      : view.linkLabel(id);
  }

  /** The harnesses with a key each: the id, which a confirmation names once. */
  const rows = $derived(keyedRows(entries, (entry) => entry.harness_id));
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  {#if entries.length > 0}
    <p class="state-card__text">
      {$t(adding ? 'onboard.harness.add-confirm.intro' : 'onboard.harness.confirm.intro')}
    </p>
    <ul class="harness-confirm list-rows" {...listRole} data-testid="harness-confirm-list">
      {#each rows as { row: entry, key } (key)}
        {@const id = entry.harness_id ?? ''}
        {@const digestId = `${uid}-digest-${key}`}
        <li class="harness-confirm__row list-row" data-testid={`harness-confirm-row-${id}`}>
          {#if !adding}
            <p class="harness-confirm__name">
              {nameOf(entry)}
              {#if id === defaultId}
                <span class="harness-confirm__mark">{$t('onboard.harness.choose.default')}</span>
              {/if}
            </p>
          {/if}
          <dl class="harness-confirm__facts">
            {#if adding && entry.harness_id}
              <div class="harness-confirm__fact">
                <dt>{$t('onboard.harness.add-confirm.id')}</dt>
                <dd class="mono">{entry.harness_id}</dd>
              </div>
            {/if}
            {#if entry.profile_path}
              <div class="harness-confirm__fact">
                <dt>{$t('onboard.harness.add-confirm.profile')}</dt>
                <dd class="mono">{entry.profile_path}</dd>
              </div>
            {/if}
            {#if entry.path}
              <div class="harness-confirm__fact">
                <dt>{$t('onboard.harness.confirm.path')}</dt>
                <dd class="mono">{entry.path}</dd>
              </div>
            {/if}
            {#if entry.version}
              <div class="harness-confirm__fact">
                <dt>{$t('onboard.harness.confirm.version')}</dt>
                <dd>{entry.version}</dd>
              </div>
            {/if}
            {#if entry.digest}
              <div class="harness-confirm__fact">
                <dt>{$t('onboard.harness.confirm.digest')}</dt>
                <dd class="harness-confirm__digest">
                  <span class="mono" id={digestId}
                    >{inFull[key] ? entry.digest : shortened(entry.digest)}</span
                  >
                  {#if shortened(entry.digest) !== entry.digest}
                    <!-- A disclosure that stays: the same button shows the digest and shortens it. -->
                    <Button
                      variant="ghost"
                      size="sm"
                      aria-expanded={inFull[key] === true}
                      aria-controls={digestId}
                      aria-label={$t('web.onboard.harness.confirm.digest_full', {
                        name: nameOf(entry) || id,
                      })}
                      onclick={() => (inFull[key] = !inFull[key])}
                    >
                      {$t('web.common.show_full')}
                    </Button>
                  {/if}
                </dd>
              </div>
            {/if}
            {#if entry.worker_eligible !== undefined}
              <div class="harness-confirm__fact">
                <dt>{$t('onboard.harness.add-confirm.workers')}</dt>
                <dd>
                  {$t(
                    entry.worker_eligible
                      ? 'onboard.harness.add-confirm.workers_yes'
                      : 'onboard.harness.choose.no_workers',
                  )}
                </dd>
              </div>
            {/if}
            {#if entry.token_usage || entry.usage}
              <div class="harness-confirm__fact">
                <dt>{$t('onboard.harness.confirm.tokens')}</dt>
                <dd>{harnessUsageText($t, entry)}</dd>
              </div>
            {/if}
          </dl>
        </li>
      {/each}
    </ul>
  {:else if defaultName}
    <p class="state-card__summary">
      {$t('onboard.harness.choose.default_label')}: {defaultName}
    </p>
  {/if}
  <ScreenActs {view} {label} />
</div>

<style>
  .harness-confirm__row {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    font-size: var(--text-sm);
  }

  .harness-confirm__name {
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
  }

  .harness-confirm__mark {
    margin-inline-start: var(--space-2);
    font-weight: var(--weight-regular);
    color: var(--color-text-secondary);
  }

  .harness-confirm__facts {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .harness-confirm__fact {
    display: grid;
    grid-template-columns: 6rem 1fr;
    gap: var(--space-3);
    align-items: baseline;
  }

  .harness-confirm__fact dt {
    color: var(--color-text-secondary);
  }

  .harness-confirm__fact dd {
    min-inline-size: 0;
    color: var(--color-text-primary);
    overflow-wrap: anywhere;
  }

  .harness-confirm__digest {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    gap: var(--space-2);
  }

  @media (max-width: 767px) {
    .harness-confirm__fact {
      grid-template-columns: 1fr;
      gap: 0;
    }
  }
</style>
