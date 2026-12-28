# Fission reactor

You build this reactor yourself from single blocks. It heats a normal Create boiler, and Steam Engines turn the heat into rotation.

::: danger Read this first
At {{ reactor.melting }} °C a core melts down after {{ reactor.countdown }} seconds. It explodes, starts fires and leaves radiation behind. Running cores also [radiate](/guide/radiation). Wear a Hazmat Suit or stay behind lead.
:::

## The parts

<MachineCard id="fission_core" tank="4000 mB of coolant" :facts="['Up to 4 fuel rods']" />
<MachineCard id="graphite_moderator" />
<MachineCard id="control_rod_drive" />

<div class="aw-recipes">
<RecipeCard id="crafting/fission_core" />
<RecipeCard id="crafting/graphite_moderator" />
<RecipeCard id="crafting/control_rod_drive" />
<RecipeCard id="crafting/control_rod" />
</div>

## Your first reactor

1. Place a Fission Core and a Fluid Tank of at least four blocks on top of it.
2. Bring water into the tank and put a Steam Engine on it, just like a normal Create boiler.
3. Put fuel rods into the core, by hand or with a funnel.
4. Add one or two Graphite Moderators next to the core for more power.
5. Put a Control Rod Drive next to the core and give it a redstone signal. A full signal stops the core.

Take spent rods out with an empty hand or a funnel. The core stops when it is full of them.

## Neutron flux

Flux is how strong the reaction is. 100% is full power, {{ reactor.maxFlux * 100 }}% is the most.

- The fuel gives a little flux on its own: thorium 20%, uranium 25%, MOX 35%.
- Every moderator that touches the core adds {{ Math.round(reactor.perModerator * 100) }}%.
- Every core that touches it adds {{ reactor.perCore * 100 }}% of its own flux.
- Control rods take away their share of everything. Half in is half the flux.

More flux means more heat and faster breeding, but the rods burn faster too. Sneak while you look at a core with goggles to see where its flux comes from.

## Calculator

This shows where the temperature settles when nothing changes. It takes all cores as alike.

<ReactorCalculator />

## Cooling

| Way | What it does |
| --- | --- |
| Working boiler on top | Takes most of the heat. It needs water, an engine and enough tanks |
| Water in the core | Starts at {{ reactor.coolantStart }} °C and boils away |
| Molten Salt in the core | Starts at {{ reactor.coolantStart }} °C, half as strong as water, is not used up |
| Control rods | Make less heat in the first place |

Cores that touch share their coolant, so one pipe is enough. A Comparator reads the temperature, 15 is the melting point. Use that signal for a drive and the reactor controls itself.

A boiler that has no water or no engine takes no heat at all. That is the most common reason for a meltdown.

## Fuel

<RecipeList type="fission" />

<div class="aw-recipes">
<RecipeCard id="crafting/empty_fuel_rod" />
<RecipeCard id="crafting/uranium_fuel_rod" />
<RecipeCard id="crafting/thorium_fuel_rod" />
<RecipeCard id="crafting/mox_fuel_rod" />
</div>

How to get enriched uranium is on the [progression page](/guide/progression#atoms). Spent rods are worth a lot, see the [Centrifuge](/machines/centrifuge).

## Breeding elements

A core also has room for up to four samples. The neutrons slowly turn them into other elements. The times are for full flux, half the flux takes twice as long. A core without fuel works too when running cores touch it.

<RecipeList type="irradiation" />

<script setup>
import { data } from '../.vitepress/theme/atomworks'
const { reactor } = data.rules
</script>
