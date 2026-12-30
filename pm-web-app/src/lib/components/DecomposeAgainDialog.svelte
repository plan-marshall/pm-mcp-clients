<script lang="ts">
  import { onDestroy } from 'svelte';
  import Button from './Button.svelte';
  import Compose from './Compose.svelte';
  import ConfirmDialog from './ConfirmDialog.svelte';
  import Dialog from './Dialog.svelte';
  import ErrorState from './ErrorState.svelte';
  import UnsavedChangesGuard from '../forms/UnsavedChangesGuard.svelte';
  import { apiClient } from '../api/client';
  import { errorCodeOf } from '../api/errors';
  import { openEpicDecomposition } from '../stores/runtime';
  import { t } from '../i18n';

  /**
   * The question _Decompose again_ asks before anything is cut again, wherever the act is offered:
   * on the epic's page and in an epic row's menu.
   *
   * It sends the instruction as a new draft of the epic's cut, as `epic decompose --instruction`
   * does, and opens the decomposition, which shows the draft made with it. A refusal is said in
   * the dialog, and the words stay.
   *
   * The page draws it only while the question is asked, so one question is one instance: its words
   * start empty, and an answer counts only while the question that sent it stands. While the
   * instruction is under way the dialog is a guard, as a confirmation is: Cancel is held and Escape
   * does not close it, because a sent instruction cannot be taken back by leaving. A page that
   * takes the question away meanwhile (another epic, another project, another page) has left its
   * subject: the answer then opens nothing and says nothing.
   */
  interface Props {
    /** The epic to cut again. */
    epicId: string;
    /** The epic's project. */
    projectId: string;
    /** Reports that the question was left or answered; the view takes the dialog away. */
    onClose: () => void;
  }

  let { epicId, projectId, onClose }: Props = $props();

  /** What the person wrote about how the epic should be cut differently. */
  let instruction = $state('');
  /** Whether the instruction is being sent. */
  let busy = $state(false);
  /**
   * The code of a refused instruction, drawn in the dialog the person is still in: `null` while
   * nothing failed, and empty for a failure that carried no code, which is said all the same.
   */
  let error = $state<string | null>(null);
  /** Whether leaving is asked about, because words that were not sent would be lost. */
  let leaving = $state(false);

  /** Whether the page still asks this question; a late answer reads it. */
  let asked = true;
  onDestroy(() => {
    asked = false;
  });

  /**
   * Leaves the question, unless its instruction is under way. Words that were not sent are asked
   * about first, as leaving a changed form is; an empty question is left at once.
   */
  function close(): void {
    if (busy) return;
    if (instruction.trim().length > 0) {
      leaving = true;
      return;
    }
    onClose();
  }

  /** The person chose to lose the words. */
  function leave(): void {
    leaving = false;
    onClose();
  }

  async function send(): Promise<void> {
    const text = instruction.trim();
    if (text.length === 0 || busy) return;
    // The epic and the project the instruction is for, captured before the await.
    const targetId = epicId;
    const targetProject = projectId;
    /** Whether the question that sent the instruction still stands, for the same epic. */
    const stands = (): boolean => asked && targetId === epicId && targetProject === projectId;
    busy = true;
    error = null;
    try {
      await apiClient.instructDecomposition(targetProject, targetId, {
        plan_id: null,
        instruction: text,
        action: 'rewrite',
      });
      if (!stands()) return;
      // The decomposition opens first, while the question still stands, and only then does the
      // page take the question away: nothing of the answer is left to a component that is gone.
      openEpicDecomposition(targetId, targetProject);
      onClose();
    } catch (err: unknown) {
      if (stands()) error = errorCodeOf(err);
    } finally {
      busy = false;
    }
  }
</script>

<!-- A sent instruction is not unsent text: while it is under way, leaving loses nothing. -->
<UnsavedChangesGuard dirty={!busy && instruction.trim().length > 0} />
<Dialog
  open={true}
  title={$t('control.epic.decompose_again')}
  onClose={close}
  testid="decompose-again-dialog"
>
  {#if error !== null}
    <div data-testid="decompose-again-error">
      <ErrorState code={error} params={{ project_id: projectId }} titleLevel={3} />
    </div>
  {/if}
  <Compose
    bind:value={instruction}
    label={$t('decomposition.again.prompt')}
    placeholder={$t('decomposition.again.example')}
    sendLabel={$t('decomposition.instruct.send')}
    disabledReason={busy ? undefined : $t('decomposition.instruct.required')}
    inputTestid="decompose-again-input"
    submitTestid="decompose-again-send"
    disabled={busy || instruction.trim().length === 0}
    readonly={busy}
    onsend={send}
  />
  <svelte:fragment slot="footer">
    <Button variant="ghost" data-testid="decompose-again-cancel" disabled={busy} onclick={close}>
      {$t('common.action.cancel')}
    </Button>
  </svelte:fragment>
</Dialog>
<ConfirmDialog
  open={leaving}
  title={$t('web.form.unsaved.title', { left: 'dialogue' })}
  consequences={[$t('web.form.unsaved.body', { left: 'dialogue' })]}
  actionLabel={$t('web.form.unsaved.leave', { left: 'dialogue' })}
  cancelLabel={$t('web.form.unsaved.stay', { left: 'dialogue' })}
  testid="decompose-again-leave"
  onConfirm={leave}
  onClose={() => (leaving = false)}
/>
