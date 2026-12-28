"""Convertit les images rendues en WebP pour l'application : exporter_objets.py [dossier]."""
import os
import sys
from multiprocessing import Pool

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '../../app/src/main/res')
SOURCE = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, 'out/objets')


def soft_edges(im, width=0.045):
    """Une ombre ou une lueur qui déborde s'éteint avant le bord, au lieu d'y être coupée net. Une scène, ou une bande toute en largeur, garde son cadre."""
    if im.width != im.height:
        return im
    a = np.array(im)
    n = len(a)
    if (a[n // 2, [0, -1], 3] > 250).all():
        return im
    edge = np.clip((np.minimum(np.arange(n), np.arange(n)[::-1]) + 0.5) / (width * n), 0, 1)
    edge = edge * edge * (3 - 2 * edge)
    fade = np.minimum(edge[:, None], edge[None, :])
    # Ce qui est plein n'est pas une ombre.
    solid = np.clip((a[..., 3] / 255 - 0.75) / 0.2, 0, 1)
    a[..., 3] = (a[..., 3] * np.maximum(fade, solid)).round()
    return Image.fromarray(a)


def export(name):
    if name.startswith('avatar_'):
        # Un portrait remplit son médaillon : rien à adoucir, et il ne se voit jamais en grand.
        target = f'{RES}/drawable-nodpi/{name}.webp'
        Image.open(f'{SOURCE}/{name}.png').convert('RGBA').resize((256, 256), Image.LANCZOS).save(target, 'WEBP', quality=88, alpha_quality=92, method=6)
        return os.path.getsize(target)
    if name.startswith('mot_'):
        # L'image d'un mot : comme les photos, sur fond blanc et dans leur taille.
        target = f'{RES}/drawable-nodpi/pic_{name[4:]}.webp'
        im = soft_edges(Image.open(f'{SOURCE}/{name}.png').convert('RGBA'))
        Image.alpha_composite(Image.new('RGBA', im.size, 'white'), im).convert('RGB').resize((320, 320), Image.LANCZOS).save(target, 'WEBP', quality=88, method=6)
        return os.path.getsize(target)
    if name.startswith('longueur_'):
        # Une pièce que l'application met à la bonne longueur : rognée au plus juste, pour que ses bords soient ceux de l'image.
        target = f'{RES}/drawable-nodpi/{name}.webp'
        im = Image.open(f'{SOURCE}/{name}.png').convert('RGBA')
        im.crop(im.getchannel('A').point(lambda a: 255 * (a > 40)).getbbox()).save(target, 'WEBP', quality=86, alpha_quality=92, method=6)
        return os.path.getsize(target)
    target = f'{RES}/drawable-nodpi/dessin_{name}.webp'
    soft_edges(Image.open(f'{SOURCE}/{name}.png').convert('RGBA')).save(target, 'WEBP', quality=86, alpha_quality=92, method=6)
    return os.path.getsize(target)


if __name__ == '__main__':
    names = sorted(f[:-4] for f in os.listdir(SOURCE) if f.endswith('.png') and not f.startswith('icon_'))
    with Pool() as pool:
        sizes = pool.map(export, names)
    print(len(names), 'images,', round(sum(sizes) / 1e6, 2), 'Mo ; les plus lourdes :', sorted(zip(sizes, names))[-5:])
