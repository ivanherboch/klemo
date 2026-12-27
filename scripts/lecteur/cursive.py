"""Vérifie les gestes de la cursive (CursiveStrokes.kt) : chaque point du geste tombe dans la lettre de la police de l'école, et le geste passe partout.

    python cursive.py ../../app/src/main image.png
"""
import re, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy.ndimage import distance_transform_edt
from skimage.morphology import skeletonize

main, out = Path(sys.argv[1]), sys.argv[2]
code = (main / 'java/com/ivanherboch/klemo/content/CursiveStrokes.kt').read_text()
parts = dict(re.findall(r'const val (\w+) = "([^"]+)"', code))
paths = {k: re.sub(r'\$(\w+)', lambda m: parts[m[1]], v) for k, v in re.findall(r"'(.)' to \"([^\"]+)\"", code)}
base = re.search(r'fun accented.*?= "(.+?) ; \$accent"', code)[1]
paths |= {k: f'{base} ; {v}' for k, v in re.findall(r"'(.)' to accented\(\"([^\"]+)\"\)", code)}

def smooth(p):
    at = lambda i: p[min(max(i, 0), len(p) - 1)]; q = [p[0]]
    for i in range(len(p) - 1):
        a, b, c, d = at(i - 1), at(i), at(i + 1), at(i + 2)
        q += [.5 * (2*b + (c-a)*t + (2*a-5*b+4*c-d)*t*t + (3*b-a-3*c+d)*t**3) for t in np.arange(1, 13) / 12]
    return np.array(q)

font = ImageFont.truetype(str(main / 'res/font/playwrite_fr_trad.ttf'), 300)
sheet = Image.new('RGB', (10 * 330, 3 * 730), 'white'); bad = 0
for i, (letter, path) in enumerate(paths.items()):
    im = Image.new('L', (700, 900)); ImageDraw.Draw(im).text((200, 560), letter, font=font, fill=255, anchor='ls'); ink = np.asarray(im) > 110
    a = np.full(ink.shape + (3,), 255, np.uint8); a[ink] = (205, 215, 238); view = Image.fromarray(a); d = ImageDraw.Draw(view)
    strokes = [np.concatenate([smooth(np.array([[float(n) for n in q.split(',')] for q in c.split()])) for c in s.split(' / ')]) for s in path.split(' ; ')]
    every = np.concatenate(strokes); away = distance_transform_edt(~ink)[every[:, 1].round().astype(int), every[:, 0].round().astype(int)].max()
    bone = np.argwhere(skeletonize(ink))[:, ::-1]; missed = np.array([np.hypot(*(every - p).T).min() for p in bone]).max()
    for n, s in enumerate(strokes):
        for k in range(len(s) - 1): d.line((*s[k], *s[k + 1]), fill=(int(255 * k / len(s)), 60, int(255 - 255 * k / len(s))), width=5)
        d.ellipse((s[0][0] - 9, s[0][1] - 9, s[0][0] + 9, s[0][1] + 9), fill=(240, 122, 36))
    wrong = away > 3 or missed > 21; bad += wrong; print(letter, f'hors de la lettre {away:.0f}, oublié {missed:.0f}', '<- à revoir' if wrong else '')
    sheet.paste(view.crop((150, 110, 480, 840)), (i % 10 * 330, i // 10 * 730))
sheet.resize((1650, 1095)).save(out); sys.exit(int(bad > 0))
