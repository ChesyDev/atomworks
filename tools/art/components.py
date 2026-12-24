"""Pixel art for the material and component items. Every item has its own drawing."""
import math
import random

from .core import Canvas, mix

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
URANIUM = ['#0c2418', '#164a1e', '#2f7d1e', '#5cb824', '#96e038', '#ccf870', '#f6ffd0']
OLIVE = ['#171a18', '#292e26', '#3f4636', '#596248', '#7a8262', '#a4a786', '#d2cfb0']


def art(rows, main, second=None, third=None, fourth=None, **extra):
    """Ascii drawing, 16 by 16. Digits use the main ramp, a to g the second, h to n the third, A to G the fourth."""
    if len(rows) != 16 or any(len(r) != 16 for r in rows):
        raise ValueError('not 16 by 16: ' + ' '.join('%d:%d' % (i, len(r)) for i, r in enumerate(rows) if len(r) != 16))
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


def rim(inside):
    """Maps edge pixels to a light value, negative on the lit upper left side."""
    result = {}
    for x, y in inside:
        out = [d[0] + d[1] for d in ((1, 0), (0, 1), (-1, 0), (0, -1)) if (x + d[0], y + d[1]) not in inside]
        if out:
            result[x, y] = sum(out)
    return result


def outline(c, dark, soft=None):
    """Darkens the silhouette, the lower right strongly and the upper left softly."""
    solid = c.px[..., 3] > 0
    for y in range(16):
        for x in range(16):
            if not solid[y, x]:
                continue
            low = y == 15 or x == 15 or not solid[y + 1, x] or not solid[y, x + 1]
            high = y == 0 or x == 0 or not solid[y - 1, x] or not solid[y, x - 1]
            if low:
                c.set(x, y, dark)
            elif high and soft:
                c.set(x, y, soft)
    return c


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


def rgb(pixel):
    return '#%02x%02x%02x' % tuple(int(v) for v in pixel[:3])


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
    y = ['#5a3c04', '#96700a', '#c89e10', '#eec81c', '#fbe33a', '#fff486', '#fffdd8']
    return art([
        '................',
        '......0000......',
        '....00565400....',
        '...0565564430...',
        '..056556545430..',
        '.05565455454430.',
        '.04654545443430.',
        'age4345434343bba',
        'agffe43feedccbaa',
        '.agfeeddccbbbaa.',
        '.aggffeeddccbba.',
        '.afeeddccbbbaaa.',
        '.aYYkkYYkkYYkka.',
        '.aYkkYYkkYYkkYa.',
        '.afeeddccbbbaaa.',
        '..aaaaaaaaaaaa..',
    ], y, IRON, Y='#f6cc2c', k='#22202c')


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
        '.01122232221110.',
        '..001122211100..',
        '....0000000.....',
        '................',
    ], ['#120d12', '#261d22', '#3c3236', '#584a4a', '#7c6c66', '#b0a194', '#e8dfd0'], ['#0c2a30', '#16505a', '#2a8a8c', '#6ad0c0', '#c8fff0'], r='#a2482a', R='#f08a3c')


def anode_sludge():
    return art([
        '................',
        '................',
        '................',
        '......00000.....',
        '....003454300...',
        '...03455443320..',
        '..0345543332220.',
        '.034554g3322s210',
        '.033433332222210',
        '0333s32222222210',
        '03222222gG222210',
        '0122s2222222110.',
        '.01222211S21110.',
        '..011210011110..',
        '...0110..0110...',
        '....00....00....',
    ], ['#0e0b14', '#1f1926', '#322a38', '#4a4050', '#756880', '#cdc2d6'], g='#f0c23c', G='#a87a20', s='#b8c4d0', S='#dfe8ee')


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
        '.........006650.',
        '.......00655c650',
        '.....00655bgb540',
        '...00655bacbc540',
        '..0655bagbcab430',
        '.0655bcbabca5430',
        '.055bagbcgb54320',
        '.055acbbca544320',
        '.0665bca5543320.',
        '.0456655443320..',
        '.03444443320....',
        '..03333320......',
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
    for y in range(10, 15):
        for x in range(10, 15):
            if x + y > 24:
                c.px[y, x] = 0
            else:
                c.set(x, y, GRAPHITE[5 if x == 10 or y == 10 else 4])
    for x in (3, 7, 11):
        c.set(x, 0, GRAPHITE[3])
    for x in (4, 8):
        c.set(x, 15, GRAPHITE[1])
    return outline(c, GRAPHITE[0], None)


