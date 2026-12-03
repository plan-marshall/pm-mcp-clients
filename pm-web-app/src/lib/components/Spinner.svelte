<script lang="ts">
  interface Props {
    size?: string;
    label: string;
  }

  let { size = '1.25rem', label }: Props = $props();
</script>

<div class="spinner" data-size={size} role="status" aria-label={label}>
  <span class="spinner__ring" aria-hidden="true"></span>
  <span class="spinner__label">{label}</span>
</div>

<style>
  .spinner {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    max-width: 100%;
  }

  .spinner__ring {
    display: inline-block;
    flex: 0 0 auto;
    width: 1.25rem;
    height: 1.25rem;
    border: 2px solid var(--color-border);
    border-top-color: var(--color-primary);
    border-radius: 50%;
  }

  .spinner[data-size='1rem'] .spinner__ring {
    width: 1rem;
    height: 1rem;
  }

  .spinner[data-size='1.25rem'] .spinner__ring {
    width: 1.25rem;
    height: 1.25rem;
  }

  .spinner[data-size='1.5rem'] .spinner__ring {
    width: 1.5rem;
    height: 1.5rem;
  }

  .spinner[data-size='2rem'] .spinner__ring {
    width: 2rem;
    height: 2rem;
  }

  .spinner[data-size='2.5rem'] .spinner__ring {
    width: 2.5rem;
    height: 2.5rem;
  }

  .spinner[data-size='3rem'] .spinner__ring {
    width: 3rem;
    height: 3rem;
  }

  .spinner__label {
    position: absolute;
    width: 1px;
    height: 1px;
    padding: 0;
    margin: -1px;
    overflow: hidden;
    clip-path: inset(50%);
    white-space: nowrap;
    border: 0;
  }

  @media (prefers-reduced-motion: no-preference) {
    .spinner__ring {
      animation: spin 0.8s linear infinite;
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .spinner__label {
      position: static;
      width: auto;
      height: auto;
      padding: 0;
      margin: 0;
      overflow: visible;
      clip-path: none;
      white-space: normal;
      font-size: var(--text-sm);
      color: inherit;
    }
  }

  @keyframes spin {
    to {
      transform: rotate(360deg);
    }
  }
</style>
