# Getting started

Atomworks is a tech addon for [Create](https://modrinth.com/mod/create). You should know the basics of Create first: rotation, stress, belts and pipes.

## Install it

| Loader | Needs |
| --- | --- |
| NeoForge 21.1 | [Create](https://modrinth.com/mod/create) 6.0.6 or newer |
| Fabric | Fabric API and the unofficial Fabric port of Create 6.0.6 ([source](https://github.com/Bomb-Shelter/Create), [jar](https://mvn.devos.one/snapshots/com/simibubi/create/create-fucked-up-1.21.1/)) |

Both are for Minecraft 1.21.1. There is no official Create for Fabric on this version. A recipe viewer (JEI, EMI or REI) is optional but helps a lot, see [compatibility](/guide/compat).

## 1. Mine and get the handbook

Four minerals carry you through the first hours. All of them are found everywhere in the Overworld.

| Mineral | Gives |
| --- | --- |
| <ItemSlot id="atomworks:cassiterite" size="sm" label /> | Tin |
| <ItemSlot id="atomworks:galena" size="sm" label /> | Lead, with a bit of silver and bismuth |
| <ItemSlot id="atomworks:pentlandite" size="sm" label /> | Nickel and some cobalt |
| <ItemSlot id="atomworks:chromite" size="sm" label /> | Chromium |

Any mineral and a book make the [Periodic Handbook](/guide/handbook). It shows every element, where it comes from and what it is good for.

<RecipeCard id="crafting/periodic_handbook" />

Crush the minerals with Create's Crushing Wheels, a Millstone is not strong enough. Then smelt the dusts of tin, lead and nickel in a furnace.

## 2. Steel and stainless steel

Both are mixed in a heated basin at first.

<div class="aw-recipes">
<RecipeCard id="mixing/steel_ingot" />
<RecipeCard id="mixing/stainless_steel_ingot" />
</div>

Use a stainless steel ingot on a stripped log to get a Stainless Steel Casing, the same way as Create casings. It is the heart of most machines.

<RecipeCard id="item_application/stainless_steel_casing_from_log" />

## 3. The first machines

You need graphite electrodes for the Electrolyzer. Press a block of coal in a heated basin to get graphite, craft it into a block and saw that into electrodes.

<div class="aw-recipes">
<RecipeCard id="compacting/graphite_from_coal" />
<RecipeCard id="cutting/graphite_electrode" />
<RecipeCard id="crafting/electrolyzer" />
<RecipeCard id="crafting/chemical_reactor" />
</div>

Now make molten salt and turn bauxite into aluminum. Its plates are the way into cold air.

<div class="aw-recipes">
<RecipeCard id="mixing/molten_salt" />
<RecipeCard id="crushing/bauxite" />
<RecipeCard id="electrolysis/aluminum_ingot_from_alumina" />
</div>

## 4. Take the air apart

An [Atmospheric Intake](/machines/atmospheric-intake) collects air, a [Cryocooler](/machines/cryocooler) makes it liquid and a [Distillation Column](/machines/distillation-column) with four trays splits it into oxygen, argon, nitrogen and noble gases.

Argon is the shield gas of the [Arc Furnace](/machines/arc-furnace). With it you make titanium and tungsten, and the rest of the table opens up.

## What now?

Follow the [progression](/guide/progression) for the big steps after this.

::: tip Help in the game
Hold Shift on a machine for a short description. Hold W on it to see its Ponder scene. Wear Engineer's Goggles to see what a machine is waiting for.
:::
