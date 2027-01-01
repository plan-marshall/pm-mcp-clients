import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent, within } from '@testing-library/svelte';
import DecompositionReviewView from './DecompositionReviewView.svelte';
import { get } from 'svelte/store';
import { apiClient, type EpicDecomposition } from '../api/client';
import { navigateTo, runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { allowDictation, microphoneOf } from '../test/voice';
import { actSettled } from '../test/settled';
import * as clipboard from '../utils/clipboard';

function cut(overrides: Partial<EpicDecomposition> = {}): EpicDecomposition {
  return {
    epic_id: 'relay-hardening',
    status: 'check',
    revision: 3,
    workstreams: [
      {
        id: 'WS-1',
        name: 'Reconnect',
        order: 1,
        staged_plans: [
          {
            plan_id: 'relay-cursor-order',
            title: 'relay-cursor-order',
            expected_surface: ['pm-relay/src/cursor'],
            dependencies: [],
            status: 'staged',
          },
        ],
      },
      {
        id: 'WS-2',
        name: 'Authentication',
        order: 2,
        staged_plans: [
          {
            plan_id: 'relay-auth-v2',
            title: 'relay-auth-v2',
            objective: 'a token exchange',
            expected_surface: ['pm-api/src/cursor'],
            dependencies: ['relay-cursor-order'],
            status: 'staged',
          },
        ],
      },
    ],
    findings: [
      {
        severity: 'error',
        rule: 'surface_overlap',
        affected_plans: ['relay-cursor-order', 'relay-auth-v2'],
        // The sentence as the runtime writes it: once, from the side of the first plan.
        message: 'surface overlaps relay-auth-v2 (pm-api/src/cursor)',
      },
    ],
    ...overrides,
  };
}

describe('the decomposition review', () => {
  it('shows the workstreams, rows, failing check, and the plan details the wire carries', () => {
    render(DecompositionReviewView, { props: { decomposition: cut() } });

    expect(screen.getByTestId('decomposition-title')).toHaveTextContent(
      'relay-hardening · decomposition',
    );
    expect(screen.getByTestId('workstream-WS-1')).toHaveTextContent('Reconnect');
    expect(screen.getByTestId('plan-surface-relay-auth-v2')).toHaveTextContent('pm-api/src/cursor');
    expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('1 check fails');
    // The overlap is said once on each plan, naming the other one, and never inside itself
    // (`surface overlaps X (surface overlaps Y (…))`).
    expect(screen.getByTestId('plan-conflict-relay-auth-v2').textContent?.trim()).toBe(
      'surface overlaps relay-cursor-order',
    );
    expect(screen.getByTestId('plan-conflict-relay-cursor-order').textContent?.trim()).toBe(
      'surface overlaps relay-auth-v2 (pm-api/src/cursor)',
    );
    // Each failing check stands on a plan: nothing is said above the workstreams.
    expect(screen.queryByTestId('decomposition-unplaced')).toBeNull();
    expect(screen.getByTestId('agree-commit')).toHaveAttribute('aria-disabled', 'true');

    // KeyValueList for relay-auth-v2: what a StagedPlanRecord carries, and nothing else.
    const planAuth = screen.getByTestId('plan-relay-auth-v2');
    const kv = within(planAuth).getByTestId('key-value-list');
    expect(kv).toHaveTextContent('Objective');
    expect(kv).toHaveTextContent('a token exchange');
    expect(kv).toHaveTextContent('Surface');
    expect(kv).toHaveTextContent('pm-api/src/cursor');
    expect(kv).toHaveTextContent('Depends on');
    expect(kv).toHaveTextContent('relay-cursor-order');
    // The wire has no per-plan order and no deliverables, so neither row is drawn.
    expect(kv).not.toHaveTextContent('Deliverables');
    expect(kv).not.toHaveTextContent('Order');
  });

  it('marks a plan the chat changed, and no other', () => {
    const base = cut();
    const changed = cut({
      workstreams: [
        base.workstreams[0],
        {
          ...base.workstreams[1],
          staged_plans: [
            {
              ...base.workstreams[1].staged_plans[0],
              origin: { chat_id: 'C-0009', turn_id: 'T-0002' },
            },
          ],
        },
      ],
    });

    render(DecompositionReviewView, { props: { decomposition: changed } });

    expect(screen.getByTestId('plan-chat-changed-relay-auth-v2')).toHaveTextContent(
      'changed in the chat',
    );
    expect(screen.queryByTestId('plan-chat-changed-relay-cursor-order')).toBeNull();
  });

  it('shows on the chat act how many replies arrived while the chat was hidden', () => {
    render(DecompositionReviewView, { props: { decomposition: cut(), chatCount: 2 } });

    const badge = within(screen.getByTestId('decomposition-chat')).getByTestId('count-badge');
    expect(badge).toHaveTextContent('2 new replies');
  });

  it.each([
    ['en', 'What should the new plan do?'],
    ['de', 'Was soll der neue Plan leisten?'],
  ] as const)(
    'asks what a new plan should do when one is added, in %s (WR2-099)',
    async (locale, question) => {
      messagesStore.set(loadMessages(locale));
      render(DecompositionReviewView, { props: { decomposition: cut() } });

      await fireEvent.click(screen.getByTestId('decomposition-add'));

      expect(
        within(screen.getByTestId('decomposition-instruction')).getByRole('heading', { level: 3 }),
      ).toHaveTextContent(question);
      messagesStore.set(loadMessages('en'));
    },
  );

  it('shows no count on the chat act while no reply is unread', () => {
    render(DecompositionReviewView, { props: { decomposition: cut() } });

    expect(
      within(screen.getByTestId('decomposition-chat')).queryByTestId('count-badge'),
    ).toBeNull();
  });

  it('renders Edit as a secondary button, offers no Keep or Drop act in English or German, and shows wire-dropped plans as dropped', async () => {
    const withDropped = cut({
      workstreams: [
        cut().workstreams[0]!,
        {
          ...cut().workstreams[1]!,
          staged_plans: [
            ...cut().workstreams[1]!.staged_plans,
            {
              plan_id: 'relay-dropped',
              title: 'relay-archive',
              expected_surface: ['pm-api/src/dropped'],
              dependencies: [],
              status: 'dropped',
            },
          ],
        },
      ],
    });
    render(DecompositionReviewView, { props: { decomposition: withDropped } });

    expect(screen.queryByTestId(/^plan-keep-/)).toBeNull();
    expect(screen.queryByRole('button', { name: 'Keep' })).toBeNull();

    const edit = screen.getByTestId('plan-edit-relay-auth-v2');
    expect(edit).toHaveClass('btn--secondary');
    expect(edit).not.toHaveClass('btn--ghost');

    expect(screen.queryByRole('button', { name: 'Drop' })).toBeNull();
    expect(screen.queryByTestId('plan-drop-relay-auth-v2')).toBeNull();
    expect(screen.getByTestId('plan-status-relay-dropped')).toHaveTextContent('dropped');

    expect(screen.getByTestId('plan-details-relay-auth-v2')).toHaveTextContent('Objective');
    expect(screen.getByTestId('plan-conflict-relay-auth-v2').textContent?.trim()).toBe(
      'surface overlaps relay-cursor-order',
    );

    messagesStore.set(loadMessages('de'));
    await vi.waitFor(() => {
      expect(screen.getByTestId('plan-status-relay-dropped')).toHaveTextContent('entfernt');
      expect(screen.getByTestId('plan-details-relay-auth-v2')).toHaveTextContent('Ziel');
      expect(screen.getByTestId('plan-conflict-relay-auth-v2').textContent?.trim()).toBe(
        'Bereich überschneidet sich mit relay-cursor-order',
      );
    });
    expect(screen.queryByRole('button', { name: 'Behalte ihn' })).toBeNull();
    expect(screen.queryByTestId(/^plan-keep-/)).toBeNull();
    expect(screen.queryByRole('button', { name: 'Lass ihn fallen' })).toBeNull();
  });

  it.each([
    ['one plan', 'plan-edit-relay-auth-v2', 'decomposition-instruction'],
    ['a new draft', 'decomposition-draft-again', 'draft-again-panel'],
  ])('takes a dictation into the instruction of %s, for its project', async (_what, act, panel) => {
    const { sentFrom } = allowDictation();
    const onInstruct = vi.fn();
    const onDraftAgain = vi.fn();
    render(DecompositionReviewView, {
      props: { decomposition: cut(), project: 'pm-relay', onInstruct, onDraftAgain },
    });
    await fireEvent.click(screen.getByTestId(act));

    const field = within(screen.getByTestId(panel)).getByRole('textbox');

    expect(await sentFrom(field)).toMatchObject({ project: 'pm-relay' });
    expect(onInstruct).not.toHaveBeenCalled();
    expect(onDraftAgain).not.toHaveBeenCalled();
  });

  it('holds the microphone off while the instruction is sent', async () => {
    allowDictation();
    const onInstruct = vi.fn(() => new Promise<boolean>(() => {}));
    render(DecompositionReviewView, {
      props: { decomposition: cut(), project: 'pm-relay', onInstruct },
    });
    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    const field = within(screen.getByTestId('decomposition-instruction')).getByRole('textbox');
    await vi.waitFor(() => expect(microphoneOf(field)).not.toBeNull());
    expect(microphoneOf(field)).not.toBeDisabled();
    await fireEvent.input(field, { target: { value: 'split the token work' } });

    await fireEvent.keyDown(field, { key: 'Enter' });

    await vi.waitFor(() => expect(field).toHaveAttribute('readonly'));
    expect(microphoneOf(field)).toBeDisabled();
  });

  it('takes a dictation that is heard late into no instruction that is being sent, and into the words a refusal left', async () => {
    const { stopIn } = allowDictation();
    let refuse: (taken: boolean) => void = () => {};
    const onInstruct = vi.fn(() => new Promise<boolean>((resolve) => (refuse = resolve)));
    render(DecompositionReviewView, {
      props: { decomposition: cut(), project: 'pm-relay', onInstruct },
    });
    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    const field = within(screen.getByTestId('decomposition-instruction')).getByRole('textbox');
    await fireEvent.input(field, { target: { value: 'split the token work' } });
    const { answer } = await stopIn(field);
    await fireEvent.keyDown(field, { key: 'Enter' });
    await vi.waitFor(() => expect(field).toHaveAttribute('readonly'));

    answer();
    await actSettled(vi.mocked(apiClient.transcribe).mock.results.at(-1)?.value);

    // The words under way are the ones that were sent: what is heard now is not among them.
    expect(field).toHaveValue('split the token work');
    expect(onInstruct).toHaveBeenCalledWith('relay-auth-v2', 'split the token work');

    refuse(false);

    // The refusal left the words in the field, and what was heard meanwhile joins them.
    await vi.waitFor(() => expect(field).toHaveValue('split the token work Add a retry.'));
  });

  it('asks before a typed instruction is lost, and not once it was sent (Settle first)', async () => {
    const leavingAsks = (): boolean => {
      const leaving = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(leaving);
      return leaving.defaultPrevented;
    };
    render(DecompositionReviewView, { props: { decomposition: cut() } });
    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    const field = within(screen.getByTestId('decomposition-instruction')).getByRole('textbox');
    expect(leavingAsks()).toBe(false);

    await fireEvent.input(field, { target: { value: 'split the token work' } });
    await vi.waitFor(() => expect(leavingAsks()).toBe(true));

    await fireEvent.keyDown(field, { key: 'Enter' });
    await vi.waitFor(() => expect(leavingAsks()).toBe(false));
  });

  it('asks before the app itself leaves a typed instruction: Stay keeps page and words, Leave goes, a sent one asks nothing', async () => {
    runtimeStore.set(makeRuntimeState({ currentRoute: 'decomposition' }));
    render(DecompositionReviewView, { props: { decomposition: cut() } });
    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    const field = within(screen.getByTestId('decomposition-instruction')).getByRole('textbox');
    await fireEvent.input(field, { target: { value: 'split the token work' } });

    navigateTo('projects');

    expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
    await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));
    await vi.waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
    expect(get(runtimeStore).currentRoute).toBe('decomposition');
    expect(field).toHaveValue('split the token work');

    navigateTo('projects');
    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));
    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('projects'));

    // Sent words are no unsaved text: the next route change passes unasked.
    runtimeStore.set(makeRuntimeState({ currentRoute: 'decomposition' }));
    await fireEvent.keyDown(field, { key: 'Enter' });
    await vi.waitFor(() => {
      navigateTo('overview');
      expect(get(runtimeStore).currentRoute).toBe('overview');
    });
    expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
  });

  it('passes an instruction on through Compose and reads the change back with signs − and + and hierarchy', async () => {
    const instruct = vi.fn();
    const onAccept = vi.fn();
    const onInstructAgain = vi.fn();
    const onDiscard = vi.fn();

    const { rerender } = render(DecompositionReviewView, {
      props: {
        decomposition: cut(),
        onInstruct: instruct,
        onAccept,
        onInstructAgain,
        onDiscard,
      },
    });

    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));

    // Instruct field through Compose
    const instructPanel = screen.getByTestId('decomposition-instruction');
    const textbox = within(instructPanel).getByRole('textbox', { name: 'What should change?' });
    await fireEvent.input(textbox, {
      target: { value: 'the exchange belongs into pm-relay' },
    });
    await fireEvent.keyDown(textbox, { key: 'Enter' });

    expect(instruct).toHaveBeenCalledWith('relay-auth-v2', 'the exchange belongs into pm-relay');

    // Rerender with readBack
    await rerender({
      decomposition: cut({ findings: [] }),
      readBack: {
        planId: 'relay-auth-v2',
        before: cut().workstreams[1].staged_plans[0],
        after: {
          ...cut().workstreams[1].staged_plans[0],
          objective: 'the exchange belongs into pm-relay',
          expected_surface: ['pm-relay/src/relay-auth-v2'],
        },
      },
    });

    expect(screen.getByTestId('decomposition-read-back')).toHaveTextContent(
      'relay-auth-v2: old against new',
    );

    // Old and new shown with signs − and +
    const before = screen.getByTestId('read-back-before');
    const after = screen.getByTestId('read-back-after');
    expect(before.textContent?.trim()).toMatch(/^−/);
    expect(after.textContent?.trim()).toMatch(/^\+/);
    expect(after).toHaveTextContent('pm-relay/src/relay-auth-v2');

    // Three acts of read-back: Accept primary, Instruct again secondary, Close ghost
    const acceptBtn = screen.getByTestId('read-back-accept');
    expect(acceptBtn).toHaveClass('btn--primary');
    await fireEvent.click(acceptBtn);
    expect(onAccept).toHaveBeenCalled();

    const instructAgainBtn = screen.getByTestId('read-back-instruct');
    expect(instructAgainBtn).toHaveClass('btn--secondary');
    await fireEvent.click(instructAgainBtn);
    expect(onInstructAgain).toHaveBeenCalled();

    const discardBtn = screen.getByTestId('read-back-discard');
    expect(discardBtn).toHaveClass('btn--ghost');
    // The act closes the read-back; it never undoes the instruction the daemon already holds.
    expect(discardBtn).toHaveTextContent('Close');
    await fireEvent.click(discardBtn);
    expect(onDiscard).toHaveBeenCalled();
  });

  it('describes the closing act with the hint that the change stays, in both languages', async () => {
    render(DecompositionReviewView, {
      props: {
        decomposition: cut(),
        readBack: {
          planId: 'relay-auth-v2',
          before: cut().workstreams[1].staged_plans[0],
          after: {
            ...cut().workstreams[1].staged_plans[0],
            objective: 'the exchange belongs into pm-relay',
          },
        },
        onDiscard: () => {},
      },
    });

    const closing = screen.getByTestId('read-back-discard');
    expect(closing).toHaveTextContent('Close');
    const describedBy = closing.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    expect(document.getElementById(describedBy ?? '')).toHaveTextContent(
      'The change stays on the server; closing only hides this read-back.',
    );

    messagesStore.set(loadMessages('de'));
    await vi.waitFor(() => {
      expect(screen.getByTestId('read-back-discard')).toHaveTextContent('Schließen');
      expect(document.getElementById(describedBy ?? '')).toHaveTextContent(
        'Die Änderung bleibt auf dem Server; Schließen blendet nur diese Rückmeldung aus.',
      );
    });
  });

  it('sends the instruction alone, never the plan objective', async () => {
    const instruct = vi.fn();
    render(DecompositionReviewView, {
      props: {
        decomposition: cut(),
        onInstruct: instruct,
      },
    });

    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));

    // The base sent the instruction only: a plan's objective has no field of its own here.
    expect(screen.queryByLabelText('Objective')).toBeNull();
    const instructPanel = screen.getByTestId('decomposition-instruction');
    const textbox = within(instructPanel).getByRole('textbox', { name: 'What should change?' });

    // This dialog's cancel is `common.action.close` (Close), not `decomposition.discard`: the
    // clause's "Verwirf die Änderung" belongs to the EpicDecompositionView dialog, where it is
    // asserted; here the same control is named by the shared close key.
    messagesStore.set(loadMessages('de'));
    await vi.waitFor(() =>
      expect(screen.getByTestId('instruct-cancel')).toHaveTextContent('Schließen'),
    );

    await fireEvent.input(textbox, {
      target: { value: 'keep the API compatible' },
    });

    await fireEvent.click(screen.getByTestId('instruct-submit'));

    expect(instruct).toHaveBeenCalledWith('relay-auth-v2', 'keep the API compatible');
  });

  it('holds the send back with its reason while nothing is typed, and names it apart from the row acts', async () => {
    render(DecompositionReviewView, { props: { decomposition: cut() } });

    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));

    const send = screen.getByTestId('instruct-submit');
    expect(send).toHaveAccessibleName('Send the instruction');
    expect(send).toHaveAttribute('aria-disabled', 'true');
    const describedBy = send.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    expect(document.getElementById(describedBy!)).toHaveTextContent('Type what should change');

    const textbox = within(screen.getByTestId('decomposition-instruction')).getByRole('textbox', {
      name: 'What should change?',
    });
    await fireEvent.input(textbox, { target: { value: 'the exchange belongs into pm-relay' } });

    expect(send).not.toHaveAttribute('aria-disabled');
  });

  it('shows only the removed plan’s old line when the read-back has no new side', () => {
    render(DecompositionReviewView, {
      props: {
        decomposition: cut({ findings: [] }),
        readBack: {
          planId: 'relay-auth-v2',
          before: cut().workstreams[1]!.staged_plans[0]!,
          after: null,
        },
      },
    });

    const readBack = screen.getByTestId('decomposition-read-back');
    expect(readBack).toHaveTextContent('relay-auth-v2: old against new');
    expect(within(readBack).getByTestId('read-back-before')).toHaveTextContent('a token exchange');
    expect(within(readBack).queryByTestId('read-back-after')).toBeNull();
  });

  it('disables agree while checks fail with disabledReason and agrees once passing', async () => {
    const agree = vi.fn();
    const { rerender } = render(DecompositionReviewView, {
      props: { decomposition: cut(), onAgree: agree },
    });

    const agreeBtn = screen.getByTestId('agree-commit');
    expect(agreeBtn).toHaveAttribute('aria-disabled', 'true');
    const describedBy = agreeBtn.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    expect(document.getElementById(describedBy!)).toHaveTextContent('1 check fails');

    // Passing cut
    await rerender({
      decomposition: cut({ findings: [] }),
      onAgree: agree,
    });

    expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('every check passes');
    expect(agreeBtn).toHaveAttribute('class', expect.stringContaining('btn--primary'));
    expect(agreeBtn).not.toHaveAttribute('aria-disabled', 'true');

    await fireEvent.click(agreeBtn);
    expect(agree).toHaveBeenCalled();
  });
  it('says above the workstreams the reason of a failing check that concerns no plan of the draft', () => {
    render(DecompositionReviewView, {
      props: {
        decomposition: cut({
          findings: [
            {
              severity: 'error',
              rule: 'workstream_integrity',
              affected_plans: [],
              message: 'the workstream WS-3 has no plan',
            },
            {
              severity: 'error',
              rule: 'dependency_cycle',
              affected_plans: ['relay-gone'],
              message: 'relay-gone waits for itself',
            },
          ],
        }),
      },
    });

    // The count alone names no reason: a person could not tell what holds Agree back.
    expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('2 checks fail');
    const unplaced = screen.getByTestId('decomposition-unplaced');
    expect(unplaced).toHaveAttribute('role', 'alert');
    expect(
      within(unplaced)
        .getAllByRole('listitem')
        .map((item) => item.textContent?.trim()),
    ).toEqual(['the workstream WS-3 has no plan', 'relay-gone waits for itself']);
    expect(screen.queryByTestId('plan-conflict-relay-auth-v2')).toBeNull();
  });

  describe('an instruction that is being sent', () => {
    /** An instruction whose answer the test brings when it chooses. */
    function heldAnswer() {
      let answer: (taken: boolean) => void = () => {};
      const act = vi.fn(
        (): Promise<boolean> =>
          new Promise<boolean>((resolve) => {
            answer = resolve;
          }),
      );
      return { act, answer: (taken: boolean) => answer(taken) };
    }

    it.each([
      {
        name: 'an edit of a plan',
        open: 'plan-edit-relay-auth-v2',
        panel: 'decomposition-instruction',
        prop: 'onInstruct',
      },
      {
        name: 'a new draft',
        open: 'decomposition-draft-again',
        panel: 'draft-again-panel',
        prop: 'onDraftAgain',
      },
    ])(
      'keeps the words of $name until it is answered, and gives them back after a refusal',
      async ({ open, panel, prop }) => {
        const { act, answer } = heldAnswer();
        render(DecompositionReviewView, { props: { decomposition: cut(), [prop]: act } });
        await fireEvent.click(screen.getByTestId(open));
        const field = within(screen.getByTestId(panel)).getByRole('textbox');
        await fireEvent.input(field, { target: { value: 'split the token work' } });

        await fireEvent.keyDown(field, { key: 'Enter' });

        // Sent, not answered: the words are still there, held, and cannot be sent twice.
        expect(act).toHaveBeenCalledTimes(1);
        expect(within(screen.getByTestId(panel)).getByRole('textbox')).toHaveValue(
          'split the token work',
        );
        await vi.waitFor(() => expect(field).toHaveAttribute('readonly'));
        await fireEvent.keyDown(field, { key: 'Enter' });
        expect(act).toHaveBeenCalledTimes(1);

        answer(false);

        // Refused: the form stands with the words, to be sent again.
        await vi.waitFor(() => expect(field).not.toHaveAttribute('readonly'));
        expect(within(screen.getByTestId(panel)).getByRole('textbox')).toHaveValue(
          'split the token work',
        );
      },
    );

    it('closes the form and drops the words once the instruction was taken', async () => {
      const { act, answer } = heldAnswer();
      render(DecompositionReviewView, { props: { decomposition: cut(), onInstruct: act } });
      await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
      const field = within(screen.getByTestId('decomposition-instruction')).getByRole('textbox');
      await fireEvent.input(field, { target: { value: 'split the token work' } });
      await fireEvent.keyDown(field, { key: 'Enter' });

      answer(true);

      await vi.waitFor(() => expect(screen.queryByTestId('decomposition-instruction')).toBeNull());
      await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
      expect(
        within(screen.getByTestId('decomposition-instruction')).getByRole('textbox'),
      ).toHaveValue('');
    });

    it('keeps a dictation heard while the instruction was sent when the instruction is taken', async () => {
      const { stopIn } = allowDictation();
      const { act, answer } = heldAnswer();
      render(DecompositionReviewView, { props: { decomposition: cut(), onInstruct: act } });
      await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
      const field = within(screen.getByTestId('decomposition-instruction')).getByRole('textbox');
      await fireEvent.input(field, { target: { value: 'split the token work' } });
      const { answer: transcribe } = await stopIn(field);
      await fireEvent.keyDown(field, { key: 'Enter' });
      await vi.waitFor(() => expect(field).toHaveAttribute('readonly'));

      transcribe();
      await actSettled(vi.mocked(apiClient.transcribe).mock.results.at(-1)?.value);
      answer(true);
      await vi.waitFor(() => expect(screen.queryByTestId('decomposition-instruction')).toBeNull());

      await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
      expect(
        within(screen.getByTestId('decomposition-instruction')).getByRole('textbox'),
      ).toHaveValue('Add a retry.');
    });
  });

  it('keeps one form open at a time, each with its own text, and asks before words are lost', async () => {
    render(DecompositionReviewView, { props: { decomposition: cut() } });

    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    let field = within(screen.getByTestId('decomposition-instruction')).getByRole('textbox');
    await fireEvent.input(field, { target: { value: 'split the token work' } });

    // Changing to another form asks; Stay keeps the form and its words.
    await fireEvent.click(screen.getByTestId('decomposition-add'));
    let question = await screen.findByTestId('unsaved-changes-dialog');
    expect(question).toHaveTextContent('Close without saving?');
    await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));
    await vi.waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
    expect(
      within(screen.getByTestId('decomposition-instruction')).getByRole('textbox'),
    ).toHaveValue('split the token work');

    // Leave goes on to the new form, which starts with its own empty text.
    await fireEvent.click(screen.getByTestId('decomposition-add'));
    question = await screen.findByTestId('unsaved-changes-dialog');
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    await vi.waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
    field = within(screen.getByTestId('decomposition-instruction')).getByRole('textbox');
    expect(field).toHaveValue('');
    expect(screen.queryByTestId('draft-again-panel')).toBeNull();

    // A second form does not stand open beside it.
    await fireEvent.input(field, { target: { value: 'a plan for the token rotation' } });
    await fireEvent.click(screen.getByTestId('decomposition-draft-again'));
    await screen.findByTestId('unsaved-changes-dialog');
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    await vi.waitFor(() => expect(screen.getByTestId('draft-again-panel')).toBeInTheDocument());
    expect(screen.queryByTestId('decomposition-instruction')).toBeNull();

    // Closing a form with words asks too.
    const draftField = within(screen.getByTestId('draft-again-panel')).getByRole('textbox');
    await fireEvent.input(draftField, { target: { value: 'cut it by module' } });
    await fireEvent.click(screen.getByTestId('draft-cancel'));
    await screen.findByTestId('unsaved-changes-dialog');
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    await vi.waitFor(() => expect(screen.queryByTestId('draft-again-panel')).toBeNull());
  });

  describe('words that are typed or wait (PLAN-UI3-40)', () => {
    /** Types an instruction on a plan and has words heard while it is sent, which then wait. */
    async function leaveWordsWaiting(): Promise<void> {
      const { stopIn } = allowDictation();
      await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
      const field = within(screen.getByTestId('decomposition-instruction')).getByRole('textbox');
      await fireEvent.input(field, { target: { value: 'split the token work' } });
      const { answer: transcribe } = await stopIn(field);
      await fireEvent.keyDown(field, { key: 'Enter' });
      await vi.waitFor(() => expect(field).toHaveAttribute('readonly'));
      transcribe();
      await actSettled(vi.mocked(apiClient.transcribe).mock.results.at(-1)?.value);
    }

    /** An instruction the test answers as taken. */
    function heldInstruct() {
      let answer: (taken: boolean) => void = () => {};
      const act = vi.fn(() => new Promise<boolean>((resolve) => (answer = resolve)));
      return { act, take: () => answer(true) };
    }

    it('asks before Agree drops a typed instruction: Stay keeps it, and only going on commits', async () => {
      const onAgree = vi.fn();
      render(DecompositionReviewView, {
        props: { decomposition: cut({ findings: [] }), onAgree },
      });
      await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
      const field = within(screen.getByTestId('decomposition-instruction')).getByRole('textbox');
      await fireEvent.input(field, { target: { value: 'split the token work' } });

      await fireEvent.click(screen.getByTestId('agree-commit'));

      const question = await screen.findByTestId('unsaved-changes-dialog');
      expect(question).toHaveTextContent('Continue without what you typed?');
      expect(onAgree).not.toHaveBeenCalled();
      await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));
      await vi.waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      expect(field).toHaveValue('split the token work');
      expect(onAgree).not.toHaveBeenCalled();

      await fireEvent.click(screen.getByTestId('agree-commit'));
      await screen.findByTestId('unsaved-changes-dialog');
      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
      await vi.waitFor(() => expect(onAgree).toHaveBeenCalledOnce());
    });

    it('agrees to the draft of the press, not to one that came while it asked', async () => {
      const onAgree = vi.fn();
      const pressedOn = cut({ findings: [] });
      const view = render(DecompositionReviewView, {
        props: { decomposition: pressedOn, onAgree },
      });
      await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
      await fireEvent.input(
        within(screen.getByTestId('decomposition-instruction')).getByRole('textbox'),
        { target: { value: 'split the token work' } },
      );
      await fireEvent.click(screen.getByTestId('agree-commit'));
      await screen.findByTestId('unsaved-changes-dialog');

      const later = cut({ findings: [] });
      later.workstreams[0]!.staged_plans[0]!.title = 'Another plan';
      await view.rerender({ decomposition: later });
      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

      await vi.waitFor(() => expect(onAgree).toHaveBeenCalledOnce());
      expect(onAgree).toHaveBeenCalledWith(pressedOn);
    });

    it('says that words wait, and asks before Agree drops them', async () => {
      const { act, take } = heldInstruct();
      const onAgree = vi.fn();
      render(DecompositionReviewView, {
        props: { decomposition: cut({ findings: [] }), onInstruct: act, onAgree },
      });
      expect(screen.queryByTestId('decomposition-words-waiting')).toBeNull();
      await leaveWordsWaiting();
      take();

      expect(await screen.findByTestId('decomposition-words-waiting')).toHaveTextContent(
        'The words of a refused or dictated instruction wait',
      );
      await fireEvent.click(screen.getByTestId('agree-commit'));
      await screen.findByTestId('unsaved-changes-dialog');
      expect(onAgree).not.toHaveBeenCalled();
    });

    it('shows the words of a plan a later draft no longer has, with its name, to copy or drop', async () => {
      const { act, take } = heldInstruct();
      const copied = vi.spyOn(clipboard, 'copyToClipboard').mockResolvedValue(true);
      const named = cut({ findings: [] });
      named.workstreams[1]!.staged_plans[0]!.title = 'The token exchange';
      const { rerender } = render(DecompositionReviewView, {
        props: { decomposition: named, onInstruct: act },
      });
      await leaveWordsWaiting();
      take();
      await screen.findByTestId('decomposition-words-waiting');
      expect(screen.queryByTestId('words-gone')).toBeNull();

      await rerender({
        decomposition: { ...named, workstreams: [named.workstreams[0]!] },
        onInstruct: act,
      });

      const gone = await screen.findByTestId('words-gone');
      expect(gone).toHaveTextContent('The token exchange');
      expect(gone).toHaveTextContent('Add a retry.');
      // No dialogue gives these words back, so the line that promises it goes.
      expect(screen.queryByTestId('decomposition-words-waiting')).toBeNull();
      await fireEvent.click(within(gone).getByRole('button', { name: 'Copy' }));
      expect(copied).toHaveBeenCalledWith('Add a retry.');
      await vi.waitFor(() => expect(gone).toHaveTextContent('Copied'));

      await fireEvent.click(within(gone).getByRole('button', { name: 'Drop the words' }));
      await vi.waitFor(() => expect(screen.queryByTestId('words-gone')).toBeNull());
      const leaving = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(leaving);
      expect(leaving.defaultPrevented).toBe(false);
    });
  });

  it('opens the words form of Instruct again with the words sent last and sends nothing', async () => {
    const instruct = vi.fn(() => true);
    const onInstructAgain = vi.fn();
    const { rerender } = render(DecompositionReviewView, {
      props: { decomposition: cut(), onInstruct: instruct, onInstructAgain },
    });
    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    const field = within(screen.getByTestId('decomposition-instruction')).getByRole('textbox');
    await fireEvent.input(field, { target: { value: 'split the token work' } });
    await fireEvent.keyDown(field, { key: 'Enter' });
    await vi.waitFor(() => expect(instruct).toHaveBeenCalledTimes(1));

    await rerender({
      decomposition: cut({ findings: [] }),
      readBack: {
        planId: 'relay-auth-v2',
        before: cut().workstreams[1]!.staged_plans[0]!,
        after: {
          ...cut().workstreams[1]!.staged_plans[0]!,
          objective: 'the exchange belongs into pm-relay',
        },
      },
      onInstructAgain,
    });
    await fireEvent.click(screen.getByTestId('read-back-instruct'));
    expect(onInstructAgain).toHaveBeenCalledTimes(1);

    // The parent clears the read-back; the words stand in the form, and nothing was sent again.
    await rerender({
      decomposition: cut({ findings: [] }),
      readBack: null,
      onInstructAgain,
    });
    expect(
      within(await screen.findByTestId('decomposition-instruction')).getByRole('textbox'),
    ).toHaveValue('split the token work');
    expect(instruct).toHaveBeenCalledTimes(1);
  });
});
