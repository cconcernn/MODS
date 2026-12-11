"""1.2.0 HD character models. Each function returns a hd.Model; see hdkit for the shared parts."""
from hd import Model, Mat, Flat, Hair, Fn, Canvas, hexc, mul, mix, hue_shift
from hdkit import (Frame, skeleton, legs, arms, torso, head, faces, FaceSpec, Skin, cloth, strip, buttons, tie,
                   leg_x, arm_x, EXPRESSIONS)


def hair_strands(m, f, mat, strands, z=None, depth=1.0, bone='head'):
    """Bangs: strands = [(x, width, length, rot_z)], hanging from the top of the forehead."""
    z0 = (f.z_face - 0.55) if z is None else z
    for i, (x, w, length, rz) in enumerate(strands):
        y = f.y_top + 0.4 - length
        m.box(bone, (x, y, z0), (w, length, depth), mat, rot=(0, 0, rz) if rz else None,
              pivot=(x + w / 2, f.y_top, z0), skip=('up',), name=f'bang{i}')


def wrap(m, f, mat, top=0.9, back=1.0, side=0.5, side_down=0.0, back_down=0.0, bone='head', front_z=None):
    """Hair 'cap': covers the top, the back and the sides of the skull (not the face)."""
    hw, hd = f.hw, f.hd
    fz = f.z_face - 0.5 if front_z is None else front_z
    # crown
    m.box(bone, (-hw / 2 - side, f.y_top - 1.5, fz), (hw + 2 * side, 1.5 + top, hd / 2 - fz + back), mat, skip=('down',), name='crown', ring=False)
    # back
    yb = f.y_skull - back_down
    m.box(bone, (-hw / 2 - side, yb, hd / 2), (hw + 2 * side, f.y_top - 1.5 - yb, back), mat, skip=('north', 'up'), name='hair_back')
    # sides (above the ears unless side_down)
    ys = f.y_skull + 3.5 - side_down
    for sx in (-1, 1):
        x = -hw / 2 - side if sx < 0 else hw / 2
        m.box(bone, (x, ys, fz + 0.5), (side, f.y_top - 1.5 - ys, hd / 2 - fz - 0.5), mat,
              skip=('up', 'down', 'west' if sx < 0 else 'east'), name=f'side{sx}')


# ====================================================================== AKI HAYAKAWA

