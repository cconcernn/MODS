"""Generates GeckoLib models, textures and animations for all characters. Run: python3 tools/modelgen/gen_models.py"""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from geo import save_json
from chars import CHARACTERS, FORMS
from anim import build, STYLES

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
A = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'animegacha')
GEO = os.path.join(A, 'geo', 'character')
TEX = os.path.join(A, 'textures', 'entity', 'character')
ANI = os.path.join(A, 'animations', 'character')
os.makedirs(TEX, exist_ok=True)


def emit(name, model, seed):
    save_json(os.path.join(GEO, name + '.geo.json'), model.geo_json(name))
    model.texture(seed=seed).save(os.path.join(TEX, name + '.png'))


for i, (cid, (builder, costumes)) in enumerate(CHARACTERS.items()):
    emit(cid, builder(), 10 + i)
    for c in costumes:
        emit(f'{cid}_{c}', builder(c), 100 + i)
    save_json(os.path.join(ANI, cid + '.animation.json'), build(STYLES.get(cid, {})))
for j, (fid, builder) in enumerate(FORMS.items()):
    emit(fid, builder(), 200 + j)
print('models ok')
