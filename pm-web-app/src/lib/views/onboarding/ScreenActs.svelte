<script lang="ts">
  import Button from '../../components/Button.svelte';
  import WizardFooter from '../../templates/WizardFooter.svelte';
  import type { OnboardingScreenContext } from './screens';

  /**
   * The acts of a screen in the wizard's footer: one button per link the state offers, _Back_ at the
   * start of the row and the others in the order the runtime lists them. A state without a link draws no
   * row.
   */
  interface Props {
    view: OnboardingScreenContext;
    /** The links to offer; every link of the state by default. */
    links?: OnboardingScreenContext['links'];
    /** The words of an act, where the screen has its own. */
    label?: (id: string) => string;
    /** The test id of an act, where the screen names one. */
    testid?: (link: OnboardingScreenContext['links'][number]) => string;
  }

  let { view, links = view.links, label = view.linkLabel, testid }: Props = $props();

  const backLinks = $derived(links.filter((link) => link.id === 'back'));
  const acts = $derived(links.filter((link) => link.id !== 'back'));
</script>

{#snippet act(link: OnboardingScreenContext['links'][number])}
  <Button
    variant={link.isPrimary ? 'primary' : 'secondary'}
    loading={view.busy}
    data-testid={testid?.(link)}
    onclick={() => view.onLink(link.id)}
  >
    {label(link.id)}
  </Button>
{/snippet}

{#if links.length > 0}
  <WizardFooter class="state-card__actions">
    {#snippet back()}
      {#each backLinks as link (link.id)}{@render act(link)}{/each}
    {/snippet}
    {#each acts as link (link.id)}{@render act(link)}{/each}
  </WizardFooter>
{/if}
