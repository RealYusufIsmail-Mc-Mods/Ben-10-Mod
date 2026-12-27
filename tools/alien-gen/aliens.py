"""Model definitions: the Omnitrix, Ben (preview only) and the aliens."""
import numpy as np

from engine import Model, circuitry, crystal, flame, flat, glow, hexrgb, magma, metal, skin
from joints import articulate

GREEN, GREEN_HOT = "3dff4a", "c8ffcf"


# ------------------------------------------------------------------ decal helpers
def on(cube, face, painter):
    """Paint on one face. painter(x, y, w, h) works in units from the face's top-left corner
    and returns (alpha 0..1, rgb (N,3) or (3,), emissive 0..1)."""
    def fn(s, rgb, emit):
        if s.cube is not cube or s.face != face:
            return rgb, emit
        a, col, e = painter(s.x, s.y, s.w, s.h)
        a = np.broadcast_to(np.asarray(a, float), (len(rgb),))
        col = np.broadcast_to(np.asarray(col, float), rgb.shape)
        e = np.broadcast_to(np.asarray(e, float), (len(rgb),))
        rgb = rgb * (1 - a[:, None]) + col * a[:, None]
        emit = emit * (1 - a) + e * a
        return rgb, emit
    return fn


def soft(d, edge=0.25):
    """1 inside (d < 0), fading to 0 over `edge` units outside."""
    return np.clip(0.5 - d / edge, 0, 1)


def omnitrix_symbol(cx=None, cy=None, r=None, ring="8a8f99", face="0d0e11", rotate=False):
    """Grey ring, black dial, glowing hourglass — the Omnitrix faceplate."""
    rg, fc, g, hot = hexrgb(ring), hexrgb(face), hexrgb(GREEN), hexrgb(GREEN_HOT)

    def painter(x, y, w, h):
        ox = w / 2 if cx is None else cx
        oy = h / 2 if cy is None else cy
        R = min(w, h) / 2 * 0.95 if r is None else r
        dx, dy = x - ox, y - oy
        if rotate:
            dx, dy = dy, dx
        d = np.hypot(dx, dy)
        disc = soft(d - R, 0.2)
        inner = soft(d - R * 0.74, 0.15)
        half = R * (0.07 + 0.62 * np.abs(dy) / (R * 0.62))
        hg = soft(np.maximum(np.abs(dx) - half, np.abs(dy) - R * 0.6), 0.15)
        core = soft(np.abs(dx) - half * 0.45, 0.15) * hg
        col = np.where(inner[:, None] > 0.5, fc, rg * (0.8 + 0.4 * (dy < 0))[:, None])
        col = col * (1 - hg[:, None]) + (g * (1 - core[:, None]) + hot * core[:, None]) * hg[:, None]
        return disc, col, hg
    return painter


def eye(color, hot="ffffff"):
    c, h = hexrgb(color), hexrgb(hot)

    def painter(x, y, w, h_):
        dx, dy = (x / w - 0.5) * 2, (y / h_ - 0.5) * 2
        d = np.hypot(dx * 1.0, dy * 1.2)
        col = c * (1 - np.clip(0.6 - d, 0, 1)[:, None]) + h * np.clip(0.6 - d, 0, 1)[:, None]
        return np.ones(len(x)), col, 1.0
    return painter


def stripe(color, x0, x1, emissive=0.0):
    c = hexrgb(color)

    def painter(x, y, w, h):
        return soft(np.maximum(x0 - x, x - x1), 0.12), c, emissive
    return painter


# ------------------------------------------------------------------ Omnitrix
def omnitrix():
    m = Model("omnitrix", 128, 128, ao_strength=0.55)
    band, band_l, shell = metal("2a2c33"), metal("6b707a"), metal("c9ccd2")
    m.bone("band", (0, 2, 0))
    m.bone("dial", (0, 7, 0), "band")
    m.bone("core", (0, 8.5, 0), "dial")
    # strap around a wrist running along X
    m.box("band", (-3, -1.5, -4.5), (6, 1.5, 9), band)
    m.box("band", (-3, 4, -4.5), (6, 1.5, 9), band)
    for z in (-4.5, 3):
        side = m.box("band", (-3, 0, z), (6, 4, 1.5), band)
        for f in ("north", "south"):
            m.decal(on(side, f, stripe(GREEN, 2.5, 3.5, 1.0)))
    # housing
    m.box("dial", (-4, 5.5, -4), (8, 1.6, 8), band_l)
    m.box("dial", (-3.3, 6.6, -3.3), (6.6, 1.0, 6.6), shell)
    for (x, z) in ((-4.6, -1), (3.6, -1)):
        b = m.box("dial", (x, 5.9, z), (1, 1, 2), glow(GREEN, GREEN_HOT))
    # dial ring (octagon from two slabs) and faceplate
    m.box("core", (-3.6, 7.6, -2.4), (7.2, 1.3, 4.8), metal("8a8f99"))
    m.box("core", (-2.4, 7.6, -3.6), (4.8, 1.3, 7.2), metal("8a8f99"))
    face = m.box("core", (-3, 8.5, -3), (6, 0.6, 6), flat("0d0e11", 0.02))
    m.decal(on(face, "up", omnitrix_symbol(r=2.95, ring="0d0e11", rotate=True)))
    return m


# ------------------------------------------------------------------ Ben (transformation preview only)
def ben():
    m = Model("ben", 128, 128)
    sk, shirt, pants = skin("e7b48f", "c98d68", "f6d2b4"), flat("ecedee", 0.04), flat("4d6b39", 0.08)
    hair, shoe = skin("6b3f22", "4a2914", "8a5634", 0.8), flat("2b2b2e", 0.05)
    for b, piv in (("head", (0, 24, 0)), ("body", (0, 12, 0)), ("right_arm", (5, 22, 0)),
                   ("left_arm", (-5, 22, 0)), ("right_leg", (2, 12, 0)), ("left_leg", (-2, 12, 0))):
        m.bone(b, piv)
    head = m.box("head", (-4, 24, -4), (8, 8, 8), sk)
    m.box("head", (-4.3, 29.4, -4.3), (8.6, 3, 8.6), hair)
    m.box("head", (-4.3, 28.6, -4.45), (8.6, 1, 0.5), hair)
    m.box("head", (-4.3, 24.5, 2.3), (8.6, 5, 2), hair)  # back hair
    for x in (1, -3):
        m.box("head", (x, 26.4, -4.15), (2, 1.2, 0.2), flat("ffffff", 0.02))
        m.box("head", (x + (1 if x > 0 else 0), 26.4, -4.25), (1, 1.2, 0.2), flat("3b9a4a", 0.03))
    body = m.box("body", (-4, 12, -2), (8, 12, 4), shirt)
    m.decal(on(body, "north", stripe("1d1d22", 3.0, 5.0)))
    m.decal(on(body, "south", stripe("1d1d22", 3.0, 5.0)))
    for side, x in (("right_arm", 4), ("left_arm", -8)):
        m.box(side, (x, 12, -2), (4, 12, 4), sk)
        m.box(side, (x - 0.2, 19, -2.2), (4.4, 5, 4.4), shirt)
    m.box("left_arm", (-8.5, 13, -2.5), (5, 2.2, 5), metal("2a2c33"))
    wf = m.box("left_arm", (-7.6, 13.2, -3.1), (3.2, 1.8, 0.6), flat("0d0e11"))
    m.decal(on(wf, "north", omnitrix_symbol(r=0.9)))
    for side, x in (("right_leg", 0), ("left_leg", -4)):
        m.box(side, (x, 2, -2), (4, 10, 4), pants)
        m.box(side, (x - 0.2, 0, -2.6), (4.4, 2.2, 4.8), shoe)
    return m


# ------------------------------------------------------------------ Heatblast
def heatblast():
    m = Model("heatblast", 256, 256)
    rock = magma(scale=0.16, width=0.1)
    plate = magma(rock="4a170c", rock2="240a05", scale=0.13, width=0.09, seed=12)
    fire = flame(24, 41)
    for b, piv in (("body", (0, 12, 0)), ("head", (0, 24, 0)), ("right_arm", (5.5, 22.5, 0)),
                   ("left_arm", (-5.5, 22.5, 0)), ("right_leg", (2.4, 12, 0)), ("left_leg", (-2.4, 12, 0))):
        m.bone(b, piv, "body" if b in ("head", "right_arm", "left_arm") else "root")
    # legs
    m.sym("right_leg", "left_leg", (0.3, 2, -2.1), (4.2, 10.5, 4.2), rock)
    m.sym("right_leg", "left_leg", (0.1, 6, -2.6), (4.6, 3, 1.2), plate)  # knee plate
    m.sym("right_leg", "left_leg", (0.0, 0, -3.2), (4.8, 2.6, 5.4), plate)  # foot
    # torso
    m.box("body", (-4.6, 12, -2.6), (9.2, 12, 5.2), rock)
    m.sym("body", "body", (0.3, 18.6, -3.3), (4.2, 4.6, 0.8), plate)  # pecs
    m.box("body", (-3.6, 12.4, -3.0), (7.2, 3.2, 0.5), plate)  # belly plate
    om = m.box("body", (-1.5, 19.6, -3.6), (3, 3, 0.6), flat("0d0e11"))
    m.decal(on(om, "north", omnitrix_symbol()))
    # arms
    for b, x in (("right_arm", 4.6), ("left_arm", -8.4)):
        m.box(b, (x, 12.5, -1.9), (3.8, 10.5, 3.8), rock)
        m.box(b, (x - 0.3, 20, -2.5), (4.6, 4.6, 5.0), plate)  # shoulder
        m.box(b, (x - 0.2, 9.4, -2.2), (4.2, 3.6, 4.4), plate)  # fist
    # head: a flame core with rock plates forming the face
    m.box("head", (-3.6, 24, -3.4), (7.2, 7.6, 7.0), plate)
    m.box("head", (-3.9, 27.5, -1.0), (7.8, 4.6, 4.8), fire, ao=False)  # flames wrapping the sides
    m.box("head", (-3.9, 29.0, -4.3), (7.8, 1.3, 1.1), plate)  # brow
    m.sym("head", "head", (1.1, 25.6, -4.2), (2.8, 1.5, 0.9), plate)  # cheeks
    m.box("head", (-2.4, 24.0, -4.1), (4.8, 1.4, 0.8), plate)  # jaw
    m.box("head", (-0.55, 26.4, -4.3), (1.1, 2.7, 0.9), plate)  # nose ridge
    m.box("head", (-3.3, 25.2, -3.75), (6.6, 4.0, 0.4), plate)  # rock mask behind the eyes
    for x in (0.7, -2.6):
        m.box("head", (x, 27.3, -4.0), (1.9, 1.2, 0.3), glow("ffe680", "ffffff"), ao=False)
    # crown of flame
    for lo, size in (((-3, 31.6, -2.6), (6, 3.6, 6.2)), ((-2.1, 35.2, -1.4), (4.2, 3.0, 5.0)),
                     ((-1.1, 38.2, 0.2), (2.2, 2.6, 3.2)), ((-0.5, 40.8, 1.2), (1.0, 1.4, 1.6))):
        m.box("head", lo, size, fire, ao=False)
    m.sym("head", "head", (3.0, 29.8, -1.6), (1.5, 3.8, 4.4), fire, ao=False)
    m.sym("head", "head", (2.1, 33.4, 0.2), (1.2, 2.6, 2.6), fire, ao=False)
    return m


