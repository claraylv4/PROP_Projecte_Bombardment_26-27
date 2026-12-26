# 009_prototip_cerca · prototip de les millores de cerca de la fase 8 (26/12)

**Aquests resultats NO són del codi lliurat.** Són d'un prototip que ha escrit Claude (IA) fora de
`src/`: una còpia de la v0.8 amb les millores que quedaven de la fase 8, activables amb
`MyPlayer(nom, depth, "flags")`. Serveixen per triar quines millores implementem nosaltres; les proves del
registre es repetiran amb el nostre codi. Cal declarar-ho a la secció d'ús de la IA de `doc/memoria.md`.

Referència: v0.8 (QA, commit `1087061`), congelada a `challenges/jars/v08.jar`. El prototip sense cap flag
dona el mateix valor, la mateixa jugada i els mateixos nodes que la v0.8 a 93/93 posicions (profunditats 2–6).

| Flag | Millora |
|---|---|
| `a` | aspiration windows a l'arrel, finestra ±20 |
| `p` | PVS: el primer fill amb la finestra sencera; la resta amb finestra nul·la i, si cal, es torna a cercar |
| `e` | extensió d'un nivell quan un pas deixa una pedra a una fila de la meta amb una casella lliure |
| `l` | LMR: a partir de la 4a jugada, amb profunditat ≥ 3, els passos que acaben a més de 2 files de la meta es miren a `depth-2` amb finestra nul·la; si superen la finestra, es torna a cercar |
| `t` | quiescence amb amenaces: si el rival té una pedra a una fila de la meta amb una casella lliure (i qui mou no guanya ja), no hi ha *stand pat* i només es miren les explosions de pedres pròpies que toquen la pedra que amenaça; sense cap defensa, és derrota |

## Banc de proves (`banc/`)

`Bench.java` carrega cada versió en un ClassLoader propi. `timed.sh` i `run.sh` són els scripts
d'execució. Posicions: llavor 42, 93 posicions de 4 a 33 jugades aleatòries (mig joc), com a
`tests-v0.4.txt`; i llavor 99, 93 posicions de 30 a 79 jugades (final).

- `profunditat-fixa-93.txt`: profunditats 2–6, nodes i valor a l'arrel de cada variant comparats amb la v0.8. Els temps
  d'aquest fitxer no són fiables: s'ha executat amb un challenge en marxa a la mateixa màquina.
- `profunditat-200ms.txt`: IDS amb timeout real a 200 ms (`-Xmx1g -XX:ActiveProcessorCount=1`), un jugador nou a cada posició.

| Variant | Nodes a prof. 6 (vs v0.8) | Mateix valor a prof. 6 | Prof. mitjana a 200 ms: mig joc | Final |
|---|---|---|---|---|
| v0.8 | 52.189 | — | 6,35 | 6,17 |
| `a` | −0,2% | 93/93 | 6,38 | 6,17 |
| `p` | −7,2% | 93/93 | 6,40 | 6,18 |
| `ap` | −7,3% | 93/93 | 6,42 | 6,18 |
| `e` | +10,7% | 81/93 | 6,05 | 5,58 |
| `l` | −30,6% | 61/93 | 6,77 | 6,25 |
| `pl` | −36,0% | 56/93 | 6,85 | 6,26 |
| `t` | −1,0% | 87/93 | 6,39 | 6,18 |
| `plt` | −38,4% | 56/93 | 6,86 | 6,23 |

## Challenges contra la v0.8 (200 ms/jugada)

| Fitxer | Obertures, partides | Variant | Resultat |
|---|---|---|---|
| `ronda1/f8b-plt-vs-v08-20261226-030715` | `prova-100`, 200 | PLT vs v0.8 | 99-67-34 · **58,0% ± 3,2** · Elo +56 · prof. 7,78 vs 7,27 · temps màx. 215 / 212 ms · 0 incidències |
| `ronda1/f8b-pl-vs-v08-20261226-032044` | `prova-100`, 200 | PL vs v0.8 | 87-90-23 · **49,3% ± 3,3** · Elo −5 · prof. 7,30 vs 6,76 · temps màx. 229 / 230 ms · 0 incidències |
| `ronda1/f8b-t-vs-v08-20261226-033402` | `prova-100`, 200 | T vs v0.8 | 92-74-34 · **54,5% ± 3,2** · Elo +31 · prof. 7,33 vs 7,37 · temps màx. 226 / 228 ms · 0 incidències |
| `ronda1/f8b-ap-vs-v08-20261226-034707` | `prova-100`, 200 | AP vs v0.8 | 94-79-27 · **53,8% ± 3,3** · Elo +26 · prof. 7,34 vs 7,29 · temps màx. 223 / 214 ms · 0 incidències |
| `ronda1/f8b-e-vs-v08-20261226-040031` | `prova-100`, 200 | E vs v0.8 | 81-82-37 · **49,8% ± 3,2** · Elo −2 · prof. 7,32 vs 7,73 · temps màx. 215 / 217 ms · 0 incidències |
| `ronda2/f8b-plt-vs-v08-p25-20261226-041452` | `prova-25`, 50 | PLT vs v0.8 | 25-17-8 · **58,0% ± 6,4** · Elo +56 · prof. 7,62 vs 7,15 · temps màx. 246 / 253 ms (\*) · 0 incidències |
| `ronda2/f8b-t-vs-v08-p25-20261226-041449` | `prova-25`, 50 | T vs v0.8 | 20-22-8 · **48,0% ± 6,5** · Elo −14 · prof. 7,35 vs 7,41 · temps màx. 285 / 253 ms (\*) · 0 incidències |
| `ronda2/f8b-plt-vs-t-parcial-85.log` | `prova-100`, 85 de 200 | PLT vs T | 38-31-16 · 54,1% ± 5,4 (aturat a mitges; només el log, sense `.html`/`.csv`) |

Ronda 1: un challenge darrere l'altre, cadascun amb `parallel=4`. Ronda 2: els dos challenges de `prova-25` alhora
(8 partides simultànies), per això el temps màxim és més alt, també per a la v0.8.

(\*) Límit: 200 + 100 ms de marge.

## Benchmark contra profe1 (`benchmark/`)

PLT amb la configuració del benchmark oficial 1, però amb `parallel=4` (l'oficial és 1).
Referència: v0.8 (QA) amb `parallel=1` (carpeta 008): `benchmark-A` 74,0% ± 3,0, `benchmark-B` 76,0% ± 2,9.

| Fitxer | Obertures, partides | Variant | Resultat |
|---|---|---|---|
| `benchmark/f8b-plt-benchmark-profe1-20261226-042857` | `benchmark-A`, 200 | PLT vs profe1 | 156-33-11 · **80,8% ± 2,7** · Elo +249 · prof. 7,16 vs 5,70 · temps màx. 217 / 219 ms · 0 incidències · blanques 76,5/100, negres 85/100 · derrotes: 24 GOAL, 9 eliminació |
| `benchmark/f8b-plt-validacio-profe1-20261226-044028` | `benchmark-B`, 200 | PLT vs profe1 | 145-38-17 · **76,8% ± 2,8** · Elo +207 · prof. 7,34 vs 5,88 · temps màx. 220 / 219 ms · 0 incidències · blanques 78/100, negres 75,5/100 · derrotes: 28 GOAL, 10 eliminació |
