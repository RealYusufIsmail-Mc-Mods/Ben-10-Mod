"""Grandpa Max's Rustbucket (#124), a motorhome you sit in: 16 px to a block, nose to the north.

+X is its right, so the driver (and every "l" bone) is at -X. Walls, floor and roof are thin boxes with
a real inside, and the windows are holes. The renderer turns the wheels, the steer_ and steering_wheel
bones in code; everything that opens rests shut inside the body.
"""
import numpy as np

from engine import Model, fbm, flat, glow, hexrgb, metal, mix, vnoise

SEATS = ((-9.6, -38.4), (9.6, -38.4), (-9.6, 0.0), (9.6, 0.0))  # (x, z) of each rider
EYE = 36.0
AXLE_Y, RADIUS = 8.0, 8.0
FRONT_AXLE, REAR_AXLE = -41.0, 32.0
WHEEL_X = 18.6

CREAM, RED, BLUE = "dedac9", "b23a2e", "2c4f8e"
RUST, RUST_D, DIRT = "8a4a24", "5a2c16", "6e5c43"
HOT, HOT_CORE = "ff9a2a", "fff2c0"


def brow(seed=1402):
    """The lip over the windscreen, with three amber marker lamps."""
    body, amber = paint(stripes=False), hexrgb("e8992a")

    def m(s):
        rgb, emit = body(s)
        if s.face == "north":
            x = s.P[:, 0]
            lamp = np.minimum(np.abs(np.abs(x) - 12.0), np.abs(x)) < 1.2
            rgb = np.where((lamp & (np.abs(s.L[:, 1] - 0.5) < 0.3))[:, None], amber, rgb)
        return rgb, emit
    return m


def pillar(k):
    body = paint(stripes=False)

    def m(s):
        rgb, emit = body(s)
        seal = (s.L[:, 0] - 0.5) * k < -0.12
        return np.where(seal[:, None], hexrgb("2c2e34"), rgb), emit
    return m


def paint(inward=None, stripes=True, tone=CREAM, seed=1401):
    """Worn white body paint: the two stripes, dirt low down, rust at the arches and seams.

    inward is (axis, sign) of the faces that look into the cabin, which get the wall lining instead.
    """
    base, red, blue = hexrgb(tone), hexrgb(RED), hexrgb(BLUE)
    rust, rust_d, dirt = hexrgb(RUST), hexrgb(RUST_D), hexrgb(DIRT)
    inside = lining()

    def m(s):
        if inward is not None and s.n[inward[0]] * inward[1] > 0.6:
            return inside(s)
        P = s.P
        x, y, z = P[:, 0], P[:, 1], P[:, 2]
        rgb = base * (1 + 0.09 * (fbm(P, 0.12, 3, seed) - 0.5) - 0.05 * (fbm(P, 0.9, 2, seed + 1) - 0.5))[:, None]
        if stripes:
            sy = y - 7.0 * np.clip((z - 43.0) / 9.0, 0, 1)  # the stripes kick up at the tail
            for colour, lo, hi in ((red, 23.0, 26.6), (blue, 19.2, 22.2), (red, 42.2, 43.4)):
                band = (sy >= lo) & (sy < hi)
                fade = 1 + 0.16 * (fbm(P, 0.4, 3, seed + 2) - 0.5)
                rgb = np.where(band[:, None], colour * fade[:, None], rgb)
        if abs(s.n[0]) > 0.5:  # rubber seals round the windows, and the door's outline
            seal = np.zeros(len(P), bool)
            right = s.n[0] > 0
            for z0, z1, y0, y1 in (CAB_WINDOW, MID_WINDOW, TAIL_WINDOW) + ((DOOR_WINDOW,) if right else ()):
                seal |= np.maximum(np.maximum(z0 - z, z - z1), np.maximum(y0 - y, y - y1)) < 1.1
            if right:
                edge = np.maximum(np.maximum(DOOR[0] - z, z - DOOR[1]), np.maximum(9.0 - y, y - 42.4))
                seal |= np.abs(edge) < 0.4
            rgb = np.where(seal[:, None], hexrgb("2c2e34"), rgb)
        # panel joints with a rivet every few px
        along = z if abs(s.n[0]) > 0.5 else x
        seam = np.zeros(len(P), bool)
        if abs(s.n[1]) < 0.5:
            for at in (-29.5, 6.5, 26.0) if abs(s.n[0]) > 0.5 else (-12.0, 12.0):
                seam |= np.abs(along - at) < 0.2
            seam |= np.abs(y - 17.8) < 0.2
        rgb = np.where(seam[:, None], rgb * 0.74, rgb)
        rivet = (np.abs(y - 17.0) < 0.25) & (np.abs((along % 4.0) - 2.0) < 0.25)
        rgb = np.where(rivet[:, None], rgb * 0.6, rgb)
        # streaks running down from the windows and the roof
        streak = np.clip((vnoise(P * np.array([0.9, 0.06, 0.9]), seed + 3) - 0.62) * 3.5, 0, 1)
        rgb = mix(rgb, dirt, streak * 0.3 * (y < 29))
        low = np.clip((18.0 - y) / 10.0, 0, 1)
        rgb = mix(rgb, dirt, low * (0.35 + 0.9 * (fbm(P, 0.3, 3, seed + 4) - 0.3)))
        near = np.zeros(len(P))
        for axle in (FRONT_AXLE, REAR_AXLE):
            near = np.maximum(near, np.clip((15.0 - np.hypot(z - axle, y - AXLE_Y)) / 4.0, 0, 1))
        near = np.maximum(near, np.clip((11.0 - y) / 3.0, 0, 1))
        near = np.maximum(near, 0.7 * np.clip(1 - np.abs(y - 17.8) / 1.5, 0, 1))
        near = np.maximum(near, 0.25 * np.clip((y - 45.0) / 1.5, 0, 1))
        patch = fbm(P, 0.42, 4, seed + 5)
        eaten = np.clip((patch + 0.2 * near - 0.69) * 9.0, 0, 1)
        eaten *= 1.0 - 0.65 * (y > 46.0)
        low_tone = (y < 17.6) & (np.abs(s.n[1]) < 0.5) & stripes
        rgb = np.where(low_tone[:, None], rgb * np.array([0.82, 0.79, 0.74]), rgb)
        rgb = mix(rgb, rust, eaten * 0.9)
        rgb = mix(rgb, rust_d, np.clip((patch + 0.2 * near - 0.78) * 9.0, 0, 1))
        return rgb, np.zeros(len(P))
    return m


