# Registre d'experiments

Una entrada per etapa, en ordre cronològic. Cada entrada té data, tag de GitHub, què s'ha fet,
quines proves s'han fet i amb quin resultat, i els fitxers que ho avalen (a `../experiments/`).
Vegeu el README del projecte (apartat "Registre d'experiments") per al detall.

## AAAA-MM-DD · `tag`
- **Què s'ha fet:** 
- **Proves:** 
- **Resultat:** 
- **Fitxers:** 
- **Conclusió:** 

## 2026-12-04 · `v0.0`
- **Què s'ha fet:** Enteniment del codi i del joc, primeres partides manuals contra el profe1, començar amb el codi minmax però inacabat 
- **Proves:** huma vs profe1 
- **Resultat:** 6 partides human vs profe1. 1 victoria : 5 derrotes. Les 2 partides del 12/12 eren amb profe1 a 1000 ms. 
- **Fitxers:** 
`Partides_0.md` 
`partida-20261212-143449.csv` i `.html` 
`partida-20261212-143741.csv` i `.html` 
- **Conclusió:** Hem jugat sense entendre res fins trobar patrons en les partides. El profe1 no et deixa passar de les seves fitxes. S'immola abans de que passis la fila en la que està. També hem vist que més avançades les partides alinia les seves fitxes però no entenem perquè i ni en quins casos. 

## 2026-12-11 · `v0.1`
- **Què s'ha fet:** Minmax clàssic amb poda alfa-beta a profunditat fixa 4. Valor terminal +- (WIN + profunditat restant). Heurística trivial (diferència de pedres) i comptador de nodes. Ara les partides de la UI es desen automaticament amb una classe auxiliar creada per fer el testing (bombardment-ui, 'GameLog.java'). 
- **Proves:** challenge v0.1 vs random i v0.1 vs profe1, 20 partides cadascun (obertures `prova-10`, 10 × 2 colors), 200 ms/jugada. Partides a la UI: v0.1 vs random (1), humà vs v0.1 (3) i v0.1 vs profe1 (2).
- **Resultat:** vs random 20-0-0 → 100,0% ± 0,0 · vs profe1 3-17-0 → 15,0% ± 8,2 · profunditat mitjana 4,00 vs 5,17 (profe1) · temps màxim 58 ms · incidències: cap. A la UI guanya les 4 partides contra random i humà, i perd les 2 contra profe1.
- **Fitxers:** 
`experiments/001_minmax_no_ids/fase1-random-20261211-101521.html` i `.csv`, `experiments/001_minmax_no_ids/fase1-profe1-20261211-101721.html` i `.csv`, partides de la UI 
`experiments/001_minmax_no_ids/partida-20261211-{100350,100557,100650,100729,100749}.html` i `.csv`, 
`experiments/001_minmax_no_ids/partida-20261211-094517.txt`.
- **Conclusió:** La cerca funciona però encara no guanya sempre a profe1 perque l'heurística és trivial i la profunditat més baixa. La nostra profunditat és de 4 que competeix contra la de profe1 que és de 5.17 que vol dir que està explorant un ~29% que nosaltres. Profe1 arriba més avall perquè aprofita tot el temps, el nostre jugador explora menys perquè no aprofita tot el temps que té. 

