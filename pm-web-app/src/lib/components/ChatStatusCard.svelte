<script lang="ts">
  import { t } from '../i18n';
  import Icon from './Icon.svelte';
  import KindMark from './KindMark.svelte';
  import Link from './Link.svelte';

  /** The things a chat names that have acts of their own, and the way to their view. */
  export type ChatStatusKind = 'decision' | 'hold' | 'act' | 'queued_revision';

  export interface ChatStatusCardProps {
    kind: ChatStatusKind;
    /** The target's id, where it has one (a decision, a plan). */
    id?: string;
    /** Its state in the words its own view uses. */
    state: string;
    /** The target's real address, the way _Open it_ takes. */
    href: string;
    /** Whether the target ended; its card keeps its last state, muted. */
    ended?: boolean;
  }

  let { kind, id = '', state, href, ended = false }: ChatStatusCardProps = $props();

  let markKind = $derived(kind === 'decision' ? 'decision' : 'plan');
</script>

<section
  class="chat-card"
  class:chat-card--ended={ended}
  data-testid="chat-status-card"
  aria-label={$t('control.chat.card.open')}
>
  <span class="chat-card__mark" aria-hidden="true">
    {#if kind === 'act'}
      <Icon name="state.lock" size={16} />
    {:else if kind === 'hold'}
      <Icon name="state.lock" size={16} />
    {:else}
      <KindMark kind={markKind} wordHidden />
    {/if}
  </span>
  {#if id}
    <span class="chat-card__id">{id}</span>
  {/if}
  <span class="chat-card__state">{state}</span>
  <span class="chat-card__act">
    <Link look="button" {href} label={$t('control.chat.card.open')} />
  </span>
</section>

<style>
  .chat-card {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    padding: var(--space-1) var(--space-2);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-surface);
    font-size: var(--text-sm);
  }

  .chat-card--ended {
    color: var(--color-text-muted);
  }

  .chat-card__mark {
    display: inline-flex;
    flex-shrink: 0;
  }

  .chat-card__id {
    font-family: var(--font-mono);
    font-weight: 600;
  }

  .chat-card__state {
    flex: 1;
    min-width: 0;
  }

  .chat-card__act {
    margin-left: auto;
    flex-shrink: 0;
  }
</style>
