"""Common tags for all materials, element samples, ores, tools and block properties."""
from gen import ids
from gen.generator import ALLOYS, ELEMENTS, FLUIDS, FORGE_NAMES, MINERALS, fabric_name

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
ARMOR = ('helmet', 'chestplate', 'leggings', 'boots')
BASE_METALS = {
    'minecraft:%s': ('ingots/copper', 'ingots/gold', 'ingots/iron', 'nuggets/gold', 'nuggets/iron', 'storage_blocks/coal', 'storage_blocks/copper', 'storage_blocks/diamond',
                     'storage_blocks/gold', 'storage_blocks/iron'),
    'create:%s': ('ingots/zinc', 'nuggets/zinc', 'nuggets/copper', 'storage_blocks/zinc', 'plates/brass', 'plates/copper', 'plates/iron')}
OTHER_BASICS = {
    'plates/gold': 'create:golden_sheet', 'dusts/redstone': 'minecraft:redstone', 'dyes/black': 'minecraft:black_dye', 'dyes/white': 'minecraft:white_dye',
    'gems/diamond': 'minecraft:diamond', 'gems/emerald': 'minecraft:emerald', 'gems/quartz': 'minecraft:quartz', 'glass_blocks/colorless': 'minecraft:glass',
    'glass_panes/colorless': 'minecraft:glass_pane', 'gravels': 'minecraft:gravel', 'rods/wooden': 'minecraft:stick'}
BASIC_NAMES = {'glass_blocks/colorless': 'Colorless Glass', 'glass_panes/colorless': 'Colorless Glass Panes', 'gravels': 'Gravel', 'rods/wooden': 'Wooden Rods', 'stripped_logs': 'Stripped Logs',
               'stripped_woods': 'Stripped Wood', 'gems/quartz': 'Quartz', 'gems/diamond': 'Diamonds', 'gems/emerald': 'Emeralds'}
ITEM_FORMS = {'ingots': 'ingot', 'nuggets': 'nugget', 'plates': 'sheet', 'storage_blocks': 'block'}
WOODS = ('oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry')


def common(g, folder, id, value, label, registries=('items',)):
    """Adds a value to folder/id, links it to the parent tag and names the tag for recipe viewers."""
    for registry in registries:
        g.material_tag(registry, '%s/%s' % (folder, id), value)
        g.material_tag(registry, folder, '#%s/%s' % (folder, id))
        g.lang('tag.%s.atomworks.%s.%s' % (registry[:-1], folder, id), label)


def shared(g, registry, tag, *values):
    """Adds to a tag of the game or of Create. The entries are optional, a missing block of ours must never break such a tag."""
    g.tag(registry, tag, *('?' + v for v in values))


def storage_block(g, id, name):
    common(g, 'storage_blocks', id, id + '_block', 'Blocks of ' + name, ('items', 'blocks'))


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
            sample.append('#%s/%s' % (FORMS[form], item[:-len(form) - 1]))
    if e['block']:
        storage_block(g, base, ids.CRYSTAL_NAME.get(id, name))
        sample.append('#storage_blocks/' + base)
    if e['kind'] == 'existing':
        sample += ['#%s/%s' % (folder, id) for folder in ('ingots', 'nuggets', 'storage_blocks')]
        if id in SHEETS:
            sample.append('#plates/' + id)
    if id == 'carbon':
        sample += ['#minecraft:coals', '#storage_blocks/coal', '#gems/diamond', '#storage_blocks/diamond']
    if sample:
        g.tag('items', 'elements/' + id, *sample)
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
        g.material_tag('items', tag, id)
        g.lang('tag.item.atomworks.' + tag.replace('/', '.'), name)


def basic_tags(g):
    """Vanilla and Create materials. The loaders and Create only fill their own tags, so ours get the plain item and both of those."""
    basics = dict(OTHER_BASICS)
    for item, tags in BASE_METALS.items():
        for tag in tags:
            folder, metal = tag.split('/')
            basics[tag] = item % (metal + '_' + ITEM_FORMS[folder])
    for tag, item in basics.items():
        g.tag('items', tag, item, '?#forge:' + FORGE_NAMES.get(tag, tag), '?#c:' + fabric_name(tag))
        folder, _, metal = tag.partition('/')
        name = 'Blocks of ' + metal.title() if folder == 'storage_blocks' else '%s %s' % (metal.title(), folder.title())
        g.lang('tag.item.atomworks.' + tag.replace('/', '.'), BASIC_NAMES.get(tag, name))
    for tag, forms in (('stripped_logs', ('log', 'stem')), ('stripped_woods', ('wood', 'hyphae'))):
        blocks = ['minecraft:stripped_%s_%s' % (wood, forms[0]) for wood in WOODS] + ['minecraft:stripped_%s_%s' % (wood, forms[1]) for wood in ('crimson', 'warped')]
        g.lang('tag.item.atomworks.' + tag, BASIC_NAMES[tag])
        g.tag('items', tag, *blocks, '?#forge:' + FORGE_NAMES.get(tag, tag), '?#c:' + fabric_name(tag))


