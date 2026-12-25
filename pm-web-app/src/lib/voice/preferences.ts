/**
 * How this browser dictates (PM-WF-24): the method it chose among the allowed ones and the language
 * the operator dictates in. Both are kept in this browser's storage like the theme and are never
 * sent to the machine as a setting.
 */

import { writable, type Readable } from 'svelte/store';
import { SPEECH_METHODS, type SpeechMethodName } from '../views/onboarding/speech';
import { SPOKEN_LANGUAGES } from './languages';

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

/** @param key a storage key @returns what this browser keeps under it, or `null` */
function stored(key: string): string | null {
  try {
    return typeof window === 'undefined' ? null : window.localStorage.getItem(key);
  } catch {
    return null;
  }
}

/** Keeps a value; a storage that refuses it leaves the choice for this visit only. */
function keep(key: string, value: string): void {
  try {
    window.localStorage.setItem(key, value);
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
