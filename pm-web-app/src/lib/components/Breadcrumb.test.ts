import path from 'node:path';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/svelte';
import Breadcrumb, { type Crumb } from './Breadcrumb.svelte';
import { buildChain, type ChainFacts } from '../navigation/chain';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';
import type { EpicResource } from '../api/client';

/**
 * `Breadcrumb` (VD-P-05, VD-S-03): the trail in `--color-text-secondary`, the last segment in
 * `--color-text-primary` and marked as the current page, and long ids shortened in the middle on a
 * phone, where a row has little room for a trail.
 */

const LABEL = 'Trail';

const TRAIL = [
  { label: 'Projects', href: '/projects' },
  { label: 'plan-marshall/pm-mcp-clients', href: '/projects/pm-mcp-clients', id: true },
  { label: 'Plan 31: web core components, containers' },
];

const COMPONENT_PATH = path.resolve(__dirname, 'Breadcrumb.svelte');

describe('Breadcrumb', () => {
  it('draws the trail as a list, with links up to the current page', () => {
    render(Breadcrumb, { props: { crumbs: TRAIL, label: LABEL } });

    expect(screen.getAllByRole('link')).toEqual([
      screen.getByRole('link', { name: 'Projects' }),
      screen.getByRole('link', { name: 'plan-marshall/pm-mcp-clients' }),
    ]);
    expect(
      screen.getByText('Plan 31: web core components, containers').closest('[aria-current]'),
    ).toHaveAttribute('aria-current', 'page');
  });

  it('names the trail for a screen reader', () => {
    render(Breadcrumb, { props: { crumbs: TRAIL, label: LABEL } });

    expect(screen.getByRole('navigation', { name: LABEL })).toBeInTheDocument();
  });

  it('keeps the last segment as text, never as a link', () => {
    render(Breadcrumb, { props: { crumbs: TRAIL, label: LABEL } });

    expect(screen.queryByRole('link', { name: /Plan 31/ })).toBeNull();
  });

  it('splits a long identifier before its tail, so a phone shortens it in its middle', () => {
    render(Breadcrumb, { props: { crumbs: TRAIL, label: LABEL } });

    const link = screen.getByRole('link', { name: 'plan-marshall/pm-mcp-clients' });
    expect(link.querySelector('.breadcrumb__head')).toHaveTextContent('plan-marshall/pm-mcp');
    expect(link.querySelector('.breadcrumb__tail')).toHaveTextContent('-clients');
    expect(link).toHaveAttribute('href', '/projects/pm-mcp-clients');
  });

  it('names an identifier that is the current page once, and whole', () => {
    const id = 'plan-that-does-not-exist-here';
    render(Breadcrumb, { props: { crumbs: [{ label: id, id: true }], label: LABEL } });

    const current = document.querySelector('.breadcrumb__current') as HTMLElement;
    expect(current.querySelector('.breadcrumb__text')).toHaveAttribute('aria-hidden', 'true');
    expect(current.querySelector('.sr-only')).toHaveTextContent(id);
  });

  it('splits neither a short identifier nor a label that is copy', () => {
    render(Breadcrumb, {
      props: {
        crumbs: [
          { label: 'TASK-1', id: true, href: '/tasks/1' },
          // One long word, and still copy: only an identifier has a tail that tells two apart.
          { label: 'Plan31webcorecomponentscontainers' },
        ],
        label: LABEL,
      },
    });

    expect(document.querySelector('.breadcrumb__tail')).toBeNull();
    expect(screen.getByText('Plan31webcorecomponentscontainers')).toBeInTheDocument();
  });

  // WR2-038: a phone cut the trail in the middle of a letter, "Laufenc / does-".
  describe('on a phone', () => {
    /** @returns the rules of the phone's one row */
    const phone = (): string => blockOf(stylesheetOf(COMPONENT_PATH), '@media (max-width: 767px)');

    /** @param crumbs the trail @returns which of its segments a phone keeps, and which is the way up */
    function onPhone(crumbs: Crumb[]): string[] {
      render(Breadcrumb, { props: { crumbs, label: LABEL } });
      return Array.from(document.querySelectorAll('.breadcrumb__item')).map((item) => {
        if (item.classList.contains('breadcrumb__item--far')) return 'far';
        return item.classList.contains('breadcrumb__item--up') ? 'up' : 'shown';
      });
    }

    it('keeps the last segment and the one above it, whose mark stands for its name', () => {
      expect(
        onPhone([
          { label: 'Running work', href: '/overview', kind: 'plan' },
          { label: 'pm-mcp-clients', href: '/overview?project=pm-mcp-clients', kind: 'project' },
          { label: 'Fix Relay', kind: 'plan' },
        ]),
      ).toEqual(['far', 'up', 'shown']);
      // The name leaves the row and stays the link's name.
      expect(screen.getByRole('link', { name: /pm-mcp-clients/ })).toBeInTheDocument();
      expect(ruleOf(phone(), '.breadcrumb__item--far')).toMatch(/display:\s*none/);
      expect(ruleOf(phone(), '.breadcrumb__item--up .breadcrumb__text')).toMatch(
        /clip-path:\s*inset\(50%\)/,
      );
    });

    it('keeps the name of a segment above that has no mark, and drops one that leads nowhere', () => {
      expect(
        onPhone([{ label: 'Machine' }, { label: 'System', href: '/system' }, { label: 'Cleanup' }]),
      ).toEqual(['far', 'shown', 'shown']);
      document.body.innerHTML = '';
      expect(onPhone([{ label: 'Machine' }, { label: 'Settings' }])).toEqual(['far', 'shown']);
    });

    it('ends a word that does not fit with an ellipsis, on the box that holds the word', () => {
      expect(ruleOf(phone(), '.breadcrumb__list')).toMatch(/flex-wrap:\s*nowrap/);
      const text = ruleOf(phone(), '.breadcrumb__text,\n    .breadcrumb__head');
      expect(text).toMatch(/overflow:\s*hidden/);
      expect(text).toMatch(/text-overflow:\s*ellipsis/);
      expect(text).toMatch(/white-space:\s*nowrap/);
      expect(ruleOf(phone(), '.breadcrumb__tail')).toMatch(/flex:\s*none/);
    });
  });

  it('keeps the current page as text even when it carries an address', () => {
    render(Breadcrumb, {
      props: {
        crumbs: [
          { label: 'Projects', href: '/projects' },
          { label: 'Plan 31', href: '/plans/31' },
        ],
        label: LABEL,
      },
    });

    expect(screen.getByText('Plan 31').closest('[aria-current]')).toHaveAttribute(
      'aria-current',
      'page',
    );
    expect(screen.queryByRole('link', { name: 'Plan 31' })).toBeNull();
  });

  it('draws two segments that read the same, which a trail must allow', () => {
    render(Breadcrumb, {
      props: {
        crumbs: [{ label: 'Plan', href: '/plans/1' }, { label: 'Plan' }],
        label: LABEL,
      },
    });

    expect(screen.getAllByText('Plan')).toHaveLength(2);
  });

  it('draws each segment with its KindMark when kind is provided (PLAN-144 D2)', () => {
    render(Breadcrumb, {
      props: {
        crumbs: [
          { label: 'Running work', href: '/overview', kind: 'plan' },
          { label: 'Relay Transport', href: '/overview?project=pm-mcp-clients', kind: 'project' },
          { label: 'Relay Hardening', href: '/epics/relay-hardening', kind: 'epic' },
          { label: 'Fix Relay', kind: 'plan' },
        ],
        label: LABEL,
      },
    });

    const marks = Array.from(document.querySelectorAll('.kind-mark'));
    expect(marks).toHaveLength(4);
    expect(marks[0]).toHaveAttribute('data-kind', 'plan');
    expect(marks[1]).toHaveAttribute('data-kind', 'project');
    expect(marks[2]).toHaveAttribute('data-kind', 'epic');
    expect(marks[3]).toHaveAttribute('data-kind', 'plan');
  });

  it('draws the identity mark of a project and an epic in place of the kind icon, hidden beside the name', () => {
    render(Breadcrumb, {
      props: {
        crumbs: [
          { label: 'Running work', href: '/overview', kind: 'plan' },
          {
            label: 'pm-mcp-clients',
            href: '/overview?project=pm-mcp-clients',
            kind: 'project',
            mark: { letters: 'CL', colour: 'indigo' },
          },
          {
            label: 'Relay Hardening',
            href: '/epics/relay-hardening',
            kind: 'epic',
            mark: { letters: 'RH', colour: 'tone:1' },
            projectMark: { letters: 'CL', colour: 'indigo' },
          },
          { label: 'Fix Relay', kind: 'plan' },
        ],
        label: LABEL,
      },
    });

    const project = document.querySelector('.identity-mark') as HTMLElement;
    const epic = document.querySelector('.epic-mark') as HTMLElement;
    expect(project.getAttribute('title')).toBe('CL');
    expect(epic.getAttribute('title')).toBe('RH');
    // The name follows the mark, so the letters are not read before it.
    expect(project.getAttribute('aria-hidden')).toBe('true');
    expect(epic.getAttribute('aria-hidden')).toBe('true');
    expect(screen.getByRole('link', { name: /pm-mcp-clients/ })).toContainElement(project);
    // Only the lens and the plan keep a kind icon.
    expect(
      Array.from(document.querySelectorAll('.kind-mark')).map((mark) =>
        mark.getAttribute('data-kind'),
      ),
    ).toEqual(['plan', 'plan']);
  });

  it('keeps the kind icon for a project and an epic whose record carries no mark', () => {
    render(Breadcrumb, {
      props: {
        crumbs: [
          { label: 'pm-mcp-clients', href: '/overview?project=pm-mcp-clients', kind: 'project' },
          { label: 'Relay Hardening', kind: 'epic', mark: { letters: 'RH', colour: 'tone:1' } },
        ],
        label: LABEL,
      },
    });

    expect(document.querySelector('.identity-mark, .epic-mark')).toBeNull();
    expect(
      Array.from(document.querySelectorAll('.kind-mark')).map((mark) =>
        mark.getAttribute('data-kind'),
      ),
    ).toEqual(['project', 'epic']);
  });

  it('invokes onclick and prevents default navigation when segment is clicked', async () => {
    const onclickSpy = vi.fn();
    render(Breadcrumb, {
      props: {
        crumbs: [
          { label: 'Running work', href: '/overview', kind: 'plan', onclick: onclickSpy },
          { label: 'Fix Relay', kind: 'plan' },
        ],
        label: LABEL,
      },
    });

    const link = screen.getByRole('link', { name: /Running work/i });
    await fireEvent.click(link);

    expect(onclickSpy).toHaveBeenCalled();
  });
});

