package com.aiqa.reporting;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Serves the unified dashboard and its local screenshot evidence. */
public class DashboardServer {
    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getProperty("port", "8080"));
        // Re-run the merge as a safety net if the dashboard is launched independently.
        CucumberReportMerger.main(args);
        Path target = Paths.get("target").toAbsolutePath().normalize();
        Path dashboardRoot = target.resolve("aiqa-report");
        if (!Files.exists(dashboardRoot.resolve("index.html"))) {
            System.err.println("No report found. Run mvn clean test first.");
            return;
        }
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", exchange -> serve(exchange, target, dashboardRoot));
        server.start();
        System.out.println("AIQA unified dashboard: http://localhost:" + port + " (Ctrl+C to stop)");
    }

    private static void serve(HttpExchange exchange, Path target, Path dashboardRoot) throws IOException {
        String requestPath = exchange.getRequestURI().getPath();
        Path file;
        if (requestPath.equals("/") || requestPath.equals("/index.html")) {
            file = dashboardRoot.resolve("index.html");
        } else if (requestPath.startsWith("/screenshots/")) {
            String name = requestPath.substring("/screenshots/".length());
            file = target.resolve("screenshots").resolve(name).normalize();
            if (!file.startsWith(target.resolve("screenshots"))) {
                send(exchange, 400, "Invalid path", "text/plain; charset=utf-8");
                return;
            }
        } else if (requestPath.equals("/report.json")) {
            file = dashboardRoot.resolve("report.json");
        } else {
            send(exchange, 404, "Not found", "text/plain; charset=utf-8");
            return;
        }
        if (!Files.isRegularFile(file)) {
            send(exchange, 404, "File not found", "text/plain; charset=utf-8");
            return;
        }
        String contentType = URLConnection.guessContentTypeFromName(file.getFileName().toString());
        if (contentType == null) contentType = "application/octet-stream";
        if (file.toString().endsWith(".html")) contentType = "text/html; charset=utf-8";
        if (file.toString().endsWith(".json")) contentType = "application/json; charset=utf-8";
        send(exchange, 200, Files.readAllBytes(file), contentType);
    }

    private static void send(HttpExchange exchange, int status, String body, String contentType) throws IOException {
        send(exchange, status, body.getBytes(java.nio.charset.StandardCharsets.UTF_8), contentType);
    }

    private static void send(HttpExchange exchange, int status, byte[] body, String contentType) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.sendResponseHeaders(status, body.length);
        try (var output = exchange.getResponseBody()) { output.write(body); }
    }
}
