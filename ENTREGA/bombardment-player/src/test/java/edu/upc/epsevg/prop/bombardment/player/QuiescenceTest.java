package edu.upc.epsevg.prop.bombardment.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerMove;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests de la quiescence i de les jugades tàctiques que mira. Els FEN van de la fila 8 a la 1, amb W = blanques
 * (pugen) i B = negres. Coordenades: x = columna (a = 0), y = fila (1 = 0).
 */
class QuiescenceTest {

    /**
     * Trampa d'horitzó. Blanques e2 i f2, negra intrusa a e3 (les toca totes dues) i negra a h8.
     * Si les negres poden fer esclatar e3 amb e2 i f2 al costat, s'enduen les dues blanques i guanyen.
     * L'única jugada blanca que ho evita és f2-g3 (g3 ja no toca e3): totes les altres deixen dues blanques
     * tocant e3, i les explosions blanques s'enduen les dues blanques.
     */
    private static final String TRAMPA = ".......B/......../......../......../......../....B.../....WW../........ w";

    @Test
    void ambQuiescenceVeuLAmenacaDeLaFulla() {
        GameStatus s = GameStatus.fromFen(TRAMPA);
        // A profunditat 1, la fulla és la posició després de la jugada blanca, amb les negres per moure.
        // Sense quiescence s'avalua directament; amb quiescence es mira l'explosió de e3.
        PlayerMove amb = new MyPlayer("q", 1, true, 0, false).move(s);
        assertEquals(Move.step(5, 1, 6, 2), amb.getMove(), "amb quiescence ha jugat " + amb.getMove());

        // Comprovació de la posició: després de f2-g3, les negres no poden guanyar en una jugada.
        GameStatus c = new GameStatus(s);
        c.movePiece(amb.getMove());
        for (Move m : c.getMoves()) {
            GameStatus d = new GameStatus(c);
            d.movePiece(m);
            assertTrue(!d.isGameOver() || d.getWinner() != c.getCurrentPlayer(), "les negres guanyen amb " + m);
        }

        // Sense quiescence, a profunditat 1 no ho veu (només s'imprimeix: depèn de l'ordre dels empats).
        PlayerMove sense = new MyPlayer("sense", 1).move(s);
        System.out.println("trampa: amb quiescence " + amb.getMove() + ", sense " + sense.getMove());
    }

    @Test
    void posicioTranquilaNoCanviaRes() {
        // A la posició inicial, en 3 plies les pedres no es poden tocar: no hi ha cap jugada tàctica,
        // i la quiescence només fa el "stand pat". Mateixa jugada i mateixos nodes que sense quiescence.
        PlayerMove amb = new MyPlayer("q", 3, true, 0, false).move(new GameStatus(8));
        PlayerMove sense = new MyPlayer("sense", 3).move(new GameStatus(8));
        assertEquals(sense.getMove(), amb.getMove());
        assertEquals(sense.getNumberOfNodesExplored(), amb.getNumberOfNodesExplored());
    }

    @Test
    void tacticalMovesTriaLaJugadaGuanyadora() {
        // Blanca a d7: d7-d8 (o c8, e8) guanya. Es retorna només aquella jugada.
        GameStatus s = GameStatus.fromFen(".......B/...W..../......../......../......../......../......../........ w");
        List<Move> t = MyPlayer.tacticalMoves(s);
        assertEquals(1, t.size());
        GameStatus c = new GameStatus(s);
        c.movePiece(t.get(0));
        assertTrue(c.isGameOver() && c.getWinner() == s.getCurrentPlayer());
    }

    @Test
    void tacticalMovesNomesExplosionsAmbBalancPositiu() {
        // Blanca a d6 tocant c7, d7, e7 (+2) i blanca a a1 lluny de tot (-1). Negres a h8 perquè no guanyi.
        GameStatus s = GameStatus.fromFen(".......B/..BBB.../...W..../......../......../......../......../W....... w");
        List<Move> t = MyPlayer.tacticalMoves(s);
        assertEquals(List.of(Move.explosion(3, 5)), t);
        assertEquals(2, s.explosionBalance(3, 5));
        // A la posició inicial no n'hi ha cap.
        assertTrue(MyPlayer.tacticalMoves(new GameStatus(8)).isEmpty());
    }

    @Test
    void tacticalMovesCoincideixAmbGetMoves() {
        // Contra la definició directa (getMoves + explosionBalance) en moltes posicions aleatòries:
        // si hi ha una jugada guanyadora es retorna sola; si no, exactament les explosions amb balanç > 0.
        for (int seed = 0; seed < 300; seed++) {
            GameStatus s = TestUtils.randomPosition(seed, 10 + seed % 50);
            if (s.isGameOver()) {
                continue;
            }
            List<Move> t = MyPlayer.tacticalMoves(s);
            boolean hiHaGuanyadora = false;
            for (Move m : s.getMoves()) {
                GameStatus c = new GameStatus(s);
                c.movePiece(m);
                if (c.isGameOver() && c.getWinner() == s.getCurrentPlayer()) {
                    hiHaGuanyadora = true;
                }
            }
            if (hiHaGuanyadora) {
                assertEquals(1, t.size(), "seed " + seed);
                GameStatus c = new GameStatus(s);
                c.movePiece(t.get(0));
                assertTrue(c.isGameOver() && c.getWinner() == s.getCurrentPlayer(), "seed " + seed);
            } else {
                long esperades = s.getMoves().stream()
                        .filter(m -> m.isExplosion() && s.explosionBalance(m.getFromX(), m.getFromY()) > 0)
                        .count();
                assertEquals(esperades, t.size(), "seed " + seed + ": " + s.toFen());
                for (int i = 0; i < t.size(); i++) {
                    Move m = t.get(i);
                    assertTrue(m.isExplosion() && s.explosionBalance(m.getFromX(), m.getFromY()) > 0);
                    if (i > 0) {
                        Move p = t.get(i - 1);
                        assertTrue(s.explosionBalance(p.getFromX(), p.getFromY())
                                >= s.explosionBalance(m.getFromX(), m.getFromY()), "ordre, seed " + seed);
                    }
                }
            }
        }
    }
}
