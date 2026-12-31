"""Boss and mob models: Vilgax, his drone, Zs'Skayr and the Null Void prisoner.

Same authoring API as aliens.py. A player is 32 px tall; hitboxes are in the asset contract
(Vilgax 54 px, Zs'Skayr 48 px, prisoner 32 px, drone 12 px). The model faces north (-Z).
"""
import json
from pathlib import Path

import numpy as np

from aliens import eye, omnitrix_symbol, on, soft, stripe
from engine import Model, crystal, fbm, flat, glow, hexrgb, metal, mix, skin, vnoise
from rustbucket import rustbucket

RED = "ff2a1a"
RED_HOT = "ffc0b0"


def hband(color, y0, y1, emissive=0.0):
    """Horizontal band across a face, from y0 to y1 units down from the top edge."""
    c = hexrgb(color)

    def painter(x, y, w, h):
        return soft(np.maximum(y0 - y, y - y1), 0.12), c, emissive
    return painter


def ring_eye(color, hot, pupil="0a0a0c"):
    """One big eye: glowing iris with a dark slit pupil."""
    c, h, p = hexrgb(color), hexrgb(hot), hexrgb(pupil)

    def painter(x, y, w, hh):
        dx, dy = (x - w / 2) / (w / 2), (y - hh / 2) / (hh / 2)
        d = np.hypot(dx, dy)
        disc = soft(d - 0.92, 0.12)
        col = c * (1 - np.clip(0.9 - d, 0, 1)[:, None]) + h * np.clip(0.9 - d, 0, 1)[:, None]
        slit = soft(np.maximum(np.abs(dx) - 0.16, np.abs(dy) - 0.7), 0.12)
        col = col * (1 - slit[:, None]) + p * slit[:, None]
        return disc, col, disc * (1 - slit)
    return painter


# ------------------------------------------------------------------ Vilgax (54 px)
# Beard tentacles: x of each root and its length in px. Every tentacle is a chain of three bones
# (vilgax_tentacle_bones) so the animation can ripple a wave down it.
VILGAX_TENTACLES = ((-6.0, 7.5), (-4.1, 10.5), (-2.0, 13.0), (0.0, 14.5), (2.0, 13.0), (4.1, 10.5),
                    (6.0, 7.5))
TENTACLE_TOP = 43.0


def vilgax_tentacle_bones():
    """Bone names, outermost chain first: [(root, mid, tip), ...] for each beard tentacle."""
    return [(f"tent{i}_a", f"tent{i}_b", f"tent{i}_c") for i in range(len(VILGAX_TENTACLES))]


def vilgax():
    m = Model("vilgax", 256, 256)
    green = skin("5f9f3b", "386a22", "8fcb55", 0.3, 7)
    green_d = skin("4a8230", "2b5319", "68a244", 0.35, 8)
    black = metal("19181e", 0.8, 43)
    cloth = flat("27262d", 0.06)
    red = flat("b01a1a", 0.05)
    red_glow = glow("ff3a22", "ffb09a")
    steel = metal("5a5b66", 0.9, 44)
    for b, piv, par in (("pelvis", (0, 21, 0), "root"), ("body", (0, 24, 0), "pelvis"),
                        ("head", (0, 40, 0), "body"),
                        ("right_arm", (12.4, 37.5, 0), "body"), ("left_arm", (-12.4, 37.5, 0), "body"),
                        ("right_forearm", (12.6, 27.6, 0), "right_arm"),
                        ("left_forearm", (-12.6, 27.6, 0), "left_arm"),
                        ("right_leg", (5.0, 21, 0), "pelvis"), ("left_leg", (-5.0, 21, 0), "pelvis"),
                        ("right_shin", (5.0, 11.5, 0), "right_leg"),
                        ("left_shin", (-5.0, 11.5, 0), "left_leg"),
                        ("right_foot", (5.0, 4.4, 0), "right_shin"), ("left_foot", (-5.0, 4.4, 0), "left_shin")):
        m.bone(b, piv, par)
    # legs: thigh in dark trousers with a red knee plate, black greave, heavy boot
    m.sym("right_leg", "left_leg", (0.4, 11.5, -4.4), (9.2, 9.6, 8.8), cloth)
    m.sym("right_leg", "left_leg", (0.8, 9.6, -5.3), (8.4, 3.6, 1.0), red)  # knee plate
    m.sym("right_shin", "left_shin", (0.6, 4.2, -4.6), (8.8, 7.4, 9.2), black)  # greave
    m.sym("right_shin", "left_shin", (1.8, 4.6, -5.0), (6.4, 0.9, 0.4), red, ao=False)
    m.sym("right_foot", "left_foot", (0.0, 0, -7.0), (9.8, 4.4, 13.0), black)  # boot
    m.sym("right_foot", "left_foot", (0.8, 3.4, -7.1), (8.2, 0.9, 0.2), red, ao=False)
    # pelvis: belt, buckle and side hip plates
    m.box("pelvis", (-10.2, 20.2, -5.2), (20.4, 4.4, 10.4), black)
    buckle = m.box("pelvis", (-2.8, 20.6, -5.9), (5.6, 3.6, 0.8), red)
    m.decal(on(buckle, "north", stripe("19181e", 2.2, 3.4)))
    for sgn in (1, -1):
        x = 9.6 if sgn > 0 else -10.8
        m.box("pelvis", (x, 14.6, -3.4), (1.2, 7.0, 6.8), black)
        m.box("pelvis", (x + (0.2 if sgn > 0 else 0.0), 14.6, -3.5), (1.0, 0.9, 7.0), red)
    # torso: green skin, black chest plate with a red cross, back plate, raised back collar
    m.box("body", (-9.6, 24.4, -4.8), (19.2, 15.4, 9.6), green)
    plate = m.box("body", (-7.0, 25.4, -5.8), (14.0, 11.0, 1.0), black)
    m.decal(on(plate, "north", stripe("b01a1a", 6.2, 7.8)))  # red centre stripe
    m.decal(on(plate, "north", hband("b01a1a", 0.0, 1.0)))
    m.decal(on(plate, "north", hband("b01a1a", 9.9, 11.0)))
    m.box("body", (-7.0, 24.6, -5.9), (14.0, 1.0, 1.0), red)
    m.box("body", (-1.4, 29.0, -6.15), (2.8, 2.8, 0.4), red_glow, ao=False)  # chest core
    m.box("body", (-7.4, 25, 4.6), (14.8, 12.6, 1.0), black)  # back plate
    m.box("body", (-1.0, 25, 5.1), (2.0, 12, 0.6), red)
    for x in (-9.2, 6.8):  # abs showing at the flanks
        m.box("body", (x, 26.0, -5.0), (2.4, 9.0, 0.4), green_d)
    m.box("body", (-6.4, 38.4, -3.8), (12.8, 1.8, 7.6), black)  # collar
    for x in (-5.6, 2.6):  # tall back collar plates behind the head
        m.box("body", (x, 38.6, 3.0), (3.0, 7.4, 1.4), black)
        m.box("body", (x + 0.2, 44.6, 3.0), (2.6, 0.8, 1.4), red)
    # shoulders: layered pauldron, spikes and trim; upper arm. Forearm: bracer and claw fist
    for b, fb, sgn in (("right_arm", "right_forearm", 1), ("left_arm", "left_forearm", -1)):
        px = 9.4 if sgn > 0 else -17.0
        pad = m.box(b, (px, 36.2, -5.6), (7.6, 3.8, 11.2), black)
        m.decal(on(pad, "up", stripe("b01a1a", 0.0, 1.0)))
        m.box(b, (px + 0.9, 40.0, -4.4), (5.8, 1.2, 8.8), steel)  # raised plate
        m.box(b, (px + 0.9, 40.0, -4.4), (5.8, 0.5, 8.8), red, ao=False)
        for z in (-2.8, 1.2):  # two spikes per shoulder
            m.box(b, (px + 2.4, 41.2, z), (2.8, 2.6, 1.6), black)
            m.box(b, (px + 3.0, 43.8, z + 0.3), (1.6, 2.2, 1.0), black)
        ax = 10.2 if sgn > 0 else -15.6
        m.box(b, (ax, 27.6, -2.9), (5.4, 9.6, 5.8), green)  # upper arm
        m.box(fb, (ax - 0.4, 20.0, -3.4), (6.2, 8.2, 6.8), black)  # bracer
        m.box(fb, (ax - 0.5, 25.8, -3.5), (6.4, 1.1, 7.0), red)
        m.box(fb, (ax - 0.5, 20.0, -3.5), (6.4, 0.9, 7.0), red)
        m.box(fb, (ax, 15.4, -3.1), (5.4, 4.8, 6.2), green)  # fist
        for i in range(3):
            m.box(fb, (ax + 0.4 + i * 1.7, 13.8, -3.7), (1.2, 2.0, 1.2), black)  # claws
    # neck and head: broad bald squid skull, heavy brow, red slit eyes
    m.box("head", (-3.6, 39.6, -3.0), (7.2, 1.6, 6.0), green_d)
    m.box("head", (-5.4, 40.4, -4.8), (10.8, 9.0, 9.6), green)
    m.box("head", (-5.0, 49.4, -4.4), (10.0, 1.8, 8.8), green)  # dome
    m.box("head", (-3.8, 51.2, -3.4), (7.6, 1.6, 6.8), green)
    m.box("head", (-1.6, 52.8, -2.2), (3.2, 1.0, 4.4), green_d)  # crest
    m.box("head", (-5.6, 46.2, -5.5), (11.2, 1.8, 1.0), green_d)  # brow ridge
    m.sym("head", "head", (0.8, 43.2, -5.1), (3.6, 3.4, 0.4), flat("1f4214", 0.03))  # sockets
    m.sym("head", "head", (1.1, 43.8, -5.35), (3.0, 1.9, 0.3), glow(RED, RED_HOT), ao=False)  # eyes
    m.box("head", (-4.4, 40.6, -5.2), (8.8, 2.8, 0.5), green_d)  # lip pad around the mouth
    m.box("head", (-3.6, 41.4, -5.5), (7.2, 1.6, 0.3), flat("1a1410", 0.02))  # mouth hole
    # squid beard: seven chained tentacles hanging from the mouth, longest in the middle
    for i, (x, ln) in enumerate(VILGAX_TENTACLES):
        seg = ln / 3.0
        a, b, c = vilgax_tentacle_bones()[i]
        m.bone(a, (x, TENTACLE_TOP, -5.6), "head")
        m.bone(b, (x, TENTACLE_TOP - seg, -5.6), a)
        m.bone(c, (x, TENTACLE_TOP - 2 * seg, -5.6), b)
        w = 2.2 if abs(x) < 5 else 1.8
        m.box(a, (x - w / 2, TENTACLE_TOP - seg, -6.6), (w, seg + 0.1, w), green_d)
        m.box(b, (x - w * 0.4, TENTACLE_TOP - 2 * seg, -6.5), (w * 0.8, seg + 0.1, w * 0.8), green)
        m.box(c, (x - w * 0.3, TENTACLE_TOP - 3 * seg - 0.8, -6.4), (w * 0.6, seg + 0.9, w * 0.6), green_d)
    return m


# ------------------------------------------------------------------ Vilgax drone (12 px)
def vilgax_drone():
    m = Model("vilgax_drone", 128, 128, ao_strength=0.5)
    shell = metal("43464f", 1.0, 61)
    dark = metal("202228", 1.0, 62)
    for b, piv, par in (("body", (0, 6, 0), "root"),
                        ("right_fin", (5.0, 6, 0), "body"), ("left_fin", (-5.0, 6, 0), "body"),
                        ("antenna", (0, 11.8, 0), "body")):
        m.bone(b, piv, par)
    m.box("body", (-5.0, 2.2, -3.4), (10.0, 7.6, 6.8), shell)
    m.box("body", (-3.4, 2.2, -5.0), (6.8, 7.6, 10.0), shell)
    m.box("body", (-3.6, 0.8, -3.6), (7.2, 10.4, 7.2), shell)
    ring = m.box("body", (-5.2, 5.0, -3.5), (10.4, 1.6, 7.0), dark)  # equator band
    m.box("body", (-3.5, 5.0, -5.2), (7.0, 1.6, 10.4), dark)
    m.box("body", (-3.6, 0.0, -3.6), (7.2, 0.9, 7.2), dark)  # underside
    m.box("body", (-3.0, 11.2, -3.0), (6.0, 0.7, 6.0), dark)  # cap
    m.box("antenna", (-0.3, 11.8, -0.3), (0.6, 1.6, 0.6), dark)  # antenna
    m.box("antenna", (-0.45, 13.2, -0.45), (0.9, 0.5, 0.9), glow(RED, RED_HOT), ao=False)
    m.box("body", (-2.5, 6.5, -5.35), (5.0, 4.2, 0.4), flat("0d0d10", 0.02))  # eye socket
    lens = m.box("body", (-2.1, 6.7, -5.65), (4.2, 3.6, 0.4), flat("0d0d10", 0.02), ao=False)  # the eye
    m.decal(on(lens, "north", eye(RED, "fff0e8")))
    for b, x in (("right_fin", 4.9), ("left_fin", -6.3)):
        m.box(b, (x, 4.0, -2.8), (1.4, 5.0, 5.6), dark)
        m.box(b, (x + (0.3 if x > 0 else -0.3), 2.6, -1.4), (1.1, 2.0, 2.8), shell)
    return m


# ------------------------------------------------------------------ Zs'Skayr (48 px, floating)
def zs_skayr():
    m = Model("zs_skayr", 256, 256)
    pale = skin("dcdfe6", "8b909e", "ffffff", 0.35, 111)
    black = flat("16141b", 0.05)
    cloak = skin("2d2a36", "17151d", "46414f", 0.4, 77)
    steel = metal("8f939c", 1.0, 71)
    for b, piv, par in (("body", (0, 22, 0), "root"), ("head", (0, 36, 0), "body"),
                        ("tail", (0, 22, 0), "body"),
                        ("right_arm", (6.0, 34, 0), "body"), ("left_arm", (-6.0, 34, 0), "body"),
                        ("chains", (0, 30, -3.0), "body"),
                        ("tail_b", (0, 14.2, 0), "tail"), ("tail_c", (0, 8.2, 0), "tail_b"),
                        ("tail_d", (0, 3.8, 0), "tail_c"),
                        ("right_links", (7.25, 18.0, 0), "right_arm"), ("left_links", (-7.15, 18.0, 0), "left_arm"),
                        ("cloak_front", (0, 21.5, -3.0), "body"), ("cloak_back", (0, 21.5, 2.8), "body"),
                        ("shawl", (0, 32.4, 0), "body")):
        m.bone(b, piv, par)
    # tapering ghost tail instead of legs
    m.box("tail", (-4.4, 14, -2.6), (8.8, 8.2, 5.2), pale)
    m.box("tail_b", (-3.4, 8, -2.2), (6.8, 6.4, 4.4), pale)
    m.box("tail_c", (-2.4, 3.5, -1.6), (4.8, 5.0, 3.2), pale)
    m.box("tail_d", (-1.2, 0, -0.9), (2.4, 4.0, 1.8), pale)
    # tattered cloak strips hanging at different lengths
    for x, bot, w in ((-4.8, 8.0, 1.4), (-0.7, 5.0, 1.4), (3.4, 9.0, 1.4)):
        m.box("cloak_front", (x, bot, -3.3), (w, 21.5 - bot, 0.7), cloak)
    for x, bot in ((-4.6, 4.0), (-2.0, 1.0), (0.6, 5.0), (3.0, 2.5)):
        m.box("cloak_back", (x, bot, 2.4), (2.4, 21.5 - bot, 0.7), cloak)
    # torso, wrapped in dark bands
    torso = m.box("body", (-5.0, 22, -2.8), (10, 13.5, 5.6), pale)
    for f in ("north", "south"):
        m.decal(on(torso, f, lambda x, y, w, h: (
            soft(np.abs((y * 1.0) % 3.0 - 1.5) - 0.3 + 0.35 * np.abs(x - w / 2) / w, 0.12),
            hexrgb("16141b"), 0)))
    m.box("body", (-5.2, 21.2, -3.1), (10.4, 1.0, 6.2), steel)  # chain belt
    for x in (-4.0, -1.2, 1.6):
        m.box("body", (x, 20.0, -3.3), (1.2, 1.5, 0.6), steel)
    # shawl over the shoulders with ragged lower edge
    m.box("body", (-7.8, 32.4, -3.8), (15.6, 3.4, 7.6), cloak)
    for x, d in ((-7.4, 3.4), (-4.6, 5.2), (-1.8, 2.4), (1.0, 4.6), (3.8, 3.0), (6.0, 5.4)):
        m.box("shawl", (x, 32.4 - d, -3.9), (2.0, d, 0.5), cloak)
        m.box("shawl", (x, 32.4 - d * 0.8, 3.4), (2.0, d * 0.8, 0.5), cloak)
    # head: wrapped hood behind, pale skull, black marks, one huge eye
    m.box("head", (-5.0, 35.6, 0.8), (10.0, 9.4, 3.8), cloak)  # hood back
    m.box("head", (-5.2, 36.0, -3.0), (1.0, 8.0, 5.6), cloak)  # hood sides
    m.box("head", (4.2, 36.0, -3.0), (1.0, 8.0, 5.6), cloak)
    m.box("head", (-4.2, 36, -4.2), (8.4, 9, 8.0), pale)
    m.box("head", (-3.0, 45.0, -3.0), (6.0, 2.0, 6.0), pale)
    m.box("head", (-1.3, 46.8, -1.3), (2.6, 1.6, 2.6), pale)
    socket = m.box("head", (-3.4, 37.6, -4.5), (6.8, 5.6, 0.4), flat("0a0b0e", 0.02))
    m.decal(on(socket, "north", ring_eye("5dff6a", "e8ffe8")))
    for x, y, h in ((-4.0, 41.8, 2.8), (3.0, 42.4, 2.2), (-1.2, 43.6, 1.8), (1.6, 36.4, 1.2), (-3.4, 36.4, 1.2)):
        m.box("head", (x, y, -4.35), (1.2, h, 0.3), black)  # black marks
    m.box("head", (-1.2, 35.9, -4.35), (2.4, 0.7, 0.3), black)  # mouth line
    # arms with cuffs, claws and hanging chains
    for b, sgn in (("right_arm", 1), ("left_arm", -1)):
        x = 5.6 if sgn > 0 else -8.8
        m.box(b, (x, 20.0, -1.6), (3.2, 14.0, 3.2), pale)
        m.box(b, (x - 0.3, 20.0, -1.9), (3.8, 1.8, 3.8), black)  # wrist wrap
        m.box(b, (x - 0.3, 29.5, -1.9), (3.8, 1.2, 3.8), cloak)
        for i in range(3):
            m.box(b, (x + 0.2 + i * 1.0, 17.6, -1.0), (0.6, 2.6, 0.6), black)  # claws
        cx = x + 1.2
        for i in range(5):
            m.box(b.replace("_arm", "_links"), (cx, 18.0 - i * 2.4 - 2.2, -0.5 + (0.6 if i % 2 else 0)), (0.9, 1.8, 0.9), steel)
    # chains looped across the chest from shoulder to belt
    for i in range(7):
        m.box("chains", (-4.2 + i * 1.3, 29.0 - i * 1.4 + (0.7 if i % 2 else 0), -3.3), (1.0, 1.0, 0.8), steel)
        m.box("chains", (4.2 - i * 1.3 - 1.0, 29.0 - i * 1.4 + (0.7 if i % 2 else 0), -3.7), (1.0, 1.0, 0.8), steel)
    return m


