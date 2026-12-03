"""The built-in tune "Noël des Arcanes": an original Christmas song for the music player, synthesized here like the
"Valse des Arcanes" (music_assets.py), but to dance to: D major, 144 to the minute, sleigh bells, a celesta and a
glockenspiel singing the tune, a bouncing bass, a choir, brass in the last chorus, and a lift of a whole tone for it.

Intro (4 bars), verse, chorus, verse, chorus, bridge, last chorus in E, outro: 56 bars, about a minute and a half.
The melody, the chords' order and every sound are original, made here; numpy only.
"""
import math

import numpy as np

RATE = 44100
BPM = 144
BEAT = 60 / BPM
EIGHTH = BEAT / 2
BAR = 4 * BEAT

# ---------------------------------------------------------------------------------------------------------- the song

# Chords, as MIDI notes, in D major
D, BM, G, A, A7 = (62, 66, 69), (59, 62, 66), (55, 59, 62), (57, 61, 64), (57, 61, 64, 67)
EM7, FSM, B7 = (52, 55, 59, 62), (54, 57, 61), (59, 63, 66, 69)

# The melody, bar by bar: (MIDI note or None for a rest, length in eighths); eight eighths to a bar
VERSE = (
    [D, BM, G, A, D, BM, EM7, A7],
    [
        [(69, 1), (74, 1), (78, 1), (81, 1), (78, 2), (76, 2)],
        [(74, 2), (71, 2), (74, 1), (76, 1), (78, 2)],
        [(79, 2), (78, 1), (76, 1), (74, 2), (71, 2)],
        [(73, 3), (74, 1), (76, 4)],
        [(69, 1), (74, 1), (78, 1), (81, 1), (83, 2), (81, 2)],
        [(78, 2), (74, 2), (71, 1), (74, 1), (78, 2)],
        [(79, 1), (78, 1), (76, 1), (74, 1), (76, 2), (79, 2)],
        [(76, 3), (73, 1), (69, 4)],
    ],
)
CHORUS = (
    [G, A, FSM, BM, G, A, D, D],
    [
        [(83, 3), (81, 1), (79, 2), (81, 2)],
        [(81, 3), (79, 1), (76, 4)],
        [(78, 3), (76, 1), (73, 2), (76, 2)],
        [(74, 4), (71, 2), (74, 2)],
        [(83, 3), (81, 1), (79, 2), (83, 2)],
        [(86, 3), (85, 1), (81, 4)],
        [(78, 2), (81, 2), (79, 2), (76, 2)],
        [(74, 6), (None, 2)],
    ],
)
BRIDGE = (
    [BM, G, D, A, BM, G, EM7, B7],
    [
        [(71, 2), (74, 2), (78, 4)],
        [(79, 2), (78, 2), (74, 4)],
        [(78, 2), (76, 2), (74, 2), (69, 2)],
        [(73, 4), (76, 4)],
        [(71, 2), (74, 2), (78, 2), (83, 2)],
        [(81, 2), (79, 2), (74, 4)],
        [(76, 2), (79, 2), (83, 2), (81, 2)],
        [(78, 2), (81, 2), (83, 4)],
    ],
)
# The intro: the verse's first line on the glockenspiel alone, softly, before the beat comes in
INTRO = ([D, BM, G, A], VERSE[1][:4])
OUTRO = ([G, A, D, D], [[(79, 2), (81, 2), (83, 4)], [(81, 2), (79, 2), (76, 4)], [(74, 8)], []])

#: (name, (chords, melody), transposition, what plays)
SECTIONS = [
    ("intro", INTRO, 0, {"arp", "bells_soft", "pad", "riser", "lead_soft"}),
    ("verse", VERSE, 0, {"arp", "bells", "pad", "bass", "beat", "stabs", "lead"}),
    ("chorus", CHORUS, 0, {"arp", "bells_big", "choir", "bass_eighths", "four", "lead_big", "crash"}),
    ("verse", VERSE, 0, {"arp_high", "bells", "pad", "bass", "beat", "stabs", "lead"}),
    ("chorus", CHORUS, 0, {"arp", "bells_big", "choir", "bass_eighths", "four", "lead_big", "crash"}),
    ("bridge", BRIDGE, 0, {"bells_soft", "choir", "bass_long", "half", "lead", "roll"}),
    ("chorus", CHORUS, 2, {"arp_high", "bells_big", "choir", "bass_eighths", "four", "lead_big", "brass", "crash"}),
    ("outro", OUTRO, 2, {"bells_big", "choir", "outro"}),
]


