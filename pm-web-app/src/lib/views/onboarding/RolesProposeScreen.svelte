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
  let rejected = $state<string[]>([]);
  const rejectedSet = $derived(new Set(rejected));

  /** @param role the role name to reject or un-reject */
  function toggleReject(role: string | undefined): void {
    if (!role) return;
    rejected = rejected.includes(role)
      ? rejected.filter((entry) => entry !== role)
      : [...rejected, role];
  }

  /** @param id the link id the screen takes @returns the body the link carries */
  function bodyOf(id: string): Record<string, unknown> {
    return id === 'accept' && rejected.length > 0 ? { reject: rejected } : {};
  }
</script>

<div class="state-card">
  <h1>{heading.title}</h1>
  {#if heading.summary}
    <p>{heading.summary}</p>
  {/if}
  <ul class="roles-group__list list-rows">
    {#each departures as departure}
      <li class:departure--rejected={departure.role !== undefined && rejectedSet.has(departure.role)}>
        {departure.role} · {departure.from} → {departure.to} · {departure.reason}
        <Button
          variant="secondary"
          loading={view.busy}
          aria-pressed={departure.role !== undefined && rejectedSet.has(departure.role)}
          onclick={() => toggleReject(departure.role)}
        >
          {rejectedSet.has(departure.role ?? '')
            ? translator.current('onboard.roles.origin.rejected')
            : translator.current('onboard.roles.review.reject_departure')}
        </Button>
      </li>
    {/each}
  </ul>
  <div class="state-card__actions">
    {#each view.links as link}
      <Button
        variant={link.isPrimary ? 'primary' : 'secondary'}
        loading={view.busy}
        onclick={() => view.onLink(link.id, bodyOf(link.id))}
      >
        {view.linkLabel(link.id)}
      </Button>
    {/each}
  </div>
</div>

<style>
  .departure--rejected {
    border-inline-start: 3px solid var(--color-danger);
    padding-inline-start: var(--space-2);
  }
</style>
