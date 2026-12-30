import { describe, it, expect, vi, beforeEach } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import CredentialEntry from './CredentialEntry.svelte';
import { apiClient } from '../api/client';
import { ruleOf, stylesheetOf } from '../test/stylesheet';

describe('CredentialEntry', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  // Reads the style source only: jsdom computes no `:focus-visible`. That the field the page focuses
  // on load draws its ring is measured in the browser (pm-web-e2e, entry.spec.js).
  it('declares the ring on :focus-visible and no rule that takes it away (WC-145, style source)', () => {
    const style = stylesheetOf(path.resolve(__dirname, 'CredentialEntry.svelte'));
    expect(ruleOf(style, '.credential-entry__input:focus-visible')).toContain(
      'box-shadow: var(--focus-ring)',
    );
    expect(style).not.toMatch(/\.credential-entry__input:focus\s*\{[^}]*--focus-ring/);
    expect(style).not.toMatch(/box-shadow:\s*none/);
    expect(style).not.toContain('data-focus-quiet');
  });

  it('gives the field the focus on load without a mark that hides its ring (WC-145)', async () => {
    render(CredentialEntry, { props: { credentialKey: 'github', label: 'GitHub' } });
    const input = screen.getByTestId('credential-secret-input');
    await waitFor(() => expect(input).toHaveFocus());

    expect(input).not.toHaveAttribute('data-focus-quiet');
  });

  it('says that the secret is stored as a status in a region the page already holds (WC-145)', async () => {
    vi.spyOn(apiClient, 'setCredential').mockResolvedValue(undefined);
    render(CredentialEntry, { props: { credentialKey: 'github', label: 'GitHub' } });

    const notice = screen.getByTestId('credential-notice');
    const status = within(notice).getByRole('status');
    expect(status).toHaveTextContent('');

    await fireEvent.input(screen.getByTestId('credential-secret-input'), {
      target: { value: 'ghp_secret' },
    });
    await fireEvent.click(screen.getByRole('button', { name: /store the secret/i }));

    await waitFor(() => expect(status).toHaveTextContent('Stored on this machine.'));
    // The same node: the message is an update of the region, not a node that arrives with its text.
    expect(within(screen.getByTestId('credential-notice')).getByRole('status')).toBe(status);
    expect(status.className).toContain('form-status--success');
    const style = stylesheetOf(path.resolve(__dirname, 'CredentialEntry.svelte'));
    expect(style).not.toContain('--color-brand');
  });

  it('opens with the focus in its token field', async () => {
    vi.spyOn(apiClient, 'setCredential').mockResolvedValue(undefined);

    render(CredentialEntry, { props: { credentialKey: 'github', label: 'GitHub' } });

    await waitFor(() => expect(screen.getByTestId('credential-secret-input')).toHaveFocus());
  });

  it('stores a secret on the loopback connection', async () => {
    const setSpy = vi.spyOn(apiClient, 'setCredential').mockResolvedValue(undefined);

    render(CredentialEntry, { props: { credentialKey: 'github', label: 'GitHub' } });

    await fireEvent.input(screen.getByTestId('credential-secret-input'), {
      target: { value: 'ghp_secret' },
    });
    await fireEvent.click(screen.getByRole('button', { name: /store the secret/i }));

    await waitFor(() => expect(setSpy).toHaveBeenCalledWith('github', 'ghp_secret'));
    expect(screen.getByTestId('credential-notice')).toHaveTextContent('Stored on this machine.');
  });

  it('names the terminal command when the endpoint refuses with loopback_only', async () => {
    vi.spyOn(apiClient, 'setCredential').mockRejectedValue(new Error('loopback_only'));

    render(CredentialEntry, { props: { credentialKey: 'github', label: 'GitHub' } });

    await fireEvent.input(screen.getByTestId('credential-secret-input'), {
      target: { value: 'x' },
    });
    await fireEvent.click(screen.getByRole('button', { name: /store the secret/i }));

    await waitFor(() =>
      expect(screen.getByTestId('credential-error')).toHaveTextContent(
        'pm-operator credentials set github',
      ),
    );
  });

  it('says that the secret was not stored, not the label of the act, for a failure without a known code (review R18)', async () => {
    vi.spyOn(apiClient, 'setCredential').mockRejectedValue(new Error('boom'));
    render(CredentialEntry, { props: { credentialKey: 'github', label: 'GitHub' } });
    await fireEvent.input(screen.getByTestId('credential-secret-input'), {
      target: { value: 'ghp_secret' },
    });

    await fireEvent.click(screen.getByRole('button', { name: /store the secret/i }));

    const error = await screen.findByTestId('credential-error');
    expect(error).toHaveTextContent('The secret was not stored.');
    expect(error).not.toHaveTextContent('Store the secret');
  });
  describe('a typed secret is no value to keep (PLAN-UI3-27)', () => {
    it('empties the field when the store is refused, and says so', async () => {
      vi.spyOn(apiClient, 'setCredential').mockRejectedValue(new Error('boom'));
      render(CredentialEntry, { props: { credentialKey: 'github', label: 'GitHub' } });
      const input = screen.getByTestId('credential-secret-input');
      await fireEvent.input(input, { target: { value: 'ghp_refused' } });

      await fireEvent.click(screen.getByRole('button', { name: 'Store the secret' }));

      expect(await screen.findByTestId('credential-error')).toHaveTextContent(
        'The secret was not stored.',
      );
      expect(input).toHaveValue('');
      expect(document.body.textContent).not.toContain('ghp_refused');
    });

    it('says why the act cannot be taken while nothing is typed', async () => {
      const store = vi.spyOn(apiClient, 'setCredential').mockResolvedValue(undefined);
      render(CredentialEntry, { props: { credentialKey: 'github', label: 'GitHub' } });
      const act = screen.getByRole('button', { name: 'Store the secret' });

      await fireEvent.click(act);

      expect(act).toHaveAttribute('aria-disabled', 'true');
      expect(act).toHaveAccessibleDescription('Enter the secret first.');
      expect(store).not.toHaveBeenCalled();
    });

    it('drops what was typed when the entry is given another key, and stores nothing of it', async () => {
      const store = vi.spyOn(apiClient, 'setCredential').mockResolvedValue(undefined);
      const { rerender } = render(CredentialEntry, {
        props: { credentialKey: 'github', label: 'GitHub' },
      });
      await fireEvent.input(screen.getByTestId('credential-secret-input'), {
        target: { value: 'ghp_typed' },
      });

      await rerender({ credentialKey: 'sonar', label: 'SonarCloud' });

      const input = screen.getByTestId('credential-secret-input');
      expect(input).toHaveValue('');
      await fireEvent.input(input, { target: { value: 'squ_now' } });
      await fireEvent.click(screen.getByRole('button', { name: 'Store the secret' }));
      await waitFor(() => expect(store).toHaveBeenCalledWith('sonar', 'squ_now'));
      expect(store).toHaveBeenCalledTimes(1);
    });

    it('reports the key the secret was stored under, not the one the entry shows by then', async () => {
      let stored: () => void = () => {};
      vi.spyOn(apiClient, 'setCredential').mockReturnValue(
        new Promise<void>((resolve) => (stored = resolve)),
      );
      const saved = vi.fn();
      const { rerender } = render(CredentialEntry, {
        // A component that dispatches takes its listeners as it does from a parent's `on:saved`.
        props: {
          credentialKey: 'github',
          label: 'GitHub',
          $$events: { saved: (event: CustomEvent<{ key: string }>) => saved(event.detail.key) },
        },
      } as never);
      await fireEvent.input(screen.getByTestId('credential-secret-input'), {
        target: { value: 'ghp_typed' },
      });
      await fireEvent.click(screen.getByRole('button', { name: 'Store the secret' }));

      await rerender({ credentialKey: 'sonar', label: 'SonarCloud' });
      stored();

      await waitFor(() => expect(saved).toHaveBeenCalledWith('github'));
      // The other key's entry does not say that anything of its own was stored.
      expect(screen.getByTestId('credential-notice')).toHaveTextContent('');
    });

    it('leaves with what was typed, without a question, and keeps it nowhere', async () => {
      const store = vi.spyOn(apiClient, 'setCredential').mockResolvedValue(undefined);
      const asked = vi.fn();
      window.addEventListener('beforeunload', asked);
      const { unmount } = render(CredentialEntry, {
        props: { credentialKey: 'github', label: 'GitHub' },
      });
      await fireEvent.input(screen.getByTestId('credential-secret-input'), {
        target: { value: 'ghp_typed' },
      });

      const leave = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(leave);
      unmount();
      window.removeEventListener('beforeunload', asked);

      expect(leave.defaultPrevented).toBe(false);
      expect(screen.queryByRole('dialog')).toBeNull();
      expect(store).not.toHaveBeenCalled();
      expect(JSON.stringify({ ...localStorage })).not.toContain('ghp_typed');
      expect(JSON.stringify({ ...sessionStorage })).not.toContain('ghp_typed');
      expect(document.body.innerHTML).not.toContain('ghp_typed');
    });
  });
});
