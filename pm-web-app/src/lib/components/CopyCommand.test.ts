import { describe, it, expect, vi, afterEach, beforeEach } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/svelte';
import CopyCommand from './CopyCommand.svelte';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/** A command with a visible Copy beside it (components-tags.adoc: CopyCommand). */
describe('CopyCommand', () => {
  const command = 'pm-operator web pair';
  const clipboard = Object.getOwnPropertyDescriptor(navigator, 'clipboard');

  /** @param value the clipboard the browser offers, or nothing outside a secure context */
  function stubClipboard(value: unknown): void {
    Object.defineProperty(navigator, 'clipboard', { value, configurable: true });
  }

  beforeEach(() => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
  });

  afterEach(() => {
    vi.useRealTimers();
    if (clipboard) Object.defineProperty(navigator, 'clipboard', clipboard);
    else stubClipboard(undefined);
  });

  // Whoever speaks to the browser calls the button by the word they see.
  it.each(['en', 'de'] as const)('carries its visible word in its name (%s)', (locale) => {
    currentLocale.set(locale);
    messagesStore.set(loadMessages(locale));
    render(CopyCommand, { command });

    const button = screen.getByRole('button');

    const visible = button.textContent?.trim() ?? '';
    expect(visible).not.toBe('');
    expect(button.getAttribute('aria-label')).toContain(visible);
    expect(button.getAttribute('aria-label')).toContain(command);
  });

  it('copies the command, confirms it outside the button, and clears the confirmation', async () => {
    vi.useFakeTimers();
    const writeText = vi.fn().mockResolvedValue(undefined);
    stubClipboard({ writeText });
    render(CopyCommand, { command });
    const button = screen.getByRole('button', { name: `Copy ${command}` });

    await fireEvent.click(button);
    await vi.advanceTimersByTimeAsync(0);

    expect(writeText).toHaveBeenCalledWith(command);
    expect(button).not.toContainElement(screen.getByText('Copied'));

    await vi.advanceTimersByTimeAsync(2000);
    expect(screen.queryByText('Copied')).toBeNull();
  });

  it('claims no copy the browser refused', async () => {
    const writeText = vi.fn().mockRejectedValue(new Error('denied'));
    stubClipboard({ writeText });
    render(CopyCommand, { command });

    await fireEvent.click(screen.getByRole('button'));

    expect(writeText).toHaveBeenCalledWith(command);
    expect(screen.queryByText('Copied')).toBeNull();
  });
});
