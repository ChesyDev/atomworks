import { withBase } from 'vitepress'
// @ts-ignore
import raw from '../data/data.json'

export interface Stack {
  id: string
  count: number
  chance?: number
}

export interface FluidStack {
  id: string
  amount: number
}

export interface Step {
  type: string
  item?: string
  fluid?: FluidStack
  /** The held item is not used up. */
  keep?: boolean
}

export interface Recipe {
  id: string
  type: string
  in?: Stack[]
  fluidsIn?: FluidStack[]
  out?: Stack[]
  fluidsOut?: FluidStack[]
  grid?: (string | null)[][]
  loops?: number
  steps?: Step[]
  catalyst?: string
  container?: string
  heat?: string
  minSpeed?: number
  time?: number
  energy?: number
  speed?: number
}

export interface Element {
  number: number
  id: string
  symbol: string
  name: string
  mass: number
  category: string
  state: string
  melting: number | null
  boiling: number | null
  color: string
  kind: 'metal' | 'crystal' | 'existing' | 'fluid' | 'trapped'
  radioactivity: number
  halfLife: string | null
  fact: string
  samples: string[]
  fluids: string[]
  minerals: string[]
  column: number
  row: number
}

export interface Fluid {
  name: string
  formula: string
  color: string
  kind: string
  temperature: number
  hazards: string[]
}

export interface Generation {
  biomes: string[]
  size?: number
  perChunk?: number
  oneIn?: number
  min?: number
  max?: number
  curve?: 'uniform' | 'trapezoid'
  hidden?: number
}

export interface Mineral extends Generation {
  id: string
  name: string
  item: string
  formula: string
  host: 'overworld' | 'nether' | 'end' | 'ocean'
  contains: string[]
  blocks: string[]
}

export interface Advancement {
  id: string
  parent: string | null
  icon: string
  title: string
  description: string
  frame: 'task' | 'goal' | 'challenge'
}

export const data = raw as unknown as {
  names: Record<string, string>
  tooltips: Record<string, { summary: string; details: { condition?: string; behaviour?: string }[] }>
  textures: Record<string, string>
  tags: Record<string, string[]>
  recipes: Recipe[]
  categories: Record<string, { name: string; color: string; about: string }>
  elements: Element[]
  fluids: Record<string, Fluid>
  minerals: Mineral[]
  vents: ({ id: string } & Generation)[]
  advancements: Advancement[]
  stress: Record<string, number>
  rules: Record<'beam' | 'reactor' | 'radiation' | 'fusion', Record<string, number>>
  fusion: string[][]
}

export interface Station {
  name: string
  icon: string
  /** Wiki page of the machine. */
  page?: string
}

