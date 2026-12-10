<script lang="ts">
  import GitSourceIntakeModal from '../../lib/components/GitSourceIntakeModal.svelte';

  /**
   * The position the overview opens the git-source intake from: a control that holds the focus, so
   * the dialog has an opener to give it back to.
   */
  export let projectId = '';
  export let openLabel: string;
  /** Reports the plan a panel adopted or captured, so a test can wait for a late answer. */
  export let onCompleted: (planId: string) => void = () => {};

  let open = false;
</script>

<button type="button" on:click={() => (open = true)}>{openLabel}</button>

<GitSourceIntakeModal {projectId} {open} {onCompleted} onClose={() => (open = false)} />
