"""Storage blocks, ores, manganese nodules, decor and gas lamps: textures, models, blockstates and loot."""
from art import blocks as art
from art.materials import dark_steel
from gen import ids
from gen.generator import ALLOY, ALLOYS, ELEMENTS, rl

ALL_FACES = ('down', 'up', 'north', 'south', 'west', 'east')
SIDE_FACES = ('north', 'south', 'west', 'east')
LIGHT = {'block_light': 15, 'sky_light': 15}
ORE_DROPS = {'halite': (2, 4), 'sylvite': (2, 4), 'native_sulfur': (2, 4), 'borax': (2, 4), 'apatite': (2, 4), 'fluorite': (2, 4), 'cinnabar': (1, 2)}
BASES = {
    'minecraft:stone': ('minecraft:block/stone', 'minecraft:block/stone'),
    'minecraft:deepslate': ('minecraft:block/deepslate', 'minecraft:block/deepslate_top'),
    'minecraft:netherrack': ('minecraft:block/netherrack', 'minecraft:block/netherrack'),
    'minecraft:end_stone': ('minecraft:block/end_stone', 'minecraft:block/end_stone'),
}
LIT_FRAMES = 10


def box(a, b, faces, **extra):
    return {'from': list(a), 'to': list(b), **extra, 'faces': faces}


def face(texture, uv, cull=None, turn=0):
    f = {'uv': list(uv), 'texture': texture}
    if turn:
        f['rotation'] = turn
    if cull:
        f['cullface'] = cull
    return f


def model(g, id, parent, render_type=None, elements=None, ao=True, **textures):
    m = {'parent': parent}
    if render_type:
        m['render_type'] = 'minecraft:' + render_type
    if not ao:
        m['ambientocclusion'] = False
    if textures:
        m['textures'] = {k: v if v.startswith('#') else rl(v) for k, v in textures.items()}
    if elements:
        m['elements'] = elements
    g.asset('models/block/' + id, m)


def simple(g, id):
    g.blockstate(id, {'': {'model': rl('block/' + id)}})
    g.block_item(id)
    g.drop_self(id)


def templates(g):
    whole = (0, 0, 16, 16)
    upper, lower = (0, 0, 16, 8), (0, 8, 16, 16)
    model(g, 'template/crossed_stack', 'minecraft:block/block', particle='#side', elements=[
        box((0, 8, 0), (16, 16, 16), {'up': face('#top', whole, 'up'), 'north': face('#side', upper, 'north'), 'south': face('#side', upper, 'south'),
                                      'west': face('#side', lower, 'west'), 'east': face('#side', lower, 'east')}),
        box((0, 0, 0), (16, 8, 16), {'down': face('#top', whole, 'down', 90), 'north': face('#side', lower, 'north'), 'south': face('#side', lower, 'south'),
                                     'west': face('#side', upper, 'west'), 'east': face('#side', upper, 'east')}),
    ])
    base = {f: face('#end' if f in ('up', 'down') else '#side', whole, f) for f in ALL_FACES}
    model(g, 'template/ore', 'minecraft:block/block', 'cutout', particle='#side', elements=[
        box((0, 0, 0), (16, 16, 16), base),
        box((0, 0, 0), (16, 16, 16), {f: face('#overlay', whole, f) for f in ALL_FACES}),
    ])
    model(g, 'template/glowing_cube', 'minecraft:block/block', particle='#all', elements=[
        box((0, 0, 0), (16, 16, 16), {f: face('#all', whole, f) for f in ALL_FACES}, shade=False, neoforge_data=LIGHT)])
    inner = [box((0, 0, 15.98), (16, 16, 15.98), {'north': face('#all', whole)}), box((0, 0, 0.02), (16, 16, 0.02), {'south': face('#all', whole)}),
             box((15.98, 0, 0), (15.98, 16, 16), {'west': face('#all', whole)}), box((0.02, 0, 0), (0.02, 16, 16), {'east': face('#all', whole)}),
             box((0, 0.02, 0), (16, 0.02, 16), {'up': face('#all', whole)}), box((0, 15.98, 0), (16, 15.98, 16), {'down': face('#all', whole)})]
    model(g, 'template/grate', 'minecraft:block/block', 'cutout', particle='#all', elements=[
        box((0, 0, 0), (16, 16, 16), {f: face('#all', whole, f) for f in ALL_FACES})] + inner)
    lamp_templates(g)


