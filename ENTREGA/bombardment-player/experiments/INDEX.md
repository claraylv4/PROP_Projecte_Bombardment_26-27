# Índex d'experiments

Una carpeta per etapa. Les partides de la UI (`partida-*.html/.csv`) es desen automàticament en acabar
cada partida (classe auxiliar `GameLog` a `bombardment-ui`, que no forma part del lliurament).
Els challenges (`faseN-*.html/.csv`) són còpies de `results/`.

## 000_human_profe1 · exploració manual: humà vs profe1 (sense el nostre jugador)

| Fitxer | Partida | Resultat | Notes |
|---|---|---|---|
| `Partides_0.md` | 4 partides Humà vs profe1 (notació a mà) | 1 victòria humana, 3 derrotes | |
| `partida-20261212-143449` | profe1 (blanques) vs Humà | guanya profe1 | profe1 a **1000 ms**/jugada |
| `partida-20261212-143741` | profe1 (blanques) vs Humà | guanya profe1 | profe1 a **1000 ms**/jugada |

## 001_minmax_no_ids · v0.1: minimax + alfa-beta, profunditat fixa 4, heurística trivial

| Fitxer | Tipus | Partida | Resultat |
|---|---|---|---|
| `fase1-random-20261211-101521` | challenge, `prova-10`, 20 partides, 200 ms | v0.1 vs random | 20-0-0 · **100,0% ± 0,0** · prof. 4,00 · temps màx. 58 ms · 0 incidències |
| `fase1-profe1-20261211-101721` | challenge, `prova-10`, 20 partides, 200 ms | v0.1 vs profe1 | 3-17-0 · **15,0% ± 8,2** · prof. 4,00 vs 5,17 · temps màx. 53 ms · 0 incidències |
| `partida-20261211-094517.txt` | UI (format antic, text) | MyPlayer (blanques) vs profe1 | guanya profe1 |
| `partida-20261211-100350` | UI | Random (blanques) vs MyPlayer | guanya MyPlayer |
| `partida-20261211-100557` | UI | Humà (blanques) vs MyPlayer | guanya MyPlayer |
| `partida-20261211-100650` | UI | Humà (blanques) vs MyPlayer | guanya MyPlayer |
| `partida-20261211-100729` | UI | Humà (blanques) vs MyPlayer | guanya MyPlayer |
| `partida-20261211-100749` | UI | MyPlayer (blanques) vs profe1 | guanya profe1 |

## 002_minmax_ids · v0.2: aprofundiment iteratiu limitat per temps (commit `0a3f9c9`)

Challenges executats el 16/12 sobre el codi del commit `0a3f9c9`.

| Fitxer | Tipus | Partida | Resultat |
|---|---|---|---|
| `tests-v0.2.txt` | `mvn test` | `TimeoutTest` | 5/5 tests correctes |
| `fase2-profe1-20261216-180405` | challenge, `prova-10`, 20 partides, 200 ms | v0.2 vs profe1 | 4-16-0 · **20,0% ± 9,2** · prof. 6,16 vs 5,31 · temps màx. 215 ms · 0 incidències |
| `fase2-random-20261216-180528` | challenge, `prova-10`, 20 partides, 200 ms | v0.2 vs random | 20-0-0 · **100,0% ± 0,0** · prof. 5,07 · temps màx. 220 ms · 0 incidències |
| `partida-20261211-101137` | UI | MyPlayer vs MyPlayer | prof. mitjana 5,83 · temps màx. 210 ms · 0 incidències |

## 003_heuristica_v1 · v0.3: classe `Heuristic` (commit `31cadc6`)

Ablació contra profe1: `prova-50` (50 obertures × 2 colors = 100 partides), 200 ms/jugada, executada el 16/12
sobre el codi del commit `31cadc6`. Pesos = (material, amenaça, fragilitat, cursa); pes 0 = terme desactivat.

