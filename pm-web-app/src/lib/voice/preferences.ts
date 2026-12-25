/**
 * How this browser dictates (PM-WF-24): the method it chose among the allowed ones and the language
 * the operator dictates in. Both are kept in this browser's storage like the theme and are never
 * sent to the machine as a setting.
 */

import { writable, type Readable } from 'svelte/store';
import type { Locale } from '../i18n';
import { SPEECH_METHODS, type SpeechMethodName } from '../views/onboarding/speech';

/** The storage key of the chosen method. */
export const VOICE_METHOD_KEY = 'pm_voice_method';

/** The storage key of the chosen language. */
export const VOICE_LANGUAGE_KEY = 'pm_voice_language';

/** The choice that keeps the microphone out of every field; the default. */
export const VOICE_OFF = 'off';

/** What a browser can choose: one method, or none. */
export type VoiceChoice = SpeechMethodName | typeof VOICE_OFF;

/** The language choice that names none: the method detects it. The default. */
export const LANGUAGE_DETECTED = '';

/**
 * The languages of the interface; the choice lists them first. ISO 639-1 codes, like the others. A
 * locale the app gains does not compile until it stands here.
 */
const INTERFACE_LANGUAGES = Object.keys({ en: true, de: true } satisfies Record<Locale, true>);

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

/** @param key a storage key @returns what this browser keeps under it, or `null` */
function stored(key: string): string | null {
  try {
    return globalThis.localStorage?.getItem(key) ?? null;
  } catch {
    return null;
  }
}

/** Keeps a value; a storage that refuses it leaves the choice for this visit only. */
function keep(key: string, value: string): void {
  try {
    globalThis.localStorage.setItem(key, value);
  } catch {
    // The choice still applies for this visit.
  }
}

/** @returns the method this browser chose; `off` where it chose none this app knows */
export function readVoiceMethod(): VoiceChoice {
  const value = stored(VOICE_METHOD_KEY);
  return SPEECH_METHODS.find((method) => method === value) ?? VOICE_OFF;
}

/** @returns the language this browser chose; the detected one where it chose none this app knows */
export function readVoiceLanguage(): string {
  const value = stored(VOICE_LANGUAGE_KEY);
  return SPOKEN_LANGUAGES.find((language) => language === value) ?? LANGUAGE_DETECTED;
}

const method = writable<VoiceChoice>(readVoiceMethod());
const language = writable<string>(readVoiceLanguage());

/** The method this browser chose. It stays chosen while the machine withdraws it. */
export const voiceMethodStore: Readable<VoiceChoice> = method;

/** The language the operator dictates in, or the empty text where it is detected. */
export const voiceLanguageStore: Readable<string> = language;

/** @param choice the method to dictate with, or `off` */
export function chooseVoiceMethod(choice: VoiceChoice): void {
  method.set(choice);
  keep(VOICE_METHOD_KEY, choice);
}

/** @param choice the language to dictate in, or the empty text to have it detected */
export function chooseVoiceLanguage(choice: string): void {
  language.set(choice);
  keep(VOICE_LANGUAGE_KEY, choice);
}
