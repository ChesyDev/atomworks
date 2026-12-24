"""Gases and liquids: air separation, electrolysis of water and salts, acids, ammonia, polymers, silicon, turbine fuels and small extras for vanilla."""

WATER = 'minecraft:water'
PIGMENTS = {'titanium': 'white', 'cobalt': 'blue', 'cadmium': 'yellow', 'chromium': 'green', 'manganese': 'purple', 'lead': 'orange'}


def cryogenics(g):
    for gas, liquid, speed, duration in (('air', 'liquid_air', 32, 100), ('nitrogen', 'liquid_nitrogen', 32, 100), ('oxygen', 'liquid_oxygen', 32, 100),
                                         ('hydrogen', 'liquid_hydrogen', 96, 200), ('helium', 'liquid_helium', 128, 300)):
        g.machine_recipe(liquid, 'liquefaction', fluids=[(gas, 1000)], fluids_out=[(liquid, 250)], min_speed=speed, duration=duration)


def distillation(g):
    """Outputs from the bottom tray to the top one, so from the highest to the lowest boiling point."""
    def column(id, amount, *fluids, out=(), duration=200):
        g.machine_recipe(id.split(':')[-1], 'distillation', fluids=[(id, amount)], out=out, fluids_out=fluids, duration=duration)
    column('liquid_air', 250, ('oxygen', 210), ('argon', 40), ('nitrogen', 730), ('noble_gas_mix', 20), duration=100)
    column('noble_gas_mix', 200, ('xenon', 20), ('krypton', 30), ('argon', 40), ('neon', 60), ('helium', 50))
    column('nether_air', 1000, ('sulfur_dioxide', 350), ('radon', 10), ('carbon_dioxide', 500), ('nitrogen', 140))
    column('end_air', 1000, ('xenon', 60), ('tritium', 5), ('hydrogen', 535), ('helium', 400))
    column('natural_gas', 1000, ('carbon_dioxide', 80), ('methane', 880), ('helium', 40))
    column('seawater', 1000, ('bittern', 50), (WATER, 900), out=[('halite', 1, 0.5)])
    column('brine', 500, (WATER, 450), out=['halite'])
    column(WATER, 1000, ('heavy_water', 20), (WATER, 960), duration=300)
    column('liquid_hydrogen', 250, ('deuterium', 10), ('hydrogen', 980))


def electrolysis(g):
    """The first fluid forms at the cathode, the second one at the anode."""
    def cell(id, fluids, fluids_out=(), out=(), items=(), duration=200):
        g.machine_recipe(id, 'electrolysis', items=items, fluids=fluids, out=out, fluids_out=fluids_out, duration=duration)
    cell('water', [(WATER, 250)], [('hydrogen', 250), ('oxygen', 125)], duration=400)
    cell('heavy_water', [('heavy_water', 250)], [('deuterium', 250), ('oxygen', 125)], duration=600)
    cell('brine', [('brine', 500)], [('hydrogen', 250), ('chlorine', 250)], ['caustic_soda'])
    cell('seawater', [('seawater', 1000)], [('hydrogen', 250), ('chlorine', 100)], [('caustic_soda', 1, 0.25), ('magnesium_dust', 1, 0.1)], duration=400)
    cell('hydrochloric_acid', [('hydrochloric_acid', 500)], [('hydrogen', 250), ('chlorine', 250)], duration=300)
    cell('hydrofluoric_acid', [('hydrofluoric_acid', 500)], [('hydrogen', 250), ('fluorine', 250)])
    cell('bittern', [('bittern', 500)], [('chlorine', 250)], ['magnesium_ingot'], duration=300)
    cell('copper_refining', [('sulfuric_acid', 50)], out=[('minecraft:copper_ingot', 2), ('anode_sludge', 1, 0.3)], items=['create:crushed_raw_copper'])


def salts(g):
    g.create_recipe('brine', 'mixing', ['#atomworks:minerals/halite'], [(WATER, 500)], fluids_out=[('brine', 500)])
    g.create_recipe('molten_salt', 'mixing', [('#atomworks:minerals/halite', 2), '#atomworks:minerals/sylvite', '#atomworks:minerals/fluorite'],
                    fluids_out=[('molten_salt', 500)], heat='heated')
    g.machine_recipe('bittern', 'centrifuging', fluids=[('bittern', 500)], fluids_out=[(WATER, 400)], duration=240, out=[
        ('magnesium_dust', 1), ('potassium_dust', 1, 0.5), ('lithium_dust', 1, 0.25), ('boron_dust', 1, 0.15), ('iodine_dust', 1, 0.15), ('strontium_dust', 1, 0.05)])


