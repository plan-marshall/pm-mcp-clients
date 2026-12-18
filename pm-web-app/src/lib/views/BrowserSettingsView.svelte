<script lang="ts">
  import { t } from '../i18n';
  import ThemeChoice from '../shell/ThemeChoice.svelte';
  import LocaleSwitch from '../shell/LocaleSwitch.svelte';

  /**
   * The settings that belong to this browser alone (the "This browser" tab of the one settings
   * view): the theme and the interface language. A choice applies at once — there is no form and no
   * Save button — and it is kept in this browser's storage, never sent to the machine. A later
   * setting of the browser finds its home here rather than in another view.
   */
</script>

<div class="browser-settings" data-testid="browser-settings">
  <p class="browser-settings__hint">{$t('web.settings.browser.kept')}</p>

  <section class="browser-settings__section">
    <ThemeChoice idPrefix="browser" legend={$t('web.settings.browser.theme')} />
  </section>

  <section class="browser-settings__section">
    <LocaleSwitch
      idPrefix="browser"
      variant="choice"
      legend={$t('web.settings.browser.language')}
    />
  </section>
</div>

<style>
  .browser-settings {
    display: flex;
    flex-direction: column;
    gap: var(--space-6);
  }

  .browser-settings__hint {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
    line-height: 1.5;
  }

  .browser-settings__section {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }
</style>
