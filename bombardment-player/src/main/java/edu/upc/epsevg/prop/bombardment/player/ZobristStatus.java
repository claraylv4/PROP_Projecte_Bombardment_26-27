package edu.upc.epsevg.prop.bombardment.player;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerType;

/**
 * Posició del joc que manté un hash Zobrist de 64 bits del tauler i del jugador que mou, i que serveix de clau per a
 * la taula de transposició. El hash s'actualitza a cada jugada sense recórrer tot el tauler. Cada casella i color té
 * un número aleatori fix, i el hash és la XOR dels números de totes les pedres, més un número per al torn.
 *
 * <p>Amb el tauler 8x8, manté també un bitboard per a cada color (un bit per casella), que l'heurística i la
 * quiescence fan servir per comptar veïnes ràpidament. Mateixes regles que {@link GameStatus}.
 */
public class ZobristStatus extends GameStatus {

    /** Mida màxima del tauler: les caselles es numeren igual sigui quina sigui la mida real. */
    private static final int MAX = 16;
    /** Llavor fixa dels números aleatoris, perquè els hashos siguin reproduïbles. */
    private static final long SEED = 20261224L;
    /** Número aleatori de cada casella i color: Z[casella][0] per a PLAYER1 i Z[casella][1] per a PLAYER2. */
    private static final long[][] Z = new long[MAX * MAX][2];
    /** Número aleatori que s'afegeix al hash quan mou PLAYER2. */
    private static final long TURN;

    static {
        Random r = new Random(SEED);
        for (int i = 0; i < MAX * MAX; i++) {
            Z[i][0] = r.nextLong();
            Z[i][1] = r.nextLong();
        }
        TURN = r.nextLong();
    }

    private long hash;
    /** Bitboards de PLAYER1 i PLAYER2, amb un bit per casella. Només s'usen amb el tauler 8x8; si no, valen 0. */
    long bboard1, bboard2;

    /** Calcula els bitboards {@code bboard1} i {@code bboard2} des de zero a partir del tauler. Si n != 8, els deixa a 0. */
    private void computeBitboards() {
        bboard1 = 0;
        bboard2 = 0;
        if (n != 8) {
            return;
        }
        for (int i = 0; i < 64; i++) {
            if (cells[i] == 1) {
                bboard1 = setBit(bboard1, 1L << i);
            } else if (cells[i] == -1) {
                bboard2 = setBit(bboard2, 1L << i);
            }
        }
    }

    private static long setBit(long board, long bit) {
        if ((board & bit) == 0) {
            board = board ^ bit;
        }
        return board;
    }

    private static long clearBit(long board, long bit) {
        if ((board & bit) != 0) {
            board = board ^ bit;
        }
        return board;
    }

    private static long toggleBit(long board, long bit) {
        if ((board & bit) == 0) {
            board = setBit(board, bit);
        } else {
            board = clearBit(board, bit);
        }
        return board;
    }

    private static long bitAt(int x, int y) {
        int index = y * 8 + x;
        return 1L << index;
    }

    /** Crea una còpia de la posició {@code s} i en calcula el hash i els bitboards des de zero. */
    public ZobristStatus(GameStatus s) {
        super(s);
        hash = computeHash();
        computeBitboards();
    }

    /** Crea una còpia de la posició {@code s}, amb el seu hash i els seus bitboards, sense recalcular-los. */
    public ZobristStatus(ZobristStatus s) {
        super(s);
        hash = s.hash;
        bboard1 = s.bboard1;
        bboard2 = s.bboard2;
    }

    /** Retorna el hash de la posició: el tauler i el jugador que mou. */
    public long getHash() {
        return hash;
    }

