package edu.upc.epsevg.prop.bombardment.player;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.PlayerType;

/**
 * Heurística: suma ponderada de 5 termes, tots calculats com "el que tinc jo menys el que té el rival".
 *
 * <ol>
 * <li><b>Material proporcional</b>: (meves - seves) / (meves + seves). Amb avantatge, un intercanvi 1x1
 * fa pujar el valor (8-7 → 7-6), i en desavantatge el fa baixar. Així la cerca busca sola els
 * intercanvis quan anem per davant i els evita (i corre) quan anem per darrere.</li>
 * <li><b>Amenaça d'explosió</b>: la millor {@code explosionBalance} positiva de cada bàndol. Recull el patró
 * "intrús contra un bloc" (les explosions 3x1 que van decidir les partides). Qui mou la compta sencera
 * (la pot fer ara); l'altre, a la meitat (el que mou encara hi pot respondre).</li>
 * <li><b>Fragilitat</b>: parelles de pedres pròpies que es toquen. Una pedra enganxada no pot esclatar
 * sense endur-se'n una de pròpia, i un sol intrús les amenaça totes dues.</li>
 * <li><b>Cursa</b>: jugades que falten a la pedra més avançada de cada bàndol, comptant qui mou.
 * Pesa més com menys pedres queden (als finals mana la cursa).</li>
 * <li><b>Avanç</b> (v0.8): files avançades des de la fila de sortida, sumades per a TOTES les pedres (no només la
 * més avançada, que és el que fallava a la cursa), més un bonus a les dues files abans de la meta, allà una pedra val
 * 100, una fila 10 i el bonus 60 i 120. Passat a la nostra escala (una pedra = 10): 1 per fila, bonus 6 i 12.
 * Amb {@code safeAdvance} el bonus només compta si cap pedra rival toca la pedra: una pedra
 * avançada que el rival pot fer esclatar no és una amenaça de debò.</li>
 * </ol>
 *
 * <p>Escala: amb el tauler ple, 1 pedra de diferència val {@code wMaterial} punts. El material i les
 * amenaces es multipliquen per {@code REF / total} perquè una pedra val més com menys en queden.
 */
public class Heuristic {

    /** Nombre de pedres de referència (posició inicial 8x8: 32). Només fixa l'escala. */
    private static final int REF = 32;
    /** Límit del marge de cursa: més enllà, la cursa ja està decidida i no cal que el valor creixi. */
    private static final int RACE_CAP = 5;
    /** Bonus d'avanç per fila dins de la zona final (les dues files abans de la meta): 6, després 12. */
    private static final int ADVANCE_ZONE_BONUS = 6;

    /** v1.0: bitboard dels veïns (sense la casella mateixa) de cada casella del 8x8 (bit y * 8 + x). */
    private static final long[] NEIGH = new long[64];

