# Memòria · G_EB1 · PROPlemes

Membres: Daniel Toboso Ferré · Clara Yiní López Vila    

## 1. Millores i optimitzacions

Per a cada optimització: què és, com l'heu implementada i quant aporta (challenge amb i sense).

Totes les proves són a 200 ms per jugada (+100 ms de marge). Els resultats es donen com a puntuació ± 1 error estàndard.

### 1.1 Alfa-beta i aprofundiment iteratiu

<!-- TODO: explicació -->

### 1.2 Ordenació de jugades

<!-- TODO: explicació -->

### 1.3 Killers i history

<!-- TODO: explicació -->

### 1.4 Taula de transposició amb hash Zobrist

<!-- TODO: explicació -->

| | v0.7 (guarda `Move`) | v0.7.1 (guarda `int`) |
|---|---|---|
| Penjades (HUNG) | 9 en 500 partides | 0 en 400 |
| Pausa mitjana de memòria | 26,4 ms | 0,31 ms |
| Memòria retinguda | creix fins a ~690 MB | estable a 19 MB |
| Contra profe1, benchmark-A | 63,5% ± 3,3 | 66,5% ± 3,2 |

### 1.5 Quiescence

<!-- TODO: explicació -->

### 1.6 PVS, LMR i quiescence amb amenaces

<!-- TODO: explicació -->

### 1.7 Rendiment i null move

<!-- TODO: explicació -->

### 1.8 Millores descartades

<!-- TODO: explicació -->

### 1.9 Comparativa

![Nodes a profunditat fixa 6](img/nodes-prof6.png)

Detall de les proves a profunditat fixa: registre, entrades `v0.4-ordering`, `v0.5-killers-history`, `v0.7-zobrist-tt` i `v0.9-pvs-lmr`.

<!-- TODO: explicació -->

![Cara a cara amb i sense cada millora](img/cerca-amb-sense.png)

Cada punt és un challenge entre la versió amb la millora i la versió sense (50% = iguals). El V-D-T, la profunditat i els fitxers de cada challenge són al registre.

<!-- TODO: explicació -->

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

<!-- TODO: explicació -->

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

<!-- TODO: explicació -->

### 2.3 Ajust dels pesos (v0.8 i v1.0)

![Pesos de l'heurística](img/heuristica-pesos.png)

"Ràpida" = v0.9 amb els canvis de rendiment (mateixa cerca). "C" = ràpida amb fragilitat 0, material 14 i null move (74,8% ± 3,0 contra la ràpida). El detall de cada challenge és al registre, entrades `v0.8-quiescence-avanc` i `v1.0-rendiment-heur`.

<!-- TODO: explicació -->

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

<!-- TODO: explicació -->

![Profunditat mitjana contra profe1](img/profunditat.png)

<!-- TODO: explicació -->

![Benchmark-A i benchmark-B contra profe1](img/validacio-A-B.png)

| Versió | benchmark-A | benchmark-B | Diferència |
|---|---|---|---|
| v0.8 | 74,0% ± 3,0 | 76,0% ± 2,9 | +2,0 |
| v0.9 | 79,5% ± 2,7 | 80,5% ± 2,6 | +1,0 |
| v1.0 (prototip C) | 91,8% ± 1,8 | 89,8% ± 2,0 | −2,0 |
| v1.0 (`src/`) | 90,5% ± 1,9 | — | — |

<!-- TODO: explicació -->

| Versió | Incidències | Temps màxim |
|---|---|---|
| v0.1–v0.6 | 0 | 58–220 ms |
| v0.7 | 9 HUNG en 500 partides | — |
| v0.7.1 – v1.0 | 0 | 206–216 ms |

<!-- TODO: explicació -->

## 4. Declaració d'ús de la IA

Obligatòria, encara que no n'hàgiu fet servir (en aquest cas, digueu-ho). Vegeu l'apartat "Ús de la IA" del README del projecte.

| Eina | Per a què (part del codi o de la memòria) | Exemples de peticions |
|---|---|---|
| p. ex. GitHub Copilot | autocompletat a `MyPlayer.java` | — |
| p. ex. ChatGPT / Claude | script per fer les gràfiques de profunditat a partir dels CSV | "Fes un script en Python que llegeixi..." |
| Claude | MoveOrderer.java | Comentam el que fa cada funció d'aquesta classe |
| Claude | correció de sintaxi i de redacció de l'entrada v0.5 de registre.md i posteriorment hem passat el filtre per la majoria d'entrades | diga'm que caldria corregir o què està malament d'aquesta última entrada | 
| Claude | Creació de tests  i resum dels resultats d'aquests per decidir mes ràpid quines heuristiques funcionen millor i quines funcionen pitjor | 
| Claude | Associar commits amb tags (v0.2, v0.6, etc) per fer un registre mes exacte | Diga'm quins commits estan associats a cada tag de versio en format llista|
| Claude | Comentar les capçaleres del les classes i els mètodes, les variables i que tots tinguin el mateix estil a totes les classes | vull que facis que els comentaris de les capçaleres que no estan fetes, i arreglar les que ja estan fetes si cal, i que siguin l'explicació del que fa el mètode de manera ben clara, breu i concisa. |
| Claude | Taules i gràfiques per `memoria.md` | Adjunta les taules a la memòria i fes les gràfiques que necessiti | 

Valoració breu: 