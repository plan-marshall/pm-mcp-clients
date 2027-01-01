/**
 * The registry of the onboarding's screens (UC-P-01, UX-P-08).
 *
 * Every state the onboarding frame can show resolves to one screen here: by its state id, or by
 * the pattern its id follows (`*.consent`, `harness.tokens-*`). The view holds no `{:else}` chain
 * any more — it asks this module which screen to draw, and draws the fallback only for an id no
 * screen claims.
 *
 * The registry is also a build check: `screens.registry.test.ts` reads every state of
 * `pm-mock-runtime`'s `onboarding.json` and fails for a state that resolves to nothing, so a state
 * added to the mock without a screen is a red build, never a generic card in the running app.
 *
 * Two groups are answered by the fallback on purpose, and both are named one id at a time, so a
 * state added to either group is a red build until someone decides what it is:
 *
 * - `entry.*` states have no web screen by the operator's decision of 2026-11-10; the fallback
 *   names the terminal command that shows them (PLAN-64, Operator Decisions);
 * - the states of the settings frame, the decision waits and the pairing page, listed in
 *   `OTHER_FRAME_STATES`. A settings state is drawn by the settings frame: the onboarding view
 *   navigates there (`machine-settings.adoc:65`); the other families are answered by the fallback.
 */

import type { Component } from 'svelte';
import type { OnboardingState, OperatorEnvelope } from '../../api/client';
import './screens.css';

/** The runtime's onboarding state, re-exported for the screens and the tests that read it. */
export type { OnboardingState };

import MissingScreen from './MissingScreen.svelte';
import ModeScreen from './ModeScreen.svelte';
import SummaryScreen from './SummaryScreen.svelte';
import ConsentScreen from './ConsentScreen.svelte';
import CompletedScreen from './CompletedScreen.svelte';
import WorkingScreen from './WorkingScreen.svelte';
import LanguageScreen from './LanguageScreen.svelte';
import HarnessChooseScreen from './HarnessChooseScreen.svelte';
import HarnessBlockedScreen from './HarnessBlockedScreen.svelte';
import HarnessConfirmScreen from './HarnessConfirmScreen.svelte';
import ProbeFailedScreen from './ProbeFailedScreen.svelte';
import HarnessAddScreen from './HarnessAddScreen.svelte';
import HarnessUnknownScreen from './HarnessUnknownScreen.svelte';
import HarnessVerifyScreen from './HarnessVerifyScreen.svelte';
import HarnessNoneScreen from './HarnessNoneScreen.svelte';
import TokensScreen from './TokensScreen.svelte';
import ModelsScreen from './ModelsScreen.svelte';
import RolesScreen from './RolesScreen.svelte';
import StoreMoveScreen from './StoreMoveScreen.svelte';
import StoreScreen from './StoreScreen.svelte';
import ProvidersScreen from './ProvidersScreen.svelte';
import ProvidersFailedScreen from './ProvidersFailedScreen.svelte';
import ProviderTokenScreen from './ProviderTokenScreen.svelte';
import ProvidersVerifiedScreen from './ProvidersVerifiedScreen.svelte';
import AutoResultScreen from './AutoResultScreen.svelte';
import DefaultsScreen from './DefaultsScreen.svelte';
import SpeechScreen from './SpeechScreen.svelte';

/**
 * A link the state offers. A step is taken by naming the link's id on the onboarding's one step
 * resource, so the link's own href is never followed and not kept.
 */
export interface OfferedLink {
  id: string;
  isPrimary: boolean;
}

/**
 * Everything a screen reads and reports.
 *
 * The view owns the runtime conversation — the step calls, the state's fields, the catalogue — and
 * hands it to the screen as one object, so a screen is presentation and never a second client.
 */
