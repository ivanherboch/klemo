#!/bin/bash
# objets.sh [dossier taille échantillons] : rend tous les objets, quatre à la fois ; reprend là où il s'était arrêté.
cd "$(dirname "$0")"; out=${1:-out/objets}; size=${2:-400}; n=${3:-24}; mkdir -p "$out"
# Les écrits montrent d'autres objets : ils passent en dernier.
last=$'menu\nposter\nrecipe\nshopping_list\nstory_book'
all=$(env/bin/python objets.py --noms 2>/dev/null | grep -vxF "$last")
for lot in "$all" "$last"; do
  echo "$lot" | while read -r x; do [ -s "$out/$x.png" ] || echo "$x"; done |
    xargs -r -P 4 -n 6 env FILS=1 env/bin/python objets.py "$out" "$size" "$n" 2>&1 | grep -v '^Fra\|Saved\|Time\|^$'
done
