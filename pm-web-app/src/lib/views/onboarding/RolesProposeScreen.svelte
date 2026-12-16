<script lang="ts">
  import Button from '../../components/Button.svelte';
  import { hasMessage, t } from '../../i18n';
  import { headingTextsOf, type ScreenProps } from './screens';
  import { fromStore } from 'svelte/store';

  /** The steward's role proposal (`roles.propose`): the departures to accept or reject. */
  let { view }: ScreenProps = $props();

  const translator = fromStore(t);
  const heading = $derived(
    headingTextsOf(view.state, view.field('summary'), translator.current, hasMessage),
  );
  const departures = $derived(view.arrayField<Record<string, string>>('departures'));
</script>

<div class="state-card">
  <h1>{heading.title}</h1>
  {#if heading.summary}
    <p>{heading.summary}</p>
  {/if}
  <ul class="roles-group__list list-rows">
    {#each departures as departure}
      <li>
        {departure.role} · {departure.from} → {departure.to} · {departure.reason}
      </li>
    {/each}
  </ul>
  <div class="state-card__actions">
    {#each view.links as link}
      <Button
        variant={link.isPrimary ? 'primary' : 'secondary'}
        loading={view.busy}
        onclick={() => view.onLink(link.id)}
      >
        {view.linkLabel(link.id)}
      </Button>
    {/each}
  </div>
</div>
