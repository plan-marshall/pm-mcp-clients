import { describe, it, expect } from 'vitest';
import { formatString } from '../i18n';
import { source } from '../test/startFixtures';
import {
  failureMessage,
  readForgeReference,
  repositoryFromRemote,
  repositoryOf,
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

  it('names no reference for an unknown forge or a plain word', () => {
    expect(readForgeReference('https://example.com/a/b/issues/1', 'issue')).toBeNull();
    expect(readForgeReference('not a reference', 'issue')).toBeNull();
    expect(readForgeReference('https://github.com/a/b', 'issue')).toBeNull();
  });

  it('names the repository of a reference', () => {
    expect(repositoryOf('https://codeberg.org/forgejo/forgejo/issues/4711')).toBe(
      'forgejo/forgejo',
    );
    expect(repositoryOf('nonsense')).toBe('');
  });

  it('reads the repository of a git remote in either transport', () => {
    expect(repositoryFromRemote('https://github.com/plan-marshall/pm-mcp-clients.git')).toBe(
      'plan-marshall/pm-mcp-clients',
    );
    expect(repositoryFromRemote('git@github.com:plan-marshall/pm-mcp-clients.git')).toBe(
      'plan-marshall/pm-mcp-clients',
    );
    expect(repositoryFromRemote('ssh://git@codeberg.org/forgejo/forgejo.git')).toBe(
      'forgejo/forgejo',
    );
    expect(repositoryFromRemote('')).toBe('');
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
