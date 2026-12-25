// Writes the website's animals and their checked facts for the phone and watch: node tools/share_wild.mjs <website playable folder> <out.tsv>
// Only facts that passed the website's second check are in SPECIES, so nothing unchecked can get in.
import { pathToFileURL } from 'node:url';
import { writeFileSync } from 'node:fs';
const [dir, out] = process.argv.slice(2), { SPECIES, HABITATS, DRAFT_FACTS } = await import(pathToFileURL(dir + '/src/data.js')); if (DRAFT_FACTS) throw 'facts are a draft';
const clean = s => String(s ?? '').replace(/[\t\n]+/g, ' ').trim();
const rows = Object.values(SPECIES).filter(s => ['big', 'mid', 'small'].includes(s.t)).map(s => { const h = HABITATS.find(h => h.id === s.hab); return [s.id, clean(s.name), clean(s.f.sci), h.id, s.t, s.tm, s.wh, s.act || 'any', clean(s.f.fact), (s.f.more || []).map(clean).join('|'), clean(s.f.cite)].join('\t'); });
writeFileSync(out, HABITATS.map(h => `#\t${h.id}\t${h.name}\t${h.realm}\t${h.level}`).join('\n') + '\n' + rows.join('\n') + '\n'); console.log(rows.length, 'animals');