# ------------------------------------------------------------------ Four Arms
def fourarms():
    m = Model("fourarms", 256, 256)
    red = skin("c23a2c", "86211a", "e8654d", 0.3, 5)
    pants, belt = flat("1b1c22", 0.06), metal("23242b")
    for b, piv, par in (("body", (0, 18, 0), "root"), ("head", (0, 35, -1), "body"),
                        ("right_arm", (10, 32, -1), "body"), ("left_arm", (-10, 32, -1), "body"),
                        ("right_arm_lower", (9.2, 25, 3), "body"), ("left_arm_lower", (-9.2, 25, 3), "body"),
                        ("right_leg", (3.8, 18, 0), "root"), ("left_leg", (-3.8, 18, 0), "root")):
        m.bone(b, piv, par)
    # legs: black pants with a white stripe, bare feet
    for b, x in (("right_leg", 1.0), ("left_leg", -6.8)):
        leg = m.box(b, (x, 3, -2.9), (5.8, 15.5, 5.8), pants)
        m.decal(on(leg, "north", stripe("e4e4e6", 2.3, 3.5)))
        m.box(b, (x - 0.4, 0, -4.4), (6.6, 3.4, 7.2), red)
    m.box("body", (-7.6, 17, -4.0), (15.2, 3.2, 8.0), belt)
    om = m.box("body", (-1.9, 16.8, -4.7), (3.8, 3.6, 0.7), flat("0d0e11"))
    m.decal(on(om, "north", omnitrix_symbol()))
    # torso
    m.box("body", (-8, 20, -4.2), (16, 14, 8.4), red)
    m.sym("body", "body", (0.3, 28.4, -4.9), (6.9, 5.2, 0.8), red)  # pecs
    for y in (21.0, 23.5, 26.0):
        m.sym("body", "body", (0.35, y, -4.6), (2.5, 2.1, 0.45), red)  # abs
    m.box("body", (-6, 33.6, -3.2), (12, 2.8, 6.4), red)  # traps
    # head: low and forward, four eyes
    m.box("head", (-4.1, 35.0, -4.6), (8.2, 7.4, 7.6), red)
    m.box("head", (-4.4, 41.0, -5.1), (8.8, 1.2, 1.4), red)  # brow ridge
    m.box("head", (-3.6, 35.0, -5.0), (7.2, 1.6, 0.5), red)  # jaw
    m.box("head", (-3.8, 37.1, -4.75), (7.6, 3.8, 0.2), skin("6e1812", "4a0f0b", "8a2a20"))  # eye sockets
    for x, y, w in ((1.3, 39.4, 1.4), (-2.7, 39.4, 1.4), (1.0, 37.5, 1.9), (-2.9, 37.5, 1.9)):
        m.box("head", (x, y, -4.9), (w, 0.8, 0.2), flat("e6dc3c", 0.03), ao=False)
    m.box("head", (-2.0, 36.1, -4.75), (4.0, 0.8, 0.2), flat("3a0d0a"))  # mouth
    # four arms
    for b, x in (("right_arm", 8.0), ("left_arm", -13.0)):
        m.box(b, (x - 0.3, 27.5, -4.4), (5.6, 7.6, 6.6), red)  # shoulder
        m.box(b, (x + 0.3, 18.5, -3.4), (4.4, 10, 4.8), red)
        m.box(b, (x, 13.6, -3.7), (5.0, 6.0, 5.4), red)  # forearm
        m.box(b, (x - 0.15, 14.6, -3.85), (5.3, 1.4, 5.7), pants)  # wristband
        m.box(b, (x - 0.1, 9.8, -3.9), (5.2, 4.0, 5.8), red)  # fist
    for b, x in (("right_arm_lower", 7.6), ("left_arm_lower", -11.6)):
        m.box(b, (x, 16.0, 0.6), (4.0, 10.6, 4.6), red)
        m.box(b, (x - 0.2, 11.6, 0.4), (4.4, 4.8, 5.0), red)
        m.box(b, (x - 0.35, 12.6, 0.25), (4.7, 1.2, 5.3), pants)
        m.box(b, (x - 0.25, 8.2, 0.3), (4.5, 3.6, 5.2), red)
    return m



def humanoid_bones(m, hip, shoulder_y, shoulder_x, leg_x, neck_y=None):
    m.bone("body", (0, hip, 0))
    m.bone("head", (0, neck_y or shoulder_y + 1, 0), "body")
    m.bone("right_arm", (shoulder_x, shoulder_y, 0), "body")
    m.bone("left_arm", (-shoulder_x, shoulder_y, 0), "body")
    m.bone("right_leg", (leg_x, hip, 0))
    m.bone("left_leg", (-leg_x, hip, 0))


def chest_omnitrix(m, bone, x, y, z, size=3.0):
    c = m.box(bone, (x - size / 2, y - size / 2, z - 0.6), (size, size, 0.6), flat("0d0e11"))
    m.decal(on(c, "north", omnitrix_symbol()))
    return c


# ------------------------------------------------------------------ Wildmutt
def wildmutt():
    m = Model("wildmutt", 256, 256)
    fur = skin("e2791d", "9c4610", "f6a54a", 0.32, 61)
    belly = skin("f0a256", "c06a22", "fbc78a", 0.4, 62)
    bone_w, dark = flat("efe7d2", 0.05), flat("2a1208", 0.05)
    m.bone("body", (0, 14, 0))
    m.bone("head", (0, 17, -8), "body")
    m.bone("tail", (0, 17, 9), "body")
    for b, x, z in (("right_arm", 4, -6), ("left_arm", -4, -6), ("right_leg", 4, 6), ("left_leg", -4, 6)):
        m.bone(b, (x, 14, z))
    m.box("body", (-5.5, 10, -8.5), (11, 9, 17), fur)
    m.box("body", (-6.2, 11, -9.5), (12.4, 9.5, 7), fur)  # heavy shoulders
    m.box("body", (-4.5, 9.4, -6), (9, 1, 12), belly)
    for z in (-6, -2, 2, 6):
        m.box("body", (-0.6, 19 + (1 if z < 0 else 0), z), (1.2, 2.2, 1.6), bone_w)  # back spines
    collar = m.box("body", (-6.4, 13.5, -10.0), (12.8, 2.6, 1.0), flat("17181c"))
    chest_omnitrix(m, "body", 0, 14.8, -10.0, 2.4)
    # eyeless head: big snout, nostril gills, teeth
    m.box("head", (-4.2, 13, -16.5), (8.4, 7, 8), fur)
    m.box("head", (-3.4, 12.8, -20.5), (6.8, 4.2, 4.5), fur)  # snout
    m.box("head", (-3.2, 11.2, -20.2), (6.4, 1.6, 4.2), belly)  # lower jaw
    m.box("head", (-3.0, 12.6, -20.6), (6.0, 0.6, 3.8), bone_w)  # teeth
    for x in (2.6, -3.8):
        m.box("head", (x, 15.2, -15.5), (1.2, 3.2, 4.5), dark)  # gill slits
    m.box("head", (-2.4, 16.8, -20.6), (4.8, 0.8, 0.3), dark)
    m.box("tail", (-1.2, 15, 8.5), (2.4, 2.4, 6), fur)
    for b, x, z in (("right_arm", 1.4, -8), ("left_arm", -6.4, -8), ("right_leg", 1.4, 4), ("left_leg", -6.4, 4)):
        m.box(b, (x, 1.5, z), (5, 11, 4.6), fur)
        m.box(b, (x - 0.3, 0, z - 1.0), (5.6, 2, 5.8), fur)
        for i in range(3):
            m.box(b, (x + 0.3 + i * 1.7, 0, z - 1.6), (1.0, 1.0, 0.8), bone_w)  # claws
    return m


