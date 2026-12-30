"""Animation clips for the bosses and mobs, built with motion.py.

Attack clips are written in server time: `hit` is the entity's wind-up (AttackKind ticks / 20), the moment
the damage lands, and `lead` is the attack controller's transition, which spec() cuts from the front.
Keep both in step with the entity class. test_motion.py checks the exported result.
"""
import math

import numpy as np

import creatures
import kraab
from motion import Clip, Leg, Rig, clip_matrix, foot_track, gait, pchip, smooth, wave


def sym(name, value, other=None):
    """A value for the right and left bone of a pair; the left one is mirrored (ry and rz flip)."""
    x, y, z = value
    a, b, c = other if other else (x, -y, -z)
    return {f"right_{name}": (x, y, z), f"left_{name}": (a, b, c)}


def base_of(*parts):
    out = {}
    for p in parts:
        out.update(p)
    return out


def tremor(c, bone, t0, t1, amp, hz, axis=0, ch="rot"):
    """A fading shake between t0 and t1 seconds."""
    def f(u):
        t = u * c.length
        if not t0 < t < t1:
            return (0, 0, 0)
        k = math.sin(math.pi * (t - t0) / (t1 - t0))
        v = [0.0, 0.0, 0.0]
        v[axis] = amp * k * math.sin(2 * math.pi * hz * (t - t0))
        return v
    return c.fn(bone, f, ch)


def corners(model, skip=()):
    """Every cube corner of a model by bone, for finding what touches the floor."""
    out = {}
    for c in model.cubes:
        if not c.bone.startswith(skip):
            lo, hi = c.lo, c.hi
            out.setdefault(c.bone, []).extend((x, y, z) for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2]))
    return {b: np.array(v, float) for b, v in out.items()}


def clear_floor(c, model, turn=None, held=()):
    """Swing an arm up, by 45 degrees at most, while its hand (or a held bone, such as a shield) is under the floor.

    turn(side, t) -> -1 to swing it forward (the default) or 1 to swing it back.
    """
    solid = corners(model)
    for s in ("right", "left"):
        arm, fore = f"{s}_arm", f"{s}_forearm"
        low = [fore] + [b for b in held if c.rig.parent[b] == fore]
        extra = np.zeros(c.n + 1)
        for i in range(c.n + 1):
            way = turn(s, c.t[i]) if turn else -1
            rot = {b: v[i].copy() for b, v in c.rot.items()}
            pos = {b: v[i] for b, v in c.pos.items()}
            for deg in range(0, 46):
                w = c.rig.fk(rot, pos)
                if min((solid[b] @ w[b][0].T + w[b][1])[:, 1].min() for b in low) >= -0.05:
                    break
                rot[arm][0] += way
                rot[fore][0] += 0.5 * way
            extra[i] = deg * way
        if not extra.any():
            continue
        def pad(v):  # a loop carries on past its ends (its last frame is its first)
            return np.concatenate([v[-3:-1], v, v[1:3]]) if c.loop else np.pad(v, 2, mode="edge")
        wide = pad(extra)
        wide = np.array([max(wide[i:i + 5], key=abs) for i in range(c.n + 1)])
        ease = np.convolve(pad(wide), (0.1, 0.2, 0.4, 0.2, 0.1), "valid")
        c.rot[arm][:, 0] += ease
        c.rot[fore][:, 0] += 0.5 * ease
    return c


def collapse(model, rig, legs, base, stance, length, kneel, skip=(), reel=(-10, 8), chest=0.0, lying=None, held=()):
    """Death of a two-legged mob: reel back, drop to the knees, pitch forward and lie still.

    kneel is how far the hips drop (px); chest the curl left in the chest on the ground. The body is kept
    resting on the floor through the fall by its lowest cube corner; skip names bones left out of that.
    lying = {bone: (kneeling, prone)} poses a weapon so it never points through the floor; see clear_floor for held.
    """
    c = Clip(rig, length)
    k = length / 2.0
    g = lambda n: np.array(base.get(n, (0, 0, 0)), float)
    poses = [
        (0.20, {"pelvis@": g("pelvis@") + (0, -1, 2.0), "pelvis": (reel[0] * 0.4, 0, 0),
                "body": g("body") + (reel[0], reel[1], 2), "head": (-18, -10, 6),
                **sym("arm", (10, 0, 22)), **sym("forearm", (-50, 0, 0))}),
        (0.58, {"pelvis@": g("pelvis@") + (0, -kneel * 0.55, 0.5), "pelvis": (4, 0, 2),
                "body": (18, 4, -4), "head": (20, 4, -8), **sym("arm", (-14, 0, 10)), **sym("forearm", (-24, 0, 0))}),
        (0.84, {"pelvis@": g("pelvis@") + (0, -kneel, 0), "pelvis": (0, 0, 0), "body": (26, 0, 3),
                "head": (30, -4, 6), **sym("arm", (-22, 0, 6)), **sym("forearm", (-14, 0, 0))}),
        (1.02, {"pelvis@": g("pelvis@") + (0, -kneel, 0), "body": (30, 0, 1), "head": (26, 0, 2),
                **sym("arm", (-24, 0, 8)), **sym("forearm", (-18, 0, 0))}),
        (1.20, {"body": (24, 3, 0), "head": (6, 12, 0), "right_arm": (-60, 0, 16), "left_arm": (-20, 0, -14)}),
        # on the floor: one arm thrown out ahead, the other along the side
        (1.46, {"pelvis@": g("pelvis@") + (0, -kneel, 0), "pelvis": (0, 0, 3), "body": (chest, 6, 0),
                "head": (-22, 34, 0), "right_arm": (-164, 0, 24), "right_forearm": (-8, 0, 0),
                "left_arm": (6, 0, -22), "left_forearm": (-8, 0, 0)}),
    ]
    for n, (kneeling, prone) in (lying or {}).items():
        for i, v in ((1, kneeling), (2, kneeling), (3, kneeling), (5, prone)):
            poses[i][1][n] = v
    for n in dict.fromkeys(b for _, p in poses for b in p):
        ks = [(0.0, g(n))] + [(t * k, p[n]) for t, p in poses if n in p]
        c.keys(n.rstrip("@"), ks, "pos" if n.endswith("@") else "rot")
    feet = {}
    for leg in legs:
        (x, _, z), yaw = stance.get(leg.side, ((0, 0, 0), 0))
        v = pchip(*zip(*[(t, (x, 0, z, p, yaw)) for t, p in ((0, 0), (0.25 * k, 8), (0.58 * k, 46), (0.84 * k, 74),
                                                              (length, 74))]), c.t)
        feet[leg.key] = (v[:, :3], v[:, 3], v[:, 4])
    c.plant(legs, feet)
    fall0, fall1 = 0.98 * k, 1.46 * k
    late = smooth((c.t - fall0 - 0.4 * (fall1 - fall0)) / (0.75 * (fall1 - fall0)))
    for leg, spread in zip(legs, (5.0, -8.0)):  # the legs straighten out behind as the body goes down
        for n, flat in zip(leg.names, ((4.0, 0.0, spread), (10.0, 0.0, 0.0), (52.0, 0.0, 0.0))):
            c.rot[n] += late[:, None] * (np.array(flat) - c.rot[n])

    def pitch(t):
        """Pivoting over: slow to start, fastest at the floor, one small bounce."""
        if t <= fall0:
            return 0.0
        if t < fall1:
            return 88 * ((t - fall0) / (fall1 - fall0)) ** 2.2
        q = (t - fall1) / (0.2 * k)
        return 88 - (4 * math.sin(math.pi * q) * (1 - q) if q < 1 else 0)
    c.rot["root"] = np.array([(pitch(t), 0, 0) for t in c.t])
    knees = np.array([0.0, 2.0, legs[0].toe])
    c.pos["root"] = np.array([knees - clip_matrix(r) @ knees for r in c.rot["root"]])
    solid = corners(model, ("right_arm", "left_arm", "right_forearm", "left_forearm", *skip))
    arms = {b: v for b, v in corners(model, skip).items() if b not in solid}
    for i, w in enumerate(c.world()):
        low = min((v @ w[b][0].T + w[b][1])[:, 1].min() for b, v in solid.items())
        c.pos["root"][i, 1] -= min(low, 0.0) if c.t[i] < fall0 else low
        if c.t[i] >= fall0:  # thick arms prop the body up a little; the rest of them sinks out of sight
            under = min((v @ w[b][0].T + w[b][1])[:, 1].min() for b, v in arms.items()) - low
            c.pos["root"][i, 1] -= min(0.0, under + 0.8) * float(smooth((c.t[i] - fall0) / (fall1 - fall0)))
    return clear_floor(c, model, lambda s, t: 1 if s == "left" and t > 0.5 * (fall0 + fall1) else -1, held)


# ------------------------------------------------------------------ Vilgax
def vilgax():
    model = creatures.vilgax()
    rig = Rig.of(model)
    legs = [Leg(rig, s, 6.0, -7.0) for s in ("right", "left")]
    lead = 0.15
    # A wide, heavy stance with the left foot forward. Every clip starts and ends in it.
    stance = {"right": ((1.4, 0, 2.4), 12.0), "left": ((-1.4, 0, -2.4), -9.0)}
    base = base_of({"pelvis@": (0, -1.2, 0), "pelvis": (2, 3, 0), "body": (5, 3, 0), "head": (-4, -5, 0)},
                   sym("arm", (-4, 0, 9), (-9, 0, -9)), sym("forearm", (-24, 0, 0), (-30, 0, 0)))

    chains = creatures.vilgax_tentacle_bones()
    tips = [(0, -ln / 3.0 - 0.8, 0) for _, ln in creatures.VILGAX_TENTACLES]
    curl = np.arange(len(chains)) * 1.7

    def beard(c, wind=(0, 0, 0), alive=46.0, back=True):
        """The beard: heavy, springy, resting on the chest plate, with a slow curl of its own."""
        turns = np.round(c.length * 0.45 + 0.5 + 0.34 * (np.arange(len(chains)) % 3))
        rate = 2 * np.pi * turns / c.length

        def gust(t):
            return np.stack([alive * np.sin(rate * t + curl), 0 * curl,
                             -alive * 0.7 * (1 + np.sin(rate * t + curl * 1.3))], 1)
        c.dangle(chains, tips, gravity=380, stiff=0.004, drag=0.03, follow=0.8, wind=wind, wall=("body", -7.1), gust=gust,
                 floor=1.4, limit=42 if back else 55)
        if not c.loop and back:
            c.rejoin([b for chain in chains for b in chain])
        return c

    # Idle: two slow breaths and one shift of weight across planted feet; the head scans and holds.
    L = 6.4
    idle = Clip(rig, L, True)
    idle.fn("pelvis", lambda u: (1.6 + 0.5 * wave(u, 2, 0.1), 3 + 1.6 * wave(u, 1), 1.7 * wave(u, 1, 0.02)))
    idle.fn("pelvis", lambda u: (1.5 * wave(u, 1), -1.2 + 0.22 * wave(u, 2, 0.05), 0.4 * wave(u, 1, 0.2)), "pos")
    idle.fn("body", lambda u: (4.6 - 2.1 * wave(u, 2), 3 - 1.4 * wave(u, 1, -0.05), -1.9 * wave(u, 1, -0.03)))
    idle.keys("head", [(0, (-4, -5, 0)), (0.9, (-3, -5, 0)), (1.35, (-5, 12, -2)), (2.7, (-3, 13, -2)),
                       (3.1, (-1, -14, 1)), (4.6, (-4, -16, 1.5)), (5.1, (-5, -5, 0)), (L, (-4, -5, 0))])
    for s, k, ph in (("right", 1, 0.0), ("left", -1, 0.07)):
        rest_arm, rest_elbow = base[f"{s}_arm"], base[f"{s}_forearm"]
        idle.fn(f"{s}_arm", lambda u, k=k, ph=ph, r=rest_arm: (
            r[0] + 1.4 * wave(u, 2, -0.1 - ph), 0, r[2] + k * 1.5 * wave(u, 2, -0.06 - ph) - 0.9 * wave(u, 1, -0.08)))
        idle.fn(f"{s}_forearm", lambda u, ph=ph, r=rest_elbow: (r[0] - 2.4 * wave(u, 2, -0.16 - ph), 0, 0))
    idle.stand(legs, stance=stance)
    beard(idle)

    # The clip speeds match WALK_CLIP_SPEED and RUN_CLIP_SPEED in VilgaxEntity.
    walk = gait(rig, legs, 0.98, 0.17, duty=0.55, lift=2.6, strike=20, push=40, width=4.4, bias=1.0, toe_out=8, lean=7,
                crouch=0.6, bob=0.5, sway=1.3, turn=7, chest=9, tilt=3.2, jolt=0.75, arms=22, elbow=(20, 24), spread=9)
    beard(walk, wind=(0, 0, 130), alive=30)
    run = gait(rig, legs, 0.8, 0.24, duty=0.4, lift=5.5, strike=8, push=48, width=3.8, bias=1.5, toe_out=5, lean=17,
               crouch=1.2, bob=1.3, sway=0.9, turn=9, chest=13, tilt=3.0, jolt=0.6, arms=40, elbow=(46, 30), spread=11,
               run=True)
    beard(run, wind=(0, 0, 330), alive=40)

    # Overhead smash (10 + 14 ticks): he loads the back foot and coils to the right, then steps in and lets
    # hips, chest, shoulder and fist arrive one after another. The fist follows through low before he resets.
    order = {"pelvis": -0.055, "body": -0.03, "head": -0.02, "right_forearm": 0.015, "left_arm": 0.02,
             "left_forearm": 0.05}
    melee = Clip(rig, 1.2).poses(base, [
        (0.20, {"pelvis@": (1.4, -2.6, 2.0), "pelvis": (0, 12, 2), "body": (4, 16, 3), "head": (-4, -24, 0),
                "right_arm": (-60, 0, 26), "right_forearm": (-92, 0, 0), "left_arm": (-40, 0, -14),
                "left_forearm": (-54, 0, 0)}),
        (0.40, {"pelvis@": (1.9, -2.0, 3.0), "pelvis": (-4, 18, 3), "body": (-13, 26, 5), "head": (6, -38, -3),
                "right_arm": (-168, 0, 20), "right_forearm": (-74, 0, 0), "left_arm": (-66, 0, -10),
                "left_forearm": (-38, 0, 0)}),
        (0.50, {"pelvis@": (-0.6, -3.6, -3.4), "pelvis": (8, -10, -2), "body": (22, -16, -3), "head": (-8, 20, 2),
                "right_arm": (-84, 0, -4), "right_forearm": (-20, 0, 0), "left_arm": (4, 0, -20),
                "left_forearm": (-58, 0, 0)}),
        (0.60, {"pelvis@": (-1.0, -5.0, -4.4), "pelvis": (10, -16, -2), "body": (33, -24, -4), "head": (-14, 30, 3),
                "right_arm": (-14, 0, -12), "right_forearm": (-8, 0, 0), "left_arm": (26, 0, -26),
                "left_forearm": (-66, 0, 0)}),
        (0.76, {"pelvis@": (-0.9, -4.6, -4.0), "pelvis": (9, -14, -2), "body": (29, -21, -3), "head": (-14, 27, 2),
                "right_arm": (-20, 0, -8), "right_forearm": (-18, 0, 0), "left_arm": (18, 0, -20),
                "left_forearm": (-56, 0, 0)}),
        (1.02, {"pelvis@": (0, -1.7, -0.4), "pelvis": (3, 0, 0), "body": (9, 1, 0), "head": (-6, -2, 0),
                "right_arm": (-10, 0, 7), "right_forearm": (-32, 0, 0), "left_arm": (-6, 0, -11),
                "left_forearm": (-36, 0, 0)}),
    ], order)
    lx, lz = -1.4, -2.4
    melee.stand(legs, {
        "left": [(0.20, (lx, 0, lz), 0, -9), (0.34, (lx, 3.4, lz - 3.4), 4, -6), (0.47, (lx, 0, lz - 8.0), 0, -4),
                 (0.80, (lx, 0, lz - 8.0), 0, -4), (0.94, (lx, 1.8, lz - 3.4), 8, -7), (1.08, (lx, 0, lz), 0, -9)],
        "right": [(0.34, (1.4, 0, 2.4), 0, 12), (0.52, (1.4, 0, 2.4), 34, 6), (0.80, (1.4, 0, 2.4), 28, 8),
                  (1.02, (1.4, 0, 2.4), 0, 12)]}, stance)
    beard(melee, alive=30)

    # Ground slam (16 + 24 ticks): sinks, heaves both fists overhead onto his toes, then drives them to the floor.
    both = {"pelvis": -0.06, "body": -0.04, "right_forearm": 0.02, "left_forearm": 0.03, "left_arm": 0.012}
    slam = Clip(rig, 2.0).poses(base, [
        (0.26, {"pelvis@": (0, -5.4, 1.0), "pelvis": (6, 0, 0), "body": (22, 0, 0), "head": (-18, 0, 0),
                **sym("arm", (30, 0, 16)), **sym("forearm", (-34, 0, 0))}),
        (0.60, {"pelvis@": (0, 0.6, 1.2), "pelvis": (-4, 0, 0), "body": (-15, 0, 0), "head": (2, 0, 0),
                **sym("arm", (-160, 0, 10)), **sym("forearm", (-52, 0, 0))}),
        (0.69, {"pelvis@": (0, 0.9, 1.0), "pelvis": (-5, 0, 0), "body": (-18, 0, 0), "head": (6, 0, 0),
                **sym("arm", (-172, 0, 8)), **sym("forearm", (-58, 0, 0))}),
        (0.80, {"pelvis@": (0, -8.6, 3.0), "pelvis": (20, 0, 0), "body": (46, 0, 0), "head": (-34, 0, 0),
                **sym("arm", (-78, 0, 3)), **sym("forearm", (-3, 0, 0))}),
        (0.92, {"pelvis@": (0, -9.2, 3.0), "pelvis": (20, 0, 0), "body": (48, 0, 0), "head": (-38, 0, 0),
                **sym("arm", (-79, 0, 4)), **sym("forearm", (-4, 0, 0))}),
        (1.24, {"pelvis@": (0, -8.0, 2.8), "pelvis": (18, 0, 0), "body": (42, 0, 0), "head": (-40, 4, 0),
                **sym("arm", (-66, 0, 6)), **sym("forearm", (-14, 0, 0))}),
        (1.64, {"pelvis@": (0, -3.0, 0.8), "pelvis": (6, 2, 0), "body": (14, 2, 0), "head": (-12, -4, 0),
                **sym("arm", (-16, 0, 11)), **sym("forearm", (-34, 0, 0))}),
    ], both)
    slam.stand(legs, {
        s: [(0.36, (x, 0, z), 0, y), (0.64, (x, 0, z), 22, y), (0.72, (x, 0, z), 18, y), (0.80, (x, 0, z), 0, y),
            (1.6, (x, 0, z), 0, y)] for s, ((x, _, z), y) in stance.items()}, stance)
    clear_floor(slam, model)
    beard(slam, alive=30)

    # Summon (14 + 16 ticks): gathers low, then throws the arms wide and roars at the sky.
    summon = Clip(rig, 1.5).poses(base, [
        (0.30, {"pelvis@": (0, -4.2, 0.6), "pelvis": (6, 0, 0), "body": (24, 0, 0), "head": (14, 0, 0),
                **sym("arm", (-36, 0, -8)), **sym("forearm", (-88, 0, 0))}),
        (0.70, {"pelvis@": (0, -1.6, -1.4), "pelvis": (-5, 0, 0), "body": (-15, 0, 0), "head": (-10, 0, 0),
                **sym("arm", (-22, 0, 112)), **sym("forearm", (-54, 0, 0))}),
        (0.80, {"pelvis@": (0, -1.3, -1.6), "pelvis": (-6, 0, 0), "body": (-18, 0, 0), "head": (-14, 0, 0),
                **sym("arm", (-20, 0, 120)), **sym("forearm", (-44, 0, 0))}),
        (1.08, {"pelvis@": (0, -1.6, -1.4), "pelvis": (-5, 0, 0), "body": (-15, 0, 0), "head": (-11, 0, 0),
                **sym("arm", (-22, 0, 112)), **sym("forearm", (-50, 0, 0))}),
        (1.32, {"pelvis@": (0, -1.8, -0.2), "pelvis": (1, 2, 0), "body": (4, 2, 0), "head": (-4, -4, 0),
                **sym("arm", (-10, 0, 26)), **sym("forearm", (-40, 0, 0))}),
    ], both)
    tremor(summon, "body", 0.66, 1.14, 1.5, 11)
    tremor(summon, "head", 0.66, 1.14, 2.4, 13, axis=2)
    summon.stand(legs, stance=stance)
    beard(summon, alive=70)

    death = collapse(model, rig, legs, base, stance, 2.0, 9.6, skip=("tent",))
    beard(death, alive=10, back=False)
    return {"idle": idle.spec(), "walk": walk.spec(), "run": run.spec(), "melee": melee.spec(lead),
            "slam": slam.spec(lead), "summon": summon.spec(lead), "death": death.spec(lead)}


