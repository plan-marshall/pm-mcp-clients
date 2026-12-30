import { describe, it, expect } from 'vitest';
import { formatString } from '../i18n';
import { source } from '../test/startFixtures';
import {
  failureMessage,
  forgeUrlKind,
  readForgeReference,
  remoteInfo,
  resetTime,
  settledSource,
} from './sourceLabels';

describe('reading an issue or pull-request reference', () => {
  it('recognises the forges this machine knows', () => {
    expect(readForgeReference('https://codeberg.org/forgejo/forgejo/issues/4711', 'issue')).toEqual(
      {
        forge: 'Codeberg',
        repository: 'forgejo/forgejo',
        number: '4711',
        url: 'https://codeberg.org/forgejo/forgejo/issues/4711',
      },
    );
    expect(
      readForgeReference('https://github.com/plan-marshall/pm-mcp-clients/pull/214', 'pull_request')
        ?.number,
    ).toBe('214');
    expect(readForgeReference('https://gitlab.com/group/project/issues/7', 'issue')?.forge).toBe(
      'GitLab',
    );
  });

  it('reads a bare number as the project repository', () => {
    expect(readForgeReference('212', 'issue', 'plan-marshall/pm-mcp-clients')).toEqual({
      forge: 'GitHub',
      repository: 'plan-marshall/pm-mcp-clients',
      number: '212',
      url: 'https://github.com/plan-marshall/pm-mcp-clients/issues/212',
    });
    expect(readForgeReference('#212', 'issue', 'plan-marshall/pm-mcp-clients')?.number).toBe('212');
  });

  it('reads a bare number on the forge of a non-GitHub remote', () => {
    expect(
      readForgeReference('123', 'issue', 'forgejo/forgejo', 'Codeberg', 'https://codeberg.org'),
    ).toEqual({
      forge: 'Codeberg',
      repository: 'forgejo/forgejo',
      number: '123',
      url: 'https://codeberg.org/forgejo/forgejo/issues/123',
    });
  });

  it('builds the address of a pull request for the number of a pull request (WR2-271)', () => {
    expect(readForgeReference('214', 'pull_request', 'plan-marshall/pm-mcp-clients')?.url).toBe(
      'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
    );
    expect(
      readForgeReference(
        '#5',
        'pull_request',
        'forgejo/forgejo',
        'Codeberg',
        'https://codeberg.org',
      )?.url,
    ).toBe('https://codeberg.org/forgejo/forgejo/pulls/5');
    expect(
      readForgeReference('7', 'pull_request', 'group/project', 'GitLab', 'https://gitlab.com')?.url,
    ).toBe('https://gitlab.com/group/project/-/merge_requests/7');
    // The addresses it builds are addresses it reads.
    expect(
      readForgeReference('https://codeberg.org/forgejo/forgejo/pulls/5', 'pull_request')?.number,
    ).toBe('5');
    expect(
      readForgeReference('https://gitlab.com/group/project/-/merge_requests/7', 'pull_request'),
    ).toMatchObject({ repository: 'group/project', number: '7' });
  });

  it.each([
    ['https://github.com/issues/tracker/issues/7', 'issue', 'GitHub', 'issues/tracker', '7'],
    ['https://github.com/pull/pulls/pull/8', 'pull_request', 'GitHub', 'pull/pulls', '8'],
    ['https://github.com/acme/issues/pull/9/files', 'pull_request', 'GitHub', 'acme/issues', '9'],
    ['https://codeberg.org/pulls/issues/issues/3', 'issue', 'Codeberg', 'pulls/issues', '3'],
    ['https://codeberg.org/issues/pulls/pulls/4', 'pull_request', 'Codeberg', 'issues/pulls', '4'],
    [
      'https://gitlab.com/issues/merge_requests/-/issues/5',
      'issue',
      'GitLab',
      'issues/merge_requests',
      '5',
    ],
    [
      'https://gitlab.com/merge_requests/issues/-/merge_requests/6',
      'pull_request',
      'GitLab',
      'merge_requests/issues',
      '6',
    ],
    [
      'https://gitlab.com/group/issues/project/-/issues/11',
      'issue',
      'GitLab',
      'group/issues/project',
      '11',
    ],
    [
      'https://gitlab.com/group/sub/project/issues/12',
      'issue',
      'GitLab',
      'group/sub/project',
      '12',
    ],
  ] as const)(
    'reads %s although an owner or a repository is named like a path marker',
    (url, kind, forge, repository, number) => {
      expect(readForgeReference(url, kind)).toEqual({ forge, repository, number, url });
    },
  );

  it.each([
    ['https://github.com/plan-marshall/pm-mcp-clients/issues/212', 'pull_request'],
    ['https://codeberg.org/forgejo/forgejo/issues/4711', 'pull_request'],
    ['https://gitlab.com/group/project/-/issues/7', 'pull_request'],
    ['https://github.com/plan-marshall/pm-mcp-clients/pull/214', 'issue'],
    ['https://codeberg.org/forgejo/forgejo/pulls/5', 'issue'],
    ['https://gitlab.com/group/project/-/merge_requests/7', 'issue'],
  ] as const)('takes %s not as a reference of the kind %s (WR2-271)', (url, kind) => {
    expect(readForgeReference(url, kind)).toBeNull();
    expect(forgeUrlKind(url)).not.toBe(kind);
    expect(forgeUrlKind(url)).not.toBeNull();
  });

  it.each([
    ['GitHub', 'https://github.com'],
    ['GitLab', 'https://gitlab.com'],
    ['Codeberg', 'https://codeberg.org'],
  ])('reads back as a pull request the address it builds for a number on %s', (forge, baseUrl) => {
    const built = readForgeReference('7', 'pull_request', 'group/project', forge, baseUrl);

    expect(built).not.toBeNull();
    expect(forgeUrlKind(built?.url ?? '')).toBe('pull_request');
    expect(readForgeReference(built?.url ?? '', 'pull_request')?.number).toBe('7');
    expect(readForgeReference(built?.url ?? '', 'issue')).toBeNull();
  });

  it('names no kind for a number, a word or a URL without a marker', () => {
    expect(forgeUrlKind('214')).toBeNull();
    expect(forgeUrlKind('not a reference')).toBeNull();
    expect(forgeUrlKind('https://example.com/a/b/issues/1')).toBeNull();
  });

  it('names no reference for an unknown forge or a plain word', () => {
    expect(readForgeReference('https://example.com/a/b/issues/1', 'issue')).toBeNull();
    expect(readForgeReference('not a reference', 'issue')).toBeNull();
    expect(readForgeReference('https://github.com/a/b', 'issue')).toBeNull();
  });

  it('reads the repository of a git remote in either transport', () => {
    expect(remoteInfo('https://github.com/plan-marshall/pm-mcp-clients.git')?.repository).toBe(
      'plan-marshall/pm-mcp-clients',
    );
    expect(remoteInfo('git@github.com:plan-marshall/pm-mcp-clients.git')?.repository).toBe(
      'plan-marshall/pm-mcp-clients',
    );
    expect(remoteInfo('ssh://git@codeberg.org/forgejo/forgejo.git')?.repository).toBe(
      'forgejo/forgejo',
    );
    expect(remoteInfo('')).toBeNull();
  });

  it.each([
    ['https://gitlab.com/group/sub/project.git'],
    ['git@gitlab.com:group/sub/project.git'],
    ['ssh://git@gitlab.com/group/sub/deeper/project.git'],
  ])('reads every group of the GitLab remote %s, as a reference of it is read', (remote) => {
    const info = remoteInfo(remote);

    expect(info?.forge).toBe('GitLab');
    expect(info?.baseUrl).toBe('https://gitlab.com');
    // The repository a bare number is built on is the one the built address reads back as.
    const built = readForgeReference('7', 'issue', info?.repository, info?.forge, info?.baseUrl);
    expect(info?.repository).toBe(
      remote.includes('deeper') ? 'group/sub/deeper/project' : 'group/sub/project',
    );
    expect(built?.url).toBe(`https://gitlab.com/${info?.repository}/issues/7`);
    expect(readForgeReference(built?.url ?? '', 'issue')?.repository).toBe(info?.repository);
  });

  it.each([
    ['ssh://git@codeberg.org/forgejo/forgejo.git', 'https://codeberg.org'],
    ['ssh://git@github.com:22/plan-marshall/pm-mcp-clients.git', 'https://github.com'],
    ['http://github.com/plan-marshall/pm-mcp-clients.git', 'http://github.com'],
  ])('names a web address as the base of the remote %s, never the transport', (remote, baseUrl) => {
    expect(remoteInfo(remote)?.baseUrl).toBe(baseUrl);
  });
});