def polymer_sheet():
    p = ['#7a2c10', '#c4601a', '#f08c24', '#ffb04a', '#ffd48c', '#ffeccc', '#ffffff']
    c = Canvas(16, 16)
    for ox, oy, back in ((3, 1, True), (0, 3, False)):
        for y in range(12):
            for x in range(13):
                if (x, y) in ((0, 0), (12, 0), (0, 11), (12, 11)) or not back and x + y > 20:
                    continue
                d = x + y
                fold = not back and d in (19, 20)
                low = x == 12 or y == 11
                if fold:
                    color, alpha = p[5 if d == 19 else 4], 255
                elif x in (0, 12) or y in (0, 11):
                    color, alpha = p[1 if low else 4], 255
                else:
                    streak = d in (6, 7, 9)
                    color, alpha = p[6 if streak else 3 if d < 13 else 2], 235 if streak else 118
                if back and alpha == 255:
                    color = p[1 if low else 2]
                xx, yy = ox + x, oy + y
                if c.px[yy, xx, 3] and alpha < 255:
                    color, alpha = mix(rgb(c.px[yy, xx]), color, 0.45 if alpha < 200 else 0.9), 185 if alpha < 200 else 235
                c.set(xx, yy, color, alpha)
    for x, y in ((11, 12), (10, 13), (9, 14)):
        c.set(x, y, p[1])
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


def silicon_wafer():
    sheen = ['#3a2f86', '#4348b4', '#3a70d8', '#2fa4e0', '#3ccfc8', '#7fdc94', '#d6e070', '#f8c868', '#f4927c', '#e070b0', '#a05cc8', '#6048b0']
    c = Canvas(16, 16)
    inside = {(x, y) for x, y, _, _ in disc(8, 8, 7.1) if y < 14}
    edge = rim(inside)
    for x, y in inside:
        if (x, y) in edge:
            lit = edge[x, y]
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


def gallium_arsenide_boule():
    """Boule on its side, two wafers are already sawn off."""
    g = ['#181230', '#2f2450', '#4d3a70', '#745a92', '#a385b4', '#d6bcd8', '#fbeef6']
    lut = [3, 5, 6, 6, 5, 4, 3, 2, 1, 1, 2]
    half = {0: 1, 1: 1, 2: 2.2, 3: 3.6, 4: 4.6, 5: 5.2, 6: 5.2, 7: 5.2, 8: 5.2, 9: 5.2, 11: 5.2, 12: 5.2, 14: 5.2, 15: 5.2}
    c = Canvas(16, 16)
    for x, r in half.items():
        for y in range(16):
            k = (y + 0.5 - 8) / r
            if abs(k) > 1:
                continue
            i = lut[min(10, int((k + 1) * 5.5))]
            if x < 2:
                c.set(x, y, STEEL[5 if k < 0 else 2])
                continue
            i += 1 if x in (11, 14) else -1 if x in (9, 12, 15) else 0
            c.set(x, y, g[max(1, min(6, i))])
    for x in half:
        ys = [y for y in range(16) if c.px[y, x, 3]]
        if x > 1:
            c.set(x, ys[0], g[1])
            c.set(x, ys[-1], g[0])
    return c


def gallium_arsenide_wafer():
    g = ['#181230', '#2c2150', '#45326c', '#694a8c', '#9a72b2', '#d0a8d4', '#fdeaf6']
    warm = ['#5c3050', '#8c4c5c', '#c07c70', '#ecb890']
    inside = {(x, y) for x, y, _, _ in disc(8, 8, 7.1) if x > 2}
    edge = rim(inside)
    c = Canvas(16, 16)
    for x, y in inside:
        v = x + y
        i = 3 if v < 8 else 6 if v in (9, 10) else 5 if v in (8, 11) else 3 if v == 12 else 5 if v == 13 else 3 if v < 17 else 2
        color = g[i]
        if v > 17:
            color = warm[min(3, v - 18)]
        if (x - 2) % 4 == 3 or y % 4 == 3:
            color = mix(color, g[0], 0.42)
        if (x, y) in edge:
            color = g[5 if edge[x, y] < 0 and v < 13 else 4 if v < 14 else 0]
        c.set(x, y, color)
    return c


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
    c = lathe(lambda t: 6 if t <= 11 else None, shade, cap, -6, 4)
    for x, y in ((1, 9), (6, 14)):
        c.px[y, x] = 0
    for x, y in ((2, 12), (3, 13), (4, 13), (5, 13), (6, 13)):
        c.set(x, y, RUBY[1])
    return c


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


