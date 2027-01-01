<script lang="ts" module>
  /**
   * One credential store as `store.choose` publishes it (state catalogue
   * `19-onboarding-aspects-models-providers.adoc:180-186`): each offered store with what protects a
   * secret in it and what does not, the recommendation preselected. `protects_against` and
   * `does_not_protect_against` are the store's own protection text where the engine states one; a
   * store that carries none is shown with the generic line and no claim of a platform, because no
   * row and no `pm-api` type publishes the store's backend, platform or operating system.
   */
  export interface StoreRow {
    kind: string;
    name: string;
    available: boolean;
    recommended?: boolean;
    protects_against?: string;
    does_not_protect_against?: string;
  }

  /**
   * One provider as the `providers.select` row publishes it (state catalogue `19-…:262-268`): the
   * provider with its variant (native or a CLI tool) proposed. `variants` are the variants the
   * operator may choose between; a row without them prints the proposed one and offers no choice.
   * `token_stored` says whether the provider's token is there: `false` is a token that is missing,
   * and a row without the member says neither.
   */
  export interface ProviderRow {
    provider: string;
    name: string;
    available: boolean;
    variant?: string;
    variants?: readonly string[];
    token_stored?: boolean;
    cause?: string;
  }

  /** One provider the operator chose, as the record takes it: the provider and its variant. */
  export interface ChosenProvider {
    provider: string;
    variant?: string;
  }

  /** The variant that calls the provider itself, where every other variant is a CLI tool's name. */
  const NATIVE_VARIANT = 'native';
</script>

