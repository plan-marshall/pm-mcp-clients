import { describe, it, expect, vi } from 'vitest';
import { render, fireEvent } from '@testing-library/svelte';
import RolesProposeScreen from './RolesProposeScreen.svelte';
import type { OnboardingScreenContext } from './screens';
import { currentLocale, messagesStore } from '../../i18n';
import { loadMessages } from '../../../test/catalogue-fixture';

describe('RolesProposeScreen', () => {
  it('renders the departures, rejects one and sends the rejection with accept', async () => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    const onLink = vi.fn();
    const view = {
      state: {
        state: 'roles.propose',
        summary: 'The steward proposes 2 departures',
        departures: [
          { role: 'qgate', from: 'opencode', to: 'claude', reason: 'reads only' },
          { role: 'refine', from: 'opus', to: 'sonnet', reason: 'loops back' },
        ],
      },
      links: [
        { id: 'back', isPrimary: false },
        { id: 'accept', isPrimary: true },
      ],
      busy: false,
      field: (name: string) => (name === 'summary' ? 'The steward proposes 2 departures' : undefined),
      arrayField: (name: string) =>
        name === 'departures'
          ? [
              { role: 'qgate', from: 'opencode', to: 'claude', reason: 'reads only' },
              { role: 'refine', from: 'opus', to: 'sonnet', reason: 'loops back' },
            ]
          : [],
      linkLabel: (id: string) => (id === 'accept' ? 'Accept these' : 'Back'),
      onLink,
    } as unknown as OnboardingScreenContext;

    const { getByText, getAllByText } = render(RolesProposeScreen, { props: { view } });

    expect(getByText(/qgate/)).toBeTruthy();
    await fireEvent.click(getAllByText('Reject')[0]);
    expect(getByText('Departure rejected')).toBeTruthy();
    await fireEvent.click(getByText('Accept these'));

    expect(onLink).toHaveBeenCalledWith('accept', { reject: ['qgate'] });
  });
});
