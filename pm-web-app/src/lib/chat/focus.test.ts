import { afterEach, describe, expect, it, vi } from 'vitest';
import { chatActIn, focusedControl, returnFocusAfterChat } from './focus';

/**
 * @param act the act the button is
 * @returns a button in the document
 */
function button(act?: string): HTMLButtonElement {
  const element = document.createElement('button');
  if (act) element.dataset.act = act;
  document.body.append(element);
  return element;
}

describe('the focus after a hidden chat', () => {
  afterEach(() => {
    document.body.replaceChildren();
  });

  it('goes back to the act that opened the chat', async () => {
    const opener = button();
    const chatAct = vi.fn(() => button('chat'));

    await returnFocusAfterChat(opener, chatAct);

    expect(document.activeElement).toBe(opener);
    expect(chatAct).not.toHaveBeenCalled();
  });

  it('goes to the page’s chat act where the address opened the chat', async () => {
    const act = button('chat');

    await returnFocusAfterChat(null, () => act);

    expect(document.activeElement).toBe(act);
  });

  it('goes to the page’s chat act where the opener left the document', async () => {
    const opener = button();
    opener.remove();
    const act = button('chat');

    await returnFocusAfterChat(opener, () => act);

    expect(document.activeElement).toBe(act);
  });

  it('stays where it is when hiding the chat did not lose it', async () => {
    const opener = button();
    const elsewhere = button();
    elsewhere.focus();

    await returnFocusAfterChat(opener, () => button('chat'));

    expect(document.activeElement).toBe(elsewhere);
  });

  it('finds the chat act among the acts it is handed, and no other', () => {
    const others = document.createElement('div');
    const own = document.createElement('div');
    document.body.append(others, own);
    others.append(button('chat'));
    const pause = button('pause');
    const chat = button('chat');
    own.append(pause, chat);

    expect(chatActIn(own)).toBe(chat);
    expect(chatActIn(document.createElement('div'))).toBeNull();
  });

  it('finds the control of the menu that keeps the chat act while the menu is closed', () => {
    const acts = document.createElement('div');
    const menu = document.createElement('button');
    menu.dataset.menuActs = 'pause chat';
    const other = document.createElement('button');
    other.dataset.menuActs = 'chatter';
    acts.append(other, button('pause'), menu);
    document.body.append(acts);

    expect(chatActIn(acts)).toBe(menu);
    expect(chatActIn(null)).toBeNull();
  });

  it('names the control that holds the focus, and none for the page itself', () => {
    expect(focusedControl()).toBeNull();
    const act = button('chat');
    act.focus();

    expect(focusedControl()).toBe(act);
  });
});
