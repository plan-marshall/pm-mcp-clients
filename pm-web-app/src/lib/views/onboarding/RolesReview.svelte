<script lang="ts" module>
  /** The operator's unfinished edits of the roles screen. */
  export interface RoleEditSession {
    drafts: Record<string, { harness_id: string; model_id: string; effort: string }>;
    decisions: Record<string, 'accept' | 'reject'>;
    decidedOn: Record<string, string>;
    /** The assignment the state reported when a row was edited by hand, per role. */
    bases: Record<string, string>;
    editing: Record<string, boolean>;
    openAdvisory: Record<string, boolean>;
  }

  /**
   * The edits the operator has made and not yet recorded, kept for this page visit.
   *
   * A refused `roles.validate` returns to this screen as a fresh mount, and so does a back from the
   * validating screen: the edits live outside the component instance, so the hand-typed model ids,
   * the opened rows and the departure decisions survive it (PLAN-66 residue, D3). They are not
   * cleared when the record act is sent — a refused record keeps them. An edit that no longer fits
   * the state is not deleted either: it is not read (see `decisionOf` and `liveDraft` below), and
   * the next edit of the row writes over it.
   */
  export const roleEditSession: RoleEditSession = $state({
    drafts: {},
    decisions: {},
    decidedOn: {},
    bases: {},
    editing: {},
    openAdvisory: {},
  });

  /** Forgets every edit of this page visit; a test that needs a clean session calls it. */
  export function resetRoleEditSession(): void {
    roleEditSession.drafts = {};
    roleEditSession.decisions = {};
    roleEditSession.decidedOn = {};
    roleEditSession.bases = {};
    roleEditSession.editing = {};
    roleEditSession.openAdvisory = {};
  }
</script>

