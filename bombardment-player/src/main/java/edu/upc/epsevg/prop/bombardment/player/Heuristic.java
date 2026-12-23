package edu.upc.epsevg.prop.bombardment.player;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.PlayerType;

/**
 * Heurística v1: suma ponderada de 4 termes, tots calculats com "el que tinc jo menys el que té el rival".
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

    private final int wMaterial;
    private final int wThreat;
    private final int wFragility;
    private final int wRace;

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
        this(10, 0, 2, 0);
    }

    /** Pes 0 = terme desactivat (per a l'ablació). */
    public Heuristic(int wMaterial, int wThreat, int wFragility, int wRace) {
        this.wMaterial = wMaterial;
        this.wThreat = wThreat;
        this.wFragility = wFragility;
        this.wRace = wRace;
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
        int goalMine = s.getGoalRow(p), goalTheirs = s.getGoalRow(p.opposite());

        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                int v = s.getPos(x, y);
                if (v == 0) {
                    continue;
                }
                boolean isMine = v == me;
                // Una sola mirada als 8 veïns dóna les dues coses:
                //  - veïns del mateix color → parelles enganxades (cada parella es veu des de les dues pedres,
                //    per això més avall es divideix per 2);
                //  - balanç d'explosió = rivals - pròpies - 1 (la que esclata), igual que explosionBalance().
                int own = 0, opp = 0;
                for (int yy = Math.max(0, y - 1); yy <= Math.min(n - 1, y + 1); yy++) {
                    for (int xx = Math.max(0, x - 1); xx <= Math.min(n - 1, x + 1); xx++) {
                        int u = s.getPos(xx, yy);
                        if (u == v) {
                            own++;
                        } else if (u != 0) {
                            opp++;
                        }
                    }
                }
                own--;                                 // la pedra mateixa no és veïna seva
                int pairs = own;
                int bal = opp - own - 1;
                if (isMine) {
                    mine++;
                    pairsMine += pairs;
                    bestBalMine = Math.max(bestBalMine, bal);
                    distMine = Math.min(distMine, Math.abs(goalMine - y));
                } else {
                    theirs++;
                    pairsTheirs += pairs;
                    bestBalTheirs = Math.max(bestBalTheirs, bal);
                    distTheirs = Math.min(distTheirs, Math.abs(goalTheirs - y));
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

        return material + threat + fragility + race;
    }
}
