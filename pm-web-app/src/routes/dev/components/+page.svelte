<script lang="ts">
  import { onMount } from 'svelte';
  import { t } from '../../../lib/i18n';
  import {
    apiClient,
    type BuilderCheckRecord,
    type OutlineDeliverableRecord,
    type OutlineRecord,
    type PlanIntentRecord,
  } from '../../../lib/api/client';
  import ActionBar from '../../../lib/components/ActionBar.svelte';
  import RowMenu from '../../../lib/components/RowMenu.svelte';
  import Button from '../../../lib/components/Button.svelte';
  import Card from '../../../lib/components/Card.svelte';
  import Chip from '../../../lib/components/Chip.svelte';
  import CountBadge from '../../../lib/components/CountBadge.svelte';
  import IconButton from '../../../lib/components/IconButton.svelte';
  import KeyValueList from '../../../lib/components/KeyValueList.svelte';
  import Breadcrumb from '../../../lib/components/Breadcrumb.svelte';
  import AttentionStrip from '../../../lib/components/AttentionStrip.svelte';
  import Dialog from '../../../lib/components/Dialog.svelte';
  import StatusLabel from '../../../lib/components/StatusLabel.svelte';
  import Tabs from '../../../lib/components/Tabs.svelte';
  import Toast from '../../../lib/components/Toast.svelte';
  import DataTable from '../../../lib/components/DataTable.svelte';
  import EmptyState from '../../../lib/components/EmptyState.svelte';
  import ErrorState from '../../../lib/components/ErrorState.svelte';
  import MascotFigure from '../../../lib/components/MascotFigure.svelte';
  import Skeleton from '../../../lib/components/Skeleton.svelte';
  import WaitingMark from '../../../lib/components/WaitingMark.svelte';
  import KindMark, { KIND_ICONS, type Kind } from '../../../lib/components/KindMark.svelte';
  import ProjectMark, {
    type EpicMarkData,
    type IdentityHue,
    type Mark,
    type MarkSize,
  } from '../../../lib/components/ProjectMark.svelte';
  import EpicMark from '../../../lib/components/EpicMark.svelte';
  import Link from '../../../lib/components/Link.svelte';
  import ExternalLink from '../../../lib/components/ExternalLink.svelte';
  import PrChip from '../../../lib/components/PrChip.svelte';
  import RowLink from '../../../lib/components/RowLink.svelte';
  import PhaseLabel, { PHASES } from '../../../lib/components/PhaseLabel.svelte';
  import Marker, { MARKERS } from '../../../lib/components/Marker.svelte';
  import ReasonBadge, { REASONS } from '../../../lib/components/ReasonBadge.svelte';
  import Compose from '../../../lib/components/Compose.svelte';
  import FormStatus from '../../../lib/components/FormStatus.svelte';
  import ActMenu from '../../../lib/components/ActMenu.svelte';
  import SegmentedControl from '../../../lib/components/SegmentedControl.svelte';
  import FlowRail from '../../../lib/components/FlowRail.svelte';
  import OutlineTree from '../../../lib/components/OutlineTree.svelte';
  import Toggle from '../../../lib/components/Toggle.svelte';
  import PlanIntentPanel from '../../../lib/components/PlanIntentPanel.svelte';
  import OutlinePanel from '../../../lib/components/OutlinePanel.svelte';
  import BuilderCheckList from '../../../lib/components/BuilderCheckList.svelte';
  import EpicIntentPanel from '../../../lib/components/EpicIntentPanel.svelte';
  import { refreshesIntentView } from '../../../lib/components/intentEvents';
  import ColumnEngineFixture from '../../../lib/dev/ColumnEngineFixture.svelte';
  import ChatFixture from '../../../lib/dev/ChatFixture.svelte';
  import VoiceFixture from '../../../lib/dev/VoiceFixture.svelte';
  import DemoFormFixture from '../../../lib/dev/DemoFormFixture.svelte';
  import EscapingKeyForm from '../../../lib/dev/EscapingKeyForm.svelte';
  import TextField from '../../../lib/components/TextField.svelte';
  import TextArea from '../../../lib/components/TextArea.svelte';
  import NumberField from '../../../lib/components/NumberField.svelte';
  import SecretField from '../../../lib/components/SecretField.svelte';
  import CodeField from '../../../lib/components/CodeField.svelte';
  import SelectField from '../../../lib/components/SelectField.svelte';
  import RadioGroup from '../../../lib/components/RadioGroup.svelte';
  import CheckField from '../../../lib/components/CheckField.svelte';
  import CheckGroup from '../../../lib/components/CheckGroup.svelte';
  import ConfirmDialog from '../../../lib/components/ConfirmDialog.svelte';
  import Field from '../../../lib/components/Field.svelte';
  import FieldError from '../../../lib/components/FieldError.svelte';
  import FilterInput from '../../../lib/components/FilterInput.svelte';
  import EvidenceView from '../../../lib/components/EvidenceView.svelte';
  import Icon from '../../../lib/components/Icon.svelte';
  import Spinner from '../../../lib/components/Spinner.svelte';
  import BrandMark from '../../../lib/components/BrandMark.svelte';
  import StepBar from '../../../lib/components/StepBar.svelte';
  import ObjectPage from '../../../lib/templates/ObjectPage.svelte';
  import WizardPage from '../../../lib/templates/WizardPage.svelte';
  import DashboardPage from '../../../lib/templates/DashboardPage.svelte';
  import { LAYER_TOKENS } from '../../../styles/layers';

  /**
   * The development page (VD-P-05, VD-S-03): every control of design system v2, in both themes.
   *
   * It is a fixture, not a view: the route exists only in development (see
   * `lib/dev/devRouteExclusion.ts`), and it draws the components with the same catalogue copy a
   * view uses, so a label that reads badly shows up here first. Each theme is a `data-theme` block,
   * which carries its own tokens, so both are visible at once.
   */

  /** The two themes the page draws, in the order it draws them. */
  const THEMES = ['light', 'dark'] as const;

  /** The four `Button` variants of VD-P-05. */
  const VARIANTS = ['primary', 'secondary', 'ghost', 'danger'] as const;

  /** The three `Button` sizes. */
  const SIZES = ['sm', 'md', 'lg'] as const;

  /** An id, as a chip carries one; a fixture value, not a runtime one. */
  const CHIP_VALUE = 'plan-marshall/relay@36e3fc5c';

  /** The six acts the bar gets: one primary, three secondary, two in the overflow. */
  $: acts = [
    { id: 'save', label: $t('common.action.save') },
    { id: 'cancel', label: $t('common.action.cancel') },
    { id: 'copy', label: $t('web.common.copy'), advisory: $t('web.common.copy.title') },
    { id: 'back', label: $t('common.action.back'), advisory: $t('common.action.back.title') },
    {
      id: 'archive',
      label: $t('control.epic.archive'),
      disabled: true,
      disabledReason: $t('dev.disabled_reason'),
    },
    { id: 'retry', label: $t('common.action.retry') },
  ];

  /** The sample actions for the row menu fixture. */
  $: rowMenuItems = [
    { id: 'mark-read', label: $t('report.action.mark_read') },
    { id: 'copy', label: $t('web.common.copy'), onclick: () => {} },
    {
      id: 'archive',
      label: $t('control.epic.archive'),
      disabled: true,
      title: $t('dev.disabled_reason'),
    },
  ];

  /** The runtime figures of the card fixture, as a view would read them. */
  $: runtimeFacts = [
    { label: $t('dev.key_value.status'), value: $t('state.plan.running') },
    { label: $t('dev.key_value.duration'), value: $t('dev.key_value.duration_value') },
    { label: $t('dev.key_value.tokens'), value: $t('dev.key_value.tokens_value') },
  ];

  /** The tab the fixture shows as selected, one per theme, so each list answers its own keyboard. */
  let activeTabs: Record<string, string> = {};

  /** The fixture nodes of the flow rail, as a view builds them. */
  $: flowNodes = [
    {
      id: 'init',
      label: $t('plan.node.kind.phase'),
      iconId: 'phase.init',
      status: {
        glyph: 'state.check',
        tone: 'success' as const,
        label: $t('plan.node.state.done'),
        bar: 'success' as const,
      },
    },
    {
      id: 'execute',
      label: $t('plan.node.state.running'),
      iconId: 'phase.execute',
      status: {
        glyph: 'act.start',
        tone: 'running' as const,
        label: $t('plan.node.state.running'),
        bar: 'running' as const,
      },
      opens: true,
    },
  ];

  /** The fixture rows of the outline tree. */
  $: outlineRows = [
    {
      id: 'init',
      label: $t('plan.node.kind.phase'),
      iconId: 'phase.init',
      glyph: 'state.check',
      secondary: $t('plan.node.state.done'),
      children: [
        {
          id: 'task',
          label: 'TASK-001',
          status: { tone: 'success' as const, label: $t('plan.node.state.done') },
        },
      ],
    },
  ];

  const LAYERS = LAYER_TOKENS;

  let segmentedValue: Record<string, string> = { light: 'all', dark: 'all' };
  let togglePressed: Record<string, boolean> = { light: false, dark: true };
  let actMenuDownOpen: Record<string, boolean> = { light: true, dark: true };
  let actMenuUpOpen: Record<string, boolean> = { light: true, dark: true };
  let actMenuDownTrigger: Record<string, HTMLButtonElement | null> = { light: null, dark: null };
  let actMenuUpTrigger: Record<string, HTMLButtonElement | null> = { light: null, dark: null };

  $: segmentedOptions = [
    { id: 'all', label: $t('dev.segmented.all') },
    { id: 'active', label: $t('dev.segmented.active') },
    { id: 'completed', label: $t('dev.segmented.completed') },
  ];

  $: actMenuActs = [
    { id: 'copy', label: $t('web.common.copy'), icon: 'act.copy', onAct: () => {} },
    { id: 'save', label: $t('common.action.save'), icon: 'act.save', onAct: () => {} },
    {
      id: 'archive',
      label: $t('control.epic.archive'),
      disabled: true,
      disabledReason: $t('dev.disabled_reason'),
      onAct: () => {},
    },
  ];

  /** The tabs of the fixture: one count that waits for the operator, one that does not. */
  $: tabs = [
    {
      id: 'open',
      label: $t('dev.tabs.open'),
      count: 2,
      countLabel: $t('dev.badge.needs_you', { count: 2 }),
      attention: true,
    },
    { id: 'done', label: $t('dev.tabs.done') },
    {
      id: 'failed',
      label: $t('dev.tabs.failed'),
      count: 1,
      countLabel: $t('dev.badge.needs_you', { count: 1 }),
    },
  ];

  /** The trail of the fixture: two links and the page a person stands on. */
  $: trail = [
    { label: $t('dev.breadcrumb.projects'), href: '/projects' },
    { label: CHIP_VALUE, href: '/projects/relay', id: true },
    { label: $t('dev.breadcrumb.plan') },
  ];

  /** Which theme's danger dialog is open, one flag per theme so each shows in its own colour. */
  let openDialogs: Record<string, boolean> = {};

  /** Which theme's confirm dialog is open. */
  let openConfirmDialogs: Record<string, boolean> = {};

  /** Which theme's toast is on screen. */
  let openToasts: Record<string, boolean> = {};

  /** What the danger act of the fixture costs. */
  $: dialogConsequences = [
    $t('dev.dialog.consequence.drafts'),
    $t('dev.dialog.consequence.lessons'),
  ];

  /** The columns of the data-table fixture: a text column, a state column and a number column. */
  $: tableColumns = [
    { id: 'plan', header: $t('dev.table.column.plan'), width: '14rem' },
    { id: 'state', header: $t('dev.table.column.state'), width: '7rem' },
    { id: 'tokens', header: $t('dev.table.column.tokens'), width: '6rem', numeric: true },
  ];

  /** The rows of the data-table fixture, with an already-formatted number in the last column. */
  $: tableRows = [
    {
      id: '31',
      cells: {
        plan: $t('dev.table.plan.core'),
        state: $t('state.task.done'),
        tokens: '931k',
      },
    },
    {
      id: '35',
      cells: {
        plan: $t('dev.table.plan.data'),
        state: $t('state.plan.running'),
        tokens: '38k',
      },
    },
  ];

  /** The four skeleton shapes of the fixture, in the order VD-P-05 names them. */
  const SKELETON_SHAPES = ['row', 'card', 'table', 'figure'] as const;

  /** The kinds of the closed set, in the order `KindMark` declares them. */
  const KINDS = Object.keys(KIND_ICONS) as Kind[];

  /** The ten identity hues of components-identity.adoc, in the spec's order. */
  const IDENTITY_HUES: readonly IdentityHue[] = [
    'indigo',
    'ocean',
    'lagoon',
    'pine',
    'moss',
    'ochre',
    'rust',
    'brick',
    'plum',
    'slate',
  ];

  /** The six epic tones of every hue. */
  const IDENTITY_TONES = [1, 2, 3, 4, 5, 6] as const;

  /** The four delivered mark sizes. */
  const MARK_SIZES: readonly MarkSize[] = [20, 24, 32, 48];

  /** The project mark fixture: the first edge of the scheme, letters only. */
  const PROJECT_MARK: Mark = { hue: 'indigo', letters: 'CL' };

  /** The epic mark fixture: the stacked tile with the first tone of the project's hue. */
  const EPIC_MARK: EpicMarkData = { hue: 'indigo', letters: 'RH', tone: 1 };

  /** A letters mark of another hue, to read the contrast beside a glyph mark. */
  const LETTER_MARK: Mark = { hue: 'brick', letters: 'BH' };

  /** A glyph mark: the chosen glyph replaces the letters, the letters stay the name. */
  const GLYPH_MARK: Mark = { hue: 'moss', letters: 'MC', glyph: 'feather' };

  /**
   * The six grounds a kind icon stands on (components-tags.adoc, The Three Kind Tints), each with
   * the catalogue key of its name; every key is a literal, so the catalogue guard checks it.
   */
  const GROUNDS = [
    { id: 'app', key: 'dev.ground.app' },
    { id: 'surface', key: 'dev.ground.surface' },
    { id: 'raised', key: 'dev.ground.raised' },
    { id: 'subtle', key: 'dev.ground.subtle' },
    { id: 'rail', key: 'dev.ground.rail' },
    { id: 'brand-subtle', key: 'dev.ground.brand_subtle' },
  ] as const;

  /** The address of the external-link fixture; a fixture value, not a runtime one. */
  const EXTERNAL_HREF = 'https://example.org/docs';

  /** The pull request of the chip fixture. */
  const PR_NUMBER = 214;

  /** The address of the chip fixture's pull request. */
  const PR_HREF = `https://github.com/plan-marshall/pm-mcp-clients/pull/${PR_NUMBER}`;

  /** The character limit the counter of the compose fixture names. */
  const COMPOSE_LIMIT = 4000;

  /** The three tones of the form result line, each with the catalogue key of its sentence. */
  const FORM_STATUSES = [
    { tone: 'neutral', key: 'dev.form_status.neutral' },
    { tone: 'success', key: 'dev.form_status.success' },
    { tone: 'danger', key: 'dev.form_status.danger' },
  ] as const;

  /**
   * The plan whose intent and outline the fixture shows. The mock runtime serves its records for any
   * id (it answers from the `fix-relay` fixture), so the fixture reads the one the design's sketches
   * name through the real client.
   */
  const INTENT_PLAN_ID = 'fix-relay';

  /**
   * The epic whose intent the fixture shows, read through the real client from the scenario's
   * fixture, so the epic panel walks the runtime's own record.
   */
  const INTENT_EPIC_ID = 'relay-hardening';

  /** The builder check the fixture shows, read from the plan's own record. */
  let builderCheck: BuilderCheckRecord | null = null;

  /** The intent and outline the fixture's panels draw, read once for both. */
  let intentRecord: PlanIntentRecord | null = null;
  let outlineRecord: OutlineRecord | null = null;

  /** The outline's deliverables, so a criterion names them by number and title. */
  let deliverables: OutlineDeliverableRecord[] = [];

  /** The fixture read that owns the records; a superseded answer never writes them. */
  let fixtureRequest = 0;

  /** @returns the plan's record and outline as the fixture's own parts read them */
  async function readFixtureData(): Promise<void> {
    const request = ++fixtureRequest;
    try {
      const record = await apiClient.getPlanIntent(INTENT_PLAN_ID);
      if (request === fixtureRequest) {
        intentRecord = record;
        builderCheck = record?.builder_check ?? null;
      }
    } catch {
      // The records stay: a failed refresh keeps the last successful read.
    }
    try {
      const outline = await apiClient.getPlanOutline(INTENT_PLAN_ID);
      if (request === fixtureRequest) {
        outlineRecord = outline;
        deliverables = outline?.deliverables ?? [];
      }
    } catch {
      // The outline stays on screen.
    }
  }

  onMount(() => {
    void readFixtureData();
    // The panels read their own records on the same events; the fixture's own parts follow, so the
    // builder check and the criterion titles never lag behind the record on screen.
    const unsubscribe = apiClient.subscribeEvents((event, data) => {
      if (refreshesIntentView(event, data, INTENT_PLAN_ID)) {
        void readFixtureData();
      }
    });
    return unsubscribe;
  });

  /** @param number the deliverable's number @returns the address of its row in this fixture */
  function deliverableHref(theme: string, number: number): string {
    return `/dev/components#${theme}-deliverable-${number}`;
  }

  /** @param criterionId the criterion's id @returns the address of its row in this fixture */
  function criterionHref(theme: string, criterionId: string): string {
    return `/dev/components#${theme}-criterion-${criterionId}`;
  }