def _hz(note):
    return 440 * 2 ** ((note - 69) / 12)


def _t(dur):
    return np.arange(int(dur * RATE)) / RATE


# ------------------------------------------------------------------------------------------------------ the voices

def celesta(freq, dur):
    """A celesta: a soft struck bar, its octave fading fast."""
    t = _t(dur + .9)
    tone = np.sin(2 * np.pi * freq * t) + .4 * np.sin(2 * np.pi * freq * 2 * t) * np.exp(-t * 4) \
        + .12 * np.sin(2 * np.pi * freq * 3.98 * t) * np.exp(-t * 11)
    return tone * np.minimum(1, t / .003) * np.exp(-t / .7)


def glock(freq, dur):
    """A glockenspiel: bright, ringing, its partials out of tune as a metal bar's are."""
    t = _t(dur + 1.2)
    out = np.zeros_like(t)
    for ratio, amp, decay in ((1, 1, 1.1), (2.76, .45, .35), (5.4, .22, .12), (8.93, .1, .05)):
        out += amp * np.sin(2 * np.pi * freq * ratio * t) * np.exp(-t / decay)
    return out * np.minimum(1, t / .001)


def pluck_bass(freq, dur):
    """A round, plucked bass: bright on the attack, darker as it rings."""
    t = _t(dur + .05)
    out = np.zeros_like(t)
    for n in range(1, 9):
        out += np.sin(2 * np.pi * freq * n * t) / n * np.exp(-t * (2 + 9 * (n - 1)))
    env = np.minimum(1, t / .004) * np.minimum(1, np.maximum(0, (dur + .05 - t) / .05))
    return out * env


def choir(freqs, dur, attack=.35):
    """A soft choir, "ooh": a few voices to each note, a little apart, with a slow vibrato."""
    t = _t(dur + .4)
    out = np.zeros_like(t)
    rng = np.random.default_rng(int(sum(freqs)))
    for f in freqs:
        for det in (-.006, -.002, .003, .007):
            vib = .004 * np.sin(2 * np.pi * (4.8 + rng.random()) * t + rng.random() * 6.28)
            ph = 2 * np.pi * np.cumsum(f * (1 + det) * (1 + vib)) / RATE
            out += np.sin(ph) + .35 * np.sin(2 * ph) + .12 * np.sin(3 * ph)
    env = np.minimum(1, t / attack) * np.minimum(1, np.maximum(0, (dur + .4 - t) / .4))
    return out * env / (len(freqs) * 4)


def brass(freq, dur):
    """A brass section: a buzzy tone that brightens as it is blown, then holds."""
    t = _t(dur + .1)
    out = np.zeros_like(t)
    bright = np.minimum(1, t / .06)
    for n in range(1, 14):
        out += np.sin(2 * np.pi * freq * (1 + .002 * (n % 3 - 1)) * n * t) / n * np.exp(-(n - 1) * (1.4 - bright))
    env = np.minimum(1, t / .025) * (.75 + .25 * np.exp(-t * 6)) * np.minimum(1, np.maximum(0, (dur + .1 - t) / .1))
    return out * env * .5


def stab(freqs, dur):
    """A short piano chord off the beat."""
    t = _t(dur)
    out = np.zeros_like(t)
    for f in freqs:
        for n, amp in ((1, 1), (2, .5), (3, .25), (4, .12)):
            out += amp * np.sin(2 * np.pi * f * n * (1 + .0004 * n * n) * t) * np.exp(-t * (5 + 4 * n))
    return out * np.minimum(1, t / .002) / len(freqs)


