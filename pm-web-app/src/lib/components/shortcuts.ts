/**
 * The single keyboard shortcut registry for the web app (`doc/design/web-app/keyboard.adoc`).
 *
 * Rules enforced here:
 * - One window `keydown` listener per scope (`dialog`, `sheet`, `lens`, `global`).
 * - Priority is always `dialog` (capture) > `sheet` > `lens` > `global`, regardless of mount order.
 * - No binding fires in a text field (`input`, `textarea`, `select`, `contenteditable`) unless it
 *   carries `Cmd` or `Ctrl`; an `Alt`-only binding never fires in a text field (macOS `Option`
 *   composes characters).
 * - Single-character bindings (and sequences starting with one) follow WCAG 2.1 SC 2.1.4: they can
 *   be switched off globally, which stops them firing and hides both hint and `aria-keyshortcuts`.
 * - Browser and OS reserved combinations are refused at registration time.
 * - Modified letter keys match physical `event.code` (`KeyK`, `KeyO`), so non-Latin layouts work.
 * - A disabled act's binding moves focus to its control instead of running its handler.
 */

import { untrack } from 'svelte';
import { derived, get, writable, type Readable } from 'svelte/store';

/** The scope order from highest to lowest dispatch priority. */
export const SCOPE_PRIORITY = ['dialog', 'sheet', 'lens', 'global'] as const;

/** A keyboard shortcut scope. */
export type ShortcutScope = (typeof SCOPE_PRIORITY)[number];

/** One registered keyboard shortcut binding. */
export interface ShortcutBinding {
  /** Stable identifier used by controls and tests to look up this binding. */
  id: string;
  /** The scope this binding belongs to. */
  scope: ShortcutScope;
  /** Canonical key descriptor, e.g. `Mod+K`, `Mod+Enter`, `Alt+O`, `/`, `?`, `Escape`, `g 1`. */
  keys: string;
  /** Catalogue key for the binding's label in the help dialog and command palette. */
  labelKey: string;
  /** Arguments interpolated into `labelKey`, when the label takes placeholders. */
  labelArgs?: Record<string, string | number>;
  /** Action invoked when the shortcut matches and is enabled. */
  handler: (event: KeyboardEvent) => void;
  /**
   * Whether a `dialog` binding stands for an open dialog, which keeps the page's other shortcuts from
   * firing; the default. `false` leaves the others alone and takes its own key before the dialogs that
   * were open when it was registered, which stand around it; a dialog opened since is on top and wins.
   */
  modal?: boolean;
  /** Optional guard predicate; when false the binding is skipped for this event. */
  when?: () => boolean;
  /** Optional event-aware guard predicate; when false the binding is skipped without preventing default. */
  whenEvent?: (event: KeyboardEvent) => boolean;
  /** Optional target element: if disabled or `aria-disabled="true"`, focus moves there instead. */
  element?: () => HTMLElement | null;
  /** Optional override for SC 2.1.4 single-key classification. */
  singleKey?: boolean;
  /** Whether a single-key binding may match even when `Shift` is pressed (e.g. `?` on US/DE). */
  allowShift?: boolean;
}

/** What a control renders for a shortcut binding. */
export interface ShortcutDisplay {
  /** Platform-formatted visible hint (`⌘K` on macOS, `Ctrl+K` elsewhere). */
  hint: string;
  /** Platform-independent WAI-ARIA 1.2 `aria-keyshortcuts` value. */
  ariaKeyShortcuts: string;
}

interface ParsedStep {
  ctrl: boolean;
  meta: boolean;
  mod: boolean;
  alt: boolean;
  shift: boolean;
  key: string;
  /** Physical key code for modified ASCII letters (`KeyK`, `KeyO`). */
  code: string | null;
}

interface InternalEntry {
  binding: ShortcutBinding;
  steps: ParsedStep[];
  singleKey: boolean;
  order: number;
  /** The dialogs that were open when a binding with `modal: false` was registered. */
  dialogsAround: ReadonlySet<InternalEntry>;
}

const SEQUENCE_TIMEOUT_MS = 1500;

/**
 * Browser and operating-system reserved combinations refused by `registerShortcut`
 * (`doc/design/web-app/keyboard.adoc#reserved`).
 */
