"""1.2.0 HD models: Chainsaw Man (Denji, Denji hybrid form, Kobeni, Himeno, Kishibe)."""
from hd import Model, Mat, Flat, Hair, Fn, hexc, mul, mix
from hdkit import Frame, skeleton, head, faces, FaceSpec, Skin, cloth, tie, legs, arms, torso, leg_x, arm_x
from hd_chars import hair_strands, wrap
from hd_parts import MALE, FEMALE, tufts, spikes, locks, suit, pouch


# ====================================================================== DENJI

def _denji_hair(m, f):
    hair = Hair('#E2B94E', dark='#B38630', light='#F6DC8A', ring=0.3)
    wrap(m, f, hair, top=0.8, back=1.0, side=0.6, side_down=1.0, back_down=-0.5)
    # messy, choppy bangs that stick out in different directions
    hair_strands(m, f, hair, [(-5.0, 1.6, 4.6, 12), (-3.5, 1.8, 3.8, 4), (-1.8, 1.7, 3.2, -6), (-0.2, 1.8, 4.2, 6),
                              (1.6, 1.8, 3.4, -4), (3.2, 1.8, 4.4, -12)])
    spikes(m, f, hair, [(-3.4, -3.0, 2.0, 2.6, -30, 30), (-0.8, -3.8, 2.2, 2.8, -38, 4), (2.0, -3.0, 2.0, 2.6, -30, -28),
                        (-3.0, 0.6, 2.2, 2.6, 18, 34), (0.4, 1.4, 2.4, 2.8, 28, -6), (3.2, 0.0, 2.0, 2.4, 10, -40),
                        (-1.0, 3.2, 2.2, 2.4, 50, 12)])
    for sx in (-1, 1):
        x = -f.hw / 2 - 0.7 if sx < 0 else f.hw / 2 - 0.5
        m.box('head', (x, f.y_skull + 1.0, f.z_face - 0.3), (1.2, 4.6, 2.8), hair, rot=(0, 0, 10 * sx), pivot=(x + 0.6, f.y_top, f.z_face), name=f'lock{sx}')
    m.box('head', (-4.6, f.y_skull - 0.8, 3.6), (9.2, 2.6, 1.6), hair, skip=('up',), name='nape')


DENJI_FACE = dict(
    eye=['.kkkk',
         'kdpdh',
         '.iil.'],
    eye_w=5, eye_x=3, eye_y=9, iris='#C9853A', iris_dark='#8E5620', iris_light='#E8B060', lash='#2A1C14',
    brow='#B78A3A', brow_shape=(1, 0, 0, 0), brow_w=4, mouth_y=15, lip='#B0705A',
    mouth={'neutral': 'flat', 'smile': 'fang_grin', 'angry': ['ktttk', 'k.k.k'], 'surprised': 'open', 'hurt': 'hurt', 'blink': 'flat'})


def denji(costume='default'):
    m = Model('denji' if costume == 'default' else 'denji_' + costume)
    f = Frame(**MALE)
    skeleton(m, f)
    skin = Skin('#F2D2BC')
    head(m, f, skin, ears=Skin('#EAC7AF'))
    faces(m, f, FaceSpec(skin=skin.base, **DENJI_FACE))
    _denji_hair(m, f)
    jacket = costume == 'hunter_suit'
    # white shirt worn loose, black tie; trousers; the jacket only in the hunter suit
    suit(m, f, jacket=jacket, jacket_c='#1F2027', shirt_c='#F1F0EC', tie_c='#18181C', pants_c='#1C1C24', belt=True)
    if not jacket:
        # rolled sleeves: forearms are bare
        for side, bone in ((-1, 'right_arm'), (1, 'left_arm')):
            x0 = arm_x(f, side)
            y = f.y_shoulder - f.ah + 2.0
            m.box(bone, (x0 - 0.06, y, -f.ad / 2 - 0.06), (f.aw + 0.12, 3.0, f.ad + 0.12), Skin('#F0CFB8'), skip=('up', 'down'), name=f'forearm{side}')
            m.box(bone, (x0 - 0.15, y + 3.0, -f.ad / 2 - 0.15), (f.aw + 0.3, 1.2, f.ad + 0.3), Mat('#E6E4DE', outline=0.82), name=f'roll{side}')
    # the starter cord sticking out of his chest
    m.box('body', (-0.25, f.y_hip + 6.0, -f.td / 2 - 1.6), (0.5, 0.5, 1.6), Flat('#C8C8C8'), name='cord')
    m.box('body', (-1.4, f.y_hip + 5.7, -f.td / 2 - 2.0), (2.8, 1.1, 0.7), Mat('#2A2A2E', outline=0.8), name='cord_handle')
    return m


