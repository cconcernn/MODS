"""Per-character model definitions (original low-poly designs in a chibi-free humanoid style)."""
from geo import Model, Mat, hexc, shade

SKIN = '#F1CBAE'


# ------------------------------------------------------------------ face / pattern painters

def face_painter(eye, brow='#2A2020', mouth='#B0705A', mask=None, scar=False, closed_right=False, tear_lines=False, cross=False, glow=False):
    def paint(img, x, y, w, h, mat):
        px = img.load()
        e = hexc(eye)
        dark = hexc('#1A1418')
        white = (250, 248, 245, 255)
        br = hexc(brow)
        # brows
        for i in (1, 2, 5, 6):
            px[x + i, y + 2] = br
        # eyes: lash row + iris row
        for i in (1, 2, 5, 6):
            px[x + i, y + 3] = dark
        px[x + 1, y + 4] = white
        px[x + 2, y + 4] = e
        px[x + 5, y + 4] = e
        px[x + 6, y + 4] = white
        if cross:  # fiend cross pupils hint
            px[x + 2, y + 3] = e
            px[x + 5, y + 3] = e
        if glow:
            for i in (1, 2, 5, 6):
                px[x + i, y + 3] = e
                px[x + i, y + 4] = shade(e, 1.2)
        if closed_right:
            px[x + 1, y + 4] = shade(mat.color, 0.8)
            px[x + 2, y + 4] = shade(mat.color, 0.8)
        if tear_lines:
            px[x + 1, y + 5] = shade(mat.color, 0.75)
            px[x + 6, y + 5] = shade(mat.color, 0.75)
        if scar:
            for i in range(2, 6):
                px[x + i, y + 5] = shade(mat.color, 0.62)
        px[x + 3, y + 6] = hexc(mouth)
        px[x + 4, y + 6] = hexc(mouth)
        if mask:
            m = hexc(mask)
            for i in range(w):
                for j in range(5, h):
                    px[x + i, y + j] = shade(m, 0.85 if j == 5 else 1.0)
    return paint


def stripe_v(color, x0, x1, y0=0, y1=None):
    def paint(img, x, y, w, h, mat):
        px = img.load()
        c = hexc(color)
        for i in range(x0, min(x1, w)):
            for j in range(y0, h if y1 is None else min(y1, h)):
                px[x + i, y + j] = c
    return paint


def stripe_h(color, y0, y1):
    def paint(img, x, y, w, h, mat):
        px = img.load()
        c = hexc(color)
        for i in range(w):
            for j in range(y0, min(y1, h)):
                px[x + i, y + j] = c
    return paint


def combo(*ps):
    def paint(img, x, y, w, h, mat):
        for p in ps:
            p(img, x, y, w, h, mat)
    return paint


def dots(color, pts):
    def paint(img, x, y, w, h, mat):
        px = img.load()
        c = hexc(color)
        for (i, j) in pts:
            if 0 <= i < w and 0 <= j < h:
                px[x + i, y + j] = c
    return paint


def clouds(img, x, y, w, h, mat):
    """Red clouds with white outlines (cloak pattern)."""
    px = img.load()
    red, white = hexc('#C0202A'), hexc('#F0F0F0')
    spots = [(1, 2), (5, 6), (2, 9)] if w >= 6 else [(1, 3), (1, 8)]
    for (cx, cy) in spots:
        for i in range(3):
            for j in range(2):
                if cx + i < w and cy + j < h:
                    px[x + cx + i, y + cy + j] = red
        for (i, j) in ((-1, 0), (-1, 1), (3, 0), (3, 1), (0, -1), (1, -1), (2, -1), (0, 2), (1, 2), (2, 2)):
            if 0 <= cx + i < w and 0 <= cy + j < h:
                px[x + cx + i, y + cy + j] = white


def teeth(img, x, y, w, h, mat):
    px = img.load()
    c = hexc('#E8E8E8')
    for i in range(0, w, 2):
        for j in range(h):
            if (i + j) % 3 == 0:
                px[x + i, y + j] = c


# ------------------------------------------------------------------ skeleton

def skeleton(m, P, arm_w=4, slim=False):
    """Standard bones. P: dict of Mats: skin, head, body, arm_r, arm_l, leg, shoe, hand."""
    m.bone('root')
    m.bone('right_leg', 'root', (-1.9, 12, 0))
    m.bone('left_leg', 'root', (1.9, 12, 0))
    m.bone('body', 'root', (0, 12, 0))
    m.bone('neck', 'body', (0, 24, 0))  # look-at rotation is applied here (code), never by animations
    m.bone('head', 'neck', (0, 24, 0))
    m.bone('right_arm', 'body', (-5, 22, 0))
    m.bone('left_arm', 'body', (5, 22, 0))
    m.bone('item_right', 'right_arm', (-6, 13, -1), rotation=(-90, 0, 0))
    m.bone('item_left', 'left_arm', (6, 13, -1), rotation=(-90, 0, 0))
    aw = 3 if slim else arm_w
    m.cube('right_leg', (-3.9, 3, -2), (4, 9, 4), P['leg'])
    m.cube('right_leg', (-3.9, 0, -2), (4, 3, 4), P['shoe'])
    m.cube('left_leg', (-0.1, 3, -2), (4, 9, 4), P['leg'], mirror=True)
    m.cube('left_leg', (-0.1, 0, -2), (4, 3, 4), P['shoe'], mirror=True)
    m.cube('body', (-4, 12, -2), (8, 12, 4), P['body'])
    m.cube('head', (-4, 24, -4), (8, 8, 8), P['head'])
    m.cube('right_arm', (-4 - aw, 15, -2), (aw, 9, 4), P['arm_r'])
    m.cube('right_arm', (-4 - aw, 12, -2), (aw, 3, 4), P['hand'])
    m.cube('left_arm', (4, 15, -2), (aw, 9, 4), P['arm_l'], mirror=True)
    m.cube('left_arm', (4, 12, -2), (aw, 3, 4), P['hand'], mirror=True)


