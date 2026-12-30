import type { SourceKindOffer, StartSource, StartSourceFailure } from '../api/client';
import { formatTime, type Locale } from '../display/format';

/**
 * The parts of an issue or pull-request reference the client shows before the runtime fetches it.
 */
export interface ForgeReference {
  /** The forge's display name, e.g. `Codeberg`. */
  forge: string;
  /** The repository the reference names, e.g. `forgejo/forgejo`. */
  repository: string;
  /** The number the reference names. */
  number: string;
  /** The URL of the reference, which is what the runtime stores. */
  url: string;
}

/** What a reference names: the field it was typed into decides, never its number. */
export type ForgeReferenceKind = 'issue' | 'pull_request';

/**
 * The forges this machine knows, and how their references are read: the host, the display name, and
 * the path a pull request has below its repository.
 */
const FORGES: ReadonlyArray<{ host: RegExp; forge: string; pullRequestPath: string }> = [
  { host: /(^|\.)github\.com$/i, forge: 'GitHub', pullRequestPath: 'pull' },
  { host: /(^|\.)gitlab\.com$/i, forge: 'GitLab', pullRequestPath: '-/merge_requests' },
  { host: /(^|\.)codeberg\.org$/i, forge: 'Codeberg', pullRequestPath: 'pulls' },
];

/** The path an issue has below its repository, on every forge. */
const ISSUE_PATH = 'issues';

/**
 * The path segments that stand before a number, each with the kind of thing the number names. The
 * markers of a pull request are the last segments of the paths the forges build (`FORGES`), so a
 * path that is built for a number is always one that is read back.
 */
const NUMBER_MARKERS: ReadonlyMap<string, ForgeReferenceKind> = new Map<string, ForgeReferenceKind>(
  [
    [ISSUE_PATH, 'issue'],
    ...FORGES.map(({ pullRequestPath }): [string, ForgeReferenceKind] => [
      pullRequestPath.split('/').at(-1) ?? pullRequestPath,
      'pull_request',
    ]),
  ],
);

/** The forge of GitLab, whose repositories may lie in nested groups and whose paths may carry `/-/`. */
const GITLAB = 'GitLab';

/** What the path of a forge URL names. */
interface ForgePath {
  repository: string;
  number: string;
  /** The kind its marker names, or `null` for a path that carries the number without a marker. */
  kind: ForgeReferenceKind | null;
}

/**
 * @param parts the path's segments
 * @param forge the forge's display name
 * @returns the place of the marker: right after owner and repository, which may themselves be named
 *   like a marker; on GitLab the last marker a number follows, because groups may be nested
 */
function markerIndex(parts: string[], forge: string): number {
  const marks = (index: number): boolean =>
    NUMBER_MARKERS.has(parts[index] ?? '') && /^\d+$/.test(parts[index + 1] ?? '');
  if (forge !== GITLAB) {
    return marks(2) ? 2 : -1;
  }
  return parts.findLastIndex((_part, index) => index >= 2 && marks(index));
}

/**
 * @param pathname the path of a URL of a known forge
 * @param forge the forge's display name
 * @returns the repository, the number and the kind the path names, or `null` where it names none
 */
function readForgePath(pathname: string, forge: string): ForgePath | null {
  const parts = pathname.split('/').filter(Boolean);
  const marker = markerIndex(parts, forge);
  if (marker < 0) {
    // The short form without a marker: owner, repository, number.
    const number = /^\d+$/.exec(parts[2] ?? '');
    return number ? { repository: `${parts[0]}/${parts[1]}`, number: number[0], kind: null } : null;
  }
  const owners = parts.slice(0, parts[marker - 1] === '-' ? marker - 1 : marker);
  if (owners.length < 2) {
    return null;
  }
  return {
    repository: owners.join('/'),
    number: parts[marker + 1] ?? '',
    kind: NUMBER_MARKERS.get(parts[marker] ?? '') ?? null,
  };
}

