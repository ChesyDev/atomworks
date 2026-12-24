"""Textures and flat models of every element, alloy and mineral item."""
from art import palette, sprites
from art.atoms import ATOMS
from art.core import from_oklch, mix_lab, oklch
from art.gems import CRYSTALS, MINERALS
from art.sprites import SIZE, tones
from gen import ids
from gen.generator import ALLOYS, ELEMENTS

# The thin oxide skin of bismuth, in bands across the bar.
RAINBOW = ('#ffd65c', '#7ce0a8', '#74b4ff')


def metal(shape, id):
    """An ingot, nugget, dust or plate in the colors of the metal."""
    body, shadow, finish = palette.METALS[id]
    sprite, ramp = getattr(sprites, shape)(finish), (palette.metal_ramp if shape == 'dust' else palette.bar_ramp)(body, shadow)
    if finish == 'glow':
        return sprite.canvas(ramp, palette.glow_over(ramp, id))
    if id != 'bismuth' or shape == 'dust':
        return sprite.canvas(ramp)
    for y in range(SIZE):
        for x in range(SIZE):
            band = (x + y - 8) // 3
            if sprite.ix[y, x] in (5, 6, 7) and 0 <= band < 3:
                sprite.mat[y, x] = band + 1
    return sprite.canvas(ramp, *(palette.bar_ramp(mix_lab(body, c, 0.6), shadow) for c in RAINBOW))


def powder(id):
    """Dust of a solid that is no metal."""
    ramp = palette.metal_ramp(*palette.CRYSTALS[id])
    if id in palette.GLOW:
        return sprites.dust('glow').canvas(ramp, palette.glow_over(ramp, id))
    return sprites.dust().canvas(ramp)


def draw_all():
    """Maps every item id to its canvas."""
    result = {}
    for e in ELEMENTS:
        id = e['id']
        if e['kind'] == 'metal':
            for shape in ('ingot', 'nugget', 'dust') + (('plate',) if e['plate'] else ()):
                result[id + '_' + shape] = metal(shape, id)
        elif e['kind'] == 'crystal':
            name = ids.crystal_id(e)
            result[name] = CRYSTALS[name]()
            result[name + '_dust'] = powder(name)
        elif e['kind'] == 'existing':
            result[id + '_dust'] = sprites.dust().canvas(palette.metal_ramp(*palette.EXISTING[id]))
        elif e['kind'] == 'trapped':
            glow = tones(from_oklch(0.72, 0.16, oklch(e['color'])[2]), 1.5)
            result[id + '_ion_trap'] = sprites.ion_trap(ATOMS[e['number']]).canvas(tones('#7d879c'), tones('#c37a4e'), glow)
    for a in ALLOYS:
        for shape in ('ingot', 'nugget', 'plate'):
            if shape == 'ingot' or a[shape]:
                result[a['id'] + '_' + shape] = metal(shape, a['id'])
    result.update({id: draw() for id, draw in MINERALS.items()})
    return result


def build(g):
    wanted = {id for e in ELEMENTS for id in ids.element_items(e)} | {id for a in ALLOYS for id in ids.alloy_items(a)} | set(ids.mineral_items())
    items = draw_all()
    if wanted != set(items):
        raise ValueError('missing or extra items: %s' % sorted(wanted ^ set(items)))
    for id, canvas in items.items():
        g.texture('item/' + id, canvas)
        g.flat_item(id)
