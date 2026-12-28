#!/usr/bin/env python3
"""Lit l'historique que contient un bilan de Klémo (« Aide au développement », « Envoyer le bilan »), enfant par enfant, pour améliorer les jeux et l'apprentissage.

    python3 scripts/historique.py klemo-bilan.txt

Les avis sur les sons, les dessins et les jeux se lisent directement au début du fichier. Un historique d'avant la 0.64.0 (klemo-historique.txt) se lit aussi.

Provisoire, comme `GameHistory` dans l'application. Deux parties :
- le journal, qui remonte à un an : quels savoir-faire reviennent, et au bout de combien de temps ;
- ce qui a été proposé depuis la 0.49.0 : les questions exactes, le besoin auquel répondait chaque jeu, et comment l'enfant l'a vécu (il s'arrête en route, touche trop tôt,
  redemande la consigne, met longtemps à répondre) ; et, depuis la 0.63.0, la consigne entendue et les jeux que les parents ont signalés.
Les chiffres montrent où regarder ; ils ne disent pas pourquoi. Avec un seul enfant et peu de jeux, une différence peut être due au hasard.
"""
import collections
import datetime
import json
import re
import sys
import zoneinfo

NOT_GAMES = ("Look(", "Album(")  # Les petites leçons : rien n'y est demandé.
PAUSE_MS = 10 * 60_000  # Dans le journal, une séance finit quand rien n'est joué pendant dix minutes.


def asked(game):
    """Ce qu'un exercice demande, sans ses pièges ni l'ordre de ses cartes ; voir `Exercise.asks`."""
    question = re.search(r"question=(.*?), (?:showing=.*?, )?answer=(.*?)(?:, cards=|, shown=|\)$)", game)
    if question:
        return game.split("(")[0], question[1], question[2]
    return re.sub(r"\bid=[^,)]*(, )?|(choices|choiceWordIds|tilePool)=\[.*?\]", "", game)


def wait(days):
    for most, words in ((0, "le jour même"), (1, "le lendemain"), (3, "2 ou 3 jours après"), (7, "dans la semaine")):
        if days <= most:
            return words
    return "plus tard"


def returns(title, played):
    """[played] : (séance, jour, ce qui est demandé), dans l'ordre."""
    seen, gaps, again = {}, collections.Counter(), collections.Counter()
    for _, day, what in played:
        if what in seen:
            again[what] += 1
        gaps["jamais vu" if what not in seen else wait((day - seen[what]).days)] += 1
        seen[what] = day
    print(f"  {title} : {len(played)} jeux, {len(seen)} différents")
    print("    " + ", ".join(f"{words} {100 * n / len(played):.0f} %" for words, n in gaps.most_common()))
    for what, n in again.most_common(8):
        print(f"    {n + 1:3} fois : {' | '.join(what)[:140] if isinstance(what, tuple) else what[:140]}")


def by_session(title, played, most=12):
    """[played] : (séance, jour, savoir-faire)."""
    sessions = collections.defaultdict(set)
    for session, _, skill in played:
        sessions[session].add(skill)
    all_of = list(sessions.values())
    common = [len(a & b) / len(b) for a, b in zip(all_of, all_of[1:])]
    print(f"  {title} : {len(all_of)} séances, {len(set().union(*all_of))} savoir-faire")
    if common:
        print(f"    déjà dans la séance d'avant : {100 * sum(common) / len(common):.0f} %")
    often = collections.Counter(skill for skills in all_of for skill in skills)
    print("    présents dans : " + ", ".join(f"{skill} {100 * n / len(all_of):.0f} %" for skill, n in often.most_common(most)))


def share(some, everything):
    return f"{some}/{everything} ({100 * some / everything:.0f} %)"


