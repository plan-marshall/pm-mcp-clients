import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent, within } from '@testing-library/svelte';
import { get } from 'svelte/store';
import path from 'node:path';
import StartView from './StartView.svelte';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';
import { apiClient, type ConfinedFileList, type EpicDecomposition } from '../api/client';
import { tick } from 'svelte';
import { ClientError } from '../api/errors';
import { navigateTo, runtimeStore, setChatOpen } from '../stores/runtime';
import { resetChatStores } from '../chat/registry';
import { ENTRY_REFRESH_EVENTS } from '../stores/refreshEvents';
import { actSettled } from '../test/settled';
import { makeRuntimeState } from '../test/runtimeState';
import { messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import {
  PROJECT,
  RECIPES,
  entry,
  offersFor,
  representation,
  source,
  sources,
} from '../test/startFixtures';
import { allowDictation } from '../test/voice';

/**
 * The start view's two patterns: the error block of a failed read with its act, the skeletons of a
 * read still in flight, and the act line of a failure the act itself reported.
 */

/**
 * @param repr the representation the entry is opened with
 * @returns nothing; the client is stubbed for one open entry
 */
function arrangeOpen(repr = sources()): void {
  vi.spyOn(apiClient, 'openEntry').mockResolvedValue(repr);
  vi.spyOn(apiClient, 'getEntry').mockResolvedValue(repr);
  vi.spyOn(apiClient, 'subscribeEntryEvents').mockReturnValue(() => {});
  vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
    favourites: [],
    recent: [],
    all_projects: [],
    being_added: [],
  });
}

/**
 * Opens the one "Add a source" menu and picks a kind.
 *
 * @param kind the source kind the operator adds
 */
async function pickSource(kind: string): Promise<void> {
  await fireEvent.click(screen.getByTestId('source-add-menu'));
  await fireEvent.click(screen.getByTestId(`action-${kind}`));
}

/**
 * @param repository the `owner/repo` the project's explorer read answers
 * @returns an explorer representation naming the project's own remote
 */
function explorerWith(
  repository: string,
): Awaited<ReturnType<typeof apiClient.getProjectExplorer>> {
  return {
    favourites: [],
    recent: [],
    all_projects: [
      {
        project_id: PROJECT,
        display_name: PROJECT,
        remote_url: `https://github.com/${repository}.git`,
        readiness: 'ready',
        needs_operator_count: 0,
        active_plans_count: 0,
        active_epics_count: 0,
        is_favourite: false,
        is_released: false,
      },
    ],
    being_added: [],
  };
}

