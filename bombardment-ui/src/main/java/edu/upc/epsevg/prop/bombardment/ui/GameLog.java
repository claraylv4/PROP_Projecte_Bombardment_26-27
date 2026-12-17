package edu.upc.epsevg.prop.bombardment.ui;

import edu.upc.epsevg.prop.bombardment.PlayerType;
import edu.upc.epsevg.prop.bombardment.engine.GameRecord;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Desa una partida jugada a la UI com a resum .html i .csv (una fila per jugada),
 * amb les mateixes mètriques que el challenge: resultat, temps, profunditats, nodes i jugades.
 */
final class GameLog {

    private GameLog() {
    }

    /**
     * Escriu dir/partida-AAAAMMDD-HHMMSS.csv i .html.
     *
     * @param graceMs marge després de timeout() (per avisar si s'ha anat just de temps)
     */
    static void save(GameRecord rec, Path dir, long graceMs) throws IOException {
        Files.createDirectories(dir);
        LocalDateTime now = LocalDateTime.now();
        String base = "partida-" + now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String when = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        Files.writeString(dir.resolve(base + ".csv"), csv(rec), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve(base + ".html"), html(rec, when, graceMs), StandardCharsets.UTF_8);
    }

    private static String name(GameRecord rec, PlayerType p) {
        return shortName(p == PlayerType.PLAYER1 ? rec.player1 : rec.player2);
    }

    /** "edu.upc...player.MyPlayer(4)" -> "MyPlayer(4)"; els noms que no són de classe es queden igual. */
    private static String shortName(String s) {
        if (s == null) return "";
        int paren = s.indexOf('(');
        String cls = paren >= 0 ? s.substring(0, paren) : s;
        if (!cls.contains(".") || cls.contains(" ")) return s;
        return cls.substring(cls.lastIndexOf('.') + 1) + (paren >= 0 ? s.substring(paren) : "");
    }

    private static String colour(PlayerType p) {
        return p == PlayerType.PLAYER1 ? "blanques" : "negres";
    }

    private static double avgMs(GameRecord rec, PlayerType p) {
        return rec.plies.stream().filter(x -> x.mover == p).mapToLong(x -> x.elapsedMs).average().orElse(0);
    }

    private static long totalNodes(GameRecord rec, PlayerType p) {
        return rec.plies.stream().filter(x -> x.mover == p).mapToLong(x -> x.nodes).sum();
    }

    private static long count(GameRecord rec, PlayerType p) {
        return rec.plies.stream().filter(x -> x.mover == p).count();
    }

    private static String result(GameRecord rec) {
        return rec.winner == null ? "Taules" : "Guanya " + name(rec, rec.winner) + " (" + colour(rec.winner) + ")";
    }

    // ------------------------------------------------------------------ CSV

    private static String csv(GameRecord rec) {
        StringBuilder w = new StringBuilder();
        w.append("ply,mover,player,move,ms,depth,nodes,heuristic\n");
        int n = 1;
        for (GameRecord.Ply p : rec.plies) {
            w.append(String.format(Locale.ROOT, "%d,%s,\"%s\",%s,%d,%d,%d,%.4f%n", n++, p.mover,
                    name(rec, p.mover).replace('"', '\''), p.move, p.elapsedMs, p.depth, p.nodes, p.heuristic));
        }
        return w.toString();
    }

    // ------------------------------------------------------------------ HTML

