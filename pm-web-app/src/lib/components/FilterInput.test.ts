import { describe, it, expect, vi } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent } from '@testing-library/svelte';
import FilterInput from './FilterInput.svelte';
import { styleOf, ruleOf } from '../../test/templateStyle';

describe('FilterInput', () => {
  it('reports what the operator types, under its label, with the count of matches', async () => {
    const onchange = vi.fn();
    render(FilterInput, { value: 'rel', label: 'Filter plans', resultCount: 1, onchange });

    await fireEvent.input(screen.getByLabelText('Filter plans'), { target: { value: 'relay' } });

    expect(onchange).toHaveBeenCalledWith('relay');
    expect(screen.getByTestId('filter-results')).toHaveTextContent('1 match');
  });

  it('names the filter by the label the caller passes and shows no count where it gives none', () => {
    render(FilterInput, { label: 'Filter Decisions', onchange: vi.fn() });

    expect(screen.getByLabelText('Filter Decisions')).toBeInTheDocument();
    expect(screen.getByTestId('filter-results').textContent).toBe('');
    expect(screen.queryByTestId('filter-clear')).toBeNull();
  });

  it.each([
    ['nothing is typed', ''],
    ['only blanks are typed', '   '],
    ['only punctuation is typed, which filters nothing', '...'],
  ])('keeps the live region in the document and empty while %s (WR2-065)', (_case, value) => {
    render(FilterInput, { value, label: 'Filter plans', resultCount: 3, onchange: vi.fn() });

    const region = screen.getByTestId('filter-results');

    expect(region).toHaveAttribute('aria-live', 'polite');
    expect(region.textContent).toBe('');
  });

  it('says the count in the region that was already there once a filter is typed (WR2-065)', async () => {
    const { rerender } = render(FilterInput, {
      value: '',
      label: 'Filter plans',
      resultCount: 3,
      onchange: vi.fn(),
    });
    const region = screen.getByTestId('filter-results');

    await rerender({ value: 'relay', resultCount: 1 });

    expect(screen.getByTestId('filter-results')).toBe(region);
    expect(region).toHaveTextContent('1 match');
  });

  it('takes no room for the empty live region (WR2-065)', () => {
    const style = styleOf(path.resolve(__dirname, './FilterInput.svelte'));

    expect(ruleOf(style, '.filter__results:empty')).toContain('margin-block-start');
  });

  it('hides the cross the browser draws in a search field, so only the app’s own clears (WR2-050)', () => {
    const style = styleOf(path.resolve(__dirname, './FilterInput.svelte'));

    expect(ruleOf(style, '.filter__input::-webkit-search-cancel-button')).toMatch(
      /appearance:\s*none/,
    );
  });

  it('clears a set filter with its button and with Esc, and keeps the focus in the field', async () => {
    const onchange = vi.fn();
    render(FilterInput, { value: 'relay', label: 'Filter plans', onchange });
    const input = screen.getByTestId('filter-input');

    await fireEvent.click(screen.getByRole('button', { name: 'Clear filter' }));
    expect(onchange).toHaveBeenLastCalledWith('');
    expect(input).toHaveFocus();

    onchange.mockClear();
    await fireEvent.keyDown(input, { key: 'a' });
    expect(onchange).not.toHaveBeenCalled();
    await fireEvent.keyDown(input, { key: 'Escape' });
    expect(onchange).toHaveBeenCalledWith('');
  });

  it('takes the focus on / pressed outside a field', async () => {
    render(FilterInput, { label: 'Filter plans', onchange: vi.fn() });

    const pressed = await fireEvent.keyDown(document.body, { key: '/' });

    expect(screen.getByTestId('filter-input')).toHaveFocus();
    expect(pressed).toBe(false);
  });

  it.each([
    ['with a modifier', { key: '/', ctrlKey: true }],
    ['another key', { key: 'f' }],
  ])('leaves the focus where it is for / %s', async (_case, init) => {
    render(FilterInput, { label: 'Filter plans', onchange: vi.fn() });

    await fireEvent.keyDown(document.body, init);

    expect(screen.getByTestId('filter-input')).not.toHaveFocus();
  });

  it.each(['input', 'textarea', 'select'])(
    'lets / reach a %s the operator types in',
    async (tag) => {
      render(FilterInput, { label: 'Filter plans', onchange: vi.fn() });
      const other = document.createElement(tag);
      document.body.appendChild(other);
      other.focus();

      const pressed = await fireEvent.keyDown(other, { key: '/' });

      expect(pressed).toBe(true);
      expect(screen.getByTestId('filter-input')).not.toHaveFocus();
      other.remove();
    },
  );

  it('leaves a / that another handler already took', async () => {
    render(FilterInput, { label: 'Filter plans', onchange: vi.fn() });
    const taken = new KeyboardEvent('keydown', { key: '/', bubbles: true, cancelable: true });
    taken.preventDefault();

    window.dispatchEvent(taken);

    expect(screen.getByTestId('filter-input')).not.toHaveFocus();
  });

  it('draws its input border from --control-border', () => {
    const style = styleOf(path.resolve(__dirname, './FilterInput.svelte'));
    expect(ruleOf(style, '.filter__input')).toContain('var(--control-border)');
  });
});
