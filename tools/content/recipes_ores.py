"""From ore block to dust: crushing, washing, smelting, roasting, acid leaching and the centrifuge."""
from gen.ids import ores

XP = ('create:experience_nugget', 1, 0.75)
RUBBLE = {'minecraft:stone': 'minecraft:cobblestone', 'minecraft:deepslate': 'minecraft:cobbled_deepslate'}
# Average hand drop, all other ores drop one.
DROPS = {'halite': 3, 'sylvite': 3, 'borax': 3, 'apatite': 3, 'fluorite': 3, 'native_sulfur': 3, 'cinnabar': 1.5}

CRUSHING = {
    'bauxite': (('alumina', 1), ('alumina', 1, 0.25), ('iron_dust', 1, 0.1), ('gallium_dust', 1, 0.04)),
    'cassiterite': (('tin_dust', 1), ('tin_dust', 1, 0.3), ('indium_dust', 1, 0.03)),
    'galena': (('lead_dust', 1), ('lead_dust', 1, 0.3), ('silver_dust', 1, 0.08), ('bismuth_dust', 1, 0.06), ('thallium_dust', 1, 0.02)),
    'ilmenite': (('titanium_dust', 1), ('iron_dust', 1, 0.4), ('vanadium_dust', 1, 0.06), ('scandium_dust', 1, 0.02)),
    'chromite': (('chromium_dust', 1), ('chromium_dust', 1, 0.2), ('iron_dust', 1, 0.4), ('magnesium_dust', 1, 0.15)),
    'pentlandite': (('nickel_dust', 1), ('nickel_dust', 1, 0.2), ('iron_dust', 1, 0.25), ('cobalt_dust', 1, 0.15), ('palladium_dust', 1, 0.02),
                    ('platinum_dust', 1, 0.02)),
    'wolframite': (('tungsten_dust', 1), ('manganese_dust', 1, 0.4), ('iron_dust', 1, 0.2)),
    'molybdenite': (('molybdenum_dust', 1), ('sulfur_dust', 1, 0.4), ('rhenium_dust', 1, 0.02)),
    'monazite': (('cerium_dust', 1), ('lanthanum_dust', 1, 0.35), ('neodymium_dust', 1, 0.25), ('thorium_dust', 1, 0.2), ('praseodymium_dust', 1, 0.06),
                 ('samarium_dust', 1, 0.04), ('yttrium_dust', 1, 0.04)),
    'pitchblende': (('uranium_dust', 1), ('lead_dust', 1, 0.3), ('thorium_dust', 1, 0.1), ('radium_dust', 1, 0.01), ('protactinium_dust', 1, 0.005),
                    ('actinium_dust', 1, 0.005), ('polonium_dust', 1, 0.005)),
    'coltan': (('niobium_dust', 1), ('tantalum_dust', 1, 0.4), ('manganese_dust', 1, 0.2), ('iron_dust', 1, 0.2)),
    'zircon': (('zirconium_dust', 1), ('silicon_dust', 1, 0.4), ('hafnium_dust', 1, 0.04)),
    'lepidolite': (('lithium_dust', 1), ('alumina', 1, 0.5), ('potassium_dust', 1, 0.2), ('rubidium_dust', 1, 0.06), ('cesium_dust', 1, 0.03)),
    'barite': (('barium_dust', 1), ('sulfur_dust', 1, 0.3), ('strontium_dust', 1, 0.2)),
    'halite': (('sodium_dust', 1),),
    'sylvite': (('potassium_dust', 1), ('sodium_dust', 1, 0.1), ('rubidium_dust', 1, 0.01)),
    'fluorite': (('calcium_dust', 1), ('calcium_dust', 1, 0.2), ('yttrium_dust', 1, 0.01)),
    'borax': (('boron_dust', 1), ('boron_dust', 1, 0.5), ('sodium_dust', 1, 0.3)),
    'apatite': (('phosphorus_dust', 1), ('phosphorus_dust', 1, 0.25), ('calcium_dust', 1, 0.5), ('cerium_dust', 1, 0.02)),
    'stibnite': (('antimony_dust', 1), ('antimony_dust', 1, 0.2), ('sulfur_dust', 1, 0.4), ('arsenic_dust', 1, 0.12)),
    'cinnabar': (('minecraft:red_dye', 2), ('sulfur_dust', 1, 0.4)),
    'iridosmine': (('iridium_dust', 1), ('osmium_dust', 1, 0.6), ('ruthenium_dust', 1, 0.15), ('rhodium_dust', 1, 0.06)),
    'manganese_nodule': (('manganese_dust', 2), ('iron_dust', 1, 0.25), ('nickel_dust', 1, 0.2), ('copper_dust', 1, 0.2), ('cobalt_dust', 1, 0.15)),
}

