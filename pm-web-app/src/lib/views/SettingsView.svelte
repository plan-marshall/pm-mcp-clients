<script lang="ts">
  import { onMount, onDestroy, tick } from 'svelte';
  import { registerShortcut } from '../components/shortcuts';
  import { t, currentLocale, hasMessage } from '../i18n';
  import Tabs from '../components/Tabs.svelte';
  import Button from '../components/Button.svelte';
  import Dialog from '../components/Dialog.svelte';
  import RadioGroup from '../components/RadioGroup.svelte';
  import NumberField from '../components/NumberField.svelte';
  import SecretField from '../components/SecretField.svelte';
  import SelectField from '../components/SelectField.svelte';
  import Icon from '../components/Icon.svelte';
  import TextField from '../components/TextField.svelte';
  import Marker from '../components/Marker.svelte';
  import CredentialEntry from '../components/CredentialEntry.svelte';
  import ActionBar from '../components/ActionBar.svelte';
  import ConfirmDialog from '../components/ConfirmDialog.svelte';
  import LanListenerModal from '../components/LanListenerModal.svelte';
  import BrowserSettingsView from './BrowserSettingsView.svelte';
  import DashboardPage from '../templates/DashboardPage.svelte';
  import { DEVICE_ACTS, type ActSpec } from '../actions/byState';
  import {
    addressesOneConsent,
    apiClient,
    type ConsentRecord,
    type MachineCredentialStatus,
    type MachineSettingsRecord,
    type PairedDevice,
    type WorkflowUnit,
  } from '../api/client';
  import { isClientError, errorCodeOf, actFailureText } from '../api/errors';
  import { isConfirmingEnter } from '../utils/ime';
  import FormStatus from '../components/FormStatus.svelte';
  import { isLoopbackSession } from '../utils/loopback';
  import ErrorState from '../components/ErrorState.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import { formatDay, formatLastUsed, formatTime, isTodayClock } from '../display/format';
  import {
    runtimeStore,
    navigateTo,
    selectObjectTab,
    loadMachineSettings,
    readMachineSettings,
    updateMachineSetting,
    withdrawConsent,
    storeCredential,
    openMachineAspectAsked,
    endPairing,
  } from '../stores/runtime';
  import { SETTINGS_TABS, designerLevelOfWireLevel, type SettingsTab } from '../routes';
  import { methodsInUse } from './onboarding/speech';
  import {
    aspectValue,
    consentAskedIn,
    consentTitle,
    stepOfAspect,
    storeName,
    type Translate,
  } from './settingsAspects';
  import { createForm } from '../forms';
  import UnsavedChangesGuard from '../forms/UnsavedChangesGuard.svelte';
  import { leaveIsRepeated, passesLeaveGuards } from '../forms';

  /**
   * The one settings view (UX-S-12): a tab per part of what the machine holds.
   *
   * The tabs follow the design's mapping of the settings aspects onto the page: the setup carries
   * what the onboarding recorded, the access the paired devices and the network listener, the
   * credentials the store, the providers and the tokens, the consents the remembered ones, the
   * retention the cleanup's durations, and the browser the theme and the language this browser
   * keeps. The tab is part of the address (`?tab=…`), so a reload and a bookmark open the same
   * part.
   */

  /** The catalogue key of each tab's visible label. */
  const TAB_KEYS: Record<SettingsTab, string> = {
    setup: 'web.settings.tab.setup',
    access: 'web.settings.tab.access',
    credentials: 'web.settings.tab.credentials',
    consents: 'web.settings.tab.consents',
    retention: 'web.settings.tab.retention',
    browser: 'web.settings.tab.browser',
  };

  /** The aspects the credentials tab shows: the store the tokens live in, and the providers. */
  const CREDENTIAL_ASPECTS: ReadonlyArray<string> = ['store', 'credentials', 'providers'];
  /** A setting changed here that another client changed meanwhile. */
  interface ConflictState {
    key: string;
    currentValue: string;
    /** The value the page wanted. */
    wantedValue: string | null;
    /** The cleanup categories the operator changed, which applying again sends over the current record. */
    changedFields?: CleanupDurationsRecord;
    /** The revision the refused write was aimed at; the resend applies to the newer one. */
    revision: number;
    /** The sentence a value refusal shows, kept so a retried refusal says the same. */
    refusal?: string;
  }

  /** A consent this page withdrew, and where its row stood. */
  interface WithdrawnConsent {
    consent: ConsentRecord;
    index: number;
    /** The other records of its kind and project that stood beside it, by their keys. */
    beside: string[];
  }

  /** The line of a form: its sentence and the tone it is said in. */
  interface FormLine {
    message: string;
    tone: 'neutral' | 'success' | 'danger';
  }

  /** A save the runtime did not apply: the form keeps its change, and its line says why. */
  class NotSaved extends Error {}

  /** The cleanup durations as one record of days, `-1` for a category that is never offered. */
  type CleanupDurationsRecord = Record<string, number>;

  /** The fields of the retention form in the design's order, each with its label in the catalogue. */
  const CLEANUP_CATEGORY_ORDER: ReadonlyArray<string> = [
    'plans_after_days',
    'epics_after_days',
    'logs_after_days',
    'reports_after_days',
    'unenrolled_after_days',
    'remind_after_days',
  ];

  /** The reminder's key: the one figure of the record that is no retention and never "never". */
  const REMIND_KEY = 'remind_after_days';
  /** The days a category shows when the record names none. */
  const DEFAULT_RETENTION_DAYS = 30;
  const DEFAULT_REMIND_DAYS = 3;

  /** The retention minimum of `doc/design/shared/cleanup.adoc`, refused before it is sent. */
  const MINIMUM_RETENTION_DAYS = 7;
  /** A token that expires within this many days is marked (machine-settings.adoc, A Token Rotated). */
  const EXPIRY_WARNING_DAYS = 14;
  /** The reminder minimum of the same contract. */
  const MINIMUM_REMIND_DAYS = 1;
  /** The value a retention category carries when its items are never offered. */
  const NEVER = -1;

  $: activeTab = activeSettingsTab($runtimeStore.objectTab);
  $: tabs = SETTINGS_TABS.map((id) => ({
    id,
    label: $t(TAB_KEYS[id]),
    panelId: `settings-panel-${id}`,
  }));

  /**
   * @param tab the tab the store carries
   * @returns the tab to show: the stored one when it is one of the settings', the first otherwise
   */
  function activeSettingsTab(tab: string | null | undefined): SettingsTab {
    return (SETTINGS_TABS as ReadonlyArray<string>).includes(tab ?? '')
      ? (tab as SettingsTab)
      : 'setup';
  }

  /**
   * Shows a tab and writes it to the address, replacing the entry the view stands on.
   *
   * @param id the tab a person chose
   */
  function chooseTab(id: string): void {
    selectObjectTab(activeSettingsTab(id));
  }

  /**
   * Takes the results of the acts off the page. A message stands with the part it belongs to, so
   * the sentence of one tab never stands above another.
   */
  function clearMessages(): void {
    documentsError = '';
    cleanupError = '';
    actionError = '';
    listenerNotice = '';
    tokenNotice = '';
    withdrawAsking = null;
    withdrawErrors = {};
    withdrawnRows = [];
  }

  /** The tab the messages on the page belong to. */
  let messagesTab: SettingsTab | null = null;
  $: if (messagesTab !== activeTab) {
    messagesTab = activeTab;
    clearMessages();
    // The dialogue of a token belongs to the Credentials tab: leaving the tab closes it, and what
    // was typed into it is dropped without a question. A store under way holds it until the answer.
    closeRotate();
  }

  // Written once the view is on screen, so a bare `/settings` is replaced by its first tab and the
  // page has one spelling: the legacy `/settings/machine` address redirects to `?tab=setup`.
  onMount(() => {
    if ($runtimeStore.objectTab !== activeTab) {
      selectObjectTab(activeTab);
    }
  });

  // ---------------------------------------------------------------------------------------------
  // The paired devices (UC-ENT-2): the list, renaming one inline, revoking one, revoking all
  // others, and the network listener with its warning view.
  // ---------------------------------------------------------------------------------------------

  /** The paired devices of the machine. */
  let devices: PairedDevice[] = [];
  /** The workflow units of this machine, listed in the setup tab. */
  let machineUnits: WorkflowUnit[] = [];
  let machineUnitsLoading = true;
  let machineUnitsError: string | null = null;
  let machineUnitsAttempts = 0;
  let isLoadingDevices = false;
  let loadError: string | null = null;
  /** Whether the devices read has been served at least once, so a later failure is an arrival. */
  let hasShownDevices = false;
  /**
   * Whether the list the page holds was read: only then may an act that revokes devices be offered
   * over it, and only then may an event keep a superseded read's answer from being taken again.
   */
  let devicesRead = false;
  /** How many reads this page ran, so a failed retry is announced even before the first success. */
  let loadAttempts = 0;
  let actionError = '';
  let listenerNotice = '';
  let renamingId: string | null = null;
  let renameValue = '';
  let lanListenerOn = true;
  /** Whether the status read said how the listener stands; a failed read leaves it unknown. */
  let listenerKnown = false;
  let lanModalOpen = false;
  let listenerOffPending = false;
  let pendingRevokeTarget: PairedDevice | 'others' | null = null;
  /** Whether the confirmed revoke runs; the dialog stays open and refuses a second confirm. */
  let revoking = false;

  let unsubscribeEvents: (() => void) | null = null;
  let isMounted = true;
  /** The moment the ages are measured at; a quiet timer moves it so an idle list stays true. */
  let clock = Date.now();
  let clockTimer: ReturnType<typeof setInterval> | null = null;

  /** The read in flight, aborted when a newer one starts. */
  let loadController: AbortController | null = null;
  /** The number of the newest read; an older answer never reaches the view. */
  let loadSequence = 0;
  /** How many events changed the list, so a read that started before one cannot replace it. */
  let eventEpoch = 0;
  /**
   * Whether the list is owed a read whatever an event changes meanwhile: after _Revoke all others_
   * only the runtime knows which devices are left, so a read an event superseded is taken again.
   */
  let rereadOwed = false;
  /** How long the status read is given before the listener counts as unknown. */
  const STATUS_READ_BOUND_MS = 10_000;

  onMount(() => {
    isMounted = true;
    unsubscribeEvents = apiClient.subscribeEvents((event, data) => {
      handleEvent(event, data);
    });
    clockTimer = setInterval(() => {
      clock = Date.now();
    }, 30_000);
    void loadData();
    void loadSettings();
    void loadMachineWorkflows();
  });

  /** Reads the workflow units of this machine for the setup tab's list. */
  async function loadMachineWorkflows() {
    machineUnitsLoading = true;
    machineUnitsAttempts += 1;
    machineUnitsError = null;
    try {
      const loaded = await apiClient.getWorkflows(null);
      if (!isMounted) return;
      // The list is the machine's own: its copies and recipes (process-designer.adoc, Where It
      // Opens). A unit that exists compiled only has no copy here and is read in the designer.
      machineUnits = (Array.isArray(loaded) ? loaded : []).filter((unit) =>
        (unit.levels ?? []).some((level) => level.level === 'machine'),
      );
    } catch (err: unknown) {
      if (!isMounted) return;
      machineUnits = [];
      machineUnitsError = errorCodeOf(err);
    } finally {
      if (isMounted) machineUnitsLoading = false;
    }
  }

  onDestroy(() => {
    isMounted = false;
    loadController?.abort();
    loadController = null;
    if (clockTimer !== null) {
      clearInterval(clockTimer);
      clockTimer = null;
    }
    if (unsubscribeEvents) {
      unsubscribeEvents();
      unsubscribeEvents = null;
    }
  });

  function handleEvent(event: string, data: unknown) {
    if (event === 'device.renamed') {
      const payload = data as { device_id?: unknown; label?: unknown } | null;
      const deviceId = textOf(payload?.device_id);
      const label = textOf(payload?.label);
      if (deviceId && label) {
        // The event is newer than every read in flight: its answer must not replace this change.
        eventEpoch += 1;
        devices = devices.map((d) => (d.device_id === deviceId ? { ...d, label } : d));
      }
    } else if (event === 'device.revoked') {
      const payload = data as { device_id: string };
      if (payload?.device_id) {
        eventEpoch += 1;
        devices = devices.filter((d) => d.device_id !== payload.device_id);
      }
    } else if (event === 'device.paired') {
      showPaired(data as { device_id?: unknown; label?: unknown; paired_from?: unknown } | null);
    } else if (event === 'listener.changed') {
      const payload = data as { listener?: string; state?: string };
      // The line is the network listener's: the loopback listener has none here.
      if (payload?.listener === 'lan' && typeof payload.state === 'string') {
        // The event is newer than a status read in flight, as for the devices.
        eventEpoch += 1;
        listenerKnown = true;
        lanListenerOn = payload.state === 'open';
      }
    }
  }

  /**
   * @param value a field of an event
   * @returns the field where it is a text, the empty text otherwise
   */
  function textOf(value: unknown): string {
    return typeof value === 'string' ? value : '';
  }

  /**
   * Shows a device that was paired while the page stands: its row joins the list, and a question
   * that revokes all others names it, because it is one of them from now on.
   *
   * @param payload what `device.paired` says of the device
   */
  function showPaired(
    payload: { device_id?: unknown; label?: unknown; paired_from?: unknown } | null,
  ): void {
    // An id or a name that is no text names no device: such an event adds and changes no row.
    const device_id = textOf(payload?.device_id);
    const label = textOf(payload?.label);
    if (!device_id || !label) return;
    const paired_from = textOf(payload?.paired_from) || undefined;
    eventEpoch += 1;
    if (devices.some((d) => d.device_id === device_id)) {
      devices = devices.map((d) => (d.device_id === device_id ? { ...d, label } : d));
      return;
    }
    // The event carries no times: the device was paired, and used for it, now.
    const now = new Date().toISOString();
    devices = [...devices, { device_id, label, paired_from, created_at: now, last_used_at: now }];
  }

  /**
   * Reads the devices and the status.
   *
   * Every read carries a deadline, so a runtime that never answers ends in the error state rather
   * than in a spinner; and every read carries its number, so an answer the view no longer waits for
   * cannot replace a newer list. The read it supersedes is aborted on the way.
   */
  async function loadData() {
    if (!isMounted) return;
    const sequence = ++loadSequence;
    loadController?.abort();
    const controller = new AbortController();
    loadController = controller;
    isLoadingDevices = true;
    loadAttempts += 1;
    loadError = null;
    const epoch = eventEpoch;
    try {
      const signal = controller.signal;
      const [devList, status] = await Promise.all([
        apiClient.getDevices(signal),
        withinBound(
          apiClient.getStatus(signal).catch(() => null),
          null,
          () => controller.abort(),
        ),
      ]);
      if (!isMounted || sequence !== loadSequence) return;
      if (epoch !== eventEpoch) {
        // An event changed the list after this read started, so the snapshot predates the event.
        // Keep what the event left and, when there is no read list to keep, ask once more:
        // dropping the first answer would leave the operator with an empty list.
        // The same holds where the list is owed a read: the events do not say all of it.
        if (!devicesRead || rereadOwed) void loadData();
        return;
      }
      devices = Array.isArray(devList) ? devList : [];
      hasShownDevices = true;
      devicesRead = true;
      rereadOwed = false;
      listenerKnown = Boolean(status?.web && typeof status.web.lan === 'boolean');
      if (listenerKnown) {
        lanListenerOn = status?.web?.lan === true;
      }
    } catch (err: unknown) {
      // The status read behind this one has nothing left to say: end it here.
      controller.abort();
      if (!isMounted || sequence !== loadSequence) return;
      loadError = errorCodeOf(err);
      rereadOwed = false;
      devices = [];
      devicesRead = false;
      // Nothing says how the listener stands any more: the earlier answer is not a current one.
      listenerKnown = false;
    } finally {
      if (isMounted && sequence === loadSequence) {
        loadController = null;
        isLoadingDevices = false;
      }
    }
  }

  /**
   * Ends a read that never answers at a bound of its own.
   *
   * The client bounds its own requests, but a runtime that accepts the read and never answers costs
   * the page its list: the devices behind a status read that does not settle are shown with the
   * listener unknown rather than after a wait that has no end.
   *
   * @param read the status read
   * @param fallback the value to answer with when the bound is reached
   * @param onBound what to do at the bound, so the read that lost is ended rather than left open
   * @returns the read's answer, or the fallback at the bound
   */
  function withinBound<T>(read: Promise<T>, fallback: T, onBound?: () => void): Promise<T> {
    return new Promise<T>((resolve) => {
      const timer = setTimeout(() => {
        // The read can no longer report: end it, or it outlives the controller this view keeps.
        onBound?.();
        resolve(fallback);
      }, STATUS_READ_BOUND_MS);
      read.then(
        (value) => {
          clearTimeout(timer);
          resolve(value);
        },
        () => {
          clearTimeout(timer);
          resolve(fallback);
        },
      );
    });
  }

  /**
   * Drops a device this page ended and marks every read in flight as superseded.
   *
   * A read that started before the revoke still carries the row; without the new number its answer
   * would re-add the device the operator just removed.
   *
   * @param deviceId the device to drop
   */
  function forgetDevice(deviceId: string): void {
    loadSequence += 1;
    loadController?.abort();
    loadController = null;
    isLoadingDevices = false;
    devices = devices.filter((d) => d.device_id !== deviceId);
  }

  function isThisBrowser(
    device: PairedDevice,
    knownLabel: string | null | undefined = $runtimeStore.deviceLabel,
  ): boolean {
    const currentId = apiClient.getDeviceId();
    if (currentId) return device.device_id === currentId;
    const currentLabel = knownLabel || apiClient.getLabel();
    return Boolean(currentLabel && device.label === currentLabel);
  }

  /** The field a name is edited in; one row is edited at a time. */
  let renameField: HTMLInputElement | null = null;
  /** The area of the devices table, where the focus returns to a row's act. */
  let devicesArea: HTMLElement | null = null;

  /**
   * Opens the name of a device for editing and moves the focus into its field: the act that held
   * the focus leaves the row.
   *
   * @param device the device to rename
   */
  async function startRename(device: PairedDevice): Promise<void> {
    renamingId = device.device_id;
    renameValue = device.label;
    actionError = '';
    await tick();
    renameField?.focus();
    renameField?.select();
  }

  /**
   * Ends the editing of a name and gives the focus back to the row's act: the field and its
   * buttons, which held it, leave the row.
   *
   * @param deviceId the device whose row was edited
   */
  async function endRename(deviceId: string): Promise<void> {
    // The name of another row that was opened meanwhile stays open: only this row's field ends.
    if (renamingId !== deviceId) return;
    renamingId = null;
    await tick();
    const row = Array.from(
      devicesArea?.querySelectorAll<HTMLElement>('tr[data-device]') ?? [],
    ).find((candidate) => candidate.dataset.device === deviceId);
    row?.querySelector<HTMLElement>('[data-testid="action-rename"]')?.focus();
  }

  /**
   * Gives the editing of a name up, as _Cancel_ and Escape ask. A save under way is not given up:
   * the name is with the runtime, so the field stays until the answer says what holds.
   *
   * @param deviceId the device whose row is edited
   */
  function cancelRename(deviceId: string): void {
    if (renameSaving.has(deviceId)) return;
    void endRename(deviceId);
  }

  /**
   * @param deviceId the device whose name is saved
   */
  async function saveRename(deviceId: string): Promise<void> {
    const label = renameValue.trim();
    // A name is saved once: by the button, or by Enter, whichever came first.
    if (!label || renameSaving.has(deviceId)) return;
    actionError = '';
    renameSaving = new Set([...renameSaving, deviceId]);
    try {
      await apiClient.renameDevice(deviceId, label);
      devices = devices.map((d) => (d.device_id === deviceId ? { ...d, label } : d));
      await endRename(deviceId);
    } catch (err: unknown) {
      actionError = actFailureText(err, $t('web.settings.devices.rename_failed'));
    } finally {
      renameSaving = new Set([...renameSaving].filter((id) => id !== deviceId));
    }
  }

  /**
   * The devices whose name is being saved: the act runs once per row, and its button shows it. The
   * row that saves is held, and no other: a name opened in another row meanwhile is saved and
   * given up as ever.
   */
  let renameSaving: ReadonlySet<string> = new Set();

  /**
   * The keys of the name's field: Enter saves, except the Enter that confirms a composition;
   * Escape cancels.
   *
   * @param event the key pressed in the field
   * @param deviceId the device whose name is edited
   */
  function renameKey(event: KeyboardEvent, deviceId: string): void {
    if (event.key === 'Escape') {
      event.preventDefault();
      event.stopPropagation();
      cancelRename(deviceId);
      return;
    }
    if (event.key !== 'Enter') return;
    // The form never submits on its own: the Enter of a composition would save half a name.
    event.preventDefault();
    if (isConfirmingEnter(event)) void holdingFocus(() => saveRename(deviceId));
  }

  /**
   * What the runtime refused of the revocation that is asked: said in the question itself, which
   * stands over the page while it is open.
   */
  let revokeError = '';

  function promptRevoke(target: PairedDevice | 'others') {
    actionError = '';
    revokeError = '';
    pendingRevokeTarget = target;
  }

  function cancelRevoke() {
    pendingRevokeTarget = null;
    revokeError = '';
  }

  /**
   * @param err the failure a revoke reported
   * @returns `true` when the request gave up on its deadline or never reached the runtime, so the
   *   runtime may still have acted
   */
  function revokeTimedOut(err: unknown): boolean {
    if (isClientError(err)) {
      return err.code === 'timeout' || err.code === 'network_offline';
    }
    const name = (err as Error)?.name;
    return name === 'TimeoutError' || name === 'AbortError';
  }

  async function confirmRevoke() {
    if (!pendingRevokeTarget || revoking) return;
    actionError = '';
    revokeError = '';
    revoking = true;

    if (pendingRevokeTarget === 'others') {
      try {
        await apiClient.revokeOtherDevices();
        // Every other row the runtime held is gone. A device paired after the request started is
        // none of them, and nothing here says which one it is: the list is read again. That read
        // takes the number of the newest, so one that started before the revocation is aborted
        // and cannot bring the revoked rows back.
        devices = devices.filter((d) => isThisBrowser(d));
        pendingRevokeTarget = null;
        rereadOwed = true;
        void loadData();
      } catch (err: unknown) {
        revokeError = actFailureText(err, $t('web.settings.devices.revoke_failed'));
        // The runtime may have applied the revoke before the deadline: read the list again.
        if (revokeTimedOut(err)) void loadData();
      } finally {
        revoking = false;
      }
      return;
    }

    const device = pendingRevokeTarget;
    const isCurrent = isThisBrowser(device);
    try {
      await apiClient.revokeDevice(device.device_id);
      forgetDevice(device.device_id);
      pendingRevokeTarget = null;
      if (isCurrent) {
        apiClient.clearAuth();
        endPairing(
          {
            reason: 'device_revoked',
            channel: 'web',
            device: $runtimeStore.deviceLabel,
            revoked_at: new Date().toISOString(),
          },
          true,
        );
      }
    } catch (err: unknown) {
      revokeError = actFailureText(err, $t('web.settings.devices.revoke_failed'));
      if (revokeTimedOut(err)) void loadData();
    } finally {
      revoking = false;
    }
  }

  /** Whether the listener is being turned off: the act runs once, and its button shows it. */
  let listenerTurningOff = false;
  /** The act that shows the listener's addresses, which stays when the turn-off act leaves. */
  let listenerDetails: HTMLButtonElement | null = null;

  async function turnListenerOff() {
    if (listenerTurningOff) return;
    listenerTurningOff = true;
    actionError = '';
    try {
      await apiClient.turnOffLanListener();
      lanListenerOn = false;
      listenerNotice = $t('devices.listener_off.done');
      // The act leaves the bar with the listener: the act that stays beside it takes the focus.
      await tick();
      if (focusIsLost()) listenerDetails?.focus();
    } catch (err: unknown) {
      actionError = actFailureText(err, $t('web.settings.devices.listener_off_failed'));
    } finally {
      listenerTurningOff = false;
    }
  }

  /**
   * @param rawDate an ISO timestamp
   * @returns the day, in the interface language
   */
  function formatDate(rawDate?: string): string {
    return formatDay(rawDate, $currentLocale);
  }

  /**
   * @param rawDate an ISO timestamp
   * @returns its clock for a moment of today (`12:13`), or its age in the unit that age has
   *   (`9 d ago`), measured at the list's own clock
   */
  function formatLastUsedAt(rawDate?: string): string {
    return formatLastUsed(rawDate, $currentLocale, new Date(clock));
  }

  /**
   * @param rawDate an ISO timestamp
   * @returns the catalogue key of its last-used line: `at {clock}` for a moment of today, the
   *   generic age form otherwise
   */
  function lastUsedKey(rawDate?: string): string {
    return isTodayClock(rawDate, new Date(clock))
      ? 'devices.list.last_used_at'
      : 'devices.list.last_used';
  }

  /**
   * @param rawDate an ISO timestamp
   * @returns the moment to the minute, in the interface language
   */
  function formatDateTime(rawDate?: string): string {
    return formatTime(rawDate, 'short', $currentLocale);
  }

  /** Every paired device but the one this browser is. */
  // The label is named here: a reactive statement follows only what it names, and the label of
  // this browser can arrive after the devices.
  $: thisDeviceLabel = $runtimeStore.deviceLabel;
  $: otherDevices = devices.filter((d) => !isThisBrowser(d, thisDeviceLabel));
  $: otherDevicesCount = otherDevices.length;
  /** The devices _Revoke all others_ ends, by id: the list a typed name confirms. */
  $: otherDeviceIds = JSON.stringify(otherDevices.map((d) => d.device_id).sort());
  $: thisLabel = devices.find((d) => isThisBrowser(d, thisDeviceLabel))?.label ?? thisDeviceLabel;

  // The statements below name `$t` themselves: a legacy reactive statement follows only what it
  // names, so a label built inside a called function would keep the language it was first drawn in.

  /** A device act from the table as the bar draws it, in the language of the page. */
  $: actForBar = (act: ActSpec) => ({
    id: act.id,
    label: $t(act.labelKey),
    advisory: act.advisoryKey ? $t(act.advisoryKey) : undefined,
    role: act.role,
    destructive: act.destructive,
  });

  /** The acts the row of a device offers (UX-P-04). */
  $: actsOfDevice = (device: PairedDevice) =>
    DEVICE_ACTS[isThisBrowser(device) ? 'this_device' : 'other_device']
      .filter((act) => act.id !== 'revoke_others')
      .map(actForBar);

  /** The section's own act: revoking every other device, in its overflow. */
  $: sectionActs = DEVICE_ACTS.this_device
    .filter((act) => act.id === 'revoke_others')
    .map(actForBar);

  /**
   * @param device a paired device
   * @param id the act its row reported
   */
  function chooseDeviceAct(device: PairedDevice, id: string): void {
    if (id === 'rename') {
      void startRename(device);
      return;
    }
    if (id === 'revoke') {
      promptRevoke(device);
    }
  }

  /**
   * @param target what the revoke ends, or null while nothing is asked
   * @param translate the catalogue's lookup
   * @param others the devices _revoke all others_ ends
   * @param staying the label of the device that stays
   * @returns the confirmation the revoke asks for
   */
  function revokeTitle(
    target: PairedDevice | 'others' | null,
    translate: Translate,
    others: PairedDevice[],
    staying: string,
  ): string {
    if (target === null) return '';
    if (target === 'others') {
      return translate('devices.revoke.others_title', { count: others.length, label: staying });
    }
    return translate('devices.revoke.title', { label: target.label });
  }

  /**
   * @param target what the revoke ends, or null while nothing is asked
   * @param translate the catalogue's lookup
   * @param others the devices _revoke all others_ ends
   * @param staying the label of the device that stays
   * @returns what the revoke costs, in the words of the device it ends
   */
  function revokeConsequences(
    target: PairedDevice | 'others' | null,
    translate: Translate,
    others: PairedDevice[],
    staying: string,
  ): string[] {
    if (target === null) return [];
    if (target === 'others') {
      // Several devices are named and spoken of as several; the one that stays is named too, so
      // the name to type is not read as the device that goes.
      return [
        translate('devices.revoke.others_which', {
          count: others.length,
          labels: others.map((d) => d.label).join(', '),
        }),
        translate('devices.revoke.others_explain', { count: others.length }),
        translate('devices.revoke.others_stays', { label: staying }),
      ];
    }
    if (isThisBrowser(target)) {
      return [translate('devices.revoke.this_one')];
    }
    return [translate('devices.revoke.explain', { label: target.label })];
  }

  // The title and the consequences name the target, the devices they count and the language.
  $: revokeTitleText = revokeTitle(pendingRevokeTarget, $t, otherDevices, thisLabel ?? '');
  $: revokeConsequenceList = revokeConsequences(
    pendingRevokeTarget,
    $t,
    otherDevices,
    thisLabel ?? '',
  );
  // Nothing is left to revoke once the last other device is gone: the question closes.
  $: if (pendingRevokeTarget === 'others' && otherDevicesCount === 0 && !revoking) {
    pendingRevokeTarget = null;
  }

  // ---------------------------------------------------------------------------------------------
  // The machine's own settings (UC-ONB-10): the aspects, the documents mode, the cleanup's
  // durations, the remembered consents, the tokens and the providers.
  // ---------------------------------------------------------------------------------------------

  let isLoadingSettings = false;
  /** The code of a failed read of the settings, or null while the last read answered. */
  let settingsError: string | null = null;
  /** How many reads of the settings ran, so a failed retry is announced. */
  let settingsAttempts = 0;
  /** What the runtime refused of each form, said in the form's own line. */
  let documentsError = '';
  let cleanupError = '';
  let conflict: ConflictState | null = null;
  let rotating: MachineCredentialStatus | null = null;
  let rotatingMode: 'rotate' | 'replace' = 'rotate';
  let rotatingSecret = '';
  let rotatingKind = '';
  let isSavingToken = false;
  let tokenNotice = '';
  let tokenError = '';

  /** Whether the documents choice is a loopback-only one: a move deletes the operator's files. */
  const loopbackSession = isLoopbackSession();

  /** Whether the last save of each form went through, for its own _Saved_ line. */
  let documentsSaved = false;
  let cleanupSaved = false;
  /** The documents mode the page last read, which its changed mark is measured against. */
  let readDocuments = 'ask';
  /** The cleanup record the page last read, the base of the changed set and of the resend. */
  let readDurations: CleanupDurationsRecord | undefined = undefined;
  /** The revision the documents form last read, which its own write is aimed at. */
  let documentsRevision = 0;
  /** The revision the retention form last read, which its own write is aimed at. */
  let cleanupRevision = 0;

  /** The form of the documents mode: one choice, saved with the form's own Save. */
  const documentsForm = createForm<{ documents_mode: string }>({
    fields: { documents_mode: { initial: 'ask' } },
    onSubmit: (values) => saveDocumentsMode(values.documents_mode),
  });

  /** The never choice of a retention field, kept apart from a field that holds no figure. */
  const NEVER_CHOSEN = 'never';
  /** What a retention field holds: days, the never choice, or `null` for an emptied field. */
  type Days = number | typeof NEVER_CHOSEN | null;
  /** The figures of the retention form, by category. */
  type CleanupValues = Record<string, Days>;
  /** Why a figure is refused: the field is empty, holds part of a day, or is under its minimum. */
  type DurationFault = 'empty' | 'whole' | 'minimum';

  /** The retention form: the five kinds of ended work and the reminder, each checked on its own. */
  const cleanupForm = createForm<CleanupValues>({
    fields: Object.fromEntries(
      CLEANUP_CATEGORY_ORDER.map((key) => [
        key,
        {
          initial: key === REMIND_KEY ? DEFAULT_REMIND_DAYS : DEFAULT_RETENTION_DAYS,
          validate: (value: Days) => durationFault(key, value),
        },
      ]),
    ),
    onSubmit: saveCleanup,
  });

  /** The documents modes as the radio group draws them; a move is refused on the network. */
  $: documentsOptions = ['copy', 'move', 'ask'].map((mode) => ({
    value: mode,
    label: $t(`web.settings.documents.${mode}`),
    description: $t(`web.settings.documents.${mode}_meaning`),
    disabled: mode === 'move' && !loopbackSession,
    disabledReason:
      mode === 'move' && !loopbackSession ? $t('web.settings.documents.loopback_only') : undefined,
  }));

  $: settings = $runtimeStore.machineSettings;
  $: documentsMode = $documentsForm.values.documents_mode;
  $: documentsChanged = documentsMode !== readDocuments;
  $: cleanupValues = $cleanupForm.values;
  /** The sentence of each field's fault, in the language the page shows now. */
  $: cleanupErrors = faultSentences($cleanupForm.errors, $t);
  /** Counts the times the form was set back to a record: its fields are drawn anew then. */
  let cleanupEpoch = 0;
  /** The categories whose figure differs from the record the page last read. */
  $: changedCategories = CLEANUP_CATEGORY_ORDER.filter(
    (key) => wireDays(cleanupValues[key]) !== recordedDays(key, readDurations),
  );
  $: cleanupChanged = changedCategories.length > 0;
  /** The first error of a retention field, which is why Save is held back while it stands. */
  $: cleanupInvalid = CLEANUP_CATEGORY_ORDER.map((key) => cleanupErrors[key]).find(Boolean) ?? null;
  /** Whether a form holds a change that is not saved: leaving the page then asks first. */
  $: unsavedChanges = documentsChanged || cleanupChanged;
  $: documentsLine = formLine(documentsError, documentsChanged, documentsSaved, $t);
  $: cleanupLine = formLine(cleanupError, cleanupChanged, cleanupSaved, $t);

  /**
   * @param refusal what the runtime refused of the form, or an empty string
   * @param changed whether the form shows a change that is not saved
   * @param saved whether the last save went through
   * @param translate the catalogue's lookup
   * @returns the line of the form: the refusal, nothing while a change waits, _Saved_, or that
   *   nothing has changed
   */
  function formLine(
    refusal: string,
    changed: boolean,
    saved: boolean,
    translate: Translate,
  ): FormLine {
    if (refusal) return { message: refusal, tone: 'danger' };
    if (changed) return { message: '', tone: 'neutral' };
    if (saved) return { message: translate('web.settings.saved'), tone: 'success' };
    return { message: translate('web.settings.form.unchanged'), tone: 'neutral' };
  }

  /**
   * @param value the figure a field of the retention form holds
   * @returns the days that travel for it: the never choice is the contract's `-1`, and an emptied
   *   field is no number at all, so it is never written
   */
  function wireDays(value: Days | undefined): number {
    if (value === NEVER_CHOSEN) return NEVER;
    return value ?? Number.NaN;
  }

  /**
   * @param key a category of the cleanup record
   * @param record the record the page read
   * @returns the days the record holds for it, or the default of a record that names none
   */
  function recordedDays(key: string, record: CleanupDurationsRecord | undefined): number {
    return record?.[key] ?? (key === REMIND_KEY ? DEFAULT_REMIND_DAYS : DEFAULT_RETENTION_DAYS);
  }

  /**
   * @param record the record the page read
   * @returns the figures its fields show: the contract's `-1` is the field's own "never"
   */
  function fieldsOfRecord(record: CleanupDurationsRecord | undefined): CleanupValues {
    const fields: CleanupValues = {};
    for (const key of CLEANUP_CATEGORY_ORDER) {
      const days = recordedDays(key, record);
      fields[key] = key !== REMIND_KEY && days === NEVER ? NEVER_CHOSEN : days;
    }
    return fields;
  }

  /**
   * Checks a figure against the contract (`doc/design/shared/cleanup.adoc`: a retention of at
   * least seven whole days or never, a reminder of at least one whole day). The fault is kept as
   * a word, not as a sentence, so the sentence follows the language while the error stands.
   *
   * @param key the category the figure belongs to
   * @param value the figure its field holds
   * @returns the fault, or null for a figure the contract takes
   */
  function durationFault(key: string, value: Days): DurationFault | null {
    if (value === null) return 'empty';
    if (value === NEVER_CHOSEN) return key === REMIND_KEY ? 'empty' : null;
    if (!Number.isInteger(value)) return 'whole';
    const minimum = key === REMIND_KEY ? MINIMUM_REMIND_DAYS : MINIMUM_RETENTION_DAYS;
    return value >= minimum ? null : 'minimum';
  }

  /**
   * @param key the category a fault belongs to
   * @param fault the fault
   * @param translate the catalogue's lookup
   * @returns the sentence under the field
   */
  function faultSentence(key: string, fault: string, translate: Translate): string {
    const kind = kindOfCategory(key);
    if (fault === 'empty') return translate('web.settings.cleanup.days_required', { kind });
    if (fault === 'whole') return translate('web.settings.cleanup.whole_days');
    return translate('system.cleanup.durations.minimum', {
      min: key === REMIND_KEY ? MINIMUM_REMIND_DAYS : MINIMUM_RETENTION_DAYS,
      kind,
    });
  }

  /**
   * @param faults the faults the form holds, by category
   * @param translate the catalogue's lookup
   * @returns the sentence of each fault
   */
  function faultSentences(
    faults: Record<string, string | null>,
    translate: Translate,
  ): Record<string, string | null> {
    const sentences: Record<string, string | null> = {};
    for (const [key, fault] of Object.entries(faults)) {
      sentences[key] = fault ? faultSentence(key, fault, translate) : null;
    }
    return sentences;
  }

  /**
   * @param key a category of the cleanup record
   * @returns the kind the catalogue names it by (`plans`, `epics`, …, `remind`)
   */
  function kindOfCategory(key: string): string {
    return key.replace(/_after_days$/, '');
  }

  /**
   * @param key a category of the cleanup record
   * @returns the id of its field: the plans' and the reminder's keep the ids they had
   */
  function cleanupFieldId(key: string): string {
    if (key === REMIND_KEY) return 'cleanup-remind-days';
    const kind = kindOfCategory(key);
    return kind === 'plans' ? 'cleanup-days' : `cleanup-days-${kind}`;
  }

  /**
   * @param value what the form holds for a field
   * @returns what its number field shows: the field's own never is `null`, as an emptied field is
   */
  function fieldValue(value: Days | undefined): number | null {
    return typeof value === 'number' ? value : null;
  }

  /**
   * @param text what a number field holds
   * @returns the number, or null for an empty field
   */
  function numberOf(text: string): number | null {
    return text.trim() === '' ? null : Number(text);
  }

  /**
   * Takes a figure the operator typed or chose into the retention form.
   *
   * @param key the category
   * @param value the figure, the never choice, or null for an emptied field
   */
  function editCleanup(key: string, value: Days): void {
    cleanupSaved = false;
    cleanupError = '';
    cleanupForm.onFieldInput(key, value);
  }

  /**
   * Takes what a number field reports when it commits. The field reports `null` both for its
   * never box and for a field left empty; only the box is the never choice, and the box says so
   * itself (`chooseNever`), so a `null` here leaves a never as it is and is an empty field else.
   *
   * @param key the category
   * @param value the committed figure, or null
   */
  function commitCleanup(key: string, value: number | null): void {
    if (value === null && $cleanupForm.values[key] === NEVER_CHOSEN) return;
    editCleanup(key, value);
  }

  /**
   * The never box of a retention field was ticked: that, and nothing else, is the never choice.
   * Unticked over a field that held no figure before, it leaves the field emptied, which the
   * field's own report (`commitCleanup`) cannot tell from the never it leaves alone.
   *
   * @param key the category
   * @param event a change inside the field's row
   */
  function chooseNever(key: string, event: Event): void {
    const box = event.target;
    if (!(box instanceof HTMLInputElement) || box.type !== 'checkbox') return;
    if (box.checked) {
      editCleanup(key, NEVER_CHOSEN);
    } else if ($cleanupForm.values[key] === NEVER_CHOSEN) {
      editCleanup(key, null);
    }
  }

  /** @param mode the documents mode the operator chose */
  function editDocuments(mode: string): void {
    documentsSaved = false;
    documentsError = '';
    documentsForm.onFieldInput('documents_mode', mode);
  }
  // The dependency is written out, so a settings record that arrives after the mount fills both
  // tabs: a helper call would hide it from the template's own update.
  $: setupAspects = (settings?.aspects ?? []).filter(
    (aspect) => !CREDENTIAL_ASPECTS.includes(aspect.aspect),
  );
  $: credentialAspects = (settings?.aspects ?? []).filter((aspect) =>
    CREDENTIAL_ASPECTS.includes(aspect.aspect),
  );
  /** The catalogue as the value builders read it; it follows the language. */
  $: catalogue = { t: $t, has: hasMessage };
  /** The store the tokens are kept in, by the name the runtime reports. */
  $: tokenStore = storeName(settings);
  /** The kinds a replacement chooses from, in the catalogue's words. */
  $: kindOptions = (rotating ? kindChoices(rotating) : []).map((kind) => ({
    value: kind,
    label: catalogue.has(`web.settings.credentials.kind.${kind.replace(/\s+/g, '_')}`)
      ? catalogue.t(`web.settings.credentials.kind.${kind.replace(/\s+/g, '_')}`)
      : kind,
  }));

  /**
   * The methods of the speech role in use, by their short names (machine-settings.adoc, The Speech
   * Role). The store reads the role with every read of the settings, so a withdrawn speech consent
   * takes its method out of this line without a reload.
   */
  $: speechInUse = methodsInUse($runtimeStore.machineSpeech?.methods ?? []);
  $: speechSummary = $t('onboard.roles.speech.allowed', {
    count: speechInUse.length,
    methods: speechInUse
      .map((method) => $t('common.transcribe.method_short', { method: method.method }))
      .join(', '),
  });

  /**
   * Loads the machine's settings for the panels that show them.
   *
   * A read that fails is said as a failure with its retry, on every tab that shows the settings:
   * a machine that is set up must not read as one that has nothing recorded, and a record an
   * earlier read left is not shown as if it were the current one.
   */
  async function loadSettings(): Promise<void> {
    isLoadingSettings = true;
    settingsAttempts += 1;
    // A failed read keeps its error, and with it Try again, until the next read answered.
    const retried = settingsError !== null;
    try {
      const loaded = await readMachineSettings();
      if (!isMounted) return;
      settingsError = null;
      // A read that is tried again follows a page the operator may have worked on (a token whose
      // list could not be read again): a form that holds a change keeps it.
      applyLocal(loaded, retried ? 'none' : 'both');
      // Try again left the page with the error: the panel that took its place takes the focus.
      if (retried) void focusPanelIfLost();
    } catch (err: unknown) {
      if (!isMounted) return;
      settingsError = errorCodeOf(err);
    } finally {
      if (isMounted) isLoadingSettings = false;
    }
  }

  /** Gives the focus to the open tab's panel when the control that held it left the page. */
  async function focusPanelIfLost(): Promise<void> {
    await tick();
    if (focusIsLost()) document.getElementById(`settings-panel-${activeTab}`)?.focus();
  }

  /**
   * The first token of the machine was stored: the list is read again behind the page, so the
   * tab keeps its content, the forms keep what the operator changed in them, and the result is
   * said in the status region the section holds from the start. The row of the new token takes
   * the focus the entry held, which leaves the page with the empty list.
   *
   * @param key the key the token is stored under
   */
  async function tokenStored(key: string): Promise<void> {
    tokenError = '';
    // The token is stored whatever the read behind the page says: a list that could not be read
    // again is said beside that, not instead of it.
    tokenNotice = $t('entry.credentials.stored');
    try {
      applyLocal(await readMachineSettings(), 'none');
    } catch (err: unknown) {
      if (isMounted) settingsError = errorCodeOf(err);
      return;
    }
    if (!isMounted) return;
    await tick();
    credentialList?.querySelector<HTMLElement>(`[data-credential="${CSS.escape(key)}"]`)?.focus();
  }

  /** The list of the tokens, where the row of a token that was just stored takes the focus. */
  let credentialList: HTMLElement | null = null;

  /** The forms an act sets back to the record: both, the one it belongs to, or neither. */
  type FormsOfAct = 'both' | 'documents' | 'cleanup' | 'none';

  /**
   * @param key a setting
   * @returns the form that edits it; a consent has none
   */
  function formOfSetting(key: string): FormsOfAct {
    if (key === 'documents_mode') return 'documents';
    return key === 'cleanup_durations' ? 'cleanup' : 'none';
  }

  /**
   * Takes a record that was read into the page. An act of one part sets back the form it belongs
   * to, and a form that holds no change follows the record too: there is nothing in it to lose. A
   * change that stands unsaved in the other form is the operator's and stays; the revision then
   * follows only while that form was read from the same record (`adoptRevisionOf`), so a save of
   * it is a conflict where another client moved it.
   *
   * @param value the record
   * @param forms the forms the act belongs to
   */
  function applyLocal(value: MachineSettingsRecord | null, forms: FormsOfAct = 'both'): void {
    if (!value) return;
    const documents = forms === 'both' || forms === 'documents' || !documentsForm.isDirty();
    const cleanup = forms === 'both' || forms === 'cleanup' || !cleanupForm.isDirty();
    // The record the page last read is what its changed marks and its resends are measured
    // against, so a settings event that refreshes the store cannot turn a stale field into the
    // operator's own change.
    if (documents) {
      readDocuments = value.documents_mode || 'ask';
      documentsForm.reset({ documents_mode: readDocuments });
    }
    if (cleanup) {
      readDurations = value.cleanup_durations ? { ...value.cleanup_durations } : undefined;
      cleanupForm.reset(fieldsOfRecord(readDurations));
      cleanupEpoch += 1;
    }
    adoptRevisionOf(value);
  }

  /**
   * Reads the cleanup durations a setting value carries.
   *
   * The setting travels as one record of days; an older client sends a bare number of days, which
   * is not a record and is shown as the value it is.
   *
   * @param value the setting value
   * @returns the record, or null for a value that is not one
   */
  function parseCleanupRecord(value: string): CleanupDurationsRecord | null {
    try {
      const parsed: unknown = JSON.parse(value);
      if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return null;
      const record: CleanupDurationsRecord = {};
      for (const [key, days] of Object.entries(parsed)) {
        if (typeof days === 'number' && Number.isFinite(days)) record[key] = days;
      }
      return record;
    } catch {
      return null;
    }
  }

  /**
   * Renders a cleanup record in the catalogue's words, one category each.
   *
   * A conflict compares two records; printing them as JSON shows the operator braces and keys
   * instead of the categories and days they chose. The record itself names the categories, so a
   * field added to it is shown rather than skipped.
   *
   * @param value the setting value
   * @returns the categories in words, or the value itself when it is not a record
   */
  function cleanupWords(value: string): string {
    const record = parseCleanupRecord(value);
    if (!record) return value;
    const known = CLEANUP_CATEGORY_ORDER;
    const keys = [
      ...known.filter((key) => record[key] !== undefined),
      ...Object.keys(record).filter((key) => !known.includes(key)),
    ];
    const words: string[] = [];
    for (const key of keys) {
      const days = record[key];
      if (days === undefined) continue;
      const kind = kindOfCategory(key);
      if (kind === 'remind') {
        // Its label ends in "after": the sentence carries the case the bare noun would not.
        words.push($t('system.cleanup.durations.remind_at', { days }));
        continue;
      }
      const label = $t('system.cleanup.durations.kind', { kind });
      const amount = $t('system.cleanup.durations.value', {
        never: days === NEVER ? 'true' : 'false',
        days,
      });
      words.push(`${label}: ${amount}`);
    }
    return words.length > 0 ? words.join(' · ') : value;
  }

  /**
   * @param a one cleanup record
   * @param b another cleanup record
   * @returns whether both hold the same categories and days
   */
  function sameDurations(
    a: CleanupDurationsRecord | undefined,
    b: CleanupDurationsRecord | undefined,
  ): boolean {
    if (!a || !b) return a === b;
    const keys = new Set([...Object.keys(a), ...Object.keys(b)]);
    for (const key of keys) {
      if (a[key] !== b[key]) return false;
    }
    return true;
  }

  /**
   * Adopts the revision the runtime recorded, but only while the records the runtime holds are the
   * ones this page read. When another client has moved a record meanwhile, the old revision stays,
   * so the next save is a conflict instead of an overwrite built from values the page never saw.
   */
  function adoptReadRevision(): void {
    adoptRevisionOf($runtimeStore.machineSettings);
  }

  // A setting this page does not write (the language, a credential, a consent) — or another form of
  // this page — moves the record's revision too. Each form compares its own value: where the value
  // it edits still stands as the page read it, its next Save aims at the revision the runtime holds
  // now, so it is no conflict over a value that did not change.
  $: adoptRevisionOf(settings);

  /**
   * @param loaded the record the runtime holds now
   */
  function adoptRevisionOf(loaded: MachineSettingsRecord | null | undefined): void {
    if (!loaded) return;
    if ((loaded.documents_mode || 'ask') === readDocuments) {
      documentsRevision = loaded.revision;
    }
    if (sameDurations(loaded.cleanup_durations, readDurations)) {
      cleanupRevision = loaded.revision;
    }
  }

  /**
   * Applies one setting, and opens the conflict dialogue instead of overwriting a value that
   * changed in another client.
   *
   * @param key the setting
   * @param value its new value, or null for a withdrawal
   * @param changedFields the cleanup categories the operator changed, if the value is a record
   */
  async function applySetting(
    key: string,
    value: string | null,
    changedFields?: CleanupDurationsRecord,
    refusal?: string,
    revision?: number,
  ): Promise<boolean> {
    sayRefusal(key, '');
    conflict = null;
    // The write is aimed at the revision the page read: a change another client made meanwhile is
    // a conflict, never an overwrite.
    const target =
      revision ?? (key === 'documents_mode' ? documentsRevision : cleanupRevision);
    const result = await updateMachineSetting(key, value, target);
    if (result.conflict) {
      conflict = {
        key,
        currentValue: result.current_value ?? '',
        wantedValue: value,
        changedFields,
        revision: result.revision,
        refusal,
      };
      return false;
    }
    if (!result.applied) {
      // Only a refusal of the value itself names the rule it missed; a lost connection or a read
      // that timed out says nothing about the contract and keeps the generic sentence.
      const refusedOnValue =
        result.errorCode === 'invalid_value' || result.errorCode === 'invalid_arguments';
      sayRefusal(key, refusedOnValue && refusal ? refusal : $t('web.settings.update_failed'));
      return false;
    }
    return true;
  }

  /**
   * Says what the runtime refused in the line of the part it belongs to: a form's own line, or the
   * row of a consent. An empty sentence takes the line away.
   *
   * @param key the setting the refusal belongs to
   * @param sentence the refusal, in the catalogue's words
   * @param row the row of the consent, for a withdrawal
   */
  function sayRefusal(key: string, sentence: string, row?: string): void {
    if (key === 'documents_mode') {
      documentsError = sentence;
    } else if (key === 'cleanup_durations') {
      cleanupError = sentence;
    } else if (row) {
      withdrawErrors = { ...withdrawErrors, [row]: sentence };
    }
  }

  /**
   * Records the documents mode the form submitted.
   *
   * @param submitted the mode
   * @throws NotSaved when the runtime did not apply it, so the form keeps its change
   */
  async function saveDocumentsMode(submitted: string): Promise<void> {
    const applied = await applySetting(
      'documents_mode',
      submitted,
      undefined,
      undefined,
      documentsRevision,
    );
    if (!applied) throw new NotSaved();
    readDocuments = submitted;
    adoptReadRevision();
  }

  /**
   * Submits a form and says whether its save went through.
   *
   * @param form the form
   * @param element its element in the page
   * @returns whether the values were saved; `false` for an invalid field and for a refused save
   */
  async function savedBy(
    form: { submit: (within?: ParentNode | null) => Promise<boolean> },
    element: HTMLFormElement | undefined,
  ): Promise<boolean> {
    try {
      // The first invalid field is looked for inside this form: the page holds others.
      return await form.submit(element);
    } catch (err: unknown) {
      // A refused save has said its sentence in the form's line already.
      if (err instanceof NotSaved) return false;
      throw err;
    }
  }

  /** The two forms of the page, where each looks for its own first invalid field. */
  let documentsElement: HTMLFormElement | undefined;
  let cleanupElement: HTMLFormElement | undefined;
  /** Whether the documents mode is being saved: a second Save waits for the first to end. */
  let documentsSaving = false;
  /** Whether the retention is being saved. */
  let cleanupSaving = false;

  /**
   * Runs an act and gives the focus back to the control that held it. A button that shows it is
   * running and a field that takes no input meanwhile are disabled, and a browser takes the focus
   * from a disabled control: without this the keyboard would start again at the top of the page.
   * A focus the act moved itself, or one the operator moved, is left where it is.
   *
   * @param run the act; it ends its own running flag before it settles
   * @returns what the act returned
   */
  async function holdingFocus<T>(run: () => Promise<T>): Promise<T> {
    const held = focusedControl();
    try {
      return await run();
    } finally {
      await giveFocusBack(held);
    }
  }

  /**
   * @returns the control that holds the focus, or null when none does
   */
  function focusedControl(): HTMLElement | null {
    return document.activeElement instanceof HTMLElement ? document.activeElement : null;
  }

  /**
   * @param held the control that held the focus before an act ran
   */
  async function giveFocusBack(held: HTMLElement | null): Promise<void> {
    await tick();
    if (held?.isConnected && focusIsLost()) held.focus();
  }

  /**
   * @returns whether no control of the page holds the focus
   */
  function focusIsLost(): boolean {
    const active = document.activeElement;
    return active === null || active === document.body || !active.isConnected;
  }

  /**
   * Saves the documents mode, as the form's Save and its shortcut do. A save that is running is
   * not started again, by the button, by Enter or by the shortcut.
   */
  async function submitDocuments(): Promise<void> {
    if (!documentsChanged || documentsSaving) return;
    documentsSaving = true;
    await holdingFocus(async () => {
      try {
        documentsSaved = await savedBy(documentsForm, documentsElement);
      } finally {
        documentsSaving = false;
      }
    });
  }

  /** Saves the retention, as the form's Save and its shortcut do; once while a save is running. */
  async function submitCleanup(): Promise<void> {
    if (!cleanupChanged || cleanupSaving) return;
    cleanupSaving = true;
    await holdingFocus(async () => {
      try {
        cleanupSaved = await savedBy(cleanupForm, cleanupElement);
      } finally {
        cleanupSaving = false;
      }
    });
  }

  /** Drops the documents change and shows the value the machine holds again. */
  function resetDocumentsMode(): void {
    documentsForm.reset();
    documentsSaved = false;
    documentsError = '';
  }

  /**
   * The form's Save by the keyboard: the same act as the button of the tab that is shown.
   */
  onMount(() =>
    registerShortcut({
      id: 'sheet.save',
      scope: 'sheet',
      keys: 'Mod+Enter',
      labelKey: 'shortcuts.action.save',
      element: () =>
        document.querySelector<HTMLButtonElement>(
          activeTab === 'setup' ? '[data-testid="save-documents"]' : '[data-testid="save-cleanup"]',
        ),
      when: () => activeTab === 'setup' || activeTab === 'retention',
      handler: () => {
        if (activeTab === 'setup') {
          void submitDocuments();
        } else if (activeTab === 'retention') {
          void submitCleanup();
        }
      },
    }),
  );

  /**
   * Sends the cleanup durations the form shows: how long each kind of ended work is kept, and the
   * reminder interval.
   *
   * The setting travels as one record: the figures of the form go over the record this page read
   * (not the store, which a settings event may have refreshed), so a category the record carries
   * and the page does not know keeps its value, and a write that would lose another client's
   * change is refused by the revision instead. The form has checked every figure against the
   * contract before this runs, so nothing outside it is written.
   *
   * @param values the figures the form submitted
   * @throws NotSaved when the runtime did not apply them, so the form keeps its change
   */
  async function saveCleanup(values: CleanupValues): Promise<void> {
    const edited: CleanupDurationsRecord = {};
    // The operator's change is what the screen marks as changed: a figure that differs from the
    // one the field showed for the record, a default included. A kind the record does not name
    // and the operator did not touch is no change of theirs, so a resend never puts its default
    // over what another client wrote meanwhile.
    const changed: CleanupDurationsRecord = {};
    for (const key of CLEANUP_CATEGORY_ORDER) {
      edited[key] = wireDays(values[key]);
      if (edited[key] !== recordedDays(key, readDurations)) changed[key] = edited[key];
    }
    const durations: CleanupDurationsRecord = { ...readDurations, ...edited };
    // A refusal of the record names the minimum of what was changed: the reminder's when only
    // the reminder was, a retention's else.
    const onlyReminder = Object.keys(changed).every((key) => key === REMIND_KEY);
    const refusedKey = onlyReminder ? REMIND_KEY : CLEANUP_CATEGORY_ORDER[0];
    const applied = await applySetting(
      'cleanup_durations',
      JSON.stringify(durations),
      changed,
      faultSentence(refusedKey, 'minimum', $t),
      cleanupRevision,
    );
    if (!applied) throw new NotSaved();
    // The page's read is now the record it saved.
    readDurations = { ...durations };
    adoptReadRevision();
  }

  /** Drops the cleanup change and shows the durations the machine holds again. */
  function resetCleanup(): void {
    cleanupForm.reset();
    cleanupEpoch += 1;
    cleanupSaved = false;
    cleanupError = '';
  }

  /** Applies the value this page wanted, on the revision the other client left behind. */
  async function applyConflictAgain(): Promise<void> {
    if (!conflict) return;
    const key = conflict.key;
    const changed = conflict.changedFields;
    const revision = conflict.revision;
    const refusal = conflict.refusal;
    let wanted = conflict.wantedValue;
    if (key === 'cleanup_durations' && changed) {
      // The resend rides on the record the other client left; when that value is not a record, the
      // record this page last read stands in rather than an empty one, which would reset every
      // category the operator did not touch to the defaults.
      const current =
        parseCleanupRecord(conflict.currentValue) ?? readDurations ?? settings?.cleanup_durations;
      if (!current) {
        // Nothing the resend could be built on: refuse it, with the reason the form shows.
        cleanupError = $t('web.settings.conflict.no_record');
        conflict = null;
        return;
      }
      wanted = JSON.stringify({ ...current, ...changed });
    }
    conflict = null;
    // A second conflict keeps the changed set: the categories the operator did not touch must
    // follow the record the other client left again, not the one this resend was built from. The
    // refusal sentence travels too, so a retried refusal says the same as the first one.
    const applied = await applySetting(key, wanted, changed, refusal, revision);
    if (!applied) return;
    // The fields show the record the runtime now holds, so the next save does not resend a value
    // this resend deliberately kept from the other client.
    applyLocal($runtimeStore.machineSettings ?? null, formOfSetting(key));
    if (key === 'documents_mode') documentsSaved = true;
    if (key === 'cleanup_durations') cleanupSaved = true;
  }

  /**
   * @param state the conflict the page shows
   * @param value one of the two wire values it carries
   * @returns the value in the catalogue's words, never a raw enum or JSON
   */
  function conflictValueWords(state: ConflictState, value: string): string {
    if (state.key === 'documents_mode' && hasMessage(`web.settings.documents.${value}`)) {
      return $t(`web.settings.documents.${value}`);
    }
    return cleanupWords(value);
  }

  /**
   * @param state the conflict the page shows
   * @returns the value the resend will send, in the catalogue's words
   */
  function conflictYoursWords(state: ConflictState): string {
    if (state.key !== 'cleanup_durations' || !state.changedFields) {
      return conflictValueWords(state, state.wantedValue ?? '');
    }
    const current =
      parseCleanupRecord(state.currentValue) ?? readDurations ?? settings?.cleanup_durations ?? {};
    return cleanupWords(JSON.stringify({ ...current, ...state.changedFields }));
  }

  /** The aspect whose step this page is opening, or null: one Change runs at a time. */
  let openingAspect: string | null = null;

  /**
   * The aspect whose step is being opened, by this page or as the store says it: the store names
   * it for as long as the runtime is asked, also on a page that was left and opened again.
   */
  $: opening = openingAspect ?? $runtimeStore.onboardingOpening ?? null;

  /**
   * Opens the step of an aspect, once: the runtime is stepped by the first press only, and the
   * other aspects wait with the reason.
   *
   * @param aspect the aspect to change
   */
  async function changeMachineAspect(aspect: string): Promise<void> {
    if (openingAspect !== null) return;
    // The page asks its changed forms itself, so the act made again after Leave runs here too:
    // it shows that it runs, and the other acts wait, as on the first press.
    if (!passesLeaveGuards(() => void changeMachineAspect(aspect))) return;
    if (leaveIsRepeated()) {
      // The person chose to leave: what the forms held is given up now, so a field changed while
      // the step is opened is a new change, and is asked about before the page goes. A form whose
      // save is under way is left to it: the save decides what its fields hold.
      if (!documentsSaving) resetDocumentsMode();
      if (!cleanupSaving) resetCleanup();
    }
    openingAspect = aspect;
    try {
      await openMachineAspectAsked(aspect);
    } finally {
      openingAspect = null;
    }
  }

  /** Keeps the other client's value and closes the dialogue, without writing anything. */
  async function keepCurrentValue(): Promise<void> {
    const kept = conflict;
    conflict = null;
    const reloaded = await loadMachineSettings();
    if (!reloaded) {
      if (kept) sayRefusal(kept.key, $t('web.settings.update_failed'));
      return;
    }
    applyLocal(reloaded, kept ? formOfSetting(kept.key) : 'none');
  }

  // ---------------------------------------------------------------------------------------------
  // The remembered consents: Withdraw asks in place, and the result stands in the row's line.
  // ---------------------------------------------------------------------------------------------

  /** The row whose withdrawal is being asked, or null while none is. */
  let withdrawAsking: string | null = null;
  /** What the runtime refused of a withdrawal, by the row it belongs to. */
  let withdrawErrors: Record<string, string> = {};
  /** The consents this page withdrew: their rows stay, with the result in the row's line. */
  let withdrawnRows: WithdrawnConsent[] = [];
  /**
   * The withdrawal on its way: its row keeps its place while the record is read again without the
   * consent, so the line that says the result is a line the page already holds.
   */
  let withdrawing: WithdrawnConsent | null = null;
  /** The list of the consents, where the focus moves between a row's acts. */
  let consentList: HTMLElement | null = null;

  /**
   * @param consent a remembered consent
   * @returns what tells its row from every other
   */
  function consentKey(consent: ConsentRecord): string {
    // The id tells two records of one kind and project apart; a record without one has its kind
    // and project alone.
    return JSON.stringify([consent.kind, consent.project ?? '', consent.consent_id ?? '']);
  }

  /**
   * @param consent a remembered consent
   * @returns the kind and the project of its row, as the row carries them (`data-consent-row`)
   */
  function consentRowName(consent: ConsentRecord): string {
    return `${consent.kind}|${consent.project ?? ''}`;
  }

  /** The rows the list shows: the remembered consents, and the withdrawn ones where they stood. */
  $: consentRows = rowsOfConsents(
    settings?.consents ?? [],
    withdrawing ? [...standingWithdrawn, withdrawing] : standingWithdrawn,
  );
  // A consent another client granted again after its withdrawal is a remembered consent: the
  // record names it with a newer grant, and its row is no longer the withdrawn one.
  $: standingWithdrawn = withdrawnRows.filter(
    (row) => !(settings?.consents ?? []).some((consent) => grantedAgain(row, consent)),
  );

  /**
   * @param row a consent this page withdrew
   * @param consent a consent the record names
   * @returns whether the record names the withdrawn consent anew: the same record with a newer
   *   grant, or another record of its kind and project that did not stand beside it before
   */
  function grantedAgain(row: WithdrawnConsent, consent: ConsentRecord): boolean {
    if (consentRowName(consent) !== consentRowName(row.consent)) return false;
    const key = consentKey(consent);
    if (key === consentKey(row.consent)) return consent.granted_at !== row.consent.granted_at;
    return !row.beside.includes(key);
  }
  $: withdrawnKeys = new Set(standingWithdrawn.map((row) => consentKey(row.consent)));

  /**
   * @param remembered the consents the record holds
   * @param withdrawn the consents this page withdrew
   * @returns the remembered consents with each withdrawn one at the place its row stood
   */
  function rowsOfConsents(
    remembered: ConsentRecord[],
    withdrawn: WithdrawnConsent[],
  ): ConsentRecord[] {
    const rows = [...remembered];
    const shown = new Set(rows.map(consentKey));
    for (const row of [...withdrawn].sort((a, b) => a.index - b.index)) {
      // A consent that was remembered again meanwhile has its own row.
      if (shown.has(consentKey(row.consent))) continue;
      rows.splice(Math.min(row.index, rows.length), 0, row.consent);
      shown.add(consentKey(row.consent));
    }
    return rows;
  }

  /**
   * Moves the focus to a part of a consent's row, once the row shows it.
   *
   * @param consent the consent of the row
   * @param part the test id of the control, or null for the row itself
   */
  async function focusConsent(consent: ConsentRecord, part: string | null): Promise<void> {
    await tick();
    const key = consentKey(consent);
    const row = Array.from(
      consentList?.querySelectorAll<HTMLElement>('li[data-consent-row]') ?? [],
    ).find((candidate) => candidate.dataset.consentKey === key);
    const target = part === null ? row : row?.querySelector<HTMLElement>(`[data-part="${part}"]`);
    target?.focus();
  }

  /**
   * Asks in place whether the consent is withdrawn (`settings.withdraw`).
   *
   * @param consent the consent whose Withdraw was chosen
   */
  function askWithdraw(consent: ConsentRecord): void {
    // A record the runtime names no id for has no address: its act says so and asks nothing.
    if (!addressesOneConsent(consent.consent_id)) return;
    withdrawAsking = consentKey(consent);
    // The act that held the focus leaves the row: the way back takes it.
    void focusConsent(consent, 'keep');
  }

  /**
   * Keeps the consent: the question goes and the row is as it was.
   *
   * @param consent the consent that is kept
   */
  function keepConsent(consent: ConsentRecord): void {
    withdrawAsking = null;
    sayRefusal('', '', consentKey(consent));
    void focusConsent(consent, 'withdraw');
  }

  /**
   * Withdraws the consent the question was asked for.
   *
   * @param consent the consent to withdraw
   */
  async function withdraw(consent: ConsentRecord): Promise<void> {
    // One withdrawal at a time: its row shows that it runs, and a second press starts nothing.
    const id = consent.consent_id;
    if (withdrawing || !addressesOneConsent(id)) return;
    const row = consentKey(consent);
    sayRefusal('', '', row);
    const withdrawal: WithdrawnConsent = {
      consent,
      // The place among the rows on screen: the record no longer names an earlier withdrawn one.
      index: consentRows.findIndex((entry) => consentKey(entry) === row),
      beside: consentRows
        .filter((entry) => consentRowName(entry) === consentRowName(consent))
        .map(consentKey)
        .filter((key) => key !== row),
    };
    withdrawing = withdrawal;
    const held = focusedControl();
    let withdrawn: boolean;
    try {
      // The record is addressed by its id: the same kind remembered for another project stays.
      withdrawn = await withdrawConsent(id, consent.kind);
    } finally {
      withdrawing = null;
    }
    // Only an answer that says the withdrawal was applied is one: anything else was not withdrawn.
    if (!withdrawn) {
      sayRefusal('', $t('web.settings.update_failed'), row);
      // The question stays, and its act takes the focus the running button lost.
      void giveFocusBack(held);
      return;
    }
    // A row withdrawn before that did not stand beside this record is the same consent, granted
    // again meanwhile: this withdrawal takes its place, so the consent keeps one row.
    const name = consentRowName(consent);
    withdrawnRows = [
      ...withdrawnRows.filter(
        (earlier) =>
          consentRowName(earlier.consent) !== name ||
          withdrawal.beside.includes(consentKey(earlier.consent)),
      ),
      withdrawal,
    ];
    withdrawAsking = null;
    // The withdrawal moved the record's revision: the next write aims at the one the runtime now
    // holds, unless another client moved a record this page has not read (then it stays a conflict).
    adoptReadRevision();
    // The acts left the row with the consent: the row itself takes the focus they held.
    void focusConsent(consent, null);
  }

  /**
   * @param consent a consent of the list
   * @param withdrawn the rows this page withdrew
   * @param refusals what the runtime refused, by row
   * @param translate the catalogue's lookup
   * @returns the line of its row: that it was withdrawn, what the runtime refused, or nothing
   */
  function consentLine(
    consent: ConsentRecord,
    withdrawn: ReadonlySet<string>,
    refusals: Record<string, string>,
    translate: Translate,
  ): FormLine {
    const row = consentKey(consent);
    if (withdrawn.has(row)) {
      return { message: translate('web.settings.consents.withdrawn'), tone: 'success' };
    }
    return { message: refusals[row] ?? '', tone: 'danger' };
  }

  function startRotate(credential: MachineCredentialStatus, mode: 'rotate' | 'replace'): void {
    rotating = credential;
    rotatingMode = mode;
    rotatingSecret = '';
    rotatingKind = credential.kind;
    tokenNotice = '';
    tokenError = '';
  }

  /**
   * Closes the dialogue of a token and drops what was typed. A store under way holds it, as a
   * running act holds a confirmation: Escape, the way back and a tab that is left close nothing
   * until the answer is there, so a refusal is said in the dialogue that asked for the store.
   */
  function closeRotate(): void {
    if (isSavingToken) return;
    rotating = null;
    rotatingSecret = '';
  }

  async function saveToken(): Promise<void> {
    if (!rotating || !rotatingSecret || isSavingToken) return;
    // The credential the operator submitted is the one the completion speaks about, even if the
    // modal is reopened meanwhile.
    const target = rotating;
    // The field is empty from here on, whatever the answer is: a token the store refused is no
    // secret to keep on the page, and the refusal is said under the field.
    const typed = rotatingSecret;
    rotatingSecret = '';
    isSavingToken = true;
    tokenError = '';
    // A rotation keeps the recorded kind; a replacement records the chosen one.
    const kind = rotatingMode === 'replace' ? rotatingKind : null;
    let result: Awaited<ReturnType<typeof storeCredential>>;
    try {
      result = await storeCredential(target.key, typed, kind);
    } finally {
      // Whatever the store answers, the dialogue can be closed again.
      isSavingToken = false;
    }
    if (result.ok) {
      tokenNotice = $t('web.settings.credentials.rotated', { key: target.key });
      rotating = null;
      rotatingSecret = '';
      // A stored credential re-reads the record, revision included: a later write that kept the old
      // revision would be a spurious conflict, unless another client moved a record meanwhile.
      adoptReadRevision();
      if (result.kindFailed || result.refreshFailed) {
        tokenError = $t('web.settings.update_failed');
      }
    } else {
      tokenError = $t('web.settings.credentials.failed', {
        cause: result.cause || $t('web.settings.update_failed'),
      });
    }
  }

  /**
   * The act an aspect of the record offers beyond _Change_ (`aspects[].acts`), by the name of the
   * link that opens the roles' later run at the steward's consent (`reconfigure:steward`), where
   * the operator asks a model about the roles. The record says it, not the state the runtime
   * stands in: a machine that is set up rests in a state that offers the settings and nothing of
   * them, and the page steps the runtime only for an act.
   */
  const STEWARD = 'steward';

  function stepName(aspect: string): string {
    return $t(`onboard.step.${stepOfAspect(aspect)}`);
  }

  /**
   * @param credential a token's status
   * @returns whether the token has expired or expires within the days the design marks
   */
  function needsAttention(credential: MachineCredentialStatus): boolean {
    return (
      credential.expired ||
      (credential.expires_in_days !== undefined &&
        credential.expires_in_days <= EXPIRY_WARNING_DAYS)
    );
  }

  /**
   * @param kind a credential kind as the wire names it
   * @returns the kind in the catalogue's words, or the kind the runtime records
   */
  function kindWord(kind: string): string {
    const key = `web.settings.credentials.kind.${kind.replace(/\s+/g, '_')}`;
    return hasMessage(key) ? $t(key) : kind;
  }

  /**
   * @param credential the token a replacement is asked for
   * @returns the kinds its provider accepts, the recorded one among them
   */
  function kindChoices(credential: MachineCredentialStatus): string[] {
    const accepted = credential.accepted_kinds ?? [];
    return accepted.includes(credential.kind) ? accepted : [credential.kind, ...accepted];
  }

  /**
   * @param credential a token's status
   * @returns the provider's name from the catalogue, or the name the runtime records
   */
  function credentialProvider(credential: MachineCredentialStatus): string {
    const key = `web.settings.credentials.provider.${credential.key}`;
    return hasMessage(key) ? $t(key) : credential.provider;
  }

  /**
   * @param credential a token's status
   * @returns the kind in the catalogue's words, or the kind the runtime records
   */
  function credentialKind(credential: MachineCredentialStatus): string {
    return kindWord(credential.kind);
  }

  function expiryLabel(credential: MachineCredentialStatus): string {
    if (credential.expired) {
      const held = credential.held_plan ? 1 : 0;
      return $t('web.settings.providers.expired', { count: held });
    }
    if (credential.expires_in_days !== undefined) {
      return $t('web.settings.providers.expires_soon', { days: credential.expires_in_days });
    }
    return $t('web.settings.providers.no_expiry');
  }

  /**
   * The place a consent was given in.
   *
   * The runtime names the console `terminal`; a device carries the label the operator gave it, so
   * only that value is a name of its own and the console token reads as the catalogue's word.
   *
   * @param consent the remembered consent
   * @returns the word or the device label
   */
  function consentChannel(consent: { channel?: string | null }): string {
    if (!consent.channel || consent.channel === 'terminal') {
      return $t('web.settings.consents.where_terminal');
    }
    return consent.channel;
  }
