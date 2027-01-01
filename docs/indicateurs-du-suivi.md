# Les indicateurs du suivi, et d'où ils viennent

Le tableau de bord répond à trois questions, dans cet ordre : **où en est mon enfant ? qu'est-ce qui a changé ? que faire maintenant ?**
Tout se calcule sur l'appareil, à partir de ce que Klémo notait déjà (`ChildReport.kt`, `Progress.kt`) ; les phrases sont dans `ReportWords.kt`.

## Ce que disent les sources

| Source | Ce qu'on en a retenu | Lue ? |
|---|---|---|
| [Hattie et ses collègues, 2021](https://www.frontiersin.org/journals/education/articles/10.3389/feduc.2021.645758/full), d'après Hattie et Timperley, 2007 | Un retour utile dit où l'on va, où l'on en est et la suite. C'est « la suite » qui aide le plus. | Oui |
| [Education Endowment Foundation, 2018](https://dera.ioe.ac.uk//32623/1/EEF_Parental_Engagement_Guidance_Report.pdf), p. 19 | Un message aux parents porte mieux s'il est personnel, lié à ce qui s'apprend et positif. Avec les plus jeunes : des activités à faire ensemble. | Oui |
| [Borchers et ses collègues, 2026](https://arxiv.org/pdf/2612.14109), tableaux de bord pour les familles | Une jauge ne parle pas si on ne sait pas à quoi elle se rapporte. Mieux vaut des étapes concrètes, l'erreur précise et l'aide à donner. Étude petite (10 adultes, 16 élèves), avec des collégiens. | Oui |
| Synthèse des acquis de fin de maternelle (arrêté du 31 décembre 2015), décrite par [elle-est-sue.fr](https://elle-est-sue.fr/guide/synthese-des-acquis-fin-de-maternelle/) et par un [mémento de l'académie de Strasbourg](https://cpd67.site.ac-strasbourg.fr/actions/wp-content/uploads/2017/03/Bilan-GS-memento-mars-2017-copie1.pdf) | Trois positions : « ne réussit pas encore », « est en voie de réussite », « réussit souvent ». | Le guide, oui ; le mémento, par un extrait de recherche |
| Carnet de suivi des apprentissages, décrit par [elle-est-sue.fr](https://elle-est-sue.fr/guide/carnet-de-suivi-des-apprentissages-maternelle/) | L'enfant n'est comparé qu'à lui-même, avec des réussites datées. Ni note, ni liste de cases sans commentaire. | Oui |

Eduscol, education.gouv.fr et plusieurs sites d'académies refusaient la lecture automatique ou ne répondaient pas en décembre 2026 : leurs textes n'ont pas été relus directement.

## Ce que Klémo montre

| Indicateur | Question | Calcul | Limite |
|---|---|---|---|
| **Points forts** | Où en est-il ? | Domaines où rien ne résiste et où deux compétences travaillées sur trois au moins réussissent (acquises, ou trois jeux sur quatre du premier coup, sans simplification). À défaut, les plus anciennes acquises. | Il faut deux compétences travaillées, sinon rien n'est dit. |
| **À renforcer** | Où en est-il ? | Compétences que Klémo a dû simplifier et où l'aide reste fréquente, dans l'ordre où il les reprend. | |
| **Position d'un domaine** | Où en est-il ? | Les trois mots de l'école, sur ce qui a été travaillé. | Ce n'est pas la synthèse de l'école : la carte le dit. |
| **Compétences acquises, semaine après semaine** | Qu'est-ce qui a changé ? | Ce qui est acquis aujourd'hui, à la date où cela l'a été. | Une compétence reperdue disparaît aussi des semaines passées : la courbe ne descend donc jamais. |
| **Ne confond plus…** | Qu'est-ce qui a changé ? | Mélangés deux fois au moins, puis chacun reconnu trois fois sans aide, sur deux jours au moins. | Journal des 60 derniers jours. |
| **Sait maintenant sans aide…** | Qu'est-ce qui a changé ? | Deux aides au moins, puis trois réussites sans aide, sur deux jours au moins. | Même journal. |
| **Y arrive bien mieux sans aide** | Qu'est-ce qui a changé ? | Les quatre premiers et les quatre derniers jeux du relevé : au moins trois réussites à la fin, et deux de plus qu'au début. Jamais avec des jeux simplifiés. | Le journal ne note pas la difficulté de chaque jeu. |
| **Toujours su une semaine après** | Qu'est-ce qui a changé ? | Acquis, et encore réussi du premier coup une semaine après (`isSolid`). Une étourderie n'y change rien ; deux de suite, si (0.74.0). | |
| **Cinq étapes** | Que reste-t-il ? | Découvrir ; réussir les jeux de sa classe ; réussir les plus difficiles ; trois jours différents ; s'en souvenir une semaine après. | |
| **Du premier coup, cette semaine** | Est-ce à sa portée ? | Moins de 7 sur 10 : difficile. De 7 à 9 : bonne difficulté. Au-delà : facile. Les seuils du choix des leçons (`SkillBook`). | Toujours donné avec son sens : Klémo règle la difficulté, le nombre seul ne grimpe pas. |

## Ce qui a été écarté

- **Une note, un pourcentage, une moyenne générale** : ils cachent ce qu'il faut travailler.
- **La comparaison avec d'autres enfants ou un âge** : Klémo n'a pas de quoi la faire, et l'école compare l'enfant à lui-même.
- **Le nombre de jours de suite** : il pousse à jouer plus, pas à apprendre mieux.
- **La courbe des réussites du premier coup** : elle reste plate quand tout va bien, puisque Klémo rend les jeux plus difficiles.
- **Une prévision (« saura lire en mars »)** : rien ne la permet, et un suivi de maternelle n'est pas fait pour prédire.
- **La vitesse des réponses** : répondre vite n'est pas mieux savoir.