# ------------------------------------------------------------------ Null Void prisoner (32 px, hunched)
def null_void_prisoner():
    m = Model("null_void_prisoner", 128, 128)
    purple = skin("7d52ab", "4c2c78", "a982d8", 0.4, 91)
    purple_d = skin("63408e", "3a2058", "83599f", 0.4, 92)
    orange = metal("e0701a", 0.9, 93)
    rags = flat("3b2f45", 0.1)
    dark = flat("1d1a22", 0.04)
    for b, piv, par in (("pelvis", (0, 13, 0), "root"), ("body", (0, 13, 0), "pelvis"), ("head", (0, 24, -2), "body"),
                        ("right_arm", (4.4, 23, -2.0), "body"), ("left_arm", (-4.4, 23, -2.0), "body"),
                        ("right_leg", (2.0, 13, 0), "pelvis"), ("left_leg", (-2.0, 13, 0), "pelvis"),
                        ("right_shin", (2.0, 7.0, 0), "right_leg"), ("left_shin", (-2.0, 7.0, 0), "left_leg"),
                        ("right_foot", (2.0, 2.0, 0), "right_shin"), ("left_foot", (-2.0, 2.0, 0), "left_shin"),
                        ("right_forearm", (5.3, 15.0, -2.1), "right_arm"),
                        ("left_forearm", (-5.3, 15.0, -2.1), "left_arm")):
        m.bone(b, piv, par)
    # bent legs, ragged shorts, ankle cuffs
    m.sym("right_leg", "left_leg", (0.1, 6.6, -2.0), (3.8, 7.4, 4.0), rags)
    m.sym("right_shin", "left_shin", (0.3, 1.8, -2.0), (3.4, 5.4, 3.4), purple_d)
    m.sym("right_foot", "left_foot", (0.0, 0.0, -3.4), (4.0, 2.0, 5.6), purple)  # feet
    m.sym("right_shin", "left_shin", (0.1, 2.4, -2.2), (3.8, 1.5, 3.8), orange)  # ankle cuff
    # hunched torso: two stacked blocks, the upper one pushed forward
    m.box("body", (-3.6, 12.6, -2.0), (7.2, 6.4, 4.2), purple_d)
    m.box("body", (-4.0, 17.6, -3.6), (8.0, 6.4, 5.4), purple)
    m.box("body", (-3.4, 18.4, 1.0), (6.8, 4.0, 1.2), purple_d)  # hump
    m.box("body", (-3.9, 13.4, -2.3), (7.8, 2.6, 4.8), rags)  # tattered waist
    m.box("body", (-1.5, 17.0, -4.0), (0.5, 4.0, 0.4), dark)  # scars
    # head thrust forward, ridged skull, glowing yellow eyes
    m.box("head", (-3.4, 24.0, -6.2), (6.8, 6.4, 6.6), purple)
    m.box("head", (-3.0, 30.2, -5.6), (6.0, 1.2, 5.6), purple)
    m.box("head", (-0.9, 31.2, -4.6), (1.8, 1.2, 3.6), purple_d)  # crest
    m.box("head", (-3.6, 28.2, -6.6), (7.2, 1.0, 1.0), purple_d)  # brow
    m.sym("head", "head", (0.8, 26.8, -6.4), (1.7, 1.3, 0.3), glow("ffc018", "fff2b0"), ao=False)
    m.box("head", (-2.2, 24.7, -6.4), (4.4, 1.2, 0.3), dark)  # mouth
    collar = m.box("head", (-3.9, 22.6, -5.0), (7.8, 1.8, 5.8), orange)  # prison collar
    m.box("head", (-0.6, 21.4, -5.2), (1.2, 1.4, 1.2), dark)  # broken chain stub
    # long arms hanging forward with cuffs
    for b, sgn in (("right_arm", 1), ("left_arm", -1)):
        x = 3.8 if sgn > 0 else -6.8
        f = b.replace("_arm", "_forearm")  # the forearm swings from the elbow, so the hands lag the arm
        m.box(b, (x, 15.0, -3.6), (3.0, 8.4, 3.0), purple)
        m.box(f, (x + 0.1, 8.6, -3.7), (2.8, 6.6, 2.8), purple_d)
        m.box(f, (x - 0.3, 9.4, -4.0), (3.6, 1.8, 3.6), orange)  # wrist cuff
        m.box(f, (x + 0.6, 7.4, -3.2), (1.0, 1.6, 1.0), dark)  # broken chain stub
        m.box(f, (x - 0.1, 6.0, -4.0), (3.2, 2.2, 3.4), purple)  # hand
        for i in range(3):
            m.box(f, (x + 0.1 + i * 1.0, 4.4, -3.6), (0.6, 1.8, 0.6), dark)
    return m


# ------------------------------------------------------------------ shared helpers for the 2.1 creatures
def octa(m, bone, y, dy, h, c, mat, **kw):
    """One octagonal slab: two overlapping boxes, half-width h, corners cut by c."""
    m.box(bone, (-h, y, -(h - c)), (2 * h, dy, 2 * (h - c)), mat, **kw)
    return m.box(bone, (-(h - c), y, -h), (2 * (h - c), dy, 2 * h), mat, **kw)


def veined(color, vein, scale=0.5, seed=71):
    """Translucent membrane: pale base crossed by darker veins (use with alpha < 1)."""
    from engine import fbm
    c, v = hexrgb(color), hexrgb(vein)

    def mat(s):
        n = fbm(s.P, scale, 3, seed)
        ridge = np.clip(1 - np.abs(2 * n - 1) * 5.0, 0, 1)
        rgb = c[None, :] * (1 - ridge[:, None] * 0.6) + v[None, :] * ridge[:, None] * 0.6
        return rgb, np.zeros(len(s.P))
    return mat


def hazard(c1, c2, period=4.0, emissive=0.0):
    """Diagonal hazard stripes for a face."""
    a, b = hexrgb(c1), hexrgb(c2)

    def painter(x, y, w, h):
        k = (((x + y) % period) < period / 2).astype(float)[:, None]
        return np.ones(len(x)), a * k + b * (1 - k), emissive
    return painter


# ------------------------------------------------------------------ Null Guardian (2.2 x 2.0 blocks, floating)
def null_guardian():
    m = Model("null_guardian", 256, 256)
    navy = skin("1b2050", "0a0c24", "3a4496", 0.4, 201)
    navy_d = skin("131740", "07081b", "283073", 0.4, 202)
    rib = skin("2c3470", "151a42", "4f5bb4", 0.4, 203)
    magenta = glow("ff2bd6", "ffc4f4")
    # (x, z, bottom y): outer ring hangs shorter, the inner four reach the floor
    spots = ((-13, 0, 4), (13, 0, 4), (0, -13, 2), (0, 13, 2), (-9.5, -9.5, 5), (9.5, -9.5, 5),
             (-9.5, 9.5, 5), (9.5, 9.5, 5), (-4.5, -4.5, 0), (4.5, -4.5, 0), (-4.5, 4.5, 0), (4.5, 4.5, 0))
    m.bone("body", (0, 20, 0))
    for i, (x, z, bot) in enumerate(spots):
        n = 20.0 - bot
        m.bone(f"tentacle_{i}", (x, 20, z), "body")
        m.bone(f"tentacle_{i}_b", (x, 20 - n * 0.37, z), f"tentacle_{i}")
        m.bone(f"tentacle_{i}_c", (x, 20 - n * 0.69, z), f"tentacle_{i}_b")
    # ribbed, domed bell: stacked octagonal slabs narrowing upward, a glowing magenta rim underneath
    octa(m, "body", 20.0, 1.2, 17.0, 5.0, magenta, ao=False)
    layers = ((21.2, 2.8, 16.4, 5.0), (24.0, 2.4, 15.4, 5.0), (26.4, 2.2, 13.6, 5.0),
              (28.6, 1.8, 11.0, 4.5), (30.4, 1.2, 7.8, 3.5), (31.6, 0.8, 4.4, 2.0))
    for y, dy, h, c in layers:
        octa(m, "body", y, dy, h, c, navy if h > 5 else navy_d)
    m.box("body", (-13, 19.4, -13), (26, 0.7, 26), magenta, ao=False)  # glowing underside
    for t in (-8.0, 8.0):  # ribs on all four sides, one set per slab
        for y, dy, h, c in layers[:4]:
            if abs(t) > h - c:
                continue
            for z in (-h - 0.5, h - 0.1):
                m.box("body", (t - 0.6, y, z), (1.2, dy, 0.6), rib)
            for x in (-h - 0.5, h - 0.1):
                m.box("body", (x, y, t - 0.6), (0.6, dy, 1.2), rib)
    # the single red eye
    socket = m.box("body", (-4.4, 21.7, -17.1), (8.8, 2.9, 0.8), flat("06070f", 0.02))
    m.decal(on(socket, "north", ring_eye("ff1a1a", "ffc0b0")))
    # long dangling tentacles: tapering segments with a glowing vein and tip
    for i, (x, z, bot) in enumerate(spots):
        b = f"tentacle_{i}"
        n = 20.0 - bot
        w = 3.2 if bot < 3 else 2.8
        up = m.box(b, (x - w / 2, 20.0 - n * 0.38, z - w / 2), (w, n * 0.38, w), navy_d)
        for f in ("north", "south", "east", "west"):
            m.decal(on(up, f, stripe("ff2bd6", w / 2 - 0.5, w / 2 + 0.5, 0.9)))
        m.box(b + "_b", (x - w * 0.36, 20.0 - n * 0.7, z - w * 0.36), (w * 0.72, n * 0.32, w * 0.72), navy_d)
        m.box(b + "_c", (x - w * 0.24, bot + 1.3, z - w * 0.24), (w * 0.48, n * 0.3 - 1.3, w * 0.48), navy_d)
        m.box(b + "_c", (x - 0.8, bot, z - 0.8), (1.6, 1.4, 1.6), magenta, ao=False)
    return m


# ------------------------------------------------------------------ Lepidopterran scout (1.0 x 1.2 blocks)
def lepidopterran():
    m = Model("lepidopterran", 128, 128)
    green = skin("6fae2c", "3d6a17", "a8d85a", 0.5, 211)
    yellow = skin("dccf34", "9a8c1c", "f4ea7c", 0.55, 212)
    dark = flat("1d2112", 0.05)
    wing = veined("e2f6da", "4f8a38")
    amber, amber_hot = "ffb81a", "fff2a8"
    for b, piv, par in (("body", (0, 8, 0), "root"), ("head", (0, 12.4, -2.2), "body"),
                        ("tail", (0, 7.6, 2.4), "body"),
                        ("right_wing", (1.6, 11.0, 2.5), "body"), ("left_wing", (-1.6, 11.0, 2.5), "body"),
                        ("right_arm", (3.0, 11.4, -1.6), "body"), ("left_arm", (-3.0, 11.4, -1.6), "body"),
                        ("right_leg", (1.4, 5.0, 0.0), "body"), ("left_leg", (-1.4, 5.0, 0.0), "body"),
                        ("tail_b", (0, 7.3, 5.9), "tail"), ("tail_c", (0, 7.4, 9.1), "tail_b"),
                        ("stalks", (-0.5, 16.4, -4.5), "head")):
        m.bone(b, piv, par)
    # thorax with a yellow belly band
    m.box("body", (-3.0, 5.2, -2.4), (6.0, 7.2, 4.8), green)
    m.box("body", (-2.4, 5.2, -2.9), (4.8, 6.0, 0.7), yellow)
    m.box("body", (-3.3, 9.6, -2.1), (6.6, 1.2, 4.2), yellow)
    # segmented abdomen curling back into a stinger
    m.box("tail", (-2.4, 4.8, 2.0), (4.8, 4.8, 4.0), yellow)
    m.box("tail_b", (-2.0, 5.2, 5.8), (4.0, 4.0, 3.4), green)
    m.box("tail_c", (-1.4, 6.0, 9.0), (2.8, 2.8, 2.8), yellow)
    m.box("tail_c", (-0.6, 6.8, 11.6), (1.2, 1.2, 3.0), dark)
    m.box("tail_c", (-0.5, 7.0, 14.4), (1.0, 1.0, 1.6), glow("ff4a1a", "ffd0a0"), ao=False)
    # head: broad skull, mandibles, four eyestalks with glowing orbs
    m.box("head", (-2.6, 12.0, -6.0), (5.2, 4.6, 4.8), green)
    m.box("head", (-1.9, 11.5, -6.9), (3.8, 1.0, 1.0), dark)
    for x, h, z in ((1.0, 2.2, -5.0), (-2.0, 2.2, -5.0), (2.4, 1.4, -4.4), (-3.4, 1.4, -4.4)):
        m.box("stalks", (x, 16.6, z), (1.0, h, 1.0), green)
        m.box("stalks", (x - 0.5, 16.6 + h, z - 0.5), (2.0, 2.0, 2.0), glow(amber, amber_hot), ao=False)
    m.box("head", (-1.6, 14.4, -6.15), (3.2, 0.9, 0.3), dark)  # brow shadow
    # forelimbs and legs
    for b, sgn in (("right_arm", 1), ("left_arm", -1)):
        x = 2.4 if sgn > 0 else -3.4
        m.box(b, (x, 6.2, -2.0), (1.0, 5.4, 1.0), dark)
        m.box(b, (x - 0.3, 5.4, -2.6), (1.6, 1.2, 1.8), green)
    for b, sgn in (("right_leg", 1), ("left_leg", -1)):
        x = 0.9 if sgn > 0 else -1.9
        m.box(b, (x, 0.9, -0.5), (1.0, 4.3, 1.0), dark)
        m.box(b, (x - 0.3, 0.0, -1.4), (1.6, 1.0, 2.4), green)
    # translucent wings: upright sheets behind the thorax (a big upper and a small lower pair), flapped about Y
    for b, sgn in (("right_wing", 1), ("left_wing", -1)):
        for x0, w, y0, h, z in ((1.6, 11.0, 9.8, 8.8, 2.4), (3.0, 7.6, 5.6, 5.0, 2.8)):
            m.box(b, (x0 if sgn > 0 else -x0 - w, y0, z), (w, h, 0.3), wing, alpha=0.6, ao=False)
    return m


# ------------------------------------------------------------------ Prison warden (1.3 x 2.8 blocks)
def prison_warden():
    m = Model("prison_warden", 256, 256)
    grey = metal("6b707b", 0.9, 221)
    grey_d = metal("454952", 0.9, 222)
    dark = metal("1f2127", 0.8, 223)
    orange = metal("e0701a", 0.9, 224)
    orange_d = metal("a8500e", 0.9, 225)
    for b, piv, par in (("pelvis", (0, 17, 0), "root"), ("body", (0, 18, 0), "pelvis"), ("head", (0, 36, 0), "body"),
                        ("right_arm", (10.4, 34, 0), "body"), ("left_arm", (-10.4, 34, 0), "body"),
                        ("right_leg", (4.4, 17, 0), "pelvis"), ("left_leg", (-4.4, 17, 0), "pelvis"),
                        ("right_shin", (4.4, 9.6, 0), "right_leg"), ("left_shin", (-4.4, 9.6, 0), "left_leg"),
                        ("right_foot", (4.4, 3.8, 0), "right_shin"), ("left_foot", (-4.4, 3.8, 0), "left_shin"),
                        ("right_forearm", (10.4, 25.0, 0), "right_arm"),
                        ("left_forearm", (-10.4, 25.0, 0), "left_arm"),
                        ("baton", (9.9, 15.7, -4.0), "right_forearm")):
        m.bone(b, piv, par)
    # legs: grey thigh, orange shin plate, dark boot
    m.sym("right_leg", "left_leg", (0.4, 9.5, -3.6), (7.2, 7.8, 7.2), grey)
    m.sym("right_leg", "left_leg", (0.2, 9.0, -4.4), (7.6, 1.2, 8.8), dark)
    m.sym("right_shin", "left_shin", (0.2, 3.6, -4.2), (7.6, 5.6, 8.4), orange)
    m.sym("right_shin", "left_shin", (0.8, 5.0, -4.9), (6.0, 3.0, 0.8), orange_d)  # shin guard
    m.sym("right_foot", "left_foot", (-0.2, 0.0, -6.0), (8.4, 3.8, 11.2), dark)
    # hips and belt with hazard stripes
    m.box("pelvis", (-7.6, 15.0, -4.6), (15.2, 3.0, 9.2), dark)
    belt = m.box("body", (-8.0, 17.8, -5.2), (16.0, 3.0, 10.4), orange_d)
    m.decal(on(belt, "north", hazard("e0701a", "1f2127")))
    m.decal(on(belt, "south", hazard("e0701a", "1f2127")))
    # torso: grey chest block, orange chest plate with the cell number
    m.box("body", (-7.4, 20.6, -4.4), (14.8, 14.6, 8.8), grey)
    m.box("body", (-8.4, 28.0, -5.2), (16.8, 7.4, 10.4), grey_d)  # upper chest
    plate = m.box("body", (-6.6, 22.2, -5.5), (13.2, 9.4, 1.0), orange)
    m.decal(on(plate, "north", stripe("1f2127", 0.0, 0.8)))
    m.decal(on(plate, "north", stripe("1f2127", 12.4, 13.2)))
    for k, y in enumerate((2.0, 4.0, 6.0)):  # row of rivets-turned-bars
        m.decal(on(plate, "north", lambda x, yy, w, h, y=y: (
            soft(np.maximum(np.abs(x - w / 2) - 3.4, np.abs(yy - y) - 0.4), 0.12), hexrgb("1f2127"), 0.0)))
    m.box("body", (-3.0, 23.0, -5.8), (6.0, 1.2, 0.5), glow("ff2a1a", "ffc0b0"), ao=False)  # status bar
    # power pack on the back with orange vents
    m.box("body", (-5.6, 22.0, 4.4), (11.2, 11.0, 4.0), dark)
    for y in (24.0, 27.0, 30.0):
        m.box("body", (-4.4, y, 8.2), (8.8, 1.0, 0.4), glow("ff8a1a", "ffe0a0"), ao=False)
    # head: grey helmet, dark visor with a red glowing slit, orange crown light
    m.box("head", (-3.0, 34.6, -3.0), (6.0, 2.2, 6.0), dark)  # neck
    m.box("head", (-5.2, 36.0, -5.0), (10.4, 7.6, 10.0), grey)
    m.box("head", (-5.6, 43.0, -5.4), (11.2, 1.8, 10.8), orange)  # crown band
    m.box("head", (-1.0, 44.8, -2.4), (2.0, 1.6, 4.8), orange_d)
    m.box("head", (-0.5, 46.4, -0.5), (1.0, 1.2, 1.0), glow("ff2a1a", "ffc0b0"), ao=False)  # beacon
    m.box("head", (-4.6, 38.6, -5.5), (9.2, 3.6, 0.8), flat("0b0c10", 0.02))  # visor housing
    m.box("head", (-4.1, 39.6, -5.9), (8.2, 1.4, 0.4), glow("ff2a1a", "ffc0b0"), ao=False)  # glowing visor
    m.box("head", (-3.0, 36.4, -5.4), (6.0, 1.6, 0.5), grey_d)  # chin vent
    # arms: orange shoulder pad, grey upper arm, orange bracer, dark fist
    for b, sgn in (("right_arm", 1), ("left_arm", -1)):
        x = 8.0 if sgn > 0 else -12.4
        m.box(b, (x - 0.4 * sgn, 33.2, -5.4), (4.8, 4.4, 10.8), orange)
        m.box(b, (x + (0.2 if sgn > 0 else 0.0), 37.6, -4.4), (4.4, 0.9, 8.8), orange_d)
        m.box(b, (x + 0.2, 25.0, -3.4), (4.4, 8.4, 6.8), grey)
        f = b.replace("_arm", "_forearm")  # elbow bone: the bracer and fist swing from the upper arm
        m.box(f, (x - 0.2, 17.6, -4.0), (5.2, 7.6, 8.0), orange)
        m.box(f, (x - 0.2, 20.2, -4.2), (5.2, 1.2, 8.4), dark)
        m.box(f, (x + 0.2, 13.4, -3.4), (4.4, 4.2, 6.8), dark)  # fist
    # shock baton in the right fist, pointing forward
    m.box("baton", (8.8, 14.6, -14.8), (2.2, 2.2, 12.0), grey_d)  # shaft
    for z in (-13.0, -10.0):
        m.box("baton", (8.5, 14.3, z), (2.8, 2.8, 1.0), orange)
    m.box("baton", (8.4, 14.2, -19.4), (3.0, 3.0, 5.0), orange)  # head
    m.box("baton", (8.9, 14.7, -21.4), (2.0, 2.0, 2.2), glow("6ae0ff", "e8fbff"), ao=False)  # shock tip
    return m



# ------------------------------------------------------------------ Omnitrix cow (1.4 blocks, ~22 px)
def omnitrix_hide(black="15171b", green="2fbf4a", green_d="1f8a36", threshold=0.6, seed=221):
    """Black hide with large green patches: the same noise field drives every body part."""
    b, g, gd = hexrgb(black), hexrgb(green), hexrgb(green_d)

    def m(s):
        n = fbm(s.P, 0.14, 3, seed)
        patch = soft(n - threshold, 0.05)[:, None]  # 1 on black, 0 on green
        edge = np.clip((n - threshold) * 9.0, 0, 1)
        grain = 1 + 0.07 * (vnoise(s.P * 1.7, seed + 4) - 0.5)
        green_c = mix(gd, g, edge)
        rgb = (b * patch + green_c * (1 - patch)) * grain[:, None]
        return rgb, np.zeros(len(s.P))
    return m