describe('StartView', () => {
  it("shows the sentence of the act failure's code instead of the code", async () => {
    arrangeOpen();
    vi.spyOn(apiClient, 'actEntry').mockRejectedValue(new ClientError('timeout'));

    render(StartView, { projectId: PROJECT, kind: 'plan' });

    await screen.findByTestId('source-list');
    await fireEvent.input(screen.getByTestId('description-input'), {
      target: { value: 'Add a Codeberg provider for issues' },
    });
    await fireEvent.click(screen.getByTestId('description-add'));

    const banner = await screen.findByTestId('start-action-error');
    // A failure that arrives is announced, not only drawn (WC-131).
    expect(banner).toHaveAttribute('role', 'alert');
    expect(banner.textContent?.trim()).toBe(
      'The start failed: Try again; if it keeps taking this long, check that the runtime is running.',
    );
  });

  it('draws the error pattern with its act when the entry cannot be read', async () => {
    vi.spyOn(apiClient, 'getEntry').mockRejectedValue(new ClientError('network_offline'));
    vi.spyOn(apiClient, 'subscribeEntryEvents').mockReturnValue(() => {});

    render(StartView, { entryId: 'ent-3f9a2c41' });

    const error = await screen.findByTestId('start-error');
    expect(error).toHaveTextContent('The machine is not reachable');
    expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument();
  });

  it('puts the id of the project into the command a failed read offers to copy (WR2-031)', async () => {
    vi.spyOn(apiClient, 'openEntry').mockRejectedValue(new Error('enrolment_tampered'));
    vi.spyOn(apiClient, 'subscribeEntryEvents').mockReturnValue(() => {});

    render(StartView, { projectId: PROJECT, kind: 'plan' });

    const error = await screen.findByTestId('start-error');
    expect(error).toHaveTextContent(`pm-operator accept-edit enrolment ${PROJECT}.`);
  });

  it('draws the setup gate with its spinner while the entry is still being opened', async () => {
    vi.spyOn(apiClient, 'openEntry').mockReturnValue(new Promise(() => {}));
    vi.spyOn(apiClient, 'subscribeEntryEvents').mockReturnValue(() => {});

    render(StartView, { projectId: PROJECT, kind: 'plan' });

    const loading = await screen.findByTestId('start-loading');
    expect(loading).toHaveTextContent("Checking the project's setup…");
    expect(
      within(screen.getByTestId('start-gate-checking')).getByRole('status'),
    ).toBeInTheDocument();
  });

  it('shows the gate text once under reduced motion, where the spinner prints its own label', () => {
    // The spinner's label is the same sentence the paragraph carries; under `reduce` the ring
    // stands still and its label shows, so the sibling paragraph would print the text twice
    // (PLAN-211's Spinner rule, which `PairingView` applies to its own spinner).
    const css = stylesheetOf(path.resolve(__dirname, './StartView.svelte'));
    const reduce = blockOf(css, '@media (prefers-reduced-motion: reduce)');

    expect(ruleOf(reduce, '.start-view__gate-check .start-view__status')).toContain(
      'display: none',
    );
  });

  it('bounds the setup gate at 20 seconds', async () => {
    const open = vi.spyOn(apiClient, 'openEntry').mockResolvedValue(sources());
    vi.spyOn(apiClient, 'subscribeEntryEvents').mockReturnValue(() => {});

    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');

    expect(open).toHaveBeenCalledTimes(1);
    const [, request, signal, timeoutMs] = open.mock.calls[0];
    expect(request).toEqual({ kind: 'plan' });
    expect(signal).toBeInstanceOf(AbortSignal);
    expect(timeoutMs).toBe(20_000);
  });

  it('shows what is started, and in which project, as the title above the steps (WR2-157)', async () => {
    arrangeOpen(sources({ kind_offers: offersFor('plan') }));

    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');

    const title = screen.getByRole('heading', { level: 1 });
    expect(title).toHaveTextContent('Start a plan in pm-mcp-clients');
    expect(title).not.toHaveClass('sr-only');
    expect(title).toHaveClass('start-view__title');
    // It stands above the steps, on a line of its own.
    expect(title.nextElementSibling).toHaveClass('start-view__marks');
    const css = stylesheetOf(path.resolve(__dirname, './StartView.svelte'));
    expect(ruleOf(css, '.start-view__title')).toContain('flex-basis: 100%');
  });

  it('draws a neutral empty state with its act inside the card when the start names no project, and leads to the projects', async () => {
    runtimeStore.set(makeRuntimeState({ currentRoute: 'start', startEntryId: null }));

    render(StartView, {});

    const pattern = await screen.findByTestId('start-no-project');
    // Projects may exist; only none was chosen (WR2-156).
    expect(pattern).toHaveTextContent('Which project should the work start in?');
    // WR2-337: the step has no act for the card's foot, so no foot and no rule above nothing.
    await vi.waitFor(() =>
      expect(screen.getByTestId('wizard-page-footer')).toHaveAttribute('hidden'),
    );
    expect(pattern.querySelector('.error-state')).toBeNull();
    const card = pattern.querySelector<HTMLElement>('.empty-state');
    expect(card).not.toBeNull();
    await fireEvent.click(
      within(card as HTMLElement).getByRole('button', { name: 'Choose a project' }),
    );

    expect(get(runtimeStore).currentRoute).toBe('projects');
  });

  it('adopts the project of an entry opened by its id', async () => {
    arrangeOpen();
    runtimeStore.set(makeRuntimeState({ currentRoute: 'start', startProjectId: null }));

    render(StartView, { entryId: 'ent-3f9a2c41' });

    await screen.findByTestId('source-list');
    expect(get(runtimeStore).startProjectId).toBe(PROJECT);
  });

  it('tells the top bar the kind of an entry opened by its id (WR2-158)', async () => {
    vi.spyOn(apiClient, 'getEntry').mockResolvedValue(
      sources({ kind: 'epic', state: 'start-epic.sources' }),
    );
    // The tab started a plan last: the store still says so when the epic's entry is addressed.
    runtimeStore.set(makeRuntimeState({ currentRoute: 'start', startKind: 'plan' }));

    render(StartView, { entryId: 'ent-3f9a2c41' });

    await screen.findByTestId('source-list');
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'Start an epic in pm-mcp-clients',
    );
    expect(get(runtimeStore).startKind).toBe('epic');
  });

  it('closes the abandon question when another entry is addressed', async () => {
    arrangeOpen(sources());
    const rendered = render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');

    await fireEvent.click(screen.getByRole('button', { name: 'More' }));
    await fireEvent.click(await screen.findByTestId('action-abandon'));
    expect(await screen.findByTestId('confirm-dialog')).toBeInTheDocument();

    await rendered.rerender({ entryId: 'ent-other', projectId: null, kind: 'plan' });

    await vi.waitFor(() => expect(screen.queryByTestId('confirm-dialog')).toBeNull());
  });

  describe("the sources step's fields (D1)", () => {
    /** @returns a confined listing with one file to pick */
    function listing(): ConfinedFileList {
      return {
        project_id: PROJECT,
        root: 'checkout',
        path: '',
        entries: [
          { name: 'pom.xml', path: 'pom.xml', directory: false, size: 100, readable: true },
        ],
        truncated: false,
      };
    }

    /**
     * Opens the copy-or-move form by adding one document through the picker.
     *
     * @returns the act spy whose calls the assertions read
     */
    async function openDocumentsMode(before: () => Promise<void> = async () => {}) {
      arrangeOpen();
      vi.spyOn(apiClient, 'listProjectFiles').mockResolvedValue(listing());
      const act = vi
        .spyOn(apiClient, 'actEntry')
        .mockResolvedValueOnce(
          sources({
            sources: [
              source({
                source_id: 'src-docs-1',
                kind: 'documents',
                reference: 'pom.xml',
                state: 'checking',
              }),
            ],
          }),
        )
        .mockResolvedValue(sources());

      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await before();
      await pickSource('documents');
      await screen.findByTestId('confined-file-picker');
      await fireEvent.click(screen.getByRole('checkbox', { name: 'pom.xml' }));
      await fireEvent.click(screen.getByTestId('picker-add'));
      await screen.findByTestId('documents-mode');
      return act;
    }

    it.each([
      ['issue', 'issue-panel'],
      ['pull_request', 'pr-panel'],
    ])(
      'asks copy or move once documents are picked over an open %s form, which gives way',
      async (kind, panel) => {
        await openDocumentsMode(async () => {
          await pickSource(kind);
          await screen.findByTestId(panel);
        });

        expect(screen.getByTestId('documents-mode')).toBeInTheDocument();
        expect(screen.queryByTestId(panel)).toBeNull();
      },
    );

    it('takes a dictation into the description, for the project of the start', async () => {
      const { sentFrom } = allowDictation();
      arrangeOpen();
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(sources());
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');

      const sent = await sentFrom(screen.getByTestId('description-input'));

      expect(sent).toMatchObject({ project: PROJECT });
      expect(act).not.toHaveBeenCalled();
    });

    it('adds the description by Ctrl+Enter, and not by Enter', async () => {
      arrangeOpen();
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(sources());

      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      const description = screen.getByTestId('description-input');
      await fireEvent.input(description, { target: { value: 'Add a Codeberg provider' } });

      await fireEvent.keyDown(description, { key: 'Enter' });
      expect(act).not.toHaveBeenCalled();

      await fireEvent.keyDown(description, { key: 'Enter', ctrlKey: true });

      await vi.waitFor(() =>
        expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'add_description', {
          text: 'Add a Codeberg provider',
        }),
      );
    });

    it('adds the issue by Enter in the issue field', async () => {
      arrangeOpen();
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(
        explorerWith('plan-marshall/pm-mcp-clients'),
      );
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(sources());

      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await pickSource('issue');
      const issue = screen.getByTestId('issue-input');
      await fireEvent.input(issue, {
        target: { value: 'https://github.com/plan-marshall/pm-mcp-clients/issues/212' },
      });

      await fireEvent.keyDown(issue, { key: 'Enter' });

      await vi.waitFor(() =>
        expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'add_issue', {
          reference: 'https://github.com/plan-marshall/pm-mcp-clients/issues/212',
        }),
      );
    });

    it('posts a description once when Ctrl+Enter is pressed again before the answer (WC-128)', async () => {
      arrangeOpen();
      const act = vi.spyOn(apiClient, 'actEntry').mockReturnValue(new Promise(() => {}));
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      const description = screen.getByTestId('description-input');
      await fireEvent.input(description, { target: { value: 'Add a Codeberg provider' } });

      await fireEvent.keyDown(description, { key: 'Enter', ctrlKey: true });
      await fireEvent.keyDown(description, { key: 'Enter', ctrlKey: true });

      expect(act).toHaveBeenCalledTimes(1);
    });

    it('adds no issue by Enter while another act of the entry is on its way (WC-128)', async () => {
      arrangeOpen(sources({ sources: [source()] }));
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(
        explorerWith('plan-marshall/pm-mcp-clients'),
      );
      const act = vi.spyOn(apiClient, 'actEntry').mockReturnValue(new Promise(() => {}));
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await pickSource('issue');
      const issue = screen.getByTestId('issue-input');
      await fireEvent.input(issue, { target: { value: '212' } });
      await fireEvent.click(screen.getByTestId('remove-src-1'));
      await vi.waitFor(() => expect(screen.getByTestId('issue-submit')).toBeDisabled());

      await fireEvent.keyDown(issue, { key: 'Enter' });
      await tick();
      await tick();

      expect(act).toHaveBeenCalledTimes(1);
      expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'remove:src-1', {});
    });

    it('carries neither typed text, an open form nor a failure to another entry (WC-129)', async () => {
      arrangeOpen();
      vi.spyOn(apiClient, 'actEntry').mockRejectedValue(new ClientError('timeout'));
      const rendered = render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await fireEvent.input(screen.getByTestId('description-input'), {
        target: { value: 'Typed for the first entry' },
      });
      await fireEvent.click(screen.getByTestId('description-add'));
      await screen.findByTestId('start-action-error');
      await pickSource('issue');
      await fireEvent.input(screen.getByTestId('issue-input'), { target: { value: '212' } });
      vi.mocked(apiClient.getEntry).mockResolvedValue(
        sources({ entry_id: 'ent-other', sources: [source()] }),
      );

      await rendered.rerender({ entryId: 'ent-other', projectId: null, kind: 'plan' });

      await screen.findByTestId('source-src-1');
      expect(screen.queryByTestId('issue-panel')).toBeNull();
      expect(screen.queryByTestId('start-action-error')).toBeNull();
      await pickSource('issue');
      expect(screen.getByTestId('issue-input')).toHaveValue('');
      await pickSource('description');
      expect(screen.getByTestId('description-input')).toHaveValue('');
    });

    describe('typed text is not lost by leaving unasked (Settle first, components-fields.adoc)', () => {
      /** @returns whether leaving the page now is asked for first */
      function leavingAsks(): boolean {
        const leaving = new Event('beforeunload', { cancelable: true });
        window.dispatchEvent(leaving);
        return leaving.defaultPrevented;
      }

      it('asks before a typed description is lost, and not once it was added', async () => {
        arrangeOpen();
        vi.spyOn(apiClient, 'actEntry').mockResolvedValue(sources({ sources: [source()] }));
        render(StartView, { projectId: PROJECT, kind: 'plan' });
        await screen.findByTestId('source-list');
        expect(leavingAsks()).toBe(false);

        await fireEvent.input(screen.getByTestId('description-input'), {
          target: { value: 'Add a Codeberg provider' },
        });
        await vi.waitFor(() => expect(leavingAsks()).toBe(true));

        await fireEvent.click(screen.getByTestId('description-add'));
        await vi.waitFor(() => expect(leavingAsks()).toBe(false));
      });

      it('asks before the app itself leaves the page: Stay keeps page and text, Leave goes', async () => {
        arrangeOpen();
        runtimeStore.set(makeRuntimeState({ currentRoute: 'start' }));
        render(StartView, { projectId: PROJECT, kind: 'plan' });
        await screen.findByTestId('source-list');
        await fireEvent.input(screen.getByTestId('description-input'), {
          target: { value: 'Add a Codeberg provider' },
        });
        await tick();

        // A click in the rail, a breadcrumb or an act: the app's own route change.
        navigateTo('projects');

        expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
        expect(get(runtimeStore).currentRoute).toBe('start');

        await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));

        await vi.waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
        expect(get(runtimeStore).currentRoute).toBe('start');
        expect(screen.getByTestId('description-input')).toHaveValue('Add a Codeberg provider');

        navigateTo('projects');
        await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

        await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('projects'));
      });

      it('does not ask when the entry with its typed text was abandoned: that leave is meant', async () => {
        arrangeOpen();
        runtimeStore.set(makeRuntimeState({ currentRoute: 'start' }));
        vi.spyOn(apiClient, 'actEntry').mockResolvedValue(sources());
        render(StartView, { projectId: PROJECT, kind: 'plan' });
        await screen.findByTestId('source-list');
        await fireEvent.input(screen.getByTestId('description-input'), {
          target: { value: 'Add a Codeberg provider' },
        });
        await fireEvent.click(screen.getByRole('button', { name: 'More' }));
        await fireEvent.click(await screen.findByTestId('action-abandon'));

        const question = await screen.findByTestId('confirm-dialog');
        await fireEvent.click(within(question).getByRole('button', { name: 'Abandon' }));

        await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('projects'));
        expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
      });

      it.each([
        ['issue', 'issue-input', 'issue-submit', 'issue-panel'],
        ['pull_request', 'pr-input', 'pr-submit', 'pr-panel'],
      ])(
        'keeps the form of a %s whose act failed, with its reference, and still asks',
        async (kind, input, submit, panel) => {
          arrangeOpen();
          vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(
            explorerWith('plan-marshall/pm-mcp-clients'),
          );
          const act = vi.spyOn(apiClient, 'actEntry').mockRejectedValue(new ClientError('timeout'));
          render(StartView, { projectId: PROJECT, kind: 'plan' });
          await screen.findByTestId('source-list');
          await pickSource(kind);
          await fireEvent.input(screen.getByTestId(input), { target: { value: '#212' } });
          await vi.waitFor(() => expect(screen.getByTestId(submit)).not.toBeDisabled());

          await fireEvent.click(screen.getByTestId(submit));
          await vi.waitFor(() => expect(act).toHaveBeenCalledTimes(1));
          await vi.waitFor(() => {
            const control = screen.getByTestId(submit);
            expect(control).not.toBeDisabled();
            expect(control).not.toHaveAttribute('aria-disabled', 'true');
          });

          expect(screen.getByTestId(panel)).toBeInTheDocument();
          expect(screen.getByTestId(input)).toHaveValue('#212');
          expect(leavingAsks()).toBe(true);
        },
      );

      it('asks before a typed reason for accepting a source is lost, and not once it was left', async () => {
        arrangeOpen(
          sources({
            kind_offers: offersFor('plan'),
            sources: [
              source({
                source_id: 'src-pr-1',
                kind: 'pull_request',
                reference: 'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
                state: 'flagged',
                trust: 'untrusted',
                verdict: 'flagged',
              }),
            ],
          }),
        );
        render(StartView, { projectId: PROJECT, kind: 'plan' });
        await screen.findByTestId('source-list');
        await fireEvent.click(await screen.findByTestId('accept-src-pr-1'));
        expect(leavingAsks()).toBe(false);

        await fireEvent.input(screen.getByTestId('accept-reason-src-pr-1'), {
          target: { value: 'read as data' },
        });
        await vi.waitFor(() => expect(leavingAsks()).toBe(true));

        await fireEvent.input(screen.getByTestId('accept-reason-src-pr-1'), {
          target: { value: '' },
        });
        await vi.waitFor(() => expect(leavingAsks()).toBe(false));
      });

      it('keeps the reason of an accept that failed, and still asks', async () => {
        arrangeOpen(
          sources({
            kind_offers: offersFor('plan'),
            sources: [
              source({
                source_id: 'src-pr-1',
                kind: 'pull_request',
                reference: 'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
                state: 'flagged',
                trust: 'untrusted',
                verdict: 'flagged',
              }),
            ],
          }),
        );
        const act = vi.spyOn(apiClient, 'actEntry').mockRejectedValue(new ClientError('timeout'));
        render(StartView, { projectId: PROJECT, kind: 'plan' });
        await screen.findByTestId('source-list');
        await fireEvent.click(await screen.findByTestId('accept-src-pr-1'));
        await fireEvent.input(screen.getByTestId('accept-reason-src-pr-1'), {
          target: { value: 'read as data' },
        });

        await fireEvent.click(screen.getByTestId('accept-confirm-src-pr-1'));
        await vi.waitFor(() =>
          expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'accept:src-pr-1', {
            reason: 'read as data',
          }),
        );
        await vi.waitFor(() =>
          expect(screen.getByTestId('accept-confirm-src-pr-1')).not.toBeDisabled(),
        );

        expect(screen.getByTestId('accept-reason-src-pr-1')).toHaveValue('read as data');
        expect(leavingAsks()).toBe(true);
      });

      it.each([
        ['issue', 'issue-input', 'issue-submit'],
        ['pull_request', 'pr-input', 'pr-submit'],
      ])(
        'holds the reference of a %s still while it is sent, asks nothing then, and forgets it once added',
        async (kind, input, submit) => {
          arrangeOpen();
          vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(
            explorerWith('plan-marshall/pm-mcp-clients'),
          );
          let answer: (value: ReturnType<typeof sources>) => void = () => {};
          const act = vi.spyOn(apiClient, 'actEntry').mockReturnValue(
            new Promise<ReturnType<typeof sources>>((resolve) => {
              answer = resolve;
            }),
          );
          render(StartView, { projectId: PROJECT, kind: 'plan' });
          await screen.findByTestId('source-list');
          await pickSource(kind);
          await fireEvent.input(screen.getByTestId(input), { target: { value: '#212' } });
          await vi.waitFor(() => expect(screen.getByTestId(submit)).not.toBeDisabled());
          expect(leavingAsks()).toBe(true);

          await fireEvent.click(screen.getByTestId(submit));
          await vi.waitFor(() => expect(act).toHaveBeenCalledTimes(1));

          // Under way: the text is being sent, so it cannot be changed and leaving loses nothing.
          expect(screen.getByTestId(input)).toHaveAttribute('readonly');
          expect(leavingAsks()).toBe(false);

          answer(sources());
          await vi.waitFor(() => expect(screen.queryByTestId(input)).toBeNull());

          // The form of the kind opens empty the next time.
          await pickSource(kind);
          expect(await screen.findByTestId(input)).toHaveValue('');
          expect(leavingAsks()).toBe(false);
        },
      );

      it('asks before a typed reference is lost, also behind "Not now", and not once it was emptied', async () => {
        arrangeOpen();
        render(StartView, { projectId: PROJECT, kind: 'plan' });
        await screen.findByTestId('source-list');
        await pickSource('issue');
        await fireEvent.input(screen.getByTestId('issue-input'), { target: { value: '212' } });
        await vi.waitFor(() => expect(leavingAsks()).toBe(true));

        await fireEvent.click(
          within(screen.getByTestId('issue-panel')).getByRole('button', { name: 'Not now' }),
        );

        // "Not now" closes the form and keeps its text behind the kind, as it does a description's.
        await vi.waitFor(() => expect(screen.queryByTestId('issue-panel')).toBeNull());
        expect(leavingAsks()).toBe(true);

        await pickSource('issue');
        await fireEvent.input(screen.getByTestId('issue-input'), { target: { value: '' } });

        await vi.waitFor(() => expect(leavingAsks()).toBe(false));
      });
    });

    it('posts no documents mode until Add documents or Enter, then posts the chosen mode', async () => {
      const act = await openDocumentsMode();
      const form = screen.getByTestId('documents-mode');
      expect(act).toHaveBeenCalledTimes(1);

      await fireEvent.click(within(form).getAllByRole('radio')[1]);
      expect(act).toHaveBeenCalledTimes(1);

      await fireEvent.keyDown(form, { key: 'Enter' });

      await vi.waitFor(() =>
        expect(act).toHaveBeenLastCalledWith('ent-3f9a2c41', 'documents_mode:move', {}),
      );
    });

    it('posts move_always from Add documents when Always is checked', async () => {
      const act = await openDocumentsMode();
      const form = screen.getByTestId('documents-mode');

      await fireEvent.click(within(form).getAllByRole('radio')[1]);
      await fireEvent.click(screen.getByTestId('documents-always'));
      await fireEvent.click(screen.getByTestId('documents-add'));

      expect(act).toHaveBeenLastCalledWith('ent-3f9a2c41', 'documents_mode:move_always', {});
    });
  });

  describe('the step marks (D2)', () => {
    it('carries neither --done nor --active on the check mark at the sources step', async () => {
      arrangeOpen();

      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');

      const marks = screen.getByTestId('start-step-trail').querySelectorAll('.start-view__mark');
      expect(marks[2]).not.toHaveClass('start-view__mark--done');
      expect(marks[2]).not.toHaveClass('start-view__mark--active');
    });
  });

  describe('the names and the acts of the start (VA-32)', () => {
    it('names every step of a plan trail', async () => {
      arrangeOpen();
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');

      const trail = screen.getByTestId('start-step-trail');
      const names = Array.from(trail.querySelectorAll('.start-view__step')).map((element) =>
        element.textContent?.trim(),
      );
      expect(names).toEqual(['Sources', 'Ready', 'Started']);
      const current = trail.querySelectorAll('[aria-current="step"]');
      expect(current).toHaveLength(1);
      expect(current[0]).toHaveTextContent('Sources');
    });

    it('names the decomposition step of an epic trail', async () => {
      arrangeOpen(representation({ entry: entry({ kind: 'epic', state: 'start-epic.sources' }) }));
      render(StartView, { projectId: PROJECT, kind: 'epic' });
      await screen.findByTestId('source-list');

      const trail = screen.getByTestId('start-step-trail');
      const names = Array.from(trail.querySelectorAll('.start-view__step')).map((element) =>
        element.textContent?.trim(),
      );
      expect(names).toEqual(['Sources', 'Ready', 'Started', 'Decomposition']);
    });

    it('keeps the entry overflow inside the card’s act row with the step’s primary act', async () => {
      arrangeOpen();
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');

      const card = screen.getByTestId('wizard-page-card');
      const acts = card.querySelector('.wizard-page__acts');
      expect(acts).not.toBeNull();
      const overflow = within(card).getByRole('button', { name: 'More' });
      const primary = within(card).getByTestId('source-continue');
      expect(acts?.contains(overflow)).toBe(true);
      expect(acts?.contains(primary)).toBe(true);
    });

    it('draws Chat as a boxed button', async () => {
      arrangeOpen();
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');

      const chat = screen.getByTestId('source-chat');
      expect(chat).toHaveClass('btn');
      expect(chat).toHaveClass('btn--secondary');
      expect(chat).not.toHaveClass('btn--ghost');
    });
  });

  it('lets the docked chat fill the side column and shrink below its transcript (WR2-032)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'StartView.svelte'));
    const chat = ruleOf(sheet, '.start-view__chat');

    expect(chat).toContain('flex: 1 1 auto');
    expect(chat).toContain('min-block-size: 0');
  });

  it('turns the divider of the two choices where they wrap, by the width of their panel (WC-169)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'StartView.svelte'));
    // Two columns of 16rem fit from 32rem on, whatever the window beside the wizard's column holds.
    expect(ruleOf(sheet, '.start-view__choices')).toContain('minmax(16rem, 1fr)');
    expect(ruleOf(sheet, '.start-view__choices')).toMatch(
      /container:\s*start-choices\s*\/\s*inline-size/,
    );
    const stacked = blockOf(sheet, '@container start-choices (width < 32rem)');

    expect(ruleOf(stacked, '.start-view__choice + .start-view__choice')).toContain(
      'border-block-start: 1px solid var(--color-border)',
    );
    expect(sheet).not.toMatch(/@media[^{]*max-width/);
    expect(sheet).not.toMatch(/font-weight:\s*\d/);
  });

  describe('the card’s divider (D4)', () => {
    it('draws the nested panel as a divider instead of a card inside the card', () => {
      const sheet = stylesheetOf(path.resolve(__dirname, 'StartView.svelte'));
      const panel = ruleOf(sheet, '.start-view__panel');

      expect(panel).toContain('border-block-start: 1px solid var(--color-border)');
      expect(panel).not.toContain('background-color');
      expect(panel).not.toContain('border-radius');
      expect(panel).not.toContain('border: 1px');
    });

    it('draws no divider above a panel that is the first thing in the card (WR2-337)', () => {
      const sheet = stylesheetOf(path.resolve(__dirname, 'StartView.svelte'));
      const first = ruleOf(sheet, '.start-view__panel:first-child');

      // A divider separates the panel from what stands above it; with nothing above, it has none.
      expect(first).toContain('border-block-start: 0');
      expect(first).toContain('padding-block-start: 0');
    });
  });

  describe("the project's own repository (D3)", () => {
    it('puts the focus into the field of the kind that was chosen in "Add a source" (WR2-265)', async () => {
      arrangeOpen();
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(
        explorerWith('plan-marshall/demo'),
      );

      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');

      await pickSource('issue');
      await vi.waitFor(() =>
        expect(document.activeElement).toBe(screen.getByTestId('issue-input')),
      );

      await pickSource('pull_request');
      await vi.waitFor(() => expect(document.activeElement).toBe(screen.getByTestId('pr-input')));
    });

    it('adds an issue of the own repository without a grant while the read is pending', async () => {
      arrangeOpen();
      let answer: (value: ReturnType<typeof explorerWith>) => void = () => {};
      const pending = new Promise<ReturnType<typeof explorerWith>>((resolve) => {
        answer = resolve;
      });
      vi.spyOn(apiClient, 'getProjectExplorer').mockReturnValue(pending);
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(sources());

      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await pickSource('issue');
      await fireEvent.input(screen.getByTestId('issue-input'), { target: { value: '#212' } });
      await fireEvent.click(screen.getByTestId('issue-submit'));

      expect(screen.queryByTestId('grant-modal')).toBeNull();
      expect(act).not.toHaveBeenCalled();

      answer(explorerWith('plan-marshall/pm-mcp-clients-code'));

      await vi.waitFor(() =>
        expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'add_issue', {
          reference: 'https://github.com/plan-marshall/pm-mcp-clients-code/issues/212',
        }),
      );
      expect(screen.queryByTestId('grant-modal')).toBeNull();
    });

    it('asks for the grant when the project names no remote, even for its own repository name', async () => {
      arrangeOpen();
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(sources());

      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await pickSource('issue');
      await fireEvent.input(screen.getByTestId('issue-input'), {
        target: { value: 'https://github.com/plan-marshall/pm-mcp-clients/issues/212' },
      });
      await fireEvent.click(screen.getByTestId('issue-submit'));

      expect(await screen.findByTestId('grant-modal')).toBeInTheDocument();
      expect(act).not.toHaveBeenCalled();
    });

    it('adds one issue when submit is clicked twice while the read is pending', async () => {
      arrangeOpen();
      let answer: (value: ReturnType<typeof explorerWith>) => void = () => {};
      const pending = new Promise<ReturnType<typeof explorerWith>>((resolve) => {
        answer = resolve;
      });
      vi.spyOn(apiClient, 'getProjectExplorer').mockReturnValue(pending);
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(sources());

      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await pickSource('issue');
      await fireEvent.input(screen.getByTestId('issue-input'), { target: { value: '#212' } });
      await fireEvent.click(screen.getByTestId('issue-submit'));
      expect(screen.getByTestId('issue-submit')).toHaveAttribute('aria-disabled', 'true');
      await fireEvent.keyDown(screen.getByTestId('issue-input'), { key: 'Enter' });

      answer(explorerWith('plan-marshall/pm-mcp-clients'));
      await vi.waitFor(() => expect(act).toHaveBeenCalledTimes(1));
      expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'add_issue', {
        reference: 'https://github.com/plan-marshall/pm-mcp-clients/issues/212',
      });
    });

    it('does not post the issue to an entry the view left while the read was pending', async () => {
      arrangeOpen();
      let answer: (value: ReturnType<typeof explorerWith>) => void = () => {};
      const pending = new Promise<ReturnType<typeof explorerWith>>((resolve) => {
        answer = resolve;
      });
      vi.spyOn(apiClient, 'getProjectExplorer').mockReturnValue(pending);
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(sources());
      const read = vi
        .spyOn(apiClient, 'getEntry')
        .mockResolvedValue(
          representation({ entry: entry({ entry_id: 'ent-other', title: 'Other entry' }) }),
        );

      const rendered = render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await pickSource('issue');
      await fireEvent.input(screen.getByTestId('issue-input'), { target: { value: '#212' } });
      await fireEvent.click(screen.getByTestId('issue-submit'));

      await rendered.rerender({ entryId: 'ent-other', projectId: null, kind: 'plan' });
      await vi.waitFor(() => expect(read).toHaveBeenCalledWith('ent-other'));
      await vi.waitFor(() => expect(screen.queryByTestId('start-loading')).toBeNull());

      // The form of the entry before went with it (WC-129); the one of this entry is free again
      // once the submission of the entry before has ended.
      expect(screen.queryByTestId('issue-panel')).toBeNull();
      answer(explorerWith('plan-marshall/pm-mcp-clients'));
      await pickSource('issue');
      await fireEvent.input(screen.getByTestId('issue-input'), { target: { value: '#7' } });
      await vi.waitFor(() => expect(screen.getByTestId('issue-submit')).not.toBeDisabled());

      expect(act).not.toHaveBeenCalled();
    });

    it.each([
      ['issue', 'issue-input', 'issue-submit', '#212'],
      ['pull_request', 'pr-input', 'pr-submit', '#214'],
    ])(
      'sends no %s beside an act that started while the project was still being read',
      async (kind, input, submit, reference) => {
        arrangeOpen();
        let answer: (value: ReturnType<typeof explorerWith>) => void = () => {};
        const pending = new Promise<ReturnType<typeof explorerWith>>((resolve) => {
          answer = resolve;
        });
        vi.spyOn(apiClient, 'getProjectExplorer').mockReturnValue(pending);
        // The act that starts during the wait stays under way.
        const act = vi.spyOn(apiClient, 'actEntry').mockReturnValue(new Promise(() => {}));

        render(StartView, { projectId: PROJECT, kind: 'plan' });
        await screen.findByTestId('source-list');
        await pickSource(kind);
        await fireEvent.input(screen.getByTestId(input), { target: { value: reference } });
        await fireEvent.click(screen.getByTestId(submit));
        await fireEvent.click(screen.getByRole('button', { name: 'More' }));
        await fireEvent.click(await screen.findByTestId('action-abandon'));
        const question = await screen.findByTestId('confirm-dialog');
        await fireEvent.click(within(question).getByRole('button', { name: 'Abandon' }));
        await vi.waitFor(() => expect(act).toHaveBeenCalledTimes(1));

        answer(explorerWith('plan-marshall/pm-mcp-clients'));
        await pending;
        await tick();
        await tick();

        expect(act).toHaveBeenCalledTimes(1);
        expect(act.mock.calls[0]?.[1]).toBe('abandon');
        // The reference stays in its form, to be sent once the act has ended.
        expect(screen.getByTestId(input)).toHaveValue(reference);
      },
    );

    it('posts the reference the operator submitted, not one typed during the wait', async () => {
      arrangeOpen();
      let answer: (value: ReturnType<typeof explorerWith>) => void = () => {};
      const pending = new Promise<ReturnType<typeof explorerWith>>((resolve) => {
        answer = resolve;
      });
      vi.spyOn(apiClient, 'getProjectExplorer').mockReturnValue(pending);
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(sources());

      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await pickSource('issue');
      await fireEvent.input(screen.getByTestId('issue-input'), { target: { value: '#212' } });
      await fireEvent.click(screen.getByTestId('issue-submit'));
      await fireEvent.input(screen.getByTestId('issue-input'), { target: { value: '#213' } });

      answer(explorerWith('plan-marshall/pm-mcp-clients'));

      await vi.waitFor(() =>
        expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'add_issue', {
          reference: 'https://github.com/plan-marshall/pm-mcp-clients/issues/212',
        }),
      );
    });
  });

  describe('the live entry', () => {
    /** @returns the listener the view registered for the entry's events */
    function arrangeEvents(): { emit: (event: string) => void } {
      let listener: ((event: string, data: unknown) => void) | null = null;
      vi.spyOn(apiClient, 'subscribeEntryEvents').mockImplementation((_id, callback) => {
        listener = callback as (event: string, data: unknown) => void;
        return () => {};
      });
      return { emit: (event) => listener?.(event, {}) };
    }

    it.each(ENTRY_REFRESH_EVENTS)(
      're-reads the entry on %s and shows what changed',
      async (event) => {
        arrangeOpen();
        const { emit } = arrangeEvents();
        const read = vi
          .spyOn(apiClient, 'getEntry')
          .mockResolvedValue(sources({ sources: [source({ title: 'Read by the event' })] }));
        render(StartView, { projectId: PROJECT, kind: 'plan' });
        await screen.findByTestId('source-list');

        emit(event);

        expect(await screen.findByText('Read by the event')).toBeInTheDocument();
        expect(read).toHaveBeenCalledWith('ent-3f9a2c41');
      },
    );

    it('does not re-read the entry when chat.ended arrives: the chat is the chat store’s own read', async () => {
      arrangeOpen();
      const { emit } = arrangeEvents();
      const read = vi.spyOn(apiClient, 'getEntry');
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');

      emit('chat.ended');

      expect(read).not.toHaveBeenCalled();
    });

    it.each([
      'chat.turn.delta',
      'chat.turn.completed',
      'chat.proposal',
      'entry.changed',
      'source.changed',
      'chat.turn',
    ])(
      "does not re-read the entry on %s: a chat event is the chat's own read, and the rest is a piece of a turn or a name no contract has",
      async (event) => {
        arrangeOpen();
        const { emit } = arrangeEvents();
        const read = vi.spyOn(apiClient, 'getEntry');
        render(StartView, { projectId: PROJECT, kind: 'plan' });
        await screen.findByTestId('source-list');

        emit(event);

        expect(read).not.toHaveBeenCalled();
      },
    );

    it('does not let an older read that completes last restore what a newer read replaced', async () => {
      arrangeOpen(sources({ sources: [source({ title: 'Shown before' })] }));
      const { emit } = arrangeEvents();
      let finishOlder: (resource: ReturnType<typeof sources>) => void = () => {};
      const older = new Promise<ReturnType<typeof sources>>((resolve) => {
        finishOlder = resolve;
      });
      const read = vi
        .spyOn(apiClient, 'getEntry')
        .mockReturnValueOnce(older)
        .mockResolvedValueOnce(sources({ sources: [source({ title: 'After the removal' })] }));
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByText('Shown before');

      emit('source.added');
      emit('source.removed');
      expect(await screen.findByText('After the removal')).toBeInTheDocument();
      finishOlder(sources({ sources: [source({ title: 'Restored by the older read' })] }));

      await vi.waitFor(() => expect(read).toHaveBeenCalledTimes(2));
      await Promise.resolve();
      expect(screen.queryByText('Restored by the older read')).toBeNull();
      expect(screen.getByText('After the removal')).toBeInTheDocument();
    });

    it('advances appliedEntryRead on act so an earlier in-flight refresh does not overwrite the action state', async () => {
      arrangeOpen(sources({ sources: [source({ title: 'Initial source' })] }));
      const { emit } = arrangeEvents();
      let finishRefresh: (resource: ReturnType<typeof sources>) => void = () => {};
      const staleRefresh = new Promise<ReturnType<typeof sources>>((resolve) => {
        finishRefresh = resolve;
      });
      vi.spyOn(apiClient, 'getEntry').mockReturnValueOnce(staleRefresh);
      vi.spyOn(apiClient, 'actEntry').mockResolvedValueOnce(
        sources({ sources: [source({ title: 'Committed by action' })] }),
      );

      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByText('Initial source');

      // Start an async refresh before triggering an act (removing a source calls actEntry).
      emit('source.added');
      const removeBtn = screen.getByTestId('remove-src-1');
      await fireEvent.click(removeBtn);
      expect(await screen.findByText('Committed by action')).toBeInTheDocument();

      // Resolving the older refresh must not revert the action result.
      finishRefresh(sources({ sources: [source({ title: 'Stale refresh source' })] }));
      await Promise.resolve();
      await Promise.resolve();
      expect(screen.queryByText('Stale refresh source')).toBeNull();
      expect(screen.getByText('Committed by action')).toBeInTheDocument();
    });

    it('does not let a slower act response overwrite an entry read started after it that already applied', async () => {
      arrangeOpen(sources({ sources: [source({ title: 'Initial source' })] }));
      const { emit } = arrangeEvents();
      let finishAct: (resource: ReturnType<typeof sources>) => void = () => {};
      const slowAct = new Promise<ReturnType<typeof sources>>((resolve) => {
        finishAct = resolve;
      });
      vi.spyOn(apiClient, 'actEntry').mockReturnValueOnce(slowAct);
      vi.spyOn(apiClient, 'getEntry').mockResolvedValueOnce(
        sources({ sources: [source({ title: 'Newer refresh after source.added' })] }),
      );

      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByText('Initial source');

      // Click remove to start slow act, then an entry refresh settles first.
      const actClick = fireEvent.click(screen.getByTestId('remove-src-1'));
      emit('source.added');
      expect(await screen.findByText('Newer refresh after source.added')).toBeInTheDocument();

      // Resolving the slower act must not replace the newer refresh state.
      finishAct(sources({ sources: [source({ title: 'Stale action source' })] }));
      await actClick;
      await Promise.resolve();
      expect(screen.queryByText('Stale action source')).toBeNull();
      expect(screen.getByText('Newer refresh after source.added')).toBeInTheDocument();
    });

    it('keeps what it shows when the re-read fails', async () => {
      arrangeOpen(sources({ sources: [source({ title: 'Shown before' })] }));
      const { emit } = arrangeEvents();
      const read = vi.spyOn(apiClient, 'getEntry').mockRejectedValue(new ClientError('timeout'));
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByText('Shown before');

      emit('source.added');

      await vi.waitFor(() => expect(read).toHaveBeenCalled());
      expect(screen.getByText('Shown before')).toBeInTheDocument();
      expect(screen.queryByTestId('start-error')).toBeNull();
    });
  });

  describe("an adopted epic's decomposition", () => {
    const CUT: EpicDecomposition = {
      epic_id: 'relay-hardening',
      status: 'check',
      revision: 1,
      workstreams: [
        {
          id: 'WS-1',
          name: 'Reconnect',
          order: 1,
          staged_plans: [
            {
              plan_id: 'relay-cursor-order',
              title: 'relay-cursor-order',
              expected_surface: ['pm-relay/src/cursor'],
              dependencies: [],
              status: 'staged',
            },
          ],
        },
      ],
      findings: [],
    };

    /**
     * Opens the adopt step and adopts the epic, so the started step offers its decomposition.
     *
     * @param committed members the committed entry carries beyond its own
     */
    async function adoptEpic(committed: Record<string, unknown> = {}) {
      arrangeOpen(
        representation({
          entry: entry({
            kind: 'epic',
            state: 'start-epic.adopt',
            adoptable_epics: [{ epic_id: 'relay-hardening', title: 'Relay hardening' }],
          }),
        }),
      );
      vi.spyOn(apiClient, 'actEntry').mockResolvedValue(
        representation({
          entry: entry({
            kind: 'epic',
            state: 'start-epic.committed',
            title: 'Relay hardening',
            plan_id: 'relay-hardening',
            ...committed,
          }),
        }),
      );
      // The check before the commit answers with the draft the page read last, unless a test says
      // otherwise.
      vi.spyOn(apiClient, 'checkDecomposition').mockImplementation(
        async () =>
          (await vi.mocked(apiClient.getDecomposition).mock.results.at(-1)
            ?.value) as EpicDecomposition,
      );
      const rendered = render(StartView, { projectId: PROJECT, kind: 'epic' });
      await fireEvent.click(await screen.findByTestId('adopt-relay-hardening'));
      await screen.findByTestId('started-title');
      return rendered;
    }

    it('marks the check active at Started (D2)', async () => {
      await adoptEpic();

      const marks = screen.getByTestId('start-step-trail').querySelectorAll('.start-view__mark');
      expect(marks[2]).toHaveClass('start-view__mark--active');
      expect(marks[2]).not.toHaveClass('start-view__mark--done');
      expect(marks[3]).not.toHaveClass('start-view__mark--active');
    });

    it('shows the check done and the third step active at the decomposition (D2)', async () => {
      await adoptEpic();
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(CUT);

      await fireEvent.click(screen.getByTestId('started-decompose'));
      await screen.findByTestId('decomposition-title');

      const marks = screen.getByTestId('start-step-trail').querySelectorAll('.start-view__mark');
      expect(marks[2]).toHaveClass('start-view__mark--done');
      expect(marks[2]).not.toHaveClass('start-view__mark--active');
      expect(marks[3]).toHaveClass('start-view__mark--active');
    });

    it('reads the cut again after a failed read, and commits it once agreed', async () => {
      await adoptEpic();
      const read = vi
        .spyOn(apiClient, 'getDecomposition')
        .mockRejectedValueOnce(new ClientError('timeout'))
        .mockResolvedValue(CUT);
      const commit = vi
        .spyOn(apiClient, 'commitDecomposition')
        .mockResolvedValue(undefined as never);

      await fireEvent.click(screen.getByTestId('started-decompose'));
      expect(await screen.findByTestId('decomposition-error')).toHaveTextContent(
        'if it keeps taking this long',
      );
      // Announced (WC-131): the sentence is the alert, the act to read again stands beside it.
      expect(screen.getByRole('alert')).toHaveTextContent('if it keeps taking this long');
      expect(screen.getByRole('alert')).not.toContainElement(
        screen.getByTestId('decomposition-retry'),
      );
      expect(screen.getByTestId('start-step')).toHaveTextContent('Decomposition');

      const retryBtn = screen.getByTestId('decomposition-retry');
      expect(retryBtn).toHaveClass('btn--secondary');
      await fireEvent.click(retryBtn);
      expect(await screen.findByTestId('decomposition-title')).toHaveTextContent(
        'relay-hardening · decomposition',
      );
      expect(read).toHaveBeenLastCalledWith(PROJECT, 'relay-hardening');

      await fireEvent.click(screen.getByTestId('agree-commit'));

      expect(commit).toHaveBeenCalledWith(PROJECT, 'relay-hardening');
      expect(await screen.findByTestId('decomposition-committed')).toHaveTextContent('committed');
    });

    describe('what follows the agreed decomposition (WC-020)', () => {
      const TWO_PLANS: EpicDecomposition = {
        ...CUT,
        workstreams: [
          {
            ...CUT.workstreams[0]!,
            staged_plans: [
              ...CUT.workstreams[0]!.staged_plans,
              {
                plan_id: 'relay-reconnect-backoff',
                title: 'relay-reconnect-backoff',
                expected_surface: ['pm-relay/src/backoff'],
                dependencies: [],
                status: 'staged',
              },
              {
                plan_id: 'relay-auth-v2',
                title: 'relay-auth-v2',
                expected_surface: ['pm-api/src/auth'],
                dependencies: ['relay-cursor-order'],
                status: 'staged',
              },
            ],
          },
        ],
      };

      /**
       * Agrees to the draft of the adopted epic.
       *
       * @param epic the members of the epic's resource the page reads after the commit, or an
       *   error where that read fails
       */
      async function agree(epic: Record<string, unknown> | Error) {
        await adoptEpic();
        vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(TWO_PLANS);
        vi.spyOn(apiClient, 'commitDecomposition').mockResolvedValue({
          status: 'commit',
          ledger_revision: 4,
          launchable_plan_count: 2,
        });
        const read = vi.spyOn(apiClient, 'getEpicResource');
        if (epic instanceof Error) read.mockRejectedValue(epic);
        else read.mockResolvedValue(epic as never);
        await fireEvent.click(screen.getByTestId('started-decompose'));
        await fireEvent.click(await screen.findByTestId('agree-commit'));
        await screen.findByTestId('decomposition-committed');
        return read;
      }

      it('names the plans that can start, and that the epic starts none by itself', async () => {
        const read = await agree({ auto_start: false, scope: 2, running: 0 });

        expect(await screen.findByTestId('decomposition-then')).toHaveTextContent(
          'can start now: relay-cursor-order, relay-reconnect-backoff; it starts none by itself',
        );
        expect(read).toHaveBeenCalledWith('relay-hardening');
        // The epic is not called "the plans", and a plan that waits for another is not named.
        expect(screen.getByTestId('decomposition-then')).not.toHaveTextContent('Relay hardening');
        expect(screen.getByTestId('decomposition-then')).not.toHaveTextContent('relay-auth-v2');
      });

      it('says that an automatic epic starts its plans by itself, with the figures its resource gives, and names no plan', async () => {
        // Right after the commit nothing may run yet: the line says the figure it read, never a guess.
        await agree({ auto_start: true, scope: 2, running: 0 });

        const line = await screen.findByTestId('decomposition-then');
        expect(line).toHaveTextContent('the epic starts its plans by itself (0 of 2 at once)');
        // No answer says which plans started, so none is named.
        expect(line).not.toHaveTextContent('relay-cursor-order');
        expect(line).not.toHaveTextContent('relay-reconnect-backoff');
        expect(line).not.toHaveTextContent('started:');
      });

      it('states no running count the epic did not report', async () => {
        await agree({ auto_start: true, scope: 2 });

        expect(await screen.findByTestId('decomposition-then')).toHaveTextContent(
          'the epic starts its plans by itself, up to 2 at once',
        );
        expect(screen.getByTestId('decomposition-then')).not.toHaveTextContent('of 2');
      });

      it('says only that the cut is committed where the mode of the epic could not be read', async () => {
        await agree(new ClientError('timeout'));

        await vi.waitFor(() => expect(apiClient.getEpicResource).toHaveBeenCalled());
        await tick();
        expect(screen.getByTestId('decomposition-committed')).toHaveTextContent('committed');
        expect(screen.queryByTestId('decomposition-then')).toBeNull();
      });
    });

    it('leaves another entry as it is when the commit of the entry before is answered late', async () => {
      const rendered = await adoptEpic();
      const read = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(CUT);
      let answerCommit: () => void = () => {};
      vi.spyOn(apiClient, 'commitDecomposition').mockReturnValue(
        new Promise<void>((resolve) => {
          answerCommit = resolve;
        }) as never,
      );
      await fireEvent.click(screen.getByTestId('started-decompose'));
      await screen.findByTestId('decomposition-title');
      await fireEvent.click(screen.getByTestId('agree-commit'));
      vi.mocked(apiClient.getEntry).mockResolvedValue(
        representation({
          entry: entry({
            entry_id: 'ent-other',
            kind: 'epic',
            state: 'start-epic.committed',
            title: 'Web Pairing',
            plan_id: 'web-pairing',
          }),
        }),
      );

      await rendered.rerender({ entryId: 'ent-other', projectId: null, kind: 'epic' });
      await vi.waitFor(() =>
        expect(screen.getByTestId('started-title')).toHaveTextContent('Web Pairing'),
      );
      // The draft of the entry before does not stand on the entry that is addressed now.
      expect(screen.queryByTestId('decomposition-title')).toBeNull();
      answerCommit();
      // The act is free again once the answer was taken: the read of the other entry's draft
      // follows it.
      await vi.waitFor(() => expect(screen.getByTestId('started-decompose')).toBeEnabled());
      await fireEvent.click(screen.getByTestId('started-decompose'));
      await vi.waitFor(() =>
        expect(read).toHaveBeenLastCalledWith(expect.anything(), 'web-pairing'),
      );
      await screen.findByTestId('decomposition-title');

      expect(screen.queryByTestId('decomposition-committed')).toBeNull();
    });

    it('leaves another entry as it is when an instruction of the entry before is answered late (WC-129)', async () => {
      const rendered = await adoptEpic();
      const read = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(CUT);
      let answerInstruction: (cut: EpicDecomposition) => void = () => {};
      vi.spyOn(apiClient, 'instructDecomposition').mockReturnValue(
        new Promise<EpicDecomposition>((resolve) => {
          answerInstruction = resolve;
        }),
      );
      await fireEvent.click(screen.getByTestId('started-decompose'));
      await fireEvent.click(await screen.findByTestId('decomposition-draft-again'));
      const textbox = within(screen.getByTestId('draft-again-panel')).getByRole('textbox');
      await fireEvent.input(textbox, { target: { value: 'cut it smaller' } });
      await fireEvent.keyDown(textbox, { key: 'Enter' });
      vi.mocked(apiClient.getEntry).mockResolvedValue(
        representation({
          entry: entry({
            entry_id: 'ent-other',
            kind: 'epic',
            state: 'start-epic.committed',
            title: 'Web Pairing',
            plan_id: 'web-pairing',
          }),
        }),
      );
      await rendered.rerender({ entryId: 'ent-other', projectId: null, kind: 'epic' });
      await vi.waitFor(() =>
        expect(screen.getByTestId('started-title')).toHaveTextContent('Web Pairing'),
      );

      answerInstruction({ ...CUT, revision: 2, workstreams: [] });
      await vi.waitFor(() => expect(screen.getByTestId('started-decompose')).toBeEnabled());
      // The draft of the other entry is still on its way: nothing of the entry before stands in
      // its place.
      read.mockReturnValue(new Promise(() => {}));
      await fireEvent.click(screen.getByTestId('started-decompose'));

      expect(await screen.findByTestId('decomposition-loading')).toBeInTheDocument();
      expect(screen.queryByTestId('decomposition-title')).toBeNull();
      expect(screen.queryByTestId('decomposition-read-back')).toBeNull();
    });

    it('commits nothing where the checked draft is not the one shown, shows it and says so', async () => {
      await adoptEpic();
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(CUT);
      const changed: EpicDecomposition = {
        ...CUT,
        workstreams: CUT.workstreams.map((workstream, index) =>
          index === 0
            ? {
                ...workstream,
                staged_plans: [
                  ...workstream.staged_plans,
                  {
                    plan_id: 'relay-added-meanwhile',
                    title: 'Added meanwhile',
                    expected_surface: [],
                    dependencies: [],
                    status: 'staged',
                  },
                ],
              }
            : workstream,
        ),
      };
      const check = vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue(changed);
      const commit = vi
        .spyOn(apiClient, 'commitDecomposition')
        .mockResolvedValue(undefined as never);
      await fireEvent.click(screen.getByTestId('started-decompose'));

      await fireEvent.click(await screen.findByTestId('agree-commit'));

      expect(await screen.findByTestId('decomposition-agree-changed')).toHaveTextContent(
        'The draft changed while you agreed. Read it and agree again.',
      );
      expect(check).toHaveBeenCalledWith(PROJECT, 'relay-hardening');
      expect(commit).not.toHaveBeenCalled();
      expect(screen.queryByTestId('decomposition-committed')).toBeNull();
      // The draft that was checked is the one on screen now, to be read.
      expect(screen.getByTestId('start-view')).toHaveTextContent('Added meanwhile');

      // Agreeing again, to the draft now shown, commits it and the line goes.
      await fireEvent.click(screen.getByTestId('agree-commit'));

      expect(await screen.findByTestId('decomposition-committed')).toBeInTheDocument();
      expect(commit).toHaveBeenCalledTimes(1);
      expect(screen.queryByTestId('decomposition-agree-changed')).toBeNull();
    });

    it('commits the draft whose check changed only its status and findings', async () => {
      await adoptEpic();
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(CUT);
      vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue({
        ...CUT,
        status: 'checked',
        findings: [{ severity: 'info', rule: 'surface', affected_plans: [] } as never],
      });
      const commit = vi
        .spyOn(apiClient, 'commitDecomposition')
        .mockResolvedValue(undefined as never);
      await fireEvent.click(screen.getByTestId('started-decompose'));

      await fireEvent.click(await screen.findByTestId('agree-commit'));

      expect(await screen.findByTestId('decomposition-committed')).toBeInTheDocument();
      expect(commit).toHaveBeenCalledTimes(1);
    });

    it('keeps the review and names why a commit failed', async () => {
      await adoptEpic();
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(CUT);
      vi.spyOn(apiClient, 'commitDecomposition').mockRejectedValue(new ClientError('timeout'));

      await fireEvent.click(screen.getByTestId('started-decompose'));
      await fireEvent.click(await screen.findByTestId('agree-commit'));

      expect(await screen.findByTestId('decomposition-error')).toHaveTextContent(
        'if it keeps taking this long',
      );
      expect(screen.getByTestId('decomposition-error')).toHaveAttribute('role', 'alert');
      expect(screen.getByTestId('decomposition-title')).toBeInTheDocument();
      expect(screen.queryByTestId('decomposition-committed')).toBeNull();
    });

    describe('the chat about the draft', () => {
      const DRAFT_CHAT = '/api/v1/epics/relay-hardening/decomposition/chat';
      const proposalTurn = {
        turn_id: 'T-0002',
        kind: 'proposal',
        author: 'decompose',
        status: 'complete',
        format: 'markdown',
        untrusted: false,
        text: 'Split the reconnect workstream in two.',
        steps: [],
        refs: [],
        at: '2026-12-29T10:00:00Z',
      };

      /** The draft's chat as the runtime answers it, with an open or an applied proposal. */
      function draftChat(proposalState: 'open' | 'applied' | null) {
        return {
          id: 'C-0009',
          subject: { kind: 'epic', id: 'relay-hardening/decomposition' },
          role: { name: 'decompose', model: 'sonnet' },
          scope: 'draft',
          state: proposalState === 'open' ? 'chat.read-back' : 'chat.turn',
          context: { knows: [], as_of: '2026-12-29T10:00:00Z' },
          turns: proposalState === null ? [] : [proposalTurn],
          proposal:
            proposalState === null
              ? null
              : {
                  turn_id: 'T-0002',
                  reply_turn_id: 'T-0001',
                  kind: 'draft',
                  summary: 'Split the reconnect workstream in two.',
                  before: '1 workstream',
                  after: '2 workstreams',
                  state: proposalState,
                },
          before: null,
        };
      }

      /** Opens the draft of the adopted epic, with the chat's requests answered by `answer`. */
      async function openDraft(answer: (method: string, address: string) => unknown) {
        localStorage.clear();
        resetChatStores();
        window.history.replaceState({}, '', '/start');
        runtimeStore.set(makeRuntimeState({ currentRoute: 'start', chatOpen: false }));
        // The entry still offers its own chat: the draft's chat must win over it, not stand in for
        // a chat that is not there.
        await adoptEpic({ chat_available: true, chat_disabled_reason: null });
        vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
        const request = vi
          .spyOn(apiClient, 'request')
          .mockImplementation(
            (method, address) => Promise.resolve(answer(method, String(address))) as never,
          );
        await fireEvent.click(screen.getByTestId('started-decompose'));
        await screen.findByTestId('decomposition-title');
        return request;
      }

      it('offers no chat about a cut that was committed before it was read', async () => {
        vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue({ ...CUT, status: 'commit' });
        const request = await openDraft(() => draftChat(null));

        expect(screen.queryByTestId('decomposition-chat')).toBeNull();
        // An address that names a chat opens the entry's, never the draft's.
        setChatOpen(true);
        await vi.waitFor(() =>
          expect(
            request.mock.calls.some(([, address]) => String(address).includes('/entries/')),
          ).toBe(true),
        );
        expect(request).not.toHaveBeenCalledWith('GET', DRAFT_CHAT);
      });

      it('leaves the chat when the draft it was about is read as committed', async () => {
        let accepted = false;
        vi.spyOn(apiClient, 'getDecomposition').mockImplementation(async () =>
          accepted ? { ...CUT, status: 'commit' } : CUT,
        );
        const request = await openDraft((_method, address) => {
          accepted = accepted || address.endsWith('/proposal/accept');
          return draftChat(accepted ? 'applied' : 'open');
        });
        await fireEvent.click(screen.getByTestId('decomposition-chat'));
        const chat = await screen.findByTestId('chat');
        expect(get(runtimeStore).chatOpen).toBe(true);

        // The accepted proposal reads the draft again, which another device committed meanwhile.
        await fireEvent.click(await within(chat).findByRole('button', { name: 'Accept' }));

        await vi.waitFor(() => expect(get(runtimeStore).chatOpen).toBe(false));
        expect(window.location.search).not.toContain('chat=open');
        expect(screen.queryByTestId('decomposition-chat')).toBeNull();
        // The entry offers a chat of its own: the page does not turn to it by itself.
        expect(
          request.mock.calls.filter(([, address]) => String(address).includes('/entries/')),
        ).toEqual([]);
      });

      /**
       * Accepts the chat's proposal with the read it starts held open, then sends an instruction
       * that the runtime answers at once.
       *
       * @param answer the cut the instruction answers with
       * @returns the spy of the read and the way to answer or fail the read that is held open
       */
      async function instructWhileTheReadIsUnderWay(answer: EpicDecomposition) {
        const held: { resolve: (cut: EpicDecomposition) => void; reject: (e: Error) => void }[] =
          [];
        let accepted = false;
        const read = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(CUT);
        await openDraft((_method, address) => {
          accepted = accepted || address.endsWith('/proposal/accept');
          return draftChat(accepted ? 'applied' : 'open');
        });
        await fireEvent.click(screen.getByTestId('decomposition-chat'));
        const chat = await screen.findByTestId('chat');
        // The read the accepted proposal starts stays open until the instruction was answered.
        read.mockImplementation(
          () =>
            new Promise((resolve, reject) => {
              held.push({ resolve, reject });
            }),
        );
        await fireEvent.click(await within(chat).findByRole('button', { name: 'Accept' }));
        await vi.waitFor(() => expect(held).toHaveLength(1));
        const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(answer);
        await fireEvent.click(screen.getByTestId('decomposition-draft-again'));
        const textbox = within(screen.getByTestId('draft-again-panel')).getByRole('textbox');
        await fireEvent.input(textbox, { target: { value: 'Cut it by module.' } });
        await fireEvent.keyDown(textbox, { key: 'Enter' });
        await vi.waitFor(() => expect(instruct).toHaveBeenCalledTimes(1));
        await vi.waitFor(() =>
          expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('1 check fails'),
        );
        return { read, held };
      }

      /** The cut the accepted proposal left: one revision on, which an instruction keeps. */
      const ACCEPTED: EpicDecomposition = { ...CUT, revision: CUT.revision + 1 };
      /** The same revision as an instruction answers it, with a check that fails. */
      const INSTRUCTED: EpicDecomposition = {
        ...ACCEPTED,
        findings: [
          {
            severity: 'error',
            rule: 'empty_workstream',
            affected_plans: [],
            message: 'the workstream has no plan',
          },
        ],
      };

      it('keeps the cut of an instruction and reads again when a read of the same revision answers after it', async () => {
        // An instruction keeps the revision, so nothing but the order of the requests tells the two
        // answers apart: they were under way together, and the page reads again.
        const { read, held } = await instructWhileTheReadIsUnderWay(INSTRUCTED);

        held[0].resolve(ACCEPTED);

        await vi.waitFor(() => expect(held).toHaveLength(2));
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('1 check fails');
        // The read sent after both is the later one: what it brings is shown.
        held[1].resolve(INSTRUCTED);
        await read.mock.results.at(-1)?.value;
        await tick();
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('1 check fails');
        expect(read).toHaveBeenCalledTimes(3);
      });

      it('shows no error of a read that failed after a newer answer had brought the draft', async () => {
        const { read, held } = await instructWhileTheReadIsUnderWay(INSTRUCTED);

        held[0].reject(new ClientError('timeout'));
        await read.mock.results.at(-1)?.value.catch(() => {});
        await tick();

        // The draft that is shown is newer than the read that failed: its failure says nothing
        // about what the page shows.
        expect(screen.queryByTestId('decomposition-error')).toBeNull();
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('1 check fails');
      });

      it('shows on the draft’s chat act the replies that arrived while the chat was hidden', async () => {
        vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(CUT);
        await openDraft(() => draftChat(null));
        await fireEvent.click(screen.getByTestId('decomposition-chat'));
        await within(await screen.findByTestId('chat')).findByRole('textbox');
        await fireEvent.click(
          within(screen.getByTestId('side-column')).getByRole('button', { name: 'Hide the chat' }),
        );
        await vi.waitFor(() => expect(screen.queryByTestId('side-column')).toBeNull());
        const emit = vi.mocked(apiClient.subscribePathEvents).mock.calls.at(-1)?.[1] as (
          event: string,
          data: unknown,
        ) => void;

        emit('chat.turn.completed', {
          chat_id: 'C-0009',
          turn_id: 'T-9002',
          kind: 'message',
          status: 'complete',
          untrusted: false,
          text: 'A reply that arrived meanwhile.',
        });

        const badge = await within(screen.getByTestId('decomposition-chat')).findByTestId(
          'count-badge',
        );
        expect(badge).toHaveTextContent('1 new reply');
      });

      it('opens the chat about the draft at the address of the draft, not of the entry', async () => {
        vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(CUT);
        const request = await openDraft(() => draftChat(null));

        await fireEvent.click(screen.getByTestId('decomposition-chat'));

        const chat = await screen.findByTestId('chat');
        await vi.waitFor(() => expect(request).toHaveBeenCalledWith('GET', DRAFT_CHAT));
        expect(
          request.mock.calls.filter(([, address]) => String(address).includes('/entries/')),
        ).toEqual([]);
        expect(apiClient.subscribePathEvents).toHaveBeenCalledWith(
          '/api/v1/epics/relay-hardening/events',
          expect.anything(),
          undefined,
          expect.anything(),
          expect.anything(),
        );
        expect(chat).toHaveTextContent('the decomposition draft');
        expect(window.location.search).toContain('chat=open');
      });

      it('shows the changed draft and its checks after Accept', async () => {
        const changed: EpicDecomposition = {
          ...CUT,
          revision: CUT.revision + 1,
          workstreams: [
            ...CUT.workstreams,
            { id: 'WS-2', name: 'Reconnect (split)', order: 2, staged_plans: [] },
          ],
          findings: [
            {
              severity: 'error',
              rule: 'empty_workstream',
              affected_plans: [],
              message: 'the workstream has no plan',
            },
          ],
        };
        let accepted = false;
        const read = vi
          .spyOn(apiClient, 'getDecomposition')
          .mockImplementation(async () => (accepted ? changed : CUT));
        const request = await openDraft((_method, address) => {
          accepted = accepted || address.endsWith('/proposal/accept');
          return draftChat(accepted ? 'applied' : 'open');
        });
        await fireEvent.click(screen.getByTestId('decomposition-chat'));
        const chat = await screen.findByTestId('chat');
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('every check passes');
        const readsBefore = read.mock.calls.length;

        await fireEvent.click(await within(chat).findByRole('button', { name: 'Accept' }));

        await vi.waitFor(() =>
          expect(request).toHaveBeenCalledWith('POST', `${DRAFT_CHAT}/proposal/accept`, {
            turn_id: 'T-0002',
          }),
        );
        expect(await screen.findByTestId('workstream-WS-2')).toHaveTextContent('Reconnect (split)');
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('1 check fails');
        expect(read).toHaveBeenCalledTimes(readsBefore + 1);
        expect(read).toHaveBeenLastCalledWith(PROJECT, 'relay-hardening');
      });

      it('gives the focus back to the act that opened the chat when the chat is hidden on a wide window (WC-055)', async () => {
        vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(CUT);
        await openDraft(() => draftChat(null));
        const opener = screen.getByTestId('decomposition-chat');
        opener.focus();
        await fireEvent.click(opener);
        await within(await screen.findByTestId('chat')).findByRole('textbox');
        const hide = within(screen.getByTestId('side-column')).getByRole('button', {
          name: 'Hide the chat',
        });
        hide.focus();

        await fireEvent.click(hide);

        // The act that hid the chat left with it: the focus does not fall to the page.
        await vi.waitFor(() =>
          expect(document.activeElement).toBe(screen.getByTestId('decomposition-chat')),
        );
      });

      it('keeps the text that was not sent when the chat is hidden and opened again', async () => {
        vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(CUT);
        await openDraft(() => draftChat(null));
        await fireEvent.click(screen.getByTestId('decomposition-chat'));
        const field = await within(await screen.findByTestId('chat')).findByRole('textbox');
        await fireEvent.input(field, { target: { value: 'Which plan is too large?' } });

        await fireEvent.click(
          within(screen.getByTestId('side-column')).getByRole('button', { name: 'Hide the chat' }),
        );
        await vi.waitFor(() => expect(screen.queryByTestId('chat')).toBeNull());
        expect(window.location.search).not.toContain('chat=open');
        await fireEvent.click(screen.getByTestId('decomposition-chat'));

        expect(await within(await screen.findByTestId('chat')).findByRole('textbox')).toHaveValue(
          'Which plan is too large?',
        );
      });
    });

    it('offers no Keep act on a staged plan in English or German', async () => {
      await adoptEpic();
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(CUT);

      await fireEvent.click(screen.getByTestId('started-decompose'));
      await screen.findByTestId('plan-edit-relay-cursor-order');

      expect(screen.queryByTestId(/^plan-keep-/)).toBeNull();
      expect(screen.queryByRole('button', { name: 'Keep' })).toBeNull();

      messagesStore.set(loadMessages('de'));
      await vi.waitFor(() =>
        expect(screen.queryByRole('button', { name: 'Behalte ihn' })).toBeNull(),
      );
      expect(screen.queryByTestId(/^plan-keep-/)).toBeNull();
    });

    it('reads back the plan a null-plan rewrite removed, before Agree', async () => {
      await adoptEpic();
      const twoPlans: EpicDecomposition = {
        ...CUT,
        workstreams: [
          {
            ...CUT.workstreams[0]!,
            staged_plans: [
              ...CUT.workstreams[0]!.staged_plans,
              {
                plan_id: 'relay-auth-v2',
                title: 'relay-auth-v2',
                objective: 'a token exchange',
                expected_surface: ['pm-api/src/cursor'],
                dependencies: [],
                status: 'staged',
              },
            ],
          },
        ],
      };
      const removed: EpicDecomposition = {
        ...twoPlans,
        workstreams: [
          { ...CUT.workstreams[0]!, staged_plans: [...CUT.workstreams[0]!.staged_plans] },
        ],
      };
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(twoPlans);
      const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(removed);

      await fireEvent.click(screen.getByTestId('started-decompose'));
      await fireEvent.click(await screen.findByTestId('decomposition-draft-again'));

      const panel = screen.getByTestId('draft-again-panel');
      const textbox = within(panel).getByRole('textbox');
      await fireEvent.input(textbox, { target: { value: 'drop the token work' } });
      await fireEvent.keyDown(textbox, { key: 'Enter' });

      expect(instruct).toHaveBeenCalledWith(PROJECT, 'relay-hardening', {
        plan_id: null,
        instruction: 'drop the token work',
        action: 'rewrite',
      });

      const readBack = await screen.findByTestId('decomposition-read-back');
      expect(readBack).toHaveTextContent('relay-auth-v2: old against new');
      expect(within(readBack).getByTestId('read-back-before')).toHaveTextContent(
        'a token exchange',
      );
      expect(within(readBack).queryByTestId('read-back-after')).toBeNull();
      // The read-back stands in place of the review: Agree follows its Accept, never before it.
      expect(screen.getByTestId('read-back-accept')).toBeInTheDocument();
      expect(screen.queryByTestId('agree-commit')).toBeNull();
    });

    it('offers no Instruct again on a removal, so the removal is never reversed', async () => {
      await adoptEpic();
      const twoPlans: EpicDecomposition = {
        ...CUT,
        workstreams: [
          {
            ...CUT.workstreams[0]!,
            staged_plans: [
              ...CUT.workstreams[0]!.staged_plans,
              {
                plan_id: 'relay-auth-v2',
                title: 'relay-auth-v2',
                objective: 'a token exchange',
                expected_surface: ['pm-api/src/cursor'],
                dependencies: [],
                status: 'staged',
              },
            ],
          },
        ],
      };
      const removed: EpicDecomposition = {
        ...twoPlans,
        workstreams: [
          { ...CUT.workstreams[0]!, staged_plans: [...CUT.workstreams[0]!.staged_plans] },
        ],
      };
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(twoPlans);
      const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(removed);

      await fireEvent.click(screen.getByTestId('started-decompose'));
      await fireEvent.click(await screen.findByTestId('decomposition-draft-again'));

      const panel = screen.getByTestId('draft-again-panel');
      const textbox = within(panel).getByRole('textbox');
      await fireEvent.input(textbox, { target: { value: 'drop the token work' } });
      await fireEvent.keyDown(textbox, { key: 'Enter' });
      await screen.findByTestId('decomposition-read-back');

      // The removed plan is not in the cut any more: an "instruct again" naming it would ask the
      // decomposition to reverse the removal, so the read-back offers Accept and Discard only.
      expect(screen.queryByTestId('read-back-instruct')).toBeNull();
      expect(instruct).toHaveBeenCalledTimes(1);
    });

    it('edits a staged plan, reads the change back, offers no Drop act, and shows a wire-dropped plan as dropped', async () => {
      await adoptEpic();
      const cutWithDropped: EpicDecomposition = {
        ...CUT,
        workstreams: [
          {
            ...CUT.workstreams[0]!,
            staged_plans: [
              ...CUT.workstreams[0]!.staged_plans,
              {
                plan_id: 'relay-dropped',
                title: 'relay-archive',
                expected_surface: ['pm-relay/src/dropped'],
                dependencies: [],
                status: 'dropped',
              },
            ],
          },
        ],
      };
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cutWithDropped);
      const edited = structuredClone(cutWithDropped);
      edited.workstreams[0]!.staged_plans[0]!.objective = 'order the cursor first';
      const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValueOnce(edited);

      await fireEvent.click(screen.getByTestId('started-decompose'));
      await screen.findByTestId('plan-edit-relay-cursor-order');

      expect(screen.queryByRole('button', { name: 'Drop' })).toBeNull();
      expect(screen.queryByTestId('plan-drop-relay-cursor-order')).toBeNull();
      expect(screen.getByTestId('plan-status-relay-dropped')).toHaveTextContent('dropped');

      messagesStore.set(loadMessages('de'));
      await vi.waitFor(() =>
        expect(screen.getByTestId('plan-status-relay-dropped')).toHaveTextContent('entfernt'),
      );
      expect(screen.queryByRole('button', { name: 'Lass ihn fallen' })).toBeNull();
      messagesStore.set(loadMessages('en'));

      await fireEvent.click(await screen.findByTestId('plan-edit-relay-cursor-order'));
      const instructPanel = screen.getByTestId('decomposition-instruction');
      const textbox = within(instructPanel).getByRole('textbox', { name: 'What should change?' });
      await fireEvent.input(textbox, {
        target: { value: 'Order the cursor first.' },
      });
      await fireEvent.keyDown(textbox, { key: 'Enter' });

      expect(instruct).toHaveBeenCalledWith(PROJECT, 'relay-hardening', {
        plan_id: 'relay-cursor-order',
        instruction: 'Order the cursor first.',
        action: 'edit',
      });
      const check = vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue(edited);
      expect(await screen.findByTestId('read-back-accept')).toBeInTheDocument();
      await fireEvent.click(screen.getByTestId('read-back-accept'));
      await vi.waitFor(() => expect(check).toHaveBeenCalledWith(PROJECT, 'relay-hardening'));
      await vi.waitFor(() => expect(screen.queryByTestId('read-back-accept')).toBeNull());
    });
  });

  describe('an entry whose stream the runtime ended (WC-070)', () => {
    const NO_LIVE = 'No live connection. What you see may be out of date.';

    /**
     * Opens an entry and hands out what its streams were subscribed with.
     *
     * @returns the subscription spy, the read spy counted from here on, and the function that ends
     *   the stream subscribed last, as the client does
     */
    async function openWithStream(): Promise<{
      subscribe: ReturnType<typeof vi.spyOn>;
      read: ReturnType<typeof vi.spyOn>;
      endStream: () => void;
    }> {
      arrangeOpen();
      let endStream: () => void = () => {};
      const subscribe = vi
        .spyOn(apiClient, 'subscribeEntryEvents')
        .mockImplementation((_id, _onEvent, options) => {
          endStream = () => options?.onEnd?.();
          return () => {};
        });
      render(StartView, { entryId: 'ent-3f9a2c41' });
      await screen.findByTestId('start-sources-step');
      const read = vi.mocked(apiClient.getEntry);
      // The read that opened the page is not one counted in a case.
      read.mockClear();
      return { subscribe, read, endStream: () => endStream() };
    }

    it('reads the entry once more and says what that read answers', async () => {
      const { subscribe, read, endStream } = await openWithStream();
      read.mockRejectedValue(new Error('entry_not_found'));

      endStream();

      expect(await screen.findByTestId('start-error')).toBeInTheDocument();
      expect(read).toHaveBeenCalledOnce();
      // An entry that cannot be read has no stream to ask for.
      expect(subscribe).toHaveBeenCalledOnce();
      expect(screen.queryByText(NO_LIVE)).toBeNull();
    });

    it('asks for the stream of an entry that still stands once more, and says nothing yet', async () => {
      const { subscribe, read, endStream } = await openWithStream();

      endStream();

      await vi.waitFor(() => expect(subscribe).toHaveBeenCalledTimes(2));
      expect(read).toHaveBeenCalledOnce();
      expect(screen.getByTestId('start-sources-step')).toBeInTheDocument();
      expect(screen.queryByText(NO_LIVE)).toBeNull();
    });

    it('says that the page has no live connection when the second stream is refused too, and asks for no third', async () => {
      const { subscribe, endStream } = await openWithStream();
      endStream();
      await vi.waitFor(() => expect(subscribe).toHaveBeenCalledTimes(2));

      endStream();

      expect(await screen.findByText(NO_LIVE)).toBeInTheDocument();
      expect(subscribe).toHaveBeenCalledTimes(2);
      // The entry stays on the page under the notice.
      expect(screen.getByTestId('start-sources-step')).toBeInTheDocument();
    });

    it('asks for the stream again when the person presses Try again, and takes the notice away', async () => {
      const { subscribe, endStream } = await openWithStream();
      endStream();
      await vi.waitFor(() => expect(subscribe).toHaveBeenCalledTimes(2));
      endStream();
      const notice = (await screen.findByText(NO_LIVE)).closest('.error-state') as HTMLElement;

      await fireEvent.click(within(notice).getByRole('button', { name: 'Try again' }));

      await vi.waitFor(() => expect(subscribe).toHaveBeenCalledTimes(3));
      expect(screen.queryByText(NO_LIVE)).toBeNull();
    });

    it('says that nothing is asked again by itself once the second stream was refused', async () => {
      const { subscribe, endStream } = await openWithStream();
      endStream();
      await vi.waitFor(() => expect(subscribe).toHaveBeenCalledTimes(2));

      endStream();

      const notice = (await screen.findByText(NO_LIVE)).closest('.error-state') as HTMLElement;
      expect(notice).toHaveTextContent('The app does not ask again by itself.');
      expect(notice).not.toHaveTextContent('keeps trying');
    });

    it('reads the entry when Try again is pressed, and puts the focus on the heading of the step', async () => {
      const { subscribe, read, endStream } = await openWithStream();
      endStream();
      await vi.waitFor(() => expect(subscribe).toHaveBeenCalledTimes(2));
      endStream();
      const notice = (await screen.findByText(NO_LIVE)).closest('.error-state') as HTMLElement;
      const readsBefore = read.mock.calls.length;
      const retry = within(notice).getByRole('button', { name: 'Try again' });
      retry.focus();

      await fireEvent.click(retry);

      await vi.waitFor(() => expect(read).toHaveBeenCalledTimes(readsBefore + 1));
      await vi.waitFor(() =>
        expect(document.activeElement).toBe(screen.getByTestId('sources-title')),
      );
    });

    it('keeps what a newer act answered when the read made for the ended stream fails late', async () => {
      const { subscribe, read, endStream } = await openWithStream();
      const late = Promise.withResolvers<never>();
      read.mockReturnValue(late.promise);
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(sources());
      endStream();
      await vi.waitFor(() => expect(read).toHaveBeenCalledOnce());

      // A newer act is answered and applied while the older read is still on its way.
      const description = screen.getByTestId('description-input');
      await fireEvent.input(description, { target: { value: 'Add a Codeberg provider' } });
      await fireEvent.keyDown(description, { key: 'Enter', ctrlKey: true });
      await vi.waitFor(() => expect(act).toHaveBeenCalledOnce());
      await act.mock.results[0]?.value;
      late.reject(new Error('entry_not_found'));
      await late.promise.catch(() => undefined);
      await tick();
      await tick();

      // The failure is older than what the page shows: it takes nothing from it.
      expect(screen.queryByTestId('start-error')).toBeNull();
      expect(screen.getByTestId('start-sources-step')).toBeInTheDocument();
      // The entry stands, as the act answered: its stream is asked for the one more time.
      expect(subscribe).toHaveBeenCalledTimes(2);
    });

    it('asks for no stream of an entry whose work is started', async () => {
      const { subscribe, read, endStream } = await openWithStream();
      const started = sources({ state: 'start.committed', plan_id: 'fix-relay' });
      read.mockResolvedValue(started);

      endStream();

      await vi.waitFor(() => expect(read).toHaveBeenCalledOnce());
      await tick();
      await tick();
      expect(subscribe).toHaveBeenCalledOnce();
      expect(screen.queryByText(NO_LIVE)).toBeNull();
    });
  });

  describe('the gate sentence and the abandon act (D0)', () => {
    it("names the gate's own bound only when the gate itself timed out", async () => {
      vi.spyOn(apiClient, 'openEntry').mockRejectedValue(new ClientError('timeout'));
      vi.spyOn(apiClient, 'subscribeEntryEvents').mockReturnValue(() => {});

      render(StartView, { projectId: PROJECT, kind: 'plan' });

      const cause = await screen.findByTestId('start-gate-cause');
      expect(cause.textContent?.trim()).toBe(
        "The project's setup did not answer within 20 seconds.",
      );
      // One live region for one event: the error block announces, the sentence beside it does not.
      expect(
        screen.getByTestId('start-error').querySelectorAll('[role="status"], [role="alert"]'),
      ).toHaveLength(1);
    });

    it('keeps the gate sentence off a timeout of the resume read', async () => {
      vi.spyOn(apiClient, 'getEntry').mockRejectedValue(new ClientError('timeout'));
      vi.spyOn(apiClient, 'subscribeEntryEvents').mockReturnValue(() => {});

      render(StartView, { entryId: 'ent-3f9a2c41' });

      expect(await screen.findByTestId('start-error')).toBeInTheDocument();
      expect(screen.queryByTestId('start-gate-cause')).toBeNull();
      expect(
        screen.getByTestId('start-error').querySelectorAll('[role="status"], [role="alert"]'),
      ).toHaveLength(1);
    });

    it('aborts the gate request when the view is destroyed', async () => {
      let signal: AbortSignal | undefined;
      let asked = false;
      vi.spyOn(apiClient, 'openEntry').mockImplementation((_project, _request, passed) => {
        asked = true;
        signal = passed ?? undefined;
        return new Promise(() => {});
      });
      vi.spyOn(apiClient, 'subscribeEntryEvents').mockReturnValue(() => {});

      const rendered = render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('start-loading');
      expect(asked).toBe(true);

      rendered.unmount();

      expect(signal?.aborted).toBe(true);
    });

    it('keeps the route and names the failure when the abandon act fails', async () => {
      arrangeOpen();
      runtimeStore.set(makeRuntimeState({ currentRoute: 'start', startEntryId: 'ent-3f9a2c41' }));
      vi.spyOn(apiClient, 'actEntry').mockRejectedValue(new ClientError('timeout'));

      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await fireEvent.click(screen.getByRole('button', { name: 'More' }));
      await fireEvent.click(await screen.findByTestId('action-abandon'));
      const dialog = await screen.findByTestId('confirm-dialog');
      await fireEvent.click(within(dialog).getByRole('button', { name: 'Abandon' }));

      expect(await screen.findByTestId('start-action-error')).toHaveTextContent(
        'if it keeps taking this long',
      );
      expect(get(runtimeStore).currentRoute).toBe('start');
    });

    it('abandons the entry and goes to the projects when the act answers', async () => {
      arrangeOpen();
      runtimeStore.set(makeRuntimeState({ currentRoute: 'start', startEntryId: 'ent-3f9a2c41' }));
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(sources());

      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await fireEvent.click(screen.getByRole('button', { name: 'More' }));
      await fireEvent.click(await screen.findByTestId('action-abandon'));
      const dialog = await screen.findByTestId('confirm-dialog');
      await fireEvent.click(within(dialog).getByRole('button', { name: 'Abandon' }));

      expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'abandon', {});
      await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('projects'));
    });

    it('names the overflow trigger away from its one item', async () => {
      arrangeOpen();
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');

      const trigger = screen.getByRole('button', { name: 'More' });
      expect(trigger).not.toHaveAccessibleName('Abandon');
      await fireEvent.click(trigger);
      expect(await screen.findByTestId('action-abandon')).toHaveAccessibleName('Abandon');
    });

    it('names every recipe row act with its recipe', async () => {
      arrangeOpen(representation({ entry: entry({ state: 'start.recipe' }), recipes: RECIPES }));
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('recipe-code-review');

      expect(screen.getByRole('button', { name: 'Use code-review' })).toBeInTheDocument();
      expect(screen.getByRole('button', { name: 'Use no-modules' })).toBeInTheDocument();
    });

    it('names why Continue cannot run yet', async () => {
      arrangeOpen(sources({ can_continue: false, kind_offers: offersFor('plan') }));
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');

      const continued = screen.getByTestId('source-continue');
      expect(continued).toHaveAttribute('aria-disabled', 'true');
      const describedBy = continued.getAttribute('aria-describedby');
      expect(describedBy).toBeTruthy();
      expect(document.getElementById(describedBy!)).toHaveTextContent('waits for 1 source');
    });

    it.each(['flagged', 'unscreened'] as const)(
      'keeps Continue waiting for a %s source that is not accepted, whatever the runtime offers (WR2-013)',
      async (state) => {
        arrangeOpen(
          sources({
            // The runtime offers Continue; the source still owes the acceptance.
            can_continue: true,
            kind_offers: offersFor('plan'),
            sources: [
              source({
                source_id: 'src-pr-1',
                kind: 'pull_request',
                reference: 'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
                state,
                trust: 'untrusted',
                verdict: state,
              }),
            ],
          }),
        );
        const act = vi.spyOn(apiClient, 'actEntry');
        render(StartView, { projectId: PROJECT, kind: 'plan' });
        await screen.findByTestId('source-list');

        const continued = screen.getByTestId('source-continue');
        expect(continued).toHaveAttribute('aria-disabled', 'true');
        expect(
          document.getElementById(continued.getAttribute('aria-describedby')!),
        ).toHaveTextContent('waits for you: accept 1 source with a reason, or remove it');
        await fireEvent.click(continued);
        expect(act).not.toHaveBeenCalled();
      },
    );

    it('offers Continue once the flagged source is accepted with its reason', async () => {
      arrangeOpen(
        sources({
          can_continue: true,
          kind_offers: offersFor('plan'),
          sources: [
            source({
              source_id: 'src-pr-1',
              kind: 'pull_request',
              reference: 'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
              state: 'flagged',
              trust: 'untrusted',
              verdict: 'flagged',
              disposition: 'accept_untrusted',
              disposition_reason: 'read as data',
            }),
          ],
        }),
      );
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');

      expect(screen.getByTestId('source-continue')).not.toHaveAttribute('aria-disabled', 'true');
    });

    it('prints what Continue waits for beside Continue, once on the step (WR2-161)', async () => {
      arrangeOpen(sources({ can_continue: false, kind_offers: offersFor('plan') }));
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');

      const continued = screen.getByTestId('source-continue');
      const reason = continued.nextElementSibling as HTMLElement;
      expect(reason).toHaveClass('btn-reason');
      expect(reason).toHaveTextContent('waits for 1 source');
      expect(screen.getAllByText('waits for 1 source')).toHaveLength(1);
      expect(continued.parentElement).toHaveClass('start-view__primary');
      const css = stylesheetOf(path.resolve(__dirname, './StartView.svelte'));
      expect(ruleOf(css, '.start-view__primary')).toContain('gap: var(--space-2)');
    });
  });

  describe('the recipe and ready steps (D1)', () => {
    it('puts both ways on from the choice into the foot of the card (rest of WR2-337)', async () => {
      arrangeOpen(representation({ entry: entry({ state: 'start.choose' }), recipes: RECIPES }));
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(sources());
      render(StartView, { projectId: PROJECT, kind: 'plan' });

      const body = await screen.findByTestId('start-choose');
      const foot = screen.getByTestId('wizard-page-footer');
      expect(within(body).queryAllByRole('button')).toHaveLength(0);
      expect(body).toHaveTextContent('A plan from sources');
      expect(body).toHaveTextContent('A recipe');
      const fromSources = within(foot).getByRole('button', { name: 'Start from sources' });
      expect(fromSources).toHaveClass('btn--primary');
      expect(within(foot).getByRole('button', { name: 'Choose a recipe' })).toHaveClass(
        'btn--secondary',
      );

      await fireEvent.click(fromSources);

      expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'sources', {});
    });

    it('holds the recipe back in the foot where the project offers none, with the reason said once', async () => {
      arrangeOpen(representation({ entry: entry({ state: 'start.choose' }), recipes: [] }));
      render(StartView, { projectId: PROJECT, kind: 'plan' });

      const body = await screen.findByTestId('start-choose');
      const recipe = within(screen.getByTestId('wizard-page-footer')).getByTestId('choose-recipe');
      expect(recipe).toHaveAttribute('aria-disabled', 'true');
      expect(body).toHaveTextContent('no recipe is offered in pm-mcp-clients');
      expect(screen.getByTestId('wizard-page-footer').querySelector('.btn-reason')).toBeNull();
    });

    it('offers every recipe by one outlined act at the right edge, which names and chooses it (WR2-164)', async () => {
      arrangeOpen(representation({ entry: entry({ state: 'start.recipe' }), recipes: RECIPES }));
      const act = vi
        .spyOn(apiClient, 'actEntry')
        .mockResolvedValue(
          representation({ entry: entry({ state: 'recipe.parameters' }), recipes: RECIPES }),
        );

      render(StartView, { projectId: PROJECT, kind: 'plan' });

      const step = await screen.findByTestId('start-recipe');
      // No recipe is the main one: every act is outlined, and each stands at the end of its row.
      expect(step.querySelectorAll('.btn--primary')).toHaveLength(0);
      const primary = within(step).getByRole('button', { name: 'Use code-review' });
      expect(primary).toHaveTextContent('Use code-review');
      expect(primary).toHaveClass('btn--secondary');
      expect(primary.closest('li')?.lastElementChild).toHaveClass('start-view__recipe-act');
      const css = stylesheetOf(path.resolve(__dirname, './StartView.svelte'));
      expect(ruleOf(css, '.start-view__recipe-act')).toContain('margin-inline-start: auto');
      // Where it comes from is said in words, not as the bare wire value.
      expect(within(step).getByTestId('recipe-code-review')).toHaveTextContent('from the domain');

      await fireEvent.click(primary);

      expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'choose:code-review', {});
    });

    it('keeps Start waiting while the title is empty, and says why (WR2-169)', async () => {
      arrangeOpen(
        representation({
          entry: entry({ state: 'start.ready' }),
          ready: {
            title: '',
            plan_id: 'started-work',
            id_editable: true,
            id_from_title: true,
            parameters: [],
            landing: 'landing.pull-request',
            landing_asked: false,
          },
        }),
      );
      const act = vi.spyOn(apiClient, 'actEntry');
      render(StartView, { projectId: PROJECT, kind: 'plan' });

      const start = await screen.findByTestId('ready-start');
      expect(start).toHaveAttribute('aria-disabled', 'true');
      expect(document.getElementById(start.getAttribute('aria-describedby')!)).toHaveTextContent(
        'Give the plan a title',
      );
      // Enter in the empty field starts nothing either.
      await fireEvent.keyDown(screen.getByTestId('ready-title'), { key: 'Enter' });
      expect(act).not.toHaveBeenCalled();

      await fireEvent.input(screen.getByTestId('ready-title'), { target: { value: 'Relay' } });

      expect(screen.getByTestId('ready-start')).not.toHaveAttribute('aria-disabled', 'true');
      // The id the runtime stood in for a title is not the work's: the field shows none, and the
      // start carries the title alone, from which the runtime makes the id.
      expect(screen.getByTestId('ready-id')).toHaveValue('');
      act.mockResolvedValue(
        representation({
          entry: entry({ state: 'start.committed', title: 'Relay', plan_id: 'relay' }),
        }),
      );

      await fireEvent.click(screen.getByTestId('ready-start'));

      expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'create', { title: 'Relay' });
    });

    it('starts the recipe by the one primary act of the ready step', async () => {
      arrangeOpen(
        representation({
          entry: entry({ state: 'start.ready', recipe: RECIPES[0] }),
          ready: {
            title: 'A code review',
            plan_id: 'recipe-code-review-2026-10-19-14-05-00',
            id_editable: false,
            id_from_title: false,
            recipe: RECIPES[0],
            parameters: [{ ...RECIPES[0].parameters[0], value: 'deep' }],
            landing: 'landing.pull-request',
            landing_asked: false,
          },
        }),
      );
      const act = vi
        .spyOn(apiClient, 'actEntry')
        .mockResolvedValue(representation({ entry: entry({ state: 'start.ready' }) }));

      render(StartView, { projectId: PROJECT, kind: 'plan' });

      await screen.findByTestId('recipe-ready');
      expect(document.querySelectorAll('.btn--primary')).toHaveLength(1);
      const primary = screen.getByTestId('ready-start');
      expect(primary).toHaveClass('btn--primary');

      await fireEvent.click(primary);

      expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'create', { title: 'A code review' });
    });

    it('starts the recipe by Enter in the ready step, and never on an IME confirm', async () => {
      arrangeOpen(
        representation({
          entry: entry({ state: 'start.ready' }),
          ready: {
            title: 'Add a Codeberg provider for issues',
            plan_id: 'codeberg-provider-issues',
            id_editable: false,
            id_from_title: false,
            parameters: [],
            landing: 'landing.pull-request',
            landing_asked: false,
          },
        }),
      );
      const act = vi
        .spyOn(apiClient, 'actEntry')
        .mockResolvedValue(representation({ entry: entry({ state: 'start.ready' }) }));

      render(StartView, { projectId: PROJECT, kind: 'plan' });

      const title = await screen.findByTestId('ready-title');
      await fireEvent.keyDown(title, { key: 'Enter', isComposing: true });
      await fireEvent.keyDown(title, { key: 'Enter', keyCode: 229 });
      expect(act).not.toHaveBeenCalled();

      await fireEvent.keyDown(title, { key: 'Enter' });

      expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'create', {
        title: 'Add a Codeberg provider for issues',
      });
    });

    it('shows a parameter without options as its reason, with no field', async () => {
      const recipe = {
        key: 'free',
        name: 'free',
        description: 'A recipe the project offers',
        origin: 'project',
        takes_request: false,
        parameters: [{ name: 'target', options: [], proposed: false, available: true }],
      };
      arrangeOpen(
        representation({
          entry: entry({ state: 'recipe.parameters', recipe, sources: [] }),
        }),
      );
      vi.spyOn(apiClient, 'actEntry').mockResolvedValue(representation());

      render(StartView, { projectId: PROJECT, kind: 'plan' });

      const step = await screen.findByTestId('recipe-ready');
      expect(within(step).getByTestId('no-option-target')).toHaveTextContent(
        'target: none the recipe can work on; the recipe cannot run',
      );
      expect(within(step).queryByTestId('parameter-target')).toBeNull();
    });
  });

  describe('the setup gate', () => {
    it("opens the machine's onboarding when the machine is not onboarded", async () => {
      arrangeOpen(
        representation({
          entry: entry({ state: 'start.refused' }),
          refusal: {
            reason: 'machine_not_onboarded',
            need: 'providers',
            action_key: 'start.gate.continue_onboarding',
            action_href: '/onboarding',
          },
        }),
      );
      render(StartView, { projectId: PROJECT, kind: 'plan' });

      const refused = await screen.findByTestId('start-refused');
      expect(within(refused).getByRole('heading', { level: 2 })).toHaveTextContent(
        'This machine is not ready yet',
      );
      expect(refused).toHaveTextContent('This machine is not fully onboarded: providers.');
      await fireEvent.click(
        screen.getByRole('button', { name: "Continue the machine's onboarding" }),
      );

      expect(get(runtimeStore).currentRoute).toBe('onboarding');
    });

    it("opens the project's own onboarding when the project is not ready", async () => {
      arrangeOpen(
        representation({
          entry: entry({ state: 'start.refused' }),
          refusal: {
            reason: 'project_not_ready',
            project_id: PROJECT,
            need: 'credential sonar',
            action_key: 'start.gate.continue_project',
            action_href: '/projects/pm-mcp-clients/onboarding',
          },
        }),
      );
      render(StartView, { projectId: PROJECT, kind: 'plan' });

      const refused = await screen.findByTestId('start-refused');
      // The refusal has its own heading, not the one of the step it stands in for (WR2-343).
      expect(within(refused).getByRole('heading', { level: 2 })).toHaveTextContent(
        'This project is not ready yet',
      );
      // One name for the way, as the project's page calls it.
      await fireEvent.click(screen.getByRole('button', { name: 'Continue the setup' }));

      expect(get(runtimeStore)).toMatchObject({
        currentRoute: 'project-onboarding',
        selectedProjectId: PROJECT,
      });
    });
  });
});

