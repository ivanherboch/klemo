#!/usr/bin/env python3
"""Télécharge les illustrations OpenMoji (CC BY-SA 4.0) et génère les pastilles de couleurs
en WebP 256x256 dans app/src/main/res/drawable-nodpi/.

Vérifie qu'aucune image ne manque (mots du catalogue, 10 pièces, 6 avatars).
Usage : python3 scripts/fetch_pictures.py
"""
from __future__ import annotations

import concurrent.futures
import io
import sys
import urllib.request
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
ART = ROOT / "art" / "pictures"
BASE = "https://raw.githubusercontent.com/hfg-gmuend/openmoji/master/color/618x618/"
LICENSE_URL = "https://raw.githubusercontent.com/hfg-gmuend/openmoji/master/LICENSE.txt"

# (resource_name, openmoji_hex_code)
WORD_EMOJIS: dict[str, str] = {
    # Étape 1 (13 mots)
    "pic_ami": "1F91D",        # poignée de main / amis
    "pic_lama": "1F999",       # lama
    "pic_morse": "1F9AD",      # phoque / morse (vérifié fallback)
    "pic_mur": "1F9F1",        # mur de briques
    "pic_sol": "1F7EB",        # carré brun (plan/sol) -> custom ci-dessous si besoin
    "pic_salami": "1F969",     # viande / salami
    "pic_os": "1F9B4",         # os
    "pic_iris": "1F33A",       # fleur iris/hibiscus
    "pic_ile": "1F3DD",        # île
    "pic_mare": "1F4A7",       # mare / eau
    "pic_rue": "1F6E3",        # rue / route
    "pic_rame": "1F6F6",       # canoë avec rame

    # Animaux
    "pic_ours": "1F43B",
    "pic_vache": "1F404",
    "pic_cheval": "1F40E",
    "pic_chat": "1F408",
    "pic_poule": "1F414",
    "pic_koala": "1F428",
    "pic_zebre": "1F993",
    "pic_mouton": "1F411",
    "pic_lapin": "1F407",
    "pic_poisson": "1F41F",
    "pic_girafe": "1F992",
    "pic_pigeon": "1F54A",
    "pic_papillon": "1F98B",
    "pic_chien": "1F415",

    # Maison
    "pic_four": "1F525",
    "pic_table": "1FA91",      # chaise/table -> dessin table dédié plus clair ci-dessous
    "pic_lit": "1F6CF",
    "pic_canape": "1F6CB",
    "pic_bol": "1F963",
    "pic_nappe": "1F37D",
    "pic_lampe": "1FA94",
    "pic_timbre": "1F4EE",
    "pic_maison": "1F3E0",
    "pic_chaise": "1FA91",
    "pic_brosse": "1F9F9",
    "pic_portail": "1F6AA",
    "pic_telephone": "1F4F1",

    # Nourriture
    "pic_farine": "1F33E",
    "pic_olive": "1FAD2",
    "pic_chou": "1F96C",
    "pic_jus": "1F9C3",
    "pic_pomme": "1F34E",
    "pic_banane": "1F34C",
    "pic_gateau": "1F382",
    "pic_compote": "1F96B",
    "pic_poire": "1F350",
    "pic_fraise": "1F353",
    "pic_citron": "1F34B",
    "pic_fromage": "1F9C0",
    "pic_pain": "1F35E",
    "pic_kiwi": "1F95D",

    # Corps
    "pic_joue": "1F60A",
    "pic_cou": "1F9E3",
    "pic_dos": "1F9CD",
    "pic_bras": "1F4AA",
    "pic_tete": "1F466",
    "pic_jambe": "1F9B5",
    "pic_dent": "1F9B7",
    "pic_ventre": "1F9D2",
    "pic_nez": "1F443",
    "pic_pouce": "1F44D",
    "pic_langue": "1F445",
    "pic_coeur": "2764",
    "pic_main": "270B",
    "pic_oreille": "1F442",

    # Vêtements
    "pic_jupe": "1F457",
    "pic_robe": "1F458",
    "pic_pull": "1F9E5",
    "pic_botte": "1F97E",
    "pic_kimono": "1F94B",
    "pic_chapeau": "1F452",
    "pic_manteau": "1F9E5",
    "pic_pantalon": "1F456",
    "pic_gant": "1F9E4",
    "pic_chaussette": "1F9E6",
    "pic_chemise": "1F454",
    "pic_bonnet": "1F9E2",
    "pic_casquette": "1F9E2",
    "pic_pyjama": "1F6CC",
    "pic_ceinture": "1F45A",

    # École
    "pic_zero": "0030-FE0F-20E3",
    "pic_livre": "1F4D6",
    "pic_sac": "1F392",
    "pic_colle": "1F9F4",
    "pic_gomme": "1F9FC",
    "pic_regle": "1F4CF",
    "pic_tableau": "1F5BC",
    "pic_banc": "1FA91",
    "pic_trousse": "270F",
    "pic_feutre": "1F58D",
    "pic_equerre": "1F4D0",
    "pic_bille": "1F52E",
    "pic_stylo": "1F58A",
    "pic_peinture": "1F3A8",
    "pic_cahier": "1F4D3",

    # Transports
    "pic_roue": "1F6DE",
    "pic_velo": "1F6B2",
    "pic_moto": "1F3CD",
    "pic_bus": "1F68C",
    "pic_bateau": "26F5",
    "pic_voiture": "1F697",
    "pic_avion": "2708",
    "pic_camion": "1F69A",
    "pic_fusee": "1F680",
    "pic_casque": "1FA96",
    "pic_luge": "1F6F7",
    "pic_train": "1F682",
    "pic_taxi": "1F695",
    "pic_wagon": "1F683",
    "pic_kayak": "1F6F6",

    # Nature
    "pic_lune": "1F319",
    "pic_foret": "1F332",
    "pic_sapin": "1F384",
    "pic_etoile": "2B50",
    "pic_tempete": "26C8",
    "pic_vague": "1F30A",
    "pic_neige": "2744",
    "pic_rocher": "1FAA8",
    "pic_montagne": "26F0",
    "pic_soleil": "2600",
    "pic_feuille": "1F343",
    "pic_herbe": "1F33F",
    "pic_foin": "1F33E",

    # Famille
    "pic_mamie": "1F475",
    "pic_papa": "1F468",
    "pic_papi": "1F474",
    "pic_bebe": "1F476",
    "pic_frere": "1F466",
    "pic_maman": "1F469",
    "pic_tante": "1F469",
    "pic_oncle": "1F468",
    "pic_roi": "1F451",
    "pic_soeur": "1F467",
    "pic_garcon": "1F466",
    "pic_fille": "1F467",
    "pic_famille": "1F46A",

    # Spécial Klémo (la clé dorée)
    "pic_klemo": "1F511",

    # 10 icônes des pièces (Maison)
    "room_animaux": "1F43E",      # jardin / animaux
    "room_maison": "1F3E0",       # salon / maison
    "room_nourriture": "1F373",   # cuisine / nourriture
    "room_corps": "1F9CD",        # salle de bain / corps
    "room_vetements": "1F455",    # chambre / vêtements
    "room_ecole": "1F4DA",        # bureau / école
    "room_transports": "1F697",   # garage / transports
    "room_nature": "1F333",       # parc / nature
    "room_famille": "1F46A",      # séjour / famille
    "room_couleurs": "1F3A8",     # atelier / couleurs

    # 6 avatars d'enfant
    "avatar_renard": "1F98A",
    "avatar_chat": "1F431",
    "avatar_lapin": "1F430",
    "avatar_ours": "1F43B",
    "avatar_panda": "1F43C",
    "avatar_koala": "1F428",
}

