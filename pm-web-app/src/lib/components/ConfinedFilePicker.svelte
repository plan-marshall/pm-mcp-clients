<script lang="ts">
  import { t } from '../i18n';
  import { apiClient, type ConfinedFileList, type ConfinedFile } from '../api/client';
  import { failureMessage } from '../start/sourceLabels';
  import { actFailureText } from '../api/errors';
  import { isLoopbackSession } from '../utils/loopback';
  import Dialog from './Dialog.svelte';
  import Button from './Button.svelte';
  import TextField from './TextField.svelte';
  import SegmentedControl from './SegmentedControl.svelte';
  import CheckGroup, { type CheckOption } from './CheckGroup.svelte';
  import CheckField from './CheckField.svelte';

  /**
   * The picker of documents inside the project's checkout or the operator's home directory
   * (starting-work.adoc § #documents): the design `Dialog` with the two places as a switch, the path
   * the listing shows, one row per directory to tick and to open, and the files as a `CheckGroup`. A
   * file the runtime refuses is a disabled option that says why. Off the loopback listener there is
   * nothing to switch: the home directory is a disabled act with its reason, which is the only
   * place the note of the other devices stands.
   */
  export let open = false;
  export let projectId = '';
  export let onClose: () => void = () => {};
  export let onAdd: (paths: string[], byOthers: boolean) => void = () => {};

  let root: 'checkout' | 'home' = 'checkout';
  let path = '';
  let listing: ConfinedFileList | null = null;
  let selected: string[] = [];
  let byOthers = false;
  let wasOpen = false;
  let loading = false;
  let error = '';
  let loadedKey = '';

  $: loopback = isLoopbackSession();

  // The check is off by default on every open (starting-work.adoc#documents).
  $: {
    if (open && !wasOpen) {
      byOthers = false;
    }
    wasOpen = open;
  }

  async function load(): Promise<void> {
    if (!open || !projectId) return;
    const key = `${projectId}|${root}|${path}`;
    if (key === loadedKey) return;
    loadedKey = key;
    loading = true;
    error = '';
    try {
      listing = await apiClient.listProjectFiles(projectId, root, path);
      selected = [];
    } catch (e) {
      error = actFailureText(e, $t('error.unknown.fix'));
      listing = null;
    } finally {
      loading = false;
    }
  }

  function chooseRoot(next: string): void {
    if (next !== 'checkout' && next !== 'home') return;
    if (next === 'home' && !loopback) return;
    root = next;
    path = '';
    loadedKey = '';
    void load();
  }

  function enter(entry: ConfinedFile): void {
    if (!entry.directory) return;
    path = entry.path;
    loadedKey = '';
    void load();
  }

  function up(): void {
    if (!listing?.parent) return;
    path = listing.parent === '.' ? '' : listing.parent;
    loadedKey = '';
    void load();
  }

  function retry(): void {
    loadedKey = '';
    void load();
  }

  function add(): void {
    if (selected.length === 0) return;
    onAdd([...selected], byOthers);
    selected = [];
  }

  function typesOf(): string {
    const counts = new Map<string, number>();
    for (const entry of listing?.entries ?? []) {
      if (entry.directory) continue;
      const type = entry.name.includes('.') ? (entry.name.split('.').pop() ?? '') : '';
      counts.set(type, (counts.get(type) ?? 0) + 1);
    }
    return [...counts.entries()]
      .filter(([type]) => type)
      .map(([type, count]) => `${count} ${type}`)
      .join(', ');
  }

  /**
   * @param entry an entry of the listing
   * @returns the reason the runtime refuses it, or `undefined` for one that can be picked
   */
  function refusalOf(entry: ConfinedFile): string | undefined {
    if (!entry.refusal) return undefined;
    const message = failureMessage(entry.refusal);
    return $t(message.key, message.args);
  }

  /**
   * @param entry a directory
   * @param checked whether its row is ticked
   */
  function pickDirectory(entry: ConfinedFile, checked: boolean): void {
    const others = selected.filter((value) => value !== entry.path);
    selected = checked ? [...others, entry.path] : others;
  }

  $: roots = [
    { id: 'checkout', label: $t('start.documents.root_checkout') },
    { id: 'home', label: $t('start.documents.root_home') },
  ];
  $: directories = (listing?.entries ?? []).filter((entry) => entry.directory);
  $: summary = $t('start.documents.directory', {
    count: (listing?.entries ?? []).filter((entry) => !entry.directory).length,
    types: typesOf(),
  });
  $: fileOptions = (listing?.entries ?? [])
    .filter((entry) => !entry.directory)
    .map((entry): CheckOption => ({
      value: entry.path,
      label: entry.name,
      disabled: !entry.readable || Boolean(entry.refusal),
      disabledReason: refusalOf(entry),
    }));

  $: if (open && projectId) {
    const key = `${projectId}|${root}|${path}`;
    if (key !== loadedKey && !loading) {
      void load();
    }
  }