describe('start-documents-by-others: the check and the mark', () => {
  /**
   * @returns the listing of the project's checkout the picker reads
   */
  function listing(): ConfinedFileList {
    return {
      project_id: PROJECT,
      root: 'checkout',
      path: '',
      entries: [{ name: 'pom.xml', path: 'pom.xml', directory: false, size: 100, readable: true }],
      truncated: false,
    };
  }

  /**
   * @param mark whether the operator ticks the check of documents written by others
   * @returns the act spy whose calls the assertions read
   */
  async function pickOneDocument(mark: boolean) {
    arrangeOpen();
    vi.spyOn(apiClient, 'listProjectFiles').mockResolvedValue(listing());
    const act = vi
      .spyOn(apiClient, 'actEntry')
      .mockResolvedValueOnce(
        sources({
          sources: [
            source({
              source_id: 'src-docs-1',
              kind: 'documents',
              reference: 'pom.xml',
              state: 'checking',
            }),
          ],
        }),
      )
      .mockResolvedValue(sources());

    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');
    await pickSource('documents');
    await screen.findByTestId('confined-file-picker');
    await fireEvent.click(screen.getByRole('checkbox', { name: 'pom.xml' }));
    if (mark) {
      await fireEvent.click(screen.getByTestId('picker-by-others'));
    }
    await fireEvent.click(screen.getByTestId('picker-add'));
    return act;
  }

  it('posts by_others with the picked documents when the check is set', async () => {
    const act = await pickOneDocument(true);

    expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'pick', {
      paths: ['pom.xml'],
      by_others: true,
    });
  });

  it('posts no mark when the check is left off', async () => {
    const act = await pickOneDocument(false);

    expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'pick', {
      paths: ['pom.xml'],
      by_others: false,
    });
  });

  it('shows written by others on a third_party line, never untrusted, and no mark on a trusted one', async () => {
    arrangeOpen(
      sources({
        sources: [
          source({
            source_id: 'src-docs-1',
            kind: 'documents',
            reference: 'meeting.md',
            state: 'copied',
            trust: 'third_party',
          }),
          source({
            source_id: 'src-docs-2',
            kind: 'documents',
            reference: 'mine.md',
            state: 'copied',
          }),
        ],
      }),
    );

    render(StartView, { projectId: PROJECT, kind: 'plan' });

    const marked = await screen.findByTestId('by-others-src-docs-1');
    expect(marked).toHaveTextContent('written by others');
    expect(screen.queryByTestId('by-others-src-docs-2')).toBeNull();
    expect(screen.queryByTestId('untrusted-src-docs-1')).toBeNull();
  });
});