def lived(lines):
    """Comment l'enfant a vécu les jeux : [lines], tout ce qui a été noté."""
    ends = [line for line in lines if "ends" in line]
    left = [line for line in ends if not line["finished"]]
    if ends:
        print(f"  Séances arrêtées en route : {share(len(left), len(ends))}" + (", à l'exercice " + ", ".join(f"{line['at'] + 1} sur {line['of']}" for line in left[-8:]) if left else ""))
    pages = collections.defaultdict(list)
    for line in lines:
        if "visited" in line:
            pages[line["page"]].append(line["seconds"])
    if pages:
        print("  Pages : " + ", ".join(f"{page} {len(all_of)} fois, {sum(all_of) / 60:.0f} min" for page, all_of in sorted(pages.items(), key=lambda p: -sum(p[1]))))
    games = collections.defaultdict(list)
    for line in lines:
        if "leaves" in line and not line["game"].startswith(NOT_GAMES):
            games[line["skill"]].append(line)
    if games:
        print("  Par savoir-faire : seul / jugés, puis durée moyenne, réflexion (médiane), appuis trop tôt, consignes redemandées")
    for skill, all_of in sorted(games.items(), key=lambda g: -len(g[1])):
        judged = [line["outcome"] for line in all_of if "outcome" in line]
        waits = sorted(line["waitedMs"] / 1000 for line in all_of if "waitedMs" in line)
        n = len(all_of)
        print(
            f"    {skill:18} {n:3} jeux  {judged.count('ALONE'):3}/{len(judged):<3}  {sum(line['seconds'] for line in all_of) / n:4.0f} s  "
            + (f"{waits[len(waits) // 2]:5.1f} s" if waits else "      -")
            + f"  {sum(line.get('early', 0) for line in all_of) / n:4.1f}  {sum(line.get('again', 0) for line in all_of) / n:4.1f}"
        )


def flagged(lines):
    """Les jeux que les parents trouvent mal faits en les revoyant, avec leur question exacte ; pour chaque jeu, seul leur dernier avis compte."""
    said = {line["about"]: line for line in lines if "says" in line}
    games = {line["leaves"]: line for line in lines if "leaves" in line}
    good = sum(line.get("good", False) for line in said.values())
    if good:
        print(f"  Vérifiés et trouvés bien faits : {good}")
    for at, line in sorted(said.items()):
        if at in games and (line["flaws"] or line["comment"]):
            game = games[at]
            print(f"  Signalé : {game['skill']}, {', '.join(line['flaws'] + [line['comment']] * bool(line['comment']))}")
            print(f"    « {game.get('asked', '')} » {game.get('outcome', 'sans avis')}, {game['mistakes']} erreurs : {game['game']}")


def history(text):
    """Dans un bilan, l'historique est la seule ligne qui commence par une accolade ; avant la 0.64.0, il était tout le fichier."""
    for part in (text, *(line for line in text.splitlines() if line.startswith("{"))):
        try:
            data = json.loads(part)
        except json.JSONDecodeError:
            continue
        if isinstance(data, dict) and data.get("format") == "klemo-historique":
            return data
    sys.exit("Ce fichier ne contient pas d'historique de Klémo : il était peut-être éteint.")


def main(path):
    with open(path, encoding="utf-8") as file:
        data = history(file.read())
    zone = zoneinfo.ZoneInfo(data["zone"])

    def day(ms):
        return datetime.datetime.fromtimestamp(ms / 1000, zone).date()

    print(f"Klémo {data['appVersion']}, le {day(data['exportedAt'])}")
    for child, proposed in zip(data["profiles"], data["proposed"]):
        print(f"\n{child['name']}")
        journal, session, last = [], 0, None
        for _, level, skill, at, _, _, item, _ in sorted((g for g in data["games"] if g[0] == child["id"]), key=lambda g: g[3]):
            session += last is not None and at - last > PAUSE_MS
            last = at
            journal.append((session, day(at), skill, item))
        if journal:
            by_session(f"Journal, du {journal[0][1]} au {journal[-1][1]}", [(s, d, skill) for s, d, skill, _ in journal])
            returns("Ce qu'il fallait reconnaître", [(s, d, (skill, item)) for s, d, skill, item in journal if item])

        games, needs, session = [], collections.Counter(), 0
        for line in proposed["lines"]:
            if "opens" in line:
                session += 1
                needs.update(need for _, _, need, _ in line["plan"])
            elif "leaves" in line and not line["game"].startswith(NOT_GAMES):
                games.append((session, day(line["leaves"]), line["skill"], asked(line["game"])))
        if games:
            by_session("Proposé, en détail", [(s, d, skill) for s, d, skill, _ in games])
            print("    besoins : " + ", ".join(f"{need} {n}" for need, n in needs.most_common()))
            returns("Questions", [(s, d, what) for s, d, _, what in games])
        lived(proposed["lines"])
        flagged(proposed["lines"])


if __name__ == "__main__":
    main(sys.argv[1])
