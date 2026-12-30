<script lang="ts">
  import LaterRunUnread from './LaterRunUnread.svelte';
  import { isLaterRunState } from './laterRun';
  import RolesReview from './RolesReview.svelte';
  import type { ScreenProps } from './screens';

  /**
   * The role assignment (`roles.review`, `roles.reconfigure`). A later run without a role has
   * nothing to assign: the page says that the recorded values did not arrive, and draws no act.
   */
  let { view }: ScreenProps = $props();

  const unread = $derived(isLaterRunState(view.state) && view.arrayField('roles').length === 0);
</script>

{#if unread}
  <LaterRunUnread {view} />
{:else}
  <RolesReview {view} />
{/if}