def denji_hybrid():
    """Chainsaw form: the head becomes a chainsaw head with a long blade out of the forehead, blades from both forearms."""
    m = Model('denji_hybrid')
    f = Frame(**MALE)
    skeleton(m, f)
    orange = '#E07A2A'
    metal = Mat('#B7BCC4', outline=0.75, extra=lambda c, face, cube: [c.put(i, 0, '#E8ECF0') for i in range(0, c.w, 2)] if face in ('east', 'west', 'north') else None)

    def teeth_row(c, face, cube):
        # chain teeth along the top and bottom edges
        if face in ('east', 'west', 'up', 'down'):
            for i in range(0, c.w, 2):
                c.put(i, 0, '#5A5E66')
                c.put(i, c.h - 1, '#5A5E66')
    chain = Mat('#9EA4AC', outline=0.7, extra=teeth_row)
    head_m = Mat(orange, outline=0.82, shadow=0.75)
    m.box('neck', (-f.nw / 2, f.y_chest - 0.5, -f.nd / 2), (f.nw, f.nh + 0.5, f.nd), Mat('#C46A2A', outline=0), skip=('up', 'down'))
    m.box('head', (-f.hw / 2, f.y_skull, -f.hd / 2), (f.hw, f.hh, f.hd), head_m, name='skull')
    m.box('head', (-f.jw / 2, f.y_head, -f.hd / 2), (f.jw, f.jh, f.jd), head_m, skip=('up',), name='jaw')
    # engine housing on the sides and the starter on the back of the head
    for sx in (-1, 1):
        m.box('head', (sx * (f.hw / 2 + 0.25) - 0.5, f.y_skull + 1.0, -2.0), (1.0, 3.0, 4.0), Mat('#3A3A40', outline=0.7), name=f'housing{sx}')
    m.box('head', (-1.0, f.y_skull + 2.0, f.hd / 2), (2.0, 2.0, 1.0), Mat('#2A2A2E', outline=0.7), name='starter')
    # the blade out of the forehead, pointing forward
    m.box('head', (-0.7, f.y_skull + 3.0, -f.hd / 2 - 10.0), (1.4, 2.6, 10.0), chain, name='head_blade')
    m.box('head', (-1.3, f.y_skull + 2.6, -f.hd / 2 - 1.4), (2.6, 3.4, 1.6), Mat('#3A3A40', outline=0.7), name='blade_mount')
    # face: small glowing eyes and a wide mouth full of teeth
    def face_paint(expr):
        def p(c, face, cube):
            W = c.w
            ey = 7 if expr != 'surprised' else 6
            for x in (4, 5, W - 6, W - 5):
                c.put(x, ey, '#FFE36A')
                c.put(x, ey + 1, '#FFF4B0' if expr != 'angry' else '#FFB040')
            if expr in ('blink', 'hurt'):
                for x in (4, 5, W - 6, W - 5):
                    c.put(x, ey, '#3A1A0A'); c.put(x, ey + 1, (0, 0, 0, 0))
            top = 11
            open_h = {'neutral': 3, 'smile': 4, 'angry': 5, 'surprised': 5, 'hurt': 3, 'blink': 3}[expr]
            c.rect(3, top, W - 6, open_h, '#5A1208')
            for x in range(3, W - 3):
                if x % 2 == 1:
                    c.put(x, top, '#F2F2EE')
                    c.put(x, top + open_h - 1, '#F2F2EE')
        return Fn(p)
    from hdkit import EXPRESSIONS
    for e in EXPRESSIONS:
        m.plane('face_' + e, (-f.hw / 2, f.y_head, f.z_face - 0.03), f.hw, f.face_h, face_paint(e), name='face_' + e)
    # body: shirt and tie (same clothes as Denji), torn sleeves
    suit(m, f, jacket=False, shirt_c='#EEEDE8', tie_c='#18181C', pants_c='#1C1C24')
    # forearm chainsaws: blades out of the wrists, along the arm, past the hand
    for side, bone in ((-1, 'right_arm'), (1, 'left_arm')):
        x0 = arm_x(f, side)
        cx = x0 + f.aw / 2
        m.box(bone, (cx - 1.2, f.y_shoulder - f.ah + 2.0, -1.2), (2.4, 4.0, 2.4), Mat('#3A3A40', outline=0.7), name=f'arm_mount{side}')
        m.box(bone, (cx - 0.6, f.y_shoulder - f.ah - 8.0, -1.2), (1.2, 10.0, 2.4), chain, name=f'arm_blade{side}')
    m.box('body', (-0.25, f.y_hip + 6.0, -f.td / 2 - 1.6), (0.5, 0.5, 1.6), Flat('#C8C8C8'), name='cord')
    m.box('body', (-1.4, f.y_hip + 5.7, -f.td / 2 - 2.0), (2.8, 1.1, 0.7), Mat('#2A2A2E', outline=0.8), name='cord_handle')
    return m


