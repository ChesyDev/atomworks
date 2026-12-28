<script setup lang="ts">
import { withBase } from 'vitepress'
import ItemSlot from './ItemSlot.vue'

const aw = (...ids: string[]) => ids.map((id) => `atomworks:${id}`)
const STAGES = [
  { title: 'Minerals and steel', text: 'Crush your first minerals with Create and make steel and stainless steel.', link: '/guide/getting-started', items: aw('cassiterite', 'chromite', 'steel_ingot', 'stainless_steel_ingot', 'periodic_handbook') },
  { title: 'Chemistry', text: 'Split water and brine, make acids and aluminum, spin slurries for rare traces.', link: '/machines/electrolyzer', items: aw('electrolyzer', 'chemical_reactor', 'centrifuge', 'aluminum_ingot') },
  { title: 'Cold air', text: 'Turn air into a liquid and split it. Argon opens the way to titanium and tungsten.', link: '/machines/distillation-column', items: aw('atmospheric_intake', 'cryocooler', 'distillation_base', 'arc_furnace', 'titanium_ingot') },
  { title: 'Electronics', text: 'Grow silicon, cut wafers and etch circuits, processors and solar cells.', link: '/machines/crystal-puller', items: aw('crystal_puller', 'laser_etcher', 'silicon_wafer', 'processor', 'solar_array') },
  { title: 'Atoms', text: 'Enrich uranium, run a fission reactor and breed the elements after uranium.', link: '/power/fission', items: aw('uranium_fuel_rod', 'fission_core', 'radioisotope_generator', 'hazmat_chestplate') },
  { title: 'The end of the table', text: 'Smash atoms together for elements 100 to 118 and light a star.', link: '/machines/particle-accelerator', items: aw('superconducting_magnet', 'collision_chamber', 'oganesson_ion_trap', 'fusion_controller') },
]
</script>

<template>
  <ol class="aw-roadmap">
    <li v-for="stage in STAGES" :key="stage.title">
      <h3><a :href="withBase(stage.link)">{{ stage.title }}</a></h3>
      <p>{{ stage.text }}</p>
      <div class="items"><ItemSlot v-for="item in stage.items" :id="item" :key="item" /></div>
    </li>
  </ol>
</template>

<style scoped>
.aw-roadmap {
  counter-reset: stage;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 300px), 1fr));
  gap: 14px;
  margin: 20px 0;
  padding: 0 !important;
  list-style: none;
}

li {
  counter-increment: stage;
  display: flex;
  flex-direction: column;
  margin: 0 !important;
  padding: 16px;
  border: 1px solid var(--vp-c-divider);
  border-top: 3px solid var(--vp-c-brand-3);
  border-radius: 10px;
  background: var(--vp-c-bg-soft);
}

h3 {
  margin: 0 !important;
  font-size: 17px !important;
}

h3::before {
  content: counter(stage) ' ';
  color: var(--aw-accent);
}

h3 a {
  text-decoration: none !important;
}

p {
  flex: 1;
  margin: 6px 0 12px !important;
  font-size: 14px;
  line-height: 1.55 !important;
}

.items {
  display: flex;
  flex-wrap: wrap;
}
</style>
