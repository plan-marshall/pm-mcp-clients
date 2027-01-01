import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, within } from '@testing-library/svelte';
import InboxView from './InboxView.svelte';
import {
  attentionStore,
  ATTENTION_KINDS,
  resetAttention,
  type AttentionItem,
  type AttentionState,
} from '../stores/attention';
import { apiClient, type ProjectSummary } from '../api/client';
import { currentLocale, messagesStore } from '../i18n';
import { runtimeStore } from '../stores/runtime';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * The act word of each kind of the list, as the table of the plan's Deliverable 2 names it in
 * English and in German: the right slot names what the row asks for, never the object again.
 * The supported kinds come from `ATTENTION_KINDS`, so a new kind cannot miss its words here.
 */
type SupportedKind = (typeof ATTENTION_KINDS)[number];
const ACT_WORD: Record<SupportedKind, readonly [string, string]> = {
  decision: ['Decide', 'Entscheiden'],
  waiver: ['Review', 'Prüfen'],
  waits_for_you: ['Answer', 'Antworten'],
  stalled: ['Check', 'Nachsehen'],
  overdue: ['Check', 'Nachsehen'],
  condition: ['Check', 'Nachsehen'],
  integrity_hold: ['Unblock', 'Freigeben'],
  held: ['Unblock', 'Freigeben'],
  landing_failed: ['Check', 'Nachsehen'],
  findings: ['Triage', 'Sichten'],
  setup: ['Set up', 'Einrichten'],
  credential: ['Renew', 'Erneuern'],
  cleanup_due: ['Clean up', 'Aufräumen'],
  disk_short: ['Show the disk', 'Festplatte anzeigen'],
  kit_refused: ['Confirm', 'Bestätigen'],
  other: ['Open', 'Öffnen'],
};
/** A refused kit item draws no act: the app has no page of the kit yet, its row says the command. */
const ACT_WORDS: ReadonlyArray<readonly [SupportedKind, string, string]> = ATTENTION_KINDS.filter(
  (kind) => kind !== 'kit_refused',
).map((kind) => [kind, ACT_WORD[kind][0], ACT_WORD[kind][1]] as const);

/**
 * The start page's list (needs-and-find.adoc, The List in the Frame): the rows in the served order,
 * the reason of each item, the decision without one, the second line and the act; and the empty
 * state with the running work.
 */

/**
 * @param overrides the item's own fields
 * @returns one item of the list, as the store keeps it
 */
function itemOf(overrides: Partial<AttentionItem> = {}): AttentionItem {
  return {
    kind: 'cleanup_due',
    link: '/api/v1/system/cleanup',
    project: null,
    epic: null,
    plan: null,
    since: '2026-10-15T08:00:00Z',
    blocks: 'nothing',
    ...overrides,
  };
}

/**
 * @param items the items the list holds
 * @param extra the rest of the state
 */
function seedList(items: AttentionItem[], extra: Partial<AttentionState> = {}): void {
  attentionStore.set({
    items,
    total: items.length,
    page: 1,
    hasOlder: false,
    loaded: true,
    isLoading: false,
    loadError: null,
    leftNotice: null,
    leftSeq: 0,
    ...extra,
  });
}

/**
 * @param project a project of the summary
 * @returns its sum-able counts for the fixture
 */
function projectOf(project: Partial<ProjectSummary> & { project_id: string }): ProjectSummary {
  return {
    display_name: project.project_id,
    active_plans_count: 0,
    active_epics_count: 0,
    needs_operator_count: 0,
    setup_needs_operator: false,
    ...project,
  };
}

