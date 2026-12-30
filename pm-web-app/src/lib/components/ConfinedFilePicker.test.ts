import { describe, it, expect, vi, afterEach } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent, within } from '@testing-library/svelte';
import ConfinedFilePicker from './ConfinedFilePicker.svelte';
import { stylesheetOf } from '../test/stylesheet';
import { styleRulesOf } from '../../test/templateStyle';
import { apiClient, type ConfinedFileList } from '../api/client';

/** Whether the session is a loopback one; a test on the network listener turns it off. */
const session = vi.hoisted(() => ({ loopback: true }));

vi.mock('../utils/loopback', () => ({
  isLoopbackHost: () => session.loopback,
  isLoopbackSession: () => session.loopback,
}));

const LISTING: ConfinedFileList = {
  project_id: 'p-1',
  root: 'checkout',
  path: '',
  parent: null,
  truncated: false,
  entries: [
    { name: 'docs', path: 'docs', directory: true, size: 0, readable: true },
    { name: 'README.md', path: 'README.md', directory: false, size: 120, readable: true },
    { name: 'GUIDE.adoc', path: 'GUIDE.adoc', directory: false, size: 900, readable: true },
    {
      name: 'huge.bin',
      path: 'huge.bin',
      directory: false,
      size: 12_000_000,
      readable: false,
      refusal: { cause: 'too_large', detail: '12 MB' },
    },
  ],
};