</script>

<!-- A failed read of the machine's settings, the same on every tab that shows them. -->
{#snippet settingsReadFailed()}
  <div data-testid="settings-read-failed">
    <ErrorState
      code={settingsError}
      actionLabel={$t('common.action.retry')}
      onAct={() => void holdingFocus(loadSettings)}
      busy={isLoadingSettings}
      titleLevel={2}
      announce={settingsAttempts > 1}
    />
  </div>
{/snippet}

<!-- Change of one aspect: its later run, the same act on the setup and on the credentials tab. -->
<!-- A value another client changed first: the question stands in the form of the setting it
     belongs to, under that form's name, and on no other tab (machine-settings.adoc, Changed
     Meanwhile). -->
{#snippet changedMeanwhile(key: string)}
  {#if conflict && conflict.key === key}
    <div class="conflict" role="alert" data-testid="conflict-dialog">
      <h3 class="conflict__title">{$t('web.settings.conflict.title')}</h3>
      <p class="conflict__line" data-testid="conflict-current">
        {$t('web.settings.conflict.current', {
          value: conflictValueWords(conflict, conflict.currentValue),
        })}
      </p>
      <p class="conflict__line" data-testid="conflict-yours">
        {$t('web.settings.conflict.yours', { value: conflictYoursWords(conflict) })}
      </p>
      <div class="conflict__actions">
        <Button variant="ghost" on:click={keepCurrentValue} data-testid="conflict-keep">
          {$t('web.settings.conflict.keep')}
        </Button>
        <Button variant="primary" on:click={applyConflictAgain} data-testid="conflict-apply">
          {$t('web.settings.conflict.apply_again')}
        </Button>
      </div>
    </div>
  {/if}
{/snippet}

{#snippet changeAspect(aspect: string)}
  <Button
    variant="ghost"
    loading={opening === aspect}
    disabled={opening !== null && opening !== aspect}
    disabledReason={$t('web.settings.aspects.opening')}
    showReason={false}
    on:click={() => void changeMachineAspect(aspect)}
    aria-label={`${$t('web.settings.aspects.change')} ${stepName(aspect)}`}
    data-testid={`change-aspect-${aspect}`}
  >
    {$t('web.settings.aspects.change')}
  </Button>
{/snippet}

<DashboardPage>
  <div class="settings-view" data-testid="settings-view">
    <div class="settings-view__header">
      <h1 class="settings-view__title">{$t('web.settings.title')}</h1>
      <div class="settings-view__actions">
        <Button
          variant="secondary"
          on:click={() => navigateTo('designer')}
          data-testid="open-designer-btn"
        >
          {$t('designer.view.title')}
        </Button>
      </div>
    </div>

    <Tabs {tabs} active={activeTab} label={$t('web.settings.tabs.label')} onSelect={chooseTab} />

    <!-- A form with a change that is not saved asks before the page is left: a route change of
         the app, a reload (components-fields.adoc, Submitting). -->
    <UnsavedChangesGuard dirty={unsavedChanges} />

    {#if activeTab === 'setup'}
      <div
        class="settings-panel"
        id="settings-panel-setup"
        role="tabpanel"
        aria-label={$t('web.settings.tab.setup')}
        data-testid="settings-panel-setup"
        tabindex="0"
      >
        {#if settingsError !== null}
          {@render settingsReadFailed()}
        {:else if isLoadingSettings}
          <p class="loading-text">{$t('web.settings.loading')}</p>
        {:else if !settings}
          <p class="empty-text">{$t('web.settings.aspects.empty')}</p>
        {:else}
          <section class="settings-section">
            <h2 class="settings-section__title">{$t('web.settings.aspects.title')}</h2>
            {#if setupAspects.length === 0}
              <p class="empty-text">{$t('web.settings.aspects.empty')}</p>
            {/if}
            <ul class="aspect-list list-rows" data-testid="aspect-list">
              {#each setupAspects as aspect (aspect.aspect)}
                <li class="aspect-row list-row" data-aspect={aspect.aspect}>
                  <span class="aspect-row__name">
                    {stepName(aspect.aspect)}
                  </span>
                  <span class="aspect-row__value">
                    <span class="aspect-row__summary"
                      >{aspectValue(aspect, settings, catalogue)}</span
                    >
                    {#if aspect.aspect === 'roles' && $runtimeStore.machineSpeech}
                      <span class="aspect-row__speech" data-testid="settings-speech-line">
                        {$t('onboard.roles.speech.title')}: {speechSummary}
                      </span>
                    {/if}
                  </span>
                  {#if aspect.acts?.includes(STEWARD)}
                    <Button
                      variant="ghost"
                      loading={opening === STEWARD}
                      disabled={opening !== null && opening !== STEWARD}
                      disabledReason={$t('web.settings.aspects.opening')}
                      showReason={false}
                      on:click={() => void changeMachineAspect(STEWARD)}
                      data-testid="ask-steward"
                    >
                      {$t('web.settings.aspects.ask_steward')}
                    </Button>
                  {/if}
                  {@render changeAspect(aspect.aspect)}
                </li>
              {/each}
            </ul>
            <p class="hint-text">{$t('web.settings.aspects.project_note')}</p>
          </section>

          <section class="settings-section" data-testid="documents-section">
            {@render changedMeanwhile('documents_mode')}
            <form
              novalidate
              data-testid="documents-form"
              bind:this={documentsElement}
              on:submit|preventDefault={submitDocuments}
            >
              <RadioGroup
                legend={$t('web.settings.documents.title')}
                name="documents_mode"
                value={documentsMode}
                onchange={editDocuments}
                options={documentsOptions}
                disabled={documentsSaving}
                testid="documents-choice"
              />
              {#if documentsChanged}
                <p class="changed-mark" data-testid="documents-changed">
                  {$t('web.settings.form.changed')}
                </p>
              {/if}
              <div class="form-footer">
                <div class="form-footer__status" data-testid="documents-form-status">
                  <FormStatus message={documentsLine.message} tone={documentsLine.tone} />
                </div>
                <div class="form-footer__acts">
                  <Button
                    variant="ghost"
                    disabled={!documentsChanged || documentsSaving}
                    on:click={resetDocumentsMode}
                    data-testid="documents-reset"
                  >
                    {$t('web.settings.form.reset')}
                  </Button>
                  <Button
                    variant="primary"
                    type="submit"
                    shortcut="sheet.save"
                    loading={documentsSaving}
                    disabled={!documentsChanged}
                    showReason={false}
                    disabledReason={documentsChanged ? null : $t('web.settings.form.unchanged')}
                    data-testid="save-documents"
                  >
                    {$t('common.action.save')}
                  </Button>
                </div>
              </div>
            </form>
          </section>
        {/if}

        <section class="settings-section" data-testid="settings-machine-units">
          <h2 class="settings-section__title">{$t('designer.machine.title')}</h2>
          {#if machineUnitsLoading}
            <Skeleton shape="card" rows={1} label={$t('web.settings.loading')} />
          {:else if machineUnitsError !== null}
            <ErrorState
              code={machineUnitsError}
              actionLabel={$t('common.action.retry')}
              onAct={() => void loadMachineWorkflows()}
              titleLevel={3}
              announce={machineUnitsAttempts > 1}
            />
          {:else if machineUnits.length === 0}
            <p class="empty-text">{$t('designer.machine.empty')}</p>
          {:else}
            <ul class="aspect-list list-rows" data-testid="machine-units-list">
              {#each machineUnits as unit (unit.name)}
                <li class="aspect-row list-row" data-testid={`machine-unit-${unit.name}`}>
                  <span class="aspect-row__name">
                    {unit.frontmatter?.display_name || unit.name}
                  </span>
                  <code class="text-xs text-muted">{unit.name}</code>
                  <Button
                    variant="ghost"
                    on:click={() =>
                      navigateTo('designer', {
                        unit: unit.name,
                        level: designerLevelOfWireLevel(unit.level_in_force),
                      })}
                    data-testid={`machine-unit-open-${unit.name}`}
                  >
                    {$t('designer.machine.open')}
                  </Button>
                </li>
              {/each}
            </ul>
          {/if}
          <!-- The act of the section, as wide as its text. -->
          <div class="section-acts">
            <Button
              variant="secondary"
              on:click={() => navigateTo('designer')}
              data-testid="machine-design-unit"
            >
              {$t('designer.machine.design')}
            </Button>
          </div>
        </section>
      </div>
    {:else if activeTab === 'access'}
      <div
        class="settings-panel"
        id="settings-panel-access"
        role="tabpanel"
        aria-label={$t('web.settings.tab.access')}
        data-testid="settings-panel-access"
        tabindex="0"
      >
        <section class="settings-section" data-testid="paired-devices-section">
          <div class="section-header">
            <div>
              <h2 class="settings-section__title">{$t('web.settings.devices.title')}</h2>
              <p class="settings-section__subtitle" data-testid="devices-summary">
                {listenerKnown
                  ? $t('web.settings.devices.summary', {
                      count: devices.length,
                      lan: lanListenerOn ? 'on' : 'off',
                    })
                  : $t('web.settings.devices.summary_unknown', { count: devices.length })}
              </p>
            </div>
            {#if devicesRead && otherDevicesCount > 0}
              <div data-testid="devices-section-acts">
                <ActionBar acts={sectionActs} onAct={() => promptRevoke('others')} />
              </div>
            {/if}
          </div>

          <div class="devices-card">
            {#if actionError}
              <p class="error-text" role="alert">{actionError}</p>
            {/if}
            {#if isLoadingDevices}
              <Skeleton shape="card" rows={3} label={$t('web.settings.devices.loading')} />
            {:else if loadError !== null}
              <ErrorState
                code={loadError}
                actionLabel={$t('common.action.retry')}
                onAct={() => loadData()}
                titleLevel={3}
                announce={hasShownDevices || loadAttempts > 1}
              />
            {:else if devices.length === 0}
              <p class="empty-text" data-testid="empty-devices">{$t('devices.list.empty')}</p>
            {:else}
              <!-- svelte-ignore a11y_no_noninteractive_tabindex -->
              <!-- The table keeps every column at every width and scrolls sideways inside its own
                   area (components.adoc, DataTable): a scroll area is a keyboard stop of its own
                   (WCAG 2.1.1) and a named region, so the stop is announced as the table's. -->
              <div
                class="devices-scroll"
                bind:this={devicesArea}
                role="region"
                aria-label={$t('web.settings.devices.title')}
                tabindex="0"
              >
                <table class="devices-table" data-testid="devices-table">
                  <thead>
                    <tr>
                      <th>{$t('web.settings.devices.column_device')}</th>
                      <th>{$t('web.settings.devices.column_paired')}</th>
                      <th>{$t('web.settings.devices.column_last_used')}</th>
                      <th>{$t('web.settings.devices.column_action')}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {#each devices as device (device.device_id)}
                      <tr
                        data-testid={`device-row-${device.device_id}`}
                        data-device={device.device_id}
                      >
                        <td>
                          {#if renamingId === device.device_id}
                            <form
                              class="rename-inline"
                              novalidate
                              on:submit|preventDefault={() =>
                                holdingFocus(() => saveRename(device.device_id))}
                            >
                              <TextField
                                inline
                                look="bare"
                                class="rename-input"
                                bind:value={renameValue}
                                bind:element={renameField}
                                onkeydown={(event) => renameKey(event, device.device_id)}
                                testid={`rename-input-${device.device_id}`}
                                aria-label={$t('web.settings.devices.new_label')}
                              />
                              <Button
                                variant="primary"
                                type="submit"
                                loading={renameSaving.has(device.device_id)}
                                disabled={renameValue.trim() === ''}
                                disabledReason={$t('web.settings.devices.rename_empty')}
                                data-testid={`save-rename-${device.device_id}`}
                              >
                                {$t('common.action.save')}
                              </Button>
                              <Button
                                variant="ghost"
                                disabled={renameSaving.has(device.device_id)}
                                on:click={() => cancelRename(device.device_id)}
                              >
                                {$t('web.settings.devices.cancel')}
                              </Button>
                            </form>
                          {:else}
                            <strong class="device-label">{device.label}</strong>
                            {#if isThisBrowser(device, thisDeviceLabel)}
                              <span class="this-one-marker" data-testid="this-browser-badge">
                                <Marker kind="this_one" />
                              </span>
                            {/if}
                          {/if}
                        </td>
                        <td class="text-secondary">
                          {$t('devices.list.paired', { date: formatDate(device.created_at) })}
                          {#if device.paired_from}
                            · {$t('devices.list.from', { from: device.paired_from })}
                          {/if}
                        </td>
                        <td class="text-secondary" title={formatDateTime(device.last_used_at)}>
                          <span class="visually-hidden">{formatDateTime(device.last_used_at)}</span>
                          {$t(lastUsedKey(device.last_used_at), {
                            time: formatLastUsedAt(device.last_used_at),
                          })}
                        </td>
                        <td class="device-acts">
                          <!-- The row's other acts are hidden while its name is edited
                             (components-fields.adoc, One Form Shape). -->
                          {#if renamingId !== device.device_id}
                            <ActionBar
                              acts={actsOfDevice(device)}
                              onAct={(id) => chooseDeviceAct(device, id)}
                            />
                          {/if}
                        </td>
                      </tr>
                    {/each}
                  </tbody>
                </table>
              </div>
            {/if}
          </div>

          <p class="terminal-note">{$t('devices.list.terminal_note')}</p>

          <div class="listener-bar" data-testid="listener-bar">
            <span class="listener-status" data-testid="listener-status">
              {$t(listenerKnown ? 'devices.list.listener' : 'devices.list.listener_unknown', {
                state: lanListenerOn ? 'on' : 'off',
              })}.
            </span>
            <div class="listener-actions">
              <Button
                variant="ghost"
                on:click={() => (lanModalOpen = true)}
                bind:buttonElement={listenerDetails}
                data-testid="lan-details-button"
              >
                {$t('entry.lan.show')}
              </Button>
              {#if listenerKnown && lanListenerOn}
                <Button
                  variant="secondary"
                  on:click={() => {
                    // A browser on the network loses its own access with the listener: it asks first.
                    if (loopbackSession) {
                      void holdingFocus(turnListenerOff);
                    } else {
                      listenerOffPending = true;
                    }
                  }}
                  loading={listenerTurningOff}
                  data-testid="listener-off-button"
                >
                  {$t('devices.act.listener_off')}
                </Button>
              {/if}
            </div>
          </div>
          <div
            class="status-slot"
            class:status-slot--empty={!listenerNotice}
            data-testid="listener-notice"
          >
            <FormStatus message={listenerNotice} tone="success" />
          </div>
        </section>
      </div>
    {:else if activeTab === 'credentials'}
      <div
        class="settings-panel"
        id="settings-panel-credentials"
        role="tabpanel"
        aria-label={$t('web.settings.tab.credentials')}
        data-testid="settings-panel-credentials"
        tabindex="0"
      >
        {#if settingsError !== null}
          {#if tokenNotice}
            <!-- A token that was stored while its list could not be read again: both are said. -->
            <div class="status-slot" data-testid="token-notice">
              <FormStatus message={tokenNotice} tone="success" />
            </div>
          {/if}
          {@render settingsReadFailed()}
        {:else if isLoadingSettings}
          <p class="loading-text">{$t('web.settings.loading')}</p>
        {:else if !settings}
          <p class="empty-text">{$t('web.settings.aspects.empty')}</p>
        {:else}
          <section class="settings-section">
            <h2 class="settings-section__title">{$t('web.settings.aspects.title')}</h2>
            <ul class="aspect-list list-rows" data-testid="aspect-list-credentials">
              {#each credentialAspects as aspect (aspect.aspect)}
                <li class="aspect-row list-row" data-aspect={aspect.aspect}>
                  <span class="aspect-row__name">
                    {stepName(aspect.aspect)}
                  </span>
                  <span class="aspect-row__value">
                    <span class="aspect-row__summary"
                      >{aspectValue(aspect, settings, catalogue)}</span
                    >
                  </span>
                  {@render changeAspect(aspect.aspect)}
                </li>
              {/each}
            </ul>
            <p class="hint-text">{$t('web.settings.aspects.project_note')}</p>
          </section>

          <section class="settings-section" data-testid="credentials-section">
            <h2 class="settings-section__title">{$t('web.settings.credentials.title')}</h2>
            {#if settings.credentials.length === 0}
              <p class="empty-text">{$t('web.settings.credentials.none')}</p>
              <CredentialEntry
                credentialKey="github"
                label={$t('web.settings.credentials.provider.github')}
                on:saved={(event) => void tokenStored(event.detail.key)}
              />
            {:else}
              <ul class="credential-list list-rows" bind:this={credentialList}>
                {#each settings.credentials as credential (credential.key)}
                  <li
                    class="credential-row list-row"
                    data-credential={credential.key}
                    tabindex="-1"
                  >
                    <span class="credential-row__main">
                      {credentialProvider(credential)} · {credentialKind(credential)}
                    </span>
                    <span
                      class="credential-row__expiry"
                      class:warn={needsAttention(credential)}
                      data-testid={`expiry-${credential.key}`}
                    >
                      {#if needsAttention(credential)}
                        <Icon name="state.alert" size={16} />
                      {/if}
                      {expiryLabel(credential)}
                    </span>
                    <span class="credential-row__acts">
                      <Button
                        variant="ghost"
                        on:click={() => startRotate(credential, 'rotate')}
                        data-testid={`rotate-${credential.key}`}
                      >
                        {$t('web.settings.credentials.rotate')}
                      </Button>
                      <Button
                        variant="ghost"
                        on:click={() => startRotate(credential, 'replace')}
                        data-testid={`replace-${credential.key}`}
                      >
                        {$t('web.settings.credentials.replace')}
                      </Button>
                    </span>
                  </li>
                {/each}
              </ul>
            {/if}

            <div
              class="status-slot"
              class:status-slot--empty={!tokenNotice}
              data-testid="token-notice"
            >
              <FormStatus message={tokenNotice} tone="success" />
            </div>
            {#if tokenError}
              <p class="error-text" role="alert">{tokenError}</p>
            {/if}
          </section>
        {/if}
      </div>
    {:else if activeTab === 'consents'}
      <div
        class="settings-panel"
        id="settings-panel-consents"
        role="tabpanel"
        aria-label={$t('web.settings.tab.consents')}
        data-testid="settings-panel-consents"
        tabindex="0"
      >
        {#if settingsError !== null}
          {@render settingsReadFailed()}
        {:else if isLoadingSettings}
          <p class="loading-text">{$t('web.settings.loading')}</p>
        {:else if !settings}
          <p class="empty-text">{$t('web.settings.aspects.empty')}</p>
        {:else}
          <section class="settings-section" data-testid="consents-section">
            <h2 class="settings-section__title">{$t('web.settings.consents.title')}</h2>
            {#if consentRows.length === 0}
              <p class="empty-text" data-testid="no-consents">{$t('web.settings.consents.none')}</p>
            {:else}
              <ul class="consent-list list-rows" bind:this={consentList}>
                {#each consentRows as consent (consentKey(consent))}
                  {@const row = consentKey(consent)}
                  {@const line = consentLine(consent, withdrawnKeys, withdrawErrors, $t)}
                  <!-- The row takes the focus once its acts left it with the consent. -->
                  <li
                    class="consent-row list-row"
                    data-consent={consent.kind}
                    data-consent-row={consentRowName(consent)}
                    data-consent-key={row}
                    data-testid={`consent-row-${consent.kind}`}
                    tabindex="-1"
                  >
                    {#if withdrawAsking === row}
                      <!-- `settings.withdraw`, in place: the consent by its title and where it is
                           asked again, with the way back before the act. -->
                      <span class="consent-row__question">
                        <span class="consent-row__ask">
                          {$t('common.consent.withdraw.title', {
                            action: consentTitle(consent, catalogue),
                          })}
                        </span>
                        <span class="consent-row__where">
                          {$t('common.consent.withdraw.asked_again', {
                            where: consentAskedIn(consent, catalogue),
                          })}
                        </span>
                      </span>
                    {:else}
                      <span>{consentTitle(consent, catalogue)}</span>
                      {#if !withdrawnKeys.has(row)}
                        <span class="consent-row__where">
                          {formatTime(consent.granted_at, 'short', $currentLocale)} · {consentChannel(
                            consent,
                          )}
                        </span>
                        {#if consent.project}
                          <span class="consent-row__where">
                            {consent.project}
                            {#if consent.script_count !== undefined}
                              · {$t('web.settings.consents.scripts', {
                                count: consent.script_count,
                              })}
                            {/if}
                          </span>
                        {/if}
                      {/if}
                    {/if}
                    <!-- The row's line: its region stands with the row, so the result is heard. -->
                    <span class="consent-row__line" class:consent-row__line--empty={!line.message}>
                      <FormStatus message={line.message} tone={line.tone} />
                    </span>
                    {#if withdrawAsking === row}
                      <span class="consent-row__acts">
                        <Button
                          variant="ghost"
                          disabled={withdrawing !== null}
                          on:click={() => keepConsent(consent)}
                          data-part="keep"
                          data-testid={`withdraw-keep-${consent.kind}`}
                        >
                          {$t('common.consent.withdraw.keep')}
                        </Button>
                        <Button
                          variant="secondary"
                          loading={withdrawing !== null}
                          on:click={() => withdraw(consent)}
                          data-testid={`withdraw-confirm-${consent.kind}`}
                        >
                          {$t('common.consent.withdraw.action')}
                        </Button>
                      </span>
                    {:else if !withdrawnKeys.has(row)}
                      <Button
                        variant="ghost"
                        disabled={!addressesOneConsent(consent.consent_id)}
                        disabledReason={$t('common.consent.withdraw.no_id')}
                        on:click={() => askWithdraw(consent)}
                        data-part="withdraw"
                        data-testid={`withdraw-${consent.kind}`}
                      >
                        {$t('web.settings.consents.withdraw')}
                      </Button>
                    {/if}
                  </li>
                {/each}
              </ul>
            {/if}
          </section>
        {/if}
      </div>
    {:else if activeTab === 'browser'}
      <div
        class="settings-panel"
        id="settings-panel-browser"
        role="tabpanel"
        aria-label={$t('web.settings.tab.browser')}
        data-testid="settings-panel-browser"
        tabindex="0"
      >
        <BrowserSettingsView />
      </div>
    {:else}
      <div
        class="settings-panel"
        id="settings-panel-retention"
        role="tabpanel"
        aria-label={$t('web.settings.tab.retention')}
        data-testid="settings-panel-retention"
        tabindex="0"
      >
        {#if settingsError !== null}
          {@render settingsReadFailed()}
        {:else if isLoadingSettings}
          <p class="loading-text">{$t('web.settings.loading')}</p>
        {:else if !settings}
          <p class="empty-text">{$t('web.settings.aspects.empty')}</p>
        {:else}
          <section class="settings-section" data-testid="cleanup-section">
            <h2 class="settings-section__title">{$t('web.settings.cleanup.title')}</h2>
            {@render changedMeanwhile('cleanup_durations')}
            <form
              novalidate
              data-testid="cleanup-form"
              bind:this={cleanupElement}
              on:submit|preventDefault={submitCleanup}
            >
              <!-- Set back to a record, the fields are drawn anew: a never of the record shows
                   over a field that was left empty. -->
              {#key cleanupEpoch}
                {#each CLEANUP_CATEGORY_ORDER as key (key)}
                  {@const kind = kindOfCategory(key)}
                  {@const reminder = key === REMIND_KEY}
                  <!-- The never box of the field reports itself here: the field's own report of
                       `null` cannot tell the box from an emptied field. -->
                  <div class="field-row" on:change={(event) => chooseNever(key, event)}>
                    <NumberField
                      id={cleanupFieldId(key)}
                      name={key}
                      value={fieldValue(cleanupValues[key])}
                      label={reminder
                        ? $t('web.settings.cleanup.remind')
                        : $t('system.cleanup.durations.kind', { kind })}
                      unit={$t(
                        reminder ? 'web.settings.cleanup.days_after' : 'web.settings.cleanup.days',
                      )}
                      allowNever={!reminder}
                      never={cleanupValues[key] === NEVER_CHOSEN}
                      disabled={cleanupSaving}
                      error={cleanupErrors[key]}
                      oninput={(event) => editCleanup(key, numberOf(event.currentTarget.value))}
                      onchange={(value) => commitCleanup(key, value)}
                      onblur={() => cleanupForm.onFieldBlur(key)}
                      testid={cleanupFieldId(key)}
                    />
                    {#if changedCategories.includes(key)}
                      <span class="changed-mark" data-testid={`cleanup-changed-${kind}`}>
                        {$t('web.settings.form.changed')}
                      </span>
                    {/if}
                  </div>
                {/each}
              {/key}
              <p class="hint-text">{$t('web.settings.cleanup.hint')}</p>
              <div class="form-footer">
                <div class="form-footer__status" data-testid="cleanup-form-status">
                  <FormStatus message={cleanupLine.message} tone={cleanupLine.tone} />
                </div>
                <div class="form-footer__acts">
                  <Button
                    variant="ghost"
                    disabled={!cleanupChanged || cleanupSaving}
                    on:click={resetCleanup}
                    data-testid="cleanup-reset"
                  >
                    {$t('web.settings.form.reset')}
                  </Button>
                  <Button
                    variant="primary"
                    type="submit"
                    shortcut="sheet.save"
                    loading={cleanupSaving}
                    disabled={!cleanupChanged || cleanupInvalid !== null}
                    showReason={false}
                    disabledReason={cleanupInvalid ??
                      (cleanupChanged ? null : $t('web.settings.form.unchanged'))}
                    data-testid="save-cleanup"
                  >
                    {$t('web.settings.cleanup.save')}
                  </Button>
                </div>
              </div>
            </form>
          </section>
        {/if}
      </div>
    {/if}

    {#if lanModalOpen}
      <LanListenerModal onClose={() => (lanModalOpen = false)} onChanged={loadData} />
    {/if}

    <ConfirmDialog
      open={pendingRevokeTarget !== null}
      title={revokeTitleText}
      consequences={revokeConsequenceList}
      actionLabel={pendingRevokeTarget === 'others'
        ? $t('devices.revoke.others_action', { count: otherDevicesCount })
        : $t('devices.revoke.action')}
      cancelLabel={pendingRevokeTarget === 'others'
        ? $t('devices.revoke.others_keep', { count: otherDevicesCount })
        : $t('devices.revoke.keep')}
      typedName={pendingRevokeTarget === 'others' ? (thisLabel ?? '') : undefined}
      typedFor={pendingRevokeTarget === 'others' ? otherDeviceIds : undefined}
      busy={revoking}
      onConfirm={confirmRevoke}
      onClose={cancelRevoke}
    >
      {#if revokeError}
        <p class="error-text" role="alert" data-testid="revoke-error">{revokeError}</p>
      {/if}
    </ConfirmDialog>

    <ConfirmDialog
      open={listenerOffPending}
      title={$t('devices.listener_off.confirm_title')}
      consequences={[$t('devices.listener_off.confirm_explain')]}
      actionLabel={$t('devices.act.listener_off')}
      cancelLabel={$t('entry.lan.keep')}
      onConfirm={() => {
        listenerOffPending = false;
        void holdingFocus(turnListenerOff);
      }}
      onClose={() => (listenerOffPending = false)}
    />

    <Dialog
      open={rotating !== null}
      title={rotating
        ? $t(
            rotatingMode === 'replace'
              ? 'web.settings.credentials.replace_title'
              : 'web.settings.credentials.rotate_title',
            { key: credentialProvider(rotating) },
          )
        : ''}
      onClose={closeRotate}
      testid="rotate-modal"
    >
      {#if rotating}
        <dl class="rotate-details">
          <div class="rotate-details__row">
            <dt>
              {$t('web.settings.credentials.entry', {
                key: credentialProvider(rotating),
                provider: rotating.provider,
              })}
            </dt>
            <dd>
              {$t(
                rotatingMode === 'replace'
                  ? 'web.settings.credentials.replace_explain'
                  : 'web.settings.credentials.rotate_explain',
              )}
            </dd>
          </div>
          <div class="rotate-details__row">
            <dt>
              {$t('web.settings.credentials.now', {
                kind: credentialKind(rotating),
                expiry: expiryLabel(rotating),
              })}
            </dt>
            <dd></dd>
          </div>
        </dl>

        {#if loopbackSession}
          {#if rotatingMode === 'replace'}
            <SelectField
              id="replace-kind"
              bind:value={rotatingKind}
              label={$t('web.settings.credentials.kind')}
              options={kindOptions}
              testid="replace-kind"
            />
          {/if}
          <SecretField
            id="rotate-secret"
            bind:value={rotatingSecret}
            label={$t('web.settings.credentials.secret')}
            hint={tokenStore
              ? $t('web.settings.credentials.stored', { store: tokenStore })
              : $t('web.settings.credentials.secret_hint')}
            testid="rotate-secret"
          />
        {:else}
          <!-- On the network listener the input is replaced by the command that fits the act
             (machine-settings.adoc, A Token Rotated or Replaced). -->
          <p class="terminal-command" data-testid="rotate-terminal">
            {$t('web.settings.credentials.lan', {
              command: `pm-operator credentials ${rotatingMode === 'replace' ? 'set' : 'rotate'} ${rotating.key}`,
            })}
          </p>
        {/if}

        {#if tokenError}
          <p class="error-text" role="alert" data-testid="rotate-error">{tokenError}</p>
        {/if}
      {/if}

      <svelte:fragment slot="footer">
        <Button
          variant="ghost"
          disabled={isSavingToken}
          on:click={closeRotate}
          data-testid="rotate-cancel"
        >
          {$t('web.settings.back')}
        </Button>
        {#if loopbackSession}
          <Button
            variant="primary"
            disabled={!rotatingSecret}
            disabledReason={isSavingToken ? undefined : $t('onboard.providers.credentials.empty')}
            loading={isSavingToken}
            on:click={saveToken}
            data-testid="rotate-save"
          >
            {$t('web.settings.credentials.store')}
          </Button>
        {/if}
      </svelte:fragment>
    </Dialog>
  </div>
</DashboardPage>

<style>
  .visually-hidden {
    position: absolute;
    width: 1px;
    height: 1px;
    padding: 0;
    margin: -1px;
    overflow: hidden;
    clip: rect(0, 0, 0, 0);
    white-space: nowrap;
    border: 0;
  }

  .settings-view {
    /* The dashboard template owns the page's width and its inset; the view spans its grid. */
    grid-column: 1 / -1;
    min-inline-size: 0;
  }

  .settings-view__header {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-3);
    justify-content: space-between;
    align-items: center;
    margin-bottom: var(--space-6);
  }

  .settings-view__title {
    font-size: var(--text-2xl);
    font-weight: 700;
    color: var(--color-text-primary);
  }

  .settings-view__actions {
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  .settings-panel {
    margin-top: var(--space-6);
  }

  /* The browser tab is one form; its content keeps the reading measure below. */
  #settings-panel-browser {
    max-width: 480px;
  }

  .settings-panel:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .settings-section {
    margin-bottom: var(--space-8);
  }

  /*
   * The dashboard page is 1440 px wide; the reading measure the design names for a reading column
   * (`README.adoc`, the content bound, 480 px) belongs to the form content, never to the section:
   * the paired-devices table keeps the dashboard's width instead of sitting in a 480 px scroller.
   */
  .settings-section :global(.field),
  .settings-section :global(.radio-group),
  .settings-section :global(.credential-entry),
  .settings-section .field-row {
    max-width: 480px;
  }

  .section-header {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-3);
    justify-content: space-between;
    align-items: center;
    margin-bottom: var(--space-4);
  }

  .settings-section__title {
    font-size: var(--text-lg);
    font-weight: 600;
    color: var(--color-text-primary);
    margin-bottom: var(--space-3);
  }

  .settings-section__subtitle {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .aspect-list,
  .consent-list,
  .credential-list {
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .aspect-row,
  .consent-row,
  .credential-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
    padding-block: var(--space-2);
    background-color: transparent;
    border: 0;
    border-block-end: 1px solid var(--color-border);
    border-radius: 0;
  }

  .aspect-row__name {
    font-weight: 600;
    min-width: 9rem;
  }

  .aspect-row__value,
  .consent-row__where,
  .credential-row__main {
    flex: 1 1 14rem;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  /* The question a withdrawal asks, in the place of the row's own line. */
  .consent-row__question {
    display: flex;
    flex: 1 1 14rem;
    flex-direction: column;
    gap: var(--space-1);
  }

  .consent-row__ask {
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
  }

  .consent-row__line {
    flex: 1 1 14rem;
  }

  /* An empty line takes no room: it stands in the row only so that its message is announced. */
  .consent-row__line--empty {
    flex: 0 0 0;
  }

  .consent-row__line--empty :global(.form-status) {
    min-block-size: 0;
  }

  .consent-row__acts {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    margin-inline-start: auto;
  }

  .consent-row:focus-visible,
  .credential-row:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .aspect-row__speech {
    display: block;
    color: var(--color-text-secondary);
  }

  .credential-row__expiry {
    display: inline-flex;
    align-items: center;
    gap: var(--space-1);
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  /* The mark's colour stands after the row's own, so a token that needs a look reads as one. */
  .credential-row__expiry.warn {
    color: var(--color-attention-text);
  }

  .terminal-command {
    font-size: var(--text-sm);
    color: var(--color-text-primary);
    overflow-wrap: anywhere;
  }

  .credential-row__acts {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    margin-inline-start: auto;
  }

  .devices-card {
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
  }

  /* The table's own scroll area: a narrow page scrolls the table sideways and keeps every column. */
  .devices-scroll {
    /* A text for screen readers only is taken out of the flow: the area holds it, so it scrolls
       with its cell and does not widen the page. */
    position: relative;
    overflow: auto;
    max-inline-size: 100%;
    border-radius: inherit;
  }

  .devices-scroll:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .devices-table {
    width: 100%;
    border-collapse: collapse;
    font-size: var(--text-sm);
  }

  .devices-table th,
  .devices-table td {
    padding: var(--space-3) var(--space-4);
    text-align: left;
    border-bottom: 1px solid var(--color-border);
    /* A cell keeps its line: the area scrolls instead of crushing a column. */
    white-space: nowrap;
  }

  /* The row's act and its menu stand on one line at every width. */
  .device-acts {
    --action-bar-wrap: nowrap;
  }

  .devices-table th {
    background-color: var(--color-bg-subtle);
    font-weight: 600;
    color: var(--color-text-secondary);
  }

  .device-label {
    color: var(--color-text-primary);
  }

  .text-secondary {
    color: var(--color-text-secondary);
  }

  .this-one-marker {
    display: inline-flex;
    margin-left: var(--space-2);
  }

  .rename-inline {
    display: flex;
    /* The field, Save and Cancel stay on one line (components-fields.adoc, One Form Shape). */
    flex-wrap: nowrap;
    align-items: center;
    gap: var(--space-2);
  }

  /* The field of the row being renamed, bound to the row's own form. */
  .rename-inline :global(.rename-input) {
    padding: var(--space-1) var(--space-2);
    font-size: var(--text-sm);
    border: 1px solid var(--control-border);
    border-radius: var(--radius-sm);
    background-color: var(--color-bg-surface);
    color: var(--color-text-primary);
  }

  .terminal-note {
    margin-top: var(--space-2);
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .listener-bar {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-3);
    align-items: center;
    justify-content: space-between;
    margin-top: var(--space-4);
    padding: var(--space-3) var(--space-4);
    background-color: var(--color-bg-subtle);
    border-radius: var(--radius-md);
    border: 1px solid var(--color-border);
  }

  .listener-status {
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .listener-actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
  }

  .status-slot {
    margin-top: var(--space-2);
  }

  /* An empty region takes no room: it stands in the page only so that its message is announced. */
  .status-slot--empty {
    margin-top: 0;
  }

  .status-slot--empty :global(.form-status) {
    min-block-size: 0;
  }

  .error-text {
    color: var(--color-danger);
    font-size: var(--text-sm);
    padding: var(--space-3) var(--space-4);
    margin: 0;
  }

  .empty-text,
  .loading-text {
    padding: var(--space-6) var(--space-4);
    text-align: center;
    color: var(--color-text-secondary);
  }

  .field-row {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-start;
    gap: var(--space-3);
    margin-bottom: var(--space-3);
  }

  .field-row > :first-child {
    flex: 1 1 20rem;
  }

  .changed-mark {
    font-size: var(--text-xs);
    font-weight: var(--weight-medium);
    color: var(--color-brand);
    background-color: var(--color-brand-subtle);
    border-radius: var(--radius-sm);
    padding: 1px var(--space-2);
    margin: 0;
  }

  /*
   * The form's line and its acts on one row; where the row is too narrow for both, the acts go
   * under the line, so the sentence is never squeezed onto several lines beside them.
   */
  .form-footer {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    margin-top: var(--space-3);
  }

  .form-footer__status {
    flex: 1 0 auto;
    max-inline-size: 100%;
  }

  .form-footer__acts {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    margin-inline-start: auto;
  }

  /* The act of a section stands at the start of its row, as wide as its text. */
  .section-acts {
    display: flex;
    justify-content: flex-start;
    margin-top: var(--space-3);
  }

  .hint-text {
    margin-top: var(--space-2);
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .warn {
    color: var(--color-attention-text);
  }

  .conflict {
    padding: var(--space-4);
    margin-top: var(--space-4);
    margin-bottom: var(--space-6);
    background-color: var(--color-attention-subtle);
    border: 1px solid var(--color-attention);
    border-radius: var(--radius-md);
  }

  .conflict__title {
    font-size: var(--text-base);
    font-weight: 600;
    color: var(--color-attention-text);
    margin-bottom: var(--space-2);
  }

  .conflict__line {
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .conflict__actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: var(--space-3);
    margin-top: var(--space-3);
  }

  .rotate-details {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    margin-bottom: var(--space-4);
  }

  .rotate-details__row {
    display: grid;
    grid-template-columns: 1fr;
    gap: var(--space-1);
    font-size: var(--text-sm);
  }

  .rotate-details__row dt {
    color: var(--color-text-secondary);
    font-weight: 600;
  }

  .rotate-details__row dd {
    color: var(--color-text-primary);
  }

  @media (max-width: 767px) {
    .aspect-row__name {
      min-width: 0;
    }

    .conflict__actions {
      flex-direction: column-reverse;
      align-items: stretch;
    }
  }
</style>
