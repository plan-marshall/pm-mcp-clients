<script lang="ts" module>
  import type { IdentityMarkProposal, IdentityMarkRecord } from '../api/client';
  import { isMarkLetters } from '../display/identityMark';

  /**
   * Reads what a person typed as the letters of a mark: upper case, a letter first, then a letter
   * or a digit, two characters at most. Anything else is left out as it is typed.
   *
   * @param raw the text of the field
   * @returns the characters of it a pair can hold
   */
  export function lettersOf(raw: string): string {
    const kept = raw.toUpperCase().replace(/[^A-Z0-9]/g, '');
    const first = kept.search(/[A-Z]/);
    return first < 0 ? '' : kept.slice(first, first + 2);
  }

  /**
   * The mark a form sends: the one the field holds, with the proposal's letters where the field
   * was emptied and not left yet. Clearing the field takes the proposal again, also on Enter.
   *
   * @param mark the mark the field holds
   * @param proposal the runtime's proposal
   * @returns the mark to send, or `null` while its letters are no pair
   */
  export function markToSend(
    mark: IdentityMarkRecord | null,
    proposal: IdentityMarkProposal | null,
  ): IdentityMarkRecord | null {
    if (mark === null) return null;
    const letters = mark.letters === '' ? (proposal?.letters ?? '') : mark.letters;
    return isMarkLetters(letters) ? { ...mark, letters } : null;
  }
</script>

