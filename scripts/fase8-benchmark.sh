#!/usr/bin/env bash
# Fase 8 (v0.8), benchmark contra profe1 de QA: benchmark-A (oficial) i després benchmark-B (validació).
# Els dos challenges un darrere l'altre, amb parallel=1 com al benchmark oficial (uns 60 min cadascun).
# Millor sense res més pesat en marxa a la màquina.
# Copia el .html i el .csv de cada un a bombardment-player/experiments/008_quiescence_avanc/benchmark/.
#
# Llançar-lo amb la suspensió i l'apagada de pantalla bloquejades:
#   systemd-inhibit --what=idle:sleep --why="challenges fase 8 benchmark" scripts/fase8-benchmark.sh
# Registre de l'execució: logs/fase8-benchmark.log

set -euo pipefail
cd "$(dirname "$0")/.."

DEST=bombardment-player/experiments/008_quiescence_avanc/benchmark
mkdir -p "$DEST" logs

echo "[$(date '+%F %T')] compilant (HEAD $(git rev-parse --short HEAD); canvis sense commit:)"
git status --short -- bombardment-player/src
mvn -q package -DskipTests

CONFIGS=(
  challenges/fase8-qa-benchmark-profe1.properties
  challenges/fase8-qa-validacio-profe1.properties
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
