# Registre d'experiments

Una entrada per etapa, en ordre cronològic. Cada entrada té data, tag de GitHub, què s'ha fet,
quines proves s'han fet i amb quin resultat, i els fitxers que ho avalen (a `../experiments/`).
Vegeu el README del projecte (apartat "Registre d'experiments") per al detall.

## 2026-12-04 · tag `v0.0`
- **Què s'ha fet:** Enteniment del codi i del joc, primeres partides manuals contra el profe1, començar amb el codi minmax però inacabat 
- **Proves:** huma vs profe1 
- **Resultat:** 6 partides human vs profe1. 1 victoria : 5 derrotes. Les 2 partides del 12/12 eren amb profe1 a 1000 ms. 
- **Fitxers:** 
`Partides_0.md` 
`partida-20261212-143449.csv` i `.html` 
`partida-20261212-143741.csv` i `.html` 
- **Conclusió:** Hem jugat sense entendre res fins trobar patrons en les partides. El profe1 no et deixa passar de les seves fitxes. S'immola abans de que passis la fila en la que està. També hem vist que més avançades les partides alinia les seves fitxes però no entenem perquè i ni en quins casos. 

## 2026-12-11 · tag `v0.1`
- **Què s'ha fet:** Minmax clàssic amb poda alfa-beta a profunditat fixa 4. Valor terminal +- (WIN + profunditat restant). Heurística trivial (diferència de pedres) i comptador de nodes. Ara les partides de la UI es desen automaticament amb una classe auxiliar creada per fer el testing (bombardment-ui, 'GameLog.java'). 
- **Proves:** challenge v0.1 vs random i v0.1 vs profe1, 20 partides cadascun (obertures `prova-10`, 10 × 2 colors), 200 ms/jugada. Partides a la UI: v0.1 vs random (1), humà vs v0.1 (3) i v0.1 vs profe1 (2).
- **Resultat:** vs random 20-0-0 → 100,0% ± 0,0 · vs profe1 3-17-0 → 15,0% ± 8,2 · profunditat mitjana 4,00 vs 5,17 (profe1) · temps màxim 58 ms · incidències: cap. A la UI guanya les 4 partides contra random i humà, i perd les 2 contra profe1.
- **Fitxers:** 
`experiments/001_minmax_no_ids/fase1-random-20261211-101521.html` i `.csv`, `experiments/001_minmax_no_ids/fase1-profe1-20261211-101721.html` i `.csv`, partides de la UI 
`experiments/001_minmax_no_ids/partida-20261211-{100350,100557,100650,100729,100749}.html` i `.csv`, 
`experiments/001_minmax_no_ids/partida-20261211-094517.txt`.
- **Conclusió:** La cerca funciona però encara no guanya sempre a profe1 perque l'heurística és trivial i la profunditat més baixa. La nostra profunditat és de 4 que competeix contra la de profe1 que és de 5.17 que vol dir que arriba un ~29% més avall que nosaltres. Profe1 arriba més avall perquè aprofita tot el temps, el nostre jugador explora menys perquè no aprofita tot el temps que té. 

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

## 2026-12-17 · tag `v0.4-ordering`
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

  Com que l'ordenació no canvia la resposta, tot el temps estalviat es converteix en profunditat. Amb el mateix temps per jugada arribem a 5,72, altre cop per sobre del profe1 (5,40), com a la v0.2. L'heurística ens havia fet baixar de 6,16 (v0.2) a 4,90 (v0.3). Ara n'hem recuperat 0,82 dels 1,26 nivells perduts, prop de dos terços.

  Contra profe1, la puntuació passa del 31,5% ± 4,6 (v0.3) al 54,5% ± 5,0 (v0.4). Són 23 punts de diferència, molt més que l'error, així que la millora és significativa.

  Al cara a cara, la v0.4 treu un 73% contra la v0.3, 23 punts per sobre del 50% que donaria un empat. Això és unes cinc vegades l'error (±4,4), així que la v0.4 és clarament millor que la v0.3.

  Ara intentarem millorar l'heurística i provar killers i history per separat per veure què aporten cadascun. 

## 2026-12-18 · tag `v0.5-killers-history`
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

## 2026-12-23 · tag `v0.6-ablacio`
- **Què s'ha fet:** 
  No hem canviat el codi del jugador, és el de la v0.4 amb ordenació de jugades sense killers ni history. L'ablació de la tercera entrada es va fer quan la cerca arribava a profunditat 4.9 sense ordenació. Ara que hem aconseguit una profunditat de 5.7, un terme de l'heurística pot valer diferent si la cerca veu més lluny. No vam poder obtenir conclusions molt sòlides de cada camp de l'heurística en la versió v0.3. 

  A la versió v0.3 es van provar pesos d'amenaça i cursa de 8 i 20 respectivament i potser el problema era que el pes era massa alt, no el terme en si. Per això hem provat amenaça amb 3 i cursa amb 5. 

  Abans es deixava la referència i l'amenaça les hem enfrontat directament a la mateixa sessió i amb més partides afegint-hi un joc nou d'obertures que hem demanat a la IA. Té 100 obertures de 4 jugades aleatòries, només passos, i no comparteix cap obertura amb `prova-50` ni amb els benchmarks. 

- **Proves:** 
- mvn test: 17/17. Comproven que el càlcul és correcte però no que el jugador sigui bo. 
- 4 challenges contra profe1, de 100 partides cada un (prova-50), a 200 ms, un darrere l'altre i amb la suspensió de l'ordinador bloquejada.
- La referència és la v0.4 contra profe1, de la carpeta 004, que és el mateix codi.
- cara a cara amenaça suau (10, 3, 2, 0) vs la referència v0.4 (10, 0, 2, 0), 200 partides, 200 ms.- El jugador per al comit v0.6 i v0.4 és el mateix. 

