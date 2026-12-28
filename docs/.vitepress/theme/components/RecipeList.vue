<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { byStation, data, itemName, itemsOf, type Recipe } from '../atomworks'
import RecipeCard from './RecipeCard.vue'

/** All recipes of one or more types, or a given list, with a search field when there are many. */
const props = withDefaults(defineProps<{ type?: string | string[]; recipes?: Recipe[]; page?: number; search?: boolean }>(), { page: 12, search: true })

const all = computed(() => {
  if (props.recipes) return props.recipes
  const types = [props.type ?? []].flat()
  return data.recipes.filter((r) => types.includes(r.type)).sort(byStation)
})

const text = (recipe: Recipe) =>
  [recipe.id, ...[...(recipe.in ?? []), ...(recipe.out ?? []), ...(recipe.fluidsIn ?? []), ...(recipe.fluidsOut ?? [])].map((s) => itemName(s.id)), ...(recipe.catalyst ? itemsOf(recipe.catalyst).map(itemName) : [])]
    .join(' ')
    .toLowerCase()

const query = ref('')
const limit = ref(props.page)
const found = computed(() => {
  const words = query.value.toLowerCase().split(/\s+/).filter(Boolean)
  return words.length ? all.value.filter((r) => words.every((word) => text(r).includes(word))) : all.value
})
watch([query, all], () => (limit.value = props.page))
</script>

<template>
  <div class="aw-list">
    <div v-if="search && all.length > page" class="bar">
      <input v-model="query" class="aw-input" type="search" placeholder="Search these recipes" aria-label="Search these recipes" />
      <span class="aw-muted">{{ found.length }} recipes</span>
    </div>
    <div class="aw-recipes">
      <RecipeCard v-for="recipe in found.slice(0, limit)" :key="recipe.id" :recipe="recipe" />
    </div>
    <p v-if="!found.length" class="aw-muted">No recipe fits.</p>
    <button v-if="found.length > limit" class="aw-button" type="button" @click="limit += page * 2">Show more, {{ found.length - limit }} left</button>
  </div>
</template>

<style scoped>
.aw-list {
  margin: 16px 0;
}

.bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}

.bar input {
  flex: 1 1 200px;
  max-width: 320px;
}
</style>
