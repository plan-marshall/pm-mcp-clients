import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { auditViewA11y, formatViolation } from './helpers/a11y.js';
import { openDecisionOnMock } from './helpers/mockRuntime.js';
import { pair, switchScenario } from './helpers/pairing.js';

/**
 * The app's microphone (PM-WF-24; `chat.adoc#microphone`) against the mock runtime, with the fake
 * microphone of Chromium: a generated tone, never a person's voice. The mock checks the form of the
 * recording (WAV, 16 kHz, one channel, 16 bit) and answers its scripted text.
 *
 * Every expectation waits on what the app shows, never on a timer.
 */

test.use({
  permissions: ['microphone'],
  // The headless browser has no prompt to ask with: the second switch answers it.
  launchOptions: {
    args: ['--use-fake-device-for-media-stream', '--use-fake-ui-for-media-stream'],
  },
});

/** What the scenario's transcription answers. */
const DICTATED = 'Add a retry to the upload step.';

/** A decision that waits: the walk of the settings leaves the scenario without one. */
const DECISION = {
  id: 'Q-061',
  revision: 1,
  title: 'Resolve rebase conflict',
  subject: 'plan fix-relay',
  scope: 'plan',
  plan: 'fix-relay',
  asking_phase: 'execute',
  asking_role: 'implement',
  blocks: 'plan',
  reversibility: 'reversible',
  parts: [
    {
      part_id: '1',
      question: 'How should the conflict be resolved?',
      answer_type: 'one_option',
      allow_own_words: true,
      options: [
        { key: '1', label: 'Merge main into the branch' },
        { key: '2', label: 'Rebase the branch' },
      ],
    },
  ],
};

const WIDTHS = [
  { name: 'phone', width: 390, height: 844 },
  { name: 'desktop', width: 1440, height: 900 },
];

/**
 * Allows methods of the speech role in the roles step, as the operator does.
 *
 * @param {import('@playwright/test').Page} page the page
 * @param {import('@playwright/test').APIRequestContext} request the request fixture
 * @param {{ provider?: boolean, model?: string }} methods whether a provider is allowed beside the
 *   local model, and the file of that model
 */
async function allowMethods(
  page,
  request,
  { provider = false, model = '~/models/ggml-small.bin' } = {},
) {
  expect(
    (await request.post(`${MOCK_RUNTIME_URL}/mock/goto/roles.review@later`)).ok(),
  ).toBeTruthy();
  await page.goto('/onboarding');
  await page.getByTestId('speech-choose').click();
  await page.getByTestId('speech-method-local-check').check();
  await page.getByTestId('speech-model-file').fill(model);
  if (provider) {
    await page.getByTestId('speech-method-provider-check').check();
    await page.getByTestId('speech-provider_id').fill('openai');
    await page.getByTestId('speech-base_url').fill('https://api.openai.example');
    await page.getByTestId('speech-model_id').fill('whisper-1');
    await page.getByTestId('speech-credential_key').fill('openai');
  }
  await page.getByTestId('speech-allow').click();
  const consent = page.getByTestId('consent-box');
  await expect(consent).toContainText('the program whisper-cli of a local speech model');
  await consent.getByTestId('consent-remember').check();
  await consent.locator('button.btn--primary').click();
  if (provider) {
    await expect(consent).toContainText('To openai (https://api.openai.example).');
    // A provider is allowed for later use only: one answer, so no choice is drawn.
    await consent.locator('button.btn--primary').click();
  }
  await expect(page.getByTestId('speech-line-status')).toHaveText(
    provider ? 'local model, provider' : 'local model',
  );
  await leaveTheWalk(page, request);
}

/**
 * Leaves the settings walk by its own links, back to the work it interrupted. A jump of the mock
 * (`/mock/goto`) would forget the methods the walk allowed.
 *
 * @param {import('@playwright/test').Page} page the page
 * @param {import('@playwright/test').APIRequestContext} request the request fixture
 */
async function leaveTheWalk(page, request) {
  const secret = await page.evaluate(() => localStorage.getItem('pm_device_secret'));
  // The way back to the settings is the later run's step_out, which needs its reason.
  const acts = [
    { path: 'settings', data: { reason: 'Went back to the settings' } },
    { path: 'settings/done', data: {} },
  ];
  for (const { path, data } of acts) {
    const left = await request.post(`${MOCK_RUNTIME_URL}/api/v1/onboarding/${path}`, {
      headers: { Authorization: `Bearer ${secret}` },
      data,
    });
    expect(left.ok(), `leaving by ${path}`).toBeTruthy();
  }
}

/**
 * Chooses the method of this browser in its settings.
 *
 * @param {import('@playwright/test').Page} page the page
 * @param {'local' | 'provider'} method the method
 */
