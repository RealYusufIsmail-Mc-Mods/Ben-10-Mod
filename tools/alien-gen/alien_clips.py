"""Every clip of the player's alien forms, built with the same tools as the creatures' (motion.py).

The game layers them: idle, walk, run, jump, fly and roll move the whole body, and an attack or a power plays
on top and is blended in and out by AlienActionController, so those start on their first pose, not at rest.
Signs are in motion.py: rx < 0 raises a limb forward, ry > 0 turns right, rz > 0 swings a hanging limb right.
"""
import math

import numpy as np

import aliens
from motion import FPS, Clip, Leg, Rig, foot_track, gait, wave

WALK, RUN = 0.216, 0.30  # blocks per tick; AlienMovementController plays the clips at these speeds
SPRINTERS = {"xlr8": 0.6}

# arm: how far the arms hang out; elbow: resting bend; wide: extra stance width in px; lean, bounce: gait weight
STYLE = {
    "heatblast": dict(arm=9, elbow=-26, wide=0.8, lean=6),
    "diamondhead": dict(arm=10, elbow=-22, wide=0.9, lean=5, heavy=1.15),
    "xlr8": dict(arm=8, elbow=-62, reach=-16, wide=0.4, lean=12, crouch=1.0),
    "greymatter": dict(arm=12, elbow=-30, wide=0.2, lean=4),
    "fourarms": dict(arm=9, elbow=-30, wide=1.2, lean=6, heavy=1.35),
    "upgrade": dict(arm=6, elbow=-14, wide=0.4, lean=5, heavy=0.8),
    "cannonbolt": dict(arm=10, elbow=-30, wide=0.3, lean=3, heavy=1.3),
    "wildvine": dict(arm=10, elbow=-20, wide=0.6, lean=6, heavy=0.8),
    "ditto": dict(arm=16, elbow=-34, wide=0.3, lean=4),
    "eyeguy": dict(arm=10, elbow=-24, wide=0.8, lean=5, heavy=1.2),
    "waybig": dict(arm=4, elbow=-14, wide=1.0, lean=3, heavy=0.8),
    "blitzwolfer": dict(arm=12, elbow=-38, reach=-10, wide=0.9, lean=13, crouch=0.8),
    "snareoh": dict(arm=6, elbow=-18, wide=0.5, lean=4, heavy=0.8),
    "frankenstrike": dict(arm=9, elbow=-20, wide=1.0, lean=4, heavy=1.4),
}


def flip(pose):
    """The same pose thrown from the other side."""
    out = {}
    for b, (x, y, z) in pose.items():
        n = b.replace("right", "#").replace("left", "right").replace("#", "left")
        out[n] = (-x, y, z) if b.endswith("@") else (x, -y, -z)
    return out


def plus(a, *more):
    out = dict(a)
    for m in more:
        out.update(m)
    return out


class Alien:
    def __init__(self, name):
        self.name, self.model = name, aliens.ALIENS[name]()
        self.rig = Rig.of(self.model)
        self.bones = set(self.model.bones)
        self.style = STYLE.get(name, {})
        self.legs, self.stance = [], {}
        if "right_foot" in self.bones and name in STYLE:
            for s, k in (("right", 1), ("left", -1)):
                z = [v - self.rig.pivot[f"{s}_foot"][2] for c in self.model.bones[f"{s}_foot"].cubes
                     for v in (c.lo[2], c.hi[2])]
                self.legs.append(Leg(self.rig, s, max(z), min(z)))
                self.stance[s] = ((k * self.style["wide"], 0, k * 0.05 * self.leg), k * 7.0)
        g = self.style
        arm, reach, elbow = g.get("arm", 8), g.get("reach", 0), g.get("elbow", -20)
        self.base = {"pelvis@": (0, -g.get("crouch", 0.25) * self.k, 0), "pelvis": (0, 0, 0),
                     "body": (g.get("lean", 4) * 0.4, 0, 0), "head": (-g.get("lean", 4) * 0.35, 0, 0),
                     "right_arm": (reach + 3, 0, arm), "left_arm": (reach + 3, 0, -arm),
                     "right_forearm": (elbow, 0, 0), "left_forearm": (elbow, 0, 0),
                     "right_arm_lower": (-4, 0, arm + 5), "left_arm_lower": (-4, 0, -arm - 5),
                     "right_forearm_lower": (elbow - 10, 0, 0), "left_forearm_lower": (elbow - 10, 0, 0),
                     "tail": (0, 0, 0)}
        self.base = {b: v for b, v in self.base.items() if b.rstrip("@") in self.bones}

    @property
    def leg(self):
        return float(self.rig.pivot["right_leg"][1]) if "right_leg" in self.bones else 12.0

    @property
    def k(self):
        """Pixel moves grow with the body: 1 for a leg of 12 px."""
        return self.leg / 12.0

    def act(self, length, keys, steps=None, shake=None, plant=True):
        """A one-shot clip from full poses. The first pose is held from the first frame; it ends at rest.
        plant=False leaves the legs to the poses, for clips that leave the ground."""
        c = Clip(self.rig, length)
        names = {b for _, p in keys for b in p} | set(self.base)
        for b in sorted(names):
            if b.rstrip("@") not in self.bones:
                continue
            rest = self.base.get(b, (0, 0, 0))
            ks = [(t, p[b]) for t, p in keys if b in p]
            if not ks or ks[0][0] > 0:
                ks.insert(0, (0.0, rest))
            ks.append((length, rest))
            c.keys(b.rstrip("@"), ks, "pos" if b.endswith("@") else "rot")
        if shake:
            bones, t0, t1, amp, hz = shake
            for b in bones:
                c.fn(b, lambda u: (amp * math.sin(2 * math.pi * hz * u * length) if t0 < u * length < t1 else 0.0, 0, 0))
        if self.legs and plant:
            c.stand(self.legs, steps, self.stance)
        return c


# ------------------------------------------------------------------ whole-body loops
def extras(a, c, beat=1, amount=1.0):
    """Tail, wings and second arms, which the shared clips do not know about."""
    if "tail" in a.bones:
        c.fn("tail", lambda u: (3 * amount * wave(u, 2 * beat, 0.1), 11 * amount * wave(u, beat, 0.2), 0))
    return c


def idle(a):
    L = 4.0 if a.name != "waybig" else 6.0
    c, base, k = Clip(a.rig, L, True), a.base, a.k
    c.fn("pelvis", lambda u: (0.35 * k * wave(u, 1), base["pelvis@"][1] + 0.16 * k * wave(u, 2), 0), "pos")
    c.fn("pelvis", lambda u: (0, 1.2 * wave(u, 1), 0.9 * wave(u, 1)))
    c.fn("body", lambda u: (base["body"][0] - 1.5 * wave(u, 2), -1.0 * wave(u, 1, -0.05), -0.9 * wave(u, 1)))
    hx = base["head"][0]
    c.keys("head", [(0, (hx, 0, 0)), (0.28 * L, (hx + 1, 7, 1)), (0.45 * L, (hx, 6, 1)), (0.62 * L, (hx - 1, -8, -1)),
                    (0.8 * L, (hx, -7, -1)), (L, (hx, 0, 0))])
    for s, m in (("right", 1), ("left", -1)):
        for part, lag in (("", 0.0), ("_lower", 0.07)):
            arm, fore = f"{s}_arm{part}", f"{s}_forearm{part}"
            if arm not in a.bones:
                continue
            c.fn(arm, lambda u, b=base[arm], m=m, lag=lag: (b[0] + 1.8 * wave(u, 2, -0.12 - lag), 0,
                                                            b[2] + m * 1.3 * wave(u, 2, -0.06 - lag)))
            c.fn(fore, lambda u, b=base[fore], lag=lag: (b[0] - 2.6 * wave(u, 2, -0.2 - lag), 0, 0))
    extras(a, c)
    return c.stand(a.legs, stance=a.stance)


def stride(a, speed, run):
    """Walk or run: strides grow with the legs, and short legs take quick steps with a hop between them."""
    k, g = a.k, a.style
    v, heavy = speed * 320, g.get("heavy", 1.0)
    L = min(1.6, max(0.3 if a.name == "cannonbolt" else 0.24, (0.40 if run else 0.47) * k ** 0.8))
    if a.name in SPRINTERS and run:
        L = 0.267
    reach = a.legs[0].a + a.legs[0].b
    duty = min(0.36 if run else 0.5, (1.08 if run else 1.4) * reach / (v * L))
    hop = run or duty < 0.42
    lean = g["lean"] * (2.2 if run else 1.0)
    arms, elbow = (44.0, (58.0, 26.0)) if run else (27.0, (18.0 - g["elbow"] * 0.4, 20.0))
    if a.name == "waybig":
        arms *= 0.75
    c = gait(a.rig, a.legs, L, speed, duty=duty, lift=(0.2 if a.name == "cannonbolt" else 0.27) * reach, strike=8 if run else 15,
             push=40 if run else 32, lean=lean, crouch=(0.9 if hop and k < 3 else 0.5) * k + g.get("crouch", 0) * k,
             bob=(0.9 if hop else 0.5) * k, sway=0.6 * k * heavy, turn=8 if run else 6, chest=11 if run else 8,
             tilt=2.4 * heavy, jolt=0.45 * k * heavy, arms=arms, elbow=elbow, spread=g["arm"] * 0.7, run=hop, fps=FPS if L > 0.6 else 2 * FPS,
             carry=min(1.0, (1.7 if a.name == "cannonbolt" and not run else 1.2) * reach / (v * L * (1 - duty))))
    if "right_arm_lower" in a.bones:
        for s, m, ph in (("right", 1, 0.0), ("left", -1, 0.5)):
            c.fn(f"{s}_arm_lower", lambda u, m=m, ph=ph: (arms * 0.6 * math.cos(2 * math.pi * (u - ph - 0.14)) - 6, 0, m * 13))
            c.fn(f"{s}_forearm_lower", lambda u, ph=ph: (-elbow[0] - 12 - 14 * math.cos(2 * math.pi * (u - ph - 0.2)), 0, 0))
    if a.name == "xlr8" and run:
        # arms swept back, tail level behind him as the counterweight
        for s, m, ph in (("right", 1, 0.0), ("left", -1, 0.5)):
            for b in (f"{s}_arm", f"{s}_forearm"):
                c.rot[b] = np.zeros_like(c.rot[b])
            c.fn(f"{s}_arm", lambda u, m=m, ph=ph: (58 + 7 * wave(u, 1, ph), 0, m * 10))
            c.fn(f"{s}_forearm", lambda u, ph=ph: (-16 + 5 * wave(u, 1, ph + 0.2), 0, 0))
        c.fn("tail", lambda u: (-24 + 3 * wave(u, 2), 9 * wave(u, 1, 0.2), 0))
        return c
    return extras(a, c, amount=1.2)


