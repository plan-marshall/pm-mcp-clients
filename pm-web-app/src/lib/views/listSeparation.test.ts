import { describe, it, expect } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { stylesheetOf, withoutComments } from '../test/stylesheet';
import { styleRulesOf } from '../../test/templateStyle';

/**
 * The list separation rule of `components.adoc` § Lists and rows on the views that draw their own
 * lists: every list closes each element with a 1px rule in `--color-border`, including the last,
 * and a grouped list closes its group head with the same rule.
 */

const COMPONENTS = path.resolve(__dirname, '../components');
const VIEWS = path.resolve(__dirname, './');

function bodyOf(dir: string, file: string, selector: string): string {
  const target = path.resolve(dir, file);
  const css = file.endsWith('.css')
    ? withoutComments(fs.readFileSync(target, 'utf-8'))
    : stylesheetOf(target);
  return styleRulesOf(css)
    .filter((rule) => rule.selector.includes(selector))
    .map((rule) => rule.body)
    .join('\n');
}

const RULE = 'border-block-end: 1px solid var(--color-border)';

describe('list separation on the views', () => {
  it.each([
    ['ReportsView.svelte', VIEWS, '.items-list', 'gap: 0'],
    ['ReportsView.svelte', VIEWS, '.report-card', RULE],
    ['InboxView.svelte', VIEWS, '.inbox__rows', 'gap: 0'],
    ['InboxView.svelte', VIEWS, '.inbox__projects', 'gap: 0'],
    ['DecisionView.svelte', VIEWS, '.decisions-group__rows', 'gap: 0'],
    ['DecisionView.svelte', VIEWS, '.decisions-group__head', RULE],
    ['ProjectExplorerView.svelte', VIEWS, '.project-rows', 'gap: 0'],
    ['ProjectExplorerView.svelte', VIEWS, '.setting-row', RULE],
    ['ProjectExplorerView.svelte', VIEWS, '.setup-step', RULE],
    ['OverviewView.svelte', VIEWS, '.plan-cards', 'gap: 0'],
    ['OverviewView.svelte', VIEWS, '.project-row', RULE],
    ['OverviewView.svelte', VIEWS, '.alongside-row', RULE],
    ['FlowRail.svelte', COMPONENTS, '.flow-rail__node', RULE],
    ['NodeNarrative.svelte', COMPONENTS, '.node-narrative__tasks', 'gap: 0'],
    ['NodeNarrative.svelte', COMPONENTS, '.child-task', RULE],
    ['PlanSettingsModal.svelte', COMPONENTS, '.settings-modal__group', 'gap: 0'],
    ['PlanSettingsModal.svelte', COMPONENTS, '.settings-modal__row', RULE],
    ['FindingsReviewModal.svelte', COMPONENTS, '.review-modal__list', 'gap: 0'],
    ['FindingsReviewModal.svelte', COMPONENTS, '.review-modal__list li', RULE],
    ['FindingsReviewModal.svelte', COMPONENTS, '.review-modal__rules li', RULE],
    ['StepBar.svelte', COMPONENTS, '.step-bar__item', RULE],
    ['CommandPalette.svelte', path.resolve(__dirname, '../shell'), '.command-palette__list', 'gap: 0'],
    ['CommandPalette.svelte', path.resolve(__dirname, '../shell'), '.command-palette__row', RULE],
    ['ChatTranscript.svelte', COMPONENTS, '.chat-transcript__log', 'gap: 0'],
    ['ChatTurn.svelte', COMPONENTS, '.chat-turn', RULE],
    ['SystemView.svelte', VIEWS, '.metrics-list', 'gap: 0'],
    ['SystemView.svelte', VIEWS, '.metric-row', RULE],
    ['SystemView.svelte', VIEWS, '.upgrade-step', RULE],
    ['SettingsView.svelte', VIEWS, '.aspect-list', 'gap: 0'],
    ['SettingsView.svelte', VIEWS, '.aspect-row', RULE],
    ['CleanupView.svelte', VIEWS, '.item-row', RULE],
    ['CompletionReportView.svelte', VIEWS, '.deliverables-list', 'gap: 0'],
    ['CompletionReportView.svelte', VIEWS, '.deliverable-item', RULE],
    ['CompletionReportView.svelte', VIEWS, '.own-call-item', RULE],
    ['CompletionReportView.svelte', VIEWS, '.waste-item', RULE],
    ['EpicView.svelte', VIEWS, '.workstream__rows', 'gap: 0'],
    ['EpicView.svelte', VIEWS, '.landing-item', RULE],
    ['EpicView.svelte', VIEWS, '.event-item', RULE],
    ['EpicDecompositionView.svelte', VIEWS, '.read-back ul', 'gap: 0'],
    ['EpicDecompositionView.svelte', VIEWS, '.read-back__row', RULE],
    ['EpicDecompositionView.svelte', VIEWS, '.workstream__title', RULE],
    ['DecompositionReviewView.svelte', VIEWS, '.decomposition-review__rows', 'gap: 0'],
    ['DecompositionReviewView.svelte', VIEWS, '.decomposition-review__row', RULE],
    ['DecompositionReviewView.svelte', VIEWS, '.decomposition-review__stream-title', RULE],
    ['StartView.svelte', VIEWS, '.start-view__recipes', 'gap: 0'],
    ['StartView.svelte', VIEWS, '.start-view__recipe', RULE],
    ['ProjectOnboardingView.svelte', VIEWS, '.step-line__item', RULE],
    ['onboarding/RolesReview.svelte', VIEWS, '.roles-group__list', 'gap: 0'],
    ['onboarding/RolesReview.svelte', VIEWS, '.roles-row', RULE],
    ['onboarding/HarnessNoneScreen.svelte', VIEWS, '.harness-none__install', 'gap: 0'],
    ['onboarding/HarnessNoneScreen.svelte', VIEWS, '.harness-install', RULE],
  ])('%s :: %s carries %s', (file, dir, selector, expected) => {
    expect(bodyOf(dir, file, selector)).toContain(expected);
  });

  it.each([
    ['completed-list', '.completed-list', 'gap: 0'],
    ['completed-row', '.completed-row', RULE],
    ['steps-overview', '.steps-overview', 'gap: 0'],
    ['steps-overview items', '.steps-overview li', RULE],
    ['result-list', '.result-list', 'gap: 0'],
    ['result-list item', '.result-list__item', RULE],
    ['detail-list', '.detail-list', 'gap: 0'],
    ['detail-row', '.detail-row', RULE],
  ])('the onboarding screens %s carries %s', (_name, selector, expected) => {
    expect(bodyOf(VIEWS, 'onboarding/screens.css', selector)).toContain(expected);
  });

  it('keeps the last Cleanup row rule, never removing it', () => {
    const css = stylesheetOf(path.resolve(VIEWS, 'CleanupView.svelte'));

    expect(css).not.toContain('border-bottom: none');
  });

  it.each([
    ['ReportsView.svelte', VIEWS, '.project-header'],
    ['ReportsView.svelte', VIEWS, '.epic-header'],
    ['EpicView.svelte', VIEWS, '.workstream__title'],
    ['EpicView.svelte', VIEWS, '.section-title'],
  ])('the group head %s :: %s draws a closing rule', (file, dir, selector) => {
    expect(bodyOf(dir, file, selector)).toContain(RULE);
  });

  it.each([
    ['NodeNarrative.svelte', COMPONENTS, '.child-task'],
  ])('the tinted row %s :: %s keeps inline padding beside the tint', (file, dir, selector) => {
    expect(bodyOf(dir, file, selector)).toContain('padding-inline: var(--space-2)');
  });

  it('draws the plans of an epic and the ended work of a project as RowLink rows, which carry the rule', () => {
    // These rows were plain rows with a rule of their own; they are the shared row now, so the
    // rule, the inline padding beside the tint and the hover are `RowLink`'s (RowLink.test.ts).
    const epic = fs.readFileSync(path.resolve(VIEWS, 'EpicView.svelte'), 'utf-8');
    expect(epic).toMatch(/class="workstream__row"[\s\S]*?<RowLink/);
    const projects = fs.readFileSync(path.resolve(VIEWS, 'ProjectExplorerView.svelte'), 'utf-8');
    expect(projects).toMatch(/data-testid="project-ended-\{[^"]*"[\s\S]*?<RowLink/);
    expect(projects).not.toMatch(/\.ended-row|"ended-row"/);
  });

  it('resolves the result-list and list-rows tie by element specificity, not by order', () => {
    const screens = fs.readFileSync(path.resolve(VIEWS, 'onboarding/screens.css'), 'utf-8');
    const rules = styleRulesOf(withoutComments(screens));
    const hidden = rules.filter((rule) => rule.selector === 'ul.result-list').map((rule) => rule.body);
    expect(hidden.join('\n')).toContain('display: none');
    expect(rules.filter((rule) => rule.selector === '.result-list')).toHaveLength(0);
  });

  it('applies the shared list-row style in the plain-list views and onboarding screens', () => {
    for (const file of [
      'ReportsView.svelte',
      'SettingsView.svelte',
      'CleanupView.svelte',
      'CompletionReportView.svelte',
      'SystemView.svelte',
      'EpicView.svelte',
      'StartView.svelte',
      'ProjectExplorerView.svelte',
      'OverviewView.svelte',
      'onboarding/CompletedScreen.svelte',
      'onboarding/StatusScreen.svelte',
    ]) {
      const source = fs.readFileSync(path.resolve(VIEWS, file), 'utf-8');
      expect(source, file).toContain('list-rows');
      expect(source, file).toContain('list-row');
    }
  });

  it('carries the shared list-row class on the rail nodes and the outline rows', () => {
    for (const file of ['FlowRail.svelte', 'OutlineTree.svelte']) {
      const source = fs.readFileSync(path.resolve(COMPONENTS, file), 'utf-8');
      expect(source, file).toContain('list-row');
    }
  });
});