async function chooseMethod(page, method) {
  await page.goto('/settings');
  await page.getByRole('tab', { name: 'This browser' }).click();
  await page.getByTestId(`browser-voice-method-${method}`).click();
  await expect(page.getByLabel('Language you dictate in')).toBeVisible();
}

/**
 * Speaks into the field a frame holds: presses the microphone and stops once sound arrived.
 *
 * @param {import('@playwright/test').Locator} frame the field with its microphone
 */
async function dictate(frame) {
  await frame.getByTestId('voice-start').click();
  // The time runs on once the microphone is open, so a second of it holds samples.
  await expect(frame.getByTestId('voice-time')).toHaveText('Recording · 0:01');
  await expect(frame.getByTestId('voice-level')).toBeVisible();
  await frame.getByTestId('voice-stop').click();
}

/**
 * Opens the chat of an ended plan and counts what the page sends into it.
 *
 * @param {import('@playwright/test').Page} page the page
 * @returns the composer, its frame and the turns the page sent
 */
async function openChat(page) {
  const turns = [];
  page.on('request', (request) => {
    if (request.method() === 'POST' && request.url().endsWith('/turns')) turns.push(request.url());
  });
  await page.goto('/plans/docs-typo');
  await page.getByTestId('action-chat').click();
  const frame = page.getByTestId('chat');
  await expect(frame.getByTestId('voice-start')).toBeVisible();
  return { composer: page.getByRole('textbox', { name: 'Your message' }), frame, turns };
}

/**
 * Audits the microphone and its field at both widths.
 *
 * @param {import('@playwright/test').Page} page the page
 * @param {string} state the name the report gives the state
 * @param {string} include the selector the audit stays inside
 */
async function expectNoA11yFindings(page, state, include = '.compose') {
  // A change of the width can shift the column window, whose columns slide in at a lower opacity
  // for a moment. The audit reads the colours at rest: without motion the slide does not run.
  await page.emulateMedia({ reducedMotion: 'reduce' });
  for (const { name, width, height } of WIDTHS) {
    await page.setViewportSize({ width, height });
    await expect(page.getByTestId('voice')).toBeAttached();
    const { violations } = await auditViewA11y(page, { include });
    const label = `${state} (${name})`;
    expect(violations.map((violation) => formatViolation(label, violation))).toEqual([]);
  }
  await page.emulateMedia({ reducedMotion: null });
}

