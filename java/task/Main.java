import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

import com.sun.net.httpserver.HttpServer;

/* ========= DOMAIN ========= */

enum EventType {
    CLICK, VIEW, LOGIN
}

class Event {
    final String userId;
    final EventType type;
    final long timestamp;

    Event(String userId, EventType type, long timestamp) {
        this.userId = userId;
        this.type = type;
        this.timestamp = timestamp;
    }
}

/* ========= STATS ========= */

class EventStats {
    private final Map<EventType, AtomicLong> byType = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> byUser = new ConcurrentHashMap<>();
    private final AtomicLong total = new AtomicLong();

    void add(Event e) {
        total.incrementAndGet();
        byType.computeIfAbsent(e.type, k -> new AtomicLong()).incrementAndGet();
        byUser.computeIfAbsent(e.userId, k -> new AtomicLong()).incrementAndGet();
    }

    String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"total\": ").append(total.get()).append(",\n");

        sb.append("  \"byType\": {");
        byType.forEach((k, v) ->
                sb.append("\"").append(k).append("\": ").append(v.get()).append(", "));
        trim(sb);
        sb.append("},\n");

        sb.append("  \"byUser\": {");
        byUser.forEach((k, v) ->
                sb.append("\"").append(k).append("\": ").append(v.get()).append(", "));
        trim(sb);
        sb.append("}\n}");

        return sb.toString();
    }

    private void trim(StringBuilder sb) {
        if (sb.length() > 2 && sb.charAt(sb.length() - 2) == ',') {
            sb.delete(sb.length() - 2, sb.length());
        }
    }
}

/* ========= BACKGROUND ========= */

class EventProcessor implements Runnable {
    private final BlockingQueue<Event> queue;
    private final EventStats stats;
    private final Set<String> validUsers;

    EventProcessor(BlockingQueue<Event> queue, EventStats stats, Set<String> validUsers) {
        this.queue = queue;
        this.stats = stats;
        this.validUsers = validUsers;
    }

    public void run() {
        try {
            while (true) {
                Event e = queue.take();
                if (validUsers.contains(e.userId)) {
                    stats.add(e);
                }
            }
        } catch (InterruptedException ignored) {
        }
    }
}

class ExternalApiPoller implements Runnable {
    private final Set<String> validUsers;
    private volatile long lastSuccess;

    ExternalApiPoller(Set<String> validUsers) {
        this.validUsers = validUsers;
    }

    long getLastSuccess() {
        return lastSuccess;
    }

    public void run() {
        while (true) {
            try {
                URL url = new URL("https://worldtimeapi.org/api/timezone/Etc/UTC");
                HttpURLConnection con = (HttpURLConnection) url.openConnection();
                con.setRequestMethod("GET");
                try (InputStream is = con.getInputStream()) {
                    is.readAllBytes();
                }

                validUsers.clear();
                validUsers.addAll(List.of("user1", "user2", "user3"));

                lastSuccess = System.currentTimeMillis();
                Thread.sleep(10_000);
            } catch (Exception e) {
                try {
                    Thread.sleep(5_000);
                } catch (InterruptedException ignored) {
                }
            }
        }
    }
}

/* ========= SERVER ========= */

public class Main {

    public static void main(String[] args) throws Exception {

        BlockingQueue<Event> queue = new LinkedBlockingQueue<>();
        EventStats stats = new EventStats();
        Set<String> validUsers = ConcurrentHashMap.newKeySet();

        validUsers.addAll(List.of("user1", "user2", "user3"));

        ExecutorService workers = Executors.newFixedThreadPool(3);
        for (int i = 0; i < 3; i++) {
            workers.submit(new EventProcessor(queue, stats, validUsers));
        }

        ExternalApiPoller poller = new ExternalApiPoller(validUsers);
        new Thread(poller).start();

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        /* ===== HTML UI ===== */
        server.createContext("/", exchange -> {
            String html = """
                <html>
                <head>
                    <title>Event Tracker</title>
                </head>
                <body>
                    <h1>Event Tracker</h1>

                    <h3>Send event</h3>
                    <form method="post" action="/event">
                        User ID:
                        <select name="data">
                            <option value="user1,CLICK">user1 CLICK</option>
                            <option value="user2,LOGIN">user2 LOGIN</option>
                            <option value="user3,VIEW">user3 VIEW</option>
                        </select>
                        <button type="submit">Send</button>
                    </form>

                    <h3>Links</h3>
                    <ul>
                        <li><a href="/stats">Stats</a></li>
                        <li><a href="/health">Health</a></li>
                    </ul>
                </body>
                </html>
                """;

            byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });

        /* ===== POST /event ===== */
       server.createContext("/event", exchange -> {

    if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
        exchange.sendResponseHeaders(405, -1);
        return;
    }

    try (InputStream is = exchange.getRequestBody()) {

        String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);

        body = java.net.URLDecoder.decode(body, StandardCharsets.UTF_8);

        if (body.startsWith("data=")) {
            body = body.substring(5);
        }

        String[] parts = body.split(",");
        Event event = new Event(
                parts[0],
                EventType.valueOf(parts[1]),
                System.currentTimeMillis()
        );

        try {
            queue.put(event);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            exchange.sendResponseHeaders(500, -1);
            return;
        }

        byte[] response = "OK".getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, response.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response);
        }

    } catch (Exception e) {
        exchange.sendResponseHeaders(400, -1);
    }
});


        /* ===== GET /stats ===== */
        server.createContext("/stats", exchange -> {
            byte[] bytes = stats.toJson().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });

        /* ===== GET /health ===== */
        server.createContext("/health", exchange -> {
            String json = "{ \"lastExternalApiSuccess\": " + poller.getLastSuccess() + " }";
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });

        server.start();
        System.out.println("Open http://localhost:8080");
    }
}
