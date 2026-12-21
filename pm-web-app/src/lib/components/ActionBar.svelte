<script context="module" lang="ts">
  import type { ActMenuItem } from './ActMenu.svelte';

  /**
   * The visual bar of acts (VD-P-05, UX-P-04): one primary, up to three secondary, and the rest in
   * an overflow `IconButton` with a menu.
   *
   * The bar draws the acts it is given, with the role each act carries: a roleless list keeps the
   * old positional reading (first act primary, the next three secondary), and a destructive act is
   * never primary and never secondary, whatever role the caller marked. `lib/actions/byState.ts`
   * is where a state's acts and their roles come from.
   *
   * The overflow is a menu in the sense the role promises: opening it moves the focus to its first
   * enabled entry, the arrow keys and Home/End move within it, Tab closes it and puts the focus back
   * on the button, and Escape does the same.
   */
  export interface ActionBarAct extends ActMenuItem {
    /** Where the act sits; without a role the order decides, as before. */
    role?: 'primary' | 'secondary' | 'overflow';
  }
</script>

<script lang="ts">
  import { tick } from 'svelte';
  import Button from './Button.svelte';
  import CountBadge from './CountBadge.svelte';
  import IconButton from './IconButton.svelte';
  import ActMenu from './ActMenu.svelte';
  import { t } from '../i18n';
  import { phoneLayout } from '../utils/narrowLayout';

  /** The acts, most important first. */
  export let acts: ActionBarAct[] = [];
  /** Whether the whole bar waits for a running request. */
  export let busy = false;
  /** Reports the act a person chose, by its id. */
  export let onAct: (id: string) => void = () => {};
  /**
   * Whether the bar is the one act a list column's compact head carries: the main act alone, as a
   * secondary `Button`, with no secondary act and no overflow (`navigation.adoc#column-types`).
   */
  export let compact = false;

  /** How many secondary acts the bar shows before it overflows. */
  const MAX_SECONDARY = 3;

  let open = false;
  let host: HTMLElement | null = null;
  let overflowButton: HTMLElement | null = null;
  let actMenu: ActMenu | null = null;

  /** Whether the caller named the roles rather than only the order. */
  $: hasRoles = acts.some((act) => act.role !== undefined);
  $: primary = hasRoles
    ? acts.find((act) => act.role === 'primary' && !act.destructive)
    : acts.find((act) => !act.destructive);
  $: rest = acts.filter((act) => act !== primary);
  $: secondary = rest
    .filter((act) => (hasRoles ? act.role === 'secondary' && !act.destructive : !act.destructive))
    .slice(0, MAX_SECONDARY);
  $: overflow = rest.filter((act) => !secondary.includes(act));
  // A state can name no primary act (a running plan's acts are pause, chat, settings and cancel):
  // the compact head then carries the first act the bar would draw as its main act.
  $: compactAct = primary ?? secondary[0] ?? null;
  // At phone width the bar keeps one primary act — the first act when the state names no primary —
  // and folds every other act into the overflow menu, so the two stand on one row.
  $: shownPrimary = $phoneLayout ? (primary ?? secondary[0] ?? null) : primary;
  $: shownSecondary = $phoneLayout ? [] : secondary;
  $: shownOverflow = $phoneLayout ? rest.filter((act) => act !== shownPrimary) : overflow;

  async function handleTriggerClick(event: CustomEvent | MouseEvent): Promise<void> {
    overflowButton = (event.currentTarget as HTMLElement) ?? null;
    if (open) {
      open = false;
    } else {
      open = true;
      await tick();
      actMenu?.focusFirst();
    }
  }

  function chooseAct(id: string, target?: HTMLElement | null): void {
    target?.focus();
    onAct(id);
  }

  let previousPhoneLayout = $phoneLayout;

  /**
   * A breakpoint change can remove the focused overflow entry from the menu. Close the menu and
   * put the focus back on the overflow trigger (or the first act when the trigger disappears).
   */
  async function restoreFocusAfterLayoutChange(): Promise<void> {
    await tick();
    if (overflowButton?.isConnected) {
      overflowButton.focus();
      return;
    }
    host?.querySelector<HTMLElement>('.btn')?.focus();
  }

  $: if ($phoneLayout !== previousPhoneLayout) {
    previousPhoneLayout = $phoneLayout;
    if (open) {
      open = false;
      void restoreFocusAfterLayoutChange();
    }
  }
</script>

{#if acts.length > 0}
  <div class="action-bar" data-testid="action-bar" bind:this={host}>
    {#if compact}
      {#if compactAct}
        <Button
          variant="secondary"
          disabled={busy || compactAct.disabled}
          disabledReason={compactAct.disabledReason}
          title={compactAct.advisory}
          data-testid={`action-${compactAct.id}`}
          on:click={(event) => chooseAct(compactAct.id, event.currentTarget as HTMLElement)}
        >
          {compactAct.label}{#if compactAct.count}<CountBadge
              count={compactAct.count}
              label={compactAct.countLabel}
            />{/if}
        </Button>
      {/if}
    {:else}
      {#if shownPrimary}
        <Button
          variant="primary"
          disabled={busy || shownPrimary.disabled}
          disabledReason={shownPrimary.disabledReason}
          title={shownPrimary.advisory}
          data-testid={`action-${shownPrimary.id}`}
          on:click={(event) => chooseAct(shownPrimary.id, event.currentTarget as HTMLElement)}
        >
          {shownPrimary.label}{#if shownPrimary.count}<CountBadge
              count={shownPrimary.count}
              label={shownPrimary.countLabel}
            />{/if}
        </Button>
      {/if}

      {#each shownSecondary as act (act.id)}
        <Button
          variant="secondary"
          disabled={busy || act.disabled}
          disabledReason={act.disabledReason}
          title={act.advisory}
          data-testid={`action-${act.id}`}
          on:click={(event) => chooseAct(act.id, event.currentTarget as HTMLElement)}
        >
          {act.label}{#if act.count}<CountBadge
              count={act.count}
              label={act.countLabel}
            />{/if}
        </Button>
      {/each}

      {#if shownOverflow.length > 0}
        <div class="action-bar__overflow">
          <IconButton
            icon="act.more"
            label={$t('web.common.more')}
            advisory={$t('web.common.more.title')}
            aria-haspopup="menu"
            aria-expanded={open}
            disabled={busy}
            data-testid="action-bar-overflow"
            on:click={handleTriggerClick}
          />
          <ActMenu
            bind:this={actMenu}
            bind:open
            items={shownOverflow}
            label={$t('web.common.more')}
            {busy}
            confirmDestructive={false}
            triggerElement={overflowButton}
            onAct={(item) => onAct(item.id)}
            onClose={() => {
              open = false;
            }}
          />
        </div>
      {/if}
    {/if}
  </div>
{/if}

<style>
  .action-bar {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
  }

  .action-bar__overflow {
    position: relative;
    display: inline-flex;
  }

  /* A phone keeps the primary act and the overflow menu on one row. */
  @media (max-width: 767px) {
    .action-bar {
      flex-direction: row;
      flex-wrap: nowrap;
      align-items: center;
      max-inline-size: 100%;
      min-inline-size: 0;
    }

    .action-bar > :global(.btn) {
      flex: 0 1 auto;
      min-inline-size: 0;
      max-inline-size: 100%;
    }

    .action-bar :global(.btn__content) {
      min-inline-size: 0;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .action-bar__overflow {
      flex: 0 0 auto;
      margin-inline-start: auto;
    }
  }
</style>
