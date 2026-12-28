"""Fait lire à la voix choisie (STYLE : Clara) ce que dit Léo, garde la meilleure prise de chaque texte et la range dans l'application.

    python voix.py manque                     les lignes de liste.tsv qui n'ont pas encore de son
    python voix.py faire                      les enregistre
    python voix.py refaire "bille." "huit,"   recommence ces sons-là, après avoir changé leur ligne dans liste.tsv
    python voix.py poser "sss," sss.wav 0.5   range un son déjà prêt, à ce volume : les sons tenus (voir README.md)
    python voix.py ecouter "bille." sortie.ogg   sort un son du paquet, pour l'écouter

Une ligne de liste.tsv : le texte de l'application (dernier signe : le ton), ce que la voix lit, les sons attendus.
Plusieurs orthographes se séparent par « | » : la plus juste gagne. Sans sons attendus, les deux auditeurs doivent s'accorder entre eux.
"""
import collections, difflib, json, os, re, struct, subprocess, sys
import numpy as np

ICI = os.path.dirname(os.path.abspath(__file__))
VOIX = os.path.join(ICI, "../../app/src/main/assets/voix")
LISTE = os.path.join(ICI, "liste.tsv")
HZ = 48000
VITESSE = 0.84  # Clara parle vite : à 0,92, elle dit une phrase 15 % plus vite qu'Alice, à qui l'enfant était habitué
STYLE = "F2"  # Clara, parmi les voix de Supertonic 3 ; Recordings.VOICE_NAME montre son nom aux parents
PRISES = 6
PAUSE = 0.26  # en secondes : la pause qui empêche une liaison (« comme dans… avion ») ne doit pas casser la phrase
BONNE = 1.5  # les deux auditeurs entendent ce qui est attendu, ou presque : inutile de chercher mieux pour une phrase


# --- Le paquet de sons -------------------------------------------------------------------------------------------------------------------

def lire_paquet():
    """{texte: octets}, dans l'ordre ; un texte sans taille partage le son du précédent."""
    octets = open(os.path.join(VOIX, "leo.bin"), "rb").read()
    out, a, dernier = collections.OrderedDict(), 0, b""
    for ligne in open(os.path.join(VOIX, "leo.txt"), encoding="utf-8").read().splitlines():
        texte, _, taille = ligne.partition("\t")
        if taille:
            dernier = octets[a:a + int(taille)]
            a += int(taille)
            out[texte] = dernier
        else:
            out[texte] = None
    return out


def ecrire_paquet(sons_):
    with open(os.path.join(VOIX, "leo.txt"), "w", encoding="utf-8") as t, open(os.path.join(VOIX, "leo.bin"), "wb") as b:
        for texte, son in sons_.items():
            t.write(texte + ("" if son is None else f"\t{len(son)}") + "\n")
            b.write(son or b"")


