"""Character kit for the 1.2.0 HD models: skeleton with anime proportions, faces with expressions, hair, clothes.

Coordinate conventions (GeckoLib / Bedrock file space, 1 unit = 1/16 block):
  front = -Z, the character's right = -X, y up. Feet at y=0.
All painters use the skin-layout orientation documented in hd.py.
"""
from hd import Model, Mat, Flat, Hair, Fn, Canvas, hexc, mul, mix, hue_shift, PPU

EXPRESSIONS = ('neutral', 'smile', 'angry', 'surprised', 'hurt', 'blink')


# ------------------------------------------------------------------ frame (proportions)

class Frame:
    """Body measurements of one character. All values in model units."""

    def __init__(self, *, leg_h=12.0, leg_w=3.5, leg_d=3.5, hip_gap=0.25, torso=(8.0, 11.0, 4.0), arm=(3.0, 11.5, 3.0),
                 head=(9.0, 7.0, 9.0), jaw=(7.5, 2.0, 7.0), neck=(3.0, 1.5, 3.0), shoulder_drop=0.5):
        self.leg_h, self.leg_w, self.leg_d = leg_h, leg_w, leg_d
        self.hip_gap = hip_gap
        self.tw, self.th, self.td = torso
        self.aw, self.ah, self.ad = arm
        self.hw, self.hh, self.hd = head          # skull box (above the jaw)
        self.jw, self.jh, self.jd = jaw           # jaw / chin box
        self.nw, self.nh, self.nd = neck
        self.shoulder_drop = shoulder_drop
        self.y_hip = leg_h
        self.y_chest = leg_h + self.th            # top of torso
        self.y_head = self.y_chest + self.nh - 0.5  # bottom of the jaw
        self.y_skull = self.y_head + self.jh      # bottom of the skull box
        self.y_top = self.y_skull + self.hh
        self.face_h = self.jh + self.hh
        self.z_face = -self.hd / 2               # front of the face
        self.y_shoulder = self.y_chest - shoulder_drop
        self.x_arm = self.tw / 2                  # inner edge of the arms

    @property
    def head_center(self):
        return (0, self.y_head + self.face_h / 2, 0)


def skeleton(m: Model, f: Frame):
    m.bone('root')
    m.bone('right_leg', 'root', (-(f.hip_gap / 2 + f.leg_w / 2), f.y_hip, 0))
    m.bone('left_leg', 'root', ((f.hip_gap / 2 + f.leg_w / 2), f.y_hip, 0))
    m.bone('body', 'root', (0, f.y_hip, 0))
    m.bone('neck', 'body', (0, f.y_chest, 0))  # look-at rotation is applied here (code), never by animations
    m.bone('head', 'neck', (0, f.y_head, 0))
    ax = f.x_arm + f.aw / 2
    m.bone('right_arm', 'body', (-ax, f.y_shoulder - 0.5, 0))
    m.bone('left_arm', 'body', (ax, f.y_shoulder - 0.5, 0))
    hand_y = f.y_shoulder - f.ah + 1.0
    m.bone('item_right', 'right_arm', (-ax, hand_y, -0.5), rotation=(-90, 0, 0))
    m.bone('item_left', 'left_arm', (ax, hand_y, -0.5), rotation=(-90, 0, 0))
    for e in EXPRESSIONS:
        m.bone('face_' + e, 'head', (0, f.y_head + f.face_h / 2, 0))
    return f


# ------------------------------------------------------------------ standard parts

def legs(m, f, pants, shoe=None, shoe_h=2.0, sole=None, skip_top=True):
    """Two legs: pants down to the shoe, then a shoe box with a toe that sticks out a bit in front."""
    for side, bone in ((-1, 'right_leg'), (1, 'left_leg')):
        x0 = side * f.hip_gap / 2 + (-f.leg_w if side < 0 else 0)
        y0 = shoe_h if shoe else 0
        m.box(bone, (x0, y0, -f.leg_d / 2), (f.leg_w, f.leg_h - y0, f.leg_d), pants, skip=('up',) if skip_top else ())
        if shoe:
            m.box(bone, (x0 - 0.1, 0, -f.leg_d / 2 - 0.6), (f.leg_w + 0.2, shoe_h, f.leg_d + 0.7), shoe, skip=('up',))