def lining(seed=1420):
    """The inside walls: tan board above, wood panelling below."""
    board, wood, dark = hexrgb("bda986"), hexrgb("8a5c36"), hexrgb("4e321f")

    def m(s):
        P = s.P
        y = P[:, 1]
        along = P[:, 2] if abs(s.n[0]) > 0.5 else P[:, 0]
        grain = vnoise(P * np.array([2.2, 0.15, 2.2]), seed)
        low = wood * (0.85 + 0.3 * grain)[:, None]
        low = np.where((np.abs((along % 5.0) - 2.5) > 2.3)[:, None], dark, low)
        high = board * (1 + 0.1 * (fbm(P, 0.3, 3, seed + 1) - 0.5))[:, None]
        rgb = np.where((y < 27.0)[:, None], low, high)
        rgb = np.where((np.abs(y - 27.3) < 0.45)[:, None], dark, rgb)
        return rgb, np.zeros(len(P))
    return m


def recess(centre, outside):
    """The box behind something that opens: dark seen from inside it, `outside` seen from the cabin."""
    dark = flat("17171b", 0.15)
    at = np.array(centre, float)

    def m(s):
        within = np.dot(s.n, at - s.P.mean(0)) > 0
        return (dark if within else outside)(s)
    return m


def planks(seed=1430):
    wood, dark = hexrgb("6d4b31"), hexrgb("3c281a")

    def m(s):
        P = s.P
        rgb = wood * (0.8 + 0.35 * vnoise(P * np.array([1.6, 1.6, 0.12]), seed))[:, None]
        rgb = np.where((np.abs((P[:, 0] % 4.0) - 2.0) > 1.8)[:, None], dark, rgb)
        return rgb, np.zeros(len(P))
    return m


def weave(color, seed=1440, stripe=None):
    c = hexrgb(color)
    s2 = hexrgb(stripe) if stripe else c

    def m(s):
        P = s.P
        k = 0.86 + 0.28 * vnoise(P * 2.3, seed)
        band = np.abs((P[:, 0] % 3.2) - 1.6) < 0.35
        return np.where(band[:, None], s2, c) * k[:, None], np.zeros(len(P))
    return m


def rubber(seed=1450):
    """Tyre: tread blocks round the outside, a worn wall and caked mud."""
    black, mud = hexrgb("26262a"), hexrgb(DIRT)

    def m(s):
        P = s.P
        axle = FRONT_AXLE if P[:, 2].mean() < 0 else REAR_AXLE
        angle = np.degrees(np.arctan2(P[:, 1] - AXLE_Y, P[:, 2] - axle))
        r = np.hypot(P[:, 1] - AXLE_Y, P[:, 2] - axle)
        rgb = black * (0.8 + 0.4 * vnoise(P * 1.7, seed))[:, None]
        if abs(s.n[0]) < 0.5:
            groove = (np.abs((angle % 24.0) - 12.0) < 4.0) | (np.abs(np.abs(P[:, 0]) - WHEEL_X) < 0.35)
            rgb = np.where(groove[:, None], rgb * 0.45, rgb * 1.25)
        else:
            rgb = np.where((np.abs(r - 6.0) < 0.3)[:, None], rgb * 1.6, rgb)
        caked = np.clip((fbm(P, 0.5, 3, seed + 1) - 0.55) * 4.0, 0, 1) * (r > 5.0)
        return mix(rgb, mud, caked * 0.75), np.zeros(len(P))
    return m


def wheel_hub(seed=1455):
    """A pressed steel wheel; the slots round a domed cap show it turning."""
    steel = worn_metal("aab0b8", seed, 0.68)
    hole, cap = hexrgb("2e3036"), hexrgb("d3d7dc")

    def m(s):
        rgb, emit = steel(s)
        if abs(s.n[0]) > 0.5:
            axle = FRONT_AXLE if s.P[:, 2].mean() < 0 else REAR_AXLE
            y, z = s.P[:, 1] - AXLE_Y, s.P[:, 2] - axle
            r = np.hypot(y, z)
            slot = (np.abs(r - 2.8) < 0.6) & (np.abs(((np.degrees(np.arctan2(y, z)) + 90.0) % 72.0) - 36.0) < 19.0)
            rgb = np.where(slot[:, None], hole, rgb)
            rgb = np.where((r < 1.5)[:, None], cap, rgb)
            rgb = np.where((np.abs(r - 1.55) < 0.3)[:, None], hole, rgb)
        return rgb, emit
    return m


