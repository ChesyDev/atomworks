<script setup lang="ts">
import { computed, ref } from 'vue'
import { data, itemIcon, itemName } from '../atomworks'
import ItemSlot from './ItemSlot.vue'

const BLOCKS: Record<string, string> = { V: 'atomworks:fusion_vessel', G: 'atomworks:fusion_glass', C: 'atomworks:fusion_coil', K: 'atomworks:fusion_controller' }
const TITLES = ['Bottom layer', 'Middle layer', 'Top layer']
const layer = ref(0)
const rows = computed(() => data.fusion[layer.value].map((row) => [...row]))
const count = (cells: string) => Object.entries(BLOCKS).map(([key, id]) => ({ id, count: [...cells].filter((c) => c === key).length }))
const total = count(data.fusion.flat().join(''))
const here = computed(() => count(data.fusion[layer.value].join('')).filter((c) => c.count))
</script>

<template>
  <div class="aw-panel plan">
    <div class="board" role="img" :aria-label="`${TITLES[layer]} of the fusion reactor, seen from above`">
      <template v-for="(row, y) in rows" :key="y">
        <span v-for="(cell, x) in row" :key="x" class="cell" :class="{ free: cell === ' ' }" :title="BLOCKS[cell] ? itemName(BLOCKS[cell]) : cell === ' ' ? 'Has to stay empty' : undefined">
          <img v-if="BLOCKS[cell]" class="pixelated" :src="itemIcon(BLOCKS[cell])!" alt="" />
        </span>
      </template>
    </div>
    <div class="side">
      <div class="layers">
        <button v-for="(title, i) in TITLES" :key="title" type="button" class="aw-chip" :aria-pressed="layer === i" @click="layer = i">{{ title }}</button>
      </div>
      <p>Seen from above. Dotted places are the room for the plasma and have to stay empty.</p>
      <ul>
        <li v-for="b in here" :key="b.id"><ItemSlot :id="b.id" size="sm" label /> <b>{{ b.count }}</b></li>
      </ul>
      <p class="aw-muted">All layers together: {{ total.map((b) => `${b.count} ${itemName(b.id)}`).join(', ') }}.</p>
    </div>
  </div>
</template>

<style scoped>
.plan {
  display: flex;
  flex-wrap: wrap;
  gap: 24px;
}

.board {
  display: grid;
  grid-template-columns: repeat(9, 1fr);
  width: min(100%, 360px);
  aspect-ratio: 1;
}

.cell {
  display: flex;
  align-items: center;
  justify-content: center;
  aspect-ratio: 1;
  min-width: 0;
}

.cell img {
  width: 96%;
  margin: 0;
}

.free {
  margin: 12%;
  border: 2px dotted #e07ad0;
  border-radius: 50%;
}

.side {
  flex: 1 1 240px;
}

.layers {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

ul {
  margin: 0 !important;
  padding: 0 !important;
  list-style: none;
}
</style>
