import { describe, expect, it } from 'vitest';
import { acceptOnItsWay, firstTelling, forgetTelling, foundApplied } from './applied';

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

  it('tells nothing of a proposal a chat found applied when it opened', () => {
    foundApplied('C-told-5', 'T-0002');

    expect(firstTelling('C-told-5', 'T-0002')).toBe(false);
  });

  it('leaves the telling to the answer of an accept that is on its way', () => {
    const answered = acceptOnItsWay('C-told-6', 'T-0002');
    foundApplied('C-told-6', 'T-0002');
    answered();

    expect(firstTelling('C-told-6', 'T-0002')).toBe(true);
    expect(firstTelling('C-told-6', 'T-0002')).toBe(false);
  });

  it('keeps an accept on its way until each of two accepts was answered', () => {
    const first = acceptOnItsWay('C-told-7', 'T-0002');
    const second = acceptOnItsWay('C-told-7', 'T-0002');
    first();
    first();
    foundApplied('C-told-7', 'T-0002');
    second();

    expect(firstTelling('C-told-7', 'T-0002')).toBe(true);
  });

  it('tells again of a proposal that was seen not applied in between', () => {
    expect(firstTelling('C-told-4', 'T-0002')).toBe(true);

    forgetTelling('C-told-4', 'T-0002');

    expect(firstTelling('C-told-4', 'T-0002')).toBe(true);
  });
});
