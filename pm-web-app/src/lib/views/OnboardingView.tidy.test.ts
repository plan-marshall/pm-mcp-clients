import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { render, screen, within } from '@testing-library/svelte';
import OnboardingView from './OnboardingView.svelte';
import { arrange, scenarioState, speak } from '../test/onboardingScenario';
import { ruleOf, stylesheetOf, withoutComments } from '../test/stylesheet';

/**
 * The rules the screens of the setup share: no invented word, a key on every list, one rule for a
 * list's role, no stale remark, and the type scale's tokens.
 */

/** @param name a screen's file name @returns its absolute path */
function screenPath(name: string): string {
  return path.resolve(__dirname, 'onboarding', name);
}

/** @param name a screen's file name @returns its source */
function sourceOf(name: string): string {
  return fs.readFileSync(screenPath(name), 'utf-8');
}

beforeEach(() => {
  localStorage.clear();
  localStorage.setItem('pm_device_secret', 'secret123');
  speak('en');
});

afterEach(() => {
  vi.restoreAllMocks();
});

describe('no screen invents a word the state did not report (WC-190)', () => {
  it('names no role at work where the state reports none', () => {
    arrange(
      scenarioState('catalogue.advise', { role: undefined, harness: 'Claude Code', model: 'm' }),
    );

    render(OnboardingView);

    expect(document.body).not.toHaveTextContent('steward is working');
    expect(screen.getByTestId('waiting-mark')).toHaveTextContent('Working …');
  });

  it('prints an aspect the catalogue does not know as the runtime reports it', () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => {});
    arrange(
      scenarioState('auto.result', {
        results: [{ aspect: 'new_aspect', value: 'a value', reason: 'default' }],
      }),
    );

    render(OnboardingView);

    const table = screen.getByTestId('auto-result');
    expect(table).toHaveTextContent('new_aspect');
    expect(table).not.toHaveTextContent('New aspect');
    expect(warn).not.toHaveBeenCalled();
  });

  it('names an aspect the catalogue does not know as reported on the act below the result too', () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => {});
    const state = scenarioState('auto.result', { results: [] });
    const envelope = state.operator as { links: Record<string, unknown>[] };
    const unknown = { id: 'change:weather', rel: 'alt', method: 'POST', href: '/weather' };
    arrange({
      ...state,
      links: { ...state.links, 'change:weather': { href: '/weather', next: 'auto.result' } },
      operator: { ...envelope, links: [...envelope.links, unknown] },
    } as typeof state);

    render(OnboardingView);

    expect(screen.getByRole('button', { name: 'Change weather' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Change Language' })).toBeInTheDocument();
    expect(document.body).not.toHaveTextContent(/onboard\.auto|Weather/);
    expect(warn).not.toHaveBeenCalled();
  });

  it('keeps the lines of the result apart where two of them name no aspect', () => {
    arrange(
      scenarioState('auto.result', {
        results: [
          { value: 'first', reason: 'default' },
          { value: 'second', reason: 'default' },
          { aspect: 'language', value: 'third', reason: 'default' },
          { aspect: 'language', value: 'fourth', reason: 'default' },
        ],
      }),
    );

    render(OnboardingView);

    const rows = within(screen.getByTestId('auto-result')).getAllByRole('row').slice(1);
    expect(rows.map((row) => row.children[1].textContent)).toEqual([
      'first',
      'second',
      'third',
      'fourth',
    ]);
  });
});

