#!/usr/bin/env python3
"""Makes the shared grey molten texture from Create: Metallurgy's molten steel (Metallurgy is MIT licensed).

    python3 tools/make_texture.py path/to/createmetallurgy-1.0.3-1.21.1.jar

Brightness is stretched so the median pixel is 200 of 255; each metal's tint (molten_metals.json) multiplies it.
Writes src/main/resources/assets/mintmachine_molten/textures/block/molten_{still,flow}.png and their .mcmeta.
"""
import io, os, statistics, sys, zipfile
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources',
                   'assets', 'mintmachine_molten', 'textures', 'block')
MEDIAN = 200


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


if __name__ == '__main__':
    main(sys.argv[1])
