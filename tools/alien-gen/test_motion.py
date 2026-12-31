"""Numeric checks on the exported creature and alien clips. Usage: python3 test_motion.py   (exit code 1 on a failure)

Reads the JSON the game loads, poses it as GeckoLib does, and checks what the eye catches first:
feet that skid or sink, loops that jump, one-shot clips that do not return to the idle pose, joints that snap,
strikes that land away from the tick the entity deals its damage on, and bones a clip names but the model lacks.
"""
import json
import math
import sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np

sys.argv = sys.argv[:1]
import alien_clips
import aliens
import animate
import clips
import creatures
import rustbucket
from export_creatures import ASSETS
from motion import Rig

# clip speeds in blocks per tick; they must match the constants in the entity classes
GAIT = {("vilgax", "walk"): 0.17, ("vilgax", "run"): 0.24, ("null_void_prisoner", "walk"): 0.138,
        ("prison_warden", "walk"): 0.127, ("forever_knight", "walk"): 0.117, ("forever_knight", "run"): 0.154,
        ("techadon", "walk"): 0.088, ("omnitrix_cow", "walk"): 0.088, ("omnitrix_cow", "gallop"): 0.345, ("kraab", "walk"): 0.16,
        ("lucubra", "walk"): 0.19, ("esoterica", "walk"): 0.13,
        ("plumber", "walk"): 0.09}
FEET = {"omnitrix_cow": [f"{s}_{e}_hoof" for s in ("right", "left") for e in ("front", "hind")],
        "kraab": [f"lowerLeg{i}" for i in range(1, 5)],
        "lucubra": [f"{s}_{e}_foot" for s in ("right", "left") for e in ("front", "hind")]}
# (creature, clip): (wind-up ticks before the damage, transition ticks, bone whose tip strikes)
STRIKES = {("vilgax", "melee"): (10, 3, "right_forearm"), ("vilgax", "slam"): (16, 3, "right_forearm"),
           ("null_void_prisoner", "attack"): (8, 2, "right_forearm"), ("prison_warden", "attack"): (12, 3, "baton"),
           ("forever_knight", "slash"): (10, 2, "sword"), ("techadon", "stomp"): (14, 2, "right_foot"),
           ("kraab", "claw"): (8, 3, "leftArm2"), ("vilgax_drone", "strike"): (8, 2, "body"),
           ("lepidopterran", "bite"): (6, 2, "head"), ("null_guardian", "bump"): (8, 3, "body"),
           ("mutant_bat", "swoop"): (10, 2, "head"), ("sixsix", "blades"): (12, 2, "right_blade"),
           ("lucubra", "leap"): (12, 2, "head"), ("esoterica", "bolt"): (16, 2, "left_forearm"),
           ("esoterica", "dagger"): (10, 2, "dagger"), ("diagon_tentacle", "slam"): (27, 2, "tip"),
           ("diagon_colossus", "slam"): (24, 2, "c_right_hand"), ("diagon_colossus", "lightning"): (30, 2, "c_right_hand"),
           ("diagon_colossus", "wave"): (20, 2, "c_right_hand"), ("diagon_serpent", "bite"): (10, 2, "head"),
           ("diagon_serpent", "lightning"): (30, 2, "right_hand"), ("diagon_serpent", "rain"): (40, 2, "right_hand"),
           ("diagon_serpent", "blink"): (10, 2, "head"),
           # the player's clips start on the tick the power does, with no transition
           ("waybig", "stomp"): (12, 0, "right_foot"), ("ripjaws", "tail_sweep"): (5, 0, "tail")}
# Diagon's tentacle: its hit boxes follow data/bentenmod/diagon_tentacle/arc.json, so its joints must too.
# clip: (transition ticks, px a joint may stray; the loose ones carry the waves that whip through them)
ARC_CLIPS = {"emerge": (0, 14.0), "slam": (2, 6.0), "stuck": (2, 9.0), "rise": (2, 7.0), "submerge": (2, 12.0)}
# states that hand over to each other, and clips that lie on the floor on purpose
HANDOVER = (("slam", "stuck"), ("stuck", "rise"), ("rise", "idle"), ("emerge", "idle"))
LIES_DOWN = {("diagon_tentacle", c) for c in ("slam", "stuck", "submerge")} | {("diagon_colossus", "crack")}
GROUNDED = {"vilgax", "null_void_prisoner", "prison_warden", "forever_knight", "techadon", "omnitrix_cow",
            "lucubra", "esoterica", "plumber"}