<script lang="ts">
  import { tick } from 'svelte';
  import Button from '../../components/Button.svelte';
  import Icon from '../../components/Icon.svelte';
  import SelectField, { type SelectOption } from '../../components/SelectField.svelte';
  import StatusLabel from '../../components/StatusLabel.svelte';
  import TextField from '../../components/TextField.svelte';
  import { hasMessage, t } from '../../i18n';
  import WizardFooter from '../../templates/WizardFooter.svelte';
  import { listRole } from './listRole';
  import { ownActOf, ownActReasonKey, type ScreenProps } from './screens';
  import { speechRoleOf } from './speech';
  import SpeechLine from './SpeechLine.svelte';
  import StateHeading from './StateHeading.svelte';

  /**
   * The role assignment (`roles.review`, `roles.reconfigure`).
   *
   * The roles are grouped by the phase they serve. Each row names the role, the harness and model
   * it runs on, its effort and where the value comes from: the default, a departure the steward
   * proposed (to accept or reject per role), the operator's own change, or open because no model of
   * the needed class was chosen. A role's advisory opens in place. A role that stands open is
   * assigned in place, and the run waits for it (onboarding-steps-4-7.adoc, Roles).
   */
  let { view }: ScreenProps = $props();

  /** The advisory of one role: what it does, what it needs, and why this tier. */
  interface Advisory {
    does?: string;
    needs?: string;
    why?: string;
    lower_tier?: string;
    steward?: string;
  }

  /** The assignment the steward proposes in place of the default. */
  interface Departure {
    harness_id?: string;
    model_id?: string;
    effort?: string;
    reason?: string;
  }

  /** One role as the runtime reports it. */
  interface RoleRow {
    role: string;
    class?: string;
    phase?: string;
    harness_id?: string;
    model_id?: string;
    effort?: string;
    origin?: string;
    /** The assignment the role holds by default; the row's own values when the state names none. */
    default?: Departure;
    departure?: Departure;
    /** Why `roles.validate` refused this role, when it did. */
    validation?: string;
    advisory?: Advisory;
  }

  /** One choice the operator made for the row's harness, model and effort. */
  interface Draft {
    harness_id: string;
    model_id: string;
    effort: string;
  }

  /** The phases in the order the design draws them. */
  const PHASES = ['planning', 'execution', 'review', 'finalize', 'decisions', 'speech'] as const;

  /** @param phase the phase id @returns the catalogue key of its heading; `other` for an unknown one */
  function phaseKey(phase: string): string {
    return `onboard.roles.phase.${phase}`;
  }

  /** The kinds the sentence over the rows counts beside the default, in the order it names them. */
  const COUNTED = ['steward', 'accepted', 'changed', 'unmet'] as const;

  /** The effort levels a role can carry, and the words the catalogue has for them. */
  const EFFORTS: readonly string[] = ['low', 'medium', 'high'];

  /** The catalogue key of each class of role; a class the catalogue does not name reads as Other. */
  const CLASS_KEYS: Record<string, string> = {
    read_only: 'onboard.roles.class.read_only',
    write: 'onboard.roles.class.write',
    zero_tool: 'onboard.roles.class.zero_tool',
    other: 'onboard.roles.class.other',
  };

  const roles = $derived(view.arrayField<RoleRow>('roles'));

  /** The models the catalogue allows, where the state serves them: a role is given one of them. */
  const allowed = $derived(view.arrayField<{ harness_id?: string; model_id?: string }>('models'));

  /** The rows the operator opened for editing, kept outside the instance (see the module above). */
  const editing = roleEditSession.editing;
  /** The assignment the operator set per role. */
  const drafts = roleEditSession.drafts;
  /** The advisory the operator opened. */
  const openAdvisory = roleEditSession.openAdvisory;
  /** The operator's decision on a departure, per role. */
  const decisions = roleEditSession.decisions;
  /** The departure each decision was taken against, so a proposal that changes drops the decision. */
  const decidedOn = roleEditSession.decidedOn;
  /** The assignment each hand edit started from, so an edit the state has taken in is dropped. */
  const bases = roleEditSession.bases;

  /** @param role the role @returns the proposal the state reports, as the decision records it */
  function departureSnapshot(role: RoleRow): string {
    return JSON.stringify(role.departure ?? null);
  }

  /** @param role the role @returns the assignment the state reports, as a hand edit records it */
  function assignmentSnapshot(role: RoleRow): string {
    return JSON.stringify([role.harness_id ?? '', role.model_id ?? '', role.effort ?? '']);
  }

  /**
   * The operator's decision on the departure the state reports now. A decision taken on another
   * proposal for the same role does not hold: the row starts again from the proposal on screen.
   *
   * @param role the role
   * @returns the decision, or `undefined` for none that holds
   */
  function decisionOf(role: RoleRow): 'accept' | 'reject' | undefined {
    return decidedOn[role.role] === departureSnapshot(role) ? decisions[role.role] : undefined;
  }

  /**
   * The operator's assignment for a row, where it still holds: one that goes with a decision holds
   * as long as the decision does; one made by hand holds while the state reports the assignment it
   * started from. An edit the state has taken in (the record went through, or the role was changed
   * elsewhere) is therefore not read again and never resent.
   *
   * @param role the role
   * @returns the assignment, or `undefined` where none holds
   */
  function liveDraft(role: RoleRow): Draft | undefined {
    const draft = drafts[role.role];
    if (!draft) return undefined;
    if (decidedOn[role.role] !== undefined) return decisionOf(role) ? draft : undefined;
    return bases[role.role] === assignmentSnapshot(role) ? draft : undefined;
  }

  /** @param role the role @returns the assignment the row shows: the operator's, else the runtime's */
  function draftOf(role: RoleRow): Draft {
    return (
      liveDraft(role) ?? {
        harness_id: role.harness_id ?? '',
        model_id: role.model_id ?? '',
        effort: role.effort ?? '',
      }
    );
  }

  /** @param role the role @returns whether no harness and model are assigned yet */
  function isOpen(role: RoleRow): boolean {
    const draft = draftOf(role);
    return draft.harness_id === '' || draft.model_id === '';
  }

  /**
   * Kinds of the origin word, one status label per row.
   *
   * - `unmet` is an open role: no harness or no model yet, whatever was chosen before, so the word
   *   of the row and the count of the record act never disagree;
   * - `accepted` is the operator's acceptance of a steward's departure, unless the row was edited
   *   by hand afterwards; a rejected departure returns the row to the default unless edited;
   * - `changed` is the operator's own assignment;
   * - `steward` is a departure still to decide;
   * - `default` is the shipped assignment.
   *
   * @param role the role's id
   * @returns the kind the row's status label names
   */
  function originOf(role: RoleRow): string {
    const decision = decisionOf(role);
    if (isOpen(role)) return 'unmet';
    if (isHandChanged(role)) return 'changed';
    if (decision === 'accept') return 'accepted';
    if (decision === 'reject') return 'default';
    if (role.origin === 'steward') return 'steward';
    return role.origin === 'changed' ? 'changed' : 'default';
  }

  /** @param kind the origin the row names @returns the tone its status label carries */
  function toneOf(kind: string): 'neutral' | 'attention' | 'danger' | 'success' {
    if (kind === 'unmet') return 'danger';
    if (kind === 'steward') return 'attention';
    if (kind === 'accepted') return 'success';
    return 'neutral';
  }

  /** @param kind the origin the row names @returns the catalogue key of its word */
  function originKey(kind: string): string {
    return `onboard.roles.origin.${kind}`;
  }

  /** @param roleClass the class the state reports @returns the catalogue key of its word */
  function classKey(roleClass: string | undefined): string {
    return CLASS_KEYS[roleClass ?? 'other'] ?? CLASS_KEYS.other;
  }

  /**
   * @param role the role's id
   * @param field the part of the assignment to set
   * @param value the value to set
   */
  function setDraft(role: RoleRow, field: keyof Draft, value: string): void {
    const next = { ...draftOf(role), [field]: value };
    // Another harness has its own models: one it does not allow is not kept.
    if (field === 'harness_id' && modelsServed && !allows(value, next.model_id)) next.model_id = '';
    // A decision taken on another proposal does not hold; the edit starts from the state on screen.
    if (!decisionOf(role)) {
      delete decisions[role.role];
      delete decidedOn[role.role];
      bases[role.role] = assignmentSnapshot(role);
    }
    drafts[role.role] = next;
  }

  /** Whether the state serves the allowed models at all: without them a model id is typed. */
  const modelsServed = $derived(allowed.length > 0);

  /** @param harness a harness id @param model a model id @returns whether the catalogue allows it */
  function allows(harness: string, model: string): boolean {
    return allowed.some((entry) => entry.harness_id === harness && entry.model_id === model);
  }

  /**
   * The models a row can be given: the ones the catalogue allows on the row's harness, and the
   * row's own model where the catalogue does not list it, so a recorded value is shown as it is.
   *
   * @param role the role of the row
   * @returns the options of its model
   */
  function modelOptions(role: RoleRow): SelectOption[] {
    const draft = draftOf(role);
    const ids = allowed
      .filter((entry) => entry.harness_id === draft.harness_id && entry.model_id)
      .map((entry) => entry.model_id as string);
    if (draft.model_id !== '' && !ids.includes(draft.model_id)) ids.push(draft.model_id);
    return ids.map((id) => ({ value: id, label: id }));
  }

  /** @param role the role's id @param decision the decision to take on its departure */
  function decide(role: RoleRow, decision: 'accept' | 'reject'): void {
    decisions[role.role] = decision;
    decidedOn[role.role] = departureSnapshot(role);
    // Accepting takes the steward's proposal; rejecting returns the row to the role's default.
    const target = decision === 'accept' ? role.departure : role.default;
    drafts[role.role] = {
      harness_id: target?.harness_id ?? role.harness_id ?? '',
      model_id: target?.model_id ?? role.model_id ?? '',
      effort: target?.effort ?? role.effort ?? '',
    };
  }

  /**
   * Opens or closes a row's edit, and moves the focus into its first field when it opens, so the
   * operator lands where they act instead of at the top of the page.
   *
   * The field is reached through the row the act stands in, by reference: a selector written from
   * the role's id would break on an id with a quote, and would lean on a test attribute.
   *
   * @param role the role whose row is opened
   * @param act the act that was pressed
   */
  async function toggleEdit(role: RoleRow, act: EventTarget | null): Promise<void> {
    editing[role.role] = !editing[role.role];
    if (!editing[role.role]) return;
    const rowElement = act instanceof Element ? act.closest('li') : null;
    await tick();
    rowElement?.querySelector<HTMLElement>('.roles-row__edit select')?.focus();
  }

  /** The harnesses a role can be assigned to, by their names. */
  const harnessOptions = $derived.by((): SelectOption[] => {
    const names = view.harnessNames;
    const options: SelectOption[] = [];
    for (const [id, name] of Object.entries(names)) {
      options.push({ value: id, label: name });
    }
    for (const role of roles) {
      const id = role.harness_id ?? '';
      if (id !== '' && !options.some((option) => option.value === id)) {
        options.push({ value: id, label: id });
      }
    }
    return options;
  });

  /** @param id the harness's id @returns the name the runtime reports for it, or the id */
  function harnessLabel(id: string): string {
    return view.harnessNames[id] ?? id;
  }

  const effortOptions = $derived<SelectOption[]>([
    { value: '', label: $t('onboard.roles.effort.none') },
    ...EFFORTS.map((effort) => ({
      value: effort,
      label: $t(`onboard.roles.effort.${effort}`),
    })),
  ]);

  /** The roles of one phase, in the runtime's order. */
  interface PhaseGroup {
    phase: string;
    title: string;
    roles: RoleRow[];
  }

  const groups = $derived.by((): PhaseGroup[] => {
    const found: PhaseGroup[] = [];
    for (const phase of [...PHASES, 'other']) {
      const members = roles.filter(
        (role) =>
          (PHASES.includes(role.phase as (typeof PHASES)[number]) ? role.phase : 'other') === phase,
      );
      if (members.length > 0) {
        found.push({ phase, title: phaseKey(phase), roles: members });
      }
    }
    return found;
  });

  /** The roles nothing assigns yet: the run waits for each of them. */
  const openRoles = $derived(roles.filter(isOpen));
  /**
   * The rows the operator changed by hand.
   *
   * A row with a departure decision travels as that decision, and a hand change after it travels
   * as an assignment beside it: the decision says what was taken, the assignment what the operator
   * set last.
   */
  const changedRows = $derived(roles.filter(isHandChanged));
  /** The rows whose departure the operator decided, of the roles the state lists now. */
  const decidedRows = $derived(roles.filter((role) => decisionOf(role) !== undefined));

  /**
   * What the rows come to: how many run on the default, how many departures the steward proposes
   * and how many were accepted, how many the operator changed, how many stand open.
   */
  const tally = $derived.by(() => {
    const found = Object.fromEntries(['default', ...COUNTED].map((kind) => [kind, 0])) as Record<
      'default' | (typeof COUNTED)[number],
      number
    >;
    for (const role of roles) {
      const kind = originOf(role);
      if (kind in found) found[kind as keyof typeof found] += 1;
    }
    return found;
  });

  /** @param role the role's id @returns the assignment the operator's decision settles on, if any */
  function decidedTarget(role: RoleRow): Draft | undefined {
    const decision = decisionOf(role);
    if (!decision) return undefined;
    const target = decision === 'accept' ? role.departure : role.default;
    if (!target) return undefined;
    return {
      harness_id: target.harness_id ?? role.harness_id ?? '',
      model_id: target.model_id ?? role.model_id ?? '',
      effort: target.effort ?? role.effort ?? '',
    };
  }

  /** @param role the role's id @returns whether the draft differs from the assignment it starts at */
  function isHandChanged(role: RoleRow): boolean {
    const start = decidedTarget(role) ?? {
      harness_id: role.harness_id ?? '',
      model_id: role.model_id ?? '',
      effort: role.effort ?? '',
    };
    const draft = draftOf(role);
    return (
      draft.harness_id !== start.harness_id ||
      draft.model_id !== start.model_id ||
      draft.effort !== start.effort
    );
  }

  /** @param role the role's id @returns the word beside its effort, from the catalogue */
  function effortLabel(role: RoleRow): string {
    return effortWord(draftOf(role).effort);
  }

  /**
   * The catalogue's word for an effort it names, and the value itself for one it does not: the
   * engine defines the effort as what the harness accepts for the model
   * (`model-work/01-roles-and-configuration.adoc:84`), so a value outside low, medium and high is a
   * legal fact, never a missing translation.
   *
   * @param effort the effort the assignment carries
   * @returns the word to show
   */
  function effortWord(effort: string): string {
    if (effort === '') return $t('onboard.roles.effort.none');
    const key = `onboard.roles.effort.${effort}`;
    return hasMessage(key) ? $t(key) : effort;
  }

  /** @param role the role's id @returns the assignment the steward proposes, in the row's words */
  function departureLabel(role: RoleRow): string {
    const departure = role.departure;
    if (!departure) return '';
    const harness = harnessLabel(departure.harness_id ?? '');
    const model = departure.model_id ?? '';
    const effort = departure.effort ? ` · ${effortWord(departure.effort)}` : '';
    return `${harness} · ${model}${effort}`;
  }

  /** @returns the link that records the assignment: the state's accept, its set, or the preselected one */
  function recordLink() {
    return ownActOf(view, 'accept', 'set');
  }

  /** Why the record act cannot be sent, as a catalogue key. */
  const notOffered = $derived(ownActReasonKey(view, 'accept', 'set'));

  /** The state's other links, beside the steward act and the record act, as the design draws them. */
  const otherLinks = $derived(
    view.links.filter(
      (link) => link.id !== recordLink()?.id && link.id !== 'ask_steward' && link.id !== 'speech',
    ),
  );

  /** Records the assignment: the changed rows, the decided departures, or nothing when untouched. */
  function record(): void {
    const target = recordLink();
    if (!target) return;
    const body: Record<string, unknown> = {};
    if (decidedRows.length > 0) {
      body.departures = decidedRows.map((role) => ({
        role: role.role,
        decision: decisionOf(role),
      }));
    }
    if (changedRows.length > 0) {
      body.roles = changedRows.map((role) => {
        const draft = draftOf(role);
        return {
          role: role.role,
          harness_id: draft.harness_id,
          model_id: draft.model_id,
          effort: draft.effort,
        };
      });
    }
    view.onLink(target.id, body);
  }
