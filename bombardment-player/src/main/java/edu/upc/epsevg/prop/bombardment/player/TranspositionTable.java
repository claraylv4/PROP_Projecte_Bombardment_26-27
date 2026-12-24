package edu.upc.epsevg.prop.bombardment.player;

import java.util.Arrays;

import edu.upc.epsevg.prop.bombardment.Move;

/**
 * Taula de transposició: guarda el que la cerca ha après de cada posició (valor, de quin tipus és,
 * amb quina profunditat es va calcular i la millor jugada), indexada pel hash Zobrist de {@link ZobristStatus}.
 *
 * <p>Implementada amb arrays paral·lels (una posició i en cada array és una entrada) en lloc d'un objecte
 * per entrada: ocupa menys memòria i és més ràpida per al recol·lector d'escombraries.
 *
 * <p>La millor jugada es guarda codificada com un {@code int}, no com un objecte {@link Move}. Si s'hi
 * guarden objectes, cada Move sobreviu prou per passar a la zona "vella" del heap; quan després és
 * reemplaçat ja és escombraria vella, que el recol·lector Serial (el que fa servir la JVM amb una sola CPU)
 * només allibera amb una neteja completa. Aquestes neteges completes aturaven el jugador més de 100 ms
 * cada ~50 partides (HUNG). Amb només arrays de primitius, els Move moren joves i això no passa.
 *
 * <p>La taula només guarda i retorna informació. MyPlayer decideix què guarda, com ajusta els valors
 * i com utilitza les dades que llegeix.
 */
public class TranspositionTable {

    /** Entrada buida (valor per defecte dels arrays de Java, per això és 0). */
    public static final byte NONE = 0;
    /** El valor és exacte: va quedar entre l'alfa i la beta originals. */
    public static final byte EXACT = 1;
    /** Cota inferior: hi va haver tall (el valor real és com a mínim aquest). */
    public static final byte LOWER = 2;
    /** Cota superior: cap jugada va millorar la cota original (el valor real és com a màxim aquest). */
    public static final byte UPPER = 3;

    /** Nombre total de posicions que pot contenir la taula. */
    private final int numberOfEntries;

    /**
     * Màscara usada per transformar el hash llarg en una posició vàlida de l'array.
     * Si la taula té 1.024 entrades, aquesta màscara només conserva els 10 bits baixos del hash.
     */
    private final int indexMask;

    /** Codi de "cap jugada" (per exemple, un node sense fills). Cap jugada real s'ha de codificar com a 0. */
    private static final int NO_MOVE = 0;
    /** Cada coordenada del tauler té un valor entre 0 i 15. */
    private static final int COORDINATE_BASE = 16;
    /** Valors utilitzats per col·locar cada coordenada en una posició del codi. */
    private static final int FROM_X_PLACE_VALUE = COORDINATE_BASE * COORDINATE_BASE * COORDINATE_BASE;
    private static final int FROM_Y_PLACE_VALUE = COORDINATE_BASE * COORDINATE_BASE;
    private static final int TO_X_PLACE_VALUE = COORDINATE_BASE;
    /** Els codis d'explosió comencen per aquest valor; els codis de pas són menors. */
    private static final int EXPLOSION_CODE_START = FROM_X_PLACE_VALUE * COORDINATE_BASE;

    /** Arrays paral·lels: l'entrada i és (keys[i], values[i], depths[i], flags[i], moves[i]). */
    private final long[] keys;
    private final int[] values;
    private final byte[] depths;
    private final byte[] flags;
    private final int[] moves;      // jugada codificada amb encode(); NO_MOVE si no n'hi ha

    /**
     * Límit de mida: cada entrada ocupa 18 bytes (key 8 + value 4 + depth 1 + flag 1 + jugada codificada 4),
     * així que 2^24 entrades són ~300 MB, ja prop del que és raonable amb -Xmx1g.
     * Mides pensades per al jugador: 2^20 (~19 MB) o 2^22 (~75 MB).
     */
    private static final int MAX_ENTRIES = 1 << 24;