    /**
     * Calcula el hash des de zero: fa la XOR dels números de {@code Z} de totes les pedres del tauler, i hi afegeix
     * {@code TURN} si mou PLAYER2.
     */
    public long computeHash() {
        long h = 0L;
        int n = getSize();
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                int v = getPos(x, y);
                if (v != 0) {
                    h = h ^ Z[index(x, y)][colorIndex(v)];
                }
            }
        }
        if (getCurrentPlayer() == PlayerType.PLAYER2) {
            h = h ^ TURN;
        }
        return h;
    }

    /**
     * Posa el valor {@code v} a la casella (x, y), com GameStatus, i actualitza el hash i els bitboards: treu la pedra
     * que hi havia i hi afegeix la nova.
     */
    @Override
    protected void setCell(int x, int y, int v) {
        int old = getPos(x, y);
        if (old != 0) {
            hash = hash ^ Z[index(x, y)][colorIndex(old)];
        }
        super.setCell(x, y, v);
        if (n == 8) {
            long bit = 1L << (y * 8 + x);
            bboard1 = clearBit(bboard1, bit);
            bboard2 = clearBit(bboard2, bit);
            if (v == 1) {
                bboard1 = setBit(bboard1, bit);
            } else if (v == -1) {
                bboard2 = setBit(bboard2, bit);
            }
        }
        if (v != 0) {
            hash = hash ^ Z[index(x, y)][colorIndex(v)];
        }
    }

    /**
     * Fa la jugada {@code m}, que ha de ser legal, i passa el torn. Actualitza el tauler, el hash, els bitboards, els
     * comptadors de pedres, el final de partida i la darrera jugada, igual que GameStatus.movePiece però sense
     * comprovar la legalitat.
     */
    @Override
    public void movePiece(Move m) {
        int colorJo = currentPlayer.getColor();
        int fx = m.getFromX(), fy = m.getFromY();
        long h = hash;
        if (m.isExplosion()) {
            for (int yy = Math.max(0, fy - 1); yy <= Math.min(n - 1, fy + 1); yy++) {
                for (int xx = Math.max(0, fx - 1); xx <= Math.min(n - 1, fx + 1); xx++) {
                    int i = yy * n + xx;
                    int v = cells[i];
                    if (v != 0) {
                        h = h ^ Z[index(xx, yy)][colorIndex(v)];
                        cells[i] = 0;
                        if (v == 1) {
                            stones1--;
                        } else {
                            stones2--;
                        }
                        if (n == 8) {
                            long bit = 1L << i;
                            bboard1 = clearBit(bboard1, bit);
                            bboard2 = clearBit(bboard2, bit);
                        }
                    }
                }
            }
            if (stones1 == 0 && stones2 == 0) {
                gameOver = true;
                winner = null;
            } else if (stones1 == 0) {
                gameOver = true;
                winner = PlayerType.PLAYER2;
            } else if (stones2 == 0) {
                gameOver = true;
                winner = PlayerType.PLAYER1;
            }
        } else {
            int tx = m.getToX(), ty = m.getToY();
            int index_colorJo = colorIndex(colorJo);
            h = h ^ Z[index(fx, fy)][index_colorJo] ^ Z[index(tx, ty)][index_colorJo];
            cells[fy * n + fx] = 0;
            cells[ty * n + tx] = (byte) colorJo;
            if (n == 8) {
                long fromBit = bitAt(fx, fy);
                long toBit = bitAt(tx, ty);
                if (colorJo == 1) {
                    bboard1 = toggleBit(bboard1, fromBit);
                    bboard1 = toggleBit(bboard1, toBit);
                } else {
                    bboard2 = toggleBit(bboard2, fromBit);
                    bboard2 = toggleBit(bboard2, toBit);
                }
            }
            if (ty == getGoalRow(currentPlayer)) {
                gameOver = true;
                winner = currentPlayer;
            }
        }
        lastMove = m;
        plies++;
        currentPlayer = currentPlayer.opposite();
        hash = h ^ TURN;
    }

    /**
     * Retorna les jugades legals de qui mou, en el mateix ordre que GameStatus.getMoves: primer els passos i després
     * les explosions. Si la partida s'ha acabat, retorna una llista buida.
     */
    @Override
    public List<Move> getMoves() {
        if (gameOver) {
            return new ArrayList<>();
        }
        List<Move> res = new ArrayList<>(64);
        int colorJo = currentPlayer.getColor(), dy = currentPlayer.forward();
        for (int y = 0; y < n; y++) {
            int ty = y + dy;
            if (ty < 0 || ty >= n) {
                continue;
            }
            for (int x = 0; x < n; x++) {
                if (cells[y * n + x] != colorJo) {
                    continue;
                }
                for (int dx = -1; dx <= 1; dx++) {
                    int tx = x + dx;
                    if (tx >= 0 && tx < n && cells[ty * n + tx] == 0) {
                        res.add(Move.step(x, y, tx, ty));
                    }
                }
            }
        }
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] == colorJo) {
                res.add(Move.explosion(i%n, i/n));
            }
        }
        return res;
    }

    /**
     * Retorna una còpia de la posició amb el torn passat al rival, sense fer cap jugada. A la còpia,
     * {@code getLastMove()} retorna null.
     */
    ZobristStatus nullMove() {
        ZobristStatus c = new ZobristStatus(this);
        c.currentPlayer = currentPlayer.opposite();
        c.hash = c.hash ^ TURN;
        c.lastMove = null;
        return c;
    }

    /** Retorna l'array del tauler, amb una casella per posició (índex y * n + x). */
    byte[] cells() {
        return cells;
    }

    /** Retorna l'índex de la casella (x, y) a la taula {@code Z}. */
    private static int index(int x, int y) {
        return y * MAX + x;
    }

    /** Retorna 0 per a PLAYER1 i 1 per a PLAYER2. */
    private static int colorIndex(int v) {
        if (v == 1) {
            return 0;
        }
        return 1;
    }
}