def omnitrix_cow():
    m = Model("omnitrix_cow", 128, 128)
    hide = omnitrix_hide()
    pale = skin("c9efc9", "8fc79a", "eaffea", 0.5, 222)
    dark = flat("0c0d10", 0.04)
    horn = flat("e8e2c4", 0.05)
    hoof = flat("101114", 0.04)
    for b, piv, par in (("body", (0, 12, 0), "root"), ("head", (0, 19, -9), "body"),
                        ("tail", (0, 21, 9), "body"),
                        ("right_front_leg", (4.0, 12, -5.0), "body"), ("left_front_leg", (-4.0, 12, -5.0), "body"),
                        ("right_hind_leg", (4.0, 12, 7.0), "body"), ("left_hind_leg", (-4.0, 12, 7.0), "body")):
        m.bone(b, piv, par)
    for side, x in (("right", 4.0), ("left", -4.0)):
        for end, z in (("front", -5.0), ("hind", 7.0)):
            m.bone(f"{side}_{end}_shin", (x, 7.0, z), f"{side}_{end}_leg")
            m.bone(f"{side}_{end}_hoof", (x, 2.0, z), f"{side}_{end}_shin")
    # barrel body with a small hump, pale udder underneath
    m.box("body", (-6.0, 12.0, -9.0), (12.0, 10.0, 18.0), hide)
    m.box("body", (-5.0, 22.0, -6.0), (10.0, 1.0, 12.0), hide)
    m.box("body", (-3.0, 11.0, 4.0), (6.0, 1.2, 4.0), pale)  # udder
    # the Omnitrix hourglass on each flank: a thin plate with the shared faceplate painter
    plate_r = m.box("body", (6.0, 14.2, -2.8), (0.4, 5.6, 5.6), dark, ao=False)
    plate_l = m.box("body", (-6.4, 14.2, -2.8), (0.4, 5.6, 5.6), dark, ao=False)
    m.decal(on(plate_r, "east", omnitrix_symbol()))
    m.decal(on(plate_l, "west", omnitrix_symbol()))
    # legs: patchy hide with dark hooves
    for b, x, z in (("right_front_leg", 2.0, -7.0), ("left_front_leg", -6.0, -7.0),
                    ("right_hind_leg", 2.0, 5.0), ("left_hind_leg", -6.0, 5.0)):
        m.box(b, (x, 6.6, z), (4.0, 5.4, 4.0), hide)
        m.box(b.replace("_leg", "_shin"), (x + 0.1, 2.0, z + 0.1), (3.8, 5.2, 3.8), hide)
        m.box(b.replace("_leg", "_hoof"), (x - 0.1, 0.0, z - 0.1), (4.2, 2.2, 4.2), hoof)
    # head: boxy skull, pale green muzzle with nostrils, glowing green eyes, little horns, ears
    m.box("head", (-4.0, 15.0, -15.0), (8.0, 8.0, 6.0), hide)
    m.box("head", (-3.0, 15.0, -15.8), (6.0, 3.6, 1.0), pale)
    m.box("head", (-2.4, 16.4, -16.0), (1.0, 1.0, 0.4), dark, ao=False)
    m.box("head", (1.4, 16.4, -16.0), (1.0, 1.0, 0.4), dark, ao=False)
    for x in (-3.2, 1.7):
        m.box("head", (x, 19.8, -15.15), (1.5, 1.5, 0.3), glow("2dff5a", "d8ffe0"), ao=False)
    for x in (-5.0, 3.8):
        m.box("head", (x, 21.4, -11.0), (1.2, 2.4, 1.2), horn)
        m.box("head", (x + (-0.4 if x < 0 else 0.4), 23.4, -11.0), (0.8, 1.6, 1.2), horn)
    for x in (-6.0, 4.0):
        m.box("head", (x, 19.0, -11.2), (2.0, 1.2, 2.0), hide)  # ears
    # tail with a green tuft
    m.box("tail", (-0.6, 11.0, 9.0), (1.2, 10.0, 1.2), hide)
    m.box("tail", (-1.2, 9.4, 8.7), (2.4, 2.4, 1.8), flat("2fbf4a", 0.08))
    return m


# ------------------------------------------------------------------ Forever Knight (1.9 blocks, ~34 px)
def crest(color="b81c1c", edge="0b0b0e", cy=5.2):
    """The Forever Knight crest: a red diamond with a dark bar, painted on a tabard face."""
    c, e = hexrgb(color), hexrgb(edge)

    def painter(x, y, w, h):
        dx, dy = np.abs(x - w / 2), np.abs(y - cy)
        d = dx * 1.05 + dy * 0.8
        disc = soft(d - 2.7, 0.14)
        ring = soft(d - 2.9, 0.14) - soft(d - 2.0, 0.14)
        bar = soft(np.maximum(dx - 0.35, dy - 1.7), 0.1)
        col = c * (1 - ring[:, None]) + e * ring[:, None]
        col = col * (1 - bar[:, None]) + e * bar[:, None]
        # inner fill stays red, ring is dark
        col = np.where((disc > 0.5)[:, None] & (ring < 0.5)[:, None] & (bar < 0.5)[:, None], c, col)
        return np.maximum(disc, ring), col, 0.0
    return painter


def forever_knight():
    m = Model("forever_knight", 256, 256)
    steel = metal("8d929d", 0.9, 231)
    steel_d = metal("4f5360", 0.9, 232)
    dark = metal("23252c", 0.8, 233)
    blade = metal("c9ced8", 0.9, 234)
    cloth = skin("2a2d36", "17181d", "3d414d", 0.4, 235)
    red = flat("a8191b", 0.06)
    leather = flat("3a2a1c", 0.08)
    for b, piv, par in (("pelvis", (0, 15, 0), "root"), ("body", (0, 15, 0), "pelvis"), ("head", (0, 26, 0), "body"),
                        ("right_arm", (6.4, 25, 0), "body"), ("left_arm", (-6.4, 25, 0), "body"),
                        ("right_forearm", (6.4, 18.5, 0), "right_arm"),
                        ("left_forearm", (-6.4, 18.5, 0), "left_arm"),
                        ("right_leg", (2.3, 15, 0), "pelvis"), ("left_leg", (-2.3, 15, 0), "pelvis"),
                        ("right_shin", (2.3, 7.8, 0), "right_leg"), ("left_shin", (-2.3, 7.8, 0), "left_leg"),
                        ("right_foot", (2.3, 2.6, 0), "right_shin"), ("left_foot", (-2.3, 2.6, 0), "left_shin"),
                        ("tabard_front", (0, 14.4, -3.0), "pelvis"), ("tabard_back", (0, 14.4, 3.0), "pelvis"),
                        ("sword", (6.4, 11.4, 0), "right_forearm"),
                        ("shield", (-8.0, 14.0, -3.8), "left_forearm")):
        m.bone(b, piv, par)
    # legs: cuisse and greave in plate, knee cop, solleret boots
    m.sym("right_leg", "left_leg", (0.2, 8.0, -2.2), (4.4, 7.2, 4.4), steel_d)
    m.sym("right_leg", "left_leg", (0.3, 6.6, -3.1), (3.8, 2.4, 1.2), steel)  # knee cop
    m.sym("right_shin", "left_shin", (0.1, 2.4, -2.3), (4.6, 5.0, 4.6), steel)  # greave
    m.sym("right_foot", "left_foot", (0.0, 0.0, -3.4), (4.8, 2.6, 6.6), dark)  # boot
    # hips: leather belt with a buckle, plate faulds
    m.box("pelvis", (-4.8, 13.4, -2.9), (9.6, 1.8, 5.8), leather)
    m.box("pelvis", (-1.0, 13.5, -3.2), (2.0, 1.6, 0.5), steel, ao=False)
    m.box("pelvis", (-4.6, 11.8, -2.7), (9.2, 2.0, 5.4), steel_d)  # fauld
    # torso: breastplate, back plate, gorget
    m.box("body", (-4.6, 15.2, -2.7), (9.2, 10.4, 5.4), steel)
    m.box("body", (-4.9, 21.6, -2.9), (9.8, 2.4, 5.8), steel_d)  # upper chest band
    m.box("body", (-3.6, 24.6, -2.4), (7.2, 1.8, 4.8), dark)  # gorget
    # tabard over the plate: dark steel cloth, a red crest on the chest, trim at the hem
    # Above the belt the cloth is fixed to the plate; below it each skirt hangs from its own hinge.
    hem = lambda x, y, w, h: (soft((h - 0.9) - y, 0.12), hexrgb("a8191b"), 0.0)
    for skirt, face, z, cy in (("tabard_front", "north", -3.4, 5.2), ("tabard_back", "south", 2.7, 5.6)):
        top = m.box("body", (-3.3, 14.4, z), (6.6, 10.2, 0.7), cloth)
        low = m.box(skirt, (-3.3, 7.4, z), (6.6, 7.0, 0.7), cloth)
        m.decal(on(top, face, crest(cy=cy)))
        m.decal(on(low, face, hem))
        if face == "north":
            for part in (top, low):
                m.decal(on(part, face, stripe("a8191b", 0.0, 0.5)))
                m.decal(on(part, face, stripe("a8191b", 6.1, 6.6)))
    # head: closed great helm, glowing red slit, vertical breaths, crimson plume
    m.box("head", (-1.9, 25.2, -1.9), (3.8, 1.2, 3.8), dark)  # neck
    m.box("head", (-3.5, 26.0, -3.5), (7.0, 8.0, 7.0), steel)
    m.box("head", (-3.9, 26.0, -3.9), (7.8, 1.4, 7.8), steel_d)  # rim
    m.box("head", (-3.2, 29.3, -3.9), (6.4, 1.6, 0.5), dark)  # visor channel
    m.box("head", (-2.7, 29.6, -4.3), (5.4, 0.8, 0.3), glow("ff2a1a", "ffc0b0"), ao=False)  # eye slit
    m.box("head", (-0.45, 26.8, -3.9), (0.9, 2.4, 0.4), dark)  # breaths
    for x in (-2.2, 1.3):
        m.box("head", (x, 27.0, -3.9), (0.9, 1.8, 0.4), dark)
    m.box("head", (-0.6, 34.0, -3.2), (1.2, 1.6, 6.4), steel_d)  # crest ridge
    m.box("head", (-0.7, 35.4, -2.6), (1.4, 1.2, 5.2), red)  # plume
    # shoulders: layered pauldrons. Right arm: mail sleeve, vambrace, gauntlet
    for b, fb, sgn in (("right_arm", "right_forearm", 1), ("left_arm", "left_forearm", -1)):
        px = 4.4 if sgn > 0 else -9.4
        m.box(b, (px, 23.6, -3.1), (5.0, 2.6, 6.2), steel)
        m.box(b, (px + (0.5 if sgn > 0 else 0.1), 25.6, -2.7), (4.4, 1.0, 5.4), steel_d)
        ax = 4.8 if sgn > 0 else -8.4
        m.box(b, (ax, 18.7, -1.9), (3.6, 5.2, 3.8), steel_d)  # arm
        m.box(fb, (ax - 0.2, 12.6, -2.2), (4.0, 6.0, 4.4), steel)  # vambrace
        m.box(fb, (ax - 0.3, 17.3, -2.4), (4.2, 1.4, 4.8), steel_d)  # elbow cop
        m.box(fb, (ax - 0.1, 10.4, -2.0), (3.8, 2.3, 4.0), dark)  # gauntlet
    # sword: held forward from the right fist
    m.box("sword", (5.9, 10.5, -1.2), (1.2, 1.2, 3.2), leather)  # grip
    m.box("sword", (5.7, 10.3, 1.9), (1.6, 1.6, 1.0), steel_d)  # pommel
    m.box("sword", (4.7, 10.1, -1.9), (3.6, 1.6, 0.8), dark)  # crossguard
    m.box("sword", (6.0, 10.2, -16.4), (0.9, 1.9, 14.5), blade)
    m.box("sword", (6.1, 10.5, -18.0), (0.7, 1.3, 1.8), blade)  # tip
    fuller = m.box("sword", (6.15, 10.9, -13.4), (0.6, 0.7, 10.0), steel_d, ao=False)
    # shield: a heater shield on the left forearm, face to the front
    face = m.box("shield", (-11.6, 6.4, -4.8), (7.2, 12.4, 1.2), steel_d)
    m.box("shield", (-11.0, 4.6, -4.6), (6.0, 1.8, 0.9), steel_d)
    m.box("shield", (-10.0, 3.2, -4.4), (4.0, 1.4, 0.8), steel_d)
    m.box("shield", (-8.8, 2.4, -4.3), (1.6, 0.9, 0.7), steel_d)
    m.box("shield", (-11.9, 6.2, -5.0), (7.8, 0.8, 1.6), steel)  # rim top
    m.box("shield", (-11.9, 6.2, -5.0), (0.8, 12.8, 1.6), steel)  # rim left
    m.box("shield", (-4.7, 6.2, -5.0), (0.8, 12.8, 1.6), steel)  # rim right
    m.decal(on(face, "north", crest(cy=4.2)))
    return m


# ------------------------------------------------------------------ Techadon (3.2 blocks, ~56 px)
def techadon():
    m = Model("techadon", 256, 256)
    gun = metal("474c56", 0.9, 301)
    gun_d = metal("22252c", 0.8, 302)
    gun_l = metal("6b7280", 0.9, 303)
    plate = metal("353a43", 0.9, 304)
    red = flat("9b1717", 0.06)
    for b, piv, par in (("pelvis", (0, 22, 0), "root"), ("body", (0, 22, 0), "pelvis"), ("head", (0, 45, 0), "body"),
                        ("right_arm", (15, 42, 0), "body"), ("left_arm", (-15, 42, 0), "body"),
                        ("right_forearm", (15, 31, 0), "right_arm"),
                        ("left_forearm", (-15, 31, 0), "left_arm"),
                        ("charge", (15, 7.5, 0), "right_forearm"),
                        ("right_leg", (6.5, 22, 0), "pelvis"), ("left_leg", (-6.5, 22, 0), "pelvis"),
                        ("right_shin", (6.5, 11, 0), "right_leg"),
                        ("left_shin", (-6.5, 11, 0), "left_leg"),
                        ("right_foot", (6.5, 3.2, 0), "right_shin"), ("left_foot", (-6.5, 3.2, 0), "left_shin")):
        m.bone(b, piv, par)
    # legs: thick thigh, knee guard, shin and a wide flat foot
    m.sym("right_leg", "left_leg", (2.0, 11.5, -5.0), (9.0, 10.5, 10.0), gun)
    m.sym("right_leg", "left_leg", (2.5, 9.5, -6.6), (8.0, 4.4, 2.0), gun_l)  # knee guard
    m.sym("right_shin", "left_shin", (2.4, 3.0, -4.6), (8.2, 8.8, 9.2), plate)
    m.sym("right_foot", "left_foot", (1.0, 0.0, -9.0), (11.0, 3.2, 15.0), gun_d)  # foot
    m.sym("right_foot", "left_foot", (2.0, 3.2, -9.4), (9.0, 1.6, 2.0), gun_l)  # toe cap
    # hips and a stacked torso
    m.box("pelvis", (-9.5, 17.5, -5.5), (19.0, 5.0, 11.0), gun_d)  # pelvis
    m.box("body", (-9.0, 22.0, -6.0), (18.0, 9.0, 12.0), plate)  # abdomen
    for i in range(3):
        m.box("body", (-9.4, 23.0 + i * 2.6, -6.4), (18.8, 1.0, 12.8), gun_d, ao=False)  # ribs
    m.box("body", (-12.5, 31.0, -7.5), (25.0, 13.0, 15.0), gun)  # chest block
    m.box("body", (-11.0, 40.5, -8.0), (22.0, 3.5, 4.0), gun_l)  # upper chest lip
    front = m.box("body", (-8.0, 32.5, -8.6), (16.0, 8.0, 1.2), plate)
    m.decal(on(front, "north", stripe("9b1717", 0.0, 1.0)))
    m.decal(on(front, "north", stripe("9b1717", 7.0, 8.0)))
    m.box("body", (-6.0, 28.0, 5.5), (12.0, 14.0, 4.0), gun_d)  # back reactor housing
    m.box("body", (-4.0, 30.0, 9.0), (8.0, 10.0, 1.2), red, ao=False)  # back vent
    # head: a squat helm sunk between the shoulders, one red visor slit
    m.box("head", (-3.0, 44.0, -3.0), (6.0, 2.0, 6.0), gun_d)
    m.box("head", (-5.0, 45.5, -5.0), (10.0, 7.0, 10.0), gun)
    m.box("head", (-5.6, 51.0, -5.6), (11.2, 1.6, 11.2), plate)  # brow plate
    m.box("head", (-4.0, 48.4, -5.6), (8.0, 2.2, 0.6), gun_d)  # visor channel
    m.box("head", (-3.6, 48.7, -6.0), (7.2, 1.4, 0.4), glow("ff1a1a", "ffb0a0"), ao=False)  # eye slit
    m.box("head", (3.2, 52.4, 1.5), (1.0, 5.0, 1.0), gun_l)  # antenna
    # shoulders
    m.sym("right_arm", "left_arm", (11.0, 40.0, -6.5), (9.0, 6.0, 13.0), gun_l)
    m.sym("right_arm", "left_arm", (12.0, 45.5, -5.0), (7.0, 1.4, 10.0), gun_d)
    # right arm: upper arm, then the forearm IS the cannon barrel (hangs down, aims forward when raised)
    m.box("right_arm", (11.0, 31.0, -4.5), (8.0, 9.0, 9.0), plate)
    m.box("right_forearm", (10.5, 11.0, -5.0), (9.0, 20.0, 10.0), gun_d)  # barrel
    m.box("right_forearm", (10.0, 24.5, -5.6), (10.0, 2.4, 11.2), gun_l)  # barrel band
    m.box("right_forearm", (10.0, 16.5, -5.6), (10.0, 1.6, 11.2), gun_l)
    m.box("right_forearm", (9.6, 7.8, -5.8), (10.8, 3.4, 11.6), plate)  # muzzle housing
    m.box("right_forearm", (11.2, 7.2, -4.0), (7.6, 0.8, 8.0), glow("ff3a1a", "ffd0b0"), ao=False)  # muzzle
    m.box("charge", (13.0, 5.5, -2.0), (4.0, 4.0, 4.0), glow("ff5a1a", "fff0c0"), ao=False)
    # left arm: upper arm and a big fist
    m.box("left_arm", (-19.0, 31.0, -4.5), (8.0, 9.0, 9.0), plate)
    m.box("left_forearm", (-20.0, 13.0, -5.5), (10.0, 18.0, 11.0), gun)
    m.box("left_forearm", (-20.5, 10.0, -6.0), (11.0, 8.0, 12.0), gun_d)  # fist
    m.box("left_forearm", (-20.0, 6.5, -5.5), (10.0, 4.0, 11.0), plate)  # knuckles
    return m


def warty(green, purple, wart, seed=601):
    """Mutated amphibian skin: green with large purple patches and raised pale warts."""
    g, p, w = hexrgb(green), hexrgb(purple), hexrgb(wart)

    def m(s):
        n = fbm(s.P, 0.13, 3, seed)
        patch = np.clip((n - 0.5) * 6.0, 0, 1)
        rgb = mix(g, p, patch) * (1 + 0.1 * (vnoise(s.P * 1.1, seed + 5) - 0.5))[:, None]
        blob = np.clip((vnoise(s.P * 1.35, seed + 9) - 0.74) * 9.0, 0, 1)
        return mix(rgb, w, blob * 0.7), np.zeros(len(s.P))
    return m


TECH = "30e0ff"
TECH_HOT = "d8fbff"


