package edu.upc.epsevg.prop.bombardment.player;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerType;

/**
 * GameStatus que manté un hash Zobrist de 64 bits de la posició (tauler + qui mou), actualitzat
 * incrementalment a cada jugada. Serveix de clau per a la taula de transposició.
 *
 * <p>Què es REUTILITZA de GameStatus sense tocar-ho: isLegal, getPos, getSize, getCurrentPlayer, isGameOver,
 * getWinner, getStoneCount, getGoalRow, explosionBalance, ... Les regles del joc són les mateixes.
 *
 * <p>Què es sobreescriu
 * <ul>
 * <li>{@link #setCell}, l'únic lloc de GameStatus on canvia una casella: hi manté el hash i els bitboards.</li>
 * <li>{@link #movePiece} (v1.0): fa la jugada directament sobre el tauler, sense isLegal ni setCell, i hi
 * actualitza el hash, els bitboards i el torn. A la v0.7–v0.9 cridava super.movePiece i només hi afegia el torn.</li>
 * <li>{@link #getMoves} (v1.0): el mateix ordre, amb la llista ja dimensionada.</li>
 * </ul>
 *
 * <p>Què s'afegeix: el camp hash, els bitboards bb1 i bb2, els constructors, {@link #getHash},
 * {@link #computeHash} i {@link #nullMove}.
 */
public class ZobristStatus extends GameStatus {

    /** Mida màxima del tauler. L'índex de casella (y * MAX + x) no depèn de la mida real. */
    private static final int MAX = 16;

    /** Llavor fixa perquè els hashos i les proves siguin reproduïbles. */
    private static final long SEED = 20261224L;

    /**
     * Hi ha un número aleatori per a cada casella i color. Z[casella][0] correspon a PLAYER1,
     * mentre que Z[casella][1] correspon a PLAYER2. És static perquè totes les posicions el comparteixin.
     */
    private static final long[][] Z = new long[MAX * MAX][2];

    /** Número aleatori que s'afegeix (XOR) al hash quan mou PLAYER2. */
    private static final long TURN;

    static {
        Random r = new Random(SEED);
        for (int i = 0; i < MAX * MAX; i++) {
            Z[i][0] = r.nextLong();
            Z[i][1] = r.nextLong();
        }
        TURN = r.nextLong();
    }

    /** Hash de la posició actual. */
    private long hash;

    /**
     * v1.0: bitboards de PLAYER1 i PLAYER2, un bit per casella (bit y * 8 + x). Només amb n == 8; si no, queden a 0
     * i l'heurística fa servir l'array. Es mantenen a setCell i a movePiece.
     */
    long bb1, bb2;

    private void computeBitboards() {
        bb1 = 0;
        bb2 = 0;
        if (n != 8) {
            return;
        }
        for (int i = 0; i < 64; i++) {
            if (cells[i] == 1) {
                bb1 |= 1L << i;
            } else if (cells[i] == -1) {
                bb2 |= 1L << i;
            }
        }
    }

    /**
     * Per a l'arrel, el motor ens passa un GameStatus normal. super(s) copia el tauler, el torn i altres dades.
     * Els constructors de GameStatus NO criden setCell, així que el hash s'ha de calcular aquí sencer.
     */
    public ZobristStatus(GameStatus s) {
        super(s);
        hash = computeHash();
        computeBitboards();
    }

    /**
     * Per als fills a la cerca, copia la posició i el hash del pare, sense recalcular-lo.
     * Java tria aquest constructor, el més específic, quan li passes un ZobristStatus.
     */
    public ZobristStatus(ZobristStatus s) {
        super(s);
        hash = s.hash;
        bb1 = s.bb1;
        bb2 = s.bb2;
    }

    /** Hash de la posició (tauler + qui mou). */
    public long getHash() {
        return hash;
    }

