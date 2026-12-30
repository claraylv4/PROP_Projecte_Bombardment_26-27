package edu.upc.epsevg.prop.bombardment.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.PlayerType;
import org.junit.jupiter.api.Test;

/**
 * Tests de {@link Heuristic}: el comportament de cada terme per separat, amb la resta de pesos a 0, propietats
 * generals com la simetria, i dues posicions tàctiques resoltes per la cerca. Els FEN van de la fila 8 a la 1, amb
 * W = blanques (PLAYER1, pugen) i B = negres.
 */
class HeuristicTest {

    private static final PlayerType W = PlayerType.PLAYER1;
    private static final PlayerType B = PlayerType.PLAYER2;

    /** Per als tests de propietats: la heurística per defecte i les dues variants d'avanç de la v0.8. */
    private static final Heuristic[] TOTES = {new Heuristic(), new Heuristic(1, false), new Heuristic(1, true)};

    /** Retorna el valor que dona l'heurística {@code h} a la posició {@code fen} des del punt de vista de {@code p}. */
    private static int eval(Heuristic h, String fen, PlayerType p) {
        return h.evaluate(GameStatus.fromFen(fen), p);
    }

    // ------------------------------------------------------------------ 1. material proporcional

    /** Comprova que, amb avantatge de material, la mateixa diferència de pedres val més com menys pedres queden. */
    @Test
    void ambAvantatgeIntercanviarMillora() {
        Heuristic h = new Heuristic(10, 0, 0, 0);
        String tresContraDues = "......../B.....B./......../......../......../......../W..W..W./........ w";
        String quatreContraTres = "......../B..B..B./......../......../......../......../W.W.W.W./........ w";
        // Mateixa diferència (+1), menys pedres → val més: la cerca voldrà fer el 1x1.
        assertTrue(eval(h, tresContraDues, W) > eval(h, quatreContraTres, W));
    }

    /** Comprova que, amb desavantatge de material, la mateixa diferència de pedres val menys com menys pedres queden. */
    @Test
    void ambDesavantatgeIntercanviarEmpitjora() {
        Heuristic h = new Heuristic(10, 0, 0, 0);
        String duesContraTres = "......../B..B..B./......../......../......../......../W.....W./........ w";
        String tresContraQuatre = "......../B.B.B.B./......../......../......../......../W..W..W./........ w";
        assertTrue(eval(h, duesContraTres, W) < eval(h, tresContraQuatre, W));
    }

    // ------------------------------------------------------------------ 2. amenaça d'explosió

    /**
     * Comprova que una pedra que toca un bloc de pedres rivals val més que la mateixa pedra lluny, i que aquesta
     * amenaça val més si és el torn de qui la té.
     */
    @Test
    void intrusContraUnBlocEsUnaAmenaca() {
        Heuristic h = new Heuristic(0, 8, 0, 0);
        // A: la blanca de d6 toca c7, d7, e7: d6* s'emporta 3 per 1 (+2). B: la mateixa blanca lluny, a d4.
        String intrus = "......../..BBB.../...W..../......../......../......../W......./........ w";
        String lluny = "......../..BBB.../......../......../...W..../......../W......./........ w";
        assertTrue(eval(h, intrus, W) > eval(h, lluny, W));
        // Si no és el meu torn, l'amenaça segueix sent bona però val menys (el rival hi pot respondre).
        String intrusMouNegre = intrus.replace(" w", " b");
        assertTrue(eval(h, intrus, W) > eval(h, intrusMouNegre, W));
        assertTrue(eval(h, intrusMouNegre, W) > eval(h, lluny, W));
    }

    // ------------------------------------------------------------------ 3. fragilitat

    /** Comprova que dues pedres pròpies que es toquen valen menys que les mateixes pedres separades. */
    @Test
    void pedresEnganxadesSonFragils() {
        Heuristic h = new Heuristic(0, 0, 2, 0);
        String separades = "......../...B..B./......../......../......../......../..W..W../........ w";
        String enganxades = "......../...B..B./......../......../......../......../..WW..../........ w";
        assertTrue(eval(h, separades, W) > eval(h, enganxades, W));
    }

