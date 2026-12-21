#!/usr/bin/env python3
"""Writes the sound of two wooden moon blocks landing: make_pua_drop.py OUT.wav (standard library only)."""
import math
import random
import struct
import sys
import wave

RATE = 44100
SECONDS = 0.5
# When each knock lands, how loud it is, and how the block's pitch sits: two blocks, then a small bounce.
KNOCKS = [(0.005, 1.0, 1.0), (0.075, 0.8, 1.12), (0.195, 0.28, 1.05)]
# The wood's modes: frequency in Hz, share of the sound, decay in seconds.
MODES = [(620, 1.0, 0.040), (1480, 0.55, 0.026), (2350, 0.3, 0.018)]
PEAK = 10 ** (-3 / 20)


def main(path):
    noise = random.Random(7)
    out = [0.0] * int(RATE * SECONDS)
    for start, gain, pitch in KNOCKS:
        first = int(start * RATE)
        for i in range(first, len(out)):
            t = (i - first) / RATE
            tone = sum(a * math.sin(2 * math.pi * f * pitch * t) * math.exp(-t / d) for f, a, d in MODES)
            click = noise.uniform(-1, 1) * 0.6 * math.exp(-t / 0.0015) if t < 0.004 else 0.0
            out[i] += gain * (tone + click)
    # Fade the last 20 ms so the file never ends on a step.
    fade = int(0.02 * RATE)
    for k in range(fade):
        out[-1 - k] *= k / fade
    top = max(abs(v) for v in out)
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(v / top * PEAK * 32767)) for v in out))


if __name__ == "__main__":
    main(sys.argv[1])
