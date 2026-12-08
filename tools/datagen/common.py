"""Shared helpers for the Anime Gacha data generator."""
import json, os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src', 'main', 'resources')
DATA = os.path.join(RES, 'data', 'animegacha')
ASSETS = os.path.join(RES, 'assets', 'animegacha')
NS = 'animegacha'

EN = {}
RU = {}


COLOR_KEYS = ('color', 'icon_color', 'aura_color')


def _colors(o):
    if isinstance(o, dict):
        return {k: ('#%06X' % v if k in COLOR_KEYS and isinstance(v, int) else _colors(v)) for k, v in o.items()}
    if isinstance(o, list):
        return [_colors(x) for x in o]
    return o


def write(path, obj):
    obj = _colors(obj)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write('\n')


def lang(key, en, ru):
    if key in EN and EN[key] != en:
        raise SystemExit('duplicate lang key with different text: ' + key)
    EN[key] = en
    RU[key] = ru


def ability(aid, data, en_name, ru_name, en_desc, ru_desc):
    write(os.path.join(DATA, 'gacha_abilities', aid + '.json'), data)
    lang(f'ability.{NS}.{aid}', en_name, ru_name)
    lang(f'ability.{NS}.{aid}.desc', en_desc, ru_desc)