export interface OnboardingScreenContext {
  /** The state the runtime reports, or `null` before the first read. */
  state: OnboardingState | null;
  /** The links the state offers, in the runtime's order. */
  links: OfferedLink[];
  /** Whether a step call is in flight. */
  busy: boolean;
  /** The step numbers whose summary the runtime recorded. */
  doneSteps: number[];
  /**
   * Whether the state is of a later run of one aspect from the machine settings: the machine is set
   * up, and the state belongs to one of the steps (`isLaterRunState` of `machineSteps.ts`). The
   * state's id does not say it: a later run stands in the states of the first.
   */
  laterRun: boolean;
  /** The recorded summary of each done step, keyed by step number. */
  summaries: Record<string, string>;
  /** The machine's step numbers, 1-based. */
  machineSteps: number[];
  /**
   * Takes the step a link names. Where the caller answers, it says whether the runtime took the
   * step: `false` for a step it refused, nothing where no step was sent.
   */
  onLink: (id: string, body?: Record<string, unknown>) => void | Promise<boolean | undefined>;
  /** Declines a consent by the link that says no; the view keeps which state was declined. */
  onDecline: (id: string, body?: Record<string, unknown>) => void;
  /**
   * The consent state whose decline was the last act, or `null`: the screen that follows it says
   * that nothing was done.
   */
  declinedConsent: string | null;
  /** Starts the automatic run. */
  onAuto: () => void;
  /** Reads the state again from a state the app cannot draw. */
  onBack: () => void;
  /** Why the last step was refused, in the words the page shows, or none. */
  refusal?: string | null;
  /**
   * Set where a later run from the settings cannot be shown: the step did not open, or the runtime
   * stands in a state no screen of the setup draws. The fallback then says that the step cannot be
   * opened and offers these two ways, where it otherwise names the terminal.
   */
  unopened?: {
    /** Asks for the step again. */
    onRetry: () => void;
    /** Leaves for the settings the Change came from. */
    onSettings: () => void;
    /** Whether the Change found the runtime at work on an earlier one: the card says to wait. */
    working: boolean;
  };
  /** The catalogue key suffix of a step's name. */
  stepKey: (step: number) => string;
  /** A non-empty string field of the state. */
  field: (name: string) => string | undefined;
  /** An array field of the state. */
  arrayField: <T>(name: string) => readonly T[];
  /** The label of a link, from the catalogue. */
  linkLabel: (id: string) => string;
  /**
   * The action a consent's primary button names; `rememberedOnly` says that the screen offers the
   * remembered answer alone, so the one-run answer is not what the act names.
   */
  consentAction: (rememberedOnly?: boolean) => string;
  /**
   * The harness names the view resolves, so a model screen groups a harness the state does not
   * enumerate under the name the scan listed (PLAN-59 D5).
   */
  harnessNames: Record<string, string>;
  /** The first link of the given ids the state offers. */
  linkBy: (...ids: string[]) => OfferedLink | undefined;
}

/** The props every screen takes: the view's context and nothing else. */
export interface ScreenProps {
  view: OnboardingScreenContext;
}

/**
 * The facts of a state, as the parameters of its catalogue text.
 *
 * Only a scalar is a fact of a title: an array and an object are structures the catalogue's
 * placeholders never name, so they are left out rather than stringified into a heading.
 *
 * @param state the state the runtime reports, or `null`
 * @returns the state's scalar fields
 */
function stateFacts(state: OnboardingState | null): Record<string, string | number> {
  const facts: Record<string, string | number> = {};
  if (!state) return facts;
  for (const [name, value] of Object.entries(state)) {
    if (typeof value === 'string' || typeof value === 'number') facts[name] = value;
  }
  // The figures of a record the state reports as finished are facts of its texts too.
  const recorded = (state as { recorded?: unknown }).recorded;
  if (typeof recorded === 'object' && recorded !== null) {
    for (const [name, value] of Object.entries(recorded)) {
      if (typeof value === 'string' || typeof value === 'number') facts[name] = value;
    }
  }
  return facts;
}

/**
 * The states whose title the catalogue keeps under a key that is not their id: the speech role's
 * consent asks for one method on each screen here, where the terminal's walk asks for them under
 * one heading (`onboarding-texts.adoc`, The Speech Role), and the first
 * step asks this client for the language of the models alone, where the terminal asks for both
 * (`onboarding-step-1.adoc`).
 */
