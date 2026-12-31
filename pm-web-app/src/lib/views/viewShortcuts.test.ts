import { describe, it, expect, vi, beforeEach } from 'vitest';
import { get } from 'svelte/store';
import { render, screen, fireEvent, waitFor } from '@testing-library/svelte';
import OverviewView from './OverviewView.svelte';
import ProjectExplorerView from './ProjectExplorerView.svelte';
import ReportsView from './ReportsView.svelte';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import {
  apiClient,
  type EndedWorkPage,
  type ProjectDetailResponse,
  type ProjectOverviewResponse,
  type ReportItem,
  type ReportsPage,
} from '../api/client';

/**
 * The keys a view binds for itself, pressed on the real view. Each test renders the view, presses
 * the key on the page and asserts what a person then sees, so a binding that is removed from the
 * view leaves its test red.
 */

/**
 * @param route the route the app shows
 * @returns the state of a paired, onboarded machine on that route
 */
function onRoute(route: 'overview' | 'projects' | 'reports') {
  return makeRuntimeState({
    isInitialized: true,
    isPaired: true,
    isOnboarded: true,
    machineName: 'local-machine',
    currentRoute: route,
  });
}

/**
 * Presses a key on the page itself, where a press lands while no control holds the focus.
 *
 * @param key the key
 * @param modifiers the modifiers held with it
 */
async function press(key: string, modifiers: { altKey?: boolean } = {}): Promise<void> {
  await fireEvent.keyDown(document.body, { key, ...modifiers });
}

beforeEach(() => {
  localStorage.clear();
  currentLocale.set('en');
  messagesStore.set(loadMessages('en'));
  vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
});

describe('the Projects lens', () => {
  beforeEach(() => {
    window.history.replaceState(null, '', '/projects');
    runtimeStore.set(onRoute('projects'));
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [],
      being_added: [],
    });
  });

  it('opens the setup of a new project on c, as its Add button does', async () => {
    render(ProjectExplorerView);
    await screen.findByTestId('add-project-btn');
    expect(get(runtimeStore).currentRoute).toBe('projects');

    await press('c');

    expect(get(runtimeStore).currentRoute).toBe('project-onboarding');
    expect(get(runtimeStore).selectedOnboardingId).toBeNull();
    expect(window.location.pathname).toBe('/projects/onboarding');
  });

  it('opens the same setup from the Add button', async () => {
    render(ProjectExplorerView);

    await fireEvent.click(await screen.findByTestId('add-project-btn'));

    expect(get(runtimeStore).currentRoute).toBe('project-onboarding');
    expect(window.location.pathname).toBe('/projects/onboarding');
  });
});

