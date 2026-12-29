<script lang="ts">
  import { onMount, tick } from 'svelte';
  import { t, currentLocale } from '../i18n';
  import Button from '../components/Button.svelte';
  import Spinner from '../components/Spinner.svelte';
  import BrandMark from '../components/BrandMark.svelte';
  import PairingQr from '../components/PairingQr.svelte';
  import MascotFigure, { FIGURE_HEIGHT } from '../components/MascotFigure.svelte';
  import CodeField from '../components/CodeField.svelte';
  import CopyCommand from '../components/CopyCommand.svelte';
  import { formatTime } from '../display/format';
  import { focusOpenedHeading } from '../navigation/openedHeading';
  import {
    navigateTo,
    NO_PAIRING_FAILURE,
    pairBrowser,
    runtimeStore,
    type RevokedInfo,
  } from '../stores/runtime';
  import { errorCodeOf, isStorageUnavailable, runtimeWasMissed } from '../api/errors';

  /**
   * The pairing page (`entry.adoc`, The Pairing Page): the way in for a browser without a pairing,
   * and for one whose pairing ended, which reads the reason above the same form (`entry.adoc`,
   * A Revoked Device).
   */

  /**
   * The hero's height, within the design's 280–360 px (entry.adoc, The Pairing Page). The page's
   * free-height threshold in the stylesheet below follows from it.
   */
  const HERO_HEIGHT = 320;

  /** The two commands that give a code: on this machine, and from another computer. */
  const COMMANDS = [
    { where: 'web.pair.page.this_machine', command: 'pm-operator web open --pair' },
    { where: 'web.pair.page.other_computer', command: 'pm-operator web pair' },
  ];

  /** The sentence of a browser that cannot keep its pairing: storage is the cause, not the code. */
  const NO_SITE_DATA = 'web.pair.page.no_site_data';

  /** The sentence of a code that does not work: it works once, and a fresh one is needed. */
  const CODE_USED_UP = 'web.pair.page.invalid';

  /** The sentence of an answer that held no pairing record: it says nothing of the code. */
  const UNREADABLE_ANSWER = 'common.error.invalid_response.title';

  /** The id of the code field, which takes the focus after a refusal. */
  const CODE_FIELD_ID = 'pairing-code';

  let codeInput = $state('');
  let isCodeValid = $state(false);
  let isPairing = $state(false);
  /** The last refusal this page met, with the code it was about. */
  let refusal = $state<{ code: string; text: string } | null>(null);
  let isHeroVisible = $state(true);
  let pairingFrame: HTMLElement | null = $state(null);

  const code = $derived(plainCode(codeInput));
  /** Whether the code of the address did not pair; the page then stands with its refusal. */
  const addressRefused = $derived($runtimeStore.pairingFailed === true);
  /** Which refusal of a code of the address stands: the store counts them. */
  const addressRefusals = $derived($runtimeStore.pairingRefusals ?? 0);
  /**
   * Why the code of the address did not pair: no site data, an answer the client cannot read, a
   * refused code, or no answer.
   */
  const addressRefusalText = $derived.by(() => {
    if ($runtimeStore.pairingNoSiteData) {
      return noSiteDataText($runtimeStore.pairingCodeSpent === true);
    }
    if ($runtimeStore.pairingUnreadable) {
      return $t(UNREADABLE_ANSWER);
    }
    return $t($runtimeStore.refusedCode ? CODE_USED_UP : 'web.pair.page.offline');
  });

  /**
   * The sentence of a browser that could not keep its pairing.
   *
   * @param codeSpent whether the runtime had redeemed the code: "try again" then needs a fresh one,
   *   and the page says so after it
   * @returns the sentence, followed by the one about a fresh code where the code is used up
   */
  function noSiteDataText(codeSpent: boolean): string {
    return codeSpent ? `${$t(NO_SITE_DATA)} ${$t(CODE_USED_UP)}` : $t(NO_SITE_DATA);
  }
  /** What the page says of the code: a refusal stays until another complete code is typed. */
  const refused = $derived(
    // Every submission forgets what the address brought, so what the store reports is the newer.
    $runtimeStore.pairingFailed
      ? { code: plainCode($runtimeStore.refusedCode ?? ''), text: addressRefusalText }
      : refusal,
  );
  const codeError = $derived(refused?.text ?? null);
  const pairingUrl = $derived(`${window.location.origin}/pair#code=${code}`);
  const hasEnded = $derived($runtimeStore.isRevoked);
  const endReason = $derived(endReasonOf($runtimeStore.revokedInfo));

  /** @param written a code as a person writes it @returns it as the runtime reads it: no dash, in capitals */
  function plainCode(written: string): string {
    return written.replace(/[^A-Za-z0-9]/g, '').toUpperCase();
  }

  /** Takes the refusal off the page, whoever met it: this form or the code of the address. */
  function forgetRefusal(): void {
    refusal = null;
    runtimeStore.update((s) => ({ ...s, ...NO_PAIRING_FAILURE }));
  }

  /** @param completed the complete code the person typed; the refused one stays refused */
  function takeCompleteCode(completed: string): void {
    if (refused && plainCode(completed) !== refused.code) forgetRefusal();
  }

  /**
   * The sentence of why the pairing ended, from the facts the runtime reported.
   *
   * @param info the reason, the channel and the device it came from, and the moment; a page that was
   *   not open knows none of them
   * @returns the sentence; the generic one where the reason, its device or its moment is missing
   */
  function endReasonOf(info: RevokedInfo | null | undefined): string {
    const time = formatTime(info?.revoked_at, 'short', $currentLocale);
    if (info?.reason === 'device_expired') {
      return time ? $t('web.revoked.reason.idle_since', { time }) : $t('web.revoked.reason.idle');
    }
    if (info?.reason === 'device_revoked' && time) {
      if (info.channel === 'cli') return $t('web.revoked.reason.terminal', { time });
      if (info.device) return $t('web.revoked.reason.device', { device: info.device, time });
    }
    return $t('web.revoked.reason.unknown');
  }

  /**
   * Puts the focus into the code field: after a refusal the person goes on there, and the form
   * that held the focus before was taken away while the code was redeemed.
   */
  async function focusCodeField(): Promise<void> {
    await tick();
    document.getElementById(CODE_FIELD_ID)?.focus();
  }

  // A code the address brought and that did not pair: the refusal stands at the field, and the
  // focus with it, on the page that opens with it and on the open page a new address reaches.
  // Every refusal is one of its own: a second code of the address, refused while the first refusal
  // stands, takes the focus again, and no other change of the store does.
  $effect(() => {
    void addressRefusals;
    if (addressRefused) void focusCodeField();
  });

  /** Whether the stylesheet shows the hero, so a hidden one is not loaded eagerly. */
  function updateHeroVisibility(): void {
    const width = pairingFrame?.clientWidth || window.innerWidth;
    const height = window.innerHeight;
    isHeroVisible = width > 800 && (height > 520 || height === 0);
  }

  onMount(() => {
    // The page of an ended pairing takes the place of the one the person was on, focus included.
    if (hasEnded) void focusOpenedHeading({ onlyIfLost: true });
    updateHeroVisibility();
    if (typeof ResizeObserver === 'undefined' || !pairingFrame) return undefined;
    const observer = new ResizeObserver(updateHeroVisibility);
    observer.observe(pairingFrame);
    return () => observer.disconnect();
  });

  /**
   * Explains a refused pairing attempt without treating every failure as an invalid code.
   *
   * @param err the caught failure
   * @returns the catalogue text for the failure
   */
  function pairingErrorText(err: unknown): string {
    if (isStorageUnavailable(err)) {
      return noSiteDataText(err.codeSpent);
    }
    if (runtimeWasMissed(err)) {
      return $t('web.pair.page.offline');
    }
    if (errorCodeOf(err) === 'unauthorized') {
      return $t('web.revoked.reason.unknown');
    }
    if (errorCodeOf(err) === 'invalid_response') {
      // An answer that held no pairing record says nothing about the code.
      return $t(UNREADABLE_ANSWER);
    }
    return $t(CODE_USED_UP);
  }

  /** @param event the submission of the form, which stays on this page */
  async function submitPairing(event: SubmitEvent): Promise<void> {
    event.preventDefault();
    if (!isCodeValid || isPairing) return;
    const submitted = code;
    let wasRefused = false;
    isPairing = true;
    forgetRefusal();

    try {
      await pairBrowser(codeInput);
      if ($runtimeStore.isPaired) {
        navigateTo($runtimeStore.currentRoute);
      } else {
        // The runtime ended the new pairing at once: the page says so, and the code is used up.
        codeInput = '';
        void focusOpenedHeading({ always: true });
      }
    } catch (err: unknown) {
      refusal = { code: submitted, text: pairingErrorText(err) };
      // A code the runtime redeemed before the browser failed to keep the pairing is used up.
      if (isStorageUnavailable(err) && err.codeSpent) codeInput = '';
      wasRefused = true;
    } finally {
      isPairing = false;
    }
    if (wasRefused) void focusCodeField();
  }
