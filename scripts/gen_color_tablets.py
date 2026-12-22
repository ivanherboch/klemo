#!/usr/bin/env python3
"""Génère les 12 tablettes de couleur en bois type Montessori (boîte n°2) en WebP 320×320
sur fond blanc pur #FFFFFF dans app/src/main/res/drawable-nodpi/.

Utilise uniquement Python 3 standard + Pillow (sans numpy).
"""
from __future__ import annotations

import math
import random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"

# (resource_name, top_left_rgb, center_rgb, bottom_right_rgb, metallic_gold, extra_border)
TABLETS: list[tuple[str, tuple[int, int, int], tuple[int, int, int], tuple[int, int, int], bool, tuple[int, int, int] | None]] = [
    ("pic_or",     (252, 224, 108), (222, 168, 32),  (148, 98, 12),   True,  None),
    ("pic_gris",   (168, 174, 182), (132, 138, 147), (96, 102, 110),  False, None),
    ("pic_noir",   (56, 62, 72),    (30, 34, 41),    (14, 16, 20),    False, None),
    ("pic_jaune",  (255, 232, 68),  (250, 204, 21),  (218, 168, 8),   False, None),
    ("pic_blanc",  (253, 252, 249), (245, 243, 237), (229, 225, 216), False, (206, 198, 185)),
    ("pic_brun",   (146, 94, 52),   (112, 67, 34),   (76, 43, 19),    False, None),
    ("pic_rouge",  (238, 66, 66),   (208, 34, 34),   (162, 18, 18),   False, None),
    ("pic_bleu",   (56, 142, 232),  (22, 102, 196),  (12, 72, 152),   False, None),
    ("pic_vert",   (64, 190, 98),   (32, 150, 68),   (18, 110, 46),   False, None),
    ("pic_rose",   (250, 136, 184), (236, 86, 148),  (198, 52, 114),  False, None),
    ("pic_orange", (255, 164, 58),  (238, 118, 22),  (198, 82, 10),   False, None),
    ("pic_violet", (156, 94, 226),  (120, 58, 192),  (84, 34, 148),   False, None),
]


def lerp_rgb(c0: tuple[int, int, int], c1: tuple[int, int, int], t: float) -> tuple[int, int, int]:
    t = max(0.0, min(1.0, t))
    return (
        int(round(c0[0] + (c1[0] - c0[0]) * t)),
        int(round(c0[1] + (c1[1] - c0[1]) * t)),
        int(round(c0[2] + (c1[2] - c0[2]) * t)),
    )


def make_wood_handle(w: int, h: int, seed: int, is_right: bool) -> Image.Image:
    """Poignée en hêtre/chêne naturel avec veinage vertical réaliste et chanfrein."""
    rng = random.Random(seed)
    im = Image.new("RGB", (w, h))
    px = im.load()

    base_a = (232, 198, 150)
    base_b = (206, 164, 112)
    base_c = (240, 214, 174)
    freq1 = rng.uniform(0.14, 0.22)
    freq2 = rng.uniform(0.45, 0.72)
    phase1 = rng.uniform(0, 6.28)
    phase2 = rng.uniform(0, 6.28)

    for x in range(w):
        # Léger bombé/éclairage sur la poignée bois
        u = x / max(1, w - 1)
        if is_right:
            light = 0.06 * (1.0 - u) - 0.14 * (u ** 1.8)
        else:
            light = 0.10 * (1.0 - u) - 0.06 * (u ** 1.8)

        grain = 0.5 + 0.30 * math.sin(x * freq1 + phase1) + 0.20 * math.sin(x * freq2 + phase2)
        for y in range(h):
            v = y / max(1, h - 1)
            # Très légère ondulation longitudinale des fibres du bois
            wave = 0.10 * math.sin(y * 0.032 + x * 0.28 + phase1)
            g = max(0.0, min(1.0, grain + wave))
            col = lerp_rgb(base_b, base_a, g)
            if g > 0.78:
                col = lerp_rgb(col, base_c, (g - 0.78) * 2.2)

            # Éclairage haut -> bas + légers chanfreins
            shade = light + 0.07 * (1.0 - v) - 0.10 * (v ** 2.2)
            if y < 3:
                shade += 0.12 * (1.0 - y / 3.0)
            elif y >= h - 4:
                shade -= 0.14 * ((y - (h - 5)) / 4.0)

            r = max(0, min(255, int(round(col[0] * (1.0 + shade)))))
            g_c = max(0, min(255, int(round(col[1] * (1.0 + shade)))))
            b = max(0, min(255, int(round(col[2] * (1.0 + shade)))))
            px[x, y] = (r, g_c, b)

    return im