# ------------------------------------------------------------------ Vilgax's drone
def hover(c, bone, x, y, z, seed=0.0):
    """Drifting on the spot: slow, uneven, and tipping the way it slides."""
    dx = lambda u: x * (wave(u, 1, seed) + 0.4 * wave(u, 2, seed + 0.31))
    dz = lambda u: z * (wave(u, 1, seed + 0.27) + 0.35 * wave(u, 3, seed + 0.1))
    c.fn(bone, lambda u: (dx(u), y * (wave(u, 2, seed) + 0.3 * wave(u, 3, seed + 0.4)), dz(u)), "pos")
    c.fn(bone, lambda u: (-3.0 * dz(u + 0.06), 0, -3.0 * dx(u + 0.06)))
    return c


def vilgax_drone():
    rig = Rig.of(creatures.vilgax_drone())
    lead = 0.1

    def antenna(c, wind=0.0):
        c.dangle([["antenna"]], [(0, 2.0, 0)], gravity=0, stiff=0.012, drag=0.03, follow=0.5, limit=32, wind=(0, 0, wind))
        return c if c.loop else c.rejoin(["antenna"])

    def fins(c, f):
        for s, k in (("right", 1), ("left", -1)):
            c.fn(f"{s}_fin", lambda u, k=k: (f(u, k)[0], 0, k * f(u, k)[1]))

    idle = hover(Clip(rig, 4.0, True), "body", 0.45, 0.55, 0.35)
    idle.keys("body", [(0, (0, 0, 0)), (0.7, (0, 2, 0)), (0.95, (2, 24, 0)), (1.9, (1, 22, 0)), (2.15, (-3, -20, 0)),
                       (3.2, (-2, -23, 0)), (3.5, (0, 0, 0)), (4.0, (0, 0, 0))])
    fins(idle, lambda u, k: (5 * wave(u, 2, 0.2 * k), 6 + 3.5 * wave(u, 6) + 3 * wave(u, 2, 0.1 * k)))
    antenna(idle)
    fly = Clip(rig, 1.0, True)
    fly.fn("body", lambda u: (0.25 * wave(u, 1, 0.1), 0.4 * wave(u, 2), 0), "pos")
    fly.fn("body", lambda u: (17 + 1.6 * wave(u, 2, 0.2), 2.0 * wave(u, 1), -4 * wave(u, 1, 0.12)))
    fins(fly, lambda u, k: (-14 + 3 * wave(u, 2, 0.1), 12 + 7 * wave(u, 5) - 3 * k * wave(u, 1, 0.1)))
    antenna(fly, 520)

    def ram(length, back, reach, tip):
        """Coils away with the fins spread, holds one beat, snaps forward, then wobbles back to a hover."""
        c = Clip(rig, length)
        c.poses({}, [
            (0.22, {"body": (-back * 0.75, 0, 5), "body@": (0, 0.5, reach * 0.35), "right_fin": (10, 0, 26),
                    "left_fin": (10, 0, -26)}),
            (0.36, {"body": (-back, 0, 8), "body@": (0, 0.8, reach * 0.5), "right_fin": (16, 0, 38),
                    "left_fin": (16, 0, -38)}),
            (0.43, {"body": (tip, 0, -3), "body@": (0, -0.5, -reach), "right_fin": (-34, 0, -4),
                    "left_fin": (-34, 0, 4)}),
            (0.54, {"body": (-10, 0, 3), "body@": (0, 0.2, -reach * 0.45), "right_fin": (8, 0, 14),
                    "left_fin": (8, 0, -14)}),
            (0.66, {"body": (6, 0, -2), "body@": (0, 0, -reach * 0.1), "right_fin": (-4, 0, 4), "left_fin": (-4, 0, -4)}),
        ])
        tremor(c, "body", 0.14, 0.38, 1.6, 14, axis=2)
        return antenna(c)
    return {"idle": idle.spec(), "fly": fly.spec(), "strike": ram(0.8, 26, 3.2, 24).spec(lead),
            "dash": ram(0.9, 40, 4.6, 34).spec(lead)}


# ------------------------------------------------------------------ Zs'Skayr
def zs_skayr():
    rig = Rig.of(creatures.zs_skayr())
    lead = 0.15
    tail = ["tail", "tail_b", "tail_c", "tail_d"]
    base = base_of({"body": (4, 0, 0), "head": (3, 0, 0)}, sym("arm", (-10, 0, 10), (-16, 0, -8)))

    def shroud(c, wind=0.0, alive=1.0):
        """Everything that trails: the tail slowly, the torn cloth faster, the chains with real weight."""
        n = max(1, round(c.length / 2.2))
        w = 2 * np.pi * n / c.length
        c.dangle([tail], [(0, -3.8, 0)], gravity=70, stiff=0.0009, drag=0.022, follow=0.35, wind=(0, 0, wind * 0.55),
                 gust=lambda t: np.array([[26 * alive * math.sin(w * t), 0, 20 * alive * math.sin(w * t + 1.9)]]))
        c.dangle([["cloak_front"], ["cloak_back"]], [(0, -14, 0), (0, -19, 0)], gravity=150, stiff=0.0008, drag=0.02,
                 follow=0.3, wind=(0, 0, wind),
                 gust=lambda t: np.array([[14 * alive * math.sin(2 * w * t), 0, 24 * alive * math.sin(2 * w * t + 0.7)],
                                          [12 * alive * math.sin(2 * w * t + 2), 0, 30 * alive * math.sin(2 * w * t)]]))
        c.dangle([["shawl"]], [(0, -5, 0)], gravity=200, stiff=0.003, drag=0.035, follow=0.6, limit=35,
                 wind=(0, 0, wind * 0.5))
        c.dangle([["chains"]], [(0, -9, 0)], gravity=420, stiff=0.004, drag=0.012, follow=0.4, wind=(0, 0, wind * 0.3))
        c.dangle([["right_links"], ["left_links"]], [(0, -11, 0)] * 2, gravity=420, stiff=0.0, drag=0.022, follow=0.35,
                 wind=(0, 0, wind * 0.6))
        # hanging cloth cannot pass through the body it hangs on
        c.rot["cloak_front"][:, 0] = np.minimum(c.rot["cloak_front"][:, 0], 3)
        c.rot["cloak_back"][:, 0] = np.maximum(c.rot["cloak_back"][:, 0], -3)
        c.rot["shawl"][:, 0] *= 0.6
        c.rot["chains"][:, 0] = np.minimum(c.rot["chains"][:, 0], 2)
        if not c.loop:
            c.rejoin([*tail, "cloak_front", "cloak_back", "shawl", "chains", "right_links", "left_links"], 0.3)
        return c

    idle = Clip(rig, 6.0, True)
    idle.fn("body", lambda u: (0.7 * wave(u, 1, 0.1), 1.3 * wave(u, 2) + 0.4 * wave(u, 3, 0.2), 0.5 * wave(u, 1, 0.4)), "pos")
    idle.fn("body", lambda u: (4 + 1.6 * wave(u, 2, 0.2), 3 * wave(u, 1), 1.8 * wave(u, 1, 0.15)))
    idle.keys("head", [(0, (3, 0, 0)), (1.0, (4, -3, 3)), (1.7, (6, 15, 9)), (3.0, (5, 17, 10)), (3.6, (2, -8, -4)),
                       (4.9, (3, -11, -6)), (6.0, (3, 0, 0))])
    for s, k, ph in (("right", 1, 0.0), ("left", -1, 0.13)):
        idle.fn(f"{s}_arm", lambda u, s=s, k=k, ph=ph: (
            base[f"{s}_arm"][0] - 4 * wave(u, 2, -0.12 - ph), 0, base[f"{s}_arm"][2] + k * 3 * wave(u, 2, -0.2 - ph)))
    shroud(idle)
    fly = Clip(rig, 2.4, True)
    fly.fn("body", lambda u: (0.8 * wave(u, 1), 1.0 * wave(u, 2, 0.1), 0), "pos")
    fly.fn("body", lambda u: (26 + 2 * wave(u, 2, 0.3), 3 * wave(u, 1, 0.3), -5 * wave(u, 1, 0.05)))
    fly.fn("head", lambda u: (-20 - 1.6 * wave(u, 2, 0.22), -3 * wave(u, 1, 0.22), 4 * wave(u, 1, -0.02)))
    fly.fn("right_arm", lambda u: (18 + 6 * wave(u, 1, 0.6), 0, 14 + 3 * wave(u, 2)))
    fly.fn("left_arm", lambda u: (-44 + 7 * wave(u, 1, 0.1), 0, -10 - 3 * wave(u, 2, 0.2)))
    shroud(fly, 420)
    late = {"body": -0.05, "head": -0.02, "left_arm": 0.02}
    # Shadow bolt (12 + 8 ticks): draws the dark in to his chest, then throws both hands out.
    bolt = Clip(rig, 1.0).poses(base, [
        (0.26, {"body": (14, 0, 0), "body@": (0, -1.4, 0.6), "head": (10, 0, 0), **sym("arm", (-58, 0, -14))}),
        (0.50, {"body": (-17, 0, 0), "body@": (0, 1.8, 2.4), "head": (9, 0, 0), **sym("arm", (-118, 0, 26))}),
        (0.61, {"body": (20, 0, 0), "body@": (0, 0.4, -3.2), "head": (-14, 0, 0), **sym("arm", (-92, 0, 2))}),
        (0.72, {"body": (17, 0, 0), "body@": (0, 0.2, -2.6), "head": (-12, 0, 0), **sym("arm", (-84, 0, 4))}),
    ], late)
    tremor(bolt, "body", 0.3, 0.56, 0.9, 15, axis=2)
    # Summon (14 + 16 ticks): rises with the arms opening until the prisoners tear through.
    summon = Clip(rig, 1.5).poses(base, [
        (0.28, {"body": (20, 0, 0), "body@": (0, -2.4, 0), "head": (16, 0, 0), **sym("arm", (-34, 0, -12))}),
        (0.70, {"body": (-14, 0, 0), "body@": (0, 6.0, 0), "head": (-16, 0, 0), **sym("arm", (-40, 0, 122))}),
        (0.82, {"body": (-16, 0, 0), "body@": (0, 6.6, 0), "head": (-20, 0, 0), **sym("arm", (-38, 0, 130))}),
        (1.08, {"body": (-13, 0, 0), "body@": (0, 5.6, 0), "head": (-16, 0, 0), **sym("arm", (-40, 0, 118))}),
    ], late)
    tremor(summon, "right_arm", 0.62, 1.12, 2.2, 12, axis=2)
    tremor(summon, "left_arm", 0.62, 1.12, 2.2, 13, axis=2)
    return {"idle": idle.spec(), "fly": fly.spec(), "bolt": shroud(bolt).spec(lead),
            "summon": shroud(summon, alive=1.6).spec(lead)}


# ------------------------------------------------------------------ Kraab
CRAB_LEGS = {1: 0.0, 2: 0.5, 3: 0.0, 4: 0.5}  # diagonal pairs step together


def crab_rig():
    bones = {}
    for b in kraab.geo()["minecraft:geometry"][0]["bones"]:
        x, y, z = b["pivot"]
        bones[b["name"]] = ((-x, y, z), b.get("parent"), b.get("rotation", (0, 0, 0)))
    return Rig(bones)


def crab_legs(c, feet):
    """Solve the four jointed legs: feet[i] is the (n, 3) world path of that leg's tip."""
    rig, a, b = c.rig, 7.0, 8.0
    world = c.world()
    for i in CRAB_LEGS:
        up, low = f"upperLeg{i}", f"lowerLeg{i}"
        U, W = np.zeros((c.n + 1, 3)), np.zeros((c.n + 1, 3))
        for k, w in enumerate(world):
            R, t = w["body1"]
            d = R.T @ (feet[i][k] - (R @ rig.pivot[up] + t))
            out, down = math.hypot(d[0], d[2]), -d[1]
            L = min(math.hypot(out, down), 0.999 * (a + b))
            hip = math.atan2(out, down) + math.acos((a * a + L * L - b * b) / (2 * a * L))
            knee = math.pi - math.acos((a * a + b * b - L * L) / (2 * a * b))
            yaw = math.degrees(math.atan2(d[0], -d[2])) - rig.rest[up][1]
            U[k] = (-math.degrees(hip) - rig.rest[up][0], (yaw + 180) % 360 - 180, 0)
            W[k] = (math.degrees(knee) - rig.rest[low][0], 0, 0)
        c.rot[up], c.rot[low] = U, W


