# Fusion reactor

A star in a bottle, and the strongest power source of the mod.

![A burning fusion reactor](/pictures/fusion.jpg)

## Build it

The reactor is 9 by 9 blocks wide and three blocks high.

<FusionPlan />

Place the Fusion Controller first and click it with an empty hand. It shows every block that is missing. The room inside of the ring has to stay empty. When everything is in place, click the controller again and the ring closes.

<div class="aw-recipes">
<RecipeCard id="mechanical_crafting/fusion_controller" />
<RecipeCard id="crafting/fusion_vessel" />
<RecipeCard id="crafting/fusion_coil" />
<RecipeCard id="crafting/fusion_glass" />
<RecipeCard id="crafting/superconducting_coil" />
</div>

## Start it

1. Pump fuel and Liquid Helium into any Fusion Vessel.
2. Turn the shaft of the controller with at least {{ fusion.startSpeed }} RPM. This needs {{ number(fusion.startSpeed * data.stress.fusion_controller) }} su.
3. Wait until the plasma has 100 million degrees. At {{ fusion.startSpeed }} RPM this takes {{ fusion.heatingTicks / 20 }} seconds, more speed is faster.
4. The plasma ignites and burns on its own. You can stop the shaft.
5. Take the rotation from the top of the middle column. It turns with 256 RPM.

## Keep it burning

The plasma goes out after three seconds without fuel or coolant, or when the exhaust is full.

- The magnets use {{ number((fusion.coolantAmount * 20) / fusion.coolantTicks) }} mB of Liquid Helium per second.
- Pipes at any vessel take the exhaust out.

When the plasma goes out nothing explodes. The reactor cools down for 15 seconds and you can start again.

## Fuel

<RecipeList type="fusion" />

**Deuterium** hides in water. Distill heavy water out of it and split that, or distill liquid hydrogen.

<div class="aw-recipes">
<RecipeCard id="distillation/water" />
<RecipeCard id="electrolysis/heavy_water" />
<RecipeCard id="distillation/liquid_hydrogen" />
</div>

**Helium-3** comes from tritium that [decays](/guide/radiation#decay). It is rare, but it gives much more power.

**Tritium** is best made from lithium in a [Breeding Blanket](./reactor-vessel#breeding-blanket). It is also in the air of the End and in spent fuel. Americium or californium make it from lithium. A reactor that burns only deuterium makes some too.

<div class="aw-recipes">
<RecipeCard id="reacting/tritium_with_americium" />
<RecipeCard id="reacting/tritium_with_californium" />
</div>

<script setup>
import { data, number } from '../.vitepress/theme/atomworks'
const { fusion } = data.rules
</script>
