<script lang="ts">
  import Dialog from '../../lib/components/Dialog.svelte';
  import Button from '../../lib/components/Button.svelte';

  /**
   * A dialog whose body holds a radio group with its second option checked: one tab stop, so the
   * keyboard's wrap must count the checked radio, not the first one in DOM order.
   */
  export let title: string;
  export let legend: string;
  export let firstLabel: string;
  export let secondLabel: string;
  export let confirmLabel: string;

  let chosen = 'second';
</script>

<Dialog {title} open={true}>
  <fieldset>
    <legend>{legend}</legend>
    {#each [['first', firstLabel], ['second', secondLabel]] as [value, label] (value)}
      <label>
        <input
          type="radio"
          name="radio-choice"
          {value}
          checked={chosen === value}
          onchange={() => (chosen = value)}
        />
        {label}
      </label>
    {/each}
  </fieldset>
  <svelte:fragment slot="footer">
    <Button variant="primary">{confirmLabel}</Button>
  </svelte:fragment>
</Dialog>
