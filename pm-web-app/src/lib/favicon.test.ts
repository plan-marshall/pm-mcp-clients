import { afterEach, describe, it, expect, beforeEach, vi } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import {
  FAVICON_ATTENTION_HREF,
  FAVICON_CALM_HREF,
  applyFavicon,
  faviconHref,
  faviconSubjectOf,
  identityFaviconSvg,
  type FaviconSubject,
} from './favicon';
import { ROUTE_TITLES } from './routes';
import { formatString } from './i18n';
import { loadMessages } from '../test/catalogue-fixture';

const STATIC_DIR = path.resolve(__dirname, '../../static');

/**
 * @param href the icon href to plant in the head
 */
function plantIcon(href: string): void {
  document.head.innerHTML = `<link rel="icon" type="image/svg+xml" href="${href}" />`;
}

/**
 * @returns the href the document's icon link carries
 */
function currentIcon(): string | null {
  return document.querySelector('link[rel="icon"]')?.getAttribute('href') ?? null;
}

/**
 * Reads a custom property's light-theme value from the token catalogue, so a baked tab copy
 * cannot drift from the token it stands for.
 *
 * @param token the custom property, e.g. `--color-brand`
 * @returns the six-digit hex value the light theme declares
 */
function lightTokenValue(token: string): string {
  const css = fs.readFileSync(path.resolve(__dirname, '../styles/tokens.css'), 'utf-8');
  const declaration = css.split('\n').find((line) => line.trim().startsWith(`${token}:`));
  expect(declaration, `${token} is declared in tokens.css`).toBeDefined();
  return (declaration ?? '').split(':')[1]?.replace(';', '').trim() ?? '';
}

/**
 * @param href the icon href exported by `favicon.ts`
 * @returns the asset's text
 */
