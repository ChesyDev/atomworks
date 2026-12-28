<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { withBase } from 'vitepress'
import { data, elementById, number } from '../atomworks'

const { beam } = data.rules
const speed = ref(128)
const length = ref(24)
const magnets = ref(4)
/** The injector and the chamber are part of the ring, and a ring has four corners. Magnets are straight. */
const room = computed(() => length.value - 6)
watch(room, (value) => (magnets.value = Math.min(magnets.value, value)))

const energy = computed(() => (speed.value / beam.fullSpeed) * (beam.perBlock * length.value + beam.perMagnet * magnets.value))
const helium = computed(() => (magnets.value * beam.heliumUse * 1200) / beam.heliumInterval)
const products = computed(() =>
  data.recipes
    .filter((r) => r.type === 'collision')
    .map((r) => ({ element: elementById(r.id.split('/')[1])!, energy: r.energy! }))
    .sort((a, b) => a.energy - b.energy),
)
</script>

<template>
  <div class="aw-panel aw-calculator">
    <div>
      <label class="aw-field"><span>Speed of the Ion Injector <b>{{ speed }} RPM</b></span><input v-model.number="speed" type="range" min="8" :max="beam.fullSpeed" step="8" /></label>
      <label class="aw-field"><span>Length of the ring <b>{{ length }} blocks</b></span><input v-model.number="length" type="range" :min="beam.minLength" max="100" step="2" /></label>
      <label class="aw-field"><span>Cold magnets in it <b>{{ magnets }}</b></span><input v-model.number="magnets" type="range" min="0" :max="room" /></label>
      <p class="aw-muted">The length counts every block of the ring, magnets, injector and chamber too.</p>
    </div>
    <div>
      <div class="aw-muted">Strongest beam</div>
      <div class="aw-big">{{ number(Math.floor(energy * 10) / 10) }} MeV</div>
      <p class="aw-muted">Stress {{ number(speed * data.stress.ion_injector) }} su. Liquid Helium {{ number(helium) }} mB per minute.</p>
      <div class="products">
        <a v-for="p in products" :key="p.element.id" class="aw-chip" :class="{ cool: energy >= p.energy, far: energy < p.energy }" :href="withBase(`/elements/${p.element.id}`)" :title="`${p.element.name}, ${p.energy} MeV`">
          {{ p.element.symbol }} {{ p.energy }}
        </a>
      </div>
    </div>
  </div>
</template>

<style scoped>
.products {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.products a {
  text-decoration: none !important;
}

.far {
  opacity: 0.55;
}

p {
  margin: 4px 0 10px !important;
}
</style>