const OWN_TITLE_KEYS: Record<string, string> = {
  'roles.speech-consent': 'web.onboard.roles.speech.consent.title',
  'language.choose': 'onboard.language.choose.model_title',
};

/**
 * @param stateId the state's id, as the runtime reports it
 * @returns the catalogue key of the state's title
 */
export function titleKeyOf(stateId: string): string {
  const bare = stateId.startsWith('onboard.') ? stateId.slice('onboard.'.length) : stateId;
  const own = OWN_TITLE_KEYS[bare];
  return own ?? `onboard.${bare}.title`;
}

/** @param text a formatted catalogue text @returns whether it is usable as a heading */
function usableTitle(text: string): boolean {
  return text.trim().length > 0 && !text.includes('{');
}

/** The sentence under the heading of a later run of an aspect: what to do, in the client's words. */
const LATER_RUN_INTRO = 'web.onboard.reconfigure.intro';

/**
 * The heading of a state, and the sentence beneath it.
 *
 * The heading is the catalogue's title of the state (`onboard.<state>.title`), formatted with the
 * state's own facts; where that title is absent or still asks for a value the state does not report
 * (a `{…}` survives the format), the runtime's summary is the heading; and only where that is
 * unusable too (blank, or carrying an unfilled `{…}`) does the catalogue's untitled line stand.
 * This is the terminal's order (`StateDialogue.titleOf`), so both clients share one rule.
 *
 * No sentence of the runtime stands under a heading: the runtime writes its summary in English,
 * whatever language the page speaks, so the sentence beneath is the client's own or none. A later
 * run of an aspect has one, which says that the present values are filled in; a screen that has
 * more to say writes it from the fields the state serves.
 *
 * @param state the state the runtime reports, or `null`
 * @param summaryField the state's `summary` field, when it reports one
 * @param translate the active catalogue's `t`
 * @param carries whether the active catalogue carries a key
 * @param laterRun whether the state is of a later run of an aspect
 * @returns the heading and the sentence to print under it, or `null` for none
 */
export function headingTextsOf(
  state: OnboardingState | null,
  summaryField: string | undefined,
  translate: (key: string, params?: Record<string, string | number>) => string,
  carries: (key: string) => boolean,
  laterRun = false,
): { title: string; summary: string | null } {
  const facts = titleFacts(state);
  const key = titleKeyOf(state?.state ?? '');
  // A later run stands in the states of the first and has a title of its own under each.
  const later = laterRun
    ? laterTitleKeysOf(state).find((candidate) => carries(candidate))
    : undefined;
  let title = later ? translate(later, facts) : '';
  if (!usableTitle(title)) title = carries(key) ? translate(key, facts) : '';
  // A title that asks for a figure the state does not serve has a form without it, in the page's
  // language; the runtime's summary, which is English, stands only where the catalogue has none.
  if (!usableTitle(title) && carries(`${key}${PLAIN_TITLE}`)) {
    title = translate(`${key}${PLAIN_TITLE}`, facts);
  }
  if (!usableTitle(title)) title = summaryField ?? '';
  if (!usableTitle(title)) title = translate('onboard.state.untitled', facts);
  return {
    title,
    summary: laterRun && servesPresentValue(state) ? translate(LATER_RUN_INTRO) : null,
  };
}

/**
 * The keys of a state's title in a later run of its aspect, the first the catalogue carries wins:
 * `onboard.<state>.title_later_proposed` where the roles carry a departure the steward proposed,
 * then `onboard.<state>.title_later`. They hang on the state's id and not on a title the first run
 * keeps elsewhere (`OWN_TITLE_KEYS`): a later run of the language asks for both languages.
 *
 * @param state the state the runtime reports, or `null`
 * @returns the keys to look for, in order
 */
