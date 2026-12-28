<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, provide, ref } from 'vue'
import { STATIONS, byStation, data, itemName, makes, uses } from '../atomworks'
import ItemSlot from './ItemSlot.vue'
import RecipeList from './RecipeList.vue'

const query = ref('')
const item = ref('')
const type = ref('reacting')

const counts = computed(() => {
  const result: Record<string, number> = {}
  for (const r of data.recipes) result[r.type] = (result[r.type] ?? 0) + 1
  return result
})
const types = computed(() => Object.keys(STATIONS).filter((t) => counts.value[t]))

/** Everything that appears in a recipe can be looked up. */
const known = [...new Set([...Object.keys(data.names), ...Object.keys(data.fluids), ...data.recipes.flatMap((r) => (r.out ?? []).map((s) => s.id))])]
  .map((id) => ({ id, name: itemName(id), text: itemName(id).toLowerCase() }))
  .sort((a, b) => a.name.length - b.name.length || a.name.localeCompare(b.name))
const matches = computed(() => {
  const text = query.value.trim().toLowerCase()
  return text ? known.filter((k) => k.text.includes(text)).slice(0, 24) : []
})

const making = computed(() => data.recipes.filter((r) => makes(r, item.value)).sort(byStation))
const using = computed(() => data.recipes.filter((r) => uses(r, item.value)).sort(byStation))

/** The item is part of the address, so a lookup can be shared and the back button works. */
function read() {
  item.value = new URLSearchParams(window.location.search).get('item') ?? ''
}
function open(id: string) {
  const url = new URL(window.location.href)
  if (id) url.searchParams.set('item', id)
  else url.searchParams.delete('item')
  window.history.pushState(null, '', url)
  item.value = id
  query.value = ''
  window.scrollTo({ top: 0 })
}
provide('openItem', open)
onMounted(() => {
  read()
  window.addEventListener('popstate', read)
})
onBeforeUnmount(() => window.removeEventListener('popstate', read))
</script>

<template>
  <div class="aw-browser">
    <input v-model="query" class="aw-input find" type="search" placeholder="Look up an item or a fluid, for example titanium" aria-label="Look up an item or a fluid" />
    <div v-if="matches.length" class="matches">
      <button v-for="match in matches" :key="match.id" type="button" class="match" @click="open(match.id)">
        <ItemSlot :id="match.id" size="sm" />
        {{ match.name }}
      </button>
    </div>
    <p v-else-if="query.trim()" class="aw-muted">Nothing found.</p>

    <template v-if="item">
      <div class="item">
        <ItemSlot :id="item" size="lg" />
        <strong>{{ itemName(item) }}</strong>
        <button type="button" class="aw-button" @click="open('')">All recipes</button>
      </div>
      <h2 id="made-by">How to make it</h2>
      <RecipeList v-if="making.length" :recipes="making" />
      <p v-else class="aw-muted">No recipe of Atomworks makes this. Minerals come from ores, air and other gases from the Atmospheric Intake.</p>
      <h2 id="used-for">What it is used for</h2>
      <RecipeList v-if="using.length" :recipes="using" />
      <p v-else class="aw-muted">No recipe uses it.</p>
    </template>
    <template v-else>
      <div class="types">
        <button v-for="t in types" :key="t" type="button" class="aw-chip" :aria-pressed="t === type" @click="type = t">{{ STATIONS[t].name }} {{ counts[t] }}</button>
      </div>
      <RecipeList :type="type" />
    </template>
  </div>
</template>

<style scoped>
.find {
  width: 100%;
  padding: 10px 14px;
  font-size: 16px;
}

.matches {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(100%, 210px), 1fr));
  gap: 4px;
  margin-top: 8px;
}

.match {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 8px;
  border-radius: 8px;
  text-align: left;
  font-size: 14px;
}

.match:hover {
  background: var(--vp-c-default-soft);
}

.item {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  margin-top: 24px;
  font-size: 20px;
}

.types {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 20px;
}
</style>
