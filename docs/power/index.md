# Power

All generators of Atomworks give Create rotation. Pick one that fits your stage.

| Generator | Gives | Needs |
| --- | --- | --- |
| [Solar Array](#solar-array) | Up to 32 su | Open sky |
| [Radioisotope Generator](#radioisotope-generator) | 256 to 65,536 su | A radioactive element |
| [Gas Turbine](#gas-turbine) | 4,096 to 16,384 su | Fuel gas |
| [Fission reactor](./fission) | Heat for Create boilers | Fuel rods |
| [Reactor vessel](./reactor-vessel) and [Steam Turbine](./steam) | Up to 672,000 su per turbine | Fuel rods and water |
| [Fusion reactor](./fusion) | 262,144 to 2,097,152 su | Deuterium and more |

To move power over long distances, or to use it in other mods, turn it into [electricity](./electricity).

## Solar Array

<MachineCard id="solar_array" :facts="['Up to 32 su at 16 RPM']" />

<RecipeCard id="crafting/solar_array" />

It is strongest at noon. Rain takes half of its light, a thunderstorm half of the rest.

There are four ways to solar cells, two of them without a Laser Etcher.

<div class="aw-recipes">
<RecipeCard id="compacting/solar_cell_from_cadmium" />
<RecipeCard id="compacting/solar_cell_from_indium" />
<RecipeCard id="laser_etching/solar_cell" />
<RecipeCard id="laser_etching/solar_cell_from_gallium_arsenide" />
</div>

## Gas Turbine

<MachineCard id="gas_turbine" tank="Two tanks of 4000 mB" :facts="['Shaft at the back']" />

<div class="aw-recipes">
<RecipeCard id="crafting/gas_turbine" />
<RecipeCard id="sequenced_assembly/turbine_blade" />
</div>

The fuel decides how strong and how fast it turns.

<EnergyTable type="turbine_fuel" />

You can collect the exhaust at the side ports or just let it go.

## Radioisotope Generator

<MachineCard id="radioisotope_generator" :facts="['Shaft on both ends']" />

<RecipeCard id="crafting/radioisotope_generator" />

Put in an ingot or a filled ion trap of a radioactive element. It just runs until the element has turned into its daughter. The shaft goes through, so you can put several in a row.

The samples radiate. Keep your distance or wear a [Hazmat Suit](/guide/radiation).

<EnergyTable type="decay" />

## Accumulator

<MachineCard id="accumulator" :facts="['Gives 1,024 su at 64 RPM', 'Full power for ten minutes']" />

<div class="aw-recipes">
<RecipeCard id="crafting/accumulator" />
<RecipeCard id="crafting/accumulator_from_lithium" />
</div>

- Without a redstone signal it charges. At 64 RPM that takes ten minutes, at 256 RPM only two and a half.
- With a signal it gives the rotation back at 64 RPM.
- It loses only what your machines use, so a small load lasts much longer.
- It keeps its charge when you break it with a pickaxe.
