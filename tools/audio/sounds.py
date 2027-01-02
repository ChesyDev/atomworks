"""All sounds of the mod. Every tone belongs to C major, so many machines in one room still sound like one chord."""
import math

import numpy as np

from .dsp import *

C2, G2, C3, E3, G3, C4, D4, E4, G4, C5, E5, G5, C6, E6, G6, C7 = (65.41, 98.0, 130.81, 164.81, 196.0, 261.63, 293.66, 329.63, 392.0, 523.25, 659.26, 783.99, 1046.5, 1318.5,
                                                                1568.0, 2093.0)
SOUNDS = {}


class Sound:
    def __init__(self, build, subtitle, loop, target):
        self.id, self.build, self.subtitle, self.loop, self.target = build.__name__, build, subtitle, loop, target

    def render(self):
        return master(self.build(random('atomworks', self.id)), self.target, self.loop)


def sound(subtitle, loop=False, target=-20.0):
    """Target is the loudness in LUFS."""
    def register(build):
        SOUNDS[build.__name__] = Sound(build, subtitle, loop, target)
        return build
    return register


LOOP = {'loop': True, 'target': -25.0}


@sound('Electrolyzer hums', **LOOP)
def electrolyzer_hum(rnd):
    n = seconds(6)
    hum = np.zeros(n)
    for i, share in enumerate((0.75, 0.7, 0.4, 0.32, 0.12, 0.1, 0.05, 0.04)):
        hum += share * voice(rnd, G2 * (i + 1), n)
    bed = noise(rnd, n, band(180, 700))
    bubbles = np.zeros(n)
    at = 0.0
    while at < 6:
        size = rnd.uniform(0, 1) ** 1.6
        bubbles = place(bubbles, _bubble(rnd, 1500 - 950 * size), at, 0.35 + 0.65 * size)
        at += rnd.exponential(0.085) if rnd.random() < 0.7 else rnd.uniform(0.12, 0.34)
    bubbles = room(shape(bubbles, low(2300)), rnd, 0.35, 0.8)
    return level(hum, -21) + level(bed, -40) + level(bubbles, -29)


def _bubble(rnd, freq):
    """Bubble that leaves an electrode: a short tone that slides up while it dies away."""
    ring = 0.011 + 9.0 / freq
    t = time(seconds(ring * 6))
    pitch = freq * (1 + rnd.uniform(0.10, 0.32) * np.minimum(1, t / (ring * 2.5)))
    return glide(pitch) * swell(len(t), 0.0025, ring) * fade_out(len(t), 0.004)


@sound('Arc crackles', **LOOP)
def arc_crackle(rnd):
    n = seconds(4)
    mains = np.abs(tone(G2 / 2, n)) ** 1.5
    unrest = wander(rnd, n, 6, 0.22)
    buzz = sum(share * tone(G2 * k, n, rnd.uniform(0, 6.28)) for k, share in ((1, 1), (2, 0.8), (3, 0.5), (4, 0.42), (5, 0.24), (6, 0.2), (7, 0.12), (8, 0.12), (10, 0.06)))
    roar = noise(rnd, n, band(130, 620)) * (0.45 + 0.8 * mains) * unrest
    sizzle = noise(rnd, n, band(900, 3000)) * mains * wander(rnd, n, 9, 0.35)
    sparks = np.zeros(n)
    at = 0.0
    while at < 4:
        size = min(1.0, rnd.lognormal(-1.35, 0.6))
        sparks = place(sparks, _spark(rnd, size), at, size)
        at += rnd.exponential(0.034) if rnd.random() < 0.8 else rnd.uniform(0.05, 0.16)
    sparks = room(shape(sparks, band(500, 3600)), rnd, 0.3, 0.5)
    return level(buzz * unrest, -29) + level(roar, -26) + level(sizzle, -43) + level(sparks, -32)


def _spark(rnd, size):
    k = seconds(0.012 + 0.03 * size)
    grain = noise(rnd, k, band(700, 4200))
    return grain * swell(k, 0.0008, 0.0022 + 0.006 * size) * fade_out(k, 0.003)


@sound('Centrifuge spins', **LOOP)
def centrifuge_spin(rnd):
    n = seconds(4)
    turn = 11.0
    whirr = sum(share * voice(rnd, C3 * k, n, beat=k % 3 + 1) for k, share in ((1, 1), (2, 0.55), (3, 0.3), (4, 0.2), (5, 0.07), (6, 0.08), (8, 0.03)))
    whirr = whirr * (1 + 0.16 * tone(turn, n))
    air = noise(rnd, n, band(260, 1500)) * (1 + 0.38 * tone(turn, n, 0.9)) * (1 + 0.14 * tone(turn * 3, n))
    rumble = noise(rnd, n, band(55, 130)) * (1 + 0.3 * tone(turn, n, 2.0))
    return level(whirr, -24) + level(air, -31) + level(rumble, -29)


