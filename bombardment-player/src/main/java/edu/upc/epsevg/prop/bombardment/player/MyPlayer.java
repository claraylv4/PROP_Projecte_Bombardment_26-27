package edu.upc.epsevg.prop.bombardment.player;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.IAuto;
import edu.upc.epsevg.prop.bombardment.IPlayer;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerMove;
import edu.upc.epsevg.prop.bombardment.PlayerType;
import edu.upc.epsevg.prop.bombardment.SearchType;
import java.util.List;

/**
 * EL VOSTRE JUGADOR. Esquelet de partida: canvieu-li el nom i implementeu la cerca.
 *
 * <p>Requisits:
 * <ul>
 * <li>Minimax amb poda alfa-beta i aprofundiment iteratiu, limitat pel temps (vegeu {@link #timeout()}).</li>
 * <li>Una heurística pròpia, documentada i justificada amb experiments.</li>
 * </ul>
 *
 * @author PROPlemes (G_EB1): Daniel Toboso Ferré, Clara Yiní López Vila
 */
public class MyPlayer implements IPlayer, IAuto {

    private static final java.util.Random RANDOM = new java.util.Random();
    private final String name;
    /** "Infinit" per inicialitzar alfa, beta i bestVal. Ha de ser més gran que qualsevol valor real (WIN + depth). */
    public static final int INF = 1_000_000_000;
    /** Valor d'una partida guanyada. Molt més gran que qualsevol valor de l'heurística i més petit que INF. */
    public static final int WIN = 1_000_000;
    /** Profunditat fixa de la cerca (fase 1; a la fase 2 la substituirà l'aprofundiment iteratiu). */
    private static final int PROFUNDITAT = 4;
    /** Jugador que mou a l'arrel (el "colorJo" del laboratori). Es fixa a cada crida de move(). */
    private PlayerType jo;
    /** Es posa a cert des d'un altre fil quan s'acaba el temps: per això és volatile. */
    private volatile boolean timeoutReached;

    private int nodes = 0; 

    public MyPlayer() {
        this("PROPlemes");
    }

    public MyPlayer(String name) {
        this.name = name;
    }

    @Override
    public PlayerMove move(GameStatus s) {
        nodes = 0; 
        timeoutReached = false;
        // TODO: aprofundiment iteratiu: per a depth = 1, 2, 3... cerca alfa-beta completa;
        //       guardeu la millor jugada de la darrera iteració COMPLETADA i atureu-vos quan timeoutReached.
        // Mentrestant, una jugada a l'atzar (la primera de la llista seria un "corredor" que no representa res).
        jo = s.getCurrentPlayer();

        List<Move> moves = s.getMoves();
        Move best = moves.get(0);              // jugada de reserva (sempre n'hi ha almenys una)
        int bestVal = -INF;
        int alfa = -INF;
        for (Move m : moves) {
            GameStatus fill = new GameStatus(s);
            fill.movePiece(m);
            int val = min(fill, PROFUNDITAT - 1, alfa, INF);
            if (val > bestVal) {
                bestVal = val;
                best = m;
            }
            alfa = Math.max(alfa, bestVal);
        }
        return new PlayerMove(best, nodes, PROFUNDITAT, SearchType.MINIMAX_IDS);
    }

    @Override
    public void timeout() {
        timeoutReached = true;
    }

    @Override
    public String getName() {
        return name;
    }

    /** Heurística des del punt de vista de {@code p}. */
    private int evaluate(GameStatus s, PlayerType p) {
        // TODO: la vostra heurística. Exemple trivial: diferència de pedres.
        return s.getStoneCount(p) - s.getStoneCount(p.opposite());
    }

    /** Valor d'una posició acabada des del punt de vista de {@code jo}. Com més depth queda, abans s'ha acabat. */
    private int valorTerminal(GameStatus s, int depth){
        PlayerType winner = s.getWinner();
        if (winner == jo) {
            return WIN + depth;
        } else if (winner == jo.opposite()) {
            return -WIN - depth;
        } else {
            return 0;
        }
    }

    private int max(GameStatus s, int depth,int alfa, int beta) {
        // TODO (README 2.2): copia el teu max() i adapta'l.
        int bestVal = -INF;
        ++nodes; 
        
        if (s.isGameOver()){
            return valorTerminal(s, depth);
        }
        if (depth == 0) {
            return evaluate(s, jo);
        }

        for (Move m : s.getMoves()) {
            GameStatus fill = new GameStatus(s);
            fill.movePiece(m);
            int val = min(fill, depth - 1, alfa, beta);
            bestVal = Math.max(bestVal, val);
            alfa = Math.max(alfa, bestVal);
            if (alfa >= beta) {
                break;                         // poda beta
            }
        }
        return bestVal;
    }
    
    private int min(GameStatus s, int depth, int alfa, int beta) {
        // TODO (README 2.2): copia el teu min() i adapta'l.
        int bestVal = INF;
        ++nodes; 

        if (s.isGameOver()){
            return valorTerminal(s, depth);
        }
        if (depth == 0) {
            return evaluate(s, jo);
        }

        for (Move m : s.getMoves()) {
            GameStatus fill = new GameStatus(s);
            fill.movePiece(m);
            int val = max(fill, depth - 1, alfa, beta);
            bestVal = Math.min(bestVal, val);
            beta = Math.min(beta, bestVal);
            if (alfa >= beta) {
                break;                         // poda alfa
            }
        }
        return bestVal;
    }
}