def kraab_clips():
    rig = crab_rig()
    lead = 0.15
    at = rig.fk({}, {})
    home = {i: at[f"lowerLeg{i}"][0] @ (rig.pivot[f"lowerLeg{i}"] - (0, 8, 0)) + at[f"lowerLeg{i}"][1] for i in CRAB_LEGS}
    home = {i: np.array([v[0] * 1.12, 0.0, v[2] * 1.12]) for i, v in home.items()}
    still = lambda c: {i: np.repeat(home[i][None], c.n + 1, 0) for i in CRAB_LEGS}

    def fidget(c, n):
        """Mouthparts and pincers that are never quite at rest, each on its own beat."""
        c.fn("mouth", lambda u: (0, 0.22 * max(0.0, wave(u, 5 * n)), 0), "pos")
        for j, f in enumerate(("rightFinger1", "rightFinger2", "rightFinger3")):
            c.fn(f, lambda u, j=j: (6 * wave(u, 2 * n, 0.3 * j) + 3 * wave(u, 5 * n, 0.17 * j), 0, 0))

    L = 4.0
    idle = Clip(rig, L, True)
    idle.fn("body1", lambda u: (0.25 * wave(u, 1), 0.4 * wave(u, 2), 0.2 * wave(u, 1, 0.2)), "pos")
    idle.fn("body1", lambda u: (1.0 * wave(u, 2, 0.1), 0, 1.4 * wave(u, 1, 0.05)))
    idle.fn("body3", lambda u: (1.4 * wave(u, 2, -0.08), 0, -1.0 * wave(u, 1, -0.05)))
    idle.keys("head1", [(0, (0, 0, 0)), (0.5, (0, -2, 0)), (0.75, (0, 20, 0)), (1.8, (0, 18, 0)), (2.05, (0, -16, 0)),
                        (3.1, (0, -18, 0)), (3.4, (0, 0, 0)), (L, (0, 0, 0))])
    idle.fn("leftArm1", lambda u: (3 * wave(u, 2, -0.15), 0, 2.5 * wave(u, 1, -0.1)))
    idle.fn("rightArm1", lambda u: (0, 0, 2.5 * wave(u, 2, -0.2)))
    idle.fn("rightArm2", lambda u: (0, 0, 3 * wave(u, 2, -0.28)))
    idle.keys("claw1", [(0, (0, 0, 0)), (1.1, (0, 0, 0)), (1.25, (0, 16, 0)), (1.36, (0, -8, 0)), (1.5, (0, 14, 0)),
                        (1.62, (0, -8, 0)), (1.9, (0, 0, 0)), (L, (0, 0, 0))])
    idle.rot["claw2"] = -idle.rot["claw1"]
    fidget(idle, 2)
    crab_legs(idle, still(idle))

    # Scuttle at WALK_CLIP_SPEED: diagonal pairs, each foot planted while the body passes over it.
    W, speed, duty = 0.34, 0.16 * 320, 0.56
    walk = Clip(rig, W, True)
    walk.fn("body1", lambda u: (0.5 * wave(u, 1, 0.1), -0.6 + 0.35 * wave(u, 2, 0.1), 0), "pos")
    walk.fn("body1", lambda u: (2 + 1.2 * wave(u, 2, 0.2), 2.5 * wave(u, 1, 0.25), 2.6 * wave(u, 1, 0.1)))
    walk.fn("body3", lambda u: (2 + 1.4 * wave(u, 2, 0.05), -1.5 * wave(u, 1, 0.2), -2.0 * wave(u, 1, 0.02)))
    walk.fn("head1", lambda u: (-2 - 1.5 * wave(u, 2, 0.0), -1.0 * wave(u, 1, 0.2), 0))
    walk.fn("leftArm1", lambda u: (-6 + 4 * wave(u, 2, -0.1), 0, 3 * wave(u, 1, -0.05)))
    walk.fn("rightArm1", lambda u: (-4 - 4 * wave(u, 2, -0.05), 0, 3 * wave(u, 1, -0.05)))
    walk.fn("rightArm2", lambda u: (0, 0, 4 * wave(u, 2, -0.18)))
    fidget(walk, 1)
    feet = {}
    for i, ph in CRAB_LEGS.items():
        path = []
        for u in walk.u:
            p = (u - ph) % 1.0
            travel = speed * W * duty
            if p < duty:
                z, y = -travel / 2 + speed * W * p, 0.0
            else:
                q = (p - duty) / (1 - duty)
                m = speed * W * (1 - duty)  # leaves and lands at the speed of the ground
                z = ((1 + 2 * q) * (1 - q) ** 2 * travel / 2 + q * (1 - q) ** 2 * m
                     - q * q * (3 - 2 * q) * travel / 2 + q * q * (q - 1) * m)
                y = 2.4 * math.sin(math.pi * q) ** 1.3
            path.append(home[i] + (0, y, z))
        feet[i] = np.array(path)
    crab_legs(walk, feet)

    order = {"body1": -0.05, "body3": -0.03, "leftArm2": 0.01, "claw1": 0.03, "claw2": 0.03, "rightArm1": 0.03}
    # Claw (8 + 12 ticks): squats and draws the big claw back, lunges over its legs and snaps it shut.
    claw = Clip(rig, 1.0).poses({}, [
        (0.18, {"body1@": (0, -1.8, 1.6), "body1": (-3, -8, 0), "body3": (-6, -12, 0), "head1": (4, 14, 0),
                "leftArm1": (-24, 0, -4), "leftArm2": (-10, 0, 0), "claw1": (0, 16, 0), "claw2": (0, -16, 0),
                "rightArm1": (-10, 0, 8)}),
        (0.31, {"body1@": (0, -2.2, 2.6), "body1": (-5, -10, 0), "body3": (-9, -17, 0), "head1": (5, 20, 0),
                "leftArm1": (-38, 0, -8), "leftArm2": (-16, 0, 0), "claw1": (0, 34, 0), "claw2": (0, -34, 0),
                "rightArm1": (-16, 0, 14)}),
        (0.41, {"body1@": (0, -0.4, -4.4), "body1": (6, 10, 0), "body3": (12, 20, 0), "head1": (-10, -20, 0),
                "leftArm1": (20, 0, 24), "leftArm2": (12, 0, 0), "claw1": (0, 26, 0), "claw2": (0, -26, 0),
                "rightArm1": (14, 0, -8)}),
        (0.48, {"body1@": (0, -0.6, -4.6), "body1": (6, 11, 0), "body3": (13, 22, 0), "head1": (-10, -22, 0),
                "leftArm1": (24, 0, 26), "leftArm2": (13, 0, 0), "claw1": (0, -20, 0), "claw2": (0, 20, 0)}),
        (0.64, {"body1@": (0, -0.8, -3.0), "body1": (4, 6, 0), "body3": (8, 12, 0), "head1": (-6, -12, 0),
                "leftArm1": (14, 0, 14), "leftArm2": (6, 0, 0), "claw1": (0, -14, 0), "claw2": (0, 14, 0),
                "rightArm1": (4, 0, -2)}),
    ], order)
    fidget(claw, 1)
    crab_legs(claw, still(claw))
    # Bolt (14 + 10 ticks): braces low, the claw levels at the target and shudders open, then kicks back.
    shoot = Clip(rig, 1.2).poses({}, [
        (0.30, {"body1@": (0, -2.4, 0.8), "body1": (-4, 6, 0), "body3": (-4, 8, 0), "head1": (6, -12, 0),
                "leftArm1": (-22, 0, 20), "leftArm2": (4, 0, 0), "claw1": (0, 18, 0), "claw2": (0, -18, 0),
                "rightArm1": (-8, 0, 10)}),
        (0.64, {"body1@": (0, -2.8, 0.2), "body1": (-3, 8, 0), "body3": (-3, 10, 0), "head1": (4, -16, 0),
                "leftArm1": (-14, 0, 30), "leftArm2": (2, 0, 0), "claw1": (0, 44, 0), "claw2": (0, -44, 0),
                "rightArm1": (-12, 0, 16)}),
        (0.75, {"body1@": (0, -1.2, 3.6), "body1": (-9, 2, 0), "body3": (-12, -4, 0), "head1": (12, 2, 0),
                "leftArm1": (-40, 0, 18), "leftArm2": (-14, 0, 0), "claw1": (0, -14, 0), "claw2": (0, 14, 0),
                "rightArm1": (10, 0, -6)}),
        (0.92, {"body1@": (0, -1.6, 1.6), "body1": (-3, 1, 0), "body3": (-4, 0, 0), "head1": (4, 0, 0),
                "leftArm1": (-14, 0, 8), "leftArm2": (-4, 0, 0), "claw1": (0, 6, 0), "claw2": (0, -6, 0)}),
    ], {"claw1": -0.03, "claw2": -0.03})
    tremor(shoot, "leftArm1", 0.3, 0.7, 2.2, 15)
    fidget(shoot, 1)
    crab_legs(shoot, still(shoot))
    return {"idle": idle.spec(), "walk": walk.spec(), "claw": claw.spec(lead), "shoot": shoot.spec(lead)}


# ------------------------------------------------------------------ Null Void prisoner
def null_void_prisoner():
    model = creatures.null_void_prisoner()
    rig = Rig.of(model)
    legs = [Leg(rig, s, 2.2, -3.4) for s in ("right", "left")]
    lead = 0.1
    stance = {"right": ((0.8, 0, 1.6), 14.0), "left": ((-0.9, 0, -1.6), -10.0)}
    base = base_of({"pelvis@": (0, -1.6, 0.4), "pelvis": (6, 4, 0), "body": (12, 2, 0), "head": (-12, -5, 4)},
                   sym("arm", (-16, 0, 6), (-24, 0, -7)), sym("forearm", (-22, 0, 0), (-34, 0, 0)))
    L = 4.8
    idle = Clip(rig, L, True)  # hunched, panting, with quick bird-like looks
    idle.fn("pelvis", lambda u: (0.6 * wave(u, 1), -1.6 + 0.2 * wave(u, 3), 0.4), "pos")
    idle.fn("pelvis", lambda u: (6, 4 + 2 * wave(u, 1), 1.5 * wave(u, 1)))
    idle.fn("body", lambda u: (12 - 2.6 * wave(u, 3), 2 - 2 * wave(u, 1, -0.05), -1.5 * wave(u, 1)))
    idle.keys("head", [(0, (-12, -5, 4)), (0.8, (-11, -6, 5)), (0.95, (-14, 24, -8)), (1.9, (-12, 22, -7)),
                       (2.05, (-6, 8, 14)), (2.9, (-7, 6, 15)), (3.05, (-14, -26, 4)), (4.2, (-13, -24, 5)),
                       (4.4, (-12, -5, 4)), (L, (-12, -5, 4))])
    for s, k, ph in (("right", 1, 0.0), ("left", -1, 0.1)):
        idle.fn(f"{s}_arm", lambda u, s=s, k=k, ph=ph: (base[f"{s}_arm"][0] + 2.5 * wave(u, 3, -0.1 - ph), 0,
                                                       base[f"{s}_arm"][2] + k * 1.6 * wave(u, 3, -0.05)))
        idle.fn(f"{s}_forearm", lambda u, s=s, ph=ph: (base[f"{s}_forearm"][0] - 4 * wave(u, 3, -0.18 - ph), 0, 0))
    idle.stand(legs, stance=stance)
    walk = gait(rig, legs, 0.5, 0.138, duty=0.56, lift=1.8, strike=6, push=36, width=1.9, bias=0.8, toe_out=9, lean=24,
                crouch=1.2, bob=0.35, sway=0.8, turn=8, chest=9, tilt=4, jolt=0.5, arms=26, elbow=(22, 20), spread=5,
                arm_scale=(1.15, 0.7))
    walk.fn("head", lambda u: (-3, 0, 5 + 2 * wave(u, 1, 0.1)))
    # Melee (8 + 12 ticks): rears up off a bent leg and rakes down across its body with the whole arm.
    attack = Clip(rig, 1.0).poses(base, [
        (0.16, {"pelvis@": (0.8, -2.6, 1.6), "pelvis": (0, 12, 0), "body": (2, 14, 3), "head": (-6, -22, 0),
                "right_arm": (-80, 0, 30), "right_forearm": (-86, 0, 0), "left_arm": (-50, 0, -8), "left_forearm": (-50, 0, 0)}),
        (0.31, {"pelvis@": (1.0, -1.4, 2.0), "pelvis": (-6, 18, 0), "body": (-12, 24, 5), "head": (6, -36, 0),
                "right_arm": (-160, 0, 26), "right_forearm": (-62, 0, 0), "left_arm": (-66, 0, -4), "left_forearm": (-40, 0, 0)}),
        (0.40, {"pelvis@": (-0.4, -2.8, -2.4), "pelvis": (10, -10, 0), "body": (30, -18, -4), "head": (-18, 20, 0),
                "right_arm": (-78, 0, -14), "right_forearm": (-14, 0, 0), "left_arm": (4, 0, -18), "left_forearm": (-56, 0, 0)}),
        (0.50, {"pelvis@": (-0.6, -3.4, -2.8), "pelvis": (12, -16, 0), "body": (38, -28, -6), "head": (-22, 32, 0),
                "right_arm": (-18, 0, -30), "right_forearm": (-10, 0, 0), "left_arm": (24, 0, -22), "left_forearm": (-62, 0, 0)}),
        (0.64, {"pelvis@": (-0.4, -3.0, -2.2), "pelvis": (10, -12, 0), "body": (32, -20, -4), "head": (-20, 24, 0),
                "right_arm": (-24, 0, -18), "right_forearm": (-24, 0, 0), "left_arm": (10, 0, -16), "left_forearm": (-52, 0, 0)}),
    ], {"pelvis": -0.05, "body": -0.03, "head": -0.02, "right_forearm": 0.015, "left_arm": 0.02, "left_forearm": 0.04})
    lx, lz = -0.9, -1.6
    attack.stand(legs, {
        "left": [(0.14, (lx, 0, lz), 0, -10), (0.26, (lx, 1.8, lz - 2.0), 4, -8), (0.37, (lx, 0, lz - 4.6), 0, -6),
                 (0.66, (lx, 0, lz - 4.6), 0, -6), (0.78, (lx, 1.0, lz - 2.0), 8, -8), (0.90, (lx, 0, lz), 0, -10)],
        "right": [(0.28, (0.8, 0, 1.6), 0, 14), (0.42, (0.8, 0, 1.6), 34, 8), (0.66, (0.8, 0, 1.6), 26, 10),
                  (0.86, (0.8, 0, 1.6), 0, 14)]}, stance)
    death = collapse(model, rig, legs, base, stance, 1.5, 5.6)
    clear_floor(attack, model)
    return {"idle": idle.spec(), "walk": walk.spec(), "attack": attack.spec(lead), "death": death.spec(lead)}


# ------------------------------------------------------------------ Null Guardian
def null_guardian():
    rig = Rig.of(creatures.null_guardian())
    lead = 0.15
    chains = [[f"tentacle_{i}", f"tentacle_{i}_b", f"tentacle_{i}_c"] for i in range(12)]
    roots = np.array([rig.pivot[c[0]] for c in chains])
    tips = [(0, -0.31 * (20.0 - bot), 0) for bot in (4, 4, 2, 2, 5, 5, 5, 5, 0, 0, 0, 0)]
    away = roots * (1, 0, 1) / np.linalg.norm(roots * (1, 0, 1), axis=1, keepdims=True)
    offs = np.arange(12) * 2.4

    def trail(c, wind=0.0, alive=40.0, pull=None, beats=None):
        """Twelve three-link tentacles drifting in the bell's wake; pull(t) -> (12, 3) adds a force of its own."""
        w = 2 * np.pi * (beats or max(1, round(c.length / 2.4))) / c.length

        def gust(t):
            g = alive * np.stack([np.sin(w * t + offs), 0 * offs, np.cos(w * t + offs * 0.7)], 1)
            return g + pull(t) if pull else g
        c.dangle(chains, tips, gravity=130, stiff=0.0007, drag=0.026, follow=0.3, wind=(0, 0, wind), gust=gust, limit=38)
        return c if c.loop else c.rejoin([b for ch in chains for b in ch], 0.3)

    def beat(u):
        """A jellyfish stroke: a quick squeeze over the first third, then a slow swell. 0 = swollen, 1 = squeezed."""
        u %= 1.0
        return float(smooth(u / 0.3) if u < 0.3 else 1 - smooth((u - 0.3) / 0.7))

    def bell(c, n, amount, rise):
        c.fn("body", lambda u: (1 - amount * beat(u * n), 1 + 1.3 * amount * beat(u * n), 1 - amount * beat(u * n)), "scl")
        # each squeeze shoves it up, and it sinks back through the swell
        c.fn("body", lambda u: (0, rise * (beat(u * n - 0.14) - 0.5), 0), "pos")
        return c

    idle = bell(Clip(rig, 4.8, True), 2, 0.06, 2.6)
    idle.fn("body", lambda u: (0.8 * wave(u, 1), 0, 0.6 * wave(u, 1, 0.3)), "pos")
    idle.fn("body", lambda u: (2 * wave(u, 1, 0.2), 4 * wave(u, 1), 2.2 * wave(u, 1, 0.05)))
    trail(idle, beats=2)
    fly = bell(Clip(rig, 1.4, True), 1, 0.11, 3.4)
    fly.fn("body", lambda u: (15 + 5 * beat(u), 0, 2 * wave(u, 1, 0.3)))
    trail(fly, 150, 30, beats=1)
    # Bump (8 + 12 ticks): swells and tips back, then the bell drives forward and the tentacles crack past it.
    bump = Clip(rig, 1.0).poses({}, [
        (0.20, {"body": (-13, 0, 0), "body@": (0, 1.6, 2.2)}), (0.31, {"body": (-19, 0, 0), "body@": (0, 2.0, 3.4)}),
        (0.42, {"body": (27, 0, 0), "body@": (0, -1.0, -6.4)}), (0.54, {"body": (19, 0, 0), "body@": (0, -0.6, -4.6)}),
        (0.72, {"body": (-5, 0, 0), "body@": (0, 0.4, -0.8)})])
    bump.keys("body", [(0, (1, 1, 1)), (0.31, (1.09, 0.88, 1.09)), (0.42, (0.9, 1.14, 0.9)), (0.56, (1.05, 0.95, 1.05)),
                       (0.74, (0.98, 1.02, 0.98)), (1.0, (1, 1, 1))], "scl")
    trail(bump)
    # Tractor beam (12 tick wind-up, a 2 s pull, release): the ring of tentacles curls in, then flares at the prey.
    B, hit, end = 3.2, 0.6, 2.6
    beam = Clip(rig, B)
    beam.keys("body", [(0, (0, 0, 0)), (0.42, (-17, 0, 0)), (hit, (22, 0, 0)), (0.76, (17, 0, 0)), (1.5, (20, 0, 0)),
                       (end, (18, 0, 0)), (B, (0, 0, 0))])
    beam.keys("body", [(0, (0, 0, 0)), (0.42, (0, 2.4, 1.6)), (hit, (0, 0.6, -2.0)), (1.6, (0, 1.4, -1.4)),
                       (end, (0, 0.8, -1.4)), (B, (0, 0, 0))], "pos")
    beam.keys("body", [(0, (1, 1, 1)), (0.42, (1.11, 0.87, 1.11)), (hit, (0.91, 1.13, 0.91)), (0.8, (0.97, 1.04, 0.97)),
                       (end, (0.96, 1.05, 0.96)), (B, (1, 1, 1))], "scl")
    beam.fn("body", lambda u: (0, 0, 1.4 * wave(u * B / 0.42) * float(smooth((u * B - hit) / 0.2) - smooth((u * B - end) / 0.2))))

    def reach(t):
        curl = float(smooth(t / 0.3) - smooth((t - 0.42) / 0.1))
        out = float(smooth((t - 0.44) / 0.14) - smooth((t - end) / 0.35))
        flutter = 1 + 0.25 * np.sin(2 * np.pi * t / 0.5 - offs)[:, None]
        return -away * 230 * curl + (np.array([0, 40.0, -260.0]) + away * 30) * out * flutter
    trail(beam, pull=reach)
    return {"idle": idle.spec(), "fly": fly.spec(), "bump": bump.spec(lead), "beam": beam.spec(lead)}


