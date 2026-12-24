"""Pixel art for the material and component items. Every item has its own drawing."""
import math
import random

from .core import Canvas, hex_rgb, mix, ramp

BRASS = ['#45210f', '#7a451b', '#a86c28', '#cf983a', '#e9bd52', '#f9de80', '#fff6c4']
GOLD = ['#54270c', '#8c4f12', '#bf7c1a', '#e8ab2b', '#fbd04a', '#ffe985', '#fffcd2']
COPPER = ['#3e141c', '#702c2c', '#a14735', '#c96a47', '#e38e62', '#f4b48a', '#fedcbc']
STEEL = ['#23283a', '#3e475b', '#62707f', '#8a99a6', '#b0bdc6', '#d5dfe3', '#f6fbfa']
IRON = ['#181a26', '#2c303e', '#444b5a', '#606a78', '#828d99', '#aab4bb', '#d8dedd']
GRAPHITE = ['#0e0e16', '#1b1c27', '#2a2c39', '#3d404d', '#565a67', '#7c818c', '#b4b8be']
WHITE = ['#474f68', '#7482a0', '#a3b2c9', '#c9d5e3', '#e2eaf1', '#f2f7f9', '#ffffff']
PCB = ['#0a2622', '#124638', '#1b6844', '#2c8c4f', '#4fae60', '#8cd486', '#d3f5bf']
SILICON = ['#151830', '#262c4c', '#3d476c', '#5a678e', '#8391b4', '#b7c4dc', '#eef4fc']
RUBY = ['#36051f', '#6a0a30', '#a4123e', '#d92747', '#f4576a', '#ff9b9a', '#ffe3dc']
GARNET = ['#2c1450', '#50267f', '#7c43b0', '#a968d6', '#cd94ee', '#e8c2fb', '#fbedff']
VIOLET = ['#1c1240', '#33236e', '#5040a0', '#7664d0', '#a093ee', '#cac4fb', '#f0eeff']
CYAN = ['#07283e', '#0b4a66', '#0f7c9c', '#1fb2cf', '#5bdcec', '#aaf6f8', '#f0ffff']


def art(rows, main, second=None, third=None, fourth=None, **extra):
    """Ascii drawing, 16 by 16. Digits use the main ramp, a to g the second, h to n the third, A to G the fourth."""
    if len(rows) > 16 or max(map(len, rows)) > 16:
        raise ValueError('too big: ' + ' '.join('%d:%d' % (i, len(r)) for i, r in enumerate(rows) if len(r) > 16))
    colors = {}
    for keys, shades in (('0123456', main), ('abcdefg', second), ('hijklmn', third), ('ABCDEFG', fourth)):
        if shades:
            colors.update(zip(keys, shades))
    colors.update(extra)
    return Canvas(16, 16).stamp(rows, 0, 0, colors)


def disc(cx, cy, rx, ry=None):
    ry = ry or rx
    for y in range(16):
        for x in range(16):
            dx, dy = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
            if dx * dx + dy * dy <= 1:
                yield x, y, dx, dy


def basic_circuit():
    return art([
        '................',
        '..000000000000..',
        '.05544444444430.',
        '.0543S3S3S33R30.',
        '.043kKKKkkk3r20.',
        '.04ckKkkkkk3R20.',
        '.04ckkkkkkk3c20.',
        '.04ckkkkkkkcc20.',
        '.04c3S3S3S33320.',
        '.0333c3c3c3ed20.',
        '.0433c3c3cdcb20.',
        '.03Lcc3c3c3ba20.',
        '.02222c2c2c2210.',
        '..0000y0y0y000..',
        '......Y.Y.Y.....',
        '................',
    ], PCB, ['#101c48', '#23428c', '#4a78d0', '#8fb8f0', '#e0f0ff'], c='#e6a552', k='#1b1c28', K='#4c5063', S='#e4ecee',
        R='#ecd3a4', r='#c03a30', L='#ff5a4a', y='#f3c040', Y='#b87720')


