#!/usr/bin/env python3
"""Prépare l'icône adaptative Klémo (renardeau Léo en 3D Pixar).

Source : art/klemo_logo_pixar.jpg (1024x1024, fond dégradé bleu ciel).
Sortie : app/src/main/res/drawable-nodpi/ic_launcher_foreground.webp (512x512).

Le renardeau est recentré et légèrement réduit pour tenir confortablement dans la
zone sûre circulaire (72dp / 108dp ≈ 66,7 %) des lanceurs Android (rond, squircle
One UI) et du masque circulaire SplashScreen, tout en conservant un fond bleu ciel
radial parfaitement continu sans couture.
"""

import math
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "art" / "klemo_logo_pixar.jpg"
OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi" / "ic_launcher_foreground.webp"

OUT_SIZE = 512
# Centre visuel du renardeau (oreilles, joues, pattes et queue) mesuré sur la source 1024x1024.
FOX_CENTER_X = 524
FOX_CENTER_Y = 538
# Échelle appliquée à la source pour garder une marge sûre autour des oreilles et de la queue.
SCALE = 0.86


def sample_outer_gradient(img: Image.Image) -> list[tuple[float, tuple[int, int, int]]]:
    """Échantillonne la moyenne des pixels de fond (diagonales propres) du milieu vers les coins."""
    w, h = img.size
    px = img.load()
    cx, cy = w / 2.0, h / 2.0
    max_d = math.hypot(cx, cy)
    # On part à partir de 38 % de la diagonale (zone garantie sans renardeau).
    stops = [0.38, 0.48, 0.58, 0.68, 0.78, 0.88, 1.0]
    samples: list[tuple[float, tuple[int, int, int]]] = []
    for f in stops:
        pts = [
            (int(cx - cx * f), int(cy - cy * f)),
            (int(cx + cx * f), int(cy - cy * f)),
            (int(cx - cx * f), int(cy + cy * f)),
            (int(cx + cx * f), int(cy + cy * f)),
        ]
        # On exclut le quadrant bas-droit uniquement s'il touche la queue (pas le cas >= 0.42).
        rs = [px[max(0, min(w - 1, x)), max(0, min(h - 1, y))][0] for x, y in pts]
        gs = [px[max(0, min(w - 1, x)), max(0, min(h - 1, y))][1] for x, y in pts]
        bs = [px[max(0, min(w - 1, x)), max(0, min(h - 1, y))][2] for x, y in pts]
        samples.append((f, (round(sum(rs) / len(rs)), round(sum(gs) / len(gs)), round(sum(bs) / len(bs)))))
    return samples


def lerp_color(
    stops: list[tuple[float, tuple[int, int, int]]], f: float
) -> tuple[int, int, int]:
    if f <= stops[0][0]:
        return stops[0][1]
    if f >= stops[-1][0]:
        return stops[-1][1]
    for (f0, c0), (f1, c1) in zip(stops, stops[1:]):
        if f0 <= f <= f1:
            t = (f - f0) / (f1 - f0)
            return (
                round(c0[0] + (c1[0] - c0[0]) * t),
                round(c0[1] + (c1[1] - c0[1]) * t),
                round(c0[2] + (c1[2] - c0[2]) * t),
            )
    return stops[-1][1]


def make_radial_bg(size: int, stops: list[tuple[float, tuple[int, int, int]]]) -> Image.Image:
    """Construit un fond bleu radial continu à la taille voulue."""
    img = Image.new("RGB", (size, size))
    px = img.load()
    cx = (size - 1) / 2.0
    cy = (size - 1) / 2.0
    max_d = math.hypot(cx, cy)
    # On adapte le facteur radial à l'échelle pour prolonger la courbe du dégradé d'origine.
    for y in range(size):
        dy = y - cy
        for x in range(size):
            d = math.hypot(x - cx, dy) / max_d
            px[x, y] = lerp_color(stops, min(1.0, d / SCALE))
    return img


def main() -> None:
    if not SRC.exists():
        raise FileNotFoundError(f"Source introuvable : {SRC}")

    src = Image.open(SRC).convert("RGB")
    stops = sample_outer_gradient(src)
    print("Dégradé échantillonné :")
    for f, (r, g, b) in stops:
        print(f"  r={f:.2f} -> #{r:02X}{g:02X}{b:02X}")

    bg = make_radial_bg(OUT_SIZE, stops)

    # Recadrage carré centré sur le renardeau (on décale la tuile pour aligner le centre visuel).
    tile_size = round(OUT_SIZE * SCALE)
    src_scaled = src.resize((tile_size, tile_size), Image.Resampling.LANCZOS)

    dx = round((src.width / 2.0 - FOX_CENTER_X) * (tile_size / src.width))
    dy = round((src.height / 2.0 - FOX_CENTER_Y) * (tile_size / src.height))
    paste_x = (OUT_SIZE - tile_size) // 2 + dx
    paste_y = (OUT_SIZE - tile_size) // 2 + dy

    # Masque circulaire doux pour fondre les bords de la tuile sans aucune couture visible.
    mask = Image.new("L", (tile_size, tile_size), 0)
    mx = (tile_size - 1) / 2.0
    my = (tile_size - 1) / 2.0
    mpx = mask.load()
    r_inner = tile_size * 0.40
    r_outer = tile_size * 0.49
    for y in range(tile_size):
        oy = y - my
        for x in range(tile_size):
            d = math.hypot(x - mx, oy)
            if d <= r_inner:
                mpx[x, y] = 255
            elif d >= r_outer:
                mpx[x, y] = 0
            else:
                t = (d - r_inner) / (r_outer - r_inner)
                # Lissage cosinus pour une transition imperceptible.
                mpx[x, y] = round(255 * 0.5 * (1.0 + math.cos(math.pi * t)))

    bg.paste(src_scaled, (paste_x, paste_y), mask)

    OUT.parent.mkdir(parents=True, exist_ok=True)
    bg.save(OUT, format="WEBP", quality=95, method=6)
    print(f"Icône écrite : {OUT} ({OUT.stat().st_size} octets)")

    # Vérification rapide : couleur des coins vs ic_launcher_background.xml
    corners = [bg.getpixel((0, 0)), bg.getpixel((OUT_SIZE - 1, 0)), bg.getpixel((0, OUT_SIZE - 1)), bg.getpixel((OUT_SIZE - 1, OUT_SIZE - 1))]
    print("Coins sortie :", [f"#{r:02X}{g:02X}{b:02X}" for r, g, b in corners])


if __name__ == "__main__":
    main()
