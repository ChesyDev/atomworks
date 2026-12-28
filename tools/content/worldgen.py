"""Ore veins, manganese nodules and gas vents. The Fabric side of the biome lists is FabricWorldgen.java, check_progression.py compares both."""
from gen.ids import ores

BIOMES = {
    'has_ore/everywhere': ('#minecraft:is_overworld',),
    'has_ore/salts': ('minecraft:desert', '?#forge:is_desert', '?#c:desert', '#minecraft:is_badlands', '#minecraft:is_ocean', '#minecraft:is_beach'),
    'has_ore/laterite': ('#minecraft:is_savanna', '#minecraft:is_jungle', 'minecraft:mangrove_swamp'),
    'has_ore/pegmatite': ('#minecraft:is_mountain', '#minecraft:is_hill', '#minecraft:is_taiga'),
    'has_ore/sediments': ('#minecraft:is_forest', '#minecraft:is_taiga', '#minecraft:is_hill', '#minecraft:is_river', 'minecraft:plains', 'minecraft:sunflower_plains', 'minecraft:snowy_plains', 'minecraft:meadow', '?#forge:is_plains', '?#c:plains', 'minecraft:swamp', 'minecraft:mangrove_swamp', '?#forge:is_swamp', '?#c:swamp'),
    'has_ore/nether': ('#minecraft:is_nether',),
    'has_ore/end': ('minecraft:end_highlands', 'minecraft:end_midlands', 'minecraft:end_barrens',),
    'has_ore/manganese_nodule': ('#minecraft:is_deep_ocean',),
    'has_vent/natural_gas': ('minecraft:desert', '?#forge:is_desert', '?#c:desert', '#minecraft:is_badlands', 'minecraft:plains', 'minecraft:sunflower_plains', 'minecraft:snowy_plains', 'minecraft:meadow', '?#forge:is_plains', '?#c:plains'),
    'has_vent/brimstone': ('minecraft:nether_wastes', 'minecraft:basalt_deltas', 'minecraft:soul_sand_valley'),
}

# Vein size, veins per chunk (or one vein in so many chunks when negative), height curve with lowest and highest y.
VEINS = {
    'has_ore/everywhere': {
        'cassiterite': (9, 3, 'trapezoid', -16, 96), 'galena': (9, 3, 'trapezoid', -56, 56), 'pentlandite': (9, 3, 'trapezoid', -72, 32),
        'chromite': (9, 2, 'trapezoid', -88, 16), 'ilmenite': (9, 2, 'trapezoid', -64, 64), 'stibnite': (7, 2, 'trapezoid', -32, 64),
        'wolframite': (6, 2, 'uniform', -64, 0), 'molybdenite': (6, 2, 'uniform', -64, 0), 'pitchblende': (5, 2, 'uniform', -64, -16)},
    'has_ore/salts': {
        'halite': (32, -4, 'uniform', -16, 56), 'sylvite': (24, -4, 'uniform', -32, 48), 'borax': (16, -3, 'uniform', 16, 80), 'barite': (12, 1, 'trapezoid', -32, 64)},
    'has_ore/laterite': {'bauxite': (24, 1, 'uniform', 40, 100)},
    'has_ore/pegmatite': {
        'lepidolite': (10, 2, 'trapezoid', -16, 144), 'coltan': (8, 3, 'trapezoid', -64, 96), 'monazite': (9, 3, 'trapezoid', -32, 112),
        'zircon': (8, 2, 'trapezoid', -32, 112)},
    'has_ore/sediments': {'fluorite': (8, 2, 'trapezoid', -40, 72), 'apatite': (9, 1, 'trapezoid', 0, 88)},
    'has_ore/nether': {'cinnabar': (8, 6, 'uniform', 10, 118), 'native_sulfur': (17, 4, 'uniform', 10, 118)},
    'has_ore/end': {'iridosmine': (5, 6, 'uniform', 8, 72)},
}
BURIED = {'pitchblende': 0.5, 'iridosmine': 0.3}
TARGETS = {
    'minecraft:stone': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:stone_ore_replaceables'},
    'minecraft:deepslate': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:deepslate_ore_replaceables'},
    'minecraft:netherrack': {'predicate_type': 'minecraft:block_match', 'block': 'minecraft:netherrack'},
    'minecraft:end_stone': {'predicate_type': 'minecraft:block_match', 'block': 'minecraft:end_stone'},
}
SPREAD = {'type': 'minecraft:in_square'}
HAS_BIOME = {'type': 'minecraft:biome'}


