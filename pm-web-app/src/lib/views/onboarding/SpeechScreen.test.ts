import * as fs from 'node:fs';
import * as path from 'node:path';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen } from '@testing-library/svelte';
import type { SpeechMethodState } from '../../api/client';
import { currentLocale, messagesStore } from '../../i18n';
import { loadMessages } from '../../../test/catalogue-fixture';
import ConsentScreen from './ConsentScreen.svelte';
import SpeechLine from './SpeechLine.svelte';
import SpeechScreen from './SpeechScreen.svelte';
import type { OfferedLink, OnboardingScreenContext } from './screens';
import { SPEECH_METHODS } from './speech';

/**
 * The speech role's screens (PM-WF-24; onboarding-steps-4-7.adoc, The Speech Role): the choice of
 * methods, each method's consent with its own answer, and the line the overview draws from what
 * the runtime then names.
 */

const PROVIDERS = [
  { id: 'openai', name: 'OpenAI', token: true },
  { id: 'groq', name: 'Groq', token: false },
];

const OFF: SpeechMethodState[] = [
  { method: 'browser', allowed: false, available: false },
  { method: 'local', allowed: false, available: false },
  { method: 'provider', allowed: false, available: false },
];

/** @param links the link ids the state offers, the first the primary one */
function linksOf(...ids: string[]): OfferedLink[] {
  return ids.map((id, index) => ({ id, isPrimary: index === 0 }));
}

/**
 * @param fields the state's fields
 * @param links the links the state offers
 * @param onLink the step the screen takes
 * @returns the context a screen reads
 */
function viewOf(
  fields: Record<string, unknown>,
  links: OfferedLink[],
  onLink: ReturnType<typeof vi.fn>,
): OnboardingScreenContext {
  return {
    state: fields,
    links,
    busy: false,
    onLink,
    linkBy: (...ids: string[]) => {
      for (const id of ids) {
        const found = links.find((link) => link.id === id);
        if (found) return found;
      }
      return undefined;
    },
    field: (name: string) => {
      const value = fields[name];
      return typeof value === 'string' && value.length > 0 ? value : undefined;
    },
    arrayField: (name: string) => (Array.isArray(fields[name]) ? fields[name] : []),
    linkLabel: (id: string) => id,
    consentAction: () => 'Allow',
  } as unknown as OnboardingScreenContext;
}

/** @param methods the role's methods @returns the choice state as the runtime serves it */
function chooseState(methods: SpeechMethodState[] = OFF, extra: Record<string, unknown> = {}) {
  return { state: 'roles.speech', methods, providers: PROVIDERS, ...extra };
}

/** @param overrides the methods that are not off @returns the role with those methods */
function roleWith(...overrides: SpeechMethodState[]): SpeechMethodState[] {
  return OFF.map((off) => overrides.find((method) => method.method === off.method) ?? off);
}

beforeEach(() => {
  currentLocale.set('en');
  messagesStore.set(loadMessages('en'));
});