def _hipass(x):
    return np.diff(x, prepend=0)


_JINGLES = []


def jingle(gain=1.0, rng=None):
    """One shake of sleigh bells: a dozen little bells struck almost together, and their rattle."""
    if not _JINGLES:
        r = np.random.default_rng(2512)
        for _ in range(10):
            t = _t(.22)
            out = np.zeros_like(t)
            for _b in range(14):
                at = r.random() * .02
                f = 2600 + r.random() * 6400
                tt = np.maximum(0, t - at)
                out += (t >= at) * np.sin(2 * np.pi * f * tt) * np.exp(-tt / (.025 + r.random() * .05)) * (.5 + r.random())
            noise = _hipass(_hipass(r.normal(0, 1, len(t)))) * np.exp(-t / .03) * .25
            _JINGLES.append((out + noise) / 9)
    k = 0 if rng is None else int(rng.integers(len(_JINGLES)))
    return _JINGLES[k] * gain


def kick():
    t = _t(.3)
    ph = 2 * np.pi * np.cumsum(56 + 120 * np.exp(-t * 30)) / RATE
    return (np.sin(ph) * np.exp(-t * 11) + .3 * np.exp(-t * 400)) * .85


def snare(rng):
    t = _t(.3)
    noise = _hipass(rng.normal(0, 1, len(t))) * np.exp(-t * 16) * .6
    body = np.sin(2 * np.pi * 185 * t) * np.exp(-t * 28) * .5
    # A clap on top: three quick bursts
    clap = np.zeros_like(t)
    for at in (0, .011, .022):
        tt = np.maximum(0, t - at)
        clap += (t >= at) * _hipass(rng.normal(0, 1, len(t))) * np.exp(-tt * 60) * .35
    return noise + body + clap


def crash(rng):
    t = _t(2.4)
    n = _hipass(_hipass(rng.normal(0, 1, len(t))))
    return n * np.exp(-t / .8) * np.minimum(1, t / .002) * .22


# ------------------------------------------------------------------------------------------------------- the mixing

class Mix:
    def __init__(self, seconds):
        self.n = int(seconds * RATE)
        self.dry = np.zeros((self.n, 2))
        self.wet = np.zeros((self.n, 2))
        self.pump = np.zeros((self.n, 2))
        self.duck = np.ones(self.n)

    def add(self, sig, at, gain=1.0, pan=0.0, send=0.0, pumped=False):
        i = int(round(at * RATE))
        if i >= self.n or len(sig) == 0:
            return
        j = min(self.n, i + len(sig))
        s = sig[:j - i] * gain
        lr = np.stack([s * math.sqrt((1 - pan) / 2), s * math.sqrt((1 + pan) / 2)], 1)
        (self.pump if pumped else self.dry)[i:j] += lr
        if send:
            self.wet[i:j] += lr * send

    def kick_at(self, at):
        """The pumped voices (choir, pad, arpeggios) make room for each kick."""
        i = int(round(at * RATE))
        t = _t(.36)
        j = min(self.n, i + len(t))
        self.duck[i:j] = np.minimum(self.duck[i:j], 1 - .55 * np.exp(-t[:j - i] / .1))

    def render(self):
        rng = np.random.default_rng(77)
        # A hall: an impulse of decaying noise, a little darker as it dies
        ir_t = _t(2.2)
        ir = rng.normal(0, 1, (len(ir_t), 2)) * np.exp(-ir_t / .55)[:, None]
        ir = np.stack([np.convolve(ir[:, c], np.ones(6) / 6, mode="same") for c in range(2)], 1)
        ir[:int(.018 * RATE)] = 0
        size = 1 << int(math.ceil(math.log2(self.n + len(ir))))
        wet = np.zeros((self.n, 2))
        for c in range(2):
            spec = np.fft.rfft(self.wet[:, c], size) * np.fft.rfft(ir[:, c], size)
            wet[:, c] = np.fft.irfft(spec, size)[:self.n]
        wet *= .5 / max(1e-9, np.sqrt(np.mean(wet ** 2)) / max(1e-9, np.sqrt(np.mean(self.wet ** 2))))
        out = self.dry + self.pump * self.duck[:, None] + wet * .22
        out /= np.max(np.abs(out))
        # Glued and loud, not clipped: a soft saturation
        out = np.tanh(out * 1.7) / np.tanh(1.7)
        out *= .8
        fade = int(.01 * RATE)
        out[:fade] *= np.linspace(0, 1, fade)[:, None]
        tail = int(1.5 * RATE)
        out[-tail:] *= np.linspace(1, 0, tail)[:, None] ** 1.5
        return (out * 32767).astype(np.int16)