# ====================================================================== KOBENI

def kobeni(costume='default'):
    m = Model('kobeni')
    f = Frame(**FEMALE)
    skeleton(m, f)
    skin = Skin('#F6DCCB')
    head(m, f, skin)

    def moles(c, expr):
        # four small moles: two under each eye
        for x, y in ((5, 13), (7, 14), (c.w - 6, 13), (c.w - 8, 14)):
            c.put(x, y, '#4A3028')
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kwpwk',
             '.sss.'],
        eye_w=5, eye_x=3, eye_y=10, iris='#4A3424', iris_dark='#2E2018', pupil='#140C0A', lash='#2A1C16',
        brow='#4A3020', brow_shape=(0, 0, -1, -1), brow_w=4, mouth_y=16, lip='#B66A60', skin=skin.base, extra=moles,
        mouth={'neutral': ['m..m', '.mm.'][::-1], 'smile': 'small', 'angry': 'frown', 'surprised': ['.kk.', 'kMMk', '.kk.'], 'hurt': ['kkkk', 'k..k'], 'blink': 'frown'}))
    hair = Hair('#4A2E22', dark='#2E1C16', light='#74503E', ring=0.32)
    wrap(m, f, hair, top=0.7, back=1.0, side=0.6, side_down=2.5, back_down=0.5)
    hair_strands(m, f, hair, [(-5.0, 1.6, 6.0, 4), (-3.6, 1.6, 4.4, 2), (-2.1, 1.6, 3.8, 0), (-0.6, 1.6, 4.2, -2),
                              (0.9, 1.6, 3.6, -2), (2.3, 1.6, 4.0, -4), (3.6, 1.4, 5.6, -6)])
    tufts(m, f, hair, [(-3.0, -3.4, -8, 10), (0.6, -3.4, -8, -10), (-1.2, 1.0, 8, 0)], h=1.0)
    locks(m, f, hair, 7.0, width=1.3, depth=2.4)
    # a small, low ponytail
    m.bone('ponytail', 'head', (0, f.y_skull + 1.0, f.hd / 2 + 0.6))
    m.box('ponytail', (-0.9, f.y_skull + 0.4, f.hd / 2 + 0.4), (1.8, 1.4, 1.0), Flat('#2A2A30'), name='tie')
    m.box('ponytail', (-1.2, f.y_skull - 3.2, f.hd / 2 + 0.6), (2.4, 3.8, 1.6), hair, rot=(14, 0, 0), pivot=(0, f.y_skull + 0.6, f.hd / 2 + 1.0), name='tail')
    suit(m, f, jacket_c='#1E1F26', shirt_c='#F1F0EC', tie_c='#17171B', pants_c='#1C1C22', skin_hand='#F2D6C6')
    # a knife: drawn in the right hand
    ax, hy = -(f.x_arm + f.aw / 2), f.y_shoulder - f.ah + 0.8
    m.bone('weapon_hand', 'right_arm', (ax, hy, 0))
    m.box('weapon_hand', (ax - 0.35, hy - 0.45, -2.0), (0.7, 0.9, 3.0), Mat('#2A1E18', outline=0), name='k_grip')
    m.box('weapon_hand', (ax - 0.15, hy - 0.4, -6.2), (0.3, 1.1, 4.2), Mat('#C8CDD4', outline=0.8), name='k_blade')
    return m


