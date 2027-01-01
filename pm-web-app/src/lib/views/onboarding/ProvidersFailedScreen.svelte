<script lang="ts">
  import Button from '../../components/Button.svelte';
  import CredentialEntry from '../../components/CredentialEntry.svelte';
  import FormStatus from '../../components/FormStatus.svelte';
  import { t } from '../../i18n';
  import WizardFooter from '../../templates/WizardFooter.svelte';
  import ScreenBack from './ScreenBack.svelte';
  import { isWayBackId, type ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * A provider whose check failed (`providers.failed`): the provider, the cause and the fix, and
   * the acts the state offers (UC-F-09, onboarding-steps-4-7.adoc, Check).
   *
   * "Enter the token again" is the fix, and it comes first: it opens the token entry for that
   * provider in place, and it is the filled act where the runtime preselects its own way to the
   * token (`fix_credential`). "Check again" and "Continue without" are the state's own links, in
   * its words. A state that names no key for the token offers no entry in place: its
   * `fix_credential`, where it has one, is then an act like the others.
   */
  let { view }: ScreenProps = $props();

  /** The provider's name, as the state reports it. */
  const provider = $derived(view.field('provider') ?? '');

  /**
   * The key of the provider's token: the provider's id, which the state names for this purpose.
   *
   * The entry is offered only with a key: storing a token under the provider's display name would
   * put it where the verification never looks, so a state that names no id gets no entry rather
   * than a guessed one.
   */
  const credentialKey = $derived(view.field('provider_id'));

  /**
   * Whether the operator asked for the token entry of the provider on screen. One state reports
   * the failed providers in turn under one id: the entry of one is closed, with what was typed in
   * it, as soon as the state names another.
   */
  let entering = $derived.by(() => {
    void credentialKey;
    return false;
  });

  /**
   * Whether a token was stored for the provider on screen: the entry closes at once, so the screen
   * says it in a region of its own.
   */
  let stored = $derived.by(() => {
    void credentialKey;
    return false;
  });

  /**
   * The token is stored: close the entry and take the state's own re-check, so the saved secret is
   * verified instead of leaving the operator with a closed form and a failed row. An entry that
   * reports a key the state names no more is not the one on screen: nothing follows from it.
   *
   * @param key the key the token was stored under
   */
  function tokenStored(key: string): void {
    if (key !== credentialKey) return;
    entering = false;
    stored = true;
    const again = view.linkBy('check_again', 'recheck', 'check');
    if (again) view.onLink(again.id);
  }

  /** The runtime's own way to the token, which the entry in place stands for. */
  const FIX = 'fix_credential';

  /** Whether the fix is the act the runtime preselects. */
  const fixFirst = $derived(view.linkBy(FIX)?.isPrimary === true);

  /** The acts beside the entry in place: every link but the way back and the fix it stands for. */
  const acts = $derived(
    view.links.filter((link) => !isWayBackId(link.id) && !(credentialKey && link.id === FIX)),
  );
</script>

<div class="state-card" data-testid="providers-failed">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <dl class="detail-list list-rows">
    {#if provider}
      <div class="detail-row list-row">
        <dt>{$t('onboard.providers.field')}</dt>
        <dd>{provider}</dd>
      </div>
    {/if}
    {#if view.field('cause')}
      <div class="detail-row list-row">
        <dt>{$t('onboard.state.cause')}</dt>
        <dd>{view.field('cause')}</dd>
      </div>
    {/if}
    {#if view.field('fix')}
      <div class="detail-row list-row">
        <dt>{$t('onboard.state.fix')}</dt>
        <dd class="mono">{view.field('fix')}</dd>
      </div>
    {/if}
  </dl>

  {#if credentialKey && entering}
    <div class="providers-failed__token">
      <!-- An entry of its own for each provider: it never passes a typed token on to the next. -->
      {#key credentialKey}
        <CredentialEntry
          {credentialKey}
          label={provider}
          on:saved={(event) => tokenStored(event.detail.key)}
        />
      {/key}
    </div>
  {/if}

  {#if credentialKey}
    <!-- The region stands before its line does, so that the token is stored is announced. -->
    <div data-testid="providers-failed-stored">
      <FormStatus message={stored ? $t('entry.credentials.stored') : ''} tone="success" />
    </div>
  {/if}

  {#if credentialKey || view.links.length > 0}
    <WizardFooter class="state-card__actions">
      {#snippet back()}<ScreenBack {view} />{/snippet}
      {#if credentialKey}
        <Button
          variant={fixFirst ? 'primary' : 'secondary'}
          loading={view.busy}
          aria-expanded={entering}
          onclick={() => (entering = !entering)}
          data-testid="providers-failed-enter-token"
        >
          {$t('onboard.providers.failed.enter_token')}
        </Button>
      {/if}
      {#each acts as link (link.id)}
        <Button
          variant={link.isPrimary ? 'primary' : 'secondary'}
          loading={view.busy}
          onclick={() => view.onLink(link.id)}
        >
          {view.linkLabel(link.id)}
        </Button>
      {/each}
    </WizardFooter>
  {/if}
</div>

<style>
  .providers-failed__token {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    margin-block: var(--space-4);
    align-items: flex-start;
  }
</style>
