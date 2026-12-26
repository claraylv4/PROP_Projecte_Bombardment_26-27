# 010_v09_pvs_lmr · v0.9: PVS + LMR + quiescence amb amenaces (26/12)

Codi de la branca `v0.9-pvs-lmr`, escrit per Claude (IA) a partir del prototip de la carpeta 009. Cal declarar-ho
a la secció d'ús de la IA de `doc/memoria.md`. Jugador provat: `challenges/jars/v09.jar` (congelat per a aquestes
proves), amb el constructor `MyPlayer(nom, depth, pvs, lmr, qThreat, killers, history)`. Referència:
`challenges/jars/v08.jar`. La LMR redueix a partir de la 4a jugada (`LMR_FROM = 3`) amb profunditat restant ≥ 3.

Tots els challenges són a 200 ms/jugada + 100 ms de marge, llançats un darrere l'altre (de 04:51 a 08:22). Cap
incidència a cap; temps màxim de resposta entre 207 i 215 ms. Els fitxers de `config/` apunten al jar del
scratchpad: per repetir-los, canvieu el camí per `challenges/jars/v09.jar`. Les variants de la LMR (`from2`,
`from5`, `min4`) eren còpies del codi amb la constant canviada i no s'han conservat.

## Contra profe1 (`benchmark/`, `parallel=1` com l'oficial)

| Fitxer | Obertures | Resultat (v0.8 a la carpeta 008) |
|---|---|---|
| `v09-plt-benchmark-profe1-20261226-063003` | `benchmark-A`, 200 | 152-34-14 · **79,5% ± 2,7** · Elo +235 · prof. 7,76 vs 5,93 (v0.8: 74,0%) |
| `v09-plt-validacio-profe1-20261226-071434` | `benchmark-B`, 200 | 154-32-14 · **80,5% ± 2,6** · Elo +246 · prof. 7,67 vs 6,00 (v0.8: 76,0%) |

## Ablació contra la v0.8 (`ablacio/`, `prova-100`, 200 partides, `parallel=4`)

| Variant | Resultat |
|---|---|
| PVS + LMR + amenaces | 93-65-42 · **57,0% ± 3,1** · Elo +49 · prof. 8,43 vs 7,79 |
| sense amenaces (PVS + LMR) | 85-69-46 · **54,0% ± 3,1** · Elo +28 · prof. 8,61 vs 7,94 |
| sense LMR (PVS + amenaces) | 85-73-42 · **53,0% ± 3,1** · Elo +21 · prof. 8,07 vs 8,03 |
| sense PVS (LMR + amenaces) | 91-81-28 · **52,5% ± 3,3** · Elo +17 · prof. 8,05 vs 7,48 |

## Paràmetres de la LMR contra PLT (`lmr/`, `prova-100`, 200 partides)

| Variant | Resultat |
|---|---|
| `from2`: a partir de la 3a jugada | 73-84-43 · **47,3% ± 3,1** · prof. 8,54 vs 8,47 |
| `from5`: a partir de la 6a jugada | 79-83-38 · **49,0% ± 3,2** · prof. 8,18 vs 8,31 |
| `min4`: profunditat restant ≥ 4 | 90-84-26 · **51,5% ± 3,3** · prof. 7,69 vs 7,98 |

## Killers i history a sobre de PLT (`ordenacio/`, `prova-100`, 200 partides)

| Variant | Resultat |
|---|---|
| PLT + killers | 72-93-35 · **44,8% ± 3,2** · Elo −37 · prof. 8,07 vs 8,18 |
| PLT + history | 56-110-34 · **36,5% ± 3,1** · Elo −96 · prof. 7,93 vs 8,14 |

Decisió: v0.9 = PVS + LMR + amenaces, LMR sense canvis, sense killers ni history. És el `MyPlayer()` per defecte.