- **Resultat:** 
  | Variant | Pesos (mat, ame, fra, cur) | V-D-T | Puntuació | Elo | Prof. (nostra vs profe1) | Temps màx. | v0.3 (mateixa variant) |
  |---|---|---|---|---|---|---|---|
  | **referència v0.4** (17/12) | 10, 0, 2, 0 | 54-45-1 | **54,5% ± 5,0** | +31 | 5,72 vs 5,40 | 212 ms | 31,5% ± 4,6 |
  | només material | 10, 0, 0, 0 | 33-66-1 | **33,5% ± 4,7** | −119 | 6,24 vs 5,50 | 213 ms | 29,0% ± 4,6 |
  | + amenaça | 10, 8, 2, 0 | 45-53-2 | **46,0% ± 5,0** | −28 | 5,95 vs 5,67 | 213 ms | 26,0% ± 4,4 |
  | + amenaça suau | 10, 3, 2, 0 | 55-44-1 | **55,5% ± 5,0** | +38 | 5,91 vs 5,64 | 217 ms | — |
  | + cursa suau | 10, 0, 2, 5 | 35-61-4 | **37,0% ± 4,7** | −92 | 5,70 vs 5,83 | 214 ms | — |
  | amenaça suau vs referència | 10, 3, 2, 0 vs 10, 0, 2, 0 | 87-103-10 | **46,0% ± 3,4** | −28 | 6,29 vs 6,27 | 215 / 213 ms | — |

  Contra profe1, 100 partides (`prova-50`), 200 ms/jugada, executades una darrere l'altra amb la suspensió de l'ordinador bloquejada. Cap incidència en cap challenge. A la v0.3, la cursa es va provar amb pes 20 (10, 0, 2, 20) i va treure un 15,0% ± 3,6. 


- **Fitxers:** 
`experiments/006_heuristica_ablacio/...` 
`fase6-amenaca-profe1-20261223-165106.csv` i `.html`
`fase6-amenaca-suau-profe1-20261223-171529.csv` i `.html` 
`fase6-cursa-suau-profe1-20261223-174031.csv` i `.html`
`fase6-material-profe1-20261223-162704.csv` i `.html`
`tests-v0.6.txt` 
`fase6-amenaca-suau-vs-ref-200-20261223-231427.csv` i `.html`

`openings/prova-100-8x8.txt`

- **Conclusió:**
  Hem vist que la fragilitat aporta. Sense aquest terme, amb només el material, la puntuació contra profe1 baixa del 54,5% al 33,5%: 21 punts, unes tres vegades l'error combinat (±7). A la v0.3 no ho vam poder veure, perquè la diferència (31,5 contra 29,0) quedava dins de l'error. Creiem que el canvi ve de l'ordenació: ara la cerca arriba més avall, i això dona marge a la fragilitat per notar-se.

  Sense fragilitat, la cerca arriba més avall (6,24 contra 5,72) i, tot i així, treu molta menys puntuació. Una avaluació millor val més que mig nivell de profunditat. Aquesta diferència de profunditat no ve del cost de calcular la fragilitat, perquè el codi calcula les parelles de pedres encara que el pes sigui 0.

  Amb l'amenaça no podem afirmar res encara. Amb pes 3 traiem un 55,5%, el mateix que la referència (54,5%), arribant una mica més avall (5,91 contra 5,72). Amb pes 8 baixem al 46,0%, però ni els 9,5 punts respecte del pes 3 ni els 8,5 respecte de la referència superen l'error. Amb pes alt sembla que empitjora, però no ho podem afirmar. Entre el pes 3 i la referència només hi ha 1 punt de diferència, i amb 100 partides no es poden distingir.

  Per resoldre-ho, hem enfrontat directament l'amenaça suau (10, 3, 2, 0) a la referència (10, 0, 2, 0): 200 partides a la mateixa sessió, amb el joc d'obertures nou prova-100. En un cara a cara, el 50% vol dir que les dues variants són igual de bones. L'amenaça suau treu un 46,0% ± 3,4 (87-103-10): 4 punts per sota del 50%, unes 1,2 vegades l'error, i per tant no és significatiu. La profunditat és pràcticament la mateixa (6,29 contra 6,27), així que la diferència només pot venir de l'avaluació. Contra profe1 l'amenaça suau anava 1 punt per sobre de la referència, i aquí 4 per sota. Cap de les dues diferències és significativa, i les dues mesures diuen el mateix: no detectem cap diferència entre el pes 3 i la referència. Si de cas, el cara a cara apunta lleugerament a pitjor. Per tant, afegir el terme no està justificat.

  La cursa sí que fa mal. Amb pes 5, la puntuació baixa del 54,5% al 37,0%: 17,5 punts, unes 2,5 vegades l'error. Com que a la v0.3 també empitjorava amb pes 20, el problema és el disseny del terme i no el pes. Pensem que és perquè només mira la pedra més avançada, sense tenir en compte si el rival la pot bloquejar o fer esclatar, cosa que podria fer que el jugador avanci pedres que després perd.

  Aquestes proves tenen limitacions. A l'ablació contra profe1, la referència és d'un altre dia, 100 partides donen un error d'uns ±5 punts i només hem jugat amb prova-50. El cara a cara resol aquestes tres limitacions per a l'amenaça suau: les dues variants juguen a la mateixa sessió, amb 200 partides (±3,4) i amb obertures noves (prova-100). Per als altres termes continuen valent. A més, en tots els casos els pesos s'han provat a salts, no amb un escombrat fi.

  Mantenim els pesos per defecte de la v0.4 (10, 0, 2, 0). La fragilitat queda demostrada, cap pes d'amenaça millora la referència de manera significativa i la cursa empitjora amb tots els pesos provats.

  Com a propers passos, implementarem una taula de transposició amb hash Zobrist (v0.7). Més endavant decidirem si redissenyem la cursa perquè tingui en compte si la pedra està en perill, o si la descartem.