describe('StartView Back follows the offered link', () => {
  const BACK_LINK = {
    id: 'back',
    rel: 'alt',
    method: 'POST',
    href: '/api/v1/entries/ent-3f9a2c41/links/back',
  };

  function withBack(repr: ReturnType<typeof representation>): ReturnType<typeof representation> {
    return { ...repr, links: [BACK_LINK] };
  }

  it('offers Back at an empty sources step and sends the back link', async () => {
    const repr = withBack(sources());
    arrangeOpen(repr);
    const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(repr);

    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');
    await fireEvent.click(screen.getByTestId('start-back'));

    expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'back', {});
  });

  it('hides Back when the sources links do not offer it', async () => {
    arrangeOpen(sources());
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');

    expect(screen.queryByTestId('start-back')).toBeNull();
  });

  it('offers Back at the recipe choice and sends back rather than sources', async () => {
    const repr = withBack(
      representation({ entry: entry({ state: 'start.recipe' }), recipes: RECIPES }),
    );
    arrangeOpen(repr);
    const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(repr);

    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('start-recipe');
    await fireEvent.click(screen.getByTestId('start-back'));

    expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'back', {});
  });

  it('offers Back at the parameters step and sends back', async () => {
    const repr = withBack(
      representation({
        entry: entry({ state: 'recipe.parameters', recipe: RECIPES[0] }),
        recipes: RECIPES,
      }),
    );
    arrangeOpen(repr);
    const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(repr);

    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('recipe-parameters');
    await fireEvent.click(screen.getByTestId('start-back'));

    expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'back', {});
  });
});

