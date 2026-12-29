<script lang="ts">
  import { onMount } from 'svelte';
  import AppRouter from '../../../../lib/views/AppRouter.svelte';
  import { adoptRouteFromLocation } from '../../../../lib/stores/runtime';

  // The path names the epic; the decomposition resolves its own project from the epic, so the
  // address carries no `?project=` and the page names none. The one parser of the addresses reads
  // it, as for every other page.
  onMount(() => {
    adoptRouteFromLocation();
  });
</script>

<AppRouter />
