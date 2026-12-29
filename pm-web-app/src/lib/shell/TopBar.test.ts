import { describe, it, expect, vi, beforeEach } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { render, screen, fireEvent } from '@testing-library/svelte';
import TopBar from './TopBar.svelte';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';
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

  it('shows the machine only while the onboarding fills the app: no path, no search', () => {
    render(TopBar);

    expect(screen.getByTestId('header-machine')).toHaveTextContent('test-machine');
    expect(screen.queryByTestId('search-trigger')).toBeNull();
    expect(screen.queryByRole('navigation')).toBeNull();
  });

  // `entry.adoc`, Pages without the Rail: the brand moves from the rail's head into the top bar.
  it.each([
    ['the onboarding', {}],
    ['an unreachable runtime', { isOnboarded: true, isOffline: true }],
    [
      'the closed network listener',
      { isOnboarded: true, isListenerClosed: true, currentRoute: 'listener-off' as const },
    ],
  ])('carries the brand icon and the wordmark, which lead nowhere, on %s', (_page, change) => {
    runtimeStore.update((state) => ({ ...state, ...change }));

    render(TopBar);

    const brand = screen.getByTestId('brand-inert');
    const mark = brand.querySelector('[data-testid="brand-mark"]');
    expect(mark).toHaveAttribute('data-size', '28');
    expect(mark).toHaveAttribute('data-rendering', 'colour');
    expect(mark).toHaveAttribute('aria-hidden', 'true');
    expect(brand).toHaveTextContent('plan-marshall');
    expect(brand.closest('a, button')).toBeNull();
    expect(screen.queryByTestId('search-trigger')).toBeNull();
    expect(screen.queryByTestId('breadcrumb')).toBeNull();
  });

  // The page itself carries the brand there; WR2-296: an ended pairing offered the search.
  it.each([
    ['the pairing page', { isPaired: false }],
    ['the page of an ended pairing', { isRevoked: true }],
    ['the first call', { firstCall: { theme: true, language: true } }],
  ])('draws no top bar on %s', (_page, change) => {
    runtimeStore.update((state) => ({ ...state, isOnboarded: true, ...change }));

    render(TopBar);

    expect(screen.queryByTestId('top-bar')).toBeNull();
    expect(screen.queryByTestId('search-trigger')).toBeNull();
  });

  it('shows the path and the search once the machine is onboarded', () => {
    runtimeStore.update((state) => ({ ...state, isOnboarded: true }));

    render(TopBar);

    expect(screen.getByTestId('search-trigger')).toBeInTheDocument();
    expect(screen.getByTestId('header-machine')).toBeInTheDocument();
    // The rail carries the brand here.
    expect(screen.queryByTestId('brand-inert')).toBeNull();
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

  it('names the project of a scoped lens by its name where a record of it is loaded (WC-056)', () => {
    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'overview',
      lensProject: 'pm-mcp-clients',
      // The plan the operator came from: its process names the project.
      currentProcessTree: mockPlan,
    }));

    render(TopBar);

    const current = document.querySelector('.breadcrumb__item:last-child .breadcrumb__current');
    expect(current).toHaveTextContent('Relay Transport');
    expect(current).not.toHaveTextContent('pm-mcp-clients');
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

  it('shows the machine as a Chip that copies the bare name, with the label only visually hidden and the mode described beside it', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true });

    runtimeStore.update((s) => ({ ...s, currentRoute: 'overview' }));
    render(TopBar);

    const chip = screen.getByRole('button', { name: 'Copy test-machine' });
    expect(chip).toHaveClass('chip');
    expect(chip).toHaveTextContent('test-machine');
    expect(chip.querySelector('.chip__value')?.textContent).toBe('test-machine');
    const hiddenLabel = chip.querySelector('.sr-only');
    expect(hiddenLabel).not.toBeNull();
    expect(hiddenLabel).toHaveTextContent('Machine:');

    const description = screen.getByTestId('header-machine-connection');
    expect(description).not.toBeNull();
    expect(description).toHaveAttribute('data-connection-mode');
    expect(description?.textContent?.trim().length).toBeGreaterThan(0);
    expect(chip.getAttribute('aria-describedby')?.split(' ')).toContain(description.id);
    expect(chip.getAttribute('title') ?? '').not.toContain(description?.textContent?.trim() ?? '');

    await fireEvent.click(chip);
    expect(writeText).toHaveBeenCalledWith('test-machine');
  });

  it('keeps one trail line on a phone and the actions right-aligned when they wrap', () => {
    const style = stylesheetOf(path.resolve(__dirname, 'TopBar.svelte'));

    expect(ruleOf(style, '.app-header')).toContain('flex-wrap: nowrap');
    expect(ruleOf(style, '.app-header__actions')).toContain('flex-wrap: wrap');
    expect(ruleOf(style, '.app-header__actions')).toContain('justify-content: flex-end');

    const phone = blockOf(style, '@media (max-width: 767px)');
    // WR2-038: the machine's name gives way first, down to a floor; then the trail, which cuts its
    // own words (`Breadcrumb.test.ts`).
    expect(ruleOf(phone, '.app-header__path')).toMatch(/flex:\s*0 1 auto/);
    const actions = ruleOf(phone, '.app-header__actions');
    expect(actions).toMatch(/flex:\s*0 9999 auto/);
    expect(actions).toMatch(/min-inline-size:\s*10rem/);
    expect(actions).toContain('flex-wrap: nowrap');
  });

  it('draws the machine chip with the visually hidden label and an adjacent connection description', () => {
    // The one `.sr-only` is the base sheet's: the bar keeps no copy of it.
    expect(stylesheetOf(path.resolve(__dirname, 'TopBar.svelte'))).not.toContain('.sr-only');
    const srOnly = blockOf(
      fs.readFileSync(path.resolve(__dirname, '../../styles/base.css'), 'utf-8'),
      '.sr-only',
    );
    expect(srOnly).toContain('position: absolute');
    expect(srOnly).toContain('width: 1px');
    expect(srOnly).toContain('height: 1px');
    expect(srOnly).toContain('overflow: hidden');

    runtimeStore.update((s) => ({ ...s, currentRoute: 'overview' }));
    render(TopBar);

    const description = screen.getByTestId('header-machine-connection');
    expect(description).toHaveClass('sr-only');
    const chip = screen.getByRole('button', { name: 'Copy test-machine' });
    expect(chip.getAttribute('aria-describedby')?.split(' ')).toContain(description.id);
  });

  it('does not clip the machine chip focus ring in .app-header__machine (D7)', () => {
    const style = stylesheetOf(path.resolve(__dirname, 'TopBar.svelte'));
    const machineRule = ruleOf(style, '.app-header__machine');
    const clipsWithHidden = /overflow:\s*hidden/.test(machineRule);
    const hasRingPadding = /padding:\s*var\(--space-1\)/.test(machineRule);
    expect(clipsWithHidden && !hasRingPadding).toBe(false);
    expect(hasRingPadding || /overflow:\s*visible/.test(machineRule)).toBe(true);
  });

  it('pins the German label of the machine chip', () => {
    const de = loadMessages('de');
    expect(de['web.frame.machine.label']).toBe('Maschine:');
  });
});
