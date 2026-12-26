#!/usr/bin/env bash
# Ús: timed.sh <ms> <seed> <count> <minPlies> <range> <variants...>   (variant = flags del prototip, o "v08")
set -euo pipefail
cd "$(dirname "$0")"
API=/home/dani/Projects/PROP_Projecte_Bombardment_26-27/bombardment-bench/target/lib/bombardment-api-1.0.0.jar
ms=$1 seed=$2 count=$3 minp=$4 range=$5; shift 5
args=()
for v in "$@"; do
  if [ "$v" = v08 ]; then args+=(v08cls true,1,false); else args+=(proto/cls "$v"); fi
done
java -Xmx1g -XX:ActiveProcessorCount=1 -cp "$API:bcls" Bench timed "$ms" "$seed" "$count" "$minp" "$range" "${args[@]}"
