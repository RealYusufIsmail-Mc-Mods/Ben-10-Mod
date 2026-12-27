"""Gives the alien models hips, elbows, knees and ankles.

The models in aliens.py are drawn with one bone per limb. articulate() hangs everything from a `pelvis`
bone and cuts each limb at the heights below: boxes under a cut move to the new bone, and a long box that
crosses a cut becomes two, painted as if it were still one.
"""
import copy

import numpy as np

from engine import Bone, Cube

# model: (elbow, knee, ankle) heights in px; None where the alien has no such joint
JOINTS = {
    "heatblast": (16.4, 7.4, 2.6), "diamondhead": (19.0, 7.4, 2.6), "xlr8": (17.2, 7.4, 3.2),
    "greymatter": (5.6, 2.3, 0.7), "fourarms": (19.2, 10.2, 3.4), "upgrade": (17.4, 6.8, 1.8),
    "cannonbolt": (13.4, 4.6, 2.2), "ripjaws": (18.0, None, None), "ghostfreak": (17.8, None, None),
    "wildvine": (23.4, 11.4, 1.6), "ditto": (7.8, 3.0, 1.1), "eyeguy": (19.8, 7.6, 2.4),
    "waybig": (67.0, 30.0, 5.0), "blitzwolfer": (19.2, 10.2, 3.0), "snareoh": (18.4, 7.9, 2.0),
    "frankenstrike": (20.4, 8.6, 3.5), "wildmutt": (7.6, 7.6, 2.0), "stinkfly": (6.8, 6.8, 3.0),
}
LOWER_ELBOW = 16.2  # Four Arms' second pair
QUADRUPEDS = {"wildmutt", "stinkfly"}


def _repaint(m, whole, lower, cut, height, top):
    """Decals painted on the uncut box stay where they were on both halves."""
    def shifted(fn, part, dy):
        def go(s, rgb, emit):
            if s.cube is not part or s.face in ("up", "down"):
                return fn(s, rgb, emit) if part is whole else (rgb, emit)
            s = copy.copy(s)
            s.cube, s.y, s.h = whole, s.y + dy, height
            return fn(s, rgb, emit)
        return go

    for i, fn in enumerate(list(m.decals)):
        cells = [c.cell_contents for c in (fn.__closure__ or ())]
        if any(c is whole for c in cells):
            m.decals[i] = shifted(fn, whole, 0.0)
            m.decals.append(shifted(fn, lower, top - cut))


def _cut(m, bone, name, height):
    """Move what hangs below a height onto a new child bone."""
    old = m.bones[bone]
    joint = m.bones[m.bone(name, (old.pivot[0], height, old.pivot[2]), bone)]
    widest = None
    for c in list(old.cubes):
        above, below = c.hi[1] - height, height - c.lo[1]
        if below <= 0.05 or (above > 0 and below < above and min(above, below) < 0.3 * c.size[1] and below < 1.2):
            continue
        if above > 0.8 and below > 0.8 and c.size[1] > 3.2:
            top, full = c.hi[1], c.size[1]
            low = Cube(name, c.lo, (c.size[0], below, c.size[2]), c.mat, c.inflate, c.ao, c.glowmask, c.alpha)
            c.lo = np.array([c.lo[0], height, c.lo[2]])
            c.size = np.array([c.size[0], above, c.size[2]])
            c.hi = c.lo + c.size
            joint.cubes.append(low)
            m.cubes.append(low)
            _repaint(m, c, low, height, full, top)
            if widest is None or c.size[0] * c.size[2] > widest.size[0] * widest.size[2]:
                widest = c
        elif c.lo[1] + c.hi[1] < 2 * height:
            old.cubes.remove(c)
            c.bone = name
            joint.cubes.append(c)
    if widest is not None:
        # a slightly smaller knuckle inside the cut, so a bent joint never shows a gap
        w, d = widest.size[0] - 0.24, widest.size[2] - 0.24
        r = d * 0.36
        m.box(name, (widest.lo[0] + 0.12, height - r, widest.lo[2] + 0.12), (w, 2 * r, d), widest.mat, ao=False)


def articulate(m):
    elbow, knee, ankle = JOINTS[m.name]
    pelvis = Bone("pelvis", m.bones["body"].pivot, "root")
    for b in m.bones.values():
        if b.parent == "root" or b.name in ("right_leg", "left_leg"):
            b.parent = "pelvis"
    root = m.bones.pop("root")
    m.bones = {"root": root, "pelvis": pelvis, **m.bones}
    for side in ("right", "left"):
        if f"{side}_arm" in m.bones:
            _cut(m, f"{side}_arm", f"{side}_forearm", elbow)
            if m.name in QUADRUPEDS:
                _cut(m, f"{side}_forearm", f"{side}_hand", ankle)
        if f"{side}_arm_lower" in m.bones:
            _cut(m, f"{side}_arm_lower", f"{side}_forearm_lower", LOWER_ELBOW)
        if f"{side}_leg" in m.bones and knee:
            _cut(m, f"{side}_leg", f"{side}_shin", knee)
            _cut(m, f"{side}_shin", f"{side}_foot", ankle)
    # Stinkfly was drawn a little above the ground; his feet have to stand on it
    gap = min(c.lo[1] for c in m.cubes) if knee else 0.0
    if gap > 0.5:
        for part in (*m.cubes, *m.bones.values()):
            for corner in ("lo", "hi", "pivot"):
                if hasattr(part, corner) and part is not root:
                    setattr(part, corner, getattr(part, corner) - (0, gap, 0))
    return m
