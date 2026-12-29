import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/svelte';
import { tick, type ComponentProps } from 'svelte';
import { afterEach, beforeEach, describe, expect, it, onTestFinished, vi } from 'vitest';
import { apiClient, type SpeechMethodState } from '../api/client';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import CommandPalette from '../shell/CommandPalette.svelte';
import { ensureProjectMethods, forgetProjectMethods } from '../stores/projectSpeech';
import { runtimeStore } from '../stores/runtime';
import { closeCommandPalette } from '../stores/searchIndex';
import { FakeMicrophone } from '../test/voice';
import type { OpenSource } from '../voice/recorder';
import { get } from 'svelte/store';
import VoiceFixture from '../dev/VoiceFixture.svelte';
import ActMenu from './ActMenu.svelte';
import ShortcutHelp, { closeShortcutHelp, openShortcutHelp } from './ShortcutHelp.svelte';
import { registerShortcut } from './shortcuts';
import VoiceInput from './VoiceInput.svelte';
import VoiceFields from '../../test/fixtures/VoiceFieldsFixture.svelte';
import { chooseVoiceLanguage, chooseVoiceMethod, voiceMethodStore } from '../voice/preferences';

const device = vi.hoisted(() => ({ current: null as unknown as FakeMicrophone }));

vi.mock('../voice/microphone', () => ({
  canRecord: () => true,
  openMicrophone: ((onsamples, signal) =>
    device.current.open(onsamples, signal)) satisfies OpenSource,
}));

const LOCAL: SpeechMethodState = { method: 'local', allowed: true, available: true };
const LOCAL_ENGLISH: SpeechMethodState = { ...LOCAL, model: { english_only: true } };
const PROVIDER: SpeechMethodState = { method: 'provider', allowed: true, available: true };
const BROWSER: SpeechMethodState = { method: 'browser', allowed: true, available: true };

function allow(...methods: SpeechMethodState[]): void {
  runtimeStore.update((state) => ({ ...state, machineSpeech: { methods } }));
}

/** An answer of the runtime the test gives when it wants to. */
function answers() {
  const waiting: { resolve: (text: string) => void; reject: (error: unknown) => void }[] = [];
  const transcribe = vi
    .spyOn(apiClient, 'transcribe')
    .mockImplementation(() => new Promise((resolve, reject) => waiting.push({ resolve, reject })));
  return { transcribe, waiting };
}

function failure(reason?: string): Error {
  return Object.assign(new Error('transcription_failed'), {
    body: { error: 'transcription_failed', reason },
  });
}

/** The runtime's answer to a read of the effective configuration, by project. */
function configured(narrowing: Record<string, readonly string[] | Error | undefined>) {
  vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
  vi.spyOn(apiClient, 'getMachineSpeech').mockRejectedValue(new Error('network_offline'));
  return vi.spyOn(apiClient, 'request').mockImplementation(async (_method, path) => {
    const query = new URLSearchParams(path.slice(path.indexOf('?')));
    const methods = narrowing[query.get('project') ?? ''];
    if (methods instanceof Error || !path.startsWith('/api/v1/config?')) throw methods;
    const entries = methods
      ? [{ key: 'transcribe.methods', value: methods, origin: 'project', revision: 0 }]
      : [];
    return entries as never;
  });
}

function renderFields(props: Partial<ComponentProps<typeof VoiceFields>> = {}) {
  const names = { panel: 'Panel', composer: 'Composer', send: 'Send', prose: 'Prose' };
  return render(VoiceFields, { names, ...props });
}

const prose = () => within(screen.getByTestId('prose-field'));
const proseField = () => screen.getByTestId<HTMLTextAreaElement>('prose');
const message = () => prose().getByTestId('voice-message').textContent;

async function press(testid: string): Promise<void> {
  await fireEvent.click(prose().getByTestId(testid));
}

/** Presses the microphone of the prose field and speaks one block into it. */
async function dictate(): Promise<void> {
  await press('voice-start');
  await prose().findByTestId('voice-time');
  device.current.block();
}

async function dictateAndStop(): Promise<void> {
  await dictate();
  await press('voice-stop');
}

