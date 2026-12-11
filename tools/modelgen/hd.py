"""HD GeckoLib model builder (1.2.0).

Differences to geo.py (1.0/1.1):
- every cube face gets its own atlas rectangle ("per-face UV"), so the texel density is free: by default 2 texture
  pixels per model unit, which gives an 18x18 face on a 9-unit head instead of 8x8;
- faces can be omitted (hidden inside the model) and identical faces share one atlas rectangle;
- zero-depth planes with transparency are used for the facial expressions and thin details.

Face naming follows the Minecraft skin layout that GeckoLib box UVs use, so painters can think in "skin" terms:
  north = front, south = back, east = the character's RIGHT side (-X in the file), west = LEFT side (+X),
  up, down. Front image: left column = character's right. Back image: left column = character's left.
  Right side image: left = back, right = front. Left side image: left = front, right = back.
  Up image: bottom row = front. Down image: top row = front.
"""
import json, os, hashlib
from PIL import Image

PPU = 2
FACES = ('north', 'south', 'east', 'west', 'up', 'down')


def clamp(v):
    return max(0, min(255, int(round(v))))


def hexc(h, a=255):
    if isinstance(h, tuple):
        return h if len(h) == 4 else h + (a,)
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def mul(c, f):
    c = hexc(c)
    return (clamp(c[0] * f), clamp(c[1] * f), clamp(c[2] * f), c[3])


def mix(a, b, t):
    a, b = hexc(a), hexc(b)
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def hue_shift(c, f, warm=0.0):
    """Shade with a slight hue shift (shadows go cooler/purple, lights warmer) - classic pixel-art ramp."""
    c = hexc(c)
    r, g, b = c[0] * f, c[1] * f, c[2] * f
    if f < 1:
        b += (1 - f) * 28 + warm
        r -= (1 - f) * 6
    else:
        r += (f - 1) * 30
        g += (f - 1) * 18
    return (clamp(r), clamp(g), clamp(b), c[3])