describe('ConfinedFilePicker', () => {
  afterEach(() => {
    vi.restoreAllMocks();
    session.loopback = true;
  });

  it('is the design dialog, browses the checkout first and shows the summary and a refused entry with its reason', async () => {
    const list = vi.spyOn(apiClient, 'listProjectFiles').mockResolvedValue(LISTING);
    render(ConfinedFilePicker, { props: { open: true, projectId: 'p-1' } });

    const dialog = await screen.findByRole('dialog', { name: 'Documents' });

    expect(list).toHaveBeenCalledWith('p-1', 'checkout', '');
    // WR2-168: the two places are a switch, never a filled button that reads as the main act.
    const roots = within(
      within(dialog).getByRole('radiogroup', { name: 'Documents' }),
    ).getAllByRole('radio');
    expect(roots.map((root) => root.textContent?.trim())).toEqual([
      'the checkout',
      'your home directory',
    ]);
    expect(roots[0]).toHaveAttribute('aria-checked', 'true');
    expect(dialog.querySelectorAll('.btn--primary')).toHaveLength(1);
    expect(dialog.querySelector('.btn--primary')).toBe(screen.getByTestId('picker-add'));
    // The path the listing shows is a TextField of the field system.
    expect(within(dialog).getByRole('textbox')).toHaveValue('/');
    // The listing is a CheckGroup whose legend says what the directory holds.
    expect(within(dialog).getByText(/3 files: 1 md, 1 adoc, 1 bin/)).toBeInTheDocument();
    // A file the runtime refuses is disabled and says why.
    expect(screen.getByRole('checkbox', { name: /huge\.bin/ })).toBeDisabled();
    expect(within(dialog).getByText(/larger than/)).toBeInTheDocument();
  });

  it('browses the checkout first, then the home directory', async () => {
    const list = vi
      .spyOn(apiClient, 'listProjectFiles')
      .mockResolvedValue({ ...LISTING, root: 'home' } as ConfinedFileList);
    render(ConfinedFilePicker, { props: { open: true, projectId: 'p-1' } });

    const checkout = await screen.findByRole('radio', { name: 'the checkout' });
    const home = screen.getByRole('radio', { name: 'your home directory' });
    expect(checkout).toHaveAttribute('aria-checked', 'true');

    await fireEvent.click(home);

    expect(list).toHaveBeenLastCalledWith('p-1', 'home', '');
    expect(home).toHaveAttribute('aria-checked', 'true');
    expect(checkout).toHaveAttribute('aria-checked', 'false');
  });

  it('shows a folder once, in one row to tick and to open (WR2-168)', async () => {
    vi.spyOn(apiClient, 'listProjectFiles').mockResolvedValue(LISTING);
    const onAdd = vi.fn();
    render(ConfinedFilePicker, { props: { open: true, projectId: 'p-1', onAdd } });

    const open = await screen.findByRole('button', { name: 'Open docs' });
    const row = open.closest('li') as HTMLElement;

    expect(screen.getAllByText('docs')).toHaveLength(1);
    expect(open).toHaveTextContent(/^\s*Open\s*$/);
    const tick = within(row).getByRole('checkbox', { name: 'docs' });
    // The files' group holds the files alone.
    expect(
      within(screen.getByTestId('picker-files'))
        .getAllByRole('checkbox')
        .map((box) => (box as HTMLInputElement).value),
    ).toEqual(['README.md', 'GUIDE.adoc', 'huge.bin']);

    await fireEvent.click(tick);
    await fireEvent.click(screen.getByTestId('picker-add'));

    expect(onAdd).toHaveBeenCalledWith(['docs'], false);
  });

  it('keeps the note of the other devices away from the machine itself (WR2-168)', async () => {
    vi.spyOn(apiClient, 'listProjectFiles').mockResolvedValue(LISTING);
    render(ConfinedFilePicker, { props: { open: true, projectId: 'p-1' } });

    const dialog = await screen.findByRole('dialog', { name: 'Documents' });
    await screen.findByTestId('picker-files');

    expect(dialog).not.toHaveTextContent(/only on this machine/);
  });

  it('enters a directory and goes back up', async () => {
    const list = vi
      .spyOn(apiClient, 'listProjectFiles')
      .mockResolvedValueOnce(LISTING)
      .mockResolvedValueOnce({
        ...LISTING,
        path: 'docs',
        parent: '.',
        entries: [{ name: 'a.md', path: 'docs/a.md', directory: false, size: 1, readable: true }],
      } as ConfinedFileList)
      .mockResolvedValueOnce(LISTING);
    render(ConfinedFilePicker, { props: { open: true, projectId: 'p-1' } });

    await fireEvent.click(await screen.findByTestId('picker-enter-docs'));

    expect(list).toHaveBeenLastCalledWith('p-1', 'checkout', 'docs');
    await fireEvent.click(await screen.findByTestId('picker-up'));

    expect(list).toHaveBeenLastCalledWith('p-1', 'checkout', '');
  });

  it('picks a file, clears the pick and confirms the documents', async () => {
    vi.spyOn(apiClient, 'listProjectFiles').mockResolvedValue(LISTING);
    const onAdd = vi.fn();
    render(ConfinedFilePicker, { props: { open: true, projectId: 'p-1', onAdd } });

    const add = await screen.findByTestId('picker-add');
    expect(add).toBeDisabled();

    const readme = screen.getByRole('checkbox', { name: 'README.md' });
    await fireEvent.click(readme);
    expect(add).not.toBeDisabled();
    await fireEvent.click(readme);
    expect(add).toBeDisabled();

    await fireEvent.click(readme);
    await fireEvent.click(add);

    expect(onAdd).toHaveBeenCalledWith(['README.md'], false);
    expect(add).toBeDisabled();
  });

  it('disables the home directory off the loopback listener and says why', async () => {
    session.loopback = false;
    vi.spyOn(apiClient, 'listProjectFiles').mockResolvedValue(LISTING);
    render(ConfinedFilePicker, { props: { open: true, projectId: 'p-1' } });

    const home = await screen.findByTestId('picker-root-home');

    expect(home).toHaveAttribute('aria-disabled', 'true');
    const reason = home.getAttribute('aria-describedby');
    expect(document.getElementById(reason as string)).toHaveTextContent(/only on this machine/);
    // The note is the reason of the disabled place, said once; and there is nothing to switch.
    expect(screen.getByRole('dialog').textContent?.split('only on this machine')).toHaveLength(2);
    expect(screen.queryByRole('radiogroup')).toBeNull();
    expect(screen.getByRole('textbox', { name: 'the checkout' })).toHaveValue('/');
  });

  it('closes on Escape and through its ghost act', async () => {
    vi.spyOn(apiClient, 'listProjectFiles').mockResolvedValue(LISTING);
    const onClose = vi.fn();
    render(ConfinedFilePicker, { props: { open: true, projectId: 'p-1', onClose } });

    await screen.findByRole('dialog', { name: 'Documents' });
    await fireEvent.keyDown(window, { key: 'Escape' });

    expect(onClose).toHaveBeenCalledOnce();

    await fireEvent.click(screen.getByTestId('picker-close'));

    expect(onClose).toHaveBeenCalledTimes(2);
  });

  it('takes the shared list row separation for the directories (D7)', async () => {
    vi.spyOn(apiClient, 'listProjectFiles').mockResolvedValue(LISTING);
    render(ConfinedFilePicker, { props: { open: true, projectId: 'p-1' } });

    const dir = await screen.findByTestId('picker-enter-docs');
    const row = dir.closest('li');
    expect(row).toHaveClass('list-row');
    expect(row?.closest('ul')).toHaveClass('list-rows');

    const sheet = stylesheetOf(path.resolve(__dirname, 'ConfinedFilePicker.svelte'));
    const body = styleRulesOf(sheet)
      .filter((rule) =>
        rule.selector
          .split(',')
          .map((part) => part.trim())
          .includes('.file-picker__dir'),
      )
      .map((rule) => rule.body)
      .join('\n');
    expect(body).toContain('border-block-end: 1px solid var(--color-border)');
  });
});
