/**
 * One field's dictation (PM-WF-24): from the press on the microphone to the text in the field,
 * without any markup. The component that draws it reads {@link Dictation.state}.
 *
 * One field dictates at a time. A recording is held in memory only, and only as long as its text is
 * awaited or its failure is shown. Whatever arrives after a dictation ended changes nothing.
 */

import { get, writable, type Readable } from 'svelte/store';
import { apiClient, type SpeechMethodState } from '../api/client';
import { knowsLanguage } from './methods';
import { openMicrophone } from './microphone';
import { recognise, type Recognition, type RecognitionHandlers } from './recognition';
import {
  createRecorder,
  LONGEST_RECORDING_MS,
  type Recorder,
  type Recording,
  type RecordingProgress,
} from './recorder';

/** What a field says once a dictation ended without a text. */
export type DictationNotice =
  'denied' | 'no_audio' | 'nothing_heard' | 'english_only' | 'browser_failed';

/** Where a dictation is. */
export type DictationState =
  | { phase: 'idle'; notice: DictationNotice | null }
  | { phase: 'opening' }
  /** `level` is `null` under the browser's recognition, which tells none. */
  | { phase: 'recording'; elapsedMs: number; level: number | null; silent: boolean }
  | { phase: 'transcribing' }
  | { phase: 'failed'; method: string; error: unknown };

/** What a dictation needs of its field; each is asked when it is needed, so it is never old. */
export interface DictationField {
  /** The project of the field, where it has one. */
  project: () => string | undefined;
  /** The language the operator chose, empty where it is detected. */
  language: () => string;
  /** The language of the app, for a recognition that detects none. */
  appLanguage: () => string;
  /** Puts the text into the field. */
  insert: (text: string) => void;
}

/** The dictation of one field. */
export interface Dictation {
  readonly state: Readable<DictationState>;
  /** Begins with a method; a dictation of another field ends as its stop act would end it. */
  start: (method: SpeechMethodState) => Promise<void>;
  /** Ends the recording and turns it into text. */
  stop: () => void;
  /** Ends whatever runs and drops the recording; also the act that discards a failed one. */
  cancel: () => void;
  /** Has the kept recording turned into text again, by the method given. */
  retry: (method: SpeechMethodState) => void;
  /** Drops the notice, except the refused permission, which stays until the next start. */
  dismiss: () => void;
  /** Ends a dictation whose method is no longer among those that can be used. */
  allow: (usable: readonly SpeechMethodState[]) => void;
}

/** How often the time of the browser's recognition is told. */
const TICK_MS = 250;

/** The errors of the browser's recognition that mean the permission was refused. */
const REFUSED = new Set(['not-allowed', 'service-not-allowed']);

/** The dictation that records now, of whichever field. */
let recording: Dictation | null = null;

/**
 * @param error why the microphone did not open
 * @returns what the field says about it; whatever is no refusal reads as a microphone without sound
 */
function noticeOf(error: unknown): DictationNotice {
  const name = (error as { name?: unknown } | null)?.name;
  return name === 'NotAllowedError' || name === 'SecurityError' ? 'denied' : 'no_audio';
}

/** @param error the browser's name of a failed recognition @returns what the field says about it */
function noticeOfRecognition(error: string | null): DictationNotice {
  if (error === null || error === 'no-speech') return 'nothing_heard';
  if (REFUSED.has(error)) return 'denied';
  return error === 'audio-capture' ? 'no_audio' : 'browser_failed';
}

/**
 * @param field the field dictated into
 * @returns its dictation, idle
 */
