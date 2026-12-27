package edu.upc.epsevg.prop.bombardment.player;

import java.util.Arrays;

import edu.upc.epsevg.prop.bombardment.Move;

/**
 * Taula de transposició que guarda, per a cada posició analitzada, el valor, el tipus de valor, la
 * profunditat amb què es va calcular i la millor jugada. S'indexa pel hash de {@link ZobristStatus}, i una entrada
 * nova sempre substitueix la que hi hagués a la mateixa posició de la taula.
 *
 * <p>Les entrades es guarden en arrays i la millor jugada codificada en un enter.
 */
public class TranspositionTable {

    /** Entrada buida. És 0 perquè és el valor inicial dels arrays. */
    public static final byte NONE = 0;
    /** Valor exacte. */
    public static final byte EXACT = 1;
    /** Cota inferior: hi va haver tall, i el valor real és com a mínim aquest. */
    public static final byte LOWER = 2;
    /** Cota superior: el valor real és com a màxim aquest. */
    public static final byte UPPER = 3;

    private final int numberOfEntries;
    /** Màscara que converteix un hash en una posició de la taula: en conserva els bits baixos. */
    private final int indexMask;

    // Codificació de les jugades en un enter. 
    private static final int NO_MOVE = 0;
    private static final int COORDINATE_BASE = 16;
    private static final int FROM_X_PLACE_VALUE = COORDINATE_BASE * COORDINATE_BASE * COORDINATE_BASE;
    private static final int FROM_Y_PLACE_VALUE = COORDINATE_BASE * COORDINATE_BASE;
    private static final int TO_X_PLACE_VALUE = COORDINATE_BASE;
    private static final int EXPLOSION_CODE_START = FROM_X_PLACE_VALUE * COORDINATE_BASE;

    // Arrays paral·lels: l'entrada i és (keys[i], values[i], depths[i], flags[i], moves[i]).
    private final long[] keys;
    private final int[] values;
    private final byte[] depths;
    private final byte[] flags;
    private final int[] moves;

    /** Nombre màxim d'entrades. Cada entrada ocupa 18 bytes: 2^24 entrades. */
    private static final int MAX_ENTRIES = 1 << 24;

    /**
     * Crea una taula buida amb {@code numberOfEntries} entrades.
     *
     * @param numberOfEntries nombre d'entrades: una potència de 2, entre 2 i 2^24
     * @throws IllegalArgumentException si la mida no és vàlida
     */
    public TranspositionTable(int numberOfEntries) {
        if (numberOfEntries < 2) {
            throw new IllegalArgumentException("La taula necessita com a mínim 2 entrades.");
        }
        if (numberOfEntries > MAX_ENTRIES) {
            throw new IllegalArgumentException("La taula és massa gran: " + numberOfEntries);
        }
        if (!isPowerOfTwo(numberOfEntries)) {
            throw new IllegalArgumentException("El nombre d'entrades ha de ser una potència de 2: " + numberOfEntries);
        }

        this.numberOfEntries = numberOfEntries;
        this.indexMask = numberOfEntries - 1;

        // tots els flags a NONE, la taula comença buida.
        this.keys = new long[numberOfEntries];
        this.values = new int[numberOfEntries];
        this.depths = new byte[numberOfEntries];
        this.flags = new byte[numberOfEntries];
        this.moves = new int[numberOfEntries];
    }

    /**
     * Busca la posició amb hash {@code key}. Retorna l'índex de la seva entrada o -1 si no està a la taula
     */
    public int find(long key) {
        int i = index(key);
        // Si la key no coincideix, és una altra posició que ha anat a parar a la mateixa casella.
        if (flags[i] != NONE && keys[i] == key) {
            return i;
        }
        return -1;
    }

    /**
     * Guarda el resultat d'un node a l'entrada de {@code key}, substituint la que hi hagués.
     *
     * @param key hash de la posició
     * @param depth profunditat restant amb què s'ha calculat el valor
     * @param value valor del node
     * @param flag tipus de valor: EXACT, LOWER o UPPER
     * @param best millor jugada trobada; pot ser null
     */
    public void store(long key, int depth, int value, byte flag, Move best) {
        int i = index(key);
        keys[i] = key;
        values[i] = value;
        depths[i] = (byte) depth;   
        flags[i] = flag;
        if (best == null) {
            moves[i] = NO_MOVE;
        } else {
            moves[i] = encode(best);
        }
    }

    /** Buida la taula: marca totes les entrades com a buides. */
    public void clear() {
        Arrays.fill(flags, NONE);   
    }

    /** Retorna el nombre d'entrades de la taula. */
    public int size() {
        return numberOfEntries;
    }

    /** Retorna el valor guardat a l'entrada {@code i}. */
    public int getValue(int i) {
        return values[i];
    }

    /** Retorna la profunditat que queda amb què es va calcular el valor de l'entrada {@code i}. */
    public int getDepth(int i) {
        return depths[i];
    }

    /** Retorna el tipus de valor de l'entrada {@code i}: EXACT, LOWER o UPPER. */
    public byte getFlag(int i) {
        return flags[i];
    }

    /** Retorna la millor jugada guardada a l'entrada {@code i}, o null si no n'hi ha. */
    public Move getMove(int i) {
        int code = moves[i];
        if (code == NO_MOVE) {
            return null;
        }
        return decode(code);
    }

    /**
     * Codifica la jugada {@code m} en un enter diferent de 0: cada coordenada ocupa una xifra en base 16, i als
     * codis d'explosió se'ls suma {@link #EXPLOSION_CODE_START}.
     */
    static int encode(Move m) {
        int fx = m.getFromX();
        int fy = m.getFromY();
        int code = fx * FROM_X_PLACE_VALUE + fy * FROM_Y_PLACE_VALUE;

        if (m.isExplosion()) {
            return code + EXPLOSION_CODE_START;
        }

        int tx = m.getToX();
        int ty = m.getToY();
        code = code + tx * TO_X_PLACE_VALUE + ty;
        return code;
    }

    /** Retorna la jugada corresponent al codi {@code code}. */
    static Move decode(int code) {
        boolean isExplosion = code >= EXPLOSION_CODE_START;
        int moveCoordinates = code;

        if (isExplosion) {
            moveCoordinates = moveCoordinates - EXPLOSION_CODE_START;
        }

        int fx = moveCoordinates/FROM_X_PLACE_VALUE;
        int fy = (moveCoordinates/FROM_Y_PLACE_VALUE)%COORDINATE_BASE;

        if (isExplosion) {
            return Move.explosion(fx, fy);
        }

        int tx = (moveCoordinates/TO_X_PLACE_VALUE)%COORDINATE_BASE;
        int ty = moveCoordinates%COORDINATE_BASE;
        return Move.step(fx, fy, tx, ty);
    }

    /** Retorna la posició de la taula on va l'entrada del hash {@code key}. */
    private int index(long key) {
        return (int) (key&indexMask);
    }

    /** Retorna cert si {@code number} és una potència de 2. */
    private static boolean isPowerOfTwo(int number) {
        int remaining = number;
        while (remaining > 1) {
            if (remaining%2 != 0) {
                return false;
            }
            remaining = remaining/2;
        }
        return true;
    }
}