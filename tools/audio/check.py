#!/usr/bin/env python3
"""Measures the sounds, because levels, spectra and loop seams can be judged without ears.

python3 tools/audio/check.py                      table for all sounds
python3 tools/audio/check.py -o out.png gas_hiss  spectrograms too
"""
import argparse
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

import numpy as np
from PIL import Image, ImageDraw

from audio.dsp import RATE, loudness, rms, seconds, weighted
from audio.sounds import SOUNDS

BANDS = ((20, 120), (120, 400), (400, 1000), (1000, 2500), (2500, 5000), (5000, 10000), (10000, 20000))


def shares(x):
    """Share of the heard energy per band in percent."""
    power = np.abs(np.fft.rfft(weighted(x))) ** 2
    freqs = np.fft.rfftfreq(len(x), 1 / RATE)
    total = power.sum()
    return [100 * power[(freqs >= a) & (freqs < b)].sum() / total for a, b in BANDS]


def centroid(x):
    power = np.abs(np.fft.rfft(weighted(x))) ** 2
    return float((power * np.fft.rfftfreq(len(x), 1 / RATE)).sum() / power.sum())


def seam(x):
    """Step between the last and the first sample compared to usual steps, and the strongest high tone burst at the seam compared to other places."""
    steps = np.abs(np.diff(x))
    jump = abs(x[0] - x[-1]) / np.percentile(steps, 99)
    curve = np.abs(np.convolve(np.concatenate([x[-64:], x, x[:64]]), [1, -4, 6, -4, 1], 'valid'))
    around = np.concatenate([curve[:128], curve[-128:]]).max()
    return jump, around / np.percentile(curve, 99.9)


def restless(x):
    """Spread of the level between slices of 200 ms in decibels."""
    k = seconds(0.2)
    y = weighted(x)
    parts = [rms(y[i:i + k]) for i in range(0, len(y) - k + 1, k)]
    return 20 * math.log10(max(parts) / max(1e-9, min(parts)))


def spectrogram(x, loop, width=560, height=230):
    """Time to the right, 40 Hz to 16 kHz upward on a logarithmic scale, 70 dB range."""
    size = 4096 if len(x) > RATE // 2 else 256
    padded = np.concatenate([x[-size // 2:], x, x[:size]] if loop else [np.zeros(size // 2), x, np.zeros(size)])
    window = np.hanning(size)
    starts = np.linspace(0, len(x) - 1, width).astype(int)
    freqs = 40 * (16000 / 40) ** (np.arange(height) / (height - 1))
    bins = np.clip(freqs * size / RATE, 0, size // 2 - 1)
    low = bins.astype(int)
    image = np.zeros((height, width))
    for i, s in enumerate(starts):
        line = np.abs(np.fft.rfft(padded[s:s + size] * window)) / window.sum() * 2
        image[:, i] = line[low] + (line[low + 1] - line[low]) * (bins - low)
    scale = np.clip(1 + 20 * np.log10(np.maximum(image, 1e-9)) / 90 + 0.12, 0, 1)[::-1]
    stops = np.array([[10, 10, 24], [44, 24, 92], [150, 44, 110], [240, 110, 60], [255, 220, 120], [255, 255, 240]], dtype=float)
    at = scale * (len(stops) - 1)
    k = np.minimum(at.astype(int), len(stops) - 2)
    return Image.fromarray((stops[k] + (stops[k + 1] - stops[k]) * (at - k)[..., None]).astype(np.uint8), 'RGB')


def panel(id, x, loop):
    width, height = 560, 230
    sheet = Image.new('RGB', (width + 44, height + 78), (24, 26, 32))
    pen = ImageDraw.Draw(sheet)
    sheet.paste(spectrogram(x, loop), (40, 16))
    for f, text in ((100, '100'), (500, '500'), (1000, '1k'), (4000, '4k'), (10000, '10k')):
        y = 16 + height - 1 - (height - 1) * math.log(f / 40) / math.log(400)
        pen.text((8, y - 6), text, fill=(200, 200, 210))
        pen.line((36, y, 40, y), fill=(200, 200, 210))
    pen.text((40, 2), '%s  %.2f s' % (id, len(x) / RATE), fill=(255, 255, 255))
    for i in range(width):
        part = x[int(i * len(x) / width):max(int(i * len(x) / width) + 1, int((i + 1) * len(x) / width))]
        pen.line((40 + i, 16 + height + 30 - part.max() * 30, 40 + i, 16 + height + 30 - part.min() * 30), fill=(110, 200, 220))
    return sheet


def report(entries):
    print('%-18s %5s %7s %6s %6s %6s %5s  %s' % ('sound', 'sec', 'LUFS', 'peak', 'crest', 'center', 'seam', ' '.join('%5s' % ('<' + str(b)) for _, b in BANDS)))
    for id, x, loop in entries:
        peak = 20 * math.log10(np.abs(x).max())
        jump, burst = seam(x) if loop else (0, 0)
        note = '%.1f/%.1f' % (jump, burst) if loop else '-'
        print('%-18s %5.2f %7.1f %6.1f %6.1f %6.0f %9s %s  flat %.1f' % (id, len(x) / RATE, loudness(x, loop), peak, peak - 20 * math.log10(rms(x)), centroid(x), note,
                                                                    ' '.join('%5.1f' % v for v in shares(x)), restless(x) if loop else 0))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('ids', nargs='*')
    parser.add_argument('-o', '--out')
    args = parser.parse_args()
    entries = [(s.id, s.render(), s.loop) for s in SOUNDS.values() if not args.ids or s.id in args.ids]
    report(entries)
    if args.out:
        panels = [panel(*entry) for entry in entries]
        columns = min(3, len(panels))
        w, h = panels[0].size
        sheet = Image.new('RGB', (columns * w, math.ceil(len(panels) / columns) * h))
        for i, p in enumerate(panels):
            sheet.paste(p, (i % columns * w, i // columns * h))
        sheet.save(args.out)


if __name__ == '__main__':
    main()
