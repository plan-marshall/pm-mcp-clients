<script lang="ts">
  import type { Snippet } from 'svelte';
  import { t } from '../i18n';
  import { harnessUsageText } from '../display/harnessUsage';
  import { proposalDelta } from './choiceProposal';
  import Button from './Button.svelte';
  import { uniqueId } from '../utils/uniqueId';
  import WizardFooter from '../templates/WizardFooter.svelte';

  /**
   * ③ Harnesses: choose the ones to enrol, one of them the default.
   *
   * Every found harness is listed with its version, its path and whether it can run workers;
   * what it reports of its tokens stands below it as information, never as a condition. The
   * default is one round button per ticked row under the column's heading; a row that cannot be
   * chosen says why in the normal secondary colour, and only its box, sign and name are greyed.
   *
   * The row is the published `HarnessScanResult` (pm-api) and the `harness.choose` row
   * (`14-machine-onboarding.adoc:301-307`): its id, name, path, version, whether it is found,
   * supported and worker-eligible, what it reports of its token usage and its missing figures, and
   * its default mark. No source publishes a `token_detail` field, so the screen reads none.
   *
   * A later run starts from what is enrolled (`machine-settings.adoc`, _The Harnesses Again_): an
   * enrolled harness is ticked, one found since is offered unticked and named as new, an enrolled
   * one no longer found is shown as missing, and the default and a harness that roles use are
   * locked with the reason. The row says which it is with `enrolled` and `used_by_roles`, which no
   * published contract names yet: a row without `enrolled` is ticked only where it is the default.
   */
  interface HarnessRow {
    harness_id: string;
    name: string;
    path?: string;
    version?: string;
    found: boolean;
    supported: boolean;
    worker_eligible: boolean;
    token_usage?: string;
    missing_figures?: string[];
    usage?: { coverage?: string; figures?: Record<string, string> };
    default?: boolean;
    reason?: string;
    /** The versions the profile supports, as one range, where the version found is not one. */
    supported_versions?: string;
    /** The icon the runtime fetched from the maker, served by the runtime itself. */
    icon_url?: string;
    /** Whether the harness is enrolled on this machine, in a later run. */
    enrolled?: boolean;
    /** How many roles use the harness, in a later run. */
    used_by_roles?: number;
  }

  export let harnesses: readonly HarnessRow[] = [];
  export let busy = false;
  /** Why the act cannot be sent: the state offers no link for it. The act is then disabled with this reason. */
  export let notOffered: string | undefined = undefined;
  /** Whether the choice is a later run: it then starts from what is enrolled. */
  export let laterRun = false;
  /** Opens the later run of the roles, where a harness is locked by the roles that use it. */
  export let onReassign: (() => void) | undefined = undefined;

  /** The way back of a later run, at the start of the act's row. */
  export let wayBack: Snippet | undefined = undefined;
  export let onCheck: (chosen: string[], defaultId: string) => void = () => {};
  /** Runs the scan again (*Look again*), where the state offers it. */
  export let onLookAgain: (() => void) | undefined = undefined;
  /** Opens the form for a harness that is not listed, where the state offers it. */
  export let onAdd: (() => void) | undefined = undefined;

  const uid = uniqueId('harness-choice');
  const defaultHeadingId = `${uid}-default`;

  function eligible(row: HarnessRow): boolean {
    return row.found && row.supported && row.worker_eligible;
  }

  /**
   * @param row the harness row
   * @returns how many roles use the harness in a later run; a first run has none to keep
   */
  function rolesUsing(row: HarnessRow): number {
    const count = laterRun ? Number(row.used_by_roles ?? 0) : 0;
    return Number.isFinite(count) && count > 0 ? count : 0;
  }

  /**
   * @param row the harness row
   * @returns whether the row is an enrolled harness the scan no longer finds
   */
  function missing(row: HarnessRow): boolean {
    return laterRun && row.enrolled === true && !row.found;
  }

  /**
   * @param row the harness row
   * @returns whether the row is the recorded default of a later run that the scan no longer finds:
   *   it cannot be removed before another harness is the default
   */
  function goneDefault(row: HarnessRow): boolean {
    return missing(row) && row.default === true;
  }

  /**
   * @param row the harness row
   * @returns whether the row can stand in the choice: a usable harness, one the roles keep, or the
   *   default that is gone
   */
  function selectable(row: HarnessRow): boolean {
    return eligible(row) || rolesUsing(row) > 0 || goneDefault(row);
  }

  /**
   * @param row the harness row
   * @returns whether the state proposes the row: every usable one in the first run, the enrolled
   *   ones, the default and those the roles keep in a later run
   */
  function proposed(row: HarnessRow): boolean {
    if (!laterRun) return eligible(row);
    return (
      rolesUsing(row) > 0 ||
      goneDefault(row) ||
      (eligible(row) && (row.enrolled === true || row.default === true))
    );
  }

  function initialSelection(list: readonly HarnessRow[]): { chosen: string[]; defaultId: string } {
    const choosable = list.filter(proposed);
    const recorded = list.find((h) => h.default && choosable.includes(h));
    return {
      chosen: choosable.map((h) => h.harness_id),
      defaultId: recorded?.harness_id ?? choosable[0]?.harness_id ?? '',
    };
  }

  let prevHarnesses: readonly HarnessRow[] = harnesses;
  let initial = initialSelection(harnesses);
  let chosen: string[] = [...initial.chosen];
  let defaultId = initial.defaultId;
  // Whether the operator picked the default themselves; until they do, the state's own mark wins.
  let defaultTouched = false;
  // The edits a refreshed proposal dropped because the harness they belonged to is gone or no
  // longer a choice, and the choices the proposal itself withdrew.
  let droppedEdits: string[] = [];
  let withdrawn: string[] = [];
  // The harness an untick of the default made the default, until the operator picks one.
  let movedDefaultId = '';
  // A path the runtime serves but the browser cannot load falls back to the monogram, so a broken
  // icon never replaces the row's only mark.
  let failedIconPaths: Record<string, string> = {};

  /**
   * @param a one harness row
   * @param b another row of the same harness
   * @returns whether the two rows propose the same choice for that harness
   */
  function sameChoice(a: HarnessRow, b: HarnessRow): boolean {
    return (
      a.found === b.found &&
      a.supported === b.supported &&
      a.worker_eligible === b.worker_eligible &&
      Boolean(a.default) === Boolean(b.default) &&
      a.enrolled === b.enrolled &&
      rolesUsing(a) === rolesUsing(b)
    );
  }

  // A refresh keeps the operator's ticks and default for every harness that stays a legal choice,
  // proposes a newly eligible one, and drops a tick a refreshed scan or default makes meaningless
  // — saying so.
  $: {
    const delta = proposalDelta(
      prevHarnesses.map((h) => h.harness_id),
      harnesses.map((h) => h.harness_id),
    );
    const choiceChanged = harnesses.some((row) => {
      const before = prevHarnesses.find((h) => h.harness_id === row.harness_id);
      return before !== undefined && !sameChoice(before, row);
    });
    if (delta.added.length > 0 || delta.removed.length > 0 || choiceChanged) {
      const previous = prevHarnesses;
      prevHarnesses = harnesses;
      const offered = harnesses.filter(selectable).map((h) => h.harness_id);
      const untickedGone = previous.filter(
        (h) => selectable(h) && !offered.includes(h.harness_id) && !chosen.includes(h.harness_id),
      );
      // One notice for a change the operator made, one for a choice the refreshed proposal withdrew.
      droppedEdits = untickedGone.map((h) => h.name);
      withdrawn = previous
        .filter((h) => chosen.includes(h.harness_id) && !offered.includes(h.harness_id))
        .map((h) => h.name);
      const kept = chosen.filter((id) => offered.includes(id));
      const previouslyOffered = previous.filter(selectable).map((h) => h.harness_id);
      // A later run proposes what is enrolled: a harness found since arrives unticked.
      const nowProposed = harnesses.filter(proposed).map((h) => h.harness_id);
      const added = nowProposed.filter(
        (id) => !previouslyOffered.includes(id) && !kept.includes(id),
      );
      chosen = [...kept, ...added];
      const recordedId = harnesses.find(
        (h) => h.default && offered.includes(h.harness_id),
      )?.harness_id;
      if (!chosen.includes(defaultId)) defaultId = chosen[0] ?? '';
      if (!defaultTouched && recordedId && chosen.includes(recordedId)) defaultId = recordedId;
    }
  }

  /**
   * Why a ticked row of a later run cannot be unticked: roles use the harness, or it is the
   * default and no other harness has been made the default yet.
   *
   * @param row the harness row
   * @param currentDefault the id of the harness chosen as the default
   * @param ticked the ids of the ticked rows
   * @returns `roles`, `default`, or `null` where the row is free
   */
  function lockOf(
    row: HarnessRow,
    currentDefault: string,
    ticked: readonly string[],
  ): 'roles' | 'default' | null {
    if (!laterRun || !ticked.includes(row.harness_id)) return null;
    if (rolesUsing(row) > 0) return 'roles';
    return row.harness_id === currentDefault ? 'default' : null;
  }

  function rememberIconFailure(harnessId: string, path: string): void {
    failedIconPaths = { ...failedIconPaths, [harnessId]: path };
  }

  function toggle(id: string): void {
    if (chosen.includes(id)) {
      chosen = chosen.filter((value) => value !== id);
      if (defaultId === id) {
        defaultId = chosen[0] ?? '';
        movedDefaultId = defaultId;
      }
    } else {
      chosen = [...chosen, id];
      if (!defaultId) {
        defaultId = id;
      }
    }
  }

  function makeDefault(id: string): void {
    if (chosen.includes(id)) {
      defaultId = id;
      defaultTouched = true;
      movedDefaultId = '';
    }
  }

  /**
   * Why a row cannot be chosen, or that it can: not found, a version the profile does not
   * support (with the range that is, where the state names it), unable to run workers.
   *
   * @param row the harness row
   * @param translate the active catalogue's `t`
   * @returns the line under the row's name
   */
  function statusOf(row: HarnessRow, translate: typeof $t): string {
    if (missing(row)) return translate('onboard.harness.choose.missing');
    if (!row.found) return translate('onboard.harness.choose.not_found');
    if (!row.supported) {
      // A row without a version says "this version", never "version  is not supported".
      const version = row.version?.trim() ?? '';
      const key =
        version === ''
          ? 'onboard.harness.choose.version_unsupported_unnamed'
          : 'onboard.harness.choose.version_unsupported';
      return row.supported_versions
        ? translate(`${key}_range`, { version, range: row.supported_versions })
        : translate(key, { version });
    }
    if (!row.worker_eligible) {
      const unable = translate('onboard.harness.choose.no_workers');
      return row.reason ? `${unable} · ${row.reason}` : unable;
    }
    return translate('onboard.harness.choose.supported');
  }

  /**
   * The harness's fetched icon, where the runtime serves one from a same-origin path.
   *
   * An absolute URL is refused: the browser must never load an icon from a maker's server, so a
   * harness that carries one keeps its monogram instead. A backslash, a double slash and any
   * control character are refused for the same reason: the browser strips a tab, a newline or a
   * carriage return and normalises a backslash, so each of them can turn the value into another
   * origin's URL.
   *
   * @param row the harness row
   * @returns the path to draw, or an empty string when the row carries none
   */
  function harnessIconPath(row: HarnessRow): string {
    const path = row.icon_url?.trim() ?? '';
    // eslint-disable-next-line no-control-regex -- the control characters are what this refuses
    if (/[\u0000-\u001f\u007f\\]/.test(path) || path.startsWith('//') || !path.startsWith('/')) {
      return '';
    }
    return path;
  }

  /**
   * The monogram of a harness without a fetched icon: the initial letters of up to two words,
   * in the rounded square the harness icon specification draws. A capital inside a word starts a
   * word of its own, so `OpenCode` is `OC`.
   *
   * @param row the harness row
   * @returns one or two upper-case letters
   */
  function monogram(row: HarnessRow): string {
    const words = (row.name?.trim() || row.harness_id)
      .trim()
      .split(/\s+|(?<=\p{Ll})(?=\p{Lu})/u)
      .filter(Boolean);
    if (words.length === 0) {
      return '?';
    }
    return words
      .slice(0, 2)
      .map((word) => [...word][0]?.toUpperCase() ?? '')
      .join('');
  }

  $: defaultName = harnesses.find((h) => h.harness_id === defaultId)?.name ?? '';
  $: movedDefaultName =
    movedDefaultId && movedDefaultId === defaultId
      ? (harnesses.find((h) => h.harness_id === movedDefaultId)?.name ?? '')
      : '';
  $: movedDefaultLine = movedDefaultName
    ? $t('onboard.harness.choose.new_default', { name: movedDefaultName })
    : '';
  $: primaryLabel =
    chosen.length === 0
      ? $t('onboard.harness.choose.none')
      : $t('onboard.harness.choose.action', { count: chosen.length, name: defaultName });