/** @param locale the language the catalogue is loaded in */
function useCatalogue(locale: 'de' | 'en'): void {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
}

/**
 * @param node the segment element
 * @returns its visible label with the kind mark's word removed
 */
function labelOf(node: Element): string {
  const copy = node.cloneNode(true) as HTMLElement;
  for (const mark of Array.from(copy.querySelectorAll('.kind-mark'))) {
    mark.remove();
  }
  return copy.textContent?.trim() ?? '';
}

/**
 * @param crumbs the trail
 * @returns the rendered labels from the first to the last segment
 */
function renderTrail(crumbs: Crumb[]): string[] {
  render(Breadcrumb, { props: { crumbs, label: 'Where you are' } });
  return Array.from(document.querySelectorAll('.breadcrumb__item')).map(labelOf);
}

/**
 * @param facts the chain facts
 * @param route the route
 * @returns the trail labels and kinds
 */
function trailFor(
  route: Parameters<typeof buildChain>[0],
  facts: ChainFacts,
): { labels: string[]; kinds: Array<string | undefined> } {
  const chain = buildChain(route, facts);
  const crumbs: Crumb[] = chain.map((segment, index) => ({
    label: segment.title,
    kind: segment.kind,
    id: segment.id,
    href: index < chain.length - 1 ? `/crumb-${index}` : undefined,
  }));
  return { labels: renderTrail(crumbs), kinds: chain.map((segment) => segment.kind) };
}

