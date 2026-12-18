import { describe, it, expect } from 'vitest';
import { existsSync, readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import {
  PHASE_ICON_IDS,
  PHASE_TOKENS,
  UNIT_ICON_IDS,
  WORKFLOW_ICON_IDS,
  isWorkflowIconId,
  phaseIconId,
  unitIconId,
  workflowIconUrl,
} from './workflowIcons';

// The suite runs from `pm-web-app` under npm and the repository root under a direct call.
const projectRoot = existsSync(join(process.cwd(), 'src/lib/icons/workflows'))
  ? process.cwd()
  : join(process.cwd(), 'pm-web-app');
const iconDirectory = join(projectRoot, 'src/lib/icons/workflows');

/** @param id an icon id @returns its delivered file name */
function assetName(id: string): string {
  return `${id.replaceAll('.', '-')}.svg`;
}

describe('workflow icon registry', () => {
  it('delivers one unique asset for every id and none beside the registry', () => {
    expect(new Set(WORKFLOW_ICON_IDS).size).toBe(WORKFLOW_ICON_IDS.length);

    const files = readdirSync(iconDirectory).sort();
    const expected = WORKFLOW_ICON_IDS.map(assetName).sort();
    expect(files).toEqual(expected);

    const urls = WORKFLOW_ICON_IDS.map((id) => workflowIconUrl(id));
    expect(new Set(urls).size).toBe(WORKFLOW_ICON_IDS.length);

    for (const id of WORKFLOW_ICON_IDS) {
      expect(existsSync(join(iconDirectory, assetName(id)))).toBe(true);
    }
  });

  it('maps only delivered ids, and every mapping resolves through its resolver', () => {
    for (const [token, icon] of Object.entries(PHASE_TOKENS)) {
      expect(isWorkflowIconId(icon), `${token} maps to a delivered id`).toBe(true);
      expect(phaseIconId(token), `${token} resolves through phaseIconId`).toBe(icon);
    }

    for (const [unitId, icon] of Object.entries(PHASE_ICON_IDS)) {
      expect(isWorkflowIconId(icon), `${unitId} maps to a delivered id`).toBe(true);
      expect(phaseIconId(unitId), `${unitId} resolves through phaseIconId`).toBe(icon);
    }

    for (const [unitId, icon] of Object.entries(UNIT_ICON_IDS)) {
      expect(isWorkflowIconId(icon), `${unitId} maps to a delivered id`).toBe(true);
      expect(unitIconId(unitId), `${unitId} resolves through unitIconId`).toBe(icon);
    }
  });

  it('delivers the flow entry and exit icons by their literal ids', () => {
    expect(WORKFLOW_ICON_IDS).toContain('flow-entry');
    expect(WORKFLOW_ICON_IDS).toContain('flow-exit');
    expect(isWorkflowIconId('flow-entry')).toBe(true);
    expect(isWorkflowIconId('flow-exit')).toBe(true);
    expect(existsSync(join(iconDirectory, 'flow-entry.svg'))).toBe(true);
    expect(existsSync(join(iconDirectory, 'flow-exit.svg'))).toBe(true);
    expect(workflowIconUrl('flow-entry')).not.toBe(workflowIconUrl('workflow.default'));
    expect(workflowIconUrl('flow-exit')).not.toBe(workflowIconUrl('workflow.default'));
    expect(workflowIconUrl('flow-entry')).not.toBe(workflowIconUrl('flow-exit'));
  });

  it('resolves a phase-unit id and a bare token to the same phase icon', () => {
    expect(phaseIconId('phase-5-execute')).toBe('phase.execute');
    expect(phaseIconId('execute')).toBe('phase.execute');
    expect(phaseIconId('phase-6-finalize')).toBe('phase.finalize');
  });

  it('falls back for an unknown, empty, or missing id', () => {
    const fallback = workflowIconUrl('workflow.default');
    expect(workflowIconUrl(null)).toBe(fallback);
    expect(workflowIconUrl(undefined)).toBe(fallback);
    expect(workflowIconUrl('')).toBe(fallback);
    expect(workflowIconUrl('future.unknown')).toBe(fallback);
    expect(phaseIconId('phase-99-unknown')).toBe('workflow.default');
    expect(unitIconId('nothing-known')).toBe('workflow.default');
  });
});

describe('workflow icon assets', () => {
  it('lints every SVG against the visual contract', () => {
    for (const id of WORKFLOW_ICON_IDS) {
      const file = join(iconDirectory, assetName(id));
      const svg = readFileSync(file, 'utf8');

      expect(svg, file).toMatch(/<svg\s[^>]*viewBox="0 0 24 24"/);
      expect(svg, file).toContain('fill="none"');
      expect(svg, file).toContain('stroke="currentColor"');
      expect(svg, file).toContain('stroke-width="2"');
      expect(svg, file).toContain('stroke-linecap="round"');
      expect(svg, file).toContain('stroke-linejoin="round"');
      expect((svg.match(/<svg/g) ?? []).length, `${file} has one root`).toBe(1);

      for (const forbidden of [
        '<text',
        '<script',
        '<image',
        '<use',
        '<foreignObject',
        '<style',
        'href=',
        'style=',
        'data:',
      ]) {
        expect(svg.includes(forbidden), `${file} contains ${forbidden}`).toBe(false);
      }

      const colours = [...svg.matchAll(/(?:fill|stroke)="([^"]+)"/g)].map((match) => match[1]);
      for (const colour of colours) {
        expect(['none', 'currentColor'], `${file} colour ${colour}`).toContain(colour);
      }
    }
  });
});
