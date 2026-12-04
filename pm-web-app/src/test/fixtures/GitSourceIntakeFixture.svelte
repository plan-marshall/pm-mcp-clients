<script lang="ts">
  import GitSourceIntakeModal from '../../lib/components/GitSourceIntakeModal.svelte';

  /**
   * The position the overview opens the git-source intake from: a control that holds the focus, so
   * the dialog has an opener to give it back to.
   */
  export let projectId = '';
  export let openLabel: string;

  let open = false;
</script>

<button type="button" on:click={() => (open = true)}>{openLabel}</button>

<GitSourceIntakeModal {projectId} {open} onClose={() => (open = false)} />