def garnet_boule():
    return art([
        '................',
        '....00000000....',
        '..006666555500..',
        '.06666655555540.',
        '0566665555554430',
        '0456666555544320',
        '0545555554443220',
        '0544333333332210',
        '0544433333332210',
        '0544433333322210',
        '0544433333323210',
        '0544433333233210',
        '.04443333233320.',
        '..004433334300..',
        '....00000000....',
        '................',
    ], GARNET)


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


def excimer(gas):
    c = art([
        '................',
        '....0B....0B....',
        '....0F....0F....',
        '000.0D0000D0.000',
        '0650gggggggg0540',
        '0654........4430',
        '0643........4320',
        '0543........3320',
        '0543........3320',
        '0533........3210',
        '0432........2210',
        '0320gggggggg0110',
        '000.0C0000C0.000',
        '....0E....0E....',
        '....0B....0B....',
        '................',
    ], STEEL, None, None, BRASS, g='#5d7f96')
    for y in range(5, 11):
        for x in range(4, 12):
            if gas:
                d = abs(y - 7.5 - 0.6 * math.sin(x * 1.3))
                color = gas[3 if d < 0.9 else 2 if d < 1.7 else 1 if d < 2.6 else 0]
                c.set(x, y, color, 255 if d < 1.7 else 235)
            else:
                shine = x + y in (11, 12, 14)
                c.set(x, y, '#ffffff' if shine else '#cfe8f0' if y < 8 else '#9fc0d0', 230 if shine else 90 if y < 9 else 120)
    if gas:
        glow(c, gas[1], 0.3)
    return c


def empty_excimer_cell():
    return excimer(None)


def excimer_cell():
    return excimer(['#4a1cc0', '#8a3cf0', '#c884ff', '#ffffff'])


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


def solar_cell():
    p = ['#070c26', '#101b50', '#1b3080', '#2c50b4', '#4d82de', '#93c0f6', '#e2f2ff']
    c = Canvas(16, 16)
    for y in range(1, 15):
        for x in range(1, 15):
            k = min(x - 1, 14 - x) + min(y - 1, 14 - y)
            if k < 2:
                continue
            d = x + y
            i = 4 if d in (9, 10, 11) else 5 if d == 12 else 3 if d < 17 else 2
            if y % 2 == 0:
                i -= 1
            color = p[i]
            if x in (5, 10):
                color = '#eef4f8' if d < 14 else '#b4c2d0'
            if x in (1, 14) or y in (1, 14) or k == 2:
                color = STEEL[5] if x + y < 14 and (x == 1 or y == 1 or k == 2) else STEEL[0] if x == 14 or y == 14 or k == 2 else STEEL[3]
            c.set(x, y, color)
    return c


def lithium_cell():
    return art([
        '......0000......',
        '.....0fecb0.....',
        '...00edcbba00...',
        '..0gfeeddccbb0..',
        '..0feeddccbba0..',
        '..066555443320..',
        '..06555W443320..',
        '..0655WW443320..',
        '..065WWW433320..',
        '..05WWWWWW3220..',
        '..0544WWW33220..',
        '..0544WW333210..',
        '..0544W3332210..',
        '..0gfeeddccba0..',
        '..0fedddccbba0..',
        '...0000000000...',
    ], ['#2a0a24', '#6a1038', '#a81a48', '#d8305a', '#f25a78', '#ff94a0', '#ffd4d4'], STEEL, W='#fffdf0')


