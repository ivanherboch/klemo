#!/usr/bin/env python3
"""Détoure les 4 illustrations du grand menu enfant (fond blanc uni -> transparent) en WebP 384x384."""
from collections import deque
from pathlib import Path
from PIL import Image, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
SRC_DIR = ROOT / "art" / "menu"
OUT_DIR = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"

ITEMS = [
    ("menu_letters_art.jpg", "menu_letters.webp", 240),
    ("menu_syllables_art.jpg", "menu_syllables.webp", 242),
    ("menu_words_art.jpg", "menu_words.webp", 240),
    ("menu_house_art.jpg", "menu_house.webp", 244),
]


def cutout_to_webp(src: Path, out: Path, white_threshold: int = 240) -> None:
    im = Image.open(src).convert("RGBA")
    w, h = im.size
    px = im.load()

    visited = bytearray(w * h)
    bg = bytearray(w * h)
    q: deque[tuple[int, int]] = deque()

    def is_white(r: int, g: int, b: int) -> bool:
        return (
            r >= white_threshold
            and g >= white_threshold
            and b >= white_threshold
            and (max(r, g, b) - min(r, g, b)) <= 16
        )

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

    alpha = Image.new("L", (w, h), 255)
    apx = alpha.load()
    for y in range(h):
        row = y * w
        for x in range(w):
            if bg[row + x]:
                apx[x, y] = 0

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
                if lum > 224 and (max(r, g, b) - min(r, g, b)) < 22:
                    apx[x, y] = int(max(0, min(255, (250 - lum) * 6)))

    alpha = alpha.filter(ImageFilter.GaussianBlur(0.5))
    im.putalpha(alpha)

    bbox = alpha.point(lambda v: 255 if v > 20 else 0).getbbox()
    assert bbox is not None, f"Image vide après détourage : {src}"
    crop = im.crop(bbox)
    cw, ch = crop.size
    size = 384
    scale = (size * 0.94) / max(cw, ch)
    resized = crop.resize((round(cw * scale), round(ch * scale)), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    canvas.alpha_composite(resized, ((size - resized.width) // 2, (size - resized.height) // 2))

    out.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(out, format="WEBP", quality=92, method=6)
    print(f"Enregistré : {out.name} ({out.stat().st_size} octets, bbox={bbox})")


def main() -> None:
    for src_name, out_name, thr in ITEMS:
        cutout_to_webp(SRC_DIR / src_name, OUT_DIR / out_name, thr)


if __name__ == "__main__":
    main()