def worn_metal(color, seed, rust=0.66):
    steel = metal(color, 0.8, seed)
    r = hexrgb(RUST)

    def m(s):
        rgb, emit = steel(s)
        return mix(rgb, r, np.clip((fbm(s.P, 0.55, 3, seed + 7) - rust) * 7.0, 0, 1)), emit
    return m


def grille():
    """Upright chrome bars on the ram's face; dark iron elsewhere."""
    chrome, dark = worn_metal("aab0b8", 1456, 0.72), flat("2a2b30", 0.15)

    def m(s):
        rgb, emit = dark(s)
        if s.face == "north":
            x = s.P[:, 0]
            bar = (np.abs(((np.abs(x) - 0.6) % 2.6) - 1.3) < 0.55) | (np.abs(x) > 9.8)
            rgb = np.where(bar[:, None], chrome(s)[0], rgb)
        return rgb, emit
    return m


def screen():
    """The threat scanner: rings, a sweep line and two blips."""
    dark, green, bright = hexrgb("0d2b1a"), hexrgb("35e070"), hexrgb("d8ffe4")

    def m(s):
        P = s.P
        if s.face != "south":
            return np.tile(dark, (len(P), 1)), np.zeros(len(P))
        dx, dy = s.L[:, 0] - 0.4, (s.L[:, 1] - 0.5) * 0.66
        r = np.hypot(dx, dy)
        lines = (np.abs(r - 0.28) < 0.025) | (np.abs(r - 0.14) < 0.022) | (np.abs(dx - dy) < 0.02) & (r < 0.28) & (dy > 0)
        lines |= (s.L[:, 0] > 0.76) & (np.abs((s.L[:, 1] * 6) % 1 - 0.5) < 0.18) & (s.L[:, 0] < 0.94)
        blip = (np.hypot(dx + 0.12, dy - 0.08) < 0.05) | (np.hypot(dx - 0.08, dy + 0.14) < 0.035)
        rgb = np.where(lines[:, None], green, dark)
        rgb = np.where(blip[:, None], bright, rgb)
        return rgb, np.where(lines | blip, 1.0, 0.25)
    return m


def chart():
    """A pinned map of Plumber bases."""
    paper, ink, red = hexrgb("d8c99a"), hexrgb("5a6f5a"), hexrgb(RED)

    def m(s):
        P = s.P
        land = fbm(P, 0.28, 3, 1461) > 0.55
        rgb = np.where(land[:, None], ink, paper)
        grid = (np.abs((P[:, 1] % 2.5) - 1.25) > 1.12) | (np.abs((P[:, 2] % 2.5) - 1.25) > 1.12)
        rgb = np.where(grid[:, None], rgb * 0.8, rgb)
        pins = vnoise(P * 0.9, 1462) > 0.8
        return np.where(pins[:, None], red, rgb), np.zeros(len(P))
    return m


def centred(m, bone, c, size, mat, **kw):
    return m.box(bone, tuple(a - s / 2 for a, s in zip(c, size)), size, mat, **kw)


def span(m, bone, x, y, z, mat, **kw):
    """A cube from its (low, high) edges."""
    return m.box(bone, (x[0], y[0], z[0]), (x[1] - x[0], y[1] - y[0], z[1] - z[0]), mat, **kw)


def mirrored(m, bone, x, y, z, mat, **kw):
    for k in (1, -1):
        span(m, bone, sorted((k * x[0], k * x[1])), y, z, mat, **kw)


def pierced(z0, z1, y0, y1, holes):
    """The rectangles (z0, z1, y0, y1) that are left of a wall once the holes are cut out of it."""
    cuts = sorted({z0, z1, *(v for h in holes for v in h[:2] if z0 < v < z1)})
    out, open_ = [], {}
    for a, b in zip(cuts, cuts[1:]):
        solid, at = [], y0
        for _, _, lo, hi in sorted((h for h in holes if h[0] <= a and h[1] >= b), key=lambda h: h[2]):
            if lo > at:
                solid.append((at, min(lo, y1)))
            at = max(at, hi)
        if at < y1:
            solid.append((at, y1))
        for key in [k for k in open_ if k not in solid]:
            out.append((open_.pop(key), a, *key))
        for key in solid:
            open_.setdefault(key, a)
    return out + [(start, z1, *key) for key, start in open_.items()]


# windows as (z0, z1, y0, y1)
CAB_WINDOW = (-47.0, -30.0, 29.0, 41.0)
DOOR_WINDOW = (-24.5, -15.0, 29.0, 41.0)
MID_WINDOW = (-7.0, 6.0, 29.0, 41.0)
TAIL_WINDOW = (30.0, 43.0, 29.0, 41.0)
DOOR = (-28.0, -12.0)
HATCH = (8.0, 24.0, 21.5, 34.5)
SIDE_JET = (43.5, 53.5, 9.0, 18.0)