# ------------------------------------------------------------------ Diamondhead
def diamondhead():
    m = Model("diamondhead", 256, 256)
    cry = crystal()
    cry2 = crystal(("14573a", "238a5a", "3fc07f", "8fe9bd"), 0.9, 33)
    suit = flat("15171b", 0.05)
    humanoid_bones(m, 13, 25, 6.2, 2.5, neck_y=27)
    for b, x in (("right_leg", 0.4), ("left_leg", -4.8)):
        m.box(b, (x, 0, -2.3), (4.4, 13, 4.6), suit)
        m.box(b, (x - 0.2, 0, -3.0), (4.8, 2.6, 5.6), cry)
    m.box("body", (-5.2, 13, -2.8), (10.4, 14, 5.6), suit)
    m.box("body", (-5.4, 21.5, -3.1), (10.8, 5.5, 6.2), cry)  # crystal chest
    m.box("body", (-0.6, 13, -2.95), (1.2, 8.5, 0.2), flat("e9ecea", 0.03))
    chest_omnitrix(m, "body", 0, 18.5, -2.8, 2.8)
    for lo, size in (((-3.2, 25.5, 2.5), (2.2, 5, 2.2)), ((1.0, 24.5, 2.6), (2.0, 6.5, 2.0)),
                     ((-1.0, 22.0, 2.8), (2.0, 4.5, 2.2))):
        m.box("body", lo, size, cry2)  # back shards
    for b, x in (("right_arm", 5.2), ("left_arm", -9.4)):
        m.box(b, (x, 13, -2.1), (4.2, 13, 4.2), cry)
        m.box(b, (x - 0.4, 22.5, -2.8), (5.0, 5.0, 5.6), cry2)  # shoulder crystal
        m.box(b, (x + 1.0, 27.5, -1.4), (2.6, 2.6, 2.8), cry2)
    # faceted, tapering head
    m.box("head", (-3.6, 27, -3.4), (7.2, 6, 6.8), cry)
    m.box("head", (-2.8, 33, -2.6), (5.6, 2.4, 5.2), cry)
    m.box("head", (-1.8, 35.4, -1.6), (3.6, 2.2, 3.2), cry2)
    m.box("head", (-0.8, 37.6, -0.6), (1.6, 1.6, 1.2), cry2)
    for x in (0.8, -2.8):
        m.box("head", (x, 29.6, -3.6), (2.0, 1.1, 0.25), flat("0b3622", 0.03))
    return m


# ------------------------------------------------------------------ XLR8
def xlr8():
    m = Model("xlr8", 256, 256)
    blue, dark = skin("2851b8", "142a66", "4f7fe0", 0.4, 71), flat("101116", 0.05)
    visor = metal("1a1d26", 1.5, 72, brushed=False)
    humanoid_bones(m, 12, 23, 5, 2.4, neck_y=24)
    m.bone("tail", (0, 13, 2.5), "body")
    for b, x in (("right_leg", 0.6), ("left_leg", -4.2)):
        m.box(b, (x, 3.2, -1.8), (3.6, 9, 3.6), dark)
        m.box(b, (x + 0.3, 6, -2.2), (3.0, 4.5, 0.6), blue)
        m.box(b, (x - 0.1, 0, -2.4), (3.8, 3.2, 4.8), metal("23262e"))  # roller ball feet
    m.box("body", (-4.2, 12, -2.4), (8.4, 11, 4.8), dark)
    chest = m.box("body", (-3.8, 16, -2.8), (7.6, 7, 0.5), blue)
    chest_omnitrix(m, "body", 0, 19.4, -2.8, 2.6)
    for i, (z, w) in enumerate(((2.4, 4.4), (8.0, 3.4), (13.0, 2.2), (17.0, 1.2))):
        seg = m.box("tail", (-w / 2, 13 - i * 0.6, z), (w, w * 0.8, 5.6), blue if i % 2 == 0 else dark)
    for b, x in (("right_arm", 4.2), ("left_arm", -7.4)):
        m.box(b, (x, 13, -1.6), (3.2, 10.5, 3.2), blue)
        for y in (15.2, 18.2):
            m.box(b, (x - 0.15, y, -1.75), (3.5, 0.8, 3.5), dark)
        for i in range(3):
            m.box(b, (x + 0.2 + i * 1.0, 11.6, -1.4), (0.6, 1.4, 0.6), flat("e8ecf2"))
    # helmet with a visor
    m.box("head", (-3.6, 23.5, -3.6), (7.2, 7.2, 7.2), blue)
    m.box("head", (-3.0, 26.6, -7.2), (6.0, 3.0, 3.8), blue)  # snout of the helmet
    m.box("head", (-3.8, 26.2, -4.1), (7.6, 2.8, 0.7), visor)
    m.box("head", (-2.4, 23.6, -6.8), (4.8, 3.0, 3.4), dark)
    for x in (1.0, -2.6):
        m.box("head", (x, 27.0, -4.25), (1.6, 0.9, 0.2), glow("4dff7a", "d8ffe2"), ao=False)
    m.box("head", (-0.5, 30.7, -3.0), (1.0, 0.8, 6.2), dark)  # helmet ridge
    return m


# ------------------------------------------------------------------ Grey Matter
def greymatter():
    m = Model("greymatter", 128, 128)
    grey, suit = skin("8f969c", "5c6267", "b6bcc1", 0.5, 81), flat("16171b", 0.05)
    humanoid_bones(m, 4, 7.5, 2.2, 1.0, neck_y=8)
    for b, x in (("right_leg", 0.2), ("left_leg", -1.8)):
        m.box(b, (x, 0, -0.9), (1.6, 4, 1.8), grey)
        m.box(b, (x - 0.3, 0, -1.8), (2.2, 0.7, 2.8), grey)
    m.box("body", (-2.0, 4, -1.3), (4.0, 4.2, 2.6), suit)
    m.box("body", (-0.4, 4, -1.4), (0.8, 4.2, 0.2), flat("e5e7ea"))
    chest_omnitrix(m, "body", 0, 6.6, -1.3, 1.3)
    for b, x in (("right_arm", 2.0), ("left_arm", -3.2)):
        m.box(b, (x, 3.6, -0.6), (1.2, 4.2, 1.2), grey)
    # oversized head with big green eyes
    m.box("head", (-3.6, 8, -3.2), (7.2, 5.6, 6.0), grey)
    m.box("head", (-3.2, 13.6, -2.6), (6.4, 0.8, 5.0), grey)
    for x in (0.4, -3.2):
        e = m.box("head", (x, 9.8, -3.6), (2.8, 2.6, 0.5), flat("2fd257", 0.03))
        m.decal(on(e, "north", lambda x_, y_, w, h: (np.hypot(x_ - w * 0.55, y_ - h * 0.45) < 0.55, np.array([0.05, 0.08, 0.06]), 0)))
    m.box("head", (-1.2, 8.8, -3.3), (2.4, 0.3, 0.2), flat("3b3f43"))
    return m


# ------------------------------------------------------------------ Stinkfly
def stinkfly():
    m = Model("stinkfly", 256, 256)
    green = skin("6fae2c", "3d6a17", "a8d85a", 0.45, 91)
    yellow = skin("d8cf3a", "988f1e", "f2ea7a", 0.5, 92)
    dark, wing = flat("1d2112", 0.05), flat("bfe8ff", 0.04)
    m.bone("body", (0, 14, 0))
    m.bone("head", (0, 16, -5), "body")
    m.bone("tail", (0, 13, 6), "body")
    m.bone("right_wing", (2, 18, 0), "body")
    m.bone("left_wing", (-2, 18, 0), "body")
    for b, x, z in (("right_arm", 2, -3), ("left_arm", -2, -3), ("right_leg", 2, 3), ("left_leg", -2, 3)):
        m.bone(b, (x, 11, z), "body")
    m.box("body", (-3.2, 10.5, -5), (6.4, 6.5, 10), green)  # thorax
    m.box("body", (-2.6, 10.0, -4.5), (5.2, 0.6, 9), yellow)
    chest_omnitrix(m, "body", 0, 14.2, -5.0, 2.4)
    for i, (z, w, h) in enumerate(((5, 5.6, 5.4), (9.5, 4.4, 4.4), (13.4, 3.0, 3.2))):
        m.box("tail", (-w / 2, 11 + (5.4 - h) / 2, z), (w, h, 4.5), yellow if i % 2 else green)
    m.box("tail", (-0.4, 12.1, 17.8), (0.8, 0.8, 2.2), dark)  # stinger
    # head with four eyes on stalks
    m.box("head", (-2.6, 12.0, -9.5), (5.2, 5.0, 5.0), green)
    m.box("head", (-2.0, 11.3, -10.4), (4.0, 1.3, 1.6), dark)  # mandibles
    for x, y, h in ((1.3, 17, 4.0), (-2.3, 17, 4.0), (2.0, 16.4, 2.6), (-3.0, 16.4, 2.6)):
        m.box("head", (x, y, -8.4 if h > 3 else -9.0), (1.0, h, 1.0), green)
        m.box("head", (x - 0.5, y + h, -8.9 if h > 3 else -9.5), (2.0, 2.0, 2.0), glow("e9f25a", "ffffff"), ao=False)
    for b, x in (("right_arm", 2.6), ("left_arm", -3.6), ("right_leg", 2.6), ("left_leg", -3.6)):
        z = -3.5 if "arm" in b else 2.5
        m.box(b, (x, 3, z), (1.0, 8.5, 1.0), dark)
        m.box(b, (x - 0.3, 2.0, z - 0.6), (1.6, 1.2, 2.0), green)
    for b, x in (("right_wing", 2.0), ("left_wing", -16.0)):
        m.box(b, (x, 17.0, -2.5), (14, 0.25, 7), wing, alpha=0.55, ao=False)
        m.box(b, (x, 17.3, 1.5), (11, 0.25, 6), wing, alpha=0.55, ao=False)
    return m