def airborne(a):
    """In the air: one knee up, the other leg trailing, arms out for balance."""
    c, b = Clip(a.rig, 1.0, True), a.base
    sway = lambda u, ph=0.0: 2.0 * wave(u, 1, ph)
    c.fn("pelvis", lambda u: (4, 0, 0))
    c.fn("body", lambda u: (b["body"][0] + 4 + 0.6 * sway(u), 0, 0))
    c.fn("head", lambda u: (b["head"][0] - 5, 0, 0))
    for s, m, thigh, shin in (("right", 1, -46, 62), ("left", -1, 4, 34)):
        c.fn(f"{s}_leg", lambda u, t=thigh, m=m: (t + sway(u, 0.2 * m), 0, m * 3))
        c.fn(f"{s}_shin", lambda u, x=shin, m=m: (x + sway(u, 0.3), 0, 0))
        c.fn(f"{s}_foot", lambda u: (18, 0, 0))
        c.fn(f"{s}_arm", lambda u, m=m: (-14 * m - 6 + sway(u, 0.1), 0, m * 34 + sway(u)))
        c.fn(f"{s}_forearm", lambda u: (b["right_forearm"][0] - 16 + sway(u, 0.4), 0, 0))
        if f"{s}_arm_lower" in a.bones:
            c.fn(f"{s}_arm_lower", lambda u, m=m: (-10 + sway(u, 0.2), 0, m * 28))
            c.fn(f"{s}_forearm_lower", lambda u: (-46, 0, 0))
    return extras(a, c, amount=0.6)


def transform(a):
    """Bursts out of the flash curled up, throws the arms wide, settles."""
    curl = {"pelvis@": (0, -0.24 * a.leg, 0), "body": (38, 0, 0), "head": (22, 0, 0), "tail": (-20, 0, 0),
            "right_arm": (-58, 0, -8), "left_arm": (-58, 0, 8), "right_forearm": (-95, 0, 0), "left_forearm": (-95, 0, 0),
            "right_arm_lower": (-40, 0, -6), "left_arm_lower": (-40, 0, 6),
            "right_forearm_lower": (-90, 0, 0), "left_forearm_lower": (-90, 0, 0)}
    burst = {"pelvis@": (0, 0, 0), "body": (-13, 0, 0), "head": (-14, 0, 0), "tail": (14, 0, 0),
             "right_arm": (12, 0, 58), "left_arm": (12, 0, -58), "right_forearm": (-52, 0, 0), "left_forearm": (-52, 0, 0),
             "right_arm_lower": (12, 0, 38), "left_arm_lower": (12, 0, -38),
             "right_forearm_lower": (-60, 0, 0), "left_forearm_lower": (-60, 0, 0)}
    c = a.act(1.0, [(0, curl), (0.16, curl), (0.4, burst), (0.62, burst)])
    c.keys("root", [(0, (0.05,) * 3), (0.24, (1.1,) * 3), (0.38, (0.97,) * 3), (0.5, (1.0,) * 3), (1.0, (1.0,) * 3)], "scl")
    return c


# ------------------------------------------------------------------ attacks
def punch(a, length=0.4):
    """Cocked at the hip, driven by the shoulders, arm straight at the hit."""
    k = a.k
    cock = {"body": (4, 24, 0), "head": (-3, -22, 0), "pelvis": (0, 7, 0), "right_arm": (34, 0, 10),
            "right_forearm": (-112, 0, 0), "left_arm": (-46, 14, 0), "left_forearm": (-82, 0, 0)}
    hit = {"body": (11, -30, 0), "head": (-9, 28, 0), "pelvis": (0, -9, 0), "pelvis@": (0, a.base["pelvis@"][1] - 0.5 * k, -1.2 * k),
           "right_arm": (-90, 32, 0), "right_forearm": (-5, 0, 0), "left_arm": (-8, 0, -14), "left_forearm": (-98, 0, 0)}
    keys = [(0, cock), (0.11, hit), (0.17, hit)]
    return a.act(length, keys), a.act(length, [(t, flip(p)) for t, p in keys])


def claw(a, length=0.4):
    """A raking swipe across the body from over the shoulder."""
    k = a.k
    up = {"body": (-4, 28, 0), "head": (2, -24, 0), "right_arm": (-128, 26, 18), "right_forearm": (-58, 0, 0),
          "left_arm": (-26, 0, -14), "left_forearm": (-70, 0, 0)}
    rake = {"body": (16, -26, 0), "head": (-12, 24, 0), "pelvis@": (0, a.base["pelvis@"][1] - 0.7 * k, -1.2 * k),
            "right_arm": (-62, -8, 0), "right_forearm": (-14, 0, 0), "left_arm": (14, 0, -20), "left_forearm": (-60, 0, 0)}
    after = plus(rake, {"right_arm": (-24, -22, 0), "body": (17, -34, 0), "head": (-12, 30, 0)})
    keys = [(0, up), (0.12, rake), (0.2, after)]
    return a.act(length, keys), a.act(length, [(t, flip(p)) for t, p in keys])


# ------------------------------------------------------------------ powers
def level_shot(a, length, kick, brace, hold, step=2.0):
    """One arm out at the crosshair. The shot leaves on the first frame, so the clip opens on the thrust and
    the recoil runs from the hand back into the shoulder; firing again keeps the arm up."""
    k, crouch = a.k, a.base["pelvis@"][1]
    aim = plus({"body": (5, -24, 0), "head": (-4, 23, 0), "pelvis": (0, -6, 0), "pelvis@": (0, crouch - 0.5 * k, -0.9 * k),
                "right_arm": (-91, 30, 0), "right_forearm": (0, 0, 0)}, brace)
    back = plus(aim, {"body": (-5, -10, 0), "head": (3, 9, 0), "pelvis@": (0, crouch - 0.8 * k, 1.0 * k),
                      "right_arm": (-91 - kick, 16, 0), "right_forearm": (-kick * 1.5, 0, 0)})
    ready = plus(aim, {"body": (3, -20, 0), "head": (-3, 19, 0), "right_arm": (-86, 26, 0), "right_forearm": (-9, 0, 0)})
    steps = {"right": [(0, (0.8 * k, 0, step * k), 0, 16), (hold, (0.8 * k, 0, step * k), 0, 16)],
             "left": [(0, (-0.4 * k, 0, -step * k), 0, -4), (hold, (-0.4 * k, 0, -step * k), 0, -4)]}
    return a.act(length, [(0, aim), (0.03, aim), (0.1, back), (0.25, ready), (hold, ready)], steps)


def slam(a, length=0.7):
    """Both fists into the ground."""
    k = a.k
    down = {"pelvis@": (0, -0.3 * a.leg, -1.5 * k), "pelvis": (14, 0, 0), "body": (42, 0, 0), "head": (-34, 0, 0),
            "right_arm": (-84, -10, 0), "left_arm": (-84, 10, 0), "right_forearm": (-6, 0, 0), "left_forearm": (-6, 0, 0),
            "right_arm_lower": (-58, -4, 4), "left_arm_lower": (-58, 4, -4),
            "right_forearm_lower": (-8, 0, 0), "left_forearm_lower": (-8, 0, 0)}
    up = {"pelvis@": (0, 0, 0), "body": (-8, 0, 0), "head": (4, 0, 0), "right_arm": (-148, 0, 6), "left_arm": (-148, 0, -6),
          "right_forearm": (-40, 0, 0), "left_forearm": (-40, 0, 0), "right_arm_lower": (-120, 0, 12), "left_arm_lower": (-120, 0, -12),
          "right_forearm_lower": (-40, 0, 0), "left_forearm_lower": (-40, 0, 0)}
    give = plus(down, {"pelvis@": (0, -0.24 * a.leg, -1.2 * k), "body": (37, 0, 0)})
    spread = {"right": [(0, (1.2 * k, 0, 0), 0, 14), (0.5, (1.2 * k, 0, 0), 0, 14)],
              "left": [(0, (-1.2 * k, 0, 0), 0, -14), (0.5, (-1.2 * k, 0, 0), 0, -14)]}
    return a.act(length, [(0, up), (0.1, down), (0.2, give), (0.36, down)], spread)


def spread_arms(a, length, rx, rz, elbow, body, head, at=0.1, until=0.5, shake=None):
    pose = {"body": (body, 0, 0), "head": (head, 0, 0), "right_arm": (rx, 0, rz), "left_arm": (rx, 0, -rz),
            "right_forearm": (elbow, 0, 0), "left_forearm": (elbow, 0, 0)}
    return a.act(length, [(0, {}), (at, pose), (until, pose)], shake=shake)


def spin(c, turns, wind, start, end, ramp=0.18):
    """Yaws the pelvis, and so the whole body: back by wind degrees until start, then round to whole turns by
    end, getting up to speed and slowing again over the ramp share of it."""
    def yaw(u):
        t = u * c.length
        if t < start:
            return (0, -wind * math.sin(0.5 * math.pi * t / start), 0)
        p = min(1.0, (t - start) / (end - start))
        if p < ramp:
            s = p * p / (2 * ramp)
        elif p > 1 - ramp:
            s = 1 - ramp - (1 - p) ** 2 / (2 * ramp)
        else:
            s = p - ramp / 2
        return (0, -wind + (360 * turns + wind) * s / (1 - ramp), 0)
    return c.fn("pelvis", yaw)


