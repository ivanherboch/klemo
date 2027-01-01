#!/bin/bash
# simuler.sh [nom] [tirages=12] [jours=30] [durs=<fichier>] [monde=plat|lent|oubli|masse|marches|ecole] [parfait] : fait jouer les enfants virtuels ; voir README.md
# VERSION=v0.68.0 simuler.sh … : avec les règles de cette version, au lieu de celles du dossier de travail.
set -e
here=$(cd "$(dirname "$0")" && pwd); repo=$here/../..; out=$here/sorties
name=${1:-essai}; draws=${2:-12}; shift $(($# < 2 ? $# : 2))
content=app/src/main/java/com/ivanherboch/klemo/content
kotlin=$(sed -n 's/^kotlin *= *"\(.*\)"/\1/p' "$repo/gradle/libs.versions.toml")
mkdir -p "$out/lib"

# Le compilateur Kotlin, pris dans le cache de Gradle, ou téléchargé.
jar() {
    local to="$out/lib/$2-$3.jar" found
    [ -f "$to" ] && return
    found=$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2" -name "$2-$3.jar" 2>/dev/null | head -1)
    if [ -n "$found" ]; then cp "$found" "$to"; else curl -fsSL -o "$to" "https://repo1.maven.org/maven2/${1//.//}/$2/$3/$2-$3.jar"; fi
}
for module in kotlin-compiler-embeddable kotlin-stdlib kotlin-script-runtime kotlin-daemon-embeddable; do jar org.jetbrains.kotlin $module "$kotlin"; done
jar org.jetbrains.kotlin kotlin-reflect 1.6.10
jar org.jetbrains.intellij.deps trove4j 1.0.20200330
jar org.jetbrains.kotlinx kotlinx-coroutines-core-jvm 1.8.0
jar org.jetbrains annotations 13.0

# Les règles de l'application, telles quelles : seules les images, qui ont besoin d'Android, sont remplacées par des numéros.
src=$out/$name/source; rm -rf "${out:?}/$name"; mkdir -p "$src"
if [ -n "$VERSION" ]; then git -C "$repo" archive "$VERSION" $content | tar -x -C "$src" --strip-components=8; else cp "$repo/$content"/*.kt "$src/"; fi
cp "$here/Enfants.kt" "$here/Simulateur.kt" "$src/"
# Avant la 0.74.0, le carnet ne recevait que les réussites du jour.
grep -q 'GameTrace>.today(' "$src/Journal.kt" || sed -i 's/today = journal.today(from)/aloneToday = journal.aloneToday(from)/' "$src/Simulateur.kt"
{
    echo "package com.ivanherboch.klemo"; echo "object R { object drawable {"
    grep -oh 'R\.drawable\.[a-z0-9_]*' "$src"/*.kt | sort -u | sed 's/R\.drawable\.//' | awk '{print "const val " $1 " = " NR}'
    echo "} }"
} > "$src/R.kt"
printf 'package androidx.annotation\nannotation class DrawableRes\n' > "$src/DrawableRes.kt"
java -Xmx3g -cp "$out/lib/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -nowarn -jvm-target 17 \
    -cp "$out/lib/kotlin-stdlib-$kotlin.jar" -d "$out/$name/simulateur.jar" "$src"

# Quatre parts à la fois, chacune avec ses tirages.
pids=()
for part in 0 1 2 3; do
    java -Xmx2500m -XX:ActiveProcessorCount=1 -XX:+UseSerialGC -cp "$out/$name/simulateur.jar:$out/lib/kotlin-stdlib-$kotlin.jar" \
        com.ivanherboch.klemo.simulateur.SimulateurKt "$out/$name/p$part" $(((draws + 3) / 4)) $((part * ((draws + 3) / 4))) "$@" & pids+=($!)
done
for pid in "${pids[@]}"; do wait "$pid"; done
rm -rf "$src"
echo "Parties rangées dans $out/$name"
