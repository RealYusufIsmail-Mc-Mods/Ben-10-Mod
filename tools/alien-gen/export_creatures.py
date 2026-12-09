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
                   "rotation": kf((0, z3), (0.5, (0, -10, 0)), (0.6, (0, 12, 0)), (0.75, (0, 10, 0)), (1.2, z3))},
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


def tt(length, fn, steps=16):
    """Keyframes sampled from fn(t) -> (x, y, z) in seconds; like track() but the function takes time."""
    return track(length, lambda u: fn(u * length), steps)


def null_void_prisoner():
    z3 = (0, 0, 0)
    L = 2.4
    idle = {  # hunched breathing; the forearms hang and lag a beat behind the arms
        "body": {"position": track(L, lambda u: (0, 0.25 * sw(u, 1), 0)),
                 "rotation": track(L, lambda u: (3 + 1.6 * sw(u, 1, 0.1), 0, 1.2 * sw(u, 1, 0.3)))},
        "head": {"rotation": track(L, lambda u: (4 + 2.0 * sw(u, 1, 0.3), 9 * sw(u, 1), 3 * sw(u, 1, 0.5)))},
        "right_arm": {"rotation": track(L, lambda u: (-4 * sw(u, 1, 0.1), 0, 2 + 1.5 * sw(u, 1)))},
        "left_arm": {"rotation": track(L, lambda u: (-4 * sw(u, 1, 0.6), 0, -2 - 1.5 * sw(u, 1)))},
        "right_forearm": {"rotation": track(L, lambda u: (-12 - 5 * sw(u, 1, 0.3), 0, 0))},
        "left_forearm": {"rotation": track(L, lambda u: (-12 - 5 * sw(u, 1, 0.8), 0, 0))},
    }
    # Walk: a shambling lurch. Cycle sized to two steps of 2 * 0.81 blocks * sin(32 deg) at the
    # estimated 0.15 blocks/tick (speed 0.25 * 0.6), so the feet keep pace with the ground.
    W = 0.56
    walk = {
        "right_leg": {"rotation": track(W, lambda u: (32 * sw(u, 1, 0.0), 0, 0))},
        "left_leg": {"rotation": track(W, lambda u: (32 * sw(u, 1, 0.5), 0, 0))},
        "right_arm": {"rotation": track(W, lambda u: (26 * sw(u, 1, 0.5), 0, 3))},
        "left_arm": {"rotation": track(W, lambda u: (26 * sw(u, 1, 0.0), 0, -3))},
        "right_forearm": {"rotation": track(W, lambda u: (-16 - 12 * max(0.0, -sw(u, 1, 0.4)), 0, 0))},
        "left_forearm": {"rotation": track(W, lambda u: (-16 - 12 * max(0.0, -sw(u, 1, 0.9)), 0, 0))},
        "body": {"position": track(W, lambda u: (0, 0.5 * sw(u, 2, 0.25), 0)),
                 "rotation": track(W, lambda u: (8 + 2 * sw(u, 2, 0.1), -6 * sw(u, 1, 0.25), 3 * sw(u, 1)))},
        "head": {"rotation": track(W, lambda u: (-4 + 2 * sw(u, 2, 0.35), 6 * sw(u, 1, 0.25), -3 * sw(u, 1)))},
    }
    # Attack: wind-up 0.4 s (rears back, right arm cocked overhead, left hand claws), strike at 0.4 s
    # (a raking slash down and across), recovery to 1.0 s.
    attack = {
        "right_arm": rot((0, z3), (0.18, (-70, 0, -8)), (0.36, (-128, 0, -16)), (0.4, (-130, 0, -16)),
                         (0.5, (-6, 0, 24)), (0.64, (4, 0, 14)), (1.0, z3)),
        "right_forearm": rot((0, z3), (0.36, (-70, 0, 0)), (0.4, (-70, 0, 0)), (0.5, (-6, 0, 0)), (0.64, (-14, 0, 0)),
                             (1.0, z3)),
        "left_arm": rot((0, z3), (0.36, (-48, 0, 8)), (0.4, (-48, 0, 8)), (0.5, (-30, 0, 4)),
                        (0.56, (-14, 0, -18)), (0.8, (-6, 0, -4)), (1.0, z3)),
        "left_forearm": rot((0, z3), (0.36, (-50, 0, 0)), (0.5, (-40, 0, 0)), (0.56, (-8, 0, 0)), (1.0, z3)),
        "body": rot((0, z3), (0.18, (-4, -8, 0)), (0.36, (-12, -24, 0)), (0.4, (-12, -24, 0)),
                    (0.5, (26, 20, 0)), (0.64, (22, 14, 0)), (1.0, z3)),
        "head": rot((0, z3), (0.36, (-16, -8, 0)), (0.4, (-16, -8, 0)), (0.5, (14, 8, 0)), (0.64, (10, 6, 0)), (1.0, z3)),
        "right_leg": rot((0, z3), (0.4, (-14, 0, 0)), (0.5, (-22, 0, 0)), (1.0, z3)),
        "left_leg": rot((0, z3), (0.4, (16, 0, 0)), (0.5, (10, 0, 0)), (1.0, z3)),
    }
    return {"idle": (L, True, idle), "walk": (W, True, walk), "attack": (1.0, False, attack)}


