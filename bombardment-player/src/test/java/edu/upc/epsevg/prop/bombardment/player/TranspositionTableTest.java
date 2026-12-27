package edu.upc.epsevg.prop.bombardment.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.upc.epsevg.prop.bombardment.Move;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Tests de {@link TranspositionTable}: guardar i recuperar entrades, entrades diferents a la mateixa posició de la
 * taula, reemplaçament, buidat, mida i codificació de les jugades.
 */
class TranspositionTableTest {

    private static final Move M1 = Move.step(0, 1, 0, 2);
    private static final Move M2 = Move.step(3, 1, 3, 2);

    @Test
    void taulaNovaEsBuida() {
        TranspositionTable t = new TranspositionTable(1024);
        assertEquals(-1, t.find(0L), "key 0 en una taula buida no s'ha de trobar");
        assertEquals(-1, t.find(123_456_789L));
    }

    @Test
    void guardaIRecupera() {
        TranspositionTable t = new TranspositionTable(1024);
        long key = 0x1234_5678_9ABC_DEF0L;
        t.store(key, 5, -42, TranspositionTable.LOWER, M1);
        int i = t.find(key);
        assertTrue(i >= 0);
        assertEquals(-42, t.getValue(i));
        assertEquals(5, t.getDepth(i));
        assertEquals(TranspositionTable.LOWER, t.getFlag(i));
        assertEquals(M1, t.getMove(i));
    }

    @Test
    void valorsGransIProfunditatMaxima() {
        TranspositionTable t = new TranspositionTable(1024);
        t.store(7L, 64, MyPlayer.WIN + 64, TranspositionTable.EXACT, null);
        int i = t.find(7L);
        assertEquals(64, t.getDepth(i), "depth 64 (MAX_DEPTH) ha de cabre al byte");
        assertEquals(MyPlayer.WIN + 64, t.getValue(i));
        assertNull(t.getMove(i));
    }

    /** Dues keys amb els mateixos bits baixos van a la mateixa casella: la taula no les ha de confondre. */
    @Test
    void mateixaCasellaKeyDiferentNoEsTroba() {
        TranspositionTable t = new TranspositionTable(1024);
        long a = 5L;
        long b = 5L + (1L << 40);      // mateixos 10 bits baixos → mateixa casella
        t.store(a, 3, 10, TranspositionTable.EXACT, M1);
        assertEquals(-1, t.find(b), "b no s'ha guardat: no s'ha de retornar l'entrada de a");
        t.store(b, 2, 20, TranspositionTable.UPPER, M2);   // reemplaçar sempre
        assertEquals(-1, t.find(a), "a ha estat reemplaçada per b");
        assertEquals(20, t.getValue(t.find(b)));
    }

    @Test
    void clearBuidaLaTaula() {
        TranspositionTable t = new TranspositionTable(1024);
        for (long k = 0; k < 1024; k++) {
            t.store(k, 1, (int) k, TranspositionTable.EXACT, M1);
        }
        t.clear();
        for (long k = 0; k < 1024; k++) {
            assertEquals(-1, t.find(k));
        }
    }

    @Test
    void midaHaDeSerPotenciaDe2() {
        assertThrows(IllegalArgumentException.class, () -> new TranspositionTable(1000));
        assertThrows(IllegalArgumentException.class, () -> new TranspositionTable(1));
        assertThrows(IllegalArgumentException.class, () -> new TranspositionTable(1 << 25));   // massa gran
        assertEquals(1 << 20, new TranspositionTable(1 << 20).size());   // 2^20 sí
    }

    /** Totes les jugades possibles en un tauler de 16x16: explosions a cada casella i passos a les 8 veïnes. */
    private static List<Move> totesLesJugades() {
        List<Move> all = new ArrayList<>();
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                all.add(Move.explosion(x, y));
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        int tx = x + dx, ty = y + dy;
                        if ((dx != 0 || dy != 0) && tx >= 0 && tx < 16 && ty >= 0 && ty < 16) {
                            all.add(Move.step(x, y, tx, ty));
                        }
                    }
                }
            }
        }
        return all;
    }

    @Test
    void codificarIDescodificarTornaLaMateixaJugada() {
        for (Move m : totesLesJugades()) {
            assertEquals(m, TranspositionTable.decode(TranspositionTable.encode(m)), m.toString());
        }
    }

    @Test
    void codisDiferentsINoZero() {
        List<Move> all = totesLesJugades();
        Set<Integer> codis = new HashSet<>();
        for (Move m : all) {
            int c = TranspositionTable.encode(m);
            assertNotEquals(0, c, "0 és NO_MOVE: " + m);
            codis.add(c);
        }
        assertEquals(all.size(), codis.size(), "dues jugades diferents amb el mateix codi");
    }

    @Test
    void guardaIRecuperaExplosioIJugadaNull() {
        TranspositionTable t = new TranspositionTable(16);
        t.store(5L, 3, 0, TranspositionTable.EXACT, Move.explosion(0, 0));   // a1*: coordenades totes a 0
        assertEquals(Move.explosion(0, 0), t.getMove(t.find(5L)));
        t.store(6L, 3, 0, TranspositionTable.EXACT, null);
        assertNull(t.getMove(t.find(6L)));
    }
}
