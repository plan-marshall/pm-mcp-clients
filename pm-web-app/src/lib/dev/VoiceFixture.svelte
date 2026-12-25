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
    const role = get(runtimeStore).machineSpeech;
    const chosen = get(voiceMethodStore);
    runtimeStore.update((state) => ({
      ...state,
      machineSpeech: { methods: [{ method: 'local', allowed: true, available: true }] },
    }));
    chooseVoiceMethod('local');
    return () => {
      runtimeStore.update((state) => ({ ...state, machineSpeech: role }));
      chooseVoiceMethod(chosen);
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