for _n in alien_clips.STYLE:
    GAIT[_n, "walk"], GAIT[_n, "run"] = alien_clips.WALK, alien_clips.SPRINTERS.get(_n, alien_clips.RUN)
    GROUNDED.add(_n)
GAIT["wildmutt", "walk"] = GAIT["stinkfly", "walk"] = alien_clips.WALK
GAIT["wildmutt", "run"] = alien_clips.RUN + 0.05
FEET["wildmutt"] = FEET["stinkfly"] = [f"{s}_{e}" for s in ("right", "left") for e in ("hand", "foot")]
AIRBORNE = {"jump", "fly", "roll", "pounce", "leap", "dive", "latched"}  # latched clings to a head
FPS = 60


# the clip each power plays; FourArmsActions maps the same names
POWER_CLIPS = {"fireball": "fire", "crystal_shard_volley": "shoot", "slime_spit": "spit", "ground_slam": "slam", "dash": "dash",
               "pounce": "pounce", "lunge_bite": "bite", "emp_pulse": "pulse", "phase": "phase", "analyse": "analyse",
               "vine_grab": "whip", "ditto_split": "split", "eye_beam": "beam", "thunder_clap": "clap", "cosmic_ray": "charge",
               "howl": "howl", "bandage_grab": "grab", "lightning_strike": "strike", "cannon_roll": "roll",
               "flame_jet": "flame_jet", "tail_sweep": "tail_sweep", "stomp": "stomp", "ice_beam": "ice_beam",
               "seed_bombs": "seed_bombs", "tornado_spin": "tornado_spin", "leap": "leap", "dive": "dive",
               "shell_guard": "shell_guard", "climb_and_hide": "climb_and_hide", "slip_past": "slip_past",
               "magnetic_pull": "magnetic_pull", "crystal_wall": "crystal_wall", "scent_track": "scent_track", "scare": "scare",
               "take_over": "take_over", "recall_clones": "recall_clones"}


def power_clip_missing(name, anims):
    data = json.loads((ASSETS.parents[1] / f"data/bentenmod/aliens/{name}.json").read_text())
    used = [data[k]["type"].split(":")[-1] for k in ("power", "secondary_power") if k in data]
    return [f"{name}: no clip for its power {p}" for p in used if POWER_CLIPS.get(p) not in anims]


def load(name):
    alien = name in aliens.ALIENS
    anims = json.loads((ASSETS / f"animations/{'' if alien else 'entity/'}{name}.animation.json").read_text())["animations"]
    geo = json.loads((ASSETS / f"geo/{'alien' if alien else 'entity'}/{name}.geo.json").read_text())["minecraft:geometry"][0]
    if name == "kraab":
        rig = clips.crab_rig()
        solid = {b["name"]: box([(-c["origin"][0] - c["size"][0], *c["origin"][1:]) for c in b["cubes"]],
                                [c["size"] for c in b["cubes"]]) for b in geo["bones"]}
    else:
        model = (aliens.ALIENS if alien else creatures.CREATURES)[name]()
        rig, solid = Rig.of(model), clips.corners(model)
    return {k.split(".")[-1]: v for k, v in anims.items()}, {b["name"] for b in geo["bones"]}, rig, solid


def box(origins, sizes):
    return np.array([[o[0] + i * s[0], o[1] + j * s[1], o[2] + k * s[2]] for o, s in zip(origins, sizes)
                     for i in (0, 1) for j in (0, 1) for k in (0, 1)], float)


def poses(rig, clip, times, loop):
    """World (R, t) of every bone at each time, from the JSON keys."""
    out = []
    for t in times:
        pose = animate.sample(clip, float(t), loop)
        pos = pose.pop("_pos", {})
        pose.pop("_scl", None)
        out.append(rig.fk({b: np.array(r) * (-1, -1, 1) for b, r in pose.items() if b in rig.pivot}, pos))
    return out