| Fitxer | Tipus | Variant (pesos) | Resultat |
|---|---|---|---|
| `tests-v0.3.txt` | `mvn test` | `TimeoutTest` + `HeuristicTest` | 17/17 tests correctes |
| `fase3-defecte-profe1-20261216-182927` | challenge | **per defecte** (10, 0, 2, 0) | 31-68-1 · **31,5% ± 4,6** · prof. 4,90 vs 5,25 · temps màx. 217 ms · 0 incidències |
| `fase3-material-profe1-20261216-184822` | challenge | només material (10, 0, 0, 0) | 29-71-0 · **29,0% ± 4,6** · prof. 5,11 vs 5,22 · temps màx. 214 ms · 0 incidències |
| `fase3-amenaca-profe1-20261216-191211` | challenge | + amenaça (10, 8, 2, 0) | 25-73-2 · **26,0% ± 4,4** · prof. 5,16 vs 5,58 · temps màx. 215 ms · 0 incidències |
| `fase3-cursa-profe1-20261216-193554` | challenge | + cursa (10, 0, 2, 20) | 15-85-0 · **15,0% ± 3,6** · prof. 4,81 vs 5,47 · temps màx. 213 ms · 0 incidències |

## 004_ordenacio_jugades · v0.4: ordenació de jugades (classe `MoveOrderer`)

Ordenació a tots els nodes: PV (millor jugada de la iteració anterior, només a l'arrel), jugades guanyadores,
explosions per balanç, passos (més a prop del fons primer) i explosions dolentes al final. Killers i history
desactivats (`new MoveOrderer(false, false)`). Mateixa heurística que la v0.3. Executat el 17/12 sobre els canvis
posteriors al commit `2ec5c8b`, `prova-50` (100 partides), 200 ms/jugada.

| Fitxer | Tipus | Partida | Resultat |
|---|---|---|---|
| `tests-v0.4.txt` | `mvn test` + comparació a profunditat fixa | v0.3 vs v0.4, 93 posicions, prof. 2–6 | 17/17 tests · **mateix valor a l'arrel 100%** · nodes −4% (prof. 2) a **−42% (prof. 6)** |
| `fase4-ordenacio-profe1-20261217-222243` | challenge | v0.4 vs profe1 | 54-45-1 · **54,5% ± 5,0** · Elo +31 · prof. 5,72 vs 5,40 · temps màx. 212 ms · 0 incidències |
| `fase4-v04-vs-v03-20261218-000220` | challenge | v0.4 vs v0.3 (cara a cara) | 72-26-2 · **73,0% ± 4,4** · Elo +173 · prof. 5,81 vs 5,12 · 0 incidències (\*) |

(\*) L'ordinador es va suspendre de 22:27 a 23:40 durant la partida 19: d'aquí el temps màxim de 13.456 ms de la v0.4
i els 5.977 s totals. No és un problema del jugador (la resta de jugades ≤ 213 ms). Sense la partida 19: 72,7%.

## 005_killers_history · v0.5: killers i history (`MoveOrderer(useKillers, useHistory)`)

Killers i history connectats als talls de `max`/`min` (només passos) i activables amb el constructor
`MyPlayer(nom, depth, killers, history)`. Heurística per defecte; la resta de l'ordenació com a la v0.4.
Executat el 18/12 sobre el commit `7ef87c3` + aquests canvis, `prova-50` (100 partides), 200 ms/jugada,
amb la suspensió de l'ordinador bloquejada. Referència: v0.4 vs profe1 = 54,5% ± 5,0 (carpeta 004).

| Fitxer | Tipus | Partida | Resultat |
|---|---|---|---|
| `tests-v0.5.txt` | `mvn test` + profunditat fixa + desempats | v0.4 vs variants, 93 posicions, prof. 3–6 | 17/17 · **mateix valor 100%** · nodes a prof. 6: killers −65%, history −56%, k+h −65% · history canvia ~10% de les jugades en partida |
| `fase5-killers-profe1-20261218-121406` | challenge | +killers vs profe1 | 46-53-1 · **46,5% ± 5,0** · prof. 5,89 vs 5,40 · temps màx. 214 ms · 0 incidències |
| `fase5-history-profe1-20261218-123832` | challenge | +history vs profe1 | 41-58-1 · **41,5% ± 4,9** · prof. 5,65 vs 5,41 · temps màx. 214 ms · 0 incidències |
| `fase5-kh-profe1-20261218-130329` | challenge | +k+h vs profe1 | 38-59-3 · **39,5% ± 4,8** · prof. 5,95 vs 5,55 · temps màx. 214 ms · 0 incidències |
| `fase5-kh-vs-v04-20261218-132856` | challenge | +k+h vs v0.4 | 38-62-0 · **38,0% ± 4,9** · prof. 5,91 vs 5,83 · 0 incidències |
| `fase5-killers-vs-v04-20261218-135608` | challenge | +killers vs v0.4 | 43-54-3 · **44,5% ± 4,9** · prof. 6,15 vs 6,04 · 0 incidències |

## 006_heuristica_ablacio · v0.6: ablació de l'heurística sobre la v0.4

Sense canvis al jugador: el codi és el de la v0.4 (ordenació, sense killers ni history). Es repeteix l'ablació de la v0.3
ara que la cerca arriba més avall, amb pesos nous per a l'amenaça (3) i la cursa (5). Pesos = (material, amenaça,
fragilitat, cursa); pes 0 = terme desactivat. Challenges a 200 ms/jugada, un darrere l'altre, amb la suspensió de
l'ordinador bloquejada. Ablació contra profe1 el 23/12 sobre el commit `7436f5a`; cara a cara el 23/12 sobre el
commit `0328def` (mateix jugador). Referència: v0.4 (10, 0, 2, 0) vs profe1 = 54,5% ± 5,0 (carpeta 004, 17/12).

