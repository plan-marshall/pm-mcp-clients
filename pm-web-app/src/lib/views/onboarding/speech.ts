/**
 * The speech role as the screens read it (PM-WF-24): the methods of the machine's answer, the ones
 * in use, and the line each method's check leaves.
 *
 * The runtime names every method with whether the operator allowed it and whether it is available
 * now; nothing here decides either. A method whose consent was withdrawn is no longer in use,
 * whatever was chosen for it before.
 */

import type { SpeechMethodState } from '../../api/client';

/** The methods of the speech role, in the order every list draws them. */
export const SPEECH_METHODS = ['browser', 'local', 'provider'] as const;

/** One method of the speech role, by its wire name. */
export type SpeechMethodName = (typeof SPEECH_METHODS)[number];

/** The line a method's check leaves under the role. */
export interface SpeechCheckLine {
  /** The method the line is about. */
  method: string;
  /** Whether the check passed. */
  ok: boolean;
  /** The catalogue key of the line's text. */
  key: string;
  /** The parameters of the text. */
  params: Record<string, string>;
  /** Whether the model knows English only, which the line adds. */
  englishOnly: boolean;
}

/**
 * @param value the `methods` of a state or of the machine's answer, as it arrived
 * @returns the methods the value names; an entry that is no method is left out
 */
export function speechMethodsOf(value: unknown): SpeechMethodState[] {
  if (!Array.isArray(value)) return [];
  return value.filter(
    (entry): entry is SpeechMethodState =>
      typeof entry === 'object' &&
      entry !== null &&
      typeof (entry as { method?: unknown }).method === 'string',
  );
}

/**
 * @param value the `speech` member of a state or of the machine's answer
 * @returns the methods of the role it names
 */
export function speechRoleOf(value: unknown): SpeechMethodState[] {
  if (typeof value !== 'object' || value === null) return [];
  return speechMethodsOf((value as { methods?: unknown }).methods);
}

/**
 * @param methods the methods of the role
 * @returns the methods in use: allowed, and their consent not withdrawn
 */
export function methodsInUse(methods: readonly SpeechMethodState[]): SpeechMethodState[] {
  return methods.filter((method) => method.allowed && method.reason !== 'consent_missing');
}

/**
 * @param methods the methods of the role
 * @returns the check lines of the methods in use: the local model's outcome, and a provider whose
 *     token is missing
 */
export function checkLinesOf(methods: readonly SpeechMethodState[]): SpeechCheckLine[] {
  const lines: SpeechCheckLine[] = [];
  for (const method of methodsInUse(methods)) {
    if (method.method === 'local') {
      lines.push(localLine(method));
    } else if (method.method === 'provider' && method.reason === 'credential_missing') {
      lines.push({
        method: method.method,
        ok: false,
        key: 'onboard.roles.speech.token_missing',
        params: {},
        englishOnly: false,
      });
    }
  }
  return lines;
}

/** @param method the local model's state @returns the line of its check */
function localLine(method: SpeechMethodState): SpeechCheckLine {
  const base = { method: method.method, params: {}, englishOnly: false };
  if (method.reason === 'model_not_found') {
    return { ...base, ok: false, key: 'onboard.roles.speech.model_missing' };
  }
  if (method.reason === 'model_check_failed') {
    return { ...base, ok: false, key: 'onboard.roles.speech.sample_failed' };
  }
  // A model no check has passed is not reported as found.
  if (!method.available) {
    return { ...base, ok: false, key: 'onboard.roles.speech.not_scanned' };
  }
  return {
    method: method.method,
    ok: true,
    key: 'onboard.roles.speech.model_found',
    params: { model: method.model?.name ?? method.model?.model_path ?? '' },
    englishOnly: method.model?.english_only === true,
  };
}