def tentacle_arc_check(anims, rig, solid):
    bad, info = [], []
    joints = [f"seg_{i}" for i in range(8)] + ["tip"]
    for short, (transition, allowed) in ARC_CLIPS.items():
        clip = anims[short]
        ticks = np.arange(transition, clip["animation_length"] * 20 + transition + 0.01)
        P = poses(rig, clip, (ticks - transition) / 20, False)
        worst, at = 0.0, 0
        for tick, w in zip(ticks, P):
            want = clips.tentacle_joints(*clips.tentacle_pose(short, tick))
            for bone, (forward, up) in zip(joints, want):
                p = w[bone][0] @ rig.pivot[bone] + w[bone][1]
                off = float(np.linalg.norm(p - (0.0, up, -forward)))
                if off > worst:
                    worst, at = off, tick
        info.append(f"diagon_tentacle.{short}: joints within {worst:.1f}px of the hit boxes (tick {at:.0f})")
        if worst > allowed:
            bad.append(f"diagon_tentacle.{short}: a joint is {worst:.1f}px off the hit boxes at tick {at:.0f}")
        if short in ("slam", "stuck", "rise"):
            deep = min((solid[b] @ w[b][0].T + w[b][1])[:, 1].min() for w in P for b in solid if b != "base")
            info.append(f"diagon_tentacle.{short}: lowest point {deep:.1f}px")
            if deep < -7.0:
                bad.append(f"diagon_tentacle.{short}: sinks {-deep:.1f}px into the floor")
    ends = {}
    for short in {c for pair in HANDOVER for c in pair}:
        clip = anims[short]
        ends[short] = poses(rig, clip, (0.0, clip["animation_length"]), False)
    for a, b in HANDOVER:
        gap = max(float(np.linalg.norm((ends[a][1][j][0] @ rig.pivot[j] + ends[a][1][j][1])
                                       - (ends[b][0][j][0] @ rig.pivot[j] + ends[b][0][j][1]))) for j in joints)
        if gap > 6.0:
            bad.append(f"diagon_tentacle: {a} ends {gap:.1f}px away from where {b} starts")
    return bad, info


def diagon_check(name, anims, rig, solid):
    """Clip lengths match DiagonEntity's ticks, limbs meet the floor, and the colossus hands over to the serpent."""
    bad, info = [], []
    lengths = {c: (sum(v) - clips.DIAGON_LEAD * 20) / 20 for c, v in clips.DIAGON_ATTACKS.items()}
    lengths.update(crack=clips.CRACK_TICKS / 20, emerge=clips.EMERGE_TICKS / 20,
                   death=clips.DIAGON_DEATH_TICKS / 20 - 0.15)
    for short, clip in anims.items():
        if short in lengths and abs(clip["animation_length"] - lengths[short]) > 0.02:
            bad.append(f"{name}.{short}: lasts {clip['animation_length']}s, the entity needs {lengths[short]:.2f}s")
    lowest = lambda P, bones: min((solid[b] @ w[b][0].T + w[b][1])[:, 1].min() for w in P for b in bones)
    frames = lambda short, times: poses(rig, anims[short], times, False)
    every = lambda short: frames(short, np.linspace(0, anims[short]["animation_length"], 61))
    if name == "diagon_colossus":
        hands = [f"c_{s}_hand" for s in ("right", "left")]
        for short in ("idle", "slam", "lightning", "wave"):
            deep = lowest(every(short), hands)
            info.append(f"{name}.{short}: hands come down to {deep:.1f}px")
            if deep < -5.0:
                bad.append(f"{name}.{short}: a hand sinks {-deep:.1f}px into the floor")
        hit = (clips.DIAGON_ATTACKS["slam"][0] - 2) / 20
        for hand in hands:
            height = lowest(frames("slam", [hit]), [hand])
            if height > 8.0:
                bad.append(f"{name}.slam: {hand} is still {height:.1f}px above the floor on the impact tick")
        other, _, serpent_rig, _ = load("diagon_serpent")
        end = frames("crack", [anims["crack"]["animation_length"]])[0]
        start = poses(serpent_rig, other["emerge"], [0.0], False)[0]
        gap = max(float(np.linalg.norm((end["core_" + b][0] @ rig.pivot["core_" + b] + end["core_" + b][1])
                                       - (start[b][0] @ serpent_rig.pivot[b] + start[b][1])))
                  for b in serpent_rig.pivot if b != "root")
        info.append(f"{name}.crack: ends {gap:.1f}px from where diagon_serpent.emerge starts")
        if gap > 1.0:
            bad.append(f"{name}.crack: the serpent inside ends {gap:.1f}px away from where emerge starts")
    else:
        feet = [f"leg{k}_{j}" for k in range(3) for j in (2, 3, 4)]
        for short in anims:
            P = every(short)
            deep = lowest(P, feet)
            if short != "death" and deep < -5.0:
                bad.append(f"{name}.{short}: a tentacle sinks {-deep:.1f}px into the floor")
            if short in ("idle", "glide"):
                high = max(lowest([w], feet) for w in P)
                info.append(f"{name}.{short}: tentacles between {deep:.1f}px and {high:.1f}px off the floor")
                if high > 4.0:
                    bad.append(f"{name}.{short}: floats {high:.1f}px above the floor")
    return bad, info