describe('InboxView component', () => {
  beforeEach(() => {
    localStorage.clear();
    resetAttention();
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('shows a short disk with the machine mark, its free space and the jobs that wait, and opens it', async () => {
    seedList([
      itemOf({
        kind: 'disk_short',
        link: '/api/v1/system',
        blocks: 'task',
        disk: {
          machine_store: false,
          projects: [{ id: 'pm-mcp-core', title: 'pm-mcp-core' }],
          free_bytes: 3328599654,
          short: true,
          jobs_waiting: 4,
        },
      }),
    ]);

    render(InboxView);

    const row = screen.getByTestId('inbox-row');
    expect(within(row).getByRole('link', { name: 'disk of pm-mcp-core' })).toHaveAttribute(
      'href',
      '/system#disks',
    );
    expect(row).toHaveTextContent('! disk almost full');
    expect(within(row).getByTestId('inbox-disk')).toHaveTextContent('3.1 GB free · 4 jobs wait');
    expect(row.querySelector('.inbox__marks')).toHaveTextContent('machine');
    expect(row.querySelector('.inbox__path')).toBeNull();
    expect(
      within(row).getByRole('button', { name: 'Show the disk: disk of pm-mcp-core' }),
    ).toBeVisible();
  });

  it('says the command for a refused kit item, whose page the app has not yet', () => {
    seedList([itemOf({ kind: 'kit_refused', link: '/api/v1/kit/items/github' })]);

    render(InboxView);

    const row = screen.getByTestId('inbox-row');
    expect(row).toHaveTextContent('github');
    expect(row).toHaveTextContent('! kit item refused');
    expect(within(row).getByTestId('inbox-command')).toHaveTextContent('in the terminal: kit');
    expect(within(row).queryByRole('button')).toBeNull();
    expect(within(row).queryByRole('link')).toBeNull();
  });

  it('draws the rows in the served order, blocking first, with their reason', () => {
    seedList([
      itemOf({
        kind: 'decision',
        link: '/api/v1/plans/drop-legacy-api',
        project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients' },
        plan: { id: 'drop-legacy-api', title: 'Drop the legacy endpoints' },
        blocks: 'plan',
      }),
      itemOf(),
    ]);

    render(InboxView);

    const rows = screen.getAllByTestId('inbox-row');
    expect(rows).toHaveLength(2);
    expect(rows[0]).toHaveTextContent('Drop the legacy endpoints');
    expect(rows[1]).toHaveTextContent('cleanup');

    // A decision carries no reason badge; the machine's own cleanup item carries its reason.
    expect(within(rows[0]).queryByText(/cleanup due/)).toBeNull();
    expect(rows[0].querySelector('.reason-badge')).toBeNull();
    expect(rows[1].querySelector('.reason-badge')).toHaveTextContent('cleanup due');
  });

  it('carries the second line of every row: the path, the since and what it blocks', () => {
    seedList([
      itemOf({
        kind: 'findings',
        link: '/api/v1/epics/relay-hardening',
        project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients' },
        epic: { id: 'relay-hardening', title: 'Relay Hardening' },
        blocks: 'epic',
      }),
    ]);

    render(InboxView);

    const detail = screen.getByTestId('inbox-detail');
    // The row's title already names the epic, so the path is what lies above it.
    expect(detail).toHaveTextContent('pm-mcp-clients');
    expect(detail).not.toHaveTextContent('pm-mcp-clients ›');
    expect(detail).toHaveTextContent('waits since');
    expect(detail).toHaveTextContent('blocks the epic');
  });

  it('words what an item blocks with the decision words, nothing through blocks nothing', () => {
    seedList([
      itemOf({ kind: 'credential', link: '/api/v1/credentials/github', blocks: 'nothing' }),
      itemOf({
        kind: 'condition',
        link: '/api/v1/plans/relay-metrics',
        plan: { id: 'relay-metrics', title: 'Relay metrics' },
        blocks: 'landing-train',
      }),
      itemOf({
        kind: 'condition',
        link: '/api/v1/plans/session-log',
        plan: { id: 'session-log', title: 'Session log' },
        blocks: 'constructor',
      }),
    ]);

    render(InboxView);

    const rows = screen.getAllByTestId('inbox-row');
    expect(within(rows[0]).getByTestId('inbox-detail')).toHaveTextContent('blocks nothing');
    // A value outside the vocabulary shows the unknown word, never a raw key or a plan claim; an
    // inherited object property is no key either.
    expect(within(rows[1]).getByTestId('inbox-detail')).toHaveTextContent('unknown');
    expect(within(rows[1]).getByTestId('inbox-detail')).not.toHaveTextContent('blocks the plan');
    expect(within(rows[2]).getByTestId('inbox-detail')).toHaveTextContent('unknown');
  });

  it('shows the unknown word for an item whose blocks the wire omits', () => {
    seedList([
      itemOf({ kind: 'credential', link: '/api/v1/credentials/github', blocks: undefined }),
    ]);

    render(InboxView);

    const detail = screen.getByTestId('inbox-detail');
    expect(detail).toHaveTextContent('unknown');
    expect(detail).not.toHaveTextContent('blocks the plan');
  });

  it('offers the act of each place as a button, and the due cleanup opens the cleanup job', () => {
    seedList([itemOf()]);

    render(InboxView);

    const row = screen.getByTestId('inbox-row');
    expect(row.querySelector('a')).toHaveAttribute('href', '/system/cleanup');
    // The machine's own item has no title, so its act is named by the item's own word.
    expect(
      within(row).getByRole('button', { name: 'Clean up: cleanup' }).textContent?.trim(),
    ).toBe('Clean up');
  });

  describe('three decisions of one plan', () => {
    const DECISIONS = ['Q-009', 'Q-010', 'Q-011'] as const;

    /** Seeds three decisions that differ in nothing but the decision their link names. */
    function seedDecisionsOfOnePlan(): void {
      seedList(
        DECISIONS.map((id) =>
          itemOf({
            kind: 'decision',
            link: `/api/v1/plans/fix-relay/decisions/${id}`,
            project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients' },
            epic: { id: 'relay-hardening', title: 'Relay Hardening' },
            plan: { id: 'drop-legacy-api', title: 'Drop the legacy endpoints' },
            blocks: 'plan',
          }),
        ),
      );
    }

    /**
     * @param row one row of the list
     * @returns the row's own text, as a person reads it, with its whitespace collapsed
     */
    function textOf(row: HTMLElement): string {
      return (row.textContent ?? '').replace(/\s+/g, ' ').trim();
    }

    it('tells their rows apart by the decision’s id in the detail line', () => {
      seedDecisionsOfOnePlan();

      render(InboxView);

      const rows = screen.getAllByTestId('inbox-row');
      expect(rows).toHaveLength(3);
      // One plan, one title: the title alone cannot tell the rows apart.
      for (const row of rows) {
        expect(row.querySelector('.row-link__title')?.textContent?.trim()).toBe(
          'Drop the legacy endpoints',
        );
      }
      expect(new Set(rows.map(textOf)).size).toBe(3);
      DECISIONS.forEach((id, index) => {
        const detail = within(rows[index]).getByTestId('inbox-detail');
        expect(within(detail).getByTestId('inbox-decision-id').textContent?.trim()).toBe(id);
        // The id leads the line, before the path of the object the decision belongs to.
        expect(textOf(detail).startsWith(`${id} pm-mcp-clients › Relay Hardening`)).toBe(true);
      });
    });

    it.each([
      ['en', 'Decide'],
      ['de', 'Entscheiden'],
    ] as const)('names each act with the row’s title and the decision’s id (%s)', (locale, word) => {
      currentLocale.set(locale);
      messagesStore.set(loadMessages(locale));
      seedDecisionsOfOnePlan();

      render(InboxView);

      const acts = screen.getAllByTestId('inbox-row').map((row) => within(row).getByRole('button'));
      const names = acts.map((act) => act.getAttribute('aria-label'));
      expect(names).toEqual(DECISIONS.map((id) => `${word}: Drop the legacy endpoints, ${id}`));
      expect(new Set(names).size).toBe(3);
      for (const id of DECISIONS) {
        // The name a screen reader announces finds exactly one act.
        expect(
          screen
            .getByRole('button', { name: `${word}: Drop the legacy endpoints, ${id}` })
            .textContent?.trim(),
        ).toBe(word);
      }
      currentLocale.set('en');
      messagesStore.set(loadMessages('en'));
    });

    it('shows no id for a decision whose link names its plan', () => {
      seedList([
        itemOf({
          kind: 'decision',
          link: '/api/v1/plans/drop-legacy-api',
          project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients' },
          plan: { id: 'drop-legacy-api', title: 'Drop the legacy endpoints' },
          blocks: 'plan',
        }),
      ]);

      render(InboxView);

      const row = screen.getByTestId('inbox-row');
      expect(within(row).queryByTestId('inbox-decision-id')).toBeNull();
      expect(
        within(row).getByRole('button', { name: 'Decide: Drop the legacy endpoints' }),
      ).toBeInTheDocument();
    });
  });

  it('names the act each kind asks for in the right slot and keeps a decision row’s title', () => {
    for (const locale of ['en', 'de'] as const) {
      currentLocale.set(locale);
      messagesStore.set(loadMessages(locale));
      seedList(
        ACT_WORDS.map(([kind]) =>
          itemOf({
            kind,
            link:
              kind === 'decision' ? '/api/v1/plans/fix-relay/decisions/Q-009' : `/api/v1/plans/plan-${kind}`,
            project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients' },
            plan: { id: `plan-${kind}`, title: 'Drop the legacy endpoints' },
            blocks: 'plan',
          }),
        ),
      );

      const { unmount } = render(InboxView);
      const rows = screen.getAllByTestId('inbox-row');
      ACT_WORDS.forEach(([kind, en, de], index) => {
        const row = rows[index];
        const act = within(row).getByRole('button');
        const word = locale === 'en' ? en : de;
        expect(act.textContent?.trim(), `${locale}: ${kind}`).toBe(word);
        // The accessible name starts with the word as it is shown, then names the row.
        expect(act.getAttribute('aria-label'), `${locale}: ${kind}`).toBe(
          kind === 'decision'
            ? `${word}: Drop the legacy endpoints, Q-009`
            : `${word}: Drop the legacy endpoints`,
        );
        // The right slot names the act, never the row's own title again.
        expect(act.textContent?.trim(), `${locale}: ${kind}`).not.toBe('Drop the legacy endpoints');
        // A decision row carries its title beside the act word.
        expect(row.querySelector('.row-link__title')?.textContent?.trim()).toBe(
          'Drop the legacy endpoints',
        );
      });
      unmount();
    }
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
  });

  describe('the identity marks of the rows', () => {
    const CL = { letters: 'CL', colour: 'indigo' };
    const RH = { letters: 'RH', colour: 'tone:1' };

    it('puts the project’s mark first in a row of a plan, named by its letters, before the plan’s icon', () => {
      seedList([
        itemOf({
          kind: 'decision',
          link: '/api/v1/plans/drop-legacy-api',
          project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients', mark: CL },
          plan: { id: 'drop-legacy-api', title: 'Drop the legacy endpoints' },
          blocks: 'plan',
        }),
      ]);

      render(InboxView);

      const marks = screen.getByTestId('inbox-row').querySelector('.inbox__marks') as HTMLElement;
      // The row's title names the plan, not the project: the letters are the mark's name here.
      const mark = within(marks).getByRole('img', { name: 'CL' });
      const icon = marks.querySelector('.kind-mark') as HTMLElement;
      expect(icon).toHaveAttribute('data-kind', 'plan');
      expect(mark.compareDocumentPosition(icon) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    });

    it('draws the epic’s mark on its project’s tile in place of the epic icon in a row of an epic', () => {
      seedList([
        itemOf({
          kind: 'held',
          link: '/api/v1/epics/relay-hardening',
          project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients', mark: CL },
          epic: { id: 'relay-hardening', title: 'Relay Hardening', mark: RH },
          blocks: 'epic',
        }),
      ]);

      render(InboxView);

      const row = screen.getByTestId('inbox-row');
      const mark = row.querySelector('.epic-mark') as HTMLElement;
      expect(mark).toHaveAttribute('title', 'RH');
      // The epic's title follows, so the letters are not read before it; the kind's word stays.
      expect(mark).toHaveAttribute('aria-hidden', 'true');
      expect(row.querySelector('.kind-mark')).toBeNull();
      expect(row.querySelector('.subject-mark')).toHaveTextContent('epic');
    });

    it('draws the project’s mark in place of the project icon in a row of the project itself', () => {
      seedList([
        itemOf({
          kind: 'setup',
          link: '/api/v1/projects/pm-mcp-clients',
          project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients', mark: CL },
          blocks: 'setup',
        }),
      ]);

      render(InboxView);

      const row = screen.getByTestId('inbox-row');
      expect(row.querySelector('.identity-mark')).toHaveAttribute('title', 'CL');
      expect(row.querySelectorAll('.identity-mark')).toHaveLength(1);
      expect(row.querySelector('.kind-mark')).toBeNull();
    });

    it('draws the kind icon, and no mark, for a project and an epic whose records carry none', () => {
      seedList([
        itemOf({
          kind: 'decision',
          link: '/api/v1/plans/drop-legacy-api',
          project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients' },
          plan: { id: 'drop-legacy-api', title: 'Drop the legacy endpoints' },
          blocks: 'plan',
        }),
        itemOf({
          kind: 'held',
          link: '/api/v1/epics/relay-hardening',
          project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients' },
          epic: { id: 'relay-hardening', title: 'Relay Hardening' },
          blocks: 'epic',
        }),
        itemOf({
          kind: 'setup',
          link: '/api/v1/projects/pm-mcp-core',
          project: { id: 'pm-mcp-core', title: 'pm-mcp-core' },
          blocks: 'setup',
        }),
      ]);

      render(InboxView);

      const rows = screen.getAllByTestId('inbox-row');
      expect(document.querySelector('.identity-mark, .epic-mark')).toBeNull();
      expect(
        rows.map((row) =>
          Array.from(row.querySelectorAll('.kind-mark')).map((icon) => icon.getAttribute('data-kind')),
        ),
      ).toEqual([['plan'], ['epic'], ['project']]);
    });

    it('reads the projects of the empty list again when a mark changed', async () => {
      seedList([]);
      const read = vi
        .spyOn(apiClient, 'getProjects')
        .mockResolvedValueOnce({
          projects: [projectOf({ project_id: 'pm-mcp-clients', active_plans_count: 2, mark: CL })],
        })
        .mockResolvedValue({
          projects: [
            projectOf({
              project_id: 'pm-mcp-clients',
              active_plans_count: 2,
              mark: { letters: 'C2', colour: 'rust' },
            }),
          ],
        });
      render(InboxView);
      const running = await screen.findByTestId('inbox-running-projects');
      expect(running.querySelector('.identity-mark')).toHaveAttribute('title', 'CL');

      runtimeStore.update((s) => ({ ...s, identityMarkChanges: (s.identityMarkChanges ?? 0) + 1 }));

      await vi.waitFor(() =>
        expect(
          screen.getByTestId('inbox-running-projects').querySelector('.identity-mark'),
        ).toHaveAttribute('title', 'C2'),
      );
      expect(read).toHaveBeenCalledTimes(2);
    });

    it('draws the mark of each project with running work in the empty list', async () => {
      seedList([]);
      vi.spyOn(apiClient, 'getProjects').mockResolvedValue({
        projects: [
          projectOf({ project_id: 'pm-mcp-clients', active_plans_count: 2, mark: CL }),
          projectOf({ project_id: 'pm-mcp-core', active_epics_count: 1 }),
        ],
      });

      render(InboxView);

      const running = await screen.findByTestId('inbox-running-projects');
      const rows = within(running).getAllByRole('listitem');
      expect(rows[0].querySelector('.identity-mark')).toHaveAttribute('title', 'CL');
      expect(rows[0].querySelector('.kind-mark')).toBeNull();
      expect(rows[1].querySelector('.identity-mark')).toBeNull();
      expect(rows[1].querySelector('.kind-mark')).toHaveAttribute('data-kind', 'project');
    });
  });

  it('names the empty list and the running work per project', async () => {
    seedList([]);
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({
      projects: [
        projectOf({ project_id: 'pm-mcp-clients', active_plans_count: 2 }),
        projectOf({ project_id: 'quiet' }),
      ],
    });

    render(InboxView);

    expect(await screen.findByText('Nothing waits for you.')).toBeInTheDocument();
    const running = await screen.findByTestId('inbox-running-projects');
    expect(running).toHaveTextContent('pm-mcp-clients');
    // The overview's own sentence names the counts, never two naked figures.
    expect(running).toHaveTextContent('2 plans');
    expect(running).not.toHaveTextContent('quiet');
  });

  it('shows the failure of a refresh even when the list is empty', () => {
    seedList([], { loaded: true, loadError: 'network_offline' });

    render(InboxView);

    expect(screen.getByTestId('inbox-error')).toBeInTheDocument();
    // "Nothing waits for you." is a claim the failed read cannot make.
    expect(screen.queryByTestId('inbox-empty')).toBeNull();
  });

  it('offers Show more only where the runtime reports an older page', async () => {
    seedList([itemOf()], { hasOlder: true, total: 2 });

    render(InboxView);

    expect(screen.getByTestId('inbox-more')).toHaveTextContent('Show more');
    expect(screen.getByTestId('inbox-count')).toHaveTextContent('! 2');
  });
});