# ====================================================================== HIMENO

def himeno(costume='default'):
    m = Model('himeno')
    f = Frame(**FEMALE)
    skeleton(m, f)
    skin = Skin('#F6DDCC')
    head(m, f, skin)

    def patch(c, expr):
        # black eyepatch over her right eye (left on the image)
        c.rect(2, 8, 7, 5, '#141416')
        c.rect(3, 9, 5, 3, '#1E1E22')
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kdpdh',
             '.iil.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#4A5A7A', iris_dark='#2C3650', lash='#16161C',
        brow='#1E2030', brow_shape=(1, 0, 0, 1), brow_w=4, mouth_y=15, lip='#C25C5C', skin=skin.base, extra=patch,
        mouth={'neutral': 'smirk', 'smile': 'smile', 'angry': 'frown', 'surprised': 'open', 'hurt': 'hurt', 'blink': 'smirk'}))
    # strap of the eyepatch around the head
    m.box('head', (-f.hw / 2 - 0.08, f.y_skull + 3.4, -f.hd / 2 - 0.08), (f.hw + 0.16, 0.6, f.hd + 0.16), Flat('#141416'), rot=(0, 0, -8), pivot=(0, f.y_skull + 3.7, 0), skip=('up', 'down', 'north'), name='patch_strap')
    hair = Hair('#1C2030', dark='#0E1018', light='#3E4A66', ring=0.3)
    wrap(m, f, hair, top=0.8, back=1.0, side=0.6, side_down=3.0, back_down=1.5)
    # short bob with bangs swept toward her right side
    hair_strands(m, f, hair, [(-5.0, 1.8, 6.2, 10), (-3.4, 1.8, 5.4, 8), (-1.8, 1.8, 4.6, 6), (-0.2, 1.6, 4.0, 4),
                              (1.3, 1.6, 3.4, 2), (2.8, 1.5, 3.0, 0)])
    tufts(m, f, hair, [(-3.4, -3.4, -10, 14), (0.4, -3.6, -10, -6), (-1.6, 1.0, 8, 6)], h=1.0)
    locks(m, f, hair, 8.0, width=1.5, depth=3.0)
    m.box('head', (-5.0, f.y_skull - 1.6, 2.4), (10.0, 3.4, 2.4), hair, skip=('up',), name='bob_back')
    suit(m, f, jacket_c='#1E1F26', shirt_c='#F1F0EC', tie_c='#17171B', pants_c='#1C1C22', skin_hand='#F2D8C8')
    return m


# ====================================================================== KISHIBE

