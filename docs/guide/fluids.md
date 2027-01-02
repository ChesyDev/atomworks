# Gases and fluids

Gases are normal fluids. Create pipes, pumps, tanks, spouts and drains work with all of them.

<FluidTable />

## Air of the three dimensions

An [Atmospheric Intake](/machines/atmospheric-intake) collects other air in every dimension. A [Distillation Column](/machines/distillation-column) splits it.

| Air | Contains | Split it |
| --- | --- | --- |
| <ItemSlot id="atomworks:air" size="sm" label /> | Oxygen, argon, nitrogen, noble gases | Make it liquid first |
| <ItemSlot id="atomworks:nether_air" size="sm" label /> | Sulfur dioxide, radon, carbon dioxide, nitrogen | As a gas |
| <ItemSlot id="atomworks:end_air" size="sm" label /> | Xenon, tritium, hydrogen, helium | As a gas |

## Canisters

<RecipeCard id="crafting/canister" />

A Canister holds 2000 mB of any liquid or gas.

- Click a tank or a machine with it to fill or empty it.
- A Spout fills it, an Item Drain empties it.
- Use it on a source block to scoop up the liquid, like a bucket.
- Sneak and use it to open the valve. 250 mB blow out in front of you.

A filled Canister also counts as a sample for the [handbook and the element wall](/guide/handbook).

## Liquid gases boil away

Very cold liquids slowly turn back into gas in normal tanks. In a single Fluid Tank half of the liquid helium is gone after 15 minutes, half of the liquid hydrogen after 20 and half of the others after 40. Big tanks keep them cold for much longer. An empty Fluid Tank next to the cold one catches the gas.

<MachineCard id="cryogenic_tank" tank="32000 mB" />

<RecipeCard id="crafting/cryogenic_tank" />

In a Cryogenic Tank nothing boils away. Stack several for more room. Canisters keep liquids cold too.

## What gases do when they get out

A valve, or a pipe with an open end, lets the fluid out. Everything close to it feels that.

| Hazard | Effect |
| --- | --- |
| Toxic | Poison. Every breath makes it worse: first your eyes and head, and after about five full breaths it kills |
| Corrosive | Damage |
| Very cold | Slows and freezes you, puts out fires, turns water into ice for a while |
| Flammable | Hangs in the air as a visible cloud for a while and explodes when a flame gets near. In a closed room it stays much longer. A flame is a fire, lava, torches, lit campfires, candles, Blaze Burners or somebody who burns |
| Oxidizer | Keeps burning creatures on fire |
| Radioactive | Leaves a [contaminated spot](/guide/radiation) for a while |

- Oxygen and air fill your lungs, so a canister of oxygen lets you stay under water.
- Most other gases push the air away and make you run out of breath.
- Harmless gases without oxygen, such as nitrogen and argon, put out fires.
- Helium lets you fall slowly.
- Use a [Spectrometer](/guide/handbook#spectrometer) inside a cloud of flammable gas to see which gas it is, how much is left and if it can explode.

## Commands for admins

| Command | What it does |
| --- | --- |
| `/atomworks gas show` | Draws the edges of every cloud of flammable gas near you. Use it again to turn it off |
| `/atomworks gas list` | Writes the place, gas and amount of the clouds into the chat |
| `/atomworks gas clear` | Removes all flammable gas in your dimension |

## Protection

A full Hazmat Suit keeps out toxic, corrosive and very cold gases. It does not stop fire.

## Metals in water

Lithium, sodium, potassium, rubidium, cesium and francium do not like water.

- Dropped into water they fizz and then explode. Potassium is faster and stronger than sodium, cesium goes off almost at once. Lithium only fizzes until it is gone.
- Held in the hand while you swim they burn away piece by piece and hurt you. In the rain this is much slower.
- Their storage blocks go off as soon as water touches a side.
- Everything inside an inventory, a chest or a machine stays dry.
