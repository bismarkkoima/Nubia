import * as a from './packs-a.mjs'
import * as b from './packs-b.mjs'
import * as c from './packs-c.mjs'
import * as d from './packs-d.mjs'

const beads = { ...c.beads, key: l => /^Bead .$/.test(l) ? c.beads.key(l) : l.slice(5).toLowerCase(), items: { ...Object.fromEntries(c.beadShapes), ...c.beads.items } }
/** In the order the app shows them. */
export const packs = () => [a.groovy, a.puff, a.school, a.prisms, b.tech, b.pixel, b.neon, b.cute, d.dolls, b.y2k, d.toys, c.matatu, c.shop, c.garden, c.web, c.cutouts, beads]