| Fitxer | Tipus | Variant (pesos) | Resultat |
|---|---|---|---|
| `tests-v0.6.txt` | `mvn test` | `TimeoutTest` + `HeuristicTest` | 17/17 tests correctes |
| `fase6-material-profe1-20261223-162704` | challenge, `prova-50`, 100 partides | només material (10, 0, 0, 0) vs profe1 | 33-66-1 · **33,5% ± 4,7** · Elo −119 · prof. 6,24 vs 5,50 · temps màx. 213 ms · 0 incidències |
| `fase6-amenaca-profe1-20261223-165106` | challenge, `prova-50`, 100 partides | + amenaça (10, 8, 2, 0) vs profe1 | 45-53-2 · **46,0% ± 5,0** · Elo −28 · prof. 5,95 vs 5,67 · temps màx. 213 ms · 0 incidències |
| `fase6-amenaca-suau-profe1-20261223-171529` | challenge, `prova-50`, 100 partides | + amenaça suau (10, 3, 2, 0) vs profe1 | 55-44-1 · **55,5% ± 5,0** · Elo +38 · prof. 5,91 vs 5,64 · temps màx. 217 ms · 0 incidències |
| `fase6-cursa-suau-profe1-20261223-174031` | challenge, `prova-50`, 100 partides | + cursa suau (10, 0, 2, 5) vs profe1 | 35-61-4 · **37,0% ± 4,7** · Elo −92 · prof. 5,70 vs 5,83 · temps màx. 214 ms · 0 incidències |
| `fase6-amenaca-suau-vs-ref-200-20261223-231427` | challenge, `prova-100` (\*), 200 partides | amenaça suau (10, 3, 2, 0) vs referència (10, 0, 2, 0) | 87-103-10 · **46,0% ± 3,4** · Elo −28 · prof. 6,29 vs 6,27 · temps màx. 215 / 213 ms · 0 incidències |

(\*) `openings/prova-100-8x8.txt`: joc d'obertures propi (el professor permet fer-ne), 100 obertures 8x8 de 4 plies
aleatòries (només passos), llavor 2027, generat amb `Openings` de `bombardment-api`. No comparteix cap obertura amb
`prova-50` ni amb `benchmark-A`/`benchmark-B`.

## 007_zobrist · v0.7 i v0.7.1: taula de transposició amb hash Zobrist

