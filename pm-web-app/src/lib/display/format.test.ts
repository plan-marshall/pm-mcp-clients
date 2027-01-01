import { describe, it, expect, beforeEach } from 'vitest';
import { get } from 'svelte/store';
import {
  currentLocale,
  messagesStore,
  persistCatalogue,
  setCatalogueVersion,
  setLocale,
} from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import {
  dayOf,
  formatBytes,
  formatPercent,
  formatDay,
  formatDuration,
  formatLastUsed,
  formatSplit,
  formatTime,
  formatTokens,
  isTodayClock,
} from './format';

/**
 * The tables of `doc/design/shared/texts-and-languages.adoc`: one row per example the design
 * states, in both interface languages.
 *
 * Every instant is built from local time, because the rule shows local time: a test that pinned a
 * `Z` literal would pass in one timezone and fail in the next.
 */

/** A fixed local noon, so "today", "yesterday" and the age rows are stable. */
const NOW = new Date(2026, 9, 16, 12, 0, 0);

/**
 * @param month the month, 1-based
 * @param day the day of the month
 * @param hour the hour of the day
 * @param minute the minute
 * @param second the second
 * @returns the instant as the runtime sends it, an ISO string
 */
function at(month: number, day: number, hour: number, minute: number, second = 0): string {
  return new Date(2026, month - 1, day, hour, minute, second).toISOString();
}

/**
 * Puts one catalogue in place for a test.
 *
 * The words and the unit marks of a time are catalogue texts (`common.time.*`), so a test that
 * pins them proves the pack is read: an override changes what the formatter says, which a word
 * written in code could never follow.
 *
 * @param locale the interface locale
 * @param overrides the entries this test changes
 */
function useCatalogue(locale: 'de' | 'en', overrides: Record<string, string> = {}): void {
  currentLocale.set(locale);
  messagesStore.set({ ...loadMessages(locale), ...overrides });
}

/**
 * Renders one value in both interface languages, each against its own catalogue.
 *
 * The formatter reads the catalogue of the locale it is given, so the test puts that locale's pack
 * in place before asking for it.
 *
 * @param render the formatter call, given the locale
 * @param english the text the English pack yields
 * @param german the text the German pack yields
 */
function expectBothLocales(
  render: (locale: 'de' | 'en') => string,
  english: string,
  german: string,
): void {
  useCatalogue('en');
  expect(render('en')).toBe(english);
  useCatalogue('de');
  expect(render('de')).toBe(german);
}

describe('formatLastUsed', () => {
  beforeEach(() => {
    useCatalogue('en');
  });

  it('renders a moment of today as its clock and an older one as its age', () => {
    expectBothLocales(
      (locale) => formatLastUsed(at(10, 16, 11, 25), locale, NOW),
      '11:25',
      '11:25',
    );
    expectBothLocales(
      (locale) => formatLastUsed(at(10, 7, 12, 0), locale, NOW),
      '9 d ago',
      'vor 9 T',
    );
  });

  it('keeps a future moment of today off the clock wording', () => {
    const future = at(10, 16, 13, 0);
    expect(isTodayClock(future, NOW)).toBe(false);
    expect(isTodayClock(at(10, 16, 11, 25), NOW)).toBe(true);
    expectBothLocales((locale) => formatLastUsed(future, locale, NOW), 'just now', 'gerade eben');
  });
});

