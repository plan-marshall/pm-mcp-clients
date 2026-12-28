import { describe, it, expect } from 'vitest';
import { splitPath } from './shortenMiddle';

/**
 * `splitPath` (WR2-006, WR2-160): a path in two parts, so the directories give way and the file
 * name stays (`plan-view.adoc#changes`: `pm-relay/src/test/java/…/TransportTest.java`).
 */
describe('splitPath', () => {
  it('keeps the file name with its separator apart from the directories', () => {
    expect(splitPath('pm-relay/src/test/java/TransportTest.java')).toEqual({
      head: 'pm-relay/src/test/java',
      name: '/TransportTest.java',
    });
  });

  it('gives a path without a directory as its name alone', () => {
    expect(splitPath('pom.xml')).toEqual({ head: '', name: 'pom.xml' });
  });

  it('keeps the last directory of a path that ends in a separator', () => {
    expect(splitPath('doc/design/')).toEqual({ head: 'doc', name: '/design/' });
  });

  it('loses no character of the path', () => {
    const path = '/abs/dir/file.txt';
    const { head, name } = splitPath(path);

    expect(head + name).toBe(path);
  });
});
