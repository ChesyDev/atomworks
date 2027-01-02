"""Uranium enrichment, fuel rods, reprocessing, irradiation, decay, the accelerator and fusion."""

RODS = {'uranium': (24000, 4), 'mox': (24000, 6), 'thorium': (48000, 3)}

# Target in the core, product, flux ticks.
IRRADIATION = (
    ('#c:ingots/bismuth', 'polonium_ingot', 12000), ('#c:ingots/thorium', 'protactinium_ingot', 9000), ('#c:ingots/uranium', 'neptunium_ingot', 9000),
    ('depleted_uranium', 'plutonium_ingot', 12000), ('#c:ingots/neptunium', 'plutonium_ingot', 9000), ('#c:ingots/plutonium', 'americium_ingot', 15000),
    ('#c:ingots/americium', 'curium_ingot', 15000), ('#c:ingots/curium', ('berkelium_nugget', 3), 18000), ('#c:ingots/berkelium', 'californium_ingot', 18000),
    ('#c:ingots/californium', ('einsteinium_nugget', 3), 24000), ('#c:ingots/radium', 'actinium_ingot', 9000),
    ('#c:ingots/molybdenum', ('technetium_nugget', 3), 12000), ('#c:ingots/technetium', 'ruthenium_ingot', 12000),
    ('#c:ingots/tungsten', ('rhenium_nugget', 3), 12000), ('#atomworks:minerals/cinnabar', 'minecraft:gold_nugget', 24000),
)

# Isotope, daughter, stress units, ticks, RPM.
DECAY = (
    ('radium', 'lead_ingot', 256, 288000, 16), ('promethium', 'samarium_ingot', 512, 72000, 16), ('protactinium', 'enriched_uranium', 512, 72000, 16),
    ('americium', 'neptunium_ingot', 512, 288000, 16), ('plutonium', 'uranium_ingot', 1024, 144000, 16), ('berkelium', 'californium_ingot', 1024, 72000, 16),
    ('actinium', 'lead_ingot', 2048, 72000, 32), ('polonium', 'lead_ingot', 2048, 24000, 32), ('curium', 'plutonium_ingot', 4096, 72000, 32),
    ('francium', 'radium_ingot', 4096, 2400, 32), ('californium', 'curium_ingot', 8192, 24000, 64), ('einsteinium', 'berkelium_ingot', 16384, 12000, 64),
)

# Product, target, projectile, beam energy in MeV, daughter two places down, stress units and ticks of the decay.
SUPERHEAVY = (
    ('fermium', 'uranium', ('oxygen', 500), 20, None, 6144, 12000),
    ('mendelevium', 'einsteinium', ('helium', 500), 28, None, 6144, 12000),
    ('nobelium', 'curium', 'graphite', 36, 'fermium', 8192, 4000),
    ('lawrencium', 'californium', 'boron', 45, 'mendelevium', 8192, 6000),
    ('rutherfordium', 'plutonium', ('neon', 500), 54, 'nobelium', 10240, 4000),
    ('dubnium', 'californium', ('nitrogen', 500), 64, 'lawrencium', 12288, 6000),
    ('seaborgium', 'californium', ('oxygen', 500), 74, 'rutherfordium', 14336, 2000),
    ('bohrium', 'bismuth', 'chromium', 85, 'dubnium', 16384, 1200),
    ('hassium', 'lead', 'iron', 96, 'seaborgium', 20480, 800),
    ('meitnerium', 'bismuth', 'iron', 108, 'bohrium', 24576, 600),
    ('darmstadtium', 'lead', 'nickel', 120, 'hassium', 28672, 800),
    ('roentgenium', 'bismuth', 'nickel', 132, 'meitnerium', 32768, 1200),
    ('copernicium', 'lead', 'zinc', 145, 'darmstadtium', 36864, 800),
    ('nihonium', 'bismuth', 'zinc', 158, 'roentgenium', 40960, 600),
    ('flerovium', 'plutonium', 'calcium', 172, 'copernicium', 45056, 500),
    ('moscovium', 'americium', 'calcium', 188, 'nihonium', 49152, 400),
    ('livermorium', 'curium', 'calcium', 206, 'flerovium', 57344, 300),
    ('tennessine', 'berkelium', 'calcium', 227, 'moscovium', 61440, 300),
    ('oganesson', 'californium', 'calcium', 250, 'livermorium', 65536, 200),
)


