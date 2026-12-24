# Machine art guide

Goal: a machine that could be an official Create block, only one era further. Look at `tools/content/centrifuge.py`, it sets the bar.

## The look

- Big shapes first: a dark base, one clear main body, one eye catcher (dome, coil, chamber). It must be readable as a 32 pixel icon.
- Steampunk meets lab: stainless steel body, brass and copper accents, visible moving parts.
- 16 pixels per block everywhere. Shades come from small ramps, light comes from the upper left.
- Round things are octagons or have cylinder shading. Holes are real holes.

## Which material for what

| Use | Paint |
|---|---|
| Main body | `steel`, plates and panels |
| Base, frames, motors, inner walls | `dark_steel`, `dark_steel.dark()` for unlit walls |
| Accents, rings, bolts, gauges | `brass`, about one tenth of the surface |
| Fluid pipes and coils | `copper`, `windings()` |
| Parts that touch andesite Create machines | `andesite`, `wood` for cogs |
| High tech (accelerator, fusion, electronics) | `titanium` and `ceramic` |
| Nuclear | `lead`, `graphite`, `sign(None, None, 'nuclear')` |
| Furnaces | `bricks()`, `graphite` |
| Feet, hoses, seals | `rubber` |

Glow: `cyan` plasma and cold, `orange` heat, `green` nuclear and status lamps, `blue` Cherenkov, `magenta` accelerator, `red` alarm, `violet` magnetic field. One glow colour per machine plus status lamps.

## Sizes

- North (negative z) is the front. Models are drawn facing north, the blockstate turns them.
- Create shaft: 4 by 4 pixels on the center line (6 to 10). `part.bore(box, 'south')` makes the 6 by 6 hole. Horizontal machines take the shaft at the back (south), vertical ones from below.
- Create pipe: 8 pixels wide in the middle of a side. `part.stub('north', 3)` makes a matching open end from depth 3 to the border, start it inside the wall of the body.
- Tall machines draw everything in the lower block, y goes up to 32. Allowed range is -16 to 32.
- Element rotation: one axis, only 22.5 or 45 degrees. For other angles turn the part in the renderer.
- Keep edges on whole pixels, half pixels are fine for thin plates. Aim for less than 120 boxes in `block`, 60 in a moving part.

## Adding a machine

`tools/content/<id>.py`, built with `python3 tools/build_assets.py <id>`:

```python
from art.materials import *
from art.model import Machine


def build(g):
    m = Machine(g, 'gas_dryer')

    b = m.part('block')
    base = b.box((0, 0, 0), (16, 4, 16), dark_steel, north=dark_steel + vent(None, 1, 8, 2))
    back = b.box((2, 4, 11), (14, 14, 16), steel.panel(2) + rivets(0, 5), north=steel, west=steel + gauge(None, 3, 5))
    b.bore(back, 'south')
    b.octagon(9, 4, 13, copper.facet(2), center=(8, 6))
    b.octagon(10, 7, 9, brass, center=(8, 6))
    b.stub('up', 13, center=(8, 6))
    b.decal(base, 'north', 2, 1, 1, 1, lamps('green'), depth=0.3)

    fan = m.part('fan')
    fan.rod('z', (8, 8), 3, 8, 10, brass)

    m.item('block', extra=lambda i: i.shaft('z', 14, 16))
    m.state('horizontal')
    m.save()
    g.drop_self('gas_dryer')
    g.name('block', 'gas_dryer', 'Gas Dryer')
```

Parts: `block` is the static model, `glass` is a static see through layer, every other name is a moving part that a renderer draws (`block/<id>/<part>` as PartialModel).
Draw moving parts at their place in the block, in their rest position. Use `m.part('lit', moving=False)` for more static models and `m.model_id('lit')` in your own blockstate.
`m.state(kind)`: `single`, `horizontal` (facing), `facing` (six sides), `axis`, `horizontal_axis`. `parts=` picks the models.
Status lamps show the real state if the machine has a renderer: `block` has dark sockets with `lamp_off()`, the part `lamp` is only the first lamp in `glow('white')`, the renderer tints and repeats it. `extra` puts lit lamps on the item. See the centrifuge.
`m.item(...)` merges parts, `('fan', (0, 2, 0))` moves one, `extra` adds things that only the item needs, like the shaft.