def lamp_templates(g):
    """Standing lamp. The caps are 8 pixels wide, the glass is 6 pixels wide, all lamps share the same fittings."""
    plate, under = (0, 0, 8, 8), (8, 8, 15, 15)
    def around(texture, uv, cull=None):
        return {f: face(texture, uv, cull) for f in SIDE_FACES}
    fittings = [
        box((4, 0, 4), (12, 1, 12), {**around('#cap', (8, 0, 16, 1)), 'down': face('#cap', plate, 'down'), 'up': face('#cap', plate)}),
        box((4, 15, 4), (12, 16, 12), {**around('#cap', (8, 0, 16, 1)), 'up': face('#cap', plate, 'up'), 'down': face('#cap', plate)}),
        box((4.5, 1, 4.5), (11.5, 3, 11.5), {**around('#cap', (8, 2, 15, 4)), 'up': face('#cap', under)}),
        box((4.5, 13, 4.5), (11.5, 15, 11.5), {**around('#cap', (8, 2, 15, 4)), 'down': face('#cap', under)}),
    ]
    pins = [box((7, a, 7), (9, b, 9), {**around('#cap', (0, 8, 2, 11)), end: face('#cap', (0, 8, 2, 10))}) for a, b, end in ((3, 6, 'up'), (10, 13, 'down'))]
    glass = box((5, 3, 5), (11, 13, 11), around('#tube', (0, 0, 6, 10)))
    model(g, 'template/lamp', 'minecraft:block/block', 'translucent', ao=False, particle='#tube', cap='block/lamp_cap', elements=fittings + pins + [glass])
    bright = {'shade': False, 'neoforge_data': LIGHT}
    def behind(a, b, uv):
        return [box((a, 3, a), (b, 13, a), {'south': face('#tube', uv)}, **bright), box((a, 3, b), (b, 13, b), {'north': face('#tube', uv)}, **bright),
                box((a, 3, a), (a, 13, b), {'east': face('#tube', uv)}, **bright), box((b, 3, a), (b, 13, b), {'west': face('#tube', uv)}, **bright)]
    lit = behind(5, 11, (12, 0, 16, 10)) + behind(6, 10, (6, 0, 10, 10)) + [
        box((7, 3, 7), (9, 13, 9), around('#tube', (10, 0, 12, 10)), **bright), box((5, 3, 5), (11, 13, 11), around('#tube', (0, 0, 6, 10)), **bright)]
    model(g, 'template/lamp_lit', 'minecraft:block/block', 'translucent', ao=False, particle='#tube', cap='block/lamp_cap', elements=fittings + lit)


def stack(g, id, side, top):
    g.texture('block/' + id, side)
    g.texture('block/' + id + '_top', top)
    model(g, id, 'atomworks:block/template/crossed_stack', side='block/' + id, top='block/' + id + '_top')
    simple(g, id)


def cube(g, id, canvas):
    g.texture('block/' + id, canvas)
    model(g, id, 'minecraft:block/cube_all', all='block/' + id)
    simple(g, id)


def storage_blocks(g):
    for e in ELEMENTS:
        for id in ids.element_blocks(e):
            shades = art.metal(e['color'])
            if e['kind'] == 'crystal':
                cube(g, id, art.CRYSTALS[ids.crystal_id(e)]())
            elif e['shape'] == 'ingot':
                stack(g, id, *art.ingots(shades))
            elif e['shape'] == 'button':
                cube(g, id, art.arc_plate(shades, e['number']))
            elif e['shape'] == 'bar':
                cube(g, id, art.minted(shades, e['symbol']))
            elif e['shape'] == 'puck':
                cube(g, id, art.drum(e['color'], dark_steel.ramp))
            elif e['shape'] == 'rod':
                side, top = art.big_rods(shades, dark_steel.ramp)
                g.texture('block/' + id, side)
                g.texture('block/' + id + '_top', top)
                model(g, id, 'minecraft:block/cube_column', side='block/' + id, end='block/' + id + '_top')
                simple(g, id)
            else:
                g.texture('block/' + id, art.tank(e['id'], shades))
                g.texture('block/' + id + '_top', art.tank_top(e['id']))
                model(g, id, 'minecraft:block/cube_bottom_top', side='block/' + id, top='block/' + id + '_top', bottom='block/alkali_tank_bottom')
                simple(g, id)
    g.texture('block/alkali_tank_bottom', art.tank_bottom())
    designs = {'stainless_steel': art.polished, 'superalloy': art.honeycomb, 'tungsten_carbide': art.inserts}
    for a in ALLOYS:
        for id in ids.alloy_blocks(a):
            shades = art.metal(ALLOY[a['id']]['color'])
            if a['id'] in designs:
                cube(g, id, designs[a['id']](shades))
            else:
                stack(g, id, *art.beams(shades))