def make_lacquer_panel(
    w: int,
    h: int,
    c_tl: tuple[int, int, int],
    c_mid: tuple[int, int, int],
    c_br: tuple[int, int, int],
    metallic_gold: bool,
    extra_border: tuple[int, int, int] | None,
) -> Image.Image:
    im = Image.new("RGB", (w, h))
    px = im.load()

    for y in range(h):
        v = y / max(1, h - 1)
        for x in range(w):
            u = x / max(1, w - 1)
            # Dégradé d'éclairage studio diagonale haut-gauche -> bas-droite
            t = 0.52 * u + 0.48 * v
            if t < 0.5:
                col = lerp_rgb(c_tl, c_mid, t * 2.0)
            else:
                col = lerp_rgb(c_mid, c_br, (t - 0.5) * 2.0)

            r, g, b = col
            if metallic_gold:
                # Bande diagonale métallisée réaliste (aspect laque/feuille d'or brossé)
                diag = (u * 0.72 + v * 0.28)
                spec1 = math.exp(-((diag - 0.28) / 0.085) ** 2) * 0.46
                spec2 = math.exp(-((diag - 0.62) / 0.055) ** 2) * 0.30
                brush = 0.025 * math.sin(y * 1.15 + u * 2.0)
                boost = spec1 + spec2 + brush
                r = min(255, max(0, int(round(r + (255 - r) * boost))))
                g = min(255, max(0, int(round(g + (246 - g) * boost * 0.92))))
                b = min(255, max(0, int(round(b + (182 - b) * boost * 0.75))))
            else:
                # Léger reflet satiné studio sur la moitié supérieure gauche
                sheen = max(0.0, 1.0 - ((u - 0.28) ** 2 / 0.28 + (v - 0.14) ** 2 / 0.16))
                if sheen > 0:
                    s = sheen * (0.14 if c_mid[0] < 60 else 0.10)
                    r = min(255, int(round(r + (255 - r) * s)))
                    g = min(255, int(round(g + (255 - g) * s)))
                    b = min(255, int(round(b + (255 - b) * s)))

            # Chanfrein haut très fin et ombre basse
            if y < 3:
                amt = 0.18 * (1.0 - y / 3.0)
                r = min(255, int(round(r + (255 - r) * amt)))
                g = min(255, int(round(g + (255 - g) * amt)))
                b = min(255, int(round(b + (255 - b) * amt)))
            elif y >= h - 4:
                amt = 0.16 * ((y - (h - 5)) / 4.0)
                r = max(0, int(round(r * (1.0 - amt))))
                g = max(0, int(round(g * (1.0 - amt))))
                b = max(0, int(round(b * (1.0 - amt))))

            # Légère ombre de joint contre les deux poignées bois
            if x < 4:
                amt = 0.18 * (1.0 - x / 4.0)
                r = max(0, int(round(r * (1.0 - amt))))
                g = max(0, int(round(g * (1.0 - amt))))
                b = max(0, int(round(b * (1.0 - amt))))
            elif x >= w - 4:
                amt = 0.18 * ((x - (w - 5)) / 4.0)
                r = max(0, int(round(r * (1.0 - amt))))
                g = max(0, int(round(g * (1.0 - amt))))
                b = max(0, int(round(b * (1.0 - amt))))

            # Pour le blanc, ajoute un fin liseré de feuillure chaud pour détacher le panneau sans l'assombrir
            if extra_border is not None and (y == 0 or y == h - 1 or x == 0 or x == w - 1):
                r, g, b = extra_border

            px[x, y] = (r, g, b)

    return im


