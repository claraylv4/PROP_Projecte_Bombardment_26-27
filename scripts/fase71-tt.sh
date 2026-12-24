#!/usr/bin/env bash
# Fase 7.1: repetició dels challenges principals de la v0.7 amb l'arreglo dels HUNG (la taula de transposició
# guarda la jugada codificada en un int; vegeu experiments/007_zobrist/diagnosi-hung/README.txt).
# Executa els challenges UN DARRERE L'ALTRE (mai en paral·lel) i copia el .html i el .csv de cada un a
# bombardment-player/experiments/007_zobrist/v0.7.1/.
# Fa servir challenges/jars/v04.jar (construït per scripts/fase7-tt.sh, commit 7436f5a).
#
# Llançar-lo amb la suspensió i l'apagada de pantalla bloquejades:
#   systemd-inhibit --what=idle:sleep --why="challenges fase 7.1" scripts/fase71-tt.sh
# Registre de l'execució: logs/fase71-tt.log

set -euo pipefail
cd "$(dirname "$0")/.."

DEST=bombardment-player/experiments/007_zobrist/v0.7.1
mkdir -p "$DEST" logs
[ -f challenges/jars/v04.jar ] || { echo "Falta challenges/jars/v04.jar: executa abans scripts/fase7-tt.sh"; exit 1; }

echo "[$(date '+%F %T')] compilant (HEAD $(git rev-parse --short HEAD); canvis sense commit:)"
git status --short -- bombardment-player/src
mvn -q package -DskipTests

CONFIGS=(
  challenges/fase71-tt-profe1.properties
  challenges/fase71-tt-vs-v04.properties
  challenges/fase71-benchmark-profe1.properties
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
