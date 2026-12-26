#!/usr/bin/env bash
# Ús: timed.sh <ms> <seed> <count> <minPlies> <range> <dir> <args> [<dir> <args> ...]
set -euo pipefail
S=/tmp/claude-1000/s/428711936103/scratchpad
cd $S/fase9
API=/home/dani/Projects/PROP_Projecte_Bombardment_26-27/bombardment-bench/target/lib/bombardment-api-1.0.0.jar
java -Xmx1g -XX:ActiveProcessorCount=1 -cp "$API:$S/fase8b/bcls" Bench timed "$@" 2>&1 | grep "|" | cut -c1-100
