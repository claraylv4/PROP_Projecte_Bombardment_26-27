package edu.upc.epsevg.prop.bombardment.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerMove;
import org.junit.jupiter.api.Test;

/**
 * Tests del contracte de temps: quan el motor crida timeout() des d'un altre fil, move() ha de tornar de seguida i
 * amb una jugada legal.
 */
class TimeoutTest {

    /** Posició de final: poques pedres, poques jugades, IDS molt profund. Blanques (W) mouen. */
    private static final String FINAL = "......B./..B...../......../......../......../......../.W....../.....W.. w";

    /** Una sola pedra blanca bloquejada: l'única jugada legal és fer-la esclatar. */
    private static final String UNA_JUGADA = "......B./......../......../......../......../......../BB....../W....... w";

    /**
     * Crida player.move(s) i, des d'un altre fil, player.timeout() al cap de {@code timeoutMs}.
     * Comprova que torna abans de {@code limitMs} i amb una jugada legal.
     */
    private static PlayerMove moveWithTimeout(MyPlayer player, GameStatus s, long timeoutMs, long limitMs)
            throws InterruptedException {
        Thread rellotge = new Thread(() -> {
            try {
                Thread.sleep(timeoutMs);
            } catch (InterruptedException e) {
                return;
            }
            player.timeout();
        });
        long t0 = System.nanoTime();
        rellotge.start();                      // el rellotge comença ABANS de cridar move()
        PlayerMove pm = player.move(s);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        rellotge.join();

        assertNotNull(pm, "move() ha retornat null");
        Move m = pm.getMove();
        assertNotNull(m, "la jugada és null");
        assertTrue(s.isLegal(m), "jugada il·legal: " + m);
        assertTrue(ms < limitMs, "ha trigat " + ms + " ms (límit " + limitMs + ")");
        System.out.println(pm + " en " + ms + " ms");
        return pm;
    }

    @Test
    void respostaATempsPosicioInicial() throws InterruptedException {
        PlayerMove pm = moveWithTimeout(new MyPlayer(), new GameStatus(8), 200, 250);
        assertTrue(pm.getMaxDepthReached() >= 1, "no ha completat ni la profunditat 1");
    }

    @Test
    void respostaATempsFinalDePartida() throws InterruptedException {
        moveWithTimeout(new MyPlayer(), GameStatus.fromFen(FINAL), 200, 250);
    }

    @Test
    void respostaATempsAmbQuiescence() throws InterruptedException {
        // v0.8: la quiescence també ha de mirar el timeout. Posició inicial, final de partida i
        // posicions de mig joc aleatòries (amb contacte entre pedres, on la quiescence treballa).
        moveWithTimeout(new MyPlayer("q", 0, true, 1, true), new GameStatus(8), 200, 250);
        moveWithTimeout(new MyPlayer("q", 0, true, 1, true), GameStatus.fromFen(FINAL), 200, 250);
        for (int seed = 0; seed < 5; seed++) {
            GameStatus s = TestUtils.randomPosition(seed, 20 + 5 * seed);
            if (!s.isGameOver()) {
                moveWithTimeout(new MyPlayer("q", 0, true, 1, true), s, 200, 250);
            }
        }
    }

    @Test
    void timeoutImmediatRetornaReserva() throws InterruptedException {
        PlayerMove pm = moveWithTimeout(new MyPlayer(), new GameStatus(8), 1, 50);
        System.out.println("profunditat completada amb timeout immediat: " + pm.getMaxDepthReached());
    }

    @Test
    void unaSolaJugadaNoCerca() {
        GameStatus s = GameStatus.fromFen(UNA_JUGADA);
        assertEquals(1, s.getMoves().size(), "la posició de prova hauria de tenir una sola jugada");
        PlayerMove pm = new MyPlayer().move(s);   // sense timeout(): si cerqués, no tornaria mai
        assertEquals(s.getMoves().get(0), pm.getMove());
        assertEquals(0, pm.getNumberOfNodesExplored());
    }

    @Test
    void profunditatFixaNoNecessitaTimeout() {
        PlayerMove pm = new MyPlayer("fix3", 3).move(new GameStatus(8));
        assertEquals(3, pm.getMaxDepthReached());
        assertTrue(new GameStatus(8).isLegal(pm.getMove()));
    }
}
