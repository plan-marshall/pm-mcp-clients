import { describe, it, expect, vi, beforeEach } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { withoutComments } from '../test/stylesheet';
import { render, screen, fireEvent } from '@testing-library/svelte';
import AspectChoice from './AspectChoice.svelte';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

const STORES = [
  { kind: 'file', name: 'the file store', available: true },
  { kind: 'os', name: 'the keychain', available: true, recommended: true },
  { kind: 'vault', name: 'Vault', available: false },
];

const PROVIDERS = [
  { provider: 'github', name: 'GitHub', available: true, variant: 'gh', token_stored: true },
  { provider: 'gitlab', name: 'GitLab', available: false, cause: 'glab not found' },
  { provider: 'sonar', name: 'SonarCloud', available: true },
];

describe('AspectChoice', () => {
  beforeEach(() => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
  });

  describe('store', () => {
    it('preselects the recommended store and names it on the button', () => {
      render(AspectChoice, { kind: 'store', stores: STORES });

      expect(screen.getByRole('radio', { name: 'the keychain' })).toBeChecked();
      expect(screen.getByText('recommended')).toBeVisible();
      expect(screen.getByRole('button', { name: 'Keep the tokens in the keychain' })).toBeVisible();
      for (const store of STORES) {
        const row = screen.getByRole('radio', { name: store.name }).closest('li') as HTMLElement;
        expect(row).toHaveTextContent('Protects a secret against: not reported for this store');
        expect(row).toHaveTextContent('Does not protect against: not reported for this store');
      }
    });

    it('says that the choice holds and that a later change moves the tokens (WR2-203)', () => {
      render(AspectChoice, { kind: 'store', stores: STORES });

      expect(screen.getByTestId('store-screen')).toHaveTextContent(
        'The choice holds until you change it; a change moves the tokens and never leaves a copy behind.',
      );
    });

    it('preselects the first store where none is recommended', () => {
      render(AspectChoice, { kind: 'store', stores: [STORES[0], STORES[2]] });

      expect(screen.getByRole('radio', { name: 'the file store' })).toBeChecked();
    });

    it('records the store the operator chose', async () => {
      const onRecord = vi.fn();
      render(AspectChoice, { kind: 'store', stores: STORES, onRecord });

      await fireEvent.change(screen.getByRole('radio', { name: 'the file store' }));
      await fireEvent.click(
        screen.getByRole('button', { name: 'Keep the tokens in the file store' }),
      );

      expect(onRecord).toHaveBeenCalledWith('file');
    });

    it('falls back to the first available store when an unavailable store is marked recommended', () => {
      render(AspectChoice, {
        kind: 'store',
        stores: [
          { kind: 'os', name: 'the keychain', available: false, recommended: true },
          { kind: 'file', name: 'the file store', available: true },
        ],
      });

      expect(screen.getByRole('radio', { name: 'the file store' })).toBeChecked();
      expect(
        screen.getByRole('button', { name: 'Keep the tokens in the file store' }),
      ).toBeEnabled();
    });

    it('disables an unavailable store of a kind with no unavailability exit', () => {
      render(AspectChoice, { kind: 'store', stores: STORES });

      expect(screen.getByRole('radio', { name: 'Vault' })).toBeDisabled();
      expect(screen.getByRole('radio', { name: 'the keychain' })).toBeEnabled();
    });

    it('keeps an unavailable OS store selectable and recordable as the way into store.unavailable', async () => {
      const onRecord = vi.fn();
      render(AspectChoice, {
        kind: 'store',
        stores: [
          { kind: 'file', name: 'the file store', available: true },
          { kind: 'os', name: 'GNOME Keyring', available: false },
        ],
        onRecord,
      });

      const os = screen.getByRole('radio', { name: 'GNOME Keyring' });
      expect(os).not.toBeDisabled();
      await fireEvent.change(os);
      expect(os).toBeChecked();

      const button = screen.getByTestId('store-record');
      expect(button).toBeEnabled();
      await fireEvent.click(button);
      expect(onRecord).toHaveBeenCalledWith('os');
    });

    it('disables the confirm button while no store is selected', () => {
      render(AspectChoice, {
        kind: 'store',
        stores: [
          { kind: 'os', name: 'the keychain', available: false, recommended: true },
          { kind: 'file', name: 'the file store', available: false },
        ],
      });

      expect(screen.getByRole('radio', { name: 'the keychain' })).not.toBeChecked();
      expect(screen.getByRole('radio', { name: 'the file store' })).not.toBeChecked();
      const recordBtn = screen.getByTestId('store-record');
      expect(recordBtn).toBeDisabled();
      expect(recordBtn).toHaveTextContent('No store available');
    });

    it('shows the generic protection line and no platform claim for a store without its own text', () => {
      render(AspectChoice, {
        kind: 'store',
        stores: [{ kind: 'os', name: 'GNOME Keyring', available: true, recommended: true }],
      });

      const row = screen.getByRole('radio', { name: 'GNOME Keyring' }).closest('li') as HTMLElement;
      expect(row).toHaveTextContent('Protects a secret against: not reported for this store');
      expect(row).toHaveTextContent('Does not protect against: not reported for this store');
      expect(row).not.toHaveTextContent('anything the store itself guarantees');
      expect(row).not.toHaveTextContent('macOS');
      expect(row).not.toHaveTextContent('Secret Service');
      expect(row).not.toHaveTextContent('mode 0600');
    });

    it('shows a store\u2019s own protection text where the state carries one', () => {
      render(AspectChoice, {
        kind: 'store',
        stores: [
          {
            kind: 'os',
            name: 'the keychain',
            available: true,
            protects_against: 'a program you allow in the dialog',
            does_not_protect_against: 'a program you allow in the dialog',
          },
        ],
      });

      const row = screen.getByRole('radio', { name: 'the keychain' }).closest('li') as HTMLElement;
      expect(row).toHaveTextContent('Protects a secret against: a program you allow in the dialog');
      expect(row).toHaveTextContent('Does not protect against: a program you allow in the dialog');
    });

    it('associates both protection statements with each store radio via aria-describedby', () => {
      render(AspectChoice, { kind: 'store', stores: STORES });

      for (const store of STORES) {
        const radio = screen.getByRole('radio', { name: store.name });
        const describedBy = radio.getAttribute('aria-describedby') ?? '';
        const ids = describedBy.split(/\s+/).filter(Boolean);
        expect(ids).toHaveLength(2);
        const texts = ids.map((id) => document.getElementById(id)?.textContent?.trim() ?? '');
        expect(texts[0]).toMatch(/^Protects a secret against:/);
        expect(texts[1]).toMatch(/^Does not protect against:/);
      }
    });

    it('keeps the store the operator chose when the proposal changes', async () => {
      const { rerender } = render(AspectChoice, {
        kind: 'store',
        stores: STORES,
      });
      await fireEvent.change(screen.getByRole('radio', { name: 'the file store' }));
      expect(screen.getByRole('radio', { name: 'the file store' })).toBeChecked();

      await rerender({
        kind: 'store',
        stores: [
          { kind: 'file', name: 'the file store', available: true },
          { kind: 'os', name: 'Secret Service', available: true, recommended: true },
        ],
      });

      expect(screen.getByRole('radio', { name: 'the file store' })).toBeChecked();
      expect(screen.getByTestId('store-record')).toHaveTextContent(
        'Keep the tokens in the file store',
      );
    });

    it('keeps a pending store choice when rerendered with identical rows in a new array', async () => {
      const { rerender } = render(AspectChoice, {
        kind: 'store',
        stores: STORES.map((s) => ({ ...s })),
      });
      await fireEvent.change(screen.getByRole('radio', { name: 'the file store' }));
      expect(screen.getByRole('radio', { name: 'the file store' })).toBeChecked();

      await rerender({
        kind: 'store',
        stores: STORES.map((s) => ({ ...s })),
      });

      expect(screen.getByRole('radio', { name: 'the file store' })).toBeChecked();
      expect(screen.getByTestId('store-record')).toHaveTextContent(
        'Keep the tokens in the file store',
      );
    });

    it('says so when the chosen store is no longer offered', async () => {
      const { rerender, queryByTestId } = render(AspectChoice, {
        kind: 'store',
        stores: STORES.map((s) => ({ ...s })),
      });
      await fireEvent.change(screen.getByRole('radio', { name: 'the file store' }));
      expect(queryByTestId('store-dropped')).toBeNull();

      await rerender({
        kind: 'store',
        stores: [
          { kind: 'os', name: 'the keychain', available: true, recommended: true },
          { kind: 'vault', name: 'Vault', available: false },
        ],
      });

      expect(screen.getByTestId('store-dropped')).toHaveTextContent('the file store');
      expect(screen.getByRole('radio', { name: 'the keychain' })).toBeChecked();
    });

    it('proposes a store that becomes selectable when no store was chosen', async () => {
      const { rerender } = render(AspectChoice, {
        kind: 'store',
        stores: [
          { kind: 'os', name: 'the keychain', available: false },
          { kind: 'file', name: 'the file store', available: false },
        ],
      });
      expect(screen.getByTestId('store-record')).toBeDisabled();

      await rerender({
        kind: 'store',
        stores: [
          { kind: 'os', name: 'the keychain', available: false },
          { kind: 'file', name: 'the file store', available: true },
        ],
      });

      expect(screen.getByRole('radio', { name: 'the file store' })).toBeChecked();
      expect(screen.getByTestId('store-record')).toBeEnabled();
    });

    it('names the chosen store when its availability drops the choice', async () => {
      const { rerender } = render(AspectChoice, {
        kind: 'store',
        stores: [
          { kind: 'file', name: 'the file store', available: true },
          { kind: 'os', name: 'the keychain', available: true },
        ],
      });
      await fireEvent.change(screen.getByRole('radio', { name: 'the file store' }));

      await rerender({
        kind: 'store',
        stores: [
          { kind: 'file', name: 'the file store', available: false },
          { kind: 'os', name: 'the keychain', available: true },
        ],
      });

      expect(screen.getByTestId('store-dropped')).toHaveTextContent('the file store');
      expect(screen.getByRole('radio', { name: 'the keychain' })).toBeChecked();
    });

    it('moves the choice to the proposal when the chosen store is no longer available', async () => {
      const { rerender } = render(AspectChoice, {
        kind: 'store',
        stores: STORES.map((s) => ({ ...s })),
      });
      await fireEvent.change(screen.getByRole('radio', { name: 'the file store' }));
      expect(screen.getByRole('radio', { name: 'the file store' })).toBeChecked();

      await rerender({
        kind: 'store',
        stores: STORES.map((s) => (s.kind === 'file' ? { ...s, available: false } : { ...s })),
      });

      expect(screen.getByRole('radio', { name: 'the keychain' })).toBeChecked();
      expect(screen.getByTestId('store-record')).toHaveTextContent(
        'Keep the tokens in the keychain',
      );
    });
  });

  describe('the shared stylesheet of the choice screens', () => {
    const css = withoutComments(
      fs.readFileSync(path.resolve(__dirname, '../../styles/choice-screen.css'), 'utf-8'),
    );

    /**
     * @param selector one selector, as written
     * @returns the declarations of every rule that names the selector in its list
     */
    function declarationsFor(selector: string): string {
      return [...css.matchAll(/([^{}]+)\{([^}]*)\}/g)]
        .filter(([, selectors]) =>
          selectors
            .split(',')
            .map((one) => one.trim())
            .includes(selector),
        )
        .map(([, , declarations]) => declarations)
        .join('\n');
    }

    it('greys the box and the name of a store that cannot be chosen, and keeps its reason readable (WR2-201)', () => {
      render(AspectChoice, { kind: 'store', stores: STORES });

      const row = screen.getByRole('radio', { name: 'Vault' }).closest('li') as HTMLElement;
      expect(row).toHaveClass('choice-screen__row--disabled');
      // The elements the two dimmed selectors name are the box and the name of this row.
      expect(row.querySelector(':scope > input')).toBe(
        screen.getByRole('radio', { name: 'Vault' }),
      );
      expect(row.querySelector('.choice-screen__row-title')).toHaveTextContent('Vault');
      expect(declarationsFor('.choice-screen__row--disabled > input')).toMatch(/opacity:\s*0\.\d+/);
      expect(declarationsFor('.choice-screen__row--disabled .choice-screen__row-title')).toMatch(
        /opacity:\s*0\.\d+/,
      );
      // The reason is a line of its own, and nothing dims it: neither the row nor its own rule.
      expect(row.querySelector('.choice-screen__row-meta')).toHaveTextContent('not available');
      expect(declarationsFor('.choice-screen__row--disabled')).not.toMatch(/opacity/);
      expect(declarationsFor('.choice-screen__row--disabled .choice-screen__row-meta')).not.toMatch(
        /opacity/,
      );
      expect(declarationsFor('.choice-screen__row-meta')).not.toMatch(/opacity/);
      expect(css).not.toMatch(/\.choice-screen__row--disabled[^{,]*\*/);
    });

    it('takes every weight from the scale (WC-191)', () => {
      const weights = css.match(/font-weight:\s*[^;]+;/g) ?? [];

      expect(weights.length).toBeGreaterThan(0);
      for (const weight of weights) {
        expect(weight).toMatch(/font-weight:\s*var\(--weight-(regular|medium|semibold)\);/);
      }
    });
  });

  describe('the review of the choice (PLAN-UI3-10, onboarding lane)', () => {
    it('prints the one variant of a provider that is not the native one (P11)', () => {
      render(AspectChoice, {
        kind: 'providers',
        providers: [{ provider: 'github', name: 'GitHub', available: true, variants: ['gh'] }],
      });

      const row = screen.getByRole('checkbox', { name: 'GitHub' }).closest('li') as HTMLElement;
      expect(row).toHaveTextContent('gh · available');
      expect(row).not.toHaveTextContent('native only');
      expect(screen.queryByRole('radio')).toBeNull();
    });

    it.each(['store', 'providers'] as const)(
      'keeps the role of a list for the %s rows, which are drawn without markers (P12)',
      (kind) => {
        const { container } = render(AspectChoice, { kind, stores: STORES, providers: PROVIDERS });

        expect(container.querySelector('ul.choice-screen__list')).toHaveAttribute('role', 'list');
      },
    );

    it('says that the present store is not available, and names the act a move (P14)', () => {
      render(AspectChoice, {
        kind: 'store',
        current: 'vault',
        stores: STORES,
      });

      // The store in use cannot be kept: the recommended one is proposed, and that is a move.
      expect(screen.getByRole('radio', { name: 'the keychain' })).toBeChecked();
      expect(screen.getByTestId('store-current-unavailable')).toHaveTextContent(
        'Vault, where the tokens are kept now, is not available. Choosing another store moves the tokens.',
      );
      expect(screen.getByRole('button', { name: 'Move the tokens to the keychain' })).toBeVisible();
      expect(screen.queryByRole('button', { name: /^Keep the tokens/ })).toBeNull();
    });

    it('names the act a move for every store that is not the present one, and keep for the present one (P14)', async () => {
      render(AspectChoice, { kind: 'store', current: 'file', stores: STORES });

      expect(
        screen.getByRole('button', { name: 'Keep the tokens in the file store' }),
      ).toBeVisible();
      expect(screen.queryByTestId('store-current-unavailable')).toBeNull();
      await fireEvent.click(screen.getByRole('radio', { name: 'the keychain' }));

      expect(screen.getByRole('button', { name: 'Move the tokens to the keychain' })).toBeVisible();
    });

    it('keeps the first run\u2019s act where no store is in use yet (P14)', () => {
      render(AspectChoice, { kind: 'store', stores: STORES });

      expect(screen.getByRole('button', { name: 'Keep the tokens in the keychain' })).toBeVisible();
    });
  });

  describe('providers', () => {
    it('shows each provider with its variant, availability, token and cause', () => {
      const { container } = render(AspectChoice, { kind: 'providers', providers: PROVIDERS });

      expect(container.querySelector('[data-provider="github"]')).toHaveTextContent(
        'gh · available · token stored',
      );
      expect(container.querySelector('[data-provider="gitlab"]')).toHaveTextContent(
        'not available · glab not found',
      );
      expect(screen.getByRole('checkbox', { name: 'GitLab' })).toBeDisabled();
    });

    it('selects the available providers and records what the operator left on', async () => {
      const onRecord = vi.fn();
      render(AspectChoice, { kind: 'providers', providers: PROVIDERS, onRecord });
      expect(screen.getByRole('button', { name: 'Use 2 providers' })).toBeVisible();

      await fireEvent.change(screen.getByRole('checkbox', { name: 'SonarCloud' }));
      expect(screen.getByRole('checkbox', { name: 'SonarCloud' })).not.toBeChecked();
      await fireEvent.click(screen.getByRole('button', { name: 'Use 1 provider' }));
      expect(onRecord).toHaveBeenLastCalledWith([{ provider: 'github', variant: 'gh' }]);

      await fireEvent.change(screen.getByRole('checkbox', { name: 'SonarCloud' }));
      await fireEvent.click(screen.getByRole('button', { name: 'Use 2 providers' }));
      expect(onRecord).toHaveBeenLastCalledWith([
        { provider: 'github', variant: 'gh' },
        { provider: 'sonar' },
      ]);
    });

    it('says that a token is missing where the runtime serves it, and nothing where it serves neither (WR2-204)', () => {
      const { container } = render(AspectChoice, {
        kind: 'providers',
        providers: [
          { provider: 'github', name: 'GitHub', available: true, token_stored: true },
          { provider: 'sonar', name: 'SonarCloud', available: true, token_stored: false },
          { provider: 'forgejo', name: 'Forgejo', available: true },
        ],
      });

      expect(container.querySelector('[data-provider="sonar"]')).toHaveTextContent(
        'available · token missing',
      );
      expect(container.querySelector('[data-provider="github"]')).not.toHaveTextContent(
        'token missing',
      );
      const forgejo = container.querySelector('[data-provider="forgejo"]');
      expect(forgejo).not.toHaveTextContent('token missing');
      expect(forgejo).not.toHaveTextContent('token stored');
    });

    it('lets the variant of a provider be chosen and records it (WR2-204)', async () => {
      const onRecord = vi.fn();
      render(AspectChoice, {
        kind: 'providers',
        providers: [
          {
            provider: 'github',
            name: 'GitHub',
            available: true,
            variant: 'gh',
            variants: ['native', 'gh'],
          },
          { provider: 'sonar', name: 'SonarCloud', available: true, variants: ['native'] },
        ],
        onRecord,
      });

      const variants = screen.getByRole('radiogroup', { name: 'GitHub: variant' });
      expect(variants).toBeVisible();
      expect(screen.getByRole('radio', { name: 'GitHub: gh' })).toBeChecked();
      // One variant is no choice: it is said, not asked.
      expect(screen.queryByRole('radiogroup', { name: 'SonarCloud: variant' })).toBeNull();
      expect(screen.getByRole('checkbox', { name: 'SonarCloud' }).closest('li')).toHaveTextContent(
        'native only',
      );

      await fireEvent.click(screen.getByRole('radio', { name: 'GitHub: native' }));
      await fireEvent.click(screen.getByTestId('providers-record'));

      expect(onRecord).toHaveBeenLastCalledWith([
        { provider: 'github', variant: 'native' },
        { provider: 'sonar', variant: 'native' },
      ]);
    });

    it('says that the choice is the default of every project (WR2-204)', () => {
      render(AspectChoice, { kind: 'providers', providers: PROVIDERS });

      expect(screen.getByTestId('providers-screen')).toHaveTextContent(
        "These are the defaults for every project; a project's setup and a single plan can override them.",
      );
    });

    it('proposes a provider that becomes available', async () => {
      const { rerender } = render(AspectChoice, {
        kind: 'providers',
        providers: [
          { provider: 'github', name: 'GitHub', available: true },
          { provider: 'gitlab', name: 'GitLab', available: false },
        ],
      });

      await rerender({
        kind: 'providers',
        providers: [
          { provider: 'github', name: 'GitHub', available: true },
          { provider: 'gitlab', name: 'GitLab', available: true },
        ],
      });

      expect(screen.getByRole('checkbox', { name: 'GitLab' })).toBeChecked();
      expect(screen.getByRole('button', { name: 'Use 2 providers' })).toBeVisible();
    });

    it('does not tick a provider that becomes available in a later run that did not choose it', async () => {
      const { rerender } = render(AspectChoice, {
        kind: 'providers',
        chosen: [],
        providers: [
          { provider: 'github', name: 'GitHub', available: true },
          { provider: 'gitlab', name: 'GitLab', available: false },
        ],
      });

      await rerender({
        kind: 'providers',
        chosen: [],
        providers: [
          { provider: 'github', name: 'GitHub', available: true },
          { provider: 'gitlab', name: 'GitLab', available: true },
        ],
      });

      // The machine uses no provider: one that turns up is offered, never chosen for the person.
      expect(screen.getByRole('checkbox', { name: 'GitLab' })).not.toBeChecked();
      expect(screen.getByRole('checkbox', { name: 'GitHub' })).not.toBeChecked();
    });

    it('drops a chosen variant the provider no longer offers', async () => {
      const onRecord = vi.fn();
      const { rerender } = render(AspectChoice, {
        kind: 'providers',
        providers: [
          {
            provider: 'github',
            name: 'GitHub',
            available: true,
            variant: 'native',
            variants: ['native', 'gh'],
          },
        ],
        onRecord,
      });
      await fireEvent.click(screen.getByRole('radio', { name: 'GitHub: gh' }));

      await rerender({
        kind: 'providers',
        providers: [
          {
            provider: 'github',
            name: 'GitHub',
            available: true,
            variant: 'native',
            variants: ['native'],
          },
        ],
        onRecord,
      });
      await fireEvent.click(screen.getByTestId('providers-record'));

      expect(onRecord).toHaveBeenLastCalledWith([{ provider: 'github', variant: 'native' }]);
    });

    it('keeps the operator\u2019s ticks when the proposal changes', async () => {
      const { rerender } = render(AspectChoice, {
        kind: 'providers',
        providers: PROVIDERS,
      });

      await fireEvent.change(screen.getByRole('checkbox', { name: 'SonarCloud' }));
      expect(screen.getByRole('checkbox', { name: 'SonarCloud' })).not.toBeChecked();

      await rerender({
        kind: 'providers',
        providers: [...PROVIDERS, { provider: 'forgejo', name: 'Forgejo', available: true }],
      });

      expect(screen.getByRole('checkbox', { name: 'SonarCloud' })).not.toBeChecked();
      expect(screen.getByRole('checkbox', { name: 'Forgejo' })).toBeChecked();
      expect(screen.getByRole('button', { name: 'Use 2 providers' })).toBeVisible();
    });

    it('keeps pending provider selections when rerendered with identical rows in a new array', async () => {
      const { rerender } = render(AspectChoice, {
        kind: 'providers',
        providers: PROVIDERS.map((p) => ({ ...p })),
      });

      await fireEvent.change(screen.getByRole('checkbox', { name: 'SonarCloud' }));
      expect(screen.getByRole('checkbox', { name: 'SonarCloud' })).not.toBeChecked();

      await rerender({
        kind: 'providers',
        providers: PROVIDERS.map((p) => ({ ...p })),
      });

      expect(screen.getByRole('checkbox', { name: 'SonarCloud' })).not.toBeChecked();
      expect(screen.getByRole('button', { name: 'Use 1 provider' })).toBeVisible();
    });

    it('says so when a provider the operator unticked is no longer offered', async () => {
      const { rerender } = render(AspectChoice, {
        kind: 'providers',
        providers: PROVIDERS,
      });

      await fireEvent.change(screen.getByRole('checkbox', { name: 'SonarCloud' }));

      await rerender({
        kind: 'providers',
        providers: [PROVIDERS[0], PROVIDERS[1]],
      });

      expect(screen.getByTestId('providers-dropped')).toHaveTextContent('SonarCloud');
      expect(screen.getByRole('button', { name: 'Use 1 provider' })).toBeVisible();
    });
  });
});