describe('formatTime', () => {
  beforeEach(() => {
    useCatalogue('en');
  });

  describe('relative', () => {
    // Exact elapsed intervals: a calendar date would span a daylight-saving switch in some zone.
    const daysBeforeNow = (days: number) =>
      new Date(NOW.getTime() - days * 86_400_000).toISOString();

    it.each([
      ['days', at(10, 7, 12, 0), '9 d ago', 'vor 9 T'],
      ['months', at(7, 16, 12, 0), '3 months ago', 'vor 3 Monaten'],
      ['last month at 30 days', daysBeforeNow(30), 'last month', 'letzten Monat'],
      ['last month at 59 days', daysBeforeNow(59), 'last month', 'letzten Monat'],
    ])('renders %s', (_label, iso, english, german) => {
      expectBothLocales((locale) => formatTime(iso, 'relative', locale, NOW), english, german);
    });

    it('renders a moment of today with the since form the design names', () => {
      expectBothLocales(
        (locale) => formatTime(at(10, 16, 11, 25), 'relative', locale, NOW),
        'since 11:25',
        'seit 11:25',
      );
    });

    it('renders a moment of today that has not happened yet as just now', () => {
      // A clock ahead of "now" is a start that has not begun: it has no since form.
      expectBothLocales(
        (locale) => formatTime(at(10, 16, 12, 30), 'relative', locale, NOW),
        'just now',
        'gerade eben',
      );
    });

    it('renders the age in the unit that distance has when the moment is not today', () => {
      // The same distances, read across midnight: not today, so the age applies.
      const justAfterMidnight = new Date(2026, 9, 17, 0, 0, 30);
      expectBothLocales(
        (locale) => formatTime(at(10, 16, 23, 59, 50), 'relative', locale, justAfterMidnight),
        'just now',
        'gerade eben',
      );
      const halfAnHourLater = new Date(2026, 9, 17, 0, 30, 0);
      expectBothLocales(
        (locale) => formatTime(at(10, 16, 23, 55), 'relative', locale, halfAnHourLater),
        '35 min ago',
        'vor 35 min',
      );
      expectBothLocales(
        (locale) => formatTime(at(10, 16, 22, 30), 'relative', locale, halfAnHourLater),
        '2 h ago',
        'vor 2 h',
      );
    });

    it('renders a moment of today under a minute ago in the since form', () => {
      expectBothLocales(
        (locale) => formatTime(at(10, 16, 11, 59, 30), 'relative', locale, NOW),
        'since 11:59',
        'seit 11:59',
      );
    });

    it('renders a moment of today under an hour ago in the since form', () => {
      expectBothLocales(
        (locale) => formatTime(at(10, 16, 11, 15), 'relative', locale, NOW),
        'since 11:15',
        'seit 11:15',
      );
    });

    it('renders the age of a moment older than a year in years', () => {
      // 400 days before NOW: the year is the unit the distance has, not the month.
      const moreThanAYearAgo = new Date(2025, 8, 11, 12, 0, 0).toISOString();
      expectBothLocales(
        (locale) => formatTime(moreThanAYearAgo, 'relative', locale, NOW),
        'last year',
        'letztes Jahr',
      );
    });
  });

  describe('short', () => {
    it.each([
      ['today', at(10, 16, 11, 25), 'today 11:25', 'heute 11:25'],
      ['yesterday', at(10, 15, 18, 40), 'yesterday 18:40', 'gestern 18:40'],
      ['within seven days', at(10, 13, 18, 40), 'Tue 18:40', 'Di 18:40'],
      ['before that', at(8, 12, 11, 25), '12 Aug, 11:25', '12. Aug., 11:25'],
    ])('renders %s', (_label, iso, english, german) => {
      expectBothLocales((locale) => formatTime(iso, 'short', locale, NOW), english, german);
    });
  });

  describe('clock', () => {
    it('renders the moment to the second in both languages', () => {
      expectBothLocales(
        (locale) => formatTime(at(10, 16, 11, 25, 3), 'clock', locale, NOW),
        '11:25:03',
        '11:25:03',
      );
    });
  });

  it('renders nothing for a missing or unreadable value', () => {
    expect(formatTime(null, 'short')).toBe('');
    expect(formatTime(undefined, 'relative')).toBe('');
    expect(formatTime('not a date', 'clock')).toBe('');
  });

  describe('the words come from the catalogue', () => {
    it('takes the framing word of an age from the pack', () => {
      useCatalogue('en', { 'common.time.days': '{count} days back' });
      expect(formatTime(at(10, 7, 12, 0), 'relative', 'en', NOW)).toBe('9 days back');
    });

    it('takes the since word from the pack', () => {
      useCatalogue('de', { 'common.time.since': 'seit {time} Uhr' });
      expect(formatTime(at(10, 16, 11, 25), 'relative', 'de', NOW)).toBe('seit 11:25 Uhr');
    });

    it('takes the day words from the pack', () => {
      useCatalogue('en', { 'common.time.today': 'this very day' });
      expect(formatDay(at(10, 16, 11, 25), 'en', NOW)).toBe('this very day');
    });
  });

  describe('formatDay', () => {
    it.each([
      ['today', at(10, 16, 11, 25), 'today', 'heute'],
      ['yesterday', at(10, 15, 18, 40), 'yesterday', 'gestern'],
      ['before that', at(8, 12, 11, 25), '12 Aug', '12. Aug.'],
    ])('renders %s', (_label, iso, english, german) => {
      expectBothLocales((locale) => formatDay(iso, locale, NOW), english, german);
    });

    it.each(['14:02:11', 'not a date', ''])(
      'renders no day for "%s", which is no instant',
      (value) => {
        expectBothLocales((locale) => formatDay(value, locale, NOW), '', '');
      },
    );
  });
});

describe('dayOf', () => {
  it('opens the day of an instant', () => {
    expect(dayOf(at(10, 15, 18, 40))).toEqual(new Date(2026, 9, 15));
  });

  it.each(['14:02:11', 'not a date', '25:99', '', null, undefined])(
    'opens no day for %j, which is no instant',
    (value) => {
      expect(dayOf(value)).toBeNull();
    },
  );
});

