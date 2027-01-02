import * as fs from 'node:fs';
import * as path from 'node:path';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/svelte';
import type { SpeechMethodState } from '../../api/client';
import { currentLocale, messagesStore } from '../../i18n';
import { loadMessages } from '../../../test/catalogue-fixture';
import ConsentScreen from './ConsentScreen.svelte';
import SpeechLine from './SpeechLine.svelte';
import SpeechScreen from './SpeechScreen.svelte';
import type { OfferedLink, OnboardingScreenContext } from './screens';
import {
  acceptsProviderValue,
  failedCheckOf,
  PROVIDER_FIELDS as FIELDS,
  SPEECH_METHODS,
} from './speech';

/**
 * The speech role's screens (PM-WF-24; onboarding-steps-4-7.adoc, The Speech Role): the choice of
 * methods, each method's consent with its own answer, and the line the overview draws from what
 * the runtime then names.
 */

/** The revision of the consent state the runtime serves: an answer names it with the kind. */
const REVISION = 7;

/** A speech provider as the choice sends it, by the names of the machine's configuration. */
const PROVIDER = {
  provider_id: 'openai',
  base_url: 'https://api.openai.example',
  model_id: 'whisper-1',
  credential_key: 'openai-speech',
};

/** What the choice sends for a provider when none is chosen. */
const NO_PROVIDER = { provider_id: '', base_url: '', model_id: '', credential_key: '' };

/** The fields a provider is named with, in their order, by the member each one sends. */
const PROVIDER_FIELDS = Object.keys(PROVIDER) as Array<keyof typeof PROVIDER>;

