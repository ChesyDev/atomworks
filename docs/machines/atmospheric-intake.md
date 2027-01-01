# Atmospheric Intake

<MachineCard id="atmospheric_intake" tank="Holds 4000 mB" :facts="['Shaft at the back']" />

<RecipeCard id="crafting/atmospheric_intake" />

## What it collects

| In front of the fan | You get |
| --- | --- |
| Free space in the Overworld | <ItemSlot id="atomworks:air" size="sm" label /> |
| Free space in the Nether | <ItemSlot id="atomworks:nether_air" size="sm" label /> |
| Free space in the End | <ItemSlot id="atomworks:end_air" size="sm" label /> |
| A Natural Gas Vent | <ItemSlot id="atomworks:natural_gas" size="sm" label /> |
| A Brimstone Vent | <ItemSlot id="atomworks:sulfur_dioxide" size="sm" label /> |
| Water in an ocean or at a beach | <ItemSlot id="atomworks:seawater" size="sm" label /> |
| Water in any other place | <ItemSlot id="minecraft:water" size="sm" label /> |

A vent may be up to three blocks away, or in the ground one block lower. [Ores and minerals](/guide/ores#gas-vents) tells where vents are.

## How fast it is

It collects 10 mB per tick at 64 RPM, which is 200 mB per second. Twice the speed gives twice as much.

## Good to know

- Pipes fit on the sides, the top and the bottom, not on the fan and not on the shaft.
- It pushes the gas through short pipes into a tank or machine, without a Mechanical Pump. It reaches 3 pipes at 16 RPM, 6 pipes at 64 RPM and 10 pipes from 128 RPM on. The goggles show the number. Longer pipes need a pump.
- When it still holds another gas, empty it first. It does not mix gases.
- A block in front of the fan stops it.