# ------------------------------------------------------------------ Animo's mutant frog (1.2 x 1.0 blocks)
def mutant_frog():
    m = Model("mutant_frog", 128, 128)
    skin_m = warty("4f8a3a", "6c3f93", "c8dc7a")
    skin_d = warty("3a6a2c", "4d2c70", "9fb85a", seed=611)
    belly = skin("d3d98c", "a3a95e", "eef0b8", 0.5, 612)
    dark = flat("16121c", 0.05)
    pink = flat("d9607f", 0.08)
    steel = metal("5b6470", 0.9, 613)
    for b, piv, par in (("body", (0, 6, 0), "root"), ("head", (0, 9, -6), "body"),
                        ("throat", (0, 5.5, -6), "body"), ("tongue", (0, 8.4, -11.5), "head"),
                        ("right_arm", (4.6, 7, -5), "body"), ("left_arm", (-4.6, 7, -5), "body"),
                        ("right_leg", (5.4, 7, 5), "body"), ("left_leg", (-5.4, 7, 5), "body"),
                        ("right_foot", (6.8, 2.6, 9), "right_leg"), ("left_foot", (-6.8, 2.6, 9), "left_leg")):
        m.bone(b, piv, par)
    # squat barrel body with a warty hump and a pale belly
    m.box("body", (-6.0, 4.0, -6.0), (12.0, 7.0, 13.0), skin_m)
    m.box("body", (-5.0, 10.8, -4.0), (10.0, 1.6, 9.0), skin_d)
    m.box("body", (-4.4, 3.4, -5.0), (8.8, 1.0, 11.0), belly)
    for x, z in ((-4.5, 1.0), (2.6, 3.0), (-1.0, 6.0)):
        m.box("body", (x, 12.0, z), (1.6, 1.0, 1.6), skin_d)  # a few raised warts
    # throat sac: pulses in idle, swells before the leap and the tongue
    m.box("throat", (-3.4, 3.6, -9.6), (6.8, 3.4, 4.2), belly)
    # head: broad and flat, a wide dark mouth line, bulging glowing eyes
    m.box("head", (-5.0, 7.0, -12.0), (10.0, 4.6, 7.0), skin_m)
    m.box("head", (-4.4, 7.9, -12.25), (8.8, 0.6, 0.4), dark)  # mouth line
    m.box("head", (-0.6, 9.4, -12.15), (0.5, 0.5, 0.3), dark, ao=False)  # nostrils
    m.box("head", (0.2, 9.4, -12.15), (0.5, 0.5, 0.3), dark, ao=False)
    for x in (-5.8, 2.2):
        m.box("head", (x, 11.4, -10.6), (3.6, 3.4, 3.8), skin_d)  # eye bulge
        m.box("head", (x + 0.4, 11.9, -10.95), (2.8, 2.4, 0.5),
              glow("e4ff2e", "faffb0"), ao=False)
        m.box("head", (x + 1.2, 12.3, -11.1), (1.2, 1.5, 0.3), dark, ao=False)  # slit pupil
    # Animo's tech: a headset band with an earpiece and mic boom, and a glowing implant
    m.box("head", (-5.3, 10.2, -9.0), (10.6, 1.0, 3.0), steel)
    m.box("head", (5.2, 8.0, -9.4), (1.4, 3.2, 3.2), steel)
    m.box("head", (5.9, 8.8, -8.6), (0.5, 1.4, 1.6), glow(TECH, TECH_HOT), ao=False)
    m.box("head", (-6.4, 7.6, -11.0), (1.0, 1.0, 3.6), steel)  # mic boom
    m.box("head", (-6.5, 7.2, -12.2), (1.4, 1.4, 1.4), glow(TECH, TECH_HOT), ao=False)
    m.box("head", (-1.0, 11.5, -9.2), (2.0, 1.4, 1.4), glow(TECH, TECH_HOT), ao=False)  # implant
    # the tongue lies inside the mouth: it is scaled along Z in the tongue clip
    m.box("tongue", (-1.0, 8.0, -21.5), (2.0, 1.0, 10.0), pink, ao=False)
    # forelegs
    for b, x in (("right_arm", 3.6), ("left_arm", -5.8)):
        m.box(b, (x, 0.0, -7.0), (2.2, 7.0, 2.2), skin_m)
        m.box(b, (x - 0.5, 0.0, -9.2), (3.2, 0.9, 3.8), skin_d)  # splayed hand
    # hind legs: a thick folded thigh and a long webbed foot
    for b, f, x in (("right_leg", "right_foot", 5.0), ("left_leg", "left_foot", -8.4)):
        m.box(b, (x, 2.8, 1.0), (3.4, 6.4, 8.0), skin_m)
        sx = x + 0.2
        m.box(f, (sx, 0.0, 3.0), (3.0, 1.4, 9.5), skin_d)
        m.box(f, (sx - 0.8, 0.0, 0.2), (4.6, 0.8, 3.0), belly)  # webbed toes
    return m


# ------------------------------------------------------------------ Animo's mutant bat (1.0 x 0.9 blocks)
def mutant_bat():
    m = Model("mutant_bat", 128, 128)
    fur = skin("4a3560", "2c1d3f", "6f5590", 0.5, 701)
    fur_l = skin("6a4c88", "4a3366", "8c70ac", 0.5, 702)
    leather = veined("7d4ca0", "301746", 0.5, 703)
    dark = flat("140f1c", 0.05)
    bone_c = flat("e6e0d2", 0.05)
    steel = metal("5b6470", 0.9, 704)
    eye = glow("ff4fd8", "ffd0f4")
    for b, piv, par in (("body", (0, 10, 0), "root"), ("head", (0, 13, -3), "body"),
                        ("jaw", (0, 11.2, -4.6), "head"),
                        ("right_wing", (3.0, 12.6, -0.5), "body"), ("left_wing", (-3.0, 12.6, -0.5), "body"),
                        ("right_tip", (9.0, 12.6, 0.5), "right_wing"), ("left_tip", (-9.0, 12.6, 0.5), "left_wing"),
                        ("right_leg", (1.8, 6.6, 3.0), "body"), ("left_leg", (-1.8, 6.6, 3.0), "body")):
        m.bone(b, piv, par)
    # furred torso, a paler chest, a small tail flap
    m.box("body", (-3.4, 6.0, -3.0), (6.8, 8.0, 7.0), fur)
    m.box("body", (-2.6, 6.4, -3.4), (5.2, 6.0, 0.6), fur_l)
    m.box("body", (-2.4, 6.2, 3.6), (4.8, 0.5, 4.0), leather, ao=False)
    # head: broad skull, tall pointed ears, a snub nose, fangs, glowing eyes
    m.box("head", (-3.4, 11.0, -8.4), (6.8, 6.0, 5.6), fur)
    m.box("head", (-1.6, 11.0, -9.6), (3.2, 2.4, 1.4), dark)  # snout
    m.box("head", (-0.9, 12.0, -9.75), (0.6, 0.6, 0.3), fur_l, ao=False)
    m.box("head", (0.3, 12.0, -9.75), (0.6, 0.6, 0.3), fur_l, ao=False)
    for x, sgn in ((1.4, 1), (-3.4, -1)):
        m.box("head", (x, 16.8, -6.0), (2.0, 3.8, 1.2), fur)  # ear
        m.box("head", (x + 0.3 + (0.3 if sgn > 0 else 0), 20.4, -5.8), (1.4, 1.6, 0.9), fur)
        m.box("head", (x + 0.5, 17.2, -6.15), (1.0, 2.6, 0.3), fur_l, ao=False)  # inner ear
        m.box("head", (x - 0.2 if sgn > 0 else x + 0.0, 14.6, -8.9), (2.0, 1.8, 0.5), eye, ao=False)
    m.box("jaw", (-2.6, 9.4, -8.6), (5.2, 1.8, 5.0), fur)
    for x in (-2.0, 1.4):
        m.box("jaw", (x, 11.0, -8.55), (0.7, 1.2, 0.5), bone_c, ao=False)  # lower fangs
    for x in (-1.5, 0.9):
        m.box("head", (x, 9.6, -9.5), (0.6, 1.4, 0.5), bone_c, ao=False)  # upper fangs
    # Animo's tech: a bracket on the skull with an antenna and a glowing implant
    m.box("head", (3.2, 13.6, -6.6), (0.8, 3.2, 3.4), steel)
    m.box("head", (3.9, 14.4, -5.8), (0.5, 1.4, 1.6), glow(TECH, TECH_HOT), ao=False)
    m.box("head", (3.6, 16.6, -5.2), (0.5, 3.0, 0.5), steel)
    m.box("head", (-0.9, 16.6, -8.0), (1.8, 1.4, 0.6), glow(TECH, TECH_HOT), ao=False)  # implant
    # wings: an arm bone, three finger spars and stepped leathery membrane slabs
    for b, t, sgn in (("right_wing", "right_tip", 1), ("left_wing", "left_tip", -1)):
        def x(lo, w):
            return lo if sgn > 0 else -lo - w
        m.box(b, (x(3.0, 6.0), 12.1, -1.1), (6.0, 1.2, 1.2), fur)  # upper arm
        m.box(b, (x(3.0, 6.0), 12.5, -1.5), (6.0, 0.3, 6.5), leather, ao=False)  # inner membrane
        m.box(b, (x(3.0, 4.0), 12.5, 5.0), (4.0, 0.3, 3.0), leather, ao=False)
        m.box(t, (x(9.0, 7.0), 12.2, -0.6), (7.0, 1.0, 1.0), fur)  # forearm
        m.box(t, (x(9.0, 6.0), 12.5, -1.0), (6.0, 0.3, 7.5), leather, ao=False)
        m.box(t, (x(14.0, 3.0), 12.5, 0.0), (3.0, 0.3, 5.0), leather, ao=False)
        for fx, fl in ((9.4, 8.0), (11.8, 7.0), (14.2, 5.0)):
            m.box(t, (x(fx, 0.5), 12.35, 0.5), (0.5, 0.5, fl), dark, ao=False)  # finger spar
        m.box(t, (x(9.4, 0.8), 12.0, -1.6), (0.8, 1.2, 1.4), bone_c, ao=False)  # thumb claw
    # legs: small hanging claws
    for b, sgn in (("right_leg", 1), ("left_leg", -1)):
        x0 = 1.2 if sgn > 0 else -2.6
        m.box(b, (x0, 3.6, 2.4), (1.4, 3.2, 1.4), fur)
        m.box(b, (x0 - 0.2, 2.6, 1.8), (1.8, 1.0, 2.4), bone_c)
    return m


def sixsix():
    """The bounty hunter: a slim armoured suit, a six-slit helmet, a jetpack with missile racks, wrist blades."""
    m = Model("sixsix", 256, 256)
    suit = skin("2a2438", "17141f", "3a3250", 0.4, 811)
    plate = metal("5b4691", 0.9, 812)
    plate_l = metal("7f68b8", 0.9, 813)
    dark = metal("1c1a24", 0.8, 814)
    steel = metal("8c909e", 0.9, 815)
    blade = metal("d3d8e4", 0.9, 816)
    amber = glow("ffa21f", "ffe9b0")
    for b, piv, par in (("pelvis", (0, 14.5, 0), "root"), ("body", (0, 14.5, 0), "pelvis"), ("head", (0, 25, 0), "body"),
                        ("right_arm", (5.6, 23.6, 0), "body"), ("left_arm", (-5.6, 23.6, 0), "body"),
                        ("right_forearm", (5.9, 18.0, 0), "right_arm"), ("left_forearm", (-5.9, 18.0, 0), "left_arm"),
                        ("right_blade", (7.9, 13.6, 0), "right_forearm"), ("left_blade", (-7.9, 13.6, 0), "left_forearm"),
                        ("right_leg", (2.1, 14, 0), "pelvis"), ("left_leg", (-2.1, 14, 0), "pelvis"),
                        ("right_shin", (2.1, 7.6, 0), "right_leg"), ("left_shin", (-2.1, 7.6, 0), "left_leg"),
                        ("right_foot", (2.1, 2.4, 0), "right_shin"), ("left_foot", (-2.1, 2.4, 0), "left_shin"),
                        ("jetpack", (0, 19.5, 2.6), "body"),
                        ("right_rack", (3.5, 24.2, 5.2), "jetpack"), ("left_rack", (-3.5, 24.2, 5.2), "jetpack"),
                        ("right_flame", (3.3, 12.6, 5.2), "jetpack"), ("left_flame", (-3.3, 12.6, 5.2), "jetpack")):
        m.bone(b, piv, par)
    # legs: suit under a thigh plate, knee guard, long greave, a narrow boot with a heel jet
    m.sym("right_leg", "left_leg", (0.3, 7.4, -1.9), (3.7, 7.0, 3.8), suit)
    m.sym("right_leg", "left_leg", (0.9, 9.0, -2.3), (3.5, 4.4, 4.2), plate)
    m.sym("right_shin", "left_shin", (0.6, 6.4, -2.6), (3.0, 2.6, 1.4), plate_l)
    m.sym("right_shin", "left_shin", (0.3, 2.2, -1.9), (3.6, 5.4, 3.8), dark)
    m.sym("right_shin", "left_shin", (0.6, 2.6, -2.4), (3.0, 3.8, 1.2), plate)
    m.sym("right_foot", "left_foot", (0.2, 0.0, -3.4), (3.8, 2.4, 5.8), dark)
    m.sym("right_foot", "left_foot", (0.5, 0.6, -3.8), (3.2, 1.3, 1.4), steel)
    # hips: belt with pouches and a buckle
    m.box("pelvis", (-4.0, 12.4, -2.3), (8.0, 2.4, 4.6), suit)
    m.box("pelvis", (-4.3, 14.0, -2.6), (8.6, 1.4, 5.2), dark)
    m.box("pelvis", (-1.0, 13.8, -3.0), (2.0, 1.8, 0.6), amber, ao=False)
    for x in (-4.0, 2.2):
        m.box("pelvis", (x, 12.8, -3.2), (1.8, 1.9, 1.0), steel)
    # torso: suit waist, a chest plate that narrows down, collar
    m.box("body", (-3.6, 14.8, -2.1), (7.2, 5.0, 4.2), suit)
    m.box("body", (-2.6, 15.6, -2.5), (5.2, 1.0, 0.7), plate)
    m.box("body", (-2.9, 17.2, -2.6), (5.8, 1.0, 0.8), plate)
    m.box("body", (-4.5, 19.0, -2.7), (9.0, 5.4, 5.3), plate)
    chest = m.box("body", (-3.4, 19.6, -3.3), (6.8, 4.0, 0.9), plate_l)
    m.decal(on(chest, "north", stripe("1c1a24", 3.1, 3.7)))
    m.box("body", (-2.7, 23.9, -2.3), (5.4, 1.5, 4.6), dark)
    # helmet: a tall smooth shell, dark face plate with two columns of three slits, breather, side vents
    m.box("head", (-3.4, 25.2, -3.3), (6.8, 6.6, 6.8), plate)
    m.box("head", (-2.8, 31.6, -2.7), (5.6, 1.3, 5.8), plate)
    m.box("head", (-1.0, 32.0, -3.0), (2.0, 1.5, 6.4), plate_l)
    m.box("head", (-2.7, 26.6, -3.8), (5.4, 5.2, 0.8), dark)
    for row in range(3):
        for x in (-2.2, 0.5):
            m.box("head", (x, 30.4 - row * 1.35, -4.1), (1.7, 0.6, 0.4), amber, ao=False)
    m.box("head", (-1.7, 25.0, -4.2), (3.4, 1.9, 1.4), steel)
    for x in (-3.9, 3.1):
        m.box("head", (x, 26.8, -1.4), (0.8, 3.0, 3.0), steel)
    # arms: round pauldron, suit sleeve, a heavy gauntlet with the blade housing on its outer side
    m.sym("right_arm", "left_arm", (4.2, 22.0, -2.6), (4.6, 3.2, 5.2), plate_l)
    m.sym("right_arm", "left_arm", (4.6, 25.0, -2.0), (3.6, 0.8, 4.0), plate)
    m.sym("right_arm", "left_arm", (4.3, 17.6, -1.6), (3.2, 5.0, 3.2), suit)
    m.sym("right_forearm", "left_forearm", (4.0, 12.6, -1.9), (3.8, 5.6, 3.8), plate)
    m.sym("right_forearm", "left_forearm", (3.8, 16.6, -2.1), (4.2, 1.2, 4.2), dark)
    m.sym("right_forearm", "left_forearm", (4.2, 10.0, -1.7), (3.4, 2.7, 3.4), dark)
    m.sym("right_forearm", "left_forearm", (7.2, 12.2, -1.5), (1.5, 6.6, 3.0), dark)  # housing
    m.sym("right_blade", "left_blade", (7.6, 12.0, -1.1), (0.7, 6.4, 2.2), blade)
    m.sym("right_blade", "left_blade", (7.65, 10.6, -0.6), (0.6, 1.5, 1.4), blade)
    # jetpack: a spine housing between two tanks, a nozzle and a stub wing on each
    m.box("jetpack", (-1.7, 15.6, 2.4), (3.4, 8.6, 3.2), dark)
    m.box("jetpack", (-0.7, 17.4, 5.4), (1.4, 4.6, 0.6), amber, ao=False)
    for k in (1, -1):
        at = lambda x, w: x if k > 0 else -x - w
        m.box("jetpack", (at(1.6, 3.5), 15.4, 3.2), (3.5, 8.2, 4.0), plate)
        m.box("jetpack", (at(1.4, 3.9), 21.2, 3.0), (3.9, 1.0, 4.4), steel)
        m.box("jetpack", (at(2.0, 2.7), 13.9, 3.8), (2.7, 1.6, 2.8), dark)
        m.box("jetpack", (at(1.7, 3.3), 12.7, 3.5), (3.3, 1.3, 3.4), steel)
        m.box("jetpack", (at(5.1, 3.6), 17.0, 4.6), (3.6, 3.4, 0.8), plate_l)
        m.box("jetpack", (at(8.4, 1.2), 16.2, 4.4), (1.2, 5.0, 1.2), dark)
        # missile rack: stowed upright, three warheads; it tips forward over the shoulder to fire
        rack = "right_rack" if k > 0 else "left_rack"
        m.box(rack, (at(1.7, 3.6), 23.8, 3.5), (3.6, 4.4, 3.4), dark)
        m.box(rack, (at(1.5, 4.0), 26.4, 3.3), (4.0, 0.9, 3.8), steel)
        for x, z in ((2.0, 3.9), (3.8, 3.9), (2.9, 5.4)):
            m.box(rack, (at(x, 1.2), 28.0, z), (1.2, 1.3, 1.2), flat("c0392b", 0.05))
            m.box(rack, (at(x + 0.3, 0.6), 29.2, z + 0.3), (0.6, 0.6, 0.6), steel)
        # exhaust: a wide hot root and a thin tail
        flame = "right_flame" if k > 0 else "left_flame"
        m.box(flame, (at(2.2, 2.3), 9.4, 4.0), (2.3, 3.3, 2.4), glow("ffb347", "fff4d0"), ao=False)
        m.box(flame, (at(2.7, 1.3), 5.8, 4.5), (1.3, 3.7, 1.4), glow("ff6a1a", "ffc070"), ao=False)
    return m


def crystal_shard():
    """What Diamondhead shoots: a splinter of his own crystal, point to the front, on the same axis height."""
    m = Model("crystal_shard", 64, 64)
    cry = crystal()
    pale = crystal(("2fa36b", "56d996", "8fe9bd", "e6fff2"), 0.9, 34)
    m.bone("shard", (0, 2.4, 0), "root")
    m.box("shard", (-1.3, 1.1, -2.0), (2.6, 2.6, 5.0), cry)
    m.box("shard", (-0.9, 1.5, -5.0), (1.8, 1.8, 3.0), pale)
    m.box("shard", (-0.45, 1.95, -7.4), (0.9, 0.9, 2.4), pale)
    m.box("shard", (-0.8, 1.6, 3.0), (1.6, 1.6, 1.6), cry)
    m.box("shard", (0.7, 1.9, -0.6), (1.2, 1.0, 3.4), pale)
    m.box("shard", (-1.8, 2.4, 0.4), (1.0, 1.3, 2.8), pale)
    return m


def sixsix_missile():
    """One of his missiles, nose to the front, built around an axis 2.4 px up (the middle of its hitbox)."""
    m = Model("sixsix_missile", 64, 64)
    steel = metal("8c909e", 0.9, 821)
    dark = metal("1c1a24", 0.8, 822)
    m.bone("missile", (0, 2.4, 0), "root")
    m.bone("flame", (0, 2.4, 3.0), "missile")
    m.box("missile", (-1.1, 1.3, -3.4), (2.2, 2.2, 6.4), steel)
    m.box("missile", (-1.3, 1.1, -1.0), (2.6, 2.6, 0.9), dark)
    m.box("missile", (-0.8, 1.6, -4.7), (1.6, 1.6, 1.3), flat("c0392b", 0.05))
    m.box("missile", (-0.4, 2.0, -5.4), (0.8, 0.8, 0.7), flat("c0392b", 0.05))
    m.box("missile", (-2.4, 2.15, 1.2), (4.8, 0.5, 2.0), dark)
    m.box("missile", (-0.25, 0.0, 1.2), (0.5, 4.8, 2.0), dark)
    m.box("flame", (-0.8, 1.6, 3.0), (1.6, 1.6, 2.2), glow("ffb347", "fff4d0"), ao=False)
    m.box("flame", (-0.45, 1.95, 5.2), (0.9, 0.9, 2.4), glow("ff6a1a", "ffc070"), ao=False)
    return m


# ------------------------------------------------------------------ Diagon's Heart Shrine (2 x 3 blocks)
def heart_flesh(base, dark, vein, seed=911):
    """Wet muscle crossed by glowing veins."""
    b, d, v = hexrgb(base), hexrgb(dark), hexrgb(vein)

    def mat(s):
        muscle = fbm(s.P * np.array([1.0, 0.35, 1.0]), 0.45, 3, seed)
        rgb = mix(b, d, (0.55 - muscle) * 2.4)
        n = fbm(s.P, 0.2, 3, seed + 3)
        line = np.clip(1 - np.abs(n - 0.5) * 17.0, 0, 1)
        return mix(rgb, v, line), line * 0.9
    return mat


def mossy(stone, dark, moss, level=14.0, seed=921):
    """Dark stone with moss gathering low down and on top faces."""
    st, dk, mo = hexrgb(stone), hexrgb(dark), hexrgb(moss)

    def mat(s):
        n = fbm(s.P, 0.3, 4, seed)
        rgb = mix(st, dk, (0.5 - n) * 2.2) * (1 + 0.16 * (vnoise(s.P * 1.3, seed + 2) - 0.5))[:, None]
        bias = 0.1 * (s.n[1] > 0) + 0.06 * np.clip((level - s.P[:, 1]) / level, 0, 1)
        patch = np.clip((fbm(s.P, 0.17, 3, seed + 7) + bias - 0.6) * 9.0, 0, 1)
        green = mo * (0.75 + 0.6 * vnoise(s.P * 1.7, seed + 11))[:, None]
        return mix(rgb, green, patch), np.zeros(len(s.P))
    return mat


