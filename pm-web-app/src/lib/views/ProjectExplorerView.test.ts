import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import path from 'node:path';
import { get } from 'svelte/store';
import { render, screen, fireEvent, waitFor, within, cleanup } from '@testing-library/svelte';
import ProjectExplorerView from './ProjectExplorerView.svelte';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type ProjectExplorer, type WorkflowUnit } from '../api/client';
import { ClientError } from '../api/errors';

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

    await fireEvent.click(await screen.findByTestId('abandon-onboarding-btn'));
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

  it('refuses an unenrol while work runs, with the way out', async () => {
    vi.spyOn(apiClient, 'unenrolProject').mockRejectedValue(new Error('scope_active'));

    render(ProjectExplorerView);

    const row = await screen.findByTestId('project-row-pm-mcp-clients');
    await fireEvent.click(
      within(row).getByRole('button', { name: 'Actions for pm-mcp-clients' }),
    );
    await fireEvent.click(await screen.findByTestId('action-unenrol'));
    const modal = await screen.findByTestId('unenrol-modal');
    await fireEvent.click(within(modal).getByTestId('confirm-dialog-confirm'));

    const banner = await screen.findByTestId('unenrol-error-banner');
    expect(banner).toHaveTextContent('cannot be unenrolled while work runs');
    expect(banner).toHaveTextContent('release the project');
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
    expect(narrow).not.toContain('.status-label--fixed');
    expect(narrow).not.toContain('row-link__tags');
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
});
