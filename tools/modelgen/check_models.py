"""Validates the character assets: every model/texture/animation referenced by character data exists, every face UV lies
inside its texture, bone parents exist, required bones are present, and models stay within the performance budget.
Run: python3 tools/modelgen/check_models.py"""
import glob, json, os, sys
from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src', 'main', 'resources')
A = os.path.join(RES, 'assets', 'animegacha')
REQUIRED = {'root', 'body', 'neck', 'head', 'right_arm', 'left_arm', 'right_leg', 'left_leg', 'item_right', 'item_left'}
FACES = {'face_neutral', 'face_smile', 'face_angry', 'face_surprised', 'face_hurt', 'face_blink'}
MAX_CUBES, MAX_BONES = 120, 24
errors = []


def check_geo(name):
    geo = json.load(open(os.path.join(A, 'geo', 'character', name + '.geo.json')))
    g = geo['minecraft:geometry'][0]
    tw, th = g['description']['texture_width'], g['description']['texture_height']
    img = Image.open(os.path.join(A, 'textures', 'entity', 'character', name + '.png'))
    if img.size != (tw, th):
        errors.append(f'{name}: texture {img.size} != geo {tw}x{th}')
    bones = {b['name']: b for b in g['bones']}
    for b in g['bones']:
        if b.get('parent') and b['parent'] not in bones:
            errors.append(f'{name}: bone {b["name"]} parent {b["parent"]} missing')
    if not REQUIRED <= set(bones):
        errors.append(f'{name}: missing bones {REQUIRED - set(bones)}')
    if name != 'denji_hybrid' and name != 'guts_berserker' and not FACES <= set(bones):
        errors.append(f'{name}: missing expression bones {FACES - set(bones)}')
    cubes = 0
    for b in g['bones']:
        for c in b.get('cubes', []):
            cubes += 1
            for f, uv in c.get('uv', {}).items():
                (u, v), (w, h) = uv['uv'], uv['uv_size']
                for x, y in ((u, v), (u + w, v + h)):
                    if not (0 <= x <= tw and 0 <= y <= th):
                        errors.append(f'{name}: {b["name"]} {f} uv out of texture')
    if cubes > MAX_CUBES or len(bones) > MAX_BONES:
        errors.append(f'{name}: over budget ({cubes} cubes, {len(bones)} bones)')
    return set(bones), cubes, tw


def ref_name(path):
    return os.path.basename(path).split('.')[0]


summary = []
for path in sorted(glob.glob(os.path.join(RES, 'data', 'animegacha', 'gacha_characters', '*.json'))):
    cid = ref_name(path)
    d = json.load(open(path))
    names = [cid] + [ref_name(x['model']) for x in d.get('forms', []) + d.get('costumes', []) if 'model' in x]
    for x in d.get('forms', []) + d.get('costumes', []):
        if 'texture' in x and not os.path.exists(os.path.join(A, x['texture'].split(':')[1])):
            errors.append(f'{cid}: texture {x["texture"]} missing')
    if not os.path.exists(os.path.join(A, 'animations', 'character', cid + '.animation.json')):
        errors.append(f'{cid}: animation file missing')
    for n in names:
        bones, cubes, tw = check_geo(n)
        summary.append((n, len(bones), cubes, tw))
check_geo('fallback')
for row in summary:
    print('%-20s bones=%2d cubes=%3d tex=%d' % row)
print(f'{len(summary)} models checked, {len(errors)} problems')
for e in errors:
    print('  ' + e)
sys.exit(1 if errors else 0)
