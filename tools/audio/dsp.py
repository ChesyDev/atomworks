"""Sound synthesis with numpy only. Signals are float arrays at 44100 Hz, mono.

Loops are made periodic from the start: noise comes from a spectrum with random phases, tones get a whole number of cycles,
filters and reverb work on the circle and events near the end wrap around to the start. So there is no seam to hide.
"""
import math
import zlib

import numpy as np

RATE = 44100


def seconds(length):
    return int(round(length * RATE))


def random(*name):
    return np.random.default_rng(zlib.crc32('|'.join(map(str, name)).encode()))


def time(n):
    return np.arange(n) / RATE


def db(value):
    return 10 ** (value / 20)


# tones

def cycles(freq, n):
    """Nearest frequency that fits a whole number of times into the loop."""
    return max(1, round(freq * n / RATE)) * RATE / n


def tone(freq, n, phase=0.0, loop=True):
    f = cycles(freq, n) if loop else freq
    return np.sin(2 * np.pi * f * time(n) + phase)


def slow(n, turns, depth, phase=0.0):
    """Gentle change of level around one, turns is the number of waves in the loop."""
    return 1 + depth * np.sin(2 * np.pi * turns * np.arange(n) / n + phase)


def voice(rnd, freq, n, beat=1, drift=0.08, width=0.14):
    """Tone with two quiet neighbours a few cycles away, so the note breathes instead of standing still."""
    f = cycles(freq, n)
    step = RATE / n
    pair = tone(f - beat * step, n, rnd.uniform(0, 6.28)) + tone(f + beat * step, n, rnd.uniform(0, 6.28))
    return (width * pair + tone(f, n, rnd.uniform(0, 6.28))) * slow(n, int(rnd.integers(1, 4)), drift, rnd.uniform(0, 6.28))


def glide(freqs, phase=0.0):
    """Sine that follows an array of frequencies."""
    return np.sin(phase + 2 * np.pi * np.cumsum(freqs) / RATE)


def bell(freq, length, partials, attack=0.004):
    """Struck sound from (ratio, level, decay in seconds)."""
    t = time(seconds(length))
    out = np.zeros(len(t))
    for i, (ratio, level, decay) in enumerate(partials):
        if freq * ratio < RATE * 0.45:
            out += level * np.exp(-t / decay) * np.sin(2 * np.pi * freq * ratio * t + i * 0.7)
    return out * np.minimum(1, t / attack) * fade_out(len(t), 0.03)


# noise and filters

def response(freqs, points):
    """Gain curve through (frequency, decibel) points, straight lines on a logarithmic scale."""
    f, g = zip(*sorted(points))
    return db(np.interp(np.log(np.maximum(freqs, 1)), np.log(f), g))


def noise(rnd, n, points):
    """Noise with the given spectrum, it repeats without a seam and has a level of one."""
    freqs = np.fft.rfftfreq(n, 1 / RATE)
    size = response(freqs, points) * rnd.rayleigh(1, len(freqs))
    size[0] = 0
    out = np.fft.irfft(size * np.exp(1j * rnd.uniform(0, 2 * np.pi, len(freqs))), n)
    return out / rms(out)


def shape(x, points, loop=True):
    """Filters with a gain curve, on the circle for loops."""
    n = len(x) if loop else len(x) + RATE // 4
    out = np.fft.irfft(np.fft.rfft(x, n) * response(np.fft.rfftfreq(n, 1 / RATE), points), n)
    return out[:len(x)]


def low(freq, slope=12):
    return [(20, 0), (freq, -3), (freq * 2, -3 - slope), (freq * 8, -3 - slope * 3)]


def band(start, end, slope=12):
    return [(start / 8, -slope * 3), (start / 2, -slope), (start, -2), (math.sqrt(start * end), 0), (end, -2), (end * 2, -slope), (end * 8, -slope * 3)]


def wander(rnd, n, speed, depth):
    """Random slow change around one. Speed is about how many times per second it turns."""
    curve = noise(rnd, n, [(speed / 4, 0), (speed, 0), (speed * 2, -30), (speed * 8, -90)])
    return np.maximum(0, 1 + depth * curve)


# envelopes and events

def fade_out(n, length):
    out = np.ones(n)
    k = min(n, seconds(length))
    out[n - k:] = 0.5 + 0.5 * np.cos(np.linspace(0, np.pi, k))
    return out


