import path from 'node:path';
import { afterEach, describe, it, expect } from 'vitest';
import { get } from 'svelte/store';
import { messagesStore } from '../i18n';
import { chatDisabledReasonKey } from './chatDisabledReason';
import { loadPropertiesFile } from '../../test/catalogue-fixture';

describe('chatDisabledReasonKey', () => {
  it.each([
    ['role_undefined', 'start.chat.disabled.role_undefined'],
    ['role_unqualified', 'start.chat.disabled.role_unqualified'],
    ['no_planning_role', 'start.chat.disabled.no_planning_role'],
    ['tool_set_advisory', 'start.chat.disabled.tool_set_advisory'],
  ])('gives the closed code %s its sentence', (code, key) => {
    expect(chatDisabledReasonKey(code)).toBe(key);
  });

  it('reads a code served as a key of the pack as the same code', () => {
    expect(chatDisabledReasonKey('start.chat.role_undefined')).toBe(
      'start.chat.disabled.role_undefined',
    );
    expect(chatDisabledReasonKey('start.chat.disabled.no_planning_role')).toBe(
      'start.chat.disabled.no_planning_role',
    );
  });

  it("keeps the start's own guard", () => {
    expect(chatDisabledReasonKey('start.chat.waits')).toBe('start.chat.waits');
  });

  it.each([['a_code_of_tomorrow'], ['project.identity.save'], [''], ['  '], [null], [undefined]])(
    'reads %j, which has no sentence, as an unknown reason',
    (reason) => {
      expect(chatDisabledReasonKey(reason)).toBe('start.chat.disabled.unknown');
    },
  );

  describe('a reason the catalogue gained without this helper being told', () => {
    const loaded = get(messagesStore);
    afterEach(() => messagesStore.set(loaded));

    it('gets its sentence as soon as the catalogue carries it', () => {
      expect(chatDisabledReasonKey('a_code_of_tomorrow')).toBe('start.chat.disabled.unknown');

      messagesStore.set({
        ...loaded,
        'start.chat.disabled.a_code_of_tomorrow': 'a sentence of tomorrow',
      });

      expect(chatDisabledReasonKey('a_code_of_tomorrow')).toBe(
        'start.chat.disabled.a_code_of_tomorrow',
      );
      expect(chatDisabledReasonKey('start.chat.a_code_of_tomorrow')).toBe(
        'start.chat.disabled.a_code_of_tomorrow',
      );
    });

    it('still reads a key of another part of the catalogue as an unknown reason', () => {
      messagesStore.set({ ...loaded, 'project.identity.save': 'Save' });

      expect(chatDisabledReasonKey('project.identity.save')).toBe('start.chat.disabled.unknown');
      expect(chatDisabledReasonKey('unknown')).toBe('start.chat.disabled.unknown');
    });
  });

  it('names only keys both packs hold', () => {
    const messages = path.resolve(process.cwd(), '../pm-api/src/main/resources/messages');
    const keys = [
      'role_undefined',
      'role_unqualified',
      'no_planning_role',
      'tool_set_advisory',
      'start.chat.waits',
      'anything else',
    ].map((reason) => chatDisabledReasonKey(reason));
    for (const language of ['en', 'de']) {
      const pack = loadPropertiesFile(path.join(messages, `start.${language}.properties`));
      for (const key of keys) {
        expect(pack[key], `${key} in ${language}`).toBeTruthy();
      }
    }
  });
});
