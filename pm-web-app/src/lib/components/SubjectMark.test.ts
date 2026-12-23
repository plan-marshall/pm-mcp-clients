import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/svelte';
import SubjectMark from './SubjectMark.svelte';
import { setLocale } from '../i18n';

/**
 * `SubjectMark`: the identity mark of a project or an epic in place of its kind icon, and the kind
 * icon as before for a record that carries no mark (the fallback of the wire contract: no client
 * derives a mark).
 */

const PROJECT = { letters: 'CL', colour: 'indigo' };
const EPIC = { letters: 'RH', colour: 'tone:1' };

describe('SubjectMark', () => {
  it('draws the project mark with its letters as the accessible name, and keeps the kind word', () => {
    setLocale('en');
    const { container } = render(SubjectMark, { props: { kind: 'project', mark: PROJECT } });

    expect(screen.getByRole('img', { name: 'CL' })).toHaveClass('identity-mark');
    expect(container.querySelector('[data-kind="project"][data-identity]')).not.toBeNull();
    expect(container.querySelector('.kind-mark')).toBeNull();
    expect(screen.getByText('project')).toHaveClass('sr-only');
  });

  it('shows the kind word where the place asks for it', () => {
    setLocale('en');
    render(SubjectMark, { props: { kind: 'project', mark: PROJECT, wordHidden: false } });

    expect(screen.getByText('project')).not.toHaveClass('sr-only');
  });

  it('draws the epic mark on its project mark', () => {
    const { container } = render(SubjectMark, {
      props: { kind: 'epic', mark: EPIC, projectMark: PROJECT },
    });
    const mark = screen.getByRole('img', { name: 'RH' });

    expect(mark).toHaveClass('epic-mark');
    expect(mark.getAttribute('style')).toContain('--identity-back-fill: var(--color-id-indigo)');
    expect(mark.getAttribute('style')).toContain('--identity-fill: var(--color-id-indigo-tone-1)');
    expect(container.querySelector('.kind-mark')).toBeNull();
  });

  it('hides the mark from the accessibility tree where the name follows it', () => {
    const { container } = render(SubjectMark, {
      props: { kind: 'project', mark: PROJECT, decorative: true },
    });

    expect(screen.queryByRole('img')).toBeNull();
    expect(container.querySelector('.identity-mark')?.getAttribute('aria-hidden')).toBe('true');
    expect(container.querySelector('.identity-mark')?.getAttribute('title')).toBe('CL');
  });

  it.each([
    ['a project whose record carries no mark', { kind: 'project' as const }],
    [
      'a project whose mark names an unknown colour',
      { kind: 'project' as const, mark: { letters: 'CL', colour: 'teal' } },
    ],
    ['an epic whose record carries no mark', { kind: 'epic' as const, projectMark: PROJECT }],
    ['an epic whose project carries no mark', { kind: 'epic' as const, mark: EPIC }],
  ])('draws the kind icon, and no mark, for %s', (_name, props) => {
    const { container } = render(SubjectMark, { props });

    expect(container.querySelector(`.kind-mark[data-kind="${props.kind}"]`)).not.toBeNull();
    expect(container.querySelector('.identity-mark, .epic-mark')).toBeNull();
    expect(container.querySelector('[data-identity]')).toBeNull();
  });

  it('stands alone without a word, and draws nothing for a record without a mark', () => {
    setLocale('en');
    const marked = render(SubjectMark, { props: { kind: 'project', mark: PROJECT, alone: true } });
    expect(screen.getByRole('img', { name: 'CL' })).toBeInTheDocument();
    expect(screen.queryByText('project')).toBeNull();
    marked.unmount();

    const { container } = render(SubjectMark, { props: { kind: 'project', alone: true } });
    expect(container.querySelector('.kind-mark, .identity-mark')).toBeNull();
  });
});
