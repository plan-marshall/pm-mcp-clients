import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import path from 'node:path';
import { get } from 'svelte/store';
import { render, screen, fireEvent, waitFor, within, cleanup } from '@testing-library/svelte';
import ProjectExplorerView from './ProjectExplorerView.svelte';
import { tick } from 'svelte';
import { actSettled } from '../test/settled';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';
import { navigateTo, pushRoute, runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type ProjectExplorer, type WorkflowUnit } from '../api/client';
import { ClientError } from '../api/errors';
import { IDENTITY_MARK_EVENTS } from '../stores/refreshEvents';
import { allowDictation } from '../test/voice';
import { mountDirtyForm } from '../test/leaveGuard';

/**
 * The Projects lens (PLAN-59 D1, D4): the list of rows, the one project page beside it, and the acts
 * a project offers — the visible _Add a plan_ on a ready row, and the row menu with the two
 * destructive acts behind their confirmation.
 */

const mockExplorer: ProjectExplorer = {
  favourites: [
    {
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      remote_url: 'https://github.com/plan-marshall/pm-mcp-clients',
      readiness: 'ready',
      needs_operator_count: 2,
      active_plans_count: 3,
      active_epics_count: 1,
      last_active: '2026-10-17T10:04:00Z',
      is_favourite: true,
      is_released: false,
    },
    {
      project_id: 'pm-mcp-core',
      display_name: 'pm-mcp-core',
      remote_url: 'https://github.com/plan-marshall/pm-mcp-core',
      readiness: 'ready',
      needs_operator_count: 0,
      active_plans_count: 2,
      active_epics_count: 0,
      last_active: '2026-10-17T09:57:00Z',
      is_favourite: true,
      is_released: false,
    },
  ],
  recent: [
    {
      project_id: 'plan-marshall',
      display_name: 'plan-marshall',
      remote_url: 'https://github.com/plan-marshall/plan-marshall',
      readiness: 'setup_needs',
      setup_needs_summary: 'credential sonar',
      needs_operator_count: 1,
      active_plans_count: 0,
      active_epics_count: 0,
      last_active: '2026-10-16T10:00:00Z',
      is_favourite: false,
      is_released: false,
    },
  ],
  all_projects: [
    {
      project_id: 'API-Sheriff',
      display_name: 'API-Sheriff',
      remote_url: 'https://github.com/plan-marshall/api-sheriff',
      readiness: 'ready',
      needs_operator_count: 0,
      active_plans_count: 0,
      active_epics_count: 0,
      last_active: '2026-09-12T10:00:00Z',
      is_favourite: false,
      is_released: false,
    },
    {
      project_id: 'cui-http',
      display_name: 'cui-http',
      remote_url: 'https://github.com/cuioss/cui-http',
      readiness: 'ready',
      needs_operator_count: 0,
      active_plans_count: 0,
      active_epics_count: 0,
      last_active: '2026-10-14T10:00:00Z',
      is_favourite: false,
      is_released: false,
    },
    {
      project_id: 'legacy-portal',
      display_name: 'legacy-portal',
      remote_url: null,
      readiness: 'released',
      needs_operator_count: 0,
      active_plans_count: 0,
      active_epics_count: 0,
      last_active: '2026-08-17T10:00:00Z',
      is_favourite: false,
      is_released: true,
    },
  ],
  being_added: [
    {
      checkout_path: '~/git/cui-parent',
      current_step: 'Identity',
      step_number: 2,
      total_steps: 10,
      continue_link: '/api/v1/entries/ent-cui/continue',
      abandon_link: '/api/v1/entries/ent-cui/abandon',
    },
  ],
};

/**
 * @param over the store fields to override
 * @returns a paired, onboarded runtime state on the projects route
 */
function state(over: Record<string, unknown> = {}) {
  return makeRuntimeState({
    isInitialized: true,
    isPaired: true,
    isOnboarded: true,
    deviceLabel: 'Firefox on mbp',
    machineName: 'local-machine',
    currentRoute: 'projects',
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
    ...over,
  });
}