def shell(m):
    """Side walls, nose, tail, floor and roof."""
    chrome = worn_metal("9da3aa", 1471)
    trim = flat("34363c", 0.1)
    for k in (-1, 1):
        side = paint(inward=(0, -k))
        x = (19.4, 20.6) if k > 0 else (-20.6, -19.4)
        windows = [CAB_WINDOW, MID_WINDOW, TAIL_WINDOW] + ([DOOR_WINDOW] if k > 0 else [])
        holes = windows + [(a - 9.5, a + 9.5, 0.0, 18.0) for a in (FRONT_AXLE, REAR_AXLE)] + [HATCH, SIDE_JET]
        ahead = (-60.0, -50.0, 27.0, 50.0)  # the raked windscreen takes over from the wall here
        for z0, z1, y0, y1 in pierced(-54.0, 57.0, 7.0, 43.5, holes + [ahead]):
            span(m, "body", x, (y0, y1), (z0, z1), side)
        out = sorted((k * 20.5, k * 21.1))
        for z0, z1, y0, _ in windows:  # a chrome sill stands proud under each window
            span(m, "body", out, (y0 - 1.0, y0), (z0 - 0.9, z1 + 0.9), chrome)
        # drip rail and the lower rubbing strip
        span(m, "body", sorted((k * 20.5, k * 21.2)), (43.4, 44.2), (-50.0, 57.0), chrome)
        for z0, z1 in ((-31.5, DOOR[0]), (DOOR[1], 22.5), (41.5, 57.0)) if k > 0 else ((-31.5, 22.5), (41.5, 57.0)):
            span(m, "body", sorted((k * 20.5, k * 21.3)), (15.2, 16.6), (z0, z1), trim)
        # rounded edge of the roof, and the rounded corners of the nose and tail
        m.box("body", (k * 19.0 - 0.6, 43.3, -50.0), (1.2, 4.9, 107.0), paint(inward=(0, -k)), rot=(0, 0, 38 * k))
        m.box("body", (k * 19.2 - 0.55, 7.0, -58.35), (1.1, 20.0, 4.9), paint(), rot=(0, -33 * k, 0))
        m.box("body", (k * 19.35 - 0.55, 7.0, 56.1), (1.1, 36.5, 3.0), paint(), rot=(0, 34 * k, 0))
        arches(m, k)

    # nose: a flat face round the grille, then the raked windscreen under a brow
    front = paint(inward=(2, 1))
    mirrored(m, "body", (10.75, 18.2), (13.0, 26.0), (-58.0, -56.6), front)  # the ram's mouth, a hair tight
    span(m, "body", (-10.75, 10.75), (23.35, 26.0), (-58.0, -56.6), front)
    span(m, "body", (-10.75, 10.75), (9.0, 13.65), (-58.0, -56.6), front)
    mirrored(m, "body", (10.75, 18.2), (9.0, 13.0), (-58.0, -56.6), front)
    span(m, "body", (-19.0, 19.0), (25.8, 27.2), (-57.6, -54.6), paint(stripes=False))
    span(m, "body", (-19.4, 19.4), (26.6, 27.9), (-57.0, -55.4), trim)
    for k in (-1, 1):  # windscreen pillars, and the wipers parked at its foot
        m.box("body", (k * 19.5 - 1.1, 26.6, -54.4), (2.2, 18.4, 1.8), pillar(k), rot=(-19.5, 0, 0))
        m.box("body", (k * 9.0 - 5.0, 27.9, -56.9), (10.0, 0.5, 0.5), trim, ao=False, rot=(0, 0, 6 * k))
    span(m, "body", (-20.6, 20.6), (43.6, 45.2), (-51.2, -49.5), paint(stripes=False))
    span(m, "body", (-20.2, 20.2), (44.8, 47.2), (-56.0, -49.4), paint(stripes=False))
    m.box("body", (-19.4, 45.2, -57.4), (38.8, 2.0, 1.8), brow(), rot=(30, 0, 0))
    span(m, "body", (-19.6, 19.6), (8.0, 13.0), (-60.7, -57.6), chrome)
    mirrored(m, "body", (19.0, 21.0), (8.0, 13.0), (-59.6, -55.6), chrome)
    span(m, "body", (-6.0, 6.0), (9.2, 11.8), (-60.8, -60.5), flat("e9e6da", 0.05), ao=False)  # plate
    mirrored(m, "body", (19.8, 24.2), (33.0, 33.8), (-49.2, -48.4), trim)
    mirrored(m, "body", (23.6, 26.4), (29.0, 37.0), (-49.8, -48.2), trim)
    mirrored(m, "body", (24.0, 26.0), (29.5, 36.5), (-48.2, -47.9), metal("9fc4d8", 0.3, 1472))

    for x in (-18.5, 12.5):  # headlamps: a round lamp in a chrome ring
        cx = x + 3.0
        centred(m, "body", (cx, 18.0, -58.4), (6.6, 4.0, 1.2), chrome)
        centred(m, "body", (cx, 18.0, -58.43), (4.0, 6.6, 1.2), chrome)
        lamp = glow("ffe9a0", "fffdf0")
        centred(m, "body", (cx, 18.0, -59.15), (4.4, 2.8, 0.5), lamp, ao=False)
        centred(m, "body", (cx, 18.0, -59.19), (2.8, 4.4, 0.5), lamp, ao=False)
        centred(m, "body", (cx, 13.9, -58.3), (3.6, 1.2, 0.8), flat("e8992a", 0.1), ao=False)

    # tail: wall with a window and the hatch for the rear thruster
    back = paint(inward=(2, -1))
    for x0, x1, y0, y1 in pierced(-18.6, 18.6, 7.0, 45.0, [(-5.5, 5.5, 9.0, 17.0), (-4.0, 12.0, 31.0, 40.5)]):
        span(m, "body", (x0, x1), (y0, y1), (57.0, 58.4), back)
    span(m, "body", (-17.8, 17.8), (44.8, 46.9), (56.0, 57.8), back)
    span(m, "body", (-4.9, 12.9), (30.0, 31.0), (58.3, 59.0), chrome)
    span(m, "body", (-21.0, 21.0), (5.6, 9.1), (57.6, 60.8), chrome)
    for x in (-18.0, 12.0):
        span(m, "body", (x + 0.6, x + 5.4), (10.6, 14.6), (58.8, 59.6), glow("e0201a", "ff7a60"), ao=False)
        span(m, "body", (x + 0.6, x + 5.4), (15.0, 16.4), (58.8, 59.5), flat("e8992a", 0.1), ao=False)
    for x in (-17.0, -10.4):  # ladder
        span(m, "body", (x, x + 1.0), (11.0, 49.0), (59.2, 60.2), chrome)
    for y in (15, 22, 29, 36, 43):
        span(m, "body", (-16.0, -10.4), (y, y + 0.8), (58.2, 60.0), chrome)
    spare(m, 11.5, 24.0)

    # floor, leaving the wheel wells open, and the roof
    boards, under = planks(), flat("2b2a2a", 0.15)
    span(m, "body", (-14.8, 14.8), (7.6, 9.0), (-56.6, 57.0), boards)
    for z0, z1 in ((-54.0, FRONT_AXLE - 10.1), (FRONT_AXLE + 10.1, REAR_AXLE - 10.1), (REAR_AXLE + 10.1, 57.0)):
        mirrored(m, "body", (14.8, 19.4), (7.6, 9.0), (z0, z1), boards)
    span(m, "body", (-18.0, 18.0), (46.0, 47.0), (-50.0, 57.0), paint(inward=(1, -1), stripes=False, tone="d2cec0"))

    # chassis, axles and exhaust
    mirrored(m, "body", (8.0, 10.0), (5.2, 7.6), (-52.0, 53.0), under)
    for z in (FRONT_AXLE, REAR_AXLE):
        span(m, "body", (-15.8, 15.8), (7.0, 8.8), (z - 1.0, z + 1.0), under, ao=False)
        centred(m, "body", (0, 6.6, z), (5.0, 4.0, 5.0), under)
    span(m, "body", (-13.0, -11.0), (4.6, 6.6), (36.0, 60.0), worn_metal("6a5a4c", 1473, 0.5))