def ore_tags(g):
    for block, (mineral, stone, _) in ids.ores().items():
        name = next(m['name'] for m in MINERALS if m['id'] == mineral)
        common(g, 'ores', mineral, block, name + ' Ores', ('items', 'blocks'))
        for registry in ('items', 'blocks'):
            g.tag(registry, 'forge:ores_in_ground/' + STONES[stone], block)
            g.tag(registry, 'c:%s_ores_in_ground' % STONES[stone], block)
        if mineral in IRON_TOOL_ORES:
            shared(g, 'blocks', 'minecraft:needs_iron_tool', block)
        elif mineral in DIAMOND_TOOL_ORES:
            shared(g, 'blocks', 'minecraft:needs_diamond_tool', block)
        else:
            shared(g, 'blocks', 'minecraft:needs_stone_tool', block)
    for m in MINERALS:
        id = 'sulfur' if m['id'] == 'native_sulfur' else m['id']
        g.tag('items', 'minerals/' + m['id'], id)
        g.tag('items', 'minerals', '#atomworks:minerals/' + m['id'])
        g.lang('tag.item.atomworks.minerals.' + m['id'], m['name'])
        if id in GEMS:
            g.material_tag('items', 'gems/' + id, id)
            g.tag('items', 'minerals/' + id, '?#gems/' + id)
            g.lang('tag.item.atomworks.gems.' + id, m['name'])
    g.lang('tag.item.atomworks.minerals', 'Minerals')


def block_tags(g):
    shared(g, 'blocks', 'minecraft:mineable/pickaxe', *ids.all_blocks())
    for id in [e['id'] for e in ELEMENTS] + [a['id'] for a in ALLOYS]:
        id = ids.CRYSTAL_ITEM.get(id, id)
        if id + '_block' in ids.all_blocks():
            shared(g, 'blocks', 'minecraft:needs_iron_tool' if id in HARD_BLOCKS else 'minecraft:needs_stone_tool', id + '_block')
    shared(g, 'blocks', 'minecraft:beacon_base_blocks', *(id + '_block' for id in BEACON_BLOCKS))
    shared(g, 'blocks', 'minecraft:infiniburn_overworld', 'sulfur_block', 'phosphorus_block')
    for registry in ('items', 'blocks'):
        shared(g, registry, 'forge:glass', *GLASS)
        shared(g, registry, 'c:glass_blocks', *GLASS)
        shared(g, registry, 'create:casing', 'stainless_steel_casing', 'titanium_casing', 'lead_lined_casing')
    shared(g, 'blocks', 'minecraft:impermeable', *GLASS)
    shared(g, 'blocks', 'create:fan_transparent', 'vent_grate')
    movable = [id for id in ids.MACHINES if not id.endswith('_vent')]
    shared(g, 'blocks', 'create:wrench_pickup', *movable, *ids.LAMPS, *(id for id in ids.DECOR if id.endswith(('_panel', '_grate', '_rack'))))


def equipment_tags(g):
    for tool in ('sword', 'pickaxe', 'axe', 'shovel', 'hoe'):
        found = [m + '_' + tool for m in ('titanium', 'tungsten_carbide') if m + '_' + tool in ids.EQUIPMENT]
        shared(g, 'items', 'minecraft:%ss' % tool, *found)
    for piece in ARMOR:
        shared(g, 'items', 'minecraft:trimmable_armor', 'titanium_' + piece, 'hazmat_' + piece)
        shared(g, 'items', 'minecraft:freeze_immune_wearables', 'hazmat_' + piece)
        g.tag('items', 'radiation_armor', 'hazmat_' + piece)
    g.lang('tag.item.atomworks.radiation_armor', 'Radiation Protection')
    shared(g, 'items', 'minecraft:beacon_payment_items', *(id + '_ingot' for id in BEACON_INGOTS))
    shared(g, 'items', 'minecraft:piglin_loved', 'gold_dust')


def build(g):
    material_tags(g)
    basic_tags(g)
    ore_tags(g)
    block_tags(g)
    equipment_tags(g)
    g.material_tag('fluids', 'gaseous', *(f['id'] for f in FLUIDS if f['kind'] == 'gas'))