class Canvas:
    """A small RGBA image for one face, with pixel-art helpers. Coordinates are face-local pixels."""

    def __init__(self, w, h, fill=(0, 0, 0, 0)):
        self.w, self.h = w, h
        self.img = Image.new('RGBA', (max(w, 1), max(h, 1)), hexc(fill) if fill else (0, 0, 0, 0))
        self.px = self.img.load()

    def put(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h and c is not None:
            self.px[x, y] = hexc(c)

    def get(self, x, y):
        return self.px[x, y]

    def rect(self, x, y, w, h, c):
        for i in range(x, x + w):
            for j in range(y, y + h):
                self.put(i, j, c)

    def hline(self, x0, x1, y, c):
        for i in range(x0, x1 + 1):
            self.put(i, y, c)

    def vline(self, x, y0, y1, c):
        for j in range(y0, y1 + 1):
            self.put(x, j, c)

    def shade_rect(self, x, y, w, h, f):
        for i in range(x, x + w):
            for j in range(y, y + h):
                if 0 <= i < self.w and 0 <= j < self.h:
                    p = self.px[i, j]
                    if p[3]:
                        self.px[i, j] = mul(p, f)

    def sprite(self, x, y, rows, pal, flip=False):
        """rows: list of strings; pal: char -> colour ('.' or ' ' = skip)."""
        for j, row in enumerate(rows):
            n = len(row)
            for i, ch in enumerate(row):
                if ch in '. ':
                    continue
                self.put(x + (n - 1 - i if flip else i), y + j, pal[ch])

    def mirror_from_left(self):
        """Makes the image left-right symmetric by mirroring the left half."""
        for i in range(self.w // 2):
            for j in range(self.h):
                self.px[self.w - 1 - i, j] = self.px[i, j]


# ------------------------------------------------------------------ materials

class Mat:
    """Paints one face. Subclasses / callables add patterns. ctx = Cube (size, name, tags)."""

    def __init__(self, base, *, shadow=0.82, light=1.07, outline=0.86, ao=True, extra=None, faces=None, top_light=True):
        self.base = hexc(base)
        self.shadow = shadow
        self.light = light
        self.outline = outline
        self.ao = ao
        self.extra = extra          # fn(canvas, face, cube)
        self.faces = faces or {}    # face -> fn(canvas, cube) applied after
        self.top_light = top_light

    def tone(self, face):
        return {'up': 1.06, 'down': 0.78, 'north': 1.0, 'south': 0.94, 'east': 0.96, 'west': 0.96}[face]

    def paint(self, face, w, h, cube):
        c = Canvas(w, h, mul(self.base, self.tone(face)))
        if face not in ('up', 'down') and h >= 4:
            if self.top_light:
                c.shade_rect(0, 0, w, 1, self.light)
            if self.ao:
                c.shade_rect(0, h - max(1, h // 6), w, max(1, h // 6), self.shadow)
        if self.outline and w >= 3 and h >= 3:
            for i in range(w):
                for j in (0, h - 1):
                    c.put(i, j, mul(c.get(i, j), self.outline))
            for j in range(h):
                for i in (0, w - 1):
                    c.put(i, j, mul(c.get(i, j), self.outline))
        if self.extra:
            self.extra(c, face, cube)
        if face in self.faces:
            self.faces[face](c, cube)
        return c


class Flat(Mat):
    def __init__(self, base, **kw):
        kw.setdefault('outline', 0)
        kw.setdefault('ao', False)
        kw.setdefault('top_light', False)
        super().__init__(base, **kw)


class Hair(Mat):
    """Anime hair: clumps of 3-4 px (darker gap between clumps), a glossy highlight band ('angel ring') drawn as
    short dashes, darker tips. Kept low-noise on purpose."""

    def __init__(self, base, *, dark=None, light=None, ring=None, tip_dark=True, clump=4, **kw):
        kw.setdefault('outline', 0)
        super().__init__(base, **kw)
        self.dark = hexc(dark) if dark else hue_shift(base, 0.72)
        self.lightc = hexc(light) if light else hue_shift(base, 1.22)
        self.ring = ring
        self.tip_dark = tip_dark
        self.clump = clump

    def paint(self, face, w, h, cube):
        b, d, l = self.base, self.dark, self.lightc
        gap = mix(b, d, 0.6)
        c = Canvas(w, h, b)
        seed = int(hashlib.md5(cube.name.encode()).hexdigest()[:4], 16) % self.clump
        if face in ('up', 'down'):
            for i in range(w):
                if (i + seed) % self.clump == 0:
                    for j in range(h):
                        if (j + i) % 5:
                            c.put(i, j, gap)
            if face == 'up':
                for i in range(w):
                    if (i + seed) % self.clump == 2:
                        for j in range(h // 3, h // 3 + 2):
                            c.put(i, j, mix(b, l, 0.6))
            else:
                c.shade_rect(0, 0, w, h, 0.72)
            return c
        for i in range(w):
            k = (i + seed) % self.clump
            if k == 0 and w > 2:
                start = (i * 7 + seed) % max(1, h // 3)
                for j in range(start, h):
                    c.put(i, j, gap)
        if self.ring and h >= 5 and cube.tags.get('ring', True):
            y = int(h * self.ring)
            for i in range(w):
                k = (i + seed) % self.clump
                if k in (1, 2):
                    c.put(i, y, l)
                    if k == 1:
                        c.put(i, y + 1, mix(b, l, 0.5))
        if self.tip_dark and h >= 3:
            tips = max(1, h // 6)
            for i in range(w):
                extra = 1 if (i + seed) % self.clump == 0 else 0
                for j in range(h - tips - extra, h):
                    c.put(i, j, mul(c.get(i, j), 0.8))
        if self.faces.get(face):
            self.faces[face](c, cube)
        if self.extra:
            self.extra(c, face, cube)
        return c


class Fn(Mat):
    """Fully custom painter: fn(canvas, face, cube)."""

    def __init__(self, fn, base='#ff00ff'):
        super().__init__(base, outline=0, ao=False)
        self.fn = fn

    def paint(self, face, w, h, cube):
        c = Canvas(w, h, (0, 0, 0, 0))
        self.fn(c, face, cube)
        return c


# ------------------------------------------------------------------ model

class Cube:
    def __init__(self, bone, origin, size, mat, inflate, rotation, pivot, faces, name, tags, ppu):
        self.bone, self.origin, self.size, self.mat = bone, origin, size, mat
        self.inflate, self.rotation, self.pivot = inflate, rotation, pivot
        self.faces, self.name, self.tags, self.ppu = faces, name, tags, ppu
        self.uv = {}

    def face_px(self, f):
        sx, sy, sz = self.size
        p = self.ppu
        if f in ('north', 'south'):
            return round(sx * p), round(sy * p)
        if f in ('east', 'west'):
            return round(sz * p), round(sy * p)
        return round(sx * p), round(sz * p)


class Model:
    def __init__(self, name):
        self.name = name
        self.bones = []
        self.bone_map = {}
        self.cubes = []
        self.tex = 256
        self._n = 0

    def bone(self, name, parent=None, pivot=(0, 0, 0), rotation=None):
        b = {'name': name, 'pivot': [round(v, 3) for v in pivot]}
        if parent:
            b['parent'] = parent
        if rotation:
            b['rotation'] = list(rotation)
        self.bones.append(b)
        self.bone_map[name] = b
        return name

    def has(self, bone):
        return bone in self.bone_map

    def box(self, bone, origin, size, mat, inflate=0, rot=None, pivot=None, faces=None, skip=(), name=None, ppu=PPU, **tags):
        fs = [f for f in (faces or FACES) if f not in skip]
        self._n += 1
        c = Cube(bone, tuple(origin), tuple(size), mat, inflate, rot, pivot, fs, name or f'{bone}{self._n}', tags, ppu)
        self.cubes.append(c)
        return c

    def plane(self, bone, origin, w, h, mat, face='north', name=None, ppu=PPU, **tags):
        """Zero-depth plane. origin = min corner. face: north (faces front) or south / east / west."""
        if face in ('north', 'south'):
            size = (w, h, 0)
        elif face in ('east', 'west'):
            size = (0, h, w)
        else:
            size = (w, 0, h)
        return self.box(bone, origin, size, mat, faces=[face], name=name, ppu=ppu, **tags)

    # -------------------------------------------------------------- build

    def _paint_all(self):
        rects = []      # (w, h, key)
        images = {}
        for c in self.cubes:
            for f in c.faces:
                w, h = c.face_px(f)
                if w <= 0 or h <= 0:
                    continue
                cv = c.mat.paint(f, w, h, c)
                key = hashlib.md5(cv.img.tobytes() + bytes([w, h])).hexdigest()
                if key not in images:
                    images[key] = cv.img
                    rects.append((w, h, key))
                c.uv[f] = (key, w, h)
        return rects, images

    def _pack(self, rects, size):
        order = sorted(rects, key=lambda r: (-r[1], -r[0]))
        pos = {}
        x = y = row = 0
        for w, h, key in order:
            if x + w > size:
                x, y, row = 0, y + row, 0
            if y + h > size:
                return None
            pos[key] = (x, y)
            x += w
            row = max(row, h)
        return pos

    def build(self):
        rects, images = self._paint_all()
        for size in (128, 256, 512):
            pos = self._pack(rects, size)
            if pos is not None:
                break
        else:
            raise ValueError(self.name + ': atlas does not fit in 512')
        self.tex = size
        img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
        for key, (x, y) in pos.items():
            img.paste(images[key], (x, y))
        # geometry
        for b in self.bones:
            b.pop('cubes', None)
        for c in self.cubes:
            uv = {}
            for f, (key, w, h) in c.uv.items():
                x, y = pos[key]
                if f == 'down':
                    uv[f] = {'uv': [x, y + h], 'uv_size': [w, -h]}
                else:
                    uv[f] = {'uv': [x, y], 'uv_size': [w, h]}
            if not uv:
                continue
            d = {'origin': [round(v, 3) for v in c.origin], 'size': [round(v, 3) for v in c.size], 'uv': uv}
            if c.inflate:
                d['inflate'] = c.inflate
            if c.rotation:
                d['rotation'] = list(c.rotation)
                d['pivot'] = [round(v, 3) for v in (c.pivot if c.pivot else c.origin)]
            self.bone_map[c.bone].setdefault('cubes', []).append(d)
        geo = {'format_version': '1.12.0', 'minecraft:geometry': [{
            'description': {'identifier': 'geometry.' + self.name, 'texture_width': size, 'texture_height': size,
                            'visible_bounds_width': 3, 'visible_bounds_height': 3.5, 'visible_bounds_offset': [0, 1.5, 0]},
            'bones': self.bones}]}
        return geo, img

    def stats(self):
        return dict(bones=len(self.bones), cubes=len(self.cubes), faces=sum(len(c.uv) for c in self.cubes), tex=self.tex)


def save(path_geo, path_png, model):
    geo, img = model.build()
    os.makedirs(os.path.dirname(path_geo), exist_ok=True)
    os.makedirs(os.path.dirname(path_png), exist_ok=True)
    with open(path_geo, 'w', encoding='utf-8') as f:
        json.dump(geo, f, indent=1)
    img.save(path_png)
    return model.stats()
