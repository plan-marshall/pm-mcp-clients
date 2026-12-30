import { describe, it, expect, vi, beforeEach } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/svelte';
import LanguageChoice from './LanguageChoice.svelte';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

describe('LanguageChoice', () => {
  beforeEach(() => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
  });

  it('asks for the language of the models and keeps the terminal’s choice closed', () => {
    render(LanguageChoice, {
      props: { current: { interface: 'de', model: 'same' }, browser: 'de' },
    });

    expect(
      screen.getByRole('radiogroup', { name: 'Choose the language of the models' }),
    ).toBeVisible();
    expect(screen.getByLabelText('the same as plan-marshall (Deutsch)')).toBeChecked();
    expect(screen.getByTestId('language-terminal')).toHaveTextContent(
      'In the terminal plan-marshall speaks Deutsch too, as in this browser.',
    );
    expect(document.querySelector('input[name="interface-language"]')).toBeNull();
    expect(screen.getByTestId('language-record')).toHaveTextContent(/^Use Deutsch$/);
  });

  it('takes a refreshed proposal until the person has chosen, and keeps the choice after', async () => {
    const { rerender } = render(LanguageChoice, {
      props: { current: { interface: 'en', model: 'same' }, browser: null },
    });

    await rerender({ current: { interface: 'de', model: 'en' } });
    expect(document.querySelector('input[name="model-language"]:checked')).toHaveAttribute(
      'value',
      'en',
    );
    expect(screen.getByTestId('language-terminal')).toHaveTextContent('Deutsch');

    await fireEvent.click(screen.getByLabelText('Deutsch'));
    await rerender({ current: { interface: 'de', model: 'same' } });
    expect(document.querySelector('input[name="model-language"]:checked')).toHaveAttribute(
      'value',
      'de',
    );
  });

  it('names the terminal’s language without the browser in a later run', () => {
    render(LanguageChoice, { props: { current: { interface: 'de', model: 'en' }, browser: null } });

    expect(screen.getByTestId('language-terminal')).toHaveTextContent(
      /^In the terminal plan-marshall speaks Deutsch\.$/,
    );
    expect(screen.getByTestId('language-record')).toHaveTextContent(
      'Use Deutsch in the terminal, English for models',
    );
  });

  it('reports the two languages it was left with, the models’ as chosen', async () => {
    const onRecord = vi.fn();
    render(LanguageChoice, {
      props: { current: { interface: 'en', model: 'same' }, browser: 'en', onRecord },
    });

    await fireEvent.click(screen.getByRole('button', { name: 'Choose another' }));
    // The choice of the terminal's language is named by the line it belongs to.
    const terminal = screen.getByRole('radiogroup', {
      name: 'In the terminal plan-marshall speaks English too, as in this browser.',
    });
    await fireEvent.click(terminal.querySelector('input[value="de"]') as HTMLInputElement);
    await fireEvent.click(screen.getByTestId('language-record'));

    expect(onRecord).toHaveBeenCalledWith({ interface: 'de', model: 'same' });
  });

  it('writes one model language that equals the terminal’s as one language on the act', async () => {
    render(LanguageChoice, { props: { current: { interface: 'en', model: 'en' }, browser: 'en' } });

    expect(screen.getByTestId('language-record')).toHaveTextContent(/^Use English$/);
  });
});
