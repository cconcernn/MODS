"""Regenerates all Anime Gacha data/lang JSON. Run: python3 tools/datagen/gen.py"""
import os, shutil, json, sys
sys.path.insert(0, os.path.dirname(__file__))
import common, abilities_chars, characters, characters_110, classes, misc, lang_ui

for sub in ('gacha_characters', 'gacha_abilities', 'gacha_banners', 'gacha_classes', 'gacha_quests'):
    shutil.rmtree(os.path.join(common.DATA, sub), ignore_errors=True)
abilities_chars.gen()
characters.gen()
characters_110.gen()
classes.gen()
misc.gen()
lang_ui.gen()
lang_dir = os.path.join(common.ASSETS, 'lang')
os.makedirs(lang_dir, exist_ok=True)
for name, table in (('en_us', common.EN), ('ru_ru', common.RU)):
    with open(os.path.join(lang_dir, name + '.json'), 'w', encoding='utf-8') as f:
        json.dump(dict(sorted(table.items())), f, ensure_ascii=False, indent=2)
        f.write('\n')
print('lang keys:', len(common.EN))
