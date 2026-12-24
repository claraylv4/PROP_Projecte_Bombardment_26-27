package edu.upc.epsevg.prop.bombardment.player;

import java.util.Random;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerType;

/**
 * GameStatus que manté un hash Zobrist de 64 bits de la posició (tauler + qui mou), actualitzat
 * incrementalment a cada jugada. Serveix de clau per a la taula de transposició.
 *
 * <p>Què es REUTILITZA de GameStatus sense tocar-ho. Inclou getMoves, isLegal, getPos,
 * getSize, getCurrentPlayer, isGameOver, getWinner, getStoneCount, getGoalRow, explosionBalance, ...
 * La lògica del joc és la mateixa només s'afegeix el hash.
 *
 * <p>Què es sobreescriu
 * <ul>
 * <li>{@link #setCell}, l'únic lloc on canvia una casella (el criden els passos i les explosions de movePiece).</li>
 * <li>{@link #movePiece}, perquè el torn canvia a movePiece sense passar per setCell.</li>
 * </ul>
 *
 * <p>Què s'afegeix el camp hash, els constructors, {@link #getHash} i {@link #computeHash}.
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
     * Per a l'arrel, el motor ens passa un GameStatus normal. super(s) copia el tauler, el torn i altres dades.
     * Els constructors de GameStatus NO criden setCell, així que el hash s'ha de calcular aquí sencer.
     */
    public ZobristStatus(GameStatus s) {
        super(s);
        hash = computeHash();
    }

    /**
     * Per als fills a la cerca, copia la posició i el hash del pare, sense recalcular-lo.
     * Java tria aquest constructor, el més específic, quan li passes un ZobristStatus.
     */
    public ZobristStatus(ZobristStatus s) {
        super(s);
        hash = s.hash;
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
        if (v != 0) {
            hash = hash ^ Z[index(x, y)][colorIndex(v)];
        }
    }

    /**
     * super.movePiece aplica la jugada (crida setCell per a cada casella que canvia, i per tant el hash
     * de les pedres ja s'actualitza sol) i passa el torn. Només falta reflectir el canvi de torn.
     */
    @Override
    public void movePiece(Move m) {
        super.movePiece(m);
        hash = hash ^ TURN;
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