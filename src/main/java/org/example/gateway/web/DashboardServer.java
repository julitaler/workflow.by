package org.example.gateway.web;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.example.gateway.db.StatusRepository;
import org.example.gateway.model.DocumentPackage;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Дашборд статусов на встроенном {@link HttpServer} (без внешних зависимостей).
 *
 * <p>Эндпоинты:
 * <ul>
 *   <li>{@code /} — HTML-таблица статусов пакетов с автообновлением;</li>
 *   <li>{@code /api/packages} — JSON со списком пакетов;</li>
 *   <li>{@code /static/style.css} — стили (из ресурсов classpath).</li>
 * </ul>
 */
public class DashboardServer {

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .serializeNulls()
            .create();
    private static final DateTimeFormatter TS =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final int port;
    private final StatusRepository repository;
    private HttpServer server;

    public DashboardServer(int port, StatusRepository repository) {
        this.port = port;
        this.repository = repository;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", this::handleIndex);
        server.createContext("/api/packages", this::handleApi);
        server.createContext("/static/style.css", this::handleCss);
        server.setExecutor(null);
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void handleIndex(HttpExchange exchange) throws IOException {
        if (!"/".equals(exchange.getRequestURI().getPath())) {
            send(exchange, 404, "text/plain; charset=utf-8", "Not found");
            return;
        }
        send(exchange, 200, "text/html; charset=utf-8", renderHtml());
    }

    private void handleApi(HttpExchange exchange) throws IOException {
        send(exchange, 200, "application/json; charset=utf-8",
                GSON.toJson(repository.findAll()));
    }

    private void handleCss(HttpExchange exchange) throws IOException {
        String css = readResource("web/style.css");
        send(exchange, 200, "text/css; charset=utf-8", css);
    }

    private String renderHtml() {
        List<DocumentPackage> packages = repository.findAll();
        StringBuilder rows = new StringBuilder();
        for (DocumentPackage p : packages) {
            rows.append("<tr>")
                    .append("<td>").append(p.getId()).append("</td>")
                    .append("<td>").append(escape(p.getFileName())).append("</td>")
                    .append("<td>").append(escape(p.getAccount())).append("</td>")
                    .append("<td>").append(escape(p.getPeriod())).append("</td>")
                    .append("<td>").append(renderStatusBadge(p)).append("</td>")
                    .append("<td>").append(renderProgress(p)).append("</td>")
                    .append("<td>").append(renderPayload(p)).append("</td>")
                    .append("<td>").append(p.getUpdatedAt() != null ? TS.format(p.getUpdatedAt()) : "")
                    .append("</td>")
                    .append("</tr>");
        }
        if (packages.isEmpty()) {
            rows.append("<tr><td colspan=\"8\" class=\"empty\">Пакетов пока нет — "
                    + "положите файл в demo-inbox/</td></tr>");
        }

        return """
                <!DOCTYPE html>
                <html lang="ru">
                <head>
                    <meta charset="utf-8">
                    <meta http-equiv="refresh" content="5">
                    <title>Шлюз workflow.by — статусы</title>
                    <link rel="stylesheet" href="/static/style.css">
                </head>
                <body>
                    <header>
                        <h1>Шлюз интеграции с workflow.by</h1>
                        <p>Конвейер: получен → подписан ЭЦП → обогащён биллингом → отправлен по API</p>
                    </header>
                    <table>
                        <thead>
                            <tr>
                                <th>#</th><th>Файл</th><th>Лицевой счёт</th><th>Период</th>
                                <th>Статус</th><th>Прогресс</th><th>Пакет (JSON)</th><th>Обновлён</th>
                            </tr>
                        </thead>
                        <tbody>
                            %s
                        </tbody>
                    </table>
                    <footer>Автообновление каждые 5 секунд · <a href="/api/packages">JSON API</a></footer>
                </body>
                </html>
                """.formatted(rows);
    }

    /** Сформированную JSON-обёртку пакета показываем в сворачиваемом блоке. */
    private String renderPayload(DocumentPackage p) {
        if (p.getPayload() == null || p.getPayload().isBlank()) {
            return "<span class=\"muted\">—</span>";
        }
        return "<details><summary>показать</summary><pre>"
                + escape(p.getPayload()) + "</pre></details>";
    }

    private String renderStatusBadge(DocumentPackage p) {
        String cls = p.getStatus().isError() ? "badge error" : "badge ok";
        return "<span class=\"" + cls + "\">" + p.getStatus().name() + "</span>";
    }

    /** Рисует 4 шага конвейера как заполненные/пустые точки. */
    private String renderProgress(DocumentPackage p) {
        String[] labels = {"Получен", "Подписан", "Обогащён", "Отправлен"};
        int reached = switch (p.getStatus()) {
            case FETCHED, SIGN_ERROR -> 1;
            case SIGNED, ENRICH_ERROR -> 2;
            case ENRICHED, SEND_ERROR -> 3;
            case SENT -> 4;
        };
        StringBuilder sb = new StringBuilder("<div class=\"steps\">");
        for (int i = 0; i < labels.length; i++) {
            boolean done = i < reached;
            boolean failedHere = p.getStatus().isError() && i == reached;
            String dotCls = failedHere ? "dot fail" : (done ? "dot done" : "dot");
            sb.append("<span class=\"").append(dotCls).append("\" title=\"")
                    .append(labels[i]).append("\"></span>");
        }
        sb.append("</div>");
        return sb.toString();
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String readResource(String name) throws IOException {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(name)) {
            if (in == null) {
                return "";
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void send(HttpExchange exchange, int status, String contentType, String body)
            throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
