// Holds a report against its own form before it is filed: ids of one series without a gap or a repeat, a severity of
// the scale, evidence that exists, counts that are the counted findings, clusters that name real findings and keep
// the size rule. The form is the one of references/common.md.
// usage: node check-report.mjs <report.md> [--tree <root>]      exit 1 with one line per fault
//   evidence in back-ticks is looked up below the report's folder (a picture, a capture) or below the tree
//   (`path/File.java:12`); --tree defaults to $WT of the sourced session
import fs from 'node:fs';
import path from 'node:path';

const file = process.argv[2];
if (!file) {
  console.error('usage: node check-report.mjs <report.md> [--tree <root>]');
  process.exit(2);
}
const tree = process.argv.includes('--tree') ? process.argv[process.argv.indexOf('--tree') + 1] : process.env.WT;
const folder = path.dirname(path.resolve(file));
// A long report may keep the findings' bodies in findings.md beside it; both are read as one.
const beside = path.join(folder, 'findings.md');
const text = fs.readFileSync(file, 'utf8');
const whole = fs.existsSync(beside) && path.resolve(file) !== beside ? `${text}\n${fs.readFileSync(beside, 'utf8')}` : text;
const SEVERITIES = ['blocker', 'major', 'minor', 'polish'];
const SERIES = { 'web-visual': 'WV', 'web-code': 'WC', 'cli-visual': 'CV', 'cli-code': 'CC' };
const faults = [];

const head = (name) => new RegExp(`^${name}:\\s*(.+)$`, 'mi').exec(text)?.[1].trim();
const audit = head('Audit');
const series = SERIES[(audit ?? '').split(/\s+/).slice(0, 2).join('-')];
if (!series) faults.push('the head names no "Audit: <web|cli> <visual|code> <normal|full>"');
const required = ['Commit', 'Verdict', 'Counts', 'Duration', 'Looked at', 'Baseline'];
// A normal run and a scoped one say what they left out, so that nobody reads a part as the whole.
if (/\bnormal\b/.test(audit ?? '') || head('Scope')) required.push('Not looked at');
for (const name of required) {
  if (!head(name)) faults.push(`the head has no "${name}:" line`);
}

if (/PLACEHOLDER|TODO|@[A-Z_]+@|<(the|a|an|each|rows|commit|date|client|kind|mode|epic|path) [a-z ]*>|<(commit|date|client|kind|mode|epic|path)>/.test(text.split(/^## /m)[0])) faults.push('the head still holds a placeholder');
// A finding: "### WV-012 · major · title", then its lines up to the next heading.
const findings = [];
const blocks = whole.split(/^(?=#{2,3} )/m);
const bodied = new Set(blocks.filter((b) => /^- Where:/m.test(b)).map((b) => /^### ([A-Z]{2}-\d{3}) /.exec(b)?.[1]));
for (const block of blocks) {
  const match = /^### ([A-Z]{2})-(\d{3}) · (\w+) · (.+)$/m.exec(block.split('\n')[0]);
  if (!match) continue;
  const [, prefix, number, severity, title] = match;
  const id = `${prefix}-${number}`;
  // The heading alone, repeated in report.md for a finding whose body is in findings.md, is not a second finding.
  if (bodied.has(id) && !/^- Where:/m.test(block)) continue;
  const line = (name) => new RegExp(`^- ${name}:\\s*(.+)$`, 'm').exec(block)?.[1].trim();
  findings.push({ id, number: Number(number), severity, cluster: line('Cluster') });
  if (series && prefix !== series) faults.push(`${id}: the series of this audit is ${series}`);
  if (!SEVERITIES.includes(severity)) faults.push(`${id}: "${severity}" is no severity (${SEVERITIES.join(', ')})`);
  if (!title.trim()) faults.push(`${id}: no title`);
  for (const name of ['Where', 'Evidence', 'Expected', 'Cluster']) {
    if (!line(name)) faults.push(`${id}: no "- ${name}:" line`);
  }
  const status = line('Status');
  if (!status) faults.push(`${id}: no "- Status:" line`);
  else if (!/^(new|still open|came back|partly)\b/.test(status)) faults.push(`${id}: "${status}" is no status`);
  if (['blocker', 'major'].includes(severity) && !line('Second look')) faults.push(`${id}: a ${severity} without its second look`);
  for (const [, cited] of (line('Evidence') ?? '').matchAll(/`([^`]+)`/g)) {
    const bare = cited.replace(/:\d+(-\d+)?$/, '');
    if (!bare) {
      faults.push(`${id}: evidence ${cited} names no file`);
      continue;
    }
    const there = fs.existsSync(path.join(folder, bare)) || (tree && fs.existsSync(path.join(tree, bare)));
    if (!there) faults.push(`${id}: evidence ${cited} is neither in the report's folder nor in the tree`);
  }
}
// Ids are kept across runs and findings are ordered by severity, so neither order nor a start at 1 is asked for.
// Only a first run of a series (Baseline: none) must use 1..n without a gap.
const seen = new Set();
for (const finding of findings) {
  if (seen.has(finding.id)) faults.push(`${finding.id}: the id is taken twice`);
  seen.add(finding.id);
}
if (/^none\b/i.test(head('Baseline') ?? '')) {
  const numbers = new Set(findings.map((finding) => finding.number));
  for (let n = 1; n <= findings.length; n += 1) {
    if (!numbers.has(n)) faults.push(`a first run numbers its findings 1 to ${findings.length}: ${series}-${String(n).padStart(3, '0')} is missing`);
  }
}

const counted = Object.fromEntries(SEVERITIES.map((s) => [s, findings.filter((f) => f.severity === s).length]));
const stated = Object.fromEntries(
  SEVERITIES.map((s) => [s, Number(new RegExp(`(\\d+) ${s}`).exec(head('Counts') ?? '')?.[1] ?? NaN)]),
);
for (const severity of SEVERITIES) {
  if (stated[severity] !== counted[severity]) {
    faults.push(`Counts says ${stated[severity]} ${severity}, the report holds ${counted[severity]}`);
  }
}

// A cluster: "### C3 · title", "- Findings: WV-001, WV-004", "- Files: 12" (changed files, estimated).
const clusters = [];
for (const block of blocks) {
  const match = /^### (C\d+) · (.+)$/m.exec(block.split('\n')[0]);
  if (!match) continue;
  const members = (/^- Findings:\s*(.+)$/m.exec(block)?.[1] ?? '').split(/[,\s]+/).filter(Boolean);
  const files = Number(/^- Files:\s*~?(\d+)/m.exec(block)?.[1] ?? NaN);
  clusters.push({ id: match[1], members });
  if (members.length === 0) faults.push(`${match[1]}: no "- Findings:" line`);
  if (Number.isNaN(files)) faults.push(`${match[1]}: no "- Files:" estimate`);
  else if (files > 90) faults.push(`${match[1]}: ${files} changed files, a plan holds at most 90`);
  for (const member of members) if (!seen.has(member)) faults.push(`${match[1]}: names ${member}, which is no finding`);
}
if (clusters.length > 10) faults.push(`${clusters.length} clusters, at most ten a client`);
for (const finding of findings) {
  if (finding.cluster && finding.cluster !== 'none' && !clusters.some((c) => c.id === finding.cluster && c.members.includes(finding.id))) {
    faults.push(`${finding.id}: its cluster ${finding.cluster} does not list it`);
  }
}

for (const fault of faults) console.log(fault);
console.log(`${findings.length} findings, ${clusters.length} clusters, ${faults.length} faults in ${file}`);
process.exit(faults.length > 0 ? 1 : 0);