const RESERVED_COMBOS = new Set<string>([
  'mod+n',
  'mod+t',
  'mod+w',
  'mod+l',
  'mod+r',
  'mod+f',
  'mod+s',
  'mod+q',
  'mod+h',
  'mod+m',
  'mod+p',
  'mod+c',
  'mod+v',
  'mod+x',
  'mod+a',
  'mod+z',
  'mod+g',
  'mod+j',
  'mod+shift+t',
  'mod+shift+i',
  'mod+shift+n',
  'mod++',
  'mod+-',
  'mod+0',
  'mod+tab',
  'meta+[',
  'meta+]',
  'alt+arrowleft',
  'alt+arrowright',
  'ctrl+n',
  'ctrl+t',
  'ctrl+w',
  'ctrl+l',
  'ctrl+r',
  'ctrl+f',
  'ctrl+s',
  'ctrl+q',
  'ctrl+h',
  'ctrl+m',
  'ctrl+p',
  'ctrl+c',
  'ctrl+v',
  'ctrl+x',
  'ctrl+a',
  'ctrl+z',
  'ctrl+g',
  'ctrl+j',
  'ctrl+shift+t',
  'ctrl+shift+i',
  'ctrl+shift+n',
  'ctrl++',
  'ctrl+-',
  'ctrl+0',
  'ctrl+tab',
  'meta+n',
  'meta+t',
  'meta+w',
  'meta+l',
  'meta+r',
  'meta+f',
  'meta+s',
  'meta+q',
  'meta+h',
  'meta+m',
  'meta+p',
  'meta+c',
  'meta+v',
  'meta+x',
  'meta+a',
  'meta+z',
  'meta+g',
  'meta+j',
  'meta+shift+t',
  'meta+shift+i',
  'meta+shift+n',
  'meta++',
  'meta+-',
  'meta+0',
  'meta+tab',
]);

const MODIFIER_NAMES = new Set(['ctrl', 'control', 'meta', 'cmd', 'command', 'mod', 'alt', 'opt', 'option', 'shift']);

const KEY_HINT_SYMBOLS: Record<string, string> = {
  Escape: 'Esc',
  ArrowLeft: '←',
  ArrowRight: '→',
  ArrowUp: '↑',
  ArrowDown: '↓',
};

const entries: InternalEntry[] = [];
const scopeListeners = new Map<ShortcutScope, (event: KeyboardEvent) => void>();
let registrationCounter = 0;
/** The prefix of a sequence that waits for its second key, with the moment it was typed. */
let pendingSequence: { key: string; timestamp: number } | null = null;
/**
 * The events that typed a prefix. Every scope's listener sees such an event after it was taken, and
 * none of them may read it as the next key; the set holds no event that is otherwise let go.
 */
const prefixEvents = new WeakSet<KeyboardEvent>();

/** Reactive store of whether single-key shortcuts (WCAG 2.1 SC 2.1.4) are enabled. */
export const singleKeyShortcutsEnabled = writable<boolean>(true);

const registryVersion = writable<number>(0);

/** Reactive snapshot of all registered shortcut bindings. */
export const shortcutsStore: Readable<ShortcutBinding[]> = derived(registryVersion, () =>
  entries.map((entry) => entry.binding),
);

function notifyRegistryChanged(): void {
  registryVersion.update((n) => n + 1);
}

/**
 * Updates the SC 2.1.4 single-key shortcuts setting and clears any pending sequence when turned off.
 *
 * @param enabled whether single-key shortcuts and sequences starting with one are active
 */
export function setSingleKeyShortcutsEnabled(enabled: boolean): void {
  singleKeyShortcutsEnabled.set(enabled);
  if (!enabled) {
    resetSequenceState();
  }
}

/**
 * Clears any pending multi-key sequence prefix (e.g. `g` waiting for a digit).
 */
export function resetSequenceState(): void {
  pendingSequence = null;
}

/**
 * @returns whether the current platform uses macOS key symbols (`⌘`, `⌥`)
 */
export function isMacPlatform(): boolean {
  if (typeof navigator === 'undefined') {
    return false;
  }
  const nav = navigator as Navigator & { userAgentData?: { platform?: string } };
  const platform = nav.userAgentData?.platform ?? nav.platform ?? nav.userAgent ?? '';
  return /mac|iphone|ipad|ipod/i.test(platform);
}