const epic: EpicResource = {
  epic_id: 'relay-hardening',
  project_id: 'pm-mcp-clients',
  display_name: 'pm-mcp-clients',
  state: 'running',
  auto_start: false,
  overlap_max_files: 5,
  scope: 3,
  workstreams: [],
  sources: [],
  landings: 1,
  findings: { new: 0, open: 0, kept: 0 },
  watches: { new: 0, open: 0, kept: 0 },
  tokens: {
    total: {
      total: 200,
      input: 150,
      output: 50,
      measured: true,
      floor: false,
      measured_tasks: 2,
      not_measured_tasks: 0,
    },
    own: {
      total: 50,
      input: 40,
      output: 10,
      measured: true,
      floor: false,
      measured_tasks: 1,
      not_measured_tasks: 0,
    },
    plans: [],
    not_measured: false,
    not_measured_count: 0,
  },
  events: [],
};

describe('Breadcrumb names every object route', () => {
  beforeEach(() => {
    useCatalogue('en');
    document.body.innerHTML = '';
  });

  it('names the project on the project route: lens › project', () => {
    const { labels, kinds } = trailFor('project', {
      projectId: 'pm-mcp-clients',
      projectDisplayName: 'Relay Transport',
    });

    expect(labels).toEqual(['Projects', 'Relay Transport']);
    expect(kinds).toEqual(['project', 'project']);
  });

  it('names the decision on the decision route: lens › decision', () => {
    const { labels, kinds } = trailFor('decision', {
      decisionId: 'Q-42',
      decisionTitle: 'Pick the relay transport',
    } as ChainFacts);

    expect(labels).toEqual(['Decisions', 'Pick the relay transport']);
    expect(kinds).toEqual(['decision', 'decision']);
  });

  it('names the report on the report route: lens › report', () => {
    const { labels, kinds } = trailFor('report', {
      reportId: 'rep-0142',
      reportTitle: 'Fix Relay Transport report',
    } as ChainFacts);

    expect(labels).toEqual(['Reports', 'Fix Relay Transport report']);
    expect(kinds).toEqual(['report', 'report']);
  });

  it('names the epic on the epic route and ends the trail of its decomposition with the decomposition', () => {
    const facts: ChainFacts = {
      epic,
      epicId: 'relay-hardening',
      epicTitle: 'Relay Hardening',
      projectId: 'pm-mcp-clients',
      projectDisplayName: 'Relay Transport',
    };

    const epicTrail = trailFor('epic', facts);
    expect(epicTrail.labels).toEqual(['Running work', 'Relay Transport', 'Relay Hardening']);
    expect(epicTrail.kinds).toEqual(['plan', 'project', 'epic']);

    document.body.innerHTML = '';
    const decompositionTrail = trailFor('decomposition', facts);
    expect(decompositionTrail.labels).toEqual([...epicTrail.labels, 'Decomposition']);
    expect(decompositionTrail.kinds).toEqual([...epicTrail.kinds, undefined]);
  });

  it('names the project on an onboarding run, never "Set up" with an id', () => {
    const { labels, kinds } = trailFor('project-onboarding', {
      projectDisplayName: 'Ent-Cui Setup',
    });

    expect(labels).toEqual(['Projects', 'Ent-Cui Setup']);
    expect(kinds).toEqual(['project', 'project']);
    expect(labels.join(' ')).not.toContain('Set up');
  });

  it('names the plan on the plan route: lens › project › epic › plan', () => {
    const { labels, kinds } = trailFor('plan', {
      planId: 'fix-relay',
      epicId: 'relay-hardening',
      epicTitle: 'Relay Hardening',
      projectId: 'pm-mcp-clients',
      projectDisplayName: 'Relay Transport',
      plan: {
        plan_id: 'fix-relay',
        title: 'Fix Relay Transport',
        project: { project_id: 'pm-mcp-clients', display_name: 'Relay Transport' },
        epic: { epic_id: 'relay-hardening', title: 'Relay Hardening' },
      } as unknown as NonNullable<ChainFacts['plan']>,
    });

    expect(labels).toEqual([
      'Running work',
      'Relay Transport',
      'Relay Hardening',
      'Fix Relay Transport',
    ]);
    expect(kinds).toEqual(['plan', 'project', 'epic', 'plan']);
  });

  it('names the task on the task route: lens › project › epic › plan › task', () => {
    const { labels, kinds } = trailFor('task', {
      planId: 'fix-relay',
      taskId: 'TASK-3',
      taskTitle: 'Verify the socket connection',
      epicId: 'relay-hardening',
      projectId: 'pm-mcp-clients',
      plan: {
        plan_id: 'fix-relay',
        title: 'Fix Relay Transport',
        project: { project_id: 'pm-mcp-clients', display_name: 'Relay Transport' },
        epic: { epic_id: 'relay-hardening', title: 'Relay Hardening' },
      } as unknown as NonNullable<ChainFacts['plan']>,
    });

    expect(labels).toEqual([
      'Running work',
      'Relay Transport',
      'Relay Hardening',
      'Fix Relay Transport',
      'Verify the socket connection',
    ]);
    expect(kinds).toEqual(['plan', 'project', 'epic', 'plan', 'task']);
    expect(screen.getByRole('navigation')).toHaveTextContent('Verify the socket connection');
  });
});