def swell(n, attack, decay, start=0.0):
    """Rises smoothly and falls off exponentially."""
    t = time(n) - start
    rise = np.clip(t / attack, 0, 1)
    return np.where(t < 0, 0, rise * rise * (3 - 2 * rise) * np.exp(-np.maximum(0, t - attack) / decay))


def gate(n, start, end, attack, release):
    t = time(n)
    up = np.clip((t - start) / attack, 0, 1)
    down = np.clip((end - t) / release, 0, 1)
    return (0.5 - 0.5 * np.cos(np.pi * up)) * (0.5 - 0.5 * np.cos(np.pi * down))


def place(target, sound, at, level=1.0, loop=True):
    """Adds a short sound at a time in seconds."""
    start = seconds(at)
    if loop:
        index = (start + np.arange(len(sound))) % len(target)
        np.add.at(target, index, level * sound)
    else:
        end = min(len(target), start + len(sound))
        target[start:end] += level * sound[:end - start]
    return target


def room(x, rnd, length, mix, points=((100, -6), (300, 0), (2500, 0), (6000, -12), (12000, -40)), loop=True):
    """Small diffuse room. High tones die first."""
    k = seconds(length * 1.4)
    t = time(k)
    tail = np.zeros(k)
    for start, end, decay in ((120, 900, length / 5), (900, 3000, length / 7), (3000, 7000, length / 11)):
        tail += noise(rnd, k, band(start, end)) * np.exp(-t / decay)
    tail *= np.minimum(1, t / 0.006) * fade_out(k, 0.05)
    tail /= math.sqrt((tail ** 2).sum())
    n = len(x) if loop else len(x) + k
    if loop and k > n:
        raise ValueError('the room is longer than the loop')
    wet = np.fft.irfft(np.fft.rfft(x, n) * np.fft.rfft(tail, n), n)[:len(x)]
    return x + mix * shape(wet, list(points), loop)


def soft(x, drive=1.0):
    """Rounds off peaks."""
    return np.tanh(x * drive) / math.tanh(drive)


# levels

def rms(x):
    return math.sqrt(float(np.mean(x ** 2))) or 1e-12


def level(x, value):
    return x * (db(value) / rms(x))


def _weighting(n):
    """K weighting of ITU BS.1770 as a gain per frequency."""
    z = np.exp(-2j * np.pi * np.fft.rfftfreq(n))
    k = math.tan(math.pi * 1681.974450955533 / RATE)
    q, gain = 0.7071752369554196, 10 ** (3.999843853973347 / 20)
    middle = gain ** 0.4996667741545416
    a0 = 1 + k / q + k * k
    top = ((gain + middle * k / q + k * k) + 2 * (k * k - gain) * z + (gain - middle * k / q + k * k) * z * z) / a0
    shelf = top / (1 + 2 * (k * k - 1) / a0 * z + (1 - k / q + k * k) / a0 * z * z)
    k, q = math.tan(math.pi * 38.13547087602444 / RATE), 0.5003270373238773
    a0 = 1 + k / q + k * k
    high = (1 - 2 * z + z * z) / (1 + 2 * (k * k - 1) / a0 * z + (1 - k / q + k * k) / a0 * z * z)
    return np.abs(shelf * high)


def weighted(x):
    return np.fft.irfft(np.fft.rfft(x) * _weighting(len(x)), len(x))


def loudness(x, loop):
    """LUFS. Loops use the whole length, single sounds the loudest 400 ms, so a long tail does not count."""
    n = seconds(0.4)
    if loop:
        power = float(np.mean(weighted(x) ** 2))
    else:
        y = weighted(np.concatenate([x, np.zeros(n)])) ** 2
        total = np.concatenate([[0], np.cumsum(y)])
        power = float((total[n:] - total[:-n]).max() / n)
    return -0.691 + 10 * math.log10(max(power, 1e-12))


def master(x, target, loop, ceiling=-3.0):
    """Removes any offset, sets the loudness and keeps peaks below the ceiling."""
    x = x - np.mean(x) if loop else x
    for _ in range(6):
        x = x * db(target - loudness(x, loop))
        peak = np.abs(x).max()
        if peak <= db(ceiling):
            break
        x = soft(x / peak, 1.0) * peak
    peak = np.abs(x).max()
    return x * min(1, db(ceiling) / peak)