def render_tablet(
    name: str,
    c_tl: tuple[int, int, int],
    c_mid: tuple[int, int, int],
    c_br: tuple[int, int, int],
    metallic_gold: bool,
    extra_border: tuple[int, int, int] | None,
    idx: int,
    size: int = 320,
) -> Path:
    # Sur-échantillonnage ×2 pour des coins parfaitement lisses
    ss = 2
    cs = size * ss
    tw, th = 274 * ss, 174 * ss
    hw = 34 * ss
    pw = tw - 2 * hw
    tx = (cs - tw) // 2
    ty = (cs - th) // 2 - 4 * ss
    radius = 12 * ss

    canvas = Image.new("RGBA", (cs, cs), (255, 255, 255, 255))

    # Ombre portée douce réaliste studio (décalée vers le bas)
    shadow = Image.new("RGBA", (cs, cs), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle(
        (tx + 4 * ss, ty + 14 * ss, tx + tw + 4 * ss, ty + th + 16 * ss),
        radius=radius,
        fill=(40, 42, 48, 56),
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(11 * ss))
    canvas.alpha_composite(shadow)

    # Ombre de contact immédiate
    contact = Image.new("RGBA", (cs, cs), (0, 0, 0, 0))
    cd = ImageDraw.Draw(contact)
    cd.rounded_rectangle(
        (tx + 2 * ss, ty + 6 * ss, tx + tw - 2 * ss, ty + th + 8 * ss),
        radius=radius,
        fill=(32, 34, 38, 48),
    )
    contact = contact.filter(ImageFilter.GaussianBlur(4 * ss))
    canvas.alpha_composite(contact)

    # Assemblage de la tablette (bordure inférieure 3D épaisseur bois + face)
    thick = 9 * ss
    body = Image.new("RGB", (tw, th), (255, 255, 255))
    left_wood = make_wood_handle(hw, th, seed=100 + idx * 7, is_right=False)
    right_wood = make_wood_handle(hw, th, seed=200 + idx * 11, is_right=True)
    panel = make_lacquer_panel(pw, th, c_tl, c_mid, c_br, metallic_gold, extra_border)
    body.paste(left_wood, (0, 0))
    body.paste(panel, (hw, 0))
    body.paste(right_wood, (hw + pw, 0))

    # Tranche inférieure bois/laque donnant une vraie sensation d'objet 3D posé sur la table
    edge_strip = body.crop((0, th - 1, tw, th)).resize((tw, thick + radius), Image.NEAREST)
    edge_px = edge_strip.load()
    for y in range(edge_strip.height):
        for x in range(tw):
            r, g, b = edge_px[x, y]
            edge_px[x, y] = (int(r * 0.72), int(g * 0.70), int(b * 0.68))

    mask_edge = Image.new("L", (tw, th + thick), 0)
    ImageDraw.Draw(mask_edge).rounded_rectangle((0, thick, tw - 1, th + thick - 1), radius=radius, fill=255)
    edge_full = Image.new("RGB", (tw, th + thick), (0, 0, 0))
    edge_full.paste(edge_strip, (0, th - radius))
    canvas.paste(edge_full, (tx, ty), mask_edge)

    mask_top = Image.new("L", (tw, th), 0)
    ImageDraw.Draw(mask_top).rounded_rectangle((0, 0, tw - 1, th - 1), radius=radius, fill=255)
    canvas.paste(body, (tx, ty), mask_top)

    # Fin contour extérieur à peine perceptible pour le relief photo sur fond blanc pur
    rim = Image.new("RGBA", (cs, cs), (0, 0, 0, 0))
    ImageDraw.Draw(rim).rounded_rectangle(
        (tx, ty, tx + tw - 1, ty + th + thick - 1),
        radius=radius,
        outline=(150, 140, 126, 70),
        width=max(1, ss // 1),
    )
    canvas.alpha_composite(rim)

    final = canvas.convert("RGB").resize((size, size), Image.LANCZOS)
    out_path = OUT / f"{name}.webp"
    final.save(out_path, format="WEBP", quality=86, method=6)
    print(f"  OK {name}.webp ({out_path.stat().st_size} o)")
    return out_path


def make_verify_sheet(items: list[tuple[str, Path]], out_path: Path) -> None:
    cols, rows = 3, 4
    tile, pad, lh = 220, 16, 30
    cw = cols * (tile + pad) + pad
    ch = rows * (tile + lh + pad) + pad + 36
    sheet = Image.new("RGB", (cw, ch), (235, 246, 255))
    d = ImageDraw.Draw(sheet)
    try:
        font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 17)
        tfont = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22)
    except OSError:
        font = tfont = ImageFont.load_default()
    d.text((pad, 8), "Tablettes de couleur Montessori (12)", fill=(31, 59, 87), font=tfont)
    for i, (name, path) in enumerate(items):
        r, c = divmod(i, cols)
        x = pad + c * (tile + pad)
        y = 36 + pad + r * (tile + lh + pad)
        d.rounded_rectangle((x, y, x + tile, y + tile), radius=14, fill=(255, 255, 255), outline=(156, 201, 240), width=3)
        im = Image.open(path).convert("RGB").resize((tile - 12, tile - 12), Image.LANCZOS)
        sheet.paste(im, (x + 6, y + 6))
        tw = d.textlength(name, font=font)
        d.text((x + (tile - tw) / 2, y + tile + 6), name, fill=(31, 59, 87), font=font)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_path, format="JPEG", quality=92)
    print(f"Planche de vérification : {out_path}")


def main() -> int:
    OUT.mkdir(parents=True, exist_ok=True)
    items = []
    for idx, (name, tl, mid, br, gold, border) in enumerate(TABLETS):
        p = render_tablet(name, tl, mid, br, gold, border, idx)
        items.append((name, p))
    verify = Path("/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/bd85aacb-579e-40f3-a1a7-bacde5a34f60/scratch/verify_couleurs.jpg")
    make_verify_sheet(items, verify)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