# ------------------------------------------------------------------ Lepidopterran
def lepidopterran():
    rig = Rig.of(creatures.lepidopterran())
    lead = 0.1
    base = base_of({"body": (6, 0, 0), "head": (-3, 0, 0)}, sym("arm", (-26, 0, 6), (-32, 0, -6)),
                   sym("leg", (26, 0, 5), (32, 0, -5)))

    def wings(c, beats, amp):
        """Wing strokes about the upright hinge: a fast forward beat, a slower return, tips never frozen."""
        def f(u):
            p = 2 * math.pi * beats * u
            return amp(u) * math.sin(p + 0.35 * math.sin(p)) - 8
        for s, k in (("right", 1), ("left", -1)):
            c.fn(f"{s}_wing", lambda u, k=k: (0, k * f(u), k * 5 * math.cos(2 * math.pi * beats * u)))
        c.fn("body", lambda u: (0, 0.28 * math.sin(2 * math.pi * beats * u + 0.9), 0), "pos")

    def limp(c, wind=0.0):
        """Abdomen and eyestalks follow the thorax."""
        n = 2 * np.pi * max(1, round(c.length * 0.8)) / c.length
        c.dangle([["tail", "tail_b", "tail_c"]], [(0, 0, 6.5)], gravity=110, stiff=0.0035, drag=0.035, follow=0.5, limit=15,
                 wind=(0, 0, wind), gust=lambda t: np.array([[40 * math.sin(n * t), 46 * math.sin(n * t + 1.2), 0]]))
        c.dangle([["stalks"]], [(0, 3.5, 0)], gravity=0, stiff=0.01, drag=0.03, follow=0.4, limit=20,
                 wind=(0, 0, wind * 0.8))
        return c if c.loop else c.rejoin(["tail", "tail_b", "tail_c", "stalks"], 0.3)

    L = 2.4
    idle = hover(Clip(rig, L, True), "body", 0.5, 0.45, 0.4)
    idle.fn("body", lambda u: (6, 0, 0))
    idle.keys("head", [(0, (-3, 0, 0)), (0.4, (-2, 2, 6)), (0.52, (-5, 20, -6)), (1.2, (-4, 18, -5)), (1.32, (0, -14, 8)),
                       (2.0, (-1, -16, 8)), (2.16, (-3, 0, 0)), (L, (-3, 0, 0))])
    for s, k in (("right", 1), ("left", -1)):
        idle.fn(f"{s}_arm", lambda u, s=s, k=k: (base[f"{s}_arm"][0] + 5 * wave(u, 2, 0.2 * k), 0, base[f"{s}_arm"][2]))
        idle.fn(f"{s}_leg", lambda u, s=s, k=k: (base[f"{s}_leg"][0] + 5 * wave(u, 1, -0.15 * k), 0, base[f"{s}_leg"][2]))
    wings(idle, 12, lambda u: 26 + 5 * wave(u, 1))
    limp(idle)
    F = 0.8
    fly = Clip(rig, F, True)
    fly.fn("body", lambda u: (0.3 * wave(u, 1), 0.3 * wave(u, 2), 0), "pos")
    fly.fn("body", lambda u: (24 + 1.5 * wave(u, 2, 0.2), 2 * wave(u, 1), -4 * wave(u, 1, 0.1)))
    fly.fn("head", lambda u: (-18 - 1.2 * wave(u, 2, 0.1), -2 * wave(u, 1), 3 * wave(u, 1, 0.05)))
    for s, k in (("right", 1), ("left", -1)):
        fly.fn(f"{s}_arm", lambda u, k=k: (18 + 4 * wave(u, 2, 0.1 * k), 0, k * 8))
        fly.fn(f"{s}_leg", lambda u, k=k: (52 + 5 * wave(u, 1, 0.2 * k), 0, k * 4))
    wings(fly, 5, lambda u: 42)
    limp(fly, 330)
    order = {"body": -0.03, "right_arm": 0.02, "left_arm": 0.03}
    # Bite (6 + 14 ticks): rocks back with the forelegs open, then the head darts and the forelegs clamp.
    bite = Clip(rig, 1.0).poses(base, [
        (0.20, {"body": (-22, 0, 0), "body@": (0, 1.0, 2.0), "head": (-2, 0, 0), **sym("arm", (-84, 0, 34)),
                **sym("leg", (-6, 0, 12))}),
        (0.31, {"body": (38, 0, 0), "body@": (0, -0.6, -3.6), "head": (14, 0, 0), **sym("arm", (-66, 0, -8)),
                **sym("leg", (48, 0, 6))}),
        (0.42, {"body": (26, 0, 0), "body@": (0, -0.4, -2.4), "head": (-10, 0, 0), **sym("arm", (-58, 0, -6)),
                **sym("leg", (40, 0, 5))}),
        (0.54, {"body": (30, 0, 0), "body@": (0, -0.4, -2.2), "head": (6, 0, 0), **sym("arm", (-52, 0, -4))}),
    ], order)
    wings(bite, 5, lambda u: 48 - 18 * u)
    # Spit (10 + 12 ticks): the abdomen pumps under it while the head draws back, then everything lurches forward.
    spit = Clip(rig, 1.1).poses(base, [
        (0.24, {"body": (-16, 0, 0), "body@": (0, 0.8, 1.2), "head": (10, 0, 0), **sym("arm", (-44, 0, 16)),
                **sym("leg", (4, 0, 8))}),
        (0.40, {"body": (-32, 0, 0), "body@": (0, 1.6, 2.6), "head": (8, 0, 0), **sym("arm", (-70, 0, 26)),
                **sym("leg", (-10, 0, 12))}),
        (0.51, {"body": (14, 0, 0), "body@": (0, 0, -2.6), "head": (12, 0, 0), **sym("arm", (-10, 0, 10)),
                **sym("leg", (44, 0, 6))}),
        (0.66, {"body": (-4, 0, 0), "body@": (0, 0.4, 0.8), "head": (-6, 0, 0), **sym("arm", (-34, 0, 8)),
                **sym("leg", (22, 0, 5))}),
    ], order)
    spit.keys("tail", [(0, (0, 0, 0)), (0.2, (26, 0, 0)), (0.3, (14, 0, 0)), (0.42, (40, 0, 0)), (0.52, (-16, 0, 0)),
                       (0.75, (6, 0, 0)), (1.1, (0, 0, 0))])
    wings(spit, 5, lambda u: 48 - 18 * u)
    return {"idle": idle.spec(), "fly": fly.spec(), "bite": limp(bite).spec(lead), "spit": limp(spit).spec(lead)}


# ------------------------------------------------------------------ Prison Warden
def prison_warden():
    model = creatures.prison_warden()
    rig = Rig.of(model)
    legs = [Leg(rig, s, 5.2, -6.0) for s in ("right", "left")]
    lead = 0.15
    stance = {"right": ((1.2, 0, 1.8), 11.0), "left": ((-1.2, 0, -1.6), -9.0)}
    base = base_of({"pelvis@": (0, -0.8, 0), "pelvis": (0, 2, 0), "body": (3, 2, 0), "head": (-2, -4, 0), "baton": (22, 0, 0)},
                   sym("arm", (2, 0, 6), (-4, 0, -7)), sym("forearm", (-34, 0, 0), (-20, 0, 0)))
    L = 6.0
    idle = Clip(rig, L, True)  # planted like a guard: slow breath, a long sweep of the visor, the baton tapping
    idle.fn("pelvis", lambda u: (1.0 * wave(u, 1), -0.8 + 0.14 * wave(u, 2), 0), "pos")
    idle.fn("pelvis", lambda u: (0, 2 + 1.0 * wave(u, 1), 1.2 * wave(u, 1)))
    idle.fn("body", lambda u: (3 - 1.3 * wave(u, 2), 2 - 1.0 * wave(u, 1, -0.05), -1.3 * wave(u, 1, -0.03)))
    idle.keys("head", [(0, (-2, -4, 0)), (0.6, (-2, -5, 0)), (1.5, (-1, 22, 0)), (2.5, (-1, 24, 0)), (4.0, (-1, -24, 0)),
                       (5.0, (-1, -25, 0)), (5.7, (-2, -4, 0)), (L, (-2, -4, 0))])
    for s, k in (("right", 1), ("left", -1)):
        idle.fn(f"{s}_arm", lambda u, s=s, k=k: (base[f"{s}_arm"][0] + 0.9 * wave(u, 2, -0.12), 0,
                                                base[f"{s}_arm"][2] + k * 1.1 * wave(u, 2, -0.06)))
        idle.fn(f"{s}_forearm", lambda u, s=s: (base[f"{s}_forearm"][0] - 1.6 * wave(u, 2, -0.18), 0, 0))
    idle.keys("baton", [(0, (22, 0, 0)), (2.6, (22, 0, 0)), (2.75, (6, 0, 0)), (2.88, (26, 0, 0)), (3.1, (7, 0, 0)),
                        (3.23, (26, 0, 0)), (3.5, (22, 0, 0)), (L, (22, 0, 0))])
    idle.stand(legs, stance=stance)
    walk = gait(rig, legs, 0.92, 0.127, duty=0.6, lift=2.0, strike=16, push=30, width=4.0, bias=0.6, toe_out=8, lean=5,
                crouch=0.4, bob=0.4, sway=1.3, turn=5, chest=6, tilt=3.0, jolt=0.8, arms=18, elbow=(24, 14), spread=7,
                arm_scale=(0.55, 1.0))
    walk.fn("baton", lambda u: (18 + 5 * wave(u, 1, 0.2) + 3 * wave(u, 2, 0.1), 0, 0))
    order = {"pelvis": -0.055, "body": -0.03, "head": -0.02, "baton": 0.02, "left_arm": 0.02, "left_forearm": 0.04}
    # Baton (12 + 8 ticks): hauls it up behind the shoulder, steps in, and lets the baton's head arrive last.
    attack = Clip(rig, 1.0).poses(base, [
        (0.22, {"pelvis@": (1.2, -2.0, 1.4), "pelvis": (0, 10, 0), "body": (6, 12, 2), "head": (-4, -18, 0),
                "right_arm": (-70, 0, 22), "right_forearm": (-90, 0, 0), "baton": (-10, 0, 0),
                "left_arm": (-30, 0, -14), "left_forearm": (-44, 0, 0)}),
        (0.48, {"pelvis@": (1.5, -1.0, 2.2), "pelvis": (-4, 15, 0), "body": (-10, 20, 4), "head": (6, -30, 0),
                "right_arm": (-164, 0, 16), "right_forearm": (-58, 0, 0), "baton": (-28, 0, 0),
                "left_arm": (-58, 0, -10), "left_forearm": (-34, 0, 0)}),
        (0.60, {"pelvis@": (-0.4, -2.8, -2.6), "pelvis": (8, -9, 0), "body": (22, -14, -3), "head": (-12, 16, 0),
                "right_arm": (-76, 0, -4), "right_forearm": (-14, 0, 0), "baton": (12, 0, 0),
                "left_arm": (8, 0, -18), "left_forearm": (-46, 0, 0)}),
        (0.68, {"pelvis@": (-0.6, -3.6, -3.0), "pelvis": (10, -13, 0), "body": (30, -20, -4), "head": (-18, 24, 0),
                "right_arm": (-34, 0, -10), "right_forearm": (-10, 0, 0), "baton": (30, 0, 0),
                "left_arm": (20, 0, -20), "left_forearm": (-50, 0, 0)}),
        (0.78, {"pelvis@": (-0.5, -3.2, -2.4), "pelvis": (8, -10, 0), "body": (25, -16, -3), "head": (-15, 20, 0),
                "right_arm": (-36, 0, -6), "right_forearm": (-18, 0, 0), "baton": (14, 0, 0),
                "left_arm": (12, 0, -16), "left_forearm": (-42, 0, 0)}),
    ], order)
    lx, lz = -1.2, -1.6
    attack.stand(legs, {
        "left": [(0.26, (lx, 0, lz), 0, -9), (0.42, (lx, 2.4, lz - 2.4), 4, -7), (0.56, (lx, 0, lz - 5.6), 0, -5),
                 (0.76, (lx, 0, lz - 5.6), 0, -5), (0.86, (lx, 1.2, lz - 2.4), 6, -7), (0.96, (lx, 0, lz), 0, -9)],
        "right": [(0.46, (1.2, 0, 1.8), 0, 11), (0.62, (1.2, 0, 1.8), 26, 7), (0.78, (1.2, 0, 1.8), 18, 9),
                  (0.92, (1.2, 0, 1.8), 0, 11)]}, stance)
    # Summon (23 + 7 ticks): baton high, the free hand calling the guards in, then the baton drives into the floor.
    summon = Clip(rig, 1.5).poses(base, [
        (0.24, {"pelvis@": (0.4, -2.2, 0.6), "body": (12, 4, 0), "head": (4, -4, 0), "right_arm": (-40, 0, 14),
                "right_forearm": (-80, 0, 0), "baton": (10, 0, 0), "left_arm": (-20, 0, -12), "left_forearm": (-60, 0, 0)}),
        (0.58, {"pelvis@": (0.2, 0, 0.8), "pelvis": (-3, 6, 0), "body": (-10, 8, 0), "head": (-8, -10, 0),
                "right_arm": (-168, 0, 6), "right_forearm": (-14, 0, 0), "baton": (-30, 0, 0),
                "left_arm": (-70, 0, -34), "left_forearm": (-20, 0, 0)}),
        (0.78, {"left_arm": (-78, 0, -30), "left_forearm": (-84, 0, 0)}),
        (1.00, {"pelvis@": (0.2, 0.2, 1.0), "pelvis": (-4, 6, 0), "body": (-13, 8, 0), "head": (-10, -10, 0),
                "right_arm": (-174, 0, 6), "right_forearm": (-22, 0, 0), "baton": (-40, 0, 0),
                "left_arm": (-72, 0, -36), "left_forearm": (-24, 0, 0)}),
        (1.15, {"pelvis@": (-0.2, -5.0, 0.8), "pelvis": (14, -4, 0), "body": (34, -8, 0), "head": (-24, 8, 0),
                "right_arm": (-66, 0, -2), "right_forearm": (-6, 0, 0), "baton": (54, 0, 0),
                "left_arm": (10, 0, -26), "left_forearm": (-40, 0, 0)}),
        (1.25, {"pelvis@": (-0.2, -5.2, 0.8), "pelvis": (14, -4, 0), "body": (35, -8, 0), "head": (-26, 8, 0),
                "right_arm": (-64, 0, -2), "right_forearm": (-8, 0, 0), "baton": (50, 0, 0),
                "left_arm": (8, 0, -22), "left_forearm": (-38, 0, 0)}),
    ], order)
    summon.stand(legs, stance=stance)
    death = collapse(model, rig, legs, base, stance, 1.5, 7.6, skip=("baton",), lying={"baton": ((2, 0, 0), (86, 0, 0))})
    return {"idle": idle.spec(), "walk": walk.spec(), "attack": attack.spec(lead), "summon": summon.spec(lead),
            "death": death.spec(lead)}


# ------------------------------------------------------------------ Omnitrix cow
def omnitrix_cow():
    rig = Rig.of(creatures.omnitrix_cow())
    legs = [Leg(rig, s, 2.1, -2.1, foot="hoof", pair=p, bend=b) for s in ("right", "left")
            for p, b in (("_front", 1), ("_hind", -1))]

    def tail(c, flick):
        c.fn("tail", flick)
        return c

    L = 6.0
    idle = Clip(rig, L, True)
    idle.fn("body", lambda u: (0.35 * wave(u, 1), -0.25 + 0.12 * wave(u, 2), 0), "pos")
    idle.fn("body", lambda u: (0, 0, 0.7 * wave(u, 1)))
    idle.keys("head", [(0, (4, 0, 0)), (1.2, (6, 2, 0)), (2.0, (0, 22, -3)), (3.2, (1, 24, -3)), (4.0, (7, -4, 2)),
                       (5.2, (5, -6, 1)), (L, (4, 0, 0))])
    tail(idle, lambda u: (4, 0, 5 * wave(u, 1) + 20 * wave(u * L / 0.7) * float(smooth((u - 0.45) / 0.05) * (1 - smooth((u - 0.7) / 0.05)))))
    idle.stand(legs, root="body")
    # A four-beat walk at 0.088 blocks per tick: hind, front, other hind, other front.
    W = 0.44
    walk = Clip(rig, W, True)
    walk.fn("body", lambda u: (0.4 * wave(u, 1, 0.1), 0.16 * wave(u, 2, 0.1), 0), "pos")
    walk.fn("body", lambda u: (0.8 * wave(u, 2, 0.3), 1.6 * wave(u, 1), 1.6 * wave(u, 1, 0.1)))
    walk.fn("head", lambda u: (5 + 4 * wave(u, 2, 0.05), -1.6 * wave(u, 1), -1.2 * wave(u, 1, 0.1)))
    tail(walk, lambda u: (8, 0, 9 * wave(u, 1, 0.3)))
    feet = {}
    for leg in legs:
        ph = {"right_hind": 0.0, "right_front": 0.25, "left_hind": 0.5, "left_front": 0.75}[leg.key]
        f = foot_track(leg, W, 0.088 * 320, 0.6, 1.5, 0, 22, 3.8, 0.0, 0)
        feet[leg.key] = tuple(np.array(k) for k in zip(*[f(u - ph) for u in walk.u]))
    walk.plant(legs, feet, "body")
    # A gallop at 0.345 blocks per tick, for when it panics: hind pair, front pair, then all four in the air.
    S = 0.4  # 12 frames; every touchdown falls on one, so the hooves hold still
    gallop = Clip(rig, S, True)
    gallop.fn("body", lambda u: (0, -0.6 + 0.9 * wave(u, 1, 0.52), 0.4 * wave(u, 1, 0.1)), "pos")
    gallop.fn("body", lambda u: (3.5 * wave(u, 1, 0.12), 0, 0.8 * wave(u, 1)))
    gallop.fn("head", lambda u: (8 - 7 * wave(u, 1, 0.06), 0, 0))
    tail(gallop, lambda u: (48 + 8 * wave(u, 1, 0.3), 0, 6 * wave(u, 1)))
    feet = {}
    for leg in legs:
        ph = {"right_hind": 0.0, "left_hind": 1 / 12, "right_front": 5 / 12, "left_front": 0.5}[leg.key]
        f = foot_track(leg, S, 0.345 * 320, 0.25, 5.2 if "hind" in leg.key else 4.0, 0, 26, 3.8, 0.0, 0)
        feet[leg.key] = tuple(np.array(k) for k in zip(*[f(u - ph) for u in gallop.u]))
    gallop.plant(legs, feet, "body")
    # Graze: lowers its head to the grass, tears and chews, looks up once it is done.
    graze = Clip(rig, 3.0)
    graze.keys("head", [(0, (4, 0, 0)), (0.6, (42, 0, 0)), (0.8, (50, 3, 0)), (0.95, (41, -2, 4)), (1.2, (48, -6, 0)),
                        (1.35, (42, -5, -4)), (1.6, (49, 4, 0)), (1.75, (42, 4, 4)), (2.05, (46, 0, 0)), (2.3, (40, 0, 0)),
                        (3.0, (4, 0, 0))])
    graze.keys("head", [(0, (0, 0, 0)), (0.6, (0, -5, -0.5)), (2.3, (0, -5, -0.5)), (3.0, (0, 0, 0))], "pos")
    graze.keys("body", [(0, (0, 0, 0)), (0.6, (6, 0, 0)), (2.3, (6, 0, 0)), (3.0, (0, 0, 0))])
    tail(graze, lambda u: (4, 0, 14 * wave(u, 4) * math.sin(math.pi * u)))
    graze.stand(legs, root="body")
    return {"idle": idle.spec(), "walk": walk.spec(), "gallop": gallop.spec(), "graze": graze.spec()}


