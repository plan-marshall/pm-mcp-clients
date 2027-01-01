<script lang="ts">
  import { t } from '../i18n';
  import { type OutlineRecord } from '../api/client';
  import { stripControlSequences } from '../utils/outputSafety';
  import Link from './Link.svelte';
  import PathText from './PathText.svelte';

  /**
   * The plan's outline (design `intent-and-outline.adoc#outline`, web part `#web`): the deliverables
   * with their number and title, their gloss, the files they affect with the intent of each, the
   * deliverables they depend on, and the criteria they satisfy and how they are verified.
   *
   * A path is never turned into a link, a dependency on a deliverable the record does not carry is
   * shown as `missing deliverable <n>`, and a deliverable that satisfies no criterion says so. The
   * outline record's fields are the contract's: the design names no interface and no key link, and
   * the record carries none, so none is drawn.
   */
  interface Props {
    /** The plan whose outline is shown. */
    planId: string;
    /** The record the plan view read, or `null` where refine has not written one. */
    record: OutlineRecord | null;
    /** The address of a criterion in the intent, or `''` where the caller has none. */
    criterionHref?: (criterionId: string) => string;
    /**
     * Prefixes the ids the panel draws, so a page that draws it more than once keeps them unique.
     * Empty by default: the plan view needs no prefix.
     */
    idPrefix?: string;
  }

  let {
    planId,
    record,
    criterionHref = (criterionId: string) =>
      `/plans/${encodeURIComponent(planId)}?tab=intent#criterion-${encodeURIComponent(criterionId)}`,
    idPrefix = '',
  }: Props = $props();

  /** @param value a record text @returns it as plain text, never as markup */
  function safe(value: string | null | undefined): string {
    return stripControlSequences(value);
  }

  /**
   * @param fileIntent the wire value of a file's intent (`write-new`)
   * @returns the catalogue key of its word (`intent.outline.file.write_new`)
   */
  function fileIntentKey(fileIntent: string): string {
    return `intent.outline.file.${fileIntent.replace(/-/g, '_')}`;
  }

  /**
   * @param deliverableNumber the number a deliverable depends on
   * @returns it by number and title, or `missing deliverable <n>` where the record lacks it
   */
  function dependencyLabel(deliverableNumber: number): string {
    const dependency = record?.deliverables.find((entry) => entry.number === deliverableNumber);
    return dependency
      ? $t('intent.outline.deliverable', {
          number: dependency.number,
          title: safe(dependency.title),
        })
      : $t('intent.outline.missing_deliverable', { number: deliverableNumber });
  }
</script>

{#if record === null}
  <section class="outline-panel" data-testid="outline-panel" aria-label={$t('intent.outline.title')}>
    <h2 class="outline-panel__head">{$t('intent.outline.title')}</h2>
    <p class="outline-panel__none" data-testid="outline-none">{$t('intent.outline.none')}</p>
  </section>
{:else}
  <section
    class="outline-panel"
    data-testid="outline-panel"
    aria-label={$t('intent.outline.title')}
  >
    <h2 class="outline-panel__head">{$t('intent.outline.title')}</h2>

    <ul class="outline-deliverables">
      {#each record.deliverables as deliverable (deliverable.number)}
        <li
          class="outline-deliverable"
          id={`${idPrefix}deliverable-${deliverable.number}`}
          data-testid={`outline-deliverable-${deliverable.number}`}
        >
          <h3 class="outline-deliverable__title">
            {$t('intent.outline.deliverable', {
              number: deliverable.number,
              title: safe(deliverable.title),
            })}
          </h3>

          <p class="outline-deliverable__gloss" data-testid={`outline-gloss-${deliverable.number}`}>
            {safe(deliverable.intent_gloss)}
          </p>

          {#if deliverable.affected_files.length > 0}
            <h4 class="outline-deliverable__label">{$t('intent.outline.files')}</h4>
            <ul class="outline-files">
              {#each deliverable.affected_files as file, index (`${file.path}-${index}`)}
                <li
                  class="outline-file"
                  data-testid={`outline-file-${deliverable.number}-${index}`}
                >
                  <span class="outline-file__path"><PathText path={file.path} /></span>
                  <span class="outline-file__intent">{$t(fileIntentKey(file.intent))}</span>
                </li>
              {/each}
            </ul>
          {/if}

          {#if deliverable.depends_on.length > 0}
            <p
              class="outline-deliverable__depends"
              data-testid={`outline-depends-${deliverable.number}`}
            >
              {$t('intent.outline.depends_on', {
                deliverables: deliverable.depends_on
                  .map((number) => dependencyLabel(number))
                  .join(', '),
              })}
            </p>
          {/if}

          <p
            class="outline-deliverable__satisfies"
            data-testid={`outline-satisfies-${deliverable.number}`}
          >
            {#if deliverable.satisfies.length === 0}
              {$t('intent.outline.satisfies_none')}
            {:else}
              {$t('intent.outline.satisfies', { criteria: '' })}
              {#each deliverable.satisfies as criterionId, index (criterionId)}
                {index > 0 ? ', ' : ''}<Link href={criterionHref(criterionId)} label={safe(criterionId)} />
              {/each}
            {/if}
          </p>

          {#if deliverable.verification !== undefined}
            <p
              class="outline-deliverable__verification"
              data-testid={`outline-verification-${deliverable.number}`}
            >
              {$t('intent.outline.verification')}: {safe(deliverable.verification)}
            </p>
          {/if}
        </li>
      {/each}
    </ul>
  </section>
{/if}

<style>
  .outline-panel {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    color: var(--color-text-primary);
  }

  .outline-panel__head {
    margin: 0;
    font-size: var(--text-base);
    line-height: var(--line-height-base);
  }

  .outline-deliverables,
  .outline-files {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .outline-deliverable {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    padding-block-end: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .outline-deliverable__title {
    margin: 0;
    font-size: var(--text-sm);
    font-weight: 600;
  }

  .outline-deliverable__gloss {
    margin: 0;
    overflow-wrap: anywhere;
  }

  .outline-deliverable__label {
    margin: 0;
    font-size: var(--text-xs);
    font-weight: 600;
    color: var(--color-text-secondary);
  }

  .outline-file {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
  }

  .outline-file__path {
    font-family: var(--font-mono);
    font-size: var(--text-xs);
  }

  .outline-file__intent,
  .outline-deliverable__depends,
  .outline-deliverable__satisfies,
  .outline-deliverable__verification {
    color: var(--color-text-secondary);
  }

  .outline-deliverable__depends,
  .outline-deliverable__satisfies,
  .outline-deliverable__verification {
    margin: 0;
  }
</style>