### Shapes (all on a part)

| Call | Result |
|---|---|
| `box(a, b, paint, rot=('y', 45), north=..., sides=..., ends=..., down=None)` | Box with paint per face, `None` leaves a face out |
| `column(w, y0, y1, paint, d=, at=(x, z))` | Upright box |
| `rod(axis, center, size, start, end, paint, ends=)` | Bar along x, y or z, the paint turns with it. Center is the two other coordinates in x y z order |
| `octagon(w, start, end, paint, axis, center, ends=, close=(low, high))` | Solid eight sided tank or pipe |
| `ring(w, wall, start, end, paint, axis, center, inner=, ends=)` | Hollow eight sided wall |
| `disc(w, at, paint, axis, center, side=)` | Flat round face, one quad |
| `bore(box, face, size=6, depth=2)` | Real hole for a shaft |
| `stub(side, start, w=6, collar=8)` | Open copper pipe end |
| `coil(axis, center, w, start, end)` | Winding between two plates |
| `piston`, `cog`, `shaft`, `flange`, `frame`, `legs`, `studs` | Create style parts |
| `decal(box, face, x, y, w, h, paint, depth=0)` | Plate on a face, `depth` makes it a raised button. Works on rotated boxes |
| Glass dome | `ring`s with `glass()` that get smaller, on top `disc(9, 15.5, glass_lid())` and a brass knob, see the centrifuge |
| `facet(boxes, 'ne')` | Box and face of an octagon or ring side, use as `decal(*b.facet(tank, 'ne'), ...)` |
| `around(fn, 4)` | Repeats what `fn(part)` builds in steps of 90 degrees |

### Paints

See them all with `python3 tools/art/swatches.py -o sheet.png`, search with `-f gauge`.
A material is a plate by default. `.panel()` casing look, `.facet()` octagon sides, `.round()` cylinder shading for square bars, `.lathe()` and `.cap()` for ends, `.lid()` octagon caps, `.dark()` inside.
Add decorations with plus. In positions `None` is centered and negative numbers count from the far side.
`tone=-1` moves a paint one shade darker. `seed=2` on a box gives another wear pattern. Large text is `label('HE')`, five pixels tall.
`glow(...)`, `lamps(...)` and `screen(...)` are emissive on NeoForge, `glow=True` on a box does the same for any paint. Put lamps on as decals, so the socket around them stays dark.

The builder does this for you: hidden faces, cullface, bevels only on real outer edges, contact shadows, texture packing, cutout or translucent render type, particle texture, item display for tall models.

## Do

- Give every surface larger than 8 by 8 a purpose: panel, seam, vent, gauge, pipe or rivets.
- Put brass or copper next to steel, dark next to light.
- Use the back and the underside too, players see them.
- Check the swing radius that the build prints. A spinning part must fit into its housing at every angle.

## Do not

- No noise per pixel, no gradients with many colours, no pure black areas except openings.
- No single full cube with a busy texture, no floating parts.
- No copied textures or models from Create or Minecraft. Using them by id is fine: `box(..., 'create:block/axis')`.
- No text for things a symbol can say.

## Checklist

Run `python3 tools/art/preview.py <id> -v all -o /tmp/.../x.png` and look at the image.

1. The build prints no `WARNING`. Shared planes flicker in game, move one part by 0.1. A face that is left out but visible is a hole, do not use `None` or `close` there.
2. Silhouette is clear in `iso` and in the small icons of the `item` view.
3. `iso2` (back) and `below` look finished, shaft hole in the right place.
4. Moving parts are visible in the item and do not cut into the housing. Check a turned one: `atomworks:block/<id>/fan~z30`.
5. Glass still reads as glass with `-b day`, and something is visible behind it.
6. Next to Create it fits in: add `create:block/mechanical_mixer/item@20,0,0` to the preview.
7. Fabric ignores the render type in the model. The build prints the layer of every part, call `ClientServices.CLIENT.setRenderLayer` for the block if one is not solid. Use translucent if one part is translucent.
