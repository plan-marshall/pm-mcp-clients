import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/svelte';
import ShortcutHelp, { shortcutHelpOpen, openShortcutHelp } from './ShortcutHelp.svelte';
import {
  clearAllShortcuts,
  registerShortcuts,
  setSingleKeyShortcutsEnabled,
  formatShortcutHint,
} from './shortcuts';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

describe('ShortcutHelp dialog', () => {
  beforeEach(() => {
    clearAllShortcuts();
    setSingleKeyShortcutsEnabled(true);
    shortcutHelpOpen.set(false);
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
  });

  afterEach(() => {
    clearAllShortcuts();
    setSingleKeyShortcutsEnabled(true);
    shortcutHelpOpen.set(false);
    vi.restoreAllMocks();
  });

  it('lists every registered binding grouped by scope and hides single-key entries when off', async () => {
    registerShortcuts([
      {
        id: 'global.palette',
        scope: 'global',
        keys: 'Mod+K',
        labelKey: 'shortcuts.action.palette',
        handler: vi.fn(),
      },
      {
        id: 'lens.create',
        scope: 'lens',
        keys: 'c',
        labelKey: 'shortcuts.action.create',
        handler: vi.fn(),
      },
      {
        id: 'sheet.save',
        scope: 'sheet',
        keys: 'Mod+Enter',
        labelKey: 'shortcuts.action.save',
        handler: vi.fn(),
      },
    ]);

    render(ShortcutHelp);
    expect(screen.queryByRole('dialog')).toBeNull();

    openShortcutHelp();
    const dialog = await screen.findByRole('dialog', { name: 'Keyboard shortcuts' });
    expect(dialog).toHaveTextContent('Global');
    expect(dialog).toHaveTextContent('Open command palette');
    expect(dialog).toHaveTextContent(formatShortcutHint('Mod+K'));
    expect(dialog).toHaveTextContent('Current view');
    expect(dialog).toHaveTextContent('Create new item');
    expect(dialog).toHaveTextContent('Open panel');
    expect(dialog).toHaveTextContent('Save changes');

    setSingleKeyShortcutsEnabled(false);
    await waitFor(() => {
      expect(dialog).not.toHaveTextContent('Create new item');
    });
    expect(dialog).toHaveTextContent('Open command palette');
    expect(dialog).toHaveTextContent('Save changes');
  });

  it('opens on ? and closes on one Escape press', async () => {
    render(ShortcutHelp);

    await fireEvent.keyDown(document.body, { key: '?', code: 'Slash', shiftKey: true });
    expect(await screen.findByRole('dialog', { name: 'Keyboard shortcuts' })).toBeInTheDocument();

    await fireEvent.keyDown(document.body, { key: 'Escape', code: 'Escape' });
    await waitFor(() => {
      expect(screen.queryByRole('dialog')).toBeNull();
    });
  });

  it('does not open on ? when single-key shortcuts are disabled', async () => {
    setSingleKeyShortcutsEnabled(false);
    render(ShortcutHelp);

    await fireEvent.keyDown(document.body, { key: '?', code: 'Slash', shiftKey: true });
    expect(screen.queryByRole('dialog')).toBeNull();
  });
});
