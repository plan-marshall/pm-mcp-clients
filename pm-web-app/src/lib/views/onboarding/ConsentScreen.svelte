<script lang="ts">
  import { fromStore } from 'svelte/store';
  import ConsentBox from '../../components/ConsentBox.svelte';
  import { currentLocale, hasMessage, t } from '../../i18n';
  import { untrack } from 'svelte';
  import { headingTextsOf, type OfferedLink, type ScreenProps } from './screens';

  /**
   * Every consent state (`<step>.consent`, `<step>.<action>-consent`): what the runtime looks for,
   * where, what it runs, what it never does and the tokens it expects (shared/consents.adoc).
   */
  let { view }: ScreenProps = $props();

  /** One consent of a state that asks several at once, as the state serves it. */
  interface ServedConsent {
    kind?: string;
    runs?: string;
    tokens?: string;
    role?: string;
    harness?: string;
    model?: string;
  }

  /** The kind of the consent that is optional where the state offers to go on without it. */
  const ADVICE_KIND = 'model_advice';

  /** The links that record the consent for later: the remembered answer of a state. */
  const REMEMBER_LINKS = ['remember', 'yes_remember'];

  /** The ways back a state may offer beside its answers: to the settings, on a later run. */
  const BACK_LINKS = ['settings', 'back'];

  /**
   * The links that decline, the one that goes on without the advice and the ways back: none of
   * them accepts.
   */
  const NOT_ACCEPTING = ['no', 'decline', 'no_advice', ...BACK_LINKS];

  /**
   * The way back to the settings, where the state offers one: the consent is then left without an
   * answer. Only a consent of a later run offers it, and the state says so by the link: a page
   * loaded again inside a change of the automatic run's result has nothing else to know it by.
   */
  const wayBack = $derived(view.linkBy(...BACK_LINKS));

  /** The catalogue key of the reason the consent cannot be given: the state offers no link for it. */
  const ACT_NOT_OFFERED = 'web.onboard.act.not_offered';

  /** The link that records the consent for later, where the state offers one. */
  const rememberLink = $derived(view.linkBy(...REMEMBER_LINKS));

  /**
   * The link that accepts for this run: the state's `yes`, else the link the runtime preselects
   * where the state names its acceptance otherwise. A link that declines, goes on without the
   * advice or remembers is never taken for it, whichever of them the runtime preselects.
   */
  const onceLink = $derived(
    view.linkBy('yes') ??
      view.links.find(
        (link) =>
          link.isPrimary && !NOT_ACCEPTING.includes(link.id) && !REMEMBER_LINKS.includes(link.id),
      ),
  );

  /**
   * Takes the accept link the act's words name: the remembered answer by the link that remembers,
   * the answer for this run by the link that accepts once. Neither stands in for the other, and no
   * other link of the state does: an answer the state has no link for is not sent.
   */
  function accept(remember: boolean): void {
    if (withoutAdvice && noAdvice) {
      view.onLink(noAdvice.id);
      return;
    }
    const target: OfferedLink | undefined = remember || rememberedOnly ? rememberLink : onceLink;
    if (!target) return;
    answers += 1;
    view.onLink(target.id, { remember: target === rememberLink, ...answered });
  }

  /** Why the consent cannot be given, as a catalogue key: the state offers no link that accepts. */
  const acceptNotOffered = $derived(onceLink || rememberLink ? undefined : ACT_NOT_OFFERED);

  /** The consent kind the runtime reports; it decides the primary label. */
  const consentKind = $derived(view.field('kind') ?? '');

  /** Whether the consent allows a method that sends what is dictated off the machine. */
  const sendsSpeech = $derived(
    consentKind === 'transcribe_browser' || consentKind === 'transcribe_provider',
  );

  /** Whether the state offers the remembered answer: it is a link of the state, or not offered. */
  const canRemember = $derived(rememberLink !== undefined);

  /**
   * A consent whose one answer is the remembered one: a method of dictation is allowed for later
   * use, never for one run (shared/consents.adoc, The Speech Consents), and so is a state that
   * offers a remembered link and none that accepts for one run.
   */
  const rememberedOnly = $derived(canRemember && (sendsSpeech || onceLink === undefined));

  /**
   * Takes the decline link.
   *
   * A state that offers no `no`/`decline` link answers with its first link that is neither the
   * primary act nor an acceptance of it (`yes`, `remember`, `yes_remember`) nor the consent's
   * separate "without advice" act nor a way back: the refusal must never accept what it declines,
   * and never leaves the run.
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
          link.id !== 'no_advice' &&
          !BACK_LINKS.includes(link.id),
      );
    if (!target) return;
    answers += 1;
    view.onDecline(target.id, { remember: false, ...answered });
  }

  /** The active catalogue's translator, so the texts follow a language switch. */
  const translator = fromStore(t);
  /** The language of the page, for the list of the harnesses' names. */
  const locale = fromStore(currentLocale);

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
    headingTextsOf(
      view.state,
      view.field('summary'),
      translator.current,
      hasMessage,
      view.laterRun,
    ),
  );

  /**
   * What a consent that calls a model runs: the role on its harness and model
   * (shared/consents.adoc, The Consent State), where all three are served.
   *
   * @param served the members that name the task
   * @returns the line, or `undefined` where a part is missing
   */
  function roleTask(served: ServedConsent): string | undefined {
    const { role, harness, model } = served;
    if (!role || !harness || !model) return undefined;
    return translator.current('common.consent.runs.role', { role, harness, model });
  }

  /** What the consent runs: the runtime's own line, else the model task the state names. */
  const runs = $derived(
    view.field('runs') ??
      roleTask({
        role: view.field('role'),
        harness: view.field('harness'),
        model: view.field('model'),
      }),
  );

  /**
   * The names of the enrolled harnesses, as one list in the language of the page: the harnesses
   * the consent's own state lists. The names the view resolves are no such list: without one of
   * the state they are those of every harness the scan showed, found or not, enrolled or not, and
   * a consent names nothing it does not cover.
   */
  const harnessList = $derived(
    new Intl.ListFormat(locale.current, { type: 'conjunction' }).format(
      view
        .arrayField<{ harness_id?: string; display_name?: string; name?: string }>('harnesses')
        .map(
          (harness) =>
            harness?.display_name ?? harness?.name ?? view.harnessNames[harness?.harness_id ?? ''],
        )
        .filter((name): name is string => typeof name === 'string' && name !== ''),
    ),
  );

  /**
   * @param kind the kind of one consent of the state
   * @returns what it allows, as a line: the state's own text of the kind, else the kind's title
   */
  function itemTitle(kind: string): string {
    const own = `onboard.${view.state?.state ?? ''}.item.${kind}`;
    // A text that names the harnesses stands only where their names are known.
    const key = harnessList === '' && hasMessage(`${own}_unnamed`) ? `${own}_unnamed` : own;
    return hasMessage(key)
      ? translator.current(key, { harnesses: harnessList })
      : translator.current(`common.consent.kind.${kind}`);
  }

  /**
   * The consents of a state that asks several at once (`catalogue.consent`: the model probes and
   * the steward's advice), each with what it runs and its tokens. A state that serves one consent
   * has none here and shows its fields.
   */
  const items = $derived(
    view
      .arrayField<ServedConsent>('consents')
      .filter((served) => typeof served?.kind === 'string' && served.kind !== '')
      .map((served) => ({
        kind: served.kind as string,
        title: itemTitle(served.kind as string),
        runs: served.runs ?? roleTask(served),
        tokens: served.tokens,
      })),
  );

  /** Whether the state shows several consents, each as an item of its own. */
  const asksSeveral = $derived(items.length > 1);

  /** Whether the operator chose to go on without the advice. */
  let withoutAdvice = $state(false);

  /** The advice is an answer of its own item where the state lists it and offers to go without. */
  const adviceIsItem = $derived(
    asksSeveral && noAdvice !== undefined && items.some((item) => item.kind === ADVICE_KIND),
  );

  /** The act's words: both consents, or the model probes alone where the advice is refused. */
  const primaryLabel = $derived(
    adviceIsItem
      ? translator.current('web.onboard.catalogue_consent.action', {
          advice: withoutAdvice ? 'no' : 'yes',
        })
      : view.consentAction(rememberedOnly),
  );

  /** How often this browser answered a consent on this screen. */
  let answers = $state(0);

  /** The state as the runtime reported it: another object with every report, the same until then. */
  const reported = $derived(view.state);

  /**
   * How many answers stood when the state on screen was reported. It changes only with a state
   * that follows an answer of this browser, so the consent that comes after an answer starts anew
   * although its id and its kind are those of the one before (a later run stands in the states of
   * the first), and the same consent read again keeps what is ticked.
   */
  const answeredBefore = $derived.by(() => {
    void reported;
    return untrack(() => answers);
  });

  /**
   * Whether the last act declined this consent and the state stayed: nothing was done. The speech
   * role's state stays while it asks its next kind, so a decline there says nothing of the kind.
   */
  const nothingDone = $derived(
    view.declinedConsent === (view.state?.state ?? '') && !view.busy && !('kind' in answered),
  );
