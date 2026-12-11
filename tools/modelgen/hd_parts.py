"""Shared outfit and accessory parts for the 1.2.0 HD roster (on top of hdkit)."""
from hd import Mat, Flat, Hair, Fn, hexc, mul, mix
from hdkit import arms, legs, torso, leg_x, arm_x, cloth, tie, buttons

MALE = dict(torso=(8.0, 11.0, 4.0), arm=(3.0, 11.5, 3.0), leg_w=3.5, head=(9.0, 7.0, 9.0), jaw=(7.5, 2.0, 7.5))
FEMALE = dict(torso=(7.0, 10.5, 3.5), arm=(2.75, 11.0, 2.75), leg_w=3.25, leg_d=3.25, head=(9.0, 7.0, 9.0),
              jaw=(6.5, 2.0, 7.0), neck=(2.5, 1.5, 2.5))
TEEN = dict(leg_h=10.5, torso=(7.4, 9.5, 3.6), arm=(2.8, 10.0, 2.8), leg_w=3.3, leg_d=3.3, head=(9.0, 7.0, 9.0),
            jaw=(7.0, 2.0, 7.0), neck=(2.6, 1.2, 2.6))
BIG = dict(leg_h=13.0, leg_w=4.0, leg_d=4.0, torso=(9.6, 12.0, 5.0), arm=(3.6, 12.5, 3.6), head=(9.0, 7.0, 9.0),
           jaw=(8.0, 2.0, 8.0), neck=(3.4, 1.5, 3.4))

LEAF = ["..PP..",
        ".P..P.",
        "P.PP.P",
        "P.P..P",
        ".PP.P.",
        "..PPP."]


def tufts(m, f, mat, spots, h=1.2, bone='head'):
    """Small rotated boxes on the crown so the hair outline is not a perfect box."""
    for i, (x, z, rx, rz) in enumerate(spots):
        m.box(bone, (x, f.y_top - 0.2, z), (2.4, h, 2.6), mat, rot=(rx, 0, rz), pivot=(x + 1.2, f.y_top - 0.2, z + 1.3),
              skip=('down',), name=f'tuft{i}', ring=False)


def spikes(m, f, mat, spec, bone='head', y=None):
    """Spiky hair: spec = [(x, z, w, h, rx, rz)], each spike rooted on the crown."""
    y0 = f.y_top - 0.8 if y is None else y
    for i, (x, z, w, h, rx, rz) in enumerate(spec):
        m.box(bone, (x - w / 2, y0, z - w / 2), (w, h, w), mat, rot=(rx, 0, rz), pivot=(x, y0, z), skip=('down',),
              name=f'spike{i}', ring=False)


def locks(m, f, mat, length, width=1.3, depth=2.6, z=None, rz=3, bone='head', y_top=None, name='lock'):
    """Side locks framing the face, from the temple down `length` units."""
    zz = f.z_face - 0.3 if z is None else z
    top = f.y_top - 1.0 if y_top is None else y_top
    for sx in (-1, 1):
        x = -f.hw / 2 - 0.7 if sx < 0 else f.hw / 2 + 0.7 - width
        m.box(bone, (x, top - length, zz), (width, length, depth), mat, rot=(0, 0, rz * sx), pivot=(x + width / 2, top, zz),
              name=f'{name}{sx}')


# ------------------------------------------------------------------ clothing

