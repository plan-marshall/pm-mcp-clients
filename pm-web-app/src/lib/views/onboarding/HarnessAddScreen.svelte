<script lang="ts">
  import { onMount, tick } from 'svelte';
  import Button from '../../components/Button.svelte';
  import FormStatus from '../../components/FormStatus.svelte';
  import RadioGroup from '../../components/RadioGroup.svelte';
  import SelectField from '../../components/SelectField.svelte';
  import TextField from '../../components/TextField.svelte';
  import { currentLocale, hasMessage, humanizeKey, t } from '../../i18n';
  import WizardFooter from '../../templates/WizardFooter.svelte';
  import { uniqueId } from '../../utils/uniqueId';
  import {
    HARNESS_ADD_FIELDS,
    isHarnessAddField,
    keepHarnessAddDraft,
    keptHarnessAddDraft,
    takeAskedHarnessAddField,
    type HarnessAddDraft,
    type HarnessAddField,
  } from './harnessAdd';
  import { keyedRows } from './keyedRows';
  import { listRole } from './listRole';
  import ScreenBack from './ScreenBack.svelte';
  import { isWayBackId, type ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** A harness the new one can start from, as the state lists it. */
  interface Profile {
    harness_id?: string;
    name?: string;
  }

  /** The fields that must hold a value before the harness can be verified. */
  const REQUIRED = [
    'executable',
    'name',
    'client_id',
  ] as const satisfies readonly HarnessAddField[];

  /** The settings of the headless call, served together as the state's `call`. */
  const CALL_FIELDS: readonly HarnessAddField[] = [
    'arguments',
    'mcp_config',
    'output',
    'usage',
    'version_probe',
  ];

  /** How the harness writes its answer. */
  const OUTPUTS = ['text', 'json_lines'] as const;

  /** What the verification found at one stage, as the runtime reports it. */
  interface Finding {
    stage?: string;
    /** The finding, in the runtime's sentence. */
    finding?: string;
    /** The field of the draft the finding concerns. */
    field?: string;
    /** What the runtime proposes to do about it, in its own sentence. */
    fix?: string;
  }

  /** The fields whose control shows an error of its own; a finding of another stands above them. */
  const ERROR_FIELDS: readonly HarnessAddField[] = HARNESS_ADD_FIELDS.filter(
    (field) => field !== 'output',
  );

  /**
   * Adding a harness that is not listed (`harness.add`; onboarding.adoc, Add a Harness That Is Not
   * Listed): the executable, the name and the id, the known harness to start from, and how it is
   * called headless. The link `submit` carries the fields as its body. A required field that is
   * empty is named before the click: the act is held with its reason, the reason stands in the
   * form's status line, and the empty field carries it in its description.
   *
   * A verification that failed leads back here with the stage, its finding and the field to fix
   * (state catalogue, `harness.verify-profile`, `stage_failed`): the finding stands at its field,
   * under the stage's name, until the field is changed, and a finding that names no field of the
   * form stands above the fields.
   *
   * *Use its shipped settings* (link `known`) points at a known harness by its path: it carries the
   * executable, and nothing else of the form.
   */
  let { view }: ScreenProps = $props();

  const uid = uniqueId('harness-add');
  const statusId = `${uid}-status`;

  /**
   * What the operator typed on this screen; the state's own values stand where nothing was. The
   * way back from the verification opens the form with what was typed before it.
   */
  let draft = $state<HarnessAddDraft>(keptHarnessAddDraft());
  let form = $state<HTMLFormElement | null>(null);

  /**
   * Whether the call settings the state serves belong to the harness chosen under "Start from":
   * the state serves one `call`, that of the harness it proposes. Another harness's settings are
   * served by nothing, so they are neither shown nor sent under its id.
   */
  const servedCallFits = $derived(
    (draft.start_from ?? view.field('start_from') ?? '') === (view.field('start_from') ?? ''),
  );

  /** @param field a field of the form @returns the value the state serves for it */
  function served(field: HarnessAddField): string {
    if (!CALL_FIELDS.includes(field)) return view.field(field) ?? '';
    if (!servedCallFits) return '';
    const call = view.state?.call;
    const value =
      call !== null && typeof call === 'object' ? (call as Record<string, unknown>)[field] : '';
    return typeof value === 'string' ? value : '';
  }

  /** @param field a field of the form @returns what is typed for it, else what is served */
  function valueOf(field: HarnessAddField): string {
    return draft[field] ?? served(field);
  }

  /** The fields changed since the form was drawn: the finding of a changed field is answered. */
  let changed = $state<Partial<Record<HarnessAddField, true>>>({});

  /**
   * Takes what was typed or chosen for a field.
   *
   * @param field a field of the form
   * @param value its new value
   */
  function typed(field: HarnessAddField, value: string): void {
    draft[field] = value;
    changed[field] = true;
  }

  /** The findings of the failed verification that still stand, as the state serves them. */
  const findings = $derived.by((): Finding[] => {
    const served = view.state?.verification;
    const list =
      served !== null && typeof served === 'object'
        ? (served as { findings?: unknown }).findings
        : undefined;
    if (!Array.isArray(list)) return [];
    return (list as Finding[]).filter(
      (finding) =>
        typeof finding?.finding === 'string' &&
        finding.finding !== '' &&
        !(isHarnessAddField(finding.field) && changed[finding.field]),
    );
  });

  /**
   * @param finding a finding
   * @returns its sentence and the fix it names under the name of its stage, as a fact line of the
   *          catalogue; the two alone where it names no stage
   */
  function findingText(finding: Finding): string {
    const sentence = [finding.finding, finding.fix].filter(Boolean).join(' · ');
    if (!finding.stage) return sentence;
    const key = `onboard.harness.verify.stage.${finding.stage}`;
    const label = hasMessage(key) ? $t(key) : humanizeKey(finding.stage);
    return $t('onboard.state.fact_line', { label, value: sentence });
  }

  /** @param finding a finding @returns whether a control of the form shows it */
  function atField(finding: Finding): boolean {
    return isHarnessAddField(finding.field) && ERROR_FIELDS.includes(finding.field);
  }

  /**
   * @param field a field of the form
   * @returns what the verification found at it, or nothing
   */
  function errorOf(field: HarnessAddField): string | undefined {
    const own = findings.filter((finding) => finding.field === field).map(findingText);
    if (own.length === 0) return undefined;
    return new Intl.ListFormat($currentLocale, { type: 'unit' }).format(own);
  }

  /** The findings no control shows, with a key each. */
  const unplaced = $derived(
    keyedRows(
      findings.filter((finding) => !atField(finding)),
      (finding) => finding.stage,
    ),
  );

  /** The required fields that are empty, in the order of the form. */
  const missing = $derived(REQUIRED.filter((field) => valueOf(field).trim().length === 0));

  /** Why the harness cannot be verified yet: the empty fields, by name. */
  const reason = $derived.by(() => {
    if (missing.length === 0) return '';
    const fields = new Intl.ListFormat($currentLocale, { type: 'conjunction' }).format(
      missing.map((field) => $t(`onboard.harness.add.required.${field}`)),
    );
    return $t('onboard.harness.add.required', { fields });
  });

  /** The harnesses to start from; the served one stays a choice where the list leaves it out. */
  const startFromOptions = $derived.by(() => {
    const options = view
      .arrayField<Profile>('profiles')
      .filter((profile) => typeof profile.harness_id === 'string')
      .map((profile) => ({
        value: profile.harness_id as string,
        label: profile.name ?? view.harnessNames[profile.harness_id as string] ?? '',
      }));
    const current = valueOf('start_from');
    if (current && !options.some((option) => option.value === current)) {
      options.unshift({ value: current, label: view.harnessNames[current] ?? current });
    }
    return options;
  });

  const submitLink = $derived(view.linkBy('submit'));
  /** The other acts of the state, beside the way back and the form's own. */
  const otherLinks = $derived(
    view.links.filter((link) => !isWayBackId(link.id) && link.id !== submitLink?.id),
  );

  /** @param field a field of the form @returns the id of its control */
  function idOf(field: HarnessAddField): string {
    return `${uid}-${field}`;
  }

  /**
   * What describes a field: its hint, or the finding of the verification in its place, and the
   * reason of the held act while the field is required and empty.
   *
   * @param field a field of the form
   * @param hasHint whether the field shows a hint
   * @returns the attribute to spread onto the field, or nothing
   */
  function describe(field: HarnessAddField, hasHint = false): Record<string, string> {
    const ids: string[] = [];
    // The error stands in the hint's place while it shows.
    if (errorOf(field)) ids.push(`${idOf(field)}-error`);
    else if (hasHint) ids.push(`${idOf(field)}-hint`);
    if ((missing as readonly HarnessAddField[]).includes(field)) ids.push(statusId);
    return {
      ...(ids.length > 0 ? { 'aria-describedby': ids.join(' ') } : {}),
      ...((REQUIRED as readonly HarnessAddField[]).includes(field)
        ? { 'aria-required': 'true' }
        : {}),
    };
  }

  /** Whether the step this form sent is on its way: the focus is restored when it was refused. */
  let sent = false;

  /**
   * Sends the fields; an empty required field keeps the screen. A field the state serves no value
   * for and nobody filled, as the harness to start from, is not sent as an empty word, and neither
   * is a call setting of a harness the state serves none for.
   */
  function verify(event: SubmitEvent): void {
    event.preventDefault();
    if (missing.length > 0 || !submitLink) return;
    const body = Object.fromEntries(
      HARNESS_ADD_FIELDS.map((field) => [field, valueOf(field).trim()] as const).filter(
        ([field, value]) =>
          value !== '' ||
          (field !== 'start_from' && (servedCallFits || !CALL_FIELDS.includes(field))),
      ),
    );
    // What was typed is kept, and not what the state served: a served value follows its state.
    keepHarnessAddDraft({ ...draft });
    sent = true;
    view.onLink(submitLink.id, body);
  }

  /**
   * Takes another act of the state. *Use its shipped settings* (`known`) carries the path that
   * points at the known harness; an empty path is not sent as an empty word.
   *
   * @param id the id of the link
   */
  function take(id: string): void {
    const executable = valueOf('executable').trim();
    if (id === 'known' && executable !== '') view.onLink(id, { executable });
    else view.onLink(id);
  }

  // The filled act is disabled while its step runs, which takes the focus from it. A refused step
  // leaves the form on screen: the focus returns to the act, where it was, unless it stands on a
  // control of the form.
  $effect(() => {
    if (view.busy || !sent) return;
    sent = false;
    const focused = document.activeElement;
    if (!form || (focused && focused !== document.body && form.contains(focused))) return;
    form.querySelector<HTMLElement>('button[type="submit"]')?.focus();
  });

  // A finding of the verification leads back to its field: the form opens at it.
  onMount(async () => {
    const asked = takeAskedHarnessAddField();
    if (asked === null) return;
    await tick();
    form?.querySelector<HTMLElement>(`[name="${asked}"]`)?.focus();
  });
</script>

<form
  class="state-card"
  novalidate
  onsubmit={verify}
  bind:this={form}
  data-testid="harness-add-form"
>
  <div class="state-card__header">
    <StateHeading {view} />
  </div>

  {#if unplaced.length > 0}
    <ul class="harness-add__findings" data-testid="harness-add-findings" {...listRole}>
      {#each unplaced as { row: finding, key } (key)}
        <li>{findingText(finding)}</li>
      {/each}
    </ul>
  {/if}

  <div class="harness-add">
    <TextField
      id={idOf('executable')}
      value={valueOf('executable')}
      label={$t('onboard.field.executable')}
      hint={$t('web.onboard.harness_add.executable_hint')}
      name="executable"
      mono
      spellcheck="false"
      autocapitalize="none"
      autocomplete="off"
      readonly={view.busy}
      oninput={(event) => typed('executable', event.currentTarget.value)}
      error={errorOf('executable')}
      {...describe('executable', true)}
    />
    <div class="harness-add__pair">
      <TextField
        id={idOf('name')}
        value={valueOf('name')}
        label={$t('onboard.field.name')}
        name="name"
        autocomplete="off"
        readonly={view.busy}
        oninput={(event) => typed('name', event.currentTarget.value)}
        error={errorOf('name')}
        {...describe('name')}
      />
      <TextField
        id={idOf('client_id')}
        value={valueOf('client_id')}
        label={$t('onboard.field.client_id')}
        name="client_id"
        mono
        spellcheck="false"
        autocapitalize="none"
        autocomplete="off"
        readonly={view.busy}
        oninput={(event) => typed('client_id', event.currentTarget.value)}
        error={errorOf('client_id')}
        {...describe('client_id')}
      />
    </div>
    <SelectField
      id={idOf('start_from')}
      value={valueOf('start_from')}
      label={$t('onboard.field.start_from')}
      hint={servedCallFits ? $t('onboard.harness.add.start_from_hint') : undefined}
      name="start_from"
      options={startFromOptions}
      disabled={view.busy}
      onchange={(value) => typed('start_from', value)}
      error={errorOf('start_from')}
    />

    <details class="harness-add__call" open>
      <summary class="harness-add__call-summary">{$t('onboard.harness.add.call')}</summary>
      <div class="harness-add__call-fields">
        <TextField
          id={idOf('arguments')}
          value={valueOf('arguments')}
          label={$t('onboard.field.arguments')}
          optional
          name="arguments"
          mono
          spellcheck="false"
          autocapitalize="none"
          autocomplete="off"
          readonly={view.busy}
          oninput={(event) => typed('arguments', event.currentTarget.value)}
          error={errorOf('arguments')}
        />
        <TextField
          id={idOf('mcp_config')}
          value={valueOf('mcp_config')}
          label={$t('onboard.field.mcp_config')}
          optional
          name="mcp_config"
          mono
          spellcheck="false"
          autocapitalize="none"
          autocomplete="off"
          readonly={view.busy}
          oninput={(event) => typed('mcp_config', event.currentTarget.value)}
          error={errorOf('mcp_config')}
        />
        <RadioGroup
          legend={$t('onboard.field.output')}
          name="output"
          value={valueOf('output')}
          options={OUTPUTS.map((output) => ({
            value: output,
            label: $t(`onboard.harness.add.output.${output}`),
          }))}
          disabled={view.busy}
          onchange={(value) => typed('output', value)}
        />
        <TextField
          id={idOf('usage')}
          value={valueOf('usage')}
          label={$t('onboard.field.usage')}
          optional
          name="usage"
          mono
          spellcheck="false"
          autocapitalize="none"
          autocomplete="off"
          readonly={view.busy}
          oninput={(event) => typed('usage', event.currentTarget.value)}
          error={errorOf('usage')}
        />
        <TextField
          id={idOf('version_probe')}
          value={valueOf('version_probe')}
          label={$t('onboard.field.version_probe')}
          optional
          name="version_probe"
          mono
          spellcheck="false"
          autocapitalize="none"
          autocomplete="off"
          readonly={view.busy}
          oninput={(event) => typed('version_probe', event.currentTarget.value)}
          error={errorOf('version_probe')}
        />
      </div>
    </details>
  </div>

  <div class="harness-add__status" data-testid="harness-add-status">
    <FormStatus id={statusId} message={reason} />
  </div>

  <WizardFooter class="state-card__actions">
    {#snippet back()}<ScreenBack {view} />{/snippet}
    {#each otherLinks as link (link.id)}
      <Button variant="secondary" loading={view.busy} onclick={() => take(link.id)}>
        {view.linkLabel(link.id)}
      </Button>
    {/each}
    {#if submitLink}
      <Button
        variant={submitLink.isPrimary ? 'primary' : 'secondary'}
        type="submit"
        disabled={missing.length > 0}
        disabledReason={reason}
        showReason={false}
        loading={view.busy}
        data-testid="harness-add-verify"
      >
        {view.linkLabel(submitLink.id)}
      </Button>
    {/if}
  </WizardFooter>
</form>

<style>
  .harness-add {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    max-inline-size: 36rem;
  }

  /* The findings no control of the form shows stand above it. */
  .harness-add__findings {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    margin-block-end: var(--space-4);
    list-style: none;
    font-size: var(--text-sm);
    color: var(--color-danger);
  }

  /* The name and the short id share one line; on a phone each takes the width. */
  .harness-add__pair {
    display: grid;
    grid-template-columns: 2fr 1fr;
    gap: var(--space-3);
  }

  .harness-add__call-summary {
    cursor: pointer;
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
  }

  .harness-add__call-fields {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    margin-block-start: var(--space-3);
  }

  .harness-add__status {
    margin-block-start: var(--space-3);
  }

  @media (max-width: 767px) {
    .harness-add__pair {
      grid-template-columns: 1fr;
    }
  }
</style>