describe('VoiceInput (PM-WF-24)', () => {
  beforeEach(() => {
    device.current = new FakeMicrophone();
    chooseVoiceMethod('local');
    chooseVoiceLanguage('');
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    allow(LOCAL);
  });

  afterEach(() => {
    cleanup();
    closeCommandPalette();
    closeShortcutHelp();
    vi.useRealTimers();
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
    forgetProjectMethods();
    runtimeStore.update((state) => ({ ...state, machineSpeech: undefined }));
  });

  describe('where it stands', () => {
    it('offers the microphone by its name', () => {
      renderFields();
      expect(prose().getByRole('button', { name: 'Dictate' })).toBeVisible();
    });

    it.each([
      ['not allowed', () => allow({ ...LOCAL, allowed: false })],
      ['not available', () => allow({ ...LOCAL, available: false, reason: 'model_not_found' })],
      ['not chosen for this browser', () => chooseVoiceMethod('off')],
      ['another one than the chosen', () => allow(PROVIDER)],
    ])('draws nothing where the method is %s', (_why, arrange) => {
      arrange();
      renderFields();
      expect(screen.queryAllByTestId('voice-start')).toEqual([]);
      expect(screen.queryAllByTestId('voice')).toEqual([]);
    });

    it('offers no recognition in a browser that has none', () => {
      allow(BROWSER);
      chooseVoiceMethod('browser');
      renderFields();
      expect(screen.queryAllByTestId('voice-start')).toEqual([]);
    });

    it('opens no microphone until it is pressed', () => {
      renderFields();
      expect(device.current.opened).toBe(0);
    });
  });

  describe('a dictation', () => {
    it('records, turns the recording into text and inserts it without sending', async () => {
      const { transcribe, waiting } = answers();
      const onsend = vi.fn();
      const oninput = vi.fn();
      renderFields({ onsend, oninput });

      await dictate();
      expect(prose().getByTestId('voice-time').textContent?.trim()).toBe('Recording · 0:00');
      expect(prose().getByTestId('voice-level')).toHaveAttribute('aria-hidden', 'true');
      await press('voice-stop');
      expect(device.current.isOpen).toBe(false);
      expect(prose().getByText('Turning it into text…')).toBeVisible();

      waiting[0].resolve('Add a retry.');
      await waitFor(() => expect(proseField()).toHaveValue('Add a retry.'));

      const [method, recording, field] = transcribe.mock.calls[0];
      expect(method).toBe('local');
      expect(String.fromCharCode(...recording.subarray(0, 4))).toBe('RIFF');
      expect(field).toEqual({ project: 'beta', language: '' });
      expect(oninput).toHaveBeenCalledExactlyOnceWith('Add a retry.');
      expect(onsend).not.toHaveBeenCalled();
      expect(prose().getByTestId('voice-start')).toBeVisible();
    });

    it.each([
      ['at the cursor', 'Fix the relay', 4, 4, 'Fix in the relay', 7],
      ['over a selection', 'Fix a the relay', 4, 5, 'Fix in the relay', 6],
      ['at the end', 'Done.', 5, 5, 'Done. in', 8],
    ])('puts the text %s', async (_where, text, from, to, expected, cursor) => {
      const { waiting } = answers();
      renderFields({ text });
      proseField().setSelectionRange(from, to);

      await dictateAndStop();
      waiting[0].resolve(' in ');

      await waitFor(() => expect(proseField()).toHaveValue(expected));
      expect(proseField().selectionStart).toBe(cursor);
    });

    it('inserts markup as the text it is', async () => {
      const { waiting } = answers();
      renderFields();
      await dictateAndStop();
      waiting[0].resolve('<img src=x onerror=alert(1)>');
      await waitFor(() => expect(proseField()).toHaveValue('<img src=x onerror=alert(1)>'));
      expect(document.querySelector('img')).toBeNull();
    });

    it('does not send from the composer either', async () => {
      const { waiting } = answers();
      const onsend = vi.fn();
      renderFields({ onsend });
      const [composer] = screen.getAllByTestId('voice-start');
      await fireEvent.click(composer);
      await screen.findByTestId('voice-time');
      device.current.block();
      await fireEvent.click(screen.getByTestId('voice-stop'));
      waiting[0].resolve('Go on.');
      await waitFor(() => expect(screen.getByTestId('composer')).toHaveValue('Go on.'));
      expect(onsend).not.toHaveBeenCalled();
    });

    it('tells the changing level and time outside every live region', async () => {
      renderFields();
      await dictate();
      for (const part of ['voice-time', 'voice-level']) {
        expect(prose().getByTestId(part).closest('[role="status"], [aria-live]')).toBeNull();
      }
      expect(message()).toBe('');
    });

    it('moves the focus to the act that ends the recording and back to the field', async () => {
      answers();
      renderFields();
      await press('voice-start');
      await waitFor(() => expect(prose().getByTestId('voice-stop')).toHaveFocus());
      await press('voice-cancel');
      expect(proseField()).toHaveFocus();
    });
  });

  describe('cancelling', () => {
    it('drops the recording by the button', async () => {
      const { transcribe } = answers();
      renderFields();
      await dictate();
      await press('voice-cancel');
      expect(device.current.isOpen).toBe(false);
      expect(transcribe).not.toHaveBeenCalled();
      expect(prose().getByTestId('voice-start')).toBeVisible();
    });

    it('drops it by Escape and leaves the panel around the field open', async () => {
      const { transcribe } = answers();
      const onclose = vi.fn();
      renderFields({ onclose });
      await dictate();

      await fireEvent.keyDown(proseField(), { key: 'Escape' });
      expect(device.current.isOpen).toBe(false);
      expect(transcribe).not.toHaveBeenCalled();
      expect(onclose).not.toHaveBeenCalled();

      await fireEvent.keyDown(proseField(), { key: 'Escape' });
      expect(onclose).toHaveBeenCalledOnce();
    });

    it('leaves the first Escape to a command palette opened over the recording', async () => {
      const { transcribe } = answers();
      render(CommandPalette);
      const target = document.createElement('textarea');
      document.body.append(target);
      onTestFinished(() => target.remove());
      render(VoiceInput, { target });
      await fireEvent.click(screen.getByTestId('voice-start'));
      await screen.findByTestId('voice-time');
      await fireEvent.keyDown(target, { key: 'k', code: 'KeyK', ctrlKey: true });

      await fireEvent.keyDown(screen.getByRole('combobox'), { key: 'Escape' });
      expect(screen.queryByTestId('command-palette')).toBeNull();
      expect(screen.getByTestId('voice-time')).toBeVisible();
      expect(device.current.isOpen).toBe(true);

      await fireEvent.keyDown(target, { key: 'Escape' });
      expect(screen.queryByTestId('voice-time')).toBeNull();
      expect(device.current.isOpen).toBe(false);
      expect(transcribe).not.toHaveBeenCalled();
    });

    it.each([
      [
        'a menu',
        'menu',
        () => {
          const items = [{ id: 'rename', label: 'Rename' }];
          const { rerender } = render(ActMenu, { items, label: 'More acts', open: false });
          return () => rerender({ open: true });
        },
      ],
      [
        'a dialog',
        'dialog',
        () => {
          render(ShortcutHelp);
          return async () => openShortcutHelp();
        },
      ],
    ])('leaves the first Escape to %s opened over the recording', async (_what, role, mount) => {
      const { transcribe } = answers();
      const open = mount();
      const target = document.createElement('textarea');
      document.body.append(target);
      onTestFinished(() => target.remove());
      render(VoiceInput, { target });
      await fireEvent.click(screen.getByTestId('voice-start'));
      await screen.findByTestId('voice-time');
      await open();
      const layer = await screen.findByRole(role);
      await waitFor(() => expect(layer).toContainElement(document.activeElement as HTMLElement));

      await fireEvent.keyDown(document.activeElement ?? layer, { key: 'Escape' });
      expect(screen.queryByTestId('voice-time')).toBeVisible();
      expect(device.current.isOpen).toBe(true);
      expect(screen.queryByRole(role)).toBeNull();

      await fireEvent.keyDown(target, { key: 'Escape' });
      expect(screen.queryByTestId('voice-time')).toBeNull();
      expect(device.current.isOpen).toBe(false);
      expect(transcribe).not.toHaveBeenCalled();
    });

    it('closes the microphone when the field leaves the page', async () => {
      const view = renderFields();
      await dictate();
      view.unmount();
      expect(device.current.isOpen).toBe(false);
    });

    it('drops a text that arrives once the field is about something else', async () => {
      const { waiting } = answers();
      const oninput = vi.fn();
      const view = renderFields({ oninput });
      await dictateAndStop();
      await view.rerender({ subject: 'two' });
      waiting[0].resolve('For the first.');
      await waitFor(() => expect(prose().getByTestId('voice-start')).toBeVisible());
      expect(oninput).not.toHaveBeenCalled();
      expect(proseField()).toHaveValue('');
    });

    it('ends the recording of one field as its stop act when another begins', async () => {
      const { transcribe } = answers();
      renderFields();
      const composer = screen.getAllByTestId('voice-start')[0];
      await dictate();
      await fireEvent.click(composer);
      await waitFor(() => expect(device.current.opened).toBe(2));
      expect(transcribe).toHaveBeenCalledOnce();
      expect(transcribe.mock.calls[0][2]).toMatchObject({ project: 'beta' });
      expect(screen.getAllByTestId('voice-time')).toHaveLength(1);
    });
  });

  describe('what goes wrong', () => {
    it('says how to allow a refused microphone, until the next start', async () => {
      device.current.failure = new DOMException('no', 'NotAllowedError');
      renderFields();
      await press('voice-start');
      await waitFor(() =>
        expect(message()).toBe(
          'This browser blocks the microphone. Allow it in the site settings of this browser.',
        ),
      );
      await fireEvent.keyDown(proseField(), { key: 'a' });
      expect(message()).not.toBe('');
      expect(prose().getByTestId('voice-start')).toBeVisible();
    });

    it('says so where there is no microphone', async () => {
      device.current.failure = new DOMException('no', 'NotFoundError');
      renderFields();
      await press('voice-start');
      await waitFor(() => expect(message()).toBe('No sound from the microphone'));
      expect(proseField()).toHaveFocus();
    });

    it('goes on while the page around the field draws again', async () => {
      const { transcribe } = answers();
      const { rerender } = renderFields({ project: 'beta' });
      await dictate();
      await rerender({ project: 'gamma' });
      expect(prose().getByTestId('voice-time')).toBeVisible();
      await press('voice-stop');
      expect(transcribe).toHaveBeenCalledOnce();
    });

    it('keeps a text for a field that takes none until it takes text again', async () => {
      const { waiting } = answers();
      const { rerender } = renderFields();
      await dictateAndStop();
      await rerender({ disabled: true });
      expect(prose().getByText('Turning it into text…')).toBeVisible();
      waiting[0].resolve('Late.');
      await waitFor(() => expect(prose().queryByText('Turning it into text…')).toBeNull());
      await tick();
      expect(proseField()).toHaveValue('');

      await rerender({ disabled: false });

      await waitFor(() => expect(proseField()).toHaveValue('Late.'));
    });

    it('drops a text it kept once the field is about another thing', async () => {
      const { waiting } = answers();
      const { rerender } = renderFields();
      await dictateAndStop();
      await rerender({ disabled: true });
      waiting[0].resolve('For the first.');
      await prose().findByTestId('voice-start');

      await rerender({ subject: 'two' });
      await rerender({ disabled: false });

      await tick();
      expect(proseField()).toHaveValue('');
    });

    it('leaves the other shortcuts of a page without a dialog alone', async () => {
      const palette = vi.fn();
      const forget = registerShortcut({
        id: 'test.palette',
        scope: 'global',
        keys: 'Mod+K',
        labelKey: 'common.action.cancel',
        handler: palette,
      });
      const target = document.createElement('textarea');
      document.body.append(target);
      render(VoiceInput, { target });
      await fireEvent.click(screen.getByTestId('voice-start'));
      await screen.findByTestId('voice-time');

      await fireEvent.keyDown(target, { key: 'k', code: 'KeyK', ctrlKey: true });
      expect(palette).toHaveBeenCalledOnce();
      await fireEvent.keyDown(target, { key: 'Escape' });

      expect(screen.queryByTestId('voice-time')).toBeNull();
      forget();
      target.remove();
    });

    it('keeps the recording of a failure for a second try with the same bytes', async () => {
      const { transcribe, waiting } = answers();
      renderFields();
      await dictateAndStop();
      waiting[0].reject(failure('error.local_transcription_unavailable.cause'));
      await prose().findByTestId('voice-retry');
      expect(message()).toMatch(/^Not turned into text: ./);
      expect(message()).not.toContain('error.');

      await press('voice-retry');
      waiting[1].resolve('Second try.');
      await waitFor(() => expect(proseField()).toHaveValue('Second try.'));
      expect(transcribe.mock.calls[1][1]).toBe(transcribe.mock.calls[0][1]);
    });

    it.each([
      [
        'the reason the method gave',
        failure('error.transcription_not_allowed.cause'),
        'The machine or the project does not allow this method, its consent is not given, or the local model knows English only.',
      ],
      [
        'the cause of the error where the reason is no text',
        failure('no.such.key'),
        'The local speech model or the speech provider failed; the runtime kept nothing of the recording.',
      ],
    ])('names %s', async (_what, error, reason) => {
      const { waiting } = answers();
      renderFields();
      await dictateAndStop();
      waiting[0].reject(error);
      await waitFor(() => expect(message()).toBe(`Not turned into text: ${reason}`));
    });

    it('says in German that the runtime kept nothing, beside the second try with it', async () => {
      currentLocale.set('de');
      messagesStore.set(loadMessages('de'));
      const { waiting } = answers();
      renderFields();
      await dictateAndStop();
      waiting[0].reject(failure());
      expect(await prose().findByTestId('voice-retry')).toBeVisible();
      expect(message()).toBe(
        'Nicht in Text umgewandelt: Das lokale Sprachmodell oder der Sprach-Provider ist gescheitert; die Runtime hat von der Aufnahme nichts behalten.',
      );
    });

    it('drops the recording of a failure when it is discarded', async () => {
      const { transcribe, waiting } = answers();
      renderFields();
      await dictateAndStop();
      waiting[0].reject(failure());
      await prose().findByTestId('voice-discard');
      await press('voice-discard');
      expect(message()).toBe('');
      expect(prose().getByTestId('voice-start')).toBeVisible();
      expect(transcribe).toHaveBeenCalledOnce();
    });

    it.each([
      ['a key', () => fireEvent.keyDown(proseField(), { key: 'a' })],
      ['a press', () => fireEvent.pointerDown(proseField())],
    ])('says that nothing was heard until %s', async (_what, act) => {
      const { waiting } = answers();
      const oninput = vi.fn();
      renderFields({ oninput });
      await dictateAndStop();
      waiting[0].resolve(' ');
      await waitFor(() => expect(message()).toBe('Nothing heard'));
      expect(oninput).not.toHaveBeenCalled();
      await act();
      expect(message()).toBe('');
    });

    it('says that no sound arrives, takes it back, and ends with it', async () => {
      vi.useFakeTimers();
      const { transcribe } = answers();
      renderFields();
      await press('voice-start');
      await vi.advanceTimersByTimeAsync(2000);
      expect(message()).toBe('No sound from the microphone');
      expect(prose().queryByTestId('voice-level')).toBeNull();

      device.current.block(0);
      await vi.advanceTimersByTimeAsync(0);
      expect(message()).toBe('');
      await press('voice-cancel');

      await press('voice-start');
      await vi.advanceTimersByTimeAsync(12_000);
      expect(message()).toBe('No sound from the microphone');
      expect(prose().getByTestId('voice-start')).toBeVisible();
      expect(transcribe).not.toHaveBeenCalled();
      expect(proseField()).toHaveFocus();
    });

    it('leaves the focus where the operator went when it ends by itself', async () => {
      vi.useFakeTimers();
      renderFields();
      await press('voice-start');
      await vi.advanceTimersByTimeAsync(0);
      const elsewhere = screen.getByRole('button', { name: 'Send' });
      elsewhere.focus();
      await vi.advanceTimersByTimeAsync(12_000);
      expect(prose().getByTestId('voice-start')).toBeVisible();
      expect(elsewhere).toHaveFocus();
    });
  });

  describe('after a failed provider', () => {
    async function failProvider(...methods: SpeechMethodState[]) {
      const answered = answers();
      allow(...methods);
      chooseVoiceMethod('provider');
      renderFields();
      await dictateAndStop();
      answered.waiting[0].reject(failure());
      await prose().findByTestId('voice-retry');
      return answered;
    }

    it('offers the local model, which takes the same recording and stays with it', async () => {
      const { transcribe, waiting } = await failProvider(PROVIDER, LOCAL);
      expect(transcribe).toHaveBeenCalledOnce();

      await fireEvent.click(prose().getByRole('button', { name: 'Try again on this machine' }));
      waiting[1].reject(failure());
      await prose().findByTestId('voice-retry');
      expect(prose().queryByTestId('voice-retry-local')).toBeNull();
      await press('voice-retry');

      expect(transcribe.mock.calls.map(([method]) => method)).toEqual([
        'provider',
        'local',
        'local',
      ]);
      expect(new Set(transcribe.mock.calls.map(([, recording]) => recording)).size).toBe(1);
    });

    it.each([
      ['is not allowed', { ...LOCAL, allowed: false }, ''],
      ['is not available', { ...LOCAL, available: false }, ''],
      ['knows English only and the language is detected', LOCAL_ENGLISH, ''],
      ['knows English only and German is chosen', LOCAL_ENGLISH, 'de'],
    ])('does not offer a local model that %s', async (_why, local, language) => {
      chooseVoiceLanguage(language);
      await failProvider(PROVIDER, local);
      expect(prose().queryByTestId('voice-retry-local')).toBeNull();
    });

    it('offers a model that knows English only for English', async () => {
      chooseVoiceLanguage('en');
      await failProvider(PROVIDER, LOCAL_ENGLISH);
      expect(prose().getByTestId('voice-retry-local')).toBeVisible();
    });

    it('takes back the second try of a local model that came to know English only', async () => {
      const { waiting } = answers();
      renderFields();
      await dictateAndStop();
      waiting[0].reject(failure());
      await prose().findByTestId('voice-retry');

      allow(LOCAL_ENGLISH);

      await waitFor(() => expect(prose().queryByTestId('voice-retry')).toBeNull());
    });

    it('never offers the provider after a failed local model', async () => {
      const { waiting } = answers();
      allow(PROVIDER, LOCAL);
      renderFields();
      await dictateAndStop();
      waiting[0].reject(failure());
      await prose().findByTestId('voice-retry');
      expect(
        prose()
          .getAllByRole('button')
          .map((button) => button.textContent?.trim()),
      ).toEqual(['Try again', 'Discard the recording']);
    });
  });

  describe('the method and the language', () => {
    it.each(['', 'de'])(
      'starts no recording with an English-only model for "%s"',
      async (language) => {
        allow(LOCAL_ENGLISH);
        chooseVoiceLanguage(language);
        renderFields();
        await press('voice-start');
        expect(message()).toBe(
          'The local model knows English only. Choose English to dictate with it.',
        );
        expect(device.current.opened).toBe(0);
      },
    );

    it('starts it for English and sends the language', async () => {
      const { transcribe } = answers();
      allow(LOCAL_ENGLISH);
      chooseVoiceLanguage('en');
      renderFields();
      await dictateAndStop();
      expect(transcribe.mock.calls[0][2]).toEqual({ project: 'beta', language: 'en' });
    });

    it('takes the button away when the method is withdrawn, and takes no other', async () => {
      allow(LOCAL, PROVIDER);
      renderFields();
      expect(screen.getAllByTestId('voice-start')).toHaveLength(2);
      allow({ ...LOCAL, available: false, reason: 'consent_missing' }, PROVIDER);
      await waitFor(() => expect(screen.queryAllByTestId('voice-start')).toEqual([]));
    });

    it('ends the recording of a method that is withdrawn', async () => {
      const { transcribe } = answers();
      renderFields();
      await dictate();
      allow(PROVIDER);
      await waitFor(() => expect(device.current.isOpen).toBe(false));
      expect(transcribe).not.toHaveBeenCalled();
    });
  });

  describe("the browser's recognition", () => {
    class FakeRecognition {
      static last: FakeRecognition;
      lang = '';
      continuous = false;
      interimResults = true;
      onstart: (() => void) | null = null;
      onend: (() => void) | null = null;
      onerror: ((event: { error: string }) => void) | null = null;
      onresult: ((event: { results: unknown[] }) => void) | null = null;
      start = vi.fn(() => this.onstart?.());
      stop = vi.fn(() => this.onend?.());
      abort = vi.fn(() => this.onend?.());
      constructor() {
        FakeRecognition.last = this;
      }
      hears(...texts: string[]): void {
        this.onresult?.({
          results: texts.map((transcript) => ({ isFinal: true, 0: { transcript } })),
        });
      }
    }

    beforeEach(async () => {
      vi.stubGlobal('webkitSpeechRecognition', FakeRecognition);
      allow(BROWSER);
      chooseVoiceMethod('browser');
      configured({});
      await Promise.all(['alpha', 'beta'].map(ensureProjectMethods));
    });

    it.each([
      ['the chosen language', 'fr', 'fr'],
      ["the app's while none is chosen", '', 'de'],
    ])('is given %s', async (_which, chosen, expected) => {
      currentLocale.set('de');
      chooseVoiceLanguage(chosen);
      renderFields();
      await press('voice-start');
      expect(FakeRecognition.last.lang).toBe(expected);
    });

    it('inserts what it heard, without a recording or a request', async () => {
      const { transcribe } = answers();
      renderFields();
      await press('voice-start');
      expect(prose().getByTestId('voice-time')).toBeVisible();
      expect(prose().queryByTestId('voice-level')).toBeNull();
      FakeRecognition.last.hears('Add a', ' retry.');
      await press('voice-stop');
      expect(proseField()).toHaveValue('Add a retry.');
      expect(transcribe).not.toHaveBeenCalled();
      expect(device.current.opened).toBe(0);
    });

    it('drops what it heard when it is cancelled', async () => {
      renderFields();
      await press('voice-start');
      FakeRecognition.last.hears('Never mind');
      await press('voice-cancel');
      expect(FakeRecognition.last.abort).toHaveBeenCalledOnce();
      expect(proseField()).toHaveValue('');
    });

    it('says so where it does not even start, and can be started again', async () => {
      renderFields();
      vi.stubGlobal(
        'webkitSpeechRecognition',
        class extends FakeRecognition {
          start = vi.fn(() => {
            throw new DOMException('no', 'InvalidStateError');
          });
        },
      );
      await press('voice-start');
      await waitFor(() => expect(message()).toMatch(/^This browser's recognition failed/));
      expect(prose().getByTestId('voice-start')).toBeVisible();
    });

    it('ends at 120 seconds', async () => {
      vi.useFakeTimers();
      renderFields();
      await press('voice-start');
      await vi.advanceTimersByTimeAsync(119_750);
      expect(FakeRecognition.last.stop).not.toHaveBeenCalled();
      await vi.advanceTimersByTimeAsync(250);
      expect(FakeRecognition.last.stop).toHaveBeenCalledOnce();
    });

    it.each([
      ['no-speech', 'Nothing heard'],
      [
        'not-allowed',
        'This browser blocks the microphone. Allow it in the site settings of this browser.',
      ],
      ['audio-capture', 'No sound from the microphone'],
      [
        'network',
        "This browser's recognition failed. Try again, or choose another method in the settings of this browser.",
      ],
    ])('says what its error %s means', async (error, expected) => {
      renderFields();
      await press('voice-start');
      FakeRecognition.last.onerror?.({ error });
      FakeRecognition.last.onend?.();
      await waitFor(() => expect(message()).toBe(expected));
    });
  });

  describe('in a field of a project that narrows the methods', () => {
    const NONE = 'This project allows no dictation that this browser can use.';
    const OTHER =
      'This project does not allow the method this browser dictates with. Choose another in the settings of this browser.';
    const UNREAD =
      "What this project allows could not be read. Until it is, this browser's recognition stays off.";

    /** The microphone of the prose field once it is off, and the reason it gives. */
    async function reasonOff(): Promise<string | null> {
      const microphone = await prose().findByTestId('voice-start');
      await waitFor(() => expect(microphone).toHaveAttribute('aria-disabled', 'true'));
      return document.getElementById(microphone.getAttribute('aria-describedby')!)!.textContent;
    }

    beforeEach(() => allow(LOCAL, PROVIDER));

    it('stands there with the one method the project allows', async () => {
      const read = configured({ beta: ['local'] });
      renderFields();
      await waitFor(() => expect(read).toHaveBeenCalledWith('GET', '/api/v1/config?project=beta'));
      await tick();
      expect(prose().getByTestId('voice-start')).not.toHaveAttribute('aria-disabled');
      await dictate();
      expect(device.current.isOpen).toBe(true);
    });

    it('is off with its reason where the project leaves out the chosen method, and takes no other', async () => {
      configured({ beta: ['provider'] });
      renderFields();
      expect(await reasonOff()).toBe(OTHER);
      await press('voice-start');
      expect(device.current.opened).toBe(0);
    });

    it.each([
      ['en', NONE],
      ['de', 'Dieses Projekt erlaubt kein Diktat, das dieser Browser nutzen kann.'],
    ])('is off with its reason where the project allows none, in %s', async (locale, reason) => {
      currentLocale.set(locale as 'en' | 'de');
      messagesStore.set(loadMessages(locale));
      configured({ beta: [] });
      renderFields();
      expect(await reasonOff()).toBe(reason);
      await press('voice-start');
      expect(device.current.opened).toBe(0);
    });

    it('leaves the field of another project as the machine has it', async () => {
      configured({ beta: [] });
      renderFields();
      await reasonOff();
      const composer = screen
        .getAllByTestId('voice-start')
        .find((one) => !prose().queryAllByTestId('voice-start').includes(one));
      expect(composer).not.toHaveAttribute('aria-disabled');
    });

    it('asks nothing for a field without a project', async () => {
      const read = configured({});
      render(VoiceInput, { props: { target: document.createElement('textarea') } });
      expect(await screen.findByTestId('voice-start')).not.toHaveAttribute('aria-disabled');
      expect(read).not.toHaveBeenCalled();
    });

    it('never offers the local model a project leaves out after a failed provider', async () => {
      configured({ beta: ['provider'] });
      const { waiting } = answers();
      chooseVoiceMethod('provider');
      renderFields();
      await dictateAndStop();
      waiting[0].reject(failure());
      await prose().findByTestId('voice-retry');
      expect(prose().queryByTestId('voice-retry-local')).toBeNull();
    });

    describe("with the browser's recognition", () => {
      const start = vi.fn();

      beforeEach(() => {
        start.mockClear();
        vi.stubGlobal(
          'webkitSpeechRecognition',
          class {
            start = start;
            abort = () => {};
          },
        );
        allow(BROWSER);
        chooseVoiceMethod('browser');
      });

      it('offers it only once the project is known to allow it', async () => {
        let answer: (entries: unknown) => void = () => {};
        configured({}).mockReturnValue(new Promise((resolve) => (answer = resolve)) as never);
        renderFields();
        expect(prose().queryByTestId('voice-start')).toBeNull();

        answer([{ key: 'transcribe.methods', value: ['browser'], origin: 'machine', revision: 0 }]);

        expect(await prose().findByTestId('voice-start')).not.toHaveAttribute('aria-disabled');
      });

      it('never starts it where the project leaves it out', async () => {
        configured({ beta: ['local'] });
        renderFields();
        expect(await reasonOff()).toBe(NONE);
        await press('voice-start');
        expect(start).not.toHaveBeenCalled();
      });

      it('says so where the project could not be read', async () => {
        configured({ beta: new Error('network_offline'), alpha: new Error('network_offline') });
        renderFields();
        expect(await reasonOff()).toBe(UNREAD);
      });
    });
  });

  it('puts back what the machine and the browser had once the last fixture of the page leaves', () => {
    const role = { methods: [PROVIDER] };
    allow(PROVIDER);
    chooseVoiceMethod('off');
    const light = render(VoiceFixture);
    const dark = render(VoiceFixture);

    light.unmount();
    expect(get(voiceMethodStore)).toBe('local');
    dark.unmount();

    expect(get(voiceMethodStore)).toBe('off');
    expect(get(runtimeStore).machineSpeech).toEqual(role);
  });
});