# ------------------------------------------------------------------ Ripjaws
def ripjaws():
    m = Model("ripjaws", 256, 256)
    pale = skin("b8c6cf", "6f8290", "dde6ec", 0.4, 101)
    dark, suit = skin("3c4a55", "1f2830", "5a6b78", 0.5, 102), flat("17191d", 0.05)
    teeth = flat("f4f2e8", 0.03)
    humanoid_bones(m, 12, 24, 5.6, 2.2, neck_y=25)
    m.bone("tail", (0, 12, 0))
    m.box("tail", (-4.0, 6, -2.4), (8, 6.5, 4.8), pale)
    m.box("tail", (-3.0, 2, -1.6), (6, 4.5, 3.4), pale)
    m.box("tail", (-1.6, 0, -1.0), (3.2, 2.5, 2.4), dark)
    m.box("tail", (-5.0, 0, -0.3), (10, 2.4, 0.6), dark)  # tail fin
    for b in ("right_leg", "left_leg"):
        del m.bones[b]
    m.box("body", (-4.8, 12, -2.6), (9.6, 12.5, 5.2), suit)
    m.box("body", (-0.6, 12, -2.75), (1.2, 12.5, 0.2), flat("e5e8ea"))
    chest_omnitrix(m, "body", 0, 21.0, -2.6, 2.6)
    m.box("body", (-0.4, 18, 2.6), (0.8, 6, 3.0), dark)  # dorsal fin
    for b, x in (("right_arm", 4.8), ("left_arm", -8.4)):
        m.box(b, (x, 12.5, -1.8), (3.6, 11.5, 3.6), pale)
        m.box(b, (x + 3.6 if x > 0 else x - 0.6, 15, -0.5), (0.6, 5, 2.6), dark)  # arm fins
    # head: huge underbite with teeth
    m.box("head", (-3.6, 27.5, -3.4), (7.2, 5.6, 6.8), pale)
    m.box("head", (-4.2, 24.3, -5.6), (8.4, 3.4, 8.2), dark)  # lower jaw
    for i in range(6):
        m.box("head", (-3.7 + i * 1.3, 27.6, -5.4), (0.8, 1.2, 0.6), teeth)
        m.box("head", (-3.4 + i * 1.3, 27.0, -5.0), (0.7, 0.6, 0.5), teeth)
    m.box("head", (-3.4, 27.1, -3.9), (6.8, 0.6, 0.5), flat("1a0c10"))
    for x in (1.0, -2.6):
        m.box("head", (x, 30.0, -3.6), (1.6, 1.2, 0.25), flat("f2f4f5"))
        m.box("head", (x + 0.5, 30.1, -3.7), (0.7, 1.0, 0.2), flat("0b0d10"))
    for x in (3.6, -4.6):
        m.box("head", (x, 28.5, -1.0), (1.0, 3.6, 3.6), dark)  # head fins
    return m


# ------------------------------------------------------------------ Upgrade
def upgrade():
    m = Model("upgrade", 256, 256)
    body = circuitry()
    smooth = flat("111317", 0.05)
    humanoid_bones(m, 12, 23, 4.8, 2.0, neck_y=24)
    for b, x in (("right_leg", 0.3), ("left_leg", -3.7)):
        m.box(b, (x, 0, -1.7), (3.4, 12, 3.4), body)
    m.box("body", (-4.0, 12, -2.2), (8.0, 11.5, 4.4), body)
    m.box("body", (-3.6, 17.5, -2.6), (7.2, 5.5, 0.5), smooth)
    chest_omnitrix(m, "body", 0, 20.2, -2.6, 2.6)
    for b, x in (("right_arm", 4.0), ("left_arm", -7.0)):
        m.box(b, (x, 12.5, -1.5), (3.0, 11, 3.0), body)
    # smooth dome head, single eye
    m.box("head", (-3.4, 23.5, -3.4), (6.8, 7.0, 6.8), smooth)
    m.box("head", (-2.6, 30.5, -2.6), (5.2, 1.0, 5.2), smooth)
    eye = m.box("head", (-2.0, 25.6, -3.7), (4.0, 3.6, 0.3), flat("0b0c0f"))
    m.decal(on(eye, "north", omnitrix_symbol(r=1.75, ring="3dff4a", face="0b0c0f")))
    m.box("head", (-0.25, 29.5, -3.55), (0.5, 2.6, 0.2), glow("3dff4a", "d8ffe2"), ao=False)
    return m


# ------------------------------------------------------------------ Ghostfreak
def ghostfreak():
    m = Model("ghostfreak", 256, 256)
    pale = skin("dfe2e8", "8d93a1", "ffffff", 0.35, 111)
    black = flat("16141b", 0.05)
    humanoid_bones(m, 12, 24, 5.4, 2.0, neck_y=25)
    for b in ("right_leg", "left_leg"):
        del m.bones[b]
    m.bone("tail", (0, 12, 0))
    torso = m.box("body", (-4.4, 12, -2.4), (8.8, 12, 4.8), pale, alpha=0.88)
    for f in ("north", "south"):
        m.decal(on(torso, f, lambda x, y, w, h: (
            soft(np.abs(((x - w / 2) * 0.8 + y) % 3.2 - 1.6) - 0.35, 0.15), hexrgb("16141b"), 0)))
    chest_omnitrix(m, "body", 0, 19.5, -2.4, 2.6)
    m.box("tail", (-3.6, 6, -2.0), (7.2, 6.2, 4.0), pale, alpha=0.8)
    m.box("tail", (-2.4, 2, -1.4), (4.8, 4.2, 2.8), pale, alpha=0.7)
    m.box("tail", (-1.0, -0.5, -0.6), (2.0, 2.6, 1.6), pale, alpha=0.6)
    for b, x in (("right_arm", 4.4), ("left_arm", -7.8)):
        m.box(b, (x, 12.5, -1.7), (3.4, 11.5, 3.4), pale, alpha=0.88)
        m.box(b, (x - 0.1, 15.0, -1.8), (3.6, 1.0, 3.6), black)
        for i in range(3):
            m.box(b, (x + 0.3 + i * 1.0, 10.8, -1.2), (0.6, 1.8, 0.6), black)  # claws
    m.box("head", (-3.8, 24, -3.6), (7.6, 7.6, 7.2), pale, alpha=0.9)
    eye = m.box("head", (-1.9, 26.6, -3.9), (3.8, 3.4, 0.3), flat("10110f"))
    m.decal(on(eye, "north", lambda x, y, w, h: (soft(np.hypot(x - w / 2, y - h / 2) - 1.2, 0.2), hexrgb("5dff6a"), 1.0)))
    for x, y in ((-3.8, 30.2), (2.6, 29.0), (-1.0, 31.3)):
        m.box("head", (x, y, -3.75), (1.2, 2.0, 0.2), black)  # black stripes
    return m


# ------------------------------------------------------------------ painters shared by batch 1
def spikes(color, period=2.4, thick=1.3, emissive=0.0):
    """Horizontal bands with triangular teeth hanging from each band (Ditto's markings)."""
    c = hexrgb(color)

    def painter(x, y, w, h):
        ly = y % period
        tooth = np.abs(((x / period) % 1.0) - 0.5) * 2  # 0 at the tooth centre, 1 at its edges
        return soft(ly - thick * (1.1 - tooth * 0.9), 0.12), c, emissive
    return painter


def pupil_eye(iris, white="e9f5d8", emissive=0.45, pupil_r=0.34):
    """A round eye: pale sclera, coloured iris, black pupil. Coordinates scale with the face."""
    ir, wh, bk = hexrgb(iris), hexrgb(white), hexrgb("0a0d09")

    def painter(x, y, w, h):
        dx, dy = (x / w - 0.5) * 2, (y / h - 0.5) * 2
        d = np.hypot(dx, dy)
        col = np.where((d < 0.72)[:, None], ir, wh)
        col = np.where((d < pupil_r)[:, None], bk, col)
        return soft(d - 0.98, 0.1), col, emissive * (d < 0.72)
    return painter


# ------------------------------------------------------------------ Cannonbolt
def cannonbolt():
    m = Model("cannonbolt", 256, 256)
    dark = skin("2d2f36", "17181c", "4b4f5a", 0.4, 121)
    cream = skin("efe6cf", "b9ad90", "fffbee", 0.35, 122)
    gold = metal("d9a62a", 0.8, 123)
    claw = flat("101014", 0.05, seed=124)
    D = -2.8  # the legs are short, so the whole ball sits this much lower

    def B(bone, x, y, z, w, h, d, mat, **kw):
        return m.box(bone, (x, y + D, z), (w, h, d), mat, **kw)

    def S(br, bl, x, y, z, w, h, d, mat, **kw):
        return m.sym(br, bl, (x, y + D, z), (w, h, d), mat, **kw)

    # the body bone sits at the centre of the shell so the roll can spin the whole ball
    m.bone("body", (0, 16 + D, 0))
    m.bone("head", (0, 22 + D, -2), "body")
    m.bone("right_arm", (10.8, 22 + D, 0), "body")
    m.bone("left_arm", (-10.8, 22 + D, 0), "body")
    m.bone("right_leg", (5.4, 7.0, 0), "body")
    m.bone("left_leg", (-5.4, 7.0, 0), "body")

    # legs: short, wide and apart, with cream shin plates in gold rims
    m.sym("right_leg", "left_leg", (2.4, 2.0, -2.8), (6.0, 6.4, 5.6), dark)
    m.sym("right_leg", "left_leg", (2.0, 0.0, -5.4), (7.0, 2.2, 8.2), dark)  # foot
    m.sym("right_leg", "left_leg", (2.5, 2.2, -3.2), (5.8, 5.2, 0.5), gold)
    m.sym("right_leg", "left_leg", (3.0, 2.7, -3.6), (4.8, 4.2, 0.6), cream)

    # the ball: a stepped sphere, widest at the belly, tapered at the hips and the top
    B("body", -5.0, 7.0, -4.2, 10.0, 3.2, 8.4, dark)
    B("body", -7.2, 10.0, -5.6, 14.4, 3.4, 11.2, dark)
    B("body", -9.0, 13.2, -6.6, 18.0, 5.8, 13.2, dark)
    B("body", -7.2, 18.8, -5.6, 14.4, 3.2, 11.2, dark)
    B("body", -5.0, 21.8, -4.2, 10.0, 2.6, 8.4, dark)
    B("body", -6.2, 11.0, -7.5, 12.4, 9.2, 1.2, dark)  # belly layer in front
    chest_omnitrix(m, "body", 0, 16.0 + D, -7.5, 3.6)
    # cream shell plates wrapped round the front flanks, rimmed in gold
    S("body", "body", 8.6, 12.4, -6.2, 0.8, 7.6, 7.4, gold)
    S("body", "body", 9.0, 12.9, -5.8, 1.2, 6.6, 6.6, cream)
    S("body", "body", 6.6, 9.6, -5.4, 0.7, 3.6, 5.4, gold)
    S("body", "body", 7.0, 10.0, -5.0, 1.0, 2.8, 4.6, cream)
    # broad stepped hunch behind the head, flaring past the torso, cream plates in gold rims
    for y, h, w, z, d in ((8.0, 4.0, 11.0, 4.6, 3.8), (11.6, 5.0, 22.0, 4.8, 5.2),
                          (16.4, 5.0, 23.0, 4.2, 5.8), (21.0, 4.2, 19.0, 3.0, 6.2),
                          (24.8, 3.2, 13.0, 2.0, 6.4), (27.4, 2.0, 8.0, 1.6, 5.6)):
        B("body", -w / 2 - 0.4, y - 0.4, z - 0.2, w + 0.8, 0.9, d + 0.4, gold)
        B("body", -w / 2, y, z, w, h, d, cream)
    B("body", -0.9, 8.0, 10.6, 1.8, 21.0, 0.4, gold)  # spine ridge

    # shoulder plates: big, overhanging forward, rising above the head
    S("right_arm", "left_arm", 7.1, 21.0, -8.1, 8.8, 0.9, 10.2, gold)
    S("right_arm", "left_arm", 7.4, 21.8, -7.8, 8.0, 4.4, 9.4, cream)
    S("right_arm", "left_arm", 8.1, 25.7, -6.5, 6.8, 0.6, 7.8, gold)
    S("right_arm", "left_arm", 8.4, 26.1, -6.2, 6.2, 2.3, 7.2, cream)
    # arms: thick plated forearms, dark clawed hands
    S("right_arm", "left_arm", 10.0, 11.0, -2.4, 4.4, 10.0, 4.8, dark)
    S("right_arm", "left_arm", 9.7, 15.6, -2.9, 5.0, 0.7, 5.8, gold)
    S("right_arm", "left_arm", 10.3, 11.6, -3.0, 3.8, 3.8, 0.6, cream)
    S("right_arm", "left_arm", 9.7, 11.3, -2.8, 4.8, 4.4, 0.4, gold)
    S("right_arm", "left_arm", 10.2, 7.8, -2.6, 3.8, 3.4, 5.2, dark)  # fist
    for i in range(3):
        S("right_arm", "left_arm", 10.3 + i * 1.2, 6.0, -2.5, 0.9, 2.0, 1.0, claw)

    # head sunk into the chest: jaw in front, low cream brow plate, small green eyes
    B("head", -3.8, 19.8, -8.2, 7.6, 5.6, 6.6, dark)
    B("head", -4.5, 25.0, -7.8, 9.0, 0.6, 9.8, gold)
    B("head", -4.2, 25.5, -7.5, 8.4, 1.8, 9.2, cream)
    for x in (0.6, -3.6):
        B("head", x, 22.6, -8.55, 3.0, 2.0, 0.4, glow("26a845", "8fe89c"), ao=False)
    B("head", -1.6, 20.4, -8.45, 3.2, 0.5, 0.3, flat("0c0c0f"))  # mouth line
    return m


