# Radiation

Radioactive ingots, fuel, waste and running reactors radiate. The dose adds up in your body and fades again with time.

## What it does to you

| Dose in your body | Effect |
| --- | --- |
| Up to {{ data.rules.radiation.weakDose }} | A warning, nothing happens yet |
| From {{ data.rules.radiation.weakDose }} | Hungry, weak and slow |
| From {{ data.rules.radiation.deadlyDose }} | Hurts you until the dose falls or you die |

Every second your body loses one point. It takes in {{ data.rules.radiation.dosePerExposure }} points for a radiation of 1, so a tiny source can not make you sick, however long you carry it. The dose can not go over {{ data.rules.radiation.maxDose }}, which takes ten minutes to fade.

## How strong things radiate

The number is what one item in your inventory does to you. Nuggets have a ninth, storage blocks nine times as much. A thick stack shields itself a bit, so 64 items are about 23 times as strong as one.

| Source | Radiation |
| --- | --- |
| Ingot of a weak element, such as uranium or thorium | 0.01 |
| Ingot of a radioactive element, handbook level 2 | 0.04 |
| Ingot of a strong element, handbook level 3 | 0.15 |
| Ingot of a deadly element, handbook level 4 | 0.6 |
| <ItemSlot id="atomworks:uranium_fuel_rod" size="sm" label /> | 0.05 |
| <ItemSlot id="atomworks:thorium_fuel_rod" size="sm" label /> | 0.04 |
| <ItemSlot id="atomworks:mox_fuel_rod" size="sm" label /> | 0.4 |
| <ItemSlot id="atomworks:spent_fuel_rod" size="sm" label /> | 2 |
| Running Fission Core at full flux | 3 |

The [page of an element](/elements/) tells you its level. Boxes and bundles do not stop radiation.

Items in chests, barrels, hoppers and item vaults of Create radiate through the walls too. Build your storage of radioactive items away from your base, or put lead around it.

## How to stay healthy

- **Distance.** Four blocks away only a fifth arrives. After {{ data.rules.radiation.range }} blocks nothing is left.
- **Lead.** Lead Blocks, Lead Glass and Lead Lined Casings between you and the source let only a fifth through, each layer again. Four layers are the most that count.
- **Hazmat Suit.** Every piece stops a quarter. The full suit stops everything.
- **Iodine Tablets.** They cure radiation sickness and set the dose to zero.
- **Geiger Counter.** It clicks faster where the radiation is strong. Use it to see the number.

<div class="aw-recipes">
<RecipeCard id="crafting/lead_glass" />
<RecipeCard id="item_application/lead_lined_casing" />
<RecipeCard id="compacting/iodine_tablets" />
<RecipeCard id="crafting/geiger_counter" />
<RecipeCard id="crafting/hazmat_helmet" />
<RecipeCard id="crafting/hazmat_chestplate" />
<RecipeCard id="crafting/hazmat_leggings" />
<RecipeCard id="crafting/hazmat_boots" />
</div>

## Contaminated places

A meltdown and radioactive gas that gets out leave spots that radiate. They fade on their own. After a meltdown this takes up to 30 minutes.

Radiation can be turned off or made weaker in the [config](/guide/compat#config).

<script setup>
import { data } from '../.vitepress/theme/atomworks'
</script>
