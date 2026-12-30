<script lang="ts">
  import { onMount } from 'svelte';
  import AppRouter from '../../lib/views/AppRouter.svelte';
  import { adoptRouteFromLocation } from '../../lib/stores/runtime';

  // A plain link leads here while another view is shown (the credentials a source of the start
  // lacks, the settings the finished setup names): the page takes its address, or the view that
  // was shown would be drawn again and write its own address back.
  onMount(() => {
    adoptRouteFromLocation();
  });
</script>

<AppRouter />