/**
 * Splits a single chord token (such as `Mod+K` or `Ctrl+ArrowLeft`) into modifiers and key.
 *
 * @param chord the chord string
 * @returns parsed modifiers and key
 */
function parseChord(chord: string): ParsedStep {
  const trimmed = chord.trim();
  if (trimmed === '+') {
    return { ctrl: false, meta: false, mod: false, alt: false, shift: false, key: '+', code: null };
  }
  const rawParts = trimmed.split('+');
  let keyPart = '';
  let modParts: string[] = [];
  if (trimmed.endsWith('++')) {
    keyPart = '+';
    modParts = rawParts.slice(0, -2);
  } else {
    keyPart = rawParts.at(-1) ?? '';
    modParts = rawParts.slice(0, -1);
  }
  let ctrl = false;
  let meta = false;
  let mod = false;
  let alt = false;
  let shift = false;
  for (const part of modParts) {
    const lower = part.toLowerCase();
    if (lower === 'mod') mod = true;
    else if (lower === 'ctrl' || lower === 'control') ctrl = true;
    else if (lower === 'meta' || lower === 'cmd' || lower === 'command') meta = true;
    else if (lower === 'alt' || lower === 'opt' || lower === 'option') alt = true;
    else if (lower === 'shift') shift = true;
  }
  const hasModifier = ctrl || meta || mod || alt;
  const isAsciiLetter = /^[a-zA-Z]$/.test(keyPart);
  const code = hasModifier && isAsciiLetter ? `Key${keyPart.toUpperCase()}` : null;
  const key = keyPart === 'Esc' ? 'Escape' : keyPart;
  return { ctrl, meta, mod, alt, shift, key, code };
}

/**
 * Splits a shortcut key descriptor (single chord or space-separated sequence) into steps.
 *
 * @param keys the descriptor string
 * @returns parsed steps
 */
function parseKeys(keys: string): ParsedStep[] {
  return keys
    .trim()
    .split(/\s+/)
    .filter((token) => token.length > 0)
    .map(parseChord);
}

/**
 * Produces a normalized lower-case key string for reserved-combination checks.
 *
 * @param chord one chord token
 * @returns normalized string such as `mod+shift+t`
 */
function normalizeChordForReserved(chord: string): string {
  const step = parseChord(chord);
  const parts: string[] = [];
  if (step.mod) parts.push('mod');
  if (step.ctrl) parts.push('ctrl');
  if (step.meta) parts.push('meta');
  if (step.alt) parts.push('alt');
  if (step.shift) parts.push('shift');
  parts.push(step.key.toLowerCase());
  return parts.join('+');
}

/**
 * @param token one chord token
 * @returns whether `token` matches a reserved combination directly or via `Mod` expansion
 */
function isStepReserved(token: string): boolean {
  const step = parseChord(token);
  const normalized = normalizeChordForReserved(token);
  if (RESERVED_COMBOS.has(normalized) || RESERVED_COMBOS.has(token.toLowerCase())) {
    return true;
  }
  if (!step.mod) {
    return false;
  }
  const rest: string[] = [];
  if (step.alt) rest.push('alt');
  if (step.shift) rest.push('shift');
  rest.push(step.key.toLowerCase());
  const suffix = rest.join('+');
  return RESERVED_COMBOS.has(`ctrl+${suffix}`) || RESERVED_COMBOS.has(`meta+${suffix}`);
}

/**
 * @param keys shortcut descriptor string
 * @returns whether any step in `keys` is a browser or OS reserved combination
 */
export function isReservedCombination(keys: string): boolean {
  const tokens = keys
    .trim()
    .split(/\s+/)
    .filter((token) => token.length > 0);
  return tokens.some(isStepReserved);
}

/**
 * @param keys shortcut descriptor string
 * @returns whether the binding is a single printable character or a sequence starting with one
 */
export function isSingleKeyShortcut(keys: string): boolean {
  const steps = parseKeys(keys);
  const first = steps[0];
  if (!first) {
    return false;
  }
  if (first.mod || first.ctrl || first.meta || first.alt) {
    return false;
  }
  return first.key.length === 1 && !MODIFIER_NAMES.has(first.key.toLowerCase());
}