def flame_jet(a):
    """Both hands drawn to the hips, thrust out as the fire starts and held there for a second and a half."""
    k, crouch = a.k, a.base["pelvis@"][1]
    draw = {"body": (-8, 0, 0), "head": (8, 0, 0), "pelvis@": (0, crouch - 0.8 * k, 1.0 * k), "right_arm": (38, 0, 16),
            "left_arm": (38, 0, -16), "right_forearm": (-112, 0, 0), "left_forearm": (-112, 0, 0)}
    push = {"body": (11, 0, 0), "head": (-10, 0, 0), "pelvis@": (0, crouch - 1.4 * k, -1.2 * k), "right_arm": (-101, -7, 0),
            "left_arm": (-101, 7, 0), "right_forearm": (-5, 0, 0), "left_forearm": (-5, 0, 0)}
    lean = plus(push, {"body": (17, 3, 0), "head": (-15, -3, 0), "pelvis@": (0, crouch - 1.7 * k, -0.6 * k),
                       "right_arm": (-107, -6, 0), "left_arm": (-107, 8, 0)})
    steps = {"right": [(0.04, (0.8 * k, 0, 0), 0, 14), (0.2, (1.2 * k, 0, 2.8 * k), 0, 22), (1.7, (1.2 * k, 0, 2.8 * k), 0, 22)],
             "left": [(0.04, (-0.8 * k, 0, 0), 0, -8), (0.2, (-1.0 * k, 0, -2.6 * k), 0, -6), (1.7, (-1.0 * k, 0, -2.6 * k), 0, -6)]}
    return a.act(2.05, [(0, {}), (0.1, draw), (0.21, push), (0.55, lean), (0.95, push), (1.35, lean), (1.7, push)], steps,
                 shake=(("right_forearm", "left_forearm", "body"), 0.25, 1.68, 1.6, 11))


def stomp(a):
    """Weight onto the left leg, the right knee high, then driven down: the foot lands at 0.6 s with the shock."""
    k, crouch = a.k, a.base["pelvis@"][1]
    shift = {"pelvis@": (-0.6 * k, crouch - 0.4 * k, 0), "pelvis": (0, 0, -4), "body": (-4, 6, 2), "head": (2, -5, 0),
             "right_arm": (-14, 0, 22), "left_arm": (-20, 0, -26), "right_forearm": (-30, 0, 0), "left_forearm": (-30, 0, 0)}
    lift = {"pelvis@": (-0.9 * k, crouch, 0.3 * k), "pelvis": (-5, 0, -6), "body": (-14, 8, 3), "head": (15, -8, 0),
            "right_arm": (-62, 0, 48), "left_arm": (-96, 0, -46), "right_forearm": (-48, 0, 0), "left_forearm": (-52, 0, 0)}
    land = {"pelvis@": (0.3 * k, crouch - 1.7 * k, -1.4 * k), "pelvis": (7, 0, 2), "body": (25, -10, 0), "head": (-18, 9, 0),
            "right_arm": (20, 0, 34), "left_arm": (26, 0, -34), "right_forearm": (-44, 0, 0), "left_forearm": (-44, 0, 0)}
    give = plus(land, {"pelvis@": (0.3 * k, crouch - 2.0 * k, -1.4 * k), "body": (29, -11, 0), "head": (-21, 10, 0)})
    up = plus(land, {"pelvis@": (0.1 * k, crouch - 1.0 * k, -1.0 * k), "body": (14, -5, 0), "head": (-9, 4, 0)})
    out = (1.4 * k, 0, -1.8 * k)
    steps = {"right": [(0.14, (0.6 * k, 0, 0), 0, 7), (0.4, (1.0 * k, 6.6 * k, -1.8 * k), -16, 10),
                       (0.47, (1.0 * k, 7.0 * k, -2.0 * k), -18, 10), (0.6, out, 0, 14), (1.05, out, 0, 14)]}
    return a.act(1.45, [(0, {}), (0.16, shift), (0.4, lift), (0.47, lift), (0.6, land), (0.72, give), (1.02, up)], steps)


def ice_beam(a):
    """Curls over the chest eye, then throws the chest open as the beam leaves it at a quarter of a second."""
    k, crouch = a.k, a.base["pelvis@"][1]
    gather = {"body": (24, 0, 0), "head": (6, 0, 0), "pelvis@": (0, crouch - 1.5 * k, 0.8 * k), "right_arm": (-54, -26, 0),
              "left_arm": (-54, 26, 0), "right_forearm": (-102, -24, 0), "left_forearm": (-102, 24, 0)}
    burst = {"body": (-13, 0, 0), "head": (9, 0, 0), "pelvis@": (0, crouch - 0.8 * k, -0.8 * k), "right_arm": (8, 0, 64),
             "left_arm": (8, 0, -64), "right_forearm": (-28, 0, 0), "left_forearm": (-28, 0, 0)}
    recoil = plus(burst, {"body": (-19, 0, 0), "head": (13, 0, 0), "pelvis@": (0, crouch - 1.0 * k, 1.2 * k),
                          "right_arm": (16, 0, 54), "left_arm": (16, 0, -54)})
    steps = {"right": [(0.05, (0.8 * k, 0, 0), 0, 12), (0.2, (1.2 * k, 0, 2.2 * k), 0, 18), (0.62, (1.2 * k, 0, 2.2 * k), 0, 18)],
             "left": [(0.05, (-0.8 * k, 0, 0), 0, -8), (0.2, (-1.0 * k, 0, -2.0 * k), 0, -6), (0.62, (-1.0 * k, 0, -2.0 * k), 0, -6)]}
    return a.act(0.95, [(0, {}), (0.15, gather), (0.2, gather), (0.27, burst), (0.37, recoil), (0.62, burst)], steps)


def seed_bombs(a):
    """Arches back with both hands over the shoulders, then flings the seeds off his back at 0.3 s."""
    k, crouch = a.k, a.base["pelvis@"][1]
    reach = {"body": (-17, 0, 0), "head": (9, 0, 0), "pelvis@": (0, crouch - 0.7 * k, 1.0 * k), "right_arm": (-160, 0, 22),
             "left_arm": (-160, 0, -22), "right_forearm": (-118, 0, 0), "left_forearm": (-118, 0, 0)}
    fling = {"body": (33, 0, 0), "head": (-25, 0, 0), "pelvis@": (0, crouch - 1.6 * k, -1.7 * k), "right_arm": (-94, 8, 28),
             "left_arm": (-94, -8, -28), "right_forearm": (-6, 0, 0), "left_forearm": (-6, 0, 0)}
    follow = plus(fling, {"body": (37, 0, 0), "head": (-28, 0, 0), "right_arm": (-40, 0, 34), "left_arm": (-40, 0, -34),
                          "right_forearm": (-16, 0, 0), "left_forearm": (-16, 0, 0)})
    steps = {"right": [(0.05, (0.6 * k, 0, 0), 0, 9), (0.55, (0.8 * k, 0, 1.0 * k), 0, 12)],
             "left": [(0.1, (-0.6 * k, 0, 0), 0, -7), (0.32, (-0.8 * k, 0, -2.4 * k), 0, -7), (0.55, (-0.8 * k, 0, -2.4 * k), 0, -7)]}
    return a.act(0.9, [(0, {}), (0.17, reach), (0.23, reach), (0.33, fling), (0.5, follow)], steps)


def tornado_spin(a):
    """Twists back, drops low with both claws out and goes round six times in the two seconds it lasts."""
    k, crouch = a.k, a.base["pelvis@"][1]
    coil = {"body": (18, -24, 0), "head": (-12, 20, 0), "pelvis@": (0, crouch - 1.4 * k, 0), "right_arm": (-40, -30, 20),
            "left_arm": (-62, 34, 0), "right_forearm": (-84, 0, 0), "left_forearm": (-84, 0, 0), "tail": (-20, 0, 0)}
    low = {"body": (21, 0, 0), "head": (-17, 0, 0), "pelvis@": (0, crouch - 1.7 * k, 0), "right_arm": (-6, 0, 82),
           "left_arm": (-6, 0, -82), "right_forearm": (-16, 0, 0), "left_forearm": (-16, 0, 0), "tail": (-46, 0, 0)}
    sway = plus(low, {"body": (26, 0, 5), "right_arm": (-14, 0, 70), "left_arm": (4, 0, -92)})
    other = plus(low, {"body": (26, 0, -5), "right_arm": (4, 0, 92), "left_arm": (-14, 0, -70)})
    steps = {"right": [(0.16, (1.6 * k, 0, 0), 0, 20), (1.95, (1.6 * k, 0, 0), 0, 20)],
             "left": [(0.16, (-1.6 * k, 0, 0), 0, -20), (1.95, (-1.6 * k, 0, 0), 0, -20)]}
    c = a.act(2.35, [(0, {}), (0.1, coil), (0.28, low), (0.7, sway), (1.15, other), (1.6, sway), (1.95, low)], steps)
    return spin(c, 6, 40, 0.1, 2.05)


def tail_sweep(a):
    """Coils to the left, drops onto his belly and whips the tail all the way round; it passes the front at 0.25 s."""
    coil = {"pelvis@": (0, -5.5, 0), "pelvis": (8, 0, 0), "body": (16, -24, 0), "head": (-12, 40, 0), "tail": (64, -30, 0),
            "right_arm": (-44, 0, 34), "left_arm": (-60, 0, -22), "right_forearm": (-66, 0, 0), "left_forearm": (-66, 0, 0)}
    sweep = {"pelvis@": (0, -7, 0), "pelvis": (6, 0, 0), "body": (22, 16, 0), "head": (-18, -14, 0), "tail": (80, -34, 0),
             "right_arm": (-12, 0, 72), "left_arm": (-12, 0, -72), "right_forearm": (-22, 0, 0), "left_forearm": (-22, 0, 0)}
    whip = plus(sweep, {"body": (15, -10, 0), "head": (-10, 8, 0), "tail": (74, 34, 0)})
    rise = plus(whip, {"pelvis@": (0, -3.5, 0), "pelvis": (3, 0, 0), "body": (8, -4, 0), "tail": (38, 10, 0)})
    c = a.act(0.9, [(0, {}), (0.12, coil), (0.24, sweep), (0.42, whip), (0.62, rise)])
    return spin(c, 1, 55, 0.12, 0.45, 0.3)


