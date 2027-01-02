<script lang="ts">
  import { onMount } from 'svelte';
  import { t } from '../i18n';
  import Button from './Button.svelte';
  import Dialog from './Dialog.svelte';
  import ConfirmDialog from './ConfirmDialog.svelte';
  import ErrorState from './ErrorState.svelte';
  import FormStatus from './FormStatus.svelte';
  import { actFailureText, errorCodeOf } from '../api/errors';
  import { isLoopbackSession } from '../utils/loopback';
  import { apiClient, type ConnectionStatus } from '../api/client';

  /**
   * The network listener of this machine (`paired-devices.adoc`, Turning the Network Listener Off):
   * its state, the addresses the machine is reached at, the certificate fingerprint to compare with
   * the terminal's, and the two answers. It is the design `Dialog`: _Keep it on_ is the ghost act
   * that leaves without acting, _Turn the network listener off_ the secondary one. Turning it off
   * loses nothing — the entry turns the listener on again — so the act is no `ConfirmDialog` and
   * carries no danger colour. The listener has one name and its act one label, the ones of the
   * devices list (`devices.list.listener`, `devices.act.listener_off`).
   *
   * A state that is not read yet, or could not be read, is said as unknown and offers no act: an
   * unknown state is never drawn as on or off. A failed read shows its error with the act that
   * reads again.
   */
  export let onClose: () => void = () => {};
  export let onChanged: () => void = () => {};

  /** The state as last read, or null while it is unknown. */
  let status: ConnectionStatus | null = null;
  /** The code of a failed read, or null while the last read answered or one is under way. */
  let readError: string | null = null;
  /** How many reads ran, so a failed retry is announced. */
  let readAttempts = 0;
  let notice = '';
  let error = '';
  let isMounted = true;
  let confirmingTurnOff = false;
  /** Whether the state is being read: a failed read keeps its act, running, meanwhile. */
  let reading = false;
  /** Whether the listener is being turned off: the act runs once, and its button shows it. */
  let turningOff = false;
  /** The number of the newest read: an older answer never replaces the state read later. */
  let loadSequence = 0;
  let unsubscribeEvents: (() => void) | null = null;

  onMount(() => {
    isMounted = true;
    unsubscribeEvents = apiClient.subscribeEvents((event, data) => {
      const payload = data as { listener?: unknown; state?: unknown } | null;
      // The listener changed elsewhere: its addresses and its act are read again.
      if (event !== 'listener.changed' || payload?.listener !== 'lan') return;
      if (typeof payload?.state !== 'string') return;
      void load();
    });
    void load();
    return () => {
      isMounted = false;
      if (unsubscribeEvents) {
        unsubscribeEvents();
        unsubscribeEvents = null;
      }
    };
  });

  /** Whether the listener was on at the last read that answered or act that turned it off. */
  let lastEnabled: boolean | null = null;

  async function load(): Promise<void> {
    const sequence = ++loadSequence;
    readAttempts += 1;
    reading = true;
    try {
      const next = await apiClient.getConnectionStatus();
      if (!isMounted || sequence !== loadSequence) return;
      // What an act said goes once the listener was changed elsewhere since: that it is off when it
      // is on again, and that turning it off failed when it is off.
      if (lastEnabled === false && next.lan_enabled) notice = '';
      if (lastEnabled && !next.lan_enabled) error = '';
      lastEnabled = next.lan_enabled;
      status = next;
      // The error and its act leave only now, with the answer.
      readError = null;
    } catch (err: unknown) {
      if (isMounted && sequence === loadSequence) {
        status = null;
        readError = errorCodeOf(err);
      }
    } finally {
      if (sequence === loadSequence) reading = false;
    }
  }

  async function turnOff(): Promise<void> {
    // The act runs once, whether the button or the confirmation started it.
    if (turningOff) return;
    turningOff = true;
    error = '';
    try {
      await apiClient.turnOffLanListener();
      notice = $t('devices.listener_off.done');
      // The act itself says how the listener stands, before any read: one that finds it on again
      // takes the word back.
      lastEnabled = false;
      await load();
      onChanged();
    } catch (err: unknown) {
      if (lastEnabled === false) {
        // Only the answer was lost: a read found the listener off meanwhile.
        notice = $t('devices.listener_off.done');
      } else {
        error = actFailureText(err, $t('web.settings.devices.listener_off_failed'));
      }
    } finally {
      turningOff = false;
    }
  }

  function handleTurnOff(): void {
    if (isLoopbackSession()) {
      void turnOff();
    } else {
      confirmingTurnOff = true;
    }
  }