# ------------------------------------------------------------------ Wildvine
def wildvine():
    m = Model("wildvine", 256, 256)
    green = skin("4f9a2e", "2c5c18", "86cc4a", 0.38, 131)
    vine = skin("2f6a1e", "17380d", "528f31", 0.5, 132)
    pod = skin("8b7a33", "52471a", "bda851", 0.4, 133)
    petal = skin("b7d84a", "7e9f26", "e0f58a", 0.35, 134)
    tooth = flat("f1efc4", 0.04, seed=136)
    humanoid_bones(m, 21, 35, 5.8, 2.6, neck_y=36)
    # long thin vine legs with knots, a gap between them
    for b, x in (("right_leg", 1.2), ("left_leg", -4.0)):
        m.box(b, (x, 0.0, -1.4), (2.8, 21.4, 2.8), vine)
        for y in (5.0, 11.0, 16.5):
            m.box(b, (x - 0.25, y, -1.65), (3.3, 1.0, 3.3), green)
        m.box(b, (x - 0.5, 0.0, -2.8), (3.8, 1.4, 4.2), vine)  # root-like foot
    # torso: narrow waist, broader chest, dark neck
    m.box("body", (-2.4, 21.0, -1.8), (4.8, 6.2, 3.6), green)
    m.box("body", (-2.1, 21.0, -2.05), (4.2, 1.6, 0.5), vine)  # waist wrap
    m.box("body", (-3.6, 27.0, -2.2), (7.2, 8.0, 4.4), green)
    m.box("body", (-3.0, 26.6, -1.9), (6.0, 1.2, 3.8), vine)  # chest-to-waist taper
    m.box("body", (-0.3, 22.0, -2.3), (0.6, 4.0, 0.3), vine)  # midrib
    m.box("body", (-1.8, 34.6, -1.8), (3.6, 2.2, 3.6), vine)  # neck
    chest_omnitrix(m, "body", 0, 31.2, -2.2, 3.0)
    # dark green back with big seed pods sticking out behind the shoulders
    m.box("body", (-2.6, 22.0, 2.0), (5.2, 13.0, 2.6), vine)
    for x, y, z in ((6.4, 32.0, 2.0), (-10.4, 32.0, 2.0), (5.0, 24.5, 2.0), (-9.0, 24.5, 2.0)):
        m.box("body", (x, y, z), (4.0, 5.0, 4.0), pod)
        m.box("body", (x + 1.0, y + 5.0, z + 1.0), (2.0, 1.2, 2.0), petal)  # pod tip
        m.box("body", (x + 1.0, y - 0.8, z + 1.0), (2.0, 0.8, 2.0), vine)  # stem
    # arms: out from the torso, thin and long, with four splayed finger boxes
    for b, sx in (("right_arm", 1), ("left_arm", -1)):
        def X(x, w):
            return x if sx > 0 else -x - w
        m.box(b, (X(5.0, 2.8), 17.0, -1.4), (2.8, 19.0, 2.8), vine)
        for y in (22.0, 28.0):
            m.box(b, (X(4.75, 3.3), y, -1.65), (3.3, 1.0, 3.3), green)
        m.box(b, (X(4.9, 3.0), 14.6, -1.5), (3.0, 2.6, 3.0), green)  # hand
        m.box(b, (X(4.3, 4.2), 34.2, -2.2), (4.2, 3.2, 4.4), green)  # shoulder bulb
        for i, shift in enumerate((-1.2, -0.4, 0.4, 1.2)):
            fx = 5.0 + i * 0.75
            m.box(b, (X(fx, 0.9), 12.2, -0.9), (0.9, 2.6, 0.9), vine)
            m.box(b, (X(fx + shift, 0.9), 9.6, -0.9), (0.9, 2.8, 0.9), vine)
    # flytrap head: two big angled pod flaps with teeth cupping one huge eye
    m.box("head", (-3.6, 36.0, -3.6), (7.2, 5.6, 7.2), vine)
    eye = m.box("head", (-3.2, 36.6, -3.95), (6.4, 4.4, 0.4), flat("c6ea3a", 0.04))
    m.decal(on(eye, "north", pupil_eye("e3f53a", white="f4ffb0", emissive=0.55, pupil_r=0.3)))
    for i in range(6):  # 12 px tall, leaning out about 25 degrees
        x = 3.2 + i * 0.95
        y = 36.6 + i * 2.0
        m.box("head", (x, y, -4.4), (2.0, 2.2, 8.4), petal)
        m.box("head", (-x - 2.0, y, -4.4), (2.0, 2.2, 8.4), petal)
        if i >= 1:
            m.box("head", (x - 0.8, y + 0.4, -4.4), (0.8, 1.0, 1.0), tooth)
            m.box("head", (-x + 0.0, y + 0.4, -4.4), (0.8, 1.0, 1.0), tooth)
            m.box("head", (x - 0.8, y + 0.4, 2.8), (0.8, 1.0, 1.0), tooth)
            m.box("head", (-x + 0.0, y + 0.4, 2.8), (0.8, 1.0, 1.0), tooth)
    m.box("head", (-0.8, 41.0, -0.8), (1.6, 2.4, 1.6), green)  # stamen
    return m


# ------------------------------------------------------------------ Ditto
def ditto():
    m = Model("ditto", 128, 128)
    white = skin("f2f3f1", "bfc3c4", "ffffff", 0.45, 141)
    black = flat("141417", 0.05)
    humanoid_bones(m, 5, 10.5, 3.0, 1.3, neck_y=11)
    for b, x in (("right_leg", 0.2), ("left_leg", -2.6)):
        leg = m.box(b, (x, 0, -1.2), (2.4, 5.2, 2.4), white)
        m.decal(on(leg, "north", spikes("141417", 2.0, 0.9)))
        m.box(b, (x - 0.2, 0, -1.9), (2.8, 1.1, 3.4), black)
    body = m.box("body", (-2.8, 5, -1.7), (5.6, 6.2, 3.4), white)
    for f in ("north", "south"):
        m.decal(on(body, f, spikes("141417", 2.0, 1.2)))
    chest_omnitrix(m, "body", 0, 8.6, -1.7, 2.2)
    for i in range(3):
        m.box("body", (-0.7, 6.0 + i * 1.8, 1.7), (1.4, 1.2, 1.0 + (i % 2) * 0.6), black)  # back spikes
    for b, x in (("right_arm", 2.8), ("left_arm", -4.4)):
        arm = m.box(b, (x, 5.4, -0.8), (1.6, 5.6, 1.6), white)
        m.decal(on(arm, "north", spikes("141417", 1.8, 0.8)))
        m.box(b, (x - 0.1, 4.6, -0.9), (1.8, 1.2, 1.8), black)
    # big round head with huge green eyes and spiky black markings
    head = m.box("head", (-4.4, 11.0, -4.2), (8.8, 7.6, 8.4), white)
    m.box("head", (-3.6, 18.4, -3.4), (7.2, 0.8, 6.8), white)
    for f in ("north", "south", "east", "west"):
        m.decal(on(head, f, spikes("141417", 2.2, 1.0)))
    for x in (0.5, -3.7):
        e = m.box("head", (x, 12.6, -4.5), (3.2, 3.6, 0.4), flat("2fd257", 0.03))
        m.decal(on(e, "north", pupil_eye("2fd257", white="a8f5b8", emissive=0.5, pupil_r=0.3)))
    m.box("head", (-1.0, 11.5, -4.45), (2.0, 0.4, 0.2), black)  # mouth
    for x, y, h in ((-3.2, 19.2, 2.6), (-0.6, 19.2, 3.4), (2.0, 19.2, 2.6)):
        m.box("head", (x, y, -0.6), (1.2, h, 1.2), black)  # head spikes
    return m


