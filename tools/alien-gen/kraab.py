"""The Kraab as a GeckoLib model, converted from its original Tabula part tree.

The Kraab keeps its hand-drawn 64x64 texture (textures/model/entities/kraab.png): this module only
re-expresses the old Java model (cubes, pivots and rest rotations) as a Bedrock geo file with box
UVs, so the shared export pipeline can animate it. Nothing here is painted.

Coordinates: the Tabula part tree is in vanilla model space (+Y down, feet at y = 24, front at -Z).
The geo file wants +Y up, so a pivot (x, y, z) becomes (x, 24 - y, z), a cube's lowest corner
becomes (x + ox, 24 - y - oy - h, z + oz). A rest rotation (a, b, c) is written unchanged: vanilla draws
the model turned half way round the Z axis, which negates X and Y rotations and keeps Z, and GeckoLib
does exactly that when it reads the file (BakedModelFactory).
"""
import json

# (name, parent, u, v, (ox, oy, oz, w, h, d), pivot offset from the parent (x, y, z), rest rotation in degrees)
PARTS = [
    ('body1', None, 0, 0, (-4.0, 0.0, -4.0, 8.0, 4.0, 8.0), (0.0, 11.0, 0.0), (0.0, 0.0, 0.0)),
    ('upperLeg1', 'body1', 32, 0, (-1.5, 0.0, -1.5, 3.0, 8.0, 3.0), (3.0, 1.5, -3.0), (-60.0, -45.0, 0.0)),
    ('body2', 'body1', 38, 10, (-3.0, 0.0, -3.0, 6.0, 3.0, 6.0), (0.0, -3.0, 0.0), (0.0, 0.0, 0.0)),
    ('upperLeg2', 'body1', 32, 0, (-1.5, 0.0, -1.5, 3.0, 8.0, 3.0), (3.0, 1.5, 3.0), (-60.0, -138.48, 0.0)),
    ('upperLeg4', 'body1', 32, 0, (-1.5, 0.0, -1.5, 3.0, 8.0, 3.0), (-3.0, 1.5, -3.0), (-60.0, 45.0, 0.0)),
    ('upperLeg3', 'body1', 32, 0, (-1.5, 0.0, -1.5, 3.0, 8.0, 3.0), (-3.0, 1.5, 3.0), (-60.0, 136.02, 0.0)),
    ('lowerLeg1', 'upperLeg1', 44, 0, (-1.0, 0.0, -1.0, 2.0, 8.0, 2.0), (0.0, 7.0, 0.0), (45.0, 0.0, 0.0)),
    ('body3', 'body2', 0, 12, (-4.5, 0.0, -4.5, 9.0, 6.0, 9.0), (0.0, -6.0, 0.0), (0.0, 0.0, 0.0)),
    ('body4', 'body3', 28, 19, (-3.5, 0.0, -4.0, 7.0, 3.0, 8.0), (0.0, -1.0, -2.0), (15.68, 0.0, 0.0)),
    ('rightArm1', 'body3', 0, 36, (-1.5, 0.0, -1.5, 3.0, 8.0, 3.0), (-4.0, 1.0, 0.0), (0.0, 0.0, 58.24)),
    ('leftArm1', 'body3', 0, 36, (-1.5, 0.0, -1.5, 3.0, 8.0, 3.0), (4.0, 1.0, 0.0), (0.0, 0.0, -58.24)),
    ('neck', 'body4', 0, 27, (-2.0, 0.0, -2.0, 4.0, 4.0, 4.0), (0.0, -2.0, 1.0), (-15.0, 0.0, 0.0)),
    ('head1', 'neck', 10, 29, (-3.0, 0.0, -3.0, 6.0, 2.0, 6.0), (0.0, -2.0, 0.0), (0.0, 0.0, 0.0)),
    ('mouth', 'head1', 0, 0, (-1.0, 0.0, -2.0, 2.0, 3.0, 2.0), (0.0, 0.5, -2.0), (0.0, 0.0, 0.0)),
    ('head2', 'head1', 14, 51, (-2.5, 0.0, -2.5, 5.0, 1.0, 5.0), (0.0, -1.0, 0.0), (0.0, 0.0, 0.0)),
    ('head3', 'head2', 34, 49, (-3.0, 0.0, -3.0, 6.0, 2.0, 6.0), (0.0, -2.0, 0.0), (0.0, 0.0, 0.0)),
    ('rightArm2', 'rightArm1', 46, 30, (-1.5, 0.0, -1.5, 3.0, 8.0, 3.0), (0.0, 7.0, 0.0), (0.0, 0.0, -37.7)),
    ('rightFinger1', 'rightArm2', 24, 0, (-0.5, 0.0, -0.5, 1.0, 3.0, 1.0), (-1.0, 7.5, 0.0), (-7.38, 0.0, 29.52)),
    ('rightFinger2', 'rightArm2', 24, 0, (-0.5, 0.0, -0.5, 1.0, 3.0, 1.0), (1.0, 7.5, 1.0), (31.98, 0.0, -39.36)),
    ('rightFinger3', 'rightArm2', 24, 0, (-0.5, 0.0, -0.5, 1.0, 3.0, 1.0), (1.0, 7.5, -1.0), (-22.14, 0.0, -63.96)),
    ('leftArm2', 'leftArm1', 4, 39, (-3.0, -2.0, -8.0, 6.0, 4.0, 8.0), (0.0, 7.0, 1.0), (0.0, 0.0, 0.0)),
    ('claw1', 'leftArm2', 0, 51, (0.0, -2.0, -8.0, 3.0, 4.0, 8.0), (1.0, 0.0, -8.0), (0.0, -22.14, 0.0)),
    ('claw2', 'leftArm2', 0, 51, (-3.0, -2.0, -8.0, 3.0, 4.0, 8.0), (-1.0, 0.0, -8.0), (0.0, 24.6, 0.0)),
    ('claw11', 'claw1', 30, 11, (-1.0, -2.0, -1.0, 2.0, 4.0, 2.0), (0.0, 0.0, -6.6), (0.0, 45.0, 0.0)),
    ('claw12', 'claw1', 30, 11, (-1.0, -2.0, -1.0, 2.0, 4.0, 2.0), (0.0, 0.0, -3.8), (0.0, 45.0, 0.0)),
    ('claw21', 'claw2', 30, 11, (-1.0, -2.0, -1.0, 2.0, 4.0, 2.0), (0.0, 0.0, -6.6), (0.0, 45.0, 0.0)),
    ('claw22', 'claw2', 30, 11, (-1.0, -2.0, -1.0, 2.0, 4.0, 2.0), (0.0, 0.0, -3.8), (0.0, 45.0, 0.0)),
    ('lowerLeg2', 'upperLeg2', 44, 0, (-1.0, 0.0, -1.0, 2.0, 8.0, 2.0), (0.0, 7.0, 0.0), (45.0, 0.0, 0.0)),
    ('lowerLeg4', 'upperLeg4', 44, 0, (-1.0, 0.0, -1.0, 2.0, 8.0, 2.0), (0.0, 7.0, 0.0), (45.0, 0.0, 0.0)),
    ('lowerLeg3', 'upperLeg3', 44, 0, (-1.0, 0.0, -1.0, 2.0, 8.0, 2.0), (0.0, 7.0, 0.0), (45.0, 0.0, 0.0)),
]

BONES = [p[0] for p in PARTS]
FEET_Y = 24.0


def geo():
    abs_pivot = {}
    bones = []
    for name, parent, u, v, (ox, oy, oz, w, h, d), off, rot in PARTS:
        base = abs_pivot[parent] if parent else (0.0, 0.0, 0.0)
        pv = tuple(round(base[i] + off[i], 4) for i in range(3))
        abs_pivot[name] = pv
        entry = {"name": name, "pivot": [pv[0], round(FEET_Y - pv[1], 4), pv[2]]}
        if parent:
            entry["parent"] = parent
        if any(rot):
            entry["rotation"] = list(rot)
        entry["cubes"] = [{
            "origin": [round(pv[0] + ox, 4), round(FEET_Y - pv[1] - oy - h, 4), round(pv[2] + oz, 4)],
            "size": [w, h, d],
            "uv": [u, v],
        }]
        bones.append(entry)
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.kraab",
                "texture_width": 64, "texture_height": 64,
                "visible_bounds_width": 4, "visible_bounds_height": 3,
                "visible_bounds_offset": [0, 0.75, 0],
            },
            "bones": bones,
        }],
    }


def save_geo(path):
    path.write_text(json.dumps(geo(), indent="\t"))