describe('the answer to a creation', () => {
  const READY = {
    title: 'Relay Hardening',
    plan_id: 'relay-hardening',
    id_editable: true,
    id_from_title: true,
    parameters: [],
    landing: 'landing.pull-request',
    landing_asked: false,
  };

  /** The ready state of each kind, as the state catalogue names it. */
  const READY_STATE = { plan: 'start.ready', epic: 'start-epic.ready' } as const;

  /**
   * @param kind the kind of work the entry starts
   * @param reason the closed reason of the refusal
   * @param detail the cause as the runtime sends it
   * @returns the ready step after a refused creation, which proposes the id that is free
   */
  function refusedAnswer(
    kind: 'plan' | 'epic',
    reason = 'plan_id_taken',
    detail: { key: string; args?: Record<string, string> } = {
      key: 'start.commit_refused.plan_id_taken',
      args: { id: 'relay-auth', free: 'relay-auth-2' },
    },
  ): ReturnType<typeof representation> {
    return representation({
      entry: entry({ kind, state: READY_STATE[kind], plan_id: 'relay-auth-2' }),
      ready: { ...READY, plan_id: 'relay-auth-2' },
      commit_refused: { reason, detail },
    });
  }

  /**
   * Opens ② Ready of an entry and answers its acts in order.
   *
   * @param kind the kind of work the entry starts
   * @param answers what the runtime answers, the last one repeated
   * @returns the spy of the acts
   */
  function arrange(
    kind: 'plan' | 'epic',
    ...answers: ReturnType<typeof representation>[]
  ): ReturnType<typeof vi.spyOn> {
    messagesStore.set(loadMessages('en'));
    arrangeOpen(representation({ entry: entry({ kind, state: READY_STATE[kind] }), ready: READY }));
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: PROJECT,
      display_name: PROJECT,
      mark: { letters: 'CL', colour: 'indigo' },
      epics: [],
    } as never);
    vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
      letters: 'RH',
      colour: 'tone:1',
    });
    const act = vi.spyOn(apiClient, 'actEntry');
    answers.forEach((answer) => act.mockResolvedValueOnce(answer));
    return act;
  }

  /** The line that says an id comes from the title, wherever the page draws it. */
  const FROM_TITLE = '← from the title';

  /** @returns the hint of the id's field, which has to be there to be read */
  function idHint(): HTMLElement {
    const described = screen.getByTestId('ready-id').getAttribute('aria-describedby');
    expect(described).toBeTruthy();
    const hint = document.getElementById(described ?? '');
    expect(hint).not.toBeNull();
    return hint as HTMLElement;
  }

  it('tells a plan whose edited id is taken as refused, on ② Ready with the free id, then starts it', async () => {
    const act = arrange(
      'plan',
      refusedAnswer('plan'),
      representation({
        entry: entry({
          state: 'start.committed',
          title: 'Relay Hardening',
          plan_id: 'relay-auth-2',
        }),
      }),
    );
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('ready-id');
    // The proposed id carries the line, in the hint of its field: what is asserted gone below.
    expect(idHint()).toHaveTextContent(FROM_TITLE);
    await fireEvent.input(screen.getByTestId('ready-id'), {
      target: { value: 'relay-auth' },
    });

    await fireEvent.click(screen.getByTestId('ready-start'));

    expect(await screen.findByTestId('start-create-refused')).toHaveTextContent(
      'Relay Hardening could not be created: the id relay-auth was taken meanwhile; relay-auth-2 is free. Nothing was created.',
    );
    expect(screen.queryByTestId('start-started')).toBeNull();
    expect(screen.getByTestId('ready-id')).toHaveValue('relay-auth-2');
    // The free id is the runtime's answer to a taken one: nothing made it from the title.
    expect(screen.queryByText(FROM_TITLE)).toBeNull();
    expect(act).toHaveBeenLastCalledWith('ent-3f9a2c41', 'create', {
      title: 'Relay Hardening',
      plan_slug: 'relay-auth',
    });

    await fireEvent.click(screen.getByTestId('ready-start'));

    expect(await screen.findByTestId('started-title')).toHaveTextContent('Relay Hardening');
    expect(screen.queryByTestId('start-create-refused')).toBeNull();
    // The refused id gave way to the runtime's free one, which the next start sends as the id.
    expect(act).toHaveBeenLastCalledWith('ent-3f9a2c41', 'create', {
      title: 'Relay Hardening',
      plan_slug: 'relay-auth-2',
    });
  });

  it('sends no id when the free id shown after a refusal is cleared before the start', async () => {
    const act = arrange(
      'plan',
      refusedAnswer('plan'),
      representation({
        entry: entry({
          state: 'start.committed',
          title: 'Relay Hardening',
          plan_id: 'relay-auth-2',
        }),
      }),
    );
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('ready-id');
    await fireEvent.input(screen.getByTestId('ready-id'), {
      target: { value: 'relay-auth' },
    });
    await fireEvent.click(screen.getByTestId('ready-start'));
    await screen.findByTestId('start-create-refused');
    expect(screen.getByTestId('ready-id')).toHaveValue('relay-auth-2');

    await fireEvent.input(screen.getByTestId('ready-id'), { target: { value: '' } });
    await fireEvent.click(screen.getByTestId('ready-start'));

    expect(await screen.findByTestId('started-title')).toHaveTextContent('Relay Hardening');
    // The screen shows no id, so the request names none and the runtime makes one from the title.
    expect(act).toHaveBeenLastCalledWith('ent-3f9a2c41', 'create', {
      title: 'Relay Hardening',
    });
  });

  it('says of the free id never that it is from the title once a later answer dropped the cause, and says it of another proposal', async () => {
    arrange('plan', refusedAnswer('plan'));
    let announce: (event: string, data: unknown) => void = () => {};
    vi.mocked(apiClient.subscribeEntryEvents).mockImplementation((_id, callback) => {
      announce = callback as typeof announce;
      return () => {};
    });
    /** The ready step as a later read answers it: without a cause, proposing `planId`. */
    const later = (planId: string): ReturnType<typeof representation> =>
      representation({
        entry: entry({ state: 'start.ready', plan_id: planId }),
        ready: { ...READY, plan_id: planId },
      });
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    const id = await screen.findByTestId('ready-id');
    await fireEvent.input(id, { target: { value: 'relay-auth' } });
    await fireEvent.click(screen.getByTestId('ready-start'));
    await screen.findByTestId('start-create-refused');

    // The runtime drops the cause with the next act and keeps proposing the free id.
    vi.mocked(apiClient.getEntry).mockResolvedValue(later('relay-auth-2'));
    announce(ENTRY_REFRESH_EVENTS[0], {});
    await vi.waitFor(() => expect(screen.queryByTestId('start-create-refused')).toBeNull());

    expect(id).toHaveValue('relay-auth-2');
    expect(screen.queryByText(FROM_TITLE)).toBeNull();

    // Another proposal is one the title gives again.
    vi.mocked(apiClient.getEntry).mockResolvedValue(later('relay-hardening'));
    announce(ENTRY_REFRESH_EVENTS[0], {});
    await vi.waitFor(() => expect(id).toHaveValue('relay-hardening'));

    expect(idHint()).toHaveTextContent(FROM_TITLE);
    // The remembered id is forgotten: proposed once more by a later read, it is no refusal's.
    vi.mocked(apiClient.getEntry).mockResolvedValue(later('relay-auth-2'));
    announce(ENTRY_REFRESH_EVENTS[0], {});
    await vi.waitFor(() => expect(id).toHaveValue('relay-auth-2'));
    expect(idHint()).toHaveTextContent(FROM_TITLE);
  });

  it('keeps the free id without the line across a step back to the sources', async () => {
    arrange('plan', refusedAnswer('plan'));
    let announce: (event: string, data: unknown) => void = () => {};
    vi.mocked(apiClient.subscribeEntryEvents).mockImplementation((_id, callback) => {
      announce = callback as typeof announce;
      return () => {};
    });
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await fireEvent.input(await screen.findByTestId('ready-id'), {
      target: { value: 'relay-auth' },
    });
    await fireEvent.click(screen.getByTestId('ready-start'));
    await screen.findByTestId('start-create-refused');

    // The step of the sources answers without a ready step, and proposes nothing.
    vi.mocked(apiClient.getEntry).mockResolvedValue(sources());
    announce(ENTRY_REFRESH_EVENTS[0], {});
    await screen.findByTestId('start-sources-step');
    // Back at ② the runtime proposes the free id again, now without the cause.
    vi.mocked(apiClient.getEntry).mockResolvedValue(
      representation({
        entry: entry({ state: 'start.ready', plan_id: 'relay-auth-2' }),
        ready: { ...READY, plan_id: 'relay-auth-2' },
      }),
    );
    announce(ENTRY_REFRESH_EVENTS[0], {});

    expect(await screen.findByTestId('ready-id')).toHaveValue('relay-auth-2');
    expect(screen.getByTestId('ready-title')).toBeInTheDocument();
    expect(screen.queryByText(FROM_TITLE)).toBeNull();
  });

  it('says of an id refused for another reason than a taken one still that it is from the title', async () => {
    // A pointer that does not fit is answered with no free id: the id shown is the title's.
    arrange(
      'epic',
      refusedAnswer('epic', 'epic_pointer_mismatch', {
        key: 'start.commit_refused.epic_pointer_mismatch',
      }),
    );
    render(StartView, { projectId: PROJECT, kind: 'epic' });
    const id = await screen.findByTestId('ready-id');
    await fireEvent.input(id, { target: { value: 'relay-auth' } });
    await fireEvent.click(screen.getByTestId('ready-start'));
    await screen.findByTestId('start-create-refused');

    expect(id).toHaveValue('relay-auth-2');
    expect(idHint()).toHaveTextContent(FROM_TITLE);
  });

  it('says of the id of another title that it is from the title, also where it reads as the free id did', async () => {
    // The second creation is refused for a reason that concerns no id, under a title the person
    // changed: its id is made from that title, though it reads as the free one did.
    arrange(
      'plan',
      refusedAnswer('plan'),
      representation({
        entry: entry({ state: 'start.ready', title: 'Relay auth 2', plan_id: 'relay-auth-2' }),
        ready: { ...READY, title: 'Relay auth 2', plan_id: 'relay-auth-2' },
        commit_refused: {
          reason: 'config_dirty',
          detail: { key: 'start.commit_refused.config_dirty' },
        },
      }),
    );
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    const id = await screen.findByTestId('ready-id');
    await fireEvent.input(id, { target: { value: 'relay-auth' } });
    await fireEvent.click(screen.getByTestId('ready-start'));
    const refused = await screen.findByTestId('start-create-refused');
    expect(refused).toHaveTextContent('relay-auth-2 is free');
    expect(screen.queryByText(FROM_TITLE)).toBeNull();

    await fireEvent.input(screen.getByTestId('ready-title'), { target: { value: 'Relay auth 2' } });
    await fireEvent.click(screen.getByTestId('ready-start'));
    await vi.waitFor(() => expect(refused).toHaveTextContent('not committed'));

    expect(id).toHaveValue('relay-auth-2');
    expect(idHint()).toHaveTextContent(FROM_TITLE);
  });

  it('starts under no id of the title before, once the title was changed after a taken id', async () => {
    const act = arrange(
      'plan',
      refusedAnswer('plan'),
      representation({
        entry: entry({
          state: 'start.committed',
          title: 'Relay, hardened',
          plan_id: 'relay-hardened',
        }),
      }),
    );
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    const id = await screen.findByTestId('ready-id');
    expect(idHint()).toHaveTextContent(FROM_TITLE);
    await fireEvent.input(id, { target: { value: 'relay-auth' } });
    await fireEvent.click(screen.getByTestId('ready-start'));
    await screen.findByTestId('start-create-refused');
    expect(id).toHaveValue('relay-auth-2');
    expect(screen.queryByText(FROM_TITLE)).toBeNull();

    await fireEvent.input(screen.getByTestId('ready-title'), {
      target: { value: 'Relay, hardened' },
    });

    // The free id belonged to the title that was refused: beside another one the field is empty
    // and the runtime makes the id from the title that is sent.
    expect(id).toHaveValue('');
    expect(idHint()).toHaveTextContent(FROM_TITLE);

    await fireEvent.click(screen.getByTestId('ready-start'));

    expect(await screen.findByTestId('started-title')).toHaveTextContent('Relay, hardened');
    expect(act).toHaveBeenLastCalledWith('ent-3f9a2c41', 'create', { title: 'Relay, hardened' });
  });

  it('sends no id with a title typed over the proposed one, and shows none that is not used', async () => {
    const act = arrange(
      'plan',
      representation({
        entry: entry({ state: 'start.committed', title: 'Relay, hardened', plan_id: 'relay-x' }),
      }),
    );
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    const id = await screen.findByTestId('ready-id');
    const hint = (): string =>
      document.getElementById(id.getAttribute('aria-describedby') ?? '')?.textContent ?? '';
    expect(id).toHaveValue('relay-hardening');
    expect(hint()).toContain('← from the title');

    await fireEvent.input(screen.getByTestId('ready-title'), {
      target: { value: 'Relay, hardened' },
    });

    // The proposed id was made from the proposed title: beside another title it is not the work's.
    expect(id).toHaveValue('');
    expect(hint()).toContain('← from the title');

    await fireEvent.click(screen.getByTestId('ready-start'));

    expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'create', { title: 'Relay, hardened' });
  });

  it('shows the proposed id again once the title is the proposed one again', async () => {
    arrange('plan');
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    const title = await screen.findByTestId('ready-title');
    await fireEvent.input(title, { target: { value: 'Relay, hardened' } });
    expect(screen.getByTestId('ready-id')).toHaveValue('');

    await fireEvent.input(title, { target: { value: 'Relay Hardening' } });

    expect(screen.getByTestId('ready-id')).toHaveValue('relay-hardening');
  });

  it('sends the id the person typed, and none once they emptied the field again', async () => {
    const act = arrange(
      'plan',
      refusedAnswer('plan', 'config_dirty', { key: 'start.commit_refused.config_dirty' }),
      representation({
        entry: entry({ state: 'start.committed', title: 'Relay Hardening', plan_id: 'relay-x' }),
      }),
    );
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    const id = await screen.findByTestId('ready-id');
    await fireEvent.input(id, { target: { value: 'my-relay' } });
    // A typed id is not one from the title.
    expect(document.getElementById(id.getAttribute('aria-describedby') ?? '')).toBeNull();

    await fireEvent.click(screen.getByTestId('ready-start'));

    await screen.findByTestId('start-create-refused');
    expect(act).toHaveBeenLastCalledWith('ent-3f9a2c41', 'create', {
      title: 'Relay Hardening',
      plan_slug: 'my-relay',
    });

    await fireEvent.input(id, { target: { value: '' } });
    // The emptied field stays empty: the proposed id does not come back under the cursor.
    expect(id).toHaveValue('');
    await fireEvent.click(screen.getByTestId('ready-start'));

    await screen.findByTestId('started-title');
    expect(act).toHaveBeenLastCalledWith('ent-3f9a2c41', 'create', { title: 'Relay Hardening' });
  });

  it('keeps an epic whose creation is refused from its decomposition and sets no mark', async () => {
    const act = arrange('epic', refusedAnswer('epic'));
    const setMark = vi.spyOn(apiClient, 'setEpicMark');
    const decomposition = vi.spyOn(apiClient, 'getDecomposition');
    render(StartView, { projectId: PROJECT, kind: 'epic' });
    await screen.findByRole('radio', { name: 'Tone 1 (proposed)' });

    await fireEvent.click(screen.getByTestId('ready-start'));

    expect(await screen.findByTestId('start-create-refused')).toHaveTextContent(
      'the id relay-auth was taken meanwhile',
    );
    // The proposed id was not typed: the runtime makes the epic's id itself, as it does a plan's.
    expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'create', {
      title: 'Relay Hardening',
      mark: { letters: 'RH', colour: 'tone:1' },
    });
    expect(screen.queryByTestId('started-decompose')).toBeNull();
    expect(setMark).not.toHaveBeenCalled();
    expect(decomposition).not.toHaveBeenCalled();
  });

  it('shows the title of another entry at ② Ready, not the one typed for the entry before (WC-129)', async () => {
    arrange('plan');
    const rendered = render(StartView, { projectId: PROJECT, kind: 'plan' });
    await fireEvent.input(await screen.findByTestId('ready-title'), {
      target: { value: 'Typed for the first entry' },
    });
    vi.mocked(apiClient.getEntry).mockResolvedValue(
      representation({
        entry: entry({ entry_id: 'ent-other', state: READY_STATE.plan }),
        ready: { ...READY, title: 'The other entry' },
      }),
    );

    await rendered.rerender({ entryId: 'ent-other', projectId: null, kind: 'plan' });

    await vi.waitFor(() =>
      expect(screen.getByTestId('ready-title')).toHaveValue('The other entry'),
    );
  });

  it('asks before a title typed at ② Ready is lost, and not for the proposal as it was read', async () => {
    arrange('plan');
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    const title = await screen.findByTestId('ready-title');
    const leavingAsks = (): boolean => {
      const leaving = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(leaving);
      return leaving.defaultPrevented;
    };
    expect(leavingAsks()).toBe(false);

    await fireEvent.input(title, { target: { value: 'Typed and not started' } });

    await vi.waitFor(() => expect(leavingAsks()).toBe(true));
  });

  it('keeps the title and the id typed when the refusal is not about the id', async () => {
    arrange(
      'plan',
      refusedAnswer('plan', 'config_dirty', { key: 'start.commit_refused.config_dirty' }),
    );
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await fireEvent.input(await screen.findByTestId('ready-title'), {
      target: { value: 'Relay, once more' },
    });
    await fireEvent.input(screen.getByTestId('ready-id'), { target: { value: 'relay-once-more' } });

    await fireEvent.click(screen.getByTestId('ready-start'));

    await screen.findByTestId('start-create-refused');
    expect(screen.getByTestId('ready-title')).toHaveValue('Relay, once more');
    expect(screen.getByTestId('ready-id')).toHaveValue('relay-once-more');
  });

  it('keeps the title typed when the id is taken', async () => {
    // The refused answer proposes the free id for the title it was sent: the typed one.
    const refused = refusedAnswer('plan');
    arrange('plan', {
      ...refused,
      start: {
        ...refused.start,
        ready: { ...READY, title: 'Relay, once more', plan_id: 'relay-auth-2' },
      },
    });
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await fireEvent.input(await screen.findByTestId('ready-title'), {
      target: { value: 'Relay, once more' },
    });

    await fireEvent.click(screen.getByTestId('ready-start'));

    await screen.findByTestId('start-create-refused');
    expect(screen.getByTestId('ready-title')).toHaveValue('Relay, once more');
    expect(screen.getByTestId('ready-id')).toHaveValue('relay-auth-2');
  });

  it('drops the answer it did not understand once the entry reads as started', async () => {
    const started = representation({
      entry: entry({ state: 'start.committed', title: 'Relay Hardening', plan_id: 'relay-auth' }),
    });
    arrange('plan', representation({ entry: entry({ state: 'start.sources', plan_id: 'x' }) }));
    let announce: (event: string, data: unknown) => void = () => {};
    vi.mocked(apiClient.subscribeEntryEvents).mockImplementation((_id, callback) => {
      announce = callback as typeof announce;
      return () => {};
    });
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await fireEvent.click(await screen.findByTestId('ready-start'));
    await screen.findByTestId('start-create-unknown');
    vi.mocked(apiClient.getEntry).mockResolvedValue(started);

    announce(ENTRY_REFRESH_EVENTS[0], {});

    expect(await screen.findByTestId('started-title')).toHaveTextContent('Relay Hardening');
    expect(screen.queryByTestId('start-create-unknown')).toBeNull();
  });

  it('never shows the answer it did not understand on another entry', async () => {
    arrange('plan', representation({ entry: entry({ state: 'start.sources', plan_id: 'x' }) }));
    const rendered = render(StartView, { projectId: PROJECT, kind: 'plan' });
    await fireEvent.click(await screen.findByTestId('ready-start'));
    await screen.findByTestId('start-create-unknown');
    vi.mocked(apiClient.getEntry).mockResolvedValue(
      representation({
        entry: entry({ entry_id: 'ent-other', state: 'start.ready' }),
        ready: READY,
      }),
    );

    await rendered.rerender({ entryId: 'ent-other', projectId: null, kind: 'plan' });

    await screen.findByTestId('ready-start');
    expect(screen.queryByTestId('start-create-unknown')).toBeNull();
  });

  it.each([
    [
      'config_dirty',
      'zq.unknown',
      "a file of the project's configuration (.marshall/config/) is changed",
    ],
    [
      'plan_id_taken',
      'start.commit_refused.plan_id_taken',
      'what the start needs has changed meanwhile',
    ],
    ['zq_unknown', 'zq.unknown', 'what the start needs has changed meanwhile'],
  ])('replaces a detail it cannot render: %s with %s', async (reason, key, sentence) => {
    arrange('plan', refusedAnswer('plan', reason, { key }));
    render(StartView, { projectId: PROJECT, kind: 'plan' });

    await fireEvent.click(await screen.findByTestId('ready-start'));

    const told = await screen.findByTestId('start-create-refused');
    expect(told).toHaveTextContent(sentence);
    expect(told).not.toHaveTextContent('zq');
    expect(told).not.toHaveTextContent('{');
  });

  it.each([
    ['plan', 'start.ready'],
    ['plan', 'start.sources'],
    ['plan', 'start-epic.committed'],
    ['epic', 'start.committed'],
  ] as const)(
    'tells a %s answered with %s as not understood, never as a start',
    async (kind, state) => {
      arrange(kind, representation({ entry: entry({ kind, state, plan_id: 'x' }), ready: READY }));
      render(StartView, { projectId: PROJECT, kind });
      if (kind === 'epic') await screen.findByRole('radio', { name: 'Tone 1 (proposed)' });

      await fireEvent.click(await screen.findByTestId('ready-start'));

      expect(await screen.findByTestId('start-create-unknown')).toHaveTextContent(
        "The runtime's answer to the start was not understood.",
      );
      expect(screen.queryByTestId('start-started')).toBeNull();
    },
  );
});

