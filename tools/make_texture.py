#!/usr/bin/env python3
"""Makes the shared grey molten textures from Create: Metallurgy's molten steel (Metallurgy is MIT licensed).

    python3 tools/make_texture.py path/to/createmetallurgy-1.0.3-1.21.1.jar

Brightness is stretched so the median pixel is 200 of 255; each metal's tint (molten_metals.json) multiplies it.
Writes, under src/main/resources/assets/mintmachine_molten/textures:
  block/molten_{still,flow}.png and their .mcmeta   the fluid in the world and in tanks
  item/molten_bucket.png                            Metallurgy's bucket with the metal cut out
  item/molten_bucket_fluid.png                      just the metal (brimming over and dripping), grey
Metallurgy's buckets are all one picture with the metal in the same pixels, so the metal is found as the
pixels where its steel, iron, gold and copper buckets differ.
"""
import io, os, statistics, sys, zipfile
from PIL import Image

TEXTURES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources',
                        'assets', 'mintmachine_molten', 'textures')
OUT = os.path.join(TEXTURES, 'block')
MEDIAN = 200
BUCKET = 'assets/createmetallurgy/textures/item/molten_%s_bucket.png'


def lum(p):
    return 0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]


def main(jar):
    z = zipfile.ZipFile(jar)
    os.makedirs(OUT, exist_ok=True)
    for src, dst in (('still', 'molten_still'), ('flowing', 'molten_flow')):
        base = 'assets/createmetallurgy/textures/fluid/steel/%s.png' % src
        im = Image.open(io.BytesIO(z.read(base))).convert('RGB')
        lum = [0.299 * r + 0.587 * g + 0.114 * b for r, g, b in im.getdata()]
        k = MEDIAN / statistics.median(lum)
        out = Image.new('RGBA', im.size)
        out.putdata([(v, v, v, 255) for v in (min(255, round(x * k)) for x in lum)])
        out.save(os.path.join(OUT, dst + '.png'))
        with open(os.path.join(OUT, dst + '.png.mcmeta'), 'wb') as f:
            f.write(z.read(base + '.mcmeta'))
        print(dst, im.size)
    bucket(z)


def bucket(z):
    def load(metal):
        return Image.open(io.BytesIO(z.read(BUCKET % metal))).convert('RGBA')
    steel = load('steel')
    others = [load(m) for m in ('iron', 'gold', 'copper')]
    w, h = steel.size
    fluid = [(x, y) for y in range(h) for x in range(w)
             if any(o.getpixel((x, y)) != steel.getpixel((x, y)) for o in others)]
    k = MEDIAN / statistics.median(lum(steel.getpixel(xy)) for xy in fluid)
    base = steel.copy()
    metal = Image.new('RGBA', steel.size, (0, 0, 0, 0))
    for xy in fluid:
        v = min(255, round(lum(steel.getpixel(xy)) * k))
        metal.putpixel(xy, (v, v, v, 255))
        base.putpixel(xy, (0, 0, 0, 0))
    out = os.path.join(TEXTURES, 'item')
    os.makedirs(out, exist_ok=True)
    base.save(os.path.join(out, 'molten_bucket.png'))
    metal.save(os.path.join(out, 'molten_bucket_fluid.png'))
    print('molten_bucket', steel.size, len(fluid), 'metal pixels')


if __name__ == '__main__':
    main(sys.argv[1])