# ------------------------------------------------------------------ Forever Knight
def forever_knight():
    model = creatures.forever_knight()
    rig = Rig.of(model)
    legs = [Leg(rig, s, 3.2, -3.4) for s in ("right", "left")]
    lead = 0.1
    # Sword-and-shield guard: shield side leading, sword low and pointed at the enemy.
    stance = {"right": ((0.8, 0, 2.4), 24.0), "left": ((-0.6, 0, -2.2), -4.0)}
    base = base_of({"pelvis@": (0, -1.0, 0), "pelvis": (2, 12, 0), "body": (4, 6, 0), "head": (-3, -17, 0),
                    "sword": (34, 0, 0), "shield": (62, 0, 0)},
                   {"right_arm": (-14, 0, 9), "left_arm": (-28, 0, -5), "right_forearm": (-42, 0, 0), "left_forearm": (-40, 0, 0)})

    def skirts(c, wind=0.0):
        """The tabard swings on its hinges and is pushed clear by the thighs."""
        c.dangle([["tabard_front"], ["tabard_back"]], [(0, -7, 0)] * 2, gravity=400, stiff=0.0015, drag=0.02, follow=0.4,
                 wind=(0, 0, wind))
        thighs = np.stack([c.rot["right_leg"][:, 0], c.rot["left_leg"][:, 0]])
        c.rot["tabard_front"][:, 0] = np.minimum(np.minimum(c.rot["tabard_front"][:, 0], 0), thighs.min(0) * 0.8)
        c.rot["tabard_back"][:, 0] = np.maximum(np.maximum(c.rot["tabard_back"][:, 0], 0), thighs.max(0) * 0.8)
        c.rot["tabard_front"][:, 1:] *= 0.4
        c.rot["tabard_back"][:, 1:] *= 0.4
        return c

    L = 5.0
    idle = Clip(rig, L, True)
    idle.fn("pelvis", lambda u: (0.5 * wave(u, 1), -1.0 + 0.14 * wave(u, 2), 0.3 * wave(u, 1, 0.2)), "pos")
    idle.fn("pelvis", lambda u: (2, 12 + 1.4 * wave(u, 1), 1.0 * wave(u, 1)))
    idle.fn("body", lambda u: (4 - 1.4 * wave(u, 2), 6 - 1.6 * wave(u, 1, -0.05), -1.0 * wave(u, 1)))
    idle.keys("head", [(0, (-3, -17, 0)), (0.8, (-2, -17, 0)), (1.2, (-3, 2, 0)), (2.3, (-3, 4, 0)), (2.7, (-1, -34, 0)),
                       (3.9, (-2, -36, 0)), (4.3, (-3, -17, 0)), (L, (-3, -17, 0))])
    for s, k in (("right", 1), ("left", -1)):
        idle.fn(f"{s}_arm", lambda u, s=s, k=k: (base[f"{s}_arm"][0] + 1.3 * wave(u, 2, -0.12), 0,
                                                base[f"{s}_arm"][2] + k * 1.0 * wave(u, 2, -0.06)))
        idle.fn(f"{s}_forearm", lambda u, s=s: (base[f"{s}_forearm"][0] - 1.8 * wave(u, 2, -0.2), 0, 0))
    idle.fn("sword", lambda u: (34 + 2.6 * wave(u, 2, -0.28), 0, 0))
    idle.fn("shield", lambda u: (62 + 1.0 * wave(u, 2, -0.2), 0, 0))
    skirts(idle.stand(legs, stance=stance))

    def march(length, speed, **kw):
        c = gait(rig, legs, length, speed, toe_out=7, width=2.1, **kw)
        # the sword arm carries low, the shield stays up in front
        run = kw.get("run", False)
        for s, k in (("right", 0.45), ("left", 0.25)):
            c.rot[f"{s}_arm"][:, 0] = base[f"{s}_arm"][0] + k * (c.rot[f"{s}_arm"][:, 0])
            c.rot[f"{s}_forearm"][:, 0] = base[f"{s}_forearm"][0] + k * (c.rot[f"{s}_forearm"][:, 0] + 20)
        c.fn("sword", lambda u: (30 + (5 if run else 3) * wave(u, 2, 0.1), 0, 0))
        c.fn("shield", lambda u: (62 + 2 * wave(u, 2, 0.25), 0, 0))
        return skirts(c, speed * 640)
    walk = march(0.68, 0.117, duty=0.59, lift=1.8, strike=16, push=32, bias=0.6, lean=5, crouch=0.4, bob=0.35, sway=0.7,
                 turn=6, chest=6, tilt=2.4, jolt=0.45, arms=24, elbow=(20, 16), spread=6)
    run = march(0.54, 0.154, duty=0.42, lift=3.4, strike=8, push=44, bias=0.8, lean=15, crouch=0.7, bob=0.8, sway=0.5,
                turn=8, chest=9, tilt=2.4, jolt=0.4, arms=44, elbow=(20, 20), spread=7, run=True)

    order = {"pelvis": -0.05, "body": -0.03, "head": -0.02, "right_forearm": 0.012, "sword": 0.025, "left_arm": 0.02}
    # Slash (10 + 10 ticks): the shield covers while the sword goes up behind the shoulder; a step, and the cut
    # falls from high right to low left with the blade trailing the wrist.
    slash = Clip(rig, 1.0).poses(base, [
        (0.20, {"pelvis@": (0.8, -1.8, 1.2), "pelvis": (0, 20, 0), "body": (2, 16, 2), "head": (0, -34, 0),
                "right_arm": (-82, 0, 30), "right_forearm": (-84, 0, 0), "sword": (6, 0, 0),
                "left_arm": (-46, 0, 0), "left_forearm": (-44, 0, 0), "shield": (78, 0, 0)}),
        (0.39, {"pelvis@": (1.0, -0.8, 1.6), "pelvis": (-3, 25, 0), "body": (-9, 24, 4), "head": (6, -46, 0),
                "right_arm": (-152, 0, 24), "right_forearm": (-64, 0, 0), "sword": (-14, 0, 0),
                "left_arm": (-56, 0, 2), "left_forearm": (-34, 0, 0), "shield": (80, 0, 0)}),
        (0.50, {"pelvis@": (-0.3, -2.2, -2.2), "pelvis": (6, -8, 0), "body": (18, -14, -3), "head": (-12, 20, 0),
                "right_arm": (-78, 0, -8), "right_forearm": (-14, 0, 0), "sword": (40, 0, 0),
                "left_arm": (-12, 0, -22), "left_forearm": (-52, 0, 0), "shield": (62, 0, 0)}),
        (0.58, {"pelvis@": (-0.5, -2.8, -2.6), "pelvis": (8, -14, 0), "body": (26, -26, -4), "head": (-16, 36, 0),
                "right_arm": (-34, 0, -34), "right_forearm": (-10, 0, 0), "sword": (42, 0, 0),
                "left_arm": (2, 0, -28), "left_forearm": (-56, 0, 0), "shield": (58, 0, 0)}),
        (0.70, {"pelvis@": (-0.4, -2.4, -2.0), "pelvis": (7, -9, 0), "body": (21, -19, -3), "head": (-13, 26, 0),
                "right_arm": (-32, 0, -22), "right_forearm": (-20, 0, 0), "sword": (40, 0, 0),
                "left_arm": (-10, 0, -20), "left_forearm": (-50, 0, 0), "shield": (60, 0, 0)}),
    ], order)
    lx, lz = -0.6, -2.2
    slash.stand(legs, {
        "left": [(0.22, (lx, 0, lz), 0, -4), (0.35, (lx, 1.8, lz - 1.8), 4, -3), (0.47, (lx, 0, lz - 4.6), 0, -2),
                 (0.70, (lx, 0, lz - 4.6), 0, -2), (0.81, (lx, 1.0, lz - 1.8), 7, -3), (0.92, (lx, 0, lz), 0, -4)],
        "right": [(0.38, (0.8, 0, 2.4), 0, 24), (0.52, (0.8, 0, 2.4), 32, 16), (0.70, (0.8, 0, 2.4), 24, 18),
                  (0.90, (0.8, 0, 2.4), 0, 24)]}, stance)
    # Block (30 ticks): drops his weight behind the shield, gives a little as if hit, and lets it down again.
    up = {"pelvis@": (-0.4, -2.6, 0.8), "pelvis": (4, 20, 0), "body": (12, 4, 0), "head": (-6, -24, 0),
          "left_arm": (-58, 0, 26), "left_forearm": (-34, 0, 0), "shield": (80, 0, 0), "right_arm": (6, 0, 14),
          "right_forearm": (-58, 0, 0), "sword": (40, 0, 0)}
    give = dict(up, **{"pelvis@": (-0.4, -3.0, 1.6), "body": (8, 5, 0), "left_arm": (-52, 0, 24)})
    block = Clip(rig, 1.5).poses(base, [(0.16, up), (0.28, give), (0.5, up), (1.18, dict(up, body=(11, 4, 0)))],
                                 {"pelvis": -0.03, "body": -0.01})
    block.stand(legs, {"right": [(0.05, (0.8, 0, 2.4), 0, 24), (0.18, (1.0, 0, 3.6), 0, 26), (1.2, (1.0, 0, 3.6), 0, 26)]}, stance)
    death = collapse(model, rig, legs, base, stance, 1.5, 6.6, skip=("sword", "shield", "tabard"),
                     lying={"sword": ((0, 0, 0), (86, 0, 0)), "shield": ((62, 0, 0), (4, 0, 0))}, held=("shield",))
    skirts(slash)
    skirts(block)
    skirts(death)
    for b in ("tabard_front", "tabard_back"):  # pressed flat under him
        death.rot[b] *= (1 - smooth((death.t - 0.8) / 0.25))[:, None]
    return {"idle": idle.spec(), "walk": walk.spec(), "run": run.spec(), "slash": slash.spec(lead), "block": block.spec(lead),
            "death": death.spec(lead)}


# ------------------------------------------------------------------ Techadon
def techadon():
    model = creatures.techadon()
    rig = Rig.of(model)
    legs = [Leg(rig, s, 6.0, -9.0) for s in ("right", "left")]
    lead = 0.1
    hidden = (0.01, 0.01, 0.01)  # the muzzle charge; scale 0 would collapse its normals
    stance = {"right": ((1.4, 0, 1.6), 9.0), "left": ((-1.4, 0, -1.4), -8.0)}
    base = base_of({"pelvis@": (0, -1.2, 0), "body": (3, 0, 0), "head": (-2, 0, 0)}, sym("arm", (-6, 0, 3), (-4, 0, -4)),
                   sym("forearm", (-10, 0, 0), (-16, 0, 0)))

    def servo(c, bone, moves, axis=1):
        """Machine moves: a constant-speed turn that stops dead and rings for a moment."""
        t0s = [m[0] for m in moves]

        def f(u):
            t, v = u * c.length, moves[-1][2]
            for t0, dur, to in moves:
                prev = v
                if t >= t0:
                    q = (t - t0) / dur
                    v = prev + (to - prev) * min(1.0, q)
                    if q > 1:
                        v += (to - prev) * 0.09 * math.exp(-7 * (t - t0 - dur)) * math.sin(28 * (t - t0 - dur))
            out = [0.0, 0.0, 0.0]
            out[axis] = v
            return out
        assert t0s == sorted(t0s)
        return c.fn(bone, f)

    L = 6.0
    idle = Clip(rig, L, True)
    idle.fn("pelvis", lambda u: (0, -1.2 + 0.16 * wave(u, 2), 0), "pos")
    idle.fn("body", lambda u: (3 - 0.6 * wave(u, 2, -0.05), 0, 0))
    servo(idle, "body", [(1.1, 0.5, 5.0), (3.3, 0.8, -5.0), (5.0, 0.45, 0.0)])
    servo(idle, "head", [(0.8, 0.35, 26.0), (3.0, 0.6, -28.0), (4.8, 0.35, 0.0)])
    idle.fn("head", lambda u: (-2, 0, 0))
    for s in ("right", "left"):
        idle.fn(f"{s}_arm", lambda u, s=s: (base[f"{s}_arm"][0] + 0.7 * wave(u, 2, -0.1), 0, base[f"{s}_arm"][2]))
        idle.fn(f"{s}_forearm", lambda u, s=s: (base[f"{s}_forearm"][0] - 1.0 * wave(u, 2, -0.16), 0, 0))
    idle.stand(legs, stance=stance)
    # A stomp at 0.088 blocks per tick: long planted steps, high knees and a hard jolt at each landing.
    walk = gait(rig, legs, 1.3, 0.088, duty=0.64, lift=4.2, strike=5, push=14, width=6.6, bias=0.4, toe_out=6, lean=5,
                crouch=1.0, bob=0.5, sway=2.2, turn=6, chest=4, tilt=3.6, jolt=1.5, arms=12, elbow=(30, 10), spread=6,
                arm_scale=(0.6, 1.0))
    aim = (-88, 0, -3)
    # Cannon (16 + 12 ticks): the barrel swings up and locks, the charge swells against a brace, then it kicks.
    cannon = Clip(rig, 1.4).poses(base, [
        (0.16, {"pelvis@": (0.4, -2.0, 0.4), "body": (6, 8, 0), "right_arm": (8, 0, 6), "right_forearm": (-20, 0, 0)}),
        (0.42, {"pelvis@": (0.6, -2.8, 0.6), "pelvis": (0, 6, 0), "body": (1, 10, 0), "head": (-2, -15, 0),
                "right_arm": (aim[0] - 4, 0, -3), "right_forearm": (2, 0, 0), "left_arm": (-34, 0, -10),
                "left_forearm": (-52, 0, 0)}),
        (0.50, {"right_arm": aim, "right_forearm": (0, 0, 0)}),
        (0.77, {"pelvis@": (0.6, -3.2, 0.2), "pelvis": (0, 6, 0), "body": (3, 10, 0), "head": (-3, -15, 0),
                "right_arm": aim, "right_forearm": (0, 0, 0), "left_arm": (-36, 0, -10), "left_forearm": (-54, 0, 0)}),
        (0.86, {"pelvis@": (0.8, -3.6, 3.4), "pelvis": (-3, 10, 0), "body": (-11, 20, 0), "head": (8, -26, 0),
                "right_arm": (-112, 0, 2), "right_forearm": (-16, 0, 0), "left_arm": (-10, 0, -20),
                "left_forearm": (-40, 0, 0)}),
        (1.02, {"pelvis@": (0.6, -2.8, 1.4), "pelvis": (0, 6, 0), "body": (0, 11, 0), "head": (-1, -15, 0),
                "right_arm": (-80, 0, -2), "right_forearm": (-4, 0, 0), "left_arm": (-26, 0, -10),
                "left_forearm": (-44, 0, 0)}),
    ])
    tremor(cannon, "right_arm", 0.44, 0.8, 1.0, 14)
    cannon.stand(legs, {"right": [(0.12, (1.4, 0, 1.6), 0, 9), (0.26, (1.8, 1.8, 3.4), 0, 11), (0.38, (2.2, 0, 5.4), 0, 13),
                                  (1.0, (2.2, 0, 5.4), 0, 13), (1.12, (1.8, 1.4, 3.4), 0, 11), (1.26, (1.4, 0, 1.6), 0, 9)]},
                 stance)
    # Stomp (14 + 12 ticks): shifts onto the left leg, hauls the right knee up, and drops everything on it.
    order = {"pelvis": -0.03, "head": 0.03, "left_arm": 0.03, "right_arm": 0.02}
    stomp = Clip(rig, 1.3).poses(base, [
        (0.20, {"pelvis@": (-3.2, -2.4, 0.4), "pelvis": (0, 0, -3), "body": (6, 0, 2), "head": (-4, 0, 0)}),
        (0.52, {"pelvis@": (-5.0, -0.6, 1.4), "pelvis": (-5, 4, 6), "body": (-8, 4, -3), "head": (4, -6, 0),
                "right_arm": (-30, 0, 24), "right_forearm": (-24, 0, 0), "left_arm": (-40, 0, -26),
                "left_forearm": (-48, 0, 0)}),
        (0.61, {"pelvis@": (-5.0, -0.4, 1.4), "pelvis": (-6, 4, 7), "body": (-10, 4, -3), "head": (4, -6, 0),
                "right_arm": (-34, 0, 26), "left_arm": (-44, 0, -28)}),
        (0.70, {"pelvis@": (0.8, -5.4, -1.8), "pelvis": (6, -2, -2), "body": (19, -3, 1), "head": (-14, 4, 0),
                "right_arm": (12, 0, 10), "right_forearm": (-6, 0, 0), "left_arm": (16, 0, -14), "left_forearm": (-14, 0, 0)}),
        (0.80, {"pelvis@": (0.8, -6.2, -1.8), "pelvis": (6, -2, -2), "body": (21, -3, 1), "head": (-16, 4, 0),
                "right_arm": (18, 0, 6), "right_forearm": (-12, 0, 0), "left_arm": (22, 0, -8), "left_forearm": (-22, 0, 0)}),
        (1.02, {"pelvis@": (0.2, -2.8, -0.6), "pelvis": (2, 0, 0), "body": (8, 0, 0), "head": (-5, 0, 0),
                "right_arm": (-4, 0, 5), "left_arm": (-2, 0, -6)}),
    ], order)
    stomp.stand(legs, {"right": [(0.18, (1.4, 0, 1.6), 0, 9), (0.50, (1.6, 13.5, -6.0), 6, 9), (0.60, (1.6, 14.2, -6.4), 2, 9),
                                 (0.70, (1.4, 0, -4.6), 0, 9), (0.98, (1.4, 0, -4.6), 0, 9), (1.1, (1.4, 1.4, -1.4), 3, 9),
                                 (1.22, (1.4, 0, 1.6), 0, 9)]}, stance)
    death = collapse(model, rig, legs, base, stance, 2.0, 10.4, skip=("charge",), reel=(-6, 5))
    for c in (walk, cannon, stomp):
        clear_floor(c, model)
    for c in (idle, walk, stomp, death):
        c.fn("charge", lambda u: hidden, "scl")
    cannon.keys("charge", [(0, hidden), (0.40, hidden), (0.62, (1.0,) * 3), (0.78, (1.9,) * 3), (0.83, hidden), (1.4, hidden)], "scl")
    return {"idle": idle.spec(), "walk": walk.spec(), "cannon": cannon.spec(lead), "stomp": stomp.spec(lead),
            "death": death.spec(lead)}


