# Usage: python3 tools/pack/check_ratios.py src/main/resources/molten_metals.json scan.json [--loss]
# scan.json comes from tools/pack/scan_pack.py run against a modpack instance folder.
# Flags any recipe in the pack scan that turns one metal's forms into more of that metal than went in,
# valued the way the melting recipes value them (ingot/plate 90, nugget 10, block 810, raw/crushed 90, raw block 810).
import json, sys
metals = json.load(open(sys.argv[1]))['metals']
scan = json.load(open(sys.argv[2]))
VAL = {'ingot': 90, 'nugget': 10, 'plate': 90, 'block': 810, 'raw': 90, 'crushed': 90, 'raw_block': 810}
value = {}
for m in metals:
    for form, items in m['melt'].items():
        for i in items:
            assert i not in value, ('item in two metals', i)
            value[i] = (m['id'], VAL[form])
def items_in(o, mult=1):
    # yields (item, count) from ingredient-ish json
    if isinstance(o, dict):
        if 'item' in o and isinstance(o['item'], str):
            yield o['item'], o.get('count', 1) * mult
        elif 'id' in o and isinstance(o['id'], str):
            yield o['id'], o.get('count', 1) * mult
        elif 'tag' in o:
            yield '#' + o['tag'], o.get('count', 1) * mult
        else:
            for k, v in o.items():
                if k not in ('neoforge:conditions',):
                    yield from items_in(v, mult)
    elif isinstance(o, list):
        for v in o:
            yield from items_in(v, mult)
# tags -> members (one level)
tagm = {}
for k, v in scan['tags'].items():
    if k.startswith('item '):
        tagm.setdefault(k[5:], set()).update(x for e in v for x in e['values'])
def resolve(i):
    if i.startswith('#'):
        ms = set()
        for x in tagm.get(i[1:], []):
            ms |= resolve(x) if x.startswith('#') else {x}
        return ms
    return {i}
flags = 0
for r in scan['recipes']:
    j = r['json']
    t = j.get('type', '')
    if t.endswith('crafting_shaped'):
        pat = ''.join(j.get('pattern', []))
        ins = []
        for ch in pat:
            if ch != ' ':
                ins += list(items_in(j['key'][ch]))
    else:
        src = {k: v for k, v in j.items() if k in ('ingredients', 'ingredient', 'input', 'inputs', 'first', 'second', 'base', 'addition')}
        ins = list(items_in(src))
    outs = list(items_in({k: v for k, v in j.items() if k in ('result', 'results', 'output', 'outputs')}))
    vin, vout = {}, {}
    for i, c in ins:
        for x in list(resolve(i))[:1]:
            if x in value:
                mid, v = value[x]; vin[mid] = vin.get(mid, 0) + v * c
    for i, c in outs:
        if i in value:
            mid, v = value[i]
            ch = 1.0
            vout[mid] = vout.get(mid, 0) + v * c
    for mid in vout:
        if mid in vin and vout[mid] > vin[mid]:
            flags += 1
            print('GAIN', mid, r['id'], t, 'in', vin[mid], 'out', vout[mid])
        if mid in vin and vout[mid] < vin[mid] and '--loss' in sys.argv:
            print('loss', mid, r['id'], t, 'in', vin[mid], 'out', vout[mid])
print('recipes checked', len(scan['recipes']), 'gains', flags)
