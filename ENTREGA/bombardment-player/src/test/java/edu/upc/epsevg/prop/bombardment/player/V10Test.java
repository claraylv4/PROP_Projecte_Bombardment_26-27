package edu.upc.epsevg.prop.bombardment.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerMove;
import edu.upc.epsevg.prop.bombardment.PlayerType;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Tests de les optimitzacions de rendiment, del null move i del jugador per defecte. Les optimitzacions (movePiece
 * directe, bitboards i ordenació amb arrays) han de donar exactament els mateixos resultats que GameStatus i que el
 * jugador sense elles.
 */
class V10Test {

    private static final Heuristic[] HEURISTIQUES = {
        new Heuristic(14, 0, 0, 0, 1, false),     // v1.0
        new Heuristic(1, false),                  // v0.8 i v0.9
        new Heuristic(10, 3, 2, 5, 1, true),      // tots els termes
    };

    /** A cada jugada de partides aleatòries, ZobristStatus.movePiece deixa el mateix estat que GameStatus.movePiece. */
    @Test
    void movePieceDirecteIgualQueGameStatus() {
        Random r = new Random(7);
        int finals = 0;
        for (int g = 0; g < 300; g++) {
            GameStatus s = new GameStatus(8);
            while (!s.isGameOver()) {
                List<Move> moves = s.getMoves();
                ZobristStatus z = new ZobristStatus(s);
                assertEquals(moves, z.getMoves());
                for (Move m : moves) {
                    GameStatus ref = new GameStatus(s);
                    ref.movePiece(m);
                    ZobristStatus f = new ZobristStatus(z);
                    f.movePiece(m);
                    String on = s.toFen() + " " + m;
                    assertEquals(ref, f, on);
                    assertEquals(ref.isGameOver(), f.isGameOver(), on);
                    assertEquals(ref.getWinner(), f.getWinner(), on);
                    assertEquals(ref.getStoneCount(PlayerType.PLAYER1), f.getStoneCount(PlayerType.PLAYER1), on);
                    assertEquals(ref.getStoneCount(PlayerType.PLAYER2), f.getStoneCount(PlayerType.PLAYER2), on);
                    assertEquals(ref.getPlies(), f.getPlies(), on);
                    assertEquals(ref.getLastMove(), f.getLastMove(), on);
                    assertEquals(f.computeHash(), f.getHash(), on);
                    assertEquals(ref.getMoves(), f.getMoves(), on);
                    if (ref.isGameOver()) {
                        finals++;
                    }
                }
                s.movePiece(moves.get(r.nextInt(moves.size())));
            }
        }
        assertTrue(finals > 0, "cap jugada que acabi la partida");
    }

    /** L'heurística amb bitboards (ZobristStatus 8x8) dona el mateix valor que amb l'array (GameStatus). */
    @Test
    void heuristicaAmbBitboardsIgualQueAmbArray() {
        for (int seed = 0; seed < 300; seed++) {
            GameStatus s = TestUtils.randomPosition(seed, seed % 70);
            ZobristStatus z = new ZobristStatus(s);
            for (Heuristic h : HEURISTIQUES) {
                for (PlayerType p : PlayerType.values()) {
                    assertEquals(h.evaluate(s, p), h.evaluate(z, p), "llavor " + seed);
                }
            }
            assertEquals(MyPlayer.tacticalMoves(s), MyPlayer.tacticalMoves(z), "llavor " + seed);
        }
    }

    /** Els bitboards es mantenen bé jugada a jugada (comparats amb uns de nous calculats des del tauler). */
    @Test
    void bitboardsIncrementalsIgualsAlsCalculats() {
        Random r = new Random(11);
        for (int g = 0; g < 100; g++) {
            ZobristStatus z = new ZobristStatus(new GameStatus(8));
            while (!z.isGameOver()) {
                ZobristStatus nou = new ZobristStatus((GameStatus) new GameStatus(z));
                assertEquals(nou.bboard1, z.bboard1);
                assertEquals(nou.bboard2, z.bboard2);
                List<Move> moves = z.getMoves();
                z.movePiece(moves.get(r.nextInt(moves.size())));
            }
        }
    }

    @Test
    void nullMoveCanviaNomesElTorn() {
        ZobristStatus z = new ZobristStatus(TestUtils.randomPosition(3, 12));
        ZobristStatus n = z.nullMove();
        assertEquals(z.getCurrentPlayer().opposite(), n.getCurrentPlayer());
        assertEquals(n.computeHash(), n.getHash());
        assertNull(n.getLastMove());
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                assertEquals(z.getPos(x, y), n.getPos(x, y));
            }
        }
    }

    /** Sense null move i amb els pesos de la v0.9 (10, 2), el constructor nou és la v0.9: mateixa jugada, valor i nodes. */
    @Test
    void senseNullMoveEsLaV09() {
        for (int seed = 0; seed < 30; seed++) {
            GameStatus s = TestUtils.randomPosition(seed, 4 + seed);
            if (s.isGameOver()) {
                continue;
            }
            MyPlayer v09 = new MyPlayer("v09", 5, true, true, true, false, false);
            MyPlayer nou = new MyPlayer("nou", 5, true, true, true, false, 10, 2);
            PlayerMove a = v09.move(new GameStatus(s));
            PlayerMove b = nou.move(new GameStatus(s));
            assertEquals(a.getMove(), b.getMove(), "llavor " + seed);
            assertEquals(v09.getLastRootValue(), nou.getLastRootValue(), "llavor " + seed);
            assertEquals(a.getNumberOfNodesExplored(), b.getNumberOfNodesExplored(), "llavor " + seed);
        }
    }

    @Test
    void nullMoveExploraMenysNodes() {
        long sense = 0, amb = 0;
        for (int seed = 0; seed < 30; seed++) {
            GameStatus s = TestUtils.randomPosition(seed, 4 + seed % 30);
            if (s.isGameOver()) {
                continue;
            }
            sense += new MyPlayer("s", 6, true, true, true, false, 14, 0).move(new GameStatus(s))
                    .getNumberOfNodesExplored();
            amb += new MyPlayer("a", 6, true, true, true, true, 14, 0).move(new GameStatus(s))
                    .getNumberOfNodesExplored();
        }
        assertTrue(amb < sense, "amb null move " + amb + " nodes, sense " + sense);
    }

    /** Amb totes les millores, el jugador per defecte veu una victòria en 1 (pas a la fila del fons), amb tots dos colors. */
    @Test
    void perDefecteGuanyaEnU() {
        GameStatus blanques = GameStatus.fromFen("....BB../W......./......../......../......../....B.../......../..W..... w");
        PlayerMove m = new MyPlayer("t", 4, true, true, true, true, 14, 0).move(blanques);
        assertEquals(7, m.getMove().getToY(), m.getMove().toString());

        GameStatus negres = TestUtils.mirror(blanques);
        PlayerMove n = new MyPlayer("t", 4, true, true, true, true, 14, 0).move(negres);
        assertEquals(0, n.getMove().getToY(), n.getMove().toString());
    }

    /** El jugador per defecte (el del benchmark i el torneig) respon a temps i amb una jugada legal. */
    @Test
    void perDefecteRespondATemps() throws Exception {
        MyPlayer p = new MyPlayer();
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
        assertTrue(pm.getMaxDepthReached() >= 5, "profunditat " + pm.getMaxDepthReached());
    }
}
