"""Textures and flat models of every element, alloy and mineral item."""
from art import sprites
from art.atoms import ATOMS
from art.core import from_oklch, mix, oklch
from art.gems import CRYSTALS, MINERALS
from art.plates import FLAME
from art.sprites import EMPTY, SHAPES, SIZE, tones
from gen import ids
from gen.generator import ALLOYS, ELEMENTS

GLASS, OIL = tones('#9fbccb'), tones('#d2bb68')
LIDS = {**FLAME, 'francium': '#c08a3a'}
# Colors in bands across the bar, as (colors, first band, width of a band, share of the color).
BANDS = {
    'titanium': (('#d9b27a', '#b07fd0', '#6f9ae6'), 3.4, 1.7, 0.42),
    'niobium': (('#a86fd8', '#5f8ae0', '#4fb8c0'), 3.2, 1.9, 0.45),
    'vanadium': (('#8d5cc8', '#3f9c62', '#3f7fd0', '#d8b43c'), 3.4, 1.5, 0.7),
    'bismuth': (('#e07fb8', '#e8bf52', '#62bf8c', '#6a92e0'), 1.4, 2.0, 0.75),
    'superalloy': (('#c9a268', '#8f84bd'), 4.4, 1.9, 0.4),
    'tungsten_carbide': (('#d0a048',), 8.6, 2.6, 0.95),
}
# Oxide that grows on metals in air.
CRUST = {'calcium': '#f2efe4', 'strontium': '#efdf9c', 'barium': '#eceade', 'lanthanum': '#eceae0', 'cerium': '#dca844', 'praseodymium': '#5fae58',
         'europium': '#c47a34', 'uranium': '#d9bf3a'}
CRUST_SPOTS = {
    'ingot': ((10, 9), (11, 9), (9, 10), (10, 10), (11, 8), (3, 9), (3, 10), (4, 10)),
    'button': ((10, 9), (11, 9), (12, 9), (10, 10), (11, 10), (9, 11), (10, 11), (4, 10), (5, 11)),
    'puck': ((4, 9), (4, 10), (5, 10), (9, 11), (10, 11), (10, 10)),
}
PUDDLE = ['...6677.', '..766655', '.7665554', '..54444.']
DULL = ('lead', 'thallium', 'manganese', 'calcium', 'barium', 'thorium', 'graphite')


def ramp(id, color):
    return tones(color, 0.9 if id in DULL else 1.0)


def bands(sprite, id, color, scale=1.0):
    """Paints the bands on all lit faces and returns their ramps."""
    colors, first, width, share = BANDS[id]
    for y in range(SIZE):
        for x in range(SIZE):
            band = int((x * 0.92 - y * 0.40 - first * scale) // (width * scale))
            if sprite.ix[y, x] >= 5 and 0 <= band < len(colors):
                sprite.mat[y, x] = band + 1
    return [tones(mix(color, c, share)) for c in colors]


def shine(color, radioactivity):
    """The light that a radioactive metal gives off."""
    _, chroma, hue = oklch(color)
    return tones(from_oklch(0.62 + 0.05 * radioactivity, min(0.2, max(chroma * 2, 0.13)), hue))


def main_item(id, color, shape='ingot', radioactivity=0):
    if shape == 'jar':
        return sprites.jar().canvas(shine(color, 4) if radioactivity else tones(color), GLASS, OIL, tones(LIDS[id], 1.1))
    if shape == 'puck':
        sprite, extra = sprites.puck(1), [shine(color, radioactivity)]
        for x, y in ((7, 5), (8, 5), (6, 6), (7, 6)):
            sprite.ix[y, x] = 8 if radioactivity > 1 else 7
    else:
        sprite, extra = sprites.ingot(PUDDLE) if id == 'gallium' else SHAPES[shape](), []
    if id in BANDS:
        extra = bands(sprite, id, color)
    if id in CRUST:
        extra.append(tones(CRUST[id]))
        for x, y in CRUST_SPOTS[shape]:
            if sprite.ix[y, x] != EMPTY:
                sprite.mat[y, x] = len(extra)
    return sprite.canvas(ramp(id, color), *extra)


def nugget(id, color, shape='ingot', radioactivity=0):
    glows = shape == 'puck' or shape == 'jar' and radioactivity
    sprite = sprites.nugget(shape, 1 if glows else None)
    extra = [shine(color, radioactivity)] if glows else [tones(CRUST[id])] if id in CRUST else []
    if id in BANDS:
        extra = bands(sprite, id, color, 0.8)
    elif id in CRUST and not glows:
        for x, y in ((6, 10), (7, 10), (10, 7)):
            sprite.mat[y, x] = 1
    return sprite.canvas(ramp(id, color), *extra)


def dust(id, color, kind, radioactivity=0):
    return sprites.dust(kind % 3, 1 if radioactivity > 1 else None).canvas(ramp(id, color), shine(color, radioactivity))


def plate(id, color):
    sprite = sprites.plate()
    return sprite.canvas(ramp(id, color), *(bands(sprite, id, color) if id in BANDS else ()))


def draw_all():
    """Maps every item id to its canvas."""
    result = {}
    for e in ELEMENTS:
        id, color, rays = e['id'], e['color'], e['radioactivity']
        if e['kind'] == 'metal':
            result[id + '_ingot'] = main_item(id, color, e['shape'], rays)
            result[id + '_nugget'] = nugget(id, color, e['shape'], rays)
            result[id + '_dust'] = dust(id, color, e['number'], rays)
            if e['plate']:
                result[id + '_plate'] = plate(id, color)
        elif e['kind'] == 'crystal':
            name = ids.crystal_id(e)
            result[name] = CRYSTALS[name]()
            result[name + '_dust'] = dust(name, color, e['number'], rays)
        elif e['kind'] == 'existing':
            result[id + '_dust'] = dust(id, color, e['number'])
        elif e['kind'] == 'trapped':
            result[id + '_ion_trap'] = sprites.ion_trap(ATOMS[e['number']]).canvas(tones('#7d879c'), tones('#c37a4e'), tones(from_oklch(0.72, 0.16, oklch(color)[2]), 1.5))
    for a in ALLOYS:
        result[a['id'] + '_ingot'] = main_item(a['id'], a['color'])
        if a['nugget']:
            result[a['id'] + '_nugget'] = nugget(a['id'], a['color'])
        if a['plate']:
            result[a['id'] + '_plate'] = plate(a['id'], a['color'])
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