def base_palette(skin=SKIN, face=None, body='#FFFFFF', arm=None, leg='#202028', shoe='#151515', body_faces=None, arm_faces=None):
    sk = Mat(skin, outline=0.85, noise=2, faces={'front': face} if face else None)
    return dict(
        head=sk, hand=Mat(skin, outline=0.85, noise=2),
        body=Mat(body, faces=body_faces),
        arm_r=Mat(arm or body, faces=arm_faces), arm_l=Mat(arm or body, faces=arm_faces),
        leg=Mat(leg), shoe=Mat(shoe, noise=2))


def hair_block(m, mat, top=2, back=6, sides=4, fringe=2, inflate=0.3):
    """Generic hair volume around the head bone."""
    m.cube('head', (-4, 32, -4), (8, top, 8), mat, inflate=inflate)
    m.cube('head', (-4, 32 - back, 4), (8, back, 1), mat, inflate=inflate)
    if sides:
        m.cube('head', (-4.6, 32 - sides, -4), (1, sides, 8), mat, inflate=0.15)
        m.cube('head', (3.6, 32 - sides, -4), (1, sides, 8), mat, inflate=0.15)
    if fringe:
        m.cube('head', (-4, 32 - fringe, -4.6), (8, fringe, 1), mat, inflate=0.15)


def spike(m, mat, x, y, z, size, rot):
    m.cube('head', (x, y, z), size, mat, rotation=rot, pivot=(x + size[0] / 2, y, z + size[2] / 2))


# ------------------------------------------------------------------ characters

def denji(costume='default'):
    m = Model('denji')
    jacket = costume == 'hunter_suit'
    tie = stripe_v('#151518', 3, 5, 0, 9)
    P = base_palette(face=face_painter('#D8A040', brow='#B08020', mouth='#A85A48'),
                     body='#F4F4F0', arm='#1C1C22' if jacket else '#F4F4F0',
                     body_faces={'front': combo(stripe_v('#1C1C22', 0, 2), stripe_v('#1C1C22', 6, 8), tie) if jacket else tie},
                     leg='#1C1C24')
    skeleton(m, P)
    hair = Mat('#E8C84A', noise=8)
    hair_block(m, hair, top=2, back=5, sides=3, fringe=2)
    for i, (x, z, rx, rz) in enumerate([(-3.5, -3, -20, 15), (-0.5, -3.5, -25, -5), (2, -3, -20, -20), (-2, 1, 15, 10), (1.5, 1, 15, -15)]):
        spike(m, hair, x, 33, z, (2, 2.5, 2), (rx, 0, rz))
    # starter cord on chest
    m.cube('body', (-0.5, 19, -2.6), (1, 2, 1), Mat('#D0D0D0', noise=1))
    m.cube('body', (-1.5, 21, -2.8), (3, 1, 1), Mat('#2A2A2A', noise=1))
    return m


def denji_hybrid():
    m = Model('denji_hybrid')
    orange = Mat('#E8862E', noise=6)
    P = base_palette(body='#F0F0EC', arm='#F0F0EC', body_faces={'front': stripe_v('#151518', 3, 5, 0, 9)}, leg='#1C1C24')
    P['head'] = Mat('#E8862E', noise=6, faces={'front': combo(dots('#FFE080', [(1, 3), (2, 3), (5, 3), (6, 3)]), stripe_h('#702010', 6, 8), teeth)})
    skeleton(m, P)
    blade = Mat('#B8BCC4', noise=4, faces={'front': teeth, 'side1': teeth, 'side2': teeth})
    # head blade
    m.cube('head', (-1, 28, -14), (2, 3, 10), blade)
    m.cube('head', (-1.5, 27.5, -5), (3, 4, 2), orange)
    # arm blades
    m.cube('right_arm', (-7, 10, -1), (2, 10, 2), blade, rotation=(0, 0, 0))
    m.cube('right_arm', (-7.5, 2, -0.5), (1, 9, 1), blade)
    m.cube('left_arm', (5, 10, -1), (2, 10, 2), blade)
    m.cube('left_arm', (6.5, 2, -0.5), (1, 9, 1), blade)
    return m


def power(costume='default'):
    m = Model('power')
    jacket = costume == 'hunter_suit'
    tie = stripe_v('#151518', 3, 5, 0, 9)
    P = base_palette(face=face_painter('#F0B020', brow='#E0A0A0', mouth='#C05050', cross=True),
                     body='#F6F4F0', arm='#1C1C22' if jacket else '#F6F4F0',
                     body_faces={'front': combo(stripe_v('#1C1C22', 0, 2), stripe_v('#1C1C22', 6, 8), tie) if jacket else tie},
                     leg='#202030')
    skeleton(m, P, slim=True)
    hair = Mat('#F2C6A8', noise=6)
    hair_block(m, hair, top=2, back=12, sides=8, fringe=2)
    m.cube('head', (-4, 18, 4), (8, 6, 1), hair, inflate=0.3)  # long hair down the back
    horn = Mat('#C81E28', noise=4)
    m.cube('head', (-3.5, 33, -2), (1.5, 3, 1.5), horn, rotation=(0, 0, 20), pivot=(-3, 33, -1))
    m.cube('head', (2, 33, -2), (1.5, 3, 1.5), horn, rotation=(0, 0, -20), pivot=(3, 33, -1))
    return m


