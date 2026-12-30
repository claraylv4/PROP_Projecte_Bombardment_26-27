Diagnosi de les incidències HUNG de la v0.7 (24/12/2026)
=========================================================

Símptoma
--------
A la campanya de la fase 7 (commit 071b99a), la v0.7 va fer HUNG (no respon 100 ms després de timeout(),
el banc mata el procés i la partida es compta perduda) en ~2% de les partides, i a intervals regulars:
  fase7-tt-profe1          partides 51, 100
  fase7-tt-vs-v04          partides 47, 93
  fase7-tt-vs-ordre        partides 47, 93
  fase7-benchmark-profe1   partides 51, 103, 153
Ni v0.4, ni tt-ordre (3a), ni profe1 en van fer cap.

Com s'ha mesurat
----------------
Mateix challenge que fase7-tt-profe1 (v0.7 vs profe1, prova-50, 100 partides, 200 ms, gràcia 100 ms),
amb el registre del recol·lector activat a les JVM dels jugadors:
  JDK_JAVA_OPTIONS="-Xlog:gc:file=gc-%p.log:uptime"
Les JVM dels jugadors s'executen amb -Xmx1g -XX:ActiveProcessorCount=1, i amb una sola CPU la JVM tria
el recol·lector Serial (comprovat amb -XX:+PrintCommandLineFlags: UseSerialGC).
Un procés de jugador dura moltes partides: el banc només el rellança si mor.
A més, jmap -histo:live sobre el procés de la v0.7 després de ~8 partides: heap viu ~35 MB
(440.061 objectes Move = 14 MB, arrays long = 8,4 MB, arrays Move = 4,2 MB).

Abans (071b99a: la taula guarda objectes Move)  -> abans/
-------------------------------------------------------------
  Resultat: 67-25-8, 71,0% ± 4,3, HUNG a les partides 52 i 100.
  GC v0.7, procés 1 (fins al HUNG de la partida 52): 1.181 pauses young, mitjana 26,4 ms, màxim 49,5 ms;
      memòria retinguda després de cada pausa: 20 MB al principi, 353 MB a ~357 s, 690 MB al final.
  GC v0.7, procés 2 (rellançat, fins al HUNG de la partida 100): 1.130 pauses, mitjana 26,9 ms,
      màxim 51,5 ms, 689 MB retinguts al final.
  GC profe1: 5.996 pauses, mitjana 0,27 ms, màxim 2,3 ms, 1 MB retingut.
  Cap dels dos registres de la v0.7 té línia final de pausa completa: el procés es mata durant la pausa
  (la línia s'escriu quan acaba).

Causa
-----
El heap viu és petit (~35 MB), però la memòria retinguda creix sense parar: escombraries velles.
Cada Move guardat a la taula sobreviu a una pausa young i passa a la generació vella; quan després
es reemplaça ja és escombraria vella, que Serial només allibera amb una pausa completa (Full GC).
Quan la generació vella s'omple (~690 MB, cada ~50 partides), arriba la pausa completa, de més de
100 ms, i si cau durant una jugada el jugador no respon a temps.

Arreglo (codi de l'equip)
-------------------------
TranspositionTable guarda la jugada codificada en un int (int[] moves, NO_MOVE = 0) en lloc d'un
Move[]; getMove() torna a construir el Move (objecte de vida curta). MyPlayer i MoveOrderer no canvien.

Comprovació que la cerca és idèntica
------------------------------------
  compare-93-posicions.txt : compare.sh 071b99a v0.7 v0.7-codis 2 6
      93/93 mateix valor i jugada a l'arrel a profunditats 2-6, nodes idèntics (53.345 a prof. 6).
  compare-150-finals.txt   : compare.sh 071b99a v0.7 v0.7-codis 2 6 99 150 30 50
      150/150 mateix valor i jugada a profunditats 2-6, nodes idèntics.
  mvn test: 30/30 (inclou 3 tests nous de codificació a TranspositionTableTest: les 2.020 jugades
      d'un tauler 16x16 fan encode/decode correcte, cap codi és 0 ni es repeteix, a1* i null).
  (A les taules de compare, la línia "posicions amb victòria/derrota segura a l'arrel (v0.4)"
   es refereix a la versió A, aquí 071b99a.)

Després (jugada codificada en int)  -> despres/
-----------------------------------------------
  Resultat: 74-19-7, 77,5% ± 4,0, Elo +215, prof. 7,27 vs 5,79, cap incidència.
  GC v0.7: 2.569 pauses young, mitjana 0,31 ms, màxim 20,3 ms, cap pausa completa,
      memòria retinguda estable a 19 MB durant les 100 partides.
  GC profe1: 6.090 pauses, mitjana 0,27 ms, màxim 2,9 ms.
