"""Regenerates the server-config tables in docs/CONFIG.md from a freshly generated animegacha-server.toml.
Usage: python3 tools/docgen/config_md.py <path to animegacha-server.toml>"""
import re, sys, os

TITLES = {'general': 'Общие', 'player_level': 'Уровень и опыт игрока', 'anti_farm': 'Защита от ферм', 'attributes': 'Бонусы к атрибутам',
          'resources': 'Мана и выносливость', 'gacha': 'Гача', 'crystals': 'Доход кристаллов', 'companions': 'Компаньоны',
          'progression': 'Ранги, стадии, вместимость отряда (1.1.0)', 'bond': 'Связь', 'abilities': 'Способности'}


def parse(path):
    sections, cur, comments, rng = [], None, [], None
    for raw in open(path, encoding='utf-8'):
        line = raw.strip()
        if not line:
            comments, rng = [], None
            continue
        m = re.match(r'^\[(\w+)\]$', line)
        if m:
            cur = (m.group(1), [])
            sections.append(cur)
            comments, rng = [], None
            continue
        if line.startswith('#'):
            t = line[1:].strip()
            r = re.match(r'Range: (.+) ~ (.+)', t)
            if r:
                rng = f'{r.group(1)} … {r.group(2)}'
            elif not t.startswith('Allowed Values'):
                comments.append(t)
            else:
                rng = t.replace('Allowed Values: ', '')
            continue
        k = re.match(r'^(\w+)\s*=\s*(.+)$', line)
        if k and cur:
            val = k.group(2)
            kind = rng or ('true/false' if val in ('true', 'false') else ('список' if val.startswith('[') else ''))
            cur[1].append((k.group(1), val.strip('"'), kind, ' '.join(comments)))
            comments, rng = [], None
    return sections


def main():
    toml = sys.argv[1]
    doc = os.path.join(os.path.dirname(__file__), '..', '..', 'docs', 'CONFIG.md')
    text = open(doc, encoding='utf-8').read()
    start = text.index('## [general]')
    end = text.index('## Клиентский конфиг')
    out = []
    for name, rows in parse(toml):
        out.append(f'## [{name}] — {TITLES.get(name, name)}\n')
        out.append('| Параметр | По умолчанию | Диапазон | Описание |\n|---|---|---|---|')
        for k, v, kind, c in rows:
            out.append(f'| `{k}` | `{v}` | {kind} | {c.replace("|", "/")} |')
        out.append('')
    open(doc, 'w', encoding='utf-8').write(text[:start] + '\n'.join(out) + '\n' + text[end:])


main()
