import { describe, it, expect, vi } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent } from '@testing-library/svelte';
import RecipeReadyView from './RecipeReadyView.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import { styleRulesOf } from '../../test/templateStyle';

/**
 * The recipe and ready steps as the view fills them: the parameters the server resolved, the
 * proposed title and derived id, and the one Enter that confirms the field. The step's own act is
 * the wizard's, so the view draws none.
 */

const RECIPE = {
  key: 'free',
  name: 'free',
  description: 'A recipe the project offers',
  origin: 'project',
  takes_request: false,
  parameters: [],
};

describe('RecipeReadyView', () => {
  it('draws a parameter with options as a choice and one without options as its reason, with no field', () => {
    render(RecipeReadyView, {
      props: {
        mode: 'parameters',
        recipe: RECIPE,
        parameters: [
          {
            name: 'module',
            options: ['pm-api', 'pm-relay'],
            value: 'pm-api',
            proposed: false,
            available: true,
          },
          { name: 'target', options: [], proposed: false, available: true },
        ],
      },
    });

    expect(screen.getByTestId('parameter-module')).toBeInTheDocument();
    expect(screen.queryByTestId('parameter-target')).toBeNull();
    expect(screen.getByTestId('no-option-target')).toHaveTextContent(
      'target: none the recipe can work on; the recipe cannot run',
    );
  });

  it('says once that a value is proposed, as the hint of its choice (WC-275)', () => {
    render(RecipeReadyView, {
      props: {
        mode: 'parameters',
        recipe: RECIPE,
        parameters: [
          { name: 'depth', options: ['deep'], value: 'deep', proposed: true, available: true },
        ],
      },
    });

    expect(screen.getAllByText('proposed')).toHaveLength(1);
    expect(screen.getByTestId('parameter-depth')).toHaveAccessibleDescription('proposed');
  });

  it('takes its weights and distances from the tokens alone (WC-164)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'RecipeReadyView.svelte'));

    expect(sheet).not.toMatch(/font-weight:\s*\d/);
    expect(sheet).not.toMatch(/var\(--[a-z0-9-]+,/);
  });

  it('draws no act of its own: the step has one primary, and it is the wizard footer’s', () => {
    render(RecipeReadyView, {
      props: {
        mode: 'ready',
        recipe: RECIPE,
        title: 'Review relay',
        planId: 'review-relay',
        onSubmit: vi.fn(),
      },
    });

    expect(screen.getByTestId('ready-title')).toHaveValue('Review relay');
    expect(screen.getByTestId('ready-id')).toHaveValue('review-relay');
    expect(screen.queryByTestId('ready-start-act')).toBeNull();
    expect(screen.getByTestId('recipe-ready').querySelector('.btn--primary')).toBeNull();
  });

  it('asks for a title while there is none, and derives nothing from it yet (WR2-169)', () => {
    render(RecipeReadyView, {
      props: { mode: 'ready', title: '', planId: 'started-work', idFromTitle: true, kind: 'plan' },
    });

    const title = screen.getByTestId('ready-title');
    expect(document.getElementById(title.getAttribute('aria-describedby')!)).toHaveTextContent(
      'Give the plan a title',
    );
    // The id is not from a title that does not exist, and the placeholder of the runtime is no id
    // the work will have: the field shows none.
    expect(screen.queryByText('← from the title')).toBeNull();
    expect(screen.getByTestId('ready-id')).toHaveValue('');
  });

  // What the field shows is the id the work gets: the proposed one only beside the title it was
  // made from, what the person typed, or nothing where the runtime makes it from the title sent.
  it.each([
    ['the proposed id beside the proposed title', 'Relay', null, true, 'relay', true],
    ['no id beside a title that was changed', 'Relay, hardened', null, true, '', true],
    [
      'the id the person typed, and not as one from the title',
      'Relay',
      'my-relay',
      true,
      'my-relay',
      false,
    ],
    ['no id once the typed one was emptied', 'Relay, hardened', '', true, '', true],
    [
      'the id that does not come from the title beside any title',
      'Another',
      null,
      false,
      'relay',
      false,
    ],
  ])('shows %s', (_case, title, typedId, idFromTitle, shown, saysFromTitle) => {
    render(RecipeReadyView, {
      props: {
        mode: 'ready',
        title,
        proposedTitle: 'Relay',
        planId: 'relay',
        typedId,
        idFromTitle,
        kind: 'plan',
      },
    });

    expect(screen.getByTestId('ready-id')).toHaveValue(shown);
    expect(screen.queryAllByText('← from the title')).toHaveLength(saysFromTitle ? 1 : 0);
    expect(screen.queryByText('Give the plan a title')).toBeNull();
  });

  it('says of the free id of a refusal never that it is from the title, and says it again beside a changed title', async () => {
    const props = {
      mode: 'ready' as const,
      title: 'Relay',
      proposedTitle: 'Relay',
      planId: 'relay-auth-2',
      idFromTitle: true,
      proposedIdFree: true,
      kind: 'plan' as const,
    };
    const rendered = render(RecipeReadyView, { props });

    // The runtime proposed this id because the typed one was taken: nothing made it from the title.
    expect(screen.getByTestId('ready-id')).toHaveValue('relay-auth-2');
    expect(screen.queryByText('← from the title')).toBeNull();

    await rendered.rerender({ ...props, title: 'Relay, hardened' });

    // Beside another title the free id is not the work's: the runtime makes one from that title.
    expect(screen.getByTestId('ready-id')).toHaveValue('');
    expect(screen.getByText('← from the title')).toBeInTheDocument();
  });

  it('shows how the epic starts its plans, how many at once and how many common files, together (WR2-175)', () => {
    render(RecipeReadyView, {
      props: {
        mode: 'ready',
        title: 'Relay',
        planId: 'relay',
        kind: 'epic',
        epicAutoStart: true,
        epicAutoStartOrigin: 'project',
        parallelizationScope: 2,
        overlapMaxFiles: 3,
      },
    });

    const values = screen.getByTestId('epic-in-force');
    expect(values).toContainElement(screen.getByTestId('epic-auto-start'));
    expect(values).toHaveTextContent('Starts its plans: by itself (from the project)');
    expect(screen.getByTestId('epic-scope')).toHaveTextContent('Plans at once: 2');
    expect(screen.getByTestId('epic-overlap')).toHaveTextContent('Common files allowed: 3');
    // The values do not sit on the rule under them.
    const css = stylesheetOf(path.resolve(__dirname, './RecipeReadyView.svelte'));
    expect(ruleOf(css, '.recipe-ready__in-force')).toContain('padding-block-end: var(--space-3)');
  });

  it('shows none of an epic’s values for a plan', () => {
    render(RecipeReadyView, {
      props: { mode: 'ready', title: 'Relay', planId: 'relay', kind: 'plan' },
    });

    expect(screen.queryByTestId('epic-in-force')).toBeNull();
  });

  it('submits on Enter through the shared guard, and sends nothing on an IME confirm', async () => {
    const onSubmit = vi.fn();
    render(RecipeReadyView, {
      props: {
        mode: 'ready',
        recipe: RECIPE,
        title: 'Review relay',
        planId: 'review-relay',
        onSubmit,
      },
    });
    const title = screen.getByTestId('ready-title');

    await fireEvent.keyDown(title, { key: 'Enter', isComposing: true });
    await fireEvent.keyDown(title, { key: 'Enter', keyCode: 229 });
    await fireEvent.keyDown(title, { key: 'Enter', shiftKey: true });

    expect(onSubmit).not.toHaveBeenCalled();

    await fireEvent.keyDown(title, { key: 'Enter' });

    expect(onSubmit).toHaveBeenCalledTimes(1);
  });

  it('takes the shared list row separation for the ready sources (D7)', () => {
    const { container } = render(RecipeReadyView, {
      props: {
        mode: 'ready',
        recipe: RECIPE,
        title: 'Review relay',
        planId: 'review-relay',
        sources: [
          {
            source_id: 's-1',
            kind: 'document',
            reference: 'README.md',
            title: 'README',
            state: 'stored',
            trust: 'trusted',
          },
        ],
        onSubmit: vi.fn(),
      },
    });

    const list = container.querySelector('.recipe-ready__sources');
    expect(list).toHaveClass('list-rows');
    expect(list?.querySelector('li')).toHaveClass('list-row');
    expect(screen.getByTestId('ready-sources')).toHaveTextContent('README');

    const sheet = stylesheetOf(path.resolve(__dirname, 'RecipeReadyView.svelte'));
    const body = styleRulesOf(sheet)
      .filter((rule) =>
        rule.selector
          .split(',')
          .map((part) => part.trim())
          .includes('.recipe-ready__source'),
      )
      .map((rule) => rule.body)
      .join('\n');
    expect(body).toContain('border-block-end: 1px solid var(--color-border)');
  });
});
