<script lang="ts" module>
  /** One choice the operator made for a row's harness, model and effort. */
  interface Draft {
    harness_id: string;
    model_id: string;
    effort: string;
  }

  /** What the operator did to one role and has not recorded yet. */
  interface RoleEdit {
    /** The assignment the row shows in place of the state's. */
    draft: Draft;
    /** The assignment the state reported when the edit was made. */
    base: string;
    /** The decision on the steward's departure, where the edit is one. */
    decision?: 'accept' | 'reject';
    /** The departure the decision was taken on. */
    decidedOn?: string;
    /** The assignment the decision settled on: a draft that differs from it was edited by hand. */
    settled?: Draft;
  }

  /** The rows the operator opened on the roles screen. */
  export interface RoleEditSession {
    editing: Record<string, boolean>;
    openAdvisory: Record<string, boolean>;
  }

  /**
   * The rows and advisories the operator opened, kept for this page visit: a refused
   * `roles.validate` returns to this screen as a fresh mount, and the rows stay open over it.
   */
  export const roleEditSession: RoleEditSession = $state({
    editing: {},
    openAdvisory: {},
  });

  /**
   * The edits the operator has made and not yet recorded, per role, kept outside the component
   * instance for the same reason. They are no state of the page: each instance reads them through
   * its own `edits`, which drops what holds no more with every state the runtime reports.
   */
  let keptEdits: Record<string, RoleEdit> = {};

  /**
   * The act this browser left the screen by, where it is one the edits outlive: the record, which
   * a refusal returns from, and the choice of the dictation methods, which returns by itself. A
   * record the runtime refused outright is no such act: the mark is taken back with its answer.
   */
  let leftBy: 'record' | 'speech' | null = null;

  /** Forgets every edit of this page visit; a test that needs a clean session calls it. */
  export function resetRoleEditSession(): void {
    keptEdits = {};
    leftBy = null;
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
  import { isWayBackId, ownActOf, ownActReasonKey, type ScreenProps } from './screens';
  import { speechRoleOf } from './speech';
  import SpeechLine from './SpeechLine.svelte';
  import StateHeading from './StateHeading.svelte';

  /**
   * The role assignment (`roles.review`, in the first run and in a later one).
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
  /** The advisory the operator opened. */
  const openAdvisory = roleEditSession.openAdvisory;

  /** @param role the role @returns the proposal the state reports, as a decision records it */
  function departureSnapshot(role: RoleRow): string {
    return JSON.stringify(role.departure ?? null);
  }

  /** @param role the role @returns the assignment the state reports, as an edit records it */
  function assignmentSnapshot(role: RoleRow): string {
    return JSON.stringify([role.harness_id ?? '', role.model_id ?? '', role.effort ?? '']);
  }

  /**
   * The edits that still hold against the roles the state reports. An edit holds while the state
   * reports the assignment it started from, and a decision while it also reports the proposal it
   * was taken on. Every other one is dropped, not set aside: the state took the edit in, or the
   * role was changed or proposed anew elsewhere, and an edit that came back with a later state
   * would be shown, and sent, as if it had just been made.
   *
   * @param held the edits held so far
   * @param reported the roles of the state
   * @returns the edits that hold; `held` itself where all of them do
   */
  function holding(
    held: Record<string, RoleEdit>,
    reported: readonly RoleRow[],
  ): Record<string, RoleEdit> {
    const kept: Record<string, RoleEdit> = {};
    let dropped = false;
    for (const [id, edit] of Object.entries(held)) {
      const role = reported.find((candidate) => candidate.role === id);
      const holds =
        role !== undefined &&
        edit.base === assignmentSnapshot(role) &&
        (edit.decision === undefined || edit.decidedOn === departureSnapshot(role));
      if (holds) kept[id] = edit;
      else dropped = true;
    }
    return dropped ? kept : held;
  }

  /**
   * What the edits of the visit come to when the screen opens. They outlive the screen only where
   * this browser left it by an act they belong to: the choice of the dictation methods, and its
   * own record that comes back refused, with a row marked. A record that went through took them
   * in. Left any other way (the steward asked again, here or elsewhere, a step back), the
   * proposals on the list are new ones even where they read the same, so no decision holds; an
   * edit by hand stays while the state still reports what it started from, also one made after a
   * decision. A decision nobody edited leaves nothing: it is no edit by hand.
   */
  function reopen(): void {
    const by = leftBy;
    leftBy = null;
    if (by === 'speech') return;
    const refused = view.arrayField<RoleRow>('roles').some((role) => role.validation);
    if (by === 'record') {
      if (!refused) keptEdits = {};
      return;
    }
    const reopened: Record<string, RoleEdit> = {};
    for (const [id, edit] of Object.entries(keptEdits)) {
      if (edit.decision === undefined) reopened[id] = edit;
      else if (edit.settled && !sameDraft(edit.draft, edit.settled)) {
        reopened[id] = { draft: edit.draft, base: edit.base };
      }
    }
    keptEdits = reopened;
  }

  /** @param one an assignment @param other another @returns whether they are the same assignment */
  function sameDraft(one: Draft, other: Draft): boolean {
    return (
      one.harness_id === other.harness_id &&
      one.model_id === other.model_id &&
      one.effort === other.effort
    );
  }

  reopen();

  /**
   * The operator's edits that hold against the state on screen, per role. They are read anew with
   * every state the runtime reports, and what a state drops is dropped from what the visit keeps.
   */
  let edits = $derived.by(() => {
    keptEdits = holding(keptEdits, roles);
    return keptEdits;
  });

  /** @param role the role @param edit its edit from now on */
  function keep(role: RoleRow, edit: RoleEdit): void {
    keptEdits = { ...edits, [role.role]: edit };
    edits = keptEdits;
    // The operator is at the list again: whatever act was pressed before did not leave it.
    leftBy = null;
  }

  /**
   * @param role the role
   * @returns the operator's decision on the departure the state reports, or `undefined` for none
   */
  function decisionOf(role: RoleRow): 'accept' | 'reject' | undefined {
    return edits[role.role]?.decision;
  }

  /** @param role the role @returns the assignment the row shows: the operator's, else the runtime's */
  function draftOf(role: RoleRow): Draft {
    return (
      edits[role.role]?.draft ?? {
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
    // An edit after a decision stays beside it; any other starts from the state on screen.
    const held = edits[role.role];
    keep(role, { ...held, draft: next, base: held?.base ?? assignmentSnapshot(role) });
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
    // Accepting takes the steward's proposal; rejecting returns the row to the role's default.
    const target = decision === 'accept' ? role.departure : role.default;
    const settled = {
      harness_id: target?.harness_id ?? role.harness_id ?? '',
      model_id: target?.model_id ?? role.model_id ?? '',
      effort: target?.effort ?? role.effort ?? '',
    };
    keep(role, {
      decision,
      decidedOn: departureSnapshot(role),
      base: assignmentSnapshot(role),
      draft: settled,
      settled,
    });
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

  /**
   * Whether the act that records can say _Use the defaults_: every role runs on its default, in
   * the state and on the page. A role the state records as changed, a departure that stands open
   * and an edit made here are each no default, whatever the act sends.
   */
  const allOnDefault = $derived(tally.default === roles.length);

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
    leftBy = 'record';
    const sent = view.onLink(target.id, body);
    // The edits are forgotten only with a record the runtime took: a refused one recorded none of
    // them, so the list is not left by it, however the screen is left afterwards.
    void Promise.resolve(sent).then((taken) => {
      // No step was sent either where another one is under way: this act recorded nothing.
      if (taken !== true && leftBy === 'record') leftBy = null;
    });
  }

  /**
   * Takes another link of the state: no act the edits outlive, unless it is named as one.
   *
   * @param id the link's id
   * @param by the act the edits outlive, where the link is one
   */
  function leave(id: string, by: 'speech' | null = null): void {
    leftBy = by;
    view.onLink(id);
  }
</script>

{#snippet linkAct(link: (typeof otherLinks)[number])}
  <Button
    variant="secondary"
    loading={view.busy}
    onclick={() => leave(link.id)}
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
      onChoose={() => leave('speech', 'speech')}
    />
  {/if}

  <WizardFooter class="state-card__actions">
    {#snippet back()}
      {#each otherLinks as link (link.id)}
        {#if isWayBackId(link.id)}{@render linkAct(link)}{/if}
      {/each}
    {/snippet}
    {#each otherLinks as link (link.id)}
      {#if !isWayBackId(link.id)}{@render linkAct(link)}{/if}
    {/each}
    {#if view.linkBy('ask_steward')}
      <Button
        variant="secondary"
        loading={view.busy}
        onclick={() => leave('ask_steward')}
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
      {:else if !allOnDefault}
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
