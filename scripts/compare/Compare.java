import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerMove;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Comparació a profunditat fixa entre dues versions de MyPlayer (cada una en el seu ClassLoader).
 * Ús: Compare <dirClassesA> <dirClassesB> <nomA> <nomB> <profMin> <profMax> [llavor quantes minPlies rangPlies]
 * Per defecte: les 93 posicions de tests-v0.4.txt (llavor 42, 93 posicions, entre 4 i 33 jugades aleatòries).
 */
public class Compare {
    static final String CLS = "edu.upc.epsevg.prop.bombardment.player.MyPlayer";

    public static void main(String[] a) throws Exception {
        ClassLoader parent = Compare.class.getClassLoader();
        Class<?> ca = new URLClassLoader(new URL[] {new File(a[0]).toURI().toURL()}, parent).loadClass(CLS);
        Class<?> cb = new URLClassLoader(new URL[] {new File(a[1]).toURI().toURL()}, parent).loadClass(CLS);
        int dMin = Integer.parseInt(a[4]), dMax = Integer.parseInt(a[5]);
        List<GameStatus> pos = a.length >= 10
                ? positions(Long.parseLong(a[6]), Integer.parseInt(a[7]), Integer.parseInt(a[8]), Integer.parseInt(a[9]))
                : positions(42, 93, 4, 30);
        System.out.println("Posicions: " + pos.size());
        System.out.println("| Prof. | Posicions | Mateix valor arrel | Mateixa jugada | Nodes " + a[2] + " | Nodes " + a[3]
                + " | Diferència | ms " + a[2] + " | ms " + a[3] + " |");
        System.out.println("|---|---|---|---|---|---|---|---|---|");
        for (int d = dMin; d <= dMax; d++) {
            // escalfament de la JIT perquè els temps siguin comparables
            for (int w = 0; w < 3; w++) {
                run(ca, d, pos.get(w));
                run(cb, d, pos.get(w));
            }
            int sameVal = 0, sameMove = 0, wins = 0;
            long na = 0, nb = 0, ta = 0, tb = 0;
            List<String> diff = new ArrayList<>();
            for (int i = 0; i < pos.size(); i++) {
                GameStatus s = pos.get(i);
                Object[] ra = run(ca, d, s);
                Object[] rb = run(cb, d, s);
                if (((Integer) ra[1]).intValue() == ((Integer) rb[1]).intValue()) {
                    sameVal++;
                } else {
                    diff.add("  pos " + i + ": valor " + ra[1] + " vs " + rb[1] + "  " + s.toFen());
                }
                if (Math.abs((Integer) ra[1]) >= 1_000_000) wins++;
                if (ra[0].equals(rb[0])) {
                    sameMove++;
                }
                na += (Long) ra[2];
                nb += (Long) rb[2];
                ta += (Long) ra[3];
                tb += (Long) rb[3];
            }
            int n = pos.size();
            System.out.printf("| %d | %d | %d/%d | %d/%d | %,d | %,d | %+.1f%% | %.1f | %.1f |%n", d, n, sameVal, n,
                    sameMove, n, na / n, nb / n, 100.0 * (nb - na) / na, ta / 1e6 / n, tb / 1e6 / n);
            System.out.println("  posicions amb victòria/derrota segura a l'arrel (v0.4): " + wins);
            for (String x : diff) {
                System.out.println(x);
            }
        }
    }

    /** count posicions: llavor seed, entre minPlies i minPlies + range - 1 jugades aleatòries, sense acabar la partida. */
    static List<GameStatus> positions(long seed, int count, int minPlies, int range) {
        Random r = new Random(seed);
        List<GameStatus> out = new ArrayList<>();
        while (out.size() < count) {
            int plies = minPlies + r.nextInt(range);
            GameStatus s = new GameStatus(8);
            boolean ok = true;
            for (int k = 0; k < plies && ok; k++) {
                List<Move> ms = s.getMoves();
                GameStatus c = new GameStatus(s);
                c.movePiece(ms.get(r.nextInt(ms.size())));
                if (c.isGameOver()) {
                    ok = false;
                } else {
                    s = c;
                }
            }
            if (ok) {
                out.add(s);
            }
        }
        return out;
    }

    /** Jugador nou (taula buida) a profunditat fixa d: {jugada, valor arrel, nodes, ns}. */
    static Object[] run(Class<?> c, int d, GameStatus s) throws Exception {
        Constructor<?> k = c.getConstructor(String.class, int.class);
        Object p = k.newInstance("x", d);
        Method move = c.getMethod("move", GameStatus.class);
        long t0 = System.nanoTime();
        PlayerMove pm = (PlayerMove) move.invoke(p, new GameStatus(s));
        long t = System.nanoTime() - t0;
        Field f = c.getDeclaredField("lastRootValue");
        f.setAccessible(true);
        return new Object[] {pm.getMove(), f.getInt(p), pm.getNumberOfNodesExplored(), t};
    }
}
