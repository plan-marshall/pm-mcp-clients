import { describe, it, expect, vi, afterEach } from 'vitest';
import { tick } from 'svelte';
import { render, screen, fireEvent } from '@testing-library/svelte';
import PrAdoptPanel from './PrAdoptPanel.svelte';
import { apiClient, type PullRequestObservation } from '../api/client';

const OBSERVATION: PullRequestObservation = {
  url: 'https://github.com/plan-marshall/pm-mcp-clients/pull/211',
  number: 211,
  title: 'Reconnect keeps the cursor',
  author: 'oliver',
  branch: 'fix/cursor',
  state: 'open',
  writable: true,
  changed_files: [
    {
      path: 'pm-web-app/src/lib/api/client.ts',
      additions: 3,
      deletions: 1,
      untrusted: false,
      operator_authored: true,
    },
  ],
  screening: 'clean',
  rate_limit: { limit: 5000, remaining: 42, limited: false },
};

/** Lets every answered request run its handlers and the component draw what they left. */
async function settled(): Promise<void> {
  await Promise.resolve();
  await tick();
}

describe('PrAdoptPanel', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('takes the reference on a TextField and observes a pull request number', async () => {
    const observe = vi.spyOn(apiClient, 'observePullRequest').mockResolvedValue(OBSERVATION);
    render(PrAdoptPanel, { props: { projectId: 'p-1' } });

    const field = screen.getByRole('textbox', { name: /pull request/i });
    await fireEvent.input(field, { target: { value: '211' } });
    await fireEvent.click(screen.getByTestId('pr-observe'));

    expect(observe).toHaveBeenCalledWith('p-1', '211');
  });

  it('observes a pull request URL as well, and shows the pull request as a PrChip', async () => {
    const observe = vi.spyOn(apiClient, 'observePullRequest').mockResolvedValue(OBSERVATION);
    render(PrAdoptPanel, { props: { projectId: 'p-1' } });

    await fireEvent.input(screen.getByRole('textbox', { name: /pull request/i }), {
      target: { value: OBSERVATION.url },
    });
    await fireEvent.click(screen.getByTestId('pr-observe'));

    expect(observe).toHaveBeenCalledWith('p-1', OBSERVATION.url);
    const chip = await screen.findByText('PR #211');
    expect(chip.closest('a')).toHaveAttribute('href', OBSERVATION.url);
  });

  it('keeps the acts disabled until a pull request is observed, each with its reason', async () => {
    render(PrAdoptPanel, { props: { projectId: 'p-1' } });

    const observe = screen.getByTestId('pr-observe');
    expect(observe).toHaveAttribute('aria-disabled', 'true');
    expect(
      document.getElementById(observe.getAttribute('aria-describedby') as string),
    ).toHaveTextContent('Type the number or URL of the pull request first.');

    const adopt = screen.getByTestId('pr-adopt-submit');
    expect(adopt).toHaveAttribute('aria-disabled', 'true');
    expect(
      document.getElementById(adopt.getAttribute('aria-describedby') as string),
    ).toHaveTextContent('Observe the pull request first.');
  });

  it('adopts the observed pull request and reports the result', async () => {
    vi.spyOn(apiClient, 'observePullRequest').mockResolvedValue(OBSERVATION);
    const adopt = vi.spyOn(apiClient, 'adoptPullRequest').mockResolvedValue({
      plan_id: 'relay-cursor-fix',
      lane: 'runbook',
      branch: 'fix/cursor',
      status: 'staged',
    });
    const onAdopted = vi.fn();
    render(PrAdoptPanel, { props: { projectId: 'p-1', onAdopted } });

    await fireEvent.input(screen.getByRole('textbox', { name: /pull request/i }), {
      target: { value: OBSERVATION.url },
    });
    await fireEvent.click(screen.getByTestId('pr-observe'));
    const adoptButton = await screen.findByTestId('pr-adopt-submit');
    await fireEvent.click(adoptButton);

    expect(adopt).toHaveBeenCalledWith({ project_id: 'p-1', pr_url: OBSERVATION.url });
    expect(onAdopted).toHaveBeenCalledWith(
      expect.objectContaining({ plan_id: 'relay-cursor-fix' }),
    );
  });

  it('asks for acceptance of a flagged pull request before adopting it', async () => {
    const flagged = { ...OBSERVATION, screening: 'flagged' as const };
    vi.spyOn(apiClient, 'observePullRequest').mockResolvedValue(flagged);
    render(PrAdoptPanel, { props: { projectId: 'p-1' } });

    await fireEvent.input(screen.getByRole('textbox', { name: /pull request/i }), {
      target: { value: OBSERVATION.url },
    });
    await fireEvent.click(screen.getByTestId('pr-observe'));

    const adoptButton = await screen.findByTestId('pr-adopt-submit');
    expect(adoptButton).toHaveAttribute('aria-disabled', 'true');
    expect(
      document.getElementById(adoptButton.getAttribute('aria-describedby') as string),
    ).toHaveTextContent('Accept the screening first.');

    await fireEvent.click(screen.getByRole('checkbox'));

    expect(adoptButton).not.toHaveAttribute('aria-disabled', 'true');
  });

  describe('Adopt acts on the pull request that was observed and accepted (WC-014)', () => {
    const flagged = { ...OBSERVATION, screening: 'flagged' as const };

    it('drops the observation and its acceptance once the reference is edited', async () => {
      vi.spyOn(apiClient, 'observePullRequest').mockResolvedValue(flagged);
      const adopt = vi.spyOn(apiClient, 'adoptPullRequest');
      render(PrAdoptPanel, { props: { projectId: 'p-1' } });
      const field = screen.getByRole('textbox', { name: /pull request/i });

      await fireEvent.input(field, { target: { value: '211' } });
      await fireEvent.click(screen.getByTestId('pr-observe'));
      await screen.findByTestId('pr-observation');
      await fireEvent.click(screen.getByRole('checkbox'));
      await fireEvent.input(field, { target: { value: '212' } });

      expect(screen.queryByTestId('pr-observation')).toBeNull();
      const adoptButton = screen.getByTestId('pr-adopt-submit');
      expect(adoptButton).toHaveAttribute('aria-disabled', 'true');
      expect(
        document.getElementById(adoptButton.getAttribute('aria-describedby') as string),
      ).toHaveTextContent('Observe the pull request first.');
      await fireEvent.click(adoptButton);
      expect(adopt).not.toHaveBeenCalled();

      // The acceptance belonged to the first pull request: the next one asks again.
      await fireEvent.click(screen.getByTestId('pr-observe'));
      await screen.findByTestId('pr-observation');
      expect(screen.getByRole('checkbox')).not.toBeChecked();
    });

    it('sends the address of the pull request the card shows, not the typed text', async () => {
      vi.spyOn(apiClient, 'observePullRequest').mockResolvedValue(OBSERVATION);
      const adopt = vi.spyOn(apiClient, 'adoptPullRequest').mockResolvedValue({
        plan_id: 'relay-cursor-fix',
        lane: 'runbook',
        branch: 'fix/cursor',
        status: 'staged',
      });
      render(PrAdoptPanel, { props: { projectId: 'p-1' } });

      await fireEvent.input(screen.getByRole('textbox', { name: /pull request/i }), {
        target: { value: ' 211 ' },
      });
      await fireEvent.click(screen.getByTestId('pr-observe'));
      await fireEvent.click(await screen.findByTestId('pr-adopt-submit'));

      expect(adopt).toHaveBeenCalledWith({ project_id: 'p-1', pr_url: OBSERVATION.url });
    });

    it('does not show an observation that answers after the reference was edited', async () => {
      let answer: (value: PullRequestObservation) => void = () => {};
      vi.spyOn(apiClient, 'observePullRequest').mockReturnValue(
        new Promise<PullRequestObservation>((resolve) => {
          answer = resolve;
        }),
      );
      render(PrAdoptPanel, { props: { projectId: 'p-1' } });
      const field = screen.getByRole('textbox', { name: /pull request/i });

      await fireEvent.input(field, { target: { value: '211' } });
      await fireEvent.click(screen.getByTestId('pr-observe'));
      await fireEvent.input(field, { target: { value: '212' } });
      // The edit gives up the running observation: the act is free for the reference now typed.
      expect(screen.getByTestId('pr-observe')).not.toHaveClass('btn--loading');
      answer(OBSERVATION);
      await settled();

      expect(screen.queryByTestId('pr-observation')).toBeNull();
    });

    it('shows nothing of an observation that fails after the reference was edited', async () => {
      let fail: (reason: Error) => void = () => {};
      vi.spyOn(apiClient, 'observePullRequest').mockReturnValue(
        new Promise<PullRequestObservation>((_resolve, reject) => {
          fail = reject;
        }),
      );
      render(PrAdoptPanel, { props: { projectId: 'p-1' } });
      const field = screen.getByRole('textbox', { name: /pull request/i });

      await fireEvent.input(field, { target: { value: '211' } });
      await fireEvent.click(screen.getByTestId('pr-observe'));
      await fireEvent.input(field, { target: { value: '212' } });
      fail(new Error('the forge did not answer'));
      await settled();

      expect(screen.queryByTestId('pr-error')).toBeNull();
    });

    it('stays busy until the newer of two observations answers, whichever answers first', async () => {
      const answers: Array<(value: PullRequestObservation) => void> = [];
      const observe = vi.spyOn(apiClient, 'observePullRequest').mockImplementation(
        () =>
          new Promise<PullRequestObservation>((resolve) => {
            answers.push(resolve);
          }),
      );
      render(PrAdoptPanel, { props: { projectId: 'p-1' } });
      const field = screen.getByRole('textbox', { name: /pull request/i });
      const act = screen.getByTestId('pr-observe');

      await fireEvent.input(field, { target: { value: '211' } });
      await fireEvent.click(act);
      await fireEvent.input(field, { target: { value: '212' } });
      await fireEvent.click(act);
      expect(observe).toHaveBeenCalledTimes(2);
      expect(observe).toHaveBeenLastCalledWith('p-1', '212');

      // The older one answers first: it neither shows its pull request nor ends the busy state.
      answers[0]?.(OBSERVATION);
      await settled();
      expect(act).toHaveClass('btn--loading');
      expect(screen.queryByTestId('pr-observation')).toBeNull();

      answers[1]?.({ ...OBSERVATION, number: 212, url: `${OBSERVATION.url}2` });
      expect(await screen.findByText('PR #212')).toBeInTheDocument();
      expect(act).not.toHaveClass('btn--loading');
    });
  });
});
