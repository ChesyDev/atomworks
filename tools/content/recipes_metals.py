"""Metal and crystal forms: packing, plates, dust to ingot in furnace, arc furnace and electrolyzer, and all alloys."""
from gen.generator import ALLOYS, ELEMENTS
from gen.ids import crystal_id

INGOTS = {'iron': 'minecraft:iron_ingot', 'copper': 'minecraft:copper_ingot', 'gold': 'minecraft:gold_ingot', 'zinc': 'create:zinc_ingot'}
FURNACE = ('tin', 'lead', 'bismuth', 'antimony', 'nickel', 'cobalt', 'manganese', 'silver', 'cadmium', 'indium', 'thallium', 'gallium', *INGOTS)
MOLTEN_SALT = ('lithium', 'sodium', 'potassium', 'rubidium', 'cesium', 'francium', 'beryllium', 'magnesium', 'calcium', 'strontium', 'barium', 'aluminum',
               'lanthanum', 'cerium', 'praseodymium', 'neodymium')

# Four dusts and one ingot of a more reactive metal, under argon.
REDUCED = {'titanium': 'magnesium', 'zirconium': 'magnesium', 'uranium': 'magnesium', 'vanadium': 'calcium', 'tantalum': 'sodium'}
# One dust and three nuggets of a more reactive metal, under argon.
RARE_REDUCED = {
    'hafnium': 'magnesium', 'scandium': 'calcium', 'yttrium': 'calcium', 'gadolinium': 'calcium', 'terbium': 'calcium', 'dysprosium': 'calcium',
    'holmium': 'calcium', 'erbium': 'calcium', 'thulium': 'calcium', 'lutetium': 'calcium', 'samarium': 'lanthanum', 'europium': 'lanthanum',
    'ytterbium': 'lanthanum', 'thorium': 'calcium', 'promethium': 'calcium', 'neptunium': 'calcium', 'plutonium': 'calcium', 'protactinium': 'barium',
    'curium': 'barium', 'americium': 'lanthanum', 'californium': 'lanthanum', 'actinium': 'lithium', 'berkelium': 'lithium', 'einsteinium': 'lithium',
}
HYDROGEN = ('tungsten', 'molybdenum', 'rhenium', 'technetium')
MELTED = ('platinum', 'palladium', 'rhodium', 'ruthenium', 'iridium', 'osmium', 'polonium')


def packing(g):
    for m in [e for e in ELEMENTS if e['kind'] == 'metal'] + ALLOYS:
        id = m['id']
        if m.get('nugget', True):
            g.shaped(id + '_ingot_from_nuggets', ['###', '###', '###'], {'#': '#c:nuggets/' + id}, id + '_ingot')
            g.shapeless(id + '_nugget', ['#c:ingots/' + id], id + '_nugget', 9)
        if m['block']:
            g.shaped(id + '_block', ['###', '###', '###'], {'#': '#c:ingots/' + id}, id + '_block', category='building')
            g.shapeless(id + '_ingot_from_block', ['#c:storage_blocks/' + id], id + '_ingot', 9)
        if m['plate']:
            g.create_recipe(id + '_plate', 'pressing', ['#c:ingots/' + id], out=[id + '_plate'])
    for e in ELEMENTS:
        if e['kind'] == 'crystal':
            id = crystal_id(e)
            g.create_recipe(id + '_dust', 'crushing', [id], out=[id + '_dust'], time=150)
            if e['block']:
                g.shaped(id + '_block', ['###', '###', '###'], {'#': id}, id + '_block', category='building')
                g.shapeless(id + '_from_block', ['#c:storage_blocks/' + id], id, 9)
        elif e['kind'] in ('metal', 'existing'):
            g.create_recipe(e['id'] + '_dust', 'crushing', ['#c:ingots/' + e['id']], out=[e['id'] + '_dust'], time=200)


def melting(g):
    """No experience, ingots can be crushed to dust again."""
    for id in FURNACE:
        g.smelting(id + '_ingot_from_dust', '#c:dusts/' + id, INGOTS.get(id, id + '_ingot'), xp=0)
    for id in ('sulfur', 'arsenic', 'selenium', 'tellurium'):
        g.smelting(id + '_from_dust', '#c:dusts/' + id, id, xp=0)
    for id in ('iodine', 'astatine'):
        g.create_recipe(id, 'compacting', ['#c:dusts/' + id], out=[id])
    g.create_recipe('graphite', 'compacting', ['#c:dusts/graphite'], out=['graphite'], heat='heated')
    g.create_recipe('graphite_from_coal', 'compacting', ['#c:storage_blocks/coal'], out=[('graphite', 4)], heat='heated')


def electrolysis(g):
    """The salt bath is used up slowly, 500 mB make 10 ingots."""
    def cell(id, item, salt=50, gas=(), duration=200):
        g.machine_recipe(id, 'electrolysis', items=[item], fluids=[('molten_salt', salt)], out=[id.split('_from_')[0]], fluids_out=gas, duration=duration)
    for id in MOLTEN_SALT:
        cell(id + '_ingot', '#c:dusts/' + id)
    cell('aluminum_ingot_from_alumina', 'alumina', gas=[('oxygen', 125)])
    cell('sodium_ingot_from_halite', '#atomworks:minerals/halite', gas=[('chlorine', 250)])
    cell('potassium_ingot_from_sylvite', '#atomworks:minerals/sylvite', gas=[('chlorine', 250)])
    cell('titanium_ingot_from_dust', '#c:dusts/titanium', salt=250, duration=600)
    g.machine_recipe('radium_ingot', 'electrolysis', items=['#c:dusts/radium'], fluids=[('mercury', 50)], out=['radium_ingot'], fluids_out=[('mercury', 40)],
                     duration=400)


