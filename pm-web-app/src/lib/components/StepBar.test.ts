import path from 'node:path';
import { blockOf, stylesheetOf } from '../test/stylesheet';
import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/svelte';
import StepBar from './StepBar.svelte';

/**
 * StepBar (components.adoc § #supporting).
 *
 * Tests the step bar of the onboarding: renders steps, marks completed and active,
 * and allows opening done steps read-only.
 */

describe('StepBar', () => {
  it('renders the eight steps of the design in their order, and Done', () => {
    render(StepBar, { props: { activeStep: 1 } });
    const nav = screen.getByRole('navigation');
    expect(nav).toBeInTheDocument();

    const labels = screen
      .getAllByRole('listitem')
      .map((item) => item.querySelector('.step-bar__label')?.textContent);
    expect(labels).toEqual([
      'Language',
      'Ecosystems',
      'Harnesses',
      'Models',
      'Roles',
      'Credentials',
      'Providers',
      'Plans',
      'Done',
    ]);
  });

  it('shows the ecosystems as a passed step that nothing opens', () => {
    render(StepBar, { props: { activeStep: 4, completedSteps: [1, 3] } });

    // No state of the ecosystems is served here, so the step has no summary to open.
    expect(screen.queryByTestId('step-button-2')).toBeNull();
    expect(screen.getByTestId('step-button-3')).toBeInTheDocument();
  });

  it('marks active step and done steps correctly', () => {
    const { container } = render(StepBar, {
      props: { activeStep: 3, completedSteps: [1, 2] },
    });

    const items = container.querySelectorAll('.step-bar__item');
    expect(items[0]).toHaveClass('step-bar__item--done');
    expect(items[1]).toHaveClass('step-bar__item--done');
    expect(items[2]).toHaveClass('step-bar__item--active');
  });

  it('invokes onSelectStep when clicking a done step button', async () => {
    const onSelectStep = vi.fn();
    render(StepBar, {
      props: { activeStep: 3, completedSteps: [1, 2], onSelectStep },
    });

    const button1 = screen.getByTestId('step-button-1');
    await fireEvent.click(button1);

    expect(onSelectStep).toHaveBeenCalledWith(1);
  });

  it('ticks a step and lets it be opened as soon as the run has passed it (WR2-274)', async () => {
    const { rerender } = render(StepBar, { props: { activeStep: 1, completedSteps: [] } });
    expect(screen.queryByTestId('step-button-1')).toBeNull();

    // The state moved on while the bar stayed mounted: the bar follows what it is given.
    await rerender({ activeStep: 3, completedSteps: [1] });

    const done = screen.getByTestId('step-button-1');
    expect(done.closest('.step-bar__item')).toHaveClass('step-bar__item--done');
    // The number gives way to the tick.
    expect(done.querySelector('.step-bar__indicator')).not.toHaveTextContent('1');
  });

  it('marks no step before the first one (WR2-181)', () => {
    const { container } = render(StepBar, { props: { activeStep: 0 } });

    expect(container.querySelector('.step-bar__item--active')).toBeNull();
    expect(container.querySelector('[aria-current]')).toBeNull();
  });

  it('marks one step only, the one the state belongs to (WR2-181)', () => {
    const { container } = render(StepBar, { props: { activeStep: 7, completedSteps: [1, 3] } });

    const marked = container.querySelectorAll('[aria-current="step"]');
    expect(marked).toHaveLength(1);
    expect(marked[0]).toHaveTextContent('Providers');
    expect(container.querySelectorAll('.step-bar__item--active')).toHaveLength(1);
  });

  it('marks Done once every step is taken (WR2-181)', () => {
    const { container } = render(StepBar, {
      props: { activeStep: 9, completedSteps: [1, 3, 4, 5, 6, 7, 8] },
    });

    const marked = container.querySelectorAll('[aria-current="step"]');
    expect(marked).toHaveLength(1);
    expect(marked[0]).toHaveTextContent('Done');
  });

  it('shows one step alone for a later run of it (WR2-207)', () => {
    render(StepBar, { props: { activeStep: 6, completedSteps: [1, 3, 4, 5, 6, 7, 8], only: 6 } });

    const items = screen.getAllByRole('listitem');
    expect(items).toHaveLength(1);
    expect(items[0]).toHaveTextContent('Credentials');
    expect(items[0]).toHaveAttribute('aria-current', 'step');
    expect(screen.queryByRole('button')).toBeNull();
    expect(screen.queryByText('Done')).toBeNull();
  });

  it('names a done step by the label it shows, and says what the button does (WC-033)', () => {
    render(StepBar, { props: { activeStep: 4, completedSteps: [1, 3] } });

    // Who says the visible word reaches the control: the name starts with it.
    expect(screen.getByTestId('step-button-3')).toHaveAccessibleName('Harnesses: show step 3');
    expect(screen.getByRole('button', { name: /^Language/ })).toBe(
      screen.getByTestId('step-button-1'),
    );
  });

  it('ticks the ecosystems once a later step is done, also in a state of no step (review F8)', () => {
    // An automatic run stands on no step; the runtime counts three steps as done.
    const { container } = render(StepBar, { props: { activeStep: 0, completedSteps: [1, 3] } });

    const items = [...container.querySelectorAll('.step-bar__item')];
    expect(
      items.slice(0, 4).map((item) => item.classList.contains('step-bar__item--done')),
    ).toEqual([true, true, true, false]);
  });

  it('leaves an aspect the automatic run left open unticked before the active one (PLAN-UI3-31)', () => {
    // The run recorded the harnesses and the roles, left the language and the models open and works
    // on the credentials. The ecosystems are passed with the later step, as nothing opens them.
    const { container } = render(StepBar, { props: { activeStep: 6, completedSteps: [3, 5] } });

    const items = [...container.querySelectorAll('.step-bar__item')];
    expect(
      items.slice(0, 6).map((item) => item.classList.contains('step-bar__item--done')),
    ).toEqual([false, true, true, false, true, false]);
    expect(screen.queryByTestId('step-button-1')).toBeNull();
    expect(screen.queryByTestId('step-button-4')).toBeNull();
    expect(screen.getByTestId('step-button-3')).toBeInTheDocument();
  });

  it('leaves the ecosystems unticked while only the language is done (review F8)', () => {
    const { container } = render(StepBar, { props: { activeStep: 0, completedSteps: [1] } });

    const items = [...container.querySelectorAll('.step-bar__item')];
    expect(items[1].classList.contains('step-bar__item--done')).toBe(false);
  });

  it('says in words that a passed step without a button is done (review F10)', () => {
    render(StepBar, { props: { activeStep: 4, completedSteps: [1, 3] } });

    const [, ecosystems, , models] = screen.getAllByRole('listitem');
    // The tick is a picture kept from assistive technology: the word stands beside the name.
    expect(ecosystems).toHaveTextContent(/^\s*Ecosystems\s*done\s*$/);
    expect(ecosystems.querySelector('.sr-only')).toHaveTextContent('done');
    // A step that is not passed says no such thing.
    expect(models.querySelector('.sr-only')).toBeNull();
  });

  it('names the bar of a later run after the settings and the aspect (review F10)', () => {
    render(StepBar, { props: { activeStep: 6, completedSteps: [1, 3, 4, 5, 6, 7, 8], only: 6 } });

    expect(screen.getByRole('navigation')).toHaveAccessibleName('Settings: Credentials');
  });

  it('names the bar of the first run after the setup (review F10)', () => {
    render(StepBar, { props: { activeStep: 1 } });

    expect(screen.getByRole('navigation')).toHaveAccessibleName(
      'Set up this machine for plan-marshall',
    );
  });

  it('heads an opened summary with the name of its step (review F10)', () => {
    render(StepBar, {
      props: {
        activeStep: 4,
        completedSteps: [1, 3, 4],
        selectedStep: 4,
        summaries: { '4': 'opus for planning' },
        // The bar of a later run holds one step: the heading reads the whole list all the same.
        only: 4,
      },
    });

    expect(screen.getByRole('heading', { level: 2 })).toHaveTextContent('Models');
  });

  it('gives the buttons of the bar the size of a finger on a phone (WC-175)', () => {
    // jsdom applies no media query: the stylesheet is read.
    const css = stylesheetOf(path.resolve(__dirname, 'StepBar.svelte'));
    const phone = blockOf(css, '@media (max-width: 767px)');

    for (const control of ['.step-bar__button', '.step-summary__close']) {
      const rule = blockOf(phone, control);
      expect(rule).toMatch(/min-block-size:\s*2\.75rem/);
      expect(rule).toMatch(/min-inline-size:\s*2\.75rem/);
    }
  });
  it('says that a ticked step is recorded where no summary was reported for it (PLAN-UI3-27)', () => {
    render(StepBar, {
      props: {
        activeStep: 4,
        completedSteps: [1, 3],
        selectedStep: 3,
        summaries: { '1': 'Deutsch' },
      },
    });

    const summary = screen.getByTestId('step-summary');
    expect(summary).toHaveTextContent('Harnesses');
    expect(summary).toHaveTextContent('This step is recorded; no summary was reported for it.');
    expect(summary).toHaveTextContent('A later change is made in the machine settings.');
  });

  it('opens nothing for a step that is not ticked (PLAN-UI3-27)', () => {
    render(StepBar, { props: { activeStep: 3, completedSteps: [1], selectedStep: 5 } });

    expect(screen.queryByTestId('step-summary')).toBeNull();
  });
});