def ranger(paquets):
    """Chaque paquet Opus est précédé de sa taille : un octet, ou deux au-delà de 251."""
    out = bytearray()
    for p in paquets:
        n = len(p)
        out += bytes([n]) if n < 252 else bytes([252 + n % 4, (n - 252 - n % 4) // 4])
        out += p
    return bytes(out)


def deranger(octets):
    out, a = [], 0
    while a < len(octets):
        n = octets[a]
        a += 1
        if n >= 252:
            n += 4 * octets[a]
            a += 1
        out.append(octets[a:a + n])
        a += n
    return out


def ffmpeg(entree, *options):
    return subprocess.run(["ffmpeg", "-v", "error", *options], input=entree, capture_output=True, check=True).stdout


def en_opus(son, debit):
    """Les paquets Opus de 20 ms de [son], sortis de leur fichier Ogg."""
    ogg = ffmpeg(son.astype(np.float32).tobytes(), "-f", "f32le", "-ar", str(HZ), "-ac", "1", "-i", "-", "-c:a", "libopus", "-b:a", f"{debit}k",
                 "-compression_level", "10", "-frame_duration", "20", "-f", "ogg", "-")
    out, paquet, a = [], b"", 0
    while a < len(ogg):
        n = ogg[a + 26]
        q = a + 27 + n
        for s in ogg[a + 27:a + 27 + n]:
            paquet += ogg[q:q + s]
            q += s
            if s < 255:
                out.append(paquet)
                paquet = b""
        a = q
    return out[2:]


# --- Les prises --------------------------------------------------------------------------------------------------------------------------

def energie(w, pas):
    return np.array([np.sqrt((w[i:i + pas] ** 2).mean()) for i in range(0, max(1, len(w) - pas), pas)])


def morceaux(w, hz):
    """Ce qui est dit, coupé aux silences d'au moins 0,13 seconde. Un « f » ou un « s » commence tout doucement : on le garde en entier."""
    pas = hz // 100
    e = energie(w, pas)
    fort = np.where(e > 0.06 * e.max())[0]
    out = []
    for i in fort:
        if out and i - out[-1][1] <= 13:
            out[-1][1] = i
        else:
            out.append([i, i])
    bords = [-5] + [x for m in out for x in m] + [len(e) + 4]
    for k, m in enumerate(out):
        debut, fin = max(m[0] - 15, bords[2 * k] + 5), min(m[1] + 15, bords[2 * k + 3] - 5)
        while m[0] > debut and e[m[0] - 1] > 0.02 * e.max():
            m[0] -= 1
        while m[1] < fin and e[m[1] + 1] > 0.02 * e.max():
            m[1] += 1
    return [w[max(0, (a - 4) * pas):(b + 7) * pas] for a, b in out if b - a >= 6]


def finir(w, ton):
    """Coupe les silences, égalise le volume, adoucit les bords. Un morceau en suspens s'enchaîne : presque rien après lui."""
    e = energie(w, 480)
    fort = np.where(e > e.max() * 0.025)[0]
    w = w[max(0, (fort[0] - 1) * 480):(fort[-1] + (4 if ton == "," else 9)) * 480]
    w = w * (0.13 / np.sqrt((w[np.abs(w) > 0.05 * np.abs(w).max()] ** 2).mean()))
    w = w * min(1, 0.9 / np.abs(w).max())
    w[:240] *= np.linspace(0, 1, 240)
    w[-960:] *= np.linspace(1, 0, 960)
    return w


def resserrer(w):
    """Ramène chaque silence du milieu à PAUSE au plus, en retirant son centre."""
    muet = energie(w, 480) < energie(w, 480).max() * 0.02
    garder, a = np.ones(len(w), bool), 0
    while a < len(muet):
        b = a
        while b < len(muet) and muet[b] == muet[a]:
            b += 1
        trop = (b - a) * 480 - int(PAUSE * HZ)
        if muet[a] and 0 < a and b < len(muet) and trop > 0:
            milieu = (a + b) * 240
            garder[milieu - trop // 2:milieu + trop - trop // 2] = False
        a = b
    return w[garder]


def lecteur():
    """Une fonction qui lit un texte : (texte, graine, vitesse) → son à HZ."""
    from scipy.signal import resample_poly
    from supertonic import TTS
    modele = os.environ.get("KLEMO_SUPERTONIC")
    moteur = TTS(model_dir=modele, auto_download=False) if modele else TTS()
    style = moteur.get_voice_style(STYLE)

    def lire(texte, graine, vitesse):
        np.random.seed(graine)
        son, duree = moteur.model([texte], style, 8, vitesse, "fr")
        son = np.asarray(son[0]).reshape(-1)[:int(float(np.ravel(duree)[0]) * moteur.sample_rate)]
        return resample_poly(son, HZ // 300, moteur.sample_rate // 300).astype(np.float32)
    return lire


def defaut(entendus, voulus):
    """Ce qu'on reproche à une prise : les regrets des deux auditeurs, et surtout chaque « z » entendu en trop, une liaison fautive (« dans z-avion »)."""
    return sum(regret + 3 * max(0, "".join(mots).count("z") - voulus.count("z")) for regret, mots in entendus)


def meilleure(ligne, lire, contexte):
    from scipy.signal import resample_poly
    from oreilles import ecouter, sons
    texte, orthographes, attendus = ligne
    ton, voulus = texte[-1], sons(attendus)
    seul = " " not in texte and 0 < len(voulus) <= 4
    essais = []
    for g in range(PRISES):
        for o in orthographes.split("|"):
            phrase = o + (" " if ton in "!?" else "") + ton
            essais.append((phrase, g, [0.87, 0.93, 0.82][g % 3] if seul else VITESSE, False))
            if seul:
                essais.append((f"Écoute bien le mot que je dis : {o}. Très bien !", g, 0.87, True))
    prises = []
    for phrase, graine, vitesse, porteuse in essais:
        w = lire(phrase, graine, vitesse)
        if porteuse:
            m = morceaux(w, HZ)
            if len(m) != 3:
                continue
            w = m[1]
        court = resample_poly(w, 1, 3).astype(np.float32)
        prises.append((phrase, w, ecouter(court, voulus, *contexte), len(court) / 16000))
        # Un son seul s'écoute mal : on ne s'arrête qu'à une prise sans aucun défaut, que rien ne peut battre.
        if voulus and defaut(prises[-1][2], voulus) <= (0 if seul else BONNE):
            break
    if not voulus:
        # Prénom : la prise la plus proche de ce que les auditeurs entendent le plus souvent.
        tous = [h for p in prises for _, h in p[2]]
        note = lambda p: -sum(difflib.SequenceMatcher(None, h, k).ratio() for _, h in p[2] for k in tous)
    else:
        note = lambda p: defaut(p[2], voulus)
    p = min(prises, key=note)
    print(f"{texte}\t« {p[0]} »\t{p[2]}\t{p[3]:.2f} s", flush=True)
    son = finir(p[1].copy(), ton)
    if "…" in p[0] or " : " in p[0]:
        son = resserrer(son)
    return ranger(en_opus(son, 56 if seul else 24))


# --- Les commandes ---------------------------------------------------------------------------------------------------------------------------

def liste():
    return [l.split("\t") for l in open(LISTE, encoding="utf-8").read().splitlines() if l]


def sans_accent(s):
    import unicodedata as U
    return "".join(c for c in U.normalize("NFD", s) if not U.combining(c))


def main():
    commande, *mots = sys.argv[1:] or ["aide"]
    if commande == "ecouter":
        son = deranger(lire_paquet()[mots[0]])
        return ecrire_ogg(son, mots[1])
    if commande == "poser":
        son = np.frombuffer(ffmpeg(open(mots[1], "rb").read(), "-i", "-", "-f", "f32le", "-ar", str(HZ), "-ac", "1", "-"), np.float32)
        paquet = lire_paquet()
        paquet[mots[0]] = ranger(en_opus(finir(son, mots[0][-1]) * float(mots[2]), 56))
        return ecrire_paquet(paquet)
    if commande not in ("manque", "faire", "refaire"):
        return print(__doc__)
    paquet = lire_paquet()
    a_faire = [l for l in liste() if (l[0] in mots if commande == "refaire" else l[0] not in paquet)]
    inconnus = set(mots) - {l[0] for l in a_faire}
    if inconnus:
        sys.exit(f"Absents de liste.tsv : {sorted(inconnus)}")
    if commande == "manque":
        return print("\n".join(l[0] for l in a_faire) or "Tout est enregistré.")
    from scipy.signal import resample_poly
    lire = lecteur()
    contexte = [finir(lire(t, 1, VITESSE), ".")[::1] for t in ("Écoute bien.", "Voilà.")]
    contexte = [resample_poly(w, 1, 3).astype(np.float32) for w in contexte]
    contexte = [w / np.sqrt((w ** 2).mean()) * 0.1 for w in contexte]
    for ligne in a_faire:
        son = meilleure(ligne, lire, contexte)
        if paquet.get(ligne[0], b"") is None:
            del paquet[ligne[0]]  # il partageait le son d'un autre texte : il a maintenant le sien, rangé à la fin
        paquet[ligne[0]] = son
        if not ligne[2]:
            paquet.setdefault(sans_accent(ligne[0]), None)
        ecrire_paquet(paquet)


def ecrire_ogg(paquets, fichier):
    """Un fichier Ogg que n'importe quel lecteur ouvre (même emballage qu'OggOpus.kt)."""
    table = []
    for i in range(256):
        c = i << 24
        for _ in range(8):
            c = ((c << 1) ^ 0x04C11DB7) if c & 0x80000000 else c << 1
        table.append(c & 0xFFFFFFFF)

    def page(contenu, drapeau, position, numero):
        tailles = b"".join(b"\xff" * (len(p) // 255) + bytes([len(p) % 255]) for p in contenu)
        o = bytearray(b"OggS" + struct.pack("<BBqIIIB", 0, drapeau, position, 1, numero, 0, len(tailles)) + tailles + b"".join(contenu))
        c = 0
        for x in o:
            c = ((c << 8) & 0xFFFFFFFF) ^ table[(c >> 24) ^ x]
        o[22:26] = struct.pack("<I", c)
        return bytes(o)
    with open(fichier, "wb") as f:
        f.write(page([b"OpusHead" + struct.pack("<BBHIhB", 1, 1, 312, HZ, 0, 0)], 2, 0, 0))
        f.write(page([b"OpusTags" + struct.pack("<I", 5) + b"Klemo" + struct.pack("<I", 0)], 0, 0, 1))
        for i, p in enumerate(paquets):
            f.write(page([p], 4 if i == len(paquets) - 1 else 0, (i + 1) * 960, i + 2))


if __name__ == "__main__":
    main()
