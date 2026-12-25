"""Une planche des objets rendus : planche_objets.py dossier sortie.png côté colonnes [noms…]"""
import glob, os, sys
from PIL import Image, ImageDraw
d, out, side, cols = sys.argv[1], sys.argv[2], int(sys.argv[3]), int(sys.argv[4])
names = [n for n in sys.argv[5:] if os.path.exists(f'{d}/{n}.png')] or sorted(os.path.basename(p)[:-4] for p in glob.glob(d + '/*.png'))
rows = (len(names) + cols - 1) // cols
o = Image.new('RGB', (cols * (side + 12), rows * (side + 26)), 'white')
for i, n in enumerate(names):
    im = Image.open(f'{d}/{n}.png').convert('RGBA').resize((side, side), Image.LANCZOS)
    x, y = i % cols * (side + 12), i // cols * (side + 26)
    o.paste(im, (x, y), im)
    ImageDraw.Draw(o).text((x + 4, y + side + 6), n, fill='#888')
o.save(out); print(o.size)
