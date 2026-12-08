import { describe, it, expect, vi } from 'vitest';
import { render, screen } from '@testing-library/svelte';
import { createRawSnippet } from 'svelte';
import NavLink from './NavLink.svelte';

function textSnippet(text: string) {
  return createRawSnippet(() => ({
    render: () => `<span>${text}</span>`,
  }));
}

describe('NavLink component', () => {
  it('renders an anchor with href, testid, and aria-current', () => {
    render(NavLink, {
      props: {
        href: '/decisions',
        current: 'page',
        testId: 'nav-decisions-btn',
        class: 'nav-rail__item',
        onActivate: vi.fn(),
        children: textSnippet('Decisions'),
      },
    });

    const link = screen.getByRole('link', { name: 'Decisions' });
    expect(link).toHaveAttribute('href', '/decisions');
    expect(link).toHaveAttribute('aria-current', 'page');
    expect(link).toHaveAttribute('data-testid', 'nav-decisions-btn');
    expect(link).toHaveClass('nav-rail__item');
  });

  it('prevents default and activates on unmodified primary click only', () => {
    const onActivate = vi.fn();
    render(NavLink, {
      props: {
        href: '/overview',
        onActivate,
        children: textSnippet('Running work'),
      },
    });

    const link = screen.getByRole('link', { name: 'Running work' });

    for (const init of [
      { ctrlKey: true },
      { metaKey: true },
      { shiftKey: true },
      { altKey: true },
      { button: 1 },
    ]) {
      const event = new MouseEvent('click', { bubbles: true, cancelable: true, ...init });
      link.dispatchEvent(event);
      expect(event.defaultPrevented).toBe(false);
    }
    expect(onActivate).not.toHaveBeenCalled();

    const plain = new MouseEvent('click', { bubbles: true, cancelable: true, button: 0 });
    link.dispatchEvent(plain);
    expect(plain.defaultPrevented).toBe(true);
    expect(onActivate).toHaveBeenCalledTimes(1);
  });

  it('drops unsafe non-app href schemes', () => {
    render(NavLink, {
      props: {
        href: 'https://example.com/phish',
        testId: 'unsafe-nav',
        onActivate: vi.fn(),
        children: textSnippet('Unsafe'),
      },
    });

    expect(screen.getByTestId('unsafe-nav')).not.toHaveAttribute('href');
  });
});
