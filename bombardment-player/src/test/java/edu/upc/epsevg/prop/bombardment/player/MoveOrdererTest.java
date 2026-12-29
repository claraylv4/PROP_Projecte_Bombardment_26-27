package edu.upc.epsevg.prop.bombardment.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests de l'ordenació de jugades. */
class MoveOrdererTest {

    /** La history és per parella origen-destí: només puja el pas que ha tallat, no els altres de la mateixa pedra. */
    @Test
    void historyNomesPujaElPasQueHaTallat() {
        GameStatus s = new GameStatus(8);
        Move tall = Move.step(3, 1, 2, 2);
        List<Move> esperat = new ArrayList<>(s.getMoves());
        assertTrue(esperat.contains(tall));
        new MoveOrderer(false, true).order(esperat, s, 0, null);   // ordre sense cap tall
        esperat.remove(tall);
        esperat.add(0, tall);

        MoveOrderer orderer = new MoveOrderer(false, true);
        orderer.updateHistory(tall, 5);
        List<Move> moves = new ArrayList<>(s.getMoves());
        orderer.order(moves, s, 0, null);
        assertEquals(esperat, moves);
    }
}