def vehicle_check(name, anims, rig):
    """The Rustbucket: the bones and clips the renderer names, its size, and what its riders need clear."""
    bad, info = [], []
    model = creatures.CREATURES[name]()
    bones = {"body", "steer_fl", "steer_fr", "wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr", "steering_wheel",
             "panel_left", "panel_right", "emitter_left", "emitter_right", "ram", "thruster_left", "thruster_right",
             "thruster_rear", "missile_pod", "dish_a", "dish_b", "antenna_a", "antenna_b"}
    if bones - set(rig.pivot):
        bad.append(f"{name}: no bones {sorted(bones - set(rig.pivot))}")
    if {"idle", "panels_open", "ram_out", "thrusters_out", "wreck"} - set(anims):
        bad.append(f"{name}: clips are {sorted(anims)}")

    def corners(c):
        pts = np.array([(x, y, z) for x in (c.lo[0], c.hi[0]) for y in (c.lo[1], c.hi[1]) for z in (c.lo[2], c.hi[2])])
        if c.rot:
            R, t = c.turn()
            pts = pts @ R.T + t
        return pts

    solid = {}
    for c in model.cubes:
        solid.setdefault(c.bone, []).extend(corners(c))
    solid = {b: np.array(v) for b, v in solid.items()}
    loose = ("dish_", "antenna_")
    lo = np.min([v.min(0) for b, v in solid.items() if not b.startswith(loose)], axis=0)
    hi = np.max([v.max(0) for b, v in solid.items() if not b.startswith(loose)], axis=0)
    info.append(f"{name}: {len(model.cubes)} cubes, x {lo[0]:.1f}..{hi[0]:.1f}, y {lo[1]:.1f}..{hi[1]:.1f}, "
                f"z {lo[2]:.1f}..{hi[2]:.1f}")
    if lo[0] < -28.4 or hi[0] > 28.4 or lo[1] < -0.01 or hi[1] > 49.61 or lo[2] < -61.01 \
            or hi[2] > 60.81:
        bad.append(f"{name}: outside its size limits")
    if max(v[:, 1].max() for v in solid.values()) > 55.61:
        bad.append(f"{name}: a dish or antenna reaches more than 6px above the roof")

    for x, z in rustbucket.SEATS:
        room = np.array([x - 4.0, 19.01, z - 4.0]), np.array([x + 4.0, 46.0, z + 4.0])
        for c in model.cubes:
            p = corners(c)
            if c.bone != "missile_pod" and (p.min(0) < room[1]).all() and (p.max(0) > room[0]).all():
                bad.append(f"{name}: a {c.bone} cube at {c.lo.tolist()} is inside the seat at {x}, {z}")

    eye = np.array([rustbucket.SEATS[0][0], rustbucket.EYE, rustbucket.SEATS[0][1]])
    blocked = set()
    for up in np.linspace(-15, 25, 21):
        for turn in np.linspace(-25, 45, 29):
            # angles off straight ahead as the screen shows them, so the glass's edges stay straight
            ray = np.array([math.tan(math.radians(turn)), math.tan(math.radians(up)), -1.0])
            for c in model.cubes:
                start, aim = eye, ray
                if c.rot:
                    R, t = c.turn()
                    start, aim = R.T @ (eye - t), R.T @ ray
                aim = np.where(np.abs(aim) < 1e-9, 1e-9, aim)
                t1, t2 = (c.lo - start) / aim, (c.hi - start) / aim
                if max(np.minimum(t1, t2).max(), 0) <= np.maximum(t1, t2).min():
                    blocked.add((c.bone, tuple(c.lo.tolist()), int(up), int(turn)))
    if blocked:
        bad.append(f"{name}: the driver's view ahead is blocked, first by {sorted(blocked)[0]}")

    for short, clip in anims.items():
        used = set(clip["bones"])
        own = {"panels_open": ("panel_", "emitter_"), "ram_out": ("ram",), "thrusters_out": ("thruster_",),
               "idle": ("body", "antenna_", "dish_")}.get(short)
        if own and any(not b.startswith(own) for b in used):
            bad.append(f"{name}.{short}: moves {sorted(used)}")
        if short != "idle":
            ticks = clip["animation_length"] * 20
            if clip.get("loop") != "hold_on_last_frame" or not 8 <= ticks <= 12:
                bad.append(f"{name}.{short}: should play once in 8 to 12 ticks and hold, takes {ticks:.0f}")
    low = min((solid[b] @ w[b][0].T + w[b][1])[:, 1].min() for b in solid if not b.startswith(("steer", "wheel"))
              for w in poses(rig, anims["wreck"], (anims["wreck"]["animation_length"],), False))
    info.append(f"{name}.wreck: the body's lowest point is {low:.1f}px up")
    if low < 0:
        bad.append(f"{name}.wreck: the body goes through the floor")
    return bad, info