    // ------------------------------------------------------------------ 4. cursa

    /** Comprova que, amb el terme de cursa, tenir la pedra més avançada val més i dona un valor positiu. */
    @Test
    void pedraMesAvancadaGuanyaLaCursa() {
        Heuristic h = new Heuristic(0, 0, 0, 20);
        String avancada = "......../....B.../......../...W..../......../......../......../........ w";
        String endarrerida = "......../....B.../......../......../......../...W..../......../........ w";
        assertTrue(eval(h, avancada, W) > eval(h, endarrerida, W));
        assertTrue(eval(h, avancada, W) > 0);
    }

    /** Comprova que, si a les dues pedres més avançades els falten les mateixes jugades, la cursa la guanya qui mou. */
    @Test
    void cursaIgualLaGuanyaQuiMou() {
        Heuristic h = new Heuristic(0, 0, 0, 20);
        // Blanca a d3 (li falten 5) i negra a e6 (li falten 5).
        String igual = "......../......../....B.../......../......../...W..../......../........ w";
        assertTrue(eval(h, igual, W) > 0, "mouen blanques: guanyen la cursa");
        assertTrue(eval(h, igual.replace(" w", " b"), W) < 0, "mouen negres: la guanyen elles");
    }

    // ------------------------------------------------------------------ 5. avanç (v0.8)

    /** Retorna una heurística només amb el terme d'avanç, amb pes 1, i amb l'avanç segur activat o no. */
    private static Heuristic avanc(boolean segur) {
        return new Heuristic(0, 0, 0, 0, 1, segur);
    }

    /** Comprova que el terme d'avanç suma les files avançades de totes les pedres. */
    @Test
    void avancSumaTotesLesPedres() {
        // Blanques d3 i e3 (2 files avançades cadascuna), negra a a8 (0): 2 + 2 = 4.
        String dues = "B......./......../......../......../......../...WW.../......../........ w";
        // La mateixa amb e3 a e4: una fila més, un punt més.
        String unaMes = "B......./......../......../......../....W.../...W..../......../........ w";
        assertEquals(4, eval(avanc(false), dues, W));
        assertEquals(5, eval(avanc(false), unaMes, W));
    }

    /** Comprova el valor d'avanç d'una pedra fora i dins de la zona final, amb l'avanç segur i sense. */
    @Test
    void bonusALaZonaFinal() {
        // Una blanca sola, negra a h8 (avanç 0) que no la toca. Fila 5 (r = 4): 4. Fila 6 (r = 5): 5 + 6.
        // Fila 7 (r = 6): 6 + 12. Les dues últimes files abans de la meta valen molt més que les altres.
        assertEquals(4, eval(avanc(false), ".......B/......../......../...W..../......../......../......../........ w", W));
        assertEquals(11, eval(avanc(false), ".......B/......../...W..../......../......../......../......../........ w", W));
        assertEquals(18, eval(avanc(false), ".......B/...W..../......../......../......../......../......../........ w", W));
        // Amb avanç segur, si ningú la toca, el bonus es manté.
        assertEquals(18, eval(avanc(true), ".......B/...W..../......../......../......../......../......../........ w", W));
    }

    /** Comprova que, amb l'avanç segur, una pedra de la zona final que toca una pedra rival perd el bonus. */
    @Test
    void avancSegurTreuElBonusSiLaToquen() {
        // Blanca a d7 tocant la negra d'e8: la negra la pot fer esclatar. Sense "segur" val 18; amb "segur", només 6.
        String tocada = "....B.../...W..../......../......../......../......../......../........ w";
        assertEquals(18, eval(avanc(false), tocada, W));
        assertEquals(6, eval(avanc(true), tocada, W));
    }

