package edu.upc.epsevg.prop.bombardment.player;

import java.util.Random;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerType;

/**
 * GameStatus que manté un hash Zobrist de 64 bits de la posició (tauler + qui mou), actualitzat
 * incrementalment a cada jugada. Serveix de clau per a la taula de transposició.
 *
 * <p>Què es REUTILITZA de GameStatus sense tocar-ho (s'hereta tal qual): getMoves, isLegal, getPos,
 * getSize, getCurrentPlayer, isGameOver, getWinner, getStoneCount, getGoalRow, explosionBalance, ...
 * La lògica del joc és la mateixa; aquí només s'hi afegeix el hash.
 *
 * <p>Què es SOBREESCRIU:
 * <ul>
 * <li>{@link #setCell}: l'únic lloc on canvia una casella (el criden els passos i les explosions de movePiece).</li>
 * <li>{@link #movePiece}: perquè el torn canvia a movePiece sense passar per setCell.</li>
 * </ul>
 *
 * <p>Què s'AFEGEIX: el camp hash, els constructors, {@link #getHash} i {@link #computeHash}.
 */
public class ZobristStatus extends GameStatus {

    /** Mida màxima del tauler: l'índex de casella (y * MAX + x) no depèn de la mida real. */
    private static final int MAX = 16;

    /**
     * Un número aleatori per a cada casella i color: Z[casella][0] = pedra de PLAYER1 (color 1),
     * Z[casella][1] = pedra de PLAYER2 (color -1). És static: el comparteixen totes les posicions.
     */
    private static final long[][] Z = new long[MAX * MAX][2];

    /** Número aleatori que s'afegeix (XOR) al hash quan mou PLAYER2. */
    private static final long TURN;

    static {
        // TODO: omplir Z i TURN amb new Random(llavor fixa).nextLong(). Una llavor fixa fa que els
        //       hashos (i per tant les proves) siguin reproduïbles.
        TURN = 0L; // TODO: substituir pel valor aleatori
    }

    /** Hash de la posició actual. */
    private long hash;

    /**
     * Per a l'arrel: el motor ens passa un GameStatus normal. super(s) copia el tauler, el torn, etc.
     * Els constructors de GameStatus NO criden setCell, així que el hash s'ha de calcular aquí sencer.
     */
    public ZobristStatus(GameStatus s) {
        super(s);
        // TODO: hash = computeHash();
    }

    /**
     * Per als fills a la cerca: copia la posició i el hash del pare, sense recalcular-lo.
     * (Java tria aquest constructor, el més específic, quan li passes un ZobristStatus.)
     */
    public ZobristStatus(ZobristStatus s) {
        super(s);
        // TODO: copiar el hash de s
    }

    /** Hash de la posició (tauler + qui mou). */
    public long getHash() {
        return hash;
    }

    /**
     * Calcula el hash des de zero recorrent tot el tauler: XOR de Z de cada pedra, més TURN si mou PLAYER2.
     * El fa servir el constructor des de GameStatus, i també els tests per comprovar que el hash
     * incremental coincideix amb aquest.
     */
    public long computeHash() {
        long h = 0L;
        // TODO: per a cada casella (x, y) del tauler (getSize()), si hi ha pedra (getPos(x, y) != 0),
        //       h ^= Z[index(x, y)][colorIndex(...)]
        // TODO: si mou PLAYER2, h ^= TURN
        return h;
    }

    /**
     * Mateix comportament que GameStatus (cal cridar super.setCell perquè es mantinguin les caselles
     * i els comptadors de pedres), però actualitzant també el hash.
     */
    @Override
    protected void setCell(int x, int y, int v) {
        // TODO: mirar què hi ha ARA a la casella (abans de super, després ja estarà sobreescrit)
        //       i, si hi ha una pedra, treure-la del hash amb XOR
        super.setCell(x, y, v);
        // TODO: si v != 0, posar la pedra nova al hash amb XOR
    }

    /**
     * super.movePiece aplica la jugada (crida setCell per a cada casella que canvia, i per tant el hash
     * de les pedres ja s'actualitza sol) i passa el torn. Només falta reflectir el canvi de torn.
     */
    @Override
    public void movePiece(Move m) {
        super.movePiece(m);
        // TODO: canvi de torn al hash
    }

    /** Índex de la casella (x, y) a Z. */
    private static int index(int x, int y) {
        return y * MAX + x;
    }

    /** Columna de Z per al color d'una pedra: 1 (PLAYER1) → 0, -1 (PLAYER2) → 1. */
    private static int colorIndex(int v) {
        // TODO
        return 0;
    }
}
