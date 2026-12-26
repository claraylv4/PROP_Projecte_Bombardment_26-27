import edu.upc.epsevg.prop.bombardment.GameStatus;
import edu.upc.epsevg.prop.bombardment.IAuto;
import edu.upc.epsevg.prop.bombardment.IPlayer;
import edu.upc.epsevg.prop.bombardment.Move;
import edu.upc.epsevg.prop.bombardment.PlayerMove;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Banc de proves del prototip.
 *   fixed <dMin> <dMax> <seed> <count> <minPlies> <range> <dirRef> <argsRef> <dir1> <args1> [<dir2> <args2> ...]
 *   timed <ms>          <seed> <count> <minPlies> <range> <dir1> <args1> [...]
 * args = arguments del constructor després de (nom, depth), separats per comes; "" = cap.
 */
public class Bench {
    static final String CLS = "edu.upc.epsevg.prop.bombardment.player.MyPlayer";

    record Variant(String label, Class<?> cls, String[] args) {}

    public static void main(String[] a) throws Exception {
        String mode = a[0];
        int k = 1;
        int dMin = 0, dMax = 0, ms = 0;
        if (mode.equals("fixed")) {
            dMin = Integer.parseInt(a[k++]);
            dMax = Integer.parseInt(a[k++]);
        } else {
            ms = Integer.parseInt(a[k++]);
        }
        List<GameStatus> pos = positions(Long.parseLong(a[k++]), Integer.parseInt(a[k++]), Integer.parseInt(a[k++]),
                Integer.parseInt(a[k++]));
        List<Variant> vs = new ArrayList<>();
        for (; k + 1 < a.length; k += 2) {
            Class<?> c = new URLClassLoader(new URL[] {new File(a[k]).toURI().toURL()}, Bench.class.getClassLoader())
                    .loadClass(CLS);
            String[] args = a[k + 1].isEmpty() ? new String[0] : a[k + 1].split(",");
            vs.add(new Variant(new File(a[k]).getName() + ":" + a[k + 1], c, args));
        }
        System.out.println("Posicions: " + pos.size());
        if (mode.equals("fixed")) {
            fixed(pos, vs, dMin, dMax);
        } else {
            timed(pos, vs, ms);
        }
    }

    static void fixed(List<GameStatus> pos, List<Variant> vs, int dMin, int dMax) throws Exception {
        Variant ref = vs.get(0);
        for (int d = dMin; d <= dMax; d++) {
            for (int w = 0; w < 3; w++) {
                for (Variant v : vs) {
                    run(v, d, pos.get(w), 0);
                }
            }
            long[] refRes = null;
            Object[][] refRuns = new Object[pos.size()][];
            for (int i = 0; i < pos.size(); i++) {
                refRuns[i] = run(ref, d, pos.get(i), 0);
            }
            long refNodes = 0, refNs = 0;
            for (Object[] r : refRuns) {
                refNodes += (Long) r[2];
                refNs += (Long) r[3];
            }
            System.out.printf("prof %d | %-22s | nodes %,10d | %7.1f ms%n", d, ref.label, refNodes / pos.size(),
                    refNs / 1e6 / pos.size());
            for (int j = 1; j < vs.size(); j++) {
                Variant v = vs.get(j);
                int sameVal = 0, sameMove = 0;
                long nodes = 0, ns = 0;
                List<String> diffs = new ArrayList<>();
                for (int i = 0; i < pos.size(); i++) {
                    Object[] r = run(v, d, pos.get(i), 0);
                    if (((Integer) r[1]).intValue() == ((Integer) refRuns[i][1]).intValue()) {
                        sameVal++;
                    } else if (diffs.size() < 4) {
                        diffs.add("    pos " + i + ": " + refRuns[i][1] + " -> " + r[1]);
                    }
                    if (r[0].equals(refRuns[i][0])) {
                        sameMove++;
                    }
                    nodes += (Long) r[2];
                    ns += (Long) r[3];
                }
                System.out.printf("prof %d | %-22s | nodes %,10d (%+6.1f%%) | %7.1f ms (%+6.1f%%) | mateix valor %d/%d"
                        + " | mateixa jugada %d/%d%n", d, v.label, nodes / pos.size(), 100.0 * (nodes - refNodes) / refNodes,
                        ns / 1e6 / pos.size(), 100.0 * (ns - refNs) / refNs, sameVal, pos.size(), sameMove, pos.size());
                for (String s : diffs) {
                    System.out.println(s);
                }
            }
        }
    }

