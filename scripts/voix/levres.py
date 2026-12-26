"""Note, pour chaque son de Léo, la forme de ses lèvres à chaque instant : `levres.bin`, que lit Lips.kt.

    python levres.py faire            tous les sons du paquet (reprend là où il s'était arrêté)
    python levres.py faire 0 3        le premier tiers seulement, pour travailler à trois
    python levres.py ranger           réunit les notes et écrit app/src/main/assets/voix/levres.bin
    python levres.py voir "maman."    montre les lèvres d'un texte, à côté de la force du son

Un auditeur (le premier d'oreilles.py) dit quel son du français il entend, toutes les 20 ms : les lèvres suivent ce que Clara prononce vraiment, pas ce qui est écrit.
Les notes attendent dans KLEMO_LEVRES (un dossier hors du dépôt), par empreinte du son : après un nouvel enregistrement, seul celui-là est à refaire.
"""
import hashlib, os, sys, tempfile, unicodedata
import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import voix
from oreilles import AUDITEURS, Oreille, classe

NOTES = os.environ.get("KLEMO_LEVRES", os.path.join(tempfile.gettempdir(), "klemo-levres"))
SORTIE = os.path.join(voix.VOIX, "levres.bin")
PAS = 320  # 20 ms à 16 000 Hz, le pas de l'auditeur
FIN = 0xFF

# Les formes, dans l'ordre de Lips.kt. À chacune, les sons qui la demandent.
FORMES = ["", "pbm", "fv", "aɑ", "ɛ", "eij", "ɔœ", "o", "uwyɥ", "øə", "ʃʒ", "sz", "tdnlɲ", "kgʁrŋ"]
NOMS = ["repos", "fermée", "dents", "a", "è", "i", "o ouvert", "o", "ou", "e", "ch", "s", "langue", "gorge"]
FERMEE = 1
TROU = 6
FORME = {son: i for i, sons in enumerate(FORMES) for son in sons}
FORME.update({"ɒ": 3, "ʌ": 3, "ɪ": 5, "ʊ": 8, "ɡ": 13, "h": 13})
NASALE = {6: 7}  # « on » s'arrondit plus que « o » ouvert
ecarts = 0


def forme(son):
    """[son] : un son de la liste, avec son accent nasal s'il en a un."""
    f = FORME.get(son[0], 0)
    return NASALE.get(f, f) if "\u0303" in son else f


def decouper(attendu):
    """« mamɑ̃ » devient [« m », « a », « m », « ɑ̃ »], sans rien perdre de la différence entre « o » et « ɔ »."""
    out = []
    for c in unicodedata.normalize("NFD", attendu.replace(" ", "")):
        if c == "\u0303" and out:
            out[-1] += c
        elif c in FORME:
            out.append(c)
    return out


def seize(octets):
    """Un son du paquet, à 16 000 Hz."""
    with tempfile.NamedTemporaryFile(suffix=".ogg") as f:
        voix.ecrire_ogg(voix.deranger(octets), f.name)
        return np.frombuffer(voix.ffmpeg(None, "-i", f.name, "-f", "f32le", "-ar", "16000", "-ac", "1", "-"), np.float32)