<script lang="ts">
  import type { IdentityMarkRefusal } from '../api/client';
  import { epicMarkOf, projectMarkOf, toneColour } from '../display/identityMark';
  import { t } from '../i18n';
  import { IDENTITY_GLYPH_IDS } from '../icons/identity/identityIcons';
  import { uniqueId } from '../utils/uniqueId';
  import EpicMark from './EpicMark.svelte';
  import ProjectMark, { IDENTITY_HUES, IDENTITY_TONES, MARK_SIZES } from './ProjectMark.svelte';
  import SegmentedControl from './SegmentedControl.svelte';
  import TextField from './TextField.svelte';

  /**
   * The fields a person chooses an identity mark with (project-onboarding.adoc and
   * starting-work.adoc, the identity mark): the letters, for a project the choice between the
   * letters and a glyph in the tile, the colour, and a preview at the four tile sizes beside the
   * marks of the others.
   *
   * Every value is the runtime's proposal until the person changes it; the field derives none. An
   * emptied Letters field takes the proposal again. A pair the runtime refused as in use is named
   * with its holder and the free pairs, each of which is one press away. An epic's form has no
   * glyph: its mark holds letters and a colour, a tone of its project's colour or a colour of its
   * own, and the tile behind is always the project's.
   */
  interface Props {
    /** Whose mark it is. */
    subject: 'project' | 'epic';
    /** The mark the form holds (bindable). */
    value: IdentityMarkRecord;
    /** The runtime's proposal: what an emptied Letters field takes again, and the colour marked. */
    proposal?: IdentityMarkProposal | null;
    /** For an epic: the mark of its project, the tile behind and the hue of the tones. */
    projectMark?: IdentityMarkRecord | null;
    /**
     * For an epic: whether the mark of its project was read. Until then nothing is said to be
     * missing; once it is known to hold none, the preview says so in place of a tile.
     */
    projectMarkKnown?: boolean;
    /** The marks of the other active projects, or of the other active epics of the project. */
    others?: readonly IdentityMarkRecord[];
    /** The refusal of a pair in use, as the runtime sent it. */
    refusal?: IdentityMarkRefusal | null;
    /** Shows the letters' error before the field was left, after a refused submit. */
    showErrors?: boolean;
    /** Whether the fields are disabled. */
    disabled?: boolean;
    /** Reports every change of the mark. */
    onchange?: (mark: IdentityMarkRecord) => void;
    /** The test id of the field's root; its parts carry it as a prefix. */
    testid?: string;
  }

  let {
    subject,
    value = $bindable(),
    proposal = null,
    projectMark = null,
    projectMarkKnown = true,
    others = [],
    refusal = null,
    showErrors = false,
    disabled = false,
    onchange,
    testid = 'mark-field',
  }: Props = $props();

  const fieldId = uniqueId('mark');

  /** Whether the Letters field was left once: its error is shown from then on, not while typing. */
  let lettersLeft = $state(false);
  /** The glyph of the mark as it is held, by its value: a new record of the same mark is no change. */
  const heldGlyph = $derived(value.glyph ?? undefined);
  /**
   * What the tile shows. It follows the mark: one that is replaced from outside, as one saved in
   * another browser is, brings its own tile. A press on the control stands until the mark's glyph
   * changes again, so _Glyph_ stays chosen while no glyph is picked yet.
   */
  let tileKind = $derived<'letters' | 'glyph'>(heldGlyph ? 'glyph' : 'letters');
  /**
   * The glyph a look at Letters took away, so that _Glyph_ brings it back; the glyph the mark holds
   * comes first, whoever set it.
   */
  let setAside = $state<string | undefined>(undefined);
  const keptGlyph = $derived(heldGlyph ?? setAside);

  const lettersValid = $derived(isMarkLetters(value.letters));
  const lettersError = $derived.by(() => {
    if (refusal && refusal.pair === value.letters) {
      return refusal.free_pairs.length > 0
        ? $t('common.mark.in_use', {
            holder: refusal.holder,
            pair: refusal.pair,
            pairs: refusal.free_pairs.join(', '),
          })
        : $t('common.mark.in_use.none_free', { holder: refusal.holder, pair: refusal.pair });
    }
    if (!lettersValid && value.letters !== '' && (lettersLeft || showErrors)) {
      return $t('common.mark.letters.invalid');
    }
    if (!lettersValid && value.letters === '' && showErrors && !proposal) {
      return $t('common.mark.letters.invalid');
    }
    return null;
  });
  /** The free pairs of the refusal, offered while the refused pair still stands in the field. */
  const freePairs = $derived(refusal && refusal.pair === value.letters ? refusal.free_pairs : []);

  /** The letters the previews draw: the field's while they are a pair, else the proposal's. */
  const shownLetters = $derived(lettersValid ? value.letters : (proposal?.letters ?? ''));
  const shown = $derived<IdentityMarkRecord>({ ...value, letters: shownLetters });
  const shownProject = $derived(subject === 'project' ? projectMarkOf(shown) : null);
  const shownEpic = $derived(subject === 'epic' ? epicMarkOf(shown, projectMark) : null);
  /** The hue the tones are of: the project's. Without it no tone can be drawn or offered. */
  const projectHue = $derived(projectMarkOf(projectMark)?.hue ?? null);
  /**
   * Whether the hues stand beside the tones as a second group: an epic of a project without a
   * mark is offered the ten colours only, and its one group is just _Colour_.
   */
  const huesAreSecondGroup = $derived(subject === 'epic' && projectHue !== null);
  /** Whether no tile of the epic can be drawn because its project is known to hold no mark. */
  const tileMissing = $derived(subject === 'epic' && projectMarkKnown && projectHue === null);

  /**
   * @param next the changed mark
   */
  function emit(next: IdentityMarkRecord): void {
    value = next;
    onchange?.(next);
  }

  /**
   * @param event the input of the Letters field
   */
  function onLettersInput(event: Event & { currentTarget: HTMLInputElement }): void {
    const letters = lettersOf(event.currentTarget.value);
    // The field shows what a pair can hold, so a lower-case or a third character never stands in it.
    event.currentTarget.value = letters;
    emit({ ...value, letters });
  }

  /** An emptied field takes the proposal again; an unfinished pair shows its error from here on. */
  function onLettersBlur(): void {
    if (value.letters === '' && proposal) {
      emit({ ...value, letters: proposal.letters });
      return;
    }
    lettersLeft = true;
  }

  /**
   * Reports a mark changed by a control that raises no event of a field by itself, on the field
   * that now holds the mark, so a form around the mark that listens for changes counts it. The
   * proposal a page writes into the fields comes another way and raises nothing.
   */
  function announceFieldChange(): void {
    document
      .getElementById(`${fieldId}-letters`)
      ?.dispatchEvent(new Event('change', { bubbles: true }));
  }

  /**
   * @param pair a free pair of the refusal
   */
  function takePair(pair: string): void {
    emit({ ...value, letters: pair });
    announceFieldChange();
    // The list of free pairs leaves with the refusal, and the pressed button with it: the focus
    // goes to the field that now holds the pair, never to the page.
    document.getElementById(`${fieldId}-letters`)?.focus();
  }

  /**
   * @param kind what the tile shall show
   */
  function selectKind(kind: string): void {
    const glyph = keptGlyph;
    tileKind = kind === 'glyph' ? 'glyph' : 'letters';
    if (tileKind === 'letters') {
      setAside = glyph;
      if (value.glyph) {
        emit({ letters: value.letters, colour: value.colour });
        announceFieldChange();
      }
    } else if (glyph && value.glyph !== glyph) {
      emit({ ...value, glyph });
      announceFieldChange();
    }
  }

  /**
   * @param glyph the glyph a person picked
   */
  function selectGlyph(glyph: string): void {
    setAside = glyph;
    emit({ ...value, glyph });
  }

  /**
   * @param colour a hue name, or `tone:<n>` for an epic
   */
  function selectColour(colour: string): void {
    emit({ ...value, colour });
  }

  /**
   * @param name the part of an identity colour token behind its prefix: a hue, or a hue's tone
   * @returns the colour of that token, as the marks themselves name theirs
   */
  function fillOf(name: string): string {
    const token = `--color-id-${name}`;
    return `var(${token})`;
  }

  /**
   * @param tone a tone of the six
   * @returns the colour its number is written in on that tone
   */
  function inkOf(tone: number): string {
    const token = `--color-on-id-tone-${tone}`;
    return `var(${token})`;
  }

  /**
   * @param colour a hue name or a tone
   * @returns its name, marked as the proposal where it is the proposed one
   */
  function colourName(colour: string, name: string): string {
    return proposal?.colour === colour ? $t('common.mark.colour.proposed', { colour: name }) : name;
  }