def check(name):
    bad, info = [], []
    anims, geo_bones, rig, solid = load(name)
    if name in aliens.ALIENS:
        bad += power_clip_missing(name, anims)
    if set(rig.pivot) - {"root"} != geo_bones - {"root"}:
        bad.append(f"{name}: the geo file and the model disagree on bones; run export_creatures.py {name}")
    low = lambda w, b: solid[b] @ w[b][0].T + w[b][1]
    start = {}
    for short, clip in anims.items():
        tag, L, loop = f"{name}.{short}", clip["animation_length"], clip.get("loop") is True
        missing = set(clip["bones"]) - set(rig.pivot)
        if missing:
            bad.append(f"{tag}: no such bones {sorted(missing)}")
        times = np.linspace(0, L, int(round(L * FPS)) + 1)
        P = poses(rig, clip, times, False)
        spot = {b: np.array([low(w, b).mean(0) for w in P]) for b in solid}
        start[short] = {b: s[0] for b, s in spot.items()}
        dt = times[1]
        if loop:
            for b, s in spot.items():
                gap = np.linalg.norm(s[-1] - s[0])
                kink = np.linalg.norm((s[1] - s[0]) - (s[-1] - s[-2])) / dt
                typical = np.linalg.norm(np.diff(s, 2, axis=0), axis=1).max() / dt
                if gap > 0.06:
                    bad.append(f"{tag}: {b} jumps {gap:.2f}px at the loop")
                if kink > 2 * typical + 10:  # a heavy landing is a real jolt; allow twice the worst one inside the clip
                    bad.append(f"{tag}: {b} changes speed by {kink:.0f}px/s at the loop")
        # no joint may flip: the turn between two frames stays below 60 degrees
        for b in rig.pivot:
            rel = [w[b][0] if not rig.parent[b] else w[rig.parent[b]][0].T @ w[b][0] for w in P]
            turn = max(math.degrees(math.acos(np.clip((np.trace(p.T @ q) - 1) / 2, -1, 1))) for p, q in zip(rel, rel[1:]))
            if turn > (65 if name in aliens.ALIENS else 60) and short != "roll":
                bad.append(f"{tag}: {b} turns {turn:.0f} degrees in one frame")
        if name in GROUNDED and short not in AIRBORNE:
            deep, where = min((low(w, b)[:, 1].min(), b) for w in P for b in solid)
            # a hand or shield half sunk under a fallen body is out of sight; the warden drives his baton in
            size = max(1.0, max(p[1] for p in rig.pivot.values()) / 36)
            if deep < -(4.0 if short == "death" or tag == "prison_warden.summon" else 1.6) * size:
                bad.append(f"{tag}: {where} is {-deep:.1f}px under the floor")
        if (name, short) in GAIT:
            v = GAIT[name, short] * 320
            for foot in FEET.get(name, ["right_foot", "left_foot"]):
                sole = solid[foot][solid[foot][:, 1] < solid[foot][:, 1].min() + 0.01]
                if name == "kraab":  # a pointed leg turns about the middle of its tip
                    sole = sole.mean(0, keepdims=True)
                pts = np.array([sole @ w[foot][0].T + w[foot][1] for w in P])
                slip, steps = [], 0
                for a, b in zip(pts, pts[1:]):
                    k = int(np.argmin(a[:, 1] + b[:, 1]))
                    if a[k, 1] < 0.12 and b[k, 1] < 0.12:
                        slip.append(np.hypot(b[k, 0] - a[k, 0], (b[k, 2] - a[k, 2]) - v * dt) / dt / 320)
                        steps += 1
                if not steps:
                    bad.append(f"{tag}: {foot} never touches the ground")
                    continue
                # a scurrying foot is down for two or three frames, so its landing frame says little
                worst = float(np.percentile(slip, 90 if steps * dt > 0.1 else 50))
                info.append(f"{tag}: {foot} down {steps / len(P):.0%}, slips {worst:.3f} blocks/tick")
                # players run twice as fast as mobs, on legs as short as 4 px: allow them a share of that speed
                if worst > (0.35 * GAIT[name, short] if name in aliens.ALIENS else 0.03):
                    bad.append(f"{tag}: {foot} skids at {worst:.3f} blocks/tick")
        if (name, short) in STRIKES:
            wind, transition, bone = STRIKES[name, short]
            speed = np.linalg.norm(np.diff(spot[bone], axis=0), axis=1) / dt
            after = times[:-1] * 20 + transition
            window = np.abs(after - wind) <= 2.5
            info.append(f"{tag}: strike fastest at tick {after[np.argmax(speed)]:.1f}, damage at {wind}")
            if speed[window].max() < 0.9 * speed.max():
                bad.append(f"{tag}: fastest at tick {after[np.argmax(speed)]:.1f} but the damage is at {wind}")
        if name != "rustbucket" and not loop and short not in ("death", "graze") and "idle" in start and (name, short) not in LIES_DOWN:
            off = max(np.linalg.norm(spot[b][-1] - start["idle"][b]) for b in spot if b not in ("tongue", "charge"))
            if off > 3.5 * max(1.0, max(p[1] for p in rig.pivot.values()) / 36):  # a giant's pixels are small
                bad.append(f"{tag}: ends {off:.1f}px away from the idle pose")
    if name in ("diagon_colossus", "diagon_serpent"):
        more_bad, more_info = diagon_check(name, anims, rig, solid)
        bad, info = bad + more_bad, info + more_info
    if name == "rustbucket":
        more_bad, more_info = vehicle_check(name, anims, rig)
        bad, info = bad + more_bad, info + more_info
    if name == "diagon_tentacle":
        more_bad, more_info = tentacle_arc_check(anims, rig, solid)
        bad, info = bad + more_bad, info + more_info
    return bad, info


if __name__ == "__main__":
    with ProcessPoolExecutor(4) as pool:
        results = list(pool.map(check, [*clips.ANIMATIONS, *aliens.ALIENS]))
    for _, info in results:
        print("\n".join(info)) if info else None
    failures = [b for bad, _ in results for b in bad]
    print("\n".join("FAIL " + f for f in failures) or f"OK: {len(results)} models")
    sys.exit(bool(failures))