# ------------------------------------------------------------------ Animo's mutant frog
def mutant_frog():
    rig = Rig.of(creatures.mutant_frog())
    lead = 0.1
    away = (1, 1, 0.001)  # the tongue rests inside the mouth: scaled flat along Z
    pair = lambda n, v: sym(n, v)

    def finish(c, tongue=True):
        if tongue:
            c.fn("tongue", lambda u: away, "scl")
        return c

    L = 3.6
    idle = Clip(rig, L, True)
    idle.fn("body", lambda u: (0, 0.16 * wave(u, 2), 0), "pos")
    idle.fn("body", lambda u: (-1.2 * wave(u, 2, -0.05), 0, 0.6 * wave(u, 1)))
    idle.keys("head", [(0, (0, 0, 0)), (0.9, (1, 0, 0)), (1.05, (-3, 13, 3)), (2.1, (-2, 12, 3)), (2.25, (1, -9, -2)),
                       (3.2, (1, -8, -2)), (3.4, (0, 0, 0)), (L, (0, 0, 0))])
    # the throat flutters in bursts, as a frog's does, instead of pumping like a clock
    puff = lambda u: 0.5 + 0.5 * wave(u, 9)
    burst = lambda u: 0.25 + 0.75 * max(0.0, wave(u, 2, 0.05))
    idle.fn("throat", lambda u: (1 + 0.05 * puff(u), 1 + 0.2 * puff(u) * burst(u), 1 + 0.4 * puff(u) * burst(u)), "scl")
    finish(idle)
    # Hop: MutantFrogEntity pushes off every 13 ticks and is airborne for about 9 of them; the entity restarts
    # the clip at each push-off, so 0 is the kick, 0.35 the top of the arc and 0.69 the landing.
    H = 0.65
    hop = Clip(rig, H, True)
    hop.keys("body", [(0, (-15, 0, 0)), (0.09, (-19, 0, 0)), (0.26, (-2, 0, 0)), (0.42, (12, 0, 0)), (0.49, (5, 0, 0)),
                      (0.57, (3, 0, 0)), (H, (-15, 0, 0))])
    hop.keys("body", [(0, (0, 0.2, 0)), (0.09, (0, 0.4, 0)), (0.42, (0, 0, 0)), (0.51, (0, -1.7, 0)), (0.6, (0, -1.4, 0)),
                      (H, (0, 0.2, 0))], "pos")
    hop.keys("head", [(0, (9, 0, 0)), (0.12, (12, 0, 0)), (0.42, (-10, 0, 0)), (0.51, (4, 0, 0)), (H, (9, 0, 0))])
    for s, k in (("right", 1), ("left", -1)):
        hop.keys(f"{s}_leg", [(0, (38, 0, k * 2)), (0.07, (58, 0, k * 4)), (0.2, (36, 0, k * 4)), (0.4, (-20, 0, k * 6)),
                              (0.51, (-10, 0, k * 8)), (0.58, (-8, 0, k * 6)), (H, (38, 0, k * 2))])
        hop.keys(f"{s}_foot", [(0, (10, 0, 0)), (0.07, (44, 0, 0)), (0.2, (30, 0, 0)), (0.4, (14, 0, 0)), (0.51, (4, 0, 0)),
                               (0.58, (6, 0, 0)), (H, (10, 0, 0))])
        hop.keys(f"{s}_arm", [(0, (18, 0, k * 4)), (0.1, (46, 0, k * 8)), (0.3, (-26, 0, k * 6)), (0.42, (-34, 0, k * 4)),
                              (0.51, (-8, 0, k * 9)), (0.58, (-4, 0, k * 6)), (H, (18, 0, k * 4))])
    hop.fn("throat", lambda u: (1, 1 + 0.15 * max(0.0, wave(u, 1, 0.35)), 1 + 0.25 * max(0.0, wave(u, 1, 0.35))), "scl")
    finish(hop)
    # Leap (12 + 22 ticks): sinks and wriggles its haunches, launches, tucks at the top (LEAP_LIFT keeps it up
    # about 15 ticks), reaches with its forelegs and lands with a squash.
    leap = Clip(rig, 1.7).poses({}, [
        (0.30, {"body": (4, 0, 0), "body@": (0, -2.4, 1.6), "head": (-6, 0, 0), **pair("leg", (-14, 0, 8)),
                **pair("foot", (14, 0, 0)), **pair("arm", (10, 0, 8))}),
        (0.52, {"body": (-7, 0, 0), "body@": (0, -2.9, 2.6), "head": (4, 0, 0), **pair("leg", (-17, 0, 10)),
                **pair("foot", (24, 0, 0)), **pair("arm", (-4, 0, 10))}),
        (0.64, {"body": (-32, 0, 0), "body@": (0, 1.2, -1.0), "head": (16, 0, 0), **pair("leg", (84, 0, 3)),
                **pair("foot", (58, 0, 0)), **pair("arm", (48, 0, 10))}),
        (0.82, {"body": (-20, 0, 0), "body@": (0, 1.0, 0), "head": (12, 0, 0), **pair("leg", (72, 0, 4)),
                **pair("foot", (50, 0, 0)), **pair("arm", (62, 0, 14))}),
        (1.08, {"body": (4, 0, 0), "body@": (0, 0.6, 0), "head": (-2, 0, 0), **pair("leg", (20, 0, 10)),
                **pair("foot", (26, 0, 0)), **pair("arm", (-40, 0, 10))}),
        (1.32, {"body": (17, 0, 0), "body@": (0, 0, 0), "head": (-14, 0, 0), **pair("leg", (-18, 0, 12)),
                **pair("foot", (14, 0, 0)), **pair("arm", (-58, 0, 8))}),
        (1.42, {"body": (6, 0, 0), "body@": (0, -2.8, 0), "head": (8, 0, 0), **pair("leg", (-12, 0, 14)),
                **pair("foot", (14, 0, 0)), **pair("arm", (-14, 0, 14))}),
        (1.55, {"body": (-3, 0, 0), "body@": (0, 0.5, 0), "head": (-3, 0, 0), **pair("leg", (4, 0, 4)),
                **pair("foot", (-2, 0, 0)), **pair("arm", (2, 0, 3))}),
    ], {"head": 0.02, "right_foot": 0.02, "left_foot": 0.02})
    leap.fn("body", lambda u: (0, 0, 2.4 * wave(u * 1.7 / 0.16) * float(smooth((u * 1.7 - 0.22) / 0.08) * (1 - smooth((u * 1.7 - 0.44) / 0.08)))))
    leap.keys("throat", [(0, (1, 1, 1)), (0.5, (1.05, 1.45, 1.7)), (0.62, (1, 0.85, 0.8)), (1.3, (1, 1, 1)), (1.43, (1.06, 1.3, 1.5)),
                         (1.7, (1, 1, 1))], "scl")
    finish(leap)
    # Tongue (10 + 12 ticks): settles, takes aim, and the whole head follows the tongue out and back.
    tongue = Clip(rig, 1.1).poses({}, [
        (0.24, {"body": (-5, 0, 0), "body@": (0, -1.2, 1.6), "head": (5, 0, 0), **pair("leg", (-7, 0, 6)), **pair("arm", (-6, 0, 4)),
                **pair("foot", (6, 0, 0))}),
        (0.42, {"body": (-9, 0, 0), "body@": (0, -1.4, 2.4), "head": (7, 0, 0), **pair("leg", (-9, 0, 7)), **pair("arm", (-12, 0, 5)),
                **pair("foot", (8, 0, 0))}),
        (0.52, {"body": (8, 0, 0), "body@": (0, -0.4, -2.4), "head": (-12, 0, 0), **pair("leg", (12, 0, 2)), **pair("arm", (12, 0, 3)),
                **pair("foot", (-6, 0, 0))}),
        (0.66, {"body": (5, 0, 0), "body@": (0, -0.6, -1.4), "head": (-9, 0, 0), **pair("leg", (6, 0, 3)), **pair("arm", (6, 0, 3))}),
        (0.80, {"body": (-6, 0, 0), "body@": (0, -0.8, 1.2), "head": (9, 0, 0), **pair("leg", (-4, 0, 4)), **pair("arm", (-6, 0, 4))}),
        (0.92, {"head": (-4, 0, 0)}),
    ])
    tongue.keys("throat", [(0, (1, 1, 1)), (0.42, (1.05, 1.4, 1.6)), (0.53, (1, 0.7, 0.65)), (0.82, (1, 1.35, 1.5)), (0.95, (1, 0.95, 0.95)),
                           (1.1, (1, 1, 1))], "scl")
    tongue.keys("tongue", [(0, away), (0.44, away), (0.51, (1, 1, 6.0)), (0.60, (1.1, 1.1, 5.6)), (0.78, away), (1.1, away)], "scl")
    return {"idle": idle.spec(), "hop": hop.spec(), "leap": leap.spec(lead), "tongue": tongue.spec(lead)}


# ------------------------------------------------------------------ Animo's mutant bat
def mutant_bat():
    rig = Rig.of(creatures.mutant_bat())
    lead = 0.1

    def flap(c, beats, amp, lift=0.0, sweep=8.0, tip=1.0, gain=None):
        """A real wingbeat: a hard spread down-stroke, then a quicker, folded up-stroke led by the shoulder."""
        def stroke(u):
            p = 2 * math.pi * beats * u
            return math.cos(p - 0.4 * math.sin(p))  # 1 at the top; longer on the way down
        for s, k in (("right", 1), ("left", -1)):
            g = gain or (lambda u: 1.0)
            c.fn(f"{s}_wing", lambda u, k=k, g=g: (
                6 * g(u) * math.sin(2 * math.pi * beats * u), k * -sweep * g(u) * math.sin(2 * math.pi * beats * u),
                k * g(u) * (lift + amp * stroke(u))))
            # the outer wing trails: it bends down going up (folded) and bows up going down
            c.fn(f"{s}_tip", lambda u, k=k, g=g: (
                0, k * 16 * g(u) * max(0.0, -math.sin(2 * math.pi * beats * u)),
                -k * tip * g(u) * (14 - amp * 0.95 * math.sin(2 * math.pi * beats * u + math.pi) * -1)))
        return stroke

    base = base_of({"body": (12, 0, 0), "head": (-10, 0, 0), "jaw": (4, 0, 0)}, sym("leg", (-4, 0, 4), (2, 0, -4)),
                   sym("wing", (0, 0, 40)), sym("tip", (0, 0, -14)))  # the top of the idle wingbeat

    def limbs(c, wind=0.0):
        for s, k in (("right", 1), ("left", -1)):
            c.dangle([[f"{s}_leg"]], [(0, -4, 0)], gravity=200, stiff=0.002, drag=0.02, follow=0.3, wind=(0, 0, wind))
        return c

    L = 1.6
    idle = Clip(rig, L, True)
    n = 4
    flap(idle, n, 34, lift=6)
    # the body rises on each down-stroke and sags on the way back up
    idle.fn("body", lambda u: (0.5 * wave(u, 1), -1.1 * math.cos(2 * math.pi * n * u + 0.9) * -1, 0.4 * wave(u, 1, 0.3)), "pos")
    idle.fn("body", lambda u: (10 + 3 * math.sin(2 * math.pi * n * u), 0, -3 * wave(u, 1, 0.1)))
    idle.keys("head", [(0, (-8, 0, 0)), (0.35, (-6, 14, 5)), (0.75, (-9, 15, 4)), (0.95, (-5, -15, -5)), (1.35, (-8, -16, -4)),
                       (L, (-8, 0, 0))])
    idle.keys("jaw", [(0, (3, 0, 0)), (0.5, (3, 0, 0)), (0.58, (14, 0, 0)), (0.66, (3, 0, 0)), (0.76, (12, 0, 0)), (0.86, (3, 0, 0)),
                      (L, (3, 0, 0))])
    limbs(idle)
    F = 0.6
    fly = Clip(rig, F, True)
    flap(fly, 2, 44, lift=4, sweep=14)
    fly.fn("body", lambda u: (0, 0.9 * math.cos(4 * math.pi * u + 0.9), 0), "pos")
    fly.fn("body", lambda u: (24 + 3 * math.sin(4 * math.pi * u), 0, -3 * wave(u, 1)))
    fly.fn("head", lambda u: (-20 - 2.4 * math.sin(4 * math.pi * u - 0.3), 0, 2 * wave(u, 1)))
    fly.fn("jaw", lambda u: (4, 0, 0))
    limbs(fly, 420)
    # Swoop (10 + 12 ticks): stalls with the wings thrown high, folds them and drops claws first, then beats away.
    swoop = Clip(rig, 1.1).poses(base, [
        (0.22, {"body": (-26, 0, 0), "body@": (0, 1.6, 1.4), "head": (14, 0, 0), "jaw": (8, 0, 0), **sym("wing", (0, 0, 52)),
                **sym("tip", (0, 0, 18)), **sym("leg", (34, 0, 6))}),
        (0.40, {"body": (-34, 0, 0), "body@": (0, 2.8, 2.2), "head": (22, 0, 0), "jaw": (12, 0, 0), **sym("wing", (0, 0, 66)),
                **sym("tip", (0, 0, 26)), **sym("leg", (44, 0, 8))}),
        (0.51, {"body": (46, 0, 0), "body@": (0, -1.6, -2.6), "head": (-30, 0, 0), "jaw": (40, 0, 0), **sym("wing", (0, 38, 14)),
                **sym("tip", (0, 30, -30)), **sym("leg", (-66, 0, 10))}),
        (0.66, {"body": (34, 0, 0), "body@": (0, -1.2, -1.6), "head": (-24, 0, 0), "jaw": (30, 0, 0), **sym("wing", (0, 30, 20)),
                **sym("tip", (0, 22, -22)), **sym("leg", (-52, 0, 8))}),
        (0.80, {"body": (-10, 0, 0), "body@": (0, 0.8, 0.8), "head": (2, 0, 0), "jaw": (8, 0, 0), **sym("wing", (0, 0, 46)),
                **sym("tip", (0, 0, 10)), **sym("leg", (6, 0, 5))}),
        (0.94, {"body": (18, 0, 0), "body@": (0, 0.8, 0), "head": (-14, 0, 0), **sym("wing", (0, 0, -30)),
                **sym("tip", (0, 0, 14))}),
    ], {"right_tip": 0.03, "left_tip": 0.03, "body": -0.02})
    # Screech (14 + 14 ticks): fills its chest with the wings drawing in, then opens everything at once.
    screech = Clip(rig, 1.4).poses({b: v for b, v in base.items() if "wing" not in b and "tip" not in b}, [  # flap() adds the wings
        (0.36, {"body": (4, 0, 0), "body@": (0, 0.6, 1.0), "head": (18, 0, 0), "jaw": (0, 0, 0), **sym("leg", (20, 0, 6))}),
        (0.60, {"body": (-22, 0, 0), "body@": (0, 1.4, 2.2), "head": (20, 0, 0), "jaw": (6, 0, 0), **sym("leg", (26, 0, 8))}),
        (0.71, {"body": (18, 0, 0), "body@": (0, 0, -2.0), "head": (-22, 0, 0), "jaw": (46, 0, 0), **sym("leg", (-20, 0, 8))}),
        (1.06, {"body": (13, 0, 0), "body@": (0, 0.2, -1.2), "head": (-18, 0, 0), "jaw": (40, 0, 0), **sym("leg", (-14, 0, 6))}),
        (1.20, {"jaw": (6, 0, 0)}),
    ])
    still = lambda u: float(1 - smooth((u * 1.4 - 0.56) / 0.12) + smooth((u * 1.4 - 1.08) / 0.16))
    flap(screech, 4, 32, lift=6, gain=still)
    spread = lambda u: float(smooth((u * 1.4 - 0.58) / 0.12) - smooth((u * 1.4 - 1.06) / 0.18))
    for s, k in (("right", 1), ("left", -1)):
        screech.fn(f"{s}_wing", lambda u, k=k: (0, -k * 14 * spread(u), k * 24 * spread(u)))
        screech.fn(f"{s}_tip", lambda u, k=k: (0, 0, k * 8 * spread(u)))
    tremor(screech, "head", 0.7, 1.1, 2.6, 13, axis=2)
    tremor(screech, "body", 0.7, 1.1, 1.2, 14, axis=0)
    for s, a in (("right", 2.4), ("left", -2.4)):
        tremor(screech, f"{s}_wing", 0.7, 1.12, a, 12, axis=2)
    return {"idle": idle.spec(), "fly": fly.spec(), "swoop": swoop.spec(lead), "screech": screech.spec(lead)}


