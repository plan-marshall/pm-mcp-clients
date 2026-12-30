<script lang="ts">
  import { t } from '../i18n';
  import type { RecipeParameter, RecipeRef, StartSource } from '../api/client';
  import Field from '../components/Field.svelte';
  import TextField from '../components/TextField.svelte';
  import SelectField, { type SelectOption } from '../components/SelectField.svelte';
  import { isConfirmingEnter } from '../utils/ime';

  export let mode: 'parameters' | 'ready' = 'ready';
  export let recipe: RecipeRef | null = null;
  export let parameters: RecipeParameter[] = [];
  export let sources: StartSource[] = [];
  /** The id the runtime proposes for the work. */
  export let planId = '';
  /** What the person typed into the id's field, also the empty text; `null` while it is untouched. */
  export let typedId: string | null = null;
  export let idEditable = true;
  export let idFromTitle = false;
  export let title = '';
  /** The title the runtime proposes, which a proposed id was made from; `null` where it is `title`. */
  export let proposedTitle: string | null = null;
  /**
   * Whether the proposed id is the free one the runtime answered a refused id with: it was made
   * from no title, so it is never said to come from one.
   */
  export let proposedIdFree = false;
  export let kind: 'plan' | 'epic' = 'plan';
  export let epicAutoStart: boolean | null = null;
  export let epicAutoStartOrigin: string | null = null;
  /** How many plans the epic runs at once, as the project sets it; `null` where it is not known. */
  export let parallelizationScope: number | null = null;
  /** How many files a starting plan may share with a running one; `null` where it is not known. */
  export let overlapMaxFiles: number | null = null;
  export let busy = false;
  export let onTitle: (value: string) => void = () => {};
  export let onId: (value: string) => void = () => {};
  export let onParameter: (name: string, value: string) => void = () => {};
  export let onSubmit: (() => void) | undefined = undefined;

  $: recipeName = recipe?.name ?? '';
  /**
   * Whether a title is there: the id derives from it, and the start waits for it. A recipe's run is
   * named by its key and the time, so it asks for none.
   */
  $: titled = title.trim() !== '';
  $: titleMissing = !titled && recipe === null;
  /**
   * Whether the work's id is made from the title: the runtime does that wherever no id was typed
   * (`create` without `plan_slug` or `epic_slug`).
   */
  $: idMadeFromTitle = idFromTitle && (typedId ?? '').trim() === '';
  /** Whether the proposed id is the one the title in the field gives. */
  $: proposalHolds =
    !idFromTitle || (titled && (proposedTitle === null || title.trim() === proposedTitle.trim()));
  /**
   * The field never shows an id the work will not have: what was typed, else the proposed id while
   * it holds, else nothing, because the runtime makes the id from the title that is sent.
   */
  $: idShown = typedId ?? (proposalHolds ? planId : '');
  /**
   * The hint stands only beside an id the title gives: not beside a typed one, not without a title,
   * and not beside the free id of a refusal while that is what the field shows.
   */
  $: saysFromTitle = idMadeFromTitle && titled && !(proposedIdFree && proposalHolds);
  $: epicValuesShown =
    kind === 'epic' &&
    (epicAutoStart !== null || parallelizationScope !== null || overlapMaxFiles !== null);

  function valueOf(parameter: RecipeParameter): string {
    return parameter.value ?? parameter.options[0] ?? '';
  }

  function optionsOf(parameter: RecipeParameter): SelectOption[] {
    return parameter.options.map((option) => ({ value: option, label: option }));
  }

  function handleKeyDown(event: KeyboardEvent): void {
    if (!isConfirmingEnter(event)) {
      return;
    }
    event.preventDefault();
    onSubmit?.();
  }
</script>

