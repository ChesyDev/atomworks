// Pulls wiki data straight from the mod so the docs never drift from the game: the element, fluid and mineral lists,
// the generated recipes, tags, advancements, ore generation and language file, and a few constants from the Java source.
// Run `python tools/build_assets.py` first when the mod's content changes.
import { copyFileSync, existsSync, mkdirSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { basename, dirname, join, relative } from 'node:path'
import { fileURLToPath } from 'node:url'

const docs = join(dirname(fileURLToPath(import.meta.url)), '..')
const root = join(docs, '..')
const generated = join(root, 'common/src/generated/resources')
// Recipes with fluids of Create machines differ in format between the loaders. The wiki reads the NeoForge ones, both have the same amounts.
const neoforge = join(root, 'neoforge/src/generated/resources')
const lists = join(root, 'common/src/main/resources/atomworks')
const java = join(root, 'common/src/main/java/com/chesy/atomworks')
const assets = join(generated, 'assets/atomworks')

const readText = (file) => readFileSync(file, 'utf8')
const readJson = (file) => JSON.parse(readText(file))
const jsonFiles = (dir) =>
  existsSync(dir)
    ? readdirSync(dir, { recursive: true })
        .map(String)
        .filter((f) => f.endsWith('.json'))
        .map((f) => f.replaceAll('\\', '/'))
        .sort()
    : []
const withoutEmpty = (object) => Object.fromEntries(Object.entries(object).filter(([, v]) => v !== undefined && v !== null && !(Array.isArray(v) && v.length === 0)))

const lang = readJson(join(assets, 'lang/en_us.json'))
const elementList = readJson(join(lists, 'elements.json'))
const fluidList = readJson(join(lists, 'fluids.json'))
const mineralList = readJson(join(lists, 'minerals.json'))

// ---------------------------------------------------------------- constants from the Java source

/** Value of a numeric constant. Stops the build when the code changed, so the wiki can not show old numbers. */
function constant(file, name) {
  const match = readText(join(java, file)).match(new RegExp(`static final (?:int|float|double|long) ${name} = (-?[\\d._]+)[fFdDL]?;`))
  if (!match) throw new Error(`Constant ${name} not found in ${file}. Update scripts/sync-data.mjs.`)
  return Number(match[1].replaceAll('_', ''))
}
const constants = (file, names) => Object.fromEntries(Object.entries(names).map(([key, name]) => [key, constant(file, name)]))

const rules = {
  beam: {
    ...constants('content/accelerator/BeamEnergy.java', { fullSpeed: 'FULL_SPEED', perBlock: 'PER_BLOCK', perMagnet: 'PER_MAGNET', heliumUse: 'HELIUM_USE', heliumInterval: 'HELIUM_INTERVAL' }),
    ...constants('content/accelerator/BeamRing.java', { minLength: 'MIN_LENGTH', maxLength: 'MAX_LENGTH' }),
  },
  reactor: {
    ...constants('content/nuclear/ReactorRules.java', {
      ambient: 'AMBIENT', hot: 'HOT', alarm: 'ALARM', melting: 'MELTING', maxFlux: 'MAX_FLUX', waterPerHeat: 'WATER_PER_HEAT', perCore: 'PER_CORE',
      perModerator: 'PER_MODERATOR', airCooling: 'AIR_COOLING', boilerCooling: 'BOILER_COOLING', waterCooling: 'WATER_COOLING', saltCooling: 'SALT_COOLING', coolantStart: 'COOLANT_START',
    }),
    ...constants('content/nuclear/FissionCoreBlockEntity.java', { rods: 'RODS', countdown: 'COUNTDOWN' }),
  },
  turbine: constants('content/power/SteamTurbineBlockEntity.java', { stages: 'MAX_STAGES', flow: 'MAX_FLOW', units: 'UNITS_PER_FLOW' }),
  radiation: {
    ...constants('content/nuclear/Radiation.java', { weakDose: 'WEAK_DOSE', deadlyDose: 'DEADLY_DOSE', maxDose: 'MAX_DOSE', dosePerExposure: 'DOSE_PER_EXPOSURE' }),
    ...constants('content/nuclear/RadiationSources.java', { range: 'RANGE', blockRange: 'BLOCK_RANGE', shield: 'SHIELD' }),
  },
  fusion: constants('content/fusion/FusionControllerBlockEntity.java', { startSpeed: 'START_SPEED', heatingTicks: 'HEATING_TICKS', coolantAmount: 'COOLANT_AMOUNT', coolantTicks: 'COOLANT_TICKS' }),
}

// Stress impact of the machines per RPM, registered in the content classes.
const stress = {}
for (const file of readdirSync(join(java, 'content'), { recursive: true }).map(String).filter((f) => f.endsWith('Content.java'))) {
  const source = readText(join(java, 'content', file))
  for (const [, block, value] of source.matchAll(/IMPACTS\.register\((\w+)\.get\(\), \(\) -> ([\w.]+)\)/g)) {
    const id = block === 'CONTROLLER' ? 'fusion_controller' : block === 'GENERATOR' ? 'electric_generator' : block.toLowerCase()
    stress[id] = Number.isNaN(Number(value))
      ? constant(value.includes('Accumulator') ? 'content/power/AccumulatorBlockEntity.java' : value.includes('Electricity') ? 'content/electric/Electricity.java' : join('content', file), value.split('.').pop())
      : Number(value)
  }
}

// ---------------------------------------------------------------- names and tags

const names = {}
for (const [key, value] of Object.entries(lang)) {
  const match = key.match(/^(item|block)\.atomworks\.([a-z0-9_]+)$/)
  if (match) names[`atomworks:${match[2]}`] = value
}
const tooltips = {}
for (const [key, value] of Object.entries(lang)) {
  const match = key.match(/^(?:item|block)\.atomworks\.([a-z0-9_]+)\.tooltip\.(summary|condition|behaviour)(\d*)$/)
  if (!match) continue
  const entry = (tooltips[`atomworks:${match[1]}`] ??= { summary: '', details: [] })
  if (match[2] === 'summary') entry.summary = value
  else (entry.details[Number(match[3]) - 1] ??= {})[match[2]] = value
}

/** Items of every tag that one of the recipes uses, the first one is shown. */
const tags = {
  '#minecraft:coals': ['minecraft:coal', 'minecraft:charcoal'],
  '#minecraft:logs': ['minecraft:oak_log'],
  '#minecraft:wool': ['minecraft:white_wool'],
  '#minecraft:sand': ['minecraft:sand', 'minecraft:red_sand'],
  '#c:stripped_logs': ['minecraft:stripped_oak_log'],
  '#c:storage_blocks/iron': ['minecraft:iron_block'],
  '#c:stripped_woods': ['minecraft:stripped_oak_wood'],
  '#c:gems/emerald': ['minecraft:emerald'],
  '#c:gems/quartz': ['minecraft:quartz'],
  '#c:dusts/redstone': ['minecraft:redstone'],
  '#c:dusts/glowstone': ['minecraft:glowstone_dust'],
  '#c:gravels': ['minecraft:gravel'],
  '#c:rods/wooden': ['minecraft:stick'],
  '#c:dyes/black': ['minecraft:black_dye'],
  '#c:dyes/white': ['minecraft:white_dye'],
  '#c:glass_blocks/colorless': ['minecraft:glass'],
  '#c:glass_panes/colorless': ['minecraft:glass_pane'],
  '#c:storage_blocks/coal': ['minecraft:coal_block'],
  '#c:ingots/iron': ['minecraft:iron_ingot'],
  '#c:ingots/copper': ['minecraft:copper_ingot'],
  '#c:ingots/gold': ['minecraft:gold_ingot'],
  '#c:ingots/zinc': ['create:zinc_ingot'],
  '#c:ingots/brass': ['create:brass_ingot'],
  '#c:nuggets/iron': ['minecraft:iron_nugget'],
  '#c:nuggets/gold': ['minecraft:gold_nugget'],
  '#c:nuggets/copper': ['create:copper_nugget'],
  '#c:nuggets/zinc': ['create:zinc_nugget'],
  '#c:nuggets/brass': ['create:brass_nugget'],
  '#c:plates/iron': ['create:iron_sheet'],
  '#c:plates/copper': ['create:copper_sheet'],
  '#c:plates/gold': ['create:golden_sheet'],
  '#c:plates/brass': ['create:brass_sheet'],
  '#c:plates/obsidian': ['create:sturdy_sheet'],
}
for (const namespace of ['c', 'atomworks']) {
  const dir = join(generated, 'data', namespace, 'tags/item')
  for (const file of jsonFiles(dir)) {
    const id = `#${namespace}:${file.replace(/\.json$/, '')}`
    const values = readJson(join(dir, file)).values.map((v) => (typeof v === 'string' ? v : v.id))
    tags[id] = [...new Set([...(tags[id] ?? []), ...values])]
  }
}

// Tags may contain other tags, those become their items.
const itemsOf = (id) => (id.startsWith('#') ? (tags[id] ?? []).flatMap(itemsOf) : [id])
for (const id of Object.keys(tags)) tags[id] = [...new Set(itemsOf(id))]

// ---------------------------------------------------------------- recipes

const usedTags = new Set()
const ingredient = (value) => {
  if (value.tag) {
    const id = `#${value.tag}`
    if (!tags[id]?.length) throw new Error(`Tag ${id} has no known item. Add one to scripts/sync-data.mjs.`)
    usedTags.add(id)
    return { id, count: value.count ?? 1 }
  }
  if (!value.item) throw new Error(`Unknown ingredient ${JSON.stringify(value)}`)
  return { id: value.item, count: value.count ?? 1 }
}
const inputs = (list = []) => {
  const items = []
  const fluids = []
  for (const value of list) {
    if (value.fluid) fluids.push({ id: value.fluid, amount: value.amount })
    else items.push(ingredient(value))
  }
  // Shapeless recipes list the same item several times.
  const merged = []
  for (const item of items) {
    const same = merged.find((m) => m.id === item.id)
    if (same) same.count += item.count
    else merged.push({ ...item })
  }
  return { items: merged, fluids }
}
const outputs = (list = []) => {
  // Create writes sequenced assembly chances as weights.
  const weights = list.reduce((sum, r) => sum + (r.chance > 1 ? r.chance : 0), 0)
  return {
    items: list.filter((r) => r.amount === undefined).map((r) => withoutEmpty({ id: r.id, count: r.count ?? 1, chance: weights ? r.chance / weights : r.chance })),
    fluids: list.filter((r) => r.amount !== undefined).map((r) => ({ id: r.id, amount: r.amount })),
  }
}

function recipe(file, json) {
  const type = json.type.split(':')[1]
  const given = inputs([...(json.ingredients ?? []), ...(json.ingredient ? [json.ingredient] : []), ...(json.fluid_ingredients ?? [])])
  const made = outputs([...(json.results ?? []), ...(json.result ? [json.result] : []), ...(json.fluid_results ?? [])])
  const result = { id: file.replace(/\.json$/, ''), type, in: given.items, fluidsIn: given.fluids, out: made.items, fluidsOut: made.fluids }
  if (json.pattern) {
    const key = Object.fromEntries(Object.entries(json.key).map(([symbol, value]) => [symbol, ingredient(value).id]))
    const width = Math.max(...json.pattern.map((row) => row.length))
    result.grid = json.pattern.map((row) => [...row.padEnd(width)].map((symbol) => key[symbol] ?? null))
    const counts = {}
    for (const id of result.grid.flat()) if (id) counts[id] = (counts[id] ?? 0) + 1
    result.in = Object.entries(counts).map(([id, count]) => ({ id, count }))
  }
  if (json.sequence) {
    result.loops = json.loops
    result.steps = json.sequence.map((step) => {
      const { items, fluids } = inputs(step.ingredients)
      return withoutEmpty({ type: step.type.split(':')[1], item: items[1]?.id ?? (items[0]?.count > 1 ? items[0].id : undefined), fluid: fluids[0], keep: step.keep_held_item })
    })
  }
  return withoutEmpty({
    ...result,
    catalyst: json.catalyst && ingredient(json.catalyst).id,
    container: json.container && ingredient(json.container).id,
    heat: json.heat ?? json.heat_requirement,
    minSpeed: json.min_speed,
    time: json.duration ?? json.processing_time ?? json.cookingtime,
    energy: json.energy,
    speed: json.speed,
  })
}
const recipes = []
for (const source of [generated, neoforge]) {
  const dir = join(source, 'data/atomworks/recipe')
  for (const file of jsonFiles(dir)) recipes.push(recipe(file, readJson(join(dir, file))))
}
if (recipes.length < 500) throw new Error(`Only ${recipes.length} recipes found. Run tools/build_assets.py first.`)

// ---------------------------------------------------------------- elements, fluids, minerals

// Colors of the element groups, the same as in the handbook.
const categories = {}
const elementSource = readText(join(java, 'element/Element.java'))
for (const [, id, color] of elementSource.matchAll(/\b([A-Z_]+)\(0x([0-9A-F]{6})\)/g)) {
  const key = id.toLowerCase()
  categories[key] = { name: lang[`category.atomworks.${key}`] ?? key, color: `#${color.toLowerCase()}`, about: lang[`handbook.atomworks.about.${key}`] ?? '' }
}

/** Column and row in the periodic table, the lanthanides and actinides get two rows of their own. */
function place(number) {
  if (number >= 57 && number <= 71) return { column: number - 57 + 3, row: 9 }
  if (number >= 89 && number <= 103) return { column: number - 89 + 3, row: 10 }
  const starts = [1, 3, 11, 19, 37, 55, 87, 119]
  const period = starts.findIndex((start) => number < start)
  const offset = number - starts[period - 1]
  let column = offset + 1
  if (period === 1 && offset === 1) column = 18
  else if ((period === 2 || period === 3) && offset >= 2) column = offset + 11
  else if (period >= 6 && offset >= 3) column = offset - 14 + 1
  return { column, row: period }
}

const elements = elementList.map((e) => ({
  number: e.number,
  id: e.id,
  symbol: e.symbol,
  name: e.name,
  mass: e.mass,
  category: e.category,
  state: e.state,
  melting: e.melting,
  boiling: e.boiling,
  color: e.color,
  kind: e.kind,
  radioactivity: e.radioactivity,
  halfLife: e.half_life,
  fact: lang[`element.atomworks.${e.id}.fact`] ?? '',
  samples: tags[`#atomworks:elements/${e.id}`] ?? [],
  fluids: fluidList.filter((f) => f.element === e.id).map((f) => `atomworks:${f.id}`),
  minerals: mineralList.filter((m) => m.contains.includes(e.id)).map((m) => m.id),
  ...place(e.number),
}))
const seen = new Set()
for (const e of elements) {
  const spot = `${e.column}/${e.row}`
  if (seen.has(spot) || e.column < 1 || e.column > 18) throw new Error(`Element ${e.id} has a wrong place in the table: ${spot}`)
  seen.add(spot)
}

const fluids = Object.fromEntries(
  fluidList.map((f) => [`atomworks:${f.id}`, { name: f.name, formula: f.formula, color: f.color, kind: f.kind, temperature: f.temperature, hazards: f.hazards }]),
)
fluids['minecraft:water'] = { name: 'Water', formula: 'H2O', color: '#3f76e4', kind: 'liquid', temperature: 300, hazards: [] }
fluids['minecraft:lava'] = { name: 'Lava', formula: '', color: '#e8651c', kind: 'molten', temperature: 1300, hazards: [] }

// Where ores and vents generate: the biome modifier names the biomes, the placed feature the height and the number of veins.
const biomesOf = {}
for (const file of jsonFiles(join(neoforge, 'data/atomworks/neoforge/biome_modifier'))) {
  const json = readJson(join(neoforge, 'data/atomworks/neoforge/biome_modifier', file))
  const tag = json.biomes.replace('#atomworks:', '')
  const values = readJson(join(generated, 'data/atomworks/tags/worldgen/biome', `${tag}.json`)).values.map((v) => (typeof v === 'string' ? v : v.id))
  for (const feature of json.features) biomesOf[feature.replace('atomworks:', '')] = values
}
function generation(feature) {
  const placement = readJson(join(generated, 'data/atomworks/worldgen/placed_feature', `${feature}.json`)).placement
  const configured = readJson(join(generated, 'data/atomworks/worldgen/configured_feature', `${feature}.json`))
  const find = (type) => placement.find((p) => p.type === `minecraft:${type}`)
  const height = find('height_range')?.height
  return withoutEmpty({
    biomes: biomesOf[feature],
    size: configured.type === 'minecraft:ore' ? configured.config.size : undefined,
    perChunk: find('count')?.count,
    oneIn: find('rarity_filter')?.chance,
    min: height?.min_inclusive.absolute,
    max: height?.max_inclusive.absolute,
    curve: height?.type.replace('minecraft:', ''),
    hidden: configured.config.discard_chance_on_air_exposure || undefined,
  })
}
const minerals = mineralList.map((m) => ({
  id: m.id,
  name: m.name,
  item: tags[`#atomworks:minerals/${m.id}`][0],
  formula: m.formula,
  host: m.host,
  contains: m.contains,
  blocks: Object.keys(names)
    .filter((id) => new RegExp(`:(deepslate_|nether_|end_)?${m.id.replace('native_', '(native_)?')}_ore$`).test(id))
    .concat(m.host === 'ocean' ? [`atomworks:${m.id}`] : []),
  ...generation(m.host === 'ocean' ? 'manganese_nodules' : `ore_${m.id}`),
}))
const vents = ['natural_gas_vent', 'brimstone_vent'].map((id) => ({ id: `atomworks:${id}`, ...generation(id) }))

// ---------------------------------------------------------------- advancements

const advancementDir = join(generated, 'data/atomworks/advancement')
const advancements = jsonFiles(advancementDir)
  .map((file) => ({ id: `atomworks:${basename(file, '.json')}`, ...readJson(join(advancementDir, file)) }))
  .filter((a) => a.display)
  .map((a) => ({
    id: a.id,
    parent: a.parent ?? null,
    icon: a.display.icon.id,
    title: lang[a.display.title.translate],
    description: lang[a.display.description.translate],
    frame: a.display.frame ?? 'task',
  }))

// ---------------------------------------------------------------- textures

// Flat items use their own texture. Everything with a 3D model has an icon in public/icons, drawn by scripts/render-icons.py.
const itemsOut = join(docs, 'public/items')
rmSync(itemsOut, { recursive: true, force: true })
mkdirSync(itemsOut, { recursive: true })
const textures = {}
const missing = []
for (const file of jsonFiles(join(assets, 'models/item'))) {
  const id = basename(file, '.json')
  const layer = readJson(join(assets, 'models/item', file)).textures?.layer0
  if (layer) {
    copyFileSync(join(assets, 'textures', `${layer.replace('atomworks:', '')}.png`), join(itemsOut, `${id}.png`))
    textures[`atomworks:${id}`] = `/items/${id}.png`
  } else if (existsSync(join(docs, 'public/icons', `${id}.png`))) textures[`atomworks:${id}`] = `/icons/${id}.png`
  else if (names[`atomworks:${id}`]) missing.push(id)
}
if (missing.length) console.warn(`No icon for ${missing.join(', ')}. Run python docs/scripts/render-icons.py.`)
copyFileSync(join(root, 'common/src/main/resources/atomworks.png'), join(docs, 'public/logo.png'))
const picturesOut = join(docs, 'public/pictures')
rmSync(picturesOut, { recursive: true, force: true })
mkdirSync(picturesOut, { recursive: true })
for (const file of readdirSync(join(docs, 'images')).filter((f) => f.endsWith('.jpg'))) copyFileSync(join(docs, 'images', file), join(picturesOut, file))
copyFileSync(join(docs, 'banner.png'), join(picturesOut, 'banner.png'))

// ---------------------------------------------------------------- element pages

// Real files instead of dynamic routes, the search of VitePress only finds those.
const pages = join(docs, 'elements')
for (const file of readdirSync(pages)) if (file.endsWith('.md') && file !== 'index.md') rmSync(join(pages, file))
for (const e of elements) {
  writeFileSync(
    join(pages, `${e.id}.md`),
    `---
title: ${e.name}
description: Where to get ${e.name} in Create Atomworks and what it is used for.
editLink: false
lastUpdated: false
prev: false
next: false
---

# ${e.name}

${e.fact}

Element ${e.number}, symbol ${e.symbol}.

<ElementPage id="${e.id}" />
`,
  )
}

// ---------------------------------------------------------------- output

const data = {
  names,
  tooltips,
  textures,
  tags: Object.fromEntries([...usedTags].sort().map((id) => [id, tags[id]])),
  recipes,
  categories,
  elements,
  fluids,
  minerals,
  vents,
  advancements,
  stress,
  rules,
  fusion: readJson(join(lists, 'fusion.json')).layers,
}
const out = join(docs, '.vitepress/data/data.json')
mkdirSync(dirname(out), { recursive: true })
writeFileSync(out, JSON.stringify(data))
console.log(
  `Synced ${recipes.length} recipes, ${elements.length} elements, ${Object.keys(fluids).length} fluids, ${minerals.length} minerals, ` +
    `${advancements.length} advancements, ${Object.keys(textures).length} icons to ${relative(root, out)}.`,
)