def leg_x(f, side):
    return side * f.hip_gap / 2 + (-f.leg_w if side < 0 else 0)


def arms(m, f, sleeve, hand, cuff=None, hand_h=2.0, cuff_h=0.75):
    for side, bone in ((-1, 'right_arm'), (1, 'left_arm')):
        x0 = -f.x_arm - f.aw if side < 0 else f.x_arm
        top = f.y_shoulder
        y_hand = top - f.ah
        m.box(bone, (x0, y_hand + hand_h, -f.ad / 2), (f.aw, f.ah - hand_h, f.ad), sleeve)
        m.box(bone, (x0 + 0.1, y_hand, -f.ad / 2 + 0.1), (f.aw - 0.2, hand_h, f.ad - 0.2), hand, skip=('up',))
        if cuff:
            m.box(bone, (x0, y_hand + hand_h, -f.ad / 2), (f.aw, cuff_h, f.ad), cuff, inflate=0.12, skip=('up', 'down'))


def arm_x(f, side):
    return -f.x_arm - f.aw if side < 0 else f.x_arm


def torso(m, f, mat, inflate=0):
    m.box('body', (-f.tw / 2, f.y_hip, -f.td / 2), (f.tw, f.th, f.td), mat, inflate=inflate)


def head(m, f, skin, jaw_skin=None, ears=None):
    """Skull + narrower jaw (gives the face its shape) + neck."""
    m.box('neck', (-f.nw / 2, f.y_chest - 0.5, -f.nd / 2), (f.nw, f.nh + 0.5, f.nd), Mat(mul(skin.base, 0.86), outline=0, ao=False, top_light=False), skip=('up', 'down'))
    m.box('head', (-f.hw / 2, f.y_skull, -f.hd / 2), (f.hw, f.hh, f.hd), skin, name='skull')
    m.box('head', (-f.jw / 2, f.y_head, -f.hd / 2), (f.jw, f.jh, f.jd), jaw_skin or skin, skip=('up',), name='jaw')
    if ears:
        for side in (-1, 1):
            x = -f.hw / 2 - 0.5 if side < 0 else f.hw / 2
            m.box('head', (x, f.y_skull + 1.0, -0.75), (0.5, 2.0, 1.5), ears, skip=('east',) if side > 0 else ('west',))


# ------------------------------------------------------------------ skin

class Skin(Mat):
    """Skin with soft cel shading. The face (north of the skull / jaw) gets cheek shading only."""

    def __init__(self, base='#F7DCC8', **kw):
        kw.setdefault('outline', 0)
        kw.setdefault('ao', False)
        kw.setdefault('top_light', False)
        super().__init__(base, **kw)
        self.shadow_c = hue_shift(base, 0.86)

    def paint(self, face, w, h, cube):
        c = super().paint(face, w, h, cube)
        if cube.name == 'jaw' and face == 'north':
            # soft jaw-line shadow at the lower corners
            c.put(0, h - 1, self.shadow_c)
            c.put(w - 1, h - 1, self.shadow_c)
            c.hline(1, w - 2, h - 1, mix(self.base, self.shadow_c, 0.35))
        if cube.name == 'jaw' and face in ('east', 'west', 'down'):
            c.shade_rect(0, 0, w, h, 0.9)
        if face == 'down' and cube.name == 'skull':
            c.shade_rect(0, 0, w, h, 0.85)
        return c


# ------------------------------------------------------------------ faces