test.describe('The microphone (PM-WF-24)', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'fully-onboarded');
    await page.setViewportSize({ width: 1440, height: 900 });
    await pair(page, request);
  });

  test('puts what was dictated into the chat and into own words, and sends nothing', async ({
    page,
    request,
  }) => {
    await allowMethods(page, request);
    await chooseMethod(page, 'local');

    const { composer, frame, turns } = await openChat(page);
    await composer.fill('First: . Then the rest.');
    await composer.evaluate((field) => field.setSelectionRange(7, 7));
    const sent = page.waitForRequest((candidate) => candidate.url().includes('/transcriptions'));
    await dictate(frame);

    await expect(composer).toHaveValue(`First: ${DICTATED}. Then the rest.`);
    const transcription = await sent;
    expect(new URL(transcription.url()).search).toBe('?method=local&project=pm-mcp-clients');
    expect(transcription.headers()['content-type']).toBe('audio/wav');
    // The text is typed, so the browser takes it back as it takes back any typing.
    await composer.press('ControlOrMeta+z');
    await expect(composer).toHaveValue('First: . Then the rest.');
    expect(turns).toEqual([]);

    const opened = await openDecisionOnMock(request, DECISION);
    expect(opened.ok()).toBeTruthy();
    await page.goto(`/decisions/${DECISION.id}`);
    const detail = page.getByTestId('decision-detail');
    await detail.getByRole('button', { name: 'In my own words' }).click();
    const box = detail.locator('.own-words-box');
    const decisionActs = [];
    page.on('request', (candidate) => {
      const { pathname } = new URL(candidate.url());
      if (candidate.method() === 'POST' && pathname.includes(`/decisions/${DECISION.id}/`)) {
        decisionActs.push(pathname.split('/').at(-1));
      }
    });
    await expectNoA11yFindings(page, 'the microphone of a prose area', '.own-words-box');
    await dictate(box);
    await expect(box.getByRole('textbox')).toHaveValue(DICTATED);
    // The operator's own act comes last and its answer is awaited: whatever the app had sent by
    // itself went out before it and stands in the lists.
    await box.getByRole('button', { name: 'Read back' }).click();
    await expect(detail).toContainText('I understood:');
    expect(decisionActs).toEqual(['interpret']);
    expect(turns).toEqual([]);
  });

  test('hands a recording the provider failed on to the local model', async ({ page, request }) => {
    await allowMethods(page, request, { provider: true });
    await chooseMethod(page, 'provider');
    const { composer, frame, turns } = await openChat(page);
    const failing = await request.post(`${MOCK_RUNTIME_URL}/mock/inject`, {
      data: { transcription: 'failed' },
    });
    expect(failing.ok()).toBeTruthy();
    const methods = [];
    page.on('request', (candidate) => {
      const { pathname, searchParams } = new URL(candidate.url());
      if (pathname.endsWith('/transcriptions')) methods.push(searchParams.get('method'));
    });

    await dictate(frame);

    await expect(frame.getByTestId('voice-message')).toContainText('Not turned into text: ');
    await expect(frame.getByRole('button', { name: 'Try again', exact: true })).toBeVisible();
    await expect(frame.getByRole('button', { name: 'Discard the recording' })).toBeVisible();
    await expectNoA11yFindings(page, 'a failed provider');
    await frame.getByRole('button', { name: 'Try again on this machine' }).click();

    await expect(composer).toHaveValue(DICTATED);
    expect(methods).toEqual(['provider', 'local']);
    expect(turns).toEqual([]);
  });

  test('stands accessible in every state, and Escape leaves the chat open', async ({
    page,
    request,
  }) => {
    await allowMethods(page, request);
    await chooseMethod(page, 'local');
    await expectSettingsAccessible(page);
    const { composer, frame } = await openChat(page);
    await expectNoA11yFindings(page, 'the microphone');

    await frame.getByTestId('voice-start').click();
    await expect(frame.getByTestId('voice-time')).toBeVisible();
    await expectNoA11yFindings(page, 'a recording');
    await page.keyboard.press('Escape');
    await expect(frame.getByTestId('voice-start')).toBeVisible();
    await expect(composer).toBeFocused();

    // The answer is held back until the state it leaves was looked at.
    let answer = () => {};
    const held = new Promise((resolve) => (answer = resolve));
    await page.route('**/api/v1/transcriptions?*', async (route) => {
      await held;
      await route.continue();
    });
    await request.post(`${MOCK_RUNTIME_URL}/mock/inject`, { data: { transcription: 'empty' } });
    await dictate(frame);
    await expect(frame.getByText('Turning it into text…')).toBeVisible();
    await expectNoA11yFindings(page, 'a transcription');
    answer();
    await expect(frame.getByTestId('voice-message')).toHaveText('Nothing heard');
    await expectNoA11yFindings(page, 'nothing heard');
    await composer.press('a');
    await expect(frame.getByTestId('voice-message')).toHaveText('');
  });

  test('says that no sound arrives, and that the model knows English only', async ({
    page,
    request,
  }) => {
    await allowMethods(page, request, { model: '~/models/ggml-small.en.bin' });
    await chooseMethod(page, 'local');
    // A device the system muted: the browser raises no error and marks its track.
    await page.addInitScript(() => {
      const devices = navigator.mediaDevices;
      const open = devices.getUserMedia.bind(devices);
      devices.getUserMedia = async (constraints) => {
        const stream = await open(constraints);
        for (const track of stream.getTracks())
          Object.defineProperty(track, 'muted', { value: true });
        return stream;
      };
    });
    const { frame } = await openChat(page);

    await frame.getByTestId('voice-start').click();
    await expect(frame.getByTestId('voice-message')).toHaveText(
      'The local model knows English only. Choose English to dictate with it.',
    );
    await expectNoA11yFindings(page, 'a model that knows English only');

    await page.goto('/settings');
    await page.getByRole('tab', { name: 'This browser' }).click();
    await page.getByLabel('Language you dictate in').selectOption('en');
    await page.goto('/plans/docs-typo');
    await page.getByTestId('action-chat').click();
    await frame.getByTestId('voice-start').click();
    await expect(frame.getByTestId('voice-message')).toHaveText('No sound from the microphone');
    await expectNoA11yFindings(page, 'a microphone that delivers nothing');
  });

  test('says how to allow a microphone the browser blocks', async ({ page, request }) => {
    await allowMethods(page, request);
    await chooseMethod(page, 'local');
    // The switches of this file answer the prompt with yes, so the refusal is the browser's stub.
    await page.addInitScript(() => {
      navigator.mediaDevices.getUserMedia = () =>
        Promise.reject(new DOMException('Permission denied', 'NotAllowedError'));
    });
    const { frame } = await openChat(page);

    await frame.getByTestId('voice-start').click();

    await expect(frame.getByTestId('voice-message')).toHaveText(
      'This browser blocks the microphone. Allow it in the site settings of this browser.',
    );
    await expectNoA11yFindings(page, 'a refused microphone');
  });
});

/** Audits the settings of this browser with the dictation chosen. */
async function expectSettingsAccessible(page) {
  const { violations } = await auditViewA11y(page, { include: '[data-testid="browser-settings"]' });
  expect(violations.map((found) => formatViolation('this browser', found))).toEqual([]);
}
