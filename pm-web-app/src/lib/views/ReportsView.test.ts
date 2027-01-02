import { describe, it, expect, vi, beforeEach } from 'vitest';
import path from 'node:path';
import { act, render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import { tick } from 'svelte';
import ReportsView from './ReportsView.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import { formatTime } from '../display/format';
import { adoptRouteFromLocation, runtimeStore } from '../stores/runtime';
import { createUnsavedChangesGuard, registerLeaveGuard, resetLeaveGuards } from '../forms';
import { ClientError } from '../api/errors';
import { makeRuntimeState } from '../test/runtimeState';
import { reportBox } from '../test/resizeObserver';
import { get } from 'svelte/store';
import {
  apiClient,
  type PlanCompletionReport,
  type ReportItem,
  type ReportsPage,
  normaliseReportItem,
} from '../api/client';
import { scenario } from '../test/scenarioMockFetch';
import { IDENTITY_MARK_EVENTS } from '../stores/refreshEvents';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/** @returns the reports the mock runtime answers in its scenario `fully-onboarded` */
function mockedReports(): ReportItem[] {
  const facts = scenario('fully-onboarded').states['showroom.active']!.representation['facts'] as {
    runtime: { reports: ReportItem[] };
  };
  return facts.runtime.reports;
}

describe('ReportsView component', () => {
  let eventHandler: ((event: string, data: unknown) => void) | null = null;
  const mockReports: ReportItem[] = [
    {
      id: 'rep-0142',
      from: { project: 'pm-mcp-clients', epic: 'relay-hardening', plan: 'fix-relay' },
      kind: 'plan.ended',
      subject: 'Ended: merged (#214)',
      body: '3 of 3 deliverables · 2 h 40 min',
      detail: '/api/v1/plans/fix-relay/completion',
      created_at: '2026-10-16T11:20:00Z',
      created: 'today 11:20',
    },
    {
      id: 'rep-0139',
      from: { project: 'pm-mcp-clients', plan: 'docs-typo' },
      kind: 'plan.ended',
      subject: 'Ended: no change',
      detail: '/api/v1/plans/docs-typo/completion',
      created_at: '2026-10-16T09:02:00Z',
      created: 'today 09:02',
      sent_at: '2026-10-16T09:40:00Z',
      sent: 'today 09:40',
    },
    {
      id: 'rep-0131',
      from: { project: 'pm-mcp-core' },
      kind: 'project.onboarded',
      subject: 'Onboarded',
      created_at: '2026-10-15T18:40:00Z',
      created: 'yesterday 18:40',
    },
  ];

  const mockPage: ReportsPage = {
    items: mockReports,
    unread_count: 3,
    oldest_unread_time: 'yesterday 18:40',
    has_older: true,
    older_count: 5,
  };

  beforeEach(() => {
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'Firefox on mbp-oliver',
        machineName: 'mbp-oliver',
        currentRoute: 'reports',
        currentState: null,
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        activeStep: 1,
        unreadReportsCount: 3,
        quietReportNotice: null,
      }),
    );

    vi.spyOn(apiClient, 'getReports').mockResolvedValue(mockPage);
    vi.spyOn(apiClient, 'markReportRead').mockResolvedValue({ marked_count: 1 });
    vi.spyOn(apiClient, 'markAllReportsRead').mockResolvedValue({ marked_count: 3 });
    eventHandler = null;
    window.innerWidth = 1440;
    window.dispatchEvent(new Event('resize'));
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      eventHandler = handler;
      return () => {};
    });
  });

  /** @returns the completion report the detail fetches for `fix-relay` */
  function fixRelayCompletion(): PlanCompletionReport {
    return {
      plan_id: 'fix-relay',
      title: 'fix-relay',
      from: { project: 'pm-mcp-clients', plan: 'fix-relay' },
      outcome: 'merged',
      started_at: '2026-10-16T08:40:00Z',
      ended_at: '2026-10-16T11:20:00Z',
      duration_seconds: 9600,
      paused_seconds: 0,
      deliverables: [],
      replanning_records: [],
      decision_records: [],
    } as unknown as PlanCompletionReport;
  }

  /** @returns a full completion report with deliverables, replanning, decisions and tokens */
  function fullRelayCompletion(): PlanCompletionReport {
    return {
      plan_id: 'fix-relay',
      title: 'fix-relay',
      from: { project: 'pm-mcp-clients', epic: 'relay-hardening', plan: 'fix-relay' },
      outcome: 'merged',
      terminal_reason: 'the pull request #214 was merged into main',
      pull_request_number: 214,
      pull_request_url: 'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
      started_at: '2026-10-16T08:40:00Z',
      ended_at: '2026-10-16T11:20:00Z',
      duration_seconds: 9600,
      paused_seconds: 0,
      deliverables: [
        { name: 'cursor write order', state: 'done' },
        { name: 'fsync of the cursor file', state: 'done' },
      ],
      replanning_records: [{ trigger: 'the base moved', time: '09:55', change: 'TASK-5 added' }],
      decision_records: [
        { id: 'Q-003', question: 'Rebase onto main', answer: 'rebase', by: 'operator' },
      ],
      change: {
        files: 12,
        insertions: 340,
        deletions: 27,
        unplanned: 2,
      },
      token_usage: {
        total: 412000,
        input: 380000,
        output: 32000,
        duration_seconds: 9600,
        workers_count: 6,
        models_count: 3,
        tasks_measured: 38,
        tasks_total: 41,
        is_floor: false,
        by_phase: [
          {
            name: 'refine',
            total: 38000,
            input: 35000,
            output: 3000,
            unmeasured: 0,
            floor: false,
          },
        ],
        by_role: [
          {
            name: 'planner',
            harness_model: 'claude:opus-5.5',
            effort: 'high',
            total: 128000,
            input: 120000,
            output: 8000,
            unmeasured: 0,
            floor: false,
          },
        ],
        by_model: [
          {
            name: 'claude:opus-5.5',
            total: 128000,
            input: 120000,
            output: 8000,
            unmeasured: 0,
            floor: false,
          },
        ],
      },
    } as unknown as PlanCompletionReport;
  }

  it('renders unread reports grouped by project, epic, and plan', async () => {
    render(ReportsView);

    await waitFor(() => {
      expect(screen.getByText('Reports')).toBeInTheDocument();
      expect(screen.getByText(/3 unread/)).toBeInTheDocument();
    });

    // Check project headers (the path of each report repeats the project as a link)
    expect(screen.getAllByText('pm-mcp-clients')[0]).toBeInTheDocument();
    expect(screen.getAllByText('pm-mcp-core')[0]).toBeInTheDocument();

    // Check epic header
    expect(screen.getAllByText('relay-hardening')[0]).toBeInTheDocument();

    // Check items
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();
    // The plan that ended leads its row and ends the path below it.
    expect(screen.getByRole('link', { name: 'fix-relay' })).toBeInTheDocument();
    expect(screen.getByText('Ended: no change')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'docs-typo' })).toBeInTheDocument();
    expect(screen.getByText('Onboarded')).toBeInTheDocument();

    // Check sent delay display
    expect(
      screen.getByText(
        `${formatTime('2026-10-16T09:02:00Z', 'relative', 'en')} · sent ${formatTime('2026-10-16T09:40:00Z', 'short', 'en')}`,
      ),
    ).toBeInTheDocument();
  });

  it('keeps the list head and the object head in separate columns and wraps a report path as text', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());

    render(ReportsView);
    const details = await screen.findAllByRole('button', { name: /Show the details/i });
    await fireEvent.click(details[0]);
    await waitFor(() => expect(document.querySelector('.report-title')).not.toBeNull());

    const listColumn = screen.getByTestId('triage-list');
    const detailColumn = screen.getByTestId('triage-detail');
    expect(listColumn).toContainElement(screen.getByTestId('unread-count'));
    expect(listColumn).not.toContainElement(document.querySelector('.report-breadcrumb'));
    expect(detailColumn).toContainElement(document.querySelector('.report-breadcrumb'));

    const sheet = stylesheetOf(path.resolve(__dirname, 'ReportsView.svelte'));
    expect(ruleOf(sheet, '.reports-container')).toMatch(/padding-inline:\s*var\(--space-4\);/);
    const pathRule = ruleOf(sheet, '.report-from');
    expect(pathRule).toMatch(/display:\s*block;/);
    expect(pathRule).toMatch(/white-space:\s*normal;/);
    expect(pathRule).toMatch(/overflow-wrap:\s*anywhere;/);
    expect(pathRule).not.toMatch(/flex-wrap:\s*wrap/);
  });

  // Reads the style source: jsdom lays nothing out. The drawn rule is measured in the browser
  // (pm-web-e2e, list-separation.spec.js).
  it('draws no rule after the last row of a project’s card (WR2-361)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'ReportsView.svelte'));
    // Every row keeps its rule; only the row that ends the card gives it up to the card's edge.
    expect(ruleOf(sheet, '.report-card')).toMatch(
      /border-block-end:\s*1px solid var\(--color-border\);/,
    );
    expect(ruleOf(sheet, '.project-content > :last-child .report-card:last-child')).toMatch(
      /border-block-end:\s*0;/,
    );
  });

  it('follows the route report plan while the reports route stays mounted', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());

    runtimeStore.update((s) => ({ ...s, selectedReportDetailPlanId: 'fix-relay' }));

    render(ReportsView);

    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });
    expect(apiClient.getPlanCompletion).toHaveBeenCalledWith('fix-relay');

    // A direct step to another report remounts the detail and fetches that report.
    runtimeStore.update((s) => ({ ...s, selectedReportDetailPlanId: 'docs-typo' }));
    await waitFor(() => {
      expect(apiClient.getPlanCompletion).toHaveBeenCalledWith('docs-typo');
    });

    // A plain visit to the reports route closes the detail it no longer names.
    runtimeStore.update((s) => ({ ...s, selectedReportDetailPlanId: null }));
    await waitFor(() => {
      expect(document.querySelector('.completion-report')).toBeNull();
    });
  });

  it('closes a detail opened from the list on a plain reports visit', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());

    render(ReportsView);

    const details = await screen.findAllByRole('button', { name: /Show the details/i });
    await fireEvent.click(details[0]);
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });
    expect(get(runtimeStore).selectedReportDetailPlanId).toBe('fix-relay');

    runtimeStore.update((s) => ({ ...s, selectedReportDetailPlanId: null }));
    await waitFor(() => {
      expect(document.querySelector('.completion-report')).toBeNull();
    });
  });

  it('marks a single report read from its row menu', async () => {
    render(ReportsView);

    await waitFor(() => {
      expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();
    });

    const card = screen.getByText('Ended: merged (#214)').closest('.report-card') as HTMLElement;
    await fireEvent.click(within(card).getByRole('button', { name: /Report actions/i }));
    await fireEvent.click(await within(card).findByRole('menuitem', { name: /Mark read/i }));

    await waitFor(() => {
      expect(apiClient.markReportRead).toHaveBeenCalledWith('rep-0142');
    });
  });

  it('keeps the rows, the scroll position and an open row menu while the list reloads', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const card = screen.getByText('Ended: merged (#214)').closest('.report-card') as HTMLElement;
    await fireEvent.click(within(card).getByRole('button', { name: /Report actions/i }));
    const menu = await within(card).findByRole('menuitem', { name: /Mark read/i });
    expect(menu).toBeInTheDocument();

    const tree = document.querySelector('.reports-tree') as HTMLElement;
    tree.scrollTop = 480;

    // A report without a payload announces that the list should be read again.
    (apiClient.getReports as ReturnType<typeof vi.fn>).mockClear();
    eventHandler?.('report.sent', {});
    await waitFor(() => expect(apiClient.getReports).toHaveBeenCalledTimes(1));
    await tick();

    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();
    expect(document.querySelector('.reports-tree')).toBe(tree);
    expect(tree.scrollTop).toBe(480);
    expect(within(card).getByRole('menuitem', { name: /Mark read/i })).toBeInTheDocument();
    expect(screen.queryAllByTestId('skeleton')).toHaveLength(0);
  });

  it('marks unread rows with a StatusLabel dot and the bold subject', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const card = screen.getByText('Ended: merged (#214)').closest('.report-card') as HTMLElement;
    expect(card).toHaveAttribute('data-unread', 'true');
    const status = within(card).getByTestId('report-unread-state');
    expect(status.querySelector('.status-label--running .status-label__dot')).not.toBeNull();
    // The unread word is anchored to this row, not matched anywhere on the page.
    expect(within(status).getByText('unread')).toBeInTheDocument();
    expect(
      screen.getByText('Ended: merged (#214)').classList.contains('report-card__subject--unread'),
    ).toBe(true);
  });

  it('moves the row it opens from unread to read in the list beside the detail', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const details = screen.getAllByRole('button', { name: /Show the details/i });
    await fireEvent.click(details[0]);

    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });
    const active = document.querySelector('.report-card--active') as HTMLElement;
    expect(active).toHaveAttribute('data-unread', 'false');
    expect(within(active).queryByTestId('report-unread-state')).toBeNull();
    const readState = within(active).getByTestId('report-read-state');
    expect(readState.querySelector('.status-label--neutral')).not.toBeNull();
    expect(readState).toHaveTextContent('read');
    expect(
      screen.getByText('Ended: merged (#214)').classList.contains('report-card__subject--unread'),
    ).toBe(false);
  });

  it('puts the machine reports in a group of their own', async () => {
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [
        {
          id: 'rep-0130',
          from: { project: 'pm-mcp-clients' },
          kind: 'system.cleanup_due',
          subject: 'Cleanup is due',
          created_at: '2026-10-16T09:00:00Z',
          created: 'today 09:00',
        },
        mockReports[0],
      ],
      unread_count: 2,
      has_older: false,
      older_count: 0,
    });

    render(ReportsView);
    await screen.findByText('Cleanup is due');

    const sections = [...document.querySelectorAll('.project-section')];
    const machine = sections.find((section) =>
      section.querySelector('.project-header')?.textContent?.includes('This machine'),
    );
    expect(machine).toBeDefined();
    expect(machine?.textContent).toContain('Cleanup is due');
    expect(machine?.textContent).not.toContain('Ended: merged (#214)');

    const project = sections.find((section) =>
      section.querySelector('.project-header')?.textContent?.includes('pm-mcp-clients'),
    );
    expect(project?.textContent).not.toContain('Cleanup is due');
  });

  it('marks all shown reports read', async () => {
    render(ReportsView);

    await waitFor(() => {
      expect(screen.getByRole('button', { name: /Mark all shown read/i })).toBeInTheDocument();
    });

    const markAllBtn = screen.getByRole('button', { name: /Mark all shown read/i });
    await fireEvent.click(markAllBtn);

    expect(apiClient.markAllReportsRead).toHaveBeenCalledWith(['rep-0142', 'rep-0139', 'rep-0131']);
  });

  it('retries a failed mark-all with the ids of the press though the filter cleared and a report arrived', async () => {
    const mark = vi
      .spyOn(apiClient, 'markAllReportsRead')
      .mockRejectedValueOnce(new ClientError('timeout'))
      .mockResolvedValue({ marked_count: 1 });
    vi.spyOn(apiClient, 'getReport').mockResolvedValue({
      id: 'rep-0300',
      from: { project: 'pm-mcp-clients', plan: 'relay-new' },
      kind: 'plan.ended',
      subject: 'Arrived meanwhile',
      created_at: '2026-10-16T12:10:00Z',
      created: 'today 12:10',
    });
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    await typeFilter('pm-mcp-core');
    expect(screen.getByText('Onboarded')).toBeInTheDocument();
    await fireEvent.click(screen.getByRole('button', { name: /Mark all shown read/i }));
    await waitFor(() => expect(mark).toHaveBeenCalledWith(['rep-0131']));
    expect(await screen.findByRole('alert')).toBeInTheDocument();

    // The filter is cleared and a report arrives while the failure stands: the retry still marks
    // the set the press marked, not what is shown now.
    await fireEvent.click(screen.getByTestId('filter-clear'));
    expect(await screen.findByText('Ended: merged (#214)')).toBeInTheDocument();
    eventHandler?.('report.sent', { report_id: 'rep-0300' });
    expect(await screen.findByText('Arrived meanwhile')).toBeInTheDocument();

    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));
    await waitFor(() => expect(mark).toHaveBeenCalledTimes(2));
    expect(mark).toHaveBeenNthCalledWith(2, ['rep-0131']);
  });

  /**
   * @param index the 1-based position in the seven-unread fixture
   * @returns one unread report; the first is the one a deep link opens
   */
  function unreadFixture(index: number): ReportItem {
    return {
      id: `rep-02${String(index).padStart(4, '0')}`,
      from:
        index === 1
          ? { project: 'pm-mcp-clients', plan: 'fix-relay' }
          : { project: 'pm-mcp-clients', plan: `plan-${index}` },
      kind: 'plan.ended',
      subject: `Unread report ${index}`,
      created_at: '2026-10-16T11:20:00Z',
    };
  }

  it('reloads the first unread page after a shown-ids mark-all and lists the remaining reports with the server count', async () => {
    const shownFive = [1, 2, 3, 4, 5].map(unreadFixture);
    const olderTwo = [6, 7].map(unreadFixture);
    const shownPage: ReportsPage = {
      items: shownFive,
      unread_count: 7,
      has_older: true,
      older_count: 2,
    };
    const remainingPage: ReportsPage = {
      items: olderTwo,
      unread_count: 2,
      has_older: false,
      older_count: 0,
    };
    let servedPage = shownPage;
    let reloadResolve: ((page: ReportsPage) => void) | undefined;
    let readCalls = 0;
    vi.spyOn(apiClient, 'getReports').mockImplementation(() => {
      readCalls += 1;
      if (readCalls === 1) return Promise.resolve(servedPage);
      return new Promise<ReportsPage>((resolve) => {
        reloadResolve = resolve;
      });
    });
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(async () => {
      servedPage = remainingPage;
      return { marked_count: 5 };
    });
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    // The deep link opens the first report without reading it, so it is shown and unread.
    runtimeStore.update((s) => ({ ...s, selectedReportDetailPlanId: 'fix-relay' }));

    render(ReportsView);
    await screen.findByText('Unread report 1');
    expect(screen.getByTestId('unread-count')).toHaveTextContent('7 unread reports');
    expect(screen.getByRole('button', { name: /Show 2 older/i })).toBeInTheDocument();

    await fireEvent.click(screen.getByRole('button', { name: /Mark all shown read/i }));

    expect(apiClient.markAllReportsRead).toHaveBeenCalledWith(shownFive.map((item) => item.id));

    // Before the reload answers, the count is the pre-count of the five shown ids (7 - 5). The
    // deep-linked report is counted with them, so leaving it out would leave 3 here.
    await waitFor(() => {
      expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports');
    });

    await waitFor(() => expect(reloadResolve).toBeDefined());
    reloadResolve?.(remainingPage);

    // After the reload the two older unread reports are listed and the count is the server's.
    await waitFor(() => {
      expect(screen.getByText('Unread report 6')).toBeInTheDocument();
    });
    expect(screen.getByText('Unread report 7')).toBeInTheDocument();
    expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports');
    // One page of unread reports remains, so the load-older control is gone.
    expect(screen.queryByRole('button', { name: /Show \d+ older/i })).toBeNull();
    // The retained row stays beside its open detail until that detail closes.
    expect(screen.getByText('Unread report 1')).toBeInTheDocument();
  });

  it('puts no report back that was reported read while the older page was read', async () => {
    // Arrange: the older page is on its way, and it was written before the read.
    const olderPage = Promise.withResolvers<ReportsPage>();
    vi.mocked(apiClient.getReports).mockImplementation((older?: boolean) =>
      older ? olderPage.promise : Promise.resolve(mockPage),
    );
    const olderReport = (id: string, subject: string): ReportItem => ({
      id,
      from: { project: 'pm-mcp-core' },
      kind: 'project.onboarded',
      subject,
      created_at: '2026-10-10T08:00:00Z',
      created: '10 Oct 08:00',
    });
    render(ReportsView);
    await fireEvent.click(await screen.findByRole('button', { name: /Show 5 older/i }));

    // Act: another client reads one of its reports, and the page answers after that.
    eventHandler?.('report.read', { report_ids: ['rep-0100'] });
    await act(() =>
      olderPage.resolve({
        items: [olderReport('rep-0100', 'Read meanwhile'), olderReport('rep-0099', 'Still unread')],
        unread_count: 5,
        has_older: false,
        older_count: 0,
      }),
    );

    // Assert: the page brings the rows that are still unread, and not the one that was read.
    expect(await screen.findByText('Still unread')).toBeInTheDocument();
    expect(screen.queryByText('Read meanwhile')).toBeNull();
  });

  it('draws the unread count without the brand colour', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'ReportsView.svelte'));
    const rule = ruleOf(sheet, '.unread-count');
    expect(rule).toMatch(/color:\s*var\(--color-text-/);
    expect(rule).not.toContain('--color-brand');
  });

  it('renders empty state when there are no unread reports', async () => {
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [],
      unread_count: 0,
      has_older: false,
      older_count: 0,
    });

    render(ReportsView);

    await waitFor(() => {
      expect(screen.getByText('Nothing new')).toBeInTheDocument();
      expect(screen.getByText('Reports you have read are not shown any more.')).toBeInTheDocument();
    });
  });

  it('displays Show older button when has_older is true', async () => {
    render(ReportsView);

    await waitFor(() => {
      expect(screen.getByRole('button', { name: /Show 5 older/i })).toBeInTheDocument();
    });

    const olderBtn = screen.getByRole('button', { name: /Show 5 older/i });
    await fireEvent.click(olderBtn);

    expect(apiClient.getReports).toHaveBeenCalledWith(true);
  });

  it('links each part of the from path to its route without reading the report', async () => {
    render(ReportsView);

    const projectLinks = await screen.findAllByRole('link', { name: 'pm-mcp-clients' });
    expect(projectLinks[0]).toHaveAttribute('href', '/projects/pm-mcp-clients');

    const epicLinks = await screen.findAllByRole('link', { name: 'relay-hardening' });
    expect(epicLinks[0]).toHaveAttribute('href', '/epics/relay-hardening');

    const planLink = await screen.findByRole('link', { name: 'fix-relay' });
    expect(planLink).toHaveAttribute('href', '/plans/fix-relay');

    expect(apiClient.markReportRead).not.toHaveBeenCalled();
  });

  it.each([
    [
      'rep-0142',
      '/api/v1/plans/fix-relay/completion',
      'report',
      'selectedReportDetailPlanId',
      'fix-relay',
    ],
    ['rep-0144', '/api/v1/epics/relay-hardening', 'epic', 'selectedEpicId', 'relay-hardening'],
  ] as const)(
    "opens the view the mock's report %s names as its detail %s",
    async (id, detail, route, selected, subject) => {
      const reports = mockedReports();
      const report = reports.find((candidate) => candidate.id === id)!;
      expect(report.detail).toBe(detail);
      vi.spyOn(apiClient, 'getReports').mockResolvedValue({
        items: [normaliseReportItem(report)],
        unread_count: 1,
        has_older: false,
        older_count: 0,
      });

      render(ReportsView);
      await fireEvent.click(await screen.findByRole('button', { name: /Show the details/i }));

      expect(get(runtimeStore).currentRoute).toBe(route);
      expect(get(runtimeStore)[selected]).toBe(subject);
    },
  );

  it.each([
    [
      'plan.ended',
      '/api/v1/plans/relay%20auth/completion',
      'report',
      { selectedReportDetailPlanId: 'relay auth' },
    ],
    ['task.off_track', '/api/v1/plans/relay-auth', 'plan', { selectedPlanId: 'relay-auth' }],
    ['plan.ended', '/api/v1/epics/relay-metrics', 'epic', { selectedEpicId: 'relay-metrics' }],
    ['epic.ended', '/api/v1/projects/pm-mcp-core', 'project', { selectedProjectId: 'pm-mcp-core' }],
    [
      'decision.closed_elsewhere',
      '/api/v1/plans/relay-auth/decisions/Q-009',
      'plan',
      { selectedPlanId: 'relay-auth' },
    ],
    [
      'decision.closed_elsewhere',
      '/api/v1/epics/relay-metrics/decisions/Q-009',
      'epic',
      { selectedEpicId: 'relay-metrics' },
    ],
    ['decision.closed_elsewhere', '/api/v1/decisions/Q-009', 'decisions', {}],
    ['source.flagged', '/api/v1/sources/codeberg-issues', 'start', {}],
  ])(
    'opens for %s the view its detail %s names, not one of its origin',
    async (kind, detail, route, selected) => {
      vi.spyOn(apiClient, 'getReports').mockResolvedValue({
        items: [
          {
            id: 'rep-0300',
            from: { project: 'pm-mcp-clients', epic: 'relay-hardening', plan: 'fix-relay' },
            kind,
            subject: 'a report',
            created_at: '2026-10-16T09:00:00Z',
            created: 'today 09:00',
            detail,
          },
        ],
        unread_count: 1,
        has_older: false,
        older_count: 0,
      });

      render(ReportsView);
      await fireEvent.click(await screen.findByRole('button', { name: /Show the details/i }));

      expect(get(runtimeStore)).toMatchObject({ currentRoute: route, ...selected });
    },
  );

  it.each(['plan report fix-relay', '/api/v1/runtime', '/api/v1/plans/%E0%A4%A/completion'])(
    'offers no details for the detail %s, which names no view',
    async (detail) => {
      const report = mockedReports().find((candidate) => candidate.id === 'rep-0142')!;
      vi.spyOn(apiClient, 'getReports').mockResolvedValue({
        items: [normaliseReportItem({ ...report, detail })],
        unread_count: 1,
        has_older: false,
        older_count: 0,
      });

      render(ReportsView);

      await waitFor(() => expect(document.querySelectorAll('.report-card')).toHaveLength(1));
      expect(screen.queryByRole('button', { name: /Show the details/i })).not.toBeInTheDocument();
    },
  );

  it('offers no details for a report whose detail is null', async () => {
    const report = mockedReports().find((candidate) => candidate.id === 'rep-0142')!;
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [normaliseReportItem({ ...report, detail: null })],
      unread_count: 1,
      has_older: false,
      older_count: 0,
    });

    render(ReportsView);

    await waitFor(() => expect(document.querySelectorAll('.report-card')).toHaveLength(1));
    expect(screen.queryByRole('button', { name: /Show the details/i })).not.toBeInTheDocument();
  });

  it('opens an epic report detail and reads it in the same act', async () => {
    const epicReport: ReportItem = {
      id: 'rep-0144',
      from: { project: 'pm-mcp-clients', epic: 'relay-hardening', plan: 'relay-docs' },
      kind: 'epic.waits_overlap',
      subject: 'relay-docs waits: overlap with relay-auth-v2 (2 files)',
      created_at: '2026-10-16T11:21:00Z',
      created: 'today 11:21',
      detail: '/api/v1/epics/relay-hardening',
    };
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [epicReport],
      unread_count: 1,
      has_older: false,
      older_count: 0,
    });

    render(ReportsView);

    const card = (
      await screen.findByText('relay-docs waits: overlap with relay-auth-v2 (2 files)')
    ).closest('.report-card');
    expect(card).not.toBeNull();
    await fireEvent.click(
      within(card as HTMLElement).getByRole('button', { name: /Show the details/i }),
    );

    expect(get(runtimeStore).currentRoute).toBe('epic');
    expect(get(runtimeStore).selectedEpicId).toBe('relay-hardening');
    expect(apiClient.markReportRead).toHaveBeenCalledWith('rep-0144');
  });

  it('disables the detail of a subject the cleanup deleted', async () => {
    const deleted: ReportItem = {
      id: 'rep-0200',
      from: { project: 'pm-mcp-clients', plan: 'relay-docs' },
      kind: 'plan.ended',
      subject: 'ended: merged',
      created_at: '2026-10-16T11:20:00Z',
      created: 'today 11:20',
      detail: '/api/v1/plans/relay-docs/completion',
      subject_deleted: true,
    };
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [deleted],
      unread_count: 1,
      has_older: false,
      older_count: 0,
    });

    render(ReportsView);

    const detail = await screen.findByRole('button', { name: /Show the details/i });
    expect(detail).not.toBeDisabled();
    expect(detail).toHaveAttribute('aria-disabled', 'true');
    expect(screen.getByText(/relay-docs was deleted by the cleanup/)).toBeInTheDocument();
  });

  /** @returns the reports of updates the runtime made without a question */
  function updateReports(): ReportItem[] {
    return [
      {
        id: 'rep-0162',
        from: {},
        kind: 'system.upgraded',
        subject: 'The upgrade to 0.10.0 failed: the release is not attested',
        subject_params: {
          result: 'failed',
          version: '0.10.0',
          reason: 'the release is not attested',
        },
        created_at: '2026-10-16T12:10:00Z',
        detail: '/api/v1/system',
      },
      {
        id: 'rep-0161',
        from: {},
        kind: 'system.upgraded',
        subject: 'PM-MCP upgraded to 0.9.1',
        subject_params: { result: 'upgraded', version: '0.9.1' },
        created_at: '2026-10-16T08:14:00Z',
        detail: '/api/v1/system',
      },
      {
        id: 'rep-0160',
        from: {},
        kind: 'kit.updated',
        subject: 'Fancy MCP updated to 1.04',
        subject_params: { item: 'Fancy MCP', release: '1.04' },
        created_at: '2026-10-15T03:00:00Z',
      },
    ] as ReportItem[];
  }

  it('writes the subjects of an update, an upgrade and a failed upgrade in the chosen language', async () => {
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: updateReports(),
      unread_count: 3,
      has_older: false,
      older_count: 0,
    });
    messagesStore.set(loadMessages('de'));
    currentLocale.set('de');

    try {
      render(ReportsView);

      expect(await screen.findByText('Fancy MCP auf 1.04 aktualisiert')).toBeInTheDocument();
      expect(screen.getByText('PM-MCP auf 0.9.1 aktualisiert')).toBeInTheDocument();
      expect(
        screen.getByText('Das Upgrade auf 0.10.0 ist fehlgeschlagen: the release is not attested'),
      ).toBeInTheDocument();
    } finally {
      messagesStore.set(loadMessages('en'));
      currentLocale.set('en');
    }
  });

  it('opens the system view from a report of an upgrade, and offers no detail for an update of the kit', async () => {
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: updateReports(),
      unread_count: 3,
      has_older: false,
      older_count: 0,
    });

    render(ReportsView);

    const kit = (await screen.findByText('Fancy MCP updated to 1.04')).closest('.report-card');
    expect(
      within(kit as HTMLElement).queryByRole('button', { name: /Show the details/i }),
    ).toBeNull();
    const failed = screen
      .getByText('The upgrade to 0.10.0 failed: the release is not attested')
      .closest('.report-card');
    await fireEvent.click(
      within(failed as HTMLElement).getByRole('button', { name: /Show the details/i }),
    );

    expect(get(runtimeStore).currentRoute).toBe('system');
    expect(apiClient.markReportRead).toHaveBeenCalledWith('rep-0162');
  });

  it('opens a cleanup report at the job, with no item open beside it', async () => {
    const cleanupReport: ReportItem = {
      id: 'rep-0130',
      from: { project: 'pm-mcp-clients' },
      kind: 'system.cleanup_due',
      subject: 'Cleanup is due',
      subject_params: { item: 'fix-relay' },
      created_at: '2026-10-16T09:00:00Z',
      created: 'today 09:00',
      detail: '/api/v1/system/cleanup',
    };
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [cleanupReport],
      unread_count: 1,
      has_older: false,
      older_count: 0,
    });

    render(ReportsView);

    const card = (await screen.findByText('Cleanup is due')).closest('.report-card');
    await fireEvent.click(
      within(card as HTMLElement).getByRole('button', { name: /Show the details/i }),
    );

    expect(get(runtimeStore).currentRoute).toBe('cleanup');
    expect(get(runtimeStore).cleanupHighlightItemId).toBe('fix-relay');
    expect(get(runtimeStore).openObject).toBeNull();
  });

  it('announces a coalesced arrival politely and leaves the tab title alone', async () => {
    const originalTitle = document.title;
    render(ReportsView);
    await waitFor(() => expect(eventHandler).not.toBeNull());

    const arrived: ReportItem[] = [
      {
        id: 'rep-0201',
        from: { project: 'pm-mcp-clients', epic: 'relay-hardening', plan: 'relay-docs' },
        kind: 'plan.started',
        subject: 'relay-docs started by relay-hardening (2 of 3 at once)',
        created_at: '2026-10-21T10:00:00Z',
        created: 'today 10:00',
      },
      {
        id: 'rep-0202',
        from: { project: 'pm-mcp-clients', epic: 'relay-hardening' },
        kind: 'epic.launchable',
        subject: '2 plans can start now in relay-hardening',
        created_at: '2026-10-21T10:01:00Z',
        created: 'today 10:01',
      },
    ];
    // The event names the report; the runtime serves it at its own address.
    vi.spyOn(apiClient, 'getReport').mockImplementation(
      async (id) => arrived.find((report) => report.id === id) as ReportItem,
    );
    eventHandler?.('report.sent', { report_id: 'rep-0201', kind: 'plan.started' });
    eventHandler?.('report.sent', { report_id: 'rep-0202', kind: 'epic.launchable' });

    await waitFor(() =>
      expect(screen.queryByTestId('report-arrival-notice')).toHaveTextContent('2 new reports'),
    );
    const notice = await screen.findByTestId('report-arrival-notice');
    expect(notice).toHaveAttribute('aria-live', 'polite');
    expect(notice).toHaveTextContent('2 new reports · relay-hardening');
    expect(document.title).toBe(originalTitle);
  });

  describe('an arrival whose own read is slow', () => {
    /** @param id the id of a report @returns the report, unread, of the project `pm-mcp-clients` */
    function arrivedReport(id: string): ReportItem {
      return {
        id,
        from: { project: 'pm-mcp-clients' },
        kind: 'plan.started',
        subject: `subject of ${id}`,
        created_at: '2026-10-21T10:00:00Z',
        created: 'today 10:00',
      };
    }

    /** Announces reports whose reads wait. @returns the act that answers the read of one of them */
    async function announce(...ids: string[]): Promise<(id: string) => Promise<void>> {
      const reads = new Map(ids.map((id) => [id, Promise.withResolvers<ReportItem>()]));
      vi.spyOn(apiClient, 'getReport').mockImplementation((id) => reads.get(id)!.promise);
      for (const id of ids) eventHandler?.('report.sent', { report_id: id });
      await tick();
      return async (id) => {
        await act(() => reads.get(id)?.resolve(arrivedReport(id)));
      };
    }

    /** @returns the ids of the rows, as they stand */
    function shownIds(): (string | null)[] {
      return [...document.querySelectorAll('.report-card')].map((card) =>
        card.getAttribute('data-report-id'),
      );
    }

    it('counts nothing when the report was read elsewhere meanwhile', async () => {
      vi.spyOn(apiClient, 'getReports').mockResolvedValue({
        items: [],
        unread_count: 0,
        has_older: false,
        older_count: 0,
      });
      render(ReportsView);
      await waitFor(() => expect(apiClient.getReports).toHaveBeenCalled());
      await act(() => {});
      const answer = await announce('rep-9001');

      eventHandler?.('report.read', { report_ids: ['rep-9001'] });
      await answer('rep-9001');

      expect(shownIds()).toEqual([]);
      expect(screen.queryByText(/\d+ unread/)).toBeNull();
    });

    it('leaves the list alone that was read after the arrival and does not hold it', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      const before = shownIds();
      const answer = await announce('rep-9001');
      const lists = vi.mocked(apiClient.getReports).mock.calls.length;

      eventHandler?.('report.read', {});
      await waitFor(() =>
        expect(vi.mocked(apiClient.getReports).mock.calls.length).toBeGreaterThan(lists),
      );
      await act(() => {});
      await answer('rep-9001');

      expect(shownIds()).toEqual(before);
    });

    /**
     * Lets a list that is asked for after the arrival be shown before the arrival's own read answers.
     *
     * @param meanwhile what happens between the arrival and that list
     * @returns the text of the arrival notice, empty where none is shown
     */
    async function noticeBehindALaterList(meanwhile: () => void = () => {}): Promise<string> {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      const answer = await announce('rep-9001');
      const lists = vi.mocked(apiClient.getReports).mock.calls.length;
      meanwhile();

      eventHandler?.('report.read', {});
      await waitFor(() =>
        expect(vi.mocked(apiClient.getReports).mock.calls.length).toBeGreaterThan(lists),
      );
      await act(() => {});
      await answer('rep-9001');

      return screen.queryByTestId('report-arrival-notice')?.textContent?.trim() ?? '';
    }

    it('announces an unread arrival that the first page read after it does not reach', async () => {
      // Arrange and act: the later list is a first page with older reports behind it.
      const notice = await noticeBehindALaterList();

      // Assert: its absence from that page proves no read, so the arrival is still announced.
      expect(notice).toContain('subject of rep-9001');
      expect(shownIds()).not.toContain('rep-9001');
    });

    it('announces no arrival that a whole list read after it does not hold', async () => {
      vi.mocked(apiClient.getReports).mockResolvedValue({
        ...mockPage,
        has_older: false,
        older_count: 0,
      });

      const notice = await noticeBehindALaterList();

      expect(notice).toBe('');
    });

    it('announces no arrival whose read was reported before the later first page', async () => {
      const notice = await noticeBehindALaterList(() =>
        eventHandler?.('report.read', { report_ids: ['rep-9001'] }),
      );

      expect(notice).toBe('');
    });

    it('keeps the arrival when the list that was asked for later cannot be read', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      const answer = await announce('rep-9001');
      vi.mocked(apiClient.getReports).mockRejectedValue(new ClientError('timeout'));

      eventHandler?.('report.read', {});
      await screen.findByTestId('reports-error');
      await answer('rep-9001');

      expect(shownIds()).toContain('rep-9001');
    });

    it('shows a report once that another read brought meanwhile', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      const answer = await announce('rep-9001');
      vi.mocked(apiClient.getReports).mockResolvedValue({
        ...mockPage,
        items: [arrivedReport('rep-9001'), ...mockPage.items],
      });

      eventHandler?.('report.read', {});
      await waitFor(() => expect(shownIds()).toContain('rep-9001'));
      await answer('rep-9001');

      expect(shownIds().filter((id) => id === 'rep-9001')).toHaveLength(1);
      expect(screen.getByTestId('report-arrival-notice')).toHaveTextContent('subject of rep-9001');
    });

    it('keeps the newest arrival first, whichever read answers last', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      const answer = await announce('rep-9001', 'rep-9002');

      await answer('rep-9002');
      await answer('rep-9001');

      expect(shownIds().filter((id) => id?.startsWith('rep-900'))).toEqual([
        'rep-9002',
        'rep-9001',
      ]);
    });

    it('reads the marks again once its row is there when a mark changed meanwhile', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      const answer = await announce('rep-9001');
      const lists = vi.mocked(apiClient.getReports).mock.calls.length;

      eventHandler?.('project.mark_changed', {});
      await tick();
      expect(vi.mocked(apiClient.getReports).mock.calls).toHaveLength(lists);
      await answer('rep-9001');

      await waitFor(() =>
        expect(vi.mocked(apiClient.getReports).mock.calls).toHaveLength(lists + 1),
      );
    });
  });

  /** @param value the filter text @returns the filter input */
  async function typeFilter(value: string): Promise<HTMLElement> {
    const input = await screen.findByTestId('filter-input');
    await fireEvent.input(input, { target: { value } });
    return input;
  }

  it('filters the loaded reports by project, epic, plan, body, and created date', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    await typeFilter('pm-mcp-core');
    expect(screen.queryByText('Ended: merged (#214)')).toBeNull();
    expect(screen.getByText('Onboarded')).toBeInTheDocument();

    await typeFilter('relay-hardening');
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();
    expect(screen.queryByText('Onboarded')).toBeNull();

    await typeFilter('docs-typo');
    expect(screen.getByText('Ended: no change')).toBeInTheDocument();
    expect(screen.queryByText('Ended: merged (#214)')).toBeNull();

    await typeFilter('deliverables');
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();
    expect(screen.queryByText('Ended: no change')).toBeNull();

    await typeFilter('2026-10-15');
    expect(screen.getByText('Onboarded')).toBeInTheDocument();
    expect(screen.queryByText('Ended: merged (#214)')).toBeNull();
  });

  it('matches a report on a status the wire carries', async () => {
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [
        {
          id: 'rep-0300',
          from: { project: 'pm-mcp-clients', plan: 'fix-relay' },
          kind: 'plan.ended',
          subject: 'ended: merged',
          status: 'superseded',
          created_at: '2026-10-16T11:20:00Z',
          created: 'today 11:20',
        },
      ],
      unread_count: 1,
      has_older: false,
      older_count: 0,
    });

    render(ReportsView);
    await typeFilter('superseded');
    expect(screen.getByText('ended: merged')).toBeInTheDocument();
  });

  it('matches a multi-token query across the origin and the body', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    await typeFilter('relay deliverables');
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();
    expect(screen.queryByText('Ended: no change')).toBeNull();
    expect(screen.queryByText('Onboarded')).toBeNull();
  });

  it('drops an empty group and brings it back when the filter is cleared', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    expect(screen.getAllByText('pm-mcp-core').length).toBeGreaterThan(0);

    await typeFilter('relay');
    expect(screen.queryAllByText('pm-mcp-core')).toHaveLength(0);
    expect(screen.getAllByText('relay-hardening').length).toBeGreaterThan(0);

    await fireEvent.click(screen.getByTestId('filter-clear'));
    expect(screen.getAllByText('pm-mcp-core').length).toBeGreaterThan(0);
    expect(screen.getByText('Ended: no change')).toBeInTheDocument();
  });

  it('shows an explicit no-match state', async () => {
    render(ReportsView);
    await typeFilter('nothing-matches-this');

    expect(await screen.findByTestId('report-filter-empty')).toHaveTextContent(
      'No loaded report matches the filter.',
    );
    expect(screen.getByTestId('filter-results')).toHaveTextContent('No matches');
  });

  it('keeps the focus off the body when Retry reloads a failed list', async () => {
    vi.spyOn(apiClient, 'getReports')
      .mockRejectedValueOnce(new ClientError('timeout'))
      .mockResolvedValue(mockPage);

    render(ReportsView);

    // The first read failed before the page was shown, so its block is static: no live role.
    const error = await screen.findByTestId('error-state');
    expect(error).not.toHaveAttribute('role');

    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    await waitFor(() => expect(screen.queryByTestId('error-state')).toBeNull());
    // The button that carried the focus is gone; the focus belongs to the list, not the body.
    expect(document.activeElement).not.toBe(document.body);
    expect(document.activeElement?.textContent?.trim()).toBe('Reports');
  });

  it('keeps a failed reload visible while the filter matches nothing', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await typeFilter('nothing-matches-this');
    expect(await screen.findByTestId('report-filter-empty')).toBeInTheDocument();

    (apiClient.getReports as ReturnType<typeof vi.fn>).mockRejectedValueOnce(
      new ClientError('timeout'),
    );
    eventHandler?.('report.sent', {});

    const error = await screen.findByTestId('reports-error');
    expect(error).toHaveTextContent('The request took too long');
    // The list stays where it is: the failure is reported above it, and the filter still says why
    // the list shows no row.
    expect(screen.getByTestId('report-filter-empty')).toBeInTheDocument();
    expect(screen.getByTestId('reports-refreshing')).toBeInTheDocument();
  });

  it('keeps the unread count and makes no request while typing', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    const requestsBefore = (apiClient.getReports as ReturnType<typeof vi.fn>).mock.calls.length;

    await typeFilter('relay');

    expect(screen.getByText(/3 unread/)).toBeInTheDocument();
    expect(apiClient.getReports).toHaveBeenCalledTimes(requestsBefore);
  });

  it('labels the loaded-only set while older reports exist and keeps the query when loading them', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const input = await typeFilter('relay');
    expect(screen.getByTestId('loaded-only-hint')).toHaveTextContent(
      'Only the reports loaded so far are searched.',
    );

    await fireEvent.click(screen.getByRole('button', { name: /Show 5 older/i }));
    expect(apiClient.getReports).toHaveBeenCalledWith(true);
    expect((input as HTMLInputElement).value).toBe('relay');
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();
  });

  it('sits on the triage template', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    expect(document.querySelector('[data-testid="triage-page"]')).not.toBeNull();
  });

  it('keeps the list beside the detail and marks the active card', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const details = screen.getAllByRole('button', { name: /Show the details/i });
    await fireEvent.click(details[0]);

    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });
    expect(document.querySelector('.reports-tree')).not.toBeNull();
    const active = document.querySelector('.report-card--active');
    expect(active).not.toBeNull();
    expect(active).toHaveAttribute('aria-current', 'true');

    // The page heading is the h1; the report title beside it sits one level lower.
    const h1Elements = document.querySelectorAll('h1');
    expect(h1Elements).toHaveLength(1);
    expect(h1Elements[0]).toHaveClass('reports-heading');
    expect(document.querySelector('.report-title')?.tagName.toLowerCase()).toBe('h2');
  });

  it('keeps the row beside its detail when the list reloads', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    let servedPage: ReportsPage = mockPage;
    vi.spyOn(apiClient, 'getReports').mockImplementation(() => Promise.resolve(servedPage));

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await fireEvent.click(screen.getAllByRole('button', { name: /Show the details/i })[0]);
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    // The runtime announces a report the view cannot place, so it reloads the list; the server no
    // longer serves the report the open detail read.
    servedPage = {
      items: mockReports.filter((report) => report.id !== 'rep-0142'),
      unread_count: 2,
      has_older: false,
      older_count: 0,
    };
    vi.spyOn(apiClient, 'getReport').mockRejectedValue(new Error('HTTP 404'));
    eventHandler?.('report.sent', { report_id: 'rep-9001' });

    await waitFor(() => {
      expect(screen.getByText(/2 unread/)).toBeInTheDocument();
    });
    const active = document.querySelector('.report-card--active');
    expect(active).not.toBeNull();
    expect(active).toHaveAttribute('data-report-id', 'rep-0142');
    // The row the reload serves no more is kept once, in the place its successor defines.
    expect(document.querySelectorAll('[data-report-id="rep-0142"]')).toHaveLength(1);
    expect(
      Array.from(document.querySelectorAll('.report-card')).map((card) =>
        card.getAttribute('data-report-id'),
      ),
    ).toEqual(['rep-0142', 'rep-0139', 'rep-0131']);
  });

  it('drops the row of a detail another detail replaces', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const firstCard = screen
      .getByText('Ended: merged (#214)')
      .closest('.report-card') as HTMLElement;
    await fireEvent.click(within(firstCard).getByRole('button', { name: /Show the details/i }));
    await waitFor(() => {
      expect(apiClient.getPlanCompletion).toHaveBeenCalledWith('fix-relay');
    });

    const secondCard = screen.getByText('Ended: no change').closest('.report-card') as HTMLElement;
    await fireEvent.click(within(secondCard).getByRole('button', { name: /Show the details/i }));
    await waitFor(() => {
      expect(apiClient.getPlanCompletion).toHaveBeenCalledWith('docs-typo');
    });

    expect(document.querySelector('[data-report-id="rep-0142"]')).toBeNull();
    expect(document.querySelector('[data-report-id="rep-0139"]')).not.toBeNull();
  });

  it('repeats the act the error line reports, not a plain reload', async () => {
    const read = vi
      .spyOn(apiClient, 'markReportRead')
      .mockRejectedValueOnce(new Error('read failed'));

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    const card = screen.getByText('Ended: merged (#214)').closest('.report-card') as HTMLElement;
    await fireEvent.click(within(card).getByRole('button', { name: /Report actions/i }));
    await fireEvent.click(await within(card).findByRole('menuitem', { name: /Mark read/i }));
    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Failed to mark report read');
    });

    read.mockResolvedValueOnce({ marked_count: 1 });
    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    await waitFor(() => {
      expect(screen.queryByText('Ended: merged (#214)')).toBeNull();
    });
    expect(read).toHaveBeenCalledTimes(2);
    expect(screen.queryByRole('alert')).toBeNull();
  });

  it('keeps a retained row and its count when its menu reads it again', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await fireEvent.click(screen.getAllByRole('button', { name: /Show the details/i })[0]);
    await waitFor(() => {
      expect(document.querySelector('.report-card--active')).not.toBeNull();
    });
    await waitFor(() => {
      expect(screen.getByText(/2 unread/)).toBeInTheDocument();
    });

    const card = document.querySelector('.report-card--active') as HTMLElement;
    await fireEvent.click(within(card).getByRole('button', { name: /Report actions/i }));
    await fireEvent.click(await within(card).findByRole('menuitem', { name: /Mark read/i }));

    await waitFor(() => {
      expect(apiClient.markReportRead).toHaveBeenCalledTimes(2);
    });
    expect(screen.getByText(/2 unread/)).toBeInTheDocument();
    expect(document.querySelector('.report-card--active')).not.toBeNull();
  });

  it('keeps the body to one line until its control shows the rest', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const card = screen.getByText('Ended: merged (#214)').closest('.report-card') as HTMLElement;
    expect(card.querySelector('.report-card__body--clamped')).not.toBeNull();

    await fireEvent.click(within(card).getByRole('button', { name: /Show the text/i }));
    expect(card.querySelector('.report-card__body--clamped')).toBeNull();
    expect(within(card).getByRole('button', { name: /Hide the text/i })).toBeInTheDocument();
  });

  it('names the row menu with the report and moves the focus in and back out', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const card = screen.getByText('Ended: merged (#214)').closest('.report-card') as HTMLElement;
    const trigger = within(card).getByRole('button', {
      name: 'Report actions: fix-relay: Ended: merged (#214)',
    });
    await fireEvent.click(trigger);

    const entry = await within(card).findByRole('menuitem', { name: /Mark read/i });
    await waitFor(() => {
      expect(entry).toHaveFocus();
    });

    // The arrow keys and Home/End move within the menu; with one entry the focus stays on it.
    await fireEvent.keyDown(entry, { key: 'ArrowDown' });
    expect(entry).toHaveFocus();
    await fireEvent.keyDown(entry, { key: 'End' });
    expect(entry).toHaveFocus();

    await fireEvent.keyDown(entry, { key: 'Escape' });
    await waitFor(() => {
      expect(trigger).toHaveFocus();
    });
    expect(within(card).queryByRole('menuitem')).toBeNull();

    // Tab closes the menu as well and puts the focus back on the control.
    await fireEvent.click(trigger);
    const reopened = await within(card).findByRole('menuitem', { name: /Mark read/i });
    await fireEvent.keyDown(reopened, { key: 'Tab' });
    await waitFor(() => {
      expect(trigger).toHaveFocus();
    });
    expect(within(card).queryByRole('menuitem')).toBeNull();
  });

  it('keeps the active card when the read event arrives before the read request resolves', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    let resolveRead: (() => void) | undefined;
    vi.spyOn(apiClient, 'markReportRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((resolve) => {
          resolveRead = () => resolve({ marked_count: 1 });
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await fireEvent.click(screen.getAllByRole('button', { name: /Show the details/i })[0]);

    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    // The runtime answers the request with an event that can overtake the HTTP response.
    expect(apiClient.markReportRead).toHaveBeenCalledWith('rep-0142');
    eventHandler?.('report.read', { report_ids: ['rep-0142'] });

    // The row stays, marked read, even though the event was handled before the request resolved.
    await waitFor(() => {
      expect(screen.getByTestId('report-read-state')).toBeInTheDocument();
    });
    expect(document.querySelector('.report-card--active')).not.toBeNull();

    if (!resolveRead) throw new Error('the pending read request was never created');
    resolveRead();

    // Let the request continuation and the Svelte update run before the final assertions, so a
    // row removed after the response cannot slip through.
    await tick();
    await tick();
    expect(document.querySelector('.report-card--active')).not.toBeNull();
    expect(screen.getByTestId('report-read-state')).toBeInTheDocument();
  });

  it('restores a retained row to unread when the read request fails', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    vi.spyOn(apiClient, 'markReportRead').mockRejectedValue(new Error('read failed'));

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await fireEvent.click(screen.getAllByRole('button', { name: /Show the details/i })[0]);

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Failed to mark report read');
    });

    expect(document.querySelector('.report-card--active')).not.toBeNull();
    expect(screen.queryByTestId('report-read-state')).toBeNull();
    expect(screen.getByText(/3 unread/)).toBeInTheDocument();
  });

  it('keeps a row the runtime reported read when its mark-read request then fails (PLAN-129 residue 1)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    let rejectRead: ((reason: Error) => void) | undefined;
    vi.spyOn(apiClient, 'markReportRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((_resolve, reject) => {
          rejectRead = reject;
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await fireEvent.click(screen.getAllByRole('button', { name: /Show the details/i })[0]);
    await waitFor(() => expect(document.querySelector('.report-title')).not.toBeNull());

    // The runtime reports the read while the request is still in flight, so the read is counted.
    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await tick();
    if (!rejectRead) throw new Error('the read request was never created');
    rejectRead(new Error('read failed'));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Failed to mark report read');
    });

    // A counted read stays read: the row keeps its marker instead of coming back as unread.
    expect(screen.getByTestId('report-read-state')).toBeInTheDocument();
    expect(screen.getByText(/2 unread/)).toBeInTheDocument();
  });

  it('drops the retained row of a detail that closed while a failed mark-all ran (PLAN-129 residue 2)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    runtimeStore.update((s) => ({ ...s, selectedReportDetailPlanId: 'fix-relay' }));
    let rejectMarkAll: (error: Error) => void = () => {};
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((_resolve, reject) => {
          rejectMarkAll = reject;
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await waitFor(() => expect(document.querySelector('.report-title')).not.toBeNull());

    await fireEvent.click(screen.getByRole('button', { name: /Mark all shown read/i }));
    // The runtime reports the retained row read while the act runs, so its marker survives the
    // failure; the operator closes the detail meanwhile, so nothing is left to keep the row for.
    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await tick();
    runtimeStore.update((s) => ({
      ...s,
      selectedReportDetailPlanId: null,
      selectedReportId: null,
    }));
    await tick();

    rejectMarkAll(new Error('mark all failed'));
    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Failed to mark all reports read');
    });

    // The request settled, so the retained row has no open detail any more and goes.
    expect(document.querySelector('[data-report-id="rep-0142"]')).toBeNull();
  });

  it('does not apply a list answer that an event overtook (review)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    let releaseStale: ((page: ReportsPage) => void) | undefined;
    vi.spyOn(apiClient, 'getReports')
      .mockResolvedValueOnce(mockPage)
      .mockImplementationOnce(
        () =>
          new Promise<ReportsPage>((resolve) => {
            releaseStale = resolve;
          }),
      )
      .mockResolvedValue({
        items: mockReports.filter((report) => report.id !== 'rep-0142'),
        unread_count: 2,
        has_older: false,
        older_count: 0,
      });

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    // A reload starts, then the runtime reports the read of a row the reload will still serve.
    eventHandler?.('report.read', {});
    await waitFor(() => expect(releaseStale).toBeDefined());
    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await tick();
    expect(document.querySelector('[data-report-id="rep-0142"]')).toBeNull();

    // The answer taken before the event must not put the read row back.
    if (!releaseStale) throw new Error('the stale reload was never created');
    releaseStale(mockPage);
    await tick();
    await tick();
    expect(document.querySelector('[data-report-id="rep-0142"]')).toBeNull();
  });

  it('keeps the newer page when an older list read answers last (PLAN-129 residue 3)', async () => {
    const pending: Array<(page: ReportsPage) => void> = [];
    vi.spyOn(apiClient, 'getReports').mockImplementation(
      () =>
        new Promise<ReportsPage>((resolve) => {
          pending.push(resolve);
        }),
    );

    render(ReportsView);
    await tick();
    // A reload starts while the first read is still in flight.
    eventHandler?.('report.read', {});
    await tick();
    expect(pending).toHaveLength(2);

    const newer: ReportsPage = {
      items: mockReports.filter((report) => report.id !== 'rep-0131'),
      unread_count: 2,
      has_older: false,
      older_count: 0,
    };
    const older: ReportsPage = {
      items: mockReports.filter((report) => report.id === 'rep-0131'),
      unread_count: 1,
      has_older: false,
      older_count: 0,
    };

    pending[1]!(newer);
    await tick();
    pending[0]!(older);
    await tick();
    await tick();

    // The older response answered last; it must not put its page back.
    expect(document.querySelectorAll('.report-card')).toHaveLength(2);
    expect(document.querySelector('[data-report-id="rep-0131"]')).toBeNull();
  });

  it('keeps a read in flight when a failed mark-all settles (PLAN-129 residue 4)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    let resolveRead: (() => void) | undefined;
    vi.spyOn(apiClient, 'markReportRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((resolve) => {
          resolveRead = () => resolve({ marked_count: 1 });
        }),
    );
    let rejectMarkAll: (error: Error) => void = () => {};
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((_resolve, reject) => {
          rejectMarkAll = reject;
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await fireEvent.click(screen.getAllByRole('button', { name: /Show the details/i })[0]);
    await waitFor(() => expect(document.querySelector('.report-title')).not.toBeNull());

    await fireEvent.click(screen.getByRole('button', { name: /Mark all shown read/i }));
    // The runtime reports the row read, so its marker survives the failure; its own read request
    // is still in flight.
    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await tick();
    rejectMarkAll(new Error('mark all failed'));
    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Failed to mark all reports read');
    });

    runtimeStore.update((s) => ({
      ...s,
      selectedReportDetailPlanId: null,
      selectedReportId: null,
    }));
    await tick();
    // The single read is still in flight, so its row stays until that outcome is known.
    expect(document.querySelector('[data-report-id="rep-0142"]')).not.toBeNull();

    if (!resolveRead) throw new Error('the read request was never created');
    resolveRead();
    await tick();
    await tick();
    expect(document.querySelector('[data-report-id="rep-0142"]')).toBeNull();
  });

  it('keeps the empty state while a mark-all reload runs (PLAN-129 residue 5)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    vi.spyOn(apiClient, 'markAllReportsRead').mockResolvedValue({ marked_count: 3 });
    let releaseReload: ((page: ReportsPage) => void) | undefined;
    vi.spyOn(apiClient, 'getReports')
      .mockResolvedValueOnce(mockPage)
      .mockImplementation(
        () =>
          new Promise<ReportsPage>((resolve) => {
            releaseReload = resolve;
          }),
      );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    await fireEvent.click(screen.getByRole('button', { name: /Mark all shown read/i }));
    await waitFor(() => expect(releaseReload).toBeDefined());
    await tick();

    // Every shown report is read, so the reload serves an empty list; the page was already shown,
    // so the refresh form keeps it instead of drawing skeletons.
    expect(screen.queryByTestId('skeleton')).toBeNull();

    releaseReload!({
      items: [],
      unread_count: 0,
      has_older: false,
      older_count: 0,
    });
    await tick();
    await tick();
    expect(screen.getByText(/Nothing new/)).toBeInTheDocument();
  });

  it("shows the sentence of the act failure's code instead of the code", async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    vi.spyOn(apiClient, 'markReportRead').mockRejectedValue(new ClientError('timeout'));

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await fireEvent.click(screen.getAllByRole('button', { name: /Show the details/i })[0]);

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent(
      'Try again; if it keeps taking this long, check that the runtime is running.',
    );
    expect(alert).not.toHaveTextContent(/^timeout$/);
  });

  it('keeps the row until a read that outlived its detail fails', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    let rejectRead: ((reason: Error) => void) | undefined;
    vi.spyOn(apiClient, 'markReportRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((_resolve, reject) => {
          rejectRead = reject;
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await fireEvent.click(screen.getAllByRole('button', { name: /Show the details/i })[0]);
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    // The operator closes the detail before the read request settles.
    runtimeStore.update((s) => ({
      ...s,
      selectedReportDetailPlanId: null,
      selectedReportId: null,
    }));
    await tick();
    expect(document.querySelector('.completion-report')).toBeNull();
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();

    if (!rejectRead) throw new Error('the pending read request was never created');
    rejectRead(new Error('read failed'));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Failed to mark report read');
    });
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();
    expect(screen.queryByTestId('report-read-state')).toBeNull();
  });

  it('drops the row once a read that outlived its detail succeeds', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    let resolveRead: (() => void) | undefined;
    vi.spyOn(apiClient, 'markReportRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((resolve) => {
          resolveRead = () => resolve({ marked_count: 1 });
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await fireEvent.click(screen.getAllByRole('button', { name: /Show the details/i })[0]);
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });
    runtimeStore.update((s) => ({
      ...s,
      selectedReportDetailPlanId: null,
      selectedReportId: null,
    }));
    await tick();
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();

    if (!resolveRead) throw new Error('the pending read request was never created');
    resolveRead();

    await waitFor(() => {
      expect(screen.queryByText('Ended: merged (#214)')).toBeNull();
    });
  });

  it('decrements the unread count once when the read event arrives before the response', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    let resolveRead: (() => void) | undefined;
    vi.spyOn(apiClient, 'markReportRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((resolve) => {
          resolveRead = () => resolve({ marked_count: 1 });
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await fireEvent.click(screen.getAllByRole('button', { name: /Show the details/i })[0]);
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    // The event overtakes the HTTP response and counts the read.
    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await waitFor(() => {
      expect(screen.getByText(/2 unread/)).toBeInTheDocument();
    });

    if (!resolveRead) throw new Error('the pending read request was never created');
    resolveRead();
    await tick();
    await tick();

    // The response settles the same read; it must not count it again.
    expect(screen.getByText(/2 unread/)).toBeInTheDocument();
  });

  it('decrements the unread count once when the response arrives before the read event', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    let resolveRead: (() => void) | undefined;
    vi.spyOn(apiClient, 'markReportRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((resolve) => {
          resolveRead = () => resolve({ marked_count: 1 });
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await fireEvent.click(screen.getAllByRole('button', { name: /Show the details/i })[0]);
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    // The response settles first and counts the read.
    if (!resolveRead) throw new Error('the pending read request was never created');
    resolveRead();
    await waitFor(() => {
      expect(screen.getByText(/2 unread/)).toBeInTheDocument();
    });

    // The event for the same read arrives afterwards; it must not count it again.
    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await tick();
    await tick();

    expect(screen.getByText(/2 unread/)).toBeInTheDocument();
    expect(screen.getByTestId('report-read-state')).toBeInTheDocument();
  });

  it('decrements the unread count once for a read with no event', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const card = screen.getByText('Ended: merged (#214)').closest('.report-card') as HTMLElement;
    await fireEvent.click(within(card).getByRole('button', { name: /Report actions/i }));
    await fireEvent.click(await within(card).findByRole('menuitem', { name: /Mark read/i }));

    await waitFor(() => {
      expect(screen.queryByText('Ended: merged (#214)')).toBeNull();
    });
    expect(screen.getByText(/2 unread/)).toBeInTheDocument();
  });

  it('counts a read of a report outside the loaded page', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    // The runtime also announces reads of the older page this view has not loaded; the server's
    // unread count includes them, so the unread count has to move.
    eventHandler?.('report.read', { report_ids: ['rep-0120'] });
    await waitFor(() => {
      expect(screen.getByText(/2 unread/)).toBeInTheDocument();
    });
  });

  it('keeps a pending read counted when a reload lands before its response', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    let resolveRead: (() => void) | undefined;
    vi.spyOn(apiClient, 'markReportRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((resolve) => {
          resolveRead = () => resolve({ marked_count: 1 });
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await fireEvent.click(screen.getAllByRole('button', { name: /Show the details/i })[0]);
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await waitFor(() => {
      expect(screen.getByText(/2 unread/)).toBeInTheDocument();
    });

    // A read event that names no report reloads the list from the server, which already counts
    // the read the pending request will answer.
    eventHandler?.('report.read', {});
    await waitFor(() => {
      expect(screen.getByText(/3 unread/)).toBeInTheDocument();
    });

    if (!resolveRead) throw new Error('the pending read request was never created');
    resolveRead();
    await tick();
    await tick();

    // The response answers a read the reloaded count already includes.
    expect(screen.getByText(/3 unread/)).toBeInTheDocument();
  });

  it('counts a repeated read event only once', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await waitFor(() => {
      expect(screen.getByText(/2 unread/)).toBeInTheDocument();
    });

    // A replayed event names a read that is already accounted for.
    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await tick();
    await tick();

    expect(screen.getByText(/2 unread/)).toBeInTheDocument();
  });

  it('counts a read event again after the view reloads the list', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await waitFor(() => {
      expect(screen.getByText(/2 unread/)).toBeInTheDocument();
    });

    // A read event that names no report makes the view load the list from the server again, which
    // forgets the reads it had tracked.
    eventHandler?.('report.read', {});
    await waitFor(() => {
      expect(screen.getByText(/3 unread/)).toBeInTheDocument();
    });
    await screen.findByText('Ended: merged (#214)');

    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await waitFor(() => {
      expect(screen.getByText(/2 unread/)).toBeInTheDocument();
    });
  });

  it('clears the filter on Escape', async () => {
    render(ReportsView);
    const input = await typeFilter('relay');

    await fireEvent.keyDown(input, { key: 'Escape' });

    expect((input as HTMLInputElement).value).toBe('');
    expect(screen.getByText('Ended: no change')).toBeInTheDocument();
  });

  it('marks only the matching reports read and keeps the hidden rows when filter is active', async () => {
    let served: ReportsPage = mockPage;
    vi.spyOn(apiClient, 'getReports').mockImplementation(() => Promise.resolve(served));
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(async () => {
      // The server no longer serves the one report this act read.
      served = {
        items: mockReports.filter((report) => report.id !== 'rep-0142'),
        unread_count: 2,
        has_older: false,
        older_count: 0,
      };
      return { marked_count: 1 };
    });

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    await typeFilter('relay-hardening');
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();
    expect(screen.queryByText('Onboarded')).toBeNull();

    const markAllBtn = screen.getByRole('button', { name: /Mark all shown read/i });
    await fireEvent.click(markAllBtn);

    expect(apiClient.markAllReportsRead).toHaveBeenCalledWith(['rep-0142']);

    // The reload takes the count from the server; the rows the filter hides come back with it.
    await waitFor(() => {
      expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports');
    });

    await fireEvent.click(screen.getByTestId('filter-clear'));

    expect(screen.queryByText('Ended: merged (#214)')).toBeNull();
    expect(screen.getByText('Ended: no change')).toBeInTheDocument();
    expect(screen.getByText('Onboarded')).toBeInTheDocument();
  });

  it('adds and removes the show-text control when window resizes', async () => {
    const bodyReport: ReportItem = {
      id: 'rep-0999',
      from: { project: 'pm-mcp-clients', plan: 'fix-relay' },
      kind: 'plan.ended',
      subject: 'Long body test',
      body: 'Line 1\nLine 2\nLine 3',
      created_at: '2026-10-16T11:20:00Z',
    };
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [bodyReport],
      unread_count: 1,
      has_older: false,
      older_count: 0,
    });

    render(ReportsView);
    await screen.findByText('Long body test');

    const bodyNode = document.querySelector('.report-card__body') as HTMLElement;
    expect(bodyNode).not.toBeNull();

    Object.defineProperty(bodyNode, 'scrollHeight', { configurable: true, value: 80 });
    Object.defineProperty(bodyNode, 'clientHeight', { configurable: true, value: 30 });
    window.dispatchEvent(new Event('resize'));
    await tick();

    expect(screen.getByRole('button', { name: /Show the text/i })).toBeInTheDocument();

    Object.defineProperty(bodyNode, 'clientHeight', { configurable: true, value: 80 });
    window.dispatchEvent(new Event('resize'));
    await tick();

    expect(screen.queryByRole('button', { name: /Show the text/i })).toBeNull();

    Object.defineProperty(bodyNode, 'clientHeight', { configurable: true, value: 30 });
    window.dispatchEvent(new Event('resize'));
    await tick();

    expect(screen.getByRole('button', { name: /Show the text/i })).toBeInTheDocument();
  });

  it('draws no filter container when there are no reports to filter', async () => {
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [],
      unread_count: 0,
      has_older: false,
      older_count: 0,
    });

    render(ReportsView);
    await waitFor(() => {
      expect(screen.getByText('Nothing new')).toBeInTheDocument();
    });

    expect(screen.queryByTestId('reports-filter')).toBeNull();
  });

  it('has only one h1 heading on screen when detail is open beside the list', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const detailBtn = screen.getAllByRole('button', { name: /Show the details/i })[0];
    await fireEvent.click(detailBtn);

    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    const h1Elements = document.querySelectorAll('h1');
    expect(h1Elements).toHaveLength(1);
    expect(h1Elements[0]).toHaveClass('reports-heading');
  });

  it('gives distinct accessible names carrying the row to the show-text control and the row menu', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const menuBtn = screen.getByRole('button', {
      name: /Report actions: fix-relay: Ended: merged \(#214\)/i,
    });
    expect(menuBtn).toBeInTheDocument();

    const toggleBtn = screen.getByRole('button', {
      name: /Show the text: fix-relay: Ended: merged \(#214\)/i,
    });
    expect(toggleBtn).toBeInTheDocument();

    expect(menuBtn.getAttribute('aria-label')).not.toBe(toggleBtn.getAttribute('aria-label'));
  });

  it('names two reports of the same outcome by their origin in the row menu and the text toggle (D5)', async () => {
    const endedReport = (id: string, plan: string): ReportItem => ({
      id,
      from: { project: 'pm-mcp-clients', plan },
      kind: 'plan.ended',
      subject: 'ended: merged',
      body: '3 of 3 deliverables · 2 h 40 min',
      created_at: '2026-10-16T11:20:00Z',
      created: 'today 11:20',
    });
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [endedReport('rep-0401', 'fix-relay'), endedReport('rep-0402', 'relay-docs')],
      unread_count: 2,
      has_older: false,
      older_count: 0,
    });

    render(ReportsView);

    const cards = (await screen.findAllByText('ended: merged')).map(
      (subject) => subject.closest('.report-card') as HTMLElement,
    );
    expect(cards).toHaveLength(2);
    const menuNames = cards.map(
      (card) =>
        within(card)
          .getByRole('button', { name: /Report actions/i })
          .getAttribute('aria-label') ?? '',
    );
    const toggleNames = cards.map(
      (card) =>
        within(card)
          .getByRole('button', { name: /Show the text/i })
          .getAttribute('aria-label') ?? '',
    );

    expect(menuNames.filter((name) => name.includes('fix-relay'))).toHaveLength(1);
    expect(menuNames.filter((name) => name.includes('relay-docs'))).toHaveLength(1);
    expect(toggleNames.filter((name) => name.includes('fix-relay'))).toHaveLength(1);
    expect(toggleNames.filter((name) => name.includes('relay-docs'))).toHaveLength(1);
    expect(new Set(menuNames).size).toBe(2);
    expect(new Set(toggleNames).size).toBe(2);
  });

  it('moves focus to the next report when one is marked read (D2b)', async () => {
    vi.spyOn(apiClient, 'markReportRead').mockResolvedValue({ marked_count: 1 });
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const firstCard = screen
      .getByText('Ended: merged (#214)')
      .closest('.report-card') as HTMLElement;
    const secondCard = screen.getByText('Ended: no change').closest('.report-card') as HTMLElement;
    const secondCardTrigger = within(secondCard).getByRole('button', { name: /Report actions/i });

    const firstCardTrigger = within(firstCard).getByRole('button', { name: /Report actions/i });
    await fireEvent.click(firstCardTrigger);
    const markReadItem = await within(firstCard).findByRole('menuitem', { name: /Mark read/i });
    await fireEvent.click(markReadItem);

    await waitFor(() => {
      expect(screen.queryByText('Ended: merged (#214)')).toBeNull();
      expect(secondCardTrigger).toHaveFocus();
    });
  });

  it('moves focus to heading when the only report is marked read (D2b)', async () => {
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [
        {
          id: 'rep-only',
          from: { project: 'pm-mcp-clients' },
          kind: 'project.onboarded',
          subject: 'Only report',
          created_at: '2026-10-16T11:20:00Z',
        },
      ],
      unread_count: 1,
      has_older: false,
      older_count: 0,
    });
    vi.spyOn(apiClient, 'markReportRead').mockResolvedValue({ marked_count: 1 });

    render(ReportsView);
    await screen.findByText('Only report');

    const card = screen.getByText('Only report').closest('.report-card') as HTMLElement;
    await fireEvent.click(within(card).getByRole('button', { name: /Report actions/i }));
    await fireEvent.click(await within(card).findByRole('menuitem', { name: /Mark read/i }));

    await waitFor(() => {
      expect(screen.queryByText('Only report')).toBeNull();
      expect(document.querySelector('.reports-heading')).toHaveFocus();
    });
  });

  it('falls back to heading when successor row becomes disconnected before focus moves (D2b)', async () => {
    const r1: ReportItem = {
      id: 'rep-01',
      from: { project: 'pm-mcp-clients' },
      kind: 'project.onboarded',
      subject: 'Report 1',
      created_at: '2026-10-16T11:20:00Z',
    };
    const r2: ReportItem = {
      id: 'rep-02',
      from: { project: 'pm-mcp-clients' },
      kind: 'project.onboarded',
      subject: 'Report 2',
      created_at: '2026-10-16T11:21:00Z',
    };
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [r1, r2],
      unread_count: 2,
      has_older: false,
      older_count: 0,
    });
    vi.spyOn(apiClient, 'markReportRead').mockImplementation(async () => {
      const card2 = document.querySelector('[data-report-id="rep-02"]');
      card2?.remove();
      return { marked_count: 1 };
    });

    render(ReportsView);
    await screen.findByText('Report 1');

    const card1 = screen.getByText('Report 1').closest('.report-card') as HTMLElement;
    await fireEvent.click(within(card1).getByRole('button', { name: /Report actions/i }));
    await fireEvent.click(await within(card1).findByRole('menuitem', { name: /Mark read/i }));

    await waitFor(() => {
      expect(screen.queryByText('Only report')).toBeNull();
      expect(document.querySelector('.reports-heading')).toHaveFocus();
    });
  });

  it('groups reports with machine sentinel correctly without colliding with __machine__ project or system.* kind (D2c)', async () => {
    const realMachineProjectReport: ReportItem = {
      id: 'rep-m1',
      from: { project: '__machine__' },
      kind: 'project.onboarded',
      subject: 'Real project named __machine__ is onboarded',
      created_at: '2026-10-16T10:00:00Z',
    };
    const systemKindWithProjectReport: ReportItem = {
      id: 'rep-m2',
      from: { project: '__machine__' },
      kind: 'system.cleanup_due',
      subject: 'System cleanup due on machine',
      created_at: '2026-10-16T11:00:00Z',
    };
    const normalProjectSystemReport: ReportItem = {
      id: 'rep-m3',
      from: { project: 'my-project' },
      kind: 'system.drain_started',
      subject: 'Drain started',
      created_at: '2026-10-16T12:00:00Z',
    };
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [realMachineProjectReport, systemKindWithProjectReport, normalProjectSystemReport],
      unread_count: 3,
      has_older: false,
      older_count: 0,
    });

    render(ReportsView);
    await screen.findByText('Real project named __machine__ is onboarded');

    const projectHeading = screen.getByRole('heading', { level: 2, name: /__machine__/i });
    expect(projectHeading).toBeInTheDocument();

    expect(screen.getByRole('heading', { level: 2, name: /This machine/i })).toBeInTheDocument();

    const machineSection = screen
      .getByRole('heading', { level: 2, name: /This machine/i })
      .closest('.project-section') as HTMLElement;
    expect(within(machineSection).getByText('System cleanup due on machine')).toBeInTheDocument();
    expect(within(machineSection).getByText('Drain started')).toBeInTheDocument();
    expect(
      within(machineSection).queryByText('Real project named __machine__ is onboarded'),
    ).toBeNull();

    const realProjectSection = projectHeading.closest('.project-section') as HTMLElement;
    expect(
      within(realProjectSection).getByText('Real project named __machine__ is onboarded'),
    ).toBeInTheDocument();
  });

  it('keeps the open report mounted and the filter text across a reload (D1)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const input = await typeFilter('relay');
    expect((input as HTMLInputElement).value).toBe('relay');

    const detailBtn = screen.getAllByRole('button', { name: /Show the details/i })[0];
    await fireEvent.click(detailBtn);
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    const reportTitleBefore = document.querySelector('.report-title');

    eventHandler?.('report.sent', {});
    await tick();

    await waitFor(() => {
      expect(screen.getByRole('searchbox')).toHaveValue('relay');
      expect(document.querySelector('.report-title')).not.toBeNull();
      expect(document.querySelector('.report-title')).toBe(reportTitleBefore);
    });
  });

  it('has exactly one h1 heading and h2 section headings with tokens at 390 px (N2)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fullRelayCompletion());
    window.innerWidth = 390;
    window.dispatchEvent(new Event('resize'));

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const detailBtn = screen.getAllByRole('button', { name: /Show the details/i })[0];
    await fireEvent.click(detailBtn);

    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    const h1Elements = document.querySelectorAll('h1');
    expect(h1Elements).toHaveLength(1);
    expect(h1Elements[0]).toHaveClass('report-title');
    expect(h1Elements[0]).toHaveTextContent('fix-relay');

    // Section headings are h2 (Deliverables, Replanning, Decisions, Tokens)
    expect(screen.getByRole('heading', { level: 2, name: /Deliverables/i })).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 2, name: /Re-planning/i })).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 2, name: /Decisions/i })).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 2, name: /Tokens/i })).toBeInTheDocument();

    // Token breakdown subheadings are h3
    expect(screen.getByRole('heading', { level: 3, name: /By phase/i })).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 3, name: /By role/i })).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 3, name: /By model/i })).toBeInTheDocument();
  });

  it('renders h1 page title, h2 report title, and h3 deliverables and decisions at wide layout (N2)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fullRelayCompletion());
    window.innerWidth = 1280;
    window.dispatchEvent(new Event('resize'));

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const detailBtn = screen.getAllByRole('button', { name: /Show the details/i })[0];
    await fireEvent.click(detailBtn);

    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    // Page title is h1
    const h1Elements = document.querySelectorAll('h1');
    expect(h1Elements).toHaveLength(1);
    expect(h1Elements[0]).toHaveTextContent('Reports');

    // Report title is h2
    const reportTitle = document.querySelector('.report-title');
    expect(reportTitle?.tagName.toLowerCase()).toBe('h2');
    expect(reportTitle).toHaveTextContent('fix-relay');

    // Deliverables, Decisions, Tokens section titles are h3
    expect(screen.getByRole('heading', { level: 3, name: /Deliverables/i })).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 3, name: /Decisions/i })).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 3, name: /Tokens/i })).toBeInTheDocument();

    // Token breakdown subheadings are h4
    expect(screen.getByRole('heading', { level: 4, name: /By phase/i })).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 4, name: /By role/i })).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 4, name: /By model/i })).toBeInTheDocument();
  });

  it('measures its own container rather than the viewport for the narrow layout', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fullRelayCompletion());
    window.innerWidth = 390;
    window.dispatchEvent(new Event('resize'));

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    const detailBtn = screen.getAllByRole('button', { name: /Show the details/i })[0];
    await fireEvent.click(detailBtn);
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    // A wide container, though the viewport is narrow: the page uses the container's measure.
    const root = screen.getByTestId('reports-view');
    expect(reportBox(root, 1280, 900)).toBeGreaterThan(0);
    await tick();
    expect(document.querySelector('.report-title')?.tagName.toLowerCase()).toBe('h2');

    // A narrow container, though the viewport is wide: the page is narrow again.
    window.innerWidth = 1440;
    window.dispatchEvent(new Event('resize'));
    reportBox(root, 390, 844);
    await tick();
    expect(document.querySelector('.report-title')?.tagName.toLowerCase()).toBe('h1');
  });

  it('has exactly one h1 heading on screen at 390 px while detail is loading (D3)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockImplementation(() => new Promise(() => {}));
    window.innerWidth = 390;
    window.dispatchEvent(new Event('resize'));

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const detailBtn = screen.getAllByRole('button', { name: /Show the details/i })[0];
    await fireEvent.click(detailBtn);

    const h1Elements = document.querySelectorAll('h1');
    expect(h1Elements).toHaveLength(1);
    expect(h1Elements[0]).toHaveTextContent(/Loading completion report/i);
  });

  it('has exactly one h1 heading on screen at 390 px while detail has error (D3)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockRejectedValue(new Error('Network error'));
    window.innerWidth = 390;
    window.dispatchEvent(new Event('resize'));

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const detailBtn = screen.getAllByRole('button', { name: /Show the details/i })[0];
    await fireEvent.click(detailBtn);

    await waitFor(() => {
      expect(screen.getByRole('alert')).toBeInTheDocument();
    });

    const h1Elements = document.querySelectorAll('h1');
    expect(h1Elements).toHaveLength(1);
    expect(h1Elements[0]).toHaveTextContent(/The runtime refused the request/i);
  });

  it('treats a punctuation-only query as unfiltered and shows what the count says (D1)', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    await typeFilter('...');
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();
    expect(screen.getByText('Ended: no change')).toBeInTheDocument();
    expect(screen.getByText('Onboarded')).toBeInTheDocument();
    expect(screen.getByTestId('filter-results').textContent).toBe('');

    const markAllBtn = screen.getByRole('button', { name: /Mark all shown read/i });
    await fireEvent.click(markAllBtn);
    expect(apiClient.markAllReportsRead).toHaveBeenCalledWith(['rep-0142', 'rep-0139', 'rep-0131']);
  });

  it('posts the shown ids and no all on unfiltered mark-all (D1)', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const markAllBtn = screen.getByRole('button', { name: /Mark all shown read/i });
    await fireEvent.click(markAllBtn);

    expect(apiClient.markAllReportsRead).toHaveBeenCalledWith(['rep-0142', 'rep-0139', 'rep-0131']);
    expect(apiClient.markAllReportsRead).not.toHaveBeenCalledWith(undefined);
  });

  it('keeps a report that arrived after the list was drawn listed and unread on mark-all (D1)', async () => {
    const arrivedReport: ReportItem = {
      id: 'rep-arrived',
      from: { project: 'pm-mcp-clients', plan: 'fix-relay' },
      kind: 'plan.ended',
      subject: 'Arrived during request',
      created_at: '2026-10-16T12:00:00Z',
    };
    let resolveMarkAll: (() => void) | undefined;
    let readCalls = 0;
    vi.spyOn(apiClient, 'getReports').mockImplementation(() => {
      readCalls += 1;
      if (readCalls === 1) return Promise.resolve(mockPage);
      // The arrival is not among the ids the mark-all read, so the server still serves it.
      return Promise.resolve({
        items: [arrivedReport],
        unread_count: 1,
        has_older: false,
        older_count: 0,
      });
    });
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((resolve) => {
          resolveMarkAll = () => resolve({ marked_count: 3 });
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const markAllBtn = screen.getByRole('button', { name: /Mark all shown read/i });
    await fireEvent.click(markAllBtn);

    vi.spyOn(apiClient, 'getReport').mockResolvedValue(arrivedReport);
    eventHandler?.('report.sent', { report_id: arrivedReport.id });
    await screen.findByText('Arrived during request');

    if (!resolveMarkAll) throw new Error('markAllReportsRead was never called');
    resolveMarkAll();
    await tick();
    await tick();

    await waitFor(() => {
      expect(screen.getByText('Arrived during request')).toBeInTheDocument();
    });
    expect(screen.getByTestId('unread-count')).toHaveTextContent('1 unread report');
  });

  it('keeps the load-older control while more than one page of unread reports remains after a mark-all (D1)', async () => {
    const shownFive = [1, 2, 3, 4, 5].map(unreadFixture);
    let served: ReportsPage = {
      items: shownFive,
      unread_count: 12,
      has_older: true,
      older_count: 7,
    };
    vi.spyOn(apiClient, 'getReports').mockImplementation(() => Promise.resolve(served));
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(async () => {
      // Seven unread reports remain, more than one page of five; the server says so.
      served = {
        items: [6, 7, 8, 9, 10].map(unreadFixture),
        unread_count: 7,
        has_older: true,
        older_count: 2,
      };
      return { marked_count: 5 };
    });

    render(ReportsView);
    await screen.findByText('Unread report 1');
    expect(screen.getByTestId('unread-count')).toHaveTextContent('12 unread reports');
    expect(screen.getByRole('button', { name: /Show 7 older/i })).toBeInTheDocument();

    await fireEvent.click(screen.getByRole('button', { name: /Mark all shown read/i }));

    await waitFor(() => {
      expect(screen.getByTestId('unread-count')).toHaveTextContent('7 unread reports');
    });
    expect(screen.getByRole('button', { name: /Show 2 older/i })).toBeInTheDocument();
  });

  it('keeps the retained read marker when mark-all request fails (D1)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const detailBtn = screen.getAllByRole('button', { name: /Show the details/i })[0];
    await fireEvent.click(detailBtn);
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
      expect(screen.getByTestId('report-read-state')).toBeInTheDocument();
    });

    vi.spyOn(apiClient, 'markAllReportsRead').mockRejectedValue(new Error('mark all failed'));
    const markAllBtn = screen.getByRole('button', { name: /Mark all shown read/i });
    await fireEvent.click(markAllBtn);

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Failed to mark all reports read');
    });

    expect(screen.getByTestId('report-read-state')).toBeInTheDocument();
  });

  it('keeps unread count equal to server count when filtered mark-all follows a reload with retained read (D1)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const detailBtn = screen.getAllByRole('button', { name: /Show the details/i })[0];
    await fireEvent.click(detailBtn);
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
      expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports');
    });

    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [
        {
          id: 'rep-0139',
          from: { project: 'pm-mcp-clients', plan: 'docs-typo' },
          kind: 'plan.ended',
          subject: 'Ended: no change',
          created_at: '2026-10-16T09:40:00Z',
        },
        {
          id: 'rep-0131',
          from: { project: 'pm-mcp-core' },
          kind: 'project.onboarded',
          subject: 'Onboarded',
          created_at: '2026-10-15T18:40:00Z',
        },
      ],
      unread_count: 2,
      has_older: false,
      older_count: 0,
    });
    eventHandler?.('report.read', {});
    await tick();
    await waitFor(() => {
      expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports');
    });

    await typeFilter('relay');
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();

    const markAllBtn = screen.getByRole('button', { name: /Mark all shown read/i });
    await fireEvent.click(markAllBtn);

    expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports');
  });

  it('guards against double click and sends only one mark-all request (D1)', async () => {
    let resolveRequest: (() => void) | undefined;
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((resolve) => {
          resolveRequest = () => resolve({ marked_count: 3 });
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const markAllBtn = screen.getByRole('button', { name: /Mark all shown read/i });
    await fireEvent.click(markAllBtn);
    await fireEvent.click(markAllBtn);

    expect(apiClient.markAllReportsRead).toHaveBeenCalledTimes(1);

    if (!resolveRequest) throw new Error('markAllReportsRead was never called');
    resolveRequest();
    await tick();
  });

  it('keeps the mark-all button focusable with aria-disabled while the request runs (F1)', async () => {
    let resolveRequest: (() => void) | undefined;
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((resolve) => {
          resolveRequest = () => resolve({ marked_count: 3 });
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const markAllBtn = screen.getByRole('button', { name: /Mark all shown read/i });
    markAllBtn.focus();
    await fireEvent.click(markAllBtn);

    // In flight the button is announced as unavailable, but it stays a native enabled button,
    // so it keeps its place in the tab order and its focus rather than dropping out of both.
    expect(markAllBtn).toHaveAttribute('aria-disabled', 'true');
    expect(markAllBtn).toHaveAttribute('aria-busy', 'true');
    expect(markAllBtn).not.toBeDisabled();
    expect(markAllBtn).toHaveFocus();

    if (!resolveRequest) throw new Error('markAllReportsRead was never called');
    resolveRequest();
    await waitFor(() => {
      const settled = screen.getByRole('button', { name: /Mark all shown read/i });
      expect(settled).not.toHaveAttribute('aria-disabled', 'true');
    });
  });

  it('shows a visible in-flight cue on the mark-all button while the request runs (F3)', async () => {
    let resolveRequest: (() => void) | undefined;
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((resolve) => {
          resolveRequest = () => resolve({ marked_count: 3 });
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    const markAllBtn = screen.getByRole('button', { name: /Mark all shown read/i });
    expect(screen.queryByTestId('mark-all-busy')).toBeNull();

    await fireEvent.click(markAllBtn);

    const cue = screen.getByTestId('mark-all-busy');
    expect(cue).toBeVisible();
    expect(markAllBtn).toContainElement(cue);

    if (!resolveRequest) throw new Error('markAllReportsRead was never called');
    resolveRequest();
    await waitFor(() => {
      expect(screen.queryByTestId('mark-all-busy')).toBeNull();
    });
  });

  it('retains the open report beside the detail during a filtered mark-all and drops it when detail closes (D3e)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    let served: ReportsPage = mockPage;
    vi.spyOn(apiClient, 'getReports').mockImplementation(() => Promise.resolve(served));
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(async () => {
      // The reload no longer serves the report this act read.
      served = {
        items: mockReports.filter((report) => report.id !== 'rep-0142'),
        unread_count: 2,
        has_older: false,
        older_count: 0,
      };
      return { marked_count: 1 };
    });

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    // Filter to relay items
    await typeFilter('relay');
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();

    // Open detail for fix-relay
    const detailBtn = screen.getAllByRole('button', { name: /Show the details/i })[0];
    await fireEvent.click(detailBtn);
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    // Mark all matching read
    const markAllBtn = screen.getByRole('button', { name: /Mark all shown read/i });
    await fireEvent.click(markAllBtn);

    // Filtered mark-all called with matching IDs
    expect(apiClient.markAllReportsRead).toHaveBeenCalledWith(['rep-0142']);

    // The reload takes the server's count, and the retained row stays beside the open detail.
    await waitFor(() => {
      expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports');
    });
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();

    // Close detail
    runtimeStore.update((s) => ({
      ...s,
      selectedReportDetailPlanId: null,
      selectedReportId: null,
    }));
    await tick();

    // Retained row is now flushed from list
    await waitFor(() => {
      expect(screen.queryByText('Ended: merged (#214)')).toBeNull();
    });
  });

  it('keeps a counted read read when the mark-all request fails (D1 L3-2)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    // A report opened through the route is retained by the mark-all itself: no read of its own
    // retained it, which is the marker the old rollback deleted.
    runtimeStore.update((s) => ({ ...s, selectedReportDetailPlanId: 'fix-relay' }));
    let rejectMarkAll: (error: Error) => void = () => {};
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((_, reject) => {
          rejectMarkAll = reject;
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    await fireEvent.click(screen.getByRole('button', { name: /Mark all shown read/i }));

    // The runtime reports the read of the retained row while the request is still in flight.
    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await waitFor(() => {
      expect(screen.getByText(/2 unread/)).toBeInTheDocument();
    });

    rejectMarkAll(new Error('mark all failed'));
    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Failed to mark all reports read');
    });

    const card = document.querySelector('[data-report-id="rep-0142"]') as HTMLElement;
    expect(card).not.toBeNull();
    expect(card).toHaveAttribute('data-unread', 'false');
    expect(within(card).getByTestId('report-read-state')).toBeInTheDocument();
    expect(screen.getByText(/2 unread/)).toBeInTheDocument();
  });

  it('keeps the retained row and its counted read through a reload before the failed mark-all (D1)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    runtimeStore.update((s) => ({ ...s, selectedReportDetailPlanId: 'fix-relay' }));
    let served: ReportsPage = mockPage;
    vi.spyOn(apiClient, 'getReports').mockImplementation(() => Promise.resolve(served));
    let rejectMarkAll: (error: Error) => void = () => {};
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((_, reject) => {
          rejectMarkAll = reject;
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    await fireEvent.click(screen.getByRole('button', { name: /Mark all shown read/i }));
    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await waitFor(() => {
      expect(screen.getByText(/2 unread/)).toBeInTheDocument();
    });

    // The server no longer serves the retained row, and a reload lands before the response.
    served = {
      items: mockReports.filter((report) => report.id !== 'rep-0142'),
      unread_count: 2,
      has_older: false,
      older_count: 0,
    };
    (apiClient.getReports as ReturnType<typeof vi.fn>).mockClear();
    eventHandler?.('report.read', {});
    await waitFor(() => expect(apiClient.getReports).toHaveBeenCalledTimes(1));

    rejectMarkAll(new Error('mark all failed'));
    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Failed to mark all reports read');
    });

    const cards = Array.from(document.querySelectorAll('.report-card')).map((card) =>
      card.getAttribute('data-report-id'),
    );
    expect(cards).toEqual(['rep-0142', 'rep-0139', 'rep-0131']);
    expect(document.querySelector('[data-report-id="rep-0142"]')).toHaveAttribute(
      'data-unread',
      'false',
    );
  });

  it('keeps a reload in flight before the mark-all response from counting a read twice (D1)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    runtimeStore.update((s) => ({ ...s, selectedReportDetailPlanId: 'fix-relay' }));
    let served: ReportsPage = mockPage;
    vi.spyOn(apiClient, 'getReports').mockImplementation(() => Promise.resolve(served));
    let rejectMarkAll: (error: Error) => void = () => {};
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((_, reject) => {
          rejectMarkAll = reject;
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await waitFor(() => {
      expect(document.querySelector('.report-title')).not.toBeNull();
    });

    await fireEvent.click(screen.getByRole('button', { name: /Mark all shown read/i }));
    // The retained row and a row outside the detail are read while the request runs.
    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    eventHandler?.('report.read', { report_ids: ['rep-0139'] });
    await waitFor(() => {
      expect(screen.getByText(/1 unread/)).toBeInTheDocument();
    });

    // A reload in flight lands before the response; the server has counted both reads and serves
    // the one unread row that is left.
    served = {
      items: mockReports.filter((report) => report.id === 'rep-0131'),
      unread_count: 1,
      has_older: false,
      older_count: 0,
    };
    (apiClient.getReports as ReturnType<typeof vi.fn>).mockClear();
    eventHandler?.('report.read', {});
    await waitFor(() => expect(apiClient.getReports).toHaveBeenCalledTimes(1));

    rejectMarkAll(new Error('mark all failed'));
    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Failed to mark all reports read');
    });

    expect(document.querySelector('[data-report-id="rep-0142"]')).toHaveAttribute(
      'data-unread',
      'false',
    );
    expect(screen.getByText(/1 unread/)).toBeInTheDocument();
    // The reload kept the read in flight counted, so a repeated event for it moves no count.
    eventHandler?.('report.read', { report_ids: ['rep-0139'] });
    await tick();
    await tick();
    expect(screen.getByText(/1 unread/)).toBeInTheDocument();
  });

  it('subtracts only the reads the reload did not already count when mark-all succeeds (PLAN-129 residue 6)', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
    runtimeStore.update((s) => ({ ...s, selectedReportDetailPlanId: 'fix-relay' }));
    let served: ReportsPage = mockPage;
    let releaseReload: ((page: ReportsPage) => void) | undefined;
    vi.spyOn(apiClient, 'getReports')
      .mockImplementationOnce(() => Promise.resolve(served))
      .mockImplementationOnce(() => Promise.resolve(served))
      .mockImplementation(
        () =>
          new Promise<ReportsPage>((resolve) => {
            releaseReload = resolve;
          }),
      );
    let resolveMarkAll: (result: { marked_count: number }) => void = () => {};
    vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(
      () =>
        new Promise<{ marked_count: number }>((resolve) => {
          resolveMarkAll = resolve;
        }),
    );

    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    await waitFor(() => expect(document.querySelector('.report-title')).not.toBeNull());

    await fireEvent.click(screen.getByRole('button', { name: /Mark all shown read/i }));
    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    eventHandler?.('report.read', { report_ids: ['rep-0139'] });
    await waitFor(() => expect(screen.getByText(/1 unread/)).toBeInTheDocument());

    // A reload lands first and serves two unread rows, one of them only this response marks read.
    const secondUnread = {
      id: 'rep-0125',
      from: { project: 'pm-mcp-core' },
      kind: 'project.onboarded',
      subject: 'Still unread',
      created_at: '2026-10-15T10:00:00Z',
      created: 'yesterday 10:00',
    } as ReportItem;
    served = {
      items: [mockReports[2]!, secondUnread],
      unread_count: 2,
      has_older: false,
      older_count: 0,
    };
    eventHandler?.('report.read', {});
    await waitFor(() => expect(apiClient.getReports).toHaveBeenCalledTimes(2));

    resolveMarkAll({ marked_count: 3 });
    // The reload's count (2) already includes the two rows the events reported read; only the row
    // no event counted, rep-0131, is subtracted from it: 2 - 1 = 1, never below.
    await waitFor(() => expect(releaseReload).toBeDefined());
    expect(screen.getByText(/1 unread/)).toBeInTheDocument();

    releaseReload!({
      items: [secondUnread],
      unread_count: 1,
      has_older: false,
      older_count: 0,
    });
    await tick();
    await tick();
    expect(screen.getByText(/1 unread/)).toBeInTheDocument();
  });

  describe('the mascot on the calm empty state', () => {
    it('draws the all-clear bust on the no-reports state', async () => {
      vi.spyOn(apiClient, 'getReports').mockResolvedValue({
        items: [],
        unread_count: 0,
        has_older: false,
        older_count: 0,
      });

      render(ReportsView);
      const emptyState = await screen.findByTestId('empty-state');
      const figure = within(emptyState).getByTestId('mascot-figure');

      expect(figure).toHaveAttribute('data-pose', 'all-clear');
      expect(figure).toHaveAttribute('data-crop', 'bust');
      expect(screen.getAllByTestId('mascot-figure')).toHaveLength(1);
    });

    it('keeps the plain text of the filter-empty block, without a figure', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');

      const filter = within(screen.getByRole('search')).getByRole('searchbox');
      await fireEvent.input(filter, { target: { value: `no-report-${crypto.randomUUID()}` } });
      const filterEmpty = await screen.findByTestId('report-filter-empty');

      expect(filterEmpty.textContent?.trim()).not.toBe('');
      expect(within(filterEmpty).queryByTestId('mascot-figure')).toBeNull();
      expect(screen.queryByTestId('mascot-figure')).toBeNull();
      expect(screen.queryByTestId('empty-state')).toBeNull();
    });
  });

  describe('the identity marks of the groups and the rows', () => {
    const CL = { letters: 'CL', colour: 'indigo' };
    const CR = { letters: 'CR', colour: 'ocean', glyph: 'anchor' };
    const RH = { letters: 'RH', colour: 'tone:1' };

    it('draws the mark of a project and of an epic on its group head, and of the project on its own report', async () => {
      vi.spyOn(apiClient, 'getReports').mockResolvedValue({
        ...mockPage,
        items: [
          {
            ...mockReports[0]!,
            from: { ...mockReports[0]!.from, project_mark: CL, epic_mark: RH },
          },
          { ...mockReports[1]!, from: { ...mockReports[1]!.from, project_mark: CL } },
          { ...mockReports[2]!, from: { ...mockReports[2]!.from, project_mark: CR } },
        ],
      });

      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');

      // The head names the project, so its mark is not read before the name; the kind's word stays.
      const projectHeading = screen.getByRole('heading', { level: 2, name: /pm-mcp-clients/i });
      const projectMark = projectHeading.querySelector('.identity-mark') as HTMLElement;
      expect(projectMark).toHaveAttribute('title', 'CL');
      expect(projectMark).toHaveAttribute('aria-hidden', 'true');
      expect(projectHeading.querySelector('.kind-mark')).toBeNull();
      expect(projectHeading.querySelector('.subject-mark')).toHaveTextContent('project');

      const epicHeading = screen.getByRole('heading', { level: 3, name: /relay-hardening/i });
      expect(epicHeading.querySelector('.epic-mark')).toHaveAttribute('title', 'RH');
      expect(epicHeading.querySelector('.kind-mark')).toBeNull();
      expect(epicHeading.querySelector('.subject-mark')).toHaveTextContent('epic');

      // A report about the project itself is led by the project's mark: its subject is the
      // report's line, so the letters name the mark, also where a glyph is drawn in their place.
      const projectCard = document.querySelector('[data-report-id="rep-0131"]') as HTMLElement;
      const lead = projectCard.querySelector('.report-card__lead') as HTMLElement;
      expect(within(lead).getByRole('img', { name: 'CR' })).toBeInTheDocument();
      expect(lead.querySelector('.kind-mark')).toBeNull();
      // A report about a plan keeps the plan's icon; its group's head carries the mark.
      const planCard = document.querySelector('[data-report-id="rep-0139"]') as HTMLElement;
      expect(planCard.querySelector('.identity-mark, .epic-mark')).toBeNull();
      expect(planCard.querySelector('.kind-mark')).toHaveAttribute('data-kind', 'plan');
    });

    it('never gives the machine’s group the mark of a project its report names', async () => {
      vi.spyOn(apiClient, 'getReports').mockResolvedValue({
        ...mockPage,
        items: [
          {
            ...mockReports[2]!,
            kind: 'system.cleanup',
            from: { project: 'pm-mcp-core', project_mark: CR },
          },
        ],
      });

      render(ReportsView);
      await screen.findByText('Onboarded');

      const heading = screen.getByRole('heading', { level: 2 });
      expect(heading.querySelector('.identity-mark')).toBeNull();
      expect(heading.querySelector('.kind-mark')).toHaveAttribute('data-kind', 'machine');
    });

    /**
     * @param project the mark of pm-mcp-clients
     * @param epic the mark of relay-hardening
     * @returns the fixture's page with those marks on the reports of that project
     */
    function pageWith(project: object, epic: object): ReportsPage {
      return {
        ...mockPage,
        items: [
          {
            ...mockReports[0]!,
            from: { ...mockReports[0]!.from, project_mark: project, epic_mark: epic },
          },
          { ...mockReports[1]!, from: { ...mockReports[1]!.from, project_mark: project } },
          mockReports[2]!,
        ],
      } as ReportsPage;
    }

    /** @returns the mark the group head of pm-mcp-clients draws */
    function headMark(): Element | null {
      return screen
        .getByRole('heading', { level: 2, name: /pm-mcp-clients/i })
        .querySelector('.identity-mark');
    }

    it.each([...IDENTITY_MARK_EVENTS])(
      'reads the marks again when %s announces a changed mark, and draws them',
      async (event) => {
        const C2 = { letters: 'C2', colour: 'rust' };
        vi.spyOn(apiClient, 'getReports')
          .mockResolvedValueOnce(pageWith(CL, RH))
          .mockResolvedValue(pageWith(C2, { letters: 'R2', colour: 'tone:3' }));
        render(ReportsView);
        await screen.findByText('Ended: merged (#214)');
        expect(headMark()).toHaveAttribute('title', 'CL');

        eventHandler?.(event, { project_id: 'pm-mcp-clients' });

        await waitFor(() => expect(headMark()).toHaveAttribute('title', 'C2'));
        expect(
          screen
            .getByRole('heading', { level: 3, name: /relay-hardening/i })
            .querySelector('.epic-mark'),
        ).toHaveAttribute('title', 'R2');
        expect(apiClient.getReports).toHaveBeenCalledTimes(2);
        // The read is quiet: the list is not drawn again from nothing.
        expect(screen.queryByTestId('skeleton')).toBeNull();
      },
    );

    it('keeps the older reports that were shown when a mark changed, and reads their marks too', async () => {
      const C2 = { letters: 'C2', colour: 'rust' };
      const older = (mark: object): ReportsPage =>
        ({
          items: [
            {
              ...mockReports[1]!,
              id: 'rep-0090',
              subject: 'An older report',
              from: { project: 'pm-mcp-core', project_mark: mark },
            },
          ],
          unread_count: 4,
          has_older: false,
          older_count: 0,
        }) as ReportsPage;
      let changed = false;
      vi.spyOn(apiClient, 'getReports').mockImplementation(async (wantOlder?: boolean) => {
        if (wantOlder) return older(changed ? C2 : CR);
        return pageWith(CL, RH);
      });
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getByRole('button', { name: /Show 5 older/i }));
      await screen.findByText('An older report');

      changed = true;
      eventHandler?.('project.mark_changed', { project_id: 'pm-mcp-core' });

      await waitFor(() =>
        expect(
          screen
            .getByRole('heading', { level: 2, name: /pm-mcp-core/i })
            .querySelector('.identity-mark'),
        ).toHaveAttribute('title', 'C2'),
      );
      expect(screen.getByText('An older report')).toBeInTheDocument();
    });

    it('reads the marks once the list is there when a mark changed while it was read', async () => {
      const C2 = { letters: 'C2', colour: 'rust' };
      let first: (page: ReportsPage) => void = () => {};
      const reports = vi
        .spyOn(apiClient, 'getReports')
        .mockImplementationOnce(
          () =>
            new Promise((resolve) => {
              first = resolve;
            }),
        )
        .mockResolvedValue(pageWith(C2, RH));
      render(ReportsView);
      await waitFor(() => expect(reports).toHaveBeenCalledTimes(1));

      // The list was asked for before the mark changed, and answers with the marks of then.
      eventHandler?.('project.mark_changed', { project_id: 'pm-mcp-clients' });
      expect(reports).toHaveBeenCalledTimes(1);
      first(pageWith(CL, RH));

      await waitFor(() => expect(headMark()).toHaveAttribute('title', 'C2'));
    });

    it('reads the marks once the older reports are there when a mark changed while they were read', async () => {
      const C2 = { letters: 'C2', colour: 'rust' };
      const older = (mark: object): ReportsPage =>
        ({
          items: [
            {
              ...mockReports[1]!,
              id: 'rep-0090',
              subject: 'An older report',
              from: { project: 'pm-mcp-core', project_mark: mark },
            },
          ],
          unread_count: 4,
          has_older: false,
          older_count: 0,
        }) as ReportsPage;
      let answerOlder: (page: ReportsPage) => void = () => {};
      let olderReads = 0;
      vi.spyOn(apiClient, 'getReports').mockImplementation((wantOlder?: boolean) => {
        if (!wantOlder) return Promise.resolve(pageWith(CL, RH));
        olderReads += 1;
        if (olderReads > 1) return Promise.resolve(older(C2));
        return new Promise((resolve) => {
          answerOlder = resolve;
        });
      });
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getByRole('button', { name: /Show 5 older/i }));
      await waitFor(() => expect(olderReads).toBe(1));

      eventHandler?.('project.mark_changed', { project_id: 'pm-mcp-core' });
      answerOlder(older(CR));

      await waitFor(() =>
        expect(
          screen
            .getByRole('heading', { level: 2, name: /pm-mcp-core/i })
            .querySelector('.identity-mark'),
        ).toHaveAttribute('title', 'C2'),
      );
      expect(screen.getByText('An older report')).toBeInTheDocument();
    });

    it('reads the marks once a report read by its id is there when a mark changed while it was read', async () => {
      const C2 = { letters: 'C2', colour: 'rust' };
      window.history.replaceState(null, '', '/reports/rep-0077');
      runtimeStore.update((s) => ({ ...s, currentRoute: 'report', selectedReportId: 'rep-0077' }));
      // The pages serve no report of pm-mcp-clients: the one the address names is read by its id.
      const reports = vi.spyOn(apiClient, 'getReports').mockResolvedValue({
        ...mockPage,
        items: [mockReports[2]!],
        has_older: false,
        older_count: 0,
      } as ReportsPage);
      let answer: (report: ReportItem) => void = () => {};
      const byId = vi.spyOn(apiClient, 'getReport').mockImplementation(
        () =>
          new Promise((resolve) => {
            answer = resolve;
          }),
      );
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        mark: C2,
        epics: [{ epic_id: 'relay-hardening', title: 'Relay Hardening', mark: RH }],
      } as never);
      render(ReportsView);
      await waitFor(() => expect(byId).toHaveBeenCalledWith('rep-0077'));
      const readsBefore = reports.mock.calls.length;

      // The report was asked for before the mark changed, and answers with the mark of then: no
      // read of the marks starts while its row is not there, it would end without that row.
      eventHandler?.('project.mark_changed', { project_id: 'pm-mcp-clients' });
      expect(reports).toHaveBeenCalledTimes(readsBefore);
      answer({
        ...mockReports[0]!,
        id: 'rep-0077',
        from: { ...mockReports[0]!.from, project_mark: CL, epic_mark: RH },
      } as ReportItem);

      await waitFor(() => expect(headMark()).toHaveAttribute('title', 'C2'));
    });

    it('reads the mark from the project itself for a row no served report names any more', async () => {
      const C2 = { letters: 'C2', colour: 'rust' };
      vi.spyOn(apiClient, 'getReports')
        .mockResolvedValueOnce(pageWith(CL, RH))
        // The reports of pm-mcp-clients are read by now: the runtime serves the other one only.
        .mockResolvedValue({ ...mockPage, items: [mockReports[2]!] } as ReportsPage);
      const detail = vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        mark: C2,
        epics: [{ epic_id: 'relay-hardening', title: 'Relay Hardening', mark: RH }],
      } as never);
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');

      eventHandler?.('project.mark_changed', { project_id: 'pm-mcp-clients' });

      await waitFor(() => expect(headMark()).toHaveAttribute('title', 'C2'));
      expect(detail).toHaveBeenCalledWith('pm-mcp-clients');
      // The rows the runtime no longer serves are not dropped by a read of the marks.
      expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();
    });
  });

  describe('D1 vocabulary: row slot order, group heads, and path links (PLAN-154 D1)', () => {
    it('places KindMark (wordHidden), subject, StatusLabel, relative time, and RowMenu last in each row', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');

      const card = document.querySelector('[data-report-id="rep-0142"]') as HTMLElement;
      expect(card).not.toBeNull();

      const header = card.querySelector('.report-card__header') as HTMLElement;
      expect(header).not.toBeNull();

      const kindMark = header.querySelector('.kind-mark') as HTMLElement;
      const subject = header.querySelector('.report-card__subject') as HTMLElement;
      const statusLabel = header.querySelector('.status-label') as HTMLElement;
      const time = header.querySelector('.item-time') as HTMLElement;
      const menuTrigger = within(header).getByRole('button', {
        name: 'Report actions: fix-relay: Ended: merged (#214)',
      });

      expect(kindMark).not.toBeNull();
      expect(kindMark).toHaveAttribute('data-kind', 'plan');
      expect(kindMark.querySelector('.kind-mark__word')).toHaveClass('sr-only');
      expect(statusLabel).not.toBeNull();
      expect(statusLabel).toHaveTextContent('unread');
      expect(subject).toHaveClass('report-card__subject--unread');

      // Verify fixed slot order in document order: KindMark -> subject -> StatusLabel -> time -> RowMenu
      expect(
        kindMark.compareDocumentPosition(subject) & Node.DOCUMENT_POSITION_FOLLOWING,
      ).toBeTruthy();
      expect(
        subject.compareDocumentPosition(statusLabel) & Node.DOCUMENT_POSITION_FOLLOWING,
      ).toBeTruthy();
      expect(
        statusLabel.compareDocumentPosition(time) & Node.DOCUMENT_POSITION_FOLLOWING,
      ).toBeTruthy();
      expect(
        time.compareDocumentPosition(menuTrigger) & Node.DOCUMENT_POSITION_FOLLOWING,
      ).toBeTruthy();

      // Project-level report shows project KindMark
      const projectCard = document.querySelector('[data-report-id="rep-0131"]') as HTMLElement;
      expect(projectCard.querySelector('.kind-mark')).toHaveAttribute('data-kind', 'project');
    });

    it('renders group heads as headings with KindMark, no count, no act button, and no raw glyphs', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');

      const projectHeading = screen.getByRole('heading', { level: 2, name: /pm-mcp-clients/i });
      expect(within(projectHeading).queryByRole('button')).toBeNull();
      expect(projectHeading.querySelector('.kind-mark')).toHaveAttribute('data-kind', 'project');
      expect(projectHeading.textContent).not.toMatch(/\d/);

      const epicHeading = screen.getByRole('heading', { level: 3, name: /relay-hardening/i });
      expect(within(epicHeading).queryByRole('button')).toBeNull();
      expect(epicHeading.querySelector('.kind-mark')).toHaveAttribute('data-kind', 'epic');
      expect(epicHeading.textContent).not.toContain('◇');
      expect(epicHeading.textContent).not.toMatch(/\d/);
    });

    it('renders the origin path project › epic › plan as Link anchors with real hrefs', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');

      const card = document.querySelector('[data-report-id="rep-0142"]') as HTMLElement;
      const from = card.querySelector('.report-from') as HTMLElement;
      expect(from).not.toBeNull();

      const projectLink = within(from).getByRole('link', { name: 'pm-mcp-clients' });
      expect(projectLink).toHaveAttribute('href', '/projects/pm-mcp-clients');

      const epicLink = within(from).getByRole('link', { name: 'relay-hardening' });
      expect(epicLink).toHaveAttribute('href', '/epics/relay-hardening');

      const planLink = within(from).getByRole('link', { name: 'fix-relay' });
      expect(planLink).toHaveAttribute('href', '/plans/fix-relay');
    });
  });

  describe('D2 vocabulary: head, filter, paging and states (PLAN-154 D2)', () => {
    it('renders the head act and paging control as secondary buttons, unread count as text, and shared filter label with live count', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');

      const markAll = screen.getByRole('button', { name: /Mark all shown read/i });
      expect(markAll).toHaveClass('btn--secondary');

      const unread = screen.getByTestId('unread-count');
      expect(unread).toHaveTextContent('3 unread reports');

      const search = screen.getByRole('search');
      const input = within(search).getByRole('searchbox', { name: /Filter Reports/i });
      expect(input).toBeInTheDocument();

      await fireEvent.input(input, { target: { value: 'relay-hardening' } });
      expect(screen.getByTestId('filter-results')).toHaveTextContent('1 match');

      const showOlder = screen.getByRole('button', { name: /Show 5 older/i });
      expect(showOlder).toHaveClass('btn--secondary');
    });

    it('renders Skeleton on initial load, EmptyState with icon on empty filter, and ErrorState on failure', async () => {
      let resolveReports: ((page: ReportsPage) => void) | undefined;
      vi.spyOn(apiClient, 'getReports').mockImplementationOnce(
        () =>
          new Promise<ReportsPage>((resolve) => {
            resolveReports = resolve;
          }),
      );

      const { unmount } = render(ReportsView);
      expect(screen.getByTestId('skeleton')).toBeInTheDocument();

      resolveReports?.(mockPage);
      await screen.findByText('Ended: merged (#214)');

      const filter = within(screen.getByRole('search')).getByRole('searchbox');
      await fireEvent.input(filter, { target: { value: 'unmatched-query-xyz' } });
      const filterEmpty = await screen.findByTestId('report-filter-empty');
      expect(within(filterEmpty).getByRole('heading', { level: 2 })).toBeInTheDocument();
      expect(
        filterEmpty.querySelector('.empty-state__mark [data-icon="act.search"]'),
      ).not.toBeNull();
      expect(filterEmpty).toHaveTextContent('No loaded report matches the filter.');
      unmount();

      vi.spyOn(apiClient, 'getReports').mockRejectedValueOnce(new ClientError('timeout'));
      render(ReportsView);
      expect(await screen.findByTestId('error-state')).toBeInTheDocument();
    });
  });

  describe('PLAN-158 residue in ReportsView (PLAN-154 D5)', () => {
    it('advances listEpoch on a local markRead so an older in-flight reload does not restore the read row', async () => {
      let resolveOlderReload: ((page: ReportsPage) => void) | undefined;
      let calls = 0;
      vi.spyOn(apiClient, 'getReports').mockImplementation(() => {
        calls += 1;
        if (calls === 1) return Promise.resolve(mockPage);
        if (calls === 2) {
          return new Promise<ReportsPage>((resolve) => {
            resolveOlderReload = resolve;
          });
        }
        return Promise.resolve({
          items: mockReports.filter((r) => r.id !== 'rep-0142'),
          unread_count: 2,
          has_older: false,
          older_count: 0,
        });
      });

      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');

      // Trigger a reload that stays in flight while a single markRead succeeds
      eventHandler?.('report.sent', {});
      await waitFor(() => expect(resolveOlderReload).toBeDefined());

      const card = screen.getByText('Ended: merged (#214)').closest('.report-card') as HTMLElement;
      await fireEvent.click(within(card).getByRole('button', { name: /Report actions/i }));
      await fireEvent.click(await within(card).findByRole('menuitem', { name: /Mark read/i }));

      await waitFor(() => expect(screen.queryByText('Ended: merged (#214)')).toBeNull());
      expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports');

      // Now the stale reload answers with the pre-read snapshot; listEpoch must reject it and re-fetch
      resolveOlderReload?.(mockPage);
      await waitFor(() => expect(calls).toBe(3));
      expect(screen.queryByText('Ended: merged (#214)')).toBeNull();
      expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports');
    });

    it('clears an unconfirmed retained marker when both markRead and markAllShownRead fail', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      let rejectSingle: ((err: Error) => void) | undefined;
      let rejectAll: ((err: Error) => void) | undefined;
      vi.spyOn(apiClient, 'markReportRead').mockImplementation(
        () =>
          new Promise<{ marked_count: number }>((_resolve, reject) => {
            rejectSingle = reject;
          }),
      );
      vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(
        () =>
          new Promise<{ marked_count: number }>((_resolve, reject) => {
            rejectAll = reject;
          }),
      );

      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');

      // Opening detail starts a retained markRead
      await fireEvent.click(screen.getAllByRole('button', { name: /Show the details/i })[0]);
      await waitFor(() => expect(rejectSingle).toBeDefined());

      // While that markRead is in flight, markAllShownRead also holds the same row
      await fireEvent.click(screen.getByRole('button', { name: /Mark all shown read/i }));
      await waitFor(() => expect(rejectAll).toBeDefined());

      // First the single markRead fails (mark-all still holds the row)
      rejectSingle?.(new Error('single failed'));
      await tick();
      await tick();

      // Then markAllShownRead also fails: no hold remains and nothing was confirmed read
      rejectAll?.(new Error('mark all failed'));
      await waitFor(() => {
        expect(screen.getByRole('alert')).toHaveTextContent('Failed to mark all reports read');
      });

      const active = document.querySelector('[data-report-id="rep-0142"]') as HTMLElement;
      expect(active).not.toBeNull();
      expect(active).toHaveAttribute('data-unread', 'true');
      expect(within(active).queryByTestId('report-read-state')).toBeNull();
    });

    it('keeps focus on the error title when Retry fails again', async () => {
      vi.spyOn(apiClient, 'getReports')
        .mockRejectedValueOnce(new ClientError('timeout'))
        .mockRejectedValueOnce(new ClientError('timeout'));

      render(ReportsView);
      await screen.findByTestId('error-state');

      await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

      await waitFor(() => {
        const title = document.querySelector('.error-state__title');
        expect(title).not.toBeNull();
        expect(document.activeElement).toBe(title);
      });
    });

    it('opens a report outside the first page and keeps two reports of one plan apart', async () => {
      const olderReport: ReportItem = {
        id: 'rep-older-001',
        from: { project: 'pm-mcp-clients', epic: 'relay-hardening', plan: 'fix-relay' },
        kind: 'plan.ended',
        subject: 'Older report of fix-relay',
        created_at: '2026-10-14T11:20:00Z',
        detail: '/api/v1/plans/fix-relay/completion',
      };
      const olderPage: ReportsPage = {
        items: [olderReport],
        unread_count: 0,
        has_older: false,
        older_count: 0,
      };

      vi.spyOn(apiClient, 'getReports').mockImplementation(async (older?: boolean) => {
        if (older) return olderPage;
        return mockPage;
      });
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());

      window.history.replaceState(null, '', '/reports');
      // Open specifically rep-older-001 which is beyond the first page
      runtimeStore.update((s) => ({
        ...s,
        currentRoute: 'report',
        selectedReportId: 'rep-older-001',
      }));

      render(ReportsView);

      // The view loads older reports and opens detail for rep-older-001
      await waitFor(() => {
        expect(window.location.pathname).toBe('/reports/rep-older-001');
      });
      expect(get(runtimeStore).selectedReportId).toBe('rep-older-001');

      // Now click rep-0142 (another report of the SAME plan fix-relay)
      const card = screen.getByText('Ended: merged (#214)').closest('.report-card') as HTMLElement;
      await fireEvent.click(within(card).getByTestId('report-details'));

      // The selection switches to rep-0142, keeping them apart instead of rewriting to one
      await waitFor(() => {
        expect(get(runtimeStore).selectedReportId).toBe('rep-0142');
      });
      expect(window.location.pathname).toBe('/reports/rep-0142');
    });

    it.each([
      ['a detail that names no view', '/api/v1/runtime', 'has a detail this client cannot read.'],
      ['no detail', null, 'has no detail to open.'],
    ])(
      'leaves a report with %s unread when its address is opened, and says so',
      async (_which, detail, line) => {
        const report = normaliseReportItem({ ...mockReports[0], detail });
        const markRead = vi.spyOn(apiClient, 'markReportRead');
        vi.spyOn(apiClient, 'getReports').mockResolvedValue({
          items: [report],
          unread_count: 1,
          has_older: false,
          older_count: 0,
        });
        window.history.replaceState(null, '', `/reports/${report.id}`);
        runtimeStore.update((s) => ({ ...s, currentRoute: 'report', selectedReportId: report.id }));

        render(ReportsView);

        expect(await screen.findByTestId('unresolvable-report-notice')).toHaveTextContent(line);
        expect(markRead).not.toHaveBeenCalled();
        expect(window.location.pathname).toBe('/reports');
        expect(document.querySelectorAll('.report-card')).toHaveLength(1);
      },
    );

    it('shows notice for an unresolvable report', async () => {
      window.history.replaceState(null, '', '/reports/rep-non-existent');
      vi.spyOn(apiClient, 'getReport').mockResolvedValue(null as unknown as ReportItem);
      runtimeStore.update((s) => ({
        ...s,
        currentRoute: 'report',
        selectedReportId: 'rep-non-existent',
      }));

      vi.spyOn(apiClient, 'getReports').mockResolvedValue({
        items: mockReports,
        unread_count: 3,
        has_older: false,
        older_count: 0,
      });

      render(ReportsView);

      await waitFor(() => {
        expect(screen.getByTestId('unresolvable-report-notice')).toBeInTheDocument();
      });
      expect(screen.getByTestId('unresolvable-report-notice')).toHaveTextContent(
        'There is no report rep-non-existent. The unread reports are below.',
      );
    });
  });

  describe('what a row and the head say (PLAN-UI3-12, deliverable 4)', () => {
    /** The stylesheet of the view, for the rules jsdom does not apply. */
    const css = stylesheetOf(path.resolve(__dirname, 'ReportsView.svelte'));

    /** @returns a page of two reports that carry the values of their subjects */
    function endedAndStarted(): ReportsPage {
      return {
        items: [
          {
            id: 'rep-0142',
            from: { project: 'pm-mcp-clients', epic: 'relay-hardening', plan: 'fix-relay' },
            kind: 'plan.ended',
            subject: 'ended: merged (#214)',
            subject_params: { plan: 'fix-relay', outcome: 'merged (#214)' },
            body: '3 of 3 deliverables · 2 h 40 min',
            detail: '/api/v1/plans/fix-relay/completion',
            created_at: '2026-10-16T11:20:00Z',
          },
          {
            id: 'rep-0141',
            from: { project: 'pm-mcp-clients', epic: 'relay-hardening', plan: 'relay-token-store' },
            kind: 'plan.started',
            subject: 'relay-token-store started by you',
            subject_params: { plan: 'relay-token-store', by: 'operator' },
            created_at: '2026-10-16T11:21:00Z',
          },
          {
            id: 'rep-0140',
            from: { project: 'pm-mcp-clients', epic: 'relay-hardening' },
            kind: 'epic.ended',
            subject: 'ended: completed',
            subject_params: { epic: 'relay-hardening', end: 'completed' },
            created_at: '2026-10-16T11:22:00Z',
          },
        ] as ReportItem[],
        unread_count: 3,
        has_older: false,
        older_count: 0,
      };
    }

    it('names the plan or the epic before the subject of a report that says only how it ended (WR2-222)', async () => {
      vi.spyOn(apiClient, 'getReports').mockResolvedValue(endedAndStarted());

      render(ReportsView);
      await screen.findByText('ended: merged (#214)');

      const ended = document.querySelector(
        '[data-report-id="rep-0142"] .report-card__lead',
      ) as HTMLElement;
      const name = within(ended).getByTestId('report-own-name');
      expect(name).toHaveTextContent('fix-relay');
      expect(
        name.compareDocumentPosition(within(ended).getByText('ended: merged (#214)')) &
          Node.DOCUMENT_POSITION_FOLLOWING,
      ).toBeTruthy();
      expect(ended).toHaveTextContent('fix-relay ended: merged (#214)');
      const epic = document.querySelector(
        '[data-report-id="rep-0140"] .report-card__lead',
      ) as HTMLElement;
      expect(epic).toHaveTextContent('relay-hardening ended: completed');
      // A subject that names its plan itself is not led by the name a second time.
      const started = document.querySelector('[data-report-id="rep-0141"]') as HTMLElement;
      expect(within(started).queryByTestId('report-own-name')).toBeNull();
    });

    it('names the plan in the trail of an opened report, in the chosen language (WR2-222, WR2-023)', async () => {
      vi.spyOn(apiClient, 'getReports').mockResolvedValue(endedAndStarted());
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      messagesStore.set(loadMessages('de'));
      currentLocale.set('de');

      try {
        render(ReportsView);
        const card = (await screen.findByText('ist beendet: zusammengeführt (#214)')).closest(
          '.report-card',
        ) as HTMLElement;
        await fireEvent.click(within(card).getByTestId('report-details'));

        await waitFor(() => {
          expect(get(runtimeStore).currentReportTitle).toBe(
            'fix-relay ist beendet: zusammengeführt (#214)',
          );
        });
      } finally {
        messagesStore.set(loadMessages('en'));
        currentLocale.set('en');
      }
    });

    it('gives the filter a short hint beside an opened report and on a narrow page (WR2-363)', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());

      const wide = render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      expect(screen.getByRole('searchbox')).toHaveAttribute(
        'placeholder',
        'Filter by project, plan, subject, body, or date',
      );
      await fireEvent.click(screen.getAllByTestId('report-details')[0]!);
      await waitFor(() => {
        expect(screen.getByRole('searchbox')).toHaveAttribute('placeholder', 'Filter as you type');
      });
      wide.unmount();

      runtimeStore.update((s) => ({
        ...s,
        currentRoute: 'reports',
        selectedReportId: null,
        selectedReportDetailPlanId: null,
      }));
      window.history.replaceState(null, '', '/reports');
      window.innerWidth = 390;
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      expect(screen.getByRole('searchbox')).toHaveAttribute('placeholder', 'Filter as you type');
    });

    it('sets the path as one line of running text, and keeps state, time and the menu together (WR2-223)', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');

      const from = document.querySelector(
        '[data-report-id="rep-0142"] .report-from',
      ) as HTMLElement;
      // A link directly inside a paragraph takes the height of its line (Link, running text).
      expect(from.tagName).toBe('P');
      for (const link of within(from).getAllByRole('link')) {
        expect(link.parentElement).toBe(from);
      }
      expect(from).toHaveTextContent('pm-mcp-clients › relay-hardening › fix-relay');
      const tail = ruleOf(css, '.report-card__tail');
      expect(tail).toMatch(/flex-wrap:\s*nowrap/);
      expect(tail).toMatch(/white-space:\s*nowrap/);
    });

    it('joins the count of unread reports to the title (WR2-356)', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');

      const title = screen.getByRole('heading', { level: 1, name: 'Reports' })
        .parentElement as HTMLElement;
      expect(title).toHaveClass('reports-header__title');
      expect(within(title).getByTestId('unread-count')).toHaveTextContent('3 unread reports');
      expect(title).toHaveTextContent('Reports · 3 unread reports');
      expect(ruleOf(css, '.reports-header__title')).toMatch(/align-items:\s*baseline/);
    });

    it('offers Mark all shown read only while a shown report is unread (WR2-356)', async () => {
      vi.spyOn(apiClient, 'getReports').mockResolvedValue({
        items: [mockReports[0]!],
        unread_count: 1,
        has_older: false,
        older_count: 0,
      });
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());

      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      expect(screen.getByRole('button', { name: /Mark all shown read/i })).toBeInTheDocument();

      // Opening the detail reads the report; its row stays beside the detail, read.
      await fireEvent.click(screen.getByTestId('report-details'));
      await screen.findByTestId('report-read-state');

      expect(screen.queryByRole('button', { name: /Mark all shown read/i })).toBeNull();
      expect(screen.queryByTestId('unread-count')).toBeNull();
    });

    it('sets Show the text at the left in the look of the other small acts (WR2-357)', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');

      const toggle = screen.getByRole('button', { name: /Show the text/i });
      expect(toggle).toHaveClass('btn--secondary');
      expect(toggle.parentElement).toHaveClass('report-card__body-toggle');
      expect(ruleOf(css, '.report-card__body-toggle')).toMatch(/justify-content:\s*flex-start/);
    });

    it('makes opening a report a step of the history, and another report beside it none (WR2-267)', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      window.history.replaceState(null, '', '/reports');
      const push = vi.spyOn(window.history, 'pushState');

      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      const details = screen.getAllByTestId('report-details');
      await fireEvent.click(details[0]!);

      await waitFor(() => {
        expect(window.location.pathname).toBe('/reports/rep-0142');
      });
      expect(push).toHaveBeenCalledTimes(1);
      expect(push.mock.calls[0]?.[2]).toBe('/reports/rep-0142');

      // A second report opened beside the list is a sibling of the first: it replaces the entry.
      await fireEvent.click(screen.getAllByTestId('report-details')[1]!);
      await waitFor(() => {
        expect(window.location.pathname).toBe('/reports/rep-0139');
      });
      expect(push).toHaveBeenCalledTimes(1);
    });

    it('closes the report on Back and opens it again on Forward (WR2-267)', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      // The report the address names was read by its first opening, and the runtime says so.
      vi.spyOn(apiClient, 'getReport').mockResolvedValue({
        ...mockReports[0]!,
        read_at: '2026-10-16T11:30:00Z',
      });
      window.history.replaceState(null, '', '/reports');

      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-details')[0]!);
      await waitFor(() => {
        expect(document.querySelector('.report-title')).not.toBeNull();
      });

      // Back: the address names the list again.
      window.history.replaceState(null, '', '/reports');
      adoptRouteFromLocation();
      await waitFor(() => {
        expect(document.querySelector('.report-title')).toBeNull();
      });
      expect(get(runtimeStore).currentRoute).toBe('reports');
      // The list is read again meanwhile; the runtime counts two unread reports now.
      vi.spyOn(apiClient, 'getReports').mockResolvedValue({
        items: mockReports.slice(1),
        unread_count: 2,
        has_older: false,
        older_count: 0,
      });
      eventHandler?.('report.read', { report_ids: [] });
      await waitFor(() => expect(document.querySelectorAll('.report-card')).toHaveLength(2));

      // Forward: the address names the report, which the list holds no more.
      window.history.replaceState(null, '', '/reports/rep-0142');
      adoptRouteFromLocation();
      await waitFor(() => {
        expect(document.querySelector('.report-title')).not.toBeNull();
      });
      expect(window.location.pathname).toBe('/reports/rep-0142');
      expect(document.querySelector('.report-card--active')).toHaveAttribute(
        'data-report-id',
        'rep-0142',
      );
      // A report that was read already is not counted as read a second time.
      await waitFor(() => expect(apiClient.markReportRead).toHaveBeenCalledTimes(2));
      expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports');
    });

    it('opens the report selected while the first address is still being read', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      let endFirst: (report: ReportItem) => void = () => {};
      const byId = vi.spyOn(apiClient, 'getReport').mockImplementation(
        () =>
          new Promise<ReportItem>((resolve) => {
            endFirst = resolve;
          }),
      );
      window.history.replaceState(null, '', '/reports/rep-0001');
      runtimeStore.update((s) => ({ ...s, currentRoute: 'report', selectedReportId: 'rep-0001' }));

      render(ReportsView);
      await waitFor(() => expect(byId).toHaveBeenCalledWith('rep-0001'));
      runtimeStore.update((s) => ({ ...s, selectedReportId: 'rep-0142' }));
      await tick();
      endFirst({ ...mockReports[0]!, id: 'rep-0001' });

      await waitFor(() => {
        expect(document.querySelector('.report-title')).not.toBeNull();
      });
      expect(document.querySelector('.report-card--active')).toHaveAttribute(
        'data-report-id',
        'rep-0142',
      );
      expect(window.location.pathname).toBe('/reports/rep-0142');
    });

    it('neither reads a report nor marks its cleanup item while a changed form holds the page (PLAN-UI3-11 leftover)', async () => {
      const cleanupReport: ReportItem = {
        id: 'rep-0130',
        from: { project: 'pm-mcp-clients' },
        kind: 'system.cleanup_due',
        subject: 'Cleanup is due',
        subject_params: { item: 'fix-relay' },
        created_at: '2026-10-16T09:00:00Z',
        detail: '/api/v1/system/cleanup',
      };
      vi.spyOn(apiClient, 'getReports').mockResolvedValue({
        items: [cleanupReport],
        unread_count: 1,
        has_older: false,
        older_count: 0,
      });
      const question: { answer?: (leave: boolean) => void } = {};
      /** @returns the answer to the question that stands, read anew so no earlier check narrows it */
      const answerOf = (): ((leave: boolean) => void) | undefined => question.answer;
      let asking = false;
      const guard = createUnsavedChangesGuard({
        isDirty: () => true,
        ask: () =>
          new Promise<boolean>((resolve) => {
            asking = true;
            question.answer = (leave) => {
              asking = false;
              resolve(leave);
            };
          }),
      });
      const unregister = registerLeaveGuard({ guard, asking: () => asking });

      try {
        render(ReportsView);
        const card = (await screen.findByText('Cleanup is due')).closest(
          '.report-card',
        ) as HTMLElement;
        await fireEvent.click(within(card).getByTestId('report-details'));
        await waitFor(() => expect(answerOf()).toBeDefined());

        // The question stands: nothing of the opening has happened yet.
        expect(get(runtimeStore).cleanupHighlightItemId ?? null).toBeNull();
        expect(apiClient.markReportRead).not.toHaveBeenCalled();
        expect(get(runtimeStore).currentRoute).toBe('reports');

        // Stay leaves no mark behind.
        answerOf()?.(false);
        await tick();
        expect(get(runtimeStore).cleanupHighlightItemId ?? null).toBeNull();
        expect(apiClient.markReportRead).not.toHaveBeenCalled();

        // Leave repeats the whole opening.
        delete question.answer;
        await fireEvent.click(within(card).getByTestId('report-details'));
        await waitFor(() => expect(answerOf()).toBeDefined());
        answerOf()?.(true);
        await waitFor(() => {
          expect(get(runtimeStore).currentRoute).toBe('cleanup');
        });
        expect(get(runtimeStore).cleanupHighlightItemId).toBe('fix-relay');
        expect(apiClient.markReportRead).toHaveBeenCalledWith('rep-0130');
      } finally {
        unregister();
        resetLeaveGuards();
      }
    });
  });

  it('leads a report without a kind by the mark of a plan (WC-275)', async () => {
    const { kind: _kind, ...withoutKind } = mockReports[0]!;
    vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      items: [{ ...withoutKind, from: { project: 'pm-mcp-clients' } } as ReportItem],
      unread_count: 1,
      has_older: false,
      older_count: 0,
    });
    render(ReportsView);
    await waitFor(() =>
      expect(document.querySelector('.report-card .kind-mark')).toHaveAttribute(
        'data-kind',
        'plan',
      ),
    );
  });

  it('takes the line height of a body from the token of its size (WC-164)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'ReportsView.svelte'));
    expect(ruleOf(sheet, '.report-card__body')).toMatch(/line-height:\s*var\(--line-height-xs\);/);
  });

  describe('a marking that is taken back (PLAN-UI3-12, deliverable 9)', () => {
    /** The reports the runtime holds as unread, in the order of the list. */
    let unread: ReportItem[] = [];

    /** @returns the ids of the rows, in the order the list shows them */
    const rows = (): (string | undefined)[] =>
      [...document.querySelectorAll<HTMLElement>('.report-card')].map(
        (row) => row.dataset.reportId,
      );
    /** @returns the act in the list's head, which stays when the toast is gone */
    const headUndo = (): HTMLElement | null => screen.queryByTestId('reports-undo');
    /** @returns the toast, which is empty while none is shown */
    const toast = (): HTMLElement => document.querySelector('.toast') as HTMLElement;

    /** @param ids the reports the runtime holds as read from now on */
    function readByRuntime(ids: string[]): void {
      unread = unread.filter((report) => !ids.includes(report.id));
    }

    /** @param ids the reports the runtime holds as unread again */
    function unreadByRuntime(ids: string[]): void {
      unread = [...unread, ...mockReports.filter((report) => ids.includes(report.id))].sort(
        (a, b) => (b.created_at ?? '').localeCompare(a.created_at ?? ''),
      );
    }

    /** The row of the first report, also where it stands beside its open detail. */
    const row = (): HTMLElement | null => document.querySelector('[data-report-id="rep-0142"]');

    /** Renders the list and marks the report of the first row read from its menu. */
    async function markFirstRead(): Promise<void> {
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-row-menu')[0]!);
      await fireEvent.click(await screen.findByRole('menuitem', { name: 'Mark read' }));
      await waitFor(() => expect(headUndo()).not.toBeNull());
    }

    beforeEach(() => {
      window.history.replaceState(null, '', '/reports');
      unread = [...mockReports];
      vi.spyOn(apiClient, 'getReports').mockImplementation(async () => ({
        items: unread,
        unread_count: unread.length,
        has_older: false,
        older_count: 0,
      }));
      vi.spyOn(apiClient, 'markReportRead').mockImplementation(async (id) => {
        const read = unread.filter((report) => report.id === id).map((report) => report.id);
        readByRuntime([id]);
        return { marked_count: read.length, report_ids: read };
      });
      vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(async (ids) => {
        readByRuntime(ids);
        return { marked_count: ids.length, report_ids: ids };
      });
      vi.spyOn(apiClient, 'markReportsUnread').mockImplementation(async (ids) => {
        unreadByRuntime(ids);
        return ids;
      });
    });

    it('takes back exactly the one report that was marked read, from the toast', async () => {
      render(ReportsView);
      await markFirstRead();
      await waitFor(() => expect(toast()).toHaveTextContent('1 report marked read.'));
      expect(rows()).toEqual(['rep-0139', 'rep-0131']);

      await fireEvent.click(within(toast()).getByRole('button', { name: 'Undo' }));

      expect(apiClient.markReportsUnread).toHaveBeenCalledWith(['rep-0142']);
      await waitFor(() => expect(rows()).toEqual(['rep-0142', 'rep-0139', 'rep-0131']));
      expect(screen.getByTestId('unread-count')).toHaveTextContent('3 unread reports');
      await waitFor(() => expect(toast()).toHaveTextContent('1 report is unread again.'));
      expect(within(toast()).queryByRole('button')).toBeNull();
      expect(headUndo()).toBeNull();
    });

    it('keeps the act in the head when the toast is gone, until the next marking', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      vi.useFakeTimers();
      try {
        await fireEvent.click(screen.getAllByTestId('report-row-menu')[0]!);
        await fireEvent.click(screen.getByRole('menuitem', { name: 'Mark read' }));
        await vi.advanceTimersByTimeAsync(0);
        expect(within(toast()).getByRole('button', { name: 'Undo' })).toBeInTheDocument();
        await vi.advanceTimersByTimeAsync(4000);
        expect(within(toast()).queryByRole('button')).toBeNull();
      } finally {
        vi.useRealTimers();
      }
      expect(headUndo()).toHaveAccessibleName('Undo');

      await fireEvent.click(screen.getByRole('button', { name: 'Mark all shown read' }));
      await waitFor(() => expect(toast()).toHaveTextContent('2 reports marked read.'));
      await fireEvent.click(headUndo()!);

      // The later marking is the one that is taken back.
      expect(apiClient.markReportsUnread).toHaveBeenCalledTimes(1);
      expect(apiClient.markReportsUnread).toHaveBeenCalledWith(['rep-0139', 'rep-0131']);
    });

    it('takes the act away with the list', async () => {
      const { unmount } = render(ReportsView);
      await markFirstRead();
      unmount();

      render(ReportsView);
      await screen.findByText('Ended: no change');
      expect(headUndo()).toBeNull();
    });

    it('leaves out what another device had read, and does not touch a report that arrived meanwhile', async () => {
      const arrived: ReportItem = {
        id: 'rep-0150',
        from: { project: 'pm-mcp-core' },
        kind: 'project.onboarded',
        subject: 'Arrived meanwhile',
        created_at: '2026-10-16T12:00:00Z',
      };
      vi.spyOn(apiClient, 'getReport').mockResolvedValue(arrived);
      vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(async (ids) => {
        readByRuntime(ids);
        return { marked_count: 2, report_ids: ['rep-0142', 'rep-0131'] };
      });
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getByRole('button', { name: 'Mark all shown read' }));
      await waitFor(() => expect(toast()).toHaveTextContent('2 reports marked read.'));
      unread = [arrived];
      eventHandler?.('report.sent', { report_id: arrived.id });
      await screen.findByText('Arrived meanwhile');

      await fireEvent.click(headUndo()!);

      expect(apiClient.markReportsUnread).toHaveBeenCalledWith(['rep-0142', 'rep-0131']);
      await waitFor(() => expect(rows().toSorted()).toEqual(['rep-0131', 'rep-0142', 'rep-0150']));
      expect(screen.getByTestId('unread-count')).toHaveTextContent('3 unread reports');
    });

    it.each([
      ['names none, and marked them all', { marked_count: 3 }, true],
      ['names none, and marked fewer', { marked_count: 2 }, false],
      ['marked none', { marked_count: 0, report_ids: [] }, false],
    ])(
      'offers the act only for reports it knows: the runtime %s',
      async (_what, answer, offered) => {
        vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(async (ids) => {
          readByRuntime(ids);
          return answer;
        });
        render(ReportsView);
        await screen.findByText('Ended: merged (#214)');
        await fireEvent.click(screen.getByRole('button', { name: 'Mark all shown read' }));

        await screen.findByText('Nothing new');
        expect(headUndo() !== null).toBe(offered);
      },
    );

    it('offers nothing from a count alone when a shown report had been read before', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(async (ids) => {
        readByRuntime(ids);
        return { marked_count: 2 };
      });
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-details')[0]!);
      await waitFor(() => expect(row()).toHaveAttribute('data-unread', 'false'));

      await fireEvent.click(screen.getByRole('button', { name: 'Mark all shown read' }));

      await waitFor(() => expect(toast()).toHaveTextContent('2 reports marked read.'));
      expect(headUndo()).toBeNull();
    });

    it.each(['Mark read', 'Mark all shown read'])(
      'offers no act for a report that was unread again before the answer to %s',
      async (name) => {
        let answer: () => void = () => {};
        const held = new Promise<{ marked_count: number; report_ids: string[] }>((resolve) => {
          answer = () => resolve({ marked_count: 1, report_ids: ['rep-0142'] });
        });
        vi.spyOn(apiClient, 'markReportRead').mockReturnValue(held);
        vi.spyOn(apiClient, 'markAllReportsRead').mockReturnValue(held);
        render(ReportsView);
        await screen.findByText('Ended: merged (#214)');
        if (name === 'Mark read') {
          await fireEvent.click(screen.getAllByTestId('report-row-menu')[0]!);
          await fireEvent.click(await screen.findByRole('menuitem', { name }));
        } else {
          await fireEvent.click(screen.getByRole('button', { name }));
        }
        eventHandler?.('report.read', { report_ids: ['rep-0142'] });
        eventHandler?.('report.unread', { report_ids: ['rep-0142'] });

        answer();

        await waitFor(() => expect(toast()).toHaveTextContent('1 report marked read.'));
        expect(headUndo()).toBeNull();
        await waitFor(() => expect(rows()).toContain('rep-0142'));
      },
    );

    it('says that all could not be marked read, also where the stream began anew meanwhile', async () => {
      let fail: (error: Error) => void = () => {};
      vi.spyOn(apiClient, 'markAllReportsRead').mockReturnValue(
        new Promise((_resolve, reject) => {
          fail = reject;
        }),
      );
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getByRole('button', { name: 'Mark all shown read' }));
      const reads = vi.mocked(apiClient.getReports).mock.calls.length;
      eventHandler?.('reset', {});
      await waitFor(() => expect(apiClient.getReports).toHaveBeenCalledTimes(reads + 1));

      fail(new ClientError('timeout'));

      await waitFor(() => expect(apiClient.getReports).toHaveBeenCalledTimes(reads + 2));
      await waitFor(() => expect(screen.getByTestId('reports-refreshing')).toHaveTextContent(/^$/));
      expect(screen.getByRole('alert')).toBeInTheDocument();
    });

    it.each([
      ['before the new list', true],
      ['after the new list', false],
    ])(
      'offers no undo of a report the new list serves as unread, where the undo was lost %s',
      async (_when, first) => {
        let fail: (error: Error) => void = () => {};
        vi.spyOn(apiClient, 'markReportsUnread').mockReturnValue(
          new Promise<string[]>((_resolve, reject) => {
            fail = reject;
          }),
        );
        render(ReportsView);
        await markFirstRead();
        await fireEvent.click(headUndo()!);
        unreadByRuntime(['rep-0142']);
        if (first) {
          fail(new ClientError('timeout'));
          await screen.findByRole('alert');
        }
        eventHandler?.('reset', {});
        await waitFor(() => expect(rows()).toContain('rep-0142'));
        if (!first) {
          fail(new ClientError('timeout'));
          await tick();
        }

        await waitFor(() => expect(headUndo()).toBeNull());
        expect(screen.queryByRole('alert')).toBeNull();
      },
    );

    it('reads the list once more when a reading was under way as the stream began anew', async () => {
      let answer: () => void = () => {};
      vi.spyOn(apiClient, 'markReportRead').mockReturnValue(
        new Promise((resolve) => {
          answer = () => resolve({ marked_count: 1, report_ids: ['rep-0142'] });
        }),
      );
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-row-menu')[0]!);
      await fireEvent.click(await screen.findByRole('menuitem', { name: 'Mark read' }));
      const reads = vi.mocked(apiClient.getReports).mock.calls.length;
      // The lost events said that it was read and is unread again.
      eventHandler?.('reset', {});
      await waitFor(() => expect(apiClient.getReports).toHaveBeenCalledTimes(reads + 1));
      await waitFor(() => expect(screen.getByTestId('reports-refreshing')).toHaveTextContent(/^$/));

      answer();

      await waitFor(() => expect(apiClient.getReports).toHaveBeenCalledTimes(reads + 2));
      await waitFor(() => expect(rows()).toContain('rep-0142'));
      expect(headUndo()).toBeNull();
    });

    it('offers the act also where the event of the own marking comes before its answer', async () => {
      vi.spyOn(apiClient, 'markReportRead').mockImplementation(async (id) => {
        readByRuntime([id]);
        eventHandler?.('report.read', { report_ids: [id] });
        return { marked_count: 1, report_ids: [id] };
      });
      render(ReportsView);
      await markFirstRead();
      await fireEvent.click(headUndo()!);

      expect(apiClient.markReportsUnread).toHaveBeenCalledWith(['rep-0142']);
    });

    it('offers no act for a report its opened detail had read before', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-details')[0]!);
      await waitFor(() =>
        expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports'),
      );
      await fireEvent.click(screen.getAllByTestId('report-row-menu')[0]!);
      await fireEvent.click(await screen.findByRole('menuitem', { name: 'Mark read' }));

      await waitFor(() => expect(apiClient.markReportRead).toHaveBeenCalledTimes(2));
      await tick();
      expect(headUndo()).toBeNull();
    });

    it('offers no act for a report another device had read, whose event has not come yet', async () => {
      vi.spyOn(apiClient, 'markReportRead').mockImplementation(async (id) => {
        readByRuntime([id]);
        return { marked_count: 0, report_ids: [] };
      });
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-row-menu')[0]!);
      await fireEvent.click(await screen.findByRole('menuitem', { name: 'Mark read' }));

      await waitFor(() => expect(rows()).toEqual(['rep-0139', 'rep-0131']));
      expect(headUndo()).toBeNull();
      expect(toast()).toHaveTextContent(/^$/);
    });

    it.each([
      ['before another report is marked', false],
      ['after another report was marked', true],
    ])('repeats an undo that failed %s for its own reports', async (_when, late) => {
      let fail: (error: Error) => void = () => {};
      vi.spyOn(apiClient, 'markReportsUnread').mockReturnValueOnce(
        new Promise<string[]>((_resolve, reject) => {
          fail = reject;
        }),
      );
      render(ReportsView);
      await markFirstRead();
      await fireEvent.click(headUndo()!);
      if (!late) {
        fail(new ClientError('timeout'));
        await screen.findByRole('alert');
      }
      await fireEvent.click(screen.getAllByTestId('report-row-menu')[0]!);
      await fireEvent.click(await screen.findByRole('menuitem', { name: 'Mark read' }));
      await waitFor(() => expect(rows()).toEqual(['rep-0131']));
      if (late) fail(new ClientError('timeout'));

      const alert = await screen.findByRole('alert');
      await fireEvent.click(within(alert).getByRole('button'));

      await waitFor(() => expect(rows()).toEqual(['rep-0142', 'rep-0131']));
      expect(vi.mocked(apiClient.markReportsUnread).mock.calls).toEqual([
        [['rep-0142']],
        [['rep-0142']],
      ]);
      // The later marking is still the one the head offers.
      await fireEvent.click(headUndo()!);
      expect(apiClient.markReportsUnread).toHaveBeenLastCalledWith(['rep-0139']);
    });

    it('leaves a report read that was read elsewhere while its undo was answered', async () => {
      let answer: (ids: string[]) => void = () => {};
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      vi.spyOn(apiClient, 'markReportsUnread').mockReturnValue(
        new Promise<string[]>((resolve) => {
          answer = resolve;
        }),
      );
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getByRole('button', { name: 'Mark all shown read' }));
      await waitFor(() => expect(headUndo()).not.toBeNull());
      await fireEvent.click(headUndo()!);
      unreadByRuntime(['rep-0142', 'rep-0139', 'rep-0131']);
      eventHandler?.('report.unread', { report_ids: ['rep-0142', 'rep-0139', 'rep-0131'] });
      await waitFor(() => expect(rows()).toHaveLength(3));
      await fireEvent.click(screen.getAllByTestId('report-details')[0]!);
      await waitFor(() => expect(row()).toHaveAttribute('data-unread', 'false'));
      eventHandler?.('report.read', { report_ids: ['rep-0142'] });

      answer(['rep-0142', 'rep-0139', 'rep-0131']);

      await waitFor(() => expect(toast()).toHaveTextContent('unread again'));
      expect(row()).toHaveAttribute('data-unread', 'false');
    });

    /** Marks the first report read and takes it back, which fails. */
    async function failTheUndo(): Promise<HTMLElement> {
      vi.spyOn(apiClient, 'markReportsUnread').mockRejectedValueOnce(new ClientError('timeout'));
      render(ReportsView);
      await markFirstRead();
      await fireEvent.click(headUndo()!);
      return screen.findByRole('alert');
    }

    it.each([
      [
        'all others are marked read',
        async () => {
          await fireEvent.click(screen.getByRole('button', { name: 'Mark all shown read' }));
          await screen.findByText('Nothing new');
        },
      ],
      [
        'the stream began anew',
        async () => {
          const reads = vi.mocked(apiClient.getReports).mock.calls.length;
          eventHandler?.('reset', {});
          await waitFor(() => expect(apiClient.getReports).toHaveBeenCalledTimes(reads + 1));
          await waitFor(() =>
            expect(screen.getByTestId('reports-refreshing')).toHaveTextContent(/^$/),
          );
        },
      ],
    ])('keeps an undo that failed when %s', async (_what, act) => {
      await failTheUndo();
      await act();

      await fireEvent.click(within(screen.getByRole('alert')).getByRole('button'));

      expect(apiClient.markReportsUnread).toHaveBeenLastCalledWith(['rep-0142']);
      await waitFor(() => expect(rows()).toContain('rep-0142'));
      expect(screen.queryByRole('alert')).toBeNull();
    });

    it('repeats a failed undo only once the one under way is answered', async () => {
      const alert = await failTheUndo();
      let answer: (ids: string[]) => void = () => {};
      await fireEvent.click(screen.getAllByTestId('report-row-menu')[0]!);
      await fireEvent.click(await screen.findByRole('menuitem', { name: 'Mark read' }));
      await waitFor(() => expect(rows()).toEqual(['rep-0131']));
      vi.mocked(apiClient.markReportsUnread).mockReturnValueOnce(
        new Promise<string[]>((resolve) => {
          answer = resolve;
        }),
      );
      await fireEvent.click(headUndo()!);
      await fireEvent.click(within(alert).getByRole('button'));
      expect(screen.getByRole('alert')).toBeInTheDocument();
      unreadByRuntime(['rep-0139']);
      answer(['rep-0139']);
      await waitFor(() => expect(rows()).toEqual(['rep-0139', 'rep-0131']));

      await fireEvent.click(within(screen.getByRole('alert')).getByRole('button'));
      expect(apiClient.markReportsUnread).toHaveBeenLastCalledWith(['rep-0142']);
    });

    it('calls no undo failed whose reports the runtime says are unread again', async () => {
      let fail: (error: Error) => void = () => {};
      vi.spyOn(apiClient, 'markReportsUnread').mockReturnValue(
        new Promise<string[]>((_resolve, reject) => {
          fail = reject;
        }),
      );
      render(ReportsView);
      await markFirstRead();
      await fireEvent.click(headUndo()!);
      unreadByRuntime(['rep-0142']);
      eventHandler?.('report.unread', { report_ids: ['rep-0142'] });
      readByRuntime(['rep-0142']);
      eventHandler?.('report.read', { report_ids: ['rep-0142'] });

      fail(new ClientError('timeout'));

      await waitFor(() => expect(rows()).toEqual(['rep-0139', 'rep-0131']));
      await tick();
      expect(screen.queryByRole('alert')).toBeNull();
      expect(headUndo()).toBeNull();
    });

    it('shows the open row unread again when the lost stream had said so', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-details')[0]!);
      await waitFor(() => expect(row()).toHaveAttribute('data-unread', 'false'));
      await waitFor(() =>
        expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports'),
      );
      unreadByRuntime(['rep-0142']);

      eventHandler?.('reset', {});

      await waitFor(() => expect(row()).toHaveAttribute('data-unread', 'true'));
      expect(screen.getByTestId('unread-count')).toHaveTextContent('3 unread reports');
    });

    it('reads the list again after a stream that lost events', async () => {
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      readByRuntime(['rep-0139']);

      eventHandler?.('reset', {});

      await waitFor(() => expect(rows()).toEqual(['rep-0142', 'rep-0131']));
    });

    it('keeps the row beside its open detail when it is read elsewhere a second time', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-details')[0]!);
      await waitFor(() => expect(row()).toHaveAttribute('data-unread', 'false'));
      unreadByRuntime(['rep-0142']);
      eventHandler?.('report.unread', { report_ids: ['rep-0142'] });
      await waitFor(() => expect(row()).toHaveAttribute('data-unread', 'true'));

      readByRuntime(['rep-0142']);
      eventHandler?.('report.read', { report_ids: ['rep-0142'] });

      await waitFor(() =>
        expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports'),
      );
      expect(row()).toHaveAttribute('data-unread', 'false');
    });

    it('offers no act of its own when a detail is opened', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-details')[0]!);
      await waitFor(() => expect(document.querySelector('.report-title')).not.toBeNull());
      await waitFor(() => expect(apiClient.markReportRead).toHaveBeenCalledWith('rep-0142'));
      await tick();

      expect(headUndo()).toBeNull();
      expect(toast()).toHaveTextContent(/^$/);
    });

    it('keeps the act of the marking before when a detail is opened', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      render(ReportsView);
      await markFirstRead();
      await fireEvent.click(screen.getAllByTestId('report-details')[0]!);
      await waitFor(() => expect(apiClient.markReportRead).toHaveBeenCalledTimes(2));

      await fireEvent.click(headUndo()!);
      expect(apiClient.markReportsUnread).toHaveBeenCalledWith(['rep-0142']);
    });

    it('brings a report back that another client made unread: the list, the count and the open detail', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-details')[0]!);
      await waitFor(() => expect(row()).toHaveAttribute('data-unread', 'false'));
      await waitFor(() =>
        expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports'),
      );
      readByRuntime(['rep-0131']);
      eventHandler?.('report.read', { report_ids: ['rep-0131'] });
      await waitFor(() => expect(rows()).toEqual(['rep-0142', 'rep-0139']));

      unreadByRuntime(['rep-0142', 'rep-0131']);
      eventHandler?.('report.unread', { report_ids: ['rep-0142', 'rep-0131'] });

      await waitFor(() => expect(rows()).toEqual(['rep-0142', 'rep-0139', 'rep-0131']));
      expect(row()).toHaveAttribute('data-unread', 'true');
      expect(document.querySelector('.report-title')).not.toBeNull();
      expect(screen.getByTestId('unread-count')).toHaveTextContent('3 unread reports');

      // A later read of it counts again.
      eventHandler?.('report.read', { report_ids: ['rep-0131'] });
      await waitFor(() =>
        expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports'),
      );
    });

    it('keeps the row beside its open detail when the first page does not reach it', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-details')[0]!);
      await waitFor(() => expect(rows()).toHaveLength(3));
      readByRuntime(['rep-0142']);

      eventHandler?.('report.unread', { report_ids: ['rep-0142'] });

      await waitFor(() =>
        expect(document.querySelector('[data-report-id="rep-0142"]')).toHaveAttribute(
          'data-unread',
          'true',
        ),
      );
      await waitFor(() => expect(screen.getByTestId('reports-refreshing')).toHaveTextContent(/^$/));
      expect(rows()).toContain('rep-0142');
    });

    it('says that taking back failed and keeps the act, which works when it is repeated', async () => {
      vi.spyOn(apiClient, 'markReportsUnread').mockRejectedValueOnce(new ClientError('timeout'));
      render(ReportsView);
      await markFirstRead();
      await fireEvent.click(headUndo()!);

      const alert = await screen.findByRole('alert');
      expect(alert).toHaveTextContent('Try again; if it keeps taking this long');
      expect(headUndo()).toBeInTheDocument();

      await fireEvent.click(within(alert).getByRole('button'));
      await waitFor(() => expect(rows()).toContain('rep-0142'));
      expect(screen.queryByRole('alert')).toBeNull();
      expect(headUndo()).toBeNull();
    });

    it('says that a report the cleanup deleted meanwhile is not there, and drops the act', async () => {
      vi.spyOn(apiClient, 'markReportsUnread').mockResolvedValue([]);
      render(ReportsView);
      await markFirstRead();
      await fireEvent.click(headUndo()!);

      await waitFor(() =>
        expect(toast()).toHaveTextContent('None of these reports is there any more.'),
      );
      expect(headUndo()).toBeNull();
      expect(rows()).not.toContain('rep-0142');
    });

    it('takes a lost answer back when the event says the reports are unread again', async () => {
      vi.spyOn(apiClient, 'markReportsUnread').mockRejectedValueOnce(new ClientError('timeout'));
      render(ReportsView);
      await markFirstRead();
      await fireEvent.click(headUndo()!);
      await screen.findByRole('alert');

      unreadByRuntime(['rep-0142']);
      eventHandler?.('report.unread', { report_ids: ['rep-0142'] });

      await waitFor(() => expect(rows()).toContain('rep-0142'));
      expect(screen.queryByRole('alert')).toBeNull();
      expect(headUndo()).toBeNull();
    });

    it('sends one request when Undo is pressed twice, and gives the focus to the list', async () => {
      let answer: (ids: string[]) => void = () => {};
      vi.spyOn(apiClient, 'markReportsUnread').mockReturnValue(
        new Promise<string[]>((resolve) => {
          answer = resolve;
        }),
      );
      render(ReportsView);
      await markFirstRead();
      const undo = headUndo()!;
      undo.focus();
      await fireEvent.click(undo);
      await fireEvent.click(undo);
      expect(apiClient.markReportsUnread).toHaveBeenCalledTimes(1);

      answer(['rep-0142']);
      await waitFor(() =>
        expect(document.activeElement).toBe(screen.getByRole('heading', { level: 1 })),
      );
    });

    it('offers the marking made last, also where the one before it is answered later', async () => {
      let answerFirst: () => void = () => {};
      vi.spyOn(apiClient, 'markReportRead').mockReturnValueOnce(
        new Promise<{ marked_count: number }>((resolve) => {
          answerFirst = () => resolve({ marked_count: 1 });
        }),
      );
      vi.spyOn(apiClient, 'markAllReportsRead').mockImplementation(async (ids) => {
        readByRuntime(ids);
        return { marked_count: 2, report_ids: ['rep-0139', 'rep-0131'] };
      });
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-row-menu')[0]!);
      await fireEvent.click(await screen.findByRole('menuitem', { name: 'Mark read' }));
      await fireEvent.click(screen.getByRole('button', { name: 'Mark all shown read' }));
      await waitFor(() => expect(toast()).toHaveTextContent('2 reports marked read.'));

      answerFirst();
      await waitFor(() =>
        expect(document.activeElement).toBe(screen.getByRole('heading', { level: 1 })),
      );
      await fireEvent.click(headUndo()!);

      expect(apiClient.markReportsUnread).toHaveBeenCalledWith(['rep-0139', 'rep-0131']);
    });

    it('reads the list again after a read during which the report became unread elsewhere', async () => {
      let answer: () => void = () => {};
      vi.spyOn(apiClient, 'markReportRead').mockReturnValueOnce(
        new Promise<{ marked_count: number }>((resolve) => {
          answer = () => resolve({ marked_count: 1 });
        }),
      );
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-row-menu')[0]!);
      await fireEvent.click(await screen.findByRole('menuitem', { name: 'Mark read' }));
      eventHandler?.('report.unread', { report_ids: ['rep-0142'] });
      await waitFor(() => expect(apiClient.getReports).toHaveBeenCalledTimes(2));
      await waitFor(() => expect(screen.getByTestId('reports-refreshing')).toHaveTextContent(/^$/));

      answer();

      // The runtime still holds it as unread: the answer of the read does not take its row away.
      await waitFor(() => expect(apiClient.getReports).toHaveBeenCalledTimes(3));
      await waitFor(() => expect(rows()).toContain('rep-0142'));
      expect(screen.getByTestId('unread-count')).toHaveTextContent('3 unread reports');
    });

    it('keeps the row beside its open detail when it is read again from its menu, and offers the act', async () => {
      vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue(fixRelayCompletion());
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-details')[0]!);
      await waitFor(() =>
        expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports'),
      );
      unreadByRuntime(['rep-0142']);
      eventHandler?.('report.unread', { report_ids: ['rep-0142'] });
      await waitFor(() =>
        expect(screen.getByTestId('unread-count')).toHaveTextContent('3 unread reports'),
      );

      await markFirstRead();

      expect(document.querySelector('[data-report-id="rep-0142"]')).toHaveAttribute(
        'data-unread',
        'false',
      );
    });

    it('offers the act after a failed marking that was repeated', async () => {
      vi.spyOn(apiClient, 'markReportRead').mockRejectedValueOnce(new ClientError('timeout'));
      render(ReportsView);
      await screen.findByText('Ended: merged (#214)');
      await fireEvent.click(screen.getAllByTestId('report-row-menu')[0]!);
      await fireEvent.click(await screen.findByRole('menuitem', { name: 'Mark read' }));
      const alert = await screen.findByRole('alert');
      expect(headUndo()).toBeNull();

      vi.spyOn(apiClient, 'markReportRead').mockResolvedValue({ marked_count: 1 });
      await fireEvent.click(within(alert).getByRole('button'));
      await waitFor(() => expect(headUndo()).not.toBeNull());
    });

    it('names the act in German with the du form', async () => {
      currentLocale.set('de');
      messagesStore.set(loadMessages('de'));
      try {
        render(ReportsView);
        await fireEvent.click(
          await screen.findByRole('button', { name: 'Markiere alle gezeigten als gelesen' }),
        );
        await waitFor(() => expect(headUndo()).toHaveAccessibleName('Mach es rückgängig'));
        await fireEvent.click(headUndo()!);
        await waitFor(() => expect(toast()).toHaveTextContent('3 Berichte sind wieder ungelesen.'));
      } finally {
        currentLocale.set('en');
        messagesStore.set(loadMessages('en'));
      }
    });
  });

  it('re-evaluates unread state for the fixed ids when a failed mark-all is retried', async () => {
    const readA: ReportItem = {
      ...mockReports[0]!,
      id: 'rep-0142',
      read_at: '2026-10-16T11:30:00Z',
    };
    const pageWithRead: ReportsPage = {
      items: [readA, mockReports[1]!],
      unread_count: 1,
      has_older: false,
      older_count: 0,
    };
    const allUnread: ReportsPage = {
      items: [mockReports[0]!, mockReports[1]!],
      unread_count: 2,
      has_older: false,
      older_count: 0,
    };
    vi.spyOn(apiClient, 'getReports')
      .mockResolvedValueOnce(pageWithRead)
      .mockResolvedValue(allUnread);
    const first = Promise.withResolvers<{ marked_count: number }>();
    const mark = vi
      .spyOn(apiClient, 'markAllReportsRead')
      .mockReturnValueOnce(first.promise)
      .mockResolvedValue({ marked_count: 2 });
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    await fireEvent.click(screen.getByRole('button', { name: /Mark all shown read/i }));
    await waitFor(() => expect(mark).toHaveBeenCalledTimes(1));
    eventHandler?.('report.unread', { report_ids: ['rep-0142'] });
    await waitFor(() => expect(apiClient.getReports).toHaveBeenCalledTimes(2));
    first.reject(new ClientError('timeout'));
    const alert = await screen.findByRole('alert');

    await fireEvent.click(within(alert).getByRole('button', { name: 'Try again' }));
    await waitFor(() => expect(mark).toHaveBeenCalledTimes(2));
    expect(mark).toHaveBeenLastCalledWith(['rep-0142', 'rep-0139']);
    await waitFor(() => expect(screen.getByTestId('reports-undo')).toBeInTheDocument());
  });

  it('keeps the unread count true for an off-page report marked read before a failed reload', async () => {
    const initialPage: ReportsPage = {
      items: [mockReports[0]!, mockReports[1]!],
      unread_count: 2,
      has_older: false,
      older_count: 0,
    };
    const movedPage: ReportsPage = {
      items: [mockReports[1]!],
      unread_count: 2,
      has_older: true,
      older_count: 1,
    };
    vi.spyOn(apiClient, 'getReports')
      .mockResolvedValueOnce(initialPage)
      .mockResolvedValueOnce(movedPage)
      .mockRejectedValue(new ClientError('timeout'));
    const first = Promise.withResolvers<{ marked_count: number }>();
    const mark = vi.spyOn(apiClient, 'markAllReportsRead').mockReturnValueOnce(first.promise);
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');

    await fireEvent.click(screen.getByRole('button', { name: /Mark all shown read/i }));
    await waitFor(() => expect(mark).toHaveBeenCalledTimes(1));
    eventHandler?.('report.read', { report_ids: [] });
    await waitFor(() => expect(apiClient.getReports).toHaveBeenCalledTimes(2));
    expect(await screen.findByText('Ended: no change')).toBeInTheDocument();
    expect(screen.getByTestId('unread-count')).toHaveTextContent('2 unread reports');

    first.resolve({ marked_count: 2 });
    await waitFor(() =>
      expect(
        screen.getByText('The machine did not answer within the time this client allows.'),
      ).toBeInTheDocument(),
    );
    expect(screen.queryByTestId('unread-count')).toBeNull();

    eventHandler?.('report.read', { report_ids: ['rep-0142'] });
    await tick();
    expect(screen.queryByTestId('unread-count')).toBeNull();
  });
});
