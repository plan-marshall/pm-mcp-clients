import { describe, it, expect, vi } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent, waitFor } from '@testing-library/svelte';
import PlanSettingsModal from './PlanSettingsModal.svelte';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';
import type { PlanSettingsRecord } from '../api/client';
import { passesLeaveGuards } from '../forms';

describe('PlanSettingsModal component', () => {
  const settings: PlanSettingsRecord = {
    plan_id: 'fix-relay',
    revision: 7,
    values: [
      {
        aspect: 'landing',
        value: 'landing.pull-request',
        origin: 'project',
        choices: ['landing.pull-request', 'landing.main', 'landing.files'],
      },
      {
        aspect: 'method',
        value: 'method.test-first',
        origin: 'machine',
        choices: ['method.test-first', 'method.tests-after'],
      },
      { aspect: 'role.implement', value: 'Claude Code - sonnet-5.5', origin: 'plan', choices: [] },
      { aspect: 'integration.git', value: 'native', origin: 'project', choices: [] },
      { aspect: 'provider.issues', value: 'GitHub', origin: 'project', choices: [] },
    ],
  };

  it('renders the plan title and groups the aspects by kind', () => {
    render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true } });

    const dialog = screen.getByRole('dialog', { name: 'Settings · fix-relay' });
    expect(dialog).toBeInTheDocument();
    expect(screen.getByTestId('settings-group-plan_defaults')).toBeInTheDocument();
    expect(screen.getByTestId('settings-group-roles')).toBeInTheDocument();
    expect(screen.getByTestId('settings-group-integrations')).toBeInTheDocument();
    expect(screen.getByTestId('settings-group-providers')).toBeInTheDocument();
  });

  it('stands the name and the value of a free setting on two lines (WR2-128)', () => {
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'PlanSettingsModal.svelte'));
    expect(stylesheet).toMatch(
      /\.settings-modal__aspect,\s*\.settings-modal__value\s*\{[^}]*display:\s*block;/,
    );
    expect(ruleOf(stylesheet, '.settings-modal__aspect')).toMatch(
      /color:\s*var\(--color-text-muted\);/,
    );
  });

  it('takes the focus on open and closes on Escape', async () => {
    const onClose = vi.fn();
    render(PlanSettingsModal, {
      props: { planId: 'fix-relay', settings, open: true, onClose },
    });

    const dialog = screen.getByRole('dialog', { name: 'Settings · fix-relay' });
    expect(dialog.contains(document.activeElement)).toBe(true);

    await fireEvent.keyDown(window, { key: 'Escape' });

    await waitFor(() => expect(onClose).toHaveBeenCalledOnce());
  });

  it('names the reason Save cannot run yet', () => {
    render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true } });

    const save = screen.getByTestId('settings-save');
    expect(save).toHaveAttribute('aria-disabled', 'true');
    expect(
      document.getElementById(save.getAttribute('aria-describedby') as string),
    ).toHaveTextContent('Change a value first.');
  });

  it('shows the reason beside the grey Save, in a row of acts that wraps (WR2-111)', () => {
    render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true } });

    const save = screen.getByTestId('settings-save');
    const reason = screen.getByText('Change a value first.');
    expect(reason).toHaveClass('btn-reason');
    expect(save.nextElementSibling).toBe(reason);

    const acts = ruleOf(
      stylesheetOf(path.resolve(__dirname, 'PlanSettingsModal.svelte')),
      '.settings-modal__actions',
    );
    expect(acts).toContain('flex-wrap: wrap');
    expect(acts).toContain('align-items: center');
  });

  it('shows the value of each aspect and where it comes from', () => {
    render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true } });

    expect(screen.getByTestId('settings-value-landing')).toHaveValue('landing.pull-request');
    expect(screen.getByTestId('settings-origin-landing')).toHaveTextContent('from the project');
    expect(screen.getByTestId('settings-origin-method')).toHaveTextContent('from the machine');
  });

  it('keeps Save disabled until a field changes', async () => {
    render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true } });

    const save = screen.getByTestId('settings-save');
    expect(save).toHaveAttribute('aria-disabled', 'true');

    await fireEvent.change(screen.getByTestId('settings-value-landing'), {
      target: { value: 'landing.files' },
    });

    expect(save).not.toHaveAttribute('aria-disabled', 'true');
  });

  it('marks a field that changed', async () => {
    render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true } });

    expect(screen.queryByTestId('settings-changed-landing')).toBeNull();

    await fireEvent.change(screen.getByTestId('settings-value-landing'), {
      target: { value: 'landing.files' },
    });

    expect(screen.getByTestId('settings-changed-landing')).toHaveTextContent('changed');
    expect(screen.queryByTestId('settings-changed-method')).toBeNull();
  });

  it('applies every changed field with the revision it was opened with', async () => {
    const onApply = vi.fn();
    render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true, onApply } });

    await fireEvent.change(screen.getByTestId('settings-value-landing'), {
      target: { value: 'landing.files' },
    });
    await fireEvent.click(screen.getByTestId('settings-save'));

    expect(onApply).toHaveBeenCalledTimes(1);
    expect(onApply).toHaveBeenCalledWith({
      aspect: 'landing',
      value: 'landing.files',
      revision: 7,
    });
  });

  it('offers Use the inherited value for an own value and applies the removal', async () => {
    const onApply = vi.fn();
    render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true, onApply } });

    expect(screen.queryByTestId('settings-inherit-landing')).toBeNull();
    const inherit = screen.getByTestId('settings-inherit-role.implement');
    expect(inherit).toHaveTextContent('Use the inherited value');

    await fireEvent.click(inherit);
    await fireEvent.click(screen.getByTestId('settings-save'));

    expect(onApply).toHaveBeenCalledWith({
      aspect: 'role.implement',
      value: null,
      revision: 7,
    });
  });

  it('applies the removal chosen through the select’s inherited option', async () => {
    const onApply = vi.fn();
    const ownValue: PlanSettingsRecord = {
      plan_id: 'fix-relay',
      revision: 7,
      values: [
        {
          aspect: 'role.implement',
          value: 'Claude Code - sonnet-5.5',
          origin: 'plan',
          choices: ['Claude Code - sonnet-5.5', 'Claude Code - opus-4.5'],
        },
      ],
    };
    render(PlanSettingsModal, {
      props: { planId: 'fix-relay', settings: ownValue, open: true, onApply },
    });

    await fireEvent.change(screen.getByTestId('settings-value-role.implement'), {
      target: { value: '' },
    });
    await fireEvent.click(screen.getByTestId('settings-save'));

    expect(onApply).toHaveBeenCalledWith({
      aspect: 'role.implement',
      value: null,
      revision: 7,
    });
  });

  it('says Saved when the runtime applied the change', async () => {
    const onApply = vi.fn().mockResolvedValue(true);
    render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true, onApply } });

    await fireEvent.change(screen.getByTestId('settings-value-landing'), {
      target: { value: 'landing.files' },
    });
    await fireEvent.click(screen.getByTestId('settings-save'));

    expect(await screen.findByText('Saved')).toBeInTheDocument();
  });

  it('says no Saved when the runtime refused the change', async () => {
    const onApply = vi.fn().mockResolvedValue(false);
    render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true, onApply } });

    await fireEvent.change(screen.getByTestId('settings-value-landing'), {
      target: { value: 'landing.files' },
    });
    await fireEvent.click(screen.getByTestId('settings-save'));

    await waitFor(() => expect(onApply).toHaveBeenCalled());
    expect(screen.queryByText('Saved')).toBeNull();
  });

  it('drops the discarded edit when the operator keeps the current value', async () => {
    const onKeepCurrent = vi.fn();
    render(PlanSettingsModal, {
      props: {
        planId: 'fix-relay',
        settings,
        open: true,
        conflict: {
          aspect: 'landing',
          currentValue: 'landing.main',
          wantedValue: 'landing.files',
          revision: 8,
        },
        onKeepCurrent,
      },
    });

    await fireEvent.change(screen.getByTestId('settings-value-landing'), {
      target: { value: 'landing.files' },
    });
    // A conflict is the operator's decision: Save stays disabled until Keep current or Apply again.
    expect(screen.getByTestId('settings-save')).toHaveAttribute('aria-disabled', 'true');

    await fireEvent.click(screen.getByTestId('settings-conflict-keep'));

    expect(onKeepCurrent).toHaveBeenCalledTimes(1);
    expect(screen.getByTestId('settings-save')).toHaveAttribute('aria-disabled', 'true');
  });

  it('does not keep an applied inherit pending when the record is read again before the answer', async () => {
    const view = render(PlanSettingsModal, {
      props: { planId: 'fix-relay', settings, open: true },
    });
    const onApply = vi.fn(async () => {
      // The write refreshed the record before its answer arrived: the inherited value is in force.
      await view.rerender({
        settings: {
          ...settings,
          revision: 8,
          values: settings.values.map((entry) =>
            entry.aspect === 'role.implement'
              ? { ...entry, value: 'Claude Code - opus-4.5', origin: 'machine' }
              : entry,
          ),
        },
      });
      return true;
    });
    await view.rerender({ onApply });

    await fireEvent.click(screen.getByTestId('settings-inherit-role.implement'));
    await fireEvent.click(screen.getByTestId('settings-save'));

    await waitFor(() => expect(onApply).toHaveBeenCalledOnce());
    await waitFor(() =>
      expect(screen.getByTestId('settings-save')).toHaveAttribute('aria-disabled', 'true'),
    );
    expect(screen.queryByTestId('settings-changed-role.implement')).toBeNull();
  });

  describe('Apply again of an own value that was dropped (PLAN-UI3-27)', () => {
    /** The record once the plan's own role is gone: the machine's value is in force. */
    const inherited: PlanSettingsRecord = {
      ...settings,
      revision: 9,
      values: settings.values.map((entry) =>
        entry.aspect === 'role.implement'
          ? { ...entry, value: 'Claude Code - opus-4.5', origin: 'machine' }
          : entry,
      ),
    };
    /** The removal another client's change refused. */
    const refused = {
      aspect: 'role.implement',
      currentValue: 'Claude Code - haiku-4.5',
      wantedValue: '',
      revision: 8,
    };

    it.each([
      ['before the answer', true],
      ['after the answer', false],
    ])(
      'leaves no changed mark where the record is read again %s',
      async (_when, readBeforeAnswer) => {
        const view = render(PlanSettingsModal, {
          props: { planId: 'fix-relay', settings, open: true },
        });
        await fireEvent.click(screen.getByTestId('settings-inherit-role.implement'));
        const onApplyAgain = vi.fn(async () => {
          if (readBeforeAnswer) await view.rerender({ settings: inherited, conflict: null });
          return true;
        });
        await view.rerender({ conflict: refused, onApplyAgain });

        await fireEvent.click(screen.getByTestId('settings-conflict-apply-again'));
        await waitFor(() => expect(onApplyAgain).toHaveBeenCalledOnce());
        if (!readBeforeAnswer) await view.rerender({ settings: inherited, conflict: null });

        expect(onApplyAgain).toHaveBeenCalledWith({
          aspect: 'role.implement',
          value: null,
          revision: 8,
        });
        await waitFor(() =>
          expect(screen.queryByTestId('settings-changed-role.implement')).toBeNull(),
        );
        expect(screen.getByTestId('settings-save')).toHaveAttribute('aria-disabled', 'true');
      },
    );

    it('keeps the removal pending where the runtime refused it again', async () => {
      const onApplyAgain = vi.fn().mockResolvedValue(false);
      const view = render(PlanSettingsModal, {
        props: { planId: 'fix-relay', settings, open: true },
      });
      await fireEvent.click(screen.getByTestId('settings-inherit-role.implement'));
      await view.rerender({ conflict: refused, onApplyAgain });

      await fireEvent.click(screen.getByTestId('settings-conflict-apply-again'));
      await waitFor(() => expect(onApplyAgain).toHaveBeenCalledOnce());
      await view.rerender({ conflict: null });

      expect(screen.getByTestId('settings-changed-role.implement')).toBeInTheDocument();
    });
  });

  it('does not keep an applied inherit pending', async () => {
    const onApply = vi.fn().mockResolvedValue(true);
    const { rerender } = render(PlanSettingsModal, {
      props: { planId: 'fix-relay', settings, open: true, onApply },
    });

    await fireEvent.click(screen.getByTestId('settings-inherit-role.implement'));
    await fireEvent.click(screen.getByTestId('settings-save'));
    await waitFor(() => expect(onApply).toHaveBeenCalled());

    await rerender({
      planId: 'fix-relay',
      open: true,
      settings: {
        ...settings,
        revision: 8,
        values: settings.values.map((entry) =>
          entry.aspect === 'role.implement'
            ? { ...entry, value: 'Claude Code - opus-4.5', origin: 'machine' }
            : entry,
        ),
      },
    });

    expect(screen.getByTestId('settings-save')).toHaveAttribute('aria-disabled', 'true');
  });

  it('calls onClose', async () => {
    const onClose = vi.fn();
    render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true, onClose } });

    await fireEvent.click(screen.getByTestId('settings-close-button'));
    await waitFor(() => expect(onClose).toHaveBeenCalledTimes(1));
  });

  describe('closing with a value that is not saved (WR2-033)', () => {
    /** Changes the landing of the plan in the open dialogue. */
    async function changeLanding(): Promise<void> {
      await fireEvent.change(screen.getByTestId('settings-value-landing'), {
        target: { value: 'landing.main' },
      });
    }

    it('asks before Escape closes the dialogue, and stays with the value', async () => {
      const onClose = vi.fn();
      render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true, onClose } });
      await changeLanding();

      await fireEvent.keyDown(window, { key: 'Escape' });

      const question = await screen.findByTestId('unsaved-changes-dialog');
      // The question names what is left: the dialogue, not a page (review R12).
      expect(question).toHaveTextContent('Close without saving?');
      expect(question).toHaveTextContent(
        'Your changes are not saved. If you close the dialogue, they are lost.',
      );
      expect(question).not.toHaveTextContent('page');
      expect(screen.getByTestId('confirm-dialog-confirm')).toHaveTextContent(
        'Close without saving',
      );
      expect(screen.getByTestId('confirm-dialog-cancel')).toHaveTextContent('Keep editing');
      expect(onClose).not.toHaveBeenCalled();

      await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));

      await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      expect(onClose).not.toHaveBeenCalled();
      expect(screen.getByTestId('settings-value-landing')).toHaveValue('landing.main');
      expect(screen.getByTestId('settings-changed-landing')).toBeInTheDocument();
    });

    it('stays open until a save of two fields has settled, and sends the values that were submitted', async () => {
      const onClose = vi.fn();
      const answers: Array<(applied: boolean) => void> = [];
      const onApply = vi.fn(() => new Promise<boolean>((resolve) => answers.push(resolve)));
      render(PlanSettingsModal, {
        props: { planId: 'fix-relay', settings, open: true, onClose, onApply },
      });
      await changeLanding();
      await fireEvent.change(screen.getByTestId('settings-value-method'), {
        target: { value: 'method.tests-after' },
      });
      await fireEvent.click(screen.getByTestId('settings-save'));
      await waitFor(() => expect(onApply).toHaveBeenCalledTimes(1));

      // The first write is under way: the dialogue does not close, and asks nothing.
      await fireEvent.keyDown(window, { key: 'Escape' });
      await fireEvent.click(screen.getByTestId('settings-close-button'));
      expect(onClose).not.toHaveBeenCalled();
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
      expect(screen.getByTestId('settings-close-button')).toBeDisabled();

      answers[0](true);
      await waitFor(() => expect(onApply).toHaveBeenCalledTimes(2));
      expect(onApply).toHaveBeenLastCalledWith(
        expect.objectContaining({ aspect: 'method', value: 'method.tests-after' }),
      );
      answers[1](false);

      // The second write was refused: the value is still pending, and closing asks about it.
      await waitFor(() => expect(screen.getByTestId('settings-close-button')).toBeEnabled());
      await fireEvent.click(screen.getByTestId('settings-close-button'));
      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
      expect(onClose).not.toHaveBeenCalled();
    });

    it('asks before Close closes it, and closes without the change once leaving is confirmed', async () => {
      const onClose = vi.fn();
      render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true, onClose } });
      await changeLanding();

      await fireEvent.click(screen.getByTestId('settings-close-button'));
      await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

      await waitFor(() => expect(onClose).toHaveBeenCalledOnce());
      // The change that was given up is no pending one when the dialogue opens again.
      expect(screen.getByTestId('settings-value-landing')).toHaveValue('landing.pull-request');
    });

    it('closes at once while nothing was changed', async () => {
      const onClose = vi.fn();
      render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true, onClose } });

      await fireEvent.click(screen.getByTestId('settings-close-button'));

      await waitFor(() => expect(onClose).toHaveBeenCalledOnce());
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
    });

    it('asks before the app leaves the plan while a value is changed', async () => {
      render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true } });
      await changeLanding();

      expect(passesLeaveGuards(vi.fn())).toBe(false);
      // Here the page is left, and the question says so.
      expect(await screen.findByTestId('unsaved-changes-dialog')).toHaveTextContent(
        'Leave this page?',
      );
    });
  });

  it('keeps exactly one Close control', () => {
    render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true } });

    expect(screen.getAllByRole('button', { name: /close/i })).toHaveLength(1);
  });

  it('keeps a Close when the settings read failed', async () => {
    const onClose = vi.fn();
    render(PlanSettingsModal, {
      props: { planId: 'fix-relay', settings: null, open: true, onClose },
    });

    const close = screen.getByTestId('settings-close-button');
    await fireEvent.click(close);
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('draws the conflict’s acts as design-system buttons', () => {
    render(PlanSettingsModal, {
      props: {
        planId: 'fix-relay',
        settings,
        open: true,
        conflict: {
          aspect: 'landing',
          currentValue: 'landing.main',
          wantedValue: 'landing.files',
          revision: 8,
        },
      },
    });

    expect(screen.getByTestId('settings-conflict-keep')).toHaveClass('btn');
    expect(screen.getByTestId('settings-conflict-apply-again')).toHaveClass('btn');
  });

  it('labels a field and its options through the display layer', () => {
    render(PlanSettingsModal, { props: { planId: 'fix-relay', settings, open: true } });

    expect(screen.getByLabelText('Landing')).toHaveValue('landing.pull-request');
    expect(screen.queryByLabelText('landing')).toBeNull();
    expect(screen.getByRole('option', { name: 'Pull request' })).toBeInTheDocument();
    expect(screen.queryByRole('option', { name: 'landing.pull-request' })).toBeNull();
    expect(screen.getByText('Role implement')).toBeInTheDocument();
  });

  it('shows a value another client changed first, with both choices', async () => {
    const onApplyAgain = vi.fn();
    const onKeepCurrent = vi.fn();
    render(PlanSettingsModal, {
      props: {
        planId: 'fix-relay',
        settings,
        open: true,
        conflict: {
          aspect: 'landing',
          currentValue: 'landing.main',
          wantedValue: 'landing.files',
          revision: 8,
        },
        onApplyAgain,
        onKeepCurrent,
      },
    });

    expect(screen.getByTestId('settings-conflict')).toHaveTextContent(
      'Changed meanwhile: it is now Main branch. Yours was not applied.',
    );
    expect(screen.getByTestId('settings-conflict-yours')).toHaveTextContent(
      'Files in the checkout',
    );
    expect(screen.getByTestId('settings-conflict-current')).toHaveTextContent('Main branch');
    // Save is the operator's to resolve: neither Keep current nor Apply again has been chosen.
    expect(screen.getByTestId('settings-save')).toHaveAttribute('aria-disabled', 'true');

    await fireEvent.click(screen.getByTestId('settings-conflict-apply-again'));
    expect(onApplyAgain).toHaveBeenCalledWith({
      aspect: 'landing',
      value: 'landing.files',
      revision: 8,
    });

    await fireEvent.click(screen.getByTestId('settings-conflict-keep'));
    expect(onKeepCurrent).toHaveBeenCalledTimes(1);
  });

  it('shows a refusal the runtime gave for the dialogue', () => {
    render(PlanSettingsModal, {
      props: {
        planId: 'fix-relay',
        settings,
        open: true,
        notice: 'landing.main is refused: the base branch is protected',
      },
    });

    expect(screen.getByTestId('settings-notice')).toHaveTextContent(
      'landing.main is refused: the base branch is protected',
    );
  });

  it('reseeds the fields when the runtime reports a newer revision', async () => {
    const { rerender } = render(PlanSettingsModal, {
      props: { planId: 'fix-relay', settings, open: true },
    });

    expect(screen.getByTestId('settings-value-landing')).toHaveValue('landing.pull-request');

    await rerender({
      planId: 'fix-relay',
      open: true,
      settings: {
        ...settings,
        revision: 8,
        values: settings.values.map((entry) =>
          entry.aspect === 'landing' ? { ...entry, value: 'landing.main' } : entry,
        ),
      },
    });

    expect(screen.getByTestId('settings-value-landing')).toHaveValue('landing.main');
    expect(screen.getByTestId('settings-save')).toHaveAttribute('aria-disabled', 'true');
  });

  it('gives the field column one width through fixed tracks (D5)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'PlanSettingsModal.svelte'));
    const row = ruleOf(sheet, '.settings-modal__row');
    expect(row).toMatch(/grid-template-columns:\s*minmax\(0, 1fr\)\s+\S+\s+\S+\s+\S+;/);
    expect(row).not.toContain('max-content');
    const phone = blockOf(sheet, '@media (max-width: 767px)');
    expect(ruleOf(phone, '.settings-modal__row')).toContain('grid-template-columns: 1fr');
    expect(phone).toMatch(
      /\.settings-modal__field,\s*\.settings-modal__origin,\s*\.settings-modal__changed,\s*\.settings-modal__inherit\s*\{[^}]*grid-column:\s*1;/,
    );
    expect(phone).toMatch(
      /\.settings-modal__origin,\s*\.settings-modal__changed,\s*\.settings-modal__inherit\s*\{[^}]*justify-self:\s*start;/,
    );
  });
});