/** @param values what is typed into the provider's fields */
async function nameProvider(values: Partial<typeof PROVIDER>): Promise<void> {
  for (const field of PROVIDER_FIELDS) {
    await fireEvent.input(screen.getByTestId(`speech-${field}`), {
      target: { value: values[field] ?? '' },
    });
  }
}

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
    onDecline: onLink,
    declinedConsent: null,
    harnessNames: {},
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
  return { state: 'roles.speech', methods, ...extra };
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

  it('knows the reason of every end of a check the contract names, and of no other', () => {
    const contract = fs.readFileSync(
      path.resolve(
        __dirname,
        '../../../../../pm-api/src/main/java/de/planmarshall/api/speech/SpeechCheckOutcome.java',
      ),
      'utf-8',
    );
    const ends = [...contract.matchAll(/^ {4}[A-Z_]+\("([a-z_]+)", (?:"([a-z._]+)"|null)\)/gm)];

    expect(ends.map((end) => end[1])).toContain('found');
    expect(ends.map((end) => failedCheckOf({ outcome: end[1] })?.key)).toEqual(
      ends.map((end) => end[2]),
    );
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
      ...NO_PROVIDER,
    });
    expect(onLink).toHaveBeenNthCalledWith(2, 'back');
  });

  it('keeps the screen and holds the act when a local model is chosen without its file', async () => {
    const onLink = vi.fn();
    render(SpeechScreen, {
      props: { view: viewOf(chooseState(), linksOf('allow', 'back'), onLink) },
    });

    await fireEvent.click(screen.getByTestId('speech-method-local-check'));
    await fireEvent.click(screen.getByRole('button', { name: 'Allow 1 method' }));

    expect(onLink).not.toHaveBeenCalled();
    expect(screen.getByTestId('speech-status')).toHaveTextContent('Give the model file.');
  });

  it('offers a speech provider only with the fields to name one', async () => {
    render(SpeechScreen, {
      props: { view: viewOf(chooseState(), linksOf('allow', 'back'), vi.fn()) },
    });
    expect(screen.queryByTestId('speech-provider_id')).not.toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('speech-method-provider-check'));

    expect(screen.getByRole('textbox', { name: 'Provider' })).toBeInTheDocument();
    expect(screen.getByRole('textbox', { name: 'Base URL' })).toBeInTheDocument();
    expect(screen.getByRole('textbox', { name: 'Model' })).toBeInTheDocument();
    expect(screen.getByRole('textbox', { name: 'Credential key' })).toBeInTheDocument();
    expect(
      screen.getByText('The token is not asked here: it is stored with the credentials.'),
    ).toBeInTheDocument();
  });

  it('keeps the screen when a speech provider is chosen without naming one', async () => {
    const onLink = vi.fn();
    render(SpeechScreen, {
      props: { view: viewOf(chooseState(), linksOf('allow', 'back'), onLink) },
    });

    await fireEvent.click(screen.getByTestId('speech-method-provider-check'));
    await fireEvent.click(screen.getByRole('button', { name: 'Allow 1 method' }));

    expect(onLink).not.toHaveBeenCalled();
    expect(screen.getByTestId('speech-status')).toHaveTextContent(
      'Give the provider, the base URL, the model, and the credential key.',
    );
  });

  it.each([
    [
      'provider_id',
      'Open AI',
      'Up to 32 lower-case letters, digits and hyphens, beginning with a letter.',
    ],
    [
      'base_url',
      'http://api.openai.example',
      'An address with https:// and without a path, such as https://api.example.com.',
    ],
    [
      'base_url',
      'https://api.openai.example/v1',
      'An address with https:// and without a path, such as https://api.example.com.',
    ],
    [
      'base_url',
      'https://my_host.example',
      'An address with https:// and without a path, such as https://api.example.com.',
    ],
    [
      'base_url',
      'https://müller.example',
      'An address with https:// and without a path, such as https://api.example.com.',
    ],
    ['model_id', 'm'.repeat(129), 'At most 128 characters.'],
    [
      'credential_key',
      'o',
      '3 to 64 lower-case letters, digits and hyphens, with no hyphen at the beginning or the end.',
    ],
  ] as Array<[keyof typeof PROVIDER, string, string]>)(
    'keeps the screen and says what %s must be for %s',
    async (field, value, message) => {
      const onLink = vi.fn();
      render(SpeechScreen, {
        props: { view: viewOf(chooseState(), linksOf('allow', 'back'), onLink) },
      });
      await fireEvent.click(screen.getByTestId('speech-method-provider-check'));
      await nameProvider({ ...PROVIDER, [field]: value });

      await fireEvent.click(screen.getByRole('button', { name: 'Allow 1 method' }));

      expect(onLink).not.toHaveBeenCalled();
      expect(screen.getByText(message)).toBeInTheDocument();
      expect(screen.getByTestId(`speech-${field}`)).toHaveFocus();
    },
  );

  it('starts from the provider recorded already', () => {
    const methods = roleWith({
      method: 'provider',
      allowed: true,
      available: true,
      provider_id: PROVIDER.provider_id,
    });
    render(SpeechScreen, {
      props: { view: viewOf(chooseState(methods, PROVIDER), linksOf('allow', 'back'), vi.fn()) },
    });

    for (const field of PROVIDER_FIELDS) {
      expect(screen.getByTestId(`speech-${field}`)).toHaveValue(PROVIDER[field]);
    }
  });

  it.each([
    ['not_found', 'en', 'No local speech model found. Install one and look again.'],
    ['check_failed', 'en', 'the model did not understand the sample'],
    ['cancelled', 'en', 'the check was cancelled'],
    ['check_failed', 'de', 'das Modell hat die Probe nicht verstanden'],
    ['cancelled', 'de', 'die Prüfung wurde abgebrochen'],
  ] as Array<[string, 'en' | 'de', string]>)(
    'shows the reason of a check that ended %s at the methods (%s), with its file',
    async (outcome, locale, reason) => {
      currentLocale.set(locale);
      messagesStore.set(loadMessages(locale));
      const file = '~/models/ggml-broken.bin';
      render(SpeechScreen, {
        props: {
          view: viewOf(
            chooseState(OFF, { check: { outcome, model_path: file } }),
            linksOf('allow', 'back'),
            vi.fn(),
          ),
        },
      });

      expect(screen.getByTestId('speech-local-status')).toHaveTextContent(`✗ ${reason}`);
      expect(screen.getByTestId('speech-method-local-check')).toBeChecked();
      expect(screen.getByTestId('speech-model-file')).toHaveValue(file);
    },
  );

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

