<script lang="ts">
  import { openAddress } from '../stores/runtime';
  import { formatAddress } from '../routes';
  import type { Address } from '../routes';
  import { t } from '../i18n';
  import KindMark, { KIND_WORD_KEYS, type Kind } from './KindMark.svelte';

  interface Props {
    kind: Kind;
    title: string;
    address: Address;
  }

  let { kind, title, address }: Props = $props();

  const href = $derived(formatAddress(address));
  const accessibleName = $derived(
    $t('web.nav.up', {
      kind: $t(KIND_WORD_KEYS[kind]),
      name: title,
    }),
  );

  function handleClick(event: MouseEvent): void {
    if (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
    event.preventDefault();
    openAddress(address);
  }
</script>

{#if href}
  <a class="up-link" data-testid="up-link" {href} aria-label={accessibleName} onclick={handleClick}>
    <KindMark {kind} wordHidden />
    <span class="up-link__title">{title}</span>
  </a>
{:else}
  <!-- An address with no URL of its own draws its name as text: a link to nowhere is no target
       (`components.adoc`, States). It carries no name of its own — a generic element is not
       announced with one — and restates nothing as a `title`, because the name is already shown. -->
  <span class="up-link up-link--text" data-testid="up-link">
    <KindMark {kind} wordHidden />
    <span class="up-link__title">{title}</span>
  </span>
{/if}

<style>
  .up-link {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    color: var(--color-text-secondary);
    text-decoration: none;
    font-size: var(--text-sm);
    font-weight: var(--weight-medium);
  }

  .up-link:hover {
    color: var(--color-text-primary);
    text-decoration: underline;
  }

  /* An address with no URL has no hover: the name stands as text. */
  .up-link--text,
  .up-link--text:hover {
    color: var(--color-text-secondary);
    text-decoration: none;
    cursor: default;
  }

  .up-link__title {
    color: var(--color-text-primary);
  }
</style>
