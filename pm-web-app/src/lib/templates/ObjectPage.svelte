<script lang="ts">
  import { afterUpdate, onMount, type Snippet } from 'svelte';
  import SideColumn from './SideColumn.svelte';
  import { MEASURE_FALLBACK, windowFor, type ColumnWindow } from './columnWindow';

  /**
   * The object page (UX-P-03, template B): the head of an object — kind, title, id chip, state
   * sentence and the primary, secondary and overflow acts — an attention strip when the state asks
   * for something, the tabs and the body.
   *
   * On a page of its own the page is capped at 1440 px and centred. Inside the column engine it is
   * the object column, which carries no cap; `compact` draws the head of a list column instead:
   * `KindMark`, title, state word and the main act, and nothing below it. The object column's head
   * carries no path — the top bar's breadcrumb is the only one (`navigation.adoc#up`).
   *
   * Standing on its own it docks a side column — the chat — through `side`, `sideOpen` and
   * `onHideSide`, the same props the column engine and `WizardPage` take. Inside the engine the side
   * column stays the engine's, so `inColumn` and `compact` draw none.
   *
   * The template owns the regions; the view fills them with its own content, so no object view sets
   * its own page width. The attention slot takes the `AttentionStrip` component and the tabs slot
   * the `Tabs` component: the template puts no second surface, border or rule around them.
   */
  /** Whether the head is the head of a list column, with nothing below it. */
  export let compact = false;
  /** Whether the page stands inside the engine's object column: no cap and no page inset. */
  export let inColumn = false;
  /**
   * Whether the `notice` slot carries a notice. A slot is always present once the view supplies it, so
   * the view says whether it has something to say; without this the template would draw an empty
   * wrapper, and its gap, below a page that has nothing to report.
   */
  export let notice = false;
  /** The side column's content (the chat). */
  export let side: Snippet | undefined = undefined;
  /** Whether the side column is shown: the page docks it, the address's `chat=open` no longer decides. */
  export let sideOpen = false;
  /** The act that hides the side column; the view replaces the address (`Escape` included). */
  export let onHideSide: () => void = () => {};

  /** The row's gap between the object region and the side column (`--space-5`). */
  const DOCK_GAP = 20;
  /** The template's own container, which the column is measured on. */
  let frame: HTMLElement | null = null;
  /** The container's measured width; `0` until the observer's first report. */
  let measured = 0;
  /** Whether the side column stands beside the page: never inside the engine, never in a list column. */
  $: sideShown = sideOpen && side !== undefined && !compact && !inColumn;
  /** The column the side takes, computed from the container — never from the viewport. */
  $: layout = windowFor({
    // The row's own gap is part of what the object and the chat share.
    container: (measured > 0 ? measured : MEASURE_FALLBACK) - (sideShown ? DOCK_GAP : 0),
    depth: 1,
    sideOpen: sideShown,
  }) as ColumnWindow;
  /** Whether the side column takes the space, the page behind it inert. */
  $: sideTaken = sideShown && layout.sideTakesSpace;

  /** The control the focus left when the chat took the space, so it can return to it. */
  let remembered: HTMLElement | null = null;
  /** The control of the page's own content that last held the focus. */
  let lastControl: HTMLElement | null = null;
  /** The side column's state of the previous render, so a change is seen once. */
  let wasTaken = false;
  /** Whether the side column stood beside the page on the previous render. */
  let wasShown = false;
  /** Whether the first render has settled, so a page that opens with the chat does not take the focus. */
  let settled = false;

  onMount(() => {
    const element = frame;
    if (element === null) {
      return;
    }
    const initial = element.getBoundingClientRect().width;
    if (initial > 0) {
      measured = initial;
    }
    if (typeof ResizeObserver === 'undefined') {
      return;
    }
    const observer = new ResizeObserver((entries) => {
      const entry = entries[entries.length - 1];
      if (entry) {
        // The page's own box includes its padding: the content width is that box less the inset
        // `windowFor` subtracts, never the two subtracted twice.
        measured = entry.borderBoxSize?.[0]?.inlineSize ?? entry.contentRect.width;
      }
    });
    observer.observe(element);
    return () => observer.disconnect();
  });

  /**
   * @param event the focus moving inside the page's own content
   */
  function rememberControl(event: FocusEvent): void {
    const target = event.target as HTMLElement | null;
    if (target !== null && target !== frame) {
      lastControl = target;
    }
  }

  // The focus never falls to the page when the chat takes the space: it moves into the chat, and it
  // returns to the control it left when the chat comes back or goes — as `TriagePage` does
  // (`navigation.adoc#side-columns`, `#keys`). A chat that only becomes docked keeps its own focus,
  // so a person typing in it is never moved.
  afterUpdate(() => {
    const shown = sideShown;
    const taken = sideTaken;
    if (!settled) {
      // A page that opens with the chat keeps the composer's focus: the template only moves the
      // focus on a change it witnesses.
      settled = true;
      wasTaken = taken;
      wasShown = shown;
      return;
    }
    if (taken === wasTaken && shown === wasShown) {
      return;
    }
    if (!wasTaken && taken) {
      remembered = lastControl;
      const active = document.activeElement as HTMLElement | null;
      // The person may already be typing in the docked chat: the resize never moves that focus.
      if (active?.closest('[data-testid="side-column"]') === null || active === null) {
        frame?.querySelector<HTMLElement>('[data-testid="side-column"] button')?.focus();
      }
    } else if (!shown && (wasShown || wasTaken)) {
      // The chat is gone — hidden while docked, or after taking the space: the focus returns.
      restoreFocus();
    }
    wasTaken = taken;
    wasShown = shown;
  });

  /** Gives the focus back to the control the chat left, or to the page's head where none is known. */
  function restoreFocus(): void {
    const target = remembered ?? lastControl;
    remembered = null;
    const active = document.activeElement as HTMLElement | null;
    const stillOurs =
      active === null || active === document.body || frame?.contains(active) === true;
    if (!stillOurs) {
      return;
    }
    if (target !== null && target.isConnected) {
      target.focus();
      return;
    }
    const heading =
      frame?.querySelector<HTMLElement>(
        '.object-page__main h1, .object-page__main h2, .object-page__main .object-page__title',
      ) ?? null;
    if (heading !== null) {
      if (!heading.hasAttribute('tabindex')) {
        heading.setAttribute('tabindex', '-1');
      }
      heading.focus();
    }
  }

  /**
   * @param event the key press in the page
   */
  function onKeydown(event: KeyboardEvent): void {
    // An Escape the page's own dialog or menu already handled stays its key.
    if (event.defaultPrevented) {
      return;
    }
    if (event.key === 'Escape' && sideShown) {
      event.preventDefault();
      onHideSide();
    }
  }
