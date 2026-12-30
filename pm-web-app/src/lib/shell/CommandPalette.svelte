<script lang="ts">
  import { onDestroy, onMount, untrack } from 'svelte';
  import { cancelOpenedHeadingWait, focusOpenedHeading } from '../navigation/openedHeading';
  import { runtimeStore } from '../stores/runtime';
  import { get } from 'svelte/store';
  import { t } from '../i18n';
  import {
    registerShortcuts,
    isTextEntryTarget,
    formatShortcutHint,
    shortcutsStore,
    singleKeyShortcutsEnabled,
  } from '../components/shortcuts';
  import { MACHINE_ID } from '../api/decisionAddress';
  import { openShortcutHelp } from '../components/ShortcutHelp.svelte';
  import {
    closeCommandPalette,
    commandPaletteOpen,
    groupFindMatches,
    openCommandPalette,
    resetSearchIndex,
    readSearchTextAgain,
    searchIndexStore,
    setSearchText,
  } from '../stores/searchIndex';
  import type { FindGroup, FindKind, FindMatch } from '../stores/searchIndex';
  import {
    openCompletionReport,
    openEndedPlanView,
    openEpicView,
    openPlanView,
    openProjectInExplorer,
    pushRoute,
  } from '../stores/runtime';
  import { openStartWork } from '../stores/start';
  import { isConfirmingEnter } from '../utils/ime';
  import { stripControlSequences } from '../utils/outputSafety';
  import { uniqueId } from '../utils/uniqueId';
  import Button from '../components/Button.svelte';
  import TextField from '../components/TextField.svelte';
  import KindMark from '../components/KindMark.svelte';
  import SubjectMark from '../components/SubjectMark.svelte';

  /**
   * The command palette (UX-P-02, UC-PLN-8): the search button of the top bar and `Ctrl+K`/`⌘K` or
   * `/` open one field over the view, never a route.
   *
   * The field sends its text to the runtime's find after the pause in the typing, and the panel
   * shows what comes back in the order served: the running work grouped by kind, each kind headed
   * once, and the ended work of every kind after it under the one heading "ended". Every title is
   * a text node after its control sequences are removed; an act is offered for the project a match
   * names, so a search can end in starting work there. `↑`/`↓` move, `Enter` opens, `Esc` closes
   * and returns to the view the panel was opened from.
   */

  /** An act the panel offers beside the matches. */
  interface ActRow {
    key: string;
    kind: 'act';
    label: string;
    projectId: string;
  }

  /** One match, as the panel draws and opens it. */
  interface MatchRow {
    key: string;
    kind: FindKind;
    match: FindMatch;
  }

  type Row = ActRow | MatchRow;

  /** The id of the panel's title, for `aria-labelledby`. */
  const titleId = uniqueId('command-palette-title');

  /** The text of the field; the store holds the text the matches belong to. */
  let text = $state('');

  /** The one field, so a key that is not text can return the focus to it. */
  let field = $state<HTMLInputElement | undefined>(undefined);

  /** The panel's own element: the box the focus stays in. */
  let panel = $state<HTMLElement | undefined>(undefined);

  /**
   * The row the operator moved to, anchored to its kind and id, never to its position, with the
   * query it was chosen in: it stands for that query's answers only, so a read of the same text
   * keeps it and another search starts at its first match (`needs-and-find.adoc`).
   */
  let chosen = $state<{ key: string; query: string } | null>(null);

  /** @param key the row the operator moved to, or `null` for none */
  function choose(key: string | null): void {
    chosen = key === null ? null : { key, query: $searchIndexStore.text };
  }

  // A choice ends with its query: typing another text and then the first one again is a new
  // search, which starts at its first match, not at the row chosen before.
  onDestroy(
    searchIndexStore.subscribe((index) => {
      if (chosen !== null && chosen.query !== index.text) chosen = null;
    }),
  );

  /** The one-line answer for an Enter on an empty field. */
  let notice = $state('');

  /** The control the focus returns to when the panel leaves the document. */
  let returnFocus: HTMLElement | null = null;
  /** Whether the panel closed by opening a navigation result (VA-49: focus moves to the heading). */
  let navigated = false;

  /** @param value a title the runtime serves @returns it as plain text, without control sequences */
  function plain(value: string | null | undefined): string {
    return stripControlSequences(value);
  }

  /**
   * @param match a decision
   * @returns its address across scopes: another scope can ask a question of the same id. A decision that
   *   belongs to no project is the machine's
   */
  function decisionIdOf(match: FindMatch): string {
    const scope = match.plan?.id ?? match.epic?.id ?? match.project?.id ?? MACHINE_ID;
    return match.id.includes('/') ? match.id : `${scope}/${match.id}`;
  }

  /** @param match a match @returns the stable key the selection is anchored to */
  function matchKey(match: FindMatch): string {
    const id = match.kind === 'decision' ? decisionIdOf(match) : match.id;
    return `${match.ended ? 'ended:' : ''}${match.kind}:${id}`;
  }

  /** A place a match names: a project, an epic or a plan. */
  type Place = FindMatch['project'];

  /** @param place a place a match names @returns its title, or its id where the runtime serves none */
  function placeName(place: Place): string {
    return plain(place?.title) || plain(place?.id);
  }

  /**
   * @param match a match
   * @returns the places above it, outermost first: none for a project, the project for an epic, the
   *   project and the epic for a plan, and all three for a decision or a report
   */
  function placesOf(match: FindMatch): Place[] {
    switch (match.kind) {
      case 'project':
        return [];
      case 'epic':
        return [match.project];
      case 'plan':
        return [match.project, match.epic];
      default:
        return [match.project, match.epic, match.plan];
    }
  }

  /**
   * @param match a match
   * @returns where it belongs, as the names the runtime serves, without the match's own title
   */
  function locationOf(match: FindMatch): string {
    return placesOf(match)
      .map(placeName)
      .filter((part) => part.length > 0)
      .join(' › ');
  }

  /** The matches the runtime served, in its order, one entry per object. */
  const matches = $derived.by<FindMatch[]>(() => {
    const seen = new Set<string>();
    const unique: FindMatch[] = [];
    for (const match of $searchIndexStore.matches) {
      // A running and an ended plan with one id select different outcomes; keep both, dedupe only
      // the same lifecycle entry (`matchKey` carries the ended marker).
      const key = matchKey(match);
      if (seen.has(key)) continue;
      seen.add(key);
      unique.push(match);
    }
    return unique;
  });

  /** The acts the answer offers: one per project it names. */
  const acts = $derived.by<ActRow[]>(() =>
    matches
      .filter((match) => match.kind === 'project')
      .map((match) => {
        const projectId = match.project?.id ?? match.id;
        const project = plain(match.project?.title ?? match.title);
        return {
          key: `act:${projectId}`,
          kind: 'act' as const,
          label: $t('start.plan.title', { project }),
          projectId,
        };
      }),
  );

  /** Every row the keyboard walks: the matches in the runtime's order first, then the acts. */
  const rows = $derived<Row[]>([
    ...matches.map((match): MatchRow => ({ key: matchKey(match), kind: match.kind, match })),
    ...acts,
  ]);

  /** The running matches grouped by kind in the order served, then the ended ones as one group. */
  const groups = $derived(groupFindMatches(matches));

  /** The prefix of a group heading's id, unique to this panel. */
  const groupTitlePrefix = uniqueId('command-palette-group');

  /** @param index a row's position @returns the DOM id the active descendant names */
  function optionId(index: number): string {
    return `command-palette-option-${index}`;
  }

  /**
   * One id per row key, built once per answer: an option's id comes from its row key through this
   * map, never from a scan of the rows for every row that renders.
   */
  const optionIds = $derived(new Map(rows.map((row, index) => [row.key, optionId(index)])));

  /**
   * The row the keyboard acts on: the one the operator moved to while the answer carries it, and
   * the first row otherwise, so Enter always has somewhere to go.
   */
  const selectedKey = $derived(
    chosen !== null && chosen.query === $searchIndexStore.text && optionIds.has(chosen.key)
      ? chosen.key
      : (rows[0]?.key ?? null),
  );

  /** The id of the row the field's active descendant names, or `undefined` for no row. */
  const selectedOptionId = $derived(selectedKey === null ? undefined : optionIds.get(selectedKey));

  /** @param index a group's position @returns the id of the heading that names it */
  function groupTitleId(index: number): string {
    return `${groupTitlePrefix}-${index}`;
  }

  /**
   * @param group a group of matches
   * @returns what identifies it in the answer: its kind, or that it is the ended one, with its
   *   first match, since the served order may head one kind twice
   */
  function groupKey(group: FindGroup): string {
    const first = group.matches[0];
    return `${group.kind ?? 'ended'}:${first ? matchKey(first) : ''}`;
  }

  // The selection moves through the list, so the row it now names is brought into view. A document
  // without the method (a test's jsdom) keeps the selection as it is.
  $effect(() => {
    const id = selectedOptionId;
    const option = id ? document.getElementById(id) : null;
    if (option && typeof option.scrollIntoView === 'function') {
      option.scrollIntoView({ block: 'nearest' });
    }
  });

  /** @param key a row's key @returns whether the keyboard acts on it */
  function isSelected(key: string): boolean {
    return key === selectedKey;
  }

  /**
   * @param direction how far the selection moves, wrapping at both ends
   */
  function move(direction: 1 | -1): void {
    if (rows.length === 0) {
      return;
    }
    const current = rows.findIndex((row) => row.key === selectedKey);
    const from = current === -1 ? (direction === 1 ? -1 : 0) : current;
    const next = (from + direction + rows.length) % rows.length;
    choose(rows[next]?.key ?? null);
  }

  /**
   * Opens a row: an act starts a plan in its project, a match opens where it belongs.
   *
   * @param row the row the operator chose
   */
  function openRow(row: Row | undefined): void {
    if (!row) {
      return;
    }
    navigated = true;
    close();
    if (row.kind === 'act') {
      // The act starts a plan, whatever kind the tab started last.
      openStartWork(row.projectId, 'plan');
      void focusOpenedHeading({ always: true });
      return;
    }
    const match = row.match;
    switch (match.kind) {
      case 'project':
        openProjectInExplorer(match.project?.id ?? match.id);
        break;
      case 'epic':
        openEpicView(match.id);
        break;
      case 'plan':
        if (match.ended) {
          openEndedPlanView({ plan_id: match.id, outcome: match.outcome ?? null });
        } else {
          openPlanView(match.id);
        }
        break;
      case 'decision':
        pushRoute('decision', { decisionId: decisionIdOf(match) });
        break;
      case 'report':
        if (match.id) {
          pushRoute('report', { reportId: match.id });
        } else if (match.plan?.id) {
          openCompletionReport(match.plan.id);
        } else {
          pushRoute('reports');
        }
        break;
    }
    void focusOpenedHeading({ always: true });
  }

  /** Closes the panel, forgets the search, and leaves the view where it was. */
  function close(): void {
    resetSearchIndex();
    text = '';
    notice = '';
    // The next opening starts at its first row, also at the empty field, which is the same query.
    chosen = null;
    closeCommandPalette();
  }

  /**
   * Sends the text again after a failed read. The button leaves with the failure it belonged to,
   * so the focus goes to the field first and never falls to the page.
   */
  function retry(): void {
    field?.focus();
    setSearchText(text);
  }

  /**
   * @param event the key press inside the panel
   */
  function onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.preventDefault();
      event.stopPropagation();
      close();
      return;
    }
    // The panel is the only stop of the page behind it: Tab walks its own controls, wrapping at
    // both ends, as every dialogue of the app keeps the focus in its own box.
    if (event.key === 'Tab' && panel) {
      event.preventDefault();
      cycleFocus(event.shiftKey ? -1 : 1);
      return;
    }
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      move(event.key === 'ArrowDown' ? 1 : -1);
      return;
    }
    // A button in the panel (Close, Retry) keeps its own Enter: only the field's Enter opens the
    // selection.
    if (event.key === 'Enter' && (event.target as HTMLElement | null)?.tagName !== 'BUTTON') {
      // The Enter that confirms an input-method composition is the input method's, not the panel's.
      if (!isConfirmingEnter(event)) {
        return;
      }
      event.preventDefault();
      if ($searchIndexStore.text.length === 0) {
        // An empty field is a hint, not a search: the name stays where it is.
        notice = $t('overview.find.no_text');
        return;
      }
      notice = '';
      openRow(rows.find((row) => row.key === selectedKey));
    }
  }

  /**
   * Moves the focus through the panel's own Tab stops, in the order Tab walks them: Close, the
   * field, and Retry where a read failed.
   *
   * @param direction how far the focus moves, wrapping at both ends
   */
  function cycleFocus(direction: 1 | -1): void {
    const items = Array.from(
      panel?.querySelectorAll<HTMLElement>('input, button:not([disabled])') ?? [],
    ).filter((element) => !element.matches(':disabled'));
    if (items.length === 0) {
      return;
    }
    const current = document.activeElement as HTMLElement | null;
    const index = current ? items.indexOf(current) : -1;
    const next = index === -1 ? 0 : (index + direction + items.length) % items.length;
    items[next]?.focus();
  }

  /**
   * Keeps Tab in the panel also when the focus stands outside it: the panel's own handler sees only
   * the keys pressed inside, and a focus that reached the page behind would let Tab walk it.
   *
   * @param event a key press anywhere in the window
   */
  function keepTabInPanel(event: KeyboardEvent): void {
    if (event.key !== 'Tab' || !panel || event.defaultPrevented) {
      return;
    }
    if (event.target instanceof Node && panel.contains(event.target)) {
      return;
    }
    event.preventDefault();
    if (field) {
      field.focus();
    } else {
      cycleFocus(1);
    }
  }

  /** Whether the pointer press under way began on the backdrop itself. */
  let pressedOutside = false;

  /**
   * @param event a pointer press on the backdrop or inside the panel
   */
  function notePress(event: MouseEvent): void {
    pressedOutside = event.target === event.currentTarget;
  }

  /**
   * A click outside the panel closes it (`needs-and-find.adoc#search`), and the focus returns to
   * the control that opened it. A press that began inside the panel and ended outside it (a text
   * selection drawn past the field) is no click outside.
   *
   * @param event a click on the backdrop or inside the panel
   */
  function closeOnClickOutside(event: MouseEvent): void {
    const outside = pressedOutside && event.target === event.currentTarget;
    pressedOutside = false;
    if (outside) {
      close();
    }
  }

  /**
   * Takes the focus into the field when the panel opens, locks the page behind it, and gives the
   * focus back to the control that opened it when the panel leaves the document.
   *
   * @param node the panel's own element
   * @returns the action's teardown, which restores the focus
   */
  function takeOver(node: HTMLElement): { destroy: () => void } {
    panel = node;
    returnFocus = document.activeElement as HTMLElement | null;
    const root = document.documentElement;
    const previousOverflow = root.style.overflow;
    root.style.overflow = 'hidden';
    node.querySelector<HTMLInputElement>('input')?.focus();
    return {
      destroy(): void {
        panel = undefined;
        root.style.overflow = previousOverflow;
        if (!navigated) {
          returnFocus?.focus();
        }
        navigated = false;
        returnFocus = null;
      },
    };
  }

  const helpShortcutKeys = $derived(
    $shortcutsStore.find((item) => item.id === 'global.help')?.keys ?? null,
  );

  // The matches carry the marks of their projects and epics, and only the read carries a mark: a
  // changed mark reads the text of an open palette again. The rows stay until the answer is there,
  // so the selection stays where the operator put it; a text typed meanwhile wins.
  let seenMarkChanges = get(runtimeStore).identityMarkChanges ?? 0;
  $effect(() => {
    const changes = $runtimeStore.identityMarkChanges ?? 0;
    if (changes === seenMarkChanges) return;
    seenMarkChanges = changes;
    untrack(() => {
      if (get(commandPaletteOpen)) readSearchTextAgain();
    });
  });

  /**
   * @returns whether the view behind the panel has a list filter of its own: `/` is that filter's
   *   there (view-density-and-filtering.adoc, The control), so the help lists the key once
   */
  function viewHasFilter(): boolean {
    return get(shortcutsStore).some((binding) => binding.scope === 'lens' && binding.keys === '/');
  }

  onMount(() => {
    const unregister = registerShortcuts([
      {
        id: 'global.palette',
        scope: 'global',
        keys: 'Mod+K',
        labelKey: 'shortcuts.action.palette',
        handler: () => {
          openCommandPalette();
        },
      },
      {
        id: 'palette.escape',
        scope: 'dialog',
        keys: 'Escape',
        labelKey: 'shortcuts.action.close',
        singleKey: false,
        when: () => get(commandPaletteOpen),
        handler: (event) => {
          event.stopPropagation();
          close();
        },
      },
      {
        id: 'palette.find',
        scope: 'dialog',
        keys: '/',
        labelKey: 'shortcuts.action.find_or_filter',
        when: () => get(commandPaletteOpen),
        whenEvent: (event) => !isTextEntryTarget(event.target),
        handler: (event) => {
          event.stopPropagation();
          field?.focus();
        },
      },
      {
        id: 'global.find',
        scope: 'global',
        keys: '/',
        labelKey: 'shortcuts.action.find_or_filter',
        when: () => !get(commandPaletteOpen) && !viewHasFilter(),
        handler: (event) => {
          event.stopPropagation();
          openCommandPalette();
        },
      },
    ]);
    return () => {
      cancelOpenedHeadingWait();
      unregister();
      // The frame withdraws the panel with the rail; it must not come back open, its field empty
      // over the matches of the search before.
      closeCommandPalette();
    };
  });
