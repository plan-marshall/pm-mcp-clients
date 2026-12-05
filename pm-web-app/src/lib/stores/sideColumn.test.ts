import { describe, it, expect } from 'vitest';
import { get } from 'svelte/store';
import { registerSideColumn, sideColumnStore } from './sideColumn';

/**
 * The templates report the side columns they draw, so the shell can tell a hosted chat from a route
 * that merely carries `?chat=open` (`navigation.blade`'s side columns).
 */
describe('sideColumnStore', () => {
  it('reports no side column before any template draws one', () => {
    expect(get(sideColumnStore)).toEqual({ shown: 0, taken: 0 });
  });

  it('counts a drawn column and the columns that take the space', () => {
    const docked = registerSideColumn({ taken: false });
    expect(get(sideColumnStore)).toEqual({ shown: 1, taken: 0 });

    const taken = registerSideColumn({ taken: true });
    expect(get(sideColumnStore)).toEqual({ shown: 2, taken: 1 });

    taken();
    docked();
    expect(get(sideColumnStore)).toEqual({ shown: 0, taken: 0 });
  });

  it('withdraws only the report its cleanup owns', () => {
    const first = registerSideColumn({ taken: true });
    const second = registerSideColumn({ taken: true });

    first();
    expect(get(sideColumnStore)).toEqual({ shown: 1, taken: 1 });

    second();
    expect(get(sideColumnStore)).toEqual({ shown: 0, taken: 0 });
  });
});
