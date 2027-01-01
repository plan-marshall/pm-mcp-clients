import { describe, it, expect, vi, beforeEach } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import EpicView from './EpicView.svelte';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';
import { apiClient, type EpicProcess, type EpicResource, type ReviewResource } from '../api/client';
import { ClientError } from '../api/errors';
import { currentLocale, messagesStore } from '../i18n';
import { navigateTo, runtimeStore } from '../stores/runtime';
import { resetChatStores } from '../chat/registry';
import { makeRuntimeState } from '../test/runtimeState';
import { loadMessages } from '../../test/catalogue-fixture';
import { get } from 'svelte/store';
import { tick } from 'svelte';
import { IDENTITY_MARK_EVENTS } from '../stores/refreshEvents';
import { allowDictation } from '../test/voice';
import { reportBox } from '../test/resizeObserver';

/** The container query that draws the compact workstream row, as the style source writes it. */
const COMPACT_ROW = '@container epic-plans (max-width: 480px)';

/** @returns the stylesheet of the view, comments dropped */
function epicSheet(): string {
  return stylesheetOf(path.resolve(__dirname, 'EpicView.svelte'));
}

/**
 * @param css a stylesheet
 * @returns the content of every `@media` block, so a rule that follows the window is found
 */
function mediaBlocksOf(css: string): string[] {
  const blocks: string[] = [];
  for (let at = css.indexOf('@media'); at >= 0; at = css.indexOf('@media', at + 1)) {
    blocks.push(blockOf(css.slice(at), '@media'));
  }
  return blocks;
}

/**
 * @param css a stylesheet
 * @returns the declarations of every rule whose selector names the wait text or what it holds, at
 *   the top level and inside every at-rule
 */
function waitRulesOf(css: string): string[] {
  return [...css.matchAll(/\.workstream__wait[^{}]*\{([^}]*)\}/g)].map((match) => match[1]);
}

