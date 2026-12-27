package edu.upc.epsevg.prop.bombardment.player;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.PlayerType;

/**
 * Avalua una posició des del punt de vista d'un jugador amb una suma ponderada de cinc termes, cadascun calculat
 * com "el que tinc jo menys el que té el rival". Un pes 0 desactiva el terme.
 *
 * <p>El material compara el nombre de pedres de cada bàndol en proporció a les que queden, de manera que la mateixa
 * diferència val més com menys pedres hi ha. L'amenaça és el millor balanç d'explosió de cada bàndol, i compta el
 * doble per a qui mou. La fragilitat penalitza les parelles de pedres pròpies que es toquen. La cursa compara les
 * jugades que falten a la pedra més avançada de cada bàndol per arribar a la meta. L'avanç suma les files avançades
 * de totes les pedres, amb un bonus a les dues files abans de la meta.
 *
 * <p>Amb el tauler ple, una pedra de diferència val {@code wMaterial} punts.
 */
public class Heuristic {

    /** Nombre de pedres de la posició inicial 8x8: fixa l'escala del material i de l'amenaça. */
    private static final int REF = 32;
    /** Valor màxim del marge de la cursa. */
    private static final int RACE_CAP = 5;
    /** Bonus d'avanç de la zona final: aquest valor a la primera de les dues files i el doble a la segona. */
    private static final int ADVANCE_ZONE_BONUS = 6;
    /** Bitboard de les caselles veïnes de cada casella del tauler 8x8. */
    private static final long[] NEIGH = new long[64];