const NON_TEXT_INPUT_TYPES = new Set(['radio', 'checkbox', 'button', 'submit', 'reset']);

/**
 * @param target an event target
 * @returns whether the target takes typed text (`input`, `textarea`, `select`, `contenteditable`)
 */
export function isTextEntryTarget(target: EventTarget | null): boolean {
  if (!(target instanceof HTMLElement)) {
    return false;
  }
  const tag = target.tagName;
  if (tag === 'INPUT') {
    const inputType = ((target as HTMLInputElement).type || 'text').toLowerCase();
    return !NON_TEXT_INPUT_TYPES.has(inputType);
  }
  return (
    tag === 'TEXTAREA' ||
    tag === 'SELECT' ||
    target.isContentEditable ||
    target.getAttribute('contenteditable') === 'true'
  );
}

function formatModifierTokens(step: ParsedStep, mac: boolean): string[] {
  const tokens: string[] = [];
  if (step.mod) tokens.push(mac ? '⌘' : 'Ctrl');
  if (step.ctrl) tokens.push(mac ? '⌃' : 'Ctrl');
  if (step.meta) tokens.push(mac ? '⌘' : 'Meta');
  if (step.alt) tokens.push(mac ? '⌥' : 'Alt');
  if (step.shift) tokens.push(mac ? '⇧' : 'Shift');
  return tokens;
}

function formatKeyLabel(key: string, hasModifiers: boolean): string {
  const symbol = KEY_HINT_SYMBOLS[key];
  if (symbol !== undefined) {
    return symbol;
  }
  if (hasModifiers && /^[a-z]$/.test(key)) {
    return key.toUpperCase();
  }
  return key;
}

/**
 * Formats one parsed step for human-readable display.
 *
 * @param step parsed chord
 * @param mac whether to use macOS symbols
 * @returns formatted chord text
 */
function formatStepHint(step: ParsedStep, mac: boolean): string {
  const tokens = formatModifierTokens(step, mac);
  tokens.push(formatKeyLabel(step.key, tokens.length > 0));
  return tokens.join(mac ? '' : '+');
}

/**
 * Formats a shortcut descriptor into a visible hint (`⌘K` on macOS, `Ctrl+K` elsewhere).
 *
 * @param keys canonical descriptor string
 * @param mac optional platform override (defaults to `isMacPlatform()`)
 * @returns formatted hint text
 */
export function formatShortcutHint(keys: string, mac: boolean = isMacPlatform()): string {
  return parseKeys(keys)
    .map((step) => formatStepHint(step, mac))
    .join(' ');
}

/**
 * Formats one parsed step for WAI-ARIA `aria-keyshortcuts`.
 *
 * @param step parsed chord
 * @returns ARIA shortcut token(s)
 */
function formatStepAria(step: ParsedStep): string {
  let keyName = step.key;
  if (step.key === 'Esc') {
    keyName = 'Escape';
  } else if (step.code !== null) {
    keyName = step.key.toUpperCase();
  }
  if (step.mod) {
    const extras: string[] = [];
    if (step.alt) extras.push('Alt');
    if (step.shift) extras.push('Shift');
    const prefixCtrl = ['Control', ...extras, keyName].join('+');
    const prefixMeta = ['Meta', ...extras, keyName].join('+');
    return `${prefixCtrl} ${prefixMeta}`;
  }
  const parts: string[] = [];
  if (step.ctrl) parts.push('Control');
  if (step.meta) parts.push('Meta');
  if (step.alt) parts.push('Alt');
  if (step.shift) parts.push('Shift');
  parts.push(keyName);
  return parts.join('+');
}

/**
 * Formats a shortcut descriptor into a platform-independent `aria-keyshortcuts` value.
 *
 * @param keys canonical descriptor string
 * @returns ARIA keyshortcuts string
 */
export function formatAriaKeyShortcuts(keys: string): string {
  const steps = parseKeys(keys);
  // WAI-ARIA 1.2 spaces separate independent shortcuts, never sequential chords.
  if (steps.length !== 1 || !steps[0]) {
    return '';
  }
  return formatStepAria(steps[0]);
}

