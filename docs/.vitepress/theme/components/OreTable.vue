<script setup lang="ts">
import { computed, ref } from 'vue'
import { withBase } from 'vitepress'
import { biomeName, data, elementById, formula, type Mineral } from '../atomworks'
import ItemSlot from './ItemSlot.vue'

const HOSTS = { overworld: 'Overworld', nether: 'Nether', end: 'End', ocean: 'Sea floor' }
const host = ref('')
const query = ref('')
const shown = computed(() =>
  data.minerals.filter((m) => {
    const text = query.value.trim().toLowerCase()
    const names = [m.name, ...m.contains.map((id) => elementById(id)!.name), ...m.biomes.map(biomeName)].join(' ').toLowerCase()
    return (!host.value || m.host === host.value) && (!text || names.includes(text))
  }),
)

const capital = (text: string) => text.charAt(0).toUpperCase() + text.slice(1)
const amount = (m: Mineral) => {
  if (m.host === 'ocean') return `A field of nodules in one of ${m.oneIn} chunks`
  return `Veins of up to ${m.size}, ${m.oneIn ? `one in ${m.oneIn} chunks` : `${m.perChunk} per chunk`}`
}
const height = (m: Mineral) => {
  if (m.min === undefined) return ''
  const best = m.curve === 'trapezoid' ? `, most at ${Math.round((m.min + m.max!) / 2)}` : ''
  return `Height ${Math.max(m.min, m.host === 'overworld' ? -64 : 0)} to ${m.max}${best}`
}
</script>

<template>
  <div class="aw-ores">
    <div class="bar">
      <input v-model="query" class="aw-input" type="search" placeholder="Mineral, element or biome" aria-label="Search minerals" />
      <button v-for="(name, id) in HOSTS" :key="id" type="button" class="aw-chip" :aria-pressed="host === id" @click="host = host === id ? '' : id">{{ name }}</button>
    </div>
    <div class="list">
      <article v-for="m in shown" :key="m.id">
        <div class="icons">
          <ItemSlot :id="m.item" size="lg" />
          <ItemSlot v-for="block in m.blocks" :id="block" :key="block" size="sm" />
        </div>
        <div class="text">
          <h3>{{ m.name }} <small>{{ formula(m.formula) }}</small></h3>
          <p>
            <a v-for="id in m.contains" :key="id" class="aw-chip brass" :href="withBase(`/elements/${id}`)">{{ elementById(id)!.name }}</a>
          </p>
          <p>{{ capital(m.biomes.map(biomeName).join(', ')) }}</p>
          <p class="aw-muted">{{ [height(m), amount(m)].filter(Boolean).join('. ') }}.<template v-if="m.hidden"> Rarely open to caves.</template></p>
        </div>
      </article>
    </div>
    <p v-if="!shown.length" class="aw-muted">No mineral fits.</p>
  </div>
</template>

<style scoped>
.aw-ores {
  margin: 20px 0;
}

.bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 14px;
}

.list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(100%, 320px), 1fr));
  gap: 12px;
}

article {
  display: flex;
  gap: 14px;
  padding: 12px 14px;
  border: 1px solid var(--vp-c-divider);
  border-radius: 10px;
  background: var(--vp-c-bg-soft);
}

.icons {
  display: grid;
  grid-template-columns: repeat(2, 28px);
  align-content: start;
  gap: 4px;
}

.icons > :first-child {
  grid-column: 1 / 3;
}

h3 {
  margin: 0 0 4px !important;
  font-size: 16px !important;
  line-height: 1.4 !important;
}

h3 small {
  font-size: 12px;
  font-weight: 400;
  color: var(--vp-c-text-2);
}

.text p {
  margin: 2px 0 !important;
  font-size: 14px;
  line-height: 1.5 !important;
}

.text p:first-of-type {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.text a {
  text-decoration: none !important;
}
</style>
