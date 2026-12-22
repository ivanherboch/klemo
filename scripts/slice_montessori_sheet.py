#!/usr/bin/env python3
"""Découpe une planche 3×3 de photographies studio type Montessori sur fond blanc pur
en fichiers WebP individuels 320×320 dans app/src/main/res/drawable-nodpi/.

Utilise uniquement Python 3 standard + Pillow (sans numpy).

Exemples :
  python3 scripts/slice_montessori_sheet.py sheet.png name1 ... name9 --verify-out verify.jpg
  python3 scripts/slice_montessori_sheet.py --check-all --verify-dir /chemin/scratch
"""
from __future__ import annotations

import argparse
import re
import sys
from collections import deque
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
PIC_RES_KT = ROOT / "app" / "src" / "main" / "java" / "com" / "ivanherboch" / "klemo" / "content" / "PictureResources.kt"


def is_gray_frame_pixel(r: int, g: int, b: int, lo: int = 170, hi: int = 246) -> bool:
    return lo <= r <= hi and lo <= g <= hi and lo <= b <= hi and (max(r, g, b) - min(r, g, b)) < 18


def is_subject_ink(r: int, g: int, b: int, thresh: int = 242) -> bool:
    return min(r, g, b) < thresh


def load_font(size: int = 18) -> ImageFont.FreeTypeFont | ImageFont.ImageFont:
    for path in (
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
    ):
        if Path(path).is_file():
            try:
                return ImageFont.truetype(path, size)
            except OSError:
                pass
    return ImageFont.load_default()


