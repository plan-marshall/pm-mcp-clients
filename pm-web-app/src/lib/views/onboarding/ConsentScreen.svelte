<script lang="ts">
  import { fromStore } from 'svelte/store';
  import ConsentBox from '../../components/ConsentBox.svelte';
  import { hasMessage, t } from '../../i18n';
  import { headingTextsOf, type ScreenProps } from './screens';

  /**
   * Every consent state (`<step>.consent`, `<step>.<action>-consent`): what the runtime looks for,
   * where, what it runs, what it never does and the tokens it expects (shared/consents.adoc).
   */
  let { view }: ScreenProps = $props();

  /** Takes the accept link; "remember" answers the same step with the remembered flag. */
  function accept(remember: boolean): void {
    const target = remember
      ? (view.linkBy('remember', 'yes_remember', 'yes') ?? view.links[view.links.length - 1])
      : (view.linkBy('yes', 'remember', 'yes_remember') ?? view.links[view.links.length - 1]);
    if (!target) return;
    const remembered = remember || target.id === 'remember' || target.id === 'yes_remember';
    view.onLink(target.id, { remember: remembered });
  }

  /** The consent kind the runtime reports; it decides remembers and the primary label. */
  const consentKind = $derived(view.field('kind') ?? '');

  /** A state whose only affirmative link is the remembered one offers no one-run choice. */
  const rememberedOnly = $derived(
    consentKind === 'transcribe_browser' ||
      consentKind === 'transcribe_provider' ||
      (view.linkBy('yes', 'remember') === undefined && view.linkBy('yes_remember') !== undefined),
  );

  /**
   * Takes the decline link.
   *
   * A state that offers no `no`/`decline` link answers with its first link that is neither the
   * primary act nor an acceptance of it (`yes`, `remember`, `yes_remember`) nor the consent's
   * separate "without advice" act: the refusal must never accept what it declines.
   */
  function decline(): void {
    const target =
      view.linkBy('no', 'decline') ??
      view.links.find(
        (link) =>
          !link.isPrimary &&
          link.id !== 'yes' &&
          link.id !== 'remember' &&
          link.id !== 'yes_remember' &&
          link.id !== 'no_advice',
      );
    if (target) view.onLink(target.id, { remember: false });
  }

  /** The third answer a state may offer: allow the probing, refuse the model's advice. */
  const noAdvice = $derived(view.linkBy('no_advice'));

  /** The active catalogue's translator, so the heading follows a language switch. */
  const translator = fromStore(t);

  /** The catalogue's heading of the consent state, and the runtime's summary under it. */
  const heading = $derived(
    headingTextsOf(view.state, view.field('summary'), translator.current, hasMessage),
  );
</script>

<ConsentBox
  title={heading.title}
  summary={heading.summary ?? undefined}
  looksFor={view.field('looks_for')}
  inDir={view.field('in')}
  runs={view.field('runs')}
  never={view.field('never')}
  tokens={view.field('tokens')}
  canRemember={consentKind !== 'auto_run' && consentKind !== 'verify_harness_profile'}
  rememberedOnly={rememberedOnly}
  busy={view.busy}
  primaryLabel={view.consentAction()}
  declineWithoutAdviceLabel={noAdvice ? view.linkLabel(noAdvice.id) : undefined}
  onDeclineWithoutAdvice={noAdvice ? () => view.onLink(noAdvice.id) : undefined}
  onAccept={accept}
  onDecline={decline}
/>
