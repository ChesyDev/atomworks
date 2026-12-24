"""Ore overlays: a few clear crystals, each mineral with its own shape. Rules: .claude/skills/minecraft-textures."""
from . import palette
from .core import Canvas, mix_lab

# Places for the crystals, chosen by eye so that no row or column fills up. The first ones get the big stamps.
SPOTS = ((1, 2), (9, 1), (5, 6), (11, 7), (1, 10), (8, 11), (12, 12))


def shades(id):
    """Shades 0 to 6 from the dark rim to the glint, the same colors as the raw item."""
    body, shadow, spots = palette.MINERALS.get(id) or (*palette.CRYSTALS[id], None)
    ramp = palette.gem_ramp(body, shadow)
    return [ramp[0], ramp[1], ramp[3], ramp[4], ramp[5], ramp[6], ramp[7]], spots or ramp[8]


def scatter(id, stamps, spots=SPOTS, flip=False, turn=False):
    """Puts the stamps on the spots in turn. Digits are shades, a star is the second mineral."""
    ramp, accent = shades(id)
    c = Canvas(16, 16)
    for n, (x, y) in enumerate(spots):
        rows = stamps[n % len(stamps)].split('/')
        w, h = max(map(len, rows)), len(rows)
        if turn:
            x, y = y, x
        if flip:
            x = 16 - x - w
        x, y = max(0, min(16 - w, x)), max(0, min(16 - h, y))
        for dy, row in enumerate(rows):
            for dx, ch in enumerate(row):
                if ch != '.':
                    c.set(x + dx, y + dy, accent if ch == '*' else ramp[int(ch)])
    return c


ORES = {
    'bauxite': lambda: scatter('bauxite', ['.43./5*32/4321/.21.', '.4./432/.21', '43./*32/.21']),
    'cassiterite': lambda: scatter('cassiterite', ['..5./.5*3/5432/.321/..1.', '.5./432/.1.', '.54./*321/.21.'], flip=True),
    'galena': lambda: scatter('galena', ['5554/5443/5432/4322', '554/543/432', '55/43'], turn=True),
    'ilmenite': lambda: scatter('ilmenite', ['...54/..5*3/.432./3*1../1....', '..54/.4*2/321.', '.54/432/21.']),
    'chromite': lambda: scatter('chromite', ['.54./5*32/.321', '54/32', '.5/43/21', '5*3/.21'], spots=SPOTS + ((5, 2), (4, 13))),
    'pentlandite': lambda: scatter('pentlandite', ['.553./55432/54*21/.321.', '.54/543/321', '554/4*2/.1.'], flip=True, turn=True),
    'wolframite': lambda: scatter('wolframite', ['54/5*/43/32/*2/21', '.54/.*3/.32/.21', '54/43/32/21']),
    'molybdenite': lambda: scatter('molybdenite', ['.555./55443/.3322', '.554/5432/.32.', '554/.32'], flip=True),
    'monazite': lambda: scatter('monazite', ['.5/54/43/32', '54/43/.2', '.54/543/.2.', '5/4/2'], spots=SPOTS + ((6, 2), (5, 13)), turn=True),
    'pitchblende': lambda: scatter('pitchblende', ['.44./4*32/3321/.11.', '.43/4*2/321', '44./3*2/.21'], flip=True),
    'coltan': lambda: scatter('coltan', ['.554/5432/432*/.21.', '554/432/3*1', '54/32/21']),
    'zircon': lambda: scatter('zircon', ['.5./554/543/432/.2.', '.5./543/.2.', '.5/54/43/.2'], turn=True, flip=True),
    'lepidolite': lambda: scatter('lepidolite', ['.5555/44432/.5554/33321', '.555/4432/3321', '555/432'], flip=True),
    'barite': lambda: scatter('barite', ['...5./..554/.5543/5443./.32..', '..5/.54/543/.2.', '.55/544/.3.']),
    'halite': lambda: scatter('halite', ['5554/5443/5432/4322', '554/543/432', '554/432'], flip=True),
    'sylvite': lambda: scatter('sylvite', ['.55./5544/5432/.32.', '.54/543/.32', '55/43']),
    'fluorite': lambda: scatter('fluorite', ['..5../.554./55432/.432./..2..', '.5./543/.2.', '.55./5432/.32.'], turn=True),
    'borax': lambda: scatter('borax', ['5.5./5454/4343/4343/3232', '5.5/454/343/232', '55/43/32']),
    'apatite': lambda: scatter('apatite', ['.55./5443/5432/5432/.32.', '.5./543/432/.2.', '55/43/32'], flip=True),
    'stibnite': lambda: scatter('stibnite', ['5...4/.5..3/..543/44432/...21', '5..4/.543/.432', '.5./.4./432'], flip=True),
    'cinnabar': lambda: scatter('cinnabar', ['..55/.554/5543/443./32..', '.55/543/32.', '.5/54/32']),
    'native_sulfur': lambda: scatter('sulfur', ['.55./5554/5443/.332', '.55/544/.32', '55/43'], flip=True, turn=True),
    'iridosmine': lambda: scatter('iridosmine', ['.5554/54432/.332.', '.554/5432/.21.', '554/.32'], flip=True),
}