    /**
     * @param numberOfEntries nombre d'entrades de la taula. Ha de ser una potència de 2, com a màxim 2^24.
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

        // Els arrays de Java comencen a 0 / null: tots els flags a NONE, la taula comença buida.
        this.keys = new long[numberOfEntries];
        this.values = new int[numberOfEntries];
        this.depths = new byte[numberOfEntries];
        this.flags = new byte[numberOfEntries];
        this.moves = new int[numberOfEntries];
    }

    /**
     * Busca la posició amb hash {@code key}.
     *
     * @return l'índex de l'entrada si és d'aquesta posició (mateixa key i no buida), o -1 si no n'hi ha.
     *         Amb l'índex es llegeixen els camps amb {@link #getValue}, {@link #getDepth}, etc.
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
     * Guarda el resultat d'un node. Estratègia de reemplaçament: reemplaçar sempre (la nova entrada
     * substitueix la que hi hagués a la casella).
     *
     * @param depth profunditat restant amb què s'ha calculat el valor
     * @param value valor (ja ajustat si és de victòria: això ho fa MyPlayer)
     * @param flag  EXACT, LOWER o UPPER
     * @param best  millor jugada trobada (per ordenar primer la propera vegada); pot ser null
     */
    public void store(long key, int depth, int value, byte flag, Move best) {
        int i = index(key);
        keys[i] = key;
        values[i] = value;
        depths[i] = (byte) depth;   // cap en un byte: MAX_DEPTH = 64
        flags[i] = flag;
        if (best == null) {
            moves[i] = NO_MOVE;
        } else {
            moves[i] = encode(best);
        }
    }

    /** Buida la taula (per exemple si canvia el jugador "jo", perquè els valors són des del seu punt de vista). */
    public void clear() {
        Arrays.fill(flags, NONE);   // n'hi ha prou: una entrada amb flag NONE es considera buida
        // No cal buidar moves: getMove només es crida amb un índex que find() ha validat, i find() ja
        // rebutja les entrades amb flag NONE. A més, store() sempre sobreescriu moves[i] junt amb el flag,
        // així que una jugada vella mai no es pot llegir. I com que són ints, no hi ha objectes per alliberar.
    }

    /** Nombre d'entrades de la taula (per a estadístiques, p.ex. el percentatge d'ocupació). */
    public int size() {
        return numberOfEntries;
    }

    /** Valor guardat a l'entrada indicada per {@link #find}. */
    public int getValue(int i) {
        return values[i];
    }

    /** Profunditat restant amb què es va calcular l'entrada indicada. */
    public int getDepth(int i) {
        return depths[i];
    }

    /** Tipus de valor de l'entrada indicada: EXACT, LOWER o UPPER. */
    public byte getFlag(int i) {
        return flags[i];
    }

    /**
     * Millor jugada de l'entrada indicada. Pot ser null. Es crea un Move nou a cada crida: és un objecte
     * de vida curta (només es fa servir per ordenar), que el recol·lector allibera barat.
     */
    public Move getMove(int i) {
        int code = moves[i];
        if (code == NO_MOVE) {
            return null;
        }
        return decode(code);
    }

    /**
     * Codifica les coordenades de la jugada en un únic enter. Cada coordenada ocupa una posició
     * de base 16, i els codis d'explosió comencen a {@link #EXPLOSION_CODE_START}.
     */
    static int encode(Move m) {
        int fromX = m.getFromX();
        int fromY = m.getFromY();
        int code = fromX * FROM_X_PLACE_VALUE + fromY * FROM_Y_PLACE_VALUE;

        if (m.isExplosion()) {
            return code + EXPLOSION_CODE_START;
        }

        int toX = m.getToX();
        int toY = m.getToY();
        code = code + toX * TO_X_PLACE_VALUE + toY;
        return code;
    }

    /** Recupera la jugada guardada a partir del codi creat per {@link #encode}. */
    static Move decode(int code) {
        boolean isExplosion = code >= EXPLOSION_CODE_START;
        int moveCoordinates = code;

        if (isExplosion) {
            moveCoordinates = moveCoordinates - EXPLOSION_CODE_START;
        }

        int fromX = moveCoordinates / FROM_X_PLACE_VALUE;
        int fromY = (moveCoordinates / FROM_Y_PLACE_VALUE) % COORDINATE_BASE;

        if (isExplosion) {
            return Move.explosion(fromX, fromY);
        }

        int toX = (moveCoordinates / TO_X_PLACE_VALUE) % COORDINATE_BASE;
        int toY = moveCoordinates % COORDINATE_BASE;
        return Move.step(fromX, fromY, toX, toY);
    }

    /** Casella de la taula on va el hash key. */
    private int index(long key) {
        return (int) (key & indexMask);
    }

    /** Comprova si el nombre només es pot dividir entre 2 fins arribar a 1. */
    private static boolean isPowerOfTwo(int number) {
        int remaining = number;
        while (remaining > 1) {
            if (remaining % 2 != 0) {
                return false;
            }
            remaining = remaining / 2;
        }
        return true;
    }
}