/**
 * The languages an operator can say to dictate in (PM-WF-24), as ISO 639-1 codes: the languages of
 * the interface first, then the others by their own names.
 */

const INTERFACE_LANGUAGES = ['en', 'de'];

const OTHER_LANGUAGES = [
  'ar',
  'bg',
  'ca',
  'cs',
  'da',
  'el',
  'es',
  'et',
  'fi',
  'fr',
  'he',
  'hi',
  'hr',
  'hu',
  'id',
  'it',
  'ja',
  'ko',
  'lt',
  'lv',
  'nl',
  'no',
  'pl',
  'pt',
  'ro',
  'ru',
  'sk',
  'sl',
  'sr',
  'sv',
  'th',
  'tr',
  'uk',
  'vi',
  'zh',
];

/**
 * @param code a language code
 * @returns the language's name in that language, its first letter a capital
 */
export function ownNameOf(code: string): string {
  const name = new Intl.DisplayNames([code], { type: 'language' }).of(code) ?? code;
  return name.charAt(0).toLocaleUpperCase(code) + name.slice(1);
}

/** Every language that can be chosen, in the order the choice lists them. */
export const SPOKEN_LANGUAGES: readonly string[] = [
  ...INTERFACE_LANGUAGES,
  ...OTHER_LANGUAGES.toSorted((a, b) => ownNameOf(a).localeCompare(ownNameOf(b), 'en')),
];
