import {
  describe,
  it,
  expect,
  vi,
  beforeAll,
  beforeEach,
  afterEach,
  afterAll,
  onTestFinished,
} from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import { tick } from 'svelte';
import path from 'node:path';
import WorkListColumn from './WorkListColumn.svelte';
import { styleOf } from '../../test/templateStyle';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import {
  apiClient,
  type ActiveEpicSummary,
  type ActivePlanSummary,
  type ProcessTree,
  type ProjectDetailResponse,
} from '../api/client';
import * as runtime from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { IDENTITY_MARK_EVENTS } from '../stores/refreshEvents';

describe('WorkListColumn component', () => {
  const mockDetail: ProjectDetailResponse = {
    project_id: 'pm-mcp-clients',
    display_name: 'pm-mcp-clients',
    plans: [
      {
        plan_id: 'staged-plan',
        title: 'Staged Plan',
        current_phase: 'init',
        phase_state: 'staged',
        tasks_done: 0,
        tasks_total: 2,
      },
      {
        plan_id: 'fix-relay',
        title: 'Fix Relay Transport',
        current_phase: 'execute',
        phase_state: 'running',
        tasks_done: 2,
        tasks_total: 3,
      },
    ],
    epics: [
      {
        epic_id: 'staged-epic',
        title: 'Staged Epic',
        running_plans_count: 0,
        staged_plans_count: 1,
        plans: [],
      },
      {
        epic_id: 'relay-hardening',
        title: 'Relay Hardening',
        running_plans_count: 1,
        staged_plans_count: 2,
        plans: [],
      },
    ],
    alongside_landings: [],
  };

  beforeEach(() => {
    vi.restoreAllMocks();
    // The runtime store lives in its module and survives a case: a case that names a task or an
    // epic would otherwise hand that state to the next one, which then finds a second link to the
    // same epic and fails on the order of the file. Every case starts from the shared state.
    runtime.runtimeStore.set(makeRuntimeState());
  });

  // `installMatchMedia` assigns `window.matchMedia` directly, which `vi.restoreAllMocks` does not
  // undo. Because jsdom leaves `window.matchMedia` undefined, this suite installs a controlled
  // baseline function before all cases, puts it back after every case, and restores the
  // environment's own value in `afterAll`. Both stub-installing cases assert they start from that
  // baseline function, so removing `afterEach` makes the restore failure turn a test red.
  const envMatchMedia = window.matchMedia;
  const baselineMatchMedia: typeof window.matchMedia = (query: string) => ({
    matches: false,
    media: query,
    onchange: null,
    addEventListener: () => {},
    removeEventListener: () => {},
    addListener: () => {},
    removeListener: () => {},
    dispatchEvent: () => true,
  });

  beforeAll(() => {
    window.matchMedia = baselineMatchMedia;
  });

  afterEach(() => {
    window.matchMedia = baselineMatchMedia;
  });

  afterAll(() => {
    window.matchMedia = envMatchMedia;
  });

  it('renders loading skeleton while fetching project detail', () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockReturnValue(new Promise(() => {}));

    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });

    expect(screen.getByTestId('work-list-loading')).toBeInTheDocument();
  });

  it('renders plans and epics in the order served, KindMark, status, and progress pill (D4)', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);

    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });

    await waitFor(() => {
      expect(screen.getByTestId('work-list-items')).toBeInTheDocument();
    });

    const items = screen.getAllByRole('listitem');
    expect(items).toHaveLength(4);

    // List appears in the order the runtime served (PLAN-82) and never sorted again
    expect(items[0]).toHaveTextContent('Staged Plan');
    expect(items[1]).toHaveTextContent('Fix Relay Transport');
    expect(items[2]).toHaveTextContent('Staged Epic');
    expect(items[3]).toHaveTextContent('Relay Hardening');

    // Progress pills in order
    const progressPills = screen.getAllByTestId('plan-progress');
    expect(progressPills[0]).toHaveTextContent('0/2');
    expect(progressPills[1]).toHaveTextContent('2/3');

    // Selected row has aria-current="page"
    const currentLink = screen.getByRole('link', { name: /Fix Relay Transport/i });
    expect(currentLink).toHaveAttribute('aria-current', 'page');

    const otherLink = screen.getByRole('link', { name: /Staged Plan/i });
    expect(otherLink).not.toHaveAttribute('aria-current');
  });

  describe('the identity marks of the epic rows', () => {
    const CL = { letters: 'CL', colour: 'indigo' };
    const RH = { letters: 'RH', colour: 'tone:1' };
    const marked: ProjectDetailResponse = {
      ...mockDetail,
      mark: CL,
      epics: mockDetail.epics.map((epic) =>
        epic.epic_id === 'relay-hardening' ? { ...epic, mark: RH } : epic,
      ),
    };

    it('draws an epic’s mark on its project’s tile in place of the epic icon, and the icon without a mark', async () => {
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(marked);

      render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });

      const withMark = await screen.findByTestId('work-item-relay-hardening');
      const mark = withMark.querySelector('.epic-mark') as HTMLElement;
      expect(mark).toHaveAttribute('title', 'RH');
      // The epic's title follows the mark, so the letters are not read before it.
      expect(mark).toHaveAttribute('aria-hidden', 'true');
      expect(withMark.querySelector('.kind-mark')).toBeNull();
      expect(withMark.querySelector('.subject-mark')).toHaveTextContent('epic');

      // An epic whose record carries no mark keeps the kind icon; a plan always does.
      const without = screen.getByTestId('work-item-staged-epic');
      expect(without.querySelector('.epic-mark')).toBeNull();
      expect(without.querySelector('.kind-mark')).toHaveAttribute('data-kind', 'epic');
      const plan = screen.getByTestId('work-item-fix-relay');
      expect(plan.querySelector('.kind-mark')).toHaveAttribute('data-kind', 'plan');
    });

    it('draws the kind icon for an epic with a mark whose project carries none', async () => {
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({ ...marked, mark: null });

      render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });

      const row = await screen.findByTestId('work-item-relay-hardening');
      expect(row.querySelector('.epic-mark')).toBeNull();
      expect(row.querySelector('.kind-mark')).toHaveAttribute('data-kind', 'epic');
    });

    it.each([...IDENTITY_MARK_EVENTS])(
      'reads the project again when %s announces a changed mark',
      async (event) => {
        const read = vi
          .spyOn(apiClient, 'getProjectDetail')
          .mockResolvedValueOnce(mockDetail)
          .mockResolvedValue(marked);
        render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });
        const row = await screen.findByTestId('work-item-relay-hardening');
        expect(row.querySelector('.epic-mark')).toBeNull();

        vi.spyOn(apiClient, 'getNeedsOperator').mockResolvedValue({ items: [] } as never);
        // The store counts the mark events; a project event that follows in the same chunk of the
        // stream replaces the notice, never the count.
        runtime.handleRuntimeEvent(event, { project_id: 'pm-mcp-clients' });
        runtime.handleRuntimeEvent('project.changed', { project_id: 'pm-mcp-clients' });

        await waitFor(() => expect(read).toHaveBeenCalledTimes(2));
        await waitFor(() =>
          expect(
            screen.getByTestId('work-item-relay-hardening').querySelector('.epic-mark'),
          ).toHaveAttribute('title', 'RH'),
        );
      },
    );

    it('reads nothing again for a project event that changes no mark', async () => {
      const read = vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);
      render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });
      await screen.findByTestId('work-item-relay-hardening');

      runtime.runtimeStore.update((state) => ({ ...state, projectEventNotice: 'project.changed_1' }));
      await tick();

      expect(read).toHaveBeenCalledTimes(1);
    });
  });

  it('reads an epic as running from its own rows, never from the server count', async () => {
    // The `fully-onboarded` shape: one running and one paused plan. The field a stale fixture
    // serves says nothing runs; the rows say one does, and the rows are what the row shows.
    const detail: ProjectDetailResponse = {
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [],
      epics: [
        {
          epic_id: 'relay-hardening',
          title: 'Relay Hardening',
          running_plans_count: 0,
          staged_plans_count: 1,
          plans: [planRow('fix-relay', 'Fix Relay Transport'), pausedPlanRow()],
        },
      ],
      alongside_landings: [],
    };
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(detail);

    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });

    await waitFor(() => expect(screen.getByTestId('work-item-relay-hardening')).toBeInTheDocument());

    const row = screen.getByTestId('work-item-relay-hardening');
    expect(row.querySelector('.status-label--running')).not.toBeNull();
  });

  it('reads an epic as running from top-level rows when epic.plans is empty', async () => {
    const detail: ProjectDetailResponse = {
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [planRow('fix-relay', 'Fix Relay Transport', 'relay-hardening')],
      epics: [
        {
          epic_id: 'relay-hardening',
          title: 'Relay Hardening',
          running_plans_count: 0,
          staged_plans_count: 1,
          plans: [],
        },
      ],
      alongside_landings: [],
    };
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(detail);

    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });

    await waitFor(() => expect(screen.getByTestId('work-item-relay-hardening')).toBeInTheDocument());

    const row = screen.getByTestId('work-item-relay-hardening');
    expect(row.querySelector('.status-label--running')).not.toBeNull();
  });

  it('gives a plan row the dot of the shared tone table: waiting for you amber, paused neutral (WR2-069)', async () => {
    const detail: ProjectDetailResponse = {
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [
        { ...planRow('relay-auth', 'Relay auth'), phase_state: 'waiting_for_you' },
        pausedPlanRow(),
        { ...planRow('relay-docs', 'Relay docs'), phase_state: 'held' },
      ],
      epics: [],
      alongside_landings: [],
    };
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(detail);

    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'relay-auth' });

    await waitFor(() => expect(screen.getByTestId('work-item-relay-auth')).toBeInTheDocument());

    const toneOf = (id: string) =>
      screen.getByTestId(`work-item-${id}`).querySelector('.status-label')?.className ?? '';
    expect(toneOf('relay-auth')).toContain('status-label--attention');
    expect(toneOf('relay-metrics')).toContain('status-label--neutral');
    expect(toneOf('relay-docs')).toContain('status-label--attention');
  });

  /** Gives a rendered row the box a browser would report, so a scroll can be measured in jsdom. */
  function giveRowBox(element: HTMLElement, top: number): void {
    Object.defineProperty(element, 'offsetTop', { configurable: true, value: top });
    Object.defineProperty(element, 'offsetHeight', { configurable: true, value: 40 });
  }

  /** Gives the column the height a browser would report, so its scroll box can be measured. */
  function giveColumnHeight(element: HTMLElement, height: number): void {
    Object.defineProperty(element, 'clientHeight', { configurable: true, value: height });
  }

  /** Gives every rendered row the box its testid maps to, before any effect measures it. */
  function installRowBoxes(tops: Record<string, number>): void {
    const originalOffsetTop = Object.getOwnPropertyDescriptor(HTMLElement.prototype, 'offsetTop');
    const originalOffsetHeight = Object.getOwnPropertyDescriptor(HTMLElement.prototype, 'offsetHeight');
    Object.defineProperty(HTMLElement.prototype, 'offsetTop', {
      configurable: true,
      get(this: HTMLElement) {
        return tops[this.getAttribute('data-testid') ?? ''] ?? 0;
      },
    });
    Object.defineProperty(HTMLElement.prototype, 'offsetHeight', {
      configurable: true,
      get(this: HTMLElement) {
        return (this.getAttribute('data-testid') ?? '').startsWith('work-item-') ? 40 : 0;
      },
    });
    onTestFinished(() => {
      if (originalOffsetTop) {
        Object.defineProperty(HTMLElement.prototype, 'offsetTop', originalOffsetTop);
      } else {
        delete (HTMLElement.prototype as { offsetTop?: number }).offsetTop;
      }
      if (originalOffsetHeight) {
        Object.defineProperty(HTMLElement.prototype, 'offsetHeight', originalOffsetHeight);
      } else {
        delete (HTMLElement.prototype as { offsetHeight?: number }).offsetHeight;
      }
    });
  }

  /**
   * Replaces the media-query API of the test environment with one a case can flip, so the narrow
   * layout the component reads on a phone can be entered and left.
   *
   * @param initial whether the window starts narrow
   * @returns a setter that fires the media query's change event
   */
  function installMatchMedia(initial: boolean): { set: (narrow: boolean) => void } {
    const listeners = new Set<(event: MediaQueryListEvent) => void>();
    let matches = initial;
    window.matchMedia = ((query: string) => ({
      get matches() {
        return matches;
      },
      media: query,
      onchange: null,
      addEventListener: (_: string, listener: (event: MediaQueryListEvent) => void) => {
        listeners.add(listener);
      },
      removeEventListener: (_: string, listener: (event: MediaQueryListEvent) => void) => {
        listeners.delete(listener);
      },
      addListener: (listener: (event: MediaQueryListEvent) => void) => listeners.add(listener),
      removeListener: (listener: (event: MediaQueryListEvent) => void) => listeners.delete(listener),
      dispatchEvent: () => true,
    })) as unknown as typeof window.matchMedia;
    return {
      set(narrow: boolean): void {
        matches = narrow;
        for (const listener of listeners) {
          listener({ matches: narrow } as MediaQueryListEvent);
        }
      },
    };
  }

  it('keeps the place a reader scrolled to when the rows are read again with the same ids (D2, D-2)', async () => {
    const detailMock = vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);

    const { rerender } = render(WorkListColumn, {
      projectId: 'pm-mcp-clients',
      currentPlanId: 'relay-hardening',
    });
    await waitFor(() => expect(screen.getByTestId('work-list-items')).toBeInTheDocument());

    const column = screen.getByTestId('work-list-column');
    giveColumnHeight(column, 100);
    giveRowBox(screen.getByTestId('work-item-staged-plan'), 0);
    giveRowBox(screen.getByTestId('work-item-fix-relay'), 40);
    giveRowBox(screen.getByTestId('work-item-staged-epic'), 80);
    giveRowBox(screen.getByTestId('work-item-relay-hardening'), 120);

    // The reader scrolled away from the open row, the last one, which sits below the 100 px window.
    column.scrollTop = 20;

    // A live refresh arrives: the detail is read again and the mock answers a new object with the
    // same row ids, one row's text changed. The case is re-rendered with equal props, which is what
    // a parent passing equal values does: the component's effect keys on the row list and the open
    // row, both unchanged, so it does not run again at all and the place the reader chose stands.
    // What a changed row list or open row does is the next case's subject.
    const refreshed: ProjectDetailResponse = {
      ...mockDetail,
      plans: mockDetail.plans.map((plan) =>
        plan.plan_id === 'staged-plan' ? { ...plan, title: 'Staged Plan, refreshed' } : plan,
      ),
    };
    detailMock.mockResolvedValue(refreshed);
    await rerender({ projectId: 'pm-mcp-clients', currentPlanId: 'relay-hardening' });
    await waitFor(() =>
      expect(screen.getByTestId('work-item-staged-plan')).toHaveTextContent('Staged Plan, refreshed'),
    );

    expect(column.scrollTop).toBe(20);
  });

  it('brings the open row into the column when the open row or the rows change (D2, D-3)', async () => {
    const detailMock = vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);

    const { rerender } = render(WorkListColumn, {
      projectId: 'pm-mcp-clients',
      currentPlanId: 'staged-plan',
    });
    await waitFor(() => expect(screen.getByTestId('work-list-items')).toBeInTheDocument());

    const column = screen.getByTestId('work-list-column');
    giveColumnHeight(column, 100);
    giveRowBox(screen.getByTestId('work-item-staged-plan'), 0);
    giveRowBox(screen.getByTestId('work-item-fix-relay'), 40);
    giveRowBox(screen.getByTestId('work-item-staged-epic'), 80);
    giveRowBox(screen.getByTestId('work-item-relay-hardening'), 120);

    // The open row moves to the last row, which sits below the window: the column follows it.
    await rerender({ projectId: 'pm-mcp-clients', currentPlanId: 'relay-hardening' });
    await waitFor(() => expect(column.scrollTop).toBe(60));

    // The rows change — another project's list arrives with different ids — and the open row is at
    // the top of the new list: the column moves there too.
    column.scrollTop = 20;
    const secondProject: ProjectDetailResponse = {
      project_id: 'second-project',
      display_name: 'second-project',
      plans: [
        {
          plan_id: 'second-plan',
          title: 'Second Plan',
          current_phase: 'execute',
          phase_state: 'running',
        },
      ],
      epics: [
        {
          epic_id: 'relay-hardening',
          title: 'Relay Hardening',
          running_plans_count: 1,
          staged_plans_count: 1,
          plans: [],
        },
      ],
      alongside_landings: [],
    };
    detailMock.mockResolvedValue(secondProject);
    await rerender({ projectId: 'second-project', currentPlanId: 'relay-hardening' });
    await waitFor(() => expect(screen.getByTestId('work-item-second-plan')).toBeInTheDocument());
    await waitFor(() => expect(screen.queryByTestId('work-item-staged-plan')).toBeNull());
    await waitFor(() => expect(column.scrollTop).toBe(0));
  });

  it('places the open row at a narrow viewport too: the column engine decides whether the column is shown (WR2-001)', async () => {
    // The column no longer reads the viewport: where the engine renders it, it is in view — also
    // below 1024 px with the rail collapsed — and a column that is not in the window is not mounted.
    expect(window.matchMedia).toBe(baselineMatchMedia);
    installMatchMedia(true);
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);

    const { rerender } = render(WorkListColumn, {
      projectId: 'pm-mcp-clients',
      currentPlanId: 'staged-plan',
    });
    await waitFor(() => expect(screen.getByTestId('work-list-items')).toBeInTheDocument());

    const column = screen.getByTestId('work-list-column');
    giveColumnHeight(column, 100);
    giveRowBox(screen.getByTestId('work-item-staged-plan'), 0);
    giveRowBox(screen.getByTestId('work-item-fix-relay'), 40);
    giveRowBox(screen.getByTestId('work-item-staged-epic'), 80);
    giveRowBox(screen.getByTestId('work-item-relay-hardening'), 120);
    column.scrollTop = 0;

    await rerender({ projectId: 'pm-mcp-clients', currentPlanId: 'relay-hardening' });

    await waitFor(() => expect(column.scrollTop).toBe(60));
    expect(window.matchMedia).not.toBe(baselineMatchMedia);
  });

  it('carries Up in its head at a narrow viewport too (WR2-001)', async () => {
    expect(window.matchMedia).toBe(baselineMatchMedia);
    installMatchMedia(true);
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);
    runtime.openPlanView('fix-relay');
    runtime.runtimeStore.update((s) => ({
      ...s,
      currentProcessTree: {
        plan_id: 'fix-relay',
        title: 'Fix Relay Transport',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients', link: '' },
        epic: { epic_id: 'relay-hardening', title: 'Relay Hardening', link: '' },
      } as unknown as ProcessTree,
    }));

    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });

    await waitFor(() => expect(screen.getByTestId('up-link')).toHaveTextContent('Relay Hardening'));
  });

  it('keeps a reader’s place when the open row is named by another prop with the same id (D7)', async () => {
    expect(window.matchMedia).toBe(baselineMatchMedia);
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);

    const { rerender } = render(WorkListColumn, {
      projectId: 'pm-mcp-clients',
      currentEpicId: 'fix-relay',
      currentPlanId: 'fix-relay',
    });
    await waitFor(() => expect(screen.getByTestId('work-list-items')).toBeInTheDocument());

    const column = screen.getByTestId('work-list-column');
    giveColumnHeight(column, 100);
    giveRowBox(screen.getByTestId('work-item-staged-plan'), 0);
    giveRowBox(screen.getByTestId('work-item-fix-relay'), 120);
    giveRowBox(screen.getByTestId('work-item-staged-epic'), 40);
    giveRowBox(screen.getByTestId('work-item-relay-hardening'), 80);
    // The reader scrolled away from the open row, which sits below the window.
    column.scrollTop = 20;

    // The same open row now comes from the other prop: the scroll guard keeps the reader's place.
    await rerender({
      projectId: 'pm-mcp-clients',
      currentEpicId: null,
      currentPlanId: 'fix-relay',
    });
    await tick();
    expect(column.scrollTop).toBe(20);
  });

  describe('a row chosen beside the open one (navigation.adoc, Replace for a sibling)', () => {
    /**
     * Draws the project's column — its epics and the plans of no epic — beside a page with a
     * heading, as the views do, and puts the focus on a row.
     *
     * @param address the address of the open object
     * @param props which object is open
     * @param name the name of the row to choose
     * @returns the row's link, which has the focus
     */
    async function columnWithFocusOn(
      address: string,
      props: { currentPlanId?: string; currentEpicId?: string },
      name: RegExp,
    ): Promise<HTMLElement> {
      window.history.pushState(null, '', address);
      // The store names the route the address opened, as the router leaves it.
      const route = address.includes('/tasks/') ? 'task' : address.split('/')[1].slice(0, -1);
      runtime.runtimeStore.set(
        makeRuntimeState({ currentRoute: route as 'plan' | 'epic' | 'task' }),
      );
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);
      const heading = document.createElement('h1');
      heading.textContent = 'The open object';
      document.body.append(heading);
      onTestFinished(() => heading.remove());
      render(WorkListColumn, { projectId: 'pm-mcp-clients', ...props });
      const row = await screen.findByRole('link', { name });
      row.focus();
      return row;
    }

    it.each([
      [
        'a plan of no epic beside the open epic',
        '/epics/relay-hardening',
        { currentEpicId: 'relay-hardening' },
        /Staged Plan/i,
        '/plans/staged-plan',
      ],
      [
        'an epic beside the open plan of no epic',
        '/plans/fix-relay',
        { currentPlanId: 'fix-relay' },
        /Relay Hardening/i,
        '/epics/relay-hardening',
      ],
      [
        'a plan beside the open plan',
        '/plans/fix-relay',
        { currentPlanId: 'fix-relay' },
        /Staged Plan/i,
        '/plans/staged-plan',
      ],
      [
        'an epic beside the open epic',
        '/epics/relay-hardening',
        { currentEpicId: 'relay-hardening' },
        /Staged Epic/i,
        '/epics/staged-epic',
      ],
    ] as const)(
      'replaces the address and keeps the focus on the row: %s',
      async (_case, address, props, name, opened) => {
        const row = await columnWithFocusOn(address, props, name);
        const entries = window.history.length;
        const focused = vi.spyOn(HTMLElement.prototype, 'focus');

        await fireEvent.click(row);

        expect(window.location.pathname).toBe(opened);
        expect(window.history).toHaveLength(entries);
        // The focus move of an opening happens after one tick: past it, nothing took the focus.
        await tick();
        await tick();
        expect(focused).not.toHaveBeenCalled();
        expect(row).toHaveFocus();
      },
    );

    it('pushes while a task is open: the rows stand above the task, and Back returns to it', async () => {
      const task = '/plans/fix-relay/tasks/TASK-1';
      const row = await columnWithFocusOn(task, { currentPlanId: 'fix-relay' }, /Staged Plan/i);
      const entries = window.history.length;

      await fireEvent.click(row);

      expect(window.location.pathname).toBe('/plans/staged-plan');
      expect(window.history).toHaveLength(entries + 1);
      window.history.back();
      await waitFor(() => expect(window.location.pathname).toBe(task));
    });
  });

  it('puts the id of the project into the command a failed read offers to copy (WR2-031)', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockRejectedValue(new Error('enrolment_tampered'));

    render(WorkListColumn, { projectId: 'pm-mcp-clients' });

    const error = await screen.findByTestId('work-list-error');
    expect(error).toHaveTextContent('pm-operator accept-edit enrolment pm-mcp-clients.');
  });

  it('renders error state and retries on failure (D4)', async () => {
    const errorSpy = vi
      .spyOn(apiClient, 'getProjectDetail')
      .mockRejectedValue(new Error('Network error'));

    render(WorkListColumn, { projectId: 'pm-mcp-clients' });

    await waitFor(() => {
      expect(screen.getByTestId('work-list-error')).toBeInTheDocument();
    });

    errorSpy.mockResolvedValueOnce(mockDetail);
    await fireEvent.click(screen.getByRole('button', { name: /Try again/i }));

    await waitFor(() => {
      expect(screen.getByTestId('work-list-items')).toBeInTheDocument();
    });
  });

  /**
   * @param planId the plan
   * @param title its title
   * @param epicId the epic it belongs to, if any
   * @returns the plan row the runtime serves in a project's detail
   */
  function planRow(planId: string, title: string, epicId?: string): ActivePlanSummary {
    return {
      plan_id: planId,
      title,
      current_phase: 'execute',
      phase_state: 'running',
      tasks_done: 2,
      tasks_total: 3,
      ...(epicId ? { epic_id: epicId } : {}),
    };
  }

  /** @returns a plan row the runtime reports as paused */
  function pausedPlanRow(): ActivePlanSummary {
    return { ...planRow('relay-metrics', 'Relay metrics'), phase_state: 'paused' };
  }

  /**
   * @param epicId the epic
   * @param title its title
   * @param plans its plans
   * @returns the epic row the runtime serves in a project's detail
   */
  function epicRow(
    epicId: string,
    title: string,
    plans: ActivePlanSummary[],
  ): ActiveEpicSummary {
    return {
      epic_id: epicId,
      title,
      running_plans_count: 1,
      staged_plans_count: 0,
      plans,
    };
  }

  it('lists the epic of the open plan for a plan of an epic (D4)', async () => {
    // Arrange: a project whose plans belong to epics and whose epics carry their own plans
    const detail: ProjectDetailResponse = {
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [
        planRow('fix-relay', 'Fix Relay Transport', 'relay-hardening'),
        planRow('relay-metrics', 'Relay metrics', 'relay-hardening'),
        planRow('loose-plan', 'Loose Plan'),
      ],
      epics: [
        // The mock's own detail lists one plan under the epic while the flat list carries a
        // second plan of the same epic: the column must show both.
        epicRow('relay-hardening', 'Relay Hardening', [
          planRow('fix-relay', 'Fix Relay Transport', 'relay-hardening'),
        ]),
        epicRow('staged-epic', 'Staged Epic', []),
      ],
      alongside_landings: [],
    };
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(detail);

    // Act: the open plan names its epic
    render(WorkListColumn, {
      projectId: 'pm-mcp-clients',
      currentPlanId: 'fix-relay',
      parentEpicId: 'relay-hardening',
    });

    // Assert: the epic's plans, with the open one still marked
    await waitFor(() => expect(screen.getByTestId('work-list-items')).toBeInTheDocument());

    const items = screen.getAllByRole('listitem');
    expect(items).toHaveLength(2);
    expect(items[0]).toHaveTextContent('Fix Relay Transport');
    expect(items[1]).toHaveTextContent('Relay metrics');
    expect(screen.getByRole('link', { name: /Fix Relay Transport/i })).toHaveAttribute(
      'aria-current',
      'page',
    );
  });

  it('lists the epics and the epic-less plans of the project for an epic (D4)', async () => {
    // Arrange
    const detail: ProjectDetailResponse = {
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [
        planRow('fix-relay', 'Fix Relay Transport', 'relay-hardening'),
        planRow('loose-plan', 'Loose Plan'),
      ],
      epics: [
        epicRow('relay-hardening', 'Relay Hardening', []),
        epicRow('staged-epic', 'Staged Epic', []),
      ],
      alongside_landings: [],
    };
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(detail);

    // Act: no parent epic is named
    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentEpicId: 'relay-hardening' });

    // Assert: the epics and the plan that belongs to none, the open epic marked
    await waitFor(() => expect(screen.getByTestId('work-list-items')).toBeInTheDocument());

    const items = screen.getAllByRole('listitem');
    expect(items).toHaveLength(3);
    expect(items[0]).toHaveTextContent('Loose Plan');
    expect(items[1]).toHaveTextContent('Relay Hardening');
    expect(items[2]).toHaveTextContent('Staged Epic');
    expect(screen.getByRole('link', { name: /Relay Hardening/i })).toHaveAttribute(
      'aria-current',
      'page',
    );
  });

  it('lists the epics and the epic-less plans for a plan without an epic (D4)', async () => {
    // Arrange: one plan belongs to an epic, one to none, and one names an epic the detail omits
    const detail: ProjectDetailResponse = {
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [
        planRow('fix-relay', 'Fix Relay Transport', 'relay-hardening'),
        planRow('loose-plan', 'Loose Plan'),
        planRow('orphan-plan', 'Orphan Plan', 'retired-epic'),
      ],
      epics: [epicRow('relay-hardening', 'Relay Hardening', [])],
      alongside_landings: [],
    };
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(detail);

    // Act: the open object is the epic-less plan
    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'loose-plan' });

    // Assert: the project's epics, the epic-less plan and the plan whose epic is not served
    await waitFor(() => expect(screen.getByTestId('work-list-items')).toBeInTheDocument());

    const items = screen.getAllByRole('listitem');
    expect(items).toHaveLength(3);
    expect(items[0]).toHaveTextContent('Loose Plan');
    expect(items[1]).toHaveTextContent('Orphan Plan');
    expect(items[2]).toHaveTextContent('Relay Hardening');
    expect(screen.getByRole('link', { name: /Loose Plan/i })).toHaveAttribute(
      'aria-current',
      'page',
    );
  });

  it('pins an ended plan the list does not hold, labelled ended (WR2-086)', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);
    runtime.runtimeStore.update((s) => ({
      ...s,
      selectedPlanEnded: { plan_id: 'ended-plan', outcome: 'merged' },
      currentProcessTree: {
        plan_id: 'ended-plan',
        title: 'Ended Plan',
        phase_state: 'ended',
      } as unknown as ProcessTree,
    }));

    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'ended-plan' });

    await waitFor(() => expect(screen.getByTestId('work-list-items')).toBeInTheDocument());
    const pinned = screen.getByTestId('work-item-ended-plan');
    expect(pinned).toHaveTextContent('Ended Plan');
    expect(pinned).toHaveTextContent('ended');
    expect(pinned).toHaveClass('work-list-column__item--pinned');
    expect(screen.getByTestId('pinned-reason')).toHaveTextContent('ended');
  });

  it('renders UpLink in the column head when a parent exists (D5)', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);
    runtime.openPlanView('fix-relay');
    runtime.runtimeStore.update((s) => ({
      ...s,
      currentProcessTree: {
        plan_id: 'fix-relay',
        title: 'Fix Relay Transport',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients', link: '' },
        epic: { epic_id: 'relay-hardening', title: 'Relay Hardening', link: '' },
      } as unknown as ProcessTree,
    }));

    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });

    await waitFor(() => {
      expect(screen.getByTestId('up-link')).toBeInTheDocument();
    });

    const upLink = screen.getByTestId('up-link');
    expect(upLink).toHaveTextContent('Relay Hardening');
    expect(upLink).toHaveAttribute('href', '/epics/relay-hardening');
  });

  it('shows the compact epic head and all its plans grouped by workstream beside a plan (WR2-080)', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      epic_id: 'relay-hardening',
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      state: 'running',
      auto_start: true,
      overlap_max_files: 0,
      scope: 3,
      running: 1,
      workstreams: [
        {
          id: 'WS-1',
          name: 'Transport',
          open: true,
          rows: [
            { plan_id: 'fix-relay', title: 'Fix Relay Transport', status: 'running' },
            { plan_id: 'relay-paused', title: 'Relay Paused', status: 'paused' },
          ],
        },
        {
          id: 'WS-2',
          name: 'Docs',
          open: true,
          rows: [{ plan_id: 'relay-docs', title: 'Relay Docs', status: 'staged' }],
        },
      ],
      sources: [],
      landings: 0,
      findings: { new: 0, open: 0, kept: 0 },
      watches: { new: 0, open: 0, kept: 0 },
      tokens: { total: 0, input: 0, output: 0, measured: true, floor: false, measured_tasks: 0, not_measured_tasks: 0 },
      events: [],
    } as never);
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    } as never);
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockRejectedValue(new Error('none'));
    runtime.openPlanView('fix-relay');
    runtime.runtimeStore.update((s) => ({
      ...s,
      currentProcessTree: {
        plan_id: 'fix-relay',
        title: 'Fix Relay Transport',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients', link: '' },
        epic: { epic_id: 'relay-hardening', title: 'Relay Hardening', link: '' },
      } as unknown as ProcessTree,
    }));

    render(WorkListColumn, {
      projectId: 'pm-mcp-clients',
      currentPlanId: 'fix-relay',
      parentEpicId: 'relay-hardening',
    });

    const head = await screen.findByTestId('epic-list-head');
    expect(within(head).getByTestId('work-list-head').querySelectorAll('a')).toHaveLength(1);
    expect(head).toHaveTextContent('Relay Hardening');
    expect(head).toHaveTextContent('running');
    expect(within(head).getByTestId('action-next').tagName).toBe('BUTTON');

    const transport = await screen.findByTestId('workstream-WS-1');
    expect(transport).toHaveTextContent('Transport');
    expect(transport).toHaveTextContent('Fix Relay Transport');
    expect(transport).toHaveTextContent('Relay Paused');
    expect(transport).toHaveTextContent('paused');
    expect(screen.getByTestId('workstream-WS-2')).toHaveTextContent('Relay Docs');
  });

  it('passes the loaded scope and running count to the compact epic head (WR2-080)', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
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
          name: 'Transport',
          open: true,
          rows: [
            { plan_id: 'fix-relay', title: 'Fix Relay Transport', status: 'running' },
            {
              plan_id: 'relay-scope',
              title: 'Relay Scope',
              status: 'staged',
              wait_reason: 'scope',
            },
          ],
        },
      ],
      sources: [],
      landings: 0,
      findings: { new: 0, open: 0, kept: 0 },
      watches: { new: 0, open: 0, kept: 0 },
      tokens: {
        total: 0,
        input: 0,
        output: 0,
        measured: true,
        floor: false,
        measured_tasks: 0,
        not_measured_tasks: 0,
      },
      events: [],
    } as never);
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    } as never);
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockRejectedValue(new Error('none'));
    runtime.openPlanView('fix-relay');
    runtime.runtimeStore.update((s) => ({
      ...s,
      currentProcessTree: {
        plan_id: 'fix-relay',
        title: 'Fix Relay Transport',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients', link: '' },
        epic: { epic_id: 'relay-hardening', title: 'Relay Hardening', link: '' },
      } as unknown as ProcessTree,
    }));

    render(WorkListColumn, {
      projectId: 'pm-mcp-clients',
      currentPlanId: 'fix-relay',
      parentEpicId: 'relay-hardening',
    });
    const next = await screen.findByTestId('action-next');
    await fireEvent.click(next);
    const dialog = await screen.findByTestId('control-dialog-over-scope');
    expect(dialog).toHaveTextContent('relay-scope');
  });

  it('brings the open row into view again when the epic’s workstreams arrive and move it (D6)', async () => {
    const detail: ProjectDetailResponse = {
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [],
      epics: [
        {
          epic_id: 'relay-hardening',
          title: 'Relay Hardening',
          running_plans_count: 1,
          staged_plans_count: 1,
          plans: [
            {
              plan_id: 'staged-plan',
              title: 'Staged Plan',
              current_phase: 'init',
              phase_state: 'staged',
              tasks_done: 0,
              tasks_total: 2,
            },
            {
              plan_id: 'fix-relay',
              title: 'Fix Relay Transport',
              current_phase: 'execute',
              phase_state: 'running',
              tasks_done: 2,
              tasks_total: 3,
            },
          ],
        },
      ],
      alongside_landings: [],
    };
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(detail);
    let resolveEpic!: (value: never) => void;
    vi.spyOn(apiClient, 'getEpicResource').mockReturnValue(
      new Promise((resolve) => {
        resolveEpic = resolve as (value: never) => void;
      }) as never,
    );
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [],
    } as never);
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockRejectedValue(new Error('none'));
    runtime.openPlanView('fix-relay');
    runtime.runtimeStore.update((s) => ({
      ...s,
      currentProcessTree: {
        plan_id: 'fix-relay',
        title: 'Fix Relay Transport',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients', link: '' },
        epic: { epic_id: 'relay-hardening', title: 'Relay Hardening', link: '' },
      } as unknown as ProcessTree,
    }));

    const tops: Record<string, number> = {
      'work-item-staged-plan': 0,
      'work-item-fix-relay': 80,
    };
    const originalOffsetTop = Object.getOwnPropertyDescriptor(HTMLElement.prototype, 'offsetTop');
    const originalOffsetHeight = Object.getOwnPropertyDescriptor(HTMLElement.prototype, 'offsetHeight');
    Object.defineProperty(HTMLElement.prototype, 'offsetTop', {
      configurable: true,
      get(this: HTMLElement) {
        return tops[this.getAttribute('data-testid') ?? ''] ?? 0;
      },
    });
    Object.defineProperty(HTMLElement.prototype, 'offsetHeight', {
      configurable: true,
      get(this: HTMLElement) {
        return (this.getAttribute('data-testid') ?? '').startsWith('work-item-') ? 40 : 0;
      },
    });
    onTestFinished(() => {
      if (originalOffsetTop) {
        Object.defineProperty(HTMLElement.prototype, 'offsetTop', originalOffsetTop);
      } else {
        delete (HTMLElement.prototype as { offsetTop?: number }).offsetTop;
      }
      if (originalOffsetHeight) {
        Object.defineProperty(HTMLElement.prototype, 'offsetHeight', originalOffsetHeight);
      } else {
        delete (HTMLElement.prototype as { offsetHeight?: number }).offsetHeight;
      }
    });

    const { rerender } = render(WorkListColumn, {
      projectId: 'pm-mcp-clients',
      currentPlanId: 'staged-plan',
      parentEpicId: 'relay-hardening',
    });
    await screen.findByTestId('work-item-fix-relay');
    const column = await screen.findByTestId('work-list-column');
    giveColumnHeight(column, 100);
    column.scrollTop = 0;
    await rerender({
      projectId: 'pm-mcp-clients',
      currentPlanId: 'fix-relay',
      parentEpicId: 'relay-hardening',
    });
    await waitFor(() => expect(column.scrollTop).toBe(20));

    // The workstreams arrive after the flat sibling list: the heading moves the row down, and the
    // column follows the row the view opened instead of keeping the flat list's place.
    tops['work-item-fix-relay'] = 140;
    resolveEpic({
      epic_id: 'relay-hardening',
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      state: 'running',
      auto_start: true,
      overlap_max_files: 0,
      scope: 3,
      running: 1,
      workstreams: [
        {
          id: 'WS-1',
          name: 'Transport',
          open: true,
          rows: [
            { plan_id: 'staged-plan', title: 'Staged Plan', status: 'staged' },
            { plan_id: 'fix-relay', title: 'Fix Relay Transport', status: 'running' },
          ],
        },
      ],
      sources: [],
      landings: 0,
      findings: { new: 0, open: 0, kept: 0 },
      watches: { new: 0, open: 0, kept: 0 },
      tokens: {
        total: 0,
        input: 0,
        output: 0,
        measured: true,
        floor: false,
        measured_tasks: 0,
        not_measured_tasks: 0,
      },
      events: [],
    } as never);

    await screen.findByTestId('workstream-WS-1');
    await waitFor(() => expect(column.scrollTop).toBe(80));
  });

  it('places the open row when the epic resource arrives before the plan detail (D6)', async () => {
    let resolveDetail!: (value: ProjectDetailResponse) => void;
    vi.spyOn(apiClient, 'getProjectDetail').mockReturnValue(
      new Promise((resolve) => {
        resolveDetail = resolve;
      }),
    );
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      epic_id: 'relay-hardening',
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      state: 'running',
      auto_start: true,
      overlap_max_files: 0,
      scope: 3,
      running: 1,
      workstreams: [
        {
          id: 'WS-1',
          name: 'Transport',
          open: true,
          rows: [
            { plan_id: 'staged-plan', title: 'Staged Plan', status: 'staged' },
            { plan_id: 'fix-relay', title: 'Fix Relay Transport', status: 'running' },
          ],
        },
      ],
      sources: [],
      landings: 0,
      findings: { new: 0, open: 0, kept: 0 },
      watches: { new: 0, open: 0, kept: 0 },
      tokens: {
        total: 0,
        input: 0,
        output: 0,
        measured: true,
        floor: false,
        measured_tasks: 0,
        not_measured_tasks: 0,
      },
      events: [],
    } as never);
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [],
    } as never);
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockRejectedValue(new Error('none'));
    runtime.openPlanView('fix-relay');
    runtime.runtimeStore.update((s) => ({
      ...s,
      currentProcessTree: {
        plan_id: 'fix-relay',
        title: 'Fix Relay Transport',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients', link: '' },
        epic: { epic_id: 'relay-hardening', title: 'Relay Hardening', link: '' },
      } as unknown as ProcessTree,
    }));
    installRowBoxes({ 'work-item-staged-plan': 0, 'work-item-fix-relay': 100 });

    render(WorkListColumn, {
      projectId: 'pm-mcp-clients',
      currentPlanId: 'fix-relay',
      parentEpicId: 'relay-hardening',
    });
    const column = await screen.findByTestId('work-list-column');
    giveColumnHeight(column, 100);

    resolveDetail({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [],
      epics: [
        {
          epic_id: 'relay-hardening',
          title: 'Relay Hardening',
          running_plans_count: 1,
          staged_plans_count: 1,
          plans: [
            {
              plan_id: 'staged-plan',
              title: 'Staged Plan',
              current_phase: 'init',
              phase_state: 'staged',
              tasks_done: 0,
              tasks_total: 2,
            },
            {
              plan_id: 'fix-relay',
              title: 'Fix Relay Transport',
              current_phase: 'execute',
              phase_state: 'running',
              tasks_done: 2,
              tasks_total: 3,
            },
          ],
        },
      ],
      alongside_landings: [],
    });
    await screen.findByTestId('workstream-WS-1');
    await waitFor(() => expect(column.scrollTop).toBe(40));
  });

  it('leads Up from the plans list to the epic while a task of a plan is open (D1)', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);
    runtime.runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'task',
      selectedPlanId: 'fix-relay',
      selectedTaskId: 'TASK-3',
      currentProcessTree: {
        plan_id: 'fix-relay',
        title: 'Fix Relay Transport',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients', link: '' },
        epic: { epic_id: 'relay-hardening', title: 'Relay Hardening', link: '' },
      } as unknown as ProcessTree,
    }));

    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });

    await waitFor(() => {
      expect(screen.getByTestId('up-link')).toBeInTheDocument();
    });

    // The plans column belongs to the plan's level: a task to its right never moves its Up to the
    // plan the task belongs to (`navigation.adoc#up`).
    const upLink = screen.getByTestId('up-link');
    expect(upLink).toHaveTextContent('Relay Hardening');
    expect(upLink).toHaveAttribute('href', '/epics/relay-hardening');
  });

  it('never names another plan’s epic in the switch from A to B (D3, L3-5)', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);
    runtime.runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'plan',
      selectedPlanId: 'fix-relay',
      currentProcessTree: {
        plan_id: 'staged-plan',
        title: 'Staged Plan',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients', link: '' },
        epic: { epic_id: 'staged-epic', title: 'Staged Epic', link: '' },
      } as unknown as ProcessTree,
    }));

    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });

    await waitFor(() => {
      expect(screen.getByTestId('up-link')).toBeInTheDocument();
    });

    // The cached tree belongs to plan A while plan B is shown, so it contributes no epic: the
    // column leads up to the project instead of naming A's parent (`navigation.adoc#up`).
    const upLink = screen.getByTestId('up-link');
    expect(upLink).not.toHaveTextContent('Staged Epic');
    expect(upLink).toHaveAttribute('href', '/overview?project=pm-mcp-clients');
  });

  it('shows the parent as the column’s one head link, with no uppercase title (VD-V-06, WR2-080)', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);

    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });

    await waitFor(() => expect(screen.getByTestId('work-list-items')).toBeInTheDocument());
    // Beside a plan the parent object is the column's single link head, not a second title.
    expect(screen.getByTestId('work-list-head').querySelectorAll('a')).toHaveLength(1);
    expect(screen.getByTestId('up-link')).toBeInTheDocument();
    expect(document.querySelector('.work-list-column__title')).toBeNull();
    const source = styleOf(path.resolve(__dirname, './WorkListColumn.svelte'));
    expect(source).not.toMatch(/text-transform:\s*uppercase/);
  });

  it('takes the width and the height the column engine gives, and scrolls its rows inside (WR2-001, WR2-087)', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);
    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });
    await waitFor(() => expect(screen.getByTestId('work-list-items')).toBeInTheDocument());

    const scroll = screen.getByTestId('work-list-column');
    expect(scroll).toHaveClass('work-list-column__scroll');
    const ground = scroll.closest('.work-list-column');
    expect(ground).not.toBeNull();

    const source = styleOf(path.resolve(__dirname, './WorkListColumn.svelte'));
    const stylesheet = stylesheetOf(path.resolve(__dirname, './WorkListColumn.svelte'));
    const column = ruleOf(stylesheet, '.work-list-column');
    // No width of its own and no viewport query: `columnWindow.ts` bounds a list column between
    // 220 px and 320 px and leaves it out of the window where it does not fit.
    expect(column).toContain('inline-size: 100%');
    expect(column).not.toMatch(/inline-size:\s*\d+px/);
    expect(column).toContain('block-size: 100%');
    // A list column of the window like any other lens's: no panel ground and no rule of its own,
    // which would end inside the window's inset instead of at the page's end.
    expect(column).not.toContain('background');
    expect(column).not.toMatch(/border(-inline|-block)?(-start|-end)?:/);
    expect(source).not.toContain('@media');
    expect(source).not.toContain('display: none');

    const scroller = ruleOf(stylesheet, '.work-list-column__scroll');
    expect(scroller).toContain('flex: 1 1 auto');
    expect(scroller).toContain('min-block-size: 0');
    expect(scroller).toContain('overflow-y: auto');
    expect(scroller).not.toContain('--view-band-block-size');
  });

  it('separates every item with a 1px rule in --color-border', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetail);
    render(WorkListColumn, { projectId: 'pm-mcp-clients', currentPlanId: 'fix-relay' });
    await waitFor(() => expect(screen.getByTestId('work-list-items')).toBeInTheDocument());
    const stylesheet = stylesheetOf(path.resolve(__dirname, './WorkListColumn.svelte'));

    expect(document.querySelector('.work-list-column__item')).not.toBeNull();
    expect(ruleOf(stylesheet, '.work-list-column__item')).toContain(
      'border-block-end: 1px solid var(--color-border)',
    );
  });
});
