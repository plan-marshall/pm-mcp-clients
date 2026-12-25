import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { insertText } from './insertText';

describe('inserting a dictated text (PM-WF-24)', () => {
  let field: HTMLTextAreaElement;

  beforeEach(() => {
    field = document.createElement('textarea');
    document.body.append(field);
  });

  afterEach(() => {
    document.body.replaceChildren();
    Reflect.deleteProperty(document, 'execCommand');
  });

  function put(before: string, after: string, text: string): string {
    field.value = before + after;
    field.setSelectionRange(before.length, before.length);
    insertText(field, text);
    return field.value;
  }

  it.each([
    ['', '', 'One.', 'One.'],
    ['One.', '', 'Two.', 'One. Two.'],
    ['One. ', '', 'Two.', 'One. Two.'],
    ['One.\n', '', 'Two.', 'One.\nTwo.'],
    ['Fix (', ')', 'now', 'Fix (now)'],
    ['Fix', ' the relay', 'now', 'Fix now the relay'],
    ['', 'the relay', 'Fix', 'Fix the relay'],
    ['Fix the relay', ', please', 'now', 'Fix the relay now, please'],
    ['再試行', 'する', '追加', '再試行追加する'],
  ])('puts words between "%s" and "%s" apart', (before, after, text, expected) => {
    expect(put(before, after, text)).toBe(expected);
  });

  it('types it with the command that can be undone, where the browser has it', () => {
    const typed = vi.fn(() => true);
    Object.defineProperty(document, 'execCommand', { value: typed, configurable: true });
    const oninput = vi.fn();
    field.addEventListener('input', oninput);

    put('', '', 'One.');

    expect(typed).toHaveBeenCalledExactlyOnceWith('insertText', false, 'One.');
    // The command raises the event itself; a second one would count the text twice.
    expect(oninput).not.toHaveBeenCalled();
  });

  it('raises the input event of the field where the command is refused', () => {
    Object.defineProperty(document, 'execCommand', { value: () => false, configurable: true });
    const oninput = vi.fn();
    field.addEventListener('input', oninput);

    expect(put('', '', 'One.')).toBe('One.');

    expect(oninput).toHaveBeenCalledOnce();
  });

  it('leaves an operator who went on in another field there', () => {
    const other = document.createElement('input');
    document.body.append(other);
    other.focus();

    put('', '', 'One.');

    expect(other).toHaveFocus();
  });
});
