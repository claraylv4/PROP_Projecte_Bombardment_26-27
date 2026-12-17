package edu.upc.epsevg.prop.bombardment.player;

import java.util.ArrayList;
import java.util.List;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerType;

/**
 * Ordena les jugades d'un node perquè la poda alfa-beta talli més: com abans es mira la millor jugada,
 * menys branques cal explorar i més profunditat s'aconsegueix amb el mateix temps.
 * Combina criteris fixos (PV, jugades guanyadores, explosions) amb killers i history, que s'aprenen durant la cerca.
 */
public class MoveOrderer {
    private static final int MAX_PLY = 64; 
    
    private final boolean useKillers; 
    private final boolean useHistory; 

    private final Move[][] killers; 
    private final int[][] history; 

    private static final int SCORE_PV = 1_000_000;
    private static final int SCORE_WIN = 900_000;
    private static final int SCORE_EXPLOSION = 100_000;
    private static final int SCORE_KILLER_1 = 90_000;
    private static final int SCORE_KILLER_2= 80_000;
    private static final int HISTORY_CAP = 79_999;
    private static final int BAD_EXPLOSION = -100_000;

    /* -------- Públics --------- */

    /**
     * Crea l'ordenador amb les taules de killers i de history buides (null i 0).
     * Els booleans permeten activar o desactivar cada tècnica per comparar-les als challenges.
     */
    public MoveOrderer(boolean useKillers, boolean useHistory){
        this.useKillers = useKillers;
        this.useHistory = useHistory; 
        this.killers = new Move[MAX_PLY][2]; // tot null  
        this.history = new int[256][256]; // tot 0 
    }

    /**
     * Ordena la llista de jugades de més a menys prometedora segons {@link #score}.
     * Modifica la mateixa llista (getMoves() en retorna una de nova a cada crida).
     */
    public void order(List<Move> moves, GameStatus s, int ply, Move pvMove){
        /* principal variation move: la jugada que, per una cerca anterior, 
           ja sabem que és la millor en aquella posició. */
        // Cada puntuació es calcula UN sol cop (score crida explosionBalance i isWinning, que són cars):
        // es guarden en un array i s'ordenen els índexs, en lloc de recalcular-les a cada comparació.
        int k = moves.size();
        int[] scores = new int[k];
        List<Integer> idx = new ArrayList<>(k);
        for (int i = 0; i < k; i++) {
            scores[i] = score(moves.get(i), s, ply, pvMove);
            idx.add(i);
        }
        idx.sort((a, b) -> Integer.compare(scores[b], scores[a]));
        List<Move> sorted = new ArrayList<>(k);
        for (int i : idx) {
            sorted.add(moves.get(i));
        }
        for (int i = 0; i < k; i++) {
            moves.set(i, sorted.get(i));
        }

    }

    /**
     * Guarda m com a killer del ply: una jugada que ha provocat un tall i que probablement també
     * en provocarà a les branques germanes. Se'n guarden 2 per ply, sense duplicats; la més recent va primer.
     */
    public void storeKiller(Move m, int ply){
        if (ply < 0 || ply >= MAX_PLY) {
            return;                            // fora de la taula (p.ex. amb extensions): s'ignora
        }
        if (!m.equals(killers[ply][0])){
            killers[ply][1] = killers[ply][0];
            killers[ply][0] = m;
        }
    }

    /**
     * Suma depth² a la història de la parella origen→destí de m quan ha provocat un tall.
     * Pesa més un tall a prop de l'arrel, perquè estalvia més feina.
     */
    public void updateHistory(Move m, int depth){
        history[square(m.getFromX(), m.getFromY())][square(m.getToX(), m.getToY())] += depth * depth;
    }

    /**
     * Es crida al principi de cada move(): esborra els killers (els ply d'abans ja no corresponen)
     * i divideix la història entre 2 perquè la informació vella pesi menys sense perdre-la del tot.
     */
    public void newSearch(){
        for (int i = 0; i < MAX_PLY; i++){
            killers[i][0] = null;
            killers[i][1] = null;
        }
        
        for (int i = 0; i < 256; i++) {
            for (int j = 0; j < 256; j++){
                history[i][j] = history[i][j]/2; 
            }
        }
    }
    
    /* -------- Privats --------- */
    /**
     * Puntuació d'una jugada per ordenar-la, per franges que no es barregen (de més a menys):
     * pvMove, jugada guanyadora, explosió amb balanç positiu (més alt com més pedres rivals), killers,
     * history dels passos, i al final les explosions amb balanç negatiu o zero.
     */
    private int score(Move m, GameStatus s, int ply, Move pvMove){
        if (pvMove != null && m.equals(pvMove)) {
            return SCORE_PV;
        } else if (isWinning(m, s)){
            return SCORE_WIN;
        } else if (m.isExplosion()){
            int b = s.explosionBalance(m.getFromX(), m.getFromY());
            if (b > 0){
                return SCORE_EXPLOSION + b * 1000; 
            } else {
                return BAD_EXPLOSION + b; 
            }
        } else if (useKillers && isKiller(m, ply)){
            if (killers[ply][0] != null && m.equals(killers[ply][0])){
                return SCORE_KILLER_1;
            } else {
                return SCORE_KILLER_2;
            }
        }
        // Pas normal: història (si està activada) + un petit extra com més a prop del fons acaba (0..n).
        // L'extra no pot fer passar un pas per davant d'un killer: history es limita a HISTORY_CAP - n.
        int n = s.getSize();
        int advance = n - Math.abs(s.getGoalRow(s.getCurrentPlayer()) - m.getToY());
        int hist = 0;
        if (useHistory) {
            hist = Math.min(history[square(m.getFromX(), m.getFromY())][square(m.getToX(), m.getToY())], HISTORY_CAP - n);
        }
        return hist + advance;

    }

    /**
     * Cert si la jugada guanya immediatament: un pas que arriba a la fila objectiu de qui mou,
     * o una explosió que s'endú totes les pedres rivals que queden sense endur-se totes les pròpies (seria taules).
     */
    private boolean isWinning(Move m, GameStatus s){
        if (!m.isExplosion()) {
            return m.getToY() == s.getGoalRow(s.getCurrentPlayer());
        }

        PlayerType me = s.getCurrentPlayer();
        PlayerType opponent = me.opposite();
        int removedMine = 0;
        int removedOpponent = 0;
        int x = m.getToX();
        int y = m.getToY();
        int size = s.getSize();

        for (int yy = Math.max(0, y - 1); yy <= Math.min(size - 1, y + 1); yy++) {
            for (int xx = Math.max(0, x - 1); xx <= Math.min(size - 1, x + 1); xx++) {
                int color = s.getPos(xx, yy);
                if (color == me.getColor()) {
                    removedMine++;
                } else if (color == opponent.getColor()) {
                    removedOpponent++;
                }
            }
        }

        return removedOpponent == s.getStoneCount(opponent)
                && removedMine < s.getStoneCount(me);
    }

    /** Cert si m és una de les dues killers guardades per al ply. */
    private boolean isKiller(Move m, int ply){
        if (ply < 0 || ply >= MAX_PLY) {
            return false;
        }
        return (killers[ply][0] != null && killers[ply][0].equals(m)) || 
               (killers[ply][1] != null && killers[ply][1].equals(m));
    }

    /** Índex de la casella (x, y) a la taula de history. Fa servir 16 (mida màxima del tauler) perquè l'índex no depengui de la mida. */
    private static int square(int x, int y){
        return y * 16 + x;
    }
}
