<script lang="ts">
  import { stripControlSequences } from '../utils/outputSafety';
  import { splitPath } from '../utils/shortenMiddle';

  /**
   * A path that is shortened in its middle and keeps the file name
   * (`plan-view.adoc#changes`: `pm-relay/src/test/java/…/TransportTest.java`).
   *
   * The directories and the name are two parts side by side: where the box is too narrow the
   * directories give way with an ellipsis and the name stays, at every width and without a
   * measurement (`.path-text` of `base.css`). The whole path is the element's `title`, and the two
   * parts joined are the path again, so copying the text gives all of it. A path is untrusted text:
   * it is shown after `stripControlSequences`, never as markup.
   */
  interface Props {
    /** The path as it was served. */
    path: string;
    /** A class of the place that prints it, for its own colour or its share of the row. */
    class?: string;
  }

  let { path, class: className = '' }: Props = $props();

  const shown = $derived(stripControlSequences(path));
  const parts = $derived(splitPath(shown));
</script>

<span class={['path-text', 'mono', className]} title={shown}
  ><span class="path-text__head">{parts.head}</span><span class="path-text__name">{parts.name}</span
  ></span
>