def chemin(l, ids):
    """Où tombe chacun des sons attendus [ids] dans les probabilités [l] : le chemin le plus probable (Viterbi), 0 voulant dire « rien de nouveau »."""
    etats = [0] + [x for i in ids for x in (i, 0)]
    n, m = len(l), len(etats)
    score = np.full(m, -np.inf)
    score[0], score[1] = l[0, 0], l[0, etats[1]]
    venu = np.zeros((n, m), np.int8)
    e = np.array(etats)
    saute = np.array([k >= 2 and e[k] != 0 and e[k] != e[k - 2] for k in range(m)])
    for t in range(1, n):
        un = np.concatenate([[-np.inf], score[:-1]])
        deux = np.where(saute, np.concatenate([[-np.inf, -np.inf], score[:-2]]), -np.inf)
        choix = np.stack([score, un, deux])
        venu[t] = choix.argmax(0)
        score = choix.max(0) + l[t, e]
    k = m - 1 if score[m - 1] > score[m - 2] else m - 2
    total, places = score[k], {}
    for t in range(n - 1, -1, -1):
        if k % 2:
            places.setdefault(k // 2, []).append(t)
        k -= int(venu[t, k])
    return total, [(min(places[i]), max(places[i])) for i in range(len(ids))]


def entendus(oreille, x, attendu):
    """[(forme, premier pas, dernier pas)] : où chaque son se fait entendre. L'auditeur ne le signale que là où il en est sûr, d'un pas ou deux."""
    silence = np.zeros(3200, np.float32)
    son = np.concatenate([silence, x * (0.1 / max(1e-4, np.sqrt((x[np.abs(x) > 0.02 * np.abs(x).max()] ** 2).mean()))), silence]).astype(np.float32)
    l = oreille.probabilites(son).numpy()
    avant = len(silence) // PAS
    libre = [oreille.noms[i] for i in l.argmax(1)]
    if attendu:
        # Un son à la fois, chacun avec ses numéros : une voyelle nasale en a deux.
        ids, a_qui = [], []
        for i, s in enumerate(attendu):
            for n in oreille.numeros([classe(s)]):
                ids.append(n)
                a_qui.append(i)
        total, places = chemin(l, ids)
        if l.max(1).sum() - total < 12 + 0.5 * len(ids):
            out = {}
            for i, (a, b) in zip(a_qui, places):
                out[i] = (forme(attendu[i]), min(a, out[i][1]) if i in out else a, b)
            return [(f, max(0, a - avant), max(0, b - avant)) for f, a, b in out.values() if f]
        global ecarts
        ecarts += 1
    out = []
    for i, s in enumerate(libre):
        if s == "~" and out:
            f, a, _ = out[-1]
            out[-1] = (NASALE.get(f, f), a, i)
        elif s and FORME.get(s[0]):
            if out and out[-1][0] == FORME[s[0]] and out[-1][2] == i - 1:
                out[-1] = (FORME[s[0]], out[-1][1], i)
            else:
                out.append((FORME[s[0]], i, i))
    return [(f, max(0, a - avant), max(0, b - avant)) for f, a, b in out]


def formes(oreille, x, attendu):
    """La forme des lèvres, tous les 20 ms."""
    n = -(-len(x) // PAS)
    force = np.array([np.sqrt((x[i * PAS:(i + 1) * PAS] ** 2).mean() + 1e-12) for i in range(n)])
    fort = force > 0.05 * force.max()
    out = np.zeros(n, np.uint8)
    sons = [(f, min(a, n - 1), min(b, n - 1)) for f, a, b in entendus(oreille, x, attendu)]
    for k, (f, a, b) in enumerate(sons):
        # Chaque son va jusqu'à mi-chemin du suivant ; au bord d'un silence, tant qu'on l'entend encore.
        debut = (sons[k - 1][2] + a + 1) // 2 if k else 0
        fin = (b + sons[k + 1][1] + 1) // 2 if k + 1 < len(sons) else n
        while debut < a and not fort[debut:a].all():
            debut += 1
        while fin > b + 1 and not fort[b + 1:fin].all():
            fin -= 1
        # Les lèvres se préparent un peu avant qu'on les entende.
        if debut == 0 or (k and debut > sons[k - 1][2] + 1 and not fort[debut - 1]):
            debut = max(0, debut - 2)
        out[debut:fin] = f
    # Un trou plus court que TROU n'est pas une pause : la bouche passe d'un son à l'autre sans revenir au repos.
    i = 0
    while i < n:
        j = i
        while j < n and out[j] == 0:
            j += 1
        if 0 < i < j < n and j - i <= TROU:
            out[i:j] = [out[j] if out[j] == FERMEE or 2 * (k - i) >= j - i else out[i - 1] for k in range(i, j)]
        i = max(j, i + 1)
    # « p », « b », « m » : les lèvres se touchent là où le son est le plus faible, et assez longtemps pour qu'on le voie.
    for f, a, b in sons:
        if f == FERMEE:
            zone = range(max(0, a - 2), min(n, b + 3))
            milieu = min(zone, key=lambda i: force[i])
            # Au tout début, elles étaient déjà fermées : elles s'ouvrent aussitôt.
            out[max(0, milieu - 1):milieu + (3 if a > 2 else 1)] = f
    return out


def coder(f):
    """Un octet par forme : laquelle, puis combien de fois 20 ms, moins un. FIN termine le son."""
    out, i = bytearray(), 0
    while i < len(f):
        j = i
        while j < len(f) and f[j] == f[i] and j - i < 16:
            j += 1
        out.append(int(f[i]) << 4 | j - i - 1)
        i = j
    return bytes(out) + bytes([FIN])


def note(octets):
    return os.path.join(NOTES, hashlib.sha1(octets).hexdigest())


def main():
    quoi = sys.argv[1]
    paquet = voix.lire_paquet()
    sons = [s for s in paquet.values() if s is not None]
    attendus = {paquet.get(l[0]): decouper(l[2]) for l in voix.liste() if len(l) > 2}
    os.makedirs(NOTES, exist_ok=True)
    if quoi == "faire":
        part, parts = (int(sys.argv[2]), int(sys.argv[3])) if len(sys.argv) > 3 else (0, 1)
        reste = [s for s in sons[part::parts] if not os.path.exists(note(s))]
        oreille = Oreille(AUDITEURS[0]) if reste else None
        for i, s in enumerate(reste):
            code = coder(formes(oreille, seize(s), attendus.get(s)))
            with open(note(s) + ".tmp", "wb") as f:
                f.write(code)
            os.replace(note(s) + ".tmp", note(s))
            if i % 100 == 0:
                print(i, "/", len(reste), flush=True)
        print("fini,", ecarts, "sons dits autrement que prévu")
    elif quoi == "ranger":
        with open(SORTIE, "wb") as f:
            for s in sons:
                f.write(open(note(s), "rb").read())
        print(len(sons), "sons,", os.path.getsize(SORTIE), "octets")
    elif quoi == "voir":
        oreille = Oreille(AUDITEURS[0])
        for texte in sys.argv[2:]:
            x = seize(paquet[texte])
            f = formes(oreille, x, attendus.get(paquet[texte]))
            print(texte, f"{len(x) / 16000:.2f} s")
            for i, k in enumerate(f):
                print(f"{i * 20:5} ms  {NOMS[k]:9} {'#' * int(60 * np.sqrt((x[i * PAS:(i + 1) * PAS] ** 2).mean()) / 0.25)}")


if __name__ == "__main__":
    main()
