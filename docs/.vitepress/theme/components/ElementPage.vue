<script setup lang="ts">
import { computed } from 'vue'
import { withBase } from 'vitepress'
import { byStation, data, elementById, itemsOf, number, type Recipe } from '../atomworks'
import ItemSlot from './ItemSlot.vue'
import RecipeList from './RecipeList.vue'

const props = defineProps<{ id: string }>()
const e = computed(() => elementById(props.id)!)
const category = computed(() => data.categories[e.value.category])
const forms = computed(() => [...e.value.samples, ...e.value.fluids])
const minerals = computed(() => data.minerals.filter((m) => m.contains.includes(e.value.id)))
const next = computed(() => data.elements[e.value.number % 118])
const previous = computed(() => data.elements[(e.value.number + 116) % 118])

const RADIATION = [
  'Not radioactive',
  'Weak radiation, safe for a while',
  'Radioactive, do not carry it for long',
  'Strong radiation, wear a suit',
  'Deadly radiation, wear a full suit',
]
const UNITS: Record<string, string> = { Gy: 'billion years', My: 'million years', ky: 'thousand years', y: 'years', d: 'days', h: 'hours', min: 'minutes', m: 'minutes', s: 'seconds', ms: 'milliseconds' }
const halfLife = computed(() => {
  const [value, unit] = (e.value.halfLife ?? '').split(' ')
  return value ? `${value} ${UNITS[unit] ?? unit ?? ''}` : 'Stable'
})
const temperature = (kelvin: number | null) => (kelvin == null ? 'Unknown' : `${number(Math.round(kelvin - 273.15))} °C`)

/** Shaping recipes only turn one form into another, the handbook leaves them out too. */
const SHAPING = ['crafting_shaped', 'crafting_shapeless', 'smelting', 'blasting', 'pressing']
const takes = (r: Recipe) => [...(r.in ?? []).flatMap((s) => itemsOf(s.id)), ...(r.fluidsIn ?? []).map((s) => s.id), ...(r.steps ?? []).flatMap((s) => (s.item ? itemsOf(s.item) : s.fluid ? [s.fluid.id] : []))].some((id) => forms.value.includes(id))
const gives = (r: Recipe) => [...(r.out ?? []), ...(r.fluidsOut ?? [])].some((s) => forms.value.includes(s.id))
const sources = computed(() => data.recipes.filter((r) => gives(r) && !takes(r)).sort(byStation))
const refining = computed(() => data.recipes.filter((r) => gives(r) && takes(r) && !SHAPING.includes(r.type) && r.type !== 'crushing').sort(byStation))
const uses = computed(() =>
  data.recipes.filter((r) => !gives(r) && (takes(r) || (r.catalyst && itemsOf(r.catalyst).some((id) => forms.value.includes(id))))).sort(byStation),
)
</script>

<template>
  <div class="aw-element" :style="{ '--color': category.color }">
    <div class="tile">
      <span class="top"><span>{{ e.number }}</span><span>{{ number(e.mass) }}</span></span>
      <b>{{ e.symbol }}</b>
      <span>{{ e.name }}</span>
    </div>
    <div class="facts">
      <dl>
        <dt>Group</dt>
        <dd>{{ category.name }}</dd>
        <dt>State</dt>
        <dd>{{ e.state.charAt(0).toUpperCase() + e.state.slice(1) }}</dd>
        <dt>Melts at</dt>
        <dd>{{ temperature(e.melting) }}</dd>
        <dt>Boils at</dt>
        <dd>{{ temperature(e.boiling) }}</dd>
        <dt>Half life</dt>
        <dd>{{ halfLife }}</dd>
        <dt>Radiation</dt>
        <dd>{{ RADIATION[e.radioactivity] }}</dd>
      </dl>
      <div class="forms">
        <ItemSlot v-for="form in forms" :id="form" :key="form" />
      </div>
    </div>
  </div>

  <h2 id="where-to-get-it" tabindex="-1">Where to get it</h2>
  <p v-if="minerals.length">
    Hides in
    <template v-for="(m, i) in minerals" :key="m.id">
      <template v-if="i">, </template>
      <ItemSlot :id="m.item" size="sm" label />
    </template>. See <a :href="withBase('/guide/ores')">ores and minerals</a> for the places.
  </p>
  <p v-if="e.kind === 'existing'">Minecraft or Create already have this metal, Atomworks adds the dust and more ways to get it.</p>
  <RecipeList v-if="sources.length" :recipes="sources" :page="8" />
  <p v-else-if="!minerals.length && e.kind !== 'existing'" class="aw-muted">No recipe makes this element from something else.</p>

  <template v-if="refining.length">
    <h2 id="refining" tabindex="-1">Refining</h2>
    <p>These recipes need a form of {{ e.name }} and give another one, or give a part of it back.</p>
    <RecipeList :recipes="refining" :page="6" />
  </template>

  <h2 id="used-for" tabindex="-1">Used for</h2>
  <RecipeList v-if="uses.length" :recipes="uses" :page="8" />
  <p v-else>No recipe uses it. Put a sample into an Element Display, you need it for the full wall.</p>

  <nav class="turn" aria-label="Neighbouring elements">
    <a :href="withBase(`/elements/${previous.id}`)">{{ previous.number }} {{ previous.name }}</a>
    <a :href="withBase('/elements/')">Periodic table</a>
    <a :href="withBase(`/elements/${next.id}`)">{{ next.number }} {{ next.name }}</a>
  </nav>
</template>

<style scoped>
.aw-element {
  display: flex;
  flex-wrap: wrap;
  gap: 24px;
  margin: 20px 0;
}

.tile {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: space-between;
  width: 168px;
  height: 168px;
  padding: 10px 14px;
  border: 2px solid var(--color);
  background: color-mix(in srgb, var(--color) 18%, #171b24);
  color: var(--color);
  line-height: 1.2;
}

.tile b {
  font-size: 64px;
  line-height: 1;
}

.top {
  display: flex;
  justify-content: space-between;
  width: 100%;
  font: 600 13px/1 var(--vp-font-family-mono);
}

.facts {
  flex: 1 1 280px;
}

dl {
  display: grid;
  grid-template-columns: max-content 1fr;
  gap: 1px 16px;
  margin: 0;
  font-size: 14px;
}

dt {
  color: var(--vp-c-text-2);
}

dd {
  margin: 0;
}

.forms {
  display: flex;
  flex-wrap: wrap;
  margin-top: 12px;
}

.turn {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-top: 40px;
  padding-top: 16px;
  border-top: 1px solid var(--vp-c-divider);
  font-size: 14px;
}
</style>
