#!/usr/bin/env bash
set -euo pipefail
cd /home/dani/Projects/PROP_Projecte_Bombardment_26-27
for cfg in "$@"; do
  name=$(sed -n 's/^name=//p' "$cfg")
  echo "[$(date '+%F %T')] inici $name"
  java -cp "bombardment-bench/target/classes:bombardment-bench/target/lib/*" edu.upc.epsevg.prop.bombardment.bench.Challenge "$cfg" > "/tmp/claude-1000/s/428711936103/scratchpad/fase9/logs/$name.log" 2>&1
  echo "[$(date '+%F %T')] fi $name"
done