def processor():
    return art([
        '................',
        '...e.e.e.e.e.e..',
        '..0c0c0c0c0c0c0.',
        '.e055555555554c.',
        '..0533333333320.',
        '.e05LLLLLLLM20c.',
        '..05LNNNNNOP120.',
        '.e05LNMNNOOP10c.',
        '..05LNNNOOPP120.',
        '.e05LNNOOPOP10c.',
        '..05MOPPPPPQ120.',
        '.e0531111111120.',
        '..0432222222f10.',
        '..0c0c0c0c0c0c0.',
        '...b.b.b.b.b.b..',
        '................',
    ], GRAPHITE, GOLD, L='#f4f8f8', M='#d9e2e6', N='#b9c5cd', O='#97a5b1', P='#74828f', Q='#566270')


def quantum_processor():
    return art([
        '.....e....e.....',
        '...000d00d000...',
        '..0fffffffeec0..',
        '.0ffiiBiiBiidb0.',
        '.0fihiBhhBhihb0.',
        'edfBBCiDDiCBBbbb',
        '.0fiihDEFDhiib0.',
        '.0fihDEGFEDhib0.',
        '.0fihDFFFEDhib0.',
        '.0eiihDEEDhiib0.',
        'dceBBCiDDiCBBbba',
        '.0eihiBhhBhihb0.',
        '.0ddiiBiiBiicb0.',
        '..0cbbbbbbbbb0..',
        '...000b00b000...',
        '.....b....b.....',
    ], VIOLET, GOLD, ['#0f0f2a', '#1b1c48', '#292a68', '#3d3f8e', '#5a5cb4', '#8a8cd6', '#c0c2f0'], CYAN)


