import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { get } from 'svelte/store';
import { ownNameOf, SPOKEN_LANGUAGES } from './languages';
import {
  chooseVoiceLanguage,
  chooseVoiceMethod,
  readVoiceLanguage,
  readVoiceMethod,
  voiceLanguageStore,
  voiceMethodStore,
} from './preferences';

describe('how this browser dictates (PM-WF-24)', () => {
  beforeEach(() => localStorage.clear());
  afterEach(() => localStorage.clear());

  it('is off and detects the language until something is chosen', () => {
    expect(readVoiceMethod()).toBe('off');
    expect(readVoiceLanguage()).toBe('');
  });

  it('keeps the choice in the storage of this browser', () => {
    chooseVoiceMethod('provider');
    chooseVoiceLanguage('de');

    expect(localStorage.getItem('pm_voice_method')).toBe('provider');
    expect(localStorage.getItem('pm_voice_language')).toBe('de');
    expect([readVoiceMethod(), readVoiceLanguage()]).toEqual(['provider', 'de']);
    expect([get(voiceMethodStore), get(voiceLanguageStore)]).toEqual(['provider', 'de']);
  });

  it('reads a stored value it does not know as no choice', () => {
    localStorage.setItem('pm_voice_method', 'telepathy');
    localStorage.setItem('pm_voice_language', 'xx');

    expect([readVoiceMethod(), readVoiceLanguage()]).toEqual(['off', '']);
  });

  it('applies for the visit where the storage refuses', () => {
    vi.spyOn(localStorage, 'setItem').mockImplementation(() => {
      throw new Error('full');
    });
    vi.spyOn(localStorage, 'getItem').mockImplementation(() => {
      throw new Error('blocked');
    });

    chooseVoiceMethod('local');

    expect(get(voiceMethodStore)).toBe('local');
    expect(readVoiceMethod()).toBe('off');
  });

  it('lists the languages of the interface first, each by its own name', () => {
    expect(SPOKEN_LANGUAGES.slice(0, 2).map(ownNameOf)).toEqual(['English', 'Deutsch']);
    expect(ownNameOf('fr')).toBe('Français');
    expect(new Set(SPOKEN_LANGUAGES).size).toBe(SPOKEN_LANGUAGES.length);
  });
});
