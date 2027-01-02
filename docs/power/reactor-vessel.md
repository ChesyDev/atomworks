# Reactor vessel

A closed box around your Fission Cores. Inside, the cores stand in water and make steam for a [Steam Turbine](./steam). It is stronger and safer than a core with a boiler on top.

<div class="aw-recipes">
<RecipeCard id="crafting/reactor_casing" />
<RecipeCard id="crafting/reactor_controller" />
<RecipeCard id="crafting/reactor_port" />
</div>

## Build it

1. Build a closed box. It can be 3 to 7 blocks long on every side, and the sides can have different lengths.
2. The walls can be Reactor Casing, Lead Glass, Reactor Ports, Breeding Blankets and Control Rod Drives.
3. Put exactly one Reactor Controller into a wall, with its screen to the outside.
4. Put Fission Cores and Graphite Moderators inside. Keep some free space: water only cools the free sides of a core.

Click the controller with an empty hand. It tells you what is missing and shows the place.

## Run it

- Pump water into a Reactor Port. 1 mB of water becomes 5 mB of steam.
- Take the steam out of another port. When the steam has no way out, the water stops cooling.
- Ports also take fuel rods and give back the used ones, by hand, funnel or belt.
- Redstone on the controller slows down all cores at once. A full signal stops them.
- At {{ reactor.alarm }} °C the controller stops all cores on its own. They start again below 800 °C.
- A Comparator on the controller reads the hottest core. A Display Link shows temperature, steam and water.

::: warning
The automatic stop does not save a reactor without water. The [decay heat](./fission#decay-heat) goes on for minutes.
:::

## Breeding Blanket

<MachineCard id="breeding_blanket" tank="Two tanks of 4000 mB" />

<div class="aw-recipes">
<RecipeCard id="crafting/breeding_blanket" />
<RecipeCard id="breeding/tritium" />
</div>

It makes tritium for the [fusion reactor](./fusion). It has to touch a Fission Core, and it can be a part of the vessel wall. More flux makes it faster.

<script setup>
import { data } from '../.vitepress/theme/atomworks'
const { reactor } = data.rules
</script>