@sound('Laser etches', target=-22.0)
def laser_etch(rnd):
    n = seconds(1.2)
    t = time(n)
    raster = (0.5 - 0.5 * np.cos(2 * np.pi * 21 * t)) ** 1.5
    charge = 1 - 0.32 * np.exp(-t / 0.045)
    beam = glide(C5 * charge) + 0.5 * glide(G5 * charge, 1.0) + 0.2 * glide(2 * C5 * charge, 0.4) + 0.08 * glide(2 * G5 * charge, 2.0)
    sizzle = noise(rnd, n, band(2400, 5000))
    field = glide(C3 * charge) + 0.45 * glide(C4 * charge, 0.7)
    out = beam * (0.35 + 0.65 * raster) * 0.6 + sizzle * raster * 0.11 + 0.3 * field
    out = out * gate(n, 0, 0.98, 0.05, 0.16)
    k = seconds(0.1)
    snap = noise(rnd, k, band(500, 2200)) * swell(k, 0.002, 0.012) * fade_out(k, 0.03)
    out = place(out, snap, 0.0, 0.22, loop=False)
    return room(out, rnd, 0.45, 0.35, loop=False) * fade_out(n, 0.12)


@sound('Turbine whirs', **LOOP)
def turbine_loop(rnd):
    n = seconds(5)
    rush = noise(rnd, n, [(40, -30), (120, -8), (300, 0), (520, -3), (1100, -9), (2200, -20), (5000, -38), (12000, -70)]) * wander(rnd, n, 0.8, 0.1)
    blades = sum(share * voice(rnd, C4 * k, n, beat=2) for k, share in ((1, 1), (1.5, 0.5), (2, 0.42), (3, 0.16), (4, 0.09)))
    whine = voice(rnd, G6, n, beat=3, drift=0.25) + 0.4 * voice(rnd, C7, n, beat=4, drift=0.25)
    rumble = noise(rnd, n, band(50, 110)) + 0.5 * level(voice(rnd, C2, n), 0)
    return level(rush, -26) + level(blades, -31) + level(whine, -44) + level(rumble, -30)


@sound('Cryocooler pumps', **LOOP)
def cryo_pump(rnd):
    n = seconds(2.4)
    motor = sum(share * voice(rnd, C2 * k, n) for k, share in ((1, 1), (2, 0.8), (3, 0.35), (4, 0.25), (6, 0.08)))
    out = level(motor, -29)
    for at, pitch, force in ((0.0, 1.0, 1.0), (1.2, 0.92, 0.84)):
        k = seconds(0.55)
        bright, dark = noise(rnd, k, band(900, 2600)), noise(rnd, k, band(260, 900))
        t = time(k)
        breath = (bright * np.exp(-t / 0.055) + dark * np.exp(-t / 0.15)) * swell(k, 0.035, 0.4) * fade_out(k, 0.1)
        out = place(out, breath, at + 0.05, 0.042 * force)
        k = seconds(0.3)
        drop = pitch * (92 + 70 * np.exp(-time(k) / 0.02))
        thud = glide(drop) * swell(k, 0.003, 0.06) + 0.35 * glide(drop * 2.7) * swell(k, 0.002, 0.03)
        out = place(out, thud * fade_out(k, 0.05), at, 0.17 * force)
        k = seconds(0.09)
        valve = (glide(np.full(k, 640.0 * pitch)) + 0.5 * glide(np.full(k, 1180.0 * pitch))) * swell(k, 0.0015, 0.011) * fade_out(k, 0.02)
        out = place(out, valve, at + 0.62, 0.045 * force)
    return room(out, rnd, 0.35, 0.3)


@sound('Gas hisses', target=-22.0)
def gas_hiss(rnd):
    n = seconds(1.4)
    t = time(n)
    bright, middle, dark = noise(rnd, n, band(2300, 5200)), noise(rnd, n, band(1000, 2300)), noise(rnd, n, band(300, 1000))
    out = 0.55 * bright * swell(n, 0.03, 0.16) + 0.8 * middle * swell(n, 0.03, 0.3) + 0.45 * dark * swell(n, 0.05, 0.36)
    out *= 1 + 0.12 * np.sin(2 * np.pi * 23 * t) * np.exp(-t / 0.4)
    return out * fade_out(n, 0.35)


GLASS = ((1, 1, 1.15), (2.32, 0.30, 0.5), (4.25, 0.12, 0.22), (6.63, 0.045, 0.11))


