import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, within } from '@testing-library/svelte';
import { get } from 'svelte/store';
import DecomposeAgainDialog from './DecomposeAgainDialog.svelte';
import { apiClient, type EpicDecomposition } from '../api/client';
import { ClientError } from '../api/errors';
import { pushRoute, runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * The question of _Decompose again_ (WR2-139), wherever the act is offered: it asks first, sends
 * the instruction as a new draft, and an answer counts only while the question that sent it stands.
 */

const DRAFT: EpicDecomposition = {
  epic_id: 'relay-hardening',
  status: 'read_back',
  revision: 4,
  workstreams: [],
  findings: [],
};

/** Draws the question for one epic of one project. */
function ask(): { onClose: ReturnType<typeof vi.fn>; unmount: () => void } {
  const onClose = vi.fn();
  const { unmount } = render(DecomposeAgainDialog, {
    props: { epicId: 'relay-hardening', projectId: 'pm-mcp-clients', onClose },
  });
  return { onClose, unmount };
}

/** Types the instruction and sends it with Enter. */
async function send(words: string): Promise<HTMLElement> {
  const field = within(screen.getByTestId('decompose-again-dialog')).getByRole('textbox');
  await fireEvent.input(field, { target: { value: words } });
  await fireEvent.keyDown(field, { key: 'Enter' });
  return field;
}

/** An instruction whose answer the test brings when it chooses. */
function heldInstruction(): {
  answer: (draft: EpicDecomposition) => void;
  refuse: (error: Error) => void;
} {
  let answer: (draft: EpicDecomposition) => void = () => {};
  let refuse: (error: Error) => void = () => {};
  vi.spyOn(apiClient, 'instructDecomposition').mockReturnValue(
    new Promise<EpicDecomposition>((resolve, reject) => {
      answer = resolve;
      refuse = reject;
    }),
  );
  return { answer: (draft) => answer(draft), refuse: (error) => refuse(error) };
}

describe('DecomposeAgainDialog', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    runtimeStore.set(makeRuntimeState({ currentRoute: 'epic', selectedEpicId: 'relay-hardening' }));
  });

  it('asks what should be cut differently and sends nothing by itself', () => {
    const instruct = vi.spyOn(apiClient, 'instructDecomposition');

    ask();

    const dialog = screen.getByTestId('decompose-again-dialog');
    expect(within(dialog).getByRole('heading')).toHaveTextContent('Decompose again');
    expect(
      within(dialog).getByRole('textbox', { name: 'What should be cut differently?' }),
    ).toHaveValue('');
    expect(instruct).not.toHaveBeenCalled();
  });

  it('sends the instruction as a new draft and opens the decomposition with it', async () => {
    const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(DRAFT);
    const { onClose } = ask();

    await send('split the auth workstream');

    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('decomposition'));
    expect(instruct).toHaveBeenCalledWith('pm-mcp-clients', 'relay-hardening', {
      plan_id: null,
      instruction: 'split the auth workstream',
      action: 'rewrite',
    });
    expect(get(runtimeStore).selectedEpicId).toBe('relay-hardening');
    expect(get(runtimeStore).selectedProjectId).toBe('pm-mcp-clients');
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('says a refusal in the dialog and keeps the words and the page', async () => {
    vi.spyOn(apiClient, 'instructDecomposition').mockRejectedValue(
      new ClientError('network_offline'),
    );
    const { onClose } = ask();

    const field = await send('drop the docs plan');

    expect(await screen.findByTestId('decompose-again-error')).toHaveTextContent(
      'The machine is not reachable',
    );
    expect(field).toHaveValue('drop the docs plan');
    expect(get(runtimeStore).currentRoute).toBe('epic');
    expect(onClose).not.toHaveBeenCalled();
  });

  it('sends nothing when the question is left with Cancel', async () => {
    const instruct = vi.spyOn(apiClient, 'instructDecomposition');
    const { onClose } = ask();

    await fireEvent.click(screen.getByRole('button', { name: 'Cancel' }));

    expect(onClose).toHaveBeenCalledTimes(1);
    expect(instruct).not.toHaveBeenCalled();
  });

  it('cannot be left while its instruction is under way, and then opens the decomposition', async () => {
    const instruction = heldInstruction();
    const { onClose } = ask();
    await send('split the auth workstream');

    const cancel = screen.getByTestId('decompose-again-cancel');
    await vi.waitFor(() => expect(cancel).toBeDisabled());
    await fireEvent.keyDown(window, { key: 'Escape' });

    expect(onClose).not.toHaveBeenCalled();
    expect(get(runtimeStore).currentRoute).toBe('epic');
    // The instruction is written: the held act gives no reason that asks for one.
    expect(screen.getByTestId('decompose-again-dialog')).not.toHaveTextContent(
      'Type what should change',
    );

    instruction.answer(DRAFT);

    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('decomposition'));
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('opens nothing when the answer arrives after the page took the question away', async () => {
    const instruction = heldInstruction();
    const { onClose, unmount } = ask();
    await send('split the auth workstream');
    await vi.waitFor(() => expect(apiClient.instructDecomposition).toHaveBeenCalledTimes(1));

    unmount();
    runtimeStore.update((s) => ({ ...s, currentRoute: 'overview' }));
    instruction.answer(DRAFT);
    await Promise.resolve();
    await Promise.resolve();

    expect(get(runtimeStore).currentRoute).toBe('overview');
    expect(onClose).not.toHaveBeenCalled();
  });

  it('asks nothing about unsaved words when the app navigates while the instruction is under way', async () => {
    const instruction = heldInstruction();
    ask();
    await send('split the auth workstream');
    await vi.waitFor(() => expect(screen.getByTestId('decompose-again-cancel')).toBeDisabled());

    // A shortcut, the palette or a notice's act: the app's own navigation, not the dialog's.
    pushRoute('overview');

    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('overview'));
    expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();

    instruction.answer(DRAFT);

    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('decomposition'));
    expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
  });

  it('has the decomposition open before it reports that the question is answered', async () => {
    vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(DRAFT);
    const routeAtClose: string[] = [];
    const onClose = vi.fn(() => routeAtClose.push(get(runtimeStore).currentRoute));
    render(DecomposeAgainDialog, {
      props: { epicId: 'relay-hardening', projectId: 'pm-mcp-clients', onClose },
    });

    await send('split the auth workstream');

    await vi.waitFor(() => expect(onClose).toHaveBeenCalledTimes(1));
    expect(routeAtClose).toEqual(['decomposition']);
  });
});