function laterTitleKeysOf(state: OnboardingState | null): string[] {
  const id = state?.state ?? '';
  const base = `onboard.${id.startsWith('onboard.') ? id.slice('onboard.'.length) : id}.title_later`;
  const roles = (state as { roles?: unknown } | null)?.roles;
  const proposed =
    Array.isArray(roles) &&
    roles.some((role) => typeof role === 'object' && role !== null && 'departure' in role);
  return proposed ? [`${base}_proposed`, base] : [base];
}

/** The ending of the key of a title without its figure (`onboard.<state>.title_plain`). */
const PLAIN_TITLE = '_plain';

/**
 * The facts of a title: the state's scalars, and the number of its harnesses where the state lists
 * them and names no number itself (`harness.confirm`).
 *
 * @param state the state the runtime reports, or `null`
 * @returns the parameters of the title
 */
function titleFacts(state: OnboardingState | null): Record<string, string | number> {
  const facts = stateFacts(state);
  const harnesses = (state as { harnesses?: unknown } | null)?.harnesses;
  if (facts.count === undefined && Array.isArray(harnesses) && harnesses.length > 0) {
    facts.count = harnesses.length;
  }
  return facts;
}

/**
 * The members a later run of an aspect serves its present values in, by aspect: the sentence that
 * says the present values are filled in stands only where one of them arrived.
 */
const PRESENT_VALUES: Record<string, readonly string[]> = {
  language: ['interface', 'model'],
  harness: ['default'],
  catalogue: ['models'],
  roles: ['roles'],
  store: ['current'],
  providers: ['use'],
  defaults: ['landing', 'method', 'asking', 'posture'],
};

/**
 * @param state the state the runtime reports, or `null`
 * @returns whether the state serves a present value of its aspect, as a later run does
 */
function servesPresentValue(state: OnboardingState | null): boolean {
  const id = state?.state ?? '';
  const members = PRESENT_VALUES[id.split('.')[0]] ?? [];
  return members.some((name) => {
    const value = (state as Record<string, unknown>)[name];
    return Array.isArray(value)
      ? value.length > 0
      : typeof value === 'string' && value.trim() !== '';
  });
}

/** One rule of the registry: the ids it claims and the screen it draws. */
export interface ScreenRule {
  /** The screen's name, for the registry test and the progress record. */
  id: string;
  /** Whether the rule claims this state. */
  claims: (stateId: string) => boolean;
  /** The screen the rule draws. */
  screen: Component<ScreenProps>;
}

/** States whose two-state suffix the consent pattern owns. */
const CONSENT_ID = /(\.consent|-consent)$/;

/** States the runtime works in, shown with the one working screen. */
const WORKING_STATES = new Set([
  'auto.scan',
  'auto.run',
  'harness.scan',
  'harness.probe',
  'harness.enrol',
  'harness.install-profile',
  'catalogue.models',
  'catalogue.advise',
  'catalogue.record',
  'roles.validate',
  'roles.propose',
  'roles.speech-check',
  'roles.speech-write',
  'store.check',
  'store.record',
  'store.move',
  'providers.verify',
  'providers.record',
  'defaults.validate',
  'defaults.record',
]);

/** The states that ask for the token of one provider: the masked field and its one act. */
const PROVIDER_TOKEN_STATES = new Set(['providers.credentials']);

/**
 * The states that take the operator's input on a screen of their own, by the screen's name. The
 * registry test reads it to say that an input state is never drawn read-only.
 */
export const INPUT_STATES: Readonly<Record<string, string>> = {
  'roles.speech': 'speech',
  'harness.add': 'harness-add',
  ...Object.fromEntries([...PROVIDER_TOKEN_STATES].map((state) => [state, 'provider-token'])),
};

/**
 * The states whose design is a working state: the ones named above, plus every state whose id
 * names the work it does (`.probe`, `.working`) — the rule the chain before the registry applied,
 * so a state of the automatic run outside the mock's list still draws the progress screen.
 *
 * @param stateId the state's id
 * @returns whether the working screen draws it
 */
function isWorkingState(stateId: string): boolean {
  return WORKING_STATES.has(stateId) || stateId.endsWith('.probe') || stateId.endsWith('.working');
}

