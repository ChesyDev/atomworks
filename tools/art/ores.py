"""Ore overlays: a few clear crystals, each mineral with its own shape. Rules: .claude/skills/minecraft-block-textures."""
from .core import Canvas, from_oklch, oklch

# Lightness and hue change of the shades 0 to 6.
STEPS = ((-0.24, 10), (-0.15, 7), (-0.07, 4), (0, 0), (0.08, -3), (0.16, -6), (0.24, -9))
# Places for the crystals, chosen by eye so that no row or column fills up. The first ones get the big stamps.
SPOTS = ((1, 2), (9, 1), (5, 6), (11, 7), (1, 10), (8, 11), (12, 12))


def shades(color, strength=1.0, floor=0.0):
    light, chroma, hue = oklch(color)
    turn = 1 if 118 < hue < 290 else -1
    return [from_oklch(max(0.12, min(0.97, max(light, floor) + d * strength)), chroma * (1.1 if d < 0 else 0.92), hue + t * turn) for d, t in STEPS]


def scatter(color, stamps, spots=SPOTS, flip=False, turn=False, strength=1.0, floor=0.0, accent=None):
    """Puts the stamps on the spots in turn. Digits are shades, a star is the accent color."""
    ramp = shades(color, strength, floor)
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
    'bauxite': lambda: scatter('#b8583a', ['.43./5432/4321/.21.', '.4./432/.21', '43./432/.21']),
    'cassiterite': lambda: scatter('#6b4a36', ['..5./.543/5432/.321/..1.', '.5./432/.1.', '.54./4321/.21.'], flip=True),
    'galena': lambda: scatter('#76809a', ['5554/5443/5432/4322', '554/543/432', '55/43'], turn=True),
    'ilmenite': lambda: scatter('#4a5068', ['...54/..543/.432./321../1....', '..54/.432/321.', '.54/432/21.'], strength=1.1, floor=0.45),
    'chromite': lambda: scatter('#46493c', ['.54./5432/.321', '54/32', '.5/43/21', '543/.21'], spots=SPOTS + ((5, 2), (4, 13)), strength=1.05, floor=0.40),
    'pentlandite': lambda: scatter('#b98f4c', ['.553./55432/54321/.321.', '.54/543/321', '554/432/.1.'], flip=True, turn=True),
    'wolframite': lambda: scatter('#564a42', ['54/53/43/32/32/21', '.54/.43/.32/.21', '54/43/32/21'], strength=1.15, floor=0.42),
    'molybdenite': lambda: scatter('#8494b0', ['.555./55443/.3322', '.554/5432/.32.', '554/.32'], flip=True),
    'monazite': lambda: scatter('#c98038', ['.5/54/43/32', '54/43/.2', '.54/543/.2.', '5/4/2'], spots=SPOTS + ((6, 2), (5, 13)), turn=True),
    'pitchblende': lambda: scatter('#4a5a3a', ['.44./4*32/3321/.11.', '.43/4*2/321', '44./3*2/.21'], floor=0.42, accent='#a6e04a', flip=True),
    'coltan': lambda: scatter('#4c4c62', ['.554/5432/432*/.21.', '554/432/3*1', '54/32/21'], strength=1.05, floor=0.42, accent='#d6a878'),
    'zircon': lambda: scatter('#b4603c', ['.5./554/543/432/.2.', '.5./543/.2.', '.5/54/43/.2'], turn=True, flip=True),
    'lepidolite': lambda: scatter('#b48acc', ['.5555/44432/.5554/33321', '.555/4432/3321', '555/432'], flip=True),
    'barite': lambda: scatter('#b9cbd8', ['...5./..554/.5543/5443./.32..', '..5/.54/543/.2.', '.55/544/.3.'], strength=0.9),
    'halite': lambda: scatter('#e8bcb4', ['5554/5443/5432/4322', '554/543/432', '554/432'], flip=True, strength=0.9),
    'sylvite': lambda: scatter('#e08650', ['.55./5544/5432/.32.', '.54/543/.32', '55/43'], strength=0.95),
    'fluorite': lambda: scatter('#9a68dc', ['..5../.554./55432/.432./..2..', '.5./543/.2.', '.55./5432/.32.'], turn=True),
    'borax': lambda: scatter('#dfe2d8', ['5.5./5454/4343/4343/3232', '5.5/454/343/232', '55/43/32'], strength=0.85),
    'apatite': lambda: scatter('#3fa9a0', ['.55./5443/5432/5432/.32.', '.5./543/432/.2.', '55/43/32'], flip=True),
    'stibnite': lambda: scatter('#8492aa', ['5...4/.5..3/..543/44432/...21', '5..4/.543/.432', '.5./.4./432'], flip=True),
    'cinnabar': lambda: scatter('#d0283c', ['..55/.554/5543/443./32..', '.55/543/32.', '.5/54/32'], strength=1.05),
    'native_sulfur': lambda: scatter('#ecd040', ['.55./5554/5443/.332', '.55/544/.32', '55/43'], flip=True, turn=True),
    'iridosmine': lambda: scatter('#8fa3bd', ['.5554/54432/.332.', '.554/5432/.21.', '554/.32'], flip=True, strength=1.1),
}
