"""1.2.0 HD models: Berserk (Guts), Black Clover (Asta, Noelle), Jujutsu Kaisen (Nobara), Demon Slayer (Tanjiro),
Bleach (Hanataro), and the mod's own Astral Spirit + fallback model."""
from hd import Model, Mat, Flat, Hair, Fn, hexc, mul, mix
from hdkit import Frame, skeleton, head, faces, FaceSpec, Skin, cloth, legs, arms, torso, leg_x, arm_x, EXPRESSIONS, tie
from hd_chars import hair_strands, wrap
from hd_parts import (MALE, FEMALE, TEEN, BIG, tufts, spikes, locks, cape, skirt, boots, katana, katana_hand, pouch)


def _hand_bone(m, f, hand='right'):
    side = -1 if hand == 'right' else 1
    ax = side * (f.x_arm + f.aw / 2)
    hy = f.y_shoulder - f.ah + 0.8
    bone = 'weapon_hand' if hand == 'right' else 'weapon_hand_l'
    m.bone(bone, 'right_arm' if hand == 'right' else 'left_arm', (ax, hy, 0))
    return bone, ax, hy


# ====================================================================== GUTS

def _dragonslayer(m, f, color='#5E6268', length=28.0, width=4.2, hilt='#3A2A1C'):
    """The huge slab sword: on the back (stowed, diagonal) and in the right hand (drawn, forward)."""
    def scratches(c, face, cube):
        for i in range(c.w):
            for j in range(c.h):
                if (i * 7 + j * 3) % 17 == 0:
                    c.put(i, j, mul(color, 0.8))
                elif (i * 5 + j * 11) % 23 == 0:
                    c.put(i, j, mul(color, 1.18))
    blade = Mat(color, outline=0.75, shadow=0.85, extra=scratches)
    grip = Mat(hilt, outline=0, extra=lambda c, face, cube: [c.hline(0, c.w - 1, j, mul(hilt, 0.7)) for j in range(0, c.h, 3)])
    guard = Mat('#4A4A50', outline=0.75)
    m.bone('weapon_stowed', 'body', (0, f.y_hip + 6, f.td / 2 + 1.5), rotation=(0, 0, 32))
    z = f.td / 2 + 0.5
    m.box('weapon_stowed', (-width / 2, f.y_hip + 6 - length * 0.62, z), (width, length, 1.2), blade, name='ds_blade')
    m.box('weapon_stowed', (-width / 2 - 0.6, f.y_hip + 6 + length * 0.38, z - 0.2), (width + 1.2, 1.0, 1.6), guard, name='ds_guard')
    m.box('weapon_stowed', (-0.6, f.y_hip + 7 + length * 0.38, z + 0.1), (1.2, 5.0, 1.0), grip, name='ds_grip')
    bone, ax, hy = _hand_bone(m, f)
    m.box(bone, (ax - 0.55, hy - 0.6, -3.2), (1.1, 1.2, 5.0), grip, name='h_grip')
    m.box(bone, (ax - width / 2 - 0.6, hy - 0.9, -3.8), (width + 1.2, 1.8, 0.8), guard, name='h_guard')
    m.box(bone, (ax - 0.6, hy - width / 2, -3.8 - length * 0.8), (1.2, width, length * 0.8), blade, name='h_blade')


