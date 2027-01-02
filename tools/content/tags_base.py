"""Common tags for all materials, element samples, ores, tools and block properties."""
from gen import ids
from gen.generator import ALLOYS, ELEMENTS, FLUIDS, MINERALS

FORMS = {'ingot': 'ingots', 'nugget': 'nuggets', 'dust': 'dusts', 'plate': 'plates'}
SHEETS = ('iron', 'copper', 'gold')
STONES = {'minecraft:stone': 'stone', 'minecraft:deepslate': 'deepslate', 'minecraft:netherrack': 'netherrack', 'minecraft:end_stone': 'end_stone'}
GEMS = ('fluorite', 'apatite', 'cinnabar', 'zircon')

IRON_TOOL_ORES = ('ilmenite', 'chromite', 'pentlandite', 'wolframite', 'molybdenite', 'monazite', 'pitchblende', 'coltan', 'zircon', 'lepidolite')
DIAMOND_TOOL_ORES = ('iridosmine',)
HARD_BLOCKS = ('titanium', 'chromium', 'tungsten', 'osmium', 'iridium', 'rhenium', 'tantalum', 'superalloy', 'tungsten_carbide')
BEACON_BLOCKS = ('steel', 'stainless_steel', 'superalloy', 'tungsten_carbide', 'titanium', 'tungsten', 'silver', 'platinum', 'palladium', 'rhodium',
                 'osmium', 'iridium')
BEACON_INGOTS = ('titanium', 'platinum', 'palladium', 'rhodium', 'iridium')
GLASS = ('reinforced_glass', 'lead_glass', 'fusion_glass')
ARMOR = {'head_armor': 'helmet', 'chest_armor': 'chestplate', 'leg_armor': 'leggings', 'foot_armor': 'boots'}


def common(g, folder, id, value, label, registries=('item',)):
    """Adds a value to c:folder/id, links it to the parent tag and names the tag for recipe viewers."""
    for registry in registries:
        g.tag(registry, 'c:%s/%s' % (folder, id), value)
        g.tag(registry, 'c:' + folder, '#c:%s/%s' % (folder, id))
        g.lang('tag.%s.c.%s.%s' % (registry, folder, id), label)


def shared(g, registry, tag, *values):
    """Adds to a tag of the game or of Create. The entries are optional, a missing block of ours must never break such a tag."""
    g.tag(registry, tag, *('?' + v for v in values))


def storage_block(g, id, name):
    common(g, 'storage_blocks', id, id + '_block', 'Blocks of ' + name, ('item', 'block'))


def element_tags(g, e):
    id, name = e['id'], e['name']
    base = ids.crystal_id(e)
    sample = []
    if e['kind'] == 'crystal':
        sample.append(base)
    if e['kind'] == 'trapped':
        sample.append(id + '_ion_trap')
    for item, label in ids.element_items(e).items():
        form = item.rsplit('_', 1)[-1]
        if form in FORMS:
            common(g, FORMS[form], item[:-len(form) - 1], item, label + 's')
            sample.append('#c:%s/%s' % (FORMS[form], item[:-len(form) - 1]))
    if e['block']:
        storage_block(g, base, ids.CRYSTAL_NAME.get(id, name))
        sample.append('#c:storage_blocks/' + base)
    if e['kind'] == 'existing':
        sample += ['#c:%s/%s' % (folder, id) for folder in ('ingots', 'nuggets', 'storage_blocks')]
        if id in SHEETS:
            sample.append('#c:plates/' + id)
    if id == 'carbon':
        sample += ['#minecraft:coals', '#c:storage_blocks/coal', '#c:gems/diamond', '#c:storage_blocks/diamond']
    if sample:
        g.tag('item', 'elements/' + id, *sample)
        g.lang('tag.item.atomworks.elements.' + id, name + ' Samples')


def material_tags(g):
    for e in ELEMENTS:
        element_tags(g, e)
    for a in ALLOYS:
        for item, label in ids.alloy_items(a).items():
            form = item.rsplit('_', 1)[-1]
            common(g, FORMS[form], a['id'], item, label + 's')
        if a['block']:
            storage_block(g, a['id'], a['name'])
    for tag, id, name in (('gems/sulfur', 'sulfur', 'Sulfur'), ('silicon', 'silicon', 'Silicon')):
        g.tag('item', 'c:' + tag, id)
        g.lang('tag.item.c.' + tag.replace('/', '.'), name)


