"""Motion toolkit for the creature clips: eased pose keys, planted feet, and simulated follow-through.

Clips are authored as dense samples (30 per second) and thinned on export, because GeckoLib only
interpolates linearly between keyframes: a handful of far-apart keys is what makes a mob look robotic.

Conventions (checked against GeckoLib 4.8.4: BakedAnimationsAdapter, RenderUtils.rotateMatrixAroundBone)
  The model faces -Z, +X is its right hand, +Y is up. A clip rotation (rx, ry, rz) in degrees is applied
  as Rz(rz) * Ry(-ry) * Rx(-rx), so on this rig:
    rx > 0  torso leans forward, a hanging limb swings back
    ry > 0  turns to its right (the right shoulder goes back)
    rz > 0  a hanging limb moves towards +X, a torso tips towards -X
  Positions here are in px with +X right; the exporter flips X for the file.
"""
import json
import math
import re

import numpy as np

from engine import rot_matrix

FPS = 30
Z3 = (0.0, 0.0, 0.0)


# ------------------------------------------------------------------ rotations and interpolation
def clip_matrix(r):
    return rot_matrix(-r[0], -r[1], r[2])


def matrix_clip(R):
    """Clip rotation (degrees) of a matrix; the inverse of clip_matrix."""
    y = math.asin(max(-1.0, min(1.0, -R[2, 0])))
    x = math.atan2(R[2, 1], R[2, 2])
    z = math.atan2(R[1, 0], R[0, 0])
    return np.degrees([-x, -y, z])


def smooth(x):
    x = np.clip(x, 0.0, 1.0)
    return x * x * (3 - 2 * x)


def wave(u, n=1, phase=0.0):
    return np.sin(2 * np.pi * (n * u + phase))


def pchip(ts, vs, t, periodic=0.0):
    """Monotone cubic through the keys: eases in and out of every extreme and never overshoots a key.

    periodic > 0 is the clip length of a loop: the keys repeat with that period.
    """
    ts, vs = np.asarray(ts, float), np.asarray(vs, float)
    if len(ts) == 1:
        return np.repeat(vs, len(t), axis=0)
    if periodic:
        if ts[-1] >= periodic - 1e-9:  # the closing key repeats the first one
            ts, vs = ts[:-1], vs[:-1]
        ts = np.concatenate([ts - periodic, ts, ts + periodic])
        vs = np.concatenate([vs, vs, vs])
    h = np.diff(ts)[:, None]
    d = np.diff(vs, axis=0) / h
    m = np.zeros_like(vs)
    w1, w2 = 2 * h[1:] + h[:-1], h[1:] + 2 * h[:-1]
    same = d[:-1] * d[1:] > 0
    with np.errstate(divide="ignore", invalid="ignore"):
        hm = (w1 + w2) / (w1 / d[:-1] + w2 / d[1:])
    m[1:-1] = np.where(same, hm, 0.0)
    i = np.clip(np.searchsorted(ts, t, side="right") - 1, 0, len(ts) - 2)
    s = np.clip((t - ts[i]) / h[i, 0], 0, 1)[:, None]
    hh = h[i]
    return ((1 + 2 * s) * (1 - s) ** 2 * vs[i] + s * (1 - s) ** 2 * hh * m[i]
            + s * s * (3 - 2 * s) * vs[i + 1] + s * s * (s - 1) * hh * m[i + 1])


# ------------------------------------------------------------------ rig
class Rig:
    """Pivots, parents and rest rotations (clip degrees) of a model's bones, parents first."""

    def __init__(self, bones):
        self.pivot = {b: np.array(p, float) for b, (p, _, _) in bones.items()}
        self.parent = {b: par for b, (_, par, _) in bones.items()}
        self.rest = {b: np.array(r, float) for b, (_, _, r) in bones.items()}

    @classmethod
    def of(cls, model):
        return cls({b.name: (b.pivot, b.parent, Z3) for b in model.bones.values()})

    def fk(self, rot, pos):
        """World (R, t) of every bone, for per-bone clip rotations and px offsets."""
        out = {}
        for b, par in self.parent.items():
            r = self.rest[b] + np.asarray(rot.get(b, Z3), float)
            R = clip_matrix(r)
            t = self.pivot[b] - R @ self.pivot[b] + np.asarray(pos.get(b, Z3), float)
            if par:
                PR, Pt = out[par]
                R, t = PR @ R, PR @ t + Pt
            out[b] = (R, t)
        return out