describe('ProjectExplorerView component', () => {
  beforeEach(() => {
    localStorage.clear();
    window.history.replaceState(null, '', '/projects');
    runtimeStore.set(state());

    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(mockExplorer);
    vi.spyOn(apiClient, 'toggleFavourite').mockResolvedValue();
    vi.spyOn(apiClient, 'startProjectOnboarding').mockResolvedValue({ ok: true });
    vi.spyOn(apiClient, 'releaseProject').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      plans_ended_count: 3,
      epics_ended_count: 1,
      entries_deleted_count: 0,
      released_at: '2026-10-17T10:00:00Z',
    });
    vi.spyOn(apiClient, 'unenrolProject').mockResolvedValue();
    vi.spyOn(apiClient, 'abandonOnboarding').mockResolvedValue();
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'reorderFavouriteProjects').mockResolvedValue({
      status: 'ok',
      project_ids: [],
    });
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [
        {
          plan_id: 'fix-relay',
          title: 'Fix Relay Transport',
          current_phase: 'execute',
          phase_state: 'running',
        },
      ],
      epics: [],
      alongside_landings: [],
    });
    vi.spyOn(apiClient, 'getEndedWork').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      page: 1,
      total_pages: 1,
      has_newer: false,
      has_older: false,
      items: [
        {
          id: 'session-log',
          kind: 'plan',
          title: 'Session log and generations',
          outcome: 'completed',
          ended_at: '2026-10-15T10:00:00Z',
        },
      ],
    });
    vi.spyOn(apiClient, 'getProjectSettings').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      revision: 7,
      values: [
        {
          aspect: 'landing',
          value: 'landing.main',
          origin: 'team',
          choices: ['landing.main', 'landing.files', 'landing.pull-request'],
        },
      ],
    });
    vi.spyOn(apiClient, 'saveProjectSettings').mockResolvedValue({
      applied: true,
      conflict: false,
      revision: 8,
    });
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      step: 4,
      total_steps: 10,
      steps: [
        { step: 1, key: 'identity', status: 'done' },
        { step: 4, key: 'environment', status: 'current' },
      ],
    });
  });

  it('draws the error pattern when the explorer cannot be read', async () => {
    const explorer = vi
      .spyOn(apiClient, 'getProjectExplorer')
      .mockRejectedValue(new ClientError('network_offline'));

    render(ProjectExplorerView);

    const error = await screen.findByTestId('explorer-error');
    expect(error).toHaveTextContent('The machine is not reachable');
    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));
    await waitFor(() => expect(explorer).toHaveBeenCalledTimes(2));
  });

  it('names the setup step of a project being added in German and keeps an unknown step raw', async () => {
    currentLocale.set('de');
    messagesStore.set(loadMessages('de'));
    try {
      render(ProjectExplorerView);

      await waitFor(() => expect(screen.getByTestId('section-being-added')).toBeInTheDocument());
      expect(screen.getByText('Schritt 2 von 10: Identität')).toBeInTheDocument();

      cleanup();
      runtimeStore.set(state());
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
        ...mockExplorer,
        being_added: [
          { ...mockExplorer.being_added[0], current_step: 'Teleported' },
        ],
      });
      render(ProjectExplorerView);
      await waitFor(() => expect(screen.getByTestId('section-being-added')).toBeInTheDocument());
      expect(screen.getByText('Schritt 2 von 10: Teleported')).toBeInTheDocument();
    } finally {
      currentLocale.set('en');
      messagesStore.set(loadMessages('en'));
    }
  });

  it('renders the four sections as rows of the list', async () => {
    render(ProjectExplorerView);

    await waitFor(() => {
      expect(screen.getByTestId('section-being-added')).toBeInTheDocument();
      expect(screen.getByTestId('section-favourites')).toBeInTheDocument();
      expect(screen.getByTestId('section-recent')).toBeInTheDocument();
      expect(screen.getByTestId('section-all-projects')).toBeInTheDocument();
    });

    expect(screen.getByText('~/git/cui-parent')).toBeInTheDocument();
    expect(screen.getByText('step 2 of 10: Identity')).toBeInTheDocument();

    expect(screen.getByTestId('project-row-pm-mcp-clients')).toBeInTheDocument();
    expect(
      screen.getByTestId('star-btn-pm-mcp-clients').querySelector('[data-icon="act.favourite-on"]'),
    ).not.toBeNull();

    expect(screen.getByTestId('project-row-plan-marshall')).toBeInTheDocument();
    // The state word comes from the shared display vocabulary, never a raw readiness value.
    expect(within(screen.getByTestId('project-row-plan-marshall')).getByText('setup open')).toBeVisible();
    expect(within(screen.getByTestId('project-row-plan-marshall')).getByText('! setup')).toBeVisible();

    expect(screen.getByTestId('project-row-API-Sheriff')).toBeInTheDocument();
    expect(screen.getByTestId('project-row-legacy-portal')).toBeInTheDocument();
  });

  it('filters projects by text query', async () => {
    render(ProjectExplorerView);

    await waitFor(() => {
      expect(screen.getByTestId('project-filter-input')).toBeInTheDocument();
    });

    const input = screen.getByTestId('project-filter-input');
    await fireEvent.input(input, { target: { value: 'http' } });

    await waitFor(() => {
      expect(screen.getByTestId('section-filtered-matches')).toBeInTheDocument();
      expect(screen.getByTestId('project-row-cui-http')).toBeInTheDocument();
      expect(screen.queryByTestId('project-row-API-Sheriff')).not.toBeInTheDocument();
    });
  });

  it('toggles favourite status when the star is clicked', async () => {
    render(ProjectExplorerView);

    await waitFor(() => {
      expect(screen.getByTestId('star-btn-pm-mcp-clients')).toBeInTheDocument();
    });

    await fireEvent.click(screen.getByTestId('star-btn-pm-mcp-clients'));

    expect(apiClient.toggleFavourite).toHaveBeenCalledWith('pm-mcp-clients', false);
  });

  it('reorders the favourites by the keyboard route and persists the order', async () => {
    render(ProjectExplorerView);

    const favouriteRows = await screen.findByTestId('favourite-rows');
    const rows = favouriteRows.querySelectorAll('[data-testid^="project-row-"]');
    expect(rows).toHaveLength(2);

    await fireEvent.keyDown(rows[0] as HTMLElement, { key: 'ArrowDown', altKey: true });

    await waitFor(() =>
      expect(apiClient.reorderFavouriteProjects).toHaveBeenCalledWith([
        'pm-mcp-core',
        'pm-mcp-clients',
      ]),
    );
    expect(screen.queryByTestId('reorder-error')).not.toBeInTheDocument();
  });

  it('shows the order another client gave the favourites, without a reload', async () => {
    // Arrange
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback as (event: string, data: unknown) => void;
      return () => {};
    });
    const shownOrder = () =>
      [
        ...screen
          .getByTestId('favourite-rows')
          .querySelectorAll<HTMLElement>('[data-testid^="project-row-"]'),
      ].map((row) => row.dataset.testid);
    render(ProjectExplorerView);
    await screen.findByTestId('favourite-rows');
    expect(shownOrder()).toEqual(['project-row-pm-mcp-clients', 'project-row-pm-mcp-core']);

    // Act: the runtime records the order another client gave them, and announces it
    vi.mocked(apiClient.getProjectExplorer).mockResolvedValue({
      ...mockExplorer,
      favourites: [...mockExplorer.favourites].reverse(),
    });
    onEvent?.('favourites.changed', {
      project_ids: ['pm-mcp-core', 'pm-mcp-clients'],
      channel: 'cli',
    });

    // Assert
    await waitFor(() =>
      expect(shownOrder()).toEqual(['project-row-pm-mcp-core', 'project-row-pm-mcp-clients']),
    );
  });

  it('reorders the favourites by dragging one onto another', async () => {
    render(ProjectExplorerView);

    const favouriteRows = await screen.findByTestId('favourite-rows');
    const rows = favouriteRows.querySelectorAll('[data-testid^="project-row-"]');
    const dataTransfer = {
      effectAllowed: '',
      setData: vi.fn(),
      getData: vi.fn(() => 'pm-mcp-clients'),
    };

    await fireEvent.dragStart(rows[0] as HTMLElement, { dataTransfer });
    await fireEvent.drop(rows[1] as HTMLElement, { dataTransfer });

    await waitFor(() =>
      expect(apiClient.reorderFavouriteProjects).toHaveBeenCalledWith([
        'pm-mcp-core',
        'pm-mcp-clients',
      ]),
    );
  });

  it('restores the old order and says so when the runtime refuses the new one', async () => {
    vi.spyOn(apiClient, 'reorderFavouriteProjects').mockRejectedValue(
      new ClientError('network_offline'),
    );

    render(ProjectExplorerView);

    const favouriteRows = await screen.findByTestId('favourite-rows');
    const rows = favouriteRows.querySelectorAll('[data-testid^="project-row-"]');
    await fireEvent.keyDown(rows[0] as HTMLElement, { key: 'ArrowDown', altKey: true });

    expect(await screen.findByTestId('reorder-error')).toBeInTheDocument();
    const after = screen.getByTestId('favourite-rows').querySelectorAll('[data-testid^="project-row-"]');
    expect(after[0]).toHaveTextContent('pm-mcp-clients');
  });

  it('carries Add a plan on a ready row and disables it with its reason on a not-ready row', async () => {
    render(ProjectExplorerView);

    const ready = await screen.findByTestId('add-plan-pm-mcp-clients');
    expect(ready).toBeEnabled();
    expect(ready).toHaveTextContent('Add a plan');

    const notReady = screen.getByTestId('add-plan-plan-marshall');
    expect(notReady).toHaveAttribute('aria-disabled', 'true');
    expect(notReady).toHaveAttribute('title', 'plan-marshall is not ready: setup');
    expect(notReady).toHaveAccessibleDescription('plan-marshall is not ready: setup');
  });

  it('starts a plan from a ready row without opening the project first', async () => {
    render(ProjectExplorerView);

    await fireEvent.click(await screen.findByTestId('add-plan-pm-mcp-clients'));

    await waitFor(() => {
      expect(get(runtimeStore).currentRoute).toBe('start');
      expect(get(runtimeStore).startProjectId).toBe('pm-mcp-clients');
      expect(get(runtimeStore).startKind).toBe('plan');
    });
  });

  it('keeps release and unenrol out of the row and in its menu', async () => {
    render(ProjectExplorerView);

    const row = await screen.findByTestId('project-row-pm-mcp-clients');
    expect(within(row).queryByTestId('release-btn-pm-mcp-clients')).toBeNull();
    expect(within(row).queryByText('Release…')).toBeNull();

    await fireEvent.click(
      within(row).getByRole('button', { name: 'Actions for pm-mcp-clients' }),
    );

    expect(await within(row).findByTestId('action-add_epic')).toBeInTheDocument();
    expect(within(row).getByTestId('action-release')).toBeInTheDocument();
    expect(within(row).getByTestId('action-unenrol')).toBeInTheDocument();
    expect(within(row).queryByTestId('action-add_plan')).toBeNull();
  });

  it('takes a dictation into the reason of a release, for the released project', async () => {
    const { sentFrom } = allowDictation();
    render(ProjectExplorerView);
    const row = await screen.findByTestId('project-row-pm-mcp-clients');
    await fireEvent.click(within(row).getByRole('button', { name: 'Actions for pm-mcp-clients' }));
    await fireEvent.click(await screen.findByTestId('action-release'));

    const sent = await sentFrom(await screen.findByTestId('release-reason-input'));

    expect(sent).toMatchObject({ project: 'pm-mcp-clients' });
    expect(apiClient.releaseProject).not.toHaveBeenCalled();
  });

  it('holds the reason of a release still while the release runs', async () => {
    vi.mocked(apiClient.releaseProject).mockReturnValue(new Promise(() => {}));
    render(ProjectExplorerView);
    const row = await screen.findByTestId('project-row-pm-mcp-clients');
    await fireEvent.click(within(row).getByRole('button', { name: 'Actions for pm-mcp-clients' }));
    await fireEvent.click(await screen.findByTestId('action-release'));
    const modal = await screen.findByTestId('release-modal');
    const reason = screen.getByTestId('release-reason-input');
    await fireEvent.input(reason, { target: { value: 'Archived' } });

    await fireEvent.click(within(modal).getByTestId('confirm-dialog-confirm'));

    await waitFor(() => expect(reason).toHaveAttribute('readonly'));
  });

  it('releases a project through the confirmation, with its reason', async () => {
    render(ProjectExplorerView);

    const row = await screen.findByTestId('project-row-pm-mcp-clients');
    await fireEvent.click(
      within(row).getByRole('button', { name: 'Actions for pm-mcp-clients' }),
    );
    await fireEvent.click(await screen.findByTestId('action-release'));

    const modal = await screen.findByTestId('release-modal');
    expect(modal).toBeInTheDocument();
    await fireEvent.input(screen.getByTestId('release-reason-input'), {
      target: { value: 'Project completed and archived' },
    });
    await fireEvent.click(within(modal).getByTestId('confirm-dialog-confirm'));

    await waitFor(() =>
      expect(apiClient.releaseProject).toHaveBeenCalledWith(
        'pm-mcp-clients',
        'Project completed and archived',
      ),
    );
  });

  it('unenrols a project through its confirmation', async () => {
    render(ProjectExplorerView);

    const row = await screen.findByTestId('project-row-pm-mcp-clients');
    await fireEvent.click(
      within(row).getByRole('button', { name: 'Actions for pm-mcp-clients' }),
    );
    await fireEvent.click(await screen.findByTestId('action-unenrol'));

    const modal = await screen.findByTestId('unenrol-modal');
    await fireEvent.click(within(modal).getByTestId('confirm-dialog-confirm'));

    await waitFor(() => expect(apiClient.unenrolProject).toHaveBeenCalledWith('pm-mcp-clients'));
  });

  it('abandons a being-added run after its confirmation', async () => {
    render(ProjectExplorerView);

    await chooseAbandon();
    const modal = await screen.findByTestId('abandon-modal');
    await fireEvent.click(within(modal).getByTestId('confirm-dialog-confirm'));

    await waitFor(() =>
      expect(apiClient.abandonOnboarding).toHaveBeenCalledWith(
        '/api/v1/entries/ent-cui/abandon',
      ),
    );
  });

  it('renders the empty state with one brand act and hides the filter and sort', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [],
      being_added: [],
    });

    const { container } = render(ProjectExplorerView);

    const empty = await screen.findByTestId('empty-projects-state');
    expect(container.querySelectorAll('.btn--primary')).toHaveLength(1);
    expect(within(empty).getByRole('button', { name: /Add a project/i })).toHaveClass(
      'btn--primary',
    );
    expect(screen.queryByTestId('project-filter-input')).toBeNull();
    expect(screen.queryByTestId('project-sort-select')).toBeNull();
  });

  it('keeps the list when a background refresh fails', async () => {
    render(ProjectExplorerView);
    await screen.findByTestId('project-row-pm-mcp-clients');

    vi.spyOn(apiClient, 'getProjectExplorer').mockRejectedValue(
      new ClientError('network_offline'),
    );
    await fireEvent.click(screen.getByTestId('star-btn-pm-mcp-clients'));

    // The error stands beside the rows the operator already has.
    await waitFor(() => expect(screen.getByTestId('explorer-refresh-error')).toBeInTheDocument());
    expect(screen.getByTestId('project-row-pm-mcp-clients')).toBeInTheDocument();
    expect(screen.getByTestId('section-favourites')).toBeInTheDocument();
  });

  it('opens the project page when the row is clicked', async () => {
    render(ProjectExplorerView);

    const row = await screen.findByTestId('project-row-pm-mcp-clients');
    await fireEvent.click(row.querySelector('.row-link__title') as HTMLElement);

    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('project'));
    expect(get(runtimeStore).selectedProjectId).toBe('pm-mcp-clients');
  });

  it('reorders the favourites from the row’s own link', async () => {
    render(ProjectExplorerView);

    const favouriteRows = await screen.findByTestId('favourite-rows');
    const rows = favouriteRows.querySelectorAll('[data-testid^="project-row-"]');
    const link = rows[0].querySelector('.row-link__title') as HTMLElement;

    await fireEvent.keyDown(link, { key: 'ArrowDown', altKey: true });

    await waitFor(() =>
      expect(apiClient.reorderFavouriteProjects).toHaveBeenCalledWith([
        'pm-mcp-core',
        'pm-mcp-clients',
      ]),
    );
  });

  it('ignores a reorder key without Alt and at the ends of the list', async () => {
    render(ProjectExplorerView);

    const favouriteRows = await screen.findByTestId('favourite-rows');
    const rows = favouriteRows.querySelectorAll('[data-testid^="project-row-"]');
    await fireEvent.keyDown(rows[0] as HTMLElement, { key: 'ArrowDown' });
    await fireEvent.keyDown(rows[0] as HTMLElement, { key: 'ArrowUp', altKey: true });
    await fireEvent.keyDown(rows[1] as HTMLElement, { key: 'ArrowDown', altKey: true });
    await fireEvent.keyDown(rows[0] as HTMLElement, { key: 'Enter', altKey: true });

    expect(apiClient.reorderFavouriteProjects).not.toHaveBeenCalled();
  });

  it('says so when a favourite cannot be toggled', async () => {
    vi.spyOn(apiClient, 'toggleFavourite').mockRejectedValue(new ClientError('network_offline'));

    render(ProjectExplorerView);
    await fireEvent.click(await screen.findByTestId('star-btn-pm-mcp-clients'));

    expect(await screen.findByTestId('explorer-action-error')).toHaveTextContent(
      'Failed to update favourite',
    );
  });

  it('names the way out of a refused unenrolment also where the running work cannot be read', async () => {
    vi.spyOn(apiClient, 'unenrolProject').mockRejectedValue(new Error('scope_active'));
    vi.spyOn(apiClient, 'getProjectDetail').mockRejectedValue(new ClientError('network_offline'));

    render(ProjectExplorerView);
    await chooseRowAct('pm-mcp-clients', 'unenrol');
    const modal = await screen.findByTestId('unenrol-modal');
    await fireEvent.click(within(modal).getByTestId('confirm-dialog-confirm'));

    const refused = await screen.findByTestId('unenrol-refused');
    expect(refused).toHaveTextContent('cannot be unenrolled while work runs');
    expect(refused).toHaveTextContent('release the project');
    expect(within(refused).queryByTestId('unenrol-refused-work')).toBeNull();
    expect(within(refused).getByTestId('unenrol-refused-release')).toHaveTextContent(
      'Release the project…',
    );
    await fireEvent.click(within(refused).getByTestId('unenrol-refused-close'));
    expect(screen.queryByTestId('unenrol-refused')).toBeNull();
  });

  it('reports a release the runtime refuses', async () => {
    vi.spyOn(apiClient, 'releaseProject').mockRejectedValue(new ClientError('network_offline'));

    render(ProjectExplorerView);

    const row = await screen.findByTestId('project-row-pm-mcp-clients');
    await fireEvent.click(
      within(row).getByRole('button', { name: 'Actions for pm-mcp-clients' }),
    );
    await fireEvent.click(await screen.findByTestId('action-release'));
    await fireEvent.input(screen.getByTestId('release-reason-input'), {
      target: { value: 'done' },
    });
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    expect(await screen.findByTestId('release-error-banner')).toBeInTheDocument();
  });

  /**
   * Opens the row menu of a project and presses one of its entries.
   *
   * @param projectId the project of the row
   * @param act the id of the entry
   */
  async function chooseRowAct(projectId: string, act: string): Promise<void> {
    const row = await screen.findByTestId(`project-row-${projectId}`);
    await fireEvent.click(within(row).getByTestId(`row-menu-${projectId}`));
    await fireEvent.click(await within(row).findByTestId(`action-${act}`));
  }

  /** Opens the menu of the project being added and presses _Abandon…_. */
  async function chooseAbandon(): Promise<void> {
    const being = await screen.findByTestId('being-added-row');
    await fireEvent.click(within(being).getByTestId('being-added-menu'));
    await fireEvent.click(await within(being).findByTestId('action-abandon'));
  }

  /**
   * Runs a body with the German catalogue, and restores the English one.
   *
   * @param body what runs in German
   */
  async function inGerman(body: () => Promise<void>): Promise<void> {
    currentLocale.set('de');
    messagesStore.set(loadMessages('de'));
    try {
      await body();
    } finally {
      currentLocale.set('en');
      messagesStore.set(loadMessages('en'));
    }
  }

  it('lists the favourites first and the projects being added after Recent (WR2-146)', async () => {
    render(ProjectExplorerView);

    await screen.findByTestId('section-favourites');
    const order = Array.from(
      screen.getByTestId('project-explorer-view').querySelectorAll('[data-testid^="section-"]'),
    ).map((section) => section.getAttribute('data-testid'));
    expect(order).toEqual([
      'section-favourites',
      'section-recent',
      'section-being-added',
      'section-all-projects',
    ]);
  });

  it('counts only the work that runs: nothing on an idle row, no "0 epics" beside plans (WR2-147)', async () => {
    render(ProjectExplorerView);

    const idle = await screen.findByTestId('project-row-API-Sheriff');
    expect(idle.querySelector('.project-counts')).toBeNull();
    expect(idle).not.toHaveTextContent('0 plans');
    const plansOnly = screen.getByTestId('project-row-pm-mcp-core');
    expect(plansOnly.querySelector('.project-counts')).toHaveTextContent(/^\s*2 plans\s*$/);
    const both = screen.getByTestId('project-row-pm-mcp-clients');
    expect(both.querySelector('.project-counts')).toHaveTextContent('3 plans · 1 epic');
  });

  it('says what a release ends and what stays in two labelled parts, and what comes afterwards (WR2-011)', async () => {
    vi.mocked(apiClient.getProjectDetail).mockResolvedValue(
      recordOf('pm-mcp-clients', ['One', 'Two', 'Three'], { epics: 1 }),
    );
    render(ProjectExplorerView);
    await chooseRowAct('pm-mcp-clients', 'release');

    const modal = await screen.findByTestId('release-modal');
    const ends = within(modal).getByTestId('release-what-ends');
    expect(within(ends).getByText('What ends')).toBeInTheDocument();
    expect(ends).toHaveTextContent('3 plans, each ended as released and archived');
    expect(ends).not.toHaveTextContent('the repository');
    const stays = within(modal).getByTestId('release-what-stays');
    expect(within(stays).getByText('What stays')).toBeInTheDocument();
    expect(stays).toHaveTextContent('the repository: branches, worktrees, pull requests');
    // What stays is no consequence: only what ends is drawn in the danger colour.
    expect(stays.querySelector('.release-facts__value--ends')).toBeNull();
    expect(ends.querySelector('.release-facts__value--ends')).not.toBeNull();
    const afterwards = within(modal).getByTestId('release-afterwards');
    expect(within(afterwards).getByText('Afterwards')).toBeInTheDocument();
    expect(afterwards).toHaveTextContent('can be enrolled again with its values');
  });

  it('leaves "What ends" out of the release of a project that runs nothing (WR2-011)', async () => {
    vi.mocked(apiClient.getProjectDetail).mockResolvedValue(recordOf('API-Sheriff', []));
    render(ProjectExplorerView);
    await chooseRowAct('API-Sheriff', 'release');

    const modal = await screen.findByTestId('release-modal');
    expect(within(modal).queryByTestId('release-what-ends')).toBeNull();
    expect(within(modal).getByTestId('release-what-stays')).toBeInTheDocument();
  });

  it('asks in German whether the adding is discarded, and leaves the question with the shared word (WR2-012)', async () => {
    await inGerman(async () => {
      render(ProjectExplorerView);
      await chooseAbandon();

      const modal = await screen.findByTestId('abandon-modal');
      expect(
        within(modal).getByRole('heading', { name: 'Hinzufügen von ~/git/cui-parent verwerfen?' }),
      ).toBeInTheDocument();
      expect(modal).toHaveTextContent('Es wurde nichts eingetragen.');
      expect(within(modal).getByTestId('confirm-dialog-cancel')).toHaveTextContent('Abbrechen');
      expect(within(modal).getByTestId('confirm-dialog-confirm')).toHaveTextContent(/^\s*Verwirf es\s*$/);
    });
  });

  it('does not repeat the title of the abandon question below it (WR2-012)', async () => {
    render(ProjectExplorerView);
    await chooseAbandon();

    const modal = await screen.findByTestId('abandon-modal');
    expect(within(modal).getAllByText(/Abandon adding/)).toHaveLength(1);
    expect(modal).toHaveTextContent('Nothing was enrolled.');
  });

  it('keeps Continue and Abandon… of a project being added in its row menu, no button in the row (WR2-150)', async () => {
    render(ProjectExplorerView);

    const being = await screen.findByTestId('being-added-row');
    expect(within(being).queryByTestId('abandon-onboarding-btn')).toBeNull();
    expect(within(being).queryByTestId('continue-onboarding-btn')).toBeNull();
    await fireEvent.click(
      within(being).getByRole('button', { name: 'Actions for ~/git/cui-parent' }),
    );
    expect(await within(being).findByTestId('action-continue')).toHaveTextContent('Continue');
    expect(within(being).getByTestId('action-abandon')).toHaveTextContent('Abandon…');
  });

  it('opens the run of a project being added from its row menu (WR2-150)', async () => {
    render(ProjectExplorerView);

    const being = await screen.findByTestId('being-added-row');
    await fireEvent.click(within(being).getByTestId('being-added-menu'));
    await fireEvent.click(await within(being).findByTestId('action-continue'));

    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('project-onboarding'));
  });

  it('leaves each of the three questions with the one shared word (WR2-167)', async () => {
    render(ProjectExplorerView);

    await chooseRowAct('pm-mcp-clients', 'release');
    const release = await screen.findByTestId('release-modal');
    expect(within(release).getByTestId('confirm-dialog-cancel')).toHaveTextContent('Cancel');
    await fireEvent.click(within(release).getByTestId('confirm-dialog-cancel'));

    await chooseRowAct('pm-mcp-clients', 'unenrol');
    const unenrol = await screen.findByTestId('unenrol-modal');
    expect(within(unenrol).getByTestId('confirm-dialog-cancel')).toHaveTextContent('Cancel');
    await fireEvent.click(within(unenrol).getByTestId('confirm-dialog-cancel'));

    await chooseAbandon();
    const abandon = await screen.findByTestId('abandon-modal');
    expect(within(abandon).getByTestId('confirm-dialog-cancel')).toHaveTextContent('Cancel');
  });

  it('calls each act by one German word in menu, title and button (WR2-167)', async () => {
    await inGerman(async () => {
      render(ProjectExplorerView);

      const row = await screen.findByTestId('project-row-pm-mcp-clients');
      await fireEvent.click(within(row).getByTestId('row-menu-pm-mcp-clients'));
      expect(await within(row).findByTestId('action-release')).toHaveTextContent('Gib es ab…');
      expect(within(row).getByTestId('action-unenrol')).toHaveTextContent('Trage es aus…');
      await fireEvent.click(within(row).getByTestId('action-release'));
      const release = await screen.findByTestId('release-modal');
      expect(
        within(release).getByRole('heading', { name: 'pm-mcp-clients abgeben?' }),
      ).toBeInTheDocument();
      expect(within(release).getByTestId('confirm-dialog-confirm')).toHaveTextContent(
        'Gib das Projekt ab',
      );
      expect(within(release).getByTestId('release-reason-input')).toHaveAttribute(
        'placeholder',
        'Grund für die Abgabe des Projekts',
      );
      await fireEvent.click(within(release).getByTestId('confirm-dialog-cancel'));

      await chooseRowAct('pm-mcp-clients', 'unenrol');
      const unenrol = await screen.findByTestId('unenrol-modal');
      expect(
        within(unenrol).getByRole('heading', { name: 'pm-mcp-clients austragen?' }),
      ).toBeInTheDocument();
      expect(within(unenrol).getByTestId('confirm-dialog-confirm')).toHaveTextContent(
        'Trage das Projekt aus',
      );
    });
  });

  it('replaces the question of an unenrolment that is refused while work runs by the running work, with Close and Release the project… (WR2-172)', async () => {
    vi.spyOn(apiClient, 'unenrolProject').mockRejectedValue(
      Object.assign(new Error('scope_active'), { status: 409, code: 'scope_active' }),
    );
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [
        {
          plan_id: 'fix-relay',
          title: 'Fix Relay Transport',
          current_phase: 'execute',
          phase_state: 'running',
        },
      ],
      epics: [
        {
          epic_id: 'relay-hardening',
          title: 'Relay Hardening',
          running_plans_count: 1,
          staged_plans_count: 0,
          plans: [],
        },
      ],
      alongside_landings: [],
    });
    render(ProjectExplorerView);
    await chooseRowAct('pm-mcp-clients', 'unenrol');
    await fireEvent.click(
      within(await screen.findByTestId('unenrol-modal')).getByTestId('confirm-dialog-confirm'),
    );

    const refused = await screen.findByTestId('unenrol-refused');
    expect(screen.queryByTestId('unenrol-modal')).toBeNull();
    expect(
      within(refused).getByRole('heading', {
        name: 'pm-mcp-clients cannot be unenrolled while work runs',
      }),
    ).toBeInTheDocument();
    expect(await within(refused).findByRole('link', { name: 'Fix Relay Transport' })).toHaveAttribute(
      'href',
      '/plans/fix-relay',
    );
    expect(within(refused).getByRole('link', { name: 'Relay Hardening' })).toHaveAttribute(
      'href',
      '/epics/relay-hardening',
    );
    expect(refused).toHaveTextContent('End them first, or release the project, which ends them.');
    expect(within(refused).getByTestId('unenrol-refused-close')).toHaveTextContent('Close');

    await fireEvent.click(within(refused).getByTestId('unenrol-refused-release'));
    expect(screen.queryByTestId('unenrol-refused')).toBeNull();
    expect(
      within(await screen.findByTestId('release-modal')).getByRole('heading', {
        name: 'Release pm-mcp-clients?',
      }),
    ).toBeInTheDocument();
  });

  it('takes the announcement of a moved favourite back when the new order is refused (review 2.3)', async () => {
    vi.spyOn(apiClient, 'reorderFavouriteProjects').mockRejectedValue(new Error('refused'));
    render(ProjectExplorerView);
    const favouriteRows = await screen.findByTestId('favourite-rows');
    const title = within(favouriteRows)
      .getByTestId('project-row-pm-mcp-clients')
      .querySelector('.row-link__title') as HTMLElement;

    await fireEvent.keyDown(title, { key: 'ArrowDown', altKey: true });

    expect(await screen.findByTestId('reorder-error')).toBeInTheDocument();
    expect(screen.getByTestId('favourite-moved').textContent).toBe('');
  });

  it('gives the one visible act of every row the same slot: each holds the label of the other act as its measure (review 3.1)', async () => {
    render(ProjectExplorerView);
    const ready = await screen.findByTestId('add-plan-API-Sheriff');
    const released = screen.getByTestId('enrol-again-legacy-portal');

    for (const [act, other] of [
      [ready, 'Enrol again'],
      [released, 'Add a plan'],
    ] as const) {
      const slot = act.closest('.project-row__act') as HTMLElement;
      expect(slot).not.toBeNull();
      const measure = slot.querySelector('.project-row__act-measure') as HTMLElement;
      expect(measure).toHaveTextContent(other);
      // The measure is no control: it is out of the accessibility tree and takes no focus.
      expect(measure).toHaveAttribute('aria-hidden', 'true');
      expect(measure).toHaveAttribute('inert');
    }
    // A row still offers one act of that kind to a reader of the roles.
    const row = screen.getByTestId('project-row-legacy-portal');
    expect(within(row).queryByRole('button', { name: 'Add a plan' })).toBeNull();
    expect(within(row).getAllByRole('button', { name: 'Enrol again' })).toHaveLength(1);
  });

  it('opens a project on its setup tab as one address: a form that holds the leaving keeps route, tab and address, and Leave opens that tab (review 3.3)', async () => {
    const values = vi.spyOn(apiClient, 'getProjectSettings').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      revision: 1,
      values: [],
    });
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({ project_id: 'pm-mcp-clients' });
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([]);
    render(ProjectExplorerView);
    const address = () => `${window.location.pathname}${window.location.search}`;
    const before = address();
    const form = mountDirtyForm();
    try {
      await chooseRowAct('pm-mcp-clients', 'setup');

      expect(form.asked()).toBe(true);
      await form.settle(false);
      // Stay: nothing of the page that stayed has changed, and nothing of the other one was read.
      expect(get(runtimeStore).currentRoute).toBe('projects');
      expect(get(runtimeStore).objectTab ?? null).toBeNull();
      expect(address()).toBe(before);
      expect(values).not.toHaveBeenCalled();

      await chooseRowAct('pm-mcp-clients', 'setup');
      await form.settle(true);

      expect(get(runtimeStore).currentRoute).toBe('project');
      expect(get(runtimeStore).selectedProjectId).toBe('pm-mcp-clients');
      expect(get(runtimeStore).objectTab).toBe('setup');
      expect(address()).toBe('/projects/pm-mcp-clients?tab=setup');
    } finally {
      form.unmount();
    }
  });

  /**
   * Presses a button as a person does: the button holds the focus when its click arrives.
   *
   * @param button the button to press
   */
  async function press(button: HTMLElement): Promise<void> {
    button.focus();
    await fireEvent.click(button);
  }

  /**
   * Asks for the unenrolment of a project from its row menu and lets the runtime refuse it because
   * work runs.
   *
   * @param projectId the project of the row
   * @returns the button of the row's menu, which opened the question
   */
  async function unenrolRefusedFor(projectId: string): Promise<HTMLElement> {
    vi.spyOn(apiClient, 'unenrolProject').mockRejectedValue(
      Object.assign(new Error('scope_active'), { status: 409, code: 'scope_active' }),
    );
    const row = await screen.findByTestId(`project-row-${projectId}`);
    const opener = within(row).getByRole('button', { name: `Actions for ${projectId}` });
    await fireEvent.click(opener);
    await fireEvent.click(await within(row).findByTestId('action-unenrol'));
    await press(await screen.findByTestId('confirm-dialog-confirm'));
    await screen.findByTestId('unenrol-refused');
    return opener;
  }

  it('says what the release ends from the work the refusal read, where the list still counts none (review 1)', async () => {
    // The list's snapshot of API-Sheriff counts no plan and no epic; the refusal has just read one of each.
    vi.mocked(apiClient.getProjectDetail).mockResolvedValue({
      project_id: 'API-Sheriff',
      display_name: 'API-Sheriff',
      plans: [
        { plan_id: 'late-plan', title: 'A late plan', current_phase: 'execute', phase_state: 'running' },
      ],
      epics: [
        {
          epic_id: 'late-epic',
          title: 'A late epic',
          plans: [],
          running_plans_count: 0,
          staged_plans_count: 1,
        },
      ],
      alongside_landings: [],
    });
    render(ProjectExplorerView);
    await unenrolRefusedFor('API-Sheriff');
    await screen.findByTestId('unenrol-refused-work');

    await fireEvent.click(screen.getByTestId('unenrol-refused-release'));

    expect(await screen.findByTestId('release-what-ends')).toHaveTextContent(
      '1 plan, ended as released and archived; 1 epic, released with its plans and archived',
    );
  });

  /**
   * @param plans the titles of the plans that run
   * @param entries the starts not finished
   * @returns the record of API-Sheriff, which the list counts with no running work
   */
  function sheriffWork(plans: string[], entries = 0) {
    return recordOf('API-Sheriff', plans, { entries });
  }

  /**
   * @param projectId the project the record is of
   * @param plans the titles of the plans that run
   * @param more the starts not finished and the epics that run, none where left out
   * @returns the record the daemon serves for the project
   */
  function recordOf(
    projectId: string,
    plans: string[],
    { entries = 0, epics = 0 }: { entries?: number; epics?: number } = {},
  ) {
    return {
      project_id: projectId,
      display_name: projectId,
      plans: plans.map((title, place) => ({
        plan_id: `plan-${place}-${title.replaceAll(' ', '-')}`,
        title,
        current_phase: 'execute',
        phase_state: 'running',
      })),
      epics: Array.from({ length: epics }, (_unused, place) => ({
        epic_id: `epic-${place}`,
        title: `Epic ${place}`,
        plans: [],
        running_plans_count: 1,
        staged_plans_count: 0,
      })),
      alongside_landings: [],
      open_entries: Array.from({ length: entries }, (_unused, place) => ({
        entry_id: `ent-${place}`,
        kind: 'plan' as const,
        source_count: 1,
      })),
    };
  }

  /**
   * Lets every read of a project's record wait for the test's answer.
   *
   * @returns the answers of the reads, in the order they were asked
   */
  function heldRecords(): Array<(work: ReturnType<typeof sheriffWork>) => void> {
    const answers: Array<(work: ReturnType<typeof sheriffWork>) => void> = [];
    vi.mocked(apiClient.getProjectDetail).mockImplementation(
      () =>
        new Promise((resolve) => {
          answers.push(resolve);
        }),
    );
    return answers;
  }

  it('gives the refusal the work its own opening read: an answer for an opening that was closed is dropped (bot 2)', async () => {
    const answers = heldRecords();
    render(ProjectExplorerView);
    await unenrolRefusedFor('API-Sheriff');
    await press(screen.getByTestId('unenrol-refused-close'));
    await waitFor(() => expect(screen.queryByTestId('unenrol-refused')).toBeNull());
    await unenrolRefusedFor('API-Sheriff');
    await waitFor(() => expect(answers).toHaveLength(2));

    answers[1](sheriffWork(['The newer plan']));
    expect(await screen.findByTestId('unenrol-refused-work')).toHaveTextContent('The newer plan');
    answers[0](sheriffWork(['The older plan']));
    await tick();
    await tick();

    expect(screen.getByTestId('unenrol-refused-work')).toHaveTextContent('The newer plan');
    expect(screen.getByTestId('unenrol-refused-work')).not.toHaveTextContent('The older plan');
  });

  it('gives the release what its own opening read: an answer for an opening that was left is dropped (bot 2)', async () => {
    const answers = heldRecords();
    render(ProjectExplorerView);
    await chooseRowAct('API-Sheriff', 'release');
    await press(await screen.findByTestId('confirm-dialog-cancel'));
    await waitFor(() => expect(screen.queryByTestId('release-modal')).toBeNull());
    await chooseRowAct('API-Sheriff', 'release');
    await waitFor(() => expect(answers).toHaveLength(2));

    answers[1](sheriffWork([], 2));
    expect(await screen.findByTestId('release-what-ends')).toHaveTextContent('2 entries not started yet');
    answers[0](sheriffWork([], 0));
    await tick();
    await tick();

    expect(screen.getByTestId('release-what-ends')).toHaveTextContent('2 entries not started yet');
  });

  it('keeps the act that opened the question as the place of the focus when the refusal could not read its work (bot 3)', async () => {
    vi.mocked(apiClient.getProjectDetail).mockRejectedValue(new Error('unreadable'));
    render(ProjectExplorerView);
    const opener = await unenrolRefusedFor('pm-mcp-clients');

    await press(screen.getByTestId('unenrol-refused-release'));
    await screen.findByTestId('release-modal');
    await press(screen.getByTestId('confirm-dialog-cancel'));

    await waitFor(() => expect(screen.queryByTestId('release-modal')).toBeNull());
    await waitFor(() => expect(document.activeElement).toBe(opener));
  });

  it('names what a release ends from the record it reads, where the list still counts no running work (bot 4)', async () => {
    vi.mocked(apiClient.getProjectDetail).mockResolvedValue(sheriffWork(['A late plan']));
    render(ProjectExplorerView);

    await chooseRowAct('API-Sheriff', 'release');

    expect(await screen.findByTestId('release-what-ends')).toHaveTextContent(
      '1 plan, ended as released and archived',
    );
  });

  it('gives the focus back to the act that opened the question when the refusal is closed (review 2)', async () => {
    render(ProjectExplorerView);
    const opener = await unenrolRefusedFor('pm-mcp-clients');

    await press(screen.getByTestId('unenrol-refused-close'));

    await waitFor(() => expect(screen.queryByTestId('unenrol-refused')).toBeNull());
    await waitFor(() => expect(document.activeElement).toBe(opener));
  });

  it('gives the focus back to the act that opened the question when the release that followed the refusal is left (review 2)', async () => {
    render(ProjectExplorerView);
    const opener = await unenrolRefusedFor('pm-mcp-clients');

    await press(screen.getByTestId('unenrol-refused-release'));
    await screen.findByTestId('release-modal');
    await press(screen.getByTestId('confirm-dialog-cancel'));

    await waitFor(() => expect(screen.queryByTestId('release-modal')).toBeNull());
    await waitFor(() => expect(document.activeElement).toBe(opener));
  });

  it('offers Enrol again on a released row in the place of a grey Add a plan (WR2-148)', async () => {
    render(ProjectExplorerView);

    const row = await screen.findByTestId('project-row-legacy-portal');
    expect(within(row).queryByTestId('add-plan-legacy-portal')).toBeNull();
    const enrol = within(row).getByTestId('enrol-again-legacy-portal');
    expect(enrol).toHaveTextContent('Enrol again');
    expect(enrol).toBeEnabled();
    await fireEvent.click(enrol);
    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('project-onboarding'));
  });

  it('names the button of the empty list as it is written, in both languages (WR2-333)', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [],
      being_added: [],
    });

    render(ProjectExplorerView);
    const empty = await screen.findByTestId('empty-projects-state');
    expect(empty.querySelector('.empty-state__text')).toHaveTextContent(
      'No project is enrolled yet. “Add a project” starts one.',
    );

    cleanup();
    runtimeStore.set(state());
    await inGerman(async () => {
      render(ProjectExplorerView);
      const leer = await screen.findByTestId('empty-projects-state');
      expect(leer.querySelector('.empty-state__text')).toHaveTextContent(
        'Noch ist kein Projekt eingetragen. Mit „Füge ein Projekt hinzu“ legst du eines an.',
      );
    });
  });

  it('leaves the epics out of what a release ends where none runs (WC-198)', async () => {
    vi.mocked(apiClient.getProjectDetail).mockResolvedValue(recordOf('pm-mcp-core', ['One', 'Two']));
    render(ProjectExplorerView);

    await chooseRowAct('pm-mcp-core', 'release');

    const ends = await screen.findByTestId('release-what-ends');
    expect(ends).toHaveTextContent('2 plans, each ended as released and archived');
    expect(ends).not.toHaveTextContent('0 epics');
    expect(ends).not.toHaveTextContent(';');
  });

  it('lists the entries not started yet among what a release ends (WC-198)', async () => {
    vi.mocked(apiClient.getProjectDetail).mockResolvedValue({
      project_id: 'API-Sheriff',
      display_name: 'API-Sheriff',
      plans: [],
      epics: [],
      alongside_landings: [],
      open_entries: [{ entry_id: 'ent-1', kind: 'plan', source_count: 2 }],
    });
    render(ProjectExplorerView);

    await chooseRowAct('API-Sheriff', 'release');

    // Nothing runs in the project, and still the release ends something: the open start.
    expect(await screen.findByTestId('release-what-ends')).toHaveTextContent(
      '1 entry not started yet, deleted with its sources',
    );
    expect(apiClient.getProjectDetail).toHaveBeenCalledWith('API-Sheriff');
  });

  it('says why the release cannot be confirmed yet: its reason is missing (WC-198)', async () => {
    render(ProjectExplorerView);

    await chooseRowAct('pm-mcp-clients', 'release');

    const confirm = await screen.findByTestId('confirm-dialog-confirm');
    expect(confirm).toHaveAttribute('aria-disabled', 'true');
    expect(confirm).toHaveAccessibleDescription('Give a reason.');
  });

  it('never says of a released project that it is not ready because of its setup (WC-201)', async () => {
    render(ProjectExplorerView);

    const row = await screen.findByTestId('project-row-legacy-portal');
    await fireEvent.click(within(row).getByTestId('row-menu-legacy-portal'));
    await within(row).findByTestId('action-enrol_again');

    expect(row).not.toHaveTextContent('is not ready');
    expect(within(row).queryByTestId('action-add_epic')).toBeNull();
    expect(within(row).queryByTestId('add-plan-legacy-portal')).toBeNull();
  });

  it('remembers the filter and the sort of the list in this browser (WC-200)', async () => {
    const first = render(ProjectExplorerView);
    await fireEvent.input(await screen.findByTestId('project-filter-input'), {
      target: { value: 'http' },
    });
    await fireEvent.change(screen.getByTestId('project-sort-select'), {
      target: { value: 'most_used' },
    });
    first.unmount();

    render(ProjectExplorerView);

    expect(await screen.findByTestId('project-filter-input')).toHaveValue('http');
    expect(screen.getByTestId('project-sort-select')).toHaveValue('most_used');
    expect(await screen.findByTestId('section-filtered-matches')).toBeInTheDocument();
  });

  it('announces the new place of a moved favourite and keeps the focus on its title (WC-202)', async () => {
    render(ProjectExplorerView);
    const favouriteRows = await screen.findByTestId('favourite-rows');
    const titleOf = (projectId: string) =>
      within(favouriteRows)
        .getByTestId(`project-row-${projectId}`)
        .querySelector('.row-link__title') as HTMLElement;
    const moved = screen.getByTestId('favourite-moved');
    expect(moved).toHaveAttribute('role', 'status');
    expect(moved.textContent).toBe('');
    titleOf('pm-mcp-clients').focus();

    await fireEvent.keyDown(titleOf('pm-mcp-clients'), { key: 'ArrowDown', altKey: true });

    await waitFor(() => expect(moved).toHaveTextContent('pm-mcp-clients moved to place 2 of 2'));
    await waitFor(() => expect(document.activeElement).toBe(titleOf('pm-mcp-clients')));
  });
});

