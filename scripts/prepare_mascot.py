#!/usr/bin/env python3
"""Détoure la mascotte Léo le renardeau (fond blanc uni -> transparent) en WebP 384x384."""
from pathlib import Path
from collections import deque
from PIL import Image, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "art" / "leo_reference.jpg"
OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi" / "leo_mascot.webp"

def main() -> None:
    im = Image.open(SRC).convert("RGBA")
    w, h = im.size
    px = im.load()

    # Remplissage par propagation depuis les 4 bords sur tout pixel quasi-blanc.
    visited = bytearray(w * h)
    bg = bytearray(w * h)
    q: deque[tuple[int, int]] = deque()

    def is_white(r: int, g: int, b: int) -> bool:
        return r >= 238 and g >= 238 and b >= 238 and (max(r, g, b) - min(r, g, b)) <= 18

    for x in range(w):
        for y in (0, h - 1):
            idx = y * w + x
            if not visited[idx]:
                visited[idx] = 1
                q.append((x, y))
    for y in range(h):
        for x in (0, w - 1):
            idx = y * w + x
            if not visited[idx]:
                visited[idx] = 1
                q.append((x, y))

    while q:
        x, y = q.popleft()
        r, g, b, _ = px[x, y]
        if not is_white(r, g, b):
            continue
        bg[y * w + x] = 1
        if x > 0 and not visited[y * w + (x - 1)]:
            visited[y * w + (x - 1)] = 1
            q.append((x - 1, y))
        if x + 1 < w and not visited[y * w + (x + 1)]:
            visited[y * w + (x + 1)] = 1
            q.append((x + 1, y))
        if y > 0 and not visited[(y - 1) * w + x]:
            visited[(y - 1) * w + x] = 1
            q.append((x, y - 1))
        if y + 1 < h and not visited[(y + 1) * w + x]:
            visited[(y + 1) * w + x] = 1
            q.append((x, y + 1))

    # Construire le masque alpha avec un léger adoucissement des pixels de bordure clairs.
    alpha = Image.new("L", (w, h), 255)
    apx = alpha.load()
    for y in range(h):
        row = y * w
        for x in range(w):
            if bg[row + x]:
                apx[x, y] = 0

    # Retirer aussi le liseré blanc anti-aliasé autour du contour.
    for y in range(1, h - 1):
        for x in range(1, w - 1):
            if bg[y * w + x]:
                continue
            near_bg = (
                bg[(y - 1) * w + x] or bg[(y + 1) * w + x]
                or bg[y * w + (x - 1)] or bg[y * w + (x + 1)]
            )
            if near_bg:
                r, g, b, _ = px[x, y]
                lum = (r + g + b) / 3.0
                if lum > 220 and (max(r, g, b) - min(r, g, b)) < 25:
                    apx[x, y] = int(max(0, min(255, (250 - lum) * 6)))

    # Remplir les petits trous éventuels de l'intérieur de la queue/oreille (sans toucher les vrais bords).
    # Ici le contour de Léo est fermé, donc bg ne contient que l'extérieur !
    # Adoucir légèrement la transparence.
    alpha = alpha.filter(ImageFilter.GaussianBlur(0.6))
    im.putalpha(alpha)

    # Recadrer sur le personnage avec 4 % de marge.
    bbox = alpha.point(lambda v: 255 if v > 20 else 0).getbbox()
    assert bbox is not None, "Mascotte vide après détourage"
    crop = im.crop(bbox)
    cw, ch = crop.size
    size = 384
    scale = (size * 0.94) / max(cw, ch)
    resized = crop.resize((round(cw * scale), round(ch * scale)), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    canvas.alpha_composite(resized, ((size - resized.width) // 2, (size - resized.height) // 2))

    OUT.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(OUT, format="WEBP", quality=92, method=6)
    print(f"Léo enregistré : {OUT} ({OUT.stat().st_size} octets, bbox={bbox})")

if __name__ == "__main__":
    main()
