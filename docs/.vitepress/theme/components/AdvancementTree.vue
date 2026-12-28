<script setup lang="ts">
import { computed } from 'vue'
import { data, type Advancement } from '../atomworks'
import ItemSlot from './ItemSlot.vue'

interface Node {
  advancement: Advancement
  /** Only branches indent, so a long single chain reads as one timeline instead of a staircase. */
  depth: number
}

/** Depth-first order so each advancement appears under its parent. */
const nodes = computed<Node[]>(() => {
  const children = new Map<string | null, Advancement[]>()
  const ids = new Set(data.advancements.map((a) => a.id))
  for (const advancement of data.advancements) {
    const parent = advancement.parent && ids.has(advancement.parent) ? advancement.parent : null
    children.set(parent, [...(children.get(parent) ?? []), advancement])
  }
  const result: Node[] = []
  const visit = (parent: string | null, depth: number) => {
    const siblings = children.get(parent) ?? []
    siblings.forEach((advancement, index) => {
      const branchDepth = depth + (siblings.length > 1 && index > 0 ? 1 : 0)
      result.push({ advancement, depth: branchDepth })
      visit(advancement.id, branchDepth)
    })
  }
  visit(null, 0)
  return result
})
</script>

<template>
  <ol class="aw-advancements">
    <li v-for="{ advancement, depth } in nodes" :key="advancement.id" :style="{ '--depth': depth }">
      <span class="icon" :class="advancement.frame"><ItemSlot :id="advancement.icon" /></span>
      <div>
        <div class="title">
          {{ advancement.title }}
          <span v-if="advancement.frame !== 'task'" class="aw-chip" :class="advancement.frame === 'goal' ? 'brass' : 'cool'">{{ advancement.frame }}</span>
        </div>
        <div class="description">{{ advancement.description }}</div>
      </div>
    </li>
  </ol>
</template>

<style scoped>
.aw-advancements {
  --step: 22px;
  list-style: none;
  margin: 16px 0;
  padding: 0 !important;
}

.aw-advancements li {
  position: relative;
  display: flex;
  gap: 14px;
  align-items: center;
  margin: 0 !important;
  padding: 7px 0 7px calc(var(--depth) * var(--step));
}

/* The connecting line between icons. */
.aw-advancements li::before {
  content: '';
  position: absolute;
  left: calc(var(--depth) * var(--step) + 19px);
  top: 0;
  bottom: 0;
  width: 2px;
  background: var(--vp-c-divider);
}

.icon {
  position: relative;
  z-index: 1;
  padding: 2px;
  border-radius: 6px;
  background: var(--vp-c-bg);
}

.icon.goal {
  box-shadow: 0 0 0 2px var(--vp-c-brand-3);
}

.icon.challenge {
  box-shadow: 0 0 0 2px var(--aw-accent);
}

.title {
  font-weight: 600;
}

.description {
  font-size: 14px;
  color: var(--vp-c-text-2);
}

@media (max-width: 640px) {
  .aw-advancements {
    --step: 10px;
  }
}
</style>
