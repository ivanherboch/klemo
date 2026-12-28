"""Les objets des exercices : chacun est une petite fonction qui le modèle. Usage : objets.py dossier taille échantillons [noms…]"""
import importlib, os, sys, traceback
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from etabli import *
from PIL import Image, ImageDraw, ImageFilter

OBJECTS = {}


def drawing(**view):
    """Range une fonction parmi les objets. `floor=False` : il ne touche pas le sol, donc pas d'ombre."""
    def keep(f):
        OBJECTS[f.__name__] = (f, view)
        return f
    return keep


def finish(path, shade, size, halo=None, sky=None):
    """Ajoute l'ombre au sol et ramène l'image à sa taille."""
    im = Image.open(path).convert('RGBA')
    if shade:
        under = Image.new('L', im.size, 0)
        for hull in shade:
            mid = hull.mean(0)
            ImageDraw.Draw(under).polygon([(x, y + size * 0.012) for x, y in mid + (hull - mid) * 1.05], fill=66)
        under = under.filter(ImageFilter.GaussianBlur(size * 0.016))
        ink = Image.new('RGBA', im.size, (35, 42, 77, 0))
        ink.putalpha(under)
        im = Image.alpha_composite(ink, im)
    if halo:
        # Une lueur douce derrière ce qui éclaire : (x, y, rayon, couleur), en parts de l'image.
        x, y, r, c = halo
        yy, xx = np.mgrid[0:size, 0:size] / size
        a = np.clip(1 - np.hypot(xx - x, yy - y) / r, 0, 1) ** 1.3 * 0.85
        back = np.dstack([np.full((size, size), int(c[i:i + 2], 16)) for i in (0, 2, 4)] + [a * 255]).astype('uint8')
        im = Image.alpha_composite(Image.fromarray(back), im)
    if sky:
        # Une petite scène : un ciel derrière, et les coins arrondis comme une vignette.
        k = np.linspace(0, 1, size)[:, None, None]
        a, b = (np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)]) for c in sky)
        back = np.broadcast_to(a + (b - a) * np.clip(k * 1.3, 0, 1), (size, size, 3)).astype('uint8')
        im = Image.alpha_composite(Image.fromarray(back).convert('RGBA'), im)
        mask = Image.new('L', (size * 4, size * 4), 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, size * 4 - 1, size * 4 - 1), size * 0.44, fill=255)
        im.putalpha(mask.resize((size, size), Image.LANCZOS))
    im.save(path)


def main():
    for n in ('outils', 'choses', 'nature', 'betes', 'gens', 'ville', 'ecrits', 'bruits', 'suites', 'paysages', 'humeurs', 'rangements', 'portraits', 'chambre', 'mots', 'longueurs'):
        if os.path.exists(os.path.join(os.path.dirname(os.path.abspath(__file__)), f'objets_{n}.py')):
            importlib.import_module(f'objets_{n}')
    if sys.argv[1] == '--noms':
        print(*OBJECTS, sep='\n')
        return
    out, size, samples, names = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), sys.argv[4:]
    os.makedirs(out, exist_ok=True)
    for name in names or list(OBJECTS):
        try:
            one(out, name, size, samples)
            print(name, flush=True)
        except Exception:
            print('RATÉ', name, traceback.format_exc(limit=-3), flush=True)


def smooth(path):
    """Lisse le grain du verre, que le débruiteur laisse dans la transparence, sans toucher aux contours."""
    from skimage.restoration import denoise_bilateral
    a = np.array(Image.open(path).convert('RGBA')) / 255
    a[..., :3] *= a[..., 3:]
    a = denoise_bilateral(a, win_size=9, sigma_color=0.07, sigma_spatial=2.5, channel_axis=-1)
    a[..., :3] /= np.maximum(a[..., 3:], 1e-4)
    Image.fromarray((np.clip(a, 0, 1) * 255).round().astype('uint8')).save(path)


def one(out, name, size, samples):
    make, view = OBJECTS[name]
    view = dict(view)
    floor, halo, sky, band = view.pop('floor', True), view.pop('halo', None), view.pop('sky', None), view.pop('band', None)
    scene(size, size, samples)
    bpy.context.scene.render.threads = int(os.environ.get('FILS', 4))
    MATS.clear(), TOOLS.clear(), MARKS.clear()
    make()
    shade = shoot(f'{out}/{name}.png', size, samples, **{'margin': 0.05, **view})
    if view.get('fine'):
        smooth(f'{out}/{name}.png')
    finish(f'{out}/{name}.png', shade if floor else None, size, halo, sky)
    if band:
        # Un objet tout en largeur : on ne garde que ses lignes, du haut au bas, en parts de la hauteur.
        im = Image.open(f'{out}/{name}.png')
        im.crop((0, round(band[0] * size), size, round(band[1] * size))).save(f'{out}/{name}.png')


if __name__ == '__main__':
    sys.modules['objets'] = sys.modules['__main__']
    main()
