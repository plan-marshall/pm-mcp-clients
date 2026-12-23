import type { EpicResource, IdentityMarkRecord } from './api/client';
import { epicMarkOf, projectMarkOf, type EpicIdentity } from './display/identityMark';
import type { Mark } from './components/ProjectMark.svelte';

/**
 * The tab icon of the web app (VD-P-08): the brand mark, and the same mark carrying a small
 * attention dot while items wait for the operator. On the route of a project or an epic the tab
 * shows that project's or epic's identity mark instead (components-identity.adoc, The Two Marks),
 * with the same dot.
 *
 * The two delivered vectors live in `static/`: `brand-mark.svg` is the colour rendering of the mark
 * in the mascot palette — the gold star, the fur disc and the dark outline — written as literal
 * fills and strokes, because a standalone SVG has no page tokens to read them from; and
 * `brand-mark-attention.svg` is the same rendering with the dot in the attention colour. Which one
 * the tab shows follows the attention count alone, so the icon never claims work that no counter
 * reports.
 */

/** The tab icon while nothing waits. */
export const FAVICON_CALM_HREF = '/brand-mark.svg';

/** The tab icon while at least one item waits for the operator. */
export const FAVICON_ATTENTION_HREF = '/brand-mark-attention.svg';

/**
 * The icon a tab shows for an attention count.
 *
 * @param attentionCount the number of items waiting for the operator
 * @returns the href of the icon that matches the count
 */
export function faviconHref(attentionCount: number): string {
  return attentionCount > 0 ? FAVICON_ATTENTION_HREF : FAVICON_CALM_HREF;
}

/** The project or the epic whose route the tab stands on. */
export type FaviconSubject = { kind: 'project'; mark: Mark } | ({ kind: 'epic' } & EpicIdentity);

/** What the tab reads to know whose route it stands on; the shell's store holds all of it. */
export interface FaviconFacts {
  /** The current route. */
  route: string;
  /** The epic the route shows. */
  epicId?: string | null;
  /** The loaded epic resource, which carries the epic's mark and its project's. */
  epic?: Pick<EpicResource, 'epic_id' | 'mark' | 'project_mark'> | null;
  /** The project the route shows, or the project Running work is narrowed to. */
  projectId?: string | null;
  /** The mark a view read for a project, with the project it belongs to. */
  projectMark?: { projectId: string; mark?: IdentityMarkRecord | null } | null;
}

/** The routes of an epic: its view and its decomposition. */
const EPIC_ROUTES: readonly string[] = ['epic', 'decomposition'];

/** The routes of a project: its page, and Running work narrowed to it. */
const PROJECT_ROUTES: readonly string[] = ['project', 'overview'];

/**
 * Names the project or the epic whose mark the tab shows. Each record is asked only for the object
 * it belongs to, and a record without a mark this client knows answers none: the tab then keeps
 * the brand mark.
 *
 * @param facts the route and what the app loaded for it
 * @returns the subject of the route, or `null` on any other route and for a subject without a mark
 */
export function faviconSubjectOf(facts: FaviconFacts): FaviconSubject | null {
  if (EPIC_ROUTES.includes(facts.route)) {
    const epic = facts.epic && facts.epic.epic_id === facts.epicId ? facts.epic : null;
    const identity = epic ? epicMarkOf(epic.mark, epic.project_mark) : null;
    return identity ? { kind: 'epic', ...identity } : null;
  }
  if (PROJECT_ROUTES.includes(facts.route) && facts.projectId) {
    const held = facts.projectMark?.projectId === facts.projectId ? facts.projectMark.mark : null;
    const mark = projectMarkOf(held);
    return mark ? { kind: 'project', mark } : null;
  }
  return null;
}

/**
 * The attention colour of `brand-mark-attention.svg`, with its ring: a standalone drawing has no
 * page tokens to read them from, so the two literals are the same as in that file.
 */
const ATTENTION_DOT =
  '<circle cx="12.6" cy="3.4" r="2.6" fill="#B86E00" stroke="#FFFFFF" stroke-width="1"/>';

/** A colour a token resolves to: a literal hex value, the only form the drawing takes. */
const HEX_COLOUR = /^#[0-9a-fA-F]{3,8}$/;

/** The two letters a drawing prints; anything else is no mark's letters. */
const LETTERS = /^[A-Z][A-Z0-9]$/;

/** The object URL of the drawing the tab currently shows, kept so it is released when replaced. */
let drawnUrl: string | null = null;

/** The drawing behind {@link drawnUrl}, so an unchanged mark is not drawn again. */
let drawnSvg: string | null = null;

/**
 * Reads the value of a colour token as the page's theme resolves it.
 *
 * @param doc the document whose theme applies
 * @param token the custom property, e.g. `--color-id-indigo`
 * @returns the hex value, or `null` when the token resolves to none
 */