def arches(m, k):
    """The wheel wells inside and the dark flares over them."""
    flare, carpet = worn_metal("565a62", 1474, 0.6), flat("4a3526", 0.2)
    out = sorted((k * 19.6, k * 22.2))
    for a in (FRONT_AXLE, REAR_AXLE):
        well = recess((k * 18.0, 12.0, a), carpet)
        span(m, "body", out, (17.9, 19.6), (a - 6.0, a + 6.0), flare)
        for e in (-1, 1):
            centred(m, "body", (k * 20.85, 16.6, a + e * 8.2), (2.5, 1.6, 6.8), flare, rot=(-42 * e, 0, 0))
            span(m, "body", sorted((k * 14.8, k * 19.4)), (7.5, 18.0), sorted((a + e * 9.5, a + e * 10.1)), well)
        span(m, "body", sorted((k * 14.8, k * 15.4)), (7.5, 18.0), (a - 9.5, a + 9.5), well)
        span(m, "body", sorted((k * 14.8, k * 19.6)), (18.1, 18.6), (a - 10.1, a + 10.1), well)


def spare(m, x, y):
    tyre = flat("232327", 0.2, 1.5)
    centred(m, "body", (x, y, 59.4), (11.0, 5.0, 2.4), tyre)
    centred(m, "body", (x, y, 59.45), (5.0, 11.0, 2.4), tyre)
    centred(m, "body", (x, y, 59.5), (8.6, 8.6, 2.4), tyre)
    centred(m, "body", (x, y, 60.5), (4.6, 4.6, 0.5), worn_metal("8d9299", 1475, 0.55), ao=False)
    centred(m, "body", (x, y, 60.6), (1.6, 1.6, 0.4), flat("3a3c42", 0.1), ao=False)


def fittings(m):
    """Door, side patches and the trim on the outside."""
    trim, chrome = flat("34363c", 0.1), worn_metal("9da3aa", 1481)
    span(m, "body", (20.6, 21.6), (27.4, 28.6), (-16.4, -13.4), chrome)
    span(m, "body", (19.6, 22.2), (4.8, 5.8), (DOOR[0] + 1.0, DOOR[1] - 1.0), chrome)
    # plates riveted over old damage
    primer = worn_metal("8f9a96", 1482, 0.62)
    span(m, "body", (-20.9, -20.55), (27.6, 34.0), (-25.0, -17.0), primer)
    span(m, "body", (-20.85, -20.55), (8.6, 14.6), (-12.0, -4.0), worn_metal("a39a86", 1483, 0.52))
    span(m, "body", (20.55, 20.9), (36.0, 41.0), (16.0, 27.0), primer)
    span(m, "body", (-20.95, -20.55), (30.0, 36.0), (45.0, 54.5), trim)  # fridge vent


def roof(m):
    chrome, white = worn_metal("9da3aa", 1491), paint(stripes=False, tone="cfcbbd", seed=1492)
    dark = flat("3a3c42", 0.12)
    span(m, "body", (-17.0, 17.0), (46.8, 49.4), (-52.0, -36.0), white)  # the raised roof over the cab
    m.box("body", (-16.95, 46.7, -55.4), (33.9, 2.0, 4.4), white, rot=(27, 0, 0))
    span(m, "body", (-8.0, 8.0), (49.0, 49.6), (-46.0, -38.0), dark)
    for z, x in ((-9.0, -7.0), (40.0, 2.0)):  # roof vents
        span(m, "body", (x, x + 7.0), (47.0, 48.2), (z, z + 7.0), chrome)
        span(m, "body", (x + 0.8, x + 6.2), (48.0, 49.4), (z + 0.8, z + 6.2), white)
    mirrored(m, "body", (14.0, 15.0), (47.0, 48.6), (-16.0, 34.0), chrome)  # luggage rails
    for z in (-15.0, 0.6, 28.0):
        span(m, "body", (-14.0, 14.0), (46.9, 47.5), (z, z + 1.0), dark)