</script>

<svelte:window onresize={updateHeroVisibility} />

<!-- The hero stands beside the card on a wide, tall page; the stylesheet hides it where the page is
     too narrow to hold both and below the free-height threshold, and switches the brand icon from
     28 px to 64 px with it. -->
<div class="pairing-frame" bind:this={pairingFrame}>
  <div class="pairing-page">
    <div class="pair-card" data-testid="pairing-view">
      {#if isPairing}
        <div class="pair-card__loading" role="status">
          <Spinner size="2rem" label={$t('web.pair.page.pairing')} />
          <p class="pair-card__loading-text">{$t('web.pair.page.pairing')}</p>
        </div>
      {:else}
        <div class="pair-card__brand">
          <span class="pair-card__mark pair-card__mark--with-hero" data-testid="pairing-mark-28">
            <BrandMark size={28} />
          </span>
          <span class="pair-card__mark pair-card__mark--alone" data-testid="pairing-mark-64">
            <BrandMark size={64} />
          </span>
          <span class="pair-card__wordmark">{$t('web.frame.brand')}</span>
        </div>

        <div class="pair-card__header">
          {#if hasEnded}
            <h1 class="pair-card__title">{$t('web.revoked.page.title')}</h1>
            <!-- The heading is read with the focus the page takes; the alert adds the reason. -->
            <p class="pair-card__reason" data-testid="revoked-reason" role="alert">{endReason}</p>
            <p class="pair-card__intro">{$t('web.revoked.page.intro')}</p>
          {:else}
            <h1 class="pair-card__title">{$t('web.pair.page.title')}</h1>
            <p class="pair-card__intro">{$t('web.pair.page.intro')}</p>
          {/if}
        </div>

        <form class="pair-card__form" onsubmit={submitPairing}>
          <div class="form-group">
            <CodeField
              id={CODE_FIELD_ID}
              label={$t('web.pair.page.code')}
              bind:value={codeInput}
              bind:complete={isCodeValid}
              oncomplete={takeCompleteCode}
              error={codeError}
              placeholder={$t('web.pair.page.code_placeholder')}
              testid="pairing-code"
            />
          </div>

          <div class="pair-card__help">
            <p class="pair-card__help-title">{$t('web.pair.page.get_code')}</p>
            {#each COMMANDS as { where, command } (command)}
              <div class="cmd-row">
                <span class="cmd-row__desc">{$t(where)}</span>
                <CopyCommand {command} />
              </div>
            {/each}
          </div>

          {#if isCodeValid && !codeError}
            <div class="pair-card__qr">
              <PairingQr value={pairingUrl} label={$t('web.pair.qr.label')} />
              <p class="pair-card__qr-hint">{$t('web.pair.qr.hint')}</p>
            </div>
          {/if}

          <div class="pair-card__footer">
            <Button type="submit" variant="primary" disabled={!isCodeValid}>
              {$t('web.pair.page.action')}
            </Button>
          </div>
        </form>
      {/if}
    </div>
    <div class="pairing-page__hero" data-testid="pairing-hero">
      {#if hasEnded}
        <MascotFigure pose="access-ended" height={FIGURE_HEIGHT} />
      {:else}
        <MascotFigure pose="welcome" height={HERO_HEIGHT} eager={isHeroVisible} entrance />
      {/if}
    </div>
  </div>
</div>

<style>
  /*
   * The query container. It stretches across the view area, so its width is the page's and never
   * the content's; the page inside it is centred by its own margins, and the hero follows this
   * width.
   */
  .pairing-frame {
    container: pairing-page / inline-size;
  }

  .pairing-page {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: var(--space-8);
    margin: var(--space-10) auto;
    padding: 0 var(--space-4);
  }

  .pair-card {
    max-width: 38rem;
    width: 100%;
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-lg);
    box-shadow: var(--shadow-2);
    overflow: hidden;
  }

  .pairing-page__hero {
    flex: 0 0 auto;
  }

  /* Beside the hero the icon stands at 28 px next to the wordmark, as the rail head carries it. */
  .pair-card__brand {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    padding: var(--space-8) var(--space-6) 0;
  }

  .pair-card__mark {
    display: inline-flex;
  }

  .pair-card__mark--alone {
    display: none;
  }

  .pair-card__wordmark {
    font-size: var(--text-2xl);
    font-weight: var(--weight-semibold);
    letter-spacing: -0.01em;
    color: var(--color-text-primary);
  }

  .pair-card__header {
    padding: var(--space-6) var(--space-6) var(--space-4);
  }

  .pair-card__title {
    font-size: var(--text-2xl);
    font-weight: 700;
    color: var(--color-text-primary);
    margin-bottom: var(--space-2);
  }

  .pair-card__reason {
    font-size: var(--text-base);
    line-height: var(--line-height-base);
    color: var(--color-text-primary);
    margin-bottom: var(--space-3);
  }

  .pair-card__intro {
    font-size: var(--text-base);
    color: var(--color-text-secondary);
  }

  .pair-card__form {
    padding: 0 var(--space-6) var(--space-6);
  }

  .form-group {
    margin-bottom: var(--space-6);
  }

  .pair-card__help {
    margin-bottom: var(--space-6);
    padding: var(--space-4);
    background-color: var(--color-bg-subtle);
    border-radius: var(--radius-md);
  }

  .pair-card__help-title {
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    margin-bottom: var(--space-3);
    color: var(--color-text-secondary);
  }

  .cmd-row {
    display: grid;
    grid-template-columns: 10rem 1fr;
    align-items: center;
    gap: var(--space-3);
    margin-bottom: var(--space-2);
    font-size: var(--text-xs);
  }

  .cmd-row:last-child {
    margin-bottom: 0;
  }

  .cmd-row__desc {
    color: var(--color-text-muted);
  }

  .pair-card__qr {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    margin-bottom: var(--space-6);
  }

  .pair-card__qr-hint {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
    text-align: center;
  }

  .pair-card__footer {
    display: flex;
    justify-content: flex-end;
    border-top: 1px solid var(--color-border);
    padding-top: var(--space-4);
  }

  .pair-card__loading {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: var(--space-4);
    padding: var(--space-10) var(--space-6);
  }

  .pair-card__loading-text {
    font-size: var(--text-base);
    color: var(--color-text-secondary);
  }

  @media (prefers-reduced-motion: reduce) {
    .pair-card__loading-text {
      display: none;
    }
  }

  /*
   * Where the hero is hidden, first: where the page is too narrow to hold it beside a card that
   * keeps its command rows and its button whole. The threshold leaves room for the hero's 218 px wide
   * figure, the gap, the page's side padding and a card of about 30rem. Without the hero the icon stands at
   * 64 px above the wordmark; the page keeps its side margin until the card fills it.
   */
  @container pairing-page (max-width: 50rem) {
    .pairing-page__hero {
      display: none;
    }

    .pair-card__brand {
      flex-direction: column;
    }

    .pair-card__mark--with-hero {
      display: none;
    }

    .pair-card__mark--alone {
      display: inline-flex;
    }

    .pairing-page {
      margin: var(--space-4) auto;
    }
  }

  /*
   * Where the hero is hidden, second: where the page's free height is below the figure's. The
   * threshold is the hero's 320 px plus the page's two outer margins and the top bar above it.
   * The icon switches with the hero, as above.
   */
  @media (max-height: 520px) {
    .pairing-page__hero {
      display: none;
    }

    .pair-card__brand {
      flex-direction: column;
    }

    .pair-card__mark--with-hero {
      display: none;
    }

    .pair-card__mark--alone {
      display: inline-flex;
    }
  }

  /* Where the page is no wider than the card's own text, a phone: the card fills it. */
  @container pairing-page (max-width: 30rem) {
    .pairing-page {
      padding: 0;
    }

    .pair-card {
      border-radius: 0;
      border-left: none;
      border-right: none;
    }

    .pair-card__header,
    .pair-card__form {
      padding-left: var(--space-4);
      padding-right: var(--space-4);
    }

    .cmd-row {
      grid-template-columns: 1fr;
    }

    .cmd-row__desc {
      grid-column: 1 / -1;
    }

    .pair-card__footer {
      justify-content: stretch;
    }

    .pair-card__footer :global(.btn) {
      width: 100%;
    }
  }
</style>
