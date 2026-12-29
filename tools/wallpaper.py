"""Draws Nubia's home screen picture: a red dune at dusk, made entirely by the maths below, with no source photo.

    pip install numba numpy pillow
    python tools/wallpaper.py out.webp [scale]
"""
import sys
import numpy as np
from numba import njit, prange
from PIL import Image

W, H = 1080, 2340


@njit(cache=False)
def rnd(ix, iy, s):
    h = (ix * 374761393 + iy * 668265263 + s * 1274126177) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFFFF) / 16777215.0


@njit
def noise(x, y, s):
    ix, iy = int(np.floor(x)), int(np.floor(y))
    fx, fy = x - ix, y - iy
    u, v = fx * fx * fx * (fx * (fx * 6 - 15) + 10), fy * fy * fy * (fy * (fy * 6 - 15) + 10)
    a = rnd(ix, iy, s) + (rnd(ix + 1, iy, s) - rnd(ix, iy, s)) * u
    b = rnd(ix, iy + 1, s) + (rnd(ix + 1, iy + 1, s) - rnd(ix, iy + 1, s)) * u
    return a + (b - a) * v


@njit
def fbm(x, y, s, n):
    t, a, k = 0.0, 0.5, 0.0
    for i in range(n):
        t += a * noise(x, y, s + i)
        k += a
        a *= 0.5
        x, y = x * 2.03 + 5.1, y * 2.03 + 1.7
    return t / k


@njit
def clamp(v, a, b):
    return a if v < a else b if v > b else v


@njit
def smooth(a, b, v):
    t = clamp((v - a) / (b - a), 0.0, 1.0)
    return t * t * (3 - 2 * t)


@njit
def crest(z):
    """Where the winding crest of the main dune lies, across, at distance z."""
    return 5.0 * np.sin(z * 0.085 + 0.5) - 1.5 + 0.10 * z + 1.2 * (noise(z * 0.12, 0.5, 40) - 0.5)


@njit
def land(x, z):
    """Height of the sand without ripples."""
    d = x - crest(z)
    peak = 7.6 * np.exp(-((z - 44.0) / 24.0) ** 2) + 1.0
    if d > 0:
        h = peak / (1 + (d / 13.0) ** 2)  # Long windward slope.
    else:
        t = -d / (peak * 1.75)  # Steep slip face.
        h = peak * (1 - t) if t < 0.8 else peak * 0.2 * np.exp(-(t - 0.8) * 3.5)
    far = 3.4 * np.exp(-((z - 120.0) / 26.0) ** 2) * (0.4 + noise(x * 0.028 + 3, z * 0.02, 60))
    return h + far + 1.1 * (fbm(x * 0.05, z * 0.05, 70, 3) - 0.5)


@njit
def ripple(x, z):
    """Wind ripples: wandering lines, steeper on one side, that fork here and there."""
    w = 2.6 * (fbm(x * 0.10, z * 0.10, 80, 2) - 0.5) + 0.20 * (noise(x * 0.55, z * 0.55, 90) - 0.5)
    p = (x * 0.50 + z * 0.66 + w) * 2.5
    f = p - np.floor(p)
    s = f / 0.68 if f < 0.68 else (1 - f) / 0.32
    s = s * s * (3 - 2 * s)
    d = x - crest(z)
    keep = min(1.0, max(0.0, (d - 0.15) / 1.6)) if d > 0 else smooth(1.55, 2.3, -d / (7.6 * np.exp(-((z - 44.0) / 24.0) ** 2) + 1.0)) * 0.8
    return s * (0.7 + 0.5 * noise(x * 0.4, z * 0.4, 95)) * keep


