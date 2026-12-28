<script module lang="ts">
  import { writable } from 'svelte/store';

  /** Whether the keyboard shortcut help dialog is open. */
  export const shortcutHelpOpen = writable<boolean>(false);

  /** Opens the keyboard shortcut help dialog. */
  export function openShortcutHelp(): void {
    shortcutHelpOpen.set(true);
  }

  /** Closes the keyboard shortcut help dialog. */
  export function closeShortcutHelp(): void {
    shortcutHelpOpen.set(false);
  }
</script>

<script lang="ts">
  import { onMount } from 'svelte';
  import { t } from '../i18n';
  import Dialog from './Dialog.svelte';
  import Button from './Button.svelte';
  import {
    SCOPE_PRIORITY,
    formatShortcutHint,
    isSingleKeyShortcut,
    registerShortcut,
    shortcutsStore,
    singleKeyShortcutsEnabled,
    type ShortcutBinding,
    type ShortcutScope,
  } from './shortcuts';

  /**
   * Keyboard shortcut help dialog (`doc/design/web-app/keyboard.adoc`).
   *
   * Lists every active shortcut binding registered for the current view, grouped by scope. Single-
   * character shortcuts disappear when the browser-local single-key setting is turned off. Opened
   * with `?` or from the command palette; closed with one `Escape` press.
   */
  const visibleBindings = $derived.by<ShortcutBinding[]>(() => {
    // Re-evaluate predicates whenever the help dialog opens or closes.
    void $shortcutHelpOpen;
    return $shortcutsStore.filter((binding) => {
      if (!$singleKeyShortcutsEnabled) {
        const single = binding.singleKey ?? isSingleKeyShortcut(binding.keys);
        if (single) {
          return false;
        }
      }
      return !binding.when || binding.when();
    });
  });

  const groups = $derived.by<Array<{ scope: ShortcutScope; items: ShortcutBinding[] }>>(() =>
    SCOPE_PRIORITY.map((scope) => ({
      scope,
      items: visibleBindings.filter((binding) => binding.scope === scope),
    })).filter((group) => group.items.length > 0),
  );

  onMount(() => {
    const unregister = registerShortcut({
      id: 'global.help',
      scope: 'global',
      keys: '?',
      labelKey: 'shortcuts.help.open',
      handler: () => {
        openShortcutHelp();
      },
    });
    return () => {
      unregister();
      // The frame withdraws the dialog with the rail; it must not come back open.
      closeShortcutHelp();
    };
  });
</script>

<Dialog
  open={$shortcutHelpOpen}
  title={$t('shortcuts.help.title')}
  testid="shortcut-help-dialog"
  onClose={closeShortcutHelp}
>
  {#if groups.length === 0}
    <p class="shortcut-help__empty">{$t('shortcuts.help.empty')}</p>
  {:else}
    <div class="shortcut-help">
      {#each groups as group (group.scope)}
        <section class="shortcut-help__group" data-scope={group.scope}>
          <h3 class="shortcut-help__heading">{$t(`shortcuts.help.scope.${group.scope}`)}</h3>
          <dl class="shortcut-help__list">
            {#each group.items as item (item.id)}
              <div class="shortcut-help__row">
                <dt class="shortcut-help__label">{$t(item.labelKey, item.labelArgs)}</dt>
                <dd class="shortcut-help__key">
                  <kbd class="shortcut-help__kbd">{formatShortcutHint(item.keys)}</kbd>
                </dd>
              </div>
            {/each}
          </dl>
        </section>
      {/each}
    </div>
  {/if}

  <svelte:fragment slot="footer">
    <Button variant="secondary" data-testid="shortcut-help-close" on:click={closeShortcutHelp}>
      {$t('common.action.close')}
    </Button>
  </svelte:fragment>
</Dialog>

<style>
  .shortcut-help {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
  }

  .shortcut-help__group {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .shortcut-help__heading {
    margin: 0;
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
    color: var(--color-text-muted);
    text-transform: uppercase;
    letter-spacing: 0.04em;
  }

  .shortcut-help__list {
    display: flex;
    flex-direction: column;
    gap: 0;
    margin: 0;
    padding: 0;
  }

  .shortcut-help__row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-3);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .shortcut-help__label {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .shortcut-help__key {
    margin: 0;
    flex: 0 0 auto;
  }

  .shortcut-help__kbd {
    display: inline-block;
    padding: 2px var(--space-2);
    border: 1px solid var(--color-border-strong);
    border-radius: var(--radius-sm);
    background-color: var(--color-bg-subtle);
    color: var(--color-text-primary);
    font-family: var(--font-mono);
    font-size: var(--text-xs);
    line-height: 1.4;
  }

  .shortcut-help__empty {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }
</style>
