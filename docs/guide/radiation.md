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
| <ItemSlot id="atomworks:hot_spent_fuel_rod" size="sm" label /> | 4 |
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

## Decay

Very unstable elements slowly turn into the next one. The half-life is the time until half of them is gone.

| Element | Half-life in the game | Turns into |
| --- | --- | --- |
| Elements 106 to 118 in an ion trap | 20 min | The element two places down |
| Francium | 20 min | Radium |
| Nobelium, rutherfordium | 25 min | Fermium, nobelium |
| Astatine | 30 min | Bismuth |
| Lawrencium | 30 min | Mendelevium |
| Dubnium | 40 min | Lawrencium |
| Radon | 1 h | Lead Nuggets |
| Einsteinium | 2 h | Berkelium |
| Mendelevium | 2.5 h | An Empty Ion Trap |
| Polonium | 3 h | Lead |
| Fermium | 3 h | An Empty Ion Trap |
| Berkelium | 4 h | Californium |
| Californium | 6 h | Curium |
| Tritium | 8 h | Helium-3 |

- It happens in your inventory, chests, barrels, hoppers, item vaults, canisters and fluid tanks. Machines, belts and boxes that you carry are safe.
- It only happens while the place is loaded, and it waits when there is no room for the new item.
- A Fluid Tank can not hold two gases. Put an **empty Fluid Tank** right next to the one with tritium to catch the helium-3, and a **chest** next to radon to catch the lead. Without them the product is lost.
- In a closed canister nothing is lost.
- All other elements, such as uranium and plutonium, are too slow to see it. A [Radioisotope Generator](/power/) makes some of them decay faster and gives rotation.

## Contaminated places

A meltdown and radioactive gas that gets out leave spots that radiate. They fade on their own. After a meltdown this takes up to 30 minutes.

Radiation can be turned off or made weaker in the [config](/guide/compat#config).

<script setup>
import { data } from '../.vitepress/theme/atomworks'
</script>
