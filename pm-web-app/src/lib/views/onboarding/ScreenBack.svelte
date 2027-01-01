<script lang="ts">
  import Button from '../../components/Button.svelte';
  import { isWayBackId, type OnboardingScreenContext } from './screens';

  /**
   * The way back of a screen: the state's `back` link, or the implicit `step_out` of a later run,
   * as the button that stands at the start of the act's row (`WizardFooter`). A later run's way
   * back is *Back to the settings* (`machine-settings.adoc`); a state that offers no way back
   * draws nothing.
   */
  interface Props {
    view: OnboardingScreenContext;
    /** The links to look for the way back in; every link of the state by default. */
    links?: OnboardingScreenContext['links'];
    /** The words of the act, where the screen has its own. */
    label?: (id: string) => string;
    /** The test id of the act, where the screen names one. */
    testid?: (link: OnboardingScreenContext['links'][number]) => string;
  }

  let { view, links = view.links, label = view.linkLabel, testid }: Props = $props();

  const backLinks = $derived(links.filter((link) => isWayBackId(link.id)));
</script>

{#each backLinks as link (link.id)}
  <Button
    variant={link.isPrimary ? 'primary' : 'secondary'}
    loading={view.busy}
    data-testid={testid?.(link)}
    onclick={() => view.onLink(link.id)}
  >
    {label(link.id)}
  </Button>
{/each}
