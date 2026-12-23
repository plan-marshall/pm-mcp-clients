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

  // Reads the style source only: jsdom computes no `:focus-visible`. That the field the page focuses
  // on load draws no ring is measured in the browser (pm-web-e2e, entry.spec.js).
  it('declares the ring on :focus-visible, none on :focus, and none for the quiet focus (style source)', () => {
    const style = stylesheetOf(path.resolve(__dirname, 'CredentialEntry.svelte'));
    expect(ruleOf(style, '.credential-entry__input:focus-visible')).toContain(
      'box-shadow: var(--focus-ring)',
    );
    expect(style).not.toMatch(/\.credential-entry__input:focus\s*\{[^}]*--focus-ring/);
    expect(ruleOf(style, '.credential-entry__input[data-focus-quiet]:focus-visible')).toContain(
      'box-shadow: none',
    );
  });

  it('marks the focus it gives the field on load as quiet, and lifts the mark at the first key', async () => {
    render(CredentialEntry, { props: { credentialKey: 'github', label: 'GitHub' } });
    const input = screen.getByTestId('credential-secret-input');
    await waitFor(() => expect(input).toHaveFocus());

    expect(input).toHaveAttribute('data-focus-quiet');

    await fireEvent.keyDown(input, { key: 'g' });

    expect(input).not.toHaveAttribute('data-focus-quiet');
    expect(input).toHaveFocus();
  });

  it('lifts the quiet mark when the focus leaves the field, and keeps it while only the window loses it', async () => {
    render(CredentialEntry, { props: { credentialKey: 'github', label: 'GitHub' } });
    const input = screen.getByTestId('credential-secret-input');
    await waitFor(() => expect(input).toHaveAttribute('data-focus-quiet'));

    // The window lost the focus: the field is still the document's active element.
    await fireEvent.blur(input);
    expect(input).toHaveAttribute('data-focus-quiet');

    input.blur();
    await waitFor(() => expect(input).not.toHaveAttribute('data-focus-quiet'));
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