def detect_gray_lines(px, w: int, h: int) -> tuple[list[bool], list[bool]]:
    """Détecte les lignes horizontales et verticales gris clair (bordures de grille accidentelles)."""
    row_gray = [False] * h
    col_gray = [False] * w
    step_x = max(1, w // 256)
    step_y = max(1, h // 256)
    nx = len(range(0, w, step_x))
    ny = len(range(0, h, step_y))

    for y in range(h):
        cnt = 0
        for x in range(0, w, step_x):
            r, g, b = px[x, y]
            if is_gray_frame_pixel(r, g, b):
                cnt += 1
        if cnt > nx * 0.70:
            row_gray[y] = True

    for x in range(w):
        cnt = 0
        for y in range(0, h, step_y):
            r, g, b = px[x, y]
            if is_gray_frame_pixel(r, g, b):
                cnt += 1
        if cnt > ny * 0.70:
            col_gray[x] = True

    return row_gray, col_gray


def find_valley(profile: list[int], start: int, end: int) -> int:
    """Centre de la bande blanche la plus vide dans [start, end]."""
    start = max(0, start)
    end = min(len(profile), end)
    if end <= start:
        return (start + end) // 2
    min_val = min(profile[start:end])
    # Tolère une légère marge pour trouver le vrai centre du couloir blanc.
    tol = max(min_val + 1, int(min_val * 1.15))
    best_s = best_e = start
    cur_s = None
    for i in range(start, end):
        if profile[i] <= tol:
            if cur_s is None:
                cur_s = i
            if (i - cur_s) >= (best_e - best_s):
                best_s, best_e = cur_s, i
        else:
            cur_s = None
    return (best_s + best_e) // 2


def compute_grid_bounds(im: Image.Image) -> tuple[list[int], list[int]]:
    """Retourne les bornes [x0, x1, x2, x3] et [y0, y1, y2, y3] des 3×3 cases."""
    w, h = im.size
    px = im.load()
    row_gray, col_gray = detect_gray_lines(px, w, h)

    # Rogne les éventuelles bordures externes gris clair / blanches fines.
    y0 = 0
    while y0 < int(h * 0.06) and row_gray[y0]:
        y0 += 1
    y3 = h
    while y3 > int(h * 0.94) and row_gray[y3 - 1]:
        y3 -= 1
    x0 = 0
    while x0 < int(w * 0.06) and col_gray[x0]:
        x0 += 1
    x3 = w
    while x3 > int(w * 0.94) and col_gray[x3 - 1]:
        x3 -= 1

    # Profils d'encre hors lignes grises.
    row_ink = [0] * h
    col_ink = [0] * w
    for y in range(y0, y3):
        if row_gray[y]:
            continue
        cnt = 0
        for x in range(x0, x3):
            if col_gray[x]:
                continue
            r, g, b = px[x, y]
            if is_subject_ink(r, g, b):
                cnt += 1
        row_ink[y] = cnt

    for x in range(x0, x3):
        if col_gray[x]:
            continue
        cnt = 0
        for y in range(y0, y3):
            if row_gray[y]:
                continue
            r, g, b = px[x, y]
            if is_subject_ink(r, g, b):
                cnt += 1
        col_ink[x] = cnt

    y1 = find_valley(row_ink, y0 + int((y3 - y0) * 0.25), y0 + int((y3 - y0) * 0.42))
    y2 = find_valley(row_ink, y0 + int((y3 - y0) * 0.58), y0 + int((y3 - y0) * 0.75))
    x1 = find_valley(col_ink, x0 + int((x3 - x0) * 0.25), x0 + int((x3 - x0) * 0.42))
    x2 = find_valley(col_ink, x0 + int((x3 - x0) * 0.58), x0 + int((x3 - x0) * 0.75))

    return [x0, x1, x2, x3], [y0, y1, y2, y3]


def peel_gray_borders(cell: Image.Image, max_peel: int = 12) -> Image.Image:
    """Retire jusqu'à max_peel px de fines lignes de cadre gris clair en bordure de cellule."""
    w, h = cell.size
    px = cell.load()

    def row_is_border(y: int) -> bool:
        cnt = 0
        for x in range(w):
            if is_gray_frame_pixel(*px[x, y], lo=180, hi=246):
                cnt += 1
        return cnt > w * 0.50

    def col_is_border(x: int) -> bool:
        cnt = 0
        for y in range(h):
            if is_gray_frame_pixel(*px[x, y], lo=180, hi=246):
                cnt += 1
        return cnt > h * 0.50

    top = 0
    while top < max_peel and top < h // 6 and row_is_border(top):
        top += 1
    bottom = h
    while (h - bottom) < max_peel and bottom > h - h // 6 and row_is_border(bottom - 1):
        bottom -= 1
    left = 0
    while left < max_peel and left < w // 6 and col_is_border(left):
        left += 1
    right = w
    while (w - right) < max_peel and right > w - w // 6 and col_is_border(right - 1):
        right -= 1

    # Retire aussi un éventuel pixel blanc/gris résiduel isolé si la ligne est un peu plus loin (2 px max).
    if right > left and bottom > top:
        return cell.crop((left, top, right, bottom))
    return cell


def floodfill_pure_white(cell: Image.Image) -> Image.Image:
    """Remplit le fond quasi-blanc connecté aux 4 bords en blanc pur #FFFFFF."""
    out = cell.copy()
    w, h = out.size
    px = out.load()
    visited = bytearray(w * h)
    q: deque[tuple[int, int]] = deque()

    def is_bg(r: int, g: int, b: int) -> bool:
        return r >= 242 and g >= 242 and b >= 242 and (max(r, g, b) - min(r, g, b)) <= 14

    def push(x: int, y: int) -> None:
        idx = y * w + x
        if visited[idx]:
            return
        r, g, b = px[x, y]
        if is_bg(r, g, b):
            visited[idx] = 1
            q.append((x, y))

    for x in range(w):
        push(x, 0)
        push(x, h - 1)
    for y in range(h):
        push(0, y)
        push(w - 1, y)

    while q:
        x, y = q.popleft()
        px[x, y] = (255, 255, 255)
        if x > 0:
            push(x - 1, y)
        if x + 1 < w:
            push(x + 1, y)
        if y > 0:
            push(x, y - 1)
        if y + 1 < h:
            push(x, y + 1)

    return out


def find_subject_bbox(cell: Image.Image) -> tuple[int, int, int, int] | None:
    """Boîte englobante serrée des pixels non blancs."""
    w, h = cell.size
    px = cell.load()
    min_x, min_y, max_x, max_y = w, h, -1, -1
    for y in range(h):
        for x in range(w):
            r, g, b = px[x, y]
            if min(r, g, b) < 246 or (r + g + b) < 738:
                if x < min_x:
                    min_x = x
                if y < min_y:
                    min_y = y
                if x > max_x:
                    max_x = x
                if y > max_y:
                    max_y = y
    if max_x < min_x or max_y < min_y:
        return None
    return (min_x, min_y, max_x + 1, max_y + 1)


def make_contact_sheet(
    items: list[tuple[str, Path]],
    out_path: Path,
    cols: int = 3,
    tile_size: int = 240,
    title: str | None = None,
) -> None:
    rows = (len(items) + cols - 1) // cols
    pad = 16
    label_h = 30
    title_h = 36 if title else 0
    cw = cols * (tile_size + pad) + pad
    ch = title_h + rows * (tile_size + label_h + pad) + pad
    sheet = Image.new("RGB", (cw, ch), (235, 246, 255))
    draw = ImageDraw.Draw(sheet)
    font = load_font(17)
    title_font = load_font(22)

    if title:
        draw.text((pad, 8), title, fill=(31, 59, 87), font=title_font)

    for idx, (name, path) in enumerate(items):
        r, c = divmod(idx, cols)
        x = pad + c * (tile_size + pad)
        y = title_h + pad + r * (tile_size + label_h + pad)
        # Fond carte blanche + bordure bleu ciel
        draw.rounded_rectangle((x, y, x + tile_size, y + tile_size), radius=14, fill=(255, 255, 255), outline=(156, 201, 240), width=3)
        if path.is_file():
            tile = Image.open(path).convert("RGB")
            tile = tile.resize((tile_size - 12, tile_size - 12), Image.LANCZOS)
            sheet.paste(tile, (x + 6, y + 6))
        else:
            draw.line((x + 16, y + 16, x + tile_size - 16, y + tile_size - 16), fill=(217, 56, 41), width=4)
            draw.line((x + tile_size - 16, y + 16, x + 16, y + tile_size - 16), fill=(217, 56, 41), width=4)
        tw = draw.textlength(name, font=font)
        draw.text((x + (tile_size - tw) / 2, y + tile_size + 6), name, fill=(31, 59, 87), font=font)

    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_path, format="JPEG", quality=90)


def slice_sheet(
    input_path: Path,
    names: list[str],
    out_dir: Path,
    size: int = 320,
    quality: int = 84,
    verify_out: Path | None = None,
) -> int:
    if len(names) != 9:
        print(f"Erreur : exactement 9 noms attendus (utilisez '-' pour ignorer une case), reçu {len(names)}.", file=sys.stderr)
        return 1

    out_dir.mkdir(parents=True, exist_ok=True)
    im = Image.open(input_path).convert("RGB")
    xs, ys = compute_grid_bounds(im)
    print(f"Grille détectée sur {input_path.name} ({im.width}×{im.height}) : xs={xs}, ys={ys}")

    max_subject = round(size * 0.8625)  # 276 px pour 320 px
    saved_items: list[tuple[str, Path]] = []
    warnings = 0

    for idx, name in enumerate(names):
        if name == "-" or not name.strip():
            continue
        r, c = divmod(idx, 3)
        cell = im.crop((xs[c], ys[r], xs[c + 1], ys[r + 1]))
        cell = peel_gray_borders(cell)
        cell = floodfill_pure_white(cell)
        bbox = find_subject_bbox(cell)
        if bbox is None:
            print(f"  [ALERTE] {name} : cellule vide !", file=sys.stderr)
            warnings += 1
            continue

        bx0, by0, bx1, by1 = bbox
        cw, ch = cell.size
        touches = []
        if bx0 <= 1:
            touches.append("gauche")
        if by0 <= 1:
            touches.append("haut")
        if bx1 >= cw - 1:
            touches.append("droite")
        if by1 >= ch - 1:
            touches.append("bas")
        area_ratio = ((bx1 - bx0) * (by1 - by0)) / max(1, cw * ch)
        if touches:
            print(f"  [ALERTE] {name} : touche le bord ({', '.join(touches)}) — risque de rognage !")
            warnings += 1
        if area_ratio < 0.08:
            print(f"  [ALERTE] {name} : sujet trop petit ({area_ratio * 100:.1f} % de la cellule).")
            warnings += 1

        subj = cell.crop(bbox)
        scale = max_subject / max(subj.width, subj.height)
        nw = max(1, round(subj.width * scale))
        nh = max(1, round(subj.height * scale))
        subj_resized = subj.resize((nw, nh), Image.LANCZOS)

        canvas = Image.new("RGB", (size, size), (255, 255, 255))
        canvas.paste(subj_resized, ((size - nw) // 2, (size - nh) // 2))
        out_path = out_dir / f"{name}.webp"
        canvas.save(out_path, format="WEBP", quality=quality, method=6)
        saved_items.append((name, out_path))
        print(f"  OK {name}.webp ({out_path.stat().st_size} o, {subj.width}×{subj.height} → {nw}×{nh}, aire {area_ratio * 100:.0f}%)")

    if verify_out is not None and saved_items:
        make_contact_sheet(saved_items, verify_out, cols=3, tile_size=260, title=input_path.name)
        print(f"Planche de vérification : {verify_out}")

    return 0 if warnings == 0 else 0  # les alertes s'affichent sans bloquer la génération du verify_out


def expected_names_from_kotlin() -> list[str]:
    text = PIC_RES_KT.read_text(encoding="utf-8")
    names = sorted(set(re.findall(r'R\.drawable\.((?:pic|room|avatar)_[a-z0-9_]+)', text)))
    return names


def check_all(out_dir: Path, verify_dir: Path | None) -> int:
    expected = expected_names_from_kotlin()
    missing: list[str] = []
    too_small: list[tuple[str, int]] = []
    total_bytes = 0

    for name in expected:
        p = out_dir / f"{name}.webp"
        if not p.is_file():
            missing.append(name)
            continue
        sz = p.stat().st_size
        total_bytes += sz
        if sz < 1000:
            too_small.append((name, sz))

    leo = out_dir / "leo_mascot.webp"
    leo_sz = leo.stat().st_size if leo.is_file() else 0

    print(f"Attendus (PictureResources.kt) : {len(expected)} images WebP")
    print(f"Présents : {len(expected) - len(missing)} | Total : {total_bytes / 1024 / 1024:.2f} Mo (+ leo_mascot.webp {leo_sz / 1024:.1f} Ko)")
    if missing:
        print(f"MANQUANTS ({len(missing)}) : {missing}", file=sys.stderr)
    if too_small:
        print(f"TROP PETITS <1000 o ({len(too_small)}) : {too_small}", file=sys.stderr)

    if verify_dir is not None:
        verify_dir.mkdir(parents=True, exist_ok=True)
        chunk = 25  # 5×5 par planche d'audit
        for i in range(0, len(expected), chunk):
            part = [(n, out_dir / f"{n}.webp") for n in expected[i : i + chunk]]
            idx = i // chunk + 1
            out_p = verify_dir / f"all_montessori_sheet_{idx:02d}.jpg"
            make_contact_sheet(part, out_p, cols=5, tile_size=180, title=f"Audit {i + 1}–{i + len(part)} / {len(expected)}")
            print(f"  Audit : {out_p}")

    return 0 if (not missing and not too_small) else 1


def main() -> int:
    parser = argparse.ArgumentParser(description="Découpe une planche 3×3 Montessori en WebP 320×320.")
    parser.add_argument("input_image", nargs="?", help="Image source 3×3")
    parser.add_argument("names", nargs="*", help="9 noms de ressources (sans .webp ; '-' pour ignorer)")
    parser.add_argument("--out-dir", type=Path, default=DEFAULT_OUT)
    parser.add_argument("--size", type=int, default=320)
    parser.add_argument("--quality", type=int, default=84)
    parser.add_argument("--verify-out", type=Path, default=None)
    parser.add_argument("--check-all", action="store_true")
    parser.add_argument("--verify-dir", type=Path, default=None)
    args = parser.parse_args()

    if args.check_all:
        return check_all(args.out_dir, args.verify_dir)

    if not args.input_image:
        parser.error("input_image requis (ou utilisez --check-all).")

    return slice_sheet(
        input_path=Path(args.input_image),
        names=args.names,
        out_dir=args.out_dir,
        size=args.size,
        quality=args.quality,
        verify_out=args.verify_out,
    )


if __name__ == "__main__":
    raise SystemExit(main())
