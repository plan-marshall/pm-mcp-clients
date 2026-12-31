import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent, within } from '@testing-library/svelte';
import WorkflowValidationResults from './WorkflowValidationResults.svelte';
import type { WorkflowValidationResult } from '../api/client';

const result: WorkflowValidationResult = {
  valid: false,
  stages: [
    { name: 'parse', status: 'passed' },
    { name: 'rules', status: 'failed' },
    { name: 'invariants', status: 'not_run' },
    { name: 'composition', status: 'not_run' },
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

const validResult: WorkflowValidationResult = {
  valid: true,
  stages: [
    { name: 'parse', status: 'passed' },
    { name: 'rules', status: 'passed' },
    { name: 'invariants', status: 'passed' },
    { name: 'composition', status: 'passed' },
  ],
  findings: [],
  composed: {
    plan_id: 'plan',
    title: 'If a plan started now',
    project: { project_id: 'machine' },
    current_phase: 'execute',
    phase_state: 'planned',
    needs_operator: false,
    instance_version: 1,
    tokens_so_far: {
      total: 0,
      input: 0,
      output: 0,
      floor: false,
      tasks_total: 0,
      tasks_measured: 0,
      none_yet: true,
      not_measured: false,
    },
    nodes: [],
    current_position_path: [],
    duration_seconds: 0,
  },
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

  it('carries the live region before the result arrives and keeps the band closed by default', async () => {
    const { rerender } = render(WorkflowValidationResults, { props: { result: null } });

    const status = screen.getByTestId('validation-status');
    expect(status).toHaveAttribute('role', 'status');
    expect(status).toHaveTextContent('');
    expect(screen.queryByTestId('validation-toggle')).toBeNull();

    await rerender({ result, projectLabel: 'pm-mcp-clients' });

    expect(screen.getByTestId('validation-summary')).toHaveTextContent('1 finding');
    expect(screen.getByTestId('validation-toggle')).toHaveAttribute('aria-expanded', 'false');
    expect(screen.queryByTestId('validation-findings')).toBeNull();
  });

  it('opens to the findings and closes back with the focus on its opener', async () => {
    render(WorkflowValidationResults, { props: { result, projectLabel: 'pm-mcp-clients' } });

    const opener = screen.getByTestId('validation-toggle');
    expect(opener).toHaveAttribute('aria-expanded', 'false');
    expect(screen.queryByTestId('validation-findings')).toBeNull();

    await fireEvent.click(opener);
    expect(opener).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByTestId('validation-findings')).toHaveTextContent(
      'INV-FIN-1 · line 42, column 3: a mandatory finalize step is missing',
    );

    const close = screen.getByTestId('validation-close');
    await fireEvent.click(close);
    expect(opener).toHaveAttribute('aria-expanded', 'false');
    expect(screen.queryByTestId('validation-findings')).toBeNull();
    expect(document.activeElement).toBe(opener);
  });

  it('opens to the composed process action of a valid result', async () => {
    const onPreview = vi.fn();
    render(WorkflowValidationResults, {
      props: { result: validResult, projectLabel: 'pm-mcp-clients', onPreview },
    });

    expect(screen.getByTestId('validation-valid')).toHaveTextContent(
      'the runtime would load it',
    );
    expect(screen.queryByTestId('preview-button')).toBeNull();

    await fireEvent.click(screen.getByTestId('validation-toggle'));
    const preview = screen.getByTestId('preview-button');
    expect(preview).toBeInTheDocument();
    await fireEvent.click(preview);
    expect(onPreview).toHaveBeenCalledTimes(1);

    await fireEvent.click(screen.getByTestId('validation-close'));
    expect(screen.queryByTestId('preview-button')).toBeNull();
    expect(document.activeElement).toBe(screen.getByTestId('validation-toggle'));
  });

  it('reports the closing of the band from Details and from Close alike, never the opening', async () => {
    const onClose = vi.fn();
    render(WorkflowValidationResults, { props: { result: validResult, onClose } });
    const details = screen.getByTestId('validation-toggle');

    await fireEvent.click(details);
    expect(onClose).not.toHaveBeenCalled();
    await fireEvent.click(details);
    expect(details).toHaveAttribute('aria-expanded', 'false');
    expect(onClose).toHaveBeenCalledTimes(1);

    await fireEvent.click(details);
    await fireEvent.click(screen.getByTestId('validation-close'));
    expect(onClose).toHaveBeenCalledTimes(2);
  });

  it('names this machine\u2019s projects as the scope of the fourth stage when no project is chosen', () => {
    const withComposition: WorkflowValidationResult = {
      ...result,
      stages: [
        { name: 'parse', status: 'passed' },
        { name: 'rules', status: 'passed' },
        { name: 'invariants', status: 'passed' },
        { name: 'composition', status: 'not_run' },
      ],
    };
    render(WorkflowValidationResults, { props: { result: withComposition } });

    expect(screen.getByTestId('validation-stage-composition')).toHaveTextContent(
      "composed against this machine's projects",
    );
  });
});
