<script lang="ts">
  import Button from '../../components/Button.svelte';
  import CopyCommand from '../../components/CopyCommand.svelte';
  import SecretField from '../../components/SecretField.svelte';
  import WizardFooter from '../../templates/WizardFooter.svelte';
  import { onDestroy, tick } from 'svelte';
  import { t } from '../../i18n';
  import { isConfirmingEnter } from '../../utils/ime';
  import { isLoopbackSession } from '../../utils/loopback';
  import { uniqueId } from '../../utils/uniqueId';
  import ScreenBack from './ScreenBack.svelte';
  import { isWayBackId, type OfferedLink, type ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * The token one provider needs (`providers.credentials`): the masked field and the
   * one act that stores it (onboarding-steps-4-7.adoc, ⑦ Providers, Credentials).
   *
   * The act is the link the runtime preselects, and the token is that link's body, under the name
   * the link asks its text for. The token is held only while it is typed: it is forgotten the
   * moment it is sent and the moment the state names another provider, and it is never written
   * anywhere else on the page. Where the state names another provider while a token is being typed,
   * the new field takes nothing until it is focused anew: the keys still on their way, and the Enter
   * that ends them, were meant for the provider before.
   *
   * A token is entered on the machine only: a browser of the network gets the command for a
   * terminal of the machine in place of the field, and reads the state again once it ran. The
   * state's other acts, the way back among them, stand there as on the machine; only the act that
   * needs the field does not.
   */
  let { view }: ScreenProps = $props();

  /** The types of a link's parameter that hold the token: a secret first, a text second. */
  const TOKEN_TYPES = ['secret', 'text'];

  /** The name a token travels under where the link names no field of its own. */
  const DEFAULT_FIELD = 'token';

  /** The act that stores the token: the link the runtime preselects. */
  const store = $derived(view.links.find((link) => link.isPrimary));

  /** The key the token is stored under, which the command for a terminal names. */
  const providerId = $derived(view.field('provider_id'));

  /**
   * What the field asks its token for: the state, the provider it names and the act that stores
   * the token. One state asks for the tokens of several providers in turn, under one id, so the id
   * alone says nothing: a token belongs to the provider that was on screen when it was typed.
   */
  const askedFor = $derived(
    JSON.stringify([
      view.state?.state ?? '',
      providerId ?? '',
      view.field('provider') ?? '',
      store?.id ?? '',
    ]),
  );

  /**
   * What is typed, until it is sent or the state asks for another provider's token: it starts
   * empty for each provider, so nothing typed for one is ever on the page, or sent, for another.
   * It is read as empty from the moment the state changes, before the page is drawn again.
   */
  let token = $derived.by(() => {
    void askedFor;
    return '';
  });

  /**
   * How often a token was sent to the provider on screen. Each send draws a new field: masked
   * again, whatever the reveal stood at, and empty, so a token is never kept on the page.
   */
  let sends = $derived.by(() => {
    void askedFor;
    return 0;
  });

  /** Whether a token was typed since the last send: a refusal belongs to the token that was sent. */
  let typedSinceSend = $derived.by(() => {
    void askedFor;
    return false;
  });

  /**
   * What the field asked its token for when something was last typed into it, or null while it is
   * empty. It is no state of the page: it is read at the moment the state names another provider.
   */
  let typedFor: string | null = null;

  /**
   * Whether the field takes nothing: the state named another provider while a token was being
   * typed, so the keys still on their way belong to the provider before. The field takes input
   * again once it is focused anew, which is the operator's own start for this provider.
   * The field itself is made anew with the provider (the key block below), which is the first guard:
   * keys on their way reach no field. This one holds where the field is given input all the same.
   */
  let held = $derived.by(() => {
    // The provider asked for is read first: it alone says when this is worked out again.
    const asked = askedFor;
    return typedFor !== null && typedFor !== asked;
  });

  const fieldId = uniqueId('provider-token');

  /** Whether the screen still stands: the focus that waits for the answer needs a field. */
  let mounted = true;
  onDestroy(() => {
    mounted = false;
  });

  /**
   * Notes what was typed, or drops it while the field is held.
   *
   * @param event the input of the field
   */
  function typed(event: Event & { currentTarget: HTMLInputElement }): void {
    if (held) {
      token = '';
      event.currentTarget.value = '';
      return;
    }
    typedFor = event.currentTarget.value === '' ? null : askedFor;
    typedSinceSend = true;
  }

  /** A focus the field is given ends the hold: what is typed from here on is this provider's. */
  function focused(): void {
    typedFor = null;
    held = false;
  }

  /** The refusal of the last send, said at the field until another token is typed. */
  const refusal = $derived(sends > 0 && !typedSinceSend ? (view.refusal ?? null) : null);

  const onMachine = isLoopbackSession();

  /** Every other act of the state, the way back apart: none of them is the filled one. */
  const others = $derived(view.links.filter((link) => link !== store && !isWayBackId(link.id)));

  /** The store the token goes to, where the state names it. */
  const storeName = $derived(view.field('store'));

  /**
   * @param link the link that stores the token
   * @returns the name of the text the link asks for, or `token` where it names none
   */
  function fieldOf(link: OfferedLink): string {
    const served = (view.state as { operator?: { links?: unknown } } | null)?.operator?.links;
    if (!Array.isArray(served)) return DEFAULT_FIELD;
    const entry = (served as Array<{ id?: unknown; params?: unknown }>).find(
      (candidate) => candidate?.id === link.id,
    );
    const params = entry?.params;
    if (typeof params !== 'object' || params === null) return DEFAULT_FIELD;
    const entries = Object.entries(params).filter(
      (entry): entry is [string, string] => typeof entry[1] === 'string',
    );
    for (const wanted of TOKEN_TYPES) {
      const found = entries.find(([, type]) => type.startsWith(wanted));
      if (found) return found[0];
    }
    return DEFAULT_FIELD;
  }

  /**
   * Sends the token as the body of the storing link, and forgets it: the field is drawn anew,
   * empty and masked. The next field takes the focus once the runtime answered, so between two
   * missing tokens the focus stands in the field of the second token, never on the page. Where the
   * person moved the focus meanwhile, it stays there.
   */
  function send(): void {
    const secret = token.trim();
    if (!store || secret === '' || view.busy || held) return;
    token = '';
    typedFor = null;
    sends += 1;
    typedSinceSend = false;
    // The act that was pressed gets its focus back when it ends, and is no place the person chose.
    const sentFrom = document.activeElement;
    const sent = view.onLink(store.id, { [fieldOf(store)]: secret });
    void Promise.resolve(sent).then(async () => {
      await tick();
      const active = document.activeElement;
      const moved = active !== null && active !== document.body && active !== sentFrom;
      if (!mounted || moved) return;
      const field = document.getElementById(fieldId);
      if (field instanceof HTMLElement) field.focus();
    });
  }
</script>

<div class="state-card" data-testid="provider-token">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>

  {#if !onMachine}
    <div class="provider-token__elsewhere" data-testid="provider-token-elsewhere">
      {#if providerId}
        <p>{$t('onboard.providers.credentials.lan')}</p>
        <CopyCommand command={`pm-operator credentials set ${providerId}`} />
      {:else}
        <p>{$t('onboard.providers.credentials.lan_no_command')}</p>
      {/if}
    </div>
    <WizardFooter class="state-card__actions">
      {#snippet back()}<ScreenBack {view} />{/snippet}
      <!-- Every act of the state but the one that needs the field, which is not here. -->
      {#each others as link (link.id)}
        <Button variant="secondary" loading={view.busy} onclick={() => view.onLink(link.id)}>
          {view.linkLabel(link.id)}
        </Button>
      {/each}
      <Button variant="secondary" loading={view.busy} onclick={() => view.onBack()}>
        {$t('onboard.link.check_again')}
      </Button>
    </WizardFooter>
  {:else if store}
    <!-- A new field for each provider and after each send: empty, and masked again. -->
    {#key `${askedFor} ${sends}`}
      <SecretField
        id={fieldId}
        bind:value={token}
        label={$t('common.field.token')}
        hint={storeName
          ? $t('onboard.providers.credentials.stored_note', { store: storeName })
          : $t('onboard.providers.credentials.stored_note_unnamed')}
        error={refusal}
        testid="provider-token-input"
        oninput={typed}
        onfocus={focused}
        onkeydown={(event) => {
          if (isConfirmingEnter(event)) {
            event.preventDefault();
            send();
          }
        }}
      />
    {/key}
    <WizardFooter class="state-card__actions">
      {#snippet back()}<ScreenBack {view} />{/snippet}
      {#each others as link (link.id)}
        <Button variant="secondary" loading={view.busy} onclick={() => view.onLink(link.id)}>
          {view.linkLabel(link.id)}
        </Button>
      {/each}
      <Button
        variant="primary"
        disabled={token.trim() === ''}
        disabledReason={$t('onboard.providers.credentials.empty')}
        loading={view.busy}
        onclick={send}
        data-testid="provider-token-store"
      >
        {$t('onboard.providers.credentials.action')}
      </Button>
    </WizardFooter>
  {:else}
    <!-- No act is marked as the one that stores the token: the field would lead nowhere. -->
    <p class="state-card__next">{$t('onboard.state.no_links')}</p>
    <WizardFooter class="state-card__actions">
      {#snippet back()}<ScreenBack {view} />{/snippet}
      {#each others as link (link.id)}
        <Button variant="secondary" loading={view.busy} onclick={() => view.onLink(link.id)}>
          {view.linkLabel(link.id)}
        </Button>
      {/each}
    </WizardFooter>
  {/if}
</div>

<style>
  .provider-token__elsewhere {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    align-items: flex-start;
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }
</style>