def rarity(chance):
    return {'type': 'minecraft:rarity_filter', 'chance': chance}


def surface(heightmap):
    return {'type': 'minecraft:heightmap', 'heightmap': heightmap}


def only_where(*predicates):
    return {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:all_of', 'predicates': list(predicates)}}


def block_is(blocks):
    return {'type': 'minecraft:matching_blocks', 'blocks': blocks}


def simple_block(block, **properties):
    state = {'Name': 'atomworks:' + block}
    if properties:
        state['Properties'] = properties
    return {'type': 'minecraft:simple_block', 'config': {'to_place': {'type': 'minecraft:simple_state_provider', 'state': state}}}


def feature(g, id, configured, placement):
    g.data('worldgen/configured_feature/' + id, configured)
    g.data('worldgen/placed_feature/' + id, {'feature': 'atomworks:' + id, 'placement': placement})


def add_to_biomes(g, biomes, step, features):
    g.data('forge/biome_modifier/' + biomes.replace('/', '_'), {
        'type': 'forge:add_features', 'biomes': '#atomworks:' + biomes, 'features': ['atomworks:' + f for f in features], 'step': step}, loader='forge')


def veins(g):
    blocks = {}
    for block, (mineral, stone, _) in ores().items():
        blocks.setdefault(mineral, []).append({'state': {'Name': 'atomworks:' + block}, 'target': TARGETS[stone]})
    for biomes, minerals in VEINS.items():
        for mineral, (size, count, curve, low, high) in minerals.items():
            feature(g, 'ore_' + mineral, {
                'type': 'minecraft:ore', 'config': {'discard_chance_on_air_exposure': BURIED.get(mineral, 0.0), 'size': size, 'targets': blocks[mineral]}}, [
                {'type': 'minecraft:count', 'count': count} if count > 0 else rarity(-count), SPREAD,
                {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:' + curve, 'min_inclusive': {'absolute': low}, 'max_inclusive': {'absolute': high}}},
                HAS_BIOME])
        add_to_biomes(g, biomes, 'underground_ores', ['ore_' + mineral for mineral in minerals])


def nodules(g):
    on_floor = only_where(block_is('minecraft:water'), {'type': 'minecraft:has_sturdy_face', 'offset': [0, -1, 0], 'direction': 'up'})
    feature(g, 'manganese_nodules', {'type': 'minecraft:random_patch', 'config': {
        'feature': {'feature': simple_block('manganese_nodule', waterlogged='true'), 'placement': [on_floor]}, 'tries': 24, 'xz_spread': 6, 'y_spread': 2}},
            [rarity(4), SPREAD, surface('OCEAN_FLOOR_WG'), HAS_BIOME])
    add_to_biomes(g, 'has_ore/manganese_nodule', 'vegetal_decoration', ['manganese_nodules'])


def vents(g):
    """The vent replaces the top block of the ground, so it lies flush with it."""
    on_ground = only_where(block_is('minecraft:air'), {'type': 'minecraft:solid', 'offset': [0, -1, 0]})
    into_ground = {'type': 'minecraft:random_offset', 'xz_spread': 0, 'y_spread': -1}
    feature(g, 'natural_gas_vent', simple_block('natural_gas_vent'), [rarity(48), SPREAD, surface('WORLD_SURFACE_WG'), on_ground, into_ground, HAS_BIOME])
    feature(g, 'brimstone_vent', simple_block('brimstone_vent'), [
        rarity(20), {'type': 'minecraft:count_on_every_layer', 'count': 1}, on_ground, into_ground, HAS_BIOME])
    add_to_biomes(g, 'has_vent/natural_gas', 'local_modifications', ['natural_gas_vent'])
    add_to_biomes(g, 'has_vent/brimstone', 'local_modifications', ['brimstone_vent'])


def build(g):
    for tag, biomes in BIOMES.items():
        g.tag('worldgen/biome', tag, *biomes)
    veins(g)
    nodules(g)
    vents(g)
