<script lang="ts">
  import { t } from '../i18n';
  import EmptyState from '../components/EmptyState.svelte';
  import { openAttention } from '../stores/runtime';

  /**
   * The page of an address that is not one of the app's (entry.adoc, An Address That Leads
   * Nowhere): one sentence, and the lens of what waits as the way on. The address stays in the
   * bar, so a mistyped one can be corrected there.
   */
</script>

<EmptyState
  title={$t('web.nowhere.page.title')}
  message={$t('web.nowhere.page.intro')}
  mascot="questioning"
  actionLabel={$t('overview.needs.title')}
  onAct={openAttention}
  titleLevel={1}
  testid="nowhere-view"
/>
