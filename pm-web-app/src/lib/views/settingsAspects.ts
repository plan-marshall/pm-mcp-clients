import type {
  MachineAspectHarness,
  MachineAspectProvider,
  MachineSettingsAspectSummary,
  MachineSettingsRecord,
} from '../api/client';

/**
 * The value of each aspect of the machine's setup, in the words of the chosen language.
 *
 * The runtime serves a sentence in English (`summary`) and, beside it, the figures and names the
 * sentence was made of: the record's own members for the languages and the plans, `values` for the
 * other aspects. The page writes its words from those, so a German page reads German. Where an
 * aspect carries no figures, an empty list of them or only some, what the runtime reported
 * stands: a name of its own, such as the credential store's.
 */

/** The catalogue's translator, as the `t` store hands it out. */
export type Translate = (key: string, params?: Record<string, string | number>) => string;

/** Whether the catalogue carries a key, as `hasMessage` answers. */
export type HasMessage = (key: string) => boolean;

/** What the builders read the catalogue through. */
export interface Catalogue {
  t: Translate;
  has: HasMessage;
}

/** The step name each aspect of the wire carries in the catalogue (`onboard.step.<name>`). */
const STEP_OF_ASPECT: Readonly<Record<string, string>> = {
  language: 'language',
  ecosystems: 'ecosystems',
  harness: 'harnesses',
  harnesses: 'harnesses',
  catalogue: 'models',
  models: 'models',
  roles: 'roles',
  store: 'credentials',
  credentials: 'credentials',
  providers: 'providers',
  defaults: 'plans',
  plans: 'plans',
};

/**
 * @param aspect an aspect by its wire name
 * @returns the name of its step in the catalogue's `onboard.step.*`
 */
export function stepOfAspect(aspect: string): string {
  return STEP_OF_ASPECT[aspect] ?? aspect;
}

/**
 * @param code a language code, or `same` for the model language that follows the interface
 * @param interfaceCode the interface language
 * @param catalogue the catalogue
 * @returns the language by its own name
 */
function languageName(code: string, interfaceCode: string, catalogue: Catalogue): string {
  const resolved = code === 'same' ? interfaceCode : code;
  const key = `onboard.language.name.${resolved}`;
  return catalogue.has(key) ? catalogue.t(key) : resolved;
}

/**
 * @param harness one enrolled harness
 * @param catalogue the catalogue
 * @returns its name with its version, marked where it is the default
 */
function harnessWords(harness: MachineAspectHarness, catalogue: Catalogue): string {
  const named = [harness.name, harness.version].filter(Boolean).join(' ');
  return harness.default
    ? catalogue.t('web.settings.aspect.harness_default', { harness: named })
    : named;
}

/**
 * @param provider one provider the machine records
 * @param catalogue the catalogue
 * @returns its name with the way it is reached, or that it is not available
 */
function providerWords(provider: MachineAspectProvider, catalogue: Catalogue): string {
  if (!provider.available) {
    return catalogue.t('web.settings.aspect.provider_unavailable', { provider: provider.name });
  }
  return provider.variant ? `${provider.name} (${provider.variant})` : provider.name;
}

/**
 * @param record the machine's settings
 * @param catalogue the catalogue
 * @returns the three choices of how plans run, or null where one has no word in the catalogue
 */
function planWords(record: MachineSettingsRecord, catalogue: Catalogue): string | null {
  const defaults = record.plan_defaults;
  const keys = [defaults?.landing, defaults?.method, defaults?.asking].map(
    (unit) => `unit.${unit ?? ''}`,
  );
  if (!keys.every((key) => catalogue.has(key))) return null;
  return keys.map((key) => catalogue.t(key)).join(' · ');
}

/**
 * @param aspect an aspect whose value is written from its figures
 * @param catalogue the catalogue
 * @returns the value, or null where the aspect carries no figures
 */
function figureWords(aspect: MachineSettingsAspectSummary, catalogue: Catalogue): string | null {
  const values = aspect.values;
  if (!values) return null;
  if (values.harnesses?.length) {
    // An entry without its name is a figure served in part: no words are written from it.
    if (!values.harnesses.every((harness) => harness.name)) return null;
    return values.harnesses.map((harness) => harnessWords(harness, catalogue)).join(', ');
  }
  if (values.model_count !== undefined && values.harness_count !== undefined) {
    return catalogue.t('web.settings.aspect.models', {
      models: values.model_count,
      harnesses: values.harness_count,
    });
  }
  if (values.role_count !== undefined) {
    return catalogue.t('web.settings.aspect.roles', { count: values.role_count });
  }
  if (values.providers?.length) {
    if (!values.providers.every((provider) => provider.name)) return null;
    return values.providers.map((provider) => providerWords(provider, catalogue)).join('; ');
  }
  return values.store_name ?? null;
}

/**
 * @param aspect one aspect of the record
 * @param record the machine's settings the aspect belongs to
 * @param catalogue the catalogue
 * @returns the aspect's value in the chosen language
 */
export function aspectValue(
  aspect: MachineSettingsAspectSummary,
  record: MachineSettingsRecord,
  catalogue: Catalogue,
): string {
  // Figures that are missing, empty or served in part give no words: what the runtime reported
  // stands then, and where it reported nothing, the page says so instead of an empty value.
  const words = wordsOfAspect(aspect, record, catalogue);
  if (words) return words;
  if (aspect.summary) return aspect.summary;
  return catalogue.t('common.none');
}

