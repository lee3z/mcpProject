package com.mcp.server;

import com.mcp.db.OracleDatabase;
import org.apache.log4j.Logger;
import org.apache.log4j.PropertyConfigurator;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class MCPServer {
    private static final Logger logger = Logger.getLogger(MCPServer.class);
    private static final int DEFAULT_PORT = 8080;
    private static HttpServer httpServer;
    private static OracleDatabase database;
    private static RequestHandler requestHandler;

    public static void main(String[] args) {
        try {
            // Log4j 초기화
            initializeLogger();
            
            logger.info("==========================================");
            logger.info("MCP Server for Oracle 12c 시작 중...");
            logger.info("==========================================");

            // HTTP 서버 초기화
            initializeServer(DEFAULT_PORT);
            
            // 종료 훅 등록
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                logger.info("서버를 종료합니다...");
                shutdown();
            }));

            logger.info("MCP Server가 포트 " + DEFAULT_PORT + "에서 실행 중입니다");
            logger.info("CTRL+C를 눌러서 종료할 수 있습니다");

        } catch (Exception e) {
            logger.fatal("서버 시작 중 오류 발생", e);
            System.exit(1);
        }
    }

    private static void initializeLogger() {
        String log4jPath = "src/main/resources/log4j.properties";
        File logFile = new File(log4jPath);
        
        if (logFile.exists()) {
            PropertyConfigurator.configure(log4jPath);
        } else {
            // 기본 설정 사용
            org.apache.log4j.BasicConfigurator.configure();
        }
    }

    private static void initializeServer(int port) throws IOException {
        httpServer = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        
        // /rpc 엔드포인트 등록
        httpServer.createContext("/rpc", new RPCHandler());
        
        // /health 엔드포인트 등록
        httpServer.createContext("/health", new HealthCheckHandler());
        
        // 루트 경로 등록
        httpServer.createContext("/", new RootHandler());
        
        httpServer.setExecutor(null);
        httpServer.start();
    }

    private static void shutdown() {
        try {
            if (database != null && database.isConnected()) {
                database.disconnect();
            }
        } catch (Exception e) {
            logger.error("데이터베이스 연결 해제 중 오류", e);
        }

        if (httpServer != null) {
            httpServer.stop(10);
        }

        logger.info("서버가 종료되었습니다");
    }

    // RPC 핸들러
    static class RPCHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                handlePOST(exchange);
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
        }

        private void handlePOST(HttpExchange exchange) throws IOException {
            String requestBody = readRequestBody(exchange);
            logger.debug("요청 본문: " + requestBody);

            if (requestHandler == null) {
                requestHandler = new RequestHandler(database);
            }

            String responseBody = requestHandler.handleRequest(requestBody);
            
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, responseBody.getBytes(StandardCharsets.UTF_8).length);
            
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(responseBody.getBytes(StandardCharsets.UTF_8));
            }
        }

        private String readRequestBody(HttpExchange exchange) throws IOException {
            StringBuilder sb = new StringBuilder();
            try (InputStream is = exchange.getRequestBody();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
            }
            return sb.toString();
        }
    }

    // 헬스 체크 핸들러
    static class HealthCheckHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String response = "{\"status\": \"healthy\", \"service\": \"MCP Server for Oracle 12c\"}";
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, response.getBytes(StandardCharsets.UTF_8).length);
            
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response.getBytes(StandardCharsets.UTF_8));
            }
        }
    }

    // 루트 경로 핸들러
    static class RootHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String response = "{\n" +
                    "  \"service\": \"MCP Server for Oracle 12c\",\n" +
                    "  \"version\": \"1.0.0\",\n" +
                    "  \"endpoints\": {\n" +
                    "    \"rpc\": \"/rpc (POST - JSON-RPC 2.0)\",\n" +
                    "    \"health\": \"/health (GET - 상태 확인)\"\n" +
                    "  },\n" +
                    "  \"methods\": [\n" +
                    "    \"db.connect\",\n" +
                    "    \"db.disconnect\",\n" +
                    "    \"db.status\",\n" +
                    "    \"db.getTables\",\n" +
                    "    \"db.getTableStructure\",\n" +
                    "    \"db.query\",\n" +
                    "    \"db.execute\"\n" +
                    "  ]\n" +
                    "}";
            
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, response.getBytes(StandardCharsets.UTF_8).length);
            
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response.getBytes(StandardCharsets.UTF_8));
            }
        }
    }
}