def kishibe(costume='default'):
    m = Model('kishibe')
    f = Frame(leg_h=12.5, torso=(8.4, 11.5, 4.2), arm=(3.1, 12.0, 3.1), leg_w=3.6, leg_d=3.6, head=(9.0, 7.0, 9.0), jaw=(7.8, 2.2, 7.8))
    skeleton(m, f)
    skin = Skin('#EDCDB6')
    head(m, f, skin, ears=Skin('#E2C0A8'))

    def scars(c, expr):
        sc = '#B07A68'
        # long scar across the right side of the face, a cut over the left brow, stubble on the chin
        for i in range(5):
            c.put(2 + i, 12 + i // 2, sc)
        for i in range(3):
            c.put(c.w - 5 + i, 6 + i, sc)
        c.put(c.w // 2 + 2, 4, sc); c.put(c.w // 2 + 3, 5, sc)
        for x in range(5, c.w - 5):
            if x % 2 == 0:
                c.put(x, 17, '#A89890')
        # wrinkles under the eyes (older face)
        c.put(4, 12, mul(skin.base, 0.85)); c.put(c.w - 5, 12, mul(skin.base, 0.85))
    faces(m, f, FaceSpec(
        eye=['.kkkk',
             'kwpdk',
             '.sss.'],
        eye_w=5, eye_x=3, eye_y=10, iris='#4A4A4E', iris_dark='#2E2E32', pupil='#141416', lash='#2A2420',
        brow='#9A9A9E', brow_shape=(0, 0, 0, 1, 1), brow_w=5, mouth_y=15, lip='#9A6A5C', skin=skin.base, extra=scars,
        mouth={'neutral': 'flat', 'smile': 'smirk', 'angry': 'frown', 'surprised': ['kk', 'kk'], 'hurt': 'hurt', 'blink': 'flat'}))
    # ear piercings
    for sx in (-1, 1):
        for k in range(3):
            m.box('head', (sx * (f.hw / 2 + 0.55) - 0.15, f.y_skull + 1.2 + k * 0.6, -0.2 + k * 0.25), (0.3, 0.3, 0.3), Flat('#D8D8DC'), name=f'pierce{sx}{k}')
    # light grey short hair, combed back, with a few loose strands
    hair = Hair('#B9BBBE', dark='#8A8C90', light='#E2E3E6', ring=0.35)
    wrap(m, f, hair, top=0.9, back=0.8, side=0.5, side_down=-0.5, back_down=-1.0)
    for i, (x, z, rx) in enumerate([(-3.8, -4.4, -24), (-1.4, -4.6, -28), (1.0, -4.6, -26), (3.0, -4.4, -22)]):
        m.box('head', (x - 1.2, f.y_top - 1.0, z), (2.4, 1.6, 4.0), hair, rot=(rx, 0, 0), pivot=(x, f.y_top - 1.0, z + 2.0), skip=('down',), name=f'swept{i}', ring=False)
    hair_strands(m, f, hair, [(-1.4, 1.0, 3.2, 8), (0.8, 0.9, 2.6, -10)])
    suit(m, f, jacket_c='#18191E', shirt_c='#E9E8E4', tie_c='#101014', pants_c='#16161B', skin_hand='#E8C8B0')
    # knives: two sheathed at the back of the belt, one drawn in the right hand
    for i, x in enumerate((-2.2, 1.0)):
        m.box('body', (x, f.y_hip - 1.0, f.td / 2 + 0.3), (1.2, 4.0, 0.8), Mat('#2A2420', outline=0.75), rot=(0, 0, 25 if i else -25), pivot=(x + 0.6, f.y_hip + 1, 0), name=f'sheath{i}')
    ax, hy = -(f.x_arm + f.aw / 2), f.y_shoulder - f.ah + 0.8
    m.bone('weapon_hand', 'right_arm', (ax, hy, 0))
    m.box('weapon_hand', (ax - 0.35, hy - 0.5, -2.2), (0.7, 1.0, 3.2), Mat('#1E1A16', outline=0), name='k_grip')
    m.box('weapon_hand', (ax - 0.6, hy - 0.6, -2.5), (1.2, 1.2, 0.3), Flat('#6A6A70'), name='k_guard')
    m.box('weapon_hand', (ax - 0.15, hy - 0.4, -7.4), (0.3, 1.2, 4.9), Mat('#C8CDD4', outline=0.8), name='k_blade')
    m.bone('weapon_stowed', 'body', (0, f.y_hip, f.td / 2))
    m.box('weapon_stowed', (-0.6, f.y_hip - 0.5, f.td / 2 + 0.3), (1.2, 1.2, 0.8), Flat('#1E1A16'), name='k_stowed')
    return m


CSM = {'denji': (denji, ['hunter_suit']), 'kobeni': (kobeni, []), 'himeno': (himeno, []), 'kishibe': (kishibe, [])}
CSM_FORMS = {'denji_hybrid': denji_hybrid}
