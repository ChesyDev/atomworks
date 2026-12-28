<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { data, duration, itemName, number, percent } from '../atomworks'

const { reactor } = data.rules
const fuels = data.recipes.filter((r) => r.type === 'fission').sort((a, b) => a.energy! - b.energy!)
const fuel = ref('fission/uranium_fuel_rod')
const cores = ref(0)
const moderators = ref(2)
const signal = ref(0)
const boiler = ref(true)
const coolant = ref<'none' | 'water' | 'salt'>('none')

/** Five sides are free, the boiler sits on the sixth. A drive needs one of them too. */
const sides = computed(() => 5 - (signal.value ? 1 : 0))
watch([sides, cores], () => {
  cores.value = Math.min(cores.value, sides.value)
  moderators.value = Math.min(moderators.value, sides.value - cores.value)
})

const recipe = computed(() => fuels.find((f) => f.id === fuel.value)!)
/** All cores of the group are alike, so each of them gets as much from its neighbours as it gives. */
const flux = computed(() => {
  const rods = 1 - signal.value / 15
  const own = 0.05 + 0.05 * recipe.value.energy! + reactor.perModerator * moderators.value
  const share = reactor.perCore * cores.value * rods
  const steady = share >= 1 ? Infinity : (own * rods) / (1 - share)
  return rods === 0 ? 0 : Math.min(reactor.maxFlux, steady)
})
const heat = computed(() => flux.value * recipe.value.energy!)
const coolantLoss = (t: number) => (coolant.value === 'none' ? 0 : (coolant.value === 'water' ? reactor.waterCooling : reactor.saltCooling) * Math.max(0, t - reactor.coolantStart))
/** Where the heat that gets lost is as large as the heat that is made. */
const temperature = computed(() => {
  const loss = (t: number) => reactor.airCooling * (t - reactor.ambient) + (boiler.value ? reactor.boilerCooling * Math.max(0, t - 100) : 0) + coolantLoss(t)
  let low = reactor.ambient
  let high = 10000
  for (let i = 0; i < 50; i++) {
    const middle = (low + high) / 2
    if (loss(middle) < heat.value) low = middle
    else high = middle
  }
  return low
})
const state = computed(() => {
  const t = temperature.value
  if (t >= reactor.melting) return { text: `Melts down at ${reactor.melting} °C`, tone: 'hot' }
  if (t >= reactor.alarm) return { text: 'Alarm, meltdown is close', tone: 'hot' }
  if (t >= reactor.hot) return { text: 'Too hot, but it holds', tone: 'brass' }
  return { text: 'Safe', tone: 'cool' }
})
</script>

<template>
  <div class="aw-panel aw-calculator">
    <div>
      <label class="aw-field">
        <span>Fuel</span>
        <select v-model="fuel" class="aw-input">
          <option v-for="f in fuels" :key="f.id" :value="f.id">{{ itemName(f.in![0].id) }}</option>
        </select>
      </label>
      <label class="aw-field"><span>Cores that touch this one <b>{{ cores }}</b></span><input v-model.number="cores" type="range" min="0" :max="sides" /></label>
      <label class="aw-field"><span>Graphite Moderators that touch it <b>{{ moderators }}</b></span><input v-model.number="moderators" type="range" min="0" :max="sides - cores" /></label>
      <label class="aw-field"><span>Redstone signal at a Control Rod Drive <b>{{ signal || 'no drive' }}</b></span><input v-model.number="signal" type="range" min="0" max="15" /></label>
      <label class="aw-field">
        <span>Coolant in the core</span>
        <select v-model="coolant" class="aw-input">
          <option value="none">None</option>
          <option value="water">Water</option>
          <option value="salt">Molten Salt</option>
        </select>
      </label>
      <label><input v-model="boiler" type="checkbox" /> Working boiler on top</label>
    </div>
    <div>
      <div class="aw-muted">Temperature of the core</div>
      <div class="aw-big">{{ number(Math.min(9999, Math.round(temperature))) }} °C</div>
      <span class="aw-chip" :class="state.tone">{{ state.text }}</span>
      <dl>
        <dt>Neutron flux</dt>
        <dd>{{ percent(flux) }}</dd>
        <dt>Heat for the boiler</dt>
        <dd>{{ number(Math.round(heat)) }}</dd>
        <dt>One rod lasts</dt>
        <dd>{{ flux ? duration(recipe.time! / flux) : 'forever' }}</dd>
        <template v-if="coolant === 'water'">
          <dt>Water used</dt>
          <dd>{{ number(Math.ceil(coolantLoss(temperature) * reactor.waterPerHeat)) }} mB/s</dd>
        </template>
      </dl>
    </div>
  </div>
</template>

<style scoped>
dl {
  display: grid;
  grid-template-columns: max-content 1fr;
  gap: 2px 18px;
  margin: 14px 0 0;
  font-size: 14px;
}

dt {
  color: var(--vp-c-text-2);
}

dd {
  margin: 0;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}
</style>
