/**
 * The recognition a browser brings itself (PM-WF-24): Chrome, Edge and Safari have one, Firefox has
 * none. It listens and answers text; the app never holds a recording of it.
 */

/** One result of the recognition, of which the app reads the first alternative. */
interface RecognitionResult {
  readonly isFinal: boolean;
  readonly 0: { readonly transcript: string };
}

/** The part of the browser's `SpeechRecognition` the app uses. */
interface BrowserRecognition {
  lang: string;
  continuous: boolean;
  interimResults: boolean;
  onresult: ((event: { readonly results: ArrayLike<RecognitionResult> }) => void) | null;
  onerror: ((event: { readonly error: string }) => void) | null;
  onend: (() => void) | null;
  onstart: (() => void) | null;
  start: () => void;
  stop: () => void;
  abort: () => void;
}

type RecognitionConstructor = new () => BrowserRecognition;

/** What a listening recognition tells its caller. */
export interface RecognitionHandlers {
  /** Told once the browser listens, after a permission it may have asked for. */
  onlistening: () => void;
  /**
   * Told once when the recognition ended, by itself or stopped.
   *
   * @param text what it understood, empty where it was nothing
   * @param error the browser's name of what went wrong, or `null`
   */
  onended: (text: string, error: string | null) => void;
}

/** A recognition under way. */
export interface Recognition {
  /** Ends listening; what was understood is told through `onended`. */
  stop: () => void;
  /** Ends listening and drops what was understood. */
  cancel: () => void;
}

/** @returns the recognition of this browser, or `undefined` where it has none */
function recognitionOfBrowser(): RecognitionConstructor | undefined {
  const scope = globalThis as {
    SpeechRecognition?: RecognitionConstructor;
    webkitSpeechRecognition?: RecognitionConstructor;
  };
  return scope.SpeechRecognition ?? scope.webkitSpeechRecognition;
}

/** @returns whether this browser has a recognition */
export function canRecognise(): boolean {
  return recognitionOfBrowser() !== undefined;
}

/**
 * Begins to listen.
 *
 * @param language the language to listen for; the browser detects none
 * @param handlers what the caller is told
 * @returns the recognition under way
 */
export function recognise(language: string, handlers: RecognitionHandlers): Recognition {
  const Browser = recognitionOfBrowser();
  if (!Browser) {
    throw new Error('This browser has no speech recognition');
  }
  const recognition = new Browser();
  let text = '';
  let failure: string | null = null;
  let over = false;
  recognition.lang = language;
  recognition.continuous = true;
  recognition.interimResults = false;
  recognition.onstart = () => {
    if (!over) handlers.onlistening();
  };
  recognition.onresult = (event) => {
    text = Array.from(event.results)
      .filter((result) => result.isFinal)
      .map((result) => result[0].transcript.trim())
      .join(' ');
  };
  recognition.onerror = (event) => {
    failure = event.error;
  };
  recognition.onend = () => {
    if (over) return;
    over = true;
    handlers.onended(text.trim(), failure);
  };
  recognition.start();
  return {
    stop: () => recognition.stop(),
    cancel(): void {
      over = true;
      recognition.abort();
    },
  };
}
