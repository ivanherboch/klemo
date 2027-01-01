"""Mesure les parties simulées : mesurer.py [nom] pour une version, mesurer.py avant après… pour comparer les suivantes à la première. Voir README.md."""
import glob
import os
import sys

import numpy as np
import pandas as pd

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sorties')
LEVELS = {'ps': 'Petite section', 'ms': 'Moyenne section', 'gs': 'Grande section', 'cp': 'CP'}
CHILD = ['classe', 'caractere', 'tirage']
# Combien de jeux avant qu'une question lassante se remarque, et combien de fois elle est alors revenue.
MANY_GAMES, TOO_OFTEN = 8, 2.5
pd.set_option('display.width', 220, 'display.max_columns', 40, 'display.max_rows', 200)


def table(name, kind, columns=None):
    files = sorted(glob.glob(os.path.join(OUT, name, 'p*', f'{kind}.tsv.gz')))
    if not files:
        sys.exit(f"Rien dans {os.path.join(OUT, name)} : lancer d'abord simuler.sh {name}")
    return pd.concat((pd.read_csv(f, sep='\t', quoting=3, keep_default_na=False, usecols=columns, dtype={'question': str}) for f in files), ignore_index=True)


def games(name, *more):
    g = table(name, 'jeux', CHILD + ['jour', 'seance', 'rang', 'lecon', 'question', 'issue', 'sait', 'reprise', *more])
    g = g[g.issue != ''].reset_index(drop=True)
    g['reussi'] = g.issue == 'ALONE'
    return g


def last_states(name):
    s = table(name, 'etats')
    return s[(s.geste == 0) & (s.jour == s.jour.max())].copy()


def children(name):
    """Une ligne par enfant : ce que ces jours lui ont donné."""
    g = games(name)
    g['trop_facile'], g['trop_dur'], g['a_sa_portee'] = g.sait > .9, g.sait < .4, g.sait.between(.5, .9)
    r = g.groupby(CHILD)[['reussi', 'trop_facile', 'trop_dur', 'a_sa_portee']].mean()
    # Une séance dure : au moins quatre jeux sur dix ratés du premier coup.
    r['seances_dures'] = (g.groupby(CHILD + ['seance']).reussi.mean() <= .6).groupby(CHILD).mean()
    first = g[g.reprise == 0].sort_values(CHILD + ['seance', 'rang'], kind='stable')
    since = first.jour - first.groupby(CHILD + ['question']).jour.shift()
    r['revu_en_7_jours'] = (since <= 7).groupby([first[c] for c in CHILD]).mean()
    s = last_states(name)
    s['vu'], s['su'], s['faux'] = s.jeux > 0, s.maitrise > 1.4, (s.acquis == 1) & (s.maitrise < .4)
    by = s.groupby(CHILD)
    r['lecons_vues'], r['acquis'], r['vraiment_su'] = by.vu.mean(), by.acquis.mean(), by.su.mean()
    r['acquis_a_tort'] = by.faux.sum() / by.acquis.sum().clip(lower=1)
    return r


def by_level(t):
    return t.groupby('classe').mean().loc[[k for k in LEVELS if k in t.index.levels[0]]].rename(index=LEVELS)


def describe(name):
    t = children(name)
    print(f'{len(t)} enfants, {last_states(name).jour.max()} jours chacun\n\nPar classe'); print(by_level(t).T.round(3).to_string())
    print('\nPar caractère, du plus au moins à l\'aise'); print(t.groupby('caractere').mean().sort_values('reussi', ascending=False).round(2).to_string())
    s = last_states(name)
    s['vu'] = s.jeux > 0
    print('\nLeçons qu\'un enfant sur quatre au plus a vues')
    for level, label in LEVELS.items():
        seen = s[s.classe == level].groupby('lecon').vu.mean().sort_values()
        print(f'  {label} :', ', '.join(f'{a} {100 * b:.0f} %' for a, b in seen[seen < .25].items()) or 'aucune')
    g = games(name)
    print(f'\nLeçons répétitives : {MANY_GAMES} jeux au moins par enfant, et chaque question posée {TOO_OFTEN} fois ou plus en moyenne')
    for level, label in LEVELS.items():
        own = g[g.classe == level].groupby(['lecon'] + CHILD).question.agg(['size', 'nunique']).groupby('lecon').mean()
        own['fois'] = own['size'] / own['nunique']
        worst = own[(own['size'] >= MANY_GAMES) & (own.fois >= TOO_OFTEN)].sort_values('fois', ascending=False)
        print(f'  {label} :', ', '.join(f"{a} {r['size']:.0f} jeux pour {r['nunique']:.0f} questions" for a, r in worst.iterrows()) or 'aucune')


def compare(before, *others):
    """Les mêmes enfants, avant et après. « = » : l'écart peut n'être que du hasard (intervalle à 95 %, enfants retirés au sort)."""
    old, rng = children(before), np.random.default_rng(1)
    shown = {before: old.mean().round(3).astype(str)}
    for name in others:
        new = children(name)
        gap = (new - old).dropna(how='all').to_numpy()
        low, high = np.nanpercentile([np.nanmean(gap[rng.integers(0, len(gap), len(gap))], axis=0) for _ in range(400)], [2.5, 97.5], axis=0)
        shown[name] = [f'{m:.3f} ' + ('+' if l > 0 else '-' if h < 0 else '=') for m, l, h in zip(new.mean(), low, high)]
    print(pd.DataFrame(shown).to_string())
    print(); print(pd.concat({n: by_level(children(n)) for n in (before, others[-1])}).round(3).T.to_string())


if __name__ == '__main__':
    names = sys.argv[1:] or ['essai']
    describe(names[0]) if len(names) == 1 else compare(*names)