def enrichment(g):
    """Four yellowcake make one enriched uranium, most of the acid comes back."""
    g.machine_recipe('yellowcake', 'reacting', items=[('#c:dusts/uranium', 2)], fluids=[('sulfuric_acid', 100), ('ammonia', 100)], out=[('yellowcake', 2)])
    g.machine_recipe('uranium_dust', 'reacting', items=['yellowcake'], fluids=[('hydrogen', 250)], out=['uranium_dust'], heat='heated')
    g.machine_recipe('uranium_hexafluoride', 'reacting', items=[('yellowcake', 2)], fluids=[('hydrofluoric_acid', 500), ('fluorine', 125)],
                     fluids_out=[('uranium_hexafluoride', 500), ('minecraft:water', 250)], heat='heated', duration=300)
    g.machine_recipe('uranium_hexafluoride', 'centrifuging', fluids=[('uranium_hexafluoride', 1000)], out=[('depleted_uranium', 3)],
                     fluids_out=[('enriched_uranium_hexafluoride', 250), ('hydrofluoric_acid', 500)], min_speed=128, duration=600)
    g.machine_recipe('enriched_uranium', 'reacting', fluids=[('enriched_uranium_hexafluoride', 250), ('ammonia', 100), ('minecraft:water', 250)],
                     out=['enriched_uranium'], fluids_out=[('hydrofluoric_acid', 250)])


def fuel(g):
    g.shapeless('uranium_fuel_rod', ['empty_fuel_rod', *['enriched_uranium'] * 3], 'uranium_fuel_rod')
    g.shapeless('mox_fuel_rod', ['empty_fuel_rod', '#c:dusts/plutonium', *['depleted_uranium'] * 3], 'mox_fuel_rod')
    g.shapeless('thorium_fuel_rod', ['empty_fuel_rod', 'enriched_uranium', *['#c:dusts/thorium'] * 3], 'thorium_fuel_rod')
    for id, (duration, heat) in RODS.items():
        g.machine_recipe(id + '_fuel_rod', 'fission', items=[id + '_fuel_rod'], out=['hot_spent_fuel_rod'], duration=duration, energy=heat)


def cooling_and_breeding(g):
    g.machine_recipe('spent_fuel_rod', 'fuel_cooling', items=['hot_spent_fuel_rod'], out=['spent_fuel_rod'], duration=12000)
    g.machine_recipe('tritium', 'breeding', items=['#c:dusts/lithium'], fluids_out=[('tritium', 250), ('helium', 250)], duration=1200)
    g.machine_recipe('water', 'condensing', fluids=[('exhaust_steam', 1000)], fluids_out=[('minecraft:water', 190)], duration=100)


def reprocessing(g):
    """One spent rod makes 1000 mB of slurry. The item added in the centrifuge decides what is pulled out."""
    g.machine_recipe('spent_fuel_slurry', 'reacting', items=['spent_fuel_rod'], fluids=[('nitric_acid', 500)], out=['zirconium_dust', 'nuclear_waste'],
                     fluids_out=[('spent_fuel_slurry', 1000), ('krypton', 50)], heat='heated', duration=400)

    def split(id, item, *out, gas):
        g.machine_recipe('spent_fuel_' + id, 'centrifuging', items=[item], fluids=[('spent_fuel_slurry', 500)], out=out, fluids_out=[gas], min_speed=64, duration=400)
    split('actinides', 'polymer_sheet', 'depleted_uranium', ('plutonium_dust', 1, 0.4), ('neptunium_dust', 1, 0.2), ('americium_dust', 1, 0.12),
          ('curium_dust', 1, 0.06), gas=('xenon', 50))
    split('light_metals', 'caustic_soda', ('cesium_dust', 1, 0.4), ('strontium_dust', 1, 0.4), ('technetium_dust', 1, 0.35), ('promethium_dust', 1, 0.2),
          ('barium_dust', 1, 0.2), ('neodymium_dust', 1, 0.2), gas=('tritium', 10))
    split('noble_metals', '#c:dusts/sulfur', ('ruthenium_dust', 1, 0.4), ('molybdenum_dust', 1, 0.4), ('palladium_dust', 1, 0.35), ('rhodium_dust', 1, 0.25),
          ('tellurium_dust', 1, 0.15), ('silver_dust', 1, 0.1), gas=('xenon', 50))