def kakashi(costume='default'):
    m = Model('kakashi')
    anbu = costume == 'anbu'
    face = face_painter('#2A2A30', brow='#9098A0', mask='#2A3048')
    P = base_palette(face=face,
                     body='#C8C8CC' if anbu else '#3A5A3A', arm='#202430' if anbu else '#283048',
                     body_faces={'front': (stripe_h('#A0A0A8', 0, 6) if anbu else combo(stripe_h('#4A6A48', 2, 4), stripe_h('#4A6A48', 6, 8), stripe_v('#2A4028', 3, 5)))},
                     leg='#283048', shoe='#1A1E28')
    skeleton(m, P)
    # sharingan eye (one red eye) drawn on the head face via extra tiny plate
    m.cube('head', (-3.2, 27.9, -4.05), (2, 1, 0), Mat('#C01818', outline=0, noise=0))
    # headband slanted over the eye
    band = Mat('#202840', noise=3)
    m.cube('head', (-4, 29, -4), (8, 2, 8), band, inflate=0.35)
    m.cube('head', (-3, 29, -4.5), (5, 2, 1), Mat('#A8B0B8', noise=2, faces={'front': stripe_h('#606870', 1, 2)}), inflate=0.1)
    hair = Mat('#D0D4D8', noise=8)
    m.cube('head', (-4, 31, -4), (8, 2, 8), hair, inflate=0.4)
    m.cube('head', (-4, 26, 4), (8, 6, 1), hair, inflate=0.3)
    # tall spikes swept to one side
    for (x, z, rz, rx, hgt) in [(-3, -2, 25, -10, 5), (-1, -1, 15, 0, 6), (1, -1, 5, 5, 6), (2.5, 1, -5, 10, 5), (-2, 1.5, 20, 15, 5), (0.5, 2, 10, 20, 4)]:
        spike(m, hair, x, 33, z, (2.2, hgt, 2.2), (rx, 0, rz))
    if not anbu:
        # flak vest collar
        m.cube('body', (-4, 22, -2), (8, 2, 4), Mat('#3A5A3A'), inflate=0.4)
    return m


def itachi(costume='default'):
    m = Model('itachi')
    anbu = costume == 'anbu'
    cloak_faces = {'front': clouds, 'back': clouds, 'side1': clouds, 'side2': clouds}
    P = base_palette(face=face_painter('#C81818', brow='#1A1418', mouth='#A06050', tear_lines=True),
                     body='#C8C8CC' if anbu else '#16141A', arm='#202430' if anbu else '#16141A',
                     body_faces=None if anbu else cloak_faces, arm_faces=None if anbu else {'front': clouds},
                     leg='#16141A' if not anbu else '#283048', shoe='#202020')
    skeleton(m, P)
    hair = Mat('#141218', noise=4)
    hair_block(m, hair, top=2, back=7, sides=6, fringe=1)
    m.cube('head', (-4.7, 23, -4.2), (1, 7, 1), hair)  # side bangs
    m.cube('head', (3.7, 23, -4.2), (1, 7, 1), hair)
    m.cube('head', (-1, 19, 4.3), (2, 6, 1), hair)  # low ponytail
    band = Mat('#202840', noise=3)
    m.cube('head', (-4, 29, -4), (8, 1.5, 8), band, inflate=0.35)
    m.cube('head', (-2.5, 29, -4.5), (5, 1.5, 1), Mat('#A8B0B8', noise=2, faces={'front': stripe_h('#404850', 0, 1)}), inflate=0.1)
    if not anbu:
        cloak = Mat('#16141A', noise=3, faces=cloak_faces)
        m.cube('body', (-4, 22, -2), (8, 3, 4), cloak, inflate=0.6)  # high collar
        m.cube('body', (-4, 5, -2), (8, 7, 4), cloak, inflate=0.5)   # cloak skirt
    return m


def itachi_susanoo():
    m = itachi()
    m.name = 'itachi_susanoo'
    rib = Mat('#D03040', noise=10, outline=0.55)
    m.bone('susanoo', 'body', (0, 18, 0))
    for i in range(4):
        y = 12 + i * 4
        m.cube('susanoo', (-9, y, -6), (18, 1, 1), rib)
        m.cube('susanoo', (-9, y, 5), (18, 1, 1), rib)
        m.cube('susanoo', (-9.5, y, -6), (1, 1, 12), rib)
        m.cube('susanoo', (8.5, y, -6), (1, 1, 12), rib)
    m.cube('susanoo', (-1, 10, 5), (2, 22, 2), rib)  # spine
    m.cube('susanoo', (-6, 34, -6), (12, 8, 12), Mat('#D03040', noise=10, outline=0.5, faces={'front': dots('#FFE0A0', [(3, 4), (8, 4)])}))
    m.cube('susanoo', (-12, 22, -2), (3, 14, 3), rib)
    m.cube('susanoo', (9, 22, -2), (3, 14, 3), rib)
    return m