class FaceSpec:
    """Everything that makes a face individual. Eye templates are written for the character's RIGHT eye
    (left on the image, outer corner = first column); the left eye is mirrored.

    eye palette: k lash/outline, i iris, d iris dark (upper), l iris light (lower), p pupil, h highlight,
    w eye white, s soft skin shadow, r red (special pupils), b brow colour, x extra colour
    """

    def __init__(self, *, eye, eye_w, eye_x, eye_y, iris, iris_dark=None, iris_light=None, pupil='#1A1018',
                 lash='#2A1C1C', brow='#3A2A22', brow_y=None, brow_shape=(0, 0, 0, 0), brow_w=4, mouth_y=None,
                 lip='#C27A6A', skin='#F7DCC8', mouth=None, nose=True, extra=None, smile_eyes=None, teeth_fang=False,
                 eye_closed_happy=False, red='#D02020', xcol='#FFFFFF'):
        self.eye = eye
        self.eye_w = eye_w
        self.eye_x = eye_x            # x of the right eye's first column (image)
        self.eye_y = eye_y            # top row of the eye template
        self.pal = {'k': hexc(lash), 'i': hexc(iris), 'd': hexc(iris_dark) if iris_dark else hue_shift(iris, 0.7),
                    'l': hexc(iris_light) if iris_light else hue_shift(iris, 1.25), 'p': hexc(pupil),
                    'h': (255, 255, 255, 255), 'w': (250, 246, 242, 255), 's': hue_shift(skin, 0.84),
                    'r': hexc(red), 'b': hexc(brow), 'x': hexc(xcol), 'm': hexc(lip), 'M': hue_shift(lip, 0.65),
                    't': (250, 250, 248, 255)}
        self.brow_y = brow_y if brow_y is not None else eye_y - 2
        self.brow_shape = brow_shape  # per-column y offsets of the neutral brow (outer -> inner)
        self.brow_w = brow_w
        self.mouth_y = mouth_y
        self.mouth = mouth or {}
        self.nose = nose
        self.extra = extra
        self.skin = hexc(skin)
        self.teeth_fang = teeth_fang
        self.eye_closed_happy = eye_closed_happy
        self.smile_eyes = smile_eyes