class Leg:
    """A two-bone leg with a foot: hip, knee and ankle share X and Z in the rest pose.

    pair is the prefix of a quadruped's front or hind pair; bend = -1 folds the joint backwards (a hock).
    """

    def __init__(self, rig, side, heel, toe, thigh="leg", shin="shin", foot="foot", pair="", bend=1):
        self.side, self.key, self.bend = side, f"{side}{pair}", bend
        thigh, shin, foot = (pair[1:] + "_" * bool(pair) + n for n in (thigh, shin, foot))
        self.names = [f"{side}_{n}" for n in (thigh, shin, foot)]
        self.hip, self.knee, self.ankle = (rig.pivot[n] for n in self.names)
        self.a, self.b = self.hip[1] - self.knee[1], self.knee[1] - self.ankle[1]
        self.heel, self.toe = heel, toe  # Z of the sole's back and front edge, relative to the ankle

    def roll(self, pitch):
        """Ankle offset when the foot rolls: over the toe for pitch > 0 (heel up), over the heel below 0."""
        k = np.array([0.0, -self.ankle[1], self.toe if pitch > 0 else self.heel])
        return k - rot_matrix(-pitch, 0, 0) @ k

    def solve(self, R, t, ankle, pitch, yaw):
        """Clip rotations of thigh, shin and foot that put the ankle at a world point; also the miss in px."""
        d = R.T @ (ankle - (R @ self.hip + t))
        full = self.a + self.b
        dist = float(np.linalg.norm(d))
        L = min(dist, full * 0.9995)
        phi = math.atan2(d[0], -d[1])
        drop = math.hypot(d[0], d[1])
        aim = math.atan2(-d[2], drop)
        bend = math.acos(np.clip((self.a ** 2 + L * L - self.b ** 2) / (2 * self.a * L), -1, 1))
        inner = math.acos(np.clip((self.a ** 2 + self.b ** 2 - L * L) / (2 * self.a * self.b), -1, 1))
        thigh = np.array([-math.degrees(aim + self.bend * bend), 0.0, math.degrees(phi)])
        shin = np.array([self.bend * (180.0 - math.degrees(inner)), 0.0, 0.0])
        want = rot_matrix(0, -yaw, 0) @ rot_matrix(-pitch, 0, 0)
        foot = matrix_clip((R @ clip_matrix(thigh) @ clip_matrix(shin)).T @ want)
        return thigh, shin, foot, max(0.0, dist - full * 0.9995)


