package edu.upc.epsevg.prop.bombardment.player;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import java.util.List;
import java.util.Random;

/** Funcions auxiliars per als tests: posicions aleatòries reproduïbles i posicions mirall. */
final class TestUtils {

    private TestUtils() {
    }

    /**
     * Posició 8x8 a partir de la inicial amb fins a {@code plies} jugades aleatòries (llavor fixa → reproduïble).
     * Evita les jugades que acaben la partida, perquè volem posicions on encara es juga.
     */
    static GameStatus randomPosition(int seed, int plies) {
        Random r = new Random(seed);
        GameStatus s = new GameStatus(8);
        for (int i = 0; i < plies; i++) {
            List<Move> moves = s.getMoves();
            GameStatus next = null;
            for (int tries = 0; tries < moves.size() && next == null; tries++) {
                GameStatus c = new GameStatus(s);
                c.movePiece(moves.get(r.nextInt(moves.size())));
                if (!c.isGameOver()) {
                    next = c;
                }
            }
            if (next == null) {
                break;
            }
            s = next;
        }
        return s;
    }

    /** Tauler girat verticalment i amb els colors canviats (i el torn també): la mateixa posició vista per l'altre. */
    static GameStatus mirror(GameStatus s) {
        int n = s.getSize();
        byte[][] b = new byte[n][n];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                b[n - 1 - y][x] = (byte) -s.getPos(x, y);
            }
        }
        return new GameStatus(b, s.getCurrentPlayer().opposite());
    }
}
