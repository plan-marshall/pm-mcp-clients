<script lang="ts">
  import { onMount } from 'svelte';
  import { t } from '../i18n';
  import Button from '../components/Button.svelte';
  import Spinner from '../components/Spinner.svelte';
  import BrandMark from '../components/BrandMark.svelte';
  import PairingQr from '../components/PairingQr.svelte';
  import MascotFigure from '../components/MascotFigure.svelte';
  import CodeField from '../components/CodeField.svelte';
  import Chip from '../components/Chip.svelte';
  import ThemeChoice from '../shell/ThemeChoice.svelte';
  import LocaleSwitch from '../shell/LocaleSwitch.svelte';
  import { pairBrowser, runtimeStore, navigateTo } from '../stores/runtime';

  /**
   * The hero's height, within the design's 280–360 px (entry.adoc, The Pairing Page). The page's
   * free-height threshold in the stylesheet below follows from it.
   */
  const HERO_HEIGHT = 320;

  let codeInput = '';
  let isPairing = false;
  let errorMessage = '';
  let isCodeValid = false;
  let isHeroVisible = true;
  let pairingFrame: HTMLElement | null = null;

  function updateHeroVisibility(): void {
    const width =
      pairingFrame?.clientWidth || (typeof window !== 'undefined' ? window.innerWidth : 0);
    const height = typeof window !== 'undefined' ? window.innerHeight : 0;
    isHeroVisible = width > 800 && (height > 520 || height === 0);
  }

  if (typeof window !== 'undefined') {
    updateHeroVisibility();
  }

  onMount(() => {
    updateHeroVisibility();
    const ro =
      typeof ResizeObserver !== 'undefined'
        ? new ResizeObserver(() => updateHeroVisibility())
        : null;
    if (pairingFrame && ro) {
      ro.observe(pairingFrame);
    }
    window.addEventListener('resize', updateHeroVisibility);
    return () => {
      ro?.disconnect();
      window.removeEventListener('resize', updateHeroVisibility);
    };
  });

  const cmdLocal = 'pm-operator web open --pair';
  const cmdRemote = 'pm-operator web pair';

  $: pairingUrl =
    typeof window !== 'undefined'
      ? `${window.location.origin}/pair#code=${codeInput.replace(/[^A-Za-z0-9]/g, '').toUpperCase()}`
      : '';

  /**
   * Explains a refused pairing attempt without treating every failure as an invalid code.
   *
   * @param err the caught failure
   * @returns the catalogue text for the failure
   */
  function pairingErrorText(err: unknown): string {
    const message = err instanceof Error ? err.message : '';
    if (message === 'network_offline') {
      return $t('web.pair.page.offline');
    }
    if (message === 'unauthorized') {
      return $t('web.revoked.reason.unknown');
    }
    return $t('web.pair.page.invalid');
  }

  async function submitPairing(codeToPair: string) {
    if (!codeToPair || isPairing) return;
    isPairing = true;
    errorMessage = '';
    runtimeStore.update((s) => ({ ...s, pairingFailed: false }));

    try {
      await pairBrowser(codeToPair);
      navigateTo($runtimeStore.currentRoute);
    } catch (err: unknown) {
      errorMessage = pairingErrorText(err);
    } finally {
      isPairing = false;
    }
  }

  function handleManualSubmit(e: Event) {
    e.preventDefault();
    submitPairing(codeInput);
  }
</script>

<!-- The hero stands beside the card on a wide, tall page; the stylesheet hides it where the page is
     too narrow to hold both and below the free-height threshold, and switches the brand icon from
     28 px to 64 px with it. -->
<div class="pairing-frame" bind:this={pairingFrame}>
  <div class="pairing-page">
    <div class="pair-card" data-testid="pairing-view">
      {#if $runtimeStore.isRevoked}
        <div class="revoked-banner" role="alert">
          <h2 class="revoked-banner__title">{$t('web.revoked.page.title')}</h2>
          <p class="revoked-banner__reason">
            {$runtimeStore.revokedReason || $t('web.revoked.reason.unknown')}
          </p>
        </div>
      {/if}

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
          <h1 class="pair-card__title">{$t('web.pair.page.title')}</h1>
          <p class="pair-card__intro">{$t('web.pair.page.intro')}</p>
        </div>

        <form class="pair-card__form" on:submit={handleManualSubmit}>
          <div class="form-group">
            <CodeField
              id="pairing-code"
              label={$t('web.pair.page.code')}
              bind:value={codeInput}
              bind:complete={isCodeValid}
              error={errorMessage ||
                ($runtimeStore.pairingFailed ? $t('web.pair.page.invalid') : null)}
              disabled={isPairing}
              placeholder={$t('web.pair.page.code_placeholder')}
              testid="pairing-code"
            />
          </div>

          <div class="pair-card__help">
            <p class="pair-card__help-title">{$t('web.pair.page.get_code')}</p>
            <div class="cmd-row">
              <span class="cmd-row__desc">{$t('web.pair.page.this_machine')}</span>
              <Chip value={cmdLocal} />
            </div>
            <div class="cmd-row">
              <span class="cmd-row__desc">{$t('web.pair.page.other_computer')}</span>
              <Chip value={cmdRemote} />
            </div>
          </div>

          {#if isCodeValid}
            <div class="pair-card__qr">
              <PairingQr value={pairingUrl} label={$t('web.pair.qr.label')} />
              <p class="pair-card__qr-hint">{$t('web.pair.qr.hint')}</p>
            </div>
          {/if}

          <div class="pair-card__footer">
            <Button type="submit" variant="primary" disabled={!isCodeValid} loading={isPairing}>
              {$t('web.pair.page.action')}
            </Button>
          </div>
        </form>
      {/if}
      <!-- Below 768 px the rail is hidden, so this page carries the browser's two choices; from
           768 px up the rail foot carries them, and two controls never stand on one screen. -->
      <div class="entry-preferences" data-testid="pairing-preferences">
        <ThemeChoice idPrefix="pairing" />
        <LocaleSwitch idPrefix="pairing" />
      </div>
    </div>
    <div class="pairing-page__hero" data-testid="pairing-hero">
      <MascotFigure pose="welcome" height={HERO_HEIGHT} eager={isHeroVisible} entrance />
    </div>
  </div>
</div>

<style>
  /*
   * The query container. It stretches across the view area, so its width is the page's and never
   * the content's; the page inside it is centred by its own margins. The hero follows this width,
   * not the viewport's, because the rail takes up to 232 px of the viewport.
   */
  .pairing-frame {
    container: pairing-page / inline-size;
  }

  /* The phone's own choices: the rail hides below 768 px, so this page carries them there. */
  .entry-preferences {
    display: none;
    flex-wrap: wrap;
    align-items: center;
    justify-content: flex-end;
    gap: var(--space-2);
    padding: 0 var(--space-6) var(--space-4);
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

  .revoked-banner {
    background-color: var(--color-danger-subtle);
    border-bottom: 1px solid var(--color-danger);
    padding: var(--space-4) var(--space-6);
  }

  .revoked-banner__title {
    font-size: var(--text-base);
    font-weight: 600;
    color: var(--color-danger);
    margin-bottom: var(--space-1);
  }

  .revoked-banner__reason {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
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
    font-weight: 600;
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
    font-weight: 600;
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
   * 64 px above the wordmark and the page drops its outer margin.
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
      padding: 0;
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

  @media (max-width: 767px) {
    .entry-preferences {
      display: flex;
      padding-inline: var(--space-4);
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