    private static String html(GameRecord rec, String when, long graceMs) {
        PlayerType w = PlayerType.PLAYER1, b = PlayerType.PLAYER2;
        int size = rec.startFen.split(" ")[0].split("/").length;
        String title = name(rec, w) + " vs " + name(rec, b);
        StringBuilder h = new StringBuilder();
        h.append("<!doctype html>\n<html lang=\"ca\">\n<head>\n  <meta charset=\"utf-8\">\n  <meta name=\"viewport\" ")
                .append("content=\"width=device-width,initial-scale=1\">\n  <title>").append(esc(title))
                .append("</title>\n  <style>\n").append(CSS.replace("}", "}\n")).append("  </style>\n</head>\n<body>\n<main>\n");
        h.append("<h1>").append(esc(title)).append("</h1>\n");
        h.append("<p class=\"meta\">Blanques: <b>").append(esc(name(rec, w))).append("</b> · Negres: <b>")
                .append(esc(name(rec, b))).append("</b><br>Tauler ").append(size).append("×").append(size)
                .append(" · ").append(rec.timeMs).append(" ms/jugada · ").append(esc(when))
                .append("<br>Inici: <code>").append(esc(rec.startFen)).append("</code></p>\n\n");

        h.append("<div class=\"tiles\">\n");
        tile(h, "Resultat", result(rec), rec.end.text);
        tile(h, "Plies", String.valueOf(rec.plies.size()), count(rec, w) + " blanques · " + count(rec, b) + " negres");
        tile(h, "Profunditat mitjana", f("%.2f vs %.2f", rec.avgDepth(w), rec.avgDepth(b)), "blanques vs negres");
        tile(h, "Nodes mitjans per jugada", f("%.0f vs %.0f", rec.avgNodes(w), rec.avgNodes(b)),
                f("total %d vs %d", totalNodes(rec, w), totalNodes(rec, b)));
        tile(h, "Temps mitjà per jugada", f("%.0f vs %.0f ms", avgMs(rec, w), avgMs(rec, b)),
                f("màxim %d vs %d ms", rec.maxElapsed(w), rec.maxElapsed(b)));
        h.append("</div>\n\n");

        h.append("<h2>Incidències</h2>\n");
        incident(h, rec, w, graceMs);
        incident(h, rec, b, graceMs);

        h.append("\n<h2>Jugades</h2>\n<table>\n<thead><tr><th>#</th><th class=\"l\">Juga</th><th class=\"l\">Jugada</th>")
                .append("<th>ms</th><th>Prof.</th><th>Nodes</th><th>Heurística</th></tr></thead>\n<tbody>\n");
        int n = 1;
        for (GameRecord.Ply p : rec.plies) {
            h.append(String.format(Locale.ROOT, "<tr><td>%d</td><td class=\"l\">%s</td><td class=\"l\">%s</td>"
                    + "<td>%d</td><td>%d</td><td>%d</td><td>%.2f</td></tr>%n", n++, esc(colour(p.mover)),
                    esc(String.valueOf(p.move)), p.elapsedMs, p.depth, p.nodes, p.heuristic));
        }
        h.append("</tbody>\n</table>\n<p class=\"meta\">Dades per jugada: fitxer .csv del mateix nom.</p>\n")
                .append("</main>\n</body>\n</html>\n");
        return h.toString();
    }

    /** Caixa d'incidències d'un jugador, com al challenge. */
    private static void incident(StringBuilder h, GameRecord rec, PlayerType p, long graceMs) {
        boolean lostByIncident = rec.end.isForfeit() && rec.winner == p.opposite();
        long maxMs = rec.maxElapsed(p);
        h.append("<div class=\"inc ").append(lostByIncident ? "ko" : "ok").append("\"><b>")
                .append(esc(colour(p))).append(" · ").append(esc(name(rec, p))).append("</b>: ");
        h.append(lostByIncident ? "ha perdut per incidència: " + esc(rec.end.text)
                + (rec.detail != null ? " (" + esc(rec.detail) + ")" : "") : "cap incidència.");
        h.append("<div class=\"s\">Temps màxim de resposta en una jugada vàlida: ").append(maxMs).append(" ms (límit ")
                .append(rec.timeMs).append(" + ").append(graceMs).append(" ms de marge)");
        if (rec.timeMs > 0 && maxMs > rec.timeMs + graceMs / 2) h.append(" · <b>aneu just de temps</b>");
        h.append("</div></div>\n");
    }

    private static String f(String fmt, Object... args) {
        return String.format(Locale.ROOT, fmt, args);
    }

    private static void tile(StringBuilder h, String label, String value, String sub) {
        h.append("<div class=\"tile\"><div class=\"k\">").append(esc(label)).append("</div><div class=\"v\">")
                .append(esc(value)).append("</div><div class=\"s\">").append(esc(sub)).append("</div></div>\n");
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Mateix estil que el resum del challenge. */
    private static final String CSS = ":root{--bg:#faf8f4;--fg:#1d1b18;--muted:#6b665e;--line:#e4dfd6;--card:#fff;--good:#1d7a3a;--bad:#b3261e}"
            + "@media (prefers-color-scheme:dark){:root{--bg:#181715;--fg:#ece8e1;--muted:#a39d93;--line:#34312c;--card:#211f1c;--good:#6bcf8a;--bad:#ff8a80}}"
            + "body{margin:0;background:var(--bg);color:var(--fg);font:15px/1.45 system-ui,-apple-system,Segoe UI,sans-serif}"
            + "main{max-width:1000px;margin:0 auto;padding:20px 16px}h1{margin:0 0 4px;font-size:24px}h2{margin:24px 0 8px;font-size:17px}"
            + ".meta{color:var(--muted);margin:0}.tiles{display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:12px;margin-top:16px}"
            + ".tile{background:var(--card);border:1px solid var(--line);border-radius:10px;padding:12px 14px}"
            + ".k{color:var(--muted);font-size:13px}.v{font-size:22px;font-weight:700;font-variant-numeric:tabular-nums}.s{color:var(--muted);font-size:12px}"
            + "table{border-collapse:collapse;width:100%;font-variant-numeric:tabular-nums;font-size:14px}"
            + "th,td{padding:4px 8px;border-bottom:1px solid var(--line);text-align:right}th{color:var(--muted);font-weight:600}"
            + ".l{text-align:left}.inc{border:1px solid var(--line);border-left:4px solid var(--good);border-radius:8px;padding:8px 12px;margin:8px 0;background:var(--card)}"
            + ".inc.ko{border-left-color:var(--bad)}.inc.ko>b:first-child{color:var(--bad)}";
}
