<script setup lang="ts">
import { computed } from 'vue'
import { withBase } from 'vitepress'
import { STATIONS, duration, itemName, number, percent, prettify, recipeById, type Recipe, type Stack } from '../atomworks'
import FlowArrow from './FlowArrow.vue'
import ItemSlot from './ItemSlot.vue'

/** Any recipe of the mod, by id such as "reacting/ammonia" or as an object. */
const props = defineProps<{ id?: string; recipe?: Recipe }>()

const shown = computed(() => props.recipe ?? recipeById(props.id ?? ''))
const type = computed(() => shown.value?.type ?? '')
const station = computed(() => STATIONS[type.value] ?? { name: prettify(type.value), icon: '' })

/** Side or tray where a fluid leaves the machine. */
function port(index: number): string {
  if (type.value === 'distillation') return `Tray ${index + 1}`
  if (type.value === 'electrolysis') return index === 0 ? 'Left' : 'Right'
  return ''
}

const TIME_NOTES: Record<string, string> = {
  irradiation: 'at full flux',
  fission: 'at full flux',
  breeding: 'at full flux',
  fuel_cooling: 'under water',
  decay: 'life',
  collision: 'to build up the beam',
  turbine_fuel: 'for this amount',
}
const notes = computed(() => {
  const r = shown.value
  if (!r) return []
  const list: { text: string; tone?: string }[] = []
  if (r.time) {
    const cooking = type.value === 'smelting' || type.value === 'blasting'
    const machine = ['reacting', 'arc_smelting', 'electrolysis', 'centrifuging', 'distillation', 'liquefaction', 'crystal_growing', 'laser_etching', 'condensing'].includes(type.value)
    // Create counts the work of its own machines differently, so there is no honest time to show for them.
    if (cooking || machine || TIME_NOTES[type.value] || type.value === 'fusion') list.push({ text: `${duration(r.time)}${machine ? ' at 64 RPM' : TIME_NOTES[type.value] ? ` ${TIME_NOTES[type.value]}` : ''}` })
  }
  if (r.heat) list.push({ text: r.heat === 'superheated' ? 'Super-heated' : 'Heated', tone: 'hot' })
  if (r.minSpeed) list.push({ text: type.value === 'fusion' ? `Start with ${r.minSpeed} RPM` : `At least ${r.minSpeed} RPM`, tone: 'cool' })
  if (r.energy) {
    if (type.value === 'collision') list.push({ text: `Beam of ${r.energy} MeV`, tone: 'cool' })
    else if (type.value === 'fission') list.push({ text: `Heat ${r.energy}`, tone: 'hot' })
    else list.push({ text: `${number(r.energy)} su`, tone: 'brass' })
  }
  if (r.speed) list.push({ text: `${r.speed} RPM`, tone: 'brass' })
  return list
})

const STEP_VERBS: Record<string, string> = { deploying: 'Deploy', filling: 'Fill with', pressing: 'Press', cutting: 'Saw' }

/** Everything by name, for touch screens and for the items of Create, which have no picture here. */
const amount = (stack: Stack) => `${stack.count > 1 ? `${stack.count} ` : ''}${itemName(stack.id)}${stack.chance && stack.chance < 1 ? ` ${percent(stack.chance)}` : ''}`
const needs = computed(() => {
  const r = shown.value
  return [...(r?.in ?? []).map(amount), ...(r?.fluidsIn ?? []).map((f) => itemName(f.id)), ...(r?.catalyst ? [itemName(r.catalyst)] : []), ...(r?.container ? [itemName(r.container)] : [])].join(', ')
})
const gives = computed(() => [...(shown.value?.out ?? []).map(amount), ...(shown.value?.fluidsOut ?? []).map((f) => itemName(f.id))].join(', '))
</script>