export function createDictation(field: DictationField): Dictation {
  const state = writable<DictationState>({ phase: 'idle', notice: null });
  /** The number of the dictation under way; an answer to an earlier one is dropped. */
  let run = 0;
  let method: SpeechMethodState | null = null;
  let recorder: Recorder | null = null;
  let recognition: Recognition | null = null;
  let timer: ReturnType<typeof setInterval> | undefined;
  let request: AbortController | null = null;
  let kept: Recording | null = null;

  /** Ends everything that runs and forgets the recording. @returns the number of the next run */
  function endAll(): number {
    clearInterval(timer);
    recorder?.cancel();
    recognition?.cancel();
    request?.abort();
    recorder = null;
    recognition = null;
    request = null;
    kept = null;
    if (recording === dictation) recording = null;
    return ++run;
  }

  function rest(notice: DictationNotice | null): void {
    endAll();
    state.set({ phase: 'idle', notice });
  }

  function finish(text: string, notice: DictationNotice): void {
    rest(text === '' ? notice : null);
    if (text !== '') field.insert(text);
  }

  async function transcribe(by: SpeechMethodState, wav: Recording): Promise<void> {
    const current = ++run;
    method = by;
    kept = wav;
    recorder = null;
    if (recording === dictation) recording = null;
    const waiting = new AbortController();
    request = waiting;
    state.set({ phase: 'transcribing' });
    try {
      const text = await apiClient.transcribe(
        by.method === 'local' ? 'local' : 'provider',
        wav,
        { project: field.project(), language: field.language() },
        waiting.signal,
      );
      if (current === run) finish(text.trim(), 'nothing_heard');
    } catch (error) {
      if (current === run) state.set({ phase: 'failed', method: by.method, error });
    }
  }

  /** Takes a recording that ended, by the stop act or by itself. */
  function recorded(wav: Recording | null): void {
    if (wav === null || method === null) {
      rest('no_audio');
    } else {
      void transcribe(method, wav);
    }
  }

  async function record(current: number): Promise<void> {
    const mine = createRecorder(openMicrophone, {
      onprogress: ({ level, elapsedMs, silent }: RecordingProgress) =>
        state.set({ phase: 'recording', level, elapsedMs, silent }),
      onended: recorded,
    });
    recorder = mine;
    try {
      await mine.start();
    } catch (error) {
      if (current === run) rest(noticeOf(error));
    }
  }

  function listen(): void {
    let openedAt = 0;
    const handlers: RecognitionHandlers = {
      onlistening(): void {
        openedAt = performance.now();
        const tell = (): void => {
          const elapsedMs = performance.now() - openedAt;
          if (elapsedMs >= LONGEST_RECORDING_MS) {
            dictation.stop();
          } else {
            state.set({ phase: 'recording', level: null, elapsedMs, silent: false });
          }
        };
        timer = setInterval(tell, TICK_MS);
        tell();
      },
      onended(text, error): void {
        recognition = null;
        finish(text, noticeOfRecognition(error));
      },
    };
    try {
      recognition = recognise(field.language() || field.appLanguage(), handlers);
    } catch {
      rest('browser_failed');
    }
  }

  const dictation: Dictation = {
    state: { subscribe: state.subscribe },

    async start(chosen: SpeechMethodState): Promise<void> {
      if (recording !== null && recording !== dictation) recording.stop();
      const current = endAll();
      if (!knowsLanguage(chosen, field.language())) {
        state.set({ phase: 'idle', notice: 'english_only' });
        return;
      }
      method = chosen;
      recording = dictation;
      state.set({ phase: 'opening' });
      if (chosen.method === 'browser') {
        listen();
      } else {
        await record(current);
      }
    },

    stop(): void {
      const { phase } = get(state);
      if (phase === 'opening') {
        rest(null);
      } else if (phase === 'recording' && recognition) {
        clearInterval(timer);
        if (recording === dictation) recording = null;
        state.set({ phase: 'transcribing' });
        recognition.stop();
      } else if (phase === 'recording' && recorder) {
        recorded(recorder.stop());
      }
    },

    cancel: () => rest(null),

    retry(by: SpeechMethodState): void {
      if (get(state).phase === 'failed' && kept !== null) void transcribe(by, kept);
    },

    dismiss(): void {
      const now = get(state);
      if (now.phase === 'idle' && now.notice !== null && now.notice !== 'denied') {
        state.set({ phase: 'idle', notice: null });
      }
    },

    allow(usable: readonly SpeechMethodState[]): void {
      const { phase } = get(state);
      const runs = phase === 'opening' || phase === 'recording' || phase === 'transcribing';
      if (runs && !usable.some((candidate) => candidate.method === method?.method)) rest(null);
    },
  };
  return dictation;
}