v0.7 (commit `071b99a`): `ZobristStatus` + `TranspositionTable` de 2^20 entrades. «Només ordenar» (3a) fa servir la
jugada guardada però no els valors. Challenges a 200 ms/jugada, 24/12. HUNG = partida perduda per no respondre a temps.

| Fitxer | Tipus | Variant | Resultat |
|---|---|---|---|
| `tests-zobrist.txt` | `mvn test` | hash Zobrist | 21/21 tests correctes · cap col·lisió en 9.909 posicions |
| `tests-3a.txt` | `mvn test` + profunditat fixa | només ordenar vs v0.4 | 27/27 · nodes −59,0% a prof. 6 |
| `tests-3b.txt` | `mvn test` + profunditat fixa | v0.7 vs v0.4 | 27/27 · nodes −72,9% a prof. 6 |
| `fase7-tt-profe1-20261224-135204` | challenge, `prova-50`, 100 partides | v0.7 vs profe1 | 68-27-5 · **70,5% ± 4,4** · prof. 7,09 vs 5,81 · 2 HUNG |
| `fase7-tt-vs-v04-20261224-141746` | challenge, `prova-50`, 100 partides | v0.7 vs v0.4 | 59-32-9 · **63,5% ± 4,6** · prof. 7,92 vs 6,51 · 2 HUNG |
| `fase7-ordre-vs-v04-20261224-144334` | challenge, `prova-50`, 100 partides | només ordenar vs v0.4 | 52-42-6 · **55,0% ± 4,8** · prof. 6,64 vs 6,30 · 0 HUNG |
| `fase7-tt-vs-ordre-20261224-150915` | challenge, `prova-50`, 100 partides | v0.7 vs només ordenar | 53-39-8 · **57,0% ± 4,7** · prof. 7,66 vs 6,65 · 2 HUNG |
| `fase7-benchmark-profe1-20261224-155734` | challenge, `benchmark-A`, 200 partides | v0.7 vs profe1 | 121-67-12 · **63,5% ± 3,3** · prof. 7,11 vs 5,76 · 3 HUNG |

**v0.7.1 (arreglo dels HUNG, commit `9b1dbcf`):** la taula guarda la jugada codificada en un `int`. Diagnosi completa a
`007_zobrist/diagnosi-hung/README.txt`.

| Fitxer | Tipus | Variant | Resultat |
|---|---|---|---|
| `diagnosi-hung/compare-93-posicions.txt`, `compare-150-finals.txt` | profunditat fixa 2–6 | v0.7.1 vs v0.7 | mateix valor, jugada i nodes en 93/93 i 150/150 |
| `diagnosi-hung/abans/diag-gc-20261224-162255` | challenge, `prova-50`, 100 partides | v0.7 vs profe1, amb registre de memòria | 67-25-8 · **71,0% ± 4,3** · prof. 7,37 vs 5,96 · 2 HUNG |
| `diagnosi-hung/despres/diag-gc-codis-20261224-171420` | challenge, `prova-50`, 100 partides | v0.7.1 vs profe1, amb registre de memòria | 74-19-7 · **77,5% ± 4,0** · prof. 7,27 vs 5,79 · 0 HUNG |
| `v0.7.1/fase71-tt-profe1-20261224-174240` | challenge, `prova-50`, 100 partides | v0.7.1 vs profe1 | 71-24-5 · **73,5% ± 4,3** · prof. 7,13 vs 5,71 · 0 HUNG |
| `v0.7.1/fase71-tt-vs-v04-20261224-180836` | challenge, `prova-50`, 100 partides | v0.7.1 vs v0.4 | 60-23-17 · **68,5% ± 4,2** · prof. 8,78 vs 6,86 · 0 HUNG |
| `v0.7.1/fase71-benchmark-profe1-20261224-185717` | challenge, `benchmark-A`, 200 partides | v0.7.1 vs profe1 | 127-61-12 · **66,5% ± 3,2** · prof. 7,29 vs 5,85 · 0 HUNG |

## 008_quiescence_avanc · v0.8: quiescence i terme d'avanç (primera ronda de filtre)