describe('what the form says before the click (WC-180)', () => {
  it('holds the act with its reason while the model file of a chosen local model is empty', async () => {
    const onLink = vi.fn();
    render(SpeechScreen, {
      props: { view: viewOf(chooseState(), linksOf('allow', 'back'), onLink) },
    });

    await fireEvent.click(screen.getByTestId('speech-method-local-check'));

    const act = screen.getByTestId('speech-allow');
    expect(act).toHaveAttribute('aria-disabled', 'true');
    expect(screen.getByTestId('speech-status')).toHaveTextContent('Give the model file.');
    expect(screen.getByTestId('speech-model-file')).toHaveAccessibleDescription(
      'Give the model file.',
    );
    expect(screen.queryByText('Fill in this field.')).toBeNull();

    await fireEvent.input(screen.getByTestId('speech-model-file'), {
      target: { value: '/models/whisper.bin' },
    });

    expect(act).not.toHaveAttribute('aria-disabled');
    expect(screen.getByTestId('speech-status')).toHaveTextContent('');
  });

  it('names every empty member of a chosen provider in the reason, in German too', async () => {
    render(SpeechScreen, {
      props: { view: viewOf(chooseState(), linksOf('allow', 'back'), vi.fn()) },
    });
    await fireEvent.click(screen.getByTestId('speech-method-provider-check'));

    expect(screen.getByTestId('speech-status')).toHaveTextContent(
      'Give the provider, the base URL, the model, and the credential key.',
    );

    currentLocale.set('de');
    messagesStore.set(loadMessages('de'));
    await waitFor(() =>
      expect(screen.getByTestId('speech-status')).toHaveTextContent(
        'Gib den Provider, die Basis-URL, das Modell und den Credential-Schlüssel an.',
      ),
    );
  });

  it('checks the format when the field is left, never while typing', async () => {
    render(SpeechScreen, {
      props: { view: viewOf(chooseState(), linksOf('allow', 'back'), vi.fn()) },
    });
    await fireEvent.click(screen.getByTestId('speech-method-provider-check'));
    const message = 'Up to 32 lower-case letters, digits and hyphens, beginning with a letter.';
    const field = screen.getByTestId('speech-provider_id');

    await fireEvent.input(field, { target: { value: 'Open AI' } });
    expect(screen.queryByText(message)).toBeNull();

    await fireEvent.blur(field);
    expect(screen.getByText(message)).toBeInTheDocument();
    expect(field).toHaveAttribute('aria-invalid', 'true');

    await fireEvent.input(field, { target: { value: 'openai' } });
    expect(screen.queryByText(message)).toBeNull();
  });

  it('does not check a field that is being typed in after a refused submit', async () => {
    const onLink = vi.fn();
    render(SpeechScreen, {
      props: { view: viewOf(chooseState(), linksOf('allow', 'back'), onLink) },
    });
    await fireEvent.click(screen.getByTestId('speech-method-provider-check'));
    await nameProvider({ ...PROVIDER, provider_id: 'Open AI' });
    await fireEvent.click(screen.getByRole('button', { name: 'Allow 1 method' }));
    expect(onLink).not.toHaveBeenCalled();

    await fireEvent.input(screen.getByTestId('speech-credential_key'), { target: { value: 'o' } });

    expect(screen.queryByText(/3 to 64 lower-case letters/)).toBeNull();
    await fireEvent.blur(screen.getByTestId('speech-credential_key'));
    expect(screen.getByText(/3 to 64 lower-case letters/)).toBeInTheDocument();
  });
});

describe('the members of a speech provider', () => {
  it('are those of the contract, in its order', () => {
    const source = fs.readFileSync(
      path.resolve(
        __dirname,
        '../../../../../pm-api/src/main/java/de/planmarshall/api/speech/SpeechProvider.java',
      ),
      'utf-8',
    );
    const wireNames = Array.from(
      source.matchAll(/^[ \t]+[A-Z][A-Z_]*\("([^"]+)", "onboard\./gm),
      (match) => match[1],
    );

    expect(FIELDS).toEqual(wireNames);
  });

  // The same addresses as SpeechContractTest of pm-api: both clients take what the engine takes.
  it.each([
    'https://localhost',
    'https://127.0.0.1:8080',
    'https://[::1]',
    'https://a-b.example/',
    'https://api.example.',
  ])('take the address %s', (address) => {
    expect(acceptsProviderValue('base_url', address)).toBe(true);
  });

  it.each([
    'https://a..b.example',
    'https://-a.example',
    'https://a-.example',
    'https://api.1example',
    'https://1.2.3',
    'https://256.1.1.1',
    'https://.example',
  ])('do not take the address %s', (address) => {
    expect(acceptsProviderValue('base_url', address)).toBe(false);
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
    await nameProvider(PROVIDER);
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
    revision: REVISION,
    ...(walk.method === 'provider'
      ? { provider_id: PROVIDER.provider_id, base_url: PROVIDER.base_url }
      : {}),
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
      ...(walk.method === 'provider' ? PROVIDER : NO_PROVIDER),
    });

    render(ConsentScreen, {
      props: { view: viewOf(consentState(walk), linksOf(...walk.answers), onLink) },
    });
    expect(
      screen.getByRole('heading', { name: 'Allow this method for dictation?' }),
    ).toBeInTheDocument();
    // A method that sends the audio away has the remembered answer alone, so no choice is drawn.
    const remembered = screen.queryByTestId('consent-remember');
    expect(remembered === null).toBe(!walk.answers.includes('yes'));
    if (remembered) await fireEvent.click(remembered);
    await fireEvent.click(screen.getByRole('button', { name: 'Allow' }));
    expect(onLink).toHaveBeenLastCalledWith('yes_remember', {
      remember: true,
      kind: walk.kind,
      revision: REVISION,
    });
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
    expect(onLink).toHaveBeenLastCalledWith('no', {
      remember: false,
      kind: walk.kind,
      revision: REVISION,
    });
    cleanup();

    render(SpeechLine, { props: { methods: OFF } });
    expect(screen.getByTestId('speech-line-status')).toHaveTextContent('no method allowed');
  });
});

