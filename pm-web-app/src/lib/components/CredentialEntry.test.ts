import { describe, it, expect, vi, beforeEach } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent, waitFor } from '@testing-library/svelte';
import CredentialEntry from './CredentialEntry.svelte';
import { apiClient } from '../api/client';
import { ruleOf, stylesheetOf } from '../test/stylesheet';

describe('CredentialEntry', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('draws the focus ring on keyboard focus only, never on load', () => {
    const style = stylesheetOf(path.resolve(__dirname, 'CredentialEntry.svelte'));
    expect(ruleOf(style, '.credential-entry__input:focus-visible')).toContain(
      'box-shadow: var(--focus-ring)',
    );
    expect(style).not.toMatch(/\.credential-entry__input:focus\s*\{[^}]*--focus-ring/);
  });

  it('opens with the focus in its token field', async () => {
    vi.spyOn(apiClient, 'setCredential').mockResolvedValue(undefined);

    render(CredentialEntry, { props: { credentialKey: 'github', label: 'GitHub' } });

    await waitFor(() =>
      expect(screen.getByTestId('credential-secret-input')).toHaveFocus(),
    );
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
});