<script lang="ts">
  import type { Snippet } from 'svelte';
  import { t } from '../i18n';
  import { proposalDelta } from './choiceProposal';
  import Button from './Button.svelte';
  import WizardFooter from '../templates/WizardFooter.svelte';
  import Marker from './Marker.svelte';
  import { listRole } from '../views/onboarding/listRole';

  /**
   * ⑤ Credentials and ⑥ Providers: the two review screens that pick from a list.
   *
   * Each shows what the runtime reports and records it with one button; the aspect's later run
   * from the machine settings uses the same screens with the current values as the proposal. The
   * plans' own choice screens (`defaults.review`) and the role assignment (`roles.review`) are
   * screens of their own beside this one.
   */
  export let kind: 'store' | 'providers' = 'store';
  export let stores: readonly StoreRow[] = [];
  export let providers: readonly ProviderRow[] = [];
  /** The kind of the store the machine uses now, which a later run proposes; none in the first run. */
  export let current: string | undefined = undefined;
  /**
   * The ids of the providers a later run proposes as chosen: the ones the machine uses now. The
   * first run names none, and every available provider is proposed.
   */
  export let chosen: readonly string[] | undefined = undefined;
  /**
   * Whether the state has a way to an OS store that is not available now (`os_unavailable`). A
   * later run has none, so such a store is not offered there: its act would record nothing.
   */
  export let unavailableOffered = true;
  export let busy = false;
  /** Why the act cannot be sent: the state offers no link for it. The act is then disabled with this reason. */
  export let notOffered: string | undefined = undefined;

  /** The way back of a later run, at the start of the act's row. */
  export let wayBack: Snippet | undefined = undefined;
  export let onRecord: (choice: unknown) => void = () => {};

  /**
   * The store the screen proposes: in a later run the store the machine uses now, where it is
   * available; else, from the published recommendation alone, the recommended store where one is
   * available, else the first available one. An unavailable store is never proposed, but it stays
   * selectable — choosing it is the way into `store.unavailable` (`19-…:185-191`).
   */
  function pickDefaultStore(list: readonly StoreRow[]): string {
    return (
      list.find((s) => s.available && s.kind === current)?.kind ??
      list.find((s) => s.available && s.recommended)?.kind ??
      list.find((s) => s.available)?.kind ??
      ''
    );
  }

  /**
   * The provider rows the screen draws: the rows of the state, and for a provider in use that no
   * row names, a row of its own so it is kept and named rather than dropped without a word.
   *
   * @param list the provider rows of the state
   * @param chosenIds the providers the machine uses now, when the state names them
   * @returns the rows to draw
   */
  function providerRows(
    list: readonly ProviderRow[],
    chosenIds: readonly string[] | undefined,
  ): ProviderRow[] {
    if (chosenIds === undefined) return [...list];
    const named = new Set(list.map((p) => p.provider));
    const missing = chosenIds
      .filter((id) => !named.has(id))
      .map((id): ProviderRow => ({ provider: id, name: id, available: false }));
    return [...list, ...missing];
  }

  $: rows = providerRows(providers, chosen);
  let prevStores: readonly StoreRow[] = stores;
  let prevProviders: readonly ProviderRow[] = providerRows(providers, chosen);
  let selectedStore = pickDefaultStore(stores);
  let selectedProviders = providerRows(providers, chosen)
    .filter((p) => (chosen === undefined ? p.available : chosen.includes(p.provider)))
    .map((p) => p.provider);
  // The edits a refreshed proposal dropped because the row they belonged to is gone; the screen
  // says so rather than losing them silently.
  let droppedStores: string[] = [];
  let droppedProviders: string[] = [];
  /** The variant the operator chose per provider; a provider not named keeps the proposed one. */
  let variantByProvider: Record<string, string> = {};

  // A refresh keeps the operator's choice: only a selection that is no longer selectable is
  // resynced (a store that vanished, or one that cannot be recorded any more), and a vanished row
  // says so.
  $: {
    const delta = proposalDelta(
      prevStores.map((s) => s.kind),
      stores.map((s) => s.kind),
    );
    const availabilityChanged =
      delta.added.length === 0 &&
      delta.removed.length === 0 &&
      stores.some((s) => {
        const before = prevStores.find((p) => p.kind === s.kind);
        return before !== undefined && before.available !== s.available;
      });
    if (delta.added.length > 0 || delta.removed.length > 0 || availabilityChanged) {
      const previous = prevStores;
      prevStores = stores;
      const selected = stores.find((s) => s.kind === selectedStore);
      const selectableNow = selected !== undefined && selectable(selected);
      if (selectedStore === '') {
        // Nothing was chosen yet: the store that became a legal choice is proposed.
        selectedStore = pickDefaultStore(stores);
        droppedStores = [];
      } else if (!selectableNow) {
        droppedStores = previous.filter((s) => s.kind === selectedStore).map((s) => s.name);
        selectedStore = pickDefaultStore(stores);
      } else if (droppedStores.length > 0) {
        droppedStores = [];
      }
    }
  }

  // A refresh keeps the operator's ticks: a provider that stays keeps its state, a new available
  // one is proposed, a vanished or no-longer-available one takes its tick with it.
  $: {
    const delta = proposalDelta(
      prevProviders.map((p) => p.provider),
      rows.map((p) => p.provider),
    );
    const availabilityChanged =
      delta.added.length === 0 &&
      delta.removed.length === 0 &&
      rows.some((p) => {
        const before = prevProviders.find((q) => q.provider === p.provider);
        return before !== undefined && before.available !== p.available;
      });
    if (delta.added.length > 0 || delta.removed.length > 0 || availabilityChanged) {
      const previous = prevProviders;
      prevProviders = rows;
      const untickedGone = previous.filter(
        (p) =>
          delta.removed.includes(p.provider) &&
          p.available &&
          !selectedProviders.includes(p.provider),
      );
      droppedProviders = untickedGone.map((p) => p.name);
      // One in use stays a choice though its check fails: it is kept until the operator unticks it.
      const present = new Set(rows.filter(providerChoosable).map((p) => p.provider));
      // The rows that could be ticked before, by the same rule: one the operator could untick is
      // not proposed again because its check passes now.
      const previouslyChoosable = new Set(
        previous.filter(providerChoosable).map((p) => p.provider),
      );
      const kept = selectedProviders.filter((id) => present.has(id));
      const added = rows
        .filter((p) => p.available && !previouslyChoosable.has(p.provider))
        // A later run proposes what the machine uses, and nothing it does not use.
        .filter((p) => chosen === undefined || chosen.includes(p.provider))
        .map((p) => p.provider)
        .filter((id) => !kept.includes(id));
      selectedProviders = [...kept, ...added];
    }
  }

  $: activeStore = stores.find((s) => s.kind === selectedStore);

  /** The store the machine uses now, where a later run names one that this list offers. */
  $: presentStore = current === undefined ? undefined : stores.find((s) => s.kind === current);

  /**
   * Whether recording the chosen store moves the tokens: a later run names the store in use, and
   * another one is chosen. The first run names none, and its choice keeps nothing and moves nothing.
   */
  $: movesTokens = current !== undefined && selectedStore !== '' && selectedStore !== current;

  /**
   * An OS store that is not available now stays a legal choice: choosing it records
   * `os_unavailable` and opens `store.unavailable` (state catalogue `19-…:185-191`). Every other
   * unavailable store cannot be recorded, so it is not offered.
   *
   * @param store the store row
   * @returns whether the row can be chosen at all
   */
  function selectable(store: StoreRow): boolean {
    return store.available || (store.kind === 'os' && unavailableOffered);
  }

  /**
   * A provider that is not available cannot be taken into use. One the machine uses now stays a
   * choice though it is not available: it is kept until the operator takes it out, never dropped
   * because a check failed.
   *
   * @param provider the provider row
   * @returns whether the row's box can be changed
   */
  function providerChoosable(provider: ProviderRow): boolean {
    return provider.available || (chosen?.includes(provider.provider) ?? false);
  }

  function toggleProvider(id: string): void {
    selectedProviders = selectedProviders.includes(id)
      ? selectedProviders.filter((v) => v !== id)
      : [...selectedProviders, id];
  }

  /**
   * @param provider the provider row
   * @param chosen the variants the operator chose
   * @returns the variant the row stands at: the operator's, else the proposed one, else the only one
   */
  function variantOf(provider: ProviderRow, chosen: Record<string, string>): string | undefined {
    const picked = Object.hasOwn(chosen, provider.provider) ? chosen[provider.provider] : undefined;
    // A choice holds while the row still offers it: a refreshed row may have lost the variant.
    const own = picked !== undefined && provider.variants?.includes(picked) ? picked : undefined;
    const only = provider.variants?.length === 1 ? provider.variants[0] : undefined;
    return own ?? provider.variant ?? only;
  }

  /**
   * @param provider the provider row
   * @returns the variant the row prints before its availability: the proposed one of a row that
   *   offers no choice, or the only one where that is a tool; the native one alone has its own
   *   words, and several are a choice
   */
  function printedVariant(provider: ProviderRow): string | undefined {
    const offered = provider.variants ?? [];
    if (offered.length === 0) return provider.variant;
    return offered.length === 1 && offered[0] !== NATIVE_VARIANT ? offered[0] : undefined;
  }

  /**
   * @param variant a variant, as the row names it
   * @returns its name on the page: the catalogue's word for the native one, a tool's own name else
   */
  function variantName(variant: string): string {
    return variant === NATIVE_VARIANT ? $t('onboard.providers.select.native') : variant;
  }

  /** @returns the providers the operator left ticked, each with the variant it stands at */
  function chosenProviders(): ChosenProvider[] {
    return selectedProviders.map((id) => {
      const row = rows.find((p) => p.provider === id);
      const variant = row ? variantOf(row, variantByProvider) : undefined;
      return variant ? { provider: id, variant } : { provider: id };
    });
  }

  /**
   * The store's own protection text where the engine states one, else the generic line the
   * catalogue row names — never a claim derived from a platform the state does not publish.
   *
   * @param store the store row
   * @param field which of the two lines to read
   * @returns the text of the line
   */
  function protectionDetail(store: StoreRow, field: 'protects' | 'does_not_protect'): string {
    const custom = field === 'protects' ? store.protects_against : store.does_not_protect_against;
    if (custom) return custom;
    return $t(
      field === 'protects'
        ? 'onboard.store.choose.unknown.protects'
        : 'onboard.store.choose.unknown.does_not_protect',
    );
  }