# ------------------------------------------------------------------ clips
class Clip:
    def __init__(self, rig, length, loop=False, fps=FPS):
        self.rig, self.length, self.loop = rig, length, loop
        self.n = max(8, int(round(length * fps)))
        self.t = np.linspace(0, length, self.n + 1)
        self.u = self.t / length
        self.rot, self.pos, self.scl = {}, {}, {}

    def _store(self, ch):
        return {"rot": self.rot, "pos": self.pos, "scl": self.scl}[ch]

    def fn(self, bone, f, ch="rot"):
        """Channel from f(u) -> (x, y, z), u running 0..1. Adds to what the channel already holds."""
        v = np.array([[float(c) for c in f(u)] for u in self.u])
        store = self._store(ch)
        store[bone] = store[bone] + v if bone in store else v
        return self

    def keys(self, bone, pairs, ch="rot"):
        ts, vs = zip(*pairs)
        store = self._store(ch)
        v = pchip(ts, vs, self.t, self.length if self.loop else 0.0)
        store[bone] = store[bone] + v if bone in store else v
        return self

    def poses(self, base, poses, shift=None, pos=("pelvis",)):
        """Full-body key poses [(time, {bone: value})]; the clip starts and ends in the base pose.

        Bone names ending in "@" are positions. shift moves a bone's inner keys in time (seconds), which
        is what makes the hips lead and the hands arrive last instead of every joint moving together.
        """
        shift = shift or {}
        names = []
        for _, p in poses:
            names += [b for b in p if b not in names]
        names += [b for b in base if b not in names]
        for b in names:
            rest = base.get(b, Z3)
            ks = [(0.0, rest)]
            for t, p in poses:
                if b in p:
                    ks.append((min(self.length - 0.02, max(ks[-1][0] + 0.02, t + shift.get(b.rstrip("@"), 0.0))), p[b]))
            ks.append((self.length, rest))
            self.keys(b.rstrip("@"), ks, "pos" if b.endswith("@") else "rot")
        return self

    def frame(self, i):
        return ({b: v[i] for b, v in self.rot.items()}, {b: v[i] for b, v in self.pos.items()})

    def world(self):
        return [self.rig.fk(*self.frame(i)) for i in range(self.n + 1)]

    # -------------------------------------------------------------- feet
    def plant(self, legs, feet, root="pelvis"):
        """Solve the legs so each foot follows its world track; the hips drop where a leg cannot reach.

        feet: {side: (offset (n, 3) from the rest ankle, pitch (n,), yaw (n,))}. Rolling the foot over its
        heel or toe is added here, so a track only says where the foot stands and how far it lifts.
        """
        self.pos.setdefault(root, np.zeros((self.n + 1, 3)))
        targets = {}
        for leg in legs:
            off, pitch, yaw = feet[leg.key]
            targets[leg.key] = [leg.ankle + off[i] + rot_matrix(0, -yaw[i], 0) @ leg.roll(pitch[i])
                                 for i in range(self.n + 1)]
        # hips: find how far each frame must drop, then lower them on a smooth curve above that need
        need = np.zeros(self.n + 1)
        for i, w in enumerate(self.world()):
            R, t = w[root]
            for leg in legs:
                hip, a = R @ leg.hip + t, targets[leg.key][i]
                flat = math.hypot(a[0] - hip[0], a[2] - hip[2])
                reach = (leg.a + leg.b) * 0.985
                top = a[1] + math.sqrt(max(0.0, reach * reach - flat * flat))
                need[i] = max(need[i], hip[1] - top)
        self.drop = need.max()
        if self.loop:
            self.pos[root][:, 1] -= need.max()
        else:
            k = max(1, int(0.12 * FPS))
            wide = np.array([need[max(0, i - k):i + k + 1].max() for i in range(self.n + 1)])
            ker = np.hanning(2 * k + 3)[1:-1]
            pad = np.pad(wide, k, mode="edge")
            self.pos[root][:, 1] -= np.convolve(pad, ker / ker.sum(), "valid")
        self.miss = 0.0
        for leg in legs:
            out = [np.zeros((self.n + 1, 3)) for _ in range(3)]
            for i, w in enumerate(self.world()):
                R, t = w[root]
                _, pitch, yaw = feet[leg.key]
                *angles, miss = leg.solve(R, t, targets[leg.key][i], pitch[i], yaw[i])
                self.miss = max(self.miss, miss)
                for o, a in zip(out, angles):
                    o[i] = a
            for name, o in zip(leg.names, out):
                self.rot[name] = o
        return self

    def stand(self, legs, steps=None, stance=None, root="pelvis"):
        """Plant the feet for a pose clip. steps: {side: [(time, (x, lift, z), pitch, yaw), ...]}.

        stance is each foot's resting offset {side: ((x, 0, z), yaw)}; a clip starts and ends there.
        """
        feet = {}
        for leg in legs:
            (x, y, z), yaw = (stance or {}).get(leg.key, (Z3, 0.0))
            ks = [(0.0, (x, y, z, 0.0, yaw))]
            for t, o, p, w in (steps or {}).get(leg.key, []):
                if t <= ks[-1][0]:  # a clip may open on a step instead of the resting stance
                    ks.pop()
                ks.append((t, (*o, p, w)))
            if ks[-1][0] < self.length:
                ks.append((self.length, (x, y, z, 0.0, yaw)))
            v = pchip(*zip(*ks), self.t, self.length if self.loop else 0.0)
            feet[leg.key] = (v[:, :3], v[:, 3], v[:, 4])
        return self.plant(legs, feet, root)

    # -------------------------------------------------------------- follow-through
    def dangle(self, chains, tips, gravity=420.0, stiff=0.004, drag=0.02, follow=0.6, wind=(0, 0, 0), wall=None,
               gust=None, floor=None, limit=None):
        """Hang chains of bones off the animated body and let them swing.

        chains: lists of bone names, root first, equally long and with one shared parent; tips: the rest
        vector of each last segment in px. Every joint is a point with inertia, gravity (px/s^2) and a pull
        back to its rest shape (stiff, per 1/240 s step). drag slows it, and follow is how much of that drag
        is against the moving body rather than still air (1 = no lag from sweeping moves). wall = (bone, z)
        keeps the points in front of that plane of the bone (a beard on a chest), floor above that height. limit is the
        most a link may bend from its parent (degrees). gust(t) -> (chains, 3) adds changing
        wind, so an idle chain never hangs dead still. Loops are run until they repeat.
        """
        rig, K = self.rig, len(chains)
        roots = np.array([rig.pivot[c[0]] for c in chains])
        J = len(chains[0])
        rest = np.zeros((J, K, 3))
        for k, (chain, tip) in enumerate(zip(chains, tips)):
            for j in range(J):
                rest[j, k] = rig.pivot[chain[j + 1]] - rig.pivot[chain[j]] if j + 1 < J else tip
        size = np.linalg.norm(rest, axis=2, keepdims=True)
        world = self.world()
        frames = [w[rig.parent[chains[0][0]]] for w in world]
        walls = [w[wall[0]] for w in world] if wall else None
        rate = 240
        sub = max(1, int(round(self.length / self.n * rate)))
        dt = self.length / self.n / sub
        steady = np.array([0.0, -gravity, 0.0]) + np.array(wind, float)
        R, t = frames[0]
        base = roots @ R.T + t
        pts = base + np.cumsum(rest @ R.T, axis=0)
        old, last = pts.copy(), base

        def step(R, t, now, W):
            nonlocal pts, old, last
            base = roots @ R.T + t
            carried = (base - last) * follow
            last = base
            push = (steady + (gust(now) if gust else 0.0)) * dt * dt
            moved = pts - old
            free = pts + moved - (moved - carried) * drag + push
            old, pts = pts, np.empty_like(pts)
            anchor, frame = base, np.broadcast_to(R, (K, 3, 3))
            for j in range(J):
                q = free[j] + (anchor + np.einsum("kab,kb->ka", frame, rest[j]) - free[j]) * stiff
                if W is not None:
                    local = (q - W[1]) @ W[0]
                    # never past the anchor's own depth, or a turned head would have its beard shoved sideways
                    local[:, 2] = np.minimum(local[:, 2], np.maximum(wall[1], ((base - W[1]) @ W[0])[:, 2] - 0.8))
                    q = local @ W[0].T + W[1]
                d = q - anchor
                if limit is not None:
                    a = rest[j] / size[j]
                    b = np.einsum("kba,kb->ka", frame, d)
                    b /= np.maximum(1e-6, np.linalg.norm(b, axis=1, keepdims=True))
                    c = (a * b).sum(1, keepdims=True)
                    side = b - c * a
                    side /= np.maximum(1e-6, np.linalg.norm(side, axis=1, keepdims=True))
                    bent = a * math.cos(math.radians(limit)) + side * math.sin(math.radians(limit))
                    d = np.einsum("kab,kb->ka", frame, np.where(c < math.cos(math.radians(limit)), bent, b))
                q = anchor + d * (size[j] / np.maximum(1e-6, np.linalg.norm(d, axis=1, keepdims=True)))
                if floor is not None:  # slide along the floor instead of through it, keeping the link's length
                    n = size[j][:, 0]
                    y = np.clip(np.maximum(q[:, 1], floor) - anchor[:, 1], -0.999 * n, 0.999 * n)
                    flat = (q - anchor) * (1, 0, 1)
                    flat *= (np.sqrt(n * n - y * y) / np.maximum(1e-6, np.linalg.norm(flat, axis=1)))[:, None]
                    q = anchor + flat + y[:, None] * (0, 1, 0)
                pts[j] = q
                frame = frame @ swings(rest[j], np.einsum("kba,kb->ka", frame, q - anchor))
                anchor = q

        def run(record):
            for i in range(self.n + 1):
                if record is not None:
                    record.append(pts.copy())
                if i == self.n:
                    break
                for k in range(sub):
                    f = (k + 1) / sub
                    step(*lerp_frame(frames[i], frames[i + 1], f), self.t[i] + (k + 1) * dt,
                         lerp_frame(walls[i], walls[i + 1], f) if walls else None)
        if self.loop:
            for _ in range(max(1, int(math.ceil(2.5 / self.length)))):
                run(None)
        else:
            for _ in range(rate):
                step(*frames[0], 0.0, walls[0] if walls else None)
        rec = []
        run(rec)
        out = np.zeros((J, K, self.n + 1, 3))
        for i, (R, t) in enumerate(frames):
            anchor, frame = roots @ R.T + t, np.broadcast_to(R, (K, 3, 3))
            for j in range(J):
                S = swings(rest[j], np.einsum("kba,kb->ka", frame, rec[i][j] - anchor))
                for k in range(K):
                    out[j, k, i] = matrix_clip(S[k])
                frame, anchor = frame @ S, rec[i][j]
        for k, chain in enumerate(chains):
            for j, b in enumerate(chain):
                o = out[j, k]
                if self.loop:  # spread any leftover mismatch so the seam is exact
                    o -= np.outer(self.u, o[-1] - o[0])
                self.rot[b] = self.rot[b] + o if b in self.rot else o
        return self

    def rejoin(self, bones, frac=0.25):
        """Ease dangling bones back to their first frame over the last part of a one-shot clip."""
        for b in bones:
            v = self.rot[b]
            v += np.outer(smooth((self.u - 1 + frac) / frac), v[0] - v[-1])
        return self

    # -------------------------------------------------------------- export
    def spec(self, lead=0.0):
        """(length, loop, bones) for export_creatures.anim_json.

        lead cuts the first seconds: GeckoLib blends into the first frame for the controller's transition
        ticks before the clip starts to run, so an attack clip has to begin that much further in or its hit
        lands late.
        """
        i0 = int(round(lead / self.length * self.n))
        t = self.t[i0:] - self.t[i0]
        bones = {}
        for store, name, tol in ((self.rot, "rotation", 0.18), (self.pos, "position", 0.02), (self.scl, "scale", 0.004)):
            for b, v in store.items():
                v = np.array(v[i0:])
                if name == "rotation":
                    v = np.degrees(np.unwrap(np.radians(v), axis=0))
                if name == "position":
                    v = v * (-1, 1, 1)
                if name != "scale" and np.abs(v).max() < 0.02:
                    continue
                digits = 2 if name != "scale" else 3
                bones.setdefault(b, {})[name] = {
                    f"{t[k]:.3f}": [round(float(c), digits) + 0.0 for c in v[k]] for k in thin(t, v, tol)}
        return round(float(t[-1]), 3), self.loop, bones


