"""Synthesises every sound effect and music loop. Run: python tools/build-sounds.py (needs ffmpeg and numpy)."""
import subprocess, tempfile, wave
from pathlib import Path
import numpy as np

RATE = 44100
OUT = Path(__file__).resolve().parent.parent / "app/src/main/res/raw"
rng = np.random.default_rng(4)
NOTE = {n: i for i, n in enumerate(["c", "cs", "d", "ds", "e", "f", "fs", "g", "gs", "a", "as", "b"])}


def hz(name):
    return 440 * 2 ** ((NOTE[name[:-1]] + 12 * (int(name[-1]) + 1) - 69) / 12)


def sweep(f0, f1, dur, decay=8.0, harmonics=((1, 1.0),), attack=0.006):
    t = np.arange(int(RATE * dur)) / RATE
    phase = 2 * np.pi * np.cumsum(f0 + (f1 - f0) * t / dur) / RATE
    env = np.minimum(1, t / attack) * np.exp(-decay * t) * np.minimum(1, (dur - t) / 0.01)
    return env * sum(a * np.sin(phase * h) for h, a in harmonics)


def noise(dur, cutoff, decay, attack=0.004):
    n = int(RATE * dur)
    t = np.arange(n) / RATE
    spectrum = np.fft.rfft(rng.uniform(-1, 1, n))
    f = np.fft.rfftfreq(n, 1 / RATE)
    lo, hi = cutoff
    spectrum *= 1 / (1 + (f / hi) ** 4) * (f > lo)
    x = np.fft.irfft(spectrum, n)
    return x / np.abs(x).max() * np.minimum(1, t / attack) * np.exp(-decay * t) * np.minimum(1, (dur - t) / 0.01)


def mix(parts, total):
    out = np.zeros(int(RATE * total))
    for start, samples, gain in parts:
        o = int(start * RATE)
        part = samples[: max(0, len(out) - o)]
        out[o:o + len(part)] += part * gain
    return out


BELL = ((1, 1.0), (2, 0.35), (4, 0.18))
bell = lambda f, dur=0.6: sweep(f, f, dur, 6.5, BELL)
marimba = lambda f, dur=0.7: sweep(f, f, dur, 7.5, ((1, 1.0), (4, 0.22), (10, 0.04)), 0.003)
pluck = lambda f, dur=0.5: sweep(f, f, dur, 7.0, ((1, 1.0), (2, 0.5), (3, 0.25), (4, 0.12)), 0.004)
soft = lambda f, dur: sweep(f, f, dur, 1.4, ((1, 1.0), (2, 0.15)), 0.09)


def brass(f, dur=0.55):
    t = np.arange(int(RATE * dur)) / RATE
    phase = 2 * np.pi * np.cumsum(f * (1 + 0.006 * np.sin(2 * np.pi * 5.5 * t))) / RATE
    env = np.minimum(1, t / 0.04) * np.minimum(1, (dur - t) / 0.09)
    return env * sum(np.sin(phase * h) / h ** 1.15 * np.minimum(1, t / (0.02 * h)) for h in range(1, 9))


def write(path, samples, peak=23000):
    samples = np.asarray(samples) / np.abs(samples).max() * peak
    with wave.open(str(path), "wb") as f:
        f.setnchannels(1); f.setsampwidth(2); f.setframerate(RATE)
        f.writeframes(samples.astype("<i2").tobytes())


def save(name, samples):
    write(OUT / f"{name}.wav", samples)


def music(name, samples):
    with tempfile.TemporaryDirectory() as d:
        write(Path(d) / "m.wav", samples, 20000)
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", f"{d}/m.wav", "-c:a", "libvorbis", "-q:a", "3", str(OUT / f"{name}.ogg")], check=True)


def loop(beat, chords, melody, lead, bass_gain=0.5, drums=False, pad=False):
    """Notes that ring past the end wrap to the start, so the loop has no seam."""
    total = beat * 4 * len(chords)
    parts = []
    for bar, notes in enumerate(chords):
        at = bar * 4 * beat
        if pad:
            parts += [(at, soft(hz(n), 4 * beat), 0.22) for n in notes]
            parts.append((at, soft(hz(notes[0]) / 2, 4 * beat), 0.35))
        else:
            parts.append((at, pluck(hz(notes[0]) / 2, 0.7), bass_gain))
            parts.append((at + 2 * beat, pluck(hz(notes[2]) / 2, 0.7), bass_gain * 0.8))
            for b in (1, 3):
                parts += [(at + b * beat, pluck(hz(n), 0.3), 0.16) for n in notes]
        if drums:
            for e in range(8):
                parts.append((at + e * beat / 2, noise(0.05, (5000, 12000), 60), 0.06 if e % 2 == 0 else 0.1))
    t = 0.0
    for token in melody.split():
        name, _, length = token.partition(":")
        length = float(length or 1)
        if name != "r":
            parts.append((t * beat, lead(hz(name), min(1.6, 0.5 + length * beat)), 0.55))
        t += length
    assert abs(t - 4 * len(chords)) < 1e-6, (t, len(chords))
    long = mix(parts, total + 2)
    n = int(RATE * total)
    long[: len(long) - n] += long[n:]
    return long[:n]


