import { describe, it, expect } from 'vitest';
import { shortenMiddle, splitPath } from './shortenMiddle';

/**
 * `shortenMiddle`: the whole value while it fits, and otherwise the head and the tail around one
 * ellipsis, so the two ends of an id stay readable where an end-ellipsis would hide the tail.
 */

describe('shortenMiddle', () => {
  it('keeps a value that fits', () => {
    expect(shortenMiddle('short', 10)).toBe('short');
  });

  it('keeps the head and the tail around one ellipsis', () => {
    expect(shortenMiddle('plan-marshall/relay@36e3fc5c', 15)).toBe('plan-ma…6e3fc5c');
  });

  it('never returns more characters than the limit', () => {
    expect(shortenMiddle('plan-marshall/relay@36e3fc5c', 15)).toHaveLength(15);
  });

  it('returns the ellipsis alone when there is no room for either end', () => {
    expect(shortenMiddle('plan-marshall', 1)).toBe('…');
  });

  it('returns nothing when the limit leaves no room at all', () => {
    expect(shortenMiddle('plan-marshall', 0)).toBe('');
  });
});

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
