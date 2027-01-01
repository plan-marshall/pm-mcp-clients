import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/svelte';
import IdentityMarkChoice from './IdentityMarkChoice.svelte';
import IdentityMarkEditor from './IdentityMarkEditor.svelte';
import { tick } from 'svelte';
import { apiClient } from '../api/client';
import { runtimeStore } from '../stores/runtime';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { actSettled } from '../test/settled';

/**
 * The identity mark of a form with what the runtime knows about it, and the act that sets the mark
 * of a project or an epic that exists (project-onboarding.adoc and starting-work.adoc, the identity
 * mark).
 */

/**
 * @param failure the members of the refusal's body
 * @returns the failure the client throws for it
 */
function refused(failure: Record<string, unknown>): Error {
  return Object.assign(new Error(String(failure['error'])), { status: 409, body: failure });
}

/** @returns the Letters field */
function lettersField(testid: string): HTMLInputElement {
  return within(screen.getByTestId(testid)).getByRole('textbox', {
    name: 'Letters',
  }) as HTMLInputElement;
}

describe('the identity mark of a form', () => {
  beforeEach(() => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      being_added: [],
      all_projects: [
        {
          project_id: 'pm-mcp-clients',
          is_released: false,
          mark: { letters: 'CL', colour: 'indigo' },
        },
        { project_id: 'pm-mcp-core', is_released: false, mark: { letters: 'CR', colour: 'ocean' } },
        { project_id: 'plan-marshall', is_released: false },
        { project_id: 'legacy', is_released: true, mark: { letters: 'LG', colour: 'slate' } },
      ],
    } as never);
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      mark: { letters: 'CL', colour: 'indigo' },
      epics: [
        {
          epic_id: 'relay-hardening',
          title: 'Relay Hardening',
          mark: { letters: 'RH', colour: 'tone:1' },
        },
        {
          epic_id: 'ui-improvements-2',
          title: 'UI improvements 2',
          mark: { letters: 'U2', colour: 'tone:2' },
        },
        { epic_id: 'terminal-chat', title: 'Terminal chat' },
      ],
    } as never);
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  describe('the choice', () => {
    it('opens a new project on the proposal and reports it as the mark to send', async () => {
      const proposal = vi
        .spyOn(apiClient, 'getIdentityMarkProposal')
        .mockResolvedValue({ letters: 'PD', colour: 'lagoon' });
      const onchange = vi.fn();

      render(IdentityMarkChoice, { subject: 'project', projectId: 'pm-docs', onchange });

      await waitFor(() => expect(lettersField('mark-field')).toHaveValue('PD'));
      expect(proposal).toHaveBeenCalledWith('pm-docs', undefined);
      expect(screen.getByRole('radio', { name: 'Lagoon (proposed)' })).toBeChecked();
      expect(onchange).toHaveBeenLastCalledWith({ letters: 'PD', colour: 'lagoon' });
    });

    it('stands beside the marks of the other active projects, never a released one or its own', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'indigo',
      });

      render(IdentityMarkChoice, { subject: 'project', projectId: 'pm-mcp-clients' });

      const others = await screen.findByTestId('mark-field-others');
      expect(
        within(others)
          .getAllByRole('img')
          .map((mark) => mark.getAttribute('aria-label')),
      ).toEqual(['CR']);
    });

    it('follows a new proposal until a field is changed, and keeps the change after that', async () => {
      const proposal = vi
        .spyOn(apiClient, 'getIdentityMarkProposal')
        .mockImplementation(async (projectId) =>
          projectId === 'pm-docs'
            ? { letters: 'PD', colour: 'lagoon' }
            : { letters: 'PX', colour: 'pine' },
        );
      const onchange = vi.fn();
      const view = render(IdentityMarkChoice, {
        subject: 'project',
        projectId: 'pm-docs',
        onchange,
      });
      await waitFor(() => expect(lettersField('mark-field')).toHaveValue('PD'));

      await view.rerender({ projectId: 'pm-docs-x' });
      await waitFor(() => expect(lettersField('mark-field')).toHaveValue('PX'));
      expect(onchange).toHaveBeenLastCalledWith({ letters: 'PX', colour: 'pine' });

      await fireEvent.click(screen.getByRole('radio', { name: 'Rust' }));
      await view.rerender({ projectId: 'pm-docs' });
      await waitFor(() => expect(proposal).toHaveBeenCalledTimes(3));
      await waitFor(() =>
        expect(screen.getByRole('radio', { name: 'Lagoon (proposed)' })).toBeInTheDocument(),
      );

      // The person's colour and the letters they left stand; the proposal is only marked.
      expect(lettersField('mark-field')).toHaveValue('PX');
      expect(screen.getByRole('radio', { name: 'Rust' })).toBeChecked();
      expect(onchange).toHaveBeenLastCalledWith({ letters: 'PX', colour: 'rust' });
    });

    it('reads nothing while the project has no id', () => {
      const proposal = vi.spyOn(apiClient, 'getIdentityMarkProposal');

      render(IdentityMarkChoice, { subject: 'project', projectId: '  ' });

      expect(proposal).not.toHaveBeenCalled();
      expect(screen.queryByTestId('mark-field')).toBeNull();
    });

    it('says that the proposal could not be read, and draws no field without a mark', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockRejectedValue(new Error('offline'));

      render(IdentityMarkChoice, { subject: 'project', projectId: 'pm-docs' });

      expect(await screen.findByRole('status')).toHaveTextContent(
        'The proposed mark could not be read.',
      );
      expect(screen.queryByTestId('mark-field')).toBeNull();
    });

    it('reads the proposal again on Try again, and then draws the fields', async () => {
      const proposal = vi
        .spyOn(apiClient, 'getIdentityMarkProposal')
        .mockRejectedValueOnce(new Error('offline'))
        .mockResolvedValue({ letters: 'PD', colour: 'lagoon' });
      const onstate = vi.fn();
      render(IdentityMarkChoice, { subject: 'project', projectId: 'pm-docs', onstate });
      await screen.findByRole('status');
      expect(onstate).toHaveBeenLastCalledWith('failed');

      await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

      await waitFor(() => expect(lettersField('mark-field')).toHaveValue('PD'));
      expect(proposal).toHaveBeenCalledTimes(2);
      expect(onstate).toHaveBeenLastCalledWith('ready');
      expect(screen.queryByRole('button', { name: 'Try again' })).toBeNull();
    });

    it('keeps the line and its control while the proposal is read again, and gives the fields the focus', async () => {
      let answer: (proposal: { letters: string; colour: string }) => void = () => {};
      const proposal = vi
        .spyOn(apiClient, 'getIdentityMarkProposal')
        .mockRejectedValueOnce(new Error('offline'))
        .mockImplementation(
          () =>
            new Promise((resolve) => {
              answer = resolve;
            }),
        );
      render(IdentityMarkChoice, { subject: 'project', projectId: 'pm-docs' });
      const again = await screen.findByRole('button', { name: 'Try again' });

      await fireEvent.click(again);
      await waitFor(() => expect(proposal).toHaveBeenCalledTimes(2));

      // The pressed control does not vanish under the person: it stays, busy, with its line.
      expect(screen.getByRole('button', { name: 'Try again' })).toHaveAttribute(
        'aria-busy',
        'true',
      );
      expect(screen.getByRole('status')).toHaveTextContent('The proposed mark could not be read.');
      await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));
      expect(proposal).toHaveBeenCalledTimes(2);

      answer({ letters: 'PD', colour: 'lagoon' });

      await waitFor(() => expect(lettersField('mark-field')).toHaveFocus());
      expect(lettersField('mark-field')).toHaveValue('PD');
    });

    it('offers no read again for an epic whose title was emptied, and drops the answer for the old title', async () => {
      let fail: (reason: Error) => void = () => {};
      vi.spyOn(apiClient, 'getIdentityMarkProposal')
        .mockRejectedValueOnce(new Error('offline'))
        .mockImplementation(
          () =>
            new Promise((_resolve, reject) => {
              fail = reject;
            }),
        );
      const view = render(IdentityMarkChoice, {
        subject: 'epic',
        projectId: 'pm-mcp-clients',
        title: 'Relay Hardening',
      });
      await screen.findByRole('button', { name: 'Try again' });
      await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

      await view.rerender({ title: '' });

      // Without a title there is no proposal to read: the line stays, its control cannot be pressed.
      await waitFor(() => expect(screen.getByRole('button', { name: 'Try again' })).toBeDisabled());
      expect(screen.getByRole('button', { name: 'Try again' })).not.toHaveAttribute('aria-busy');
      fail(new Error('late'));
      await expect(view.component.settled()).resolves.toBeUndefined();
      expect(screen.getByRole('button', { name: 'Try again' })).toBeDisabled();
    });

    it('keeps the person’s change when the record is read without its mark and then with it again', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      const view = render(IdentityMarkChoice, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo' },
      });
      await screen.findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.click(screen.getByRole('radio', { name: 'Rust' }));

      await view.rerender({ current: null });
      await view.rerender({ current: { letters: 'CL', colour: 'indigo' } });

      expect(screen.getByRole('radio', { name: 'Rust' })).toBeChecked();
    });

    it('drops a proposal made for another id when the one for the new id cannot be read', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal')
        .mockResolvedValueOnce({ letters: 'PD', colour: 'lagoon' })
        .mockRejectedValue(new Error('offline'));
      const onchange = vi.fn();
      const view = render(IdentityMarkChoice, { subject: 'project', projectId: 'pm-docs', onchange });
      await waitFor(() => expect(lettersField('mark-field')).toHaveValue('PD'));

      await view.rerender({ projectId: 'pm-other' });

      expect(await screen.findByRole('status')).toHaveTextContent(
        'The proposed mark could not be read.',
      );
      expect(screen.queryByTestId('mark-field')).toBeNull();
      expect(onchange).toHaveBeenLastCalledWith(null);
      await expect(view.component.settled()).resolves.toBeUndefined();
    });

    it('keeps the held mark of a record read without it, whether the proposal for a new title fails or answers', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal')
        .mockResolvedValueOnce({ letters: 'RH', colour: 'tone:1' })
        .mockRejectedValueOnce(new Error('offline'))
        .mockResolvedValue({ letters: 'XX', colour: 'tone:2' });
      const held = { letters: 'RH', colour: 'tone:1' };
      const view = render(IdentityMarkChoice, {
        subject: 'epic',
        projectId: 'pm-mcp-clients',
        title: 'Relay Hardening',
        epicId: 'relay-hardening',
        current: held,
      });
      await waitFor(() => expect(lettersField('mark-field')).toHaveValue('RH'));

      // The record is read without its mark for a while, and the epic was renamed meanwhile.
      await view.rerender({ current: null, title: 'Relay Hardening 2' });
      await expect(view.component.settled()).resolves.toEqual(held);
      expect(lettersField('mark-field')).toHaveValue('RH');

      await view.rerender({ title: 'Relay Hardening 3' });
      await expect(view.component.settled()).resolves.toEqual(held);
      expect(lettersField('mark-field')).toHaveValue('RH');

      await view.rerender({ current: held });
      expect(lettersField('mark-field')).toHaveValue('RH');
    });

    it('keeps a mark the person changed when the proposal for a new id cannot be read', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal')
        .mockResolvedValueOnce({ letters: 'PD', colour: 'lagoon' })
        .mockRejectedValue(new Error('offline'));
      const view = render(IdentityMarkChoice, { subject: 'project', projectId: 'pm-docs' });
      await waitFor(() => expect(lettersField('mark-field')).toHaveValue('PD'));
      await fireEvent.click(screen.getByRole('radio', { name: 'Rust' }));

      await view.rerender({ projectId: 'pm-other' });

      await expect(view.component.settled()).resolves.toEqual({ letters: 'PD', colour: 'rust' });
      expect(screen.getByRole('radio', { name: 'Rust' })).toBeChecked();
    });

    it('follows the tile of a mark that was replaced elsewhere, glyph and letters', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      const onchange = vi.fn();
      const view = render(IdentityMarkChoice, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo', glyph: 'anchor' },
        onchange,
      });
      await screen.findByRole('radio', { name: 'Lagoon (proposed)' });
      expect(screen.getByRole('radio', { name: 'Anchor' })).toBeChecked();

      // Another browser chose another glyph: a look at Letters and back gives that one, not the old.
      await view.rerender({ current: { letters: 'CL', colour: 'indigo', glyph: 'kite' } });
      await waitFor(() => expect(screen.getByRole('radio', { name: 'Kite' })).toBeChecked());
      await fireEvent.click(screen.getByRole('radio', { name: 'Letters' }));
      await fireEvent.click(screen.getByRole('radio', { name: 'Glyph' }));
      expect(onchange).toHaveBeenLastCalledWith({ letters: 'CL', colour: 'indigo', glyph: 'kite' });

      // Another browser took the glyph away: the control stands on Letters, as the preview does.
      await view.rerender({ current: { letters: 'CL', colour: 'pine' } });
      await waitFor(() => expect(screen.getByRole('radio', { name: 'Letters' })).toBeChecked());
      expect(screen.queryByTestId('mark-field-glyphs')).toBeNull();

      // And one that brings a glyph to a mark of letters shows the glyphs, with that one chosen.
      await view.rerender({ current: { letters: 'CL', colour: 'pine', glyph: 'anchor' } });
      await waitFor(() => expect(screen.getByRole('radio', { name: 'Glyph' })).toBeChecked());
      expect(screen.getByRole('radio', { name: 'Anchor' })).toBeChecked();
    });

    it('takes a held mark that changed elsewhere, and keeps the person’s change across an unchanged read', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      const onchange = vi.fn();
      const view = render(IdentityMarkChoice, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo' },
        onchange,
      });
      await screen.findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.click(screen.getByRole('radio', { name: 'Rust' }));

      // The same mark read again, as a new record: the person's colour stands.
      await view.rerender({ current: { letters: 'CL', colour: 'indigo' } });
      expect(screen.getByRole('radio', { name: 'Rust' })).toBeChecked();

      // Another browser saved another mark: the fields show it, and it is the mark to send.
      await view.rerender({ current: { letters: 'C2', colour: 'pine' } });
      await waitFor(() => expect(lettersField('mark-field')).toHaveValue('C2'));
      expect(screen.getByRole('radio', { name: 'Pine' })).toBeChecked();
      expect(onchange).toHaveBeenLastCalledWith({ letters: 'C2', colour: 'pine' });
    });

    it('answers the mark to send only once the proposal on its way has answered', async () => {
      let answer: (proposal: { letters: string; colour: string }) => void = () => {};
      const read = vi.spyOn(apiClient, 'getIdentityMarkProposal').mockImplementation(
        () =>
          new Promise((resolve) => {
            answer = resolve;
          }),
      );
      const view = render(IdentityMarkChoice, { subject: 'project', projectId: 'pm-docs' });
      await waitFor(() => expect(read).toHaveBeenCalledTimes(1));
      const settled = vi.fn();
      void view.component.settled().then(settled);
      await Promise.resolve();
      await Promise.resolve();
      expect(settled).not.toHaveBeenCalled();

      answer({ letters: 'PD', colour: 'lagoon' });

      await waitFor(() =>
        expect(settled).toHaveBeenCalledWith({ letters: 'PD', colour: 'lagoon' }),
      );
    });

    it('ends the wait for the mark to send when a newer proposal answers and the one before it never does', async () => {
      const answers: Array<(proposal: { letters: string; colour: string }) => void> = [];
      const read = vi.spyOn(apiClient, 'getIdentityMarkProposal').mockImplementation(
        () =>
          new Promise((resolve) => {
            answers.push(resolve);
          }),
      );
      const view = render(IdentityMarkChoice, { subject: 'project', projectId: 'pm-docs' });
      await waitFor(() => expect(read).toHaveBeenCalledTimes(1));
      const settled = vi.fn();
      void view.component.settled().then(settled);

      // The id changes while the press waits: the proposal for the new id is the one that counts.
      await view.rerender({ projectId: 'pm-core' });
      await waitFor(() => expect(read).toHaveBeenCalledTimes(2));
      answers[1]?.({ letters: 'PC', colour: 'pine' });

      await waitFor(() => expect(settled).toHaveBeenCalledWith({ letters: 'PC', colour: 'pine' }));
    });

    it('answers no mark to send where the proposal could not be read and none is held', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockRejectedValue(new Error('offline'));
      const view = render(IdentityMarkChoice, { subject: 'project', projectId: 'pm-docs' });
      await screen.findByRole('status');

      await expect(view.component.settled()).resolves.toBeUndefined();
    });

    it('proposes an epic’s mark from its title, over the tile and beside the epics of its project', async () => {
      const proposal = vi
        .spyOn(apiClient, 'getIdentityMarkProposal')
        .mockResolvedValue({ letters: 'WP', colour: 'tone:3' });
      const onchange = vi.fn();

      render(IdentityMarkChoice, {
        subject: 'epic',
        projectId: 'pm-mcp-clients',
        title: 'Web pairing',
        onchange,
      });

      await waitFor(() => expect(lettersField('mark-field')).toHaveValue('WP'));
      expect(proposal).toHaveBeenCalledWith('pm-mcp-clients', {
        title: 'Web pairing',
        epicId: null,
      });
      expect(onchange).toHaveBeenLastCalledWith({ letters: 'WP', colour: 'tone:3' });
      expect(await screen.findByRole('radio', { name: 'Tone 3 (proposed)' })).toBeChecked();
      const others = await screen.findByTestId('mark-field-others');
      expect(
        within(others)
          .getAllByRole('img')
          .map((mark) => mark.getAttribute('aria-label')),
      ).toEqual(['RH', 'U2']);
    });

    it('draws the tones in the colour the project has now when its mark changed elsewhere', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'WP',
        colour: 'tone:3',
      });
      const detail = vi
        .spyOn(apiClient, 'getProjectDetail')
        .mockResolvedValueOnce({
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          mark: { letters: 'CL', colour: 'indigo' },
          epics: [],
        } as never)
        .mockResolvedValue({
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          mark: { letters: 'CL', colour: 'rust' },
          epics: [],
        } as never);
      render(IdentityMarkChoice, {
        subject: 'epic',
        projectId: 'pm-mcp-clients',
        title: 'Web pairing',
      });
      const tone = (): string =>
        screen.getByTestId('mark-field-tones').querySelector('[data-tone="1"]')?.getAttribute('style') ??
        '';
      await waitFor(() => expect(tone()).toContain('indigo'));

      // Any other change of the store reads nothing again.
      runtimeStore.update((s) => ({ ...s, projectEventNotice: 'project.changed_1' }));
      await tick();
      expect(detail).toHaveBeenCalledTimes(1);
      runtimeStore.update((s) => ({ ...s, identityMarkChanges: (s.identityMarkChanges ?? 0) + 1 }));

      await waitFor(() => expect(tone()).toContain('rust'));
      expect(detail).toHaveBeenCalledTimes(2);
    });

    it('asks for no proposal for an epic without a title', () => {
      const proposal = vi.spyOn(apiClient, 'getIdentityMarkProposal');

      render(IdentityMarkChoice, { subject: 'epic', projectId: 'pm-mcp-clients', title: ' ' });

      expect(proposal).not.toHaveBeenCalled();
    });

    it('offers an epic of a project without a mark the colours only, no tone', async () => {
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: 'plan-marshall',
        display_name: 'plan-marshall',
        epics: [],
      } as never);
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'WP',
        colour: 'tone:1',
      });

      render(IdentityMarkChoice, {
        subject: 'epic',
        projectId: 'plan-marshall',
        title: 'Web pairing',
      });

      await waitFor(() => expect(lettersField('mark-field')).toHaveValue('WP'));
      expect(screen.queryByTestId('mark-field-tones')).toBeNull();
      expect(within(screen.getByTestId('mark-field-hues')).getAllByRole('radio')).toHaveLength(10);
      // Nothing is said of a tone or of a tile behind, which this project has neither of.
      expect(screen.queryByTestId('mark-field-colour-hint')).toBeNull();
      expect(screen.queryByTestId('mark-field-epic-back')).toBeNull();
    });
  });

  describe('the editor of a project’s mark', () => {
    it('draws no Save the mark while no field stands, and draws it once the proposal is read again', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal')
        .mockRejectedValueOnce(new Error('offline'))
        .mockResolvedValue({ letters: 'PM', colour: 'pine' });
      const set = vi.spyOn(apiClient, 'setProjectMark');
      render(IdentityMarkEditor, { subject: 'project', projectId: 'plan-marshall' });
      await screen.findByText('The proposed mark could not be read.');
      expect(screen.queryByTestId('mark-editor-save')).toBeNull();

      await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

      expect(await screen.findByTestId('mark-editor-save')).toBeInTheDocument();
      expect(lettersField('mark-editor-field')).toHaveValue('PM');
      expect(set).not.toHaveBeenCalled();
    });

    it('opens on the mark the project holds, with the proposal only marked', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });

      render(IdentityMarkEditor, {
        subject: 'project',
        projectId: 'pm-mcp-core',
        current: { letters: 'CR', colour: 'ocean', glyph: 'anchor' },
      });

      expect(lettersField('mark-editor-field')).toHaveValue('CR');
      expect(screen.getByRole('radio', { name: 'Glyph' })).toBeChecked();
      expect(screen.getByRole('radio', { name: 'Anchor' })).toBeChecked();
      expect(screen.getByRole('radio', { name: 'Ocean' })).toBeChecked();
      expect(await screen.findByRole('radio', { name: 'Lagoon (proposed)' })).not.toBeChecked();
    });

    it('sets the changed mark with the project’s act and says that it is saved', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      const set = vi
        .spyOn(apiClient, 'setProjectMark')
        .mockResolvedValue({ mark: { letters: 'CL', colour: 'rust' } });
      const onsaved = vi.fn();
      render(IdentityMarkEditor, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo' },
        onsaved,
      });
      await screen.findByRole('radio', { name: 'Lagoon (proposed)' });

      await fireEvent.click(screen.getByRole('radio', { name: 'Rust' }));
      await fireEvent.click(screen.getByTestId('mark-editor-save'));

      await waitFor(() => expect(onsaved).toHaveBeenCalledWith({ letters: 'CL', colour: 'rust' }));
      expect(set).toHaveBeenCalledWith('pm-mcp-clients', { letters: 'CL', colour: 'rust' });
      expect(screen.getByRole('status')).toHaveTextContent('The mark is saved.');
    });

    it('reports a mark the person changed as changed, never the proposal alone, and no longer once it is saved', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      vi.spyOn(apiClient, 'setProjectMark').mockResolvedValue({
        mark: { letters: 'CL', colour: 'rust' },
      });
      const onchanged = vi.fn();
      render(IdentityMarkEditor, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo' },
        onchanged,
      });
      // The proposal the fields read is no change of the person.
      await screen.findByRole('radio', { name: 'Lagoon (proposed)' });
      expect(onchanged).not.toHaveBeenCalledWith(true);

      await fireEvent.click(screen.getByRole('radio', { name: 'Rust' }));
      expect(onchanged).toHaveBeenLastCalledWith(true);

      await fireEvent.click(screen.getByTestId('mark-editor-save'));
      await waitFor(() => expect(onchanged).toHaveBeenLastCalledWith(false));
    });

    it('reports no change once its fields follow a mark another client saved', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      const onchanged = vi.fn();
      const view = render(IdentityMarkEditor, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo' },
        onchanged,
      });
      await screen.findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.click(screen.getByRole('radio', { name: 'Rust' }));
      expect(onchanged).toHaveBeenLastCalledWith(true);

      await view.rerender({ current: { letters: 'CL', colour: 'pine' } });

      await waitFor(() => expect(screen.getByRole('radio', { name: 'Pine' })).toBeChecked());
      expect(onchanged).toHaveBeenLastCalledWith(false);
    });

    it('reports no change left once it is taken away with a changed mark, and nothing for an untouched one', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      const untouched = vi.fn();
      const first = render(IdentityMarkEditor, {
        subject: 'project',
        projectId: 'pm-mcp-core',
        current: { letters: 'CO', colour: 'indigo' },
        onchanged: untouched,
      });
      await screen.findByRole('radio', { name: 'Lagoon (proposed)' });
      first.unmount();
      expect(untouched).not.toHaveBeenCalled();
      const onchanged = vi.fn();
      const second = render(IdentityMarkEditor, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo' },
        onchanged,
      });
      await screen.findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.click(screen.getByRole('radio', { name: 'Rust' }));
      expect(onchanged).toHaveBeenLastCalledWith(true);

      second.unmount();

      expect(onchanged).toHaveBeenLastCalledWith(false);
    });

    it('reports the save of an editor that went as saved, and no longer what is changed', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      let answer: (kept: { mark: { letters: string; colour: string } }) => void = () => {};
      const set = vi.spyOn(apiClient, 'setProjectMark').mockReturnValue(
        new Promise((resolve) => {
          answer = resolve;
        }),
      );
      const onchanged = vi.fn();
      const onsaved = vi.fn();
      const editor = render(IdentityMarkEditor, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo' },
        onchanged,
        onsaved,
      });
      await screen.findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.click(screen.getByRole('radio', { name: 'Rust' }));
      await fireEvent.click(screen.getByTestId('mark-editor-save'));
      await waitFor(() => expect(set).toHaveBeenCalledTimes(1));
      editor.unmount();
      expect(onchanged).toHaveBeenLastCalledWith(false);
      onchanged.mockClear();

      answer({ mark: { letters: 'CL', colour: 'rust' } });
      await actSettled(set.mock.results[0]?.value);

      // The host may hold the change of another editor of this subject by now: this one says nothing.
      expect(onsaved).toHaveBeenCalledWith({ letters: 'CL', colour: 'rust' });
      expect(onchanged).not.toHaveBeenCalled();
    });

    it('still reports the mark as changed after a save that failed', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      vi.spyOn(apiClient, 'setProjectMark').mockRejectedValue(new Error('boom'));
      const onchanged = vi.fn();
      render(IdentityMarkEditor, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo' },
        onchanged,
      });
      await screen.findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.input(lettersField('mark-editor-field'), { target: { value: 'CX' } });

      await fireEvent.click(screen.getByTestId('mark-editor-save'));

      await waitFor(() =>
        expect(screen.getByRole('status')).toHaveTextContent('The mark could not be saved'),
      );
      expect(onchanged).toHaveBeenLastCalledWith(true);
    });

    it('keeps a change made after a save when the saved mark is announced', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      vi.spyOn(apiClient, 'setProjectMark').mockResolvedValue({
        mark: { letters: 'CL', colour: 'rust' },
      });
      const view = render(IdentityMarkEditor, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo' },
      });
      await screen.findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.click(screen.getByRole('radio', { name: 'Rust' }));
      await fireEvent.click(screen.getByTestId('mark-editor-save'));
      await waitFor(() =>
        expect(screen.getByRole('status')).toHaveTextContent('The mark is saved.'),
      );

      // The person goes on, and only then the event of their own save brings the saved mark.
      await fireEvent.click(screen.getByRole('radio', { name: 'Plum' }));
      await view.rerender({ current: { letters: 'CL', colour: 'rust' } });

      expect(screen.getByRole('radio', { name: 'Plum' })).toBeChecked();
    });

    it('shows the mark the runtime keeps where it answers the save with another one', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      vi.spyOn(apiClient, 'setProjectMark').mockResolvedValue({
        mark: { letters: 'CL', colour: 'pine' },
      });
      render(IdentityMarkEditor, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo' },
      });
      await screen.findByRole('radio', { name: 'Lagoon (proposed)' });
      await fireEvent.click(screen.getByRole('radio', { name: 'Rust' }));

      await fireEvent.click(screen.getByTestId('mark-editor-save'));

      await waitFor(() => expect(screen.getByRole('radio', { name: 'Pine' })).toBeChecked());
      expect(screen.getByRole('status')).toHaveTextContent('The mark is saved.');
    });

    it('keeps a pair in use in the field with its holder and the free pairs, and saves the one taken', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'indigo',
      });
      const set = vi
        .spyOn(apiClient, 'setProjectMark')
        .mockRejectedValueOnce(
          refused({
            error: 'identity_mark_in_use',
            holder: 'pm-mcp-core',
            pair: 'CR',
            free_pairs: ['CI', 'CN', 'C2'],
          }),
        )
        .mockResolvedValue({ mark: { letters: 'CI', colour: 'indigo' } });
      const onsaved = vi.fn();
      render(IdentityMarkEditor, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo' },
        onsaved,
      });
      await screen.findByRole('radio', { name: 'Indigo (proposed)' });

      await fireEvent.input(lettersField('mark-editor-field'), { target: { value: 'cr' } });
      await fireEvent.click(screen.getByTestId('mark-editor-save'));

      expect(await screen.findByRole('alert')).toHaveTextContent(
        'pm-mcp-core uses CR. Free pairs: CI, CN, C2.',
      );
      expect(onsaved).not.toHaveBeenCalled();
      expect(screen.getByRole('status')).toBeEmptyDOMElement();

      await fireEvent.click(screen.getByRole('button', { name: 'Take CI' }));
      await fireEvent.click(screen.getByTestId('mark-editor-save'));

      await waitFor(() =>
        expect(onsaved).toHaveBeenCalledWith({ letters: 'CI', colour: 'indigo' }),
      );
      expect(set).toHaveBeenLastCalledWith('pm-mcp-clients', { letters: 'CI', colour: 'indigo' });
      expect(screen.queryByRole('alert')).toBeNull();
    });

    it('sends nothing for an unfinished pair and names it in the field', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'indigo',
      });
      const set = vi.spyOn(apiClient, 'setProjectMark');
      render(IdentityMarkEditor, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo' },
      });
      await screen.findByRole('radio', { name: 'Indigo (proposed)' });

      await fireEvent.input(lettersField('mark-editor-field'), { target: { value: 'c' } });
      await fireEvent.click(screen.getByTestId('mark-editor-save'));

      expect(await screen.findByRole('alert')).toHaveTextContent(
        'Enter a letter, then a letter or a digit.',
      );
      expect(set).not.toHaveBeenCalled();
    });

    it('says that the mark could not be saved when the act fails for another reason', async () => {
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'indigo',
      });
      vi.spyOn(apiClient, 'setProjectMark').mockRejectedValue(new Error('scope_not_found'));
      render(IdentityMarkEditor, {
        subject: 'project',
        projectId: 'pm-mcp-clients',
        current: { letters: 'CL', colour: 'indigo' },
      });
      await screen.findByRole('radio', { name: 'Indigo (proposed)' });

      await fireEvent.click(screen.getByTestId('mark-editor-save'));

      await waitFor(() =>
        expect(screen.getByRole('status')).toHaveTextContent('The mark could not be saved.'),
      );
      expect(screen.queryByRole('alert')).toBeNull();
    });
  });

  describe('the editor of an epic’s mark', () => {
    it('asks for the proposal of the epic itself and sets its mark with the epic’s act', async () => {
      const proposal = vi
        .spyOn(apiClient, 'getIdentityMarkProposal')
        .mockResolvedValue({ letters: 'RH', colour: 'tone:1' });
      const set = vi
        .spyOn(apiClient, 'setEpicMark')
        .mockResolvedValue({ mark: { letters: 'RH', colour: 'plum' } });
      const onsaved = vi.fn();
      render(IdentityMarkEditor, {
        subject: 'epic',
        projectId: 'pm-mcp-clients',
        epicId: 'relay-hardening',
        title: 'Relay Hardening',
        current: { letters: 'RH', colour: 'tone:1' },
        onsaved,
      });

      expect(await screen.findByRole('radio', { name: 'Tone 1 (proposed)' })).toBeChecked();
      expect(proposal).toHaveBeenCalledWith('pm-mcp-clients', {
        title: 'Relay Hardening',
        epicId: 'relay-hardening',
      });
      // The epic's own mark is not one of the others it stands beside.
      const others = await screen.findByTestId('mark-editor-field-others');
      expect(
        within(others)
          .getAllByRole('img')
          .map((mark) => mark.getAttribute('aria-label')),
      ).toEqual(['U2']);

      await fireEvent.click(screen.getByRole('radio', { name: 'Plum' }));
      await fireEvent.click(screen.getByTestId('mark-editor-save'));

      await waitFor(() => expect(onsaved).toHaveBeenCalledWith({ letters: 'RH', colour: 'plum' }));
      expect(set).toHaveBeenCalledWith('relay-hardening', { letters: 'RH', colour: 'plum' });
    });
  });
});
