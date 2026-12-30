<script lang="ts">
  import AspectChoice, { type StoreRow } from '../../components/AspectChoice.svelte';
  import { t } from '../../i18n';
  import LaterRunRecorded from './LaterRunRecorded.svelte';
  import LaterRunUnread from './LaterRunUnread.svelte';
  import { isLaterRunState } from './laterRun';
  import ScreenActs from './ScreenActs.svelte';
  import ScreenBack from './ScreenBack.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** Where the machine keeps its tokens (`store.choose`, `store.reconfigure`). */
  let { view }: ScreenProps = $props();

  let stores = $derived(view.arrayField<StoreRow>('stores'));

  /** A later run that serves no store to choose from. */
  let noChoice = $derived(isLaterRunState(view.state) && stores.length === 0);

  /** The store the machine uses now, as a later run names it. */
  let current = $derived(view.field('current'));

  /**
   * Records the link of the kind the operator chose: `os` for an available OS store, `file` for the
   * file store, and `os_unavailable` for an OS store that is not available now — the catalogue's
   * way into `store.unavailable` (`19-onboarding-aspects-models-providers.adoc:185-191`).
   *
   * A later run offers its one `set` instead of the first run's per-kind links: the chosen store is
   * that link's own body, which the runtime records. A kind the state offers no link for records
   * nothing; the screen never falls back to another link.
   *
   * @param choice the kind the operator chose
   */
  function record(choice: unknown): void {
    const kind = String(choice);
    const store = stores.find((s) => s.kind === kind);
    const set = view.linkBy('set');
    if (set) {
      // A later run offers no `os_unavailable` route: an OS store that is not available now is not
      // recorded there, never written as the credential store.
      if (kind === 'os' && store && !store.available) return;
      view.onLink(set.id, { current: kind });
      return;
    }
    const linkId = kind === 'os' && store && !store.available ? 'os_unavailable' : kind;
    const target = view.linkBy(linkId);
    if (target) view.onLink(target.id);
  }
</script>

{#if noChoice && current}
  <!-- The recorded store arrived without the stores to choose from: it is shown, and kept. -->
  <LaterRunRecorded
    {view}
    values={[current]}
    keepLabel={$t('onboard.store.choose.action', { store: current })}
    keepBody={{ current }}
  />
{:else if noChoice}
  <LaterRunUnread {view} />
{:else}
  <div class="state-card">
    <div class="state-card__header">
      <StateHeading {view} />
    </div>
    {#if stores.length > 0}
      <!-- A later run proposes the store the machine keeps its tokens in now (`current`). -->
      <AspectChoice kind="store" {stores} {current} busy={view.busy} onRecord={record}>
        {#snippet wayBack()}<ScreenBack {view} />{/snippet}
      </AspectChoice>
    {:else if view.links.length === 0}
      <p class="state-card__next">{$t('onboard.state.no_links')}</p>
    {:else}
      <ScreenActs
        {view}
        testid={(link) => (link.isPrimary ? 'store-record' : `store-action-${link.id}`)}
      />
    {/if}
  </div>
{/if}
