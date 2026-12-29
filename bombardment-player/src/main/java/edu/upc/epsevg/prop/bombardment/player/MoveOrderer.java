package edu.upc.epsevg.prop.bombardment.player;

import java.util.List;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerType;

/**
 * Ordena les jugades d'un node perquè la poda alfa-beta talli més de manera que com abans es mira la millor jugada,
 * menys branques cal explorar i més profunditat aconseguim amb el mateix temps.
 * Combina PV, jugades guanyadores, explosions, amb killers i history, que s'aprenen durant la cerca.
 */
public class MoveOrderer {
    /** Nombre de nivells (ply) amb killers guardades. */
    private static final int MAX_PLY = 64;

    private final boolean useKillers;
    private final boolean useHistory;

    /** Dues killers per ply: jugades que han provocat un tall en aquell nivell. */
    private final Move[][] killers;
    /** Puntuació de cada parella de caselles origen-destí segons els talls que ha provocat. */
    private final int[][] history;

    // Puntuació de cada franja de l'ordenació, de més a menys. HISTORY_CAP limita la history perquè un pas normal
    // no passi mai per davant d'una killer.
    private static final int SCORE_PV = 1_000_000;
    private static final int SCORE_WIN = 900_000;
    private static final int SCORE_EXPLOSION = 100_000;
    private static final int SCORE_KILLER_1 = 90_000;
    private static final int SCORE_KILLER_2= 80_000;
    private static final int HISTORY_CAP = 79_999;
    private static final int BAD_EXPLOSION = -100_000;

    /** Crea l'ordenador amb les taules de killers i de history buides, i amb cada tècnica activada o no. */
    public MoveOrderer(boolean useKillers, boolean useHistory){
        this.useKillers = useKillers;
        this.useHistory = useHistory; 
        this.killers = new Move[MAX_PLY][2]; // tot null  
        this.history = new int[256][256]; // tot 0 
    }

    /**
     * Ordena la llista {@code moves} de millor a pitjor segons {@link #score}, posant primer {@code pvMove}
     * si hi és. Modifica la mateixa llista. si dona empat es manté l'ordre original.
     */
    public void order(List<Move> moves, GameStatus s, int ply, Move pvMove){
        int count = moves.size();
        Move[] ordenat = new Move[count];
        int[] scores = new int[count];
        
        for (int i = 0; i < count; i++) {
            Move m = moves.get(i);
            int val = score(m, s, ply, pvMove);
            int pos = i - 1;
            while (pos >= 0 && scores[pos] < val) {
                scores[pos + 1] = scores[pos];
                ordenat[pos + 1] = ordenat[pos];
                pos--;
            }
            scores[pos + 1] = val;
            ordenat[pos + 1] = m;
        }
        for (int i = 0; i < count; i++) {
            moves.set(i, ordenat[i]);
        }
    }

    /**
     * Guarda {@code m} com a primera killer del {@code ply}, i l'anterior primera passa a ser la segona. Si
     * {@code m} ja és la primera, no canvia res.
     */
    public void storeKiller(Move m, int ply){
        if (ply < 0 || ply >= MAX_PLY) {
            return;                            // fora de la taula, s'ignora
        }
        if (!m.equals(killers[ply][0])){
            killers[ply][1] = killers[ply][0];
            killers[ply][0] = m;
        }
    }

    /** Suma depth² a la history de la parella origen-destí de {@code m}, que ha provocat un tall. */
    public void updateHistory(Move m, int depth){
        int x = m.getFromX(), y = m.getFromY();
        history[square(x, y)][square(m.getToX(), m.getToY())] += depth * depth;
    }

    /** Prepara una cerca nova esborra els killers i divideix entre 2 tots els valors de la history. */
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
    
    /**
     * Retorna la puntuació de la jugada {@code m} per ordenar-la segons les franges per l'ordenació declarades al principi de la classe.
     */
    private int score(Move m, GameStatus s, int ply, Move pvMove){
        if (pvMove != null && m.equals(pvMove)) {
            return SCORE_PV;
        } else if (m.isExplosion()) {
            int me = s.getCurrentPlayer().getColor();
            int x = m.getFromX(), y = m.getFromY(), n = s.getSize();
            int own = 0, opp = 0;
            for (int yy = Math.max(0, y - 1); yy <= Math.min(n - 1, y + 1); yy++) {
                for (int xx = Math.max(0, x - 1); xx <= Math.min(n - 1, x + 1); xx++) {
                    int c = s.getPos(xx, yy);
                    if (c == me) {
                        own++;
                    } else if (c != 0) {
                        opp++;
                    }
                }
            }
            PlayerType p = s.getCurrentPlayer();
            if (opp == s.getStoneCount(p.opposite()) && own < s.getStoneCount(p)) {
                return SCORE_WIN;
            }
            int b = opp - own;
            if (b > 0){
                return SCORE_EXPLOSION + b * 1000;
            } else {
                return BAD_EXPLOSION + b;
            }
        } else if (m.getToY() == s.getGoalRow(s.getCurrentPlayer())) {
            return SCORE_WIN;
        } else if (useKillers && isKiller(m, ply)){
            if (killers[ply][0] != null && m.equals(killers[ply][0])){
                return SCORE_KILLER_1;
            } else {
                return SCORE_KILLER_2;
            }
        }
        // història + extra de com més a prop del fons 
        // L'extra no pot fer passar un pas per davant d'un killer
        int n = s.getSize();
        int advance = n - Math.abs(s.getGoalRow(s.getCurrentPlayer()) - m.getToY());
        int hist = 0;
        if (useHistory) {
            int x = m.getFromX(), y = m.getFromY();
            hist = Math.min(history[square(x, y)][square(m.getToX(), m.getToY())], HISTORY_CAP - n);
        }
        return hist + advance;

    }

    /** Retorna cert si {@code m} és una de les dues killers guardades per al {@code ply}. */
    private boolean isKiller(Move m, int ply){
        if (ply < 0 || ply >= MAX_PLY) {
            return false;
        }
        return (killers[ply][0] != null && killers[ply][0].equals(m)) || 
               (killers[ply][1] != null && killers[ply][1].equals(m));
    }

    /** Retorna l'índex de la casella (x, y) a la taula de history, calculat amb la mida màxima del tauler (16). */
    private static int square(int x, int y){
        return y * 16 + x;
    }
}
