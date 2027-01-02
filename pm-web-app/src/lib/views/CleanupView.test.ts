import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import CleanupView from './CleanupView.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import { adoptRouteFromLocation, runtimeStore } from '../stores/runtime';
import { get } from 'svelte/store';
import { tick } from 'svelte';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type CleanupJob, type CleanupKeptItem } from '../api/client';
import { ClientError } from '../api/errors';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { IDENTITY_MARK_EVENTS } from '../stores/refreshEvents';
import { registerLeaveGuard } from '../forms';

/**
 * @param locale the language the catalogue is loaded in
 */
function useCatalogue(locale: 'de' | 'en'): void {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
}

/** @returns the wire names of the closed `CleanupKind` of the contract */
function cleanupKinds(): string[] {
  const source = fs.readFileSync(
    path.resolve(
      __dirname,
      '../../../../pm-api/src/main/java/de/planmarshall/api/system/CleanupKind.java',
    ),
    'utf-8',
  );
  return [...source.matchAll(/^\s*[A-Z][A-Z0-9_]*\("([^"]+)"\)[,;]/gm)].map(([, wire]) => wire);
}

describe('CleanupView component', () => {
  const mockJob: CleanupJob = {
    job_id: 'cln-0007',
    due_since: 'today 03:00',
    summary: {
      plans_count: 12,
      epics_count: 2,
      logs_count: 40,
      read_reports_count: 5,
      unenrolled_projects_count: 1,
      freed_bytes: 1932735283,
      kept_for_good_count: 4,
      last_sweep_at: 'today 03:00',
      next_check_at: 'tomorrow 03:00',
    },
    projects: [
      {
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        items: [
          {
            id: 'plan-1',
            kind: 'plan',
            title: 'fix-relay',
            ended_at: 'yesterday 14:00',
            freed_bytes: 100000000,
            outcome: 'merged',
            logs_count: 6,
          },
          {
            id: 'logs-1',
            kind: 'logs',
            title: 'logs of relay-docs',
            ended_at: 'yesterday 15:00',
            freed_bytes: 73741824,
            logs_count: 14,
          },
        ],
      },
      {
        project_id: 'legacy-service',
        display_name: 'legacy-service',
        items: [
          {
            id: 'unenrolled-1',
            kind: 'unenrolled_project',
            title: 'Unenrolled project legacy-service',
            ended_at: '2026-09-01',
            freed_bytes: 1758993459,
          },
        ],
      },
    ],
    kept: [],
    residue: [],
    durations: {
      plans_days: 14,
      epics_days: 30,
      logs_days: 7,
      reports_days: 14,
      unenrolled_days: 60,
      remind_days: 3,
    },
  };

  /** The handler the view gave the event subscription. */
  let eventHandler: ((event: string, data: unknown) => void) | null = null;

  const mockKeptItems: CleanupKeptItem[] = [
    {
      item_id: 'kept-1',
      kind: 'plan',
      title: 'token-usage',
      why: 'exclude',
      kept_at: 'yesterday 18:00',
      who: 'operator',
    },
    {
      item_id: 'kept-2',
      kind: 'epic',
      title: 'v1-migration',
      why: 'ignore',
      kept_at: '2026-10-10',
      who: 'web app (Firefox on mbp)',
    },
  ];

  /** The line of the act that ran last, once its region says something. */
  function result(): Promise<HTMLElement> {
    return waitFor(() => {
      const region = screen.getByTestId('cleanup-status');
      expect(region.textContent).not.toBe('');
      return region;
    });
  }

  /** The boxes of the job's own items; those of what is kept for good stand below them. */
  function jobBoxes(): HTMLElement[] {
    const rows = [...document.querySelectorAll<HTMLElement>('[id^="cleanup-item-"]')];
    return rows.map((row) => within(row).getByRole('checkbox'));
  }

  beforeEach(() => {
    window.history.replaceState(null, '', '/system/cleanup');
    // The shell adopts what the browser's own Back and Forward name.
    window.addEventListener('popstate', adoptRouteFromLocation);
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'Firefox on mbp',
        machineName: 'mbp-oliver',
        currentRoute: 'cleanup',
        currentState: null,
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        isDraining: false,
        drainInfo: null,
        isStopped: false,
        activeStep: 1,
        unreadReportsCount: 0,
      }),
    );
    vi.restoreAllMocks();
    eventHandler = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      eventHandler = handler;
      return () => {};
    });
  });

  afterEach(() => {
    window.removeEventListener('popstate', adoptRouteFromLocation);
    vi.useRealTimers();
    useCatalogue('en');
  });

  it('sets the sentence that nothing is due as text, not as a heading (WR2-231)', async () => {
    // The answer without a job, as the client's normaliser hands it to the view.
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue({
      job_id: '',
      summary: { ...mockJob.summary, plans_count: 0, epics_count: 0, logs_count: 0 },
      projects: [],
      kept: [],
      residue: [],
      durations: null,
      next_check_at: 'tomorrow 03:00',
    });
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });

    render(CleanupView);

    const sentence = await screen.findByTestId('cleanup-none');
    expect(sentence.tagName).toBe('P');
    expect(sentence).toHaveTextContent('tomorrow 03:00');
    // The page keeps one heading for its name; the sentence adds none.
    expect(screen.getAllByRole('heading').map((h) => h.textContent?.trim())).not.toContain(
      sentence.textContent?.trim(),
    );
  });

  it('draws the error pattern when the cleanup job cannot be read', async () => {
    const job = vi.spyOn(apiClient, 'getCleanupJob').mockRejectedValue(new ClientError('timeout'));
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });

    render(CleanupView);

    const error = await screen.findByTestId('cleanup-error');
    expect(error).toHaveTextContent('The request took too long');
    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));
    await waitFor(() => expect(job).toHaveBeenCalledTimes(2));
  });

  it('puts a project’s identity mark first in the head of its card, and none where its record carries none', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue({
      ...mockJob,
      projects: mockJob.projects.map((project, index) =>
        index === 0 ? { ...project, mark: { letters: 'CL', colour: 'indigo' } } : project,
      ),
    });
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);
    await screen.findByText('Summary');

    const heads = Array.from(document.querySelectorAll<HTMLElement>('.project-name h3'));
    const mark = heads[0].querySelector('.identity-mark') as HTMLElement;
    expect(mark).toHaveAttribute('title', 'CL');
    // The name follows in the heading, so the letters are not read before it.
    expect(mark).toHaveAttribute('aria-hidden', 'true');
    expect(heads[0].firstElementChild?.contains(mark)).toBe(true);
    expect(screen.getByRole('heading', { level: 3, name: 'pm-mcp-clients' })).toBe(heads[0]);
    expect(heads[1].querySelector('.identity-mark')).toBeNull();
    expect(heads[1].childElementCount).toBe(0);
  });

  it.each([...IDENTITY_MARK_EVENTS])(
    'reads the job again when %s announces a changed mark, and keeps the checks',
    async (event) => {
      const read = vi
        .spyOn(apiClient, 'getCleanupJob')
        .mockResolvedValueOnce(mockJob)
        .mockResolvedValue({
          ...mockJob,
          projects: mockJob.projects.map((project, index) =>
            index === 0 ? { ...project, mark: { letters: 'CL', colour: 'indigo' } } : project,
          ),
        });
      vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
      render(CleanupView);
      await screen.findByText('Summary');
      expect(document.querySelector('.project-name h3 .identity-mark')).toBeNull();
      const boxes = jobBoxes();
      await fireEvent.click(boxes[0]);
      expect(boxes[0]).not.toBeChecked();

      eventHandler?.(event, { project_id: 'pm-mcp-clients' });

      await waitFor(() =>
        expect(document.querySelector('.project-name h3 .identity-mark')).toHaveAttribute(
          'title',
          'CL',
        ),
      );
      expect(read).toHaveBeenCalledTimes(2);
      expect(screen.queryByTestId('skeleton')).toBeNull();
      expect(jobBoxes()[0]).not.toBeChecked();
    },
  );

  it('shows the mark of the read asked for last when an older answer arrives after it', async () => {
    const marked = (letters: string): CleanupJob => ({
      ...mockJob,
      projects: mockJob.projects.map((project, index) =>
        index === 0 ? { ...project, mark: { letters, colour: 'indigo' } } : project,
      ),
    });
    const answers: Array<(job: CleanupJob) => void> = [];
    vi.spyOn(apiClient, 'getCleanupJob')
      .mockResolvedValueOnce(mockJob)
      .mockImplementation(
        () =>
          new Promise((resolve) => {
            answers.push(resolve);
          }),
      );
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    render(CleanupView);
    await screen.findByText('Summary');
    eventHandler?.('project.mark_changed', { project_id: 'pm-mcp-clients' });
    eventHandler?.('project.mark_changed', { project_id: 'pm-mcp-clients' });
    await waitFor(() => expect(answers).toHaveLength(2));

    answers[1](marked('C2'));
    await waitFor(() =>
      expect(document.querySelector('.project-name h3 .identity-mark')).toHaveAttribute(
        'title',
        'C2',
      ),
    );
    answers[0](marked('CL'));
    // Nothing is to change, so there is no condition to wait for: the answer's continuation runs in
    // the microtasks that follow it, and `tick` draws whatever it changed.
    for (let turn = 0; turn < 5; turn += 1) await Promise.resolve();
    await tick();

    expect(document.querySelector('.project-name h3 .identity-mark')).toHaveAttribute(
      'title',
      'C2',
    );
  });

  it('reads the marks once the first load has ended when a mark changed while it ran', async () => {
    let first: (job: CleanupJob) => void = () => {};
    const read = vi
      .spyOn(apiClient, 'getCleanupJob')
      .mockImplementationOnce(
        () =>
          new Promise((resolve) => {
            first = resolve;
          }),
      )
      .mockResolvedValue({
        ...mockJob,
        projects: mockJob.projects.map((project, index) =>
          index === 0 ? { ...project, mark: { letters: 'CL', colour: 'indigo' } } : project,
        ),
      });
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    render(CleanupView);
    await waitFor(() => expect(read).toHaveBeenCalledTimes(1));

    // The load was sent before the mark changed, and answers with the job as it was then.
    eventHandler?.('project.mark_changed', { project_id: 'pm-mcp-clients' });
    first(mockJob);

    await waitFor(() =>
      expect(document.querySelector('.project-name h3 .identity-mark')).toHaveAttribute(
        'title',
        'CL',
      ),
    );
    expect(read).toHaveBeenCalledTimes(2);
  });

  it('reads the marks after a delete that failed when a mark changed while it ran', async () => {
    const read = vi
      .spyOn(apiClient, 'getCleanupJob')
      .mockResolvedValueOnce(mockJob)
      .mockResolvedValue({
        ...mockJob,
        projects: mockJob.projects.map((project, index) =>
          index === 0 ? { ...project, mark: { letters: 'CL', colour: 'indigo' } } : project,
        ),
      });
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    let failDelete: (reason: Error) => void = () => {};
    vi.spyOn(apiClient, 'executeCleanup').mockReturnValue(
      new Promise((_, reject) => {
        failDelete = reject;
      }),
    );
    render(CleanupView);
    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());
    await fireEvent.click(screen.getByRole('button', { name: /Delete 12 plans/i }));
    await fireEvent.click(screen.getByRole('button', { name: /^Delete$/i }));

    // The delete runs: the event is remembered, and the delete then fails and starts no load.
    eventHandler?.('project.mark_changed', { project_id: 'pm-mcp-clients' });
    expect(read).toHaveBeenCalledTimes(1);
    failDelete(new ClientError('timeout'));

    await waitFor(() =>
      expect(document.querySelector('.project-name h3 .identity-mark')).toHaveAttribute(
        'title',
        'CL',
      ),
    );
    expect(read).toHaveBeenCalledTimes(2);
  });

  it('scrolls to the item a report asked for once, and not again when a mark is read', async () => {
    const scroll = vi.fn();
    const own = Object.getOwnPropertyDescriptor(Element.prototype, 'scrollIntoView');
    Element.prototype.scrollIntoView = scroll;
    try {
      vi.spyOn(apiClient, 'getCleanupJob')
        .mockResolvedValueOnce(mockJob)
        .mockResolvedValue({
          ...mockJob,
          projects: mockJob.projects.map((project, index) =>
            index === 0 ? { ...project, mark: { letters: 'CL', colour: 'indigo' } } : project,
          ),
        });
      vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
      runtimeStore.update((s) => ({ ...s, cleanupHighlightItemId: 'plan-1' }));
      render(CleanupView);
      await waitFor(() => expect(scroll).toHaveBeenCalledTimes(1));

      eventHandler?.('project.mark_changed', { project_id: 'pm-mcp-clients' });
      await waitFor(() =>
        expect(document.querySelector('.project-name h3 .identity-mark')).toHaveAttribute(
          'title',
          'CL',
        ),
      );

      expect(scroll).toHaveBeenCalledTimes(1);
    } finally {
      if (own) Object.defineProperty(Element.prototype, 'scrollIntoView', own);
      else delete (Element.prototype as { scrollIntoView?: unknown }).scrollIntoView;
    }
  });

  it('reads nothing again for an event that changes no mark', async () => {
    const read = vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    render(CleanupView);
    await screen.findByText('Summary');

    eventHandler?.('plan.phase_changed', { plan_id: 'docs-typo' });
    await Promise.resolve();

    expect(read).toHaveBeenCalledTimes(1);
  });

  it('renders cleanup job summary and project item checklists', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);

    await waitFor(() => {
      expect(screen.getByText('Summary')).toBeInTheDocument();
    });
    expect(screen.getByText('fix-relay')).toBeInTheDocument();
    expect(screen.getByText('Unenrolled project legacy-service')).toBeInTheDocument();
    expect(document.getElementById('cleanup-summary')).toHaveTextContent('12 plans');
    expect(screen.getByText(/frees 1\.8 GB/i)).toBeInTheDocument();
    // Every item is checked when the job opens.
    for (const checkbox of jobBoxes()) {
      expect(checkbox).toBeChecked();
    }
  });

  it('names a project group once in its head', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);

    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());

    const heads = Array.from(document.querySelectorAll('.project-header'));
    expect(heads).toHaveLength(2);
    for (const head of heads) {
      const title = head.querySelector('h3')?.textContent?.trim() ?? '';
      expect(title).not.toBe('');
      // split() returns one more part than occurrences: one occurrence is two parts.
      expect(head.textContent?.split(title)).toHaveLength(2);
    }
  });

  it('draws one head element with the overline, title and due line (D5)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    const { container } = render(CleanupView);
    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());

    const heads = container.querySelectorAll('.dashboard-page__head');
    expect(heads).toHaveLength(1);
    expect(container.querySelector('.cleanup-header')).toBeNull();
    expect(heads[0].querySelector('h1')).toHaveTextContent('Cleanup');
    expect(heads[0]).toHaveTextContent('System');
    expect(heads[0]).toHaveTextContent('today 03:00');

    const sheet = stylesheetOf(path.resolve(__dirname, 'CleanupView.svelte'));
    const titles = ruleOf(sheet, '.cleanup-header__titles');
    expect(titles).toContain('display: flex');
    expect(titles).toContain('flex-direction: column');
    expect(titles).toMatch(/gap:\s*var\(--space-\d\)/);
  });

  it('draws Delete plain with the mark that a question follows, and only the confirmation red (WR2-232)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);

    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());

    const act = screen.getByRole('button', { name: /^Delete / });
    expect(act.textContent?.trim()).toMatch(/…$/);
    expect(act).toHaveClass('btn--secondary');
    expect(document.querySelector('.cleanup-actions-bar .btn--primary')).toBeNull();
    expect(document.querySelector('.cleanup-actions-bar .btn--danger')).toBeNull();

    await fireEvent.click(act);
    expect(screen.getByRole('button', { name: 'Delete' })).toHaveClass('btn--danger');
  });

  it('names every kind of the job on the button and in the question, and frees what the summary frees (WR2-026)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);
    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());

    // All is checked: the act deletes what the summary counts, read reports and the project too.
    const summary = document.getElementById('cleanup-summary') as HTMLElement;
    expect(summary).toHaveTextContent(
      '12 plans · 2 epics · 40 logs · 5 read reports · 1 unenrolled project',
    );
    expect(summary).toHaveTextContent('frees 1.8 GB');
    await fireEvent.click(screen.getByRole('button', { name: /^Delete 12 plans/ }));
    const dialog = screen.getByRole('dialog');
    expect(dialog).toHaveTextContent(
      'Delete 12 plans · 2 epics · 40 logs · 5 read reports · 1 unenrolled project?',
    );
    expect(dialog).toHaveTextContent('This frees 1.8 GB.');
  });

  it('takes an unchecked plan with its logs out of the counts and the space (WR2-026)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);
    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());
    await fireEvent.click(jobBoxes()[0]);

    expect(
      screen.getByRole('button', {
        name: 'Delete 11 plans · 2 epics · 34 logs · 5 read reports · 1 unenrolled project…',
      }),
    ).toBeInTheDocument();
    // The summary stays that of the whole job; its space is what the checked items free.
    expect(document.getElementById('cleanup-summary')).toHaveTextContent('frees 1.7 GB');
  });

  it('leaves a kind with none out of the summary and says how many of a kind are listed (WR2-026)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue({
      ...mockJob,
      summary: { ...mockJob.summary, epics_count: 0, read_reports_count: 0 },
    });
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);
    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());

    const summary = document.getElementById('cleanup-summary') as HTMLElement;
    expect(summary).toHaveTextContent('12 plans · 40 logs · 1 unenrolled project');
    expect(summary).not.toHaveTextContent('0 epics');
    expect(screen.getByTestId('cleanup-partial')).toHaveTextContent('12 plans, 1 shown');
  });

  it('unchecking an item excludes it and updates freed bytes in delete button', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);

    await waitFor(() => {
      expect(screen.getByText('fix-relay')).toBeInTheDocument();
    });

    const checkboxes = jobBoxes();
    expect(checkboxes).toHaveLength(3);
    expect(checkboxes[0]).toBeChecked();

    // Uncheck first item
    await fireEvent.click(checkboxes[0]);
    expect(checkboxes[0]).not.toBeChecked();

    // Delete names what is still checked
    expect(screen.getByRole('button', { name: /Delete 11 plans/i })).toBeInTheDocument();
  });

  it('uncheck all (None) unchecks every item of the job, and Check all checks them again', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);

    await waitFor(() => {
      expect(screen.getByText('fix-relay')).toBeInTheDocument();
    });

    await fireEvent.click(screen.getByRole('button', { name: 'None' }));

    const checkboxes = jobBoxes();
    for (const checkbox of checkboxes) {
      expect(checkbox).not.toBeChecked();
    }

    await fireEvent.click(screen.getByRole('button', { name: 'Check all' }));

    for (const checkbox of jobBoxes()) {
      expect(checkbox).toBeChecked();
    }
  });

  it('disables Delete while nothing is checked and says why', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);

    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());
    await fireEvent.click(screen.getByRole('button', { name: 'None' }));

    const deleteButton = screen.getByRole('button', { name: /^Delete/ });
    expect(deleteButton).toHaveAttribute('aria-disabled', 'true');
    expect(deleteButton).toHaveAttribute('aria-describedby', expect.stringContaining('btn-reason'));
    expect(
      screen.getByText('Nothing is checked; Ignore keeps everything listed.'),
    ).toBeInTheDocument();
  });

  it('opens the confirmation naming the counts and executes cleanup with excluded ids once', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    let resolveDelete: (value: { status: string; freed_bytes: number }) => void = () => {};
    const deleteSpy = vi.spyOn(apiClient, 'executeCleanup').mockReturnValue(
      new Promise<{ status: string; freed_bytes: number }>((resolve) => {
        resolveDelete = resolve;
      }),
    );

    render(CleanupView);

    await waitFor(() => {
      expect(screen.getByText('fix-relay')).toBeInTheDocument();
    });

    // Uncheck item-1
    const checkboxes = jobBoxes();
    await fireEvent.click(checkboxes[0]);

    // Click Delete button
    const deleteBtn = screen.getByRole('button', { name: /Delete 11 plans/i });
    await fireEvent.click(deleteBtn);

    const dialog = screen.getByRole('dialog');
    expect(dialog).toBeInTheDocument();
    // The confirmation names the counts, the space and what stays.
    expect(dialog).toHaveTextContent(
      'Delete 11 plans · 2 epics · 34 logs · 5 read reports · 1 unenrolled project?',
    );
    expect(dialog).toHaveTextContent('This frees 1.7 GB. It cannot be undone.');
    expect(dialog).toHaveTextContent('Branches, pull requests, the remote');
    expect(dialog).toHaveTextContent('1 unchecked item is kept for good.');

    // Confirm deletion: a second confirm while the act runs is ignored.
    const confirmBtn = screen.getByRole('button', { name: /^Delete$/i });
    await fireEvent.click(confirmBtn);
    await fireEvent.click(confirmBtn);

    expect(deleteSpy).toHaveBeenCalledTimes(1);
    expect(deleteSpy).toHaveBeenCalledWith('cln-0007', ['plan-1']);

    resolveDelete({ status: 'deleted', freed_bytes: 1825361100 });
    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
  });

  it("shows the sentence of the act failure's code instead of the code", async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    vi.spyOn(apiClient, 'executeCleanup').mockRejectedValue(new ClientError('timeout'));

    render(CleanupView);

    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());
    await fireEvent.click(screen.getByRole('button', { name: /Delete 12 plans/i }));
    await fireEvent.click(screen.getByRole('button', { name: /^Delete$/i }));

    expect(
      await screen.findByText(
        'Try again; if it keeps taking this long, check that the runtime is running.',
      ),
    ).toBeInTheDocument();
    expect(screen.queryByText('timeout')).not.toBeInTheDocument();
  });

  it('handles remind and ignore action triggers', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    const remindSpy = vi.spyOn(apiClient, 'remindCleanup').mockResolvedValue({});
    const ignoreSpy = vi.spyOn(apiClient, 'ignoreCleanup').mockResolvedValue();

    render(CleanupView);

    await waitFor(() => {
      expect(screen.getByRole('button', { name: /Ask me again/i })).toBeInTheDocument();
    });

    const remindBtn = screen.getByRole('button', { name: /Ask me again/i });
    await fireEvent.click(remindBtn);
    expect(remindSpy).toHaveBeenCalledWith('cln-0007');
    expect(ignoreSpy).not.toHaveBeenCalled();
  });

  it.each([
    ['Remind me later', /Ask me again/i],
    ['Ignore', /^Ignore$/],
  ])(
    'clears its timers when the view is destroyed, so a late %s does not navigate',
    async (_label, name) => {
      // Arrange: a due job, and the view mounted on the cleanup route
      vi.useFakeTimers();
      vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
      vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
      vi.spyOn(apiClient, 'remindCleanup').mockResolvedValue({});
      vi.spyOn(apiClient, 'ignoreCleanup').mockResolvedValue();
      const { unmount } = render(CleanupView);
      await vi.waitFor(() =>
        expect(screen.getByRole('button', { name: /Ask me again/i })).toBeTruthy(),
      );

      // Act: the decision, then leaving the view before its 1.5 s
      await fireEvent.click(screen.getByRole('button', { name }));
      unmount();
      await vi.advanceTimersByTimeAsync(2000);

      // Assert: the operator is not pulled back to the system view
      expect(get(runtimeStore).currentRoute).toBe('cleanup');
      vi.useRealTimers();
    },
  );

  it('schedules no navigation when the view is destroyed while the decision is in flight', async () => {
    // Arrange: a due job, and a Remind request that answers after the view is gone
    vi.useFakeTimers();
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    let answerRemind!: () => void;
    vi.spyOn(apiClient, 'remindCleanup').mockImplementation(
      () =>
        new Promise<{ remind_at?: string }>((resolve) => {
          answerRemind = () => resolve({});
        }),
    );
    const { unmount } = render(CleanupView);
    await vi.waitFor(() =>
      expect(screen.getByRole('button', { name: /Ask me again/i })).toBeTruthy(),
    );

    // Act: the click, the teardown, and only then the answer
    await fireEvent.click(screen.getByRole('button', { name: /Ask me again/i }));
    unmount();
    answerRemind();
    await vi.advanceTimersByTimeAsync(2000);

    // Assert: the view that is gone schedules nothing
    expect(get(runtimeStore).currentRoute).toBe('cleanup');
    vi.useRealTimers();
  });

  it('opens an item read-only and returns with the checks kept', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);

    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());

    const before = jobBoxes();
    await fireEvent.click(before[0]);
    expect(before[0]).not.toBeChecked();

    await fireEvent.click(screen.getByRole('button', { name: /Open fix-relay read-only/i }));

    expect(screen.getByTestId('cleanup-preview')).toBeInTheDocument();
    expect(screen.getByText(/Read-only: opening an item decides nothing/i)).toBeInTheDocument();
    const preview = screen.getByTestId('cleanup-preview');
    expect(within(preview).getByTestId('key-value-list')).toBeInTheDocument();
    expect(preview.querySelector('.preview-facts')).toBeNull();
    expect(get(runtimeStore).openObject).toEqual({ kind: 'plan', id: 'plan-1' });
    // The plan opens beside the job: the list and its checks stay (WR2-255).
    const job = document.getElementById('cleanup-item-plan-1') as HTMLElement;
    expect(within(job).getByRole('checkbox')).not.toBeChecked();

    await fireEvent.click(screen.getByRole('button', { name: /Back to the job/i }));
    await waitFor(() => expect(screen.queryByTestId('cleanup-preview')).toBeNull());

    const after = jobBoxes();
    expect(after[0]).not.toBeChecked();
    expect(get(runtimeStore).cleanupUncheckedIds).toEqual({
      'plan\u0000pm-mcp-clients\u0000plan-1': true,
    });
  });

  it('highlights the item a report opened the job at', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    runtimeStore.update((s) => ({ ...s, cleanupHighlightItemId: 'plan-1' }));

    render(CleanupView);

    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());
    expect(document.getElementById('cleanup-item-plan-1')?.className).toContain(
      'item-row--highlight',
    );
  });

  it('releases every kept item after one question', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    const releaseSpy = vi
      .spyOn(apiClient, 'releaseKeptCleanup')
      .mockResolvedValue({ released_count: 2 });

    render(CleanupView);

    expect(await screen.findByText('token-usage')).toBeInTheDocument();
    expect(screen.getByText('v1-migration')).toBeInTheDocument();

    // One press asks first and gives nothing back (WR2-254).
    await fireEvent.click(screen.getByRole('button', { name: 'Let all go' }));
    expect(releaseSpy).not.toHaveBeenCalled();
    const dialog = screen.getByRole('dialog');
    expect(dialog).toHaveTextContent('Let go of all 2 kept items?');

    await fireEvent.click(within(dialog).getByRole('button', { name: 'Let all go' }));
    expect(releaseSpy).toHaveBeenCalledWith([]);
    expect(await result()).toHaveTextContent(
      '2 items are no longer kept. The next check offers those that are old enough.',
    );
  });

  it('names what a German delete removed from the catalogue, not an English items literal', async () => {
    useCatalogue('de');
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    vi.spyOn(apiClient, 'executeCleanup').mockResolvedValue({
      status: 'deleted',
      freed_bytes: 1825361100,
    });

    render(CleanupView);

    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());
    await fireEvent.click(screen.getByRole('button', { name: /^Lösche 12 Pläne/i }));
    await fireEvent.click(screen.getByRole('button', { name: 'Lösche' }));

    const notice = await result();
    expect(notice).toHaveTextContent(
      '12 Pläne · 2 Epics · 40 Protokolle · 5 gelesene Berichte · 1 nicht mehr registriertes Projekt gelöscht; 1,7 GB freigegeben.',
    );
    expect(notice).not.toHaveTextContent('items');
  });

  it('puts the focus on the page’s heading after a delete, since the act that had it is gone (WR2-265)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    vi.spyOn(apiClient, 'executeCleanup').mockResolvedValue({
      status: 'deleted',
      freed_bytes: 1825361100,
    });

    render(CleanupView);
    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());
    await fireEvent.click(screen.getByRole('button', { name: /Delete 12 plans/i }));
    await fireEvent.click(screen.getByRole('button', { name: /^Delete$/i }));
    await result();

    await waitFor(() =>
      expect(document.activeElement).toBe(screen.getByRole('heading', { level: 1 })),
    );
  });

  /** A job as the runtime sends it: instants, the kinds of the contract, and what goes with an item. */
  const wireJob: CleanupJob = {
    ...mockJob,
    due_since: '2026-09-02T12:00:00Z',
    projects: [
      {
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        items: [
          {
            id: 'plan-1',
            kind: 'plan',
            title: 'fix-relay',
            ended_at: '2026-09-12T12:00:00Z',
            freed_bytes: 100000000,
            outcome: 'merged',
            logs_count: 6,
          },
          {
            id: 'epic-1',
            kind: 'epic',
            title: 'relay-hardening',
            ended_at: '2026-09-10T12:00:00Z',
            freed_bytes: 12582912,
            outcome: 'completed',
          },
          {
            id: 'logs-1',
            kind: 'logs',
            title: 'logs of relay-docs',
            freed_bytes: 73741824,
            logs_count: 14,
            kept_until: '2026-10-24T12:00:00Z',
          },
          {
            id: 'reports-1',
            kind: 'read_reports',
            title: '3 read reports',
            freed_bytes: 0,
            read_reports_count: 3,
            kept_until: '2026-09-13T12:00:00Z',
          },
        ],
      },
      {
        project_id: 'unenrolled',
        display_name: 'unenrolled',
        items: [
          {
            id: 'legacy-portal',
            kind: 'unenrolled_project',
            title: 'legacy-portal',
            freed_bytes: 1181116000,
          },
        ],
      },
    ],
  };

  /** The answer of the runtime while no job is open. */
  const noJob: CleanupJob = {
    job_id: '',
    summary: { ...mockJob.summary, plans_count: 0, epics_count: 0, logs_count: 0 },
    projects: [],
    kept: [],
    next_check_at: '2026-10-17T12:00:00Z',
    durations: {
      plans_days: 30,
      epics_days: 30,
      logs_days: 14,
      reports_days: -1,
      unenrolled_days: 30,
      remind_days: 3,
    },
    residue: [
      { step: 'temp', count: 214, bytes: 356515840, last_sweep: '2026-10-16T12:00:00Z' },
      { step: 'locks', count: 3, bytes: 0, last_sweep: '2026-10-16T12:00:00Z' },
      { step: 'lessons', count: 0, bytes: 0 },
    ],
  };

  it('closes the job on the page after Ask me again and says when it comes back (WR2-029)', async () => {
    const job = vi
      .spyOn(apiClient, 'getCleanupJob')
      .mockResolvedValueOnce(mockJob)
      .mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    vi.spyOn(apiClient, 'remindCleanup').mockResolvedValue({ remind_at: '2026-10-19T12:00:00Z' });

    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Ask me again in 3 days' }));

    expect(await result()).toHaveTextContent(
      'Nothing was deleted. The same items come back 19 Oct.',
    );
    await waitFor(() => expect(job).toHaveBeenCalledTimes(2));
    // The job is closed: nothing of it can be decided a second time.
    await waitFor(() =>
      expect(screen.queryByRole('button', { name: /^Delete/ })).not.toBeInTheDocument(),
    );
    expect(screen.queryByRole('button', { name: /Ask me again/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Ignore' })).not.toBeInTheDocument();
    expect(document.querySelector('[id^="cleanup-item-"]')).toBeNull();
    expect(document.querySelector('.dashboard-page__head')).not.toHaveTextContent('due since');
  });

  it('closes the job on the page after Ignore and counts what is kept now (WR2-029)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValueOnce(mockJob).mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup')
      .mockResolvedValueOnce({ items: mockKeptItems })
      .mockResolvedValue({
        items: [
          ...mockKeptItems,
          {
            item_id: 'plan-1',
            kind: 'plan',
            title: 'fix-relay',
            why: 'ignore',
            kept_at: '',
            who: '',
          },
        ],
      });
    vi.spyOn(apiClient, 'ignoreCleanup').mockResolvedValue();

    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Ignore' }));

    expect(await result()).toHaveTextContent(
      'Nothing was deleted. Everything of the job is kept for good; under Kept for good you can let it go.',
    );
    await waitFor(() =>
      expect(screen.queryByRole('button', { name: /^Delete/ })).not.toBeInTheDocument(),
    );
    await waitFor(() => expect(screen.getByTestId('cleanup-kept-count')).toHaveTextContent('3'));
  });

  it('asks the leaving guard before the timer leaves for the system view', async () => {
    vi.useFakeTimers();
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    vi.spyOn(apiClient, 'ignoreCleanup').mockResolvedValue();
    const asked = vi.fn(() => Promise.resolve(false));
    const unregister = registerLeaveGuard({
      guard: { shouldAsk: () => true, canLeave: asked },
      asking: () => false,
    });
    render(CleanupView);
    await vi.waitFor(() => expect(screen.getByRole('button', { name: 'Ignore' })).toBeTruthy());

    await fireEvent.click(screen.getByRole('button', { name: 'Ignore' }));
    await vi.advanceTimersByTimeAsync(2000);

    expect(asked).toHaveBeenCalledTimes(1);
    expect(get(runtimeStore).currentRoute).toBe('cleanup');
    unregister();
    vi.useRealTimers();
  });

  it('says in a row what goes with it, marks its kind before its name, and opens only a plan or an epic (WR2-233)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(wireJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });

    render(CleanupView);
    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());

    const plan = document.getElementById('cleanup-item-plan-1') as HTMLElement;
    expect(plan).toHaveTextContent('6 logs');
    const mark = plan.querySelector('.kind-mark') as HTMLElement;
    const name = within(plan).getByText('fix-relay');
    expect(mark.compareDocumentPosition(name) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(mark.closest('label')).toBe(name.closest('label'));
    expect(
      document.getElementById('cleanup-item-legacy-portal')?.querySelector('[data-kind="project"]'),
    ).not.toBeNull();

    expect(screen.getByRole('button', { name: 'Open fix-relay read-only' })).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Open relay-hardening read-only' }),
    ).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: /^Open .* read-only$/ })).toHaveLength(2);
  });

  it('shows the next check, the durations and what is removed by itself while no job is open (WR2-234)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);

    const none = await screen.findByTestId('cleanup-none');
    expect(none).toHaveTextContent(/Nothing is due/);
    expect(none).not.toHaveTextContent('tomorrow 03:00');
    expect(none).toHaveTextContent(/The next check is 17 Oct, \d{2}:\d{2}\./);

    const durations = screen.getByRole('region', { name: 'Durations' });
    const duration = (kind: string) => within(durations).getByText(kind).closest('div');
    expect(duration('Archived plans')).toHaveTextContent('30 days');
    expect(duration('Logs of ended work')).toHaveTextContent('14 days');
    expect(duration('Read reports')).toHaveTextContent('never');
    expect(duration('Ask me again after')).toHaveTextContent('3 days');
    expect(within(durations).getByRole('link', { name: 'Change' })).toHaveAttribute(
      'href',
      '/settings?tab=retention',
    );

    const residue = screen.getByRole('region', { name: 'Removed by itself' });
    expect(residue).toHaveAttribute('id', 'cleanup-residue');
    const step = (name: string) => within(residue).getByText(name).closest('li');
    expect(step('temporary files')).toHaveTextContent('214 · 340 MB');
    expect(step('stale locks and leases, fenced generations')).toHaveTextContent(/3$/);
    expect(step('retired lesson bodies')).toHaveTextContent('not run yet');
    expect(residue).toHaveTextContent(/last sweep 16 Oct, \d{2}:\d{2}/);
  });

  it('names the project of a kept item, marks every kind the same way and opens a kept plan (WR2-235)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({
      items: [
        { ...mockKeptItems[0], project_id: 'pm-mcp-core' },
        {
          item_id: 'reports-clients',
          kind: 'read_reports',
          title: '3 read reports',
          why: 'ignore',
          kept_at: '2026-10-02T12:00:00Z',
          who: 'the web app (iPad)',
          project_id: 'pm-mcp-clients',
        },
        {
          item_id: 'old-sandbox',
          kind: 'unenrolled_project',
          title: 'old-sandbox',
          why: 'ignore',
          kept_at: '2026-10-02T12:00:00Z',
          who: 'the web app (iPad)',
        },
      ],
    });

    render(CleanupView);
    await screen.findByRole('heading', { name: 'Kept for good' });

    const kept = document.getElementById('cleanup-kept') as HTMLElement;
    expect(within(kept).getByText('pm-mcp-core › token-usage')).toBeInTheDocument();
    expect(within(kept).getByText('pm-mcp-clients › 3 read reports')).toBeInTheDocument();
    expect(within(kept).getByText('old-sandbox')).toBeInTheDocument();
    // No row writes its kind as a word beside the name.
    expect(kept).not.toHaveTextContent('Read reports');
    expect(kept.querySelector('[data-kind="project"]')).not.toBeNull();
    expect(kept).toHaveTextContent('ignored 2 Oct · the web app (iPad)');

    // Nothing is selected: only the act over all is offered.
    expect(screen.queryByRole('button', { name: /selected/ })).not.toBeInTheDocument();
    await fireEvent.click(within(kept).getAllByRole('checkbox')[0]);
    expect(screen.getByRole('button', { name: 'Let go of 1 selected' })).toBeInTheDocument();

    await fireEvent.click(screen.getByRole('button', { name: 'Open token-usage read-only' }));
    const preview = screen.getByTestId('cleanup-preview');
    expect(preview).toHaveTextContent('token-usage');
    expect(preview).toHaveTextContent('left out of a delete');
    expect(screen.queryByRole('button', { name: 'Open old-sandbox read-only' })).toBeNull();
  });

  it('sends the kept list as it is left when the selected items are let go', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    const put = vi.spyOn(apiClient, 'releaseKeptCleanup').mockResolvedValue({ released_count: 1 });

    render(CleanupView);
    await screen.findByRole('heading', { name: 'Kept for good' });
    const kept = document.getElementById('cleanup-kept') as HTMLElement;
    await fireEvent.click(within(kept).getAllByRole('checkbox')[0]);
    await fireEvent.click(screen.getByRole('button', { name: 'Let go of 1 selected' }));

    // `PUT …/kept` takes the list the operator leaves: what is no longer in it is let go.
    expect(put).toHaveBeenCalledWith(['kept-2']);
    expect(await result()).toHaveTextContent(
      '1 item is no longer kept. The next check offers it if it is old enough.',
    );
  });

  it('opens a plan beside the list with what deleting it removes, and keeps the acts with the job (WR2-255)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(wireJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });

    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Open fix-relay read-only' }));

    const preview = screen.getByTestId('cleanup-preview');
    expect(preview.tagName).toBe('ASIDE');
    expect(preview).toHaveTextContent('merged');
    expect(preview).toHaveTextContent('6 logs');
    expect(preview).toHaveTextContent(
      'Deleting removes the archive entry of the plan with everything below it',
    );
    // The list stays, and the acts of the job stand in its column, not in the opened plan's.
    const job = document.querySelector('.cleanup-job__list') as HTMLElement;
    expect(within(job).getAllByRole('checkbox')).toHaveLength(5);
    expect(within(job).getByRole('button', { name: /^Delete/ })).toBeInTheDocument();
    expect(within(preview).queryByRole('button', { name: /^Delete/ })).toBeNull();

    const sheet = stylesheetOf(path.resolve(__dirname, 'CleanupView.svelte'));
    expect(ruleOf(sheet, '.cleanup-job--open')).toMatch(/grid-template-columns:[^;]*minmax/);
    expect(ruleOf(sheet, '.preview-head')).toContain('align-items: baseline');
  });

  it('keeps the colours of a row without a check (WR2-256)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);
    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());
    await fireEvent.click(jobBoxes()[0]);

    const row = document.getElementById('cleanup-item-plan-1') as HTMLElement;
    expect(row.className).not.toContain('excluded');
    const sheet = stylesheetOf(path.resolve(__dirname, 'CleanupView.svelte'));
    expect(sheet).not.toMatch(/opacity\s*:/);
    expect(sheet).not.toContain('.item-row--excluded');
  });

  it('writes a German job in German: instants, outcomes, rows, groups and sizes (WR2-230)', async () => {
    useCatalogue('de');
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(wireJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });

    render(CleanupView);
    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());

    const head = document.querySelector('.dashboard-page__head') as HTMLElement;
    expect(head).toHaveTextContent(/fällig seit 2\. Sep[^,]*, \d{2}:\d{2}/);
    expect(head).not.toHaveTextContent('2026-09-02T');

    const plan = document.getElementById('cleanup-item-plan-1') as HTMLElement;
    expect(plan).toHaveTextContent('zusammengeführt');
    expect(plan).toHaveTextContent(/beendet 12\. Sep/);
    expect(plan).toHaveTextContent('6 Protokolle');
    expect(plan).toHaveTextContent('95 MB');
    expect(document.getElementById('cleanup-item-epic-1')).toHaveTextContent('abgeschlossen');
    expect(document.getElementById('cleanup-item-logs-1')).toHaveTextContent(
      /Plan bleibt bis 24\. Okt/,
    );
    const reports = document.getElementById('cleanup-item-reports-1') as HTMLElement;
    expect(reports).toHaveTextContent('3 gelesene Berichte');
    expect(reports).toHaveTextContent(/gelesen vor 13\. Sep/);
    expect(reports).not.toHaveTextContent('read reports');
    expect(
      screen.getByRole('heading', { name: 'Nicht mehr registrierte Projekte' }),
    ).toBeInTheDocument();
    expect(document.getElementById('cleanup-item-legacy-portal')).toHaveTextContent('1,1 GB');
    expect(document.getElementById('cleanup-summary')).toHaveTextContent('gibt 1,8 GB frei');
    expect(
      screen.getByRole('button', { name: /1 nicht mehr registriertes Projekt…$/ }),
    ).toBeInTheDocument();
    expect(document.body).not.toHaveTextContent('ausgetragen');
  });

  it('names the reminder of the durations in force on the act, not a number of its own', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue({
      ...mockJob,
      durations: { ...(mockJob.durations as NonNullable<CleanupJob['durations']>), remind_days: 5 },
    });
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });

    render(CleanupView);

    expect(
      await screen.findByRole('button', { name: 'Ask me again in 5 days' }),
    ).toBeInTheDocument();
  });

  it('closes a job another client decided and says what was decided, naming nobody (WC-149)', async () => {
    vi.useFakeTimers();
    const read = vi
      .spyOn(apiClient, 'getCleanupJob')
      .mockResolvedValueOnce(mockJob)
      .mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    render(CleanupView);
    await vi.waitFor(() => expect(screen.getByRole('button', { name: 'Ignore' })).toBeTruthy());
    await fireEvent.click(screen.getByRole('button', { name: /^Delete 12 plans/ }));
    expect(screen.getByRole('dialog')).toBeInTheDocument();

    // A decision on another job changes nothing here.
    eventHandler?.('cleanup.decided', { job_id: 'cln-0001', decision: 'ignore' });
    await vi.advanceTimersByTimeAsync(0);
    expect(screen.getByTestId('cleanup-status')).toHaveTextContent(/^$/);

    eventHandler?.('cleanup.decided', { job_id: 'cln-0007', decision: 'delete' });
    await vi.waitFor(() =>
      expect(screen.getByTestId('cleanup-status')).toHaveTextContent(
        'This cleanup was decided elsewhere: deleted.',
      ),
    );
    await vi.waitFor(() => expect(read).toHaveBeenCalledTimes(2));
    await vi.waitFor(() => expect(screen.queryByRole('button', { name: 'Ignore' })).toBeNull());
    expect(screen.queryByRole('dialog')).toBeNull();
    expect(document.querySelector('[id^="cleanup-item-"]')).toBeNull();
    // Nobody decided here: the page does not leave by itself.
    await vi.advanceTimersByTimeAsync(2000);
    expect(get(runtimeStore).currentRoute).toBe('cleanup');
    vi.useRealTimers();
  });

  it('does not call its own decision one taken elsewhere when its event arrives', async () => {
    let endReload: (job: CleanupJob) => void = () => {};
    vi.spyOn(apiClient, 'getCleanupJob')
      .mockResolvedValueOnce(mockJob)
      // The read after the decision stays open, so the event meets a page that still holds the job.
      .mockImplementationOnce(
        () =>
          new Promise<CleanupJob>((resolve) => {
            endReload = resolve;
          }),
      )
      .mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    vi.spyOn(apiClient, 'ignoreCleanup').mockResolvedValue(undefined);

    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Ignore' }));
    expect(await screen.findByText(/kept for good/)).toBeInTheDocument();

    // The event of the page's own decision arrives after the answer.
    eventHandler?.('cleanup.decided', { job_id: 'cln-0007', decision: 'ignore' });
    await tick();
    expect(screen.getByText(/kept for good/)).toBeInTheDocument();
    expect(screen.queryByText(/elsewhere/)).toBeNull();

    endReload(noJob);
    await waitFor(() => expect(screen.getByTestId('cleanup-none')).toBeInTheDocument());
    expect(screen.getByText(/kept for good/)).toBeInTheDocument();
    expect(screen.queryByText(/elsewhere/)).toBeNull();
  });

  it('reads the job again and says the refusal when its own decision came after one taken elsewhere', async () => {
    const read = vi
      .spyOn(apiClient, 'getCleanupJob')
      .mockResolvedValueOnce(mockJob)
      .mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    vi.spyOn(apiClient, 'ignoreCleanup').mockImplementation(async () => {
      // Another client decided while this page's request was on its way: the runtime refuses it.
      eventHandler?.('cleanup.decided', { job_id: 'cln-0007', decision: 'delete' });
      throw Object.assign(new Error('cleanup_job_closed'), { status: 409 });
    });

    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Ignore' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Failed to ignore cleanup');
    await waitFor(() => expect(read).toHaveBeenCalledTimes(2));
    await waitFor(() => expect(screen.queryByRole('button', { name: 'Ignore' })).toBeNull());
    expect(screen.queryByRole('button', { name: /^Delete 12 plans/ })).toBeNull();
    expect(screen.getByRole('alert')).toHaveTextContent('Failed to ignore cleanup');
  });

  it('does not call a decision of its own elsewhere when its answer was lost and its event arrives', async () => {
    const read = vi
      .spyOn(apiClient, 'getCleanupJob')
      .mockResolvedValueOnce(mockJob)
      .mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    // The runtime took the decision, and the answer never arrived.
    vi.spyOn(apiClient, 'ignoreCleanup').mockRejectedValue(new ClientError('timeout'));

    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Ignore' }));
    await screen.findByRole('alert');
    expect(read).toHaveBeenCalledTimes(1);

    eventHandler?.('cleanup.decided', { job_id: 'cln-0007', decision: 'ignore' });

    await waitFor(() => expect(screen.queryByRole('button', { name: 'Ignore' })).toBeNull());
    expect(read).toHaveBeenCalledTimes(2);
    expect(screen.queryByText(/elsewhere/)).toBeNull();
    // The failure is of a decision that was taken after all.
    expect(screen.queryByRole('alert')).toBeNull();
  });

  it('reads once more when a cleanup ends while the page is reading', async () => {
    let endRead: (job: CleanupJob) => void = () => {};
    const read = vi
      .spyOn(apiClient, 'getCleanupJob')
      .mockResolvedValueOnce(mockJob)
      .mockImplementationOnce(
        () =>
          new Promise<CleanupJob>((resolve) => {
            endRead = resolve;
          }),
      )
      .mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    render(CleanupView);
    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());

    // A delete elsewhere: the decision starts a read, and the delete ends while that read runs.
    eventHandler?.('cleanup.decided', { job_id: 'cln-0007', decision: 'delete' });
    await waitFor(() => expect(read).toHaveBeenCalledTimes(2));
    eventHandler?.('cleanup.done', { job_id: 'cln-0007', deleted: 3, failed: 0, kept: 0 });
    // The read under way answers with the state from before the end of the delete.
    endRead(mockJob);

    await waitFor(() => expect(read).toHaveBeenCalledTimes(3));
    await waitFor(() => expect(screen.queryByText('fix-relay')).toBeNull());
  });

  it('reads the job and the kept list again when a cleanup is done', async () => {
    const job = vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    const kept = vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    render(CleanupView);
    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());

    job.mockResolvedValue(noJob);
    eventHandler?.('cleanup.done', { job_id: 'cln-0007', deleted: 3, failed: 0, kept: 2 });

    await waitFor(() => expect(job).toHaveBeenCalledTimes(2));
    expect(kept).toHaveBeenCalledTimes(2);
    await waitFor(() => expect(screen.queryByText('fix-relay')).toBeNull());
  });

  it('says a reminder without a day in a sentence of its own, with no gap', async () => {
    vi.spyOn(apiClient, 'getCleanupJob')
      .mockResolvedValueOnce({ ...mockJob, durations: null })
      .mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });
    vi.spyOn(apiClient, 'remindCleanup').mockResolvedValue({});

    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Ask me again later' }));

    const notice = await result();
    expect(notice).toHaveTextContent('Nothing was deleted. The same items come back later.');
    expect(notice.textContent).not.toMatch(/\s\./);
  });

  it('sends one request when Let go is pressed twice', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    const put = vi
      .spyOn(apiClient, 'releaseKeptCleanup')
      .mockReturnValue(new Promise<{ released_count: number }>(() => {}));

    render(CleanupView);
    await screen.findByRole('heading', { name: 'Kept for good' });
    const kept = document.getElementById('cleanup-kept') as HTMLElement;
    await fireEvent.click(within(kept).getAllByRole('checkbox')[0]);
    const act = screen.getByRole('button', { name: 'Let go of 1 selected' });
    await fireEvent.click(act);
    await fireEvent.click(act);
    await waitFor(() => expect(put).toHaveBeenCalled());
    await fireEvent.click(act);

    expect(put).toHaveBeenCalledTimes(1);
  });

  it('keeps what another client kept meanwhile when the selected items are let go', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    const list = vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    const put = vi.spyOn(apiClient, 'releaseKeptCleanup').mockResolvedValue({ released_count: 1 });

    render(CleanupView);
    await screen.findByRole('heading', { name: 'Kept for good' });
    const kept = document.getElementById('cleanup-kept') as HTMLElement;
    await fireEvent.click(within(kept).getAllByRole('checkbox')[0]);
    // Another client keeps one more item before the press.
    list.mockResolvedValue({
      items: [
        ...mockKeptItems,
        {
          item_id: 'kept-3',
          kind: 'plan',
          title: 'docs-typo',
          why: 'ignore',
          kept_at: '',
          who: '',
        },
      ],
    });
    await fireEvent.click(screen.getByRole('button', { name: 'Let go of 1 selected' }));

    await waitFor(() => expect(put).toHaveBeenCalledWith(['kept-2', 'kept-3']));
  });

  /** A job whose summary counts exactly the rows it lists. */
  const wholeJob: CleanupJob = {
    ...mockJob,
    summary: {
      ...mockJob.summary,
      plans_count: 1,
      epics_count: 0,
      logs_count: 20,
      read_reports_count: 0,
      unenrolled_projects_count: 1,
    },
  };

  it.each([
    ['a plan', { plans_count: 2 }],
    ['an epic', { epics_count: 1 }],
    ['logs', { logs_count: 21 }],
    ['read reports', { read_reports_count: 5 }],
    ['an unenrolled project', { unenrolled_projects_count: 2 }],
  ])('counts nothing after Ignore where %s of the job is not listed', async (_which, more) => {
    vi.spyOn(apiClient, 'getCleanupJob')
      .mockResolvedValueOnce({ ...wholeJob, summary: { ...wholeJob.summary, ...more } })
      .mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    vi.spyOn(apiClient, 'ignoreCleanup').mockResolvedValue();

    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Ignore' }));

    expect(await result()).toHaveTextContent('Everything of the job is kept for good');
  });

  it('writes an outcome in the words of the catalogue, also one added later, and any other as sent', async () => {
    const texts = loadMessages('en');
    const withBranch = (key: string, branch: string): string =>
      texts[key].replace(' other {', ` ${branch} other {`);
    messagesStore.set({
      ...texts,
      'overview.ended.outcome': withBranch(
        'overview.ended.outcome',
        'superseded {replaced by another plan}',
      ),
      'overview.ended.epic_end': withBranch(
        'overview.ended.epic_end',
        'dissolved {split into plans}',
      ),
    });
    const ended = (id: string, kind: string, outcome: string) => ({
      id,
      kind,
      title: id,
      freed_bytes: 1,
      outcome,
    });
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue({
      ...mockJob,
      projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          items: [
            ended('p-new', 'plan', 'superseded'),
            ended('e-new', 'epic', 'dissolved'),
            ended('p-raw', 'plan', 'merged (#214)'),
            ended('p-other', 'plan', 'other'),
          ],
        },
      ],
    });
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });

    render(CleanupView);
    await screen.findByText('p-new');

    const outcomeOf = (id: string) =>
      document.querySelector(`#cleanup-item-${id} .check-field__description`)?.textContent;
    expect(outcomeOf('p-new')).toBe('replaced by another plan');
    expect(outcomeOf('e-new')).toBe('split into plans');
    expect(outcomeOf('p-raw')).toBe('merged (#214)');
    expect(outcomeOf('p-other')).toBe('other');
  });

  it('knows every kind of the contract, and writes only a kind of a later runtime as a word', async () => {
    const kinds = cleanupKinds();
    expect(kinds).toContain('plan');
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue({
      ...mockJob,
      projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          items: [...kinds, 'later_kind'].map((kind) => ({
            id: kind,
            kind,
            title: `the ${kind}`,
            freed_bytes: 1,
          })),
        },
      ],
    });
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });

    render(CleanupView);
    await screen.findByText('the later_kind');

    const written = [...kinds, 'later_kind'].filter((kind) =>
      document.querySelector(`#cleanup-item-${kind} .check-field__description`),
    );
    expect(written).toEqual(['later_kind']);
  });

  it('shows the facts of the item that is open in the job, not those of a kept item opened before', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(wireJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);
    await screen.findByRole('heading', { name: 'Kept for good' });
    await fireEvent.click(screen.getByRole('button', { name: 'Open token-usage read-only' }));
    expect(screen.getByTestId('cleanup-preview')).toHaveTextContent('left out of a delete');

    await fireEvent.click(screen.getByRole('button', { name: 'Open fix-relay read-only' }));

    const preview = screen.getByTestId('cleanup-preview');
    expect(preview).toHaveTextContent('6 logs');
    expect(preview).not.toHaveTextContent('left out of a delete');
    // One column is open at a time: the kept item's is replaced.
    expect(screen.getAllByTestId('cleanup-preview')).toHaveLength(1);
  });

  it('lets go of the items selected at the press, whatever is selected while the list is read', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    const list = vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    const put = vi.spyOn(apiClient, 'releaseKeptCleanup').mockResolvedValue({ released_count: 1 });

    render(CleanupView);
    await screen.findByRole('heading', { name: 'Kept for good' });
    const boxOf = (title: string) =>
      screen.getByRole('checkbox', { name: (name) => name.includes(title) });
    await fireEvent.click(boxOf('token-usage'));
    let endRead: (kept: { items: CleanupKeptItem[] }) => void = () => {};
    list.mockImplementationOnce(
      () =>
        new Promise((resolve) => {
          endRead = resolve;
        }),
    );
    list.mockResolvedValue({ items: mockKeptItems.slice(1) });
    await fireEvent.click(screen.getByRole('button', { name: 'Let go of 1 selected' }));
    await fireEvent.click(boxOf('token-usage'));
    await fireEvent.click(boxOf('v1-migration'));
    endRead({ items: mockKeptItems });

    await waitFor(() => expect(put).toHaveBeenCalledWith(['kept-2']));
    // What was selected meanwhile is still selected: it was not let go.
    await waitFor(() => expect(screen.queryByText('token-usage')).toBeNull());
    expect(boxOf('v1-migration')).toBeChecked();
  });

  it('counts what Ignore keeps only where the page lists the whole job', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValueOnce(wholeJob).mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    vi.spyOn(apiClient, 'ignoreCleanup').mockResolvedValue();

    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Ignore' }));

    expect(await result()).toHaveTextContent('3 items are kept for good');
  });

  it('asks before all kept items go in German with the word of letting go', async () => {
    useCatalogue('de');
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);
    await screen.findByRole('heading', { name: 'Dauerhaft behalten' });
    await fireEvent.click(screen.getByRole('button', { name: 'Lass alle los' }));

    const dialog = screen.getByRole('dialog');
    expect(dialog).toHaveTextContent('Alle 2 behaltenen Einträge loslassen?');
    expect(dialog).not.toHaveTextContent('freigeben');
  });

  it('offers the way back to the system view, which the delete flow came from', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);
    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());

    const back = screen.getByRole('link', { name: 'System' });
    expect(back).toHaveAttribute('href', '/system');
  });

  it('does not render an in-page back button in the empty state (D3)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(null as unknown as CleanupJob);
    render(CleanupView);

    await waitFor(() => {
      expect(screen.getByTestId('cleanup-none')).toHaveTextContent(/Nothing is due/i);
    });

    expect(screen.queryByRole('button', { name: /Back to System/i })).not.toBeInTheDocument();
  });

  /** Two reads that never fail: the job, and what is kept for good. */
  function serve(job: CleanupJob = mockJob, items: CleanupKeptItem[] = mockKeptItems): void {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(job);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items });
  }

  it.each([
    ['of the job', 'fix-relay'],
    ['kept for good', 'token-usage'],
  ])(
    'moves the focus into an opened item %s and back to its row (WC-024)',
    async (_where, name) => {
      serve();
      render(CleanupView);
      const open = await screen.findByRole('button', { name: `Open ${name} read-only` });
      open.focus();
      await fireEvent.click(open);

      await waitFor(() =>
        expect(document.activeElement).toBe(screen.getByRole('heading', { name })),
      );

      const back = screen.getByRole('button', { name: 'Back to the job' });
      back.focus();
      await fireEvent.click(back);

      await waitFor(() => expect(screen.queryByTestId('cleanup-preview')).toBeNull());
      await waitFor(() =>
        expect(document.activeElement).toBe(
          screen.getByRole('button', { name: `Open ${name} read-only` }),
        ),
      );
    },
  );

  it('keeps the focus on the page when a decision takes the pressed act away (WC-024)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValueOnce(mockJob).mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    vi.spyOn(apiClient, 'ignoreCleanup').mockResolvedValue();
    render(CleanupView);
    const ignore = await screen.findByRole('button', { name: 'Ignore' });
    ignore.focus();
    await fireEvent.click(ignore);

    await waitFor(() =>
      expect(document.activeElement).toBe(screen.getByRole('heading', { level: 1 })),
    );
  });

  it('writes the opened item into the address, and the history’s Back closes it (WC-025)', async () => {
    serve();
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('checkbox', { name: /fix-relay/ }));
    await fireEvent.click(screen.getByRole('button', { name: 'Open fix-relay read-only' }));
    expect(window.location.search).toBe('?open=plan:plan-1');

    window.history.back();
    await waitFor(() => expect(screen.queryByTestId('cleanup-preview')).toBeNull());
    expect(window.location.pathname + window.location.search).toBe('/system/cleanup');
    expect(screen.getByRole('checkbox', { name: /fix-relay/ })).not.toBeChecked();
  });

  it('shows the item a loaded address names, and closes it without leaving the page (WC-025)', async () => {
    serve();
    window.history.replaceState(null, '', '/system/cleanup?open=plan:plan-1');
    adoptRouteFromLocation();
    render(CleanupView);

    expect(await screen.findByTestId('cleanup-preview')).toHaveTextContent('fix-relay');
    const back = vi.spyOn(window.history, 'back');
    await fireEvent.click(screen.getByRole('button', { name: 'Back to the job' }));

    await waitFor(() => expect(screen.queryByTestId('cleanup-preview')).toBeNull());
    expect(back).not.toHaveBeenCalled();
    expect(window.location.pathname + window.location.search).toBe('/system/cleanup');
  });

  it('takes an item neither list holds out of the address, but not while a list could not be read (WC-025)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    const kept = vi
      .spyOn(apiClient, 'getKeptCleanup')
      .mockRejectedValueOnce(new ClientError('timeout'));
    kept.mockResolvedValue({ items: mockKeptItems });
    window.history.replaceState(null, '', '/system/cleanup?open=plan:gone');
    adoptRouteFromLocation();
    render(CleanupView);
    await screen.findByText('fix-relay');
    expect(window.location.search).toBe('?open=plan:gone');

    await fireEvent.click(screen.getByRole('button', { name: /Try again/ }));

    await waitFor(() => expect(window.location.search).toBe(''));
    expect(get(runtimeStore).openObject).toBeNull();
  });

  it('takes an item neither list holds out of the address the browser goes forward to', async () => {
    serve();
    render(CleanupView);
    await screen.findByText('fix-relay');

    window.history.pushState(null, '', '/system/cleanup?open=plan:gone');
    window.dispatchEvent(new PopStateEvent('popstate'));

    await waitFor(() => expect(window.location.search).toBe(''));
    expect(get(runtimeStore).openObject).toBeNull();
  });

  it('scrolls to the kept items an address names once they are there, also after a failed read', async () => {
    const own = Object.getOwnPropertyDescriptor(Element.prototype, 'scrollIntoView');
    const scrolledTo: string[] = [];
    Element.prototype.scrollIntoView = function (this: Element) {
      scrolledTo.push(this.id);
    };
    try {
      serve();
      vi.mocked(apiClient.getCleanupJob).mockRejectedValueOnce(new ClientError('timeout'));
      window.history.replaceState(null, '', '/system/cleanup#cleanup-kept');
      render(CleanupView);
      const failure = await screen.findByTestId('cleanup-error');
      expect(scrolledTo).toEqual([]);

      await fireEvent.click(within(failure).getByRole('button'));
      await waitFor(() => expect(scrolledTo).toEqual(['cleanup-kept']));

      const reads = vi.mocked(apiClient.getCleanupJob).mock.calls.length;
      eventHandler?.('reset', {});
      await waitFor(() => expect(apiClient.getCleanupJob).toHaveBeenCalledTimes(reads + 1));
      await screen.findByText('fix-relay');
      expect(scrolledTo).toEqual(['cleanup-kept']);
    } finally {
      if (own) Object.defineProperty(Element.prototype, 'scrollIntoView', own);
      else delete (Element.prototype as { scrollIntoView?: unknown }).scrollIntoView;
    }
  });

  it('moves the history back once when Back to the job is pressed twice (WC-025)', async () => {
    serve();
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Open fix-relay read-only' }));
    const back = vi.spyOn(window.history, 'back').mockImplementation(() => {});

    const close = screen.getByRole('button', { name: 'Back to the job' });
    await fireEvent.click(close);
    await fireEvent.click(close);

    expect(back).toHaveBeenCalledTimes(1);
  });

  it('closes the opened item with the job, also where it is kept for good now (WC-025)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValueOnce(mockJob).mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup')
      .mockResolvedValueOnce({ items: [] })
      .mockResolvedValue({
        items: [{ ...mockKeptItems[0]!, item_id: 'plan-1', title: 'fix-relay' }],
      });
    vi.spyOn(apiClient, 'ignoreCleanup').mockResolvedValue();
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Open fix-relay read-only' }));

    await fireEvent.click(screen.getByRole('button', { name: 'Ignore' }));

    await screen.findByTestId('cleanup-none');
    expect(screen.getByRole('region', { name: 'Kept for good' })).toHaveTextContent('fix-relay');
    expect(screen.queryByTestId('cleanup-preview')).toBeNull();
    expect(window.location.search).toBe('');
  });

  it('lists what is kept for good below the job, with no tab (WC-148)', async () => {
    serve();
    render(CleanupView);
    await screen.findByText('fix-relay');

    const kept = screen.getByRole('region', { name: 'Kept for good' });
    expect(within(kept).getByText('token-usage')).toBeInTheDocument();
    expect(screen.getByTestId('cleanup-kept-count')).toHaveTextContent('2');
    expect(screen.queryByRole('tab')).toBeNull();
    const details = screen.getByRole('heading', { name: 'Details' });
    expect(details.compareDocumentPosition(kept)).toBe(Node.DOCUMENT_POSITION_FOLLOWING);
  });

  it('shows a job that opens while nothing was due (WC-149)', async () => {
    const read = vi
      .spyOn(apiClient, 'getCleanupJob')
      .mockResolvedValueOnce(noJob)
      .mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });
    render(CleanupView);
    await screen.findByTestId('cleanup-none');

    eventHandler?.('cleanup.job_opened', { job_id: 'cln-0007' });

    expect(await screen.findByText('fix-relay')).toBeInTheDocument();
    // The job that is shown is not read again for its own opening.
    eventHandler?.('cleanup.job_opened', { job_id: 'cln-0007' });
    await tick();
    expect(read).toHaveBeenCalledTimes(2);
  });

  it('says how far a delete is until it is done (WC-149)', async () => {
    serve();
    render(CleanupView);
    await screen.findByText('fix-relay');
    const progress = screen.getByTestId('cleanup-progress');
    expect(progress).toHaveAttribute('role', 'status');
    expect(progress).toHaveTextContent(/^$/);

    eventHandler?.('cleanup.progress', { job_id: 'cln-0007', done: 18, failed: 0, total: 20 });
    await waitFor(() => expect(progress).toHaveTextContent('Deleting … 18 of 20'));

    eventHandler?.('cleanup.done', { job_id: 'cln-0007', deleted: 20, failed: 0, kept: 0 });
    await waitFor(() => expect(progress).toHaveTextContent(/^$/));
  });

  it('drops the line of a delete whose end the lost stream did not bring, and reads again', async () => {
    serve();
    render(CleanupView);
    await screen.findByText('fix-relay');
    const reads = vi.mocked(apiClient.getCleanupJob).mock.calls.length;
    const progress = screen.getByTestId('cleanup-progress');
    eventHandler?.('cleanup.progress', { job_id: 'cln-0007', done: 18, failed: 0, total: 20 });
    await waitFor(() => expect(progress).toHaveTextContent('Deleting … 18 of 20'));

    eventHandler?.('reset', {});

    await waitFor(() => expect(progress).toHaveTextContent(/^$/));
    expect(apiClient.getCleanupJob).toHaveBeenCalledTimes(reads + 1);
  });

  it('says that the kept list could not be read instead of calling it empty (WC-151)', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    const list = vi
      .spyOn(apiClient, 'getKeptCleanup')
      .mockRejectedValueOnce(new ClientError('timeout'))
      .mockResolvedValueOnce({ items: mockKeptItems })
      .mockRejectedValue(new ClientError('timeout'));
    render(CleanupView);
    await screen.findByText('fix-relay');

    const kept = screen.getByRole('region', { name: 'Kept for good' });
    expect(within(kept).queryByText('Nothing is kept for good.')).toBeNull();
    expect(screen.queryByTestId('cleanup-kept-count')).toBeNull();
    await fireEvent.click(within(kept).getByRole('button', { name: /Try again/ }));

    expect(await screen.findByText('token-usage')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Try again/ })).toBeNull();

    // A later read that fails keeps the rows that were shown.
    eventHandler?.('cleanup.done', { job_id: 'cln-0001' });
    await waitFor(() => expect(list).toHaveBeenCalledTimes(3));
    expect(await screen.findByRole('button', { name: /Try again/ })).toBeInTheDocument();
    expect(screen.getByText('token-usage')).toBeInTheDocument();
  });

  it('shows one line, that of the act that ran last (WC-152)', async () => {
    serve();
    vi.spyOn(apiClient, 'releaseKeptCleanup').mockResolvedValue({ released_count: 2 });
    vi.spyOn(apiClient, 'ignoreCleanup').mockRejectedValue(new ClientError('timeout'));
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Let all go' }));
    await fireEvent.click(
      within(screen.getByRole('dialog')).getByRole('button', { name: 'Let all go' }),
    );
    expect(await result()).toHaveTextContent('2 items are no longer kept');

    await fireEvent.click(await screen.findByRole('button', { name: 'Ignore' }));

    expect(await screen.findByRole('alert')).toBeInTheDocument();
    expect(screen.getByTestId('cleanup-status')).toHaveTextContent(/^$/);
  });

  it('offers no other act of the job while a decision is on its way (WC-152)', async () => {
    serve();
    vi.spyOn(apiClient, 'remindCleanup').mockReturnValue(new Promise(() => {}));
    const remove = vi.spyOn(apiClient, 'executeCleanup');
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: /Ask me again/ }));

    const acts = [/^Delete 12 plans/, /Ask me again/, 'Ignore'];
    for (const name of acts) expect(screen.getByRole('button', { name })).toBeDisabled();
    await fireEvent.click(screen.getByRole('button', { name: acts[0] }));
    expect(screen.queryByRole('dialog')).toBeNull();
    expect(remove).not.toHaveBeenCalled();
  });

  it('writes the result into a region that was there before (WC-204)', async () => {
    serve();
    vi.spyOn(apiClient, 'releaseKeptCleanup').mockResolvedValue({ released_count: 1 });
    render(CleanupView);
    await screen.findByText('token-usage');
    const region = screen.getByTestId('cleanup-status');
    expect(region).toHaveAttribute('role', 'status');
    expect(region).toHaveTextContent(/^$/);

    await fireEvent.click(screen.getByRole('checkbox', { name: /token-usage/ }));
    await fireEvent.click(screen.getByRole('button', { name: 'Let go of 1 selected' }));

    expect(await result()).toBe(region);
  });

  /** Shows the job, then starts two reads of it: the older one stays open until it is ended. */
  async function twoReads(
    newer: () => Promise<CleanupJob>,
  ): Promise<(job: CleanupJob | Error) => void> {
    let endOlder: (job: CleanupJob | Error) => void = () => {};
    const read = vi
      .spyOn(apiClient, 'getCleanupJob')
      .mockResolvedValueOnce(mockJob)
      .mockReturnValueOnce(
        new Promise<CleanupJob>((resolve, reject) => {
          endOlder = (job) => (job instanceof Error ? reject(job) : resolve(job));
        }),
      )
      .mockImplementation(newer);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });
    render(CleanupView);
    await screen.findByText('fix-relay');
    eventHandler?.('cleanup.decided', { job_id: 'cln-0007', decision: 'delete' });
    eventHandler?.('cleanup.decided', { job_id: 'cln-0007', decision: 'delete' });
    expect(read).toHaveBeenCalledTimes(3);
    return endOlder;
  }

  /** Lets every promise that is settled by now run its followers, and the page draw them. */
  async function settled(): Promise<void> {
    for (let i = 0; i < 20; i += 1) await Promise.resolve();
    await tick();
  }

  it.each([
    ['answers', mockJob],
    ['fails', new ClientError('timeout')],
  ])('drops an older read of the job that %s after a newer one', async (_how, older) => {
    const endOlder = await twoReads(() => Promise.resolve(noJob));
    await screen.findByTestId('cleanup-none');

    endOlder(older);
    await settled();

    expect(screen.getByTestId('cleanup-none')).toBeInTheDocument();
    expect(screen.queryByText('fix-relay')).toBeNull();
    expect(screen.queryByTestId('cleanup-error')).toBeNull();
  });

  it('drops an older read of the kept list that answers after a newer one', async () => {
    let endRetry: (kept: { items: CleanupKeptItem[] }) => void = () => {};
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup')
      .mockRejectedValueOnce(new ClientError('timeout'))
      .mockReturnValueOnce(
        new Promise((resolve) => {
          endRetry = resolve;
        }),
      )
      .mockResolvedValue({ items: mockKeptItems.slice(1) });
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: /Try again/ }));
    eventHandler?.('cleanup.done', { job_id: 'cln-0007' });
    await screen.findByText('v1-migration');

    endRetry({ items: mockKeptItems });
    await settled();

    expect(screen.queryByText('token-usage')).toBeNull();
  });

  it('closes the question about a delete with the job another client decided meanwhile', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValueOnce(mockJob).mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });
    vi.spyOn(apiClient, 'executeCleanup').mockRejectedValue(
      Object.assign(new Error('cleanup_job_closed'), { status: 409 }),
    );
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: /^Delete 12 plans/ }));
    await fireEvent.click(screen.getByRole('button', { name: 'Delete' }));

    expect(await screen.findByTestId('cleanup-none')).toBeInTheDocument();
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  it.each(['postponed', 'deleting'] as const)(
    'shows the %s job read-only, without its checks and its three acts',
    async (state) => {
      vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue({ ...mockJob, state });
      vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });
      render(CleanupView);

      const job = await screen.findByTestId('cleanup-job');
      expect(job).toHaveAttribute('data-state', state);
      expect(within(job).getAllByText('fix-relay').length).toBeGreaterThan(0);
      expect(within(job).queryAllByRole('checkbox')).toHaveLength(0);
      expect(screen.queryByRole('button', { name: /^Delete/ })).toBeNull();
      expect(screen.queryByRole('button', { name: /Ask me again/ })).toBeNull();
      expect(screen.queryByRole('button', { name: /^Ignore$/ })).toBeNull();
    },
  );

  it('shows the done job as no open job', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue({
      ...mockJob,
      state: 'done',
      next_check_at: 'tomorrow 03:00',
    });
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });
    render(CleanupView);

    expect(await screen.findByTestId('cleanup-none')).toBeInTheDocument();
    expect(screen.queryByTestId('cleanup-job')).toBeNull();
  });

  it('shows a failed delete inside the open confirmation, not on the page behind it', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });
    vi.spyOn(apiClient, 'executeCleanup').mockRejectedValue(new ClientError('timeout'));
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: /^Delete 12 plans/ }));
    const dialog = screen.getByTestId('cleanup-confirm');
    await fireEvent.click(within(dialog).getByRole('button', { name: 'Delete' }));

    expect(await within(dialog).findByTestId('cleanup-delete-error')).toHaveTextContent(
      'Try again; if it keeps taking this long, check that the runtime is running.',
    );
    expect(screen.getByTestId('cleanup-confirm')).toBeInTheDocument();
    expect(screen.queryAllByTestId('cleanup-delete-error')).toHaveLength(1);
  });

  it('says which decision stands when another client decided first, naming no freed space', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });
    vi.spyOn(apiClient, 'executeCleanup').mockRejectedValue(
      Object.assign(new Error('act_not_available'), {
        status: 409,
        body: {
          error: 'act_not_available',
          decision: 'ignore',
          who: 'the console',
          job_id: 'cln-0007',
        },
      }),
    );
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: /^Delete 12 plans/ }));
    await fireEvent.click(
      within(screen.getByTestId('cleanup-confirm')).getByRole('button', { name: 'Delete' }),
    );

    expect(
      await screen.findByText('This cleanup was decided in the console: ignored.'),
    ).toBeInTheDocument();
    expect(screen.getByTestId('cleanup-status')).toHaveTextContent('');
    expect(screen.queryByText(/freed/)).toBeNull();
  });

  it('counts failed items as not deleted and names the true count', async () => {
    const completeJob: CleanupJob = {
      ...mockJob,
      summary: {
        ...mockJob.summary,
        plans_count: 2,
        epics_count: 0,
        logs_count: 10,
        read_reports_count: 0,
        unenrolled_projects_count: 0,
        freed_bytes: 2048,
      },
      projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          items: [
            {
              id: 'plan-1',
              kind: 'plan',
              title: 'fix-relay',
              freed_bytes: 1024,
              logs_count: 6,
            },
            {
              id: 'plan-2',
              kind: 'plan',
              title: 'relay-docs',
              freed_bytes: 1024,
              logs_count: 4,
            },
          ],
        },
      ],
    };
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(completeJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });
    vi.spyOn(apiClient, 'executeCleanup').mockResolvedValue({
      status: 'deleted',
      freed_bytes: 1024,
      failed: [{ id: 'plan-1', kind: 'plan' }],
    });
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: /^Delete 2 plans/ }));
    await fireEvent.click(
      within(screen.getByTestId('cleanup-confirm')).getByRole('button', { name: 'Delete' }),
    );

    const notice = await result();
    expect(notice).toHaveTextContent('1 plan');
    expect(notice).toHaveTextContent('4 logs');
    expect(notice).not.toHaveTextContent('2 plans');
    expect(notice).not.toHaveTextContent('10 logs');
    expect(notice).toHaveTextContent(
      '1 item could not be deleted and comes back in the next cleanup.',
    );
  });

  it('treats a loaded-plan match as uncertain when the job still has paged plans', async () => {
    const pagedJob: CleanupJob = {
      ...mockJob,
      summary: {
        ...mockJob.summary,
        plans_count: 2,
        epics_count: 0,
        logs_count: 10,
        read_reports_count: 0,
        unenrolled_projects_count: 0,
        freed_bytes: 2048,
      },
      projects: [
        {
          project_id: 'project-a',
          display_name: 'Project A',
          items: [
            {
              id: 'shared-plan',
              kind: 'plan',
              title: 'Loaded plan A',
              freed_bytes: 1024,
              logs_count: 6,
            },
          ],
        },
      ],
    };
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(pagedJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });
    vi.spyOn(apiClient, 'executeCleanup').mockResolvedValue({
      status: 'deleted',
      freed_bytes: 1024,
      failed: [{ id: 'shared-plan', kind: 'plan' }],
    });
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: /^Delete 2 plans/ }));
    await fireEvent.click(
      within(screen.getByTestId('cleanup-confirm')).getByRole('button', { name: 'Delete' }),
    );

    const notice = await result();
    expect(notice).toHaveTextContent('1 plan');
    expect(notice).not.toHaveTextContent('logs');
    expect(notice).toHaveTextContent('1 item could not be deleted');
  });

  it('sends nothing when the fresh kept read fails, then sends the staying list on the next press', async () => {
    const three: CleanupKeptItem[] = [
      ...mockKeptItems,
      {
        item_id: 'kept-3',
        kind: 'logs',
        title: 'relay logs',
        why: 'ignore',
        kept_at: '2026-10-09',
        who: 'the console',
      },
    ];
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    const list = vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: three });
    const release = vi
      .spyOn(apiClient, 'releaseKeptCleanup')
      .mockResolvedValue({ released_count: 1 });
    render(CleanupView);
    await screen.findByText('token-usage');
    await fireEvent.click(screen.getByRole('checkbox', { name: /token-usage/ }));

    list.mockRejectedValueOnce(new ClientError('timeout'));
    await fireEvent.click(screen.getByRole('button', { name: 'Let go of 1 selected' }));
    expect(await screen.findByText(/The machine is not reachable|Try again/)).toBeInTheDocument();
    expect(release).not.toHaveBeenCalled();

    await fireEvent.click(screen.getByRole('button', { name: 'Let go of 1 selected' }));
    await waitFor(() => expect(release).toHaveBeenCalledWith(['kept-2', 'kept-3']));
  });

  it('keys kept items by kind, project and id, so equal bare ids stay distinct', async () => {
    const equalIds: CleanupKeptItem[] = [
      {
        item_id: 'shared',
        kind: 'plan',
        project_id: 'project-a',
        title: 'Plan A',
        why: 'ignore',
        kept_at: '2026-10-10',
        who: 'the console',
      },
      {
        item_id: 'shared',
        kind: 'epic',
        project_id: 'project-a',
        title: 'Epic A',
        why: 'ignore',
        kept_at: '2026-10-10',
        who: 'the console',
      },
    ];
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(noJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: equalIds });
    render(CleanupView);
    const planBox = await screen.findByRole('checkbox', { name: /Plan A/ });
    const epicBox = screen.getByRole('checkbox', { name: /Epic A/ });
    await fireEvent.click(planBox);
    expect(planBox).toBeChecked();
    expect(epicBox).not.toBeChecked();
    expect(screen.getByRole('button', { name: 'Let go of 1 selected' })).toBeInTheDocument();
  });

  it('shows an older read that answers after a newer one failed', async () => {
    const endOlder = await twoReads(() => Promise.reject(new ClientError('timeout')));
    await screen.findByTestId('cleanup-error');

    endOlder(noJob);

    expect(await screen.findByTestId('cleanup-none')).toBeInTheDocument();
    expect(screen.queryByTestId('cleanup-error')).toBeNull();
  });

  it('omits an unknown logs count and names a failed unloaded plan with its reason', async () => {
    const job: CleanupJob = {
      ...mockJob,
      summary: {
        ...mockJob.summary,
        plans_count: 2,
        epics_count: 0,
        logs_count: 10,
        read_reports_count: 0,
        unenrolled_projects_count: 0,
        freed_bytes: 2048,
      },
      projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          items: [
            {
              id: 'plan-loaded',
              kind: 'plan',
              title: 'Loaded plan',
              freed_bytes: 1024,
              logs_count: 4,
            },
          ],
        },
      ],
    };
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(job);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });
    vi.spyOn(apiClient, 'executeCleanup').mockResolvedValue({
      status: 'deleted',
      freed_bytes: 1024,
      failed: [{ id: 'plan-missing', kind: 'plan', title: 'Missing plan', reason: 'busy' }],
    });
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: /^Delete 2 plans/ }));
    await fireEvent.click(
      within(screen.getByTestId('cleanup-confirm')).getByRole('button', { name: 'Delete' }),
    );

    const notice = await result();
    expect(notice).toHaveTextContent('1 plan');
    expect(notice).not.toHaveTextContent('logs');
    expect(notice).toHaveTextContent(
      '1 item could not be deleted and comes back in the next cleanup: busy.',
    );
  });

  it('closes an opened job item when a reset replaces it with another project’s kept item of the same id', async () => {
    const openJob: CleanupJob = {
      ...mockJob,
      job_id: 'cln-1001',
      summary: {
        ...mockJob.summary,
        plans_count: 1,
        epics_count: 0,
        logs_count: 0,
        read_reports_count: 0,
        unenrolled_projects_count: 0,
        freed_bytes: 1,
      },
      projects: [
        {
          project_id: 'project-a',
          display_name: 'Project A',
          items: [
            {
              id: 'shared-plan',
              kind: 'plan',
              title: 'Plan of A',
              freed_bytes: 1,
            },
          ],
        },
      ],
    };
    const doneJob: CleanupJob = {
      ...openJob,
      job_id: 'cln-1002',
      state: 'done',
      summary: { ...openJob.summary, plans_count: 0, freed_bytes: 0 },
      projects: [],
    };
    const keptB: CleanupKeptItem = {
      item_id: 'shared-plan',
      kind: 'plan',
      title: 'Plan of B',
      project_id: 'project-b',
      why: 'ignore',
      kept_at: '2026-10-10',
      who: 'the console',
    };
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValueOnce(openJob).mockResolvedValue(doneJob);
    vi.spyOn(apiClient, 'getKeptCleanup')
      .mockResolvedValueOnce({ items: [] })
      .mockResolvedValue({ items: [keptB] });
    render(CleanupView);
    await screen.findByText('Plan of A');
    await fireEvent.click(screen.getByRole('button', { name: 'Open Plan of A read-only' }));
    expect(screen.getByTestId('cleanup-preview')).toHaveTextContent('Plan of A');

    eventHandler?.('reset', {});

    await waitFor(() => expect(screen.queryByTestId('cleanup-preview')).toBeNull());
    expect(screen.queryByText('Plan of B')).toBeNull();
  });

  it('omits uncertain logs and reports while counting unloaded failed singles it knows', async () => {
    const job: CleanupJob = {
      ...mockJob,
      summary: {
        ...mockJob.summary,
        plans_count: 1,
        epics_count: 1,
        logs_count: 10,
        read_reports_count: 5,
        unenrolled_projects_count: 1,
        freed_bytes: 5,
      },
      projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          items: [
            {
              id: 'plan-1',
              kind: 'plan',
              title: 'fix-relay',
              freed_bytes: 1,
              logs_count: 4,
            },
          ],
        },
      ],
    };
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(job);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });
    vi.spyOn(apiClient, 'executeCleanup').mockResolvedValue({
      status: 'deleted',
      freed_bytes: 1,
      failed: [
        { id: 'epic-missing', kind: 'epic' },
        { id: 'logs-missing', kind: 'logs' },
        { id: 'reports-missing', kind: 'read_reports' },
        { id: 'project-missing', kind: 'unenrolled_project' },
      ],
    });
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: /^Delete 1 plan/ }));
    await fireEvent.click(
      within(screen.getByTestId('cleanup-confirm')).getByRole('button', { name: 'Delete' }),
    );

    const notice = await result();
    expect(notice).toHaveTextContent('1 plan');
    expect(notice).not.toHaveTextContent('logs');
    expect(notice).not.toHaveTextContent('read reports');
    expect(notice).not.toHaveTextContent('epics');
    expect(notice).not.toHaveTextContent('unenrolled');
    expect(notice).toHaveTextContent('4 items could not be deleted');
  });

  it('reports no exact count when a failed item has an unknown kind', async () => {
    const job: CleanupJob = {
      ...mockJob,
      summary: {
        ...mockJob.summary,
        plans_count: 1,
        epics_count: 0,
        logs_count: 0,
        read_reports_count: 0,
        unenrolled_projects_count: 0,
        freed_bytes: 1,
      },
      projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          items: [
            {
              id: 'plan-1',
              kind: 'plan',
              title: 'fix-relay',
              freed_bytes: 1,
            },
          ],
        },
      ],
    };
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(job);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: [] });
    vi.spyOn(apiClient, 'executeCleanup').mockResolvedValue({
      status: 'deleted',
      freed_bytes: 1,
      failed: [{ id: 'later-kind', kind: 'future_kind' }],
    });
    render(CleanupView);
    await fireEvent.click(await screen.findByRole('button', { name: /^Delete 1 plan/ }));
    await fireEvent.click(
      within(screen.getByTestId('cleanup-confirm')).getByRole('button', { name: 'Delete' }),
    );

    const notice = await result();
    expect(notice).toHaveTextContent('Deleted;');
    expect(notice).not.toHaveTextContent('1 plan');
    expect(notice).toHaveTextContent('1 item could not be deleted');
  });
});
