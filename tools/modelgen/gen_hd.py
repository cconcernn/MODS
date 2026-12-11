"""Generates the 1.2.0 HD models. Run: python3 tools/modelgen/gen_hd.py [names...] [--dev]
--dev also writes into build/resources/main so a running dev client picks them up with F3+T."""
import os, sys, shutil
sys.path.insert(0, os.path.dirname(__file__))
from hd import save
from hd_chars import HD_CHARACTERS
import importlib
HD_FORMS = {}
for _mod, _c, _f in (('hd_csm', 'CSM', 'CSM_FORMS'), ('hd_naruto', 'NARUTO', 'NARUTO_FORMS'), ('hd_misc', 'MISC', 'MISC_FORMS')):
    try:
        _m = importlib.import_module(_mod)
    except ModuleNotFoundError:
        continue
    HD_CHARACTERS.update(getattr(_m, _c))
    HD_FORMS.update(getattr(_m, _f))
from hd_anim import build_hd
from anim import STYLES
import json

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = [os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'animegacha')]
args = [a for a in sys.argv[1:] if not a.startswith('--')]
if '--dev' in sys.argv:
    OUT.append(os.path.join(ROOT, 'build', 'resources', 'main', 'assets', 'animegacha'))


def emit(name, model):
    for i, a in enumerate(OUT):
        st = save(os.path.join(a, 'geo', 'character', name + '.geo.json'), os.path.join(a, 'textures', 'entity', 'character', name + '.png'), model)
    print(f'{name:18s} bones={st["bones"]:3d} cubes={st["cubes"]:3d} faces={st["faces"]:4d} tex={st["tex"]}')


for cid, (builder, costumes) in HD_CHARACTERS.items():
    if args and cid not in args:
        continue
    model = builder()
    emit(cid, model)
    anim = build_hd(STYLES.get(cid, {}), set(model.bone_map))
    for a in OUT:
        with open(os.path.join(a, 'animations', 'character', cid + '.animation.json'), 'w', encoding='utf-8') as fh:
            json.dump(anim, fh, indent=1)
    for c in costumes:
        emit(f'{cid}_{c}', builder(c))

for fid, builder in HD_FORMS.items():
    if args and fid not in args and fid.split('_')[0] not in args:
        continue
    emit(fid, builder())
