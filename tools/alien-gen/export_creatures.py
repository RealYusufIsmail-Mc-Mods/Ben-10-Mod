"""Bake the boss/mob models and write GeckoLib assets (geo, animations, textures, glow masks).

Writes only geo/entity, animations/entity and textures/entity; alien and Omnitrix assets are not touched.
Usage: python3 export_creatures.py [assets_dir] [id ...]   (no ids: every creature)
"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
ARGS = sys.argv[1:]
sys.argv = sys.argv[:1]  # export.py reads argv[1] at import; this script has its own path handling
import creatures
import kraab as kraab_model
import numpy as np
from export import cycles, kf, loop

_PATHS = [a for a in ARGS if "/" in a]
IDS = [a for a in ARGS if "/" not in a]
ASSETS = Path(_PATHS[0]) if _PATHS else HERE.parents[1] / "common/src/main/resources/assets/bentenmod"


def rot(*pairs):
    return {"rotation": kf(*pairs)}


def pos(*pairs):
    return {"position": kf(*pairs)}


def walk_legs(length, swing):
    return {
        "right_leg": {"rotation": loop(length, swing, axis=0, phase=0.5)},
        "left_leg": {"rotation": loop(length, swing, axis=0, phase=0.0)},
        "right_arm": {"rotation": loop(length, swing * 0.8, axis=0, phase=0.0)},
        "left_arm": {"rotation": loop(length, swing * 0.8, axis=0, phase=0.5)},
    }


def track(length, fn, steps=16):
    """Keyframes sampled from fn(u) -> (x, y, z), with u running 0..1 across the clip."""
    return kf(*[(length * i / steps, tuple(round(float(v), 3) for v in fn(i / steps)))
                for i in range(steps + 1)])


def sw(u, n=1, phase=0.0):
    return float(np.sin(2 * np.pi * (n * u + phase)))


def tentacle_chain(length, n, amp, lag, base=0.0, sway=0.0, steps=16):
    """Rotation tracks for every beard tentacle: each segment follows the one above with a phase lag.

    n is the number of wave cycles across the clip (the clip must loop cleanly), amp the swing of
    the first segment in degrees (later segments swing more), base a constant backward streaming.
    """
    out = {}
    for i, (a, b, c) in enumerate(creatures.vilgax_tentacle_bones()):
        side = np.sign(creatures.VILGAX_TENTACLES[i][0])
        for j, bone in enumerate((a, b, c)):
            k = 1.0 + 0.55 * j
            ph = -(lag * j) + 0.04 * i
            out[bone] = {"rotation": track(length, lambda u, k=k, ph=ph, side=side: (
                base * (0.6 if j else 1.0) + amp * k * sw(u, n, ph), 0.0,
                sway * k * side * sw(u, n, ph + 0.25)), steps)}
    return out


def pose_tentacles(length, keys):
    """Tentacle keyframes from (time, x_degrees) pairs, with a small per-segment lag in angle."""
    out = {}
    for i, chain in enumerate(creatures.vilgax_tentacle_bones()):
        for j, bone in enumerate(chain):
            out[bone] = rot(*[(t, (x * (1.0 + 0.5 * j), 0, 0)) for t, x in keys])
    return out


def vilgax():
    L = 4.0
    idle = {
        "pelvis": {"position": track(L, lambda u: (0, 0.25 * sw(u, 1), 0)),
                   "rotation": track(L, lambda u: (0, 0, 1.2 * sw(u, 1)))},
        "body": {"rotation": track(L, lambda u: (1.5 + 1.0 * sw(u, 1), 0, -1.0 * sw(u, 1)))},
        "head": {"rotation": track(L, lambda u: (2 + 2.0 * sw(u, 1, 0.1), 12 * sw(u, 1) + 4 * sw(u, 2, 0.3), 0))},
        "right_arm": {"rotation": track(L, lambda u: (-2 * sw(u, 1, 0.15), 0, 3 + 1.5 * sw(u, 1)))},
        "left_arm": {"rotation": track(L, lambda u: (-2 * sw(u, 1, 0.15), 0, -3 - 1.5 * sw(u, 1)))},
        "right_forearm": {"rotation": track(L, lambda u: (-10 - 3 * sw(u, 1, 0.3), 0, 0))},
        "left_forearm": {"rotation": track(L, lambda u: (-10 - 3 * sw(u, 1, 0.3), 0, 0))},
    }
    idle.update(tentacle_chain(L, 1, 3.0, 0.1, base=2, sway=1.5))

    def walk_clip(length, stride, shin, arm, lean, bob, sway_deg, tent_base):
        def leg(phase):
            return track(length, lambda u: (stride * sw(u, 1, phase), 0, 0))

        def knee(phase):
            return track(length, lambda u: (shin * max(0.0, sw(u, 1, phase - 0.25)) + 4, 0, 0))

        def swing(phase):
            return track(length, lambda u: (arm * sw(u, 1, phase), 0, 0))

        def elbow(phase):
            return track(length, lambda u: (-14 + 0.0 - 0.7 * arm * max(0.0, -sw(u, 1, phase)), 0, 0))
        clip = {
            "right_leg": {"rotation": leg(0.0)}, "left_leg": {"rotation": leg(0.5)},
            "right_shin": {"rotation": knee(0.0)}, "left_shin": {"rotation": knee(0.5)},
            "right_arm": {"rotation": swing(0.5)}, "left_arm": {"rotation": swing(0.0)},
            "right_forearm": {"rotation": elbow(0.5)}, "left_forearm": {"rotation": elbow(0.0)},
            "pelvis": {"position": track(length, lambda u: (0.7 * sw(u, 1), bob * 0.4 * sw(u, 2, 0.25), 0)),
                       "rotation": track(length, lambda u: (0, sway_deg * 1.6 * sw(u, 1, 0.25), sway_deg * sw(u, 1)))},
            "body": {"position": track(length, lambda u: (0, bob * sw(u, 2, 0.25), 0)),
                     "rotation": track(length, lambda u: (lean, -sway_deg * 1.4 * sw(u, 1, 0.25), -sway_deg * 0.6 * sw(u, 1)))},
            "head": {"rotation": track(length, lambda u: (-lean * 0.5 + 1.5 * sw(u, 2, 0.1), sway_deg * 0.8 * sw(u, 1, 0.25), 0))},
        }
        clip.update(tentacle_chain(length, 2, 4.0 + lean * 0.3, 0.12, base=tent_base, sway=1.5))
        return clip
    # Cycle lengths: two steps of 2*1.31*sin(stride) blocks at the measured speeds (0.17 blocks/tick
    # in phase one, 0.24 with phase two's Speed), so the feet do not slide at those speeds.
    walk = walk_clip(0.86, 34, 36, 24, 6, 0.9, 2.5, 4)
    run = walk_clip(0.84, 50, 52, 44, 16, 1.5, 3.0, 22)

    # Attacks: wind-up (anticipation) -> strike -> recovery. Timings match VilgaxEntity.
    z3 = (0, 0, 0)
    melee_tent = pose_tentacles(1.2, ((0, 0), (0.3, 6), (0.5, 12), (0.6, -14), (0.75, -4), (1.2, 0)))
    melee = {  # overhead right-fist smash: wind-up 0.5 s, strike 0.1 s, recovery 0.6 s
        "pelvis": {"position": kf((0, z3), (0.18, (0, -1.4, 0)), (0.5, (0, -1.0, 0)), (0.6, (0, -2.0, 0)),
                                  (0.75, (0, -1.6, 0)), (1.2, z3)),
                   "rotation": rot((0, z3), (0.5, (0, -10, 0)), (0.6, (0, 12, 0)), (0.75, (0, 10, 0)), (1.2, z3))},
        "body": rot((0, z3), (0.18, (3, -4, 0)), (0.46, (-12, -26, 0)), (0.5, (-13, -28, 0)),
                    (0.6, (22, 20, 0)), (0.75, (20, 18, 0)), (1.2, z3)),
        "head": rot((0, z3), (0.46, (-10, -8, 0)), (0.5, (-10, -8, 0)), (0.6, (16, 8, 0)), (0.75, (14, 6, 0)), (1.2, z3)),
        "right_arm": rot((0, z3), (0.18, (-35, 0, -4)), (0.46, (-168, 0, -12)), (0.5, (-170, 0, -12)),
                         (0.6, (18, 0, 0)), (0.75, (14, 0, 0)), (1.2, z3)),
        "right_forearm": rot((0, z3), (0.46, (-55, 0, 0)), (0.5, (-55, 0, 0)), (0.6, (-4, 0, 0)), (1.2, z3)),
        "left_arm": rot((0, z3), (0.46, (-40, 0, 14)), (0.5, (-40, 0, 14)), (0.6, (-10, 0, 4)), (1.2, z3)),
        "left_forearm": rot((0, z3), (0.46, (-50, 0, 0)), (0.6, (-20, 0, 0)), (1.2, z3)),
        "right_leg": rot((0, z3), (0.5, (-6, 0, 0)), (0.6, (-18, 0, 0)), (0.75, (-16, 0, 0)), (1.2, z3)),
        "left_leg": rot((0, z3), (0.5, (14, 0, 0)), (0.6, (10, 0, 0)), (1.2, z3)),
        "right_shin": rot((0, z3), (0.5, (8, 0, 0)), (0.6, (18, 0, 0)), (1.2, z3)),
        "left_shin": rot((0, z3), (0.5, (14, 0, 0)), (0.6, (10, 0, 0)), (1.2, z3)),
    }
    melee.update(melee_tent)
    slam_tent = pose_tentacles(1.6, ((0, 0), (0.5, 8), (0.8, 14), (0.9, -18), (1.1, -5), (1.6, 0)))
    slam = {  # ground slam: crouch and raise both fists (0.8 s), smash down, recover
        "pelvis": {"position": kf((0, z3), (0.5, (0, -2.6, 0)), (0.8, (0, -3.2, 0)), (0.9, (0, -1.4, 0)),
                                  (1.05, (0, -2.0, 0)), (1.6, z3))},
        "body": rot((0, z3), (0.5, (-8, 0, 0)), (0.78, (-16, 0, 0)), (0.9, (28, 0, 0)), (1.05, (24, 0, 0)), (1.6, z3)),
        "head": rot((0, z3), (0.5, (-14, 0, 0)), (0.78, (-18, 0, 0)), (0.9, (18, 0, 0)), (1.05, (14, 0, 0)), (1.6, z3)),
        "right_arm": rot((0, z3), (0.5, (-120, 0, 8)), (0.78, (-172, 0, 14)), (0.9, (12, 0, 4)), (1.05, (10, 0, 4)), (1.6, z3)),
        "left_arm": rot((0, z3), (0.5, (-120, 0, -8)), (0.78, (-172, 0, -14)), (0.9, (12, 0, -4)), (1.05, (10, 0, -4)), (1.6, z3)),
        "right_forearm": rot((0, z3), (0.78, (-35, 0, 0)), (0.9, (-4, 0, 0)), (1.6, z3)),
        "left_forearm": rot((0, z3), (0.78, (-35, 0, 0)), (0.9, (-4, 0, 0)), (1.6, z3)),
        "right_leg": rot((0, z3), (0.78, (-30, 0, 0)), (0.9, (-34, 0, 0)), (1.05, (-30, 0, 0)), (1.6, z3)),
        "left_leg": rot((0, z3), (0.78, (-30, 0, 0)), (0.9, (-34, 0, 0)), (1.05, (-30, 0, 0)), (1.6, z3)),
        "right_shin": rot((0, z3), (0.78, (44, 0, 0)), (0.9, (48, 0, 0)), (1.05, (44, 0, 0)), (1.6, z3)),
        "left_shin": rot((0, z3), (0.78, (44, 0, 0)), (0.9, (48, 0, 0)), (1.05, (44, 0, 0)), (1.6, z3)),
    }
    slam.update(slam_tent)
    summon_tent = pose_tentacles(1.5, ((0, 0), (0.5, -10), (1.1, 12), (1.5, 0)))
    summon = {  # both arms raised, head back, a rumble in the body; drones appear at 0.7 s
        "right_arm": rot((0, z3), (0.5, (-165, 0, 18)), (1.1, (-165, 0, 18)), (1.5, z3)),
        "left_arm": rot((0, z3), (0.5, (-165, 0, -18)), (1.1, (-165, 0, -18)), (1.5, z3)),
        "right_forearm": rot((0, z3), (0.5, (-20, 0, 0)), (1.1, (-20, 0, 0)), (1.5, z3)),
        "left_forearm": rot((0, z3), (0.5, (-20, 0, 0)), (1.1, (-20, 0, 0)), (1.5, z3)),
        "head": rot((0, z3), (0.5, (-25, 0, 0)), (1.1, (-25, 0, 0)), (1.5, z3)),
        "body": rot((0, z3), (0.5, (-8, 0, 0)), (1.1, (-8, 0, 0)), (1.5, z3)),
        "pelvis": {"position": kf((0, z3), (0.5, (0, 1.5, 0)), (0.7, (0, 1.0, 0)), (0.9, (0, 1.6, 0)),
                                  (1.1, (0, 1.0, 0)), (1.5, z3))},
    }
    summon.update(summon_tent)
    hurt = {  # flinch: head snaps back, beard flares (separate controller, head and beard only)
        "head": rot((0, z3), (0.08, (-16, 6, 0)), (0.4, z3)),
        "body": rot((0, z3), (0.08, (-5, 0, 0)), (0.4, z3)),
    }
    hurt.update(pose_tentacles(0.4, ((0, 0), (0.08, 22), (0.4, 0))))
    return {"idle": (L, True, idle), "walk": (0.86, True, walk), "run": (0.84, True, run),
            "melee": (1.2, False, melee), "slam": (1.6, False, slam), "summon": (1.5, False, summon),
            "hurt": (0.4, False, hurt)}


def vilgax_drone():
    z3 = (0, 0, 0)

    def fins(*pairs):  # (time, right fin z); the left fin mirrors it
        return ({"rotation": kf(*[(t, (0, 0, a)) for t, a in pairs])},
                {"rotation": kf(*[(t, (0, 0, -a)) for t, a in pairs])})

    L = 2.0
    idle = {
        "body": {"position": track(L, lambda u: (0, 0.5 * sw(u, 1), 0)),
                 "rotation": track(L, lambda u: (1.5 * sw(u, 1, 0.2), 0, 2.0 * sw(u, 1, 0.1)))},
        "right_fin": {"rotation": loop(L, 6, axis=2)},
        "left_fin": {"rotation": loop(L, -6, axis=2)},
        "antenna": {"rotation": track(L, lambda u: (6 * sw(u, 1, 0.2), 0, 4 * sw(u, 1, 0.45)))},
    }
    F = 0.8
    fly = {  # hovers nose-down, fins buzzing, the antenna streaming and swaying a beat behind
        "body": {"position": track(F, lambda u: (0, 0.35 * sw(u, 2), 0)),
                 "rotation": track(F, lambda u: (12, 0, 3.0 * sw(u, 1, 0.25)))},
        "right_fin": {"rotation": track(F, lambda u: (0, 0, 22 * sw(u, 4)))},
        "left_fin": {"rotation": track(F, lambda u: (0, 0, -22 * sw(u, 4)))},
        "antenna": {"rotation": track(F, lambda u: (-18 - 8 * sw(u, 2, 0.3), 0, 5 * sw(u, 1, 0.5)))},
    }

    def lunge(length, back, ram, kick, flare, hop, tremble):
        """Wind-up 0.4 s (coil back, fins flaring), strike at 0.4 s (ram forward), recovery."""
        rf, lf = fins((0, 0), (0.38, flare), (0.45, -flare * 0.25), (length, 0))
        return {
            "body": {"rotation": kf((0, z3), (0.1, (back * 0.4, 0, tremble)), (0.2, (back * 0.7, 0, -tremble)),
                                    (0.3, (back * 0.9, 0, tremble)), (0.38, (back, 0, 0)), (0.45, (ram, 0, 0)),
                                    (0.6, (ram * 0.45, 0, 0)), (length, z3)),
                     "position": kf((0, z3), (0.38, (0, hop, kick)), (0.45, (0, -hop * 0.6, -kick * 1.8)),
                                    (0.6, (0, 0, -kick * 0.6)), (length, z3))},
            "right_fin": rf, "left_fin": lf,
            "antenna": rot((0, z3), (0.38, (back * 1.2, 0, 0)), (0.45, (ram * 1.1, 0, 0)), (0.6, (-8, 0, 0)),
                           (length, z3)),
        }
    strike = lunge(0.8, -22, 30, 1.0, 32, 0.2, 2)
    dash = lunge(0.9, -36, 42, 1.6, 40, 0.6, 3)
    return {"idle": (L, True, idle), "fly": (F, True, fly), "strike": (0.8, False, strike),
            "dash": (0.9, False, dash)}


def zs_skayr():
    z3 = (0, 0, 0)
    L = 4.0
    idle = {
        "body": {"position": track(L, lambda u: (0, 1.0 * sw(u, 1), 0))},
        "tail": {"rotation": loop(L, 6, axis=2)},
        "right_arm": {"rotation": loop(L, 7, axis=2, phase=0.1)},
        "left_arm": {"rotation": loop(L, -7, axis=2, phase=0.1)},
        "head": {"rotation": loop(L, 4, axis=1)},
        "chains": {"rotation": loop(L, 5, axis=0, phase=0.3)},
        "cloak": {"rotation": track(L, lambda u: (4 * sw(u, 1, 0.2), 0, 3 * sw(u, 1, 0.5)))},
        "shawl": {"rotation": track(L, lambda u: (3 * sw(u, 1, 0.4), 0, 0))},
    }
    F = 2.0
    fly = {
        "body": {"position": track(F, lambda u: (0, 1.2 * sw(u, 1), 0)),
                 "rotation": kf((0, (14, 0, 0)), (F, (14, 0, 0)))},
        "tail": {"rotation": track(F, lambda u: (12 + 6 * sw(u, 1, 0.25), 0, 0))},
        "right_arm": {"rotation": track(F, lambda u: (14 + 8 * sw(u, 1, 0.5), 0, 4))},
        "left_arm": {"rotation": track(F, lambda u: (14 + 8 * sw(u, 1, 0.5), 0, -4))},
        "chains": {"rotation": track(F, lambda u: (18 + 8 * sw(u, 1, 0.1), 0, 0))},
        "cloak": {"rotation": track(F, lambda u: (24 + 7 * sw(u, 2, 0.3), 0, 3 * sw(u, 1)))},
        "shawl": {"rotation": track(F, lambda u: (12 + 4 * sw(u, 2, 0.2), 0, 0))},
    }
    # Shadow bolt: wind-up 0.6 s (arms rise and draw back, the cloak gathers), strike at 0.6 s, recovery.
    bolt = {
        "right_arm": rot((0, z3), (0.3, (-70, 0, 6)), (0.55, (-104, 0, 10)), (0.6, (-96, 0, 4)), (0.8, (-40, 0, 2)), (1.0, z3)),
        "left_arm": rot((0, z3), (0.3, (-70, 0, -6)), (0.55, (-104, 0, -10)), (0.6, (-96, 0, -4)), (0.8, (-40, 0, -2)), (1.0, z3)),
        "body": {"rotation": kf((0, z3), (0.3, (-10, 0, 0)), (0.55, (-16, 0, 0)), (0.6, (12, 0, 0)), (0.8, (4, 0, 0)), (1.0, z3)),
                 "position": kf((0, z3), (0.55, (0, 1.2, 0)), (0.6, (0, 0.4, 0)), (1.0, z3))},
        "head": rot((0, z3), (0.55, (-14, 0, 0)), (0.6, (8, 0, 0)), (1.0, z3)),
        "tail": rot((0, z3), (0.55, (-8, 0, 0)), (0.6, (14, 0, 0)), (1.0, z3)),
        "cloak": rot((0, z3), (0.3, (-8, 0, 0)), (0.55, (-14, 0, 0)), (0.6, (30, 0, 0)), (0.8, (12, 0, 0)), (1.0, z3)),
        "shawl": rot((0, z3), (0.55, (-8, 0, 0)), (0.6, (16, 0, 0)), (0.8, (6, 0, 0)), (1.0, z3)),
        "chains": rot((0, z3), (0.55, (-20, 0, 0)), (0.6, (25, 0, 0)), (0.8, (8, 0, 0)), (1.0, z3)),
    }
    # Summon: wind-up 0.7 s (both arms rise, the body lifts), pulse at 0.7 s (prisoners appear), hold, lower.
    summon = {
        "right_arm": rot((0, z3), (0.7, (-150, 0, 20)), (1.1, (-150, 0, 20)), (1.5, z3)),
        "left_arm": rot((0, z3), (0.7, (-150, 0, -20)), (1.1, (-150, 0, -20)), (1.5, z3)),
        "head": rot((0, z3), (0.7, (-22, 0, 0)), (1.1, (-22, 0, 0)), (1.5, z3)),
        "body": {"position": kf((0, z3), (0.6, (0, 4, 0)), (0.7, (0, 5.2, 0)), (1.0, (0, 4.4, 0)), (1.1, (0, 4, 0)), (1.5, z3)),
                 "rotation": kf((0, z3), (0.5, (-6, 0, 0)), (0.7, (-10, 0, 0)), (1.1, (-4, 0, 0)), (1.5, z3))},
        "tail": rot((0, z3), (0.5, (0, 0, 10)), (1.0, (0, 0, -10)), (1.5, z3)),
        "chains": rot((0, z3), (0.7, (-25, 0, 0)), (1.1, (25, 0, 0)), (1.5, z3)),
        "cloak": rot((0, z3), (0.5, (-10, 0, 0)), (0.7, (35, 0, 0)), (1.1, (20, 0, 0)), (1.5, z3)),
        "shawl": rot((0, z3), (0.5, (-6, 0, 0)), (0.7, (18, 0, 0)), (1.1, (10, 0, 0)), (1.5, z3)),
    }
    return {"idle": (L, True, idle), "fly": (F, True, fly), "bolt": (1.0, False, bolt),
            "summon": (1.5, False, summon)}


def V(a, b=0.0, c=0.0):
    """A rotation written in vanilla model-space degrees, as the file wants it (see kraab.py)."""
    return (a, -b if b else 0.0, -c if c else 0.0)


def kraab():
    z3 = (0, 0, 0)

    def vr(*pairs):
        return {"rotation": kf(*[(t, V(*v)) for t, v in pairs])}

    L = 3.0
    idle = {
        "body1": {"position": track(L, lambda u: (0, 0.15 * sw(u, 1), 0))},
        "body3": {"rotation": track(L, lambda u: V(1.2 * sw(u, 1), 0, 0.8 * sw(u, 1, 0.25)))},
        "body4": {"rotation": track(L, lambda u: V(1.5 * sw(u, 1, 0.1)))},
        "head1": {"rotation": track(L, lambda u: V(0, 8 * sw(u, 1, 0.3) + 3 * sw(u, 2)))},
        "mouth": {"position": track(L, lambda u: (0, 0.15 * sw(u, 3), 0))},
        "leftArm1": {"rotation": track(L, lambda u: V(2 * sw(u, 1, 0.1), 0, 2.5 * sw(u, 1, 0.2)))},
        "claw1": {"rotation": track(L, lambda u: V(0, -4 * sw(u, 2, 0.1)))},
        "claw2": {"rotation": track(L, lambda u: V(0, 4 * sw(u, 2, 0.1)))},
        "rightArm1": {"rotation": track(L, lambda u: V(0, 0, 2.5 * sw(u, 1, 0.4)))},
        "rightArm2": {"rotation": track(L, lambda u: V(0, 0, 2.5 * sw(u, 1, 0.55)))},
        "rightFinger1": {"rotation": track(L, lambda u: V(7 * sw(u, 3, 0.0)))},
        "rightFinger2": {"rotation": track(L, lambda u: V(7 * sw(u, 3, 0.33)))},
        "rightFinger3": {"rotation": track(L, lambda u: V(7 * sw(u, 3, 0.66)))},
        "upperLeg1": {"rotation": track(L, lambda u: V(0, 3 * sw(u, 1, 0.1)))},
        "upperLeg3": {"rotation": track(L, lambda u: V(0, -3 * sw(u, 1, 0.1)))},
    }
    # Scuttle: diagonal pairs (legs 1 and 3, then 2 and 4) swing and lift. A leg's sweep is its yaw,
    # mirrored between the two sides, and the lift is a pitch on the leg that is stepping forward.
    W = 0.3
    A = 28.0
    walk = {
        "body1": {"position": track(W, lambda u: (0, 0.3 * sw(u, 2, 0.25), 0))},
        "body3": {"rotation": track(W, lambda u: V(3.0, 0, 2.5 * sw(u, 1)))},
        "body4": {"rotation": track(W, lambda u: V(1.5 * sw(u, 2, 0.5)))},
        "head1": {"rotation": track(W, lambda u: V(0, 6 * sw(u, 1, 0.25)))},
        "mouth": {"position": track(W, lambda u: (0, 0.2 * sw(u, 2), 0))},
        "leftArm1": {"rotation": track(W, lambda u: V(5 * sw(u, 2, 0.1), 0, 3 * sw(u, 1)))},
        "leftArm2": {"rotation": track(W, lambda u: V(4 * sw(u, 2, 0.35)))},
        "claw1": {"rotation": track(W, lambda u: V(0, -3 * sw(u, 2, 0.2)))},
        "claw2": {"rotation": track(W, lambda u: V(0, 3 * sw(u, 2, 0.2)))},
        "rightArm1": {"rotation": track(W, lambda u: V(-4 * sw(u, 2, 0.1), 0, 3 * sw(u, 1, 0.5)))},
        "rightFinger1": {"rotation": track(W, lambda u: V(10 * sw(u, 2)))},
        "rightFinger2": {"rotation": track(W, lambda u: V(10 * sw(u, 2, 0.33)))},
        "rightFinger3": {"rotation": track(W, lambda u: V(10 * sw(u, 2, 0.66)))},
    }
    for leg, lower, side, phase in (("upperLeg1", "lowerLeg1", 1, 0.0), ("upperLeg2", "lowerLeg2", -1, 0.5),
                                     ("upperLeg3", "lowerLeg3", -1, 0.0), ("upperLeg4", "lowerLeg4", 1, 0.5)):
        walk[leg] = {"rotation": track(W, lambda u, side=side, phase=phase: V(
            -16 * max(0.0, sw(u, 1, phase + 0.25)), side * A * sw(u, 1, phase)))}
        walk[lower] = {"rotation": track(W, lambda u, phase=phase: V(12 * max(0.0, sw(u, 1, phase + 0.25))))}

    # Claw swing: wind-up 0.4 s (arm cocked back and out, claws spread, body coiling), snap at 0.4 s, recovery.
    claw = {
        "body1": {"position": kf((0, z3), (0.38, (0, -0.8, 0)), (0.45, (0, -1.2, 0)), (0.6, (0, -0.5, 0)), (1.0, z3))},
        "body3": vr((0, z3), (0.2, (6, -8, 0)), (0.38, (10, -14, 0)), (0.45, (-14, 12, 0)), (0.6, (-10, 10, 0)), (1.0, z3)),
        "body4": vr((0, z3), (0.38, (-6, 0, 0)), (0.45, (8, 0, 0)), (1.0, z3)),
        "neck": vr((0, z3), (0.38, (-10, 0, 0)), (0.45, (10, 0, 0)), (1.0, z3)),
        "leftArm1": vr((0, z3), (0.2, (30, 0, -12)), (0.38, (48, 0, -18)), (0.45, (-55, 0, 14)), (0.6, (-45, 0, 12)), (1.0, z3)),
        "leftArm2": vr((0, z3), (0.38, (-10, 0, 0)), (0.45, (14, 0, 0)), (1.0, z3)),
        "claw1": vr((0, z3), (0.2, (0, -18, 0)), (0.38, (0, -35, 0)), (0.45, (0, 30, 0)), (0.6, (0, 22, 0)), (1.0, z3)),
        "claw2": vr((0, z3), (0.2, (0, 18, 0)), (0.38, (0, 35, 0)), (0.45, (0, -30, 0)), (0.6, (0, -22, 0)), (1.0, z3)),
        "rightArm1": vr((0, z3), (0.38, (-20, 0, 10)), (0.45, (10, 0, -6)), (1.0, z3)),
        "rightFinger1": vr((0, z3), (0.38, (0, 0, 14)), (0.45, (0, 0, -10)), (1.0, z3)),
        "rightFinger2": vr((0, z3), (0.38, (0, 0, -14)), (0.45, (0, 0, 10)), (1.0, z3)),
    }
    for leg in ("upperLeg1", "upperLeg2", "upperLeg3", "upperLeg4"):
        claw[leg] = vr((0, z3), (0.38, (-6, 0, 0)), (0.45, (-9, 0, 0)), (1.0, z3))

    # Bolt: wind-up 0.7 s (rise on the legs, claw raised and spread wider and wider with a tremble),
    # release at 0.7 s (claws snap shut, body kicks), recovery.
    shoot = {
        "body1": {"position": kf((0, z3), (0.65, (0, 0.6, 0)), (0.72, (0, -0.8, 0)), (0.9, (0, -0.2, 0)), (1.2, z3))},
        "body3": vr((0, z3), (0.35, (8, 0, 0)), (0.65, (14, 0, 0)), (0.72, (-10, 0, 0)), (0.9, (-4, 0, 0)), (1.2, z3)),
        "neck": vr((0, z3), (0.65, (-12, 0, 0)), (0.72, (6, 0, 0)), (1.2, z3)),
        "mouth": {"position": kf((0, z3), (0.45, (0, 0.4, 0)), (0.5, z3), (0.55, (0, 0.4, 0)), (0.6, z3),
                                 (0.65, (0, 0.4, 0)), (0.7, z3), (1.2, z3))},
        "leftArm1": vr((0, z3), (0.35, (-35, 0, -20)), (0.65, (-55, 0, -30)), (0.72, (-45, 0, -22)), (1.2, z3)),
        "leftArm2": vr((0, z3), (0.65, (-15, 0, 0)), (0.72, (-8, 0, 0)), (1.2, z3)),
        "claw1": vr((0, z3), (0.2, (0, -15, 0)), (0.35, (0, -25, 0)), (0.5, (0, -30, 0)), (0.65, (0, -45, 0)),
                    (0.7, (0, -50, 0)), (0.75, (0, 25, 0)), (0.9, (0, 10, 0)), (1.2, z3)),
        "claw2": vr((0, z3), (0.2, (0, 15, 0)), (0.35, (0, 25, 0)), (0.5, (0, 30, 0)), (0.65, (0, 45, 0)),
                    (0.7, (0, 50, 0)), (0.75, (0, -25, 0)), (0.9, (0, -10, 0)), (1.2, z3)),
        "rightArm1": vr((0, z3), (0.65, (-15, 0, 12)), (0.72, (6, 0, -4)), (1.2, z3)),
    }
    for leg in ("upperLeg1", "upperLeg2", "upperLeg3", "upperLeg4"):
        shoot[leg] = vr((0, z3), (0.65, (-8, 0, 0)), (0.72, (-4, 0, 0)), (1.2, z3))

    hurt = {  # flinch: body rocks back, the claws flick open (separate controller)
        "body3": vr((0, z3), (0.08, (-10, 0, 5)), (0.4, z3)),
        "neck": vr((0, z3), (0.08, (-12, 0, 0)), (0.4, z3)),
        "claw1": vr((0, z3), (0.08, (0, -20, 0)), (0.4, z3)),
        "claw2": vr((0, z3), (0.08, (0, 20, 0)), (0.4, z3)),
        "leftArm1": vr((0, z3), (0.08, (0, 0, -8)), (0.4, z3)),
    }
    return {"idle": (L, True, idle), "walk": (W, True, walk), "claw": (1.0, False, claw),
            "shoot": (1.2, False, shoot), "hurt": (0.4, False, hurt)}


def null_void_prisoner():
    idle = {
        "body": {"position": loop(2.4, 0.25, axis=1), "rotation": loop(2.4, 2, axis=0)},
        "right_arm": {"rotation": loop(2.4, 4, axis=0)},
        "left_arm": {"rotation": loop(2.4, 4, axis=0, phase=0.5)},
        "head": {"rotation": loop(2.4, 8, axis=1)},
    }
    walk = walk_legs(0.8, 32)
    walk["body"] = {"position": loop(0.4, 0.4, axis=1, steps=4), "rotation": loop(0.8, 5, axis=2)}
    attack = {
        "right_arm": rot((0, (0, 0, 0)), (0.12, (-100, 0, 0)), (0.26, (-10, 0, -20)), (0.5, (0, 0, 0))),
        "left_arm": rot((0, (0, 0, 0)), (0.22, (-100, 0, 0)), (0.36, (-10, 0, 20)), (0.5, (0, 0, 0))),
        "body": rot((0, (0, 0, 0)), (0.12, (12, 0, 0)), (0.5, (0, 0, 0))),
        "head": rot((0, (0, 0, 0)), (0.12, (-12, 0, 0)), (0.5, (0, 0, 0))),
    }
    return {"idle": (2.4, True, idle), "walk": (0.8, True, walk), "attack": (0.5, False, attack)}


def null_guardian():
    spots = 12

    def sway(length, amp):
        return {f"tentacle_{i}": {"rotation": loop(length, amp, axis=i % 2 * 2, phase=(i % 4) / 4)}
                for i in range(spots)}

    idle = {"body": {"position": loop(3.2, 1.2, axis=1),
                     "scale": kf((0, (1, 1, 1)), (1.6, (1.03, 0.97, 1.03)), (3.2, (1, 1, 1)))}, **sway(3.2, 7)}
    fly = {"body": {"position": loop(1.2, 1.6, axis=1), "rotation": kf((0, (10, 0, 0)), (1.2, (10, 0, 0))),
                    "scale": kf((0, (1, 1, 1)), (0.3, (1.07, 0.9, 1.07)), (0.7, (0.97, 1.05, 0.97)), (1.2, (1, 1, 1)))}}
    for i in range(spots):  # tentacles stream out behind the bell and ripple
        fly[f"tentacle_{i}"] = {"rotation": kf(*[
            (1.2 * k / 8, (14 + 9 * np.sin(2 * np.pi * (k / 8 + (i % 4) / 4)), 0,
                           6 * np.sin(2 * np.pi * (k / 8 + (i % 3) / 3))))
            for k in range(9)])}
    attack = {"body": {**rot((0, (0, 0, 0)), (0.12, (-8, 0, 0)), (0.28, (18, 0, 0)), (0.5, (0, 0, 0))),
                       "scale": kf((0, (1, 1, 1)), (0.28, (1.1, 0.94, 1.1)), (0.5, (1, 1, 1)))}}
    for i in range(spots):  # tractor beam: every tentacle flares forward
        attack[f"tentacle_{i}"] = rot((0, (0, 0, 0)), (0.12, (10, 0, 0)), (0.28, (-62, 0, 0)), (0.5, (0, 0, 0)))
    return {"idle": (3.2, True, idle), "fly": (1.2, True, fly), "attack": (0.5, False, attack)}


def lepidopterran():
    idle = {
        "body": {"position": loop(1.6, 0.35, axis=1)},
        "right_wing": {"rotation": cycles(1.6, 3, 14, axis=1)},
        "left_wing": {"rotation": cycles(1.6, 3, -14, axis=1)},
        "tail": {"rotation": loop(1.6, 6, axis=1)},
        "head": {"rotation": loop(1.6, 5, axis=1)},
        "right_arm": {"rotation": loop(1.6, 5, axis=0)},
        "left_arm": {"rotation": loop(1.6, 5, axis=0, phase=0.5)},
    }
    fly = {
        "body": {"position": loop(0.4, 0.4, axis=1, steps=4), "rotation": kf((0, (16, 0, 0)), (0.4, (16, 0, 0)))},
        "right_wing": {"rotation": cycles(0.4, 3, 40, axis=1)},
        "left_wing": {"rotation": cycles(0.4, 3, -40, axis=1)},
        "tail": {"rotation": loop(0.4, 9, axis=0, steps=4)},
        "right_leg": {"rotation": kf((0, (50, 0, 0)), (0.4, (50, 0, 0)))},
        "left_leg": {"rotation": kf((0, (50, 0, 0)), (0.4, (50, 0, 0)))},
        "right_arm": {"rotation": kf((0, (-30, 0, 0)), (0.4, (-30, 0, 0)))},
        "left_arm": {"rotation": kf((0, (-30, 0, 0)), (0.4, (-30, 0, 0)))},
    }
    attack = {  # dive at the target, then rear back and spit
        "body": rot((0, (0, 0, 0)), (0.18, (58, 0, 0)), (0.34, (-14, 0, 0)), (0.5, (0, 0, 0))),
        "head": rot((0, (0, 0, 0)), (0.18, (-10, 0, 0)), (0.34, (-26, 0, 0)), (0.5, (0, 0, 0))),
        "tail": rot((0, (0, 0, 0)), (0.18, (-35, 0, 0)), (0.34, (30, 0, 0)), (0.5, (0, 0, 0))),
        "right_wing": {"rotation": cycles(0.5, 4, 40, axis=1)},
        "left_wing": {"rotation": cycles(0.5, 4, -40, axis=1)},
    }
    return {"idle": (1.6, True, idle), "fly": (0.4, True, fly), "attack": (0.5, False, attack)}


def prison_warden():
    idle = {
        "body": {"position": loop(6.0, 0.3, axis=1)},
        "right_arm": {"rotation": loop(6.0, 2.5, axis=2)},
        "left_arm": {"rotation": loop(6.0, -2.5, axis=2)},
        "head": {"rotation": loop(6.0, 4, axis=1)},
    }
    walk = walk_legs(1.1, 22)
    walk["body"] = {"position": cycles(1.1, 2, 0.5, axis=1), "rotation": loop(1.1, 2.5, axis=2)}
    walk["head"] = {"rotation": loop(1.1, 2, axis=1)}
    attack = {  # overhead baton strike
        "right_arm": rot((0, (0, 0, 0)), (0.15, (-135, 0, 0)), (0.28, (-20, 0, 0)), (0.5, (0, 0, 0))),
        "left_arm": rot((0, (0, 0, 0)), (0.15, (-25, 0, 0)), (0.5, (0, 0, 0))),
        "body": rot((0, (0, 0, 0)), (0.15, (-8, 0, 0)), (0.28, (14, 0, 0)), (0.5, (0, 0, 0))),
        "head": rot((0, (0, 0, 0)), (0.15, (-8, 0, 0)), (0.28, (10, 0, 0)), (0.5, (0, 0, 0))),
    }
    summon = {  # raises the baton, slams it down to call guards; a rumble in the body
        "right_arm": rot((0, (0, 0, 0)), (0.5, (-160, 0, 8)), (1.0, (-160, 0, 8)), (1.15, (-10, 0, 0)), (1.5, (0, 0, 0))),
        "left_arm": rot((0, (0, 0, 0)), (0.5, (-120, 0, -12)), (1.0, (-120, 0, -12)), (1.5, (0, 0, 0))),
        "head": rot((0, (0, 0, 0)), (0.5, (-22, 0, 0)), (1.0, (-22, 0, 0)), (1.15, (12, 0, 0)), (1.5, (0, 0, 0))),
        "body": rot((0, (0, 0, 0)), (0.5, (-6, 0, 0)), (1.0, (-6, 0, 0)), (1.15, (10, 0, 0)), (1.5, (0, 0, 0))),
    }
    return {"idle": (6.0, True, idle), "walk": (1.1, True, walk), "attack": (0.5, False, attack),
            "summon": (1.5, False, summon)}


def omnitrix_cow():
    idle = {
        "body": {"position": loop(4.0, 0.15, axis=1)},
        "head": {"rotation": loop(4.0, 3.0, axis=1)},
        "tail": {"rotation": loop(2.0, 7.0, axis=2)},
    }
    swing = 24
    walk = {
        "right_front_leg": {"rotation": loop(1.0, swing, axis=0, phase=0.0)},
        "left_front_leg": {"rotation": loop(1.0, swing, axis=0, phase=0.5)},
        "right_hind_leg": {"rotation": loop(1.0, swing, axis=0, phase=0.5)},
        "left_hind_leg": {"rotation": loop(1.0, swing, axis=0, phase=0.0)},
        "body": {"position": cycles(1.0, 2, 0.25, axis=1), "rotation": loop(1.0, 1.5, axis=2)},
        "head": {"rotation": loop(1.0, 3.0, axis=0, phase=0.25)},
        "tail": {"rotation": loop(1.0, 10.0, axis=2)},
    }
    # lowers the head to the grass, chews with small head bobs, then lifts it again
    graze = {
        "head": rot((0, (0, 0, 0)), (0.6, (62, 0, 0)), (0.9, (66, 0, 0)), (1.2, (62, 0, 0)),
                    (1.5, (66, 0, 0)), (1.8, (62, 0, 0)), (2.1, (66, 0, 0)), (2.4, (62, 0, 0)),
                    (3.0, (0, 0, 0))),
        "body": rot((0, (0, 0, 0)), (0.6, (4, 0, 0)), (2.4, (4, 0, 0)), (3.0, (0, 0, 0))),
        "tail": {"rotation": loop(3.0, 8.0, axis=2, steps=6)},
    }
    return {"idle": (4.0, True, idle), "walk": (1.0, True, walk), "graze": (3.0, False, graze)}


ANIMATIONS = {"kraab": kraab, "vilgax": vilgax, "vilgax_drone": vilgax_drone, "zs_skayr": zs_skayr,
              "null_void_prisoner": null_void_prisoner, "null_guardian": null_guardian,
              "lepidopterran": lepidopterran, "prison_warden": prison_warden,
              "omnitrix_cow": omnitrix_cow}


def anim_json(name, spec):
    anims = {}
    for an, (length, looping, bones) in spec.items():
        entry = {"animation_length": length, "bones": bones}
        if looping:
            entry = {"loop": True, **entry}
        anims[f"animation.{name}.{an}"] = entry
    return {"format_version": "1.8.0", "animations": anims}


def main():
    geo, anim, tex = ASSETS / "geo/entity", ASSETS / "animations/entity", ASSETS / "textures/entity"
    for d in (geo, anim, tex):
        d.mkdir(parents=True, exist_ok=True)
    for name, fn in creatures.CREATURES.items():
        if IDS and name not in IDS:
            continue
        m = fn()
        m.bake()
        m.save_geo(geo / f"{name}.geo.json")
        glowing = m.save_textures(tex / f"{name}.png", tex / f"{name}_glowmask.png")
        (anim / f"{name}.animation.json").write_text(json.dumps(anim_json(name, ANIMATIONS[name]()), indent="\t"))
        top = max(c.hi[1] for c in m.cubes)
        print(f"{name:20s} {len(m.cubes):3d} cubes  {m.tex_w}x{m.tex_h}  height={top:.1f}px  glow={glowing}")
    if not IDS or "kraab" in IDS:  # the Kraab keeps its hand-drawn texture, so only geo and clips are written
        kraab_model.save_geo(geo / "kraab.geo.json")
        (anim / "kraab.animation.json").write_text(json.dumps(anim_json("kraab", ANIMATIONS["kraab"]()), indent="\t"))
        print(f"{'kraab':20s} {len(kraab_model.PARTS):3d} cubes  64x64  (texture textures/model/entities/kraab.png)")


if __name__ == "__main__":
    main()