WASHING = {
    'cassiterite': (('tin_dust', 1), ('tin_dust', 1, 0.2), ('wolframite', 1, 0.05), ('coltan', 1, 0.05)),
    'ilmenite': (('titanium_dust', 1), ('iron_dust', 1, 0.3), ('zircon', 1, 0.08), ('monazite', 1, 0.05)),
    'chromite': (('chromium_dust', 1), ('iron_dust', 1, 0.3), ('platinum_dust', 1, 0.03)),
    'wolframite': (('tungsten_dust', 1), ('manganese_dust', 1, 0.3), ('cassiterite', 1, 0.1)),
    'bauxite': (('alumina', 1), ('minecraft:clay_ball', 1, 0.5), ('ilmenite', 1, 0.05)),
}

SMELTING = {'cassiterite': 'tin_ingot', 'galena': 'lead_ingot', 'pentlandite': 'nickel_ingot', 'stibnite': 'antimony_ingot'}

LEACHING = {
    'bauxite': dict(items=('caustic_soda',), fluids=(('minecraft:water', 500),), heat='heated'),
    'ilmenite': dict(fluids=(('sulfuric_acid', 500),), heat='heated'),
    'pentlandite': dict(fluids=(('sulfuric_acid', 500), ('oxygen', 250))),
    'wolframite': dict(items=(('caustic_soda', 2),), fluids=(('minecraft:water', 500),), heat='heated'),
    'coltan': dict(fluids=(('hydrofluoric_acid', 500),)),
    'zircon': dict(fluids=(('hydrofluoric_acid', 500),), heat='heated'),
    'lepidolite': dict(fluids=(('sulfuric_acid', 500),), heat='heated'),
    'monazite': dict(fluids=(('sulfuric_acid', 500),), heat='heated'),
    'pitchblende': dict(fluids=(('sulfuric_acid', 500), ('oxygen', 250)), extra=(('radon', 20),)),
}

SLURRIES = {
    'bauxite_slurry': (('alumina', 2), ('alumina', 1, 0.5), ('caustic_soda', 1, 0.4), ('iron_dust', 1, 0.3), ('gallium_dust', 1, 0.12), ('scandium_dust', 1, 0.04)),
    'ilmenite_slurry': (('titanium_dust', 2), ('iron_dust', 1, 0.75), ('titanium_dust', 1, 0.25), ('vanadium_dust', 1, 0.2), ('scandium_dust', 1, 0.08)),
    'pentlandite_slurry': (('nickel_dust', 2), ('cobalt_dust', 1, 0.6), ('iron_dust', 1, 0.4), ('copper_dust', 1, 0.3), ('sulfur_dust', 1, 0.3),
                           ('platinum_group_residue', 1, 0.2)),
    'wolframite_slurry': (('tungsten_dust', 2), ('manganese_dust', 1, 0.75), ('caustic_soda', 1, 0.5), ('iron_dust', 1, 0.4), ('tin_dust', 1, 0.1)),
    'coltan_slurry': (('niobium_dust', 1), ('tantalum_dust', 1), ('niobium_dust', 1, 0.6), ('tantalum_dust', 1, 0.2), ('manganese_dust', 1, 0.3),
                      ('iron_dust', 1, 0.3)),
    'zircon_slurry': (('zirconium_dust', 2), ('silicon_dust', 1, 0.75), ('hafnium_dust', 1, 0.25), ('yttrium_dust', 1, 0.05), ('thorium_dust', 1, 0.03)),
    'lepidolite_slurry': (('lithium_dust', 2), ('alumina', 1, 0.75), ('potassium_dust', 1, 0.5), ('rubidium_dust', 1, 0.25), ('cesium_dust', 1, 0.15),
                          ('beryllium_dust', 1, 0.08)),
    'monazite_slurry': (('light_lanthanide_concentrate', 2), ('heavy_lanthanide_concentrate', 1, 0.5), ('phosphorus_dust', 1, 0.5), ('thorium_dust', 1, 0.4),
                        ('uranium_dust', 1, 0.05)),
    'pitchblende_slurry': (('yellowcake', 2), ('lead_dust', 1, 0.4), ('radium_dust', 1, 0.05), ('protactinium_dust', 1, 0.03), ('actinium_dust', 1, 0.025),
                           ('polonium_dust', 1, 0.02)),
    'zinc_leachate': (('zinc_dust', 2), ('cadmium_dust', 1, 0.4), ('indium_dust', 1, 0.15), ('germanium_dust', 1, 0.1), ('gallium_dust', 1, 0.05),
                      ('thallium_dust', 1, 0.03)),
    'platinum_group_slurry': (('platinum_dust', 1, 0.6), ('palladium_dust', 1, 0.6), ('rhodium_dust', 1, 0.2), ('ruthenium_dust', 1, 0.2),
                              ('iridium_dust', 1, 0.08), ('osmium_dust', 1, 0.06)),
}


