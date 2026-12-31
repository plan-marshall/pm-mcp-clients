import { describe, it, expect } from 'vitest';
import { tick } from 'svelte';
import { fireEvent, render } from '@testing-library/svelte';
import HarnessChoice from './HarnessChoice.svelte';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * @param over the fields to override
 * @returns one harness row as the runtime serves it
 */
function harness(over: Record<string, unknown>) {
  return {
    harness_id: 'claude',
    name: 'Claude Code',
    found: true,
    supported: true,
    worker_eligible: true,
    ...over,
  };
}

describe('HarnessChoice monograms', () => {
  it('draws a monogram for a harness the runtime serves no icon for', () => {
    const { getByTestId } = render(HarnessChoice, {
      props: {
        harnesses: [harness({}), harness({ harness_id: 'opencode', name: 'OpenCode' })],
      },
    });

    const claude = getByTestId('harness-monogram-claude');
    expect(claude.textContent?.trim()).toBe('CC');
    expect(claude.getAttribute('aria-hidden')).toBe('true');
    expect(getByTestId('harness-monogram-opencode').textContent?.trim()).toBe('OC');
  });

  it('draws the fetched icon instead of a monogram where the runtime has one', () => {
    const { container, queryByTestId } = render(HarnessChoice, {
      props: { harnesses: [harness({ icon_url: '/api/v1/harness-icons/claude.svg' })] },
    });

    const icon = container.querySelector('img.choice-screen__icon') as HTMLImageElement | null;
    expect(icon).not.toBeNull();
    expect(icon?.getAttribute('src')).toBe('/api/v1/harness-icons/claude.svg');
    expect(queryByTestId('harness-monogram-claude')).toBeNull();
    expect(container.textContent).not.toContain('/>');
  });

  it('refuses an icon from a maker server and keeps the monogram', () => {
    const { container, getByTestId } = render(HarnessChoice, {
      props: {
        harnesses: [
          harness({ icon_url: 'https://example.invalid/claude.svg' }),
          harness({ harness_id: 'codex', name: 'Codex', icon_url: '/\\maker.example/i.svg' }),
          harness({
            harness_id: 'opencode',
            name: 'OpenCode',
            icon_url: '/\t/maker.example/i.svg',
          }),
        ],
      },
    });

    expect(container.querySelector('img.choice-screen__icon')).toBeNull();
    expect(getByTestId('harness-monogram-claude').textContent?.trim()).toBe('CC');
    expect(getByTestId('harness-monogram-codex').textContent?.trim()).toBe('C');
    expect(getByTestId('harness-monogram-opencode').textContent?.trim()).toBe('OC');
  });

  it('falls back to the monogram when the served icon does not load', async () => {
    const { container, getByTestId, queryByTestId } = render(HarnessChoice, {
      props: { harnesses: [harness({ icon_url: '/api/v1/harness-icons/claude.svg' })] },
    });

    const icon = container.querySelector('img.choice-screen__icon') as HTMLImageElement;
    expect(icon).not.toBeNull();
    await fireEvent.error(icon);

    expect(queryByTestId('harness-icon-claude')).toBeNull();
    expect(getByTestId('harness-monogram-claude').textContent?.trim()).toBe('CC');
  });

  it('falls back to the harness id when the name carries no letter', () => {
    const { getByTestId } = render(HarnessChoice, {
      props: { harnesses: [harness({ name: '   ' })] },
    });

    expect(getByTestId('harness-monogram-claude').textContent?.trim()).toBe('C');
  });

  it('updates token usage wording reactively when switching between English and German', async () => {
    try {
      currentLocale.set('en');
      messagesStore.set(loadMessages('en'));

      const { container } = render(HarnessChoice, {
        props: { harnesses: [harness({ token_usage: 'complete' })] },
      });
      expect(container.querySelector('[data-harness="claude"]')).toHaveTextContent(
        'usage complete',
      );

      currentLocale.set('de');
      messagesStore.set(loadMessages('de'));
      await tick();

      expect(container.querySelector('[data-harness="claude"]')).toHaveTextContent(
        'Tokenverbrauch vollständig',
      );
    } finally {
      currentLocale.set('en');
      messagesStore.set(loadMessages('en'));
    }
  });

  it('keeps complete wording without figures', () => {
    const { container } = render(HarnessChoice, {
      props: {
        harnesses: [harness({ token_usage: 'complete' })],
      },
    });

    const row = container.querySelector('[data-harness="claude"]');
    expect(row).toHaveTextContent('usage complete');
    expect(row).not.toHaveTextContent('complete:');
  });

  it('says "this version" where an unsupported harness reports no version (review H14)', () => {
    const { container } = render(HarnessChoice, {
      props: {
        harnesses: [
          harness({ supported: false }),
          harness({ harness_id: 'codex', name: 'Codex', supported: false, version: '0.1' }),
          harness({
            harness_id: 'opencode',
            name: 'OpenCode',
            supported: false,
            supported_versions: '>= 1.0',
          }),
        ],
      },
    });

    expect(container.querySelector('[data-harness="claude"]')).toHaveTextContent(
      'this version is not supported',
    );
    expect(container.querySelector('[data-harness="codex"]')).toHaveTextContent(
      'version 0.1 is not supported',
    );
    expect(container.querySelector('[data-harness="opencode"]')).toHaveTextContent(
      'this version is not supported (>= 1.0)',
    );
    expect(container.textContent).not.toMatch(/version {2,}is not supported/);
  });

  it('describes a box that cannot be ticked by the reason under its name, and no other box (review H10)', () => {
    const { getByTestId } = render(HarnessChoice, {
      props: {
        harnesses: [
          harness({}),
          harness({ harness_id: 'codex', name: 'Codex', worker_eligible: false }),
        ],
      },
    });

    expect(getByTestId('harness-toggle-codex')).toBeDisabled();
    expect(getByTestId('harness-toggle-codex')).toHaveAccessibleDescription('cannot run workers');
    expect(getByTestId('harness-toggle-claude')).not.toHaveAttribute('aria-describedby');
  });

  it('keeps the operator\u2019s ticks and default across a refresh that changes the proposal', async () => {
    const base = [
      harness({ harness_id: 'claude', name: 'Claude Code', default: true }),
      harness({ harness_id: 'opencode', name: 'OpenCode' }),
    ];
    const { rerender, getByTestId } = render(HarnessChoice, {
      props: { harnesses: base.map((h) => ({ ...h })) },
    });

    await fireEvent.click(getByTestId('harness-default-opencode'));
    await fireEvent.change(getByTestId('harness-toggle-claude'));
    expect(getByTestId('harness-toggle-claude')).not.toBeChecked();
    expect(getByTestId('harness-check')).toHaveTextContent('Check 1 harness, OpenCode the default');

    await rerender({
      harnesses: [...base.map((h) => ({ ...h })), harness({ harness_id: 'codex', name: 'Codex' })],
    });

    expect(getByTestId('harness-toggle-claude')).not.toBeChecked();
    expect(getByTestId('harness-toggle-codex')).toBeChecked();
    expect(getByTestId('harness-check')).toHaveTextContent(
      'Check 2 harnesses, OpenCode the default',
    );
  });

  it('says so when a refresh removes a harness the operator had unticked', async () => {
    const base = [
      harness({ harness_id: 'claude', name: 'Claude Code', default: true }),
      harness({ harness_id: 'opencode', name: 'OpenCode' }),
    ];
    const { rerender, getByTestId } = render(HarnessChoice, {
      props: { harnesses: base.map((h) => ({ ...h })) },
    });

    await fireEvent.change(getByTestId('harness-toggle-claude'));

    await rerender({ harnesses: [harness({ harness_id: 'opencode', name: 'OpenCode' })] });

    expect(getByTestId('harness-dropped')).toHaveTextContent('Claude Code');
    expect(getByTestId('harness-toggle-opencode')).toBeChecked();
    expect(getByTestId('harness-check')).toHaveTextContent('Check 1 harness, OpenCode the default');
  });

  it('adopts a default the state moves while the operator has not chosen one', async () => {
    const { rerender, getByTestId } = render(HarnessChoice, {
      props: {
        harnesses: [
          harness({ harness_id: 'claude', name: 'Claude Code', default: true }),
          harness({ harness_id: 'opencode', name: 'OpenCode' }),
        ],
      },
    });
    expect(getByTestId('harness-check')).toHaveTextContent('Claude Code the default');

    await rerender({
      harnesses: [
        harness({ harness_id: 'claude', name: 'Claude Code' }),
        harness({ harness_id: 'opencode', name: 'OpenCode', default: true }),
      ],
    });

    expect(getByTestId('harness-check')).toHaveTextContent('OpenCode the default');
  });

  it('does not call a proposal-side removal of a ticked harness an operator edit', async () => {
    const { rerender, getByTestId, queryByTestId } = render(HarnessChoice, {
      props: {
        harnesses: [
          harness({ harness_id: 'claude', name: 'Claude Code', default: true }),
          harness({ harness_id: 'opencode', name: 'OpenCode' }),
        ],
      },
    });
    expect(getByTestId('harness-toggle-claude')).toBeChecked();

    await rerender({ harnesses: [harness({ harness_id: 'opencode', name: 'OpenCode' })] });

    expect(queryByTestId('harness-toggle-claude')).toBeNull();
    expect(queryByTestId('harness-dropped')).toBeNull();
    expect(getByTestId('harness-check')).toHaveTextContent('Check 1 harness, OpenCode the default');
  });

  it('reports an unticked harness that becomes ineligible', async () => {
    const { rerender, getByTestId } = render(HarnessChoice, {
      props: {
        harnesses: [
          harness({ harness_id: 'claude', name: 'Claude Code', default: true }),
          harness({ harness_id: 'opencode', name: 'OpenCode' }),
        ],
      },
    });

    await fireEvent.change(getByTestId('harness-toggle-claude'));
    expect(getByTestId('harness-toggle-claude')).not.toBeChecked();

    await rerender({
      harnesses: [
        harness({ harness_id: 'claude', name: 'Claude Code', worker_eligible: false }),
        harness({ harness_id: 'opencode', name: 'OpenCode', default: true }),
      ],
    });

    expect(getByTestId('harness-dropped')).toHaveTextContent('Claude Code');
  });

  it('drops a tick a refreshed scan makes meaningless and says so', async () => {
    const base = [
      harness({ harness_id: 'claude', name: 'Claude Code', default: true }),
      harness({ harness_id: 'opencode', name: 'OpenCode' }),
    ];
    const { rerender, getByTestId, queryByTestId } = render(HarnessChoice, {
      props: { harnesses: base.map((h) => ({ ...h })) },
    });

    expect(getByTestId('harness-toggle-claude')).toBeChecked();

    await rerender({
      harnesses: [
        harness({ harness_id: 'claude', name: 'Claude Code', worker_eligible: false }),
        harness({ harness_id: 'opencode', name: 'OpenCode', default: true }),
      ],
    });

    expect(getByTestId('harness-toggle-claude')).not.toBeChecked();
    expect(getByTestId('harness-withdrawn')).toHaveTextContent('Claude Code');
    expect(getByTestId('harness-check')).toHaveTextContent('Check 1 harness, OpenCode the default');
    expect(queryByTestId('harness-toggle-opencode')).toBeChecked();
  });

  it('proposes a harness a refreshed scan makes eligible', async () => {
    const { rerender, getByTestId } = render(HarnessChoice, {
      props: {
        harnesses: [
          harness({ harness_id: 'claude', name: 'Claude Code', default: true }),
          harness({ harness_id: 'codex', name: 'Codex', found: false }),
        ],
      },
    });

    await fireEvent.change(getByTestId('harness-toggle-claude'));
    expect(getByTestId('harness-toggle-codex')).not.toBeChecked();

    await rerender({
      harnesses: [
        harness({ harness_id: 'claude', name: 'Claude Code', default: true }),
        harness({ harness_id: 'codex', name: 'Codex' }),
      ],
    });

    expect(getByTestId('harness-toggle-claude')).not.toBeChecked();
    expect(getByTestId('harness-toggle-codex')).toBeChecked();
    expect(getByTestId('harness-check')).toHaveTextContent('Check 1 harness, Codex the default');
  });

  it('resyncs chosen harnesses and default when the harnesses prop changes', async () => {
    const { rerender, getByTestId, queryByTestId } = render(HarnessChoice, {
      props: {
        harnesses: [
          harness({ harness_id: 'claude', name: 'Claude Code', default: true }),
          harness({ harness_id: 'opencode', name: 'OpenCode' }),
        ],
      },
    });

    expect(getByTestId('harness-toggle-claude')).toBeChecked();
    await fireEvent.click(getByTestId('harness-default-opencode'));
    expect(getByTestId('harness-check')).toHaveTextContent('OpenCode the default');

    await rerender({
      harnesses: [harness({ harness_id: 'codex', name: 'Codex', default: true })],
    });

    expect(queryByTestId('harness-toggle-claude')).toBeNull();
    expect(getByTestId('harness-toggle-codex')).toBeChecked();
    expect(getByTestId('harness-check')).toHaveTextContent('Check 1 harness, Codex the default');
  });

  it('keeps pending harness and default choices when only a non-selection fact changes', async () => {
    const base = [
      harness({ harness_id: 'claude', name: 'Claude Code', default: true }),
      harness({ harness_id: 'opencode', name: 'OpenCode' }),
    ];
    const { rerender, getByTestId } = render(HarnessChoice, {
      props: { harnesses: base.map((h) => ({ ...h })) },
    });

    await fireEvent.click(getByTestId('harness-default-opencode'));
    await fireEvent.change(getByTestId('harness-toggle-claude'));
    expect(getByTestId('harness-toggle-claude')).not.toBeChecked();
    expect(getByTestId('harness-check')).toHaveTextContent('Check 1 harness, OpenCode the default');

    await rerender({
      harnesses: base.map((h) => ({ ...h, version: 'refreshed-metadata-only' })),
    });

    expect(getByTestId('harness-toggle-claude')).not.toBeChecked();
    expect(getByTestId('harness-toggle-opencode')).toBeChecked();
    expect(getByTestId('harness-check')).toHaveTextContent('Check 1 harness, OpenCode the default');
  });
});