def legs_bent(thigh, shin, foot=None, apart=0):
    """Both legs posed by hand, the soles level unless a foot angle is given."""
    pose = {}
    for s, m in (("right", 1), ("left", -1)):
        pose[f"{s}_leg"] = (thigh, 0, m * apart)
        pose[f"{s}_shin"] = (shin, 0, 0)
        pose[f"{s}_foot"] = (-(thigh + shin) if foot is None else foot, 0, 0)
    return pose


def both_arms(rx, rz, elbow, ry=0):
    return {"right_arm": (rx, ry, rz), "left_arm": (rx, -ry, -rz), "right_forearm": (elbow, 0, 0), "left_forearm": (elbow, 0, 0)}


def leap(a):
    """Drops onto his haunches, springs at 0.15 s as the leap starts and flies stretched out, hands first."""
    k = a.k
    crouch = {"pelvis@": (0, -2.6 * k, 1.0 * k), "pelvis": (6, 0, 0), "body": (36, 0, 0), "head": (-32, 0, 0),
              **both_arms(46, 18, -34), **legs_bent(-50, 84)}
    spring = {"pelvis@": (0, 0.6 * k, -1.0 * k), "pelvis": (16, 0, 0), "body": (12, 0, 0), "head": (-14, 0, 0),
              **both_arms(-128, 16, -20), **legs_bent(20, 14, 38)}
    reach = {"pelvis@": (0, 0.4 * k, 0), "pelvis": (38, 0, 0), "body": (14, 0, 0), "head": (-42, 0, 0),
             **both_arms(-148, 12, -8), **legs_bent(16, 22, 40, 6)}
    paw = plus(reach, {"pelvis": (44, 0, 0), "head": (-46, 0, 0), **both_arms(-118, 20, -30), **legs_bent(-22, 70, 20, 8)})
    return a.act(3.2, [(0, crouch), (0.1, crouch), (0.22, spring), (0.42, reach), (0.75, paw), (1.3, reach), (2.0, paw),
                       (2.85, reach)], plant=False)


def leap_land(a):
    """Comes down on hands and feet, gives under the weight and pushes himself up again."""
    k, crouch = a.k, a.base["pelvis@"][1]
    hit = {"pelvis@": (0, crouch - 3.6 * k, 0.8 * k), "pelvis": (18, 0, 0), "body": (40, 0, 0), "head": (-48, 0, 0),
           **both_arms(-95, 10, -8)}
    give = plus(hit, {"pelvis@": (0, crouch - 4.1 * k, 0.6 * k), "body": (45, 0, 0), "head": (-54, 0, 0),
                      **both_arms(-99, 12, -14)})
    up = {"pelvis@": (0, crouch - 1.4 * k, 0), "pelvis": (6, 0, 0), "body": (16, 0, 0), "head": (-12, 0, 0),
          **both_arms(-14, 24, -44)}
    out = [(0, (1.6 * k, 0, -0.6 * k), 0, 14), (0.5, (1.6 * k, 0, -0.6 * k), 0, 14)]
    steps = {"right": out, "left": [(t, (-x, y, z), p, -w) for t, (x, y, z), p, w in out]}
    return a.act(0.85, [(0, hit), (0.12, give), (0.3, hit), (0.55, up)], steps)


def shell_guard(a):
    """Plates snap shut over him, he breathes inside for as long as they hold and then they open. No spin:
    a still ball bowed forward with the plated back on top, so it can't be taken for the roll."""
    length, k = 3.0, a.k
    drop = -2.4
    flare = {"pelvis@": (0, 0.8, 0), "body": (-10, 0, 0), "head": (-12, 0, 0), **both_arms(-20, 48, -30)}
    shut = {"pelvis@": (0, drop, 0), "pelvis": (52, 0, 0), "body": (0, 0, 0), "head": (40, 0, 0),
            "head@": (0, -3, 2), "right_arm@": (-5.5, -3, 0), "left_arm@": (5.5, -3, 0),
            "right_leg@": (0, 3, 0), "left_leg@": (0, 3, 0), **both_arms(-30, 0, -70), **legs_bent(-60, 0, 0)}
    breath = plus(shut, {"pelvis@": (0, drop + 0.6, 0), "pelvis": (48, 0, 0)})
    keys = [(0, {}), (0.08, flare), (0.24, shut)]
    keys += [(0.62 + 0.42 * i, breath if i % 2 == 0 else shut) for i in range(5)]
    keys += [(2.62, shut), (2.82, flare)]
    c = a.act(length, keys, plant=False)
    for b, size in (("head", 0.75), ("right_arm", 0.5), ("left_arm", 0.5), ("right_leg", 0.55), ("left_leg", 0.55)):
        one, small = (1.0,) * 3, (size,) * 3
        c.keys(b, [(0, one), (0.08, one), (0.24, small), (2.62, small), (2.86, one), (length, one)], "scl")
    return c


def climb_and_hide(a):
    """A little hop, then flat against whatever he is on, limbs spread and eyes up."""
    k, crouch = a.k, a.base["pelvis@"][1]
    hop = {"pelvis@": (0, crouch + 0.6 * k, 0), "body": (-8, 0, 0), "head": (6, 0, 0), **both_arms(-40, 50, -50)}
    flat = {"pelvis@": (0, crouch - 1.7 * k, -0.6 * k), "pelvis": (22, 0, 0), "body": (36, 0, 0), "head": (-46, 0, 0),
            **both_arms(-58, 74, -16, 24)}
    peek = plus(flat, {"head": (-50, 22, 0)})
    other = plus(flat, {"head": (-50, -22, 0)})
    out = (2.6 * k, 0, 0)
    wide = [(0.2, out, 0, 40), (0.85, out, 0, 40)]
    steps = {"right": wide, "left": [(t, (-x, y, z), p, -w) for t, (x, y, z), p, w in wide]}
    return a.act(1.15, [(0, {}), (0.09, hop), (0.22, flat), (0.45, peek), (0.68, other), (0.85, flat)], steps)


def slip_past(a):
    """His wrappings come loose and he sways inside them for the three seconds it lasts."""
    length, k = 3.0, a.k
    c = Clip(a.rig, length)

    def ease(u):
        x = max(0.0, min(1.0, u * length / 0.3, (1 - u) * length / 0.4))
        return x * x * (3 - 2 * x)

    def loose(bone, f, ch="rot"):
        rest = a.base.get(bone + "@" if ch == "pos" else bone, (0, 0, 0))
        c.fn(bone, lambda u: tuple(r + ease(u) * v for r, v in zip(rest, f(u * length))), ch)

    def swing(t, period, phase=0.0):
        return math.sin(2 * math.pi * (t / period + phase))

    loose("pelvis", lambda t: (1.6 * k * swing(t, 1.4), -0.5 * k - 0.3 * k * swing(t, 0.7), 0), "pos")
    loose("pelvis", lambda t: (0, 8 * swing(t, 1.4, 0.25), 7 * swing(t, 1.4)))
    loose("body", lambda t: (6 * swing(t, 0.7, 0.1), 14 * swing(t, 1.4, 0.4), -17 * swing(t, 1.4, -0.08)))
    loose("head", lambda t: (8 * swing(t, 0.7, 0.35), 10 * swing(t, 1.4, 0.55), 18 * swing(t, 1.4, -0.22)))
    loose("head", lambda t: (0.6 * swing(t, 1.4, -0.3), 0.9 + 0.4 * swing(t, 0.7), 0), "pos")
    for s, m in (("right", 1), ("left", -1)):
        loose(f"{s}_arm", lambda t, m=m: (26 * swing(t, 1.4, 0.2 * m), 0, m * 34 + 20 * swing(t, 1.4, -0.15)))
        loose(f"{s}_arm", lambda t, m=m: (m * (0.9 + 0.5 * swing(t, 0.7, 0.3)), -0.3, 0), "pos")
        loose(f"{s}_forearm", lambda t, m=m: (-30 + 26 * swing(t, 0.7, 0.3 * m), 0, 18 * swing(t, 1.4, -0.3)))
    c.stand(a.legs, stance=a.stance)
    return c


def magnetic_pull(a):
    """Both hands drawn back, thrown forward as the pulse leaves, then hauled in to his chest."""
    k, crouch = a.k, a.base["pelvis@"][1]
    draw = {"pelvis@": (0, crouch - 0.6 * k, 0.8 * k), "body": (-10, 0, 0), "head": (6, 0, 0), **both_arms(34, 14, -96)}
    throw = {"pelvis@": (0, crouch - 1.3 * k, -1.5 * k), "body": (18, 0, 0), "head": (-14, 0, 0), **both_arms(-106, 8, -4)}
    strain = plus(throw, {"body": (14, 0, 0), **both_arms(-100, 14, -10)})
    haul = {"pelvis@": (0, crouch - 1.0 * k, 1.4 * k), "body": (-16, 0, 0), "head": (10, 0, 0), **both_arms(-34, 20, -112)}
    steps = {"right": [(0.04, (0.6 * k, 0, 0), 0, 9), (0.18, (1.0 * k, 0, 2.2 * k), 0, 16), (0.95, (1.0 * k, 0, 2.2 * k), 0, 16)],
             "left": [(0.06, (-0.6 * k, 0, 0), 0, -7), (0.18, (-0.9 * k, 0, -2.4 * k), 0, -6), (0.95, (-0.9 * k, 0, -2.4 * k), 0, -6)]}
    return a.act(1.3, [(0, {}), (0.09, draw), (0.2, throw), (0.42, strain), (0.62, haul), (0.9, haul)], steps,
                 shake=(("right_forearm", "left_forearm", "body"), 0.22, 0.6, 2.2, 13))