def null_guardian():
    spots = 12
    z3 = (0, 0, 0)

    def ripple(length, fn):
        """Per-tentacle rotation keyframes fn(t, i) -> (x, y, z)."""
        return {f"tentacle_{i}": {"rotation": tt(length, lambda t, i=i: fn(t, i), 24)} for i in range(spots)}

    L = 3.2
    idle = {"body": {"position": track(L, lambda u: (0, 1.2 * sw(u, 1), 0)),
                     "rotation": track(L, lambda u: (1.5 * sw(u, 1, 0.1), 0, 1.5 * sw(u, 1, 0.35))),
                     "scale": track(L, lambda u: (1 + 0.03 * sw(u, 1), 1 - 0.03 * sw(u, 1), 1 + 0.03 * sw(u, 1)))}}
    idle.update(ripple(L, lambda t, i: (7 * np.sin(2 * np.pi * (t / L - (i % 4) / 4)) * (1 if i % 2 == 0 else 0.5),
                                        0, 7 * np.sin(2 * np.pi * (t / L - (i % 3) / 3)))))
    # Fly: the bell pulses (squash on the thrust, stretch on the recovery) and the tentacles trail
    # behind with a travelling wave, each one lagging the bell.
    F = 1.2
    fly = {"body": {"position": track(F, lambda u: (0, 1.6 * sw(u, 1), 0)),
                    "rotation": track(F, lambda u: (10 + 2 * sw(u, 1, 0.25), 0, 2 * sw(u, 1, 0.5))),
                    "scale": track(F, lambda u: (1 + 0.07 * sw(u, 1, 0.25), 1 - 0.1 * sw(u, 1, 0.25),
                                                 1 + 0.07 * sw(u, 1, 0.25)))}}
    fly.update(ripple(F, lambda t, i: (14 + 10 * np.sin(2 * np.pi * (t / F - 0.15 - (i % 4) / 4)), 0,
                                       6 * np.sin(2 * np.pi * (t / F - (i % 3) / 3)))))
    # Bump (melee): wind-up 0.4 s (bell tilts back and squashes, tentacles gather), strike at 0.4 s
    # (the bell lunges, tentacles whip back), recovery to 1.0 s.
    bump = {"body": {"rotation": kf((0, z3), (0.2, (-8, 0, 0)), (0.36, (-16, 0, 0)), (0.4, (-16, 0, 0)),
                                    (0.5, (24, 0, 0)), (0.7, (10, 0, 0)), (1.0, z3)),
                     "position": kf((0, z3), (0.36, (0, 1.0, 1.2)), (0.4, (0, 1.0, 1.2)), (0.5, (0, -0.6, -4.5)),
                                    (0.7, (0, 0, -1.5)), (1.0, z3)),
                     "scale": kf((0, (1, 1, 1)), (0.36, (1.08, 0.9, 1.08)), (0.4, (1.08, 0.9, 1.08)),
                                 (0.5, (0.94, 1.1, 0.94)), (0.7, (1.02, 0.98, 1.02)), (1.0, (1, 1, 1)))}}
    for i in range(spots):
        bump[f"tentacle_{i}"] = rot((0, z3), (0.36, (-18, 0, 0)), (0.4, (-18, 0, 0)), (0.5, (38 + 3 * (i % 3), 0, 0)),
                                    (0.7, (12, 0, 0)), (1.0, z3))
    # Beam (tractor pull): wind-up 0.6 s (bell rears back, tentacles curl in, the rim charges), then
    # the strike at 0.6 s flares every tentacle forward; held for the 2 s pull, then released by 3.2 s.
    B = 3.2

    def release(t):
        return max(0.0, 1 - (t - 2.6) / 0.6)

    def beam_body(t):
        if t < 0.46:
            return (-14 * t / 0.46, 0, 0)
        if t < 0.62:
            return (-14 + 36 * (t - 0.46) / 0.16, 0, 0)
        if t < 2.6:
            return (22 + 1.5 * np.sin(2 * np.pi * (t - 0.62) / 0.9), 0, 0)
        return (22 * release(t), 0, 0)

    def beam_scale(t):
        if t < 0.5:
            k = t / 0.5
            return (1 + 0.1 * k, 1 - 0.1 * k, 1 + 0.1 * k)
        if t < 0.62:
            k = (t - 0.5) / 0.12
            return (1.1 - 0.17 * k, 0.9 + 0.22 * k, 1.1 - 0.17 * k)
        if t < 2.6:
            p = 0.03 * np.sin(2 * np.pi * (t - 0.62) / 0.45)
            return (0.93 + p, 1.12 - p, 0.93 + p)
        k = min(1.0, (t - 2.6) / 0.6)
        return (0.93 + 0.07 * k, 1.12 - 0.12 * k, 0.93 + 0.07 * k)

    beam = {"body": {"rotation": tt(B, beam_body, 31), "scale": tt(B, beam_scale, 31),
                     "position": tt(B, lambda t: (0, 1.2 * min(1.0, t / 0.5) * (1 if t < 2.6 else release(t)), 0), 31)}}

    def beam_tent(t, i):
        if t < 0.46:
            return (24 * t / 0.46, 0, 0)  # curl in
        if t < 0.62:
            return (24 - 92 * (t - 0.46) / 0.16, 0, 0)  # flare forward
        if t < 2.6:
            return (-68 + 6 * np.sin(2 * np.pi * (t - 0.62) / 0.6 - (i % 4) * 0.6), 0,
                    4 * np.sin(2 * np.pi * (t - 0.62) / 0.8 + i))
        return (-68 * release(t), 0, 0)
    beam.update(ripple(B, beam_tent))
    return {"idle": (L, True, idle), "fly": (F, True, fly), "bump": (1.0, False, bump), "beam": (B, False, beam)}


def lepidopterran():
    z3 = (0, 0, 0)
    L = 1.6
    idle = {  # hovers: wings beat slowly, the abdomen and eyestalks drift
        "body": {"position": track(L, lambda u: (0, 0.35 * sw(u, 1), 0)),
                 "rotation": track(L, lambda u: (3 + 2 * sw(u, 1, 0.2), 0, 2 * sw(u, 1, 0.4)))},
        "right_wing": {"rotation": cycles(L, 3, 14, axis=1)},
        "left_wing": {"rotation": cycles(L, 3, -14, axis=1)},
        "tail": {"rotation": track(L, lambda u: (8 + 7 * sw(u, 1, 0.25), 6 * sw(u, 1), 0))},
        "head": {"rotation": track(L, lambda u: (2 * sw(u, 1, 0.1), 7 * sw(u, 1), 0))},
        "stalks": {"rotation": track(L, lambda u: (7 * sw(u, 1, 0.3), 0, 6 * sw(u, 1, 0.55)))},
        "right_arm": {"rotation": track(L, lambda u: (-12 + 6 * sw(u, 1, 0.1), 0, 0))},
        "left_arm": {"rotation": track(L, lambda u: (-12 + 6 * sw(u, 1, 0.6), 0, 0))},
        "right_leg": {"rotation": track(L, lambda u: (14 + 4 * sw(u, 1, 0.2), 0, 0))},
        "left_leg": {"rotation": track(L, lambda u: (14 + 4 * sw(u, 1, 0.7), 0, 0))},
    }
    F = 0.4
    fly = {  # nose-down flight: a fast wingbeat, the abdomen streaming behind, the stalks trailing
        "body": {"position": track(F, lambda u: (0, 0.4 * sw(u, 1), 0)),
                 "rotation": track(F, lambda u: (16 + 2 * sw(u, 1, 0.25), 0, 2 * sw(u, 1)))},
        "right_wing": {"rotation": cycles(F, 1, 40, axis=1, steps_per=8)},
        "left_wing": {"rotation": cycles(F, 1, -40, axis=1, steps_per=8)},
        "tail": {"rotation": track(F, lambda u: (-6 + 9 * sw(u, 1, 0.1), 0, 0))},
        "head": {"rotation": track(F, lambda u: (-8 + 1.5 * sw(u, 1, 0.3), 0, 0))},
        "stalks": {"rotation": track(F, lambda u: (-22 + 6 * sw(u, 1, 0.4), 0, 4 * sw(u, 1, 0.1)))},
        "right_leg": {"rotation": kf((0, (50, 0, 0)), (F, (50, 0, 0)))},
        "left_leg": {"rotation": kf((0, (50, 0, 0)), (F, (50, 0, 0)))},
        "right_arm": {"rotation": kf((0, (-30, 0, 0)), (F, (-30, 0, 0)))},
        "left_arm": {"rotation": kf((0, (-30, 0, 0)), (F, (-30, 0, 0)))},
    }

    def wings(length, amp_fn):
        return {"right_wing": {"rotation": tt(length, lambda t: (0, amp_fn(t) * np.sin(2 * np.pi * t / 0.36), 0), 24)},
                "left_wing": {"rotation": tt(length, lambda t: (0, -amp_fn(t) * np.sin(2 * np.pi * t / 0.36), 0), 24)}}
    # Bite: wind-up 0.3 s (rears back, mandibles open, wings flare), strike at 0.3 s (the head snaps
    # forward and the abdomen whips), recovery to 1.0 s.
    bite = {
        "body": rot((0, z3), (0.26, (-20, 0, 0)), (0.3, (-20, 0, 0)), (0.4, (34, 0, 0)), (0.6, (12, 0, 0)), (1.0, z3)),
        "head": rot((0, z3), (0.26, (-18, 0, 0)), (0.3, (-18, 0, 0)), (0.4, (28, 0, 0)), (0.6, (8, 0, 0)), (1.0, z3)),
        "tail": rot((0, z3), (0.26, (22, 0, 0)), (0.3, (22, 0, 0)), (0.4, (-40, 0, 0)), (0.6, (-8, 0, 0)), (1.0, z3)),
        "stalks": rot((0, z3), (0.3, (-14, 0, 0)), (0.4, (30, 0, 0)), (0.7, (-6, 0, 0)), (1.0, z3)),
        "right_arm": rot((0, z3), (0.3, (-60, 0, 8)), (0.4, (-10, 0, 0)), (1.0, z3)),
        "left_arm": rot((0, z3), (0.3, (-60, 0, -8)), (0.4, (-10, 0, 0)), (1.0, z3)),
    }
    bite.update(wings(1.0, lambda t: 55 if t < 0.3 else 38))
    # Spit: wind-up 0.5 s (rears up, the abdomen curls forward to pump, wings spread), strike at
    # 0.5 s (the head lunges and the spit leaves), recovery to 1.1 s.
    spit = {
        "body": rot((0, z3), (0.46, (-30, 0, 0)), (0.5, (-30, 0, 0)), (0.6, (10, 0, 0)), (0.8, (2, 0, 0)), (1.1, z3)),
        "head": rot((0, z3), (0.46, (-26, 0, 0)), (0.5, (-26, 0, 0)), (0.6, (22, 0, 0)), (0.8, (4, 0, 0)), (1.1, z3)),
        "tail": rot((0, z3), (0.46, (40, 0, 0)), (0.5, (40, 0, 0)), (0.6, (-20, 0, 0)), (0.8, (-6, 0, 0)), (1.1, z3)),
        "stalks": rot((0, z3), (0.46, (-20, 0, 0)), (0.5, (-20, 0, 0)), (0.6, (26, 0, 0)), (0.9, (-4, 0, 0)), (1.1, z3)),
        "right_arm": rot((0, z3), (0.46, (-50, 0, 14)), (0.5, (-50, 0, 14)), (0.6, (-16, 0, 0)), (1.1, z3)),
        "left_arm": rot((0, z3), (0.46, (-50, 0, -14)), (0.5, (-50, 0, -14)), (0.6, (-16, 0, 0)), (1.1, z3)),
    }
    spit.update(wings(1.1, lambda t: 60 if t < 0.5 else 38))
    return {"idle": (L, True, idle), "fly": (F, True, fly), "bite": (1.0, False, bite), "spit": (1.1, False, spit)}


