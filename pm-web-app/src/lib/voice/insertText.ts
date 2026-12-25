/**
 * Puts dictated text into a field as if it was typed (PM-WF-24): at the cursor or over the
 * selection, undoable where the browser can, and announced by the field's own `input` event.
 */

/** The field's documented command to type a text; it is the one way that keeps the undo history. */
type TypeCommand = (command: 'insertText', showUi: false, text: string) => boolean;

/** What a text follows without a space: a space, an opening bracket or quote, a script without them. */
const JOINS_AFTER =
  /[\s([{"'„“«\p{Script=Han}\p{Script=Hiragana}\p{Script=Katakana}\p{Script=Thai}]$/u;

/** What a text is parted from by a space: a word of a script that parts its words. */
const PARTED_BEFORE =
  /^(?![\p{Script=Han}\p{Script=Hiragana}\p{Script=Katakana}\p{Script=Thai}])[\p{L}\p{N}]/u;

/**
 * @param field the text area
 * @param text the dictated text
 * @returns the text with the spaces that keep its words apart from the ones around the cursor
 */
function apart(field: HTMLTextAreaElement, text: string): string {
  const before = field.value.slice(0, field.selectionStart);
  const after = field.value.slice(field.selectionEnd);
  const lead = before === '' || JOINS_AFTER.test(before) ? '' : ' ';
  return `${lead}${text}${PARTED_BEFORE.test(after) ? ' ' : ''}`;
}

/**
 * @param field the text area, which keeps its cursor also while it has no focus
 * @param text the text; it is inserted as text and never read as markup
 */
export function insertText(field: HTMLTextAreaElement, text: string): void {
  const typed = apart(field, text);
  const page = field.ownerDocument;
  const focused = page.activeElement;
  field.focus();
  // The command types into whatever holds the focus, so it is used only once the field has it.
  const typeIn =
    page.activeElement === field
      ? (page as unknown as { execCommand?: TypeCommand }).execCommand
      : undefined;
  if (typeIn?.call(page, 'insertText', false, typed) !== true) {
    field.setRangeText(typed, field.selectionStart, field.selectionEnd, 'end');
    field.dispatchEvent(
      new InputEvent('input', { bubbles: true, inputType: 'insertText', data: typed }),
    );
  }
  // An operator who went on elsewhere while the text was made stays there: the next key belongs to
  // the control they are at, never to the field the text came into.
  if (focused instanceof HTMLElement && focused !== page.body && focused !== field) {
    focused.focus();
  }
}