describe('AspectChoice in a later run', () => {
  beforeEach(() => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
  });

  it('keeps a provider in use that is not available now, and sends it with the others', async () => {
    const onRecord = vi.fn();
    render(AspectChoice, {
      kind: 'providers',
      providers: PROVIDERS,
      chosen: ['github', 'gitlab'],
      onRecord,
    });

    const gitlab = screen.getByRole('checkbox', { name: 'GitLab' });
    expect(gitlab).toBeChecked();
    expect(gitlab).toBeEnabled();
    expect(gitlab.closest('li')).toHaveTextContent('not available');

    await fireEvent.click(screen.getByTestId('providers-record'));

    expect(onRecord).toHaveBeenCalledWith([
      { provider: 'github', variant: 'gh' },
      { provider: 'gitlab' },
    ]);
  });

  it('keeps a provider in use whose check fails while the screen is open', async () => {
    const onRecord = vi.fn();
    const { rerender } = render(AspectChoice, {
      kind: 'providers',
      providers: PROVIDERS,
      chosen: ['github', 'sonar'],
      onRecord,
    });

    await rerender({
      providers: PROVIDERS.map((row) =>
        row.provider === 'sonar' ? { ...row, available: false } : row,
      ),
    });
    await fireEvent.click(screen.getByTestId('providers-record'));

    expect(screen.getByRole('checkbox', { name: 'SonarCloud' })).toBeChecked();
    expect(onRecord).toHaveBeenCalledWith([
      { provider: 'github', variant: 'gh' },
      { provider: 'sonar' },
    ]);
  });

  it('leaves a provider in use unticked that the operator took out before its check passed', async () => {
    const { rerender } = render(AspectChoice, {
      kind: 'providers',
      providers: PROVIDERS,
      chosen: ['github', 'gitlab'],
    });
    await fireEvent.click(screen.getByRole('checkbox', { name: 'GitLab' }));
    expect(screen.getByRole('checkbox', { name: 'GitLab' })).not.toBeChecked();

    await rerender({
      providers: PROVIDERS.map((row) =>
        row.provider === 'gitlab' ? { ...row, available: true } : row,
      ),
    });

    // The row could be unticked before: that its check passes now proposes nothing.
    expect(screen.getByRole('checkbox', { name: 'GitLab' })).not.toBeChecked();
    expect(screen.getByRole('checkbox', { name: 'GitHub' })).toBeChecked();
  });

  it('takes a provider in use out only where the operator unticks it', async () => {
    const onRecord = vi.fn();
    render(AspectChoice, {
      kind: 'providers',
      providers: PROVIDERS,
      chosen: ['github', 'gitlab'],
      onRecord,
    });

    await fireEvent.click(screen.getByRole('checkbox', { name: 'GitLab' }));
    await fireEvent.click(screen.getByTestId('providers-record'));

    expect(onRecord).toHaveBeenCalledWith([{ provider: 'github', variant: 'gh' }]);
  });

  it('keeps and names a provider in use that no row names, and sends it with the others', async () => {
    const onRecord = vi.fn();
    render(AspectChoice, {
      kind: 'providers',
      providers: PROVIDERS,
      chosen: ['github', 'forgejo'],
      onRecord,
    });

    const forgejo = screen.getByRole('checkbox', { name: 'forgejo' });
    expect(forgejo).toBeChecked();
    expect(forgejo.closest('li')).toHaveTextContent('forgejo');

    await fireEvent.click(screen.getByTestId('providers-record'));

    expect(onRecord).toHaveBeenCalledWith([
      { provider: 'github', variant: 'gh' },
      { provider: 'forgejo' },
    ]);
  });

  it('does not offer an OS store that is not available where the state has no way to it', () => {
    render(AspectChoice, {
      kind: 'store',
      stores: [
        { kind: 'file', name: 'the file store', available: true },
        { kind: 'os', name: 'the keychain', available: false },
      ],
      current: 'file',
      unavailableOffered: false,
    });

    const keychain = screen.getByRole('radio', { name: 'the keychain' });
    expect(keychain).toBeDisabled();
    expect(keychain.closest('li')).toHaveTextContent('not available');
  });
});