def prison_warden():
    z3 = (0, 0, 0)
    L = 4.0
    idle = {  # heavy breathing, a slow scan of the room, the baton ticking against the leg
        "body": {"position": track(L, lambda u: (0, 0.3 * sw(u, 1), 0)),
                 "rotation": track(L, lambda u: (1.0 * sw(u, 1, 0.1), 3 * sw(u, 1), 0))},
        "head": {"rotation": track(L, lambda u: (1.5 * sw(u, 1, 0.3), 10 * sw(u, 1, 0.05), 0))},
        "right_arm": {"rotation": track(L, lambda u: (-3 - 1.5 * sw(u, 1, 0.2), 0, 3 + 1.5 * sw(u, 1)))},
        "left_arm": {"rotation": track(L, lambda u: (-2 * sw(u, 1, 0.2), 0, -3 - 1.5 * sw(u, 1)))},
        "right_forearm": {"rotation": track(L, lambda u: (-24 - 3 * sw(u, 1, 0.35), 0, 0))},
        "left_forearm": {"rotation": track(L, lambda u: (-12 - 3 * sw(u, 1, 0.45), 0, 0))},
        "baton": {"rotation": track(L, lambda u: (-8 + 5 * sw(u, 2, 0.1), 0, 0))},
    }
    # Walk: a heavy stomp. Two steps of 2 * 1.06 blocks * sin(26 deg) at the estimated 0.145
    # blocks/tick (speed 0.24 * 0.6), so the boots keep pace with the floor.
    W = 0.64
    walk = {
        "right_leg": {"rotation": track(W, lambda u: (26 * sw(u, 1, 0.0), 0, 0))},
        "left_leg": {"rotation": track(W, lambda u: (26 * sw(u, 1, 0.5), 0, 0))},
        "right_arm": {"rotation": track(W, lambda u: (-3 + 14 * sw(u, 1, 0.5), 0, 3))},
        "left_arm": {"rotation": track(W, lambda u: (18 * sw(u, 1, 0.0), 0, -3))},
        "right_forearm": {"rotation": track(W, lambda u: (-24 - 6 * max(0.0, -sw(u, 1, 0.45)), 0, 0))},
        "left_forearm": {"rotation": track(W, lambda u: (-14 - 8 * max(0.0, -sw(u, 1, 0.95)), 0, 0))},
        "baton": {"rotation": track(W, lambda u: (-8 + 7 * sw(u, 1, 0.65), 0, 0))},
        "body": {"position": track(W, lambda u: (0, -0.7 * abs(sw(u, 1, 0.0)) + 0.35, 0)),
                 "rotation": track(W, lambda u: (3 + 1.2 * sw(u, 2, 0.1), -4 * sw(u, 1, 0.25), 2.5 * sw(u, 1)))},
        "head": {"rotation": track(W, lambda u: (-1.5 + 1.2 * sw(u, 2, 0.3), 4 * sw(u, 1, 0.25), -2.5 * sw(u, 1)))},
    }
    # Baton strike: wind-up 0.6 s (the baton rises overhead, body leans back), strike at 0.6 s
    # (a heavy downswing; the baton snaps through a beat late), recovery to 1.0 s.
    attack = {
        "right_arm": rot((0, z3), (0.3, (-90, 0, 4)), (0.56, (-152, 0, 6)), (0.6, (-154, 0, 6)),
                         (0.7, (14, 0, 0)), (0.82, (8, 0, 0)), (1.0, z3)),
        "right_forearm": rot((0, z3), (0.56, (-48, 0, 0)), (0.6, (-48, 0, 0)), (0.7, (-6, 0, 0)), (1.0, z3)),
        "baton": rot((0, z3), (0.56, (-18, 0, 0)), (0.6, (-18, 0, 0)), (0.7, (16, 0, 0)), (0.85, (-6, 0, 0)), (1.0, z3)),
        "left_arm": rot((0, z3), (0.56, (-34, 0, -10)), (0.7, (-14, 0, -6)), (1.0, z3)),
        "left_forearm": rot((0, z3), (0.56, (-30, 0, 0)), (1.0, z3)),
        "body": {"rotation": kf((0, z3), (0.3, (-4, -4, 0)), (0.56, (-12, -10, 0)), (0.6, (-12, -10, 0)),
                                (0.7, (16, 8, 0)), (0.85, (12, 6, 0)), (1.0, z3)),
                 "position": kf((0, z3), (0.56, (0, -0.8, 0)), (0.7, (0, -1.2, 0)), (1.0, z3))},
        "head": rot((0, z3), (0.56, (-10, -4, 0)), (0.7, (12, 4, 0)), (1.0, z3)),
        "right_leg": rot((0, z3), (0.6, (-8, 0, 0)), (0.7, (-14, 0, 0)), (1.0, z3)),
        "left_leg": rot((0, z3), (0.6, (10, 0, 0)), (0.7, (8, 0, 0)), (1.0, z3)),
    }
    # Summon: wind-up 1.15 s (baton raised high, the other arm beckons, head back), strike at
    # 1.15 s (the baton slams down and the prisoners appear), recovery to 1.5 s.
    summon = {
        "right_arm": rot((0, z3), (0.5, (-158, 0, 8)), (1.0, (-162, 0, 10)), (1.15, (-150, 0, 8)),
                         (1.25, (10, 0, 0)), (1.5, z3)),
        "right_forearm": rot((0, z3), (0.5, (-40, 0, 0)), (1.0, (-44, 0, 0)), (1.25, (-6, 0, 0)), (1.5, z3)),
        "baton": rot((0, z3), (0.5, (-16, 0, 0)), (1.0, (-20, 0, 0)), (1.15, (-20, 0, 0)), (1.28, (18, 0, 0)),
                     (1.5, z3)),
        "left_arm": rot((0, z3), (0.5, (-110, 0, -16)), (1.0, (-116, 0, -20)), (1.15, (-104, 0, -18)),
                        (1.3, (-20, 0, -4)), (1.5, z3)),
        "left_forearm": rot((0, z3), (0.5, (-30, 0, 0)), (1.0, (-30, 0, 0)), (1.3, (-6, 0, 0)), (1.5, z3)),
        "head": rot((0, z3), (0.5, (-20, 0, 0)), (1.0, (-24, 0, 0)), (1.15, (-24, 0, 0)), (1.28, (12, 0, 0)),
                    (1.5, z3)),
        "body": {"rotation": kf((0, z3), (0.5, (-6, 0, 0)), (1.0, (-8, 0, 0)), (1.15, (-8, 0, 0)),
                                (1.28, (12, 0, 0)), (1.5, z3)),
                 "position": kf((0, z3), (0.5, (0, 1.0, 0)), (1.0, (0, 1.4, 0)), (1.15, (0, 1.4, 0)),
                                (1.28, (0, -1.2, 0)), (1.5, z3))},
    }
    return {"idle": (L, True, idle), "walk": (W, True, walk), "attack": (1.0, False, attack),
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


def forever_knight():
    z3 = (0, 0, 0)
    # Guard stance, shared by idle, walk and the first frame of every attack clip so the layers
    # blend without a pop: sword forward and low, shield forward on the left.
    G_RA, G_RF, G_SW = (-18, 0, 4), (-38, 0, 0), (34, 0, 0)
    G_LA, G_LF = (-20, 0, -6), (-46, 0, 0)
    L = 3.2
    idle = {  # a steady breath, the helm scanning slowly, the blade ticking in the guard
        "body": {"position": track(L, lambda u: (0, 0.18 * sw(u, 1), 0)),
                 "rotation": track(L, lambda u: (1.0 + 0.6 * sw(u, 1, 0.1), 3 * sw(u, 1), 0))},
        "head": {"rotation": track(L, lambda u: (1.0 * sw(u, 1, 0.3), 12 * sw(u, 1, 0.05), 0))},
        "right_arm": {"rotation": track(L, lambda u: (G_RA[0] - 1.5 * sw(u, 1, 0.2), 0, G_RA[2] + 1.0 * sw(u, 1)))},
        "right_forearm": {"rotation": track(L, lambda u: (G_RF[0] - 2 * sw(u, 1, 0.35), 0, 0))},
        "sword": {"rotation": track(L, lambda u: (G_SW[0] + 3 * sw(u, 2, 0.1), 0, 0))},
        "left_arm": {"rotation": track(L, lambda u: (G_LA[0] - 1.0 * sw(u, 1, 0.4), 0, G_LA[2] - 1.0 * sw(u, 1)))},
        "left_forearm": {"rotation": track(L, lambda u: (G_LF[0] - 1.5 * sw(u, 1, 0.5), 0, 0))},
        "shield": {"rotation": track(L, lambda u: (60, 0, 0))},
    }

    def gait(W, swing, lean, bob, arm):
        return {
            "right_leg": {"rotation": track(W, lambda u: (swing * sw(u, 1, 0.0), 0, 0))},
            "left_leg": {"rotation": track(W, lambda u: (swing * sw(u, 1, 0.5), 0, 0))},
            "right_arm": {"rotation": track(W, lambda u: (G_RA[0] + arm * sw(u, 1, 0.5), 0, G_RA[2]))},
            "left_arm": {"rotation": track(W, lambda u: (G_LA[0] + arm * 0.7 * sw(u, 1, 0.0), 0, G_LA[2]))},
            "right_forearm": {"rotation": track(W, lambda u: (G_RF[0] - 4 * max(0.0, sw(u, 1, 0.3)), 0, 0))},
            "left_forearm": {"rotation": track(W, lambda u: (G_LF[0], 0, 0))},
            "sword": {"rotation": track(W, lambda u: (G_SW[0] + 4 * sw(u, 2, 0.1), 0, 0))},
            "shield": {"rotation": track(W, lambda u: (60, 0, 0))},
            "body": {"position": track(W, lambda u: (0, -bob * abs(sw(u, 1, 0.0)) + bob * 0.5, 0)),
                     "rotation": track(W, lambda u: (lean + 1.0 * sw(u, 2, 0.1), -4 * sw(u, 1, 0.25), 2.0 * sw(u, 1)))},
            "head": {"rotation": track(W, lambda u: (-lean * 0.6 + 1.0 * sw(u, 2, 0.3), 4 * sw(u, 1, 0.25), -2 * sw(u, 1)))},
        }
    # Walk: two steps of 2 * 0.81 blocks * sin(30 deg) per cycle at the estimated 0.138 blocks/tick
    # (speed 0.23 * 0.6). Run: sin(42 deg) at 0.16 blocks/tick (chase speed 1.15 x 0.23 * 0.6).
    walk = gait(0.6, 30, 3, 0.5, 8)
    run = gait(0.68, 42, 10, 0.9, 14)
    # Slash: wind-up 0.5 s (the sword rises overhead behind the head, the body coils back, the
    # shield stays up), strike at 0.5 s (a chopping diagonal downward), recovery to 1.0 s.
    slash = {
        "right_arm": rot((0, G_RA), (0.2, (-96, 0, 8)), (0.46, (-148, 0, 10)), (0.5, (-150, 0, 10)),
                         (0.58, (-24, 0, -4)), (0.7, (-34, 0, 0)), (1.0, G_RA)),
        "right_forearm": rot((0, G_RF), (0.3, (-60, 0, 0)), (0.5, (-46, 0, 0)), (0.58, (-12, 0, 0)),
                             (0.75, (-20, 0, 0)), (1.0, G_RF)),
        "sword": rot((0, G_SW), (0.46, (62, 0, 0)), (0.5, (64, 0, 0)), (0.58, (50, 0, 0)), (0.75, (38, 0, 0)),
                     (1.0, G_SW)),
        "body": {"rotation": kf((0, (1, 0, 0)), (0.3, (-6, -12, 0)), (0.46, (-12, -22, 0)), (0.5, (-12, -22, 0)),
                                (0.58, (18, 16, 0)), (0.75, (14, 12, 0)), (1.0, (1, 0, 0))),
                 "position": kf((0, z3), (0.46, (0, -0.3, 0)), (0.58, (0, -0.9, 0)), (1.0, z3))},
        "head": rot((0, z3), (0.46, (-8, -6, 0)), (0.58, (10, 8, 0)), (0.75, (8, 6, 0)), (1.0, z3)),
        "right_leg": rot((0, z3), (0.5, (10, 0, 0)), (0.58, (-12, 0, 0)), (1.0, z3)),
        "left_leg": rot((0, z3), (0.5, (-14, 0, 0)), (0.58, (12, 0, 0)), (1.0, z3)),
    }
    # Block: the shield swings up across the chest in 0.2 s, holds, and drops over the last 0.25 s.
    B_LA, B_LF, B_LY = (-30, 0, -60), (-30, 0, 0), (60, 0, 0)
    block = {
        "left_arm": rot((0, G_LA), (0.2, B_LA), (1.25, B_LA), (1.5, G_LA)),
        "left_forearm": rot((0, G_LF), (0.2, B_LF), (1.25, B_LF), (1.5, G_LF)),
        "shield": rot((0, (60, 0, 0)), (0.2, B_LY), (1.25, B_LY), (1.5, (60, 0, 0))),
        "right_arm": rot((0, G_RA), (0.2, (-26, 0, 6)), (1.25, (-26, 0, 6)), (1.5, G_RA)),
        "right_forearm": rot((0, G_RF), (0.2, (-44, 0, 0)), (1.25, (-44, 0, 0)), (1.5, G_RF)),
        "body": rot((0, (1, 0, 0)), (0.2, (4, 8, 0)), (1.25, (4, 8, 0)), (1.5, (1, 0, 0))),
        "head": rot((0, z3), (0.2, (-2, -6, 0)), (1.25, (-2, -6, 0)), (1.5, z3)),
        "right_leg": rot((0, z3), (0.2, (-12, 0, 0)), (1.25, (-12, 0, 0)), (1.5, z3)),
        "left_leg": rot((0, z3), (0.2, (12, 0, 0)), (1.25, (12, 0, 0)), (1.5, z3)),
    }
    hurt = {  # a quick flinch: head and chest snap back, the guard drops a little
        "body": rot((0, (1, 0, 0)), (0.08, (-14, 4, 0)), (0.4, (1, 0, 0))),
        "head": rot((0, z3), (0.08, (-18, 6, 0)), (0.4, z3)),
        "right_arm": rot((0, G_RA), (0.08, (-4, 0, 14)), (0.4, G_RA)),
        "left_arm": rot((0, G_LA), (0.08, (-8, 0, -12)), (0.4, G_LA)),
    }
    return {"idle": (L, True, idle), "walk": (0.6, True, walk), "run": (0.68, True, run),
            "slash": (1.0, False, slash), "block": (1.5, False, block), "hurt": (0.4, False, hurt)}


def techadon():
    z3 = (0, 0, 0)
    H = 0.01  # a hidden glow cube: scale 0 would collapse its normals
    h3 = (H, H, H)
    # Rest pose shared by idle, walk and the first frame of every attack clip: cannon arm hanging a
    # little forward, fist arm loose.
    RA, RF = (-8, 0, -3), (-6, 0, 0)
    LA, LF = (-4, 0, 3), (-8, 0, 0)
    L = 3.2
    idle = {  # slow, heavy breathing and a scanning head
        "body": {"position": track(L, lambda u: (0, 0.2 * sw(u, 1), 0)),
                 "rotation": track(L, lambda u: (0.8 + 0.5 * sw(u, 1, 0.1), 2 * sw(u, 1), 0))},
        "head": {"rotation": track(L, lambda u: (0.6 * sw(u, 1, 0.3), 10 * sw(u, 1, 0.05), 0))},
        "right_arm": {"rotation": track(L, lambda u: (RA[0] - 1.0 * sw(u, 1, 0.2), 0, RA[2]))},
        "right_forearm": {"rotation": track(L, lambda u: (RF[0] - 1.5 * sw(u, 1, 0.3), 0, 0))},
        "left_arm": {"rotation": track(L, lambda u: (LA[0] - 1.0 * sw(u, 1, 0.4), 0, LA[2]))},
        "left_forearm": {"rotation": track(L, lambda u: (LF[0] - 1.5 * sw(u, 1, 0.5), 0, 0))},
        "charge": {"scale": kf((0, h3), (L, h3))},
    }
    # Walk: step = 2 * 1.4 blocks (leg 22 px) * sin(22 deg) ~ 1.0 block, two steps per cycle at
    # 0.12 blocks/tick (speed 0.2 * 0.6) -> 17 ticks, 0.86 s. A slow stomping gait with a heavy sway.
    W = 0.86
    walk = {
        "right_leg": {"rotation": track(W, lambda u: (22 * sw(u, 1, 0.0), 0, 0))},
        "left_leg": {"rotation": track(W, lambda u: (22 * sw(u, 1, 0.5), 0, 0))},
        "right_shin": {"rotation": track(W, lambda u: (4 + 20 * max(0.0, sw(u, 1, 0.25)), 0, 0))},
        "left_shin": {"rotation": track(W, lambda u: (4 + 20 * max(0.0, sw(u, 1, 0.75)), 0, 0))},
        "right_arm": {"rotation": track(W, lambda u: (RA[0] + 6 * sw(u, 1, 0.5), 0, RA[2]))},
        "left_arm": {"rotation": track(W, lambda u: (LA[0] + 10 * sw(u, 1, 0.0), 0, LA[2]))},
        "right_forearm": {"rotation": track(W, lambda u: (RF[0], 0, 0))},
        "left_forearm": {"rotation": track(W, lambda u: (LF[0], 0, 0))},
        "body": {"position": track(W, lambda u: (0, -0.8 * abs(sw(u, 1, 0.0)) + 0.4, 0)),
                 "rotation": track(W, lambda u: (3 + 0.8 * sw(u, 2, 0.1), -5 * sw(u, 1, 0.25), 3 * sw(u, 1)))},
        "head": {"rotation": track(W, lambda u: (-1.5, 3 * sw(u, 1, 0.25), -2 * sw(u, 1)))},
        "charge": {"scale": kf((0, h3), (W, h3))},
    }
    # Cannon: wind-up 0.8 s (16 ticks): the arm swings up to aim, the muzzle charge swells and the
    # body braces. The shot leaves at 0.8 s with a recoil, then a slow lower to 1.4 s (12 ticks).
    AIM = (-92, 0, -2)
    cannon = {
        "right_arm": rot((0, RA), (0.3, (-60, 0, -2)), (0.5, AIM), (0.8, AIM), (0.86, (-82, 0, -2)),
                         (0.95, (-86, 0, -2)), (1.4, RA)),
        "right_forearm": rot((0, RF), (0.5, z3), (0.8, z3), (0.86, (4, 0, 0)), (1.4, RF)),
        "left_arm": rot((0, LA), (0.5, (-24, 0, 12)), (0.9, (-24, 0, 12)), (1.4, LA)),
        "left_forearm": rot((0, LF), (0.5, (-30, 0, 0)), (0.9, (-30, 0, 0)), (1.4, LF)),
        "body": {"rotation": kf((0, (0.8, 0, 0)), (0.5, (-2, 10, 0)), (0.8, (-3, 10, 0)),
                                (0.86, (5, 8, 0)), (1.1, (3, 6, 0)), (1.4, (0.8, 0, 0))),
                 "position": kf((0, z3), (0.8, z3), (0.86, (0, 0, 0.8)), (1.1, (0, 0, 0.3)), (1.4, z3))},
        "head": rot((0, z3), (0.5, (-2, -8, 0)), (0.86, (-2, -8, 0)), (1.4, z3)),
        "right_leg": rot((0, z3), (0.5, (8, 0, 0)), (0.86, (14, 0, 0)), (1.4, z3)),
        "left_leg": rot((0, z3), (0.5, (-8, 0, 0)), (0.86, (-10, 0, 0)), (1.4, z3)),
        "charge": {"scale": kf((0, h3), (0.3, (0.3, 0.3, 0.3)), (0.8, (1.8, 1.8, 1.8)),
                               (0.86, h3), (1.4, h3))},
    }
    # Stomp: wind-up 0.7 s (14 ticks): the right leg lifts, the arms rise for balance and the body
    # leans back. The foot slams down at 0.7 s, the hips drop, then it recovers to 1.3 s (12 ticks).
    stomp = {
        "right_leg": rot((0, z3), (0.5, (-62, 0, 0)), (0.7, (-66, 0, 0)), (0.78, (6, 0, 0)),
                         (0.95, (2, 0, 0)), (1.3, z3)),
        "right_shin": rot((0, z3), (0.5, (68, 0, 0)), (0.7, (70, 0, 0)), (0.78, (6, 0, 0)),
                          (0.95, (2, 0, 0)), (1.3, z3)),
        "left_leg": rot((0, z3), (0.5, (6, 0, 0)), (0.7, (6, 0, 0)), (0.78, (-4, 0, 0)), (1.3, z3)),
        "right_arm": rot((0, RA), (0.5, (-46, 0, -18)), (0.7, (-50, 0, -20)), (0.78, (-20, 0, -6)),
                         (1.3, RA)),
        "right_forearm": rot((0, RF), (0.7, (-20, 0, 0)), (0.78, (-6, 0, 0)), (1.3, RF)),
        "left_arm": rot((0, LA), (0.5, (-52, 0, 20)), (0.7, (-56, 0, 22)), (0.78, (-16, 0, 6)), (1.3, LA)),
        "left_forearm": rot((0, LF), (0.7, (-24, 0, 0)), (0.78, (-8, 0, 0)), (1.3, LF)),
        "body": {"rotation": kf((0, (0.8, 0, 0)), (0.5, (-9, 0, -4)), (0.7, (-11, 0, -4)),
                                (0.78, (14, 0, 0)), (0.95, (8, 0, 0)), (1.3, (0.8, 0, 0))),
                 "position": kf((0, z3), (0.7, (0, 0.6, 0)), (0.78, (0, -2.6, 0)), (0.95, (0, -1.0, 0)),
                                (1.3, z3))},
        "head": rot((0, z3), (0.7, (-6, 0, 0)), (0.78, (10, 0, 0)), (1.3, z3)),
        "charge": {"scale": kf((0, h3), (1.3, h3))},
    }
    hurt = {  # a short, small flinch: the mass barely moves
        "body": rot((0, (0.8, 0, 0)), (0.08, (-6, 2, 0)), (0.4, (0.8, 0, 0))),
        "head": rot((0, z3), (0.08, (-8, 4, 0)), (0.4, z3)),
        "left_arm": rot((0, LA), (0.08, (-10, 0, 8)), (0.4, LA)),
    }
    return {"idle": (L, True, idle), "walk": (W, True, walk), "cannon": (1.4, False, cannon),
            "stomp": (1.3, False, stomp), "hurt": (0.4, False, hurt)}


def mutant_frog():
    z3 = (0, 0, 0)
    h3 = (1, 1, 1)
    hide = (1, 1, 0.001)  # the tongue rests inside the mouth: scaled flat along Z
    # Hop: a 0.6 s cycle (the entity hops every 12 ticks while it walks). The legs fold in the
    # crouch at the end of the cycle, kick back to launch, then tuck for the landing.
    H = 0.6

    def leg(u):
        return (5 + 30 * np.cos(2 * np.pi * (u - 0.3)), 0, 0)

    hop = {
        "body": {"position": track(H, lambda u: (0, 2.0 * np.sin(np.pi * u), 0)),
                 "rotation": track(H, lambda u: (-12 * sw(u, 1, 0.0), 0, 1.5 * sw(u, 1, 0.25)))},
        "head": {"rotation": track(H, lambda u: (6 * sw(u, 1, 0.0), 0, 0))},
        "right_leg": {"rotation": track(H, leg)},
        "left_leg": {"rotation": track(H, leg)},
        "right_foot": {"rotation": track(H, lambda u: (20 * np.cos(2 * np.pi * (u - 0.55)), 0, 0))},
        "left_foot": {"rotation": track(H, lambda u: (20 * np.cos(2 * np.pi * (u - 0.55)), 0, 0))},
        "right_arm": {"rotation": track(H, lambda u: (-20 * np.cos(2 * np.pi * (u - 0.3)), 0, 0))},
        "left_arm": {"rotation": track(H, lambda u: (-20 * np.cos(2 * np.pi * (u - 0.3)), 0, 0))},
        "throat": {"scale": track(H, lambda u: (1, 1 + 0.15 * max(0.0, np.sin(2 * np.pi * u)), 1))},
        "tongue": {"scale": kf((0, hide), (H, hide))},
    }
    L = 2.0
    idle = {  # a slow breath, the throat sac pulsing, the head drifting
        "body": {"position": track(L, lambda u: (0, 0.2 * sw(u, 1), 0)),
                 "rotation": track(L, lambda u: (0.8 * sw(u, 1, 0.2), 1.5 * sw(u, 1), 0))},
        "head": {"rotation": track(L, lambda u: (1.5 * sw(u, 1, 0.3), 5 * sw(u, 1, 0.05), 0))},
        "throat": {"scale": track(L, lambda u: (1, 1 + 0.22 * (0.5 + 0.5 * sw(u, 2, -0.25)),
                                                1 + 0.45 * (0.5 + 0.5 * sw(u, 2, -0.25))))},
        "right_leg": {"rotation": track(L, lambda u: (-6, 0, 0))},
        "left_leg": {"rotation": track(L, lambda u: (-6, 0, 0))},
        "right_arm": {"rotation": track(L, lambda u: (0.6 * sw(u, 1, 0.1), 0, 0))},
        "left_arm": {"rotation": track(L, lambda u: (0.6 * sw(u, 1, 0.6), 0, 0))},
        "tongue": {"scale": kf((0, hide), (L, hide))},
    }
    # Leap: wind-up 0.6 s (a deep crouch, the arms swing back and the throat swells), strike at
    # 0.6 s (the legs kick out and the body launches), flight and landing to 1.2 s, then recovery.
    leap = {
        "body": {"rotation": kf((0, z3), (0.55, (-8, 0, 0)), (0.6, (-8, 0, 0)), (0.7, (-26, 0, 0)),
                                 (0.85, (-8, 0, 0)), (1.1, (14, 0, 0)), (1.2, (10, 0, 0)), (1.7, z3)),
                 "position": kf((0, z3), (0.55, (0, -2.6, 0)), (0.6, (0, -2.6, 0)), (0.7, (0, 1.0, 0)),
                                (0.85, (0, 2.2, 0)), (1.1, (0, 0.4, 0)), (1.2, (0, -2.0, 0)), (1.7, z3))},
        "head": rot((0, z3), (0.6, (8, 0, 0)), (0.7, (-16, 0, 0)), (1.1, (10, 0, 0)), (1.7, z3)),
        "right_leg": rot((0, z3), (0.5, (-50, 0, 0)), (0.6, (-52, 0, 0)), (0.68, (55, 0, 0)),
                         (0.9, (40, 0, 0)), (1.1, (-10, 0, 0)), (1.2, (-40, 0, 0)), (1.7, z3)),
        "left_leg": rot((0, z3), (0.5, (-50, 0, 0)), (0.6, (-52, 0, 0)), (0.68, (55, 0, 0)),
                        (0.9, (40, 0, 0)), (1.1, (-10, 0, 0)), (1.2, (-40, 0, 0)), (1.7, z3)),
        "right_foot": rot((0, z3), (0.6, (30, 0, 0)), (0.68, (-40, 0, 0)), (1.1, (10, 0, 0)),
                          (1.2, (40, 0, 0)), (1.7, z3)),
        "left_foot": rot((0, z3), (0.6, (30, 0, 0)), (0.68, (-40, 0, 0)), (1.1, (10, 0, 0)),
                         (1.2, (40, 0, 0)), (1.7, z3)),
        "right_arm": rot((0, z3), (0.55, (35, 0, 0)), (0.6, (35, 0, 0)), (0.7, (-60, 0, 0)),
                         (0.95, (-30, 0, 0)), (1.15, (-50, 0, 0)), (1.2, (-30, 0, 0)), (1.7, z3)),
        "left_arm": rot((0, z3), (0.55, (35, 0, 0)), (0.6, (35, 0, 0)), (0.7, (-60, 0, 0)),
                        (0.95, (-30, 0, 0)), (1.15, (-50, 0, 0)), (1.2, (-30, 0, 0)), (1.7, z3)),
        "throat": {"scale": kf((0, h3), (0.55, (1, 1.5, 1.8)), (0.62, (1, 1.2, 1.3)), (1.7, h3))},
        "tongue": {"scale": kf((0, hide), (1.7, hide))},
    }
    # Tongue: wind-up 0.5 s (rears up, the throat swells, the mouth is still shut), strike at
    # 0.5 s (the tongue shoots out along Z and the head snaps forward), retracts by 0.9 s.
    tongue = {
        "body": {"rotation": kf((0, z3), (0.4, (-10, 0, 0)), (0.5, (-12, 0, 0)), (0.58, (6, 0, 0)), (1.1, z3)),
                 "position": kf((0, z3), (0.4, (0, -1.2, 0)), (0.5, (0, -1.2, 0)), (0.6, (0, -0.2, 0)),
                                (1.1, z3))},
        "head": rot((0, z3), (0.4, (-18, 0, 0)), (0.5, (-20, 0, 0)), (0.56, (4, 0, 0)), (1.1, z3)),
        "right_leg": rot((0, z3), (0.4, (-12, 0, 0)), (0.6, (-12, 0, 0)), (1.1, z3)),
        "left_leg": rot((0, z3), (0.4, (-12, 0, 0)), (0.6, (-12, 0, 0)), (1.1, z3)),
        "right_arm": rot((0, z3), (0.5, (10, 0, 0)), (1.1, z3)),
        "left_arm": rot((0, z3), (0.5, (10, 0, 0)), (1.1, z3)),
        "throat": {"scale": kf((0, h3), (0.45, (1, 1.5, 1.6)), (0.58, (1, 0.7, 0.7)), (1.1, h3))},
        "tongue": {"scale": kf((0, hide), (0.5, hide), (0.56, (1, 1, 6.0)), (0.66, (1, 1, 6.0)),
                               (0.9, hide), (1.1, hide))},
    }
    hurt = {
        "body": rot((0, z3), (0.08, (-8, 0, 3)), (0.4, z3)),
        "head": rot((0, z3), (0.08, (-10, 6, 0)), (0.4, z3)),
        "throat": {"scale": kf((0, h3), (0.08, (1, 1.3, 1.4)), (0.4, h3))},
        "tongue": {"scale": kf((0, hide), (0.4, hide))},
    }
    return {"idle": (L, True, idle), "hop": (H, True, hop), "leap": (1.7, False, leap),
            "tongue": (1.1, False, tongue), "hurt": (0.4, False, hurt)}


def mutant_bat():
    z3 = (0, 0, 0)

    def flap(L, n, amp, tip=1.3, lag=0.1, steps=16):
        """Both wings and tips beating n times across the clip (positive amp = up-stroke first)."""
        return {
            "right_wing": {"rotation": track(L, lambda u: (0, 0, -amp * sw(u, n, 0.0)), steps)},
            "left_wing": {"rotation": track(L, lambda u: (0, 0, amp * sw(u, n, 0.0)), steps)},
            "right_tip": {"rotation": track(L, lambda u: (0, 0, -amp * tip * sw(u, n, -lag)), steps)},
            "left_tip": {"rotation": track(L, lambda u: (0, 0, amp * tip * sw(u, n, -lag)), steps)},
        }
    L = 1.2
    idle = {  # hovering: a steady wingbeat, the body bobbing against it, the jaw twitching
        "body": {"position": track(L, lambda u: (0, -0.6 * sw(u, 2, 0.0), 0)),
                 "rotation": track(L, lambda u: (4 + 2 * sw(u, 2, 0.2), 0, 2 * sw(u, 1, 0.3)))},
        "head": {"rotation": track(L, lambda u: (1.5 * sw(u, 2, 0.4), 8 * sw(u, 1, 0.1), 0))},
        "jaw": {"rotation": track(L, lambda u: (3 + 3 * sw(u, 3, 0.0), 0, 0))},
        "right_leg": {"rotation": track(L, lambda u: (-10 + 4 * sw(u, 2, 0.5), 0, 0))},
        "left_leg": {"rotation": track(L, lambda u: (-10 + 4 * sw(u, 2, 0.5), 0, 0))},
        **flap(L, 2, 26),
    }
    F = 0.5
    fly = {  # fast flight: a nose-down body, quick full wingbeats, the claws tucked back
        "body": {"position": track(F, lambda u: (0, -0.8 * sw(u, 1, 0.0), 0)),
                 "rotation": track(F, lambda u: (12 + 2 * sw(u, 1, 0.25), 0, 1.5 * sw(u, 1, 0.1)))},
        "head": {"rotation": track(F, lambda u: (-8 + 1.5 * sw(u, 1, 0.3), 0, 0))},
        "jaw": {"rotation": kf((0, (2, 0, 0)), (F, (2, 0, 0)))},
        "right_leg": {"rotation": kf((0, (45, 0, 0)), (F, (45, 0, 0)))},
        "left_leg": {"rotation": kf((0, (45, 0, 0)), (F, (45, 0, 0)))},
        **flap(F, 1, 38, tip=1.3, lag=0.12),
    }
    # Swoop: wind-up 0.5 s (the bat rears up, wings thrown high and fluttering, claws curled),
    # strike at 0.5 s (a steep dive: nose down, wings swept back, claws thrown forward),
    # recovery to 1.1 s.
    swoop = {
        "body": {"rotation": kf((0, (4, 0, 0)), (0.25, (-30, 0, 0)), (0.46, (-36, 0, 0)), (0.5, (-36, 0, 0)),
                                 (0.6, (62, 0, 0)), (0.8, (40, 0, 0)), (1.1, (4, 0, 0))),
                 "position": kf((0, z3), (0.46, (0, 2.0, 0)), (0.5, (0, 2.0, 0)), (0.6, (0, -2.0, 0)),
                                (1.1, z3))},
        "head": rot((0, z3), (0.46, (-12, 0, 0)), (0.5, (-12, 0, 0)), (0.6, (16, 0, 0)), (1.1, z3)),
        "jaw": rot((0, (3, 0, 0)), (0.5, (3, 0, 0)), (0.6, (38, 0, 0)), (0.85, (20, 0, 0)), (1.1, (3, 0, 0))),
        "right_leg": rot((0, (-10, 0, 0)), (0.46, (30, 0, 0)), (0.5, (30, 0, 0)), (0.6, (-70, 0, 0)),
                         (0.85, (-50, 0, 0)), (1.1, (-10, 0, 0))),
        "left_leg": rot((0, (-10, 0, 0)), (0.46, (30, 0, 0)), (0.5, (30, 0, 0)), (0.6, (-70, 0, 0)),
                        (0.85, (-50, 0, 0)), (1.1, (-10, 0, 0))),
        "right_wing": {"rotation": kf((0, z3), (0.12, (0, 0, -46)), (0.22, (0, 0, -20)), (0.32, (0, 0, -52)),
                                      (0.42, (0, 0, -28)), (0.5, (0, 0, -52)), (0.6, (0, -34, 34)),
                                      (0.85, (0, -20, 22)), (1.1, z3))},
        "left_wing": {"rotation": kf((0, z3), (0.12, (0, 0, 46)), (0.22, (0, 0, 20)), (0.32, (0, 0, 52)),
                                     (0.42, (0, 0, 28)), (0.5, (0, 0, 52)), (0.6, (0, 34, -34)),
                                     (0.85, (0, 20, -22)), (1.1, z3))},
        "right_tip": {"rotation": kf((0, z3), (0.12, (0, 0, -60)), (0.22, (0, 0, -24)), (0.32, (0, 0, -64)),
                                     (0.42, (0, 0, -34)), (0.5, (0, 0, -64)), (0.6, (0, 0, 58)),
                                     (0.85, (0, 0, 36)), (1.1, z3))},
        "left_tip": {"rotation": kf((0, z3), (0.12, (0, 0, 60)), (0.22, (0, 0, 24)), (0.32, (0, 0, 64)),
                                    (0.42, (0, 0, 34)), (0.5, (0, 0, 64)), (0.6, (0, 0, -58)),
                                    (0.85, (0, 0, -36)), (1.1, z3))},
    }
    # Screech: wind-up 0.7 s (the head rears back, the jaw yawns, the wings flare wide), strike at
    # 0.7 s (the head snaps forward, the jaw gapes and the whole body shudders), recovery to 1.4 s.
    SC = 1.4

    def ramp(t):
        return min(1.0, t / 0.6) * (1 - max(0.0, (t - 1.1) / 0.3))

    def quiver(t, amp, period):
        return amp * np.sin(2 * np.pi * t / period) if 0.7 <= t < 1.1 else 0.0

    screech = {
        "body": {"rotation": kf((0, (4, 0, 0)), (0.6, (-16, 0, 0)), (0.7, (-16, 0, 0)), (0.78, (-6, 0, 0)),
                                 (1.4, (4, 0, 0))),
                 "position": tt(SC, lambda t: (quiver(t, 0.5, 0.07), quiver(t, 0.3, 0.09), 0), 28)},
        "head": rot((0, z3), (0.6, (-30, 0, 0)), (0.7, (-32, 0, 0)), (0.78, (10, 0, 0)), (1.1, (4, 0, 0)), (1.4, z3)),
        "jaw": rot((0, (3, 0, 0)), (0.3, (14, 0, 0)), (0.6, (36, 0, 0)), (0.7, (44, 0, 0)), (1.1, (40, 0, 0)),
                   (1.4, (3, 0, 0))),
        "right_leg": rot((0, (-10, 0, 0)), (0.7, (10, 0, 0)), (1.4, (-10, 0, 0))),
        "left_leg": rot((0, (-10, 0, 0)), (0.7, (10, 0, 0)), (1.4, (-10, 0, 0))),
        "right_wing": {"rotation": tt(SC, lambda t: (0, -8 * ramp(t), -(30 * ramp(t) + quiver(t, 7, 0.08))), 28)},
        "left_wing": {"rotation": tt(SC, lambda t: (0, 8 * ramp(t), 30 * ramp(t) + quiver(t, 7, 0.08)), 28)},
        "right_tip": {"rotation": tt(SC, lambda t: (0, 0, -24 * ramp(t)), 28)},
        "left_tip": {"rotation": tt(SC, lambda t: (0, 0, 24 * ramp(t)), 28)},
    }
    hurt = {
        "body": rot((0, (4, 0, 0)), (0.08, (-10, 0, 4)), (0.4, (4, 0, 0))),
        "head": rot((0, z3), (0.08, (-12, 8, 0)), (0.4, z3)),
        "jaw": rot((0, (3, 0, 0)), (0.08, (30, 0, 0)), (0.4, (3, 0, 0))),
        "right_wing": rot((0, z3), (0.08, (0, 0, -30)), (0.4, z3)),
        "left_wing": rot((0, z3), (0.08, (0, 0, 30)), (0.4, z3)),
    }
    return {"idle": (L, True, idle), "fly": (F, True, fly), "swoop": (1.1, False, swoop),
            "screech": (SC, False, screech), "hurt": (0.4, False, hurt)}


ANIMATIONS = {"kraab": kraab, "vilgax": vilgax, "vilgax_drone": vilgax_drone, "zs_skayr": zs_skayr,
              "null_void_prisoner": null_void_prisoner, "null_guardian": null_guardian,
              "lepidopterran": lepidopterran, "prison_warden": prison_warden,
              "omnitrix_cow": omnitrix_cow, "forever_knight": forever_knight, "techadon": techadon,
              "mutant_frog": mutant_frog, "mutant_bat": mutant_bat}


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
