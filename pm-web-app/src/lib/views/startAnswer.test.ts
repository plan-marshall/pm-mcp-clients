import * as fs from 'node:fs';
import * as path from 'node:path';
import { describe, expect, it } from 'vitest';
import type { StartCommitRefusal } from '../api/client';
import { refusesId } from './startAnswer';

/** The closed list of the reasons in the contract, which says of each whether it refuses the id. */
const SOURCE = fs.readFileSync(
  path.resolve(
    __dirname,
    '../../../../pm-api/src/main/java/de/planmarshall/api/start/CommitRefusalReason.java',
  ),
  'utf-8',
);

describe('refusesId', () => {
  it('says so for exactly the reasons the contract says it for', () => {
    const wireNames = new Map(
      Array.from(SOURCE.matchAll(/^[ \t]+([A-Z][A-Z_]*)\("([^"]+)"\)/gm), (m) => [m[1], m[2]]),
    );
    const body = /boolean refusesId\(\) \{([^}]*)\}/.exec(SOURCE)?.[1] ?? '';
    const refusing = Array.from(body.matchAll(/this == ([A-Z_]+)/g), (m) => wireNames.get(m[1]));

    expect(refusing.length).toBeGreaterThan(0);
    expect(
      [...wireNames.values()].filter((reason) => refusesId({ reason } as StartCommitRefusal)),
    ).toEqual(refusing);
  });
});