def neodymium_magnet():
    red = ['#3a0a1a', '#7a1424', '#b8262c', '#e24a3c', '#f88464', '#ffc4a4', '#fff0e0']
    blue = ['#0c1238', '#1a2a6c', '#2a4aa8', '#4274d8', '#74a8f4', '#b8dcff', '#f0faff']
    return art([
        '................',
        '................',
        '...........000..',
        '.........00fed0.',
        '.......006gfeeb0',
        '.....00566gfedb0',
        '...005665fedcba0',
        '.0066555gfdcbba0',
        '0nm6544fedcbbaa0',
        '0ml5443eccbbaa0.',
        '0lk4333cbbaa00..',
        '0kj3222baa00....',
        '.0j2111000......',
        '..01100.........',
        '...00...........',
        '................',
    ], red, blue, STEEL)


def samarium_magnet():
    body = ['#2e2414', '#5c4a24', '#8e783c', '#bca65c', '#dccc88', '#f2e8b8', '#fffce8']
    return art([
        '................',
        '..0000....0000..',
        '.0ggfe0..0gfed0.',
        '.0gfed0..0fedc0.',
        '.0feda0..0edca0.',
        '.066530..054320.',
        '.066430..054320.',
        '.065430..054320.',
        '.065430..044320.',
        '.06544300443320.',
        '.05554433433210.',
        '..055544333320..',
        '..044544333210..',
        '...0033332100...',
        '.....000000.....',
        '................',
    ], body, STEEL)


def superconducting_wire():
    c = Canvas(16, 16)
    wound = {3: 2, 4: 4, 5: 5, 6: 5, 7: 4, 8: 4, 9: 3, 10: 3, 11: 2, 12: 1}
    for y, i in wound.items():
        for x in range(4, 12):
            c.set(x, y, VIOLET[i if x % 2 else max(0, i - 2)])
    for x0 in (1, 12):
        for y in range(1, 15):
            for x in range(3):
                if y in (1, 14) and x != 1:
                    continue
                i = (4, 5, 2)[x] - (1 if y > 9 else 0) - (1 if y > 12 else 0) + (1 if y < 3 else 0)
                c.set(x0 + x, y, STEEL[i])
        c.set(x0 + 1, 7, STEEL[0])
        c.set(x0 + 1, 8, STEEL[2])
    outline(c, STEEL[0], None)
    for x, y, i in ((9, 13, 4), (10, 14, 5), (11, 15, 4), (8, 13, 3), (12, 15, 3)):
        c.set(x, y, VIOLET[i])
    return c


def superconducting_coil():
    c = Canvas(16, 16)
    for x, y, dx, dy in disc(8, 8, 7.5):
        r = math.hypot(dx, dy) * 7.5
        if r < 2.7:
            continue
        a = math.degrees(math.atan2(dy, dx)) % 360
        lit = -(dx * 0.8 + dy)
        tube = 1 - ((r - 5) / 2.7) ** 2
        part = ((a + 15) % 30) / 30
        i = round(1.7 + tube * 2.2 + lit * 1.5) + (1 if part < 0.5 else -1)
        c.set(x, y, VIOLET[max(1, min(6, i))])
    outline(c, VIOLET[0], VIOLET[1])
    for x, y in ((4, 2), (2, 6), (9, 3)):
        c.set(x, y, CYAN[6])
        c.set(x, y + 1, CYAN[5])
    for x, y in ((11, 12), (13, 10)):
        c.set(x, y, COPPER[4])
        c.set(x + 1, y + 1, COPPER[5])
        c.set(x + 2, y + 2, COPPER[2])
        c.set(x + 1, y + 2, COPPER[0])
        c.set(x, y + 1, COPPER[1])
    return c