def reactor(g):
    def react(id, items=(), fluids=(), out=(), fluids_out=(), heat='none', duration=200, **extra):
        g.machine_recipe(id, 'reacting', items=items, fluids=fluids, out=out, fluids_out=fluids_out, heat=heat, duration=duration, **extra)

    react('sulfur_dioxide', ['#c:dusts/sulfur'], [('oxygen', 500)], fluids_out=[('sulfur_dioxide', 500)], duration=100)
    react('sulfur_dioxide_from_air', ['#c:dusts/sulfur'], [('air', 1000)], fluids_out=[('sulfur_dioxide', 500), ('nitrogen', 750)])
    react('sulfuric_acid_lead_chamber', fluids=[('sulfur_dioxide', 500), ('air', 1000), (WATER, 500)], fluids_out=[('sulfuric_acid', 250)],
          catalyst='#c:plates/lead', duration=600)
    react('sulfuric_acid', fluids=[('sulfur_dioxide', 500), ('oxygen', 250), (WATER, 500)], fluids_out=[('sulfuric_acid', 500)], catalyst='#c:dusts/vanadium',
          heat='heated')
    react('hydrochloric_acid', fluids=[('hydrogen', 250), ('chlorine', 250), (WATER, 250)], fluids_out=[('hydrochloric_acid', 500)])
    react('hydrochloric_acid_from_halite', [('#atomworks:minerals/halite', 2)], [('sulfuric_acid', 250)], ['sodium_dust'], [('hydrochloric_acid', 500)], 'heated')
    react('hydrofluoric_acid', ['#atomworks:minerals/fluorite'], [('sulfuric_acid', 250)], [('calcium_dust', 1, 0.75)], [('hydrofluoric_acid', 500)], 'heated')
    react('ammonia', fluids=[('nitrogen', 250), ('hydrogen', 750)], fluids_out=[('ammonia', 500)], catalyst='#c:dusts/iron', heat='heated', duration=300)
    react('ammonia_with_ruthenium', fluids=[('nitrogen', 250), ('hydrogen', 750)], fluids_out=[('ammonia', 500)], catalyst='#c:dusts/ruthenium')
    react('nitric_acid', fluids=[('ammonia', 250), ('oxygen', 500)], fluids_out=[('nitric_acid', 250), (WATER, 250)], catalyst='#c:dusts/platinum', heat='heated')
    react('nitric_acid_with_rhodium', fluids=[('ammonia', 250), ('oxygen', 500)], fluids_out=[('nitric_acid', 250), (WATER, 250)], catalyst='#c:dusts/rhodium',
          heat='heated', duration=100)
    react('aqua_regia', fluids=[('nitric_acid', 100), ('hydrochloric_acid', 300)], fluids_out=[('aqua_regia', 400)], duration=100)
    react('bromine', fluids=[('bittern', 500), ('chlorine', 100)], out=[('iodine_dust', 1, 0.4)], fluids_out=[('bromine', 100), ('brine', 400)])
    react('molten_salt', [('#c:dusts/lithium', 2), '#c:dusts/beryllium'], [('hydrofluoric_acid', 500)], fluids_out=[('molten_salt', 2000)], heat='heated')
    react('beryllium_from_emerald', ['#c:gems/emerald'], [('sulfuric_acid', 250)], ['beryllium_dust', 'alumina'], heat='heated')

    react('carbon_dioxide', ['#minecraft:coals'], [('oxygen', 500)], fluids_out=[('carbon_dioxide', 500)], duration=100)
    react('quicklime', ['#atomworks:carbonates'], out=['calcium_dust'], fluids_out=[('carbon_dioxide', 250)], heat='heated')
    react('steam_reforming', fluids=[('methane', 250), (WATER, 500)], fluids_out=[('hydrogen', 1000), ('carbon_dioxide', 250)], catalyst='#c:dusts/nickel',
          heat='heated')
    react('methane', fluids=[('carbon_dioxide', 250), ('hydrogen', 1000)], fluids_out=[('methane', 250), (WATER, 500)], catalyst='#c:dusts/nickel')
    react('methane_pyrolysis', fluids=[('methane', 250)], out=['graphite_dust'], fluids_out=[('hydrogen', 500)], catalyst='#c:dusts/cobalt', heat='superheated')
    react('hydrogen_recombiner', fluids=[('hydrogen', 250), ('oxygen', 125)], fluids_out=[(WATER, 250)], catalyst='#c:dusts/palladium', duration=60)

    react('polymer_resin', fluids=[('methane', 500), ('ammonia', 250), ('oxygen', 500)], fluids_out=[('polymer_resin', 500), (WATER, 500)],
          catalyst='#c:dusts/bismuth', heat='heated', duration=300)
    react('flame_retardant_polymer', ['#c:dusts/antimony'], [('polymer_resin', 1000), ('bromine', 50)], [('polymer_sheet', 6)])
    react('carbon_fiber', ['polymer_sheet'], [('nitrogen', 125)], ['carbon_fiber'], heat='superheated')
    g.create_recipe('polymer_sheet', 'compacting', fluids=[('polymer_resin', 250)], out=['polymer_sheet'])

    react('chlorosilane', ['#c:dusts/silicon'], [('hydrochloric_acid', 750)], fluids_out=[('chlorosilane', 500), ('hydrogen', 250)], catalyst='#c:dusts/copper',
          heat='heated')
    react('silicon', fluids=[('chlorosilane', 500), ('hydrogen', 250)], out=['silicon'], fluids_out=[('hydrochloric_acid', 750)], heat='superheated', duration=300)

    react('fertilizer', ['#atomworks:minerals/apatite', '#atomworks:minerals/sylvite'], [('ammonia', 250), ('carbon_dioxide', 125)], [('fertilizer', 8)])
    react('gunpowder', ['#c:dusts/potassium', '#c:dusts/sulfur', '#minecraft:coals'], [('nitric_acid', 100)], [('minecraft:gunpowder', 6)])
    react('paper', ['#minecraft:logs', 'caustic_soda'], [(WATER, 500)], [('minecraft:paper', 12)], heat='heated')
    g.tag('item', 'carbonates', 'minecraft:calcite', 'minecraft:dripstone_block', 'create:limestone')
    g.lang('tag.item.atomworks.carbonates', 'Carbonate Rocks')