describe('formatDuration', () => {
  it.each([
    ['under a minute', 30_000, '30 s', '30 s'],
    ['under an hour', 25 * 60_000, '25 min', '25 min'],
    ['under two days', 130 * 60_000, '2 h 10 min', '2 h 10 min'],
    ['two days or more', (9 * 24 + 1) * 3_600_000, '9 d 1 h', '9 T 1 h'],
  ])('renders %s', (_label, ms, english, german) => {
    expectBothLocales((locale) => formatDuration(ms, locale), english, german);
  });

  it('takes the unit marks from the catalogue', () => {
    useCatalogue('de', { 'common.time.unit.minute': '{count} Min.' });
    expect(formatDuration(25 * 60_000, 'de')).toBe('25 Min.');
  });

  it('renders zero below the first second of a span', () => {
    expectBothLocales((locale) => formatDuration(0, locale), '0 s', '0 s');
    expectBothLocales((locale) => formatDuration(-500, locale), '0 s', '0 s');
  });
});

describe('formatTokens', () => {
  it.each([
    ['below one thousand', 412, false, '412', '412'],
    ['thousands with one decimal', 4200, false, '4.2 k', '4,2 Tsd.'],
    ['whole thousands', 830_000, false, '830 k', '830 Tsd.'],
    ['millions with two decimals', 1_240_000, false, '1.24 M', '1,24 Mio.'],
  ])('renders %s', (_label, count, floor, english, german) => {
    expectBothLocales((locale) => formatTokens(count, floor, locale), english, german);
  });

  it('rounds a floor down at the precision shown', () => {
    expectBothLocales((locale) => formatTokens(412_680, true, locale), '≥ 412 k', '≥ 412 Tsd.');
    expectBothLocales((locale) => formatTokens(4_280, true, locale), '≥ 4.2 k', '≥ 4,2 Tsd.');
    expectBothLocales((locale) => formatTokens(1_249_000, true, locale), '≥ 1.24 M', '≥ 1,24 Mio.');
  });

  it('renders zero for no count', () => {
    expectBothLocales((locale) => formatTokens(0, false, locale), '0', '0');
  });

  it('renders the floor form for a count of zero or less', () => {
    // A floor over no measured record is the floor of nothing, never the exact zero.
    expectBothLocales((locale) => formatTokens(0, true, locale), '≥ 0', '≥ 0');
    expectBothLocales((locale) => formatTokens(-5, true, locale), '≥ 0', '≥ 0');
  });

  it('keeps the figure when the pack carries no template for the unit mark', () => {
    // A first paint that has no catalogue yet must not trade the count for the key's leaf word
    // (texts-and-languages.adoc#numbers: the figure is never hidden for want of a word).
    useCatalogue('en', { 'common.tokens.thousands': 'Thousands' });
    expect(formatTokens(4_200, false, 'en')).toBe('4200');
  });

  it('keeps the floor’s figure when the pack carries no template for the floor word', () => {
    useCatalogue('en', {
      'common.tokens.thousands': 'Thousands',
      'common.tokens.at_least': 'At least',
    });
    expect(formatTokens(4_200, true, 'en')).toBe('≥ 4200');
  });
});

describe('formatSplit', () => {
  it('takes the unit of its total, in both languages', () => {
    expectBothLocales(
      (locale) => formatSplit(412_000, 380_000, 32_000, true, locale),
      '≥ 412 k (≥ 380 k in · ≥ 32 k out)',
      '≥ 412 Tsd. (≥ 380 Tsd. rein · ≥ 32 Tsd. raus)',
    );
    expectBothLocales(
      (locale) => formatSplit(412_000, 380_000, 32_000, false, locale),
      '412 k (380 k in · 32 k out)',
      '412 Tsd. (380 Tsd. rein · 32 Tsd. raus)',
    );
  });

  it('shows every part in the total’s unit, even a part far below it', () => {
    expectBothLocales(
      (locale) => formatSplit(1002, 998, 4, false, locale),
      '1.0 k (1.0 k in · 0.0 k out)',
      '1,0 Tsd. (1,0 Tsd. rein · 0,0 Tsd. raus)',
    );
  });

  it('shows plain numbers when the total is below a thousand', () => {
    expectBothLocales(
      (locale) => formatSplit(412, 380, 32, false, locale),
      '412 (380 in · 32 out)',
      '412 (380 rein · 32 raus)',
    );
  });

  it('leaves the word “tokens” to the label beside it', () => {
    // The plan view, the epic view and the system view each name the figure in their own label;
    // the split repeats no noun of its own (texts-and-languages.adoc, Numbers: Tokens).
    expect(formatSplit(412_000, 380_000, 32_000, false, 'en')).not.toContain('token');
    expect(formatSplit(412_000, 380_000, 32_000, false, 'de')).not.toContain('Token');
  });

  it('keeps every figure when the pack carries no template for the split', () => {
    // The first-paint rule of the unit mark holds for the split's own wrapper too.
    useCatalogue('en', {
      'common.tokens.thousands': 'Thousands',
      'common.tokens.split': 'Split',
    });
    expect(formatSplit(4_200, 4_000, 200, false, 'en')).toBe('4200 (4000 · 200)');
  });
});

