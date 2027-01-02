import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import LanListenerModal from './LanListenerModal.svelte';
import { apiClient, type ConnectionStatus } from '../api/client';
import { ClientError } from '../api/errors';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

const openStatus: ConnectionStatus = {
  loopback_open: true,
  lan_enabled: true,
  lan_url: 'https://mbp-oliver.local:7421',
  lan_fingerprint: '4F:1A:9C',
  paired_devices_count: 0,
  onboarded: true,
};

describe('LanListenerModal', () => {
  /** Sends an event of the runtime to the open dialogue, as the stream does. */
  let deliver: (event: string, data: unknown) => void = () => {};

  beforeEach(() => {
    vi.restoreAllMocks();
    deliver = () => {};
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((onEvent) => {
      deliver = onEvent;
      return () => {};
    });
  });

  it('shows the certificate fingerprint while the network listener is open', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue(openStatus);

    render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });

    await waitFor(() => expect(screen.getByTestId('lan-fingerprint')).toBeInTheDocument());
    expect(screen.getByTestId('lan-fingerprint')).toHaveTextContent('4F:1A:9C');
    expect(screen.getByTestId('lan-listener-state')).toHaveTextContent('Network listener: on');
    expect(screen.getByTestId('lan-turn-off-button')).toHaveTextContent(
      'Turn the network listener off',
    );
  });

  it('shows the addresses its opening act promises (WR2-046)', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      ...openStatus,
      loopback_url: 'http://127.0.0.1:7420',
    });

    render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });

    const addresses = await screen.findByTestId('lan-addresses');
    expect(addresses).toHaveTextContent('Address on this machine');
    expect(addresses).toHaveTextContent('http://127.0.0.1:7420');
    expect(addresses).toHaveTextContent('Address on the network');
    expect(addresses).toHaveTextContent('https://mbp-oliver.local:7421');
  });

  it('turns the network listener off and notifies the parent', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus')
      .mockResolvedValueOnce(openStatus)
      .mockResolvedValue({ ...openStatus, lan_enabled: false });
    const turnOff = vi.spyOn(apiClient, 'turnOffLanListener').mockResolvedValue(undefined);
    const onChanged = vi.fn();

    render(LanListenerModal, { props: { onClose: () => {}, onChanged } });

    await waitFor(() => expect(screen.getByTestId('lan-turn-off-button')).toBeInTheDocument());
    await fireEvent.click(screen.getByTestId('lan-turn-off-button'));

    await waitFor(() => expect(turnOff).toHaveBeenCalled());
    await waitFor(() => expect(onChanged).toHaveBeenCalled());
    expect(screen.getByTestId('lan-listener-notice')).toHaveTextContent(
      'The network listener is off',
    );
  });

  it('is the design dialog and closes on Escape as its ghost act does', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue(openStatus);
    const onClose = vi.fn();

    render(LanListenerModal, { props: { onClose, onChanged: () => {} } });

    const dialog = await screen.findByRole('dialog', { name: 'Network listener' });

    expect(dialog).toBeInTheDocument();
    const keep = within(dialog).getByTestId('lan-keep-button');
    expect(keep.className).toContain('btn--ghost');

    await fireEvent.keyDown(window, { key: 'Escape' });

    expect(onClose).toHaveBeenCalledOnce();
  });

  it('offers no turn-off action while the network listener is closed', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      ...openStatus,
      lan_enabled: false,
      lan_fingerprint: undefined,
    });

    render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });

    await waitFor(() =>
      expect(screen.getByTestId('lan-listener-state')).toHaveTextContent('Network listener: off'),
    );
    expect(screen.queryByTestId('lan-turn-off-button')).not.toBeInTheDocument();
  });

  it('draws the turn-off act as a secondary button (WC-146) and asks for confirmation in a non-loopback session', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue(openStatus);
    const turnOffSpy = vi.spyOn(apiClient, 'turnOffLanListener').mockResolvedValue(undefined);

    const originalLocation = window.location;
    Object.defineProperty(window, 'location', {
      writable: true,
      value: { ...originalLocation, hostname: 'mbp-oliver.local' },
    });

    try {
      render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });

      const turnOffBtn = await screen.findByTestId('lan-turn-off-button');
      // Nothing is lost by turning the listener off: a filled danger control belongs to the
      // confirming button of a ConfirmDialog only.
      expect(turnOffBtn.className).toContain('btn--secondary');
      expect(turnOffBtn.className).not.toContain('btn--danger');

      await fireEvent.click(turnOffBtn);
      expect(turnOffSpy).not.toHaveBeenCalled();

      const confirmDialog = screen.getByRole('dialog', {
        name: 'Turn the network listener off from this browser?',
      });
      expect(confirmDialog).toBeInTheDocument();
      expect(confirmDialog).toHaveTextContent(
        'This browser is on the network: it loses its access',
      );

      const confirmBtn = within(confirmDialog).getByRole('button', {
        name: 'Turn the network listener off',
      });
      await fireEvent.click(confirmBtn);

      expect(turnOffSpy).toHaveBeenCalledOnce();
    } finally {
      Object.defineProperty(window, 'location', {
        writable: true,
        value: originalLocation,
      });
    }
  });

  it.each([
    ['en', 'Keep it on'],
    ['de', 'Lass ihn an'],
  ] as const)(
    'offers to keep the listener on in the words of its own question (%s)',
    async (language, words) => {
      vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue(openStatus);
      const originalLocation = window.location;
      Object.defineProperty(window, 'location', {
        writable: true,
        value: { ...originalLocation, hostname: 'mbp-oliver.local' },
      });
      currentLocale.set(language);
      messagesStore.set(loadMessages(language));
      try {
        render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });
        await fireEvent.click(await screen.findByTestId('lan-turn-off-button'));

        const question = await screen.findByTestId('confirm-dialog');

        expect(within(question).getByTestId('confirm-dialog-cancel')).toHaveTextContent(words);
      } finally {
        Object.defineProperty(window, 'location', { writable: true, value: originalLocation });
        currentLocale.set('en');
        messagesStore.set(loadMessages('en'));
      }
    },
  );

  describe('a state that is not read (WC-022)', () => {
    it('says unknown, never off, while the state is being read', async () => {
      let answer: (status: ConnectionStatus) => void = () => {};
      vi.spyOn(apiClient, 'getConnectionStatus').mockReturnValue(
        new Promise<ConnectionStatus>((resolve) => {
          answer = resolve;
        }),
      );

      render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });

      const state = screen.getByTestId('lan-listener-state');
      expect(state).toHaveTextContent('Network listener: unknown');
      expect(state).not.toHaveTextContent('off');
      expect(screen.queryByTestId('lan-turn-off-button')).not.toBeInTheDocument();

      answer(openStatus);
      await waitFor(() => expect(state).toHaveTextContent('Network listener: on'));
    });

    it('says unknown with the error and a way to read again when the read fails', async () => {
      const read = vi
        .spyOn(apiClient, 'getConnectionStatus')
        .mockRejectedValueOnce(new ClientError('timeout'))
        .mockResolvedValue(openStatus);

      render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });

      const failed = await screen.findByTestId('lan-read-failed');
      const state = screen.getByTestId('lan-listener-state');
      expect(state).toHaveTextContent('Network listener: unknown');
      expect(screen.queryByTestId('lan-turn-off-button')).not.toBeInTheDocument();
      // An unknown state is not one to keep on: the leaving act says Close.
      expect(screen.getByTestId('lan-keep-button')).toHaveTextContent('Close');

      await fireEvent.click(within(failed).getByRole('button', { name: 'Try again' }));

      await waitFor(() => expect(state).toHaveTextContent('Network listener: on'));
      expect(read).toHaveBeenCalledTimes(2);
      expect(screen.queryByTestId('lan-read-failed')).not.toBeInTheDocument();
    });
  });

  it('drops the word that the listener is off once it is on again elsewhere (PLAN-UI3-40)', async () => {
    const off = {
      ...openStatus,
      lan_enabled: false,
      lan_url: undefined,
      lan_fingerprint: undefined,
    };
    vi.spyOn(apiClient, 'getConnectionStatus')
      .mockResolvedValueOnce(openStatus)
      .mockResolvedValueOnce(off)
      .mockResolvedValue(openStatus);
    vi.spyOn(apiClient, 'turnOffLanListener').mockResolvedValue(undefined);
    render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });
    await fireEvent.click(await screen.findByTestId('lan-turn-off-button'));
    const notice = screen.getByTestId('lan-listener-notice');
    await waitFor(() => expect(notice).toHaveTextContent('The network listener is off'));
    await waitFor(() =>
      expect(screen.getByTestId('lan-listener-state')).toHaveTextContent('Network listener: off'),
    );

    deliver('listener.changed', { listener: 'lan', state: 'open', port: 7421 });

    await waitFor(() =>
      expect(screen.getByTestId('lan-listener-state')).toHaveTextContent('Network listener: on'),
    );
    expect(notice).not.toHaveTextContent('The network listener is off');
  });

  it('drops the word that the listener is off also where a read failed before it was on again (PLAN-UI3-40)', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus')
      .mockResolvedValueOnce(openStatus)
      .mockResolvedValueOnce({ ...openStatus, lan_enabled: false })
      .mockRejectedValueOnce(new ClientError('timeout'))
      .mockResolvedValue(openStatus);
    vi.spyOn(apiClient, 'turnOffLanListener').mockResolvedValue(undefined);
    render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });
    await fireEvent.click(await screen.findByTestId('lan-turn-off-button'));
    const notice = screen.getByTestId('lan-listener-notice');
    await waitFor(() => expect(notice).toHaveTextContent('The network listener is off'));
    await waitFor(() =>
      expect(screen.getByTestId('lan-listener-state')).toHaveTextContent('Network listener: off'),
    );
    deliver('listener.changed', { listener: 'lan', state: 'open', port: 7421 });
    await screen.findByTestId('lan-read-failed');

    deliver('listener.changed', { listener: 'lan', state: 'open', port: 7421 });

    await waitFor(() =>
      expect(screen.getByTestId('lan-listener-state')).toHaveTextContent('Network listener: on'),
    );
    expect(notice).not.toHaveTextContent('The network listener is off');
  });

  it('drops the word that the listener is off also where the read right after the act failed (PLAN-UI3-40)', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus')
      .mockResolvedValueOnce(openStatus)
      .mockRejectedValueOnce(new ClientError('timeout'))
      .mockResolvedValue(openStatus);
    vi.spyOn(apiClient, 'turnOffLanListener').mockResolvedValue(undefined);
    render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });
    await fireEvent.click(await screen.findByTestId('lan-turn-off-button'));
    await screen.findByTestId('lan-read-failed');
    const notice = screen.getByTestId('lan-listener-notice');
    expect(notice).toHaveTextContent('The network listener is off');

    deliver('listener.changed', { listener: 'lan', state: 'open', port: 7421 });

    await waitFor(() =>
      expect(screen.getByTestId('lan-listener-state')).toHaveTextContent('Network listener: on'),
    );
    expect(notice).not.toHaveTextContent('The network listener is off');
  });

  it('drops the word that the listener is off also where the read right after the act finds it on again (PLAN-UI3-40)', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue(openStatus);
    vi.spyOn(apiClient, 'turnOffLanListener').mockResolvedValue(undefined);
    const onChanged = vi.fn();
    render(LanListenerModal, { props: { onClose: () => {}, onChanged } });

    await fireEvent.click(await screen.findByTestId('lan-turn-off-button'));

    await waitFor(() => expect(onChanged).toHaveBeenCalled());
    expect(screen.getByTestId('lan-listener-state')).toHaveTextContent('Network listener: on');
    expect(screen.getByTestId('lan-listener-notice')).not.toHaveTextContent(
      'The network listener is off',
    );
  });

  it('drops the word that turning off failed once the listener is off elsewhere (PLAN-UI3-40)', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus')
      .mockResolvedValueOnce(openStatus)
      .mockResolvedValue({ ...openStatus, lan_enabled: false });
    vi.spyOn(apiClient, 'turnOffLanListener').mockRejectedValue(new ClientError('timeout'));
    render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });
    await fireEvent.click(await screen.findByTestId('lan-turn-off-button'));
    await screen.findByRole('alert');

    deliver('listener.changed', { listener: 'lan', state: 'closed', port: 7421 });

    await waitFor(() =>
      expect(screen.getByTestId('lan-listener-state')).toHaveTextContent('Network listener: off'),
    );
    expect(screen.queryByRole('alert')).toBeNull();
  });

  it('says no failure where the answer of the act was lost and a read found the listener off already', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus')
      .mockResolvedValueOnce(openStatus)
      .mockResolvedValue({ ...openStatus, lan_enabled: false });
    let lose: (reason: unknown) => void = () => {};
    vi.spyOn(apiClient, 'turnOffLanListener').mockReturnValue(
      new Promise((_resolve, reject) => {
        lose = reject;
      }),
    );
    render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });
    await fireEvent.click(await screen.findByTestId('lan-turn-off-button'));
    deliver('listener.changed', { listener: 'lan', state: 'closed', port: 7421 });
    await waitFor(() =>
      expect(screen.getByTestId('lan-listener-state')).toHaveTextContent('Network listener: off'),
    );

    lose(new ClientError('timeout'));

    await waitFor(() =>
      expect(screen.getByTestId('lan-listener-notice')).toHaveTextContent(
        'The network listener is off',
      ),
    );
    expect(screen.queryByRole('alert')).toBeNull();
  });

  it('reads its state again and follows its addresses and act when the listener changes elsewhere', async () => {
    const read = vi
      .spyOn(apiClient, 'getConnectionStatus')
      .mockResolvedValueOnce(openStatus)
      .mockResolvedValue({
        ...openStatus,
        lan_enabled: false,
        lan_url: undefined,
        lan_fingerprint: undefined,
      });

    render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });
    await screen.findByTestId('lan-turn-off-button');
    expect(screen.getByTestId('lan-addresses')).toBeInTheDocument();

    // Another listener's event changes nothing here.
    deliver('listener.changed', { listener: 'loopback', state: 'closed', port: 7421 });
    expect(read).toHaveBeenCalledTimes(1);

    deliver('listener.changed', { listener: 'lan', state: 'closed', port: 7420 });

    await waitFor(() => expect(read).toHaveBeenCalledTimes(2));
    await waitFor(() =>
      expect(screen.getByTestId('lan-listener-state')).toHaveTextContent('Network listener: off'),
    );
    expect(screen.queryByTestId('lan-turn-off-button')).not.toBeInTheDocument();
    expect(screen.queryByTestId('lan-addresses')).not.toBeInTheDocument();
  });

  it('says the sentence of the error, not the act’s own words, when turning off fails (WC-147)', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue(openStatus);
    vi.spyOn(apiClient, 'turnOffLanListener').mockRejectedValue(new ClientError('timeout'));

    render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });
    await fireEvent.click(await screen.findByTestId('lan-turn-off-button'));

    const alert = await screen.findByRole('alert');
    expect(alert).not.toHaveTextContent('Turn the network listener off');
    expect(alert).not.toHaveTextContent('The network listener could not be turned off.');
    expect(alert.textContent?.trim().length).toBeGreaterThan(0);
  });

  it('says its own failure text when the failure carries no code the catalogue knows (WC-147)', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue(openStatus);
    vi.spyOn(apiClient, 'turnOffLanListener').mockRejectedValue(new Error('boom'));

    render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });
    await fireEvent.click(await screen.findByTestId('lan-turn-off-button'));

    const alert = await screen.findByRole('alert');
    expect(alert).not.toHaveTextContent('boom');
    expect(alert.textContent?.trim().length).toBeGreaterThan(0);
  });

  it('announces that the listener is off through a region that already stands (WC-157)', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus')
      .mockResolvedValueOnce(openStatus)
      .mockResolvedValue({ ...openStatus, lan_enabled: false });
    vi.spyOn(apiClient, 'turnOffLanListener').mockResolvedValue(undefined);

    render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });
    const button = await screen.findByTestId('lan-turn-off-button');
    const status = within(screen.getByTestId('lan-listener-notice')).getByRole('status');
    expect(status).toHaveTextContent('');

    await fireEvent.click(button);

    await waitFor(() => expect(status).toHaveTextContent('The network listener is off'));
  });

  describe('the act while it runs and after it (review R9, R13)', () => {
    it('turns the listener off once while its request is open, and shows that it runs', async () => {
      vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue(openStatus);
      let finish: () => void = () => {};
      const turnOff = vi.spyOn(apiClient, 'turnOffLanListener').mockReturnValue(
        new Promise<void>((resolve) => {
          finish = resolve;
        }),
      );
      render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });
      const button = await screen.findByTestId('lan-turn-off-button');

      await fireEvent.click(button);
      await waitFor(() => expect(button).toHaveAttribute('aria-busy', 'true'));
      await fireEvent.click(button);
      finish();

      await waitFor(() =>
        expect(screen.getByTestId('lan-listener-notice')).toHaveTextContent(
          'The network listener is off',
        ),
      );
      expect(turnOff).toHaveBeenCalledOnce();
    });

    it('keeps the focus in the dialogue once the act that held it is gone (the box takes it)', async () => {
      vi.spyOn(apiClient, 'getConnectionStatus')
        .mockResolvedValueOnce(openStatus)
        .mockResolvedValue({ ...openStatus, lan_enabled: false });
      vi.spyOn(apiClient, 'turnOffLanListener').mockResolvedValue(undefined);
      render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });
      const button = await screen.findByTestId('lan-turn-off-button');
      button.focus();

      await fireEvent.click(button);

      await waitFor(() => expect(screen.queryByTestId('lan-turn-off-button')).toBeNull());
      await waitFor(() => expect(screen.getByRole('dialog')).toHaveFocus());
    });

    it('keeps Try again in the dialogue, running, while the state is read again', async () => {
      let answer: (status: ConnectionStatus) => void = () => {};
      vi.spyOn(apiClient, 'getConnectionStatus')
        .mockRejectedValueOnce(new ClientError('timeout'))
        .mockReturnValue(
          new Promise<ConnectionStatus>((resolve) => {
            answer = resolve;
          }),
        );
      render(LanListenerModal, { props: { onClose: () => {}, onChanged: () => {} } });
      const failed = await screen.findByTestId('lan-read-failed');
      const retry = within(failed).getByRole('button', { name: 'Try again' });
      retry.focus();

      await fireEvent.click(retry);

      await waitFor(() => expect(retry).toHaveAttribute('aria-busy', 'true'));
      expect(retry).toBeInTheDocument();
      answer(openStatus);
      // The act leaves with the error; the dialogue's box takes the focus it held.
      await waitFor(() => expect(screen.queryByTestId('lan-read-failed')).toBeNull());
      await waitFor(() => expect(screen.getByRole('dialog')).toHaveFocus());
    });
  });
});
