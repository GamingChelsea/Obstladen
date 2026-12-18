import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class ObstladenServer {

    private static Geschaeft geschaeft;
    private static final ArrayList<String> logs = new ArrayList<>();

    private static void initDemoData() {
        geschaeft = new Geschaeft();
        logs.clear();

        geschaeft.fuegeObstInsLager(new Apfel(1, true));
        geschaeft.fuegeObstInsLager(new Apfel(2, true));
        geschaeft.fuegeObstInsLager(new Apfel(0, false));
        geschaeft.fuegeObstInsLager(new Apfel(1, false));
        geschaeft.fuegeObstInsLager(new Orange(1));
        geschaeft.fuegeObstInsLager(new Orange(3));
        geschaeft.fuegeObstInsLager(new Melone(0));
        geschaeft.fuegeObstInsLager(new Melone(2));

        Queue<Obst> b1 = new Queue<>();
        b1.enqueue(new Melone(0));
        b1.enqueue(new Apfel(0, true));
        geschaeft.fuegeBestellungHinzu(new Bestellung(b1));

        Queue<Obst> b2 = new Queue<>();
        b2.enqueue(new Apfel(0, false));
        b2.enqueue(new Orange(0));
        b2.enqueue(new Melone(0));
        geschaeft.fuegeBestellungHinzu(new Bestellung(b2));

        addLog("Obstladen gestartet mit Startbestand (rote & grüne Äpfel, Orangen, Melonen) & 2 Bestellungen.");
    }

    private static void addLog(String msg) {
        logs.add(0, msg);
        if (logs.size() > 25) {
            logs.remove(logs.size() - 1);
        }
    }

    public static void main(String[] args) throws IOException {
        int port = 8080;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }

        initDemoData();

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/") || path.equals("/index.html")) {
                serveFile(exchange, Paths.get("web", "index.html"), "text/html; charset=utf-8");
            } else {
                sendText(exchange, 404, "Not Found", "text/plain");
            }
        });

        server.createContext("/assets/", exchange -> {
            String uriPath = exchange.getRequestURI().getPath();
            String fileName = uriPath.substring("/assets/".length());
            if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
                sendText(exchange, 403, "Forbidden", "text/plain");
                return;
            }
            Path filePath = Paths.get("assets", fileName);
            String contentType = "application/octet-stream";
            if (fileName.endsWith(".glb")) {
                contentType = "model/gltf-binary";
            } else if (fileName.endsWith(".gltf")) {
                contentType = "model/gltf+json";
            } else if (fileName.endsWith(".png")) {
                contentType = "image/png";
            }
            serveFile(exchange, filePath, contentType);
        });

        server.createContext("/api/state", exchange -> {
            synchronized (ObstladenServer.class) {
                sendText(exchange, 200, buildStateJson(), "application/json; charset=utf-8");
            }
        });

        server.createContext("/api/lager/add", exchange -> {
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendText(exchange, 405, "Method Not Allowed", "text/plain");
                return;
            }
            Map<String, String> params = parseBodyParams(exchange);
            String typ = params.getOrDefault("typ", "Apfel");
            int alter = parseIntSafe(params.get("alter"), 0);
            boolean rot = Boolean.parseBoolean(params.getOrDefault("rot", "true"));

            synchronized (ObstladenServer.class) {
                Obst o = createObst(typ, alter, rot);
                geschaeft.fuegeObstInsLager(o);
                addLog("Ins Lager gelegt: " + describeObst(o));
                sendText(exchange, 200, buildStateJson(), "application/json; charset=utf-8");
            }
        });

        server.createContext("/api/lager/restock", exchange -> {
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendText(exchange, 405, "Method Not Allowed", "text/plain");
                return;
            }
            synchronized (ObstladenServer.class) {
                geschaeft.fuegeObstInsLager(new Apfel(0, true));
                geschaeft.fuegeObstInsLager(new Apfel(0, false));
                geschaeft.fuegeObstInsLager(new Orange(0));
                geschaeft.fuegeObstInsLager(new Melone(0));
                addLog("Lager-Mix aufgefüllt (+1 Roter Apfel, +1 Grüner Apfel, +1 Orange, +1 Melone).");
                sendText(exchange, 200, buildStateJson(), "application/json; charset=utf-8");
            }
        });

        server.createContext("/api/bestellung/add", exchange -> {
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendText(exchange, 405, "Method Not Allowed", "text/plain");
                return;
            }
            Map<String, String> params = parseBodyParams(exchange);
            String itemsRaw = params.getOrDefault("items", "RoterApfel");
            String[] parts = itemsRaw.split(",");

            synchronized (ObstladenServer.class) {
                Queue<Obst> q = new Queue<>();
                ArrayList<String> names = new ArrayList<>();
                for (String p : parts) {
                    String trimmed = p.trim();
                    if (!trimmed.isEmpty()) {
                        Obst o = createObst(trimmed, 0, true);
                        q.enqueue(o);
                        names.add(shortObstName(o));
                    }
                }
                if (!q.isEmpty()) {
                    Bestellung b = new Bestellung(q);
                    geschaeft.fuegeBestellungHinzu(b);
                    addLog("Neue Bestellung #" + b.getId() + " eingereiht (" + String.join(", ", names) + ").");
                }
                sendText(exchange, 200, buildStateJson(), "application/json; charset=utf-8");
            }
        });

        server.createContext("/api/bestellung/bearbeiten", exchange -> {
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendText(exchange, 405, "Method Not Allowed", "text/plain");
                return;
            }
            synchronized (ObstladenServer.class) {
                if (geschaeft.aktuelBestellung == null && geschaeft.alleBestellungen.isEmpty()) {
                    addLog("Keine offene Bestellung zum Bearbeiten vorhanden.");
                } else {
                    Bestellung next = geschaeft.aktuelBestellung != null
                            ? geschaeft.aktuelBestellung
                            : geschaeft.alleBestellungen.front();
                    geschaeft.bearbeiteBestellung();
                    if (next != null) {
                        boolean komplett = next.get_gefordert() == null;
                        addLog("Bestellung #" + next.getId() + " abgefertigt"
                                + (komplett ? " (vollständig)." : " (teilweise – Lagerbestand fehlte)."));
                    }
                }
                sendText(exchange, 200, buildStateJson(), "application/json; charset=utf-8");
            }
        });

        server.createContext("/api/reset", exchange -> {
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendText(exchange, 405, "Method Not Allowed", "text/plain");
                return;
            }
            synchronized (ObstladenServer.class) {
                initDemoData();
                sendText(exchange, 200, buildStateJson(), "application/json; charset=utf-8");
            }
        });

        server.setExecutor(null);
        server.start();
        System.out.println("Obstladen 3D Server läuft auf http://localhost:" + port);
    }

    private static Obst createObst(String typ, int alter, boolean rot) {
        if (typ.equalsIgnoreCase("Melone")) {
            return new Melone(alter);
        } else if (typ.equalsIgnoreCase("Orange")) {
            return new Orange(alter);
        } else if (typ.equalsIgnoreCase("RoterApfel") || typ.equalsIgnoreCase("Apfel_rot")) {
            return new Apfel(alter, true);
        } else if (typ.equalsIgnoreCase("GruenerApfel") || typ.equalsIgnoreCase("Apfel_gruen")) {
            return new Apfel(alter, false);
        } else {
            return new Apfel(alter, rot);
        }
    }

    private static String shortObstName(Obst o) {
        if (o instanceof Apfel a) {
            return a.istRot() ? "Roter Apfel" : "Grüner Apfel";
        }
        return o.getClass().getSimpleName();
    }

    private static String describeObst(Obst o) {
        if (o instanceof Apfel a) {
            return "Apfel (" + (a.istRot() ? "rot" : "grün") + ", Alter " + a.getAlter() + ")";
        } else if (o instanceof Melone) {
            return "Melone (Alter " + o.getAlter() + ")";
        } else if (o instanceof Orange) {
            return "Orange (Alter " + o.getAlter() + ")";
        }
        return o.getClass().getSimpleName() + " (Alter " + o.getAlter() + ")";
    }

    private static String buildStateJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");

        // Lager
        sb.append("\"lager\":[");
        geschaeft.lager.toFirst();
        boolean first = true;
        while (geschaeft.lager.hasAccess()) {
            Obst o = geschaeft.lager.getContent();
            if (!first) sb.append(",");
            sb.append(obstToJson(o));
            first = false;
            geschaeft.lager.next();
        }
        sb.append("],");

        // Offene Bestellungen (Queue nicht-destruktiv auslesen)
        ArrayList<Bestellung> offene = snapshotQueue(geschaeft.alleBestellungen);
        sb.append("\"offeneBestellungen\":[");
        for (int i = 0; i < offene.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(bestellungToJson(offene.get(i)));
        }
        sb.append("],");

        // Abgefertigte Bestellungen (Stack nicht-destruktiv auslesen, oberstes zuerst)
        ArrayList<Bestellung> abgefertigte = snapshotStack(geschaeft.abgefertigeteBestellungen);
        sb.append("\"abgefertigteBestellungen\":[");
        for (int i = 0; i < abgefertigte.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(bestellungToJson(abgefertigte.get(i)));
        }
        sb.append("],");

        // Logs
        sb.append("\"logs\":[");
        for (int i = 0; i < logs.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append("\"").append(escapeJson(logs.get(i))).append("\"");
        }
        sb.append("]");

        sb.append("}");
        return sb.toString();
    }

    private static String obstToJson(Obst o) {
        String typ = o.getClass().getSimpleName();
        String rotField = "";
        if (o instanceof Apfel a) {
            rotField = ",\"rot\":" + a.istRot();
        }
        return "{\"typ\":\"" + escapeJson(typ) + "\",\"alter\":" + o.getAlter() + rotField + "}";
    }

    private static String bestellungToJson(Bestellung b) {
        ArrayList<Obst> gefordert = snapshotQueue(b.get_gefordert_queue());
        ArrayList<Obst> inhalt = snapshotStack(b.get_inhalt_stack());

        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"id\":").append(b.getId()).append(",");
        sb.append("\"fertig\":").append(b.get_fertig()).append(",");
        sb.append("\"vollstaendig\":").append(gefordert.isEmpty()).append(",");

        sb.append("\"gefordert\":[");
        for (int i = 0; i < gefordert.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(obstToJson(gefordert.get(i)));
        }
        sb.append("],");

        sb.append("\"inhalt\":[");
        for (int i = 0; i < inhalt.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(obstToJson(inhalt.get(i)));
        }
        sb.append("]");

        sb.append("}");
        return sb.toString();
    }

    private static <T> ArrayList<T> snapshotQueue(Queue<T> q) {
        ArrayList<T> list = new ArrayList<>();
        while (!q.isEmpty()) {
            list.add(q.front());
            q.dequeue();
        }
        for (T item : list) {
            q.enqueue(item);
        }
        return list;
    }

    private static <T> ArrayList<T> snapshotStack(Stack<T> s) {
        ArrayList<T> list = new ArrayList<>();
        while (!s.isEmpty()) {
            list.add(s.top());
            s.pop();
        }
        for (int i = list.size() - 1; i >= 0; i--) {
            s.push(list.get(i));
        }
        return list;
    }

    private static Map<String, String> parseBodyParams(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> map = new HashMap<>();
        for (String pair : body.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static int parseIntSafe(String val, int fallback) {
        if (val == null || val.isBlank()) return fallback;
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private static void serveFile(HttpExchange exchange, Path path, String contentType) throws IOException {
        if (!Files.exists(path) || Files.isDirectory(path)) {
            sendText(exchange, 404, "File not found: " + path, "text/plain");
            return;
        }
        byte[] bytes = Files.readAllBytes(path);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendText(HttpExchange exchange, int status, String text, String contentType) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
