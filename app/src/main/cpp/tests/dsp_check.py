"""Scene builder + measurements for the offline DSP harness (see README.md).

    python dsp_check.py make  <voiceFar.wav> <voiceNear.wav> <outDir>
    python dsp_check.py check <outDir>

`make` writes two 48 kHz mono test inputs:
  scene.wav  noise | far talker (-50 dBFS) | gap | wearer's own voice (-30 dBFS) | noise,
             over steady pink noise at -62 dBFS plus 60 Hz hum
  clean.wav  the far talker alone at -30 dBFS, no noise (for the comb-filter check)
`check` reads the harness outputs (<outDir>/scene_*.wav, <outDir>/clean_*.wav) and prints
the numbers. Levels follow the Android CDD capture sensitivity, 90 dB SPL ~ -22 dBFS RMS.
"""
import json
import sys

import numpy as np
from scipy.io import wavfile
from scipy.signal import correlate, welch, csd

FS = 48000


def read(path):
    fs, x = wavfile.read(path)
    assert fs == FS, (path, fs)
    return x.astype(np.float64) / 32768.0


def write(path, x):
    wavfile.write(path, FS, np.round(np.clip(x, -1, 1) * 32767).astype(np.int16))


def db(x):
    return 20 * np.log10(max(float(x), 1e-12))


def rms(x):
    return float(np.sqrt(np.mean(np.square(x)))) if len(x) else 0.0


def active_rms(x):
    """RMS over the frames that carry speech (top 60% of 20 ms frame energies)."""
    n = len(x) // 960
    e = np.sqrt(np.mean(np.square(x[: n * 960].reshape(n, 960)), axis=1))
    return float(np.sqrt(np.mean(np.square(e[e >= np.quantile(e, 0.4)]))))


def trim(x):
    idx = np.where(np.abs(x) > 0.01 * np.max(np.abs(x)))[0]
    return x[idx[0]: idx[-1] + 1]


def pink(n, rng):
    spec = np.fft.rfft(rng.standard_normal(n))
    f = np.fft.rfftfreq(n, 1 / FS)
    spec[1:] /= np.sqrt(f[1:])
    spec[0] = 0
    y = np.fft.irfft(spec, n)
    return y / rms(y)