def ore_blocks(g):
    """Like Create: a crushed ore block gives 1.75 times the hand drop, harder stone 2.25 times."""
    for block, (mineral, stone, _) in ores().items():
        item = 'sulfur' if mineral == 'native_sulfur' else mineral
        soft = stone == 'minecraft:stone'
        amount = DROPS.get(mineral, 1) * (1.75 if soft else 2.25)
        out = [(item, int(amount)), (item, 1, round(amount % 1, 2)), XP, (RUBBLE.get(stone, stone), 1, 0.125)]
        if mineral == 'native_sulfur':
            out.insert(2, ('selenium_dust', 1, 0.08))
        g.create_recipe(block, 'crushing', [block], out=out, time=250 if soft else 350)


def minerals(g):
    for mineral, out in CRUSHING.items():
        g.create_recipe(mineral, 'crushing', ['#atomworks:minerals/' + mineral], out=out, time=300)
    for mineral, out in WASHING.items():
        g.create_recipe(mineral, 'splashing', ['#atomworks:minerals/' + mineral], out=out)
    for mineral, ingot in SMELTING.items():
        g.smelting(ingot + '_from_' + mineral, '#atomworks:minerals/' + mineral, ingot, xp=0.7)
    g.create_recipe('mercury', 'mixing', ['#atomworks:minerals/cinnabar'], out=[('sulfur_dust', 1, 0.4)], fluids_out=[('mercury', 100)], heat='heated')
    g.create_recipe('slag', 'crushing', ['slag'], out=['minecraft:gravel', ('minecraft:iron_nugget', 2, 0.5), ('calcium_dust', 1, 0.1)], time=250)


def leaching(g):
    """Two minerals make 1000 mB of slurry, 500 mB hold what one mineral gives."""
    for mineral, r in LEACHING.items():
        slurry = mineral + '_slurry'
        g.machine_recipe(slurry, 'reacting', items=[('#atomworks:minerals/' + mineral, 2), *r.get('items', ())], fluids=r['fluids'],
                         fluids_out=[(slurry, 1000), *r.get('extra', ())], heat=r.get('heat', 'none'), duration=300)
    g.machine_recipe('zinc_leachate', 'reacting', items=[('create:crushed_raw_zinc', 2)], fluids=[('sulfuric_acid', 500)], fluids_out=[('zinc_leachate', 1000)],
                     duration=300)
    g.machine_recipe('platinum_group_slurry', 'reacting', items=['platinum_group_residue'], fluids=[('aqua_regia', 250)], out=[('silver_dust', 1, 0.2)],
                     fluids_out=[('platinum_group_slurry', 500)], heat='heated', duration=300)
    for slurry, out in SLURRIES.items():
        g.machine_recipe(slurry, 'centrifuging', fluids=[(slurry, 500)], out=out, duration=240)


def lanthanides(g):
    g.machine_recipe('light_lanthanides', 'centrifuging', items=['light_lanthanide_concentrate'], fluids=[('hydrochloric_acid', 100)], duration=240, out=[
        ('cerium_dust', 1, 0.6), ('lanthanum_dust', 1, 0.35), ('neodymium_dust', 1, 0.3), ('praseodymium_dust', 1, 0.12), ('samarium_dust', 1, 0.1),
        ('europium_dust', 1, 0.05)])
    g.machine_recipe('heavy_lanthanides', 'centrifuging', items=['heavy_lanthanide_concentrate'], fluids=[('hydrochloric_acid', 100)], duration=240, out=[
        ('yttrium_dust', 1, 0.6), ('gadolinium_dust', 1, 0.25), ('dysprosium_dust', 1, 0.25), ('erbium_dust', 1, 0.2), ('ytterbium_dust', 1, 0.2),
        ('terbium_dust', 1, 0.1)])
    g.machine_recipe('heaviest_lanthanides', 'centrifuging', items=['heavy_lanthanide_concentrate'], fluids=[('nitric_acid', 100)], duration=240, out=[
        ('terbium_dust', 1, 0.25), ('holmium_dust', 1, 0.25), ('ytterbium_dust', 1, 0.25), ('thulium_dust', 1, 0.2), ('lutetium_dust', 1, 0.15),
        ('scandium_dust', 1, 0.2)])