describe('the identity mark of an epic’s start', () => {
  const READY = {
    title: 'Relay Hardening',
    plan_id: 'relay-hardening',
    id_editable: false,
    id_from_title: true,
    parameters: [],
    landing: 'landing.pull-request',
    landing_asked: false,
  };

  /**
   * Opens an epic's start on ② Ready, in a project that holds a mark and has one other epic.
   *
   * @param kind the kind of work the entry starts
   * @returns the spies of the proposal read and of the two acts
   */
  function arrangeReady(kind: 'plan' | 'epic' = 'epic'): {
    proposal: ReturnType<typeof vi.spyOn>;
    act: ReturnType<typeof vi.spyOn>;
    setMark: ReturnType<typeof vi.spyOn>;
  } {
    messagesStore.set(loadMessages('en'));
    arrangeOpen(representation({ entry: entry({ kind, state: 'start.ready' }), ready: READY }));
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: PROJECT,
      display_name: PROJECT,
      mark: { letters: 'CL', colour: 'indigo' },
      epics: [
        { epic_id: 'web-pairing', title: 'Web pairing', mark: { letters: 'WP', colour: 'plum' } },
      ],
    } as never);
    return {
      proposal: vi
        .spyOn(apiClient, 'getIdentityMarkProposal')
        .mockResolvedValue({ letters: 'RH', colour: 'tone:1' }),
      act: vi.spyOn(apiClient, 'actEntry').mockResolvedValue(
        representation({
          entry: entry({
            kind,
            state: kind === 'epic' ? 'start-epic.committed' : 'start.committed',
            title: 'Relay Hardening',
            plan_id: 'relay-hardening',
          }),
        }),
      ),
      setMark: vi
        .spyOn(apiClient, 'setEpicMark')
        .mockResolvedValue({ mark: { letters: 'RH', colour: 'tone:1' } }),
    };
  }

  /**
   * @param testid the test id of the mark fields
   * @returns their Letters field
   */
  function lettersField(testid: string): HTMLInputElement {
    return within(screen.getByTestId(testid)).getByRole('textbox', {
      name: 'Letters',
    }) as HTMLInputElement;
  }

  it('shows the proposal made from the title on ② Ready, over the project’s tile', async () => {
    const { proposal } = arrangeReady();

    render(StartView, { projectId: PROJECT, kind: 'epic' });

    await vi.waitFor(() => expect(lettersField('ready-mark-field')).toHaveValue('RH'));
    expect(proposal).toHaveBeenCalledWith(PROJECT, { title: 'Relay Hardening', epicId: null });
    expect(await screen.findByRole('radio', { name: 'Tone 1 (proposed)' })).toBeChecked();
    expect(screen.getByTestId('ready-mark-field-epic-back')).toHaveTextContent(
      "The tile behind always takes the project's colour.",
    );
    // An epic's mark holds letters and a colour: its form has no Glyph tab.
    expect(screen.queryByRole('radio', { name: 'Glyph' })).toBeNull();
    const others = await screen.findByTestId('ready-mark-field-others');
    expect(within(others).getByRole('img', { name: 'WP' })).toBeInTheDocument();
  });

  it('starts the epic with the mark the step showed, with the changed colour, in the one act', async () => {
    const { act, setMark } = arrangeReady();
    render(StartView, { projectId: PROJECT, kind: 'epic' });
    await vi.waitFor(() => expect(lettersField('ready-mark-field')).toHaveValue('RH'));
    await screen.findByRole('radio', { name: 'Tone 1 (proposed)' });

    await fireEvent.click(screen.getByRole('radio', { name: 'Rust' }));
    await fireEvent.click(screen.getByTestId('ready-start'));

    // The mark travels with the start: the entry's create link takes it as `mark`.
    await vi.waitFor(() =>
      expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'create', {
        title: 'Relay Hardening',
        mark: { letters: 'RH', colour: 'rust' },
      }),
    );
    expect(await screen.findByTestId('start-started')).toBeInTheDocument();
    // No second act sets it, and the started step asks for none.
    expect(setMark).not.toHaveBeenCalled();
    expect(screen.queryByTestId('started-mark')).toBeNull();
  });

  it('waits for a proposal on its way before it starts, and sends the mark it brings', async () => {
    const { proposal, act, setMark } = arrangeReady();
    let answer: (mark: { letters: string; colour: string }) => void = () => {};
    proposal.mockImplementation(
      () =>
        new Promise((resolve) => {
          answer = resolve;
        }),
    );
    render(StartView, { projectId: PROJECT, kind: 'epic' });
    const start = await screen.findByTestId('ready-start');
    await vi.waitFor(() => expect(proposal).toHaveBeenCalledTimes(1));

    await fireEvent.click(start);
    // The press came before the proposal: the epic is not started without the mark of the step.
    expect(act).not.toHaveBeenCalled();

    answer({ letters: 'RH', colour: 'tone:1' });

    await vi.waitFor(() =>
      expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'create', {
        title: 'Relay Hardening',
        mark: { letters: 'RH', colour: 'tone:1' },
      }),
    );
    expect(setMark).not.toHaveBeenCalled();
  });

  it('starts nothing on the entry that was opened while the start waited for the proposal', async () => {
    const { proposal, act, setMark } = arrangeReady();
    // Every read stays open until the test answers it: the first is the one the start waits for.
    const answers: Array<(mark: { letters: string; colour: string }) => void> = [];
    proposal.mockImplementation(
      () =>
        new Promise((resolve) => {
          answers.push(resolve);
        }),
    );
    const rendered = render(StartView, { projectId: PROJECT, kind: 'epic' });
    const start = await screen.findByTestId('ready-start');
    await vi.waitFor(() => expect(answers).toHaveLength(1));
    await fireEvent.click(start);
    await vi.waitFor(() => expect(screen.getByTestId('ready-start')).toBeDisabled());

    // Another entry is addressed in the same view and stands on its step before the proposal
    // answers.
    vi.mocked(apiClient.getEntry).mockResolvedValue(
      representation({
        entry: entry({ entry_id: 'ent-other', kind: 'epic', state: 'start.ready' }),
        ready: READY,
      }),
    );
    await rendered.rerender({ entryId: 'ent-other', projectId: null, kind: 'epic' });
    await vi.waitFor(() => expect(apiClient.getEntry).toHaveBeenCalledWith('ent-other'));
    await screen.findByTestId('ready-start');
    for (const answer of answers) answer({ letters: 'RH', colour: 'tone:1' });
    // The start that waited runs on once its proposal answered, and frees the control in the same
    // turn in which it would send the act.
    await vi.waitFor(() => expect(screen.getByTestId('ready-start')).not.toBeDisabled());

    expect(act).not.toHaveBeenCalled();
    expect(setMark).not.toHaveBeenCalled();
  });

  it('asks before letters of the mark the person typed are lost, and not for the proposal', async () => {
    arrangeReady();
    render(StartView, { projectId: PROJECT, kind: 'epic' });
    await vi.waitFor(() => expect(lettersField('ready-mark-field')).toHaveValue('RH'));
    const leavingAsks = (): boolean => {
      const leaving = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(leaving);
      return leaving.defaultPrevented;
    };
    // The proposal the page wrote itself is no edit.
    expect(leavingAsks()).toBe(false);

    await fireEvent.input(lettersField('ready-mark-field'), { target: { value: 'RX' } });

    await vi.waitFor(() => expect(leavingAsks()).toBe(true));
  });

  it('asks before a free pair the person took by its button is lost, and not for the refusal alone', async () => {
    const { act } = arrangeReady();
    act.mockRejectedValueOnce(
      Object.assign(new Error('identity_mark_in_use'), {
        status: 409,
        body: {
          error: 'identity_mark_in_use',
          holder: 'Relay Health',
          pair: 'RH',
          free_pairs: ['RA', 'RD'],
        },
      }),
    );
    render(StartView, { projectId: PROJECT, kind: 'epic' });
    await vi.waitFor(() => expect(lettersField('ready-mark-field')).toHaveValue('RH'));
    const leavingAsks = (): boolean => {
      const leaving = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(leaving);
      return leaving.defaultPrevented;
    };
    await fireEvent.click(screen.getByTestId('ready-start'));
    const field = screen.getByTestId('ready-mark');
    const take = await within(field).findByRole('button', { name: 'Take RA' });
    // The refusal changed nothing the person wrote: the fields still hold the proposal.
    expect(leavingAsks()).toBe(false);

    await fireEvent.click(take);

    await vi.waitFor(() => expect(lettersField('ready-mark-field')).toHaveValue('RA'));
    await vi.waitFor(() => expect(leavingAsks()).toBe(true));
  });

  it('asks before a colour of the mark the person picked is lost', async () => {
    arrangeReady();
    render(StartView, { projectId: PROJECT, kind: 'epic' });
    await vi.waitFor(() => expect(lettersField('ready-mark-field')).toHaveValue('RH'));
    const leavingAsks = (): boolean => {
      const leaving = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(leaving);
      return leaving.defaultPrevented;
    };
    expect(leavingAsks()).toBe(false);
    const colours = within(screen.getByTestId('ready-mark-field')).getAllByRole('radio');
    const other = colours.find((colour) => !(colour as HTMLInputElement).checked) as HTMLElement;

    await fireEvent.click(other);

    await vi.waitFor(() => expect(leavingAsks()).toBe(true));
  });

  it('starts nothing while the letters are no pair, and names them in the field', async () => {
    const { act, setMark } = arrangeReady();
    render(StartView, { projectId: PROJECT, kind: 'epic' });
    await vi.waitFor(() => expect(lettersField('ready-mark-field')).toHaveValue('RH'));

    await fireEvent.input(lettersField('ready-mark-field'), { target: { value: 'r' } });
    await fireEvent.click(screen.getByTestId('ready-start'));

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Enter a letter, then a letter or a digit.',
    );
    expect(act).not.toHaveBeenCalled();
    expect(setMark).not.toHaveBeenCalled();
  });

  it('starts nothing when the pair is in use, names its holder on ② Ready, and starts with the pair taken then', async () => {
    const { act, setMark } = arrangeReady();
    act.mockRejectedValueOnce(
      Object.assign(new Error('identity_mark_in_use'), {
        status: 409,
        body: {
          error: 'identity_mark_in_use',
          holder: 'Relay Health',
          pair: 'RH',
          free_pairs: ['RA', 'RD'],
        },
      }),
    );
    render(StartView, { projectId: PROJECT, kind: 'epic' });
    await vi.waitFor(() => expect(lettersField('ready-mark-field')).toHaveValue('RH'));

    await fireEvent.click(screen.getByTestId('ready-start'));

    // Nothing was created: the step stands, and the field says whose pair it is.
    const field = screen.getByTestId('ready-mark');
    expect(await within(field).findByRole('alert')).toHaveTextContent(
      'Relay Health uses RH. Free pairs: RA, RD.',
    );
    expect(screen.queryByTestId('start-started')).toBeNull();
    // The field says it: the line of a failed act does not say it a second time.
    expect(screen.queryByTestId('start-action-error')).toBeNull();

    await fireEvent.click(within(field).getByRole('button', { name: 'Take RA' }));
    await fireEvent.click(screen.getByTestId('ready-start'));

    await vi.waitFor(() =>
      expect(act).toHaveBeenLastCalledWith('ent-3f9a2c41', 'create', {
        title: 'Relay Hardening',
        mark: { letters: 'RA', colour: 'tone:1' },
      }),
    );
    expect(await screen.findByTestId('start-started')).toBeInTheDocument();
    expect(setMark).not.toHaveBeenCalled();
  });

  it('shows no mark fields on the started step of an epic: the mark came with the start', async () => {
    arrangeReady();
    vi.mocked(apiClient.getEntry).mockResolvedValue(
      representation({
        entry: entry({
          kind: 'epic',
          state: 'start-epic.committed',
          title: 'Relay Hardening',
          plan_id: 'relay-hardening',
        }),
      }),
    );

    render(StartView, { entryId: 'ent-3f9a2c41' });

    expect(await screen.findByTestId('started-title')).toHaveTextContent('Relay Hardening');
    expect(screen.queryByTestId('started-mark')).toBeNull();
  });

  it('asks for no mark and sets none when a plan is started', async () => {
    const { proposal, act, setMark } = arrangeReady('plan');
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('recipe-ready');

    await fireEvent.click(screen.getByTestId('ready-start'));

    await vi.waitFor(() =>
      expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'create', { title: 'Relay Hardening' }),
    );
    expect(screen.queryByTestId('ready-mark')).toBeNull();
    expect(proposal).not.toHaveBeenCalled();
    expect(setMark).not.toHaveBeenCalled();
  });

  describe('a description that was typed and not added (WR2-033)', () => {
    /** The sentence the tests type as the description of new work. */
    const TYPED = 'Add a Codeberg provider for issues';

    /**
     * Opens the sources step and types a description without adding it.
     *
     * @param answer what the entry answers to its acts
     * @param repository the project's own repository, where the test adds an issue of it
     * @returns the act spy
     */
    async function typeDescription(answer = sources({ can_continue: true }), repository = '') {
      arrangeOpen(sources({ can_continue: true }));
      if (repository) {
        vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(explorerWith(repository));
      }
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(answer);
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await fireEvent.input(screen.getByTestId('description-input'), { target: { value: TYPED } });
      return act;
    }

    it('keeps the field and its text when another source is added beside it', async () => {
      const act = await typeDescription(
        sources({
          can_continue: true,
          sources: [source({ source_id: 'src-issue-1', kind: 'issue', reference: '#212' })],
        }),
        'plan-marshall/pm-mcp-clients',
      );
      await pickSource('issue');
      await fireEvent.input(screen.getByTestId('issue-input'), {
        target: { value: 'https://github.com/plan-marshall/pm-mcp-clients/issues/212' },
      });
      await fireEvent.click(screen.getByTestId('issue-submit'));
      await vi.waitFor(() => expect(act).toHaveBeenCalled());
      await screen.findByText('#212');

      // The list holds a source now; the description that was typed is still in its field.
      expect(screen.getByTestId('description-input')).toHaveValue(TYPED);
    });

    it('lets "Not now" close the description that holds text, and keeps Continue asking', async () => {
      await typeDescription(
        sources({
          can_continue: true,
          sources: [source({ source_id: 'src-issue-1', kind: 'issue', reference: '#212' })],
        }),
        'plan-marshall/pm-mcp-clients',
      );
      await pickSource('issue');
      await fireEvent.input(screen.getByTestId('issue-input'), {
        target: { value: 'https://github.com/plan-marshall/pm-mcp-clients/issues/212' },
      });
      await fireEvent.click(screen.getByTestId('issue-submit'));
      await screen.findByText('#212');
      const field = screen.getByTestId('description-input');

      await fireEvent.click(
        within(field.closest('form') as HTMLElement).getByRole('button', { name: 'Not now' }),
      );

      await vi.waitFor(() => expect(screen.queryByTestId('description-input')).toBeNull());
      await fireEvent.click(screen.getByTestId('source-continue'));
      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
    });

    it('asks before Continue goes on without the text, and stays with it', async () => {
      const act = await typeDescription();

      await fireEvent.click(screen.getByTestId('source-continue'));

      const question = await screen.findByTestId('unsaved-changes-dialog');
      // The question names what is left behind: the text, not a page (review R12).
      expect(question).toHaveTextContent('Continue without what you typed?');
      expect(question).toHaveTextContent(
        'What you typed is not added yet. If you continue, it is lost.',
      );
      expect(question).not.toHaveTextContent('page');
      expect(screen.getByTestId('confirm-dialog-confirm')).toHaveTextContent('Continue without it');
      expect(screen.getByTestId('confirm-dialog-cancel')).toHaveTextContent('Stay on this step');
      expect(act).not.toHaveBeenCalled();

      await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));

      await vi.waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      expect(act).not.toHaveBeenCalled();
      expect(screen.getByTestId('description-input')).toHaveValue(TYPED);
    });

    it('goes on without the text once leaving it is confirmed', async () => {
      const act = await typeDescription();
      await fireEvent.click(screen.getByTestId('source-continue'));

      await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

      await vi.waitFor(() => expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'start', {}));
    });

    it('keeps the text when the step could not go on (review R17)', async () => {
      const act = await typeDescription();
      act.mockRejectedValue(new ClientError('timeout'));
      await fireEvent.click(screen.getByTestId('source-continue'));

      await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

      await vi.waitFor(() => expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'start', {}));
      await screen.findByTestId('start-action-error');
      expect(screen.getByTestId('description-input')).toHaveValue(TYPED);
    });
  });
});

