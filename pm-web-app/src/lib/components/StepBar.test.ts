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
});