<template>
  <div v-if="shown" class="aw-recipe">
    <div class="head">
      <component :is="station.page ? 'a' : 'span'" class="station" :href="station.page && withBase(station.page)">{{ station.name }}</component>
      <span v-for="note in notes" :key="note.text" class="aw-chip" :class="note.tone">{{ note.text }}</span>
    </div>
    <div class="flow">
      <div v-if="shown.grid" class="grid" :style="{ '--columns': shown.grid[0].length }">
        <template v-for="(row, y) in shown.grid" :key="y">
          <ItemSlot v-for="(cell, x) in row" :id="cell" :key="x" />
        </template>
      </div>
      <div v-else class="slots">
        <ItemSlot v-for="stack in shown.in" :id="stack.id" :key="stack.id" :count="stack.count" />
        <span v-for="fluid in shown.fluidsIn" :key="fluid.id" class="port">
          <ItemSlot :id="fluid.id" :amount="fluid.amount" />
          <small>{{ number(fluid.amount) }}</small>
        </span>
      </div>
      <span v-if="shown.catalyst" class="port extra">
        <ItemSlot :id="shown.catalyst" :lore="type === 'laser_etching' ? 'Lens, is not used up' : 'Catalyst, is not used up'" />
        <small>{{ type === 'laser_etching' ? 'Lens' : 'Catalyst' }}</small>
      </span>
      <span v-if="shown.container" class="port extra">
        <ItemSlot :id="shown.container" lore="Only used up when it catches an atom" />
        <small>Trap</small>
      </span>
      <FlowArrow />
      <div class="slots">
        <template v-for="stack in shown.out" :key="`${stack.id}${stack.chance}`">
          <ItemSlot :id="stack.id" :count="stack.count" :chance="stack.chance" />
        </template>
        <span v-for="(fluid, i) in shown.fluidsOut" :key="fluid.id" class="port">
          <ItemSlot :id="fluid.id" :amount="fluid.amount" :lore="port(i)" />
          <small>{{ number(fluid.amount) }}</small>
          <small v-if="port(i)" class="where">{{ port(i) }}</small>
        </span>
      </div>
    </div>
    <ol v-if="shown.steps" class="steps">
      <li v-for="(step, i) in shown.steps" :key="i">
        {{ STEP_VERBS[step.type] ?? prettify(step.type) }}
        <ItemSlot v-if="step.item" :id="step.item" size="sm" label />
        <ItemSlot v-if="step.fluid" :id="step.fluid.id" :amount="step.fluid.amount" size="sm" label />
        <span v-if="step.fluid" class="aw-muted extra-text">{{ step.fluid.amount }} mB</span>
        <span v-if="step.keep" class="aw-muted extra-text">not used up</span>
      </li>
      <li v-if="(shown.loops ?? 1) > 1" class="again">Do all steps {{ shown.loops }} times.</li>
    </ol>
    <p class="note"><b>Needs</b> {{ needs }}</p>
    <p v-if="gives" class="note"><b>Gives</b> {{ gives }}</p>
  </div>
  <p v-else class="aw-muted">Recipe {{ id }} not found.</p>
</template>

<style scoped>
.aw-recipe {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
  margin: 12px 0;
  padding: 12px 14px;
  border: 1px solid var(--vp-c-divider);
  border-radius: 10px;
  background: var(--vp-c-bg-soft);
}

.aw-recipes > .aw-recipe {
  margin: 0;
}

.head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 6px;
}

.station {
  margin-right: 4px;
  font-size: 13px;
  font-weight: 600;
  color: var(--vp-c-text-1);
  text-decoration: none !important;
}

a.station:hover {
  color: var(--vp-c-brand-1);
}

.flow {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px 12px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(var(--columns), 36px);
}

.slots {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  gap: 4px;
}

.port {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
}

.port small {
  font: 600 10px/1.35 var(--vp-font-family-mono);
  color: var(--vp-c-text-2);
}

.port .where {
  font-family: var(--vp-font-family-base);
  color: var(--aw-accent);
}

.extra {
  padding-left: 8px;
  border-left: 2px dotted var(--vp-c-divider);
}

.steps {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin: 0 !important;
  padding-left: 22px !important;
  font-size: 14px;
}

.steps li {
  margin: 0 !important;
}

.again {
  list-style: none;
  color: var(--vp-c-text-2);
}

.extra-text {
  margin-left: 8px;
}

.note b {
  display: inline-block;
  min-width: 40px;
  font-weight: 600;
  color: var(--vp-c-text-1);
}

.note {
  margin: 0 !important;
  font-size: 12px;
  line-height: 1.5 !important;
  color: var(--vp-c-text-2);
}

.note + .note {
  margin-top: -6px !important;
}
</style>
