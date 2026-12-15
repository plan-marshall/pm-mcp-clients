import { describe, it, expect, vi, afterEach } from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import path from 'node:path';
import EpicSettingsDialog from './EpicSettingsDialog.svelte';
import { apiClient } from '../api/client';
import { stylesheetOf } from '../test/stylesheet';

describe('EpicSettingsDialog component', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('renders the epic values with no origin text', () => {
    render(EpicSettingsDialog, {
      props: {
        epicId: 'relay-hardening',
        open: true,
        autoStart: true,
        commonFiles: 2,
        scope: 3,
        running: 1,
      },
    });

    const dialog = screen.getByRole('dialog', { name: 'Settings · relay-hardening' });
    expect(dialog).toBeInTheDocument();
    expect(screen.getByTestId('epic-settings-group')).toHaveTextContent('Coordination');
    expect(screen.getByTestId('epic-settings-auto')).toBeChecked();
    expect(screen.getByTestId('epic-settings-common-files')).toHaveValue(2);
    expect(screen.getByTestId('epic-settings-scope-value')).toHaveTextContent('1 of 3 at once');

    for (const origin of [
      'from the epic',
      'from the project',
      'from the team',
      'from the machine',
      'shipped default',
    ]) {
      expect(dialog.textContent).not.toContain(origin);
    }
  });

  it('renders unknown running count when running is null', () => {
    render(EpicSettingsDialog, {
      props: {
        epicId: 'relay-hardening',
        open: true,
        autoStart: false,
        commonFiles: 0,
        scope: 2,
        running: null,
      },
    });

    expect(screen.getByTestId('epic-settings-scope-value')).toHaveTextContent('? of 2 at once');
  });

  it('renders unknown scope when scopeKnown is false', () => {
    render(EpicSettingsDialog, {
      props: {
        epicId: 'relay-hardening',
        open: true,
        autoStart: true,
        commonFiles: 0,
        scope: 0,
        scopeKnown: false,
        running: null,
      },
    });

    expect(screen.getByTestId('epic-settings-scope-value')).toHaveTextContent('? of ? at once');
  });

  it('renders scope read-only without a field and names its two ways', () => {
    render(EpicSettingsDialog, {
      props: {
        epicId: 'relay-hardening',
        open: true,
        autoStart: true,
        commonFiles: 0,
        scope: 3,
        running: 2,
      },
    });

    const scopeRow = screen.getByTestId('epic-settings-scope-readonly');
    expect(within(scopeRow).queryByRole('spinbutton')).toBeNull();
    expect(within(scopeRow).queryByRole('textbox')).toBeNull();
    expect(within(scopeRow).queryByRole('checkbox')).toBeNull();
    expect(within(scopeRow).queryByRole('combobox')).toBeNull();
    expect(within(scopeRow).queryByRole('button')).toBeNull();
    expect(screen.getByTestId('epic-settings-scope-ways')).toHaveTextContent('Next plan');
    expect(screen.getByTestId('epic-settings-scope-ways')).toHaveTextContent("project's settings");
  });

  it('renders unoffered fields read-only with their reason and calls nothing', async () => {
    const onApplyAuto = vi.fn().mockResolvedValue(true);
    const onApplyCommonFiles = vi.fn().mockResolvedValue(true);

    render(EpicSettingsDialog, {
      props: {
        epicId: 'relay-hardening',
        open: true,
        autoStart: true,
        commonFiles: 1,
        scope: 3,
        running: 1,
        autoEditable: false,
        autoDisabledReason: 'Cannot be changed while the epic is landing.',
        commonFilesEditable: false,
        commonFilesDisabledReason: 'Cannot be changed while the epic is landing.',
        onApplyAuto,
        onApplyCommonFiles,
      },
    });

    const autoRow = screen.getByTestId('epic-settings-auto-readonly');
    expect(within(autoRow).queryByRole('checkbox')).toBeNull();
    expect(screen.getByTestId('epic-settings-auto-value')).toHaveTextContent('on');
    expect(screen.getByTestId('epic-settings-auto-reason')).toHaveTextContent(
      'Cannot be changed while the epic is landing.',
    );

    const commonRow = screen.getByTestId('epic-settings-common-files-readonly');
    expect(within(commonRow).queryByRole('spinbutton')).toBeNull();
    expect(screen.getByTestId('epic-settings-common-files-value')).toHaveTextContent('1');
    expect(screen.getByTestId('epic-settings-common-files-reason')).toHaveTextContent(
      'Cannot be changed while the epic is landing.',
    );

    const save = screen.getByTestId('epic-settings-save');
    expect(save).toHaveAttribute('aria-disabled', 'true');
    await fireEvent.click(save);
    expect(onApplyAuto).not.toHaveBeenCalled();
    expect(onApplyCommonFiles).not.toHaveBeenCalled();
  });

  it('switches Automatic and calls onApplyAuto with the value it sets', async () => {
    const onApplyAuto = vi.fn().mockResolvedValue(true);
    const { rerender } = render(EpicSettingsDialog, {
      props: {
        epicId: 'relay-hardening',
        open: true,
        autoStart: true,
        commonFiles: 0,
        scope: 2,
        onApplyAuto,
      },
    });

    await fireEvent.click(screen.getByTestId('epic-settings-auto'));
    expect(screen.getByTestId('epic-settings-changed-auto')).toHaveTextContent('changed');
    await fireEvent.click(screen.getByTestId('epic-settings-save'));

    await waitFor(() => expect(onApplyAuto).toHaveBeenCalledWith(false));
    expect(await screen.findByText('Saved')).toBeInTheDocument();

    await rerender({
      epicId: 'relay-hardening',
      open: true,
      autoStart: false,
      commonFiles: 0,
      scope: 2,
      onApplyAuto,
    });

    await fireEvent.click(screen.getByTestId('epic-settings-auto'));
    await fireEvent.click(screen.getByTestId('epic-settings-save'));

    await waitFor(() => expect(onApplyAuto).toHaveBeenLastCalledWith(true));
  });

  it('changes Common files allowed and calls onApplyCommonFiles', async () => {
    const onApplyCommonFiles = vi.fn().mockResolvedValue(true);
    render(EpicSettingsDialog, {
      props: {
        epicId: 'relay-hardening',
        open: true,
        autoStart: true,
        commonFiles: 0,
        scope: 2,
        onApplyCommonFiles,
      },
    });

    const input = screen.getByTestId('epic-settings-common-files');
    await fireEvent.input(input, { target: { value: '4' } });
    expect(screen.getByTestId('epic-settings-changed-common-files')).toHaveTextContent('changed');

    await fireEvent.click(screen.getByTestId('epic-settings-save'));

    await waitFor(() => expect(onApplyCommonFiles).toHaveBeenCalledWith(4));
    expect(await screen.findByText('Saved')).toBeInTheDocument();
  });

  it('reaches no API client when rendering or saving changes', async () => {
    const applyEpicSpy = vi.spyOn(apiClient, 'applyEpicAction');
    const getPlanSettingsSpy = vi.spyOn(apiClient, 'getPlanSettings');
    const updatePlanSettingsSpy = vi.spyOn(apiClient, 'updatePlanSettings');
    const fetchSpy = vi.spyOn(globalThis, 'fetch');

    const onApplyAuto = vi.fn().mockResolvedValue(true);
    const onApplyCommonFiles = vi.fn().mockResolvedValue(true);

    render(EpicSettingsDialog, {
      props: {
        epicId: 'relay-hardening',
        open: true,
        autoStart: true,
        commonFiles: 0,
        scope: 2,
        onApplyAuto,
        onApplyCommonFiles,
      },
    });

    await fireEvent.click(screen.getByTestId('epic-settings-auto'));
    await fireEvent.input(screen.getByTestId('epic-settings-common-files'), {
      target: { value: '3' },
    });
    await fireEvent.click(screen.getByTestId('epic-settings-save'));

    await waitFor(() => {
      expect(onApplyAuto).toHaveBeenCalledWith(false);
      expect(onApplyCommonFiles).toHaveBeenCalledWith(3);
    });
    expect(applyEpicSpy).not.toHaveBeenCalled();
    expect(getPlanSettingsSpy).not.toHaveBeenCalled();
    expect(updatePlanSettingsSpy).not.toHaveBeenCalled();
    expect(fetchSpy).not.toHaveBeenCalled();
  });

  it('shows a refusal in the dialog and leaves Saved unset', async () => {
    const onApplyAuto = vi.fn().mockResolvedValue(false);
    render(EpicSettingsDialog, {
      props: {
        epicId: 'relay-hardening',
        open: true,
        autoStart: true,
        commonFiles: 0,
        scope: 2,
        notice: 'The action did not go through: conflict',
        onApplyAuto,
      },
    });

    expect(screen.getByTestId('epic-settings-notice')).toHaveTextContent(
      'The action did not go through: conflict',
    );

    await fireEvent.click(screen.getByTestId('epic-settings-auto'));
    await fireEvent.click(screen.getByTestId('epic-settings-save'));

    await waitFor(() => expect(onApplyAuto).toHaveBeenCalledWith(false));
    expect(screen.queryByText('Saved')).toBeNull();
  });

  it('closes on Escape and Close button', async () => {
    const onClose = vi.fn();
    render(EpicSettingsDialog, {
      props: {
        epicId: 'relay-hardening',
        open: true,
        autoStart: true,
        commonFiles: 0,
        scope: 2,
        onClose,
      },
    });

    await fireEvent.keyDown(window, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);

    await fireEvent.click(screen.getByTestId('epic-settings-close'));
    expect(onClose).toHaveBeenCalledTimes(2);
  });

  it('defines responsive layout rules in its stylesheet', () => {
    const css = stylesheetOf(path.resolve(__dirname, 'EpicSettingsDialog.svelte'));
    expect(css).toContain('.epic-settings__row');
    expect(css).toContain('@media (max-width: 480px)');
  });
});