/** The machine or tool behind every recipe type, in the order of the recipe browser. */
export const STATIONS: Record<string, Station> = {
  reacting: { name: 'Chemical Reactor', icon: 'atomworks:chemical_reactor', page: '/machines/chemical-reactor' },
  arc_smelting: { name: 'Arc Furnace', icon: 'atomworks:arc_furnace', page: '/machines/arc-furnace' },
  electrolysis: { name: 'Electrolyzer', icon: 'atomworks:electrolyzer', page: '/machines/electrolyzer' },
  centrifuging: { name: 'Centrifuge', icon: 'atomworks:centrifuge', page: '/machines/centrifuge' },
  distillation: { name: 'Distillation Column', icon: 'atomworks:distillation_base', page: '/machines/distillation-column' },
  liquefaction: { name: 'Cryocooler', icon: 'atomworks:cryocooler', page: '/machines/cryocooler' },
  crystal_growing: { name: 'Crystal Puller', icon: 'atomworks:crystal_puller', page: '/machines/crystal-puller' },
  laser_etching: { name: 'Laser Etcher', icon: 'atomworks:laser_etcher', page: '/machines/laser-etcher' },
  collision: { name: 'Particle Accelerator', icon: 'atomworks:collision_chamber', page: '/machines/particle-accelerator' },
  turbine_fuel: { name: 'Gas Turbine', icon: 'atomworks:gas_turbine', page: '/power/' },
  decay: { name: 'Radioisotope Generator', icon: 'atomworks:radioisotope_generator', page: '/power/' },
  fission: { name: 'Fission Core, fuel', icon: 'atomworks:fission_core', page: '/power/fission' },
  irradiation: { name: 'Fission Core, sample', icon: 'atomworks:fission_core', page: '/power/fission' },
  fuel_cooling: { name: 'Spent Fuel Rack', icon: 'atomworks:spent_fuel_rack', page: '/power/fission#spent-fuel' },
  breeding: { name: 'Breeding Blanket', icon: 'atomworks:breeding_blanket', page: '/power/reactor-vessel#breeding-blanket' },
  condensing: { name: 'Cooling Tower', icon: 'atomworks:cooling_tower', page: '/power/steam#cooling-tower' },
  fusion: { name: 'Fusion Reactor', icon: 'atomworks:fusion_controller', page: '/power/fusion' },
  crafting_shaped: { name: 'Crafting', icon: 'minecraft:crafting_table' },
  crafting_shapeless: { name: 'Crafting, any order', icon: 'minecraft:crafting_table' },
  mechanical_crafting: { name: 'Mechanical Crafters', icon: 'create:mechanical_crafter' },
  sequenced_assembly: { name: 'Sequenced Assembly', icon: 'create:precision_mechanism' },
  crushing: { name: 'Crushing Wheels', icon: 'create:crushing_wheel' },
  milling: { name: 'Millstone', icon: 'create:millstone' },
  pressing: { name: 'Mechanical Press', icon: 'create:mechanical_press' },
  compacting: { name: 'Press and Basin', icon: 'create:mechanical_press' },
  mixing: { name: 'Mixer and Basin', icon: 'create:mechanical_mixer' },
  cutting: { name: 'Mechanical Saw', icon: 'create:mechanical_saw' },
  deploying: { name: 'Deployer', icon: 'create:deployer' },
  filling: { name: 'Spout', icon: 'create:spout' },
  item_application: { name: 'Use on the block', icon: 'create:deployer' },
  splashing: { name: 'Fan and water', icon: 'create:encased_fan' },
  smelting: { name: 'Furnace', icon: 'minecraft:furnace' },
  blasting: { name: 'Blast Furnace', icon: 'minecraft:blast_furnace' },
}

const TAG_NAMES: Record<string, string> = {
  '#minecraft:coals': 'Coal or Charcoal',
  '#minecraft:logs': 'Any Log',
  '#minecraft:sand': 'Any Sand',
  '#c:stripped_logs': 'Any Stripped Log',
  '#c:stripped_woods': 'Any Stripped Wood',
  '#c:glass_blocks/colorless': 'Glass',
  '#c:glass_panes/colorless': 'Glass Pane',
  '#c:storage_blocks/coal': 'Block of Coal',
  '#c:rods/wooden': 'Stick',
  '#c:gems/quartz': 'Nether Quartz',
  '#atomworks:carbonates': 'Calcite, Dripstone or Limestone',
  '#atomworks:minerals': 'Any Mineral',
}

/** Hosted renders of vanilla items, one PNG per item id. Mojang's textures are not bundled here. */
const VANILLA_ICONS = 'https://storage.googleapis.com/coolerpromc/textures/minecraft'

/** All items that fit, a plain item is its own list. */
export function itemsOf(id: string): string[] {
  return id.startsWith('#') ? data.tags[id] ?? [] : [id]
}

/** Item that stands for a tag. */
export function shownItem(id: string): string {
  return itemsOf(id)[0] ?? id
}

export function isFluid(id: string): boolean {
  return id in data.fluids && !(id in data.textures)
}

export function itemName(id: string): string {
  if (TAG_NAMES[id]) return TAG_NAMES[id]
  if (isFluid(id)) return data.fluids[id].name
  const item = shownItem(id)
  return data.names[item] ?? prettify(item)
}