/**
 * @param aspect one aspect of the record
 * @param record the machine's settings the aspect belongs to
 * @param catalogue the catalogue
 * @returns the value written from what the runtime serves beside the sentence, or null where
 *          that is not all there
 */
function wordsOfAspect(
  aspect: MachineSettingsAspectSummary,
  record: MachineSettingsRecord,
  catalogue: Catalogue,
): string | null {
  const step = stepOfAspect(aspect.aspect);
  if (step === 'language') return languageWords(record, catalogue);
  return step === 'plans' ? planWords(record, catalogue) : figureWords(aspect, catalogue);
}

/**
 * @param record the machine's settings
 * @param catalogue the catalogue
 * @returns the two languages by their names, or null where the record does not name both
 */
function languageWords(record: MachineSettingsRecord, catalogue: Catalogue): string | null {
  if (!record.language_interface || !record.language_model) return null;
  return catalogue.t('web.settings.languages.value', {
    interface: languageName(record.language_interface, record.language_interface, catalogue),
    model: languageName(record.language_model, record.language_interface, catalogue),
  });
}

/**
 * @param record the machine's settings
 * @returns the credential store by the name the runtime reports, or null where it reports none
 */
export function storeName(record: MachineSettingsRecord | null | undefined): string | null {
  const store = (record?.aspects ?? []).find(
    (aspect) => stepOfAspect(aspect.aspect) === 'credentials',
  );
  if (!store) return null;
  return store.values?.store_name ?? store.summary ?? null;
}

/**
 * The steps of the machine's setup whose consent states ask each kind (consents.adoc, The Kinds):
 * one, or two for the steward's advice, which the models and the roles both ask for.
 */
const STEPS_OF_CONSENT: Readonly<Record<string, readonly [string] | readonly [string, string]>> = {
  scan_toolchains: ['ecosystems'],
  scan_harnesses: ['harnesses'],
  fetch_icons: ['harnesses'],
  probe_harness_login: ['harnesses'],
  verify_harness_profile: ['harnesses'],
  probe_harness_models: ['models'],
  model_advice: ['models', 'roles'],
  scan_speech_model: ['roles'],
  transcribe_browser: ['roles'],
  transcribe_provider: ['roles'],
  check_credential_store: ['credentials'],
  scan_providers: ['providers'],
  verify_providers: ['providers'],
};

/** The kinds the system view asks: the check for a newer version and the upgrade by itself. */
const ASKED_IN_THE_SYSTEM_VIEW: ReadonlySet<string> = new Set(['check_updates', 'install_release']);

/** The consents of the kit, which the confirmation of an update or the kit's own choice asks. */
const ASKED_BY_A_CONFIRMATION: ReadonlySet<string> = new Set([
  'update_kit_skill',
  'update_kit_server',
  'update_project_skill',
  'check_kit_updates',
]);

/**
 * The title of a remembered consent: the title of its kind with the values the kind names, or the
 * kind's technical name where the catalogue has no title for it. A kind this client does not know
 * yet is listed that way, so it can still be withdrawn (consents.adoc, The Remembered Consents).
 *
 * @param consent the remembered consent, by its kind and its project
 * @param catalogue the catalogue's lookup
 * @returns the title, in the catalogue's words, or the wire name of the kind
 */
export function consentTitle(
  consent: { kind: string; project?: string | null },
  catalogue: Catalogue,
): string {
  const key = `common.consent.kind.${consent.kind}`;
  if (!catalogue.has(key)) return consent.kind;
  const title = consent.project
    ? catalogue.t(key, { project: consent.project })
    : catalogue.t(key);
  // A title that still asks for a value names a project the consent does not carry.
  return /\{\w+\}/.test(title) ? consent.kind : title;
}

/**
 * Where a withdrawn consent is asked again, the `{where}` of `common.consent.withdraw.asked_again`:
 * the step or the two steps of the machine's setup whose consent states ask its kind, the setup of its project for
 * a kind of a project, or the system view for the version check.
 *
 * @param consent the remembered consent, by its kind and its project
 * @param catalogue the catalogue's lookup
 * @returns the place, in the catalogue's words
 */
export function consentAskedIn(
  consent: { kind: string; project?: string | null },
  catalogue: Catalogue,
): string {
  // The confirmation of an update asks these, not a step and not the setup of a project.
  if (ASKED_BY_A_CONFIRMATION.has(consent.kind)) {
    return catalogue.t('web.settings.consents.where.state');
  }
  if (consent.project) {
    return catalogue.t('web.settings.consents.where.project', { project: consent.project });
  }
  if (ASKED_IN_THE_SYSTEM_VIEW.has(consent.kind)) {
    return catalogue.t('web.settings.consents.where.system');
  }
  const steps = STEPS_OF_CONSENT[consent.kind];
  if (steps === undefined) return catalogue.t('web.settings.consents.where.state');
  const [first, second] = steps;
  if (second !== undefined) {
    return catalogue.t('web.settings.consents.where.steps', {
      first: catalogue.t(`onboard.step.${first}`),
      second: catalogue.t(`onboard.step.${second}`),
    });
  }
  return catalogue.t('web.settings.consents.where.step', {
    step: catalogue.t(`onboard.step.${first}`),
  });
}
