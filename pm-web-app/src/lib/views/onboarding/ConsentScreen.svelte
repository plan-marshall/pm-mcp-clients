<script lang="ts">
  import { fromStore } from 'svelte/store';
  import ConsentBox from '../../components/ConsentBox.svelte';
  import { hasMessage, t } from '../../i18n';
  import { headingTextsOf, ownActOf, ownActReasonKey, type ScreenProps } from './screens';

  /**
   * Every consent state (`<step>.consent`, `<step>.<action>-consent`): what the runtime looks for,
   * where, what it runs, what it never does and the tokens it expects (shared/consents.adoc).
   */
  let { view }: ScreenProps = $props();

  /** Takes the accept link; "remember" answers the same step with the remembered flag. */
  function accept(remember: boolean): void {
    // A state that names its acceptance otherwise is answered by the link the runtime preselects.
    const target = remember
      ? ownActOf(view, 'remember', 'yes_remember', 'yes')
      : ownActOf(view, 'yes', 'remember', 'yes_remember');
    if (!target) return;
    const remembered = remember || target.id === 'remember' || target.id === 'yes_remember';
    view.onLink(target.id, { remember: remembered, ...answered });
  }

  /** Why the consent cannot be given, as a catalogue key: the state offers no link that accepts. */
  const acceptNotOffered = $derived(ownActReasonKey(view, 'yes', 'remember', 'yes_remember'));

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
    if (target) view.onLink(target.id, { remember: false, ...answered });
  }

  /** The active catalogue's translator, so the texts follow a language switch. */
  const translator = fromStore(t);

  /** Whether the consent allows a method that sends what is dictated off the machine. */
  const sendsSpeech = $derived(
    consentKind === 'transcribe_browser' || consentKind === 'transcribe_provider',
  );

  /**
   * Where the audio goes, for a speech consent (shared/consents.adoc, The Speech Consents): the
   * method's line of the catalogue, with the provider the state names and its address. The kind
   * alone names the method.
   */
  const speechMethod = $derived(consentKind === 'transcribe_browser' ? 'browser' : 'provider');

  /** The provider's id with its address in brackets; the one alone where the other is not named. */
  const speechProvider = $derived.by(() => {
    const id = view.field('provider_id');
    const address = view.field('base_url');
    return id && address ? `${id} (${address})` : (id ?? address ?? 'none');
  });

  const speechWhere = $derived(
    sendsSpeech
      ? translator.current('common.transcribe.where', {
          method: speechMethod,
          provider: speechProvider,
        })
      : undefined,
  );

  /**
   * What an answer to a consent of the speech role names: its kind and the revision of the state. The
   * state asks several kinds in turn under one id, and the runtime takes the answer only for the
   * consent this screen showed, with the address it named.
   */
  const answered = $derived.by((): Record<string, unknown> => {
    if (!sendsSpeech && consentKind !== 'scan_speech_model') return {};
    const revision = view.state?.revision;
    return typeof revision === 'number' ? { kind: consentKind, revision } : { kind: consentKind };
  });

  /** The third answer a state may offer: allow the probing, refuse the model's advice. */
  const noAdvice = $derived(view.linkBy('no_advice'));

  /** The catalogue's heading of the consent state, and the runtime's summary under it. */
  const heading = $derived(
    headingTextsOf(view.state, view.field('summary'), translator.current, hasMessage),
  );
</script>

<!-- One state asks the speech role's consents in turn: each kind, and a kind asked anew with another
     address, starts with its own answer. -->
{#key `${consentKind} ${answered.revision ?? ''}`}
  <ConsentBox
    title={heading.title}
    summary={sendsSpeech
      ? translator.current('common.transcribe.method', { method: speechMethod })
      : (heading.summary ?? undefined)}
    looksFor={view.field('looks_for')}
    inDir={view.field('in')}
    runs={view.field('runs')}
    sends={speechWhere}
    never={sendsSpeech ? translator.current('common.transcribe.never') : view.field('never')}
    tokens={view.field('tokens')}
    canRemember={consentKind !== 'auto_run' && consentKind !== 'verify_harness_profile'}
    {rememberedOnly}
    busy={view.busy}
    acceptNotOffered={acceptNotOffered ? translator.current(acceptNotOffered) : undefined}
    primaryLabel={view.consentAction()}
    declineWithoutAdviceLabel={noAdvice ? view.linkLabel(noAdvice.id) : undefined}
    onDeclineWithoutAdvice={noAdvice ? () => view.onLink(noAdvice.id) : undefined}
    onAccept={accept}
    onDecline={decline}
  />
{/key}
