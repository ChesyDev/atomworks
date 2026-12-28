import DefaultTheme from 'vitepress/theme'
import type { Theme } from 'vitepress'
import AdvancementTree from './components/AdvancementTree.vue'
import BeamCalculator from './components/BeamCalculator.vue'
import ElementPage from './components/ElementPage.vue'
import EnergyTable from './components/EnergyTable.vue'
import FluidTable from './components/FluidTable.vue'
import FusionPlan from './components/FusionPlan.vue'
import ItemSlot from './components/ItemSlot.vue'
import MachineCard from './components/MachineCard.vue'
import OreTable from './components/OreTable.vue'
import PeriodicTable from './components/PeriodicTable.vue'
import ReactorCalculator from './components/ReactorCalculator.vue'
import RecipeBrowser from './components/RecipeBrowser.vue'
import RecipeCard from './components/RecipeCard.vue'
import RecipeList from './components/RecipeList.vue'
import Roadmap from './components/Roadmap.vue'
import './style.css'

export default {
  extends: DefaultTheme,
  enhanceApp({ app }) {
    app.component('AdvancementTree', AdvancementTree)
    app.component('BeamCalculator', BeamCalculator)
    app.component('ElementPage', ElementPage)
    app.component('EnergyTable', EnergyTable)
    app.component('FluidTable', FluidTable)
    app.component('FusionPlan', FusionPlan)
    app.component('ItemSlot', ItemSlot)
    app.component('MachineCard', MachineCard)
    app.component('OreTable', OreTable)
    app.component('PeriodicTable', PeriodicTable)
    app.component('ReactorCalculator', ReactorCalculator)
    app.component('RecipeBrowser', RecipeBrowser)
    app.component('RecipeCard', RecipeCard)
    app.component('RecipeList', RecipeList)
    app.component('Roadmap', Roadmap)
  },
} satisfies Theme