# ------------------------------------------------------------------ Eye Guy
def eyeguy():
    m = Model("eyeguy", 256, 256)
    orange = skin("e8982a", "b36212", "f7c45a", 0.38, 151)
    dark = skin("b8681a", "7d430e", "d98d34", 0.4, 152)
    humanoid_bones(m, 13, 26, 6.6, 2.7, neck_y=27)
    eye_paint = pupil_eye("39d65a", white="e8f7c8", emissive=0.4, pupil_r=0.3)

    def eyes(bone, spots, face="north", size=1.6):
        """Small eyes standing on a face of the body part (thin cubes with a painted eye)."""
        for (x, y, z) in spots:
            if face in ("north", "south"):
                lo, sz = (x, y, z - 0.3 if face == "north" else z), (size, size, 0.3)
            else:
                lo, sz = (x - 0.3 if face == "west" else x, y, z), (0.3, size, size)
            c = m.box(bone, lo, sz, flat("39d65a", 0.03))
            m.decal(on(c, face, eye_paint))

    # stocky legs
    for b, x in (("right_leg", 0.2), ("left_leg", -5.2)):
        m.box(b, (x, 2.0, -2.5), (5.0, 11.2, 5.0), orange)
        m.box(b, (x - 0.3, 0, -3.2), (5.6, 2.4, 6.4), dark)
    eyes("right_leg", [(1.4, 8.0, -2.5), (2.6, 4.5, -2.5)])
    eyes("left_leg", [(-3.4, 8.0, -2.5), (-4.6, 4.5, -2.5)])
    eyes("right_leg", [(5.2, 7.0, -0.8)], "east")
    eyes("left_leg", [(-5.2, 7.0, -0.8)], "west")
    # broad torso with one big chest eye (the Omnitrix is its pupil)
    m.box("body", (-5.8, 13, -3.2), (11.6, 14, 6.4), orange)
    m.box("body", (-6.2, 13, -3.4), (12.4, 3.2, 6.8), dark)  # belt band
    chest = m.box("body", (-3.6, 17.6, -3.7), (7.2, 7.2, 0.5), flat("39d65a", 0.03))
    ring = pupil_eye("39d65a", white="e8f7c8", emissive=0.45, pupil_r=0.0)
    sym = omnitrix_symbol(r=1.9, ring="3a3f47", face="0d0e11")

    def chest_eye(x, y, w, h):
        a, col, e = ring(x, y, w, h)
        a2, col2, e2 = sym(x, y, w, h)
        col = col * (1 - a2[:, None]) + col2 * a2[:, None]
        return a, col, np.maximum(e * (1 - a2), e2)
    m.decal(on(chest, "north", chest_eye))
    eyes("body", [(-5.0, 14.8, -3.2), (3.4, 14.8, -3.2), (-5.2, 22.5, -3.2), (3.6, 22.5, -3.2),
                  (-0.8, 14.2, -3.2)])
    eyes("body", [(-4.4, 16.0, 3.2), (-1.6, 20.0, 3.2), (1.4, 24.0, 3.2), (-4.0, 24.4, 3.2),
                  (2.4, 16.4, 3.2)], "south")
    # arms: many small eyes
    for b, x, side in (("right_arm", 5.8, "east"), ("left_arm", -10.2, "west")):
        m.box(b, (x, 14.0, -2.2), (4.4, 12.4, 4.4), orange)
        m.box(b, (x - 0.2, 12.0, -2.4), (4.8, 3.0, 4.8), dark)  # fist
        m.box(b, (x - 0.3, 23.4, -2.8), (5.0, 3.4, 5.6), dark)  # shoulder
        eyes(b, [(x + 1.4, 20.0, -2.2), (x + 1.4, 16.0, -2.2)])
        eyes(b, [(x + 4.4 if side == "east" else x, 18.0, -0.8)], side)
        eyes(b, [(x + 1.4, 18.0, 2.2)], "south")
    # small head: three eyes and a mouth line
    m.box("head", (-3.2, 27.0, -3.0), (6.4, 5.6, 6.0), orange)
    m.box("head", (-2.6, 32.6, -2.4), (5.2, 0.8, 4.8), orange)
    eyes("head", [(-2.6, 29.6, -3.0), (1.0, 29.6, -3.0)], "north", 1.8)
    eyes("head", [(-0.8, 31.2, -3.0)], "north", 1.5)
    m.box("head", (-1.8, 27.8, -3.15), (3.6, 0.5, 0.2), flat("3b1d08"))
    eyes("head", [(3.2, 29.0, -0.8)], "east")
    eyes("head", [(-3.2, 29.0, -0.8)], "west")
    return m


# ------------------------------------------------------------------ painters for batch 2
def wrappings(color="d8c79a", dark="a89468", gap="3a2f1f", period=2.6, seed=161):
    """Mummy bandages: slanted strips with dark gaps, continuous across cubes."""
    base, g = skin(color, dark, "efe3bf", 0.5, seed), hexrgb(gap)

    def material(s):
        rgb, emit = base(s)
        x, y, z = s.P[:, 0], s.P[:, 1], s.P[:, 2]
        strip = np.floor((y + 0.22 * (x + z)) / period)
        tilt = np.where(strip % 2 == 0, 0.22, -0.16)
        v = (y + tilt * (x + z)) % period
        edge = soft(np.abs(v - 0.2) - 0.2, 0.15)[:, None]
        shade = 0.88 + 0.12 * np.clip(v / period, 0, 1)
        return rgb * shade[:, None] * (1 - edge) + g * edge, emit
    return material


def seam(x0, y0, x1, y1, color="2a1d24"):
    """A stitched seam between two points on a face (units from the face's top-left)."""
    c = hexrgb(color)

    def painter(x, y, w, h):
        dx, dy = x1 - x0, y1 - y0
        length = max(np.hypot(dx, dy), 1e-6)
        ux, uy = dx / length, dy / length
        t = (x - x0) * ux + (y - y0) * uy
        d = np.abs((x - x0) * -uy + (y - y0) * ux)
        on_line = soft(np.maximum(d - 0.22, np.maximum(-t, t - length)), 0.12)
        tick = np.abs((t % 1.8) - 0.9) - 0.2
        ticks = soft(np.maximum(np.maximum(d - 0.95, tick), np.maximum(-t, t - length)), 0.12)
        return np.maximum(on_line, ticks), c, 0.0
    return painter


# ------------------------------------------------------------------ Way Big
def waybig():
    m = Model("waybig", 256, 256, ao_strength=0.55)
    white = skin("e6e9ee", "bcc3cf", "fbfcff", 0.12, 171)
    red = skin("c3222c", "86121c", "e2474d", 0.14, 172)
    dark = flat("23252e", 0.05, seed=173)
    humanoid_bones(m, 56, 93, 19.0, 7.5, neck_y=99)

    # legs: thick, with red shin panels and broad two-part feet
    for b, x in (("right_leg", 2.5), ("left_leg", -13.5)):
        m.box(b, (x + 0.5, 31, -5.0), (10, 26, 10), white)    # thigh
        m.box(b, (x + 1.0, 28, -5.5), (9, 4, 10.5), dark)     # knee joint
        m.box(b, (x, 4, -5.5), (11, 25, 11), white)           # shin
        m.box(b, (x + 1.5, 8, -6.4), (8, 18, 1.0), red)       # shin panel
        m.box(b, (x + 3.0, 25, -6.6), (5, 3.5, 1.2), red)     # knee cap
        m.box(b, (x - 0.5, 0, -10.0), (12, 5, 16), white)     # foot
        m.box(b, (x + 0.5, 4.5, -8.0), (10, 1.5, 6), dark)

    # torso: narrow waist, very broad chest
    m.box("body", (-10.0, 52, -5.5), (20, 10, 11), white)     # hips
    m.box("body", (-10.5, 60.5, -6.0), (21, 2.0, 12), dark)   # waist seam
    m.box("body", (-9.0, 62, -5.5), (18, 14, 11), white)      # waist
    m.box("body", (-13.5, 74, -7.0), (27, 9, 14), white)      # ribs
    m.box("body", (-16.0, 82, -8.0), (32, 15, 16), white)     # chest
    m.box("body", (-10.0, 96, -6.0), (20, 3, 12), white)      # traps
    m.sym("body", "body", (5.0, 83.0, -9.2), (10.5, 13.0, 1.4), red)   # pectoral panels
    m.sym("body", "body", (4.0, 75.0, -7.9), (8.0, 8.0, 1.0), red)     # flank panels
    m.box("body", (-3.0, 63, -6.2), (6, 9, 0.8), red)                  # belly panel
    m.box("body", (-5.2, 83.3, -8.6), (10.4, 10.4, 0.8), dark)         # watch mount
    chest_omnitrix(m, "body", 0, 88.5, -8.6, 8.0)

    # arms: small upper arm, huge forearms with fins, heavy fists
    for b, sx in (("right_arm", 1), ("left_arm", -1)):
        def X(x, w):
            return x if sx > 0 else -x - w
        m.box(b, (X(17.0, 11), 87.0, -7.0), (11, 13, 14), red)         # shoulder
        m.box(b, (X(18.0, 9), 99.5, -5.0), (9, 2.5, 10), red)
        m.box(b, (X(19.5, 7.5), 68.0, -4.2), (7.5, 20, 8.4), white)    # upper arm
        m.box(b, (X(19.8, 7), 65.0, -4.0), (7, 4, 8), dark)            # elbow
        m.box(b, (X(19.0, 10), 40.0, -5.5), (10, 26, 11), white)       # forearm
        m.box(b, (X(18.6, 10.8), 45.0, -6.0), (10.8, 17, 3.0), red)    # front panel
        m.box(b, (X(28.4, 1.2), 46.0, -4.0), (1.2, 16, 8), red)        # side panel
        for i, (y, h, out, depth) in enumerate(((50, 8, 6.0, 1.6), (57, 8, 4.6, 1.6),
                                                (64, 7, 3.0, 1.6), (70, 6, 1.6, 1.6))):
            m.box(b, (X(29.0, out + 2.0), y - 2, -0.8 + i * 0.3), (out + 2.0, h + 3, depth), red)  # forearm fin
        m.box(b, (X(18.8, 10.4), 38.0, -5.8), (10.4, 2.5, 11.6), dark)  # wrist
        m.box(b, (X(19.0, 10), 29.0, -5.5), (10, 9.5, 11), white)      # fist
        for i in range(3):
            m.box(b, (X(19.6 + i * 3.1, 2.6), 27.5, -5.8), (2.6, 3.0, 6), white)  # fingers

    # head: helmet-like, with a tall fin crest and a dark-framed face
    m.box("head", (-5.0, 97.5, -4.5), (10, 4, 9), dark)               # neck
    m.box("head", (-7.0, 101.0, -6.0), (14, 15, 12.5), white)        # skull
    face = m.box("head", (-5.8, 102.0, -6.8), (11.6, 11.5, 0.9), dark)
    m.box("head", (-4.6, 103.0, -7.3), (9.2, 9.5, 0.6), white)       # face plate
    m.box("head", (-6.4, 112.0, -7.8), (12.8, 2.0, 2.0), dark)       # heavy brow
    m.box("head", (-0.8, 107.0, -8.0), (1.6, 5.0, 0.8), dark)        # brow ridge down the nose
    for x, sx in ((0.9, 1), (-4.5, -1)):
        m.box("head", (x, 108.6, -7.6), (3.6, 2.4, 0.4), glow("35ff4e", "d8ffd8"), ao=False)
        m.box("head", (x if sx < 0 else x + 1.6, 110.4, -7.75), (2.0, 0.9, 0.3), dark)  # slant
    m.box("head", (-2.8, 104.6, -7.6), (5.6, 0.9, 0.4), dark)        # mouth
    m.box("head", (-3.4, 103.9, -7.5), (1.0, 0.9, 0.3), dark)        # turned-down corners
    m.box("head", (2.4, 103.9, -7.5), (1.0, 0.9, 0.3), dark)
    m.sym("head", "head", (6.8, 103.0, -4.0), (1.4, 9.0, 8.0), red)  # side plates
    # crest: a tall blade rising from the brow and sweeping back
    for y, z, h, d in ((114.0, -7.4, 4.0, 12.0), (118.0, -5.8, 3.5, 11.0), (121.5, -3.6, 3.0, 9.5),
                       (124.5, -1.0, 2.5, 7.5), (127.0, 2.0, 2.0, 5.0)):
        m.box("head", (-1.9, y, z), (3.8, h, d), red)
    m.box("head", (-2.2, 113.5, -7.6), (4.4, 2.6, 4.0), red)
    return m