# corner of the shrine each claw rises from
SHRINE_CLAWS = ((1, -1), (-1, -1), (1, 1), (-1, 1))


def heart_shrine():
    m = Model("heart_shrine", 256, 256)
    stone = mossy("3b3a42", "1b1a20", "3f6b2f")
    stone_d = mossy("2a2930", "121116", "335a28", seed=931)
    spike = skin("4b4450", "221e27", "77707c", 0.5, 941)
    tip = skin("b8ad98", "6e6452", "ddd5c2", 0.6, 942)
    flesh = heart_flesh("8c1220", "3a060c", "ff3a2a")
    flesh_d = heart_flesh("6a0d18", "2a0408", "e0261c", seed=951)
    tube = skin("5a1a30", "2e0a18", "8a3450", 0.6, 952)
    red = glow("ff1f14", "ff8a60")
    m.bone("plinth", (0, 0, 0))
    m.bone("heart", (0, 30, 0))
    for i, (sx, sz) in enumerate(SHRINE_CLAWS):
        m.bone(f"claw_{i}", (sx * 11.5, 13, sz * 11.5))
        m.bone(f"claw_{i}_b", (sx * 14.0, 27, sz * 14.0), f"claw_{i}")
    # stepped octagonal plinth with a raised socket under the heart
    octa(m, "plinth", 0.0, 3.0, 16.0, 5.0, stone_d)
    octa(m, "plinth", 3.0, 3.0, 13.5, 4.5, stone)
    octa(m, "plinth", 6.0, 6.0, 10.0, 3.5, stone_d)
    octa(m, "plinth", 12.0, 3.0, 12.5, 4.0, stone)
    octa(m, "plinth", 15.0, 1.6, 7.0, 2.5, stone_d)
    octa(m, "plinth", 16.6, 0.5, 5.0, 2.0, red, ao=False)  # the glow pooled under the heart
    # veins running from the socket down every side
    for face in (-1, 1):
        for x, y0, y1, z in ((-4.0, 12.0, 15.0, 12.5), (-4.0, 6.0, 12.0, 10.0), (-5.4, 3.0, 6.3, 13.5),
                             (2.6, 12.0, 15.0, 12.5), (4.2, 6.0, 12.4, 10.0), (3.0, 3.0, 6.6, 13.5)):
            lo_z = z - 0.1 if face > 0 else -z - 0.35
            m.box("plinth", (x * face, y0, lo_z), (0.9, y1 - y0, 0.45), red, ao=False)
            lo_x = z - 0.1 if face > 0 else -z - 0.35
            m.box("plinth", (lo_x, y0, -x * face), (0.45, y1 - y0, 0.9), red, ao=False)
        for x, z, n in ((-4.0, 10.0, 2.6), (4.2, 10.0, 2.6), (-5.4, 13.5, 2.4), (3.0, 13.5, 2.4)):
            y = 6.0 if n > 2.5 else 3.0
            m.box("plinth", (x * face, y - 0.05, z - 0.1 if face > 0 else -z - n), (0.9, 0.35, n + 0.1), red, ao=False)
    # claw spikes: thick roots on the corners, bowing out round the heart and hooking in over it
    path = np.array([(11.5, 13.0, 5.6), (14.4, 19.0, 4.8), (15.2, 27.0, 4.2), (14.4, 34.0, 3.6), (12.0, 39.5, 3.0),
                     (8.8, 42.4, 2.4), (6.4, 41.4, 1.7), (5.4, 38.0, 0.9)])  # (reach from the middle, height, width)
    length = np.concatenate([[0.0], np.cumsum(np.hypot(*np.diff(path[:, :2], axis=0).T))])
    steps = [0.0]
    while steps[-1] < length[-1]:
        steps.append(steps[-1] + 0.45 * np.interp(steps[-1], length, path[:, 2]))
    for i, (sx, sz) in enumerate(SHRINE_CLAWS):
        for d in steps:
            r, y, w = (float(np.interp(d, length, path[:, k])) for k in range(3))
            bone = f"claw_{i}" if y < 27 and d < length[3] else f"claw_{i}_b"
            mat = tip if d > length[5] else spike
            m.box(bone, (sx * r - w / 2, y - w / 2, sz * r - w / 2), (w, w, w), mat)
        for r, w in ((14.0, 3.0), (12.6, 2.6), (11.3, 2.2), (10.1, 1.9), (9.0, 1.6), (8.0, 1.2), (7.2, 0.9)):
            y = 26.0 - (14.0 - r) * 0.22 - w / 2  # a barb reaching in to grip the flesh
            m.box(f"claw_{i}", (sx * r - w / 2, y, sz * r - w / 2), (w, w, w), spike if r > 10.5 else tip)

    def oval(y, dy, hx, hz, c, mat, x=0.0):
        """A slab with its corners cut, for something round."""
        m.box("heart", (x - hx, y, -(hz - c)), (2 * hx, dy, 2 * (hz - c)), mat)
        m.box("heart", (x - (hx - c), y, -hz), (2 * (hx - c), dy, 2 * hz), mat)

    # the heart: a blunt point leaning to one side, swelling into two rounded chambers with a cleft between
    for y, dy, hx, hz, c, x in ((16.8, 1.8, 2.0, 2.2, 0.8, 2.2), (18.6, 2.0, 4.0, 3.6, 1.4, 1.7), (20.6, 2.2, 6.0, 4.8, 1.8, 1.1),
                                (22.8, 2.4, 7.8, 6.2, 2.4, 0.6), (25.2, 2.8, 9.2, 7.4, 3.0, 0.2), (28.0, 4.0, 10.2, 8.2, 3.4, 0.0),
                                (32.0, 2.8, 9.8, 7.8, 3.2, -0.2)):
        oval(y, dy, hx, hz, c, flesh_d if y < 21 else flesh, x)
    for x, top, hx, mat in ((-4.8, 0.0, 4.8, flesh), (4.9, -1.2, 4.3, flesh_d)):
        oval(34.8, 2.2 + top * 0.5, hx, 6.8, 2.6, mat, x)
        oval(37.0 + top * 0.5, 1.6 + top * 0.4, hx - 1.0, 5.2, 2.0, mat, x)
        oval(38.6 + top * 0.9, 1.2, hx - 2.4, 3.2, 1.2, mat, x)
    # great vessels arching out of the top
    for lo, size in (((-2.2, 34.8, -2.0), (4.2, 8.4, 4.0)), ((-1.0, 42.0, -1.8), (4.4, 3.4, 3.6)),
                     ((2.4, 40.8, -1.6), (3.6, 3.6, 3.2)), ((4.4, 38.4, -1.4), (2.8, 3.4, 2.8)),
                     ((-6.4, 36.8, 0.8), (2.8, 6.4, 2.8)), ((-8.0, 42.0, 1.0), (3.0, 2.6, 2.4)),
                     ((0.2, 35.6, 2.6), (2.4, 6.2, 2.4))):
        m.box("heart", lo, size, tube)
    for x, y, z, w in ((4.8, 37.9, -1.0, 2.0), (-7.6, 44.6, 1.4, 2.0), (0.4, 41.8, 2.8, 2.0)):  # open ends glow
        m.box("heart", (x, y, z), (w, 0.5, w), red, ao=False)
    # thick veins standing proud of the front and back
    for z, dz in ((-8.6, 0.5), (8.1, 0.5)):
        for x, y, w, h in ((-3.0, 28.0, 1.0, 6.0), (-5.0, 31.0, 2.0, 1.0), (-2.0, 29.0, 4.0, 1.0),
                           (2.0, 28.0, 1.0, 2.0), (3.0, 28.0, 3.0, 1.0), (-3.0, 34.0, 1.0, 0.8)):
            m.box("heart", (x, y, z), (w, h, dz), red, ao=False)
    return m


# ------------------------------------------------------------------ Lucubra (1.2 x 1.1 blocks)
def jelly(color, dark, light, seed=961):
    """Grey-teal jelly: soft mottling with pale bubbles inside."""
    c, d, l = hexrgb(color), hexrgb(dark), hexrgb(light)

    def mat(s):
        n = fbm(s.P, 0.22, 3, seed)
        rgb = mix(c, d, (0.52 - n) * 2.0)
        bubble = np.clip((vnoise(s.P * 0.9, seed + 4) - 0.7) * 5.0, 0, 1)
        return mix(rgb, l, bubble * 0.75 + np.clip((n - 0.66) * 2.5, 0, 1)), np.zeros(len(s.P))
    return mat


LUCUBRA_LEGS = (("front", -4.2), ("hind", 5.4))
# head tentacles: bone suffix, root on the head, sideways lean per segment
LUCUBRA_TENTACLES = (("top", (0.0, 15.4, -5.6), 0.0), ("right", (3.6, 14.8, -5.4), 1.0),
                     ("left", (-3.6, 14.8, -5.4), -1.0))


def lucubra():
    m = Model("lucubra", 128, 128)
    hide = jelly("5f8f92", "3b6068", "a9d6d2")
    hide_d = jelly("46737a", "2b4a52", "7fb3b3", seed=971)
    belly = jelly("8ab5b0", "5f8b8a", "cfeae4", seed=972)
    maw = flat("1a0b10", 0.05)
    red = glow("ff2630", "ff9a80")
    m.bone("body", (0, 8, 0))
    m.bone("head", (0, 10, -5), "body")
    for side, sgn in (("right", 1), ("left", -1)):
        for end, z in LUCUBRA_LEGS:
            x = sgn * 6.4
            m.bone(f"{side}_{end}_leg", (x, 8.4, z), "body")
            m.bone(f"{side}_{end}_shin", (x, 4.6, z), f"{side}_{end}_leg")
            m.bone(f"{side}_{end}_foot", (x, 1.4, z), f"{side}_{end}_shin")
    for name, (x, y, z), _ in LUCUBRA_TENTACLES:
        m.bone(f"tentacle_{name}", (x, y, z), "head")
        m.bone(f"tentacle_{name}_b", (x + 1.6 * np.sign(x), y + 0.8, z - 5.2), f"tentacle_{name}")
    # a rounded sagging body: stacked octagonal slabs
    for y, dy, h, c in ((5.4, 1.4, 4.6, 2.0), (6.8, 2.0, 6.0, 2.4), (8.8, 3.6, 6.8, 2.8),
                        (12.4, 1.8, 5.8, 2.6), (14.2, 1.2, 4.0, 1.8)):
        mat = belly if y < 6 else hide
        m.box("body", (-h, y, -(h - c) + 1.4), (2 * h, dy, 2 * (h - c) + 1.0), mat)
        m.box("body", (-(h - c), y, -h + 1.4), (2 * (h - c), dy, 2 * h + 1.0), mat)
    m.box("body", (-3.0, 8.0, 8.0), (6.0, 4.6, 2.0), hide_d)  # rump
    for x, y, z, w in ((-4.2, 14.6, 0.4, 2.8), (1.6, 14.8, 3.6, 3.2), (-0.8, 15.2, -2.4, 2.2), (4.6, 12.8, -0.6, 2.2),
                       (-5.6, 12.4, 4.0, 2.4), (-2.4, 13.8, 6.4, 2.2)):  # soft swellings
        m.box("body", (x, y, z), (w, 1.6, w), hide)
        m.box("body", (x + 0.5, y + 1.6, z + 0.5), (w - 1.0, 0.6, w - 1.0), belly)
    # head: a blunt dome ending in a flat face
    m.box("head", (-5.0, 6.6, -10.0), (10.0, 8.0, 6.0), hide)
    m.box("head", (-4.0, 5.8, -9.6), (8.0, 9.8, 5.4), hide)
    m.box("head", (-5.8, 7.8, -9.0), (11.6, 5.6, 4.4), hide_d)
    # the face: a ring of red tooth marks pointing in at a small dark mouth
    cx, cy = 0.0, 10.6
    m.box("head", (cx - 1.5, cy - 1.5, -10.25), (3.0, 3.0, 0.3), maw, ao=False)
    for i in range(10):
        a = 2 * np.pi * (i + 0.5) / 10
        ux, uy = np.sin(a), np.cos(a)
        for r, w, depth in ((3.55, 1.35, 0.5), (2.75, 0.9, 0.65), (2.1, 0.5, 0.8)):
            m.box("head", (cx + r * ux - w / 2, cy + r * uy - w / 2, -10.0 - depth), (w, w, depth), red, ao=False)
    # short head tentacles that rear up and curl forward past the face, red at the tips
    for name, (x, y, z), lean in LUCUBRA_TENTACLES:
        bone, far = f"tentacle_{name}", f"tentacle_{name}_b"
        for dx, dy, dz, w in ((0.0, -0.2, 0.0, 2.5), (0.5, 0.5, -1.7, 2.2), (1.1, 0.9, -3.4, 2.0), (1.6, 0.8, -5.0, 1.8)):
            m.box(bone, (x + lean * dx - w / 2, y + dy - w / 2, z + dz - w / 2), (w, w, w), hide_d)
        for dx, dy, dz, w in ((2.1, 0.2, -6.4, 1.6), (2.4, -0.9, -7.4, 1.4), (2.5, -2.2, -7.7, 1.2)):
            m.box(far, (x + lean * dx - w / 2, y + dy - w / 2, z + dz - w / 2), (w, w, w), hide)
        m.box(far, (x + lean * 2.5 - 0.5, y - 3.8, z - 8.15), (1.0, 1.0, 0.9), red, ao=False)
    # four soft legs with broad splayed feet
    for side, sgn in (("right", 1), ("left", -1)):
        for end, z in LUCUBRA_LEGS:
            x = sgn * 6.4
            leg, shin, foot = (f"{side}_{end}_{n}" for n in ("leg", "shin", "foot"))
            m.box(leg, (x - 1.9, 4.2, z - 2.0), (3.8, 5.0, 4.0), hide)
            m.box(shin, (x - 1.5, 1.1, z - 1.6), (3.0, 4.0, 3.2), hide_d)
            m.box(foot, (x - 2.2, 0.0, z - 2.9), (4.4, 1.6, 5.0), hide)
            for tx in (-1.9, -0.45, 1.0):
                m.box(foot, (x + tx, 0.0, z - 3.9), (0.9, 0.9, 1.1), hide_d)
    return m


# ------------------------------------------------------------------ Esoterica (a player-sized cultist)
def gilt(seed=981):
    """Gold thread that catches the light even in the dark."""
    gold = metal("d4a52a", 1.2, seed)

    def mat(s):
        rgb, _ = gold(s)
        return rgb, np.full(len(s.P), 0.45)
    return mat


def esoterica():
    m = Model("esoterica", 256, 256)
    black = skin("1b171f", "0c0a0f", "2e2834", 0.45, 982)
    black_l = skin("29232f", "17131c", "3f3748", 0.45, 983)
    red = skin("8e1519", "57090d", "b32a2a", 0.4, 984)
    void = flat("020103", 0.0)
    steel = metal("555a66", 0.9, 985)
    skin_h = skin("b98d6e", "8c6650", "d6ae8c", 0.5, 986)
    gold = gilt()
    hex_red = glow("e0101c", "ff7060")
    for b, piv, par in (("pelvis", (0, 14, 0), "root"), ("body", (0, 14, 0), "pelvis"), ("head", (0, 25, 0), "body"),
                        ("right_arm", (5.6, 23.6, 0), "body"), ("left_arm", (-5.6, 23.6, 0), "body"),
                        ("right_forearm", (5.6, 17.6, 0), "right_arm"),
                        ("left_forearm", (-5.6, 17.6, 0), "left_arm"),
                        ("right_leg", (2.1, 14, 0), "pelvis"), ("left_leg", (-2.1, 14, 0), "pelvis"),
                        ("right_shin", (2.1, 7.4, 0), "right_leg"), ("left_shin", (-2.1, 7.4, 0), "left_leg"),
                        ("right_foot", (2.1, 2.2, 0), "right_shin"), ("left_foot", (-2.1, 2.2, 0), "left_shin"),
                        ("robe_front", (0, 14.4, -2.8), "pelvis"), ("robe_back", (0, 14.4, 2.8), "pelvis"),
                        ("dagger", (5.6, 11.4, 0), "right_forearm"),
                        ("charge", (-5.6, 10.0, -1.0), "left_forearm")):
        m.bone(b, piv, par)
    # legs, mostly hidden under the robe
    m.sym("right_leg", "left_leg", (0.3, 7.2, -1.8), (3.6, 7.0, 3.6), black)
    m.sym("right_shin", "left_shin", (0.4, 2.0, -1.7), (3.4, 5.6, 3.4), black)
    m.sym("right_foot", "left_foot", (0.2, 0.0, -2.8), (3.8, 2.2, 5.2), black_l)
    # robe skirts: split front and back panels on hinges, red lining, gold hem and centre stripe
    for bone, z in (("robe_front", -3.1), ("robe_back", 2.3)):
        front = z < 0
        m.box(bone, (-4.9, 3.6, z), (9.8, 10.8, 0.8), black)
        m.box(bone, (-5.2, 2.9, z - 0.05), (10.4, 1.2, 0.9), red)
        m.box(bone, (-5.3, 4.1, z - 0.1), (10.6, 0.55, 1.0), gold, ao=False)
        face = z - 0.2 if front else z + 0.75
        m.box(bone, (-1.5, 4.6, face), (3.0, 9.8, 0.25), red, ao=False)
        for x in (-1.9, 1.45):
            m.box(bone, (x, 4.6, face - 0.05), (0.45, 9.8, 0.35), gold, ao=False)
    # side panels hang from the hips so the skirt has no gap
    for b, x in (("right_leg", 4.0), ("left_leg", -4.9)):
        m.box(b, (x, 5.0, -2.4), (0.9, 9.2, 4.8), black)
        m.box(b, (x - 0.05, 5.0, -2.45), (1.0, 0.55, 4.9), gold, ao=False)
    # torso: black robe, a red stole, gold clasps and belt
    m.box("body", (-4.2, 14.0, -2.5), (8.4, 10.6, 5.0), black)
    m.box("body", (-4.7, 13.4, -3.0), (9.4, 2.0, 6.0), red)  # sash
    m.box("body", (-4.8, 15.2, -3.1), (9.6, 0.5, 6.2), gold, ao=False)
    for x in (-3.1, 1.3):
        m.box("body", (x, 15.7, -2.95), (1.8, 8.9, 0.55), red)
        m.box("body", (x + (-0.4 if x < 0 else 1.8), 15.7, -3.0), (0.4, 8.9, 0.55), gold, ao=False)
    # the sigil on the chest: a red eye in a gold diamond
    for w, h, y in ((0.8, 0.7, 22.0), (2.0, 0.7, 21.3), (3.0, 0.8, 20.5), (2.0, 0.7, 19.8), (0.8, 0.7, 19.1)):
        m.box("body", (-w / 2, y, -2.85), (w, h, 0.4), gold, ao=False)
    m.box("body", (-0.6, 20.45, -3.0), (1.2, 0.9, 0.3), hex_red, ao=False)
    # shoulder mantle
    m.box("body", (-5.4, 23.0, -3.3), (10.8, 2.4, 6.6), red)
    m.box("body", (-5.5, 22.7, -3.4), (11.0, 0.5, 6.8), gold, ao=False)
    # head: deep hood with nothing but darkness inside
    m.box("head", (-3.0, 25.0, -1.9), (6.0, 6.6, 4.9), void, ao=False)
    m.box("head", (-4.3, 30.8, -4.2), (8.6, 1.9, 8.2), black_l)  # crown of the hood
    m.box("head", (-3.0, 32.5, -2.4), (6.0, 1.1, 6.0), black_l)
    m.box("head", (-2.0, 32.0, 2.6), (4.0, 1.2, 2.6), black)  # the peak falling back
    m.box("head", (-4.3, 24.6, -3.8), (1.5, 6.4, 7.8), black_l)
    m.box("head", (2.8, 24.6, -3.8), (1.5, 6.4, 7.8), black_l)
    m.box("head", (-4.0, 24.6, 2.6), (8.0, 6.4, 1.6), black)
    m.box("head", (-4.35, 30.7, -4.45), (8.7, 0.6, 0.55), gold, ao=False)  # gold edge of the opening
    for x in (-4.35, 2.75):
        m.box("head", (x, 25.0, -4.05), (1.6, 0.5, 0.45), gold, ao=False)
        m.box("head", (x + (0.0 if x > 0 else 1.05), 25.0, -4.1), (0.55, 6.2, 0.5), gold, ao=False)
    m.box("head", (-0.3, 33.55, -2.6), (0.6, 0.4, 5.0), gold, ao=False)
    m.box("head", (-2.4, 31.6, -5.0), (4.8, 1.3, 1.2), black_l)  # the brim peaking over the face
    m.box("head", (-0.9, 31.2, -5.8), (1.8, 1.2, 1.4), black_l)
    m.box("head", (-0.45, 30.6, -6.0), (0.9, 0.7, 0.6), gold, ao=False)
    for x in (-4.9, 3.9):  # the hood widens onto the shoulders
        m.box("head", (x, 24.4, -2.8), (1.0, 3.6, 6.2), black_l)
    # sleeves widening to a red cuff with a gold edge, bare hands
    for b, fb, sgn in (("right_arm", "right_forearm", 1), ("left_arm", "left_forearm", -1)):
        ax = 4.2 if sgn > 0 else -7.4
        m.box(b, (ax, 17.2, -1.7), (3.2, 7.2, 3.4), black)
        m.box(fb, (ax - 0.3, 14.4, -2.1), (3.8, 3.8, 4.2), black)
        m.box(fb, (ax - 0.6, 12.2, -2.5), (4.4, 2.6, 5.0), red)
        m.box(fb, (ax - 0.7, 12.0, -2.6), (4.6, 0.5, 5.2), gold, ao=False)
        m.box(fb, (ax + 0.4, 10.2, -1.2), (2.4, 2.0, 2.4), skin_h)
    # a wavy ritual dagger in the right fist, its edge lit red
    m.box("dagger", (5.1, 10.7, -1.4), (1.0, 1.0, 3.4), black_l)
    m.box("dagger", (4.9, 10.5, 1.9), (1.4, 1.4, 0.9), gold, ao=False)
    m.box("dagger", (3.9, 10.6, -2.1), (3.4, 1.2, 0.8), gold, ao=False)
    for z, dy in ((-4.6, 0.0), (-6.8, 0.5), (-9.0, 0.0)):
        m.box("dagger", (5.25, 10.5 + dy, z), (0.7, 1.5, 2.5), steel)
        m.box("dagger", (5.3, 10.3 + dy, z), (0.6, 0.3, 2.5), hex_red, ao=False)
    m.box("dagger", (5.3, 10.8, -10.4), (0.6, 0.9, 1.5), steel)
    # the energy gathered in the left hand (scaled away except while casting)
    m.box("charge", (-6.8, 7.8, -2.2), (2.4, 2.4, 2.4), hex_red, ao=False)
    m.box("charge", (-7.3, 8.5, -1.5), (3.4, 1.0, 1.0), hex_red, ao=False)
    m.box("charge", (-6.1, 7.3, -1.5), (1.0, 3.4, 1.0), hex_red, ao=False)
    m.box("charge", (-6.1, 8.5, -2.7), (1.0, 1.0, 3.4), hex_red, ao=False)
    return m