</script>

<Dialog {open} title={$t('start.source.documents')} {onClose} testid="confined-file-picker">
  <div class="file-picker__roots">
    {#if loopback}
      <SegmentedControl
        options={roots}
        value={root}
        label={$t('start.source.documents')}
        onChange={chooseRoot}
        data-testid="picker-roots"
      />
    {:else}
      <Button
        variant="secondary"
        data-testid="picker-root-home"
        disabled
        disabledReason={$t('start.documents.loopback_only')}
      >
        {$t('start.documents.root_home')}
      </Button>
    {/if}
  </div>

  <TextField
    label={root === 'checkout'
      ? $t('start.documents.root_checkout')
      : $t('start.documents.root_home')}
    value={path || '/'}
    readonly
    mono
    testid="picker-path"
  />

  {#if listing?.parent}
    <div class="file-picker__up">
      <Button variant="ghost" data-testid="picker-up" on:click={up}>
        {$t('common.action.back')}
      </Button>
    </div>
  {/if}

  {#if loading}
    <p class="file-picker__status" data-testid="picker-loading">{$t('start.state.checking')}</p>
  {:else if error}
    <p class="file-picker__error" data-testid="picker-error">{error}</p>
    <div class="file-picker__up">
      <Button variant="secondary" data-testid="picker-retry" on:click={retry}>
        {$t('start.source.retry')}
      </Button>
    </div>
  {:else}
    {#if directories.length > 0}
      <ul class="file-picker__dirs list-rows">
        {#each directories as entry (entry.path)}
          <li class="file-picker__dir list-row">
            <CheckField
              checked={selected.includes(entry.path)}
              label={entry.name}
              disabled={!entry.readable || Boolean(entry.refusal)}
              disabledReason={refusalOf(entry)}
              testid={`picker-pick-${entry.path}`}
              onchange={(checked) => pickDirectory(entry, checked)}
            />
            <Button
              variant="ghost"
              size="sm"
              data-testid={`picker-enter-${entry.path}`}
              aria-label={$t('start.documents.open_named', { name: entry.name })}
              on:click={() => enter(entry)}
            >
              {$t('start.documents.open')}
            </Button>
          </li>
        {/each}
      </ul>
    {/if}

    {#if fileOptions.length > 0}
      <CheckGroup
        legend={summary}
        options={fileOptions}
        values={selected}
        onchange={(values) => (selected = values)}
        testid="picker-files"
      />
    {:else}
      <p class="file-picker__summary" data-testid="picker-summary">{summary}</p>
    {/if}

    <CheckField
      bind:checked={byOthers}
      label={$t('start.documents.by_others')}
      description={$t('start.documents.by_others_hint')}
      testid="picker-by-others"
    />
  {/if}

  <svelte:fragment slot="footer">
    <Button variant="ghost" data-testid="picker-close" on:click={onClose}>
      {$t('common.action.close')}
    </Button>
    <Button
      variant="primary"
      data-testid="picker-add"
      disabled={selected.length === 0}
      on:click={add}
    >
      {$t('start.documents.add')}
    </Button>
  </svelte:fragment>
</Dialog>

<style>
  .file-picker__roots,
  .file-picker__up {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
  }

  .file-picker__dirs {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .file-picker__dir {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .file-picker__summary,
  .file-picker__status {
    margin: 0;
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  .file-picker__error {
    margin: 0;
    color: var(--color-danger);
  }
</style>