</script>

<Dialog open={true} title={$t('entry.lan.title')} {onClose} testid="lan-listener-modal">
  <p class="modal-state" data-testid="lan-listener-state">
    {status === null
      ? $t('devices.list.listener_unknown')
      : $t('devices.list.listener', { state: status.lan_enabled ? 'on' : 'off' })}
  </p>

  {#if readError !== null}
    <div data-testid="lan-read-failed">
      <ErrorState
        code={readError}
        actionLabel={$t('common.action.retry')}
        onAct={() => void load()}
        busy={reading}
        titleLevel={3}
        announce={readAttempts > 1}
      />
    </div>
  {/if}

  {#if status?.loopback_url || (status?.lan_enabled && status.lan_url)}
    <dl class="addresses" data-testid="lan-addresses">
      {#if status.loopback_url}
        <div class="addresses__row">
          <dt>{$t('entry.lan.address_loopback')}</dt>
          <dd><code>{status.loopback_url}</code></dd>
        </div>
      {/if}
      {#if status.lan_enabled && status.lan_url}
        <div class="addresses__row">
          <dt>{$t('entry.lan.address_network')}</dt>
          <dd><code>{status.lan_url}</code></dd>
        </div>
      {/if}
    </dl>
  {/if}

  {#if status?.lan_enabled && status.lan_fingerprint}
    <div class="fingerprint" data-testid="lan-fingerprint">
      <span class="fingerprint__label">{$t('entry.lan.fingerprint')}</span>
      <code class="fingerprint__value">{status.lan_fingerprint}</code>
      <span class="fingerprint__hint">{$t('entry.lan.fingerprint_hint')}</span>
    </div>
  {/if}

  <!-- The result is a status message in a region that stands before it arrives (FormStatus). -->
  <div class="notice" class:notice--empty={!notice} data-testid="lan-listener-notice">
    <FormStatus message={notice} tone="success" />
  </div>
  {#if error}
    <p class="error-text" role="alert">{error}</p>
  {/if}

  <svelte:fragment slot="footer">
    <Button variant="ghost" data-testid="lan-keep-button" on:click={onClose}>
      {status?.lan_enabled ? $t('entry.lan.keep') : $t('common.action.close')}
    </Button>
    {#if status?.lan_enabled}
      <Button
        variant="secondary"
        loading={turningOff}
        data-testid="lan-turn-off-button"
        on:click={handleTurnOff}
      >
        {$t('devices.act.listener_off')}
      </Button>
    {/if}
  </svelte:fragment>
</Dialog>

<ConfirmDialog
  open={confirmingTurnOff}
  title={$t('devices.listener_off.confirm_title')}
  consequences={[$t('devices.listener_off.confirm_explain')]}
  actionLabel={$t('devices.act.listener_off')}
  cancelLabel={$t('entry.lan.keep')}
  onConfirm={() => {
    confirmingTurnOff = false;
    void turnOff();
  }}
  onClose={() => {
    confirmingTurnOff = false;
  }}
/>

<style>
  .modal-state {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
    margin: 0;
  }

  /* An empty region takes no room: it stands in the dialog so that its message is announced. */
  .notice--empty :global(.form-status) {
    min-block-size: 0;
  }

  .addresses {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    margin: 0;
  }

  .addresses__row {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .addresses__row dt {
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
  }

  .addresses__row dd {
    margin: 0;
    font-family: var(--font-mono);
    font-size: var(--text-sm);
    color: var(--color-text-primary);
    overflow-wrap: anywhere;
  }

  .fingerprint {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    padding: var(--space-3) var(--space-4);
    background-color: var(--color-bg-subtle);
    border-radius: var(--radius-md);
  }

  .fingerprint__label {
    font-size: var(--text-xs);
    font-weight: 600;
    color: var(--color-text-secondary);
  }

  .fingerprint__value {
    font-family: var(--font-mono);
    font-size: var(--text-sm);
    color: var(--color-text-primary);
    overflow-wrap: anywhere;
  }

  .fingerprint__hint {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .error-text {
    font-size: var(--text-sm);
    color: var(--color-danger);
    margin: 0;
  }
</style>
