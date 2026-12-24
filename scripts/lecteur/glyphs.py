"""Transforme les lettres d'une police en traits : on amincit chaque lettre jusqu'à son squelette, puis on le suit comme un crayon."""
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from skimage.morphology import skeletonize
AROUND = [(-1, 0), (0, 1), (1, 0), (0, -1), (-1, 1), (1, 1), (1, -1), (-1, -1)]
def bone(font, sign, size=150):
    im = Image.new('L', (size*3, size*3)); ImageDraw.Draw(im).text((size, size*.6), sign, font=font, fill=255); return skeletonize(np.asarray(im) > 110)
def paths(on):
    """Les morceaux du squelette, d'un bout ou d'un croisement à l'autre."""
    pts = {tuple(p) for p in np.argwhere(on)}
    def near(p):
        n = [(p[0]+a, p[1]+b) for a, b in AROUND if (p[0]+a, p[1]+b) in pts]
        # en diagonale, seulement s'il n'y a pas de voisin droit commun
        return [q for q in n if q[0] == p[0] or q[1] == p[1] or not ((p[0], q[1]) in pts or (q[0], p[1]) in pts)]
    links = {p: near(p) for p in pts}; knots = {p for p in pts if len(links[p]) != 2}; seen = set(); out = []
    def walk(a, b):
        path = [a, b]; seen.add((a, b)); seen.add((b, a))
        while path[-1] not in knots:
            n = [q for q in links[path[-1]] if (path[-1], q) not in seen]
            if not n: break
            seen.add((path[-1], n[0])); seen.add((n[0], path[-1])); path.append(n[0])
        return path
    for a in sorted(knots):
        if not links[a]: out.append([a, a])
        for b in links[a]:
            if (a, b) not in seen: out.append(walk(a, b))
    for a in sorted(pts):
        for b in links[a]:
            if (a, b) not in seen: out.append(walk(a, b))
    return [np.array(p, float)[:, ::-1] for p in out]
def strokes(font, sign):
    """Un trait continue tout droit au croisement ; les barbes du squelette disparaissent."""
    parts = paths(bone(font, sign)); size = max(np.ptp(np.concatenate(parts), 0).max(), 1); long = lambda p: np.hypot(*np.diff(p, axis=0).T).sum()
    def tied(p, others): return [min(np.hypot(*(o[e]-p[s])) for o in others for e in (0, -1)) < 3 if others else False for s in (0, -1)]
    parts = [p for i, p in enumerate(parts) if long(p) > size*.09 or not any(tied(p, parts[:i]+parts[i+1:]))]
    def out(p, end):                                                                   # direction en sortant par ce bout
        q = p if end else p[::-1]; k = min(len(q)-1, 14); v = q[-1]-q[-1-k]; return v/max(np.hypot(*v), 1e-6)
    while True:
        best = None
        for i in range(len(parts)):
            for j in range(i+1, len(parts)):
                for a in (0, 1):
                    for b in (0, 1):
                        if np.hypot(*(parts[i][-a]-parts[j][-b])) < 4:
                            s = -out(parts[i], a) @ out(parts[j], b)
                            if s > .55 and (best is None or s > best[0]): best = (s, i, j, a, b)
        if not best: break
        _, i, j, a, b = best; p = parts[i] if a else parts[i][::-1]; q = parts[j][::-1] if b else parts[j]
        parts = [x for k, x in enumerate(parts) if k not in (i, j)] + [np.concatenate([p, q])]
    smooth = lambda p: p if len(p) < 9 else np.concatenate([p[:1], np.stack([np.convolve(p[:, k], np.ones(7)/7, 'valid') for k in (0, 1)], 1), p[-1:]])
    return [smooth(p) + (0 if len(p) > 1 else 0) for p in sorted(parts, key=lambda p: p[:, 0].min())]
def letters(path, signs, weight=400):
    f = ImageFont.truetype(str(path), 150)
    try: f.set_variation_by_axes([weight])
    except OSError: pass
    return {s: strokes(f, s) for s in signs}
