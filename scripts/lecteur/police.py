"""Accorde la police cursive aux hauteurs apprises en classe : les « d » et les « t » montent à deux interlignes, et le « o » finit par sa petite boucle.

    python police.py PlaywriteFRTrad.ttf playwrite_fr_trad.ttf

Playwrite France Traditionnelle (Google Fonts, licence OFL 1.1, sans nom réservé) fait monter le « d » à trois interlignes et le « t » à un et demi.
Le programme et les livrets du CP demandent trois interlignes pour les boucles (b, f, h, k, l) et deux pour les lettres droites (d, t).
Le « o » à petite boucle existe déjà dans la police (jeu stylistique ss07) : il devient celui de départ.
"""
import sys
from fontTools.ttLib import TTFont

INTERLINE = 457                     # la hauteur d'un « a », au milieu du trait
TOP = 2 * INTERLINE + 27 + 40       # deux interlignes au-dessus de la ligne, plus la moitié d'un trait
font = TTFont(sys.argv[1]); glyphs = font['glyf']; order = font.getGlyphOrder()

def raise_to_top(name, above):
    """Déplace le haut de la jambe, et lui seul : le ventre et la barre ne bougent pas."""
    glyph = glyphs[name]
    if glyph.isComposite() or glyph.numberOfContours <= 0: return
    c = glyph.coordinates; ys = [y for _, y in c]; top = max(ys)
    if top <= above: return
    for i, (x, y) in enumerate(c):
        if y > above: c[i] = (x, y + TOP - top)
    glyph.recalcBounds(glyphs)

for name in order:
    base = name.split('.')[0]
    if base == 'd': raise_to_top(name, 700)
    if base == 't': raise_to_top(name, 560)
for name in order:                  # les lettres composées reprennent les nouvelles hauteurs
    if glyphs[name].isComposite(): glyphs[name].recalcBounds(glyphs)
for table in font['cmap'].tables:
    for code, name in table.cmap.items():
        if name.startswith('o') and name.endswith('.mod') and name[:-4] + '.mlp' in order: table.cmap[code] = name[:-4] + '.mlp'
font.save(sys.argv[2])