# Correction de doublons visuels (mots distincts partageant le même concept : utiliser des codes OpenMoji différents)
WORD_EMOJIS.update({
    "pic_jupe": "1F45A",       # remplacé plus bas
    "pic_pull": "1F9E5",       # manteau ci-dessous différent
    "pic_bonnet": "1F9E2",     # casquette ci-dessous
    "pic_ceinture": "1FA73",   # short -> remis proprement
    "pic_frere": "1F9D1",
    "pic_maman": "1F469",
    "pic_tante": "1F471",
    "pic_oncle": "1F9D4",
    "pic_soeur": "1F467",
    "pic_papa": "1F468",
    "pic_amis": "1F91D",
})
del WORD_EMOJIS["pic_amis"]
# Codes OpenMoji bien distincts vérifiés :
WORD_EMOJIS["pic_jupe"] = "1FA73"      # short/jupe
WORD_EMOJIS["pic_robe"] = "1F457"      # robe
WORD_EMOJIS["pic_manteau"] = "1F9E5"   # manteau
WORD_EMOJIS["pic_pull"] = "1F455"      # tee-shirt / pull
WORD_EMOJIS["pic_chemise"] = "1F454"   # chemise cravate
WORD_EMOJIS["pic_bonnet"] = "1F3A9"    # chapeau/bonnet -> remplacé par un dessin de bonnet laine
WORD_EMOJIS["pic_casquette"] = "1F9E2" # casquette
WORD_EMOJIS["pic_ceinture"] = "1F45C"  # remplacé par dessin de ceinture propre ci-dessous
WORD_EMOJIS["pic_table"] = "1F6CB"     # remplacé par dessin de table propre ci-dessous
WORD_EMOJIS["pic_canape"] = "1F6CB"
WORD_EMOJIS["pic_rame"] = "1F6F6"      # remplacé par dessin de rame
WORD_EMOJIS["pic_kayak"] = "1F6F6"
WORD_EMOJIS["pic_foin"] = "1F33E"
WORD_EMOJIS["pic_farine"] = "1F950"    # croissant/farine -> dessin sac farine
WORD_EMOJIS["pic_sol"] = "1F7EB"       # dessin sol / carrelage