def swings(a, b):
    """The smallest rotations that turn each direction a[k] onto b[k]."""
    a = a / np.linalg.norm(a, axis=1, keepdims=True)
    b = b / np.maximum(1e-9, np.linalg.norm(b, axis=1, keepdims=True))
    c = np.maximum(-0.999, (a * b).sum(1))
    v = np.cross(a, b)
    K = np.zeros((len(a), 3, 3))
    K[:, 0, 1], K[:, 0, 2], K[:, 1, 2] = -v[:, 2], v[:, 1], -v[:, 0]
    K[:, 1, 0], K[:, 2, 0], K[:, 2, 1] = v[:, 2], -v[:, 1], v[:, 0]
    return np.eye(3) + K + K @ K / (1 + c)[:, None, None]


def lerp_frame(a, b, f):
    """Blend two nearby (R, t); the frames are 1/30 s apart, so renormalised linear blending is enough."""
    R = a[0] * (1 - f) + b[0] * f
    x = R[:, 0] / np.linalg.norm(R[:, 0])
    y = R[:, 1] - x * (x @ R[:, 1])
    y /= np.linalg.norm(y)
    return np.stack([x, y, np.cross(x, y)], 1), a[1] * (1 - f) + b[1] * f


def thin(t, v, tol):
    """Indices to keep so that linear interpolation stays within tol of every sample."""
    keep, stack = {0, len(t) - 1}, [(0, len(t) - 1)]
    while stack:
        i, j = stack.pop()
        if j - i < 2:
            continue
        f = ((t[i + 1:j] - t[i]) / (t[j] - t[i]))[:, None]
        err = np.abs(v[i + 1:j] - (v[i] * (1 - f) + v[j] * f)).max(1)
        k = int(err.argmax())
        if err[k] > tol:
            k += i + 1
            keep.add(k)
            stack += [(i, k), (k, j)]
    return sorted(keep)