def guts(costume='default'):
    m = Model('guts')
    hawk = costume == 'hawk'
    armor = '#9AA0A8' if hawk else '#2A2A30'
    P = base_palette(face=face_painter('#3A3A40', brow='#111111', scar=True, closed_right=not hawk),
                     body=armor, arm=armor, leg='#202024', shoe='#151515',
                     body_faces={'front': combo(stripe_h('#3A3A44' if not hawk else '#B8BEC8', 3, 4), stripe_h('#3A3A44' if not hawk else '#B8BEC8', 7, 8))})
    skeleton(m, P)
    hair = Mat('#121214', noise=5)
    hair_block(m, hair, top=2, back=4, sides=2, fringe=1)
    for (x, z, rx, rz) in [(-3, -3, -25, 20), (-1, -3, -30, 0), (1.5, -3, -25, -20), (-2, 1, 20, 15), (1, 1, 20, -15)]:
        spike(m, hair, x, 33, z, (2, 2.5, 2), (rx, 0, rz))
    # iron prosthetic left forearm
    m.cube('left_arm', (4, 12, -2), (4, 5, 4), Mat('#58585E', noise=3), inflate=0.3)
    # cape
    cape = Mat('#141416' if not hawk else '#E8E8E8', noise=3)
    m.cube('body', (-4.5, 6, 2.4), (9, 18, 1), cape)
    # pauldron
    m.cube('right_arm', (-8.5, 21, -2.5), (5, 3, 5), Mat(armor, noise=4))
    # Dragonslayer on the back
    sword = Mat('#6A6E74', noise=6, faces={'front': stripe_v('#8A8E94', 1, 2)})
    m.bone('sword', 'body', (0, 18, 3.5), rotation=(0, 0, 35))
    m.cube('sword', (-2.5, 2, 3.2), (5, 30, 1), sword)
    m.cube('sword', (-0.75, -4, 3.2), (1.5, 6, 1.2), Mat('#3A2A1A', noise=3))
    return m


def guts_berserker():
    m = Model('guts_berserker')
    dark = '#1E1E24'
    helm_face = combo(dots('#FF3020', [(1, 4), (2, 4), (5, 4), (6, 4)]), stripe_h('#0E0E12', 6, 8))
    P = base_palette(body=dark, arm=dark, leg=dark, shoe='#0E0E12',
                     body_faces={'front': combo(stripe_h('#2E2E38', 2, 3), stripe_h('#2E2E38', 5, 6), stripe_h('#2E2E38', 8, 9))})
    P['head'] = Mat(dark, noise=4, faces={'front': helm_face})
    P['hand'] = Mat('#14141A', noise=3)
    skeleton(m, P)
    m.cube('head', (-2, 24.5, -7), (4, 3, 3), Mat(dark, noise=4, faces={'front': teeth}))  # wolf snout
    m.cube('head', (-4, 31, -3), (2, 4, 2), Mat(dark), rotation=(-20, 0, 20), pivot=(-3, 31, -2))
    m.cube('head', (2, 31, -3), (2, 4, 2), Mat(dark), rotation=(-20, 0, -20), pivot=(3, 31, -2))
    m.cube('body', (-4.5, 6, 2.4), (9, 18, 1), Mat('#0E0E10', noise=3))
    for arm, x in (('right_arm', -8.5), ('left_arm', 3.5)):
        m.cube(arm, (x, 21, -2.5), (5, 3, 5), Mat('#26262E', noise=4))
        m.cube(arm, (x + 1, 23, -0.5), (1, 3, 1), Mat('#26262E'), rotation=(0, 0, 20 if x < 0 else -20), pivot=(x + 1.5, 23, 0))
    sword = Mat('#6A6E74', noise=6)
    m.bone('sword', 'body', (0, 18, 3.5), rotation=(0, 0, 35))
    m.cube('sword', (-2.5, 2, 3.2), (5, 30, 1), sword)
    return m


def asta(costume='default'):
    m = Model('asta')
    bulls = costume == 'black_bulls'
    P = base_palette(face=face_painter('#3AA050', brow='#808880', mouth='#B06050'),
                     body='#1A1A1E', arm=SKIN, leg='#2A2A30', shoe='#4A3A2A',
                     body_faces={'front': stripe_h('#2A2A30', 9, 12)})
    skeleton(m, P)
    hair = Mat('#C8CCC0', noise=8)
    hair_block(m, hair, top=2, back=4, sides=2, fringe=1)
    for (x, z, rx, rz) in [(-3.5, -3, -10, 25), (-1.5, -3, -5, 10), (0.5, -3, -5, -5), (2.5, -2.5, -10, -25), (-2.5, 0, 10, 20), (0, 0.5, 15, 0), (2, 0, 10, -20), (-1, 2.5, 25, 5)]:
        spike(m, hair, x, 33, z, (2, 4, 2), (rx, 0, rz))
    m.cube('head', (-4, 29.5, -4), (8, 1.5, 8), Mat('#18181C', noise=2), inflate=0.45)  # headband
    if bulls:
        robe = Mat('#101014', noise=3, faces={'back': dots('#C8A040', [(3, 2), (4, 2), (3, 3), (4, 3)])})
        m.cube('body', (-4.5, 13, 2.3), (9, 11, 1), robe)
        m.cube('body', (-4, 22.5, -2), (8, 1.5, 4), robe, inflate=0.5)
    sword = Mat('#2A2422', noise=8, faces={'front': stripe_v('#4A3A30', 2, 3)})
    m.bone('sword', 'body', (0, 18, 3.5), rotation=(0, 0, -40))
    m.cube('sword', (-2, 4, 3.2), (4, 24, 1), sword)
    m.cube('sword', (-0.75, -1, 3.2), (1.5, 5, 1.2), Mat('#1A1410'))
    return m


