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

    /** Mida de la taula de transposició: 2^20 entrades (~19 MB). */
    private static final int TT_SIZE = 1 << 20;
    /** Taula de transposició. Cada jugador té la seva i es conserva entre jugades. */
    private final TranspositionTable tt;
    /** "jo" de la jugada anterior: si canvia, cal buidar la taula (els valors són des del punt de vista de jo). */
    private PlayerType prevJo;

    /** Ordenació de jugades. Killers i history es poden activar amb el constructor de 4 paràmetres. */
    private final MoveOrderer orderer;

    /** Quiescence a les fulles (v0.8): vegeu {@link #quiesceMax}. S'activa amb el constructor de 5 paràmetres. */
    private final boolean quiescence;

    /** PVS (v0.9): a partir del segon fill, finestra nul·la; si la prova falla, es torna a cercar. */
    private final boolean pvs;
    /** LMR (v0.9): passos tranquils del final de la llista, un nivell menys (vegeu {@link #canReduce}). */
    private final boolean lmr;
    /** Quiescence amb amenaces (v0.9): sense stand pat si el rival guanya a la jugada següent. */
    private final boolean qThreat;
    /** Null move (v1.0): si passant el torn el rival tot i així no arriba a la cota, es talla (vegeu {@link #max}). */
    private final boolean nullMove;
    /** Null move: la cerca després de passar el torn es fa amb NM_R nivells menys (R = 3 era pitjor, experiment 011). */
    private static final int NM_R = 2;
    /** LMR: es redueix a partir d'aquesta posició de la llista ordenada (0 = la primera jugada). */
    private static final int LMR_FROM = 3;
    /** LMR: només als nodes amb aquesta profunditat restant o més (perquè la cerca reduïda no quedi a 0). */
    private static final int LMR_MIN_DEPTH = 3;

    /**
     * Jugador per a la competició (v1.0): v0.9 (quiescence + PVS + LMR + amenaces) més null move, amb l'heurística
     * material 14, fragilitat 0 i avanç 1. Sense killers ni history.
     */
    public MyPlayer() {
        this("PROPlemes");
    }

    public MyPlayer(String name) {
        this(name, 0, true, true, true, true, 14, 0);
    }

    /**
     * @param depth &gt; 0: profunditat fixa; &lt;= 0: aprofundiment iteratiu per temps.
     * (No hi ha MyPlayer(int): PlayerFactory tria el constructor pel nombre d'arguments i es podria confondre amb MyPlayer(String).)
     */
    public MyPlayer(String name, int depth) {
        this(name, depth, new Heuristic(), false, false, false);
    }

    /**
     * Per als challenges i l'ablació: profunditat (&lt;= 0 = IDS) i pesos de la heurística (0 = terme desactivat).
     * Exemple: {@code MyPlayer(senseCursa,0,10,8,2,0)}.
     */
    public MyPlayer(String name, int depth, int wMaterial, int wThreat, int wFragility, int wRace) {
        this(name, depth, new Heuristic(wMaterial, wThreat, wFragility, wRace), false, false, false);
    }

    /**
     * Per als challenges de l'ordenació: activa o desactiva killers i history (heurística per defecte).
     * Exemple: {@code MyPlayer(killers,0,true,false)}.
     */
    public MyPlayer(String name, int depth, boolean useKillers, boolean useHistory) {
        this(name, depth, new Heuristic(), useKillers, useHistory, false);
    }

    /**
     * Per als challenges de la v0.8: quiescence i terme d'avanç de l'heurística (la resta de pesos, per defecte).
     * Exemple: {@code MyPlayer(Q,0,true,0,false)} = només quiescence; {@code MyPlayer(A,0,false,1,true)} = avanç segur.
     */
    public MyPlayer(String name, int depth, boolean quiescence, int wAdvance, boolean safeAdvance) {
        this(name, depth, new Heuristic(wAdvance, safeAdvance), false, false, quiescence, false, false, false, false);
    }

    /**
     * Per als challenges de la v0.9: QA (quiescence + avanç pes 1) més PVS, LMR, quiescence amb amenaces,
     * killers i history, cadascun activable per separat.
     * Exemple: {@code MyPlayer(PLT,0,true,true,true,false,false)}; tot a false = v0.8 (QA).
     */
    public MyPlayer(String name, int depth, boolean pvs, boolean lmr, boolean qThreat, boolean useKillers,
            boolean useHistory) {
        this(name, depth, new Heuristic(1, false), useKillers, useHistory, true, pvs, lmr, qThreat, false);
    }

    /**
     * Per als challenges de la v1.0: PVS, LMR, quiescence amb amenaces i null move, i els pesos de material i
     * fragilitat (avanç 1, amenaça i cursa 0, sense killers ni history).
     * Exemple: {@code MyPlayer(C,0,true,true,true,true,14,0)} = el jugador per defecte;
     * {@code MyPlayer(v09,0,true,true,true,false,10,2)} = la v0.9.
     */
    public MyPlayer(String name, int depth, boolean pvs, boolean lmr, boolean qThreat, boolean nullMove,
            int wMaterial, int wFragility) {
        this(name, depth, new Heuristic(wMaterial, 0, wFragility, 0, 1, false), false, false, true, pvs, lmr, qThreat,
                nullMove);
    }

    private MyPlayer(String name, int depth, Heuristic heuristic, boolean useKillers, boolean useHistory,
            boolean quiescence) {
        this(name, depth, heuristic, useKillers, useHistory, quiescence, false, false, false, false);
    }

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
        boolean first = true;
        for (Move m : moves) {
            ZobristStatus fill = new ZobristStatus(s);
            fill.movePiece(m);
            int val;
            if (!pvs || first) {
                val = min(fill, depth - 1, alfa, INF, 1);
            } else {
                // PVS: "aquesta jugada supera alfa?" amb finestra nul·la; si sí, es busca el valor exacte.
                val = min(fill, depth - 1, alfa, alfa + 1, 1);
                if (!timeoutReached && val > alfa) {
                    val = min(fill, depth - 1, alfa, INF, 1);
                }
            }
            first = false;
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

    /** Valor a l'arrel de l'última iteració (per als tests). */
    int getLastRootValue() {
        return lastRootValue;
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

    private int max(ZobristStatus s, int depth, int alfa, int beta, int ply) {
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
            return quiescence ? quiesceMax(s, alfa, beta, 0) : evaluate(s, jo);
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
        // Null move: si ja estem per sobre de beta i, fins i tot passant el torn, el rival no ens hi fa baixar
        // (cerca reduïda amb finestra nul·la), la posició és prou bona per tallar sense mirar cap jugada.
        // No es fa: dues vegades seguides (getLastMove() == null després d'un null move), amb 3 pedres o menys
        // (els finals, on moure pot ser dolent), si el rival guanya a la jugada següent, ni amb valors de victòria.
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
        int idx = 0;                           // posició de la jugada a la llista ordenada (per a PVS i LMR)
        for (Move m : moves) {
            ZobristStatus fill = new ZobristStatus(s);
            fill.movePiece(m);
            int val = 0;
            boolean done = false;
            if (lmr && idx >= LMR_FROM && depth >= LMR_MIN_DEPTH && canReduce(m, s)) {
                // LMR: cerca reduïda (un nivell menys) amb finestra nul·la. Si no supera alfa, ens la quedem.
                val = min(fill, depth - 2, alfa, alfa + 1, ply + 1);
                done = val <= alfa;
            }
            if (!done) {
                if (!pvs || idx == 0) {
                    val = min(fill, depth - 1, alfa, beta, ply + 1);
                } else {
                    // PVS: finestra nul·la; només si supera alfa (i no talla) es torna a cercar amb la sencera.
                    val = min(fill, depth - 1, alfa, alfa + 1, ply + 1);
                    if (!timeoutReached && val > alfa && val < beta) {
                        val = min(fill, depth - 1, alfa, beta, ply + 1);
                    }
                }
            }
            idx++;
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
    
    private int min(ZobristStatus s, int depth, int alfa, int beta, int ply) {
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
            return quiescence ? quiesceMin(s, alfa, beta, 0) : evaluate(s, jo);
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
        // Null move (simètric a max): el rival passa el torn i, tot i així, no puja per sobre d'alfa.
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
        int idx = 0;                           // posició de la jugada a la llista ordenada (per a PVS i LMR)
        for (Move m : moves) {
            ZobristStatus fill = new ZobristStatus(s);
            fill.movePiece(m);
            int val = 0;
            boolean done = false;
            if (lmr && idx >= LMR_FROM && depth >= LMR_MIN_DEPTH && canReduce(m, s)) {
                // LMR (simètric a max): si la cerca reduïda no baixa de beta, ens la quedem.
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

    // ------------------------------------------------------------------ quiescence (v0.8)

    /**
     * Quiescence per al jugador que maximitza ({@code jo} mou). S'hi arriba a les fulles de la cerca normal
     * (depth == 0): en comptes d'avaluar directament, es continuen mirant només les jugades tàctiques
     * ({@link #tacticalMoves}) fins que la posició queda tranquil·la. Evita l'efecte horitzó: avaluar una posició
     * on qui mou té una explosió guanyadora pendent, com si no hi fos.
     *
     * <p>"Stand pat": qui mou sempre pot no fer cap jugada tàctica (i fer un pas tranquil), i llavors la posició
     * val el que diu l'heurística. Per això l'heurística és una cota inferior del valor per a max: si ja arriba
     * a beta, es talla sense mirar cap jugada.
     *
     * <p>No consulta ni omple la taula de transposició. Acaba sempre: una explosió amb balanç positiu treu com a
     * mínim 3 pedres del tauler (ella mateixa i 2 rivals), i una jugada guanyadora acaba la partida.
     *
     * @param qply jugades fetes dins de la quiescence (0 = la fulla de la cerca normal, que ja s'ha comptat)
     */
    private int quiesceMax(ZobristStatus s, int alfa, int beta, int qply) {
        if (timeoutReached) {
            return 0;                          // la iteració es descartarà
        }
        if (s.isGameOver()) {
            return valorTerminal(s, -qply);    // més enllà de la fulla: com més lluny, menys val la victòria
        }
        List<Move> moves;
        int bestVal;
        if (qThreat && opponentThreatens(s)) {
            // El rival guanya a la jugada següent si no hi fem res: no es pot fer stand pat.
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
                return standPat;               // ja és prou bo sense fer res tàctic: poda beta
            }
            bestVal = standPat;
            alfa = Math.max(alfa, standPat);
            moves = tacticalMoves(s);          // després del stand pat: si ja talla, ens l'estalviem
        }
        for (Move m : moves) {
            ++nodes;                           // cada fill de la quiescence és un node nou
            ZobristStatus fill = new ZobristStatus(s);   // el hash no es fa servir aquí, però sí el movePiece ràpid
            fill.movePiece(m);
            int val = quiesceMin(fill, alfa, beta, qply + 1);
            if (timeoutReached) {
                return 0;
            }
            bestVal = Math.max(bestVal, val);
            alfa = Math.max(alfa, bestVal);
            if (alfa >= beta) {
                break;                         // poda beta
            }
        }
        return bestVal;
    }

    /** El mateix que {@link #quiesceMax} per al jugador que minimitza: l'heurística és una cota superior. */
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
                return standPat;               // poda alfa
            }
            bestVal = standPat;
            beta = Math.min(beta, standPat);
            moves = tacticalMoves(s);
        }
        for (Move m : moves) {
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
                break;                         // poda alfa
            }
        }
        return bestVal;
    }

    /**
     * LMR: només es redueixen els passos tranquils, els que després de moure queden a més de 2 files de la meta.
     * Les explosions i els passos que s'acosten a la meta (amenaces) es miren sempre a la profunditat normal.
     */
    private static boolean canReduce(Move m, GameStatus s) {
        if (m.isExplosion()) {
            return false;
        }
        return Math.abs(s.getGoalRow(s.getCurrentPlayer()) - m.getToY()) > 2;
    }

    /** Cert si el rival (qui no mou) té una pedra a la fila d'abans de la seva meta amb una casella lliure al davant. */
    static boolean opponentThreatens(GameStatus s) {
        PlayerType opp = s.getCurrentPlayer().opposite();
        int goal = s.getGoalRow(opp);
        int from = goal - opp.forward();
        int n = s.getSize();
        int c = opp.getColor();
        for (int x = 0; x < n; x++) {
            if (s.getPos(x, from) != c) {
                continue;
            }
            for (int tx = Math.max(0, x - 1); tx <= Math.min(n - 1, x + 1); tx++) {
                if (s.getPos(tx, goal) == 0) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Defenses contra l'amenaça: explosions de pedres pròpies que toquen alguna pedra rival amenaçadora
     * (encara que tinguin balanç negatiu). Bloquejar no es pot: la meta del rival és la fila de sortida pròpia
     * i les pedres només avancen.
     */
    static List<Move> defences(GameStatus s) {
        PlayerType me = s.getCurrentPlayer();
        PlayerType opp = me.opposite();
        int goal = s.getGoalRow(opp);
        int from = goal - opp.forward();
        int n = s.getSize();
        int mine = me.getColor();
        boolean[] seen = new boolean[n * n];
        List<Move> out = new ArrayList<>();
        for (int x = 0; x < n; x++) {
            if (s.getPos(x, from) != opp.getColor()) {
                continue;
            }
            for (int yy = Math.max(0, from - 1); yy <= Math.min(n - 1, from + 1); yy++) {
                for (int xx = Math.max(0, x - 1); xx <= Math.min(n - 1, x + 1); xx++) {
                    if (s.getPos(xx, yy) == mine && !seen[yy * n + xx]) {
                        seen[yy * n + xx] = true;
                        out.add(Move.explosion(xx, yy));
                    }
                }
            }
        }
        return out;
    }

    /** Cert si la llista de tacticalMoves és una sola jugada que guanya ara mateix. */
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
     * Valor des de jo d'una posició on qui mou perd a la jugada següent, a qply + 1 de la fulla
     * (mateixa convenció que valorTerminal(s, -qply)). No es pot fer servir valorTerminal: la partida
     * encara no s'ha acabat i getWinner() és null.
     */
    private int lossForMover(GameStatus s, int qply) {
        int d = -qply - 1;
        return s.getCurrentPlayer() == jo ? -WIN - d : WIN + d;
    }

    /**
     * Jugades tàctiques de qui mou, les úniques que mira la quiescence:
     * <ul>
     * <li>una jugada que guanya ara mateix (un pas a la fila del fons, o una explosió que s'endú totes les pedres
     * rivals i no totes les pròpies): si n'hi ha una, es retorna només aquesta, perquè no cal mirar res més;</li>
     * <li>si no, les explosions amb balanç positiu (s'enduen més pedres rivals que pròpies), de més a menys balanç.</li>
     * </ul>
     * No crida getMoves(): recorre el tauler una vegada, perquè a les fulles normalment no n'hi ha cap.
     */
    static List<Move> tacticalMoves(GameStatus s) {
        PlayerType me = s.getCurrentPlayer();
        int n = s.getSize();
        int mine = me.getColor();
        int goal = s.getGoalRow(me);
        int from = goal - me.forward();        // fila des d'on un pas arriba al fons
        for (int x = 0; x < n; x++) {
            if (s.getPos(x, from) != mine) {
                continue;
            }
            for (int tx = Math.max(0, x - 1); tx <= Math.min(n - 1, x + 1); tx++) {
                if (s.getPos(tx, goal) == 0) {
                    return List.of(Move.step(x, from, tx, goal));
                }
            }
        }
        int myStones = s.getStoneCount(me);
        int theirStones = s.getStoneCount(me.opposite());
        if (n == 8 && s instanceof ZobristStatus) {
            // v1.0: el mateix recorregut amb bitboards (mateix ordre: y, després x), per a 8x8.
            ZobristStatus z = (ZobristStatus) s;
            long mineBB = mine == 1 ? z.bb1 : z.bb2;
            long theirBB = mine == 1 ? z.bb2 : z.bb1;
            int k = 0;
            int[] bal = null, sqs = null;
            for (long b = mineBB; b != 0; b &= b - 1) {
                int sq = Long.numberOfTrailingZeros(b);
                long nb = Heuristic.neighbours(sq);
                int own = Long.bitCount(nb & mineBB) + 1;
                int opp = Long.bitCount(nb & theirBB);
                if (opp == theirStones && own < myStones) {
                    return List.of(Move.explosion(sq & 7, sq >>> 3));
                }
                if (opp > own) {
                    if (bal == null) {
                        bal = new int[16];
                        sqs = new int[16];
                    } else if (k == bal.length) {
                        bal = java.util.Arrays.copyOf(bal, 2 * k);
                        sqs = java.util.Arrays.copyOf(sqs, 2 * k);
                    }
                    // inserció estable, de més a menys balanç
                    int v = opp - own, j = k - 1;
                    while (j >= 0 && bal[j] < v) {
                        bal[j + 1] = bal[j];
                        sqs[j + 1] = sqs[j];
                        j--;
                    }
                    bal[j + 1] = v;
                    sqs[j + 1] = sq;
                    k++;
                }
            }
            if (k == 0) {
                return List.of();
            }
            List<Move> moves = new ArrayList<>(k);
            for (int i = 0; i < k; i++) {
                moves.add(Move.explosion(sqs[i] & 7, sqs[i] >>> 3));
            }
            return moves;
        }
        List<int[]> cand = new ArrayList<>();  // {balanç, x, y}
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                if (s.getPos(x, y) != mine) {
                    continue;
                }
                int own = 0, opp = 0;          // pedres que s'enduria l'explosió (own inclou la que esclata)
                for (int yy = Math.max(0, y - 1); yy <= Math.min(n - 1, y + 1); yy++) {
                    for (int xx = Math.max(0, x - 1); xx <= Math.min(n - 1, x + 1); xx++) {
                        int u = s.getPos(xx, yy);
                        if (u == mine) {
                            own++;
                        } else if (u != 0) {
                            opp++;
                        }
                    }
                }
                if (opp == theirStones && own < myStones) {
                    return List.of(Move.explosion(x, y));   // s'endú totes les rivals: guanya
                }
                if (opp > own) {               // balanç = opp - own, el mateix que explosionBalance()
                    cand.add(new int[] {opp - own, x, y});
                }
            }
        }
        cand.sort((a, b) -> Integer.compare(b[0], a[0]));
        List<Move> moves = new ArrayList<>(cand.size());
        for (int[] c : cand) {
            moves.add(Move.explosion(c[1], c[2]));
        }
        return moves;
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