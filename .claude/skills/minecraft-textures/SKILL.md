---
name: minecraft-textures
description: Draw or fix 16x16 Minecraft textures for blocks, items and fluids that look like they belong in the game. Use for storage blocks, ores, casings, tools, ingots, dusts, gems, machine parts, fluids and any request such as "better texture", "texture looks confusing", "too noisy" or "make it look vanilla".
---

# Minecraft textures

Sources: the Minecraft Style Guide of the Blockbench wiki (https://www.blockbench.net/wiki/guides/minecraft-style-guide), the material list of the Faithful texturing guide (https://docs.faithfulpack.net/pages/textures/f32-texturing-guidelines) and numbers measured from the textures of the game.

## The main idea

A texture is seen small, next to twenty others. It must read in one second. One idea, few tones, calm areas. Detail that nobody can name is noise, remove it.

Before you draw, ask: "What single thing tells the player what this is?" Draw that and nothing that competes with it.

## Look first, then draw

**Never guess how something should look.** Look at how the game, Create and popular tech mods draw the same thing, then draw your own version of it. This finds more mistakes than any rule.

```bash
python3 .claude/skills/minecraft-textures/scripts/references.py fetch /tmp/references
```

```bash
python3 .claude/skills/minecraft-textures/scripts/references.py sheet /tmp/references sheet.png "Mekanism=mekanism/item/ingot_*" "Create=create/item/*ingot" "ours=$PWD/common/src/generated/resources/assets/atomworks/textures/item/*_ingot.png"
```

Ask three questions: Which shape do they all share? How do they keep materials apart? Where is mine the odd one out? Only look and measure, never copy pixels into the mod, most licences do not allow it.

What the comparison of ten mods showed:

- **One shape per item type.** Every ingot has the same form in all mods, also nuggets (one small lump, not two), dusts (one even heap), plates, raw ores (big lump and a small one in front). A lithium ingot in a jar or a round neodymium ingot is confusing, even if it is realistic.
- **Colour tells the metal.** Real metals are all grey, mods are not. Each metal gets a hue of its own: titanium lilac, chromium pink, platinum light cyan, osmium blue, nickel straw, lead navy, tungsten slate.
- **Two colours per metal:** a light body and a shadow with another hue (Create brass goes from cream to maroon, zinc from mint to dark teal). Mix them in OKLab for the tones between.
- **No letters on blocks.** Storage blocks use known patterns: frame with a shine, bars, bolts, a sunken field, soft copper bands, a glowing middle.
- **Ore, raw item, dust and block share their colours.**

## Items

| Rule | Measured in the game |
|---|---|
| Free space | Gems, dusts and balls use pixels 2 to 13. Ingots are 16 wide but only 12 high. Nuggets are about 7 by 7. |
| Filled share of the slot | Gem or dust 0.34 to 0.48, ingot 0.53, raw ore up to 0.66 |
| Colours | 5 to 10 |
| Outline | One closed line, tinted like the material, never black. Lit side about 0.65 of the lightness of the item, shadow side about 0.45. |
| Inside | Lightness range 0.2 to 0.5. Flat planes, not gradients. |

1. Draw the silhouette in the midtone. If you cannot name it as a silhouette, change it.
2. Split it into planes: top light, left middle, right dark. Each plane gets one tone.
3. Edges between planes catch the light. One pixel wide, brightest at the corner that points to the top left.
4. Put one soft reflection on the dark side.
5. Close it with the outline, light above and left, dark below and right.

Materials:

- **Smooth metal:** flat planes and hard bright edges, no dithering.
- **Gem and crystal:** flat facets with strong steps between them, one or two glints.
- **Rough ore:** two or three crystals that overlap, each with its own outline.
- **Dust:** a heap in the middle of the slot. Single light and dark grains are wanted here.
- **Round rod:** dark, light, mid, dark across it. The highlight sits next to the lit edge, not on it.
- **Glow:** bright core in a strong colour. No half transparent halo.

## Blocks

L is OKLab lightness from 0 to 1. "Range" is the distance between the 5th and 95th percentile, "step" the average colour distance of neighbour pixels.

| Kind | Colours | L range | Step | Examples in the game |
|---|---|---|---|---|
| Metal and storage blocks | 4 to 14 | up to 0.48 | up to 0.11 | iron 0.18, gold 0.28, 45 blocks of other mods 0.38 on average |
| Crystals and raw blocks | 4 to 9 | up to 0.40 | up to 0.10 | amethyst 0.30, raw iron 0.40 |
| Ores, stone included | 4 to 24 | up to 0.46 | up to 0.105 | iron ore 0.27, diamond ore 0.34 |
| Tiles, bricks | 3 to 14 | up to 0.30 | up to 0.065 | quartz 0.07, Create industrial iron 0.23 |
| Casings with a frame, glowing marks | 3 to 18 | up to 0.50 | up to 0.085 | Create andesite casing 0.30, brass casing 0.68 |

- **Metal:** a frame, a bright bevel inside its top and left edge, two broad diagonal bands of light.
- **Crystal:** six to eight flat pieces, each with a lit edge at the top left and a dark edge at the bottom right, or steps like a cut gem.
- **Ore:** five to eight crystals that cover 20 to 38 % of the face. The stone stays the main thing.
- **Tile it.** Look at a 3 by 3 wall. Nothing may jump out as a grid except a wanted panel edge.
- **Family:** the pattern shows the group, the colour shows the material. With 70 metals use five or six patterns.

## Fluids

One main tone on half of the area, short soft horizontal ripples, few bright spots. The flow texture has the same tones in vertical streaks. Nets, cells and camouflage patterns look wrong.

## Mistakes to look for

- **Noise:** single pixels that belong to nothing, except in dusts.
- **Black lines** inside or around a light texture.
- **Gradients and soft shading:** they look blurry at this size. Use planes.
- **Pillow shading:** dark ring outside, bright middle.
- **Fake 3D on a flat block face:** ingots, pipes or jars. If it needs depth, build it in the model.
- **Pattern soup:** more than one pattern on a face.
- **Edge to edge items:** they look bigger and heavier than everything else in the inventory.

## Check

```bash
python3 .claude/skills/minecraft-textures/scripts/check_textures.py metal textures/block/*_block.png --sheet walls.png
python3 .claude/skills/minecraft-textures/scripts/check_textures.py item textures/item/*.png --sheet items.png
```

Kinds: `item`, `metal`, `crystal`, `ore` (give the overlay, stone is added), `tile`, `casing`. It prints every value outside the limits. Always open the sheet and judge it by eye too, the numbers only catch the worst cases. Then check in the real game, see the `atomworks-art` skill.
