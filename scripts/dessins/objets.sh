#!/bin/bash
# objets.sh [dossier taille échantillons] : rend tous les objets, quatre à la fois ; reprend là où il s'était arrêté.
cd "$(dirname "$0")"; out=${1:-out/objets}; size=${2:-400}; n=${3:-24}; mkdir -p "$out"
# Les écrits montrent d'autres objets : ils passent en dernier.
last=$'menu\nposter\nrecipe\nshopping_list\nstory_book'
all=$(env/bin/python objets.py --noms 2>/dev/null | grep -vxF "$last")
for lot in "$all" "$last"; do
  echo "$lot" | while read -r x; do
    # Les portraits, les mots et les longueurs ont leur propre taille.
    case $x in avatar_*) z=320 ;; mot_*) z=640 ;; longueur_scarf_*) z=1600 ;; longueur_*) z=256 ;; *) z=$size ;; esac
    [ -s "$out/$x.png" ] || echo "$z $n $x"
  done | xargs -r -P 4 -L 1 env FILS=1 env/bin/python objets.py "$out" 2>&1 | grep -v '^Fra\|Saved\|Time\|^$'
done