def crystal_wall(a):
    """The right fist goes up, comes down into the ground at 0.35 s, when the wall starts, and drags it up."""
    k, crouch = a.k, a.base["pelvis@"][1]
    cock = {"pelvis@": (0, crouch, 0.8 * k), "body": (-12, 22, 0), "head": (6, -20, 0), "right_arm": (-138, 0, -34),
            "right_forearm": (-20, 0, 0), "left_arm": (-62, 16, -20), "left_forearm": (-40, 0, 0)}
    hit = {"pelvis@": (0, crouch - 5.0 * k, -1.6 * k), "pelvis": (16, 0, 0), "body": (48, -12, 0), "head": (-42, 10, 0),
           "right_arm": (-70, 8, 0), "right_forearm": (-4, 0, 0), "left_arm": (26, 0, -42), "left_forearm": (-34, 0, 0)}
    strain = plus(hit, {"body": (43, -14, 0), "right_forearm": (-20, 0, 0)})
    haul = {"pelvis@": (0, crouch - 0.6 * k, 0.6 * k), "body": (-12, 0, 0), "head": (2, 0, 0), **both_arms(-124, 14, -34)}
    top = plus(haul, {"body": (-15, 0, 0), **both_arms(-136, 18, -24)})
    steps = {"right": [(0.12, (0.6 * k, 0, 0), 0, 9), (0.3, (1.2 * k, 0, 2.6 * k), 0, 14), (0.95, (1.2 * k, 0, 2.6 * k), 0, 14)],
             "left": [(0.12, (-0.8 * k, 0, 0), 0, -9), (0.3, (-1.4 * k, 0, -2.0 * k), 0, -12), (0.95, (-1.4 * k, 0, -2.0 * k), 0, -12)]}
    return a.act(1.3, [(0, cock), (0.2, plus(cock, {"body": (-15, 26, 0), "right_arm": (-150, 0, -38)})), (0.35, hit),
                       (0.52, strain), (0.74, haul), (0.95, top)], steps,
                 shake=(("right_forearm", "body"), 0.36, 0.56, 2.4, 14))


def scare(a):
    """Hunched over with his claws in his own chest, then tears it open and looms forward."""
    grip = {"pelvis@": (0, 0.6, 0), "body": (24, 0, 0), "head": (20, 0, 0), "right_arm": (-46, -30, 0), "left_arm": (-46, 30, 0),
            "right_forearm": (-112, -36, 0), "left_forearm": (-112, 36, 0), "tail": (-18, 0, 0)}
    tear = {"pelvis@": (0, 4.2, 0.6), "body": (-20, 0, 0), "head": (14, 0, 0), "right_arm": (-44, 0, 72), "left_arm": (-44, 0, -72),
            "right_forearm": (-78, 0, 0), "left_forearm": (-78, 0, 0), "tail": (30, 0, 0)}
    loom = {"pelvis@": (0, 3.4, -3.4), "pelvis": (12, 0, 0), "body": (14, 0, 0), "head": (-26, 0, 8), "right_arm": (-86, 52, 24),
            "left_arm": (-86, -52, -24), "right_forearm": (-22, 0, 0), "left_forearm": (-22, 0, 0), "tail": (36, 0, 0)}
    sway = plus(loom, {"head": (-22, 0, -10), "right_arm": (-78, 60, 24), "left_arm": (-96, -44, -24), "tail": (26, 14, 8)})
    return a.act(1.4, [(0, grip), (0.22, plus(grip, {"body": (30, 0, 0), "head": (26, 0, 0)})), (0.38, tear), (0.54, loom),
                       (0.8, sway), (1.02, loom)],
                 shake=(("right_forearm", "left_forearm", "head"), 0.1, 1.0, 3.0, 13))


def take_over(a):
    """Winds the right arm back and throws it out; the arm runs on past its own length towards the machine."""
    k, crouch = a.k, a.base["pelvis@"][1]
    cock = {"pelvis@": (0, crouch - 0.4 * k, 0.8 * k), "body": (-4, 30, 0), "head": (2, -28, 0), "right_arm": (42, 0, 20),
            "right_forearm": (-108, 0, 0), "left_arm": (-58, 18, 0), "left_forearm": (-70, 0, 0)}
    throw = {"pelvis@": (0, crouch - 1.3 * k, -1.8 * k), "body": (13, -34, 0), "head": (-11, 32, 0), "right_arm": (-93, 36, 0),
             "right_forearm": (-3, 0, 0), "left_arm": (30, 0, -26), "left_forearm": (-40, 0, 0)}
    reach = plus(throw, {"body": (17, -38, 0), "head": (-14, 36, 0), "right_arm": (-90, 40, 0)})
    steps = {"right": [(0.05, (0.6 * k, 0, 0), 0, 9), (0.24, (0.9 * k, 0, 2.6 * k), 0, 12), (0.86, (0.9 * k, 0, 2.6 * k), 0, 12)],
             "left": [(0.05, (-0.6 * k, 0, 0), 0, -7), (0.24, (-0.9 * k, 0, -2.6 * k), 0, -8), (0.86, (-0.9 * k, 0, -2.6 * k), 0, -8)]}
    c = a.act(1.25, [(0, cock), (0.1, cock), (0.24, throw), (0.48, reach), (0.82, throw)], steps,
              shake=(("right_arm", "right_forearm"), 0.3, 0.8, 3.5, 9))
    # only the upper arm is scaled: the forearm hangs from it and is drawn out with it
    one = (1.0,) * 3
    c.keys("right_arm", [(0, one), (0.13, one), (0.24, (0.85, 1.45, 0.85)), (0.46, (0.66, 2.3, 0.66)),
                         (0.62, (0.72, 2.0, 0.72)), (0.76, (0.66, 2.25, 0.66)), (1.0, one), (1.25, one)], "scl")
    return c


def recall_clones(a):
    """Throws both arms wide to reach for them, then yanks them in and folds round the catch."""
    k, crouch = a.k, a.base["pelvis@"][1]
    wide = {"pelvis@": (0, crouch + 0.3 * k, 0), "body": (-10, 0, 0), "head": (-8, 0, 0), **both_arms(-12, 100, -6)}
    stretch = plus(wide, {"body": (-14, 0, 0), **both_arms(-20, 114, 0)})
    pull = {"pelvis@": (0, crouch - 1.2 * k, 0), "body": (10, 0, 0), "head": (-2, 0, 0), **both_arms(-62, -4, -104, -48)}
    give = plus(pull, {"pelvis@": (0, crouch - 1.8 * k, 0), "body": (15, 0, 0), "head": (4, 0, 0)})
    up = {"pelvis@": (0, crouch, 0), "body": (-8, 0, 0), "head": (-12, 0, 0), **both_arms(6, 24, -52)}
    c = a.act(1.1, [(0, wide), (0.16, stretch), (0.32, pull), (0.42, give), (0.6, pull), (0.82, up)],
              shake=(("right_forearm", "left_forearm"), 0.34, 0.6, 3.5, 13))
    one = (1.0,) * 3
    c.keys("body", [(0, one), (0.3, one), (0.42, (1.18, 0.9, 1.18)), (0.56, (0.95, 1.06, 0.95)), (0.72, one), (1.1, one)], "scl")
    return c