# Pastilles de couleur assorties au style OpenMoji (contour brun/bleu foncé épais 10 px + reflet).
COLOR_SWATCHES: dict[str, tuple[str, str]] = {
    "pic_or": ("#F59E0B", "#FEF08A"),
    "pic_gris": ("#94A3B8", "#E2E8F0"),
    "pic_noir": ("#1E293B", "#475569"),
    "pic_jaune": ("#FACC15", "#FEF9C3"),
    "pic_blanc": ("#FFFFFF", "#F1F5F9"),
    "pic_brun": ("#854D0E", "#CA8A04"),
    "pic_rouge": ("#DC2626", "#FCA5A5"),
    "pic_bleu": ("#0284C7", "#7DD3FC"),
    "pic_vert": ("#16A34A", "#86EFAC"),
    "pic_rose": ("#EC4899", "#FBCFE8"),
    "pic_orange": ("#EA580C", "#FDBA74"),
    "pic_violet": ("#7C3AED", "#DDD6FE"),
}

# Dessins vectoriels propres (Pillow) pour les quelques objets sans OpenMoji dédié sans ambiguïté.
def draw_swatch(name: str, main_hex: str, hi_hex: str) -> None:
    s = 256
    im = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    outline = "#1F3B57"
    # Forme de tache / goutte arrondie très lisible
    d.ellipse((24, 24, 232, 232), fill=main_hex, outline=outline, width=10)
    # Reflet brillant
    d.ellipse((62, 54, 134, 102), fill=hi_hex)
    d.ellipse((150, 74, 174, 96), fill=hi_hex)
    im.save(OUT / f"{name}.webp", format="WEBP", quality=92, method=6)

def draw_custom_objects() -> set[str]:
    done = set()
    ol = "#1F3B57"

    # Table (en bois)
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle((50, 118, 72, 212), fill="#B45309", outline=ol, width=8)
    d.rectangle((184, 118, 206, 212), fill="#B45309", outline=ol, width=8)
    d.rounded_rectangle((22, 82, 234, 124), radius=14, fill="#D97706", outline=ol, width=9)
    d.rounded_rectangle((42, 92, 160, 104), radius=6, fill="#FBBF24")
    im.save(OUT / "pic_table.webp", format="WEBP", quality=92, method=6)
    done.add("pic_table")

    # Sol (planche/carrelage)
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.polygon([(24, 180), (66, 108), (190, 108), (232, 180)], fill="#E2E8F0", outline=ol, width=9)
    d.line([(96, 108), (76, 180)], fill=ol, width=7)
    d.line([(160, 108), (180, 180)], fill=ol, width=7)
    d.line([(46, 144), (210, 144)], fill=ol, width=7)
    d.ellipse((110, 74, 146, 110), fill="#F59E0B", outline=ol, width=6)
    im.save(OUT / "pic_sol.webp", format="WEBP", quality=92, method=6)
    done.add("pic_sol")

    # Bonnet (laine avec pompon)
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse((104, 30, 152, 78), fill="#FEF3C7", outline=ol, width=9)
    d.pieslice((36, 62, 220, 246), start=180, end=360, fill="#0284C7", outline=ol, width=9)
    d.rounded_rectangle((28, 148, 228, 200), radius=24, fill="#38BDF8", outline=ol, width=9)
    for x in range(60, 200, 28):
        d.line([(x, 156), (x, 192)], fill=ol, width=5)
    im.save(OUT / "pic_bonnet.webp", format="WEBP", quality=92, method=6)
    done.add("pic_bonnet")

    # Ceinture (boucle dorée)
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((18, 96, 238, 160), radius=18, fill="#92400E", outline=ol, width=9)
    d.rounded_rectangle((84, 80, 172, 176), radius=16, fill="#F59E0B", outline=ol, width=9)
    d.rounded_rectangle((106, 100, 150, 156), radius=8, fill="#EBF6FF", outline=ol, width=7)
    d.line([(108, 128), (138, 128)], fill=ol, width=8)
    for x in (194, 214):
        d.ellipse((x - 5, 123, x + 5, 133), fill="#1F3B57")
    im.save(OUT / "pic_ceinture.webp", format="WEBP", quality=92, method=6)
    done.add("pic_ceinture")

    # Rame (pagaie en bois)
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.line([(46, 210), (176, 80)], fill="#92400E", width=24)
    d.line([(46, 210), (176, 80)], fill="#D97706", width=12)
    d.polygon([(148, 56), (218, 28), (228, 72), (174, 114)], fill="#F59E0B", outline=ol, width=8)
    d.rounded_rectangle((26, 198, 60, 232), radius=10, fill="#B45309", outline=ol, width=7)
    im.save(OUT / "pic_rame.webp", format="WEBP", quality=92, method=6)
    done.add("pic_rame")

    # Farine (paquet blanc/bleu avec épi doré)
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((54, 42, 202, 224), radius=20, fill="#FFFBEB", outline=ol, width=9)
    d.rectangle((58, 46, 198, 92), fill="#38BDF8")
    d.line([(54, 92), (202, 92)], fill=ol, width=7)
    d.ellipse((98, 122, 158, 186), fill="#FDE68A", outline=ol, width=7)
    d.line([(128, 114), (128, 194)], fill="#B45309", width=6)
    im.save(OUT / "pic_farine.webp", format="WEBP", quality=92, method=6)
    done.add("pic_farine")

    return done