def _eye_rows(spec, expr):
    rows = list(spec.eye)
    w = spec.eye_w
    if expr == 'blink' or (expr == 'smile' and spec.eye_closed_happy):
        # closed: a single lash line, slightly curved (happy = upward arc)
        n = len(rows)
        out = ['.' * w for _ in range(n)]
        mid = n // 2
        if expr == 'smile':
            out[mid] = '.' + 'k' * (w - 2) + '.'
            out[mid + 1] = 'k' + '.' * (w - 2) + 'k'
        else:
            out[mid] = 'k' * w
            out[mid + 1] = '.' + 's' * (w - 2) + '.'
        return out
    if expr == 'angry':
        # upper lid comes down: first iris row becomes lash, outer top lash removed (sharper)
        rows = rows[:]
        if len(rows) >= 3:
            rows[1] = ''.join('k' if ch not in '.w' else ch for ch in rows[1])
        rows[0] = '.' + rows[0][1:]
        return rows
    if expr == 'surprised':
        # eyes wider: an extra white row and a tiny pupil
        rows = [r.replace('p', 'i').replace('d', 'i') for r in rows]
        mid = len(rows) // 2
        r = list(rows[mid])
        centre = w // 2
        r[centre] = 'p'
        rows[mid] = ''.join(r)
        rows.insert(1, ''.join('w' if ch not in '.k' else ch for ch in rows[1]))
        return [rows[0]] + rows[1:]
    if expr == 'hurt':
        # squeezed shut: '>' shape
        n = len(rows)
        out = ['.' * w for _ in range(n)]
        out[max(0, n // 2 - 1)] = 'kk' + '.' * (w - 2)
        out[n // 2] = '.' + 'k' * (w - 1)
        if n // 2 + 1 < n:
            out[n // 2 + 1] = 'kk' + '.' * (w - 2)
        return out
    return rows


def _brow(c, spec, expr, x, mirror):
    w = spec.brow_w
    shape = list(spec.brow_shape)
    shape = (shape + [shape[-1]] * w)[:w]
    if expr == 'angry':
        shape = [shape[i] + (i * 2 // max(1, w - 1)) for i in range(w)]
        shape = [s + (1 if i >= w - 2 else 0) for i, s in enumerate(shape)]
    elif expr == 'surprised':
        shape = [s - 1 for s in shape]
    elif expr == 'hurt':
        shape = [shape[i] - (1 if i >= w - 2 else 0) for i in range(w)]
    for i in range(w):
        xx = x + i if not mirror else x - i
        c.put(xx, spec.brow_y + shape[i], spec.pal['b'])


MOUTHS = {
    # centred templates (drawn at the face centre); palette as above
    'neutral': ['mm'],
    'smile': ['m..m', '.mm.'],
    'grin': ['kttttk', '.kkkk.'],
    'fang_grin': ['kttttk', '.kktk.'],
    'angry': ['kttk', 'k..k'],
    'frown': ['.mm.', 'm..m'],
    'surprised': ['.kk.', 'kMMk', '.kk.'],
    'hurt': ['k.kk', '.k..'],
    'flat': ['mmm'],
    'small': ['m'],
    'smirk': ['..m', 'mm.'],
    'open': ['kMMk', '.kk.'],
}


def face_painter(spec: FaceSpec, expr, f: Frame):
    def paint(c: Canvas, face, cube):
        W = c.w
        # eyes
        rows = _eye_rows(spec, expr)
        if expr == 'smile' and spec.smile_eyes:
            rows = spec.smile_eyes
        top = spec.eye_y - (1 if expr == 'surprised' else 0)
        c.sprite(spec.eye_x, top, rows, spec.pal)
        c.sprite(W - spec.eye_x - spec.eye_w, top, rows, spec.pal, flip=True)
        # brows
        _brow(c, spec, expr, spec.eye_x, False)
        _brow(c, spec, expr, W - 1 - spec.eye_x, True)
        # nose
        if spec.nose:
            ny = spec.eye_y + len(spec.eye) + 1
            c.put(W // 2 - 1 if W % 2 == 0 else W // 2, ny, spec.pal['s'])
        # mouth
        key = spec.mouth.get(expr, {'neutral': 'neutral', 'smile': 'smile', 'angry': 'angry', 'surprised': 'surprised',
                                    'hurt': 'hurt', 'blink': 'neutral'}[expr])
        tpl = MOUTHS[key] if isinstance(key, str) else key
        mw = max(len(r) for r in tpl)
        c.sprite((W - mw) // 2, spec.mouth_y, tpl, spec.pal)
        if spec.extra:
            spec.extra(c, expr)
    return paint


def faces(m, f, spec):
    """Six expression planes in front of the face (only one is shown at a time by the renderer)."""
    for e in EXPRESSIONS:
        m.plane('face_' + e, (-f.hw / 2, f.y_head, f.z_face - 0.03), f.hw, f.face_h, Fn(face_painter(spec, e, f)), name='face_' + e)


# ------------------------------------------------------------------ clothes painters

def cloth(base, *, folds=(), seam=None, light=1.06, shadow=0.84, outline=0.9, extra=None, faces=None):
    """Fabric: cel-shaded base, optional vertical fold lines (x positions as fractions of the width)."""
    def ex(c, face, cube):
        if face in ('north', 'south'):
            for fx in folds:
                x = int(c.w * fx)
                for j in range(c.h // 5, c.h - 1):
                    if (j + x) % 7 != 0:
                        c.put(x, j, mul(c.get(x, j), 0.9))
        if extra:
            extra(c, face, cube)
    return Mat(base, light=light, shadow=shadow, outline=outline, extra=ex, faces=faces)


def strip(c, x0, x1, color, y0=0, y1=None):
    for x in range(x0, x1 + 1):
        for y in range(y0, (c.h - 1 if y1 is None else y1) + 1):
            c.put(x, y, color)


def buttons(c, x, ys, color):
    for y in ys:
        c.put(x, y, color)


def tie(c, cx, y0, y1, color, knot=None):
    """Necktie centred at cx (2 px wide), knot at y0, pointed end at y1."""
    k = knot or mul(color, 1.25)
    c.rect(cx - 1, y0, 2, 2, k)
    for y in range(y0 + 2, y1):
        c.put(cx - 1, y, color)
        c.put(cx, y, mul(color, 0.85))
    c.put(cx - 1, y1, mul(color, 0.8))