def guts(costume='default'):
    hawk = costume == 'hawk'
    m = Model('guts' if not hawk else 'guts_hawk')
    f = Frame(**BIG)
    skeleton(m, f)
    skin = Skin('#E6C0A2')
    head(m, f, skin, ears=Skin('#DAB294'))

    def scars(c, expr):
        sc = '#A86E5A'
        for x in range(5, c.w - 5):
            c.put(x, 12, sc)              # across the bridge of the nose
        if not hawk:
            # the lost left eye (right on the image): closed, with a scar through the brow
            c.rect(c.w - 8, 8, 6, 4, skin.base)
            c.hline(c.w - 8, c.w - 4, 10, '#3A2A24')
            c.vline(c.w - 6, 6, 12, sc)
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kwdpk',
             '.sss.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#3A3A40', iris_dark='#24242A', pupil='#0E0E10', lash='#141414',
        brow='#121214', brow_shape=(0, 0, 1, 1), brow_w=5, mouth_y=15, lip='#9A6A5A', skin=skin.base, extra=scars,
        mouth={'neutral': 'flat', 'smile': 'smirk', 'angry': ['kttttk', '.kkkk.'], 'surprised': ['kk', 'kk'], 'hurt': 'hurt', 'blink': 'flat'}))
    hair = Hair('#17171B', dark='#0A0A0C', light='#3A3E48', ring=0.3)
    wrap(m, f, hair, top=0.6, back=1.0, side=0.5, side_down=0.0, back_down=-0.8)
    spikes(m, f, hair, [(-3.4, -3.2, 2.2, 2.8, -34, 30), (-1.0, -3.8, 2.4, 3.0, -40, 6), (1.6, -3.6, 2.2, 2.8, -36, -18),
                        (3.4, -2.6, 2.0, 2.4, -26, -36), (-3.0, 0.6, 2.2, 2.6, 20, 30), (0.0, 1.4, 2.4, 2.8, 30, 0),
                        (3.0, 0.6, 2.2, 2.6, 20, -30), (-1.4, 3.4, 2.2, 2.2, 52, 12), (1.6, 3.4, 2.2, 2.2, 52, -12)])
    bangs = [(-4.8, 1.6, 3.6, 12), (-3.0, 1.8, 3.0, 6), (-1.0, 1.6, 2.6, 0), (0.8, 1.8, 3.2, -6), (2.8, 1.8, 3.6, -12)]
    hair_strands(m, f, hair, bangs)
    if not hawk:
        # the white streak in his bangs
        m.box('head', (-0.9, f.y_top + 0.4 - 3.4, f.z_face - 0.75), (1.2, 3.4, 1.0), Hair('#D8D8DC', dark='#A8A8B0', light='#FFFFFF'), name='streak')
    # clothes: black tunic and trousers, dark plate on the chest and shoulders, belt with knives, boots
    dark = '#1F1F25'
    plate_c = '#8E959E' if hawk else '#34363E'
    torso(m, f, cloth(dark, folds=(0.5,), outline=0.85))
    plate = Mat(plate_c, outline=0.75, shadow=0.75, extra=lambda c, face, cube: [c.hline(1, c.w - 2, j, mul(plate_c, 1.2)) for j in range(2, c.h, 4)] if face in ('north', 'south') else None)
    m.box('body', (-f.tw / 2 - 0.4, f.y_hip + 4.5, -f.td / 2 - 0.4), (f.tw + 0.8, f.th - 4.5, f.td + 0.8), plate, skip=('down',), name='breastplate')
    m.box('body', (-f.tw / 2 - 0.5, f.y_hip - 0.2, -f.td / 2 - 0.5), (f.tw + 1.0, 1.4, f.td + 1.0),
          Mat('#4A3A2C', outline=0.75, faces={'north': lambda c, cb: [c.vline(x, 0, c.h - 1, '#9AA0A8') for x in range(2, c.w - 2, 3)]}), skip=('up', 'down'), name='knife_belt')
    for side, bone in ((-1, 'right_arm'), (1, 'left_arm')):
        x0 = arm_x(f, side)
        m.box(bone, (x0 - 0.6, f.y_shoulder - 3.4, -f.ad / 2 - 0.6), (f.aw + 1.2, 3.8, f.ad + 1.2), plate, name=f'pauldron{side}')
    arms(m, f, cloth(dark, outline=0.85), Mat('#2A2A30', outline=0.8), cuff=None)
    if not hawk:
        # the iron prosthetic left forearm
        x0 = arm_x(f, 1)
        m.box('left_arm', (x0 - 0.3, f.y_shoulder - f.ah - 0.2, -f.ad / 2 - 0.3), (f.aw + 0.6, 6.5, f.ad + 0.6),
              Mat('#5C5F66', outline=0.72, extra=lambda c, face, cube: [c.hline(0, c.w - 1, j, '#3E4046') for j in (2, 5, 9)]), name='prosthetic')
    legs(m, f, cloth(dark, folds=(0.5,), outline=0.85))
    boots(m, f, '#26262C', h=6.0, cuff='#3A3A42')
    if not hawk:
        cape(m, f, '#121216', top=f.y_chest + 0.2, bottom=3.0, width=f.tw + 3.0, hood=False)
    _dragonslayer(m, f, length=28.0 if not hawk else 22.0, width=4.2 if not hawk else 2.6, color='#5E6268' if not hawk else '#A8AEB6')
    return m


def guts_berserker():
    m = Model('guts_berserker')
    f = Frame(**BIG)
    skeleton(m, f)
    dark = '#1A1B21'

    def plates(c, face, cube):
        for j in range(2, c.h, 4):
            c.hline(0, c.w - 1, j, '#2A2C34')
        for i in range(0, c.w, 6):
            c.put(i, 1, '#3A3C46')
    arm_m = Mat(dark, outline=0.7, shadow=0.7, extra=plates)
    m.box('neck', (-f.nw / 2, f.y_chest - 0.5, -f.nd / 2), (f.nw, f.nh + 0.5, f.nd), arm_m, skip=('up', 'down'))
    m.box('head', (-f.hw / 2 - 0.3, f.y_skull, -f.hd / 2 - 0.3), (f.hw + 0.6, f.hh, f.hd + 0.6), arm_m, name='helm')
    m.box('head', (-f.jw / 2 - 0.3, f.y_head, -f.hd / 2 - 0.3), (f.jw + 0.6, f.jh, f.jd + 0.6), arm_m, skip=('up',), name='helm_jaw')
    # wolf-like snout with teeth and the glowing eyes
    snout = Mat(dark, outline=0.7, faces={'north': lambda c, cb: [c.put(i, c.h - 1 - (i % 2), '#D8D8D0') for i in range(c.w)]})
    m.box('head', (-2.4, f.y_head - 0.2, -f.hd / 2 - 3.8), (4.8, 3.0, 3.8), snout, name='snout')
    for sx in (-1, 1):
        m.box('head', (sx * 2.6 - 0.8, f.y_top - 1.0, -1.6), (1.6, 3.6, 1.6), arm_m, rot=(-24, 0, -26 * sx), pivot=(sx * 2.6, f.y_top - 1.0, -0.8), name=f'helm_ear{sx}')

    def eyes(expr):
        def p(c, face, cube):
            col = '#FF3A2A' if expr != 'blink' else '#801A14'
            for x0 in (4, c.w - 8):
                c.hline(x0, x0 + 3, 10, col)
                c.hline(x0 + 1, x0 + 2, 11, '#FFB080')
        return Fn(p)
    for e in EXPRESSIONS:
        m.plane('face_' + e, (-f.hw / 2 - 0.3, f.y_head, f.z_face - 0.35), f.hw + 0.6, f.face_h, eyes(e), name='face_' + e)
    torso(m, f, arm_m, inflate=0.3)
    arms(m, f, arm_m, Mat('#121218', outline=0.7), cuff=None)
    legs(m, f, arm_m)
    for side, bone in ((-1, 'right_arm'), (1, 'left_arm')):
        x0 = arm_x(f, side)
        m.box(bone, (x0 - 0.8, f.y_shoulder - 3.8, -f.ad / 2 - 0.8), (f.aw + 1.6, 4.4, f.ad + 1.6), arm_m, name=f'pauldron{side}')
        for k in range(2):
            m.box(bone, (x0 + f.aw / 2 - 0.5 + side * 1.2, f.y_shoulder + 0.4, -1.2 + k * 1.6), (1.0, 2.6, 1.0), arm_m, rot=(0, 0, -20 * side), pivot=(x0 + f.aw / 2, f.y_shoulder, 0), name=f'spike{side}{k}')
    boots(m, f, '#111116', h=6.0)
    cape(m, f, '#0C0C10', top=f.y_chest + 0.2, bottom=2.0, width=f.tw + 3.4)
    _dragonslayer(m, f)
    return m


