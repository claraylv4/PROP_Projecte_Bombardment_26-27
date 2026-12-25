#!/usr/bin/env bash
# Fase 8 (v0.8), segona ronda: confirmació de l'avanç amb 200 partides (prova-100) contra la v0.7.1.
#   A   avanç pes 1 (el millor de la primera ronda: 83,0% ± 5,1 amb 50 partides)
#   A2  avanç pes 2
#   QA  quiescence + avanç pes 1
# Els challenges s'executen UN DARRERE L'ALTRE, cadascun amb parallel=4 (el màxim que recomana el banc:
# nuclis físics / 2; aquest portàtil en té 8). Així el primer resultat (A) arriba abans.
# Copia el .html i el .csv de cada un a bombardment-player/experiments/008_quiescence_avanc/ronda2/.
# Fa servir challenges/jars/v071.jar (v0.7.1, commit 9b1dbcf).
#
# Llançar-lo amb la suspensió i l'apagada de pantalla bloquejades:
#   systemd-inhibit --what=idle:sleep --why="challenges fase 8 ronda 2" scripts/fase8-ronda2.sh
# Registre de l'execució: logs/fase8-ronda2.log

set -euo pipefail
cd "$(dirname "$0")/.."

DEST=bombardment-player/experiments/008_quiescence_avanc/ronda2
mkdir -p "$DEST" logs
[ -f challenges/jars/v071.jar ] || { echo "Falta challenges/jars/v071.jar"; exit 1; }

echo "[$(date '+%F %T')] compilant (HEAD $(git rev-parse --short HEAD); canvis sense commit:)"
git status --short -- bombardment-player/src
mvn -q package -DskipTests

CONFIGS=(
  challenges/fase8-a-vs-v071-200.properties
  challenges/fase8-a2-vs-v071-200.properties
  challenges/fase8-qa-vs-v071-200.properties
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
