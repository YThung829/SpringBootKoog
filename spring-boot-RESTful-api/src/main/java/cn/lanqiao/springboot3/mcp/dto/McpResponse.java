package cn.lanqiao.springboot3.mcp.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class McpResponse {
    private String jsonrpc = "2.0";
    private Object result;
    private McpError error;
    private Object id;

    // Getters and Setters
    public String getJsonrpc() { return jsonrpc; }
    public void setJsonrpc(String jsonrpc) { this.jsonrpc = jsonrpc; }
    public Object getResult() { return result; }
    public void setResult(Object result) { this.result = result; }
    public McpError getError() { return error; }
    public void setError(McpError error) { this.error = error; }
    public Object getId() { return id; }
    public void setId(Object id) { this.id = id; }
}