/**
 * Looks up display hint and `aria-keyshortcuts` for a registered binding, returning `null` when
 * the binding is missing or suppressed by the single-key shortcuts setting.
 *
 * @param id the binding id
 * @param mac optional platform override
 * @returns display metadata or `null`
 */
export function shortcutDisplayFor(id: string, mac: boolean = isMacPlatform()): ShortcutDisplay | null {
  const entry = entries.find((candidate) => candidate.binding.id === id);
  if (!entry) {
    return null;
  }
  if (entry.singleKey && !get(singleKeyShortcutsEnabled)) {
    return null;
  }
  return {
    hint: formatShortcutHint(entry.binding.keys, mac),
    ariaKeyShortcuts: formatAriaKeyShortcuts(entry.binding.keys),
  };
}

/**
 * Checks whether a single step allows firing in the given event target.
 *
 * @param step parsed chord
 * @param target event target
 * @returns whether firing is allowed
 */
function stepAllowedInTarget(step: ParsedStep, target: EventTarget | null): boolean {
  if (step.key === 'Escape') {
    return true;
  }
  if (!isTextEntryTarget(target)) {
    return true;
  }
  const hasCmdOrCtrl = step.mod || step.ctrl || step.meta;
  // Alt-only never fires in text fields (macOS Option composes characters).
  return hasCmdOrCtrl;
}

/**
 * Whether a step is one bare printable character that is neither a letter nor a digit (`[`, `]`,
 * `/`, `?`): a character many layouts type through a third level.
 *
 * @param step parsed chord
 * @returns whether the layout decides which keys type it
 */
function isBareSymbol(step: ParsedStep): boolean {
  return (
    step.code === null &&
    step.key.length === 1 &&
    !/[a-z0-9]/i.test(step.key) &&
    !(step.mod || step.ctrl || step.meta || step.alt)
  );
}

/**
 * Whether the event's modifiers are those of a character typed through the third level of a
 * layout. On a Mac that is Option alone (`Option+5` is `[` on a German one). Elsewhere it is AltGr,
 * which the browser names (`AltGraph`) or which Windows reports as Ctrl with Alt; the plain Alt key
 * is no third level there, so `Alt+[` stays the browser's or the system's. The command key is never
 * part of it.
 *
 * @param event DOM keyboard event
 * @returns whether Option or AltGr was held and nothing else that binds
 */
function typedThroughThirdLevel(event: KeyboardEvent): boolean {
  if (event.metaKey) return false;
  if (isMacPlatform()) return event.altKey && !event.ctrlKey;
  return event.getModifierState('AltGraph') || (event.ctrlKey && event.altKey);
}

/**
 * @param step a step bound with `Mod`
 * @param event DOM keyboard event
 * @returns whether the event carries the platform's command key and the step's other modifiers
 */
function modModifiersMatch(step: ParsedStep, event: KeyboardEvent): boolean {
  if (!(event.ctrlKey || event.metaKey)) return false;
  if (step.alt !== event.altKey || step.shift !== event.shiftKey) return false;
  // Refuse AltGr (Ctrl+Alt) when Alt is not part of the binding.
  return !(event.ctrlKey && event.altKey && !step.alt);
}

function modifiersMatch(step: ParsedStep, event: KeyboardEvent, allowShift: boolean): boolean {
  if (step.mod) {
    return modModifiersMatch(step, event);
  }
  // A bare symbol is matched by the character the layout produced, so the Option or AltGr that
  // typed it is no modifier of the binding (keyboard.adoc, Rules of the Registry).
  const thirdLevel = isBareSymbol(step) && typedThroughThirdLevel(event);
  if (
    !thirdLevel &&
    (step.ctrl !== event.ctrlKey || step.meta !== event.metaKey || step.alt !== event.altKey)
  ) {
    return false;
  }
  if (step.shift) {
    return event.shiftKey;
  }
  if (!event.shiftKey) {
    return true;
  }
  // Printable punctuation like '?' or '/' requires Shift on US/German layouts.
  return allowShift || (step.key.length === 1 && !/[a-z0-9]/i.test(step.key));
}

function keyMatchesStep(step: ParsedStep, event: KeyboardEvent): boolean {
  if (step.code !== null) {
    // Match physical `event.code` whenever provided (non-Latin layouts); fall back to `event.key`
    // only for synthetic events where `event.code` is empty.
    return (
      event.code === step.code ||
      (event.code === '' && event.key.toLowerCase() === step.key.toLowerCase())
    );
  }
  if (step.key.length === 1) {
    return event.key.toLowerCase() === step.key.toLowerCase();
  }
  return event.key === step.key;
}