describe('no list is keyed by the object the state served (review H14)', () => {
  it.each([
    'AutoResultScreen.svelte',
    'SummaryScreen.svelte',
    'HarnessConfirmScreen.svelte',
    'HarnessNoneScreen.svelte',
    'ProbeFailedScreen.svelte',
  ])('keys the rows of %s through keyedRows', (name) => {
    const source = sourceOf(name);
    // The each blocks over what the state served; the links of a state carry their own id.
    const served = (source.match(/\{#each .*\}$/gm) ?? []).filter(
      (block) => !/\((id|link\.id)\)\}$/.test(block),
    );

    expect(source).toContain("from './keyedRows'");
    expect(served.length).toBeGreaterThan(0);
    for (const block of served) {
      expect(block).toMatch(/ as \{ row: \w+, key \} \(key\)\}$/);
    }
  });

  it('draws a summary whose aspects carry no step, each on its own row', () => {
    arrange(
      scenarioState('onboard.summary', {
        aspects: [{ summary: 'one' }, { summary: 'two' }, { step: 1, summary: 'three' }],
      }),
    );

    render(OnboardingView);

    expect(within(screen.getByTestId('setup-summary')).getAllByRole('listitem')).toHaveLength(3);
  });
});

describe('every list of a screen is keyed (WC-185)', () => {
  const SCREENS = [
    'AutoResultScreen.svelte',
    'CompletedScreen.svelte',
    'ModeScreen.svelte',
    'SummaryScreen.svelte',
    'WorkingScreen.svelte',
  ];

  it.each(SCREENS)('keys every each block of %s', (name) => {
    const blocks = sourceOf(name).match(/\{#each .*\}$/gm) ?? [];

    expect(blocks.length).toBeGreaterThan(0);
    for (const block of blocks) {
      expect(block).toMatch(/\(\S[^()]*\)\}$/);
    }
  });
});

describe('a list without markers keeps its role by one rule (WC-278)', () => {
  it('gives the steps of the finished setup the role of a list', () => {
    arrange(scenarioState('onboard.completed', { completed_steps: 8 }), { completedSteps: 8 });

    render(OnboardingView);

    expect(screen.getByTestId('completed-steps')).toHaveAttribute('role', 'list');
  });

  it('gives the summary of the setup the role of a list', () => {
    arrange(scenarioState('onboard.summary'));

    render(OnboardingView);

    expect(screen.getByTestId('setup-summary')).toHaveAttribute('role', 'list');
  });

  it.each(['CompletedScreen.svelte', 'SummaryScreen.svelte', 'SpeechLine.svelte'])(
    'spreads the role on every list of %s, as the result screen does',
    (name) => {
      const lists = sourceOf(name).match(/<ul[^>]*>/g) ?? [];

      expect(lists.length).toBeGreaterThan(0);
      for (const list of lists) {
        expect(list).toContain('{...listRole}');
      }
    },
  );
});

describe('no remark of a screen names what it does not draw (WC-279)', () => {
  it('does not say that the mode screen draws the summary', () => {
    expect(sourceOf('ModeScreen.svelte')).not.toContain('onboard.summary');
  });

  it('keeps no rule for the result table’s act on a phone', () => {
    expect(stylesheetOf(screenPath('AutoResultScreen.svelte'))).not.toContain('@media');
  });
});

describe('the screens take their weights and sizes from the tokens (WC-191)', () => {
  const screensCss = withoutComments(sourceOf('screens.css'));

  it('writes no weight of its own in the screens’ stylesheet', () => {
    const weights = screensCss.match(/font-weight:\s*[^;]+;/g) ?? [];

    expect(weights.length).toBeGreaterThan(0);
    for (const weight of weights) {
      expect(weight).toMatch(/font-weight:\s*var\(--weight-(regular|medium|semibold)\);/);
    }
  });

  it('sizes the badge of the finished setup with a token', () => {
    const badge = ruleOf(screensCss, '.badge-success');

    expect(badge).toMatch(/width:\s*var\(--space-12\);/);
    expect(badge).toMatch(/height:\s*var\(--space-12\);/);
    expect(badge).not.toMatch(/\d(rem|px)/);
  });

  it('writes no weight of its own in the speech line', () => {
    const weights =
      withoutComments(stylesheetOf(screenPath('SpeechLine.svelte'))).match(
        /font-weight:\s*[^;]+;/g,
      ) ?? [];

    for (const weight of weights) {
      expect(weight).toMatch(/font-weight:\s*var\(--weight-(regular|medium|semibold)\);/);
    }
    expect(weights.length).toBeGreaterThan(0);
  });
});