</script>

<div class="dev">
  <BrandMark size={28} />
  <h1 class="dev__title">{$t('dev.components.title')}</h1>
  <p class="dev__intro">{$t('dev.components.intro')}</p>

  {#each THEMES as theme (theme)}
    <section class="dev__theme" data-theme={theme} aria-label={$t(`dev.theme.${theme}`)}>
      <h2 class="dev__theme-title">{$t(`dev.theme.${theme}`)}</h2>

      <h3 class="dev__section-title">{$t('dev.section.buttons')}</h3>
      {#each VARIANTS as variant (variant)}
        <div class="dev__row">
          {#each SIZES as size (size)}
            <Button {variant} {size}>{$t(`dev.variant.${variant}`)} {$t(`dev.size.${size}`)}</Button
            >
          {/each}
        </div>
      {/each}
      <div class="dev__row">
        <Button variant="secondary" icon="act.copy">{$t('web.common.copy')}</Button>
        <Button variant="primary" loading>{$t('common.action.save')}</Button>
        <Button variant="primary" disabled disabledReason={$t('dev.disabled_reason')}>
          {$t('common.action.save')}
        </Button>
      </div>

      <h3 class="dev__section-title">{$t('dev.section.icons')}</h3>
      <div class="dev__row">
        <Icon name="act.copy" size={20} />
        <IconButton
          icon="act.copy"
          label={$t('web.common.copy')}
          advisory={$t('web.common.copy.title')}
        />
        <IconButton
          icon="act.more"
          label={$t('web.common.more')}
          advisory={$t('web.common.more.title')}
        />
        <IconButton
          icon="act.back"
          label={$t('common.action.back')}
          advisory={$t('common.action.back.title')}
        />
        <IconButton
          icon="act.copy"
          size="sm"
          label={$t('web.common.copy')}
          advisory={$t('web.common.copy.title')}
        />
        <IconButton
          icon="act.copy"
          size="lg"
          label={$t('web.common.copy')}
          advisory={$t('web.common.copy.title')}
        />
      </div>

      <h3 class="dev__section-title">{$t('dev.section.status')}</h3>
      <div class="dev__row">
        <StatusLabel tone="running" label={$t('state.plan.running')} />
        <StatusLabel tone="attention" label={$t('state.plan.waiting_for_you')} />
        <StatusLabel tone="neutral" label={$t('state.plan.held')} />
        <StatusLabel tone="danger" label={$t('state.task.failed')} />
        <StatusLabel tone="success" label={$t('state.task.done')} />
      </div>
      <div class="dev__row">
        <CountBadge count={3} />
        <CountBadge count={2} attention label={$t('dev.badge.needs_you', { count: 2 })} />
        <Chip value={CHIP_VALUE} />
      </div>

      <h3 class="dev__section-title">{$t('dev.section.action_bar')}</h3>
      <ActionBar {acts} onAct={() => {}} />

      <h3 class="dev__section-title">{$t('dev.section.row_menu')}</h3>
      <div class="dev__row dev__row--end" data-testid={`row-menu-fixture-${theme}`}>
        <RowMenu
          items={rowMenuItems}
          label="{$t('dev.section.row_menu')} ({$t('web.common.more')}, {$t(`dev.theme.${theme}`)})"
        />
        <RowMenu
          items={rowMenuItems}
          label="{$t('dev.section.row_menu')} ({$t('report.action.mark_read')}, {$t(
            `dev.theme.${theme}`,
          )})"
        />
      </div>

      <h3 class="dev__section-title">{$t('dev.section.cards')}</h3>
      <div class="dev__grid">
        <Card title={$t('dev.card.runtime')} titleLevel={3}>
          <svelte:fragment slot="actions">
            <Button variant="ghost" size="sm">{$t('web.common.copy')}</Button>
          </svelte:fragment>
          <KeyValueList items={runtimeFacts} />
        </Card>
        <Card title={$t('dev.card.plain')} titleLevel={3}>
          <p class="dev__note">{$t('dev.card.body')}</p>
        </Card>
        <Card title={$t('dev.card.nested')} titleLevel={3}>
          <KeyValueList items={runtimeFacts} />
          <Card title={$t('dev.card.nested_part')}>
            <p class="dev__note">{$t('dev.card.body')}</p>
          </Card>
        </Card>
      </div>

      <h3 class="dev__section-title">{$t('dev.section.flow')}</h3>
      <div class="dev__grid">
        <FlowRail
          nodes={flowNodes}
          label={$t('designer.flow.name', { unit: $t('designer.pane.structure') })}
        />
        <OutlineTree rows={outlineRows} label={$t('designer.view.outline')} selectedId="init" />
      </div>

      <h3 class="dev__section-title">{$t('dev.section.key_values')}</h3>
      <Card title={$t('dev.key_value.title')} titleLevel={3}>
        <KeyValueList items={runtimeFacts} />
      </Card>

      <h3 class="dev__section-title">{$t('dev.section.tabs')}</h3>
      <Tabs
        {tabs}
        label={$t('dev.tabs.label')}
        active={activeTabs[theme] ?? 'open'}
        onSelect={(id) => (activeTabs = { ...activeTabs, [theme]: id })}
      />

      <h3 class="dev__section-title">{$t('dev.section.breadcrumb')}</h3>
      <Breadcrumb crumbs={trail} label={$t('dev.breadcrumb.label')} />

      <h3 class="dev__section-title">{$t('dev.section.dialog')}</h3>
      <div class="dev__row">
        <Button variant="danger" on:click={() => (openDialogs = { ...openDialogs, [theme]: true })}>
          {$t('dev.dialog.open')}
        </Button>
      </div>
      <Dialog
        open={openDialogs[theme] ?? false}
        danger
        title={$t('dev.dialog.title')}
        consequences={dialogConsequences}
        onClose={() => (openDialogs = { ...openDialogs, [theme]: false })}
      >
        <p class="dev__note">{$t('dev.dialog.body')}</p>
        <svelte:fragment slot="footer">
          <Button
            variant="ghost"
            on:click={() => (openDialogs = { ...openDialogs, [theme]: false })}
          >
            {$t('common.action.cancel')}
          </Button>
          <Button
            variant="danger"
            on:click={() => (openDialogs = { ...openDialogs, [theme]: false })}
          >
            {$t('dev.dialog.confirm')}
          </Button>
        </svelte:fragment>
      </Dialog>
      <div class="dev__row">
        <Button
          variant="secondary"
          on:click={() => (openConfirmDialogs = { ...openConfirmDialogs, [theme]: true })}
        >
          {$t('dev.dialog.open')}
        </Button>
      </div>
      <ConfirmDialog
        open={openConfirmDialogs[theme] ?? false}
        title={$t('dev.dialog.title')}
        consequences={dialogConsequences}
        actionLabel={$t('dev.dialog.confirm')}
        cancelLabel={$t('common.action.cancel')}
        onConfirm={() => (openConfirmDialogs = { ...openConfirmDialogs, [theme]: false })}
        onClose={() => (openConfirmDialogs = { ...openConfirmDialogs, [theme]: false })}
      />

      <h3 class="dev__section-title">{$t('dev.section.toast')}</h3>
      <div class="dev__row">
        <Button
          variant="secondary"
          on:click={() => (openToasts = { ...openToasts, [theme]: true })}
        >
          {$t('dev.toast.show')}
        </Button>
      </div>
      <Toast
        open={openToasts[theme] ?? false}
        message={$t('dev.toast.message')}
        actionLabel={$t('dev.toast.act')}
        onAction={() => (openToasts = { ...openToasts, [theme]: false })}
        onDismiss={() => (openToasts = { ...openToasts, [theme]: false })}
      />

      <h3 class="dev__section-title">{$t('dev.section.attention')}</h3>
      <AttentionStrip
        message={$t('dev.attention.message')}
        actionLabel={$t('dev.attention.act')}
        onAct={() => {}}
      />

      <h3 class="dev__section-title">{$t('dev.section.data_table')}</h3>
      <DataTable
        columns={tableColumns}
        rows={tableRows}
        label={$t('dev.table.label')}
        menuLabel={$t('dev.table.menu')}
        onMenu={() => {}}
      />

      <h3 class="dev__section-title">{$t('dev.section.data_table_compact')}</h3>
      <DataTable
        columns={tableColumns}
        rows={tableRows}
        label={$t('dev.table.label_compact')}
        menuLabel={$t('dev.table.menu')}
        compact
        onMenu={() => {}}
      />

      <h3 class="dev__section-title">{$t('dev.section.data_table_empty')}</h3>
      <DataTable columns={tableColumns} rows={[]} label={$t('dev.table.label_empty')}>
        <svelte:fragment slot="empty">
          <EmptyState
            testid="empty-state-table"
            icon="kind.plan"
            title={$t('dev.empty.title')}
            message={$t('dev.empty.message')}
            actionLabel={$t('dev.empty.act')}
            onAct={() => {}}
          />
        </svelte:fragment>
      </DataTable>

      <h3 class="dev__section-title">{$t('dev.section.empty_states')}</h3>
      <div class="dev__grid">
        <EmptyState
          testid="empty-state-calm"
          mascot="all-clear"
          title={$t('dev.empty.title')}
          message={$t('dev.empty.message')}
          actionLabel={$t('dev.empty.act')}
          onAct={() => {}}
        />
        <EmptyState
          testid="empty-state-icon"
          icon="kind.lesson"
          title={$t('dev.empty.icon_title')}
          message={$t('dev.empty.icon_message')}
        />
        <ErrorState
          code={$t('dev.error.code')}
          actionLabel={$t('dev.error.act')}
          onAct={() => {}}
        />
        <Card>
          <EvidenceView evidence={{ endpoints: '/api/v1', waiver_gate: 'coverage' }} />
        </Card>
      </div>

      <h3 class="dev__section-title">{$t('dev.section.skeleton')}</h3>
      <div class="dev__grid">
        {#each SKELETON_SHAPES as shape (shape)}
          <Skeleton {shape} rows={3} label={$t('dev.skeleton.label')} />
        {/each}
      </div>

      <h3 class="dev__section-title">{$t('dev.section.brand')}</h3>
      <div class="dev__row">
        <WaitingMark label={$t('dev.waiting.label')} />
        <Spinner label={$t('state.plan.running')} />
      </div>
      <div class="dev__row">
        <StepBar activeStep={2} completedSteps={[1]} />
      </div>
      <div class="dev__row">
        <MascotFigure pose="welcome" crop="full" height={200} />
        <MascotFigure pose="all-clear" crop="bust" height={140} />
      </div>

      <h3 class="dev__section-title">{$t('dev.section.kinds')}</h3>
      <div class="dev__grounds">
        {#each GROUNDS as ground (ground.id)}
          <div class="dev__ground dev__ground--{ground.id}" data-ground={ground.id}>
            <span class="dev__ground-name">{$t(ground.key)}</span>
            <div class="dev__row">
              {#each KINDS as kind (kind)}
                <KindMark {kind} />
              {/each}
            </div>
            <div class="dev__row">
              {#each KINDS as kind (kind)}
                <KindMark {kind} wordHidden />
              {/each}
            </div>
          </div>
        {/each}
      </div>
      <div class="dev__identity" data-testid="identity-marks">
        <div class="dev__row" data-testid="identity-mark-sizes">
          {#each MARK_SIZES as size (size)}
            <ProjectMark mark={PROJECT_MARK} {size} />
            <EpicMark mark={EPIC_MARK} project={PROJECT_MARK} {size} />
          {/each}
        </div>
        <div class="dev__row" data-testid="identity-mark-choices">
          <ProjectMark mark={LETTER_MARK} size={32} />
          <ProjectMark mark={GLYPH_MARK} size={32} />
          <span class="dev__identity-favicon" data-testid="identity-favicon">
            <img src="/identity-mark-favicon.svg" alt="" width="16" height="16" />
            <span>[CL]</span>
          </span>
        </div>
        {#each IDENTITY_HUES as hue (hue)}
          <div class="dev__row dev__identity-hue" data-hue={hue}>
            <ProjectMark mark={{ hue, letters: 'ID' }} size={20} />
            {#each IDENTITY_TONES as tone (tone)}
              <EpicMark
                mark={{ hue, letters: 'ID', tone }}
                project={{ hue, letters: 'ID' }}
                size={20}
              />
            {/each}
          </div>
        {/each}
      </div>

      <h3 class="dev__section-title">{$t('dev.section.links')}</h3>
      <div class="dev__row">
        <Link href="/settings" label={$t('web.frame.settings')} />
        <Link href="/projects" label={$t('dev.empty.act')} look="button" />
        <Link href="/projects/relay" label={$t('dev.breadcrumb.projects')} look="chip" />
      </div>
      <p class="dev__note">
        {$t('dev.link.sentence')}
        <ExternalLink href={EXTERNAL_HREF} label={$t('dev.link.external')} />
      </p>
      <div class="dev__row">
        <PrChip number={PR_NUMBER} href={PR_HREF} />
        <PrChip number={PR_NUMBER} />
      </div>

      <h3 class="dev__section-title">{$t('dev.section.compose')}</h3>
      {#snippet composeTools()}
        <IconButton
          icon="act.copy"
          size="sm"
          label={$t('web.common.copy')}
          advisory={$t('web.common.copy.title')}
        />
      {/snippet}
      {#snippet composeFooter()}
        {$t('dev.compose.counter', { count: 0, limit: COMPOSE_LIMIT })}
      {/snippet}
      <div class="dev__stack" data-testid="compose-fixture">
        <Compose
          label={$t('dev.compose.label')}
          placeholder={$t('dev.compose.placeholder')}
          sendLabel={$t('dev.compose.send')}
          onsend={() => {}}
        />
        <Compose
          label={$t('dev.compose.label_running')}
          sendLabel={$t('dev.compose.send')}
          stop={{ label: $t('dev.compose.stop'), onstop: () => {} }}
          onsend={() => {}}
        />
        <Compose
          label={$t('dev.compose.label_tools')}
          sendLabel={$t('dev.compose.send')}
          disabled
          disabledReason={$t('dev.compose.empty_reason')}
          tools={composeTools}
          footer={composeFooter}
          onsend={() => {}}
        />
      </div>

      <h3 class="dev__section-title">{$t('dev.section.form_status')}</h3>
      <div class="dev__stack" data-testid="form-status-fixture">
        {#each FORM_STATUSES as status (status.tone)}
          <FormStatus tone={status.tone} message={$t(status.key)} />
        {/each}
      </div>

      <h3 class="dev__section-title">{$t('dev.section.row_link')}</h3>
      <div class="dev__rows">
        <RowLink href="/plans/fix-relay" title={$t('dev.row_link.title')}>
          {#snippet kind()}<KindMark kind="plan" />{/snippet}
          {#snippet tags()}
            <PhaseLabel phase="execute" />
            <StatusLabel tone="running" label={$t('state.plan.running')} />
          {/snippet}
          {#snippet acts()}
            <Chip value={CHIP_VALUE} />
            <IconButton icon="act.favourite" label={$t('dev.row_link.favourite')} />
            <RowMenu
              items={rowMenuItems}
              label="{$t('dev.row_link.menu')} ({$t(`dev.theme.${theme}`)})"
            />
          {/snippet}
        </RowLink>
        <RowLink href="/plans/fix-relay" title={$t('dev.row_link.plain')} />
        <RowLink href="/plans/fix-relay" title={$t('dev.row_link.current')} current>
          {#snippet kind()}<KindMark kind="plan" />{/snippet}
          {#snippet tags()}<StatusLabel tone="success" label={$t('state.task.done')} />{/snippet}
        </RowLink>
      </div>

      <h3 class="dev__section-title">{$t('dev.section.reason_badge')}</h3>
      <div class="dev__row">
        {#each REASONS as reason (reason)}
          <ReasonBadge {reason} />
        {/each}
        <ReasonBadge reason="decision" count={2} />
        <ReasonBadge reason="landing_failed" />
      </div>

      <h3 class="dev__section-title">{$t('dev.section.phase_label')}</h3>
      <div class="dev__row">
        {#each PHASES as phase (phase)}
          <PhaseLabel {phase} />
        {/each}
        <PhaseLabel phase="execute" role="implement" />
      </div>

      <h3 class="dev__section-title">{$t('dev.section.marker')}</h3>
      <div class="dev__row" data-testid="marker-fixture">
        {#each MARKERS as kind (kind)}
          <Marker {kind} />
        {/each}
      </div>

      <h3 class="dev__section-title">{$t('dev.section.tag_examples')}</h3>
      <RowLink href="/plans/drop-legacy-api" title={$t('dev.examples.title')}>
        {#snippet kind()}<KindMark kind="plan" />{/snippet}
        {#snippet tags()}
          <ReasonBadge reason="decision" />
          <PhaseLabel phase="finalize" />
          <StatusLabel tone="attention" label={$t('state.plan.waiting_for_you')} />
        {/snippet}
        {#snippet acts()}
          <RowMenu
            items={rowMenuItems}
            label="{$t('dev.examples.menu')} ({$t(`dev.theme.${theme}`)})"
          />
        {/snippet}
      </RowLink>

      <h3 class="dev__section-title">{$t('dev.section.segmented_control')}</h3>
      <div class="dev__row">
        <SegmentedControl
          options={segmentedOptions}
          bind:value={segmentedValue[theme]}
          label={$t('dev.section.segmented_control')}
        />
      </div>

      <h3 class="dev__section-title">{$t('dev.section.toggle')}</h3>
      <div class="dev__row" data-testid="toggle-fixture">
        <Toggle
          label="{$t('dev.toggle.label')} (off)"
          icon="act.favourite"
          pressedIcon="act.favourite-on"
          pressed={false}
        />
        <Toggle
          label="{$t('dev.toggle.label')} (on)"
          icon="act.favourite"
          pressedIcon="act.favourite-on"
          pressed={true}
        />
        <Toggle
          label="{$t('dev.toggle.label')} (interactive)"
          icon="act.favourite"
          pressedIcon="act.favourite-on"
          bind:pressed={togglePressed[theme]}
        />
      </div>

      <h3 class="dev__section-title">{$t('dev.section.act_menu')}</h3>
      <div class="dev__row dev__act-menu-fixtures">
        <div class="dev__act-menu-fixture">
          <Button
            variant="secondary"
            size="sm"
            bind:buttonElement={actMenuDownTrigger[theme]}
            onclick={() => {
              actMenuDownOpen[theme] = !actMenuDownOpen[theme];
            }}
          >
            {$t('dev.section.act_menu')} (down)
          </Button>
          <ActMenu
            items={actMenuActs}
            label="{$t('dev.section.act_menu')} (down)"
            triggerElement={actMenuDownTrigger[theme]}
            bind:open={actMenuDownOpen[theme]}
          />
        </div>
        <div class="dev__act-menu-fixture dev__act-menu-fixture--above">
          <Button
            variant="secondary"
            size="sm"
            bind:buttonElement={actMenuUpTrigger[theme]}
            onclick={() => {
              actMenuUpOpen[theme] = !actMenuUpOpen[theme];
            }}
          >
            {$t('dev.section.act_menu')} (upward)
          </Button>
          <ActMenu
            items={actMenuActs}
            label="{$t('dev.section.act_menu')} (upward)"
            above={true}
            triggerElement={actMenuUpTrigger[theme]}
            bind:open={actMenuUpOpen[theme]}
          />
        </div>
      </div>

      <h3 class="dev__section-title">{$t('dev.section.status')} (fixed)</h3>
      <div class="dev__rows">
        <div class="dev__row">
          <StatusLabel tone="success" label={$t('state.task.done')} fixed />
        </div>
        <div class="dev__row">
          <StatusLabel tone="running" label={$t('state.plan.running')} fixed />
        </div>
        <div class="dev__row">
          <StatusLabel tone="attention" label={$t('state.plan.waiting_for_you')} fixed />
        </div>
      </div>

      <h3 class="dev__section-title">{$t('dev.section.layers')}</h3>
      <div class="dev__layers-demo">
        <div class="dev__layers-track">
          {#each LAYERS as layer}
            <div class="dev__layer dev__layer--{layer.name}">
              <code>{layer.token}</code>
            </div>
          {/each}
        </div>
      </div>

      <h3 class="dev__section-title">{$t('dev.section.column_engine')}</h3>
      <ColumnEngineFixture />

      <h3 class="dev__section-title">{$t('intent.tab.title')}</h3>
      <div class="dev__grid" data-testid={`intent-fixture-${theme}`}>
        <Card>
          <PlanIntentPanel
            planId={INTENT_PLAN_ID}
            record={intentRecord}
            {deliverables}
            deliverableHref={(number) => deliverableHref(theme, number)}
            idPrefix={`${theme}-`}
          />
        </Card>
        <Card>
          <OutlinePanel
            planId={INTENT_PLAN_ID}
            record={outlineRecord}
            criterionHref={(criterionId) => criterionHref(theme, criterionId)}
            idPrefix={`${theme}-`}
          />
        </Card>
        {#if builderCheck !== null}
          <Card>
            <BuilderCheckList check={builderCheck} />
          </Card>
        {/if}
        <div class="dev__stack" data-testid={`epic-fixture-${theme}`}>
          <Card>
            <EpicIntentPanel epicId={INTENT_EPIC_ID} />
          </Card>
        </div>
      </div>

      <h3 class="dev__section-title">{$t('dev.section.fields')}</h3>
      <div class="dev__grid" data-testid="fields-fixture">
        <Card title={$t('dev.field.rest')}>
          <div class="dev__stack">
            <TextField label={$t('dev.field.sample_label')} hint={$t('dev.field.sample_hint')} />
            <TextArea
              label={$t('dev.field.sample_label')}
              hint={$t('dev.field.sample_hint')}
              optional
            />
            <NumberField label={$t('dev.field.sample_label')} unit="days" allowNever value={30} />
            <SecretField label={$t('common.field.token')} />
            <CodeField label={$t('web.pair.page.code')} />
            <SelectField
              label={$t('dev.field.sample_label')}
              options={[
                { value: '1', label: 'Option 1' },
                { value: '2', label: 'Option 2' },
                { value: '3', label: 'Option 3' },
              ]}
              value="1"
            />
            <CheckField label={$t('dev.field.sample_label')} />
          </div>
        </Card>

        <Card title={$t('dev.field.filled')}>
          <div class="dev__stack">
            <TextField label={$t('dev.field.sample_label')} value="sample/path/checkout" mono />
            <TextArea
              label={$t('dev.field.sample_label')}
              value="Multiple lines of text entered here."
            />
            <NumberField label={$t('dev.field.sample_label')} unit="days" allowNever value={null} />
            <SecretField label={$t('common.field.token')} />
            <CodeField label={$t('web.pair.page.code')} value="KXQB-MRTN" />
            <RadioGroup
              legend={$t('dev.field.sample_label')}
              name={`radio-cards-${theme}`}
              variant="card"
              options={[
                { value: 'opt1', label: 'Standard', description: 'Default selection' },
                {
                  value: 'opt2',
                  label: 'Enhanced',
                  marker: 'recommended',
                  description: 'Recommended choice',
                },
              ]}
              value="opt2"
            />
            <CheckGroup
              legend={$t('dev.field.sample_label')}
              variant="card"
              options={[
                { value: 'c1', label: 'Item 1' },
                { value: 'c2', label: 'Item 2', marker: 'recommended' },
              ]}
              values={['c1', 'c2']}
            />
          </div>
        </Card>

        <Card title={$t('dev.field.invalid')}>
          <div class="dev__stack">
            <TextField
              label={$t('dev.field.sample_label')}
              value="bad-value"
              error={$t('dev.field.sample_error')}
            />
            <TextArea
              label={$t('dev.field.sample_label')}
              value="bad input"
              error={$t('dev.field.sample_error')}
            />
            <NumberField
              label={$t('dev.field.sample_label')}
              unit="MB"
              value={9999}
              error={$t('dev.field.sample_error')}
            />
            <CodeField
              label={$t('web.pair.page.code')}
              value="INVALID"
              error={$t('dev.field.sample_error')}
            />
          </div>
        </Card>

        <Card title={$t('dev.field.disabled')}>
          <div class="dev__stack">
            <TextField
              label={$t('dev.field.sample_label')}
              value="locked-value"
              disabled
              disabledReason={$t('dev.disabled_reason')}
            />
            <TextArea
              label={$t('dev.field.sample_label')}
              value="locked text"
              disabled
              disabledReason={$t('dev.disabled_reason')}
            />
            <SecretField
              label={$t('common.field.token')}
              disabled
              disabledReason={$t('dev.disabled_reason')}
            />
            <SelectField
              label={$t('dev.field.sample_label')}
              options={[{ value: '1', label: 'Locked' }]}
              value="1"
              disabled
              disabledReason={$t('dev.disabled_reason')}
            />
            <RadioGroup
              legend={$t('dev.field.sample_label')}
              name={`radio-disabled-${theme}`}
              options={[
                {
                  value: 'd1',
                  label: 'Choice 1',
                  disabled: true,
                  disabledReason: $t('dev.disabled_reason'),
                },
              ]}
              disabled
            />
            <CheckField
              label={$t('dev.field.sample_label')}
              disabled
              disabledReason={$t('dev.disabled_reason')}
            />
          </div>
        </Card>

        <Card title={$t('dev.field.demo_form')}>
          <DemoFormFixture />
        </Card>

        <Card title={$t('dev.field.escaping_key_form')}>
          <EscapingKeyForm />
        </Card>
      </div>

      <div class="dev__stack" data-testid="chat-fixture">
        <Card title={$t('control.chat.title', { subject: 'fix-relay', role: 'planner' })}>
          <ChatFixture />
          <VoiceFixture />
        </Card>
      </div>

      <div class="dev__stack">
        <Field label={$t('dev.field.sample_label')} hint={$t('dev.field.sample_hint')}>
          <FilterInput label={$t('dev.field.sample_label')} onchange={() => {}} />
        </Field>
        <FieldError message={$t('dev.field.sample_error')} />
      </div>

      <div class="dev__grid">
        <ObjectPage compact inColumn>
          <svelte:fragment slot="kind">{$t('common.kind.epic')}</svelte:fragment>
          <svelte:fragment slot="title">{$t('dev.examples.title')}</svelte:fragment>
          <svelte:fragment slot="state">{$t('state.plan.running')}</svelte:fragment>
        </ObjectPage>
        <WizardPage>
          <p class="dev__intro">{$t('dev.components.intro')}</p>
        </WizardPage>
        <DashboardPage>
          <svelte:fragment slot="title">
            <h2 class="dev__section-title">{$t('dev.components.title')}</h2>
          </svelte:fragment>
          <p class="dev__intro">{$t('dev.components.intro')}</p>
        </DashboardPage>
      </div>
    </section>
  {/each}
</div>

<style>
  .dev {
    display: flex;
    flex-direction: column;
    gap: var(--space-6);
    padding: var(--space-6);
  }

  .dev__title {
    margin: 0;
    font-size: var(--text-2xl);
    line-height: var(--line-height-2xl);
  }

  .dev__intro {
    margin: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-base);
  }

  .dev__theme {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    padding: var(--space-6);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-lg);
    background-color: var(--color-bg-app);
    color: var(--color-text-primary);
  }

  .dev__theme-title {
    margin: 0;
    font-size: var(--text-lg);
    line-height: var(--line-height-lg);
  }

  .dev__section-title {
    margin: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    text-transform: none;
  }

  .dev__row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
  }

  .dev__row--end {
    justify-content: flex-end;
  }

  .dev__grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(260px, 100%), 1fr));
    gap: var(--space-4);
  }

  .dev__note {
    margin: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
  }

  .dev__stack {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    max-inline-size: 40rem;
  }

  /*
   * The row fixtures take the theme block's whole width, so a row shows its own 40 px height: its
   * title never wraps (a long one is cut) and only the controls wrap on a narrow screen.
   */
  .dev__rows {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .dev__grounds {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(320px, 100%), 1fr));
    gap: var(--space-3);
  }

  .dev__identity {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }

  .dev__identity-favicon {
    display: inline-flex;
    align-items: center;
    gap: var(--space-1);
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .dev__ground {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding: var(--space-3);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    color: var(--color-text-primary);
    font-size: var(--text-sm);
  }

  .dev__ground-name {
    color: var(--color-text-secondary);
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
  }

  .dev__ground--app {
    background-color: var(--color-bg-app);
  }

  .dev__ground--surface {
    background-color: var(--color-bg-surface);
  }

  .dev__ground--raised {
    background-color: var(--color-bg-raised);
  }

  .dev__ground--subtle {
    background-color: var(--color-bg-subtle);
  }

  .dev__ground--rail {
    background-color: var(--color-bg-rail);
  }

  .dev__ground--brand-subtle {
    background-color: var(--color-brand-subtle);
  }

  .dev__act-menu-fixtures {
    display: flex;
    gap: var(--space-8);
    align-items: flex-start;
    padding-block-start: var(--space-4);
    padding-block-end: 180px;
  }

  .dev__act-menu-fixture {
    position: relative;
    display: inline-flex;
    flex-direction: column;
  }

  .dev__act-menu-fixture--above {
    margin-block-start: 160px;
  }

  .dev__layers-demo {
    overflow-x: auto;
    overflow-y: hidden;
    max-inline-size: 100%;
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
  }

  .dev__layers-track {
    position: relative;
    min-inline-size: 360px;
    block-size: 140px;
    padding: var(--space-4);
  }

  .dev__layer {
    position: absolute;
    inline-size: 160px;
    padding: var(--space-2) var(--space-3);
    border-radius: var(--radius-sm);
    font-size: var(--text-xs);
    font-family: var(--font-mono);
    border: 1px solid var(--color-border-strong);
    box-shadow: var(--shadow-1);
  }

  .dev__layer--sticky {
    inset-block-start: 16px;
    inset-inline-start: 16px;
    z-index: var(--layer-sticky);
    background-color: var(--color-bg-subtle);
  }

  .dev__layer--bar {
    inset-block-start: 32px;
    inset-inline-start: 56px;
    z-index: var(--layer-bar);
    background-color: var(--color-bg-surface);
  }

  .dev__layer--menu {
    inset-block-start: 48px;
    inset-inline-start: 96px;
    z-index: var(--layer-menu);
    background-color: var(--color-bg-raised);
    box-shadow: var(--shadow-overlay);
  }

  .dev__layer--toast {
    inset-block-start: 64px;
    inset-inline-start: 136px;
    z-index: var(--layer-toast);
    background-color: var(--color-bg-raised);
    box-shadow: var(--shadow-overlay);
  }

  .dev__layer--dialog {
    inset-block-start: 80px;
    inset-inline-start: 176px;
    z-index: var(--layer-dialog);
    background-color: var(--color-bg-raised);
    box-shadow: var(--shadow-overlay);
    border-color: var(--color-brand);
  }
</style>