@sound('Crystal chimes')
def crystal_chime(rnd):
    n = seconds(2.6)
    out = np.zeros(n)
    for at, freq, size in ((0.0, C6, 0.85), (0.11, G6, 0.6), (0.24, C7, 0.34), (0.24, E6, 0.42)):
        for shift in (-0.6, 0.6):
            out = place(out, bell(freq + shift, 2.3, GLASS), at, size * 0.5, loop=False)
    return room(out, rnd, 1.1, 0.22, loop=False) * fade_out(n, 0.7)


@sound('Reactor hums', **LOOP)
def reactor_hum(rnd):
    n = seconds(8)
    tones = ((C2, 1.0, 1), (G2, 0.62, 2), (C3, 0.72, 1), (G3, 0.36, 2), (C4, 0.2, 3), (E4, 0.06, 2), (G4, 0.07, 3))
    core = sum(share * voice(rnd, freq, n, beat, 0.12, 0.2) for freq, share, beat in tones)
    water = noise(rnd, n, [(60, -20), (160, -4), (320, 0), (700, -7), (1500, -20), (4000, -44), (12000, -80)]) * wander(rnd, n, 0.5, 0.18)
    glow = voice(rnd, C5, n, 2, 0.5) + 0.6 * voice(rnd, G5, n, 3, 0.6)
    return level(core, -22) + level(water, -35) + level(glow, -47)


@sound('Reactor alarm sounds', loop=True, target=-21.0)
def reactor_alarm(rnd):
    n = seconds(2)
    out = np.zeros(n)
    for start, freq in ((0.0, C5), (0.42, G4), (0.84, C5)):
        k = seconds(0.4)
        horn = sum(share * np.sin(2 * np.pi * freq * m * time(k) + 0.4 * m) for m, share in ((1, 1), (2, 0.34), (3, 0.36), (4, 0.1), (5, 0.12), (7, 0.03)))
        horn = soft(horn / 1.6, 1.2) * (1 - 0.14 * np.cos(2 * np.pi * 15 * time(k)))
        out = place(out, horn * gate(k, 0, 0.37, 0.014, 0.06), start)
    return room(shape(out, low(2400)), rnd, 0.9, 0.35)


@sound('Siren wails', loop=True, target=-18.0)
def alarm_siren(rnd):
    """Motor siren that runs up and down once, the loop closes in the middle of the low note."""
    n = seconds(4)
    t = time(n)
    bend = 0.5 - 0.5 * np.cos(2 * np.pi * t / 4)
    freq = G4 + (C5 - G4) * bend ** 0.8
    phase = 2 * np.pi * np.cumsum(freq) / (n / 4)
    phase *= np.round(phase[-1] / (2 * np.pi)) * 2 * np.pi / phase[-1]
    horn = sum(share * np.sin(phase * m + 0.5 * m) for m, share in ((1, 1), (2, 0.5), (3, 0.34), (4, 0.2), (5, 0.12), (6, 0.06)))
    horn = soft(horn / 1.7, 1.3) * (0.8 + 0.2 * bend)
    return room(shape(horn, low(2600)), rnd, 1.1, 0.3)


@sound('Nuclear bomb explodes', target=-13.0)
def nuclear_blast(rnd):
    """A hard crack, then a very deep boom that rolls away for a long time."""
    n = seconds(9)
    t = time(n)
    sub = glide(C2 * (0.48 + 1.5 * np.exp(-t / 0.09))) * swell(n, 0.004, 1.5)
    crack = noise(rnd, n, band(200, 3600)) * swell(n, 0.002, 0.16)
    boom = noise(rnd, n, band(32, 190)) * swell(n, 0.03, 1.3)
    roll = noise(rnd, n, band(40, 320)) * wander(rnd, n, 2.2, 0.6) * swell(n, 0.5, 2.6)
    wind = noise(rnd, n, band(250, 1100)) * swell(n, 0.7, 1.4)
    out = soft(0.9 * sub + 0.5 * crack + 1.2 * level(boom, -12) + 0.9 * level(roll, -17) + 0.5 * level(wind, -30), 1.6)
    return room(out, rnd, 2.4, 0.25, loop=False) * fade_out(n, 2.5)


@sound('Geiger counter clicks', target=-24.0)
def geiger_click(rnd):
    n = seconds(0.06)
    t = time(n)
    snap = np.sin(2 * np.pi * 1750 * t) * np.exp(-t / 0.0016) + 0.45 * np.sin(2 * np.pi * 3300 * t + 0.4) * np.exp(-t / 0.0007)
    body = 0.4 * np.sin(2 * np.pi * 620 * t) * np.exp(-t / 0.003)
    return (snap + body) * np.minimum(1, t / 0.00018) * fade_out(n, 0.02)