</script>

{#snippet linkAct(link: (typeof otherLinks)[number])}
  <Button
    variant="secondary"
    loading={view.busy}
    onclick={() => view.onLink(link.id)}
    data-testid={`roles-link-${link.id}`}
  >
    {view.linkLabel(link.id)}
  </Button>
{/snippet}

<div class="state-card" data-testid="roles-screen">
  <div class="state-card__header">
    <StateHeading {view} />
    {#if view.state?.state === 'roles.review'}
      <p class="state-card__summary" data-testid="roles-counts">
        {#if tally.default === roles.length}
          {$t('onboard.roles.review.defaults', { count: roles.length })}
        {:else}
          {$t('onboard.roles.review.defaults_some', {
            defaults: tally.default,
            count: roles.length,
          })}
          {#each COUNTED as kind (kind)}
            {#if tally[kind] > 0}
              {$t(`onboard.roles.review.count.${kind}`, { count: tally[kind] })}{' '}
            {/if}
          {/each}
        {/if}
      </p>
    {/if}
  </div>

  <div class="roles-groups">
    {#each groups as group (group.phase)}
      <section class="roles-group" data-testid={`roles-phase-${group.phase}`}>
        <h2 class="roles-group__title">{$t(group.title)}</h2>
        <ul class="roles-group__list list-rows" {...listRole}>
          {#each group.roles as role (role.role)}
            {@const kind = originOf(role)}
            <li class="roles-row list-row" data-testid={`role-row-${role.role}`}>
              <div class="roles-row__main">
                <span class="roles-row__role">{role.role}</span>
                <span class="roles-row__class mono">{$t(classKey(role.class))}</span>
                <span class="roles-row__assignment mono">
                  {#if draftOf(role).harness_id}
                    {harnessLabel(draftOf(role).harness_id)} · {draftOf(role).model_id}
                  {:else}
                    {$t('onboard.roles.review.no_harness')}
                  {/if}
                </span>
                <span class="roles-row__effort">{effortLabel(role)}</span>
                <StatusLabel tone={toneOf(kind)} label={$t(originKey(kind))} />
              </div>

              {#if role.departure}
                <p class="roles-row__proposed" data-testid={`role-departure-proposed-${role.role}`}>
                  {$t('onboard.roles.review.proposed', { assignment: departureLabel(role) })}
                  {#if role.departure.reason}— {role.departure.reason}{/if}
                </p>
              {/if}

              {#if role.validation}
                <p class="roles-row__validation" data-testid={`role-validation-${role.role}`}>
                  <Icon name="state.alert" size={16} />
                  <span>{$t('onboard.roles.review.refused')} {role.validation}</span>
                </p>
              {/if}

              <div class="roles-row__acts">
                {#if role.departure}
                  <Button
                    variant="secondary"
                    size="sm"
                    loading={view.busy}
                    aria-pressed={decisionOf(role) === 'accept'}
                    onclick={() => decide(role, 'accept')}
                    data-testid={`role-departure-accept-${role.role}`}
                  >
                    {$t('onboard.roles.review.accept_departure')}
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    loading={view.busy}
                    aria-pressed={decisionOf(role) === 'reject'}
                    onclick={() => decide(role, 'reject')}
                    data-testid={`role-departure-reject-${role.role}`}
                  >
                    {$t('onboard.roles.review.reject_departure')}
                  </Button>
                {/if}
                <Button
                  variant="ghost"
                  size="sm"
                  icon="act.edit"
                  aria-label={$t('onboard.roles.review.change_for', { role: role.role })}
                  title={$t('onboard.roles.review.change_for', { role: role.role })}
                  aria-expanded={editing[role.role] ?? false}
                  onclick={(event: MouseEvent) => void toggleEdit(role, event.currentTarget)}
                  data-testid={`role-change-${role.role}`}
                >
                  {$t('onboard.roles.review.change')}
                </Button>
                {#if role.advisory}
                  <Button
                    variant="ghost"
                    size="sm"
                    aria-expanded={openAdvisory[role.role] ?? false}
                    aria-label={$t('onboard.roles.review.advisory_for', { role: role.role })}
                    title={$t('onboard.roles.review.advisory_for', { role: role.role })}
                    onclick={() => (openAdvisory[role.role] = !openAdvisory[role.role])}
                    data-testid={`role-advisory-${role.role}`}
                  >
                    {$t('onboard.roles.review.advisory_label')}
                  </Button>
                {/if}
              </div>

              {#if editing[role.role]}
                <div class="roles-row__edit">
                  <SelectField
                    label={$t('onboard.roles.review.harness')}
                    value={draftOf(role).harness_id}
                    options={harnessOptions}
                    placeholder={$t('onboard.roles.review.no_harness')}
                    testid={`role-harness-${role.role}`}
                    onchange={(value) => setDraft(role, 'harness_id', value)}
                  />
                  {#if modelsServed}
                    <SelectField
                      label={$t('onboard.roles.review.model')}
                      value={draftOf(role).model_id}
                      options={modelOptions(role)}
                      placeholder={$t('onboard.roles.review.choose_model')}
                      testid={`role-model-${role.role}`}
                      onchange={(value) => setDraft(role, 'model_id', value)}
                    />
                  {:else}
                    <TextField
                      label={$t('onboard.roles.review.model')}
                      value={draftOf(role).model_id}
                      mono
                      testid={`role-model-${role.role}`}
                      oninput={(event) => setDraft(role, 'model_id', event.currentTarget.value)}
                    />
                  {/if}
                  <SelectField
                    label={$t('onboard.roles.review.effort_field')}
                    value={draftOf(role).effort}
                    options={effortOptions}
                    testid={`role-effort-${role.role}`}
                    onchange={(value) => setDraft(role, 'effort', value)}
                  />
                </div>
              {/if}

              {#if openAdvisory[role.role] && role.advisory}
                <dl class="roles-advisory" data-testid={`role-advisory-body-${role.role}`}>
                  {#if role.advisory.does}
                    <div class="roles-advisory__row">
                      <dt>{$t('onboard.roles.review.does')}</dt>
                      <dd>{role.advisory.does}</dd>
                    </div>
                  {/if}
                  {#if role.advisory.needs}
                    <div class="roles-advisory__row">
                      <dt>{$t('onboard.roles.review.needs')}</dt>
                      <dd>{role.advisory.needs}</dd>
                    </div>
                  {/if}
                  {#if role.advisory.why}
                    <div class="roles-advisory__row">
                      <dt>{$t('onboard.roles.review.why')}</dt>
                      <dd>{role.advisory.why}</dd>
                    </div>
                  {/if}
                  {#if role.advisory.lower_tier}
                    <div class="roles-advisory__row">
                      <dt>{$t('onboard.roles.review.lower_tier')}</dt>
                      <dd>{role.advisory.lower_tier}</dd>
                    </div>
                  {/if}
                  <div class="roles-advisory__row">
                    <dt>{$t('onboard.roles.review.steward')}</dt>
                    <dd>
                      {role.advisory.steward ??
                        role.departure?.reason ??
                        $t('onboard.roles.review.no_departure')}
                    </dd>
                  </div>
                </dl>
              {/if}
            </li>
          {/each}
        </ul>
      </section>
    {/each}
  </div>

  {#if view.linkBy('speech')}
    <SpeechLine
      methods={speechRoleOf(view.state?.speech)}
      busy={view.busy}
      onChoose={() => view.onLink('speech')}
    />
  {/if}

  <WizardFooter class="state-card__actions">
    {#snippet back()}
      {#each otherLinks as link (link.id)}
        {#if link.id === 'back'}{@render linkAct(link)}{/if}
      {/each}
    {/snippet}
    {#each otherLinks as link (link.id)}
      {#if link.id !== 'back'}{@render linkAct(link)}{/if}
    {/each}
    {#if view.linkBy('ask_steward')}
      <Button
        variant="secondary"
        loading={view.busy}
        onclick={() => view.onLink('ask_steward')}
        data-testid="roles-ask-steward"
      >
        {$t('onboard.roles.review.ask_steward')}
      </Button>
    {/if}
    <Button
      variant="primary"
      loading={view.busy}
      disabled={openRoles.length > 0 || notOffered !== undefined}
      disabledReason={notOffered ? $t(notOffered) : undefined}
      onclick={record}
      data-testid="roles-record"
    >
      {#if openRoles.length > 0}
        {$t('onboard.roles.review.open_roles', { count: openRoles.length })}
      {:else if changedRows.length > 0 || decidedRows.length > 0}
        {$t('onboard.roles.review.save', { count: roles.length })}
      {:else}
        {$t('onboard.roles.review.action')}
      {/if}
    </Button>
  </WizardFooter>
</div>

<style>
  .roles-groups {
    display: flex;
    flex-direction: column;
    gap: var(--space-5);
  }

  .roles-group__title {
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
    margin: 0 0 var(--space-2);
  }

  .roles-group__list {
    display: flex;
    flex-direction: column;
    gap: 0;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .roles-row {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding-block: var(--space-2);
    background-color: transparent;
    border: 0;
    border-block-end: 1px solid var(--color-border);
    border-radius: 0;
  }

  .roles-row__main {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    gap: var(--space-3);
    font-size: var(--text-sm);
  }

  .roles-row__role {
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
  }

  .roles-row__class,
  .roles-row__assignment,
  .roles-row__effort {
    color: var(--color-text-secondary);
    overflow-wrap: anywhere;
  }

  .roles-row__acts {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
  }

  .roles-row__proposed {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .roles-row__validation {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-danger);
  }

  .roles-row__edit {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-3);
  }

  .roles-advisory {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    margin: 0;
    padding: var(--space-3);
    background-color: var(--color-bg-subtle);
    border-radius: var(--radius-sm);
    font-size: var(--text-sm);
  }

  .roles-advisory__row {
    display: grid;
    grid-template-columns: 10rem 1fr;
    gap: var(--space-3);
  }

  .roles-advisory__row dt {
    color: var(--color-text-muted);
  }

  .roles-advisory__row dd {
    margin: 0;
    color: var(--color-text-primary);
  }

  @media (max-width: 767px) {
    .roles-advisory__row {
      grid-template-columns: 1fr;
      gap: var(--space-1);
    }
  }
</style>