Codi nou (sense commit, sobre `9b1dbcf`): quiescence a les fulles (`MyPlayer.quiesceMax/quiesceMin/tacticalMoves`:
explosions amb balanç > 0 i jugades guanyadores, amb *stand pat*) i terme d'avanç a `Heuristic` (files avançades
sumades per a totes les pedres + bonus 6/12 a les dues files abans de la meta; idea i escala de l'anàlisi de profe1).
`safeAdvance`: el bonus no compta si una pedra rival toca la pedra (idea nostra). Constructor
`MyPlayer(nom, depth, quiescence, wAvanç, segur)`; els valors per defecte no canvien (tot desactivat = v0.7.1).
Referència: v0.7.1 (commit `9b1dbcf`) congelada a `challenges/jars/v071.jar`. Cara a cara de 50 partides (`prova-25`),
200 ms/jugada, els 4 challenges **en paral·lel** (`scripts/fase8.sh`, 24/12), amb la suspensió bloquejada.
Amb 50 partides l'error és de ±5–7 punts: és un filtre, no una conclusió.

| Fitxer | Tipus | Variant | Resultat |
|---|---|---|---|
| `tests-v0.8.txt` | `mvn test` | totes les classes | 40/40 tests correctes (10 nous: `QuiescenceTest`, avanç a `HeuristicTest`, timeout amb quiescence) |
| `compare-93-posicions-off.txt` | `compare.sh 9b1dbcf v0.7.1 v0.8-off 2 6` | v0.8 amb tot desactivat vs v0.7.1 | 93/93 mateix valor i jugada a prof. 2–6, nodes idèntics (53.345 a prof. 6) |
| `fase8-q-vs-v071-20261224-225947` | challenge, `prova-25`, 50 partides | Q (quiescence) vs v0.7.1 | 22-19-9 · **53,0% ± 6,5** · Elo +21 · prof. 9,14 vs 9,18 · temps màx. 206 ms · 0 incidències |
| `fase8-a-vs-v071-20261224-225938` | challenge, `prova-25`, 50 partides | A (avanç, pes 1) vs v0.7.1 | 40-7-3 · **83,0% ± 5,1** · Elo +275 · prof. 7,24 vs 8,16 · temps màx. 207 ms · 0 incidències · blanques 24/25, negres 17,5/25 |
| `fase8-asegur-vs-v071-20261224-225932` | challenge, `prova-25`, 50 partides | A-segur (avanç, pes 1, segur) vs v0.7.1 | 28-20-2 · **58,0% ± 6,9** · Elo +56 · prof. 7,17 vs 7,85 · temps màx. 207 ms · 0 incidències |
| `fase8-qasegur-vs-v071-20261224-225926` | challenge, `prova-25`, 50 partides | Q + A-segur vs v0.7.1 | 31-18-1 · **63,0% ± 6,8** · Elo +92 · prof. 6,91 vs 7,65 · temps màx. 206 ms · 0 incidències |

**Segona ronda (confirmació):** 200 partides per variant (`prova-100`), contra la v0.7.1, 200 ms/jugada. Els
challenges un darrere l'altre, cadascun amb `parallel=4` (`scripts/fase8-ronda2.sh`, 24/12). Fitxers a `ronda2/`.

| Fitxer | Tipus | Variant | Resultat |
|---|---|---|---|
| `ronda2/fase8-a-vs-v071-200-20261224-232340` | challenge, `prova-100`, 200 partides | A (avanç, pes 1) vs v0.7.1 | 135-46-19 · **72,3% ± 3,0** · Elo +166 · prof. 7,50 vs 8,40 · temps màx. 211 ms · 0 incidències · blanques 79/100, negres 65,5/100 |
| `ronda2/fase8-a2-vs-v071-200-20261224-233637` | challenge, `prova-100`, 200 partides | A2 (avanç, pes 2) vs v0.7.1 | 101-87-12 · **53,5% ± 3,4** · Elo +24 · prof. 7,12 vs 7,98 · temps màx. 210 ms · 0 incidències · blanques 61/100, negres 46/100 |
| `ronda2/fase8-qa-vs-v071-200-20261224-234944` | challenge, `prova-100`, 200 partides | QA (quiescence + avanç, pes 1) vs v0.7.1 | 158-36-6 · **80,5% ± 2,7** · Elo +246 · prof. 6,92 vs 7,79 · temps màx. 210 ms · 0 incidències · blanques 90/100, negres 71/100 |