## 2026-12-24 · tag `v0.7-zobrist-tt`
- **Què s'ha fet:** Taula de transposició amb hash Zobrist (commit `071b99a`). A una mateixa posició s'hi pot arribar amb les jugades en un ordre diferent, i fins ara l'analitzàvem cada vegada.

  `ZobristStatus` és una subclasse de `GameStatus` que manté un hash de 64 bits del tauler i de qui mou. Cada parella casella-color té un número aleatori, i el hash és la XOR dels de totes les pedres. S'actualitza a cada jugada sense recórrer tot el tauler: sobreescrivim `setCell` per a les pedres i `movePiece` per al torn.

  `TranspositionTable` té 2^20 entrades i sempre reemplaça l'antiga. De cada posició guarda el valor, la profunditat, si el valor és exacte o una cota, i la millor jugada. La fem servir per a dues coses: mirar primer la jugada guardada (ordenar) i reaprofitar el valor si es va calcular amb prou profunditat (tallar). Es conserva entre jugades i es buida si canviem de color.

- **Proves:**
  - Tests JUnit del hash i de la taula.
  - Profunditat fixa contra la v0.4: 93 posicions aleatòries i 150 de final de partida, profunditats 2 a 6.
  - 4 challenges de 100 partides (`prova-50`) i el benchmark 1 (`benchmark-A`, 200 partides), a 200 ms. «Només ordenar» és la v0.7 sense reaprofitar valors.
- **Resultat:**
  - Hash: en 500 partides aleatòries, l'incremental sempre coincideix amb el calculat des de zero. Cap col·lisió en 9.909 posicions.
  - Nodes a profunditat 6 (93 posicions): 196.699 la v0.4, 80.554 només ordenant (−59%) i 53.345 la v0.7 (−73%).
  - Finals: mateixa jugada en 150/150 i mateix valor en 149/150. En l'altra, la taula reaprofita una entrada més profunda i veu una derrota real que la v0.4 no veu fins a profunditat 8.

  | Variant | Rival | V-D-T | Puntuació | Prof. (nostra vs rival) | HUNG |
  |---|---|---|---|---|---|
  | v0.7 | profe1 | 68-27-5 | 70,5% ± 4,4 | 7,09 vs 5,81 | 2 |
  | v0.7 | v0.4 | 59-32-9 | 63,5% ± 4,6 | 7,92 vs 6,51 | 2 |
  | només ordenar | v0.4 | 52-42-6 | 55,0% ± 4,8 | 6,64 vs 6,30 | 0 |
  | v0.7 | només ordenar | 53-39-8 | 57,0% ± 4,7 | 7,66 vs 6,65 | 2 |
  | v0.7 (`benchmark-A`) | profe1 | 121-67-12 | 63,5% ± 3,3 | 7,11 vs 5,76 | 3 |

  Referència: v0.4 vs profe1 = 54,5% ± 5,0. HUNG vol dir que el jugador no respon a temps i perd la partida.
- **Fitxers:** `experiments/007_zobrist/`: `tests-zobrist.txt`, `tests-3a.txt`, `tests-3b.txt`, i els `.html` i `.csv` de `fase7-*`.
- **Conclusió:** Contra profe1 hem passat del 54,5% al 70,5% amb les mateixes obertures. Són 16 punts, unes 2,4 vegades l'error combinat, així que la millora és significativa. Al benchmark, amb unes altres obertures, traiem un 63,5%. Contra la v0.4, ordenar i tallar junts donen una millora clara (63,5% ± 4,6). Per separat, tots dos apunten a millorar, però cap supera clarament l'error.

## 2026-12-24 · tag `v0.7.1-arreglo-hung`
- **Què s'ha fet:** Arreglar els HUNG de la v0.7 (commit `9b1dbcf`). La taula guardava objectes `Move`. Quan se'n reemplaçava un, Java no n'alliberava la memòria fins a fer una neteja completa. Cada unes 50 partides s'omplia (~690 MB) i la neteja aturava el jugador més de 100 ms. Ara cada jugada es guarda codificada en un `int`. La cerca no canvia.
- **Proves:**
  - `mvn test`, amb 3 tests nous de la codificació.
  - Comparació amb la v0.7 a profunditat fixa, amb les mateixes 93 i 150 posicions.
  - Registre de les pauses de memòria abans i després, en 100 partides contra profe1.
  - 2 challenges de 100 partides (`prova-50`) i el benchmark 1 (200 partides), a 200 ms.
- **Resultat:**
  - Tests 30/30.
  - Mateix valor, jugada i nodes que la v0.7 en 93/93 i 150/150 posicions.
  - Pausa mitjana de memòria: de 26 ms a 0,31 ms. Memòria retinguda: de ~690 MB a 19 MB estables.

  | Rival | V-D-T | Puntuació | Prof. (nostra vs rival) |
  |---|---|---|---|
  | profe1 | 71-24-5 | 73,5% ± 4,3 | 7,13 vs 5,71 |
  | v0.4 | 60-23-17 | 68,5% ± 4,2 | 8,78 vs 6,86 |
  | profe1 (`benchmark-A`) | 127-61-12 | 66,5% ± 3,2 | 7,29 vs 5,85 |

  Temps màxim 214 ms, cap incidència.
- **Fitxers:** `experiments/007_zobrist/v0.7.1/` i `experiments/007_zobrist/diagnosi-hung/`.
- **Conclusió:** La puntuació contra profe1 puja del 70,5% al 73,5%, però la diferència és dins de l'error i no podem dir que jugui millor. El que demostra que el bug està arreglat és que hem passat de 9 HUNG en 500 partides a cap en 400, i que la memòria ja no s'omple.

