/**
 * The one rule for a list of the setup's screens that is drawn without markers.
 *
 * `list-style: none` takes the list semantics away in Safari with VoiceOver, and the role is what
 * keeps the grouping announced. It is spread onto the element (`{...listRole}`) rather than
 * written as an attribute, because the compiler rejects a role it reads as redundant.
 */
export const listRole: Readonly<Record<string, string>> = { role: 'list' };