<section class="recipe-ready" data-testid="recipe-ready">
  <h2 class="recipe-ready__title" data-testid="recipe-title">
    {$t(mode === 'parameters' ? 'start.recipe.parameters.title' : 'start.ready.starts_from', {
      recipe: recipeName,
      kind,
    })}
  </h2>

  {#if recipe}
    <p class="recipe-ready__origin">{recipe.description}</p>
  {/if}

  {#if mode === 'parameters'}
    <div class="recipe-ready__parameters" data-testid="recipe-parameters">
      {#each parameters as parameter (parameter.name)}
        {#if parameter.options.length > 0}
          <div class="recipe-ready__param">
            <SelectField
              label={parameter.name}
              options={optionsOf(parameter)}
              value={valueOf(parameter)}
              disabled={busy}
              testid={`parameter-${parameter.name}`}
              hint={parameter.proposed ? $t('start.recipe.proposed') : undefined}
              onchange={(val) => onParameter(parameter.name, val)}
            />
            {#if parameter.proposed}
              <span data-testid={`proposed-${parameter.name}`} hidden
                >{$t('start.recipe.proposed')}</span
              >
            {/if}
          </div>
        {:else}
          <Field label={parameter.name}>
            <span class="recipe-ready__no-option" data-testid={`no-option-${parameter.name}`}>
              {$t('start.recipe.no_option', {
                parameter: parameter.name,
                reason: parameter.reason ?? $t('start.recipe.no_module'),
              })}
            </span>
          </Field>
        {/if}
      {/each}
    </div>
  {:else}
    {#if sources.length > 0}
      <ul class="recipe-ready__sources list-rows" data-testid="ready-sources">
        {#each sources as source (source.source_id)}
          <li class="recipe-ready__source list-row">
            <span class="recipe-ready__source-kind">{$t(`start.source.${source.kind}`)}</span>
            <span>{source.title ?? source.reference}</span>
          </li>
        {/each}
      </ul>
    {/if}

    <TextField
      label={$t('start.ready.title')}
      value={title}
      disabled={busy}
      hint={titleMissing ? $t('start.ready.title_missing', { kind }) : undefined}
      testid="ready-title"
      oninput={(event) => onTitle(event.currentTarget.value)}
      onkeydown={handleKeyDown}
    />

    <TextField
      label={$t('start.ready.id')}
      value={idShown}
      readonly={!idEditable}
      disabled={busy}
      mono
      hint={saysFromTitle ? $t('start.ready.id_from_title') : undefined}
      testid="ready-id"
      oninput={(event) => onId(event.currentTarget.value)}
      onkeydown={handleKeyDown}
    />

    {#if parameters.length > 0}
      <dl class="recipe-ready__chosen" data-testid="recipe-chosen-parameters">
        {#each parameters as parameter (parameter.name)}
          <dt>{parameter.name}</dt>
          <dd>{valueOf(parameter)}</dd>
        {/each}
      </dl>
    {/if}

    {#if epicValuesShown}
      <!-- What is in force for the epic, shown together and never asked here. -->
      <ul class="recipe-ready__in-force" data-testid="epic-in-force">
        {#if epicAutoStart !== null}
          <li data-testid="epic-auto-start">
            {$t('start.ready.epic_auto', {
              mode: epicAutoStart ? 'on' : 'off',
              origin: epicAutoStartOrigin ?? 'machine',
            })}
          </li>
        {/if}
        {#if parallelizationScope !== null}
          <li data-testid="epic-scope">
            {$t('start.ready.epic_scope', { count: parallelizationScope })}
          </li>
        {/if}
        {#if overlapMaxFiles !== null}
          <li data-testid="epic-overlap">
            {$t('control.epic.overlap', { count: overlapMaxFiles })}
          </li>
        {/if}
      </ul>
    {/if}
  {/if}
</section>

<style>
  .recipe-ready {
    display: flex;
    flex-direction: column;
    gap: var(--space-3, 0.75rem);
  }

  .recipe-ready__title {
    margin: 0;
    font-size: var(--text-lg, 1.125rem);
  }

  .recipe-ready__origin {
    margin: 0;
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  /* The values in force stand together, with space to the rule of what follows the step. */
  .recipe-ready__in-force {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    margin: 0;
    padding: 0;
    padding-block-end: var(--space-3);
    list-style: none;
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  .recipe-ready__parameters,
  .recipe-ready__chosen {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    margin: 0;
  }

  .recipe-ready__no-option {
    color: var(--color-danger);
    font-size: var(--text-sm);
  }

  .recipe-ready__chosen dt {
    font-weight: 600;
  }

  .recipe-ready__sources {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .recipe-ready__source {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2, 0.5rem);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
    overflow-wrap: anywhere;
  }

  .recipe-ready__sources li {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2, 0.5rem);
    overflow-wrap: anywhere;
  }

  .recipe-ready__source-kind {
    font-weight: 600;
  }

  .recipe-ready__chosen dd {
    margin: 0 0 var(--space-1, 0.25rem) 0;
  }
</style>
