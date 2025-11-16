package cn.lanqiao.springboot3.mcp.controller;

import cn.lanqiao.springboot3.mcp.dto.*;
import cn.lanqiao.springboot3.mcp.service.McpService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/mcp")
public class McpController {

    @Resource
    private McpService mcpService;

    /**
     * MCP 協議的主要端點
     */
    @PostMapping("/messages")
    public McpResponse handleMessage(@RequestBody McpRequest request) {
        McpResponse response = new McpResponse();
        response.setJsonrpc("2.0");
        response.setId(request.getId());

        try {
            switch (request.getMethod()) {
                case "initialize":
                    response.setResult(mcpService.initialize(request.getParams()));
                    break;

                case "tools/list":
                    response.setResult(mcpService.listTools());
                    break;

                case "tools/call":
                    response.setResult(mcpService.callTool(request.getParams()));
                    break;

                default:
                    McpError error = new McpError();
                    error.setCode(-32601);
                    error.setMessage("找不到方法: " + request.getMethod());
                    response.setError(error);
            }
        } catch (Exception e) {
            McpError error = new McpError();
            error.setCode(-32603);
            error.setMessage("內部錯誤: " + e.getMessage());
            response.setError(error);
        }

        return response;
    }

    /**
     * 健康檢查端點
     */
    @GetMapping("/health")
    public String health() {
        return "MCP Server is running!";
    }
}