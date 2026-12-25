#!/usr/bin/env bash
# Fase 8 (v0.8), primera ronda de filtre: quiescence i terme d'avanç, cada variant contra la v0.7.1.
# 4 challenges de 50 partides (prova-25), EN PARAL·LEL (un per nucli: el banc recomana com a màxim
# nuclis físics / 2 partides alhora; aquest portàtil en té 8). Cada challenge fa parallel=1.
# Amb 4 alhora cada jugador té una mica menys de CPU: els cara a cara són justos (els dos ho pateixen),
# però els resultats no es poden comparar directament amb challenges executats sols.
# Copia el .html i el .csv de cada un a bombardment-player/experiments/008_quiescence_avanc/.
# Fa servir challenges/jars/v071.jar (v0.7.1, commit 9b1dbcf).
#
# Llançar-lo amb la suspensió i l'apagada de pantalla bloquejades:
#   systemd-inhibit --what=idle:sleep --why="challenges fase 8" scripts/fase8.sh
# Registre de l'execució: logs/fase8.log (i logs/fase8-<variant>.log per a cada challenge)

set -euo pipefail
cd "$(dirname "$0")/.."

DEST=bombardment-player/experiments/008_quiescence_avanc
mkdir -p "$DEST" logs
[ -f challenges/jars/v071.jar ] || { echo "Falta challenges/jars/v071.jar"; exit 1; }

echo "[$(date '+%F %T')] compilant (HEAD $(git rev-parse --short HEAD); canvis sense commit:)"
git status --short -- bombardment-player/src
mvn -q package -DskipTests

CONFIGS=(
  challenges/fase8-q-vs-v071.properties
  challenges/fase8-a-vs-v071.properties
  challenges/fase8-asegur-vs-v071.properties
  challenges/fase8-qasegur-vs-v071.properties
)
pids=()
for cfg in "${CONFIGS[@]}"; do
  name=$(sed -n 's/^name=//p' "$cfg")
  echo "[$(date '+%F %T')] inici $name"
  java -cp "bombardment-bench/target/classes:bombardment-bench/target/lib/*" \
       edu.upc.epsevg.prop.bombardment.bench.Challenge "$cfg" > "logs/$name.log" 2>&1 &
  pids+=($!)
  sleep 2                                # que els noms dels fitxers de resultats no coincideixin al segon
done

fail=0
for i in "${!CONFIGS[@]}"; do
  cfg=${CONFIGS[$i]}
  name=$(sed -n 's/^name=//p' "$cfg")
  if wait "${pids[$i]}"; then
    last=$(/bin/ls -t results/"$name"-*.html | head -1)
    cp "$last" "${last%.html}.csv" "$DEST"/
    echo "[$(date '+%F %T')] fi $name -> $(basename "${last%.html}")"
  else
    echo "[$(date '+%F %T')] ERROR $name (vegeu logs/$name.log)"
    fail=1
  fi
done
echo "[$(date '+%F %T')] tots acabats"
exit $fail
