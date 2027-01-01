"""La carte des niveaux : estime d'après les réponses l'aisance de chaque enfant et la dureté de chaque question, puis cherche les questions mal faites. carte.py [nom] [ps|ms|gs|cp]

Modèle de Rasch, corrigé de la chance : P(juste du premier coup) = c + (1 - c) × s(aisance de l'enfant - dureté de la leçon et de la question), où c vaut 1 sur le nombre de cartes.
Le simulateur connaît les vraies réponses : on peut donc vérifier ce que la carte devine, ce qu'aucun historique réel ne permet."""
import sys

import numpy as np
import pandas as pd
from scipy.optimize import minimize

from mesurer import CHILD, LEVELS, games, table

DIFFICULTY = {'EASY': -1., 'NORMAL': 0., 'HARD': 1.}
# Assez de réponses pour juger une question.
ENOUGH = 30


def logistic(x):
    return 1 / (1 + np.exp(-x))


def estimate(g):
    """Aisance par enfant et par semaine, son écart dans chaque leçon, dureté des leçons et des questions : le plus vraisemblable, retenu par des a priori (maximum a posteriori)."""
    kid = g[CHILD].astype(str).agg('/'.join, axis=1)
    codes = [pd.factorize(kid + '/' + ((g.jour - 1) // 7).astype(str)), pd.factorize(kid + '/' + g.lecon), pd.factorize(g.lecon), pd.factorize(g.question)]
    sizes = [len(names) for _, names in codes] + [1]
    at = np.cumsum([0] + sizes)
    index = [code + start for (code, _), start in zip(codes, at)]
    signs = [1, 1, -1, -1]
    right, guess, level = g.reussi.to_numpy(float), g.hasard.to_numpy(), g.difficulte.map(DIFFICULTY).to_numpy()
    prior = np.concatenate([np.full(n, 1 / spread ** 2) for n, spread in zip(sizes, (1.5, .8, 1., .7, .5))])
    mean = np.zeros(at[-1]); mean[-1] = .5

    def loss(x):
        knows = logistic(sum(sign * x[i] for sign, i in zip(signs, index)) - x[-1] * level)
        p = np.clip(guess + (1 - guess) * knows, 1e-6, 1 - 1e-6)
        slope = (right - p) / (p * (1 - p)) * (1 - guess) * knows * (1 - knows)
        gradient = prior * (x - mean)
        for sign, i in zip(signs, index):
            gradient -= sign * np.bincount(i, slope, len(x))
        gradient[-1] += (slope * level).sum()
        return -(right * np.log(p) + (1 - right) * np.log(1 - p)).sum() + .5 * (prior * (x - mean) ** 2).sum(), gradient

    found = minimize(loss, mean, jac=True, method='L-BFGS-B', options={'maxiter': 250}).x
    knows = logistic(sum(sign * found[i] for sign, i in zip(signs, index)) - found[-1] * level)
    return pd.Series(found[at[2]:at[3]], codes[2][1]), pd.Series(found[at[3]:at[4]], codes[3][1]), knows


def main(name='essai', *levels):
    asked = table(name, 'questions').drop_duplicates('question').drop(columns='lecon')
    every = games(name, 'cartes', 'difficulte').merge(asked, on='question')
    every['hasard'] = np.where(every.cartes > 4, 1 / 3, np.where(every.cartes > 0, 1 / every.cartes.clip(lower=1), .05))
    for level in levels or LEVELS:
        g = every[every.classe == level].reset_index(drop=True)
        lessons, questions, knows = estimate(g)
        print(f'\n{LEVELS[level]} : {len(g)} réponses. Ce que la carte devine et ce que l\'enfant sait vraiment : corrélation {np.corrcoef(knows, g.sait)[0, 1]:.2f}')
        print('  Leçons les plus dures :', ', '.join(f'{a} {b:+.1f}' for a, b in lessons.sort_values(ascending=False).head(6).items()))
        seen = g.groupby('question').agg(fois=('reussi', 'size'), mal_faite=('mal_faite', 'first'), lecon=('lecon', 'first'), enonce=('enonce', 'first'))
        seen['durete'] = questions
        seen = seen[seen.fois >= ENOUGH].sort_values('durete', ascending=False)
        bad = int(seen.mal_faite.sum())
        print(f'  Questions rendues mal faites exprès : {bad} sur {len(seen)}. Parmi les {bad} plus suspectes, on en retrouve {int(seen.head(bad).mal_faite.sum())}.')
        for row in seen.head(5).itertuples():
            print(f"    {row.durete:+.1f}  {row.lecon} : {row.enonce}{'  (mal faite exprès)' if row.mal_faite else ''}")


if __name__ == '__main__':
    main(*sys.argv[1:])