# ------------------------------------------------------------------ SixSix
def sixsix():
    """He never touches the ground: every pose hangs from the jetpack, and the legs trail whatever the hips do."""
    model = creatures.sixsix()
    rig = Rig.of(model)
    legs = [Leg(rig, s, 2.4, -3.8) for s in ("right", "left")]
    lead = 0.1
    base = base_of({"pelvis": (6, 0, 0), "pelvis@": (0, 0, 0), "body": (2, 0, 0), "head": (-8, 0, 0), "right_blade@": (0, 0, 0),
                    "left_blade@": (0, 0, 0), "right_rack": (0, 0, 0), "left_rack": (0, 0, 0), "right_rack@": (0, 0, 0), "left_rack@": (0, 0, 0)},
                   sym("arm", (-6, 0, 14), (-14, 0, -11)), sym("forearm", (-26, 0, 0), (-38, 0, 0)),
                   sym("leg", (-20, 0, 4), (6, 0, -5)), sym("shin", (34, 0, 0), (22, 0, 0)), sym("foot", (20, 0, 0), (24, 0, 0)))

    def burn(c, level):
        """Exhaust: level(t) sets the length; the flicker is two fast beats that never line up."""
        n1, n2 = max(1, round(c.length * 11)), max(1, round(c.length * 7))
        for s, k in (("right", 0.0), ("left", 0.37)):
            def f(u, k=k):
                v = max(0.02, level(u * c.length) * (1 + 0.14 * wave(u, n1, k) + 0.09 * wave(u, n2, 2 * k)))
                w = max(0.02, min(1.15, 0.45 + 0.55 * v))
                return (w, v, w)
            c.fn(f"{s}_flame", f, "scl")
        return c

    def track(*ks):
        ts, vs = zip(*ks)
        return lambda t: float(np.interp(t, ts, vs))

    # Hover: he slides and corrects, the legs swing late, and he keeps looking for the mark.
    L = 4.0
    idle = hover(Clip(rig, L, True), "pelvis", 0.7, 0.9, 0.6)
    idle.fn("pelvis", lambda u: (6, 0, 0))
    idle.fn("body", lambda u: (2 + 1.2 * wave(u, 2, -0.08), 2 * wave(u, 1, 0.2), 0))
    idle.keys("head", [(0, (-8, 0, 0)), (0.7, (-7, -20, 2)), (1.5, (-9, -22, 2)), (1.9, (-6, 14, -2)), (3.0, (-9, 17, -2)),
                       (3.5, (-8, 0, 0)), (L, (-8, 0, 0))])
    for s, k in (("right", 1), ("left", -1)):
        b = lambda n, s=s: base[f"{s}_{n}"]
        idle.fn(f"{s}_arm", lambda u, k=k, b=b: (b("arm")[0] + 2.4 * wave(u, 2, -0.12), 0,
                                                 b("arm")[2] + k * 2.2 * wave(u, 2, -0.1) + 1.5 * wave(u, 1, -0.1)))
        idle.fn(f"{s}_forearm", lambda u, b=b: (b("forearm")[0] - 3.0 * wave(u, 2, -0.2), 0, 0))
        idle.fn(f"{s}_leg", lambda u, k=k, b=b: (b("leg")[0] + 3.0 * wave(u, 2, -0.16 - 0.05 * k), 0, b("leg")[2] + 2.0 * wave(u, 1, -0.14)))
        idle.fn(f"{s}_shin", lambda u, k=k, b=b: (b("shin")[0] + 4.0 * wave(u, 2, -0.24 - 0.05 * k), 0, 0))
        idle.fn(f"{s}_foot", lambda u, k=k, b=b: (b("foot")[0] + 3.0 * wave(u, 2, -0.32 - 0.05 * k), 0, 0))
    burn(idle, lambda t: 0.72 + 0.12 * wave(t / L, 2, 0.3))

    # Flight: laid into the wind, arms swept back, legs together and fluttering in the wash.
    F = 1.2
    fly = Clip(rig, F, True)
    fly.fn("pelvis", lambda u: (0.3 * wave(u, 1), 0.5 * wave(u, 2), 0), "pos")
    fly.fn("pelvis", lambda u: (44 + 1.6 * wave(u, 2, 0.1), 0, 3.0 * wave(u, 1, 0.1)))
    fly.fn("body", lambda u: (4 - 1.2 * wave(u, 2, 0.0), 0, -1.5 * wave(u, 1, 0.0)))
    fly.fn("head", lambda u: (-42 - 0.8 * wave(u, 2, -0.05), 0, -1.5 * wave(u, 1, 0.1)))
    for s, k in (("right", 1), ("left", -1)):
        fly.fn(f"{s}_arm", lambda u, k=k: (28 + 2.0 * wave(u, 2, -0.1), 0, k * (17 + 2.0 * wave(u, 2, -0.15 + 0.1 * k))))
        fly.fn(f"{s}_forearm", lambda u, k=k: (-14 - 2.5 * wave(u, 2, -0.2), 0, 0))
        fly.fn(f"{s}_leg", lambda u, k=k: (-4 + 2.6 * wave(u, 2, -0.2 + 0.25 * k), 0, 3 * k))
        fly.fn(f"{s}_shin", lambda u, k=k: ((16 if k > 0 else 9) + 3.6 * wave(u, 2, -0.3 + 0.25 * k), 0, 0))
        fly.fn(f"{s}_foot", lambda u, k=k: (60 + 3.0 * wave(u, 2, -0.4 + 0.25 * k), 0, 0))
        fly.fn(f"{s}_flame", lambda u: (11, 0, 0))  # the nozzles vector the wash behind his legs
    burn(fly, lambda t: 1.35)

    # Blades (12 + 14 ticks): he brakes and climbs with the blades sliding out, tucks, then crosses them through the target.
    out = {"right_blade@": (0, -7.4, 0), "left_blade@": (0, -7.4, 0)}
    blades = Clip(rig, 1.3).poses(base, [
        (0.20, {"pelvis": (-12, 0, 0), "pelvis@": (0, 1.4, 1.6), "body": (-6, 0, 0), "head": (6, 0, 0),
                **sym("arm", (-20, 0, 34)), **sym("forearm", (-58, 0, 0)), **sym("leg", (-34, 0, 5), (-16, 0, -6)),
                **sym("shin", (58, 0, 0), (44, 0, 0))}),
        (0.26, {"right_blade@": (0, 0, 0), "left_blade@": (0, 0, 0)}),
        (0.36, out),
        (0.48, {"pelvis": (-20, 0, 0), "pelvis@": (0, 2.8, 2.8), "body": (-10, 0, 0), "head": (16, 0, 0),
                **sym("arm", (-64, 0, 62)), **sym("forearm", (-52, 0, 0)), **sym("leg", (-46, 0, 6), (-26, 0, -7)),
                **sym("shin", (74, 0, 0), (60, 0, 0))}),
        (0.61, {"pelvis": (38, 0, 0), "pelvis@": (0, -0.8, -3.4), "body": (16, 0, 0), "head": (-40, 0, 0),
                **sym("arm", (-104, 0, -22), (-96, 0, 22)), **sym("forearm", (-8, 0, 0)), **sym("leg", (14, 0, 4), (24, 0, -4)),
                **sym("shin", (18, 0, 0), (12, 0, 0))}),
        (0.74, {"pelvis": (42, 0, 0), "pelvis@": (0, -1.4, -3.6), "body": (18, 0, 0), "head": (-42, 0, 0),
                **sym("arm", (-58, 0, -34), (-50, 0, 34)), **sym("forearm", (-22, 0, 0)), **sym("leg", (20, 0, 4), (30, 0, -4)),
                **sym("shin", (26, 0, 0), (20, 0, 0))}),
        (0.94, {"pelvis": (6, 0, 0), "pelvis@": (0, 0.8, 0.6), "body": (-2, 0, 0), "head": (-4, 0, 0),
                **sym("arm", (-16, 0, 20), (-20, 0, -18)), **sym("forearm", (-34, 0, 0)), **sym("leg", (-30, 0, 5), (-8, 0, -6)),
                **sym("shin", (50, 0, 0), (36, 0, 0)), **out}),
        (1.10, {"right_blade@": (0, 0, 0), "left_blade@": (0, 0, 0)}),
    ], {"right_shin": 0.04, "left_shin": 0.04, "right_leg": 0.02, "left_leg": 0.03, "right_foot": 0.05, "left_foot": 0.05,
        "pelvis": -0.03, "body": -0.01})
    burn(blades, track((0, 0.72), (0.16, 1.5), (0.44, 1.1), (0.50, 0.5), (0.58, 2.0), (0.78, 1.7), (0.94, 1.3), (1.3, 0.72)))

    # Missiles (16 + 20 ticks): the racks rise, tip over his shoulders and lock, then three pairs go, each one knocking him back.
    fire = (0.80, 0.95, 1.10)
    rack = 82
    up = {"right_rack@": (3.0, 4.2, -4.0), "left_rack@": (-3.0, 4.2, -4.0)}  # clear of the pauldrons and the helmet
    missiles = Clip(rig, 1.8).poses(base, [
        (0.22, {"pelvis": (0, 0, 0), "pelvis@": (0, 0.8, 0.6), "body": (4, 0, 0), "head": (-4, 0, 0), "right_rack": (0, 0, 0),
                "left_rack": (0, 0, 0), **up}),
        (0.46, {"right_rack": (rack + 7, 0, 0), "left_rack": (rack + 7, 0, 0)}),
        (0.52, {"right_rack": (rack, 0, 0), "left_rack": (rack, 0, 0)}),
        (0.70, {"pelvis": (4, 0, 0), "pelvis@": (0, 1.0, -0.6), "body": (10, 0, 0), "head": (-14, 0, 0),
                **sym("arm", (-30, 0, 24)), **sym("forearm", (-74, 0, 0)), **sym("leg", (-32, 0, 7), (-14, 0, -8)),
                **sym("shin", (52, 0, 0), (40, 0, 0))}),
        (1.24, {**up, "pelvis": (-2, 0, 0), "pelvis@": (0, 1.0, 2.2), "body": (4, 0, 0), "head": (-2, 0, 0), "right_rack": (rack, 0, 0),
                "left_rack": (rack, 0, 0), **sym("arm", (-24, 0, 26)), **sym("forearm", (-66, 0, 0)),
                **sym("leg", (-38, 0, 7), (-20, 0, -8)), **sym("shin", (56, 0, 0), (44, 0, 0))}),
        (1.42, {"right_rack": (0, 0, 0), "left_rack": (0, 0, 0), **up}),
        (1.64, {"right_rack@": (0, 0, 0), "left_rack@": (0, 0, 0)}),
    ], {"right_shin": 0.04, "left_shin": 0.04})

    def kick(u):
        t = u * missiles.length
        return sum(smooth((t - f0) / 0.04) * math.exp(-13 * max(0.0, t - f0 - 0.04)) for f0 in fire if t > f0)
    missiles.fn("pelvis", lambda u: (0, 0.2 * kick(u), 1.5 * kick(u)), "pos")
    missiles.fn("pelvis", lambda u: (-6 * kick(u), 0, 0))
    missiles.fn("head", lambda u: (5 * kick(u), 0, 0))
    for s in ("right", "left"):
        missiles.fn(f"{s}_rack", lambda u: (-9 * kick(u), 0, 0))
        missiles.fn(f"{s}_leg", lambda u: (-6 * kick(u - 0.02), 0, 0))
    burn(missiles, track((0, 0.72), (0.3, 1.0), (0.75, 0.9), (0.84, 1.6), (1.15, 1.5), (1.4, 0.9), (1.8, 0.72)))

    # Death: the jetpack coughs and quits, he drops, and lands on his knees before he goes down.
    death = collapse(model, rig, legs, base_of(base, sym("leg", (0, 0, 0)), sym("shin", (0, 0, 0)), sym("foot", (0, 0, 0))),
                     {"right": ((0.8, 0, 0.6), 8.0), "left": ((-0.8, 0, -0.8), -8.0)}, 2.0, 8.6,
                     skip=("right_flame", "left_flame"), reel=(-12, 9))
    burn(death, track((0, 0.9), (0.08, 0.1), (0.16, 1.1), (0.24, 0.05), (0.34, 0.6), (0.42, 0.0), (2.0, 0.0)))
    return {"idle": idle.spec(), "fly": fly.spec(), "blades": blades.spec(lead), "missiles": missiles.spec(lead),
            "death": death.spec(lead)}


def crystal_shard():
    """Spins about its point."""
    spin = Clip(Rig.of(creatures.crystal_shard()), 0.5, True)
    spin.fn("shard", lambda u: (0, 0, 360 * u))
    return {"idle": spin.spec()}


def sixsix_missile():
    """Rifling: a slow roll while the exhaust flickers."""
    spin = Clip(Rig.of(creatures.sixsix_missile()), 1.0, True)
    spin.fn("missile", lambda u: (0, 0, 360 * u))
    spin.fn("flame", lambda u: (1, 1, 1 + 0.22 * wave(u, 9) + 0.12 * wave(u, 5, 0.3)), "scl")
    return {"idle": spin.spec()}


# ------------------------------------------------------------------ Diagon's Heart Shrine
def heart_shrine():
    rig = Rig.of(creatures.heart_shrine())

    def beat(length):
        """Lub-dub: a hard squeeze, a softer one, then rest. The claws flex with each."""
        c = Clip(rig, length, True)
        k = [(0, 0.0), (0.08, -0.35), (0.17, 1.0), (0.27, 0.0), (0.36, 0.65), (0.5, 0.0), (0.75, 0.0), (1.0, 0.0)]
        ts = [t * length for t, _ in k]
        c.keys("heart", [(t, (1 + 0.1 * v, 1 + 0.07 * v, 1 + 0.13 * v)) for t, (_, v) in zip(ts, k)], "scl")
        c.keys("heart", [(t, (0, 0.7 * v, 0)) for t, (_, v) in zip(ts, k)], "pos")
        for i, (sx, sz) in enumerate(creatures.SHRINE_CLAWS):
            c.keys(f"claw_{i}", [(t, (-1.6 * v * sz, 0, 1.6 * v * sx)) for t, (_, v) in zip(ts, k)])
        return c

    idle = beat(1.5)
    frantic = beat(0.9)
    frantic.fn("heart", lambda u: (0, 0, 2.2 * wave(u, 3)))
    # Death (30 ticks): the heart strains, swells, bursts at tick 12 and the claws fall open.
    death = Clip(rig, 1.5)
    death.keys("heart", [(0, (1, 1, 1)), (0.2, (0.86, 0.9, 0.86)), (0.45, (1.2, 1.12, 1.24)), (0.55, (1.42, 1.3, 1.45)),
                         (0.62, (0.9, 0.55, 0.9)), (0.8, (1.05, 0.34, 1.05)), (1.5, (1.0, 0.3, 1.0))], "scl")
    death.keys("heart", [(0, (0, 0, 0)), (0.55, (0, 1.6, 0)), (0.95, (0, -17.0, 0)), (1.05, (0, -15.5, 0)),
                         (1.15, (0, -17.0, 0)), (1.5, (0, -17.0, 0))], "pos")
    death.keys("heart", [(0, (0, 0, 0)), (0.55, (0, 0, -5)), (0.95, (8, 0, 14)), (1.5, (8, 0, 14))])
    tremor(death, "heart", 0.1, 0.56, 5.0, 11.0, axis=2)
    for i, (sx, sz) in enumerate(creatures.SHRINE_CLAWS):
        d = 0.04 * i
        out = lambda deg, sx=sx, sz=sz: (deg * sz * 0.7, 0, -deg * sx * 0.7)
        death.keys(f"claw_{i}", [(0, (0, 0, 0)), (0.5, out(-4)), (0.72 + d, out(24)), (0.9 + d, out(17)), (1.5, out(22))])
        death.keys(f"claw_{i}_b", [(0, (0, 0, 0)), (0.55, out(-5)), (0.8 + d, out(30)), (1.0 + d, out(20)), (1.5, out(26))])
    return {"idle": idle.spec(), "frantic": frantic.spec(), "death": death.spec()}


# ------------------------------------------------------------------ Lucubra
def lucubra():
    model = creatures.lucubra()
    rig = Rig.of(model)
    legs = [Leg(rig, s, 2.0, -2.9, pair=p, bend=b) for s in ("right", "left")
            for p, b in (("_front", 1), ("_hind", -1))]
    names = [n for n, _, _ in creatures.LUCUBRA_TENTACLES]

    def tentacles(c, cycles, amp, base=0.0, phase=0.0):
        """Each tentacle ripples a little behind the one before it."""
        for i, (n, _, lean) in enumerate(creatures.LUCUBRA_TENTACLES):
            p = phase + i / 3
            c.fn(f"tentacle_{n}", lambda u, p=p, lean=lean: (base + amp * wave(u, cycles, p), lean * 6 * wave(u, cycles, p + 0.3), 0))
            c.fn(f"tentacle_{n}_b", lambda u, p=p: (base * 0.5 + 1.5 * amp * wave(u, cycles, p - 0.18), 0, 0))
        return c

    idle = Clip(rig, 3.0, True)
    idle.fn("body", lambda u: (0, -0.55 + 0.35 * wave(u, 2), 0), "pos")
    idle.fn("body", lambda u: (1.0 * wave(u, 2, -0.1), 0, 0.9 * wave(u, 1)))
    idle.fn("body", lambda u: (1 + 0.025 * wave(u, 2, 0.5), 1 + 0.045 * wave(u, 2), 1 + 0.025 * wave(u, 2, 0.5)), "scl")
    idle.keys("head", [(0, (0, 0, 0)), (0.7, (2, 0, 0)), (1.1, (-4, 14, 5)), (1.9, (-3, 12, 5)), (2.3, (3, -10, -4)),
                       (2.75, (0, 0, 0)), (3.0, (0, 0, 0))])
    tentacles(idle, 2, 9)
    idle.stand(legs, root="body")
    # A scuttling trot at 0.19 blocks per tick: diagonal pairs move together.
    W = 0.24
    walk = Clip(rig, W, True, 50)
    walk.fn("body", lambda u: (0, -0.4 + 0.35 * wave(u, 2, 0.1), 0), "pos")
    walk.fn("body", lambda u: (1.5 * wave(u, 2, 0.3), 3.0 * wave(u, 1), 2.0 * wave(u, 1, 0.2)))
    walk.fn("head", lambda u: (3 + 2.5 * wave(u, 2), -3.0 * wave(u, 1), -2.0 * wave(u, 1, 0.2)))
    tentacles(walk, 1, 14, base=-6)
    feet = {}
    for leg in legs:
        ph = {"right_front": 0.0, "left_hind": 0.0, "left_front": 0.5, "right_hind": 0.5}[leg.key]
        f = foot_track(leg, W, 0.19 * 320, 0.5, 2.0, 0, 10, 6.8, 0.0, 0)
        feet[leg.key] = tuple(np.array(k) for k in zip(*[f(u - ph) for u in walk.u]))
    walk.plant(legs, feet, "body")

    def pair(front, hind, front_foot=(0, 0, 0), hind_foot=(0, 0, 0)):
        out = {}
        for s, k in (("right", 1), ("left", -1)):
            for end, (leg, shin), foot in (("front", front, front_foot), ("hind", hind, hind_foot)):
                out[f"{s}_{end}_leg"] = (leg[0], 0, k * leg[1])
                out[f"{s}_{end}_shin"] = (shin, 0, 0)
                out[f"{s}_{end}_foot"] = (foot[0], 0, 0)
        return out

    curl = lambda a, b: {**{f"tentacle_{n}": (a, 0, 0) for n in names}, **{f"tentacle_{n}_b": (b, 0, 0) for n in names}}
    # Leap (12 + 16 ticks): squashes down and draws its tentacles back, springs with them thrown forward.
    leap = Clip(rig, 1.45).poses({}, [
        (0.34, {"body": (8, 0, 0), "body@": (0, -2.6, 2.0), "head": (-16, 0, 0), **curl(-30, -20),
                **pair(((-30, 14), 56), ((30, 14), -56), (-26, 0, 0), (26, 0, 0))}),
        (0.53, {"body": (10, 0, 0), "body@": (0, -3.0, 2.6), "head": (-20, 0, 0), **curl(-42, -30),
                **pair(((-34, 16), 64), ((34, 16), -64), (-30, 0, 0), (30, 0, 0))}),
        (0.63, {"body": (-22, 0, 0), "body@": (0, 2.0, -2.6), "head": (-4, 0, 0), **curl(16, 34),
                **pair(((-62, 12), 14), ((48, 8), -14), (20, 0, 0), (20, 0, 0))}),
        (0.79, {"body": (-8, 0, 0), "body@": (0, 2.2, -2.2), "head": (6, 0, 0), **curl(24, 46),
                **pair(((-46, 20), 30), ((40, 16), -20), (10, 0, 0), (16, 0, 0))}),
        (1.07, {"body": (6, 0, 0), "body@": (0, -1.6, 0), "head": (8, 0, 0), **curl(10, 20),
               **pair(((-16, 14), 30), ((16, 14), -30), (-14, 0, 0), (14, 0, 0))}),
        (1.25, {"body": (-2, 0, 0), "body@": (0, 0.3, 0), "head": (-2, 0, 0), **curl(-4, -4)}),
    ], pos=("body",))
    leap.keys("body", [(0, (1, 1, 1)), (0.52, (1.12, 0.82, 1.08)), (0.64, (0.9, 1.06, 1.18)), (0.92, (1, 1, 1)),
                       (1.09, (1.1, 0.86, 1.08)), (1.27, (1, 1, 1)), (1.45, (1, 1, 1))], "scl")
    # Latched: clamped round a head, legs wrapped down it, tentacles digging in and pulsing.
    latched = Clip(rig, 1.0, True)
    latched.fn("body", lambda u: (0, 0.5 * wave(u, 1), 0), "pos")
    latched.fn("body", lambda u: (4 * wave(u, 1, 0.2), 0, 3 * wave(u, 2)))
    latched.fn("body", lambda u: (1 - 0.04 * wave(u, 1), 1 + 0.08 * wave(u, 1), 1 - 0.04 * wave(u, 1)), "scl")
    latched.fn("head", lambda u: (26 + 4 * wave(u, 2, 0.1), 0, 0))
    for s, k in (("right", 1), ("left", -1)):
        for end, way in (("front", -1), ("hind", 1)):
            latched.fn(f"{s}_{end}_leg", lambda u, k=k, way=way: (way * (16 + 3 * wave(u, 2)), 0, -k * 4))
            latched.fn(f"{s}_{end}_shin", lambda u, k=k: (0, 0, -k * (26 + 5 * wave(u, 2, 0.15))))
            latched.fn(f"{s}_{end}_foot", lambda u, k=k: (0, 0, -k * 14))
    tentacles(latched, 2, 8, base=46)
    # Death (24 ticks): rears, then slumps into a flat puddle with its legs splayed.
    death = Clip(rig, 1.2)
    death.keys("body", [(0, (0, 0, 0)), (0.2, (-16, 0, 6)), (0.55, (8, 0, -4)), (0.75, (2, 0, 0)), (1.2, (2, 0, 0))])
    death.keys("body", [(0, (0, 0, 0)), (0.2, (0, 1.4, 1.0)), (0.55, (0, -5.6, 0)), (0.75, (0, -5.0, 0)), (0.95, (0, -5.6, 0)),
                        (1.2, (0, -5.6, 0))], "pos")
    death.keys("body", [(0, (1, 1, 1)), (0.2, (0.94, 1.1, 0.96)), (0.55, (1.22, 0.62, 1.16)), (0.75, (1.1, 0.74, 1.08)),
                        (1.0, (1.26, 0.54, 1.2)), (1.2, (1.28, 0.52, 1.22))], "scl")
    death.keys("head", [(0, (0, 0, 0)), (0.2, (-22, -8, 0)), (0.55, (20, 6, 14)), (1.2, (18, 8, 16))])
    for n in names:
        death.keys(f"tentacle_{n}", [(0, (0, 0, 0)), (0.2, (-40, 0, 0)), (0.55, (30, 0, 0)), (1.2, (24, 0, 0))])
        death.keys(f"tentacle_{n}_b", [(0, (0, 0, 0)), (0.3, (-30, 0, 0)), (0.7, (26, 0, 0)), (1.2, (16, 0, 0))])
    for s, k in (("right", 1), ("left", -1)):
        for end, way in (("front", -1), ("hind", 1)):
            death.keys(f"{s}_{end}_leg", [(0, (0, 0, 0)), (0.2, (way * 10, 0, k * 6)), (0.55, (way * 24, 0, k * 66)), (1.2, (way * 24, 0, k * 70))])
            death.keys(f"{s}_{end}_shin", [(0, (0, 0, 0)), (0.55, (0, 0, k * 16)), (1.2, (0, 0, k * 16))])
    # keep the puddle resting on the floor: lift whatever would sink into it
    solid = corners(model)
    for c in (leap, death):
        c.pos.setdefault("root", np.zeros((c.n + 1, 3)))
        lift = np.zeros(c.n + 1)
        for i in range(c.n + 1):
            w = c.rig.fk({b: v[i] for b, v in c.rot.items()}, {b: v[i] for b, v in c.pos.items()})
            low = min((v @ w[b][0].T + w[b][1])[:, 1].min() for b, v in solid.items() if not b.startswith("tentacle"))
            lift[i] = max(0.0, -low)
        c.pos["root"][:, 1] += np.convolve(np.pad(lift, 2, mode="edge"), (0.1, 0.2, 0.4, 0.2, 0.1), "valid")
    return {"idle": idle.spec(), "walk": walk.spec(), "leap": leap.spec(0.1), "latched": latched.spec(),
            "death": death.spec(0.1)}