def turbine_blade():
    """The ridge runs from one edge at the root to the other edge at the tip, so the airfoil looks twisted."""
    c = Canvas(16, 16)
    wide = {-13: 2, -12: 3, -11: 3, -10: 2, -9: 4, -8: 4, -7: 3, -6: 7, -5: 7, -4: 7}
    for y in range(16):
        for x in range(16):
            t, s = x - y, x + y - 15
            if t < -13 or t > 13:
                continue
            if t < -3:
                if abs(s) > wide[t]:
                    continue
                if t > -7:
                    i = 6 if s < -2 else 5 if s < 2 else 4 if s < 5 else 3
                    i -= 2 if t == -6 else 0
                else:
                    i = (4 if s < -1 else 3 if s < 1 else 2) - (1 if t in (-10, -7) else 0)
                c.set(x, y, STEEL[i])
                continue
            k = (t + 3) / 16
            left, right = -5 - 0.8 * math.sin(k * math.pi) + 1.6 * k * k, 4.2 + 1.2 * math.sin(k * math.pi)
            if left <= s <= right:
                d = s - (-4.6 + 7.6 * k)
                i = 6 if -0.6 <= d <= 0.6 else 5 if -2.6 < d < 0 else 4 if d < 0 else 3 if d < 3 else 2
                color = STEEL[1 if t == -3 else i]
                if t > 9:
                    color = mix(color, ['#e8b060', '#d08070', '#9a68b0', '#6a60b8'][t - 10], 0.55)
                c.set(x, y, color)
    return outline(c, STEEL[0], None)


def fuel_rod(pellet, band, clad=STEEL, plug=STEEL, window='#141420'):
    lut = {-4: 1, -3: 5, -2: 6, -1: 4, 0: 4, 1: 3, 2: 2, 3: 1, 4: 0}
    def shade(k, t, s):
        s = int(s)
        if t > 10 or t < -10:
            return plug[max(0, lut[s] - (1 if t in (11, -11) else 0))]
        if t in (9, 10, -9, -10):
            return band[max(0, min(6, lut[s]))]
        if abs(s) <= 1 or s == 2:
            return pellet(t, s) or window
        return clad[lut[s]]
    return outline(lathe(lambda t: 4 if -14 < t < 14 else None, shade), clad[0], clad[1])


def empty_fuel_rod():
    return fuel_rod(lambda t, s: STEEL[4] if t > 3 and (t + s) % 4 < 2 else '#262a3a' if s == 2 else None, STEEL)


def uranium_fuel_rod():
    return fuel_rod(lambda t, s: URANIUM[1] if t % 6 == 0 else URANIUM[{-1: 6, 0: 5, 1: 4, 2: 3}[s]], BRASS)


