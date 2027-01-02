# Changelog

The part below the newest version number is shown on CurseForge.

## 1.1.3

- Radioactive decay! Very unstable elements slowly turn into the next one in inventories, chests, item vaults, canisters and fluid tanks. Examples: polonium becomes lead, oganesson becomes livermorium, tritium becomes helium-3
- The fastest ones need 20 minutes until half of them is gone, the slowest 8 hours. The tooltip shows the time and the result
- Uranium, thorium, plutonium and the other slow elements stay as they are. Nothing decays while the chest is not loaded or has no room for the new item
- New gas: Helium-3. Put an empty Fluid Tank next to your tritium tank to catch it. It is a strong fuel for the fusion reactor
- Server owners can turn decay off with `radioactive_decay` in `config/atomworks.json`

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
- Fixed: in singleplayer the handbook did not show newly found elements until the world was opened again

## 1.0.0

First release for Minecraft 1.20.1, with the same content as the version for 1.21.1.

- All 118 elements, every one can be made in survival
- Machines for air separation, electrolysis, chemistry, semiconductors and special metals, all powered by rotation
- Fission reactor, particle accelerator and fusion reactor
- Periodic Handbook, Ponder scenes and support for JEI, EMI, REI and Jade
