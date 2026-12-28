# Distillation Column

A column is one Distillation Base with up to six Distillation Trays on top.

<MachineCard id="distillation_base" tank="Holds 4000 mB" :facts="['Shaft at the back']" />
<MachineCard id="distillation_tray" tank="Holds 4000 mB each" />

<div class="aw-recipes">
<RecipeCard id="crafting/distillation_base" />
<RecipeCard id="crafting/distillation_tray" />
<RecipeCard id="crafting/vent_grate" />
</div>

## How to use it

1. Place the base and stack the trays on it. A recipe with four parts needs four trays.
2. Pump the fluid into the base and turn its shaft.
3. Take every part from its own tray with a pipe. Tray 1 is the lowest one.

Solid leftovers such as halite stay in the base. Take them out with a funnel or by hand.

::: warning Full trays stop the column
The whole column waits when one tray is full. Use up everything, or send what you do not need into a tank. An open pipe end works too, but mind the [hazards](/guide/fluids#what-gases-do-when-they-get-out).
:::

## Recipes

<RecipeList type="distillation" />