@njit
def sky(u, v, c):
    """u, v run 0..1 across and down. Night on the left, the last light low on the right."""
    t = clamp(v / 0.52, 0.0, 1.0) * 0.80 + u * 0.32 - 0.20
    stops = ((0.0, 0.004, 0.006, 0.030), (0.35, 0.010, 0.030, 0.140), (0.62, 0.030, 0.110, 0.400), (0.84, 0.120, 0.270, 0.680), (1.0, 0.330, 0.480, 0.830))
    t = clamp(t, 0.0, 1.0)
    for i in range(4):
        a, b = stops[i], stops[i + 1]
        if t <= b[0]:
            k = (t - a[0]) / (b[0] - a[0])
            for j in range(3):
                c[j] = a[j + 1] + (b[j + 1] - a[j + 1]) * k
            break


@njit
def moon(px, py, c):
    """A lit disc with seas and craters. Returns how much of the pixel it covers."""
    r = 62.0
    x, y = (px - 0.76 * W) / r, (py - 0.215 * H) / r
    d = np.sqrt(x * x + y * y)
    if d > 1.02:
        return 0.0
    z = np.sqrt(max(0.0, 1 - d * d))
    seas = smooth(0.36, 0.68, fbm(x * 2.1 + 9, y * 2.1 + 4, 200, 5))
    tone = 0.80 - 0.34 * seas + 0.16 * (fbm(x * 7, y * 7, 210, 4) - 0.5)
    for i in range(46):
        cx, cy = rnd(i, 1, 220) * 2 - 1, rnd(i, 2, 220) * 2 - 1
        cr = 0.02 + 0.10 * rnd(i, 3, 220) ** 3
        q = np.sqrt((x - cx) ** 2 + (y - cy) ** 2) / cr
        if q < 1.4:
            tone += 0.13 * np.exp(-((q - 1) / 0.18) ** 2) - (0.09 * (1 - q) if q < 1 else 0.0)
    light = clamp(0.62 * x + 0.25 * y + 0.85 * z, 0.0, 1.0)  # Slightly less than full.
    tone *= 0.10 + 0.95 * light ** 0.7
    c[0], c[1], c[2] = tone * 0.93, tone * 0.95, tone
    return 1 - smooth(0.985, 1.015, d)


PYRAMIDS = ((0.085, 0.0235, 0.0290), (0.150, 0.0400, 0.0480), (0.232, 0.0300, 0.0350), (0.292, 0.0165, 0.0190))


@njit
def pyramid(u, v, base, c):
    """Steep Nubian pyramids standing on the horizon, small and hazy."""
    for cx, hw, ht in PYRAMIDS:
        t = (v - (base - ht)) / ht
        if 0 <= t:
            half = hw * min(t, 1.0)
            if abs(u - cx) <= half:
                lit = u > cx - hw * 0.25 * min(t, 1.0)
                rows = 0.94 + 0.06 * noise(v * 900, 1.0, 300)
                if lit:
                    c[0], c[1], c[2] = 0.34 * rows, 0.070 * rows, 0.040 * rows
                else:
                    c[0], c[1], c[2] = 0.060, 0.026, 0.055
                return True
    return False


