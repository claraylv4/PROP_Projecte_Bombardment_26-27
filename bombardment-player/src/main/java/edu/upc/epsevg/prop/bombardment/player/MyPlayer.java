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

    /** Mida de la taula de transposició: 2^20 entrades (~19 MB). */
    private static final int TT_SIZE = 1 << 20;
    /** Taula de transposició. Cada jugador té la seva i es conserva entre jugades. */
    private final TranspositionTable tt;
    /** "jo" de la jugada anterior: si canvia, cal buidar la taula (els valors són des del punt de vista de jo). */
    private PlayerType prevJo;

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
        this.tt = new TranspositionTable(TT_SIZE);
    }

    @Override
    public PlayerMove move(GameStatus s) {
        timeoutReached = false;
        nodes = 0;
        jo = s.getCurrentPlayer();
        if (jo != prevJo) {
            tt.clear();                        // els valors guardats eren des del punt de vista de l'altre jugador
            prevJo = jo;
        }
        orderer.newSearch();

        ZobristStatus root = new ZobristStatus(s);   // calcula el hash sencer una sola vegada
        List<Move> moves = root.getMoves();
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
            Move candidate = searchRoot(root, depth, bestMove);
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
    private Move searchRoot(ZobristStatus s, int depth, Move prevBest) {
        List<Move> moves = new ArrayList<>(s.getMoves());   // còpia: no toquem la llista del GameStatus
        orderer.order(moves, s, 0, prevBest);

        Move best = moves.get(0);
        int bestVal = -INF;
        int alfa = -INF;
        // A l'arrel no consultem la taula: ja ordenem amb prevBest.
        for (Move m : moves) {
            ZobristStatus fill = new ZobristStatus(s);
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

    private int max(ZobristStatus s, int depth, int alfa, int beta) {
        if (timeoutReached) {
            return 0;                          // s'ha acabat el temps: valor sense sentit, la iteració es descartarà
        }
        int alfaOrig = alfa;                   // cotes originals, abans que el bucle les modifiqui (per al flag)
        int betaOrig = beta;
        int bestVal = -INF;
        Move bestMove = null;
        ++nodes; 
        
        if (s.isGameOver()){
            return valorTerminal(s, depth);
        }
        if (depth == 0) {
            return evaluate(s, jo);
        }
        // Consulta a la taula, abans de generar les jugades: si ens deixa retornar, ens les estalviem.
        Move ttMove = null;
        int i = tt.find(s.getHash());
        if (i >= 0) {
            ttMove = tt.getMove(i);            // per ordenar, encara que la profunditat no sigui prou
            if (tt.getDepth(i) >= depth) {     // calculat amb com a mínim la profunditat que necessitem
                int v = fromTT(tt.getValue(i), depth);
                byte f = tt.getFlag(i);
                if (f == TranspositionTable.EXACT) {
                    return v;
                } else if (f == TranspositionTable.LOWER) {
                    alfa = Math.max(alfa, v);
                } else if (f == TranspositionTable.UPPER) {
                    beta = Math.min(beta, v);
                }
                if (alfa >= beta) {
                    return v;
                }
            }
        }
        List<Move> moves = s.getMoves(); 
        int ply = rootDepth - depth; 
        orderer.order(moves, s, ply, ttMove); 
        for (Move m : moves) {
            ZobristStatus fill = new ZobristStatus(s);
            fill.movePiece(m);
            int val = min(fill, depth - 1, alfa, beta);
            if (timeoutReached) {
                return 0;                      // abans del store: no es guarda res fals
            }
            if (val > bestVal) {
                bestVal = val;
                bestMove = m;
            }
            alfa = Math.max(alfa, bestVal);
            if (alfa >= beta) {
                if (!m.isExplosion()) {          // les explosions ja s'ordenen pel balanç
                    orderer.storeKiller(m, ply);
                    orderer.updateHistory(m, depth);
                }
                break;                         // poda beta
            }
        }
        tt.store(s.getHash(), depth, toTT(bestVal, depth), flag(bestVal, alfaOrig, betaOrig), bestMove);
        return bestVal;
    }
    
    private int min(ZobristStatus s, int depth, int alfa, int beta) {
        if (timeoutReached) {
            return 0;                          // s'ha acabat el temps: valor sense sentit, la iteració es descartarà
        }
        int alfaOrig = alfa;                   // cotes originals, abans que el bucle les modifiqui (per al flag)
        int betaOrig = beta;
        int bestVal = INF;
        Move bestMove = null;
        ++nodes; 

        if (s.isGameOver()){
            return valorTerminal(s, depth);
        }
        if (depth == 0) {
            return evaluate(s, jo);
        }
        // Consulta a la taula, abans de generar les jugades: si ens deixa retornar, ens les estalviem.
        Move ttMove = null;
        int i = tt.find(s.getHash());
        if (i >= 0) {
            ttMove = tt.getMove(i);            // per ordenar, encara que la profunditat no sigui prou
            if (tt.getDepth(i) >= depth) {     // calculat amb com a mínim la profunditat que necessitem
                int v = fromTT(tt.getValue(i), depth);
                byte f = tt.getFlag(i);
                if (f == TranspositionTable.EXACT) {
                    return v;
                } else if (f == TranspositionTable.LOWER) {
                    alfa = Math.max(alfa, v);
                } else if (f == TranspositionTable.UPPER) {
                    beta = Math.min(beta, v);
                }
                if (alfa >= beta) {
                    return v;
                }
            }
        }
        List<Move> moves = s.getMoves(); 
        int ply = rootDepth - depth; 
        orderer.order(moves, s, ply, ttMove); 
        for (Move m : moves) {
            ZobristStatus fill = new ZobristStatus(s);
            fill.movePiece(m);
            int val = max(fill, depth - 1, alfa, beta);
            if (timeoutReached) {
                return 0;                      // abans del store: no es guarda res fals
            }
            if (val < bestVal) {
                bestVal = val;
                bestMove = m;
            }
            beta = Math.min(beta, bestVal);
            if (alfa >= beta) {
                if (!m.isExplosion()) {          // les explosions ja s'ordenen pel balanç
                    orderer.storeKiller(m, ply);
                    orderer.updateHistory(m, depth);
                }
                break;                         // poda alfa
            }
        }
        tt.store(s.getHash(), depth, toTT(bestVal, depth), flag(bestVal, alfaOrig, betaOrig), bestMove);
        return bestVal;
    }

    /**
     * Valor per guardar a la taula. Una victòria val WIN + (profunditat que quedava a la fulla), que depèn
     * del node; restant-hi la depth del node queda la distància a la victòria, que no en depèn.
     * Exemple: victòria a 2 jugades d'un node amb depth 5 → WIN + 3; es guarda WIN + 3 - 5 = WIN - 2.
     */
    private static int toTT(int value, int depth) {
        // Mateixos llindars que fromTT: un valor que ve d'una entrada profunda pot ser una victòria o
        // derrota més enllà de l'horitzó del node (p.ex. -WIN + 2), i també s'ha de convertir.
        if (value >= WIN - MAX_DEPTH) {
            return value - depth;
        } else if (value <= -WIN + MAX_DEPTH) {
            return value + depth;
        }
        return value;
    }

    /**
     * Operació inversa de {@link #toTT}: torna a posar el valor en termes del node actual.
     * Exemple: WIN - 2 llegit amb depth 4 → WIN + 2 (a la fulla quedarien 4 - 2 = 2).
     * El valor guardat pot ser més petit que WIN (WIN - 2), per això el llindar és WIN - MAX_DEPTH:
     * una victòria mai no és a més de MAX_DEPTH jugades, i l'heurística no hi arriba mai (test valorsLlunyDeWin).
     */
    private static int fromTT(int value, int depth) {
        if (value >= WIN - MAX_DEPTH) {
            return value + depth;
        } else if (value <= -WIN + MAX_DEPTH) {
            return value - depth;
        }
        return value;
    }

    /**
     * Tipus del valor d'un node respecte de les cotes amb què es va cridar. Val igual per a max i min,
     * perquè sempre es compara contra les mateixes cotes originals.
     */
    private static byte flag(int bestVal, int alfaOrig, int betaOrig) {
        if (bestVal >= betaOrig) {
            return TranspositionTable.LOWER;   // hi ha hagut tall: el valor real és com a mínim aquest
        } else if (bestVal <= alfaOrig) {
            return TranspositionTable.UPPER;   // cap jugada ha millorat alfa: el valor real és com a màxim aquest
        } else {
            return TranspositionTable.EXACT;
        }
    }
}