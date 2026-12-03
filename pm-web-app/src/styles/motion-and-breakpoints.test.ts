import { describe, it, expect } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { walk } from '../test/textFiles';
import { withoutComments } from '../lib/test/stylesheet';

/**
 * Motion-token and breakpoint guards (D2, D3 / UA-088, UA-089).
 *
 * Scans every non-dev Svelte `<style>` block and `.css` file under `src/` to ensure:
 * 1. no rule uses `transition: all` or `transition-property: all`;
 * 2. Toggle, Button, CheckGroup, and RadioGroup use motion tokens instead of literal `ms`;
 * 3. no `@media` query or `matchMedia(` call uses the stale `max-width: 768px` or
 *    `min-width: 767px` phone boundary.
 */

const SRC_DIR = path.resolve(__dirname, '..');

function isExcludedRelPath(relPath: string): boolean {
  const normalized = relPath.replace(/\\/g, '/');
  return (
    normalized.startsWith('routes/dev/') ||
    normalized.startsWith('lib/dev/') ||
    normalized.startsWith('test/')
  );
}

function collectStyleEntries(): { file: string; css: string }[] {
  const entries: { file: string; css: string }[] = [];
  for (const absPath of walk(SRC_DIR)) {
    const relPath = path.relative(SRC_DIR, absPath).replace(/\\/g, '/');
    if (isExcludedRelPath(relPath)) continue;
    if (!relPath.endsWith('.svelte') && !relPath.endsWith('.css')) continue;

    const raw = fs.readFileSync(absPath, 'utf-8');
    if (relPath.endsWith('.css')) {
      entries.push({ file: relPath, css: withoutComments(raw) });
      continue;
    }

    const styleMatch = /<style[^>]*>([\s\S]*?)<\/style>/i.exec(raw);
    if (styleMatch && styleMatch[1].trim().length > 0) {
      entries.push({ file: relPath, css: withoutComments(styleMatch[1]) });
    }
  }
  return entries;
}

function collectNonTestSourceFiles(): { file: string; content: string }[] {
  const files: { file: string; content: string }[] = [];
  for (const absPath of walk(SRC_DIR)) {
    const relPath = path.relative(SRC_DIR, absPath).replace(/\\/g, '/');
    if (isExcludedRelPath(relPath)) continue;
    if (relPath.endsWith('.test.ts') || relPath.endsWith('.test.js')) continue;
    if (!/\.(svelte|ts|js)$/.test(relPath)) continue;
    files.push({ file: relPath, content: fs.readFileSync(absPath, 'utf-8') });
  }
  return files;
}

describe('motion and breakpoint contracts', () => {
  const styleEntries = collectStyleEntries();
  const sourceFiles = collectNonTestSourceFiles();

  it('scans the full non-dev style surface', () => {
    expect(styleEntries.length).toBeGreaterThanOrEqual(80);
    expect(sourceFiles.length).toBeGreaterThanOrEqual(80);
  });

  it('forbids transition: all and transition-property: all across non-dev styles', () => {
    const offenders: string[] = [];
    const allTransition = /\btransition(?:-property)?\s*:\s*[^;{}]*\ball\b/i;

    for (const { file, css } of styleEntries) {
      if (allTransition.test(css)) {
        offenders.push(file);
      }
    }

    expect(offenders).toEqual([]);
  });

  it('keeps Toggle, Button, CheckGroup, and RadioGroup on motion tokens without literal ms', () => {
    const targets = [
      'lib/components/Toggle.svelte',
      'lib/components/Button.svelte',
      'lib/components/CheckGroup.svelte',
      'lib/components/RadioGroup.svelte',
    ];
    const entryByFile = new Map(styleEntries.map((entry) => [entry.file, entry.css]));

    for (const file of targets) {
      const css = entryByFile.get(file);
      expect(css, `Expected <style> block for ${file}`).toBeDefined();
      expect(css, `${file} must not declare literal ms durations`).not.toMatch(/\b\d+ms\b/i);
      expect(css, `${file} must not use transition: all`).not.toMatch(
        /\btransition(?:-property)?\s*:\s*[^;{}]*\ball\b/i,
      );
    }
  });

  it('forbids stale 768px max-width and 767px min-width boundaries in @media rules', () => {
    const offenders: string[] = [];
    const staleBoundary = /@media[^{}]*\b(?:max-width\s*:\s*768px|min-width\s*:\s*767px)\b/i;

    for (const { file, css } of styleEntries) {
      if (staleBoundary.test(css)) {
        offenders.push(file);
      }
    }

    expect(offenders).toEqual([]);
  });

  it('forbids stale 768px max-width and 767px min-width boundaries in matchMedia() calls', () => {
    const offenders: string[] = [];
    const staleMatchMedia = /matchMedia\s*\([^)]*\b(?:max-width\s*:\s*768px|min-width\s*:\s*767px)\b/i;

    for (const { file, content } of sourceFiles) {
      if (staleMatchMedia.test(content)) {
        offenders.push(file);
      }
    }

    expect(offenders).toEqual([]);
  });
});
