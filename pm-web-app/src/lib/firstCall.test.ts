import { describe, it, expect, beforeEach } from 'vitest';
import { askedAtFirstCall } from './firstCall';

/** What the first call asks (entry.adoc, The First Call): only what the browser does not keep. */
describe('askedAtFirstCall', () => {
  beforeEach(() => localStorage.clear());

  it.each([
    ['neither value', {}, { theme: true, language: true }],
    ['its theme only', { pm_theme: 'dark' }, { theme: false, language: true }],
    ['its language only', { pm_locale: 'de' }, { theme: true, language: false }],
    ['both values', { pm_theme: 'system', pm_locale: 'en' }, null],
    [
      'two values that name nothing',
      { pm_theme: 'sepia', pm_locale: 'fr' },
      { theme: true, language: true },
    ],
  ])('of a browser that keeps %s', (_case, kept, asked) => {
    for (const [key, value] of Object.entries(kept)) localStorage.setItem(key, value);

    expect(askedAtFirstCall()).toEqual(asked);
  });
});
