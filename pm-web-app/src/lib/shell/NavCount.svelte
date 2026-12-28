<script lang="ts">
  import { runtimeStore } from '../stores/runtime';
  import { attentionStore } from '../stores/attention';
  import { t } from '../i18n';
  import CountBadge from '../components/CountBadge.svelte';
  import { COUNT_LABEL_KEYS, type ShellNavItem } from './nav';

  /**
   * The count a destination carries in the rail, in the phone's bottom bar and in its sheet:
   * what waits, the open decisions or the unread reports, and nothing while there is none.
   *
   * The attention count is the list's own total, the figure the tab title and the tab icon read,
   * so the three never disagree.
   */
  interface Props {
    /** The destination; one without a count draws nothing. */
    item: ShellNavItem;
    /** The place's own class, which sets where the count stands. */
    class?: string;
    testId: string;
  }

  let { item, class: className = '', testId }: Props = $props();

  const counts = $derived({
    attention: $attentionStore.total,
    decisions: $runtimeStore.openDecisionsCount,
    reports: $runtimeStore.unreadReportsCount,
  });
</script>

{#if item.count && counts[item.count] > 0}
  {@const count = counts[item.count]}
  <span class={className} data-testid={testId}>
    <CountBadge
      {count}
      attention={item.count === 'attention'}
      label={$t(COUNT_LABEL_KEYS[item.count], { count })}
    />
  </span>
{/if}