# ------------------------------------------------------------------ Blitzwolfer
def blitzwolfer():
    m = Model("blitzwolfer", 256, 256)
    fur = skin("6c809b", "47586f", "93a8c2", 0.55, 181)
    mane = skin("333f55", "1d2535", "4c5b76", 0.7, 182)
    pale = skin("9fb0c6", "7a8ca4", "bccadb", 0.5, 183)
    shorts = flat("15161a", 0.08, seed=184)
    claw = flat("e9e6d6", 0.04, seed=185)
    nose = flat("14161c", 0.04, seed=186)
    humanoid_bones(m, 17, 29, 6.6, 3.0, neck_y=30)

    # digitigrade legs: thigh forward, shin slanting back to a raised heel, long paw
    for b, x in (("right_leg", 1.0), ("left_leg", -5.4)):
        m.box(b, (x, 11.0, -3.6), (4.4, 7.5, 5.0), fur)          # thigh
        m.box(b, (x + 0.4, 9.0, -2.4), (3.6, 3.0, 4.4), fur)     # stifle
        m.box(b, (x + 0.6, 6.0, -0.4), (3.2, 4.0, 3.4), fur)     # shin
        m.box(b, (x + 0.8, 3.0, 1.0), (2.8, 3.6, 2.8), fur)      # hock
        m.box(b, (x + 0.8, 1.5, -0.6), (2.8, 2.0, 2.8), fur)
        m.box(b, (x + 0.2, 0.0, -4.4), (4.0, 2.0, 6.2), fur)     # paw
        for i in range(3):
            m.box(b, (x + 0.4 + i * 1.3, 0.0, -5.4), (0.9, 0.9, 1.1), claw)
    m.box("body", (-5.0, 14.5, -3.2), (10, 4.6, 6.4), shorts)
    for b, x in (("right_leg", 0.8), ("left_leg", -5.6)):
        m.box(b, (x, 12.6, -3.9), (4.8, 4.6, 5.6), shorts)       # shorts legs
    m.box("body", (-5.2, 18.2, -3.4), (10.4, 1.4, 6.8), mane)    # belt
    chest_omnitrix(m, "body", 0, 18.0, -3.4, 2.8)

    # torso: thin waist, deep chest, mane over the shoulders
    m.box("body", (-3.6, 19.4, -2.4), (7.2, 4.0, 4.8), fur)
    m.box("body", (-5.6, 22.8, -3.4), (11.2, 7.6, 7.2), fur)
    m.box("body", (-3.4, 23.2, -3.9), (6.8, 6.0, 0.6), pale)     # chest ruff
    m.box("body", (-6.2, 27.0, -1.0), (12.4, 4.8, 5.8), mane)    # mane
    m.box("body", (-4.4, 30.0, -0.4), (8.8, 2.8, 4.8), mane)
    for x in (-5.4, -2.8, -0.2, 2.4):
        m.box("body", (x + 0.4, 24.6, 3.6), (2.2, 3.4, 1.4), mane)   # tufts down the back
    for x in (-2.6, 0.4):
        m.box("body", (x, 22.0, 3.0), (2.2, 3.4, 1.2), mane)

    # long arms with big clawed hands
    for b, sx in (("right_arm", 1), ("left_arm", -1)):
        def X(x, w):
            return x if sx > 0 else -x - w
        m.box(b, (X(5.6, 4.0), 24.4, -2.4), (4.0, 6.4, 4.8), mane)     # shoulder
        m.box(b, (X(6.2, 3.0), 19.0, -1.6), (3.0, 6.0, 3.2), fur)      # upper arm
        m.box(b, (X(6.0, 3.6), 12.0, -2.2), (3.6, 7.4, 4.0), fur)      # forearm
        m.box(b, (X(9.4, 1.0), 15.0, 0.2), (1.0, 4.0, 1.8), mane)      # elbow tuft
        m.box(b, (X(5.6, 4.6), 8.2, -2.6), (4.6, 4.0, 4.6), fur)       # hand
        for i in range(3):
            m.box(b, (X(5.9 + i * 1.5, 1.0), 6.0, -2.6), (1.0, 2.4, 1.2), fur)
            m.box(b, (X(6.0 + i * 1.5, 0.7), 4.6, -2.7), (0.7, 1.6, 0.8), claw)

    # wolf head: muzzle, teeth, green eyes, long ears
    m.box("head", (-3.6, 29.6, -3.4), (7.2, 6.4, 6.6), fur)
    m.box("head", (-4.2, 29.0, -1.4), (8.4, 5.0, 4.8), mane)        # cheek ruff
    m.box("head", (-2.0, 30.8, -7.6), (4.0, 2.4, 4.4), pale)        # upper muzzle
    m.box("head", (-1.1, 32.2, -8.1), (2.2, 1.3, 1.0), nose)
    m.box("head", (-1.7, 29.3, -6.8), (3.4, 1.0, 3.6), pale)        # lower jaw
    m.box("head", (-1.6, 30.2, -6.7), (3.2, 0.7, 3.4), nose)        # mouth
    for x in (-1.8, 1.2):
        m.box("head", (x, 30.0, -7.4), (0.6, 0.9, 0.5), claw)       # fangs
    m.box("head", (-3.9, 34.4, -4.0), (7.8, 1.2, 1.2), mane)        # brow
    for x in (1.0, -2.8):
        m.box("head", (x, 33.2, -3.75), (1.8, 1.1, 0.4), glow("45ff5a", "e2ffe2"), ao=False)
    for x, w in ((1.8, 2.2), (-4.0, 2.2)):
        m.box("head", (x, 35.6, -1.0), (w, 3.0, 1.6), mane)
        m.box("head", (x + 0.3, 38.6, -0.8), (w - 0.6, 2.4, 1.2), mane)
        m.box("head", (x + 0.7, 41.0, -0.6), (w - 1.4, 1.6, 0.8), mane)
        m.box("head", (x + 0.6, 36.0, -1.2), (w - 1.2, 3.4, 0.3), pale)
    return m


