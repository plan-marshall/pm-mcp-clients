// Writes the local viewer of a run: the template with the manifest inlined, beside the pictures it shows.
// usage: node viewer.mjs      needs the sourced session and manifest.json; writes $OUT/viewer.html
// Open it from disk (file://): it needs no server and loads nothing from outside the run's folder.
import fs from 'node:fs';
import path from 'node:path';

const OUT = process.env.OUT;
if (!OUT) throw new Error('OUT is not set: source the session.env that prepare.sh wrote');
const here = path.dirname(new URL(import.meta.url).pathname);
const manifest = JSON.parse(fs.readFileSync(path.join(OUT, 'manifest.json'), 'utf8'));
// A "<" in a name would end the data block early; as \u003c it stays data.
const data = JSON.stringify({ commit: manifest.commit, pictures: manifest.pictures }).replace(/</g, '\\u003c');
const page = fs.readFileSync(path.join(here, 'viewer.html'), 'utf8').replace('__MANIFEST__', () => data);
fs.writeFileSync(path.join(OUT, 'viewer.html'), page);
console.log(`viewer: file://${path.join(OUT, 'viewer.html')} (${manifest.pictures.length} pictures)`);