# ====================================================================== ASTA

def _asta_hair(m, f):
    hair = Hair('#C9CDC2', dark='#9AA096', light='#EEF0EA', ring=0.3)
    wrap(m, f, hair, top=0.6, back=1.0, side=0.5, side_down=0.5, back_down=-0.5)
    spikes(m, f, hair, [(-3.6, -2.6, 2.2, 4.2, -14, 40), (-1.4, -3.4, 2.4, 4.6, -22, 14), (1.0, -3.4, 2.4, 4.6, -22, -12),
                        (3.4, -2.4, 2.2, 4.2, -14, -40), (-3.2, 1.0, 2.2, 3.8, 22, 36), (-0.4, 1.6, 2.4, 4.2, 30, 6),
                        (2.6, 1.2, 2.2, 3.8, 22, -32), (-1.2, 3.4, 2.2, 3.2, 48, 16), (1.4, 3.4, 2.2, 3.2, 48, -14)], y=f.y_top - 1.0)
    hair_strands(m, f, hair, [(-4.8, 1.8, 3.0, 16), (-2.6, 1.8, 2.4, 6), (-0.4, 1.8, 2.6, -4), (2.0, 1.8, 2.4, -8), (3.6, 1.4, 3.0, -18)])
    # black headband
    m.box('head', (-f.hw / 2 - 0.35, f.y_skull + 4.6, -f.hd / 2 - 0.35), (f.hw + 0.7, 1.6, f.hd + 0.7), Flat('#18181C', outline=0.8), skip=('up', 'down'), name='headband')


def _demon_slayer_sword(m, f):
    blade_c = '#1E1C1E'

    def rough(c, face, cube):
        for i in range(c.w):
            for j in range(c.h):
                if (i * 3 + j * 7) % 13 == 0:
                    c.put(i, j, '#3A3438')
        if face in ('east', 'west', 'north', 'south'):
            for j in range(0, c.h, 5):
                c.put(0, j, '#4A4448')
    blade = Mat(blade_c, outline=0.8, shadow=0.85, extra=rough)
    grip = Mat('#2A1E18', outline=0, extra=lambda c, face, cube: [c.hline(0, c.w - 1, j, '#5A4030') for j in range(0, c.h, 3)])
    m.bone('weapon_stowed', 'body', (0, f.y_hip + 5, f.td / 2 + 1.2), rotation=(0, 0, -40))
    z = f.td / 2 + 0.4
    m.box('weapon_stowed', (-1.8, f.y_hip - 9.0, z), (3.6, 19.0, 1.0), blade, name='dss_blade')
    m.box('weapon_stowed', (-0.5, f.y_hip + 10.0, z + 0.05), (1.0, 4.5, 0.9), grip, name='dss_grip')
    bone, ax, hy = _hand_bone(m, f)
    m.box(bone, (ax - 0.5, hy - 0.5, -2.8), (1.0, 1.0, 4.4), grip, name='h_grip')
    m.box(bone, (ax - 0.5, hy - 1.8, -18.0), (1.0, 3.6, 15.2), blade, name='h_blade')


