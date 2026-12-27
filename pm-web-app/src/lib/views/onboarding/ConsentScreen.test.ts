import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, fireEvent } from '@testing-library/svelte';
import ConsentScreen from './ConsentScreen.svelte';
import type { OnboardingScreenContext } from './screens';
import { currentLocale, messagesStore } from '../../i18n';
import { loadMessages } from '../../../test/catalogue-fixture';

describe('ConsentScreen', () => {
  beforeEach(() => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
  });

  const PRIMARY_LABEL = "Yes, and don't ask again";

  function viewFor(
    onLink: ReturnType<typeof vi.fn>,
    links: Array<{ id: string; isPrimary: boolean }>,
    consentAction: () => string,
    consentKind: string,
    revision = 4,
  ) {
    return {
      state: {
        state: 'roles.speech-consent',
        kind: consentKind,
        revision,
        summary: 'Allow dictation?',
      },
      links,
      busy: false,
      linkBy: (...ids: string[]) => {
        for (const id of ids) {
          const found = links.find((link) => link.id === id);
          if (found) return found;
        }
        return undefined;
      },
      consentAction,
      field: (name: string) => {
        if (name === 'summary') return 'Allow dictation?';
        if (name === 'kind') return consentKind;
        return undefined;
      },
      linkLabel: (id: string) => (id === 'yes_remember' ? PRIMARY_LABEL : id),
      onLink,
    } as unknown as OnboardingScreenContext;
  }

  it('accepts a remembered-only consent through yes_remember, never the trailing decline link', async () => {
    const onLink = vi.fn();
    const links = [
      { id: 'yes_remember', isPrimary: true },
      { id: 'no', isPrimary: false },
    ];
    const { getByRole, getByTestId, container } = render(ConsentScreen, {
      props: { view: viewFor(onLink, links, () => PRIMARY_LABEL, 'transcribe_browser') },
    });

    expect(container.querySelectorAll('input[type="radio"]')).toHaveLength(1);
    await fireEvent.click(getByRole('button', { name: PRIMARY_LABEL }));
    expect(onLink).toHaveBeenCalledWith('yes_remember', {
      remember: true,
      kind: 'transcribe_browser',
      revision: 4,
    });

    onLink.mockClear();
    await fireEvent.click(getByTestId('consent-remember'));
    await fireEvent.click(getByRole('button', { name: PRIMARY_LABEL }));
    expect(onLink).toHaveBeenCalledWith('yes_remember', {
      remember: true,
      kind: 'transcribe_browser',
      revision: 4,
    });
    expect(onLink).not.toHaveBeenCalledWith('no', expect.anything());
  });

  it('keeps the one-run and remembered choices for a consent that offers both', async () => {
    const onLink = vi.fn();
    const links = [
      { id: 'yes', isPrimary: false },
      { id: 'yes_remember', isPrimary: false },
      { id: 'no', isPrimary: true },
    ];
    const { getByRole, getByTestId, container } = render(ConsentScreen, {
      props: { view: viewFor(onLink, links, () => 'Yes', 'scan_harnesses') },
    });

    expect(container.querySelectorAll('input[type="radio"]')).toHaveLength(2);
    await fireEvent.click(getByRole('button', { name: 'Yes' }));
    expect(onLink).toHaveBeenCalledWith('yes', { remember: false });

    onLink.mockClear();
    await fireEvent.click(getByTestId('consent-remember'));
    await fireEvent.click(getByRole('button', { name: 'Yes' }));
    expect(onLink).toHaveBeenCalledWith('yes_remember', { remember: true });
  });

  it('starts a consent that is asked anew with its own answer, never with the one ticked before', async () => {
    const onLink = vi.fn();
    const links = [
      { id: 'yes', isPrimary: false },
      { id: 'yes_remember', isPrimary: false },
      { id: 'no', isPrimary: true },
    ];
    const view = (revision: number) =>
      viewFor(onLink, links, () => 'Yes', 'scan_speech_model', revision);
    const { getByRole, getByTestId, rerender } = render(ConsentScreen, {
      props: { view: view(4) },
    });
    await fireEvent.click(getByTestId('consent-remember'));

    await rerender({ view: view(5) });
    await fireEvent.click(getByRole('button', { name: 'Yes' }));

    expect(onLink).toHaveBeenCalledWith('yes', {
      remember: false,
      kind: 'scan_speech_model',
      revision: 5,
    });
  });
});