def powers(a):
    n, k = a.name, a.k
    crouch = a.base.get("pelvis@", (0, 0, 0))[1]
    if n == "heatblast":  # palm thrust; the free arm is thrown back
        return {"fire": level_shot(a, 0.6, 17, {"left_arm": (26, 0, -22), "left_forearm": (-72, 0, 0)}, 0.4),
                "flame_jet": flame_jet(a)}
    if n == "diamondhead":  # the left hand steadies the forearm that shoots
        return {"shoot": level_shot(a, 0.7, 23, {"left_arm": (-74, 56, 0), "left_forearm": (-34, 0, 0)}, 0.48, 2.6),
                "crystal_wall": crystal_wall(a)}
    if n == "fourarms":
        return {"slam": slam(a), **fourarms(a)}
    if n == "xlr8":  # thrown flat, claws trailing
        dash = {"pelvis@": (0, -2.4, -2), "pelvis": (16, 0, 0), "body": (34, 0, 0), "head": (-42, 0, 0), "tail": (-34, 0, 0),
                "right_arm": (62, 0, 14), "left_arm": (62, 0, -14), "right_forearm": (-12, 0, 0), "left_forearm": (-12, 0, 0)}
        c = a.act(0.7, [(0, dash), (0.42, dash)])
        return {"dash": c, "tornado_spin": tornado_spin(a)}
    if n == "upgrade":  # arms cross, then the pulse throws them open
        shut = {"body": (12, 0, 0), "head": (12, 0, 0), "right_arm": (-48, -26, 0), "left_arm": (-48, 26, 0),
                "right_forearm": (-96, -30, 0), "left_forearm": (-96, 30, 0)}
        open_ = {"body": (-12, 0, 0), "head": (-12, 0, 0), "right_arm": (-12, 0, 84), "left_arm": (-12, 0, -84),
                 "right_forearm": (-8, 0, 0), "left_forearm": (-8, 0, 0)}
        return {"pulse": a.act(0.8, [(0, shut), (0.14, open_), (0.5, open_)], shake=(("right_forearm", "left_forearm"), 0.16, 0.5, 4, 14)),
                "take_over": take_over(a)}
    if n == "greymatter":  # leans in, hand to chin, looks it over
        think = {"pelvis@": (0, crouch, -0.3), "body": (17, 0, 0), "head": (-6, 16, 7), "right_arm": (-52, -16, 0),
                 "right_forearm": (-104, -14, 0), "left_arm": (-34, 22, 0), "left_forearm": (-78, 40, 0)}
        return {"climb_and_hide": climb_and_hide(a), "analyse": a.act(1.3, [(0.16, think), (0.45, plus(think, {"head": (0, -18, -7)})), (0.75, plus(think, {"head": (-10, 12, 5)})),
                                       (0.95, plus(think, {"head": (-16, 0, 0), "right_arm": (-118, 10, 0), "right_forearm": (-60, 0, 0)}))])}
    if n == "wildvine":  # the arm whips out, then hauls back
        out = {"body": (12, -28, 0), "head": (-9, 26, 0), "pelvis@": (0, crouch - 1.2 * k, -1.6 * k), "right_arm": (-94, 32, 0),
               "right_forearm": (0, 0, 0), "left_arm": (22, 0, -22), "left_forearm": (-50, 0, 0)}
        haul = {"body": (-9, 24, 0), "head": (5, -22, 0), "pelvis@": (0, crouch - 0.8 * k, 1.2 * k), "right_arm": (-34, 6, 8),
                "right_forearm": (-104, 0, 0), "left_arm": (-40, 0, -10), "left_forearm": (-70, 0, 0)}
        return {"whip": a.act(0.75, [(0, out), (0.13, out), (0.32, haul), (0.45, haul)]), "seed_bombs": seed_bombs(a)}
    if n == "ditto":  # shakes himself into three
        lean_r = {"body": (4, 16, 20), "head": (0, -8, 12), "right_arm": (-20, 0, 86), "left_arm": (-20, 0, -50)}
        return {"split": a.act(0.7, [(0, {"body": (22, 0, 0), "right_arm": (-40, 0, -8), "left_arm": (-40, 0, 8)}), (0.12, lean_r),
                                     (0.24, flip(lean_r)), (0.4, {"body": (-8, 0, 0), "head": (-8, 0, 0), "right_arm": (0, 0, 96),
                                                                 "left_arm": (0, 0, -96)})]),
                "recall_clones": recall_clones(a)}
    if n == "eyeguy":  # chest out, arms back: the beam leaves the chest eye
        push = {"body": (-7, 0, 0), "head": (6, 0, 0), "pelvis@": (0, crouch - 0.8 * k, -1.2 * k), "right_arm": (38, 0, 30),
                "left_arm": (38, 0, -30), "right_forearm": (-66, 0, 0), "left_forearm": (-66, 0, 0)}
        kick = plus(push, {"body": (7, 0, 0), "head": (-6, 0, 0), "pelvis@": (0, crouch - 1.1 * k, 1.0 * k)})
        return {"beam": a.act(0.6, [(0, push), (0.05, push), (0.14, kick), (0.34, push)]), "ice_beam": ice_beam(a)}
    if n == "waybig":
        # forearms crossed while it charges; the ray leaves at 1.0 s and drives him back
        cross = {"body": (6, 0, 0), "head": (2, 0, 0), "right_arm": (-66, 4, 0), "left_arm": (-72, -4, 0),
                 "right_forearm": (-52, -64, 0), "left_forearm": (-46, 64, 0), "pelvis@": (0, crouch - 0.6 * k, 0)}
        fire = plus(cross, {"body": (15, 0, 0), "head": (-9, 0, 0), "pelvis@": (0, crouch - 1.2 * k, -0.6 * k)})
        shove = plus(cross, {"body": (-7, 0, 0), "head": (5, 0, 0), "pelvis@": (0, crouch - 1.0 * k, 0.8 * k)})
        steps = {"right": [(0, (1, 0, 0), 0, 7), (0.3, (1.5, 0, 10), 0, 14), (1.35, (1.5, 0, 10), 0, 14)],
                 "left": [(0, (-1, 0, 0), 0, -7), (0.3, (-1.5, 0, -10), 0, -6), (1.35, (-1.5, 0, -10), 0, -6)]}
        return {"charge": a.act(1.6, [(0, {}), (0.34, cross), (0.88, plus(cross, {"body": (-4, 0, 0), "head": (5, 0, 0)})), (0.99, fire),
                                      (1.1, shove), (1.3, cross)], steps, shake=(("right_forearm", "left_forearm"), 0.4, 0.95, 1.0, 11)),
                "stomp": stomp(a)}
    if n == "blitzwolfer":  # crouch, then chest open and muzzle to the sky
        howl = {"pelvis@": (0, crouch, 0), "body": (-19, 0, 0), "head": (-44, 0, 0), "right_arm": (34, 0, 34), "left_arm": (34, 0, -34),
                "right_forearm": (-58, 0, 0), "left_forearm": (-58, 0, 0)}
        return {"howl": a.act(1.05, [(0, {"body": (14, 0, 0), "head": (6, 0, 0)}), (0.15, howl), (0.7, howl)],
                              shake=(("head",), 0.18, 0.7, 1.6, 9)),
                "leap": leap(a), "leap_land": leap_land(a)}
    if n == "snareoh":  # both hands throw the bandages, then drag them in
        out = {"body": (15, 0, 0), "head": (-12, 0, 0), "pelvis@": (0, crouch - 0.9 * k, -1.4 * k), "right_arm": (-92, -7, 0),
               "left_arm": (-92, 7, 0), "right_forearm": (0, 0, 0), "left_forearm": (0, 0, 0)}
        haul = {"body": (-10, 0, 0), "head": (7, 0, 0), "pelvis@": (0, crouch - 0.6 * k, 1.2 * k), "right_arm": (-26, 0, 14),
                "left_arm": (-26, 0, -14), "right_forearm": (-106, 0, 0), "left_forearm": (-106, 0, 0)}
        return {"grab": a.act(0.75, [(0, out), (0.15, out), (0.34, haul), (0.48, haul)]), "slip_past": slip_past(a)}
    if n == "frankenstrike":  # arms up to call the bolt, then thrown down at the target
        call = {"body": (-13, 0, 0), "head": (-18, 0, 0), "right_arm": (-158, 0, 18), "left_arm": (-158, 0, -18),
                "right_forearm": (-20, 0, 0), "left_forearm": (-20, 0, 0)}
        cast = {"body": (17, 0, 0), "head": (-12, 0, 0), "pelvis@": (0, crouch - 1.2 * k, -1.2 * k), "right_arm": (-76, -4, 0),
                "left_arm": (-76, 4, 0), "right_forearm": (-8, 0, 0), "left_forearm": (-8, 0, 0)}
        return {"strike": a.act(0.85, [(0, call), (0.09, call), (0.24, cast), (0.52, cast)], shake=(("right_forearm", "left_forearm"), 0.24, 0.52, 3, 15)),
                "magnetic_pull": magnetic_pull(a)}
    return {}


def fourarms(a):
    """His combo: four punches, the haymaker, the guard and the thunder clap."""
    k, crouch = a.k, a.base["pelvis@"][1]
    upper = [(0, {"body": (4, 22, 0), "head": (-3, -20, 0), "right_arm": (30, 0, 12), "right_forearm": (-108, 0, 0), "left_arm": (-40, 12, 0), "left_forearm": (-78, 0, 0)}),
             (0.1, {"body": (12, -30, 0), "head": (-10, 28, 0), "pelvis@": (0, crouch - 0.6 * k, -1.2 * k), "right_arm": (-92, 32, 0),
                    "right_forearm": (-4, 0, 0), "left_arm": (-10, 0, -16), "left_forearm": (-94, 0, 0)}),
             (0.17, {"body": (12, -30, 0), "head": (-10, 28, 0), "right_arm": (-92, 32, 0), "right_forearm": (-4, 0, 0)})]
    lower = [(0, {"body": (8, 18, 0), "head": (-6, -16, 0), "right_arm_lower": (36, 0, 14), "right_forearm_lower": (-104, 0, 0)}),
             (0.1, {"body": (6, -26, 0), "head": (-5, 24, 0), "pelvis@": (0, crouch - 0.9 * k, -1.2 * k), "right_arm_lower": (-96, 26, 0),
                    "right_forearm_lower": (-10, 0, 0), "left_arm_lower": (12, 0, -20)}),
             (0.17, {"body": (4, -26, 0), "head": (-4, 24, 0), "right_arm_lower": (-104, 26, 0), "right_forearm_lower": (-10, 0, 0)})]
    out = {}
    for name, keys in (("upper", upper), ("lower", lower)):
        out[f"punch_{name}_right"] = a.act(0.4, keys)
        out[f"punch_{name}_left"] = a.act(0.4, [(t, flip(p)) for t, p in keys])
    over = {"body": (-14, 0, 0), "head": (4, 0, 0), "right_arm": (-164, 0, -4), "left_arm": (-164, 0, 4), "right_forearm": (-46, 0, 0),
            "left_forearm": (-46, 0, 0), "right_arm_lower": (24, 0, 20), "left_arm_lower": (24, 0, -20)}
    crash = {"body": (32, 0, 0), "head": (-24, 0, 0), "pelvis@": (0, crouch - 3.2 * k, -1.8 * k), "right_arm": (-56, -8, 0), "left_arm": (-56, 8, 0),
             "right_forearm": (-6, 0, 0), "left_forearm": (-6, 0, 0)}
    out["haymaker"] = a.act(0.65, [(0, over), (0.09, over), (0.21, crash), (0.34, crash)])
    wide = {"body": (-9, 0, 0), "head": (6, 0, 0)}
    shut = {"body": (15, 0, 0), "head": (-12, 0, 0), "pelvis@": (0, crouch - 1.0 * k, -1.0 * k)}
    for s, m in (("right", 1), ("left", -1)):
        for part, h in (("", -90), ("_lower", -76)):
            wide[f"{s}_arm{part}"], wide[f"{s}_forearm{part}"] = (h, 62 * m, 0), (-16, 0, 0)
            shut[f"{s}_arm{part}"], shut[f"{s}_forearm{part}"] = (h, -14 * m, 0), (-22, -20 * m, 0)
    out["clap"] = a.act(0.55, [(0, wide), (0.06, wide), (0.16, shut), (0.3, shut)])
    # guard: the lower forearms cross over the chest and the shoulders come up behind them; upper arms stay free
    g = Clip(a.rig, 1.2, True)
    g.fn("body", lambda u: (10 + 0.8 * wave(u, 1), 0, 0))
    g.fn("head", lambda u: (2, 0, 0))
    for s, m, h in (("right", 1, 0), ("left", -1, 8)):
        g.fn(f"{s}_arm_lower", lambda u, h=h, m=m: (-46 - h + 1.2 * wave(u, 1), -4 * m, 0))
        g.fn(f"{s}_forearm_lower", lambda u, h=h, m=m: (-74 - h, -62 * m, 0))
    out["guard"] = g
    return out