function assetText(href: string): string {
  return fs.readFileSync(path.join(STATIC_DIR, href.replace(/^\//, '')), 'utf-8');
}

/**
 * @param href the icon href exported by `favicon.ts`
 * @returns the parsed asset
 */
function assetDoc(href: string): Document {
  return new DOMParser().parseFromString(assetText(href), 'image/svg+xml');
}

describe('the tab icon', () => {
  beforeEach(() => {
    plantIcon(FAVICON_CALM_HREF);
  });

  it('shows the plain mark while nothing waits', () => {
    expect(faviconHref(0)).toBe(FAVICON_CALM_HREF);
    expect(applyFavicon(0)).toBe(FAVICON_CALM_HREF);
    expect(currentIcon()).toBe(FAVICON_CALM_HREF);
  });

  it('carries the attention dot while items wait', () => {
    expect(faviconHref(3)).toBe(FAVICON_ATTENTION_HREF);
    expect(applyFavicon(3)).toBe(FAVICON_ATTENTION_HREF);
    expect(currentIcon()).toBe(FAVICON_ATTENTION_HREF);
  });

  it('drops the dot again when the last item leaves', () => {
    applyFavicon(2);
    expect(currentIcon()).toBe(FAVICON_ATTENTION_HREF);

    expect(applyFavicon(0)).toBe(FAVICON_CALM_HREF);
    expect(currentIcon()).toBe(FAVICON_CALM_HREF);
  });

  it('leaves a document without an icon link alone', () => {
    document.head.innerHTML = '';

    expect(applyFavicon(1)).toBe(FAVICON_ATTENTION_HREF);
    expect(currentIcon()).toBeNull();
  });
});

describe('the tab icon on the route of a project or an epic', () => {
  const PROJECT: FaviconSubject = { kind: 'project', mark: { hue: 'indigo', letters: 'CL' } };
  const EPIC: FaviconSubject = {
    kind: 'epic',
    mark: { hue: 'indigo', letters: 'RH', tone: 1 },
    project: { hue: 'indigo', letters: 'CL' },
  };
  /** The drawings handed to the browser, by the object URL each was given. */
  let drawings: Map<string, Blob>;
  let released: string[];

  beforeEach(() => {
    plantIcon(FAVICON_CALM_HREF);
    drawings = new Map();
    released = [];
    const root = document.documentElement.style;
    root.setProperty('--color-id-indigo', lightTokenValue('--color-id-indigo'));
    root.setProperty('--color-id-indigo-tone-1', lightTokenValue('--color-id-indigo-tone-1'));
    root.setProperty('--color-id-rust', lightTokenValue('--color-id-rust'));
    root.setProperty('--color-on-id', '#ffffff');
    root.setProperty('--color-on-id-tone-1', '#ffffff');
    vi.stubGlobal(
      'URL',
      Object.assign(URL, {
        createObjectURL: (blob: Blob) => {
          const url = `blob:test/${drawings.size + 1}`;
          drawings.set(url, blob);
          return url;
        },
        revokeObjectURL: (url: string) => {
          released.push(url);
        },
      }),
    );
  });

  afterEach(() => {
    applyFavicon(0);
    document.documentElement.removeAttribute('style');
    vi.unstubAllGlobals();
  });

  it('draws the project mark: its colour and its two letters', () => {
    const svg = identityFaviconSvg(PROJECT, document, false) ?? '';
    const drawing = new DOMParser().parseFromString(svg, 'image/svg+xml');

    expect(drawing.querySelector('parsererror')).toBeNull();
    expect(drawing.querySelector('rect')?.getAttribute('fill')).toBe('#3f53a3');
    expect(drawing.querySelector('text')?.textContent).toBe('CL');
    expect(drawing.querySelector('text')?.getAttribute('font-weight')).toBe('700');
    expect(drawing.querySelectorAll('rect')).toHaveLength(1);
    expect(drawing.querySelector('circle')).toBeNull();
  });

  it('draws the epic mark as its tile in front of a tile in the project colour', () => {
    const svg = identityFaviconSvg(EPIC, document, false) ?? '';
    const tiles = [
      ...new DOMParser().parseFromString(svg, 'image/svg+xml').querySelectorAll('rect'),
    ];

    expect(tiles.map((tile) => tile.getAttribute('fill'))).toEqual(['#3f53a3', '#293986']);
    expect(svg).toContain('>RH</text>');
  });

  it('adds the attention dot while items wait', () => {
    const svg = identityFaviconSvg(PROJECT, document, true) ?? '';

    expect(
      new DOMParser().parseFromString(svg, 'image/svg+xml').querySelectorAll('circle'),
    ).toHaveLength(1);
    expect(svg).toContain(lightTokenValue('--color-attention').toUpperCase());
  });

  it('points the tab at the drawing through a blob URL, never a data URL', async () => {
    const href = applyFavicon(0, PROJECT);

    expect(href).toMatch(/^blob:/);
    expect(currentIcon()).toBe(href);
    expect(drawings.get(href)?.type).toBe('image/svg+xml');
    const text = await new Promise<string>((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(String(reader.result));
      reader.onerror = () => reject(reader.error ?? new Error('unreadable drawing'));
      reader.readAsText(drawings.get(href) as Blob);
    });
    expect(text).toContain('>CL</text>');
  });

  it('goes back to the brand mark on another route and releases the drawing', () => {
    const drawn = applyFavicon(0, PROJECT);

    expect(applyFavicon(2, null)).toBe(FAVICON_ATTENTION_HREF);
    expect(currentIcon()).toBe(FAVICON_ATTENTION_HREF);
    expect(released).toEqual([drawn]);
  });

  it('draws an unchanged mark once, and a changed one anew', () => {
    const first = applyFavicon(0, PROJECT);

    expect(applyFavicon(0, PROJECT)).toBe(first);
    const second = applyFavicon(0, EPIC);
    expect(second).not.toBe(first);
    expect(released).toEqual([first]);
  });

  it.each([
    ['letters outside the grammar', { kind: 'project', mark: { hue: 'indigo', letters: '<b' } }],
    ['a hue no token names', { kind: 'project', mark: { hue: 'teal', letters: 'CL' } }],
    [
      'an epic whose project hue no token names',
      {
        kind: 'epic',
        mark: { hue: 'rust', letters: 'RH' },
        project: { hue: 'teal', letters: 'CL' },
      },
    ],
  ])('keeps the brand mark for %s', (_name, subject) => {
    expect(identityFaviconSvg(subject as FaviconSubject, document, false)).toBeNull();
    expect(applyFavicon(0, subject as FaviconSubject)).toBe(FAVICON_CALM_HREF);
    expect(currentIcon()).toBe(FAVICON_CALM_HREF);
  });
});

describe('whose mark the tab shows', () => {
  const CL = { letters: 'CL', colour: 'indigo' };
  const EPIC = {
    epic_id: 'relay-hardening',
    mark: { letters: 'RH', colour: 'tone:1' },
    project_mark: CL,
  };

  it.each(['epic', 'decomposition'])('names the epic on the %s route', (route) => {
    expect(faviconSubjectOf({ route, epicId: 'relay-hardening', epic: EPIC })).toEqual({
      kind: 'epic',
      mark: { hue: 'indigo', letters: 'RH', tone: 1 },
      project: { hue: 'indigo', letters: 'CL' },
    });
  });

  it.each(['project', 'overview'])('names the project on the %s route', (route) => {
    expect(
      faviconSubjectOf({
        route,
        projectId: 'pm-mcp-clients',
        projectMark: { projectId: 'pm-mcp-clients', mark: CL },
      }),
    ).toEqual({ kind: 'project', mark: { hue: 'indigo', letters: 'CL' } });
  });

  it.each([
    [
      'another route',
      {
        route: 'plan',
        projectId: 'pm-mcp-clients',
        projectMark: { projectId: 'pm-mcp-clients', mark: CL },
      },
    ],
    [
      'Running work with no project chosen',
      { route: 'overview', projectMark: { projectId: 'pm-mcp-clients', mark: CL } },
    ],
    [
      'a mark read for another project',
      {
        route: 'project',
        projectId: 'pm-mcp-core',
        projectMark: { projectId: 'pm-mcp-clients', mark: CL },
      },
    ],
    [
      'a project without a mark',
      {
        route: 'project',
        projectId: 'pm-mcp-clients',
        projectMark: { projectId: 'pm-mcp-clients' },
      },
    ],
    ['the resource of another epic', { route: 'epic', epicId: 'other', epic: EPIC }],
    [
      'an epic whose project carries no mark',
      { route: 'epic', epicId: 'relay-hardening', epic: { ...EPIC, project_mark: null } },
    ],
  ])('names nobody for %s', (_name, facts) => {
    expect(faviconSubjectOf(facts)).toBeNull();
  });
});

describe('the attention count the shell shows three times', () => {
  const catalogue = loadMessages('en');

  /**
   * @param total the list's total
   * @returns what the three consumers show: the icon, the title, the rail's entry
   */
  function shownFor(total: number): { icon: string; title: string; rail: string } {
    const title = ROUTE_TITLES.inbox({ attentionTotal: total });
    return {
      icon: faviconHref(total),
      title: formatString(catalogue[title.key] ?? '', title.args),
      rail: formatString(catalogue['overview.needs.count'] ?? '', { count: total }),
    };
  }

  it('keeps the tab icon, the tab title and the rail count on the same total', () => {
    const calm = shownFor(0);
    expect(calm.icon).toBe(FAVICON_CALM_HREF);
    expect(calm.title).toBe('What waits');

    const waiting = shownFor(4);
    expect(waiting.icon).toBe(FAVICON_ATTENTION_HREF);
    expect(waiting.title).toBe('4 items wait');
    expect(waiting.rail).toBe('! 4');
  });

  it('names one item in the singular in the title and the rail', () => {
    const one = shownFor(1);

    expect(one.title).toBe('1 item waits');
    expect(one.rail).toBe('! 1');
  });
});

describe('the two tab assets', () => {
  it('delivers the plain mark and the mark with the attention dot as parsable vectors', () => {
    for (const href of [FAVICON_CALM_HREF, FAVICON_ATTENTION_HREF]) {
      const doc = assetDoc(href);

      expect(doc.querySelector('parsererror')).toBeNull();
      expect(doc.documentElement.getAttribute('viewBox')).toBe('0 0 24 24');
    }
  });

  it('adds the attention dot only to the attention variant, inside the view box', () => {
    // The token catalogue is formatted, so its hex spelling is the formatter's, not the asset's.
    const attention = lightTokenValue('--color-attention').toUpperCase();
    const dotOf = (href: string) =>
      Array.from(assetDoc(href).querySelectorAll('circle')).find(
        (circle) => (circle.getAttribute('fill') ?? '').toUpperCase() === attention,
      ) ?? null;

    expect(dotOf(FAVICON_CALM_HREF)).toBeNull();

    const dot = dotOf(FAVICON_ATTENTION_HREF);
    expect(dot).not.toBeNull();

    const cx = Number(dot?.getAttribute('cx'));
    const cy = Number(dot?.getAttribute('cy'));
    const radius = Number(dot?.getAttribute('r'));
    expect(radius).toBeGreaterThan(0);
    expect(cx - radius).toBeGreaterThanOrEqual(0);
    expect(cx + radius).toBeLessThanOrEqual(24);
    expect(cy - radius).toBeGreaterThanOrEqual(0);
    expect(cy + radius).toBeLessThanOrEqual(24);
  });

  it('bakes only the mascot palette, and the attention copy adds only the attention dot and its ring', () => {
    const palette = ['--color-mascot-fur', '--color-mascot-gold', '--color-mascot-outline'].map(
      (token) => lightTokenValue(token).toUpperCase(),
    );
    const attention = lightTokenValue('--color-attention').toUpperCase();

    expect(new Set(paintedColours(FAVICON_CALM_HREF))).toEqual(new Set(palette));
    // The dot's separating ring is the one non-token colour, and only the attention copy carries it.
    expect(new Set(paintedColours(FAVICON_ATTENTION_HREF))).toEqual(
      new Set([...palette, attention, '#FFFFFF']),
    );
  });

  it.each([
    ['calm', FAVICON_CALM_HREF],
    ['attention', FAVICON_ATTENTION_HREF],
  ])(
    'draws every shape of the %s copy, its stroke included, inside 1..23 on both axes',
    (_, href) => {
      const shapes = Array.from(
        assetDoc(href).querySelectorAll('path, circle, rect, ellipse, line, polygon, polyline'),
      );

      expect(shapes.length).toBeGreaterThan(0);
      for (const shape of shapes) {
        const box = paintedBox(shape);

        expect(box.minX, shape.outerHTML).toBeGreaterThanOrEqual(1);
        expect(box.minY, shape.outerHTML).toBeGreaterThanOrEqual(1);
        expect(box.maxX, shape.outerHTML).toBeLessThanOrEqual(23);
        expect(box.maxY, shape.outerHTML).toBeLessThanOrEqual(23);
      }
    },
  );
});

/**
 * @param href the icon href exported by `favicon.ts`
 * @returns the colours the drawn elements actually paint with, upper-cased
 */
function paintedColours(href: string): string[] {
  const painted = Array.from(assetDoc(href).querySelectorAll('[fill], [stroke]')).flatMap(
    (element) => [element.getAttribute('fill'), element.getAttribute('stroke')],
  );
  return painted
    .filter((value): value is string => Boolean(value) && value !== 'none')
    .map((value) => value.toUpperCase());
}

/**
 * @param element a drawn element
 * @param attribute the presentation attribute
 * @returns the attribute of the element or of its nearest ancestor that sets it
 */
function inherited(element: Element, attribute: string): string | null {
  for (let node: Element | null = element; node; node = node.parentElement) {
    const value = node.getAttribute(attribute);
    if (value !== null) return value;
  }
  return null;
}

/**
 * The box a shape paints, its stroke included: half the stroke width beyond the geometry, which
 * is exact for the round joins and caps the tab copies use.
 *
 * @param shape a circle, or a path of absolute move and line points
 * @returns the painted box in view-box units
 */
function paintedBox(shape: Element): { minX: number; minY: number; maxX: number; maxY: number } {
  const stroke = inherited(shape, 'stroke');
  const half =
    stroke && stroke !== 'none' ? Number(inherited(shape, 'stroke-width') ?? '1') / 2 : 0;

  if (shape.tagName === 'circle') {
    const cx = Number(shape.getAttribute('cx'));
    const cy = Number(shape.getAttribute('cy'));
    const reach = Number(shape.getAttribute('r')) + half;
    return { minX: cx - reach, minY: cy - reach, maxX: cx + reach, maxY: cy + reach };
  }
  if (shape.tagName === 'path') {
    const d = shape.getAttribute('d') ?? '';
    // Only absolute move and line points are read; any other command fails here instead of
    // being measured wrong.
    expect(d, 'the path is a polygon of absolute points').toMatch(/^M[\d.\s]+Z$/);
    const numbers = d.replace(/[MZ]/g, ' ').trim().split(/\s+/).map(Number);
    const xs = numbers.filter((_, index) => index % 2 === 0);
    const ys = numbers.filter((_, index) => index % 2 === 1);
    return {
      minX: Math.min(...xs) - half,
      minY: Math.min(...ys) - half,
      maxX: Math.max(...xs) + half,
      maxY: Math.max(...ys) + half,
    };
  }
  throw new Error(`a tab copy draws a <${shape.tagName}> the bounds check does not measure`);
}
