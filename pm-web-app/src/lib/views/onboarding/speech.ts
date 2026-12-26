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

/** The members a speech provider is named with, in the order the choice asks them. */
export const PROVIDER_FIELDS = ['provider_id', 'base_url', 'model_id', 'credential_key'] as const;

/** One member of a speech provider, by its name in the machine's configuration. */
export type ProviderField = (typeof PROVIDER_FIELDS)[number];

/** The longest model id the engine records. */
const MODEL_ID_LENGTH = 128;

/** The catalogue key of the reason each end of the model's check leaves, unless it found the model. */
const CHECK_REASONS: Record<string, string> = {
  not_found: 'onboard.roles.speech.model_missing',
  check_failed: 'onboard.roles.speech.sample_failed',
  cancelled: 'onboard.roles.speech.check_cancelled',
};

/** A check of a local model that did not pass and returned to the methods. */
export interface FailedSpeechCheck {
  /** The catalogue key of the reason. */
  key: string;
  /** The model file the check was about, or empty. */
  modelPath: string;
}

/**
 * @param value the `check` of the state `roles.speech`, as it arrived
 * @returns the check that did not pass, or `undefined` where none is told or its end is unknown
 */
export function failedCheckOf(value: unknown): FailedSpeechCheck | undefined {
  if (typeof value !== 'object' || value === null) return undefined;
  const { outcome, model_path: path } = value as { outcome?: unknown; model_path?: unknown };
  if (typeof outcome !== 'string' || !Object.hasOwn(CHECK_REASONS, outcome)) return undefined;
  return { key: CHECK_REASONS[outcome], modelPath: typeof path === 'string' ? path : '' };
}

/**
 * @param host a host without its port
 * @returns whether the engine reads it: a name of ASCII labels whose last one begins with a letter,
 *   an IPv4 address, or an IPv6 address in brackets, which the address as a whole is parsed for
 */
function isProviderHost(host: string): boolean {
  if (host.startsWith('[')) return true;
  const labels = (host.endsWith('.') ? host.slice(0, -1) : host).split('.');
  if (labels.some((label) => label === '' || label.startsWith('-') || label.endsWith('-'))) {
    return false;
  }
  if (labels.length === 1 || /^[a-z]/i.test(labels[labels.length - 1])) return true;
  return (
    labels.length === 4 &&
    !host.endsWith('.') &&
    labels.every((label) => /^\d{1,3}$/.test(label) && Number(label) <= 255)
  );
}

/**
 * @param value an address as it was typed
 * @returns whether it is `https` with a host the engine reads and nothing after it: the engine adds
 *   the path itself
 */
function isProviderAddress(value: string): boolean {
  const host = /^https:\/\/([a-z0-9.-]+|\[[0-9a-f:.]+\])(?::\d{1,5})?\/?$/i.exec(value)?.[1];
  return host !== undefined && isProviderHost(host) && URL.canParse(value);
}

/**
 * @param field a member of a speech provider
 * @param value the value typed for it
 * @returns whether the engine records the value
 */
export function acceptsProviderValue(field: ProviderField, value: string): boolean {
  switch (field) {
    case 'provider_id':
      return /^[a-z][a-z0-9-]{0,31}$/.test(value);
    case 'base_url':
      return isProviderAddress(value);
    case 'model_id':
      return value.trim().length > 0 && value.length <= MODEL_ID_LENGTH;
    case 'credential_key':
      return /^[a-z0-9][a-z0-9-]{1,62}[a-z0-9]$/.test(value);
  }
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
  if (method.reason === 'local_transcription_unavailable') {
    return { ...base, ok: false, key: 'onboard.roles.speech.local_unavailable' };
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