# ------------------------------------------------------------------ Diagon's tentacle (1.6 wide, about 8.5 blocks tall)
# The same file gives the game its hit boxes, so the model's joints and clips are built from it.
TENTACLE_ARC = json.loads((Path(__file__).resolve().parents[2]
                           / "common/src/main/resources/data/bentenmod/diagon_tentacle/arc.json").read_text())
TENTACLE_SEGMENT = TENTACLE_ARC["segment_px"]
TENTACLE_BASE = TENTACLE_ARC["base_px"]
# thickness at each of the nine joints
TENTACLE_GIRTH = (25.0, 20.5, 17.0, 14.6, 12.6, 11.0, 9.4, 7.8, 6.4)


def octo_hide(girth_at, seed=1201):
    """Mottled green with darker blotches, fading to a pale underside on the front (-Z)."""
    green, dark, light, belly = map(hexrgb, ("3f8236", "1d4a22", "70ae4c", "a9bd7c"))

    def mat(s):
        n = fbm(s.P, 0.16, 4, seed)
        rgb = mix(green, dark, (0.52 - n) * 2.4)
        rgb = mix(rgb, light, (n - 0.6) * 2.6)
        spots = np.clip((fbm(s.P, 0.38, 2, seed + 5) - 0.63) * 9.0, 0, 1)
        rgb = mix(rgb, dark * 0.8, spots * 0.8)
        under = np.clip((-s.P[:, 2] / np.maximum(girth_at(s.P[:, 1]) / 2, 0.1) - 0.45) * 3.0, 0, 1)
        rgb = mix(rgb, belly * (0.85 + 0.3 * vnoise(s.P * 0.9, seed + 9))[:, None], under)
        return rgb * (1 + 0.1 * (vnoise(s.P * 1.8, seed + 3) - 0.5))[:, None], np.zeros(len(s.P))
    return mat


def diagon_tentacle():
    m = Model("diagon_tentacle", 256, 256)
    m.palette = True
    seg, base = TENTACLE_SEGMENT, TENTACLE_BASE
    joints = [base + i * seg for i in range(9)]
    top = joints[-1]

    def girth(y):
        return np.interp(y, joints, TENTACLE_GIRTH)

    hide = octo_hide(girth)
    pale = skin("dccf9e", "a89766", "f4ecc8", 0.7, 1211)
    cup = skin("7e4a4a", "4a2b2b", "a86e66", 0.8, 1212)
    armour = skin("4a3a22", "22170b", "7a5e36", 0.45, 1213)
    horn = skin("3a3128", "17110c", "6a5a44", 0.6, 1214)
    ivory = skin("cfc29a", "8a7c58", "eee6c8", 0.6, 1216)
    rubble = mossy("45444e", "1e1d24", "2f4f2c", level=8.0, seed=1215)
    venom = glow("9dff3a", "eeffc4")

    m.bone("base", (0, 0, 0))
    for i in range(8):
        m.bone(f"seg_{i}", (0, joints[i], 0), f"seg_{i - 1}" if i else "root")
    m.bone("tip", (0, top, 0), "seg_7")

    def dull(bone, lo, size, mat, **kw):
        m.box(bone, lo, size, mat, glowmask=False, **kw)

    def ring(bone, y, dy, h):
        """A nearly round slice: three crossed boxes."""
        for hx, hz in ((h, h * 0.46), (h * 0.46, h), (h * 0.8, h * 0.8)):
            dull(bone, (-hx, y, -hz), (2 * hx, dy, 2 * hz), hide)

    def bone_at(y):
        return f"seg_{int(min(7, max(0, (y - base) // seg)))}"

    # the floor it broke through: a fleshy collar ringed with heaved-up slabs
    ring("base", 0.0, 4.0, 14.0)
    ring("base", 4.0, 7.0, 13.0)
    for k in range(14):
        a = 2 * np.pi * k / 14 + 0.2 * np.sin(k * 5.0)
        r = 16.0 + 2.4 * np.sin(k * 2.3)
        w, h = 5.0 + 2.0 * np.sin(k * 3.7), 2.6 + 3.4 * abs(np.sin(k * 1.9))
        x, z = r * np.cos(a), r * np.sin(a)
        dull("base", (x - w / 2, 0.0, z - w / 2), (w, h, w), rubble)
        if k % 2:
            dull("base", (x - w / 4, h - 0.4, z - w / 4), (w / 2 + 0.6, 1.6, w / 2 + 0.6), rubble)
    for i in range(8):
        step = seg / 3
        for k, fold in enumerate((0.55, -0.1, -0.35)):  # each segment swells like a muscle
            y = joints[i] + k * step
            h = float(girth(y + step / 2)) / 2 + fold * (1 - i / 11)
            skirt = 2.0 if k == 0 else 0.0  # fills the gap that opens on the outside of a bend
            ring(f"seg_{i}", y - skirt, step + skirt, h - (0.2 if skirt else 0.0))
        # ridge plates down the back, each with a swept-back thorn
        h = float(girth(joints[i] + seg * 0.5)) / 2
        w = h * 0.8
        dull(f"seg_{i}", (-w / 2, joints[i] + seg * 0.2, h - 0.4), (w, seg * 0.55, 1.3), armour)
        if i < 7:
            dull(f"seg_{i}", (-w * 0.22, joints[i] + seg * 0.55, h + 0.5), (w * 0.44, seg * 0.3, 1.4), horn)
            dull(f"seg_{i}", (-0.6, joints[i] + seg * 0.75, h + 1.5), (1.2, seg * 0.28, 1.1), ivory)
    # two staggered rows of round suckers up the underside
    for side, start in ((-1, 0.0), (1, 0.5)):
        y = base + 1.0
        first = True
        while True:
            h = float(girth(y)) / 2
            size = max(1.6, h * 0.6)
            if first:
                y += start * size * 1.25
                first = False
            if y + size > top - 1:
                break
            x, mid = side * h * 0.37, y + size / 2
            front = float(girth(y)) / 2
            bone = bone_at(mid)
            depth = front * 0.3 + 1.0
            for sx, sy in ((size, size * 0.6), (size * 0.6, size)):
                dull(bone, (x - sx / 2, mid - sy / 2, -front - 1.0), (sx, sy, depth), pale)
            dull(bone, (x - size * 0.22, mid - size * 0.22, -front - 1.25), (size * 0.44, size * 0.44, 0.3), cup, ao=False)
            y += size * 1.25
    # the claw: a black sickle curling forward, lit along its inner edge to a burning point
    path = ((0.0, -1.0, 0.0, 7.4), (0.0, 2.8, -0.2, 6.4), (0.0, 6.6, -1.0, 5.4), (0.0, 10.0, -2.6, 4.4),
            (0.0, 12.4, -5.2, 3.5), (0.0, 13.0, -8.2, 2.8), (0.0, 11.8, -10.8, 2.1), (0.0, 9.4, -12.4, 1.5))
    for k, ((_, y0, z0, w0), (_, y1, z1, w1)) in enumerate(zip(path, path[1:])):
        for t in (0.0, 0.5):
            y, z, w = y0 + (y1 - y0) * t, z0 + (z1 - z0) * t, w0 + (w1 - w0) * t
            if k < 6:
                dull("tip", (-w * 0.36, top + y - w / 2, z - w / 2), (w * 0.72, w, w), horn)
            else:
                m.box("tip", (-w / 2, top + y - w / 2, z - w / 2), (w, w, w), venom, ao=False)
            if 1 <= k < 6:
                m.box("tip", (-0.4, top + y - w / 2 - 0.55, z - w / 2 - 0.55), (0.8, w * 0.6, w * 0.6), venom, ao=False)
    _, y, z, w = path[-1]
    m.box("tip", (-0.5, top + y - 1.6, z - 0.5), (1.0, 1.4, 1.0), venom, ao=False)
    # two shorter talons splayed to the sides
    for side in (-1, 1):
        for x, y, z, w in ((3.2, 0.6, -0.4, 2.6), (4.8, 2.4, -1.0, 2.1), (5.9, 4.6, -2.2, 1.6), (6.0, 6.6, -3.8, 1.1)):
            dull("tip", (side * x - w / 2, top + y, z - w / 2), (w, w, w), horn)
        m.box("tip", (side * 5.8 - 0.4, top + 7.3, -5.0), (0.8, 0.8, 0.9), venom, ao=False)
    # a sickly light gathering under the claws
    for x, z in ((-3.4, -2.6), (2.4, -3.0), (-0.5, 3.2)):
        m.box("tip", (x, top - 0.4, z), (1.0, 2.6, 1.0), venom, ao=False)
    return m


# ------------------------------------------------------------------ Diagon himself
# Two models that read as one creature with diagon_tentacle: the colossus (16 blocks tall, rooted) and the
# serpent he shrinks into (5 blocks). The colossus also carries a copy of the serpent ("core_" bones), hidden
# until the phase change, so the serpent can climb out of him before the game swaps the models.
def _bump(t):
    return np.sin(np.pi * np.clip(t, 0, 1))


def diagon_hide(seed=1201, scale=1.0, belly_at=None):
    """The tentacle's mottled green; belly_at(y) is the Z of the pale front, or None for green all round."""
    green, dark, light, belly = map(hexrgb, ("3f8236", "1d4a22", "70ae4c", "a9bd7c"))

    def mat(s):
        n = fbm(s.P, 0.16 * scale, 4, seed)
        rgb = mix(green, dark, (0.52 - n) * 2.4)
        rgb = mix(rgb, light, (n - 0.6) * 2.6)
        spots = np.clip((fbm(s.P, 0.38 * scale, 2, seed + 5) - 0.63) * 9.0, 0, 1)
        rgb = mix(rgb, dark * 0.8, spots * 0.8)
        if belly_at is not None:
            front = belly_at(s.P[:, 1])
            under = np.clip((-s.P[:, 2] - front * 0.72) / (front * 0.18), 0, 1) * np.clip(
                (front * 0.75 - np.abs(s.P[:, 0])) / (front * 0.15), 0, 1)
            fold = 1 - 0.22 * (np.abs((s.P[:, 1] * scale * 0.22) % 1 - 0.5) < 0.09)
            rgb = mix(rgb, belly * (fold * (0.85 + 0.3 * vnoise(s.P * 0.9 * scale, seed + 9)))[:, None], under)
        return rgb * (1 + 0.1 * (vnoise(s.P * 1.8 * scale, seed + 3) - 0.5))[:, None], np.zeros(len(s.P))
    return mat


def diagon_mats(scale):
    """scale: how fine the grain is per model unit (the colossus uses a coarse one)."""
    return {"pale": skin("dccf9e", "a89766", "f4ecc8", 0.7 * scale, 1211),
            "cup": skin("7e4a4a", "4a2b2b", "a86e66", 0.8 * scale, 1212),
            "armour": skin("5a4424", "2c1d0d", "8a6b3a", 0.45 * scale, 1213),
            "rim": skin("352612", "170f06", "55401f", 0.6 * scale, 1217),
            "horn": skin("43352a", "1c140e", "705a44", 0.6 * scale, 1214),
            "ivory": skin("cfc29a", "8a7c58", "eee6c8", 0.6 * scale, 1216),
            "maw": skin("3a1216", "1a0608", "5c2024", 0.6 * scale, 1218),
            "eye": glow("ff1f10", "ffd2a0"),
            "crack": glow("ff3a12", "ffc860")}


class Sculpt:
    """Rounded, stepped shapes out of boxes on one model; prefix goes in front of every bone name."""

    def __init__(self, m, prefix=""):
        self.m, self.p = m, prefix

    def bone(self, name, pivot, parent):
        return self.m.bone(self.p + name, tuple(pivot), parent if parent == "root" else self.p + parent)

    def box(self, bone, lo, size, mat, **kw):
        kw.setdefault("glowmask", False)
        return self.m.box(self.p + bone, lo, size, mat, **kw)

    def centred(self, bone, centre, size, mat, **kw):
        return self.box(bone, tuple(c - s / 2 for c, s in zip(centre, size)), size, mat, **kw)

    def ring(self, bone, cx, cz, y, dy, hx, hz, mat, **kw):
        """A slice with a rounded outline; the boxes' tops are a hair apart so they don't flicker."""
        for i, (a, b) in enumerate(((1.0, 0.55), (0.62, 1.0), (0.86, 0.84))):
            self.box(bone, (cx - hx * a, y + 0.07 * i, cz - hz * b), (2 * hx * a, dy - 0.12 * i, 2 * hz * b),
                     mat, **kw)

    def tube(self, bone, p0, p1, g0, g1, mat, step=0.66, **kw):
        """A tapering limb from p0 to p1, g0 and g1 thick."""
        p0, p1 = np.array(p0, float), np.array(p1, float)
        d = p1 - p0
        a = int(np.argmax(np.abs(d)))
        b, c = [i for i in range(3) if i != a]
        n = max(1, int(np.ceil(abs(d[a]) / (max(2.6, (g0 + g1) / 2) * step))))
        for k in range(n):
            t = (k + 0.5) / n
            mid, w = p0 + d * t, g0 + (g1 - g0) * t
            for i, (wb, wc) in enumerate(((1.0, 0.66), (0.66, 1.0))):
                size = [0.0, 0.0, 0.0]
                size[a], size[b], size[c] = abs(d[a]) / n + 0.3 - 0.25 * i, w * wb, w * wc
                self.centred(bone, mid, size, mat, **kw)

    def chain(self, names, joints, girths, mat, parent, **kw):
        """One bone and tube per link."""
        for i, name in enumerate(names):
            self.bone(name, joints[i], parent if i == 0 else names[i - 1])
            self.tube(name, joints[i], joints[i + 1], girths[i], girths[i + 1], mat, **kw)

    def suckers(self, bone, p0, p1, g0, g1, mats, every=0.95, size=0.5):
        """A row of round suckers up the front (-Z) of a link."""
        p0, p1 = np.array(p0, float), np.array(p1, float)
        length = float(np.linalg.norm(p1 - p0))
        n = max(1, int(length / (max(g0, g1) * size * every + 0.1)))
        for k in range(n):
            t = (k + 0.5) / n
            mid, w = p0 + (p1 - p0) * t, g0 + (g1 - g0) * t
            r = w * size
            z = mid[2] - w / 2 - 0.45
            self.centred(bone, (mid[0], mid[1], z), (r, r * 0.85, w * 0.16 + 0.6), mats["pale"])
            self.centred(bone, (mid[0], mid[1], z - w * 0.09 - 0.35), (r * 0.42, r * 0.42, 0.3), mats["cup"], ao=False)

    def crack(self, bone, points, width, depth, mat):
        """A jagged glowing seam through the points."""
        for (p0, p1) in zip(points, points[1:]):
            p0, p1 = np.array(p0, float), np.array(p1, float)
            n = max(1, int(np.ceil(np.linalg.norm(p1 - p0) / (width * 0.9))))
            for k in range(n):
                self.centred(bone, p0 + (p1 - p0) * (k + 0.5) / n, (width, width, depth), mat, ao=False,
                             glowmask=True)


# ---------------------------------------------- the serpent: about 5 blocks tall on three tentacles
# (radius, height) along each leg, and how thick it is there
SERPENT_LEG = ((3.0, 31.0), (11.0, 28.0), (17.5, 18.0), (23.0, 7.0), (33.0, 4.2), (40.0, 8.5))
SERPENT_LEG_GIRTH = (14.0, 13.0, 11.5, 9.5, 7.0, 3.5)
SERPENT_LEG_ANGLES = (55.0, -55.0, 180.0)  # from the front, towards his right
SERPENT_SPINE = ((0, 30, 1), (0, 36, -2), (0, 42, -2.5), (0, 48, 0), (0, 54, 2.5), (0, 59.5, 1), (0, 65, -3))
SERPENT_SPINE_HALF = ((9.0, 7.0), (8.0, 6.2), (8.2, 6.4), (10.4, 7.4), (11.6, 8.0), (7.4, 6.4), (6.0, 5.4))
SERPENT_FEELERS = 5
SERPENT_FEELER_LINKS = 3
SERPENT_ARM = ((13.5, 56.0, 2.0), (20.0, 44.0, 2.0), (23.0, 32.0, -5.0))


def serpent_leg_points(k):
    a = np.radians(SERPENT_LEG_ANGLES[k])
    return [(r * np.sin(a), y, -r * np.cos(a)) for r, y in SERPENT_LEG]


def serpent_feeler_points(k):
    x = (-6.4, -3.3, 0.0, 3.3, 6.4)[k]
    drop = (20.0, 25.0, 29.0, 25.0, 20.0)[k]
    top = np.array((x, 67.5, -13.0 + abs(x) * 0.3))
    path = ((0, 0, 0), (x * 0.18, -drop * 0.38, -3.6), (x * 0.42, -drop * 0.72, -2.8), (x * 0.78, -drop, -5.4))
    return [tuple(top + p) for p in path]


