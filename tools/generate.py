#!/usr/bin/env python3
"""Writes the mod's generated resources from src/main/resources/molten_metals.json.

Run from the repository root after changing the metal list:  python3 tools/generate.py
It rewrites (and deletes stale files in) these folders, so don't edit them by hand:
  assets/mintmachine_molten/{lang,blockstates,models}
  data/mintmachine_molten/recipe
  data/createmetallurgy/tags/fluid/molten_material.json

Recipe numbers follow Create: Metallurgy 1.0.3's own iron and tungsten recipes:
  melting       ingot / plate 90 mB, nugget 10, raw ore and crushed ore 90 + 45 mB slag
  bulk_melting  block 810 mB, raw ore block 810 + 405 mB slag; minHeatRequirement = temperature // 200
  casting       table: ingot 90 (60 ticks), nugget 10 (6), plate 90 (60); basin: block 810 (480)
Every recipe needs Metallurgy and the item it melts or makes, so a metal's recipes only load with its mod.
"""
import json
import os
import shutil

MOD = 'mintmachine_molten'
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
SLAG = 'createmetallurgy:molten_slag'
MELT = {  # form: (recipe type, amount, slag, processing time)
    'ingot': ('melting', 90, 0, 40),
    'nugget': ('melting', 10, 0, 4),
    'plate': ('melting', 90, 0, 40),
    'raw': ('melting', 90, 45, 40),
    'crushed': ('melting', 90, 45, 48),
    'block': ('bulk_melting', 810, 0, 224),
    'raw_block': ('bulk_melting', 810, 405, 224),
}
CAST = {  # form: (recipe type, amount, mould, processing time)
    'ingot': ('casting_in_table', 90, 'createmetallurgy:graphite_ingot_mold', 60),
    'nugget': ('casting_in_table', 10, 'createmetallurgy:graphite_nugget_mold', 6),
    'plate': ('casting_in_table', 90, 'createmetallurgy:graphite_plate_mold', 60),
    'block': ('casting_in_basin', 810, None, 480),
}
LOADED = {'type': 'neoforge:mod_loaded', 'modid': 'createmetallurgy'}


def exists(item):
    return {'type': 'neoforge:item_exists', 'item': item}


def write(rel, data):
    path = os.path.join(ROOT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', newline='\n', encoding='utf-8') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')


def fresh(rel):
    path = os.path.join(ROOT, rel)
    if os.path.isdir(path):
        shutil.rmtree(path)


def main():
    metals = json.load(open(os.path.join(ROOT, 'molten_metals.json'), encoding='utf-8'))['metals']
    for rel in ('assets/%s/lang' % MOD, 'assets/%s/blockstates' % MOD, 'assets/%s/models' % MOD, 'data/%s/recipe' % MOD):
        fresh(rel)

    lang = {'itemGroup.%s' % MOD: 'Molten Metals'}
    tag = []
    recipes = 0
    write('assets/%s/models/block/molten_metal.json' % MOD, {'textures': {'particle': '%s:block/molten_still' % MOD}})
    for m in metals:
        fluid = 'molten_' + m['id']
        full = '%s:%s' % (MOD, fluid)
        lang['fluid_type.%s.%s' % (MOD, fluid)] = m['name']
        lang['block.%s.%s' % (MOD, fluid)] = m['name']
        lang['item.%s.%s_bucket' % (MOD, fluid)] = m['name'] + ' Bucket'
        write('assets/%s/blockstates/%s.json' % (MOD, fluid), {'variants': {'': {'model': '%s:block/molten_metal' % MOD}}})
        # Metallurgy's bucket picture; layer1 (the metal) takes the metal's tint, see MoltenClient
        write('assets/%s/models/item/%s_bucket.json' % (MOD, fluid),
              {'parent': 'minecraft:item/generated',
               'textures': {'layer0': '%s:item/molten_bucket' % MOD, 'layer1': '%s:item/molten_bucket_fluid' % MOD}})
        tag += [{'id': '%s:flowing_%s' % (MOD, fluid), 'required': False}, {'id': full, 'required': False}]

        heat = m['heat']
        bulk_heat = m['temperature'] // 200
        for form, items in m['melt'].items():
            kind, amount, slag, time = MELT[form]
            for item in items:
                name = form if len(items) == 1 else '%s_%s' % (form, item.split(':')[0])
                results = [{'amount': amount, 'id': full}]
                if slag:
                    results.append({'amount': slag, 'id': SLAG})
                recipe = {'neoforge:conditions': [LOADED, exists(item)], 'type': 'createmetallurgy:' + kind}
                if kind == 'melting':
                    recipe['heat_requirement'] = heat
                recipe['ingredients'] = [{'item': item}]
                if kind == 'bulk_melting':
                    recipe['minHeatRequirement'] = bulk_heat
                recipe['processing_time'] = time
                recipe['results'] = results
                write('data/%s/recipe/%s/%s/%s.json' % (MOD, kind, m['id'], name), recipe)
                recipes += 1
        for form, item in m['cast'].items():
            kind, amount, mould, time = CAST[form]
            ingredients = [{'type': 'neoforge:single', 'amount': amount, 'fluid': full}]
            if mould:
                ingredients.append({'item': mould})
            write('data/%s/recipe/%s/%s/%s.json' % (MOD, kind, m['id'], form), {
                'neoforge:conditions': [LOADED, exists(item)],
                'type': 'createmetallurgy:' + kind,
                'ingredients': ingredients,
                'processing_time': time,
                'result': {'item': {'count': 1, 'id': item}}})
            recipes += 1

    write('assets/%s/lang/en_us.json' % MOD, dict(sorted(lang.items())))
    # Metallurgy's molten_material tag: ladles show their molten particles, and metal left on a casting table
    # with no matching mould turns into slag, as for Metallurgy's own fluids.
    write('data/createmetallurgy/tags/fluid/molten_material.json', {'replace': False, 'values': tag})
    print('%d metals, %d recipes' % (len(metals), recipes))


if __name__ == '__main__':
    main()
