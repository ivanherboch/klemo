"""Passe les rendus en WebP dans l'application. Pour Léo, chaque calque est rogné ; sa place, dans le repère de 240, s'écrit dans LeoDrawing.kt."""
import glob, os, sys
import numpy as np
from PIL import Image, ImageFilter
out, res = sys.argv[1], sys.argv[2]
names = {'queue': 'TAIL', 'corps': 'BODY', 'corps_fete': 'BODY_CHEERING', 'corps_pyjama': 'BODY_PYJAMAS', 'bottes': 'BOOTS', 'tete': 'HEAD', 'tete_paupieres': 'HEAD_EYELIDS', 'yeux': 'EYES', 'yeux_rient': 'EYES_LAUGHING', 'yeux_dorment': 'EYES_ASLEEP', 'sourire': 'SMILE',
         # musicien.py
         'corps_seul': 'BODY_ALONE', 'bras_gauche': 'LEFT_ARM', 'ecoute': 'LISTENING_ARM', 'trompette': 'TRUMPET', 'flute': 'FLUTE', 'tambour': 'DRUM', 'baguette_g': 'LEFT_STICK',
         'baguette_d': 'RIGHT_STICK', 'clochette': 'BELL', 'maraca_g': 'LEFT_MARACA', 'maraca_d': 'RIGHT_MARACA', 'bloc': 'WOOD_BLOCK', 'maillet': 'MALLET', 'patte': 'PAW', 'patte_craie': 'CHALK_PAW'}
total = 0
def save(im, name, q):
    global total
    p = f'{res}/{name}.webp'
    im.save(p, quality=q, alpha_quality=92, method=6)
    total += os.path.getsize(p)
def smooth(im):
    """Le débruiteur du rendu ne touche pas à la transparence : on lisse le grain des bords flous, là où le paysage touche le ciel."""
    grey = lambda a: Image.fromarray(np.clip(a * 255, 0, 255).astype('uint8'))
    blur = lambda a, r: np.asarray(grey(a).filter(ImageFilter.GaussianBlur(r))) / 255
    data = np.asarray(im) / 255
    rgb, a = data[..., :3], data[..., 3]
    solid = np.asarray(grey(a > 0.98).filter(ImageFilter.MinFilter(7))) / 255
    alpha = solid + (1 - solid) * np.asarray(grey(a).filter(ImageFilter.MedianFilter(5)).filter(ImageFilter.GaussianBlur(1.6))) / 255
    # Sous un pixel presque transparent, la couleur ne vaut rien : on prend celle de ses voisins.
    around = np.stack([blur(rgb[..., i] * a, 2.5) for i in range(3)], -1) / np.maximum(blur(a, 2.5), 1e-3)[..., None]
    k = np.clip(a / 0.9, 0, 1)[..., None]
    return Image.fromarray((np.clip(np.dstack([rgb * k + around * (1 - k), alpha]), 0, 1) * 255).astype('uint8'))
for n, k in names.items():
    p = f'{out}/leo/{n}.png'
    if not os.path.exists(p):
        continue
    im = Image.open(p).convert('RGBA')
    x0, y0, x1, y1 = im.getchannel('A').point(lambda a: 255 if a > 3 else 0).getbbox()
    x0, y0, x1, y1 = max(x0 - 2, 0), max(y0 - 2, 0), min(x1 + 2, im.width), min(y1 + 2, im.height)
    save(im.crop((x0, y0, x1, y1)), 'leo_' + n, 90)
    u = 240 / im.width
    print(f'    {k}(R.drawable.leo_{n}, {x0 * u:.2f}f, {y0 * u:.2f}f, {(x1 - x0) * u:.2f}f, {(y1 - y0) * u:.2f}f),')
for p in sorted(glob.glob(f'{out}/ciel/*.png')):
    save(Image.open(p).convert('RGBA'), 'ciel_' + os.path.basename(p)[:-4], 90)
for p in sorted(glob.glob(f'{out}/cartes/*.png')):
    save(Image.open(p).convert('RGBA'), 'carte_' + os.path.basename(p)[:-4], 90)
for p in sorted(glob.glob(f'{out}/decor/*.png')):
    save(smooth(Image.open(p).convert('RGBA')), 'decor_' + os.path.basename(p)[:-4], 84)
print(round(total / 1024), 'Ko')
