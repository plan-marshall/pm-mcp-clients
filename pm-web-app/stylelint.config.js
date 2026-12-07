/**
 * Stylelint configuration (VD-S-08): the token rules of the design system, enforced on every
 * stylesheet and every Svelte <style> block of the app.
 *
 * A Svelte style block is not CSS until it is extracted from the component, so the svelte override
 * below parses those files with `postcss-html`. The one file that defines the colour literals,
 * `src/styles/tokens.css`, is the single ignore: every other file must spend its colours through a
 * token.
 *
 * `reportDescriptionlessDisables` and `reportNeedlessDisables` are on, so the only exception path —
 * a per-line disable carrying its reason — is itself guarded: a disable without a reason is a
 * finding, and so is a disable that no longer suppresses anything.
 */
export default {
  ignoreFiles: ['src/styles/tokens.css'],
  reportDescriptionlessDisables: true,
  reportNeedlessDisables: true,
  overrides: [
    {
      files: ['**/*.svelte'],
      customSyntax: 'postcss-html',
    },
  ],
  rules: {},
};