def dashboard(m):
    dash = weave("4a3a30", 1501)
    wood, dark, chrome = worn_metal("8a5c36", 1502, 0.9), flat("26252a", 0.1), worn_metal("9da3aa", 1503, 0.8)
    span(m, "body", (-19.4, 19.4), (19.0, 26.2), (-55.4, -49.6), wood)
    span(m, "body", (-19.4, 19.4), (26.2, 27.8), (-55.6, -49.0), dash)
    span(m, "body", (-14.0, -5.2), (27.6, 29.2), (-52.0, -49.4), dash)  # hood over the dials
    for x in (-12.8, -8.9):  # dials
        centred(m, "body", (x + 1.0, 25.0, -49.4), (3.0, 2.0, 0.5), flat("e8e2cc", 0.1), ao=False)
    span(m, "body", (-3.6, 6.4), (22.6, 29.8), (-51.4, -49.2), dark)  # the scanner
    span(m, "body", (-2.8, 5.6), (23.4, 29.0), (-49.3, -48.9), screen(), ao=False)
    for x, c in ((8.4, RED), (10.4, "e8b02a"), (12.4, "3a9a58")):
        span(m, "body", (x, x + 1.2), (23.4, 24.6), (-49.7, -49.1), flat(c, 0.05), ao=False)
    span(m, "body", (10.0, 17.0), (20.0, 22.4), (-49.8, -49.2), dash)  # glovebox
    span(m, "body", (-10.2, -9.0), (23.6, 24.8), (-49.6, -48.0), dark)  # steering column

    m.bone("steering_wheel", (-9.6, 25.6, -47.6), "body")
    rim = flat("1f1c1a", 0.1)
    for dx, dy, w, h, rz in ((0, 3.9, 3.7, 1.1, 0), (0, -3.9, 3.7, 1.1, 0), (3.9, 0, 1.1, 3.7, 0),
                             (-3.9, 0, 1.1, 3.7, 0), (2.75, 2.75, 3.3, 1.0, -45), (-2.75, 2.75, 3.3, 1.0, 45),
                             (2.75, -2.75, 3.3, 1.0, 45), (-2.75, -2.75, 3.3, 1.0, -45)):
        centred(m, "steering_wheel", (-9.6 + dx, 25.6 + dy, -47.6), (w, h, 1.0), rim, ao=False,
                rot=(0, 0, rz) if rz else None)
    centred(m, "steering_wheel", (-9.6, 25.6, -47.6), (7.2, 0.8, 0.6), chrome, ao=False)
    centred(m, "steering_wheel", (-9.6, 24.0, -47.6), (0.8, 3.0, 0.7), chrome, ao=False)
    centred(m, "steering_wheel", (-9.6, 25.6, -46.5), (2.2, 2.2, 1.0), dark, ao=False)


def seat(m, x, z, cloth):
    base = flat("4a3322", 0.1)
    span(m, "body", (x - 3.4, x + 3.4), (9.0, 16.0), (z - 3.0, z + 3.6), base)
    span(m, "body", (x - 4.4, x + 4.4), (16.0, 19.0), (z - 4.4, z + 6.4), cloth)
    span(m, "body", (x - 4.4, x + 4.4), (19.0, 29.0), (z + 4.6, z + 6.6), cloth)


def cabin(m):
    cloth, curtain = weave("a4562f", 1511, "d98a2b"), weave("5f7d6a", 1512, "3f5a4a")
    wood, top = worn_metal("7a5030", 1513, 0.9), flat("cdbf9c", 0.08)
    dark, chrome = flat("2a2624", 0.1), worn_metal("9da3aa", 1514, 0.75)
    for x, z in SEATS:
        seat(m, x, z, cloth)
    # the box between the front seats, where the gun hides
    span(m, "body", (-3.4, 3.4), (9.0, 17.0), (-44.0, -34.0), wood)
    span(m, "body", (-3.0, 3.0), (17.0, 17.8), (-43.0, -35.0), dark)
    span(m, "body", (-0.5, 0.5), (17.8, 22.0), (-41.0, -40.0), chrome)  # gear stick
    centred(m, "body", (0.0, 22.6, -40.5), (1.8, 1.8, 1.8), dark)
    # kitchen along the left wall
    span(m, "body", (-19.4, -13.0), (9.0, 21.0), (25.0, 42.0), wood)
    span(m, "body", (-19.4, -12.4), (21.0, 22.0), (24.4, 42.4), top)
    span(m, "body", (-17.6, -14.0), (22.0, 22.3), (27.0, 32.0), chrome, ao=False)
    centred(m, "body", (-16.0, 23.8, 37.5), (3.6, 3.6, 3.6), chrome)  # kettle
    span(m, "body", (-19.4, -15.0), (41.8, 46.0), (22.0, 34.0), wood)  # overhead cupboards
    span(m, "body", (15.0, 19.4), (41.8, 46.0), (10.0, 34.0), wood)
    span(m, "body", (13.0, 19.4), (9.0, 30.0), (27.0, 37.0), wood)  # wardrobe and washroom door
    # curtain half drawn across the bedroom, on a rail
    span(m, "body", (-18.0, 18.0), (44.6, 45.4), (43.0, 43.6), chrome)
    for side in (-1, 1):
        for i, dz in enumerate((0.0, 1.0, 0.1)):
            x0 = side * 17.8 - side * i * 3.1
            span(m, "body", sorted((x0, x0 - side * 3.1)), (13.0, 44.8), (42.8 + dz, 43.4 + dz), curtain)
    # bed
    span(m, "body", (-19.4, 19.4), (9.0, 15.0), (46.0, 56.8), wood)
    span(m, "body", (-19.0, 19.0), (15.0, 17.6), (46.6, 56.8), weave("3d5c8a", 1515, "c9c2a8"))
    span(m, "body", (-17.0, -8.0), (17.6, 20.0), (50.0, 56.0), top)
    span(m, "body", (-19.4, -19.1), (29.0, 40.0), (-27.0, -12.0), chart(), ao=False)
    for z in (-24.0, 16.0):  # ceiling lamps
        span(m, "body", (-4.0, 4.0), (45.4, 46.0), (z, z + 5.0), flat("f2e6bf", 0.05), ao=False)
    liners(m)


