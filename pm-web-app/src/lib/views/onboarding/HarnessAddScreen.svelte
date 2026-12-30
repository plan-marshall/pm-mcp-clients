<script lang="ts">
  import { onMount, tick } from 'svelte';
  import Button from '../../components/Button.svelte';
  import FormStatus from '../../components/FormStatus.svelte';
  import RadioGroup from '../../components/RadioGroup.svelte';
  import SelectField from '../../components/SelectField.svelte';
  import TextField from '../../components/TextField.svelte';
  import { currentLocale, t } from '../../i18n';
  import WizardFooter from '../../templates/WizardFooter.svelte';
  import { uniqueId } from '../../utils/uniqueId';
  import {
    HARNESS_ADD_FIELDS,
    keepHarnessAddDraft,
    keptHarnessAddDraft,
    takeAskedHarnessAddField,
    type HarnessAddDraft,
    type HarnessAddField,
  } from './harnessAdd';
  import ScreenBack from './ScreenBack.svelte';
  import type { ScreenProps } from './screens';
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

  /**
   * Adding a harness that is not listed (`harness.add`; onboarding.adoc, Add a Harness That Is Not
   * Listed): the executable, the name and the id, the known harness to start from, and how it is
   * called headless. The link `submit` carries the fields as its body. A required field that is
   * empty is named before the click: the act is held with its reason, the reason stands in the
   * form's status line, and the empty field carries it in its description.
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
    view.links.filter((link) => link.id !== 'back' && link.id !== submitLink?.id),
  );

  /** @param field a field of the form @returns the id of its control */
  function idOf(field: HarnessAddField): string {
    return `${uid}-${field}`;
  }

  /**
   * What describes a field: its hint, and the reason of the held act while the field is required
   * and empty.
   *
   * @param field a field of the form
   * @param hasHint whether the field shows a hint
   * @returns the attribute to spread onto the field, or nothing
   */
  function describe(field: HarnessAddField, hasHint = false): Record<string, string> {
    const ids: string[] = [];
    if (hasHint) ids.push(`${idOf(field)}-hint`);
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
      oninput={(event) => (draft.executable = event.currentTarget.value)}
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
        oninput={(event) => (draft.name = event.currentTarget.value)}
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
        oninput={(event) => (draft.client_id = event.currentTarget.value)}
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
      onchange={(value) => (draft.start_from = value)}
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
          oninput={(event) => (draft.arguments = event.currentTarget.value)}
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
          oninput={(event) => (draft.mcp_config = event.currentTarget.value)}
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
          onchange={(value) => (draft.output = value)}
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
          oninput={(event) => (draft.usage = event.currentTarget.value)}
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
          oninput={(event) => (draft.version_probe = event.currentTarget.value)}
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
      <Button variant="secondary" loading={view.busy} onclick={() => view.onLink(link.id)}>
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