**Tercera ronda (cara a cara QA contra A):** 200 partides (`prova-100`), tots dos amb avanç pes 1 i el mateix codi;
només canvia la quiescence. `parallel=4`, sol a la màquina (`scripts/fase8-ronda3.sh`, 25/12). Fitxers a `ronda3/`.

| Fitxer | Tipus | Variant | Resultat |
|---|---|---|---|
| `ronda3/fase8-qa-vs-a-200-20261225-013216` | challenge, `prova-100`, 200 partides | QA vs A | 82-65-53 · **54,3% ± 3,0** · Elo +30 · prof. 8,39 vs 8,50 · temps màx. 210 ms · 0 incidències · blanques 62/100, negres 46,5/100 · 53 taules (tauler buit) |

**Benchmark contra profe1 (QA):** 200 partides per joc d'obertures, `parallel=1` com al benchmark oficial
(`scripts/fase8-benchmark.sh`, 25/12). Fitxers a `benchmark/`.

| Fitxer | Tipus | Variant | Resultat |
|---|---|---|---|
| `benchmark/fase8-qa-benchmark-profe1-20261225-022023` | challenge, `benchmark-A`, 200 partides | QA vs profe1 | 141-45-14 · **74,0% ± 3,0** · Elo +182 · prof. 7,38 vs 6,18 · temps màx. 206 ms · blanques 73,5/100, negres 74,5/100 |
| `benchmark/fase8-qa-validacio-profe1-20261225-030616` | challenge, `benchmark-B`, 200 partides | QA vs profe1 | 146-42-12 · **76,0% ± 2,9** · Elo +200 · prof. 7,27 vs 6,07 · temps màx. 206 ms · blanques 83/100, negres 69/100 |

## 009_prototip_cerca · prototip de PVS, LMR, aspiration, extensions i quiescence amb amenaces

**No és el codi lliurat:** prototip escrit fora de `src/`, sobre la v0.8 (commit `1087061`,
`challenges/jars/v08.jar`), per triar quines millores implementem. Detall de les variants, del banc de proves i
de tots els fitxers a `009_prototip_cerca/README.md`. Challenges a 200 ms/jugada, 0 incidències a tots.

| Fitxer | Tipus | Variant | Resultat |
|---|---|---|---|
| `ronda1/f8b-plt-vs-v08-20261226-030715` | challenge, `prova-100`, 200 partides | PVS + LMR + quiescence amb amenaces vs v0.8 | 99-67-34 · **58,0% ± 3,2** · prof. 7,78 vs 7,27 |
| `ronda1/f8b-pl-vs-v08-20261226-032044` | challenge, `prova-100`, 200 partides | PVS + LMR vs v0.8 | 87-90-23 · **49,3% ± 3,3** · prof. 7,30 vs 6,76 |
| `ronda1/f8b-t-vs-v08-20261226-033402` | challenge, `prova-100`, 200 partides | quiescence amb amenaces vs v0.8 | 92-74-34 · **54,5% ± 3,2** · prof. 7,33 vs 7,37 |
| `ronda1/f8b-ap-vs-v08-20261226-034707` | challenge, `prova-100`, 200 partides | aspiration + PVS vs v0.8 | 94-79-27 · **53,8% ± 3,3** · prof. 7,34 vs 7,29 |
| `ronda1/f8b-e-vs-v08-20261226-040031` | challenge, `prova-100`, 200 partides | extensions vs v0.8 | 81-82-37 · **49,8% ± 3,2** · prof. 7,32 vs 7,73 |
| `ronda2/f8b-plt-vs-v08-p25-20261226-041452` | challenge, `prova-25`, 50 partides | PLT vs v0.8 | 25-17-8 · **58,0% ± 6,4** |
| `ronda2/f8b-t-vs-v08-p25-20261226-041449` | challenge, `prova-25`, 50 partides | T vs v0.8 | 20-22-8 · **48,0% ± 6,5** |
| `ronda2/f8b-plt-vs-t-parcial-85.log` | challenge aturat, `prova-100`, 85 partides | PLT vs T | 38-31-16 · 54,1% ± 5,4 (log no inclòs al lliurament) |
| `benchmark/f8b-plt-benchmark-profe1-20261226-042857` | challenge, `benchmark-A`, 200 partides, `parallel=4` | PLT vs profe1 | 156-33-11 · **80,8% ± 2,7** · prof. 7,16 vs 5,70 |
| `benchmark/f8b-plt-validacio-profe1-20261226-044028` | challenge, `benchmark-B`, 200 partides, `parallel=4` | PLT vs profe1 | 145-38-17 · **76,8% ± 2,8** · prof. 7,34 vs 5,88 |