describe('the token marks and labels come from the catalogue', () => {
  /**
   * Renders one token form against a pack that overrides the key it must read.
   *
   * The override is what proves the key is read: a mark written in code cannot follow it.
   *
   * @param render the formatter call, given the locale
   * @param englishKey the key the English pack overrides
   * @param englishValue the value the English pack carries for it
   * @param germanKey the key the German pack overrides
   * @param germanValue the value the German pack carries for it
   * @param english the text the overridden English pack yields
   * @param german the text the overridden German pack yields
   */
  function expectTokenForm(
    render: (locale: 'de' | 'en') => string,
    englishKey: string,
    englishValue: string,
    germanKey: string,
    germanValue: string,
    english: string,
    german: string,
  ): void {
    useCatalogue('en', { [englishKey]: englishValue });
    expect(render('en')).toBe(english);
    useCatalogue('de', { [germanKey]: germanValue });
    expect(render('de')).toBe(german);
  }

  it('takes the thousand mark from the pack', () => {
    expectTokenForm(
      (locale) => formatTokens(4200, false, locale),
      'common.tokens.thousands',
      '{value} K',
      'common.tokens.thousands',
      '{value} Taus.',
      '4.2 K',
      '4,2 Taus.',
    );
  });

  it('takes the million mark from the pack', () => {
    expectTokenForm(
      (locale) => formatTokens(1_240_000, false, locale),
      'common.tokens.millions',
      '{value} MM',
      'common.tokens.millions',
      '{value} Mill.',
      '1.24 MM',
      '1,24 Mill.',
    );
  });

  it('takes the split labels from the pack', () => {
    expectTokenForm(
      (locale) => formatSplit(412_000, 380_000, 32_000, false, locale),
      'common.tokens.split',
      '{total} TOK ({in} IN · {out} OUT)',
      'common.tokens.split',
      '{total} WERT ({in} EIN · {out} AUS)',
      '412 k TOK (380 k IN · 32 k OUT)',
      '412 Tsd. WERT (380 Tsd. EIN · 32 Tsd. AUS)',
    );
  });

  it('takes the at-least prefix from the pack', () => {
    expectTokenForm(
      (locale) => formatTokens(412_680, true, locale),
      'common.tokens.at_least',
      'AT LEAST {value}',
      'common.tokens.at_least',
      'MINDESTENS {value}',
      'AT LEAST 412 k',
      'MINDESTENS 412 Tsd.',
    );
  });
});

describe('the locale argument selects the catalogue', () => {
  it('reads the words of the locale it is given, not those of the active catalogue', async () => {
    // A language switch loaded both catalogues before, so a formatter handed the other locale
    // must read that locale's words while the screen stays in the active language.
    setCatalogueVersion('format-locale-test');
    persistCatalogue('de', loadMessages('de'));
    persistCatalogue('en', loadMessages('en'));
    await setLocale('de');
    await setLocale('en');

    expect(get(currentLocale)).toBe('en');
    expect(formatTime(at(10, 7, 12, 0), 'relative', 'de', NOW)).toBe('vor 9 T');
    expect(formatTime(at(10, 7, 12, 0), 'relative', 'en', NOW)).toBe('9 d ago');
  });
});

describe('formatPercent', () => {
  it.each([
    [4, 'en', '4 %'],
    [9.5, 'en', '9.5 %'],
    [9.5, 'de', '9,5 %'],
    [12.34, 'de', '12,3 %'],
    [99.96, 'en', '100 %'],
    [0, 'de', '0 %'],
  ] as const)('renders the share %s in %s', (share, locale, expected) => {
    expect(formatPercent(share, locale)).toBe(expected);
  });
});

describe('formatBytes', () => {
  it.each([
    [512, '512 B'],
    [2048, '2 KB'],
    [412 * 1024 * 1024, '412 MB'],
    [1825361100, '1.7 GB'],
    [1932735283, '1.8 GB'],
    [1073741824, '1 GB'],
    [38 * 1024 * 1024 * 1024, '38 GB'],
  ])('renders %i bytes', (bytes, expected) => {
    expect(formatBytes(bytes)).toBe(expected);
  });

  it('writes the decimal sign of the language, as the tokens beside it do', () => {
    expect(formatBytes(1825361100, 'de')).toBe('1,7 GB');
    expect(formatBytes(1825361100, 'en')).toBe('1.7 GB');
    expect(formatBytes(1073741824, 'de')).toBe('1 GB');
  });
});