def make(far_path, near_path, out_dir):
    rng = np.random.default_rng(7)
    far, near = trim(read(far_path)), trim(read(near_path))
    far *= 10 ** (-50 / 20) / active_rms(far)
    near *= 10 ** (-30 / 20) / active_rms(near)
    lead, gap, tail = FS, FS // 2, FS
    n = lead + len(far) + gap + len(near) + tail
    t = np.arange(n) / FS
    scene = pink(n, rng) * 10 ** (-62 / 20) + np.sin(2 * np.pi * 60 * t) * 10 ** (-58 / 20)
    a = lead
    b = a + len(far)
    c = b + gap
    d = c + len(near)
    scene[a:b] += far
    scene[c:d] += near
    write(f"{out_dir}/scene.wav", scene)
    clean = np.concatenate([np.zeros(FS // 2), far * 10 ** (20 / 20), np.zeros(FS // 2)])
    write(f"{out_dir}/clean.wav", clean)
    json.dump({"noise1": [0, a], "far": [a, b], "near": [c, d], "noise2": [d, n]},
              open(f"{out_dir}/scene.json", "w"))
    print(f"scene.wav {n / FS:.1f}s  far={a / FS:.2f}-{b / FS:.2f}s  near={c / FS:.2f}-{d / FS:.2f}s")


def lag_of(ref, sig, max_lag=4000):
    """Delay of `sig` relative to `ref`, in samples, from the cross-correlation peak."""
    n = min(len(ref), len(sig))
    c = correlate(sig[:n], ref[:n], mode="full", method="fft")
    mid = n - 1
    win = c[mid - max_lag: mid + max_lag + 1]
    return int(np.argmax(np.abs(win)) - max_lag)


def ripple_db(ref, sig):
    """Peak-to-trough ripple of |H(f)| = |sig/ref| over 300-3000 Hz at 5.9 Hz resolution.
    A comb filter (signal + delayed copy) shows up as many dB of ripple; a clean path is flat."""
    n = min(len(ref), len(sig))
    f, pxx = welch(ref[:n], FS, nperseg=8192)
    _, pxy = csd(ref[:n], sig[:n], FS, nperseg=8192)
    h = np.abs(pxy) / (pxx + 1e-20)
    band = (f >= 300) & (f <= 3000) & (pxx > np.max(pxx) * 1e-4)
    hd = 20 * np.log10(h[band] + 1e-12)
    # Remove the slow spectral trend (EQ) and keep the fast ripple a comb produces.
    k = 41
    trend = np.convolve(np.pad(hd, k // 2, mode="edge"), np.ones(k) / k, mode="valid")
    r = hd - trend
    return float(np.percentile(r, 97.5) - np.percentile(r, 2.5))


def legacy_chain(x, wet, ns=0.75, dyn=0.6, gain_db=0.0):
    """Port of the v1.3.0 per-sample chain (undelayed dry + wet*0.9*ns, 110 Hz 1-pole HPF,
    level expander, floor-gated WDRC, presence) for a before/after comparison."""
    w = 0.9 * ns
    den = x * (1 - w) + wet * w
    out = np.empty_like(den)
    pi = po = genv = wenv = pres = 0.0
    ggain = 1.0
    thr = 0.004 + ns * 0.020
    floor_g = 1.0 - ns * 0.95
    max_g = 1.0 + dyn * 4.0
    g_lin = 10 ** (gain_db / 20)
    for i, s in enumerate(den):
        hp = 0.9857 * (po + s - pi)
        pi, po = s, hp
        a = abs(hp)
        genv = a * 0.40 + genv * 0.60 if a > genv else a * 0.004 + genv * 0.996
        if genv >= thr:
            target = 1.0
        else:
            r = genv / thr
            target = floor_g + (1 - floor_g) * r * r
        ggain += (0.30 if target > ggain else 0.015) * (target - ggain)
        v = hp * ggain
        a = abs(v)
        wenv = a * 0.2 + wenv * 0.8 if a > wenv else a * 0.02 + wenv * 0.98
        if wenv >= 0.02:
            g = min(max(0.15 / wenv, 1.0), max_g)
            v *= 1 + dyn * (g - 1)
        pres += 0.18 * (v - pres)
        out[i] = (v + 0.6 * (v - pres)) * g_lin
    return out


def check(out_dir):
    seg = json.load(open(f"{out_dir}/scene.json"))
    src = read(f"{out_dir}/scene.wav")
    out, dry, wet = (read(f"{out_dir}/scene_{k}.wav") for k in ("out", "dry", "wet"))
    lat = lag_of(src, dry)

    print("== 1. dry / wet alignment (scene) ==")
    print(f"  input -> dry tap delay      : {lat} samples ({lat / 48:.1f} ms)")
    print(f"  dry tap -> denoised (wet)   : {lag_of(dry, wet)} samples  (0 = aligned)")
    print(f"  raw input -> denoised (wet) : {lag_of(src, wet)} samples  (what v1.3.0 mixed)")

    cs = read(f"{out_dir}/clean.wav")
    cd, cw = read(f"{out_dir}/clean_dry.wav"), read(f"{out_dir}/clean_wet.wav")
    w_old = 0.9 * 0.75
    n = min(len(cs), len(cw))
    old_mix = cs[:n] * (1 - w_old) + cw[:n] * w_old
    dm = 10 ** (-24 * 0.75 / 20)
    new_mix = cd[:n] * dm + cw[:n] * (1 - dm)
    print("== 2. comb filter on clean speech, 300-3000 Hz response ripple ==")
    print(f"  v1.3.0 mix (undelayed dry + wet) : {ripple_db(cs, old_mix):5.1f} dB")
    print(f"  new mix (delay-matched)          : {ripple_db(np.roll(cs, lat)[:n], new_mix):5.1f} dB")

    def levels(name, y, shift):
        f0, f1 = (v + shift for v in seg["far"])
        n0, n1 = (v + shift for v in seg["near"])
        z0, z1 = seg["noise2"][0] + shift + FS // 4, seg["noise2"][1]
        far, near, noise = active_rms(y[f0:f1]), active_rms(y[n0:n1]), rms(y[z0:z1])
        print(f"  {name:<22} far {db(far):6.1f}  own voice {db(near):6.1f}  noise {db(noise):6.1f}"
              f"  | own-far {db(near) - db(far):5.1f} dB  far-noise {db(far) - db(noise):5.1f} dB")
        return far, near, noise

    print("== 3. levels in dBFS (active speech RMS; noise = steady tail) ==")
    levels("input", src, 0)
    n = min(len(src), len(wet))
    levels("v1.3.0 chain, 0 dB", legacy_chain(src[:n], wet[:n]), 0)
    levels("new chain, 0 dB boost", out, lat)
    for tag, label in (("b12", "new chain, +12 dB"), ("b24", "new chain, +24 dB"),
                       ("ov50", "+12 dB, own-voice 0.5"), ("ov100", "+12 dB, own-voice 1.0")):
        try:
            y = read(f"{out_dir}/scene{tag}_out.wav")
        except FileNotFoundError:
            continue
        levels(label, y, lat)
        print(f"  {'':<22} peak {db(np.max(np.abs(y))):6.2f} dBFS")


if __name__ == "__main__":
    if len(sys.argv) >= 5 and sys.argv[1] == "make":
        make(sys.argv[2], sys.argv[3], sys.argv[4])
    elif len(sys.argv) >= 3 and sys.argv[1] == "check":
        check(sys.argv[2])
    else:
        print(__doc__)
        sys.exit(2)
