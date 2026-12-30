import { describe, it, expect, vi, beforeEach } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent, within } from '@testing-library/svelte';
import LocalChangesDiffPreview from './LocalChangesDiffPreview.svelte';
import { stylesheetOf } from '../test/stylesheet';
import { styleRulesOf } from '../../test/templateStyle';
import { apiClient, type LocalChangesPreview } from '../api/client';
import { ClientError } from '../api/errors';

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

    const sentence = await screen.findByTestId('local-ineligible');
    const capture = screen.getByTestId('local-capture');
    expect(capture).toHaveAttribute('aria-disabled', 'true');
    // One sentence says it, with the landing's name and never its id; the act is described by
    // that sentence and prints no second one (rest of PLAN-UI3-6).
    expect(sentence).toHaveTextContent(
      "Local changes need a landing that commits; this project's landing is Files in the checkout",
    );
    const root = screen.getByTestId('local-changes');
    expect(root).not.toHaveTextContent('landing.files');
    expect(root).not.toHaveTextContent('PM-WF-25');
    expect(root).not.toHaveTextContent('These changes cannot land as they are.');
    expect(root.querySelector('.btn-reason')).toBeNull();
    expect(
      document.getElementById(capture.getAttribute('aria-describedby') as string),
    ).toHaveTextContent(sentence.textContent?.trim() ?? '');
  });

  it('says that the checkout has no changes left, never that the landing refuses them', async () => {
    vi.spyOn(apiClient, 'previewLocalChanges').mockResolvedValue({
      ...PREVIEW,
      preview_id: undefined,
      changed_files: [],
      eligible: false,
      reason: 'no_local_changes',
    });
    render(LocalChangesDiffPreview, { props: { projectId: 'pm-mcp-clients' } });

    const sentence = await screen.findByTestId('local-ineligible');
    const capture = screen.getByTestId('local-capture');
    expect(sentence).toHaveTextContent('the checkout has no local changes any more');
    expect(screen.getByTestId('local-changes')).not.toHaveTextContent(
      'need a landing that commits',
    );
    expect(capture).toHaveAttribute('aria-disabled', 'true');
    expect(
      document.getElementById(capture.getAttribute('aria-describedby') as string),
    ).toHaveTextContent('the checkout has no local changes any more');
  });

  it('announces a preview that could not be read and reads it again (WC-130)', async () => {
    const read = vi
      .spyOn(apiClient, 'previewLocalChanges')
      .mockRejectedValueOnce(new ClientError('timeout'))
      .mockResolvedValue(PREVIEW);
    render(LocalChangesDiffPreview, { props: { projectId: 'pm-mcp-clients' } });

    const failure = await screen.findByRole('alert');
    expect(failure).toHaveTextContent('The request took too long');

    await fireEvent.click(within(failure).getByRole('button', { name: 'Try again' }));

    expect(await screen.findByTestId('local-preview')).toHaveTextContent(
      '1 file changed against main',
    );
    expect(read).toHaveBeenCalledTimes(2);
    expect(screen.queryByRole('alert')).toBeNull();
  });

  it('says how many files changed without a branch where the checkout names none', async () => {
    vi.spyOn(apiClient, 'previewLocalChanges').mockResolvedValue({ ...PREVIEW, branch: undefined });
    render(LocalChangesDiffPreview, { props: { projectId: 'pm-mcp-clients' } });

    const summary = await screen.findByTestId('local-preview');

    expect(summary.textContent?.trim()).toBe('1 file changed');
  });

  it('says that the preview is being read while it is', () => {
    vi.spyOn(apiClient, 'previewLocalChanges').mockReturnValue(new Promise(() => {}));
    render(LocalChangesDiffPreview, { props: { projectId: 'pm-mcp-clients' } });

    expect(screen.getByTestId('local-reading')).toHaveTextContent(
      'The preview is still being read.',
    );
    expect(screen.getByTestId('local-changes').querySelector('.btn-reason')).toBeNull();
  });

  it('takes the shared list row separation for the changed files (D7)', async () => {
    render(LocalChangesDiffPreview, { props: { projectId: 'pm-mcp-clients' } });

    const list = await screen.findByTestId('local-files');
    expect(list).toHaveClass('list-rows');
    expect(within(list).getByTestId('local-file')).toHaveClass('list-row');

    const sheet = stylesheetOf(path.resolve(__dirname, 'LocalChangesDiffPreview.svelte'));
    const body = styleRulesOf(sheet)
      .filter((rule) =>
        rule.selector
          .split(',')
          .map((part) => part.trim())
          .includes('.local-changes__file'),
      )
      .map((rule) => rule.body)
      .join('\n');
    expect(body).toContain('border-block-end: 1px solid var(--color-border)');
  });
});