# ------------------------------------------------------------------ the odd bodies
def ghostfreak(a):
    a.base.update({"pelvis@": (0, 1.7, 0), "body": (5, 0, 0), "head": (-3, 3, 2), "right_arm": (-8, 0, 17), "left_arm": (-12, 0, -17),
                   "right_forearm": (-41, 0, 0), "left_forearm": (-39, 0, 0), "tail": (4, 8, 4)})
    tail = lambda c, amt, rx=0.0, n=1: c.fn("tail", lambda u: (rx + 5 * wave(u, n, 0.3), 12 * amt * wave(u, n, 0.12), 13 * amt * wave(u, n, 0.05)))

    def drift(L, lean, sway, arm, elbow, n=1):
        c = Clip(a.rig, L, True)
        c.fn("pelvis", lambda u: (0.5 * wave(u, n), 0.9 + 0.9 * wave(u, n, 0.2), 0), "pos")
        c.fn("pelvis", lambda u: (lean, 0, 0))
        c.fn("body", lambda u: (4 + 2.0 * wave(u, n, 0.1), 2 * wave(u, n), sway * wave(u, n)))
        c.fn("head", lambda u: (-lean * 0.8 - 3, 4 * wave(u, n, 0.35), 5 * wave(u, n, 0.45)))
        for s, m in (("right", 1), ("left", -1)):
            c.fn(f"{s}_arm", lambda u, m=m: (arm + 5 * wave(u, n, 0.1 * m), 0, m * (13 + 5 * wave(u, n, 0.3))))
            c.fn(f"{s}_forearm", lambda u, m=m: (elbow - 8 * wave(u, n, 0.2 + 0.1 * m), 0, 0))
        return tail(c, 1.0, lean * 0.8, n)
    up, up2 = claw(a)
    # claws raised, he folds in on himself and slips out of sight
    veil = {"pelvis@": (0, 2.0, 0), "body": (-16, 0, 0), "head": (-14, 0, 0), "right_arm": (-118, 0, 42), "left_arm": (-118, 0, -42),
            "right_forearm": (-50, 0, 0), "left_forearm": (-50, 0, 0), "tail": (18, 0, 0)}
    fold = {"pelvis@": (0, 0.4, 0), "body": (30, 0, 0), "head": (16, 0, 0), "right_arm": (-62, -34, 0), "left_arm": (-62, 34, 0),
            "right_forearm": (-84, -30, 0), "left_forearm": (-84, 30, 0), "tail": (-26, 0, 0)}
    return {"idle": drift(4.0, 0, 3, -10, -34), "walk": drift(1.6, 14, 4, 12, -26), "run": drift(1.0, 30, 3, 40, -18),
            "fly": drift(2.4, 26, 5, 34, -22), "transform": transform(a), "attack": up, "attack2": up2,
            "phase": a.act(0.9, [(0, {}), (0.16, veil), (0.4, fold), (0.6, fold)]), "scare": scare(a)}


def ripjaws(a):
    """Out of the water he stands on his tail, so the wave that drives him runs up from it."""
    def slither(L, lean, swing, arm, elbow):
        c = Clip(a.rig, L, True)
        c.fn("pelvis", lambda u: (0.1 * swing * wave(u, 1, 0.25), -0.3 + 0.3 * wave(u, 2), 0), "pos")
        c.fn("pelvis", lambda u: (lean * 0.4, 0.5 * swing * wave(u, 1), 0.2 * swing * wave(u, 1, 0.1)))
        c.fn("body", lambda u: (lean * 0.6 + 1.2 * wave(u, 2), -0.7 * swing * wave(u, 1, -0.08), -0.2 * swing * wave(u, 1)))
        c.fn("head", lambda u: (-lean * 0.8, 0.2 * swing * wave(u, 1, -0.1), 0))
        c.fn("tail", lambda u: (-lean * 0.4, swing * wave(u, 1, 0.3), 0))
        for s, m in (("right", 1), ("left", -1)):
            c.fn(f"{s}_arm", lambda u, m=m: (arm + 1.1 * swing * m * wave(u, 1, -0.05), 0, m * 11))
            c.fn(f"{s}_forearm", lambda u, m=m: (elbow - 0.5 * swing * m * wave(u, 1, -0.15), 0, 0))
        return c
    hit, hit2 = claw(a)
    back = {"body": (-10, 0, 0), "head": (-26, 0, 0), "right_arm": (-70, 34, 0), "left_arm": (-70, -34, 0), "right_forearm": (-40, 0, 0), "left_forearm": (-40, 0, 0)}
    snap = {"pelvis@": (0, -1.2, -3), "pelvis": (12, 0, 0), "body": (34, 0, 0), "head": (-22, 0, 0), "tail": (-20, 0, 0), "right_arm": (-78, -12, 0),
            "left_arm": (-78, 12, 0), "right_forearm": (-34, 0, 0), "left_forearm": (-34, 0, 0)}
    return {"idle": slither(4.0, 4, 3, -8, -34), "walk": slither(0.7, 11, 12, -6, -36), "run": slither(0.46, 24, 15, 30, -30),
            "transform": transform(a), "attack": hit, "attack2": hit2, "tail_sweep": tail_sweep(a),
            "bite": a.act(0.65, [(0, back), (0.05, back), (0.15, snap), (0.22, plus(snap, {"head": (-6, 0, 0)})), (0.32, plus(snap, {"head": (-10, 9, 0)})),
                                 (0.42, plus(snap, {"head": (-8, -9, 0)}))])}


