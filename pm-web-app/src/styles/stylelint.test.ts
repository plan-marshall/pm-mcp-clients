import { describe, it, expect } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import stylelint from 'stylelint';

/**
 * The token rules of VD-S-08, proven rule by rule against the repository's own
 * `stylelint.config.js`.
 *
 * The fixtures are inline strings, never files under `src/`: the static scans of
 * `tokens.test.ts` walk every `.svelte` and `.css` file there, so a fixture written to disk
 * would be read back as app source. `codeFilename` carries the extension the configuration
 * dispatches on, so a `.svelte` fixture is parsed through `postcss-html` exactly as a component
 * is, and a `.css` fixture through the PostCSS parser.
 *
 * The suite runs in the project's default environment rather than the `node` one the tool would
 * prefer: `src/setupTests.ts` is global and clears `sessionStorage` in a `beforeEach`, so a file
 * that opts into `node` fails before its first assertion unless it also defines that browser
 * global. Stylelint's Node API is environment-agnostic and works unchanged under jsdom, so the
 * fixtures stay inline strings instead of temporary files.
 */

const APP_DIR = path.resolve(__dirname, '../..');

/** A stylesheet whose single declared rule carries one declaration, on line 2. */
function cssFixture(declaration: string): string {
  return `.fixture {\n  ${declaration}\n}\n`;
}

/** A component whose single style block carries one declaration, on line 5. */
function svelteFixture(declaration: string): string {
  return `<div class="fixture">x</div>\n\n<style>\n  .fixture {\n    ${declaration}\n  }\n</style>\n`;
}

/** One problem stylelint reported for a fixture. */
interface Finding {
  rule: string;
  line: number;
  text: string;
}

/**
 * @param code the fixture's text
 * @param file a path below the app, whose extension selects the configured syntax
 * @returns the findings the repository configuration reports for the fixture
 */
async function lintFixture(code: string, file: string): Promise<Finding[]> {
  const result = await stylelint.lint({ code, codeFilename: path.join(APP_DIR, file), cwd: APP_DIR });
  const [first] = result.results;
  expect(first.invalidOptionWarnings, `the configuration is valid for ${file}`).toEqual([]);
  return first.warnings.map((warning) => ({
    rule: warning.rule,
    line: warning.line,
    text: warning.text,
  }));
}

