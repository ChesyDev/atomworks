"""Two colors for every metal: the lit top and the shadow. Other mods and Create paint metals this way, each one gets a hue of its own."""
from .core import from_oklch, mix_lab, oklch, relight

# id: (body, shadow, finish). Finishes: polished, plain, rough, glow.
METALS = {
    'lithium': ('#ecd3d6', '#8f3f52', 'plain'),
    'sodium': ('#f3e2b4', '#a8642a', 'plain'),
    'potassium': ('#dccbf2', '#70489e', 'plain'),
    'rubidium': ('#f0aebb', '#962850', 'plain'),
    'cesium': ('#fbe07e', '#a0581c', 'polished'),
    'francium': ('#ee9c6c', '#7c2f2a', 'glow'),
    'beryllium': ('#aadcb2', '#356a5e', 'polished'),
    'magnesium': ('#dde8da', '#66796f', 'polished'),
    'calcium': ('#f9efc6', '#a48a4c', 'rough'),
    'strontium': ('#efd98e', '#9c4a34', 'plain'),
    'barium': ('#dbe68e', '#607630', 'rough'),
    'radium': ('#bff0b4', '#35805a', 'glow'),
    'aluminum': ('#b9d6ea', '#386690', 'polished'),
    'scandium': ('#ecd2ca', '#86545a', 'plain'),
    'titanium': ('#d6b8f5', '#54429a', 'polished'),
    'vanadium': ('#92cfcf', '#275a76', 'polished'),
    'chromium': ('#f9e2ea', '#9c6480', 'polished'),
    'manganese': ('#bd98a4', '#4f3049', 'rough'),
    'cobalt': ('#668ff0', '#1f2f8c', 'polished'),
    'nickel': ('#e8e2a8', '#746c38', 'polished'),
    'gallium': ('#b7caf6', '#3f52a0', 'polished'),
    'yttrium': ('#bcdcd0', '#3a666a', 'plain'),
    'zirconium': ('#dec39c', '#6c4a34', 'polished'),
    'niobium': ('#cc9fc6', '#58305e', 'polished'),
    'molybdenum': ('#b3bade', '#3b4272', 'polished'),
    'technetium': ('#bab8cc', '#3c3856', 'glow'),
    'ruthenium': ('#9bd0e6', '#2a6a84', 'polished'),
    'rhodium': ('#f78fb6', '#9c1f5a', 'polished'),
    'palladium': ('#f7bb96', '#a0503a', 'polished'),
    'silver': ('#eef3f8', '#66768a', 'polished'),
    'cadmium': ('#d9b26a', '#70431e', 'rough'),
    'indium': ('#a092ea', '#35267e', 'plain'),
    'tin': ('#ebe6de', '#7d7468', 'plain'),
    'antimony': ('#dedaf6', '#6c66a4', 'polished'),
    'lanthanum': ('#ecd2aa', '#80603a', 'plain'),
    'cerium': ('#f4e468', '#8a781a', 'plain'),
    'praseodymium': ('#b2dd86', '#43682e', 'plain'),
    'neodymium': ('#d49ce2', '#662c80', 'plain'),
    'promethium': ('#84e6be', '#1f6856', 'glow'),
    'samarium': ('#e2df9a', '#34695e', 'plain'),
    'europium': ('#f59a7e', '#963030', 'plain'),
    'gadolinium': ('#b2bbcb', '#444e62', 'plain'),
    'terbium': ('#7ee67e', '#14683c', 'plain'),
    'dysprosium': ('#cdc684', '#565426', 'plain'),
    'holmium': ('#f8cb7c', '#985428', 'plain'),
    'erbium': ('#fac0d6', '#a04a7a', 'plain'),
    'thulium': ('#84c2e2', '#24507a', 'plain'),
    'ytterbium': ('#ddd0d8', '#6a5866', 'plain'),
    'lutetium': ('#8aa2d8', '#26387a', 'plain'),
    'hafnium': ('#aec2b0', '#3a5648', 'polished'),
    'tantalum': ('#7f98c8', '#22335c', 'polished'),
    'tungsten': ('#5f687a', '#1b202e', 'polished'),
    'rhenium': ('#d2d4da', '#4f525c', 'polished'),
    'osmium': ('#a9d2f7', '#365f9a', 'polished'),
    'iridium': ('#d6f2e6', '#467a6c', 'polished'),
    'platinum': ('#bcedf2', '#317e92', 'polished'),
    'thallium': ('#93a3a8', '#38464a', 'rough'),
    'lead': ('#5f6690', '#1d2042', 'rough'),
    'bismuth': ('#f2b2ce', '#7c4488', 'polished'),
    'polonium': ('#93a68c', '#2c3e38', 'glow'),
    'actinium': ('#dfe9ff', '#3b55c8', 'glow'),
    'thorium': ('#6d9078', '#1c3a2e', 'glow'),
    'protactinium': ('#ccb67c', '#5c4824', 'glow'),
    'uranium': ('#76c44c', '#1f5020', 'glow'),
    'neptunium': ('#5a9cdc', '#1a3a72', 'glow'),
    'plutonium': ('#e55e46', '#55142a', 'glow'),
    'americium': ('#ea8ca2', '#7c2648', 'glow'),
    'curium': ('#bf7ce2', '#4a2082', 'glow'),
    'berkelium': ('#a8a95a', '#41421c', 'glow'),
    'californium': ('#f5a43a', '#7e360e', 'glow'),
    'einsteinium': ('#66ccf4', '#1a5894', 'glow'),
    'steel': ('#929baa', '#2f3544', 'polished'),
    'stainless_steel': ('#ccd8e0', '#465a6e', 'polished'),
    'superalloy': ('#c6beb6', '#3f414e', 'polished'),
    'tungsten_carbide': ('#6d7f7a', '#1c2c30', 'rough'),
    'neodymium_alloy': ('#b9a4d2', '#4c3a68', 'plain'),
    'niobium_titanium': ('#aab4ec', '#443a8c', 'polished'),
}