    /**
     * Calcula el hash des de zero recorrent tot el tauler. Combina Z de cada pedra i afegeix TURN si mou PLAYER2.
     * El fa servir el constructor des de GameStatus, i també els tests per comprovar que el hash
     * incremental coincideix amb aquest.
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
     * Mateix comportament que GameStatus (cal cridar super.setCell perquè es mantinguin les caselles
     * i els comptadors de pedres), però actualitzant també el hash.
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
            bb1 &= ~bit;
            bb2 &= ~bit;
            if (v == 1) {
                bb1 |= bit;
            } else if (v == -1) {
                bb2 |= bit;
            }
        }
        if (v != 0) {
            hash = hash ^ Z[index(x, y)][colorIndex(v)];
        }
    }

    /**
     * super.movePiece aplica la jugada (crida setCell per a cada casella que canvia, i per tant el hash
     * de les pedres ja s'actualitza sol) i passa el torn. Només falta reflectir el canvi de torn.
     */
    /**
     * v1.0: fa la jugada directament sobre cells, sense isLegal ni setCell (a la v0.9 cridava super.movePiece).
     * Les jugades venen de getMoves, i per tant ja són legals. Manté el hash, els bitboards, els comptadors de pedres,
     * el final de partida, la darrera jugada, les jugades fetes i el torn, igual que GameStatus.movePiece
     * (ZobristTest ho compara amb GameStatus a totes les jugades de partides aleatòries).
     */
    @Override
    public void movePiece(Move m) {
        int me = currentPlayer.getColor();
        int fx = m.getFromX(), fy = m.getFromY();
        long h = hash;
        if (m.isExplosion()) {
            for (int yy = Math.max(0, fy - 1); yy <= Math.min(n - 1, fy + 1); yy++) {
                for (int xx = Math.max(0, fx - 1); xx <= Math.min(n - 1, fx + 1); xx++) {
                    int i = yy * n + xx;
                    int v = cells[i];
                    if (v != 0) {
                        h ^= Z[index(xx, yy)][colorIndex(v)];
                        cells[i] = 0;
                        if (v == 1) {
                            stones1--;
                        } else {
                            stones2--;
                        }
                        if (n == 8) {
                            bb1 &= ~(1L << i);
                            bb2 &= ~(1L << i);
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
            int ci = colorIndex(me);
            h ^= Z[index(fx, fy)][ci] ^ Z[index(tx, ty)][ci];
            cells[fy * n + fx] = 0;
            cells[ty * n + tx] = (byte) me;
            if (n == 8) {
                long d = (1L << (fy * 8 + fx)) | (1L << (ty * 8 + tx));
                if (me == 1) {
                    bb1 ^= d;
                } else {
                    bb2 ^= d;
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

    /** El mateix que GameStatus.getMoves (mateix ordre), però amb la llista ja dimensionada (no ha de créixer). */
    @Override
    public List<Move> getMoves() {
        if (gameOver) {
            return new ArrayList<>();
        }
        List<Move> res = new ArrayList<>(64);
        int me = currentPlayer.getColor(), dy = currentPlayer.forward();
        for (int y = 0; y < n; y++) {
            int ty = y + dy;
            if (ty < 0 || ty >= n) {
                continue;
            }
            for (int x = 0; x < n; x++) {
                if (cells[y * n + x] != me) {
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
            if (cells[i] == me) {
                res.add(Move.explosion(i % n, i / n));
            }
        }
        return res;
    }

    /** Null move: la mateixa posició amb el torn canviat. getLastMove() == null marca que s'ha passat el torn. */
    ZobristStatus nullMove() {
        ZobristStatus c = new ZobristStatus(this);
        c.currentPlayer = currentPlayer.opposite();
        c.hash ^= TURN;
        c.lastMove = null;
        return c;
    }

    /** Accés directe al tauler (index = y * n + x), per a l'heurística quan n != 8. */
    byte[] cells() {
        return cells;
    }

    /** Índex de la casella (x, y) a Z. */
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