"""Writes the empty 5x5x5 GameTest template structure (gzipped NBT)."""
import gzip, os, struct

def s(name):
    b = name.encode('utf-8'); return struct.pack('>H', len(b)) + b

def tag_int(n, v): return b'\x03' + s(n) + struct.pack('>i', v)
def tag_str(n, v): return b'\x08' + s(n) + s(v)
def tag_list(n, typ, items): return b'\x09' + s(n) + bytes([typ]) + struct.pack('>i', len(items)) + b''.join(items)
def compound_payload(*tags): return b''.join(tags) + b'\x00'

blocks = []
for x in range(5):
    for y in range(1, 5):
        for z in range(5):
            blocks.append(compound_payload(tag_list('pos', 3, [struct.pack('>i', x), struct.pack('>i', y), struct.pack('>i', z)]), tag_int('state', 0)))
for x in range(5):
    for z in range(5):
        blocks.append(compound_payload(tag_list('pos', 3, [struct.pack('>i', x), struct.pack('>i', 0), struct.pack('>i', z)]), tag_int('state', 1)))
root = b'\x0a' + s('') + compound_payload(
    tag_int('DataVersion', 3465),
    tag_list('size', 3, [struct.pack('>i', 5)] * 3),
    tag_list('palette', 10, [compound_payload(tag_str('Name', 'minecraft:air')), compound_payload(tag_str('Name', 'minecraft:stone'))]),
    tag_list('blocks', 10, blocks),
    tag_list('entities', 10, []))
out = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'data', 'animegacha', 'structures', 'empty.nbt')
os.makedirs(os.path.dirname(out), exist_ok=True)
with gzip.open(out, 'wb') as f:
    f.write(root)
print('structure ok')