/**
 * Matches a keyboard event against a single parsed step.
 *
 * @param step parsed chord
 * @param event DOM keyboard event
 * @param allowShift whether single-key matching tolerates Shift (e.g. `?`, `/`)
 * @returns whether the event matches this step
 */
function eventMatchesStep(step: ParsedStep, event: KeyboardEvent, allowShift: boolean): boolean {
  return modifiersMatch(step, event, allowShift) && keyMatchesStep(step, event);
}

/**
 * Invokes a matching entry's handler, or moves focus to its control when disabled.
 *
 * @param entry matched entry
 * @param event keyboard event
 */
function runEntry(entry: InternalEntry, event: KeyboardEvent): void {
  const control = entry.binding.element?.() ?? null;
  if (control !== null) {
    const isDisabled =
      (control as HTMLButtonElement).disabled === true ||
      control.getAttribute('aria-disabled') === 'true';
    if (isDisabled) {
      event.preventDefault();
      control.focus();
      return;
    }
  }
  entry.binding.handler(event);
}

/**
 * Checks whether an entry is currently eligible to run (single-key setting and `when` guard).
 *
 * @param entry registry entry
 * @returns whether eligible
 */
function isEntryActive(entry: InternalEntry, event?: KeyboardEvent): boolean {
  if (entry.singleKey && !get(singleKeyShortcutsEnabled)) {
    return false;
  }
  if (entry.binding.when && !entry.binding.when()) {
    return false;
  }
  if (event && entry.binding.whenEvent && !entry.binding.whenEvent(event)) {
    return false;
  }
  return true;
}

/**
 * Checks whether a pending sequence matches the given event and executes it when complete.
 *
 * @param scope scope being dispatched
 * @param event keyboard event
 * @param now current timestamp in ms
 * @returns whether the event was consumed by a sequence match or prefix
 */
function tryDispatchSequence(scope: ShortcutScope, event: KeyboardEvent, now: number): boolean {
  const sequenceEntries = entries.filter(
    (entry) => entry.binding.scope === scope && entry.steps.length === 2 && isEntryActive(entry, event),
  );
  if (sequenceEntries.length === 0) {
    return false;
  }
  if (isTextEntryTarget(event.target)) {
    resetSequenceState();
    return false;
  }
  if (pendingSequence !== null) {
    const expired = now - pendingSequence.timestamp > SEQUENCE_TIMEOUT_MS;
    const prefix = pendingSequence.key;
    pendingSequence = null;
    if (event.key === 'Escape') {
      return false;
    }
    if (!expired) {
      const match = sequenceEntries.find(
        (entry) =>
          entry.steps[0]?.key.toLowerCase() === prefix.toLowerCase() &&
          entry.steps[1] !== undefined &&
          eventMatchesStep(entry.steps[1], event, Boolean(entry.binding.allowShift)),
      );
      if (match) {
        event.preventDefault();
        runEntry(match, event);
        return true;
      }
    }
  }
  const hasPrefixMatch = sequenceEntries.some(
    (entry) =>
      entry.steps[0] !== undefined &&
      eventMatchesStep(entry.steps[0], event, Boolean(entry.binding.allowShift)),
  );
  if (hasPrefixMatch) {
    pendingSequence = { key: event.key, timestamp: now };
    prefixEvents.add(event);
    event.preventDefault();
    return true;
  }
  return false;
}

function matchesSingleStep(entry: InternalEntry, event: KeyboardEvent): boolean {
  const step = entry.steps[0];
  if (entry.steps.length !== 1 || !step) {
    return false;
  }
  if (!isEntryActive(entry, event) || !stepAllowedInTarget(step, event.target)) {
    return false;
  }
  return eventMatchesStep(step, event, Boolean(entry.binding.allowShift));
}

/** @returns the bindings that stand for a dialog open now */
function activeDialogEntries(): InternalEntry[] {
  return entries.filter(
    (entry) =>
      entry.binding.scope === 'dialog' && entry.binding.modal !== false && isEntryActive(entry),
  );
}

