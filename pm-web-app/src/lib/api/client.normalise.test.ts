import { describe, it, expect, vi, beforeEach } from 'vitest';
import { ApiClient } from './client';

/**
 * The runtime writes these records under names of its own (`project_id`, `tokens`,
 * `newer_version`, `size_bytes`); the views read the short names. These tests pin the wiring.
 */
describe('ApiClient wire normalisation', () => {
  let client: ApiClient;

  beforeEach(() => {
    localStorage.clear();
    client = new ApiClient('http://localhost:7420');
  });

  /** @param body the response body @returns a fetch stub answering it */
  function respond(body: unknown): void {
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => body,
    });
  }

  it('reads a report origin and a deleted subject from the runtime spelling', async () => {
    respond({
      items: [
        {
          id: 'rep-1',
          from: { project_id: 'pm-mcp-clients', epic_id: 'relay', plan_id: 'fix' },
          kind: 'plan.ended',
          subject: 'fix ended',
          created_at: '2026-10-16T11:20:00Z',
          subject_deleted: true,
        },
      ],
      unread_count: 1,
      has_older: false,
      older_count: 0,
    });

    const page = await client.getReports();

    expect(page.items[0].from).toMatchObject({
      project: 'pm-mcp-clients',
      epic: 'relay',
      plan: 'fix',
    });
    expect(page.items[0].subject_deleted).toBe(true);
  });

  it('reads a report origin by the names of the contract only, never by the names the view reads', async () => {
    respond({
      items: [
        {
          id: 'rep-1',
          from: { project: 'pm-mcp-clients', epic: 'relay', plan: 'fix' },
          kind: 'plan.ended',
          subject: 'fix ended',
          created_at: '2026-10-16T11:20:00Z',
          detail_disabled: true,
        },
      ],
      unread_count: 1,
      has_older: false,
      older_count: 0,
    });

    const page = await client.getReports();

    expect(page.items[0].from.project).toBeUndefined();
    expect(page.items[0].from.epic).toBeUndefined();
    expect(page.items[0].from.plan).toBeUndefined();
    expect(page.items[0].subject_deleted).toBe(false);
  });

  it.each([
    ['a bare array', [{ id: 'rep-1', from: {}, kind: 'plan.ended', subject: 's', created_at: 'now' }]],
    ['a member reports', { reports: [{ id: 'rep-1', from: {}, kind: 'plan.ended', subject: 's', created_at: 'now' }] }],
  ])('reads the one shape of the reports page, and no report from %s', async (_name, body) => {
    respond(body);

    const page = await client.getReports();

    expect(page).toEqual({
      items: [],
      unread_count: 0,
      oldest_unread_time: undefined,
      has_older: false,
      older_count: 0,
    });
  });

  it('reads the oldest unread time and the older reports by the names of the contract only', async () => {
    respond({ items: [], unread_count: 0, oldest_unread: '2026-10-16T11:20:00Z', older_count: 2 });

    const page = await client.getReports();

    expect(page.oldest_unread_time).toBeUndefined();
    // Whether older reports exist is the runtime's own word, not a count read as one.
    expect(page.has_older).toBe(false);
    expect(page.older_count).toBe(2);
  });

  it('reads no runtime metric by a name the view reads: the snapshot writes the contract names', async () => {
    respond({
      runtime: {
        version: '0.9.1',
        build_date: '2026-10-02',
        memory_used_bytes: 100,
        memory_max_bytes: 200,
        memory_resident_bytes: 150,
        disk_measured_at: 'today',
        loopback_address: '127.0.0.1:7420',
        lan_address: '192.168.0.2:7420',
        lan_devices_count: 2,
        upgrade_available_version: '0.10.0',
        upgrade_possible: true,
        upgrade_disabled_reason: 'none',
      },
      work: {},
      workers: [],
      jobs: {},
      models: [],
      cleanup: {},
      window: 'today',
    });

    const { runtime } = await client.getSystemSnapshot('today');

    expect(runtime).toMatchObject({ version: '0.9.1', loopback_address: null, lan_address: null, upgrade_possible: false });
    expect(runtime.build_date).toBeUndefined();
    expect(runtime.memory_used_bytes).toBeUndefined();
    expect(runtime.memory_max_bytes).toBeUndefined();
    expect(runtime.memory_resident_bytes).toBeUndefined();
    expect(runtime.disk_measured_at).toBeUndefined();
    expect(runtime.lan_devices_count).toBeUndefined();
    expect(runtime.upgrade_available_version).toBeUndefined();
    expect(runtime.upgrade_disabled_reason).toBeUndefined();
  });

  it('reads no token figure by a name the view reads: the report writes the contract names', async () => {
    respond({
      plan_id: 'fix',
      title: 'fix',
      from: { project_id: 'pm-mcp-clients', plan_id: 'fix' },
      outcome: 'merged',
      token_usage: {
        total: 10,
        input: 8,
        output: 2,
        by_phase: [{ name: 'execute', total: 10, input: 8, output: 2, unmeasured: 1, floor: true, harness_model: 'claude:opus' }],
        by_role: [],
        by_model: [],
      },
    });

    const report = await client.getPlanCompletion('fix');

    expect(report.token_usage).toMatchObject({ total: 0, input: 0, output: 0 });
    expect(report.token_usage?.by_phase[0]).toMatchObject({
      name: '',
      total: 0,
      input: 0,
      output: 0,
      unmeasured: 0,
      floor: false,
    });
    expect(report.token_usage?.by_phase[0].harness_model).toBeUndefined();
  });

  it('reads the completion report tokens under the names the view reads', async () => {
    respond({
      plan_id: 'fix',
      title: 'fix',
      from: { project_id: 'pm-mcp-clients', plan_id: 'fix' },
      outcome: 'merged',
      started_at: '2026-10-16T08:40:00Z',
      ended_at: '2026-10-16T11:20:00Z',
      duration_seconds: 9600,
      paused_seconds: 0,
      deliverables: [],
      replanning_records: [],
      decision_records: [],
      token_usage: {
        total_tokens: 100,
        input_tokens: 70,
        output_tokens: 30,
        duration_seconds: 9600,
        workers_count: 1,
        models_count: 1,
        tasks_measured: 3,
        tasks_total: 4,
        is_floor: true,
        unmeasured_reason: 'their worker was terminated',
        by_phase: [
          {
            label: 'refine',
            tokens: 100,
            input_tokens: 70,
            output_tokens: 30,
            unmeasured_tasks: 1,
            is_floor: true,
            // TokenBreakdownItem writes the role's pin as `details` and the raw figures as
            // `components`.
            details: 'claude:opus-5.5 · high',
            components: { input: 70, cache_read: 0, cache_write: 0, output: 30, reasoning: 0 },
          },
        ],
        by_role: [],
        by_model: [],
        waste_records: [],
        total_waste_tokens: 0,
        waste_share_percent: 0,
      },
    });

    const report = await client.getPlanCompletion('fix');

    expect(report.from.plan).toBe('fix');
    expect(report.token_usage?.total).toBe(100);
    expect(report.token_usage?.input).toBe(70);
    expect(report.token_usage?.is_floor).toBe(true);
    expect(report.token_usage?.by_phase[0]).toMatchObject({
      name: 'refine',
      total: 100,
      input: 70,
      output: 30,
      unmeasured: 1,
      floor: true,
      harness_model: 'claude:opus-5.5 · high',
    });
    expect(report.token_usage?.by_phase[0].components?.input).toBe(70);
  });

  it('reads the runtime metrics and models under the view names', async () => {
    respond({
      runtime: {
        version: '0.9.1',
        build: '2026-10-02 (a1b2c3d)',
        heap_used_bytes: 100,
        heap_max_bytes: 200,
        resident_memory_bytes: 150,
        cpu_percent: 4,
        paired_devices_count: 2,
        loopback_listener: '127.0.0.1:7420',
        network_listener: 'off',
        newer_version: '0.10.0',
        newer_version_date: '2026-10-16',
        newer_version_checked_at: 'today 08:14',
        release_notes_link: '/api/v1/system/release-notes?version=0.10.0',
        upgrade_supported: true,
      },
      work: {},
      workers: [],
      jobs: {},
      models: [
        {
          harness_and_model: 'claude:opus',
          role: 'planner',
          calls_count: 2,
          tokens_total: 10,
          tokens_in: 8,
          tokens_out: 2,
          errors_count: 0,
          retries_count: 0,
          is_floor: true,
          unmeasured_calls: 1,
        },
      ],
      cleanup: {
        plans_count: 1,
        epics_count: 2,
        logs_count: 3,
        reports_count: 4,
        projects_count: 5,
      },
      window: 'today',
    });

    const snapshot = await client.getSystemSnapshot('today');

    expect(snapshot.runtime).toMatchObject({
      build_date: '2026-10-02 (a1b2c3d)',
      memory_used_bytes: 100,
      memory_max_bytes: 200,
      memory_resident_bytes: 150,
      cpu_measured: true,
      lan_devices_count: 2,
      loopback_address: '127.0.0.1:7420',
      lan_address: null,
      upgrade_available_version: '0.10.0',
      upgrade_possible: true,
      upgrade_release_notes_url: '/api/v1/system/release-notes?version=0.10.0',
    });
    expect(snapshot.models[0]).toMatchObject({
      id: 'claude:opus',
      tokens_unmeasured: true,
      unmeasured_calls: 1,
    });
    expect(snapshot.cleanup).toMatchObject({
      read_reports_count: 4,
      unenrolled_projects_count: 5,
    });
  });

  it('does not fall back to the system withdraw route on a refusal', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 409,
      json: async () => ({ error: 'act_not_available' }),
    });

    await expect(client.withdrawUpgrade()).rejects.toThrow('act_not_available');
    expect(globalThis.fetch).toHaveBeenCalledTimes(1);
  });

  it('reads a cleanup job and its kept items under the view names', async () => {
    respond({
      job_id: 'cln-1',
      state: 'open',
      due_since: 'today 03:00',
      summary: { plans_count: 1, epics_count: 0, logs_count: 0, freed_bytes: 10 },
      project_items: [
        {
          project_id: 'pm-mcp-clients',
          items: [{ id: 'fix', kind: 'plan', title: 'fix', outcome: 'merged', size_bytes: 10 }],
        },
      ],
      links: {},
    });

    const job = await client.getCleanupJob();
    expect(job.projects[0].display_name).toBe('pm-mcp-clients');
    expect(job.projects[0].items[0]).toMatchObject({
      id: 'fix',
      title: 'fix',
      freed_bytes: 10,
      detail: 'merged',
    });

    respond([
      { id: 'kept-1', kind: 'plan', title: 'kept', how: 'ignored', kept_at: '2 Oct', who: 'web' },
    ]);
    const kept = await client.getKeptCleanup();
    expect(kept.items[0]).toMatchObject({
      item_id: 'kept-1',
      why: 'ignored',
      title: 'kept',
    });
  });

  it('reads a ChatResource as the chat the views show', async () => {
    respond({
      id: 'chat-7',
      subject: { kind: 'plan', id: 'fix-relay' },
      role: { name: 'replan', model: 'sonnet' },
      scope: 'plan',
      state: 'chat.read-back',
      context: {
        knows: [{ key: 'chat.knows.description' }],
        as_of: '2026-10-14T10:00:00Z',
      },
      proposal: {
        turn_id: 'T-0003',
        reply_turn_id: 'T-0002',
        kind: 'revision',
        summary: 'a test per transport',
        applies: { key: 'chat.applies.after_task', args: { task_id: 'TASK-3' } },
        before: 'a test for the websocket transport',
        after: 'a test per transport, websocket and SSE',
        state: 'open',
      },
      turns: [
        {
          turn_id: 'T-0001',
          kind: 'message',
          author: 'operator',
          status: 'complete',
          format: 'plain',
          untrusted: false,
          text: 'Can the cursor test cover SSE?',
          steps: [],
          refs: [],
          at: '2026-10-14T10:00:00Z',
        },
        {
          turn_id: 'T-0002',
          kind: 'message',
          author: 'replan',
          status: 'complete',
          format: 'markdown',
          untrusted: true,
          model: 'sonnet',
          text: 'A test per transport',
          steps: [{ key: 'chat.step.read', args: { target: "the plan's tasks" } }],
          refs: [],
          at: '2026-10-14T10:00:05Z',
        },
        {
          turn_id: 'T-0003',
          kind: 'proposal',
          author: 'replan',
          status: 'complete',
          format: 'markdown',
          untrusted: false,
          model: 'sonnet',
          text: 'a test per transport',
          steps: [],
          refs: [],
          at: '2026-10-14T10:00:06Z',
        },
      ],
    });

    const chat = await client.getChat('fix-relay');

    // The proposal is the proposal panel's, never a line of the transcript.
    expect(chat).toEqual({
      chat_id: 'chat-7',
      subject_id: 'fix-relay',
      subject_kind: 'plan',
      role: 'replan',
      scope: 'plan',
      state: 'chat.read-back',
      turns: [
        {
          role: 'operator',
          text: 'Can the cursor test cover SSE?',
          at: '2026-10-14T10:00:00Z',
          untrusted: false,
        },
        {
          role: 'replan',
          text: 'A test per transport',
          at: '2026-10-14T10:00:05Z',
          untrusted: true,
        },
      ],
      proposal: {
        turn_id: 'T-0003',
        summary: 'a test per transport',
        before: 'a test for the websocket transport',
        after: 'a test per transport, websocket and SSE',
        applies: 'chat.applies.after_task',
      },
    });
  });

  it('carries no proposal once the runtime has answered it', async () => {
    respond({
      id: 'chat-8',
      subject: { kind: 'plan', id: 'fix-relay' },
      role: { name: 'replan', model: 'sonnet' },
      scope: 'plan',
      state: 'chat.turn',
      context: { knows: [], as_of: '2026-10-14T10:00:00Z' },
      proposal: {
        turn_id: 'T-0003',
        reply_turn_id: 'T-0002',
        kind: 'revision',
        summary: 'a test per transport',
        after: 'websocket and SSE',
        state: 'accepted',
      },
      turns: [],
    });

    const chat = await client.getChat('fix-relay');

    // Only an open proposal awaits an answer; showing an answered one would offer a refused act.
    expect(chat.proposal).toBeNull();
  });
});