## 010_v09_pvs_lmr

v0.9 (branca `v0.9-pvs-lmr`, codi escrit a partir del prototip 009), jar `challenges/jars/v09.jar`.
Detall a `010_v09_pvs_lmr/README.md`. 200 ms/jugada, 0 incidències a tots, temps màx. ≤ 215 ms.

| Fitxer | Tipus | Variant | Resultat |
|---|---|---|---|
| `benchmark/v09-plt-benchmark-profe1-20261226-063003` | challenge, `benchmark-A`, 200 partides, `parallel=1` | PLT vs profe1 | 152-34-14 · **79,5% ± 2,7** · prof. 7,76 vs 5,93 |
| `benchmark/v09-plt-validacio-profe1-20261226-071434` | challenge, `benchmark-B`, 200 partides, `parallel=1` | PLT vs profe1 | 154-32-14 · **80,5% ± 2,6** · prof. 7,67 vs 6,00 |
| `ablacio/v09-plt-vs-v08-20261226-050444` | challenge, `prova-100`, 200 partides | PLT vs v0.8 | 93-65-42 · **57,0% ± 3,1** |
| `ablacio/v09-pl-vs-v08-20261226-054511` | challenge, `prova-100`, 200 partides | PL vs v0.8 | 85-69-46 · **54,0% ± 3,1** |
| `ablacio/v09-pt-vs-v08-20261226-053140` | challenge, `prova-100`, 200 partides | PT vs v0.8 | 85-73-42 · **53,0% ± 3,1** |
| `ablacio/v09-lt-vs-v08-20261226-051814` | challenge, `prova-100`, 200 partides | LT vs v0.8 | 91-81-28 · **52,5% ± 3,3** |
| `lmr/v09-lmr-from2-vs-plt-20261226-072820` | challenge, `prova-100`, 200 partides | LMR des de la 3a vs PLT | 73-84-43 · **47,3% ± 3,1** |
| `lmr/v09-lmr-from5-vs-plt-20261226-074207` | challenge, `prova-100`, 200 partides | LMR des de la 6a vs PLT | 79-83-38 · **49,0% ± 3,2** |
| `lmr/v09-lmr-min4-vs-plt-20261226-075535` | challenge, `prova-100`, 200 partides | LMR prof. ≥ 4 vs PLT | 90-84-26 · **51,5% ± 3,3** |
| `ordenacio/v09-pltk-vs-plt-20261226-080923` | challenge, `prova-100`, 200 partides | PLT + killers vs PLT | 72-93-35 · **44,8% ± 3,2** |
| `ordenacio/v09-plth-vs-plt-20261226-082254` | challenge, `prova-100`, 200 partides | PLT + history vs PLT | 56-110-34 · **36,5% ± 3,1** |

## 011_prototip_fases_7_8_9

Prototip fet a partir de la v0.9 (patch a `prototips/fase7-8-9.patch`, jar `challenges/jars/proto-f9.jar`): rendiment
(bitboards), pesos de l'heurística i null move. Detall a `011_prototip_fases_7_8_9/README.md`. 200 ms/jugada, 0 incidències.