# ------------------------------------------------------------------ walking and running
def foot_track(leg, length, speed, duty, lift, strike, push, width, bias, toe_out, carry=1.0):
    """One foot's path for a gait: phase 0 is its touchdown. Returns f(phase) -> (offset, pitch, yaw).

    On the ground the foot moves back at exactly the ground speed (px/s), rolling heel to toe; in the air
    it follows a curve that leaves and lands at the ground's own speed, so it never skids. carry < 1 slows that
    take-off, for short legs whose foot would otherwise trail out of reach.
    """
    travel = speed * length * duty
    side = 1.0 if leg.side == "right" else -1.0
    x = side * width - leg.ankle[0]

    def ground(p):
        s = p / duty
        pitch = -strike * (1 - smooth(s / 0.16)) + push * smooth((s - 0.55) / 0.45) ** 1.3
        return -travel / 2 + bias + speed * length * p, pitch

    e = 1e-3
    (z1, p1), (z0, p0) = ground(duty), ground(0.0)
    vz = speed * length
    vp1 = (ground(duty)[1] - ground(duty - e)[1]) / e
    vp0 = (ground(e)[1] - ground(0.0)[1]) / e
    air = 1 - duty

    def hermite(q, a, b, va, vb):
        return ((1 + 2 * q) * (1 - q) ** 2 * a + q * (1 - q) ** 2 * va * air
                + q * q * (3 - 2 * q) * b + q * q * (q - 1) * vb * air)

    def f(p):
        p %= 1.0
        if p < duty:
            z, pitch = ground(p)
            return np.array([x, 0.0, z]), pitch, side * toe_out
        q = (p - duty) / air
        up = lift * math.sin(math.pi * q ** 0.8) ** 1.5
        pitch = hermite(q, p1, p0, vp1 * 0.4, vp0 * 0.2)
        return np.array([x, up, hermite(q, z1, z0, vz * carry, vz * carry)]), pitch, side * toe_out
    return f