def lathe(profile, shade, cap=None, cap_t=-99, cap_depth=0):
    """Solid of revolution along the diagonal. Profile maps t to a radius, shade maps side (-1 to 1) and t to a color."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            t, s = x - y, x + y - 15
            r = profile(max(t, cap_t))
            if r is None or abs(s) > r:
                continue
            bulge = cap_depth * math.sqrt(max(0, 1 - (s / r) ** 2)) if r else 0
            if t < cap_t - bulge:
                continue
            if cap and t < cap_t + bulge:
                c.set(x, y, cap(s / r, (t - cap_t) / cap_depth))
            else:
                c.set(x, y, shade(s / r if r else 0, t, s))
    return c


def silicon_wafer():
    sheen = ['#3a2f86', '#4348b4', '#3a70d8', '#2fa4e0', '#3ccfc8', '#7fdc94', '#d6e070', '#f8c868', '#f4927c', '#e070b0', '#a05cc8', '#6048b0']
    c = Canvas(16, 16)
    inside = {(x, y) for x, y, _, _ in disc(8, 8, 7.5) if y < 14}
    for x, y in inside:
        edge = [d for d in ((1, 0), (0, 1), (-1, 0), (0, -1)) if (x + d[0], y + d[1]) not in inside]
        if edge:
            lit = sum(d[0] + d[1] for d in edge)
            color = SILICON[5 if lit < 0 and x + y < 12 else 4 if lit < 0 else 0 if x + y > 17 else 1]
        else:
            color = sheen[max(0, min(11, int((x * 0.75 + y * 0.62) * 0.92 - 1.6)))]
            if x % 3 == 1 or y % 3 == 1:
                color = mix(color, '#10184a', 0.42)
            elif (x + 1) % 3 == 0 and (y + 1) % 3 == 0:
                color = mix(color, '#ffffff', 0.4)
        c.set(x, y, color)
    for x, y, a in ((3, 6, 0.7), (4, 5, 0.9), (5, 4, 0.9), (6, 3, 0.7), (4, 6, 0.4), (5, 5, 0.5), (6, 4, 0.4)):
        c.blend(x, y, '#ffffff', a)
    return c


def gallium_arsenide_wafer():
    g = ['#181230', '#2a2150', '#43346e', '#644e92', '#9276b8', '#c8aadc', '#f8e2f4']
    inside = {(x, y) for x, y, _, _ in disc(8, 8, 7.5)} - {(7, 14), (8, 14)}
    edge = rim(inside)
    c = Canvas(16, 16)
    for x, y in inside:
        v = x + y * 0.8
        i = 2 if v < 5 else 3 if v < 7.2 else 4 if v < 8.6 else 5 if v < 10 else 4 if v < 11 else 3 if v < 13.5 else 2 if v < 18 else 1
        color = g[i]
        if x % 3 == 1 and y % 3 == 1:
            color = GOLD[5 if v < 14 else 4]
        elif x % 3 == 2 and y % 3 == 1:
            color = GOLD[3 if v < 14 else 2]
        elif y % 3 == 2 and x % 3:
            color = mix(color, g[0], 0.4)
        if (x, y) in edge:
            color = g[5 if edge[x, y] < 0 and x + y < 12 else 4 if x + y < 15 else 0]
        c.set(x, y, color)
    return c


def silicon_boule():
    lut = {-5: 2, -4: 5, -3: 6, -2: 5, -1: 3, 0: 2, 1: 1, 2: 1, 3: 2, 4: 3, 5: 0}
    def shade(k, t, s):
        if t > 10:
            return SILICON[5 if s < 0 else 3 if s == 0 else 0]
        if t > 5:
            return SILICON[max(0, min(6, round(3.2 - k * 3.4)))]
        return SILICON[lut[int(s)]]
    def cap(k, d):
        edge = k * k + d * d
        return SILICON[(5 if d > 0 else 2 if k > 0.3 else 3) if edge > 0.72 else 4 if edge > 0.25 else 5]
    return lathe(lambda t: 5 if t <= 5 else 5 - (t - 5) * 0.8 if t <= 10 else 1 if t <= 13 else None, shade, cap, -9, 3)


def ruby_boule():
    lut = {-6: 1, -5: 4, -4: 6, -3: 5, -2: 3, -1: 2, 0: 2, 1: 1, 2: 1, 3: 2, 4: 3, 5: 2, 6: 0}
    def shade(k, t, s):
        i = lut[int(s)]
        return RUBY[0 if t >= 11 and s > -3 else max(0, i - 1) if t >= 10 else i]
    def cap(k, d):
        edge = k * k + d * d
        if edge > 0.72:
            return RUBY[6 if d > 0.1 and k < 0.6 else 1 if d < 0 and k > -0.5 else 3]
        return RUBY[6 if edge < 0.08 else 5 if edge < 0.3 else 4]
    return lathe(lambda t: 6 if t <= 11 else None, shade, cap, -6, 4)


def garnet_boule():
    return art([
        '................',
        '.....000000.....',
        '...0066665500...',
        '..066666555540..',
        '.04566665555430.',
        '.05544555443320.',
        '.05655444432220.',
        '.05655444332220.',
        '.05655443332220.',
        '.05655443332230.',
        '.05555443332230.',
        '.04555433332230.',
        '.04555433334230.',
        '..034543334420..',
        '...0033443300...',
        '.....000000.....',
    ], GARNET)


def ruby_lens():
    return art([
        '.....000000.....',
        '...00eggfed00...',
        '..0egfdccdeed0..',
        '.0egc000000ddb0.',
        '.0fd05665440cb0.',
        '0ed0566544330cb0',
        '0fc0665443320bb0',
        '0ec0554433220bb0',
        '0ec0544332230ba0',
        '0dc0443322340ba0',
        '0dcb033323450ba0',
        '.0dcb02334500ba0',
        '.0ddcb000000ba0.',
        '..0ddcbbbbbba0..',
        '...00cccbbb00...',
        '.....000000.....',
    ], RUBY, BRASS)


def garnet_lens():
    c = Canvas(16, 16)
    c.rect(1, 1, 14, 14, IRON[0])
    c.rect(2, 2, 12, 12, IRON[3])
    c.hline(2, 2, 12, IRON[5])
    c.vline(2, 2, 12, IRON[4])
    c.hline(3, 13, 11, IRON[1])
    c.vline(13, 3, 11, IRON[1])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px[y, x] = 0
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        c.set(x, y, '#f2f7f9')
    for x, y, dx, dy in disc(8, 8, 6):
        lit = dx * 0.7 + dy * 0.9
        c.set(x, y, BRASS[6 if lit < -0.95 else 5 if lit < -0.5 else 4 if lit < 0 else 3 if lit < 0.5 else 2 if lit < 0.9 else 1])
    for x, y, dx, dy in disc(8, 8, 4.4):
        c.set(x, y, GARNET[0])
    for x, y, dx, dy in disc(8.2, 8.2, 3.6):
        lit = dx * 0.7 + dy * 0.9
        c.set(x, y, GARNET[6 if lit < -0.75 else 5 if lit < -0.35 else 4 if lit < 0.05 else 3 if lit < 0.45 else 4 if lit < 0.8 else 5])
    return c


def rim(inside):
    """Maps edge pixels to a light value, negative on the lit upper left side."""
    result = {}
    for x, y in inside:
        out = [d[0] + d[1] for d in ((1, 0), (0, 1), (-1, 0), (0, -1)) if (x + d[0], y + d[1]) not in inside]
        if out:
            result[x, y] = sum(out)
    return result


def outline(c, dark, soft=None, skip=()):
    """Darkens the silhouette, the lower right strongly and the upper left softly."""
    solid = c.px[..., 3] > 0
    for y in range(16):
        for x in range(16):
            if not solid[y, x] or (x, y) in skip:
                continue
            low = y == 15 or x == 15 or not solid[y + 1, x] or not solid[y, x + 1]
            high = y == 0 or x == 0 or not solid[y - 1, x] or not solid[y, x - 1]
            if low:
                c.set(x, y, dark)
            elif high and soft:
                c.set(x, y, soft)
    return c


YELLOW = ['#4e2208', '#85480c', '#bd7c12', '#e6b01e', '#f8d440', '#ffec80', '#fffbd0']
URANIUM = ['#0c2418', '#164a1e', '#2f7d1e', '#5cb824', '#96e038', '#ccf870', '#f6ffd0']
OLIVE = ['#171a18', '#292e26', '#3f4636', '#596248', '#7a8262', '#a4a786', '#d2cfb0']
def alumina():
    return art([
        '................',
        '.............00.',
        '............0ed0',
        '...........0edb0',
        '..........0edb0.',
        '....0000.0edb0..',
        '...0566500db0...',
        '..056665cedb0...',
        '..06655gfedcb0..',
        '.066555fedccb20.',
        '.0655655dcb4332.',
        '0665555545443320',
        '0555654454433220',
        '0444544443332210',
        '.02233332222110.',
        '...0000000000...',
    ], WHITE, STEEL)


def caustic_soda():
    return art([
        '.....000000.....',
        '....0fedcccb0...',
        '....0edcccbb0...',
        '....0bbbaaaa0...',
        '.....0332210....',
        '...00665543300..',
        '..066655r444320.',
        '..06655rWr44320.',
        '..0665rWkWr4320.',
        '..055rWkkkWr320.',
        '..0555rWkWr4320.',
        '..05555rWr44320.',
        '..055555r443320.',
        '..0444443332210.',
        '..0333332222110.',
        '...00000000000..',
    ], WHITE, ['#0f1c4a', '#1c3a86', '#2f66c4', '#5a9aec', '#9acbff', '#e4f4ff'], r='#d8342e', W='#fffaf0', k='#2a1c26')


def yellowcake():
    c = Canvas(16, 16)
    cx, cy, rx, ry, h = 7.5, 5.8, 7, 3.6, 5
    rnd = random.Random(92)
    for y in range(16):
        for x in range(16):
            px, py = x + 0.5 - cx, y + 0.5 - cy
            a = math.degrees(math.atan2(py / ry, px / rx))
            cut = 8 < a < 74
            r = (px / rx) ** 2 + (py / ry) ** 2
            if r <= 1 and not cut:
                i = 5 if r < 0.62 else 4
                if px + py * 2 < -4.6:
                    i = 6
                if rnd.random() < 0.2:
                    i -= 1
                c.set(x, y, YELLOW[i])
                continue
            if abs(px) >= rx:
                continue
            edge = ry * math.sqrt(1 - (px / rx) ** 2)
            front = math.degrees(math.atan2(edge / ry, px / rx))
            if front > 74 and edge < py <= edge + h:
                k = (px + rx) / (rx * 1.3)
                i = 4 if k < 0.22 else 3 if k < 0.6 else 2
                if rnd.random() < 0.25:
                    i -= 1
                c.set(x, y, YELLOW[i])
            elif px > 0 and py > 0 and py <= px * 0.06 + h + 0.3 and px <= rx - 0.2:
                i = 1 if px < 2 else 2
                if rnd.random() < 0.3 and px >= 2:
                    i = 3
                c.set(x, y, YELLOW[i])
    outline(c, YELLOW[0], YELLOW[2])
    for x, y, i in ((11, 13, 3), (12, 13, 2), (13, 12, 4), (14, 14, 3), (9, 14, 2)):
        c.set(x, y, YELLOW[i])
    return c


def enriched_uranium():
    c = Canvas(16, 16)
    pellet = [
        '.00000.',
        '0355530',
        '3566553',
        '1355531',
        '1433311',
        '1322211',
        '1322211',
        '0221110',
        '.00000.',
    ]
    keys = {str(k): v for k, v in enumerate(URANIUM)}
    for x, y in ((4, 0), (0, 6), (8, 6)):
        c.stamp(pellet, x, y, keys)
    c.set(7, 13, URANIUM[0])
    c.set(7, 12, URANIUM[0])
    return glow(c, URANIUM[4], 0.25)


def depleted_uranium():
    return art([
        '.....000000.....',
        '...0044444300...',
        '..034433332230..',
        '..055322222330..',
        '..054433333220..',
        '..054443332210..',
        '..065544433220..',
        '..0443y3322210..',
        '..043yky322210..',
        '..04ykyky22210..',
        '..0yyykyyy2210..',
        '..065444433220..',
        '..044333322210..',
        '..044333322210..',
        '...0333322210...',
        '.....000000.....',
    ], OLIVE, y='#f0c030', k='#241d16')


def slag():
    return art([
        '................',
        '................',
        '....0000........',
        '...056540000....',
        '..05544305540...',
        '..0454304544300.',
        '.044430344433320',
        '.0344333403ec210',
        '0334r33330edcb10',
        '033rR3222332cb0.',
        '0223r32002222110',
        '.022233202221110',
        '.01122232221110',
        '..001122211100..',
        '....0000000.....',
        '................',
    ], ['#120d12', '#261d22', '#3c3236', '#584a4a', '#7c6c66', '#b0a194', '#e8dfd0'], ['#0c2a30', '#16505a', '#2a8a8c', '#6ad0c0', '#c8fff0'], r='#a2482a', R='#f08a3c')


def anode_sludge():
    return art([
        '................',
        '................',
        '................',
        '................',
        '.....00000......',
        '...003445300....',
        '..03455443320...',
        '.0344554433g200.',
        '.03g443332232210',
        '0333332222222210',
        '032222g2222s2210',
        '02s222222221g110',
        '012222212s21110.',
        '.01122100111110.',
        '..00110..00010..',
        '....00.....0....',
    ], ['#0e0b14', '#1f1926', '#322a38', '#4a4050', '#72657a', '#c4b8cc'], g='#f0c23c', s='#dfe8ee')


def glow(c, color, strength=0.5, reach=1):
    """Soft halo of transparent pixels around the solid shape."""
    solid = c.px[..., 3] > 200
    for y in range(16):
        for x in range(16):
            if solid[y, x]:
                continue
            best = min((math.hypot(x - xx, y - yy) for yy in range(max(0, y - reach), min(16, y + reach + 1))
                        for xx in range(max(0, x - reach), min(16, x + reach + 1)) if solid[yy, xx]), default=99)
            if best <= reach + 0.3:
                c.set(x, y, color, int(255 * strength / best))
    return c


def light_lanthanide_concentrate():
    return art([
        '................',
        '................',
        '.......PP.......',
        '.....0PpPG0.....',
        '...006pPGpG600..',
        '.0066PpGpPYG6500',
        '066PPpPgPYGYy550',
        '056pPGpYpgyYyz50',
        '045qpPgpyPYgyz40',
        '0344qgpqgyzyz430',
        '.0334qhqzhzz320.',
        '..003344433300..',
        '....00333300....',
        '......0220......',
        '.......00.......',
        '................',
    ], WHITE, P='#f0d6fa', p='#cba2e2', q='#9470b4', G='#d4f0ba', g='#9ccf8c', h='#6a9c70', Y='#fff4c8', y='#eed780', z='#bd9a50')


def heavy_lanthanide_concentrate():
    return art([
        '................',
        '.......0........',
        '.....00R00......',
        '....0RrsRr0.....',
        '...0rsRrTsr00...',
        '..0rtrsrsrosr0..',
        '.0fsrsrosrsrsb0.',
        '.0efsssrsssssc0.',
        '.0eeffssssffcc0.',
        '.0deeeffffedcb0.',
        '..0deeeeeddcb0..',
        '..0ddeeedddcb0..',
        '..0cddddddcba0..',
        '...0cddddcba0...',
        '...0bbccccba0...',
        '....00000000....',
    ], GRAPHITE, IRON, R='#e8b0a4', r='#b86c70', s='#7a3c50', T='#7ed0a4', t='#3c8c70', o='#dca850')


def platinum_group_residue():
    return art([
        '................',
        '...........000..',
        '.........006650',
        '.......00655c650',
        '.....00655bgb540',
        '...00655bacbc540',
        '..0655bagbcab430',
        '.0655bcbabca5430',
        '.055bagbcgb54320',
        '.055acbbca544320',
        '.0665bca5543320',
        '.0456655443320.',
        '.03444443320...',
        '..03333320.....',
        '...000000.......',
        '................',
    ], WHITE, ['#14121c', '#2c2a38', '#5c5a68', '#8c8a96'], g='#f8fcff')


def graphite_electrode():
    lut = {-5: 2, -4: 4, -3: 5, -2: 4, -1: 3, 0: 3, 1: 2, 2: 2, 3: 1, 4: 2, 5: 0}
    hot = ['#5a1008', '#a42c0c', '#e8601a', '#ffa832', '#ffe88a']
    def radius(t):
        if t > 13:
            return None
        return 3 if t > 8 else 5
    def shade(k, t, s):
        if t > 8:
            thread = (t - s) % 4 < 2
            return GRAPHITE[max(0, min(6, round(3 - k * 2) + (1 if thread else -1)))]
        i = lut[int(s)]
        if t in (7, 8):
            i = min(6, i + 1)
        if t < -4:
            return mix(GRAPHITE[i], hot[min(4, i)], min(1, (-4 - t) / 6))
        return GRAPHITE[i]
    def cap(k, d):
        edge = k * k + d * d
        return hot[2 if edge > 0.7 else 3 if edge > 0.3 else 4]
    return outline(lathe(radius, shade, cap, -9, 3), GRAPHITE[0], None)


def carbon_fiber():
    c = Canvas(16, 16)
    for y in range(1, 15):
        for x in range(1, 15):
            i, j = (x - 1) // 2, (y - 1) // 2
            a, b = (x - 1) % 2, (y - 1) % 2
            sheen = 1.1 * math.cos((x + y - 10) / 4.2)
            if (i + j) % 4 < 2:
                v = 3.4 + (0.6 if a == 0 else -0.6) + sheen
            else:
                v = 1.6 + (0.5 if b == 0 else -0.6) + sheen * 0.7
            c.set(x, y, GRAPHITE[max(0, min(6, round(v)))])
    for x, y in ((1, 1), (14, 1), (1, 14)):
        c.px[y, x] = 0
    for k in range(5):
        for x in range(14 - k + 1, 16):
            if 14 - (4 - k) <= 15 and x < 16:
                c.px[10 + k, min(15, x)] = 0
    for k in range(5):
        for m in range(5 - k):
            c.set(10 + k, 14 - k - m if False else 10 + m, GRAPHITE[5 if m == 0 or k == 0 else 4])
    for x in (3, 7, 11):
        c.set(x, 0, GRAPHITE[3])
    for x in (4, 8):
        c.set(x, 15, GRAPHITE[1])
    return outline(c, GRAPHITE[0], None)


def polymer_sheet():
    p = ['#5c3a1c', '#a06e2c', '#d8a648', '#f0cc74', '#f8e4a4', '#fff6d4', '#ffffff']
    c = Canvas(16, 16)
    for ox, oy, back in ((3, 1, True), (1, 3, False)):
        for y in range(12):
            for x in range(12):
                if (x, y) in ((0, 0), (11, 0), (0, 11), (11, 11)):
                    continue
                d = x + y
                edge = x in (0, 11) or y in (0, 11)
                if edge:
                    color, alpha = p[1 if x == 11 or y == 11 else 3], 255
                else:
                    streak = d in (6, 7, 8, 10)
                    color, alpha = p[6 if streak else 4 if d < 12 else 3], 235 if streak else 165
                if back:
                    color = mix(color, p[2], 0.35)
                xx, yy = ox + x, oy + y
                if c.px[yy, xx, 3] and alpha < 255:
                    color, alpha = mix(rgb(c.px[yy, xx]), color, 0.62), 225
                c.set(xx, yy, color, alpha)
    return c


def rgb(pixel):
    return '#%02x%02x%02x' % tuple(int(v) for v in pixel[:3])


DRAWINGS = {name: value for name, value in globals().items() if callable(value)}