# Metals that Minecraft and Create have: (body, shadow) for their dusts.
EXISTING = {'iron': ('#dcdad8', '#565254'), 'copper': ('#f08a62', '#7c2e22'), 'zinc': ('#bfe6c6', '#33564f'), 'gold': ('#fde35a', '#a85a12')}
# Solids that are no metal: (body, shadow).
CRYSTALS = {
    'boron': ('#75686e', '#221a22'),
    'graphite': ('#5f5b66', '#1b171d'),
    'silicon': ('#a9b4cc', '#2b3350'),
    'phosphorus': ('#d8442e', '#4a0a1a'),
    'sulfur': ('#fae54c', '#a36c0c'),
    'germanium': ('#c8c2d6', '#4a4266'),
    'arsenic': ('#babdb0', '#44473e'),
    'selenium': ('#c4626a', '#401830'),
    'tellurium': ('#d6cfcc', '#625660', '#8b8078'),
    'iodine': ('#9a5fd0', '#2a1050'),
    'astatine': ('#8a6a8c', '#241830'),
}

# Crystals whose powder has another color than the piece.
POWDERS = {'boron': ('#8a6d59', '#241a20'), 'arsenic': ('#bdbf9a', '#4a4a2a'), 'tellurium': ('#e2d2bc', '#6e5658')}

# (body, shadow, spots of the other mineral in it).
MINERALS = {
    'bauxite': ('#e07c4c', '#5e1c22', '#f6dfbc'),
    'cassiterite': ('#8f6450', '#241214', '#fff0d8'),
    'galena': ('#a3aec6', '#2a3048', None),
    'ilmenite': ('#6b7096', '#1b1834', '#c0a4f8'),
    'chromite': ('#6f785a', '#1a221e', '#d6e88e'),
    'pentlandite': ('#c9bc62', '#33340e', '#fff8c4'),
    'wolframite': ('#80695c', '#20171e', '#a8bee0'),
    'molybdenite': ('#8fa0b4', '#26303f', None),
    'monazite': ('#f7b03e', '#7c3a10', None),
    'pitchblende': ('#5f7054', '#14201c', '#a8ff48'),
    'coltan': ('#7a7294', '#201a36', '#ecb880'),
    'iridosmine': ('#d8eef2', '#486c90', '#86baf4'),
    'zircon': ('#ee8c5c', '#7a2622', '#97909a'),
    'lepidolite': ('#deaef4', '#683890', None),
    'barite': ('#c2def2', '#3d6690', None),
    'halite': ('#ffdccf', '#ae6470', None),
    'sylvite': ('#ffb074', '#a0442e', None),
    'fluorite': ('#ba8af8', '#422290', '#6ce4ca'),
    'borax': ('#f4f7ea', '#5a665b', None),
    'apatite': ('#5cdacb', '#0e5662', '#8e939c'),
    'stibnite': ('#b4c6e2', '#36446c', '#7d7f8c'),
    'cinnabar': ('#d8323c', '#660c30', '#b8a79c'),
}

