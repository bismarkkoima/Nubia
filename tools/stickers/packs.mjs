import * as a from './packs-a.mjs'
import * as b from './packs-b.mjs'
import * as c from './packs-c.mjs'

const beads = { ...c.beads, key: l => /^Bead .$/.test(l) ? c.beads.key(l) : l.slice(5).toLowerCase(), items: { ...Object.fromEntries(c.beadShapes), ...c.beads.items } }
/** In the order the app shows them, after the rendered packs of tools/stickers3d. */
export const packs = () => [c.matatu, b.neon, a.prisms, b.cute, a.school, c.garden, c.shop, b.pixel, c.web, c.cutouts, beads]