function tokenColour(doc: Document, token: string): string | null {
  const view = doc.defaultView;
  const value = view
    ? view.getComputedStyle(doc.documentElement).getPropertyValue(token).trim()
    : '';
  return HEX_COLOUR.test(value) ? value : null;
}

/**
 * Draws the 16 px tab drawing of a mark (components-identity.adoc, Sizes: both letters bold): one
 * tile for a project, and for an epic its tile in front of a tile in the project's colour.
 *
 * The letters and the colours are checked before they are written: the drawing is markup, and
 * only two letters of the mark's grammar and literal hex colours ever enter it.
 *
 * @param subject the project or the epic of the route
 * @param doc the document whose theme gives the token values
 * @param attention whether the drawing carries the attention dot
 * @returns the SVG text, or `null` when a letter or a colour cannot be drawn
 */
export function identityFaviconSvg(
  subject: FaviconSubject,
  doc: Document,
  attention: boolean,
): string | null {
  const mark = subject.mark;
  if (!LETTERS.test(mark.letters)) return null;
  const toned = subject.kind === 'epic' && subject.mark.tone !== undefined;
  const fill = tokenColour(
    doc,
    toned
      ? `--color-id-${subject.project.hue}-tone-${subject.mark.tone}`
      : `--color-id-${mark.hue}`,
  );
  const ink = tokenColour(doc, toned ? `--color-on-id-tone-${subject.mark.tone}` : '--color-on-id');
  if (!fill || !ink) return null;
  const font = `font-family="Inter, -apple-system, 'Segoe UI', sans-serif" font-weight="700"`;
  let tiles: string;
  if (subject.kind === 'epic') {
    const back = tokenColour(doc, `--color-id-${subject.project.hue}`);
    if (!back) return null;
    tiles =
      `<rect x="3" y="0" width="13" height="13" rx="2.9" fill="${back}"/>` +
      `<rect x="0" y="3" width="13" height="13" rx="2.9" fill="${fill}" stroke="#FFFFFF" stroke-width="0.8"/>` +
      `<text x="6.5" y="11.6" text-anchor="middle" ${font} font-size="5.6" fill="${ink}">${mark.letters}</text>`;
  } else {
    tiles =
      `<rect width="16" height="16" rx="3.6" fill="${fill}"/>` +
      `<text x="8" y="10.6" text-anchor="middle" ${font} font-size="6.4" fill="${ink}">${mark.letters}</text>`;
  }
  return (
    '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16" width="16" height="16">' +
    tiles +
    (attention ? ATTENTION_DOT : '') +
    '</svg>'
  );
}

/**
 * Gives the drawing an address the tab can load. The content security policy admits an image from
 * the app's own origin and from a `blob:` URL only, so the drawing is a blob and never a `data:`
 * URL.
 *
 * @param svg the drawing
 * @returns its object URL, or `null` where the browser offers none
 */
function drawingUrl(svg: string): string | null {
  if (svg === drawnSvg && drawnUrl) return drawnUrl;
  if (typeof URL === 'undefined' || typeof URL.createObjectURL !== 'function') return null;
  releaseDrawing();
  drawnUrl = URL.createObjectURL(new Blob([svg], { type: 'image/svg+xml' }));
  drawnSvg = svg;
  return drawnUrl;
}

/** Releases the drawing the tab no longer shows. */
function releaseDrawing(): void {
  if (drawnUrl && typeof URL.revokeObjectURL === 'function') {
    URL.revokeObjectURL(drawnUrl);
  }
  drawnUrl = null;
  drawnSvg = null;
}

/**
 * Points the document's icon link at the icon that matches the route and the attention count: the
 * identity mark of the project or the epic the route shows, and the brand mark everywhere else and
 * for a subject without a mark.
 *
 * A document without an icon link keeps whatever icon its markup gave it; the tab is not the only
 * carrier of the count, so a missing link is no error.
 *
 * @param attentionCount the number of items waiting for the operator
 * @param subject the project or the epic of the route, or nothing for any other route
 * @param doc the document whose icon link is updated
 * @returns the href the tab now shows
 */
export function applyFavicon(
  attentionCount: number,
  subject?: FaviconSubject | null,
  doc?: Document,
): string {
  const target = doc ?? (typeof document === 'undefined' ? undefined : document);
  const svg = subject && target ? identityFaviconSvg(subject, target, attentionCount > 0) : null;
  const drawn = svg ? drawingUrl(svg) : null;
  const href = drawn ?? faviconHref(attentionCount);
  if (!drawn) {
    releaseDrawing();
  }
  const link = target?.querySelector('link[rel="icon"]');
  if (link && link.getAttribute('href') !== href) {
    link.setAttribute('href', href);
  }
  return href;
}
