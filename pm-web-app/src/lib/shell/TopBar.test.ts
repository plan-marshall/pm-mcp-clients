import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, cleanup } from '@testing-library/svelte';
import TopBar from './TopBar.svelte';
import * as runtime from '../stores/runtime';
import { runtimeStore } from '../stores/runtime';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import type { EpicResource, ProcessTree } from '../api/client';

function useCatalogue(locale: 'de' | 'en'): void {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
}

describe('TopBar on the onboarding frame (D3)', () => {
  beforeEach(() => {
    useCatalogue('en');
    runtimeStore.set({
      isInitialized: true,
      isPaired: true,
      isOnboarded: false,
      deviceLabel: 'test-device',
      machineName: 'test-machine',
      currentRoute: 'onboarding',
      currentState: null,
      isRevoked: false,
      revokedReason: '',
      isOffline: false,
      streamState: 'connected',
      isListenerClosed: false,
      isDraining: false,
      isStopped: false,
      activeStep: 1,
      completedSteps: 0,
      unreadReportsCount: 0,
      openDecisionsCount: 0,
      currentProcessTree: null,
      currentEpicResource: null,
    });
  });

  it('shows the machine only while the onboarding fills the app: no path, no search, no live indicator', () => {
    render(TopBar);

    expect(screen.getByTestId('header-machine')).toHaveTextContent('test-machine');
    expect(screen.queryByTestId('search-trigger')).toBeNull();
    expect(screen.queryByRole('navigation')).toBeNull();
  });

  it('shows the path and the search once the machine is onboarded', () => {
    runtimeStore.update((state) => ({ ...state, isOnboarded: true }));

    render(TopBar);

    expect(screen.getByTestId('search-trigger')).toBeInTheDocument();
    expect(screen.getByTestId('header-machine')).toBeInTheDocument();
  });
});

describe('TopBar component (PLAN-144 D2)', () => {
  beforeEach(() => {
    useCatalogue('en');
    runtimeStore.set({
      isInitialized: true,
      isPaired: true,
      isOnboarded: true,
      deviceLabel: 'test-device',
      machineName: 'test-machine',
      currentRoute: 'overview',
      currentState: null,
      isRevoked: false,
      revokedReason: '',
      isOffline: false,
      streamState: 'connected',
      isListenerClosed: false,
      isDraining: false,
      isStopped: false,
      activeStep: 1,
      completedSteps: 0,
      unreadReportsCount: 0,
      openDecisionsCount: 0,
      currentProcessTree: null,
      currentEpicResource: null,
    });
  });

  const mockPlan: ProcessTree = {
    plan_id: 'fix-relay',
    title: 'Fix Relay Transport',
    project: {
      project_id: 'pm-mcp-clients',
      display_name: 'Relay Transport',
    },
    epic: {
      epic_id: 'relay-hardening',
      title: 'Relay Hardening',
    },
    current_phase: 'execute',
    phase_state: 'running',
    needs_operator: false,
    instance_version: 1,
    tokens_so_far: {
      total: 100,
      input: 80,
      output: 20,
      floor: false,
      tasks_total: 1,
      tasks_measured: 1,
      none_yet: false,
      not_measured: false,
    },
    nodes: [],
    current_position_path: [],
    duration_seconds: 10,
  };

  it('draws one breadcrumb: lens › project › epic › plan with KindMarks and titles', () => {
    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'plan',
      selectedPlanId: 'fix-relay',
      currentProcessTree: mockPlan,
    }));

    render(TopBar);

    expect(screen.getByText('Running work')).toBeInTheDocument();
    expect(screen.getByText('Relay Transport')).toBeInTheDocument();
    expect(screen.getByText('Relay Hardening')).toBeInTheDocument();
    expect(screen.getByText('Fix Relay Transport')).toBeInTheDocument();

    const marks = Array.from(document.querySelectorAll('.app-header__path .kind-mark'));
    expect(marks).toHaveLength(4);
    expect(marks[0]).toHaveAttribute('data-kind', 'plan');
    expect(marks[1]).toHaveAttribute('data-kind', 'project');
    expect(marks[2]).toHaveAttribute('data-kind', 'epic');
    expect(marks[3]).toHaveAttribute('data-kind', 'plan');
  });

  it('shows the epic’s own title on the epic route, never the project name', () => {
    const resource = {
      epic_id: 'relay-hardening',
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
    } as EpicResource;

    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'epic',
      selectedEpicId: 'relay-hardening',
      currentEpicResource: resource,
      currentEpicTitle: { epicId: 'relay-hardening', title: 'Relay Hardening' },
    }));

    render(TopBar);

    const current = document.querySelector('.breadcrumb__item:last-child .breadcrumb__current');
    expect(current).toHaveTextContent('Relay Hardening');
    expect(screen.getByText('Relay Hardening')).toBeInTheDocument();
  });

  it('pushes the unfilled lens address when the lens segment is clicked', async () => {
    const openLensListSpy = vi.spyOn(runtime, 'openLensList').mockImplementation(() => {});

    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'plan',
      selectedPlanId: 'fix-relay',
      currentProcessTree: mockPlan,
    }));

    render(TopBar);

    const lensLink = screen.getByRole('link', { name: /Running work/i });
    await fireEvent.click(lensLink);

    expect(openLensListSpy).toHaveBeenCalled();
  });

  it('pushes the parent address when an ancestor segment is clicked', async () => {
    const openAddressSpy = vi.spyOn(runtime, 'openAddress').mockImplementation(() => {});

    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'plan',
      selectedPlanId: 'fix-relay',
      currentProcessTree: mockPlan,
    }));

    render(TopBar);

    const projectLink = screen.getByRole('link', { name: /Relay Transport/i });
    await fireEvent.click(projectLink);

    expect(openAddressSpy).toHaveBeenCalledWith({
      route: 'overview',
      project: 'pm-mcp-clients',
    });
  });

  it('draws group and title outside the lenses (e.g. Machine › System › Cleanup)', () => {
    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'cleanup',
    }));

    render(TopBar);

    expect(screen.getByText('Machine')).toBeInTheDocument();
    expect(screen.getByText('System')).toBeInTheDocument();
    expect(screen.getByText('Cleanup')).toBeInTheDocument();
  });

  it('ignores mismatched currentProcessTree and project fallbacks in the breadcrumb', () => {
    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'plan',
      selectedPlanId: 'other-plan',
      selectedProjectId: 'stale-selected-proj',
      lensProject: 'stale-lens-proj',
      currentProcessTree: mockPlan,
    }));

    render(TopBar);

    expect(screen.getByText('other-plan')).toBeInTheDocument();
    expect(screen.queryByText('Fix Relay Transport')).toBeNull();
    expect(screen.queryByText('Relay Transport')).toBeNull();
    expect(screen.queryByText('stale-selected-proj')).toBeNull();
    expect(screen.queryByText('stale-lens-proj')).toBeNull();

    cleanup();

    const resource = {
      epic_id: 'relay-hardening',
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
    } as EpicResource;

    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'epic',
      selectedPlanId: null,
      selectedEpicId: 'other-epic',
      selectedProjectId: 'stale-selected-proj',
      lensProject: 'stale-lens-proj',
      currentEpicResource: resource,
      currentEpicTitle: { epicId: 'relay-hardening', title: 'Relay Hardening' },
    }));

    render(TopBar);

    expect(screen.queryByText('pm-mcp-clients')).toBeNull();
    expect(screen.queryByText('stale-selected-proj')).toBeNull();
    expect(screen.queryByText('stale-lens-proj')).toBeNull();
  });
});