def waste(g):
    """Glass holds the waste so that nothing can wash it out."""
    g.create_recipe('molten_glass', 'mixing', ['#c:glass_blocks/colorless'], fluids_out=[('molten_glass', 1000)], heat='heated')
    g.machine_recipe('vitrified_waste', 'reacting', items=[('nuclear_waste', 2), 'boron'], fluids=[('molten_glass', 1000)], out=['vitrified_waste'], heat='heated', duration=400)
    g.shaped('waste_cask', ['LSL', 'L L', 'LSL'], {'L': '#c:plates/lead', 'S': '#c:plates/steel'}, 'waste_cask', 2)


def isotopes(g):
    for target, product, ticks in IRRADIATION:
        id = (product[0] if isinstance(product, tuple) else product).split(':')[-1]
        g.machine_recipe('%s_from_%s' % (id, target.rsplit('/', 1)[-1]), 'irradiation', items=[target], out=[product], duration=ticks)
    for isotope, daughter, energy, ticks, speed in DECAY:
        g.machine_recipe(isotope, 'decay', items=['#c:ingots/' + isotope], out=[daughter], energy=energy, duration=ticks, speed=speed)
    g.machine_recipe('astatine', 'decay', items=['astatine'], out=['bismuth_ingot'], energy=4096, duration=6000, speed=32)
    g.machine_recipe('tritium_with_americium', 'reacting', items=['#c:dusts/lithium', '#c:nuggets/beryllium'], fluids_out=[('tritium', 50), ('helium', 50)],
                     catalyst='#c:ingots/americium', duration=600)
    g.machine_recipe('tritium_with_californium', 'reacting', items=['#c:dusts/lithium'], fluids_out=[('tritium', 100), ('helium', 100)],
                     catalyst='#c:ingots/californium', duration=300)


def accelerator(g):
    """The heavier the product, the stronger the beam and the lower the chance."""
    def collide(id, target, projectile, out, energy, chance, **extra):
        gas = isinstance(projectile, tuple)
        g.machine_recipe(id, 'collision', items=[target] if gas else [target, projectile], fluids=[projectile] if gas else (), out=[(out, 1, chance)],
                         energy=energy, duration=400, **extra)
    collide('astatine', '#c:ingots/bismuth', ('helium', 500), 'astatine_dust', 8, 0.9)
    collide('francium', '#c:ingots/gold', ('oxygen', 500), 'francium_ingot', 14, 0.85)
    for i, (product, target, projectile, energy, daughter, stress, ticks) in enumerate(SUPERHEAVY):
        trap = product + '_ion_trap'
        collide(product, '#c:nuggets/' + target, projectile if isinstance(projectile, tuple) else '#c:dusts/' + projectile, trap, energy,
                round(0.75 - 0.55 * i / (len(SUPERHEAVY) - 1), 2), container={'item': 'atomworks:empty_ion_trap'})
        g.machine_recipe(product, 'decay', items=[trap], out=[daughter + '_ion_trap' if daughter else 'empty_ion_trap'], energy=stress, duration=ticks, speed=128)


def fusion(g):
    def fuse(id, fluids, product, energy, speed):
        g.machine_recipe(id, 'fusion', fluids=fluids, fluids_out=[product], energy=energy, min_speed=speed, duration=100)
    fuse('deuterium_tritium', [('deuterium', 50), ('tritium', 50)], ('helium', 50), 1048576, 128)
    fuse('deuterium', [('deuterium', 100)], ('tritium', 25), 262144, 192)
    fuse('deuterium_helium_3', [('deuterium', 20), ('helium_3', 20)], ('helium', 20), 3145728, 256)
    fuse('deuterium_helium', [('deuterium', 50), ('helium', 100)], ('hydrogen', 50), 2097152, 256)


def build(g):
    enrichment(g)
    fuel(g)
    cooling_and_breeding(g)
    reprocessing(g)
    waste(g)
    isotopes(g)
    accelerator(g)
    fusion(g)
