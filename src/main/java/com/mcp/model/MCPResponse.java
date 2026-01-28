package com.mcp.model;

public class MCPResponse {
    private String jsonrpc;
    private Object result;
    private MCPError error;
    private String id;

    public MCPResponse() {
        this.jsonrpc = "2.0";
    }

    public MCPResponse(String jsonrpc, Object result, String id) {
        this.jsonrpc = jsonrpc;
        this.result = result;
        this.id = id;
    }

    public MCPResponse(String jsonrpc, MCPError error, String id) {
        this.jsonrpc = jsonrpc;
        this.error = error;
        this.id = id;
    }

    public String getJsonrpc() {
        return jsonrpc;
    }

    public void setJsonrpc(String jsonrpc) {
        this.jsonrpc = jsonrpc;
    }

    public Object getResult() {
        return result;
    }

    public void setResult(Object result) {
        this.result = result;
    }

    public MCPError getError() {
        return error;
    }

    public void setError(MCPError error) {
        this.error = error;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    @Override
    public String toString() {
        return "MCPResponse{" +
                "jsonrpc='" + jsonrpc + '\'' +
                ", result=" + result +
                ", error=" + error +
                ", id='" + id + '\'' +
                '}';
    }
}
