import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { get } from 'svelte/store';
import {
  ATTENTION_KINDS,
  attentionActLabelOf,
  attentionDecisionOf,
  attentionFallbackKeyOf,
  attentionStore,
  attentionTargetOf,
  attentionTitleOf,
  handleNeedsOperatorChanged,
  loadAttention,
  loadMoreAttention,
  resetAttention,
  type AttentionItem,
  type AttentionKind,
  attentionCommandOf,
  identityOf,
  attentionKindMarkOf,
  attentionKitItemOf,
} from './attention';
import type { NeedsOperatorItem, NeedsOperatorPage } from '../api/client';
import { apiClient } from '../api/client';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * The attention store (shared/needs-and-find.adoc, The List of What Waits): the runtime's list as
 * it is served, in the order served, with the act of every kind, and an item resolved in another
 * client leaving with the quiet notice.
 */

/** A page of the list, as `GET /api/v1/machine/needs-operator` answers it. */
function pageOf(
  items: Array<AttentionItem | NeedsOperatorItem>,
  extra: Partial<NeedsOperatorPage> = {},
): NeedsOperatorPage {
  return {
    page: 1,
    total_pages: 1,
    has_newer: false,
    has_older: false,
    total: items.length,
    items,
    ...extra,
  };
}

/** One item of a kind, with the object it belongs to where the kind needs one. */
function itemOf(kind: AttentionKind, overrides: Partial<AttentionItem> = {}): AttentionItem {
  return {
    kind,
    link: null,
    project: null,
    epic: null,
    plan: null,
    since: null,
    blocks: 'nothing',
    ...overrides,
  };
}

/** Answers every read with the given page. */
function servePages(...pages: NeedsOperatorPage[]): void {
  let read = 0;
  globalThis.fetch = vi.fn().mockImplementation(() => {
    const page = pages[Math.min(read, pages.length - 1)];
    read += 1;
    return Promise.resolve({
      ok: true,
      status: 200,
      json: async () => page,
    });
  });
}

/** @param id a decision's id @returns the decision as the list serves it, for an act of this client */
const openDecision = (id: string) => ({ id, revision: 1, scope: 'plan', plan: 'fix-relay' });

