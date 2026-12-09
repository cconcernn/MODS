"""Pixel-art item / block textures and pack icon (original, generated)."""
import os, math, random
from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
A = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'animegacha', 'textures')
os.makedirs(os.path.join(A, 'item'), exist_ok=True)
os.makedirs(os.path.join(A, 'block'), exist_ok=True)
R = random.Random(7)


def new():
    return Image.new('RGBA', (16, 16), (0, 0, 0, 0))


def crystal(img, cx, cy, c1, c2, s=1.0):
    d = ImageDraw.Draw(img)
    pts = [(cx, cy - 6 * s), (cx + 4 * s, cy - 1 * s), (cx, cy + 6 * s), (cx - 4 * s, cy - 1 * s)]
    d.polygon(pts, fill=c1, outline=(40, 20, 70, 255))
    d.polygon([(cx, cy - 6 * s), (cx + 4 * s, cy - 1 * s), (cx, cy + 1 * s)], fill=c2)
    img.putpixel((int(cx - 1), int(cy - 3)), (255, 255, 255, 255))


def book(color, gem):
    img = new()
    d = ImageDraw.Draw(img)
    d.rectangle((3, 2, 12, 13), fill=color, outline=(30, 20, 30, 255))
    d.rectangle((4, 12, 12, 13), fill=(235, 225, 205, 255))
    d.line((5, 2, 5, 11), fill=(0, 0, 0, 90))
    crystal(img, 8.5, 7, gem, (255, 255, 255, 200), 0.55)
    return img


def bottle(liquid):
    img = new()
    d = ImageDraw.Draw(img)
    d.rectangle((7, 2, 9, 4), fill=(160, 120, 80, 255))
    d.ellipse((3, 5, 13, 14), fill=liquid, outline=(220, 230, 240, 255))
    d.rectangle((6, 4, 10, 6), fill=(200, 220, 235, 200))
    img.putpixel((5, 8), (255, 255, 255, 220))
    return img


items = {}
img = new(); crystal(img, 8, 8, (155, 107, 255, 255), (210, 190, 255, 255)); items['astral_crystal'] = img
items['gacha_codex'] = book((60, 40, 110, 255), (200, 170, 255, 255))
items['character_exp_book'] = book((40, 90, 160, 255), (120, 230, 150, 255))
items['greater_character_exp_book'] = book((150, 110, 30, 255), (255, 220, 90, 255))
items['mana_potion'] = bottle((80, 120, 240, 255))
items['stamina_tonic'] = bottle((230, 170, 60, 255))
img = new(); d = ImageDraw.Draw(img)
d.ellipse((3, 3, 12, 12), outline=(240, 200, 80, 255), width=2); crystal(img, 8, 8, (255, 110, 150, 255), (255, 200, 220, 255), 0.5)
items['revival_charm'] = img
img = new(); d = ImageDraw.Draw(img)
d.rectangle((3, 3, 12, 12), fill=(235, 220, 185, 255), outline=(150, 120, 80, 255))
d.rectangle((2, 2, 13, 4), fill=(200, 170, 120, 255)); d.rectangle((2, 11, 13, 13), fill=(200, 170, 120, 255))
for y in (6, 8): d.line((5, y, 10, y), fill=(120, 80, 200, 255))
items['skill_reset_scroll'] = img
img = new(); d = ImageDraw.Draw(img)
d.polygon([(8, 1), (13, 5), (12, 13), (4, 13), (3, 5)], fill=(70, 62, 96, 255), outline=(30, 24, 46, 255))
d.polygon([(8, 1), (13, 5), (8, 7), (3, 5)], fill=(104, 94, 140, 255))
for x, y in ((8, 8), (7, 9), (9, 9), (8, 10), (8, 11), (6, 11), (10, 11)): img.putpixel((x, y), (255, 214, 110, 255))
img.putpixel((7, 4), (230, 225, 255, 255))
items['ascension_stone'] = img
for k, v in items.items():
    v.save(os.path.join(A, 'item', k + '.png'))


def stone(base, seed):
    r = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            n = r.randint(-12, 12)
            img.putpixel((x, y), tuple(max(0, min(255, c + n)) for c in base) + (255,))
    return img


side = stone((40, 32, 56), 1)
d = ImageDraw.Draw(side)
d.rectangle((0, 0, 15, 2), fill=(70, 55, 100, 255)); d.rectangle((0, 13, 15, 15), fill=(30, 24, 42, 255))
for x in (3, 8, 12): d.line((x, 5, x, 10), fill=(155, 107, 255, 255))
side.save(os.path.join(A, 'block', 'astral_altar_side.png'))
top = stone((50, 40, 70), 2)
d = ImageDraw.Draw(top)
d.ellipse((2, 2, 13, 13), outline=(155, 107, 255, 255)); d.ellipse((5, 5, 10, 10), outline=(210, 190, 255, 255))
top.putpixel((7, 7), (255, 255, 255, 255)); top.putpixel((8, 8), (255, 255, 255, 255))
top.save(os.path.join(A, 'block', 'astral_altar_top.png'))
stone((30, 26, 38), 3).save(os.path.join(A, 'block', 'astral_altar_bottom.png'))

# pack / mod logo 128x128
logo = Image.new('RGBA', (128, 128), (14, 12, 20, 255))
d = ImageDraw.Draw(logo)
for i in range(64, 0, -2):
    a = int(90 * (1 - i / 64))
    d.ellipse((64 - i, 64 - i, 64 + i, 64 + i), fill=(110, 70, 200, a))
for k in range(12):
    ang = k * math.pi / 6
    d.line((64 + math.cos(ang) * 30, 64 + math.sin(ang) * 30, 64 + math.cos(ang) * 52, 64 + math.sin(ang) * 52), fill=(155, 107, 255, 200), width=2)
d.ellipse((12, 12, 116, 116), outline=(155, 107, 255, 255), width=3)
big = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); crystal(big, 8, 8, (155, 107, 255, 255), (220, 200, 255, 255))
logo.alpha_composite(big.resize((72, 72), Image.NEAREST), (28, 28))
logo.save(os.path.join(ROOT, 'src', 'main', 'resources', 'pack.png'))
logo.save(os.path.join(ROOT, 'src', 'main', 'resources', 'animegacha_logo.png'))
print('icons ok')
