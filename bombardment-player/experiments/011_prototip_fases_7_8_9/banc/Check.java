import edu.upc.epsevg.prop.bombardment.*;
import edu.upc.epsevg.prop.bombardment.player.ZobristStatus;
import edu.upc.epsevg.prop.bombardment.player.Heuristic;
import java.util.*;
/** Compara ZobristStatus.movePiece (ràpid) amb GameStatus.movePiece a totes les jugades de partides aleatòries. */
public class Check {
    static final Heuristic[] H = {new Heuristic(1, false), new Heuristic(1, true), new Heuristic(10, 3, 2, 5, 1, true)};
    public static void main(String[] a) {
        Random r = new Random(7);
        long checked = 0, ends = 0;
        for (int g = 0; g < 3000; g++) {
            GameStatus s = new GameStatus(8);
            while (!s.isGameOver()) {
                List<Move> ms = s.getMoves();
                ZobristStatus z = new ZobristStatus(s);
                for (Move m : ms) {
                    GameStatus ref = new GameStatus(s); ref.movePiece(m);
                    ZobristStatus f = new ZobristStatus(z); f.movePiece(m);
                    if (!ref.equals(f) || ref.isGameOver() != f.isGameOver() || ref.getWinner() != f.getWinner()
                        || ref.isDraw() != f.isDraw()
                        || ref.getStoneCount(PlayerType.PLAYER1) != f.getStoneCount(PlayerType.PLAYER1)
                        || ref.getStoneCount(PlayerType.PLAYER2) != f.getStoneCount(PlayerType.PLAYER2)
                        || ref.getPlies() != f.getPlies() || !ref.getLastMove().equals(f.getLastMove())
                        || f.getHash() != f.computeHash() || !ref.getMoves().equals(f.getMoves()))
                        throw new AssertionError("diferent: " + s.toFen() + " " + m);
                    if (!f.isGameOver()) for (Heuristic h : H) for (PlayerType p : PlayerType.values())
                        if (h.evaluate(ref, p) != h.evaluate(f, p)) throw new AssertionError("heur " + ref.toFen());
                    if (!f.isGameOver() && !edu.upc.epsevg.prop.bombardment.player.TacHook.tac(ref).equals(edu.upc.epsevg.prop.bombardment.player.TacHook.tac(f)))
                        throw new AssertionError("tac " + ref.toFen());
                    checked++;
                    if (ref.isGameOver()) ends++;
                }
                s.movePiece(ms.get(r.nextInt(ms.size())));
            }
        }
        System.out.println("OK: " + checked + " jugades comprovades, " + ends + " finals de partida");
    }
}
