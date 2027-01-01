<script lang="ts">
  import { onMount, onDestroy, tick, untrack } from 'svelte';
  import { registerShortcut } from '../components/shortcuts';
  import { t, currentLocale, messagesStore, hasMessage } from '../i18n';
  import { formatTime } from '../display/format';
  import { displayUnit, hasUnitName } from '../display';
  import Button from '../components/Button.svelte';
  import RowMenu, { type RowMenuItem } from '../components/RowMenu.svelte';
  import Tabs, { type TabItem } from '../components/Tabs.svelte';
  import BlockPalette from '../components/BlockPalette.svelte';
  import WorkflowIcon from '../components/WorkflowIcon.svelte';
  import Icon from '../components/Icon.svelte';
  import OutlineTree, { type OutlineTreeRow } from '../components/OutlineTree.svelte';
  import FlowRail, { type FlowRailNode, type FlowRailPill } from '../components/FlowRail.svelte';
  import { unitIconId } from '../icons/workflowIcons';
  import {
    defaultFlowView,
    initialFlowView,
    readFlowView,
    writeFlowView,
    type FlowView,
  } from '../utils/storage';
  import WorkflowValidationResults from '../components/WorkflowValidationResults.svelte';
  import SegmentedControl, {
    type SegmentedControlOption,
  } from '../components/SegmentedControl.svelte';
  import Dialog from '../components/Dialog.svelte';
  import ConfirmDialog from '../components/ConfirmDialog.svelte';
  import Field from '../components/Field.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import SelectField, { type SelectOption } from '../components/SelectField.svelte';
  import TextField from '../components/TextField.svelte';
  import TextArea from '../components/TextArea.svelte';
  import RadioGroup from '../components/RadioGroup.svelte';
  import {
    apiClient,
    type BuildingBlock,
    type ProcessNode,
    type ProcessTree,
    type ProjectExplorer,
    type WorkflowCatalogue,
    type WorkflowFinding,
    type WorkflowStructure,
    type WorkflowUnit,
    type WorkflowValidationResult,
  } from '../api/client';
  import { runtimeStore, replaceDesignerProject, replaceDesignerRoute } from '../stores/runtime';
  import {
    designerLevelOfWireLevel,
    wireLevelOfDesignerLevel,
    type DesignerLevel,
  } from '../routes';
  import { actFailureReason, errorCodeOf, isClientError } from '../api/errors';
  import { diffLines, type DiffRow, type LineDiff } from '../utils/lineDiff';
  import { getNodeDisplayName, getNodeKindIcon, getNodeStateIcon } from '../utils/processNode';
  import { stripControlSequences } from '../utils/outputSafety';
  import { displayPruneReason } from '../display';
  import {
    caretAfterStamp,
    hasSignature,
    editFrontmatter,
    parseUnit,
    scalarText,
    touchFrontmatter,
    unitNameOf,
    withEditorLineEnds,
    type FrontmatterFields,
  } from '../utils/frontmatter';

  /** The key of the draft this device keeps between visits. */
  const DRAFT_KEY = 'pm_designer_draft';
  /** The key of the author this device remembers. */
  const AUTHOR_KEY = 'pm_designer_author';
  /** The largest unit text the intake reads from a chosen file. */
  const FILE_LIMIT_BYTES = 1_048_576;

  interface Props {
    /** The project the route was opened for, unless a restored draft names one. */
    projectId?: string | null;
    /** The unit the route names, or null to open the first installed unit. */
    unitId?: string | null;
    /** The level the route names, or null to open the unit's level in force. */
    level?: DesignerLevel | null;
  }

  let {
    projectId: routeProjectId = null,
    unitId: routeUnitId = null,
    level: routeLevel = null,
  }: Props = $props();

  interface Draft {
    text: string;
    unitName: string;
    unitKind: string;
    projectId: string | null;
    savedAt: string;
    openedLevel?: string | null;
    copied?: boolean;
  }

  /** The names of the enrolled projects by what a placing on this machine means for each. */
  interface PlaceReach {
    /** Those without a copy of their own, in which the machine's copy comes into force. */
    projects: string[];
    /** Those that keep their own copy. */
    kept: string[];
    /** Those whose units could not be read. */
    unread: string[];
  }

  type IntakeMode = 'installed' | 'upload' | 'paste' | 'template';
  type PlaceStage = 'idle' | 'target' | 'diff' | 'progress' | 'failed' | 'conflict' | 'done';

  let projectId = $state<string | null>(null);
  /** The project value bound to the project SelectField: the open one, or the choice just made. */
  let projectSelectValue = $derived(projectId ?? '');

  /** The project the open units were loaded for, to restore on a cancelled change. */
  let loadedProjectId = $state<string | null>(null);
  /** Whether the loaded scope has committed a read, so its units and editor are real. */
  let scopeCommitted = false;
  let projects = $state.raw<Array<{ project_id: string; display_name: string }>>([]);
  let units = $state.raw<WorkflowUnit[]>([]);
  let catalogue = $state.raw<WorkflowCatalogue | null>(null);
  let selectedBlock = $state.raw<BuildingBlock | null>(null);

  const intakeOptions = $derived<SegmentedControlOption[]>([
    { id: 'installed', label: $t('designer.input.installed') },
    { id: 'upload', label: $t('designer.input.upload') },
    { id: 'paste', label: $t('designer.input.paste') },
    { id: 'template', label: $t('designer.input.template') },
  ]);

  const projectOptions = $derived<SelectOption[]>([
    { value: '', label: $t('designer.scope.machine') },
    ...projects.map((project) => ({
      value: project.project_id,
      label: project.display_name,
    })),
  ]);

  let unitName = $state('');
  let unitKind = $state('subworkflow');

  function hasUnitIn(messages: Record<string, string>, id: string): boolean {
    const key = `unit.${id.trim().toLowerCase()}`;
    return Object.prototype.hasOwnProperty.call(messages, key) || hasUnitName(id);
  }
  let text = $state('');
  let digest = $state<string | null>(null);

  let result = $state.raw<WorkflowValidationResult | null>(null);
  /** The latest validation answer (explicit or quiet) whose findings mark the gutter and the flow. */
  let marksResult = $state.raw<WorkflowValidationResult | null>(null);
  let structure = $state.raw<WorkflowStructure | null>(null);
  /** The line from which the text does not parse, while the structure keeps its last parse. */
  let structureStaleLine = $state<number | null>(null);
  /** Whether the read of the structure failed, so the empty pane says that instead of waiting. */
  let structureUnread = $state(false);
  let outdated = $state(false);
  let isValidating = $state(false);
  /** The pending quiet-validation timer, restarted on every edit. */
  let validationTimer: ReturnType<typeof setTimeout> | null = null;
  /** The text of the last completed validation, so an unchanged text sends no request again. */
  let lastValidatedText: string | null = null;
  /** The last completed validation answer, restored when an edited text returns to that text. */
  let lastValidatedResult: WorkflowValidationResult | null = null;
  /** The project scope the last completed validation belonged to, so its cache is not reused elsewhere. */
  let lastValidatedProject: string | null = null;
  /** The project the shown result was validated against, so the band names that scope. */
  let resultProject = $state<string | null>(null);
  let isPlacing = $state(false);
  let notice = $state('');
  /** Whether the notice is a neutral status message rather than a danger alert. */
  let noticeNeutral = $state(false);
  let placeMessage = $state('');
  let previewOpen = $state(false);
  /** Whether the explorer answered, so "no project is enrolled" is known and never guessed. */
  let projectsKnown = $state(false);
  /** Whether the latest read of the projects failed, so the choice of the scope may be incomplete. */
  let projectsUnread = $state(false);
  /** The generation of the load that was started last, while it runs; an older one counts no more. */
  let runningLoad = $state<number | null>(null);
  /** Whether the units of a scope were read once. */
  let unitsRead = $state(false);
  /** Whether the first read still runs: nothing is known yet, so a skeleton stands in its place. */
  let isFirstRead = $derived(!unitsRead && runningLoad !== null);
  /** The project whose composed process the band shows while the unit is checked at machine scope. */
  let previewProject = $state<string | null>(null);
  /** The composed process of the chosen project, as the runtime composed it for that project. */
  let previewComposed = $state.raw<ProcessTree | null>(null);
  /** Whether the read of the chosen project's composed process failed. */
  let previewFailed = $state(false);
  /** The latest read of a project's composed process; an older answer is dropped. */
  let previewToken = 0;

  // Intake
  let intakeMode = $state<IntakeMode>('installed');
  let pasteText = $state('');
  let intakeError = $state('');
  /** The browser's own file control, kept out of sight: the app's button opens it. */
  let fileInput = $state<HTMLInputElement | null>(null);
  /** The name of the file chosen last, shown beside the button. */
  let chosenFileName = $state('');

  // Draft and leave guard
  let dirty = $state(false);
  let touched = $state(false);
  let signatureDropped = $state(false);
  let pendingAction = $state<(() => void) | null>(null);
  let savedAuthor = $state('');
  /** The name typed into the author prompt; it becomes the saved author only when remembered. */
  let authorDraft = $state('');

  /** The route project the designer has settled on, so the same route is not adopted twice. */
  let appliedRouteProjectId: string | null = null;
  let routeSeeded = false;
  /** The route unit and level the designer has settled on, so the same route is not adopted twice. */
  let appliedRouteUnitId: string | null = null;
  let appliedRouteLevel: DesignerLevel | null = null;
  /** The generation of the current project load; an older response never overwrites it. */
  let loadGeneration = 0;
  /** The generation of the current validation; a response from an older one is dropped. */
  let validationToken = 0;
  /** The editor instance: incremented whenever another copy or draft opens in the editor. */
  let editorSession = 0;
  /** The token of the latest route-owned project adoption, so a superseded load rolls nothing back. */
  let projectAdoptionToken = 0;
  /** The key of the route request that owns the leave prompt, or null for a local action's prompt. */
  let pendingRouteKey: string | null = null;
  /** Set when the view is destroyed, so no late answer reloads or writes the route. */
  let destroyed = false;
  /** The wire level of the text the editor currently holds. */
  let openedLevel = $state<string | null>(null);
  /** Whether the editor holds a new draft started from a compiled default copy. */
  let copiedDraft = $state(false);
  /** The unit row whose menu trigger holds the units list's single Tab stop. */
  let unitTabStop = $state<string | null>(null);

  // Editor and structure
  let textareaElement = $state<HTMLTextAreaElement | null>(null);
  let gutterElement = $state<HTMLDivElement | null>(null);
  let cursorLine = $state(1);
  let activeStateId = $state<string | null>(null);
  /** The view of the structure pane: the flow rail or its text equivalent, the outline. */
  let processView = $state<FlowView>('flow');
  /** Whether the operator chose the view during this visit, so a failed write keeps the choice. */
  let viewChosen = false;
  let isPhone = $state(false);
  let mediaQuery: MediaQueryList | null = null;

  /** The active tab of the left panel. */
  type PanelTab = 'units' | 'blocks' | 'about';
  let activePanel = $state<PanelTab>('units');
  /** The active tab of the phone layout. */
  type PhoneTab = 'input' | 'text' | 'flow' | 'about';
  let phoneTab = $state<PhoneTab>('text');

  /** The four tabs at phone width, read only. */
  const phoneTabs = $derived<TabItem[]>([
    {
      id: 'input',
      label: $t('designer.phone.tab.input'),
      tabId: 'designer-phone-tab-input',
      panelId: 'designer-phone-panel-input',
    },
    {
      id: 'text',
      label: $t('designer.pane.text'),
      tabId: 'designer-phone-tab-text',
      panelId: 'designer-phone-panel-text',
    },
    {
      id: 'flow',
      label: $t('designer.view.flow'),
      tabId: 'designer-phone-tab-flow',
      panelId: 'designer-phone-panel-flow',
    },
    {
      id: 'about',
      label: $t('designer.panel.about'),
      tabId: 'designer-phone-tab-about',
      panelId: 'designer-phone-panel-about',
    },
  ]);
  /** Whether the left panel is open as a drawer below the 64rem container breakpoint. */
  let drawerOpen = $state(false);
  let panelElement = $state<HTMLElement | null>(null);
  let panelOpenButton = $state<HTMLButtonElement | null>(null);

  /** The tabs of the left panel. */
  const panelTabs = $derived<TabItem[]>([
    {
      id: 'units',
      label: $t('designer.panel.units'),
      tabId: 'designer-tab-units',
      panelId: 'designer-panel-units',
    },
    {
      id: 'blocks',
      label: $t('designer.blocks.title'),
      tabId: 'designer-tab-blocks',
      panelId: 'designer-panel-blocks',
    },
    {
      id: 'about',
      label: $t('designer.panel.about'),
      tabId: 'designer-tab-about',
      panelId: 'designer-panel-about',
    },
  ]);

  /** The order of the known unit groups; a group the API adds later follows in first-seen order. */
  const UNIT_GROUP_ORDER = ['project_owned', 'axis_variant', 'recipe', 'compiled_only'] as const;

  /** The installed units grouped as the design names them; recipes always show their new act. */
  let unitGroups = $derived.by(() => {
    const groups: string[] = [...UNIT_GROUP_ORDER];
    for (const unit of units) {
      if (!groups.includes(unit.group)) groups.push(unit.group);
    }
    return groups
      .map((group) => ({
        group,
        units: units.filter((unit) => unit.group === group),
      }))
      .filter((entry) => entry.units.length > 0 || entry.group === 'recipe');
  });

  // Placing
  let placeStage = $state<PlaceStage>('idle');
  let placeTargetProject = $state<string | null>(null);
  /** The wire level the difference is against, or empty where the target has no such unit at all. */
  let placeAgainstLevel = $state('');
  let placeDiff = $state.raw<LineDiff | null>(null);
  /** The digest of the unit at the chosen level, which the placing replaces. */
  let placeDigest = $state<string | null>(null);
  /** Whether the target level holds a unit at the header's name, which the placing replaces. */
  let placeReplaces = $state(false);
  let conflictDiff = $state.raw<LineDiff | null>(null);
  let landingSteps = $state.raw<string[]>([]);
  let landingError = $state('');
  /** Whether the failure left the placement's outcome unknown, so no claim about the unit is made. */
  let placeOutcomeUnknown = $state(false);
  /** Which act failed while the dialogue was open: the comparison or the landing. */
  let placeFailure = $state<'compare' | 'landing' | ''>('landing');
  /** The installed-units heading, the fallback focus after the act that opened the removal is gone. */
  let unitsHeading = $state<HTMLElement | null>(null);
  /** Whether the comparison's own request runs, so its button shows it. */
  let isComparing = $state(false);
  /**
   * The place target's choices: this machine, then every enrolled project. A comparison in flight
   * disables each one, as the radios were disabled before (PLAN-259).
   */
  const placeTargetOptions = $derived([
    {
      value: '',
      label: $t('designer.place.machine'),
      description: $t('designer.place.machine_hint'),
      disabled: isComparing,
    },
    ...projects.map((project) => ({
      value: project.project_id,
      label: $t('designer.place.project', { project: project.display_name }),
      // The explorer does not say how a project lands, so the hint promises no commit; the result
      // names the steps that happened.
      description: $t('designer.place.project_hint', {
        path: placedPath(project.project_id),
      }),
      disabled: isComparing,
    })),
  ]);
  /** What is in force at the chosen target now: its level and revision, or no level at all. */
  let placeNow = $state<{
    target: string | null;
    level: string | null;
    revision: number | null;
  } | null>(null);
  /** The latest read of what is in force at a target; an older answer is dropped. */
  let placeNowToken = 0;
  /** The comparison the open dialogue belongs to; a dismissal retires the answer in flight. */
  let placeCompareToken = 0;
  /** Where a unit of this machine comes into force, or null while the projects are not read. */
  let placeReach = $state.raw<PlaceReach | null>(null);
  /** Whether the placed file stays uncommitted in the project's checkout. */
  let placedUncommitted = $state(false);
  /** The target the shown difference was computed for; the placing uses that one. */
  let placeComparedTarget = $state<string | null>(null);
  /** The file the placing writes, as it was asked for: the text can change behind the dialogue. */
  let placedFile = $state('');
  /** The unit and the scope a removal asks about, kept here so the confirmation can name them. */
  let pendingRemoval = $state<{ unit: WorkflowUnit; projectId: string | null } | null>(null);
  /** Whether the confirmed removal runs, which holds its dialog open. */
  let isRemoving = $state(false);
  /** Why the removal did not happen, shown in its confirmation. */
  let removalError = $state('');
  /** The findings of a refused removal, shown in its confirmation. */
  let removalFindings = $state<WorkflowFinding[]>([]);
  /** The copy that stands after a conflicting removal, with the changed lines against the copy asked about. */
  let removalConflict = $state<{ level: string; revision: number | null; digest: string } | null>(
    null,
  );
  let removalDiff = $state.raw<LineDiff | null>(null);
  /** The installed-units heading: the focus goes there once a removed row is gone. */

  /** The unit name the text's header gives; the placing uses it over the opened unit's name. */
  let placedName = $derived(unitNameOf(text) ?? unitName);

  const placeTitle = $derived.by(() => {
    if (placeStage === 'target') return $t('designer.place.question', { unit: placedName });
    if (placeStage === 'diff') {
      return $t('designer.confirm.title', {
        unit: placedName,
        target: placeTargetProject ? 'project' : 'machine',
        project: placeTargetProject ?? '',
      });
    }
    if (placeStage === 'progress') return $t('designer.place.progress', { unit: placedName });
    if (placeStage === 'done') {
      return $t('designer.place.placed_title', {
        target: placeComparedTarget ? 'project' : 'machine',
        project: placeComparedTarget ? displayNameFor(placeComparedTarget) : '',
      });
    }
    return $t('designer.place.action');
  });

  let projectLabel = $derived(projectId ?? '');
  let checkedAgainst = $derived(
    projectId
      ? $t('designer.checked_against', { project: displayNameFor(projectId) })
      : $t('designer.checked_against_machine'),
  );

  /** The text's lines, as the editor's gutter numbers them. */
  let lines = $derived(text.split('\n'));

  /** The frontmatter as the text currently has it. */
  let frontmatter = $derived<FrontmatterFields>(parseUnit(text).fields);
  let hasFrontmatter = $derived(parseUnit(text).hasFrontmatter);
  /** The kind the text's frontmatter gives; a text without one keeps the opened unit's kind. */
  let placedKind = $derived((hasFrontmatter && frontmatter.type) || unitKind);
  /** The 1-based line where the frontmatter opens and closes in the text (core's grammar: line 1). */
  let frontmatterRange = $derived.by<{ from: number; to: number } | null>(() => {
    const lines = text.split('\n');
    if (lines[0] !== '---') return null;
    const close = lines.findIndex((line, index) => index > 0 && line.trim() === '---');
    if (close < 0) return null;
    return { from: 1, to: close + 1 };
  });
  /** The 1-based line of each frontmatter field and entry/exit row. */
  let frontmatterFieldLines = $derived.by<Record<string, number>>(() => {
    const found: Record<string, number> = {};
    const lines = text.split('\n');
    if (lines[0] !== '---') return found;
    const close = lines.findIndex((line, index) => index > 0 && line.trim() === '---');
    if (close < 0) return found;
    const scalarKeys: Record<string, string> = {
      name: 'displayName',
      description: 'description',
      type: 'type',
      icon: 'icon',
      author: 'author',
      modification_date: 'modified',
      version: 'release',
      signature: 'signature',
    };
    let currentRow: string | null = null;
    for (let index = 1; index < close; index += 1) {
      const line = lines[index];
      const iface = /^(entry|exit):\s*(\S+)/.exec(line);
      if (iface) {
        const key = `${iface[1]}:${iface[2]}`;
        if (found[key] === undefined) found[key] = index + 1;
        currentRow = key;
        continue;
      }
      const scalar = /^([A-Za-z][A-Za-z0-9_-]*):/.exec(line);
      if (!scalar) continue;
      const field = scalarKeys[scalar[1]];
      if (field && found[field] === undefined) found[field] = index + 1;
      if (scalar[1] === 'entry_description' || scalar[1] === 'exit_description') {
        if (currentRow && found[`${currentRow}-description`] === undefined) {
          found[`${currentRow}-description`] = index + 1;
        }
      } else {
        currentRow = null;
      }
    }
    return found;
  });
  /** The selected unit's icon; an empty draft shows the neutral fallback until validation refuses it. */
  let currentIcon = $derived(frontmatter.icon || 'workflow.default');

  /** The unit the target level already has, where it has one. */
  let targetUnit = $derived<WorkflowUnit | null>(
    units.find((unit) => unit.name === unitName) ?? null,
  );
  let isCompiledOnly = $derived(targetUnit?.group === 'compiled_only');
  /** Whether the text on screen is a compiled default copy: read-only, never saved or removed. */
  let isCompiledLevel = $derived((openedLevel === 'default' && !copiedDraft) || isCompiledOnly);
  /** The units in the order the units tab draws them (group order, then each group's list). */
  let orderedUnits = $derived(unitGroups.flatMap((group) => group.units));
  /** The unit whose row menu trigger holds the units list's single Tab stop. */
  let activeUnitTab = $derived(
    unitTabStop && orderedUnits.some((unit) => unit.name === unitTabStop)
      ? unitTabStop
      : (orderedUnits[0]?.name ?? null),
  );
  /** Whether the editor, the frontmatter and the blocks may be edited. */
  let isReadOnly = $derived(isPhone || isCompiledLevel);
  /** The wire level the head names for the open unit. */
  let headLevel = $derived(openedLevel ?? targetUnit?.level_in_force ?? null);
  let isReplacing = $derived(Boolean(targetUnit && targetUnit.group !== 'compiled_only'));

  /** The line range of each state, from the runtime's structure and the text. */
  let stateRanges = $derived.by<Array<{ id: string; start: number; end: number }>>(() => {
    if (!structure) return [];
    const found: Array<{ id: string; start: number }> = [];
    for (const state of structure.states) {
      const index = lines.findIndex((line) => {
        const declaration = /^\s*state\s+(\S+)/.exec(line);
        return declaration?.[1] === state.id;
      });
      if (index >= 0) found.push({ id: state.id, start: index });
    }
    found.sort((left, right) => left.start - right.start);
    return found.map((entry, index) => ({
      id: entry.id,
      start: entry.start,
      end: (found[index + 1]?.start ?? lines.length) - 1,
    }));
  });

  /** The lines a validation finding marks in the gutter. */
  let findingLines = $derived.by<Record<number, string>>(() => {
    const marked: Record<number, string> = {};
    for (const finding of marksResult?.findings ?? []) {
      marked[finding.line] = finding.rule;
    }
    return marked;
  });

  /** The rule of a finding inside each state's lines: the whole range, not the first line only. */
  let stateFindings = $derived.by<Record<string, string>>(() => {
    // A state id may be any word, `constructor` included: a null-prototype map keeps an absent
    // finding absent instead of handing back an inherited value.
    const found = Object.create(null) as Record<string, string>;
    const findings = marksResult?.findings ?? [];
    for (const range of stateRanges) {
      const finding = findings.find(
        (entry) => entry.line - 1 >= range.start && entry.line - 1 <= range.end,
      );
      if (finding) found[range.id] = finding.rule;
    }
    return found;
  });

  /** The two views of the structure pane, as the Flow / Outline switch offers them. */
  let viewOptions = $derived<SegmentedControlOption[]>([
    { id: 'flow', label: $t('designer.view.flow') },
    { id: 'outline', label: $t('designer.view.outline') },
  ]);

  /** The flow nodes of the designer, in the runtime structure's order (which the runtime parses from the text). */
  let flowNodes = $derived.by<FlowRailNode[]>(() => {
    if (!structure) return [];
    return structure.states.map((state) => {
      const calls = state.calls.map((call) => ({ name: call, iconId: unitIconId(call) }));
      return {
        id: state.id,
        label: state.id,
        calls: calls.length > 0 ? calls : undefined,
        job: state.kind === 'job' ? { name: state.id, iconId: unitIconId(state.id) } : undefined,
        outcomes: state.outcomes.length > 0 ? state.outcomes : undefined,
        finding: stateFindings[state.id],
        testid: `rail-node-${state.id}`,
        selectTestid: `rail-select-${state.id}`,
      };
    });
  });

  /** The unit's entries as the pills above the rail. */
  let flowEntries = $derived.by<FlowRailPill[]>(() => {
    if (!structure) return [];
    return structure.entries.map((entry) => ({
      id: `entry:${entry}`,
      label: entry,
      iconId: 'flow-entry',
      accessibleName: $t('designer.flow.entry', { entry }),
      testid: `rail-entry-${entry}`,
    }));
  });

  /** The unit's exits as the pills below the rail. */
  let flowExits = $derived.by<FlowRailPill[]>(() => {
    if (!structure) return [];
    return structure.exits.map((exit) => ({
      id: `exit:${exit}`,
      label: exit,
      iconId: 'flow-exit',
      accessibleName: $t('designer.flow.exit', { exit }),
      testid: `rail-exit-${exit}`,
    }));
  });

  /** The composed process as the shared rail: every node planned. */
  /**
   * The composed process the band draws: the result's own where the unit was checked against a
   * project or no project can be chosen, else the one of the project chosen in the band.
   */
  let shownComposed = $derived<ProcessTree | null>(
    resultProject || !previewProject ? (result?.composed ?? null) : previewComposed,
  );
  /** The project the drawn process was composed for, named in its title. */
  let shownComposedProject = $derived(resultProject ?? previewProject);
  /** The choice of the project in the band, offered while several are enrolled and none is chosen in the head. */
  const previewProjectOptions = $derived<SelectOption[]>(
    projects.map((project) => ({ value: project.project_id, label: project.display_name })),
  );

  let composedNodes = $derived.by<FlowRailNode[]>(() => {
    const composed = shownComposed;
    if (!composed) return [];
    return composed.nodes
      .filter((node) => node.state !== 'not_in_plan')
      .map((node) => ({
        id: node.node_id,
        label: getNodeDisplayName(node, $t),
        iconId: getNodeKindIcon(node),
        status: {
          glyph: getNodeStateIcon('planned'),
          tone: 'neutral' as const,
          label: $t('plan.node.state.planned'),
          bar: 'neutral' as const,
        },
        testid: `preview-node-${node.node_id}`,
      }));
  });

  /** The nodes the composition left out, at any depth, with their prune reasons. */
  let composedLeftOut = $derived.by<ProcessNode[]>(() => {
    const composed = shownComposed;
    if (!composed) return [];
    const found: ProcessNode[] = [];
    const walk = (nodes: ProcessNode[]): void => {
      for (const node of nodes) {
        if (node.state === 'not_in_plan') {
          found.push(node);
          continue;
        }
        walk(node.sub_nodes ?? []);
      }
    };
    walk(composed.nodes);
    return found;
  });

  /** The unit's structure as the outline tree rows, the text equivalent of the flow. */
  let structureOutline = $derived.by<OutlineTreeRow[]>(() => {
    if (!structure) return [];
    const children: OutlineTreeRow[] = [];
    for (const entry of structure.entries) {
      children.push({
        id: `entry:${entry}`,
        label: entry,
        iconId: 'flow-entry',
        testid: `outline-entry-${entry}`,
      });
    }
    for (const state of structure.states) {
      const stateChildren: OutlineTreeRow[] = [];
      state.calls.forEach((call, index) => {
        stateChildren.push({
          id: `call:${state.id}:${call}:${index}`,
          label: call,
          iconId: unitIconId(call),
          link: true,
          testid:
            index === 0
              ? `outline-call-${state.id}-${call}`
              : `outline-call-${state.id}-${call}-${index}`,
        });
      });
      state.outcomes.forEach((outcome, index) => {
        stateChildren.push({
          id: `outcome:${state.id}:${index}`,
          label: outcome,
          testid: `outline-outcome-${state.id}-${index}`,
        });
      });
      const start = stateRangeStart(state.id);
      children.push({
        id: `state:${state.id}`,
        label: state.id,
        iconId: state.kind === 'job' ? unitIconId(state.id) : undefined,
        secondary: state.kind === 'job' ? $t('common.kind.side_job') : undefined,
        line: start,
        finding: stateFindings[state.id],
        testid: `outline-state-${state.id}`,
        children: stateChildren,
      });
    }
    for (const exit of structure.exits) {
      children.push({
        id: `exit:${exit}`,
        label: exit,
        iconId: 'flow-exit',
        testid: `outline-exit-${exit}`,
      });
    }
    return [
      {
        id: `unit:${unitName}`,
        label: structure.display_name || unitName,
        iconId: currentIcon,
        secondary: unitKind,
        testid: 'outline-unit',
        children,
      },
    ];
  });

  /** The author prompt is offered once per device, when the unit names no author yet. */
  let needsAuthor = $derived(
    !isCompiledOnly &&
      !isCompiledLevel &&
      !savedAuthor &&
      (frontmatter.author === '' || frontmatter.author === 'plan-marshall'),
  );

  // A navigation from one `/designer?...` to another keeps this component mounted: adopt the
  // route's project, unit and level together once the leave guard commits, through the same guard
  // as the selector. A plain `/designer` is machine scope, not "keep the previous project". The
  // project and its unit are one selection: the unit resolves against the new project's units,
  // never the previous scope's.
  $effect(() => {
    const nextProject = routeProjectId ?? null;
    const nextUnit = routeUnitId ?? null;
    const nextLevel = routeLevel ?? null;
    if (!routeSeeded) {
      // The first render is seeded by onMount, which also loads the units.
      appliedRouteProjectId = nextProject;
      appliedRouteUnitId = nextUnit;
      appliedRouteLevel = nextLevel;
      routeSeeded = true;
      return;
    }
    const projectChanged = nextProject !== appliedRouteProjectId;
    const unitChanged = nextUnit !== appliedRouteUnitId || nextLevel !== appliedRouteLevel;
    // Returning to the displayed project retires a pending adoption of another scope before the
    // returned unit or level is resolved, so it can only resolve against the displayed units.
    const returnedToAppliedProject =
      !projectChanged && untrack(() => (projectId ?? null) !== appliedRouteProjectId);
    if (returnedToAppliedProject) {
      untrack(() => {
        projectAdoptionToken += 1;
        loadGeneration += 1;
        projectId = appliedRouteProjectId;
      });
    }
    if (returnedToAppliedProject && untrack(() => !scopeCommitted)) {
      // The initial read for the displayed project never committed (it was superseded before it
      // settled): start a fresh read for the returned address instead of treating it as shown.
      untrack(() => {
        if (pendingRouteKey !== null) {
          pendingRouteKey = null;
          pendingAction = null;
        }
        void adoptProject(nextProject);
      });
      return;
    }
    if (!projectChanged && !unitChanged) {
      // History returning to the applied selection retires a route-owned prompt; a local action's
      // prompt stays.
      if (pendingRouteKey !== null) {
        pendingRouteKey = null;
        pendingAction = null;
      }
      return;
    }
    const key = `${nextProject ?? ''}\u0000${nextUnit ?? ''}\u0000${nextLevel ?? ''}`;
    // The guard reads the dirty state; reading it untracked keeps a discard from re-running the
    // route effect while the adopted project's read is still pending (which would adopt the unit
    // against the previous project's units).
    untrack(() =>
      guardRouteDraft(key, () => {
        if (projectChanged || !scopeCommitted) {
          // Where no units are read yet, the read that starts now opens the unit of the address.
          void adoptProject(nextProject);
        } else {
          adoptRouteUnit(nextUnit, nextLevel);
        }
      }),
    );
  });

  onMount(() => {
    // The route seeds the selection and its unit; a restored draft overrides it in loadAll.
    projectId = routeProjectId;
    appliedRouteProjectId = routeProjectId ?? null;
    appliedRouteUnitId = routeUnitId ?? null;
    appliedRouteLevel = routeLevel ?? null;
    routeSeeded = true;
    savedAuthor = readAuthor();
    if (typeof window !== 'undefined' && window.matchMedia) {
      mediaQuery = window.matchMedia('(max-width: 767px)');
      isPhone = mediaQuery.matches;
      mediaQuery.addEventListener('change', onMediaChange);
    }
    processView = initialFlowView(isPhone);
    const adoption = projectAdoptionToken;
    void loadAll().then((loaded) => {
      // A restored draft names its own project; the route follows what the editor shows, so a
      // reload does not land on the project the draft overrode. An address that was asked for
      // meanwhile is not written over: its adoption or its question about the draft owns it.
      if (
        loaded &&
        adoption === projectAdoptionToken &&
        loadedProjectId !== (routeProjectId ?? null)
      ) {
        appliedRouteProjectId = loadedProjectId;
        replaceDesignerRoute(loadedProjectId, appliedRouteUnitId, appliedRouteLevel, 'replace');
      }
    });
  });

  onDestroy(() => {
    mediaQuery?.removeEventListener('change', onMediaChange);
    cancelQuietValidation();
    // A read or placement that returns after the view closed owns no address, editor or draft.
    destroyed = true;
    editorSession += 1;
    loadGeneration += 1;
    projectAdoptionToken += 1;
    validationToken += 1;
  });

  function onMediaChange(event: MediaQueryListEvent): void {
    isPhone = event.matches;
    // The other width draws the band anew, closed: the composed process closes with it.
    closePreview();
    // With nothing stored and no choice made during this visit the width decides; a remembered
    // or an explicit choice wins over the default.
    if (!viewChosen && readFlowView() === null) {
      processView = defaultFlowView(event.matches);
    }
  }

  /**
   * Asks the browser to keep the page while a draft changed since it was placed.
   *
   * @param event the unload event
   */
  function onBeforeUnload(event: BeforeUnloadEvent): void {
    if (!dirty) return;
    event.preventDefault();
    event.returnValue = '';
  }

  function displayNameFor(id: string): string {
    const match = projects.find((project) => project.project_id === id);
    return match?.display_name ?? id;
  }

  /**
   * @param id a state's id
   * @returns the 1-based line the state starts on, or -1 where the text no longer has it
   */
  function stateRangeStart(id: string): number {
    const range = stateRanges.find((entry) => entry.id === id);
    return range ? range.start + 1 : -1;
  }

  // The app renders in the browser only (`ssr = false` in the root layout), so the storage helpers
  // below reach `window` without asking whether it exists.

  /** @returns the author this device remembers, or an empty string */
  function readAuthor(): string {
    try {
      return window.localStorage.getItem(AUTHOR_KEY) ?? '';
    } catch {
      return '';
    }
  }

  /** @returns the draft this device remembers, or null */
  function readDraft(): Draft | null {
    try {
      const raw = window.localStorage.getItem(DRAFT_KEY);
      if (!raw) return null;
      const draft = JSON.parse(raw) as Partial<Draft>;
      if (
        typeof draft.text !== 'string' ||
        typeof draft.unitName !== 'string' ||
        draft.text.trim().length === 0
      ) {
        return null;
      }
      return {
        text: draft.text,
        unitName: draft.unitName,
        unitKind: typeof draft.unitKind === 'string' ? draft.unitKind : 'subworkflow',
        projectId: typeof draft.projectId === 'string' ? draft.projectId : null,
        savedAt: typeof draft.savedAt === 'string' ? draft.savedAt : '',
        openedLevel:
          'openedLevel' in draft
            ? typeof draft.openedLevel === 'string'
              ? draft.openedLevel
              : null
            : undefined,
        copied: draft.copied === true,
      };
    } catch {
      return null;
    }
  }

  /** Keeps the draft in this browser, so a reload shows it again. */
  function saveDraft(): void {
    try {
      const draft: Draft = {
        text,
        unitName,
        unitKind,
        // Until a scope is read, the text stands in the project that was asked for.
        projectId: scopeCommitted ? loadedProjectId : (projectId ?? null),
        savedAt: new Date().toISOString(),
        openedLevel,
        copied: copiedDraft,
      };
      window.localStorage.setItem(DRAFT_KEY, JSON.stringify(draft));
    } catch {
      // Full or disabled storage: the draft lives in the screen only.
    }
  }

  /** Drops the draft once it was placed or discarded. */
  function clearDraft(): void {
    try {
      window.localStorage.removeItem(DRAFT_KEY);
    } catch {
      // Nothing to drop where storage is unavailable.
    }
  }

  /**
   * Reads the units, catalogue and projects of one scope and commits them only while that read
   * still owns the latest load generation and the requested project.
   *
   * @param requestedProject the scope the read is for
   * @param generation the load generation the read belongs to
   * @returns whether the data committed
   */
  async function fetchAllData(
    requestedProject: string | null,
    generation: number,
  ): Promise<boolean> {
    // The projects of the machine are read beside the units: a failed read of the units still
    // fills the choice of the project, so the operator can pick another or try again.
    const projectRead = apiClient.getProjectExplorer().catch(() => null);
    const [unitRead, catalogueRead] = await Promise.allSettled([
      apiClient.getWorkflows(requestedProject),
      apiClient.getWorkflowCatalogue(requestedProject),
    ]);
    const projectData = await projectRead;
    if (generation !== loadGeneration || requestedProject !== projectId) return false;
    takeProjects(projectData);
    if (unitRead.status === 'rejected') throw unitRead.reason;
    if (catalogueRead.status === 'rejected') throw catalogueRead.reason;
    units = Array.isArray(unitRead.value) ? unitRead.value : [];
    catalogue = catalogueRead.value;
    unitsRead = true;
    selectedBlock = null;
    return true;
  }

  /**
   * Takes the enrolled projects of a read; a failed one keeps those that are known.
   *
   * @param explorer the explorer's answer, or null where its read failed
   */
  function takeProjects(explorer: ProjectExplorer | null): void {
    projectsUnread = explorer === null;
    if (!explorer) return;
    projects = explorer.all_projects.map((project) => ({
      project_id: project.project_id,
      display_name: project.display_name,
    }));
    projectsKnown = true;
  }

  /** Refreshes the open scope's data without touching the editor's draft or selection. */
  async function fetchAll(): Promise<boolean> {
    const generation = ++loadGeneration;
    runningLoad = generation;
    try {
      return await fetchAllData(projectId, generation);
    } catch (err: unknown) {
      // A failed read that a newer one has replaced says nothing about what is shown.
      if (generation !== loadGeneration) return false;
      throw err;
    } finally {
      if (runningLoad === generation) runningLoad = null;
    }
  }

  /**
   * Loads the open scope, or the explicit scope a refresh is for.
   *
   * @param scopeOverride the scope to load instead of the live project, when a refresh is bound
   *   to the scope it was started for
   * @returns whether the latest load produced the displayed units; on failure the screen keeps
   *   the notice and the caller restores the scope whose units are still displayed
   */
  async function loadAll(scopeOverride?: string | null): Promise<boolean> {
    if (destroyed) return false;
    notice = '';
    noticeNeutral = false;
    const draft = readDraft();
    // A restored draft names the project it was written for; fetch that project's units so the
    // panel and the blocks match the text the operator sees. An explicit scope reload keeps the
    // scope it was asked for.
    if (scopeOverride === undefined && draft?.projectId) projectId = draft.projectId;
    const generation = ++loadGeneration;
    const requestedProject = scopeOverride === undefined ? projectId : scopeOverride;
    const editorSessionAtStart = editorSession;
    const textAtStart = text;
    const previousUnits = units;
    const previousCatalogue = catalogue;
    const previousSelectedBlock = selectedBlock;
    runningLoad = generation;
    try {
      const current = await fetchAllData(requestedProject, generation);
      if (!current) return false;
      if (editorSession !== editorSessionAtStart || text !== textAtStart) {
        // A text opened while the first scope was read belongs to that scope: its units stand
        // beside it, and nothing replaces the text.
        if (!scopeCommitted) {
          loadedProjectId = requestedProject;
          appliedRouteProjectId = requestedProject;
          scopeCommitted = true;
          return true;
        }
        // An edit arrived while another scope was loading: keep the edited draft and the scope it
        // belongs to, and let the caller roll the requested scope back. The enrolled projects
        // belong to no scope, so those just read stay.
        units = previousUnits;
        catalogue = previousCatalogue;
        selectedBlock = previousSelectedBlock;
        return false;
      }
      loadedProjectId = requestedProject;
      appliedRouteProjectId = requestedProject;
      scopeCommitted = true;

      if (draft) {
        invalidateValidation();
        editorSession += 1;
        unitName = draft.unitName;
        unitKind = draft.unitKind;
        text = withEditorLineEnds(draft.text);
        digest = null;
        result = null;
        resultProject = null;
        marksResult = null;
        structure = null;
        structureUnread = false;
        closePreview();
        structureStaleLine = null;
        lastValidatedText = null;
        lastValidatedResult = null;
        lastValidatedProject = null;
        dirty = true;
        touched = true;
        const existing = units.find((unit) => unit.name === unitName);
        openedLevel =
          draft.openedLevel !== undefined ? draft.openedLevel : (existing?.level_in_force ?? null);
        // Drafts saved before the level was recorded cannot tell a compiled view from an editable
        // copy; restore a default-level legacy draft as an editable copy instead of stranding it
        // read-only while leaving the installed default itself unwritable.
        copiedDraft =
          draft.copied === true ||
          (draft.openedLevel === undefined &&
            openedLevel === 'default' &&
            existing?.group !== 'compiled_only');
        appliedRouteUnitId = unitName || null;
        appliedRouteLevel =
          copiedDraft || !openedLevel ? null : designerLevelOfWireLevel(openedLevel);
        replaceDesignerRoute(requestedProject, appliedRouteUnitId, appliedRouteLevel, 'replace');
        notice = $t('designer.draft.restored', { time: formatDraftTime(draft.savedAt) });
        noticeNeutral = true;
        readStructure();
        return true;
      }
      const requested = routeUnitId
        ? (units.find((unit) => unit.name === routeUnitId) ?? null)
        : null;
      if (requested) {
        openUnit(requested, routeLevel ? wireLevelOfDesignerLevel(routeLevel) : null);
      } else if (units.length > 0) {
        openUnit(units[0]);
      } else {
        clearForEmptyScope();
      }
      return true;
    } catch {
      if (generation !== loadGeneration || requestedProject !== projectId) return false;
      notice = $t('designer.draft.restored_loading_failed');
      noticeNeutral = false;
      return false;
    } finally {
      if (runningLoad === generation) runningLoad = null;
    }
  }

  /** Clears the previous editor when the loaded scope has no workflow units. */
  function clearForEmptyScope(): void {
    retireComparison();
    invalidateValidation();
    editorSession += 1;
    chosenFileName = '';
    unitName = '';
    unitKind = 'subworkflow';
    text = '';
    digest = null;
    result = null;
    resultProject = null;
    marksResult = null;
    structure = null;
    structureUnread = false;
    closePreview();
    structureStaleLine = null;
    lastValidatedText = null;
    lastValidatedResult = null;
    lastValidatedProject = null;
    outdated = false;
    placeMessage = '';
    placeStage = 'idle';
    touched = false;
    dirty = false;
    signatureDropped = false;
    copiedDraft = false;
    openedLevel = null;
    appliedRouteUnitId = null;
    appliedRouteLevel = null;
    clearDraft();
    replaceDesignerRoute(loadedProjectId, null, null, 'replace');
  }

  /** @param iso the saved time @returns the moment to the minute, in the interface language */
  function formatDraftTime(iso: string): string {
    return formatTime(iso, 'short', $currentLocale);
  }

  /**
   * Opens an installed unit in the editor, at its level in force unless the route names a level.
   *
   * @param unit the unit to open
   * @param requestedLevel the wire level the address named, or `null` for the level in force
   * @param intent whether the address write pushes (a called unit) or replaces
   */
  function openUnit(
    unit: WorkflowUnit,
    requestedLevel: string | null = null,
    intent: 'replace' | 'push' = 'replace',
  ): void {
    // Another unit or scope replaces the text the open dialogue was for: its comparison is retired
    // with the dialogue, so no answer in flight can reopen it against the new unit.
    retireComparison();
    invalidateValidation();
    editorSession += 1;
    const level =
      (requestedLevel ? unit.levels.find((entry) => entry.level === requestedLevel) : undefined) ??
      unit.levels.find((entry) => entry.level === unit.level_in_force) ??
      unit.levels[0];
    openedLevel = level?.level ?? unit.level_in_force ?? null;
    copiedDraft = false;
    chosenFileName = '';
    unitName = unit.name;
    unitKind = unit.frontmatter?.type || 'subworkflow';
    text = withEditorLineEnds(level?.text ?? '');
    digest = level?.digest ?? null;
    result = null;
    resultProject = null;
    marksResult = null;
    structure = null;
    structureUnread = false;
    closePreview();
    structureStaleLine = null;
    lastValidatedText = null;
    lastValidatedResult = null;
    lastValidatedProject = null;
    outdated = false;
    placeMessage = '';
    placeStage = 'idle';
    placeReplaces = false;
    touched = false;
    dirty = false;
    signatureDropped = false;
    clearDraft();
    appliedRouteUnitId = unit.name;
    appliedRouteLevel = openedLevel ? designerLevelOfWireLevel(openedLevel) : null;
    replaceDesignerRoute(projectId, unit.name, appliedRouteLevel, intent);
    closeDrawerAfterAct();
    readStructure();
  }

  /**
   * Starts an editable draft from a unit's compiled default copy, placing nothing until validated.
   *
   * @param unit the unit whose compiled default is copied
   */
  function startFromCopy(unit: WorkflowUnit): void {
    if (isPhone) return;
    const defaultLevel = unit.levels.find((entry) => entry.level === 'default');
    if (!defaultLevel) return;
    retireComparison();
    invalidateValidation();
    editorSession += 1;
    openedLevel = 'default';
    copiedDraft = true;
    chosenFileName = '';
    unitName = unit.name;
    unitKind = unit.frontmatter?.type || 'subworkflow';
    text = withEditorLineEnds(defaultLevel.text);
    digest = null;
    result = null;
    resultProject = null;
    marksResult = null;
    structure = null;
    structureUnread = false;
    closePreview();
    structureStaleLine = null;
    lastValidatedText = null;
    lastValidatedResult = null;
    lastValidatedProject = null;
    outdated = false;
    placeMessage = '';
    placeStage = 'idle';
    placeReplaces = false;
    touched = false;
    dirty = true;
    signatureDropped = false;
    clearDraft();
    saveDraft();
    appliedRouteUnitId = unit.name;
    appliedRouteLevel = null;
    replaceDesignerRoute(projectId, unit.name, null, 'replace');
    closeDrawerAfterAct();
    readStructure();
  }

  /**
   * Retires a pending project adoption so its late answer neither commits a scope nor rolls the
   * route back over a newer request or prompt. The first read is no adoption: until it commits
   * there is no scope to go back to, so it goes on.
   */
  function retirePendingAdoption(): void {
    projectAdoptionToken += 1;
    if (!scopeCommitted) return;
    loadGeneration += 1;
    if ((projectId ?? null) !== loadedProjectId) {
      projectId = loadedProjectId;
    }
  }

  /**
   * Runs a pending change after the operator chose to discard the draft, or asks first.
   *
   * @param action the change to run
   */
  function guardDraft(action: () => void): void {
    pendingRouteKey = null;
    if (!dirty && !storedDraftWaiting()) {
      action();
      return;
    }
    retirePendingAdoption();
    pendingAction = action;
  }

  /**
   * @returns whether a stored draft waits for the first read that would restore it: replacing it
   *   with a text pasted or chosen now must ask first, as any other replacement of a draft does
   */
  function storedDraftWaiting(): boolean {
    return !scopeCommitted && readDraft() !== null;
  }

  /**
   * Guards a route-owned change; the key lets a history return to the applied route retire its
   * prompt without cancelling a prompt a local action opened.
   *
   * @param key the route selection the prompt belongs to
   * @param action the change to run once the draft is discarded
   */
  function guardRouteDraft(key: string, action: () => void): void {
    if (!dirty) {
      pendingRouteKey = null;
      action();
      return;
    }
    retirePendingAdoption();
    pendingAction = action;
    pendingRouteKey = key;
  }

  /** Keeps the draft and stays on the project, unit and level whose text is loaded, route put back. */
  function stayInDesigner(): void {
    pendingAction = null;
    pendingRouteKey = null;
    projectAdoptionToken += 1;
    // Until the first read commits its scope, the text stands in the project that is being read.
    if (scopeCommitted) projectId = loadedProjectId;
    // The declined choice stands in the select while the project never changed.
    projectSelectValue = projectId ?? '';
    appliedRouteProjectId = projectId;
    replaceDesignerRoute(projectId, appliedRouteUnitId, appliedRouteLevel, 'replace');
  }

  /** Discards the draft and runs the change that was waiting for the answer. */
  function discardDraft(): void {
    dirty = false;
    clearDraft();
    const action = pendingAction;
    pendingAction = null;
    pendingRouteKey = null;
    action?.();
  }

  /**
   * Opens a project scope and keeps the address bar on it without adding a history entry.
   *
   * The units load first, so a restored draft's project wins over the requested one and the URL
   * names the scope the designer actually shows. A failed load puts the project, the selector,
   * and the route back on the scope that is still on screen; until the units of a scope were read
   * there is none to go back to, and the page stands on the scope that was asked for last. Both
   * the route effect and the local selector adopt through here.
   *
   * @param next the project to open, or `null` for machine scope
   */
  async function adoptProject(next: string | null): Promise<void> {
    const token = ++projectAdoptionToken;
    const committed = scopeCommitted;
    const previousProjectId = loadedProjectId;
    projectId = next;
    if (await loadAll()) {
      if (token !== projectAdoptionToken) return;
      replaceDesignerProject(loadedProjectId);
      return;
    }
    if (token !== projectAdoptionToken) return;
    if (committed) {
      projectId = previousProjectId;
      loadedProjectId = previousProjectId;
    } else if (text === '') {
      // Nothing stands in the editor: the address keeps the unit it asks for, so a reload opens it.
      appliedRouteUnitId = routeUnitId ?? null;
      appliedRouteLevel = routeLevel ?? null;
    }
    appliedRouteProjectId = projectId;
    replaceDesignerRoute(projectId, appliedRouteUnitId, appliedRouteLevel, 'replace');
  }

  /**
   * Stamps the frontmatter on the first change of the text, by whatever act: the day, the release
   * and the remembered author are set, and a signature that no longer covers the text is dropped.
   */
  function stampFirstChange(): void {
    if (touched) return;
    touched = true;
    const parsed = parseUnit(text);
    if (!parsed.hasFrontmatter) return;
    const signed = hasSignature(text);
    text = touchFrontmatter(
      text,
      new Date().toISOString().slice(0, 10),
      catalogue?.runtime_version ?? parsed.fields.release,
    );
    if (savedAuthor) {
      text = editFrontmatter(text, (fields) => {
        if (!fields.author || fields.author === 'plan-marshall') {
          fields.author = savedAuthor;
        }
      });
    }
    if (signed) signatureDropped = true;
  }

  /**
   * Puts the selection back after the client changed the text itself: writing the textarea's value
   * moves its caret, so it is set once the value is written.
   *
   * @param start where the selection starts
   * @param end where it ends
   */
  function restoreSelection(start: number, end: number): void {
    const scrolledTo = textareaElement?.scrollTop ?? 0;
    void tick().then(() => {
      if (!textareaElement) return;
      textareaElement.setSelectionRange(start, end);
      textareaElement.scrollTop = scrolledTo;
      updateCursorFromTextarea();
    });
  }

  /** Takes a change typed into the text; the caret stays where it was typed. */
  function onTextEdited(): void {
    const typed = text;
    const start = textareaElement?.selectionStart ?? typed.length;
    const end = textareaElement?.selectionEnd ?? start;
    stampFirstChange();
    if (text !== typed) {
      restoreSelection(caretAfterStamp(typed, text, start), caretAfterStamp(typed, text, end));
    }
    afterEdit();
  }

  /** Marks the result out of date, the draft changed, and keeps the draft. */
  function afterEdit(): void {
    invalidateValidation();
    marksResult = null;
    outdated = result !== null;
    placeMessage = '';
    placeDiff = null;
    placeDigest = null;
    placeReplaces = false;
    dirty = true;
    saveDraft();
    updateCursorFromTextarea();
    scheduleQuietValidation();
  }

  /**
   * Adopts the unit and level the route changed to (a call opened one step down, or Back).
   *
   * @param unitId the unit name the route names, or `null`
   * @param level the route level, or `null` for the unit's level in force
   */
  function adoptRouteUnit(unitId: string | null, level: DesignerLevel | null): void {
    const requestedLevel = level ? wireLevelOfDesignerLevel(level) : null;
    if (unitId) {
      const unit = units.find((entry) => entry.name === unitId);
      if (unit) {
        openUnit(unit, requestedLevel);
        return;
      }
    }
    if (units.length > 0) openUnit(units[0], requestedLevel);
  }

  /**
   * Inserts a building block's template at the cursor; the palette is offered only where the text
   * is editable.
   *
   * @param block the block the operator chose
   */
  function insertBlock(block: BuildingBlock): void {
    if (textareaElement) {
      const start = textareaElement.selectionStart ?? text.length;
      const end = textareaElement.selectionEnd ?? start;
      const insertion = block.template;
      const inserted = `${text.slice(0, start)}${insertion}${text.slice(end)}`;
      text = inserted;
      stampFirstChange();
      const caret = caretAfterStamp(inserted, text, start + insertion.length);
      restoreSelection(caret, caret);
    } else {
      text = `${text}${block.template}`;
      stampFirstChange();
    }
    afterEdit();
  }

  /**
   * Applies an edit of the frontmatter panel to the text.
   *
   * @param edit the change to the fields
   * @param create whether the panel is adding a frontmatter
   */
  function applyFrontmatterEdit(edit: (fields: FrontmatterFields) => void): void {
    // The operator's own edit is applied after the stamp, so a first edit of the date, the release
    // or the author stands.
    stampFirstChange();
    text = editFrontmatter(text, edit, true);
    afterEdit();
  }

  /** @param key a scalar field @param value its new value */
  function setField(key: keyof FrontmatterFields, value: string): void {
    applyFrontmatterEdit((fields) => {
      if (key === 'displayName') fields.displayName = value;
      else if (key === 'description') fields.description = value;
      else if (key === 'type') fields.type = value;
      else if (key === 'icon') fields.icon = value;
      else if (key === 'author') fields.author = value;
      else if (key === 'modified') fields.modified = value;
      else if (key === 'release') fields.release = value;
    });
  }

  /** @param kind entries or exits @param raw the ids the operator typed */
  function setInterface(kind: 'entries' | 'exits', raw: string): void {
    const ids = raw
      .split(/[,\s]+/)
      .map((id) => id.trim())
      .filter((id) => id.length > 0);
    applyFrontmatterEdit((fields) => {
      const existing = kind === 'entries' ? fields.entries : fields.exits;
      // The description follows its row: typing on a row's id keeps the text that row had.
      const next = ids.map((id, index) => ({
        id,
        description: existing[index]?.description,
      }));
      if (kind === 'entries') fields.entries = next;
      else fields.exits = next;
    });
  }

  /**
   * Writes one interface row's description into the text.
   *
   * @param kind entries or exits
   * @param id the entry's or exit's id
   * @param index the row's position, so duplicate ids edit their own row
   * @param description its description line
   */
  function setInterfaceDescription(
    kind: 'entries' | 'exits',
    id: string,
    index: number,
    description: string,
  ): void {
    applyFrontmatterEdit((fields) => {
      const list = kind === 'entries' ? fields.entries : fields.exits;
      const item = list[index];
      if (!item || item.id !== id) return;
      item.description = description;
    });
  }

  /** Adds the frontmatter the unit has none of yet. */
  function addFrontmatter(): void {
    if (isReadOnly) return;
    applyFrontmatterEdit((fields) => {
      if (!fields.displayName) fields.displayName = unitName;
      if (!fields.type) fields.type = unitKind;
      if (!fields.author) fields.author = savedAuthor;
      if (!fields.modified) fields.modified = new Date().toISOString().slice(0, 10);
      if (!fields.release) fields.release = catalogue?.runtime_version ?? '';
    });
  }

  /** Remembers the author once on this device and writes it into the unit. */
  function rememberAuthor(): void {
    const name = authorDraft.trim();
    if (!name) return;
    savedAuthor = name;
    try {
      window.localStorage.setItem(AUTHOR_KEY, name);
    } catch {
      // The name applies to this visit where the browser cannot remember it.
    }
    setField('author', name);
  }

  /**
   * Opens the text the operator chose in the intake.
   *
   * @param content the unit's text
   */
  function openIntakeText(content: string): void {
    intakeError = '';
    if (content.includes('\uFFFD')) {
      intakeError = $t('designer.input.not_text');
      return;
    }
    const name = unitNameOf(content);
    if (!name) {
      intakeError = $t('designer.input.no_header');
      return;
    }
    invalidateValidation();
    retireComparison();
    editorSession += 1;
    chosenFileName = '';
    placeMessage = '';
    placeStage = 'idle';
    unitName = name;
    unitKind = parseUnit(withEditorLineEnds(content)).fields.type || 'subworkflow';
    text = withEditorLineEnds(content);
    digest = null;
    result = null;
    resultProject = null;
    marksResult = null;
    structure = null;
    structureUnread = false;
    closePreview();
    structureStaleLine = null;
    lastValidatedText = null;
    lastValidatedResult = null;
    lastValidatedProject = null;
    placeReplaces = false;
    outdated = false;
    touched = false;
    dirty = !isPhone;
    signatureDropped = false;
    notice = '';
    noticeNeutral = false;
    openedLevel = null;
    copiedDraft = false;
    // The address that is written here comes back as the route: it is applied already.
    appliedRouteProjectId = projectId ?? null;
    appliedRouteUnitId = name;
    appliedRouteLevel = null;
    replaceDesignerRoute(projectId, name, null, 'replace');
    if (!isPhone) saveDraft();
    readStructure();
  }

  /** @param event the chosen file */
  async function handleFile(event: Event): Promise<void> {
    const input = event.currentTarget as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    intakeError = '';
    if (file.size > FILE_LIMIT_BYTES) {
      intakeError = $t('designer.input.file_too_large', {
        limit: $t('designer.input.limit'),
      });
      input.value = '';
      return;
    }
    try {
      const content = await file.text();
      if (destroyed) return;
      // The name stands beside the button only once the file is taken: a declined question about
      // the draft and a refused text leave the name of no file that was not opened.
      guardDraft(() => {
        openIntakeText(content);
        if (!intakeError) chosenFileName = file.name;
      });
    } catch {
      if (!destroyed) intakeError = $t('designer.input.read_failed');
    } finally {
      input.value = '';
    }
  }

  /** Opens a pasted text in the editor. */
  function openPastedText(): void {
    if (pasteText.trim().length === 0) return;
    guardDraft(() => openIntakeText(pasteText));
  }

  /** Starts a draft from an empty unit template, in core's frontmatter grammar. */
  function startFromTemplate(): void {
    const name = 'new-unit';
    const release = catalogue?.runtime_version ?? '';
    const modified = new Date().toISOString().slice(0, 10);
    const template = [
      '---',
      `name: ${name}`,
      'description: A new unit.',
      'type: subworkflow',
      'icon: workflow.default',
      `modification_date: ${modified}`,
      `version: ${scalarText(release || '0.1.0')}`,
      `author: ${scalarText(savedAuthor || 'plan-marshall')}`,
      '---',
      `workflow ${name} version 1 format 1`,
      'state start',
      '  done -> done',
      '',
    ].join('\n');
    guardDraft(() => openIntakeText(template));
  }

  /** Starts a draft from an empty recipe template, at the top of the recipes group. */
  function startNewRecipe(): void {
    if (isPhone) return;
    const name = 'new-recipe';
    const release = catalogue?.runtime_version ?? '';
    const modified = new Date().toISOString().slice(0, 10);
    const template = [
      '---',
      `name: ${name}`,
      'description: A new recipe.',
      'type: recipe',
      'icon: recipe.default',
      `modification_date: ${modified}`,
      `version: ${scalarText(release || '0.1.0')}`,
      `author: ${scalarText(savedAuthor || 'plan-marshall')}`,
      '---',
      `workflow ${name} version 1 format 1`,
      'state start',
      '  done -> done',
      '',
    ].join('\n');
    guardDraft(() => {
      openIntakeText(template);
      // The recipe opens a text as a unit row's Open does: the drawer closes, and the cursor
      // stands in the text that was just made.
      drawerOpen = false;
      void tick().then(() => textareaElement?.focus());
    });
  }

  /**
   * Opens a unit on a press on its row: its copy at the level in force, a compiled-only one to
   * read.
   *
   * @param unit the unit of the row
   */
  function openFromRow(unit: WorkflowUnit): void {
    guardDraft(() => openUnit(unit, unit.group === 'compiled_only' ? 'default' : null));
  }

  /** Reads the cursor's line and selects its state in the structure. */
  function updateCursorFromTextarea(): void {
    if (!textareaElement) return;
    const position = textareaElement.selectionStart ?? 0;
    cursorLine = text.slice(0, position).split('\n').length;
    activeStateId =
      stateRanges.find((range) => cursorLine - 1 >= range.start && cursorLine - 1 <= range.end)
        ?.id ?? null;
  }

  /**
   * Moves the text cursor to a line without taking the focus out of the flow.
   *
   * @param line the 1-based line
   */
  function moveCursorToLine(line: number): void {
    const bounded = Math.max(1, Math.min(line, lines.length));
    cursorLine = bounded;
    activeStateId =
      stateRanges.find((range) => bounded - 1 >= range.start && bounded - 1 <= range.end)?.id ??
      null;
    if (!textareaElement) return;
    applyCursorToTextarea(bounded);
  }

  /**
   * Applies the current cursor line to the textarea's selection and vertical scroll.
   *
   * @param line the 1-based line
   */
  function applyCursorToTextarea(line: number): void {
    if (!textareaElement) return;
    const bounded = Math.max(1, Math.min(line, lines.length));
    const offset = lines.slice(0, bounded - 1).join('\n').length + (bounded > 1 ? 1 : 0);
    textareaElement.setSelectionRange(offset, offset);
    const lineHeight = editorLineHeight();
    textareaElement.scrollTop = Math.max(0, (bounded - 3) * lineHeight);
    if (gutterElement) gutterElement.scrollTop = textareaElement.scrollTop;
  }

  /**
   * Switches the phone tab; opening Text applies the line the header already shows, without
   * taking the focus from where the choice was made.
   *
   * @param id the chosen phone tab
   */
  function selectPhoneTab(id: string): void {
    phoneTab = id as PhoneTab;
    if (phoneTab === 'text') {
      void tick().then(() => applyCursorToTextarea(cursorLine));
    }
  }

  /**
   * @returns the editor's line height, read from the one custom property the gutter, the text
   *   and the scroll share
   */
  function editorLineHeight(): number {
    if (!textareaElement) return 20;
    const raw = getComputedStyle(textareaElement).getPropertyValue('--designer-line-height').trim();
    const parsed = Number.parseFloat(raw);
    return Number.isFinite(parsed) ? parsed : 20;
  }

  /**
   * Moves the text to a line and puts the focus there (a finding's jump).
   *
   * @param line the 1-based line
   */
  function selectLine(line: number): void {
    moveCursorToLine(line);
    textareaElement?.focus();
  }

  /**
   * Jumps to a validation finding's line; on the phone the Text tab opens first so the source
   * line is mounted, then the line is selected and focused.
   *
   * @param line the 1-based line
   */
  function selectLineFromBand(line: number): void {
    if (!isPhone) {
      selectLine(line);
      return;
    }
    phoneTab = 'text';
    void tick().then(() => selectLine(line));
  }

  /**
   * Selects a state from the flow and moves the text cursor to its first line; the focus stays
   * where the choice was made.
   *
   * @param id the state's id
   */
  function selectState(id: string): void {
    const range = stateRanges.find((entry) => entry.id === id);
    if (range) moveCursorToLine(range.start + 1);
    activeStateId = id;
  }

  /**
   * Chooses a row of the outline: a state moves the text cursor to its first line and the focus
   * stays in the outline.
   *
   * @param row the row chosen
   */
  function selectOutlineRow(row: OutlineTreeRow): void {
    if (row.id.startsWith('state:')) {
      selectState(row.id.slice('state:'.length));
    }
  }

  /**
   * Chooses a node of the flow rail: the text cursor moves to the state's first line and the
   * focus stays in the rail.
   *
   * @param node the node chosen
   */
  function selectRailNode(node: FlowRailNode): void {
    selectState(node.id);
  }

  /**
   * Switches the structure pane's view and remembers the choice in this browser.
   *
   * @param view the chosen view
   */
  function setProcessView(view: FlowView): void {
    viewChosen = true;
    processView = view;
    writeFlowView(view);
  }

  /**
   * Toggles the Flow / Outline switch and keeps the focus in the host when the view replaced the
   * focused node.
   *
   * @param event the key press
   * @param host the element the switch was pressed in
   */
  function toggleProcessViewWithKey(event: KeyboardEvent, host: HTMLElement | null): void {
    event.preventDefault();
    setProcessView(processView === 'flow' ? 'outline' : 'flow');
    void tick().then(() => {
      if (host && !host.contains(document.activeElement)) {
        host.querySelector<HTMLElement>('[role="radio"][aria-checked="true"]')?.focus();
      }
    });
  }

  /**
   * Registers the Flow / Outline switch (`Alt+O`) through the shared shortcut registry (lens
   * scope; Alt-only never fires in text fields).
   */
  onMount(() =>
    registerShortcut({
      id: 'designer.toggle_flow_outline',
      scope: 'lens',
      keys: 'Alt+O',
      labelKey: 'shortcuts.action.toggle_flow_outline',
      handler: (event) => {
        const host =
          event.target instanceof Element
            ? event.target.closest<HTMLElement>(
                '[data-testid="designer-flow"], [data-testid="designer-panel"]',
              )
            : null;
        toggleProcessViewWithKey(event, host ?? panelElement);
      },
    }),
  );

  /**
   * The left panel's keys: `Escape` closes the open drawer (element widget key, stays here).
   *
   * @param event the key press inside the panel
   */
  function onPanelKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape' && drawerOpen) {
      event.preventDefault();
      event.stopPropagation();
      drawerOpen = false;
      // Escape closes the drawer, so the focus returns to the control that opened it.
      const opener = panelOpenButton;
      void tick().then(() => {
        if (opener?.isConnected) opener.focus();
      });
    }
  }

  /**
   * Binds the panel's keys on the panel element.
   *
   * @param node the panel element
   * @returns the cleanup
   */
  function attachPanelKeydown(node: HTMLElement): () => void {
    const listener = (event: KeyboardEvent) => onPanelKeydown(event);
    node.addEventListener('keydown', listener);
    return () => node.removeEventListener('keydown', listener);
  }

  /**
   * Closes the open drawer when the focus leaves it.
   *
   * @param event the focusout event
   */
  function onPanelFocusOut(event: FocusEvent): void {
    if (!drawerOpen) return;
    const next = event.relatedTarget as Node | null;
    if (!next) return;
    if (panelElement?.contains(next)) return;
    if (panelOpenButton?.contains(next)) return;
    drawerOpen = false;
  }

  /**
   * Closes the open drawer on a click outside it.
   *
   * @param event the window click
   */
  function onDrawerWindowClick(event: MouseEvent): void {
    if (!drawerOpen) return;
    const target = event.target as Node | null;
    if (!target) return;
    if (panelElement?.contains(target)) return;
    if (panelOpenButton?.contains(target)) return;
    drawerOpen = false;
  }

  /**
   * @param line the 1-based line of the field in the text, if any
   * @returns the rule of a finding on that line
   */
  function frontmatterFinding(line: number | undefined): string | undefined {
    if (!line) return undefined;
    return findingLines[line];
  }

  /** Opens the left panel as a drawer below the 64rem workspace breakpoint. */
  function openDrawer(): void {
    drawerOpen = true;
    void tick().then(() => {
      const selectedTab = panelElement?.querySelector<HTMLElement>(
        '[role="tab"][aria-selected="true"]',
      );
      // The phone's drawer has no tabs: the focus goes to the heading of its list.
      (selectedTab ?? unitsHeading)?.focus();
    });
  }

  /** Closes the open drawer after a unit act and gives the focus back to its opener. */
  function closeDrawerAfterAct(): void {
    if (!drawerOpen) return;
    drawerOpen = false;
    void tick().then(() => {
      if (panelOpenButton?.isConnected) panelOpenButton.focus();
    });
  }

  /**
   * Opens the unit a call names in the designer, at its level in force, one step down.
   *
   * @param name the called unit's name
   */
  function openCalledUnit(name: string): void {
    const unit = units.find((entry) => entry.name === name);
    if (unit) guardDraft(() => openUnit(unit, null, 'push'));
  }

  /**
   * @param name the unit's name
   * @returns the unit row's menu trigger, when it is drawn
   */
  function unitTrigger(name: string): HTMLElement | null {
    if (!panelElement) return null;
    return (
      Array.from(panelElement.querySelectorAll<HTMLElement>('[data-unit-menu]')).find(
        (element) => element.dataset.unitMenu === name,
      ) ?? null
    );
  }

  /**
   * Moves the units list's single Tab stop with the arrow keys, Home and End.
   *
   * @param event the key press inside the units list
   */
  function onUnitsKeydown(event: KeyboardEvent): void {
    if (event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return;
    const target = event.target as HTMLElement | null;
    if (target?.closest('[role="menu"]')) return;
    const trigger = target?.closest<HTMLElement>('[data-unit-menu]');
    if (!trigger || orderedUnits.length === 0) return;
    if (!['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(event.key)) return;
    event.preventDefault();
    const current = orderedUnits.findIndex((unit) => unit.name === trigger.dataset.unitMenu);
    let next = Math.max(0, current);
    if (event.key === 'ArrowDown') next = Math.min(next + 1, orderedUnits.length - 1);
    else if (event.key === 'ArrowUp') next = Math.max(next - 1, 0);
    else if (event.key === 'Home') next = 0;
    else if (event.key === 'End') next = orderedUnits.length - 1;
    const nextUnit = orderedUnits[next];
    if (!nextUnit) return;
    unitTabStop = nextUnit.name;
    void tick().then(() => unitTrigger(nextUnit.name)?.focus());
  }

  /**
   * The acts of one installed unit's row menu.
   *
   * @param unit the unit of the row
   * @returns the menu items: Open, Start from a copy, Read or Remove…
   */
  function unitMenuItems(unit: WorkflowUnit): RowMenuItem[] {
    if (unit.group === 'compiled_only') {
      return [
        {
          id: `unit-read-${unit.name}`,
          label: $t('designer.installed.read'),
          onclick: () => guardDraft(() => openUnit(unit, 'default')),
        },
      ];
    }
    const items: RowMenuItem[] = [
      {
        id: `unit-open-${unit.name}`,
        label: $t('designer.flow.open'),
        onclick: () => guardDraft(() => openUnit(unit)),
      },
    ];
    // The phone view is read-only, so starting a draft there would only create a draft it cannot
    // edit or place; a compiled copy stays copyable on wider screens.
    if (!isPhone && unit.levels.some((entry) => entry.level === 'default')) {
      items.push({
        id: `unit-copy-${unit.name}`,
        label: $t('designer.installed.copy'),
        onclick: () => guardDraft(() => startFromCopy(unit)),
      });
    }
    // A removal stands only where the scope has a copy of its own: a compiled default, or a copy
    // of another level, is no removal of this scope's list.
    const scopeLevel = projectId ? 'project' : 'machine';
    if (
      !isPhone &&
      !(unit.name === unitName && isCompiledLevel) &&
      unit.levels.some((entry) => entry.level === scopeLevel)
    ) {
      items.push({
        id: `unit-remove-${unit.name}`,
        label: $t('designer.remove.action'),
        onclick: () => askToRemove(unit),
      });
    }
    return items;
  }

  /** Keeps the gutter aligned with the text as it scrolls. */
  function syncGutterScroll(): void {
    if (textareaElement && gutterElement) {
      gutterElement.scrollTop = textareaElement.scrollTop;
    }
  }

  /** Cancels a pending quiet-validation timer. */
  function cancelQuietValidation(): void {
    if (validationTimer !== null) {
      clearTimeout(validationTimer);
      validationTimer = null;
    }
  }

  /** Schedules the quiet validation one second after the last edit. */
  function scheduleQuietValidation(): void {
    cancelQuietValidation();
    validationTimer = setTimeout(() => {
      validationTimer = null;
      void runValidation('quiet');
    }, 1000);
  }

  /**
   * @param validated a validation answer
   * @returns the line from which the text does not parse, or null when the parse passed
   */
  function parseFailureLine(validated: WorkflowValidationResult): number | null {
    const parseStage = validated.stages?.find((stage) => stage.name === 'parse');
    const parseFailed = parseStage
      ? parseStage.status === 'failed'
      : validated.findings.some((finding) => finding.stage === 'parse');
    if (!parseFailed) return null;
    const finding =
      validated.findings.find((entry) => entry.stage === 'parse') ?? validated.findings[0];
    return finding?.line ?? 1;
  }

  /**
   * Asks the runtime for the structure of the text that was just opened, so the pane draws the unit
   * without a first edit or a press on Validate. It is a quiet validation: it announces nothing and
   * unlocks no placing.
   */
  function readStructure(): void {
    if (destroyed || text.trim().length === 0) return;
    void runValidation('quiet');
  }

  /** Hides the composed process and forgets the project it was read for. */
  function closePreview(): void {
    previewOpen = false;
    previewToken += 1;
    previewComposed = null;
    previewFailed = false;
  }

  /** Shows or hides the composed process in the band. */
  function togglePreview(): void {
    if (previewOpen) {
      closePreview();
      return;
    }
    previewOpen = true;
    if (!resultProject) {
      void readPreview(previewProject ?? projects[0]?.project_id ?? null);
    }
  }

  /**
   * Reads the process a plan of one project would run with this unit: at machine scope the result
   * composes against every project, and the band shows one of them by the operator's choice.
   *
   * @param project the project to compose for
   */
  async function readPreview(project: string | null): Promise<void> {
    const token = ++previewToken;
    previewProject = project;
    previewComposed = null;
    previewFailed = false;
    if (!project) return;
    const submittedText = text;
    try {
      const composedResult = await apiClient.validateWorkflow({
        text: submittedText,
        unit_name: placedName,
        unit_kind: placedKind,
        project,
      });
      if (token !== previewToken || text !== submittedText) return;
      previewComposed = composedResult.composed ?? null;
      previewFailed = previewComposed === null;
    } catch {
      if (token !== previewToken) return;
      previewFailed = true;
    }
  }

  /** Retires a running validation so its late answer can never become the current result. */
  function invalidateValidation(): void {
    cancelQuietValidation();
    validationToken += 1;
    isValidating = false;
  }

  /** The explicit Validate: announces its result through the band and unlocks placing. */
  async function validate(): Promise<void> {
    await runValidation('explicit');
  }

  /**
   * Sends the text to the validate request. The explicit mode announces and becomes the result
   * that enables placing; the quiet mode only refreshes the structure and the line marks.
   *
   * @param mode whether the operator pressed Validate or the quiet timer fired
   */
  async function runValidation(mode: 'explicit' | 'quiet'): Promise<void> {
    if (mode === 'explicit') cancelQuietValidation();
    else if (text === lastValidatedText && projectId === lastValidatedProject) {
      if (lastValidatedResult) {
        marksResult = lastValidatedResult;
        structure = lastValidatedResult.structure ?? structure;
        structureStaleLine = parseFailureLine(lastValidatedResult);
      }
      return;
    }
    const token = ++validationToken;
    const submittedText = text;
    const submittedUnitName = placedName;
    const submittedOpenedUnit = unitName;
    const submittedUnitKind = placedKind;
    const submittedProjectId = projectId;
    const submittedDigest = placedName === unitName ? digest : null;
    const submittedOpenedLevel = openedLevel;
    const submittedCopied = copiedDraft;
    if (mode === 'explicit') {
      isValidating = true;
      notice = '';
      noticeNeutral = false;
    }
    try {
      const validated = await apiClient.validateWorkflow({
        text: submittedText,
        unit_name: submittedUnitName,
        unit_kind: submittedUnitKind,
        project: submittedProjectId,
        digest: submittedDigest,
      });
      const stillCurrent =
        token === validationToken &&
        text === submittedText &&
        unitName === submittedOpenedUnit &&
        projectId === submittedProjectId &&
        openedLevel === submittedOpenedLevel &&
        copiedDraft === submittedCopied;
      if (!stillCurrent) return;
      lastValidatedText = submittedText;
      lastValidatedResult = validated;
      lastValidatedProject = submittedProjectId;
      structure = validated.structure ?? structure;
      structureUnread = false;
      marksResult = validated;
      structureStaleLine = parseFailureLine(validated);
      if (mode === 'explicit') {
        closePreview();
        result = validated;
        resultProject = submittedProjectId;
        outdated = false;
      }
    } catch {
      const stillCurrent =
        token === validationToken &&
        text === submittedText &&
        unitName === submittedOpenedUnit &&
        projectId === submittedProjectId &&
        openedLevel === submittedOpenedLevel &&
        copiedDraft === submittedCopied;
      if (stillCurrent && structure === null) structureUnread = true;
      if (stillCurrent && mode === 'explicit') {
        notice = $t('designer.validate.failed');
        noticeNeutral = false;
      }
    } finally {
      if (mode === 'explicit' && token === validationToken) isValidating = false;
    }
  }

  /** Opens the placement's target choice; _Place…_ is enabled only for a valid, current result. */
  function openPlace(): void {
    placeTargetProject = projectId;
    placeComparedTarget = null;
    placeStage = 'target';
    landingError = '';
    landingSteps = [];
    placeDigest = null;
    placeReplaces = false;
    void readPlaceNow(placeTargetProject);
  }

  /**
   * Chooses the target of the placing and reads what is in force there now.
   *
   * @param value the chosen radio's value: a project id, or empty for this machine
   */
  function choosePlaceTarget(value: string): void {
    placeTargetProject = value === '' ? null : value;
    void readPlaceNow(placeTargetProject);
  }

  /**
   * Reads which copy of the unit is in force at a target now, for the line under the choice.
   *
   * @param target the project, or null for this machine
   */
  async function readPlaceNow(target: string | null): Promise<void> {
    const token = ++placeNowToken;
    placeNow = null;
    try {
      const targetUnits = await placementUnits(target);
      if (token !== placeNowToken) return;
      const existing = targetUnits.find((unit) => unit.name === placedName);
      const inForce = existing?.levels.find((entry) => entry.level === existing.level_in_force);
      placeNow = {
        target,
        level: existing ? existing.level_in_force : null,
        revision: inForce?.revision ?? null,
      };
    } catch {
      // The comparison reads the same units and says why it failed; the line is left out.
      if (token === placeNowToken) placeNow = null;
    }
  }

  /**
   * @param target the project the units are read for, or null for this machine's scope
   * @returns the units of that scope as they are now, also for the open one: the list on screen was
   *   read earlier, and another device or a landing may have changed the unit since
   */
  function placementUnits(target: string | null): Promise<WorkflowUnit[]> {
    return apiClient.getWorkflows(target);
  }

  /**
   * Reads in which enrolled projects this machine's copy of a unit comes into force: in every one
   * without a copy of its own. Nothing is said before every project answered.
   *
   * @param unit the name the unit is placed under
   * @param token the comparison the answer belongs to; a later one drops it
   */
  async function readPlaceReach(unit: string, token: number): Promise<void> {
    const reach: PlaceReach = { projects: [], kept: [], unread: [] };
    const asked = projects;
    const reads = await Promise.allSettled(
      asked.map((project) => apiClient.getWorkflows(project.project_id)),
    );
    if (token !== placeCompareToken) return;
    reads.forEach((read, index) => {
      const name = asked[index].display_name;
      if (read.status === 'rejected') {
        reach.unread.push(name);
        return;
      }
      const ownCopy = read.value
        .find((entry) => entry.name === unit)
        ?.levels.some((entry) => entry.level === 'project');
      (ownCopy ? reach.kept : reach.projects).push(name);
    });
    placeReach = reach;
  }

  /** The levels a unit is in force from, the first that has it: the design's own order. */
  const LEVEL_ORDER = ['project', 'machine', 'default'] as const;

  /**
   * Reads the unit's text at the chosen level, falling back to the level in force there.
   *
   * A project that has no copy of its own has the machine's copy, or the compiled default, in
   * force; the comparison is against that text, and the label names the level it used.
   *
   * @param targetUnits the units of the chosen scope
   * @param target the project the comparison is for, or null for this machine
   * @returns the baseline text and the level it came from
   */
  function baselineOf(
    targetUnits: WorkflowUnit[],
    target: string | null,
  ): {
    text: string;
    level: string;
    digest: string | null;
    replaces: boolean;
  } {
    const existing = targetUnits.find((unit) => unit.name === placedName);
    const wanted = target ? 'project' : 'machine';
    // No unit of that name at the target: nothing to compare with, so no level is named.
    if (!existing) return { text: '', level: '', digest: null, replaces: false };
    const exact = existing.levels.find((entry) => entry.level === wanted);
    if (exact) return { text: exact.text, level: wanted, digest: exact.digest, replaces: true };
    // The target level has no copy: the comparison falls back to the level in force there, but
    // the placing creates a copy and replaces nothing.
    const inForce =
      existing.levels.find((entry) => entry.level === existing.level_in_force) ??
      existing.levels[0];
    return {
      text: inForce?.text ?? '',
      level: inForce?.level ?? wanted,
      digest: null,
      replaces: false,
    };
  }

  /**
   * Compares the draft with the text at the chosen level and shows the difference.
   *
   * The comparison awaits the chosen scope's units. The person can dismiss the dialogue while that
   * runs, so the stage it sets is guarded by the dialogue still being open: an answer that arrives
   * after Escape never reopens the dialogue it belonged to. It also pins the target it was asked
   * for: the difference and the digest belong to that target, so a later change of the choice
   * cannot place the draft into another one behind a difference computed for the first.
   */
  async function compareForPlacement(): Promise<void> {
    if (isComparing) return;
    // Every comparison carries the dialogue it belongs to: a dismissal bumps the token, so an
    // answer that arrives afterwards is dropped instead of reopening a dialogue nobody sees.
    const token = ++placeCompareToken;
    const target = placeTargetProject;
    const submittedText = text;
    const submittedName = placedName;
    const validationAtStart = validationToken;
    isComparing = true;
    landingError = '';
    placeDiff = null;
    placeReach = null;
    placeOutcomeUnknown = false;
    try {
      const validated = await apiClient.validateWorkflow({
        text: submittedText,
        unit_name: submittedName,
        unit_kind: placedKind,
        project: target,
      });
      if (
        token !== placeCompareToken ||
        text !== submittedText ||
        validationToken !== validationAtStart
      ) {
        return;
      }
      if (!validated.valid) {
        // A finding returns to the editor with its marks; only a valid unit reaches the confirmation.
        lastValidatedText = submittedText;
        lastValidatedResult = validated;
        lastValidatedProject = target;
        result = validated;
        resultProject = target;
        marksResult = validated;
        outdated = false;
        structure = validated.structure ?? structure;
        structureStaleLine = parseFailureLine(validated);
        placeStage = 'idle';
        placeDiff = null;
        placeDigest = null;
        placeReplaces = false;
        return;
      }
      const targetUnits = await placementUnits(target);
      if (token !== placeCompareToken || text !== submittedText) return;
      const baseline = baselineOf(targetUnits, target);
      placeAgainstLevel = baseline.level;
      placeComparedTarget = target;
      placeDigest = baseline.digest;
      placeReplaces = baseline.replaces;
      placeDiff = diffLines(baseline.text, text);
    } catch (err: unknown) {
      if (
        token !== placeCompareToken ||
        text !== submittedText ||
        validationToken !== validationAtStart
      ) {
        return;
      }
      placeFailure = 'compare';
      landingError = actFailureReason(err, $t('system.action.failed'));
      placeStage = 'failed';
      return;
    } finally {
      if (token === placeCompareToken) {
        isComparing = false;
      }
    }
    if (token !== placeCompareToken) return;
    conflictDiff = null;
    placeStage = 'diff';
    if (target === null && projects.length > 0) void readPlaceReach(submittedName, token);
  }

  /** Retries the step that failed: the comparison when no difference was shown, else placing. */
  function retryPlacement(): void {
    if (placeDiff) {
      void place();
    } else {
      // The comparison runs again: its stale sentence goes first, so the operator does not read the
      // old failure as the answer to the retry that is still running.
      placeFailure = '';
      landingError = '';
      void compareForPlacement();
    }
  }

  /**
   * @param target the project the unit is placed in, or null for this machine
   * @returns the file a placing writes there: a recipe's lies beside the recipes, every other
   *   unit's with the project's configuration or the machine's workflows
   */
  function placedPath(target: string | null): string {
    const file = `${placedName}.pmwf`;
    if (placedKind === 'recipe') return target ? `.marshall/recipes/${file}` : `recipes/${file}`;
    return target ? `.marshall/config/${file}` : `workflows/${file}`;
  }

  /**
   * Places the unit under the header's name at the chosen level; the dialogue opens only for a
   * valid, current result.
   */
  async function place(): Promise<void> {
    // The text can still be edited behind the open dialogue: only a valid, current result is placed,
    // the same predicate the header's _Place…_ button applies.
    if (!result?.valid || outdated) {
      placeStage = 'idle';
      notice = $t('designer.validate.outdated');
      noticeNeutral = false;
      return;
    }
    const submittedTarget = placeComparedTarget;
    placedFile = placedPath(submittedTarget);
    const submittedUnitName = placedName;
    const submittedUnitKind = placedKind;
    const submittedText = text;
    const submittedDigest = placeDigest;
    const submittedAuthor = savedAuthor || $runtimeStore.deviceLabel || null;
    const session = editorSession;
    const routeAtStart = currentRouteKey();
    isPlacing = true;
    landingError = '';
    placeOutcomeUnknown = false;
    placeFailure = 'landing';
    landingSteps = [];
    placeStage = 'progress';
    try {
      const placed = await apiClient.placeWorkflowUnit(submittedTarget, submittedUnitName, {
        text: submittedText,
        unit_name: submittedUnitName,
        unit_kind: submittedUnitKind,
        author: submittedAuthor,
        digest: submittedDigest,
      });
      // A placement belongs to the editor session and text that were submitted: a navigation or an
      // edit while it ran keeps the successor's text, draft and dirty state untouched.
      if (session !== editorSession) {
        placeStage = 'idle';
        landingSteps = [];
        landingError = '';
        conflictDiff = null;
        return;
      }
      if (placed.status === 'failed') {
        // The runtime answered, and its answer is a landing that ended before the unit was in force.
        landingError = placed.reason || $t('system.action.failed');
        placeStage = 'failed';
        return;
      }
      landingSteps = placed.steps ?? [];
      placedUncommitted = submittedTarget !== null && placed.status === 'written';
      // The result names the unit's display name, author, and modification date from what was
      // placed: the placed text's frontmatter, where the runtime's answer names no author.
      const placedFields = parseUnit(submittedText).fields;
      placeMessage = $t('designer.place.result', {
        target: submittedTarget ? 'project' : 'machine',
        project: submittedTarget ? displayNameFor(submittedTarget) : '',
        name: placedFields.displayName || submittedUnitName,
        author: placed.author ?? placedFields.author,
        date: placedFields.modified,
        digest: placed.digest ?? '',
      });
      placeStage = 'done';
      // A browser Back pressed while the placing ran moved the address: the placing reports its
      // result in the dialog and leaves the address where the operator went, never at its target.
      const routeMoved = routeAtStart !== currentRouteKey();
      // Where the target is another scope than the open one, the designer follows to it only
      // with that scope's units: a head naming the project above the machine's list would let
      // Remove… ask for the wrong scope. Without them the draft stays the old scope's draft.
      const otherScope = (submittedTarget ?? null) !== (projectId ?? null);
      const followed =
        !otherScope || (!routeMoved && (await followPlacedScope(submittedTarget, submittedText)));
      if (destroyed) return;
      // A follow that applied did so for this text and this session, in the same turn.
      if (!routeMoved && followed && text === submittedText && session === editorSession) {
        dirty = false;
        touched = false;
        clearDraft();
        digest = placed.digest ?? submittedDigest ?? digest;
        // The text on screen is now the copy at the target: the head names that level, so "the
        // project's copy" is said of the project it was placed in.
        openedLevel = submittedTarget ? 'project' : 'machine';
        copiedDraft = false;
        unitName = submittedUnitName;
        appliedRouteUnitId = submittedUnitName;
        appliedRouteLevel = designerLevelOfWireLevel(openedLevel);
        replaceDesignerRoute(projectId, appliedRouteUnitId, appliedRouteLevel, 'replace');
      }
      if (!otherScope && (!scopeCommitted || projectId === loadedProjectId)) {
        try {
          // Refresh the installed units of the scope still on screen, without superseding a
          // scope adoption that may now be pending. Where its first read had failed, this is it.
          if ((await fetchAll()) && !scopeCommitted) {
            loadedProjectId = projectId;
            scopeCommitted = true;
          }
        } catch {
          // The placement already landed; a failed refresh leaves the placed text on screen. Where
          // it took the place of the first read, no units are known, and that is said.
          if (!unitsRead) {
            notice = $t('designer.draft.restored_loading_failed');
            noticeNeutral = false;
          }
        }
      }
    } catch (err: unknown) {
      if (session !== editorSession) {
        placeStage = 'idle';
        landingSteps = [];
        landingError = '';
        conflictDiff = null;
        return;
      }
      // The refusal `conflict` opens the card; every other failure reads its sentence.
      if (errorCodeOf(err) === 'conflict') {
        await showConflict(session, submittedTarget);
      } else {
        placeStage = 'failed';
        placeOutcomeUnknown =
          isClientError(err) && (err.code === 'timeout' || err.code === 'network_offline');
        landingError = actFailureReason(err, $t('system.action.failed'));
      }
    } finally {
      isPlacing = false;
    }
  }

  /**
   * Shows the unit as it now is against the draft, after a placing conflicted. Where it cannot be
   * read no difference is claimed: the failed comparison is said, and the retry compares again.
   *
   * @param session the editor session that submitted the placing
   * @param target the target that refused it
   */
  async function showConflict(session: number, target: string | null): Promise<void> {
    let targetUnits: WorkflowUnit[] | null = null;
    let reason = '';
    try {
      targetUnits = await placementUnits(target);
    } catch (err: unknown) {
      reason = actFailureReason(err, $t('system.action.failed'));
    }
    if (session !== editorSession) {
      placeStage = 'idle';
      return;
    }
    if (!targetUnits) {
      placeDiff = null;
      placeDigest = null;
      placeFailure = 'compare';
      landingError = reason;
      placeStage = 'failed';
      return;
    }
    conflictDiff = diffLines(baselineOf(targetUnits, target).text, text);
    placeStage = 'conflict';
  }

  /** @returns the address the designer currently shows, as the route props and the applied selection name it */
  function currentRouteKey(): string {
    return [
      appliedRouteProjectId ?? '',
      appliedRouteUnitId ?? '',
      appliedRouteLevel ?? '',
      routeProjectId ?? '',
      routeUnitId ?? '',
      routeLevel ?? '',
    ].join('\u0000');
  }

  /** Retires a comparison still in flight: its answer belongs to a dialogue nobody is looking at. */
  function retireComparison(): void {
    placeCompareToken += 1;
    isComparing = false;
  }

  /** Closes the placement dialogue and returns to the editor. */
  function closePlace(): void {
    if (isPlacing) return;
    retireComparison();
    placeStage = 'idle';
    landingError = '';
    landingSteps = [];
    conflictDiff = null;
    placeDigest = null;
  }

  /**
   * Asks whether to remove a unit; the confirmation names the level that takes over. The scope is
   * stored with the unit: a later change of the designer's project cannot move the removal, and the
   * sentence, to another project's unit of the same name.
   *
   * @param unit the unit the list offers to remove
   */
  function askToRemove(unit: WorkflowUnit): void {
    notice = '';
    noticeNeutral = false;
    removalError = '';
    removalFindings = [];
    removalConflict = null;
    removalDiff = null;
    pendingRemoval = { unit, projectId };
  }

  /**
   * @returns the sentence the removal confirmation says about what stays in force: the level the
   *          next one below takes over from, or that no copy remains
   */
  function levelAfterRemoval(): string {
    const asked = pendingRemoval;
    if (!asked) return '';
    const unit = asked.unit;
    // In force is the first level that has the unit, the project's copy first: the removal takes
    // one level away, so every level above it is unchanged and the next one below takes over.
    const removed = asked.projectId ? 'project' : 'machine';
    const lower = LEVEL_ORDER.slice(LEVEL_ORDER.indexOf(removed) + 1);
    const next = lower.find((level) => unit.levels.some((entry) => entry.level === level));
    if (next) return $t('designer.remove.then', { level: $t(`designer.level.${next}`) });
    return $t('designer.remove.none', {
      scope: asked.projectId ? 'project' : 'machine',
      project: asked.projectId ? displayNameFor(asked.projectId) : '',
    });
  }

  /**
   * @param err a refused removal
   * @returns the refusal's body members, where the answer carried a record
   */
  function refusalBodyOf(err: unknown): {
    current?: WorkflowUnit;
    findings?: WorkflowFinding[];
  } {
    const body = (err as { body?: unknown } | null | undefined)?.body;
    if (body === null || typeof body !== 'object') return {};
    return body as { current?: WorkflowUnit; findings?: WorkflowFinding[] };
  }

  /** Removes the unit the confirmation named, once the operator confirmed it. */
  async function confirmRemoval(): Promise<void> {
    const asked = pendingRemoval;
    if (!asked || isRemoving) return;
    const adoptionAtStart = projectAdoptionToken;
    const scopeLevel = asked.projectId ? 'project' : 'machine';
    const digest = asked.unit.levels.find((entry) => entry.level === scopeLevel)?.digest ?? null;
    isRemoving = true;
    removalError = '';
    removalFindings = [];
    removalConflict = null;
    removalDiff = null;
    try {
      const removed = await apiClient.removeWorkflowUnit(asked.projectId, asked.unit.name, digest);
      if (removed.status === 'failed') {
        // The runtime answered, and the copy stays as it was: its reason stands in the dialog.
        removalError = removed.reason || $t('designer.remove.failed');
        return;
      }
      if (destroyed) return;
      const activeBeforeClose =
        document.activeElement instanceof HTMLElement ? document.activeElement : null;
      const operatorAct =
        activeBeforeClose !== null &&
        activeBeforeClose.isConnected &&
        !activeBeforeClose.closest('[role="dialog"]');
      // The refresh belongs to the scope the removal was confirmed in: a project switch started
      // meanwhile owns the next load, so this removal neither starts a second one nor supersedes
      // that adoption's rollback.
      const sameScope =
        scopeCommitted &&
        projectId === asked.projectId &&
        loadedProjectId === asked.projectId &&
        projectAdoptionToken === adoptionAtStart;
      if (sameScope) {
        await refreshAfterRemoval(asked.unit);
        if (destroyed) return;
      }
      // A deletion says that it happened, as a placing does.
      notice = $t('designer.remove.done', {
        level: asked.projectId ? 'project' : 'machine',
        unit: asked.unit.name,
      });
      noticeNeutral = true;
      pendingRemoval = null;
      await tick();
      // The act that opened the confirmation went with the removed row; the heading outlives the
      // list, so the focus goes there instead of the page body. A control the operator chose while
      // the removal ran keeps the focus.
      if (operatorAct && activeBeforeClose?.isConnected) {
        activeBeforeClose.focus();
      } else {
        unitsHeading?.focus();
      }
    } catch (err: unknown) {
      if (destroyed) return;
      const body = refusalBodyOf(err);
      if (errorCodeOf(err) === 'conflict') {
        const current = body.current ?? null;
        const before = asked.unit.levels.find((entry) => entry.level === scopeLevel)?.text ?? '';
        const standing = current?.levels.find((entry) => entry.level === scopeLevel) ?? null;
        removalConflict = {
          level: scopeLevel,
          revision: standing?.revision ?? null,
          digest: standing?.digest ?? '',
        };
        removalDiff = diffLines(before, standing?.text ?? before);
        removalError = $t('designer.remove.conflict', {
          level: $t(`designer.level.${scopeLevel}`),
        });
        // A retry of the dialog sends the digest of the copy that now stands, and nothing of the
        // list, editor or draft has changed.
        if (current) pendingRemoval = { unit: current, projectId: asked.projectId };
        return;
      }
      if (isClientError(err) && (err.code === 'timeout' || err.code === 'network_offline')) {
        removalError = $t('designer.remove.unknown');
        return;
      }
      removalFindings = body.findings ?? [];
      removalError = actFailureReason(err, $t('designer.remove.failed'));
    } finally {
      isRemoving = false;
    }
  }

  /**
   * Moves the designer to the scope a unit was placed in, once that scope's units are read: the
   * list, the blocks, the head and the address change together, or not at all. Whether the move
   * still applies is decided after the read: an edit, another unit, a load or a scope change that
   * happened meanwhile keeps everything as it is. The read itself retires nothing, so a follow
   * that does not apply leaves the loads and adoptions of the scope that stays valid.
   *
   * @param target the project the unit was placed in, `null` for this machine
   * @param placedText the text that was placed
   * @returns whether the designer now stands in that scope
   */
  async function followPlacedScope(target: string | null, placedText: string): Promise<boolean> {
    if (text !== placedText) return false;
    const generation = loadGeneration;
    const adoption = projectAdoptionToken;
    const session = editorSession;
    let unitList: WorkflowUnit[];
    let catalogueData: typeof catalogue;
    let projectData: ProjectExplorer | null;
    try {
      [unitList, catalogueData, projectData] = await Promise.all([
        apiClient.getWorkflows(target),
        apiClient.getWorkflowCatalogue(target),
        apiClient.getProjectExplorer().catch(() => null),
      ]);
    } catch {
      return false;
    }
    if (
      destroyed ||
      generation !== loadGeneration ||
      adoption !== projectAdoptionToken ||
      session !== editorSession ||
      text !== placedText
    ) {
      return false;
    }
    // The move applies: only now are the loads and adoptions of the scope that is left retired.
    loadGeneration += 1;
    projectAdoptionToken += 1;
    units = Array.isArray(unitList) ? unitList : [];
    catalogue = catalogueData;
    takeProjects(projectData);
    selectedBlock = null;
    projectId = target;
    loadedProjectId = target;
    appliedRouteProjectId = target;
    unitsRead = true;
    scopeCommitted = true;
    return true;
  }

  /**
   * Shows the scope as it is after a removal, without opening another unit by itself: the list is
   * read again; the editor changes only where it held the removed copy unchanged, and then shows
   * the same unit at the level that took over, or nothing where no level is left. A changed draft
   * stays the operator's draft.
   *
   * @param removed the unit as it was listed before the removal
   */
  async function refreshAfterRemoval(removed: WorkflowUnit): Promise<void> {
    const wasOpen = removed.name === unitName;
    const session = editorSession;
    const scope = projectId;
    let outcome: 'read' | 'superseded' | 'failed';
    try {
      outcome = (await fetchAll()) ? 'read' : 'superseded';
    } catch {
      // The removal happened; a failed refresh leaves the list as it was read before.
      outcome = 'failed';
    }
    if (destroyed || !wasOpen) return;
    // A newer load owns the list. Where it also opened another unit or scope, the editor is its
    // own; where the editor still holds the removed copy, what is left of the unit is known from
    // the removal itself, as it is after a failed read.
    if (session !== editorSession || scope !== projectId) return;
    const removedLevel = scope ? 'project' : 'machine';
    const remaining = removed.levels.filter((entry) => entry.level !== removedLevel);
    const left =
      outcome === 'read'
        ? (units.find((unit) => unit.name === removed.name) ?? null)
        : remaining.length > 0
          ? {
              ...removed,
              levels: remaining,
              level_in_force:
                LEVEL_ORDER.find((level) => remaining.some((entry) => entry.level === level)) ??
                removed.level_in_force,
            }
          : null;
    if (dirty) {
      // The draft stays the operator's, but the copy it was opened from is gone: its placing
      // creates one, and the head names the level in force now, or none where no level is left.
      digest = null;
      openedLevel = left?.level_in_force ?? null;
      copiedDraft = left !== null;
      appliedRouteLevel = null;
      replaceDesignerRoute(projectId, appliedRouteUnitId, appliedRouteLevel, 'replace');
      if (!isPhone) saveDraft();
      return;
    }
    if (left) openUnit(left);
    else clearForEmptyScope();
  }

  /** Opens the selected scope once the leave guard commits, and keeps it in the address bar. */
  function handleProjectSelect(value: string): void {
    const next = value === '' ? null : value;
    guardDraft(() => void adoptProject(next));
  }

  /** @param kind a diff row's kind @returns its glyph, so the row does not rely on colour */
  function diffKindGlyph(kind: DiffRow['kind']): string {
    if (kind === 'add') return '+';
    if (kind === 'remove') return '−';
    if (kind === 'change') return '~';
    return '';
  }

  /** @param value a line of the diff @returns the line, or a placeholder for a gap */
  function diffText(value: string | undefined): string {
    return value ?? '';
  }
</script>

{#snippet diffTable(rows: DiffRow[], testId: string)}
  <div class="designer__diff" data-testid={testId}>
    {#each rows as row, index (index)}
      <div
        class="diff-row diff-row--{row.kind}"
        role="group"
        aria-label={$t(`designer.diff.${row.kind}`)}
      >
        <span class="diff-kind" aria-hidden="true">{diffKindGlyph(row.kind)}</span>
        <span class="diff-no">{row.leftNo ?? ''}</span>
        <pre class="diff-line">{diffText(row.left)}</pre>
        <span class="diff-no diff-no--right">{row.rightNo ?? ''}</span>
        <pre class="diff-line diff-line--right">{diffText(row.right)}</pre>
      </div>
    {/each}
  </div>
{/snippet}

{#snippet fieldFinding(key: string, line: number | undefined, extraLine?: number | undefined)}
  {@const rule = frontmatterFinding(line) ?? frontmatterFinding(extraLine)}
  {#if rule}
    <span class="frontmatter__finding" data-testid={`frontmatter-finding-${key}`}>✗ {rule}</span>
  {/if}
{/snippet}

{#snippet fact(label: string, value: string, testid: string)}
  <dl class="frontmatter__fact">
    <dt class="frontmatter__fact-label">{label}</dt>
    <dd class="frontmatter__fact-value" data-testid={testid}>
      {value || $t('designer.frontmatter.none')}
    </dd>
  </dl>
{/snippet}

{#snippet intakeSection()}
  <section class="designer__intake" aria-labelledby="designer-intake-title">
    <h2 id="designer-intake-title" class="designer__intake-title">
      {$t('designer.open.title')}
    </h2>
    <SegmentedControl
      options={intakeOptions}
      value={intakeMode}
      label={$t('designer.open.question')}
      onChange={(id) => {
        intakeMode = id as IntakeMode;
      }}
      data-testid="intake-mode-control"
    />

    {#if intakeMode === 'upload'}
      <div class="intake-panel">
        <!-- The browser's control is grey, of another form and in the browser's language: it stays
             out of sight and out of the tab order, and the app's button opens it. -->
        <span hidden data-testid="designer-file-native">
          <TextField
            id="designer-file"
            type="file"
            accept=".pmwf,.txt,text/plain"
            inline
            look="bare"
            aria-label={$t('designer.input.upload')}
            bind:element={fileInput}
            onchange={handleFile}
            testid="designer-file-input"
          />
        </span>
        <Button
          variant="secondary"
          onclick={() => fileInput?.click()}
          aria-describedby="designer-file-hint designer-file-name"
          data-testid="designer-file-choose"
        >
          {$t('designer.input.choose_file')}
        </Button>
        <span id="designer-file-name" class="intake-file-name" data-testid="designer-file-name">
          {chosenFileName || $t('designer.input.no_file')}
        </span>
        <p id="designer-file-hint" class="intake-file-hint text-muted text-sm">
          {$t('designer.input.upload_hint', { limit: $t('designer.input.limit') })}
        </p>
      </div>
    {:else if intakeMode === 'paste'}
      <div class="intake-panel">
        <TextArea
          id="designer-paste"
          label={$t('designer.input.paste')}
          bind:value={pasteText}
          spellcheck={false}
          rows={4}
          testid="designer-paste"
        />
        <Button variant="secondary" onclick={openPastedText} data-testid="designer-paste-open">
          {$t('designer.input.open_paste')}
        </Button>
      </div>
    {:else if intakeMode === 'template'}
      <div class="intake-panel">
        <p class="text-muted text-sm">{$t('designer.input.template_hint')}</p>
        <Button variant="secondary" onclick={startFromTemplate} data-testid="designer-template">
          {$t('designer.input.open_template')}
        </Button>
      </div>
    {:else}
      <p class="text-muted text-sm">{$t('designer.input.installed_hint')}</p>
    {/if}

    {#if intakeError}
      <p class="designer__notice" role="alert" data-testid="designer-intake-error">
        {intakeError}
      </p>
    {/if}
  </section>
{/snippet}

{#snippet aboutPanel(prefix: string)}
  {#if hasFrontmatter}
    <section class="frontmatter" aria-labelledby={`${prefix}frontmatter-title`}>
      <h2 id={`${prefix}frontmatter-title`} class="designer__structure-title">
        {$t('designer.frontmatter.title')}
      </h2>

      {#if needsAuthor && !isPhone}
        <div class="frontmatter__author-ask">
          <TextField
            id={`${prefix}designer-author`}
            label={$t('designer.frontmatter.author')}
            bind:value={authorDraft}
            testid="designer-author-input"
          />
          <Button variant="secondary" onclick={rememberAuthor} data-testid="designer-author-save">
            {$t('designer.frontmatter.author_save')}
          </Button>
        </div>
      {/if}

      {#if isReadOnly}
        {@render fact($t('designer.frontmatter.name'), frontmatter.displayName, 'frontmatter-name')}
      {:else}
        <TextField
          label={$t('designer.frontmatter.name')}
          value={frontmatter.displayName}
          oninput={(event) => setField('displayName', event.currentTarget.value)}
          testid="frontmatter-name"
        />
      {/if}
      {@render fieldFinding('name', frontmatterFieldLines.displayName)}
      {#if isReadOnly}
        {@render fact(
          $t('designer.frontmatter.description'),
          frontmatter.description,
          'frontmatter-description',
        )}
      {:else}
        <TextField
          label={$t('designer.frontmatter.description')}
          value={frontmatter.description}
          oninput={(event) => setField('description', event.currentTarget.value)}
          testid="frontmatter-description"
        />
      {/if}
      {@render fieldFinding('description', frontmatterFieldLines.description)}
      {#if isReadOnly || isReplacing}
        {@render fact($t('designer.frontmatter.type'), frontmatter.type, 'frontmatter-type')}
      {:else}
        <TextField
          label={$t('designer.frontmatter.type')}
          value={frontmatter.type}
          oninput={(event) => setField('type', event.currentTarget.value)}
          testid="frontmatter-type"
        />
      {/if}
      {@render fieldFinding('type', frontmatterFieldLines.type)}
      {#if isReplacing}
        <p class="frontmatter__kept text-muted text-xs" data-testid="frontmatter-kept">
          {$t('designer.frontmatter.interface_kept')}
        </p>
      {/if}
      {#if isReadOnly}
        <dl class="frontmatter__fact">
          <dt class="frontmatter__fact-label">{$t('designer.frontmatter.icon')}</dt>
          <dd class="frontmatter__fact-value frontmatter__icon">
            <WorkflowIcon id={currentIcon} size={20} />
            <code data-testid="frontmatter-icon"
              >{frontmatter.icon || $t('designer.frontmatter.none')}</code
            >
          </dd>
        </dl>
      {:else}
        <Field id={`${prefix}designer-icon`} label={$t('designer.frontmatter.icon')}>
          <div class="frontmatter__icon">
            <WorkflowIcon id={currentIcon} size={20} />
            <TextField
              inline
              mono
              id={`${prefix}designer-icon`}
              value={frontmatter.icon}
              oninput={(event) => setField('icon', event.currentTarget.value)}
              data-dsl-token="true"
              testid="frontmatter-icon"
            />
          </div>
        </Field>
      {/if}
      {@render fieldFinding('icon', frontmatterFieldLines.icon)}
      {#if isReadOnly || isReplacing}
        {@render fact(
          $t('designer.frontmatter.entries'),
          frontmatter.entries.map((entry) => entry.id).join(', '),
          'frontmatter-entries',
        )}
      {:else}
        <TextField
          label={$t('designer.frontmatter.entries')}
          value={frontmatter.entries.map((entry) => entry.id).join(', ')}
          oninput={(event) => setInterface('entries', event.currentTarget.value)}
          testid="frontmatter-entries"
        />
      {/if}
      {#if frontmatter.entries.length > 0}
        <ul class="frontmatter__interface" data-testid="frontmatter-entries-rows">
          {#each frontmatter.entries as entry, index (`${index}:${entry.id}`)}
            {@const rowSuffix = frontmatter.entries.some(
              (other, otherIndex) => other.id === entry.id && otherIndex !== index,
            )
              ? `-${index}`
              : ''}
            <li
              class="frontmatter__interface-row"
              data-testid={`frontmatter-entry-${entry.id}${rowSuffix}`}
            >
              <code id={`${prefix}frontmatter-entry-id-${index}`}>{entry.id}</code>
              {#if isReadOnly || isReplacing}
                {#if entry.description}
                  <span
                    class="frontmatter__interface-text"
                    data-testid={`frontmatter-entry-description-${entry.id}${rowSuffix}`}
                    >{entry.description}</span
                  >
                {/if}
              {:else}
                <TextArea
                  inline
                  rows={2}
                  aria-labelledby={`${prefix}frontmatter-entry-id-${index}`}
                  value={entry.description ?? ''}
                  oninput={(event) =>
                    setInterfaceDescription('entries', entry.id, index, event.currentTarget.value)}
                  testid={`frontmatter-entry-description-${entry.id}${rowSuffix}`}
                />
              {/if}
              {@render fieldFinding(
                `entry-${entry.id}`,
                frontmatterFieldLines[`entry:${entry.id}`],
                frontmatterFieldLines[`entry:${entry.id}-description`],
              )}
            </li>
          {/each}
        </ul>
      {/if}
      {#if isReadOnly || isReplacing}
        {@render fact(
          $t('designer.frontmatter.exits'),
          frontmatter.exits.map((entry) => entry.id).join(', '),
          'frontmatter-exits',
        )}
      {:else}
        <TextField
          label={$t('designer.frontmatter.exits')}
          value={frontmatter.exits.map((entry) => entry.id).join(', ')}
          oninput={(event) => setInterface('exits', event.currentTarget.value)}
          testid="frontmatter-exits"
        />
      {/if}
      {#if frontmatter.exits.length > 0}
        <ul class="frontmatter__interface" data-testid="frontmatter-exits-rows">
          {#each frontmatter.exits as entry, index (`${index}:${entry.id}`)}
            {@const rowSuffix = frontmatter.exits.some(
              (other, otherIndex) => other.id === entry.id && otherIndex !== index,
            )
              ? `-${index}`
              : ''}
            <li
              class="frontmatter__interface-row"
              data-testid={`frontmatter-exit-${entry.id}${rowSuffix}`}
            >
              <code id={`${prefix}frontmatter-exit-id-${index}`}>{entry.id}</code>
              {#if isReadOnly || isReplacing}
                {#if entry.description}
                  <span
                    class="frontmatter__interface-text"
                    data-testid={`frontmatter-exit-description-${entry.id}${rowSuffix}`}
                    >{entry.description}</span
                  >
                {/if}
              {:else}
                <TextArea
                  inline
                  rows={2}
                  aria-labelledby={`${prefix}frontmatter-exit-id-${index}`}
                  value={entry.description ?? ''}
                  oninput={(event) =>
                    setInterfaceDescription('exits', entry.id, index, event.currentTarget.value)}
                  testid={`frontmatter-exit-description-${entry.id}${rowSuffix}`}
                />
              {/if}
              {@render fieldFinding(
                `exit-${entry.id}`,
                frontmatterFieldLines[`exit:${entry.id}`],
                frontmatterFieldLines[`exit:${entry.id}-description`],
              )}
            </li>
          {/each}
        </ul>
      {/if}
      {#if isReadOnly}
        {@render fact(
          $t('designer.frontmatter.author_label'),
          frontmatter.author,
          'frontmatter-author',
        )}
      {:else}
        <TextField
          label={$t('designer.frontmatter.author_label')}
          value={frontmatter.author}
          oninput={(event) => setField('author', event.currentTarget.value)}
          testid="frontmatter-author"
        />
      {/if}
      {@render fieldFinding('author', frontmatterFieldLines.author)}
      {#if isReadOnly}
        {@render fact(
          $t('designer.frontmatter.modified'),
          frontmatter.modified,
          'frontmatter-modified',
        )}
      {:else}
        <TextField
          label={$t('designer.frontmatter.modified')}
          value={frontmatter.modified}
          oninput={(event) => setField('modified', event.currentTarget.value)}
          testid="frontmatter-modified"
        />
      {/if}
      {@render fieldFinding('modified', frontmatterFieldLines.modified)}
      {#if isReadOnly}
        {@render fact(
          $t('designer.frontmatter.release'),
          frontmatter.release,
          'frontmatter-release',
        )}
      {:else}
        <TextField
          label={$t('designer.frontmatter.release')}
          value={frontmatter.release}
          oninput={(event) => setField('release', event.currentTarget.value)}
          testid="frontmatter-release"
        />
      {/if}
      {@render fieldFinding('version', frontmatterFieldLines.release)}
      <p class="frontmatter__signature text-muted text-xs">
        {$t('designer.frontmatter.signature')}:
        {frontmatter.signature || $t('designer.frontmatter.signature_none')}
      </p>
      {#if frontmatterRange}
        <p class="frontmatter__written text-muted text-xs" data-testid="frontmatter-written-at">
          {$t('designer.about.written_at', {
            from: frontmatterRange.from,
            to: frontmatterRange.to,
          })}
        </p>
      {/if}
    </section>
  {:else}
    <div class="frontmatter__missing">
      <p class="text-muted text-sm">{$t('designer.frontmatter.add')}</p>
      {#if !isReadOnly}
        <Button variant="secondary" onclick={addFrontmatter} data-testid="frontmatter-add">
          {$t('designer.frontmatter.add_action')}
        </Button>
      {/if}
    </div>
  {/if}
{/snippet}

{#snippet textPane()}
  <section class="designer__text-pane" aria-label={$t('designer.pane.text')}>
    <div class="designer__text-head">
      <Button
        variant="secondary"
        size="sm"
        icon="act.rail"
        class="designer__panel-open"
        onclick={openDrawer}
        aria-expanded={drawerOpen}
        aria-controls="designer-panel"
        bind:buttonElement={panelOpenButton}
        data-testid="panel-open"
      >
        {$t('designer.panel.open')}
      </Button>
      <h2 class="designer__pane-title">{$t('designer.pane.text')}</h2>
      <span class="text-muted text-xs">{cursorLine} / {lines.length}</span>
    </div>
    <div class="designer__editor-wrap">
      <div
        class="designer__gutter"
        aria-hidden="true"
        bind:this={gutterElement}
        data-testid="designer-gutter"
      >
        {#each lines as _, index (index)}
          <Button
            look="bare"
            class="gutter-line {cursorLine === index + 1
              ? 'gutter-line--active'
              : ''} {findingLines[index + 1] ? 'gutter-line--finding' : ''}"
            tabindex="-1"
            onclick={() => selectLine(index + 1)}
          >
            <span class="gutter-mark"
              >{#if findingLines[index + 1]}<Icon name="state.error" size={16} />{/if}</span
            >{index + 1}
          </Button>
        {/each}
      </div>
      <TextArea
        inline
        look="bare"
        class="designer__editor"
        bind:element={textareaElement}
        bind:value={text}
        oninput={onTextEdited}
        onclick={updateCursorFromTextarea}
        onkeyup={updateCursorFromTextarea}
        onscroll={syncGutterScroll}
        readonly={isReadOnly}
        spellcheck={false}
        data-code-editor="true"
        testid="workflow-text"
        aria-label={$t('designer.pane.text')}
      />
    </div>
  </section>
{/snippet}

{#snippet flowPane()}
  <section
    class="designer__structure"
    aria-label={$t('designer.pane.structure')}
    data-testid="structure-pane"
  >
    <div class="designer__flow" data-testid="designer-flow">
      <div class="designer__flow-head">
        <h2 class="designer__structure-title">{$t('designer.pane.structure')}</h2>
        <SegmentedControl
          options={viewOptions}
          value={processView}
          label={$t('designer.view.switch')}
          onChange={(id) => setProcessView(id as FlowView)}
          data-testid="designer-view-switch"
        />
      </div>
      {#if structureStaleLine !== null}
        <p class="designer__structure-stale" data-testid="structure-stale">
          {$t(structure ? 'designer.structure.not_parsed' : 'designer.structure.not_parsed_none', {
            line: structureStaleLine,
          })}
        </p>
      {/if}
      {#if structure}
        {#if processView === 'flow'}
          <FlowRail
            identifiers
            nodes={flowNodes}
            entries={flowEntries}
            exits={flowExits}
            label={$t('designer.flow.name', {
              unit: structure.display_name || unitName,
            })}
            selectedId={activeStateId}
            note={$t('designer.flow.first_step')}
            onSelect={selectRailNode}
            onOpenCall={openCalledUnit}
          />
        {:else}
          <OutlineTree
            rows={structureOutline}
            label={$t('designer.pane.structure')}
            selectedId={activeStateId ? `state:${activeStateId}` : null}
            onSelect={selectOutlineRow}
            onActivate={(row) => openCalledUnit(row.label)}
          />
        {/if}
      {:else if isFirstRead}
        <Skeleton shape="row" rows={4} />
      {:else if structureStaleLine === null}
        <p class="designer__structure-empty" data-testid="structure-empty">
          {$t(structureUnread ? 'designer.structure.unread' : 'designer.structure.empty')}
        </p>
      {/if}
    </div>
  </section>
{/snippet}

{#snippet composedPreview()}
  <div class="designer__preview" data-testid="composed-preview">
    <div class="designer__preview-head">
      <h2 class="designer__preview-title">
        {$t('designer.preview.title', {
          // The project the process was composed for: the one the unit was checked against, or at
          // machine scope the one chosen here, never the raw scope id "machine".
          project: shownComposedProject
            ? (shownComposed && shownComposed.project.project_id !== 'machine'
                ? shownComposed.project.display_name
                : undefined) || displayNameFor(shownComposedProject)
            : $t('designer.preview.machine'),
        })}
      </h2>
      {#if !resultProject && projects.length > 1}
        <SelectField
          value={previewProject ?? ''}
          options={previewProjectOptions}
          onchange={(value) => void readPreview(value)}
          label={$t('designer.preview.project')}
          testid="preview-project"
        />
      {/if}
    </div>
    {#if previewFailed && shownComposedProject}
      <p class="designer__notice" role="alert" data-testid="preview-failed">
        {$t('designer.preview.failed', { project: displayNameFor(shownComposedProject) })}
      </p>
    {:else if shownComposed}
      <FlowRail
        nodes={composedNodes}
        label={$t('designer.flow.name', { unit: shownComposed.title })}
      />
      {#if composedLeftOut.length > 0}
        <div class="designer__preview-left-out" data-testid="composed-left-out">
          <h3 class="designer__preview-subtitle">{$t('plan.not_in_plan.group')}</h3>
          <ul class="designer__preview-left-out-list">
            {#each composedLeftOut as node (node.node_id)}
              <li class="designer__preview-left-out-item">
                {stripControlSequences(node.title)} ({displayPruneReason(node.prune_reason, $t)})
              </li>
            {/each}
          </ul>
        </div>
      {/if}
    {/if}
  </div>
{/snippet}

<svelte:window onclick={onDrawerWindowClick} onbeforeunload={onBeforeUnload} />

<div class="designer" data-testid="process-designer">
  <header class="designer__head">
    <div class="designer__head-left">
      <h1 class="designer__title" data-testid="designer-title">{$t('designer.view.title')}</h1>
      <span class="designer__unit-icon" data-testid="designer-unit-icon">
        <WorkflowIcon id={currentIcon} size={20} />
      </span>
      <span class="designer__unit" data-testid="designer-unit">
        {#if unitName && hasUnitIn($messagesStore, unitName)}
          <span class="designer__unit-label">{displayUnit(unitName, $t)}</span>
          <code class="designer__unit-id">{unitName}</code>
        {:else if unitName}
          <code class="designer__unit-id">{unitName}</code>
        {:else}
          {'—'}
        {/if}
      </span>
      {#if headLevel}
        <span class="designer__head-level" data-testid="designer-head-level"
          >{$t(`designer.level.${headLevel}`)}</span
        >
      {/if}
      <span class="designer__checked" data-testid="designer-checked">{checkedAgainst}</span>
    </div>
    <div class="designer__head-right">
      <SelectField
        bind:value={projectSelectValue}
        options={projectOptions}
        onchange={handleProjectSelect}
        testid="project-select"
        ariaLabel={$t('designer.open.scope')}
      />
      <Button
        variant="primary"
        loading={isValidating}
        onclick={validate}
        data-testid="validate-button"
      >
        {$t('designer.validate.action')}
      </Button>
      {#if !isReadOnly}
        <Button
          variant="secondary"
          disabled={!result?.valid || outdated || isPlacing}
          disabledReason={!result?.valid || outdated
            ? $t('designer.place.disabled_reason')
            : undefined}
          loading={isPlacing}
          onclick={openPlace}
          data-testid="place-button"
        >
          {$t('designer.place.action')}
        </Button>
      {/if}
    </div>
  </header>

  <!-- The region stands before its texts, so a reader hears each one that is added to it. -->
  <div class="designer__status" role="status" aria-atomic="false" data-testid="designer-status">
    {#if notice && noticeNeutral}
      <p class="designer__note designer__note--neutral" data-testid="designer-notice">{notice}</p>
    {/if}
    {#if projectsUnread}
      <p class="designer__note" data-testid="designer-projects-unread">
        {$t('designer.open.projects_unread')}
      </p>
    {/if}
    {#if placeMessage && placeStage === 'idle'}
      <!-- While the dialogue shows the result, it stands there alone; the page keeps it afterwards. -->
      <p class="designer__placed" data-testid="designer-placed">{placeMessage}</p>
    {/if}
    {#if signatureDropped}
      <p class="designer__note">{$t('designer.frontmatter.signature_dropped')}</p>
    {/if}
  </div>
  {#if notice && !noticeNeutral}
    <p class="designer__notice" role="alert" data-testid="designer-notice">{notice}</p>
  {/if}
  {#if isPhone}
    <p class="designer__note" data-testid="designer-phone-note">{$t('designer.phone.note')}</p>
  {/if}

  {#if !isPhone}
    {@render intakeSection()}
  {:else}
    <div class="designer__phone-tabs" data-testid="designer-phone-tabs">
      <Tabs
        tabs={phoneTabs}
        active={phoneTab}
        label={$t('designer.view.title')}
        onSelect={selectPhoneTab}
      />
    </div>
    <WorkflowValidationResults
      {result}
      projectLabel={resultProject ?? ''}
      {outdated}
      noProject={projectsKnown && projects.length === 0}
      {previewOpen}
      preview={composedPreview}
      onPreview={togglePreview}
      onClose={closePreview}
      onSelectLine={selectLineFromBand}
    />
  {/if}

  <div class="designer__workspace" class:designer__workspace--phone={isPhone}>
    <aside
      class="designer__panel"
      class:designer__panel--drawer-open={drawerOpen}
      aria-label={$t('designer.panel.label')}
      data-testid="designer-panel"
      data-drawer-open={drawerOpen ? 'true' : 'false'}
      bind:this={panelElement}
      onfocusout={onPanelFocusOut}
      {@attach attachPanelKeydown}
    >
      {#if !isPhone}
        <Tabs
          tabs={panelTabs}
          active={activePanel}
          label={$t('designer.panel.label')}
          onSelect={(id) => (activePanel = id as PanelTab)}
        />
      {:else if drawerOpen}
        <!-- On the phone the drawer is the list of units alone, over the whole width: the four
             tabs of the phone stay the only ones, and the drawer has its own way out. -->
        <div class="designer__drawer-head">
          <Button
            variant="ghost"
            size="sm"
            onclick={closeDrawerAfterAct}
            data-testid="drawer-close"
          >
            {$t('common.action.close')}
          </Button>
        </div>
      {/if}

      <div
        class="designer__panel-body designer__panel-body--units"
        id="designer-panel-units"
        role={isPhone ? undefined : 'tabpanel'}
        aria-labelledby={isPhone ? undefined : 'designer-tab-units'}
        hidden={!isPhone && activePanel !== 'units'}
        data-testid="panel-units"
      >
        <h2 class="designer__units-title" tabindex="-1" bind:this={unitsHeading}>
          {$t('designer.input.installed')}
        </h2>
        <div
          class="designer__units-list list-rows"
          data-testid="units-list"
          onkeydown={onUnitsKeydown}
        >
          {#if isFirstRead}
            <Skeleton shape="row" rows={6} label={$t('designer.units.loading')} />
          {/if}
          {#each isFirstRead ? [] : unitGroups as group (group.group)}
            <section class="designer__unit-group" data-testid={`unit-group-${group.group}`}>
              <h3 class="designer__unit-group-title">
                {#if hasMessage(`designer.units.group.${group.group}`)}
                  {$t(`designer.units.group.${group.group}`)}
                {:else}
                  <code>{group.group}</code>
                {/if}
                <span class="designer__unit-group-count">{group.units.length}</span>
              </h3>
              {#if group.group === 'recipe' && !isPhone}
                <Button
                  variant="ghost"
                  class="designer__new-recipe"
                  onclick={startNewRecipe}
                  data-testid="unit-new-recipe"
                >
                  {$t('designer.open.new_recipe')}
                </Button>
              {/if}
              <ul class="designer__group-list list-rows">
                {#each group.units as unit (unit.name)}
                  <li
                    class="designer__unit-row list-row"
                    class:designer__unit-row--active={unit.name === unitName}
                    aria-current={unit.name === unitName ? 'true' : undefined}
                    data-testid={`unit-row-${unit.name}`}
                  >
                    <div class="designer__unit-main">
                      <span class="designer__unit-icon" data-testid={`unit-icon-${unit.name}`}>
                        <WorkflowIcon
                          id={unit.frontmatter?.icon || unitIconId(unit.name)}
                          size={16}
                        />
                      </span>
                      <span class="designer__unit-name" data-testid={`unit-name-${unit.name}`}>
                        <!-- A press anywhere on the row opens the unit: the button's target is
                               stretched over the row, and the menu lies above it. The list keeps
                               its one Tab stop on the menus, whose first act is the same Open. -->
                        <Button
                          look="bare"
                          class="designer__unit-open"
                          tabindex="-1"
                          onclick={() => openFromRow(unit)}
                          data-testid={`unit-open-${unit.name}`}
                        >
                          {#if hasUnitIn($messagesStore, unit.name)}
                            <span class="designer__unit-label">{displayUnit(unit.name, $t)}</span>
                            <code class="designer__unit-id">{unit.name}</code>
                          {:else}
                            <code class="designer__unit-id">{unit.name}</code>
                          {/if}
                        </Button>
                      </span>
                      <span class="designer__unit-acts">
                        <RowMenu
                          items={unitMenuItems(unit)}
                          label={$t('designer.units.actions', {
                            unit: displayUnit(unit.name, $t),
                          })}
                          confirmDestructive={false}
                          tabindex={activeUnitTab === unit.name ? 0 : -1}
                          data-unit-menu={unit.name}
                          data-testid={`unit-menu-${unit.name}`}
                        />
                      </span>
                    </div>
                    <span class="designer__unit-level" data-testid={`unit-level-${unit.name}`}>
                      {#if unit.group === 'compiled_only'}
                        {$t('designer.level.read_only')}
                      {:else}
                        {$t(`designer.level.${unit.level_in_force}`)}
                      {/if}
                    </span>
                    {#if unit.group === 'compiled_only'}
                      <span
                        class="designer__unit-compiled"
                        data-testid={`unit-compiled-${unit.name}`}
                      >
                        {$t('designer.installed.compiled_only')}
                      </span>
                    {/if}
                  </li>
                {/each}
              </ul>
            </section>
          {/each}
        </div>
      </div>

      {#if !isPhone}
        <div
          class="designer__panel-body designer__panel-body--blocks"
          id="designer-panel-blocks"
          role="tabpanel"
          aria-labelledby="designer-tab-blocks"
          hidden={activePanel !== 'blocks'}
          data-testid="panel-blocks"
        >
          {#if !isReadOnly}
            <BlockPalette
              {catalogue}
              selected={selectedBlock}
              onInsert={insertBlock}
              onSelect={(block) => (selectedBlock = block)}
            />
          {/if}
        </div>

        <div
          class="designer__panel-body designer__panel-body--about"
          id="designer-panel-about"
          role="tabpanel"
          aria-labelledby="designer-tab-about"
          hidden={activePanel !== 'about'}
          data-testid="panel-about"
        >
          {@render aboutPanel('')}
        </div>
      {/if}
    </aside>

    {#if !isPhone}
      {@render textPane()}
      {@render flowPane()}
    {:else}
      <div
        class="designer__phone-panel"
        role="tabpanel"
        id={`designer-phone-panel-${phoneTab}`}
        aria-labelledby={`designer-phone-tab-${phoneTab}`}
        data-testid={`designer-phone-panel-${phoneTab}`}
      >
        {#if phoneTab === 'input'}
          {@render intakeSection()}
        {:else if phoneTab === 'text'}
          {@render textPane()}
        {:else if phoneTab === 'flow'}
          {@render flowPane()}
        {:else}
          <div class="designer__phone-about">
            {@render aboutPanel('phone-')}
          </div>
        {/if}
      </div>
    {/if}
  </div>

  {#if !isPhone}
    <WorkflowValidationResults
      {result}
      projectLabel={resultProject ?? ''}
      {outdated}
      noProject={projectsKnown && projects.length === 0}
      {previewOpen}
      preview={composedPreview}
      onPreview={togglePreview}
      onClose={closePreview}
      onSelectLine={selectLineFromBand}
    />
  {/if}
</div>

<ConfirmDialog
  open={pendingRemoval !== null}
  title={$t('designer.remove.title', {
    level: pendingRemoval?.projectId ? 'project' : 'machine',
    unit: pendingRemoval?.unit.name ?? '',
  })}
  consequences={[levelAfterRemoval()]}
  actionLabel={$t('designer.remove.confirm')}
  cancelLabel={$t('common.action.cancel')}
  busy={isRemoving}
  onConfirm={confirmRemoval}
  onClose={() => {
    if (isRemoving) return;
    pendingRemoval = null;
    removalError = '';
    removalFindings = [];
    removalConflict = null;
    removalDiff = null;
  }}
>
  {#if removalError}
    <p class="notice-alert notice-alert--danger" role="alert" data-testid="remove-error">
      {removalError}
    </p>
  {/if}
  {#if removalFindings.length > 0}
    <ul class="remove-findings" data-testid="remove-findings">
      {#each removalFindings as finding, index (index)}
        <li>
          <code>{finding.rule}</code> · {finding.line}: {finding.message}
        </li>
      {/each}
    </ul>
  {/if}
  {#if removalConflict}
    <p class="text-muted text-sm" data-testid="remove-conflict-copy">
      {$t('designer.remove.conflict_copy', {
        level: $t(`designer.level.${removalConflict.level}`),
        revision: removalConflict.revision ?? '',
        digest: removalConflict.digest,
      })}
    </p>
    {#if removalDiff}
      <ul class="remove-diff list-rows" data-testid="remove-conflict-diff">
        {#each removalDiff.rows as row, index (index)}
          <li class="remove-diff__row remove-diff__row--{row.kind}">
            <code>{diffKindGlyph(row.kind)} {row.right ?? row.left ?? ''}</code>
          </li>
        {/each}
      </ul>
    {/if}
  {/if}
</ConfirmDialog>

<ConfirmDialog
  open={Boolean(pendingAction)}
  title={$t('designer.leave.question')}
  consequences={[$t('designer.leave.consequence')]}
  actionLabel={$t('designer.leave.discard')}
  cancelLabel={$t('designer.leave.stay')}
  plainTitle
  testid="designer-leave-dialog"
  onConfirm={discardDraft}
  onClose={stayInDesigner}
/>

<Dialog
  open={placeStage !== 'idle'}
  title={placeTitle}
  onClose={closePlace}
  testid="place-dialog"
  size="wide"
  footer={placeStage !== 'progress'}
>
  {#if placeStage === 'target'}
    <RadioGroup
      legend={$t('designer.place.question', { unit: placedName })}
      legendHidden
      name="placeTarget"
      variant="card"
      value={placeTargetProject ?? ''}
      options={placeTargetOptions}
      testid="place-targets"
      onchange={choosePlaceTarget}
    />
    {#if placedName !== unitName}
      <p class="designer__note" data-testid="place-name-differs">
        {$t('designer.place.name_differs', { named: placedName, opened: unitName })}
      </p>
    {/if}
    <p class="text-muted text-sm">{$t('designer.place.order')}</p>
    {#if placeNow && placeNow.target === placeTargetProject}
      <p class="text-muted text-sm" data-testid="place-now">
        {#if placeNow.level}
          {$t('designer.place.now', {
            target: placeNow.target ? 'project' : 'machine',
            project: placeNow.target ? displayNameFor(placeNow.target) : '',
            level:
              placeNow.revision === null
                ? $t(`designer.level.${placeNow.level}`)
                : $t('designer.place.level_revision', {
                    level: $t(`designer.level.${placeNow.level}`),
                    revision: placeNow.revision,
                  }),
          })}
        {:else}
          {$t('designer.place.now_none', {
            target: placeNow.target ? 'project' : 'machine',
            project: placeNow.target ? displayNameFor(placeNow.target) : '',
          })}
        {/if}
      </p>
    {/if}
  {:else if placeStage === 'diff' && placeDiff}
    {@const lineCounts = $t('designer.confirm.lines', {
      added: placeDiff.added,
      removed: placeDiff.removed,
    })}
    {#if placedName !== unitName}
      <p class="designer__note" data-testid="place-name-differs">
        {$t('designer.place.name_differs', { named: placedName, opened: unitName })}
      </p>
    {/if}
    {#if placeReplaces}
      <!-- What is replaced is what the difference is against: one line says both. -->
      <p class="text-muted text-sm" data-testid="place-replaces">
        {$t('designer.place.replaces', {
          level: $t(placeTargetProject ? 'designer.level.project' : 'designer.level.machine'),
        })} ·
        {lineCounts}
      </p>
    {:else}
      <p class="text-muted text-sm" data-testid="place-against">
        {#if placeAgainstLevel}{$t('designer.confirm.against', { level: placeAgainstLevel })} ·
        {/if}{lineCounts}
      </p>
      <p class="designer__note" data-testid="place-creates">{$t('designer.place.creates')}</p>
    {/if}
    {@render diffTable(placeDiff.rows, 'designer-diff')}
    {#if placeComparedTarget}
      <p class="text-muted text-sm" data-testid="place-projects">
        {$t('designer.confirm.projects', {
          projects: displayNameFor(placeComparedTarget),
          others: 0,
          kept: '',
        })}
      </p>
      {#if placeDiff.added > 0 || placeDiff.removed > 0}
        <p class="text-muted text-sm" data-testid="place-adopt">{$t('designer.confirm.adopt')}</p>
      {/if}
    {:else if placeReach}
      {#if placeReach.projects.length > 0 || placeReach.kept.length > 0}
        <p class="text-muted text-sm" data-testid="place-projects">
          {$t(
            placeReach.projects.length > 0
              ? 'designer.confirm.projects'
              : 'designer.confirm.projects_none',
            {
              projects: placeReach.projects.join(', '),
              others: placeReach.kept.length,
              kept: placeReach.kept.join(', '),
            },
          )}
        </p>
      {/if}
      {#if placeReach.unread.length > 0}
        <p class="text-muted text-sm" data-testid="place-projects-unread">
          {$t('designer.confirm.projects_unread', { projects: placeReach.unread.join(', ') })}
        </p>
      {/if}
    {/if}
    {#if placeDiff.added === 0 && placeDiff.removed === 0}
      <p class="designer__note">{$t('designer.place.unchanged')}</p>
    {/if}
  {:else if placeStage === 'failed' && placeFailure !== ''}
    <p class="designer__notice" role="alert" data-testid="designer-place-failed">
      {#if placeFailure === 'compare'}
        {$t('designer.place.compare_failed', { reason: landingError })}
      {:else if placeOutcomeUnknown}
        {$t('designer.place.unknown', { reason: landingError })}
      {:else}
        {$t('designer.place.failed', { reason: landingError })}
      {/if}
    </p>
  {:else if placeStage === 'conflict' && conflictDiff}
    <p class="designer__notice" role="alert" data-testid="designer-place-conflict">
      {$t('designer.place.conflict', { unit: placedName })}
    </p>
    <div class="designer__diff--conflict">
      {@render diffTable(conflictDiff.rows, 'designer-conflict-diff')}
    </div>
  {:else if placeStage === 'done'}
    <ul class="designer__landing" data-testid="designer-landing">
      {#each landingSteps as step, index (index)}
        <li class="designer__landing-step">
          <span aria-hidden="true"><Icon name="state.check" size={16} /></span>
          {$t('designer.place.step', {
            step,
            path: placedFile,
            commit: '',
          })}
        </li>
      {/each}
    </ul>
  {/if}

  <!-- One region for every stage: it stands before the placing, so its result is announced. -->
  <div class="designer__place-status" role="status" data-testid="place-status">
    {#if placeStage === 'progress'}
      <!-- The landing's steps arrive with the result, which ends this stage. -->
      <p class="text-muted text-sm">{$t('designer.place.starting')}</p>
    {:else if placeStage === 'done'}
      <p class="designer__placed" data-testid="designer-place-done">{placeMessage}</p>
      {#if placedUncommitted}
        <p class="designer__note">{$t('designer.confirm.uncommitted')}</p>
      {/if}
    {/if}
  </div>

  <svelte:fragment slot="footer">
    {#if placeStage === 'target'}
      <Button variant="secondary" onclick={closePlace}>{$t('common.action.cancel')}</Button>
      <Button
        variant="primary"
        loading={isComparing}
        onclick={compareForPlacement}
        data-testid="place-compare"
      >
        {$t('designer.place.compare')}
      </Button>
    {:else if placeStage === 'diff' && placeDiff}
      <Button variant="secondary" onclick={closePlace}>{$t('common.action.cancel')}</Button>
      {#if placeDiff.added > 0 || placeDiff.removed > 0}
        <Button variant="primary" loading={isPlacing} onclick={place} data-testid="place-confirm">
          {$t('designer.confirm.place', {
            target: placeTargetProject ? 'project' : 'machine',
            project: placeTargetProject ?? '',
          })}
        </Button>
      {/if}
    {:else if placeStage === 'failed'}
      <Button variant="secondary" onclick={closePlace}>{$t('common.action.close')}</Button>
      <Button
        variant="primary"
        loading={isPlacing || isComparing}
        onclick={retryPlacement}
        data-testid="place-retry"
      >
        {$t('designer.place.retry')}
      </Button>
    {:else if placeStage === 'conflict' && conflictDiff}
      <Button variant="secondary" onclick={closePlace}>{$t('common.action.close')}</Button>
      <Button
        variant="primary"
        loading={isComparing}
        onclick={compareForPlacement}
        data-testid="place-compare-again"
      >
        {$t('designer.place.compare')}
      </Button>
    {:else if placeStage === 'done'}
      <!-- Until the lists are read again the page behind still shows the unit as it was. -->
      <Button variant="primary" loading={isPlacing} onclick={closePlace}
        >{$t('common.action.close')}</Button
      >
    {/if}
  </svelte:fragment>
</Dialog>

<style>
  /*
   * The designer fills the frame's body: its block size comes from the frame, never from its
   * content, so the panes' natural height cannot grow the page (UA-087, designer part). Size
   * containment is what keeps the content out of the designer's own sizing.
   *
   * It is also the query container of its workspace (DQ-13): the panes switch on the width the
   * workspace really has, never on the viewport the rail also takes from. A container cannot query
   * itself, so the workspace below reads this host.
   */
  .designer {
    display: flex;
    flex-direction: column;
    flex: 1 1 auto;
    min-height: 0;
    contain: size;
    container-name: designer;
    container-type: inline-size;
    --designer-line-height: 20px;
    background-color: var(--color-bg-app);
  }

  .designer__head {
    display: flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-4);
    padding: var(--space-3) var(--space-6);
    background-color: var(--color-bg-surface);
    border-bottom: 1px solid var(--color-border);
    flex-wrap: wrap;
  }

  .designer__head-left {
    display: flex;
    align-items: baseline;
    gap: var(--space-3);
    flex-wrap: wrap;
  }

  .designer__title {
    font-size: var(--text-lg);
    font-weight: var(--weight-semibold);
  }

  .designer__unit-icon {
    display: inline-flex;
    align-items: center;
    align-self: center;
  }

  .designer__unit {
    display: inline-flex;
    align-items: baseline;
    flex-wrap: wrap;
    gap: var(--space-2);
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .designer__unit-id {
    font-family: var(--font-mono, monospace);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .designer__unit-id:only-child {
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .designer__checked {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .designer__head-level {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .designer__head-right {
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  .designer__head-right :global(.field) {
    width: auto;
    min-width: 11.25rem;
  }

  .designer__notice {
    margin: 0;
    padding: var(--space-2) var(--space-6);
    background-color: var(--color-danger-subtle);
    color: var(--color-danger);
    font-size: var(--text-sm);
  }

  .designer__note,
  .designer__placed {
    flex: 0 0 auto;
    margin: 0;
    padding: var(--space-2) var(--space-6);
    background-color: var(--color-success-subtle);
    color: var(--color-success);
    font-size: var(--text-sm);
  }

  .designer__note {
    background-color: var(--color-attention-subtle);
    color: var(--color-attention-text);
  }

  .designer__note--neutral {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-secondary);
  }

  .designer__status {
    flex: 0 0 auto;
  }

  /* The empty region takes no gap of the dialogue's body; it is never hidden, or it would not be
     announced when it gets its text. */
  .designer__place-status:empty {
    margin-block-start: calc(-1 * var(--space-3));
  }

  .designer__intake {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding: var(--space-2) var(--space-6) var(--space-3);
    background-color: var(--color-bg-surface);
    border-bottom: 1px solid var(--color-border);
  }

  .designer__intake-title {
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    margin: 0;
  }

  .intake-panel {
    display: flex;
    align-items: center;
    gap: var(--space-3);
    flex-wrap: wrap;
  }

  .intake-panel :global(.field) {
    flex: 1;
    min-width: 15rem;
  }

  .intake-file-name {
    min-inline-size: 0;
    font-size: var(--text-sm);
    color: var(--color-text-primary);
    overflow-wrap: anywhere;
  }

  .intake-file-hint {
    flex-basis: 100%;
    margin: 0;
  }

  /*
   * One column until the container fits more: the text pane (at least 20rem high) and the
   * structure, and the workspace scrolls. The left panel is a drawer below 64rem (see the container
   * queries at the end of this sheet).
   */
  .designer__workspace {
    position: relative;
    flex: 1;
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    grid-template-areas:
      'text'
      'structure';
    grid-template-rows: minmax(20rem, 1fr) auto;
    gap: 1px;
    background-color: var(--color-border);
    overflow-y: auto;
  }

  .designer__panel {
    grid-area: units;
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    padding: var(--space-3);
    background-color: var(--color-bg-surface);
    /* The tabs stay in place: the open tab's body scrolls below them. */
    overflow: hidden;
  }

  .designer__workspace--phone {
    display: flex;
    flex: 1 1 auto;
    flex-direction: column;
    min-block-size: 0;
    overflow-y: auto;
  }

  .designer__phone-tabs {
    flex: 0 0 auto;
    background-color: var(--color-bg-surface);
    padding-inline: var(--space-3);
  }

  .designer__phone-panel {
    flex: 1 1 auto;
    min-block-size: 0;
    display: flex;
    flex-direction: column;
    overflow-y: auto;
    background-color: var(--color-bg-surface);
  }

  .designer__phone-panel > :global(*) {
    flex: 1 1 auto;
    min-block-size: 0;
  }

  .designer__phone-about {
    overflow-y: auto;
    padding: var(--space-3);
  }

  .designer__panel-body {
    display: flex;
    flex: 1 1 auto;
    flex-direction: column;
    gap: var(--space-3);
    min-height: 0;
    overflow-y: auto;
  }

  .designer__panel-body[hidden] {
    display: none;
  }

  .designer__units-title,
  .designer__pane-title {
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    letter-spacing: 0.05em;
    color: var(--color-text-secondary);
  }

  .designer__units-list {
    display: flex;
    flex-direction: column;
    gap: 0;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .designer__unit-group {
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .designer__unit-group-title {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin: 0;
    padding-block-end: var(--space-1);
    border-block-end: 1px solid var(--color-border);
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
  }

  .designer__unit-group-count {
    font-weight: var(--weight-medium);
    color: var(--color-text-muted);
  }

  .designer__group-list {
    display: flex;
    flex-direction: column;
    gap: 0;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .designer__unit-row {
    position: relative;
    display: flex;
    flex-direction: column;
    gap: 2px;
    margin: 0;
    padding-block: var(--space-2);
    padding-inline: var(--space-2);
    border-inline-start: 3px solid transparent;
  }

  .designer__unit-row--active {
    background-color: var(--color-brand-subtle);
    border-inline-start: 3px solid var(--color-brand);
  }

  .designer__unit-main {
    display: flex;
    align-items: flex-start;
    gap: var(--space-2);
    min-inline-size: 0;
  }

  .designer__unit-name {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-inline-size: 0;
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  :global(.designer__unit-open) {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 2px;
    min-inline-size: 0;
    padding: 0;
    border: none;
    background: none;
    font: inherit;
    color: inherit;
    text-align: start;
    cursor: pointer;
  }

  /* The press target is the whole row, level line included. */
  :global(.designer__unit-open)::after {
    content: '';
    position: absolute;
    inset: 0;
  }

  /* The row's acts lie above the stretched target by their own positioned box. */
  .designer__unit-acts {
    position: relative;
  }

  /* The code is what a workflow text calls: it stands on a line of its own and breaks instead of
     being cut. */
  .designer__unit-name .designer__unit-id {
    overflow-wrap: anywhere;
  }

  .designer__unit-level,
  .designer__unit-compiled {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
    padding-inline-start: calc(16px + var(--space-2));
  }

  .designer__unit-compiled {
    font-style: italic;
  }

  :global(.designer__new-recipe) {
    align-self: flex-start;
    padding-inline: var(--space-2);
  }

  .designer__text-pane {
    grid-area: text;
    display: flex;
    flex-direction: column;
    min-width: 0;
    background-color: var(--color-bg-surface);
    overflow: hidden;
  }

  .designer__text-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--space-1) var(--space-3);
    border-bottom: 1px solid var(--color-border);
  }

  .designer__editor-wrap {
    flex: 1;
    display: grid;
    grid-template-columns: auto 1fr;
    overflow: hidden;
    line-height: var(--designer-line-height);
    background-color: var(--color-bg-subtle);
  }

  .designer__gutter {
    display: flex;
    flex-direction: column;
    padding: var(--space-3) var(--space-1);
    overflow: hidden;
    text-align: right;
    font-family: var(--font-mono, monospace);
    font-size: var(--text-sm);
    line-height: var(--designer-line-height);
    color: var(--color-text-muted);
    user-select: none;
  }

  :global(.gutter-line) {
    /* One line of the text high, whatever it holds: the mark's place never changes the row step. */
    display: flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: flex-end;
    block-size: var(--designer-line-height);
    background: none;
    border: none;
    padding: 0 var(--space-1);
    font: inherit;
    color: inherit;
    cursor: pointer;
    white-space: pre;
  }

  /* Every line keeps the place of the finding mark, so a mark that appears moves neither the
     numbers nor the text beside them. */
  .gutter-mark {
    display: inline-flex;
    flex: 0 0 auto;
    inline-size: 16px;
    block-size: 16px;
  }

  :global(.gutter-line--active) {
    color: var(--color-text-primary);
    font-weight: var(--weight-semibold);
  }

  :global(.gutter-line--finding) {
    color: var(--color-danger);
  }

  :global(.designer__editor) {
    width: 100%;
    height: 100%;
    padding: var(--space-3);
    border: none;
    resize: none;
    font-family: var(--font-mono, monospace);
    font-size: var(--text-sm);
    line-height: var(--designer-line-height);
    white-space: pre;
    overflow-x: auto;
    background-color: var(--color-bg-subtle);
    color: var(--color-text-primary);
  }

  /* The wrapper clips every mark outside the box, so the focus is drawn inside the textarea: an
     outline at a negative offset, whose colour forced colours repaint in the system colour. */
  :global(.designer__editor):focus-visible {
    outline: 2px solid var(--color-brand);
    outline-offset: -2px;
  }

  .designer__structure {
    grid-area: structure;
    padding: var(--space-3);
    background-color: var(--color-bg-surface);
  }

  .designer__structure-title {
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    letter-spacing: 0.05em;
    color: var(--color-text-secondary);
    margin-bottom: var(--space-2);
  }

  .designer__structure-stale {
    margin: 0;
    color: var(--color-attention-text);
    font-size: var(--text-sm);
  }

  .designer__flow {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .designer__flow-head {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
  }

  .designer__structure-empty {
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  .frontmatter {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    padding-bottom: var(--space-3);
    margin-bottom: var(--space-3);
    border-bottom: 1px solid var(--color-border);
  }

  .frontmatter__icon {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    min-width: 0;
  }

  /* A value that cannot be changed is text under its label, never a field. */
  .frontmatter__fact {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    margin: 0;
  }

  .frontmatter__fact-label {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .frontmatter__fact-value {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-primary);
    overflow-wrap: anywhere;
  }

  .frontmatter__author-ask {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    padding: var(--space-2);
    border: 1px solid var(--color-attention);
    border-radius: var(--radius-sm);
    background-color: var(--color-attention-subtle);
    margin-bottom: var(--space-2);
  }

  .frontmatter__interface {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .frontmatter__interface-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    font-size: var(--text-xs);
  }

  .frontmatter__interface-row :global(textarea) {
    flex: 1;
    min-inline-size: 8rem;
  }

  .frontmatter__interface-text {
    flex: 1;
    min-inline-size: 8rem;
    white-space: pre-wrap;
    overflow-wrap: anywhere;
    color: var(--color-text-secondary);
  }

  .frontmatter__finding {
    color: var(--color-danger);
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
  }

  .frontmatter__written {
    margin: var(--space-1) 0 0 0;
  }

  .frontmatter__missing {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding-bottom: var(--space-3);
    margin-bottom: var(--space-3);
    border-bottom: 1px solid var(--color-border);
  }

  /* The composed process stands inside the validation band, which limits and scrolls it. */
  .designer__preview {
    margin-block-start: var(--space-2);
    padding-block-start: var(--space-2);
    border-block-start: 1px solid var(--color-border);
  }

  .designer__preview-head {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
    margin-bottom: var(--space-2);
  }

  .designer__preview-head :global(.field) {
    inline-size: auto;
    min-inline-size: 12rem;
  }

  .designer__preview-title {
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
  }

  .designer__preview-left-out {
    margin-top: var(--space-3);
    padding-top: var(--space-2);
    border-top: 1px solid var(--color-border);
  }

  .designer__preview-subtitle {
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
    margin: 0 0 var(--space-1) 0;
  }

  .designer__preview-left-out-list {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .designer__diff {
    display: flex;
    flex-direction: column;
    border: 1px solid var(--color-border);
    border-radius: var(--radius-sm);
    overflow: auto;
    max-height: 50vh;
    font-family: var(--font-mono, monospace);
    font-size: var(--text-xs);
  }

  .diff-row {
    display: grid;
    grid-template-columns: 1rem 3rem 1fr 3rem 1fr;
    gap: var(--space-2);
    padding: 0 var(--space-2);
    white-space: pre;
  }

  .diff-kind {
    color: var(--color-text-secondary);
    font-weight: var(--weight-semibold);
    text-align: center;
  }

  .diff-row--add {
    background-color: var(--color-success-subtle);
  }

  .diff-row--remove {
    background-color: var(--color-danger-subtle);
  }

  .diff-row--change {
    background-color: var(--color-attention-subtle);
  }

  .diff-no {
    color: var(--color-text-muted);
    text-align: right;
  }

  .diff-line {
    margin: 0;
    overflow-wrap: anywhere;
    white-space: pre-wrap;
  }

  .designer__landing {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    font-size: var(--text-sm);
  }

  .designer__landing-step {
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  /* The container holds the text and the 22.5rem structure pane side by side; the panel stays a drawer. */
  @container designer (min-width: 45rem) {
    .designer__workspace {
      grid-template-columns: minmax(20rem, 1fr) 22.5rem;
      grid-template-areas: 'text structure';
      grid-template-rows: minmax(0, 1fr);
      overflow: hidden;
    }

    .designer__structure {
      overflow-y: auto;
    }
  }

  /* Below 64rem the left panel is a drawer over the text, opened from the text pane's head. */
  @container designer (max-width: 63.99rem) {
    .designer__panel {
      display: none;
    }

    .designer__panel--drawer-open {
      position: absolute;
      inset-block: 0;
      inset-inline-start: 0;
      display: flex;
      inline-size: min(17rem, 90%);
      z-index: var(--layer-sticky);
      box-shadow: var(--shadow-2);
    }
  }

  /* From 64rem the panel stands beside the text and the 26.25rem flow pane as the third column. */
  @container designer (min-width: 64rem) {
    .designer__workspace {
      grid-template-columns: 17rem minmax(20rem, 1fr) 26.25rem;
      grid-template-areas: 'units text structure';
      grid-template-rows: minmax(0, 1fr);
    }

    /* The opener is a button of the app, whose own `display` is one class and its scope: the
       pane's head beside the opener's class outweighs it, so the opener is gone where the panel
       stands beside the text. */
    .designer__text-head :global(.designer__panel-open) {
      display: none;
    }
  }

  @media (max-width: 767px) {
    .designer__head {
      flex-direction: column;
      align-items: stretch;
      gap: var(--space-2);
      padding: var(--space-2) var(--space-3);
    }

    .designer__head-left {
      align-items: baseline;
    }

    .designer__head-right {
      flex-wrap: nowrap;
      inline-size: 100%;
    }

    .designer__head-right :global(.field) {
      flex: 1 1 auto;
      min-inline-size: 0;
      min-width: 0;
    }

    :global(.designer__panel-open) {
      min-block-size: 44px;
      min-inline-size: 44px;
    }

    /* The drawer is the list of units over the whole width. */
    .designer__panel--drawer-open {
      inline-size: 100%;
    }

    .designer__drawer-head {
      display: flex;
      flex: 0 0 auto;
      justify-content: flex-end;
    }

    .designer__intake {
      padding: var(--space-2) var(--space-3);
    }

    .diff-row {
      grid-template-columns: 1rem 2rem 1fr;
    }

    .diff-no--right,
    .diff-line--right {
      display: none;
    }
  }
</style>
