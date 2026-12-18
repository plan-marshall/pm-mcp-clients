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

  function viewFor(onLink: ReturnType<typeof vi.fn>, links: Array<{ id: string; isPrimary: boolean }>) {
    return {
      state: { state: 'roles.speech-consent', kind: 'operator_wait', summary: 'Allow dictation?' },
      links,
      busy: false,
      linkBy: (...ids: string[]) => links.find((link) => ids.includes(link.id)),
      consentAction: () => 'Allow',
      field: (name: string) => (name === 'summary' ? 'Allow dictation?' : undefined),
      linkLabel: (id: string) => id,
      onLink,
    } as unknown as OnboardingScreenContext;
  }

  it('accepts a remembered-only consent through yes_remember, never the trailing decline link', async () => {
    const onLink = vi.fn();
    const links = [
      { id: 'yes_remember', isPrimary: true },
      { id: 'no', isPrimary: false },
    ];
    const { getByText, getByTestId } = render(ConsentScreen, {
      props: { view: viewFor(onLink, links) },
    });

    await fireEvent.click(getByText('Allow'));
    expect(onLink).toHaveBeenCalledWith('yes_remember', { remember: false });

    onLink.mockClear();
    await fireEvent.click(getByTestId('consent-remember'));
    await fireEvent.click(getByText('Allow'));
    expect(onLink).toHaveBeenCalledWith('yes_remember', { remember: true });
    expect(onLink).not.toHaveBeenCalledWith('no', expect.anything());
  });
});