</script>

<!-- Each consent starts with its own answer: another state, a later run's in place of the first
     run's, the state that follows an answer given here, and in the one state that asks the speech
     role's consents in turn each kind, and a kind asked anew with another address. -->
{#key `${view.state?.state ?? ''} ${consentKind} ${answered.revision ?? ''} ${view.laterRun} ${answeredBefore}`}
  <ConsentBox
    title={heading.title}
    summary={sendsSpeech
      ? translator.current('common.transcribe.method', { method: speechMethod })
      : (heading.summary ?? undefined)}
    looksFor={view.field('looks_for')}
    inDir={view.field('in')}
    runs={asksSeveral ? undefined : runs}
    sends={speechWhere}
    installs={view.field('installs')}
    fetches={view.field('fetches')}
    never={sendsSpeech ? translator.current('common.transcribe.never') : view.field('never')}
    tokens={asksSeveral ? undefined : view.field('tokens')}
    items={asksSeveral ? items : []}
    optional={adviceIsItem && noAdvice
      ? {
          kind: ADVICE_KIND,
          withoutLabel: view.linkLabel(noAdvice.id),
          without: withoutAdvice,
          onChange: (without: boolean) => (withoutAdvice = without),
        }
      : undefined}
    {canRemember}
    {rememberedOnly}
    {nothingDone}
    busy={view.busy}
    acceptNotOffered={acceptNotOffered ? translator.current(acceptNotOffered) : undefined}
    {primaryLabel}
    declineWithoutAdviceLabel={noAdvice && !adviceIsItem ? view.linkLabel(noAdvice.id) : undefined}
    onDeclineWithoutAdvice={noAdvice && !adviceIsItem ? () => view.onLink(noAdvice.id) : undefined}
    backLabel={wayBack ? view.linkLabel('back') : undefined}
    onBack={wayBack ? () => view.onLink(wayBack.id) : undefined}
    onAccept={accept}
    onDecline={decline}
  />
{/key}