## 2026-12-25 · tag `v0.8-quiescence-avanc`
- **Què s'ha fet:** Dues millores noves: la quiescence i un terme d'avanç a l'heurística. Es poden activar per separat amb el constructor `MyPlayer(nom, depth, quiescence, wAvanç, segur)`. Amb tot desactivat, el jugador és exactament la v0.7.1. El codi és al commit `7079e86`, i a partir d'aquesta versió `MyPlayer()` és la millor combinació, QA (quiescence + avanç amb pes 1).

  **Quiescence.** Resol l'efecte horitzó. Quan la cerca arriba a profunditat 0, l'heurística avalua el tauler tal com està, i no veu que qui mou pot tenir una explosió pendent que ho canvia tot. Per exemple, si una pedra rival toca les dues úniques pedres que ens queden, a la jugada següent les pot fer esclatar totes dues i guanyar, però l'heurística avalua la posició com si no passés res. Ara, a les fulles (`depth == 0`), en lloc d'avaluar directament cridem `quiesceMax`/`quiesceMin`. Aquestes funcions continuen la cerca només amb les jugades tàctiques de qui mou a cada moment, alternant els dos bàndols:
    i. si té una jugada que guanya ara mateix (un pas a la fila del fons, o una explosió que s'endú totes les pedres rivals), només mira aquesta;
    ii. si no, les explosions amb balanç positiu, de més a menys balanç.

  Els passos normals no es miren, i per això és barata: a la majoria de fulles no hi ha cap jugada tàctica i només s'avalua la posició.

  Abans de provar cap jugada s'avalua la posició amb l'heurística (*stand pat*). Qui mou no està obligat a fer una jugada tàctica, sempre pot fer un pas tranquil, així que aquest valor és el mínim que té garantit (per a min, el màxim). Si ja arriba a beta, es talla sense mirar res. Sense stand pat, la quiescence obligaria a fer esclatar encara que esclatar fos dolent. El stand pat suposa que sempre hi ha un pas tranquil que no empitjora la posició, i això falla en un zugzwang: és una limitació coneguda.

  Dins de la quiescence no hi ha límit de profunditat: continua fins que la posició queda tranquil·la. Acaba sempre, perquè cada explosió amb balanç positiu treu com a mínim 3 pedres del tauler i una jugada guanyadora acaba la partida. No fa servir la taula de transposició, cada fill compta com un node i comprova el timeout igual que la cerca normal.

  **Terme d'avanç.** És el cinquè terme de l'heurística. Funciona com el material (les meves menys les del rival), però cada pedra pesa segons les files que ha avançat des de la de sortida, i molt més a les dues últimes files abans de la meta. En un 8x8, per a 0 a 6 files avançades, una pedra val 0, 1, 2, 3, 4, 10 i 18. Amb pes 1, una fila val 1 i una pedra de material en val 10 (amb el tauler ple). Per tant, avançar no compensa perdre pedres, excepte a les dues últimes files, on una pedra val gairebé com dues.

  La diferència amb la cursa (v0.3 i v0.6), que empitjorava amb tots els pesos que vam provar, és que la cursa només mirava la pedra més avançada de cada bàndol i tenia en compte qui mou. L'avanç suma totes les pedres i no depèn del torn: premia que avanci tot l'exèrcit, no una pedra sola.

  La idea de sumar l'avanç de totes les pedres, el bonus de les dues últimes files i l'escala surten de l'anàlisi del comportament de profe1 en múltiples partides.

  **Variant "segur"** (idea nostra): el bonus de les dues últimes files no compta si alguna pedra rival toca la pedra, perquè el rival la podria fer esclatar.

- **Proves:**
  - `mvn test`: 40 tests, 10 de nous (`QuiescenceTest`, l'avanç a `HeuristicTest` i el timeout amb quiescence).
  - v0.8 amb tot desactivat contra la v0.7.1 a profunditat fixa (93 posicions aleatòries, profunditats 2 a 6), per comprovar que no hem trencat res.
  - Per als cara a cara, la referència és la v0.7.1 congelada a `challenges/jars/v071.jar`.
  - Ronda 1 (filtre): Q, A, A-segur i Q+A-segur contra la v0.7.1, 50 partides cadascuna (`prova-25`), els 4 challenges alhora.
  - Ronda 2 (confirmació): A, A2 i QA contra la v0.7.1, 200 partides cadascuna (`prova-100`), una darrere l'altra amb `parallel=4`.
  - Ronda 3: QA contra A, 200 partides (`prova-100`). Tots dos tenen l'avanç amb pes 1: només canvia la quiescence.
  - Benchmark contra profe1: QA amb `benchmark-A` i `benchmark-B` (validació), 200 partides cadascun, amb `parallel=1` com al benchmark oficial.
  - Tots els challenges a 200 ms per jugada.
- **Resultat:**
  - Tests 40/40, també amb `MyPlayer()` = QA.
  - Amb tot desactivat: mateix valor, jugada i nodes que la v0.7.1 en 93/93 posicions (53.345 nodes a profunditat 6).

  | Variant | Rival | Partides | V-D-T | Puntuació | Prof. (nostra vs rival) |
  |---|---|---|---|---|---|
  | Q | v0.7.1 | 50 | 22-19-9 | 53,0% ± 6,5 | 9,14 vs 9,18 |
  | A | v0.7.1 | 50 | 40-7-3 | 83,0% ± 5,1 | 7,24 vs 8,16 |
  | A-segur | v0.7.1 | 50 | 28-20-2 | 58,0% ± 6,9 | 7,17 vs 7,85 |
  | Q + A-segur | v0.7.1 | 50 | 31-18-1 | 63,0% ± 6,8 | 6,91 vs 7,65 |
  | A | v0.7.1 | 200 | 135-46-19 | 72,3% ± 3,0 | 7,50 vs 8,40 |
  | A2 | v0.7.1 | 200 | 101-87-12 | 53,5% ± 3,4 | 7,12 vs 7,98 |
  | **QA** | v0.7.1 | 200 | 158-36-6 | **80,5% ± 2,7** | 6,92 vs 7,79 |
  | QA | A | 200 | 82-65-53 | 54,3% ± 3,0 | 8,39 vs 8,50 |
  | QA (`benchmark-A`) | profe1 | 200 | 141-45-14 | **74,0% ± 3,0** | 7,38 vs 6,18 |
  | QA (`benchmark-B`) | profe1 | 200 | 146-42-12 | **76,0% ± 2,9** | 7,27 vs 6,07 |

  Q = quiescence; A = avanç amb pes 1; A2 = avanç amb pes 2; A-segur = avanç amb pes 1 i "segur"; QA = quiescence + avanç amb pes 1. Referència: v0.7.1 vs profe1 al `benchmark-A` = 66,5% ± 3,2. Temps màxim 206–211 ms, cap incidència en cap challenge.
- **Fitxers:** `experiments/008_quiescence_avanc/`:
  - `tests-v0.8.txt`, `tests-v0.8-final.txt`, `compare-93-posicions-off.txt`
  - ronda 1: `fase8-q-vs-v071-20261224-225947`, `fase8-a-vs-v071-20261224-225938`, `fase8-asegur-vs-v071-20261224-225932` i `fase8-qasegur-vs-v071-20261224-225926` (`.html` i `.csv`)
  - `ronda2/`: `fase8-a-vs-v071-200-20261224-232340`, `fase8-a2-vs-v071-200-20261224-233637` i `fase8-qa-vs-v071-200-20261224-234944` (`.html` i `.csv`)
  - `ronda3/`: `fase8-qa-vs-a-200-20261225-013216` (`.html` i `.csv`)
  - `benchmark/`: `fase8-qa-benchmark-profe1-20261225-022023` i `fase8-qa-validacio-profe1-20261225-030616` (`.html` i `.csv`)
  - Configuració: `challenges/fase8-*.properties`, `scripts/fase8*.sh` i `challenges/jars/v071.jar`.
- **Conclusió:**
  L'avanç és la millora gran d'aquesta versió. A treu un 72,3% ± 3,0 contra la v0.7.1, unes 7 vegades l'error per sobre del 50%. La cursa empitjorava amb qualsevol pes i l'avanç funciona. La diferència principal és que la cursa feia avançar una sola pedra, que el rival podia fer esclatar fàcilment, mentre que l'avanç premia avançar tot el conjunt.

  El pes importa molt. A2 (pes 2) treu un 53,5% ± 3,4, dins de l'error: es perd gairebé tota la millora. Amb pes 2, una pedra a la penúltima fila valdria 36, més de tres pedres de material, i el jugador acaba sacrificant material per avançar sense sentit.

  La variant "segur" fa mal. Al filtre, A-segur treu un 58% contra el 83% d'A, i Q+A-segur un 63%. La descartem. El més probable és que una pedra avançada que toca una rival continua sent perillosa per al rival, perquè per fer-la esclatar també perd la seva pedra. El "perill" ja és un factor de dissuasió.

  La quiescence sola no es distingeix del soroll: Q treu un 53,0% ± 6,5 al filtre. Amb l'avanç, QA contra A treu un 54,3% ± 3,0, 1,4 vegades l'error: apunta a millor però no és significatiu. Hi ha una segona mesura, indirecta: contra la v0.7.1, QA treu un 80,5% i A un 72,3%, una diferència de 8,2 punts, unes 2 vegades l'error combinat (±4,0). Cap de les dues mesures és concloent per si sola, però les dues van en el mateix sentit i la quiescence no fa mal, així que la mantenim. El més raonable és que es nota més amb l'avanç perquè, si les pedres avancen més, hi ha més contacte entre els dos bàndols i més posicions tàctiques a les fulles, que és on actua la quiescence.

  QA arriba menys avall que la v0.7.1 (6,92 contra 7,79) i tot i així en guanya el 80%. Com a la v0.6, avaluar millor val més que gairebé un nivell de profunditat. Part de la profunditat perduda és el temps que la quiescence gasta a les fulles. Però A, sense quiescence, també en perd (7,50 contra 8,40), i l'avanç gairebé no costa de calcular perquè es fa al mateix recorregut del tauler que la resta de termes. Potser amb valors més variats hi ha menys empats i la poda talli menys, però no ho hem pogut confirmar.

  Contra profe1, QA treu un 74,0% ± 3,0 al `benchmark-A`, i la v0.7.1 un 66,5% ± 3,2. Són 7,5 punts, unes 1,7 vegades l'error combinat: la millora és més petita que al cara a cara i no arriba a ser significativa. Al `benchmark-B` (validació, que no fem servir per ajustar) treu un 76,0% ± 2,9. No és pitjor que a l'A, així que no hi ha sobreajustament.

  A QA contra A hi ha 53 taules de 200, totes amb el tauler buit: són dos jugadors gairebé iguals que s'intercanvien explosions fins que no en queda cap.

  Limitacions: la ronda 1 són només 50 partides (±5–7), amb els 4 challenges executant-se alhora i compartint la CPU, així que només serveix de filtre. La variant "segur" només s'ha provat en aquesta ronda. Del pes de l'avanç només hem provat 1 i 2, sense un escombrat fi.

  El jugador per defecte passa a ser QA. Com a propers passos, provarem la resta de millores de la fase 8: PVS, aspiration windows, extensions i LMR.


## 2026-12-26 · tag `v0.9-pvs-lmr`
- **Què s'ha fet:** Les millores de cerca que quedaven de la fase 8. Primer vam fer un prototip fora de `src/` per triar quines valien la pena (`experiments/009_prototip_cerca/`). Després vam implementar al nostre codi les que funcionaven (commit `ee26494`): PVS, LMR i quiescence amb amenaces. Les tres es poden activar per separat amb el constructor `MyPlayer(nom, depth, pvs, lmr, qThreat, killers, history)`. Amb tot desactivat, el jugador és exactament la v0.8. `MyPlayer()` passa a ser PVS + LMR + amenaces.

  **PVS.** El primer fill, que segons l'ordenació hauria de ser el millor, es cerca amb la finestra sencera. La resta es cerquen amb una finestra nul·la, que només respon «és millor que alfa, sí o no?». Si algun respon que sí, es torna a cercar amb la finestra sencera. El resultat és el mateix que sense PVS, però amb menys nodes.

  **LMR.** Les jugades a partir de la 4a de la llista ordenada es cerquen amb un nivell menys (`depth - 2`) i finestra nul·la. Només es fa quan queden 3 nivells o més, i amb passos que acaben a més de 2 files de la meta. Si una jugada reduïda sorprèn, es torna a cercar a la profunditat normal. Per poder-ho fer, el `ply` s'ha de passar com a paràmetre, perquè ja no es pot calcular com `rootDepth - depth`.

  **Quiescence amb amenaces.** Si el rival té una pedra a la fila d'abans de la seva meta amb una casella lliure al davant, i qui mou no guanya ja, la quiescence no fa stand pat. Només mira les explosions de pedres pròpies que toquen la pedra que amenaça. Bloquejar no es pot, perquè les pedres només avancen. Si no hi ha cap defensa, la posició és una derrota.

- **Proves:**
  - Prototip (`009`): profunditat fixa a 93 posicions (profunditats 2 a 6) i profunditat mitjana a 200 ms. Cinc variants contra la v0.8 (`challenges/jars/v08.jar`), 200 partides cadascuna (`prova-100`), més dues rèpliques de 50 partides (`prova-25`).
  - Codi definitiu: `mvn test`, 46 tests, 6 de nous a `PvsLmrTest`.
  - Ablació contra la v0.8, 200 partides cadascuna (`prova-100`, `parallel=4`): les tres millores, i traient-ne una cada vegada.
  - Paràmetres de la LMR i killers/history a sobre de la v0.9, 200 partides cadascun.
  - Benchmark contra profe1: `benchmark-A` i `benchmark-B`, amb `parallel=1`.
  - Tots els challenges a 200 ms per jugada.
- **Resultat:**
  - Tests 46/46. Amb tot desactivat: mateixa jugada, valor i nodes que la v0.8.
  - Prototip a profunditat 6: la PVS fa servir un 7,2% menys de nodes i dona el mateix valor a 93/93 posicions. La LMR en fa servir un 30,6% menys (mateix valor a 61/93). PVS + LMR + amenaces, un 38,4% menys.
  - Descartats al prototip: aspiration windows (±20; gairebé no estalvia nodes i, amb PVS, 53,8% ± 3,3 contra la v0.8) i extensions (+10,7% nodes, 49,8% ± 3,2).

  | Variant | Rival | V-D-T | Puntuació | Prof. (nostra vs rival) |
  |---|---|---|---|---|
  | **PVS + LMR + amenaces** | v0.8 | 93-65-42 | **57,0% ± 3,1** | 8,43 vs 7,79 |
  | sense amenaces (PVS + LMR) | v0.8 | 85-69-46 | 54,0% ± 3,1 | 8,61 vs 7,94 |
  | sense LMR (PVS + amenaces) | v0.8 | 85-73-42 | 53,0% ± 3,1 | 8,07 vs 8,03 |
  | sense PVS (LMR + amenaces) | v0.8 | 91-81-28 | 52,5% ± 3,3 | 8,05 vs 7,48 |
  | LMR des de la 3a jugada | v0.9 | 73-84-43 | 47,3% ± 3,1 | 8,54 vs 8,47 |
  | LMR des de la 6a jugada | v0.9 | 79-83-38 | 49,0% ± 3,2 | 8,18 vs 8,31 |
  | LMR amb profunditat ≥ 4 | v0.9 | 90-84-26 | 51,5% ± 3,3 | 7,69 vs 7,98 |
  | v0.9 + killers | v0.9 | 72-93-35 | 44,8% ± 3,2 | 8,07 vs 8,18 |
  | v0.9 + history | v0.9 | 56-110-34 | 36,5% ± 3,1 | 7,93 vs 8,14 |
  | v0.9 (`benchmark-A`) | profe1 | 152-34-14 | **79,5% ± 2,7** | 7,76 vs 5,93 |
  | v0.9 (`benchmark-B`) | profe1 | 154-32-14 | **80,5% ± 2,6** | 7,67 vs 6,00 |

  Referència: v0.8 vs profe1 = 74,0% (`benchmark-A`) i 76,0% (`benchmark-B`). Temps màxim 207–215 ms, cap incidència.
- **Fitxers:** `experiments/009_prototip_cerca/` (prototip) i `experiments/010_v09_pvs_lmr/` (`ablacio/`, `benchmark/`, `lmr/`, `ordenacio/`, `config/`). Jars: `challenges/jars/v08.jar` i `challenges/jars/v09.jar`.
- **Conclusió:**
  Ens quedem les tres millores: PVS, LMR i quiescence amb amenaces. Juntes guanyen la v0.8 amb un 57,0% ± 3,1, unes 2,3 vegades l'error per sobre del 50%. Si en traiem qualsevol de les tres, la puntuació baixa (52,5–54,0%), així que totes hi aporten alguna cosa. Les diferències entre les tres variants incompletes són dins de l'error, i per això no podem dir quina pesa més.

  La PVS funciona perquè l'ordenació ja és bona: el primer fill sol ser el millor, i per a la resta n'hi ha prou de comprovar que no el superen, que és més barat. Com que no canvia el valor, no té cap contra. La LMR fa el mateix amb les jugades del final de la llista: les mira menys a fons, perquè gairebé mai són les bones. Retalla un 30% de nodes, i el cost és que de vegades canvia el valor. Als challenges compensa: arribem gairebé mig nivell més avall. La quiescence amb amenaces arregla un forat de la v0.8. El stand pat suposava que qui mou sempre pot fer un pas tranquil, però si el rival té una pedra a punt d'arribar a la meta, fer un pas tranquil és perdre. Ara la quiescence ho veu.

  Contra profe1 passem del 74,0–76,0% al 79,5–80,5%, uns 5 punts, i ja som per sobre del 75% en tots dos jocs d'obertures. Al `benchmark-B` traiem el mateix que a l'A, així que no hi ha sobreajustament.

  Descartem les aspiration windows i les extensions. Les aspiration gairebé no estalvien nodes perquè la PVS ja fa la mateixa feina amb finestres nul·les, i amb la PVS treuen un 53,8%, menys que les tres millores. Les extensions fan cercar més les línies amb amenaces, però costen un 11% més de nodes i perdem profunditat a la resta: treuen un 49,8%, no milloren res.

  Dels paràmetres de la LMR, cap canvi millora el que teníem. Reduir des de la 3a jugada és pitjor (47,3%): es redueixen jugades que sí que podien ser bones. Des de la 6a (49,0%) o amb profunditat mínima 4 (51,5%) donen el mateix dins de l'error, però retallen menys. Ens quedem amb la 4a jugada i profunditat ≥ 3.

  Killers i history continuen sense ajudar, com a la v0.5. Els killers treuen un 44,8% i la history un 36,5%. La taula de transposició ja ordena prou bé les jugades, i els killers només hi afegeixen cost de manteniment. La history, en canvi, fa mal: els seus valors arriben a ~80.000 i passen per davant de l'extra d'avanç (de 0 a 8) que ordenava els passos, de manera que l'ordenació deixa de mirar primer els passos que avancen. És l'única explicació coherent amb el fet que la history empitjori tant. Els deixem desactivats.

  El jugador per defecte passa a ser la v0.9 (PVS + LMR + amenaces). Com a propers passos, provarem el rendiment (fase 7), tornarem a ajustar l'heurística (fase 9) i provarem el null move.


## 2026-12-26 · tag `v1.0-rendiment-heur`
- **Què s'ha fet:** Les fases 7 (rendiment), 9 (heurística) i el null move de la fase 8. Vam fer un prototip previ (`experiments/011_prototip_fases_7_8_9/`, canvi a `prototips/fase7-8-9.patch`) i després el vam integrar al nostre codi (commit `5f7463a`). `MyPlayer()` passa a ser la v1.0. El constructor `MyPlayer(nom, depth, pvs, lmr, qThreat, nullMove, wMaterial, wFragility)` permet tornar a la v0.9 amb `(true, true, true, false, 10, 2)`.

  **Rendiment.** Amb el profiler (JFR) vam veure que, a 200 ms, la v0.9 passava el 36% del temps a l'heurística i el 38% ordenant jugades. Copiar el tauler i fer la jugada costava menys del 10%. Canvis, sense canviar què calcula la cerca:
    i. `ZobristStatus` guarda dos bitboards (un `long` per color, un bit per casella) i fa la jugada directament sobre el tauler, sense `isLegal` ni `setCell`, perquè les jugades ja venen de `getMoves`;
    ii. l'heurística i `tacticalMoves` compten els veïns de cada pedra amb dos `Long.bitCount`, en lloc de mirar les 8 caselles;
    iii. `MoveOrderer` ordena amb arrays i inserció (mateix ordre que abans), i calcula si una explosió guanya i el seu balanç en un sol recorregut.

  **Null move.** Si qui mou ja és per sobre de beta, es passa el torn i es mira la posició amb 3 nivells menys (`depth - 1 - R`, amb R = 2) i finestra nul·la. Si el rival tot i així no ens fa baixar de beta, es talla. No es fa dues vegades seguides, amb 3 pedres o menys, si el rival guanya a la jugada següent, ni amb valors de victòria.

  **Heurística.** Amb la cerca més profunda vam tornar a provar els pesos, un a un. Els nous són material 14 (abans 10), fragilitat 0 (abans 2) i avanç 1.

- **Proves:**
  - Rendiment: comparació amb el `GameStatus` original a 1.488.145 jugades de 3.000 partides aleatòries (tauler, torn, guanyador, pedres, hash, jugades, heurística i jugades tàctiques). Profunditat fixa a 93 posicions (profunditats 2 a 6) contra la v0.9. Nodes i profunditat a 200 ms.
  - `mvn test`: 54 tests, 8 de nous a `V10Test`.
  - Challenges de 200 partides (`prova-100`, `parallel=4`): ràpida contra v0.9; cada pes de l'heurística i el null move contra la ràpida; la combinació C (fragilitat 0, material 14, null move) contra la ràpida, i C traient o canviant una cosa cada vegada.
  - Benchmark contra profe1 (`parallel=1`): C amb `benchmark-A` i `benchmark-B`, i la v1.0 de `src/` amb `MyPlayer()` i `benchmark-A`.
  - Tots els challenges a 200 ms per jugada.
- **Resultat:**
  - Cap diferència amb el `GameStatus` original. A profunditat fixa, mateix valor, jugada i nodes que la v0.9 a 93/93 posicions; i la v1.0 de `src/`, els mateixos que el prototip C.
  - A 200 ms (mig joc): de 224.910 a 502.503 nodes per jugada (×2,2), i profunditat mitjana de 7,00 a 7,57.
  - Tests 54/54.

  | Variant | Rival | V-D-T | Puntuació | Prof. (nostra vs rival) |
  |---|---|---|---|---|
  | ràpida | v0.9 | 115-52-33 | **65,8% ± 3,0** | 8,81 vs 8,15 |
  | fragilitat 0 | ràpida | 140-44-16 | **74,0% ± 2,9** | 8,57 vs 8,51 |
  | material 14 | ràpida | 126-43-31 | **70,8% ± 2,9** | 8,84 vs 8,89 |
  | avanç segur | ràpida | 89-89-22 | 50,0% ± 3,3 | 8,67 vs 8,54 |
  | amenaça 3 | ràpida | 75-91-34 | 46,0% ± 3,2 | 8,83 vs 8,84 |
  | bonus de zona 4 | ràpida | 66-86-48 | 45,0% ± 3,1 | 9,39 vs 9,38 |
  | bonus de zona 8 | ràpida | 74-98-28 | 44,0% ± 3,3 | 8,77 vs 8,76 |
  | avanç escalat per pedres | ràpida | 53-121-26 | 33,0% ± 3,1 | 8,52 vs 8,63 |
  | avanç 2 | ràpida | 38-141-21 | 24,3% ± 2,8 | 8,38 vs 8,48 |
  | fragilitat 4 | ràpida | 12-180-8 | 8,0% ± 1,8 | 8,05 vs 7,85 |
  | null move (R = 2) | ràpida | 105-64-31 | **60,3% ± 3,2** | 9,60 vs 8,84 |
  | null move (R = 3) | ràpida | 74-89-37 | 46,3% ± 3,2 | 9,90 vs 9,04 |
  | **C** (f0, m14, null move) | ràpida | 148-49-3 | **74,8% ± 3,0** | 9,35 vs 8,06 |
  | C sense null move | C | 79-100-21 | 44,8% ± 3,3 | 8,97 vs 9,81 |
  | C amb material 20 | C | 77-99-24 | 44,5% ± 3,3 | 10,01 vs 9,91 |
  | C amb fragilitat −2 | C | 18-182-0 | 9,0% ± 2,0 | 9,53 vs 9,35 |
  | C (`benchmark-A`) | profe1 | 180-13-7 | **91,8% ± 1,8** | 9,76 vs 6,10 |
  | C (`benchmark-B`) | profe1 | 175-16-9 | **89,8% ± 2,0** | 9,60 vs 6,06 |
  | **v1.0** (`src/`, `benchmark-A`) | profe1 | 176-14-10 | **90,5% ± 1,9** | 9,64 vs 6,13 |

  Ràpida = v0.9 amb els canvis de rendiment (mateixa cerca). Referència: v0.9 vs profe1 = 79,5% (`benchmark-A`) i 80,5% (`benchmark-B`). Temps màxim 207–216 ms, cap incidència.
- **Fitxers:** `experiments/011_prototip_fases_7_8_9/` (`rendiment/`, `heuristica/`, `nullmove/`, `combinacio/`, `benchmark/`, `v10/`, `banc/`, `config/`). Jars: `challenges/jars/proto-f9.jar` (prototip) i `challenges/jars/v10.jar`.
- **Conclusió:**
  Ens quedem els tres canvis: el rendiment, el null move i els pesos nous de l'heurística (material 14, fragilitat 0). Contra profe1 passem del 79,5–80,5% al 90,5–91,8%. Al `benchmark-B` traiem un 89,8%, a menys d'1 error de l'A, així que no hi ha sobreajustament a les obertures.

  El rendiment és la millora més segura: la cerca és exactament la mateixa (mateix valor, jugada i nodes a 93/93 posicions), només que 2,2 vegades més ràpida, i sola ja guanya la v0.9 amb un 65,8% ± 3,0, unes 5 vegades l'error. Fins ara pensàvem que el que costava era copiar el tauler, però el profiler va mostrar que eren l'heurística i l'ordenació, que miraven les 8 caselles veïnes de cada pedra una per una. Amb els bitboards es compten totes de cop. L'únic contra és que `movePiece` ja no comprova si la jugada és legal. No és un problema, perquè les jugades sempre surten de `getMoves`, i el test compara el resultat amb el `GameStatus` original a totes les jugades de 300 partides.

  El null move també ens el quedem, amb R = 2. Treu un 60,3% contra la ràpida, i dins de C, treure'l fa baixar al 44,8%. Funciona perquè, en moltes posicions, si ja estem per sobre de beta, el rival no ens pot fer res ni tan sols movent dues vegades seguides, i ens estalviem cercar-les. La guia avisava que pot fallar quan moure és dolent (zugzwang). Per això no el fem amb 3 pedres o menys ni quan el rival està a punt d'arribar a la meta, que és on més passa. Amb R = 3 treu un 46,3%: retalla massa i s'equivoca més del que guanya amb la profunditat.

  Els pesos de l'heurística els hem tornat a provar perquè la cerca ara arriba a profunditat 9–10, i a la v0.6 arribava a 5,7. La fragilitat, que a la v0.3 i la v0.6 ajudava, ara fa mal: amb pes 0 guanyem un 74,0%, amb pes 4 un 8,0% i amb −2 un 9,0%. La nostra lectura és que, amb una cerca curta, la fragilitat avisava d'explosions que la cerca no veia, però ara que la cerca arriba prou lluny per veure-les ella sola, el terme només fa que el jugador eviti juntar pedres quan no cal. Encaixa amb el patró: el terme ajudava quan la cerca era feble i perjudica quan és forta. La traiem (pes 0). El material passa de 10 a 14 (70,8%). Amb 20, treu un 44,5% contra C: pesa massa i deixa de valorar l'avanç. Ens quedem amb 14.

  L'avanç el deixem igual. Totes les variants que hem provat empitjoren: pes 2 (24,3%), avanç escalat pel nombre de pedres (33,0%) i bonus de zona 4 i 8 (45,0% i 44,0%). L'avanç segur treu un 50,0%, no canvia res, i també el descartem. L'amenaça amb pes 3 (46,0%) tampoc ajuda, i es queda a 0.

  Limitacions: els pesos s'han ajustat amb cara a cara contra les nostres pròpies versions, sempre amb les obertures de `prova-100`, i només els hem provat a salts, sense un escombrat fi. Els benchmarks contra profe1 (A i B) són la comprovació que el que hem triat també funciona contra un altre rival i amb altres obertures.

  El jugador per defecte passa a ser la v1.0. Amb el que ens va dir el professor (un 70% contra profe1 equival a un 20–30% contra profe2), estimem que contra profe2 trauríem entre un 51% i un 63%. És una estimació, no una mesura.