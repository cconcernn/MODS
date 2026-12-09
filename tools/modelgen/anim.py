"""GeckoLib animation sets. Names must match CompanionAnimations (idle, walk, run, swim, jump, sit + triggerables)."""


def kf(frames):
    return {f'{t:.4g}': [round(v, 2) for v in val] for t, val in frames}


def loop(length, bones):
    return {'loop': True, 'animation_length': length, 'bones': bones}


def once(length, bones, hold=False):
    return {'loop': 'hold_on_last_frame' if hold else False, 'animation_length': length, 'bones': bones}


def rot(*frames):
    return {'rotation': kf(frames)}


def pos(*frames):
    return {'position': kf(frames)}


def both(r, p):
    d = dict(r)
    d.update(p)
    return d


def build(style):
    """style: dict(heavy: bool, swagger: float, cast: 'magic'|'melee')."""
    heavy = style.get('heavy', False)
    sw = style.get('swagger', 1.0)
    atk = 0.75 if heavy else 0.45
    A = {}
    A['idle'] = loop(2.4, {
        'body': rot((0, (0, 0, 0)), (1.2, (1.5 * sw, 0, 0)), (2.4, (0, 0, 0))),
        'head': rot((0, (0, 0, 0)), (1.2, (-2, 3 * sw, 0)), (2.4, (0, 0, 0))),
        'right_arm': rot((0, (0, 0, 3)), (1.2, (-3, 0, 6)), (2.4, (0, 0, 3))),
        'left_arm': rot((0, (0, 0, -3)), (1.2, (-3, 0, -6)), (2.4, (0, 0, -3))),
    })
    A['walk'] = loop(1.0, {
        'right_leg': rot((0, (30, 0, 0)), (0.5, (-30, 0, 0)), (1.0, (30, 0, 0))),
        'left_leg': rot((0, (-30, 0, 0)), (0.5, (30, 0, 0)), (1.0, (-30, 0, 0))),
        'right_arm': rot((0, (-25, 0, 0)), (0.5, (25, 0, 0)), (1.0, (-25, 0, 0))),
        'left_arm': rot((0, (25, 0, 0)), (0.5, (-25, 0, 0)), (1.0, (25, 0, 0))),
        'body': both(rot((0, (0, 3, 0)), (0.5, (0, -3, 0)), (1.0, (0, 3, 0))), pos((0, (0, 0, 0)), (0.25, (0, 0.5, 0)), (0.5, (0, 0, 0)), (0.75, (0, 0.5, 0)), (1.0, (0, 0, 0)))),
    })
    A['run'] = loop(0.6, {
        'right_leg': rot((0, (50, 0, 0)), (0.3, (-50, 0, 0)), (0.6, (50, 0, 0))),
        'left_leg': rot((0, (-50, 0, 0)), (0.3, (50, 0, 0)), (0.6, (-50, 0, 0))),
        'right_arm': rot((0, (-55, 0, 10)), (0.3, (40, 0, 10)), (0.6, (-55, 0, 10))),
        'left_arm': rot((0, (40, 0, -10)), (0.3, (-55, 0, -10)), (0.6, (40, 0, -10))),
        'body': both(rot((0, (10, 0, 0)), (0.6, (10, 0, 0))), pos((0, (0, 0, 0)), (0.15, (0, 1, 0)), (0.3, (0, 0, 0)), (0.45, (0, 1, 0)), (0.6, (0, 0, 0)))),
        'head': rot((0, (-8, 0, 0)), (0.6, (-8, 0, 0))),
    })
    A['swim'] = loop(1.2, {
        'root': both(rot((0, (75, 0, 0)), (1.2, (75, 0, 0))), pos((0, (0, 6, 0)), (1.2, (0, 6, 0)))),
        'head': rot((0, (-60, 0, 0)), (1.2, (-60, 0, 0))),
        'right_arm': rot((0, (-160, 0, 20)), (0.6, (-40, 0, 40)), (1.2, (-160, 0, 20))),
        'left_arm': rot((0, (-160, 0, -20)), (0.6, (-40, 0, -40)), (1.2, (-160, 0, -20))),
        'right_leg': rot((0, (15, 0, 0)), (0.3, (-15, 0, 0)), (0.6, (15, 0, 0)), (0.9, (-15, 0, 0)), (1.2, (15, 0, 0))),
        'left_leg': rot((0, (-15, 0, 0)), (0.3, (15, 0, 0)), (0.6, (-15, 0, 0)), (0.9, (15, 0, 0)), (1.2, (-15, 0, 0))),
    })
    A['jump'] = once(0.4, {
        'right_leg': rot((0, (0, 0, 0)), (0.2, (-35, 0, 0)), (0.4, (-20, 0, 0))),
        'left_leg': rot((0, (0, 0, 0)), (0.2, (15, 0, 0)), (0.4, (10, 0, 0))),
        'right_arm': rot((0, (0, 0, 0)), (0.2, (-20, 0, 35)), (0.4, (-10, 0, 25))),
        'left_arm': rot((0, (0, 0, 0)), (0.2, (-20, 0, -35)), (0.4, (-10, 0, -25))),
    }, hold=True)
    A['sit'] = loop(2.0, {
        'root': pos((0, (0, -10, 0)), (2.0, (0, -10, 0))),
        'right_leg': rot((0, (-85, 10, 0)), (2.0, (-85, 10, 0))),
        'left_leg': rot((0, (-85, -10, 0)), (2.0, (-85, -10, 0))),
        'right_arm': rot((0, (-30, 0, 5)), (2.0, (-30, 0, 5))),
        'left_arm': rot((0, (-30, 0, -5)), (2.0, (-30, 0, -5))),
        'head': rot((0, (0, 0, 0)), (1.0, (3, 5, 0)), (2.0, (0, 0, 0))),
    })
    A['attack'] = once(atk, {
        'right_arm': rot((0, (0, 0, 0)), (atk * 0.35, (-150 if heavy else -110, 10, 15)), (atk * 0.6, (-20, -10, -10)), (atk, (0, 0, 0))),
        'body': rot((0, (0, 0, 0)), (atk * 0.35, (-5, 20, 0)), (atk * 0.6, (8, -25, 0)), (atk, (0, 0, 0))),
        'left_arm': rot((0, (0, 0, 0)), (atk * 0.5, (-30, 0, -15)), (atk, (0, 0, 0))),
    })
    A['hurt'] = once(0.35, {
        'body': rot((0, (0, 0, 0)), (0.1, (-12, 0, 4)), (0.35, (0, 0, 0))),
        'head': rot((0, (0, 0, 0)), (0.1, (-15, 0, 0)), (0.35, (0, 0, 0))),
        'right_arm': rot((0, (0, 0, 0)), (0.1, (-20, 0, 20)), (0.35, (0, 0, 0))),
        'left_arm': rot((0, (0, 0, 0)), (0.1, (-20, 0, -20)), (0.35, (0, 0, 0))),
    })
    if style.get('cast') == 'magic':
        A['ability'] = once(0.8, {
            'right_arm': rot((0, (0, 0, 0)), (0.25, (-95, 0, -10)), (0.6, (-95, 0, -10)), (0.8, (0, 0, 0))),
            'left_arm': rot((0, (0, 0, 0)), (0.25, (-80, 0, 25)), (0.6, (-80, 0, 25)), (0.8, (0, 0, 0))),
            'head': rot((0, (0, 0, 0)), (0.25, (5, 0, 0)), (0.8, (0, 0, 0))),
        })
    else:
        A['ability'] = once(0.7, {
            'right_arm': rot((0, (0, 0, 0)), (0.2, (-170, 0, 0)), (0.4, (-40, 0, 0)), (0.7, (0, 0, 0))),
            'left_arm': rot((0, (0, 0, 0)), (0.2, (-170, 0, 0)), (0.4, (-40, 0, 0)), (0.7, (0, 0, 0))),
            'body': rot((0, (0, 0, 0)), (0.2, (-10, 0, 0)), (0.4, (15, 0, 0)), (0.7, (0, 0, 0))),
        })
    A['ultimate'] = once(1.4, {
        'root': pos((0, (0, 0, 0)), (0.4, (0, 3, 0)), (0.8, (0, 3, 0)), (1.0, (0, 0, 0)), (1.4, (0, 0, 0))),
        'right_arm': rot((0, (0, 0, 0)), (0.4, (-180, 0, -20)), (0.8, (-180, 0, -20)), (1.0, (-30, 0, 0)), (1.4, (0, 0, 0))),
        'left_arm': rot((0, (0, 0, 0)), (0.4, (-180, 0, 20)), (0.8, (-180, 0, 20)), (1.0, (-30, 0, 0)), (1.4, (0, 0, 0))),
        'body': rot((0, (0, 0, 0)), (0.4, (-15, 0, 0)), (1.0, (20, 0, 0)), (1.4, (0, 0, 0))),
        'head': rot((0, (0, 0, 0)), (0.4, (-20, 0, 0)), (1.4, (0, 0, 0))),
    })
    A['transform'] = once(1.2, {
        'root': rot((0, (0, 0, 0)), (0.6, (0, 360, 0)), (1.2, (0, 360, 0))),
        'right_arm': rot((0, (0, 0, 0)), (0.3, (-30, 0, 70)), (0.9, (-30, 0, 70)), (1.2, (0, 0, 0))),
        'left_arm': rot((0, (0, 0, 0)), (0.3, (-30, 0, -70)), (0.9, (-30, 0, -70)), (1.2, (0, 0, 0))),
        'head': rot((0, (0, 0, 0)), (0.6, (-25, 0, 0)), (1.2, (0, 0, 0))),
    })
    A['greet'] = once(1.2, {
        'right_arm': rot((0, (0, 0, 0)), (0.2, (-170, 0, -10)), (0.4, (-170, 0, 15)), (0.6, (-170, 0, -10)), (0.8, (-170, 0, 15)), (1.2, (0, 0, 0))),
        'head': rot((0, (0, 0, 0)), (0.3, (5, -8, 0)), (1.2, (0, 0, 0))),
    })
    A['victory'] = once(1.5, {
        'right_arm': rot((0, (0, 0, 0)), (0.3, (-170, 0, 0)), (1.2, (-170, 0, 0)), (1.5, (0, 0, 0))),
        'root': pos((0, (0, 0, 0)), (0.3, (0, 2, 0)), (0.5, (0, 0, 0)), (1.5, (0, 0, 0))),
        'head': rot((0, (0, 0, 0)), (0.3, (-15, 0, 0)), (1.5, (0, 0, 0))),
    })
    A['defeat'] = once(1.0, {
        'root': both(rot((0, (0, 0, 0)), (0.6, (0, 0, 0))), pos((0, (0, 0, 0)), (0.6, (0, -6, 0)))),
        'right_leg': rot((0, (0, 0, 0)), (0.6, (-80, 10, 0))),
        'left_leg': rot((0, (0, 0, 0)), (0.6, (-80, -10, 0))),
        'body': rot((0, (0, 0, 0)), (0.6, (25, 0, 0))),
        'head': rot((0, (0, 0, 0)), (0.6, (30, 0, 0))),
        'right_arm': rot((0, (0, 0, 0)), (0.6, (-10, 0, 10))),
        'left_arm': rot((0, (0, 0, 0)), (0.6, (-10, 0, -10))),
    }, hold=True)
    return {'format_version': '1.8.0', 'animations': A, 'geckolib_format_version': 2}


STYLES = {
    'denji': dict(swagger=1.6), 'power': dict(swagger=1.8, cast='magic'), 'kakashi': dict(swagger=0.6, cast='magic'),
    'itachi': dict(swagger=0.3, cast='magic'), 'guts': dict(heavy=True, swagger=0.5), 'asta': dict(swagger=1.8),
    'astral_spirit': dict(swagger=1.0, cast='magic'), 'fallback': dict(),
    'kobeni': dict(swagger=0.4), 'iruka': dict(swagger=0.8, cast='magic'), 'konohamaru': dict(swagger=1.7, cast='magic'),
    'hanataro': dict(swagger=0.3, cast='magic'), 'aki': dict(swagger=0.5), 'himeno': dict(swagger=1.1, cast='magic'),
    'shikamaru': dict(swagger=0.2, cast='magic'), 'rock_lee': dict(swagger=1.9), 'levi': dict(swagger=0.4),
    'kishibe': dict(swagger=0.6), 'gaara': dict(heavy=True, swagger=0.2, cast='magic'), 'nobara': dict(swagger=1.4, cast='magic'),
    'noelle': dict(swagger=1.0, cast='magic'), 'tanjiro': dict(swagger=1.0),
}
