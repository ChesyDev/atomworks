<script setup lang="ts">
import { computed, ref } from 'vue'
import { data, duration, elementById, itemName, number, percent, type Recipe } from '../atomworks'
import ItemSlot from './ItemSlot.vue'

/** Turbine fuels, isotopes of the radioisotope generator, or the collisions of the accelerator. Click a heading to sort. */
const props = defineProps<{ type: 'turbine_fuel' | 'decay' | 'collision' }>()

interface Column {
  title: string
  value: (r: Recipe) => number
  text: (r: Recipe) => string
}
const perSecond = (r: Recipe) => (r.fluidsIn![0].amount * 20) / r.time!
const atomic = (r: Recipe) => {
  const id = r.out![0].id.replace('atomworks:', '').replace(/_(ion_trap|dust|ingot)$/, '')
  return elementById(id)?.number ?? 0
}
const COLUMNS: Record<string, Column[]> = {
  turbine_fuel: [
    { title: 'Stress', value: (r) => r.energy!, text: (r) => `${number(r.energy!)} su` },
    { title: 'Speed', value: (r) => r.speed!, text: (r) => `${r.speed} RPM` },
    { title: 'Uses', value: perSecond, text: (r) => `${number(perSecond(r))} mB/s` },
  ],
  decay: [
    { title: 'Stress', value: (r) => r.energy!, text: (r) => `${number(r.energy!)} su` },
    { title: 'Speed', value: (r) => r.speed!, text: (r) => `${r.speed} RPM` },
    { title: 'Lasts', value: (r) => r.time!, text: (r) => duration(r.time!) },
  ],
  collision: [
    { title: 'Number', value: atomic, text: (r) => String(atomic(r)) },
    { title: 'Beam', value: (r) => r.energy!, text: (r) => `${r.energy} MeV` },
    { title: 'Chance', value: (r) => r.out![0].chance ?? 1, text: (r) => percent(r.out![0].chance ?? 1) },
  ],
}
const HEADINGS = { turbine_fuel: ['Fuel', 'Exhaust'], decay: ['Isotope', 'Becomes'], collision: ['Target and projectile', 'Product'] }
const columns = computed(() => COLUMNS[props.type])
const sort = ref(props.type === 'collision' ? 1 : 0)
const down = ref(props.type !== 'collision')
const rows = computed(() => {
  const { value } = columns.value[sort.value]
  return data.recipes.filter((r) => r.type === props.type).sort((a, b) => (value(a) - value(b)) * (down.value ? -1 : 1))
})
function by(index: number) {
  if (sort.value === index) down.value = !down.value
  else {
    sort.value = index
    down.value = true
  }
}
</script>

<template>
  <table class="aw-table">
    <thead>
      <tr>
        <th>{{ HEADINGS[type][0] }}</th>
        <th v-for="(c, i) in columns" :key="c.title" :aria-sort="sort === i ? (down ? 'descending' : 'ascending') : undefined">
          <button type="button" :class="{ sorted: sort === i }" @click="by(i)">{{ c.title }}</button>
        </th>
        <th>{{ HEADINGS[type][1] }}</th>
      </tr>
    </thead>
    <tbody>
      <tr v-for="r in rows" :key="r.id">
        <td>
          <span class="things">
            <template v-if="type === 'collision'">
              <ItemSlot v-for="s in r.in" :id="s.id" :key="s.id" size="sm" />
              <ItemSlot v-for="f in r.fluidsIn" :id="f.id" :key="f.id" :amount="f.amount" size="sm" />
              <span>{{ [...(r.in ?? []), ...(r.fluidsIn ?? [])].map((s) => itemName(s.id)).join(' + ') }}</span>
            </template>
            <ItemSlot v-else :id="(r.in ?? r.fluidsIn)![0].id" size="sm" label />
          </span>
        </td>
        <td v-for="c in columns" :key="c.title" class="value">{{ c.text(r) }}</td>
        <td><ItemSlot v-if="(r.out ?? r.fluidsOut)?.length" :id="(r.out ?? r.fluidsOut)![0].id" size="sm" label /></td>
      </tr>
    </tbody>
  </table>
</template>

<style scoped>
.things {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.value {
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}

.sorted {
  text-decoration: underline;
  text-underline-offset: 3px;
}
</style>
