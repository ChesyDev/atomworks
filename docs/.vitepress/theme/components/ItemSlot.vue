<script setup lang="ts">
import { computed, inject, onMounted, ref, watch } from 'vue'
import { data, formula, isFluid, itemIcon, itemName, itemsOf, number, percent, prettify, recipeLink } from '../atomworks'

const props = withDefaults(
  defineProps<{ id?: string | null; count?: number; amount?: number; chance?: number; label?: boolean; size?: 'sm' | 'md' | 'lg'; lore?: string }>(),
  { id: null, count: 1, label: false, size: 'md' },
)

const name = computed(() => (props.id ? itemName(props.id) : ''))
const fluid = computed(() => (props.id && isFluid(props.id) ? data.fluids[props.id] : null))
const src = computed(() => (props.id && !fluid.value ? itemIcon(props.id) : null))
const lore = computed(() => {
  const lines: string[] = []
  if (!props.id) return lines
  if (props.amount) lines.push(`${number(props.amount)} mB`)
  if (props.chance && props.chance < 1) lines.push(`Chance: ${percent(props.chance)}`)
  if (props.lore) lines.push(props.lore)
  if (props.id.startsWith('minecraft:') || props.id.startsWith('atomworks:') || fluid.value) return lines
  const items = itemsOf(props.id)
  if (items[0]?.startsWith('create:')) lines.push('From Create')
  else if (props.id.startsWith('#') && items.length > 1) lines.push(items.slice(0, 5).map((i) => data.names[i] ?? prettify(i)).join(', ') + (items.length > 5 ? ' and more' : ''))
  return lines
})

// Falls back to initials when an item has no icon or the hosted icon fails to load.
const failed = ref(false)
watch(src, () => (failed.value = false))
const initials = computed(() =>
  name.value
    .split(' ')
    .filter((word) => /^[A-Z]/.test(word))
    .slice(0, 2)
    .map((word) => word[0])
    .join(''),
)
const symbol = computed(() => {
  const text = formula(fluid.value?.formula ?? '')
  return text.length <= 5 ? text : ''
})

// The tooltip floats above the page (teleported to <body>) so tables and scrolling cards don't clip it.
const mounted = ref(false)
onMounted(() => (mounted.value = true))
const tooltip = ref<{ x: number; y: number } | null>(null)
function showTooltip(event: Event) {
  if (!props.id) return
  const rect = (event.currentTarget as HTMLElement).getBoundingClientRect()
  tooltip.value = { x: Math.min(Math.max(rect.left + rect.width / 2, 110), window.innerWidth - 110), y: rect.top }
}
const hideTooltip = () => (tooltip.value = null)

/** The recipe browser changes its own search instead of loading the page again. */
const openItem = inject<((id: string) => void) | null>('openItem', null)
const href = computed(() => (props.id ? recipeLink(props.id) : undefined))
function click(event: MouseEvent) {
  hideTooltip()
  if (openItem && props.id && !event.ctrlKey && !event.metaKey) {
    event.preventDefault()
    event.stopPropagation()
    openItem(itemsOf(props.id)[0])
  }
}
</script>

<template>
  <span class="aw-item" :class="[`size-${size}`]">
    <component
      :is="id ? 'a' : 'span'"
      class="aw-slot"
      :class="{ fluid }"
      :href="href"
      :aria-label="id ? `${name}, show recipes` : undefined"
      @click="click"
      @mouseenter="showTooltip"
      @mouseleave="hideTooltip"
      @focus="showTooltip"
      @blur="hideTooltip"
    >
      <span v-if="fluid" class="aw-fluid" :class="fluid.kind" :style="{ '--fluid': fluid.color }">{{ symbol }}</span>
      <img v-else-if="src && !failed" class="pixelated" :src="src" alt="" loading="lazy" @error="failed = true" />
      <span v-else-if="id" class="aw-initials">{{ initials }}</span>
      <span v-if="count > 1" class="aw-count">{{ count }}</span>
      <span v-if="chance && chance < 1" class="aw-chance">{{ percent(chance) }}</span>
    </component>
    <Teleport v-if="mounted && tooltip" to="body">
      <span class="aw-tooltip" role="tooltip" :style="{ left: `${tooltip.x}px`, top: `${tooltip.y}px` }">
        <span class="aw-tooltip-name">{{ name }}</span>
        <span v-for="line in lore" :key="line" class="aw-tooltip-lore">{{ line }}</span>
        <span class="aw-tooltip-id">{{ id }}</span>
      </span>
    </Teleport>
    <span v-if="label && id" class="aw-label">{{ name }}</span>
  </span>