describe('the one project page', () => {
  beforeEach(() => {
    localStorage.clear();
    window.history.replaceState(null, '', '/projects/pm-mcp-clients');
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: null,
      }),
    );

    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(mockExplorer);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [
        {
          plan_id: 'fix-relay',
          title: 'Fix Relay Transport',
          current_phase: 'execute',
          phase_state: 'running',
        },
      ],
      epics: [],
      alongside_landings: [],
    });
    vi.spyOn(apiClient, 'getEndedWork').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      page: 1,
      total_pages: 1,
      has_newer: false,
      has_older: false,
      items: [
        {
          id: 'session-log',
          kind: 'plan',
          title: 'Session log and generations',
          outcome: 'completed',
          ended_at: '2026-10-15T10:00:00Z',
        },
      ],
    });
    vi.spyOn(apiClient, 'getProjectSettings').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      revision: 7,
      values: [
        {
          aspect: 'landing',
          value: 'landing.main',
          origin: 'team',
          choices: ['landing.main', 'landing.files'],
        },
      ],
    });
    vi.spyOn(apiClient, 'saveProjectSettings').mockResolvedValue({
      applied: true,
      conflict: false,
      revision: 8,
    });
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      steps: [{ step: 4, summary: 'Build environment', status: 'current' }],
    });
    // The proposal the mark's fields of the setup tab ask the runtime for.
    vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
      letters: 'CL',
      colour: 'lagoon',
    });
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
      {
        name: 'phase-6-finalize',
        group: 'project_owned',
        level_in_force: 'project',
        frontmatter: {
          display_name: 'Finalize',
          description: 'Settles the plan.',
          type: 'subworkflow',
          icon: 'phase.finalize',
          entries: ['start'],
          exits: ['merged'],
          author: 'Oliver Wolff',
          release: '0.9.0',
          signed: false,
        },
        levels: [
          {
            level: 'project',
            text: 'workflow phase-6-finalize version 1 format 1',
            revision: 1,
            digest: 'sha256:pf6',
          },
        ],
      },
    ]);
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('shows the error pattern for an unknown project instead of a bare paragraph', async () => {
    runtimeStore.update((state) => ({ ...state, selectedProjectId: 'does-not-exist' }));

    render(ProjectExplorerView);

    // The state keeps its own hook on the wrapper, so the view's other checks still find it.
    const page = await screen.findByTestId('project-page-not-found');
    const error = within(page).getByTestId('error-state');
    expect(within(error).getByRole('heading')).toHaveTextContent('There is no such project');
    expect(error).toHaveTextContent('Open the project list and choose a project.');
    expect(within(error).getByRole('button', { name: 'All projects' })).toBeInTheDocument();
    // The one act goes somewhere: it opens the project list, not only names it.
    await fireEvent.click(within(error).getByRole('button', { name: 'All projects' }));
    expect(get(runtimeStore).currentRoute).toBe('projects');
    // The code is the technical detail, folded under Details, never a line of the state's own.
    const details = error.querySelector('details');
    expect(details).not.toBeNull();
    expect(details).toHaveTextContent('project_not_found');
    expect(within(error).getByRole('heading')).not.toHaveTextContent('project_not_found');
  });

  it('announces the unknown-project state to assistive technology like the other full-page errors', async () => {
    runtimeStore.update((state) => ({ ...state, selectedProjectId: 'does-not-exist' }));

    render(ProjectExplorerView);

    const page = await screen.findByTestId('project-page-not-found');
    const error = within(page).getByTestId('error-state');
    expect(error).toHaveAttribute('role', 'alert');
  });

  it('shows the head, the acts and the running work of the project', async () => {
    render(ProjectExplorerView);

    expect(await screen.findByTestId('project-page')).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 1, name: 'pm-mcp-clients' })).toBeInTheDocument();
    expect(await screen.findByTestId('project-page-work')).toHaveTextContent('Fix Relay Transport');
    expect(screen.getByTestId('action-add_plan')).toBeInTheDocument();
    expect(screen.getByTestId('action-add_epic')).toBeInTheDocument();
    // The two destructive acts stay in the bar's overflow.
    expect(screen.queryByTestId('action-release')).toBeNull();
    await fireEvent.click(screen.getByTestId('action-bar-overflow'));
    expect(await screen.findByTestId('action-release')).toBeInTheDocument();
    expect(screen.getByTestId('action-unenrol')).toBeInTheDocument();
  });

  it('opens the ended work on the work tab', async () => {
    render(ProjectExplorerView);

    await fireEvent.click(await screen.findByTestId('project-ended-toggle'));

    expect(await screen.findByTestId('project-ended-rows')).toHaveTextContent(
      'Session log and generations',
    );
  });

  it('shows the setup values and the setup steps on the setup tab', async () => {
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: 'setup',
      }),
    );

    render(ProjectExplorerView);

    expect(await screen.findByTestId('project-page-setup')).toBeInTheDocument();
    expect(await screen.findByTestId('setting-input-landing')).toBeInTheDocument();
    expect(await screen.findByTestId('project-setup-steps')).toHaveTextContent('Build environment');
    expect(screen.getByTestId('setup-release-btn')).toBeInTheDocument();
    expect(screen.getByTestId('setup-unenrol-btn')).toBeInTheDocument();
  });

  it('shows the project’s Process section with Open in the designer', async () => {
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: 'setup',
      }),
    );

    render(ProjectExplorerView);

    const section = await screen.findByTestId('project-process-section');
    expect(section).toHaveTextContent('Process');
    const row = await screen.findByTestId('project-process-unit-phase-6-finalize');
    expect(row).toHaveTextContent('Finalize');
    expect(row).toHaveTextContent("the project's copy");
    expect(within(row).getByRole('button', { name: 'Open in the designer' })).toBeInTheDocument();
  });

  it('keeps the setup Process reads when a project refresh runs meanwhile', async () => {
    let onEvent: ((event: string, data?: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });
    let resolveUnits: (units: WorkflowUnit[]) => void = () => {};
    const workflows = vi.mocked(apiClient.getWorkflows);
    workflows.mockReset();
    workflows.mockImplementationOnce(
      () =>
        new Promise<WorkflowUnit[]>((resolve) => {
          resolveUnits = resolve;
        }),
    );
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: 'setup',
      }),
    );

    render(ProjectExplorerView);

    await waitFor(() => expect(workflows).toHaveBeenCalledWith('pm-mcp-clients'));
    onEvent?.('project.changed');
    await screen.findByTestId('project-process-section');
    expect(screen.queryByText(/No workflow units are installed/)).toBeNull();
    resolveUnits([
      {
        name: 'phase-6-finalize',
        group: 'project_owned',
        level_in_force: 'project',
        levels: [
          {
            level: 'project',
            text: 'workflow phase-6-finalize version 1 format 1',
            revision: 1,
            digest: 'sha256:pf6',
          },
        ],
      },
    ]);

    expect(
      await screen.findByTestId('project-process-unit-phase-6-finalize'),
    ).toBeInTheDocument();
  });

  it('gives the aspect select the accessible name the row label carries, origin included', async () => {
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: 'setup',
      }),
    );

    render(ProjectExplorerView);

    // The visible label names the aspect and where its value came from; a `aria-label` of the bare
    // aspect would replace that name and drop the origin (`components-fields.adoc`).
    const select = await screen.findByRole('combobox', { name: 'landing from team' });
    expect(select).toHaveValue('landing.main');
  });

  it('saves one value against the revision the tab was opened at', async () => {
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: 'setup',
      }),
    );

    render(ProjectExplorerView);

    const input = await screen.findByTestId('setting-input-landing');
    await fireEvent.change(input, { target: { value: 'landing.files' } });
    await fireEvent.click(screen.getByTestId('save-setting-landing'));

    await waitFor(() =>
      expect(apiClient.saveProjectSettings).toHaveBeenCalledWith(
        'pm-mcp-clients',
        'landing',
        'landing.files',
        7,
      ),
    );
    expect(await screen.findByTestId('setup-notice')).toBeInTheDocument();
  });

  it('opens the conflict card instead of overwriting a value another client changed', async () => {
    vi.spyOn(apiClient, 'saveProjectSettings').mockResolvedValue({
      applied: false,
      conflict: true,
      revision: 9,
      current_value: 'landing.pull-request',
    });
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: 'setup',
      }),
    );

    render(ProjectExplorerView);

    const input = await screen.findByTestId('setting-input-landing');
    await fireEvent.change(input, { target: { value: 'landing.files' } });
    await fireEvent.click(screen.getByTestId('save-setting-landing'));

    const conflict = await screen.findByTestId('project-conflict');
    expect(conflict).toHaveTextContent('landing.pull-request');
    await fireEvent.click(within(conflict).getByTestId('project-conflict-apply'));

    await waitFor(() =>
      expect(apiClient.saveProjectSettings).toHaveBeenLastCalledWith(
        'pm-mcp-clients',
        'landing',
        'landing.files',
        9,
      ),
    );
    expect(apiClient.saveProjectSettings).toHaveBeenCalledTimes(2);
  });

  it('keeps the other client’s value and closes the card without writing', async () => {
    const save = vi.spyOn(apiClient, 'saveProjectSettings').mockResolvedValueOnce({
      applied: false,
      conflict: true,
      revision: 9,
      current_value: 'landing.pull-request',
    });
    vi.spyOn(apiClient, 'getProjectSettings').mockResolvedValueOnce({
      project_id: 'pm-mcp-clients',
      revision: 7,
      values: [
        {
          aspect: 'landing',
          value: 'landing.main',
          origin: 'team',
          choices: ['landing.main', 'landing.files'],
        },
      ],
    });
    vi.spyOn(apiClient, 'getProjectSettings').mockResolvedValueOnce({
      project_id: 'pm-mcp-clients',
      revision: 9,
      values: [
        {
          aspect: 'landing',
          value: 'landing.pull-request',
          origin: 'team',
          choices: ['landing.main', 'landing.pull-request'],
        },
      ],
    });
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: 'setup',
      }),
    );

    render(ProjectExplorerView);

    const input = (await screen.findByTestId('setting-input-landing')) as HTMLInputElement;
    await fireEvent.change(input, { target: { value: 'landing.files' } });
    await fireEvent.click(screen.getByTestId('save-setting-landing'));
    const conflict = await screen.findByTestId('project-conflict');

    await fireEvent.click(within(conflict).getByTestId('project-conflict-keep'));

    await waitFor(() =>
      expect(screen.queryByTestId('project-conflict')).not.toBeInTheDocument(),
    );
    // The read shows the other client's value, and the keep wrote nothing.
    await waitFor(() =>
      expect(screen.getByTestId('setting-input-landing')).toHaveValue('landing.pull-request'),
    );
    expect(save).toHaveBeenCalledTimes(1);
  });

  it('says so when the setup values cannot be read', async () => {
    vi.spyOn(apiClient, 'getProjectSettings').mockRejectedValue(new ClientError('network_offline'));
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: 'setup',
      }),
    );

    render(ProjectExplorerView);

    const setup = await screen.findByTestId('project-page-setup');
    await waitFor(() => expect(within(setup).getByRole('button', { name: 'Try again' })).toBeVisible());
  });

  it('says so when the setup steps cannot be read', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockRejectedValue(
      new ClientError('network_offline'),
    );
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: 'setup',
      }),
    );

    render(ProjectExplorerView);

    const setup = await screen.findByTestId('project-page-setup');
    // The steps' own error names itself: the values above it were read and stay.
    await waitFor(() =>
      expect(within(setup).getByText('The machine is not reachable')).toBeInTheDocument(),
    );
    expect(screen.getByTestId('setting-input-landing')).toBeInTheDocument();
  });

  it('says a changed enrolment file once on the setup tab, with the project’s id in the command', async () => {
    const tampered = (): Error =>
      Object.assign(new Error('enrolment_tampered'), { status: 409, code: 'enrolment_tampered' });
    vi.spyOn(apiClient, 'getProjectSettings').mockRejectedValue(tampered());
    vi.spyOn(apiClient, 'getProjectOnboarding').mockRejectedValue(tampered());
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: 'setup',
      }),
    );

    render(ProjectExplorerView);

    const setup = await screen.findByTestId('project-page-setup');
    await waitFor(() =>
      expect(setup).toHaveTextContent('pm-operator accept-edit enrolment pm-mcp-clients.'),
    );
    expect(within(setup).getAllByText('The enrolment file was changed')).toHaveLength(1);
    expect(within(setup).queryByRole('heading', { name: 'Steps of the setup' })).toBeNull();
  });

  it('says so when the running work cannot be read', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockRejectedValue(new ClientError('network_offline'));

    render(ProjectExplorerView);

    const work = await screen.findByTestId('project-page-work');
    await waitFor(() => expect(within(work).getByRole('button', { name: 'Try again' })).toBeVisible());
  });

  it('says so when the ended work cannot be read', async () => {
    vi.spyOn(apiClient, 'getEndedWork').mockRejectedValue(new ClientError('network_offline'));

    render(ProjectExplorerView);

    await fireEvent.click(await screen.findByTestId('project-ended-toggle'));

    const work = screen.getByTestId('project-page-work');
    await waitFor(() =>
      expect(within(work).getByRole('button', { name: 'Try again' })).toBeVisible(),
    );
  });

  it('says under the heading of the values what could not be read (WR2-152)', async () => {
    vi.spyOn(apiClient, 'getProjectSettings').mockRejectedValue(new ClientError('network_offline'));
    runtimeStore.set(
      state({ currentRoute: 'project', selectedProjectId: 'pm-mcp-clients', objectTab: 'setup' }),
    );

    render(ProjectExplorerView);

    const setup = await screen.findByTestId('project-page-setup');
    const failure = await within(setup).findByTestId('setup-values-unread');
    const heading = within(setup).getByRole('heading', { name: 'Values of the project' });
    expect(
      heading.compareDocumentPosition(failure) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
  });

  it('keeps Setup out of the head, where its tab stands right below (WR2-334)', async () => {
    render(ProjectExplorerView);

    const head = await screen.findByTestId('project-page-acts');
    await fireEvent.click(within(head).getByTestId('action-bar-overflow'));
    await within(head).findByTestId('action-release');
    expect(within(head).queryByTestId('action-setup')).toBeNull();
    expect(screen.getByRole('tab', { name: 'Setup' })).toBeInTheDocument();
  });

  it('offers Ended work once on the work tab of a released project, and in the head on its setup tab (WR2-334)', async () => {
    runtimeStore.set(
      state({ currentRoute: 'project', selectedProjectId: 'legacy-portal', objectTab: null }),
    );
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'legacy-portal',
      display_name: 'legacy-portal',
      plans: [],
      epics: [],
      alongside_landings: [],
    });

    render(ProjectExplorerView);

    await screen.findByTestId('project-ended-toggle');
    expect(screen.getAllByRole('button', { name: 'Ended work' })).toHaveLength(1);
    expect(
      within(screen.getByTestId('project-page-acts')).queryByTestId('action-ended_work'),
    ).toBeNull();

    await fireEvent.click(screen.getByRole('tab', { name: 'Setup' }));
    expect(
      await within(screen.getByTestId('project-page-acts')).findByTestId('action-ended_work'),
    ).toBeInTheDocument();
  });

  it('draws an ended row without an id as plain text, never as a link that leads nowhere', async () => {
    vi.spyOn(apiClient, 'getEndedWork').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      page: 1,
      total_pages: 1,
      has_newer: false,
      has_older: false,
      items: [
        { kind: 'plan', title: 'A plan without an id', outcome: 'completed', ended_at: '2026-10-15T10:00:00Z' },
        { kind: 'epic', title: 'An epic without an id', ended_at: '2026-10-14T10:00:00Z' },
      ],
    });
    render(ProjectExplorerView);

    await fireEvent.click(await screen.findByTestId('project-ended-toggle'));
    const rows = await screen.findByTestId('project-ended-rows');
    expect(within(rows).getByText('A plan without an id')).toBeInTheDocument();
    expect(within(rows).getByText('An epic without an id')).toBeInTheDocument();
    expect(rows.querySelectorAll('a')).toHaveLength(0);
    expect(rows.querySelectorAll('li')).toHaveLength(2);
  });

  // Reads the style source: jsdom lays nothing out, so the air between the parts is read where it
  // is written.
  it('gives the parts of the setup tab air: a section spaces its heading from its content (WR2-153, style source)', async () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'ProjectExplorerView.svelte'));
    const section = ruleOf(sheet, '.settings-section');
    expect(section).toMatch(/display:\s*flex;/);
    expect(section).toMatch(/gap:\s*var\(--space-3\);/);
    expect(section).toMatch(/margin-block-start:\s*var\(--space-4\);/);
    // A unit of the process is one line: its name, its id, its level and its act.
    expect(ruleOf(sheet, '.process-row')).toMatch(/display:\s*flex;/);

    runtimeStore.set(
      state({ currentRoute: 'project', selectedProjectId: 'pm-mcp-clients', objectTab: 'setup' }),
    );
    render(ProjectExplorerView);
    const unit = await screen.findByTestId('project-process-unit-phase-6-finalize');
    expect(unit).toHaveClass('process-row');
    expect(unit).not.toHaveClass('setting-row');
  });

  it('offers Continue the setup first on a project that is not ready', async () => {
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'plan-marshall',
        objectTab: null,
      }),
    );
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'plan-marshall',
      display_name: 'plan-marshall',
      plans: [],
      epics: [],
      alongside_landings: [],
    });

    render(ProjectExplorerView);

    expect(await screen.findByTestId('action-continue_setup')).toBeInTheDocument();
    expect(screen.getByTestId('action-add_plan')).toHaveAttribute('aria-disabled', 'true');
  });

  it('offers Enrol again first on a released project', async () => {
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'legacy-portal',
        objectTab: null,
      }),
    );
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'legacy-portal',
      display_name: 'legacy-portal',
      plans: [],
      epics: [],
      alongside_landings: [],
    });

    render(ProjectExplorerView);

    expect(await screen.findByTestId('action-enrol_again')).toBeInTheDocument();
    await fireEvent.click(screen.getByTestId('action-bar-overflow'));
    expect(await screen.findByTestId('action-unenrol')).toBeInTheDocument();
  });

  it('opens the setup tab and offers release and unenrol at its end', async () => {
    render(ProjectExplorerView);

    await fireEvent.click(await screen.findByRole('tab', { name: 'Setup' }));
    const setup = await screen.findByTestId('project-page-setup');
    expect(await within(setup).findByTestId('setup-release-btn')).toBeInTheDocument();
    expect(within(setup).getByTestId('setup-unenrol-btn')).toBeInTheDocument();
  });

  it('renders no project-oversize section and sends no /metrics/oversize request on the setup tab', async () => {
    const requestedUrls: string[] = [];
    vi.spyOn(globalThis, 'fetch').mockImplementation((input) => {
      requestedUrls.push(String(input));
      return Promise.resolve({
        ok: true,
        status: 200,
        json: async () => ({
          project_id: 'pm-mcp-clients',
          distributions: [
            { project_id: 'pm-mcp-clients', role: 'implementer', current_multiple: 2, buckets: [] },
          ],
        }),
      } as Response);
    });
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: 'setup',
      }),
    );

    render(ProjectExplorerView);

    expect(await screen.findByTestId('project-page-setup')).toBeInTheDocument();
    expect(await screen.findByTestId('setting-input-landing')).toBeInTheDocument();
    expect(screen.queryByTestId('project-oversize')).not.toBeInTheDocument();
    expect(requestedUrls.some((url) => url.includes('/metrics/oversize'))).toBe(false);
  });

  it('shows the operator-item marker on a ready project with operator items and no setup word, and setup on a not-ready project', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      ...mockExplorer,
      all_projects: [
        {
          project_id: 'ready-needs-operator',
          display_name: 'Ready With Needs',
          readiness: 'ready',
          needs_operator_count: 2,
          active_plans_count: 1,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
        {
          project_id: 'not-ready-project',
          display_name: 'Not Ready Project',
          readiness: 'setup_needs',
          needs_operator_count: 1,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
    });

    render(ProjectExplorerView);

    const readyRow = await screen.findByTestId('project-row-ready-needs-operator');
    expect(within(readyRow).getByText('! 2 · decision')).toBeVisible();
    expect(within(readyRow).queryByText(/setup/i)).toBeNull();

    const notReadyRow = await screen.findByTestId('project-row-not-ready-project');
    expect(within(notReadyRow).getByText('! setup')).toBeVisible();
  });

  it('renders epic plan count without 0 epics, plan needs marker, and ended work outcome', async () => {
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: null,
      }),
    );

    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [
        {
          plan_id: 'plan-1',
          title: 'Plan With Needs',
          current_phase: 'execute',
          phase_state: 'running',
          needs_operator_count: 1,
          needs_operator_kind: 'decision',
        },
      ],
      epics: [
        {
          epic_id: 'epic-1',
          title: 'Epic Title',
          // The server's count is not what the row shows: the rows count, and one running and one
          // paused plan are one running plan (the `fully-onboarded` shape).
          running_plans_count: 3,
          staged_plans_count: 0,
          plans: [
            {
              plan_id: 'plan-running',
              title: 'Running Plan',
              current_phase: 'execute',
              phase_state: 'running',
            },
            {
              plan_id: 'plan-paused',
              title: 'Paused Plan',
              current_phase: 'execute',
              phase_state: 'paused',
            },
          ],
        },
      ],
      alongside_landings: [],
    });

    vi.spyOn(apiClient, 'getEndedWork').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      page: 1,
      total_pages: 1,
      has_newer: false,
      has_older: false,
      items: [
        {
          id: 'ended-plan-1',
          kind: 'plan',
          title: 'Finished Plan',
          outcome: 'completed',
          ended_at: '2026-10-15T10:00:00Z',
        },
      ],
    });

    render(ProjectExplorerView);

    const workPanel = await screen.findByTestId('project-page-work');
    // Epic row says what its rows give — one running plan — NOT the server's 3, and NOT
    // "1 plan · 0 epics"
    expect(within(workPanel).getByText('1 plan')).toBeVisible();
    expect(within(workPanel).queryByText(/0 epics/)).toBeNull();

    // Plan row should carry needs marker
    expect(within(workPanel).getByText('! decision')).toBeVisible();

    // Toggle ended work and verify outcome
    await fireEvent.click(await screen.findByTestId('project-ended-toggle'));
    const endedRows = await screen.findByTestId('project-ended-rows');
    expect(within(endedRows).getByText('Finished Plan')).toBeVisible();
    expect(within(endedRows).getByText('completed')).toBeVisible();
  });

  it('gives each running-work row the dot of its own state and an ended row the neutral dot unless it failed (WR2-151, WR2-064)', async () => {
    runtimeStore.set(
      state({ currentRoute: 'project', selectedProjectId: 'pm-mcp-clients', objectTab: null }),
    );
    const plan = (plan_id: string, phase_state: string) => ({
      plan_id,
      title: plan_id,
      current_phase: 'execute',
      phase_state,
    });
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [
        plan('plan-waiting', 'waiting_for_you'),
        plan('plan-running', 'running'),
        plan('plan-paused', 'paused'),
      ],
      epics: [],
      alongside_landings: [],
    });
    const ended = (id: string, outcome: string) => ({
      id,
      kind: 'plan' as const,
      title: id,
      outcome,
      ended_at: '2026-10-15T10:00:00Z',
    });
    vi.spyOn(apiClient, 'getEndedWork').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      page: 1,
      total_pages: 1,
      has_newer: false,
      has_older: false,
      items: [
        ended('ended-cancelled', 'cancelled'),
        ended('ended-abandoned', 'abandoned'),
        ended('ended-failed', 'failed'),
      ],
    });

    render(ProjectExplorerView);

    const workPanel = await screen.findByTestId('project-page-work');
    const toneOf = (scope: HTMLElement, title: string) =>
      within(scope).getByText(title).closest('li, tr')?.querySelector('.status-label')?.className ??
      '';
    expect(toneOf(workPanel, 'plan-waiting')).toContain('status-label--attention');
    expect(toneOf(workPanel, 'plan-running')).toContain('status-label--running');
    expect(toneOf(workPanel, 'plan-paused')).toContain('status-label--neutral');

    await fireEvent.click(await screen.findByTestId('project-ended-toggle'));
    const endedRows = await screen.findByTestId('project-ended-rows');
    expect(toneOf(endedRows, 'ended-cancelled')).toContain('status-label--neutral');
    expect(toneOf(endedRows, 'ended-abandoned')).toContain('status-label--neutral');
    expect(toneOf(endedRows, 'ended-failed')).toContain('status-label--danger');
  });

  it('counts running epic plans from top-level rows when epic.plans is empty', async () => {
    runtimeStore.set(
      state({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        objectTab: null,
      }),
    );

    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [
        {
          plan_id: 'plan-running',
          title: 'Running Plan',
          current_phase: 'execute',
          phase_state: 'running',
          epic_id: 'epic-1',
        },
        {
          plan_id: 'plan-pausing',
          title: 'Pausing Plan',
          current_phase: 'execute',
          phase_state: 'pausing',
          epic_id: 'epic-1',
        },
      ],
      epics: [
        {
          epic_id: 'epic-1',
          title: 'Epic Title',
          running_plans_count: 2,
          staged_plans_count: 0,
          plans: [],
        },
      ],
      alongside_landings: [],
    });

    render(ProjectExplorerView);

    const workPanel = await screen.findByTestId('project-page-work');
    expect(within(workPanel).getByText('1 plan')).toBeVisible();
  });

  it('does not claim most used in the all-projects heading', async () => {
    render(ProjectExplorerView);

    const section = await screen.findByTestId('section-all-projects');
    const heading = within(section).getByRole('heading', { level: 2 });
    expect(heading.textContent).not.toContain('most used');
  });

  it('spaces the by-name suffix and sets the reorder hint in hint style (D5)', async () => {
    render(ProjectExplorerView);

    const section = await screen.findByTestId('section-all-projects');
    const heading = within(section).getByRole('heading', { level: 2 });
    expect(heading.textContent?.trim()).toBe('All projects (by name)');

    const favourites = await screen.findByTestId('section-favourites');
    const hint = favourites.querySelector('.section-hint');
    expect(hint).not.toBeNull();
    expect(hint).toHaveTextContent('Drag a favourite to move it');
    expect(hint).toHaveClass('section-hint');

    const sheet = stylesheetOf(path.resolve(__dirname, 'ProjectExplorerView.svelte'));
    const rule = ruleOf(sheet, '.section-hint');
    expect(rule).toMatch(/font-size:\s*var\(--text-xs\);/);
    expect(rule).toMatch(/font-weight:\s*var\(--weight-regular\);/);
    expect(rule).toMatch(/color:\s*var\(--color-text-muted\);/);
  });

  // Reads the style source: jsdom applies no container query. The widths the rule gives a name are
  // measured in the browser (pm-web-e2e, projects.spec.js).
  it('gives a narrow project row its name on a line of its own, the acts below it (style source)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'ProjectExplorerView.svelte'));
    // The row's own container, not the window: the list column is narrow inside a wide window.
    const narrow = blockOf(sheet, '@container (max-width: 32rem)');
    const grid = ruleOf(narrow, '.project-row :global(.row-link__grid)');
    expect(grid).toMatch(/grid-template-columns:\s*minmax\(0, 1fr\);/);
    expect(grid).toMatch(/grid-template-areas:\s*'main';/);
    const acts = ruleOf(narrow, '.project-row :global(.row-link__acts)');
    expect(acts).toMatch(/grid-area:\s*auto;/);
    expect(acts).toMatch(/grid-column:\s*1 \/ -1;/);
    expect(sheet).not.toMatch(/@media[^{]*\{[^}]*\.project-row/);
  });

  it('gives the narrow project row one order: the name, the facts with the state last, the acts; the address is left out (WR2-149, style source)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'ProjectExplorerView.svelte'));
    const narrow = blockOf(sheet, '@container (max-width: 32rem)');
    // The web address is the first thing a narrow row gives up.
    expect(ruleOf(narrow, '.project-row :global(.row-link__detail)')).toMatch(/display:\s*none;/);
    // The facts start under the name, the state after them: it stands on no line alone.
    const facts = ruleOf(narrow, '.project-row :global(.row-link__tags)');
    expect(facts).toMatch(/justify-content:\s*flex-start;/);
    expect(facts).toMatch(/margin-inline-start:\s*0;/);

    // In the list column beside an open project only the state is left of the facts: it shares the
    // second line with the acts, so the row has two lines and the state no line of its own.
    const column = blockOf(sheet, '@container projects-list (max-width: 320px)');
    expect(ruleOf(column, '.projects-list .project-row :global(.row-link__main)')).toMatch(/display:\s*contents;/);
    const grid = ruleOf(column, '.projects-list .project-row :global(.row-link__grid)');
    expect(grid).toMatch(/grid-template-columns:\s*minmax\(0, 1fr\) auto;/);
    expect(grid).toMatch(/grid-template-areas:\s*'head head'\s*'tags acts';/);
    expect(ruleOf(column, '.projects-list .project-row :global(.row-link__acts)')).toMatch(/grid-area:\s*acts;/);
  });

  it('keeps the star beside the project’s name in the head: the two are one piece that does not part (WR2-335)', async () => {
    runtimeStore.set(
      state({ currentRoute: 'project', selectedProjectId: 'pm-mcp-clients', objectTab: null }),
    );
    render(ProjectExplorerView);

    const star = await screen.findByTestId('project-page-favourite');
    const line = star.closest('.project-page__name-line');
    expect(line).not.toBeNull();
    expect(line).toContainElement(document.getElementById('project-page-title'));

    const sheet = stylesheetOf(path.resolve(__dirname, 'ProjectExplorerView.svelte'));
    const rule = ruleOf(sheet, '.project-page__name-line');
    expect(rule).toMatch(/flex-wrap:\s*nowrap;/);
    expect(rule).toMatch(/min-inline-size:\s*0;/);
    // The name gives way by wrapping, so the star keeps its place on the name's line.
    expect(ruleOf(sheet, '.project-page__title')).toMatch(/overflow-wrap:\s*anywhere;/);
  });

  it('keeps the list off the object’s card and leaves room for the filter’s focus ring (WR2-294, WR2-339, style source)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'ProjectExplorerView.svelte'));
    // The inset of the list and of the object as Decisions has it: together the gap between them,
    // and inside the list the room a focus ring needs in a column that cuts what leaves it.
    expect(ruleOf(sheet, '.projects-list')).toMatch(/padding-inline:\s*var\(--space-2\);/);
    expect(ruleOf(sheet, '.project-page')).toMatch(/margin-inline:\s*var\(--space-2\);/);
  });

  it('draws ended work in the row of running work: kind mark, name, then outcome and time (WR2-342)', async () => {
    runtimeStore.set(
      state({ currentRoute: 'project', selectedProjectId: 'pm-mcp-clients', objectTab: null }),
    );
    vi.spyOn(apiClient, 'getEndedWork').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      page: 1,
      total_pages: 1,
      has_newer: false,
      has_older: false,
      items: [
        {
          id: 'ended-plan-1',
          kind: 'plan',
          title: 'Finished Plan',
          outcome: 'aborted',
          ended_at: '2026-10-15T10:00:00Z',
        },
        {
          id: 'ended-epic-1',
          kind: 'epic',
          title: 'Finished Epic',
          terminal_reason: 'completed',
          ended_at: '2026-10-15T10:00:00Z',
        },
      ],
    });
    render(ProjectExplorerView);

    await fireEvent.click(await screen.findByTestId('project-ended-toggle'));
    const plan = await screen.findByTestId('project-ended-ended-plan-1');
    const epic = screen.getByTestId('project-ended-ended-epic-1');

    // The shared row places the parts, so a narrow row wraps the facts below the name instead of
    // breaking three columns inside their words.
    expect(plan.querySelector('a.row-link__title')).toHaveAttribute('href', '/plans/ended-plan-1');
    expect(epic.querySelector('a.row-link__title')).toHaveAttribute('href', '/epics/ended-epic-1');
    expect(plan.querySelector('.row-link__head [data-kind="plan"]')).not.toBeNull();
    expect(epic.querySelector('.row-link__head [data-kind="epic"]')).not.toBeNull();
    const tags = plan.querySelector('.row-link__tags') as HTMLElement;
    expect(tags.querySelector('.status-label')).toHaveTextContent('aborted by an integrity hold');
    expect(tags.lastElementChild).toHaveClass('project-ended-time');

    const sheet = stylesheetOf(path.resolve(__dirname, 'ProjectExplorerView.svelte'));
    expect(sheet).not.toContain('.ended-row');

    await fireEvent.click(plan.querySelector('a.row-link__title') as HTMLElement);
    // The click opens the plan as it ended, with the outcome the row showed.
    expect(get(runtimeStore).selectedPlanEnded).toMatchObject({
      plan_id: 'ended-plan-1',
      outcome: 'aborted',
    });
  });

  it('keeps the three acts of a project row in the row: the favourite, Add a plan and the row menu', async () => {
    render(ProjectExplorerView);

    const row = await screen.findByTestId('project-row-pm-mcp-clients');
    const acts = row.querySelector('.row-link__acts');
    expect(acts).not.toBeNull();
    expect(within(acts as HTMLElement).getByTestId('star-btn-pm-mcp-clients')).toBeInTheDocument();
    expect(within(acts as HTMLElement).getByTestId('add-plan-pm-mcp-clients')).toBeInTheDocument();
    expect(
      within(acts as HTMLElement).getByRole('button', { name: 'Actions for pm-mcp-clients' }),
    ).toBeInTheDocument();
  });

  it('bounds the explorer’s list column by the shared list-column bound and keeps its fixed state slot', async () => {
    render(ProjectExplorerView);
    await screen.findByTestId('section-all-projects');

    const listColumn = screen.getByTestId('triage-list');
    expect(listColumn.querySelector('.projects-list')).not.toBeNull();

    const sheet = stylesheetOf(path.resolve(__dirname, 'ProjectExplorerView.svelte'));
    const list = ruleOf(sheet, '.projects-list');
    expect(list).toMatch(/min-inline-size:\s*220px;/);
    expect(ruleOf(sheet, '.projects-list--bounded')).toMatch(/max-inline-size:\s*320px;/);
    const narrow = blockOf(sheet, '@container projects-list (max-width: 320px)');
    expect(ruleOf(narrow, '.projects-list :global(.row-link__detail)')).toMatch(/display:\s*none;/);
    // The column never restyles the state slot: the dots of the list keep one edge.
    expect(narrow).not.toContain('.status-label--fixed');
  });

  it('bounds the list column at the maximum while a project page is open', async () => {
    runtimeStore.set(
      state({ currentRoute: 'project', selectedProjectId: 'pm-mcp-clients' }),
    );
    window.history.replaceState(null, '', '/projects/pm-mcp-clients');

    render(ProjectExplorerView);
    await screen.findByTestId('project-page');

    const list = screen.getByTestId('triage-list').querySelector('.projects-list');
    expect(list).toHaveClass('projects-list--bounded');
  });

  /**
   * Takes the stream's callback, so that a test sends an event of the runtime itself.
   *
   * @returns the sender of one event
   */
  function takeEvents(): (event: string) => void {
    let onEvent: ((event: string, data?: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });
    return (event) => onEvent?.(event);
  }

  /** Shows the setup tab of the project the page is on. */
  function onSetupTab(): void {
    runtimeStore.set(
      state({ currentRoute: 'project', selectedProjectId: 'pm-mcp-clients', objectTab: 'setup' }),
    );
  }

  /**
   * @param landing the stored landing
   * @param prefix the stored branch prefix
   * @param revision the revision of the record
   * @returns the setup values of a project with two of them
   */
  function twoValues(landing: string, prefix: string, revision: number) {
    return {
      project_id: 'pm-mcp-clients',
      revision,
      values: [
        {
          aspect: 'landing',
          value: landing,
          origin: 'team',
          choices: ['landing.main', 'landing.files', 'landing.pull-request'],
        },
        { aspect: 'branch_prefix', value: prefix, origin: 'team' },
      ],
    };
  }

  it('shows the ended work whose read was under way when the project was read again (WC-042)', async () => {
    const send = takeEvents();
    const page = await apiClient.getEndedWork('pm-mcp-clients');
    let answer: (value: typeof page) => void = () => {};
    vi.mocked(apiClient.getEndedWork).mockClear();
    vi.mocked(apiClient.getEndedWork).mockImplementationOnce(
      () =>
        new Promise((resolve) => {
          answer = resolve;
        }),
    );
    render(ProjectExplorerView);
    await fireEvent.click(await screen.findByTestId('project-ended-toggle'));
    await waitFor(() => expect(apiClient.getEndedWork).toHaveBeenCalledTimes(1));

    send('project.changed');
    await waitFor(() => expect(apiClient.getProjectDetail).toHaveBeenCalledTimes(2));
    answer(page);

    expect(await screen.findByTestId('project-ended-rows')).toHaveTextContent(
      'Session log and generations',
    );
  });

  it('says that a value was saved when the project was read again meanwhile (WC-042)', async () => {
    const send = takeEvents();
    let answer: (value: { applied: boolean; conflict: boolean; revision: number }) => void =
      () => {};
    vi.mocked(apiClient.saveProjectSettings).mockImplementationOnce(
      () =>
        new Promise((resolve) => {
          answer = resolve;
        }),
    );
    onSetupTab();
    render(ProjectExplorerView);
    await fireEvent.change(await screen.findByTestId('setting-input-landing'), {
      target: { value: 'landing.files' },
    });
    await fireEvent.click(screen.getByTestId('save-setting-landing'));
    await waitFor(() => expect(apiClient.saveProjectSettings).toHaveBeenCalledTimes(1));
    const readsBefore = vi.mocked(apiClient.getProjectDetail).mock.calls.length;

    send('project.changed');
    await waitFor(() =>
      expect(vi.mocked(apiClient.getProjectDetail).mock.calls.length).toBeGreaterThan(readsBefore),
    );
    answer({ applied: true, conflict: false, revision: 8 });

    expect(await screen.findByTestId('setup-notice')).toBeInTheDocument();
  });

  it('keeps the running work on screen while the project is read again, and says quietly that it reads (WC-043)', async () => {
    const send = takeEvents();
    render(ProjectExplorerView);
    const panel = await screen.findByTestId('project-page-work');
    const row = await within(panel).findByText('Fix Relay Transport');
    const loaded = await apiClient.getProjectDetail('pm-mcp-clients');
    let answer: (value: typeof loaded) => void = () => {};
    vi.mocked(apiClient.getProjectDetail).mockImplementationOnce(
      () =>
        new Promise((resolve) => {
          answer = resolve;
        }),
    );
    const cue = screen.getByTestId('project-page-refreshing');
    expect(cue.textContent).toBe('');

    send('project.changed');

    await waitFor(() => expect(cue).toHaveTextContent('Loading the project…'));
    expect(cue).toHaveAttribute('role', 'status');
    // The very row stays: a skeleton in its place would take the focus and an open menu with it.
    expect(row).toBeInTheDocument();
    answer(loaded);
    await waitFor(() => expect(cue.textContent).toBe(''));
    expect(row).toBeInTheDocument();
  });

  it('keeps what was typed into another value when one value is saved (WC-044)', async () => {
    vi.mocked(apiClient.getProjectSettings)
      .mockResolvedValueOnce(twoValues('landing.main', 'feature/', 7))
      .mockResolvedValueOnce(twoValues('landing.files', 'feature/', 8));
    onSetupTab();
    render(ProjectExplorerView);
    await fireEvent.input(await screen.findByTestId('setting-input-branch_prefix'), {
      target: { value: 'fix/' },
    });
    await fireEvent.change(screen.getByTestId('setting-input-landing'), {
      target: { value: 'landing.files' },
    });

    await fireEvent.click(screen.getByTestId('save-setting-landing'));

    expect(await screen.findByTestId('setup-notice')).toBeInTheDocument();
    await waitFor(() => expect(apiClient.getProjectSettings).toHaveBeenCalledTimes(2));
    await tick();
    expect(screen.getByTestId('setting-input-branch_prefix')).toHaveValue('fix/');
    expect(screen.getByTestId('setting-input-landing')).toHaveValue('landing.files');
  });

  it('keeps what was typed into another value when the other client’s value is kept, and reads the values alone (WC-044)', async () => {
    vi.mocked(apiClient.saveProjectSettings).mockResolvedValueOnce({
      applied: false,
      conflict: true,
      revision: 9,
      current_value: 'landing.pull-request',
    });
    vi.mocked(apiClient.getProjectSettings)
      .mockResolvedValueOnce(twoValues('landing.main', 'feature/', 7))
      .mockResolvedValueOnce(twoValues('landing.pull-request', 'feature/', 9));
    onSetupTab();
    render(ProjectExplorerView);
    await fireEvent.input(await screen.findByTestId('setting-input-branch_prefix'), {
      target: { value: 'fix/' },
    });
    await fireEvent.change(screen.getByTestId('setting-input-landing'), {
      target: { value: 'landing.files' },
    });
    await fireEvent.click(screen.getByTestId('save-setting-landing'));
    const conflict = await screen.findByTestId('project-conflict');
    const steps = screen.getByTestId('project-setup-steps');

    await fireEvent.click(within(conflict).getByTestId('project-conflict-keep'));

    await waitFor(() =>
      expect(screen.getByTestId('setting-input-landing')).toHaveValue('landing.pull-request'),
    );
    expect(screen.getByTestId('setting-input-branch_prefix')).toHaveValue('fix/');
    // Only the values were read again: the steps of the setup stand as they stood.
    expect(steps).toBeInTheDocument();
    expect(apiClient.getProjectOnboarding).toHaveBeenCalledTimes(1);
  });

  it('pages the ended work older and newer again, and says the page of pages (WC-045)', async () => {
    const item = (id: string, title: string) => ({
      id,
      kind: 'plan' as const,
      title,
      outcome: 'completed',
      ended_at: '2026-10-15T10:00:00Z',
    });
    vi.mocked(apiClient.getEndedWork).mockImplementation(async (_project, page = 1) => ({
      project_id: 'pm-mcp-clients',
      page,
      total_pages: 2,
      has_newer: page > 1,
      has_older: page < 2,
      items: page === 1 ? [item('newest', 'The newest plan')] : [item('oldest', 'The oldest plan')],
    }));
    render(ProjectExplorerView);
    await fireEvent.click(await screen.findByTestId('project-ended-toggle'));

    expect(await screen.findByTestId('project-ended-page')).toHaveTextContent('page 1 of 2');
    expect(screen.getByTestId('project-ended-newer')).toHaveTextContent('Newer');
    expect(screen.getByTestId('project-ended-newer')).toBeDisabled();
    const list = screen.getByTestId('project-ended-rows');
    await fireEvent.click(screen.getByTestId('project-ended-older'));

    await waitFor(() =>
      expect(screen.getByTestId('project-ended-rows')).toHaveTextContent('The oldest plan'),
    );
    // The list is the same list: an older page takes no skeleton's place.
    expect(screen.getByTestId('project-ended-rows')).toBe(list);
    expect(screen.getByTestId('project-ended-page')).toHaveTextContent('page 2 of 2');
    expect(screen.getByTestId('project-ended-older')).toBeDisabled();
    await fireEvent.click(screen.getByTestId('project-ended-newer'));

    await waitFor(() =>
      expect(screen.getByTestId('project-ended-rows')).toHaveTextContent('The newest plan'),
    );
    expect(apiClient.getEndedWork).toHaveBeenLastCalledWith('pm-mcp-clients', 1);
  });

  it('leaves the page line and the two page acts out of ended work of one page (WC-045)', async () => {
    render(ProjectExplorerView);
    await fireEvent.click(await screen.findByTestId('project-ended-toggle'));
    await screen.findByTestId('project-ended-rows');

    expect(screen.queryByTestId('project-ended-page')).toBeNull();
    expect(screen.queryByTestId('project-ended-older')).toBeNull();
    expect(screen.queryByTestId('project-ended-newer')).toBeNull();
  });

  it('names the tab list by the project and gives each tab the panel it controls (WC-203)', async () => {
    render(ProjectExplorerView);
    await screen.findByTestId('project-page-work');

    expect(screen.getByRole('tablist', { name: 'pm-mcp-clients' })).toBeInTheDocument();
    const tab = screen.getByRole('tab', { name: 'Work' });
    const panel = screen.getByRole('tabpanel', { name: 'Work' });
    expect(tab).toHaveAttribute('aria-controls', panel.id);
    expect(panel).toBe(screen.getByTestId('project-page-work'));

    await fireEvent.click(screen.getByRole('tab', { name: 'Setup' }));

    const setup = await screen.findByRole('tabpanel', { name: 'Setup' });
    expect(screen.getByRole('tab', { name: 'Setup' })).toHaveAttribute('aria-controls', setup.id);
  });

  it('takes the value another client gave on Try again, and keeps no field as typed that was not (review 2.1)', async () => {
    vi.mocked(apiClient.getProjectSettings)
      .mockResolvedValueOnce(twoValues('landing.main', 'feature/', 7))
      .mockRejectedValueOnce(new Error('unreadable'))
      .mockResolvedValueOnce(twoValues('landing.files', 'fix/', 9));
    onSetupTab();
    render(ProjectExplorerView);
    await fireEvent.input(await screen.findByTestId('setting-input-branch_prefix'), {
      target: { value: 'fix/' },
    });
    await fireEvent.click(screen.getByTestId('save-setting-branch_prefix'));

    // The write landed, its read again failed; meanwhile another client changed the landing.
    await fireEvent.click(await screen.findByTestId('setup-refresh-retry'));

    await waitFor(() =>
      expect(screen.getByTestId('setting-input-landing')).toHaveValue('landing.files'),
    );
  });

  it('keeps the line of a read again in the document, in a place of its own before the busy panel (review 2.2, 3.2)', async () => {
    const send = takeEvents();
    render(ProjectExplorerView);
    const panel = await screen.findByTestId('project-page-work');
    await within(panel).findByText('Fix Relay Transport');
    const cue = screen.getByTestId('project-page-refreshing');
    expect(panel.contains(cue)).toBe(false);
    const loaded = await apiClient.getProjectDetail('pm-mcp-clients');
    let answer: (value: typeof loaded) => void = () => {};
    vi.mocked(apiClient.getProjectDetail).mockImplementationOnce(
      () =>
        new Promise((resolve) => {
          answer = resolve;
        }),
    );

    send('project.changed');

    await waitFor(() => expect(panel).toHaveAttribute('aria-busy', 'true'));
    expect(screen.getByTestId('project-page-refreshing')).toBe(cue);
    expect(cue.closest('[aria-busy="true"]')).toBeNull();
    // The line has a place of its own right before the panel, on either tab.
    expect(cue.nextElementSibling).toBe(panel);
    answer(loaded);
    await fireEvent.click(screen.getByRole('tab', { name: 'Setup' }));
    const setup = await screen.findByTestId('project-page-setup');
    expect(screen.getByTestId('project-page-refreshing').nextElementSibling).toBe(setup);
  });

  it('says a failed read again once: the block is the alert, its box is none (review 2.5)', async () => {
    const send = takeEvents();
    render(ProjectExplorerView);
    const panel = await screen.findByTestId('project-page-work');
    await within(panel).findByText('Fix Relay Transport');
    vi.mocked(apiClient.getProjectDetail).mockRejectedValueOnce(new Error('unreadable'));

    send('project.changed');

    const box = await screen.findByTestId('project-page-refresh-error');
    expect(box).not.toHaveAttribute('role');
    expect(within(box).getAllByRole('alert')).toHaveLength(1);
    expect(within(panel).getByText('Fix Relay Transport')).toBeInTheDocument();
  });

  it('keeps the rows when an older page cannot be read, and reads that page on Try again (review 2.5)', async () => {
    const item = (id: string, title: string) => ({
      id,
      kind: 'plan' as const,
      title,
      outcome: 'completed',
      ended_at: '2026-10-15T10:00:00Z',
    });
    const pageOf = (page: number) => ({
      project_id: 'pm-mcp-clients',
      page,
      total_pages: 2,
      has_newer: page > 1,
      has_older: page < 2,
      items: page === 1 ? [item('newest', 'The newest plan')] : [item('oldest', 'The oldest plan')],
    });
    vi.mocked(apiClient.getEndedWork)
      .mockReset()
      .mockResolvedValueOnce(pageOf(1))
      .mockRejectedValueOnce(new Error('unreadable'))
      .mockResolvedValueOnce(pageOf(2));
    render(ProjectExplorerView);
    await fireEvent.click(await screen.findByTestId('project-ended-toggle'));
    await screen.findByTestId('project-ended-rows');

    await fireEvent.click(screen.getByTestId('project-ended-older'));

    const failure = await screen.findByTestId('project-ended-error');
    expect(screen.getByTestId('project-ended-rows')).toHaveTextContent('The newest plan');
    await fireEvent.click(within(failure).getByRole('button', { name: 'Try again' }));

    await waitFor(() =>
      expect(screen.getByTestId('project-ended-rows')).toHaveTextContent('The oldest plan'),
    );
    expect(apiClient.getEndedWork).toHaveBeenLastCalledWith('pm-mcp-clients', 2);
    expect(screen.queryByTestId('project-ended-error')).toBeNull();
  });

  it('lets only the shown tab name a panel: the other one controls nothing that is in the document (review 2.5)', async () => {
    render(ProjectExplorerView);
    await screen.findByTestId('project-page-work');

    expect(screen.getByRole('tab', { name: 'Work' })).toHaveAttribute('aria-controls');
    expect(screen.getByRole('tab', { name: 'Setup' })).not.toHaveAttribute('aria-controls');
  });

  it('gives the kept value its field also when the read after Keep failed and is tried again, and keeps the other edits (bot 1)', async () => {
    vi.mocked(apiClient.saveProjectSettings).mockResolvedValueOnce({
      applied: false,
      conflict: true,
      revision: 9,
      current_value: 'landing.pull-request',
    });
    vi.mocked(apiClient.getProjectSettings)
      .mockResolvedValueOnce(twoValues('landing.main', 'feature/', 7))
      .mockRejectedValueOnce(new Error('unreadable'))
      .mockResolvedValueOnce(twoValues('landing.pull-request', 'feature/', 9));
    onSetupTab();
    render(ProjectExplorerView);
    await fireEvent.input(await screen.findByTestId('setting-input-branch_prefix'), {
      target: { value: 'fix/' },
    });
    await fireEvent.change(screen.getByTestId('setting-input-landing'), {
      target: { value: 'landing.files' },
    });
    await fireEvent.click(screen.getByTestId('save-setting-landing'));
    const conflict = await screen.findByTestId('project-conflict');
    await fireEvent.click(within(conflict).getByTestId('project-conflict-keep'));

    await fireEvent.click(await screen.findByTestId('setup-refresh-retry'));

    // The text the operator gave up is gone from its field; the other field keeps what was typed.
    await waitFor(() =>
      expect(screen.getByTestId('setting-input-landing')).toHaveValue('landing.pull-request'),
    );
    expect(screen.getByTestId('setting-input-branch_prefix')).toHaveValue('fix/');
  });

  /**
   * Gives up the text of one value for the other client's while the read after it fails: saves the
   * value into a conflict and chooses to keep the current one.
   *
   * @param aspect the value
   * @param current the value the other client gave it
   */
  async function keepWithoutReread(aspect: string, current: string): Promise<void> {
    vi.mocked(apiClient.saveProjectSettings).mockResolvedValueOnce({
      applied: false,
      conflict: true,
      revision: 9,
      current_value: current,
    });
    await fireEvent.click(screen.getByTestId(`save-setting-${aspect}`));
    const conflict = await screen.findByTestId('project-conflict');
    await fireEvent.click(within(conflict).getByTestId('project-conflict-keep'));
    await screen.findByTestId('setup-refresh-retry');
  }

  it('owes every settled value its field, not the last one alone, when another value is saved before the read succeeds (bot 1, review 1)', async () => {
    vi.mocked(apiClient.getProjectSettings)
      .mockResolvedValueOnce(twoValues('landing.main', 'feature/', 7))
      .mockRejectedValueOnce(new Error('unreadable'))
      .mockResolvedValueOnce(twoValues('landing.pull-request', 'fix/', 10));
    onSetupTab();
    render(ProjectExplorerView);
    await fireEvent.input(await screen.findByTestId('setting-input-branch_prefix'), {
      target: { value: 'fix/' },
    });
    await fireEvent.change(screen.getByTestId('setting-input-landing'), {
      target: { value: 'landing.files' },
    });
    await keepWithoutReread('landing', 'landing.pull-request');

    await fireEvent.click(screen.getByTestId('save-setting-branch_prefix'));

    // The text given up for landing is not typed again by the save of another value.
    await waitFor(() =>
      expect(screen.getByTestId('setting-input-landing')).toHaveValue('landing.pull-request'),
    );
    expect(screen.getByTestId('setting-input-branch_prefix')).toHaveValue('fix/');
  });

  it('keeps what is typed into a settled value after its read failed: it is a new edit (bot 1, review 2)', async () => {
    vi.mocked(apiClient.getProjectSettings)
      .mockResolvedValueOnce(twoValues('landing.main', 'feature/', 7))
      .mockRejectedValueOnce(new Error('unreadable'))
      .mockResolvedValueOnce(twoValues('landing.main', 'release/', 9));
    onSetupTab();
    render(ProjectExplorerView);
    await fireEvent.input(await screen.findByTestId('setting-input-branch_prefix'), {
      target: { value: 'fix/' },
    });
    await keepWithoutReread('branch_prefix', 'release/');

    await fireEvent.input(screen.getByTestId('setting-input-branch_prefix'), {
      target: { value: 'hotfix/' },
    });
    await fireEvent.click(screen.getByTestId('setup-refresh-retry'));

    await waitFor(() => expect(apiClient.getProjectSettings).toHaveBeenCalledTimes(3));
    await waitFor(() => expect(screen.queryByTestId('setup-refresh-retry')).toBeNull());
    expect(screen.getByTestId('setting-input-branch_prefix')).toHaveValue('hotfix/');
  });

  it('keeps the other edits and the settled value through a Try again that fails as well (bot 1, review 3)', async () => {
    vi.mocked(apiClient.getProjectSettings)
      .mockResolvedValueOnce(twoValues('landing.main', 'feature/', 7))
      .mockRejectedValueOnce(new Error('unreadable'))
      .mockRejectedValueOnce(new Error('unreadable'))
      .mockResolvedValueOnce(twoValues('landing.pull-request', 'feature/', 9));
    onSetupTab();
    render(ProjectExplorerView);
    await fireEvent.input(await screen.findByTestId('setting-input-branch_prefix'), {
      target: { value: 'fix/' },
    });
    await fireEvent.change(screen.getByTestId('setting-input-landing'), {
      target: { value: 'landing.files' },
    });
    await keepWithoutReread('landing', 'landing.pull-request');

    await fireEvent.click(screen.getByTestId('setup-refresh-retry'));
    const unread = await screen.findByTestId('setup-values-unread');
    await fireEvent.click(within(unread).getByRole('button', { name: 'Try again' }));

    expect(await screen.findByTestId('setting-input-landing')).toHaveValue('landing.pull-request');
    expect(screen.getByTestId('setting-input-branch_prefix')).toHaveValue('fix/');
  });

  it('lets the column scroll the project page: the page is not sticky and has no scroll of its own (WR2-153, style source)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'ProjectExplorerView.svelte'));

    expect(sheet).not.toMatch(/position:\s*sticky/);
    expect(sheet).not.toMatch(/100vh/);
    expect(ruleOf(sheet, '.project-page')).not.toMatch(/overflow/);
  });

  describe('the setup tab keeps what was typed (components-fields.adoc, Submitting)', () => {
    /** @returns whether leaving the page now is asked for first */
    function leavingAsks(): boolean {
      const leaving = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(leaving);
      return leaving.defaultPrevented;
    }

    /** Opens the setup tab and types a branch prefix that is not saved. */
    async function typeAPrefix(): Promise<HTMLElement> {
      vi.mocked(apiClient.getProjectSettings).mockResolvedValue(
        twoValues('landing.main', 'feature/', 7),
      );
      onSetupTab();
      render(ProjectExplorerView);
      const field = await screen.findByTestId('setting-input-branch_prefix');
      expect(leavingAsks()).toBe(false);
      await fireEvent.input(field, { target: { value: 'fix/' } });
      return field;
    }

    /** Answers the question on screen. */
    async function answer(choice: 'stay' | 'leave'): Promise<void> {
      await fireEvent.click(
        screen.getByTestId(choice === 'stay' ? 'confirm-dialog-cancel' : 'confirm-dialog-confirm'),
      );
      await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
    }

    it('asks once before the tab is left for the work tab: Stay keeps the tab and the value, Leave goes and asks nothing after it', async () => {
      const field = await typeAPrefix();

      await fireEvent.click(screen.getByRole('tab', { name: 'Work' }));

      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
      await answer('stay');
      expect(get(runtimeStore).objectTab).toBe('setup');
      expect(screen.getByTestId('project-page-setup')).toBeInTheDocument();
      expect(field).toHaveValue('fix/');

      await fireEvent.click(screen.getByRole('tab', { name: 'Work' }));
      await screen.findByTestId('unsaved-changes-dialog');
      await answer('leave');

      expect(await screen.findByTestId('project-page-work')).toBeInTheDocument();
      // What was typed went with the tab: the page that stays holds nothing to ask about.
      await waitFor(() => expect(leavingAsks()).toBe(false));
      navigateTo('projects');
      expect(get(runtimeStore).currentRoute).toBe('projects');
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
    });

    it('shows the stored value again on the tab that was left with a typed one', async () => {
      await typeAPrefix();
      await fireEvent.click(screen.getByRole('tab', { name: 'Work' }));
      await screen.findByTestId('unsaved-changes-dialog');
      await answer('leave');
      await screen.findByTestId('project-page-work');

      await fireEvent.click(screen.getByRole('tab', { name: 'Setup' }));

      expect(await screen.findByTestId('setting-input-branch_prefix')).toHaveValue('feature/');
    });

    it('asks before another project takes the page, and Stay keeps the project and the value', async () => {
      const field = await typeAPrefix();

      pushRoute('project', { projectId: 'pm-mcp-core' });

      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
      await answer('stay');
      expect(get(runtimeStore).selectedProjectId).toBe('pm-mcp-clients');
      expect(field).toHaveValue('fix/');

      pushRoute('project', { projectId: 'pm-mcp-core' });
      await screen.findByTestId('unsaved-changes-dialog');
      await answer('leave');
      expect(get(runtimeStore).selectedProjectId).toBe('pm-mcp-core');
      await waitFor(() => expect(leavingAsks()).toBe(false));
    });

    it('asks before the app leaves the page, and Stay keeps the route and the value', async () => {
      const field = await typeAPrefix();

      navigateTo('projects');

      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
      await answer('stay');
      expect(get(runtimeStore).currentRoute).toBe('project');
      expect(get(runtimeStore).objectTab).toBe('setup');
      expect(field).toHaveValue('fix/');
      expect(leavingAsks()).toBe(true);
    });

    it('asks nothing once the typed value is saved', async () => {
      await typeAPrefix();
      vi.mocked(apiClient.getProjectSettings).mockResolvedValue(
        twoValues('landing.main', 'fix/', 8),
      );
      await waitFor(() => expect(leavingAsks()).toBe(true));

      await fireEvent.click(screen.getByTestId('save-setting-branch_prefix'));
      expect(await screen.findByTestId('setup-notice')).toBeInTheDocument();
      await waitFor(() => expect(leavingAsks()).toBe(false));

      await fireEvent.click(screen.getByRole('tab', { name: 'Work' }));

      expect(await screen.findByTestId('project-page-work')).toBeInTheDocument();
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
    });

    it('still asks about a typed value whose save failed', async () => {
      await typeAPrefix();
      vi.mocked(apiClient.saveProjectSettings).mockRejectedValue(new Error('boom'));

      await fireEvent.click(screen.getByTestId('save-setting-branch_prefix'));

      expect(await screen.findByTestId('setup-update-error')).toBeInTheDocument();
      expect(leavingAsks()).toBe(true);
    });

    it('asks nothing when the project is unenrolled from the tab that holds a typed value: the page leaves by its own act', async () => {
      await typeAPrefix();
      vi.spyOn(apiClient, 'unenrolProject').mockResolvedValue();

      await fireEvent.click(screen.getByTestId('setup-unenrol-btn'));
      const question = await screen.findByTestId('unenrol-modal');
      await fireEvent.click(within(question).getByTestId('confirm-dialog-confirm'));

      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('projects'));
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
    });

    it('takes no input into a value while its save runs, and none is lost to the answer', async () => {
      const field = await typeAPrefix();
      let land: (value: {
        applied: boolean;
        conflict: boolean;
        revision: number;
      }) => void = () => {};
      vi.mocked(apiClient.saveProjectSettings).mockImplementation(
        () =>
          new Promise((resolve) => {
            land = resolve;
          }),
      );
      vi.mocked(apiClient.getProjectSettings).mockResolvedValue(
        twoValues('landing.main', 'fix/', 8),
      );

      await fireEvent.click(screen.getByTestId('save-setting-branch_prefix'));

      await waitFor(() => expect(field).toHaveAttribute('readonly'));
      // The other value has its own Save and stays open meanwhile.
      expect(screen.getByTestId('setting-input-landing')).not.toBeDisabled();
      land({ applied: true, conflict: false, revision: 8 });
      await waitFor(() => expect(field).not.toHaveAttribute('readonly'));
      expect(field).toHaveValue('fix/');
    });

    it('holds the value of the project that saves it only: another project’s field of that name stays open, and the answer frees none of its saves', async () => {
      await typeAPrefix();
      let land: (value: {
        applied: boolean;
        conflict: boolean;
        revision: number;
      }) => void = () => {};
      const save = vi
        .mocked(apiClient.saveProjectSettings)
        .mockImplementationOnce(() => new Promise((resolve) => (land = resolve)))
        .mockReturnValue(new Promise(() => {}));
      await fireEvent.click(screen.getByTestId('save-setting-branch_prefix'));
      await waitFor(() =>
        expect(screen.getByTestId('setting-input-branch_prefix')).toHaveAttribute('readonly'),
      );

      // The person leaves for another project while the save of the first one is under way.
      pushRoute('project', { projectId: 'plan-marshall' });
      await screen.findByTestId('unsaved-changes-dialog');
      await answer('leave');
      await waitFor(() => expect(get(runtimeStore).selectedProjectId).toBe('plan-marshall'));
      await fireEvent.click(await screen.findByRole('tab', { name: 'Setup' }));

      const other = await screen.findByTestId('setting-input-branch_prefix');
      await waitFor(() => expect(other).toHaveValue('feature/'));
      expect(other).not.toHaveAttribute('readonly');
      await fireEvent.input(other, { target: { value: 'task/' } });
      await fireEvent.click(screen.getByTestId('save-setting-branch_prefix'));
      await waitFor(() => expect(save).toHaveBeenCalledTimes(2));
      expect(save).toHaveBeenLastCalledWith('plan-marshall', 'branch_prefix', 'task/', 7);
      await waitFor(() => expect(other).toHaveAttribute('readonly'));

      // The first project's save is answered: the save of the project shown now still runs.
      land({ applied: true, conflict: false, revision: 8 });
      await actSettled(save.mock.results[0]?.value);

      expect(other).toHaveAttribute('readonly');
    });

    it('holds the field still while its conflict card stands, so no act on the card replaces typed text', async () => {
      vi.mocked(apiClient.getProjectSettings).mockResolvedValue(
        twoValues('landing.main', 'feature/', 7),
      );
      const save = vi
        .mocked(apiClient.saveProjectSettings)
        .mockResolvedValueOnce({
          applied: false,
          conflict: true,
          revision: 8,
          current_value: 'other/',
        })
        .mockResolvedValue({ applied: true, conflict: false, revision: 9 });
      onSetupTab();
      render(ProjectExplorerView);
      const field = await screen.findByTestId('setting-input-branch_prefix');
      await fireEvent.input(field, { target: { value: 'fix/' } });
      await fireEvent.click(screen.getByTestId('save-setting-branch_prefix'));
      const conflict = await screen.findByTestId('project-conflict');
      expect(field).toHaveAttribute('readonly');

      await fireEvent.input(field, { target: { value: 'typed while conflicted/' } });

      await fireEvent.click(within(conflict).getByTestId('project-conflict-apply'));
      await waitFor(() =>
        expect(save).toHaveBeenLastCalledWith('pm-mcp-clients', 'branch_prefix', 'fix/', 8),
      );
    });

    it('never puts an older read of the values back when a later read answered first', async () => {
      vi.mocked(apiClient.getProjectSettings).mockResolvedValue(
        twoValues('landing.main', 'feature/', 7),
      );
      let answerOlder: (value: ReturnType<typeof twoValues>) => void = () => {};
      let answerNewer: (value: ReturnType<typeof twoValues>) => void = () => {};
      const older = new Promise<ReturnType<typeof twoValues>>((resolve) => {
        answerOlder = resolve;
      });
      const newer = new Promise<ReturnType<typeof twoValues>>((resolve) => {
        answerNewer = resolve;
      });
      vi.mocked(apiClient.saveProjectSettings).mockResolvedValue({
        applied: true,
        conflict: false,
        revision: 8,
      });
      onSetupTab();
      render(ProjectExplorerView);
      const field = await screen.findByTestId('setting-input-branch_prefix');
      vi.mocked(apiClient.getProjectSettings)
        .mockReturnValueOnce(older)
        .mockReturnValueOnce(newer);
      await fireEvent.input(field, { target: { value: 'fix/' } });
      await fireEvent.click(screen.getByTestId('save-setting-branch_prefix'));
      await waitFor(() => expect(apiClient.getProjectSettings).toHaveBeenCalledTimes(2));

      await fireEvent.change(screen.getByTestId('setting-input-landing'), {
        target: { value: 'landing.files' },
      });
      await fireEvent.click(screen.getByTestId('save-setting-landing'));
      await waitFor(() => expect(apiClient.getProjectSettings).toHaveBeenCalledTimes(3));
      answerNewer(twoValues('landing.files', 'newer/', 9));
      await waitFor(() => expect(field).toHaveValue('newer/'));

      answerOlder(twoValues('landing.main', 'older/', 8));
      await actSettled(older);
      expect(field).toHaveValue('newer/');
    });

    it('asks nothing about a typed value of a project that is gone from the list', async () => {
      let onEvent: ((event: string, data?: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback as (event: string, data?: unknown) => void;
        return () => {};
      });
      await typeAPrefix();
      expect(leavingAsks()).toBe(true);
      vi.mocked(apiClient.getProjectExplorer).mockResolvedValue({
        favourites: [],
        recent: [],
        all_projects: [],
        being_added: [],
      });

      onEvent?.('project.changed', { project_id: 'pm-mcp-clients' });

      await waitFor(() =>
        expect(screen.getByTestId('project-page-not-found')).toBeInTheDocument(),
      );
      expect(leavingAsks()).toBe(false);
    });

    it('holds a choice still while its save runs', async () => {
      vi.mocked(apiClient.getProjectSettings).mockResolvedValue(
        twoValues('landing.main', 'feature/', 7),
      );
      onSetupTab();
      render(ProjectExplorerView);
      const choice = await screen.findByTestId('setting-input-landing');
      await fireEvent.change(choice, { target: { value: 'landing.files' } });
      vi.mocked(apiClient.saveProjectSettings).mockReturnValue(new Promise(() => {}));

      await fireEvent.click(screen.getByTestId('save-setting-landing'));

      await waitFor(() => expect(choice).toBeDisabled());
    });

    it('keeps a value typed back to the one it was read with as typed: a read brings no other value over it', async () => {
      vi.mocked(apiClient.getProjectSettings)
        .mockResolvedValueOnce(twoValues('landing.main', 'feature/', 7))
        // Another client changed the branch prefix meanwhile.
        .mockResolvedValue(twoValues('landing.files', 'release/', 8));
      onSetupTab();
      render(ProjectExplorerView);
      const field = await screen.findByTestId('setting-input-branch_prefix');
      await fireEvent.input(field, { target: { value: 'fix/' } });
      await fireEvent.input(field, { target: { value: 'feature/' } });
      await fireEvent.change(screen.getByTestId('setting-input-landing'), {
        target: { value: 'landing.files' },
      });

      await fireEvent.click(screen.getByTestId('save-setting-landing'));
      expect(await screen.findByTestId('setup-notice')).toBeInTheDocument();
      await waitFor(() => expect(apiClient.getProjectSettings).toHaveBeenCalledTimes(2));
      await actSettled(vi.mocked(apiClient.getProjectSettings).mock.results[1]?.value);

      expect(field).toHaveValue('feature/');
      // It is still text the person typed and did not save.
      expect(leavingAsks()).toBe(true);
    });
  });

  describe('the identity marks', () => {
    /** The explorer with a mark on the open project and none on `pm-mcp-core`. */
    function explorerWithMarks(): ProjectExplorer {
      const marked = (project: ProjectExplorer['all_projects'][number]) =>
        project.project_id === 'pm-mcp-clients'
          ? { ...project, mark: { letters: 'CL', colour: 'indigo' } }
          : project;
      return {
        ...mockExplorer,
        favourites: mockExplorer.favourites.map(marked),
        recent: mockExplorer.recent.map(marked),
        all_projects: mockExplorer.all_projects.map(marked),
      };
    }

    /** Answers the project's own record with its mark and two epics, one of them without a mark. */
    function arrangeMarks(): void {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(explorerWithMarks());
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        mark: { letters: 'CL', colour: 'indigo' },
        plans: [],
        epics: [
          {
            epic_id: 'relay-hardening',
            title: 'Relay Hardening',
            running_plans_count: 1,
            staged_plans_count: 0,
            plans: [],
            mark: { letters: 'RH', colour: 'tone:1' },
          },
          {
            epic_id: 'terminal-chat',
            title: 'Terminal chat',
            running_plans_count: 0,
            staged_plans_count: 1,
            plans: [],
          },
        ],
        alongside_landings: [],
      });
    }

    it('draws the mark of a project in its row, and the kind icon for a project without one', async () => {
      arrangeMarks();

      render(ProjectExplorerView);

      const marked = (await screen.findAllByTestId('project-row-pm-mcp-clients'))[0];
      const tile = marked.querySelector('.identity-mark') as HTMLElement;
      expect(tile).toHaveAttribute('title', 'CL');
      expect(tile).toHaveAttribute('data-hue', 'indigo');
      // The name follows the mark, so the letters are not read before it.
      expect(tile).toHaveAttribute('aria-hidden', 'true');
      expect(marked.querySelector('.kind-mark')).toBeNull();
      const unmarked = (await screen.findAllByTestId('project-row-pm-mcp-core'))[0];
      expect(unmarked.querySelector('.identity-mark')).toBeNull();
      expect(unmarked.querySelector('.kind-mark')).not.toBeNull();
    });

    it('draws the mark at 24 px in the head of the page and keeps the word project', async () => {
      arrangeMarks();

      render(ProjectExplorerView);

      const page = await screen.findByTestId('project-page');
      const identity = page.querySelector('.project-page__identity') as HTMLElement;
      await waitFor(() => expect(identity.querySelector('.identity-mark')).not.toBeNull());
      const tile = identity.querySelector('.identity-mark') as HTMLElement;
      expect(tile).toHaveAttribute('data-size', '24');
      expect(tile).toHaveAttribute('title', 'CL');
      expect(identity.querySelector('.subject-mark__word')).toHaveTextContent('project');
      expect(identity.querySelector('.subject-mark__word')).not.toHaveClass('sr-only');
    });

    it('draws an epic’s stacked mark over the project’s tile in its row, and the kind icon without one', async () => {
      arrangeMarks();

      render(ProjectExplorerView);

      const rows = await screen.findByTestId('project-page-work');
      const marked = (await within(rows).findByText('Relay Hardening')).closest('li') as HTMLElement;
      const stack = marked.querySelector('.epic-mark') as HTMLElement;
      expect(stack).toHaveAttribute('title', 'RH');
      expect(stack.getAttribute('style')).toContain('--identity-back-fill: var(--color-id-indigo);');
      expect(stack.getAttribute('style')).toContain('--identity-fill: var(--color-id-indigo-tone-1);');
      const unmarked = within(rows).getByText('Terminal chat').closest('li') as HTMLElement;
      expect(unmarked.querySelector('.epic-mark')).toBeNull();
      expect(unmarked.querySelector('.kind-mark')).not.toBeNull();
    });

    it('publishes the mark of the open project for the trail and the tab’s icon', async () => {
      arrangeMarks();

      render(ProjectExplorerView);

      await waitFor(() =>
        expect(get(runtimeStore).currentProjectMark).toEqual({
          projectId: 'pm-mcp-clients',
          mark: { letters: 'CL', colour: 'indigo' },
        }),
      );
    });

    it('publishes that a project without a mark has none', async () => {
      runtimeStore.update((held) => ({
        ...held,
        currentProjectMark: { projectId: 'other', mark: { letters: 'XX', colour: 'rust' } },
      }));

      render(ProjectExplorerView);

      await waitFor(() =>
        expect(get(runtimeStore).currentProjectMark).toEqual({
          projectId: 'pm-mcp-clients',
          mark: null,
        }),
      );
    });

    it.each([...IDENTITY_MARK_EVENTS])(
      'reads the list and the page again when %s arrives',
      async (name) => {
        arrangeMarks();
        let onEvent: ((event: string, data?: unknown) => void) | undefined;
        vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
          onEvent = callback as (event: string, data?: unknown) => void;
          return () => {};
        });
        render(ProjectExplorerView);
        await screen.findByTestId('project-page');
        await waitFor(() => expect(apiClient.getProjectDetail).toHaveBeenCalledTimes(1));
        const explorerReads = vi.mocked(apiClient.getProjectExplorer).mock.calls.length;

        onEvent?.(name, { project_id: 'pm-mcp-clients' });

        await waitFor(() => expect(apiClient.getProjectDetail).toHaveBeenCalledTimes(2));
        expect(apiClient.getProjectExplorer).toHaveBeenCalledTimes(explorerReads + 1);
      },
    );

    it('keeps the mark’s fields, with what was chosen in them, when a read again of the project fails', async () => {
      arrangeMarks();
      let onEvent: ((event: string, data: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback as (event: string, data: unknown) => void;
        return () => {};
      });
      runtimeStore.update((held) => ({ ...held, objectTab: 'setup' }));
      render(ProjectExplorerView);
      const section = await screen.findByTestId('project-mark-section');
      await within(section).findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.click(within(section).getByRole('radio', { name: 'Rust' }));
      const reads = vi.mocked(apiClient.getProjectDetail).mock.calls.length;
      vi.mocked(apiClient.getProjectDetail).mockRejectedValue(new Error('offline'));

      // The mark of an epic changed somewhere: the project is read again, and the read fails.
      onEvent?.('epic.mark_changed', { epic_id: 'relay-hardening' });
      await waitFor(() =>
        expect(vi.mocked(apiClient.getProjectDetail).mock.calls.length).toBeGreaterThan(reads),
      );
      await waitFor(() =>
        expect(vi.mocked(apiClient.getProjectDetail).mock.results.at(-1)?.type).toBe('return'),
      );
      await vi.mocked(apiClient.getProjectDetail).mock.results.at(-1)?.value.catch(() => undefined);
      await tick();

      expect(screen.getByTestId('project-mark-section')).toBeInTheDocument();
      expect(
        within(screen.getByTestId('project-mark-section')).getByRole('radio', { name: 'Rust' }),
      ).toBeChecked();

      // The failure is said beside the fields, with the act that reads once more.
      const unread = screen.getByTestId('project-mark-unread');
      arrangeMarks();
      await fireEvent.click(within(unread).getByRole('button', { name: 'Try again' }));

      await waitFor(() => expect(screen.queryByTestId('project-mark-unread')).toBeNull());
      expect(
        within(screen.getByTestId('project-mark-section')).getByRole('radio', { name: 'Rust' }),
      ).toBeChecked();
    });

    it('offers the mark’s fields in the setup tab on the mark the project holds, and applies a change', async () => {
      arrangeMarks();
      const setMark = vi
        .spyOn(apiClient, 'setProjectMark')
        .mockResolvedValue({ mark: { letters: 'CL', colour: 'rust', glyph: 'kite' } });
      runtimeStore.update((held) => ({ ...held, objectTab: 'setup' }));

      render(ProjectExplorerView);

      const section = await screen.findByTestId('project-mark-section');
      expect(within(section).getByRole('heading', { name: 'Identity mark' })).toBeInTheDocument();
      expect(within(section).getByRole('textbox', { name: 'Letters' })).toHaveValue('CL');
      expect(within(section).getByRole('radio', { name: 'Indigo' })).toBeChecked();
      await within(section).findByRole('radio', { name: 'Lagoon (proposed)' });
      expect(apiClient.getIdentityMarkProposal).toHaveBeenCalledWith('pm-mcp-clients', undefined);

      await fireEvent.click(within(section).getByRole('radio', { name: 'Glyph' }));
      await fireEvent.click(within(section).getByRole('radio', { name: 'Kite' }));
      await fireEvent.click(within(section).getByRole('radio', { name: 'Rust' }));
      await fireEvent.click(screen.getByTestId('project-mark-editor-save'));

      await waitFor(() =>
        expect(setMark).toHaveBeenCalledWith('pm-mcp-clients', {
          letters: 'CL',
          colour: 'rust',
          glyph: 'kite',
        }),
      );
      expect(await within(section).findByText('The mark is saved.')).toBeInTheDocument();
      // The mark is no value of the settings record: no setting is saved with it.
      expect(apiClient.saveProjectSettings).not.toHaveBeenCalled();
    });

    it('refuses a pair in use in the setup tab with its holder and the free pairs', async () => {
      arrangeMarks();
      vi.spyOn(apiClient, 'setProjectMark').mockRejectedValue(
        Object.assign(new Error('identity_mark_in_use'), {
          status: 409,
          body: {
            error: 'identity_mark_in_use',
            holder: 'pm-mcp-core',
            pair: 'CR',
            free_pairs: ['CI', 'CN', 'C2'],
          },
        }),
      );
      runtimeStore.update((held) => ({ ...held, objectTab: 'setup' }));
      render(ProjectExplorerView);
      const section = await screen.findByTestId('project-mark-section');
      await within(section).findByRole('radio', { name: 'Lagoon (proposed)' });

      await fireEvent.input(within(section).getByRole('textbox', { name: 'Letters' }), {
        target: { value: 'cr' },
      });
      await fireEvent.click(screen.getByTestId('project-mark-editor-save'));

      expect(await within(section).findByRole('alert')).toHaveTextContent(
        'pm-mcp-core uses CR. Free pairs: CI, CN, C2.',
      );
    });

    it('asks before a changed mark is lost with its tab: Stay keeps the tab and the mark, and a saved mark asks nothing', async () => {
      arrangeMarks();
      vi.spyOn(apiClient, 'setProjectMark').mockResolvedValue({
        mark: { letters: 'CL', colour: 'rust' },
      });
      runtimeStore.update((held) => ({ ...held, objectTab: 'setup' }));
      render(ProjectExplorerView);
      const section = await screen.findByTestId('project-mark-section');
      // The proposal the fields read is no change of the person.
      await within(section).findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.click(screen.getByRole('tab', { name: 'Work' }));
      expect(await screen.findByTestId('project-page-work')).toBeInTheDocument();
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
      await fireEvent.click(screen.getByRole('tab', { name: 'Setup' }));
      const again = await screen.findByTestId('project-mark-section');
      await within(again).findByRole('radio', { name: 'Lagoon (proposed)' });

      await fireEvent.click(within(again).getByRole('radio', { name: 'Rust' }));
      await fireEvent.click(screen.getByRole('tab', { name: 'Work' }));

      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
      await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));
      await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      expect(get(runtimeStore).objectTab).toBe('setup');
      expect(
        within(screen.getByTestId('project-mark-section')).getByRole('radio', { name: 'Rust' }),
      ).toBeChecked();

      await fireEvent.click(screen.getByTestId('project-mark-editor-save'));
      expect(await screen.findByText('The mark is saved.')).toBeInTheDocument();
      await fireEvent.click(screen.getByRole('tab', { name: 'Work' }));

      expect(await screen.findByTestId('project-page-work')).toBeInTheDocument();
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
    });

    it('still asks about a mark changed in the tab opened again when the save of the tab left before is answered', async () => {
      arrangeMarks();
      let saved: (answer: { mark: { letters: string; colour: string } }) => void = () => {};
      const set = vi.spyOn(apiClient, 'setProjectMark').mockReturnValue(
        new Promise((resolve) => {
          saved = resolve;
        }),
      );
      runtimeStore.update((held) => ({ ...held, objectTab: 'setup' }));
      render(ProjectExplorerView);
      const section = await screen.findByTestId('project-mark-section');
      await within(section).findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.click(within(section).getByRole('radio', { name: 'Rust' }));
      await fireEvent.click(screen.getByTestId('project-mark-editor-save'));
      await waitFor(() => expect(set).toHaveBeenCalledTimes(1));
      // The person leaves the tab while the save is under way, and comes back to change the mark.
      await fireEvent.click(screen.getByRole('tab', { name: 'Work' }));
      await screen.findByTestId('unsaved-changes-dialog');
      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
      expect(await screen.findByTestId('project-page-work')).toBeInTheDocument();
      await fireEvent.click(screen.getByRole('tab', { name: 'Setup' }));
      const again = await screen.findByTestId('project-mark-section');
      await within(again).findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.click(within(again).getByRole('radio', { name: 'Moss' }));

      saved({ mark: { letters: 'CL', colour: 'rust' } });
      await actSettled(set.mock.results[0]?.value);

      // The answer is the one of the editor that went: the mark changed here is still unsaved.
      await fireEvent.click(screen.getByRole('tab', { name: 'Work' }));
      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
    });

    it('asks nothing about a changed mark another client replaced, whose fields follow it', async () => {
      arrangeMarks();
      let onEvent: ((event: string, data?: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback as (event: string, data?: unknown) => void;
        return () => {};
      });
      runtimeStore.update((held) => ({ ...held, objectTab: 'setup' }));
      const leavingAsks = (): boolean => {
        const leaving = new Event('beforeunload', { cancelable: true });
        window.dispatchEvent(leaving);
        return leaving.defaultPrevented;
      };
      render(ProjectExplorerView);
      const section = await screen.findByTestId('project-mark-section');
      await within(section).findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.click(within(section).getByRole('radio', { name: 'Rust' }));
      expect(leavingAsks()).toBe(true);

      vi.mocked(apiClient.getProjectDetail).mockResolvedValue({
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        mark: { letters: 'CL', colour: 'pine' },
        plans: [],
        epics: [],
        alongside_landings: [],
      });
      onEvent?.('project.mark_changed', { project_id: 'pm-mcp-clients' });

      await waitFor(() =>
        expect(within(section).getByRole('radio', { name: 'Pine' })).toBeChecked(),
      );
      await waitFor(() => expect(leavingAsks()).toBe(false));
    });

    it('asks nothing about a changed mark whose fields went with the release of the project', async () => {
      arrangeMarks();
      const leavingAsks = (): boolean => {
        const leaving = new Event('beforeunload', { cancelable: true });
        window.dispatchEvent(leaving);
        return leaving.defaultPrevented;
      };
      runtimeStore.update((held) => ({ ...held, objectTab: 'setup' }));
      render(ProjectExplorerView);
      const section = await screen.findByTestId('project-mark-section');
      await within(section).findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.click(within(section).getByRole('radio', { name: 'Rust' }));
      expect(leavingAsks()).toBe(true);
      vi.spyOn(apiClient, 'releaseProject').mockResolvedValue({
        project_id: 'pm-mcp-clients',
        plans_ended_count: 0,
        epics_ended_count: 0,
        entries_deleted_count: 0,
        released_at: '2026-10-17T10:00:00Z',
      });
      const marks = explorerWithMarks();
      const released = (project: ProjectExplorer['all_projects'][number]) =>
        project.project_id === 'pm-mcp-clients' ? { ...project, is_released: true } : project;
      vi.mocked(apiClient.getProjectExplorer).mockResolvedValue({
        ...marks,
        favourites: marks.favourites.map(released),
        recent: marks.recent.map(released),
        all_projects: marks.all_projects.map(released),
      });

      await fireEvent.click(screen.getByTestId('setup-release-btn'));
      const question = await screen.findByTestId('release-modal');
      await fireEvent.input(screen.getByTestId('release-reason-input'), {
        target: { value: 'archived' },
      });
      await fireEvent.click(within(question).getByTestId('confirm-dialog-confirm'));

      // A released project offers no mark to save: the change went with its fields.
      await waitFor(() => expect(screen.queryByTestId('project-mark-section')).toBeNull());
      expect(leavingAsks()).toBe(false);
      await fireEvent.click(screen.getByRole('tab', { name: 'Work' }));
      expect(await screen.findByTestId('project-page-work')).toBeInTheDocument();
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
    });
  });
});