describe('EpicView component', () => {
  const mockEpic: EpicProcess = {
    epic_id: 'relay-hardening',
    project: 'pm-mcp-clients',
    title: 'relay-hardening',
    state: 'running',
    review_ready: true,
    running_plans: [
      {
        plan_id: 'fix-relay',
        title: 'fix-relay',
        current_phase: 'execute',
        phase_state: 'running',
        tasks_done: 4,
        tasks_total: 10,
        running: true,
      },
    ],
    staged_plans: [
      {
        plan_id: 'relay-metrics',
        title: 'relay-metrics',
        current_phase: '',
        phase_state: 'staged',
        tasks_done: 0,
        tasks_total: 6,
        running: false,
      },
    ],
    alongside_landings: ['landing doc/update.md · done', 'removing 2 moved documents · done'],
    tokens_so_far: {
      total: 3860000,
      input: 3520000,
      output: 340000,
      floor: false,
      tasks_total: 16,
      tasks_measured: 16,
      none_yet: false,
      not_measured: false,
    },
  };

  const mockResource: EpicResource = {
    epic_id: 'relay-hardening',
    project_id: 'pm-mcp-clients',
    display_name: 'pm-mcp-clients',
    state: 'running',
    auto_start: true,
    overlap_max_files: 0,
    scope: 3,
    running: 3,
    workstreams: [
      {
        id: 'WS-1',
        name: 'Reconnect',
        open: true,
        rows: [
          {
            plan_id: 'relay-reconnect-backoff',
            title: 'Reconnect backoff',
            status: 'shipped',
            pull_request_number: 211,
            pull_request_url: 'https://github.com/plan-marshall/pm-mcp-clients/pull/211',
          },
          {
            // A running row that carries a pull request is no landing: only a shipped row is.
            plan_id: 'relay-cursor-order',
            title: 'Cursor order',
            status: 'running',
            pull_request_number: 300,
            pull_request_url: 'https://github.com/plan-marshall/pm-mcp-clients/pull/300',
          },
          {
            plan_id: 'relay-docs',
            title: 'Relay docs',
            status: 'staged',
            wait_reason: 'overlap',
            wait_plan_id: 'relay-auth-v2',
            wait_since: '2026-10-16T09:40:00Z',
            overlap_files: ['pm-api/src/store/Docs.java'],
          },
          {
            plan_id: 'relay-reconnect-metrics',
            title: 'Reconnect metrics',
            status: 'staged',
            wait_reason: 'none',
          },
        ],
      },
    ],
    sources: ['2 documents', '1 issue'],
    // The resource's own landing counter disagrees with the rows on purpose: the view counts the
    // rows it lists, never the served figure (deliverable 3).
    landings: 9,
    findings: { new: 0, open: 2, kept: 1 },
    watches: { new: 1, open: 4, kept: 0 },
    tokens: {
      total: {
        total: 3860000,
        input: 3520000,
        output: 340000,
        measured: true,
        floor: true,
        measured_tasks: 4,
        not_measured_tasks: 1,
      },
      own: {
        total: 120000,
        input: 110000,
        output: 10000,
        measured: true,
        floor: false,
        measured_tasks: 1,
        not_measured_tasks: 0,
      },
      plans: [
        {
          plan_id: 'relay-reconnect-backoff',
          figure: {
            total: 1400000,
            input: 1300000,
            output: 100000,
            measured: true,
            floor: false,
            measured_tasks: 2,
            not_measured_tasks: 0,
          },
        },
      ],
      not_measured: false,
      not_measured_count: 1,
    },
    events: [
      { at: '2026-10-16T12:40:00Z', text: 'relay-auth-v2 asks a decision' },
      { at: '2026-10-16T12:05:00Z', text: 'relay-reconnect-backoff landed' },
    ],
  };

  const mockReview: ReviewResource = {
    review_id: 'R-0001',
    epic_id: 'relay-hardening',
    register: 'findings',
    decided: 1,
    total: 3,
    state: 'item',
    items: [
      {
        item_id: 'F-0003',
        register: 'findings',
        statement: 'The retry count is not bounded',
        rules: [],
        origin: 'review comment of #212',
        trust: 'trusted',
        disposition: 'kept',
      },
      {
        item_id: 'F-0004',
        register: 'findings',
        statement: 'Reconnect loses the last event',
        rules: ['a fix must hold for every transport'],
        origin: 'landing of relay-reconnect (#211)',
        trust: 'trusted',
        disposition: 'open',
        proposal: { kind: 'promote', rationale: 'it needs a change across two modules' },
      },
      {
        item_id: 'F-0005',
        register: 'findings',
        statement: 'The cursor order is asserted too weakly',
        rules: [],
        origin: 'review comment of #213',
        trust: 'untrusted',
        disposition: 'open',
      },
    ],
  };

  beforeEach(() => {
    vi.restoreAllMocks();
    resetChatStores();
    window.history.replaceState(null, '', '/epics/relay-hardening');
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'test',
        machineName: 'test-mac',
        currentRoute: 'epic',
        currentState: null,
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        isDraining: false,
        isStopped: false,
        activeStep: 1,
        unreadReportsCount: 0,
        openDecisionsCount: 0,
        selectedPlanId: null,
        selectedEpicId: 'relay-hardening',
        selectedTaskId: null,
      }),
    );

    vi.spyOn(apiClient, 'getEpicProcess').mockResolvedValue(mockEpic);
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [],
      epics: [
        {
          epic_id: 'relay-hardening',
          title: 'Relay Hardening',
          running_plans_count: 1,
          staged_plans_count: 2,
          plans: [],
        },
      ],
      alongside_landings: [],
    });
    vi.spyOn(apiClient, 'getEpicResource').mockRejectedValue(new Error('no resource'));
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getEpicIntent').mockResolvedValue({
      epic_id: 'relay-hardening',
      destination: 'the relay reconnects without losing an event',
      done_when: [],
      non_goals: [],
      not_yet_specified: [],
      plans: [],
    });
  });

  it('draws the error pattern when the epic process cannot be read', async () => {
    const process = vi
      .spyOn(apiClient, 'getEpicProcess')
      .mockRejectedValue(new ClientError('network_offline'));

    render(EpicView);

    const error = await screen.findByTestId('epic-error');
    expect(error).toHaveTextContent('The machine is not reachable');
    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));
    await waitFor(() => expect(process).toHaveBeenCalledTimes(2));
  });

  const missing = (): Error => Object.assign(new Error('scope_not_found'), { status: 404 });

  it('says that there is no such epic and leads to Running work instead of offering a retry', async () => {
    vi.spyOn(apiClient, 'getEpicProcess').mockRejectedValue(missing());
    vi.spyOn(apiClient, 'getEpicResource').mockRejectedValue(missing());

    render(EpicView);

    const error = await screen.findByTestId('epic-error');
    expect(within(error).getByRole('heading')).toHaveTextContent('There is no such epic');
    expect(within(error).queryByRole('button', { name: 'Try again' })).toBeNull();
    await fireEvent.click(within(error).getByRole('button', { name: 'Running work' }));
    expect(get(runtimeStore).currentRoute).toBe('overview');
  });

  it('leaves an epic that is gone while its page shows it, for its project, and says so', async () => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      onEvent = handler;
      return () => {};
    });
    const process = vi.spyOn(apiClient, 'getEpicProcess').mockResolvedValue(mockEpic);
    const record = vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('epic-title');

    process.mockRejectedValue(missing());
    record.mockRejectedValue(missing());
    onEvent?.('epic.row_changed', {});

    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('overview'));
    expect(get(runtimeStore).goneNotice).toBe(`${mockEpic.title} no longer exists.`);
    expect(get(runtimeStore).lensProject).toBe(mockResource.project_id);
  });

  it('reads nothing for a view that is gone, so a late act never leaves the page a person went to', async () => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      onEvent = handler;
      return () => {};
    });
    const process = vi.spyOn(apiClient, 'getEpicProcess').mockResolvedValue(mockEpic);
    const record = vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    const { unmount } = render(EpicView);
    await screen.findByTestId('epic-title');

    navigateTo('reports');
    unmount();
    process.mockClear();
    process.mockRejectedValue(missing());
    record.mockRejectedValue(missing());
    // What an act that ends after the view is gone does: it asks for the epic once more.
    onEvent?.('epic.row_changed', {});
    await tick();
    await tick();

    expect(process).not.toHaveBeenCalled();
    expect(get(runtimeStore)).toMatchObject({ currentRoute: 'reports', goneNotice: null });
  });

  it('shows the error of a failed epic-resource read, retries it, and stops claiming the read runs', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    });
    const epicResource = vi
      .spyOn(apiClient, 'getEpicResource')
      .mockRejectedValueOnce(new ClientError('network_offline'))
      .mockResolvedValueOnce(mockResource);

    render(EpicView);

    const error = await screen.findByTestId('epic-resource-error');
    expect(error).toHaveTextContent('The machine is not reachable');
    expect(error).toBeInTheDocument();
    // The bar says the read failed rather than that the epic is still being read.
    const next = await screen.findByTestId('action-next');
    expect(next).toHaveAttribute(
      'title',
      'The epic could not be read; try again before the next plan starts.',
    );
    expect(next.getAttribute('title')).not.toContain('still being read');

    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    expect(await screen.findByTestId('epic-workstreams')).toBeInTheDocument();
    expect(screen.queryByTestId('epic-resource-error')).not.toBeInTheDocument();
    expect(epicResource).toHaveBeenCalledTimes(2);
  });

  it('renders the epic head on the object page: kind, title, id chip, state and tokens', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);

    expect(await screen.findByTestId('epic-title')).toHaveTextContent('relay-hardening');
    expect(screen.getByTestId('object-page')).toBeInTheDocument();
    expect(screen.getByTestId('object-page-kind')).toHaveTextContent('epic');
    expect(screen.getByTestId('object-page-id')).toHaveTextContent('relay-hardening');
    // The head draws no path: the top bar's breadcrumb is the only one (`navigation.adoc#up`).
    expect(screen.queryByTestId('epic-breadcrumb')).not.toBeInTheDocument();
    expect(screen.queryByTestId('back-btn')).not.toBeInTheDocument();
    expect(screen.getByTestId('work-list-column')).toBeInTheDocument();

    expect(screen.getByTestId('epic-state')).toHaveTextContent('running');
    expect(screen.getByTestId('review-ready-badge')).toHaveTextContent(
      /completion review is ready/i,
    );
    expect(screen.getByTestId('epic-tokens')).toHaveTextContent(/3.86 M/);
  });

  it('draws the workstream plans: title first, the id as a chip, the state, the wait and its since', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);

    const row = await screen.findByTestId('epic-row-relay-docs');
    // The plan's title comes first — here a title that differs from its id, so the order shows.
    expect(row.textContent?.trim()).toMatch(/^Relay docs/);
    expect(screen.getByTestId('epic-plan-chip-relay-docs')).toHaveTextContent('relay-docs');
    expect(screen.getByTestId('epic-plan-status-relay-docs')).toHaveTextContent('staged');
    // The reason stands below the name and does not name the row's own plan again (WR2-094).
    const wait = screen.getByTestId('wait-relay-docs');
    expect(wait).toHaveTextContent('waits: overlap with relay-auth-v2');
    expect(wait).not.toHaveTextContent('relay-docs');
    expect(wait.closest('.row-link__detail')).not.toBeNull();

    // The row is the row every list has: its title is the link to the plan, and the state stands
    // in the row's tags, after the id and the pull request.
    const link = row.querySelector('a.row-link__title');
    expect(link).toHaveAttribute('href', '/plans/relay-docs');
    expect(link).toHaveTextContent('Relay docs');
    const tags = row.querySelector('.row-link__tags') as HTMLElement;
    expect(tags).toContainElement(screen.getByTestId('epic-plan-chip-relay-docs'));
    expect(tags.lastElementChild).toBe(screen.getByTestId('epic-plan-status-relay-docs'));

    const since = screen.getByTestId('wait-since-relay-docs');
    expect(since).toHaveAttribute('datetime', '2026-10-16T09:40:00Z');
    expect(since.textContent ?? '').toMatch(/last|ago|since|\d/);

    expect(screen.getByTestId('epic-pr-relay-reconnect-backoff')).toHaveTextContent('#211');
    expect(screen.getByTestId('epic-pr-relay-reconnect-backoff')).toHaveAttribute(
      'href',
      'https://github.com/plan-marshall/pm-mcp-clients/pull/211',
    );
    expect(screen.getByTestId('epic-next-plan')).toHaveTextContent(
      'Next plan: relay-reconnect-metrics',
    );
  });

  it('shows the plan id chip only where the title differs from the id', async () => {
    const resource: EpicResource = {
      ...mockResource,
      workstreams: [
        {
          ...mockResource.workstreams[0],
          rows: [
            ...mockResource.workstreams[0].rows,
            {
              plan_id: 'relay-auth-v2',
              title: 'relay-auth-v2',
              status: 'staged',
            },
          ],
        },
      ],
    };
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(resource);
    render(EpicView);

    await screen.findByTestId('epic-row-relay-docs');
    const planChip = screen.getByTestId('epic-plan-chip-relay-docs');
    expect(planChip).toBeInTheDocument();
    expect(planChip).toHaveClass('workstream__row__chip');
    expect(screen.queryByTestId('epic-plan-chip-relay-auth-v2')).toBeNull();
  });

  it('opens the plan on a click anywhere on its row', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);

    const row = await screen.findByTestId('epic-row-relay-docs');
    await fireEvent.click(row.querySelector('a.row-link__title') as HTMLElement);

    expect(get(runtimeStore).currentRoute).toBe('plan');
    expect(get(runtimeStore).selectedPlanId).toBe('relay-docs');
  });

  it('gives a plan row the dot of the shared tone table: ended without success is neutral (WR2-064)', async () => {
    const row = (plan_id: string, status: string) => ({ plan_id, title: plan_id, status });
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      ...mockResource,
      workstreams: [
        {
          ...mockResource.workstreams[0],
          rows: [
            row('plan-cancelled', 'cancelled'),
            row('plan-abandoned', 'abandoned'),
            row('plan-shipped', 'merged'),
            row('plan-held', 'held'),
          ],
        },
      ],
    });
    render(EpicView);

    const toneOf = (id: string) =>
      screen.getByTestId(`epic-plan-status-${id}`).querySelector('.status-label')?.className ?? '';
    await screen.findByTestId('epic-row-plan-cancelled');
    expect(toneOf('plan-cancelled')).toContain('status-label--neutral');
    expect(toneOf('plan-abandoned')).toContain('status-label--neutral');
    expect(toneOf('plan-shipped')).toContain('status-label--success');
    expect(toneOf('plan-held')).toContain('status-label--attention');
  });

  // Reads the style source: jsdom lays nothing out. The places are measured in the browser
  // (pm-web-e2e, epic-view.spec.js).
  it('lays a plan row out by the shared row alone: no rule of the view places its parts (WR2-094)', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);

    // The plans stay the container the workstream's own compact form asks.
    expect(await screen.findByTestId('epic-workstreams')).toHaveClass('plans-section');
    const sheet = epicSheet();
    const plans = ruleOf(sheet, '.plans-section');
    expect(plans).toMatch(/container-type:\s*inline-size;/);
    expect(plans).toMatch(/container-name:\s*epic-plans;/);

    // The title, the tags and the state are placed by `RowLink`; the view writes no place for them,
    // at no width of the column and at no width of the window.
    expect(sheet).not.toContain('.workstream__row__title');
    expect(sheet).not.toContain('.workstream__row__meta');
    expect(sheet).not.toContain('.status-label--fixed');
    expect(blockOf(sheet, COMPACT_ROW)).not.toContain('.workstream__row');
    const windowRules = mediaBlocksOf(sheet);
    expect(windowRules.length).toBeGreaterThan(0);
    for (const block of windowRules) {
      expect(block).not.toContain('.workstream');
    }
    // The row that ends a workstream's card draws no rule above the card's edge (WR2-361).
    expect(ruleOf(sheet, '.workstream__rows > :last-child :global(.row-link)')).toMatch(
      /border-block-end:\s*0;/,
    );
  });

  it.each([
    [
      'en',
      'waits: overlap with relay-authentication-and-session-renewal-v2',
    ],
    [
      'de',
      'wartet: Überschneidung mit relay-authentication-and-session-renewal-v2',
    ],
  ] as const)(
    'keeps a long %s wait text whole on the line below the name',
    async (locale, text) => {
      const resource: EpicResource = {
        ...mockResource,
        workstreams: [
          {
            ...mockResource.workstreams[0],
            rows: [
              {
                plan_id: 'relay-reconnect-backoff-metrics-and-dashboards',
                title: 'Reconnect backoff metrics and dashboards',
                status: 'staged',
                wait_reason: 'overlap',
                wait_plan_id: 'relay-authentication-and-session-renewal-v2',
                wait_since: '2026-10-16T09:40:00Z',
              },
            ],
          },
        ],
      };
      vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(resource);
      currentLocale.set(locale);
      messagesStore.set(loadMessages(locale));

      try {
        render(EpicView);

        // The whole text is the row's own text: nothing is cut in script or moved into a tooltip.
        const wait = await screen.findByTestId(
          'wait-relay-reconnect-backoff-metrics-and-dashboards',
        );
        expect(wait).toHaveTextContent(text);
        expect(wait).not.toHaveAttribute('title');
        expect(wait.closest('[aria-hidden="true"], [hidden]')).toBeNull();
        expect(
          within(
            screen.getByTestId('epic-row-relay-reconnect-backoff-metrics-and-dashboards'),
          ).getAllByText(text),
        ).toHaveLength(1);
        expect(
          screen.getByTestId('wait-since-relay-reconnect-backoff-metrics-and-dashboards'),
        ).toHaveAttribute('datetime', '2026-10-16T09:40:00Z');

        // The row's detail line is its line below the name, and here it wraps instead of being cut.
        expect(wait.closest('.row-link__detail')).not.toBeNull();
        const line = ruleOf(epicSheet(), '.workstream__row :global(.row-link__detail)');
        expect(line).toMatch(/white-space:\s*normal;/);
        expect(line).toMatch(/overflow:\s*visible;/);
        expect(ruleOf(epicSheet(), '.workstream__wait')).toMatch(/overflow-wrap:\s*anywhere;/);
        // A text cut off with nothing to reach it is the defect: no rule of the wait clips it.
        const waitRules = waitRulesOf(epicSheet());
        expect(waitRules).toHaveLength(1);
        for (const rule of waitRules) {
          expect(rule).not.toMatch(/white-space:\s*nowrap/);
          expect(rule).not.toMatch(/text-overflow:\s*ellipsis/);
          expect(rule).not.toMatch(/overflow(-x|-y|-inline|-block)?:\s*(hidden|clip)/);
          expect(rule).not.toMatch(/display:\s*none/);
        }
      } finally {
        currentLocale.set('en');
        messagesStore.set(loadMessages('en'));
      }
    },
  );

  it('names an unreadable wait, a held wait, and echoes an unknown reason', async () => {
    // A wait reason the epic's resource names, so the row must show it rather than "can start".
    const resource: EpicResource = {
      ...mockResource,
      workstreams: [
        {
          ...mockResource.workstreams[0],
          rows: [
            ...mockResource.workstreams[0].rows,
            {
              plan_id: 'relay-spec-docs',
              title: 'Spec docs',
              status: 'staged',
              wait_reason: 'unreadable',
            },
            {
              plan_id: 'relay-held-docs',
              title: 'Held docs',
              status: 'staged',
              wait_reason: 'held',
            },
            {
              // A reason the client knows no case for: it echoes the reason, never dropping the wait.
              plan_id: 'relay-odd-docs',
              title: 'Odd docs',
              status: 'staged',
              wait_reason: 'stale',
              wait_since: '2026-10-16T09:48:00Z',
            },
          ],
        },
      ],
    };
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(resource);
    render(EpicView);

    expect(await screen.findByTestId('wait-relay-spec-docs')).toHaveTextContent(
      'waits: its specification cannot be read',
    );
    expect(screen.getByTestId('wait-relay-held-docs')).toHaveTextContent('waits: held');
    expect(screen.getByTestId('wait-relay-odd-docs')).toHaveTextContent('waits: stale');
    for (const id of ['relay-spec-docs', 'relay-held-docs', 'relay-odd-docs']) {
      expect(screen.getByTestId(`wait-${id}`)).not.toHaveTextContent(id);
    }
    expect(screen.getByTestId('wait-relay-spec-docs')).not.toHaveTextContent('can start');
    expect(screen.getByTestId('wait-relay-held-docs')).not.toHaveTextContent('can start');
    // The known `none` reason still draws no wait: a row that waits for nothing says nothing.
    expect(screen.queryByTestId('wait-relay-reconnect-metrics')).not.toBeInTheDocument();
  });

  it('counts the landings from the shipped rows it lists, not from the served figure', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('epic-title');

    await fireEvent.click(screen.getByRole('tab', { name: 'Landings' }));

    // Two rows carry a pull request; only the shipped one is a landing.
    expect(await screen.findByTestId('epic-landing-count')).toHaveTextContent('1 landing');
    expect(screen.getByTestId('epic-landing-relay-reconnect-backoff')).toHaveTextContent('#211');
    expect(
      screen.getByTestId('epic-landing-relay-reconnect-backoff').querySelector('a'),
    ).toHaveAttribute('href', 'https://github.com/plan-marshall/pm-mcp-clients/pull/211');
    expect(screen.queryByTestId('epic-landing-relay-cursor-order')).not.toBeInTheDocument();
  });

  it('draws the landings that stand alongside the epic beside its landings', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('epic-title');

    await fireEvent.click(screen.getByRole('tab', { name: 'Landings' }));

    const alongside = await screen.findByTestId('epic-alongside');
    const items = screen.getAllByTestId('alongside-item');
    expect(items).toHaveLength(2);
    expect(items[0]).toHaveTextContent('landing doc/update.md · done');
    expect(alongside).toBeInTheDocument();
  });

  it('draws five tabs with Plans as the default and no Tokens tab', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('epic-title');

    const tabs = screen.getAllByRole('tab').map((tab) => tab.textContent?.trim());
    expect(tabs).toEqual(['Plans', 'Intent', 'Landings', 'Reviews', 'Events']);
    expect(tabs).not.toContain('Tokens');

    expect(screen.getByRole('tab', { name: 'Plans' })).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByRole('tab', { name: 'Plans' })).toHaveAttribute(
      'aria-controls',
      'epic-panel-plans',
    );
    // Only the shown tab names a panel: the others' panels are not in the document.
    expect(screen.getByRole('tab', { name: 'Intent' })).not.toHaveAttribute('aria-controls');
    expect(screen.getByTestId('epic-panel-plans')).toBeInTheDocument();
    // The tokens are the head line with its one-step disclosure, never a tab.
    expect(screen.getByTestId('epic-tokens')).toBeInTheDocument();
  });

  it('reveals the tokens line plan by plan in one step', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('epic-title');

    expect(screen.getByTestId('epic-tokens')).toHaveTextContent('≥ 3.86 M');
    expect(screen.getByTestId('epic-tokens')).toHaveTextContent('3.52 M in');
    expect(screen.getByTestId('epic-tokens')).toHaveTextContent('0.34 M out');
    expect(screen.getByTestId('epic-tokens-unmeasured')).toHaveTextContent('1 task not measured');
    expect(
      screen.queryByTestId('epic-plan-tokens-relay-reconnect-backoff'),
    ).not.toBeInTheDocument();

    const disclosure = screen.getByTestId('epic-tokens-disclosure');
    expect(disclosure.className).toContain('btn--secondary');
    await fireEvent.click(disclosure);

    expect(screen.getByTestId('epic-own-tokens')).toHaveTextContent('120 k');
    expect(screen.getByTestId('epic-plan-tokens-relay-reconnect-backoff')).toHaveTextContent(
      '1.40 M',
    );
  });

  it('writes the chosen tab into the address by a replace', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('epic-title');
    const entriesBefore = window.history.length;

    await fireEvent.click(screen.getByRole('tab', { name: 'Intent' }));

    expect(window.location.pathname).toBe('/epics/relay-hardening');
    expect(window.location.search).toBe('?tab=intent');
    // A tab is not a level: it replaces the entry instead of adding one.
    const entriesAfter = window.history.length;
    expect(entriesAfter).toBe(entriesBefore);
    expect(get(runtimeStore).objectTab).toBe('intent');
  });

  it('opens the Intent tab with the sources first and the intent panel below', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('epic-title');

    await fireEvent.click(screen.getByRole('tab', { name: 'Intent' }));

    const panel = await screen.findByTestId('epic-panel-intent');
    const sources = screen.getByTestId('epic-intent-sources');
    expect(sources).toHaveTextContent('2 documents');
    expect(await screen.findByTestId('epic-intent-panel')).toBeInTheDocument();
    // The sources stand before the intent panel in the same tab.
    expect(panel.textContent?.indexOf('2 documents')).toBeLessThan(
      panel.textContent?.indexOf('the relay reconnects without losing an event') ?? -1,
    );
  });

  it('shows the Reviews tab counts and its `! n` badge while findings are new', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      ...mockResource,
      findings: { new: 3, open: 4, kept: 2 },
    });
    render(EpicView);
    await screen.findByTestId('epic-title');

    const reviews = screen.getByRole('tab', { name: /Reviews/ });
    expect(reviews).toHaveTextContent('3');
    expect(reviews.querySelector('[data-testid="count-badge"]')).toHaveTextContent('! 3');

    await fireEvent.click(reviews);

    expect(await screen.findByTestId('epic-findings')).toHaveTextContent('3 new · 4 open · 2 kept');
    expect(screen.getByTestId('epic-watches')).toHaveTextContent('4 open · 0 kept');
  });

  it('leaves the Reviews tab without a badge where no finding is new', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('epic-title');

    const reviews = screen.getByRole('tab', { name: /Reviews/ });
    expect(reviews.querySelector('[data-testid="count-badge"]')).not.toBeInTheDocument();
  });

  /** Renders the view of the mock epic and waits for its title. */
  async function renderEpicView(): Promise<void> {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('epic-title');
  }

  describe('accept the remaining', () => {
    /** A review of a register with one open item per kind; `null` is an item without a proposal. */
    function reviewOf(
      kinds: Array<string | null>,
      register: 'findings' | 'watches' = 'findings',
    ): ReviewResource {
      return {
        ...mockReview,
        register,
        items: kinds.map((kind, index) => ({
          ...mockReview.items[1],
          item_id: `F-${index}`,
          register,
          disposition: 'open',
          version: `sha256:${index}`,
          proposal: kind === null ? null : { kind, rationale: `rationale ${index}` },
        })),
      };
    }

    /** Opens the register's review and takes every remaining proposal. */
    async function takeTheRemaining(register: 'findings' | 'watches', review: ReviewResource) {
      vi.spyOn(apiClient, 'getEpicReview').mockResolvedValue(review);
      await renderEpicView();
      await fireEvent.click(await screen.findByRole('tab', { name: /Reviews/ }));
      await fireEvent.click(await screen.findByTestId(`open-${register}-review`));
      await fireEvent.click(await screen.findByTestId('review-accept-remaining'));
      await fireEvent.click(screen.getByTestId('review-remaining-yes'));
    }

    /** The acts sent on the epic's registers, each with its body, and what each is answered with. */
    function answerActs(answer: (path: string) => Promise<unknown>) {
      const sent: Array<[string, unknown]> = [];
      const transport = apiClient as unknown as {
        request: (method: string, path: string, body?: unknown) => Promise<unknown>;
      };
      vi.spyOn(transport, 'request').mockImplementation((method, path, body) => {
        const act = path.split('/registers/')[1] ?? path;
        if (method === 'POST') sent.push([act, body]);
        return answer(act);
      });
      return sent;
    }

    const ACCEPT = 'findings/actions/accept_remaining';

    function asSeen(review: ReviewResource, ...indexes: number[]) {
      return {
        items: indexes.map((index) => {
          const { item_id, proposal, version } = review.items[index];
          return { item_id, proposal, version };
        }),
      };
    }

    it('is one request with every proposed item as it was seen, and counts what stayed open', async () => {
      const review = reviewOf(['keep', 'drop', 'move_to_watches', 'promote', 'merge', null]);
      const sent = answerActs(async () => ({ left_open: ['F-2', 'F-3'] }));

      await takeTheRemaining('findings', review);

      const told = await screen.findByTestId('review-remaining-told');
      await waitFor(() => expect(told).toHaveTextContent('2 proposals taken'));
      expect(told).toHaveTextContent(
        '2 proposals need a drafted plan or a trigger: their items stay open.',
      );
      expect(told).toHaveTextContent('2 items have no proposal to take and stay open.');
      expect(sent).toEqual([[ACCEPT, asSeen(review, 0, 1, 2, 3)]]);
      expect(apiClient.getEpicReview).toHaveBeenCalledTimes(2);
    });

    it.each([
      [
        'conflict',
        'Nothing was accepted: an item changed since you saw it. The review stands as shown now.',
      ],
      ['act_not_available', 'The review act did not go through: '],
    ])('accepts nothing on %s, says why and shows the review again', async (code, line) => {
      const review = reviewOf(['keep', 'keep']);
      const sent = answerActs(async () => {
        vi.spyOn(apiClient, 'getEpicReview').mockResolvedValue(reviewOf(['drop', 'keep']));
        throw Object.assign(new Error(code), { status: 409, body: { error: code } });
      });

      await takeTheRemaining('findings', review);

      expect(await screen.findByTestId('review-notice')).toHaveTextContent(line);
      expect(sent).toHaveLength(1);
      await waitFor(() =>
        expect(screen.getByTestId('review-proposal')).toHaveTextContent('drop · rationale 0'),
      );
      expect(screen.queryByText(/taken/)).not.toBeInTheDocument();
    });

    it('says that the review shown is from before where it cannot be read again after the act', async () => {
      const review = reviewOf(['keep', 'keep']);
      answerActs(async (act) => {
        if (act !== ACCEPT) return [];
        vi.spyOn(apiClient, 'getEpicReview').mockRejectedValue(new Error('network_offline'));
        return { left_open: [] };
      });

      await takeTheRemaining('findings', review);

      expect(await screen.findByTestId('review-notice')).toHaveTextContent(
        'The review could not be read again and stands as it was before. Close it and open it again.',
      );
      expect(await screen.findByTestId('review-remaining-told')).toHaveTextContent(
        '2 proposals taken',
      );
    });

    it('keeps saying so until the review is read, also after an act that is refused', async () => {
      const line = 'The review could not be read again and stands as it was before.';
      const sent = answerActs(async (act) => {
        if (act === ACCEPT) {
          vi.spyOn(apiClient, 'getEpicReview').mockRejectedValue(new Error('network_offline'));
          return { left_open: [] };
        }
        if (act.includes('/items/')) throw refusal('conflict');
        return [];
      });
      await takeTheRemaining('findings', reviewOf(['keep', 'keep']));
      await waitFor(() => expect(screen.getByTestId('review-notice')).toHaveTextContent(line));

      await waitFor(() => expect(screen.getByTestId('review-keep')).toBeEnabled());
      await fireEvent.click(screen.getByTestId('review-keep'));
      await waitFor(() => expect(sent).toHaveLength(2));
      await waitFor(() =>
        expect(screen.getByTestId('review-notice')).toHaveTextContent('F-0: the review act did'),
      );
      expect(screen.getByTestId('review-notice')).toHaveTextContent(line);

      vi.spyOn(apiClient, 'getEpicReview').mockResolvedValue(reviewOf(['keep', 'keep']));
      await waitFor(() => expect(screen.getByTestId('review-keep')).toBeEnabled());
      await fireEvent.click(screen.getByTestId('review-keep'));
      await waitFor(() => expect(sent).toHaveLength(3));
      await waitFor(() =>
        expect(screen.getByTestId('review-notice')).toHaveTextContent('F-0: the review act did'),
      );
      await waitFor(() => expect(screen.getByTestId('review-notice')).not.toHaveTextContent(line));
    });

    it('takes them for the review they were confirmed in when another one is opened meanwhile', async () => {
      const review = reviewOf(['keep', 'keep']);
      const watches = reviewOf(['promote'], 'watches');
      let answer: (left: { left_open: string[] }) => void = () => {};
      const sent = answerActs(() => new Promise((resolve) => (answer = resolve)));
      await takeTheRemaining('findings', review);
      await fireEvent.click(screen.getByTestId('review-close'));
      vi.spyOn(apiClient, 'getEpicReview').mockImplementation(async (_epic, register) =>
        register === 'watches' ? watches : review,
      );
      await fireEvent.click(screen.getByTestId('open-watches-review'));
      await screen.findByRole('dialog', { name: 'relay-hardening · watches review' });

      answer({ left_open: [] });

      await waitFor(() => expect(apiClient.getEpicResource).toHaveBeenCalledTimes(2));
      expect(sent).toEqual([[ACCEPT, asSeen(review, 0, 1)]]);
      expect(screen.getAllByTestId(/^review-item-/)).toHaveLength(1);
      expect(screen.getByTestId('review-promote')).toBeEnabled();
      expect(screen.queryByText(/taken/)).not.toBeInTheDocument();
    });

    /** Opens the findings' review, which `reviewNow` answers at each reading. */
    async function openFindings(reviewNow: () => ReviewResource) {
      vi.spyOn(apiClient, 'getEpicReview').mockImplementation(async () => reviewNow());
      await renderEpicView();
      await fireEvent.click(await screen.findByRole('tab', { name: /Reviews/ }));
      await fireEvent.click(await screen.findByTestId('open-findings-review'));
      await screen.findByTestId('review-edit');
    }

    async function send(input: string, submit: string, words: string) {
      await waitFor(() => expect(screen.getByTestId(input)).toBeEnabled());
      await fireEvent.input(screen.getByTestId(input), { target: { value: words } });
      await fireEvent.click(screen.getByTestId(submit));
    }

    function refusal(code: string) {
      return Object.assign(new Error(code), { status: 409, body: { error: code } });
    }

    const ITEM = 'findings/items/F-0/actions/';

    it('opens an instruction before its words, as the state it reads after each refusal asks for', async () => {
      let state = 'item';
      const now = () => ({ ...reviewOf(['keep']), state });
      let refusals = 2;
      const sent = answerActs(async (act) => {
        if (act.endsWith('/edit')) state = 'instruct';
        if (act.endsWith('/instruct') && refusals > 0) {
          refusals -= 1;
          // At the second refusal the instruction was finished in the other client meanwhile.
          if (refusals === 0) state = 'item';
          throw refusal('conflict');
        }
        return now();
      });
      await openFindings(now);
      await fireEvent.click(screen.getByTestId('review-edit'));

      for (const [index, words] of ['the transport', 'the relay', 'the cursor'].entries()) {
        await send('review-instruction', 'review-instruct', words);
        await waitFor(() =>
          expect(
            sent.filter(([, body]) => body !== undefined && 'text' in (body as object)),
          ).toHaveLength(index + 1),
        );
      }

      await waitFor(() =>
        expect(sent).toEqual([
          [`${ITEM}edit`, {}],
          [`${ITEM}instruct`, { text: 'the transport' }],
          [`${ITEM}instruct`, { text: 'the relay' }],
          [`${ITEM}edit`, {}],
          [`${ITEM}instruct`, { text: 'the cursor' }],
        ]),
      );
    });

    /** A plan drafted for the first item, and a change of it read back. */
    const drafted_plan = {
      plan_id: 'relay-cursor-fix',
      objective: 'fix the cursor order',
      deliverables: [],
      surface: [],
      dependencies: [],
    };
    const read_back = { kind: 'statement', before: 'before', after: 'after' };

    it.each([
      ['a keep', {}, ['review-keep'], 'keep', { as: 'finding' }],
      [
        'a move to the watches with its trigger',
        {},
        ['review-move', 'review-trigger-landing'],
        'keep',
        { as: 'watch', trigger: { kind: 'landing' } },
      ],
      ['a promote', {}, ['review-promote'], 'promote', {}],
      ['a stage', { drafted_plan }, ['review-promote', 'review-plan-stage'], 'stage', {}],
      ['a back', { drafted_plan }, ['review-promote', 'review-plan-back'], 'back', {}],
      ['an accept', { read_back }, ['review-read-back-accept'], 'accept', {}],
      ['a discard', { read_back }, ['review-read-back-discard'], 'discard', {}],
    ])(
      'sends %s, and reads the review again where it is refused',
      async (_act, extra, clicks, action, body) => {
        const sent = answerActs(async () => {
          throw refusal('act_not_available');
        });
        await openFindings(() => ({ ...reviewOf(['keep']), ...extra }) as ReviewResource);

        for (const testid of clicks) await fireEvent.click(await screen.findByTestId(testid));

        await waitFor(() => expect(apiClient.getEpicReview).toHaveBeenCalledTimes(2));
        expect(sent).toEqual([[`${ITEM}${action}`, body]]);
        expect(await screen.findByTestId('review-notice')).toHaveTextContent('did not go through');
      },
    );

    it('sends the finish, and reads the review again where it is refused', async () => {
      const sent = answerActs(async () => {
        throw refusal('conflict');
      });
      await openFindings(() => reviewOf(['keep']));

      await fireEvent.click(screen.getByTestId('review-commit'));

      await waitFor(() => expect(apiClient.getEpicReview).toHaveBeenCalledTimes(2));
      expect(sent).toEqual([['findings/actions/finish', {}]]);
    });
  });

  it('keeps the review open with the typed reason when a drop is refused', async () => {
    vi.spyOn(apiClient, 'getEpicReview').mockResolvedValue(mockReview);
    vi.spyOn(apiClient, 'actOnReviewItem').mockRejectedValue(
      Object.assign(new Error('conflict'), { status: 409, body: { error: 'conflict' } }),
    );
    await renderEpicView();
    await fireEvent.click(await screen.findByRole('tab', { name: /Reviews/ }));
    await fireEvent.click(await screen.findByTestId('open-findings-review'));
    await fireEvent.input(screen.getByTestId('review-drop-reason'), {
      target: { value: 'fixed with the last landing' },
    });

    await fireEvent.click(screen.getByTestId('review-drop'));

    expect(await screen.findByTestId('review-notice')).toHaveTextContent(
      /F-0004: the review act did not go through: /,
    );
    expect(screen.getByTestId('review-drop-reason')).toHaveValue('fixed with the last landing');
    expect(apiClient.getEpicReview).toHaveBeenCalledTimes(2);
  });

  it('opens the findings review on its first open item, with the counts the card shows', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    const review = vi.spyOn(apiClient, 'getEpicReview').mockResolvedValue(mockReview);
    render(EpicView);
    await screen.findByTestId('epic-title');

    await fireEvent.click(screen.getByRole('tab', { name: /Reviews/ }));
    await fireEvent.click(await screen.findByTestId('open-findings-review'));

    expect(review).toHaveBeenCalledWith('relay-hardening', 'findings');
    expect(await screen.findByTestId('review-modal')).toBeInTheDocument();
    expect(
      screen.getByRole('dialog', { name: 'relay-hardening · findings review' }),
    ).toBeInTheDocument();
    // F-0003 is decided; the review opens on F-0004, the first item still open.
    expect(screen.getByTestId('review-statement')).toHaveTextContent(
      'Reconnect loses the last event',
    );
    expect(screen.getByTestId('review-progress')).toHaveTextContent('1 of 3 decided');
    // The modal's open figure is the card's `open` figure.
    expect(screen.getByTestId('review-open-count')).toHaveTextContent('2 open');
    expect(screen.getByTestId('epic-findings')).toHaveTextContent('0 new · 2 open · 1 kept');
  });

  it('marks an item from outside the machine as untrusted text', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    vi.spyOn(apiClient, 'getEpicReview').mockResolvedValue(mockReview);
    render(EpicView);
    await screen.findByTestId('epic-title');

    await fireEvent.click(screen.getByRole('tab', { name: /Reviews/ }));
    await fireEvent.click(await screen.findByTestId('open-findings-review'));
    await fireEvent.click(screen.getByTestId('review-item-F-0005'));

    expect(screen.getByTestId('review-untrusted')).toHaveTextContent('untrusted');
  });

  it('opens the chat of the review about the item, and the item shows what an accepted proposal changed without a reload', async () => {
    const itemChat = '/api/v1/epics/relay-hardening/registers/findings/items/F-0004/chat';
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    let accepted = false;
    const review = vi.spyOn(apiClient, 'getEpicReview').mockImplementation(async () =>
      accepted
        ? {
            ...mockReview,
            decided: 2,
            items: mockReview.items.map((item) =>
              item.item_id === 'F-0004' ? { ...item, disposition: 'watch' } : item,
            ),
          }
        : mockReview,
    );
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const request = vi.spyOn(apiClient, 'request').mockImplementation(async (method, address) => {
      accepted = accepted || String(address).endsWith('/proposal/accept');
      return {
        id: 'C-0005',
        subject: { kind: 'epic', id: 'relay-hardening/findings/F-0004' },
        role: { name: 'decompose', model: 'sonnet' },
        scope: 'item',
        state: accepted ? 'chat.turn' : 'chat.read-back',
        context: { knows: [], as_of: '2026-12-29T10:00:00Z' },
        turns: [
          {
            turn_id: 'T-0500',
            kind: 'proposal',
            author: 'decompose',
            status: 'complete',
            format: 'markdown',
            untrusted: false,
            text: 'Watch it instead of fixing it now.',
            steps: [],
            refs: [],
            at: '2026-12-29T10:00:00Z',
          },
        ],
        proposal: {
          turn_id: 'T-0500',
          reply_turn_id: 'T-0499',
          kind: 'item',
          summary: 'Watch it instead of fixing it now.',
          before: 'open',
          after: 'watch',
          state: accepted ? 'applied' : 'open',
        },
        before: null,
      };
    });
    render(EpicView);
    await screen.findByTestId('epic-title');
    await fireEvent.click(screen.getByRole('tab', { name: /Reviews/ }));
    await fireEvent.click(await screen.findByTestId('open-findings-review'));
    expect(await screen.findByTestId('review-item-F-0004')).toHaveTextContent('open');
    const readsBefore = review.mock.calls.length;

    await fireEvent.click(screen.getByTestId('review-chat'));

    await waitFor(() => expect(request).toHaveBeenCalledWith('GET', itemChat));
    const column = within(screen.getByTestId('review-modal')).getByTestId('side-column');
    await fireEvent.click(await within(column).findByRole('button', { name: 'Accept' }));

    await waitFor(() =>
      expect(request).toHaveBeenCalledWith('POST', `${itemChat}/proposal/accept`, {
        turn_id: 'T-0500',
      }),
    );
    await waitFor(() => expect(screen.getByTestId('review-item-F-0004')).toHaveTextContent('watch'));
    expect(review).toHaveBeenCalledTimes(readsBefore + 1);
    expect(screen.getByTestId('review-progress')).toHaveTextContent('2 of 3 decided');
    expect(screen.getByTestId('review-changed-F-0004')).toHaveTextContent(
      'changed in the chat',
    );
    // The review stays open, with its chat beside the item.
    expect(screen.getByTestId('review-modal')).toContainElement(column);
  });

  it('shows that no task is measured yet where the epic reports none', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      ...mockResource,
      tokens: {
        total: {
          total: 0,
          input: 0,
          output: 0,
          measured: false,
          floor: false,
          measured_tasks: 0,
          not_measured_tasks: 0,
        },
        own: {
          total: 0,
          input: 0,
          output: 0,
          measured: false,
          floor: false,
          measured_tasks: 0,
          not_measured_tasks: 0,
        },
        plans: [],
        not_measured: true,
        not_measured_count: 0,
      },
    });
    render(EpicView);

    expect(await screen.findByTestId('epic-tokens')).toHaveTextContent('not measured');
  });

  it('folds and unfolds a workstream, keeping its counts in the folded row', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);

    await screen.findByTestId('workstream-WS-1');
    expect(screen.getByTestId('epic-row-relay-cursor-order')).toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('workstream-toggle-WS-1'));

    expect(screen.queryByTestId('epic-row-relay-cursor-order')).not.toBeInTheDocument();
    expect(screen.getByTestId('workstream-counts-WS-1')).toHaveTextContent(
      '1 shipped · 1 running · 2 staged',
    );

    await fireEvent.click(screen.getByTestId('workstream-toggle-WS-1'));
    expect(screen.getByTestId('epic-row-relay-cursor-order')).toBeInTheDocument();
  });

  it('writes an event at its wall time, not as an ISO timestamp', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('epic-title');

    await fireEvent.click(screen.getByRole('tab', { name: 'Events' }));

    const events = await screen.findByTestId('epic-events');
    expect(events).toHaveTextContent('relay-auth-v2 asks a decision');
    expect(events).not.toHaveTextContent('2026-10-16T12:40:00Z');
  });

  it('says that an epic has no sources instead of borrowing the plan-empty text', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({ ...mockResource, sources: [] });
    render(EpicView);
    await screen.findByTestId('epic-title');

    await fireEvent.click(screen.getByRole('tab', { name: 'Intent' }));

    expect(await screen.findByTestId('epic-sources-empty')).toHaveTextContent('no sources');
  });

  it('maps a two-word wire status to its catalogue key and dot', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      ...mockResource,
      workstreams: [
        {
          id: 'WS-1',
          name: 'Reconnect',
          open: true,
          rows: [
            { plan_id: 'relay-docs', title: 'relay-docs', status: 'handed back' },
            {
              plan_id: 'relay-auth-v2',
              title: 'relay-auth-v2',
              status: 'waiting for you',
            },
            // The queue's own word for a landed plan is `merged`: the row reads and counts as shipped.
            { plan_id: 'relay-landed', title: 'relay-landed', status: 'merged' },
          ],
        },
      ],
    });
    render(EpicView);

    const handedBack = await screen.findByTestId('epic-plan-status-relay-docs');
    expect(handedBack).toHaveTextContent('handed back');
    expect(screen.getByTestId('epic-plan-status-relay-auth-v2')).toHaveTextContent(
      'waiting for you',
    );
    expect(screen.getByTestId('epic-plan-status-relay-landed')).toHaveTextContent('shipped');
    expect(screen.getByTestId('workstream-counts-WS-1')).toHaveTextContent(
      '1 shipped · 1 waiting for you',
    );
  });

  it('marks an ended epic with how it ended, and keeps its tabs read-only', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      ...mockResource,
      state: 'ended',
      terminal_reason: 'completed',
    });
    render(EpicView);

    expect(await screen.findByTestId('epic-state')).toHaveTextContent('ended');
    expect(screen.getByTestId('epic-end')).toHaveTextContent('completed');
    // The same five tabs, read-only: no act of the running epic's bar, and no way into a review
    // that would offer the review's acts (`epic-view.adoc#tabs`).
    expect(screen.getAllByRole('tab')).toHaveLength(5);
    expect(screen.queryByTestId('action-next')).not.toBeInTheDocument();

    await fireEvent.click(screen.getByRole('tab', { name: /Reviews/ }));

    expect(await screen.findByTestId('epic-findings')).toHaveTextContent('0 new · 2 open · 1 kept');
    expect(screen.queryByTestId('open-findings-review')).not.toBeInTheDocument();
    expect(screen.queryByTestId('open-watches-review')).not.toBeInTheDocument();
  });

  it('draws the list-column form with only the plans grouped by workstream', async () => {
    runtimeStore.update((state) => ({
      ...state,
      openObject: { kind: 'plan', id: 'relay-cursor-order' },
    }));
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);

    expect(await screen.findByTestId('epic-list-column')).toBeInTheDocument();
    expect(screen.getByTestId('workstream-WS-1')).toHaveTextContent('Reconnect');
    expect(screen.getByTestId('epic-row-relay-cursor-order')).toBeInTheDocument();
    // Nothing of the other tabs: no tab list, no tokens line, no panel.
    expect(screen.queryAllByRole('tab')).toHaveLength(0);
    expect(screen.queryByTestId('epic-tokens')).not.toBeInTheDocument();
    expect(screen.queryByTestId('epic-panel-plans')).not.toBeInTheDocument();
    // Its head is the compact one.
    expect(screen.getByTestId('object-page')).toBeInTheDocument();
    expect(screen.queryByTestId('object-page-id')).not.toBeInTheDocument();
  });

  describe('the identity mark in the head', () => {
    const CL = { letters: 'CL', colour: 'indigo' };
    const RH = { letters: 'RH', colour: 'tone:1' };

    it('draws the epic’s mark on its project’s tile in place of the kind icon, beside the word', async () => {
      vi.spyOn(apiClient, 'getEpicProcess').mockResolvedValue({
        ...mockEpic,
        mark: RH,
        project_mark: CL,
      });
      vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);

      render(EpicView);
      await screen.findByTestId('epic-title');

      const kind = screen.getByTestId('object-page-kind');
      const mark = kind.querySelector('.epic-mark') as HTMLElement;
      expect(mark).toHaveAttribute('title', 'RH');
      // The title below names the epic, so the letters are not read before it.
      expect(mark).toHaveAttribute('aria-hidden', 'true');
      expect(mark.querySelector('.epic-mark__back')).not.toBeNull();
      expect(kind.querySelector('.kind-mark')).toBeNull();
      expect(kind).toHaveTextContent('epic');
      expect(kind.querySelector('.subject-mark__word')).not.toHaveClass('sr-only');
    });

    it('takes the mark from the epic’s resource where its process carries none', async () => {
      vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
        ...mockResource,
        mark: RH,
        project_mark: CL,
      });

      render(EpicView);
      await screen.findByTestId('epic-title');

      await waitFor(() =>
        expect(screen.getByTestId('object-page-kind').querySelector('.epic-mark')).toHaveAttribute(
          'title',
          'RH',
        ),
      );
    });

    it('draws the kind icon, and no mark, for an epic whose records carry none', async () => {
      vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);

      render(EpicView);
      await screen.findByTestId('epic-title');

      const kind = screen.getByTestId('object-page-kind');
      expect(kind.querySelector('.epic-mark')).toBeNull();
      expect(kind.querySelector('.kind-mark')).toHaveAttribute('data-kind', 'epic');
      expect(kind).toHaveTextContent('epic');
    });

    it.each([...IDENTITY_MARK_EVENTS])(
      'reads the epic again when %s announces a changed mark',
      async (event) => {
        let deliver: ((event: string) => void) | null = null;
        vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((onEvent) => {
          deliver = onEvent as (event: string) => void;
          return () => {};
        });
        const read = vi
          .spyOn(apiClient, 'getEpicResource')
          .mockResolvedValueOnce(mockResource)
          .mockResolvedValue({ ...mockResource, mark: RH, project_mark: CL });
        render(EpicView);
        await screen.findByTestId('epic-workstreams');
        expect(screen.getByTestId('object-page-kind').querySelector('.epic-mark')).toBeNull();

        deliver!(event);

        await waitFor(() => expect(read).toHaveBeenCalledTimes(2));
        await waitFor(() =>
          expect(
            screen.getByTestId('object-page-kind').querySelector('.epic-mark'),
          ).toHaveAttribute('title', 'RH'),
        );
      },
    );

    it('draws the changed mark the resource read brings when the process read of the refresh fails', async () => {
      let deliver: ((event: string) => void) | null = null;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((onEvent) => {
        deliver = onEvent as (event: string) => void;
        return () => {};
      });
      vi.spyOn(apiClient, 'getEpicProcess')
        .mockResolvedValueOnce({ ...mockEpic, mark: RH, project_mark: CL })
        .mockRejectedValue(new Error('offline'));
      vi.spyOn(apiClient, 'getEpicResource')
        .mockResolvedValueOnce({ ...mockResource, mark: RH, project_mark: CL })
        .mockResolvedValue({
          ...mockResource,
          mark: { letters: 'R2', colour: 'tone:3' },
          project_mark: CL,
        });
      render(EpicView);
      await screen.findByTestId('epic-workstreams');
      expect(screen.getByTestId('object-page-kind').querySelector('.epic-mark')).toHaveAttribute(
        'title',
        'RH',
      );

      deliver!('epic.mark_changed');

      // The process on screen is the old one and still names RH: the resource answered last.
      await waitFor(() =>
        expect(screen.getByTestId('object-page-kind').querySelector('.epic-mark')).toHaveAttribute(
          'title',
          'R2',
        ),
      );
    });
  });

  it('says a rejected refresh failed while the last read stays on screen', async () => {
    let deliver: ((event: string) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((onEvent) => {
      deliver = onEvent as (event: string) => void;
      return () => {};
    });
    vi.spyOn(apiClient, 'getEpicResource')
      .mockResolvedValueOnce(mockResource)
      .mockRejectedValueOnce(new ClientError('network_offline'));

    render(EpicView);
    await screen.findByTestId('epic-workstreams');

    deliver!('epic.row_changed');

    const stale = await screen.findByTestId('epic-resource-stale');
    expect(stale).toHaveTextContent(
      'The epic could not be read; what stands below is the last read.',
    );
    // The last read stays on screen rather than being replaced by a blank page.
    expect(screen.getByTestId('epic-workstreams')).toBeInTheDocument();
    expect(screen.getByTestId('epic-resource-retry')).toBeInTheDocument();
  });

  it('keeps the failed-read banner while its retry runs, and takes it down on a read', async () => {
    let deliver: ((event: string) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((onEvent) => {
      deliver = onEvent as (event: string) => void;
      return () => {};
    });
    let release: () => void = () => {};
    const resource = vi
      .spyOn(apiClient, 'getEpicResource')
      .mockResolvedValueOnce(mockResource)
      .mockRejectedValueOnce(new ClientError('network_offline'))
      .mockImplementationOnce(
        () =>
          new Promise<EpicResource>((resolve) => {
            release = () => resolve(mockResource);
          }),
      );

    render(EpicView);
    await screen.findByTestId('epic-workstreams');
    deliver!('epic.row_changed');
    await screen.findByTestId('epic-resource-stale');

    await fireEvent.click(screen.getByTestId('epic-resource-retry'));

    // The banner stays, and its act says the read runs, until a read answers.
    expect(screen.getByTestId('epic-resource-stale')).toBeInTheDocument();
    const retry = screen.getByTestId('epic-resource-retry');
    expect(retry).toHaveAttribute('aria-busy', 'true');
    expect(retry).toBeDisabled();
    release();
    await waitFor(() => expect(resource).toHaveBeenCalledTimes(3));
    await waitFor(() =>
      expect(screen.queryByTestId('epic-resource-stale')).not.toBeInTheDocument(),
    );
  });

  it('keeps the failed first read on screen while an event re-reads it', async () => {
    let deliver: ((event: string) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((onEvent) => {
      deliver = onEvent as (event: string) => void;
      return () => {};
    });
    let release: () => void = () => {};
    const process = vi
      .spyOn(apiClient, 'getEpicProcess')
      .mockRejectedValueOnce(new ClientError('network_offline'))
      .mockImplementationOnce(
        () =>
          new Promise((_resolve, reject) => {
            release = () => reject(new ClientError('network_offline'));
          }),
      );
    vi.spyOn(apiClient, 'getEpicResource').mockRejectedValue(new ClientError('network_offline'));

    render(EpicView);
    await screen.findByTestId('epic-error');

    deliver!('epic.row_changed');

    // While the re-read runs the failure stays on screen: the code that cleared it at the start of a
    // read blanked the page here, under a bar that still said the read runs.
    await waitFor(() => expect(process).toHaveBeenCalledTimes(2));
    try {
      expect(screen.getByTestId('epic-error')).toHaveTextContent('The machine is not reachable');
    } finally {
      release();
    }
    expect(await screen.findByTestId('epic-error')).toBeInTheDocument();
  });

  it('keeps the failed first read on screen while its retry runs', async () => {
    let release: () => void = () => {};
    const process = vi
      .spyOn(apiClient, 'getEpicProcess')
      .mockRejectedValueOnce(new ClientError('network_offline'))
      .mockImplementationOnce(
        () =>
          new Promise((_resolve, reject) => {
            release = () => reject(new ClientError('network_offline'));
          }),
      );
    vi.spyOn(apiClient, 'getEpicResource').mockRejectedValue(new ClientError('network_offline'));

    render(EpicView);
    await screen.findByTestId('epic-error');

    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    // The retry runs on the error it belongs to: no skeleton replaces it, and its act says so.
    expect(screen.getByTestId('epic-error')).toBeInTheDocument();
    expect(screen.queryByTestId('epic-loading')).not.toBeInTheDocument();
    await waitFor(() => expect(process).toHaveBeenCalledTimes(2));
    expect(screen.getByRole('button', { name: 'Try again' })).toHaveAttribute('aria-busy', 'true');

    release();
    await waitFor(() => expect(screen.getByTestId('epic-error')).toBeInTheDocument());
  });

  it('takes Next plan out of a stale resource and refuses the act until a read answers', async () => {
    let deliver: ((event: string) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((onEvent) => {
      deliver = onEvent as (event: string) => void;
      return () => {};
    });
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    });
    vi.spyOn(apiClient, 'getEpicResource')
      .mockResolvedValueOnce(mockResource)
      .mockRejectedValueOnce(new ClientError('network_offline'));

    render(EpicView);
    expect(await screen.findByTestId('epic-next-plan')).toHaveTextContent(
      'Next plan: relay-reconnect-metrics',
    );

    deliver!('epic.row_changed');
    await screen.findByTestId('epic-resource-stale');

    // A stale read names no next plan, and the act waits for a read that answers.
    expect(screen.queryByTestId('epic-next-plan')).not.toBeInTheDocument();
    const next = screen.getByTestId('action-next');
    expect(next).toHaveAttribute('aria-disabled', 'true');
    expect(next).toHaveAttribute(
      'title',
      'The epic could not be read; try again before the next plan starts.',
    );
  });

  it('disables Next plan with why no plan can start, and the end counts every plan by state (WR2-134, WR2-133)', async () => {
    const blocked: EpicResource = {
      ...mockResource,
      running: 1,
      scope: 3,
      workstreams: [
        {
          id: 'WS-1',
          name: 'Reconnect',
          open: true,
          rows: [
            { plan_id: 'relay-auth-v2', title: 'Relay auth', status: 'running' },
            { plan_id: 'relay-paused', title: 'Relay paused', status: 'paused' },
            {
              plan_id: 'relay-docs',
              title: 'Relay docs',
              status: 'staged',
              wait_reason: 'overlap',
              wait_plan_id: 'relay-auth-v2',
            },
            { plan_id: 'relay-wait', title: 'Relay wait', status: 'waiting for you' },
            { plan_id: 'relay-ended', title: 'Relay ended', status: 'ended' },
            { plan_id: 'relay-handed', title: 'Relay handed back', status: 'handed back' },
          ],
        },
      ],
    };
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(blocked);
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [
        { action: 'next', available: true },
        { action: 'cancel', available: true },
        { action: 'chat', available: true },
      ],
    });
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockRejectedValue(new Error('none'));
    render(EpicView);
    await screen.findByTestId('action-next');

    const next = await screen.findByTestId('action-next');
    expect(next).toHaveAttribute('aria-disabled', 'true');
    expect(next).toHaveAttribute(
      'title',
      'No plan can start: relay-auth-v2 running; relay-paused paused; relay-docs waits: overlap with relay-auth-v2; relay-wait waiting for you',
    );

    await fireEvent.click(screen.getByTestId('action-bar-overflow'));
    await fireEvent.click(await screen.findByTestId('action-cancel'));
    expect(await screen.findByTestId('epic-cancel-plans')).toHaveTextContent(
      '1 running · 1 paused · 1 staged · 1 waiting for you',
    );
  });

  it('disables Next plan with no row to name when the epic has no plans (WR2-134)', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      ...mockResource,
      workstreams: [],
    });
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    });
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockRejectedValue(new Error('none'));
    render(EpicView);
    const next = await screen.findByTestId('action-next');
    expect(next).toHaveAttribute('aria-disabled', 'true');
    expect(next).toHaveAttribute('title', 'No plan can start: no plans');
  });

  it('keeps Next enabled for a staged plan that waits only for scope and opens the over-scope dialogue (WR2-134)', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      ...mockResource,
      running: 3,
      scope: 3,
      workstreams: [
        {
          id: 'WS-1',
          name: 'Reconnect',
          open: true,
          rows: [
            { plan_id: 'relay-running', title: 'Relay running', status: 'running' },
            {
              plan_id: 'relay-scope',
              title: 'Relay scope',
              status: 'staged',
              wait_reason: 'scope',
            },
          ],
        },
      ],
    });
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    });
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockRejectedValue(new Error('none'));
    render(EpicView);
    const next = await screen.findByTestId('action-next');
    expect(next).not.toHaveAttribute('aria-disabled', 'true');
    await fireEvent.click(next);
    const dialog = await screen.findByTestId('control-dialog-over-scope');
    expect(dialog).toHaveTextContent('relay-scope');
  });

  it('names every tab panel after its own tab', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);

    expect(await screen.findByRole('tabpanel', { name: 'Plans' })).toBe(
      screen.getByTestId('epic-panel-plans'),
    );

    await fireEvent.click(screen.getByRole('tab', { name: 'Intent' }));
    expect(screen.getByRole('tabpanel', { name: 'Intent' })).toBe(
      screen.getByTestId('epic-panel-intent'),
    );
  });

  it('draws the failed-read banner in the compact list column too', async () => {
    runtimeStore.update((state) => ({
      ...state,
      openObject: { kind: 'plan', id: 'relay-cursor-order' },
    }));
    let deliver: ((event: string) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((onEvent) => {
      deliver = onEvent as (event: string) => void;
      return () => {};
    });
    vi.spyOn(apiClient, 'getEpicResource')
      .mockResolvedValueOnce(mockResource)
      .mockRejectedValueOnce(new ClientError('network_offline'));

    render(EpicView);
    await screen.findByTestId('epic-list-column');

    deliver!('epic.row_changed');

    const stale = await screen.findByTestId('epic-resource-stale');
    expect(stale).toHaveTextContent('The epic could not be read');
    expect(screen.getByTestId('epic-resource-retry')).toBeInTheDocument();
  });

  it('reserves no notice space while the read answers', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);

    render(EpicView);
    await screen.findByTestId('epic-workstreams');

    // The notice slot is supplied for the failure states alone: an empty wrapper would add its gap.
    expect(screen.queryByTestId('object-page-notice')).not.toBeInTheDocument();
  });

  it('follows the epic the route switches to in place', async () => {
    const secondEpic: EpicProcess = { ...mockEpic, epic_id: 'relay-v2', title: 'relay-v2' };
    const secondResource: EpicResource = {
      ...mockResource,
      epic_id: 'relay-v2',
      workstreams: [
        {
          id: 'WS-9',
          name: 'Second workstream',
          open: true,
          rows: [{ plan_id: 'second-plan', title: 'Second plan', status: 'staged' }],
        },
      ],
    };
    vi.spyOn(apiClient, 'getEpicProcess').mockImplementation(async (id: string) =>
      id === 'relay-v2' ? secondEpic : mockEpic,
    );
    vi.spyOn(apiClient, 'getEpicResource').mockImplementation(async (id: string) =>
      id === 'relay-v2' ? secondResource : mockResource,
    );
    vi.spyOn(apiClient, 'getEpicIntent').mockImplementation(async (id: string) => ({
      epic_id: id,
      destination: `destination of ${id}`,
      done_when: [],
      non_goals: [],
      not_yet_specified: [],
      plans: [],
    }));
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-v2',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    });

    render(EpicView);
    await screen.findByTestId('epic-row-relay-docs');

    runtimeStore.update((state) => ({ ...state, selectedEpicId: 'relay-v2' }));

    expect(await screen.findByTestId('epic-row-second-plan')).toBeInTheDocument();
    expect(screen.queryByTestId('epic-row-relay-docs')).not.toBeInTheDocument();
    expect(screen.getByTestId('epic-title')).toHaveTextContent('relay-v2');
    // The acts follow B too: the bar names B's next plan, never A's.
    expect(screen.getByTestId('action-next')).toHaveTextContent('Next plan: second-plan');
    await fireEvent.click(screen.getByRole('tab', { name: 'Intent' }));
    expect(await screen.findByTestId('epic-destination')).toHaveTextContent(
      'destination of relay-v2',
    );
  });

  it('clears a failed read’s error when the route switches to another epic', async () => {
    // Arrange: A's reads fail, so its error pattern stands before the switch.
    let releaseB: ((value: EpicProcess) => void) | undefined;
    vi.spyOn(apiClient, 'getEpicProcess').mockImplementation((id: string) =>
      id === 'relay-v2'
        ? new Promise<EpicProcess>((resolve) => (releaseB = resolve))
        : Promise.reject(new ClientError('network_offline')),
    );
    vi.spyOn(apiClient, 'getEpicResource').mockRejectedValue(new ClientError('network_offline'));

    render(EpicView);
    expect(await screen.findByTestId('epic-error')).toHaveTextContent(
      'The machine is not reachable',
    );

    // Act: the route switches to B while B's read is still pending.
    runtimeStore.update((state) => ({ ...state, selectedEpicId: 'relay-v2' }));

    // Assert: B's skeleton stands and A's error is gone, not carried over A's busy retry.
    expect(await screen.findByTestId('epic-loading')).toBeInTheDocument();
    expect(screen.queryByTestId('epic-error')).not.toBeInTheDocument();
    expect(screen.queryByTestId('epic-resource-error')).not.toBeInTheDocument();

    releaseB?.({ ...mockEpic, epic_id: 'relay-v2', title: 'relay-v2' });
    expect(await screen.findByTestId('epic-title')).toHaveTextContent('relay-v2');
  });

  it('stores the epic’s title beside its resource and clears it on a switch', async () => {
    vi.spyOn(apiClient, 'getEpicProcess').mockImplementation((id: string) =>
      id === 'relay-v2'
        ? new Promise<EpicProcess>(() => {})
        : Promise.resolve({ ...mockEpic, title: 'Relay Hardening' }),
    );
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);

    render(EpicView);
    await screen.findByTestId('epic-title');

    expect(get(runtimeStore).currentEpicTitle).toEqual({
      epicId: 'relay-hardening',
      title: 'Relay Hardening',
    });

    // A switch clears the title at once, before the new epic's own read answers.
    runtimeStore.update((state) => ({ ...state, selectedEpicId: 'relay-v2' }));
    await waitFor(() => expect(get(runtimeStore).currentEpicTitle).toBeNull());
  });

  it('clears the epic title on destroy and drops a read that answers afterwards', async () => {
    let deliver: ((event: string) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      deliver = callback as (event: string) => void;
      return () => {};
    });
    let release: ((value: EpicProcess) => void) | undefined;
    const read = vi
      .spyOn(apiClient, 'getEpicProcess')
      .mockResolvedValueOnce({ ...mockEpic, title: 'Relay Hardening' })
      .mockImplementationOnce(() => new Promise<EpicProcess>((resolve) => (release = resolve)));
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);

    const { unmount } = render(EpicView);
    await screen.findByTestId('epic-title');
    expect(get(runtimeStore).currentEpicTitle).toEqual({
      epicId: 'relay-hardening',
      title: 'Relay Hardening',
    });

    // A reload is still pending when the view goes away.
    deliver!('epic.row_changed');
    await waitFor(() => expect(read).toHaveBeenCalledTimes(2));

    unmount();
    expect(get(runtimeStore).currentEpicTitle).toBeNull();

    // The destroyed view's read answers: it must not write the title back.
    release?.({ ...mockEpic, title: 'Relay Hardening' });
    await tick();
    await tick();
    expect(get(runtimeStore).currentEpicTitle).toBeNull();
  });

  it('lets the older of two overlapping reads finish last without replacing the newer one', async () => {
    let release: () => void = () => {};
    const resource = vi
      .spyOn(apiClient, 'getEpicResource')
      .mockImplementationOnce(
        () =>
          new Promise<EpicResource>((resolve) => {
            release = () => resolve(mockResource);
          }),
      )
      .mockResolvedValueOnce({
        ...mockResource,
        workstreams: [
          {
            id: 'WS-2',
            name: 'Newer',
            open: true,
            rows: [{ plan_id: 'newer-plan', title: 'Newer plan', status: 'staged' }],
          },
        ],
      });

    render(EpicView);
    await waitFor(() => expect(resource).toHaveBeenCalledTimes(1));

    runtimeStore.update((state) => ({ ...state, selectedEpicId: 'relay-newer' }));
    expect(await screen.findByTestId('epic-row-newer-plan')).toBeInTheDocument();

    release();
    await waitFor(() => expect(resource).toHaveBeenCalledTimes(2));
    // The older read answers last: its continuation runs on the microtask queue, so two ticks let it
    // (and the DOM it would write) run before the assertions — the call count alone is no barrier.
    await tick();
    await tick();
    expect(screen.getByTestId('epic-row-newer-plan')).toBeInTheDocument();
    expect(screen.queryByTestId('epic-row-relay-docs')).not.toBeInTheDocument();
    expect(screen.queryByTestId('epic-resource-stale')).not.toBeInTheDocument();
  });

  it('reloads the epic on a row change and ignores an event it does not show', async () => {
    let deliver: ((event: string) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((onEvent) => {
      deliver = onEvent as (event: string) => void;
      return () => {};
    });
    const resource = vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);

    await screen.findByTestId('epic-title');
    expect(resource).toHaveBeenCalledTimes(1);

    deliver!('epic.row_changed');
    await waitFor(() => expect(resource).toHaveBeenCalledTimes(2));

    deliver!('stream.closed');
    // The subscription handler and the reload it would start both run synchronously, so the
    // count right after the delivery is decisive: a refresh would already have called the API.
    expect(resource).toHaveBeenCalledTimes(2);
  });

  it('updates the event list when a live event arrives', async () => {
    let deliver: ((event: string) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((onEvent) => {
      deliver = onEvent as (event: string) => void;
      return () => {};
    });
    const resource = vi
      .spyOn(apiClient, 'getEpicResource')
      .mockResolvedValueOnce(mockResource)
      .mockResolvedValueOnce({
        ...mockResource,
        events: [
          { at: '2026-10-16T12:45:00Z', text: 'relay-auth-v2 asks a decision' },
          { at: '2026-10-16T12:41:00Z', text: 'relay-reconnect-metrics started (3 of 3 at once)' },
        ],
      });
    render(EpicView);

    await screen.findByTestId('epic-title');
    await fireEvent.click(screen.getByRole('tab', { name: 'Events' }));
    deliver!('epic.row_changed');

    await waitFor(() =>
      expect(screen.getByTestId('epic-events')).toHaveTextContent(
        'relay-reconnect-metrics started (3 of 3 at once)',
      ),
    );
    expect(resource).toHaveBeenCalledTimes(2);
  });

  /** @param value the filter text */
  async function typeFilter(value: string): Promise<void> {
    const input = await screen.findByTestId('filter-input');
    await fireEvent.input(input, { target: { value } });
  }

  it('filters the workstream plans by plan, status, and workstream name', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('workstream-WS-1');
    expect(screen.getAllByTestId(/epic-row-/)).toHaveLength(4);

    await typeFilter('relay-docs');
    expect(screen.getAllByTestId(/epic-row-/)).toHaveLength(1);
    expect(screen.getByTestId('epic-row-relay-docs')).toBeInTheDocument();
    expect(screen.getByTestId('workstream-counts-WS-1')).toHaveTextContent('1 staged');

    await typeFilter('running');
    expect(screen.getAllByTestId(/epic-row-/)).toHaveLength(1);
    expect(screen.getByTestId('epic-row-relay-cursor-order')).toBeInTheDocument();

    await typeFilter('Reconnect');
    expect(screen.getAllByTestId(/epic-row-/)).toHaveLength(4);
  });

  it('filters the workstream plans by a wait reason and its overlap file', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('workstream-WS-1');

    await typeFilter('overlap');
    expect(screen.getAllByTestId(/epic-row-/)).toHaveLength(1);
    expect(screen.getByTestId('epic-row-relay-docs')).toBeInTheDocument();

    await typeFilter('Docs.java');
    expect(screen.getAllByTestId(/epic-row-/)).toHaveLength(1);
    expect(screen.getByTestId('epic-row-relay-docs')).toBeInTheDocument();
  });

  it('shows a no-match state and drops the empty workstream', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('workstream-WS-1');

    await typeFilter('nothing-matches-this');

    expect(await screen.findByTestId('epic-filter-empty')).toHaveTextContent(
      'Nothing matches the filter.',
    );
    expect(screen.queryByTestId('workstream-WS-1')).not.toBeInTheDocument();
  });

  it('opens a folded workstream while a filter is active', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('workstream-WS-1');
    await fireEvent.click(screen.getByTestId('workstream-toggle-WS-1'));
    expect(screen.queryByTestId('epic-row-relay-docs')).not.toBeInTheDocument();

    await typeFilter('relay-docs');

    expect(screen.getByTestId('epic-row-relay-docs')).toBeInTheDocument();
  });

  it('keeps a folded workstream folded for a query of punctuation alone, which is no filter', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    render(EpicView);
    await screen.findByTestId('workstream-WS-1');
    await fireEvent.click(screen.getByTestId('workstream-toggle-WS-1'));
    expect(screen.queryByTestId('epic-row-relay-docs')).not.toBeInTheDocument();

    await typeFilter('...');

    expect(screen.getByTestId('workstream-WS-1')).toBeInTheDocument();
    expect(screen.queryByTestId('epic-row-relay-docs')).not.toBeInTheDocument();
  });

  it('asks about the full scope with the unknown count text when the epic resource omits running', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    });
    const resourceWithoutRunning: EpicResource = {
      ...mockResource,
      running: null,
    };
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(resourceWithoutRunning);
    render(EpicView);

    expect(await screen.findByTestId('epic-scope')).toHaveTextContent('? of 3 at once');

    const next = await screen.findByTestId('action-next');
    expect(next).not.toBeDisabled();

    await fireEvent.click(next);

    const question = await screen.findByTestId('over-scope');
    expect(question).toHaveTextContent(
      'How many plans run is not known; relay-hardening may run 3 at once, and the next plan, relay-reconnect-metrics, waits for a free place.',
    );
  });

  it('renders the unknown count badge when running is undefined and asks about the full scope', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    });
    const resourceWithUndefinedRunning: EpicResource = {
      ...mockResource,
    };
    delete resourceWithUndefinedRunning.running;
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(resourceWithUndefinedRunning);
    render(EpicView);

    expect(await screen.findByTestId('epic-scope')).toHaveTextContent('? of 3 at once');

    const next = await screen.findByTestId('action-next');
    expect(next).not.toBeDisabled();

    await fireEvent.click(next);

    const question = await screen.findByTestId('over-scope');
    expect(question).toHaveTextContent(
      'How many plans run is not known; relay-hardening may run 3 at once, and the next plan, relay-reconnect-metrics, waits for a free place.',
    );
  });

  it('carries Up in the epic’s column where the window shows it alone, once (D3, WR2-054)', async () => {
    render(EpicView);
    await screen.findByTestId('epic-title');
    // The column engine measures its own container: at this width the window has room for the
    // object column only, so the work list and its Up are not rendered.
    reportBox(screen.getByTestId('triage-page'), 700, 800);

    const holder = await screen.findByTestId('epic-view-up');

    expect(holder.querySelector('[data-testid="up-link"]')).toHaveAttribute(
      'href',
      '/overview?project=pm-mcp-clients',
    );
    expect(holder).toHaveTextContent('pm-mcp-clients');
    expect(screen.getAllByTestId('up-link')).toHaveLength(1);
    expect(screen.queryByTestId('work-list-column')).toBeNull();
    expect(screen.getByTestId('triage-detail')).toContainElement(holder);
  });

  it('carries Up once above 1023 px, in the work list column (D3)', async () => {
    render(EpicView);

    await screen.findByTestId('epic-title');
    await waitFor(() => expect(screen.getAllByTestId('up-link')).toHaveLength(1));

    expect(screen.queryByTestId('epic-view-up')).toBeNull();
    expect(screen.getByTestId('up-link')).toHaveAttribute(
      'href',
      '/overview?project=pm-mcp-clients',
    );
  });

  it('opens the page of the epic with its chat from the compact head beside a plan', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'landing',
    } as never);
    runtimeStore.update((state) => ({
      ...state,
      openObject: { kind: 'plan', id: 'fix-relay' },
    }));

    render(EpicView);
    await screen.findByTestId('epic-title');
    expect(screen.queryByTestId('side-column')).toBeNull();
    await fireEvent.click(await screen.findByTestId('action-chat'));

    // The list column has no side column of its own: the act opens the epic's page, whose side
    // column holds the chat, and the plan that stood beside the epic leaves the address.
    await waitFor(() => expect(window.location.pathname).toBe('/epics/relay-hardening'));
    expect(window.location.search).toContain('chat=open');
    expect(window.location.search).not.toContain('open=plan');
    expect(get(runtimeStore).chatOpen).toBe(true);
    expect(await screen.findByTestId('side-column')).toBeInTheDocument();
  });

  it('connects no chat store for an epic that stands in a list column', async () => {
    const request = vi.spyOn(apiClient, 'request');
    runtimeStore.update((state) => ({
      ...state,
      chatOpen: true,
      chatTurn: null,
      openObject: { kind: 'plan', id: 'fix-relay' },
    }));

    render(EpicView);
    await screen.findByTestId('epic-title');

    expect(screen.queryByTestId('side-column')).toBeNull();
    const chatReads = request.mock.calls.filter(([, path]) => String(path).endsWith('/chat'));
    expect(chatReads).toHaveLength(0);
  });

  it('opens the epic chat in the side column from chat=open and hides it by replacing the address', async () => {
    const chat = {
      id: 'C-0002',
      subject: { kind: 'epic', id: 'relay-hardening' },
      role: { name: 'decompose', model: 'sonnet' },
      scope: 'epic',
      state: 'chat.open',
      context: { knows: [], as_of: '2026-10-14T10:00:00Z' },
      proposal: null,
      turns: [],
      before: null,
    };
    let emit: (event: string, data: unknown) => void = () => {};
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, onEvent) => {
      emit = onEvent;
      return () => {};
    });
    vi.spyOn(apiClient, 'request').mockImplementation((_method, path) => {
      const target = String(path);
      if (target.endsWith('/chat')) {
        return Promise.resolve(chat) as never;
      }
      if (target.endsWith('/actions')) {
        return Promise.resolve({ state: 'running' }) as never;
      }
      if (target.endsWith('/holds')) {
        return Promise.resolve([]) as never;
      }
      return Promise.resolve({}) as never;
    });
    runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));

    render(EpicView);
    await screen.findByTestId('chat');

    expect(screen.getByTestId('side-column')).toBeInTheDocument();
    const { sentFrom } = allowDictation();
    const field = screen.getByRole('textbox', { name: 'Your message' });
    expect((await sentFrom(field)).project).toBe(mockResource.project_id);

    // A draft typed here stays with the chat across a hide.
    await fireEvent.input(screen.getByRole('textbox', { name: 'Your message' }), {
      target: { value: 'half a thought' },
    });
    await fireEvent.click(screen.getByTestId('side-column').querySelector('button') as HTMLElement);

    await waitFor(() => expect(screen.queryByTestId('side-column')).toBeNull());
    expect(get(runtimeStore).chatOpen).toBe(false);

    // A reply that arrives while the chat is hidden is counted on the epic's chat act.
    emit('chat.turn.completed', {
      chat_id: 'C-0002',
      turn_id: 'T-9003',
      kind: 'message',
      status: 'complete',
      untrusted: false,
      text: 'A reply that arrived meanwhile.',
    });
    await waitFor(() =>
      expect(
        screen.getByTestId('action-chat').querySelector('[data-testid="count-badge"]'),
      ).not.toBeNull(),
    );

    await fireEvent.click(screen.getByTestId('action-chat'));
    await screen.findByTestId('side-column');
    expect(screen.getByRole('textbox', { name: 'Your message' })).toHaveValue('half a thought');
  });

  /**
   * @param overrides fields the test names
   * @returns the ended epic's chat as the mock serves it: scope `archive`, its transcript kept
   */
  function endedEpicChat(overrides: Record<string, unknown> = {}) {
    return {
      id: 'C-0031',
      subject: { kind: 'epic', id: 'relay-hardening' },
      role: { name: 'decompose', model: 'sonnet' },
      scope: 'archive',
      state: 'chat.turn',
      context: { knows: [], as_of: '2026-10-14T10:00:00Z' },
      proposal: null,
      turns: [
        {
          turn_id: 'T-0206',
          kind: 'message',
          author: 'operator',
          status: 'complete',
          format: 'plain',
          untrusted: false,
          model: null,
          text: 'Why was it cancelled?',
          steps: [],
          refs: [],
          at: '2026-10-14T10:00:00Z',
          reason: null,
          lines: [],
        },
        {
          turn_id: 'T-0207',
          kind: 'message',
          author: 'decompose',
          status: 'complete',
          format: 'markdown',
          untrusted: false,
          model: 'sonnet',
          text: 'You cancelled it: replaced by relay-v2.',
          steps: [],
          refs: [],
          at: '2026-10-14T10:00:00Z',
          reason: null,
          lines: [],
        },
      ],
      before: null,
      ...overrides,
    };
  }

  it('puts the chat of an ended epic into the side column, and not into the panel of its acts', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      ...mockResource,
      state: 'ended',
      terminal_reason: 'completed',
    });
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const request = vi.spyOn(apiClient, 'request').mockImplementation((_method, path) => {
      if (String(path) === '/api/v1/epics/relay-hardening/chat') {
        return Promise.resolve(endedEpicChat()) as never;
      }
      return Promise.resolve({}) as never;
    });
    runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));

    render(EpicView);

    // The address's chat stands beside the ended epic like any other: the side column holds the
    // one chat of the page, which reads the epic's own chat about its archived record.
    const column = await screen.findByTestId('side-column');
    expect(screen.getByTestId('triage-page')).toContainElement(column);
    const chat = await within(column).findByTestId('chat');
    expect(screen.getAllByTestId('chat')).toEqual([chat]);
    expect(screen.getByTestId('object-page')).not.toContainElement(chat);
    expect(
      await within(column).findByText('You cancelled it: replaced by relay-v2.'),
    ).toBeInTheDocument();
    expect(within(column).getByText('read only: the archive stays as it is')).toBeInTheDocument();
    const chatReads = request.mock.calls
      .filter(([, path]) => String(path).endsWith('/chat'))
      .map(([method, path]) => `${method} ${path}`);
    // By the epic, never by its project or a plan of it.
    expect(chatReads).toEqual(['GET /api/v1/epics/relay-hardening/chat']);

    // Hidden, the focus goes to the page's chat act: the address opened this chat, no act did.
    await fireEvent.click(within(column).getByRole('button', { name: 'Hide the chat' }));
    await waitFor(() => expect(screen.queryByTestId('side-column')).toBeNull());
    expect(get(runtimeStore).chatOpen).toBe(false);
    await waitFor(() => expect(document.activeElement).toBe(screen.getByTestId('action-chat')));
  });

  it('answers a message in an ended epic’s chat and shows the reply', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      ...mockResource,
      state: 'ended',
      terminal_reason: 'completed',
    });
    let emit: (event: string, data: unknown) => void = () => {};
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, onEvent) => {
      emit = onEvent as (event: string, data: unknown) => void;
      return () => {};
    });
    const request = vi.spyOn(apiClient, 'request').mockImplementation((_method, path) => {
      const target = String(path);
      if (target === '/api/v1/epics/relay-hardening/chat') {
        return Promise.resolve(endedEpicChat()) as never;
      }
      if (target === '/api/v1/epics/relay-hardening/chat/turns') {
        return Promise.resolve({ turn_id: 'T-0209' }) as never;
      }
      return Promise.resolve({}) as never;
    });
    runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));

    render(EpicView);

    expect(await screen.findByTestId('chat')).toBeInTheDocument();
    expect(await screen.findByText('You cancelled it: replaced by relay-v2.')).toBeInTheDocument();

    const composer = screen.getByRole('textbox', { name: 'Your message' });
    await fireEvent.input(composer, { target: { value: 'What would a new attempt need?' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Send' }));
    await waitFor(() =>
      expect(request).toHaveBeenCalledWith(
        'POST',
        '/api/v1/epics/relay-hardening/chat/turns',
        expect.objectContaining({ text: 'What would a new attempt need?' }),
      ),
    );

    // The role's reply arrives through the epic's stream and stands in the transcript.
    emit('chat.turn.completed', {
      chat_id: 'C-0031',
      turn_id: 'T-0210',
      kind: 'message',
      status: 'complete',
      untrusted: false,
      text: 'A regression test for the reconnect.',
      refs: [],
      lines: [],
    });
    expect(await screen.findByText('A regression test for the reconnect.')).toBeInTheDocument();
  });

  it('still docks the live chat for a not-ended epic opened with chat=open', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockImplementation((_method, path) => {
      const target = String(path);
      if (target.endsWith('/chat')) {
        return Promise.resolve({
          id: 'C-0002',
          subject: { kind: 'epic', id: 'relay-hardening' },
          role: { name: 'decompose', model: 'sonnet' },
          scope: 'epic',
          state: 'chat.open',
          context: { knows: [], as_of: '2026-10-14T10:00:00Z' },
          proposal: null,
          turns: [],
          before: null,
        }) as never;
      }
      return Promise.resolve({}) as never;
    });
    runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));

    render(EpicView);

    expect(await screen.findByTestId('chat')).toBeInTheDocument();
    expect(screen.getByTestId('side-column')).toBeInTheDocument();
  });

  it('opens the running B’s chat only after B’s own read, releasing A’s stream once', async () => {
    let releaseB: ((value: EpicProcess) => void) | undefined;
    vi.spyOn(apiClient, 'getEpicProcess').mockImplementation((id: string) =>
      id === 'relay-v2'
        ? new Promise<EpicProcess>((resolve) => {
            releaseB = resolve;
          })
        : Promise.resolve(mockEpic),
    );
    vi.spyOn(apiClient, 'getEpicResource').mockImplementation(async (id: string) =>
      id === 'relay-v2' ? { ...mockResource, epic_id: 'relay-v2' } : mockResource,
    );
    const released = vi.fn();
    const pathEvents = vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(released);
    vi.spyOn(apiClient, 'request').mockImplementation((_method, path) => {
      const target = String(path);
      if (target.endsWith('/chat')) {
        return Promise.resolve({
          id: 'C-0002',
          subject: { kind: 'epic', id: 'relay-v2' },
          role: { name: 'decompose', model: 'sonnet' },
          scope: 'epic',
          state: 'chat.open',
          context: { knows: [], as_of: '2026-10-14T10:00:00Z' },
          proposal: null,
          turns: [],
          before: null,
        }) as never;
      }
      return Promise.resolve({}) as never;
    });
    runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));

    render(EpicView);
    expect(await screen.findByTestId('chat')).toBeInTheDocument();
    expect(pathEvents).toHaveBeenCalledTimes(1);

    runtimeStore.update((state) => ({ ...state, selectedEpicId: 'relay-v2' }));
    await tick();
    await tick();

    // B's read has not answered: A's stream is released, and no chat of B opens on a guess.
    await waitFor(() => expect(released).toHaveBeenCalledTimes(1));
    expect(pathEvents).toHaveBeenCalledTimes(1);

    releaseB?.({ ...mockEpic, epic_id: 'relay-v2', title: 'relay-v2' });
    await waitFor(() => expect(pathEvents).toHaveBeenCalledTimes(2));
    expect(String(pathEvents.mock.calls[1]?.[0])).toContain('/epics/relay-v2/events');
  });

  it('releases the running chat and draws the ended one when the open chat follows the view to an ended epic', async () => {
    const endedEpic: EpicProcess = {
      ...mockEpic,
      epic_id: 'relay-v2',
      title: 'relay-v2',
      state: 'ended',
    };
    const endedResource: EpicResource = {
      ...mockResource,
      epic_id: 'relay-v2',
      state: 'ended',
      terminal_reason: 'completed',
    };
    vi.spyOn(apiClient, 'getEpicProcess').mockImplementation(async (id: string) =>
      id === 'relay-v2' ? endedEpic : mockEpic,
    );
    vi.spyOn(apiClient, 'getEpicResource').mockImplementation(async (id: string) =>
      id === 'relay-v2' ? endedResource : mockResource,
    );
    const released = vi.fn();
    const pathEvents = vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(released);
    vi.spyOn(apiClient, 'request').mockImplementation((_method, path) => {
      const target = String(path);
      if (target === '/api/v1/epics/relay-v2/chat') {
        return Promise.resolve(
          endedEpicChat({ subject: { kind: 'epic', id: 'relay-v2' } }),
        ) as never;
      }
      if (target.endsWith('/chat')) {
        return Promise.resolve({
          id: 'C-0002',
          subject: { kind: 'epic', id: 'relay-hardening' },
          role: { name: 'decompose', model: 'sonnet' },
          scope: 'epic',
          state: 'chat.open',
          context: { knows: [], as_of: '2026-10-14T10:00:00Z' },
          proposal: null,
          turns: [],
          before: null,
        }) as never;
      }
      return Promise.resolve({}) as never;
    });
    runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));

    render(EpicView);
    // A's live chat docks, and the page subscribes to A's stream.
    await screen.findByTestId('chat');
    expect(
      pathEvents.mock.calls.some(([path]) =>
        String(path).includes('/epics/relay-hardening/events'),
      ),
    ).toBe(true);

    pathEvents.mockClear();
    runtimeStore.update((state) => ({ ...state, selectedEpicId: 'relay-v2' }));

    // B's own read has answered before anything is claimed about it.
    await waitFor(() => expect(get(runtimeStore).currentEpicResource?.epic_id).toBe('relay-v2'));
    expect(await screen.findByTestId('chat')).toBeInTheDocument();

    // A's stream is released once, and the chat about B's archive takes the side column: the view
    // itself subscribes to no live chat for B.
    await waitFor(() => expect(released).toHaveBeenCalledTimes(1));
    expect(
      await within(screen.getByTestId('side-column')).findByText('read only: the archive stays as it is'),
    ).toBeInTheDocument();
    // The ended chat's own store follows B's stream, exactly once: the view opened no live one.
    expect(
      pathEvents.mock.calls.filter(([path]) => String(path).includes('/epics/relay-v2/events')),
    ).toHaveLength(1);
  });

  it('opens no live chat stream for an epic whose first read fails', async () => {
    vi.spyOn(apiClient, 'getEpicProcess').mockRejectedValue(new ClientError('network_offline'));
    vi.spyOn(apiClient, 'getEpicResource').mockRejectedValue(new ClientError('network_offline'));
    const pathEvents = vi.spyOn(apiClient, 'subscribePathEvents');
    runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));

    render(EpicView);

    expect(await screen.findByTestId('epic-error')).toBeInTheDocument();
    // The epic's state is unknown, so the page docks no live chat and opens no stream.
    expect(screen.queryByTestId('side-column')).toBeNull();
    expect(pathEvents).not.toHaveBeenCalled();
  });

  it('opens the ended epic’s chat when a refresh reports the epic ended and its resource read fails', async () => {
    vi.spyOn(apiClient, 'getEpicProcess')
      .mockResolvedValueOnce(mockEpic)
      .mockResolvedValue({ ...mockEpic, state: 'ended' });
    vi.spyOn(apiClient, 'getEpicResource')
      .mockResolvedValueOnce(mockResource)
      .mockRejectedValue(new ClientError('network_offline'));
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockImplementation((_method, path) => {
      const target = String(path);
      if (target.endsWith('/chat')) {
        return Promise.resolve({
          id: 'C-0002',
          subject: { kind: 'epic', id: 'relay-hardening' },
          role: { name: 'decompose', model: 'sonnet' },
          scope: 'epic',
          state: 'chat.open',
          context: { knows: [], as_of: '2026-10-14T10:00:00Z' },
          proposal: null,
          turns: [],
          before: null,
        }) as never;
      }
      return Promise.resolve({}) as never;
    });
    let deliver: ((event: string) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((onEvent) => {
      deliver = onEvent as (event: string) => void;
      return () => {};
    });
    runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));

    render(EpicView);
    expect(await screen.findByTestId('chat')).toBeInTheDocument();

    // The runtime says the epic ended while its resource refresh fails: the fresh process state
    // decides, not the running resource the failed read left on screen.
    deliver!('scope.ended');

    // The chat about the archive replaces the live one in the side column.
    expect(
      await within(screen.getByTestId('side-column')).findByText('read only: the archive stays as it is'),
    ).toBeInTheDocument();
    expect(screen.getAllByTestId('chat')).toHaveLength(1);
  });

  it('keeps no live stream of an epic that ends while its chat is open', async () => {
    vi.spyOn(apiClient, 'getEpicProcess')
      .mockResolvedValueOnce(mockEpic)
      .mockResolvedValue({ ...mockEpic, state: 'ended' });
    vi.spyOn(apiClient, 'getEpicResource')
      .mockResolvedValueOnce(mockResource)
      .mockResolvedValue({ ...mockResource, state: 'ended', terminal_reason: 'completed' });
    // One release per stream, in the order the streams were opened: the live chat's is the first.
    const releases: Array<ReturnType<typeof vi.fn>> = [];
    const pathEvents = vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation(() => {
      const release = vi.fn();
      releases.push(release);
      return release;
    });
    vi.spyOn(apiClient, 'request').mockImplementation((_method, path) => {
      const target = String(path);
      if (target.endsWith('/chat')) {
        return Promise.resolve({
          id: 'C-0002',
          subject: { kind: 'epic', id: 'relay-hardening' },
          role: { name: 'decompose', model: 'sonnet' },
          scope: 'epic',
          state: 'chat.open',
          context: { knows: [], as_of: '2026-10-14T10:00:00Z' },
          proposal: null,
          turns: [],
          before: null,
        }) as never;
      }
      return Promise.resolve({}) as never;
    });
    let deliver: ((event: string) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((onEvent) => {
      deliver = onEvent as (event: string) => void;
      return () => {};
    });
    runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));

    render(EpicView);
    const column = await screen.findByTestId('side-column');
    expect(await within(column).findByTestId('chat')).toBeInTheDocument();
    expect(within(column).queryByText('read only: the archive stays as it is')).toBeNull();
    expect(pathEvents).toHaveBeenCalledTimes(1);

    deliver!('scope.ended');

    // The chat about the archive takes the live chat's place in the side column, and the page
    // releases the store it held: the stream the running epic's chat opened is closed, once, and
    // the one stream that is open then is the archive chat's own.
    expect(
      await within(screen.getByTestId('side-column')).findByText('read only: the archive stays as it is'),
    ).toBeInTheDocument();
    await waitFor(() => expect(releases[0]).toHaveBeenCalledTimes(1));
    expect(pathEvents).toHaveBeenCalledTimes(2);
    expect(releases[1]).not.toHaveBeenCalled();
    expect(get(runtimeStore).chatOpen).toBe(true);
  });

  describe('Up link at every width and parent isolation (PLAN-209 D3)', () => {
    const originalMatchMedia = window.matchMedia;

    function mockViewportWidth(narrow: boolean): void {
      window.matchMedia = vi.fn().mockReturnValue({
        matches: narrow,
        addEventListener: () => {},
        removeEventListener: () => {},
      }) as unknown as typeof window.matchMedia;
    }

    it('keeps Up visible at wide width when an unknown epic fails to load and no list column stands', async () => {
      mockViewportWidth(false);
      try {
        vi.spyOn(apiClient, 'getEpicProcess').mockRejectedValue(
          Object.assign(new Error('scope_not_found'), { status: 404 }),
        );
        vi.spyOn(apiClient, 'getEpicResource').mockRejectedValue(
          Object.assign(new Error('scope_not_found'), { status: 404 }),
        );
        runtimeStore.update((state) => ({
          ...state,
          selectedEpicId: 'unknown-epic',
          selectedProjectId: null,
          currentEpicResource: null,
        }));

        render(EpicView);
        await screen.findByTestId('epic-error');

        expect(screen.queryByTestId('work-list-column')).toBeNull();
        const upWrap = screen.getByTestId('epic-view-up');
        expect(upWrap.querySelector('[data-testid="up-link"]')).toHaveAttribute(
          'href',
          '/overview',
        );
      } finally {
        window.matchMedia = originalMatchMedia;
      }
    });

    it('shows Up immediately at narrow width while the first epic read is in flight', () => {
      mockViewportWidth(true);
      try {
        vi.spyOn(apiClient, 'getEpicProcess').mockReturnValue(new Promise(() => {}));
        vi.spyOn(apiClient, 'getEpicResource').mockReturnValue(new Promise(() => {}));
        runtimeStore.update((state) => ({
          ...state,
          selectedEpicId: 'relay-hardening',
          selectedProjectId: null,
          currentEpicResource: null,
        }));

        render(EpicView);

        expect(screen.getByTestId('epic-loading')).toBeInTheDocument();
        const upWrap = screen.getByTestId('epic-view-up');
        expect(upWrap.querySelector('[data-testid="up-link"]')).toHaveAttribute(
          'href',
          '/overview',
        );
      } finally {
        window.matchMedia = originalMatchMedia;
      }
    });

    it('names the parent from a cached resource of the shown epic during the first read', () => {
      mockViewportWidth(true);
      try {
        vi.spyOn(apiClient, 'getEpicProcess').mockReturnValue(new Promise(() => {}));
        vi.spyOn(apiClient, 'getEpicResource').mockReturnValue(new Promise(() => {}));
        runtimeStore.update((state) => ({
          ...state,
          selectedEpicId: 'relay-hardening',
          selectedProjectId: null,
          currentEpicResource: {
            epic_id: 'relay-hardening',
            project_id: 'pm-mcp-clients',
            display_name: 'pm-mcp-clients',
          } as unknown as EpicResource,
        }));

        render(EpicView);

        // L3-2: a cached resource of the *same* epic is enough while the read is pending, so the
        // Up names the project instead of the lens.
        expect(screen.getByTestId('epic-loading')).toBeInTheDocument();
        const upWrap = screen.getByTestId('epic-view-up');
        expect(upWrap.querySelector('[data-testid="up-link"]')).toHaveAttribute(
          'href',
          '/overview?project=pm-mcp-clients',
        );
      } finally {
        window.matchMedia = originalMatchMedia;
      }
    });

    it('ignores stale selectedProjectId and stale currentEpicResource from another epic while loading', () => {
      mockViewportWidth(false);
      try {
        vi.spyOn(apiClient, 'getEpicProcess').mockReturnValue(new Promise(() => {}));
        vi.spyOn(apiClient, 'getEpicResource').mockReturnValue(new Promise(() => {}));
        runtimeStore.update((state) => ({
          ...state,
          selectedEpicId: 'other-epic',
          selectedProjectId: 'stale-proj',
          currentEpicResource: mockResource,
        }));

        render(EpicView);

        expect(screen.queryByTestId('work-list-column')).toBeNull();
        const upWrap = screen.getByTestId('epic-view-up');
        expect(upWrap.querySelector('[data-testid="up-link"]')).toHaveAttribute(
          'href',
          '/overview',
        );
      } finally {
        window.matchMedia = originalMatchMedia;
      }
    });
  });

  it('opens Epic settings… and shows the epic resource values (PLAN-16 D3)', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      auto_enabled: false,
      overlap_max_files: 4,
      actions: [
        { action: 'next', available: true },
        { action: 'auto', available: true },
        { action: 'common_files', available: true },
      ],
    });
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      ...mockResource,
      auto_start: false,
      overlap_max_files: 4,
      scope: 3,
      running: 2,
    });

    render(EpicView);

    const overflow = await screen.findByTestId('action-bar-overflow');
    await fireEvent.click(overflow);
    await fireEvent.click(await screen.findByTestId('action-settings'));

    expect(await screen.findByTestId('epic-settings-dialog')).toBeInTheDocument();
    expect(screen.getByTestId('epic-settings-auto')).not.toBeChecked();
    expect(screen.getByTestId('epic-settings-common-files')).toHaveValue(4);
    expect(screen.getByTestId('epic-settings-scope-value')).toHaveTextContent('2 of 3 at once');
  });

  describe('Decompose again asks for the instruction first (WR2-139)', () => {
    /** Draws the epic with the act offered and chooses it from the bar's overflow. */
    async function chooseDecomposeAgain(): Promise<HTMLElement> {
      vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
        subject_id: 'relay-hardening',
        subject_kind: 'epic',
        state: 'running',
        actions: [
          { action: 'next', available: true },
          { action: 'decompose', available: true },
        ],
      });
      vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(mockResource);
      render(EpicView);
      await screen.findByTestId('epic-title');
      await fireEvent.click(await screen.findByTestId('action-bar-overflow'));
      await fireEvent.click(within(await screen.findByRole('menu')).getByTestId('action-decompose'));
      return screen.findByTestId('decompose-again-dialog');
    }

    it('asks first, stays on the epic, and sends for this epic and its project', async () => {
      const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue({
        epic_id: 'relay-hardening',
        status: 'read_back',
        revision: 4,
        workstreams: [],
        findings: [],
      });

      const dialog = await chooseDecomposeAgain();

      expect(get(runtimeStore).currentRoute).toBe('epic');
      expect(instruct).not.toHaveBeenCalled();
      const field = within(dialog).getByRole('textbox');
      await fireEvent.input(field, { target: { value: 'split the auth workstream' } });
      await fireEvent.keyDown(field, { key: 'Enter' });
      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('decomposition'));
      expect(instruct).toHaveBeenCalledWith(
        'pm-mcp-clients',
        'relay-hardening',
        expect.objectContaining({ instruction: 'split the auth workstream' }),
      );
    });

    it('takes the question away with the epic it was asked for, and its late answer opens nothing', async () => {
      let answer: (() => void) | undefined;
      vi.spyOn(apiClient, 'instructDecomposition').mockImplementation(
        () =>
          new Promise((resolve) => {
            answer = () =>
              resolve({
                epic_id: 'relay-hardening',
                status: 'read_back',
                revision: 4,
                workstreams: [],
                findings: [],
              });
          }),
      );
      const dialog = await chooseDecomposeAgain();
      const field = within(dialog).getByRole('textbox');
      await fireEvent.input(field, { target: { value: 'split the auth workstream' } });
      await fireEvent.keyDown(field, { key: 'Enter' });
      await waitFor(() => expect(answer).toBeDefined());

      runtimeStore.update((state) => ({ ...state, selectedEpicId: 'relay-v2' }));

      await waitFor(() => expect(screen.queryByTestId('decompose-again-dialog')).toBeNull());
      answer?.();
      await Promise.resolve();
      await Promise.resolve();
      expect(get(runtimeStore).currentRoute).toBe('epic');
      expect(get(runtimeStore).selectedEpicId).toBe('relay-v2');
    });
  });
});