def asta_black():
    m = asta()
    m.name = 'asta_black'
    black = Mat('#0C0C0E', noise=6, outline=0.6)
    m.cube('left_arm', (4, 12, -2), (4, 12, 4), black, inflate=0.25)
    m.cube('head', (2, 30, -1), (1.5, 6, 1.5), black, rotation=(0, 0, -15), pivot=(2.5, 30, 0))  # horn
    m.bone('wing', 'body', (2, 21, 2))
    m.cube('wing', (2, 12, 2.5), (10, 14, 1), black, rotation=(0, -25, 15), pivot=(2, 21, 3))
    return m


def astral_spirit():
    m = Model('astral_spirit')
    glow = Mat('#9B6BFF', noise=12, outline=0.6, faces={'front': face_painter('#FFFFFF', brow='#9B6BFF', mouth='#7A4BDF', glow=True)})
    body = Mat('#7A52E0', noise=12, outline=0.6)
    P = dict(head=glow, hand=body, body=body, arm_r=body, arm_l=body, leg=body, shoe=Mat('#5A3AC0', noise=8))
    skeleton(m, P, slim=True)
    m.cube('head', (-3.5, 32, -1), (2, 3, 1), body, rotation=(0, 0, 15), pivot=(-2.5, 32, -0.5))
    m.cube('head', (1.5, 32, -1), (2, 3, 1), body, rotation=(0, 0, -15), pivot=(2.5, 32, -0.5))
    m.cube('body', (-1, 8, 2), (2, 6, 2), body, rotation=(40, 0, 0), pivot=(0, 13, 2))
    return m


def fallback():
    m = Model('fallback')
    P = base_palette(face=face_painter('#5A4A8A'), body='#6E52B8', arm='#6E52B8', leg='#2A2438')
    skeleton(m, P)
    hair_block(m, Mat('#3A2A5A'), top=2, back=4, sides=2, fringe=1)
    return m


# ------------------------------------------------------------------ 1.1.0 characters