/** @param label the label of a consent's field @returns the value that stands beside it */
function valueBeside(label: string): Element {
  const value = screen.getByText(label, { selector: 'dt' }).nextElementSibling;
  if (value === null) throw new Error(`nothing beside ${label}`);
  return value;
}

describe('the consents of the speech role', () => {
  it('says where the browser sends the audio and what never happens, from the catalogue', () => {
    render(ConsentScreen, {
      props: {
        view: viewOf(consentState(WALKS[0]), linksOf('yes_remember', 'no'), vi.fn()),
      },
    });

    expect(screen.getByText("The browser's recognition")).toBeInTheDocument();
    expect(valueBeside('Sends')).toHaveTextContent(
      "To the speech service of the browser you use: Chrome and Edge their maker's cloud service, Safari Apple's service or this device.",
    );
    expect(valueBeside('Never')).toHaveTextContent(
      "keeps a recording on this machine or in this browser, or uses the models that work your plans; what the chosen service keeps is that service's decision",
    );
    expect(screen.queryByText('Runs')).not.toBeInTheDocument();
  });

  it.each([
    ['en', 'Sends', 'A speech provider', 'To openai (https://api.openai.example).'],
    ['de', 'Sendet', 'Ein Sprach-Provider', 'An openai (https://api.openai.example).'],
  ] as Array<['en' | 'de', string, string, string]>)(
    'names the provider and the address the audio goes to beside the label (%s)',
    (locale, label, method, where) => {
      currentLocale.set(locale);
      messagesStore.set(loadMessages(locale));
      render(ConsentScreen, {
        props: {
          view: viewOf(consentState(WALKS[2]), linksOf('yes_remember', 'no'), vi.fn()),
        },
      });

      expect(screen.getByText(method)).toBeInTheDocument();
      expect(valueBeside(label)).toHaveTextContent(where);
    },
  );

  it('offers the local model its own answer: once, remembered, or not now', async () => {
    const onLink = vi.fn();
    render(ConsentScreen, {
      props: {
        view: viewOf(consentState(WALKS[1]), linksOf('yes', 'yes_remember', 'no'), onLink),
      },
    });

    await fireEvent.click(screen.getByRole('button', { name: 'Allow' }));

    expect(onLink).toHaveBeenCalledWith('yes', {
      remember: false,
      kind: 'scan_speech_model',
      revision: REVISION,
    });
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
    expect(onLink).toHaveBeenCalledWith('yes', {
      remember: false,
      kind: 'scan_speech_model',
      revision: REVISION,
    });
  });
});

describe('the line of the speech role', () => {
  it('reads that no method is allowed, says what the role does and offers the choice of methods', async () => {
    const onChoose = vi.fn();
    render(SpeechLine, { props: { methods: OFF, onChoose } });

    expect(
      screen.getByRole('heading', { name: 'Dictation · the speech role' }),
    ).toBeInTheDocument();
    expect(screen.getByTestId('speech-line-status')).toHaveTextContent('no method allowed');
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
    [
      'a model the engine does not run yet',
      {
        method: 'local',
        allowed: true,
        available: false,
        reason: 'local_transcription_unavailable',
        model: { name: 'whisper-small' },
      },
      '✗ not available yet: this machine cannot keep a local model off the network',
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
