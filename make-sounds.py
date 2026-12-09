"""Generate original, quiet mechanical UI sounds without external samples."""
from pathlib import Path
import math, random, struct, wave
out = Path(__file__).parent / 'dist' / 'sounds'
out.mkdir(parents=True, exist_ok=True)
for name, sec, low, high, seed, tail in [
    ('click', .067, 510, 1660, 98, 53),
    ('pick', .085, 760, 1970, 12, 45),
    ('pixel', .035, 680, 2180, 73, 132),
]:
    randomizer = random.Random(seed)
    samples = []
    memory = 0.0
    for i in range(round(22050 * sec)):
        t = i / 22050
        random_noise = randomizer.uniform(-1, 1)
        memory = .72 * memory + .28 * random_noise
        knock = (.18 * math.sin(2 * math.pi * low * t) + .09 * math.sin(2 * math.pi * high * t)) * math.exp(-tail * t)
        shell = (random_noise - .55 * memory) * .32 * math.exp(-235 * t)
        latch = 0.0
        if name == 'pick' and t >= .021:
            d = t - .021
            latch = .11 * math.sin(2 * math.pi * 1230 * d) * math.exp(-58 * d) * min(1, d * 1200)
        sample = (knock + shell + latch) * min(1, t * 1900) * min(1, (sec-t) * 950)
        samples.append(round(sample * 32767))
    with wave.open(str(out / (name + '.wav')), 'wb') as f:
        f.setparams((1, 2, 22050, 0, 'NONE', 'not compressed'))
        f.writeframes(struct.pack('<' + 'h' * len(samples), *samples))
