import { describe, it, expect, vi, beforeEach } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent, within } from '@testing-library/svelte';
import LocalChangesDiffPreview from './LocalChangesDiffPreview.svelte';
import { stylesheetOf } from '../test/stylesheet';
import { styleRulesOf } from '../../test/templateStyle';
import { apiClient, type LocalChangesPreview } from '../api/client';

/**
 * `LocalChangesDiffPreview` (UC-STA-9): the files the checkout changed, each count with its sign,
 * and the capture that waits for the operator's confirmation.
 */

const PREVIEW: LocalChangesPreview = {
  status: 'previewed',
  preview_id: 'preview-1',
  branch: 'main',
  changed_files: [
    {
      path: 'pm-web-app/src/lib/components/Dialog.svelte',
      additions: 12,
      deletions: 3,
      untrusted: false,
      operator_authored: true,
    },
  ],
  landing: 'pr',
  landing_commits: true,
  eligible: true,
};

describe('LocalChangesDiffPreview', () => {
  beforeEach(() => {
    vi.spyOn(apiClient, 'previewLocalChanges').mockResolvedValue(PREVIEW);
  });

  it('shows each changed file with its signed additions and deletions', async () => {
    render(LocalChangesDiffPreview, { props: { projectId: 'pm-mcp-clients' } });

    const file = await screen.findByTestId('local-file');
    expect(file).toHaveTextContent('Dialog.svelte');
    // WR2-160: the directories give way, the file name stays.
    expect(file.querySelector('.path-text__name')).toHaveTextContent('/Dialog.svelte');
    expect(file).toHaveTextContent('+12');
    expect(file).toHaveTextContent('-3');
  });

  it('disables the capture with its reason until the operator confirms', async () => {
    render(LocalChangesDiffPreview, { props: { projectId: 'pm-mcp-clients' } });

    await screen.findByTestId('local-preview');
    const capture = screen.getByTestId('local-capture');
    expect(capture).toHaveAttribute('aria-disabled', 'true');
    const describedBy = capture.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    expect(document.getElementById(describedBy as string)).toHaveTextContent(
      'Confirm the capture first.',
    );

    await fireEvent.click(screen.getByTestId('local-confirm'));

    expect(capture).not.toHaveAttribute('aria-disabled', 'true');
  });

  it('names the ineligible landing as the reason the capture cannot run', async () => {
    vi.spyOn(apiClient, 'previewLocalChanges').mockResolvedValue({
      ...PREVIEW,
      landing: 'landing.files',
      landing_commits: false,
      eligible: false,
      reason: 'landing.files',
    });
    render(LocalChangesDiffPreview, { props: { projectId: 'pm-mcp-clients' } });

    await screen.findByTestId('local-ineligible');
    const capture = screen.getByTestId('local-capture');
    expect(capture).toHaveAttribute('aria-disabled', 'true');
    expect(
      document.getElementById(capture.getAttribute('aria-describedby') as string),
    ).toHaveTextContent('These changes cannot land as they are.');
  });

  it('takes the shared list row separation for the changed files (D7)', async () => {
    render(LocalChangesDiffPreview, { props: { projectId: 'pm-mcp-clients' } });

    const list = await screen.findByTestId('local-files');
    expect(list).toHaveClass('list-rows');
    expect(within(list).getByTestId('local-file')).toHaveClass('list-row');

    const sheet = stylesheetOf(path.resolve(__dirname, 'LocalChangesDiffPreview.svelte'));
    const body = styleRulesOf(sheet)
      .filter((rule) => rule.selector.split(',').map((part) => part.trim()).includes('.local-changes__file'))
      .map((rule) => rule.body)
      .join('\n');
    expect(body).toContain('border-block-end: 1px solid var(--color-border)');
  });
});
