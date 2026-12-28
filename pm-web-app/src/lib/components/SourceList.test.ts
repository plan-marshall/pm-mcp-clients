import { describe, it, expect } from 'vitest';
import path from 'node:path';
import { fireEvent, render, screen, waitFor } from '@testing-library/svelte';
import SourceList from './SourceList.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import { source } from '../views/startFixtures';

/**
 * `SourceList` (components.adoc § Lists and rows): every source is a flat row with a 1px rule
 * under it, so one source reads apart from the next.
 */

describe('SourceList', () => {
  it('separates every source line with a 1px rule in --color-border', () => {
    render(SourceList, { props: { sources: [source()], offers: [] } });
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'SourceList.svelte'));

    expect(document.querySelector('.source-line')).not.toBeNull();
    expect(screen.getByTestId('source-list')).toBeInTheDocument();
    expect(ruleOf(stylesheet, '.source-line')).toContain(
      'border-block-end: 1px solid var(--color-border)',
    );
  });

  it('draws an untrusted pull request’s paths in the text colour, never the attention colour', async () => {
    render(SourceList, {
      props: {
        sources: [
          source({
            source_id: 'src-pr-1',
            kind: 'pull_request',
            trust: 'untrusted',
            changed_files: [
              {
                path: 'pm-api/src/main/java/A.java',
                additions: 4,
                deletions: 1,
                untrusted: true,
                operator_authored: false,
              },
            ],
          }),
        ],
        offers: [],
      },
    });

    const row = await screen.findByTestId('pr-files-src-pr-1');
    const file = row.querySelector('li.untrusted');
    expect(file).toHaveTextContent('pm-api/src/main/java/A.java');
    // WR2-160: the path is shortened in its middle, so the file name is never the part that is lost.
    expect(file?.querySelector('.path-text__head')).toHaveTextContent('pm-api/src/main/java');
    expect(file?.querySelector('.path-text__name')).toHaveTextContent('/A.java');
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'SourceList.svelte'));
    const rule = ruleOf(stylesheet, '.source-line__files li.untrusted');
    expect(rule).toMatch(/color:\s*var\(--color-text-/);
    expect(rule).not.toContain('--color-attention');
  });
  describe('the add menu and the reasons of the grey acts (PLAN-UI3-6)', () => {
    const offers = [
      { kind: 'description', available: true },
      {
        kind: 'local_changes',
        available: false,
        reason_key: 'start.sources.local_changes_landing',
        reason_args: { landing: 'landing.files' },
      },
    ];

    it('opens the add menu right below its trigger, at the trigger’s inline start (WR2-166)', async () => {
      render(SourceList, { props: { sources: [source()], offers } });
      const stylesheet = stylesheetOf(path.resolve(__dirname, 'SourceList.svelte'));

      await fireEvent.click(screen.getByTestId('source-add-menu'));
      const menu = await screen.findByRole('menu');

      // The menu's host is as wide as the trigger, not as the card, and the menu starts with it.
      expect(ruleOf(stylesheet, '.source-list__add')).toContain('align-self: flex-start');
      await waitFor(() => expect(menu).toHaveAttribute('data-side', 'start'));
      expect(menu.parentElement).toBe(screen.getByTestId('source-add'));
    });

    it('prints Chat’s own reason beside Chat and leaves Continue’s reason to Continue (WR2-161)', () => {
      render(SourceList, { props: { sources: [], offers, chatAvailable: false } });

      const chat = screen.getByTestId('source-chat');
      const reason = chat.nextElementSibling;
      expect(reason).toHaveClass('btn-reason');
      expect(reason).toHaveTextContent(
        'available once a source is stored and every source from outside the machine is screened',
      );
      expect(screen.queryByTestId('source-waits')).toBeNull();
      expect(screen.getByTestId('source-list')).not.toHaveTextContent('waits for 1 source');
    });

    it('shows under the grey "+ Local changes" why, with the landing in plain words and the way to the project’s settings (WR2-173)', async () => {
      render(SourceList, {
        props: { sources: [source()], offers, projectSettingsHref: '/projects/pm-mcp-clients?tab=setup' },
      });

      await fireEvent.click(screen.getByTestId('source-add-menu'));
      const entry = await screen.findByTestId('action-local_changes');
      const reason = document.getElementById(entry.getAttribute('aria-describedby') as string);

      expect(entry).toContainElement(reason);
      expect(reason).toHaveTextContent(
        "Local changes need a landing that commits; this project's landing is Files in the checkout",
      );
      expect(reason).not.toHaveTextContent('landing.files');
      const link = screen.getByRole('menuitem', { name: "Change it in the project's settings" });
      expect(link).toHaveAttribute('href', '/projects/pm-mcp-clients?tab=setup');
      expect(entry.compareDocumentPosition(link) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    });

    it('offers no way to the settings where no kind is refused for the landing', async () => {
      render(SourceList, {
        props: {
          sources: [source()],
          offers: [{ kind: 'description', available: true }],
          projectSettingsHref: '/projects/pm-mcp-clients?tab=setup',
        },
      });

      await fireEvent.click(screen.getByTestId('source-add-menu'));
      await screen.findByRole('menu');

      expect(screen.queryByTestId('source-add-settings')).toBeNull();
    });
  });
});
