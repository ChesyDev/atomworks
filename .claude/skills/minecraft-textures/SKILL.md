---
name: minecraft-textures
description: Draw or fix 16x16 Minecraft textures for blocks, items, tools, armour and fluids that look like they belong in the game. Use for storage blocks, ores, casings, tools, worn armour, ingots, dusts, gems, machine parts, fluids and any request such as "better texture", "texture looks confusing", "too noisy" or "make it look vanilla".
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

Put both at 12 times the size next to each other and compare pixel by pixel. At normal size mistakes hide, at large size you see them at once.

## Paint, do not construct

The most common reason for "it looks weird" is a texture that was built with a ruler: straight lines of one tone, flat fills, a white bevel all around. That is a button from a user interface, not a block. Textures of the game look painted:

- **Uneven strokes.** Bands 2 to 3 pixels wide with wobbly edges, in 5 or 6 close tones (0.03 to 0.05 lightness between them). On metal they run from the lower left to the upper right.
- **Broken frames.** A frame line changes between two tones in runs of 2 to 4 pixels.
- **White is rare.** One to three pixels at the corner that faces the light. The rest of a lit edge is only one tone lighter than the face.
- **Dark front, light top.** On an ingot the front is 4 to 5 pixels high and clearly darker (about 0.6 lightness when the top has 0.9).

`tools/art/brush.py` paints strokes like this: a random field made of waves, sorted into tones with fixed shares. Try 10 to 30 seeds, look at all of them, pick by eye.

## Items

| Rule | Measured in the game |
|---|---|
| Free space | Gems, dusts and raw ores use pixels 1 to 14. Ingots are 16 wide but only 12 high. Nuggets are about 7 by 8. |
| Filled share of the slot | Gem or dust 0.34 to 0.48, ingot 0.53, raw ore up to 0.66 |
| Colours | 5 to 10 |
| Outline | One closed line, tinted like the material, never black. Light above and left, dark below and right. |

- **Ingot, plate, nugget, dust:** one fixed shape for all metals, see `sprites.py`. Polished metals get two light strokes across the top, rough ones a few dents, radioactive ones glowing grains.
- **Raw ore:** two or three lumps with a dark gap between them. Every lump is light at its upper left, the brush breaks up the light. Grains of a second colour tell the minerals apart. Smooth shading looks like a potato.
- **Crystal:** build it from facets with one tone each, points at the top, uneven feet. Neighbour crystals have different heights. A flat bottom looks like a skyline, round tips like candles.
- **Chip and board:** tilted, with legs on the front edge. Flat from above looks like an icon.

## Tools and armour

Measured on 170 tools and 150 armour icons of the game and three mods: 7 to 17 colours, tools fill 0.20 to 0.45 of the slot, armour 0.30 to 0.65.

Players know tools by their outline, so keep the proportions of the game and be creative with colour and details.

- **Handle:** on the diagonal from the lower left, one light pixel between two dark ones, in two calm tones. A small cap of the head metal at the lower end.
- **Head:** one metal with a closed dark outline. A second colour only at the working edge or the tips.
- **Pickaxe:** the bow comes from steps of 5, 3 and 2 pixels. Equal steps look like a pipe, too much bow like a banana.
- **Axe:** a bar across the end of the handle whose upper left end widens to the blade. The edge runs along the handle and is the lightest part. Without the narrow neck it looks like a mushroom.
- **Shovel:** an oval along the handle. A square looks like a hammer.
- **Sword:** the blade is 3 to 5 pixels wide, light above the middle line and dark below it. The guard is as dark as the outline or has the second colour.
- **Armour icon:** draw the left half and mirror the shape, not the light. The right half is one tone darker and also has its light pixels on the left side of every part. Dark armpits separate sleeves and body. One accent colour in one or two places.
- **Worn sheet:** one calm colour, one light patch at the upper left of a face, dark joints, one accent. Stripes in a third colour look like a toy. Highlights keep the hue of the metal, because white turns grey in the shade.

`equipment.py` has `handle`, `folded` (draws the half above the handle, adds the shaded half) and `mirrored` for this.

## Blocks

L is OKLab lightness from 0 to 1. "Range" is the distance between the 5th and 95th percentile, "step" the average colour distance of neighbour pixels.

| Kind | Colours | L range | Step | Examples |
|---|---|---|---|---|
| Metal and storage blocks | 4 to 14 | up to 0.48 | up to 0.11 | iron 0.18, gold 0.28, 45 blocks of other mods 0.38 on average |
| Crystals and raw blocks | 4 to 9 | up to 0.40 | up to 0.10 | amethyst 0.30, raw iron 0.40 |
| Ores, stone included | 4 to 24 | up to 0.46 | up to 0.105 | iron ore 0.27, diamond ore 0.34 |
| Tiles, bricks | 3 to 14 | up to 0.30 | up to 0.065 | quartz 0.07, Create industrial iron 0.23 |
| Casings with a frame, glowing marks | 3 to 18 | up to 0.50 | up to 0.085 | Create andesite casing 0.30, brass casing 0.68 |

- **Ore:** the pieces sit in a hollow of the rock. The rock is darker right above a piece and lighter right below it, with gaps. The piece itself is dark at the top edge and light in the lower middle. Six to nine separate pieces, 25 to 30 % of the face. Balls with a light upper left and a dark lower right look like stickers. No bright dot in the middle, that looks like an eye.
- **Crystal block:** strokes or clumps of 5 to 7 tones, no outlines between pieces.
- **Family:** the pattern shows the group, the colour shows the material. With 70 metals use five or six patterns.
- **Tile it.** Look at a 3 by 3 wall. Nothing may jump out as a grid except a wanted panel edge.

## Machines

Median lightness 0.52, darkest 2 % at 0.27, lightest 2 % below 0.80, those are the numbers of Create. Nearly white edges next to nearly black holes look like plastic toys. Two or three materials per machine, loud colours only on small parts.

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

Kinds: `item`, `gear` (tools and armour), `metal`, `crystal`, `ore` (give the overlay, stone is added), `tile`, `casing`. It prints every value outside the limits. Always open the sheet and judge it by eye too, the numbers only catch the worst cases. Then check in the real game, see the `atomworks-art` skill.