def ore_tags(g):
    for block, (mineral, stone, _) in ids.ores().items():
        name = next(m['name'] for m in MINERALS if m['id'] == mineral)
        common(g, 'ores', mineral, block, name + ' Ores', ('item', 'block'))
        for registry in ('item', 'block'):
            g.tag(registry, 'c:ores_in_ground/' + STONES[stone], block)
        if mineral in IRON_TOOL_ORES:
            shared(g, 'block', 'minecraft:needs_iron_tool', block)
        elif mineral in DIAMOND_TOOL_ORES:
            shared(g, 'block', 'minecraft:needs_diamond_tool', block)
        else:
            shared(g, 'block', 'minecraft:needs_stone_tool', block)
    for m in MINERALS:
        id = 'sulfur' if m['id'] == 'native_sulfur' else m['id']
        g.tag('item', 'minerals/' + m['id'], id)
        g.tag('item', 'minerals', '#atomworks:minerals/' + m['id'])
        g.lang('tag.item.atomworks.minerals.' + m['id'], m['name'])
        if id in GEMS:
            g.tag('item', 'c:gems/' + id, id)
            g.tag('item', 'minerals/' + id, '?#c:gems/' + id)
            g.lang('tag.item.c.gems.' + id, m['name'])
    g.lang('tag.item.atomworks.minerals', 'Minerals')
    for registry in ('item', 'block'):
        g.lang('tag.%s.c.ores_in_ground.end_stone' % registry, 'End Stone Ores')


def block_tags(g):
    shared(g, 'block', 'minecraft:mineable/pickaxe', *ids.all_blocks(), *ids.SHIP_MACHINES)
    for id in [e['id'] for e in ELEMENTS] + [a['id'] for a in ALLOYS]:
        id = ids.CRYSTAL_ITEM.get(id, id)
        if id + '_block' in ids.all_blocks():
            shared(g, 'block', 'minecraft:needs_iron_tool' if id in HARD_BLOCKS else 'minecraft:needs_stone_tool', id + '_block')
    shared(g, 'block', 'minecraft:beacon_base_blocks', *(id + '_block' for id in BEACON_BLOCKS))
    shared(g, 'block', 'minecraft:infiniburn_overworld', 'sulfur_block', 'phosphorus_block')
    for registry in ('item', 'block'):
        shared(g, registry, 'c:glass_blocks', *GLASS)
        shared(g, registry, 'create:casing', 'stainless_steel_casing', 'titanium_casing', 'lead_lined_casing', 'reactor_casing')
    shared(g, 'block', 'minecraft:impermeable', *GLASS)
    shared(g, 'block', 'create:fan_transparent', 'vent_grate')
    movable = [id for id in ids.MACHINES if not id.endswith('_vent')]
    shared(g, 'block', 'create:wrench_pickup', *movable, *ids.SHIP_MACHINES, *ids.LAMPS, *(id for id in ids.DECOR if id.endswith(('_panel', '_grate', '_rack'))))


def equipment_tags(g):
    for tool in ('sword', 'pickaxe', 'axe', 'shovel', 'hoe'):
        found = [m + '_' + tool for m in ('titanium', 'tungsten_carbide') if m + '_' + tool in ids.EQUIPMENT]
        shared(g, 'item', 'minecraft:%ss' % tool, *found)
        if tool == 'pickaxe':
            shared(g, 'item', 'c:tools/mining_tool', *found, 'plasma_cutter')
        if tool in ('sword', 'axe'):
            shared(g, 'item', 'c:tools/melee_weapon', *found)
    for tag, piece in ARMOR.items():
        shared(g, 'item', 'minecraft:' + tag, 'titanium_' + piece, 'hazmat_' + piece)
        shared(g, 'item', 'minecraft:freeze_immune_wearables', 'hazmat_' + piece)
        g.tag('item', 'radiation_armor', 'hazmat_' + piece)
    shared(g, 'item', 'minecraft:chest_armor', 'hydrogen_jetpack')
    g.lang('tag.item.atomworks.radiation_armor', 'Radiation Protection')
    shared(g, 'item', 'minecraft:beacon_payment_items', *(id + '_ingot' for id in BEACON_INGOTS))
    shared(g, 'item', 'minecraft:piglin_loved', 'gold_dust')


def build(g):
    material_tags(g)
    ore_tags(g)
    block_tags(g)
    equipment_tags(g)
    g.tag('fluid', 'c:gaseous', *(f['id'] for f in FLUIDS if f['kind'] == 'gas'))
