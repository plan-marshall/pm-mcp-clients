<script lang="ts">
  import { onMount } from 'svelte';
  import AppRouter from '../../lib/views/AppRouter.svelte';
  import { adoptRouteFromLocation } from '../../lib/stores/runtime';

  // Every path without a page of its own; the store shows the page that says so.
  onMount(() => {
    adoptRouteFromLocation();
  });
</script>

<AppRouter />