</script>

<section class="choice-screen" data-testid={`${kind}-screen`}>
  {#if kind === 'store'}
    <ul class="choice-screen__list card-list" {...listRole}>
      {#each stores as store (store.kind)}
        {@const protectsId = `store-${store.kind}-protects`}
        {@const doesNotProtectId = `store-${store.kind}-does-not-protect`}
        <li class="choice-screen__row" class:choice-screen__row--disabled={!selectable(store)}>
          <input
            type="radio"
            name="credential-store"
            value={store.kind}
            checked={selectedStore === store.kind}
            disabled={!selectable(store)}
            aria-label={store.name}
            aria-describedby={`${protectsId} ${doesNotProtectId}`}
            onchange={() => (selectedStore = store.kind)}
            data-testid={`store-${store.kind}`}
          />
          <div class="choice-screen__row-main">
            <span class="choice-screen__row-title">{store.name}</span>
            <span class="choice-screen__row-meta">
              {store.available
                ? $t('onboard.providers.select.available')
                : $t('onboard.providers.select.not_available')}
            </span>
            <span class="choice-screen__row-meta" id={protectsId}>
              {$t('onboard.store.choose.protects_against', {
                value: protectionDetail(store, 'protects'),
              })}
            </span>
            <span class="choice-screen__row-meta" id={doesNotProtectId}>
              {$t('onboard.store.choose.does_not_protect_against', {
                value: protectionDetail(store, 'does_not_protect'),
              })}
            </span>
          </div>
          {#if store.recommended}
            <div class="choice-screen__row-side">
              <Marker kind="recommended" label={store.name} />
            </div>
          {/if}
        </li>
      {/each}
    </ul>
  {:else}
    <ul class="choice-screen__list card-list" {...listRole}>
      {#each rows as provider (provider.provider)}
        {@const variants = provider.variants ?? []}
        <li class="choice-screen__row" data-provider={provider.provider}>
          <input
            type="checkbox"
            checked={selectedProviders.includes(provider.provider)}
            disabled={!providerChoosable(provider)}
            aria-label={provider.name}
            onchange={() => toggleProvider(provider.provider)}
            data-testid={`provider-toggle-${provider.provider}`}
          />
          <div class="choice-screen__row-main">
            <span class="choice-screen__row-title">{provider.name}</span>
            <span class="choice-screen__row-meta">
              {#if printedVariant(provider)}{printedVariant(provider)} ·
              {/if}
              {provider.available
                ? $t('onboard.providers.select.available')
                : $t('onboard.providers.select.not_available')}
              {#if variants.length === 1 && variants[0] === NATIVE_VARIANT}
                · {$t('onboard.providers.select.native_only')}
              {/if}
              {#if provider.token_stored === true}
                · {$t('onboard.providers.select.token_stored')}
              {:else if provider.token_stored === false}
                · {$t('onboard.providers.select.token_missing')}
              {/if}
              {#if provider.cause}· {provider.cause}{/if}
            </span>
            {#if variants.length > 1}
              <span
                class="choice-screen__options"
                role="radiogroup"
                aria-label={$t('onboard.providers.select.variant', { provider: provider.name })}
              >
                {#each variants as variant (variant)}
                  <label class="choice-screen__option">
                    <input
                      type="radio"
                      name={`provider-variant-${provider.provider}`}
                      value={variant}
                      checked={variantOf(provider, variantByProvider) === variant}
                      disabled={!provider.available}
                      aria-label={$t('onboard.providers.select.variant_of', {
                        provider: provider.name,
                        variant: variantName(variant),
                      })}
                      onchange={() =>
                        (variantByProvider = {
                          ...variantByProvider,
                          [provider.provider]: variant,
                        })}
                      data-testid={`provider-variant-${provider.provider}-${variant}`}
                    />
                    {variantName(variant)}
                  </label>
                {/each}
              </span>
            {/if}
          </div>
        </li>
      {/each}
    </ul>
  {/if}

  {#if kind === 'store' && presentStore && !presentStore.available}
    <!-- The store in use cannot be kept, so another one is proposed: that is said, not done silently. -->
    <p class="choice-screen__note" role="status" data-testid="store-current-unavailable">
      {$t('onboard.store.choose.current_unavailable', {
        store: presentStore.name ?? presentStore.kind,
      })}
    </p>
  {/if}

  <p class="choice-screen__note" data-testid={`${kind}-note`}>
    {kind === 'store'
      ? $t('onboard.store.choose.move_note')
      : $t('onboard.providers.select.defaults_note')}
  </p>

  {#if kind === 'store' && droppedStores.length > 0}
    <p class="choice-screen__note" role="status" data-testid="store-dropped">
      {$t('onboard.choice.edit_dropped', { rows: droppedStores.join(', ') })}
    </p>
  {:else if kind === 'providers' && droppedProviders.length > 0}
    <p class="choice-screen__note" role="status" data-testid="providers-dropped">
      {$t('onboard.choice.edit_dropped', { rows: droppedProviders.join(', ') })}
    </p>
  {/if}

  <WizardFooter class="choice-screen__actions">
    {#snippet back()}{@render wayBack?.()}{/snippet}
    <Button
      variant="primary"
      disabled={notOffered !== undefined || (kind === 'store' && selectedStore === '')}
      disabledReason={notOffered}
      loading={busy}
      on:click={() => onRecord(kind === 'store' ? selectedStore : chosenProviders())}
      data-testid={`${kind}-record`}
    >
      {#if kind === 'store'}
        {#if !activeStore}
          {$t('onboard.store.choose.none')}
        {:else if movesTokens}
          {$t('onboard.store.choose.move_action', { store: activeStore.name ?? activeStore.kind })}
        {:else}
          {$t('onboard.store.choose.action', { store: activeStore.name ?? activeStore.kind })}
        {/if}
      {:else}
        {$t('onboard.providers.select.action', { count: selectedProviders.length })}
      {/if}
    </Button>
  </WizardFooter>
</section>