def quadruped(a):
    rig, bug = a.rig, a.name == "stinkfly"
    legs = []
    for s in ("right", "left"):
        for pair, names, bend in (("_front", ("arm", "forearm", "hand"), -1), ("_hind", ("leg", "shin", "foot"), 1)):
            z = [v - rig.pivot[f"{s}_{names[2]}"][2] for c in a.model.bones[f"{s}_{names[2]}"].cubes for v in (c.lo[2], c.hi[2])]
            leg = Leg(rig, s, max(z), min(z), *names, bend=bend)
            leg.key = s + pair
            legs.append(leg)
    a.legs = legs
    a.base = {"pelvis@": (0, -0.6, 0), "pelvis": (0, 0, 0), "body": (0, 0, 0), "head": (0, 0, 0), "tail": (0, 0, 0)}
    a.stance = {}

    def wings(c, beats, amp, rest=0.0):
        for s, m in (("right", 1), ("left", -1)):
            if f"{s}_wing" in a.bones:
                c.fn(f"{s}_wing", lambda u, m=m: (0, 0, m * (rest + amp * wave(u, beats))))
        return c

    def run(L, speed, phases, duty, lift, bob, pitch, head):
        c = Clip(rig, L, True, 2 * FPS)
        c.fn("pelvis", lambda u: (0, -1.0 + bob * wave(u, 2 if pitch < 3 else 1, 0.5), 0.3 * wave(u, 1)), "pos")
        c.fn("pelvis", lambda u: (pitch * wave(u, 1, 0.12), 1.5 * wave(u, 1), 1.4 * wave(u, 1, 0.1)))
        c.fn("body", lambda u: (0.4 * pitch * wave(u, 1, 0.3), 0, 0))
        c.fn("head", lambda u: (head - 0.9 * pitch * wave(u, 1, 0.08), -1.5 * wave(u, 1), 0))
        c.fn("tail", lambda u: ((4 if bug else -6) + (3 if bug else 7) * wave(u, 1, 0.3), 9 * wave(u, 1, 0.2), 0))
        feet = {}
        for leg in legs:
            f = foot_track(leg, L, speed * 320, duty, lift, 0, 22, abs(leg.ankle[0]), 0.0, 0)
            feet[leg.key] = tuple(np.array(v) for v in zip(*[f(u - phases[leg.key]) for u in c.u]))
        return wings(c.plant(legs, feet), 6, 7, -6 if bug else 0)

    trot = {"right_front": 0.0, "left_hind": 0.0, "left_front": 0.5, "right_hind": 0.5}
    L = 4.0
    still = Clip(rig, L, True)
    still.fn("pelvis", lambda u: (0.3 * wave(u, 1), -0.6 + 0.15 * wave(u, 2), 0), "pos")
    still.fn("pelvis", lambda u: (0.5 * wave(u, 2), 0, 0.8 * wave(u, 1)))
    still.fn("body", lambda u: (0.9 * wave(u, 2, 0.1), 0, 0))
    # Wildmutt has no eyes: his head never stops working the air
    still.keys("head", [(0, (0, 0, 0)), (0.7, (9, 13, 4)), (1.1, (4, 16, 5)), (1.5, (10, 15, 4)), (2.3, (-8, -4, -3)), (2.9, (7, -17, -5)),
                        (3.3, (2, -14, -4)), (L, (0, 0, 0))])
    still.fn("tail", lambda u: (3 * wave(u, 2), 11 * wave(u, 1, 0.2), 0))
    wings(still, 16, 9, -8)
    still.stand(legs)
    out = {"idle": still, "walk": run(0.4 if not bug else 0.3, WALK, trot, 0.5 if not bug else 0.42, 2.6, 0.45, 1.0, 2)}
    if not bug:
        out["run"] = run(0.42, RUN + 0.05, {"right_hind": 0.0, "left_hind": 1 / 12, "right_front": 5 / 12, "left_front": 0.5}, 0.27, 4.4, 1.0, 7.0, 4)

    def act(length, keys, planted=True):
        c = Clip(rig, length)
        for b in sorted({b for _, p in keys for b in p}):
            rest = a.base.get(b, (0, 0, 0))
            ks = [(t, p[b]) for t, p in keys if b in p]
            ks = ([] if ks[0][0] == 0 else [(0.0, rest)]) + ks + [(length, rest)]
            c.keys(b.rstrip("@"), ks, "pos" if b.endswith("@") else "rot")
        return c.stand(legs) if planted else c

    if bug:
        c = Clip(rig, 0.8, True)
        c.fn("pelvis", lambda u: (0, 0.5 * wave(u, 1), 0), "pos")
        c.fn("pelvis", lambda u: (6 + 1.5 * wave(u, 1, 0.2), 0, 1.5 * wave(u, 1, 0.4)))
        c.fn("head", lambda u: (-5 + 2 * wave(u, 1, 0.45), 0, 0))
        c.fn("tail", lambda u: (8 + 6 * wave(u, 1, 0.3), 0, 0))
        for s in ("right", "left"):
            for i, (hip, knee, tuck, fold) in enumerate((("arm", "forearm", 34, 62), ("leg", "shin", 46, 58))):
                c.fn(f"{s}_{hip}", lambda u, t=tuck, i=i: (t + 5 * wave(u, 1, 0.2 * i), 0, 0))
                c.fn(f"{s}_{knee}", lambda u, f=fold, i=i: (f + 6 * wave(u, 1, 0.1 + 0.2 * i), 0, 0))
        out["fly"] = wings(c, 6, 52)
        rear = {"head": (-20, 0, 0), "body": (-7, 0, 0), "pelvis@": (0, -0.4, 1.0)}
        jab = {"head": (17, 0, 0), "body": (7, 0, 0), "pelvis@": (0, -1.0, -2.0), "tail": (-14, 0, 0)}
        out["attack"] = act(0.4, [(0, rear), (0.1, jab), (0.17, jab)])
        # the glob leaves as his head snaps forward; then his neck whips back
        out["spit"] = act(0.55, [(0, jab), (0.04, jab), (0.14, rear), (0.3, {"head": (4, 0, 0), "body": (1, 0, 0), "pelvis@": (0, -0.7, 0)})])
        # rears back, then goes head first with the wings swept and the legs tucked along the belly
        cock = {"pelvis@": (0, 0.4, 0.8), "pelvis": (-24, 0, 0), "head": (-18, 0, 0), "tail": (22, 0, 0),
                "right_wing": (0, -16, 34), "left_wing": (0, 16, -34)}
        plunge = {"pelvis@": (0, -0.4, -1.6), "pelvis": (52, 0, 0), "body": (6, 0, 0), "head": (-22, 0, 0), "tail": (-26, 0, 0),
                  "right_wing": (0, 62, 14), "left_wing": (0, -62, -14)}
        for s in ("right", "left"):
            for pose, hip, knee in ((cock, -20, 40), (plunge, 62, 24)):
                pose.update({f"{s}_arm": (hip, 0, 0), f"{s}_forearm": (knee, 0, 0), f"{s}_leg": (hip, 0, 0), f"{s}_shin": (knee, 0, 0)})
        buzz = plus(plunge, {"right_wing": (0, 56, 24), "left_wing": (0, -56, -24)})
        dive = [(0, {}), (0.1, cock), (0.24, plunge)] + [(0.36 + 0.14 * i, buzz if i % 2 == 0 else plunge) for i in range(6)]
        out["dive"] = act(1.4, dive, planted=False)
    else:
        low = {"pelvis@": (0, -2.4, 1.2), "pelvis": (-4, 0, 0), "head": (-16, 0, 0)}
        for name, m in (("attack", 1), ("attack2", -1)):
            bite = {"pelvis@": (0, -1.4, -2.2), "pelvis": (4, 0, 0), "head": (13, 12 * m, 14 * m), "body": (3, 0, 0), "tail": (-16, 0, 0)}
            out[name] = act(0.4, [(0, low), (0.1, bite), (0.18, plus(bite, {"head": (4, -10 * m, -8 * m)}))])
        fly = {"pelvis@": (0, 1.0, 0), "pelvis": (-16, 0, 0), "head": (6, 0, 0), "tail": (-24, 0, 0)}
        dive = {"pelvis@": (0, 1.0, 0), "pelvis": (13, 0, 0), "head": (-14, 0, 0), "tail": (10, 0, 0)}
        for s in ("right", "left"):
            fly.update({f"{s}_arm": (-74, 0, 0), f"{s}_forearm": (-22, 0, 0), f"{s}_leg": (56, 0, 0), f"{s}_shin": (12, 0, 0), f"{s}_foot": (30, 0, 0)})
            dive.update({f"{s}_arm": (-50, 0, 0), f"{s}_forearm": (-10, 0, 0), f"{s}_leg": (-8, 0, 0), f"{s}_shin": (34, 0, 0), f"{s}_foot": (0, 0, 0)})
        out["pounce"] = act(0.8, [(0, fly), (0.3, fly), (0.55, dive)], planted=False)
        j = Clip(rig, 1.0, True)
        for b, v in fly.items():
            if not b.endswith("@"):
                j.fn(b, lambda u, v=v: tuple(0.6 * x for x in v))
        out["jump"] = j
        # no eyes: nose to the ground, the gills working from side to side, then up once he has it
        sniff = {"pelvis@": (0, -2.8, -1.0), "pelvis": (7, 0, 0), "head": (32, 0, 0), "tail": (16, 0, 0)}
        left = plus(sniff, {"head": (30, 26, 13), "body": (0, 5, 0), "tail": (14, -16, 0)})
        right = plus(sniff, {"head": (30, -26, -13), "body": (0, -5, 0), "tail": (14, 16, 0)})
        found = {"pelvis@": (0, -0.2, 0.8), "pelvis": (-6, 0, 0), "head": (-32, 0, 0), "body": (-4, 0, 0), "tail": (28, 0, 0)}
        c = act(1.9, [(0, {}), (0.12, {"pelvis@": (0, -0.4, 0.6), "head": (-10, 0, 0)}), (0.34, sniff), (0.55, left), (0.82, right),
                      (1.06, plus(left, {"head": (30, 16, 8)})), (1.34, found), (1.62, plus(found, {"head": (-27, 7, 0)}))])
        c.fn("head", lambda u: (3.5 * math.sin(2 * math.pi * 9 * u * 1.9) if 0.34 < u * 1.9 < 1.16 else 0.0, 0, 0))
        out["scent_track"] = c
    c = act(1.0, [(0, {"pelvis@": (0, -4, 0), "head": (28, 0, 0), "tail": (-20, 0, 0)}), (0.16, {"pelvis@": (0, -4, 0), "head": (28, 0, 0)}),
                  (0.42, {"pelvis@": (0, 0.0, 0), "pelvis": (-3, 0, 0), "head": (-26, 0, 0), "tail": (18, 0, 0)}), (0.62, {"head": (-22, 0, 0)})])
    c.keys("root", [(0, (0.05,) * 3), (0.24, (1.1,) * 3), (0.38, (0.97,) * 3), (0.5, (1.0,) * 3), (1.0, (1.0,) * 3)], "scl")
    out["transform"] = wings(c, 14, 30)
    return out


def heatblast_fly(a):
    """Rocket pose: flat out, head up, arms trailing, everything shivering in the slipstream."""
    c = Clip(a.rig, 1.0, True)
    c.fn("pelvis", lambda u: (0, 0.5 * wave(u, 1), 0), "pos")
    c.fn("pelvis", lambda u: (58 + 2 * wave(u, 1, 0.1), 0, 2.5 * wave(u, 1)))
    c.fn("body", lambda u: (5 + 1.5 * wave(u, 1, 0.3), 0, -1.5 * wave(u, 1)))
    c.fn("head", lambda u: (-42 + 2 * wave(u, 1, 0.45), 0, 0))
    for s, m in (("right", 1), ("left", -1)):
        c.fn(f"{s}_arm", lambda u, m=m: (14 + 3 * wave(u, 2, 0.2 * m), 0, m * 16))
        c.fn(f"{s}_forearm", lambda u, m=m: (-10 + 4 * wave(u, 2, 0.3 * m), 0, 0))
        c.fn(f"{s}_leg", lambda u, m=m: (5 + 5 * m * wave(u, 1), 0, m * 2))
        c.fn(f"{s}_shin", lambda u, m=m: (13 - 6 * m * wave(u, 1, -0.1), 0, 0))
        c.fn(f"{s}_foot", lambda u: (40, 0, 0))
    return c


def cannonbolt_roll(a):
    """The pelvis sits at the middle of the shell, so turning it turns the whole ball; everything else tucks in."""
    c = Clip(a.rig, 0.4, True)
    c.fn("pelvis", lambda u: (360.0 * u, 0, 0))
    # the limbs are drawn up under the plates: shrunk and pulled to the middle, or they would stick out of the ball
    for b, size in (("head", 0.75), ("right_arm", 0.5), ("left_arm", 0.5), ("right_leg", 0.55), ("left_leg", 0.55)):
        c.fn(b, lambda u, size=size: (size,) * 3, "scl")
    c.fn("head", lambda u: (40, 0, 0))
    c.fn("head", lambda u: (0, -3, 2), "pos")
    for s, m in (("right", 1), ("left", -1)):
        c.fn(f"{s}_arm", lambda u: (-30, 0, 0))
        c.fn(f"{s}_forearm", lambda u: (-70, 0, 0))
        c.fn(f"{s}_arm", lambda u, m=m: (-5.5 * m, -3, 0), "pos")
        c.fn(f"{s}_leg", lambda u: (-60, 0, 0))
        c.fn(f"{s}_leg", lambda u: (0, 3, 0), "pos")
    return c


def clips(name):
    a = Alien(name)
    if name == "ghostfreak":
        return ghostfreak(a)
    if name == "ripjaws":
        return ripjaws(a)
    if name in ("wildmutt", "stinkfly"):
        return quadruped(a)
    hit, hit2 = (claw if name in ("xlr8", "blitzwolfer", "wildvine", "greymatter") else punch)(a)
    out = {"idle": idle(a), "walk": stride(a, WALK, False), "run": stride(a, SPRINTERS.get(name, RUN), True), "jump": airborne(a),
           "transform": transform(a), "attack": hit, "attack2": hit2, **powers(a)}
    if name == "heatblast":
        out["fly"] = heatblast_fly(a)
    if name == "cannonbolt":
        out["roll"] = cannonbolt_roll(a)
        out["shell_guard"] = shell_guard(a)
    return out


def specs(name):
    """The clips as export data. Whole-body loops name every bone, still ones too: the game adds the head turn and
    lays attacks on top of what the loop set this frame, and a bone nobody set would keep last frame's sum."""
    out, bones = {}, [b for b in aliens.ALIENS[name]().bones if b != "root"]
    for k, c in clips(name).items():
        length, looping, channels = c.spec()
        if (looping and k != "guard") or k == "transform":
            for b in bones:
                channels.setdefault(b, {}).setdefault("rotation", {"0.000": [0.0, 0.0, 0.0]})
            channels["pelvis"].setdefault("position", {"0.000": [0.0, 0.0, 0.0]})
        out[k] = (length, looping, channels)
    return out
