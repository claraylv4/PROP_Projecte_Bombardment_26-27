#!/usr/bin/env bash
# Fase 6: ablació de l'heurística sobre la v0.4. Executa els challenges UN DARRERE L'ALTRE (mai en paral·lel,
# perquè la profunditat sigui comparable amb les proves anteriors) i copia el .html i el .csv de cada un
# a bombardment-player/experiments/006_heuristica_ablacio/.
#
# Llançar-lo amb la suspensió de l'ordinador bloquejada:
#   systemd-inhibit --what=sleep:idle --why="challenges fase 6" scripts/fase6-ablacio.sh
# Registre de l'execució: logs/fase6-ablacio.log

set -euo pipefail
cd "$(dirname "$0")/.."

CONFIGS=(
  challenges/fase6-material-profe1.properties
  challenges/fase6-amenaca-profe1.properties
  challenges/fase6-amenaca-suau-profe1.properties
  challenges/fase6-cursa-suau-profe1.properties
)
DEST=bombardment-player/experiments/006_heuristica_ablacio
mkdir -p "$DEST" logs

echo "[$(date '+%F %T')] compilant (commit $(git rev-parse --short HEAD))"
mvn -q package -DskipTests

for cfg in "${CONFIGS[@]}"; do
  name=$(sed -n 's/^name=//p' "$cfg")
  echo "[$(date '+%F %T')] inici $name"
  java -cp "bombardment-bench/target/classes:bombardment-bench/target/lib/*" \
       edu.upc.epsevg.prop.bombardment.bench.Challenge "$cfg"
  # El resultat més recent d'aquest challenge (results/<name>-AAAAMMDD-HHMMSS.html i .csv)
  last=$(/bin/ls -t results/"$name"-*.html | head -1)
  cp "$last" "${last%.html}.csv" "$DEST"/
  echo "[$(date '+%F %T')] fi $name -> $(basename "${last%.html}")"
done
echo "[$(date '+%F %T')] tots acabats"
