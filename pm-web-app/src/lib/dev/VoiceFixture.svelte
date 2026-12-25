<script lang="ts" module>
  /** How many fixtures the page shows, one per theme: the first sets the role, the last puts it back. */
  let shown = 0;
  let putBack = (): void => {};
</script>

<script lang="ts">
  import { onMount } from 'svelte';
  import { get } from 'svelte/store';
  import Compose from '../components/Compose.svelte';
  import VoiceInput from '../components/VoiceInput.svelte';
  import { t } from '../i18n';
  import { runtimeStore } from '../stores/runtime';
  import { chooseVoiceMethod, voiceMethodStore } from '../voice/preferences';

  /**
   * The microphone in a composer, as a machine that allows the local model shows it. It records on
   * a press like the real one; what the machine and this browser had is put back on leaving.
   */
  onMount(() => {
    shown += 1;
    if (shown === 1) {
      const role = get(runtimeStore).machineSpeech;
      const chosen = get(voiceMethodStore);
      putBack = () => {
        runtimeStore.update((state) => ({ ...state, machineSpeech: role }));
        chooseVoiceMethod(chosen);
      };
      runtimeStore.update((state) => ({
        ...state,
        machineSpeech: { methods: [{ method: 'local', allowed: true, available: true }] },
      }));
      chooseVoiceMethod('local');
    }
    return () => {
      shown -= 1;
      if (shown === 0) putBack();
    };
  });
</script>

<div data-testid="voice-fixture">
  <Compose
    label={$t('dev.compose.label_tools')}
    sendLabel={$t('dev.compose.send')}
    onsend={() => {}}
  >
    {#snippet tools(field)}
      <VoiceInput target={field} />
    {/snippet}
  </Compose>
</div>
