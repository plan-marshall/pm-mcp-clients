<script lang="ts">
  import { tick } from 'svelte';
  import type { Component } from 'svelte';
  import MissingScreen from './MissingScreen.svelte';
  import type { OnboardingScreenContext, ScreenProps } from './screens';

  /**
   * Draws the one screen the registry named for the current state, and the fallback when it named
   * none.
   *
   * The host exists because the screen changes while the frame stays: a component held in a
   * constant inside the view's markup would keep the first screen it saw.
   *
   * The host also moves the focus to the new step's heading when the state's id changes
   * (`navigation.adoc`, The Focus): the first render after a page load and a refresh of the same
   * state leave the focus where it was, so the move keys on the state's id, never on the component
   * — two consent states in a row share one screen.
   */
  let { screen, view }: { screen: Component<ScreenProps> | null; view: OnboardingScreenContext } =
    $props();

  const Screen = $derived(screen);

  let host = $state<HTMLElement>();
  /**
   * The last screen the host observed, so only a change of it moves the focus: the state id, and
   * the kind of a consent, because one state asks the speech role's consents in turn.
   */
  let lastStateId: string | null = null;
  /** Whether a non-null state was seen at all; the first one is the page's first render. */
  let observedState = false;

  $effect(() => {
    const id = view.state?.state ?? null;
    if (id === null) return;
    const kind = (view.state as Record<string, unknown> | null)?.kind;
    const stateId = `${id}\u0000${typeof kind === 'string' ? kind : ''}`;
    if (!observedState) {
      observedState = true;
      lastStateId = stateId;
      return;
    }
    if (stateId === lastStateId) return;
    lastStateId = stateId;
    void moveFocusToHeading();
  });

  /**
   * Moves the focus to the new screen's heading, or to its card where a screen has no heading.
   *
   * The heading of a screen carries `tabindex="-1"` already (`StateHeading`, `ConsentBox`); the
   * card is given one here, because a card is not focusable by nature.
   */
  async function moveFocusToHeading(): Promise<void> {
    await tick();
    const heading = host?.querySelector<HTMLElement>('h1, h2');
    const target =
      heading ??
      host?.querySelector<HTMLElement>('.state-card, .consent-box') ??
      (host as HTMLElement | undefined);
    if (!target) return;
    if (!target.hasAttribute('tabindex')) target.setAttribute('tabindex', '-1');
    target.focus();
  }
</script>

<div class="screen-host" bind:this={host}>
  {#if Screen}
    <Screen {view} />
  {:else}
    <MissingScreen {view} />
  {/if}
</div>

<style>
  /* The wrapper exists for the focus, never for layout. */
  .screen-host {
    display: contents;
  }
</style>
