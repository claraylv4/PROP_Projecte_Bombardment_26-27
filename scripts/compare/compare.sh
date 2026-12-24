#!/usr/bin/env bash
# Comparació a profunditat fixa entre la versió del jugador d'un commit (A) i el codi actual (B).
# Ús: scripts/compare/compare.sh <commit A> <nom A> <nom B> <prof. mínima> <prof. màxima> [llavor quantes minPlies rangPlies]
# Posicions de final de partida (v0.7): scripts/compare/compare.sh 7436f5a v0.4 3b 2 6 99 150 30 50
# Exemple: scripts/compare/compare.sh 7436f5a v0.4 3a 2 6
# Posicions: les 93 de tests-v0.4.txt (llavor 42, entre 4 i 33 jugades aleatòries). Jugador nou a cada posició.
set -euo pipefail
cd "$(dirname "$0")/../.."
T=$(mktemp -d)
P=bombardment-player/src/main/java/edu/upc/epsevg/prop/bombardment/player
API=bombardment-bench/target/lib/bombardment-api-1.0.0.jar
(cd bombardment-player && mvn -q compile)
mkdir -p "$T/src" "$T/a" "$T/h"
for f in $(git ls-tree --name-only "$1" "$P/"); do git show "$1:$f" > "$T/src/$(basename "$f")"; done
javac -nowarn -d "$T/a" -cp "$API" "$T"/src/*.java
javac -nowarn -d "$T/h" -cp "$API" scripts/compare/Compare.java
J=$(dirname "$(readlink -f "$(which javac)")")/java
"$J" -cp "$API:$T/h" Compare "$T/a" bombardment-player/target/classes "$2" "$3" "$4" "$5" "${@:6}"
rm -rf "$T"