describe('HarnessChoice in a later run', () => {
  /**
   * @param rows the rows of the state
   * @param over further props
   * @returns the rendered choice of a later run, with the English catalogue
   */
  function later(rows: ReturnType<typeof harness>[], over: Record<string, unknown> = {}) {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    return render(HarnessChoice, { props: { harnesses: rows, laterRun: true, ...over } });
  }

  const enrolledRows = [
    harness({ enrolled: true, default: true }),
    harness({ harness_id: 'opencode', name: 'OpenCode', enrolled: true }),
    harness({ harness_id: 'codex', name: 'Codex', enrolled: false }),
  ];

  it('ticks the enrolled harnesses and leaves one found since unticked, named as new', () => {
    const { getByTestId } = later(enrolledRows);

    expect((getByTestId('harness-toggle-claude') as HTMLInputElement).checked).toBe(true);
    expect((getByTestId('harness-toggle-opencode') as HTMLInputElement).checked).toBe(true);
    const codex = getByTestId('harness-toggle-codex') as HTMLInputElement;
    expect(codex.checked).toBe(false);
    expect(codex.disabled).toBe(false);
    expect(getByTestId('harness-new-codex').textContent?.trim()).toBe('new since the last run');
  });

  it('sends only the enrolled harnesses while the new one stays unticked, and adds it once ticked', async () => {
    const sent: { chosen: string[]; defaultId: string }[] = [];
    const { getByTestId } = later(enrolledRows, {
      onCheck: (chosen: string[], defaultId: string) => sent.push({ chosen, defaultId }),
    });

    await fireEvent.click(getByTestId('harness-check'));
    await fireEvent.click(getByTestId('harness-toggle-codex'));
    await fireEvent.click(getByTestId('harness-check'));

    expect(sent).toEqual([
      { chosen: ['claude', 'opencode'], defaultId: 'claude' },
      { chosen: ['claude', 'opencode', 'codex'], defaultId: 'claude' },
    ]);
  });

  it('shows an enrolled harness that is gone as missing with its path, unticked', () => {
    const { getByTestId, container } = later([
      harness({ enrolled: true, default: true }),
      harness({
        harness_id: 'opencode',
        name: 'OpenCode',
        enrolled: true,
        found: false,
        path: '/opt/homebrew/bin/opencode',
      }),
    ]);

    const row = container.querySelector('[data-harness="opencode"]');
    expect(row?.textContent).toContain('/opt/homebrew/bin/opencode');
    expect(row?.textContent).toContain('missing: not found any more');
    expect((getByTestId('harness-toggle-opencode') as HTMLInputElement).checked).toBe(false);
  });

  it('locks the default until another harness is the default, with the reason', async () => {
    const { getByTestId, queryByTestId } = later(enrolledRows);

    const claude = getByTestId('harness-toggle-claude') as HTMLInputElement;
    expect(claude.disabled).toBe(true);
    expect(getByTestId('harness-locked-claude').textContent?.trim()).toBe(
      'the default; choose another default first',
    );

    await fireEvent.click(getByTestId('harness-default-opencode'));

    expect(claude.disabled).toBe(false);
    expect(queryByTestId('harness-locked-claude')).toBeNull();
    expect((getByTestId('harness-toggle-opencode') as HTMLInputElement).disabled).toBe(true);
  });

  it('keeps a default that is gone ticked and locked until another harness is the default', async () => {
    const { getByTestId } = later([
      harness({ enrolled: true, default: true, found: false, path: '~/.local/bin/claude' }),
      harness({ harness_id: 'opencode', name: 'OpenCode', enrolled: true }),
    ]);

    const claude = getByTestId('harness-toggle-claude') as HTMLInputElement;
    expect(claude.checked).toBe(true);
    expect(claude.disabled).toBe(true);
    expect(getByTestId('harness-locked-claude').textContent?.trim()).toBe(
      'the default; choose another default first',
    );

    await fireEvent.click(getByTestId('harness-default-opencode'));
    expect(claude.disabled).toBe(false);
    await fireEvent.click(claude);
    expect(claude.checked).toBe(false);
    // Gone and given up: it is kept only once it is found again.
    expect(claude.disabled).toBe(true);
  });

  it('locks a harness that roles use, found or missing, and offers to reassign them', async () => {
    let reassigned = 0;
    const { getByTestId } = later(
      [
        harness({ enrolled: true, default: true }),
        harness({
          harness_id: 'opencode',
          name: 'OpenCode',
          enrolled: true,
          found: false,
          used_by_roles: 6,
        }),
      ],
      { onReassign: () => (reassigned += 1) },
    );

    const opencode = getByTestId('harness-toggle-opencode') as HTMLInputElement;
    expect(opencode.checked).toBe(true);
    expect(opencode.disabled).toBe(true);
    expect(getByTestId('harness-locked-opencode').textContent).toContain(
      'used by 6 roles; reassign them first:',
    );
    await fireEvent.click(getByTestId('harness-reassign-opencode'));
    expect(reassigned).toBe(1);
  });

  it('keeps the first run as it is: every usable harness ticked and none named as new', () => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    const { getByTestId, queryByTestId } = render(HarnessChoice, {
      props: { harnesses: enrolledRows },
    });

    expect((getByTestId('harness-toggle-codex') as HTMLInputElement).checked).toBe(true);
    expect(queryByTestId('harness-new-codex')).toBeNull();
    expect((getByTestId('harness-toggle-claude') as HTMLInputElement).disabled).toBe(false);
  });
});