</script>

<section class="choice-screen" data-testid="harness-choose-screen">
  <div class="harness-list">
    <div class="harness-list__head">
      <p class="choice-screen__label">{$t('onboard.harness.choose.found')}</p>
      <span class="choice-screen__label" id={defaultHeadingId} data-testid="harness-default-heading"
        >{$t('onboard.harness.choose.default')}</span
      >
    </div>

    <ul class="choice-screen__list card-list">
      {#each harnesses as harness (harness.harness_id)}
        {@const ticked = chosen.includes(harness.harness_id)}
        {@const lock = lockOf(harness, defaultId, chosen)}
        <!-- A ticked row that is gone can be given up once nothing locks it, and not taken back. -->
        {@const canChoose = lock === null && (eligible(harness) || ticked)}
        {@const describedBy = [
          eligible(harness) ? '' : `${uid}-status-${harness.harness_id}`,
          lock === null ? '' : `${uid}-lock-${harness.harness_id}`,
        ]
          .filter(Boolean)
          .join(' ')}
        {@const titleId = `${uid}-name-${harness.harness_id}`}
        {@const iconPath = harnessIconPath(harness)}
        {@const iconFailed = failedIconPaths[harness.harness_id] === iconPath}
        <li
          class="choice-screen__row"
          class:harness-row--off={!eligible(harness) && lock === null}
          data-harness={harness.harness_id}
        >
          <input
            type="checkbox"
            checked={ticked}
            disabled={!canChoose}
            aria-label={harness.name}
            aria-describedby={describedBy || undefined}
            onchange={() => toggle(harness.harness_id)}
            data-testid={`harness-toggle-${harness.harness_id}`}
          />

          {#if iconPath && !iconFailed}
            <img
              class="choice-screen__icon"
              src={iconPath}
              alt=""
              aria-hidden="true"
              data-testid={`harness-icon-${harness.harness_id}`}
              onerror={() => rememberIconFailure(harness.harness_id, iconPath)}
            />
          {:else}
            <span
              class="choice-screen__monogram"
              aria-hidden="true"
              data-testid={`harness-monogram-${harness.harness_id}`}>{monogram(harness)}</span
            >
          {/if}

          <div class="choice-screen__row-main">
            <span class="choice-screen__row-title">
              <span id={titleId}>{harness.name}</span>
              {#if harness.version}<span class="choice-screen__row-meta">
                  {harness.version}</span
                >{/if}
            </span>
            <span class="choice-screen__row-meta mono">{harness.path ?? ''}</span>
            <span
              class="choice-screen__row-meta"
              class:harness-row__reason={!eligible(harness)}
              id={`${uid}-status-${harness.harness_id}`}>{statusOf(harness, $t)}</span
            >
            {#if laterRun && harness.found && harness.enrolled === false}
              <span
                class="choice-screen__row-meta"
                data-testid={`harness-new-${harness.harness_id}`}
                >{$t('onboard.harness.choose.new_since')}</span
              >
            {/if}
            {#if lock !== null}
              <span
                class="choice-screen__row-meta harness-row__reason"
                id={`${uid}-lock-${harness.harness_id}`}
                data-testid={`harness-locked-${harness.harness_id}`}
              >
                {#if lock === 'roles'}
                  {$t('web.settings.harnesses.used_by_roles', { count: rolesUsing(harness) })}
                  {#if onReassign}
                    <button
                      type="button"
                      class="harness-row__reassign"
                      disabled={busy}
                      onclick={() => onReassign?.()}
                      data-testid={`harness-reassign-${harness.harness_id}`}
                      >{$t('web.settings.harnesses.reassign')}</button
                    >
                  {/if}
                {:else}
                  {$t('web.settings.harnesses.default_locked')}
                {/if}
              </span>
            {/if}
            {#if harness.found}
              <span class="choice-screen__row-meta">{harnessUsageText($t, harness)}</span>
            {/if}
          </div>

          <div class="choice-screen__row-side">
            {#if ticked}
              <input
                type="radio"
                name={defaultHeadingId}
                checked={defaultId === harness.harness_id}
                aria-labelledby={`${defaultHeadingId} ${titleId}`}
                onchange={() => makeDefault(harness.harness_id)}
                data-testid={`harness-default-${harness.harness_id}`}
              />
            {/if}
          </div>
        </li>
      {/each}
    </ul>

    <!-- The place stands before its line does, so the line's arrival is announced. -->
    <p
      class="choice-screen__note harness-list__moved"
      role="status"
      data-testid="harness-new-default"
    >
      {movedDefaultLine}
    </p>
    <p class="choice-screen__note" data-testid="harness-default-purpose">
      {$t('onboard.harness.choose.default_purpose')}
    </p>
  </div>

  {#if droppedEdits.length > 0}
    <p class="choice-screen__note" role="status" data-testid="harness-dropped">
      {$t('onboard.choice.edit_dropped', { rows: droppedEdits.join(', ') })}
    </p>
  {/if}
  {#if withdrawn.length > 0}
    <p class="choice-screen__note" role="status" data-testid="harness-withdrawn">
      {$t('onboard.choice.row_withdrawn', { rows: withdrawn.join(', ') })}
    </p>
  {/if}

  {#if onAdd}
    <details class="harness-advanced" data-testid="harness-advanced">
      <summary class="harness-advanced__summary">{$t('onboard.harness.choose.advanced')}</summary>
      <div class="harness-advanced__body">
        <Button variant="secondary" loading={busy} on:click={onAdd} data-testid="harness-add">
          {$t('onboard.link.add')}
        </Button>
      </div>
    </details>
  {/if}

  <WizardFooter class="choice-screen__actions">
    {#snippet back()}{@render wayBack?.()}{/snippet}
    {#if onLookAgain}
      <Button
        variant="secondary"
        loading={busy}
        on:click={onLookAgain}
        data-testid="harness-look-again"
      >
        {$t('onboard.harness.choose.look_again')}
      </Button>
    {/if}
    <Button
      variant="primary"
      disabled={notOffered !== undefined || chosen.length === 0}
      disabledReason={notOffered}
      loading={busy}
      on:click={() => onCheck(chosen, defaultId)}
      data-testid="harness-check"
    >
      {primaryLabel}
    </Button>
  </WizardFooter>
</section>

<style>
  .harness-list {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  /* The list's label and, at the end of the row, the heading of the column of round buttons. */
  .harness-list__head {
    display: flex;
    justify-content: space-between;
    gap: var(--space-3);
    padding-inline-end: var(--space-4);
  }

  /* The line that names a moved default takes no room until it says something. */
  .harness-list__moved:empty {
    margin: 0;
    min-block-size: 0;
  }

  /*
   * A row that cannot be chosen: its box, its sign and its name are greyed. Its reason keeps the
   * normal secondary colour, because it is the only explanation of the row.
   */
  .harness-row--off input[type='checkbox'],
  .harness-row--off .choice-screen__icon,
  .harness-row--off .choice-screen__monogram,
  .harness-row--off .choice-screen__row-title {
    opacity: 0.65;
  }

  .harness-row__reason {
    color: var(--color-text-secondary);
  }

  /* The act that opens the roles that keep a harness: a link in the line of its reason. */
  .harness-row__reassign {
    padding: 0;
    border: 0;
    background: none;
    font: inherit;
    color: inherit;
    text-decoration: underline;
    cursor: pointer;
  }

  .harness-row__reassign:disabled {
    cursor: default;
    opacity: 0.65;
  }

  .harness-advanced__summary {
    cursor: pointer;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .harness-advanced__body {
    margin-block-start: var(--space-3);
  }
</style>
