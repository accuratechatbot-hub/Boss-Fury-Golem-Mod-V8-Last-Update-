"""Generates the three NPC player skins (64x64, classic arms) and their 16x16 item icons.

Usage: python3 tools/gen_npc_skins.py src/main/resources/assets/furygolem/textures
"""
import random
import sys
from PIL import Image

OUT = sys.argv[1]


def clamp(v):
    return max(0, min(255, int(v)))


# (u, v, w, h, d) of each body part in the 64x64 player skin layout
PARTS = {
    "head": (0, 0, 8, 8, 8),
    "body": (16, 16, 8, 12, 4),
    "rarm": (40, 16, 4, 12, 4),
    "rleg": (0, 16, 4, 12, 4),
    "larm": (32, 48, 4, 12, 4),
    "lleg": (16, 48, 4, 12, 4),
}


def faces(u, v, w, h, d):
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }


def paint(img, part, fn):
    """fn(face, x, y, W, H) -> RGBA, called for every pixel of every face of the part."""
    px = img.load()
    for face, (fx, fy, fw, fh) in faces(*PARTS[part]).items():
        for y in range(fh):
            for x in range(fw):
                c = fn(face, x, y, fw, fh)
                if c is not None:
                    px[fx + x, fy + y] = c


def shade(c, k):
    return (clamp(c[0] * k), clamp(c[1] * k), clamp(c[2] * k), 255)


def noisy(base, amt, rng):
    n = rng.randint(-amt, amt)
    return (clamp(base[0] + n), clamp(base[1] + n), clamp(base[2] + n), 255)


def new_skin():
    return Image.new("RGBA", (64, 64), (0, 0, 0, 0))


# ------------------------------------------------------------------ Thunder Zombie
def thunder_zombie():
    rng = random.Random(11)
    img = new_skin()
    skin = (96, 150, 74)
    shirt = (38, 78, 130)
    pants = (52, 40, 96)
    bolt = (255, 232, 90)

    def head(face, x, y, W, H):
        c = noisy(skin, 9, rng)
        if face == "front":
            if y in (3, 4) and x in (1, 2, 5, 6):
                return (250, 245, 170, 255)           # glowing eyes
            if y == 3 and x in (0, 3, 4, 7):
                return shade(skin, 0.55)              # brows
            if y == 6 and 2 <= x <= 5:
                return (40, 20, 20, 255)              # mouth
            if (x, y) in ((5, 1), (6, 2), (5, 2), (6, 0)):
                return bolt                            # lightning scar
        if face == "top":
            return shade(skin, 0.6) if rng.random() < 0.5 else (30, 40, 28, 255)
        return c
    paint(img, "head", head)

    def torso(face, x, y, W, H):
        c = noisy(shirt, 8, rng)
        if face in ("front", "back") and y in (4, 5) and x in (1, 2, 5, 6, 3, 4):
            if rng.random() < 0.4:
                return noisy(skin, 9, rng)             # tears showing skin
        if face == "front" and (x, y) in ((3, 2), (4, 3), (3, 4), (4, 5), (3, 6), (4, 7)):
            return bolt                                # chest lightning
        return c
    paint(img, "body", torso)

    def arm(face, x, y, W, H):
        if y < 4 and face not in ("top", "bottom"):
            return noisy(shirt, 8, rng)               # sleeve stub
        if face == "bottom":
            return shade(skin, 0.7)
        return noisy(skin, 9, rng)
    paint(img, "rarm", arm)
    paint(img, "larm", arm)

    def leg(face, x, y, W, H):
        if face in ("top", "bottom"):
            return shade(pants, 0.7)
        if y > 9:
            return noisy((30, 30, 40), 6, rng)        # boots
        return noisy(pants, 8, rng)
    paint(img, "rleg", leg)
    paint(img, "lleg", leg)
    return img


# ------------------------------------------------------------------ Iron War Skeleton
def iron_war_skeleton():
    rng = random.Random(22)
    img = new_skin()
    bone = (222, 220, 205)
    dark = (60, 62, 68)

    def head(face, x, y, W, H):
        c = noisy(bone, 10, rng)
        if face == "front":
            if y in (3, 4) and x in (1, 2, 5, 6):
                return (18, 18, 22, 255)              # sockets
            if (x, y) in ((2, 4), (5, 4)):
                return (220, 50, 30, 255)             # ember pupils
            if y == 6 and x in (2, 3, 4, 5):
                return shade(bone, 0.45) if x % 2 == 0 else shade(bone, 0.85)  # teeth
            if (x, y) == (3, 5) or (x, y) == (4, 5):
                return shade(bone, 0.5)               # nose hole
        if face == "top":
            return shade(bone, 0.8)
        return c
    paint(img, "head", head)

    def torso(face, x, y, W, H):
        c = noisy(shade(dark, 1.0), 6, rng)
        if face in ("front", "back"):
            if y in (1, 3, 5, 7) and 1 <= x <= 6:
                return noisy(bone, 10, rng)           # ribs
            if x in (3, 4):
                return noisy(shade(bone, 0.85), 8, rng)  # spine
        return c
    paint(img, "body", torso)

    def limb(face, x, y, W, H):
        if face in ("top", "bottom"):
            return shade(bone, 0.8)
        if x in (0, 3):
            return noisy(shade(bone, 0.78), 6, rng)
        if y in (0, 1, 5, 6, 10, 11):
            return noisy(bone, 6, rng)                # joints
        return noisy(shade(bone, 0.9), 8, rng)
    for part in ("rarm", "larm", "rleg", "lleg"):
        paint(img, part, limb)
    return img