    static void timed(List<GameStatus> pos, List<Variant> vs, int ms) throws Exception {
        int nv = vs.size();
        long[] depthSum = new long[nv], nodeSum = new long[nv], maxT = new long[nv];
        long[][] stats = new long[nv][5];
        // escalfament
        for (int w = 0; w < 5; w++) {
            for (Variant v : vs) {
                run(v, 0, pos.get(w), ms);
            }
        }
        for (int i = 0; i < pos.size(); i++) {
            for (int j = 0; j < nv; j++) {
                Object[] r = run(vs.get(j), 0, pos.get(i), ms);
                depthSum[j] += (Integer) r[4];
                nodeSum[j] += (Long) r[2];
                maxT[j] = Math.max(maxT[j], (Long) r[3]);
                long[] st = (long[]) r[5];
                for (int q = 0; q < 5; q++) {
                    stats[j][q] += st[q];
                }
            }
        }
        int n = pos.size();
        for (int j = 0; j < nv; j++) {
            System.out.printf("%-24s | prof. mitjana %5.2f | nodes %,9d | temps màx %4d ms | asp-rep %5.2f pvs-rep %7.1f"
                    + " lmr %7.1f/%7.1f ext %7.1f (per jugada)%n", vs.get(j).label, (double) depthSum[j] / n,
                    nodeSum[j] / n, maxT[j] / 1_000_000, (double) stats[j][0] / n, (double) stats[j][1] / n,
                    (double) stats[j][2] / n, (double) stats[j][3] / n, (double) stats[j][4] / n);
        }
    }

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

    static Object newPlayer(Variant v, int depth) throws Exception {
        int np = 2 + v.args.length;
        for (Constructor<?> k : v.cls.getConstructors()) {
            if (k.getParameterCount() != np) {
                continue;
            }
            Class<?>[] t = k.getParameterTypes();
            if (t[0] != String.class || t[1] != int.class) {
                continue;
            }
            Object[] vals = new Object[np];
            vals[0] = "x";
            vals[1] = depth;
            try {
                for (int i = 0; i < v.args.length; i++) {
                    String s = v.args[i].equals("-") ? "" : v.args[i];
                    Class<?> c = t[i + 2];
                    if (c == String.class) {
                        vals[i + 2] = s;
                    } else if (c == int.class) {
                        vals[i + 2] = Integer.parseInt(s);
                    } else if (c == boolean.class) {
                        if (!s.equals("true") && !s.equals("false")) {
                            throw new IllegalArgumentException();
                        }
                        vals[i + 2] = Boolean.parseBoolean(s);
                    } else {
                        throw new IllegalArgumentException();
                    }
                }
            } catch (IllegalArgumentException e) {
                continue;
            }
            return k.newInstance(vals);
        }
        throw new IllegalArgumentException("cap constructor per a " + v.label);
    }

    /** {jugada, valor arrel, nodes, ns, profunditat, stats[5]}. ms > 0: IDS amb timeout real a ms. */
    static Object[] run(Variant v, int d, GameStatus s, int ms) throws Exception {
        Object p = newPlayer(v, d);
        Thread timer = null;
        if (ms > 0) {
            timer = new Thread(() -> {
                try {
                    Thread.sleep(ms);
                } catch (InterruptedException e) {
                    return;
                }
                ((IPlayer) p).timeout();
            });
            timer.setDaemon(true);
        }
        long t0 = System.nanoTime();
        if (timer != null) {
            timer.start();
        }
        PlayerMove pm = ((IPlayer) p).move(new GameStatus(s));
        long t = System.nanoTime() - t0;
        if (timer != null) {
            timer.interrupt();
        }
        Field f = v.cls.getDeclaredField("lastRootValue");
        f.setAccessible(true);
        long[] st = new long[5];
        String[] names = {"aspResearch", "pvsResearch", "lmrResearch", "lmrTried", "extensions"};
        for (int i = 0; i < 5; i++) {
            try {
                Field g = v.cls.getDeclaredField(names[i]);
                g.setAccessible(true);
                st[i] = g.getLong(p);
            } catch (NoSuchFieldException e) {
                // v0.8: no té estadístiques
            }
        }
        return new Object[] {pm.getMove(), f.getInt(p), pm.getNumberOfNodesExplored(), t, pm.getMaxDepthReached(), st};
    }
}