describe('the attention store', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'pmw_secret_attention');
    resetAttention();
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it('turns every kind the runtime serves into an item with the act of its place', () => {
    const items: AttentionItem[] = [
      itemOf('cleanup_due', { link: '/api/v1/system/cleanup' }),
      itemOf('credential', { link: '/api/v1/credentials/github' }),
      itemOf('decision', {
        link: '/api/v1/plans/drop-legacy-api',
        project: { id: 'pm-mcp-clients', title: 'pm-mcp-clients' },
        plan: { id: 'drop-legacy-api', title: 'Drop the legacy endpoints' },
        blocks: 'plan',
      }),
      itemOf('findings', {
        link: '/api/v1/epics/relay-hardening',
        epic: { id: 'relay-hardening', title: 'Relay Hardening' },
        blocks: 'epic',
      }),
      itemOf('setup', {
        link: '/api/v1/projects/plan-marshall',
        project: { id: 'plan-marshall', title: 'plan-marshall' },
      }),
      itemOf('held', {
        link: '/api/v1/plans/fix-relay',
        plan: { id: 'fix-relay', title: 'Fix Relay Transport' },
        blocks: 'plan',
      }),
    ];

    expect(ATTENTION_KINDS).toContain('cleanup_due');
    expect(new Set(items.map((item) => item.kind))).toEqual(
      new Set(['cleanup_due', 'credential', 'decision', 'findings', 'setup', 'held']),
    );
    expect(attentionTargetOf(items[0])).toBe('/system/cleanup');
    expect(attentionTargetOf(items[1])).toBe('/settings?tab=credentials');
    expect(attentionTargetOf(items[2])).toBe('/plans/drop-legacy-api');
    expect(attentionTargetOf(items[3])).toBe('/epics/relay-hardening');
    expect(attentionTargetOf(items[4])).toBe('/projects/plan-marshall');
    expect(attentionTargetOf(items[5])).toBe('/plans/fix-relay');
  });

  it('leads a short disk to the disks of the system, and names it by what lies on it', async () => {
    const disk = {
      machine_store: false,
      projects: [{ id: 'pm-mcp-core', title: 'pm-mcp-core' }],
      free_bytes: 3328599654,
      short: true,
      jobs_waiting: 4,
    };
    servePages(
      pageOf([
        { kind: 'disk_short', link: '/api/v1/system', blocks: 'task', disk },
        {
          kind: 'disk_short',
          link: '/api/v1/system',
          blocks: 'task',
          disk: { ...disk, machine_store: true, projects: [] },
        },
      ]),
    );

    await loadAttention();

    const [projectDisk, storeDisk] = get(attentionStore).items;
    expect(attentionTargetOf(projectDisk)).toBe('/system#disks');
    expect(attentionKindMarkOf(projectDisk)).toBe('machine');
    expect(projectDisk.disk).toEqual(disk);
    expect(attentionFallbackKeyOf(projectDisk)).toBe('overview.needs.subject.disk_projects');
    expect(attentionFallbackKeyOf(storeDisk)).toBe('overview.needs.subject.disk_store');
    expect(identityOf(projectDisk)).not.toBe(identityOf(storeDisk));
  });

  it('opens no place for a refused kit item, names it by its link and says the command', () => {
    const machine = itemOf('kit_refused', { link: '/api/v1/kit/items/github' });
    const project = itemOf('kit_refused', {
      link: '/api/v1/kit/items/our%20style',
      project: { id: 'pm-mcp-core', title: 'pm-mcp-core' },
    });

    expect(attentionTargetOf(machine)).toBe('');
    expect(attentionTargetOf(project)).toBe('');
    expect(attentionKitItemOf(machine)).toBe('github');
    expect(attentionKitItemOf(project)).toBe('our style');
    expect(attentionCommandOf(machine)).toBe('kit');
    expect(attentionCommandOf(project)).toBe('kit --project pm-mcp-core');
    expect(attentionCommandOf(itemOf('cleanup_due'))).toBeNull();
  });

  it('opens a decision its link names when the item belongs to no work', () => {
    const item = itemOf('decision', { link: '/api/v1/plans/fix-relay/decisions/Q-016' });

    expect(attentionTargetOf(item)).toBe('/decisions/fix-relay%2FQ-016');
    expect(attentionTitleOf(item)).toBe('');
    expect(attentionFallbackKeyOf(item)).toBe('overview.needs.decision');
    // The act names what the row asks for, never the object or its bare id again.
    expect(attentionActLabelOf(item)).toEqual({ key: 'overview.needs.act.decision' });
  });

  it.each([
    ['/api/v1/epics/relay-hardening/decisions/Q-016', '/decisions/relay-hardening%2FQ-016'],
    ['/api/v1/entries/e-7/decisions/Q-016', '/decisions/e-7%2FQ-016'],
    [
      '/api/v1/projects/pm-mcp-clients/workspace/decisions/Q-016',
      '/decisions/pm-mcp-clients%2FQ-016',
    ],
    ['/api/v1/machine/decisions/Q-016', '/decisions/machine%2FQ-016'],
  ])('opens the decision of %s in its scope', (link, target) => {
    expect(attentionTargetOf(itemOf('decision', { link }))).toBe(target);
  });

  it('gives every kind the runtime serves its act word', () => {
    const shared: Partial<Record<AttentionKind, string>> = {
      stalled: 'check',
      overdue: 'check',
      condition: 'check',
      landing_failed: 'check',
      integrity_hold: 'unblock',
      held: 'unblock',
      other: 'open',
    };
    const expected = new Map<AttentionKind, string>(
      ATTENTION_KINDS.map((kind) => [kind, `overview.needs.act.${shared[kind] ?? kind}`]),
    );

    for (const kind of ATTENTION_KINDS) {
      expect(attentionActLabelOf(itemOf(kind)).key, `kind ${kind}`).toBe(expected.get(kind));
    }
  });

  /**
   * The act word of every wire kind, in English and in German: the table of the row anatomy
   * (`needs-and-find.adoc`, Texts), read from an item as the runtime serves it. A wire kind is a
   * spelling the runtime may send — the kinds of `NeedsOperatorKind`, the specification's
   * `waiver_request`, `operator_wait` and `integrity_pause`, and a kind the contract does not name,
   * which is `other` like any kind this client predates, and asks for `Open`.
   */
  type ActWord = readonly [key: string, en: string, de: string];

  /** The act word of each kind: a kind added to `ATTENTION_KINDS` does not compile without one. */
  const ACT_WORDS: Readonly<Record<AttentionKind, ActWord>> = {
    decision: ['overview.needs.act.decision', 'Decide', 'Entscheiden'],
    waiver: ['overview.needs.act.waiver', 'Review', 'Prüfen'],
    waits_for_you: ['overview.needs.act.waits_for_you', 'Answer', 'Antworten'],
    stalled: ['overview.needs.act.check', 'Check', 'Nachsehen'],
    overdue: ['overview.needs.act.check', 'Check', 'Nachsehen'],
    condition: ['overview.needs.act.check', 'Check', 'Nachsehen'],
    landing_failed: ['overview.needs.act.check', 'Check', 'Nachsehen'],
    integrity_hold: ['overview.needs.act.unblock', 'Unblock', 'Freigeben'],
    held: ['overview.needs.act.unblock', 'Unblock', 'Freigeben'],
    findings: ['overview.needs.act.findings', 'Triage', 'Sichten'],
    setup: ['overview.needs.act.setup', 'Set up', 'Einrichten'],
    credential: ['overview.needs.act.credential', 'Renew', 'Erneuern'],
    cleanup_due: ['overview.needs.act.cleanup_due', 'Clean up', 'Aufräumen'],
    disk_short: ['overview.needs.act.disk_short', 'Show the disk', 'Festplatte anzeigen'],
    kit_refused: ['overview.needs.act.kit_refused', 'Confirm', 'Bestätigen'],
    other: ['overview.needs.act.open', 'Open', 'Öffnen'],
  };

  /** The other spellings the runtime may send, each with the kind it is read as. */
  const WIRE_ALIASES: ReadonlyArray<readonly [wire: string, kind: AttentionKind]> = [
    ['waiver_request', 'waiver'],
    ['operator_wait', 'waits_for_you'],
    ['integrity_pause', 'integrity_hold'],
    ['something_new', 'other'],
  ];

  /** Every wire kind with its act word: the kinds themselves, read from their set, then the aliases. */
  const WIRE_ACT_WORDS: ReadonlyArray<
    readonly [wire: string, key: string, en: string, de: string]
  > = [
    ...ATTENTION_KINDS.map((kind) => [kind, ...ACT_WORDS[kind]] as const),
    ...WIRE_ALIASES.map(([wire, kind]) => [wire, ...ACT_WORDS[kind]] as const),
  ];

  it('reaches the act word of every wire kind from an item the runtime served', async () => {
    servePages(
      pageOf(
        WIRE_ACT_WORDS.map(([kind], index) => ({
          kind,
          link: `/api/v1/plans/plan-${index}`,
          blocks: 'nothing',
        })),
      ),
    );
    const english = loadMessages('en');
    const german = loadMessages('de');

    await loadAttention();

    const items = get(attentionStore).items;
    expect(items).toHaveLength(WIRE_ACT_WORDS.length);
    WIRE_ACT_WORDS.forEach(([wire, key, en, de], index) => {
      const act = attentionActLabelOf(items[index]).key;
      expect(act, `wire kind ${wire}`).toBe(key);
      expect(english[act], `wire kind ${wire}, en`).toBe(en);
      expect(german[act], `wire kind ${wire}, de`).toBe(de);
    });
    // Every kind an item can have is reached from the wire, so no arm of the act words is dead.
    expect(new Set(items.map((item) => item.kind))).toEqual(new Set(ATTENTION_KINDS));
  });

  it('names the decision an item’s link names, and none for a link to its plan', () => {
    expect(
      attentionDecisionOf(itemOf('decision', { link: '/api/v1/plans/fix-relay/decisions/Q-009' })),
    ).toBe('Q-009');
    expect(
      attentionDecisionOf(
        itemOf('waiver', { link: '/api/v1/plans/fix-relay/decisions/W%2F3?from=inbox' }),
      ),
    ).toBe('W/3');
    expect(
      attentionDecisionOf(itemOf('decision', { link: '/api/v1/plans/drop-legacy-api' })),
    ).toBeNull();
    expect(attentionDecisionOf(itemOf('decision'))).toBeNull();
  });

  it('gives every kind the runtime serves a place and an act', () => {
    for (const kind of ATTENTION_KINDS) {
      const item = itemOf(kind);

      // The app has no page of the kit yet: that row says the command instead of opening a place.
      if (attentionCommandOf(item) === null) {
        expect(attentionTargetOf(item), `kind ${kind} names no place`).toMatch(/^\//);
      }
      expect(attentionActLabelOf(item).key, `kind ${kind} names no act`).toMatch(
        /^[a-z_]+\.[a-z_.]+$/,
      );
    }
  });

  it('maps every wire spelling of a kind to the one the client reads', async () => {
    servePages(
      pageOf([
        { kind: 'waiver_request', blocks: 'nothing' },
        { kind: 'operator_wait', blocks: 'nothing' },
        { kind: 'integrity_pause', blocks: 'nothing' },
        { kind: 'something_new', blocks: 'nothing' },
      ]),
    );

    await loadAttention();

    expect(get(attentionStore).items.map((item) => item.kind)).toEqual([
      'waiver',
      'waits_for_you',
      'integrity_hold',
      'other',
    ]);
  });

  it('keeps the order the runtime served, blocking first', async () => {
    servePages(
      pageOf([
        itemOf('decision', { plan: { id: 'a', title: 'A' }, blocks: 'plan' }),
        itemOf('cleanup_due'),
        itemOf('decision', { plan: { id: 'b', title: 'B' }, blocks: 'plan' }),
      ]),
    );

    await loadAttention();

    expect(get(attentionStore).items.map((item) => item.kind)).toEqual([
      'decision',
      'cleanup_due',
      'decision',
    ]);
    expect(get(attentionStore).total).toBe(3);
  });

  it('carries every kind of the runtime enum, so a new one is noticed here', () => {
    const source = fs.readFileSync(
      path.resolve(
        __dirname,
        '../../../../pm-api/src/main/java/de/planmarshall/api/overview/NeedsOperatorKind.java',
      ),
      'utf8',
    );
    const wire = Array.from(source.matchAll(/^\s{4}[A-Z0-9_]+\(['"]([a-z0-9_]+)['"]\)/gm)).map(
      (match) => match[1],
    );

    expect(wire.length).toBeGreaterThan(0);
    expect([...ATTENTION_KINDS]).toEqual(wire);
  });

  it('drops a report, because a report is never an item', async () => {
    servePages(
      pageOf([
        itemOf('decision', { plan: { id: 'a', title: 'A' } }),
        { kind: 'report', link: '/api/v1/reports/7', blocks: 'nothing' },
      ]),
    );

    await loadAttention();

    expect(get(attentionStore).items.map((item) => item.kind)).toEqual(['decision']);
  });

  it('lets an answered decision leave when another client resolves it, with the quiet notice', async () => {
    servePages(
      pageOf([
        itemOf('decision', { plan: { id: 'a', title: 'A' }, blocks: 'plan' }),
        itemOf('cleanup_due'),
      ]),
      pageOf([itemOf('cleanup_due')]),
    );

    await loadAttention();
    expect(get(attentionStore).items).toHaveLength(2);

    await handleNeedsOperatorChanged();

    expect(get(attentionStore).items.map((item) => item.kind)).toEqual(['cleanup_due']);
    expect(get(attentionStore).total).toBe(1);
    expect(get(attentionStore).leftNotice).toBe('decision');
    expect(get(attentionStore).leftSeq).toBe(1);
  });

  it.each([
    ['still short with one project more', ['pm-mcp-core', 'api-sheriff'], null],
    ['short no longer, while another disk is', ['old-sandbox'], 'disk_short'],
  ])('tells a short disk that is %s from one that has space again', async (_what, ids, notice) => {
    const shortDisk = (projects: string[]): AttentionItem =>
      itemOf('disk_short', {
        link: '/api/v1/system',
        disk: {
          machine_store: false,
          projects: projects.map((id) => ({ id, title: id })),
          free_bytes: 3328599654,
          short: true,
          jobs_waiting: 4,
        },
      });
    servePages(pageOf([shortDisk(['pm-mcp-core'])]), pageOf([shortDisk(ids)]));

    await loadAttention();
    await handleNeedsOperatorChanged();

    expect(get(attentionStore).leftNotice).toBe(notice);
  });

  it.each([
    ['is told', undefined, ['pm-mcp-core']],
    ['is told no more', ['pm-mcp-core'], undefined],
  ])('calls a disk short still when what lies on it %s', async (_what, before, after) => {
    const shortDisk = (projects: string[] | undefined): AttentionItem =>
      itemOf('disk_short', {
        link: '/api/v1/system',
        disk: projects && {
          machine_store: false,
          projects: projects.map((id) => ({ id, title: id })),
          free_bytes: 3328599654,
          short: true,
          jobs_waiting: 4,
        },
      });
    servePages(pageOf([shortDisk(before)]), pageOf([shortDisk(after)]));

    await loadAttention();
    await handleNeedsOperatorChanged();

    expect(get(attentionStore).leftNotice).toBeNull();
  });

  it('names no departure when a new item only pushed the others down', async () => {
    servePages(
      pageOf([itemOf('cleanup_due'), itemOf('credential')], { has_older: true, total: 3 }),
      pageOf([itemOf('decision'), itemOf('cleanup_due')], { has_older: true, total: 3 }),
    );

    await loadAttention();
    await handleNeedsOperatorChanged();

    // The credential is not in the page any more, but the read is partial and the total did not
    // shrink: it moved down, so nothing is announced.
    expect(get(attentionStore).leftNotice).toBeNull();
    expect(get(attentionStore).leftSeq).toBe(0);
  });

  it('announces a departure of a complete read even when a new item keeps the total', async () => {
    servePages(
      pageOf([itemOf('cleanup_due'), itemOf('credential')]),
      pageOf([itemOf('decision'), itemOf('cleanup_due')]),
    );

    await loadAttention();
    await handleNeedsOperatorChanged();

    // The whole list is served, so the absent credential was resolved even though the total is 2.
    expect(get(attentionStore).leftNotice).toBe('credential');
    expect(get(attentionStore).leftSeq).toBe(1);
  });

  it('reads the next page at the end, so the count and the rows agree', async () => {
    servePages(
      pageOf([itemOf('decision', { plan: { id: 'a', title: 'A' } })], {
        has_older: true,
        total: 2,
      }),
      pageOf([itemOf('cleanup_due')], { page: 2, has_older: false, total: 2 }),
    );

    await loadAttention();
    expect(get(attentionStore).hasOlder).toBe(true);
    expect(get(attentionStore).total).toBe(2);

    await loadMoreAttention();

    expect(get(attentionStore).items.map((item) => item.kind)).toEqual(['decision', 'cleanup_due']);
    expect(get(attentionStore).hasOlder).toBe(false);
    expect(get(attentionStore).total).toBe(2);
  });

  it('counts the rows a page serves when the runtime carries no total', async () => {
    // A state of the mock runtime serves only `items`; a total it does not carry is its rows.
    servePages({ items: [itemOf('cleanup_due'), itemOf('credential')] } as NeedsOperatorPage);

    await loadAttention();

    expect(get(attentionStore).total).toBe(2);
    expect(get(attentionStore).hasOlder).toBe(false);
  });

  it('keeps the title of a decision as the runtime serves it, and none for a blank one or another kind', async () => {
    const wire: NeedsOperatorItem[] = [
      {
        kind: 'decision',
        link: '/api/v1/plans/fix-relay/decisions/Q-016',
        blocks: 'plan',
        title: 'Which port?',
      },
      {
        kind: 'decision',
        link: '/api/v1/plans/fix-relay/decisions/Q-017',
        blocks: 'plan',
        title: '  ',
      },
      { kind: 'held', link: '/api/v1/plans/fix-relay', blocks: 'plan' },
    ];
    servePages(pageOf(wire));

    await loadAttention();

    expect(get(attentionStore).items.map((item) => item.title ?? null)).toEqual([
      'Which port?',
      null,
      null,
    ]);
  });

  it('keeps the list it had when a read fails, and says the read failed', async () => {
    servePages(pageOf([itemOf('cleanup_due')]));
    await loadAttention();

    globalThis.fetch = vi.fn().mockRejectedValue(new TypeError('connection lost'));
    await loadAttention();

    expect(get(attentionStore).items.map((item) => item.kind)).toEqual(['cleanup_due']);
    expect(get(attentionStore).loadError).not.toBeNull();
  });

  it('never calls an item with a moved since a departure: it is still the same item', async () => {
    servePages(
      pageOf([itemOf('cleanup_due', { since: '2026-01-01T00:00:00Z' })]),
      pageOf([itemOf('cleanup_due', { since: '2026-01-02T00:00:00Z' })]),
    );

    await loadAttention();
    await handleNeedsOperatorChanged();

    // The item is still served; only its since moved, which is no resolution anywhere.
    expect(get(attentionStore).items.map((item) => item.kind)).toEqual(['cleanup_due']);
    expect(get(attentionStore).leftNotice).toBeNull();
    expect(get(attentionStore).leftSeq).toBe(0);
  });

  it('announces no departure for the decision this client answered', async () => {
    const decision = itemOf('decision', {
      link: '/api/v1/plans/fix-relay/decisions/Q-7',
      blocks: 'nothing',
    });
    const pages = [pageOf([decision, itemOf('cleanup_due')]), pageOf([itemOf('cleanup_due')])];
    let read = 0;
    globalThis.fetch = vi.fn().mockImplementation((url: string) => {
      if (String(url).includes('/answer')) {
        return Promise.resolve({
          ok: true,
          status: 200,
          json: async () => ({ status: 'answered' }),
        });
      }
      const page = pages[Math.min(read, pages.length - 1)];
      read += 1;
      return Promise.resolve({ ok: true, status: 200, json: async () => page });
    });
    await loadAttention();

    // The operator answers it in this client.
    await apiClient.answerDecision(openDecision('Q-7'), { option: '1' });
    await handleNeedsOperatorChanged();

    expect(get(attentionStore).items.map((item) => item.kind)).toEqual(['cleanup_due']);
    // The departure is this client's own answer, never another client's resolution.
    expect(get(attentionStore).leftNotice).toBeNull();
    expect(get(attentionStore).leftSeq).toBe(0);
  });

  it('announces the departure of a decision answered elsewhere when this client answered its namesake', async () => {
    const decision = itemOf('decision', {
      link: '/api/v1/plans/storage-v2/decisions/Q-7',
      blocks: 'nothing',
    });
    const pages = [pageOf([decision, itemOf('cleanup_due')]), pageOf([itemOf('cleanup_due')])];
    let read = 0;
    globalThis.fetch = vi.fn().mockImplementation((url: string) => {
      if (String(url).includes('/answer')) {
        return Promise.resolve({
          ok: true,
          status: 200,
          json: async () => ({ status: 'answered' }),
        });
      }
      const page = pages[Math.min(read, pages.length - 1)];
      read += 1;
      return Promise.resolve({ ok: true, status: 200, json: async () => page });
    });
    await loadAttention();

    await apiClient.answerDecision(openDecision('Q-7'), { option: '1' });
    await handleNeedsOperatorChanged();

    expect(get(attentionStore).leftSeq).toBe(1);
  });

  it('announces no departure for the decision this client withdrew', async () => {
    const decision = itemOf('decision', {
      link: '/api/v1/plans/fix-relay/decisions/Q-8',
      blocks: 'nothing',
    });
    const pages = [pageOf([decision, itemOf('cleanup_due')]), pageOf([itemOf('cleanup_due')])];
    let read = 0;
    globalThis.fetch = vi.fn().mockImplementation((url: string) => {
      if (String(url).includes('/withdraw')) {
        return Promise.resolve({
          ok: true,
          status: 200,
          json: async () => ({ status: 'withdrawn' }),
        });
      }
      const page = pages[Math.min(read, pages.length - 1)];
      read += 1;
      return Promise.resolve({ ok: true, status: 200, json: async () => page });
    });
    await loadAttention();

    // The operator withdraws it in this client.
    await apiClient.withdrawDecision(openDecision('Q-8'));
    await handleNeedsOperatorChanged();

    expect(get(attentionStore).items.map((item) => item.kind)).toEqual(['cleanup_due']);
    expect(get(attentionStore).leftNotice).toBeNull();
    expect(get(attentionStore).leftSeq).toBe(0);
  });

  it('keeps the mark of a failed answer from hiding another client’s resolution', async () => {
    const decision = itemOf('decision', {
      link: '/api/v1/plans/fix-relay/decisions/Q-9',
      blocks: 'nothing',
    });
    const pages = [pageOf([decision, itemOf('cleanup_due')]), pageOf([itemOf('cleanup_due')])];
    let read = 0;
    globalThis.fetch = vi.fn().mockImplementation((url: string) => {
      if (String(url).includes('/answer')) {
        return Promise.resolve({ ok: false, status: 500, json: async () => ({ error: 'failed' }) });
      }
      const page = pages[Math.min(read, pages.length - 1)];
      read += 1;
      return Promise.resolve({ ok: true, status: 200, json: async () => page });
    });
    await loadAttention();

    // The answer fails; the decision really was resolved elsewhere.
    await expect(apiClient.answerDecision(openDecision('Q-9'), { option: '1' })).rejects.toThrow();
    await handleNeedsOperatorChanged();

    expect(get(attentionStore).items.map((item) => item.kind)).toEqual(['cleanup_due']);
    expect(get(attentionStore).leftNotice).toBe('decision');
  });

  it.each([
    ['answer', () => apiClient.answerDecision(openDecision('Q-9'), { option: '1' })],
    ['withdraw', () => apiClient.withdrawDecision(openDecision('Q-9'))],
  ])('names no other client for a decision whose %s lost its response', async (path, act) => {
    const decision = itemOf('decision', {
      link: '/api/v1/plans/fix-relay/decisions/Q-9',
      blocks: 'nothing',
    });
    const pages = [pageOf([decision, itemOf('cleanup_due')]), pageOf([itemOf('cleanup_due')])];
    let read = 0;
    globalThis.fetch = vi.fn().mockImplementation((url: string) => {
      if (String(url).endsWith(`/${path}`)) return Promise.reject(new TypeError('Failed to fetch'));
      const page = pages[Math.min(read, pages.length - 1)];
      read += 1;
      return Promise.resolve({ ok: true, status: 200, json: async () => page });
    });
    await loadAttention();

    await expect(act()).rejects.toThrow('network_offline');
    await handleNeedsOperatorChanged();

    expect(get(attentionStore).items.map((item) => item.kind)).toEqual(['cleanup_due']);
    expect(get(attentionStore).leftNotice).toBeNull();
  });

  it('names no other client either when the repeated answer comes too late', async () => {
    const decision = itemOf('decision', {
      link: '/api/v1/plans/fix-relay/decisions/Q-9',
      blocks: 'nothing',
    });
    const pages = [pageOf([decision, itemOf('cleanup_due')]), pageOf([itemOf('cleanup_due')])];
    let read = 0;
    let isLost = true;
    globalThis.fetch = vi.fn().mockImplementation((url: string) => {
      if (String(url).endsWith('/answer')) {
        if (isLost) return Promise.reject(new TypeError('Failed to fetch'));
        return Promise.resolve({
          ok: false,
          status: 409,
          json: async () => ({ error: 'already_answered' }),
        });
      }
      const page = pages[Math.min(read, pages.length - 1)];
      read += 1;
      return Promise.resolve({ ok: true, status: 200, json: async () => page });
    });
    await loadAttention();
    const answer = () => apiClient.answerDecision(openDecision('Q-9'), { option: '1' });

    await expect(answer()).rejects.toThrow('network_offline');
    isLost = false;
    await expect(answer()).rejects.toThrow('already_answered');
    await handleNeedsOperatorChanged();

    expect(get(attentionStore).leftNotice).toBeNull();
  });

  it('appends a later page without repeating an item the list already shows', async () => {
    servePages(
      pageOf([itemOf('decision', { plan: { id: 'a', title: 'A' }, blocks: 'plan' })], {
        has_older: true,
        total: 2,
      }),
      pageOf(
        [
          itemOf('decision', { plan: { id: 'a', title: 'A' }, blocks: 'plan' }),
          itemOf('cleanup_due'),
        ],
        { page: 2, has_older: false, total: 2 },
      ),
    );

    await loadAttention();
    await loadMoreAttention();

    expect(get(attentionStore).items.map((item) => item.kind)).toEqual(['decision', 'cleanup_due']);
    expect(get(attentionStore).total).toBe(2);
  });

  it('keeps two items of one kind that differ only in their since, through a change as well', async () => {
    const heldSinceYesterday = itemOf('held', {
      plan: { id: 'a', title: 'A' },
      since: '2026-01-01T00:00:00Z',
      blocks: 'plan',
    });
    const heldSinceToday = itemOf('held', {
      plan: { id: 'a', title: 'A' },
      since: '2026-01-02T00:00:00Z',
      blocks: 'plan',
    });
    servePages(
      pageOf([heldSinceYesterday, heldSinceToday]),
      pageOf([heldSinceYesterday, heldSinceToday]),
    );

    await loadAttention();
    await handleNeedsOperatorChanged();

    // They are two rows the runtime serves, not one row read twice, and a change keeps both.
    expect(get(attentionStore).items).toHaveLength(2);
    expect(get(attentionStore).total).toBe(2);
    expect(get(attentionStore).leftNotice).toBeNull();
  });

  it('drops a read that was in flight when the list was reset', async () => {
    // Arrange: a read whose answer arrives after the list was reset
    let answerRead!: () => void;
    globalThis.fetch = vi.fn().mockImplementation(
      () =>
        new Promise((resolve) => {
          answerRead = () =>
            resolve({
              ok: true,
              status: 200,
              json: async () => pageOf([itemOf('cleanup_due')]),
            });
        }),
    );

    // Act
    const pending = loadAttention();
    resetAttention();
    answerRead();
    await pending;

    // Assert: the revoked list keeps nothing from the read it superseded
    expect(get(attentionStore).items).toHaveLength(0);
    expect(get(attentionStore).loaded).toBe(false);
  });

  it('keeps two items of one kind that differ only in their since, across pages too', async () => {
    const heldSinceYesterday = itemOf('held', {
      plan: { id: 'a', title: 'A' },
      since: '2026-01-01T00:00:00Z',
      blocks: 'plan',
    });
    const heldSinceToday = itemOf('held', {
      plan: { id: 'a', title: 'A' },
      since: '2026-01-02T00:00:00Z',
      blocks: 'plan',
    });
    servePages(
      pageOf([heldSinceYesterday], { has_older: true, total: 2 }),
      pageOf([heldSinceToday], { page: 2, has_older: false, total: 2 }),
    );

    await loadAttention();
    await loadMoreAttention();

    // Two rows the runtime serves, not one row read twice: the later page's row keeps its place.
    expect(get(attentionStore).items).toHaveLength(2);
    expect(get(attentionStore).total).toBe(2);
  });

  it('keeps the page a Show more asked for when a change arrives while it is in flight', async () => {
    // Arrange: page 1, then a page 2 the person asked for and that has not answered yet
    let answerSecond!: () => void;
    let call = 0;
    const first = pageOf([itemOf('decision', { plan: { id: 'a', title: 'A' }, blocks: 'plan' })], {
      has_older: true,
      total: 2,
    });
    const second = pageOf([itemOf('credential')], { page: 2, has_older: false, total: 2 });
    globalThis.fetch = vi.fn().mockImplementation(() => {
      call += 1;
      if (call === 1) return Promise.resolve({ ok: true, status: 200, json: async () => first });
      if (call === 2) {
        return new Promise((resolve) => {
          answerSecond = () => resolve({ ok: true, status: 200, json: async () => second });
        });
      }
      const page = call === 3 ? first : second;
      return Promise.resolve({ ok: true, status: 200, json: async () => page });
    });
    await loadAttention();

    // Act: the person asks for page 2, and a change arrives before it answers
    const more = loadMoreAttention();
    await handleNeedsOperatorChanged();
    answerSecond!();
    await more;

    // Assert: the requested page is in the list, and the list stands on page 2
    const state = get(attentionStore);
    expect(state.page).toBe(2);
    expect(state.items.map((item) => item.kind)).toEqual(['decision', 'credential']);
    expect(state.total).toBe(2);
  });
});
