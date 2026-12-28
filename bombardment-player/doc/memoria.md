# Memòria · G_EB1 · PROPlemes

Membres: Daniel Toboso Ferré · Clara Yiní López Vila    

## 1. Millores i optimitzacions

Per a cada optimització: què és, com l'heu implementada i quant aporta (challenge amb i sense).

Totes les proves són a 200 ms per jugada (+100 ms de marge). Els resultats es donen com a puntuació ± 1 error estàndard.

### 1.1 Alfa-beta i aprofundiment iteratiu

**Alfa-beta (v0.1).** Minimax clàssic amb poda alfa-beta a profunditat fixa 4. El valor terminal és ±(WIN + profunditat restant). L'heurística encara era trivial (diferència de pedres). Contra profe1 vam treure un 15,0% ± 8,2 (3-17-0). La cerca funcionava, però la nostra profunditat era 4 i la de profe1 5,17: arribava un ~29% més avall que nosaltres perquè aprofitava tot el temps, i el nostre jugador no.

**Aprofundiment iteratiu (v0.2).** Bucle de profunditat 1, 2, 3… que crida la cerca alfa-beta sencera. Quan el motor crida `timeout()`, el flag `volatile timeoutReached`, que es comprova a cada node, atura la cerca. La iteració a mitges es descarta i es retorna la millor jugada de la darrera iteració completada. A més:
- hi ha una jugada de reserva per si no s'acaba ni la profunditat 1;
- si només hi ha una jugada legal, es retorna de seguida;
- la millor jugada de la iteració anterior es mira primer.

Contra profe1 vam passar del 15% al 20,0% ± 9,2, una millora dins del marge d'error (només 20 partides). La profunditat va pujar de 4,00 a 6,16, per sobre de la de profe1 (5,31), però no guanyàvem significativament més perquè l'heurística continuava sent trivial. El control de temps funciona: cap incidència i un temps màxim de 215–220 ms, per sota dels 300 ms.

### 1.2 Ordenació de jugades

Per recuperar la profunditat que havíem sacrificat amb l'heurística (de 6,16 a la v0.2 a 4,90 a la v0.3), ordenem les jugades abans d'explorar-les. La classe `MoveOrderer` dona una puntuació a cada jugada i ordena la llista de més a menys a tots els nodes, no només a l'arrel. Les franges, de més a menys:

1. la millor jugada de la iteració anterior (només a l'arrel);
2. jugades que guanyen immediatament: un pas a la fila del fons, o una explosió que s'endú totes les pedres rivals sense endur-se totes les pròpies;
3. explosions amb balanç positiu, ordenades pel balanç;
4. la resta de passos, primer els que acaben més a prop del fons;
5. al final, les explosions amb balanç ≤ 0.

Cada puntuació es calcula un sol cop per llista.

**Resultats.** A profunditat fixa (93 posicions, profunditats 2 a 6), el valor a l'arrel és idèntic en 93/93 posicions: l'ordenació no canvia les decisions del minimax, només la velocitat. Els nodes baixen un 4% a profunditat 2, un 15% a la 4, un 31% a la 5 i un 42% a la 6. L'estalvi creix amb la profunditat perquè, com més nivells queden per sota, més gran és el subarbre de cada branca podada. La contrapartida és que cada node costa un 40% més (de 0,70 a 0,99 µs), perquè cal puntuar i ordenar les jugades. Per això a profunditat 4 la v0.4 encara és més lenta, i a partir de la 5 ja és més ràpida. Com que a les partides juguem entre profunditat 5 i 6, a la pràctica compensa.

Tot el temps estalviat es converteix en profunditat: arribem a 5,72, altre cop per sobre de profe1 (5,40), i recuperem prop de dos terços dels nivells perduts. Contra profe1 passem del 31,5% ± 4,6 al 54,5% ± 5,0, i al cara a cara la v0.4 treu un 73,0% ± 4,4 contra la v0.3, unes cinc vegades l'error per sobre del 50%.

### 1.3 Killers i history


Tant els killers com la history aprenen durant la cerca quines jugades provoquen talls, i les posen davant a les branques que venen després. Només s'apliquen als passos: les explosions ja s'ordenen pel balanç.

- **Killers:** per cada ply guardem les 2 últimes jugades que han provocat un tall, sense duplicats i amb la més recent primer. La idea és que una jugada que talla una branca probablement també tallarà les branques germanes a la mateixa profunditat. S'esborren al principi de cada jugada.
- **History:** una taula origen-destí a la qual se suma `depth²` cada cop que un pas provoca un tall, de manera que un tall a prop de l'arrel pesa més. Es conserva d'una jugada a la següent i es divideix entre 2 a cada `move()`.

Els killers van just després de les explosions positives, i la resta de passos s'ordenen per la history més un petit extra d'avanç.

**Resultats.** Són correctes i eficients: el valor a l'arrel no canvia (93/93) i, a profunditat 6, els nodes baixen un 65% amb killers i un 56% amb history. Tot i així, no fan guanyar més. Contra profe1, killers treu un 46,5% i k+h un 39,5%, contra el 54,5% de la v0.4. Al cara a cara contra la v0.4, killers treu un 44,5% ± 4,9 (no significatiu) i k+h un 38,0% ± 4,9.

La history empitjora perquè en el 79% de les posicions hi ha més d'una jugada amb el millor valor, i el desempat el decideix l'ordre. Abans el desempat era l'extra d'avanç. La history hi passa per davant i canvia la jugada triada en aproximadament 1 de cada 10 jugades, a favor de passos que avancen menys. Els killers, en canvi, a la mateixa profunditat decideixen exactament igual que la v0.4, així que la diferència és soroll o ve de les jugades on s'arriba a una altra profunditat.

A la v0.9 els vam tornar a provar a sobre de PVS + LMR, amb el mateix resultat: killers 44,8% ± 3,2 i history 36,5% ± 3,1 contra la v0.9. La taula de transposició ja ordena prou bé, i els valors de la history (~80.000) passen per davant de l'extra d'avanç (de 0 a 8). Els deixem desactivats.

### 1.4 Taula de transposició amb hash Zobrist

A una mateixa posició s'hi pot arribar amb les jugades en un ordre diferent, i fins ara l'analitzàvem cada vegada.

`ZobristStatus` és una subclasse de `GameStatus` que manté un hash de 64 bits del tauler i de qui mou. Cada parella casella-color té un número aleatori, i el hash és la XOR dels números de totes les pedres. S'actualitza a cada jugada sense recórrer tot el tauler. Hem comprovat, en 500 partides aleatòries, que el hash incremental sempre coincideix amb el calculat des de zero, i no hi ha cap col·lisió en 9.909 posicions.

`TranspositionTable` té 2^20 entrades i sempre reemplaça l'antiga. De cada posició guarda el valor, la profunditat, si el valor és exacte o una cota, i la millor jugada. La fem servir per a dues coses:
- **ordenar:** mirar primer la jugada guardada;
- **tallar:** reaprofitar el valor si es va calcular amb prou profunditat.

Es conserva entre jugades i es buida si canviem de color.

**Resultats.** A profunditat 6, la v0.4 explora 196.699 nodes; només ordenant, 80.554 (−59%); i la v0.7, 53.345 (−73%). Contra profe1, amb les mateixes obertures, passem del 54,5% al 70,5%, una millora significativa (unes 2,4 vegades l'error combinat). Contra la v0.4, ordenar i tallar junts donen una millora clara (63,5% ± 4,6). Per separat, tots dos apunten a millorar, però cap supera clarament l'error.

**Arreglo de la memòria (v0.7.1).** La v0.7 tenia 9 HUNG en 500 partides. La taula guardava objectes `Move`, i Java no n'alliberava la memòria fins a fer una neteja completa: cada unes 50 partides s'omplia (~690 MB) i la neteja aturava el jugador més de 100 ms. Ara cada jugada es guarda codificada en un `int`. La cerca no canvia: mateix valor, jugada i nodes en 93/93 i 150/150 posicions.

| | v0.7 (guarda `Move`) | v0.7.1 (guarda `int`) |
|---|---|---|
| Penjades (HUNG) | 9 en 500 partides | 0 en 400 |
| Pausa mitjana de memòria | 26,4 ms | 0,31 ms |
| Memòria retinguda | creix fins a ~690 MB | estable a 19 MB |
| Contra profe1, benchmark-A | 63,5% ± 3,3 | 66,5% ± 3,2 |

### 1.5 Quiescence


Resol l'efecte horitzó. Quan la cerca arriba a profunditat 0, l'heurística avalua el tauler tal com està, i no veu que qui mou pot tenir una explosió pendent que ho canvia tot. Per exemple, si una pedra rival toca les dues úniques pedres que ens queden, a la jugada següent les pot fer esclatar totes dues i guanyar.

A les fulles (`depth == 0`), en lloc d'avaluar directament, cridem `quiesceMax`/`quiesceMin`. Aquestes funcions continuen la cerca només amb les jugades tàctiques de qui mou, alternant els dos bàndols:
1. si té una jugada que guanya ara mateix, només mira aquesta;
2. si no, les explosions amb balanç positiu, de més a menys balanç.

Els passos normals no es miren, i per això és barata: a la majoria de fulles no hi ha cap jugada tàctica.

Abans de provar cap jugada s'avalua la posició amb l'heurística (*stand pat*). Qui mou sempre pot fer un pas tranquil, així que aquest valor és el mínim que té garantit. Si ja arriba a beta, es talla. Sense stand pat, la quiescence obligaria a fer esclatar encara que fos dolent. La limitació coneguda és el zugzwang, quan no hi ha cap pas tranquil que no empitjori.

No té límit de profunditat, però acaba sempre: cada explosió amb balanç positiu treu com a mínim 3 pedres del tauler, i una jugada guanyadora acaba la partida. No fa servir la taula de transposició i comprova el timeout igual que la cerca normal.

**Resultats.** Sola, la quiescence no es distingeix del soroll (Q: 53,0% ± 6,5 contra la v0.7.1, en 50 partides). Amb l'avanç, QA contra A treu un 54,3% ± 3,0, 1,4 vegades l'error: apunta a millor però no és significatiu. Indirectament, contra la v0.7.1 QA treu un 80,5% i A un 72,3%, una diferència de 8,2 punts, unes 2 vegades l'error combinat. Cap de les dues mesures és concloent per si sola, però van en el mateix sentit i la quiescence no fa mal, així que la mantenim. Creiem que es nota més amb l'avanç perquè, si les pedres avancen més, hi ha més contacte entre bàndols i més posicions tàctiques a les fulles.

### 1.6 PVS, LMR i quiescence amb amenaces

Primer vam fer un prototip fora de `src/` per triar quines millores valien la pena, i després vam implementar les que funcionaven. Es poden activar per separat amb el constructor `MyPlayer(nom, depth, pvs, lmr, qThreat, killers, history)`.

- **PVS.** El primer fill, que segons l'ordenació hauria de ser el millor, es cerca amb la finestra sencera. La resta es cerquen amb una finestra nul·la, que només respon «és millor que alfa, sí o no?». Si algun respon que sí, es torna a cercar amb la finestra sencera. El resultat és el mateix que sense PVS, però amb menys nodes (−7,2% a profunditat 6, mateix valor a 93/93).
- **LMR.** Les jugades a partir de la 4a de la llista ordenada es cerquen amb un nivell menys (`depth - 2`) i finestra nul·la. Només es fa quan queden 3 nivells o més, i amb passos que acaben a més de 2 files de la meta. Si una jugada reduïda sorprèn, es torna a cercar a la profunditat normal. El `ply` es passa com a paràmetre, perquè ja no es pot calcular com `rootDepth - depth`. Retalla un 30,6% de nodes, i a canvi de vegades canvia el valor (mateix valor a 61/93).
- **Quiescence amb amenaces.** Si el rival té una pedra a la fila d'abans de la seva meta amb una casella lliure al davant, i qui mou no guanya ja, la quiescence no fa stand pat. Només mira les explosions de pedres pròpies que toquen la pedra que amenaça (bloquejar no es pot, perquè les pedres només avancen). Si no hi ha cap defensa, la posició és una derrota.

**Ablació contra la v0.8 (200 partides cadascuna):**

| Variant | Puntuació |
|---|---|
| PVS + LMR + amenaces | **57,0% ± 3,1** |
| sense amenaces | 54,0% ± 3,1 |
| sense LMR | 53,0% ± 3,1 |
| sense PVS | 52,5% ± 3,3 |

Juntes guanyen la v0.8 amb un 57,0%, unes 2,3 vegades l'error per sobre del 50%. Si en traiem qualsevol, la puntuació baixa, així que totes hi aporten alguna cosa, tot i que les diferències entre les variants incompletes són dins de l'error.

La PVS funciona perquè l'ordenació ja és bona: el primer fill sol ser el millor, i per a la resta n'hi ha prou de comprovar que no el superen, que és més barat. La LMR mira menys a fons les jugades del final de la llista, que gairebé mai són les bones, i arribem gairebé mig nivell més avall. La quiescence amb amenaces arregla un forat de la v0.8: el stand pat suposava que qui mou sempre pot fer un pas tranquil, però si el rival té una pedra a punt d'arribar a la meta, fer un pas tranquil és perdre.

Contra profe1 passem del 74,0–76,0% al 79,5–80,5%.

### 1.7 Rendiment i null move


**Rendiment.** Amb el profiler (JFR) vam veure que, a 200 ms, la v0.9 passava el 36% del temps a l'heurística i el 38% ordenant jugades. Copiar el tauler i fer la jugada costava menys del 10%. Fins llavors pensàvem que el que costava era copiar el tauler. Els canvis, sense modificar el que calcula la cerca:
1. `ZobristStatus` guarda dos bitboards (un `long` per color, un bit per casella) i fa la jugada directament sobre el tauler, sense `isLegal` ni `setCell`, perquè les jugades ja venen de `getMoves`;
2. l'heurística i `tacticalMoves` compten els veïns de cada pedra amb dos `Long.bitCount`, en lloc de mirar les 8 caselles;
3. `MoveOrderer` ordena amb arrays i inserció (mateix ordre que abans), i calcula si una explosió guanya i el seu balanç en un sol recorregut.

Ho vam validar comparant amb el `GameStatus` original a 1.488.145 jugades de 3.000 partides aleatòries, sense cap diferència. A profunditat fixa, els valors, les jugades i els nodes són els mateixos que a la v0.9 en 93/93 posicions. A 200 ms passem de 224.910 a 502.503 nodes per jugada (×2,2), i la profunditat mitjana de 7,00 a 7,57. Sola, la versió ràpida guanya la v0.9 amb un 65,8% ± 3,0, unes 5 vegades l'error. És la millora més segura, perquè la cerca és exactament la mateixa. L'únic inconvenient és que `movePiece` ja no comprova si la jugada és legal, però les jugades sempre surten de `getMoves`.

**Null move.** Si qui mou ja està per sobre de beta, es passa el torn i es mira la posició amb 3 nivells menys (`depth - 1 - R`, amb R = 2) i finestra nul·la. Si tot i així el rival no ens fa baixar de beta, es talla. No es fa dues vegades seguides, ni amb 3 pedres o menys, ni si el rival guanya a la jugada següent, ni amb valors de victòria.

Treu un 60,3% ± 3,2 contra la versió ràpida, i dins de la combinació final, treure'l la fa baixar al 44,8%. Funciona perquè, en moltes posicions, si ja estem per sobre de beta, el rival no ens pot fer res ni movent dues vegades seguides. Pot fallar en zugzwang; per això no el fem amb poques pedres ni quan el rival és a punt d'arribar a la meta. Amb R = 3 treu un 46,3%: retalla massa.

### 1.8 Millores descartades

- **Killers i history** (v0.5 i v0.9): vegeu l'apartat 1.3.
- **Aspiration windows** (±20, prototip v0.9): gairebé no estalvien nodes (−0,2%), perquè la PVS ja fa la mateixa feina amb finestres nul·les. Amb la PVS treuen un 53,8% ± 3,3 contra la v0.8, menys que les tres millores que ens hem quedat.
- **Extensions** (prototip v0.9): fan cercar més les línies amb amenaces, però costen un 10,7% més de nodes i perdem profunditat a la resta. Treuen un 49,8% ± 3,2 contra la v0.8.
- **Altres paràmetres de la LMR** (v0.9): reduir des de la 3a jugada és pitjor (47,3%), perquè es redueixen jugades que sí que podien ser bones. Des de la 6a (49,0%) o amb profunditat mínima 4 (51,5%) donen el mateix dins de l'error, però retallen menys.
- **Null move amb R = 3** (v1.0): 46,3% contra la versió ràpida. Retalla massa i s'equivoca més del que guanya amb la profunditat.

### 1.9 Comparativa

![Nodes a profunditat fixa 6](img/nodes-prof6.png)

Detall de les proves a profunditat fixa: registre, entrades `v0.4-ordering`, `v0.5-killers-history`, `v0.7-zobrist-tt` i `v0.9-pvs-lmr`.

La gràfica mostra els nodes que cal explorar a profunditat fixa 6 sobre les 93 posicions de prova, per a cada millora respecte de la versió sense. L'ordenació retalla un 41,5% (v0.4 contra v0.3); els killers un 65% i la history un 56% (v0.5); la TT un 73% respecte de la v0.4 (de 196.699 a 53.345 nodes), i a la v0.9 la PVS un 7,2%, la LMR un 30,6% i les tres millores juntes un 38,4%.

Hi ha dos tipus de millora. Les que **no canvien el valor** (ordenació, killers, history, PVS i rendiment) donen el mateix resultat amb menys nodes, i aquest estalvi es converteix en profunditat. Les que **sí que el canvien** (LMR, quiescence i null move) retallen o allarguen la cerca a canvi de poder equivocar-se, i per a aquestes estalviar nodes no garanteix jugar millor.

De fet, ni tan sols en el primer cas menys nodes vol dir guanyar més: els killers retallen un 65% dels nodes, però no milloren al cara a cara (apartat 1.3). Per això la mesura que fa servir per decidir és el challenge, no els nodes.

![Cara a cara amb i sense cada millora](img/cerca-amb-sense.png)

Cada punt és un challenge entre la versió amb la millora i la versió sense (50% = iguals). El V-D-T, la profunditat i els fitxers de cada challenge són al registre.

El criteri que hem seguit per quedar-nos una millora és el cara a cara: una proposta ha de quedar per sobre del 50% amb una diferència més gran que l'error i, si és dins de l'error, almenys no ha de fer mal.

Les més significatives han estat l'ordenació (73,0% ± 4,4), la TT (68,5% ± 4,2), el rendiment (65,8% ± 3,0), el null move (60,3% ± 3,2) i PVS + LMR + amenaces (57,0% ± 3,1). L'única dubtosa que ens quedem és la quiescence (54,3% ± 3,0): com hem vist abans, no fa mal, així que preferim aprofitar aquest punt o més extra encara que estigui dins del soroll.

Cal tenir en compte que l'aportació de cada millora es mesura sobre la versió anterior, i una millora pot valer més o menys segons el que ja hi ha (p. ex. les aspiration windows no aporten perquè la PVS ja fa la mateixa feina).



| Millora | Versió | Canvia el valor? | Nodes a prof. 6 | Cara a cara | Es queda? |
|---|---|---|---|---|---|
| Aprofundiment iteratiu | v0.2 | — | — | 15,0 → 20,0% vs profe1 (20 partides) | sí |
| Ordenació | v0.4 | no | −41,5% | 73,0% ± 4,4 | sí |
| Killers / history | v0.5, v0.9 | no | −65% / −56% | 44,5% / 38,0% (k+h) | no |
| Taula de transposició | v0.7 | no* | −73% vs v0.4 | 68,5% ± 4,2 (v0.7.1) | sí |
| Quiescence | v0.8 | sí | — | 54,3% ± 3,0 | sí |
| PVS | v0.9 | no | −7,2% | (dins l'ablació) | sí |
| LMR | v0.9 | sí | −30,6% | (dins l'ablació) | sí |
| Quiescence amb amenaces | v0.9 | sí | −1,0% | (dins l'ablació) | sí |
| Rendiment | v1.0 | no | igual (×2,2 nodes/jugada a 200 ms) | 65,8% ± 3,0 | sí |
| Null move (R = 2) | v1.0 | sí | — | 60,3% ± 3,2 | sí |
| Aspiration windows | prototip | no | −0,2% | 53,8% ± 3,3 | no |
| Extensions | prototip | sí | +10,7% | 49,8% ± 3,2 | no |

\* Excepte una posició de final de partida de 150, que canvia de valor a profunditat 6 (registre, entrada `v0.7-zobrist-tt`).

## 2. Heurística

Descripció, per què funciona, ajust de paràmetres i aportació de cada part (experiments).

### 2.1 Termes de l'heurística

La classe `Heuristic` fa una suma ponderada de termes, tots calculats com a «el que tinc jo menys el que té el rival», en un sol recorregut del tauler. Els pesos es passen pel constructor de `MyPlayer` (pes 0 = terme desactivat).

1. **Material proporcional:** (meves − seves) / total. Amb avantatge, els intercanvis 1×1 fan pujar el valor, i amb desavantatge el fan baixar.
2. **Amenaça d'explosió:** el millor `explosionBalance` positiu de cada bàndol (sencer per a qui mou, la meitat per a l'altre).
3. **Fragilitat:** parelles de pedres pròpies que es toquen.
4. **Cursa:** jugades que falten a la pedra més avançada de cada bàndol, tenint en compte qui mou.
5. **Avanç** (des de la v0.8): funciona com el material, però cada pedra pesa segons les files que ha avançat des de la de sortida, i molt més a les dues últimes files abans de la meta. En un 8x8, per a 0 a 6 files avançades, una pedra val 0, 1, 2, 3, 4, 10 i 18. Amb pes 1, una fila val 1 i una pedra de material en val 10 (14 a la v1.0), amb el tauler ple. Per tant, avançar no compensa perdre pedres, excepte a les dues últimes files.

La diferència entre l'avanç i la cursa és que la cursa només mirava la pedra més avançada de cada bàndol i depenia del torn. L'avanç suma totes les pedres i no depèn del torn: premia que avanci tot l'exèrcit, no una pedra sola, que el rival pot fer esclatar fàcilment. La idea de sumar l'avanç de totes les pedres, el bonus de les dues últimes files i l'escala surten de l'anàlisi del comportament de profe1 en múltiples partides.

A la versió final només queden actius el material (14) i l'avanç (1). A la taula es veu com han evolucionat els pesos; els apartats 2.2 i 2.3 expliquen per què.

| Terme | v0.3 | v0.4–v0.7 | v0.8 | v1.0 (final) |
|---|---|---|---|---|
| Material | 10 | 10 | 10 | **14** |
| Amenaça | 0 | 0 | 0 | 0 |
| Fragilitat | 2 | 2 | 2 | **0** |
| Cursa | 0 | 0 | 0 | 0 |
| Avanç | — | — | 1 | 1 |

### 2.2 Ablació contra profe1 (v0.3 i v0.6)

![Ablació de l'heurística contra profe1](img/heuristica-ablacio.png)

| Variant (mat, ame, fra, cur) | v0.3 (sense ordenació) | Prof. v0.3 | v0.6 (amb ordenació) | Prof. v0.6 |
|---|---|---|---|---|
| Per defecte (10, 0, 2, 0) | 31,5% ± 4,6 | 4,90 | 54,5% ± 5,0 | 5,72 |
| Només material (10, 0, 0, 0) | 29,0% ± 4,6 | 5,11 | 33,5% ± 4,7 | 6,24 |
| + amenaça 8 (10, 8, 2, 0) | 26,0% ± 4,4 | 5,16 | 46,0% ± 5,0 | 5,95 |
| + amenaça 3 (10, 3, 2, 0) | — | — | 55,5% ± 5,0 | 5,91 |
| + cursa 5 (10, 0, 2, 5) | — | — | 37,0% ± 4,7 | 5,70 |
| + cursa 20 (10, 0, 2, 20) | 15,0% ± 3,6 | 4,81 | — | — |

Cara a cara a la v0.6: amenaça 3 contra la referència, 200 partides (`prova-100`): 87-103-10, 46,0% ± 3,4.


A la v0.3 (profunditat ~4,9) els pesos per defecte (10, 0, 2, 0) eren la millor combinació, però la diferència amb "només material" (31,5% contra 29,0%) era dins de l'error, i no podíem dir si la fragilitat ajudava. Vam repetir l'ablació a la v0.6, amb l'ordenació i una cerca de profunditat ~5,7, perquè un terme pot valer diferent si la cerca veu més lluny.

- **Fragilitat: aporta.** Sense aquest terme, la puntuació contra profe1 baixa del 54,5% al 33,5%: 21 punts, unes tres vegades l'error combinat. A més, sense fragilitat la cerca arriba més avall (6,24 contra 5,72) i, tot i així, treu molta menys puntuació: una avaluació millor val més que mig nivell de profunditat. Creiem que a la v0.3 no es veia perquè la cerca era massa curta.
- **Amenaça: no està justificada.** Amb pes 3 traiem un 55,5%, el mateix que la referència, i amb pes 8, un 46,0%, però cap diferència supera l'error. Per resoldre-ho, vam enfrontar directament l'amenaça suau a la referència en 200 partides amb obertures noves (`prova-100`): 46,0% ± 3,4, 4 punts per sota del 50% i no significatiu. Com que la profunditat és pràcticament la mateixa (6,29 contra 6,27), la diferència només pot venir de l'avaluació. No detectem cap millora, així que la deixem a 0.
- **Cursa: fa mal.** Amb pes 5 baixa del 54,5% al 37,0% (unes 2,5 vegades l'error), i a la v0.3, amb pes 20, al 15,0%. Com que empitjora amb tots els pesos, el problema és el disseny del terme i no el pes: només mira la pedra més avançada, sense tenir en compte si el rival la pot fer esclatar, i el jugador avança pedres que després perd.

Limitacions: a l'ablació contra profe1, la referència és d'un altre dia, 100 partides donen un error d'uns ±5 punts i només vam jugar amb `prova-50`. El cara a cara resol aquestes limitacions per a l'amenaça. Els pesos s'han provat a salts, no amb un escombrat fi.

### 2.3 Ajust dels pesos (v0.8 i v1.0)

![Pesos de l'heurística](img/heuristica-pesos.png)

"Ràpida" = v0.9 amb els canvis de rendiment (mateixa cerca). "C" = ràpida amb fragilitat 0, material 14 i null move (74,8% ± 3,0 contra la ràpida). El detall de cada challenge és al registre, entrades `v0.8-quiescence-avanc` i `v1.0-rendiment-heur`.


**Avanç (v0.8).** És la millora gran de la v0.8. Amb pes 1, treu un 72,3% ± 3,0 contra la v0.7.1, unes 7 vegades l'error per sobre del 50%. El pes importa molt: amb pes 2 treu un 53,5% ± 3,4 i es perd gairebé tota la millora. Amb pes 2, una pedra a la penúltima fila valdria 36, més de tres pedres de material, i el jugador sacrifica material per avançar sense sentit.

També vam provar la variant "segur", idea nostra: el bonus de les dues últimes files no compta si alguna pedra rival toca la pedra. Fa mal (58% contra el 83% d'A al filtre). Una pedra avançada que toca una rival continua sent perillosa per al rival, perquè per fer-la esclatar també perd la seva pedra.

**Ajust a la v1.0.** Amb la cerca més ràpida arribem a profunditat 9–10 (a la v0.6 era 5,7), i vam tornar a provar els pesos un a un contra la versió ràpida:

- **Fragilitat: ara fa mal.** Amb pes 0 guanyem un 74,0%, amb pes 4 un 8,0%, i dins de C, amb −2, un 9,0%. La nostra lectura és que, amb una cerca curta, la fragilitat avisava d'explosions que la cerca no veia, però ara que la cerca les veu ella sola, el terme només fa que el jugador eviti juntar pedres quan no cal. El terme ajudava quan la cerca era feble i perjudica quan és forta. La traiem.
- **Material: de 10 a 14** (70,8%). Amb 20, treu un 44,5% contra C: pesa massa i deixa de valorar l'avanç.
- **Avanç: el deixem igual.** Totes les variants empitjoren: pes 2 (24,3%), escalat pel nombre de pedres (33,0%) i bonus de zona 4 i 8 (45,0% i 44,0%). L'avanç segur treu un 50,0% i no canvia res.
- **Amenaça 3:** 46,0%, tampoc ajuda.

La combinació C (fragilitat 0, material 14 i null move) treu un 74,8% ± 3,0 contra la ràpida.

Limitacions: els pesos s'han ajustat amb cara a cara contra versions pròpies, sempre amb `prova-100`, i a salts. Els benchmarks contra profe1 (A i B) comproven que també funcionen contra un altre rival i amb altres obertures.

## 3. Resum de resultats

Resultats finals contra profe1 i entre versions pròpies.

![Puntuació contra profe1 per versió](img/evolucio-profe1.png)

| Versió | Millora principal | Obertures | Partides | V-D-T | Puntuació | Prof. (nostra vs profe1) |
|---|---|---|---|---|---|---|
| v0.1 | alfa-beta, prof. 4 | prova-10 | 20 | 3-17-0 | 15,0% ± 8,2 | 4,00 vs 5,17 |
| v0.2 | aprofundiment iteratiu | prova-10 | 20 | 4-16-0 | 20,0% ± 9,2 | 6,16 vs 5,31 |
| v0.3 | heurística (4 termes) | prova-50 | 100 | 31-68-1 | 31,5% ± 4,6 | 4,90 vs 5,25 |
| v0.4 | ordenació | prova-50 | 100 | 54-45-1 | 54,5% ± 5,0 | 5,72 vs 5,40 |
| v0.7 | taula de transposició | benchmark-A | 200 | 121-67-12 | 63,5% ± 3,3 | 7,11 vs 5,76 |
| v0.7.1 | arreglo de la memòria | benchmark-A | 200 | 127-61-12 | 66,5% ± 3,2 | 7,29 vs 5,84 |
| v0.8 | quiescence + avanç | benchmark-A | 200 | 141-45-14 | 74,0% ± 3,0 | 7,38 vs 6,18 |
| v0.9 | PVS + LMR + amenaces | benchmark-A | 200 | 152-34-14 | 79,5% ± 2,7 | 7,76 vs 5,93 |
| v1.0 | rendiment + null move + pesos | benchmark-A | 200 | 176-14-10 | **90,5% ± 1,9** | 9,64 vs 6,13 |

Contra profe1 hem passat del 15,0% (v0.1) al 90,5% (v1.0). Els salts grans són l'ordenació (+23 punts, de la v0.3 a la v0.4), la taula de transposició (+9 a +16 punts, segons si es compta l'arreglo de la v0.7.1), la quiescence amb l'avanç (+7,5) i el rendiment amb el null move i els nous pesos (+11).

Cal tenir en compte que fins a la v0.4 són 20–100 partides amb `prova-10` i `prova-50` (error de ±5 a ±9 punts), i des de la v0.7 són 200 partides amb `benchmark-A` (error de ±2 a ±3). Les primeres xifres no es poden comparar exactament amb les últimes.

Contra profe2 no tenim cap mesura. Amb el que ens va dir el professor (un 70% contra profe1 equival a un 20–30% contra profe2), estimem que la v1.0 trauria entre un 51% i un 63%. És una estimació, no una mesura.

La nostra conclusió és que han pesat tant la cerca com l'heurística, i que depenen l'una de l'altra. Els salts més grans són de cerca (ordenació, TT, rendiment), però la v0.2 arribava a profunditat 6,16 amb una heurística trivial i només treia un 20%, i l'avanç sol va donar un 72,3% contra la versió anterior. Al mateix temps, la millor heurística depèn de la profunditat: la fragilitat era clau a la v0.6 i sobra a la v1.0. Una cerca profunda sense bona avaluació no serveix, i una bona avaluació s'ha de tornar a ajustar quan la cerca millora.

![Profunditat mitjana contra profe1](img/profunditat.png)

Durant el projecte hem passat de profunditat 4,00 (v0.1) a 9,64 (v1.0), molt més avall que profe1 (entre 5,2 i 6,2).

Però la profunditat no puja sempre. De la v0.2 a la v0.3 baixa de 6,16 a 4,90 per una heurística més cara, i tot i així guanyem més. A la v0.8, al cara a cara contra la v0.7.1, la versió amb quiescence arriba menys avall (6,92 contra 7,79) per la feina que fa a les fulles, i en guanya el 80%.

Per tant, avaluar millor pot valer més que mig nivell de profunditat o fins i tot un nivell sencer. Però a la v1.0 es veu el contrari amb la fragilitat: quan la cerca és prou profunda, un terme que suplia la manca de profunditat sobra.

Les millores que no canvien el valor, com l'ordenació, la TT, la PVS i el rendiment, es converteixen totes en profunditat.


![Benchmark-A i benchmark-B contra profe1](img/validacio-A-B.png)

| Versió | benchmark-A | benchmark-B | Diferència |
|---|---|---|---|
| v0.8 | 74,0% ± 3,0 | 76,0% ± 2,9 | +2,0 |
| v0.9 | 79,5% ± 2,7 | 80,5% ± 2,6 | +1,0 |
| v1.0 (prototip C) | 91,8% ± 1,8 | 89,8% ± 2,0 | −2,0 |
| v1.0 (`src/`) | 90,5% ± 1,9 | — | — |


`benchmark-A` és el joc d'obertures amb què comparem versions contra profe1, i `benchmark-B` és de validació: no el fem servir per ajustar res. Si algun canvi s'hagués ajustat a les obertures de l'A, a la B trauríem clarament menys. En les tres versions, la diferència entre l'A i la B és com a molt de 2 punts, a menys d'un error, així que no hi ha sobreajustament a les obertures. La v1.0 de `src/` treu un 90,5% al `benchmark-A`, dins de l'error del prototip C (91,8%), del qual és la integració.

| Versió | Incidències | Temps màxim |
|---|---|---|
| v0.1–v0.6 | 0 | 58–220 ms |
| v0.7 | 9 HUNG en 500 partides | — |
| v0.7.1 – v1.0 | 0 | 206–216 ms |


El control de temps de l'aprofundiment iteratiu (apartat 1.1) manté totes les versions per sota dels 300 ms. L'única incidència van ser els 9 HUNG de la v0.7, causats per les pauses de neteja de memòria de la taula de transposició quan guardava objectes `Move`. Després de l'arreglo de la v0.7.1 (apartat 1.4), no n'hi ha hagut cap més en cap challenge.

## 4. Declaració d'ús de la IA

Obligatòria, encara que no n'hàgiu fet servir (en aquest cas, digueu-ho). Vegeu l'apartat "Ús de la IA" del README del projecte.

| Eina | Per a què (part del codi o de la memòria) | Exemples de peticions |
|---|---|---|
| Claude | Comentaris de `MoveOrderer.java` | "Comenta el que fa cada funció d'aquesta classe" |
| Claude | Correcció de sintaxi i redacció de l'entrada v0.5 de `registre.md` i, després, de la majoria d'entrades | "Digues-me què caldria corregir o què està malament d'aquesta última entrada" |
| Claude | Millores de comoditat i automatització dels resultats: que les partides normals també generin l'HTML que es crea en un challenge, i resum de cada prova amb el V-D-T i la puntuació amb l'error. És el que més ens ha ajudat | "Quan es fa un challenge es crea un HTML i més coses. Vull que passi amb partides normals també" |
| Claude | Creació de tests i resum dels seus resultats per decidir més ràpid quines heurístiques funcionen millor i quines pitjor aixi mateix com un jugador auxiliar per enfrontar diverses versions del nostre codi cosa amb la que tambe ens ha ajudat claude| "Vull poder tenir un altre jugador per poder provar cada versio contra l'anterior i veure la millora real. Ja que cada vegada la diferencia contra profe1 ens ajuda menys" |
| Claude | Comentaris de les capçaleres de les classes i els mètodes i de les variables, amb el mateix estil a totes les classes | "Vull que facis els comentaris de les capçaleres que no estan fets, i arreglis els que ja estan fets si cal, i que expliquin el que fa el mètode de manera clara, breu i concisa" |
| Claude | Taules i gràfiques per `memoria.md` | "Adjunta les taules a la memòria i fes les gràfiques que necessiti" |
| Claude | Ajuda amb `memoria.md` a partir del que ja tenim fet (ordena i reestructura), el text de les nostres conclusions de `registre.md` (retallar-lo i ordenar-lo per secció, sense afegir-hi anàlisi nova), guió de punts per a les seccions noves, redacció final a partir d'aquests guions i revisió de la redacció | "M'has d'ajudar a emplenar memoria.md, hi ha l'esquema fet i pots consultar els resultats de totes les proves"; "Acaba de corregir la memòria, busca els nostres errors d'ortografia, estil i redaccio. Tambe vull que em diguis si m'he equivocat en algo conceptual o he tingut un error respecte les mostres. Senyala el meu error i mostra'm perque m'he equivocat" |

**Nota**: En tot moment hem adjuntat la normativa sobre l'us de la IA i hem indicat que no es continui amb cap pràctica que pugui ser no permesa. Tambe cal dir que som usuaris asidus de markdown i dominem el `subrallat` i la **negreta** i nosaltres mateixos som els que ho fem servir.

**Valoració breu**: 
Evidentment que la IA és una eina potent per escriure codi, però nosaltres l'hem aprofitada sobretot per fer testing: crear un altre jugador per enfrontar les nostres heurístiques entre elles i saber quina era millor, i veure el rendiment dels nostres jugadors respecte de les seves versions anteriors. És a dir, ens ha donat eines perquè ens poguéssim centrar en la part forta del projecte, que és crear i perfeccionar heurístiques i optimitzacions del minimax. Aquest ús ens ha semblat extremadament útil i creiem que és el més adequat. El codi del jugador i les decisions (quines millores ens quedem i amb quins pesos) són nostres, i tot el que ha generat la IA ho hem revisat abans de fer-ho servir.