def asta(costume='default'):
    bulls = costume == 'black_bulls'
    m = Model('asta' if not bulls else 'asta_black_bulls')
    f = Frame(leg_h=10.5, torso=(8.0, 9.5, 4.0), arm=(3.0, 10.0, 3.0), leg_w=3.5, head=(9.0, 7.0, 9.0), jaw=(7.4, 2.0, 7.4), neck=(2.8, 1.2, 2.8))
    skeleton(m, f)
    skin = Skin('#EFC9AA')
    head(m, f, skin, ears=Skin('#E4BC9C'))
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kdpdh',
             'kiill',
             '.kkk.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#3E9E52', iris_dark='#24703A', iris_light='#7ACC80', lash='#1E1E1A',
        brow='#8A9086', brow_shape=(1, 0, 0, 1), brow_w=4, mouth_y=15, lip='#A8665A', skin=skin.base,
        mouth={'neutral': 'grin', 'smile': 'grin', 'angry': 'angry', 'surprised': 'open', 'hurt': 'hurt', 'blink': 'grin'}))
    _asta_hair(m, f)
    # black sleeveless top, dark trousers, belt with the grimoire holder, boots; bare muscular arms
    torso(m, f, cloth('#1C1C20', folds=(0.5,), outline=0.85))
    skin_arm = Mat(skin.base, outline=0, ao=False, top_light=False, extra=lambda c, face, cube: c.hline(0, c.w - 1, 3, mul(skin.base, 0.92)) if face in ('north', 'south') else None)
    arms(m, f, skin_arm, Mat('#E8D8C0', outline=0.85, extra=lambda c, face, cube: c.hline(0, c.w - 1, 1, '#C8B8A0')), cuff=None)
    legs(m, f, cloth('#3A3A42', folds=(0.5,), outline=0.85))
    boots(m, f, '#5A4230', h=4.0, cuff='#6A5038')
    m.box('body', (-f.tw / 2 - 0.4, f.y_hip - 0.3, -f.td / 2 - 0.4), (f.tw + 0.8, 1.3, f.td + 0.8), Flat('#4A3A2C', outline=0.8), skip=('up', 'down'), name='belt')
    # the five-leaf grimoire hanging at the right hip
    book = Mat('#141416', outline=0.7, faces={'west': lambda c, cb: c.sprite(c.w // 2 - 2, c.h // 2 - 2, ['.G.G.', 'GGGGG', '.GGG.', 'GGGGG', '.G.G.'], {'G': '#C8A848'})})
    m.box('body', (-f.tw / 2 - 1.6, f.y_hip - 3.5, -1.4), (1.2, 3.6, 2.8), book, name='grimoire')
    if bulls:
        _bulls_robe(m, f)
    _demon_slayer_sword(m, f)
    return m


def _bulls_robe(m, f, short=True):
    """Black Bulls robe: a short black cloak over the shoulders with the gold bull emblem on the back."""
    robe = '#141418'

    def emblem(c, cube):
        cx, cy = c.w // 2, 4
        bull = ["G.......G",
                "GG.....GG",
                ".GGGGGGG.",
                "..GGGGG..",
                "..G.G.G..",
                "...GGG..."]
        c.sprite(cx - 4, cy, bull, {'G': '#D4AF4A'})
        c.hline(0, c.w - 1, c.h - 2, '#D4AF4A')
    cape(m, f, robe, top=f.y_chest + 0.4, bottom=f.y_hip + (2.0 if short else -4.0), width=f.tw + 2.4, emblem=emblem, hood=True)
    for sx in (-1, 1):
        x = -f.tw / 2 - 1.2 if sx < 0 else f.tw / 2 - 1.4
        m.box('body', (x, f.y_chest - 0.8, -f.td / 2 - 0.4), (2.6, 1.0, f.td + 1.2), Mat(robe, outline=0.8), name=f'robe_shoulder{sx}')
    m.box('body', (-0.6, f.y_chest - 1.4, -f.td / 2 - 0.6), (1.2, 1.0, 0.4), Flat('#D4AF4A'), name='robe_clasp')


def asta_black():
    m = asta()
    m.name = 'asta_black'
    f = Frame(leg_h=10.5, torso=(8.0, 9.5, 4.0), arm=(3.0, 10.0, 3.0), leg_w=3.5, head=(9.0, 7.0, 9.0), jaw=(7.4, 2.0, 7.4), neck=(2.8, 1.2, 2.8))
    black = Mat('#0E0E12', outline=0.6, extra=lambda c, face, cube: [c.put(i, j, '#24202A') for i in range(c.w) for j in range(c.h) if (i * 3 + j * 5) % 11 == 0])
    x0 = arm_x(f, 1)
    m.box('left_arm', (x0, f.y_shoulder - f.ah, -f.ad / 2), (f.aw, f.ah, f.ad), black, inflate=0.2, name='black_arm')
    for k in range(3):
        m.box('left_arm', (x0 + 0.3 + k * 0.9, f.y_shoulder - f.ah - 1.2, -f.ad / 2 - 0.2), (0.6, 1.4, 0.8), black, name=f'claw{k}')
    # horn on the right side of the head, tattered wing from the back
    m.box('head', (-f.hw / 2 + 0.3, f.y_top - 0.5, -1.0), (1.6, 4.5, 1.6), black, rot=(-10, 0, 18), pivot=(-f.hw / 2 + 1.1, f.y_top - 0.5, -0.2), name='horn')
    m.bone('wing', 'body', (1.0, f.y_chest - 1.0, f.td / 2 + 0.6))
    # bat-like wing: a bone with feather strips of decreasing length
    for k, (L, ry) in enumerate(((13.0, -18), (11.0, -26), (8.5, -34), (6.0, -42))):
        m.box('wing', (1.0 + k * 0.2, f.y_chest - 1.0 - L, f.td / 2 + 0.6 + k * 0.1), (2.6, L, 0.5), black,
              rot=(0, ry, 30 + k * 16), pivot=(1.0, f.y_chest - 1.0, f.td / 2 + 0.8), name=f'feather{k}')
    m.box('wing', (1.0, f.y_chest - 2.0, f.td / 2 + 0.5), (11.0, 1.2, 1.0), black, rot=(0, -22, 24), pivot=(1.0, f.y_chest - 1.0, f.td / 2 + 0.9), name='wing_bone')
    return m


# ====================================================================== NOELLE

def noelle(costume='default'):
    m = Model('noelle')
    f = Frame(**FEMALE)
    skeleton(m, f)
    skin = Skin('#F8E2D6')
    head(m, f, skin)
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kdpdh',
             'kiill',
             '.kkk.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#8A5ACB', iris_dark='#5E3A9A', iris_light='#BE96EC', lash='#2A2030',
        brow='#C4C6D0', brow_shape=(1, 0, 0, 1), brow_w=4, mouth_y=16, lip='#D06878', skin=skin.base,
        mouth={'neutral': 'small', 'smile': 'smile', 'angry': 'frown', 'surprised': 'open', 'hurt': 'hurt', 'blink': 'small'}))
    hair = Hair('#E4E6EE', dark='#B4B8C8', light='#FFFFFF', ring=0.3)
    wrap(m, f, hair, top=0.7, back=1.0, side=0.6, side_down=2.5, back_down=0.5)
    hair_strands(m, f, hair, [(-5.0, 1.6, 6.0, 4), (-3.5, 1.6, 4.4, 2), (-2.0, 1.6, 3.4, 0), (-0.5, 1.4, 4.0, -2),
                              (0.8, 1.6, 3.2, -2), (2.2, 1.6, 4.2, -4), (3.6, 1.4, 6.0, -6)])
    tufts(m, f, hair, [(-3.4, -3.2, -8, 12), (0.8, -3.4, -8, -10)], h=1.0)
    # long twin tails tied high on both sides of the head
    m.bone('hair_back', 'head', (0, f.y_top - 2.0, 1.0))
    for sx in (-1, 1):
        x = sx * (f.hw / 2 + 0.6)
        m.box('hair_back', (x - 1.0, f.y_top - 2.6, 0.2), (2.0, 1.4, 2.0), Flat('#2A2030'), name=f'tie{sx}')
        m.box('hair_back', (x - 1.4 + 0.6 * sx, f.y_top - 2.0 - 15.0, 0.0), (2.8, 15.0, 2.6), hair, rot=(6, 0, 6 * sx), pivot=(x, f.y_top - 2.0, 1.2), name=f'twintail{sx}')
        m.box('hair_back', (x - 1.0 + 1.4 * sx, f.y_top - 2.0 - 19.0, 0.3), (2.0, 4.4, 2.0), hair, rot=(6, 0, 6 * sx), pivot=(x, f.y_top - 2.0, 1.2), name=f'twintail_tip{sx}', ring=False)
    # white blouse, lavender ribbon, short pink skirt, pink stockings, dark boots
    def blouse(c, cube):
        cx = c.w // 2
        c.rect(cx - 2, 0, 4, 2, '#9A6ACB')
        c.put(cx - 3, 1, '#9A6ACB'); c.put(cx + 2, 1, '#9A6ACB')
        c.vline(cx, 2, 4, '#7A4AAB')
        c.hline(0, c.w - 1, c.h - 3, '#E890B0')
    torso(m, f, Mat('#F4F0F6', outline=0.88, faces={'north': blouse}))
    arms(m, f, cloth('#F4F0F6', outline=0.88), Mat(skin.base, outline=0, ao=False, top_light=False), cuff=Flat('#E890B0'))
    legs(m, f, Mat('#E6B2C8', outline=0.88), shoe=None)
    skirt(m, f, '#E890B0', length=5.0, flare=0.7)
    boots(m, f, '#2A2030', h=4.5, cuff='#4A3A56')
    _bulls_robe(m, f)
    return m


# ====================================================================== NOBARA

def nobara(costume='default'):
    m = Model('nobara')
    f = Frame(**FEMALE)
    skeleton(m, f)
    skin = Skin('#F8DFCF')
    head(m, f, skin)
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kdpdh',
             '.iil.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#8A5A34', iris_dark='#5A3A20', iris_light='#B8885A', lash='#2A1A14',
        brow='#A8602E', brow_shape=(1, 0, 0, 1), brow_w=4, mouth_y=15, lip='#C25C5C', skin=skin.base,
        mouth={'neutral': 'smirk', 'smile': 'grin', 'angry': ['ktttk', '.kkk.'], 'surprised': 'open', 'hurt': 'hurt', 'blink': 'smirk'}))
    # orange-brown bob, bangs swept to one side
    hair = Hair('#C8682E', dark='#984A1E', light='#EE9A5A', ring=0.32)
    wrap(m, f, hair, top=0.7, back=1.0, side=0.6, side_down=3.5, back_down=2.0)
    hair_strands(m, f, hair, [(-5.0, 1.8, 6.2, 12), (-3.3, 1.8, 5.2, 10), (-1.6, 1.8, 4.4, 8), (0.1, 1.6, 3.6, 6),
                              (1.6, 1.6, 3.0, 4), (3.0, 1.6, 3.6, 0)])
    tufts(m, f, hair, [(-3.4, -3.4, -10, 14), (0.6, -3.6, -10, -6), (-1.2, 1.2, 8, 4)], h=1.0)
    locks(m, f, hair, 8.4, width=1.5, depth=3.2)
    m.box('head', (-5.0, f.y_skull - 2.0, 1.8), (10.0, 3.6, 3.0), hair, skip=('up',), name='bob_back')

    # navy uniform jacket with gold buttons, pleated navy skirt, brown belt with the nails, black tights, brown shoes
    navy = '#1E2236'

    def jacket_front(c, cube):
        cx = c.w // 2
        c.vline(cx, 0, c.h - 1, mul(navy, 0.7))
        for y in range(3, c.h - 3, 4):
            c.put(cx + 1, y, '#D4AF4A')
        c.rect(cx - 3, 0, 6, 2, mul(navy, 1.25))
    torso(m, f, cloth(navy, folds=(0.25, 0.75), outline=0.85, faces={'north': jacket_front}))
    m.box('body', (-f.tw / 2 + 0.6, f.y_chest - 0.6, -f.td / 2 - 0.4), (f.tw - 1.2, 1.3, f.td + 0.8), Mat(navy, outline=0.8), name='collar')
    arms(m, f, cloth(navy, outline=0.85), Mat(skin.base, outline=0, ao=False, top_light=False), cuff=Flat(mul(navy, 1.3)))
    legs(m, f, Mat('#1A1A1E', outline=0.85, extra=lambda c, face, cube: c.vline(c.w // 2, 0, c.h - 1, '#26262C') if face == 'north' else None),
         shoe=Mat('#5A3A24', outline=0.8, faces={'north': lambda c, cb: c.hline(0, c.w - 1, c.h - 1, '#3A2414')}), shoe_h=1.4)
    skirt(m, f, navy, length=6.5, flare=0.7, y=f.y_hip + 0.6)
    m.box('body', (-f.tw / 2 - 0.5, f.y_hip, -f.td / 2 - 0.5), (f.tw + 1.0, 1.2, f.td + 1.0), Mat('#7A4A2A', outline=0.8, faces={'north': lambda c, cb: c.rect(c.w // 2 - 1, 0, 3, c.h, '#C8A848')}), skip=('up', 'down'), name='belt')
    # nail pouch on the belt
    pouch(m, f, f.tw / 2 - 0.2, f.y_hip - 2.0, -1.0, '#6A4028', w=1.2, h=2.2, d=2.0, name='nail_pouch')
    # hammer: on the belt when stowed, in the right hand when drawn; nails held in the left hand
    wood = Mat('#8A5A34', outline=0.8)
    metal = Mat('#8C929A', outline=0.75, extra=lambda c, face, cube: c.hline(0, c.w - 1, 0, '#C4CAD2') if face != 'down' else None)
    m.bone('weapon_stowed', 'body', (-f.tw / 2 - 0.8, f.y_hip, 0))
    m.box('weapon_stowed', (-f.tw / 2 - 1.3, f.y_hip - 5.0, -0.5), (0.9, 5.6, 0.9), wood, name='hammer_handle')
    m.box('weapon_stowed', (-f.tw / 2 - 1.6, f.y_hip - 0.2, -1.6), (1.5, 1.5, 3.2), metal, name='hammer_head')
    bone, ax, hy = _hand_bone(m, f)
    m.box(bone, (ax - 0.45, hy - 0.45, -6.0), (0.9, 0.9, 7.0), wood, name='h_handle')
    m.box(bone, (ax - 0.8, hy - 2.2, -7.6), (1.6, 3.6, 1.6), metal, name='h_head')
    bone_l, axl, hyl = _hand_bone(m, f, 'left')
    for k in range(3):
        m.box(bone_l, (axl - 1.0 + k * 0.8, hyl - 0.2, -3.4), (0.3, 0.3, 3.0), Flat('#C4CAD2'), name=f'nail{k}')
    return m


# ====================================================================== TANJIRO

def tanjiro(costume='default'):
    m = Model('tanjiro')
    f = Frame(leg_h=11.5, torso=(7.8, 10.5, 3.8), arm=(2.9, 11.0, 2.9), leg_w=3.4, leg_d=3.4, head=(9.0, 7.0, 9.0), jaw=(7.2, 2.0, 7.2))
    skeleton(m, f)
    skin = Skin('#F4D4BE')
    head(m, f, skin)

    def scar(c, expr):
        # the burn scar on the left side of the forehead
        for (i, j) in ((0, 0), (1, 0), (2, 1), (1, 2), (2, 2), (3, 3), (2, 4)):
            c.put(c.w - 7 + i, 1 + j, '#B04A3A')
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kdpdh',
             'kiill',
             '.kkk.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#A8323A', iris_dark='#6E1E24', iris_light='#D8686A', lash='#2A1414',
        brow='#5A1E18', brow_shape=(1, 0, 0, 0), brow_w=4, mouth_y=16, lip='#B06A5A', skin=skin.base, extra=scar,
        mouth={'neutral': 'small', 'smile': 'smile', 'angry': 'angry', 'surprised': 'open', 'hurt': 'hurt', 'blink': 'small'}))
    hair = Hair('#6A1E1C', dark='#40100E', light='#A84A3A', ring=0.32)
    wrap(m, f, hair, top=0.6, back=1.0, side=0.5, side_down=0.5)
    spikes(m, f, hair, [(-3.2, -3.0, 2.2, 2.6, -30, 30), (-0.8, -3.4, 2.2, 2.8, -34, 6), (1.6, -3.0, 2.2, 2.6, -30, -26),
                        (-2.8, 0.8, 2.2, 2.6, 22, 28), (0.4, 1.4, 2.2, 2.8, 30, -4), (3.0, 0.4, 2.0, 2.4, 16, -34),
                        (-0.6, 3.4, 2.2, 2.4, 50, 6)])
    # bangs swept away from the scar side
    hair_strands(m, f, hair, [(-5.0, 1.6, 4.4, 10), (-3.4, 1.8, 3.6, 6), (-1.6, 1.8, 3.0, 0), (0.2, 1.6, 2.6, -8), (3.4, 1.4, 3.4, -16)])
    # hanafuda earrings
    def card(c, face, cube):
        c.rect(0, 0, c.w, c.h, (240, 234, 220, 255))
        c.rect(c.w // 2 - 1 if c.w > 2 else 0, 1, min(2, c.w), 2, '#C82828')
    for sx in (-1, 1):
        x = sx * (f.hw / 2 + 0.6) - 0.15
        m.box('head', (x, f.y_skull - 2.4, -0.8), (0.3, 3.0, 1.6), Fn(card), name=f'earring{sx}')
    # black Demon Slayer uniform, white belt, green-and-black checkered haori, white leg wraps, sandals
    uni = '#1C1C24'
    torso(m, f, cloth(uni, outline=0.85, faces={'north': lambda c, cb: (c.vline(c.w // 2, 0, c.h - 1, '#2C2C36'), c.hline(0, c.w - 1, c.h - 2, '#E8E4DA'), c.hline(0, c.w - 1, c.h - 3, '#E8E4DA'))}))

    def checker(c, face, cube):
        for i in range(c.w):
            for j in range(c.h):
                c.put(i, j, '#2E8A50' if ((i // 3) + (j // 3)) % 2 == 0 else '#141416')
        if face in ('north', 'south', 'east', 'west'):
            c.hline(0, c.w - 1, c.h - 1, '#0E0E10')
    haori = Fn(checker)
    jt, jb = f.y_chest + 0.3, f.y_hip - 3.5
    m.box('body', (-f.tw / 2 - 0.35, jb, -f.td / 2 - 0.35), (f.tw + 0.7, jt - jb, f.td + 0.7), haori, skip=('north', 'down'), name='haori')
    w = f.tw / 2 - 1.2
    for side in (-1, 1):
        x = -f.tw / 2 - 0.35 if side < 0 else f.tw / 2 + 0.35 - w
        m.box('body', (x, jb, -f.td / 2 - 0.6), (w, jt - jb, 0.3), haori, skip=('south',), name=f'haori_front{side}')
    arms(m, f, haori, Mat(skin.base, outline=0, ao=False, top_light=False), cuff=Flat(uni))
    for side, bone in ((-1, 'right_leg'), (1, 'left_leg')):
        x0 = leg_x(f, side)
        m.box(bone, (x0, 5.0, -f.leg_d / 2), (f.leg_w, f.leg_h - 5.0, f.leg_d), cloth(uni, folds=(0.5,), outline=0.85), skip=('up',))
        m.box(bone, (x0 - 0.15, 0.8, -f.leg_d / 2 - 0.15), (f.leg_w + 0.3, 4.6, f.leg_d + 0.3),
              Mat('#ECE8DE', outline=0.82, extra=lambda c, face, cube: [c.hline(0, c.w - 1, j, '#D2CCC0') for j in range(1, c.h, 3)]), name=f'kyahan{side}')
        m.box(bone, (x0 - 0.1, 0, -f.leg_d / 2 - 0.7), (f.leg_w + 0.2, 0.8, f.leg_d + 0.8), Mat('#B8A07A', outline=0.8), name=f'waraji{side}')
    # the wooden box on his back
    box = Mat('#B6875A', outline=0.7, shadow=0.75, faces={'south': lambda c, cb: (c.hline(0, c.w - 1, 4, '#6A4A2E'), c.hline(0, c.w - 1, c.h - 5, '#6A4A2E'), c.rect(c.w // 2 - 2, c.h // 2 - 1, 4, 3, '#7A5434'))})
    m.box('body', (-3.6, f.y_hip - 3.0, f.td / 2 + 0.4), (7.2, 13.5, 4.2), box, name='wooden_box')
    for sx in (-1, 1):
        m.box('body', (sx * 2.6 - 0.4, f.y_hip + 2.0, -f.td / 2 - 0.55), (0.8, f.th - 2.0, f.td + 1.0), Flat('#7A5A3A'), skip=('up', 'down'), name=f'box_strap{sx}')
    katana(m, f, scab='#1A1A1E', hilt_c='#1E1E22', wrap='#2E8A50', guard_c='#2A2A2E', stowed='hip', side=1, blade_len=12.0)
    return m


# ====================================================================== HANATARO

def hanataro(costume='default'):
    m = Model('hanataro')
    f = Frame(leg_h=10.5, torso=(7.2, 9.5, 3.6), arm=(2.7, 10.0, 2.7), leg_w=3.2, leg_d=3.2, head=(9.0, 7.0, 9.0), jaw=(7.0, 2.0, 7.0), neck=(2.4, 1.2, 2.4))
    skeleton(m, f)
    skin = Skin('#F6DECE')
    head(m, f, skin)
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kdpdh',
             'kiill',
             '.kkk.'],
        eye_w=5, eye_x=3, eye_y=10, iris='#4A5A7A', iris_dark='#2E3A56', iris_light='#7A8AAE', lash='#1E1E2A',
        brow='#1E2234', brow_shape=(0, 0, -1, -1), brow_w=4, mouth_y=16, lip='#B66A60', skin=skin.base,
        mouth={'neutral': 'frown', 'smile': 'smile', 'angry': 'frown', 'surprised': 'open', 'hurt': 'hurt', 'blink': 'small'}))
    hair = Hair('#20253A', dark='#10131E', light='#46506E', ring=0.32)
    wrap(m, f, hair, top=0.7, back=1.0, side=0.6, side_down=2.5, back_down=0.5)
    hair_strands(m, f, hair, [(-5.0, 1.6, 5.4, 6), (-3.5, 1.6, 4.6, 4), (-2.0, 1.6, 4.0, 2), (-0.5, 1.6, 4.4, 0),
                              (1.0, 1.6, 4.0, -2), (2.4, 1.6, 4.6, -4), (3.7, 1.3, 5.4, -6)])
    tufts(m, f, hair, [(-3.4, -3.2, -10, 14), (0.6, -3.4, -10, -10), (-1.4, 1.0, 10, 4)], h=1.0)
    locks(m, f, hair, 6.0, width=1.3, depth=2.6)
    # Soul Reaper uniform: black kosode over a white undergarment, wide black hakama, white tabi and sandals
    blk = '#16161C'

    def kosode(c, cube):
        cx = c.w // 2
        for y in range(0, 7):
            c.put(cx - 3 + y // 2, y, '#ECEAE4')
            c.put(cx + 2 - y // 2, y, '#ECEAE4')
        for y in range(0, 6):
            for x in range(cx - 2 + y // 2, cx + 2 - y // 2):
                c.put(x, y, '#F4F2EC')
        c.hline(0, c.w - 1, c.h - 2, '#2A2A34')
    torso(m, f, cloth(blk, outline=0.85, faces={'north': kosode}))
    arms(m, f, cloth(blk, outline=0.85), Mat(skin.base, outline=0, ao=False, top_light=False), cuff=None)
    for side, bone in ((-1, 'right_arm'), (1, 'left_arm')):
        x0 = arm_x(f, side)
        m.box(bone, (x0 - 0.5, f.y_shoulder - f.ah + 2.0, -f.ad / 2 - 0.6), (f.aw + 1.0, 4.0, f.ad + 1.2), cloth(blk, outline=0.8), skip=('up',), name=f'wide_sleeve{side}')
    for side, bone in ((-1, 'right_leg'), (1, 'left_leg')):
        x0 = leg_x(f, side)
        m.box(bone, (x0 - 0.5, 1.0, -f.leg_d / 2 - 0.5), (f.leg_w + 1.0, f.leg_h - 1.0, f.leg_d + 1.0),
              cloth(blk, folds=(0.3, 0.7), outline=0.85), skip=('up',), name=f'hakama{side}')
        m.box(bone, (x0, 0.2, -f.leg_d / 2 - 0.4), (f.leg_w, 0.8, f.leg_d + 0.6), Mat('#F0EEE8', outline=0.85), skip=('up',), name=f'tabi{side}')
        m.box(bone, (x0 - 0.1, 0, -f.leg_d / 2 - 0.5), (f.leg_w + 0.2, 0.25, f.leg_d + 0.8), Flat('#8A6A4A'), name=f'zori{side}')
    m.box('body', (-f.tw / 2 - 0.3, f.y_hip, -f.td / 2 - 0.3), (f.tw + 0.6, 1.4, f.td + 0.6), Flat('#ECEAE4', outline=0.8), skip=('up', 'down'), name='obi')
    # the big medical supply pack on his back
    pack = Mat('#C8B898', outline=0.72, faces={'south': lambda c, cb: (c.rect(c.w // 2 - 1, 3, 2, 6, '#C03030'), c.rect(c.w // 2 - 3, 5, 6, 2, '#C03030'))})
    m.box('body', (-3.8, f.y_hip + 0.5, f.td / 2 + 0.3), (7.6, 9.0, 3.6), pack, name='med_pack')
    for sx in (-1, 1):
        m.box('body', (sx * 2.4 - 0.4, f.y_hip + 1.5, -f.td / 2 - 0.5), (0.8, f.th - 1.5, f.td + 1.0), Flat('#8A7A5A'), skip=('up', 'down'), name=f'pack_strap{sx}')
    katana(m, f, scab='#1E1E26', hilt_c='#2A2A30', wrap='#D8D4C8', guard_c='#6A6A70', stowed='hip', side=1, blade_len=10.5)
    return m


# ====================================================================== ASTRAL SPIRIT (the mod's own mascot)

def astral_spirit(costume='default'):
    m = Model('astral_spirit')
    f = Frame(**FEMALE)
    skeleton(m, f)
    body_c = '#7A52E0'

    def stars(c, face, cube):
        for i in range(c.w):
            for j in range(c.h):
                v = (i * 13 + j * 7 + len(cube.name)) % 29
                if v == 0:
                    c.put(i, j, '#FFFFFF')
                elif v == 7:
                    c.put(i, j, '#C8B0FF')
    glow = Mat(body_c, outline=0.7, shadow=0.75, extra=stars)
    head(m, f, Mat('#9B78F2', outline=0, ao=False, top_light=False))
    faces(m, f, FaceSpec(
        eye=['.hhh.',
             'hllll',
             '.hhh.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#E8DCFF', iris_light='#FFFFFF', lash='#5A3AC0', pupil='#FFFFFF',
        brow='#6A48D0', brow_shape=(0, 0, 0, 0), brow_w=3, mouth_y=15, lip='#5A3AC0', skin='#9B78F2', nose=False,
        mouth={'neutral': 'small', 'smile': 'smile', 'angry': 'frown', 'surprised': 'open', 'hurt': 'hurt', 'blink': 'small'}))
    # flowing hair of light, a crystal crown and a long robe that ends in a wisp
    hair = Hair('#B898FF', dark='#8A68E8', light='#F0E8FF', ring=0.3)
    wrap(m, f, hair, top=0.7, back=1.0, side=0.6, side_down=3.0, back_down=2.0)
    hair_strands(m, f, hair, [(-5.0, 1.6, 6.0, 4), (-3.0, 1.8, 4.0, 0), (1.2, 1.8, 4.0, 0), (3.4, 1.6, 6.0, -4)])
    m.bone('hair_back', 'head', (0, f.y_skull, f.hd / 2))
    m.box('hair_back', (-4.8, f.y_hip, f.hd / 2 - 0.6), (9.6, f.y_skull + 2 - f.y_hip, 1.6), hair, skip=('up',), name='mane')
    crystal = Mat('#E8E0FF', outline=0.7, extra=lambda c, face, cube: c.vline(0, 0, c.h - 1, '#FFFFFF'))
    for i, (x, h, rz) in enumerate(((-2.4, 2.4, 16), (0, 3.4, 0), (2.4, 2.4, -16))):
        m.box('head', (x - 0.5, f.y_top + 0.3, -2.6), (1.0, h, 1.0), crystal, rot=(-8, 0, rz), pivot=(x, f.y_top + 0.3, -2.1), name=f'crystal{i}')
    torso(m, f, glow)
    arms(m, f, glow, Mat('#B898FF', outline=0.7), cuff=Flat('#E8E0FF'))
    legs(m, f, glow)
    skirt(m, f, '#6A42D0', length=8.0, flare=0.9, pleats=False)
    m.bone('cape', 'body', (0, f.y_hip, f.td / 2))
    m.box('cape', (-1.4, 2.0, f.td / 2), (2.8, f.y_hip - 2.0, 1.6), glow, rot=(28, 0, 0), pivot=(0, f.y_hip, f.td / 2 + 0.8), name='wisp')
    return m


def fallback(costume='default'):
    """Shown when a character's model is missing: a neutral hooded traveller (no specific character)."""
    m = Model('fallback')
    f = Frame(**MALE)
    skeleton(m, f)
    skin = Skin('#EBCBB4')
    head(m, f, skin)
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kdpdh',
             '.iil.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#5A4A8A', lash='#2A2238', brow='#3A2A5A', brow_w=4, mouth_y=15, skin=skin.base))
    hood = '#5E48A8'
    m.box('head', (-f.hw / 2 - 0.7, f.y_skull + 1.0, -f.hd / 2 - 0.7), (f.hw + 1.4, f.hh + 0.4, f.hd + 1.4), Mat(hood, outline=0.8), skip=('north',), name='hood')
    m.box('head', (-f.hw / 2 - 0.7, f.y_top + 0.4, -f.hd / 2 - 1.2), (f.hw + 1.4, 1.0, 1.2), Mat(hood, outline=0.8), name='hood_rim')
    torso(m, f, cloth('#6E52B8', folds=(0.5,), outline=0.85))
    arms(m, f, cloth('#6E52B8', outline=0.85), Mat(skin.base, outline=0), cuff=Flat('#4A3A80'))
    legs(m, f, cloth('#2A2438', outline=0.85), shoe=Mat('#1A1622', outline=0.8))
    cape(m, f, '#4A3A80', bottom=4.0)
    return m


MISC = {'guts': (guts, ['hawk']), 'asta': (asta, ['black_bulls']), 'noelle': (noelle, []), 'nobara': (nobara, []),
        'tanjiro': (tanjiro, []), 'hanataro': (hanataro, []), 'astral_spirit': (astral_spirit, []), 'fallback': (fallback, [])}
MISC_FORMS = {'guts_berserker': guts_berserker, 'asta_black': asta_black}