/**
 * The states of the frames beside the onboarding. A state of the settings frame returns the app to
 * the settings (`machine-settings.adoc:65`); the other families are answered by the fallback. Named
 * one id at a time: a state added to one of those families has to be added here deliberately, and
 * until it is, the registry test is red.
 */
export const OTHER_FRAME_STATES = new Set([
  'settings.choose',
  'settings.store-credential',
  'settings.verify-providers',
  'settings.conflict',
  'settings.withdraw',
  'settings.documents-mode',
  'settings.plan-defaults',
  'settings.cleanup-durations',
  'settings.record',
  'wait.choose',
  'wait.check',
  'wait.moved',
  'wait.cancelled',
  'web.pair',
  'web.paired',
  'status.only',
]);

/**
 * The registry, in order: the first rule that claims a state draws it.
 *
 * A rule is a pattern where the states share their design (a consent is a consent, whatever step
 * asks it) and an id where the state is one screen of its own. No rule is a catch-all: an id no
 * rule names is a screen nobody designed, and the test says so.
 */
export const SCREEN_RULES: readonly ScreenRule[] = [
  {
    id: 'completed',
    claims: (stateId) => stateId === 'onboard.completed',
    screen: CompletedScreen,
  },
  {
    id: 'consent',
    claims: (stateId) => CONSENT_ID.test(stateId),
    screen: ConsentScreen,
  },
  {
    id: 'summary',
    claims: (stateId) => stateId === 'onboard.summary',
    screen: SummaryScreen,
  },
  {
    id: 'mode',
    claims: (stateId) => stateId === 'onboard.mode' || stateId === 'onboard.entry',
    screen: ModeScreen,
  },
  {
    id: 'language',
    claims: (stateId) => stateId === 'language.choose',
    screen: LanguageScreen,
  },
  {
    id: 'harness-choose',
    claims: (stateId) =>
      stateId === 'harness.choose' ||
      stateId === 'harness.not-logged-in' ||
      stateId === 'harness.all-failed',
    screen: HarnessChooseScreen,
  },
  {
    id: 'harness-blocked',
    claims: (stateId) => stateId === 'harness.blocked',
    screen: HarnessBlockedScreen,
  },
  {
    id: 'harness-confirm',
    claims: (stateId) => stateId === 'harness.confirm' || stateId === 'harness.add-confirm',
    screen: HarnessConfirmScreen,
  },
  {
    id: 'harness-probe-failed',
    claims: (stateId) => stateId === 'harness.probe-failed',
    screen: ProbeFailedScreen,
  },
  {
    id: 'harness-add',
    claims: (stateId) => stateId === 'harness.add',
    screen: HarnessAddScreen,
  },
  {
    id: 'harness-unknown',
    claims: (stateId) => stateId === 'harness.unknown',
    screen: HarnessUnknownScreen,
  },
  {
    id: 'harness-verify',
    claims: (stateId) => stateId === 'harness.verify-profile',
    screen: HarnessVerifyScreen,
  },
  {
    id: 'harness-none',
    claims: (stateId) => stateId === 'harness.none',
    screen: HarnessNoneScreen,
  },
  {
    id: 'harness-tokens',
    claims: (stateId) => stateId.startsWith('harness.tokens-'),
    screen: TokensScreen,
  },
  {
    id: 'catalogue',
    claims: (stateId) => stateId === 'catalogue.select',
    screen: ModelsScreen,
  },
  {
    id: 'roles',
    claims: (stateId) => stateId === 'roles.review',
    screen: RolesScreen,
  },
  {
    id: 'speech',
    claims: (stateId) => stateId === 'roles.speech',
    screen: SpeechScreen,
  },
  {
    id: 'store',
    claims: (stateId) => stateId === 'store.choose',
    screen: StoreScreen,
  },
  {
    id: 'store-move',
    claims: (stateId) => stateId === 'store.confirm-move',
    screen: StoreMoveScreen,
  },
  {
    id: 'providers',
    claims: (stateId) => stateId === 'providers.select',
    screen: ProvidersScreen,
  },
  {
    id: 'providers-failed',
    claims: (stateId) => stateId === 'providers.failed',
    screen: ProvidersFailedScreen,
  },
  {
    id: 'provider-token',
    claims: (stateId) => PROVIDER_TOKEN_STATES.has(stateId),
    screen: ProviderTokenScreen,
  },
  {
    id: 'providers-verified',
    claims: (stateId) => stateId === 'providers.verified',
    screen: ProvidersVerifiedScreen,
  },
  {
    id: 'defaults',
    claims: (stateId) => stateId === 'defaults.review',
    screen: DefaultsScreen,
  },
  {
    id: 'auto-result',
    claims: (stateId) => stateId === 'auto.result',
    screen: AutoResultScreen,
  },
  {
    id: 'working',
    claims: (stateId) => isWorkingState(stateId),
    screen: WorkingScreen,
  },
  {
    id: 'missing',
    claims: (stateId) => stateId.startsWith('entry.') || OTHER_FRAME_STATES.has(stateId),
    screen: MissingScreen,
  },
];