</template>

<style scoped>
.aw-item {
  --slot: 36px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  vertical-align: middle;
}

.size-sm {
  --slot: 28px;
  gap: 6px;
}

.size-lg {
  --slot: 52px;
  gap: 12px;
}

.aw-slot {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: var(--slot);
  height: var(--slot);
  flex: none;
  background: var(--aw-slot-bg);
  border: 2px solid;
  border-color: var(--aw-slot-dark) var(--aw-slot-light) var(--aw-slot-light) var(--aw-slot-dark);
  text-decoration: none !important;
}

a.aw-slot:hover,
a.aw-slot:focus-visible {
  background: var(--aw-slot-hover);
}

.aw-slot img {
  width: calc(var(--slot) - 4px);
  height: calc(var(--slot) - 4px);
  margin: 0;
}

/* Liquids fill the slot with their color, gases are a lighter haze of it. */
.aw-fluid {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  background: linear-gradient(180deg, color-mix(in srgb, var(--fluid) 78%, #fff), var(--fluid) 45%, color-mix(in srgb, var(--fluid) 80%, #000));
  font: 700 10px/1 var(--vp-font-family-base);
  color: #fff;
  text-shadow: 0 0 2px #000, 0 1px 2px #000, 0 0 3px #000;
}

.aw-fluid.gas {
  background: radial-gradient(circle at 35% 35%, color-mix(in srgb, var(--fluid) 65%, #fff), transparent 60%), color-mix(in srgb, var(--fluid) 75%, #55585f);
}

.size-lg .aw-fluid {
  font-size: 13px;
}

.size-sm .aw-fluid {
  font-size: 8px;
}

.aw-initials {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  background: linear-gradient(160deg, #c99c55, #8d6229);
  font: 700 12px/1 var(--vp-font-family-mono);
  color: #fff;
  text-shadow: 1px 1px 0 #3a2508;
}

.aw-count {
  position: absolute;
  right: 0;
  bottom: -1px;
  font: 700 12px/1 var(--vp-font-family-mono);
  color: #fff;
  text-shadow: 1px 1px 0 #2b2b2b, -1px 0 0 #2b2b2b, 0 -1px 0 #2b2b2b;
}

.aw-chance {
  position: absolute;
  left: 0;
  top: 0;
  font: 700 9px/1 var(--vp-font-family-mono);
  color: #ffe27a;
  text-shadow: 1px 1px 0 #2b2b2b, -1px 0 0 #2b2b2b, 0 -1px 0 #2b2b2b;
}

/* Minecraft's item tooltip: near-black panel with a purple gradient border. */
.aw-tooltip {
  position: fixed;
  z-index: 100;
  display: flex;
  flex-direction: column;
  gap: 2px;
  width: max-content;
  max-width: 280px;
  padding: 5px 8px;
  transform: translate(-50%, calc(-100% - 8px));
  background: rgba(16, 0, 16, 0.94);
  border-radius: 3px;
  box-shadow: 0 0 0 1px rgba(16, 0, 16, 0.94), inset 0 0 0 1px rgba(80, 0, 255, 0.35);
  font: 500 13px/1.35 var(--vp-font-family-base);
  text-align: left;
  pointer-events: none;
}

.aw-tooltip-name {
  color: #fff;
}

.aw-tooltip-lore {
  color: #aaa;
}

.aw-tooltip-id {
  color: #8a8a8a;
  font: 11px/1.3 var(--vp-font-family-mono);
}

.aw-label {
  font-weight: 500;
}
</style>