def ore_blocks(g):
    drawn = set()
    for id, (mineral, base, _) in ids.ores().items():
        if mineral not in drawn:
            drawn.add(mineral)
            g.texture('block/ore/' + mineral, art.ORES[mineral]())
        side, end = BASES[base]
        model(g, id, 'atomworks:block/template/ore', 'cutout', side=side, end=end, overlay='block/ore/' + mineral)
        g.blockstate(id, {'': {'model': rl('block/' + id)}})
        g.block_item(id)
        drop = {'item': 'sulfur' if mineral == 'native_sulfur' else mineral, 'fortune': True}
        if mineral in ORE_DROPS:
            drop['min'], drop['max'] = ORE_DROPS[mineral]
        g.loot(id, [drop], silk=id)


def decor(g):
    for id, painter in art.CONNECTED.items():
        g.texture('block/' + id, art.single(painter))
        g.texture('block/' + id + '_connected', art.connected(painter))
        model(g, id, 'minecraft:block/cube_all', 'translucent' if id.endswith('_glass') else None, all='block/' + id)
        simple(g, id)
    cube(g, 'lab_tiles', art.lab_tiles())
    cube(g, 'dark_lab_tiles', art.dark_lab_tiles())
    cube(g, 'hazard_block', art.hazard_block())
    for color in ('red', 'green', 'blue', 'white'):
        id = color + '_led_panel'
        g.texture('block/' + id, art.led_panel(color))
        model(g, id, 'atomworks:block/template/glowing_cube', all='block/' + id)
        simple(g, id)
    g.texture('block/vent_grate', art.vent_grate())
    model(g, 'vent_grate', 'atomworks:block/template/grate', 'cutout', all='block/vent_grate')
    simple(g, 'vent_grate')
    g.animated('block/server_rack_front', [art.server_front(i, 16) for i in range(16)], frametime=5)
    g.texture('block/server_rack_side', art.server_side())
    g.texture('block/server_rack_top', art.server_top())
    model(g, 'server_rack', 'minecraft:block/orientable', front='block/server_rack_front', side='block/server_rack_side', top='block/server_rack_top')
    g.blockstate('server_rack', {'facing=' + f: {'model': rl('block/server_rack'), **({'y': y} if y else {})}
                                 for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))})
    g.block_item('server_rack')
    g.drop_self('server_rack')


def lamps(g):
    g.texture('block/lamp_cap', art.padded(art.lamp_cap()))
    turns = (('x', {'x': 90, 'y': 90}), ('y', {}), ('z', {'x': 90}))
    for id in ids.LAMPS:
        gas = id[:-5]
        filled = gas != 'empty'
        g.texture('block/' + id, art.padded(art.lamp_off(gas if filled else None)))
        model(g, id, 'atomworks:block/template/lamp', 'translucent', tube='block/' + id)
        if filled:
            g.animated('block/' + id + '_lit', [art.padded(art.lamp_lit(gas, i, LIT_FRAMES)) for i in range(LIT_FRAMES)], frametime=2, interpolate=True)
            model(g, id + '_lit', 'atomworks:block/template/lamp_lit', 'translucent', tube='block/' + id + '_lit')
            g.blockstate(id, {'axis=%s,lit=%s' % (axis, str(on).lower()): {'model': rl('block/' + id + ('_lit' if on else '')), **turn}
                              for axis, turn in turns for on in (False, True)})
        else:
            g.blockstate(id, {'axis=' + axis: {'model': rl('block/' + id), **turn} for axis, turn in turns})
        g.block_item(id, 'block/' + id + ('_lit' if filled else ''))
        g.drop_self(id)


def nodules(g):
    id = 'manganese_nodule'
    g.texture('block/' + id, art.nodule_texture())
    names = []
    for n, elements in enumerate(art.nodule_models()):
        name = id + ('_%d' % n if n else '')
        model(g, name, 'minecraft:block/block', ao=False, all='block/' + id, particle='#all', elements=elements)
        names.append(name)
    g.blockstate(id, {'': [{'model': rl('block/' + name), **({'y': y} if y else {})} for name in names for y in (0, 90, 180, 270)]})
    g.asset('models/item/' + id, {'parent': rl('block/' + id), 'display': {
        'gui': {'rotation': [30, 225, 0], 'translation': [0, 4.5, 0], 'scale': [0.95, 0.95, 0.95]},
        'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.5, 0.5, 0.5]},
        'fixed': {'rotation': [-90, 0, 0], 'translation': [0, 0, -5], 'scale': [0.8, 0.8, 0.8]},
        'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 3.5, 1], 'scale': [0.45, 0.45, 0.45]},
        'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 5, 0], 'scale': [0.5, 0.5, 0.5]}}})
    g.drop_self(id)


def build(g):
    templates(g)
    storage_blocks(g)
    ore_blocks(g)
    nodules(g)
    decor(g)
    lamps(g)