def build_serpent(m, prefix="", parent="root", grain=1.0):
    s, mats = Sculpt(m, prefix), diagon_mats(grain)
    hide = diagon_hide(scale=grain)
    belly = diagon_hide(scale=grain, belly_at=lambda y: np.interp(y, [p[1] for p in SERPENT_SPINE],
                                                                  [h[1] + 1 for h in SERPENT_SPINE_HALF]))
    armour, rim, horn, ivory = mats["armour"], mats["rim"], mats["horn"], mats["ivory"]

    m.bone(prefix + "hips", (0, 31, 0), parent)
    s.ring("hips", 0, 0.5, 24, 5, 8.5, 7.0, hide)
    s.ring("hips", 0, 0.5, 29, 5, 10.0, 8.0, hide)
    s.ring("hips", 0, 0.5, 31.5, 3.0, 10.8, 8.7, armour)
    s.centred("hips", (0, 30, -8.8), (7, 7, 2.0), armour)
    s.centred("hips", (0, 30, -9.6), (3, 3, 1.0), ivory)

    for k in range(3):
        pts = serpent_leg_points(k)
        names = [f"leg{k}_{j}" for j in range(5)]
        s.chain(names, pts, SERPENT_LEG_GIRTH, hide, "hips")
        out = np.array((pts[1][0] - pts[0][0], 0, pts[1][2] - pts[0][2]))
        out /= np.linalg.norm(out)
        for j in range(1, 5):
            p0, p1, g0, g1 = np.array(pts[j]), np.array(pts[j + 1]), SERPENT_LEG_GIRTH[j], SERPENT_LEG_GIRTH[j + 1]
            side = np.array((-out[2], 0, out[0]))
            for t in (0.25, 0.75):
                mid, w = p0 + (p1 - p0) * t, g0 + (g1 - g0) * t
                for sign in (-1, 1):  # suckers along both flanks, where they can be seen
                    at = mid + side * sign * w * 0.4 - (0, w * 0.22, 0)
                    r = w * 0.34
                    s.centred(names[j], at, (r, r, r), mats["pale"])
                    s.centred(names[j], at + side * sign * r * 0.55, (r * 0.5, r * 0.5, r * 0.5), mats["cup"])
        # a greave plate on the thigh of each tentacle
        mid = (np.array(pts[1]) + np.array(pts[2])) / 2
        s.centred(names[1], mid + out * 5.4 + (0, 2.2, 0), (7.0, 7.5, 7.0), armour)
        s.centred(names[1], mid + out * 6.6 + (0, 5.0, 0), (4.0, 3.0, 4.0), rim)
        s.centred(names[1], mid + out * 9.2 + (0, 3.4, 0), (1.8, 2.6, 1.8), ivory)

    # the spine: a rearing S from the hips to the neck
    for i in range(6):
        p0, p1 = np.array(SERPENT_SPINE[i], float), np.array(SERPENT_SPINE[i + 1], float)
        h0, h1 = np.array(SERPENT_SPINE_HALF[i]), np.array(SERPENT_SPINE_HALF[i + 1])
        s.bone(f"spine_{i}", p0, f"spine_{i - 1}" if i else "hips")
        for k in range(3):
            t = (k + 0.5) / 3
            c, h = p0 + (p1 - p0) * t, h0 + (h1 - h0) * t
            dy = (p1[1] - p0[1]) / 3 + 0.5
            s.ring(f"spine_{i}", 0, c[2], c[1] - dy / 2, dy, h[0], h[1], belly)
        mid, h = (p0 + p1) / 2, (h0 + h1) / 2
        # dorsal plate and fin
        s.centred(f"spine_{i}", (0, mid[1], mid[2] + h[1]), (h[0] * 1.2, 4.6, 2.2), armour)
        s.centred(f"spine_{i}", (0, mid[1] + 1.4, mid[2] + h[1] + 1.8), (1.6, 3.2, 2.8), horn)
        s.centred(f"spine_{i}", (0, mid[1] + 3.0, mid[2] + h[1] + 3.2), (1.0, 2.2, 1.6), ivory)
        if i == 1:  # belly bands
            for y in (-1.6, 2.0):
                s.centred(f"spine_{i}", (0, mid[1] + y, mid[2] - h[1] - 0.5), (h[0] * 1.3, 2.6, 1.8), armour)
        if i in (3, 4):  # ribbed breastplate, one half each side of a glowing seam
            for side in (-1, 1):
                s.centred(f"spine_{i}", (side * h[0] * 0.5, mid[1], mid[2] - h[1] - 0.8), (h[0] * 0.82, 5.2, 2.4), armour)
                s.centred(f"spine_{i}", (side * h[0] * 0.5, mid[1] + 2.5, mid[2] - h[1] - 1.5), (h[0] * 0.9, 1.1, 2.0), rim)
                s.centred(f"spine_{i}", (side * h[0] * 0.9, mid[1], mid[2] - h[1] * 0.5), (3.6, 5.2, h[1] * 0.9), armour)
            s.crack(f"spine_{i}", [(0.3, mid[1] - 2.8, mid[2] - h[1] - 0.9), (-0.4, mid[1], mid[2] - h[1] - 0.9),
                                   (0.3, mid[1] + 2.8, mid[2] - h[1] - 0.9)], 0.8, 0.6, mats["crack"])

    # arms with three long claws
    for side, name in ((1, "right"), (-1, "left")):
        sh, el, wr = (np.array((side * x, y, z)) for x, y, z in SERPENT_ARM)
        s.bone(f"{name}_arm", (side * 10.5, 56.5, 2.0), "spine_4")
        s.tube(f"{name}_arm", (side * 10.0, 57.0, 2.0), sh, 7.5, 7.5, hide)
        s.tube(f"{name}_arm", sh, el, 7.4, 5.8, hide)
        for y, w, h, mat in ((57.0, 10.5, 4.0, armour), (60.2, 8.0, 3.0, armour), (54.6, 11.2, 1.4, rim)):
            s.centred(f"{name}_arm", (sh[0] + side * 0.6, y, sh[2]), (w, h, w * 0.9), mat)
        s.centred(f"{name}_arm", (sh[0] + side * 3.6, 63.0, sh[2]), (2.2, 3.6, 2.2), horn)
        s.centred(f"{name}_arm", (sh[0] + side * 4.6, 65.4, sh[2]), (1.3, 2.0, 1.3), ivory)
        s.bone(f"{name}_forearm", el, f"{name}_arm")
        s.tube(f"{name}_forearm", el, wr, 6.2, 5.0, hide)
        s.tube(f"{name}_forearm", el + (wr - el) * 0.35, el + (wr - el) * 0.9, 7.4, 6.6, armour)
        s.centred(f"{name}_forearm", el + (side * 1.6, 0, 3.0), (1.8, 1.8, 3.6), ivory)
        s.bone(f"{name}_hand", wr, f"{name}_forearm")
        s.centred(f"{name}_hand", wr + (side * 0.4, -2.0, -0.8), (6.0, 4.6, 5.0), hide)
        for k, dx in enumerate((-2.3, 0.0, 2.3)):
            p = wr + (side * (0.4 + dx), -3.4, -2.0)
            q = p + (dx * 0.35 * side, -4.0, -2.2)
            r = q + (0, -3.2, 0.8 - 0.3 * (k == 1))
            s.tube(f"{name}_hand", p, q, 2.2, 1.6, horn)
            s.tube(f"{name}_hand", q, r, 1.5, 0.7, ivory)
        s.tube(f"{name}_hand", wr + (-side * 2.8, -1.6, -0.6), wr + (-side * 4.4, -5.0, -3.6), 2.2, 0.9, horn)

    # head: the same face as the colossus
    s.bone("head", (0, 65, -3), "spine_5")
    for y, dy, hx, hz, cz in ((62.0, 3.0, 8.0, 7.6, -5.0), (65.0, 3.5, 10.4, 9.0, -4.6), (68.5, 3.5, 11.2, 9.6, -4.0),
                              (72.0, 3.5, 10.8, 9.6, -3.0), (75.5, 3.0, 9.4, 8.8, -1.8), (78.5, 2.4, 7.2, 7.2, -0.6),
                              (80.9, 1.8, 4.4, 4.6, 0.4)):
        s.ring("head", 0, cz, y, dy, hx, hz, hide)
    s.bone("mantle", (0, 74, 3), "head")
    for y, dy, hx, hz, cz in ((68.0, 4.0, 6.5, 4.0, 6.0), (72.0, 4.5, 8.0, 5.6, 6.4), (76.5, 4.0, 6.6, 5.0, 6.0),
                              (80.5, 2.6, 4.0, 3.4, 5.2)):
        s.ring("mantle", 0, cz, y, dy, hx, hz, hide)
    # crown armour with a crest, and the brow plate that shades the eyes
    for y, dy, hx, hz, cz in ((76.6, 2.2, 9.6, 8.8, -1.6), (78.8, 2.4, 7.8, 7.6, -0.6), (81.2, 2.0, 5.0, 5.2, 0.4)):
        s.ring("head", 0, cz, y, dy, hx, hz, armour)
    for z, h in ((-6.0, 2.6), (-2.0, 3.6), (2.0, 3.0), (5.6, 2.0)):
        s.centred("head", (0, 83.0 + h / 2 - 0.4, z), (1.8, h, 2.6), horn)
        s.centred("head", (0, 83.0 + h - 0.2, z + 0.5), (1.0, 1.2, 1.2), ivory)
    s.centred("head", (0, 76.2, -12.6), (7.0, 2.4, 2.4), armour)
    for side in (-1, 1):
        s.centred("head", (side * 6.4, 77.2, -12.0), (7.0, 2.2, 2.8), armour)
        s.centred("head", (side * 8.8, 78.4, -11.2), (3.6, 1.8, 2.4), rim)
    s.centred("head", (0, 72.0, -13.4), (2.2, 6.0, 1.6), armour)
    for side, name in ((1, "r"), (-1, "l")):
        x = side * 4.9
        s.centred("head", (x, 72.6, -13.2), (6.2, 4.6, 1.4), rim)
        m.box(prefix + "head", (x - 2.5, 70.8, -14.6), (5.0, 3.2, 1.0), mats["eye"], ao=False)
        s.bone(f"eyelid_{name}", (x, 74.8, -13.8), "head")
        s.centred(f"eyelid_{name}", (x, 74.8, -14.4), (5.8, 1.8, 1.4), armour)
        s.centred(f"eyelid_{name}", (x - side * 2.0, 73.9, -14.6), (1.8, 1.0, 1.0), armour)
        s.bone(f"hook_{name}", (side * 8.0, 64.0, -11.5), "head")
        hook = ((7.6, 63.5, -11.5), (12.6, 67.5, -13.6), (14.4, 73.5, -14.0), (13.4, 79.5, -13.6),
                (10.4, 84.5, -14.2), (6.8, 86.6, -16.6), (5.4, 84.4, -18.6))
        girth = (4.6, 4.4, 3.8, 3.1, 2.3, 1.6, 0.8)
        for i in range(len(hook) - 1):
            p, q = ((side * h[0], h[1], h[2]) for h in hook[i:i + 2])
            s.tube(f"hook_{name}", p, q, girth[i], girth[i + 1], horn if i < 4 else ivory)
            if 0 < i < 4:  # pale cutting edge on the inside of the curve
                s.tube(f"hook_{name}", (p[0] - side * girth[i] * 0.45, p[1], p[2] - 0.4),
                       (q[0] - side * girth[i + 1] * 0.45, q[1], q[2] - 0.4), 1.1, 0.9, ivory)
    # beak behind the face tentacles
    s.centred("head", (0, 66.4, -11.6), (8.0, 3.2, 3.0), mats["maw"])
    for x in (-3.0, 0.0, 3.0):
        s.centred("head", (x, 64.8, -13.0), (1.4, 2.0, 1.2), ivory)
    s.bone("jaw", (0, 65.0, -6.0), "head")
    s.ring("jaw", 0, -8.0, 60.0, 3.0, 6.0, 5.2, hide)
    s.centred("jaw", (0, 63.0, -10.0), (6.6, 0.8, 5.0), mats["maw"])
    for x in (-2.0, 2.0):
        s.centred("jaw", (x, 63.8, -12.4), (1.2, 2.0, 1.2), ivory)
    for k in range(SERPENT_FEELERS):
        pts = serpent_feeler_points(k)
        girth = (4.2, 3.4, 2.4, 1.1) if k not in (0, 4) else (3.6, 2.9, 2.1, 1.0)
        for j in range(SERPENT_FEELER_LINKS):
            s.bone(f"feeler_{k}_{j}", pts[j], f"feeler_{k}_{j - 1}" if j else "head")
            s.tube(f"feeler_{k}_{j}", pts[j], pts[j + 1], girth[j], girth[j + 1], hide)
            if j < 2:
                s.suckers(f"feeler_{k}_{j}", pts[j], pts[j + 1], girth[j], girth[j + 1], mats, 1.9, 0.4)


def diagon_serpent():
    m = Model("diagon_serpent", 512, 512)
    m.palette, m.cull_hidden, m.density = True, True, 2.5
    m.tex_w, m.tex_h = 1024, 512
    build_serpent(m)
    return m


# ---------------------------------------------- the colossus: 16 blocks tall, 10 wide
# trunk profile: (height, half width, half depth)
COLOSSUS_TRUNK = ((0, 54, 44), (14, 43, 37), (30, 35, 30), (58, 33, 29), (90, 45, 34), (118, 58, 40),
                  (140, 58, 38), (154, 44, 30))
# head profile: (height, half width, half depth, centre z)
COLOSSUS_HEAD = ((148, 27, 28, -14), (162, 36, 36, -12), (178, 43, 40, -10), (194, 44, 40, -8),
                 (208, 41, 38, -4), (222, 34, 33, 1), (234, 25, 26, 5), (242, 16, 17, 8), (247, 8, 9, 10))
COLOSSUS_FEELERS = 7
COLOSSUS_FEELER_LINKS = 4
COLOSSUS_ARM = ((58.0, 132.0, 2.0), (73.0, 96.0, 10.0), (66.0, 58.0, -30.0))


def colossus_feeler_points(k):
    x = (-28.0, -19.0, -9.5, 0.0, 9.5, 19.0, 28.0)[k]
    drop = (58.0, 94.0, 70.0, 116.0, 76.0, 100.0, 54.0)[k]
    spread = (1.9, 1.5, 1.45, 0.0, 1.5, 1.45, 1.9)[k]
    top = np.array((x, 170.0 + 0.1 * abs(x), -50.0 + 0.42 * abs(x)))
    swing = (-1, 1, -1, 1, 1, -1, 1)[k]
    path = ((0, 0, 0), (x * 0.28 * spread, -drop * 0.30, -15), (x * 0.66 * spread + swing * 4, -drop * 0.58, -17),
            (x * 0.92 * spread - swing * 2, -drop * 0.86, -18), (x * 1.0 * spread + swing * 9, -drop, -31))
    return [tuple(top + p) for p in path]


def colossus_feeler_girth(k):
    base = (12.0, 13.0, 14.0, 17.0, 14.0, 13.0, 12.0)[k]
    return [base * f for f in (1.0, 0.82, 0.63, 0.45, 0.2)]