OUT.mkdir(parents=True, exist_ok=True)
save("grab", sweep(420, 880, 0.12, 14))
save("tap", sweep(700, 520, 0.09, 26, BELL))
save("boing", mix([(0, sweep(520, 260, 0.16, 9), 1), (0.13, sweep(250, 380, 0.18, 12), 0.7)], 0.32))
save("chomp", mix([(0, noise(0.08, (80, 2600), 30), 1), (0.05, noise(0.1, (80, 1800), 26), 0.8), (0, sweep(210, 120, 0.12, 22), 0.4)], 0.17))
save("yummy", mix([(0, bell(659), 0.8), (0.11, bell(880), 0.8), (0.22, bell(1109), 0.9)], 0.85))
save("good", mix([(0, bell(784, 0.4), 0.8), (0.08, bell(1175, 0.5), 0.9)], 0.6))
save("giggle", mix([(i * 0.105, sweep(620 + 50 * (i % 2), 880 + 60 * (i % 2), 0.09, 9, ((1, 1), (2, 0.3))), 1 - i * 0.13) for i in range(5)], 0.55))
save("pop", mix([(0, noise(0.09, (300, 5000), 45), 0.8), (0, sweep(900, 160, 0.09, 24), 1)], 0.12))
save("splash", mix([(0, noise(0.5, (200, 3500), 8, 0.02), 0.9)] + [(0.08 + i * 0.07, sweep(500 + 170 * i, 900 + 200 * i, 0.07, 18), 0.4) for i in range(4)], 0.55))
save("scrub", mix([(0, noise(0.11, (900, 6000), 14, 0.03), 0.8), (0.1, noise(0.1, (700, 4500), 16, 0.03), 0.6)], 0.22))
save("chop", mix([(0, noise(0.05, (200, 4000), 70), 1), (0.01, sweep(330, 190, 0.09, 34), 0.8)], 0.12))
save("whoosh", noise(0.5, (150, 2200), 5, 0.18))
save("puff", noise(0.3, (100, 1300), 9, 0.05))
save("rocket", mix([(0, noise(2.4, (40, 900), 0.7, 0.5), 1), (0, sweep(70, 190, 2.4, 0.6, ((1, 1), (2, 0.4)), 0.5), 0.5)], 2.4))
save("star", mix([(i * 0.055, bell(f, 0.5), 0.7) for i, f in enumerate((1047, 1319, 1568, 2093))], 0.8))
save("magic", mix([(i * 0.045, bell(f, 0.6), 0.5) for i, f in enumerate((784, 988, 1175, 1568, 1976, 2349, 3136))], 1.0))
save("unwrap", mix([(0, noise(0.12, (1500, 9000), 14, 0.02), 0.7), (0.12, noise(0.16, (1200, 8000), 12, 0.03), 0.8)], 0.32))
save("beep", mix([(0, sweep(880, 880, 0.12, 6), 1)], 0.13))
save("drum", mix([(0, sweep(190, 70, 0.3, 12), 1), (0, noise(0.04, (100, 2000), 60), 0.4)], 0.32))
save("cymbal", noise(0.7, (4000, 14000), 6))
save("train", mix([(0, brass(622, 0.3), 0.5), (0, brass(740, 0.3), 0.5), (0.36, brass(622, 0.6), 0.5), (0.36, brass(740, 0.6), 0.5)], 1.0))
save("fire", mix([(0, noise(0.7, (60, 1500), 4, 0.08), 1)] + [(0.1 + 0.09 * i, noise(0.02, (1500, 7000), 100), 0.5) for i in range(6)], 0.75))
melody = [(0, 523), (0.13, 659), (0.26, 784), (0.39, 1047), (0.65, 784), (0.78, 1047)]
save("celebrate", mix([(t, bell(f), 0.8) for t, f in melody] + [(0.98, bell(f, 1.3), 0.6) for f in (523, 659, 784, 1047)], 2.3))
save("fanfare", mix([(0, brass(523, 0.16), 0.6), (0.17, brass(523, 0.16), 0.6), (0.34, brass(784, 0.7), 0.7), (0.34, brass(659, 0.7), 0.5)] + [(0.4 + i * 0.07, bell(f, 0.8), 0.4) for i, f in enumerate((1047, 1319, 1568, 2093))], 1.5))
for i, n in enumerate(["c5", "d5", "e5", "f5", "g5", "a5", "b5", "c6"]):
    save(f"xylo_{i}", marimba(hz(n)))
for i, n in enumerate(["c4", "e4", "g4"]):
    save(f"trumpet_{i}", brass(hz(n)))

C, F, G, Am, Dm, Em = ["c4", "e4", "g4"], ["f3", "a3", "c4"], ["g3", "b3", "d4"], ["a3", "c4", "e4"], ["d4", "f4", "a4"], ["e4", "g4", "b4"]
music("music_menu", loop(0.5, [C, Am, F, G, C, Am, F, G, F, C, Dm, G, F, G, C, C],
    "e5 g5 e5 c5 a4:2 c5:2 f5 e5 d5 c5 d5:3 r e5 g5 a5 g5 e5:2 c5:2 a4 c5 d5 f5 g5:3 r "
    "a5:1.5 g5:0.5 f5 a5 g5:2 e5:2 f5 e5 d5 e5 d5:3 r a5 f5 c5 a4 b4 d5 g5 b4 c5:2 e5 g5 c6:3 r", marimba))
music("music_play", loop(0.42, [C, F, C, G, C, F, G, C, Am, Em, F, C, Dm, G, C, G],
    "c5 e5 g5:2 a5 f5 c5:2 e5 g5 e5 c5 d5:3 r c5 e5 g5:2 a5 c6 a5:2 g5 f5 e5 d5 c5:3 r "
    "a5 r e5 r g5 r b4 r a4 c5 f5 a5 g5:3 r f5 f5 e5 d5 g5 g5 f5 d5 e5 c5 d5 b4 g4:3 r", pluck, drums=True))
music("music_calm", loop(0.72, [C, F, C, G, Am, F, G, C],
    "g5:2 e5:2 f5:2 a4:2 e5:2 c5:2 d5:4 e5:2 a5:2 c5:2 f5:2 d5:2 b4:2 c5:4", bell, pad=True))