describe('stylelint: the token rules', () => {
  describe('a rule of the config finds its violation', () => {
    it.each([
      {
        name: 'raw hex in a stylesheet',
        file: 'src/styles/fixture.css',
        code: cssFixture('color: #ffffff;'),
        rule: 'color-no-hex',
        line: 2,
      },
      {
        name: 'raw hex in a component style block',
        file: 'src/styles/fixture.svelte',
        code: svelteFixture('color: #ffffff;'),
        rule: 'color-no-hex',
        line: 5,
      },
      {
        name: 'a named colour',
        file: 'src/styles/fixture.css',
        code: cssFixture('color: white;'),
        rule: 'color-named',
        line: 2,
      },
      {
        name: 'a colour constructor',
        file: 'src/styles/fixture.css',
        code: cssFixture('background: rgb(0 0 0 / 0.5);'),
        rule: 'function-disallowed-list',
        line: 2,
      },
      {
        name: 'a modern colour constructor',
        file: 'src/styles/fixture.css',
        code: cssFixture('color: oklch(0.7 0.1 200);'),
        rule: 'function-disallowed-list',
        line: 2,
      },
      {
        name: 'a literal inside color-mix()',
        file: 'src/styles/fixture.css',
        code: cssFixture('background: color-mix(in srgb, #ffffff 20%, transparent);'),
        rule: 'color-no-hex',
        line: 2,
      },
      {
        name: 'a v1 token name',
        file: 'src/styles/fixture.css',
        code: cssFixture('color: var(--color-primary);'),
        rule: 'declaration-property-value-disallowed-list',
        line: 2,
      },
      {
        name: 'a v1 token name in a custom property',
        file: 'src/styles/fixture.css',
        code: cssFixture('--legacy: var(--shadow-sm);'),
        rule: 'declaration-property-value-disallowed-list',
        line: 2,
      },
      {
        name: 'a dot token used as text',
        file: 'src/styles/fixture.css',
        code: cssFixture('color: var(--color-attention);'),
        rule: 'declaration-property-value-disallowed-list',
        line: 2,
      },
      {
        name: 'a dot token padded inside var()',
        file: 'src/styles/fixture.css',
        code: cssFixture('color: var( --color-attention );'),
        rule: 'declaration-property-value-disallowed-list',
        line: 2,
      },
      {
        name: 'a dot token with a fallback',
        file: 'src/styles/fixture.css',
        code: cssFixture('color: var(--color-attention, currentColor);'),
        rule: 'declaration-property-value-disallowed-list',
        line: 2,
      },
      {
        name: 'the neutral dot token used as text',
        file: 'src/styles/fixture.css',
        code: cssFixture('color: var(--color-neutral);'),
        rule: 'declaration-property-value-disallowed-list',
        line: 2,
      },
      {
        name: 'a literal duration',
        file: 'src/styles/fixture.css',
        code: cssFixture('transition: background-color 150ms ease;'),
        rule: 'declaration-property-value-disallowed-list',
        line: 2,
      },
      {
        name: 'a literal transition delay',
        file: 'src/styles/fixture.css',
        code: cssFixture('transition-delay: 0.2s;'),
        rule: 'declaration-property-value-disallowed-list',
        line: 2,
      },
    ])('reports $name as $rule on line $line', async ({ code, file, rule, line }) => {
      const findings = await lintFixture(code, file);

      expect(findings.map((finding) => finding.rule)).toEqual([rule]);
      expect(findings[0].line).toBe(line);
    });
  });

  describe('an allowed value is no finding', () => {
    it.each([
      { name: 'the attention text token', declaration: 'color: var(--color-attention-text);' },
      {
        name: 'the attention text token with a fallback',
        declaration: 'color: var(--color-attention-text, currentColor);',
      },
      { name: 'a dot token as a background', declaration: 'background: var(--color-attention);' },
      {
        name: 'color-mix() with token arguments',
        declaration: 'background: color-mix(in srgb, var(--color-brand) 20%, transparent);',
      },
      { name: 'currentColor', declaration: 'color: currentColor;' },
      { name: 'transparent', declaration: 'outline: 2px solid transparent;' },
      { name: 'transition: none', declaration: 'transition: none;' },
      {
        name: 'a transition on the motion tokens',
        declaration: 'transition: background-color var(--duration-fast) var(--ease-standard);',
      },
      { name: 'a zero transition duration', declaration: 'transition: background-color 0s ease;' },
      { name: 'a zero transition delay', declaration: 'transition-delay: 0ms;' },
    ])('accepts $name', async ({ declaration }) => {
      expect(await lintFixture(cssFixture(declaration), 'src/styles/fixture.css')).toEqual([]);
    });
  });

  describe('a disable comment', () => {
    it('is silent when it carries a reason and suppresses a finding', async () => {
      const code = [
        '.fixture {',
        '  /* stylelint-disable-next-line color-no-hex -- the QR card stays white in every theme */',
        '  color: #ffffff;',
        '}',
        '',
      ].join('\n');

      expect(await lintFixture(code, 'src/styles/fixture.css')).toEqual([]);
    });

    it('is a finding when it carries no reason', async () => {
      const code = [
        '.fixture {',
        '  /* stylelint-disable-next-line color-no-hex */',
        '  color: #ffffff;',
        '}',
        '',
      ].join('\n');

      const findings = await lintFixture(code, 'src/styles/fixture.css');

      expect(findings.map((finding) => finding.rule)).toEqual(['--report-descriptionless-disables']);
      expect(findings[0].line).toBe(2);
    });

    it('is a finding when it names no rule, whatever reason it carries', async () => {
      const code = [
        '/* stylelint-disable -- the fixture is a whole file of literals */',
        '.fixture {',
        '  color: #ffffff;',
        '}',
        '',
      ].join('\n');

      const findings = await lintFixture(code, 'src/styles/fixture.css');

      expect(findings.map((finding) => finding.rule)).toEqual(['--report-unscoped-disables']);
    });
  });
});

describe('stylelint: the tree', () => {
  it('ignores the one file that defines the literals', async () => {
    const code = fs.readFileSync(path.join(APP_DIR, 'src/styles/tokens.css'), 'utf8');

    const result = await stylelint.lint({
      code,
      codeFilename: path.join(APP_DIR, 'src/styles/tokens.css'),
      cwd: APP_DIR,
    });

    expect(result.results[0].ignored).toBe(true);
  });

  it.each([
    'src/lib/components/SegmentedControl.svelte',
    'src/lib/components/NodeNarrative.svelte',
    'src/lib/views/CleanupView.svelte',
    'src/lib/views/OverviewView.svelte',
    'src/lib/views/PlanView.svelte',
  ])('finds no literal duration in %s', async (file) => {
    const code = fs.readFileSync(path.join(APP_DIR, file), 'utf8');

    const findings = (await lintFixture(code, file)).filter(
      (finding) => finding.rule === 'declaration-property-value-disallowed-list',
    );

    expect(findings, `${file} animates on the motion tokens`).toEqual([]);
  });
});