</script>

<svelte:window onkeydown={keepTabInPanel} />

{#if $commandPaletteOpen}
  <!-- The backdrop is no control: the keyboard closes the panel with Escape and its Close button. -->
  <!-- svelte-ignore a11y_no_static_element_interactions a11y_click_events_have_key_events -->
  <div
    class="command-palette-backdrop"
    data-testid="command-palette"
    onmousedown={notePress}
    onclick={closeOnClickOutside}
  >
    <div
      class="command-palette"
      role="dialog"
      aria-modal="true"
      aria-labelledby={titleId}
      tabindex="-1"
      use:takeOver
      onkeydown={onKeydown}
    >
      <div class="command-palette__header">
        <h2 class="command-palette__title" id={titleId}>{$t('overview.find.title')}</h2>

        <Button variant="ghost" size="sm" data-testid="command-palette-close" onclick={close}>
          {$t('common.action.close')}
        </Button>
      </div>

      <TextField
        inline
        look="bare"
        class="command-palette__field"
        type="search"
        role="combobox"
        aria-expanded={rows.length > 0}
        aria-autocomplete="list"
        aria-controls="command-palette-rows"
        aria-activedescendant={selectedOptionId}
        autocomplete="off"
        spellcheck={false}
        placeholder={$t('overview.find.hint')}
        aria-label={$t('overview.find.hint')}
        testid="command-palette-field"
        bind:element={field}
        bind:value={text}
        oninput={() => {
          notice = '';
          setSearchText(text);
        }}
      />

      <p class="sr-only" role="status" data-testid="command-palette-notice">{notice}</p>

      <div
        class="command-palette__results"
        id="command-palette-rows"
        role="listbox"
        aria-label={$t('overview.find.title')}
      >
        {#each groups as group, index (groupKey(group))}
          <div class="command-palette__group" role="group" aria-labelledby={groupTitleId(index)}>
            <h3 class="command-palette__group-title" id={groupTitleId(index)} role="presentation">
              {group.kind === null ? $t('overview.find.ended') : $t(`common.kind.${group.kind}`)}
            </h3>
            <div class="command-palette__list">
              {#each group.matches as match (matchKey(match))}
                <!-- svelte-ignore a11y_click_events_have_key_events a11y_no_noninteractive_element_interactions -->
                <div
                  role="option"
                  id={optionIds.get(matchKey(match))}
                  tabindex="-1"
                  class="command-palette__row list-row"
                  class:command-palette__row--selected={isSelected(matchKey(match))}
                  aria-selected={isSelected(matchKey(match))}
                  data-testid="command-palette-match"
                  data-kind={match.kind}
                  onclick={() => openRow({ key: matchKey(match), kind: match.kind, match })}
                  onmouseenter={() => choose(matchKey(match))}
                >
                  <!-- Projects mix in the matches, so the mark says first whose a match is. A
                       project or an epic is named by its own mark in place of the kind icon; the
                       group's heading and the hidden word keep the kind's word. The ended matches
                       stand under one heading whatever their kinds, so each shows its word. -->
                  <span class="command-palette__match-marks">
                    {#if match.kind === 'project'}
                      <SubjectMark
                        kind="project"
                        mark={match.project?.mark}
                        wordHidden={!match.ended}
                        decorative
                      />
                    {:else if match.kind === 'epic'}
                      <SubjectMark
                        kind="epic"
                        mark={match.epic?.mark}
                        projectMark={match.project?.mark}
                        wordHidden={!match.ended}
                        decorative
                      />
                    {:else}
                      <SubjectMark kind="project" mark={match.project?.mark} alone />
                      <KindMark kind={match.kind} wordHidden={!match.ended} />
                    {/if}
                  </span>
                  <span class="command-palette__match-text">
                    <span class="command-palette__match-title">{plain(match.title)}</span>
                    {#if locationOf(match).length > 0}
                      <span class="command-palette__match-location">{locationOf(match)}</span>
                    {/if}
                    {#if match.ended && match.outcome}
                      <span class="command-palette__match-ended">
                        {$t('overview.ended.outcome', { outcome: match.outcome })}
                      </span>
                    {/if}
                  </span>
                </div>
              {/each}
            </div>
          </div>
        {/each}

        {#each acts as act (act.key)}
          <!-- svelte-ignore a11y_click_events_have_key_events a11y_no_noninteractive_element_interactions -->
          <div
            role="option"
            id={optionIds.get(act.key)}
            tabindex="-1"
            class="command-palette__row list-row command-palette__act"
            class:command-palette__row--selected={isSelected(act.key)}
            aria-selected={isSelected(act.key)}
            data-testid="command-palette-act"
            onclick={() => openRow(act)}
            onmouseenter={() => choose(act.key)}
          >
            <span class="command-palette__act-label">{act.label}</span>
          </div>
        {/each}
      </div>

      <div class="command-palette__status" data-testid="command-palette-status">
        <!-- The focus stays in the field while the operator types, so the answer "nothing" is a
             status message: the region stands before the text does (WCAG 4.1.3). -->
        <div role="status" data-testid="command-palette-empty-status">
          {#if $searchIndexStore.text.length > 0 && $searchIndexStore.status === 'done' && matches.length === 0}
            <p class="command-palette__empty" data-testid="command-palette-empty">
              {$t('overview.find.empty', { text: $searchIndexStore.text })}
            </p>
          {/if}
        </div>

        {#if $searchIndexStore.status === 'failed'}
          <p class="command-palette__failed">
            <span role="alert">{$t('overview.find.failed')}</span>
            <Button
              variant="secondary"
              size="sm"
              data-testid="command-palette-retry"
              onclick={retry}
            >
              {$t('common.action.retry')}
            </Button>
          </p>
        {/if}
      </div>
      <div class="command-palette__footer">
        <Button
          look="bare"
          class="command-palette__command"
          data-testid="command-palette-shortcut-help"
          shortcut="global.help"
          onclick={() => {
            close();
            openShortcutHelp();
          }}
        >
          <span>{$t('shortcuts.help.open')}</span>
          {#if $singleKeyShortcutsEnabled && helpShortcutKeys}
            <kbd class="command-palette__kbd">{formatShortcutHint(helpShortcutKeys)}</kbd>
          {/if}
        </Button>
      </div>
    </div>
  </div>
{/if}

<style>
  .command-palette-backdrop {
    position: fixed;
    inset: 0;
    z-index: var(--layer-dialog);
    display: flex;
    justify-content: center;
    align-items: flex-start;
    padding: 10vh var(--space-4) var(--space-4);
    background-color: var(--color-overlay);
  }

  .command-palette {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    inline-size: min(640px, 100%);
    max-block-size: 70vh;
    padding: var(--space-4);
    border-radius: var(--radius-lg);
    background-color: var(--color-bg-surface);
    box-shadow: var(--shadow-overlay);
    color: var(--color-text-primary);
  }

  .command-palette:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring), var(--shadow-overlay);
  }

  .command-palette__title {
    margin: 0;
    font-size: var(--text-lg);
    line-height: var(--line-height-lg);
  }

  .command-palette__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
  }

  :global(.command-palette__field) {
    inline-size: 100%;
    min-block-size: var(--control-height);
    padding: var(--space-2) var(--space-3);
    font-size: var(--text-base);
    color: var(--color-text-primary);
    background-color: var(--control-bg);
    border: 1px solid var(--control-border);
    border-radius: var(--radius-md);
  }

  .command-palette__results {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    overflow: auto;
    min-block-size: 0;
    container-type: scroll-state;
  }

  /* A list that goes on beyond an edge shows a shadow there: no heading or row ends it unsaid. The
     two edges are the listbox's own pseudo-elements, so it still holds options and groups only;
     each is as high as the gap of the list, and its margin takes back that height and that gap,
     so it takes no room. */
  .command-palette__results::before,
  .command-palette__results::after {
    content: '';
    display: block;
    flex: 0 0 auto;
    position: sticky;
    z-index: var(--layer-sticky);
    block-size: var(--space-3);
    pointer-events: none;
    opacity: 0;
    transition: opacity var(--duration-fast);
  }

  .command-palette__results::before {
    inset-block-start: 0;
    margin-block-end: calc(-2 * var(--space-3));
    background: radial-gradient(farthest-side at 50% 0, var(--color-overlay), transparent);
  }

  .command-palette__results::after {
    inset-block-end: 0;
    margin-block-start: calc(-2 * var(--space-3));
    background: radial-gradient(farthest-side at 50% 100%, var(--color-overlay), transparent);
  }

  @container scroll-state(scrollable: block-start) {
    .command-palette__results::before {
      opacity: 0.5;
    }
  }

  @container scroll-state(scrollable: block-end) {
    .command-palette__results::after {
      opacity: 0.5;
    }
  }

  /* A browser without scroll-state queries shows the edges by the scroll position itself. */
  @supports (not (container-type: scroll-state)) and (animation-timeline: scroll()) {
    .command-palette__results::before,
    .command-palette__results::after {
      animation: palette-edge linear both;
      animation-timeline: scroll();
    }

    .command-palette__results::before {
      animation-range: 0 var(--space-6);
    }

    .command-palette__results::after {
      animation-direction: reverse;
      animation-range: calc(100% - var(--space-6)) 100%;
    }
  }

  @keyframes palette-edge {
    to {
      opacity: 0.5;
    }
  }

  .command-palette__group {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .command-palette__group-title {
    margin: 0;
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    color: var(--color-text-muted);
  }

  .command-palette__list {
    display: flex;
    flex-direction: column;
    gap: 0;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  /* Marks and text stand on one line: the marks keep the height of a line of the text, so a title
     that wraps goes on beside them and they stay at its first line. */
  .command-palette__row {
    display: flex;
    align-items: flex-start;
    gap: var(--space-2);
    inline-size: 100%;
    padding-block: var(--space-2);
    padding-inline: 0;
    text-align: start;
    font-size: var(--text-sm);
    color: var(--color-text-primary);
    background: transparent;
    border: 0;
    border-block-end: 1px solid var(--color-border);
    border-radius: 0;
    cursor: pointer;
  }

  .command-palette__row:hover,
  .command-palette__row--selected {
    background-color: var(--color-bg-subtle);
  }

  .command-palette__match-marks {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    gap: var(--space-2);
    min-block-size: 1lh;
  }

  .command-palette__match-text {
    display: flex;
    flex: 1 1 auto;
    flex-wrap: wrap;
    align-items: baseline;
    column-gap: var(--space-2);
    min-inline-size: 0;
  }

  .command-palette__match-title {
    min-inline-size: 0;
    font-weight: var(--weight-medium);
    overflow-wrap: anywhere;
  }

  .command-palette__match-location,
  .command-palette__match-ended {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .command-palette__act-label {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .command-palette__empty,
  .command-palette__failed {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .command-palette__failed {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
  }

  .command-palette__footer {
    display: flex;
    border-block-start: 1px solid var(--color-border);
    padding-block-start: var(--space-2);
  }

  .command-palette__footer :global(.command-palette__command) {
    display: flex;
    align-items: center;
    justify-content: space-between;
    inline-size: 100%;
    padding: var(--space-2);
    border-radius: var(--radius-sm);
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
    text-align: start;
  }

  .command-palette__footer :global(.command-palette__command:hover) {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-primary);
  }

  .command-palette__kbd {
    padding: 2px var(--space-2);
    border: 1px solid var(--color-border-strong);
    border-radius: var(--radius-sm);
    background-color: var(--color-bg-subtle);
    color: var(--color-text-primary);
    font-family: var(--font-mono);
    font-size: var(--text-xs);
  }

  @media (max-width: 767px) {
    /* The panel covers the view it was opened from. */
    .command-palette-backdrop {
      padding: 0;
    }

    .command-palette {
      inline-size: 100%;
      block-size: 100%;
      max-block-size: none;
      border-radius: 0;
    }
  }
</style>
