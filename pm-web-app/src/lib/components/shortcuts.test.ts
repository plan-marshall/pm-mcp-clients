import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import {
  registerShortcut,
  clearAllShortcuts,
  setSingleKeyShortcutsEnabled,
  isReservedCombination,
  isSingleKeyShortcut,
  isTextEntryTarget,
  formatShortcutHint,
  formatAriaKeyShortcuts,
  shortcutDisplayFor,
  getShortcuts,
  resetSequenceState,
} from './shortcuts';

function dispatchKey(
  target: EventTarget,
  init: KeyboardEventInit & { key: string; code?: string },
): KeyboardEvent {
  const event = new KeyboardEvent('keydown', {
    bubbles: true,
    cancelable: true,
    ...init,
  });
  target.dispatchEvent(event);
  return event;
}

describe('shortcut registry', () => {
  beforeEach(() => {
    clearAllShortcuts();
    resetSequenceState();
    setSingleKeyShortcutsEnabled(true);
  });

  afterEach(() => {
    clearAllShortcuts();
    resetSequenceState();
    setSingleKeyShortcutsEnabled(true);
    vi.restoreAllMocks();
    vi.useRealTimers();
    document.body.innerHTML = '';
  });

  describe('scopes and listeners', () => {
    it('attaches at most one window keydown listener per scope', () => {
      const addSpy = vi.spyOn(window, 'addEventListener');
      const u1 = registerShortcut({
        id: 'global.one',
        scope: 'global',
        keys: 'Mod+K',
        labelKey: 'shortcut.palette',
        handler: vi.fn(),
      });
      const u2 = registerShortcut({
        id: 'global.two',
        scope: 'global',
        keys: '?',
        labelKey: 'shortcut.help',
        handler: vi.fn(),
      });

      const keydownCalls = addSpy.mock.calls.filter(([type]) => type === 'keydown');
      expect(keydownCalls).toHaveLength(1);

      u1();
      u2();
    });

    it('runs lens scope before global scope even when global was registered first', () => {
      const globalHandler = vi.fn();
      const lensHandler = vi.fn();

      registerShortcut({
        id: 'global.find',
        scope: 'global',
        keys: '/',
        labelKey: 'shortcut.find',
        handler: globalHandler,
      });
      registerShortcut({
        id: 'lens.filter',
        scope: 'lens',
        keys: '/',
        labelKey: 'shortcut.filter',
        handler: lensHandler,
      });

      const event = dispatchKey(document.body, { key: '/', code: 'Slash' });
      expect(event.defaultPrevented).toBe(true);
      expect(lensHandler).toHaveBeenCalledTimes(1);
      expect(globalHandler).not.toHaveBeenCalled();
    });

    it('runs dialog scope in capture phase before lens and global', () => {
      const dialogHandler = vi.fn();
      const lensHandler = vi.fn();
      const globalHandler = vi.fn();

      registerShortcut({
        id: 'global.escape',
        scope: 'global',
        keys: 'Escape',
        labelKey: 'shortcut.close',
        handler: globalHandler,
      });
      registerShortcut({
        id: 'lens.escape',
        scope: 'lens',
        keys: 'Escape',
        labelKey: 'shortcut.close',
        handler: lensHandler,
      });
      registerShortcut({
        id: 'dialog.escape',
        scope: 'dialog',
        keys: 'Escape',
        labelKey: 'shortcut.close',
        handler: dialogHandler,
      });

      dispatchKey(document.body, { key: 'Escape', code: 'Escape' });
      expect(dialogHandler).toHaveBeenCalledTimes(1);
      expect(lensHandler).not.toHaveBeenCalled();
      expect(globalHandler).not.toHaveBeenCalled();
    });

    describe('a dialog binding that takes only its own key (`modal: false`)', () => {
      const dialog = (id: string, isOpen: () => boolean) => {
        const close = vi.fn();
        registerShortcut({
          id,
          scope: 'dialog',
          keys: 'Escape',
          labelKey: 'shortcuts.action.close',
          when: isOpen,
          handler: close,
        });
        return close;
      };
      const recording = () => {
        const cancel = vi.fn();
        registerShortcut({
          id: 'voice.escape',
          scope: 'dialog',
          modal: false,
          keys: 'Escape',
          labelKey: 'common.action.cancel',
          handler: cancel,
        });
        return cancel;
      };

      it('wins over the dialog that was open when it was registered', () => {
        const closeAround = dialog('around', () => true);
        const cancel = recording();

        dispatchKey(window, { key: 'Escape' });

        expect(cancel).toHaveBeenCalledOnce();
        expect(closeAround).not.toHaveBeenCalled();
      });

      it('yields to a dialog opened since, however early that one was registered', () => {
        let isOpen = false;
        const closeAround = dialog('around', () => !isOpen);
        const closeOnTop = dialog('on-top', () => isOpen);
        const cancel = recording();

        isOpen = true;
        dispatchKey(window, { key: 'Escape' });
        expect(closeOnTop).toHaveBeenCalledOnce();
        expect(cancel).not.toHaveBeenCalled();

        isOpen = false;
        dispatchKey(window, { key: 'Escape' });
        expect(cancel).toHaveBeenCalledOnce();
        expect(closeAround).not.toHaveBeenCalled();
      });
    });

    it('lists registered bindings filtered by scope and removes them on unregister', () => {
      const unregister = registerShortcut({
        id: 'sheet.save',
        scope: 'sheet',
        keys: 'Mod+Enter',
        labelKey: 'shortcut.save',
        handler: vi.fn(),
      });
      registerShortcut({
        id: 'global.help',
        scope: 'global',
        keys: '?',
        labelKey: 'shortcut.help',
        handler: vi.fn(),
      });

      expect(getShortcuts('sheet').map((b) => b.id)).toEqual(['sheet.save']);
      expect(getShortcuts()).toHaveLength(2);

      unregister();
      expect(getShortcuts('sheet')).toHaveLength(0);
    });
  });

  describe('text-field and Alt-only guards', () => {
    it('detects input, textarea, select and contenteditable as text entry targets', () => {
      const input = document.createElement('input');
      const textarea = document.createElement('textarea');
      const select = document.createElement('select');
      const editable = document.createElement('div');
      editable.setAttribute('contenteditable', 'true');
      const button = document.createElement('button');

      expect(isTextEntryTarget(input)).toBe(true);
      expect(isTextEntryTarget(textarea)).toBe(true);
      expect(isTextEntryTarget(select)).toBe(true);
      expect(isTextEntryTarget(editable)).toBe(true);
      expect(isTextEntryTarget(button)).toBe(false);
    });

    it('does not fire single-key bindings in a text field', () => {
      const handler = vi.fn();
      registerShortcut({
        id: 'lens.create',
        scope: 'lens',
        keys: 'c',
        labelKey: 'shortcut.create',
        handler,
      });

      const input = document.createElement('input');
      document.body.appendChild(input);

      dispatchKey(input, { key: 'c', code: 'KeyC' });
      expect(handler).not.toHaveBeenCalled();

      dispatchKey(document.body, { key: 'c', code: 'KeyC' });
      expect(handler).toHaveBeenCalledTimes(1);
    });

    it('fires Cmd/Ctrl bindings inside a text field', () => {
      const palette = vi.fn();
      const save = vi.fn();
      registerShortcut({
        id: 'global.palette',
        scope: 'global',
        keys: 'Mod+K',
        labelKey: 'shortcut.palette',
        handler: palette,
      });
      registerShortcut({
        id: 'sheet.save',
        scope: 'sheet',
        keys: 'Mod+Enter',
        labelKey: 'shortcut.save',
        handler: save,
      });

      const textarea = document.createElement('textarea');
      document.body.appendChild(textarea);

      dispatchKey(textarea, { key: 'k', code: 'KeyK', ctrlKey: true });
      dispatchKey(textarea, { key: 'Enter', code: 'Enter', metaKey: true });
      expect(palette).toHaveBeenCalledTimes(1);
      expect(save).toHaveBeenCalledTimes(1);
    });

    it('never fires an Alt-only binding inside a text field', () => {
      const toggle = vi.fn();
      const pageNext = vi.fn();
      registerShortcut({
        id: 'designer.toggle',
        scope: 'lens',
        keys: 'Alt+O',
        labelKey: 'shortcut.toggle',
        handler: toggle,
      });
      registerShortcut({
        id: 'pager.next',
        scope: 'lens',
        keys: 'Alt+PageDown',
        labelKey: 'shortcut.next_page',
        handler: pageNext,
      });

      const input = document.createElement('input');
      document.body.appendChild(input);

      dispatchKey(input, { key: 'ø', code: 'KeyO', altKey: true });
      dispatchKey(input, { key: 'PageDown', code: 'PageDown', altKey: true });
      expect(toggle).not.toHaveBeenCalled();
      expect(pageNext).not.toHaveBeenCalled();

      // Outside a text field, Alt-only fires normally.
      dispatchKey(document.body, { key: 'ø', code: 'KeyO', altKey: true });
      expect(toggle).toHaveBeenCalledTimes(1);
    });
  });

  describe('reserved combinations', () => {
    it.each([
      'Mod+N',
      'Mod+T',
      'Mod+W',
      'Mod+L',
      'Mod+R',
      'Mod+F',
      'Mod+S',
      'Mod+Q',
      'Mod+H',
      'Mod+M',
      'Mod+P',
      'Meta+[',
      'Meta+]',
      'Mod+C',
      'Mod+V',
      'Mod+X',
      'Mod+A',
      'Mod+Z',
    ])('refuses to register reserved combination %s', (combo) => {
      expect(isReservedCombination(combo)).toBe(true);
      expect(() =>
        registerShortcut({
          id: `bad.${combo}`,
          scope: 'global',
          keys: combo,
          labelKey: 'shortcut.bad',
          handler: vi.fn(),
        }),
      ).toThrow(/reserved/i);
    });

    it('allows bare brackets and Mod+K / Mod+Enter', () => {
      expect(isReservedCombination('[')).toBe(false);
      expect(isReservedCombination(']')).toBe(false);
      expect(isReservedCombination('Mod+K')).toBe(false);
      expect(isReservedCombination('Mod+Enter')).toBe(false);
      expect(isReservedCombination('Alt+O')).toBe(false);
    });
  });

  describe('physical event.code matching', () => {
    it('matches modified letter keys by event.code so non-Latin layouts work', () => {
      const handler = vi.fn();
      registerShortcut({
        id: 'global.palette',
        scope: 'global',
        keys: 'Mod+K',
        labelKey: 'shortcut.palette',
        handler,
      });

      // Russian layout: physical KeyK reports key 'л'.
      dispatchKey(document.body, { key: 'л', code: 'KeyK', ctrlKey: true });
      expect(handler).toHaveBeenCalledTimes(1);
    });

    it('does not trigger Mod+K when Alt or Shift is also held', () => {
      const handler = vi.fn();
      registerShortcut({
        id: 'global.palette',
        scope: 'global',
        keys: 'Mod+K',
        labelKey: 'shortcut.palette',
        handler,
      });

      dispatchKey(document.body, { key: 'k', code: 'KeyK', ctrlKey: true, shiftKey: true });
      dispatchKey(document.body, { key: 'k', code: 'KeyK', ctrlKey: true, altKey: true });
      expect(handler).not.toHaveBeenCalled();
    });
  });

  describe('a character typed with Option or AltGr', () => {
    function bindBracket(handler: () => void): void {
      registerShortcut({
        id: 'triage.column_prev.bracket',
        scope: 'lens',
        keys: '[',
        labelKey: 'shortcuts.action.column_prev',
        handler,
      });
    }

    /** @param platform what the browser names as its platform */
    function onPlatform(platform: string): void {
      vi.spyOn(navigator, 'platform', 'get').mockReturnValue(platform);
    }

    it('fires a bracket typed with Option on a German Mac', () => {
      onPlatform('MacIntel');
      const handler = vi.fn();
      bindBracket(handler);

      dispatchKey(document.body, { key: '[', code: 'Digit5', altKey: true });

      expect(handler).toHaveBeenCalledTimes(1);
    });

    it.each([
      ['as Windows reports it, Ctrl with Alt', { ctrlKey: true, altKey: true }],
      ['named by the browser', { modifierAltGraph: true }],
      [
        'named by the browser beside Ctrl with Alt',
        { ctrlKey: true, altKey: true, modifierAltGraph: true },
      ],
    ])('fires a bracket typed with AltGr, %s', (_case, modifiers) => {
      onPlatform('Win32');
      const handler = vi.fn();
      bindBracket(handler);

      dispatchKey(document.body, { key: '[', code: 'Digit8', ...modifiers });

      expect(handler).toHaveBeenCalledTimes(1);
    });

    it.each(['Win32', 'Linux x86_64'])(
      'leaves a bracket with the plain Alt key alone on %s, where Alt is no third level',
      (platform) => {
        onPlatform(platform);
        const handler = vi.fn();
        bindBracket(handler);

        const event = dispatchKey(document.body, { key: '[', code: 'BracketLeft', altKey: true });

        expect(handler).not.toHaveBeenCalled();
        expect(event.defaultPrevented).toBe(false);
      },
    );

    it('leaves a bracket with Control and Option alone on a Mac, where that is no third level', () => {
      onPlatform('MacIntel');
      const handler = vi.fn();
      bindBracket(handler);

      dispatchKey(document.body, { key: '[', code: 'Digit5', ctrlKey: true, altKey: true });

      expect(handler).not.toHaveBeenCalled();
    });

    it('keeps a letter and a digit to their bare key, and a bracket with the command key out', () => {
      const letter = vi.fn();
      const bracket = vi.fn();
      registerShortcut({
        id: 'lens.create',
        scope: 'lens',
        keys: 'c',
        labelKey: 'shortcut.create',
        handler: letter,
      });
      bindBracket(bracket);

      dispatchKey(document.body, { key: 'c', code: 'KeyC', altKey: true });
      dispatchKey(document.body, { key: '[', code: 'Digit5', altKey: true, metaKey: true });
      dispatchKey(document.body, { key: '[', code: 'BracketLeft', ctrlKey: true });

      expect(letter).not.toHaveBeenCalled();
      expect(bracket).not.toHaveBeenCalled();
    });
  });

  describe('platform hints and aria-keyshortcuts', () => {
    it('formats hints with macOS symbols on Mac and Ctrl/Alt elsewhere', () => {
      expect(formatShortcutHint('Mod+K', true)).toBe('⌘K');
      expect(formatShortcutHint('Mod+K', false)).toBe('Ctrl+K');
      expect(formatShortcutHint('Mod+Enter', true)).toBe('⌘Enter');
      expect(formatShortcutHint('Mod+Enter', false)).toBe('Ctrl+Enter');
      expect(formatShortcutHint('Alt+O', true)).toBe('⌥O');
      expect(formatShortcutHint('Alt+O', false)).toBe('Alt+O');
      expect(formatShortcutHint('Escape', true)).toBe('Esc');
      expect(formatShortcutHint('Ctrl+ArrowLeft', false)).toBe('Ctrl+←');
      expect(formatShortcutHint('g 1', false)).toBe('g 1');
    });

    it('formats platform-independent aria-keyshortcuts values', () => {
      expect(formatAriaKeyShortcuts('Mod+K')).toBe('Control+K Meta+K');
      expect(formatAriaKeyShortcuts('Mod+Enter')).toBe('Control+Enter Meta+Enter');
      expect(formatAriaKeyShortcuts('Alt+O')).toBe('Alt+O');
      expect(formatAriaKeyShortcuts('/')).toBe('/');
      expect(formatAriaKeyShortcuts('?')).toBe('?');
      expect(formatAriaKeyShortcuts('Escape')).toBe('Escape');
      expect(formatAriaKeyShortcuts('g 1')).toBe('');
      expect(isReservedCombination('Alt+ArrowLeft')).toBe(true);
      expect(isReservedCombination('Alt+ArrowRight')).toBe(true);
    });
  });

  describe('single-key switch-off (WCAG 2.1 SC 2.1.4)', () => {
    it('classifies single printable keys and sequences starting with one as single-key', () => {
      expect(isSingleKeyShortcut('?')).toBe(true);
      expect(isSingleKeyShortcut('/')).toBe(true);
      expect(isSingleKeyShortcut('[')).toBe(true);
      expect(isSingleKeyShortcut('c')).toBe(true);
      expect(isSingleKeyShortcut('1')).toBe(true);
      expect(isSingleKeyShortcut('g 2')).toBe(true);

      expect(isSingleKeyShortcut('Mod+K')).toBe(false);
      expect(isSingleKeyShortcut('Mod+Enter')).toBe(false);
      expect(isSingleKeyShortcut('Alt+O')).toBe(false);
      expect(isSingleKeyShortcut('Escape')).toBe(false);
      expect(isSingleKeyShortcut('Ctrl+ArrowLeft')).toBe(false);
    });

    it('suppresses firing, hint and aria-keyshortcuts for single-key bindings when off', () => {
      const help = vi.fn();
      const palette = vi.fn();
      registerShortcut({
        id: 'global.help',
        scope: 'global',
        keys: '?',
        labelKey: 'shortcut.help',
        handler: help,
      });
      registerShortcut({
        id: 'global.palette',
        scope: 'global',
        keys: 'Mod+K',
        labelKey: 'shortcut.palette',
        handler: palette,
      });

      setSingleKeyShortcutsEnabled(false);

      dispatchKey(document.body, { key: '?', code: 'Slash', shiftKey: true });
      dispatchKey(document.body, { key: 'k', code: 'KeyK', ctrlKey: true });

      expect(help).not.toHaveBeenCalled();
      expect(palette).toHaveBeenCalledTimes(1);
      expect(shortcutDisplayFor('global.help', false)).toBeNull();
      expect(shortcutDisplayFor('global.palette', false)).toEqual({
        hint: 'Ctrl+K',
        ariaKeyShortcuts: 'Control+K Meta+K',
      });
    });
  });

  describe('sequences (go to a lens)', () => {
    it('fires sequence binding on g followed by digit within the window', () => {
      vi.useFakeTimers();
      const goProjects = vi.fn();
      registerShortcut({
        id: 'nav.lens.3',
        scope: 'global',
        keys: 'g 3',
        labelKey: 'project.explorer.title',
        handler: goProjects,
      });

      dispatchKey(document.body, { key: 'g', code: 'KeyG' });
      vi.advanceTimersByTime(200);
      dispatchKey(document.body, { key: '3', code: 'Digit3' });

      expect(goProjects).toHaveBeenCalledTimes(1);
    });

    it('cancels a pending sequence after timeout or Escape', () => {
      vi.useFakeTimers();
      const goProjects = vi.fn();
      registerShortcut({
        id: 'nav.lens.3',
        scope: 'global',
        keys: 'g 3',
        labelKey: 'project.explorer.title',
        handler: goProjects,
      });

      dispatchKey(document.body, { key: 'g', code: 'KeyG' });
      vi.advanceTimersByTime(2000);
      dispatchKey(document.body, { key: '3', code: 'Digit3' });
      expect(goProjects).not.toHaveBeenCalled();

      dispatchKey(document.body, { key: 'g', code: 'KeyG' });
      dispatchKey(document.body, { key: 'Escape', code: 'Escape' });
      dispatchKey(document.body, { key: '3', code: 'Digit3' });
      expect(goProjects).not.toHaveBeenCalled();
    });

    it('does not dispatch a global g sequence while a dialog-scope binding is active', () => {
      const goProjects = vi.fn();
      const closeDialog = vi.fn();
      registerShortcut({
        id: 'nav.lens.3',
        scope: 'global',
        keys: 'g 3',
        labelKey: 'project.explorer.title',
        handler: goProjects,
      });
      registerShortcut({
        id: 'dialog.escape',
        scope: 'dialog',
        keys: 'Escape',
        labelKey: 'shortcuts.action.close',
        handler: closeDialog,
      });

      dispatchKey(document.body, { key: 'g', code: 'KeyG' });
      dispatchKey(document.body, { key: '3', code: 'Digit3' });
      expect(goProjects).not.toHaveBeenCalled();
    });

    it('cancels a pending g sequence when focus enters a text field', () => {
      const goProjects = vi.fn();
      registerShortcut({
        id: 'nav.lens.3',
        scope: 'global',
        keys: 'g 3',
        labelKey: 'project.explorer.title',
        handler: goProjects,
      });
      const input = document.createElement('input');
      document.body.appendChild(input);

      dispatchKey(document.body, { key: 'g', code: 'KeyG' });
      input.focus();
      document.body.focus();
      dispatchKey(document.body, { key: '3', code: 'Digit3' });
      expect(goProjects).not.toHaveBeenCalled();
    });

    it('completes a pending global g sequence before a sheet-level digit binding', () => {
      const goProjects = vi.fn();
      const pickOption = vi.fn();
      registerShortcut({
        id: 'nav.lens.3',
        scope: 'global',
        keys: 'g 3',
        labelKey: 'project.explorer.title',
        handler: goProjects,
      });
      registerShortcut({
        id: 'decision.pick.3',
        scope: 'sheet',
        keys: '3',
        labelKey: 'shortcuts.action.pick_option',
        handler: pickOption,
      });

      dispatchKey(document.body, { key: 'g', code: 'KeyG' });
      dispatchKey(document.body, { key: '3', code: 'Digit3' });
      expect(goProjects).toHaveBeenCalledTimes(1);
      expect(pickOption).not.toHaveBeenCalled();
    });

    it('ends a pending g when another scope takes the next key', () => {
      const goProjects = vi.fn();
      const openHelp = vi.fn();
      registerShortcut({
        id: 'nav.lens.3',
        scope: 'global',
        keys: 'g 3',
        labelKey: 'project.explorer.title',
        handler: goProjects,
      });
      registerShortcut({
        id: 'lens.column_next',
        scope: 'lens',
        keys: ']',
        labelKey: 'shortcuts.action.column_next',
        handler: openHelp,
      });

      dispatchKey(document.body, { key: 'g', code: 'KeyG' });
      dispatchKey(document.body, { key: ']', code: 'BracketRight' });
      // The lens took the key between; the digit is a key of its own again.
      dispatchKey(document.body, { key: '3', code: 'Digit3' });

      expect(openHelp).toHaveBeenCalledTimes(1);
      expect(goProjects).not.toHaveBeenCalled();
    });

    it('ends a pending g when a key of the same scope is taken between (WC-257)', () => {
      const goProjects = vi.fn();
      const openHelp = vi.fn();
      registerShortcut({
        id: 'nav.lens.3',
        scope: 'global',
        keys: 'g 3',
        labelKey: 'project.explorer.title',
        handler: goProjects,
      });
      registerShortcut({
        id: 'global.help',
        scope: 'global',
        keys: '?',
        labelKey: 'shortcut.help',
        handler: openHelp,
      });

      dispatchKey(document.body, { key: 'g', code: 'KeyG' });
      dispatchKey(document.body, { key: '?', code: 'Slash', shiftKey: true });
      // The help took the key between; the digit is a key of its own again.
      dispatchKey(document.body, { key: '3', code: 'Digit3' });

      expect(openHelp).toHaveBeenCalledTimes(1);
      expect(goProjects).not.toHaveBeenCalled();
    });

    it('allows Escape from inside text fields', () => {
      const close = vi.fn();
      registerShortcut({
        id: 'dialog.escape',
        scope: 'dialog',
        keys: 'Escape',
        labelKey: 'shortcuts.action.close',
        handler: close,
      });
      const input = document.createElement('input');
      document.body.appendChild(input);

      dispatchKey(input, { key: 'Escape', code: 'Escape' });
      expect(close).toHaveBeenCalledTimes(1);
    });

    it('rejects Mod+[ and Mod+] by expanding Mod to both Ctrl and Meta while permitting bare and Ctrl brackets', () => {
      expect(isReservedCombination('Mod+[')).toBe(true);
      expect(isReservedCombination('Mod+]')).toBe(true);
      expect(isReservedCombination('[')).toBe(false);
      expect(isReservedCombination(']')).toBe(false);
      expect(isReservedCombination('Ctrl+[')).toBe(false);
      expect(isReservedCombination('Ctrl+]')).toBe(false);
    });
  });

  describe('disabled acts', () => {
    it('moves focus to a disabled control instead of invoking its handler', () => {
      const handler = vi.fn();
      const button = document.createElement('button');
      button.setAttribute('aria-disabled', 'true');
      document.body.appendChild(button);

      registerShortcut({
        id: 'lens.create',
        scope: 'lens',
        keys: 'c',
        labelKey: 'shortcut.create',
        element: () => button,
        handler,
      });

      dispatchKey(document.body, { key: 'c', code: 'KeyC' });
      expect(handler).not.toHaveBeenCalled();
      expect(document.activeElement).toBe(button);
    });
  });
});