def checker(c1, c2, size=2):
    def paint(img, x, y, w, h, mat):
        px = img.load()
        a, b = hexc(c1), hexc(c2)
        for i in range(w):
            for j in range(h):
                px[x + i, y + j] = a if ((i // size) + (j // size)) % 2 == 0 else b
    return paint


def suit(m, P_face, hair_color, leg='#1C1C24', slim=False, jacket='#1C1C22', shirt='#F4F4F0', tie='#151518'):
    """Public Safety style suit: dark jacket open over a white shirt and a dark tie."""
    P = base_palette(face=P_face, body=shirt, arm=jacket,
                     body_faces={'front': combo(stripe_v(jacket, 0, 2), stripe_v(jacket, 6, 8), stripe_v(tie, 3, 5, 0, 9)),
                                 'back': lambda img, x, y, w, h, mat: stripe_v(jacket, 0, w)(img, x, y, w, h, mat),
                                 'side1': lambda img, x, y, w, h, mat: stripe_v(jacket, 0, w)(img, x, y, w, h, mat),
                                 'side2': lambda img, x, y, w, h, mat: stripe_v(jacket, 0, w)(img, x, y, w, h, mat)},
                     leg=leg)
    skeleton(m, P, slim=slim)
    return Mat(hair_color, noise=6)


def leaf_vest(m, color='#4A6A3A'):
    m.cube('body', (-4, 13, -2), (8, 10, 4), Mat(color, noise=4, faces={'front': combo(stripe_h(shade_hex(color, 1.15), 2, 4), stripe_v(shade_hex(color, 0.75), 3, 5))}), inflate=0.3)
    m.cube('body', (-4, 22, -2), (8, 2, 4), Mat(color, noise=3), inflate=0.45)  # collar


def shade_hex(h, f):
    c = shade(hexc(h), f)
    return '#%02X%02X%02X' % c[:3]


def headband(m, y=29, color='#202840', plate=True, inflate=0.35):
    m.cube('head', (-4, y, -4), (8, 1.5, 8), Mat(color, noise=3), inflate=inflate)
    if plate:
        m.cube('head', (-2.5, y, -4.5), (5, 1.5, 1), Mat('#A8B0B8', noise=2, faces={'front': stripe_h('#606870', 0, 1)}), inflate=0.1)


def kobeni(costume='default'):
    m = Model('kobeni')
    hair = suit(m, face_painter('#4A3020', brow='#3A2418', mouth='#B06058'), '#3A2418', slim=True)
    hair_block(m, hair, top=2, back=6, sides=5, fringe=2)
    m.cube('head', (-1.5, 25, 4.2), (3, 3, 2), hair)  # small low ponytail
    m.cube('head', (-0.5, 22, 4.6), (1, 3, 1), hair)
    return m


def iruka(costume='default'):
    m = Model('iruka')
    scar = dots('#B07868', [(2, 5), (3, 5), (4, 5), (5, 5)])
    P = base_palette(face=combo(face_painter('#3A2A20', brow='#2A1A14'), scar), body='#283048', arm='#283048', leg='#283048', shoe='#1A1E28')
    skeleton(m, P)
    leaf_vest(m)
    hair = Mat('#3A2418', noise=6)
    hair_block(m, hair, top=2, back=4, sides=2, fringe=1)
    headband(m)
    m.cube('head', (-1, 31, 3), (2, 2, 3), hair)   # high ponytail
    m.cube('head', (-1, 29, 5.5), (2, 4, 2), hair, rotation=(30, 0, 0), pivot=(0, 33, 5))
    return m


def konohamaru(costume='default'):
    m = Model('konohamaru')
    P = base_palette(face=face_painter('#3A2A20', brow='#3A2418', mouth='#B06050'), body='#D8C890', arm='#D8C890', leg='#5A6A80', shoe='#283048',
                     body_faces={'front': dots('#C04020', [(3, 3), (4, 3), (3, 4), (4, 4)])})
    skeleton(m, P)
    hair = Mat('#4A3020', noise=7)
    hair_block(m, hair, top=2, back=4, sides=2, fringe=1)
    for (x, z, rx, rz) in [(-3, -2, -15, 20), (-0.5, -2.5, -20, 0), (2, -2, -15, -20), (0, 1, 20, 0)]:
        spike(m, hair, x, 34, z, (2, 2.5, 2), (rx, 0, rz))
    # goggle-helmet headband
    m.cube('head', (-4, 31, -4), (8, 2, 8), Mat('#7A8290', noise=3), inflate=0.45)
    m.cube('head', (-3, 31, -4.6), (6, 1.5, 1), Mat('#A0B8C8', noise=2), inflate=0.1)
    # very long blue scarf
    scarf = Mat('#3A68B8', noise=4)
    m.cube('body', (-4, 23, -2), (8, 2, 4), scarf, inflate=0.6)
    m.cube('body', (1.5, 8, 2.6), (2, 15, 1), scarf, rotation=(10, 0, 0), pivot=(2.5, 23, 3))
    m.cube('body', (-3.5, 10, 2.6), (2, 13, 1), scarf, rotation=(14, 0, 0), pivot=(-2.5, 23, 3))
    return m


def hanataro(costume='default'):
    m = Model('hanataro')
    robe = '#141418'
    v = lambda img, x, y, w, h, mat: dots('#F0F0F0', [(3, 0), (4, 0), (2, 1), (5, 1), (3, 2), (4, 2), (3, 1), (4, 1)])(img, x, y, w, h, mat)
    P = base_palette(face=face_painter('#3A4A6A', brow='#1A1A2A', mouth='#B06058'), body=robe, arm=robe, leg=robe, shoe='#E8E8E0',
                     body_faces={'front': combo(v, stripe_h('#E0E0E0', 7, 8))})
    skeleton(m, P, slim=True)
    hair = Mat('#1E2234', noise=5)
    hair_block(m, hair, top=2, back=5, sides=5, fringe=3)
    m.cube('body', (-4, 5, -2), (8, 7, 4), Mat(robe, noise=3), inflate=0.45)  # hakama
    # big medical pack on the back
    m.cube('body', (-3, 14, 2.4), (6, 8, 3), Mat('#C8B898', noise=5, faces={'back': dots('#C03030', [(2, 3), (3, 3), (2, 2), (2, 4), (1, 3)])}))
    m.cube('left_arm', (3.6, 18, -2), (3.6, 2, 4), Mat('#F0F0F0', noise=2), inflate=0.2)  # division armband
    return m


def aki(costume='default'):
    m = Model('aki')
    hair = suit(m, face_painter('#3A3A50', brow='#141418', mouth='#A06050'), '#141418')
    hair_block(m, hair, top=2, back=3, sides=3, fringe=2)
    m.cube('head', (-1.5, 33, -0.5), (3, 2.5, 3), hair)   # top-knot
    m.cube('head', (-0.5, 33.5, -0.8), (1, 1, 3.6), Mat('#2A2A2A'))
    # katana on the back
    m.bone('katana', 'body', (0, 18, 3), rotation=(0, 0, 30))
    m.cube('katana', (-0.5, 4, 2.6), (1, 20, 1), Mat('#2A2A30', noise=3))
    m.cube('katana', (-1.5, 18, 2.4), (3, 1, 1.4), Mat('#8A7040', noise=2))
    m.cube('katana', (-0.5, 19, 2.6), (1, 6, 1), Mat('#4A2020', noise=3))
    return m


def himeno(costume='default'):
    m = Model('himeno')
    patch = dots('#101010', [(5, 2), (6, 2), (5, 3), (6, 3), (5, 4), (6, 4)])
    hair = suit(m, combo(face_painter('#3A4A6A', brow='#141418', mouth='#C05858'), patch), '#1A1A24', slim=True)
    hair_block(m, hair, top=2, back=5, sides=5, fringe=2)
    m.cube('head', (-4.3, 28, -4.3), (8.6, 0.6, 8.6), Mat('#101010', noise=1))  # eyepatch strap
    m.cube('head', (-4.7, 23, -3), (1, 6, 3), hair)
    return m


def shikamaru(costume='default'):
    m = Model('shikamaru')
    P = base_palette(face=face_painter('#3A3A40', brow='#141418', mouth='#A06050'), body='#283048', arm='#283048', leg='#283048', shoe='#1A1E28')
    skeleton(m, P)
    leaf_vest(m)
    hair = Mat('#141418', noise=5)
    hair_block(m, hair, top=2, back=3, sides=2, fringe=0)
    headband(m, y=27.5, plate=False, inflate=0.1)
    m.cube('head', (-4.2, 28, -0.5), (0.6, 1, 1), Mat('#C8A040', noise=1))  # earrings
    m.cube('head', (3.6, 28, -0.5), (0.6, 1, 1), Mat('#C8A040', noise=1))
    # spiky "pineapple" ponytail
    m.cube('head', (-1, 32, 2), (2, 2, 2), Mat('#C0C0C0', noise=1))
    for (rx, rz) in [(-30, 0), (-20, 25), (-20, -25), (-45, 10), (-45, -10)]:
        m.cube('head', (-1, 33, 2.5), (2, 4, 2), hair, rotation=(rx, 0, rz), pivot=(0, 33, 3))
    return m


def rock_lee(costume='default'):
    m = Model('rock_lee')
    green = '#2E8A3A'
    face = combo(face_painter('#101010', brow='#080808', mouth='#A85A48'), dots('#080808', [(0, 2), (3, 2), (4, 2), (7, 2)]))
    P = base_palette(face=face, body=green, arm=green, leg=green, shoe='#3A2A1A')
    skeleton(m, P)
    hair = Mat('#0C0C10', noise=3, outline=0.6)
    m.cube('head', (-4, 28.5, -4), (8, 4, 8), hair, inflate=0.45)    # bowl cut
    m.cube('head', (-4, 24, 3.6), (8, 5, 1), hair, inflate=0.3)
    m.cube('head', (-4.7, 24.5, -4), (1, 4, 8), hair, inflate=0.1)
    m.cube('head', (3.7, 24.5, -4), (1, 4, 8), hair, inflate=0.1)
    warm = Mat('#E07020', noise=4)
    m.cube('right_leg', (-3.9, 3, -2), (4, 4, 4), warm, inflate=0.3)
    m.cube('left_leg', (-0.1, 3, -2), (4, 4, 4), warm, inflate=0.3)
    m.cube('body', (-4, 12, -2), (8, 2, 4), Mat('#B02020', noise=3), inflate=0.35)  # headband worn as a belt
    for arm, x in (('right_arm', -8), ('left_arm', 4)):
        m.cube(arm, (x, 12, -2), (4, 4, 4), Mat('#E8E0D0', noise=3), inflate=0.2)  # hand wraps
    return m


def levi(costume='default'):
    m = Model('levi')
    jacket = '#7A5A3A'
    P = base_palette(face=face_painter('#3A4048', brow='#101014', mouth='#A06050'), body='#ECEAE2', arm=jacket, leg='#ECEAE2', shoe='#2A1E16',
                     body_faces={'front': combo(stripe_v(jacket, 0, 2), stripe_v(jacket, 6, 8), stripe_h('#3A2A20', 8, 9))})
    skeleton(m, P)
    hair = Mat('#121216', noise=4)
    hair_block(m, hair, top=2, back=3, sides=3, fringe=3)
    m.cube('head', (-4, 24, -4), (8, 3, 8), Mat('#4A4A50', noise=6), inflate=0.12)  # undercut
    m.cube('body', (-1.5, 21, -2.8), (3, 2.5, 1), Mat('#FFFFFF', noise=1))         # cravat
    straps = Mat('#3A2A20', noise=2)
    m.cube('right_leg', (-3.9, 6, -2), (4, 1, 4), straps, inflate=0.2)
    m.cube('left_leg', (-0.1, 6, -2), (4, 1, 4), straps, inflate=0.2)
    gear = Mat('#9AA0A8', noise=5)
    m.cube('body', (-7.5, 8, -2), (3, 5, 5), gear)  # blade boxes
    m.cube('body', (4.5, 8, -2), (3, 5, 5), gear)
    m.cube('body', (-4.5, 10, 2.3), (9, 14, 1), Mat('#3A6A3A', noise=4, faces={'back': dots('#E0E0E0', [(3, 4), (4, 4), (3, 5), (4, 5), (2, 5), (5, 5)])}))
    return m


def kishibe(costume='default'):
    m = Model('kishibe')
    scars = dots('#9A6050', [(1, 1), (2, 2), (6, 5), (5, 6), (1, 6)])
    hair = suit(m, combo(face_painter('#2A2A2A', brow='#5A5A5A', mouth='#906050'), scars, dots('#6A6A6A', [(2, 7), (3, 7), (4, 7), (5, 7)])), '#6A6A70')
    hair_block(m, hair, top=2, back=4, sides=2, fringe=0)
    m.cube('head', (-4, 31.5, -4.4), (8, 1.5, 3), hair, rotation=(-15, 0, 0), pivot=(0, 32, -3))  # swept back
    return m


def gaara(costume='default'):
    m = Model('gaara')
    maroon = '#6A2830'
    face = combo(face_painter('#58B888', brow=None or '#F1CBAE', mouth='#A06050'), dots('#202020', [(0, 3), (3, 3), (4, 3), (7, 3)]),
                 dots('#C02028', [(1, 0), (2, 0), (1, 1)]))
    P = base_palette(face=face, body=maroon, arm=maroon, leg=maroon, shoe='#2A1A18',
                     body_faces={'front': stripe_h('#E8E0D0', 4, 5)})
    skeleton(m, P)
    hair = Mat('#B02020', noise=7)
    hair_block(m, hair, top=2, back=4, sides=2, fringe=1)
    for (x, z, rx, rz) in [(-3, -2.5, -20, 20), (-0.5, -3, -25, 0), (2, -2.5, -20, -20), (-2, 1, 20, 15), (1.5, 1, 20, -15)]:
        spike(m, hair, x, 33, z, (2, 2, 2), (rx, 0, rz))
    m.cube('body', (-4.5, 15, -2.5), (9, 1, 5), Mat('#E0D8C8', noise=2), rotation=(0, 0, -30), pivot=(0, 18, 0))  # gourd strap
    gourd = Mat('#C8A878', noise=6, outline=0.65)
    m.bone('gourd', 'body', (0, 16, 4))
    m.cube('gourd', (-3, 8, 2.5), (6, 8, 5), gourd)
    m.cube('gourd', (-2, 16, 3), (4, 5, 4), gourd)
    m.cube('gourd', (-1, 21, 4), (2, 1.5, 2), Mat('#7A5A3A'))
    return m


def nobara(costume='default'):
    m = Model('nobara')
    navy = '#1A1E30'
    P = base_palette(face=face_painter('#8A5A30', brow='#9A5A28', mouth='#C05050'), body=navy, arm=navy, leg=SKIN, shoe='#141414',
                     body_faces={'front': combo(stripe_v('#C8A040', 3, 5, 0, 1), stripe_h('#7A3A20', 9, 10))})
    skeleton(m, P, slim=True)
    hair = Mat('#B8622E', noise=6)
    hair_block(m, hair, top=2, back=5, sides=5, fringe=2)
    m.cube('body', (-4, 7, -2), (8, 5, 4), Mat(navy, noise=3), inflate=0.5)  # skirt
    m.cube('right_leg', (-3.9, 2, -2), (4, 5, 4), Mat('#141414', noise=2), inflate=0.15)  # boots
    m.cube('left_leg', (-0.1, 2, -2), (4, 5, 4), Mat('#141414', noise=2), inflate=0.15)
    # hammer hanging from the belt
    m.cube('body', (4, 8, -1), (1, 5, 1), Mat('#6A4A2A'))
    m.cube('body', (3, 7, -1.5), (3, 1.5, 2), Mat('#8A8E94', noise=3))
    return m


def noelle(costume='default'):
    m = Model('noelle')
    P = base_palette(face=face_painter('#9A5AC8', brow='#C8C8D0', mouth='#D06878'), body='#F0ECF4', arm='#F0ECF4', leg='#E8B0C8', shoe='#2A2030',
                     body_faces={'front': stripe_h('#E890B0', 8, 10)})
    skeleton(m, P, slim=True)
    hair = Mat('#E4E6EE', noise=5)
    hair_block(m, hair, top=2, back=5, sides=4, fringe=2)
    for x, rz in ((-5.5, 12), (4.5, -12)):  # long twin-tails
        m.cube('head', (x, 15, 1), (1.5, 15, 2), hair, rotation=(8, 0, rz), pivot=(x + 0.75, 30, 2))
    m.cube('body', (-4, 6, -2), (8, 6, 4), Mat('#E890B0', noise=3), inflate=0.5)  # skirt
    robe = Mat('#101014', noise=3, faces={'back': dots('#C8A040', [(3, 2), (4, 2), (3, 3), (4, 3)])})
    m.cube('body', (-4.5, 13, 2.3), (9, 11, 1), robe)
    m.cube('body', (-4, 22.5, -2), (8, 1.5, 4), robe, inflate=0.5)
    return m


def tanjiro(costume='default'):
    m = Model('tanjiro')
    face = combo(face_painter('#A03028', brow='#5A1E18', mouth='#A85A48'), dots('#B04838', [(1, 0), (2, 0), (2, 1)]))
    P = base_palette(face=face, body='#1A1A22', arm='#1A1A22', leg='#1A1A22', shoe='#E8E4DA',
                     body_faces={'front': stripe_h('#E8E4DA', 9, 10)})
    skeleton(m, P)
    hair = Mat('#5A1E18', noise=6)
    hair_block(m, hair, top=2, back=5, sides=3, fringe=2)
    for (x, z, rx, rz) in [(-3, -3, -20, 20), (-0.5, -3.5, -25, 0), (2, -3, -20, -20)]:
        spike(m, hair, x, 33, z, (2, 2, 2), (rx, 0, rz))
    for x in (-4.6, 3.8):  # hanafuda earrings
        m.cube('head', (x, 24.5, -0.5), (0.8, 2, 1), Mat('#F0E8D8', noise=1, faces={'side1': dots('#C02020', [(0, 0)]), 'side2': dots('#C02020', [(0, 0)])}))
    haori = checker('#2E7A4A', '#121212', 2)
    hm = Mat('#2E7A4A', noise=0, faces={'front': haori, 'back': haori, 'side1': haori, 'side2': haori})
    m.cube('body', (-4, 9, -2), (8, 15, 4), hm, inflate=0.3)
    m.cube('right_arm', (-8, 16, -2), (4, 8, 4), hm, inflate=0.3)
    m.cube('left_arm', (4, 16, -2), (4, 8, 4), hm, inflate=0.3)
    # wooden box on the back
    box = Mat('#B08050', noise=6, outline=0.6, faces={'back': stripe_h('#5A3A20', 3, 4)})
    m.cube('body', (-3.5, 11, 2.6), (7, 12, 4), box)
    # katana at the hip
    m.cube('body', (4, 8, -4), (1, 1, 10), Mat('#1A1A1A', noise=2), rotation=(-20, 0, 0), pivot=(4.5, 10, 0))
    return m


# id -> (builder, costumes)
CHARACTERS = {
    'denji': (denji, ['hunter_suit']),
    'power': (power, ['hunter_suit']),
    'kakashi': (kakashi, ['anbu']),
    'itachi': (itachi, ['anbu']),
    'guts': (guts, ['hawk']),
    'asta': (asta, ['black_bulls']),
    'astral_spirit': (astral_spirit, []),
    'fallback': (fallback, []),
    # 1.1.0 (appended so earlier textures keep their seeds)
    'kobeni': (kobeni, []), 'iruka': (iruka, []), 'konohamaru': (konohamaru, []), 'hanataro': (hanataro, []),
    'aki': (aki, []), 'himeno': (himeno, []), 'shikamaru': (shikamaru, []), 'rock_lee': (rock_lee, []), 'levi': (levi, []),
    'kishibe': (kishibe, []), 'gaara': (gaara, []), 'nobara': (nobara, []), 'noelle': (noelle, []), 'tanjiro': (tanjiro, []),
}
FORMS = {'denji_hybrid': denji_hybrid, 'itachi_susanoo': itachi_susanoo, 'guts_berserker': guts_berserker, 'asta_black': asta_black}