/**
 * @param reference what the operator typed
 * @returns the URL of a forge this machine knows with what its path names, or `null`
 */
function readForgeUrl(reference: string): (ForgePath & { forge: string }) | null {
  let url: URL;
  try {
    url = new URL(reference);
  } catch {
    return null;
  }
  if (url.protocol !== 'https:' && url.protocol !== 'http:') {
    return null;
  }
  const known = FORGES.find((candidate) => candidate.host.test(url.hostname));
  const path = known ? readForgePath(url.pathname, known.forge) : null;
  return known && path ? { ...path, forge: known.forge } : null;
}

/**
 * The kind of thing a typed URL names, so a field can say that it holds the other kind.
 *
 * @param reference what the operator typed
 * @returns `issue` or `pull_request` for a URL of a known forge whose path says so, else `null`
 */
export function forgeUrlKind(reference: string): ForgeReferenceKind | null {
  return readForgeUrl(reference.trim())?.kind ?? null;
}

/**
 * @param kind what the number names
 * @param forge the forge's display name
 * @returns the path between the repository and the number
 */
function numberPath(kind: ForgeReferenceKind, forge: string): string {
  if (kind === 'issue') {
    return ISSUE_PATH;
  }
  return FORGES.find((candidate) => candidate.forge === forge)?.pullRequestPath ?? 'pull';
}

/**
 * Reads the forge and repository of an issue or pull-request URL.
 *
 * A URL that names the other kind is no reference of this kind: the issue field takes no pull
 * request and the pull-request field no issue, so neither is ever sent as the other
 * (`starting-work.adoc#issue`, `#pull-request`).
 *
 * @param reference a URL, or a bare number when `repository` is given
 * @param kind what the field takes: it decides the address built for a bare number, and a URL of
 *   the other kind is refused
 * @param repository the project's own repository, for a bare number
 * @param forge the forge's display name, for a bare number
 * @param baseUrl the forge's base URL, for a bare number
 * @returns the reference's parts, or `null` where it names none
 */
export function readForgeReference(
  reference: string,
  kind: ForgeReferenceKind,
  repository = '',
  forge = 'GitHub',
  baseUrl = 'https://github.com',
): ForgeReference | null {
  const trimmed = reference.trim();
  if (!trimmed) {
    return null;
  }
  const bare = /^#?(\d+)$/.exec(trimmed);
  if (bare?.[1]) {
    if (!repository) {
      return null;
    }
    return {
      forge,
      repository,
      number: bare[1],
      url: `${baseUrl}/${repository}/${numberPath(kind, forge)}/${bare[1]}`,
    };
  }
  const named = readForgeUrl(trimmed);
  if (!named || (named.kind !== null && named.kind !== kind)) {
    return null;
  }
  return { forge: named.forge, repository: named.repository, number: named.number, url: trimmed };
}

/** The forge and repository a git remote names. */
export interface RemoteInfo {
  forge: string;
  repository: string;
  baseUrl: string;
}

/**
 * @param path the path of a remote, without its host
 * @param forge the forge's display name
 * @returns the repository the path names: owner and repository, and on GitLab every group above
 *   the project, as `readForgePath` reads them; `null` where the path names no repository
 */
function remoteRepository(path: string, forge: string): string | null {
  const parts = path.split('/').filter(Boolean);
  if (parts.length < 2) {
    return null;
  }
  const repository = (forge === GITLAB ? parts : parts.slice(0, 2)).join('/');
  return repository.endsWith('.git') ? repository.slice(0, -4) : repository;
}

/**
 * @param remote the remote, trimmed
 * @returns the host, the path and the web address of the host: the remote's own scheme and port
 *   only where it is a web address itself, because `ssh:` and its port open no page
 */
