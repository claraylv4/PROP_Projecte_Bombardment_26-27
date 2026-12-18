package edu.upc.epsevg.prop.bombardment.player;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.IAuto;
import edu.upc.epsevg.prop.bombardment.IPlayer;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerMove;
import edu.upc.epsevg.prop.bombardment.PlayerType;
import edu.upc.epsevg.prop.bombardment.SearchType;
import java.util.ArrayList;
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
    /** Límit de seguretat de l'aprofundiment iteratiu (al final de partida hi ha tan poques jugades que si no el bucle no pararia). */
    private static final int MAX_DEPTH = 64;
    /** Profunditat fixa si és > 0 (útil per als tests); si és <= 0, aprofundiment iteratiu limitat pel temps. */
    private final int fixedDepth;
    /** Jugador que mou a l'arrel (el "colorJo" del laboratori). Es fixa a cada crida de move(). */
    private PlayerType jo;
    /** Es posa a cert des d'un altre fil quan s'acaba el temps: per això és volatile. */
    private volatile boolean timeoutReached;
    /** Nodes explorats en la crida actual de move() (suma de totes les iteracions). */
    private long nodes = 0;
    /** Valor de la millor jugada trobada per l'últim searchRoot() (així searchRoot "retorna" jugada i valor). */
    private int lastRootValue;
    /** Avaluació de les fulles (els pesos viuen a dins). */
    private final Heuristic heuristic;

    private int rootDepth; 

    /** Ordenació de jugades. Killers i history es poden activar amb el constructor de 4 paràmetres. */
    private final MoveOrderer orderer;

    /** Jugador per a la competició: aprofundiment iteratiu limitat pel temps. */
    public MyPlayer() {
        this("PROPlemes", 0);
    }

    public MyPlayer(String name) {
        this(name, 0);
    }

    /**
     * @param depth &gt; 0: profunditat fixa; &lt;= 0: aprofundiment iteratiu per temps.
     * (No hi ha MyPlayer(int): PlayerFactory tria el constructor pel nombre d'arguments i es podria confondre amb MyPlayer(String).)
     */
    public MyPlayer(String name, int depth) {
        this(name, depth, new Heuristic(), false, false);
    }

    /**
     * Per als challenges i l'ablació: profunditat (&lt;= 0 = IDS) i pesos de la heurística (0 = terme desactivat).
     * Exemple: {@code MyPlayer(senseCursa,0,10,8,2,0)}.
     */
    public MyPlayer(String name, int depth, int wMaterial, int wThreat, int wFragility, int wRace) {
        this(name, depth, new Heuristic(wMaterial, wThreat, wFragility, wRace), false, false);
    }

    /**
     * Per als challenges de l'ordenació: activa o desactiva killers i history (heurística per defecte).
     * Exemple: {@code MyPlayer(killers,0,true,false)}.
     */
    public MyPlayer(String name, int depth, boolean useKillers, boolean useHistory) {
        this(name, depth, new Heuristic(), useKillers, useHistory);
    }

    private MyPlayer(String name, int depth, Heuristic heuristic, boolean useKillers, boolean useHistory) {
        this.name = name;
        this.fixedDepth = depth;
        this.heuristic = heuristic;
        this.orderer = new MoveOrderer(useKillers, useHistory);
    }

    @Override
    public PlayerMove move(GameStatus s) {
        timeoutReached = false;
        nodes = 0;
        jo = s.getCurrentPlayer();
        orderer.newSearch();

        List<Move> moves = s.getMoves();
        // Cas trivial: una sola jugada legal, no cal pensar.
        if (moves.size() == 1) {
            return new PlayerMove(moves.get(0), 0, 0, SearchType.MINIMAX_IDS);
        }

        // Jugada de reserva: si el timeout arriba abans d'acabar fins i tot la profunditat 1, retornem aquesta.
        Move bestMove = moves.get(0);
        int lastCompletedDepth = 0;
        int maxDepth = fixedDepth > 0 ? fixedDepth : MAX_DEPTH;

        for (int depth = 1; depth <= maxDepth; depth++) {
            rootDepth = depth; 
            Move candidate = searchRoot(s, depth, bestMove);
            if (timeoutReached) {
                break;                         // iteració a mitges: el seu "millor" no és fiable, es descarta
            }
            bestMove = candidate;
            lastCompletedDepth = depth;
            if (Math.abs(lastRootValue) >= WIN) {
                break;                         // victòria o derrota segura: anar més avall no canvia res
            }
        }
        return new PlayerMove(bestMove, nodes, lastCompletedDepth, SearchType.MINIMAX_IDS);
    }

    /**
     * Una iteració completa d'alfa-beta a profunditat {@code depth} des de l'arrel.
     * Mira primer {@code prevBest} (la millor de la iteració anterior) perquè alfa-beta talli més.
     * Deixa el valor de la jugada triada a {@link #lastRootValue}.
     */
    private Move searchRoot(GameStatus s, int depth, Move prevBest) {
        List<Move> moves = new ArrayList<>(s.getMoves());   // còpia: no toquem la llista del GameStatus
        orderer.order(moves, s, 0, prevBest);

        Move best = moves.get(0);
        int bestVal = -INF;
        int alfa = -INF;
        for (Move m : moves) {
            GameStatus fill = new GameStatus(s);
            fill.movePiece(m);
            int val = min(fill, depth - 1, alfa, INF);
            if (timeoutReached) {
                break;                         // val no té sentit; move() descartarà la iteració
            }
            if (val > bestVal) {
                bestVal = val;
                best = m;
            }
            alfa = Math.max(alfa, bestVal);
        }
        lastRootValue = bestVal;
        return best;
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
        return heuristic.evaluate(s, p);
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
        if (timeoutReached) {
            return 0;                          // s'ha acabat el temps: valor sense sentit, la iteració es descartarà
        }
        int bestVal = -INF;
        ++nodes; 
        
        if (s.isGameOver()){
            return valorTerminal(s, depth);
        }
        if (depth == 0) {
            return evaluate(s, jo);
        }
        List<Move> moves = s.getMoves(); 
        int ply = rootDepth - depth; 
        orderer.order(moves, s, ply, null); 
        for (Move m : moves) {
            GameStatus fill = new GameStatus(s);
            fill.movePiece(m);
            int val = min(fill, depth - 1, alfa, beta);
            if (timeoutReached) {
                return 0;
            }
            bestVal = Math.max(bestVal, val);
            alfa = Math.max(alfa, bestVal);
            if (alfa >= beta) {
                if (!m.isExplosion()) {          // les explosions ja s'ordenen pel balanç
                    orderer.storeKiller(m, ply);
                    orderer.updateHistory(m, depth);
                }
                break;                         // poda beta
            }
        }
        return bestVal;
    }
    
    private int min(GameStatus s, int depth, int alfa, int beta) {
        if (timeoutReached) {
            return 0;                          // s'ha acabat el temps: valor sense sentit, la iteració es descartarà
        }
        int bestVal = INF;
        ++nodes; 

        if (s.isGameOver()){
            return valorTerminal(s, depth);
        }
        if (depth == 0) {
            return evaluate(s, jo);
        }
        List<Move> moves = s.getMoves(); 
        int ply = rootDepth - depth; 
        orderer.order(moves, s, ply, null); 
        for (Move m : moves) {
            GameStatus fill = new GameStatus(s);
            fill.movePiece(m);
            int val = max(fill, depth - 1, alfa, beta);
            if (timeoutReached) {
                return 0;
            }
            bestVal = Math.min(bestVal, val);
            beta = Math.min(beta, bestVal);
            if (alfa >= beta) {
                if (!m.isExplosion()) {          // les explosions ja s'ordenen pel balanç
                    orderer.storeKiller(m, ply);
                    orderer.updateHistory(m, depth);
                }
                break;                         // poda alfa
            }
        }
        return bestVal;
    }
}