def turbine_fuels(g):
    """At 8 SU per RPM one mB of hydrogen costs the electrolyzer 819 SU ticks. The turbine gives 768 back, so there is no free power from water."""
    def fuel(gas, amount, exhaust, energy, speed):
        g.machine_recipe(gas, 'turbine_fuel', fluids=[(gas, amount)], fluids_out=[exhaust], energy=energy, speed=speed, duration=20)
    fuel('natural_gas', 80, ('carbon_dioxide', 80), 6144, 128)
    fuel('methane', 80, ('carbon_dioxide', 80), 8192, 128)
    fuel('ammonia', 100, ('nitrogen', 50), 4096, 64)
    fuel('hydrogen', 160, (WATER, 160), 6144, 128)
    fuel('liquid_hydrogen', 120, (WATER, 480), 16384, 256)


def vanilla_extras(g):
    for metal, color in PIGMENTS.items():
        g.create_recipe(metal + '_pigment', 'milling', ['#c:dusts/' + metal], out=[('minecraft:%s_dye' % color, 4)], time=100)
    g.create_recipe('bone_meal', 'mixing', ['#c:dusts/calcium', '#c:dusts/phosphorus'], out=[('minecraft:bone_meal', 6)])
    g.create_recipe('slag_concrete', 'mixing', ['slag', ('#minecraft:sand', 4), ('#c:gravels', 4)], out=[('minecraft:light_gray_concrete_powder', 12)])
    g.create_recipe('packed_ice', 'mixing', fluids=[(WATER, 1000), ('liquid_nitrogen', 100)], out=['minecraft:packed_ice'])
    g.create_recipe('blue_ice', 'filling', ['minecraft:packed_ice'], [('liquid_nitrogen', 500)], out=['minecraft:blue_ice'])
    g.create_recipe('obsidian', 'mixing', fluids=[('minecraft:lava', 1000), ('liquid_nitrogen', 100)], out=['minecraft:obsidian'])


def build(g):
    cryogenics(g)
    distillation(g)
    electrolysis(g)
    salts(g)
    reactor(g)
    turbine_fuels(g)
    vanilla_extras(g)
