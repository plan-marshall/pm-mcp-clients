<script lang="ts">
  import type { IdentityMarkRecord } from '../api/client';
  import { epicMarkOf, projectMarkOf } from '../display/identityMark';
  import { t } from '../i18n';
  import EpicMark from './EpicMark.svelte';
  import KindMark, { KIND_WORD_KEYS } from './KindMark.svelte';
  import ProjectMark, { type MarkSize } from './ProjectMark.svelte';

  /**
   * The mark of a project or an epic where one is named (components-identity.adoc, The Two Marks):
   * its identity mark in place of the kind icon, and the kind icon as before for a record that
   * carries no mark this client knows. No place decides that fallback itself.
   *
   * Two forms. In a row or a head of the project or the epic itself the mark replaces the kind
   * icon and the kind's word stays, shown or visually hidden as it was; where the name follows the
   * mark, the place passes `decorative`, so the letters are not read before the name they
   * abbreviate. With `alone` the mark stands first in a row of something else (a decision, a
   * report, an item that waits) to say whose it is: it carries no word, its letters are its
   * accessible name, and a record without a mark draws nothing there.
   */
  interface Props {
    /** Whether the subject is a project or an epic. */
    kind: 'project' | 'epic';
    /** The subject's own mark as the wire carries it. */
    mark?: IdentityMarkRecord | null;
    /** For an epic: the mark of its project, the tile behind. */
    projectMark?: IdentityMarkRecord | null;
    /** The tile size; the smallest tile, 20 px, fits a row. */
    size?: MarkSize;
    /** Hides the mark from the accessibility tree where the subject's name follows it. */
    decorative?: boolean;
    /** Hides the kind's word visually; it stays in the accessibility tree. */
    wordHidden?: boolean;
    /** The mark stands first in a row of something else: no word, and nothing without a mark. */
    alone?: boolean;
  }

  let {
    kind,
    mark = null,
    projectMark = null,
    size = 20,
    decorative = false,
    wordHidden = true,
    alone = false,
  }: Props = $props();

  const project = $derived(kind === 'project' ? projectMarkOf(mark) : null);
  const epic = $derived(kind === 'epic' ? epicMarkOf(mark, projectMark) : null);
</script>

{#if project || epic}
  <span class="subject-mark" data-kind={kind} data-identity>
    {#if project}
      <ProjectMark mark={project} {size} {decorative} />
    {:else if epic}
      <EpicMark mark={epic.mark} project={epic.project} {size} {decorative} />
    {/if}
    {#if !alone}
      <span class="subject-mark__word" class:sr-only={wordHidden}>{$t(KIND_WORD_KEYS[kind])}</span>
    {/if}
  </span>
{:else if !alone}
  <KindMark {kind} {wordHidden} />
{/if}

<style>
  .subject-mark {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    gap: var(--space-1);
    vertical-align: middle;
  }
</style>
