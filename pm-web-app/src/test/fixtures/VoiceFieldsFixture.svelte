<script lang="ts">
  import Compose from '../../lib/components/Compose.svelte';
  import Dialog from '../../lib/components/Dialog.svelte';
  import TextArea from '../../lib/components/TextArea.svelte';
  import VoiceInput from '../../lib/components/VoiceInput.svelte';

  /**
   * A panel that closes on `Escape`, with the two fields that can be dictated into. Every visible
   * text comes from the caller.
   */
  interface Props {
    /** The names of the panel, the composer, its send act and the prose area. */
    names: { panel: string; composer: string; send: string; prose: string };
    /** The text of the prose area, passed one way as the decision's fields pass theirs. */
    text?: string;
    /** What the prose area is about. */
    subject?: string;
    /** The project of the prose area. */
    project?: string;
    /** Whether the prose area takes no text now. */
    disabled?: boolean;
    onclose?: () => void;
    onsend?: (text: string) => void;
    oninput?: (text: string) => void;
  }

  let {
    names,
    text = '',
    subject = 'one',
    project = 'beta',
    disabled = false,
    onclose = () => {},
    onsend = () => {},
    oninput = () => {},
  }: Props = $props();
</script>

<Dialog open={true} title={names.panel} onClose={onclose} testid="panel">
  <Compose ariaLabel={names.composer} sendLabel={names.send} inputTestid="composer" {onsend}>
    {#snippet tools(field)}
      <VoiceInput target={field} project="alpha" />
    {/snippet}
  </Compose>
  <div data-testid="prose-field">
    <TextArea
      label={names.prose}
      value={text}
      testid="prose"
      {disabled}
      dictation={{ project, subject }}
      oninput={(event) => oninput(event.currentTarget.value)}
    />
  </div>
</Dialog>