function hasActiveDialogEntry(): boolean {
  return activeDialogEntries().length > 0;
}

/**
 * Tells a dialog on top of a binding from one around it. The order of registration cannot: a dialog
 * registers when it is mounted, often long before it opens.
 *
 * @param entry a registry entry
 * @returns whether it has `modal: false` and a dialog was opened since it was registered
 */
function isBelowDialog(entry: InternalEntry): boolean {
  return (
    entry.binding.modal === false &&
    activeDialogEntries().some((dialog) => !entry.dialogsAround.has(dialog))
  );
}

/**
 * Returns whether a higher-priority scope than `scope` has an active single-step binding matching
 * the event, so a bubble listener mounted earlier never steals a key from a higher scope.
 *
 * @param scope current scope
 * @param event keyboard event
 * @returns whether a higher-priority scope should handle this event instead
 */
function higherScopeMatches(scope: ShortcutScope, event: KeyboardEvent): boolean {
  const myIndex = SCOPE_PRIORITY.indexOf(scope);
  return entries.some((entry) => {
    const entryIndex = SCOPE_PRIORITY.indexOf(entry.binding.scope);
    return entryIndex >= 0 && entryIndex < myIndex && matchesSingleStep(entry, event);
  });
}

function entriesForScope(scope: ShortcutScope): InternalEntry[] {
  return entries
    .filter((entry) => entry.binding.scope === scope)
    .sort((a, b) => b.order - a.order);
}

function findPendingSequenceMatch(event: KeyboardEvent, now: number): InternalEntry | null {
  if (pendingSequence === null || isTextEntryTarget(event.target) || event.key === 'Escape') {
    return null;
  }
  if (now - pendingSequence.timestamp > SEQUENCE_TIMEOUT_MS) {
    return null;
  }
  const prefix = pendingSequence.key.toLowerCase();
  return (
    entries.find(
      (entry) =>
        entry.binding.scope !== 'dialog' &&
        entry.steps.length === 2 &&
        isEntryActive(entry, event) &&
        entry.steps[0]?.key.toLowerCase() === prefix &&
        entry.steps[1] !== undefined &&
        eventMatchesStep(entry.steps[1], event, Boolean(entry.binding.allowShift)),
    ) ?? null
  );
}

/**
 * Ends a pending sequence when a key other than the one that began it was taken elsewhere: any
 * other key ends the sequence, also one that another scope or a control consumed before this
 * listener saw it. The event that typed the prefix is itself prevented, and is left alone.
 *
 * @param event the keyboard event another handler took
 */
function endSequenceOnForeignKey(event: KeyboardEvent): void {
  if (pendingSequence !== null && !prefixEvents.has(event)) {
    resetSequenceState();
  }
}

/**
 * Dispatches a keyboard event for one scope.
 *
 * @param scope the scope whose listener received the event
 * @param event the DOM keyboard event
 * @returns whether a binding consumed the event
 */
export function dispatchShortcutEvent(scope: ShortcutScope, event: KeyboardEvent): boolean {
  if (event.defaultPrevented || event.isComposing) {
    endSequenceOnForeignKey(event);
    return false;
  }
  if (scope !== 'dialog') {
    if (hasActiveDialogEntry()) {
      resetSequenceState();
      return false;
    }
    const sequenceMatch = findPendingSequenceMatch(event, Date.now());
    if (sequenceMatch) {
      resetSequenceState();
      event.preventDefault();
      runEntry(sequenceMatch, event);
      return true;
    }
    if (higherScopeMatches(scope, event)) {
      endSequenceOnForeignKey(event);
      return false;
    }
  } else if (event.key === 'Escape') {
    resetSequenceState();
  }
  const match = entriesForScope(scope).find(
    (entry) => matchesSingleStep(entry, event) && !isBelowDialog(entry),
  );
  if (match) {
    // Any other key ends a sequence, also one a binding of the same scope takes: the key after it
    // is a key of its own (keyboard.adoc, Rules of the Registry).
    resetSequenceState();
    event.preventDefault();
    runEntry(match, event);
    return true;
  }
  return tryDispatchSequence(scope, event, Date.now());
}

let focusInListener: ((event: FocusEvent) => void) | null = null;

