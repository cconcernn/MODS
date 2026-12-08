"""Tiny GeckoLib (Bedrock geometry) model builder with automatic box-UV packing and procedural cel-style painting."""
import json, os, random
from PIL import Image


def clamp(v):
    return max(0, min(255, int(v)))


def shade(c, f):
    return tuple(clamp(x * f) for x in c[:3]) + ((c[3],) if len(c) > 3 else (255,))


def hexc(h, a=255):
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


FACE_LIGHT = {'up': 1.12, 'down': 0.72, 'front': 1.0, 'back': 0.86, 'side1': 0.92, 'side2': 0.92}


class Mat:
    """A material paints the faces of a cube. `faces` may override individual faces with callables(img, x, y, w, h, mat)."""

    def __init__(self, color, outline=0.72, noise=5, faces=None, light=True):
        self.color = hexc(color) if isinstance(color, str) else color
        self.outline = outline
        self.noise = noise
        self.faces = faces or {}
        self.light = light

    def paint(self, img, face, x, y, w, h, rnd):
        if w <= 0 or h <= 0:
            return
        f = FACE_LIGHT[face] if self.light else 1.0
        base = shade(self.color, f)
        px = img.load()
        for i in range(w):
            for j in range(h):
                n = rnd.randint(-self.noise, self.noise) if self.noise else 0
                # soft vertical gradient for a cel-shaded look
                g = 1.0 + (0.05 if j < h * 0.3 else (-0.05 if j > h * 0.75 else 0))
                c = tuple(clamp(base[k] * g + n) for k in range(3)) + (base[3],)
                if self.outline and (i == 0 or j == 0 or i == w - 1 or j == h - 1) and w > 2 and h > 2:
                    c = shade(c, self.outline)
                px[x + i, y + j] = c
        if face in self.faces:
            self.faces[face](img, x, y, w, h, self)


class Model:
    def __init__(self, name, tex=128):
        self.name = name
        self.tex = tex
        self.bones = []
        self.bone_map = {}
        self.cubes = []  # (bone, dict, mat, (w,h,d))
        self._u = 0
        self._v = 0
        self._row_h = 0

    def bone(self, name, parent=None, pivot=(0, 0, 0), rotation=None):
        b = {'name': name, 'pivot': list(pivot)}
        if parent:
            b['parent'] = parent
        if rotation:
            b['rotation'] = list(rotation)
        self.bones.append(b)
        self.bone_map[name] = b
        return b

    def _alloc(self, w, h, d):
        tw, th = 2 * (d + w), d + h
        tw, th = max(tw, 1), max(th, 1)
        if self._u + tw > self.tex:
            self._u = 0
            self._v += self._row_h
            self._row_h = 0
        if self._v + th > self.tex:
            raise ValueError(f'{self.name}: texture atlas full')
        u, v = self._u, self._v
        self._u += tw
        self._row_h = max(self._row_h, th)
        return u, v

    def cube(self, bone, origin, size, mat, inflate=0, rotation=None, pivot=None, mirror=False):
        w, h, d = [int(round(s)) for s in size]
        c = {'origin': [round(o, 3) for o in origin], 'size': list(size), 'uv': [0, 0]}
        if inflate:
            c['inflate'] = inflate
        if rotation:
            c['rotation'] = list(rotation)
            c['pivot'] = list(pivot if pivot else origin)
        if mirror:
            c['mirror'] = True
        self.bone_map[bone].setdefault('cubes', []).append(c)
        self.cubes.append((bone, c, mat, (w, h, d)))
        return c

    def pack(self):
        """Shelf-packs all cube UV boxes (tallest first); grows the texture from 128 to 256 when needed."""
        order = sorted(self.cubes, key=lambda t: (-(t[3][2] + t[3][1]), -(2 * (t[3][0] + t[3][2]))))
        for tex in (128, 256):
            self.tex = tex
            self._u = self._v = self._row_h = 0
            try:
                for bone, c, mat, (w, h, d) in order:
                    c['uv'] = list(self._alloc(w, h, d))
                return
            except ValueError:
                continue
        raise ValueError(self.name + ': does not fit in 256x256')

    def geo_json(self, ident):
        self.pack()
        return {'format_version': '1.12.0', 'minecraft:geometry': [{
            'description': {'identifier': 'geometry.' + ident, 'texture_width': self.tex, 'texture_height': self.tex,
                            'visible_bounds_width': 3, 'visible_bounds_height': 3.5, 'visible_bounds_offset': [0, 1.5, 0]},
            'bones': self.bones}]}

    def texture(self, mats_override=None, seed=1):
        """Paints all cubes. mats_override maps original Mat -> replacement Mat (for costumes)."""
        img = Image.new('RGBA', (self.tex, self.tex), (0, 0, 0, 0))
        rnd = random.Random(seed)
        for bone, c, mat, (w, h, d) in self.cubes:
            m = (mats_override or {}).get(id(mat), mat) if mats_override else mat
            u, v = c['uv']
            m.paint(img, 'up', u + d, v, w, d, rnd)
            m.paint(img, 'down', u + d + w, v, w, d, rnd)
            m.paint(img, 'side1', u, v + d, d, h, rnd)
            m.paint(img, 'front', u + d, v + d, w, h, rnd)
            m.paint(img, 'side2', u + d + w, v + d, d, h, rnd)
            m.paint(img, 'back', u + 2 * d + w, v + d, w, h, rnd)
        return img


def save_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=1)
