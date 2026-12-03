import { describe, it, expect } from 'vitest';
import { render, screen, within } from '@testing-library/svelte';
import WorkflowValidationResults from './WorkflowValidationResults.svelte';
import type { WorkflowValidationResult } from '../api/client';

const result: WorkflowValidationResult = {
  valid: false,
  stages: [
    { name: 'parse', status: 'passed' },
    { name: 'rules', status: 'failed' },
    { name: 'invariants', status: 'not_run' },
  ],
  findings: [
    {
      stage: 'rules',
      rule: 'INV-FIN-1',
      line: 42,
      column: 3,
      severity: 'error',
      message: 'a mandatory finalize step is missing',
    },
  ],
};

describe('WorkflowValidationResults component', () => {
  it('names each stage result in words, never by its colour alone', () => {
    render(WorkflowValidationResults, { props: { result } });

    expect(
      within(screen.getByTestId('validation-stage-parse')).getByRole('img', { name: 'passed' }),
    ).toBeInTheDocument();
    expect(
      within(screen.getByTestId('validation-stage-rules')).getByRole('img', { name: 'failed' }),
    ).toBeInTheDocument();

    const notRun = screen.getByTestId('validation-stage-invariants');
    expect(notRun).toHaveTextContent('not run');
    // The visible word is the result; the glyph stays decorative beside it.
    expect(within(notRun).queryByRole('img')).toBeNull();
  });
});
