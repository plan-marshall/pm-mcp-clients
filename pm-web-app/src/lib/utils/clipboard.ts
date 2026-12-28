/**
 * Copies a value, with the fallback the browser offers outside a secure context.
 *
 * `navigator.clipboard` exists only in a secure context, and the app is also opened over plain
 * HTTP on the machine's LAN address. The selection-based copy is the one that still works there,
 * so a phone gets a working control instead of nothing.
 *
 * @param text the value to copy
 * @returns whether either path copied
 */
export async function copyToClipboard(text: string): Promise<boolean> {
  try {
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(text);
      return true;
    }
  } catch {
    // A refused or missing permission falls through to the selection-based copy.
  }
  return copyBySelection(text);
}

/**
 * @param text the value to copy
 * @returns whether the browser copied the selected text
 */
function copyBySelection(text: string): boolean {
  const focused = document.activeElement;
  const field = document.createElement('textarea');
  field.value = text;
  field.setAttribute('readonly', '');
  field.style.position = 'fixed';
  field.style.opacity = '0';
  document.body.appendChild(field);
  field.select();
  try {
    return document.execCommand('copy');
  } catch {
    return false;
  } finally {
    field.remove();
    // Selecting the field took the focus; the control the person used gets it back.
    if (focused instanceof HTMLElement) focused.focus({ preventScroll: true });
  }
}