def direct_leaching(g):
    """Ores without their own slurry go into the centrifuge together with the acid."""
    def spin(id, item, acid, amount, *out, **extra):
        g.machine_recipe(id, 'centrifuging', items=[item], fluids=[(acid, amount)], out=out, duration=240, **extra)
    spin('galena', '#atomworks:minerals/galena', 'nitric_acid', 100, ('lead_dust', 2), ('sulfur_dust', 1, 0.4), ('silver_dust', 1, 0.3), ('bismuth_dust', 1, 0.2),
         ('thallium_dust', 1, 0.08), ('antimony_dust', 1, 0.05))
    spin('iridosmine', '#atomworks:minerals/iridosmine', 'aqua_regia', 100, ('iridium_dust', 1), ('osmium_dust', 1), ('iridium_dust', 1, 0.6),
         ('ruthenium_dust', 1, 0.35), ('rhodium_dust', 1, 0.2), ('platinum_dust', 1, 0.1))
    spin('manganese_nodule', '#atomworks:minerals/manganese_nodule', 'sulfuric_acid', 100, ('manganese_dust', 3), ('nickel_dust', 1, 0.5), ('copper_dust', 1, 0.5),
         ('cobalt_dust', 1, 0.4), ('molybdenum_dust', 1, 0.1), ('cerium_dust', 1, 0.08))
    spin('iron', 'create:crushed_raw_iron', 'hydrochloric_acid', 100, ('iron_dust', 2), ('manganese_dust', 1, 0.1), ('vanadium_dust', 1, 0.05))
    spin('gold', 'create:crushed_raw_gold', 'mercury', 50, ('gold_dust', 2), ('silver_dust', 1, 0.3), fluids_out=[('mercury', 40)])
    spin('anode_sludge', 'anode_sludge', 'sulfuric_acid', 100, ('selenium_dust', 1, 0.5), ('silver_dust', 1, 0.5), ('copper_dust', 1, 0.4),
         ('tellurium_dust', 1, 0.35), ('gold_dust', 1, 0.15), ('platinum_group_residue', 1, 0.1))


def roasting(g):
    def roast(id, items, out, fluids=(), fluids_out=()):
        g.machine_recipe(id, 'reacting', items=items, fluids=fluids, out=out, fluids_out=fluids_out, heat='heated', duration=300)
    roast('roasted_galena', [('#atomworks:minerals/galena', 2)], [('lead_dust', 3), ('silver_dust', 1, 0.25)], [('oxygen', 500)], [('sulfur_dioxide', 500)])
    roast('roasted_molybdenite', [('#atomworks:minerals/molybdenite', 2)], [('molybdenum_dust', 3), ('rhenium_dust', 1, 0.15)], [('oxygen', 750)],
          [('sulfur_dioxide', 500)])
    roast('roasted_stibnite', [('#atomworks:minerals/stibnite', 2)], [('antimony_dust', 3), ('arsenic_dust', 1, 0.5)], [('oxygen', 500)], [('sulfur_dioxide', 500)])
    roast('roasted_cinnabar', [('#atomworks:minerals/cinnabar', 2)], [], [('oxygen', 250)], [('mercury', 500), ('sulfur_dioxide', 250)])
    roast('roasted_barite', [('#atomworks:minerals/barite', 2), '#minecraft:coals'], [('barium_dust', 3), ('strontium_dust', 1, 0.5)], [],
          [('sulfur_dioxide', 250), ('carbon_dioxide', 250)])
    roast('roasted_chromite', [('#atomworks:minerals/chromite', 2), 'caustic_soda'], [('chromium_dust', 3), 'iron_dust'], [('oxygen', 250)])
    roast('digested_apatite', [('#atomworks:minerals/apatite', 2)], [('phosphorus_dust', 3), 'calcium_dust'], [('sulfuric_acid', 250)],
          [('hydrofluoric_acid', 100)])
    roast('digested_borax', [('#atomworks:minerals/borax', 2)], [('boron_dust', 4), 'halite'], [('hydrochloric_acid', 250)])


def build(g):
    ore_blocks(g)
    minerals(g)
    leaching(g)
    lanthanides(g)
    direct_leaching(g)
    roasting(g)