@sound('Particles accelerate')
def accelerator_pulse(rnd):
    n = seconds(1.3)
    t = time(n)
    way = np.clip(t / 0.95, 0, 1)
    pitch = C3 * 2 ** (3 * way ** 1.35)
    push = np.where(t < 0.95, 0.06 + 0.94 * way ** 1.8, np.exp(-(t - 0.95) / 0.085))
    body = glide(pitch) + 0.42 * glide(pitch * 1.5, 1.0) + 0.24 * glide(pitch * 2, 0.5) + 0.08 * glide(pitch * 3, 0.2)
    flutter = 1 + 0.2 * way * glide(9 + 30 * way)
    air = noise(rnd, n, band(500, 1400)) * (1 - way) + noise(rnd, n, band(1500, 4200)) * way
    out = body * push * flutter + 0.16 * air * push
    k = seconds(0.34)
    thump = glide(C2 * (1 + 0.8 * np.exp(-time(k) / 0.03))) * swell(k, 0.01, 0.09) * fade_out(k, 0.05)
    out = place(out, thump, 0.93, 0.8, loop=False)
    return room(out * np.minimum(1, t / 0.03), rnd, 0.7, 0.28, loop=False) * fade_out(n, 0.12)


@sound('Particles collide', target=-17.0)
def collision(rnd):
    n = seconds(3.2)
    t = time(n)
    drop = C2 * (0.72 + 1.6 * np.exp(-t / 0.045))
    hit = glide(drop) * swell(n, 0.003, 0.42) + 0.5 * glide(drop * 2, 0.5) * swell(n, 0.002, 0.2)
    knock = noise(rnd, n, band(160, 900)) * swell(n, 0.002, 0.07) + 0.35 * noise(rnd, n, band(900, 3000)) * swell(n, 0.002, 0.035)
    boom = noise(rnd, n, band(60, 260)) * swell(n, 0.02, 0.5)
    shimmer = np.zeros(n)
    for i, freq in enumerate((C6, E6, G6, C7, E6 * 2, G6 * 2)):
        for shift in (-1.7, 0, 1.3):
            ring = glide(np.full(n, freq + shift), rnd.uniform(0, 6.28)) * swell(n, 0.12 + 0.05 * i, 0.95 - 0.09 * i, 0.03 * i)
            shimmer += ring * 0.8 ** i * (1 + 0.35 * np.sin(2 * np.pi * (4.1 + 0.9 * i) * t + i))
    out = 0.95 * soft(hit, 2.2) + 0.36 * knock + 0.16 * boom + 0.042 * shimmer
    return room(out, rnd, 1.8, 0.25, loop=False) * fade_out(n, 0.9)


@sound('Plasma flows', **LOOP)
def fusion_loop(rnd):
    n = seconds(8)
    chord = ((C2, 0.8, 1), (G2, 0.7, 2), (C3, 0.75, 1), (G3, 0.55, 2), (C4, 0.46, 3), (D4, 0.28, 2), (E4, 0.34, 1), (G4, 0.24, 3), (C5, 0.16, 2), (E5, 0.09, 3), (G5, 0.07, 2))
    pad = np.zeros(n)
    for freq, share, beat in chord:
        pad += share * voice(rnd, freq, n, beat, 0.22, 0.24)
    throb = 1 + 0.2 * tone(2, n) + 0.07 * tone(4, n, 1.0)
    stream = noise(rnd, n, band(240, 900)) * wander(rnd, n, 0.7, 0.2) * throb
    spray = noise(rnd, n, band(1500, 4200)) * wander(rnd, n, 1.4, 0.3)
    return level(pad * throb, -23) + level(stream, -34) + level(spray, -47)


CELESTA = ((1, 1, 0.62), (2, 0.16, 0.3), (3, 0.07, 0.16), (4.02, 0.16, 0.1), (6.8, 0.03, 0.05))


@sound('Element discovered')
def discover(rnd):
    n = seconds(2.2)
    out = np.zeros(n)
    for at, freq, size in ((0.0, G5, 0.6), (0.10, C6, 0.7), (0.20, E6, 0.75), (0.36, G6, 0.95), (0.36, C6, 0.42), (0.36, E6, 0.34)):
        out = place(out, bell(freq, 1.7, CELESTA, 0.0025), at, size, loop=False)
    for at, freq, size in ((0.0, C4, 0.22), (0.36, C4, 0.34), (0.36, G4, 0.26), (0.36, E5, 0.14)):
        k = seconds(1.5)
        warm = glide(np.full(k, freq)) + 0.11 * glide(np.full(k, freq * 3)) + 0.2 * glide(np.full(k, freq * 2))
        out = place(out, warm * swell(k, 0.02, 0.42) * fade_out(k, 0.2), at, size, loop=False)
    return room(out, rnd, 0.9, 0.2, loop=False) * fade_out(n, 0.6)