def liners(m):
    """Cabinets behind everything that opens, so no hole shows the cabin."""
    locker = worn_metal("7a5030", 1516, 0.9)
    for k in (-1, 1):
        case = recess((k * 17.0, 28.0, 16.0), locker)
        span(m, "body", sorted((k * 14.6, k * 15.2)), (21.0, 35.0), (8.0, 24.0), case)
        for y in ((21.0, 21.5), (34.5, 35.0)):
            span(m, "body", sorted((k * 15.2, k * 19.4)), y, (8.0, 24.0), case)
        for z in ((7.4, 8.0), (24.0, 24.6)):
            span(m, "body", sorted((k * 14.6, k * 19.4)), (21.0, 35.0), z, case)
        span(m, "body", sorted((k * 13.4, k * 14.0)), (9.0, 17.6), (43.0, 54.0), recess((k * 17.0, 13.0, 48.0), locker))
    span(m, "body", (-5.5, 5.5), (9.0, 17.0), (46.6, 47.2), flat("17171b", 0.15))


def wheels(m):
    tyre = rubber()
    hub = wheel_hub()
    for name, k, z in (("fl", -1, FRONT_AXLE), ("fr", 1, FRONT_AXLE), ("rl", -1, REAR_AXLE), ("rr", 1, REAR_AXLE)):
        at = (k * WHEEL_X, AXLE_Y, z)
        parent = "root"
        if z == FRONT_AXLE:
            parent = m.bone(f"steer_{name}", at, "root")
        bone = m.bone(f"wheel_{name}", at, parent)
        for i, (hy, hz) in enumerate(((8.0, 3.0), (6.7, 5.4), (5.4, 6.7), (3.0, 8.0))):
            centred(m, bone, at, (5.8 - 0.12 * i, 2 * hy, 2 * hz), tyre)
        for i, (hy, hz) in enumerate(((4.6, 3.0), (3.0, 4.6))):
            centred(m, bone, (k * 21.45, AXLE_Y, z), (0.9 - 0.1 * i, 2 * hy, 2 * hz), hub, ao=False)


def weapons(m):
    """Side hatches and their emitters, the ram, and the three thrusters."""
    gun, gun_l, trim = metal("464b55", 0.9, 1531), metal("8b929d", 0.9, 1532), flat("34363c", 0.1)
    ray, chrome = glow("39e6ff", "e8fdff"), worn_metal("aab0b8", 1533, 0.72)
    for name, k in (("left", -1), ("right", 1)):
        side = paint(inward=(0, -k))
        panel = m.bone(f"panel_{name}", (k * 20.7, 34.5, 16.0), "body")
        span(m, panel, sorted((k * 19.6, k * 20.75)), (21.5, 34.5), (8.0, 24.0), side)
        for z in (10.0, 20.0):
            span(m, panel, sorted((k * 20.6, k * 21.2)), (33.2, 34.6), (z, z + 2.0), trim, ao=False)
        span(m, panel, sorted((k * 20.6, k * 21.1)), (28.0, 29.0), (14.0, 18.0), trim, ao=False)
        e = m.bone(f"emitter_{name}", (k * 19.3, 28.0, 16.0), "body")
        x = lambda a, b: sorted((k * a, k * b))
        centred(m, e, (k * 16.2, 28.0, 16.0), (2.0, 8.0, 9.0), gun)
        centred(m, e, (k * 17.6, 28.0, 16.0), (2.4, 5.0, 5.0), gun_l)
        centred(m, e, (k * 18.45, 28.0, 16.0), (1.0, 6.2, 6.2), gun)
        span(m, e, x(18.8, 19.3), (26.2, 29.8), (14.2, 17.8), ray, ao=False)

        jet = m.bone(f"thruster_{name}", (k * 17.6, 13.0, 48.5), "body")
        span(m, jet, x(19.5, 20.7), (9.0, 18.0), (43.5, 53.5), side)
        span(m, jet, x(14.4, 19.5), (10.0, 16.0), (44.0, 51.6), gun)
        for z in (45.6, 48.4):
            span(m, jet, x(14.2, 19.5), (9.6, 16.4), (z, z + 1.0), gun_l)
        nozzle(m, jet, k * 17.0, 13.0, 51.6, 4.6)

    ram = m.bone("ram", (0, 18.5, -58.6), "body")
    span(m, ram, (-10.8, 10.8), (13.6, 23.4), (-58.4, -51.0), grille())
    for y in (13.6, 22.4):
        span(m, ram, (-10.8, 10.8), (y, y + 1.0), (-59.0, -58.3), chrome)
    span(m, ram, (-1.6, 1.6), (15.4, 21.6), (-59.5, -58.3), chrome)
    centred(m, ram, (0.0, 18.5, -59.7), (1.6, 2.6, 0.5), flat(RED, 0.05), ao=False)
    hot = glow(HOT, HOT_CORE)
    span(m, ram, (-10.85, 10.85), (22.9, 23.48), (-56.2, -54.0), hot, ao=False)
    span(m, ram, (-10.85, 10.85), (13.52, 14.1), (-56.2, -54.0), hot, ao=False)
    mirrored(m, ram, (10.25, 10.85), (14.1, 22.9), (-56.2, -54.0), hot, ao=False)

    rear = m.bone("thruster_rear", (0, 13.0, 52.0), "body")
    span(m, rear, (-4.8, 4.8), (9.6, 16.4), (48.0, 57.0), gun)
    for z in (50.0, 54.0):
        span(m, rear, (-5.2, 5.2), (9.3, 16.7), (z, z + 1.0), gun_l)
    nozzle(m, rear, 0.0, 13.0, 57.0, 5.8)
    lid = m.bone("thruster_rear_lid", (0, 17.0, 58.7), "body")
    span(m, lid, (-5.5, 5.5), (9.0, 17.0), (58.3, 59.0), paint())
    span(m, lid, (-2.0, 2.0), (10.0, 11.0), (58.9, 59.4), trim, ao=False)