function ensureFocusInListener(): void {
  if (typeof window === 'undefined' || focusInListener !== null) {
    return;
  }
  focusInListener = (event: FocusEvent): void => {
    if (isTextEntryTarget(event.target)) {
      resetSequenceState();
    }
  };
  window.addEventListener('focusin', focusInListener, true);
}

function detachFocusInListenerIfIdle(): void {
  if (typeof window === 'undefined' || focusInListener === null || scopeListeners.size > 0) {
    return;
  }
  window.removeEventListener('focusin', focusInListener, true);
  focusInListener = null;
}

function ensureScopeListener(scope: ShortcutScope): void {
  if (typeof window === 'undefined' || scopeListeners.has(scope)) {
    return;
  }
  const listener = (event: KeyboardEvent): void => {
    dispatchShortcutEvent(scope, event);
  };
  const capture = scope === 'dialog';
  scopeListeners.set(scope, listener);
  window.addEventListener('keydown', listener, capture);
  ensureFocusInListener();
}

function detachScopeListenerIfEmpty(scope: ShortcutScope): void {
  if (typeof window === 'undefined') {
    return;
  }
  const stillUsed = entries.some((entry) => entry.binding.scope === scope);
  if (stillUsed) {
    return;
  }
  const listener = scopeListeners.get(scope);
  if (!listener) {
    return;
  }
  const capture = scope === 'dialog';
  window.removeEventListener('keydown', listener, capture);
  scopeListeners.delete(scope);
  detachFocusInListenerIfIdle();
}

/**
 * Registers a keyboard shortcut binding in its scope and returns its unregister callback.
 * Throws if the binding uses a browser or OS reserved combination.
 *
 * The dialogs around a binding are those open at this moment. An `$effect` that registers one must
 * not depend on them: it would run again when a dialog opens and take it for one around the binding.
 *
 * @param binding shortcut definition
 * @returns cleanup function that removes this binding
 */
export function registerShortcut(binding: ShortcutBinding): () => void {
  if (isReservedCombination(binding.keys)) {
    throw new Error(`Shortcut "${binding.keys}" (${binding.id}) is reserved by the browser or OS.`);
  }
  const steps = parseKeys(binding.keys);
  if (steps.length === 0 || steps.length > 2) {
    throw new Error(`Shortcut "${binding.keys}" (${binding.id}) must have 1 or 2 steps.`);
  }
  const singleKey = binding.singleKey ?? isSingleKeyShortcut(binding.keys);
  const entry: InternalEntry = {
    binding,
    steps,
    singleKey,
    order: ++registrationCounter,
    dialogsAround: new Set(binding.modal === false ? untrack(activeDialogEntries) : []),
  };
  entries.push(entry);
  ensureScopeListener(binding.scope);
  notifyRegistryChanged();
  return () => {
    const idx = entries.indexOf(entry);
    if (idx !== -1) {
      entries.splice(idx, 1);
      detachScopeListenerIfEmpty(binding.scope);
      notifyRegistryChanged();
    }
  };
}

/**
 * Registers multiple shortcut bindings together and returns a single cleanup callback.
 *
 * @param bindings bindings to register
 * @returns cleanup function removing all of them
 */
export function registerShortcuts(bindings: readonly ShortcutBinding[]): () => void {
  const unregisters = bindings.map((binding) => registerShortcut(binding));
  return () => {
    for (const unregister of unregisters) {
      unregister();
    }
  };
}

/**
 * @param scope optional scope filter
 * @returns registered bindings (copies in registration order)
 */
export function getShortcuts(scope?: ShortcutScope): ShortcutBinding[] {
  const filtered = scope ? entries.filter((entry) => entry.binding.scope === scope) : entries;
  return filtered.map((entry) => entry.binding);
}

/**
 * @param id binding id
 * @returns the registered binding, if any
 */
export function getShortcutById(id: string): ShortcutBinding | undefined {
  return entries.find((entry) => entry.binding.id === id)?.binding;
}

/**
 * Removes every registered shortcut and detaches every scope listener (for tests).
 */
export function clearAllShortcuts(): void {
  entries.length = 0;
  for (const scope of SCOPE_PRIORITY) {
    detachScopeListenerIfEmpty(scope);
  }
  resetSequenceState();
  notifyRegistryChanged();
}
