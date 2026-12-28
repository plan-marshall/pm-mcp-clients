/**
 * Shortens a value in its middle, keeping both ends readable.
 *
 * A crumb on a phone has one row: an end ellipsis would hide the tail of an id, which is the part
 * that tells two ids apart, so the head and the tail both stay and one ellipsis stands between
 * them.
 *
 * @param value the value to shorten
 * @param maxLength the longest result, ellipsis included
 * @returns the value while it fits, otherwise its head and tail around one ellipsis
 */
export function shortenMiddle(value: string, maxLength: number): string {
  if (maxLength <= 0) {
    return '';
  }
  if (value.length <= maxLength) {
    return value;
  }
  const kept = Math.max(0, maxLength - 1);
  const head = Math.ceil(kept / 2);
  const tail = kept - head;
  return `${value.slice(0, head)}…${value.slice(value.length - tail)}`;
}

/** A path in the two parts its shortened form is drawn from. */
export interface PathParts {
  /** The directories, without the separator before the name; empty for a bare file name. */
  head: string;
  /** The last segment with the separator before it, which is the part that tells two files apart. */
  name: string;
}

/**
 * Splits a path so that it can be shortened in its middle and keep the file name.
 *
 * The two parts are drawn side by side (`.path-text` of `base.css`): the directories give way with
 * an ellipsis at their end, the name stays, and the result reads `pm-relay/src/…/Transport.java`
 * at every width, where an end ellipsis would lose the name (`plan-view.adoc#changes`). The parts
 * joined are the path again, so copying the text gives the whole path.
 *
 * @param path the path, as plain text
 * @returns the directories and the name; a path that ends in a separator keeps its last directory
 *   as the name
 */
export function splitPath(path: string): PathParts {
  const end = path.endsWith('/') ? path.length - 2 : path.length - 1;
  const cut = path.lastIndexOf('/', end);
  if (cut <= 0) {
    return { head: '', name: path };
  }
  return { head: path.slice(0, cut), name: path.slice(cut) };
}