def nozzle(m, bone, x, y, z, size):
    """A jet mouth facing back: a lip above and below a glowing throat."""
    shroud = metal("5a5048", 1.2, 1541)
    h, t = size / 2, 0.8
    span(m, bone, (x - h, x + h), (y + h - t, y + h), (z, z + 1.3), shroud)
    span(m, bone, (x - h, x + h), (y - h, y - h + t), (z, z + 1.3), shroud)
    span(m, bone, (x - h + t, x + h - t), (y - h + t, y + h - t), (z, z + 0.6), glow("ff7a1a", "fff0c0"), ao=False)


def upgrades(m):
    """Missile pod, dishes and antennas."""
    chrome, white = worn_metal("aab0b8", 1551, 0.75), flat("d8d6cc", 0.1)
    dark, olive = flat("303238", 0.12), worn_metal("5d6a52", 1552, 0.66)
    red = flat("c0392b", 0.08)
    pod = m.bone("missile_pod", (0, 47.0, 14.0), "body")
    span(m, pod, (-10.0, 10.0), (47.45, 48.0), (3.0, 25.0), dark)
    for x in (-8.8, -4.0, 1.6, 6.4):
        span(m, pod, (x, x + 2.4), (48.0, 49.6), (6.0, 24.0), olive)
        span(m, pod, (x + 0.5, x + 1.9), (48.2, 49.4), (3.0, 6.0), red, ao=False)
    for z in (9.0, 20.0):
        span(m, pod, (-10.2, 10.2), (48.6, 49.5), (z, z + 1.4), dark)
    for c in m.bones[pod].cubes:
        c.ao = False

    hollow = flat("8f939a", 0.12)
    for name, x, z, r, tall, tilt in (("dish_a", 7.0, -22.0, 6.2, 3.0, 42), ("dish_b", -8.0, 35.0, 4.8, 2.8, -40)):
        bone = m.bone(name, (x, 47.0, z), "body")
        centred(m, bone, (x, 47.6, z), (3.0, 1.2, 3.0), dark)
        centred(m, bone, (x, 47.0 + tall / 2 + 0.6, z), (1.2, tall, 1.2), chrome)
        hub = (x, 47.0 + tall + 0.9, z)
        tip = dict(rot=(tilt, 0, 0), pivot=hub)
        for i, (hx, hz) in enumerate(((0.82, 0.52), (0.52, 0.82))):
            centred(m, bone, hub, (2 * r * hx, 0.7 - 0.1 * i, 2 * r * hz), hollow, **tip)
        for dx, dz, w, d in ((0, r * 0.84, r, 1.0), (0, -r * 0.84, r, 1.0), (r * 0.84, 0, 1.0, r),
                             (-r * 0.84, 0, 1.0, r)):  # the raised rim that makes it a bowl
            centred(m, bone, (x + dx, hub[1] + 0.55, z + dz), (w, 1.1, d), white, **tip)
        centred(m, bone, (x, hub[1] + r * 0.35, z), (0.5, r * 0.7, 0.5), dark, **tip)
        centred(m, bone, (x, hub[1] + r * 0.7, z), (1.3, 1.0, 1.3), red, **tip)

    for name, x, z, top in (("antenna_a", -15.0, -30.0, 55.6), ("antenna_b", 14.0, 49.0, 54.0)):
        bone = m.bone(name, (x, 47.0, z), "body")
        centred(m, bone, (x, 47.6, z), (2.2, 1.2, 2.2), dark)
        centred(m, bone, (x, (48.0 + top - 1.0) / 2, z), (0.6, top - 49.0, 0.6), chrome, ao=False)
        centred(m, bone, (x, top - 0.6, z), (1.2, 1.2, 1.2), red, ao=False)
        centred(m, bone, (x, 51.0, z), (2.4, 0.4, 0.4), chrome, ao=False)


def rustbucket():
    m = Model("rustbucket", 512, 512, ao_strength=0.55)
    m.density = 3
    m.cull_hidden = True
    m.palette = True
    m.bone("body", (0, 9.0, 0), "root")
    shell(m)
    fittings(m)
    roof(m)
    dashboard(m)
    cabin(m)
    weapons(m)
    wheels(m)
    upgrades(m)
    return m
