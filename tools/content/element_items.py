"""Textures and flat models of every element, alloy and mineral item."""
from art import palette, pixels, sprites
from art.atoms import ATOMS
from art.core import from_oklch, mix_lab, oklch
from art.gems import gem
from art.plates import GROUP_OF
from art.sprites import SIZE, tones
from gen import ids
from gen.generator import ALLOYS, ELEMENTS

# The thin oxide skin of bismuth, in bands across the bar.
RAINBOW = ('#ffd65c', '#7ce0a8', '#74b4ff')


def finish_of(id):
    """The mark on bars and plates follows the pattern of the storage block."""
    return 'glow' if palette.METALS[id][2] == 'glow' else GROUP_OF.get(id, 'polished')


def metal(shape, id):
    """An ingot, nugget, dust or plate in the colors of the metal."""
    body, shadow, _ = palette.METALS[id]
    finish = finish_of(id)
    if shape == 'dust':
        ramp = palette.metal_ramp(body, shadow)
        return sprites.dust(finish).canvas(ramp, *([palette.glow_over(ramp, id)] if finish == 'glow' else ()))
    sprite, ramp = getattr(sprites, shape)(finish), palette.solid_ramp(body, shadow)
    fine = palette.fine_ramp(ramp)
    if finish == 'glow':
        return sprite.canvas(fine, palette.fine_ramp(palette.light_ramp(ramp, id)))
    if id != 'bismuth':
        return sprite.canvas(fine)
    for y in range(SIZE):
        for x in range(SIZE):
            band = (x + y - 8) // 3
            if sprite.ix[y, x] >= 9 and (y < 9 or x > 9) and 0 <= band < 3:
                sprite.mat[y, x] = band + 1
    return sprite.canvas(fine, *(palette.fine_ramp(palette.solid_ramp(mix_lab(body, c, 0.7), shadow)) for c in RAINBOW))


def powder(id):
    """Dust of a solid that is no metal."""
    ramp = palette.metal_ramp(*(palette.POWDERS.get(id) or palette.CRYSTALS[id]))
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
            result[name] = gem(name)
            result[name + '_dust'] = powder(name)
        elif e['kind'] == 'existing':
            result[id + '_dust'] = sprites.dust().canvas(palette.metal_ramp(*palette.EXISTING[id]))
        elif e['kind'] == 'trapped':
            glow = tones(from_oklch(0.72, 0.16, oklch(e['color'])[2]), 1.5)
            result[id + '_ion_trap'] = sprites.ion_trap(ATOMS[e['number']]).canvas(*sprites.TRAP_RAMPS, palette.fine_ramp(glow))
    for a in ALLOYS:
        for shape in ('ingot', 'nugget', 'plate'):
            if shape == 'ingot' or a[shape]:
                result[a['id'] + '_' + shape] = metal(shape, a['id'])
    result.update({id: gem(id) for id in palette.MINERALS})
    return result


def build(g):
    wanted = {id for e in ELEMENTS for id in ids.element_items(e)} | {id for a in ALLOYS for id in ids.alloy_items(a)} | set(ids.mineral_items())
    items = draw_all()
    if wanted != set(items):
        raise ValueError('missing or extra items: %s' % sorted(wanted ^ set(items)))
    for id, canvas in items.items():
        g.texture('item/' + id, canvas)
        g.flat_item(id)