</script>

<!-- svelte-ignore a11y_no_static_element_interactions -->
<div
  class="object-page"
  class:object-page--compact={compact}
  class:object-page--in-column={inColumn}
  class:object-page--side={sideShown}
  data-testid="object-page"
  bind:this={frame}
  onkeydown={onKeydown}
>
  <div
    class="object-page__main"
    data-testid="object-page-main"
    {...(sideTaken ? { inert: true } : {})}
    onfocusin={rememberControl}
  >
    {#if compact}
      <header class="object-page__head object-page__head--compact">
        <div class="object-page__identity">
          <div class="object-page__eyebrow">
            <span class="object-page__kind" data-testid="object-page-kind"><slot name="kind" /></span>
          </div>
          <h2 class="object-page__title" data-testid="object-page-title"><slot name="title" /></h2>
          <span class="object-page__state-word" data-testid="object-page-state"
            ><slot name="state" /></span
          >
        </div>

        <div class="object-page__acts">
          <slot name="primary" />
        </div>
      </header>

      {#if notice && $$slots.notice}
        <div class="object-page__notice" data-testid="object-page-notice">
          <slot name="notice" />
        </div>
      {/if}
    {:else}
      <header class="object-page__head">
        <div class="object-page__identity">
          <div class="object-page__eyebrow">
            <span class="object-page__kind" data-testid="object-page-kind"><slot name="kind" /></span>
          </div>
          <h1 class="object-page__title" data-testid="object-page-title"><slot name="title" /></h1>
          <div class="object-page__state">
            <span class="object-page__id" data-testid="object-page-id"><slot name="id" /></span>
            <span class="object-page__state-sentence" data-testid="object-page-state"
              ><slot name="state" /></span
            >
          </div>
        </div>

        <div class="object-page__acts">
          <slot name="primary" />
          <slot name="secondary" />
          <slot name="overflow" />
        </div>
      </header>

      {#if $$slots.attention}
        <div class="object-page__attention" data-testid="object-page-attention">
          <slot name="attention" />
        </div>
      {/if}

      {#if notice && $$slots.notice}
        <div class="object-page__notice" data-testid="object-page-notice">
          <slot name="notice" />
        </div>
      {/if}

      {#if $$slots.tabs}
        <div class="object-page__tabs" data-testid="object-page-tabs">
          <slot name="tabs" />
        </div>
      {/if}

      <div class="object-page__body" data-testid="object-page-body">
        <slot />
      </div>
    {/if}
  </div>

  {#if sideShown && side}
    <SideColumn
      side={side as Snippet}
      width={layout.sideWidth}
      takesSpace={layout.sideTakesSpace}
      onHide={onHideSide}
    />
  {/if}
</div>

<style>
  .object-page {
    display: flex;
    flex-direction: column;
    gap: var(--space-5);
    width: 100%;
    max-width: 1440px;
    margin-inline: auto;
    min-inline-size: 0;
    padding: var(--space-6);
  }

  /* With the chat docked the page is the row that holds it: the object keeps the room the side
     column leaves, measured on this container, and its own cap. */
  .object-page--side {
    flex-direction: row;
    align-items: flex-start;
    max-width: none;
    margin-inline: 0;
  }

  .object-page--side .object-page__main {
    max-inline-size: 1440px;
  }

  .object-page__main {
    display: flex;
    flex-direction: column;
    flex: 1 1 auto;
    gap: var(--space-5);
    min-inline-size: 0;
  }

  /* The chat takes the space: the page behind it leaves the frame and the accessibility tree. */
  .object-page__main[inert] {
    display: none;
  }

  /* Inside a column the object takes the column's width: no cap, no page inset of its own. */
  .object-page--compact {
    max-width: none;
    margin-inline: 0;
    padding: 0;
    gap: var(--space-3);
  }

  .object-page--compact .object-page__main {
    gap: var(--space-3);
  }

  /* The full head in the object column: the same, with the page's own spacing inside the column. */
  .object-page--in-column {
    max-width: none;
    margin-inline: 0;
    padding: 0;
  }

  .object-page__head {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-start;
    justify-content: space-between;
    gap: var(--space-4);
    min-inline-size: 0;
  }

  .object-page__head--compact {
    align-items: center;
    gap: var(--space-3);
  }

  .object-page__identity {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    min-inline-size: 0;
  }

  .object-page__eyebrow {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    gap: var(--space-3);
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  .object-page__title {
    margin: 0;
    overflow-wrap: anywhere;
    color: var(--color-text-primary);
    font-size: var(--text-2xl);
    font-weight: var(--weight-semibold);
    line-height: var(--line-height-2xl);
  }

  .object-page--compact .object-page__title {
    font-size: var(--text-lg);
    line-height: var(--line-height-lg);
  }

  .object-page__state {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
  }

  .object-page__id {
    padding: var(--space-1) var(--space-2);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-full);
    background-color: var(--color-bg-subtle);
    color: var(--color-text-secondary);
    font-family: var(--font-mono);
    font-size: var(--text-xs);
  }

  .object-page__state-sentence {
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .object-page__state-word {
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .object-page__acts {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    min-inline-size: 0;
    max-inline-size: 100%;
  }

  .object-page__body {
    min-inline-size: 0;
  }

  /* The phone takes the app's narrow inset, as every view did before the template owned it. A
     column of the engine brings its own inset and keeps `padding: 0`. */
  @media (max-width: 480px) {
    .object-page:not(.object-page--compact):not(.object-page--in-column) {
      padding: var(--space-3);
    }
  }
</style>
