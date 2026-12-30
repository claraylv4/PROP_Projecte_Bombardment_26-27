package edu.upc.epsevg.prop.bombardment.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerMove;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests de la PVS, la LMR i la quiescence amb amenaces: el valor i els nodes que donen a profunditat fixa, la
 * detecció d'amenaces i defenses, i la resposta a temps amb totes activades. Els FEN van de la fila 8 a la 1, amb
 * W = blanques (pugen) i B = negres (baixen).
 */
class PvsLmrTest {

    private static MyPlayer player(int depth, boolean pvs, boolean lmr, boolean qThreat) {
        return new MyPlayer("t", depth, pvs, lmr, qThreat, false, false);
    }

    /** La PVS no ha de canviar el valor de l'alfa-beta, només els nodes (com l'ordenació a la v0.4). */
    @Test
    void pvsDonaElMateixValorAmbMenysNodes() {
        long nodesSense = 0, nodesAmb = 0;
        for (int seed = 0; seed < 60; seed++) {
            GameStatus s = TestUtils.randomPosition(seed, 4 + seed % 30);
            if (s.isGameOver()) {
                continue;
            }
            MyPlayer sense = player(5, false, false, false);
            MyPlayer amb = player(5, true, false, false);
            PlayerMove ps = sense.move(new GameStatus(s));
            PlayerMove pa = amb.move(new GameStatus(s));
            assertEquals(sense.getLastRootValue(), amb.getLastRootValue(), "valor diferent a la llavor " + seed);
            nodesSense += ps.getNumberOfNodesExplored();
            nodesAmb += pa.getNumberOfNodesExplored();
        }
        assertTrue(nodesAmb < nodesSense, "PVS " + nodesAmb + " nodes, sense " + nodesSense);
    }

    /** Amb tot desactivat, el constructor nou és la v0.8 (QA): mateixa jugada, valor i nodes. */
    @Test
    void totDesactivatEsLaV08() {
        for (int seed = 0; seed < 20; seed++) {
            GameStatus s = TestUtils.randomPosition(seed, 10 + seed);
            if (s.isGameOver()) {
                continue;
            }
            MyPlayer v08 = new MyPlayer("qa", 4, true, 1, false);
            MyPlayer nou = player(4, false, false, false);
            PlayerMove a = v08.move(new GameStatus(s));
            PlayerMove b = nou.move(new GameStatus(s));
            assertEquals(a.getMove(), b.getMove());
            assertEquals(v08.getLastRootValue(), nou.getLastRootValue());
            assertEquals(a.getNumberOfNodesExplored(), b.getNumberOfNodesExplored());
        }
    }

    /** La LMR explora menys nodes a profunditat fixa (el valor sí que pot canviar). */
    @Test
    void lmrExploraMenysNodes() {
        long nodesSense = 0, nodesAmb = 0;
        for (int seed = 0; seed < 30; seed++) {
            GameStatus s = TestUtils.randomPosition(seed, 4 + seed % 30);
            if (s.isGameOver()) {
                continue;
            }
            nodesSense += player(5, false, false, false).move(new GameStatus(s)).getNumberOfNodesExplored();
            nodesAmb += player(5, false, true, false).move(new GameStatus(s)).getNumberOfNodesExplored();
        }
        assertTrue(nodesAmb < nodesSense, "LMR " + nodesAmb + " nodes, sense " + nodesSense);
    }

    /**
     * Amenaça sense defensa. Negres a d3 i h8, blanca a h6; mouen les negres. Un pas de d3 a la fila 2 amenaça
     * arribar a la fila 1, i cap pedra blanca toca la fila 2 per fer-la esclatar. A profunditat 1, la fulla és
     * amb les blanques per moure: sense amenaces fan stand pat i el valor és el de l'heurística; amb amenaces
     * no hi ha stand pat ni defensa, i les negres guanyen.
     */
    private static final String SENSE_DEFENSA = ".......B/......../.......W/......../......../...B..../......../........ b";

    @Test
    void ambAmenacesVeuLaVictoriaDespresDeLHoritzo() {
        GameStatus s = GameStatus.fromFen(SENSE_DEFENSA);
        MyPlayer amb = player(1, false, false, true);
        PlayerMove m = amb.move(new GameStatus(s));
        assertTrue(amb.getLastRootValue() >= MyPlayer.WIN - 64, "valor " + amb.getLastRootValue());
        assertEquals(1, m.getMove().getToY(), "ha de crear l'amenaça: " + m.getMove());

        MyPlayer sense = player(1, false, false, false);
        sense.move(new GameStatus(s));
        assertTrue(sense.getLastRootValue() < MyPlayer.WIN - 64, "sense amenaces no ho hauria de veure");
    }

    @Test
    void opponentThreatensIDefences() {
        // Negra a d2 (fila 2) amb d1 lliure: amenaça. Blanques a c1 (toca d2) i h5 (no toca res). Mouen blanques.
        GameStatus s = GameStatus.fromFen(".......B/......../......../.......W/......../......../...B..../..W..... w");
        assertTrue(MyPlayer.opponentThreatens(s));
        List<Move> d = MyPlayer.defences(s);
        assertEquals(List.of(Move.explosion(2, 0)), d);

        // Sense la pedra negra a d2 no hi ha amenaça.
        GameStatus t = GameStatus.fromFen(".......B/......../......../.......W/......../......../......../..W..... w");
        assertFalse(MyPlayer.opponentThreatens(t));
    }

    /** Totes les millores activades: resposta a temps i jugada legal des de la posició inicial. */
    @Test
    void totActivatRespondATemps() throws Exception {
        MyPlayer p = new MyPlayer("plt", 0, true, true, true, false, false);
        GameStatus s = new GameStatus(8);
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                return;
            }
            p.timeout();
        });
        long t0 = System.currentTimeMillis();
        t.start();
        PlayerMove pm = p.move(s);
        long ms = System.currentTimeMillis() - t0;
        assertTrue(ms < 250, ms + " ms");
        assertTrue(s.getMoves().contains(pm.getMove()));
    }
}