    static {
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                long veins = 0;
                for (int yy = Math.max(0, y - 1); yy <= Math.min(7, y + 1); yy++) {
                    for (int xx = Math.max(0, x - 1); xx <= Math.min(7, x + 1); xx++) {
                        if (xx != x || yy != y) {
                            veins |= 1L << (yy * 8 + xx);
                        }
                    }
                }
                NEIGH[y * 8 + x] = veins;
            }
        }
    }

    /** Retorna el bitboard de les caselles veïnes de la casella {@code square} d'un tauler 8x8, sense la mateixa casella. */
    static long neighbours(int square) {
        return NEIGH[square];
    }

    // Pes de cada terme (0 = desactivat). Amb safeAdvance, el bonus de la zona final no compta si el rival toca la pedra.
    private final int wMaterial;
    private final int wThreat;
    private final int wFragility;
    private final int wRace;
    private final int wAdvance;
    private final boolean safeAdvance;

    /** Crea l'heurística amb els pesos per defecte: material 10 i fragilitat 2, sense amenaça, cursa ni avanç. */
    public Heuristic() {
        this(0, false);
    }

    /**
     * Crea l'heurística amb els pesos per defecte (material 10 i fragilitat 2) i el terme d'avanç amb pes
     * {@code wAdvance}. Amb {@code safeAdvance}, el bonus de la zona final no compta per a les pedres que toca el rival.
     */
    public Heuristic(int wAdvance, boolean safeAdvance) {
        this(10, 0, 2, 0, wAdvance, safeAdvance);
    }

    /** Crea l'heurística amb els pesos de material, amenaça, fragilitat i cursa indicats, sense avanç. Pes 0 = terme desactivat. */
    public Heuristic(int wMaterial, int wThreat, int wFragility, int wRace) {
        this(wMaterial, wThreat, wFragility, wRace, 0, false);
    }

    /** Crea l'heurística amb tots els pesos indicats. Pes 0 = terme desactivat. */
    public Heuristic(int wMaterial, int wThreat, int wFragility, int wRace, int wAdvance, boolean safeAdvance) {
        this.wMaterial = wMaterial;
        this.wThreat = wThreat;
        this.wFragility = wFragility;
        this.wRace = wRace;
        this.wAdvance = wAdvance;
        this.safeAdvance = safeAdvance;
    }

    /**
     * Retorna el valor de la posició {@code s} des del punt de vista del jugador {@code p}: la suma ponderada dels
     * cinc termes, positiva si la posició és bona per a {@code p}. Si la partida s'ha acabat, retorna WIN, -WIN o 0.
     */
    public int evaluate(GameStatus s, PlayerType p) {
        if (s.isGameOver()) {
            PlayerType winner = s.getWinner();
            if (winner == null) {
                return 0;
            } else if (winner == p) {
                return MyPlayer.WIN;
            } else {
                return -MyPlayer.WIN;
            }
        }
        int n = s.getSize();
        int colorJo = p.getColor();
        boolean pMoves = s.getCurrentPlayer() == p;

        int pedresMine = 0, pedresRival = 0;
        int pairsMine = 0, pairsRival = 0;
        int bestBalanceMine = 0, bestBalanceRival = 0;   // un balanç de negatiu no amenaça res
        int distMine = Integer.MAX_VALUE, distRival = Integer.MAX_VALUE;
        int advanceMine = 0, advanceRival = 0;
        int goalMine = s.getGoalRow(p), goalRival = s.getGoalRow(p.opposite());

        if (n == 8 && s instanceof ZobristStatus) {
            ZobristStatus z = (ZobristStatus) s;
            long myBits;
            long bitsRival;
            if (colorJo == 1) {
                myBits = z.bboard1;
                bitsRival = z.bboard2;
            } else {
                myBits = z.bboard2;
                bitsRival = z.bboard1;
            }
            for (long b = myBits; b != 0; b &= b - 1) {
                int square = Long.numberOfTrailingZeros(b);
                long veins = NEIGH[square];
                int sameColor = Long.bitCount(veins & myBits);
                int otherColor = Long.bitCount(veins & bitsRival);
                int dist = Math.abs(goalMine - (square >>> 3));
                pedresMine++;
                pairsMine += sameColor;
                bestBalanceMine = Math.max(bestBalanceMine, otherColor - sameColor - 1);
                distMine = Math.min(distMine, dist);
                advanceMine += advance(n, dist, otherColor > 0);
            }
            for (long b = bitsRival; b != 0; b &= b - 1) {
                int square = Long.numberOfTrailingZeros(b);
                long veins = NEIGH[square];
                int sameColor = Long.bitCount(veins & bitsRival);
                int otherColor = Long.bitCount(veins & myBits);
                int dist = Math.abs(goalRival - (square >>> 3));
                pedresRival++;
                pairsRival += sameColor;
                bestBalanceRival = Math.max(bestBalanceRival, otherColor - sameColor - 1);
                distRival = Math.min(distRival, dist);
                advanceRival += advance(n, dist, otherColor > 0);
            }
        } else {
        byte[] cells;
        if (s instanceof ZobristStatus) {
            cells = ((ZobristStatus) s).cells();
        } else {
            cells = new byte[n * n];
            for (int y = 0; y < n; y++) {
                for (int x = 0; x < n; x++) {
                    cells[y * n + x] = (byte) s.getPos(x, y);
                }
            }
        }
        for (int y = 0; y < n; y++) {
            int yMin;
            int yMax;
            if (y > 0) {
                yMin = y - 1;
            } else {
                yMin = 0;
            }
            if (y < n - 1) {
                yMax = y + 1;
            } else {
                yMax = n - 1;
            }
            int rowStart = y * n;
            for (int x = 0; x < n; x++) {
                int stone = cells[rowStart + x];
                if (stone == 0) {
                    continue;
                }
                boolean isMine = stone == colorJo;
                int xMin;
                int xMax;
                if (x > 0) {
                    xMin = x - 1;
                } else {
                    xMin = 0;
                }
                if (x < n - 1) {
                    xMax = x + 1;
                } else {
                    xMax = n - 1;
                }
                int sameColor = 0, otherColor = 0;
                for (int yy = yMin; yy <= yMax; yy++) {
                    int neighbourRow = yy * n;
                    for (int xx = xMin; xx <= xMax; xx++) {
                        int neighbour = cells[neighbourRow + xx];
                        if (neighbour == stone) {
                            sameColor++;
                        } else if (neighbour != 0) {
                            otherColor++;
                        }
                    }
                }
                sameColor--;
                int pairs = sameColor;
                int balance = otherColor - sameColor - 1;
                int goal;
                if (isMine) {
                    goal = goalMine;
                } else {
                    goal = goalRival;
                }
                int dist = Math.abs(goal - y);
                int stoneAdvance = advance(n, dist, otherColor > 0);
                if (isMine) {
                    pedresMine++;
                    pairsMine += pairs;
                    bestBalanceMine = Math.max(bestBalanceMine, balance);
                    distMine = Math.min(distMine, dist);
                    advanceMine += stoneAdvance;
                } else {
                    pedresRival++;
                    pairsRival += pairs;
                    bestBalanceRival = Math.max(bestBalanceRival, balance);
                    distRival = Math.min(distRival, dist);
                    advanceRival += stoneAdvance;
                }
            }
        }
        }
        int total = pedresMine + pedresRival;

        int material = wMaterial * (pedresMine - pedresRival) * REF / total;

        // qui mou compta x2 i l'altre xMax (= sencera i meitat). 
        int threatDiff;
        if (pMoves) {
            threatDiff = 2 * bestBalanceMine - bestBalanceRival;
        } else {
            threatDiff = bestBalanceMine - 2 * bestBalanceRival;
        }
        int threat = wThreat * threatDiff * REF / (2 * total);

        int fragility = -wFragility * (pairsMine - pairsRival) / 2;

        // Si mou p, guanya la cursa amb distMine <= distRival; si no, necessita distMine < distRival.
        // raceMargin = 2·(distRival - distMine) ± 1: positiu si p guanya la cursa, i antisimètric.
        int turnBias;
        if (pMoves) {
            turnBias = 1;
        } else {
            turnBias = -1;
        }
        int raceMargin = 2 * (distRival - distMine) + turnBias;
        raceMargin = Math.max(-2 * RACE_CAP, Math.min(2 * RACE_CAP, raceMargin));
        int race = wRace * raceMargin * (REF / 2) / total;

        int advance = wAdvance * (advanceMine - advanceRival);

        return material + threat + fragility + race + advance;
    }

    /**
     * Retorna el valor d'avanç d'una pedra a {@code dist} files de la seva meta: les files que ha avançat des de la
     * fila de sortida, més el bonus si és a una de les dues files abans de la meta. Amb {@code safeAdvance}, si la
     * pedra toca alguna pedra rival ({@code touched}), no rep el bonus.
     */
    private int advance(int n, int dist, boolean touched) {
        int rowsAdvanced = n - 1 - dist;
        int value = rowsAdvanced;
        if (rowsAdvanced >= n - 3 && !(safeAdvance && touched)) {
            value += ADVANCE_ZONE_BONUS * (rowsAdvanced - (n - 4));
        }
        return value;
    }
}
