import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

/**
 * Маленький dev-сервер для фронтенда. Запуск (нужен только JDK 21):
 *
 *     cd frontend
 *     java DevServer.java
 *
 * Затем открыть http://localhost:3000
 *
 * Что он делает:
 *  - отдаёт html/css/js из папки public;
 *  - все запросы /api/... пересылает на бэкенд http://localhost:8080.
 *
 * Зачем: в бэкенде нет CORS, поэтому браузер не даст странице с другого адреса
 * ходить в API. Через этот сервер страница и API для браузера живут на одном адресе
 * (localhost:3000), и бэк трогать не нужно.
 */
public class DevServer {
    static final int PORT = 3000;
    static final String BACKEND = System.getProperty("backend", "http://localhost:8080");
    static final Path ROOT = Path.of("public").toAbsolutePath().normalize();

    static final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    static final Map<String, String> TYPES = Map.of(
            "html", "text/html; charset=utf-8",
            "css", "text/css; charset=utf-8",
            "js", "text/javascript; charset=utf-8",
            "svg", "image/svg+xml",
            "png", "image/png",
            "ico", "image/x-icon");

    public static void main(String[] args) throws IOException {
        if (!Files.isDirectory(ROOT)) {
            System.err.println("Folder 'public' not found. Run from the frontend folder: cd frontend; java DevServer.java");
            System.exit(1);
        }
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/", ex -> {
            try {
                if (ex.getRequestURI().getPath().startsWith("/api/")) proxy(ex);
                else serveStatic(ex);
            } catch (Exception e) {
                send(ex, 500, "text/plain; charset=utf-8", ("DevServer error: " + e).getBytes(StandardCharsets.UTF_8));
            } finally {
                ex.close();
            }
        });
        server.start();
        System.out.println("Frontend: http://localhost:" + PORT);
        System.out.println("API proxied to " + BACKEND);
    }

    // Пересылает запрос на бэкенд и возвращает браузеру его ответ
    static void proxy(HttpExchange ex) throws IOException {
        byte[] body = ex.getRequestBody().readAllBytes();
        HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(BACKEND + ex.getRequestURI()))
                .timeout(Duration.ofSeconds(30))
                .method(ex.getRequestMethod(), body.length == 0
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(body));
        for (String h : new String[]{"Authorization", "Content-Type", "Accept"}) {
            String v = ex.getRequestHeaders().getFirst(h);
            if (v != null) req.header(h, v);
        }
        try {
            HttpResponse<byte[]> resp = client.send(req.build(), HttpResponse.BodyHandlers.ofByteArray());
            String type = resp.headers().firstValue("Content-Type").orElse("application/json");
            send(ex, resp.statusCode(), type, resp.body());
        } catch (IOException | InterruptedException e) {
            String msg = "{\"statusCode\":502,\"message\":\"Бэкенд не отвечает. Он запущен на " + BACKEND + "?\"}";
            send(ex, 502, "application/json; charset=utf-8", msg.getBytes(StandardCharsets.UTF_8));
        }
    }

    // Отдаёт файл из папки public
    static void serveStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        Path file = ROOT.resolve(path.substring(1)).normalize();
        if (!file.startsWith(ROOT) || !Files.isRegularFile(file)) {
            send(ex, 404, "text/plain; charset=utf-8", "Not found".getBytes(StandardCharsets.UTF_8));
            return;
        }
        String name = file.getFileName().toString();
        String ext = name.substring(name.lastIndexOf('.') + 1);
        ex.getResponseHeaders().set("Cache-Control", "no-cache");
        send(ex, 200, TYPES.getOrDefault(ext, "application/octet-stream"), Files.readAllBytes(file));
    }

    static void send(HttpExchange ex, int status, String type, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
        if (body.length > 0) try (OutputStream os = ex.getResponseBody()) { os.write(body); }
    }
}