def gait(rig, legs, length, speed, duty=0.58, lift=3.0, strike=16.0, push=34.0, width=None, bias=0.0, toe_out=5.0,
         lean=5.0, crouch=0.6, bob=0.6, sway=0.8, turn=6.0, chest=7.0, tilt=2.5, jolt=0.5, arms=24.0, elbow=(16.0, 22.0),
         spread=4.0, head_lag=0.04, arm_scale=(1.0, 1.0), run=False, root="pelvis", fps=FPS, carry=1.0):
    """A two-legged walk or run at a ground speed in blocks per tick, one stride (two steps) long.

    The right foot lands at phase 0 and the left at 0.5. The hips rise over the planted leg when walking
    and sink into it when running, drop on the swinging side, and give a little after each footfall (jolt);
    the chest turns against the hips and the head stays level.
    """
    c = Clip(rig, length, True, fps)
    v = speed * 20 * 16
    if width is None:
        width = abs(legs[0].hip[0]) * 0.8
    feet = {}
    for leg in legs:
        f = foot_track(leg, length, v, duty, lift, strike, push, width, bias, toe_out, carry)
        ph = 0.0 if leg.side == "right" else 0.5
        s = [f(u - ph) for u in c.u]
        feet[leg.key] = tuple(np.array(k) for k in zip(*s))

    def thud(u, lag=0.0):
        """Dip after each footfall: quick down, slow back up."""
        q = ((u - lag) * 2) % 1.0
        return -(q / 0.18) * math.exp(1 - q / 0.18)

    mid = duty / 2
    osc = (lambda u: -math.cos(4 * math.pi * (u - mid))) if run else (lambda u: math.cos(4 * math.pi * (u - mid)))
    lag = 0.05
    c.fn(root, lambda u: (sway * wave(u, 1, 0.25 - mid), -crouch + bob * osc(u) + jolt * thud(u), 0), "pos")
    yaw = lambda u: -turn * math.cos(2 * math.pi * u)
    roll = lambda u: tilt * wave(u, 1, 0.25 - mid)
    c.fn(root, lambda u: (lean * 0.35, yaw(u), roll(u)))
    by = lambda u: -yaw(u) + chest * math.cos(2 * math.pi * (u - lag))
    bz = lambda u: -1.5 * roll(u - lag)
    bx = lambda u: lean * 0.65 - 1.6 * jolt * thud(u, 0.03)
    c.fn("body", lambda u: (bx(u), by(u), bz(u)))
    c.fn("head", lambda u: (-(lean * 0.8) + 1.4 * jolt * thud(u, head_lag * 2),
                            -0.85 * (yaw(u - head_lag) + by(u - head_lag)),
                            -0.8 * (roll(u - head_lag) + bz(u - head_lag))))
    for side, sgn, ph, k in (("right", 1, 0.0, arm_scale[0]), ("left", -1, 0.5, arm_scale[1])):
        swing_arm = lambda u, ph=ph, k=k: arms * k * math.cos(2 * math.pi * (u - ph - lag))
        c.fn(f"{side}_arm", lambda u, sgn=sgn, f=swing_arm: (f(u) - arms * 0.12, 0,
                                                             sgn * (spread - 0.8 * jolt * thud(u, 0.05))))
        c.fn(f"{side}_forearm", lambda u, ph=ph, k=k: (
            -elbow[0] - elbow[1] * k * (0.5 - 0.5 * math.cos(2 * math.pi * (u - ph - lag - 0.06))), 0, 0))
    c.plant(legs, feet, root)
    c.ground = (v, duty)
    return c


# ------------------------------------------------------------------ files
def anim_json(name, spec):
    anims = {}
    for an, (length, looping, bones) in spec.items():
        entry = {"animation_length": length, "bones": bones}
        if looping:
            entry = {"loop": looping, **entry}
        anims[f"animation.{name}.{an}"] = entry
    return {"format_version": "1.8.0", "animations": anims}


def anim_text(name, spec):
    """The clip file with one line per bone channel: dense keys stay readable and the file stays small."""
    text = json.dumps(anim_json(name, spec), indent="\t")
    return re.sub(r"\[\s+([^\[\]]+?)\s+\]", lambda m: "[" + re.sub(r"\s+", "", m.group(1)) + "]", text).replace(
        "],\n\t\t\t\t\t\t", "], ")
