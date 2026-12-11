"""Animations for the 1.2.0 HD models: the shared body animations from anim.py plus secondary motion for hair,
capes and other loose parts. Only bones that exist in the model are animated."""
from anim import build, rot, kf

# bone -> (idle amplitude, walk amplitude, run lift, attack swing) in degrees around X (positive = bottom swings back)
SECONDARY = {
    'hair_back': (1.5, 4.0, 14.0, 8.0),
    'cape': (2.0, 7.0, 32.0, 12.0),
    'topknot': (3.0, 6.0, 12.0, 10.0),
    'ponytail': (3.0, 8.0, 22.0, 12.0),
    'hood': (1.0, 2.0, 6.0, 4.0),
    'coat_tail': (1.5, 6.0, 24.0, 10.0),
    'scarf': (2.5, 8.0, 30.0, 12.0),
}


def _wave(length, amp, base=0.0, z=0.0, n=4):
    frames = []
    for i in range(n + 1):
        t = length * i / n
        s = (0, 1, 0, -1, 0)[i % 5] if n == 4 else 0
        frames.append((t, (base + amp * s, 0, z * s)))
    return rot(*frames)


def build_hd(style, bones):
    data = build(style)
    A = data['animations']
    for b, (idle, walk, run, atk) in SECONDARY.items():
        if b not in bones:
            continue
        A['idle']['bones'][b] = _wave(A['idle']['animation_length'], idle, 0, idle * 0.6)
        A['walk']['bones'][b] = _wave(A['walk']['animation_length'], walk, walk * 0.8, walk * 0.4)
        A['run']['bones'][b] = _wave(A['run']['animation_length'], run * 0.25, run, run * 0.15)
        for name in ('attack', 'ability', 'ultimate'):
            L = A[name]['animation_length']
            A[name]['bones'][b] = rot((0, (0, 0, 0)), (L * 0.35, (-atk * 0.5, 0, 0)), (L * 0.6, (atk, 0, 0)), (L, (0, 0, 0)))
        A['transform']['bones'][b] = rot((0, (0, 0, 0)), (0.6, (atk * 2, 0, 0)), (1.2, (0, 0, 0)))
        A['hurt']['bones'][b] = rot((0, (0, 0, 0)), (0.1, (atk, 0, 0)), (0.35, (0, 0, 0)))
    # paired weapons: the off hand follows the main hand in attacks
    if 'weapon_hand_l' in bones:
        L = A['attack']['animation_length']
        A['attack']['bones']['left_arm'] = rot((0, (0, 0, 0)), (L * 0.35, (-100, -10, -15)), (L * 0.6, (-25, 10, 10)), (L, (0, 0, 0)))
    return data
