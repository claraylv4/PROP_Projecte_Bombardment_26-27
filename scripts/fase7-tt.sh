#!/usr/bin/env bash
# Fase 7: proves de la v0.7 (Zobrist + taula de transposició). Executa els challenges UN DARRERE L'ALTRE (mai en
# paral·lel) i copia el .html i el .csv de cada un a bombardment-player/experiments/007_zobrist/.
#
# Construeix abans dos jars a part (no formen part del lliurament) per als cara a cara:
#   challenges/jars/v04.jar       jugador de la v0.4 (commit 7436f5a)
#   challenges/jars/tt-ordre.jar  v0.7 amb el tall per valors desactivat: la taula només s'usa per ordenar (pas 3a)
#
# Llançar-lo amb la suspensió i l'apagada de pantalla bloquejades:
#   systemd-inhibit --what=idle:sleep --why="challenges fase 7" scripts/fase7-tt.sh
# Registre de l'execució: logs/fase7-tt.log

set -euo pipefail
cd "$(dirname "$0")/.."

P=bombardment-player/src/main/java/edu/upc/epsevg/prop/bombardment/player
API=bombardment-bench/target/lib/bombardment-api-1.0.0.jar
DEST=bombardment-player/experiments/007_zobrist
mkdir -p "$DEST" logs challenges/jars

echo "[$(date '+%F %T')] compilant v0.7 (commit $(git rev-parse --short HEAD))"
mvn -q package -DskipTests

T=$(mktemp -d)
# v0.4: les fonts del jugador del commit 7436f5a
mkdir -p "$T/v04/src" "$T/v04/cls"
for f in $(git ls-tree --name-only 7436f5a "$P/"); do git show "7436f5a:$f" > "$T/v04/src/$(basename "$f")"; done
javac -nowarn --release 17 -d "$T/v04/cls" -cp "$API" "$T"/v04/src/*.java
jar cf challenges/jars/v04.jar -C "$T/v04/cls" .
# tt-ordre (pas 3a): codi actual amb la condició del tall per valors posada a fals (a max i a min)
mkdir -p "$T/ord/src" "$T/ord/cls"
cp "$P"/*.java "$T/ord/src/"
n=$(grep -c 'if (tt.getDepth(i) >= depth) {' "$T/ord/src/MyPlayer.java")
[ "$n" = 2 ] || { echo "No trobo les 2 condicions de tall a MyPlayer.java ($n)"; exit 1; }
sed -i 's/if (tt.getDepth(i) >= depth) {/if (false \&\& tt.getDepth(i) >= depth) {/' "$T/ord/src/MyPlayer.java"
javac -nowarn --release 17 -d "$T/ord/cls" -cp "$API" "$T"/ord/src/*.java
jar cf challenges/jars/tt-ordre.jar -C "$T/ord/cls" .
rm -rf "$T"
echo "[$(date '+%F %T')] jars a challenges/jars/"

CONFIGS=(
  challenges/fase7-tt-profe1.properties
  challenges/fase7-tt-vs-v04.properties
  challenges/fase7-ordre-vs-v04.properties
  challenges/fase7-tt-vs-ordre.properties
  challenges/fase7-benchmark-profe1.properties
)
for cfg in "${CONFIGS[@]}"; do
  name=$(sed -n 's/^name=//p' "$cfg")
  echo "[$(date '+%F %T')] inici $name"
  java -cp "bombardment-bench/target/classes:bombardment-bench/target/lib/*" \
       edu.upc.epsevg.prop.bombardment.bench.Challenge "$cfg"
  last=$(/bin/ls -t results/"$name"-*.html | head -1)
  cp "$last" "${last%.html}.csv" "$DEST"/
  echo "[$(date '+%F %T')] fi $name -> $(basename "${last%.html}")"
done
echo "[$(date '+%F %T')] tots acabats"