</script>

<div class="mark-field" data-testid={testid}>
  <div class="mark-field__fields">
    <div class="mark-field__letters">
      <TextField
        id={`${fieldId}-letters`}
        label={$t('common.mark.letters')}
        hint={$t('common.mark.letters.hint')}
        error={lettersError}
        value={value.letters}
        mono
        maxlength={2}
        autocomplete="off"
        autocapitalize="characters"
        spellcheck={false}
        {disabled}
        testid={`${testid}-letters`}
        oninput={onLettersInput}
        onblur={onLettersBlur}
      />
      {#if freePairs.length > 0}
        <ul class="mark-field__free" data-testid={`${testid}-free-pairs`}>
          {#each freePairs as pair (pair)}
            <li>
              <button
                type="button"
                class="mark-field__free-pair"
                {disabled}
                onclick={() => takePair(pair)}
              >
                {$t('common.mark.take', { pair })}
              </button>
            </li>
          {/each}
        </ul>
      {/if}
    </div>

    {#if subject === 'project'}
      <div class="mark-field__kind">
        <span class="mark-field__label">{$t('common.mark.kind')}</span>
        <!-- The control has no disabled state of its own: the field set disables its options
             while the form is sent, and names nothing, because the control names itself. -->
        <fieldset class="mark-field__kind-set" role="presentation" {disabled}>
          <SegmentedControl
            label={$t('common.mark.kind')}
            value={tileKind}
            options={[
              { id: 'letters', label: $t('common.mark.kind.letters') },
              { id: 'glyph', label: $t('common.mark.kind.glyph') },
            ]}
            onChange={selectKind}
          />
        </fieldset>
        {#if tileKind === 'letters'}
          <p class="mark-field__note">{$t('common.mark.kind.letters.note')}</p>
        {:else}
          <fieldset class="mark-field__group" {disabled} data-testid={`${testid}-glyphs`}>
            <legend class="sr-only">{$t('common.mark.glyphs')}</legend>
            <div class="mark-field__glyphs">
              {#each IDENTITY_GLYPH_IDS as glyph (glyph)}
                <label class="mark-field__option" title={$t(`common.mark.glyph.${glyph}`)}>
                  <input
                    class="sr-only"
                    type="radio"
                    name={`${fieldId}-glyph`}
                    value={glyph}
                    checked={value.glyph === glyph}
                    onchange={() => selectGlyph(glyph)}
                  />
                  {#if shownProject}
                    <ProjectMark mark={{ ...shownProject, glyph }} size={32} decorative />
                  {/if}
                  <span class="sr-only">{$t(`common.mark.glyph.${glyph}`)}</span>
                </label>
              {/each}
            </div>
            <p class="mark-field__note">{$t('common.mark.kind.glyph.note')}</p>
          </fieldset>
        {/if}
      </div>
    {/if}

    <fieldset class="mark-field__group" {disabled} data-testid={`${testid}-colours`}>
      <legend class="mark-field__label">{$t('common.mark.colour')}</legend>
      {#if subject === 'epic' && projectHue}
        <div
          class="mark-field__colour-set"
          role="group"
          aria-labelledby={`${fieldId}-tones`}
          data-testid={`${testid}-tones`}
        >
          <span class="mark-field__sublabel" id={`${fieldId}-tones`}>{$t('common.mark.tones')}</span
          >
          <div class="mark-field__swatches">
            {#each IDENTITY_TONES as tone (tone)}
              {@const name = colourName(toneColour(tone), $t('common.mark.tone', { number: tone }))}
              <label class="mark-field__option" title={name}>
                <input
                  class="sr-only"
                  type="radio"
                  name={`${fieldId}-colour`}
                  value={toneColour(tone)}
                  checked={value.colour === toneColour(tone)}
                  onchange={() => selectColour(toneColour(tone))}
                />
                <span
                  class="mark-field__swatch"
                  class:mark-field__swatch--proposed={proposal?.colour === toneColour(tone)}
                  data-tone={tone}
                  style:background-color={fillOf(`${projectHue}-tone-${tone}`)}
                  style:color={inkOf(tone)}
                  aria-hidden="true">{tone}</span
                >
                <span class="sr-only">{name}</span>
              </label>
            {/each}
          </div>
        </div>
      {/if}
      <div
        class="mark-field__colour-set"
        role={huesAreSecondGroup ? 'group' : undefined}
        aria-labelledby={huesAreSecondGroup ? `${fieldId}-hues` : undefined}
        data-testid={`${testid}-hues`}
      >
        {#if huesAreSecondGroup}
          <span class="mark-field__sublabel" id={`${fieldId}-hues`}
            >{$t('common.mark.other_colours')}</span
          >
        {/if}
        <div class="mark-field__swatches">
          {#each IDENTITY_HUES as hue (hue)}
            {@const name = colourName(hue, $t(`common.mark.colour.${hue}`))}
            <label class="mark-field__option" title={name}>
              <input
                class="sr-only"
                type="radio"
                name={`${fieldId}-colour`}
                value={hue}
                checked={value.colour === hue}
                onchange={() => selectColour(hue)}
              />
              <span
                class="mark-field__swatch"
                class:mark-field__swatch--proposed={proposal?.colour === hue}
                data-hue={hue}
                style:background-color={fillOf(hue)}
              ></span>
              <span class="sr-only">{name}</span>
            </label>
          {/each}
        </div>
      </div>
      <!-- An epic of a project without a mark has no tone to be proposed and no tile behind: the
           two sentences about them are left out, never said of a project that has neither. -->
      {#if subject === 'project'}
        <p class="mark-field__note" data-testid={`${testid}-colour-hint`}>
          {$t('common.mark.colour.hint.project')}
        </p>
      {:else if projectHue}
        <p class="mark-field__note" data-testid={`${testid}-colour-hint`}>
          {$t('common.mark.colour.hint.epic')}
        </p>
        <p class="mark-field__note" data-testid={`${testid}-epic-back`}>
          {$t('common.mark.epic_back')}
        </p>
      {/if}
    </fieldset>
  </div>

  <div class="mark-field__preview" data-testid={`${testid}-preview`}>
    <span class="mark-field__label">{$t('common.mark.preview')}</span>
    {#if tileMissing}
      <!-- The tile behind an epic's tile is its project's: without that mark there is none to
           draw, and the preview says so, never an empty box. -->
      <p class="mark-field__note" data-testid={`${testid}-preview-missing`}>
        {$t('common.mark.preview.no_project_mark')}
      </p>
    {:else}
      <div class="mark-field__preview-box">
        <div class="mark-field__sizes">
          {#each MARK_SIZES as size (size)}
            <span class="mark-field__size" data-size={size}>
              {#if shownProject}
                <ProjectMark mark={shownProject} {size} decorative />
              {:else if shownEpic}
                <EpicMark mark={shownEpic.mark} project={shownEpic.project} {size} decorative />
              {/if}
            </span>
          {/each}
          <span class="sr-only">{shownLetters}</span>
        </div>
        {#if others.length > 0}
          <span class="mark-field__sublabel">{$t('common.mark.preview.others')}</span>
          <div class="mark-field__others" data-testid={`${testid}-others`}>
            {#each others as other, place (`${place}:${other.letters}`)}
              {@const otherProject = subject === 'project' ? projectMarkOf(other) : null}
              {@const otherEpic = subject === 'epic' ? epicMarkOf(other, projectMark) : null}
              {#if otherProject}
                <ProjectMark mark={otherProject} size={20} />
              {:else if otherEpic}
                <EpicMark mark={otherEpic.mark} project={otherEpic.project} size={20} />
              {/if}
            {/each}
          </div>
        {/if}
      </div>
    {/if}
  </div>
</div>

<style>
  .mark-field {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-start;
    gap: var(--space-4) var(--space-6);
  }

  .mark-field__fields {
    display: flex;
    flex: 1 1 18rem;
    flex-direction: column;
    gap: var(--space-4);
    min-inline-size: 0;
  }

  /* The pair is two characters: the field is as wide as it needs, never the column. */
  .mark-field__letters :global(.text-field__input) {
    inline-size: 5rem;
  }

  .mark-field__kind {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-2);
  }

  .mark-field__kind-set {
    min-inline-size: 0;
    margin: 0;
    padding: 0;
    border: 0;
  }

  .mark-field__kind-set:disabled {
    opacity: 0.6;
  }

  .mark-field__label {
    padding: 0;
    font-size: var(--text-sm);
    font-weight: var(--weight-medium);
    color: var(--color-text-primary);
  }

  .mark-field__sublabel {
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .mark-field__note {
    margin: 0;
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .mark-field__group {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    min-inline-size: 0;
    margin: 0;
    padding: 0;
    border: 0;
  }

  /* A legend is no item of its field set's flex column, so the gap does not reach it: without
     this the ring of the chosen colour touches the word above it. */
  .mark-field__group > .mark-field__label {
    margin-block-end: var(--space-2);
  }

  .mark-field__colour-set {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .mark-field__swatches,
  .mark-field__glyphs {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
  }

  /* The whole swatch is the target; on a phone it is as tall as every other control. */
  .mark-field__option {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-inline-size: var(--control-height);
    min-block-size: var(--control-height);
    /* The border is the mark of the chosen option; it is there, unseen, on every other one. */
    border: 2px solid transparent;
    border-radius: var(--radius-md);
    cursor: pointer;
  }

  .mark-field__swatch {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    box-sizing: border-box;
    inline-size: 1.5rem;
    block-size: 1.5rem;
    border: 1px solid transparent;
    border-radius: var(--radius-sm);
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
  }

  /* The proposal is told by its name and by a dot below the swatch, never by the colour alone. */
  .mark-field__swatch--proposed {
    position: relative;
  }

  .mark-field__swatch--proposed::after {
    content: '';
    position: absolute;
    inset-block-end: -0.5rem;
    inset-inline-start: 50%;
    inline-size: 0.25rem;
    block-size: 0.25rem;
    border-radius: 50%;
    background: var(--color-text-secondary);
    translate: -50% 0;
  }

  /* The chosen option carries the ring of a selection; the focused one the focus ring. */
  .mark-field__option:has(input:checked) {
    border-color: var(--color-text-primary);
  }

  .mark-field__option:has(input:focus-visible) {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .mark-field__group:disabled .mark-field__option {
    cursor: not-allowed;
    opacity: 0.6;
  }

  .mark-field__free {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
    margin: var(--space-2) 0 0;
    padding: 0;
    list-style: none;
  }

  .mark-field__free-pair {
    min-block-size: var(--control-height);
    padding-inline: var(--space-3);
    border: 1px solid var(--control-border);
    border-radius: var(--control-radius);
    background: var(--control-bg);
    color: var(--color-text-primary);
    font: inherit;
    font-size: var(--text-sm);
    cursor: pointer;
  }

  .mark-field__free-pair:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .mark-field__preview {
    display: flex;
    flex: 0 1 14rem;
    flex-direction: column;
    gap: var(--space-2);
  }

  .mark-field__preview-box {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding: var(--space-3);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background: var(--color-bg-subtle);
    /* The epic's ring separates its two tiles in the colour of the ground they stand on. */
    --identity-ring: var(--color-bg-subtle);
  }

  .mark-field__sizes,
  .mark-field__others {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-end;
    gap: var(--space-3);
  }

  @media (forced-colors: active) {
    .mark-field__swatch {
      border-color: CanvasText;
      forced-color-adjust: none;
    }

    .mark-field__option:has(input:checked) {
      border-color: Highlight;
    }
  }
</style>
