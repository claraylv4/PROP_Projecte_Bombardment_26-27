#!/usr/bin/env bash
# Executa els challenges que es passen com a arguments (fitxers .properties), un darrere l'altre.
set -euo pipefail
SP=/tmp/claude-1000/s/428711936103/scratchpad/fase8b
R=/home/dani/Projects/PROP_Projecte_Bombardment_26-27
cd "$R"
for cfg in "$@"; do
  name=$(sed -n 's/^name=//p' "$cfg")
  echo "[$(date '+%F %T')] inici $name"
  java -cp "bombardment-bench/target/classes:bombardment-bench/target/lib/*" \
       edu.upc.epsevg.prop.bombardment.bench.Challenge "$cfg" > "$SP/logs/$name.log" 2>&1
  echo "[$(date '+%F %T')] fi $name"
done
echo "[$(date '+%F %T')] tots acabats"
