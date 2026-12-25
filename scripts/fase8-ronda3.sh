#!/usr/bin/env bash
# Fase 8 (v0.8), tercera ronda: cara a cara QA contra A (200 partides, prova-100).
# Un sol challenge amb parallel=4 (el màxim que recomana el banc:
# nuclis físics / 2; aquest portàtil en té 8). Ha d'anar sol a la màquina.
# Copia el .html i el .csv de cada un a bombardment-player/experiments/008_quiescence_avanc/ronda3/.
#
# Llançar-lo amb la suspensió i l'apagada de pantalla bloquejades:
#   systemd-inhibit --what=idle:sleep --why="challenges fase 8 ronda 3" scripts/fase8-ronda3.sh
# Registre de l'execució: logs/fase8-ronda3.log

set -euo pipefail
cd "$(dirname "$0")/.."

DEST=bombardment-player/experiments/008_quiescence_avanc/ronda3
mkdir -p "$DEST" logs

echo "[$(date '+%F %T')] compilant (HEAD $(git rev-parse --short HEAD); canvis sense commit:)"
git status --short -- bombardment-player/src
mvn -q package -DskipTests

CONFIGS=(
  challenges/fase8-qa-vs-a-200.properties
)
for cfg in "${CONFIGS[@]}"; do
  name=$(sed -n 's/^name=//p' "$cfg")
  echo "[$(date '+%F %T')] inici $name"
  java -cp "bombardment-bench/target/classes:bombardment-bench/target/lib/*" \
       edu.upc.epsevg.prop.bombardment.bench.Challenge "$cfg" > "logs/$name.log" 2>&1
  last=$(/bin/ls -t results/"$name"-*.html | head -1)
  cp "$last" "${last%.html}.csv" "$DEST"/
  echo "[$(date '+%F %T')] fi $name -> $(basename "${last%.html}")"
done
echo "[$(date '+%F %T')] tots acabats"
