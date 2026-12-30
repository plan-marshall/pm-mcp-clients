import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import GitSourceIntakeModal from './GitSourceIntakeModal.svelte';
import GitSourceIntakeFixture from '../../test/fixtures/GitSourceIntakeFixture.svelte';
import {
  apiClient,
  type LocalChangesPreview,
  type PullRequestObservation,
  type PrAdoptResult,
} from '../api/client';

describe('GitSourceIntakeModal component', () => {
  const observation: PullRequestObservation = {
    url: 'https://codeberg.org/plan-marshall/pm-mcp-clients/pulls/4711',
    number: 4711,
    title: 'Add a Codeberg provider for issues',
    author: 'octocat',
    branch: 'codeberg-provider',
    state: 'open',
    writable: true,
    changed_files: [
      {
        path: 'doc/concepts/forgejo.adoc',
        additions: 12,
        deletions: 3,
        untrusted: true,
        operator_authored: false,
      },
    ],
    screening: 'clean',
    rate_limit: { limit: 0, remaining: 0, limited: false },
  };

  const adoptResult: PrAdoptResult = {
    plan_id: 'adopt-pr-4711',
    lane: 'adopt',
    branch: 'codeberg-provider',
    status: 'adopted',
  };

  const preview: LocalChangesPreview = {
    status: 'previewed',
    preview_id: 'preview-1',
    branch: 'main',
    changed_files: [
      {
        path: 'pm-operator/src/main/java/de/planmarshall/operator/GitSourceCommand.java',
        additions: 88,
        deletions: 0,
        untrusted: false,
        operator_authored: true,
      },
    ],
    landing: 'pr',
    landing_commits: true,
    eligible: true,
  };

  beforeEach(() => {
    vi.restoreAllMocks();
    vi.spyOn(apiClient, 'observePullRequest').mockResolvedValue(observation);
    vi.spyOn(apiClient, 'adoptPullRequest').mockResolvedValue(adoptResult);
    vi.spyOn(apiClient, 'previewLocalChanges').mockResolvedValue(preview);
    vi.spyOn(apiClient, 'captureLocalChanges').mockResolvedValue({
      plan_id: 'capture-local-changes',
      lane: 'land',
      snapshot_commit: 'a1b2c3d4e5f6',
      status: 'captured',
    });
  });

  it('renders nothing while it is closed', () => {
    render(GitSourceIntakeModal, { props: { open: false, projectId: 'pm-mcp-clients' } });
    expect(screen.queryByTestId('git-source-modal')).not.toBeInTheDocument();
  });

  it('opens as a modal dialog named by its title, with the focus inside', async () => {
    render(GitSourceIntakeFixture, {
      props: { projectId: 'pm-mcp-clients', openLabel: 'Adopt a PR' },
    });
    await fireEvent.click(screen.getByRole('button', { name: 'Adopt a PR' }));

    const dialog = await screen.findByRole('dialog', { name: 'Git sources in pm-mcp-clients' });

    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(dialog.contains(document.activeElement)).toBe(true);
  });

  it('keeps Tab inside the dialog', async () => {
    render(GitSourceIntakeModal, { props: { open: true, projectId: 'pm-mcp-clients' } });
    const dialog = await screen.findByTestId('git-source-modal');

    const focusables = dialog.querySelectorAll<HTMLElement>(
      'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])',
    );
    expect(focusables.length).toBeGreaterThan(1);
    const first = focusables[0];
    const last = focusables[focusables.length - 1];
    last.focus();

    await fireEvent.keyDown(window, { key: 'Tab' });

    expect(document.activeElement).toBe(first);
  });

  it('closes on Escape and reports it once', async () => {
    const onClose = vi.fn();
    render(GitSourceIntakeModal, {
      props: { open: true, projectId: 'pm-mcp-clients', onClose },
    });

    await fireEvent.keyDown(window, { key: 'Escape' });

    expect(onClose).toHaveBeenCalledOnce();
  });

  it('gives the focus back to the control that opened it', async () => {
    render(GitSourceIntakeFixture, {
      props: { projectId: 'pm-mcp-clients', openLabel: 'Adopt a PR' },
    });
    const opener = screen.getByRole('button', { name: 'Adopt a PR' });
    opener.focus();
    await fireEvent.click(opener);
    await screen.findByRole('dialog', { name: 'Git sources in pm-mcp-clients' });

    await fireEvent.keyDown(window, { key: 'Escape' });

    await waitFor(() =>
      expect(
        screen.queryByRole('dialog', { name: 'Git sources in pm-mcp-clients' }),
      ).not.toBeInTheDocument(),
    );
    expect(document.activeElement).toBe(opener);
  });

  it('turns the two parts into a tablist whose tabs control their panels', async () => {
    render(GitSourceIntakeModal, { props: { open: true, projectId: 'pm-mcp-clients' } });

    const list = await screen.findByRole('tablist');
    const tabs = within(list).getAllByRole('tab');
    expect(tabs).toHaveLength(2);

    const firstPanel = screen.getByRole('tabpanel');
    expect(tabs[0]).toHaveAttribute('aria-selected', 'true');
    expect(tabs[0]).toHaveAttribute('aria-controls', firstPanel.id);
    expect(firstPanel).toHaveAttribute('aria-labelledby', tabs[0].id);

    await fireEvent.click(tabs[1]);

    const localPanel = screen.getByRole('tabpanel');
    expect(tabs[1]).toHaveAttribute('aria-selected', 'true');
    expect(localPanel).toHaveAttribute('aria-labelledby', tabs[1].id);
  });

  it('moves between the tabs with the arrow keys', async () => {
    render(GitSourceIntakeModal, { props: { open: true, projectId: 'pm-mcp-clients' } });

    const tabs = await screen.findAllByRole('tab');
    tabs[0].focus();
    await fireEvent.keyDown(tabs[0], { key: 'ArrowRight' });

    expect(tabs[1]).toHaveAttribute('aria-selected', 'true');
    expect(document.activeElement).toBe(tabs[1]);

    await fireEvent.keyDown(tabs[1], { key: 'ArrowLeft' });

    expect(tabs[0]).toHaveAttribute('aria-selected', 'true');
    expect(document.activeElement).toBe(tabs[0]);
  });

  it('observes and adopts a clean pull request', async () => {
    const onCompleted = vi.fn();
    render(GitSourceIntakeModal, {
      props: { open: true, projectId: 'pm-mcp-clients', onCompleted },
    });

    await fireEvent.input(screen.getByTestId('pr-reference-input'), { target: { value: '4711' } });
    await fireEvent.click(screen.getByTestId('pr-observe'));

    await waitFor(() => expect(screen.getByTestId('pr-observation')).toBeInTheDocument());
    expect(screen.getByTestId('pr-files')).toHaveTextContent('1 changed file');

    await fireEvent.click(screen.getByTestId('pr-adopt-submit'));
    await waitFor(() => expect(onCompleted).toHaveBeenCalledWith('adopt-pr-4711'));
    expect(screen.getByTestId('git-source-done')).toHaveTextContent(
      'adopt-pr-4711 adopted the pull request',
    );
  });

  it('drops an adopt that completes after Escape, so the next open shows no stale panel', async () => {
    let finish: ((value: PrAdoptResult) => void) | undefined;
    const onCompleted = vi.fn();
    vi.spyOn(apiClient, 'adoptPullRequest').mockReturnValue(
      new Promise<PrAdoptResult>((resolve) => {
        finish = resolve;
      }),
    );
    render(GitSourceIntakeFixture, {
      props: { projectId: 'pm-mcp-clients', openLabel: 'Adopt a PR', onCompleted },
    });
    const opener = screen.getByRole('button', { name: 'Adopt a PR' });
    await fireEvent.click(opener);
    await screen.findByRole('dialog', { name: 'Git sources in pm-mcp-clients' });

    await fireEvent.input(screen.getByTestId('pr-reference-input'), { target: { value: '4711' } });
    await fireEvent.click(screen.getByTestId('pr-observe'));
    await waitFor(() => expect(screen.getByTestId('pr-observation')).toBeInTheDocument());
    await fireEvent.click(screen.getByTestId('pr-adopt-submit'));

    // Escape closes the dialog while the adopt is still in flight; its answer arrives afterwards.
    await fireEvent.keyDown(window, { key: 'Escape' });
    await waitFor(() => expect(screen.queryByTestId('git-source-modal')).toBeNull());
    finish?.(adoptResult);
    // The late answer has been processed (the completion ran); it must not have marked the panel.
    await vi.waitFor(() => expect(onCompleted).toHaveBeenCalledWith('adopt-pr-4711'));

    // The next open starts from the form again: no stale "adopted" panel for a dialog that closed.
    await fireEvent.click(opener);
    await screen.findByTestId('git-source-modal');
    expect(screen.queryByTestId('git-source-done')).toBeNull();
    expect(screen.getByTestId('pr-reference-input')).toBeInTheDocument();
  });

  it('keeps the second session’s adoption when the first one answers late', async () => {
    let finishFirst: ((value: PrAdoptResult) => void) | undefined;
    const onCompleted = vi.fn();
    const adopt = vi
      .spyOn(apiClient, 'adoptPullRequest')
      .mockReturnValueOnce(
        new Promise<PrAdoptResult>((resolve) => {
          finishFirst = resolve;
        }),
      )
      .mockResolvedValue({ ...adoptResult, plan_id: 'adopt-pr-4711-again' });
    render(GitSourceIntakeFixture, {
      props: { projectId: 'pm-mcp-clients', openLabel: 'Adopt a PR', onCompleted },
    });
    const opener = screen.getByRole('button', { name: 'Adopt a PR' });
    await fireEvent.click(opener);
    await screen.findByRole('dialog', { name: 'Git sources in pm-mcp-clients' });

    // First session: the adopt stays in flight when Escape closes the dialog.
    await fireEvent.input(screen.getByTestId('pr-reference-input'), { target: { value: '4711' } });
    await fireEvent.click(screen.getByTestId('pr-observe'));
    await waitFor(() => expect(screen.getByTestId('pr-observation')).toBeInTheDocument());
    await fireEvent.click(screen.getByTestId('pr-adopt-submit'));
    await waitFor(() => expect(adopt).toHaveBeenCalledTimes(1));
    await fireEvent.keyDown(window, { key: 'Escape' });
    await waitFor(() => expect(screen.queryByTestId('git-source-modal')).toBeNull());

    // Second open: its own adopt answers at once and the panel names its plan.
    await fireEvent.click(opener);
    await screen.findByTestId('git-source-modal');
    await fireEvent.input(screen.getByTestId('pr-reference-input'), { target: { value: '4711' } });
    await fireEvent.click(screen.getByTestId('pr-observe'));
    await waitFor(() => expect(screen.getByTestId('pr-observation')).toBeInTheDocument());
    await fireEvent.click(screen.getByTestId('pr-adopt-submit'));
    await waitFor(() =>
      expect(screen.getByTestId('git-source-done')).toHaveTextContent(
        'adopt-pr-4711-again adopted the pull request',
      ),
    );

    // The first session's answer lands last and marks nothing: the panel keeps the second's plan.
    finishFirst?.(adoptResult);
    // The late answer has been processed (the completion saw the first plan) and marked nothing.
    await vi.waitFor(() => expect(onCompleted).toHaveBeenCalledWith('adopt-pr-4711'));
    expect(screen.getByTestId('git-source-done')).toHaveTextContent(
      'adopt-pr-4711-again adopted the pull request',
    );
  });

  it('requires an explicit acceptance before a flagged pull request can be adopted', async () => {
    vi.spyOn(apiClient, 'observePullRequest').mockResolvedValue({
      ...observation,
      screening: 'flagged',
    });
    render(GitSourceIntakeModal, { props: { open: true, projectId: 'pm-mcp-clients' } });

    await fireEvent.input(screen.getByTestId('pr-reference-input'), { target: { value: '6677' } });
    await fireEvent.click(screen.getByTestId('pr-observe'));

    await waitFor(() => expect(screen.getByTestId('pr-flagged-title')).toBeInTheDocument());
    const adopt = screen.getByTestId('pr-adopt-submit') as HTMLButtonElement;
    expect(adopt).toHaveAttribute('aria-disabled', 'true');

    await fireEvent.click(screen.getByTestId('pr-accept-screening'));
    expect(adopt).not.toHaveAttribute('aria-disabled', 'true');
  });

  it('previews and captures the local changes', async () => {
    const onCompleted = vi.fn();
    render(GitSourceIntakeModal, {
      props: { open: true, projectId: 'pm-mcp-clients', onCompleted },
    });

    await fireEvent.click(screen.getByRole('tab', { name: 'Local changes' }));
    await waitFor(() => expect(screen.getByTestId('local-preview')).toBeInTheDocument());
    expect(screen.getByTestId('local-files')).toHaveTextContent('GitSourceCommand.java');

    const capture = screen.getByTestId('local-capture') as HTMLButtonElement;
    expect(capture).toHaveAttribute('aria-disabled', 'true');

    await fireEvent.click(screen.getByTestId('local-confirm'));
    expect(capture).not.toHaveAttribute('aria-disabled', 'true');

    await fireEvent.click(capture);
    await waitFor(() => expect(onCompleted).toHaveBeenCalledWith('capture-local-changes'));
    expect(apiClient.captureLocalChanges).toHaveBeenCalledWith('pm-mcp-clients', 'preview-1');
    expect(screen.getByTestId('git-source-snapshot')).toHaveTextContent('a1b2c3d4e5f6');
  });

  it('refuses local changes where the landing does not commit', async () => {
    vi.spyOn(apiClient, 'previewLocalChanges').mockResolvedValue({
      ...preview,
      landing: 'landing.files',
      landing_commits: false,
      eligible: false,
      reason: 'landing.files',
    });
    render(GitSourceIntakeModal, { props: { open: true, projectId: 'pm-core' } });

    await fireEvent.click(screen.getByRole('tab', { name: 'Local changes' }));
    await waitFor(() => expect(screen.getByTestId('local-ineligible')).toBeInTheDocument());
    // One sentence says why, with the landing's name (PM-WF-25 is the rule, not a text shown).
    expect(screen.getByTestId('local-ineligible')).toHaveTextContent(
      "this project's landing is Files in the checkout",
    );
    expect(screen.getByTestId('local-capture')).toHaveAttribute('aria-disabled', 'true');
  });
});