    /** Comprova que la posició inicial val 0 amb la configuració per defecte i amb les dues variants d'avanç. */
    @Test
    void posicioInicialAvancZero() {
        for (Heuristic h : TOTES) {
            assertEquals(0, h.evaluate(new GameStatus(8), W));
        }
    }

    // ------------------------------------------------------------------ propietats generals

    /** Comprova que una posició val el mateix per a les blanques que la seva imatge mirall per a les negres. */
    @Test
    void simetriaMirall() {
        for (Heuristic h : TOTES) {
            for (int seed = 0; seed < 200; seed++) {
                GameStatus s = TestUtils.randomPosition(seed, 10 + seed % 50);
                assertEquals(h.evaluate(s, W), h.evaluate(TestUtils.mirror(s), B), "seed " + seed + ": " + s.toFen());
            }
        }
    }

    /** Comprova que el valor d'una posició per a un jugador és el mateix, canviat de signe, que per a l'altre. */
    @Test
    void antisimetria() {
        for (Heuristic h : TOTES) {
            for (int seed = 0; seed < 200; seed++) {
                GameStatus s = TestUtils.randomPosition(seed, 10 + seed % 50);
                assertEquals(h.evaluate(s, W), -h.evaluate(s, B), "seed " + seed + ": " + s.toFen());
            }
        }
    }

    /** Comprova que, a la posició inicial, amb tots els termes actius, només compta el terme de cursa pel torn. */
    @Test
    void posicioInicialNomesValElTorn() {
        // Tot és simètric excepte qui mou: l'únic que queda és el +1 de temps del terme de cursa.
        Heuristic h = new Heuristic(10, 8, 2, 20);   // tots els termes actius
        GameStatus s = new GameStatus(8);
        assertEquals(new Heuristic(0, 0, 0, 20).evaluate(s, W), h.evaluate(s, W));
        assertTrue(h.evaluate(s, W) > 0 && h.evaluate(s, W) <= 10);
    }

    /** Comprova que els valors de l'heurística en posicions aleatòries queden molt per sota de WIN. */
    @Test
    void valorsLlunyDeWin() {
        for (Heuristic h : TOTES) {
            for (int seed = 0; seed < 200; seed++) {
                GameStatus s = TestUtils.randomPosition(seed, 10 + seed % 60);
                assertTrue(Math.abs(h.evaluate(s, W)) < MyPlayer.WIN / 100, "seed " + seed);
            }
        }
    }

    // ------------------------------------------------------------------ tàctica amb la cerca (fase 1 en mode heurística v1)

    /** Comprova que, amb una pedra a un pas de la meta i el camí lliure, el jugador fa la jugada que guanya. */
    @Test
    void guanyaEnUnPas() {
        // Blanca a d7 amb el camí lliure: d7-d8 (o c8/e8) guanya.
        GameStatus s = GameStatus.fromFen(".......B/...W..../......../......../......../......../......../........ w");
        var pm = new MyPlayer("fix", 3).move(s);
        GameStatus c = new GameStatus(s);
        c.movePiece(pm.getMove());
        assertTrue(c.isGameOver() && c.getWinner() == W, "ha jugat " + pm.getMove());
    }

    /** Comprova que el jugador fa esclatar una pedra pròpia per eliminar la pedra rival que és a un pas de guanyar. */
    @Test
    void aturaUnaPedraAUnPasDelFons() {
        // La negra de c2 guanya a la jugada següent; l'única manera d'aturar-la és b1* o d1* (la toquen).
        GameStatus s = GameStatus.fromFen("B......./......../......../......../......../......../..B...../.W.....W w");
        var pm = new MyPlayer("fix", 4).move(s);
        GameStatus c = new GameStatus(s);
        c.movePiece(pm.getMove());
        assertEquals(0, c.getPos(2, 1), "la negra de c2 segueix viva després de " + pm.getMove());
    }
}