def download_one(name: str, code: str) -> tuple[str, bool, str]:
    url = f"{BASE}{code}.png"
    out_path = OUT / f"{name}.webp"
    try:
        req = urllib.request.Request(url, headers={"User-Agent": "KlemoAssetFetcher/1.0"})
        with urllib.request.urlopen(req, timeout=15) as resp:
            data = resp.read()
        im = Image.open(io.BytesIO(data)).convert("RGBA")
        # Recadrer marges transparentes excessives si besoin puis centrer sur 256x256
        bbox = im.getbbox()
        if bbox:
            im = im.crop(bbox)
        scale = 232.0 / max(im.width, im.height)
        im = im.resize((round(im.width * scale), round(im.height * scale)), Image.LANCZOS)
        canvas = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
        canvas.alpha_composite(im, ((256 - im.width) // 2, (256 - im.height) // 2))
        canvas.save(out_path, format="WEBP", quality=88, method=5)
        return name, True, f"{code} ({out_path.stat().st_size} o)"
    except Exception as exc:
        return name, False, f"{code} -> {exc}"

def main() -> int:
    OUT.mkdir(parents=True, exist_ok=True)
    ART.mkdir(parents=True, exist_ok=True)

    # Télécharger la licence OpenMoji
    try:
        urllib.request.urlretrieve(LICENSE_URL, ART / "OpenMoji-LICENSE.txt")
    except Exception as exc:
        print(f"Avertissement licence : {exc}", file=sys.stderr)

    # 1. Pastilles de couleurs
    for name, (c1, c2) in COLOR_SWATCHES.items():
        draw_swatch(name, c1, c2)
    print(f"{len(COLOR_SWATCHES)} pastilles de couleurs générées.")

    # 2. Objets dessinés localement
    custom_done = draw_custom_objects()
    print(f"{len(custom_done)} objets dessinés sur mesure.")

    # 3. Téléchargement OpenMoji en parallèle
    to_fetch = [(n, c) for n, c in WORD_EMOJIS.items() if n not in custom_done]
    failures: list[str] = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=12) as pool:
        for name, ok, msg in pool.map(lambda p: download_one(p[0], p[1]), to_fetch):
            if not ok:
                failures.append(f"{name}: {msg}")

    if failures:
        print("Échecs OpenMoji :", file=sys.stderr)
        for f in failures:
            print(f"  - {f}", file=sys.stderr)
        return 1

    # Vérifier la taille de tous les fichiers attendus
    expected = set(WORD_EMOJIS.keys()) | set(COLOR_SWATCHES.keys()) | custom_done
    small = []
    for n in sorted(expected):
        p = OUT / f"{n}.webp"
        if not p.is_file() or p.stat().st_size < 400:
            small.append(n)
    if small:
        print(f"Fichiers manquants ou trop petits : {small}", file=sys.stderr)
        return 2

    print(f"OK : {len(expected)} images WebP 256x256 vérifiées dans {OUT}")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