describe('the Running work lens', () => {
  const projects: ProjectOverviewResponse = {
    projects: [
      {
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        active_plans_count: 0,
        active_epics_count: 0,
        needs_operator_count: 0,
        needs_operator_summary: null,
        setup_needs_operator: false,
        last_activity_at: '2026-10-16T15:36:00Z',
      },
    ],
  };

  const detail: ProjectDetailResponse = {
    project_id: 'pm-mcp-clients',
    display_name: 'pm-mcp-clients',
    plans: [],
    epics: [],
    alongside_landings: [],
  };

  /** The newest page of ended work: an older page follows it. */
  const newestPage: EndedWorkPage = {
    project_id: 'pm-mcp-clients',
    page: 1,
    total_pages: 2,
    has_newer: false,
    has_older: true,
    items: [
      {
        id: 'pln-relay-drops',
        kind: 'plan',
        title: 'Relay drops events on reconnect',
        outcome: 'merged',
        ended_at: '2026-10-14T10:00:00Z',
      },
    ],
  };

  /** The older page: the newest one stands before it. */
  const olderPage: EndedWorkPage = {
    project_id: 'pm-mcp-clients',
    page: 2,
    total_pages: 2,
    has_newer: true,
    has_older: false,
    items: [
      {
        id: 'pln-bootstrap',
        kind: 'plan',
        title: 'Bootstrap of the client',
        outcome: 'merged',
        ended_at: '2026-10-02T10:00:00Z',
      },
    ],
  };

  beforeEach(() => {
    window.history.replaceState(null, '', '/overview');
    runtimeStore.set(onRoute('overview'));
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue(projects);
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(detail);
    vi.spyOn(apiClient, 'getEndedWork').mockImplementation(async (_project, page) =>
      page === 2 ? olderPage : newestPage,
    );
  });

  /** Renders the lens with the ended work of its project shown, on the newest page. */
  async function renderEndedWork(): Promise<void> {
    render(OverviewView);
    await fireEvent.click(await screen.findByText('Ended work'));
    await screen.findByText('Relay drops events on reconnect');
  }

  it('shows the older page of ended work on Alt+PageDown', async () => {
    await renderEndedWork();

    await press('PageDown', { altKey: true });

    expect(await screen.findByText('Bootstrap of the client')).toBeInTheDocument();
    expect(screen.queryByText('Relay drops events on reconnect')).toBeNull();
    expect(apiClient.getEndedWork).toHaveBeenLastCalledWith('pm-mcp-clients', 2);
  });

  it('returns to the newer page of ended work on Alt+PageUp', async () => {
    await renderEndedWork();
    await fireEvent.click(screen.getByRole('button', { name: 'Older' }));
    await screen.findByText('Bootstrap of the client');

    await press('PageUp', { altKey: true });

    expect(await screen.findByText('Relay drops events on reconnect')).toBeInTheDocument();
    expect(screen.queryByText('Bootstrap of the client')).toBeNull();
    expect(apiClient.getEndedWork).toHaveBeenLastCalledWith('pm-mcp-clients', 1);
  });

  it('leaves the page alone on Alt+PageUp while the newest page is shown', async () => {
    await renderEndedWork();
    const reads = vi.mocked(apiClient.getEndedWork).mock.calls.length;

    await press('PageUp', { altKey: true });

    expect(apiClient.getEndedWork).toHaveBeenCalledTimes(reads);
    expect(screen.getByText('Relay drops events on reconnect')).toBeInTheDocument();
  });
});

describe('the Reports lens', () => {
  /**
   * @param id the report's id
   * @param subject the line the list shows for it
   * @returns an unread report of a plan that ended
   */
  function report(id: string, subject: string): ReportItem {
    return {
      id,
      from: { project: 'pm-mcp-clients', plan: 'fix-relay' },
      kind: 'plan.ended',
      subject,
      created_at: '2026-10-16T11:20:00Z',
    };
  }

  const firstPage: ReportsPage = {
    items: [report('rep-0142', 'Ended: merged (#214)')],
    unread_count: 2,
    has_older: true,
    older_count: 1,
  };

  const olderPage: ReportsPage = {
    items: [report('rep-0101', 'Ended: no change')],
    unread_count: 2,
    has_older: false,
    older_count: 0,
  };

  beforeEach(() => {
    window.history.replaceState(null, '', '/reports');
    runtimeStore.set({ ...onRoute('reports'), unreadReportsCount: 2 });
    vi.spyOn(apiClient, 'getReports').mockImplementation(async (older) =>
      older ? olderPage : firstPage,
    );
    vi.spyOn(apiClient, 'markReportRead').mockResolvedValue({ marked_count: 1 });
  });

  it('lists the older reports below the shown ones on Alt+PageDown', async () => {
    render(ReportsView);
    await screen.findByText('Ended: merged (#214)');
    expect(screen.getByRole('button', { name: /Show 1 older/i })).toBeInTheDocument();
    expect(screen.queryByText('Ended: no change')).toBeNull();

    await press('PageDown', { altKey: true });

    expect(await screen.findByText('Ended: no change')).toBeInTheDocument();
    expect(screen.getByText('Ended: merged (#214)')).toBeInTheDocument();
    expect(apiClient.getReports).toHaveBeenLastCalledWith(true);
    // Nothing older is left, so the control that offered it is gone.
    await waitFor(() =>
      expect(screen.queryByRole('button', { name: /Show \d+ older/i })).toBeNull(),
    );
  });
});
