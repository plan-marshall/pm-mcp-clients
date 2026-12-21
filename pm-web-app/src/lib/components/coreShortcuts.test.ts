import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import {
  clearAllShortcuts,
  isReservedCombination,
  registerShortcut,
  setSingleKeyShortcutsEnabled,
  resetSequenceState,
} from './shortcuts';

function press(target: EventTarget, init: KeyboardEventInit & { key: string; code?: string }): void {
  target.dispatchEvent(new KeyboardEvent('keydown', { bubbles: true, cancelable: true, ...init }));
}

describe('core shortcut rules per binding (D5)', () => {
  beforeEach(() => {
    clearAllShortcuts();
    resetSequenceState();
    setSingleKeyShortcutsEnabled(true);
  });

  afterEach(() => {
    clearAllShortcuts();
    resetSequenceState();
    setSingleKeyShortcutsEnabled(true);
    document.body.innerHTML = '';
    vi.restoreAllMocks();
  });

  it('c (create) runs outside text fields and ignores presses in text fields', () => {
    const create = vi.fn();
    registerShortcut({
      id: 'lens.create',
      scope: 'lens',
      keys: 'c',
      labelKey: 'shortcuts.action.create',
      handler: create,
    });
    const input = document.createElement('input');
    document.body.appendChild(input);

    press(input, { key: 'c', code: 'KeyC' });
    expect(create).not.toHaveBeenCalled();

    press(document.body, { key: 'c', code: 'KeyC' });
    expect(create).toHaveBeenCalledTimes(1);
  });

  it('Mod+Enter (save) runs even in a text field, and Mod+S stays reserved', () => {
    const save = vi.fn();
    registerShortcut({
      id: 'sheet.save',
      scope: 'sheet',
      keys: 'Mod+Enter',
      labelKey: 'shortcuts.action.save',
      handler: save,
    });
    expect(isReservedCombination('Mod+S')).toBe(true);

    const textarea = document.createElement('textarea');
    document.body.appendChild(textarea);
    press(textarea, { key: 'Enter', code: 'Enter', ctrlKey: true });
    expect(save).toHaveBeenCalledTimes(1);
  });

  it('Alt+ArrowLeft / Alt+ArrowRight (pager) never fires in a text field (Q8)', () => {
    const prev = vi.fn();
    const next = vi.fn();
    registerShortcut({
      id: 'overview.page_prev',
      scope: 'lens',
      keys: 'Alt+ArrowLeft',
      labelKey: 'shortcuts.action.page_prev',
      handler: prev,
    });
    registerShortcut({
      id: 'overview.page_next',
      scope: 'lens',
      keys: 'Alt+ArrowRight',
      labelKey: 'shortcuts.action.page_next',
      handler: next,
    });

    const input = document.createElement('input');
    document.body.appendChild(input);

    press(input, { key: 'ArrowLeft', code: 'ArrowLeft', altKey: true });
    press(input, { key: 'ArrowRight', code: 'ArrowRight', altKey: true });
    expect(prev).not.toHaveBeenCalled();
    expect(next).not.toHaveBeenCalled();

    press(document.body, { key: 'ArrowLeft', code: 'ArrowLeft', altKey: true });
    press(document.body, { key: 'ArrowRight', code: 'ArrowRight', altKey: true });
    expect(prev).toHaveBeenCalledTimes(1);
    expect(next).toHaveBeenCalledTimes(1);
  });

  it('g sequence (go to lens) does nothing in text fields or when single-key shortcuts are off', () => {
    const go = vi.fn();
    registerShortcut({
      id: 'nav.lens.2',
      scope: 'global',
      keys: 'g 2',
      labelKey: 'overview.running.title',
      handler: go,
    });

    const input = document.createElement('input');
    document.body.appendChild(input);
    press(input, { key: 'g', code: 'KeyG' });
    press(input, { key: '2', code: 'Digit2' });
    expect(go).not.toHaveBeenCalled();

    setSingleKeyShortcutsEnabled(false);
    press(document.body, { key: 'g', code: 'KeyG' });
    press(document.body, { key: '2', code: 'Digit2' });
    expect(go).not.toHaveBeenCalled();

    setSingleKeyShortcutsEnabled(true);
    press(document.body, { key: 'g', code: 'KeyG' });
    press(document.body, { key: '2', code: 'Digit2' });
    expect(go).toHaveBeenCalledTimes(1);
  });

  it('digits (UX-P-06) do nothing in text fields or when single-key shortcuts are off', () => {
    const pick = vi.fn();
    registerShortcut({
      id: 'decision.pick.1',
      scope: 'sheet',
      keys: '1',
      labelKey: 'shortcuts.action.pick_option',
      labelArgs: { number: 1 },
      handler: pick,
    });

    const textarea = document.createElement('textarea');
    document.body.appendChild(textarea);
    press(textarea, { key: '1', code: 'Digit1' });
    expect(pick).not.toHaveBeenCalled();

    setSingleKeyShortcutsEnabled(false);
    press(document.body, { key: '1', code: 'Digit1' });
    expect(pick).not.toHaveBeenCalled();

    setSingleKeyShortcutsEnabled(true);
    press(document.body, { key: '1', code: 'Digit1' });
    expect(pick).toHaveBeenCalledTimes(1);
  });
});
