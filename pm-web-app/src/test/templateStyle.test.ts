import { describe, it, expect } from 'vitest';
import { styleRulesOf } from './templateStyle';

/**
 * The shared reader of a stylesheet's rules. A rule that sits inside a media query or a feature
 * query is a rule of the sheet all the same, so it is returned flat: a cap or a border that
 * applies only below a breakpoint would otherwise be missed by a scan that reads the sheet.
 */
describe('templateStyle: styleRulesOf', () => {
  it('reads a rule inside @media and a rule inside @supports', () => {
    const css = [
      '.outer { color: var(--color-text-primary); }',
      '@media (max-width: 60rem) {',
      '  .narrow { border: 1px solid var(--control-border); }',
      '}',
      '@supports (display: grid) {',
      '  .grid { display: grid; }',
      '}',
    ].join('\n');

    const rules = styleRulesOf(css);

    expect(rules.map((rule) => rule.selector)).toEqual(['.outer', '.narrow', '.grid']);
    expect(rules[1].body).toContain('border: 1px solid var(--control-border)');
  });

  it('drops a comment and reads no at-rule as a selector', () => {
    const css = ['/* .commented { color: red; } */', '.kept { color: var(--color-brand); }'].join(
      '\n',
    );

    expect(styleRulesOf(css).map((rule) => rule.selector)).toEqual(['.kept']);
  });

  it('reads the rule that follows a statement at-rule', () => {
    const css = [
      "@import './choice-screen.css';",
      '.after-import { border: 1px solid var(--control-border); }',
    ].join('\n');

    expect(styleRulesOf(css).map((rule) => rule.selector)).toEqual(['.after-import']);
  });

  it('keeps a brace inside a string out of the rule depth', () => {
    const css = [
      '.label::after { content: "{"; color: var(--color-text-primary); }',
      '.after-string { border: 1px solid var(--control-border); }',
    ].join('\n');

    const rules = styleRulesOf(css);

    expect(rules.map((rule) => rule.selector)).toEqual(['.label::after', '.after-string']);
    expect(rules[1].body).toContain('border: 1px solid var(--control-border)');
  });
});
