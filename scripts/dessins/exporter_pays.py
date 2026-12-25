"""Exporte les pays rendus par pays.py : exporter_pays.py dossier_rendu [dossier_des_images]. Écrit aussi la couleur du sol de chacun, à recopier dans Land.kt."""
import glob
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = sys.argv[2] if len(sys.argv) > 2 else os.path.join(HERE, '../../app/src/main/res/drawable-nodpi')
NEAR = (-2.3, 3.7)
MELT = (-0.7, -2.1)  # entre ces deux hauteurs, le sol devient uni
PALE = {'doux': 0.55}  # le pays gris est pâli : teinté par l'application, il reste ton sur ton au lieu de ternir

for path in sorted(glob.glob(f'{sys.argv[1]}/*.png')):
    name, plan = os.path.basename(path)[:-4].rsplit('_', 1)
    a = np.asarray(Image.open(path).convert('RGBA')).astype(float)
    a[..., :3] = 255 - (255 - a[..., :3]) * PALE.get(name, 1)
    # Les couleurs d'un bord transparent ne servent à rien : celles du dessin s'y prolongent, sans liseré sombre.
    if plan == 'pres':
        h = a.shape[0]
        z = NEAR[1] - (np.arange(h) + 0.5) / h * (NEAR[1] - NEAR[0])
        ground = np.round(a[z < -0.9][:, :, :3].reshape(-1, 3).mean(0))
        t = np.clip((MELT[0] - z) / (MELT[0] - MELT[1]), 0, 1)
        t = (t * t * (3 - 2 * t))[:, None, None]
        a[..., :3] = a[..., :3] * (1 - t) + ground * t
        a[z < MELT[0], :, 3] = 255
    out = f'{OUT}/pays_{name}' + ('' if plan == 'pres' else '_loin') + '.webp'
    Image.fromarray(np.clip(np.round(a), 0, 255).astype('uint8'), 'RGBA').save(out, quality=80, method=6, alpha_quality=80)
    if plan == 'pres':
        # Relue après compression : la couleur doit être exactement celle que prolonge l'application.
        b = np.asarray(Image.open(out).convert('RGB')).astype(float)
        print(name, '0xFF%02X%02X%02X' % tuple(int(round(v)) for v in b[-6:].reshape(-1, 3).mean(0)), end='  ')
    print(os.path.basename(out), os.path.getsize(out) // 1024, 'Ko')