def arc_furnace(g):
    def arc(id, items, out, gas=None, amount=100, duration=200, **extra):
        g.machine_recipe(id, 'arc_smelting', items=items, fluids=[(gas, amount)] if gas else (), out=out, duration=duration, **extra)
    for id, metal in REDUCED.items():
        arc(id + '_ingot', [('#c:dusts/' + id, 4), '#c:ingots/' + metal], [(id + '_ingot', 4)], 'argon', 200, 400)
    for id, metal in RARE_REDUCED.items():
        arc(id + '_ingot', ['#c:dusts/' + id, ('#c:nuggets/' + metal, 3)], [id + '_ingot'], 'argon', 50)
    for id in HYDROGEN:
        arc(id + '_ingot', ['#c:dusts/' + id], [id + '_ingot'], 'hydrogen', 125, min_speed=64)
    for id in MELTED:
        arc(id + '_ingot', ['#c:dusts/' + id], [id + '_ingot'])
    for id in ('niobium', 'chromium'):
        arc(id + '_ingot', [('#c:dusts/' + id, 4), '#c:ingots/aluminum'], [(id + '_ingot', 4), 'alumina'], duration=400)

    arc('boron', [('#c:dusts/boron', 4), '#c:ingots/magnesium'], [('boron', 4)], 'argon', 200, 400)
    arc('germanium', ['#c:dusts/germanium'], ['germanium'], 'hydrogen', 125)
    arc('phosphorus', [('#c:dusts/phosphorus', 2), '#minecraft:sand', '#minecraft:coals'], [('phosphorus', 2), ('slag', 1, 0.5)], duration=300)
    arc('phosphorus_from_apatite', [('#atomworks:minerals/apatite', 2), ('#minecraft:sand', 2), '#minecraft:coals'], [('phosphorus', 3), 'slag'], duration=400)
    arc('reinforced_glass', [('#minecraft:sand', 4), '#atomworks:minerals/borax'], [('reinforced_glass', 4)], duration=300)
    arc('silicon_dust', [('#c:gems/quartz', 2), '#minecraft:coals'], [('silicon_dust', 2)], duration=300)
    arc('silicon_dust_from_sand', [('#minecraft:sand', 4), '#minecraft:coals'], [('silicon_dust', 2), 'slag'], duration=400)
    arc('graphite', [('#minecraft:coals', 4)], [('graphite', 4)], 'nitrogen', 100, 400)
    arc('tin_ingot_from_cassiterite', [('#atomworks:minerals/cassiterite', 2), '#minecraft:coals'], [('tin_ingot', 3), ('slag', 1, 0.5)], duration=300)


def alloys(g):
    g.create_recipe('steel_ingot', 'mixing', [('#c:ingots/iron', 2), '#minecraft:coals'], out=[('steel_ingot', 2)], heat='heated')
    g.create_recipe('steel_ingot_from_graphite', 'mixing', [('#c:ingots/iron', 4), '#c:dusts/graphite'], out=[('steel_ingot', 4)], heat='heated')
    g.create_recipe('stainless_steel_ingot', 'mixing', [('#c:ingots/steel', 3), '#c:dusts/chromium', '#c:dusts/nickel'], out=[('stainless_steel_ingot', 4)],
                    heat='heated')

    def melt(id, items, out, gas, amount=100, duration=400, **extra):
        g.machine_recipe(id, 'arc_smelting', items=items, fluids=[(gas, amount)], out=out, duration=duration, **extra)
    melt('steel_ingot', [('create:crushed_raw_iron', 4), '#minecraft:coals'], [('steel_ingot', 4), 'slag'], 'oxygen', 250)
    melt('manganese_steel_ingot', [('#c:ingots/iron', 8), '#c:dusts/manganese', '#c:dusts/graphite'], [('steel_ingot', 9)], 'liquid_oxygen', 50)
    melt('stainless_steel_ingot', [('#c:ingots/steel', 6), ('#c:dusts/chromium', 2), '#c:dusts/nickel'], [('stainless_steel_ingot', 9)], 'argon')
    melt('superalloy_ingot', [('#c:ingots/nickel', 5), ('#c:ingots/chromium', 2), '#c:ingots/niobium', '#c:ingots/molybdenum'], [('superalloy_ingot', 8)],
         'argon', 200, 600)
    melt('superalloy_ingot_from_cobalt', [('#c:ingots/cobalt', 5), ('#c:ingots/chromium', 2), '#c:ingots/tantalum', '#c:ingots/tungsten'],
         [('superalloy_ingot', 8)], 'argon', 200, 600)
    melt('tungsten_carbide_ingot', [('#c:dusts/tungsten', 4), ('#c:dusts/graphite', 4), '#c:dusts/cobalt'], [('tungsten_carbide_ingot', 4)], 'argon',
         min_speed=64)
    melt('neodymium_alloy_ingot', ['#c:ingots/neodymium', ('#c:ingots/iron', 4), '#c:dusts/boron'], [('neodymium_alloy_ingot', 4)], 'argon')
    melt('neodymium_alloy_ingot_from_praseodymium', ['#c:ingots/praseodymium', ('#c:ingots/iron', 4), '#c:dusts/boron'], [('neodymium_alloy_ingot', 4)], 'argon')
    melt('neodymium_alloy_ingot_with_dysprosium', [('#c:ingots/neodymium', 2), ('#c:ingots/iron', 8), '#c:dusts/boron', '#c:nuggets/dysprosium'],
         [('neodymium_alloy_ingot', 10)], 'argon')
    melt('niobium_titanium_ingot', ['#c:ingots/niobium', '#c:ingots/titanium'], [('niobium_titanium_ingot', 2)], 'argon')


def build(g):
    packing(g)
    melting(g)
    electrolysis(g)
    arc_furnace(g)
    alloys(g)