| Fitxer | Tipus | Variant | Resultat |
|---|---|---|---|
| `rendiment/f7-fast-vs-v09-20261226-132016` | challenge, `prova-100`, 200 partides | ràpida vs v0.9 | 115-52-33 · **65,8% ± 3,0** |
| `heuristica/f9-f0-vs-fast-20261226-134518` | challenge, `prova-100`, 200 partides | fragilitat 0 vs ràpida | 140-44-16 · **74,0% ± 2,9** |
| `heuristica/f9-m14-vs-fast-20261226-151756` | challenge, `prova-100`, 200 partides | material 14 vs ràpida | 126-43-31 · **70,8% ± 2,9** |
| `heuristica/f9-s-vs-fast-20261226-142440` | challenge, `prova-100`, 200 partides | avanç segur vs ràpida | 89-89-22 · **50,0% ± 3,3** |
| `heuristica/f9-t3-vs-fast-20261226-141129` | challenge, `prova-100`, 200 partides | amenaça 3 vs ràpida | 75-91-34 · **46,0% ± 3,2** |
| `heuristica/f9-z4-vs-fast-20261226-150433` | challenge, `prova-100`, 200 partides | zona 4 vs ràpida | 66-86-48 · **45,0% ± 3,1** |
| `heuristica/f9-z8-vs-fast-20261226-145108` | challenge, `prova-100`, 200 partides | zona 8 vs ràpida | 74-98-28 · **44,0% ± 3,3** |
| `heuristica/f9-as-vs-fast-20261226-143741` | challenge, `prova-100`, 200 partides | avanç escalat vs ràpida | 53-121-26 · **33,0% ± 3,1** |
| `heuristica/f9-a2-vs-fast-20261226-133333` | challenge, `prova-100`, 200 partides | avanç 2 vs ràpida | 38-141-21 · **24,3% ± 2,8** |
| `heuristica/f9-f4-vs-fast-20261226-135801` | challenge, `prova-100`, 200 partides | fragilitat 4 vs ràpida | 12-180-8 · **8,0% ± 1,8** |
| `nullmove/f9-nm-vs-fast-20261226-153116` | challenge, `prova-100`, 200 partides | null move R=2 vs ràpida | 105-64-31 · **60,3% ± 3,2** |
| `nullmove/f9-nmR3-vs-fast-20261226-154446` | challenge, `prova-100`, 200 partides | null move R=3 vs ràpida | 74-89-37 · **46,3% ± 3,2** |
| `combinacio/f9c-C-vs-fast-20261226-155700` | challenge, `prova-100`, 200 partides | C (f0, m14, nm) vs ràpida | 148-49-3 · **74,8% ± 3,0** |
| `combinacio/f9c-Cnonm-vs-C-20261226-160920` | challenge, `prova-100`, 200 partides | C sense nm vs C | 79-100-21 · **44,8% ± 3,3** |
| `combinacio/f9c-Cm20-vs-C-20261226-162138` | challenge, `prova-100`, 200 partides | C amb m20 vs C | 77-99-24 · **44,5% ± 3,3** |
| `combinacio/f9c-Cfm2-vs-C-20261226-163220` | challenge, `prova-100`, 200 partides | C amb f−2 vs C | 18-182-0 · **9,0% ± 2,0** |
| `benchmark/f9c-C-benchA-profe1-20261226-171603` | challenge, `benchmark-A`, 200 partides, `parallel=1` | C vs profe1 | 180-13-7 · **91,8% ± 1,8** · prof. 9,76 vs 6,10 |
| `benchmark/f9c-C-benchB-profe1-20261226-175935` | challenge, `benchmark-B`, 200 partides, `parallel=1` | C vs profe1 | 175-16-9 · **89,8% ± 2,0** · prof. 9,60 vs 6,06 |
| `v10/v10-benchmark-profe1-20261226-190915` | challenge, `benchmark-A`, 200 partides, `parallel=1` | v1.0 (`src/`, `MyPlayer()`) vs profe1 | 176-14-10 · **90,5% ± 1,9** · prof. 9,64 vs 6,13 |
