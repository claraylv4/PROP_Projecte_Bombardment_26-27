package edu.upc.epsevg.prop.bombardment.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Tests de {@link ZobristStatus}: el hash actualitzat jugada a jugada ha de coincidir sempre amb el calculat des de
 * zero, posicions iguals han de tenir el mateix hash i posicions diferents, hashos diferents.
 */
class ZobristTest {

    private static final int GAMES = 500;
    private static final long SEED = 7;

    /**
     * Partides aleatòries senceres (passos i explosions) des de la posició inicial. Després de cada jugada:
     * (1) hash incremental == computeHash(); (2) el fill creat amb el constructor de còpia té el hash del pare;
     * (3) la mateixa partida jugada amb un GameStatus normal i convertida al final dona el mateix hash.
     */
    @Test
    void hashIncrementalIgualAlCalculatDesDeZero() {
        Random r = new Random(SEED);
        int steps = 0, explosions = 0;
        for (int g = 0; g < GAMES; g++) {
            ZobristStatus z = new ZobristStatus(new GameStatus(8));
            GameStatus plain = new GameStatus(8);
            assertEquals(z.computeHash(), z.getHash(), "posició inicial");
            while (!z.isGameOver()) {
                List<Move> moves = z.getMoves();
                Move m = moves.get(r.nextInt(moves.size()));
                if (m.isExplosion()) {
                    explosions++;
                } else {
                    steps++;
                }
                ZobristStatus child = new ZobristStatus(z);
                assertEquals(z.getHash(), child.getHash(), "constructor de còpia");
                child.movePiece(m);
                plain.movePiece(m);
                assertEquals(child.computeHash(), child.getHash(), "partida " + g + ", després de " + m);
                assertEquals(new ZobristStatus(plain).getHash(), child.getHash(), "des de GameStatus normal");
                z = child;
            }
        }
        System.out.printf("Zobrist: %d partides aleatòries, %d passos i %d explosions comprovats%n",
                GAMES, steps, explosions);
        assertTrue(explosions > 0, "la prova ha de passar per explosions");
    }

    /** Dues pedres blanques i dues negres mogudes en ordre diferent: mateixa posició → mateix hash. */
    @Test
    void transposicioDonaElMateixHash() {
        GameStatus ini = new GameStatus(8);
        Move w1 = stepFrom(ini, 0, 1), w2 = stepFrom(ini, 7, 1);
        GameStatus afterW = new GameStatus(ini);
        afterW.movePiece(w1);
        Move b1 = stepFrom(afterW, 0, 6), b2 = stepFrom(afterW, 7, 6);

        ZobristStatus a = new ZobristStatus(ini);
        for (Move m : new Move[] {w1, b1, w2, b2}) {
            a.movePiece(m);
        }
        ZobristStatus b = new ZobristStatus(ini);
        for (Move m : new Move[] {w2, b2, w1, b1}) {
            b.movePiece(m);
        }
        assertEquals(a, b, "les dues seqüències han d'arribar a la mateixa posició");
        assertEquals(a.getHash(), b.getHash());
    }

    /** Mateix tauler, torn diferent: són posicions diferents i han de tenir hash diferent. */
    @Test
    void tornDiferentDonaHashDiferent() {
        GameStatus s = TestUtils.randomPosition(42, 10);
        byte[][] board = new byte[8][8];
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                board[y][x] = (byte) s.getPos(x, y);
            }
        }
        long h1 = new ZobristStatus(new GameStatus(board, PlayerType.PLAYER1)).getHash();
        long h2 = new ZobristStatus(new GameStatus(board, PlayerType.PLAYER2)).getHash();
        assertNotEquals(h1, h2);
    }

    /** Sense col·lisions entre posicions diferents en totes les posicions de moltes partides aleatòries. */
    @Test
    void senseColisions() {
        Random r = new Random(SEED + 1);
        Map<Long, String> seen = new HashMap<>();
        for (int g = 0; g < GAMES; g++) {
            ZobristStatus z = new ZobristStatus(new GameStatus(8));
            while (!z.isGameOver()) {
                String fen = z.toFen();
                String prev = seen.putIfAbsent(z.getHash(), fen);
                assertTrue(prev == null || prev.equals(fen), "col·lisió: " + prev + " i " + fen);
                List<Move> moves = z.getMoves();
                z.movePiece(moves.get(r.nextInt(moves.size())));
            }
        }
        System.out.printf("Zobrist: %d posicions diferents, cap col·lisió%n", seen.size());
    }

    /** Primer pas legal de la pedra de (x, y). */
    private static Move stepFrom(GameStatus s, int x, int y) {
        for (Move m : s.getMoves()) {
            if (!m.isExplosion() && m.getFromX() == x && m.getFromY() == y) {
                return m;
            }
        }
        throw new IllegalStateException("cap pas des de (" + x + ", " + y + ")");
    }
}
