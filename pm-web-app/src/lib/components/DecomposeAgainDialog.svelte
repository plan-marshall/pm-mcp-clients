<script lang="ts">
  import Button from './Button.svelte';
  import Compose from './Compose.svelte';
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
   */
  interface Props {
    /** Whether the question is asked. */
    open: boolean;
    /** The epic to cut again. */
    epicId: string;
    /** The epic's project. */
    projectId: string;
    /** Reports that the question was left or answered; the view takes the dialog away. */
    onClose: () => void;
  }

  let { open, epicId, projectId, onClose }: Props = $props();

  /** What the person wrote about how the epic should be cut differently. */
  let instruction = $state('');
  /** Whether the instruction is being sent. */
  let busy = $state(false);
  /** The code of a refused instruction, drawn in the dialog the person is still in. */
  let error = $state('');

  /** Leaves the question: its words and its refusal go with it, so the next one starts empty. */
  function close(): void {
    instruction = '';
    error = '';
    onClose();
  }

  async function send(): Promise<void> {
    const text = instruction.trim();
    if (text.length === 0 || busy) return;
    // The epic the instruction is for, captured before the await: its answer opens no other epic.
    const targetId = epicId;
    const targetProject = projectId;
    busy = true;
    error = '';
    try {
      await apiClient.instructDecomposition(targetProject, targetId, {
        plan_id: null,
        instruction: text,
        action: 'rewrite',
      });
      if (targetId !== epicId) return;
      close();
      openEpicDecomposition(targetId, targetProject);
    } catch (err: unknown) {
      if (targetId === epicId) error = errorCodeOf(err);
    } finally {
      busy = false;
    }
  }
</script>

<UnsavedChangesGuard dirty={open && instruction.trim().length > 0} />
<Dialog
  {open}
  title={$t('control.epic.decompose_again')}
  onClose={close}
  testid="decompose-again-dialog"
>
  {#if error}
    <div data-testid="decompose-again-error">
      <ErrorState code={error} titleLevel={3} />
    </div>
  {/if}
  <Compose
    bind:value={instruction}
    label={$t('decomposition.again.prompt')}
    placeholder={$t('decomposition.again.example')}
    sendLabel={$t('decomposition.instruct.send')}
    disabledReason={$t('decomposition.instruct.required')}
    inputTestid="decompose-again-input"
    submitTestid="decompose-again-send"
    disabled={busy || instruction.trim().length === 0}
    onsend={send}
  />
  <svelte:fragment slot="footer">
    <Button variant="ghost" data-testid="decompose-again-cancel" onclick={close}>
      {$t('common.action.cancel')}
    </Button>
  </svelte:fragment>
</Dialog>
