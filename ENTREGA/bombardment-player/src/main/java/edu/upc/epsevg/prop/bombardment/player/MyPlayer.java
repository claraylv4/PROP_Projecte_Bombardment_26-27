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
 * Jugador PROPlemes: minimax amb poda alfa-beta i aprofundiment iteratiu, limitat pel temps (vegeu
 * {@link #timeout()}).
 *
 * <p>La cerca fa servir una taula de transposició ({@link TranspositionTable}), ordenació de jugades
 * ({@link MoveOrderer}), PVS, LMR, null move i quiescence amb amenaces, i avalua les fulles amb {@link Heuristic}.
 * Els constructors permeten activar o desactivar cada millora per separat per comparar-les als experiments.
 *
 * @author PROPlemes (G_EB1): Daniel Toboso Ferré, Clara Yiní López Vila
 */
public class MyPlayer implements IPlayer, IAuto {

    private final String name;
    /** Valor més gran que qualsevol valor de la cerca, per inicialitzar alfa i beta. */
    public static final int INF = 1_000_000_000;
    /** Valor d'una partida guanyada, molt per sobre de qualsevol valor de l'heurística. */
    public static final int WIN = 1_000_000;
    /** Profunditat màxima de l'aprofundiment iteratiu. */
    private static final int MAX_DEPTH = 64;
    /** Profunditat fixa de la cerca; si és &lt;= 0, aprofundiment iteratiu limitat pel temps. */
    private final int fixedDepth;
    /** Jugador que mou a l'arrel: tots els valors de la cerca són des del seu punt de vista. */
    private PlayerType jo;
    /** Es posa a cert des d'un altre fil quan s'acaba el temps. */
    private volatile boolean timeoutReached;
    /** Nodes explorats a la jugada actual. */
    private long nodes = 0;
    /** Valor de la jugada triada per l'últim {@link #searchRoot}. */
    private int lastRootValue;
    private final Heuristic heuristic;

    /** Mida de la taula de transposició: 2^20 entrades. */
    private static final int TT_SIZE = 1 << 20;
    private final TranspositionTable tt;
    /** Jugador de la jugada anterior: si canvia, es buida la taula. */
    private PlayerType prevJo;

    private final MoveOrderer orderer;

    // Millores de la cerca activades (qThreat: quiescence amb amenaces).
    private final boolean quiescence;
    private final boolean pvs;
    private final boolean lmr;
    private final boolean qThreat;
    private final boolean nullMove;
    /** Nivells que es redueix la cerca després de passar el torn amb el null move. */
    private static final int NM_R = 2;
    /** La LMR redueix a partir d'aquesta posició de la llista ordenada. 0 = la primera jugada. */
    private static final int LMR_FROM = 3;
    /** Profunditat restant mínima perquè la LMR redueixi una jugada. */
    private static final int LMR_MIN_DEPTH = 3;

    /** Crea el jugador de competició, amb el nom "PROPlemes" i la configuració per defecte. */
    public MyPlayer() {
        this("PROPlemes");
    }

    /**
     * Crea el jugador de competició amb el nom PROPlemes: aprofundiment iteratiu per temps, quiescence amb amenaces,
     * PVS, LMR i null move, amb l'heurística de pesos material 14, fragilitat 0 i avanç 1.
     */
    public MyPlayer(String name) {
        this(name, 0, true, true, true, true, 14, 0);
    }

    /**
     * Crea un jugador alfa-beta amb l'heurística per defecte, sense quiescence ni cap altra millora de cerca.
     *
     * @param depth profunditat fixa si és &gt; 0; si és &lt;= 0, aprofundiment iteratiu limitat pel temps
     */
    public MyPlayer(String name, int depth) {
        this(name, depth, new Heuristic(), false, false, false);
    }

    /**
     * Crea un jugador alfa-beta amb els pesos de l'heurística indicats. Si posem pes 0 és com desactivar el terme. 
     */
    public MyPlayer(String name, int depth, int wMaterial, int wThreat, int wFragility, int wRace) {
        this(name, depth, new Heuristic(wMaterial, wThreat, wFragility, wRace), false, false, false);
    }

    /**
     * Crea un jugador alfa-beta amb l'heurística per defecte, i amb els killers i la history activats o no.
     */
    public MyPlayer(String name, int depth, boolean useKillers, boolean useHistory) {
        this(name, depth, new Heuristic(), useKillers, useHistory, false);
    }

    /**
     * Crea un jugador amb la quiescence activada o no i el pes indicat per al terme d'avanç (la resta de pesos, per
     * defecte). Amb {@code safeAdvance}, el bonus de les últimes files no compta si una pedra rival toca la pedra.
     */
    public MyPlayer(String name, int depth, boolean quiescence, int wAdvance, boolean safeAdvance) {
        this(name, depth, new Heuristic(wAdvance, safeAdvance), false, false, quiescence, false, false, false, false);
    }

    /**
     * Crea un jugador amb quiescence i avanç de pes 1, i amb PVS, LMR, quiescence amb amenaces, killers i history
     * activats o no per separat.
     */
    public MyPlayer(String name, int depth, boolean pvs, boolean lmr, boolean qThreat, boolean useKillers,
            boolean useHistory) {
        this(name, depth, new Heuristic(1, false), useKillers, useHistory, true, pvs, lmr, qThreat, false);
    }

    /**
     * Crea un jugador amb quiescence i avanç de pes 1, amb PVS, LMR, quiescence amb amenaces i null move activats o
     * no per separat, i amb els pesos de material i fragilitat indicats. Sense killers ni history.
     */
    public MyPlayer(String name, int depth, boolean pvs, boolean lmr, boolean qThreat, boolean nullMove,
            int wMaterial, int wFragility) {
        this(name, depth, new Heuristic(wMaterial, 0, wFragility, 0, 1, false), false, false, true, pvs, lmr, qThreat,
                nullMove);
    }

    /** Crea un jugador amb l'heurística i les opcions d'ordenació i de quiescence indicades, no té millores. */
    private MyPlayer(String name, int depth, Heuristic heuristic, boolean useKillers, boolean useHistory,
            boolean quiescence) {
        this(name, depth, heuristic, useKillers, useHistory, quiescence, false, false, false, false);
    }

    /** Constructor comú. Guarda la configuració i crea l'ordenador de jugades i la taula de transposició. */
    private MyPlayer(String name, int depth, Heuristic heuristic, boolean useKillers, boolean useHistory,
            boolean quiescence, boolean pvs, boolean lmr, boolean qThreat, boolean nullMove) {
        this.name = name;
        this.fixedDepth = depth;
        this.heuristic = heuristic;
        this.quiescence = quiescence;
        this.pvs = pvs;
        this.lmr = lmr;
        this.qThreat = qThreat;
        this.nullMove = nullMove;
        this.orderer = new MoveOrderer(useKillers, useHistory);
        this.tt = new TranspositionTable(TT_SIZE);
    }

    /**
     * Tria la jugada per a la posició {@code s}. Fa aprofundiment iteratiu fins que arriba
     * el timeout o la profunditat fixa, i retorna la millor jugada de l'última iteració completa. S'atura abans si
     * troba una victòria o una derrota segura. Si només hi ha una jugada legal, la retorna sense cercar.
     */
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

        ZobristStatus root = new ZobristStatus(s);   
        List<Move> moves = root.getMoves();
        // Cas trivial: una sola jugada legal, no cal pensar.
        if (moves.size() == 1) {
            return new PlayerMove(moves.get(0), 0, 0, SearchType.MINIMAX_IDS);
        }

        // si el timeout arriba abans d'acabar fins i tot la profunditat 1, retornem aquesta.
        Move bestMove = moves.get(0);
        int lastCompletedDepth = 0;
        int maxDepth;
        if (fixedDepth > 0) {
            maxDepth = fixedDepth;
        } else {
            maxDepth = MAX_DEPTH;
        }

        for (int depth = 1; depth <= maxDepth; depth++) {
            Move candidate = searchRoot(root, depth, bestMove);
            if (timeoutReached) {
                break;                         
            }
            bestMove = candidate;
            lastCompletedDepth = depth;
            if (Math.abs(lastRootValue) >= WIN) {
                break;                         // victòria o derrota segura pq anar més avall no canvia res
            }
        }
        return new PlayerMove(bestMove, nodes, lastCompletedDepth, SearchType.MINIMAX_IDS);
    }

    /**
     * Fa una iteració d'alfa-beta a profunditat {@code depth} des de l'arrel, mirant primer {@code prevBest}.
     * Retorna la millor jugada i en deixa el valor a {@link #lastRootValue}. Si arriba el timeout, el resultat
     * queda incomplet.
     */
    private Move searchRoot(ZobristStatus s, int depth, Move prevBest) {
        List<Move> moves = new ArrayList<>(s.getMoves());   
        orderer.order(moves, s, 0, prevBest);

        Move best = moves.get(0);
        int bestVal = -INF;
        int alfa = -INF;
        // A l'arrel no consultem la taula perq ja ordenem amb prevBest.
        boolean first = true;
        for (int i = 0; i < moves.size(); i++) {
            Move m = moves.get(i);
            ZobristStatus fill = new ZobristStatus(s);
            fill.movePiece(m);
            int val;
            if (!pvs || first) {
                val = min(fill, depth - 1, alfa, INF, 1);
            } else {
                // pvs: si aquesta jugada supera a alfa amb finestra nula, es busca el valor exacte.
                val = min(fill, depth - 1, alfa, alfa + 1, 1);
                if (!timeoutReached && val > alfa) {
                    val = min(fill, depth - 1, alfa, INF, 1);
                }
            }
            first = false;
            if (timeoutReached) {
                break;                         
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

    /** Retorna el valor de la millor jugada a l'arrel de l'última iteració. */
    int getLastRootValue() {
        return lastRootValue;
    }

    /** Indica que s'ha acabat el temps: la cerca s'atura al següent node que visiti. */
    @Override
    public void timeout() {
        timeoutReached = true;
    }

    /** Retorna el nom del jugador. */
    @Override
    public String getName() {
        return name;
    }

    /** Retorna el valor heurístic de la posició {@code s} des del punt de vista del jugador {@code p}. */
    private int evaluate(GameStatus s, PlayerType p) {
        return heuristic.evaluate(s, p);
    }

    /**
     * Retorna el valor d'una partida acabada des del punt de vista de {@code jo}: WIN + depth si guanyo,
     * -WIN - depth si perdo i 0 si és empat. Sumar la profunditat restant fa que valguin més les victòries més ràpides.
     */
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

    /**
     * Node d'alfa-beta on mou {@code jo}: retorna el valor màxim de la posició a profunditat {@code depth}.
     * Consulta i actualitza la taula de transposició, prova la poda de null move, ordena les jugades i les cerca
     * amb LMR i PVS. A profunditat 0 avalua la posició amb la quiescence o, si no està activada, amb l'heurística.
     */
    private int max(ZobristStatus s, int depth, int alfa, int beta, int ply) {
        if (timeoutReached) {
            return 0;                          
        }
        int alfaOrig = alfa;                   
        int betaOrig = beta;
        int bestVal = -INF;
        Move bestMove = null;
        ++nodes; 
        
        if (s.isGameOver()){
            return valorTerminal(s, depth);
        }
        if (depth == 0) {
            if (quiescence) {
                return quiesceMax(s, alfa, beta, 0);
            } else {
                return evaluate(s, jo);
            }
        }
        // Consulta a la taula, abans de generar les jugades i si ens deixa retornar ens les estalviem.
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

        if (nullMove && depth >= NM_R + 1 && beta < WIN - MAX_DEPTH && s.getLastMove() != null
                && s.getStoneCount(jo) > 3 && !opponentThreatens(s) && evaluate(s, jo) >= beta) {
            int v = min(s.nullMove(), depth - 1 - NM_R, beta - 1, beta, ply + 1);
            if (timeoutReached) {
                return 0;
            }
            if (v >= beta) {
                return beta;
            }
        }
        List<Move> moves = s.getMoves(); 
        orderer.order(moves, s, ply, ttMove); 
        int idx = 0;                           // posició de la jugada a la llista 
        for (int k = 0; k < moves.size(); k++) {
            Move m = moves.get(k);
            ZobristStatus fill = new ZobristStatus(s);
            fill.movePiece(m);
            int val = 0;
            boolean done = false;
            if (lmr && idx >= LMR_FROM && depth >= LMR_MIN_DEPTH && canReduce(m, s)) {
                // Si no supera alfa, ens la quedem.
                val = min(fill, depth - 2, alfa, alfa + 1, ply + 1);
                done = val <= alfa;
            }
            if (!done) {
                if (!pvs || idx == 0) {
                    val = min(fill, depth - 1, alfa, beta, ply + 1);
                } else {
                    // només si supera alfa i no talla es torna a buscar amb la sencera.
                    val = min(fill, depth - 1, alfa, alfa + 1, ply + 1);
                    if (!timeoutReached && val > alfa && val < beta) {
                        val = min(fill, depth - 1, alfa, beta, ply + 1);
                    }
                }
            }
            idx++;
            if (timeoutReached) {
                return 0;                      // abans del store no es guarda res fals
            }
            if (val > bestVal) {
                bestVal = val;
                bestMove = m;
            }
            alfa = Math.max(alfa, bestVal);
            if (alfa >= beta) {
                if (!m.isExplosion()) {          // les explosions ja estan ordenades per balanç
                    orderer.storeKiller(m, ply);
                    orderer.updateHistory(m, depth);
                }
                break;                         
            }
        }
        tt.store(s.getHash(), depth, toTT(bestVal, depth), flag(bestVal, alfaOrig, betaOrig), bestMove);
        return bestVal;
    }
    
    /**
     * retorna el valor mínim de la posició a profunditat {@code depth}.
     */
    private int min(ZobristStatus s, int depth, int alfa, int beta, int ply) {
        if (timeoutReached) {
            return 0;                          
        }
        int alfaOrig = alfa;                   
        int betaOrig = beta;
        int bestVal = INF;
        Move bestMove = null;
        ++nodes; 

        if (s.isGameOver()){
            return valorTerminal(s, depth);
        }
        if (depth == 0) {
            if (quiescence) {
                return quiesceMin(s, alfa, beta, 0);
            } else {
                return evaluate(s, jo);
            }
        }
        Move ttMove = null;
        int i = tt.find(s.getHash());
        if (i >= 0) {
            ttMove = tt.getMove(i);            
            if (tt.getDepth(i) >= depth) {     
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
        if (nullMove && depth >= NM_R + 1 && alfa > -WIN + MAX_DEPTH && s.getLastMove() != null
                && s.getStoneCount(jo.opposite()) > 3 && !opponentThreatens(s) && evaluate(s, jo) <= alfa) {
            int v = max(s.nullMove(), depth - 1 - NM_R, alfa, alfa + 1, ply + 1);
            if (timeoutReached) {
                return 0;
            }
            if (v <= alfa) {
                return alfa;
            }
        }
        List<Move> moves = s.getMoves(); 
        orderer.order(moves, s, ply, ttMove); 
        int idx = 0;                           
        for (int k = 0; k < moves.size(); k++) {
            Move m = moves.get(k);
            ZobristStatus fill = new ZobristStatus(s);
            fill.movePiece(m);
            int val = 0;
            boolean done = false;
            if (lmr && idx >= LMR_FROM && depth >= LMR_MIN_DEPTH && canReduce(m, s)) {
                val = max(fill, depth - 2, beta - 1, beta, ply + 1);
                done = val >= beta;
            }
            if (!done) {
                if (!pvs || idx == 0) {
                    val = max(fill, depth - 1, alfa, beta, ply + 1);
                } else {
                    val = max(fill, depth - 1, beta - 1, beta, ply + 1);
                    if (!timeoutReached && val < beta && val > alfa) {
                        val = max(fill, depth - 1, alfa, beta, ply + 1);
                    }
                }
            }
            idx++;
            if (timeoutReached) {
                return 0;                      
            }
            if (val < bestVal) {
                bestVal = val;
                bestMove = m;
            }
            beta = Math.min(beta, bestVal);
            if (alfa >= beta) {
                if (!m.isExplosion()) {          
                    orderer.storeKiller(m, ply);
                    orderer.updateHistory(m, depth);
                }
                break;                         
            }
        }
        tt.store(s.getHash(), depth, toTT(bestVal, depth), flag(bestVal, alfaOrig, betaOrig), bestMove);
        return bestVal;
    }

    /**
     * Quiescence on mou {@code jo}: continua la cerca des d'una fulla només amb les jugades tàctiques
     * ({@link #tacticalMoves}) fins que la posició queda tranquil·la, i en retorna el valor màxim. L'heurística de la
     * posició, el stand pat, fa de cota inferior. Si el rival amenaça de guanyar a la jugada següent, no hi ha stand
     * pat i només es miren la victòria immediata o les defenses. No fa servir la taula de transposició.
     *
     * @param qply jugades fetes dins de la quiescence (0 = la fulla de la cerca normal)
     */
    private int quiesceMax(ZobristStatus s, int alfa, int beta, int qply) {
        if (timeoutReached) {
            return 0;                          
        }
        if (s.isGameOver()) {
            return valorTerminal(s, -qply);    // passada la fulla com més lluny menys val la victòria
        }
        List<Move> moves;
        int bestVal;
        if (qThreat && opponentThreatens(s)) {
            // El rival guanya a la jugada següent si no fem res per això no ens podem plantar.
            moves = tacticalMoves(s);
            if (!isImmediateWin(moves, s)) {
                moves = defences(s);
                if (moves.isEmpty()) {
                    return lossForMover(s, qply);
                }
            }
            bestVal = -INF;
        } else {
            int standPat = evaluate(s, jo);
            if (standPat >= beta) {
                return standPat;               // ja és prou bo sense fer res tàctic per tant poda beta
            }
            bestVal = standPat;
            alfa = Math.max(alfa, standPat);
            moves = tacticalMoves(s);        
        }
        for (int i = 0; i < moves.size(); i++) {
            Move m = moves.get(i);
            ++nodes;                           
            ZobristStatus fill = new ZobristStatus(s);   // el hash no es fa servir aquí, el movePiece ràpid si 
            fill.movePiece(m);
            int val = quiesceMin(fill, alfa, beta, qply + 1);
            if (timeoutReached) {
                return 0;
            }
            bestVal = Math.max(bestVal, val);
            alfa = Math.max(alfa, bestVal);
            if (alfa >= beta) {
                break;
            }
        }
        return bestVal;
    }

    /**
     * Quiescence on mou el rival: funciona igual que {@link #quiesceMax}, minimitzant. L'heurística de la posició fa
     * de cota superior.
     */
    private int quiesceMin(ZobristStatus s, int alfa, int beta, int qply) {
        if (timeoutReached) {
            return 0;
        }
        if (s.isGameOver()) {
            return valorTerminal(s, -qply);
        }
        List<Move> moves;
        int bestVal;
        if (qThreat && opponentThreatens(s)) {
            moves = tacticalMoves(s);
            if (!isImmediateWin(moves, s)) {
                moves = defences(s);
                if (moves.isEmpty()) {
                    return lossForMover(s, qply);
                }
            }
            bestVal = INF;
        } else {
            int standPat = evaluate(s, jo);
            if (standPat <= alfa) {
                return standPat;               
            }
            bestVal = standPat;
            beta = Math.min(beta, standPat);
            moves = tacticalMoves(s);
        }
        for (int i = 0; i < moves.size(); i++) {
            Move m = moves.get(i);
            ++nodes;
            ZobristStatus fill = new ZobristStatus(s);
            fill.movePiece(m);
            int val = quiesceMax(fill, alfa, beta, qply + 1);
            if (timeoutReached) {
                return 0;
            }
            bestVal = Math.min(bestVal, val);
            beta = Math.min(beta, bestVal);
            if (alfa >= beta) {
                break;                         
            }
        }
        return bestVal;
    }

    /**
     * Retorna cert si la LMR pot reduir la jugada {@code m}. Només els passos que acaben a més de 2 files de la meta
     * de qui mou. Les explosions no es redueixen.
     */
    private static boolean canReduce(Move m, GameStatus s) {
        if (m.isExplosion()) {
            return false;
        }
        return Math.abs(s.getGoalRow(s.getCurrentPlayer()) - m.getToY()) > 2;
    }

    /**
     * Retorna cert si el rival de qui mou té una pedra a la fila d'abans de la seva meta amb alguna casella lliure al
     * davant, bàsicament si pot guanyar a la jugada següent.
     */
    static boolean opponentThreatens(GameStatus s) {
        PlayerType op = s.getCurrentPlayer().opposite();
        int goal = s.getGoalRow(op);
        int from = goal - op.forward();
        int n = s.getSize();
        int c = op.getColor();
        for (int x = 0; x < n; x++) {
            if (s.getPos(x, from) != c) {
                continue;
            }
            for (int y = Math.max(0, x - 1); y <= Math.min(n - 1, x + 1); y++) {
                if (s.getPos(y, goal) == 0) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Retorna les explosions de qui mou que eliminen alguna pedra rival de la fila d'abans de la meta rival: les
     * pedres pròpies veïnes d'aquestes pedres, sense repeticions.
     */
    static List<Move> defences(GameStatus s) {
        PlayerType me = s.getCurrentPlayer();
        PlayerType op = me.opposite();
        int goal = s.getGoalRow(op);
        int from = goal - op.forward();
        int n = s.getSize();
        int colorJo = me.getColor();
        boolean[] vist = new boolean[n * n];
        List<Move> out = new ArrayList<>();
        for (int x = 0; x < n; x++) {
            if (s.getPos(x, from) != op.getColor()) {
                continue;
            }
            for (int yy = Math.max(0, from - 1); yy <= Math.min(n - 1, from + 1); yy++) {
                for (int xx = Math.max(0, x - 1); xx <= Math.min(n - 1, x + 1); xx++) {
                    if (s.getPos(xx, yy) == colorJo && !vist[yy * n + xx]) {
                        vist[yy * n + xx] = true;
                        out.add(Move.explosion(xx, yy));
                    }
                }
            }
        }
        return out;
    }

    /** Retorna cert si la llista de {@link #tacticalMoves} és una sola jugada que guanya la partida ara mateix. */
    private static boolean isImmediateWin(List<Move> tactical, GameStatus s) {
        if (tactical.size() != 1) {
            return false;
        }
        Move m = tactical.get(0);
        if (!m.isExplosion()) {
            return true;                       // tacticalMoves només retorna un pas si arriba a la meta
        }
        GameStatus c = new GameStatus(s);      // una sola explosió: pot ser la guanyadora o l'única amb balanç > 0
        c.movePiece(m);
        return c.isGameOver() && c.getWinner() == s.getCurrentPlayer();
    }

    /**
     * Retorna, des del punt de vista de {@code jo}, el valor de la derrota de qui mou a la jugada següent, a
     * {@code qply} jugades dins de la quiescence.
     */
    private int lossForMover(GameStatus s, int qply) {
        int d = -qply - 1;
        if (s.getCurrentPlayer() == jo) {
            return -WIN - d;
        } else {
            return WIN + d;
        }
    }

    /**
     * Retorna les jugades tàctiques de qui mou. Si té una jugada que guanya ara mateix (un pas a la fila del fons o
     * una explosió que elimina totes les pedres rivals), retorna només aquesta. Si no, retorna les explosions amb
     * balanç positiu que eliminen més pedres rivals que pròpies, i les retorna de més a menys balanç.
     */
    static List<Move> tacticalMoves(GameStatus s) {
        PlayerType me = s.getCurrentPlayer();
        int n = s.getSize();
        int colorJo = me.getColor();
        int goal = s.getGoalRow(me);
        int from = goal - me.forward();        // fila des d'on un pas arriba al fons
        for (int x = 0; x < n; x++) {
            if (s.getPos(x, from) != colorJo) {
                continue;
            }
            for (int y = Math.max(0, x - 1); y <= Math.min(n - 1, x + 1); y++) {
                if (s.getPos(y, goal) == 0) {
                    return List.of(Move.step(x, from, y, goal));
                }
            }
        }
        int myStones = s.getStoneCount(me);
        int pedresRival = s.getStoneCount(me.opposite());
        if (n == 8 && s instanceof ZobristStatus) {
            ZobristStatus z = (ZobristStatus) s;
            // Un bit per casella (bit = y * 8 + x), a 1 si hi ha una pedra d'aquell color.
            long myBits;
            if (colorJo == 1) {
                myBits = z.bboard1;
            } else {
                myBits = z.bboard2;
            }
            long bitsRival;
            if (colorJo == 1) {
                bitsRival = z.bboard2;
            } else {
                bitsRival = z.bboard1;
            }
            int count = 0;
            int[] balances = null, quadrats = null;
            for (long b = myBits; b != 0; b &= b - 1) {
                int square = Long.numberOfTrailingZeros(b);
                long veins = Heuristic.neighbours(square);
                int ownLost = Long.bitCount(veins & myBits) + 1;
                int oppLost = Long.bitCount(veins & bitsRival);
                if (oppLost == pedresRival && ownLost < myStones) {
                    return List.of(Move.explosion(square & 7, square >>> 3));
                }
                if (oppLost > ownLost) {
                    if (balances == null) {
                        balances = new int[16];
                        quadrats = new int[16];
                    } else if (count == balances.length) {
                        balances = java.util.Arrays.copyOf(balances, 2 * count);
                        quadrats = java.util.Arrays.copyOf(quadrats, 2 * count);
                    }
                    // inserció de més a menys balanç
                    int balance = oppLost - ownLost, j = count - 1;
                    while (j >= 0 && balances[j] < balance) {
                        balances[j + 1] = balances[j];
                        quadrats[j + 1] = quadrats[j];
                        j--;
                    }
                    balances[j + 1] = balance;
                    quadrats[j + 1] = square;
                    count++;
                }
            }
            if (count == 0) {
                return List.of();
            }
            List<Move> moves = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                moves.add(Move.explosion(quadrats[i] & 7, quadrats[i] >>> 3));
            }
            return moves;
        }
        List<int[]> candidates = new ArrayList<>();   
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                if (s.getPos(x, y) != colorJo) {
                    continue;
                }
                int ownLost = 0, oppLost = 0;          
                for (int yy = Math.max(0, y - 1); yy <= Math.min(n - 1, y + 1); yy++) {
                    for (int xx = Math.max(0, x - 1); xx <= Math.min(n - 1, x + 1); xx++) {
                        int u = s.getPos(xx, yy);
                        if (u == colorJo) {
                            ownLost++;
                        } else if (u != 0) {
                            oppLost++;
                        }
                    }
                }
                if (oppLost == pedresRival && ownLost < myStones) {
                    return List.of(Move.explosion(x, y));   // s'emporta totes les rivals i guanya
                }
                if (oppLost > ownLost) {               
                    candidates.add(new int[] {oppLost - ownLost, x, y});
                }
            }
        }
        candidates.sort((a, b) -> Integer.compare(b[0], a[0]));
        List<Move> moves = new ArrayList<>(candidates.size());
        for (int i = 0; i < candidates.size(); i++) {
            int[] cand = candidates.get(i);
            moves.add(Move.explosion(cand[1], cand[2]));
        }
        return moves;
    }

    /**
     * Converteix un valor per guardar-lo a la taula de transposició. Als valors de victòria o derrota els treu la
     * profunditat restant del node, perquè no depenguin de la profunditat on s'han trobat. La resta no canvien.
     */
    private static int toTT(int value, int depth) {
        // un valor que ve d'una entrada profunda pot ser una victòria o
        // derrota passat l'horitzó i també s'ha de convertir.
        if (value >= WIN - MAX_DEPTH) {
            return value - depth;
        } else if (value <= -WIN + MAX_DEPTH) {
            return value + depth;
        }
        return value;
    }

    /**
     * Operació inversa de {@link #toTT}: torna a sumar la profunditat restant del node actual als valors de victòria
     * o derrota llegits de la taula.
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
     * Retorna el tipus de valor que s'ha de guardar a la taula: LOWER si {@code bestVal} arriba a la beta original
     * i hi ha hagut tall, UPPER si no supera l'alfa original i EXACT si queda entre totes dues.
     */
    private static byte flag(int bestVal, int alfaOrig, int betaOrig) {
        if (bestVal >= betaOrig) {
            return TranspositionTable.LOWER;   // hi ha hagut tall i el valor real és com a mínim aquest
        } else if (bestVal <= alfaOrig) {
            return TranspositionTable.UPPER;   // cap jugada ha millorat alfa per tant el valor real és com a màxim aquest
        } else {
            return TranspositionTable.EXACT;
        }
    }
}