def aki(costume='default'):
    m = Model('aki')
    f = Frame(torso=(8.0, 11.0, 4.0), arm=(3.0, 11.5, 3.0), leg_w=3.5, head=(9.0, 7.0, 9.0), jaw=(7.5, 2.0, 7.5))
    skeleton(m, f)
    skin = Skin('#F5D9C6')
    black = '#1C1D23'
    jacket_c = '#22232B'
    shirt_c = '#EEEEEA'
    tie_c = '#121317'

    # ---------------- head & face
    head(m, f, skin, ears=Skin('#EDCDB8'))
    spec = FaceSpec(
        eye=['kkkkk',
             'kdphw',
             '.iil.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#46587A', iris_dark='#28324A', pupil='#11141C', lash='#15161C',
        brow='#1C1D24', brow_shape=(1, 0, 0, 0), brow_w=4, mouth_y=15, lip='#B98A7C', skin=skin.base,
        mouth={'neutral': 'neutral', 'smile': ['m..m', '.mm.'], 'angry': 'frown', 'blink': 'neutral', 'surprised': ['.kk.', 'kMMk'], 'hurt': 'hurt'})
    faces(m, f, spec)

    # ---------------- hair: straight black hair, bangs to the brows, hair over the ears, a short topknot
    hair = Hair(black, dark='#0E0F13', light='#3A4054', ring=0.3)
    wrap(m, f, hair, top=0.8, back=1.0, side=0.6, side_down=2.0, back_down=-0.5)
    hair_strands(m, f, hair, [
        (-5.0, 1.6, 5.5, 4), (-3.6, 1.8, 5.2, 2), (-2.0, 1.8, 4.4, -2), (-0.4, 1.6, 3.6, -6),
        (1.0, 1.8, 4.2, -8), (2.6, 1.8, 5.0, -4), (3.8, 1.3, 5.6, -2)])
    # volume on top: a few tufts break the box silhouette
    for i, (x, z, rx, rz) in enumerate([(-3.8, -3.5, -12, 14), (-1.2, -4.2, -16, 4), (1.4, -3.8, -14, -10), (3.0, -2.0, -6, -18), (-3.4, 0.5, 8, 16), (1.6, 1.0, 10, -14)]):
        m.box('head', (x, f.y_top - 0.2, z), (2.4, 1.3, 2.6), hair, rot=(rx, 0, rz), pivot=(x + 1.2, f.y_top - 0.2, z + 1.3), skip=('down',), name=f'tuft{i}', ring=False)
    # side locks framing the face, covering the ears
    for sx in (-1, 1):
        x = -f.hw / 2 - 0.7 if sx < 0 else f.hw / 2 - 0.5
        m.box('head', (x, f.y_skull - 0.5, f.z_face - 0.4), (1.2, 6.2, 3.2), hair, rot=(0, 0, 4 * sx), pivot=(x + 0.6, f.y_top, f.z_face), name=f'lock{sx}')
    # nape: short, slightly tapered
    m.box('head', (-4.6, f.y_skull - 1.2, 3.6), (9.2, 3.0, 1.6), hair, skip=('up',), name='nape')
    # topknot: a small tied bundle at the top of the back of the head, pointing up and back
    m.bone('topknot', 'head', (0, f.y_top + 0.2, 2.6))
    tie_band = Flat('#2C2C34')
    m.box('topknot', (-1.0, f.y_top - 0.4, 1.8), (2.0, 1.2, 1.8), tie_band, name='knot')
    m.box('topknot', (-1.2, f.y_top + 0.5, 1.7), (2.4, 2.4, 2.0), hair, rot=(-35, 0, 0), pivot=(0, f.y_top + 0.5, 2.7), name='tail', ring=False)
    m.box('topknot', (-0.8, f.y_top + 2.4, 1.9), (1.6, 1.6, 1.4), hair, rot=(-60, 0, 14), pivot=(0, f.y_top + 2.4, 2.6), name='tail2', ring=False)
    m.box('topknot', (-0.5, f.y_top + 2.2, 2.0), (1.2, 1.4, 1.2), hair, rot=(-20, 0, -22), pivot=(0, f.y_top + 2.2, 2.6), name='tail3', ring=False)

    # ---------------- torso: white shirt, black tie, open dark suit jacket
    def shirt_front(c, cube):
        cx = c.w // 2
        tie(c, cx, 1, c.h - 6, tie_c)
        # collar points
        c.put(cx - 3, 0, mul(shirt_c, 0.85)); c.put(cx - 2, 1, mul(shirt_c, 0.85))
        c.put(cx + 2, 0, mul(shirt_c, 0.85)); c.put(cx + 1, 1, mul(shirt_c, 0.85))
        # tucked-in waist + belt
        c.hline(0, c.w - 1, c.h - 3, '#1A1A1E'); c.hline(0, c.w - 1, c.h - 2, '#1A1A1E')
        c.put(cx - 1, c.h - 3, '#9A9AA0'); c.put(cx, c.h - 3, '#9A9AA0')
    torso(m, f, Mat(shirt_c, outline=0, faces={'north': shirt_front}))

    jacket = cloth(jacket_c, outline=0.92, folds=(0.3, 0.72))
    jt = f.y_chest + 0.3
    jb = f.y_hip - 1.5
    # back + sides of the jacket
    m.box('body', (-f.tw / 2 - 0.3, jb, -f.td / 2 - 0.3), (f.tw + 0.6, jt - jb, f.td + 0.6), jacket, skip=('north', 'down'), name='jacket')

    def panel(side):
        def lapel(c, cube):
            # satin lapel: a lighter stripe along the inner edge, narrowing down to the chest
            inner = c.w - 1 if side < 0 else 0
            for y in range(0, int(c.h * 0.42)):
                width = max(1, 3 - y // 3)
                for k in range(width):
                    x = inner - k if side < 0 else inner + k
                    c.put(x, y, mul(jacket_c, 1.35))
            # button + pocket
            if side > 0:
                c.put(1, int(c.h * 0.62), '#45464E')
            c.hline(1 if side < 0 else 1, c.w - 2, int(c.h * 0.74), mul(jacket_c, 0.7))
        return cloth(jacket_c, outline=0.92, faces={'north': lapel})
    for side in (-1, 1):
        x = -f.tw / 2 - 0.3 if side < 0 else 1.1
        m.box('body', (x, jb, -f.td / 2 - 0.55), (f.tw / 2 - 0.8, jt - jb, 0.4), panel(side), skip=('south',), name=f'panel{side}')
    # collar at the back of the neck
    m.box('body', (-3.2, f.y_chest - 0.4, f.td / 2 - 1.4), (6.4, 1.6, 1.6), Mat(jacket_c, outline=0.9), skip=('down',), name='collar')

    # ---------------- arms (jacket sleeves, white cuffs) and legs (black trousers, black shoes)
    arms(m, f, cloth(jacket_c, outline=0.9), Skin('#F0D3BF'), cuff=Flat(shirt_c))
    legs(m, f, cloth(black, folds=(0.5,), outline=0.9), shoe=Mat('#121214', faces={'north': lambda c, cb: c.hline(0, c.w - 1, c.h - 1, '#3A3A40')}), shoe_h=1.5)

    # ---------------- katana: sheathed on a strap across the back, drawn in combat
    scab = Mat('#202028', outline=0.8, extra=lambda c, face, cube: [c.put(i, j, '#3A3440') for i in range(c.w) for j in range(c.h) if (i + j) % 9 == 0])
    hilt = Mat('#2A2A30', outline=0, extra=lambda c, face, cube: [c.put(i, j, '#C8C8D0') for i in range(c.w) for j in range(c.h) if (j % 3 == 1 and i % 2 == 0)])
    guard = Flat('#8A7A55')
    m.bone('weapon_stowed', 'body', (0, f.y_hip + 5, f.td / 2 + 0.8), rotation=(0, 0, -38))
    m.box('weapon_stowed', (-0.6, f.y_hip - 4.0, f.td / 2 + 0.4), (1.2, 16.0, 0.9), scab, name='scabbard')
    m.box('weapon_stowed', (-0.9, f.y_hip + 12.0, f.td / 2 + 0.2), (1.8, 0.4, 1.3), guard, name='guard')
    m.box('weapon_stowed', (-0.5, f.y_hip + 12.4, f.td / 2 + 0.45), (1.0, 4.4, 0.8), hilt, name='hilt')
    # strap across the chest (painted band on a thin box)
    m.box('body', (-f.tw / 2 - 0.35, f.y_hip + 4.5, -f.td / 2 - 0.62), (f.tw + 0.7, 0.8, 0.1), Flat('#2E2A26'), rot=(0, 0, 38), pivot=(0, f.y_hip + 5, 0), faces=['north'], name='strap')
    # drawn: blade forward from the right hand
    ax = -(f.x_arm + f.aw / 2)
    hy = f.y_shoulder - f.ah + 0.8
    m.bone('weapon_hand', 'right_arm', (ax, hy, 0))
    blade = Mat('#D8DCE4', outline=0, extra=lambda c, face, cube: c.hline(0, c.w - 1, 0, '#FFFFFF') if face in ('east', 'west') else None)
    m.box('weapon_hand', (ax - 0.4, hy - 0.5, -2.5), (0.8, 1.0, 4.4), hilt, name='h_hilt')
    m.box('weapon_hand', (ax - 0.7, hy - 0.7, -2.9), (1.4, 1.4, 0.4), guard, name='h_guard')
    m.box('weapon_hand', (ax - 0.2, hy - 0.4, -15.5), (0.4, 0.9, 12.6), blade, name='h_blade')
    return m


# ====================================================================== POWER

def power(costume='default'):
    m = Model('power' if costume == 'default' else 'power_' + costume)
    suit = costume == 'hunter_suit'
    f = Frame(torso=(7.0, 10.5, 3.5), arm=(2.75, 11.0, 2.75), leg_w=3.25, leg_d=3.25, head=(9.0, 7.0, 9.0),
              jaw=(6.5, 2.0, 7.0), neck=(2.5, 1.5, 2.5))
    skeleton(m, f)
    skin = Skin('#F8DFCF')
    shirt_c = '#F3F2EE'
    tie_c = '#17171C'
    hood_c = '#8E9099'
    suit_c = '#202128'

    head(m, f, skin)
    # ---------------- face: big round eyes, yellow iris with red cross pupils, sharp teeth
    spec = FaceSpec(
        eye=['kkkkk',
             'kdrdh',
             'wrrri',
             '.lrl.'],
        eye_w=5, eye_x=3, eye_y=9, iris='#F2B53A', iris_dark='#C77624', iris_light='#FBD77A', red='#D8262E',
        lash='#3A1E1A', brow='#C38E74', brow_shape=(1, 0, 0, 1), brow_w=4, mouth_y=15, lip='#C46F68', skin=skin.base,
        mouth={'neutral': 'smirk', 'smile': 'fang_grin', 'angry': ['ktttk', '.kkk.'], 'surprised': 'open',
               'hurt': ['k.k.k', '.k.k.'], 'blink': 'smirk'},
        eye_closed_happy=True)
    faces(m, f, spec)

    # ---------------- hair: pale pinkish blonde, very long, bangs with uneven strands
    hair = Hair('#F6D2B2', dark='#DCA487', light='#FFEBD8', ring=0.32)
    wrap(m, f, hair, top=0.8, back=1.0, side=0.6, side_down=3.0, back_down=1.5)
    for i, (x, z, rx, rz) in enumerate([(-3.6, -3.6, -10, 16), (-1.0, -4.2, -14, 2), (1.6, -3.8, -12, -12), (-3.0, 0.8, 10, 12), (1.2, 1.2, 10, -12)]):
        m.box('head', (x, f.y_top - 0.2, z), (2.4, 1.2, 2.6), hair, rot=(rx, 0, rz), pivot=(x + 1.2, f.y_top - 0.2, z + 1.3), skip=('down',), name=f'tuft{i}', ring=False)
    hair_strands(m, f, hair, [
        (-5.0, 1.5, 5.6, 6), (-3.7, 1.7, 4.2, 3), (-2.2, 1.6, 3.4, 0), (-0.8, 1.5, 4.2, -2), (0.6, 1.6, 3.2, -4),
        (2.0, 1.7, 3.9, -3), (3.5, 1.5, 5.4, -6)])
    # long side locks in front of the shoulders
    for sx in (-1, 1):
        x = -f.hw / 2 - 0.8 if sx < 0 else f.hw / 2 - 0.6
        m.box('head', (x, f.y_head - 6.5, f.z_face - 0.2), (1.4, 13.5, 2.6), hair, rot=(0, 0, 3 * sx), pivot=(x + 0.7, f.y_top, f.z_face), name=f'lock{sx}')
        m.box('head', (x + (0.9 if sx < 0 else -0.6), f.y_head - 3.0, f.z_face + 0.6), (0.7, 9.0, 1.6), hair, name=f'lock_in{sx}')
    # the long back hair hangs on its own bone so it can sway
    m.bone('hair_back', 'head', (0, f.y_skull, f.hd / 2))
    m.box('hair_back', (-5.2, f.y_hip - 1.0, f.hd / 2 - 0.6), (10.4, f.y_skull + 2 - f.y_hip + 1.0, 1.8), hair, skip=('up',), name='mane')
    for i, (x, w, l) in enumerate([(-5.0, 2.6, 2.5), (-2.4, 2.4, 3.5), (0.0, 2.4, 2.8), (2.4, 2.6, 3.8)]):
        m.box('hair_back', (x, f.y_hip - 1.0 - l, f.hd / 2 - 0.4), (w, l, 1.4), hair, skip=('up',), name=f'mane_tip{i}', ring=False)
    m.box('hair_back', (-5.6, f.y_chest - 6, f.hd / 2 - 2.6), (1.0, 8.0, 2.2), hair, name='mane_side_r')
    m.box('hair_back', (4.6, f.y_chest - 6, f.hd / 2 - 2.6), (1.0, 8.0, 2.2), hair, name='mane_side_l')

    # ---------------- horns: two red horns on top of the head, curving outwards
    horn = Mat('#D2232A', outline=0.82, shadow=0.72, extra=lambda c, face, cube: c.vline(0, 1, c.h - 1, '#EE5A5A') if face in ('north', 'west') else None)
    horn_tip = Mat('#B81C24', outline=0, extra=lambda c, face, cube: c.vline(0, 0, c.h - 1, '#E04A4A') if face == 'north' else None)
    for sx in (-1, 1):
        x = 2.1 * sx
        m.bone(f'horn{sx}', 'head', (x, f.y_top - 0.4, -2.2), rotation=(-10, 0, -16 * sx))
        m.box(f'horn{sx}', (x - 0.75, f.y_top - 0.4, -2.95), (1.5, 1.8, 1.5), horn, skip=('down',), name=f'horn_base{sx}')
        m.box(f'horn{sx}', (x - 0.5, f.y_top + 1.3, -2.7), (1.0, 1.4, 1.0), horn, rot=(0, 0, -10 * sx), pivot=(x, f.y_top + 1.3, -2.2), skip=('down',), name=f'horn_mid{sx}')
        m.box(f'horn{sx}', (x - 0.3 + 0.35 * sx, f.y_top + 2.5, -2.5), (0.6, 1.2, 0.6), horn_tip, rot=(0, 0, -22 * sx), pivot=(x + 0.35 * sx, f.y_top + 2.5, -2.2), skip=('down',), name=f'horn_tip{sx}')

    # ---------------- torso: white shirt + black tie, open grey hoodie (or black suit jacket)
    def shirt_front(c, cube):
        cx = c.w // 2
        tie(c, cx, 1, c.h - 5, tie_c)
        c.put(cx - 3, 0, mul(shirt_c, 0.82)); c.put(cx - 2, 1, mul(shirt_c, 0.82))
        c.put(cx + 2, 0, mul(shirt_c, 0.82)); c.put(cx + 1, 1, mul(shirt_c, 0.82))
        c.hline(0, c.w - 1, c.h - 2, mul(shirt_c, 0.85))
    torso(m, f, Mat(shirt_c, outline=0, faces={'north': shirt_front}))
    outer = suit_c if suit else hood_c
    jt, jb = f.y_chest + 0.3, f.y_hip - 1.0
    m.box('body', (-f.tw / 2 - 0.3, jb, -f.td / 2 - 0.3), (f.tw + 0.6, jt - jb, f.td + 0.6), cloth(outer, folds=(0.3, 0.7)), skip=('north', 'down'), name='jacket')

    def panel(side):
        def paint(c, cube):
            inner = c.w - 1 if side < 0 else 0
            if suit:
                for y in range(0, int(c.h * 0.42)):
                    for k in range(max(1, 3 - y // 3)):
                        c.put(inner - k if side < 0 else inner + k, y, mul(outer, 1.35))
            else:
                c.vline(inner, 0, c.h - 1, '#C8CAD0')              # zipper tape
                c.hline(0, c.w - 1, c.h - 2, mul(outer, 0.8))       # ribbed hem
                c.hline(0, c.w - 1, c.h - 1, mul(outer, 0.72))
                c.put(c.w // 2, int(c.h * 0.6), mul(outer, 0.7))    # pocket edge
                c.put(c.w // 2 + (1 if side > 0 else -1), int(c.h * 0.6), mul(outer, 0.7))
        return cloth(outer, faces={'north': paint})
    for side in (-1, 1):
        x = -f.tw / 2 - 0.3 if side < 0 else 0.9
        m.box('body', (x, jb, -f.td / 2 - 0.5), (f.tw / 2 - 0.6, jt - jb, 0.4), panel(side), skip=('south',), name=f'panel{side}')
    if suit:
        m.box('body', (-2.8, f.y_chest - 0.4, f.td / 2 - 1.3), (5.6, 1.5, 1.5), Mat(outer), skip=('down',), name='collar')
    else:
        # hood bunched at the back of the neck + drawstrings
        m.bone('hood', 'body', (0, f.y_chest, f.td / 2))
        m.box('hood', (-3.4, f.y_chest - 2.2, f.td / 2 - 0.2), (6.8, 3.2, 2.4), Mat(hood_c, outline=0.85, faces={'up': lambda c, cb: c.rect(1, 1, c.w - 2, c.h - 2, mul(hood_c, 0.6))}), name='hood')
        for sx in (-1, 1):
            m.box('body', (1.3 * sx - 0.15, f.y_chest - 4.5, -f.td / 2 - 0.75), (0.3, 4.0, 0.3), Flat('#F0F0F0'), name=f'string{sx}')
    arms(m, f, cloth(outer), Skin('#F2D6C4'), cuff=Flat(mul(outer, 0.8)) if not suit else Flat(shirt_c))

    # ---------------- legs: dark trousers rolled up at mid-calf, bare ankles, white/red sneakers
    pants = cloth('#25262D', folds=(0.5,))
    for side, bone in ((-1, 'right_leg'), (1, 'left_leg')):
        x0 = leg_x(f, side)
        m.box(bone, (x0, 5.0, -f.leg_d / 2), (f.leg_w, f.leg_h - 5.0, f.leg_d), pants, skip=('up',))
        m.box(bone, (x0 - 0.2, 4.2, -f.leg_d / 2 - 0.2), (f.leg_w + 0.4, 1.4, f.leg_d + 0.4), Mat('#33343C', outline=0.75), name=f'cuff{side}')
        m.box(bone, (x0 + 0.25, 2.0, -f.leg_d / 2 + 0.25), (f.leg_w - 0.5, 2.4, f.leg_d - 0.5), Skin('#F2D6C4'), skip=('up', 'down'), name=f'ankle{side}')
        def sneaker(c, cb):
            c.hline(0, c.w - 1, c.h - 1, '#C9C4C0')
            c.rect(1, 1, c.w - 2, 1, '#D8424A')
            for x in range(2, c.w - 2, 2):
                c.put(x, 0, '#BBB8B4')
        m.box(bone, (x0 - 0.15, 0, -f.leg_d / 2 - 0.8), (f.leg_w + 0.3, 2.0, f.leg_d + 0.9), Mat('#F4F1EE', outline=0.85, faces={'north': sneaker, 'east': sneaker, 'west': sneaker}), skip=('up',), name=f'shoe{side}')
    return m


# ====================================================================== LEVI ACKERMAN

WINGS = ["W.......B",
         "WW.....BB",
         ".WW...BB.",
         ".WWW.BBB.",
         "..WWBBB..",
         "...WBB...",
         "....B...."]


def wings(c, x, y, white='#F2F2F0', blue='#3D63B0'):
    c.sprite(x, y, WINGS, {'W': white, 'B': blue})


BIG_WINGS = ["W...........B",
             "WW.........BB",
             "WWW.......BBB",
             ".WWW.....BBB.",
             ".WWWW...BBBB.",
             "..WWWW.BBBB..",
             "...WWWBBBB...",
             "....WWBBB....",
             ".....WBB.....",
             "......B......"]


def levi(costume='default'):
    m = Model('levi')
    f = Frame(leg_h=11.0, leg_w=3.4, leg_d=3.4, torso=(7.6, 10.5, 3.8), arm=(2.8, 11.0, 2.8), head=(9.0, 7.0, 9.0),
              jaw=(7.2, 2.0, 7.2), neck=(2.6, 1.5, 2.6))
    skeleton(m, f)
    skin = Skin('#F4DAC9')
    head(m, f, skin, ears=Skin('#ECCFBC'))
    spec = FaceSpec(
        eye=['kkkkk',
             'wdpdk',
             '.sss.'],
        eye_w=5, eye_x=3, eye_y=10, iris='#6A7886', iris_dark='#46525E', pupil='#1A1E24', lash='#141519',
        brow='#18191E', brow_shape=(0, 0, 1, 1), brow_w=4, mouth_y=15, lip='#B68C80', skin=skin.base,
        mouth={'neutral': 'flat', 'smile': 'smirk', 'angry': 'frown', 'surprised': ['kk', 'kk'], 'hurt': 'hurt', 'blink': 'flat'})
    faces(m, f, spec)

    # ---------------- undercut: shaved sides/back, a heavy centre-parted top layer
    shaved = Mat('#3B3C44', outline=0, ao=False, top_light=False,
                 extra=lambda c, face, cube: [c.put(i, j, '#4A4B54') for i in range(c.w) for j in range(c.h) if (i * 3 + j * 5) % 7 == 0])
    m.box('head', (-f.hw / 2 - 0.08, f.y_skull + 0.6, -1.2), (f.hw + 0.16, f.hh - 1.8, f.hd / 2 + 1.2 + 0.08), shaved, skip=('north', 'up', 'down'), name='shaved')
    hair = Hair('#17181D', dark='#0B0B0E', light='#3B4152', ring=0.35)
    top_y = f.y_top - 3.2
    m.box('head', (-f.hw / 2 - 0.7, top_y, f.z_face - 0.4), (f.hw + 1.4, f.y_top + 0.9 - top_y, f.hd + 0.8), hair, skip=('north',), name='crown')
    # overhanging layer at the back
    m.box('head', (-f.hw / 2 - 0.5, top_y - 0.8, f.hd / 2 - 1.0), (f.hw + 1.0, 1.0, 1.4), hair, skip=('up',), name='back_layer')
    # bangs, parted in the middle, falling to the brows and swept to the sides
    hair_strands(m, f, hair, [
        (-5.2, 1.6, 6.2, 8), (-3.9, 1.7, 5.4, 6), (-2.5, 1.6, 4.6, 4), (-1.2, 1.3, 3.6, 2),
        (0.0, 1.3, 3.6, -2), (1.0, 1.6, 4.6, -4), (2.3, 1.7, 5.4, -6), (3.7, 1.6, 6.2, -8)])
    for i, (x, z, rx, rz) in enumerate([(-3.6, -3.0, -8, 10), (1.2, -3.0, -8, -10), (-2.2, 1.0, 8, 8), (0.2, 1.4, 8, -8)]):
        m.box('head', (x, f.y_top - 0.1, z), (2.4, 1.0, 2.4), hair, rot=(rx, 0, rz), pivot=(x + 1.2, f.y_top, z + 1.2), skip=('down',), name=f'tuft{i}', ring=False)

    # ---------------- torso: light grey shirt, white cravat, short brown Survey Corps jacket, harness
    shirt_c, jacket_c, strap_c = '#D3D5D9', '#A27A50', '#2E241E'

    def shirt_front(c, cube):
        cx = c.w // 2
        buttons(c, cx, range(4, c.h - 2, 3), '#B0B3B8')
        c.vline(cx - 1, 0, c.h - 1, mul(shirt_c, 0.92))
        # chest strap + waist belt
        c.hline(0, c.w - 1, int(c.h * 0.45), strap_c)
        c.hline(0, c.w - 1, c.h - 3, strap_c); c.hline(0, c.w - 1, c.h - 2, strap_c)
        c.rect(cx - 1, c.h - 3, 2, 2, '#A8A8A0')
    torso(m, f, Mat(shirt_c, outline=0, faces={'north': shirt_front}))
    # cravat
    crav = Mat('#F5F5F2', outline=0.85, extra=lambda c, face, cube: (c.vline(c.w // 2, 1, c.h - 1, '#D8D8D4') if face == 'north' else None))
    m.box('body', (-1.3, f.y_chest - 3.4, -f.td / 2 - 0.6), (2.6, 3.6, 0.8), crav, name='cravat')
    m.box('body', (-1.6, f.y_chest - 0.6, -f.td / 2 - 0.7), (3.2, 1.0, 1.0), crav, name='cravat_knot')
    jt, jb = f.y_chest + 0.3, f.y_hip + 4.0

    def jacket_back(c, cube):
        wings(c, c.w // 2 - 4, 3)
    jacket = cloth(jacket_c, folds=(0.35, 0.7), faces={'south': jacket_back})
    m.box('body', (-f.tw / 2 - 0.3, jb, -f.td / 2 - 0.3), (f.tw + 0.6, jt - jb, f.td + 0.6), jacket, skip=('north', 'down'), name='jacket')

    def panel(side):
        def paint(c, cube):
            inner = c.w - 1 if side < 0 else 0
            for y in range(0, int(c.h * 0.45)):
                for k in range(max(1, 3 - y // 3)):
                    c.put(inner - k if side < 0 else inner + k, y, mul(jacket_c, 1.18))
            # breast pocket with the emblem on the left side (image right), seams
            if side > 0:
                c.rect(1, int(c.h * 0.42), c.w - 2, 5, mul(jacket_c, 0.9))
                c.put(c.w // 2 - 1, int(c.h * 0.42) + 1, '#F2F2F0'); c.put(c.w // 2, int(c.h * 0.42) + 1, '#3D63B0')
                c.put(c.w // 2 - 1, int(c.h * 0.42) + 2, '#F2F2F0'); c.put(c.w // 2, int(c.h * 0.42) + 2, '#3D63B0')
            c.hline(0, c.w - 1, c.h - 1, mul(jacket_c, 0.75))
            c.hline(0, c.w - 1, int(c.h * 0.7), strap_c)
        return cloth(jacket_c, faces={'north': paint})
    for side in (-1, 1):
        x = -f.tw / 2 - 0.3 if side < 0 else 1.0
        m.box('body', (x, jb, -f.td / 2 - 0.5), (f.tw / 2 - 0.7, jt - jb, 0.4), panel(side), skip=('south',), name=f'panel{side}')
    # harness: chest band and waist belt as raised straps
    m.box('body', (-f.tw / 2 - 0.45, f.y_hip + 0.4, -f.td / 2 - 0.45), (f.tw + 0.9, 1.0, f.td + 0.9), Mat(strap_c, outline=0.8, faces={'north': lambda c, cb: c.rect(c.w // 2 - 1, 0, 3, c.h, '#B4B4AC')}), skip=('up', 'down'), name='belt')
    for sx in (-1, 1):
        m.box('body', (sx * 2.3 - 0.4, f.y_hip + 1.4, -f.td / 2 - 0.62), (0.8, f.th - 1.4, 0.2), Flat(strap_c), faces=['north'], name=f'vstrap{sx}')

    # ---------------- arms, legs, boots
    arms(m, f, cloth(jacket_c), Skin('#EED2BF'), cuff=Flat(mul(jacket_c, 0.8)))
    pants = cloth('#EBE9E3', folds=(0.5,), extra=lambda c, face, cube: (c.hline(0, c.w - 1, int(c.h * 0.25), strap_c), c.hline(0, c.w - 1, int(c.h * 0.55), strap_c)) if face != 'up' and face != 'down' else None)
    boot = Mat('#3E2B20', outline=0.8, faces={'north': lambda c, cb: (c.hline(0, c.w - 1, 0, '#5A4232'), c.hline(0, c.w - 1, c.h - 1, '#1E1410'))})
    for side, bone in ((-1, 'right_leg'), (1, 'left_leg')):
        x0 = leg_x(f, side)
        m.box(bone, (x0, 6.5, -f.leg_d / 2), (f.leg_w, f.leg_h - 6.5, f.leg_d), pants, skip=('up',))
        m.box(bone, (x0 - 0.15, 0, -f.leg_d / 2 - 0.15), (f.leg_w + 0.3, 7.0, f.leg_d + 0.3), boot, name=f'boot{side}')
        m.box(bone, (x0 - 0.1, 0, -f.leg_d / 2 - 0.9), (f.leg_w + 0.2, 1.4, 0.9), Mat('#3E2B20', outline=0.8), skip=('up', 'south'), name=f'toe{side}')

    # ---------------- ODM gear: blade boxes on the hips, gas tanks, the central unit on the lower back
    metal = Mat('#8D939B', outline=0.78, extra=lambda c, face, cube: (c.hline(1, c.w - 2, c.h // 2, '#6E747C') if face in ('east', 'west') else None))
    for sx in (-1, 1):
        x = -f.tw / 2 - 1.9 if sx < 0 else f.tw / 2 + 0.5
        m.box('body', (x, f.y_hip - 5.0, -2.8), (1.4, 4.2, 5.8), metal, name=f'bladebox{sx}')
        m.box('body', (x + 0.1, f.y_hip - 0.9, 0.6), (1.2, 1.2, 3.2), Mat('#B9BEC4', outline=0.8), name=f'tank{sx}')
        m.box('body', (x + 0.3, f.y_hip - 0.7, -1.8), (0.8, 0.8, 2.4), Flat('#5A5F66'), name=f'grip_holder{sx}')
    m.box('body', (-1.6, f.y_hip - 0.4, f.td / 2 + 0.2), (3.2, 2.6, 1.4), Mat('#9AA0A8', outline=0.75, faces={'south': lambda c, cb: c.rect(2, 2, c.w - 4, c.h - 4, '#6E747C')}), name='odm_core')

    # ---------------- green hooded cloak with the emblem
    cloak_c = '#3F5B3A'
    m.bone('cape', 'body', (0, f.y_chest, f.td / 2 + 0.6))

    def cloak_back(c, cube):
        c.sprite(c.w // 2 - 6, int(c.h * 0.22), BIG_WINGS, {'W': '#F2F2F0', 'B': '#3D63B0'})
    m.box('cape', (-f.tw / 2 - 1.0, f.y_hip - 3.5, f.td / 2 + 0.55), (f.tw + 2.0, f.th + 3.6, 0.6), cloth(cloak_c, folds=(0.25, 0.5, 0.75), faces={'south': cloak_back}), name='cloak')
    m.box('cape', (-3.6, f.y_chest - 1.6, f.td / 2 - 0.2), (7.2, 2.4, 1.9), Mat(cloak_c, outline=0.8, faces={'up': lambda c, cb: c.rect(1, 1, c.w - 2, c.h - 2, mul(cloak_c, 0.6))}), name='hood')
    for sx in (-1, 1):
        x = -f.tw / 2 - 1.0 if sx < 0 else f.tw / 2 - 1.2
        m.box('body', (x, f.y_chest - 0.6, -f.td / 2 - 0.3), (2.2, 0.8, f.td + 1.2), Mat(cloak_c, outline=0.85), name=f'mantle{sx}')

    # ---------------- blades: reverse grip in both hands when drawn
    blade = Mat('#DCE0E6', outline=0, extra=lambda c, face, cube: c.hline(0, c.w - 1, 0, '#FFFFFF') if face in ('east', 'west') else None)
    for sx, bone, arm_bone in ((-1, 'weapon_hand', 'right_arm'), (1, 'weapon_hand_l', 'left_arm')):
        ax = sx * (f.x_arm + f.aw / 2)
        hy = f.y_shoulder - f.ah + 0.9
        m.bone(bone, arm_bone, (ax, hy, 0))
        m.box(bone, (ax - 0.5, hy - 0.8, -1.4), (1.0, 1.6, 2.4), Mat('#5A5F66', outline=0.8), name=f'trigger{sx}')
        m.box(bone, (ax - 0.15, hy - 0.3, 1.0), (0.3, 1.0, 10.5), blade, name=f'blade{sx}')
    return m


HD_CHARACTERS = {
    'aki': (aki, []),
    'power': (power, ['hunter_suit']),
    'levi': (levi, []),
}
