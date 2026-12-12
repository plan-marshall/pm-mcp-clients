import path from 'node:path';
import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/svelte';
import TextField from './TextField.svelte';
import TextFieldElementFixture from '../../test/fixtures/TextFieldElementFixture.svelte';
import { ruleOf, styleOf } from '../../test/templateStyle';
import {
  REMOVED_OUTLINE,
  TRANSPARENT_OUTLINE,
  sourceOf,
  uniqueIdShape,
} from '../../test/fieldContract';

describe('TextField', () => {
  it('renders input with label and links aria-describedby to hint', () => {
    const { container } = render(TextField, {
      props: { label: 'Path of checkout', hint: 'Absolute directory path.', id: 'path-input' },
    });
    const input = container.querySelector('input');
    const label = container.querySelector('label');
    expect(input).toBeInTheDocument();
    expect(label?.textContent).toContain('Path of checkout');
    expect(input?.getAttribute('id')).toBe('path-input');

    const describedBy = input?.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    expect(document.getElementById(describedBy as string)?.textContent).toContain('Absolute directory path.');
    expect(input).not.toHaveAttribute('aria-invalid');
  });

  it('renders optional mark', () => {
    const { container } = render(TextField, {
      props: { label: 'Description', optional: true },
    });
    expect(container.querySelector('label')?.textContent).toContain('(optional)');
  });

  it('sets aria-invalid and aria-describedby to error when invalid', () => {
    const { container } = render(TextField, {
      props: { label: 'Token', error: 'Give a reason.', hint: 'A hint' },
    });
    const input = container.querySelector('input');
    expect(input).toHaveAttribute('aria-invalid', 'true');

    const describedBy = input?.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    expect(document.getElementById(describedBy as string)?.textContent).toContain('Give a reason.');
  });

  it('sets disabled and aria-describedby for disabled reason', () => {
    const { container } = render(TextField, {
      props: { label: 'Path', disabled: true, disabledReason: 'Plan is ended' },
    });
    const input = container.querySelector('input');
    expect(input).toBeDisabled();
    const describedBy = input?.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    expect(document.getElementById(describedBy as string)?.textContent).toContain('Plan is ended');
  });

  it('supports monospace variant for paths, ids and references', () => {
    const { container } = render(TextField, {
      props: { label: 'Path', mono: true },
    });
    const input = container.querySelector('input');
    expect(input).toHaveClass('text-field__input--mono');
  });

  describe('the inline bare form (PLAN-259)', () => {
    it('draws the bare control alone, without the field chrome, under the class the view gives it', () => {
      const { container } = render(TextField, {
        props: {
          inline: true,
          look: 'bare',
          class: 'command-palette__field',
          type: 'search',
          placeholder: 'Find',
        },
      });
      const input = container.querySelector('input');

      expect(container.querySelector('.field')).toBeNull();
      expect(container.querySelector('label')).toBeNull();
      expect([...(input as Element).classList].filter((name) => !name.startsWith('svelte-'))).toEqual([
        'command-palette__field',
      ]);
    });

    it('passes the role and the aria attributes a combobox owns to the input', () => {
      const { container } = render(TextField, {
        props: {
          inline: true,
          look: 'bare',
          type: 'search',
          role: 'combobox',
          'aria-expanded': 'true',
          'aria-autocomplete': 'list',
          'aria-controls': 'command-palette-rows',
          'aria-activedescendant': 'palette-row-1',
          'aria-label': 'Find',
          autocomplete: 'off',
          spellcheck: false,
        },
      });
      const input = container.querySelector('input');

      expect(input).toHaveAttribute('role', 'combobox');
      expect(input).toHaveAttribute('aria-expanded', 'true');
      expect(input).toHaveAttribute('aria-autocomplete', 'list');
      expect(input).toHaveAttribute('aria-controls', 'command-palette-rows');
      expect(input).toHaveAttribute('aria-activedescendant', 'palette-row-1');
      expect(input).toHaveAttribute('aria-label', 'Find');
      expect(input).toHaveAttribute('autocomplete', 'off');
      expect(input).toHaveAttribute('spellcheck', 'false');
    });

    it('hands its element to the caller that must focus it', () => {
      render(TextFieldElementFixture, { props: { label: 'Find', placeholder: 'Find' } });

      expect(screen.getByTestId('bound-element').textContent).toBe('INPUT');
    });

    it('takes a file with its accept and reports the choice through onchange', async () => {
      const onchange = vi.fn();
      const { container } = render(TextField, {
        props: {
          id: 'designer-file',
          label: 'Process file',
          hint: 'Up to the limit.',
          type: 'file',
          accept: '.pmwf,.txt,text/plain',
          testid: 'designer-file-input',
          onchange,
        },
      });
      const input = container.querySelector('input') as HTMLInputElement;

      expect(input.getAttribute('type')).toBe('file');
      expect(input.getAttribute('accept')).toBe('.pmwf,.txt,text/plain');
      expect(input.getAttribute('aria-describedby')).toContain('designer-file-hint');

      const file = new File(['unit: demo'], 'demo.pmwf', { type: 'text/plain' });
      Object.defineProperty(input, 'files', { value: [file], configurable: true });
      await fireEvent.change(input);
      expect(onchange).toHaveBeenCalledOnce();
    });
  });

  describe('focus in forced-colors mode and generated ids', () => {
    const file = path.resolve(__dirname, './TextField.svelte');

    it('uses --control-height and keeps a transparent focus outline beside the focus ring', () => {
      const style = styleOf(file);
      expect(style).toContain('var(--control-height)');
      expect(style).not.toMatch(REMOVED_OUTLINE);
      const focus = ruleOf(style, '.text-field__input:focus');
      expect(focus).toMatch(TRANSPARENT_OUTLINE);
      expect(focus).toContain('box-shadow: var(--focus-ring)');
    });

    it('gives two instances without an id distinct ids of the uniqueId shape', () => {
      const idOf = (label: string) =>
        render(TextField, { props: { label } }).container.querySelector('input')?.id;
      const first = idOf('First');
      const second = idOf('Second');
      expect(first).toMatch(uniqueIdShape('tf'));
      expect(second).toMatch(uniqueIdShape('tf'));
      expect(first).not.toBe(second);
    });

    it('allocates its id without Math.random', () => {
      expect(sourceOf(file)).not.toContain('Math.random');
    });
  });
});