@njit(parallel=True)
def render(w, h, ss):
    out = np.zeros((h, w, 3), np.float32)
    lx, ly, lz = 0.86, 0.34, -0.38  # Low sun, from the right and a little behind.
    n = np.sqrt(lx * lx + ly * ly + lz * lz)
    lx, ly, lz = lx / n, ly / n, lz / n
    eye = land(4.0, -6.0) + 5.2
    for j in prange(h):
        c = np.zeros(3)
        m = np.zeros(3)
        for i in range(w):
            acc0 = acc1 = acc2 = 0.0
            for q in range(ss * ss):
                u = (i + (q % ss + 0.5) / ss) / w
                v = (j + (q // ss + 0.5) / ss) / h
                sky(u, v, c)
                # Few, faint stars where the sky is darkest.
                gx, gy = int(u * 150), int(v * 325)
                if rnd(gx, gy, 400) > 0.993:
                    sx, sy = u * 150 - gx - 0.5, v * 325 - gy - 0.5
                    b = np.exp(-(sx * sx + sy * sy) * 90) * smooth(0.42, 0.08, v) * (1 - 0.6 * u) * rnd(gx, gy, 401)
                    for k in range(3):
                        c[k] += 0.8 * b
                a = moon(u * W, v * H, m)
                for k in range(3):
                    c[k] = c[k] * (1 - a) + m[k] * a
                pyramid(u, v, 0.512, c)
                # Walk along the view ray until it meets the sand.
                dx = (u - 0.5) * 0.92
                dy = (0.497 - v) * 0.92 * H / W
                dz = 1.0
                ox, oz = 4.0, -6.0
                t, last, hit = 1.0, 1.0, False
                while t < 170:
                    gap = eye + dy * t - land(ox + dx * t, oz + dz * t)
                    if gap < 0:
                        hit = True
                        break
                    last = t
                    t += max(0.02 + 0.004 * t, gap * 0.22)
                if hit:
                    lo, hi = last, t
                    for _ in range(14):
                        t = (lo + hi) / 2
                        if eye + dy * t < land(ox + dx * t, oz + dz * t):
                            hi = t
                        else:
                            lo = t
                    x, z = ox + dx * t, oz + dz * t
                    e = 0.012 + 0.0009 * t
                    amp = 0.085 * np.exp(-t / 60.0)
                    def_h = land(x, z)
                    r0 = ripple(x, z)
                    hx = (land(x + 0.05, z) - def_h) / 0.05 + amp * (ripple(x + e, z) - r0) / e
                    hz = (land(x, z + 0.05) - def_h) / 0.05 + amp * (ripple(x, z + e) - r0) / e
                    k = 1 / np.sqrt(hx * hx + hz * hz + 1)
                    diff = clamp((-hx * lx + ly - hz * lz) * k, 0.0, 1.0)
                    # Soft shadow from the dunes themselves.
                    shade, s = 1.0, 0.25
                    while s < 26:
                        g = def_h + 0.02 + ly * s - land(x + lx * s, z + lz * s)
                        shade = min(shade, clamp(0.5 + 7 * g / s, 0.0, 1.0))
                        if shade <= 0:
                            break
                        s *= 1.22
                    grain = 1 + 0.16 * (rnd(int(x * 160), int(z * 160), 500) - 0.5) * np.exp(-t / 22) + 0.22 * (fbm(x * 0.5, z * 0.5, 510, 3) - 0.5)
                    sun = diff * shade * 1.5 * grain
                    fill = (0.35 + 0.65 * k) * (0.55 + 0.45 * r0) * grain
                    r = 0.80 * sun + 0.050 * fill
                    gg = 0.118 * sun + 0.013 * fill
                    b = 0.018 * sun + 0.021 * fill
                    haze = 1 - np.exp(-max(0.0, t - 45) / 330)
                    fade = 1 - 0.55 * smooth(0.72, 1.0, v)
                    c[0] = (r * (1 - haze) + 0.20 * haze) * fade
                    c[1] = (gg * (1 - haze) + 0.16 * haze) * fade
                    c[2] = (b * (1 - haze) + 0.33 * haze) * fade
                acc0 += c[0]
                acc1 += c[1]
                acc2 += c[2]
            out[j, i, 0], out[j, i, 1], out[j, i, 2] = acc0 / ss ** 2, acc1 / ss ** 2, acc2 / ss ** 2
    return out


if __name__ == "__main__":
    scale = float(sys.argv[2]) if len(sys.argv) > 2 else 1.0
    img = render(int(W * scale), int(H * scale), 2)
    img = np.clip(img, 0, None)
    img = img / (1 + 0.18 * img)  # Gentle shoulder on the brightest sand.
    img = np.where(img <= 0.0031308, img * 12.92, 1.055 * np.power(np.maximum(img, 1e-6), 1 / 2.4) - 0.055)
    # A trace of noise stops the smooth sky from showing bands.
    img = img * 255 + np.random.default_rng(1).normal(0, 0.8, img.shape[:2])[..., None]
    Image.fromarray(np.clip(img + 0.5, 0, 255).astype(np.uint8)).save(sys.argv[1], quality=88)