function remoteParts(remote: string): { hostname: string; path: string; baseUrl: string } | null {
  const scp = /^[^@\s/]+@([^:\s/]+):([^\s]+)$/.exec(remote);
  if (scp?.[1] && scp[2]) {
    return { hostname: scp[1], path: scp[2], baseUrl: `https://${scp[1]}` };
  }
  let url: URL;
  try {
    url = new URL(remote);
  } catch {
    return null;
  }
  const web = url.protocol === 'https:' || url.protocol === 'http:';
  return {
    hostname: url.hostname,
    path: url.pathname,
    baseUrl: web ? `${url.protocol}//${url.host}` : `https://${url.hostname}`,
  };
}

/**
 * Reads the forge of a remote URL.
 *
 * @param remote the remote URL
 * @returns the forge and repository, or `null` where the remote names none
 */
export function remoteInfo(remote: string): RemoteInfo | null {
  const parts = remoteParts(remote.trim());
  if (!parts) {
    return null;
  }
  const known = FORGES.find((candidate) => candidate.host.test(parts.hostname));
  const repository = known ? remoteRepository(parts.path, known.forge) : null;
  return known && repository ? { forge: known.forge, repository, baseUrl: parts.baseUrl } : null;
}

/**
 * The message key and arguments a failed source shows.
 *
 * @param failure the failure
 * @returns the catalogue key and its arguments
 */
export function failureMessage(
  failure: StartSourceFailure,
  locale: Locale = 'en',
): {
  key: string;
  args: Record<string, string | number>;
} {
  if (failure.cause === 'rate_limited') {
    return {
      key: 'start.cause.rate_limited',
      args: {
        time: resetTime(failure.resets_at, locale),
        credential: failure.detail ? 'present' : 'none',
        forge: failure.detail ?? '',
      },
    };
  }
  if (failure.cause === 'no_credential') {
    return {
      key: 'start.cause.no_credential',
      args: { forge: failure.detail ?? '' },
    };
  }
  if (failure.cause === 'screening_failed') {
    return {
      key: 'start.cause.screening_failed',
      args: { cause: failure.detail ?? '' },
    };
  }
  if (failure.cause === 'too_large') {
    return {
      key: 'start.cause.too_large',
      args: { size: failure.detail ?? '' },
    };
  }
  return { key: `start.cause.${failure.cause}`, args: {} };
}

/**
 * @param resetsAt the epoch second a rate limit resets, if any
 * @param locale the interface locale
 * @returns the moment it resets, in the one time format, or an empty string where none is named
 */
export function resetTime(resetsAt?: number | null, locale: Locale = 'en'): string {
  if (!resetsAt) {
    return '';
  }
  const moment = new Date(resetsAt * 1000);
  if (Number.isNaN(moment.getTime())) {
    // An out-of-range epoch second is not an instant: nothing is shown rather than a thrown error.
    return '';
  }
  return formatTime(moment.toISOString(), 'short', locale);
}

/**
 * @param source the source
 * @returns whether the operator accepted the source as untrusted, with the reason the runtime
 *   recorded: the one thing that settles a flagged or an unscreened source
 */
export function acceptedSource(source: StartSource): boolean {
  return source.disposition === 'accept_untrusted';
}

/**
 * A flagged or an unscreened source owes the operator's acceptance, whatever verdict the runtime
 * serves with it (`starting-work.adoc#sources`, _Continue_).
 *
 * @param source the source
 * @returns whether the source owes no further state before Continue may be offered
 */
export function settledSource(source: StartSource): boolean {
  if (source.state === 'flagged' || source.state === 'unscreened') {
    return acceptedSource(source);
  }
  return source.state === 'stored' || source.state === 'copied' || source.state === 'moved';
}

/**
 * The reason an offer is refused, translated from the catalogue.
 *
 * @param offer the offer
 * @param translate the catalogue's translation function
 * @returns the translated reason, or the empty string for an available offer
 */
export function offerReason(
  offer: SourceKindOffer,
  translate: (key: string, params?: Record<string, string | number>) => string,
): string {
  if (!offer.reason_key) {
    return '';
  }
  return translate(offer.reason_key, offer.reason_args ?? {});
}
