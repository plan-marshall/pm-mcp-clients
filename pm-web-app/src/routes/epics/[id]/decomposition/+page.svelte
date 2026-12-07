<script lang="ts">
  import { onMount } from 'svelte';
  import AppRouter from '../../../../lib/views/AppRouter.svelte';
  import { openEpicDecomposition } from '../../../../lib/stores/runtime';

  // The path names the epic; the decomposition resolves its own project from the epic, so the
  // address carries no `?project=` and the page names none.
  onMount(() => {
    const parts = window.location.pathname.split('/').filter(Boolean);
    const id = parts[1] ? decodeURIComponent(parts[1]) : '';
    openEpicDecomposition(id);
  });
</script>

<AppRouter />