## 2026-12-11 · tag `v0.2-ids`
- **Què s'ha fet:** Aprofundiment iteratiu limitat per temps (commit `0a3f9c9`). Bucle de profunditat 1, 2, 3… que crida la cerca alfa-beta sencera. Quan el motor crida `timeout()`, el flag `volatile timeoutReached`, comprovat a cada node, atura la cerca i la iteració a mitges es descarta: es retorna la millor jugada de la darrera iteració completada. Jugada de reserva per si no s'acaba ni la profunditat 1, retorn immediat si només hi ha una jugada legal, i la millor jugada de la iteració anterior es mira primer. Heurística encara trivial (diferència de pedres).
- **Proves:** 5 tests JUnit de `TimeoutTest` (resposta a temps des de la posició inicial i des d'un final, timeout immediat, una sola jugada legal, profunditat fixa). Challenges v0.2 vs profe1 i v0.2 vs random, 20 partides cadascun (obertures `prova-10`, 10 × 2 colors), 200 ms/jugada, executats el 16/12 sobre el codi del commit `0a3f9c9`. Partida a la UI v0.2 vs v0.2.
- **Resultat:** tests 5/5 · vs profe1 4-16-0 → 20,0% ± 9,2 (Elo −241) · vs random 20-0-0 → 100,0% · profunditat mitjana 6,16 vs 5,31 (profe1); 5,07 vs random · temps màxim 215 ms (vs profe1) i 220 ms (vs random) · incidències: cap.
- **Fitxers:** 
`experiments/002_minmax_ids/tests-v0.2.txt`, `experiments/002_minmax_ids/fase2-profe1-20261216-180405.html` i `.csv`, `experiments/002_minmax_ids/fase2-random-20261216-180528.html` i `.csv`, `experiments/002_minmax_ids/partida-20261211-101137.html` i `.csv`.
- **Conclusió:** Ha pujat una mica la nostra puntuació del 15% al 20% dins del marge d'error de +- 9. Amb IDS fem servir més temps per recórrer l'arbre i obtenim una profunditat de 6.16, major que la del profe1 que és de 5.31 de manera que nosaltres també visitem més nodes que en l'anterior versió i que el profe1 en aquesta versió. Tot i així, estem visitant més nodes però no estem guanyant significativament més partides perque l'heurística encara és trivial. Una heurística més complexa serà més lenta i farà perdre profunditat. El control de temps funciona, no hi ha incidències i tenim un temps màxim d'uns 215-220ms < 300    

## 2026-12-12 · tag `v0.3-heur1`
- **Què s'ha fet:** Classe `Heuristic` (commit `31cadc6`): suma ponderada de 4 termes, tots calculats com a «el que tinc jo menys el que té el rival», en un sol recorregut del tauler. (1) Material proporcional: (meves − seves) / total, de manera que amb avantatge els intercanvis 1×1 fan pujar el valor i amb desavantatge el fan baixar. (2) Amenaça d'explosió: el millor `explosionBalance` positiu de cada bàndol (sencer per a qui mou, la meitat per a l'altre). (3) Fragilitat: parelles de pedres pròpies que es toquen. (4) Cursa: jugades que falten a la pedra més avançada de cada bàndol, tenint en compte qui mou. Els pesos es passen pel constructor de `MyPlayer` (pes 0 = terme desactivat). Pesos per defecte: material 10, amenaça 0, fragilitat 2, cursa 0.
- **Proves:** 17 tests JUnit (5 de `TimeoutTest` i 12 de `HeuristicTest`: tests d'ordre per a cada terme, simetria del mirall, antisimetria, posició inicial, valors lluny de WIN i 2 tests tàctics amb la cerca). Ablació contra profe1: 4 variants de pesos, 100 partides cadascuna (obertures `prova-50`, 50 × 2 colors), 200 ms/jugada, executada el 16/12 sobre el codi del commit `31cadc6`.
- **Resultat:** tests 17/17 · per defecte (10,0,2,0) 31-68-1 → 31,5% ± 4,6, prof. 4,90 vs 5,25 · només material (10,0,0,0) 29-71-0 → 29,0% ± 4,6, prof. 5,11 vs 5,22 · + amenaça (10,8,2,0) 25-73-2 → 26,0% ± 4,4, prof. 5,16 vs 5,58 · + cursa (10,0,2,20) 15-85-0 → 15,0% ± 3,6, prof. 4,81 vs 5,47 · temps màxim 213–217 ms · incidències: cap.
- **Fitxers:** 
`experiments/003_heuristica_v1/tests-v0.3.txt`, 
`experiments/003_heuristica_v1/fase3-defecte-profe1-20261216-182927.html` i `.csv`, 
`experiments/003_heuristica_v1/fase3-material-profe1-20261216-184822.html` i `.csv`, 
`experiments/003_heuristica_v1/fase3-amenaca-profe1-20261216-191211.html` i `.csv`, 
`experiments/003_heuristica_v1/fase3-cursa-profe1-20261216-193554.html` i `.csv`.
- **Conclusió:** La nostra puntuació ha pujat en comparació a la de l'implementació de IDS, d'un ~20% a un 31.5% (però cal tenir en compte que l'últim cop vam fer testing amb només 20 partides) amb un marge d'error menor (perquè ara hem fet testing amb 100). També aprofundim menys en la cerca, hem passat d'un 6.16 a un 4.90 i guanyem més partides ara, així que una avaluació millor compensa la profunditat que hem perdut. Hem vist com sí que l'heurística és més lenta i fa perdre profunditat. Si treiem fragilitat, la nostra puntuació baixa una mica pero a dins del marge d'error per tant no sabem si ajuda. Si afegim el terme d'amenaça també baixa, a 26% de puntuació i la diferència és semblant a l'error. Si afegim cursa, baixa molt, a la meitat, i la diferència supera l'error (perjudica molt, clarament). Els pesos per defecte (10 material, 0 ,2 fragility, 0) són la millor combinació que tenim. La cursa la deixarem desactivada per redissenyar-la o descartar-la en un futur. Amb l'amenaça i la fragilitat seguirem provant-les en més partides. 

## 2026-12-17 · `v0.4 ordering`
- **Què s'ha fet:** Per recuperar la profunditat que havíem sacrificat amb l'heurística, ordenem les jugades abans d'explorar-les. Hem implementat una nova classe `MoveOrderer`, que dona una puntuació a cada jugada i ordena la llista de més a menys a tots els nodes, no només a l'arrel. Mirem primer les explosions i després els passos, perquè són els moviments més decisius. Les franges, de més a menys:
    i. la millor jugada de la iteració anterior (només a l'arrel);
    ii. jugades que guanyen immediatament: un pas a la fila del fons, o una explosió que s'endú totes les pedres rivals sense endur-se totes les pròpies;
    iii. explosions amb balanç positiu, ordenades pel balanç;
    iv. la resta de passos, primer els que acaben més a prop del fons;
    v. al final, les explosions amb balanç ≤ 0.

  Cada puntuació es calcula un sol cop per llista. Killers i history estan implementats a la classe, però desactivats (`new MoveOrderer(false, false)`) per mesurar-los més endavant. `MyPlayer` ja fa servir aquesta ordenació. Tot està fet sobre l'heurística de l'entrada anterior, amb els pesos per defecte (10, 0, 2, 0).
- **Proves:**
  - Tests unitaris (`mvn test`).
  - Comparació a profunditat fixa entre la v0.3 (commit 2ec5c8b) i la v0.4, sobre 93 posicions aleatòries (llavor 42), a les profunditats 2 a 6. Es compara el valor a l'arrel, la jugada triada i els nodes explorats.
  - Challenges de la v0.4 contra profe1 i contra la v0.3 (cara a cara): 100 partides cadascun (obertures prova-50), 200 ms per jugada.
- **Resultat:**
  - Tests: 17/17.
  - Profunditat fixa:
    - valor a l'arrel idèntic en 93/93 posicions, a les profunditats 2 a 6;
    - nodes: −4% (profunditat 2), −15% (4), −31% (5) i −42% (6);
    - cost per node: 0,70 → 0,99 µs (≈ +40%);
    - temps per jugada: 4,1 → 5,7 ms a profunditat 4, i 233,9 → 194,7 ms a profunditat 6.
  - Contra profe1: 54-45-1 → 54,5% ± 5,0, Elo +31, profunditat 5,72 contra 5,40, temps màxim 212 ms, cap incidència.
  - Contra la v0.3: 72-26-2 → 73,0% ± 4,4, Elo +173, profunditat 5,81 contra 5,12, cap incidència del jugador.
    - Nota: a la partida 19 l'ordinador es va suspendre i hi va haver una jugada de 13.456 ms que no és del jugador. Sense aquella partida, el resultat és 72,7%.
- **Fitxers:**
  `experiments/004_ordenacio_jugades/tests-v0.4.txt`
  `experiments/004_ordenacio_jugades/fase4-ordenacio-profe1-20261217-222243.html` i `csv`
  `experiments/004_ordenacio_jugades/fase4-v04-vs-v03-20261218-000220.html` i `csv`
- **Conclusió:**
  L'ordenació no canvia les decisions del minimax, només la velocitat. El valor a l'arrel és idèntic en 93/93 posicions, així que l'ordenació és correcta. Com que a més explorem menys nodes, també és eficient.

  L'estalvi creix amb la profunditat. Com més nivells queden per sota, més gran és el subarbre que penja de cada branca podada, i per tant cada tall bo estalvia més nodes: a profunditat 2 gairebé no es nota (−4%), i a profunditat 6 ens estalviem el 42%. La contrapartida és que cada node costa un 40% més, perquè cal puntuar i ordenar les jugades. Per això a profunditat 4 la v0.4 encara és més lenta, i a partir de profunditat 5 ja és més ràpida. Com que a les partides de veritat juguem entre profunditat 5 i 6 (5,72 de mitjana), a la pràctica compensa.

  Com que l'ordenació no canvia la resposta, tot el temps estalviat es converteix en profunditat. Amb el mateix temps per jugada arribem a 5,72, per primer cop per sobre del profe1 (5,40). L'heurística ens havia fet baixar de 6,16 (v0.2) a 4,90 (v0.3). Ara n'hem recuperat 0,82 dels 1,26 nivells perduts, prop de dos terços.

  Contra profe1, la puntuació passa del 31,5% ± 4,6 (v0.3) al 54,5% ± 5,0 (v0.4). Són 23 punts de diferència, molt més que l'error, així que la millora és significativa.

  Al cara a cara, la v0.4 treu un 73% contra la v0.3, 23 punts per sobre del 50% que donaria un empat. Això és unes cinc vegades l'error (±4,4), així que la v0.4 és clarament millor que la v0.3.

  Ara intentarem millorar l'heurística i provar killers i history per separat per veuer què aporten cadascun. 