describe('the text of a failed source', () => {
  it('names the reset time of a rate limit and the forge that may raise it', () => {
    const message = failureMessage({
      cause: 'rate_limited',
      detail: 'Codeberg',
      resets_at: 1792507200,
    });
    expect(message.key).toBe('start.cause.rate_limited');
    expect(message.args['credential']).toBe('present');
    expect(message.args['forge']).toBe('Codeberg');
    expect(String(message.args['time'])).toMatch(/\d{1,2}:\d{2}/);
  });

  it('asks for a credential only where the fetch ran without one', () => {
    const message = failureMessage({ cause: 'rate_limited', resets_at: 1792507200 });
    expect(message.args['credential']).toBe('none');
    expect(
      formatString(
        'rate limited until {time}{credential, select, none {; add a credential for {forge} for a higher limit} other {}}',
        message.args,
      ),
    ).toContain('add a credential');
  });

  it('carries the cause detail of a failed screening', () => {
    expect(failureMessage({ cause: 'screening_failed', detail: 'the screener timed out' })).toEqual(
      {
        key: 'start.cause.screening_failed',
        args: { cause: 'the screener timed out' },
      },
    );
  });

  it('shows no time where no reset is named', () => {
    expect(resetTime(null)).toBe('');
  });
});

describe('a source that owes nothing more (WR2-013)', () => {
  it.each(['flagged', 'unscreened'] as const)(
    'does not trust a %s source before the operator accepted it, whatever its verdict',
    (state) => {
      expect(settledSource(source({ state, verdict: state, trust: 'untrusted' }))).toBe(false);
      expect(
        settledSource(
          source({
            state,
            verdict: state,
            trust: 'untrusted',
            disposition: 'accept_untrusted',
            disposition_reason: 'read as data',
          }),
        ),
      ).toBe(true);
    },
  );

  it.each(['stored', 'copied', 'moved'] as const)('trusts a %s source', (state) => {
    expect(settledSource(source({ state }))).toBe(true);
  });

  it.each(['checking', 'fetching', 'screening', 'failed'] as const)(
    'waits for a %s source',
    (state) => {
      expect(settledSource(source({ state }))).toBe(false);
    },
  );
});
