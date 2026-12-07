# Usage: python3 tools/pack/scan_pack.py <instance folder> scan.json
# Scans Neo Create's mod jars and kubejs/ for the metals that may get molten versions.
# Writes molten_scan.json: candidate form items, their tags, recipes that make them, item models/textures.
import json, os, re, sys, zipfile

ROOT = sys.argv[1]
OUT = sys.argv[2]
KEYS = ['shadow_steel', 'refined_radiance', 'chorium', 'thorium', 'magnetic_alloy', 'klaxium',
        'manasteel', 'elementium', 'terrasteel', 'gaia_ingot', 'starmetal', 'deorum', 'obsidiansteel',
        'thaumium', '_void', 'void_', 'starshard',
        'inferium', 'prudentium', 'tertium', 'imperium', 'supremium', 'soulium', 'prosperity',
        'aureate', 'crimson_ingot', 'crimson_nugget', 'crystal_ingot', 'crystal_nugget', 'malachite', 'mazarine',
        'saffron', 'shadow_ingot', 'shadow_nugget',
        'ancient_metal', 'black_steel', 'cursium', 'enderite', 'ignitium', 'witherite',
        'ironwood', 'knightmetal', 'steeleaf', 'fiery_ingot', 'fiery_block', 'fiery_nugget',
        'cast_iron', 'industrial_iron', 'titanium', 'martian_steel', 'platinum']
FORM = re.compile(r'(^|_)(ingot|ingots|nugget|nuggets|block|sheet|plate|raw|crushed)(_|$)')
KEYRE = re.compile('|'.join(re.escape(k) for k in KEYS))

def is_candidate(item_path):
    return bool(KEYRE.search(item_path)) and bool(FORM.search(item_path))

items = {}      # id -> {jar, model}
tags = {}       # tag -> [(value, source)]
recipes = []    # (source, path, json)
textures = {}   # id -> texture ref
lang = {}

def walk_json(o):
    if isinstance(o, dict):
        for v in o.values():
            yield from walk_json(v)
    elif isinstance(o, list):
        for v in o:
            yield from walk_json(v)
    elif isinstance(o, str):
        yield o

def handle(name, data, src):
    parts = name.split('/')
    if len(parts) < 4:
        return
    top, ns = parts[0], parts[1]
    if top == 'assets' and parts[2] == 'models' and parts[3] == 'item' and name.endswith('.json'):
        iid = ns + ':' + '/'.join(parts[4:])[:-5]
        if is_candidate(iid.split(':')[1]):
            try:
                j = json.loads(data())
            except Exception:
                j = {}
            items.setdefault(iid, {'src': src})
            items[iid]['model'] = j
    elif top == 'assets' and parts[2] == 'lang' and parts[-1] == 'en_us.json':
        try:
            j = json.loads(data())
        except Exception:
            return
        for k, v in j.items():
            if isinstance(v, str) and (k.startswith('item.') or k.startswith('block.')) and KEYRE.search(k):
                lang[k] = v
    elif top == 'data' and parts[2] in ('tags',) and len(parts) > 4 and parts[3] in ('item', 'items', 'block', 'blocks') and name.endswith('.json'):
        tag = ns + ':' + '/'.join(parts[4:])[:-5]
        kind = 'item' if parts[3].startswith('item') else 'block'
        try:
            j = json.loads(data())
        except Exception:
            return
        vals = []
        for v in j.get('values', []):
            vals.append(v['id'] if isinstance(v, dict) else v)
        rel = [v for v in vals if KEYRE.search(v)] if not KEYRE.search(tag) else vals
        if rel or KEYRE.search(tag):
            tags.setdefault(kind + ' ' + tag, []).append({'src': src, 'replace': j.get('replace', False), 'values': vals})
    elif top == 'data' and parts[2] in ('recipe', 'recipes') and name.endswith('.json'):
        raw = data()
        try:
            s = raw.decode('utf-8', 'replace')
        except Exception:
            return
        if not KEYRE.search(s):
            return
        try:
            j = json.loads(s)
        except Exception:
            return
        # keep recipes whose output side mentions a candidate form item
        outs = []
        for key in ('result', 'results', 'output', 'outputs'):
            if key in j:
                outs += [x for x in walk_json(j[key])]
        if any(KEYRE.search(o) and FORM.search(o.split(':')[-1]) for o in outs) or any(
                KEYRE.search(x) and FORM.search(x.split(':')[-1]) for x in walk_json(j.get('ingredients', j.get('ingredient', j.get('key', {}))))):
            recipes.append({'src': src, 'id': ns + ':' + '/'.join(parts[3:])[:-5], 'json': j})

mods = os.path.join(ROOT, 'mods')
for jar in sorted(os.listdir(mods)):
    if not jar.endswith('.jar'):
        continue
    try:
        z = zipfile.ZipFile(os.path.join(mods, jar))
    except Exception as e:
        print('skip', jar, e)
        continue
    for n in z.namelist():
        if n.endswith('/'):
            continue
        handle(n, lambda n=n: z.read(n), jar)
        if n.startswith('META-INF/jarjar/') and n.endswith('.jar'):
            import io
            try:
                zz = zipfile.ZipFile(io.BytesIO(z.read(n)))
                for m in zz.namelist():
                    if not m.endswith('/'):
                        handle(m, lambda m=m: zz.read(m), jar + '!' + n.split('/')[-1])
            except Exception:
                pass

kjs = os.path.join(ROOT, 'kubejs')
for base, dirs, files in os.walk(kjs):
    for f in files:
        p = os.path.join(base, f)
        rel = os.path.relpath(p, kjs).replace(os.sep, '/')
        if rel.startswith(('data/', 'assets/')):
            handle(rel, lambda p=p: open(p, 'rb').read(), 'kubejs')

scripts = {}
for sub in ('server_scripts', 'startup_scripts'):
    d = os.path.join(kjs, sub)
    for base, dirs, files in os.walk(d):
        for f in files:
            if f.endswith('.js'):
                s = open(os.path.join(base, f), encoding='utf-8', errors='replace').read()
                hits = sorted(set(m.group(0) for m in re.finditer(r'[a-z0-9_]+:[a-z0-9_/]+', s) if KEYRE.search(m.group(0))))
                if hits:
                    scripts[sub + '/' + f] = hits

json.dump({'items': items, 'tags': tags, 'recipes': recipes, 'lang': lang, 'scripts': scripts}, open(OUT, 'w'), indent=0)
print('items', len(items), 'tags', len(tags), 'recipes', len(recipes), 'scripts', len(scripts))
