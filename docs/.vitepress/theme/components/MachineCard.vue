<script setup lang="ts">
import { computed } from 'vue'
import { data, highlight, itemName, number } from '../atomworks'
import ItemSlot from './ItemSlot.vue'

/** Profile of a machine: the text of its tooltip in the game and its numbers. */
const props = defineProps<{ id: string; tank?: string; facts?: string[] }>()
const item = computed(() => `atomworks:${props.id}`)
const tooltip = computed(() => data.tooltips[item.value])
const stress = computed(() => data.stress[props.id])
</script>

<template>
  <div class="aw-machine">
    <ItemSlot :id="item" size="lg" class="picture" />
    <div class="text">
      <div class="name">{{ itemName(item) }}</div>
      <p v-if="tooltip?.summary" v-html="highlight(tooltip.summary)" />
      <div class="chips">
        <span v-if="stress" class="aw-chip brass">Stress: {{ stress }}x RPM, {{ number(stress * 64) }} su at 64 RPM</span>
        <span v-if="tank" class="aw-chip cool">{{ tank }}</span>
        <span v-for="fact in facts" :key="fact" class="aw-chip">{{ fact }}</span>
      </div>
      <dl v-if="tooltip?.details.length">
        <template v-for="detail in tooltip.details" :key="detail.condition">
          <dt>{{ detail.condition }}</dt>
          <dd v-html="highlight(detail.behaviour ?? '')" />
        </template>
      </dl>
    </div>
  </div>
</template>

<style scoped>
.aw-machine {
  display: flex;
  gap: 18px;
  margin: 20px 0;
  padding: 18px;
  border: 1px solid var(--vp-c-divider);
  border-radius: 12px;
  background: var(--vp-c-bg-soft);
}

.picture {
  --slot: 88px !important;
  align-self: flex-start;
}

.text {
  min-width: 0;
}

.name {
  font-size: 18px;
  font-weight: 600;
}

.text p {
  margin: 4px 0 10px !important;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

dl {
  margin: 12px 0 0;
  font-size: 14px;
}

dt {
  margin-top: 6px;
  font-weight: 500;
  color: var(--vp-c-text-2);
}

dd {
  margin: 0;
}

@media (max-width: 640px) {
  .aw-machine {
    flex-direction: column;
  }
}
</style>