/** The catalogue key of the reason a screen's own act is disabled for: the state offers no link for it. */
const ACT_NOT_OFFERED = 'web.onboard.act.not_offered';

/**
 * The link a screen's own act sends: the first of the ids the state offers, or the one the runtime
 * preselects where the state names its act otherwise.
 *
 * @param view the view's context
 * @param ids the ids the screen's act is known by, in the order to look for them
 * @returns the link, or `undefined` where the state offers none for the act
 */
export function ownActOf(view: OnboardingScreenContext, ...ids: string[]): OfferedLink | undefined {
  return view.linkBy(...ids) ?? view.links.find((link) => link.isPrimary);
}

/**
 * Why a screen's own act cannot be sent, for the button's `disabledReason`: an act the state
 * offers no link for is disabled with this sentence, never an enabled button without effect.
 *
 * @param view the view's context
 * @param ids the ids the screen's act is known by
 * @returns the catalogue key of the reason, or `undefined` where the act can be sent
 */
export function ownActReasonKey(
  view: OnboardingScreenContext,
  ...ids: string[]
): string | undefined {
  return ownActOf(view, ...ids) ? undefined : ACT_NOT_OFFERED;
}

/**
 * Whether a link of a state stands as its way back at the start of the act's row: the first run's
 * `back` or the implicit `step_out` of a later run's operator wait.
 *
 * @param id the link's id
 * @returns whether it is a way-back link
 */
export function isWayBackId(id: string): boolean {
  return id === 'back' || id === 'step_out';
}

/**
 * The link the runtime marks as the one to take by default: the entry of the state's operator
 * envelope (`operator.links[]`) that carries `preselected`. The order of the links says nothing
 * about it.
 *
 * @param state the state the runtime reports
 * @returns the id of the preselected link, or `null` where the state marks none
 */
export function preselectedLinkId(
  state: { operator?: OperatorEnvelope } | null | undefined,
): string | null {
  const links = state?.operator?.links;
  if (!Array.isArray(links)) return null;
  const marked = links.find((link) => link?.preselected === true && typeof link.id === 'string');
  return marked?.id ?? null;
}

/**
 * The screen that draws a state, or `null` when no screen claims it.
 *
 * A `null` is the state the app has no screen for: the view draws the fallback, which never prints
 * the state's id as content.
 *
 * @param stateId the state's id, as the runtime reports it
 * @returns the screen, or `null` for a state no screen claims
 */
export function screenFor(stateId: string): Component<ScreenProps> | null {
  for (const rule of SCREEN_RULES) {
    if (rule.claims(stateId)) return rule.screen;
  }
  return null;
}

/**
 * @param stateId the state's id, as the runtime reports it
 * @returns the name of the screen drawing the state, or `missing` for one no screen claims
 */
export function screenNameFor(stateId: string): string {
  for (const rule of SCREEN_RULES) {
    if (rule.claims(stateId)) return rule.id;
  }
  return 'missing';
}
