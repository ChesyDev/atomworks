# Electricity

Shafts are fine for short ways. For long distances, or for machines of other mods, turn your rotation into electricity. Atomworks uses **FE**, the energy that most NeoForge mods share.

## Electric Generator

<MachineCard id="electric_generator" :facts="['About 920 FE/t at 256 RPM']" />

<RecipeCard id="crafting/electric_generator" />

- Turn its shaft and it fills cables and machines that touch it.
- More speed gives more energy. At 256 RPM it makes about 920 FE/t.
- It rests and needs no stress while nobody takes the energy.
- A redstone signal stops it.

## Electric Motor

<MachineCard id="electric_motor" :facts="['Gives 128 su per RPM', 'Up to 256 RPM']" />

<RecipeCard id="crafting/electric_motor" />

- Set the speed on its sides, like on other Create motors.
- It only uses the energy that the stress on the shaft needs.
- A generator and a motor each lose 10%, so you get back about 81% of the rotation.
- A redstone signal stops it.

## Cables

| Cable | Carries up to |
| --- | --- |
| <ItemSlot id="atomworks:copper_cable" size="sm" label /> | 1,024 FE/t |
| <ItemSlot id="atomworks:aluminum_cable" size="sm" label /> | 8,192 FE/t |
| <ItemSlot id="atomworks:superconducting_cable" size="sm" label /> | 262,144 FE/t while it is cold |

<div class="aw-recipes">
<RecipeCard id="crafting/copper_cable" />
<RecipeCard id="crafting/aluminum_cable" />
<RecipeCard id="crafting/superconducting_cable" />
</div>

- The weakest cable of a line sets the limit for the whole line.
- Click a cable with an empty hand to see how much energy goes through.
- Superconducting Cables need a [Cryogenic Tank](/guide/fluids) with liquid nitrogen or liquid helium next to one of them. The line slowly uses up the liquid. A warm line is only as good as copper.

## Lithium Battery

<MachineCard id="lithium_battery" :facts="['Stores 4,000,000 FE', '4,096 FE/t']" />

<RecipeCard id="crafting/lithium_battery" />

- It gives energy at the front and takes it on all other sides.
- A redstone signal keeps the energy inside.
- It keeps its charge when you break it.
- A comparator and a Display Link show the charge.
