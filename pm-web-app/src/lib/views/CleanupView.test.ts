import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import CleanupView from './CleanupView.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import { runtimeStore } from '../stores/runtime';
import { get } from 'svelte/store';
import { tick } from 'svelte';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type CleanupJob, type CleanupKeptItem } from '../api/client';
import { ClientError } from '../api/errors';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { IDENTITY_MARK_EVENTS } from '../stores/refreshEvents';

/**
 * @param locale the language the catalogue is loaded in
 */
function useCatalogue(locale: 'de' | 'en'): void {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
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
            detail: 'plan kept until 2026-10-20',
          },
          {
            id: 'logs-1',
            kind: 'logs',
            title: 'logs of relay-docs',
            ended_at: 'yesterday 15:00',
            freed_bytes: 73741824,
            detail: 'logs of ended plan',
          },
        ],
      },
      {
        project_id: 'legacy-service',
        display_name: 'legacy-service',
        items: [
          {
            id: 'unenrolled-1',
            kind: 'unenrolled',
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

  beforeEach(() => {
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
        stoppedInfo: null,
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
    vi.useRealTimers();
    useCatalogue('en');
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
      const boxes = screen.getAllByRole('checkbox');
      await fireEvent.click(boxes[0]);
      expect(boxes[0]).not.toBeChecked();

      eventHandler?.(event, { project_id: 'pm-mcp-clients' });

      await waitFor(() =>
        expect(document.querySelector('.project-name h3 .identity-mark')).toHaveAttribute('title', 'CL'),
      );
      expect(read).toHaveBeenCalledTimes(2);
      expect(screen.queryByTestId('skeleton')).toBeNull();
      expect(screen.getAllByRole('checkbox')[0]).not.toBeChecked();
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
    await fireEvent.click(screen.getByRole('button', { name: /Delete 1 plan/i }));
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
    expect(screen.getByText(/plans/i)).toBeInTheDocument();
    expect(screen.getByText(/frees 1\.8 GB/i)).toBeInTheDocument();
    // Every item is checked when the job opens.
    for (const checkbox of screen.getAllByRole('checkbox')) {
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
    expect(heads[0].querySelector('[role="tablist"]')).not.toBeNull();

    const sheet = stylesheetOf(path.resolve(__dirname, 'CleanupView.svelte'));
    const titles = ruleOf(sheet, '.cleanup-header__titles');
    expect(titles).toContain('display: flex');
    expect(titles).toContain('flex-direction: column');
    expect(titles).toMatch(/gap:\s*var\(--space-\d\)/);
  });

  it('keeps the primary delete label whole, without a trailing ellipsis', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);

    await waitFor(() => expect(screen.getByText('fix-relay')).toBeInTheDocument());

    const primary = screen.getByRole('button', { name: /^Delete 1 plan/ });
    expect(primary.textContent?.trim()).toBe('Delete 1 plan · 1 log · 1 unenrolled project');
    expect(primary.textContent).not.toContain('…');
  });

  it('unchecking an item excludes it and updates freed bytes in delete button', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);

    await waitFor(() => {
      expect(screen.getByText('fix-relay')).toBeInTheDocument();
    });

    const checkboxes = screen.getAllByRole('checkbox');
    expect(checkboxes).toHaveLength(3);
    expect(checkboxes[0]).toBeChecked();

    // Uncheck first item
    await fireEvent.click(checkboxes[0]);
    expect(checkboxes[0]).not.toBeChecked();

    // Delete button should now name the two kinds it still removes
    expect(screen.getByRole('button', { name: /Delete 1 log/i })).toBeInTheDocument();
  });

  it('uncheck all (None) unchecks every item of the job, and Check all checks them again', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });

    render(CleanupView);

    await waitFor(() => {
      expect(screen.getByText('fix-relay')).toBeInTheDocument();
    });

    await fireEvent.click(screen.getByRole('button', { name: 'None' }));

    const checkboxes = screen.getAllByRole('checkbox');
    for (const checkbox of checkboxes) {
      expect(checkbox).not.toBeChecked();
    }

    await fireEvent.click(screen.getByRole('button', { name: 'Check all' }));

    for (const checkbox of screen.getAllByRole('checkbox')) {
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
    const checkboxes = screen.getAllByRole('checkbox');
    await fireEvent.click(checkboxes[0]);

    // Click Delete button
    const deleteBtn = screen.getByRole('button', { name: /Delete 1 log/i });
    await fireEvent.click(deleteBtn);

    const dialog = screen.getByRole('dialog');
    expect(dialog).toBeInTheDocument();
    // The confirmation names the counts, the space and what stays.
    expect(dialog).toHaveTextContent('Delete 1 log · 1 unenrolled project?');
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
    await fireEvent.click(screen.getByRole('button', { name: /Delete 1 plan/i }));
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
    const remindSpy = vi.spyOn(apiClient, 'remindCleanup').mockResolvedValue();
    const ignoreSpy = vi.spyOn(apiClient, 'ignoreCleanup').mockResolvedValue();

    render(CleanupView);

    await waitFor(() => {
      expect(screen.getByRole('button', { name: /Ask me again/i })).toBeInTheDocument();
    });

    const remindBtn = screen.getByRole('button', { name: /Ask me again/i });
    await fireEvent.click(remindBtn);
    expect(remindSpy).toHaveBeenCalledWith('cln-0007');

    const ignoreBtn = screen.getByRole('button', { name: 'Ignore' });
    await fireEvent.click(ignoreBtn);
    expect(ignoreSpy).toHaveBeenCalledWith('cln-0007');
  });

  it.each([
    ['Remind me later', /Ask me again/i],
    ['Ignore', /^Ignore$/],
  ])('clears its timers when the view is destroyed, so a late %s does not navigate', async (_label, name) => {
    // Arrange: a due job, and the view mounted on the cleanup route
    vi.useFakeTimers();
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    vi.spyOn(apiClient, 'remindCleanup').mockResolvedValue();
    vi.spyOn(apiClient, 'ignoreCleanup').mockResolvedValue();
    const { unmount } = render(CleanupView);
    await vi.waitFor(() => expect(screen.getByRole('button', { name: /Ask me again/i })).toBeTruthy());

    // Act: the decision, then leaving the view before its 1.5 s
    await fireEvent.click(screen.getByRole('button', { name }));
    unmount();
    await vi.advanceTimersByTimeAsync(2000);

    // Assert: the operator is not pulled back to the system view
    expect(get(runtimeStore).currentRoute).toBe('cleanup');
    vi.useRealTimers();
  });

  it('schedules no navigation when the view is destroyed while the decision is in flight', async () => {
    // Arrange: a due job, and a Remind request that answers after the view is gone
    vi.useFakeTimers();
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    let answerRemind!: () => void;
    vi.spyOn(apiClient, 'remindCleanup').mockImplementation(
      () =>
        new Promise<void>((resolve) => {
          answerRemind = resolve;
        }),
    );
    const { unmount } = render(CleanupView);
    await vi.waitFor(() => expect(screen.getByRole('button', { name: /Ask me again/i })).toBeTruthy());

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

    const before = screen.getAllByRole('checkbox');
    await fireEvent.click(before[0]);
    expect(before[0]).not.toBeChecked();

    await fireEvent.click(screen.getByRole('button', { name: /Open fix-relay read-only/i }));

    expect(screen.getByTestId('cleanup-preview')).toBeInTheDocument();
    expect(screen.getByText(/Read-only: opening an item decides nothing/i)).toBeInTheDocument();
    const preview = screen.getByTestId('cleanup-preview');
    expect(within(preview).getByTestId('key-value-list')).toBeInTheDocument();
    expect(preview.querySelector('.preview-facts')).toBeNull();
    expect(get(runtimeStore).cleanupPreviewItemId).toBe('plan-1');

    await fireEvent.click(screen.getByRole('button', { name: /Back to the job/i }));

    const after = screen.getAllByRole('checkbox');
    expect(after[0]).not.toBeChecked();
    expect(get(runtimeStore).cleanupUncheckedIds).toEqual({ 'plan-1': true });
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

  it('switches to kept tab and releases kept items', async () => {
    vi.spyOn(apiClient, 'getCleanupJob').mockResolvedValue(mockJob);
    vi.spyOn(apiClient, 'getKeptCleanup').mockResolvedValue({ items: mockKeptItems });
    const releaseSpy = vi
      .spyOn(apiClient, 'releaseKeptCleanup')
      .mockResolvedValue({ released_count: 2 });

    render(CleanupView);

    await waitFor(() => {
      expect(screen.getByRole('tab', { name: /Kept for good/i })).toBeInTheDocument();
    });

    const keptTab = screen.getByRole('tab', { name: /Kept for good/i });
    await fireEvent.click(keptTab);

    expect(screen.getByText('token-usage')).toBeInTheDocument();
    expect(screen.getByText('v1-migration')).toBeInTheDocument();

    const releaseAllBtn = screen.getByRole('button', { name: 'Release all' });
    await fireEvent.click(releaseAllBtn);

    expect(releaseSpy).toHaveBeenCalledWith([], true);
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
    await fireEvent.click(screen.getByRole('button', { name: /^Lösche 1 Plan/i }));
    await fireEvent.click(screen.getByRole('button', { name: 'Lösche' }));

    const notice = await screen.findByRole('status');
    expect(notice).toHaveTextContent('1 Plan · 1 Protokoll · 1 ausgetragenes Projekt gelöscht');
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
    await fireEvent.click(screen.getByRole('button', { name: /Delete 1 plan/i }));
    await fireEvent.click(screen.getByRole('button', { name: /^Delete$/i }));
    await screen.findByRole('status');

    await waitFor(() =>
      expect(document.activeElement).toBe(screen.getByRole('heading', { level: 1 })),
    );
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
      expect(screen.getByRole('heading', { name: /Nothing is due/i })).toBeInTheDocument();
    });

    expect(screen.queryByRole('button', { name: /Back to System/i })).not.toBeInTheDocument();
  });
});
