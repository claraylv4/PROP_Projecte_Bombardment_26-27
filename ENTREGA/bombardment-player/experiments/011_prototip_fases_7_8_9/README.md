# 011_prototip_fases_7_8_9 · rendiment, heurística i null move (26/12)

**Aquests resultats NO són del codi lliurat.** Són d'un prototip escrit fora de `src/`, a partir
de la v0.9 (commit `ee26494`). El canvi de codi és a `prototips/fase7-8-9.patch` (arrel del repositori, fora del zip)
i el jar provat a `challenges/jars/proto-f9.jar`. 

Totes les proves: 200 ms/jugada + 100 ms de marge, 0 incidències, temps màxim 207–216 ms. Els challenges entre
versions: `prova-100`, 200 partides, `parallel=4`, un darrere l'altre. Els benchmarks: `parallel=1`.
Els fitxers de `config/` apunten al jar del scratchpad: canvieu el camí per `challenges/jars/proto-f9.jar`.

Constructor del prototip: `MyPlayer(nom, depth, "opcions")`, opcions separades per `;`:
`m/t/f/r/a<n>` pesos (material, amenaça, fragilitat, cursa, avanç), `s` avanç segur, `z<n>` bonus de zona,
`as` avanç escalat pel nombre de pedres, `nm` null move, `R<n>` reducció del null move. `-` = v0.9 ràpida.

## Fase 7 · rendiment (`rendiment/`, `banc/`)

Perfil amb JFR de la v0.9 a 200 ms (93 posicions): heurística 36% del temps, ordenació 38%, còpia del tauler i
`movePiece` menys del 10%. Canvis (la cerca és exactament la mateixa):

- `ZobristStatus` manté dos bitboards (`long`, un bit per casella) i aplica la jugada directament sobre el tauler,
  sense `isLegal` ni `setCell`; `getMoves` amb la llista ja dimensionada.
- `Heuristic` i `tacticalMoves` compten els veïns de cada pedra amb dos `Long.bitCount`.
- `MoveOrderer.order` ordena amb arrays i inserció (mateix ordre estable), i calcula el balanç i la victòria
  d'una explosió en un sol recorregut.

Comprovacions: `banc/Check.java` compara 1.488.145 jugades de 3.000 partides aleatòries amb el `GameStatus`
original (tauler, torn, guanyador, pedres, hash, jugades, heurística i `tacticalMoves`): cap diferència.
A profunditat fixa (2–6, 93 posicions), mateixos nodes, valor i jugada que la v0.9 a 93/93.

| Mesura | v0.9 | ràpida |
|---|---|---|
| Nodes per jugada a 200 ms (mig joc) | 224.910 | 502.503 (×2,2) |
| Profunditat mitjana a 200 ms (mig joc) | 7,00 | 7,57 |
| Challenge ràpida vs v0.9 | — | 115-52-33 · **65,8% ± 3,0** · Elo +113 · prof. 8,81 vs 8,15 |

## Fase 9 · heurística (`heuristica/`), cada variant contra la ràpida (pesos per defecte: m10 t0 f2 r0 a1, zona 6)

| Variant | Resultat |
|---|---|
| `f0` sense fragilitat | 140-44-16 · **74,0% ± 2,9** · Elo +182 |
| `m14` material 14 | 126-43-31 · **70,8% ± 2,9** · Elo +153 |
| `s` avanç segur | 89-89-22 · **50,0% ± 3,3** |
| `t3` amenaça 3 | 75-91-34 · **46,0% ± 3,2** |
| `z4` bonus de zona 4 | 66-86-48 · **45,0% ± 3,1** |
| `z8` bonus de zona 8 | 74-98-28 · **44,0% ± 3,3** |
| `as` avanç escalat per pedres | 53-121-26 · **33,0% ± 3,1** |
| `a2` avanç 2 | 38-141-21 · **24,3% ± 2,8** |
| `f4` fragilitat 4 | 12-180-8 · **8,0% ± 1,8** |

## Fase 8 · null move (`nullmove/`), contra la ràpida

Si qui mou té més de 3 pedres, el rival no amenaça guanyar a la jugada següent, l'heurística ja arriba a beta
(o alfa) i la jugada anterior no era nul·la: es passa el torn i es mira a `depth - 1 - R` amb finestra nul·la.

| Variant | Resultat |
|---|---|
| `nm` (R = 2) | 105-64-31 · **60,3% ± 3,2** · prof. 9,60 vs 8,84 |
| `nm;R3` | 74-89-37 · **46,3% ± 3,2** · prof. 9,90 vs 9,04 |

## Combinació C = `f0;m14;nm` (`combinacio/`, `benchmark/`)

| Prova | Resultat |
|---|---|
| C vs ràpida | 148-49-3 · **74,8% ± 3,0** · Elo +189 · prof. 9,35 vs 8,06 |
| C sense null move vs C | 79-100-21 · **44,8% ± 3,3** |
| C amb material 20 vs C | 77-99-24 · **44,5% ± 3,3** |
| C amb fragilitat −2 vs C | 18-182-0 · **9,0% ± 2,0** |
| C vs profe1, `benchmark-A` | 180-13-7 · **91,8% ± 1,8** · Elo +418 · prof. 9,76 vs 6,10 · derrotes: 12 GOAL, 1 eliminació |
| C vs profe1, `benchmark-B` | 175-16-9 · **89,8% ± 2,0** · Elo +377 · prof. 9,60 vs 6,06 · derrotes: 16 GOAL |

Referència v0.9 contra profe1 (carpeta 010): `benchmark-A` 79,5%, `benchmark-B` 80,5%. A i B difereixen 2 punts
(menys d'1 error estàndard): no hi ha sobreajustament a les obertures.

## v1.0 · C passat a `src/` (`v10/`)

Codi del tag `v1.0-rendiment-heur` (commit `5f7463a`), jar `challenges/jars/v10.jar`, amb el `MyPlayer()`
per defecte. A profunditat fixa (4–6, 93 posicions) dona els mateixos nodes, valor i jugada que el prototip C.

| Fitxer | Obertures | Resultat |
|---|---|---|
| `v10-benchmark-profe1-20261226-190915` | `benchmark-A`, 200, `parallel=1` | 176-14-10 · **90,5% ± 1,9** · Elo +392 · prof. 9,64 vs 6,13 · temps màx. 209 ms · 0 incidències · derrotes: 14 GOAL |
