import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent, within } from '@testing-library/svelte';
import LessonPicker from './LessonPicker.svelte';
import type { UnclaimedLessonSummary } from '../api/client';

/**
 * `LessonPicker`: the lessons no plan has taken yet, each with its title and when it was recorded
 * (`starting-work.adoc`, The Kinds of Sources), and a failed read that never reads as "none".
 */

const LESSONS: UnclaimedLessonSummary[] = [
  {
    lesson_id: 'les-0007',
    title: 'Order the relay cursor by revision',
    summary: 'a cursor ordered by arrival loses events',
    // A local morning: the day shown is the local calendar day, whatever the machine's zone.
    recorded_at: new Date(2026, 9, 3, 10).toISOString(),
    symbols_cited: ['RelayCursor'],
  },
  {
    lesson_id: 'les-0009',
    title: 'Keep the lesson store append-only',
    summary: 'the ledger is append-only',
    recorded_at: new Date(2026, 9, 1, 10).toISOString(),
    citing_plan_id: 'relay-auth',
    symbols_cited: [],
  },
];

describe('LessonPicker', () => {
  it('lists each lesson with its title, when it was recorded, and the act of the system', async () => {
    const onSelect = vi.fn();
    render(LessonPicker, { props: { lessons: LESSONS, onSelect } });

    const first = screen.getByTestId('lesson-item-les-0007');
    expect(first).toHaveTextContent('Order the relay cursor by revision');
    expect(first).toHaveTextContent('recorded 3 Oct');
    expect(screen.getByTestId('lesson-item-les-0009')).toHaveTextContent(
      'recorded 1 Oct by relay-auth',
    );
    const select = within(first).getByRole('button', {
      name: 'Add Order the relay cursor by revision',
    });
    expect(select).toHaveClass('btn--secondary');
    expect(first.lastElementChild).toContainElement(select);

    await fireEvent.click(select);

    expect(onSelect).toHaveBeenCalledWith(LESSONS[0]);
  });

  it('says that the project has none where the read brought none', () => {
    render(LessonPicker, { props: { lessons: [] } });

    expect(screen.getByTestId('lesson-picker-empty')).toHaveTextContent(
      'the project has no unclaimed lessons',
    );
  });

  it('says that the read failed and offers it again, never that there is none (WC-130)', async () => {
    const onRetry = vi.fn();
    render(LessonPicker, { props: { lessons: [], failure: 'timeout', onRetry } });

    expect(screen.queryByTestId('lesson-picker-empty')).toBeNull();
    const failure = screen.getByRole('alert');
    expect(failure).toHaveTextContent('The request took too long');

    await fireEvent.click(within(failure).getByRole('button', { name: 'Try again' }));

    expect(onRetry).toHaveBeenCalledTimes(1);
  });

  it('holds every act back while an act of the entry is on its way', () => {
    render(LessonPicker, { props: { lessons: LESSONS, busy: true } });

    expect(screen.getByTestId('lesson-select-les-0007')).toBeDisabled();
  });
});
