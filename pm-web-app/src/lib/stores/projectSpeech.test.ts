import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { get } from 'svelte/store';
import { apiClient } from '../api/client';
import {
  ensureProjectMethods,
  forgetProjectMethods,
  projectMethodsStore,
  readProjectMethodsAgain,
} from './projectSpeech';
import { handleRuntimeEvent } from './runtime';

const known = () => get(projectMethodsStore).get('docs');

describe('the methods a project allows', () => {
  beforeEach(() => {
    vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
  });

  afterEach(() => {
    vi.restoreAllMocks();
    forgetProjectMethods();
  });

  it.each([
    ['its own', [{ key: 'transcribe.methods', value: ['local'] }], ['local']],
    ["the machine's where it names none", [{ key: 'language.model', value: 'en' }], 'machine'],
    [
      'none it can trust in an unknown shape',
      [{ key: 'transcribe.methods', value: 'local' }],
      'unread',
    ],
  ])('are %s', async (_which, entries, expected) => {
    const request = vi.spyOn(apiClient, 'request').mockResolvedValue(entries as never);
    await ensureProjectMethods('a b');
    expect(request).toHaveBeenCalledExactlyOnceWith('GET', '/api/v1/config?project=a%20b');
    expect(get(projectMethodsStore).get('a b')).toEqual(expected);
  });

  it('are read once, however many fields ask, and again after a read that failed', async () => {
    const read = vi
      .spyOn(apiClient, 'getProjectSpeechMethods')
      .mockRejectedValueOnce(new Error('network_offline'))
      .mockResolvedValue(['local']);
    await Promise.all([ensureProjectMethods('docs'), ensureProjectMethods('docs')]);
    expect(read).toHaveBeenCalledOnce();
    expect(known()).toBe('unread');

    await ensureProjectMethods('docs');
    await ensureProjectMethods('docs');
    expect(read).toHaveBeenCalledTimes(2);
    expect(known()).toEqual(['local']);
  });

  it('are read for a project named as a member every object has', async () => {
    const read = vi.spyOn(apiClient, 'getProjectSpeechMethods').mockResolvedValue(['local']);
    expect(get(projectMethodsStore).get('constructor')).toBeUndefined();
    await ensureProjectMethods('constructor');
    expect(read).toHaveBeenCalledOnce();
    expect(get(projectMethodsStore).get('constructor')).toEqual(['local']);
  });

  it('are not asked for without a pairing', async () => {
    vi.spyOn(apiClient, 'isPaired').mockReturnValue(false);
    const read = vi.spyOn(apiClient, 'getProjectSpeechMethods');
    await ensureProjectMethods('docs');
    expect(read).not.toHaveBeenCalled();
    expect(known()).toBeUndefined();
  });

  it.each([
    ['settings.changed', { level: 'project', keys: ['speech.record'] }],
    ['project.changed', {}],
    ['progress.changed', { done: 1, of: 6, scope: { kind: 'machine' } }],
    ['reset', {}],
  ])('are read again on %s', async (event, data) => {
    vi.spyOn(apiClient, 'request').mockRejectedValue(new Error('network_offline'));
    vi.spyOn(apiClient, 'getProjectSpeechMethods')
      .mockResolvedValueOnce(['local', 'browser'])
      .mockResolvedValue(['local']);
    await ensureProjectMethods('docs');
    handleRuntimeEvent(event, data);
    await vi.waitFor(() => expect(known()).toEqual(['local']));
  });

  it('are unread where a later read fails, and are read again when a field asks', async () => {
    const read = vi
      .spyOn(apiClient, 'getProjectSpeechMethods')
      .mockResolvedValueOnce(['browser'])
      .mockRejectedValueOnce(new Error('network_offline'))
      .mockResolvedValue(['local']);
    await ensureProjectMethods('docs');
    readProjectMethodsAgain();
    await vi.waitFor(() => expect(known()).toBe('unread'));

    await ensureProjectMethods('docs');
    expect(read).toHaveBeenCalledTimes(3);
    expect(known()).toEqual(['local']);
  });

  it('take no answer a later read or a lost pairing overtook', async () => {
    const answers: ((methods: string[]) => void)[] = [];
    vi.spyOn(apiClient, 'getProjectSpeechMethods').mockImplementation(
      () => new Promise((resolve) => answers.push(resolve)),
    );
    const first = ensureProjectMethods('docs');
    readProjectMethodsAgain();
    answers[1](['local']);
    await vi.waitFor(() => expect(known()).toEqual(['local']));
    answers[0](['browser']);
    await first;
    expect(known()).toEqual(['local']);

    readProjectMethodsAgain();
    forgetProjectMethods();
    answers[2](['browser']);
    await Promise.resolve();
    expect(known()).toBeUndefined();
  });
});
