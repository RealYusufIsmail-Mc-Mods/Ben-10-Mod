"""Make the green rift portal textures from the Null Void ones by rotating their colour channels.

Run from the repository root: python3 tools/item-icons/rift_portal.py
RiftPortalRenderer rotates its tints the same way.
"""
from pathlib import Path

from PIL import Image

TEX = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/bentenmod/textures/entity"

for part in ("swirl", "rim"):
    r, g, b, a = Image.open(TEX / f"null_void_portal_{part}.png").convert("RGBA").split()
    Image.merge("RGBA", (g, b, r, a)).save(TEX / f"rift_portal_{part}.png", optimize=True)