# ------------------------------------------------------------------ HellFire Pigman
def hellfire_pigman():
    rng = random.Random(33)
    img = new_skin()
    skin = (214, 118, 112)
    loin = (92, 48, 30)
    ember = (255, 140, 30)

    def head(face, x, y, W, H):
        c = noisy(skin, 9, rng)
        if face == "front":
            if y in (3, 4) and x in (1, 2, 5, 6):
                return (255, 210, 60, 255) if y == 3 else (20, 10, 10, 255)   # fiery eyes
            if 2 <= x <= 5 and 4 <= y <= 6:
                if (x, y) in ((3, 5), (4, 5)):
                    return (60, 24, 24, 255)           # nostrils
                return noisy((236, 150, 142), 6, rng)  # snout
            if (x, y) in ((1, 6), (6, 6)):
                return (240, 235, 210, 255)            # tusks
        if face in ("left", "right") and y < 3:
            return shade(skin, 0.8)
        if face == "top":
            return noisy((120, 60, 50), 8, rng)
        return c
    paint(img, "head", head)

    def torso(face, x, y, W, H):
        c = noisy(skin, 9, rng)
        if y > 8 and face in ("front", "back", "left", "right"):
            return noisy(loin, 7, rng)                 # loincloth
        if rng.random() < 0.05:
            return ember                                # ember cracks
        if face == "front" and y in (3, 4) and x in (1, 2, 5, 6):
            return shade(skin, 0.75)
        return c
    paint(img, "body", torso)

    def arm(face, x, y, W, H):
        if face in ("top", "bottom"):
            return shade(skin, 0.75)
        if y > 8:
            return noisy((110, 70, 40), 7, rng)        # leather wraps
        return ember if rng.random() < 0.04 else noisy(skin, 9, rng)
    paint(img, "rarm", arm)
    paint(img, "larm", arm)

    def leg(face, x, y, W, H):
        if face in ("top", "bottom"):
            return shade(skin, 0.7)
        if y > 9:
            return noisy((70, 40, 28), 6, rng)         # hooves
        return ember if rng.random() < 0.04 else noisy(skin, 9, rng)
    paint(img, "rleg", leg)
    paint(img, "lleg", leg)
    return img


def icon(head_c, eye_c, accent):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    p = im.load()
    for y in range(3, 14):
        for x in range(3, 13):
            p[x, y] = head_c
    for x in range(3, 13):
        p[x, 3] = shade(head_c, 1.15)
    for y in range(3, 14):
        p[3, y] = shade(head_c, 0.7)
        p[12, y] = shade(head_c, 0.7)
    for x in range(3, 13):
        p[x, 13] = shade(head_c, 0.6)
    for ex in (5, 6, 9, 10):
        p[ex, 7] = eye_c
        p[ex, 8] = eye_c if ex in (5, 9) else shade(eye_c, 0.8)
    for x in range(6, 10):
        p[x, 11] = accent
    for y in range(0, 16):
        for x in range(0, 16):
            if p[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and p[nx, ny][3] and p[nx, ny] != (10, 6, 8, 255):
                        p[x, y] = (10, 6, 8, 255)
                        break
    return im


thunder_zombie().save(f"{OUT}/entity/npc/thunder_zombie.png")
iron_war_skeleton().save(f"{OUT}/entity/npc/iron_war_skeleton.png")
hellfire_pigman().save(f"{OUT}/entity/npc/hellfire_pigman.png")
icon((96, 150, 74, 255), (250, 245, 170, 255), (255, 232, 90, 255)).save(f"{OUT}/item/thunder_zombie_spawner.png")
icon((222, 220, 205, 255), (220, 50, 30, 255), (120, 120, 130, 255)).save(f"{OUT}/item/iron_war_skeleton_spawner.png")
icon((214, 118, 112, 255), (255, 210, 60, 255), (255, 140, 30, 255)).save(f"{OUT}/item/hellfire_pigman_spawner.png")
print("ok")
