/**
 * Which methods of the speech role this browser can dictate with (PM-WF-24). The machine allows a
 * method and says whether it is available; the browser adds what it can do itself.
 */

import type { SpeechMethodState, SpeechRole } from '../api/client';
import type { ProjectMethods } from '../stores/projectSpeech';
import { SPEECH_METHODS, type SpeechMethodName } from '../views/onboarding/speech';
import { canRecord } from './microphone';
import type { VoiceChoice } from './preferences';
import { canRecognise } from './recognition';

/** The one language a local model that knows English only takes. */
const ENGLISH = 'en';

/** @param method a method @returns whether this browser can feed it */
function browserCan(method: SpeechMethodName): boolean {
  return method === 'browser' ? canRecognise() : canRecord();
}

/**
 * @param role the speech role of the machine's answer, where it was read
 * @returns the methods that can be used now, in the order every list draws them
 */
export function usableMethods(role: SpeechRole | null | undefined): SpeechMethodState[] {
  return SPEECH_METHODS.filter(browserCan).flatMap((name) =>
    (role?.methods ?? []).filter(
      (method) => method.method === name && method.allowed && method.available,
    ),
  );
}

/**
 * @param usable the methods that can be used now
 * @param project what is known of the field's project, `undefined` until it was read
 * @returns those the project allows. Until they are known only the methods the runtime itself checks
 *     are left: the browser's own recognition asks it nothing.
 */
export function allowedByProject(
  usable: readonly SpeechMethodState[],
  project: ProjectMethods | undefined,
): SpeechMethodState[] {
  return usable.filter(({ method }) => {
    if (project === 'machine') return true;
    if (project === undefined || project === 'unread') return method !== 'browser';
    return project.includes(method);
  });
}

/**
 * @param usable the methods that can be used now
 * @param choice what this browser chose
 * @returns the chosen method, or `null` where it is off or cannot be used now. A choice that was
 *     withdrawn never becomes another method.
 */
export function chosenMethod(
  usable: readonly SpeechMethodState[],
  choice: VoiceChoice,
): SpeechMethodState | null {
  return usable.find((method) => method.method === choice) ?? null;
}

/**
 * @param method a method
 * @param language the language the operator dictates in, empty where it is detected
 * @returns whether the method takes that language: a model that knows English only takes English
 *     only when it was chosen, for it would write any other language down as English
 */
export function knowsLanguage(method: SpeechMethodState, language: string): boolean {
  return method.method !== 'local' || !method.model?.english_only || language === ENGLISH;
}