def mox_fuel_rod():
    hot = ['#2c0a14', '#6a1c16', '#b43c18', '#ee7a24', '#ffb44c', '#ffe08c', '#fff6cc']
    return fuel_rod(lambda t, s: hot[0] if t % 4 == 0 else hot[({-1: 5, 0: 4, 1: 3, 2: 2} if (t // 4) % 2 else {-1: 3, 0: 2, 1: 2, 2: 1})[s]], ['#3a1410', '#6a241a', '#9c3a20', '#cc5c28', '#ec8c48', '#fcc088', '#fff0d0'])


def thorium_fuel_rod():
    teal = ['#0c2c30', '#1a5458', '#3a8c88', '#74c4b8', '#b0ecdc', '#e0fff4', '#ffffff']
    return fuel_rod(lambda t, s: teal[1] if t % 8 == 0 else teal[2] if s == 0 and t % 8 in (3, 4, 5) else teal[{-1: 6, 0: 5, 1: 4, 2: 3}[s]], teal, plug=IRON)


def spent_fuel_rod():
    ash = ['#100e16', '#221f2a', '#38343e', '#544e56', '#746c70', '#9c928e', '#c8beb4']
    def pellet(t, s):
        if t % 5 == 0:
            return '#3aa8ff' if s < 1 else '#1c4cb0'
        return ash[{-1: 4, 0: 3, 1: 2, 2: 1}[s]]
    return glow(fuel_rod(pellet, ash, ash, ash), '#3a90ff', 0.3)


def control_rod():
    b = ['#0c0e1a', '#1a1e30', '#2b3148', '#434b66', '#66708c', '#98a2b8', '#d0d8e4']
    return art([
        '......0000......',
        '.....0gfdc0.....',
        '.....0edcb0.....',
        '...000gdcb000...',
        '..0gfeedccbba0..',
        '.0fe0ddccbb0ba0.',
        '.0ca00edcb00aa0.',
        '.0543054305430..',
        '.0543054305430..',
        '.0543054305430..',
        '.0643064306430..',
        '.0543054305430..',
        '.0543054305430..',
        '.0532053205320..',
        '.0fd00fd00fd0...',
        '..00..00..00....',
    ], b, STEEL)


def phosphor(rows, shades, sparks, seed):
    rnd = random.Random(seed)
    c = Canvas(16, 16)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                i = int(ch)
                if 2 < i and rnd.random() < 0.34:
                    i += rnd.choice((-1, -1, 1))
                c.set(x, y, shades[max(0, min(6, i))])
    glow(c, shades[4], 0.42, 1)
    for x, y, i in sparks:
        c.set(x, y, shades[i], 255 if i > 4 else 190)
    return c


def red_phosphor():
    return phosphor([
        '................',
        '................',
        '................',
        '................',
        '................',
        '.........2......',
        '........2432....',
        '....2..245432...',
        '...24324665422..',
        '..245445665432..',
        '..2456655665432.',
        '.24566556654322.',
        '.23455445543221.',
        '..122333322211..',
        '....11111111....',
        '................',
    ], ['#4a0618', '#8c0f20', '#d02428', '#f8523c', '#ff8c64', '#ffc8a4', '#fff4e4'], ((3, 3, 4), (6, 5, 5), (12, 3, 5), (9, 2, 3)), 1)


def green_phosphor():
    return phosphor([
        '................',
        '................',
        '................',
        '.......2........',
        '......243.......',
        '......2542......',
        '.....245542.....',
        '.....2566432....',
        '....245665422...',
        '....2566655432..',
        '...245665544322.',
        '..2455655443321.',
        '..2344554433221.',
        '...12233322211..',
        '.....111111.....',
        '................',
    ], ['#063018', '#0c6424', '#1cae34', '#4ae84c', '#90ff78', '#d0ffb0', '#fafff0'], ((4, 5, 5), (11, 4, 4), (12, 2, 5), (3, 8, 3)), 4)


def blue_phosphor():
    return phosphor([
        '................',
        '................',
        '................',
        '................',
        '................',
        '................',
        '.....22.........',
        '...22442....22..',
        '..245654222432..',
        '..2566654445542.',
        '.24566554566542.',
        '.24555544566542.',
        '..2344333455432.',
        '...12222223321..',
        '.....11111111...',
        '................',
    ], ['#0c0c58', '#16209c', '#2a48ec', '#4a86ff', '#86bcff', '#c4e4ff', '#f8fcff'], ((9, 5, 5), (8, 3, 4), (4, 4, 5), (13, 4, 4)), 2)


def fertilizer():
    return art([
        '..0.0.0.0.0.0...',
        '.0504050405030..',
        '..055545454320..',
        '..054444443320..',
        '.06555554444320.',
        '.0ggggggggggff0.',
        '.0WgWgWWWgWgWf0.',
        '.0WWWgWgWgWgWf0.',
        '.0WWWgWWWgWWgf0.',
        '.0WgWgWgggWgWf0.',
        '.0WgWgWgggWgWf0.',
        '.0ggggggggggff0.',
        '.05555544444320.',
        '.0554444443300rb',
        '..0444433320bwrw',
        '...00000000rwbrb',
    ], ['#4a3b2c', '#7e6a50', '#b09a78', '#d2c2a0', '#e8dcc0', '#f8f2e0', '#ffffff'], g='#3a9048', f='#27643a', W='#fffbe6', r='#e2887e', b='#6890d6', w='#f6f8fa')


def iodine_tablets():
    foil = ['#3c4458', '#6a7488', '#98a3b4', '#bfc9d4', '#dde4ea', '#f4f7f9', '#ffffff']
    return art([
        '..00000000000...',
        '.0666555555440..',
        '.06VVVVVVVVv30..',
        '.05VVVVVVVVv30..',
        '.0544444444330..',
        '.055TT454TT430..',
        '.05TWTt4TWTt20..',
        '.05TTts4TTts20..',
        '.044ss344ss320..',
        '.054TT4544kk20..',
        '.05TWTt44kfKk0..',
        '.04TTts3kKKkk0..',
        '.043ss333kk3TT..',
        '.0433333332TWTt.',
        '..000000000TTts.',
        '............ss..',
    ], foil, V='#8a4cc0', v='#5c2e90', T='#f0e0f8', W='#ffffff', t='#c8a0e0', s='#80589c', k='#2c2838', K='#565066', f='#f4f7f9')
