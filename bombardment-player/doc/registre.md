# Registre d'experiments

Una entrada per etapa, en ordre cronològic. Cada entrada té data, tag de GitHub, què s'ha fet,
quines proves s'han fet i amb quin resultat, i els fitxers que ho avalen (a `../experiments/`).
Vegeu el README del projecte (apartat "Registre d'experiments") per al detall.

## 2026-12-DD · `tag`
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

## 2026-12-18 · `v0.5 killers-history`
- **Què s'ha fet:** A la versió anterior ja teníem killers i history a la nova classe `MoveOrderer` però estaven desactivats. Ara els hem connectat a la cerca per veure si podem aconseguir més profunditat. Tant `killers` com  `history` aprenen durant la cerca quines jugades provoquen talls, i les posen davant de les branques que venen després. Només les fem servir per als passos, no per les explosions ja que s'ordenen per balanç. Llavors, quan un pas provoca un tall a `max` o `min`, es guarda com a killer i s'actualitza a la `history`. 

A `killers` per cada ply guardem les 2 últimes jugades que han provocat un tall, sense duplicats i amb la més recent primer. La idea és que una jugada que talli una branca probablement també tallarà branques germanes que tenen la mateixa profunditat. Els killers s'esborren al principi de cada moviment perque els ply de la jugada anterior ja no corresponen a les mateixes posicions. 

`history` és una taula origen-destí a la qual es suma `depth^2` cada cop que un pas provoca un tall. Pesa més un tall a prop de l'arrel perquè estalvia més feina. A diferència de killers, `history` es conserva d'una jugada a la següent. A cada `move()` es divideix entre 2, perquè la informació vella pesi menys sense perdre-la del tot. 