def _bass_note(root):
    while root > 47:
        root -= 12
    while root < 36:
        root += 12
    return root


def noel_des_arcanes():
    bars = sum(len(s[1][0]) for s in SECTIONS)
    m = Mix(bars * BAR + 3.5)
    rng = np.random.default_rng(1225)
    at_bar = 0
    for name, (chords, melody), key, play in SECTIONS:
        for b, chord in enumerate(chords):
            chord = tuple(n + key for n in chord)
            t0 = (at_bar + b) * BAR
            last = b == len(chords) - 1
            root = _bass_note(chord[0])
            ending = "outro" in play and b >= 2

            # ---- drums
            if "crash" in play and b == 0:
                m.add(crash(rng), t0, .9, -.2)
            if "beat" in play:
                for q in range(4):
                    if q in (0, 2) or (q == 3 and b % 2 == 1):
                        at = t0 + q * BEAT + (EIGHTH if q == 3 else 0)
                        m.add(kick(), at, .9)
                        m.kick_at(at)
                    if q in (1, 3):
                        m.add(snare(rng), t0 + q * BEAT, .55, .1, .25)
            if "four" in play:
                for q in range(4):
                    m.add(kick(), t0 + q * BEAT, 1.0)
                    m.kick_at(t0 + q * BEAT)
                    if q in (1, 3):
                        m.add(snare(rng), t0 + q * BEAT, .62, .1, .25)
                if last:
                    for s in range(4):
                        m.add(snare(rng), t0 + 3 * BEAT + s * BEAT / 4, .25 + .1 * s, -.1, .2)
            if "half" in play:
                m.add(kick(), t0, .8)
                m.kick_at(t0)
                m.add(snare(rng), t0 + 2 * BEAT, .5, .1, .35)
            if "roll" in play and last:
                for s in range(16):
                    m.add(snare(rng), t0 + s * BEAT / 4, .1 + .4 * s / 15, -.1 + .2 * (s % 2), .2)
            if "riser" in play and last:
                for s in range(8):
                    m.add(snare(rng), t0 + 2 * BEAT + s * BEAT / 4, .08 + .35 * s / 7, 0, .3)
            if "outro" in play:
                if b < 2:
                    for q in range(4):
                        m.add(kick(), t0 + q * BEAT, .95)
                        m.kick_at(t0 + q * BEAT)
                        if q in (1, 3):
                            m.add(snare(rng), t0 + q * BEAT, .6, .1, .25)
                elif b == 2:
                    m.add(kick(), t0, 1)
                    m.add(crash(rng), t0, 1.1, -.2)

            # ---- sleigh bells
            if "bells_soft" in play and not ending:
                for q in range(4):
                    m.add(jingle(.55, rng), t0 + q * BEAT, 1, .45, .3)
            if "bells" in play:
                for e in range(8):
                    m.add(jingle(.6 if e % 2 else .38, rng), t0 + e * EIGHTH, 1, .45, .25)
            if "bells_big" in play and not ending:
                for s in range(16):
                    g = .7 if s % 4 == 2 else .42 if s % 2 == 0 else .28
                    m.add(jingle(g, rng), t0 + s * BEAT / 4, 1, .45, .25)

            # ---- bass
            if "bass" in play:
                for q, (off, oct_) in enumerate(((0, 0), (7, 0), (12, 0), (7, 0))):
                    m.add(pluck_bass(_hz(root + off + oct_), BEAT * .85), t0 + q * BEAT, .7)
            if "bass_eighths" in play:
                for e in range(8):
                    m.add(pluck_bass(_hz(root + (12 if e % 2 else 0)), EIGHTH * .8), t0 + e * EIGHTH, .68)
            if "bass_long" in play:
                m.add(pluck_bass(_hz(root), BAR * .5), t0, .75)
                m.add(pluck_bass(_hz(root + 7), BAR * .45), t0 + 2 * BEAT, .55)
            if "outro" in play:
                if b < 2:
                    for e in range(8):
                        m.add(pluck_bass(_hz(root + (12 if e % 2 else 0)), EIGHTH * .8), t0 + e * EIGHTH, .68)
                elif b == 2:
                    m.add(pluck_bass(_hz(root), BAR * 1.9), t0, .8)

            # ---- harmony
            voiced = [n + 12 for n in chord[:3]]
            if "pad" in play:
                m.add(choir([_hz(n) for n in chord], BAR, .5), t0, .55, 0, .6, pumped=True)
            if "choir" in play and not (ending and b == 3):
                m.add(choir([_hz(n) for n in voiced] + [_hz(chord[0])], BAR * (2 if ending else 1), .2), t0, .75, 0, .5, pumped=True)
            if "stabs" in play:
                for q in range(4):
                    m.add(stab([_hz(n) for n in voiced], EIGHTH * 1.1), t0 + q * BEAT + EIGHTH, .3, -.25)
            if "arp" in play or "arp_high" in play:
                up = 12 if "arp" in play else 24
                tones = [chord[0], chord[1], chord[2], chord[0] + 12]
                order = [0, 1, 2, 3, 2, 1, 2, 3]
                for e, k in enumerate(order):
                    m.add(celesta(_hz(tones[k] + up), EIGHTH), t0 + e * EIGHTH, .16, -.4 + .8 * (k / 3), .5, pumped=True)
            if "brass" in play:
                m.add(brass(_hz(chord[0]), BEAT * 1.4), t0, .22, -.2, .3)
                m.add(brass(_hz(chord[1]), BEAT * 1.4), t0, .18, .2, .3)
                m.add(brass(_hz(chord[2]), BEAT * 1.4), t0, .16, 0, .3)

            # ---- the tune
            at = t0
            for note, eighths in melody[b]:
                if note is not None:
                    n = note + key
                    length = eighths * EIGHTH
                    if "lead_soft" in play:
                        m.add(glock(_hz(n + 12), length), at, .3, .1, .6)
                        m.add(celesta(_hz(n), length), at, .25, -.1, .5)
                    if "lead" in play:
                        m.add(celesta(_hz(n), length), at, .5, .1, .45)
                        m.add(glock(_hz(n + 12), length) * .25, at, .5, -.1, .4)
                    if "lead_big" in play or "outro" in play:
                        m.add(glock(_hz(n + 12), length), at, .3, .1, .45)
                        m.add(celesta(_hz(n), length), at, .45, -.1, .4)
                        if "brass" in play or "outro" in play:
                            m.add(brass(_hz(n), length * .95), at, .32, 0, .35)
                at += eighths * EIGHTH
            # The outro's last bar: the bells run up and the chord rings
            if ending and b == 3:
                scale = [0, 2, 4, 5, 7, 9, 11, 12, 14, 16, 17, 19, 21, 23, 24]
                for i, step in enumerate(scale):
                    m.add(glock(_hz(chord[0] + 24 + step), .3), t0 + i * BEAT / 6, .16 + .01 * i, -.6 + i * .08, .6)
                m.add(glock(_hz(chord[0] + 36), 2.5), t0 + len(scale) * BEAT / 6, .35, 0, .7)
                for s in range(6):
                    m.add(jingle(.6 - .08 * s, rng), t0 + len(scale) * BEAT / 6 + s * EIGHTH / 2, 1, .4, .5)
        at_bar += len(chords)
    return m.render()


if __name__ == "__main__":
    pcm = noel_des_arcanes()
    print(len(pcm) / RATE, "seconds")
