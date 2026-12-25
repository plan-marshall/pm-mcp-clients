import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiClient } from './client';

/** The bytes stand for a recording; the client hands them on without reading them. */
const RECORDING = new Uint8Array([82, 73, 70, 70]);

describe('transcribing a recording (PM-WF-24)', () => {
  let client: ApiClient;
  let request: ReturnType<typeof vi.fn<typeof fetch>>;

  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'pmw_secret');
    client = new ApiClient('http://localhost:7420');
    request = vi.fn<typeof fetch>(async () => Response.json({ text: 'Add a retry.' }));
    vi.stubGlobal('fetch', request);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it.each([
    [
      'the project and the chosen language',
      { project: 'a b&c', language: 'de' },
      '?method=local&project=a+b%26c&language=de',
    ],
    [
      'no language where it is detected',
      { project: 'relay', language: '' },
      '?method=local&project=relay',
    ],
    ['no project where the field has none', {}, '?method=local'],
  ])('sends the bytes as a WAV with %s', async (_what, field, query) => {
    const text = await client.transcribe('local', RECORDING, field);

    expect(text).toBe('Add a retry.');
    const [address, sent] = request.mock.calls[0];
    expect(address).toBe(`http://localhost:7420/api/v1/transcriptions${query}`);
    expect(sent?.method).toBe('POST');
    expect(sent?.body).toBe(RECORDING);
    expect(new Headers(sent?.headers).get('Content-Type')).toBe('audio/wav');
  });

  it('waits longer than the 60 seconds the runtime works on it', async () => {
    const limit = vi.spyOn(AbortSignal, 'timeout');

    await client.transcribe('provider', RECORDING, {});

    expect(limit).toHaveBeenCalledExactlyOnceWith(75_000);
  });

  it('ends with the reason the method gave', async () => {
    request.mockResolvedValue(
      Response.json(
        { error: 'transcription_failed', reason: 'error.transcription_failed.cause' },
        { status: 502 },
      ),
    );

    await expect(client.transcribe('provider', RECORDING, {})).rejects.toMatchObject({
      message: 'transcription_failed',
      status: 502,
      body: { reason: 'error.transcription_failed.cause' },
    });
  });

  it.each<[string, () => Promise<unknown>]>([
    ['a transcription', () => client.transcribe('provider', RECORDING, {})],
    ['a pairing', () => client.pair('KXQB-MRTN')],
    ['a change of the settings', () => client.updatePlanSettings('fix-relay', 'lane', null, 1)],
  ])('tells a refusal of %s whose reason never arrives as a wait that ended', async (_, send) => {
    const limit = new AbortController();
    vi.spyOn(AbortSignal, 'timeout').mockReturnValue(limit.signal);
    const refusal = new Response(null, { status: 502 });
    vi.spyOn(refusal, 'json').mockImplementation(async () => {
      limit.abort();
      throw new DOMException('cut off', 'AbortError');
    });
    request.mockResolvedValue(refusal);

    await expect(send()).rejects.toThrow('timeout');
  });

  it('hands on that the field no longer waits, also while a refusal arrives', async () => {
    const field = new AbortController();
    const gone = new DOMException('gone', 'AbortError');
    const refusal = new Response(null, { status: 502 });
    vi.spyOn(refusal, 'json').mockImplementation(async () => {
      field.abort();
      throw gone;
    });
    request.mockResolvedValue(refusal);

    await expect(client.transcribe('provider', RECORDING, {}, field.signal)).rejects.toBe(gone);
  });

  it('refuses an answer without a text', async () => {
    request.mockResolvedValue(Response.json({}));

    await expect(client.transcribe('local', RECORDING, {})).rejects.toThrow('invalid_response');
  });
});