def suit(m, f, *, jacket_c='#202129', shirt_c='#EEEEEA', tie_c='#141418', pants_c='#1A1A20', shoe_c='#121214',
         skin_hand='#F0D3BF', tie_on=True, jacket=True, belt=True, lapel=1.35, jb_off=-1.5, legs_on=True):
    """White shirt with a tie, an open suit jacket, trousers and shoes (Public Safety devil hunters)."""
    def shirt_front(c, cube):
        cx = c.w // 2
        if tie_on:
            tie(c, cx, 1, c.h - 6, tie_c)
        for dx, dy in ((-3, 0), (-2, 1), (2, 0), (1, 1)):
            c.put(cx + dx, dy, mul(shirt_c, 0.85))
        if belt:
            c.hline(0, c.w - 1, c.h - 3, '#1A1A1E'); c.hline(0, c.w - 1, c.h - 2, '#1A1A1E')
            c.put(cx - 1, c.h - 3, '#9A9AA0'); c.put(cx, c.h - 3, '#9A9AA0')
    torso(m, f, Mat(shirt_c, outline=0, faces={'north': shirt_front}))
    if jacket:
        jt, jb = f.y_chest + 0.3, f.y_hip + jb_off
        m.box('body', (-f.tw / 2 - 0.3, jb, -f.td / 2 - 0.3), (f.tw + 0.6, jt - jb, f.td + 0.6), cloth(jacket_c, folds=(0.3, 0.72), outline=0.92),
              skip=('north', 'down'), name='jacket')

        def panel(side):
            def paint(c, cube):
                inner = c.w - 1 if side < 0 else 0
                for y in range(0, int(c.h * 0.42)):
                    for k in range(max(1, 3 - y // 3)):
                        c.put(inner - k if side < 0 else inner + k, y, mul(jacket_c, lapel))
                if side > 0:
                    c.put(1, int(c.h * 0.62), mul(jacket_c, 1.6))
                c.hline(1, c.w - 2, int(c.h * 0.74), mul(jacket_c, 0.7))
            return cloth(jacket_c, outline=0.92, faces={'north': paint})
        w = f.tw / 2 - 0.8
        for side in (-1, 1):
            x = -f.tw / 2 - 0.3 if side < 0 else f.tw / 2 + 0.3 - w
            m.box('body', (x, jb, -f.td / 2 - 0.55), (w, jt - jb, 0.4), panel(side), skip=('south',), name=f'panel{side}')
        m.box('body', (-f.tw * 0.4, f.y_chest - 0.4, f.td / 2 - 1.4), (f.tw * 0.8, 1.6, 1.6), Mat(jacket_c, outline=0.9), skip=('down',), name='collar')
        arms(m, f, cloth(jacket_c, outline=0.9), Mat(skin_hand, outline=0, ao=False, top_light=False), cuff=Flat(shirt_c))
    else:
        arms(m, f, cloth(shirt_c, outline=0.9, folds=()), Mat(skin_hand, outline=0, ao=False, top_light=False), cuff=Flat(mul(shirt_c, 0.9)))
    if legs_on:
        legs(m, f, cloth(pants_c, folds=(0.5,), outline=0.9), shoe=Mat(shoe_c, faces={'north': lambda c, cb: c.hline(0, c.w - 1, c.h - 1, mul(shoe_c, 1.8))}), shoe_h=1.5)


def shinobi(m, f, *, under='#2A3148', pants=None, skin='#F0D3BF', wraps='#E6E2D8', sandal='#2A3148', sleeves=True, swirl=None):
    """Navy long-sleeved undersuit, trousers with taped shins and open-toed sandals."""
    pants = pants or under
    torso(m, f, cloth(under, folds=(0.5,), outline=0.88))
    arm_mat = cloth(under, outline=0.88, extra=(lambda c, face, cube: _swirl(c, face, cube, swirl)) if swirl else None)
    arms(m, f, arm_mat if sleeves else Mat(skin, outline=0), Mat(skin, outline=0, ao=False, top_light=False), cuff=Flat(mul(under, 0.8)))
    sand = Mat(sandal, outline=0.8)
    for side, bone in ((-1, 'right_leg'), (1, 'left_leg')):
        x0 = leg_x(f, side)
        m.box(bone, (x0, 4.5, -f.leg_d / 2), (f.leg_w, f.leg_h - 4.5, f.leg_d), cloth(pants, folds=(0.5,), outline=0.88), skip=('up',))
        m.box(bone, (x0 + 0.05, 1.0, -f.leg_d / 2 + 0.05), (f.leg_w - 0.1, 3.6, f.leg_d - 0.1),
              Mat(wraps, outline=0.85, extra=lambda c, face, cube: [c.hline(0, c.w - 1, j, mul(wraps, 0.88)) for j in range(1, c.h, 2)]), name=f'wrap{side}')
        # sandal: sole + toes
        m.box(bone, (x0 - 0.1, 0, -f.leg_d / 2 - 0.7), (f.leg_w + 0.2, 0.6, f.leg_d + 0.8), sand, name=f'sole{side}')
        m.box(bone, (x0 + 0.1, 0.6, -f.leg_d / 2 - 0.65), (f.leg_w - 0.2, 0.8, 0.9), Mat(skin, outline=0.85,
              extra=lambda c, face, cube: [c.put(i, 0, mul(skin, 0.8)) for i in range(1, c.w, 2)] if face == 'north' else None), skip=('down',), name=f'toes{side}')
        m.box(bone, (x0 - 0.05, 0.6, -f.leg_d / 2 + 0.6), (f.leg_w + 0.1, 0.6, f.leg_d - 0.6), sand, skip=('down',), name=f'strap{side}')


def _swirl(c, face, cube, color):
    """Red spiral on the shoulder (outer side of the sleeve)."""
    side = -1 if cube.bone == 'right_arm' else 1
    if (side < 0 and face == 'west') or (side > 0 and face == 'east'):
        return
    if face not in ('east', 'west'):
        return
    x, y = c.w // 2 - 2, 2
    for (i, j) in ((1, 0), (2, 0), (3, 1), (3, 2), (2, 3), (1, 3), (0, 2), (1, 1), (2, 2)):
        c.put(x + i, y + j, color)


def flak_vest(m, f, color='#4E6B3A', pockets=True, collar=True, top=None):
    """Leaf village flak vest: thick, with scroll pockets on the chest and a padded collar."""
    vc = color

    def front(c, cube):
        cx = c.w // 2
        c.vline(cx, 0, c.h - 1, mul(vc, 0.7))
        if pockets:
            for side in (-1, 1):
                for k in range(2):
                    x0 = cx + (2 if side > 0 else -6) + k * 0
                    y0 = int(c.h * 0.32) + k * 5
                    c.rect(x0, y0, 4, 4, mul(vc, 1.12))
                    c.hline(x0, x0 + 3, y0, mul(vc, 0.75))
                    c.hline(x0, x0 + 3, y0 + 4, mul(vc, 0.75))
        c.hline(0, c.w - 1, c.h - 2, mul(vc, 0.8))

    def back(c, cube):
        # red spiral emblem on the back of the vest
        cx, cy = c.w // 2, int(c.h * 0.35)
        for (i, j) in ((0, -2), (1, -2), (2, -1), (2, 0), (2, 1), (1, 2), (0, 2), (-1, 2), (-2, 1), (-2, 0), (-1, -1), (0, -1), (1, 0), (0, 1)):
            c.put(cx + i, cy + j, '#B83A2E')
    y0 = f.y_hip + 1.0 if top is None else top
    m.box('body', (-f.tw / 2 - 0.4, y0, -f.td / 2 - 0.4), (f.tw + 0.8, f.y_chest - y0, f.td + 0.8),
          cloth(vc, outline=0.82, faces={'north': front, 'south': back}), skip=('down',), name='vest')
    if collar:
        m.box('body', (-f.tw / 2 + 0.2, f.y_chest - 0.6, -f.td / 2 - 0.6), (f.tw - 0.4, 1.4, f.td + 1.2),
              Mat(vc, outline=0.78, faces={'up': lambda c, cb: c.rect(2, 2, c.w - 4, c.h - 4, mul(vc, 0.5))}), name='vest_collar')
        for sx in (-1, 1):
            m.box('body', (sx * (f.tw / 2 + 0.4) - (1.6 if sx > 0 else 0), f.y_chest - 0.2, -f.td / 2 - 0.4), (1.6, 0.6, f.td + 0.8), Mat(vc, outline=0.8), name=f'vest_shoulder{sx}')


def headband(m, f, *, cloth_c='#252B42', plate=True, slash=False, y=None, h=1.6, tilt=0.0, tails=True, bone='head',
             plate_w=5.0, inflate=0.3, symbol=True):
    """Forehead protector: a cloth band around the head with a metal plate in front (optional scratch through it)."""
    yb = f.y_skull + 4.2 if y is None else y
    rot = (0, 0, tilt) if tilt else None
    piv = (0, yb + h / 2, 0)
    m.box(bone, (-f.hw / 2 - inflate, yb, -f.hd / 2 - inflate), (f.hw + 2 * inflate, h, f.hd + 2 * inflate), Flat(cloth_c, outline=0.8),
          rot=rot, pivot=piv, skip=('up', 'down'), name='band')

    def plate_paint(c, cube):
        c.hline(0, c.w - 1, 0, '#DDE2E8')
        c.hline(0, c.w - 1, c.h - 1, '#6E757E')
        for x in (1, c.w - 2):
            c.put(x, 1, '#5A6068'); c.put(x, c.h - 2, '#5A6068')
        if symbol:
            c.sprite(c.w // 2 - 3, max(0, c.h // 2 - 3), LEAF, {'P': '#4E555E'})
        if slash:
            for i in range(c.w):
                c.put(i, c.h // 2 + (1 if i % 4 < 2 else 0), '#2E3238')
    if plate:
        m.box(bone, (-plate_w / 2, yb - 0.1, -f.hd / 2 - inflate - 0.35), (plate_w, h + 0.2, 0.35),
              Mat('#A9B0B9', outline=0, ao=False, top_light=False, faces={'north': plate_paint}), rot=rot, pivot=piv, name='plate')
    if tails:
        for i, (dx, rz) in enumerate(((-0.6, 18), (0.2, -10))):
            m.box(bone, (dx, yb - 3.0, f.hd / 2 + inflate), (0.9, 3.2, 0.3), Flat(cloth_c), rot=(14, 0, rz), pivot=(dx + 0.45, yb + 0.2, f.hd / 2), name=f'band_tail{i}')


def arm_band(m, f, side, color, y_off=2.0, h=1.4, plate=None):
    bone = 'right_arm' if side < 0 else 'left_arm'
    x0 = arm_x(f, side)
    y = f.y_shoulder - y_off - h
    m.box(bone, (x0 - 0.2, y, -f.ad / 2 - 0.2), (f.aw + 0.4, h, f.ad + 0.4), Flat(color, outline=0.8), skip=('up', 'down'), name=f'armband{side}')
    if plate:
        m.box(bone, (x0 + (f.aw if side > 0 else -0.3), y - 0.1, -1.2), (0.3, h + 0.2, 2.4), Mat(plate, outline=0, faces={'east': plate_leaf, 'west': plate_leaf}), name=f'armplate{side}')


def plate_leaf(c, cube):
    c.hline(0, c.w - 1, 0, '#DDE2E8')
    c.sprite(c.w // 2 - 3, 0, LEAF[1:5], {'P': '#4E555E'})


def katana(m, f, *, scab='#1E1E26', hilt_c='#2A2A30', wrap='#C8C8D0', guard_c='#8A7A55', blade_len=12.6,
           stowed='hip', side=1, hand='right'):
    """Katana: `weapon_stowed` (at the hip or across the back) + `weapon_hand` (drawn, blade forward)."""
    scab_m = Mat(scab, outline=0.8)
    hilt = Mat(hilt_c, outline=0, extra=lambda c, face, cube: [c.put(i, j, wrap) for i in range(c.w) for j in range(c.h) if (j % 3 == 1 and i % 2 == 0)])
    guard = Flat(guard_c)
    if stowed == 'back':
        m.bone('weapon_stowed', 'body', (0, f.y_hip + 5, f.td / 2 + 0.8), rotation=(0, 0, -38 * side))
        m.box('weapon_stowed', (-0.6, f.y_hip - 4.0, f.td / 2 + 0.4), (1.2, 16.0, 0.9), scab_m, name='scabbard')
        m.box('weapon_stowed', (-0.9, f.y_hip + 12.0, f.td / 2 + 0.2), (1.8, 0.4, 1.3), guard, name='guard')
        m.box('weapon_stowed', (-0.5, f.y_hip + 12.4, f.td / 2 + 0.45), (1.0, 4.4, 0.8), hilt, name='hilt')
    else:
        # at the left hip, blade pointing back and down, hilt forward
        x = side * (f.tw / 2 + 0.6)
        m.bone('weapon_stowed', 'body', (x, f.y_hip + 0.5, 0), rotation=(-18, 0, 0))
        m.box('weapon_stowed', (x - 0.5, f.y_hip, -1.0), (1.0, 1.1, 13.0), scab_m, name='scabbard')
        m.box('weapon_stowed', (x - 0.8, f.y_hip - 0.2, -1.4), (1.6, 1.5, 0.4), guard, name='guard')
        m.box('weapon_stowed', (x - 0.45, f.y_hip + 0.05, -5.4), (0.9, 1.0, 4.0), hilt, name='hilt')
    katana_hand(m, f, hilt, guard, blade_len, hand)


def katana_hand(m, f, hilt, guard, blade_len=12.6, hand='right', blade_c='#D8DCE4', bone=None):
    side = -1 if hand == 'right' else 1
    ax = side * (f.x_arm + f.aw / 2)
    hy = f.y_shoulder - f.ah + 0.8
    bone = bone or ('weapon_hand' if hand == 'right' else 'weapon_hand_l')
    m.bone(bone, 'right_arm' if hand == 'right' else 'left_arm', (ax, hy, 0))
    blade = Mat(blade_c, outline=0, extra=lambda c, face, cube: c.hline(0, c.w - 1, 0, '#FFFFFF') if face in ('east', 'west') else None)
    m.box(bone, (ax - 0.4, hy - 0.5, -2.5), (0.8, 1.0, 4.4), hilt, name=f'{bone}_hilt')
    m.box(bone, (ax - 0.7, hy - 0.7, -2.9), (1.4, 1.4, 0.4), guard, name=f'{bone}_guard')
    m.box(bone, (ax - 0.2, hy - 0.4, -2.9 - blade_len), (0.4, 0.9, blade_len), blade, name=f'{bone}_blade')


def kunai(m, f, hand='right'):
    side = -1 if hand == 'right' else 1
    ax = side * (f.x_arm + f.aw / 2)
    hy = f.y_shoulder - f.ah + 0.8
    bone = 'weapon_hand' if hand == 'right' else 'weapon_hand_l'
    m.bone(bone, 'right_arm' if hand == 'right' else 'left_arm', (ax, hy, 0))
    m.box(bone, (ax - 0.3, hy - 0.4, -1.8), (0.6, 0.8, 2.6), Mat('#2A2A30', outline=0, extra=lambda c, face, cube: [c.put(i, j, '#C8C0B0') for i in range(c.w) for j in range(c.h) if j % 2 == 0]), name='kunai_grip')
    m.box(bone, (ax - 0.4, hy - 0.4, -2.4), (0.8, 0.8, 0.6), Flat('#3A3A40'), name='kunai_ring')
    m.box(bone, (ax - 0.5, hy - 0.3, -6.0), (1.0, 0.6, 3.6), Mat('#B8BEC6', outline=0.8), name='kunai_blade')


def pouch(m, f, x, y, z, color='#5A5040', w=2.0, h=1.8, d=1.4, name='pouch', bone='body'):
    m.box(bone, (x, y, z), (w, h, d), Mat(color, outline=0.75, faces={'north': lambda c, cb: c.hline(0, c.w - 1, 1, mul(color, 0.7))}), name=name)


def cape(m, f, color, *, top=None, bottom=None, emblem=None, hood=False, width=None, z=None, name='cloak', bone='cape', parent='body'):
    """Cape on its own bone (for sway). emblem(c, cube) paints the back."""
    top = f.y_chest if top is None else top
    bottom = f.y_hip - 3.5 if bottom is None else bottom
    w = (f.tw + 2.0) if width is None else width
    zz = f.td / 2 + 0.55 if z is None else z
    if not m.has(bone):
        m.bone(bone, parent, (0, top, zz))
    m.box(bone, (-w / 2, bottom, zz), (w, top - bottom, 0.6), cloth(color, folds=(0.25, 0.5, 0.75), faces={'south': emblem} if emblem else None), name=name)
    if hood:
        m.box(bone, (-3.6, top - 1.6, f.td / 2 - 0.2), (7.2, 2.4, 1.9), Mat(color, outline=0.8, faces={'up': lambda c, cb: c.rect(1, 1, c.w - 2, c.h - 2, mul(color, 0.6))}), name=f'{name}_hood')


def skirt(m, f, color, length=5.0, flare=0.6, pleats=True, y=None, name='skirt'):
    """Short skirt hanging from the hips (attached to the body so legs move under it)."""
    yt = f.y_hip + 1.0 if y is None else y

    def pl(c, face, cube):
        if pleats and face in ('north', 'south', 'east', 'west'):
            for x in range(1, c.w, 3):
                c.vline(x, 1, c.h - 1, mul(color, 0.82))
    m.box('body', (-f.tw / 2 - flare, yt - length, -f.td / 2 - flare), (f.tw + 2 * flare, length, f.td + 2 * flare),
          Mat(color, outline=0.8, extra=pl), skip=('up',), name=name)


def boots(m, f, color, h=5.5, toe=True, cuff=None, sole=None):
    for side, bone in ((-1, 'right_leg'), (1, 'left_leg')):
        x0 = leg_x(f, side)
        m.box(bone, (x0 - 0.15, 0, -f.leg_d / 2 - 0.15), (f.leg_w + 0.3, h, f.leg_d + 0.3),
              Mat(color, outline=0.8, faces={'north': lambda c, cb: (c.hline(0, c.w - 1, 0, mul(color, 1.3)), c.hline(0, c.w - 1, c.h - 1, sole or mul(color, 0.5)))}), name=f'boot{side}')
        if toe:
            m.box(bone, (x0 - 0.1, 0, -f.leg_d / 2 - 0.9), (f.leg_w + 0.2, 1.4, 0.8), Mat(color, outline=0.8), skip=('south',), name=f'toe{side}')
        if cuff:
            m.box(bone, (x0 - 0.3, h - 1.0, -f.leg_d / 2 - 0.3), (f.leg_w + 0.6, 1.0, f.leg_d + 0.6), Flat(cuff, outline=0.8), skip=('down',), name=f'bootcuff{side}')


def ears(m, f, skin, size=(0.5, 2.0, 1.5)):
    from hdkit import Skin
    for side in (-1, 1):
        x = -f.hw / 2 - size[0] if side < 0 else f.hw / 2
        m.box('head', (x, f.y_skull + 1.0, -0.75), size, Skin(skin), skip=('east',) if side > 0 else ('west',), name=f'ear{side}')