# ------------------------------------------------------------------ Snare-oh
def snareoh():
    m = Model("snareoh", 256, 256)
    wrap = wrappings()
    wrap2 = wrappings("cbb783", "97834f", period=2.2, seed=162)
    gold = metal("e0ab2b", 0.8, 163)
    blue = flat("17306e", 0.06, seed=164)
    void = flat("0e0c0a", 0.05, seed=165)
    humanoid_bones(m, 14, 26, 5.0, 2.0, neck_y=27)

    for b, x in (("right_leg", 0.5), ("left_leg", -3.5)):
        m.box(b, (x, 1.6, -1.5), (3.0, 12.6, 3.0), wrap)
        m.box(b, (x - 0.3, 0.0, -2.6), (3.6, 2.0, 4.4), wrap2)      # foot
        m.box(b, (x - 0.15, 7.4, -1.65), (3.3, 1.2, 3.3), wrap2)    # knee wrap
    m.box("body", (-3.6, 13.6, -2.0), (7.2, 2.4, 4.0), wrap2)       # hips
    m.box("body", (-3.8, 15.2, -2.2), (7.6, 1.0, 4.4), gold)        # belt
    m.box("body", (-1.2, 10.6, -2.4), (2.4, 4.8, 0.4), blue)        # hanging belt cloth
    for y in (11.2, 13.0):
        m.box("body", (-1.3, y, -2.5), (2.6, 0.7, 0.3), gold)
    m.box("body", (-2.9, 16.0, -1.7), (5.8, 4.0, 3.4), wrap)        # waist
    m.box("body", (-4.2, 19.8, -2.2), (8.4, 7.0, 4.4), wrap)        # chest
    chest_omnitrix(m, "body", 0, 22.0, -2.2, 2.8)
    # broad gold collar with blue inlay
    m.box("body", (-5.0, 25.2, -2.9), (10.0, 1.8, 5.8), gold)
    m.box("body", (-4.2, 24.2, -2.8), (8.4, 1.0, 1.0), blue)
    m.box("body", (-3.2, 23.6, -2.7), (6.4, 0.7, 0.8), gold)

    for b, sx in (("right_arm", 1), ("left_arm", -1)):
        def X(x, w):
            return x if sx > 0 else -x - w
        m.box(b, (X(4.4, 2.6), 12.6, -1.3), (2.6, 14.0, 2.6), wrap)
        m.box(b, (X(4.2, 3.0), 17.0, -1.5), (3.0, 1.6, 3.0), wrap2)
        m.box(b, (X(4.15, 3.1), 14.2, -1.55), (3.1, 1.2, 3.1), gold)       # bracer
        m.box(b, (X(4.3, 2.8), 10.6, -1.4), (2.8, 2.2, 2.8), wrap2)        # hand
        m.box(b, (X(6.6, 0.5), 9.0, -0.4), (0.5, 7.0, 1.3), wrap2)         # loose end
        m.box(b, (X(7.0, 0.5), 6.4, -0.2), (0.5, 3.4, 1.0), wrap2)
    for b, x, y in (("right_leg", 3.4, 3.6), ("left_leg", -3.9, 5.0)):
        m.box(b, (x, y, 0.4), (0.5, 4.6, 1.2), wrap2)
    m.box("body", (-4.4, 9.0, 1.8), (1.4, 6.0, 0.4), wrap2)
    m.box("body", (2.2, 10.6, 1.9), (1.2, 4.8, 0.4), wrap2)

    # head: shadowed face between the wrappings, glowing eyes
    m.box("head", (-3.0, 26.8, -3.0), (6.0, 6.4, 6.0), wrap)
    m.box("head", (-2.5, 29.3, -3.25), (5.0, 1.7, 0.4), void)
    for x in (0.5, -1.9):
        m.box("head", (x, 29.6, -3.45), (1.4, 1.1, 0.3), glow("3dff4a", "d8ffd8"), ao=False)
    # nemes headdress: striped gold and blue, flaring to lappets on the chest
    stripes = (gold, blue)
    for i in range(3):
        m.box("head", (-3.8 + i * 0.5, 32.6 + i * 1.1, -3.5 + i * 0.4), (7.6 - i, 1.1, 7.2 - i * 0.6), stripes[i % 2])
    m.box("head", (-3.9, 31.8, -3.7), (7.8, 0.9, 1.0), gold)         # brow band
    m.box("head", (-0.6, 32.0, -4.1), (1.2, 2.4, 0.6), gold)         # cobra
    m.box("head", (-0.9, 34.2, -4.3), (1.8, 1.0, 0.9), gold)
    for i in range(7):
        y = 31.4 - i * 1.1
        flare = 3.0 + min(i, 4) * 0.55
        mat = stripes[(i + 1) % 2]
        for x in (flare, -flare - 1.8):
            m.box("head", (x, y, -2.2), (1.8, 1.1, 5.0), mat)        # side flaps
        m.box("head", (-3.6, y, 2.8), (7.2, 1.1, 1.0), mat)          # back
    for i in range(3):
        for x in (2.6, -4.4):
            m.box("head", (x, 23.6 - i * 1.0 + 1.0, -3.4), (1.8, 1.0, 0.7), stripes[i % 2])  # lappets
    return m


# ------------------------------------------------------------------ Frankenstrike
def frankenstrike():
    m = Model("frankenstrike", 256, 256)
    green = skin("9fcf8c", "6f9d63", "c3e6ac", 0.32, 191)
    hair = skin("22202a", "121118", "3a3644", 0.8, 192)
    pants = flat("22242e", 0.08, seed=193)
    steel = metal("8d949f", 0.8, 194)
    steel_dark = metal("50565f", 0.8, 195)
    copper = metal("b8743a", 0.9, 196)
    boot = flat("15161b", 0.05, seed=197)
    spark = glow("8fe8ff", "ffffff")
    humanoid_bones(m, 14, 30, 9.0, 3.4, neck_y=31)

    for b, x in (("right_leg", 0.8), ("left_leg", -6.0)):
        m.box(b, (x, 3.0, -2.8), (5.2, 11.6, 5.6), pants)
        m.box(b, (x - 0.3, 0.0, -4.0), (5.8, 3.6, 7.4), boot)
        m.box(b, (x - 0.2, 3.2, -3.0), (5.6, 1.0, 6.0), steel_dark)
    m.box("body", (-6.2, 13.0, -3.2), (12.4, 3.4, 6.4), pants)      # hips
    m.box("body", (-6.5, 15.8, -3.5), (13.0, 2.0, 7.0), boot)       # belt
    chest_omnitrix(m, "body", 0, 16.8, -3.5, 3.0)
    waist = m.box("body", (-5.2, 17.8, -3.0), (10.4, 5.0, 6.0), green)
    chest = m.box("body", (-8.4, 22.4, -4.2), (16.8, 9.4, 8.4), green)
    m.box("body", (-6.0, 31.6, -3.0), (12.0, 2.0, 6.4), green)      # traps
    m.sym("body", "body", (0.3, 25.6, -5.0), (7.2, 5.4, 1.0), green)   # pecs
    m.decal(on(waist, "north", seam(5.2, 0.0, 5.2, 5.0)))
    m.decal(on(chest, "north", seam(8.4, 0.5, 8.4, 9.4)))
    m.decal(on(chest, "north", seam(1.0, 7.4, 6.5, 8.8)))
    m.decal(on(chest, "south", seam(3.0, 1.0, 13.0, 8.0)))
    m.decal(on(waist, "south", seam(1.0, 2.0, 9.0, 3.0)))

    # Tesla conductors: coils rising from the back to glowing tips above the shoulders
    for x in (3.4, -6.4):
        m.box("body", (x - 0.4, 25.0, 3.6), (3.8, 5.0, 3.6), steel_dark)   # base
        m.box("body", (x + 0.7, 30.0, 4.6), (1.6, 10.0, 1.6), steel)        # rod
        for y in (31.0, 33.2, 35.4, 37.6):
            m.box("body", (x, y, 3.9), (3.0, 1.0, 3.0), copper)             # coil rings
        m.box("body", (x + 0.2, 40.0, 4.1), (2.6, 2.6, 2.6), spark, ao=False)

    for b, sx in (("right_arm", 1), ("left_arm", -1)):
        def X(x, w):
            return x if sx > 0 else -x - w
        upper = m.box(b, (X(8.8, 4.6), 22.0, -2.6), (4.6, 9.0, 5.2), green)
        m.box(b, (X(8.4, 5.2), 27.6, -3.0), (5.2, 4.2, 6.0), green)          # shoulder
        m.decal(on(upper, "north", seam(0.0, 6.0, 4.6, 6.4)))
        m.box(b, (X(9.0, 4.4), 19.0, -2.4), (4.4, 3.4, 4.8), green)
        m.box(b, (X(8.5, 5.8), 11.6, -3.2), (5.8, 7.8, 6.4), steel)          # gauntlet
        m.box(b, (X(8.3, 6.2), 18.4, -3.4), (6.2, 1.4, 6.8), steel_dark)     # cuff
        m.box(b, (X(8.3, 6.2), 12.4, -3.4), (6.2, 1.2, 6.8), steel_dark)
        m.box(b, (X(10.6, 1.6), 14.6, -3.5), (1.6, 3.0, 0.4), spark, ao=False)
        m.box(b, (X(9.0, 5.0), 7.4, -2.8), (5.0, 4.4, 5.6), steel_dark)      # fist

    # small squared head: flat-topped dark hair, heavy brow, stitched forehead, neck bolts
    m.box("head", (-2.8, 31.0, -2.8), (5.6, 2.0, 5.2), green)        # neck
    face = m.box("head", (-4.0, 32.6, -4.4), (8.0, 7.6, 7.6), green)
    m.decal(on(face, "north", seam(0.8, 1.4, 7.2, 2.0)))
    m.box("head", (-4.3, 39.0, -4.0), (8.6, 3.2, 7.6), hair)
    m.box("head", (-4.3, 38.6, -4.7), (8.6, 1.4, 0.8), hair)
    m.box("head", (-4.3, 34.0, 1.6), (8.6, 5.6, 1.9), hair)
    m.box("head", (-4.3, 36.4, -4.9), (8.6, 1.1, 0.8), skin("77a86a", "557d4b", "92c283", 0.4, 198))  # brow
    for x in (1.0, -2.8):
        m.box("head", (x, 35.3, -4.7), (1.8, 1.0, 0.4), glow("b4ff4a", "f4ffd8"), ao=False)
    m.box("head", (-2.0, 33.6, -4.55), (4.0, 0.6, 0.2), flat("2c3a27", 0.03))   # mouth
    for x in (2.8, -4.6):
        m.box("head", (x, 31.6, -0.8), (1.8, 1.2, 1.2), steel)        # bolts
    return m


_MODELS = {"heatblast": heatblast, "wildmutt": wildmutt, "diamondhead": diamondhead, "xlr8": xlr8,
           "greymatter": greymatter, "fourarms": fourarms, "stinkfly": stinkfly, "ripjaws": ripjaws,
           "upgrade": upgrade, "ghostfreak": ghostfreak,
           "cannonbolt": cannonbolt, "wildvine": wildvine, "ditto": ditto, "eyeguy": eyeguy,
           "waybig": waybig, "blitzwolfer": blitzwolfer, "snareoh": snareoh,
           "frankenstrike": frankenstrike}


def _articulated(build):
    return lambda: articulate(build())


ALIENS = {name: _articulated(build) for name, build in _MODELS.items()}
