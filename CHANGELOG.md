# Changelog

The part below the newest version number is shown on CurseForge.

## 1.2.0

The reactor update. From now on new versions are only for NeoForge 1.21.1, so Atomworks can work together with Sable and Create Aeronautics. Version 1.1.2 stays available for Fabric and for 1.20.1.

**Reactor vessel and steam**

- Build a closed vessel of Reactor Casing, up to 7 blocks long on every side, with a Reactor Controller and Reactor Ports. All cores inside boil water to steam
- New Steam Turbine. Put up to seven in a row, more stages get more out of the same steam
- New Cooling Tower. It turns the used steam into water again

**More realistic fission**

- Decay heat: a stopped core stays hot for some minutes. Keep the water running!
- Xenon: after a stop a core is weak or does not start for about seven minutes
- Used fuel rods come out hot. Cool them under water in the new Spent Fuel Rack before you take them apart
- The new Breeding Blanket makes tritium from lithium next to a running core

**Cold liquids and decay**

- Liquid gases slowly boil away in normal tanks. The new Cryogenic Tank keeps them cold
- Very unstable elements slowly turn into the next one in inventories, chests, item vaults, canisters and tanks. Examples: polonium becomes lead, tritium becomes helium-3. The tooltip shows the time and the result. Uranium, thorium and plutonium stay as they are
- New gas: Helium-3. Put an empty Fluid Tank next to your tritium tank to catch it. It is a strong fuel for the fusion reactor

**Electricity**

- New Electric Generator, Electric Motor, cables and Lithium Battery. They use FE, so they work with many other mods
- Superconducting Cables carry 256 times as much as copper, but they need liquid nitrogen or helium

**Control room**

- Control Gauge, Warning Light, Alarm Siren and Emergency Button. Click a machine with them, then place them up to 64 blocks away

**Nuclear waste and the bomb**

- Recycled fuel leaves Nuclear Waste. Melt it into glass and lock it into a Waste Cask, then it does not radiate any more
- New Nuclear Bomb with a countdown of 60 seconds, a mushroom cloud, a huge crater and radiation that stays. Server owners can turn it off with `nuclear_bomb` or change its size with `nuclear_bomb_radius` in `config/atomworks.json`

**Ships**

- With Sable: a Rocket Engine that burns hydrogen or methane with oxygen, and a Nuclear Thermal Engine that uses a hot Fission Core
- With Create Aeronautics: a Lifting Gas Valve that fills balloons with helium or hydrogen
- Radioactive cargo on a ship radiates too

**Other**

- Display Links read the values of cores, reactor vessels, steam turbines, generators, motors and batteries
- Translations: Simplified Chinese, Russian, Spanish, German, French, Brazilian Portuguese and Japanese
- New Ponder scenes, advancements and wiki pages
- Server owners can turn off `radioactive_decay` and `boil_off` in `config/atomworks.json`

## 1.1.2

- The Atmospheric Intake pushes gas through short pipes on its own. It reaches 2 to 10 pipes, more speed means further. Longer pipes still need a pump
- Radioactive items in chests, barrels, hoppers and item vaults radiate now. Check your storage room! Lead blocks around it protect you
- New command for admins: `/atomworks gas show`, `list` and `clear` to see and remove flammable gas in the air

## 1.1.1

- Flammable gas that leaks is visible now. It fills the air as a cloud in its own color, and more gas looks thicker
- Use the spectrometer inside a gas cloud to see which gas it is, how much there is and if it can explode
- The handbook warns about elements that are dangerous when they leak
- The spectrometer shows two decimals for values below 1%, and sea water has the right amount of sulfur

## 1.1.0

More realistic, thanks to player feedback.

- Sodium, potassium and the other alkali metals react with water. Dropped ones and storage blocks explode, held ones burn your hand, and lithium only fizzes. Items inside of an inventory stay dry
- Hydrogen, methane and other flammable gases stay in the air for a while and explode when a flame gets near. In a closed room they stay much longer
- Toxic gases such as chlorine get worse with every breath and can kill. The hazmat suit keeps them out
- The spectrometer measures water, sea water and lava. Leaves and the Warden have their own results
- Sneak and click with an empty hand turns the Bunsen burner off and on
- Uranium metal is dark grey now, enriched uranium stays green
- New config option `explosions_break_blocks`

## 1.0.0

First release.

- All 118 elements, every one can be made in survival
- Machines for air separation, electrolysis, chemistry, semiconductors and special metals, all powered by rotation
- Fission reactor, particle accelerator and fusion reactor
- Periodic Handbook, Ponder scenes and support for JEI, EMI, REI and Jade
