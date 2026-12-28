/**
 * Copies a value to the clipboard.
 *
 * The runtime serves the app over loopback, or over HTTPS in the network, so the browser always
 * offers its clipboard; it can still refuse the permission.
 *
 * @param text the value to copy
 * @returns whether the browser copied it
 */
export async function copyToClipboard(text: string): Promise<boolean> {
  try {
    await navigator.clipboard.writeText(text);
    return true;
  } catch {
    return false;
  }
}