    static {
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                long m = 0;
                for (int yy = Math.max(0, y - 1); yy <= Math.min(7, y + 1); yy++) {
                    for (int xx = Math.max(0, x - 1); xx <= Math.min(7, x + 1); xx++) {
                        if (xx != x || yy != y) {
                            m |= 1L << (yy * 8 + xx);
                        }
                    }
                }
                NEIGH[y * 8 + x] = m;
            }
        }
    }

    /** Veïns de la casella sq del 8x8 (també per a {@code MyPlayer.tacticalMoves}). */
    static long neighbours(int sq) {
        return NEIGH[sq];
    }

    private final int wMaterial;
    private final int wThreat;
    private final int wFragility;
    private final int wRace;
    private final int wAdvance;
    private final boolean safeAdvance;

    /**
     * Pesos per defecte (10, 0, 2, 0): material i fragilitat; amenaça i cursa desactivades.
     * Triats amb les ablacions contra profe1 (prova-50, 100 partides per variant; vegeu doc/registre.md):
     * <ul>
     * <li>v0.3 (sense ordenació): per defecte 31,5%; només material 29,0%; + amenaça (8) 26,0%; + cursa (20) 15,0%.</li>
     * <li>v0.6 (amb l'ordenació de la v0.4): per defecte 54,5%; només material 33,5%; + amenaça (8) 46,0%;
     * + amenaça (3) 55,5%; + cursa (5) 37,0%.</li>
     * </ul>
     */
    public Heuristic() {
        this(0, false);
    }

    /** Pesos per defecte (10, 0, 2, 0) més el terme d'avanç (v0.8). {@code wAdvance} = 0: sense avanç. */
    public Heuristic(int wAdvance, boolean safeAdvance) {
        this(10, 0, 2, 0, wAdvance, safeAdvance);
    }

    /** Pes 0 = terme desactivat (per a l'ablació). Sense avanç. */
    public Heuristic(int wMaterial, int wThreat, int wFragility, int wRace) {
        this(wMaterial, wThreat, wFragility, wRace, 0, false);
    }

    /** Tots els pesos. Pes 0 = terme desactivat. */
    public Heuristic(int wMaterial, int wThreat, int wFragility, int wRace, int wAdvance, boolean safeAdvance) {
        this.wMaterial = wMaterial;
        this.wThreat = wThreat;
        this.wFragility = wFragility;
        this.wRace = wRace;
        this.wAdvance = wAdvance;
        this.safeAdvance = safeAdvance;
    }

    /** Valor de la posició des del punt de vista de {@code p}. Positiu = bo per a {@code p}. */
    public int evaluate(GameStatus s, PlayerType p) {
        if (s.isGameOver()) {
            PlayerType w = s.getWinner();
            return w == null ? 0 : (w == p ? MyPlayer.WIN : -MyPlayer.WIN);
        }
        int n = s.getSize();
        int me = p.getColor();
        boolean pMoves = s.getCurrentPlayer() == p;

        // Un sol recorregut del tauler per a tots els termes.
        int mine = 0, theirs = 0;
        int pairsMine = 0, pairsTheirs = 0;
        int bestBalMine = 0, bestBalTheirs = 0;   // només balanços positius: un de negatiu no amenaça res
        int distMine = Integer.MAX_VALUE, distTheirs = Integer.MAX_VALUE;
        int advMine = 0, advTheirs = 0;
        int goalMine = s.getGoalRow(p), goalTheirs = s.getGoalRow(p.opposite());

        // v1.0: amb bitboards (8x8), els veïns de cada pedra es compten amb dos bitCount; si no, amb l'array.
        if (n == 8 && s instanceof ZobristStatus) {
            ZobristStatus z = (ZobristStatus) s;
            long mineBB = me == 1 ? z.bb1 : z.bb2;
            long theirBB = me == 1 ? z.bb2 : z.bb1;
            for (long b = mineBB; b != 0; b &= b - 1) {
                int sq = Long.numberOfTrailingZeros(b);
                long nb = NEIGH[sq];
                int own = Long.bitCount(nb & mineBB);
                int opp = Long.bitCount(nb & theirBB);
                int dist = Math.abs(goalMine - (sq >>> 3));
                mine++;
                pairsMine += own;
                bestBalMine = Math.max(bestBalMine, opp - own - 1);
                distMine = Math.min(distMine, dist);
                advMine += advance(n, dist, opp > 0);
            }
            for (long b = theirBB; b != 0; b &= b - 1) {
                int sq = Long.numberOfTrailingZeros(b);
                long nb = NEIGH[sq];
                int own = Long.bitCount(nb & theirBB);
                int opp = Long.bitCount(nb & mineBB);
                int dist = Math.abs(goalTheirs - (sq >>> 3));
                theirs++;
                pairsTheirs += own;
                bestBalTheirs = Math.max(bestBalTheirs, opp - own - 1);
                distTheirs = Math.min(distTheirs, dist);
                advTheirs += advance(n, dist, opp > 0);
            }
        } else {
        byte[] c;
        if (s instanceof ZobristStatus) {
            c = ((ZobristStatus) s).cells();
        } else {
            c = new byte[n * n];
            for (int y = 0; y < n; y++) {
                for (int x = 0; x < n; x++) {
                    c[y * n + x] = (byte) s.getPos(x, y);
                }
            }
        }
        for (int y = 0; y < n; y++) {
            int y0 = y > 0 ? y - 1 : 0, y1 = y < n - 1 ? y + 1 : n - 1;
            int row = y * n;
            for (int x = 0; x < n; x++) {
                int v = c[row + x];
                if (v == 0) {
                    continue;
                }
                boolean isMine = v == me;
                int x0 = x > 0 ? x - 1 : 0, x1 = x < n - 1 ? x + 1 : n - 1;
                int own = 0, opp = 0;
                for (int yy = y0; yy <= y1; yy++) {
                    int r = yy * n;
                    for (int xx = x0; xx <= x1; xx++) {
                        int u = c[r + xx];
                        if (u == v) {
                            own++;
                        } else if (u != 0) {
                            opp++;
                        }
                    }
                }
                own--;
                int pairs = own;
                int bal = opp - own - 1;
                int dist = Math.abs((isMine ? goalMine : goalTheirs) - y);
                int adv = advance(n, dist, opp > 0);
                if (isMine) {
                    mine++;
                    pairsMine += pairs;
                    bestBalMine = Math.max(bestBalMine, bal);
                    distMine = Math.min(distMine, dist);
                    advMine += adv;
                } else {
                    theirs++;
                    pairsTheirs += pairs;
                    bestBalTheirs = Math.max(bestBalTheirs, bal);
                    distTheirs = Math.min(distTheirs, dist);
                    advTheirs += adv;
                }
            }
        }
        }
        int total = mine + theirs;

        // 1. Material proporcional.
        int material = wMaterial * (mine - theirs) * REF / total;

        // 2. Amenaces: qui mou compta x2 i l'altre x1 (= sencera i meitat). Mateixa escala que el material.
        int threatRaw = pMoves ? 2 * bestBalMine - bestBalTheirs : bestBalMine - 2 * bestBalTheirs;
        int threat = wThreat * threatRaw * REF / (2 * total);

        // 3. Fragilitat.
        int fragility = -wFragility * (pairsMine - pairsTheirs) / 2;

        // 4. Cursa. Si mou p, guanya la cursa amb distMine <= distTheirs; si no, necessita distMine < distTheirs.
        //    margin = 2·(distTheirs - distMine) ± 1: positiu si p guanya la cursa, i antisimètric.
        int margin = 2 * (distTheirs - distMine) + (pMoves ? 1 : -1);
        margin = Math.max(-2 * RACE_CAP, Math.min(2 * RACE_CAP, margin));
        int race = wRace * margin * (REF / 2) / total;

        // 5. Avanç (sense escalar pel nombre de pedres, com a profe1).
        int advance = wAdvance * (advMine - advTheirs);

        return material + threat + fragility + race + advance;
    }

    /**
     * Valor d'avanç d'una pedra a {@code dist} files de la seva meta: les files que ja ha avançat
     * (r = n - 1 - dist), més el bonus de la zona final si hi és. Taula 8x8 (r = 0..6): 0, 1, 2, 3, 4, 11, 18.
     * Amb {@code safeAdvance}, una pedra que toca alguna pedra rival ({@code touched}) no rep el bonus.
     */
    private int advance(int n, int dist, boolean touched) {
        int r = n - 1 - dist;
        int v = r;
        if (r >= n - 3 && !(safeAdvance && touched)) {
            v += ADVANCE_ZONE_BONUS * (r - (n - 4));
        }
        return v;
    }
}