# The light that radioactive metals give off.
GLOW = {
    'technetium': '#c878ff', 'promethium': '#e4ffa0', 'polonium': '#86ff70', 'francium': '#ffd66a', 'radium': '#f2ffb8', 'actinium': '#5cc8ff',
    'thorium': '#9cf07c', 'protactinium': '#e6ff66', 'uranium': '#ccff52', 'neptunium': '#7ceaff', 'plutonium': '#ffb03c', 'americium': '#ffc890',
    'curium': '#ff94ee', 'astatine': '#ff7ab8', 'berkelium': '#e8ff5c', 'californium': '#fff06a', 'einsteinium': '#d8f8ff',
}


def turned(hue, target, share, most):
    """Hue on the short way to another one, never further than the limit."""
    delta = (target - hue + 540) % 360 - 180
    return hue + max(-most, min(most, delta * share))


# Lightness as a share of the body, chroma as a factor and how far the hue goes to the shadow color.
SHADES = ((0.34, 0.85, 1.0), (0.43, 1.05, 0.9), (0.53, 1.2, 0.75), (0.60, 1.32, 0.65), (0.73, 1.34, 0.45), (0.87, 1.18, 0.2), (1.0, 1.0, 0.0))


def solid_ramp(body, shadow, contrast=1.0):
    """Nine tones of an item. The dark ones stay in the family of the body color: a yellow metal with a green shadow looks dirty."""
    light, chroma, hue = oklch(body)
    dark = oklch(shadow)
    chroma = chroma * 1.08 if chroma > 0.03 else chroma
    target = dark[2] if dark[1] > 0.02 else hue
    result = []
    for share, strength, turn in SHADES:
        value = light * (1 - (1 - share) * contrast)
        color = min(chroma * strength, 0.2) + (0.012 * (1 - share) if chroma < 0.03 else 0)
        result.append(from_oklch(max(0.13, value), color, turned(hue if chroma > 0.012 else target, target, turn, 28)))
    rest = 1 - light
    result.append(from_oklch(light + max(0.05, rest * 0.5), chroma * 0.62, hue))
    result.append(from_oklch(min(0.99, light + max(0.12, rest * 0.88)), chroma * 0.25, hue))
    return result


# Place of the fourteen tones of pixels.py on the nine of solid_ramp.
FINE = (0, 0.6, 1.3, 2.1, 2.7, 3.3, 3.9, 4.5, 5.2, 6, 6.45, 6.95, 7.4, 8)


def fine_ramp(ramp):
    """Fourteen close tones between the nine of an item ramp, so that a surface can have a grain without getting loud."""
    result = []
    for place in FINE:
        low = min(7, int(place))
        result.append(mix_lab(ramp[low], ramp[low + 1], place - low))
    return result


def light_ramp(ramp, id):
    """The light of a radioactive metal, brighter to the end."""
    glow = GLOW[id]
    return [mix_lab(c, glow, 0.6) for c in ramp[:4]] + [mix_lab(ramp[4], glow, 0.7), mix_lab(ramp[5], glow, 0.85), glow, mix_lab(glow, '#ffffff', 0.35), mix_lab(glow, '#ffffff', 0.75)]


def metal_ramp(body, shadow):
    """Nine tones. 0 to 2 are the outline from the dark to the lit side, 6 is the top of the bar, 8 a glint."""
    light = oklch(body)[0]
    first, second = light + min(0.5 * (1 - light), 0.10), light + min(0.9 * (1 - light), 0.24)
    return [
        relight(shadow, oklch(shadow)[0] * 0.80), relight(shadow, oklch(shadow)[0] * 0.92), mix_lab(shadow, body, 0.13),
        mix_lab(shadow, body, 0.22), mix_lab(shadow, body, 0.42), mix_lab(shadow, body, 0.72), body,
        mix_lab(body, '#ffffff', (first - light) / max(0.001, 1 - light)), mix_lab(body, '#ffffff', (second - light) / max(0.001, 1 - light)),
    ]


def glow_over(ramp, id):
    """The same metal where its own light shines through."""
    glow = GLOW[id]
    return [mix_lab(c, glow, 0.7) for c in ramp[:6]] + [mix_lab(ramp[6], glow, 0.75), glow, mix_lab(glow, '#ffffff', 0.5)]


def gem_ramp(body, shadow):
    """Like a metal, but the light faces keep more color."""
    ramp = metal_ramp(body, shadow)
    return ramp[:7] + [mix_lab(body, ramp[7], 0.75), mix_lab(ramp[7], ramp[8], 0.4)]