describe('nothing typed is passed over, and an act belongs to its entry (PLAN-UI3-26)', () => {
  /** The ready step of a plan, as the runtime proposes it. */
  const READY = {
    title: 'Relay Hardening',
    plan_id: 'relay-hardening',
    id_editable: true,
    id_from_title: true,
    parameters: [],
    landing: 'landing.pull-request',
    landing_asked: false,
  };

  /** @returns the entry at ② Ready */
  function atReady(): ReturnType<typeof representation> {
    return representation({
      entry: entry({ state: 'start.ready', sources: [source()] }),
      ready: READY,
    });
  }

  /** @returns whether leaving the page now is asked for first */
  function leavingAsks(): boolean {
    const leaving = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(leaving);
    return leaving.defaultPrevented;
  }

  /** @returns a promise and the two ways to settle it, for an act whose answer the test holds */
  function held<T>(): {
    promise: Promise<T>;
    answer: (value: T) => void;
    fail: (e: Error) => void;
  } {
    let answer: (value: T) => void = () => {};
    let fail: (e: Error) => void = () => {};
    const promise = new Promise<T>((resolve, reject) => {
      answer = resolve;
      fail = reject;
    });
    return { promise, answer, fail };
  }

  /** The reference forms of the sources step: the kind, its field and its panel. */
  const REFERENCE_FORMS = [
    ['issue', 'issue-input', 'issue-panel'],
    ['pull_request', 'pr-input', 'pr-panel'],
  ] as const;

  it.each(REFERENCE_FORMS)(
    'asks before Continue goes on over a reference typed in the open form of a %s, and gives it up with the answer',
    async (kind, input) => {
      arrangeOpen(sources({ can_continue: true, sources: [source()] }));
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(atReady());
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await pickSource(kind);
      await fireEvent.input(screen.getByTestId(input), { target: { value: '#212' } });

      await fireEvent.click(screen.getByTestId('source-continue'));

      expect(await screen.findByTestId('unsaved-changes-dialog')).toHaveTextContent(
        'Continue without what you typed?',
      );
      expect(act).not.toHaveBeenCalled();

      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

      await screen.findByTestId('ready-title');
      expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'start', {});
      // The person gave the reference up: ② holds nothing of ① that a start would pass over.
      expect(leavingAsks()).toBe(false);
    },
  );

  it.each(REFERENCE_FORMS)(
    'counts the reference of a %s form closed by "Not now" as its text, as a description counts',
    async (kind, input, panel) => {
      arrangeOpen(sources({ can_continue: true, sources: [source()] }));
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(atReady());
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await pickSource(kind);
      await fireEvent.input(screen.getByTestId(input), { target: { value: '#212' } });

      await fireEvent.click(
        within(screen.getByTestId(panel)).getByRole('button', { name: 'Not now' }),
      );

      await vi.waitFor(() => expect(screen.queryByTestId(panel)).toBeNull());
      expect(leavingAsks()).toBe(true);
      await fireEvent.click(screen.getByTestId('source-continue'));
      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
      expect(act).not.toHaveBeenCalled();
      // The text waits behind its kind, where "Stay on this step" finds it again.
      await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));
      await pickSource(kind);
      expect(screen.getByTestId(input)).toHaveValue('#212');
    },
  );

  it('still asks about a kept description while the error block stands in place of the step', async () => {
    arrangeOpen();
    let endStream: () => void = () => {};
    vi.spyOn(apiClient, 'subscribeEntryEvents').mockImplementation((_id, _onEvent, options) => {
      endStream = () => options?.onEnd?.();
      return () => {};
    });
    render(StartView, { entryId: 'ent-3f9a2c41' });
    await screen.findByTestId('source-list');
    await fireEvent.input(screen.getByTestId('description-input'), {
      target: { value: 'Add a Codeberg provider' },
    });
    vi.mocked(apiClient.getEntry).mockRejectedValue(new ClientError('network_offline'));

    endStream();

    await screen.findByTestId('start-error');
    expect(leavingAsks()).toBe(true);
    // The text is kept behind the block: the read that succeeds shows it again.
    vi.mocked(apiClient.getEntry).mockResolvedValue(sources());
    await fireEvent.click(screen.getByTestId('start-gate-retry'));
    expect(await screen.findByTestId('description-input')).toHaveValue('Add a Codeberg provider');
  });

  it('asks nothing after Abandon about a reason typed for accepting a source', async () => {
    const flagged = sources({
      kind_offers: offersFor('plan'),
      sources: [
        source({
          source_id: 'src-pr-1',
          kind: 'pull_request',
          reference: 'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
          state: 'flagged',
          trust: 'untrusted',
          verdict: 'flagged',
        }),
      ],
    });
    arrangeOpen(flagged);
    runtimeStore.set(makeRuntimeState({ currentRoute: 'start' }));
    vi.spyOn(apiClient, 'actEntry').mockResolvedValue(flagged);
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');
    await fireEvent.click(await screen.findByTestId('accept-src-pr-1'));
    await fireEvent.input(screen.getByTestId('accept-reason-src-pr-1'), {
      target: { value: 'read as data' },
    });
    await vi.waitFor(() => expect(leavingAsks()).toBe(true));
    await fireEvent.click(screen.getByRole('button', { name: 'More' }));
    await fireEvent.click(await screen.findByTestId('action-abandon'));

    const question = await screen.findByTestId('confirm-dialog');
    await fireEvent.click(within(question).getByRole('button', { name: 'Abandon' }));

    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('projects'));
    expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
  });

  it('asks before Start goes on over text of ① that is still not added at ②', async () => {
    arrangeOpen();
    let announce: (event: string, data: unknown) => void = () => {};
    vi.spyOn(apiClient, 'subscribeEntryEvents').mockImplementation((_id, callback) => {
      announce = callback as typeof announce;
      return () => {};
    });
    const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(
      representation({
        entry: entry({ state: 'start.committed', title: 'Relay Hardening', plan_id: 'relay-x' }),
      }),
    );
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');
    await fireEvent.input(screen.getByTestId('description-input'), {
      target: { value: 'Add a Codeberg provider' },
    });
    // The step goes on from elsewhere, another device or the entry's chat: nobody was asked here.
    vi.mocked(apiClient.getEntry).mockResolvedValue(atReady());
    announce(ENTRY_REFRESH_EVENTS[0], {});
    await screen.findByTestId('ready-title');

    expect(leavingAsks()).toBe(true);
    await fireEvent.click(screen.getByTestId('ready-start'));

    expect(await screen.findByTestId('unsaved-changes-dialog')).toHaveTextContent(
      'What you typed is not added yet. If you continue, it is lost.',
    );
    expect(act).not.toHaveBeenCalled();
    await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));
    await vi.waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
    expect(act).not.toHaveBeenCalled();

    await fireEvent.click(screen.getByTestId('ready-start'));
    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

    await screen.findByTestId('started-title');
    expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'create', { title: 'Relay Hardening' });
    // The work is started and the text was given up: leaving the started step asks nothing.
    expect(leavingAsks()).toBe(false);
  });

  it('keeps the description that documents were picked over, and asks at Continue', async () => {
    arrangeOpen(sources({ can_continue: true }));
    vi.spyOn(apiClient, 'listProjectFiles').mockResolvedValue({
      project_id: PROJECT,
      root: 'checkout',
      path: '',
      entries: [{ name: 'pom.xml', path: 'pom.xml', directory: false, size: 100, readable: true }],
      truncated: false,
    } satisfies ConfinedFileList);
    const documents = (state: 'checking' | 'copied'): ReturnType<typeof sources> =>
      sources({
        can_continue: state === 'copied',
        sources: [
          source({ source_id: 'src-docs-1', kind: 'documents', reference: 'pom.xml', state }),
        ],
      });
    const act = vi
      .spyOn(apiClient, 'actEntry')
      .mockResolvedValueOnce(documents('checking'))
      .mockResolvedValue(documents('copied'));
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');
    await fireEvent.input(screen.getByTestId('description-input'), {
      target: { value: 'Add a Codeberg provider' },
    });
    await pickSource('documents');
    await screen.findByTestId('confined-file-picker');
    await fireEvent.click(screen.getByRole('checkbox', { name: 'pom.xml' }));
    await fireEvent.click(screen.getByTestId('picker-add'));
    // The documents wait for their answer, so the question takes the description's place.
    await fireEvent.click(await screen.findByTestId('documents-add'));
    await vi.waitFor(() => expect(screen.getByTestId('source-continue')).not.toBeDisabled());

    await fireEvent.click(screen.getByTestId('source-continue'));

    expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
    expect(act).not.toHaveBeenCalledWith('ent-3f9a2c41', 'start', {});
    await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));
    await pickSource('description');
    expect(screen.getByTestId('description-input')).toHaveValue('Add a Codeberg provider');
  });

  /** The reference forms whose add first waits for the read of the project's repository. */
  const WAITING_REFERENCES = [
    ['issue', 'issue-input', 'issue-submit', '#212', 'add_issue', 'issues/212'],
    ['pull_request', 'pr-input', 'pr-submit', '#214', 'add_pull_request', 'pull/214'],
  ] as const;

  it.each(WAITING_REFERENCES)(
    'holds Continue while the reference of a %s waits for the read of the project, and sends the reference then',
    async (kind, input, submit, reference, link, path) => {
      arrangeOpen(sources({ sources: [source()], can_continue: true }));
      const explorer = held<ReturnType<typeof explorerWith>>();
      vi.spyOn(apiClient, 'getProjectExplorer').mockReturnValue(explorer.promise);
      const act = vi
        .spyOn(apiClient, 'actEntry')
        .mockResolvedValue(sources({ sources: [source()], can_continue: true }));
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      expect(screen.getByTestId('source-continue')).not.toBeDisabled();
      await pickSource(kind);
      await fireEvent.input(screen.getByTestId(input), { target: { value: reference } });

      await fireEvent.click(screen.getByTestId(submit));

      // The reference is on its way: the step does not go on over it, asked or not.
      await vi.waitFor(() =>
        expect(screen.getByTestId('source-continue')).toHaveAttribute('aria-disabled', 'true'),
      );
      await fireEvent.click(screen.getByTestId('source-continue'));
      explorer.answer(explorerWith('plan-marshall/pm-mcp-clients'));
      await vi.waitFor(() =>
        expect(act).toHaveBeenCalledWith('ent-3f9a2c41', link, {
          reference: `https://github.com/plan-marshall/pm-mcp-clients/${path}`,
        }),
      );
      expect(act.mock.calls.map(([, sent]) => sent)).toEqual([link]);
      await vi.waitFor(() => {
        const control = screen.getByTestId('source-continue');
        expect(control).not.toBeDisabled();
        expect(control).not.toHaveAttribute('aria-disabled', 'true');
      });
    },
  );

  it.each(WAITING_REFERENCES)(
    'holds Start while the reference of a %s still waits, on a step that went on from elsewhere',
    async (kind, input, submit, reference, link) => {
      arrangeOpen(sources({ sources: [source()] }));
      let announce: (event: string, data: unknown) => void = () => {};
      vi.mocked(apiClient.subscribeEntryEvents).mockImplementation((_id, callback) => {
        announce = callback as typeof announce;
        return () => {};
      });
      const explorer = held<ReturnType<typeof explorerWith>>();
      vi.spyOn(apiClient, 'getProjectExplorer').mockReturnValue(explorer.promise);
      const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(atReady());
      render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await pickSource(kind);
      await fireEvent.input(screen.getByTestId(input), { target: { value: reference } });
      await fireEvent.click(screen.getByTestId(submit));
      // The other client went on to ② Ready meanwhile.
      vi.mocked(apiClient.getEntry).mockResolvedValue(atReady());
      announce(ENTRY_REFRESH_EVENTS[0], {});

      const start = await screen.findByTestId('ready-start');

      // Nothing is started over a reference that is neither sent nor given up, and the act says why.
      expect(start).toHaveAttribute('aria-disabled', 'true');
      expect(start).toHaveAttribute('title', 'Adding the reference\u2026');
      await fireEvent.click(start);
      explorer.answer(explorerWith('plan-marshall/pm-mcp-clients'));
      await vi.waitFor(() => expect(act).toHaveBeenCalledTimes(1));
      expect(act.mock.calls[0]?.[1]).toBe(link);
      await vi.waitFor(() => {
        const control = screen.getByTestId('ready-start');
        expect(control).not.toBeDisabled();
        expect(control).not.toHaveAttribute('aria-disabled', 'true');
      });
    },
  );

  describe('an act of the entry that was shown before', () => {
    /**
     * Opens one entry, sends its description without an answer and addresses another entry.
     *
     * @returns the act of the first entry, to answer or fail
     */
    async function leaveAnActBehind(): Promise<ReturnType<typeof held<never>>> {
      arrangeOpen();
      const first = held<never>();
      vi.spyOn(apiClient, 'actEntry').mockReturnValueOnce(first.promise);
      const rendered = render(StartView, { projectId: PROJECT, kind: 'plan' });
      await screen.findByTestId('source-list');
      await fireEvent.input(screen.getByTestId('description-input'), {
        target: { value: 'Typed for the first entry' },
      });
      await fireEvent.click(screen.getByTestId('description-add'));
      vi.mocked(apiClient.getEntry).mockResolvedValue(sources({ entry_id: 'ent-other' }));
      await rendered.rerender({ entryId: 'ent-other', projectId: null, kind: 'plan' });
      await vi.waitFor(() => expect(screen.getByTestId('description-input')).toHaveValue(''));
      return first;
    }

    it('does not hold the acts of the entry shown now, nor free them when it is answered', async () => {
      const first = await leaveAnActBehind();
      const second = held<never>();
      const act = vi.mocked(apiClient.actEntry).mockReturnValueOnce(second.promise);

      await fireEvent.input(screen.getByTestId('description-input'), {
        target: { value: 'Typed for the other entry' },
      });

      // The act that is under way is the first entry's: the other entry's own act is free.
      await vi.waitFor(() => expect(screen.getByTestId('description-add')).not.toBeDisabled());
      await fireEvent.click(screen.getByTestId('description-add'));
      await vi.waitFor(() =>
        expect(act).toHaveBeenLastCalledWith('ent-other', 'add_description', {
          text: 'Typed for the other entry',
        }),
      );
      expect(screen.getByTestId('description-add')).toBeDisabled();

      first.answer(sources({ sources: [source()] }) as never);
      await actSettled(first.promise);

      // The other entry's act is still under way: the first entry's answer frees nothing here.
      expect(screen.getByTestId('description-add')).toBeDisabled();
      second.answer(sources({ entry_id: 'ent-other', sources: [source()] }) as never);
      await screen.findByTestId('source-src-1');
    });

    it('neither holds, frees nor fails the entry shown now from a start that still waited for its mark', async () => {
      messagesStore.set(loadMessages('en'));
      const epicReady = (id: string, title: string): ReturnType<typeof representation> => ({
        ...representation({
          entry: entry({ entry_id: id, kind: 'epic', state: 'start-epic.ready' }),
          ready: { ...READY, title, id_editable: false },
        }),
        links: [
          { id: 'back', rel: 'alt', method: 'POST', href: `/api/v1/entries/${id}/links/back` },
        ],
      });
      arrangeOpen(epicReady('ent-3f9a2c41', 'Relay Hardening'));
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: PROJECT,
        display_name: PROJECT,
        mark: { letters: 'CL', colour: 'indigo' },
        epics: [],
      } as never);
      // The start of the first entry waits for the proposal of its mark, which is still read.
      const firstProposal = held<{ letters: string; colour: string }>();
      const secondProposal = held<{ letters: string; colour: string }>();
      const proposal = vi
        .spyOn(apiClient, 'getIdentityMarkProposal')
        .mockReturnValueOnce(firstProposal.promise)
        .mockReturnValue(secondProposal.promise);
      const back = held<never>();
      const act = vi.spyOn(apiClient, 'actEntry').mockReturnValue(back.promise);
      const rendered = render(StartView, { projectId: PROJECT, kind: 'epic' });
      await fireEvent.click(await screen.findByTestId('ready-start'));
      await vi.waitFor(() => expect(screen.getByTestId('ready-start')).toBeDisabled());
      vi.mocked(apiClient.getEntry).mockResolvedValue(epicReady('ent-other', 'Web Pairing'));

      await rendered.rerender({ entryId: 'ent-other', projectId: null, kind: 'epic' });
      await vi.waitFor(() => expect(screen.getByTestId('ready-title')).toHaveValue('Web Pairing'));

      // The wait is the first entry's: the acts of the entry shown now are free.
      expect(screen.getByTestId('ready-start')).not.toBeDisabled();
      await fireEvent.click(screen.getByTestId('start-back'));
      await vi.waitFor(() => expect(act).toHaveBeenCalledWith('ent-other', 'back', {}));
      expect(screen.getByTestId('ready-start')).toBeDisabled();
      await vi.waitFor(() => expect(proposal).toHaveBeenCalledTimes(2));
      // The letters proposed for the entry shown now are no pair, which only a start would name.
      secondProposal.answer({ letters: 'w', colour: 'tone:1' });
      await vi.waitFor(() =>
        expect(
          within(screen.getByTestId('ready-mark-field')).getByRole('textbox', { name: 'Letters' }),
        ).not.toHaveValue(''),
      );

      // The proposal the first entry's start waited for answers, with letters that are no pair.
      firstProposal.answer({ letters: 'r', colour: 'tone:1' });
      await actSettled(firstProposal.promise);

      // The other entry's own act is still under way, and the first entry's start says nothing here.
      expect(screen.getByTestId('ready-start')).toBeDisabled();
      expect(screen.queryByText('Enter a letter, then a letter or a digit.')).toBeNull();
      expect(act).toHaveBeenCalledTimes(1);
    });

    it('does not write its failure onto the entry shown now', async () => {
      const first = await leaveAnActBehind();
      const read = vi.mocked(apiClient.getEntry);
      read.mockClear();

      first.fail(new ClientError('timeout'));
      await actSettled(first.promise);

      expect(screen.queryByTestId('start-action-error')).toBeNull();
      // Nor does it read the other entry again for a failure that was not its own.
      expect(read).not.toHaveBeenCalled();
    });
  });
});

/**
 * The draft of an epic in the wizard says what holds (PLAN-UI3-26, deliverable 2): the checks after
 * an accepted edit, the agreement beside a read, the chat's count, the error of a read and the
 * words of an instruction.
 */
describe('the draft of an epic says what holds', () => {
  const OVERLAP: EpicDecomposition['findings'][number] = {
    severity: 'error',
    rule: 'surface_overlap',
    affected_plans: ['relay-cursor-order', 'relay-auth-v2'],
    message: 'surface overlaps relay-auth-v2 (pm-api/src/cursor)',
  };

  /** A draft of two plans whose surfaces overlap unless `findings` says otherwise. */
  function draft(overrides: Partial<EpicDecomposition> = {}): EpicDecomposition {
    return {
      epic_id: 'relay-hardening',
      status: 'check',
      revision: 1,
      workstreams: [
        {
          id: 'WS-1',
          name: 'Reconnect',
          order: 1,
          staged_plans: [
            {
              plan_id: 'relay-cursor-order',
              title: 'relay-cursor-order',
              expected_surface: ['pm-api/src/cursor'],
              dependencies: [],
              status: 'staged',
            },
            {
              plan_id: 'relay-auth-v2',
              title: 'relay-auth-v2',
              objective: 'a token exchange',
              expected_surface: ['pm-api/src/cursor'],
              dependencies: [],
              status: 'staged',
            },
          ],
        },
      ],
      findings: [OVERLAP],
      ...overrides,
    };
  }

  /**
   * @param cut a draft
   * @param objective the objective its second plan reads after an edit
   * @returns the draft with that objective, at the revision it had: an instruction keeps it
   */
  function edited(cut: EpicDecomposition, objective: string): EpicDecomposition {
    return {
      ...cut,
      workstreams: cut.workstreams.map((workstream) => ({
        ...workstream,
        staged_plans: workstream.staged_plans.map((plan) =>
          plan.plan_id === 'relay-auth-v2' ? { ...plan, objective } : plan,
        ),
      })),
    };
  }

  /**
   * Adopts the epic and opens its draft.
   *
   * @param first the draft the first read brings
   * @param committed members the committed entry carries beyond its own
   * @returns the spy of the read
   */
  async function openDraft(first: EpicDecomposition, committed: Record<string, unknown> = {}) {
    arrangeOpen(
      representation({
        entry: entry({
          kind: 'epic',
          state: 'start-epic.adopt',
          adoptable_epics: [{ epic_id: 'relay-hardening', title: 'Relay hardening' }],
        }),
      }),
    );
    vi.spyOn(apiClient, 'actEntry').mockResolvedValue(
      representation({
        entry: entry({
          kind: 'epic',
          state: 'start-epic.committed',
          title: 'Relay hardening',
          plan_id: 'relay-hardening',
          ...committed,
        }),
      }),
    );
    const read = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(first);
    const rendered = render(StartView, { projectId: PROJECT, kind: 'epic' });
    await fireEvent.click(await screen.findByTestId('adopt-relay-hardening'));
    await fireEvent.click(await screen.findByTestId('started-decompose'));
    await screen.findByTestId('decomposition-title');
    return Object.assign(read, { rerender: rendered.rerender });
  }

  /** Types an instruction about the second plan and sends it. */
  async function instructThePlan(words = 'the exchange belongs into pm-relay'): Promise<void> {
    await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));
    const field = within(screen.getByTestId('decomposition-instruction')).getByRole('textbox');
    await fireEvent.input(field, { target: { value: words } });
    await fireEvent.keyDown(field, { key: 'Enter' });
  }

  /** A request whose answer the test brings when it chooses. */
  function held<T>(): {
    request: () => Promise<T>;
    sent: () => boolean;
    answer: (value: T) => void;
    fail: (error: Error) => void;
  } {
    let answer: ((value: T) => void) | undefined;
    let fail: ((error: Error) => void) | undefined;
    return {
      request: () =>
        new Promise<T>((resolve, reject) => {
          answer = resolve;
          fail = reject;
        }),
      sent: () => answer !== undefined,
      answer: (value) => answer?.(value),
      fail: (error) => fail?.(error),
    };
  }

  describe('Accept of a read-back goes on to the checks', () => {
    it('makes Agree possible without another act once an edit resolved the overlap', async () => {
      await openDraft(draft());
      expect(screen.getByTestId('agree-commit')).toHaveAttribute('aria-disabled', 'true');
      // The answer of the instruction carries the findings of the draft before it: only a check
      // says what holds of the edited draft.
      vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(
        edited(draft({ status: 'read_back' }), 'the exchange belongs into pm-relay'),
      );
      const check = vi
        .spyOn(apiClient, 'checkDecomposition')
        .mockResolvedValue(
          edited(draft({ status: 'review', findings: [] }), 'the exchange belongs into pm-relay'),
        );
      await instructThePlan();

      await fireEvent.click(await screen.findByTestId('read-back-accept'));

      await vi.waitFor(() =>
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('every check passes'),
      );
      expect(check).toHaveBeenCalledWith(PROJECT, 'relay-hardening');
      expect(screen.getByTestId('agree-commit')).not.toHaveAttribute('aria-disabled', 'true');
      expect(screen.queryByTestId('plan-conflict-relay-auth-v2')).toBeNull();
    });

    it('says before Agree that an edit caused an overlap', async () => {
      const passing = draft({ findings: [] });
      await openDraft(passing);
      expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('every check passes');
      vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(
        edited({ ...passing, status: 'read_back' }, 'the exchange stays in pm-api'),
      );
      vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue(
        edited(draft({ status: 'review' }), 'the exchange stays in pm-api'),
      );
      await instructThePlan('the exchange stays in pm-api');

      await fireEvent.click(await screen.findByTestId('read-back-accept'));

      await vi.waitFor(() =>
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('1 check fails'),
      );
      expect(screen.getByTestId('plan-conflict-relay-auth-v2')).toHaveTextContent(
        'surface overlaps relay-cursor-order',
      );
      expect(screen.getByTestId('agree-commit')).toHaveAttribute('aria-disabled', 'true');
    });

    it('keeps the read-back open when the check fails, so Accept can be pressed again', async () => {
      await openDraft(draft());
      vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(
        edited(draft({ status: 'read_back' }), 'the exchange belongs into pm-relay'),
      );
      const check = vi
        .spyOn(apiClient, 'checkDecomposition')
        .mockRejectedValueOnce(new ClientError('timeout'))
        .mockResolvedValue(edited(draft({ status: 'review', findings: [] }), 'the exchange belongs into pm-relay'));
      await instructThePlan();

      await fireEvent.click(await screen.findByTestId('read-back-accept'));

      expect(await screen.findByTestId('decomposition-error')).toHaveTextContent(
        'if it keeps taking this long',
      );
      // The check failed: the read-back stands, and Accept is offered again.
      expect(screen.getByTestId('decomposition-read-back')).toBeInTheDocument();
      await vi.waitFor(() => expect(screen.getByTestId('read-back-accept')).not.toBeDisabled());

      await fireEvent.click(screen.getByTestId('read-back-accept'));

      await vi.waitFor(() => expect(check).toHaveBeenCalledTimes(2));
      await vi.waitFor(() =>
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('every check passes'),
      );
      expect(screen.queryByTestId('decomposition-read-back')).toBeNull();
      expect(screen.getByTestId('agree-commit')).not.toHaveAttribute('aria-disabled', 'true');
    });
  });

  describe('Agree while a read is under way', () => {
    /**
     * Agrees to an edited, passing draft while a read of it is under way: the read answers first
     * and is shown, so nothing orders the check, which was sent before that answer, against it.
     *
     * @param readBrings what the read answers, from the draft that was agreed to
     * @returns the spy of the commit
     */
    async function agreeWhileAReadAnswers(
      readBrings: (agreedTo: EpicDecomposition) => EpicDecomposition,
    ) {
      const read = await openDraft(draft({ findings: [] }));
      const agreedTo = edited(draft({ findings: [] }), 'the exchange belongs into pm-relay');
      vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(agreedTo);
      await instructThePlan();
      await screen.findByTestId('read-back-accept');
      // Close reads the draft again; that read is still under way when the person agrees.
      const reading = held<EpicDecomposition>();
      read.mockImplementationOnce(reading.request);
      await fireEvent.click(screen.getByTestId('read-back-discard'));
      await vi.waitFor(() => expect(reading.sent()).toBe(true));
      const checking = held<EpicDecomposition>();
      vi.spyOn(apiClient, 'checkDecomposition').mockImplementation(checking.request);
      const commit = vi
        .spyOn(apiClient, 'commitDecomposition')
        .mockResolvedValue(undefined as never);

      await fireEvent.click(screen.getByTestId('agree-commit'));
      await vi.waitFor(() => expect(checking.sent()).toBe(true));
      const shown = readBrings(agreedTo);
      reading.answer(shown);
      await vi.waitFor(() =>
        expect(screen.getByTestId('plan-details-relay-auth-v2')).toHaveTextContent(
          shown.workstreams[0]!.staged_plans[1]!.objective ?? '',
        ),
      );
      read.mockResolvedValue(shown);
      const readsBefore = read.mock.calls.length;
      checking.answer(agreedTo);
      // The page keeps what it shows and reads again, whatever it commits.
      await vi.waitFor(() => expect(read).toHaveBeenCalledTimes(readsBefore + 1));
      return commit;
    }

    it('commits the draft where the read brought the plans that were agreed to', async () => {
      const commit = await agreeWhileAReadAnswers((agreedTo) => ({ ...agreedTo }));

      expect(await screen.findByTestId('decomposition-committed')).toBeInTheDocument();
      expect(commit).toHaveBeenCalledTimes(1);
      expect(screen.queryByTestId('decomposition-agree-changed')).toBeNull();
    });

    it('commits nothing and says so where the read brought other plans', async () => {
      const commit = await agreeWhileAReadAnswers((agreedTo) => edited(agreedTo, 'two exchanges'));

      expect(await screen.findByTestId('decomposition-agree-changed')).toHaveTextContent(
        'The draft changed while you agreed. Read it and agree again.',
      );
      expect(commit).not.toHaveBeenCalled();
      expect(screen.queryByTestId('decomposition-committed')).toBeNull();
    });
  });

  it('counts on the draft’s chat act no reply of the entry’s chat', async () => {
    localStorage.clear();
    resetChatStores();
    window.history.replaceState({}, '', '/start');
    runtimeStore.set(makeRuntimeState({ currentRoute: 'start', chatOpen: false }));
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const request = vi.spyOn(apiClient, 'request').mockResolvedValue({
      id: 'C-0001',
      subject: { kind: 'entry', id: 'ent-3f9a2c41' },
      role: { name: 'refine', model: 'sonnet' },
      scope: 'entry',
      state: 'chat.turn',
      context: { knows: [], as_of: '2026-12-29T10:00:00Z' },
      turns: [],
      proposal: null,
      before: null,
    } as never);
    arrangeOpen(
      representation({
        entry: entry({
          kind: 'epic',
          state: 'start-epic.sources',
          chat_available: true,
          chat_disabled_reason: null,
        }),
      }),
    );
    vi.spyOn(apiClient, 'actEntry').mockResolvedValue(
      representation({
        entry: entry({
          kind: 'epic',
          state: 'start-epic.committed',
          title: 'Relay hardening',
          plan_id: 'relay-hardening',
          chat_available: true,
          chat_disabled_reason: null,
        }),
      }),
    );
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(draft({ findings: [] }));
    render(StartView, { projectId: PROJECT, kind: 'epic' });
    await screen.findByTestId('source-chat');
    // The entry's chat is opened and hidden again, and a reply arrives while it is hidden.
    setChatOpen(true);
    await vi.waitFor(() =>
      expect(request.mock.calls.some(([, address]) => String(address).includes('/entries/'))).toBe(
        true,
      ),
    );
    await screen.findByTestId('chat');
    setChatOpen(false);
    await vi.waitFor(() => expect(screen.queryByTestId('chat')).toBeNull());
    const emit = vi.mocked(apiClient.subscribePathEvents).mock.calls.at(-1)?.[1] as (
      event: string,
      data: unknown,
    ) => void;
    emit('chat.turn.completed', {
      chat_id: 'C-0001',
      turn_id: 'T-9002',
      kind: 'message',
      status: 'complete',
      untrusted: false,
      text: 'A reply of the entry’s chat.',
    });
    // The entry's chat did count it: the reply is one the page holds when the draft is shown.
    await vi.waitFor(() =>
      expect(
        within(screen.getByTestId('source-chat')).getByTestId('count-badge'),
      ).toHaveTextContent('1'),
    );
    // The epic is started from this step, which shows its draft.
    await fireEvent.input(screen.getByTestId('description-input'), {
      target: { value: 'Harden the relay' },
    });
    await fireEvent.click(screen.getByTestId('description-add'));

    await fireEvent.click(await screen.findByTestId('started-decompose'));
    await screen.findByTestId('decomposition-title');
    await actSettled();

    // The draft's chat was never opened: no reply of it can have arrived.
    expect(
      within(screen.getByTestId('decomposition-chat')).queryByTestId('count-badge'),
    ).toBeNull();
  });

  it('takes the error of a read away once an act that answered after it brought the draft', async () => {
    const read = await openDraft(draft());
    const instruct = vi
      .spyOn(apiClient, 'instructDecomposition')
      .mockResolvedValueOnce(edited(draft(), 'the exchange belongs into pm-relay'));
    await instructThePlan();
    await screen.findByTestId('read-back-accept');
    const reading = held<EpicDecomposition>();
    read.mockImplementationOnce(reading.request);
    await fireEvent.click(screen.getByTestId('read-back-discard'));
    await vi.waitFor(() => expect(reading.sent()).toBe(true));
    // A new draft is asked for while the read is under way; the read fails before it is answered.
    const drafting = held<EpicDecomposition>();
    instruct.mockImplementationOnce(drafting.request);
    await fireEvent.click(screen.getByTestId('decomposition-draft-again'));
    const field = within(screen.getByTestId('draft-again-panel')).getByRole('textbox');
    await fireEvent.input(field, { target: { value: 'cut it by module' } });
    await fireEvent.keyDown(field, { key: 'Enter' });
    await vi.waitFor(() => expect(drafting.sent()).toBe(true));
    reading.fail(new ClientError('timeout'));
    expect(await screen.findByTestId('decomposition-error')).toHaveTextContent(
      'if it keeps taking this long',
    );

    drafting.answer(edited(draft({ revision: 2, findings: [] }), 'one exchange per module'));

    // The draft the act brought is newer than the read that failed.
    await screen.findByTestId('decomposition-read-back');
    expect(screen.queryByTestId('decomposition-error')).toBeNull();
  });

  describe('an act of the entry before that is answered late', () => {
    /**
     * Leaves the entry whose act is under way for another one, and agrees to that one's draft with
     * the check held open: the acts of the other entry are held for its own act.
     *
     * @param read the read of the first entry's draft, with the way to address another entry
     * @returns the check of the other entry, still under way
     */
    async function agreeOnAnotherEntry(read: Awaited<ReturnType<typeof openDraft>>) {
      vi.mocked(apiClient.getEntry).mockResolvedValue(
        representation({
          entry: entry({
            entry_id: 'ent-other',
            kind: 'epic',
            state: 'start-epic.committed',
            title: 'Web Pairing',
            plan_id: 'web-pairing',
          }),
        }),
      );
      read.mockResolvedValue(draft({ epic_id: 'web-pairing', findings: [] }));
      await read.rerender({ entryId: 'ent-other', projectId: null, kind: 'epic' });
      await vi.waitFor(() =>
        expect(screen.getByTestId('started-title')).toHaveTextContent('Web Pairing'),
      );
      await fireEvent.click(screen.getByTestId('started-decompose'));
      await vi.waitFor(() =>
        expect(screen.getByTestId('decomposition-title')).toHaveTextContent('web-pairing'),
      );
      const checking = held<EpicDecomposition>();
      vi.spyOn(apiClient, 'checkDecomposition').mockImplementation(checking.request);
      await fireEvent.click(screen.getByTestId('agree-commit'));
      await vi.waitFor(() => expect(checking.sent()).toBe(true));
      expect(screen.getByTestId('decomposition-add')).toBeDisabled();
      return checking;
    }

    it.each([
      {
        name: 'an instruction that is taken',
        answer: (act: ReturnType<typeof held<EpicDecomposition>>) =>
          act.answer(edited(draft(), 'the exchange belongs into pm-relay')),
      },
      {
        name: 'an instruction that is refused',
        answer: (act: ReturnType<typeof held<EpicDecomposition>>) =>
          act.fail(new ClientError('timeout')),
      },
    ])(
      'neither frees the acts of the entry shown now nor says its failure there: $name',
      async ({ answer }) => {
        const read = await openDraft(draft());
        const instructing = held<EpicDecomposition>();
        const instruct = vi
          .spyOn(apiClient, 'instructDecomposition')
          .mockImplementation(instructing.request);
        await instructThePlan();
        await vi.waitFor(() => expect(instructing.sent()).toBe(true));
        await agreeOnAnotherEntry(read);

        answer(instructing);
        await actSettled(instruct.mock.results.at(-1)?.value);

        // The check of the entry shown now is still under way: its acts stay held.
        expect(screen.getByTestId('decomposition-add')).toBeDisabled();
        expect(screen.queryByTestId('decomposition-error')).toBeNull();
        expect(screen.queryByTestId('decomposition-read-back')).toBeNull();
      },
    );

    it('does not free the acts of the entry shown now when the agreement of the entry before is answered', async () => {
      const read = await openDraft(draft({ findings: [] }));
      const first = held<EpicDecomposition>();
      const check = vi.spyOn(apiClient, 'checkDecomposition').mockImplementation(first.request);
      await fireEvent.click(screen.getByTestId('agree-commit'));
      await vi.waitFor(() => expect(first.sent()).toBe(true));
      await agreeOnAnotherEntry(read);

      first.answer(draft({ findings: [] }));
      await actSettled(check.mock.results[0]?.value);

      expect(screen.getByTestId('decomposition-add')).toBeDisabled();
      expect(screen.queryByTestId('decomposition-committed')).toBeNull();
    });

    it('does not free the acts of the entry shown now when the check of an accepted read-back of the entry before is answered', async () => {
      const read = await openDraft(draft());
      vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(
        edited(draft(), 'the exchange belongs into pm-relay'),
      );
      await instructThePlan();
      const first = held<EpicDecomposition>();
      const check = vi.spyOn(apiClient, 'checkDecomposition').mockImplementation(first.request);
      await fireEvent.click(await screen.findByTestId('read-back-accept'));
      await vi.waitFor(() => expect(first.sent()).toBe(true));
      await agreeOnAnotherEntry(read);

      first.fail(new ClientError('timeout'));
      await actSettled(check.mock.results[0]?.value);

      expect(screen.getByTestId('decomposition-add')).toBeDisabled();
      expect(screen.queryByTestId('decomposition-error')).toBeNull();
    });
  });

  it('keeps the form and the words of an instruction the runtime refused', async () => {
    await openDraft(draft());
    vi.spyOn(apiClient, 'instructDecomposition').mockRejectedValue(new ClientError('timeout'));

    await instructThePlan('the exchange belongs into pm-relay');

    expect(await screen.findByTestId('decomposition-error')).toHaveTextContent(
      'if it keeps taking this long',
    );
    expect(
      within(screen.getByTestId('decomposition-instruction')).getByRole('textbox'),
    ).toHaveValue('the exchange belongs into pm-relay');
  });

  it('Instruct again opens the words form with the words sent last and sends nothing by itself', async () => {
    await openDraft(draft());
    const instruct = vi
      .spyOn(apiClient, 'instructDecomposition')
      .mockResolvedValue(edited(draft({ status: 'read_back' }), 'the exchange belongs into pm-relay'));
    await instructThePlan('the exchange belongs into pm-relay');
    await screen.findByTestId('decomposition-read-back');

    await fireEvent.click(screen.getByTestId('read-back-instruct'));

    const field = within(await screen.findByTestId('decomposition-instruction')).getByRole(
      'textbox',
    );
    expect(field).toHaveValue('the exchange belongs into pm-relay');
    expect(instruct).toHaveBeenCalledTimes(1);
  });

  it('shows a read-back and checks when an instruction changes only a workstream', async () => {
    const base = draft({ findings: [] });
    await openDraft(base);
    const renamed = {
      ...base,
      status: 'read_back',
      workstreams: base.workstreams.map((stream) => ({ ...stream, name: 'Reconnect anew' })),
    };
    const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(renamed);
    const check = vi
      .spyOn(apiClient, 'checkDecomposition')
      .mockResolvedValue({ ...renamed, status: 'review' });

    await fireEvent.click(screen.getByTestId('decomposition-draft-again'));
    const field = within(await screen.findByTestId('draft-again-panel')).getByRole('textbox');
    await fireEvent.input(field, { target: { value: 'rename the workstream' } });
    await fireEvent.keyDown(field, { key: 'Enter' });

    expect(await screen.findByTestId('decomposition-read-back')).toHaveTextContent(
      'The draft: old against new',
    );
    expect(instruct).toHaveBeenCalledWith(PROJECT, 'relay-hardening', {
      plan_id: null,
      instruction: 'rename the workstream',
      action: 'rewrite',
    });
    await fireEvent.click(screen.getByTestId('read-back-accept'));
    await vi.waitFor(() => expect(check).toHaveBeenCalledWith(PROJECT, 'relay-hardening'));
    expect(screen.getByTestId('agree-commit')).not.toHaveAttribute('aria-disabled', 'true');
  });

  it('shows the workstream move of a Draft again read-back and reopens its words', async () => {
    const base = draft({ findings: [] });
    const [reconnect] = base.workstreams;
    const moved: EpicDecomposition = {
      ...base,
      status: 'read_back',
      workstreams: [
        { ...reconnect!, staged_plans: [reconnect!.staged_plans[0]!] },
        { id: 'WS-2', name: 'Auth', order: 2, staged_plans: [reconnect!.staged_plans[1]!] },
      ],
    };
    await openDraft(base);
    const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(moved);

    await fireEvent.click(screen.getByTestId('decomposition-draft-again'));
    const field = within(await screen.findByTestId('draft-again-panel')).getByRole('textbox');
    await fireEvent.input(field, { target: { value: 'move the auth plan' } });
    await fireEvent.keyDown(field, { key: 'Enter' });

    const readBack = await screen.findByTestId('decomposition-read-back');
    expect(readBack).toHaveTextContent('Reconnect → Auth');
    expect(instruct).toHaveBeenCalledWith(PROJECT, 'relay-hardening', {
      plan_id: null,
      instruction: 'move the auth plan',
      action: 'rewrite',
    });
    await fireEvent.click(screen.getByTestId('read-back-instruct'));
    const again = within(await screen.findByTestId('draft-again-panel')).getByRole('textbox');
    expect(again).toHaveValue('move the auth plan');
    expect(instruct).toHaveBeenCalledTimes(1);
  });
});

