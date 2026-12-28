<script setup lang="ts">
import { computed, ref } from 'vue'
import { withBase } from 'vitepress'
import { data, type Element } from '../atomworks'

const query = ref('')
const category = ref('')
const pointed = ref<Element | null>(null)

const matches = (e: Element) => {
  const text = query.value.trim().toLowerCase()
  return (!category.value || e.category === category.value) && (!text || e.name.toLowerCase().includes(text) || e.symbol.toLowerCase() === text || String(e.number) === text)
}
const color = (e: Element) => data.categories[e.category].color
const found = computed(() => data.elements.filter(matches).length)
</script>

<template>
  <div class="aw-periodic">
    <div class="bar">
      <input v-model="query" class="aw-input" type="search" placeholder="Name, symbol or number" aria-label="Find an element" />
      <span>{{ found }} of 118</span>
    </div>
    <div class="scroll">
      <div class="table">
        <div class="card" aria-hidden="true">
          <template v-if="pointed">
            <span class="big" :style="{ '--color': color(pointed) }">{{ pointed.symbol }}</span>
            <span class="about">
              <strong>{{ pointed.number }} {{ pointed.name }}</strong>
              <span :style="{ color: color(pointed) }">{{ data.categories[pointed.category].name }}</span>
              <span class="fact">{{ pointed.fact }}</span>
            </span>
          </template>
          <span v-else class="fact">Point at an element to look at it, click it to open its page.</span>
        </div>
        <a
          v-for="e in data.elements"
          :key="e.id"
          class="tile"
          :class="{ dim: !matches(e) }"
          :href="withBase(`/elements/${e.id}`)"
          :aria-label="e.name"
          :style="{ '--color': color(e), gridColumn: e.column, gridRow: e.row }"
          @mouseenter="pointed = e"
          @focus="pointed = e"
        >
          <small>{{ e.number }}</small>
          <b>{{ e.symbol }}</b>
        </a>
        <span class="range" style="grid-column: 3; grid-row: 6">57 to 71</span>
        <span class="range" style="grid-column: 3; grid-row: 7">89 to 103</span>
      </div>
    </div>
    <div class="legend">
      <button v-for="(c, id) in data.categories" :key="id" type="button" :aria-pressed="category === id" @click="category = category === id ? '' : String(id)">
        <i :style="{ background: c.color }" />
        {{ c.name }}
      </button>
    </div>
  </div>
</template>

<style scoped>
/* Colors and the dark board are those of the handbook in the game, in both themes of the wiki. */
.aw-periodic {
  margin: 20px 0;
  padding: 14px;
  border: 3px solid #b98a45;
  border-radius: 8px;
  background: #151922;
  color: #edf1ec;
}

.bar {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 12px;
  font-size: 13px;
  color: #a3aebb;
}

.bar input {
  flex: 1 1 auto;
  min-width: 0;
  max-width: 260px;
  border-color: #343a49;
  background: #0d1016;
  color: #edf1ec;
}

.scroll {
  overflow-x: auto;
}

.table {
  display: grid;
  grid-template-columns: repeat(18, minmax(34px, 1fr));
  grid-template-rows: repeat(7, auto) 10px repeat(2, auto);
  gap: 3px;
  min-width: 660px;
}

.tile {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  aspect-ratio: 1;
  padding: 2px 4px 3px;
  border: 1px solid color-mix(in srgb, var(--color) 45%, #1e222d);
  background: color-mix(in srgb, var(--color) 17%, #1a1e28);
  color: var(--color) !important;
  line-height: 1;
  text-decoration: none !important;
}

.tile:hover,
.tile:focus-visible {
  outline: 2px solid #fff;
  background: color-mix(in srgb, var(--color) 34%, #1a1e28);
}

.tile small {
  font-size: 9px;
  opacity: 0.75;
}

.tile b {
  align-self: center;
  font-size: clamp(13px, 1.5vw, 17px);
  font-weight: 700;
}

.tile.dim {
  opacity: 0.16;
}

.range {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 9px;
  text-align: center;
  line-height: 1.2;
  color: #a3aebb;
}

.card {
  grid-column: 3 / 13;
  grid-row: 1 / 4;
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
  margin: 0 12px 6px;
  padding: 8px 14px;
  border: 1px solid #343a49;
  background: #0f1219;
}

.big {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
  width: 68px;
  height: 68px;
  border: 1px solid var(--color);
  background: color-mix(in srgb, var(--color) 20%, #1a1e28);
  color: var(--color);
  font-size: 30px;
  font-weight: 700;
}

.about {
  display: flex;
  flex-direction: column;
  min-width: 0;
  font-size: 13px;
  line-height: 1.35;
}

.about strong {
  font-size: 15px;
}

.fact {
  font-size: 12px;
  color: #a3aebb;
}

.legend {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 14px;
  margin-top: 12px;
}

.legend button {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #a3aebb;
}

.legend button:hover,
.legend button[aria-pressed='true'] {
  color: #fff;
}

.legend button[aria-pressed='true'] {
  text-decoration: underline;
}

.legend i {
  width: 11px;
  height: 11px;
  border-radius: 50%;
}
</style>