# ------------------------------------------------------------------ Esoterica
def esoterica():
    model = creatures.esoterica()
    rig = Rig.of(model)
    legs = [Leg(rig, s, 2.6, -2.8) for s in ("right", "left")]
    lead = 0.1
    stance = {"right": ((0.5, 0, 1.4), 14.0), "left": ((-0.4, 0, -1.2), -6.0)}
    # hunched a little, head bowed, dagger held low and forward
    base = base_of({"pelvis@": (0, -0.5, 0), "pelvis": (1, 6, 0), "body": (6, 2, 0), "head": (7, -8, 0), "dagger": (20, 0, 0)},
                   {"right_arm": (-10, 0, 7), "left_arm": (-6, 0, -7), "right_forearm": (-30, 0, 0), "left_forearm": (-18, 0, 0)})
    gone = (0.001, 0.001, 0.001)

    def robes(c, wind=0.0):
        c.dangle([["robe_front"], ["robe_back"]], [(0, -9, 0)] * 2, gravity=400, stiff=0.0015, drag=0.02, follow=0.4,
                 wind=(0, 0, wind))
        thighs = np.stack([c.rot["right_leg"][:, 0], c.rot["left_leg"][:, 0]])
        c.rot["robe_front"][:, 0] = np.minimum(np.minimum(c.rot["robe_front"][:, 0], 0), thighs.min(0) * 0.9)
        c.rot["robe_back"][:, 0] = np.maximum(np.maximum(c.rot["robe_back"][:, 0], 0), thighs.max(0) * 0.9)
        c.rot["robe_front"][:, 1:] *= 0.3
        c.rot["robe_back"][:, 1:] *= 0.3
        return c

    def empty(c):
        c.fn("charge", lambda u: gone, "scl")
        return c

    L = 4.0
    idle = Clip(rig, L, True)
    idle.fn("pelvis", lambda u: (0.4 * wave(u, 1), -0.5 + 0.12 * wave(u, 2), 0), "pos")
    idle.fn("pelvis", lambda u: (1, 6 + 2 * wave(u, 1), 0.8 * wave(u, 1)))
    idle.fn("body", lambda u: (6 - 1.4 * wave(u, 2), 2 - 1.5 * wave(u, 1, -0.05), -0.8 * wave(u, 1)))
    idle.keys("head", [(0, (7, -8, 0)), (1.0, (9, -8, 0)), (1.5, (5, 18, -4)), (2.4, (6, 16, -4)), (3.0, (8, -22, 3)),
                       (3.5, (7, -8, 0)), (L, (7, -8, 0))])
    for s, k in (("right", 1), ("left", -1)):
        idle.fn(f"{s}_arm", lambda u, s=s, k=k: (base[f"{s}_arm"][0] + 2 * wave(u, 1, -0.12), 0, base[f"{s}_arm"][2] + k * 1.2 * wave(u, 2)))
        idle.fn(f"{s}_forearm", lambda u, s=s: (base[f"{s}_forearm"][0] - 3 * wave(u, 1, -0.2), 0, 0))
    idle.fn("dagger", lambda u: (20 + 5 * wave(u, 2, -0.25), 0, 0))
    robes(empty(idle.stand(legs, stance=stance)))
    # a gliding, deliberate walk at 0.13 blocks per tick
    walk = gait(rig, legs, 0.68, 0.13, duty=0.6, lift=1.6, strike=12, push=26, width=1.9, bias=0.4, toe_out=6, lean=8,
                crouch=0.4, bob=0.25, sway=0.5, turn=5, chest=5, tilt=1.5, jolt=0.3, arms=18, elbow=(24, 10), spread=7)
    walk.fn("dagger", lambda u: (20 + 3 * wave(u, 2), 0, 0))
    walk.fn("head", lambda u: (10, 0, 0))
    robes(empty(walk), 0.13 * 640)
    order = {"pelvis": -0.04, "body": -0.02, "left_forearm": 0.015, "right_forearm": 0.012, "dagger": 0.02}
    # Bolt (16 + 10 ticks): gathers the energy at the hip while turning away, then thrusts the hand out.
    bolt = Clip(rig, 1.45).poses(base, [
        (0.40, {"pelvis@": (-0.6, -1.4, 0.8), "pelvis": (3, -20, 0), "body": (8, -24, -2), "head": (2, 36, 0),
                "left_arm": (14, 0, -26), "left_forearm": (-70, 0, 0), "right_arm": (-34, 0, 20), "right_forearm": (-46, 0, 0)}),
        (0.72, {"pelvis@": (-0.9, -1.8, 1.4), "pelvis": (2, -28, 0), "body": (2, -34, -3), "head": (2, 52, 0),
                "left_arm": (34, 0, -30), "left_forearm": (-92, 0, 0), "right_arm": (-46, 0, 20), "right_forearm": (-52, 0, 0)}),
        (0.86, {"pelvis@": (0.3, -1.6, -2.2), "pelvis": (5, 16, 0), "body": (13, 20, 2), "head": (-6, -32, 0),
                "left_arm": (-96, 0, 6), "left_forearm": (-4, 0, 0), "right_arm": (16, 0, 14), "right_forearm": (-34, 0, 0)}),
        (1.08, {"pelvis@": (0.3, -1.4, -1.8), "pelvis": (4, 13, 0), "body": (11, 16, 2), "head": (-4, -26, 0),
                "left_arm": (-88, 0, 4), "left_forearm": (-8, 0, 0), "right_arm": (12, 0, 14), "right_forearm": (-34, 0, 0)}),
    ], order)
    bolt.keys("charge", [(0, gone), (0.2, (0.3, 0.3, 0.3)), (0.5, (0.9, 0.9, 0.9)), (0.72, (1.15, 1.15, 1.15)),
                         (0.84, (1.6, 1.6, 1.6)), (0.9, (0.5, 0.5, 0.5)), (0.98, gone), (1.45, gone)], "scl")
    bolt.stand(legs, stance=stance)
    # Dagger (10 + 10 ticks): the blade goes up by the hood, then stabs down and forward with a lunge.
    stab = Clip(rig, 1.08).poses(base, [
        (0.28, {"pelvis@": (0.6, -1.2, 1.4), "pelvis": (0, 22, 0), "body": (-2, 20, 2), "head": (8, -38, 0),
                "right_arm": (-126, 0, 22), "right_forearm": (-70, 0, 0), "dagger": (34, 0, 0),
                "left_arm": (-44, 0, -8), "left_forearm": (-30, 0, 0)}),
        (0.42, {"pelvis@": (0.8, -1.0, 1.8), "pelvis": (-2, 26, 0), "body": (-8, 24, 3), "head": (12, -46, 0),
                "right_arm": (-148, 0, 20), "right_forearm": (-62, 0, 0), "dagger": (42, 0, 0),
                "left_arm": (-52, 0, -8), "left_forearm": (-26, 0, 0)}),
        (0.57, {"pelvis@": (-0.4, -2.6, -3.0), "pelvis": (8, -14, 0), "body": (24, -18, -3), "head": (-18, 28, 0),
                "right_arm": (-62, 0, -6), "right_forearm": (-12, 0, 0), "dagger": (26, 0, 0),
                "left_arm": (20, 0, -22), "left_forearm": (-30, 0, 0)}),
        (0.74, {"pelvis@": (-0.4, -2.4, -2.6), "pelvis": (7, -10, 0), "body": (20, -14, -2), "head": (-14, 22, 0),
                "right_arm": (-44, 0, -8), "right_forearm": (-20, 0, 0), "dagger": (30, 0, 0),
                "left_arm": (10, 0, -18), "left_forearm": (-34, 0, 0)}),
    ], order)
    stab.stand(legs, {"left": [(0.32, (-0.4, 0, -1.2), 0, -6), (0.44, (-0.4, 1.6, -3.0), 4, -4), (0.55, (-0.4, 0, -5.0), 0, -3),
                               (0.78, (-0.4, 0, -5.0), 0, -3), (0.88, (-0.4, 1.0, -2.6), 6, -4), (0.98, (-0.4, 0, -1.2), 0, -6)],
                      "right": [(0.46, (0.5, 0, 1.4), 0, 14), (0.58, (0.5, 0, 1.4), 28, 10), (0.78, (0.5, 0, 1.4), 22, 12),
                                (0.98, (0.5, 0, 1.4), 0, 14)]}, stance)
    death = collapse(model, rig, legs, base, stance, 1.5, 6.0, skip=("dagger", "charge", "robe"),
                     lying={"dagger": ((0, 0, 0), (86, 0, 0))})
    empty(stab)
    robes(bolt)
    robes(stab)
    robes(empty(death))
    for b, keys in (("robe_front", ((0.3, -16), (0.55, -68), (0.66, -76), (0.76, -66), (0.9, -4), (1.05, 6))),
                    ("robe_back", ((0.3, 14), (0.55, 68), (0.7, 74), (0.9, 40), (1.1, 0)))):
        # spread on the floor as they kneel, flat against the legs once they are down
        death.rot[b] = np.zeros((death.n + 1, 3))
        death.keys(b, [(0, (0, 0, 0)), *((t, (a, 0, 0)) for t, a in keys), (1.5, (keys[-1][1], 0, 0))])
    return {"idle": idle.spec(), "walk": walk.spec(), "bolt": bolt.spec(lead), "dagger": stab.spec(lead),
            "death": death.spec(lead)}


# ------------------------------------------------------------------ Diagon's tentacle
TENTACLE_STATES = creatures.TENTACLE_ARC["states"]


def tentacle_pose(state, tick):
    """(bend of the eight segments, sink in px) at a tick of a state; TentacleArc.java does the same."""
    keys = TENTACLE_STATES[state]
    ticks = [k["tick"] for k in keys]
    bend = [float(np.interp(tick, ticks, [k["bend"][i] for k in keys])) for i in range(8)]
    return bend, float(np.interp(tick, ticks, [k["sink"] for k in keys]))


def tentacle_joints(bend, sink):
    """(forward, up) in px of the base of each segment, then of the claw's root."""
    seg, at = creatures.TENTACLE_SEGMENT, (0.0, creatures.TENTACLE_BASE - sink)
    out = [at]
    for a in bend:
        at = (at[0] + seg * math.sin(math.radians(a)), at[1] + seg * math.cos(math.radians(a)))
        out.append(at)
    return out


def diagon_tentacle():
    rig = Rig.of(creatures.diagon_tentacle())
    segs = [f"seg_{i}" for i in range(8)]

    upright = tentacle_pose("idle", 0)[0]
    # a lazy sideways curl while it stands; it straightens out as the tentacle bends to strike
    curl = (3.0, 6.0, 8.0, 5.0, 0.0, -6.0, -9.0, -6.0)

    def arc(state, ticks, loop=False):
        """A clip that follows the arc the hit boxes use, one bone per segment."""
        c = Clip(rig, ticks / 20, loop, 60)
        poses = [tentacle_pose(state, u * ticks) for u in c.u]
        for i, b in enumerate(segs):
            rel = np.array([p[0][i] - (p[0][i - 1] if i else 0.0) for p in poses])
            side = np.array([np.clip(1 - np.abs(np.subtract(p[0], upright)).max() / 45, 0, 1) for p in poses])
            c.rot[b] = np.stack([rel, np.zeros_like(rel), side * (curl[i] - (curl[i - 1] if i else 0.0))], 1)
        sink = np.array([p[1] for p in poses])
        c.pos["root"] = np.stack([np.zeros_like(sink), -sink, np.zeros_like(sink)], 1)
        return c

    def wave_out(c, amp, grow, cycles, lag, env=lambda u: 1.0, axis=2):
        """A wave that leaves the base and travels to the tip, growing as it goes."""
        for i, b in enumerate(segs):
            def f(u, i=i):
                v = [0.0, 0.0, 0.0]
                v[axis] = (amp + grow * i) * env(u) * (math.sin(2 * math.pi * (cycles * u - lag * i))
                                                       - math.sin(2 * math.pi * -lag * i))
                return v
            c.fn(b, f)

    def claw(c, pairs):
        c.keys("tip", [(t / 20, (v, 0, 0)) for t, v in pairs])

    idle = arc("idle", 80, True)
    wave_out(idle, 1.0, 0.4, 2, 0.11)
    wave_out(idle, 0.7, 0.3, 1, 0.13, axis=0)
    idle.fn("tip", lambda u: (9 * wave(u, 2, -0.9) - 9 * math.sin(2 * math.pi * -0.9), 0, 6 * wave(u, 1)))

    lead = 0.1
    emerge = arc("emerge", 20)
    wave_out(emerge, 1.0, 0.35, 2, 0.1, env=lambda u: float(smooth((1 - u) / 0.45)))
    claw(emerge, ((0, 40), (7, -30), (12, 26), (16, -10), (20, 0)))

    slam = arc("slam", 27)
    # the strain of holding it back, running out to the claw
    wave_out(slam, 0.15, 0.13, 7, 0.09, env=lambda u: float(smooth((u * 27 - 10) / 6) * smooth((24 - u * 27) / 3)))
    claw(slam, ((0, 0), (6, 14), (18, -26), (24, -42), (25, -30), (26, -20), (27, -44)))

    stuck = arc("stuck", 40)
    for t0, amp in ((0.0, 2.6), (0.75, 1.7), (1.35, 1.2)):
        for i, b in enumerate(segs):
            tremor(stuck, b, t0 + 0.035 * i, t0 + 0.45 + 0.035 * i, amp * (0.2 + 0.07 * i), 5.0, axis=2)
    # the tip lifts and flops twice while it heaves
    for i, b in enumerate(segs[5:]):
        stuck.keys(b, [(0, (0, 0, 0)), (0.55 + 0.05 * i, (0, 0, 0)), (0.8 + 0.05 * i, (-3 - 2 * i, 0, 0)),
                       (1.0 + 0.05 * i, (1.0, 0, 0)), (1.45 + 0.05 * i, (-2 - i, 0, 0)), (1.75, (0, 0, 0)),
                       (2.0, (0, 0, 0))])
    claw(stuck, ((0, -44), (3, -62), (7, -40), (12, -46), (18, -70), (23, -38), (29, -58), (36, -46), (40, -46)))

    rise = arc("rise", 14)
    wave_out(rise, 0.3, 0.2, 1, 0.1, env=lambda u: float(math.sin(math.pi * u)))
    claw(rise, ((0, -46), (2, -46), (6, 30), (10, 18), (12, -20), (14, 0)))

    submerge = arc("submerge", 20)
    wave_out(submerge, 0.8, 0.3, 2, 0.1, env=lambda u: float(math.sin(math.pi * u)))
    claw(submerge, ((0, 0), (6, -28), (12, 30), (20, 10)))

    # death (30 ticks): it goes limp, thrashes once right out to the tip, then shrivels into the floor
    death = Clip(rig, 1.5, False, 60)
    poses = ((0.0, upright, curl),
             (0.18, [4, 8, 12, 18, 28, 40, 54, 66], [0] * 8),
             (0.42, [-22, -36, -48, -56, -52, -36, -12, 18], [10, 17, 22, 22, 14, 2, -12, -26]),
             (0.64, [28, 50, 66, 68, 52, 22, -14, -44], [-14, -23, -30, -28, -18, 2, 24, 42]),
             (0.95, [10, 22, 40, 62, 86, 108, 128, 144], [4, 6, 8, 8, 6, 2, -4, -8]),
             (1.5, [18, 44, 74, 104, 128, 148, 164, 172], [0] * 8))
    for i, b in enumerate(segs):
        ks = []
        for t, bend, sway_ in poses:
            ks.append((min(1.5, t + (0.03 * i if 0.0 < t < 1.5 else 0.0)),
                       (bend[i] - (bend[i - 1] if i else 0), 0, sway_[i] - (sway_[i - 1] if i else 0))))
        death.keys(b, ks)
    claw(death, ((0, 0), (6, -30), (10, 40), (16, -35), (22, 30), (30, 36)))
    death.keys("root", [(0, (0, 0, 0)), (0.9, (0, -4, 0)), (1.2, (0, -34, 0)), (1.5, (0, -140, 0))], "pos")
    death.keys("root", [(0, (1, 1, 1)), (0.8, (1, 1, 1)), (1.2, (0.82, 1.0, 0.82)), (1.5, (0.4, 0.72, 0.4))], "scl")

    return {"idle": idle.spec(), "emerge": emerge.spec(), "slam": slam.spec(lead), "stuck": stuck.spec(lead),
            "rise": rise.spec(lead), "submerge": submerge.spec(lead), "death": death.spec(lead)}


ANIMATIONS = {"vilgax": vilgax, "vilgax_drone": vilgax_drone, "zs_skayr": zs_skayr, "kraab": kraab_clips,
              "null_void_prisoner": null_void_prisoner, "null_guardian": null_guardian, "lepidopterran": lepidopterran,
              "prison_warden": prison_warden, "omnitrix_cow": omnitrix_cow, "forever_knight": forever_knight,
              "techadon": techadon, "mutant_frog": mutant_frog, "mutant_bat": mutant_bat, "sixsix": sixsix,
              "sixsix_missile": sixsix_missile,
              "crystal_shard": crystal_shard, "heart_shrine": heart_shrine, "lucubra": lucubra,
              "esoterica": esoterica, "diagon_tentacle": diagon_tentacle}