describe('what was typed in the start stays or is asked about (PLAN-UI3-31)', () => {
  const READY = {
    title: 'Relay Hardening',
    plan_id: 'relay-hardening',
    id_editable: true,
    id_from_title: true,
    parameters: [],
    landing: 'landing.pull-request',
    landing_asked: false,
  };
  const EPIC_READY = { ...READY, id_editable: true };

  /** @returns whether leaving the page now is asked for first */
  function leavingAsks(): boolean {
    const leaving = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(leaving);
    return leaving.defaultPrevented;
  }

  /** @returns a promise and the two ways to settle it */
  function held<T>(): {
    promise: Promise<T>;
    answer: (value: T) => void;
    fail: (error: Error) => void;
  } {
    let answer: (value: T) => void = () => {};
    let fail: (error: Error) => void = () => {};
    const promise = new Promise<T>((resolve, reject) => {
      answer = resolve;
      fail = reject;
    });
    return { promise, answer, fail };
  }

  /** @returns a ready representation of an entry */
  function readyEntry(entryId = 'ent-3f9a2c41', kind: 'plan' | 'epic' = 'plan') {
    return {
      ...representation({
        entry: entry({ entry_id: entryId, kind, state: 'start.ready', sources: [source()] }),
        ready: kind === 'epic' ? EPIC_READY : READY,
      }),
      links: [{ id: 'back', rel: 'alt', method: 'POST', href: '/back' }],
    };
  }

  it('holds a reference act to its entry, says why, and lets the next entry start', async () => {
    arrangeOpen(sources({ can_continue: true, sources: [source()] }));
    const remote = held<Awaited<ReturnType<typeof apiClient.getProjectExplorer>>>();
    vi.spyOn(apiClient, 'getProjectExplorer').mockReturnValue(remote.promise);
    const act = vi.spyOn(apiClient, 'actEntry').mockResolvedValue(
      representation({
        entry: entry({ entry_id: 'ent-other', state: 'start.committed', title: 'Other', plan_id: 'other' }),
      }),
    );
    const rendered = render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');
    await pickSource('issue');
    await fireEvent.input(screen.getByTestId('issue-input'), { target: { value: '#212' } });
    await fireEvent.click(screen.getByTestId('issue-submit'));

    await vi.waitFor(() =>
      expect(screen.getByTestId('issue-submit')).toHaveAttribute('aria-disabled', 'true'),
    );
    expect(screen.getByTestId('source-continue')).toHaveAttribute('aria-disabled', 'true');
    // Both acts say why they wait.
    expect(screen.getAllByText('Adding the reference\u2026').length).toBeGreaterThan(1);

    vi.mocked(apiClient.getEntry).mockResolvedValue(readyEntry('ent-other'));
    await rendered.rerender({ entryId: 'ent-other', projectId: null, kind: 'plan' });
    await vi.waitFor(() => expect(screen.getByTestId('ready-title')).toHaveValue('Relay Hardening'));
    expect(screen.getByTestId('ready-start')).not.toBeDisabled();

    await fireEvent.click(screen.getByTestId('ready-start'));
    await vi.waitFor(() =>
      expect(act).toHaveBeenCalledWith('ent-other', 'create', { title: 'Relay Hardening' }),
    );
  });

  it('keeps the title, the id and the mark when Back is pressed at ② and shows them after Continue', async () => {
    messagesStore.set(loadMessages('en'));
    const epicReady = (state: string) => ({
      ...representation({
        entry: entry({
          kind: 'epic',
          state: state === 'ready' ? 'start-epic.ready' : 'start-epic.sources',
          sources: [source()],
          can_continue: state !== 'ready',
        }),
        ...(state === 'ready' ? { ready: EPIC_READY } : {}),
      }),
      links: [{ id: 'back', rel: 'alt', method: 'POST', href: '/back' }],
    });
    arrangeOpen(epicReady('ready'));
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: PROJECT,
      display_name: PROJECT,
      mark: { letters: 'CL', colour: 'indigo' },
      epics: [],
    } as never);
    vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
      letters: 'RH',
      colour: 'tone:1',
    });
    const act = vi
      .spyOn(apiClient, 'actEntry')
      .mockResolvedValueOnce(epicReady('sources'))
      .mockResolvedValueOnce(epicReady('ready'));
    render(StartView, { projectId: PROJECT, kind: 'epic' });
    await screen.findByTestId('ready-title');
    await fireEvent.input(screen.getByTestId('ready-title'), { target: { value: 'My Epic' } });
    await fireEvent.input(screen.getByTestId('ready-id'), { target: { value: 'my-epic' } });
    await screen.findByRole('radio', { name: /Tone 2/ });
    await fireEvent.click(screen.getByRole('radio', { name: /Tone 2/ }));

    await fireEvent.click(screen.getByTestId('start-back'));
    await screen.findByTestId('start-sources-step');
    await fireEvent.click(screen.getByTestId('source-continue'));

    await vi.waitFor(() => expect(screen.getByTestId('ready-title')).toHaveValue('My Epic'));
    expect(screen.getByTestId('ready-id')).toHaveValue('my-epic');
    expect(await screen.findByRole('radio', { name: /Tone 2/ })).toBeChecked();
    expect(act).toHaveBeenCalledWith('ent-3f9a2c41', 'back', {});
  });

  describe('what was typed at ② after Back (PLAN-UI3-40)', () => {
    /**
     * @param at the step the entry stands on
     * @param title the title the runtime proposes at ②
     * @returns the epic's entry at that step
     */
    function epicAt(at: 'sources' | 'ready', title = EPIC_READY.title) {
      return {
        ...representation({
          entry: entry({
            kind: 'epic',
            state: `start-epic.${at}`,
            sources: [source()],
            can_continue: at === 'sources',
          }),
          ...(at === 'ready' ? { ready: { ...EPIC_READY, title } } : {}),
        }),
        links: [{ id: 'back', rel: 'alt', method: 'POST', href: '/back' }],
      };
    }

    /** What is typed into each of the fields of ②. */
    const TYPED = [
      [
        'a title',
        () => fireEvent.input(screen.getByTestId('ready-title'), { target: { value: 'My Epic' } }),
      ],
      [
        'an id',
        () => fireEvent.input(screen.getByTestId('ready-id'), { target: { value: 'my-epic' } }),
      ],
      ['a mark', async () => fireEvent.click(await screen.findByRole('radio', { name: /Tone 2/ }))],
    ] as const;

    /** Opens the epic at ②, whose Back leads to ① and whose Continue proposes another title. */
    async function openReady(): Promise<void> {
      messagesStore.set(loadMessages('en'));
      arrangeOpen(epicAt('ready'));
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'RH',
        colour: 'tone:1',
      });
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: PROJECT,
        display_name: PROJECT,
        mark: { letters: 'CL', colour: 'indigo' },
        epics: [],
      } as never);
      vi.spyOn(apiClient, 'actEntry')
        .mockResolvedValueOnce(epicAt('sources'))
        .mockResolvedValueOnce(epicAt('ready', 'Proposed Anew'));
      render(StartView, { projectId: PROJECT, kind: 'epic' });
      await screen.findByTestId('ready-title');
    }

    it.each(TYPED)('asks before %s typed at ② is lost from ①, and Continue asks nothing', async (_what, type) => {
      await openReady();
      await type();

      await fireEvent.click(screen.getByTestId('start-back'));
      await screen.findByTestId('start-sources-step');

      await vi.waitFor(() => expect(leavingAsks()).toBe(true));
      // Going on loses nothing of it: the step opens without a question.
      await fireEvent.click(screen.getByTestId('source-continue'));
      await screen.findByTestId('ready-title');
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
    });

    it('asks nothing at ① about a ② where nothing was typed', async () => {
      await openReady();

      await fireEvent.click(screen.getByTestId('start-back'));
      await screen.findByTestId('start-sources-step');

      expect(leavingAsks()).toBe(false);
    });

    it.each(TYPED.slice(1))('takes the title proposed from changed sources where only %s was typed', async (_what, type) => {
      await openReady();
      await type();

      await fireEvent.click(screen.getByTestId('start-back'));
      await fireEvent.click(await screen.findByTestId('source-continue'));

      await vi.waitFor(() =>
        expect(screen.getByTestId('ready-title')).toHaveValue('Proposed Anew'),
      );
    });
  });

  it('keeps text typed into a reference while Continue is under way', async () => {
    arrangeOpen(sources({ can_continue: true, sources: [source()] }));
    const started = held<ReturnType<typeof readyEntry>>();
    const back = representation({
      entry: entry({ state: 'start.sources', sources: [source()], can_continue: true }),
    });
    vi.spyOn(apiClient, 'actEntry').mockReturnValueOnce(started.promise).mockResolvedValueOnce(back);
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');
    await pickSource('issue');
    await fireEvent.input(screen.getByTestId('issue-input'), { target: { value: '#212' } });
    await fireEvent.click(screen.getByTestId('source-continue'));
    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));
    await vi.waitFor(() => expect(apiClient.actEntry).toHaveBeenCalled());
    await fireEvent.input(screen.getByTestId('issue-input'), { target: { value: '#213' } });

    started.answer(readyEntry());
    await screen.findByTestId('ready-title');
    // What was typed while the step went on is newer than the question and was not given up.
    expect(leavingAsks()).toBe(true);
    await fireEvent.click(screen.getByTestId('start-back'));
    await screen.findByTestId('source-list');
    await pickSource('issue');
    expect(screen.getByTestId('issue-input')).toHaveValue('#213');
  });

  it('does not ask again on a refused Start after Continue without it was confirmed', async () => {
    arrangeOpen();
    let announce: (event: string, data: unknown) => void = () => {};
    vi.mocked(apiClient.subscribeEntryEvents).mockImplementation((_id, callback) => {
      announce = callback as typeof announce;
      return () => {};
    });
    const act = vi.spyOn(apiClient, 'actEntry').mockRejectedValue(new ClientError('timeout'));
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');
    await fireEvent.input(screen.getByTestId('description-input'), {
      target: { value: 'Add a Codeberg provider' },
    });
    vi.mocked(apiClient.getEntry).mockResolvedValue(readyEntry());
    announce(ENTRY_REFRESH_EVENTS[0], {});
    await screen.findByTestId('ready-title');

    await fireEvent.click(screen.getByTestId('ready-start'));
    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));
    expect(await screen.findByTestId('start-action-error')).toBeInTheDocument();
    expect(act).toHaveBeenCalledTimes(1);

    await fireEvent.click(screen.getByTestId('ready-start'));
    await vi.waitFor(() => expect(act).toHaveBeenCalledTimes(2));
    expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
  });

  it('keeps the reason of an accept while a failed read puts the error block in place of the step', async () => {
    let endStream: () => void = () => {};
    arrangeOpen(
      sources({
        kind_offers: offersFor('plan'),
        sources: [
          source({
            source_id: 'src-pr-1',
            kind: 'pull_request',
            reference: 'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
            state: 'flagged',
            trust: 'untrusted',
            verdict: 'flagged',
          }),
        ],
      }),
    );
    vi.mocked(apiClient.subscribeEntryEvents).mockImplementation((_id, _callback, options) => {
      endStream = () => options?.onEnd?.();
      return () => {};
    });
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');
    await fireEvent.click(await screen.findByTestId('accept-src-pr-1'));
    await fireEvent.input(screen.getByTestId('accept-reason-src-pr-1'), {
      target: { value: 'read as data' },
    });
    vi.mocked(apiClient.getEntry).mockRejectedValue(new ClientError('network_offline'));
    endStream();
    await screen.findByTestId('start-error');
    expect(leavingAsks()).toBe(true);

    vi.mocked(apiClient.getEntry).mockResolvedValue(
      sources({
        kind_offers: offersFor('plan'),
        sources: [
          source({
            source_id: 'src-pr-1',
            kind: 'pull_request',
            reference: 'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
            state: 'flagged',
            trust: 'untrusted',
            verdict: 'flagged',
          }),
        ],
      }),
    );
    await fireEvent.click(screen.getByTestId('start-gate-retry'));

    expect(await screen.findByTestId('accept-reason-src-pr-1')).toHaveValue('read as data');
    expect(leavingAsks()).toBe(true);
  });

  it('keeps busy over a Try again while an act is still unanswered', async () => {
    let endStream: () => void = () => {};
    arrangeOpen();
    vi.mocked(apiClient.subscribeEntryEvents).mockImplementation((_id, _callback, options) => {
      endStream = () => options?.onEnd?.();
      return () => {};
    });
    const pending = held<ReturnType<typeof sources>>();
    vi.spyOn(apiClient, 'actEntry').mockReturnValue(pending.promise);
    render(StartView, { projectId: PROJECT, kind: 'plan' });
    await screen.findByTestId('source-list');
    await fireEvent.input(screen.getByTestId('description-input'), {
      target: { value: 'Add a Codeberg provider' },
    });
    await fireEvent.click(screen.getByTestId('description-add'));
    await vi.waitFor(() => expect(apiClient.actEntry).toHaveBeenCalled());
    vi.mocked(apiClient.getEntry).mockRejectedValue(new ClientError('network_offline'));
    endStream();
    await screen.findByTestId('start-error');

    vi.mocked(apiClient.getEntry).mockResolvedValue(sources());
    await fireEvent.click(screen.getByTestId('start-gate-retry'));
    await screen.findByTestId('source-list');
    // The act of this entry is still unanswered: Try again frees none of its acts.
    expect(screen.getByTestId('description-add')).toBeDisabled();

    pending.answer(sources());
    await actSettled(pending.promise);
    expect(screen.getByTestId('description-add')).not.toBeDisabled();
  });
});