Les franges de l'ordenació queden així, de més a menys:
  i. la millor jugada de la iteració anterior (només a l'arrel);
  ii. jugades que guanyen immediatament;
  iii. explosions amb balanç positiu, ordenades pel balanç;
  iv. primer killer del ply;
  v. segon killer del ply;
  vi. la resta de passos, ordenats per la history més un petit extra com més a prop del fons acaben. La history està limitada perquè un pas no passi mai per davant d'un killer;
  vii. al final, les explosions amb balanç ≤ 0.

Per poder comparar les variants, hem afegit el constructor `MyPlayer(nom, depth, killers, history)`, que activa o desactiva cada tècnica. Totes les variants fan servir l'heurística amb els pesos per defecte (10, 0, 2, 0) i la resta de l'ordenació de la v0.4. 

- **Proves:** 
  - Tests 17/17 
  - Tests unitaris (`mvn test`).
  - versió anterior vs killers, versió anterior vs history, versió anterior vs history+killers, 93 posicions aleatòries, llavor 42, profunditats 3 a 6, comparació de valor a l'arrel, nodes i ms.
  - challenges: 3 versions contra profe1 i 2 cara a cara contra la versió anterior. 100 partides cadascun (prova-50), a 200 ms. 
- **Resultat:** 
  - Profunditat fixa:
    - el valor a l'arrel és idèntic en 93/93 posicions a totes les profunditats;
    - a profunditat 6, els nodes baixen un −65% amb killers, un −56% amb history i un −65% amb k+h (k+h ≈ killers sols);
    - a diferència de la v0.4, el temps baixa a totes les profunditats: a prof. 6 passa de 207 a 81 ms amb killers.
  - Nodes per partida: 175k amb killers, 180k amb history i 163k amb k+h, contra 204k de la v0.4.
  - Desempats:
    - en el 79% de les posicions hi ha més d'una jugada amb el millor valor (4,4 de mitjana);
    - amb el mateix jugador durant tota la partida, la variant amb killers tria la mateixa jugada que la v0.4 en el 100% dels casos, i les variants amb history en el ~90%.

| Variant | Rival | V-D-T | Puntuació | Elo | Prof. (nostra vs rival) |
|---|---|---|---|---|---|
| +killers | profe1 | 46-53-1 | 46,5% ± 5,0 | −24 | 5,89 vs 5,40 |
| +history | profe1 | 41-58-1 | 41,5% ± 4,9 | −60 | 5,65 vs 5,41 |
| +k+h | profe1 | 38-59-3 | 39,5% ± 4,8 | −74 | 5,95 vs 5,55 |
| +killers | v0.4 | 43-54-3 | 44,5% ± 4,9 | −38 | 6,15 vs 6,04 |
| +k+h | v0.4 | 38-62-0 | 38,0% ± 4,9 | −85 | 5,91 vs 5,83 |

Referència: v0.4 vs profe1 = 54-45-1, 54,5% ± 5,0, prof. 5,72 vs 5,40. Temps màxim 212–216 ms, cap incidència.

- **Fitxers:** 
`experiments/005_killers_history/tests-v0.5.txt`
`experiments/005_killers_history/fase5-killers-profe1-20261218-121406.html` i `csv`
`experiments/005_killers_history/fase5-history-profe1-20261218-123832.html` i `csv`
`experiments/005_killers_history/fase5-kh-profe1-20261218-130329.html` i `csv`
`experiments/005_killers_history/fase5-kh-vs-v04-20261218-132856.html` i `csv`
`experiments/005_killers_history/fase5-killers-vs-v04-20261218-135608.html` i `csv`
- **Conclusió:** 
`killers` i `history` són correctes i eficients. El valor de l'arrel no canvia i estalvien més nodes que l'ordenació de la v0.4, amb un cost molt baix (consultar taula). Tot i així, no fan guanyar més: 
- Killers contra profe1: 46,5 contra 54,5. La diferència és de 8 punts i l'error combinat és d'uns ±7, així que no és significativa.
- K+h contra profe1: 39,5 contra 54,5. Són 15 punts, així que sí que és significativa.
- Cara a cara: killers treu un 44,5%, a 1,1 vegades l'error del 50%, i no és significatiu. K+h treu un 38%, a 2,4 vegades l'error, i no aporten res.
La `history` empitjora perquè hi ha molts empats a l'arrel i el desempat el decideix l'ordre de les jugades. A la versió anterior, el desempat era l'extra d'avanç. La history passa per davant d'aquest extra i canvia la jugada triada en aproximadament 1 de cada 10 jugades a favor dels passos que avancen menys. A més, la history es conserva entre jugades, cosa que no passava a les proves de profunditat fixa (un jugador nou a cada posició): per això allà no es veia cap diferència. 

En el cas de killers, a la mateixa profunditat decideix exactament igual que la versió anterior i arriba una mica més avall (ara 6.15 abans 6.04). Per tant, l'única diferència possible ve de les jugades on arriba a una altra profunditat. O bé és soroll, o aprofundir un nivell més no sempre ajuda amb aquesta heurística. 
Amb tot això, el jugador per defecte continua sent la v0.4, sense killers ni history. Podem millorar no fent servir la history a l'arrel o mantenir l'avanç com a desempat principal, o també quedar-se només amb els killers i tornar-los a provar quan l'heurística sigui millor. 

## 2026-12-DD · `v0.6 ablació`
- **Què s'ha fet:** No hem canviat el codi del jugador, és el de la v0.4 amb ordenacióo de jugades sense killers ni history. L'ablació de la tercera entrada es va fer quan la cerca arribava a profunditat 4.9 sense ordenació. Ara que hem aconseguit una profunditat de 5.7, un terme de l'heurística pot valer diferent si la cerca veu més lluny. No vam poder obtenir conclusions molt sòlides de cada camp de l'heurística en la versió v0.3. 

A la versió v0.3 es van provar pesos d'amenaça i cursa de 8 i 20 respectivament i potser el problema era que el pes era massa alt, no el terme en sí. Per això hem provat amenaá amb 3 i cursa amb 5. 

- **Proves:** 
- mvn test: 17/17. Explica que comproven que el càlcul és correcte, no la força del jugador.
- 4 challenges contra profe1, de 100 partides cada un (prova-50), a 200 ms, un darrere l'altre i amb la suspensió de l'ordinador bloquejada.
- La referència és la v0.4 contra profe1, de la carpeta 004, que és el mateix codi.

- **Resultat:** 
Cap incidència, i el temps màxim per jugada entre 213 i 217 ms.

| Variant | Pesos (mat, ame, fra, cur) | V-D-T | Puntuació | Elo | Prof. (nostra vs profe1) | Temps màx. | v0.3 (mateixa variant) |
|---|---|---|---|---|---|---|---|
| **referència v0.4** (17/12) | 10, 0, 2, 0 | 54-45-1 | **54,5% ± 5,0** | +31 | 5,72 vs 5,40 | 212 ms | 31,5% ± 4,6 |
| només material | 10, 0, 0, 0 | 33-66-1 | **33,5% ± 4,7** | −119 | 6,24 vs 5,50 | 213 ms | 29,0% ± 4,6 |
| + amenaça | 10, 8, 2, 0 | 45-53-2 | **46,0% ± 5,0** | −28 | 5,95 vs 5,67 | 213 ms | 26,0% ± 4,4 |
| + amenaça suau | 10, 3, 2, 0 | 55-44-1 | **55,5% ± 5,0** | +38 | 5,91 vs 5,64 | 217 ms | — |
| + cursa suau | 10, 0, 2, 5 | 35-61-4 | **37,0% ± 4,7** | −92 | 5,70 vs 5,83 | 214 ms | — |

Contra profe1, 100 partides (`prova-50`), 200 ms/jugada, executades una darrere l'altra amb la suspensió de l'ordinador bloquejada. Cap incidència en cap challenge. A la v0.3, la cursa es va provar amb pes 20 (10, 0, 2, 20) i va treure un 15,0% ± 3,6. 
- **Fitxers:** 
`/experiments/006_heuristica_ablacio/` 
`fase6-amenaca-profe1-20261223-165106.csv` i `.html`
`fase6-amenaca-suau-profe1-20261223-171529.csv` i `.html` 
`fase6-cursa-suau-profe1-20261223-174031.csv` i `.html`
`fase6-material-profe1-20261223-162704.csv`i `.html`
- **Conclusió:**
  El primer que es veu és que la fragilitat aporta, i ara ho podem demostrar. Si traiem el terme i ens quedem només amb el material, la puntuació contra profe1 baixa del 54,5% de la referència a un 33,5%. Són 21 punts de diferència, amb un error combinat d'uns ±7, és a dir, unes tres vegades l'error. Per tant, la diferència és significativa. És lo més important d'aquesta entrada, perquè a la v0.3 no ho vam poder demostrar. Creiem que el que ha canviat és la profunditat. Amb l'ordenació, la cerca arriba més avall, i a partir d'aquí la fragilitat ja té prou marge per marcar la diferència.
  
  Sense fragilitat, la cerca arriba més avall (6,24 contra 5,72), i tot i així treu molta menys puntuació. D'això en traiem que una avaluació millor val més que mig nivell de profunditat. Ara bé, aquesta diferència de profunditat no la podem atribuir al cost de calcular la fragilitat. El codi calcula les parelles de pedres encara que el pes sigui 0, així que el cost és el mateix en els dos casos.

  Amb l'amenaça no podem afirmar res. Amb pes 3 traiem un 55,5%, pràcticament el mateix que la referència (54,5%), i la profunditat tampoc canvia (5,91 contra 5,95). Amb pes 8 baixem a un 46,0%. Comparat amb l'amenaça 3 són 9,5 punts, unes 1,3 vegades l'error, i comparat amb la referència són 8,5 punts. Cap de les dues diferències és significativa. Per tant, no està demostrat que l'amenaça aporti res, ni amb pes 3 ni amb pes 8. Com a molt, amb pes alt sembla que empitjora, però per decidir-ho caldrien més partides.

  La cursa, en canvi, fa mal clarament. Amb pes 5, la puntuació baixa de 54,5% a 37,0%. Són 17,5 punts, unes 2,5 vegades l'error, i per tant és significatiu. Com que a la v0.3 també empitjorava amb pes 20, el problema no és el pes, sinó el disseny del terme. La nostra hipòtesi és que el terme només mira la pedra més avançada. No té en compte si el rival la pot bloquejar o fer esclatar, i això fa que el jugador avanci pedres que després perd.

  Cal tenir en compte les limitacions d'aquestes proves. La referència és d'un altre dia, no s'ha tornat a jugar a la mateixa sessió. Amb 100 partides tenim un error d'uns ±5 punts, que no és prou per veure diferències petites. Només hem jugat amb les obertures prova-50. I els pesos s'han provat a salts, no amb un escombrat fi.

  Amb tot això, mantenim els pesos per defecte de la v0.4 (10, 0, 2, 0). La fragilitat queda demostrada. Cap valor d'amenaça millora la referència de manera significativa, i la cursa empitjora amb qualsevol pes que hem provat.

  Com a propers passos, volem enfrontar la referència a l'amenaça suau amb 200 partides o en un cara a cara directe, per saber si el pes 3 aporta alguna cosa. També hem de decidir si redissenyem la cursa perquè tingui en compte si la pedra està en perill, o si la descartem.