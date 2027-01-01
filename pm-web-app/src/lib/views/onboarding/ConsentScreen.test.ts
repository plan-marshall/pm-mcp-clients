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
      declinedConsent: null,
      harnessNames: {},
      arrayField: () => [],
      onDecline: onLink,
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
    const { getByRole, container } = render(ConsentScreen, {
      props: { view: viewFor(onLink, links, () => PRIMARY_LABEL, 'transcribe_browser') },
    });

    // One answer is no choice: the act names it, and no lone radio button stands beside it.
    expect(container.querySelectorAll('input[type="radio"]')).toHaveLength(0);
    await fireEvent.click(getByRole('button', { name: PRIMARY_LABEL }));
    expect(onLink).toHaveBeenCalledWith('yes_remember', {
      remember: true,
      kind: 'transcribe_browser',
      revision: 4,
    });
    expect(onLink).not.toHaveBeenCalledWith('no', expect.anything());
  });

  it('offers the way back the state offers, also where the page does not know the later run', async () => {
    const onLink = vi.fn();
    const links = [
      { id: 'yes', isPrimary: true },
      { id: 'no', isPrimary: false },
      { id: 'settings', isPrimary: false },
    ];
    // A page loaded again inside a change of the automatic run's result: `laterRun` is not set.
    const { getByRole } = render(ConsentScreen, {
      props: { view: viewFor(onLink, links, () => 'Yes', 'scan_harnesses') },
    });

    await fireEvent.click(getByRole('button', { name: 'settings' }));

    expect(onLink).toHaveBeenCalledTimes(1);
    expect(onLink.mock.calls[0]?.[0]).toBe('settings');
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
  describe('an act sends the link its words name, or is not offered (PLAN-UI3-27)', () => {
    /** The words of the act: the remembered answer where the screen offers that alone. */
    const wordsOf = (rememberedOnly?: boolean) => (rememberedOnly ? PRIMARY_LABEL : 'Yes');

    it('names the remembered answer on the act where the state offers remember and no yes', async () => {
      const onLink = vi.fn();
      const links = [
        { id: 'remember', isPrimary: false },
        { id: 'no', isPrimary: true },
      ];
      const { getByRole, queryByRole, container } = render(ConsentScreen, {
        props: { view: viewFor(onLink, links, wordsOf as () => string, 'scan_harnesses') },
      });

      // One answer, the remembered one: no choice of a one-run answer the state cannot take.
      expect(container.querySelectorAll('input[type="radio"]')).toHaveLength(0);
      expect(queryByRole('button', { name: 'Yes' })).toBeNull();
      await fireEvent.click(getByRole('button', { name: PRIMARY_LABEL }));

      expect(onLink).toHaveBeenCalledTimes(1);
      expect(onLink).toHaveBeenCalledWith('remember', { remember: true });
    });

    it('offers no acceptance where the state has no link that accepts, and never sends the decline for it', async () => {
      const onLink = vi.fn();
      const links = [{ id: 'no', isPrimary: true }];
      const { getByTestId } = render(ConsentScreen, {
        props: { view: viewFor(onLink, links, wordsOf as () => string, 'scan_harnesses') },
      });
      const act = getByTestId('consent-accept');

      await fireEvent.click(act);

      expect(act).toHaveAttribute('aria-disabled', 'true');
      expect(act).toHaveAccessibleDescription(
        'The runtime does not offer this in the state it is in.',
      );
      expect(onLink).not.toHaveBeenCalled();
    });

    it('never takes the answer without advice for the acceptance', async () => {
      const onLink = vi.fn();
      const links = [
        { id: 'no_advice', isPrimary: true },
        { id: 'no', isPrimary: false },
      ];
      const { getByTestId } = render(ConsentScreen, {
        props: { view: viewFor(onLink, links, wordsOf as () => string, 'model_advice') },
      });

      await fireEvent.click(getByTestId('consent-accept'));

      expect(getByTestId('consent-accept')).toHaveAttribute('aria-disabled', 'true');
      expect(onLink).not.toHaveBeenCalled();
    });

    it('offers no Not now where the state has no link that declines, and never sends another link for it (PLAN-UI3-31)', async () => {
      const onLink = vi.fn();
      const links = [
        { id: 'yes', isPrimary: true },
        { id: 'continue_without', isPrimary: false },
      ];
      const { getByRole } = render(ConsentScreen, {
        props: { view: viewFor(onLink, links, wordsOf as () => string, 'scan_harnesses') },
      });
      const act = getByRole('button', { name: 'Not now' });

      expect(act).toHaveAttribute('aria-disabled', 'true');
      expect(act).toHaveAccessibleDescription(
        'The runtime does not offer this in the state it is in.',
      );
      await fireEvent.click(act);
      expect(onLink).not.toHaveBeenCalled();
    });

    it('sends the decline link where the state names it decline', async () => {
      const onLink = vi.fn();
      const links = [
        { id: 'yes', isPrimary: true },
        { id: 'decline', isPrimary: false },
      ];
      const { getByRole } = render(ConsentScreen, {
        props: { view: viewFor(onLink, links, wordsOf as () => string, 'scan_harnesses') },
      });

      await fireEvent.click(getByRole('button', { name: 'Not now' }));

      expect(onLink).toHaveBeenCalledWith('decline', { remember: false });
    });

    it('takes the link the runtime preselects where the state names its acceptance otherwise', async () => {
      const onLink = vi.fn();
      const links = [
        { id: 'allow', isPrimary: true },
        { id: 'no', isPrimary: false },
      ];
      const { getByRole } = render(ConsentScreen, {
        props: { view: viewFor(onLink, links, wordsOf as () => string, 'scan_harnesses') },
      });

      await fireEvent.click(getByRole('button', { name: 'Yes' }));

      expect(onLink).toHaveBeenCalledWith('allow', { remember: false });
    });
  });
});
