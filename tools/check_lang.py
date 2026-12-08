"""Checks that every literal translation key used in Java code exists in en_us and ru_ru."""
import re, json, os, glob, sys
root = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
en = json.load(open(os.path.join(root, 'src/main/resources/assets/animegacha/lang/en_us.json'), encoding='utf-8'))
ru = json.load(open(os.path.join(root, 'src/main/resources/assets/animegacha/lang/ru_ru.json'), encoding='utf-8'))
missing = set()
for f in glob.glob(os.path.join(root, 'src/main/java/**/*.java'), recursive=True):
    src = open(f, encoding='utf-8').read()
    for m in re.finditer(r'Lang\.tr\("([a-z0-9_.]+)"\s*([+,)])', src):
        key, nxt = m.group(1), m.group(2)
        full = 'animegacha.' + key
        if nxt == '+':
            if not any(k.startswith(full) for k in en): missing.add(full + '*')
        elif full not in en: missing.add(full)
    for m in re.finditer(r'translatable\("([a-z0-9_.]+)"\s*([+,)])', src):
        key, nxt = m.group(1), m.group(2)
        if nxt == '+':
            if not any(k.startswith(key) for k in en): missing.add(key + '*')
        elif key not in en: missing.add(key)
    for m in re.finditer(r'new KeyMapping\("([a-z0-9_.]+)",', src):
        if m.group(1) not in en: missing.add(m.group(1))
only_en = set(en) - set(ru)
print('missing:', sorted(missing))
print('en without ru:', sorted(only_en))
# printf arg sanity: same number of %s in en and ru
bad = [k for k in en if k in ru and len(re.findall(r'%(\d\$)?s', en[k])) != len(re.findall(r'%(\d\$)?s', ru[k]))]
print('arg mismatch:', bad)
sys.exit(1 if missing or only_en or bad else 0)
