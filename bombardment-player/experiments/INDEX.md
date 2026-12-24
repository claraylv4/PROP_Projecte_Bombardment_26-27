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
