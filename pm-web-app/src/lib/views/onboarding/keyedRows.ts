/** One row of a list the runtime serves, with the key its place in the list is kept by. */
export interface KeyedRow<T> {
  /** The row as it was served. */
  row: T;
  /** The key of the row, unique within its list. */
  key: string;
}

/**
 * The rows of a list with a key each: the row's own id where it carries one, and a key from its
 * place where it carries none or repeats another row's. A list is then never keyed by the identity
 * of an object, which changes with every read of the state, and two rows never share a key, which
 * the each block refuses.
 *
 * @param rows the rows as served
 * @param idOf the id of a row, where it has one
 * @returns the rows with their keys, in the served order
 */
export function keyedRows<T>(
  rows: readonly T[],
  idOf: (row: T) => string | number | undefined | null,
): KeyedRow<T>[] {
  const taken = new Set<string>();
  return rows.map((row, place) => {
    const id = idOf(row);
    const own = id === undefined || id === null || id === '' ? '' : String(id);
    const key = own !== '' && !taken.has(`id:${own}`) ? `id:${own}` : `place:${place}`;
    taken.add(key);
    return { row, key };
  });
}