def diagon_colossus():
    m = Model("diagon_colossus", 512, 512)
    m.palette, m.cull_hidden, m.density = True, True, 0.78
    m.tex_w, m.tex_h = 1024, 1024
    s, mats = Sculpt(m, "c_"), diagon_mats(0.42)
    armour, rim, horn, ivory = mats["armour"], mats["rim"], mats["horn"], mats["ivory"]
    ys, hxs, hzs = zip(*COLOSSUS_TRUNK)
    hy, hhx, hhz, hcz = zip(*COLOSSUS_HEAD)
    hide = diagon_hide(scale=0.42)
    belly = diagon_hide(scale=0.42, belly_at=lambda y: np.interp(y, ys, hzs))
    rubble = mossy("45444e", "1e1d24", "2f4f2c", level=30.0, seed=1215)

    def half(y):
        return float(np.interp(y, ys, hxs)), float(np.interp(y, ys, hzs))

    def head_at(y):
        return tuple(float(np.interp(y, hy, v)) for v in (hhx, hhz, hcz))

    # the floor he rose through
    m.bone("c_floor", (0, 0, 0))
    for k in range(22):
        a = 2 * np.pi * k / 22 + 0.14 * np.sin(k * 5.0)
        rx, rz = 67.0 + 6 * np.sin(k * 2.3), 54.0 + 6 * np.sin(k * 1.7)
        x, z = rx * np.cos(a), rz * np.sin(a)
        w, h = 15.0 + 5.0 * np.sin(k * 3.7), 4.0 + 8.0 * abs(np.sin(k * 1.9))
        s.centred("floor", (x, h / 2, z), (w, h, w), rubble)
        if k % 2:
            s.centred("floor", (x * 0.96, h + 1.0, z * 0.96), (w * 0.55, 3.0, w * 0.55), rubble)

    m.bone("c_hulk", (0, 0, 0))
    s.bone("trunk", (0, 0, 0), "hulk")
    s.bone("chest", (0, 72, 0), "trunk")
    y = 0.0
    while y < 154:
        dy = min(9.0, 154 - y)
        hx, hz = half(y + dy / 2)
        s.ring("trunk" if y < 72 else "chest", 0, 0, y, dy + 0.4, hx, hz, belly)
        y += dy
    # thick root tentacles spreading over the floor
    for side, z, reach in ((1, -30, 1.0), (-1, -30, 1.0), (1, 24, 0.86), (-1, 24, 0.86)):
        pts = ((side * 38, 34, z * 0.7), (side * 58 * reach, 20, z * 1.25), (side * 74 * reach, 7, z * 1.5),
               (side * 82 * reach, 5, z * 2.0), (side * 78 * reach, 12, z * 2.35))
        for i, g in enumerate(((24, 19), (19, 13), (13, 9), (9, 5))):
            s.tube("trunk", pts[i], pts[i + 1], *g, hide)
            if i < 3:
                s.suckers("trunk", pts[i], pts[i + 1], *g, mats, 1.4, 0.42)
    # banded belly armour, then the ribbed breastplate in two halves that the change tears apart
    for y0, bone in ((18, "trunk"), (34, "trunk"), (50, "trunk")):
        hx, hz = half(y0 + 6)
        for side in (-1, 1):
            s.centred(bone, (side * hx * 0.29, y0 + 6, -hz - 1.5), (hx * 0.56, 12, 7), armour)
            s.centred(bone, (side * hx * 0.66, y0 + 6, -hz * 0.83), (hx * 0.24, 11, 8), armour)
        s.centred(bone, (0, y0 + 12.5, -hz - 2.5), (hx * 1.16, 2.6, 7), rim)
    s.centred("trunk", (0, 40, -half(40)[1] - 5.5), (13, 16, 4), rim)
    s.centred("trunk", (0, 40, -half(40)[1] - 7.5), (6, 8, 2), ivory)
    for side, name in ((1, "r"), (-1, "l")):
        s.bone(f"plate_{name}", (side * 4, 68, -34), "chest")
        for y0 in (68, 84, 100, 116):
            hx, hz = half(y0 + 8)
            s.centred(f"plate_{name}", (side * (hx * 0.31 + 1.5), y0 + 7, -hz - 2.0), (hx * 0.58, 13, 8), armour)
            s.centred(f"plate_{name}", (side * (hx * 0.33 + 1.5), y0 + 14.5, -hz - 3.0), (hx * 0.66, 3, 8), rim)
            s.centred(f"plate_{name}", (side * hx * 0.74, y0 + 7, -hz * 0.8), (hx * 0.3, 12, 10), armour)
        hx, hz = half(132)
        s.centred(f"plate_{name}", (side * hx * 0.45, 137, -hz - 1.0), (hx * 0.7, 10, 9), armour)
    # back armour and a ridge of spikes
    for y0 in (44, 66, 88, 110, 132):
        hx, hz = half(y0 + 9)
        bone = "trunk" if y0 < 72 else "chest"
        s.centred(bone, (0, y0 + 9, hz + 0.5), (hx * 1.05, 17, 8), armour)
        s.centred(bone, (0, y0 + 17, hz + 1.5), (hx * 1.15, 3, 8), rim)
        s.tube(bone, (0, y0 + 9, hz + 3), (0, y0 + 24, hz + 19), 10, 2.5, horn)
        s.tube(bone, (0, y0 + 21, hz + 16), (0, y0 + 27, hz + 21), 3.5, 1.2, ivory)

    # shoulders
    for side, name in ((1, "right"), (-1, "left")):
        s.bone(f"pauldron_{name[0]}", (side * 48, 138, 0), "chest")
        pad = f"pauldron_{name[0]}"
        s.ring(pad, side * 56, 2, 134, 9, 21, 25, rim)
        s.ring(pad, side * 56, 2, 142, 10, 20, 24, armour)
        s.ring(pad, side * 54, 2, 152, 9, 16, 20, armour)
        s.ring(pad, side * 52, 2, 161, 7, 10, 13, armour)
        for base, tip in (((58, 160, -8), (72, 188, -12)), ((64, 154, 14), (80, 172, 20))):
            s.tube(pad, (side * base[0], base[1], base[2]), (side * tip[0], tip[1], tip[2]), 10, 3, horn)
            s.tube(pad, (side * tip[0], tip[1], tip[2]), (side * (tip[0] + 2), tip[1] + 8, tip[2] - 1), 3.5, 1.2, ivory)
        sh, el, wr = (np.array((side * x, y, z)) for x, y, z in COLOSSUS_ARM)
        s.bone(f"{name}_arm", (side * 44, 136, 2), "chest")
        s.tube(f"{name}_arm", (side * 36, 138, 2), sh, 30, 30, hide)
        s.tube(f"{name}_arm", sh, el, 29, 22, hide)
        s.tube(f"{name}_arm", sh + (el - sh) * 0.2, sh + (el - sh) * 0.5, 31, 29, armour)
        s.bone(f"{name}_forearm", el, f"{name}_arm")
        s.tube(f"{name}_forearm", el, wr, 23, 18, hide)
        s.tube(f"{name}_forearm", el + (wr - el) * 0.3, el + (wr - el) * 0.86, 28, 25, armour)
        s.tube(f"{name}_forearm", el + (wr - el) * 0.84, el + (wr - el) * 0.94, 27, 26, rim)
        s.tube(f"{name}_forearm", el + (side * 5, 0, 8), el + (side * 11, 12, 24), 9, 2.5, horn)
        s.bone(f"{name}_hand", wr, f"{name}_forearm")
        s.centred(f"{name}_hand", wr + (side * 1, -7, -4), (24, 18, 20), hide)
        s.centred(f"{name}_hand", wr + (side * 1, -4, -5), (26, 7, 22), armour)
        for dx in (-9.0, 0.0, 9.0):
            p = wr + (side * (1 + dx), -12, -9)
            q = p + (side * dx * 0.3, -14, -9)
            r = q + (0, -12, 2)
            s.tube(f"{name}_hand", p, q, 9, 7, hide)
            s.tube(f"{name}_hand", q, r, 6.5, 2.0, horn)
            s.tube(f"{name}_hand", r, r + (0, -3, 3), 2.5, 1.0, ivory)
        s.tube(f"{name}_hand", wr + (-side * 11, -6, -4), wr + (-side * 17, -20, -18), 9, 6, hide)
        s.tube(f"{name}_hand", wr + (-side * 17, -20, -18), wr + (-side * 16, -30, -20), 5.5, 1.5, horn)

    # head and mantle
    s.bone("head", (0, 150, -4), "chest")
    y = 146.0
    while y < 247:
        dy = min(5.0, 247 - y)
        hx, hz, cz = head_at(y + dy / 2)
        s.ring("head", 0, cz, y, dy + 0.3, hx, hz, hide)
        y += dy
    s.bone("mantle", (0, 206, 24), "head")
    for y0, dy, hx, hz, cz in ((170, 12, 26, 14, 30), (182, 12, 34, 21, 33), (194, 12, 37, 24, 35),
                               (206, 12, 35, 23, 36), (218, 11, 29, 19, 35), (229, 9, 20, 13, 32), (238, 6, 11, 8, 28)):
        s.ring("mantle", 0, cz, y0, dy + 0.3, hx, hz, hide)
    for y0, z in ((188, 61), (208, 61), (226, 51)):
        s.centred("mantle", (0, y0, z - 4), (16, 14, 8), armour)
        s.tube("mantle", (0, y0 + 2, z - 2), (0, y0 + 14, z + 11), 8, 2, horn)
    # the crown: a band round the forehead and three crest plates over the dome, horns along the middle one
    hx, hz, cz = head_at(212)
    s.ring("head", 0, cz + 1, 209, 7.0, hx + 2.0, hz + 2.0, armour)
    s.ring("head", 0, cz + 1, 207.5, 2.5, hx + 3.2, hz + 3.2, rim)
    y = 216.0
    while y < 248:
        hx, hz, cz = head_at(min(y + 2.5, 247))
        s.centred("head", (0, y + 2.5, cz), (min(20.0, hx * 1.2), 5.3, hz * 2 + 4.0), armour)
        for side in (-1, 1):
            if y < 236:
                s.centred("head", (side * hx * 0.76, y + 2.5, cz), (6.5, 5.3, hz * 1.5), armour)
        y += 5.0
    for y0, z, h in ((238, -20, 9), (246, -4, 11), (248, 10, 9), (238, 28, 8)):
        s.tube("head", (0, y0, z), (0, y0 + h, z + 8), 8, 2, horn)
        s.tube("head", (0, y0 + h - 2, z + 6), (0, y0 + h + 2, z + 10), 3, 1, ivory)
    front = lambda y0: head_at(y0)[2] - head_at(y0)[1]
    s.centred("head", (0, 199, front(199) - 1.5), (20, 9, 8), armour)
    for side in (-1, 1):
        s.centred("head", (side * 15, 202, front(202) - 1.0), (20, 9, 9), armour)
        s.centred("head", (side * 29, 206, front(206) + 4.0), (13, 9, 10), armour)
        s.centred("head", (side * 22, 208, front(208) - 1.0), (26, 3.5, 8), rim)
        s.centred("head", (side * 27, 172, front(172) + 4.0), (13, 14, 8), armour)
    s.centred("head", (0, 189, front(189) - 1.5), (6, 16, 6), armour)
    for side, name in ((1, "r"), (-1, "l")):
        x, z = side * 14.5, front(188) - 0.5
        s.centred("head", (x, 188.5, z), (21, 15, 3), rim)
        m.box("c_head", (x - 8.5, 182.5, z - 3.2), (17, 11, 2.4), mats["eye"], ao=False)
        m.box("c_head", (x - 6.0, 181.0, z - 2.8), (12, 2.0, 2.0), mats["eye"], ao=False)
        m.box("c_head", (x - side * 1.5 - 1.2, 183.5, z - 3.6), (2.4, 8.0, 0.8), mats["maw"], ao=False,
              glowmask=False)
        s.bone(f"eyelid_{name}", (x, 196, z - 2), "head")
        for dx, y0, h in ((7.0, 197.0, 4.0), (1.0, 195.0, 4.5), (-5.0, 193.0, 5.0), (-9.5, 190.8, 4.0)):
            s.centred(f"eyelid_{name}", (x + side * dx, y0, z - 2.8), (7.5, h, 5), armour)
        # the great hooks: up from the cheeks, out past the eyes and curling in over the brow
        s.bone(f"hook_{name}", (side * 28, 164, -40), "head")
        hook = ((24, 162, -42), (41, 171, -52), (49, 186, -55), (50, 204, -54), (46, 222, -52),
                (37, 237, -54), (26, 246, -60), (19, 242, -68), (18, 232, -71))
        girth = (15, 15, 14, 12.5, 11, 9, 7, 4.5, 2)
        for i in range(len(hook) - 1):
            p, q = ((side * h[0], h[1], h[2]) for h in hook[i:i + 2])
            s.tube(f"hook_{name}", p, q, girth[i], girth[i + 1], horn if i < 6 else ivory)
            if 0 < i < 6:
                s.tube(f"hook_{name}", (p[0] - side * girth[i] * 0.48, p[1], p[2] - 1.5),
                       (q[0] - side * girth[i + 1] * 0.48, q[1], q[2] - 1.5), 4.0, 3.4, ivory)
    # beak and jaw behind the face tentacles
    s.centred("head", (0, 164, front(164) + 2), (32, 13, 9), mats["maw"])
    for x in (-13, -6, 6, 13):
        s.centred("head", (x, 157.5, front(164) - 2.5), (4.5, 8, 4), ivory)
    s.bone("jaw", (0, 162, -20), "head")
    for y0, dy, hx, hz in ((136, 8, 17, 17), (144, 9, 23, 22)):
        s.ring("jaw", 0, -24, y0, dy + 0.3, hx, hz, hide)
    s.centred("jaw", (0, 153.4, -30), (30, 2, 26), mats["maw"])
    for x in (-11, -4, 4, 11):
        s.centred("jaw", (x, 156.5, -43), (3.6, 7, 3.6), ivory)

    for k in range(COLOSSUS_FEELERS):
        pts, girth = colossus_feeler_points(k), colossus_feeler_girth(k)
        for j in range(COLOSSUS_FEELER_LINKS):
            s.bone(f"feeler_{k}_{j}", pts[j], f"feeler_{k}_{j - 1}" if j else "head")
            s.tube(f"feeler_{k}_{j}", pts[j], pts[j + 1], girth[j], girth[j + 1], hide)
            if j in (1, 2):
                s.suckers(f"feeler_{k}_{j}", pts[j], pts[j + 1], girth[j], girth[j + 1], mats, 1.9, 0.36)

    # the cracks that open when the serpent breaks out (hidden until then)
    for bone, parent, pts in (
            ("crack_trunk", "trunk", [(-4, 16, -half(16)[1] - 7), (6, 30, -half(30)[1] - 7), (-7, 44, -half(44)[1] - 9),
                                      (3, 58, -half(58)[1] - 7), (-3, 72, -half(72)[1] - 7)]),
            ("crack_trunk_2", "trunk", [(6, 30, -half(30)[1] - 7), (20, 38, -half(38)[1] - 5), (30, 52, -half(52)[1] - 2)]),
            ("crack_chest", "chest", [(-3, 72, -half(72)[1] - 8), (5, 90, -half(90)[1] - 8), (-4, 108, -half(108)[1] - 8),
                                      (4, 126, -half(126)[1] - 8), (-2, 146, -half(146)[1] - 8)]),
            ("crack_chest_2", "chest", [(5, 90, -half(90)[1] - 8), (26, 100, -half(100)[1] - 7), (40, 120, -half(120)[1] - 3)]),
            ("crack_chest_3", "chest", [(-4, 108, -half(108)[1] - 8), (-24, 112, -half(112)[1] - 7), (-44, 134, -half(134)[1])]),
            ("crack_head", "head", [(0, 243, -14), (-6, 228, front(228) - 5), (4, 215, front(215) - 6),
                                    (-3, 204, front(204) - 7), (0, 194, front(194) - 6)]),
            ("crack_head_2", "head", [(4, 215, front(215) - 6), (20, 222, front(222) - 3), (34, 214, front(214) + 5)])):
        s.bone(bone, pts[0], parent)
        s.crack(bone, pts, 3.6, 2.4, mats["crack"])

    # the serpent inside, at his real size
    m.bone("core", (0, 0, 0))
    build_serpent(m, "core_", "core", 1.0)
    return m


# ------------------------------------------------------------------ the Plumber officer (#123)
def plumber():
    m = Model("plumber", 256, 256)
    suit = skin("2f333c", "23262d", "3d424d", 0.5, 1301)
    suit_d = flat("1b1d23", 0.06)
    plate = metal("b9bfc9", 0.7, 1302)
    plate_d = metal("7d8491", 0.7, 1303)
    green = flat("2fd05a", 0.05)
    lit = glow("2fd05a", "b8ffc8")
    leather = flat("3a2a1c", 0.08)
    face = skin("c98e68", "a86f4c", "e0ab84", 0.6, 1304)
    hair = skin("6e625a", "4a413b", "97897d", 0.9, 1305)
    gun = metal("3c404a", 0.8, 1306)
    for b, piv, par in (("pelvis", (0, 14, 0), "root"), ("body", (0, 14.6, 0), "pelvis"), ("head", (0, 25.2, 0), "body"),
                        ("right_arm", (5.6, 23.2, 0), "body"), ("left_arm", (-5.6, 23.2, 0), "body"),
                        ("right_forearm", (5.9, 17.6, 0), "right_arm"),
                        ("left_forearm", (-5.9, 17.6, 0), "left_arm"),
                        ("right_leg", (2.2, 14, 0), "pelvis"), ("left_leg", (-2.2, 14, 0), "pelvis"),
                        ("right_shin", (2.2, 7.6, 0), "right_leg"), ("left_shin", (-2.2, 7.6, 0), "left_leg"),
                        ("right_foot", (2.2, 2.4, 0), "right_shin"), ("left_foot", (-2.2, 2.4, 0), "left_shin")):
        m.bone(b, piv, par)

    # legs: tapered suit thighs, knee plates, greaves over heavy boots
    m.sym("right_leg", "left_leg", (0.4, 10.6, -2.0), (3.8, 3.8, 4.0), suit)
    m.sym("right_leg", "left_leg", (0.6, 7.4, -1.8), (3.4, 3.6, 3.6), suit)
    m.sym("right_leg", "left_leg", (3.9, 8.8, -0.9), (0.45, 4.6, 1.8), green, ao=False)  # side stripe
    m.sym("right_shin", "left_shin", (0.7, 2.6, -1.7), (3.2, 5.2, 3.4), suit)
    m.sym("right_shin", "left_shin", (0.9, 6.6, -2.5), (2.8, 2.0, 1.0), plate)  # knee guard
    m.sym("right_shin", "left_shin", (1.2, 8.4, -2.3), (2.2, 0.6, 0.7), plate_d)
    m.sym("right_shin", "left_shin", (0.5, 2.4, -2.1), (3.6, 3.4, 4.1), plate_d)  # greave
    m.sym("right_shin", "left_shin", (1.0, 5.6, -1.95), (2.6, 0.8, 0.5), plate)
    m.sym("right_foot", "left_foot", (0.4, 0.0, -2.4), (3.8, 2.8, 4.6), suit_d)
    m.sym("right_foot", "left_foot", (0.6, 0.0, -3.5), (3.4, 1.7, 1.3), gun)  # toe cap
    m.sym("right_foot", "left_foot", (0.3, 2.3, -2.5), (4.0, 0.35, 4.8), flat("1d8a3c", 0.05), ao=False)

    # hips: belt, buckle, pouches, and a holstered blaster on the right thigh
    m.box("pelvis", (-3.9, 13.0, -2.1), (7.8, 1.8, 4.2), suit)
    m.box("pelvis", (-4.15, 14.0, -2.35), (8.3, 1.4, 4.7), suit_d)
    buckle = m.box("pelvis", (-1.2, 13.9, -2.75), (2.4, 1.6, 0.45), plate)
    m.decal(on(buckle, "north", stripe("2fd05a", 0.9, 1.5, 0.8)))
    for x in (-3.9, 2.3):
        m.box("pelvis", (x, 12.7, -2.8), (1.6, 1.8, 0.7), leather)
    m.box("pelvis", (-2.6, 12.8, 2.1), (5.2, 1.7, 0.8), leather)
    m.box("right_leg", (4.25, 9.4, -1.3), (0.9, 3.8, 2.6), leather)  # holster
    m.box("right_leg", (4.4, 13.0, -1.0), (1.0, 1.4, 1.3), gun)
    m.box("right_leg", (4.55, 12.6, -1.9), (0.7, 1.0, 1.1), lit, ao=False)

    # torso: a narrow waist under a broad armoured chest
    m.box("body", (-3.5, 14.6, -1.9), (7.0, 3.6, 3.8), suit)
    for y in (15.6, 17.0):
        m.box("body", (-2.6, y, -2.15), (5.2, 0.9, 0.4), suit_d)  # ribbed midriff
    m.box("body", (-4.2, 18.0, -2.3), (8.4, 2.6, 4.6), suit)
    m.box("body", (-4.7, 20.4, -2.5), (9.4, 4.0, 5.0), suit)
    m.box("body", (-4.3, 20.0, -3.0), (8.6, 3.6, 0.7), plate)  # breastplate
    m.box("body", (-3.6, 18.9, -2.8), (7.2, 1.2, 0.6), plate_d)
    m.box("body", (-3.8, 23.5, -2.9), (7.6, 0.9, 0.6), plate_d)
    for x in (-3.5, 2.85):
        m.box("body", (x, 18.9, -3.15), (0.65, 5.2, 0.3), green, ao=False)  # chest stripes
    badge = m.box("body", (-1.5, 20.4, -3.55), (3.0, 3.0, 0.55), suit_d)
    m.decal(on(badge, "north", omnitrix_symbol(ring="c9ced8", face="17191e")))
    m.box("body", (-4.0, 19.4, 2.3), (8.0, 4.6, 0.8), plate_d)  # back plate
    m.box("body", (-1.2, 20.0, 2.95), (2.4, 3.2, 0.7), suit_d)
    m.box("body", (-0.4, 20.6, 3.45), (0.8, 2.0, 0.35), lit, ao=False)
    m.box("body", (-3.0, 24.3, -2.2), (6.0, 1.1, 4.4), plate_d)  # collar
    m.box("body", (-2.2, 24.9, -1.8), (4.4, 0.7, 3.6), suit_d)

    # head: an open helmet round a friendly, weathered face
    m.box("head", (-1.7, 25.0, -1.6), (3.4, 1.4, 3.2), face)  # neck
    m.box("head", (-3.1, 25.9, -3.0), (6.2, 6.2, 6.0), face)
    for x, inner in ((0.7, 0.7), (-2.2, -1.45)):
        m.box("head", (x, 29.1, -3.12), (1.5, 0.85, 0.14), flat("f4f4f0", 0.02), ao=False)
        m.box("head", (inner, 29.1, -3.18), (0.75, 0.85, 0.1), flat("2c4a66", 0.02), ao=False)
        m.box("head", (x - 0.15, 30.15, -3.22), (1.8, 0.45, 0.25), hair, ao=False)  # brow
    m.box("head", (-0.5, 27.9, -3.55), (1.0, 1.3, 0.6), face)  # nose
    m.box("head", (-1.35, 26.95, -3.14), (2.7, 0.45, 0.16), flat("7a3d36", 0.03), ao=False)  # mouth
    for x in (-1.75, 1.3):
        m.box("head", (x, 27.25, -3.13), (0.45, 0.45, 0.14), flat("7a3d36", 0.03), ao=False)  # a slight smile
    m.box("head", (-2.3, 25.85, -3.16), (4.6, 0.9, 0.2), hair, ao=False)  # stubble on the chin
    # helmet shell: crown in two steps, cheek guards, back, raised visor band
    m.box("head", (-3.6, 31.0, -3.2), (7.2, 1.7, 6.8), suit)
    m.box("head", (-2.9, 32.6, -2.6), (5.8, 0.8, 5.4), suit)
    m.box("head", (-3.55, 26.4, 0.2), (0.55, 4.8, 3.3), suit)
    m.box("head", (3.0, 26.4, 0.2), (0.55, 4.8, 3.3), suit)
    m.box("head", (-3.2, 25.9, 2.9), (6.4, 5.2, 0.8), suit)
    m.box("head", (-3.55, 29.4, -2.4), (0.55, 1.8, 2.6), suit)
    m.box("head", (3.0, 29.4, -2.4), (0.55, 1.8, 2.6), suit)
    m.box("head", (-3.4, 30.7, -3.55), (6.8, 1.0, 0.45), plate_d)  # brim
    m.box("head", (-2.7, 31.7, -3.4), (5.4, 0.8, 0.3), flat("1f4a30", 0.05), ao=False)  # visor, lifted
    m.box("head", (-0.55, 33.1, -2.8), (1.1, 0.5, 5.8), green, ao=False)  # crest stripe
    m.box("head", (-0.55, 31.0, 3.5), (1.1, 2.3, 0.35), green, ao=False)
    m.box("head", (-2.6, 31.95, -3.55), (5.2, 0.25, 0.2), lit, ao=False)
    for x in (-3.2, 2.4):
        m.box("head", (x, 30.3, -3.1), (0.8, 0.75, 0.2), hair, ao=False)  # hair under the brim
    for x in (-4.15, 3.5):
        m.box("head", (x, 27.6, 0.4), (0.65, 2.0, 1.8), plate_d)  # ear pieces
    m.box("head", (3.95, 28.2, 0.9), (0.35, 0.8, 0.8), lit, ao=False)

    for c in m.bones["head"].cubes:  # a little larger than life, so the face reads from a distance
        pivot = m.bones["head"].pivot
        c.lo, c.size = pivot + (c.lo - pivot) * 1.1, c.size * 1.1
        c.hi = c.lo + c.size

    # arms: rounded pauldrons, suit upper arm, armoured forearm and glove
    for b, fb, sgn in (("right_arm", "right_forearm", 1), ("left_arm", "left_forearm", -1)):
        def x(lo, w):
            return lo if sgn > 0 else -lo - w
        m.box(b, (x(4.4, 3.6), 22.0, -2.3), (3.6, 2.6, 4.6), plate)
        m.box(b, (x(4.7, 2.8), 24.4, -1.8), (2.8, 0.7, 3.6), plate)
        m.box(b, (x(4.9, 3.4), 21.2, -2.0), (3.4, 0.9, 4.0), plate_d)
        m.box(b, (x(7.95, 0.3), 22.6, -1.2), (0.3, 1.0, 2.4), green, ao=False)
        m.box(b, (x(4.6, 2.8), 17.2, -1.5), (2.8, 4.2, 3.0), suit)
        m.box(fb, (x(4.55, 2.9), 15.4, -1.55), (2.9, 2.6, 3.1), suit)
        m.box(fb, (x(4.35, 3.3), 12.6, -1.8), (3.3, 3.2, 3.6), plate_d)  # vambrace
        m.box(fb, (x(4.25, 3.5), 14.6, -1.95), (3.5, 0.6, 3.9), green, ao=False)
        m.box(fb, (x(4.55, 2.9), 10.6, -1.5), (2.9, 2.1, 3.0), suit_d)  # glove
        m.box(fb, (x(4.0, 0.7), 11.3, -1.6), (0.7, 1.2, 1.1), suit_d)  # thumb
    return m


CREATURES = {"vilgax": vilgax, "vilgax_drone": vilgax_drone, "zs_skayr": zs_skayr,
             "null_void_prisoner": null_void_prisoner, "null_guardian": null_guardian,
             "lepidopterran": lepidopterran, "prison_warden": prison_warden,
             "omnitrix_cow": omnitrix_cow, "forever_knight": forever_knight, "plumber": plumber, "techadon": techadon,
             "mutant_frog": mutant_frog, "mutant_bat": mutant_bat,
             "sixsix": sixsix, "sixsix_missile": sixsix_missile,
             "crystal_shard": crystal_shard, "heart_shrine": heart_shrine, "lucubra": lucubra,
             "esoterica": esoterica, "diagon_tentacle": diagon_tentacle,
             "diagon_colossus": diagon_colossus, "diagon_serpent": diagon_serpent, "rustbucket": rustbucket}
