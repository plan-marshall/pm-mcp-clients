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