export function prettify(id: string): string {
  const path = id.replace(/^#/, '').split(':').pop() ?? id
  return path
    .split(/[_/]/)
    .map((word) => (['of', 'the', 'with', 'and'].includes(word) ? word : word.charAt(0).toUpperCase() + word.slice(1)))
    .join(' ')
}

/** Icon of an item, null for items of Create, their textures are not ours to host. */
export function itemIcon(id: string): string | null {
  const item = shownItem(id)
  if (data.textures[item]) return withBase(data.textures[item])
  const [namespace, path] = item.split(':')
  return namespace === 'minecraft' ? `${VANILLA_ICONS}/${path}.png` : null
}

export const recipeLink = (id: string) => withBase(`/recipes?item=${encodeURIComponent(shownItem(id))}`)

/** H2SO4 with small digits. A number at the start is an isotope, like 235UF6. */
export function formula(text: string): string {
  return text.replace(/(^|\s)(\d+)(?=[A-Z])/g, (match, space, digits, at) => (at === 0 ? [...digits].map((d) => '⁰¹²³⁴⁵⁶⁷⁸⁹'[Number(d)]).join('') : match)).replace(/(?<=[A-Za-z)])\d+/g, (digits) =>
    [...digits].map((d) => '₀₁₂₃₄₅₆₇₈₉'[Number(d)]).join(''),
  )
}

export const number = (value: number) => value.toLocaleString('en-US', { maximumFractionDigits: 2 })
export const percent = (share: number) => `${Math.round(share * 1000) / 10}%`

/** Ticks as seconds, minutes or hours. */
export function duration(ticks: number): string {
  const seconds = ticks / 20
  if (seconds < 120) return `${number(seconds)} s`
  if (seconds < 7200) return `${number(Math.round(seconds / 6) / 10)} min`
  return `${number(Math.round(seconds / 360) / 10)} h`
}

/** Tooltip text of the game, words between underscores are highlighted. */
export function highlight(text: string): string {
  return text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/_([^_]+)_/g, '<strong>$1</strong>')
}

export const recipeById = (id: string) => data.recipes.find((r) => r.id === id)

export const makes = (recipe: Recipe, id: string) => !!recipe.out?.some((s) => s.id === id) || !!recipe.fluidsOut?.some((s) => s.id === id)

export const uses = (recipe: Recipe, id: string) =>
  !!recipe.in?.some((s) => itemsOf(s.id).includes(id)) ||
  !!recipe.fluidsIn?.some((s) => s.id === id) ||
  !!recipe.steps?.some((s) => s.fluid?.id === id || (s.item && itemsOf(s.item).includes(id))) ||
  [recipe.catalyst, recipe.container].some((c) => c && itemsOf(c).includes(id))

const order = Object.keys(STATIONS)
export const byStation = (a: Recipe, b: Recipe) => order.indexOf(a.type) - order.indexOf(b.type)

export const elementById = (id: string) => data.elements.find((e) => e.id === id)

const BIOMES: Record<string, string> = {
  '#minecraft:is_overworld': 'everywhere in the Overworld',
  '#minecraft:is_nether': 'everywhere in the Nether',
  '#c:is_outer_end_island': 'outer End islands',
  '#c:is_desert': 'deserts',
  '#minecraft:is_badlands': 'badlands',
  '#minecraft:is_ocean': 'oceans',
  '#minecraft:is_deep_ocean': 'deep oceans',
  '#minecraft:is_beach': 'beaches',
  '#minecraft:is_savanna': 'savannas',
  '#minecraft:is_jungle': 'jungles',
  '#minecraft:is_mountain': 'mountains',
  '#minecraft:is_hill': 'windswept hills',
  '#minecraft:is_taiga': 'taigas',
  '#minecraft:is_forest': 'forests',
  '#minecraft:is_river': 'rivers',
  '#c:is_plains': 'plains',
  '#c:is_swamp': 'swamps',
  'minecraft:mangrove_swamp': 'mangrove swamps',
  'minecraft:nether_wastes': 'nether wastes',
  'minecraft:basalt_deltas': 'basalt deltas',
  'minecraft:soul_sand_valley': 'soul sand valleys',
}
export const biomeName = (id: string) => BIOMES[id] ?? prettify(id).toLowerCase()