describe('the choice of methods', () => {
  it('draws the methods the contract defines, in its order', () => {
    const contract = fs.readFileSync(
      path.resolve(
        __dirname,
        '../../../../../pm-api/src/main/java/de/planmarshall/api/speech/SpeechMethod.java',
      ),
      'utf-8',
    );
    const wireNames = [...contract.matchAll(/^ {4}[A-Z_]+\("([a-z_]+)"/gm)].map(
      (match) => match[1],
    );

    expect(wireNames).toContain('browser');
    expect(SPEECH_METHODS).toEqual(wireNames);
  });

  it('names each method with where its audio goes and chooses none at first', () => {
    render(SpeechScreen, {
      props: { view: viewOf(chooseState(), linksOf('allow', 'back'), vi.fn()) },
    });

    expect(screen.getByRole('group', { name: 'Allow methods for dictation' })).toBeInTheDocument();
    expect(screen.getByRole('checkbox', { name: /The browser's recognition/ })).not.toBeChecked();
    expect(
      screen.getByRole('checkbox', { name: /A local model on this machine/ }),
    ).not.toBeChecked();
    expect(screen.getByRole('checkbox', { name: /A speech provider/ })).not.toBeChecked();
    expect(
      screen.getByText(
        "To the speech service of the browser you use: Chrome and Edge their maker's cloud service, Safari Apple's service or this device.",
      ),
    ).toBeInTheDocument();
    expect(screen.getByTestId('speech-local-status')).toHaveTextContent('not looked for yet');
    expect(screen.getByRole('button', { name: 'Allow no method' })).toBeInTheDocument();
  });

  it('sends no method when none is chosen, and goes back by the back link', async () => {
    const onLink = vi.fn();
    render(SpeechScreen, {
      props: { view: viewOf(chooseState(), linksOf('allow', 'back'), onLink) },
    });

    await fireEvent.click(screen.getByRole('button', { name: 'Allow no method' }));
    await fireEvent.click(screen.getByTestId('speech-back'));

    expect(onLink).toHaveBeenNthCalledWith(1, 'allow', {
      methods: [],
      model_path: '',
      provider_id: '',
    });
    expect(onLink).toHaveBeenNthCalledWith(2, 'back');
  });

  it('keeps the screen and names the model file when a local model is chosen without one', async () => {
    const onLink = vi.fn();
    render(SpeechScreen, {
      props: { view: viewOf(chooseState(), linksOf('allow', 'back'), onLink) },
    });

    await fireEvent.click(screen.getByTestId('speech-method-local-check'));
    await fireEvent.click(screen.getByRole('button', { name: 'Allow 1 method' }));

    expect(onLink).not.toHaveBeenCalled();
    expect(screen.getByText('Fill in this field.')).toBeInTheDocument();
    expect(screen.getByTestId('speech-model-file')).toHaveFocus();
  });

  it('keeps the screen when a speech provider is chosen without naming one', async () => {
    const onLink = vi.fn();
    render(SpeechScreen, {
      props: { view: viewOf(chooseState(), linksOf('allow', 'back'), onLink) },
    });

    await fireEvent.click(screen.getByTestId('speech-method-provider-check'));
    await fireEvent.click(screen.getByRole('button', { name: 'Allow 1 method' }));

    expect(onLink).not.toHaveBeenCalled();
    expect(screen.getByText('Fill in this field.')).toBeInTheDocument();
  });

  it('marks a provider whose token is missing in the list of providers', async () => {
    render(SpeechScreen, {
      props: { view: viewOf(chooseState(), linksOf('allow', 'back'), vi.fn()) },
    });

    await fireEvent.click(screen.getByTestId('speech-method-provider-check'));

    expect(screen.getByRole('option', { name: 'OpenAI' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Groq · token missing' })).toBeInTheDocument();
  });

  it('starts from the methods already allowed, with the model file and what its check found', () => {
    const methods = roleWith(
      { method: 'browser', allowed: true, available: true },
      {
        method: 'local',
        allowed: true,
        available: true,
        model: { name: 'whisper.cpp small', model_path: '~/models/ggml-small.bin' },
      },
    );
    render(SpeechScreen, {
      props: {
        view: viewOf(
          chooseState(methods, { model_path: '~/models/ggml-small.bin' }),
          linksOf('allow', 'back'),
          vi.fn(),
        ),
      },
    });

    expect(screen.getByRole('checkbox', { name: /The browser's recognition/ })).toBeChecked();
    expect(screen.getByTestId('speech-model-file')).toHaveValue('~/models/ggml-small.bin');
    expect(screen.getByTestId('speech-local-status')).toHaveTextContent('whisper.cpp small found');
    expect(screen.getByRole('button', { name: 'Allow 2 methods' })).toBeInTheDocument();
  });
});

/** What walking one method needs and leaves. */
interface MethodWalk {
  method: 'browser' | 'local' | 'provider';
  kind: string;
  answers: string[];
  allowed: SpeechMethodState;
  shortName: string;
}

const WALKS: MethodWalk[] = [
  {
    method: 'browser',
    kind: 'transcribe_browser',
    answers: ['yes_remember', 'no'],
    allowed: { method: 'browser', allowed: true, available: true },
    shortName: 'browser',
  },
  {
    method: 'local',
    kind: 'scan_speech_model',
    answers: ['yes', 'yes_remember', 'no'],
    allowed: {
      method: 'local',
      allowed: true,
      available: true,
      model: { name: 'whisper.cpp small', model_path: '~/models/ggml-small.bin' },
    },
    shortName: 'local model',
  },
  {
    method: 'provider',
    kind: 'transcribe_provider',
    answers: ['yes_remember', 'no'],
    allowed: { method: 'provider', allowed: true, available: true, provider_id: 'openai' },
    shortName: 'provider',
  },
];

/**
 * Chooses one method on the choice screen and sends it.
 *
 * @param walk the method to choose
 * @param onLink the step the screen takes
 */
async function chooseMethod(walk: MethodWalk, onLink: ReturnType<typeof vi.fn>): Promise<void> {
  render(SpeechScreen, {
    props: { view: viewOf(chooseState(), linksOf('allow', 'back'), onLink) },
  });
  await fireEvent.click(screen.getByTestId(`speech-method-${walk.method}-check`));
  if (walk.method === 'local') {
    await fireEvent.input(screen.getByTestId('speech-model-file'), {
      target: { value: '~/models/ggml-small.bin' },
    });
  }
  if (walk.method === 'provider') {
    await fireEvent.change(screen.getByTestId('speech-provider'), { target: { value: 'openai' } });
  }
  await fireEvent.click(screen.getByRole('button', { name: 'Allow 1 method' }));
  cleanup();
}

/** @param walk the method whose consent is asked @returns the consent state the runtime serves */
function consentState(walk: MethodWalk): Record<string, unknown> {
  return {
    state: 'roles.speech-consent',
    summary: 'Allow this method for dictation?',
    kind: walk.kind,
    method: walk.method,
    ...(walk.method === 'provider' ? { provider: 'OpenAI' } : {}),
    ...(walk.method === 'local'
      ? { looks_for: 'the program whisper-cli of a local speech model' }
      : {}),
  };
}

describe.each(WALKS)('the walk of the method $method', (walk) => {
  it('sends the choice, asks the consent of its kind, and names the method once allowed', async () => {
    const onLink = vi.fn();
    await chooseMethod(walk, onLink);

    expect(onLink).toHaveBeenCalledWith('allow', {
      methods: [walk.method],
      model_path: walk.method === 'local' ? '~/models/ggml-small.bin' : '',
      provider_id: walk.method === 'provider' ? 'openai' : '',
    });

    render(ConsentScreen, {
      props: { view: viewOf(consentState(walk), linksOf(...walk.answers), onLink) },
    });
    expect(
      screen.getByRole('heading', { name: 'Allow these methods for dictation?' }),
    ).toBeInTheDocument();
    await fireEvent.click(screen.getByTestId('consent-remember'));
    await fireEvent.click(screen.getByRole('button', { name: 'Allow' }));
    expect(onLink).toHaveBeenLastCalledWith('yes_remember', { remember: true, kind: walk.kind });
    cleanup();

    render(SpeechLine, { props: { methods: roleWith(walk.allowed) } });
    expect(screen.getByTestId('speech-line-status')).toHaveTextContent(walk.shortName);
  });

  it('leaves the role off when its consent is refused', async () => {
    const onLink = vi.fn();
    await chooseMethod(walk, onLink);

    render(ConsentScreen, {
      props: { view: viewOf(consentState(walk), linksOf(...walk.answers), onLink) },
    });
    await fireEvent.click(screen.getByRole('button', { name: 'Not now' }));
    expect(onLink).toHaveBeenLastCalledWith('no', { remember: false, kind: walk.kind });
    cleanup();

    render(SpeechLine, { props: { methods: OFF } });
    expect(screen.getByTestId('speech-line-status')).toHaveTextContent('Off');
  });
});

describe('the consents of the speech role', () => {
  it('says where the browser sends the audio and what never happens, from the catalogue', () => {
    render(ConsentScreen, {
      props: {
        view: viewOf(consentState(WALKS[0]), linksOf('yes_remember', 'no'), vi.fn()),
      },
    });

    expect(
      screen.getByText(
        "To the speech service of the browser you use: Chrome and Edge their maker's cloud service, Safari Apple's service or this device.",
      ),
    ).toBeInTheDocument();
    expect(
      screen.getByText(
        "keeps a recording on this machine or in this browser, or uses the models that work your plans; what the chosen service keeps is that service's decision",
      ),
    ).toBeInTheDocument();
  });

  it('names the provider the audio goes to', () => {
    render(ConsentScreen, {
      props: {
        view: viewOf(consentState(WALKS[2]), linksOf('yes_remember', 'no'), vi.fn()),
      },
    });

    expect(screen.getByText('To OpenAI.')).toBeInTheDocument();
  });

  it('offers the local model its own answer: once, remembered, or not now', async () => {
    const onLink = vi.fn();
    render(ConsentScreen, {
      props: {
        view: viewOf(consentState(WALKS[1]), linksOf('yes', 'yes_remember', 'no'), onLink),
      },
    });

    await fireEvent.click(screen.getByRole('button', { name: 'Allow' }));

    expect(onLink).toHaveBeenCalledWith('yes', { remember: false, kind: 'scan_speech_model' });
  });

  it('starts each kind with its own answer when one state asks two consents in turn', async () => {
    const onLink = vi.fn();
    const { rerender } = render(ConsentScreen, {
      props: {
        view: viewOf(consentState(WALKS[0]), linksOf('yes_remember', 'no'), onLink),
      },
    });

    await rerender({
      view: viewOf(consentState(WALKS[1]), linksOf('yes', 'yes_remember', 'no'), onLink),
    });
    await fireEvent.click(screen.getByRole('button', { name: 'Allow' }));

    // The browser's consent can only be remembered; the local model's starts as "this time".
    expect(onLink).toHaveBeenCalledWith('yes', { remember: false, kind: 'scan_speech_model' });
  });
});

describe('the line of the speech role', () => {
  it('reads Off, says what the role does and offers the choice of methods', async () => {
    const onChoose = vi.fn();
    render(SpeechLine, { props: { methods: OFF, onChoose } });

    expect(
      screen.getByRole('heading', { name: 'Dictation · the speech role' }),
    ).toBeInTheDocument();
    expect(screen.getByTestId('speech-line-status')).toHaveTextContent('Off');
    await fireEvent.click(screen.getByRole('button', { name: 'Allow methods…' }));
    expect(onChoose).toHaveBeenCalledTimes(1);
  });

  it('names the methods in use by their short names', () => {
    render(SpeechLine, {
      props: {
        methods: roleWith(
          { method: 'browser', allowed: true, available: true },
          { method: 'local', allowed: true, available: true, model: { name: 'whisper-small' } },
        ),
      },
    });

    expect(screen.getByTestId('speech-line-status')).toHaveTextContent('browser, local model');
    expect(screen.queryByRole('button')).not.toBeInTheDocument();
  });

  it.each([
    [
      'a model found',
      { method: 'local', allowed: true, available: true, model: { name: 'whisper-small' } },
      '✓ whisper-small found',
    ],
    [
      'a model that knows English only',
      {
        method: 'local',
        allowed: true,
        available: true,
        model: { name: 'whisper-small.en', english_only: true },
      },
      '✓ whisper-small.en found · English only',
    ],
    [
      'a model no check has passed',
      { method: 'local', allowed: true, available: false },
      '✗ not looked for yet',
    ],
    [
      'no model found',
      { method: 'local', allowed: true, available: false, reason: 'model_not_found' },
      '✗ No local speech model found. Install one and look again.',
    ],
    [
      'a model that failed the sample',
      {
        method: 'local',
        allowed: true,
        available: false,
        reason: 'model_check_failed',
        model: { name: 'whisper-broken' },
      },
      '✗ the model did not understand the sample',
    ],
  ] as Array<[string, SpeechMethodState, string]>)(
    'draws the check line of %s',
    (_label, local, line) => {
      render(SpeechLine, { props: { methods: roleWith(local) } });

      const check = screen.getByTestId('speech-check-local');
      expect(check.textContent?.replace(/\s+/g, ' ').trim()).toBe(line);
    },
  );

  it('says that a provider’s token is missing', () => {
    render(SpeechLine, {
      props: {
        methods: roleWith({
          method: 'provider',
          allowed: true,
          available: false,
          reason: 'credential_missing',
          provider_id: 'groq',
        }),
      },
    });

    expect(screen.getByTestId('speech-check-provider')).toHaveTextContent(
      'provider: token missing',
    );
    expect(screen.getByTestId('speech-line-status')).toHaveTextContent('provider');
  });

  it('repeats where the audio of each method in use goes', () => {
    render(SpeechLine, {
      props: {
        methods: roleWith(
          { method: 'local', allowed: true, available: true, model: { name: 'whisper-small' } },
          { method: 'provider', allowed: true, available: true, provider_id: 'openai' },
        ),
      },
    });

    expect(screen.getByTestId('speech-where-local')).toHaveTextContent(
      'local model: From this browser over the paired connection to this machine, and it stays there.',
    );
    expect(screen.getByTestId('speech-where-provider')).toHaveTextContent(
      'provider: To the provider you choose, with its token.',
    );
    expect(screen.queryByTestId('speech-where-browser')).not.toBeInTheDocument();
  });

  it('takes a method whose consent was withdrawn out of the line', () => {
    render(SpeechLine, {
      props: {
        methods: roleWith(
          { method: 'browser', allowed: true, available: false, reason: 'consent_missing' },
          { method: 'provider', allowed: true, available: true, provider_id: 'openai' },
        ),
      },
    });

    expect(screen.getByTestId('speech-line-status')).toHaveTextContent('provider');
    expect(screen.getByTestId('speech-line-status')).not.toHaveTextContent('browser');
  });
});
