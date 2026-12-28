import { describe, it, expect, vi, afterEach } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/svelte';
import CopyCommand from './CopyCommand.svelte';

/** A command with a visible Copy beside it (components-tags.adoc: CopyCommand). */
describe('CopyCommand', () => {
  const command = 'pm-operator web pair';
  const clipboard = Object.getOwnPropertyDescriptor(navigator, 'clipboard');
  const execCommand = document.execCommand;

  /** @param value the clipboard the browser offers, or nothing outside a secure context */
  function stubClipboard(value: unknown): void {
    Object.defineProperty(navigator, 'clipboard', { value, configurable: true });
  }

  afterEach(() => {
    vi.useRealTimers();
    if (clipboard) Object.defineProperty(navigator, 'clipboard', clipboard);
    else stubClipboard(undefined);
    document.execCommand = execCommand;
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

  it('copies outside a secure context and gives the button its focus back', async () => {
    stubClipboard(undefined);
    document.execCommand = vi.fn().mockReturnValue(true);
    render(CopyCommand, { command });
    const button = screen.getByRole('button');
    button.focus();

    await fireEvent.click(button);

    expect(await screen.findByText('Copied')).toBeInTheDocument();
    expect(document.execCommand).toHaveBeenCalledWith('copy');
    expect(button).toHaveFocus();
  });

  it('claims no copy the browser refused', async () => {
    stubClipboard({ writeText: vi.fn().mockRejectedValue(new Error('denied')) });
    const refused = vi.fn().mockReturnValue(false);
    document.execCommand = refused;
    render(CopyCommand, { command });

    await fireEvent.click(screen.getByRole('button'));

    await vi.waitFor(() => expect(refused).toHaveBeenCalled());
    expect(screen.queryByText('Copied')).toBeNull();
  });
});
