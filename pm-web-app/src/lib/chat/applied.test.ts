import { describe, expect, it } from 'vitest';
import { firstTelling, forgetTelling } from './applied';

describe('the applied proposals a view was told about', () => {
  it('tells of an applied proposal once, whichever mount asks', () => {
    expect(firstTelling('C-told-1', 'T-0002')).toBe(true);
    expect(firstTelling('C-told-1', 'T-0002')).toBe(false);
  });

  it('keeps the proposals of another chat and of another turn apart', () => {
    expect(firstTelling('C-told-2', 'T-0002')).toBe(true);
    expect(firstTelling('C-told-3', 'T-0002')).toBe(true);
    expect(firstTelling('C-told-2', 'T-0004')).toBe(true);
  });

  it('tells again of a proposal that was seen not applied in between', () => {
    expect(firstTelling('C-told-4', 'T-0002')).toBe(true);

    forgetTelling('C-told-4', 'T-0002');

    expect(firstTelling('C-told-4', 'T-0002')).toBe(true);
  });
});
