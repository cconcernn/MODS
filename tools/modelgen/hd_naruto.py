"""1.2.0 HD models: Naruto (Kakashi, Itachi, Iruka, Konohamaru, Shikamaru, Rock Lee, Gaara) + ANBU costumes, Susanoo."""
from hd import Model, Mat, Flat, Hair, Fn, hexc, mul, mix
from hdkit import Frame, skeleton, head, faces, FaceSpec, Skin, cloth, legs, arms, torso, leg_x, arm_x, EXPRESSIONS
from hd_chars import hair_strands, wrap
from hd_parts import (MALE, TEEN, tufts, spikes, locks, shinobi, flak_vest, headband, arm_band, kunai, pouch, cape,
                      katana_hand, katana, LEAF)

NAVY = '#2A3148'


def _belt_pouches(m, f, color='#4A4E5A'):
    pouch(m, f, -f.tw / 2 + 0.2, f.y_hip - 1.2, f.td / 2 - 0.4, color, w=2.2, h=2.0, d=1.4, name='pouch_back')
    pouch(m, f, f.tw / 2 - 0.2, f.y_hip - 4.0, -0.9, color, w=0.9, h=2.4, d=1.8, name='holster')


def _anbu(m, f, skin, swirl_side=1):
    """ANBU: black sleeveless undershirt, grey armour vest, bare upper arms, arm guards, a tanto on the back."""
    torso(m, f, cloth('#1C1D24', outline=0.88))
    vest = '#A6AAB0'

    def plates(c, face, cube):
        if face in ('north', 'south'):
            for y in range(3, c.h - 2, 4):
                c.hline(1, c.w - 2, y, mul(vest, 0.82))
            c.vline(c.w // 2, 1, c.h - 2, mul(vest, 0.78))
    m.box('body', (-f.tw / 2 - 0.35, f.y_hip + 2.5, -f.td / 2 - 0.35), (f.tw + 0.7, f.th - 2.0, f.td + 0.7), Mat(vest, outline=0.8, extra=plates), skip=('down',), name='armor')
    for sx in (-1, 1):
        m.box('body', (sx * (f.tw / 2 + 0.35) - (1.8 if sx > 0 else 0), f.y_chest - 0.6, -f.td / 2 - 0.35), (1.8, 0.7, f.td + 0.7), Flat(mul(vest, 0.85)), name=f'armor_strap{sx}')

    def tattoo(c, face, cube):
        if face in ('east', 'west') and cube.bone == ('left_arm' if swirl_side > 0 else 'right_arm'):
            x = c.w // 2 - 2
            for (i, j) in ((1, 2), (2, 2), (3, 3), (3, 4), (2, 5), (1, 5), (0, 4), (1, 3), (2, 4)):
                c.put(x + i, j, '#B8282C')
    arms(m, f, Mat(skin.base, outline=0, ao=False, top_light=False, extra=tattoo), Mat('#1C1D24', outline=0.8), cuff=None)
    for side, bone in ((-1, 'right_arm'), (1, 'left_arm')):
        x0 = arm_x(f, side)
        m.box(bone, (x0 - 0.2, f.y_shoulder - f.ah + 2.0, -f.ad / 2 - 0.2), (f.aw + 0.4, 4.5, f.ad + 0.4), Mat(vest, outline=0.78), name=f'guard{side}')
        m.box(bone, (x0 - 0.1, f.y_shoulder - f.ah + 6.5, -f.ad / 2 - 0.1), (f.aw + 0.2, 1.6, f.ad + 0.2), Flat('#1C1D24'), skip=('up', 'down'), name=f'glove_top{side}')
    shinobi_legs(m, f, '#1C1D24', skin.base)
    # tanto across the back (stowed) + in the hand
    hilt = Mat('#2A2A30', outline=0, extra=lambda c, face, cube: [c.put(i, j, '#D8D4C8') for i in range(c.w) for j in range(c.h) if (j % 3 == 1 and i % 2 == 0)])
    m.bone('weapon_stowed', 'body', (0, f.y_hip + 5, f.td / 2 + 0.8), rotation=(0, 0, 40))
    m.box('weapon_stowed', (-0.55, f.y_hip + 0.5, f.td / 2 + 0.4), (1.1, 11.0, 0.9), Mat('#1A1A20', outline=0.8), name='scabbard')
    m.box('weapon_stowed', (-0.45, f.y_hip + 11.5, f.td / 2 + 0.45), (0.9, 3.4, 0.8), hilt, name='hilt')
    katana_hand(m, f, hilt, Flat('#3A3A40'), blade_len=9.0)


def shinobi_legs(m, f, pants, skin):
    sand = Mat('#2A3148', outline=0.8)
    for side, bone in ((-1, 'right_leg'), (1, 'left_leg')):
        x0 = leg_x(f, side)
        m.box(bone, (x0, 4.5, -f.leg_d / 2), (f.leg_w, f.leg_h - 4.5, f.leg_d), cloth(pants, folds=(0.5,), outline=0.88), skip=('up',))
        m.box(bone, (x0 + 0.05, 1.0, -f.leg_d / 2 + 0.05), (f.leg_w - 0.1, 3.6, f.leg_d - 0.1),
              Mat('#E6E2D8', outline=0.85, extra=lambda c, face, cube: [c.hline(0, c.w - 1, j, '#CCC8BE') for j in range(1, c.h, 2)]), name=f'wrap{side}')
        m.box(bone, (x0 - 0.1, 0, -f.leg_d / 2 - 0.7), (f.leg_w + 0.2, 0.6, f.leg_d + 0.8), sand, name=f'sole{side}')
        m.box(bone, (x0 + 0.1, 0.6, -f.leg_d / 2 - 0.65), (f.leg_w - 0.2, 0.8, 0.9), Mat(skin, outline=0.85), skip=('down',), name=f'toes{side}')
        m.box(bone, (x0 - 0.05, 0.6, -f.leg_d / 2 + 0.6), (f.leg_w + 0.1, 0.6, f.leg_d - 0.6), sand, skip=('down',), name=f'strap{side}')


def anbu_mask(m, f, side=1, marks='#C0282C'):
    """Animal mask worn on the side of the head."""
    def paint(c, face, cube):
        c.rect(0, 0, c.w, c.h, (236, 234, 228, 255))
        c.put(1, 2, marks); c.put(2, 2, marks); c.put(c.w - 2, 2, marks); c.put(c.w - 3, 2, marks)
        c.put(1, 3, (30, 30, 30, 255)); c.put(c.w - 2, 3, (30, 30, 30, 255))
        c.vline(c.w // 2, c.h - 3, c.h - 1, marks)
    x = side * (f.hw / 2 + 0.2) - (0.5 if side < 0 else 0)
    m.box('head', (x, f.y_skull + 0.5, -2.2), (0.5, 4.5, 4.0), Fn(paint), rot=(0, 0, 8 * side), pivot=(x, f.y_skull + 3, 0), name='mask')


# ====================================================================== KAKASHI

def kakashi(costume='default'):
    anbu = costume == 'anbu'
    m = Model('kakashi' if not anbu else 'kakashi_anbu')
    f = Frame(leg_h=12.5, torso=(8.0, 11.5, 4.0), arm=(3.0, 12.0, 3.0), leg_w=3.5, head=(9.0, 7.0, 9.0), jaw=(7.4, 2.0, 7.4))
    skeleton(m, f)
    skin = Skin('#F2D6C2')
    mask_c = '#262C40'
    head(m, f, skin, jaw_skin=Mat(mask_c, outline=0, ao=False, top_light=False), ears=Skin('#E8CBB6'))

    def mask(c, expr):
        # face mask from the bridge of the nose down; the covered left eye has a vertical scar
        c.rect(0, 12, c.w, c.h - 12, mask_c)
        c.hline(0, c.w - 1, 12, mul(mask_c, 1.3))
        c.put(c.w // 2, 13, mul(mask_c, 0.8))
        sc = '#B07A6A'
        c.vline(c.w - 6, 6, 12, sc)
    faces(m, f, FaceSpec(
        eye=['.....',
             'kkkkk',
             '.dpd.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#3A3A40', iris_dark='#2A2A30', pupil='#141416', lash='#1E1E22',
        brow='#9098A4', brow_shape=(0, 0, 0, 0), brow_w=4, mouth_y=15, lip=mask_c, skin=skin.base, extra=mask, nose=False,
        mouth={e: ['.'] for e in EXPRESSIONS}))
    m.box('neck', (-f.nw / 2 - 0.1, f.y_chest - 0.5, -f.nd / 2 - 0.1), (f.nw + 0.2, f.nh + 0.6, f.nd + 0.2), Flat(mask_c), skip=('up', 'down'), name='mask_neck')
    # silver hair: tall spikes swept up and toward his left
    hair = Hair('#D3D7DD', dark='#A0A6B0', light='#F2F4F7', ring=0.4)
    wrap(m, f, hair, top=0.6, back=1.0, side=0.5, side_down=0.5, back_down=-0.5)
    spikes(m, f, hair, [(-3.2, -2.8, 2.4, 5.0, -10, -18), (-1.0, -2.6, 2.6, 6.2, -6, -24), (1.4, -2.2, 2.6, 6.4, 0, -32),
                        (3.2, -1.0, 2.2, 5.2, 6, -44), (-2.4, 0.8, 2.6, 5.0, 14, -16), (0.4, 1.2, 2.6, 5.4, 16, -26),
                        (2.6, 1.8, 2.2, 4.4, 20, -40), (-0.8, 3.4, 2.4, 3.6, 34, -14)], y=f.y_top - 1.2)
    hair_strands(m, f, hair, [(-4.8, 1.6, 3.0, 10), (-2.4, 1.8, 2.4, 0), (1.8, 1.8, 2.6, -14), (3.6, 1.4, 3.4, -20)])
    # forehead protector slanted over the left eye
    headband(m, f, cloth_c='#262C40', tilt=-11.0, y=f.y_skull + 3.6, h=2.2, plate_w=5.4)
    m.box('head', (0.4, f.y_skull + 1.4, -f.hd / 2 - 0.35), (4.4, 2.6, 0.3), Flat('#262C40'), rot=(0, 0, -11), pivot=(0, f.y_skull + 4.7, 0), name='band_eye')
    if anbu:
        _anbu(m, f, skin)
        anbu_mask(m, f, side=1)
        return m
    shinobi(m, f, under=NAVY, skin=skin.base, swirl='#B8382E')
    flak_vest(m, f, '#5A7346')
    _belt_pouches(m, f)
    kunai(m, f)
    # gloves with metal plates
    for side, bone in ((-1, 'right_arm'), (1, 'left_arm')):
        x0 = arm_x(f, side)
        m.box(bone, (x0 + 0.5, f.y_shoulder - f.ah + 0.8, -f.ad / 2 - 0.15), (f.aw - 1.0, 1.2, 0.2), Flat('#B8BEC6'), name=f'glove_plate{side}')
    return m


# ====================================================================== ITACHI

def _cloud(c, x, y):
    """Red cloud with a white outline (5x3 core)."""
    W, R = (240, 240, 240, 255), hexc('#C2202C')
    shape = ["..WWW.....",
             ".WRRRWWW..",
             "WRRRRRRRW.",
             "WRRRRRRRRW",
             ".WWRRRRWW.",
             "...WWWW..."]
    c.sprite(x, y, shape, {'W': W, 'R': R})


def itachi(costume='default'):
    anbu = costume == 'anbu'
    m = Model('itachi' if not anbu else 'itachi_anbu')
    f = Frame(leg_h=12.5, torso=(7.8, 11.5, 3.9), arm=(2.9, 12.0, 2.9), leg_w=3.4, leg_d=3.4, head=(9.0, 7.0, 9.0), jaw=(7.0, 2.2, 7.2))
    skeleton(m, f)
    skin = Skin('#F2DACB')
    head(m, f, skin, ears=Skin('#E8CDBC'))

    def troughs(c, expr):
        # the long lines under his eyes
        for x in (4, c.w - 5):
            c.vline(x, 12, 13, mul(skin.base, 0.72))
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kirph',
             '.rir.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#C81E26', iris_dark='#8A1018', red='#5A0A0E', pupil='#120808', lash='#141216',
        brow='#141218', brow_shape=(0, 0, 0, 1), brow_w=4, mouth_y=16, lip='#A87064', skin=skin.base, extra=troughs,
        mouth={'neutral': 'flat', 'smile': 'small', 'angry': 'flat', 'surprised': ['kk', 'kk'], 'hurt': 'hurt', 'blink': 'flat'}))
    hair = Hair('#17161C', dark='#0A0A0E', light='#3A3E50', ring=0.32)
    wrap(m, f, hair, top=0.7, back=1.0, side=0.6, side_down=3.0, back_down=1.0)
    # centre-parted bangs falling to the jaw on both sides
    hair_strands(m, f, hair, [(-5.0, 1.6, 7.6, 2), (-3.6, 1.4, 6.0, 4), (-2.4, 1.2, 4.0, 10), (1.2, 1.2, 4.0, -10),
                              (2.2, 1.4, 6.0, -4), (3.4, 1.6, 7.6, -2)])
    tufts(m, f, hair, [(-3.4, -3.0, -6, 10), (1.0, -3.0, -6, -10), (-1.2, 1.0, 8, 0)], h=0.9)
    # low ponytail
    m.bone('ponytail', 'head', (0, f.y_skull - 0.5, f.hd / 2 + 0.6))
    m.box('ponytail', (-0.8, f.y_skull - 1.2, f.hd / 2 + 0.3), (1.6, 1.2, 1.0), Flat('#3A3A44'), name='tie')
    m.box('ponytail', (-1.1, f.y_skull - 7.5, f.hd / 2 - 0.6), (2.2, 6.5, 1.4), hair, rot=(-28, 0, 0), pivot=(0, f.y_skull - 1, f.hd / 2 + 1), name='tail')
    if anbu:
        _anbu(m, f, skin)
        anbu_mask(m, f, side=1, marks='#C0282C')
        return m
    headband(m, f, cloth_c='#262C40', slash=True, y=f.y_skull + 4.6, h=1.6)
    # Akatsuki cloak: black with red clouds, high collar, long hem and wide sleeves
    blk = '#16151B'

    def clouds_front(c, face, cube):
        if face == 'north':
            c.vline(c.w // 2, 0, c.h - 1, mul(blk, 1.4))
            _cloud(c, 1, 6)
        elif face == 'south':
            _cloud(c, 2, 3)
            _cloud(c, c.w - 11, 12)
        elif face in ('east', 'west'):
            _cloud(c, -1, 8)
    torso(m, f, Mat(blk, outline=0.85, extra=clouds_front), inflate=0.25)
    m.box('body', (-f.tw / 2 - 0.6, f.y_chest - 1.0, -f.td / 2 - 0.6), (f.tw + 1.2, 3.4, f.td + 1.2),
          Mat(blk, outline=0.8, faces={'up': lambda c, cb: c.rect(2, 2, c.w - 4, c.h - 4, '#B8202A'), 'north': lambda c, cb: c.vline(c.w // 2, 0, c.h - 1, '#2A2A34')}),
          skip=('down',), name='high_collar')
    m.bone('coat_tail', 'body', (0, f.y_hip, 0))
    m.box('coat_tail', (-f.tw / 2 - 0.6, 3.0, -f.td / 2 - 0.6), (f.tw + 1.2, f.y_hip - 3.0 + 0.2, f.td + 1.2), Mat(blk, outline=0.85, extra=clouds_front), skip=('up',), name='cloak_hem')
    sleeve = Mat(blk, outline=0.85, extra=lambda c, face, cube: _cloud(c, 0, 4) if face in ('east', 'west') and c.w >= 8 else None)
    arms(m, f, sleeve, Skin('#EED4C4'), cuff=None)
    for side, bone in ((-1, 'right_arm'), (1, 'left_arm')):
        x0 = arm_x(f, side)
        m.box(bone, (x0 - 0.35, f.y_shoulder - f.ah + 2.0, -f.ad / 2 - 0.35), (f.aw + 0.7, 3.0, f.ad + 0.7), Mat(blk, outline=0.8), skip=('up',), name=f'sleeve_flare{side}')
        m.box(bone, (x0 + (0.5 if side < 0 else f.aw - 1.0), f.y_shoulder - f.ah + 0.3, -f.ad / 2 - 0.12), (0.5, 0.5, 0.1), Flat('#6A3A8A'), name=f'nail{side}')
    legs(m, f, cloth('#1E2030', outline=0.88), shoe=Mat('#2A2A34', outline=0.8), shoe_h=1.2)
    kunai(m, f)
    return m


def itachi_susanoo():
    """Itachi in a red Susanoo ribcage: ribs, spine, a skull-like head with horns, two arms, the mirror shield."""
    m = itachi()
    m.name = 'itachi_susanoo'
    f = Frame(leg_h=12.5, torso=(7.8, 11.5, 3.9), arm=(2.9, 12.0, 2.9), leg_w=3.4, leg_d=3.4, head=(9.0, 7.0, 9.0), jaw=(7.0, 2.2, 7.2))
    red = '#D8343C'

    def glow(c, face, cube):
        for i in range(c.w):
            for j in range(c.h):
                if (i * 5 + j * 3) % 11 == 0:
                    c.put(i, j, '#FF8A70')
    rib = Mat(red, outline=0.7, shadow=0.7, extra=glow)
    m.bone('susanoo', 'body', (0, f.y_hip + 6, 0))
    for i in range(4):
        y = f.y_hip + 1.0 + i * 3.2
        w = 18 - abs(i - 1.5) * 1.6
        for sx in (-1, 1):
            m.box('susanoo', (sx * w / 2 - (1.0 if sx > 0 else 0), y, -6.0), (1.0, 1.0, 11.0), rib, name=f'rib_side{i}{sx}')
            m.box('susanoo', (0 if sx > 0 else -w / 2, y, -6.0), (w / 2, 1.0, 1.0), rib, rot=(0, 0, 8 * sx), pivot=(0, y, -5.5), name=f'rib_front{i}{sx}')
        m.box('susanoo', (-w / 2, y, 4.0), (w, 1.0, 1.0), rib, name=f'rib_back{i}')
    m.box('susanoo', (-1.0, f.y_hip - 2, 4.2), (2.0, f.th + 10, 1.6), rib, name='spine')
    head_m = Mat(red, outline=0.7, shadow=0.7, extra=glow, faces={'north': lambda c, cb: (c.rect(4, 6, 5, 3, '#FFE0A0'), c.rect(c.w - 9, 6, 5, 3, '#FFE0A0'), c.hline(5, c.w - 6, c.h - 4, '#7A0A10'))})
    m.box('susanoo', (-6.5, f.y_top + 2.0, -6.0), (13.0, 9.0, 11.0), head_m, name='s_head')
    for sx in (-1, 1):
        m.box('susanoo', (sx * 4.5 - 0.8, f.y_top + 10.5, -3.0), (1.6, 5.0, 1.6), rib, rot=(-15, 0, -25 * sx), pivot=(sx * 4.5, f.y_top + 10.5, -2.2), name=f's_horn{sx}')
        m.box('susanoo', (sx * 12.0 - 2.0, f.y_hip + 2.0, -2.0), (4.0, 14.0, 4.0), rib, rot=(0, 0, 10 * sx), pivot=(sx * 10, f.y_hip + 16, 0), name=f's_arm{sx}')
        m.box('susanoo', (sx * 11.0 - 2.0, f.y_hip + 14.0, -2.5), (4.0, 4.0, 5.0), rib, name=f's_shoulder{sx}')
    # Yata mirror shield on the left arm
    m.box('susanoo', (13.0, f.y_hip + 2.0, -6.0), (1.2, 9.0, 9.0), Mat('#E8C040', outline=0.7, faces={'east': lambda c, cb: c.rect(3, 3, c.w - 6, c.h - 6, '#FFF0A0')}), name='mirror')
    return m


# ====================================================================== IRUKA

def iruka(costume='default'):
    m = Model('iruka')
    f = Frame(**MALE)
    skeleton(m, f)
    skin = Skin('#E8C2A4')
    head(m, f, skin, ears=Skin('#DDB596'))

    def scar(c, expr):
        for x in range(5, c.w - 5):
            c.put(x, 12, '#B07A64')
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kdpdh',
             '.iil.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#4A3428', iris_dark='#2E2018', lash='#1E1612',
        brow='#2A1A14', brow_shape=(1, 0, 0, 0), brow_w=4, mouth_y=15, lip='#A8665A', skin=skin.base, extra=scar, nose=False,
        mouth={'neutral': 'smile', 'smile': 'grin', 'angry': 'angry', 'surprised': 'open', 'hurt': 'hurt', 'blink': 'smile'}))
    hair = Hair('#3E2A1E', dark='#261810', light='#6A4A36', ring=0.32)
    wrap(m, f, hair, top=0.7, back=1.0, side=0.5, side_down=0.5, back_down=-0.5)
    hair_strands(m, f, hair, [(-4.8, 1.6, 3.4, 8), (-2.6, 1.6, 2.6, 0), (1.2, 1.6, 2.6, -4), (3.2, 1.6, 3.4, -10)])
    headband(m, f, cloth_c='#262C40', y=f.y_skull + 4.4, h=1.7)
    # high ponytail, spiky ends
    m.bone('ponytail', 'head', (0, f.y_top - 0.5, f.hd / 2 - 1.0))
    m.box('ponytail', (-1.0, f.y_top - 1.0, f.hd / 2 - 1.4), (2.0, 1.4, 1.8), Flat('#2A2A30'), name='tie')
    for i, (rx, rz, l) in enumerate(((40, 0, 4.2), (60, 20, 3.4), (60, -20, 3.4), (80, 0, 3.0))):
        m.box('ponytail', (-0.9, f.y_top - 0.5, f.hd / 2 - 0.8), (1.8, l, 1.8), hair, rot=(rx, 0, rz), pivot=(0, f.y_top - 0.3, f.hd / 2 - 0.4), name=f'tail{i}', ring=False)
    shinobi(m, f, under=NAVY, skin=skin.base, swirl='#B8382E')
    flak_vest(m, f, '#5A7346')
    _belt_pouches(m, f)
    kunai(m, f)
    return m


# ====================================================================== KONOHAMARU

def konohamaru(costume='default'):
    m = Model('konohamaru')
    f = Frame(leg_h=9.5, torso=(7.0, 8.5, 3.5), arm=(2.6, 9.0, 2.6), leg_w=3.1, leg_d=3.1, head=(9.0, 7.0, 9.0), jaw=(7.0, 2.0, 7.0), neck=(2.4, 1.0, 2.4))
    skeleton(m, f)
    skin = Skin('#F0CCB0')
    head(m, f, skin, ears=Skin('#E6BFA2'))
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kdpdh',
             '.iil.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#4A3428', iris_dark='#2E2018', lash='#1E1612',
        brow='#3A2618', brow_shape=(1, 0, 0, 1), brow_w=4, mouth_y=16, lip='#A8665A', skin=skin.base,
        mouth={'neutral': 'grin', 'smile': 'grin', 'angry': 'angry', 'surprised': 'open', 'hurt': 'hurt', 'blink': 'grin'}))
    hair = Hair('#4A3020', dark='#2E1C12', light='#7A5236', ring=0.3)
    wrap(m, f, hair, top=0.6, back=1.0, side=0.5, side_down=0.5)
    spikes(m, f, hair, [(-3.0, -1.6, 2.2, 3.4, -10, 24), (-0.6, -1.8, 2.4, 3.8, -6, 6), (1.8, -1.6, 2.2, 3.4, -8, -20),
                        (-2.0, 1.4, 2.2, 3.0, 18, 16), (1.0, 1.6, 2.2, 3.0, 18, -14)], y=f.y_top + 0.4)
    hair_strands(m, f, hair, [(-4.6, 1.8, 2.6, 6), (-1.0, 1.8, 2.0, 0), (2.6, 1.8, 2.6, -6)])
    # goggle helmet (grey band with goggles on the forehead)
    yb = f.y_skull + 4.6
    m.box('head', (-f.hw / 2 - 0.4, yb, -f.hd / 2 - 0.4), (f.hw + 0.8, 2.2, f.hd + 0.8), Mat('#7A8290', outline=0.75), skip=('down',), name='helmet')
    for sx in (-1, 1):
        m.box('head', (sx * 2.2 - 1.6, yb + 0.2, -f.hd / 2 - 0.9), (3.2, 1.8, 0.6), Mat('#4A5260', outline=0, faces={'north': lambda c, cb: c.rect(1, 1, c.w - 2, c.h - 2, '#9CC4DC')}), name=f'goggle{sx}')
    # very long blue scarf
    scarf = '#2F62B4'
    m.box('body', (-f.tw / 2 - 0.5, f.y_chest - 1.6, -f.td / 2 - 0.5), (f.tw + 1.0, 2.0, f.td + 1.0), cloth(scarf, outline=0.8), name='scarf_wrap')
    m.bone('scarf', 'body', (1.6, f.y_chest - 0.8, f.td / 2 + 0.4))
    m.box('scarf', (0.6, f.y_hip - 4.0, f.td / 2 + 0.4), (2.0, f.th + 3.2, 0.6), cloth(scarf, outline=0.8), rot=(4, 0, -4), pivot=(1.6, f.y_chest - 0.8, f.td / 2 + 0.6), name='scarf_end')
    m.box('scarf', (-2.4, f.y_hip - 2.0, f.td / 2 + 0.5), (2.0, f.th + 1.2, 0.6), cloth(scarf, outline=0.8), rot=(6, 0, 6), pivot=(-1.4, f.y_chest - 0.8, f.td / 2 + 0.6), name='scarf_end2')

    # yellowish shirt with the Sarutobi crest circle, grey shorts, sandals
    def crest(c, cube):
        cx, cy = c.w // 2, 5
        for (i, j) in ((-1, -1), (0, -1), (1, 0), (1, 1), (0, 2), (-1, 2), (-2, 1), (-2, 0)):
            c.put(cx + i, cy + j, '#B83828')
    torso(m, f, cloth('#D6C27E', outline=0.85, faces={'north': crest}))
    arms(m, f, cloth('#D6C27E', outline=0.85), Mat(skin.base, outline=0, ao=False, top_light=False), cuff=Flat('#BFAA68'))
    for side, bone in ((-1, 'right_leg'), (1, 'left_leg')):
        x0 = leg_x(f, side)
        m.box(bone, (x0 - 0.2, 4.5, -f.leg_d / 2 - 0.2), (f.leg_w + 0.4, f.leg_h - 4.5, f.leg_d + 0.4), cloth('#5E6C84', outline=0.85), skip=('up',), name=f'shorts{side}')
        m.box(bone, (x0, 0.6, -f.leg_d / 2), (f.leg_w, 3.9, f.leg_d), Mat(skin.base, outline=0, ao=False), skip=('up', 'down'), name=f'shin{side}')
        m.box(bone, (x0 - 0.1, 0, -f.leg_d / 2 - 0.6), (f.leg_w + 0.2, 0.6, f.leg_d + 0.7), Mat('#2A3148', outline=0.8), name=f'sole{side}')
        m.box(bone, (x0 - 0.05, 0.6, -f.leg_d / 2 + 0.6), (f.leg_w + 0.1, 0.6, f.leg_d - 0.6), Flat('#2A3148'), skip=('down',), name=f'strap{side}')
    kunai(m, f)
    return m


# ====================================================================== SHIKAMARU

def shikamaru(costume='default'):
    m = Model('shikamaru')
    f = Frame(**MALE)
    skeleton(m, f)
    skin = Skin('#EFCFB6')
    head(m, f, skin)
    for sx in (-1, 1):
        x = -f.hw / 2 - 0.5 if sx < 0 else f.hw / 2
        m.box('head', (x, f.y_skull + 1.0, -0.75), (0.5, 2.0, 1.5), Skin('#E4C2A8'), skip=('east',) if sx > 0 else ('west',), name=f'ear{sx}')
        m.box('head', (sx * (f.hw / 2 + 0.55) - 0.2, f.y_skull + 0.6, -0.3), (0.4, 0.5, 0.4), Flat('#C8A040'), name=f'earring{sx}')
    faces(m, f, FaceSpec(
        eye=['.....',
             'kkkkk',
             '.dpd.'],
        eye_w=5, eye_x=3, eye_y=10, iris='#3A3630', iris_dark='#24221E', lash='#16161A',
        brow='#18181C', brow_shape=(1, 0, 0, 0), brow_w=4, mouth_y=15, lip='#A86C5C', skin=skin.base,
        mouth={'neutral': 'flat', 'smile': 'smirk', 'angry': 'frown', 'surprised': ['kk', 'kk'], 'hurt': 'hurt', 'blink': 'flat'}))
    # hair pulled back tightly into a spiky high ponytail ("pineapple")
    hair = Hair('#1A1A1F', dark='#0C0C10', light='#3C4050', ring=0.35)
    wrap(m, f, hair, top=0.4, back=0.7, side=0.35, side_down=-0.5, back_down=-0.5)
    hair_strands(m, f, hair, [(-3.0, 1.6, 1.8, 6), (1.4, 1.6, 1.8, -6)])
    m.bone('ponytail', 'head', (0, f.y_top - 0.2, 1.8))
    m.box('ponytail', (-1.0, f.y_top - 0.6, 1.2), (2.0, 1.4, 2.0), Flat('#B8BCC4'), name='tie')
    for i, (rx, rz, l) in enumerate(((-30, 0, 4.4), (-20, 28, 3.6), (-20, -28, 3.6), (-50, 14, 4.0), (-50, -14, 4.0), (-8, 0, 3.6))):
        m.box('ponytail', (-0.9, f.y_top + 0.6, 1.3), (1.8, l, 1.8), hair, rot=(rx, 0, rz), pivot=(0, f.y_top + 0.6, 2.2), name=f'spike{i}', ring=False)
    shinobi(m, f, under=NAVY, skin=skin.base, swirl='#B8382E')
    flak_vest(m, f, '#5A7346')
    # forehead protector worn on the left upper arm
    arm_band(m, f, 1, '#262C40', y_off=1.5, h=1.8, plate='#A9B0B9')
    _belt_pouches(m, f)
    kunai(m, f)
    return m


# ====================================================================== ROCK LEE

def rock_lee(costume='default'):
    m = Model('rock_lee')
    f = Frame(**MALE)
    skeleton(m, f)
    skin = Skin('#F2D3BC')
    head(m, f, skin, ears=Skin('#E8C8B0'))

    def thick_brows(c, expr):
        dy = {'angry': 1, 'surprised': -1}.get(expr, 0)
        for x0, flip in ((2, False), (c.w - 8, True)):
            for i in range(6):
                lift = 0 if (expr != 'angry') else ((i if not flip else 5 - i) // 3)
                c.put(x0 + i, 6 + dy + lift, '#0A0A0E')
                c.put(x0 + i, 7 + dy + lift, '#0A0A0E')
                if 1 <= i <= 4:
                    c.put(x0 + i, 5 + dy + lift, '#0A0A0E')
    faces(m, f, FaceSpec(
        eye=['.kkk.',
             'kwpwk',
             'kwwwk',
             '.kkk.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#101012', iris_dark='#101012', pupil='#0A0A0C', lash='#0A0A0E',
        brow='#0A0A0E', brow_shape=(0, 0, 0, 0), brow_w=1, brow_y=7, mouth_y=15, lip='#A8665A', skin=skin.base, extra=thick_brows,
        mouth={'neutral': 'grin', 'smile': 'grin', 'angry': 'angry', 'surprised': 'open', 'hurt': 'hurt', 'blink': 'grin'}))
    # glossy black bowl cut
    hair = Hair('#101014', dark='#060608', light='#5A6A8A', ring=0.25, clump=6)
    m.box('head', (-f.hw / 2 - 0.6, f.y_skull + 4.6, -f.hd / 2 - 0.6), (f.hw + 1.2, f.hh - 4.6 + 1.0, f.hd + 1.2), hair, name='bowl')
    m.box('head', (-f.hw / 2 - 0.6, f.y_skull + 0.4, -1.0), (f.hw + 1.2, 4.2, f.hd / 2 + 1.6), hair, skip=('up',), name='bowl_back')
    for sx in (-1, 1):
        x = -f.hw / 2 - 0.6 if sx < 0 else f.hw / 2 + 0.1
        m.box('head', (x, f.y_skull + 1.0, -f.hd / 2 - 0.4), (0.5, 3.8, 3.6), hair, name=f'bowl_side{sx}')
    # green jumpsuit, red headband as a belt, orange leg warmers, bandaged hands
    green = '#2F8A3E'
    torso(m, f, cloth(green, folds=(0.5,), outline=0.85, faces={'north': lambda c, cb: c.vline(c.w // 2, 0, int(c.h * 0.4), mul(green, 0.75))}))
    m.box('body', (-f.tw / 2 - 0.3, f.y_hip, -f.td / 2 - 0.3), (f.tw + 0.6, 1.6, f.td + 0.6), Flat('#B8262A', outline=0.8), skip=('up', 'down'), name='red_belt')
    m.box('body', (-1.8, f.y_hip - 0.1, -f.td / 2 - 0.55), (3.6, 1.8, 0.3), Mat('#A9B0B9', outline=0, faces={'north': lambda c, cb: c.sprite(c.w // 2 - 3, 0, LEAF[1:5], {'P': '#4E555E'})}), name='belt_plate')
    m.box('body', (-f.tw / 2 + 0.3, f.y_chest - 0.6, -f.td / 2 - 0.3), (f.tw - 0.6, 1.0, f.td + 0.6), Mat(green, outline=0.8), name='collar')
    wrap_m = Mat('#ECE6D8', outline=0.85, extra=lambda c, face, cube: [c.hline(0, c.w - 1, j, '#D4CDBE') for j in range(1, c.h, 2)])
    arms(m, f, cloth(green, outline=0.85), wrap_m, cuff=None, hand_h=4.0)
    warm = Mat('#E8761E', outline=0.8, extra=lambda c, face, cube: [c.hline(0, c.w - 1, j, '#C86014') for j in range(2, c.h, 3)])
    for side, bone in ((-1, 'right_leg'), (1, 'left_leg')):
        x0 = leg_x(f, side)
        m.box(bone, (x0, 6.0, -f.leg_d / 2), (f.leg_w, f.leg_h - 6.0, f.leg_d), cloth(green, outline=0.85), skip=('up',))
        m.box(bone, (x0 - 0.35, 1.0, -f.leg_d / 2 - 0.35), (f.leg_w + 0.7, 5.6, f.leg_d + 0.7), warm, name=f'warmer{side}')
        m.box(bone, (x0, 0.4, -f.leg_d / 2), (f.leg_w, 0.8, f.leg_d), Mat('#ECE6D8', outline=0.8), skip=('up', 'down'), name=f'ankle{side}')
        m.box(bone, (x0 - 0.1, 0, -f.leg_d / 2 - 0.7), (f.leg_w + 0.2, 0.5, f.leg_d + 0.8), Mat('#3A2E22', outline=0.8), name=f'sole{side}')
        m.box(bone, (x0 + 0.1, 0.5, -f.leg_d / 2 - 0.65), (f.leg_w - 0.2, 0.7, 0.9), Mat(skin.base, outline=0.85), skip=('down',), name=f'toes{side}')
    return m


# ====================================================================== GAARA

def gaara(costume='default'):
    m = Model('gaara')
    f = Frame(leg_h=11.5, torso=(7.6, 10.5, 3.8), arm=(2.9, 11.0, 2.9), leg_w=3.4, leg_d=3.4, head=(9.0, 7.0, 9.0), jaw=(7.0, 2.0, 7.0))
    skeleton(m, f)
    skin = Skin('#F4DCCB')
    head(m, f, skin, ears=Skin('#EAD0BE'))

    def mark(c, expr):
        # dark rings around the eyes, the red kanji tattoo on the left side of the forehead
        for x0 in (2, c.w - 8):
            c.hline(x0 + 1, x0 + 4, 12, '#5A3A40')
            c.put(x0, 10, '#3A2A2E'); c.put(x0, 11, '#4A3036'); c.put(x0 + 5, 11, '#4A3036')
        x, y = c.w - 7, 2
        k = '#C0262E'
        for (i, j) in ((1, 0), (2, 0), (0, 1), (3, 1), (1, 2), (2, 2), (1, 3), (3, 3), (0, 4), (2, 4)):
            c.put(x + i, y + j, k)
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kwipk',
             '.wiw.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#5EBE9A', iris_dark='#3A9A78', pupil='#1E3A30', lash='#1E1416',
        brow=skin.base, brow_shape=(0, 0, 0, 0), brow_w=1, mouth_y=15, lip='#A86C5C', skin=skin.base, extra=mark,
        mouth={'neutral': 'flat', 'smile': 'small', 'angry': 'frown', 'surprised': ['kk', 'kk'], 'hurt': 'hurt', 'blink': 'flat'}))
    hair = Hair('#B5262C', dark='#7E161C', light='#E2585A', ring=0.32)
    wrap(m, f, hair, top=0.6, back=1.0, side=0.5, side_down=0.5)
    spikes(m, f, hair, [(-3.0, -3.0, 2.2, 2.4, -30, 28), (-0.6, -3.4, 2.2, 2.6, -34, 4), (1.8, -3.0, 2.2, 2.4, -30, -26),
                        (-2.6, 0.6, 2.2, 2.4, 22, 24), (0.4, 1.4, 2.2, 2.6, 30, -6), (2.8, 0.2, 2.0, 2.2, 16, -34)])
    hair_strands(m, f, hair, [(-4.8, 1.6, 3.6, 10), (-3.0, 1.8, 2.6, 4), (1.0, 1.8, 2.4, -4), (3.0, 1.6, 3.4, -10)])
    # long dark red coat with a tan sash; the gourd on his back
    coat = '#6A2630'
    torso(m, f, cloth(coat, folds=(0.3, 0.7), outline=0.85, faces={'north': lambda c, cb: c.vline(c.w // 2, 0, c.h - 1, mul(coat, 0.7))}), inflate=0.2)
    m.bone('coat_tail', 'body', (0, f.y_hip, 0))
    m.box('coat_tail', (-f.tw / 2 - 0.5, 3.5, -f.td / 2 - 0.5), (f.tw + 1.0, f.y_hip - 3.5 + 0.3, f.td + 1.0),
          cloth(coat, folds=(0.25, 0.5, 0.75), outline=0.85, faces={'north': lambda c, cb: c.vline(c.w // 2, 0, c.h - 1, mul(coat, 0.6))}), skip=('up',), name='coat_hem')
    arms(m, f, cloth(coat, outline=0.85), Mat(skin.base, outline=0, ao=False, top_light=False), cuff=Flat(mul(coat, 0.8)))
    sash = Mat('#D8C8A4', outline=0.8)
    m.box('body', (-f.tw / 2 - 0.5, f.y_hip + 5.0, -f.td / 2 - 0.6), (f.tw + 1.0, 1.2, f.td + 1.2), sash, rot=(0, 0, -35), pivot=(0, f.y_hip + 5.6, 0), skip=('up', 'down'), name='gourd_strap')
    m.box('body', (-f.tw / 2 - 0.4, f.y_hip - 0.2, -f.td / 2 - 0.45), (f.tw + 0.8, 1.2, f.td + 0.9), sash, skip=('up', 'down'), name='waist_sash')
    legs(m, f, cloth('#3A2A2C', outline=0.88), shoe=Mat('#2A2A34', outline=0.8), shoe_h=1.0)
    gourd = Mat('#C9A574', outline=0.72, shadow=0.7, extra=lambda c, face, cube: c.hline(0, c.w - 1, c.h // 2, '#A9855A') if face not in ('up', 'down') else None)
    m.bone('gourd', 'body', (0, f.y_hip + 4, f.td / 2 + 3))
    m.box('gourd', (-3.6, f.y_hip - 3.0, f.td / 2 + 0.4), (7.2, 8.0, 6.0), gourd, name='gourd_low')
    m.box('gourd', (-2.6, f.y_hip + 5.0, f.td / 2 + 0.9), (5.2, 6.0, 5.0), gourd, name='gourd_high')
    m.box('gourd', (-1.2, f.y_hip + 11.0, f.td / 2 + 2.3), (2.4, 1.6, 2.2), Mat('#7A5434', outline=0.75), name='gourd_cork')
    return m


NARUTO = {'kakashi': (kakashi, ['anbu']), 'itachi': (itachi, ['anbu']), 'iruka': (iruka, []), 'konohamaru': (konohamaru, []),
          'shikamaru': (shikamaru, []), 'rock_lee': (rock_lee, []), 'gaara': (gaara, [])}
NARUTO_FORMS = {'itachi_susanoo': itachi_susanoo}
