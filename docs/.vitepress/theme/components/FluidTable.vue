<script setup lang="ts">
import { computed, ref } from 'vue'
import { data, formula } from '../atomworks'
import ItemSlot from './ItemSlot.vue'

const KINDS: Record<string, string> = { gas: 'Gases', cryo: 'Cold liquids', liquid: 'Liquids', slurry: 'Slurries', metal: 'Metals', molten: 'Molten' }
const HAZARDS: Record<string, { name: string; tone: string }> = {
  toxic: { name: 'Toxic', tone: 'hot' },
  corrosive: { name: 'Corrosive', tone: 'hot' },
  flammable: { name: 'Flammable', tone: 'hot' },
  oxidizer: { name: 'Oxidizer', tone: 'brass' },
  cryogenic: { name: 'Very cold', tone: 'cool' },
  radioactive: { name: 'Radioactive', tone: 'brass' },
}
const kind = ref('')
const query = ref('')
const fluids = Object.entries(data.fluids)
  .filter(([id]) => id.startsWith('atomworks:'))
  .map(([id, fluid]) => ({ id, ...fluid }))
const shown = computed(() => {
  const text = query.value.trim().toLowerCase()
  return fluids.filter((f) => (!kind.value || f.kind === kind.value) && (!text || `${f.name} ${f.formula} ${f.hazards.map((h) => HAZARDS[h].name).join(' ')}`.toLowerCase().includes(text)))
})
</script>

<template>
  <div class="aw-panel">
    <div class="bar">
      <input v-model="query" class="aw-input" type="search" placeholder="Name, formula or hazard" aria-label="Search fluids" />
      <button v-for="(name, id) in KINDS" :key="id" type="button" class="aw-chip" :aria-pressed="kind === id" @click="kind = kind === id ? '' : id">{{ name }}</button>
    </div>
    <div class="list">
      <div v-for="f in shown" :key="f.id" class="fluid">
        <ItemSlot :id="f.id" />
        <div>
          <strong>{{ f.name }}</strong> <small>{{ formula(f.formula) }}</small>
          <div class="hazards">
            <span v-for="h in f.hazards" :key="h" class="aw-chip" :class="HAZARDS[h].tone">{{ HAZARDS[h].name }}</span>
            <span v-if="!f.hazards.length" class="aw-muted">Harmless</span>
          </div>
        </div>
      </div>
    </div>
    <p v-if="!shown.length" class="aw-muted">No fluid fits.</p>
  </div>
</template>

<style scoped>
.bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 14px;
}

.list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(100%, 250px), 1fr));
  gap: 12px 16px;
}

.fluid {
  display: flex;
  gap: 10px;
  font-size: 14px;
  line-height: 1.5;
}

small {
  color: var(--vp-c-text-2);
}

.hazards {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}
</style>
