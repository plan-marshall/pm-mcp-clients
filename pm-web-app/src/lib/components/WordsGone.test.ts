import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/svelte';
import WordsGone, { type GoneWords } from './WordsGone.svelte';
import * as clipboard from '../utils/clipboard';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

const FIRST = { text: 'split the relay first' };
const SECOND = { text: 'name the token exchange' };

/** @param kept the words the view keeps @returns the rows, made anew as a view does on each draw */
function rowsOf(...kept: { text: string }[]): GoneWords[] {
  return kept.map((one) => ({ kept: one, plan: 'The relay', words: one.text }));
}

describe('WordsGone', () => {
  let copied: (done: boolean) => void = () => {};

  beforeEach(() => {
    vi.restoreAllMocks();
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    vi.spyOn(clipboard, 'copyToClipboard').mockImplementation(
      () =>
        new Promise((resolve) => {
          copied = resolve;
        }),
    );
  });

  it('says Copied at the row whose words were copied, also after the row before it is gone', async () => {
    const ondrop = vi.fn();
    const view = render(WordsGone, { words: rowsOf(FIRST, SECOND), ondrop });
    await fireEvent.click(screen.getAllByRole('button', { name: 'Copy' })[1]!);
    await fireEvent.click(screen.getAllByRole('button', { name: 'Drop the words' })[0]!);
    expect(ondrop).toHaveBeenCalledExactlyOnceWith(FIRST);

    await view.rerender({ words: rowsOf(SECOND), ondrop });
    copied(true);

    await waitFor(() => expect(screen.getByRole('listitem')).toHaveTextContent('Copied'));
    expect(screen.getByRole('listitem')).toHaveTextContent(SECOND.text);
  });

  it('says Copied at no other row where the copied words were dropped before the copy ended', async () => {
    const view = render(WordsGone, { words: rowsOf(FIRST, SECOND), ondrop: vi.fn() });
    const first = screen.getAllByRole('listitem')[0]!;
    await fireEvent.click(within(first).getByRole('button', { name: 'Copy' }));
    const pending = vi.mocked(clipboard.copyToClipboard).mock.results[0]!.value as Promise<boolean>;

    await view.rerender({ words: rowsOf(SECOND), ondrop: vi.fn() });
    copied(true);
    await pending;
    await view.rerender({ words: rowsOf(SECOND), ondrop: vi.fn() });

    expect(clipboard.copyToClipboard).toHaveBeenCalledWith(FIRST.text);
    expect(screen.getByRole('listitem')).not.toHaveTextContent('Copied');
  });
});
