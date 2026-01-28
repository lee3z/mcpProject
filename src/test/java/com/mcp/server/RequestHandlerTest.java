package com.mcp.server;

import com.google.gson.Gson;
import com.mcp.model.MCPError;
import com.mcp.model.MCPRequest;
import com.mcp.model.MCPResponse;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

public class RequestHandlerTest {
    private RequestHandler requestHandler;
    private Gson gson;

    @Before
    public void setUp() {
        requestHandler = new RequestHandler(null);
        gson = new Gson();
    }

    @Test
    public void testHealthStatus() {
        Map<String, Object> params = new HashMap<>();
        String requestBody = gson.toJson(new MCPRequest(
                "2.0",
                "db.status",
                params,
                "1"
        ));

        String response = requestHandler.handleRequest(requestBody);
        assertNotNull(response);
        assertTrue(response.contains("jsonrpc"));
    }

    @Test
    public void testInvalidMethod() {
        Map<String, Object> params = new HashMap<>();
        String requestBody = gson.toJson(new MCPRequest(
                "2.0",
                "invalid.method",
                params,
                "2"
        ));

        String response = requestHandler.handleRequest(requestBody);
        assertTrue(response.contains("Method not found"));
    }

    @Test
    public void testJsonRPCFormat() {
        MCPRequest request = new MCPRequest(
                "2.0",
                "db.status",
                new HashMap<>(),
                "3"
        );

        String json = gson.toJson(request);
        MCPRequest parsed = gson.fromJson(json, MCPRequest.class);

        assertEquals(request.getJsonrpc(), parsed.getJsonrpc());
        assertEquals(request.getMethod(), parsed.getMethod());
        assertEquals(request.getId(), parsed.getId());
    }
}
