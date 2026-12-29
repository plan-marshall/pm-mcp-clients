<script lang="ts">
  import { onMount } from 'svelte';
  import AppRouter from '../../../lib/views/AppRouter.svelte';
  import { adoptRouteFromLocation } from '../../../lib/stores/runtime';

  // `/epics/{id}` addresses one epic; its decomposition is the page `decomposition` below it.
  onMount(() => {
    adoptRouteFromLocation();
  });
</script>

<AppRouter />
