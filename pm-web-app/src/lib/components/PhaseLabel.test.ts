import { describe, it, expect } from 'vitest';
import path from 'node:path';
import { render } from '@testing-library/svelte';
import PhaseLabel, { PHASES, ROLES } from './PhaseLabel.svelte';
import { workflowIconUrl } from '../icons/workflowIcons';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { ruleOf, styleOf } from '../../test/templateStyle';

/**
 * `PhaseLabel` (components-tags.adoc, phase-label): the phase's icon and its word, no box, in
 * `--color-text-secondary`; where a decision names the role that asks, the role's word follows after
 * `·`. Every word is the catalogue's, so no wire token reaches the screen.
 */

const STYLE = styleOf(path.resolve(__dirname, 'PhaseLabel.svelte'));

/** @param locale the language the catalogue is loaded in */
function useCatalogue(locale: 'en' | 'de'): void {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
}

describe('PhaseLabel', () => {
  it('carries the seven phases in the order of the workflow', () => {
    expect([...PHASES]).toEqual([
      'init',
      'refine',
      'outline',
      'plan',
      'execute',
      'sanity-check',
      'finalize',
    ]);
  });

  it.each(['en', 'de'] as const)('draws each phase with its icon and its word in %s', (locale) => {
    useCatalogue(locale);

    for (const phase of PHASES) {
      const { container, unmount } = render(PhaseLabel, { props: { phase } });

      const icon = container.querySelector('[data-workflow-icon]');
      expect(icon, `${phase} icon`).toHaveAttribute('data-workflow-icon', `phase.${phase}`);
      expect(container.querySelector('.phase-label__word')).toHaveTextContent(phase);
      expect(container.querySelector('.phase-label')).not.toHaveTextContent('phase');
      unmount();
    }
  });

  it.each(['en', 'de'] as const)(
    'draws sanity-check by its word, with the neutral workflow icon, in %s',
    (locale) => {
      useCatalogue(locale);
      const { container } = render(PhaseLabel, { props: { phase: 'sanity-check' } });

      expect(container.querySelector('.phase-label__word')).toHaveTextContent('sanity-check');
      expect(container.querySelector('[data-workflow-icon]')?.getAttribute('style')).toContain(
        workflowIconUrl('workflow.default'),
      );
    },
  );

  it.each([
    ['en', 'execute · asked by implement'],
    ['de', 'execute · gefragt von implement'],
  ] as const)('names the asking role after the phase in %s', (locale, text) => {
    useCatalogue(locale);
    const { container } = render(PhaseLabel, { props: { phase: 'execute', role: 'implement' } });

    expect(container.querySelector('.phase-label')).toHaveTextContent(text);
  });

  it('carries the roles the runtime sends as the asking role', () => {
    expect([...ROLES]).toEqual([
      'implement',
      'architecture',
      'outline',
      'enrich',
      'decompose',
      'settings',
    ]);
  });

  it('shows no role when the runtime names none', () => {
    useCatalogue('en');
    const { container } = render(PhaseLabel, { props: { phase: 'execute' } });

    expect(container.querySelector('.phase-label__role')).toBeNull();
    expect(container.querySelector('.phase-label')).toHaveTextContent('execute');
  });

  it('repeats no kind before the phase', () => {
    useCatalogue('en');
    const { container } = render(PhaseLabel, { props: { phase: 'init' } });

    expect(container.querySelector('.phase-label')?.textContent?.trim()).toBe('init');
  });

  it('lets no wire token reach the DOM for an unknown phase', () => {
    useCatalogue('en');
    const { container } = render(PhaseLabel, { props: { phase: 'teleported' } });

    expect(container.innerHTML).not.toContain('teleported');
    expect(container.textContent?.trim()).toBe('');
  });

  it.each([
    ['en', 'execute · asked by unknown'],
    ['de', 'execute · gefragt von unbekannt'],
  ] as const)(
    'lets no wire token reach the DOM and renders state.unknown for an unknown role in %s',
    (locale, expected) => {
      useCatalogue(locale);
      const { container } = render(PhaseLabel, { props: { phase: 'execute', role: 'teleported' } });

      expect(container.innerHTML).not.toContain('teleported');
      expect(container.querySelector('.phase-label')).toHaveTextContent(expected);
    },
  );

  it('draws no box and takes the secondary text colour', () => {
    expect(ruleOf(STYLE, '.phase-label')).toContain('color: var(--color-text-secondary)');
    expect(STYLE).not.toContain('background-color');
    expect(STYLE).not.toContain('border:');
  });
});
