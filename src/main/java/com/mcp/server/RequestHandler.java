package com.mcp.server;

import com.google.gson.Gson;
import com.mcp.db.OracleDatabase;
import com.mcp.model.MCPError;
import com.mcp.model.MCPRequest;
import com.mcp.model.MCPResponse;
import org.apache.log4j.Logger;

import java.sql.SQLException;
import java.util.*;

public class RequestHandler {
    private static final Logger logger = Logger.getLogger(RequestHandler.class);
    private OracleDatabase database;
    private Gson gson;

    public RequestHandler(OracleDatabase database) {
        this.database = database;
        this.gson = new Gson();
    }

    public String handleRequest(String requestBody) {
        try {
            MCPRequest request = gson.fromJson(requestBody, MCPRequest.class);
            logger.info("수신된 요청: " + request);

            MCPResponse response = processRequest(request);
            String responseBody = gson.toJson(response);
            logger.info("전송할 응답: " + responseBody);

            return responseBody;
        } catch (Exception e) {
            logger.error("요청 처리 중 오류 발생", e);
            MCPResponse errorResponse = new MCPResponse(
                    "2.0",
                    new MCPError(-32603, "Internal server error", e.getMessage()),
                    null
            );
            return gson.toJson(errorResponse);
        }
    }

    private MCPResponse processRequest(MCPRequest request) {
        String method = request.getMethod();
        Map<String, Object> params = request.getParams() != null ? request.getParams() : new HashMap<>();

        try {
            switch (method) {
                case "db.connect":
                    return handleConnect(params, request.getId());
                case "db.disconnect":
                    return handleDisconnect(request.getId());
                case "db.status":
                    return handleStatus(request.getId());
                case "db.getTables":
                    return handleGetTables(request.getId());
                case "db.getTableStructure":
                    return handleGetTableStructure(params, request.getId());
                case "db.query":
                    return handleQuery(params, request.getId());
                case "db.execute":
                    return handleExecute(params, request.getId());
                default:
                    return new MCPResponse(
                            "2.0",
                            new MCPError(-32601, "Method not found"),
                            request.getId()
                    );
            }
        } catch (Exception e) {
            logger.error("메서드 처리 중 오류 발생: " + method, e);
            return new MCPResponse(
                    "2.0",
                    new MCPError(-32603, "Internal server error", e.getMessage()),
                    request.getId()
            );
        }
    }

    private MCPResponse handleConnect(Map<String, Object> params, String id) throws SQLException {
        String host = (String) params.get("host");
        Integer port = ((Number) params.get("port")).intValue();
        String serviceName = (String) params.get("serviceName");
        String username = (String) params.get("username");
        String password = (String) params.get("password");

        database = new OracleDatabase(host, port, serviceName, username, password);
        database.connect();

        Map<String, Object> result = new HashMap<>();
        result.put("connected", true);
        result.put("message", "Oracle 12c 데이터베이스에 연결되었습니다");

        return new MCPResponse("2.0", result, id);
    }

    private MCPResponse handleDisconnect(String id) throws SQLException {
        if (database != null) {
            database.disconnect();
        }

        Map<String, Object> result = new HashMap<>();
        result.put("disconnected", true);
        result.put("message", "데이터베이스 연결을 해제했습니다");

        return new MCPResponse("2.0", result, id);
    }

    private MCPResponse handleStatus(String id) {
        Map<String, Object> result = new HashMap<>();
        if (database != null) {
            result.put("connected", database.isConnected());
            result.put("message", database.isConnected() ? "데이터베이스에 연결됨" : "데이터베이스 연결 해제됨");
        } else {
            result.put("connected", false);
            result.put("message", "데이터베이스가 초기화되지 않았습니다");
        }

        return new MCPResponse("2.0", result, id);
    }

    private MCPResponse handleGetTables(String id) throws SQLException {
        if (!database.isConnected()) {
            return new MCPResponse(
                    "2.0",
                    new MCPError(-32000, "데이터베이스에 연결되지 않았습니다"),
                    id
            );
        }

        List<String> tables = database.getTableList();
        Map<String, Object> result = new HashMap<>();
        result.put("tables", tables);
        result.put("count", tables.size());

        return new MCPResponse("2.0", result, id);
    }

    private MCPResponse handleGetTableStructure(Map<String, Object> params, String id) throws SQLException {
        if (!database.isConnected()) {
            return new MCPResponse(
                    "2.0",
                    new MCPError(-32000, "데이터베이스에 연결되지 않았습니다"),
                    id
            );
        }

        String tableName = (String) params.get("tableName");
        if (tableName == null || tableName.trim().isEmpty()) {
            return new MCPResponse(
                    "2.0",
                    new MCPError(-32602, "Invalid params: tableName is required"),
                    id
            );
        }

        Map<String, Object> structure = database.getTableStructure(tableName);
        return new MCPResponse("2.0", structure, id);
    }

    private MCPResponse handleQuery(Map<String, Object> params, String id) throws SQLException {
        if (!database.isConnected()) {
            return new MCPResponse(
                    "2.0",
                    new MCPError(-32000, "데이터베이스에 연결되지 않았습니다"),
                    id
            );
        }

        String sql = (String) params.get("sql");
        if (sql == null || sql.trim().isEmpty()) {
            return new MCPResponse(
                    "2.0",
                    new MCPError(-32602, "Invalid params: sql is required"),
                    id
            );
        }

        List<Map<String, Object>> results = database.executeQuery(sql);
        Map<String, Object> result = new HashMap<>();
        result.put("rows", results);
        result.put("rowCount", results.size());

        return new MCPResponse("2.0", result, id);
    }

    private MCPResponse handleExecute(Map<String, Object> params, String id) throws SQLException {
        if (!database.isConnected()) {
            return new MCPResponse(
                    "2.0",
                    new MCPError(-32000, "데이터베이스에 연결되지 않았습니다"),
                    id
            );
        }

        String sql = (String) params.get("sql");
        if (sql == null || sql.trim().isEmpty()) {
            return new MCPResponse(
                    "2.0",
                    new MCPError(-32602, "Invalid params: sql is required"),
                    id
            );
        }

        int updateCount = database.executeUpdate(sql);
        Map<String, Object> result = new HashMap<>();
        result.put("affectedRows", updateCount);
        result.put("message", updateCount + "개의 행이 영향을 받았습니다");

        return new MCPResponse("2.0", result, id);
    }
}
