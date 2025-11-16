package cn.lanqiao.springboot3.mcp.service;

import cn.lanqiao.springboot3.dao.UserDao;
import cn.lanqiao.springboot3.entity.User;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;

@Service
public class McpService {

    @Resource
    private UserDao userDao;

    /**
     * 初始化 MCP 連接
     */
    public Map<String, Object> initialize(Map<String, Object> params) {
        return Map.of(
                "protocolVersion", "2024-11-05",
                "serverInfo", Map.of(
                        "name", "springboot3-user-management-mcp",
                        "version", "1.0.0"
                ),
                "capabilities", Map.of(
                        "tools", Map.of("listChanged", true)
                )
        );
    }

    /**
     * 列出所有可用的工具
     */
    public Map<String, Object> listTools() {
        List<Map<String, Object>> tools = new ArrayList<>();

        // 工具 1: 獲取單個用戶
        tools.add(Map.of(
                "name", "get_user",
                "description", "根據用戶 ID 查詢用戶信息",
                "inputSchema", Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "id", Map.of(
                                        "type", "integer",
                                        "description", "用戶的 ID"
                                )
                        ),
                        "required", List.of("id")
                )
        ));

        // 工具 2: 列出所有用戶
        tools.add(Map.of(
                "name", "list_users",
                "description", "查詢所有用戶列表",
                "inputSchema", Map.of(
                        "type", "object",
                        "properties", Map.of()
                )
        ));

        // 工具 3: 創建用戶
        tools.add(Map.of(
                "name", "create_user",
                "description", "創建新用戶",
                "inputSchema", Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "name", Map.of(
                                        "type", "string",
                                        "description", "用戶名稱"
                                ),
                                "password", Map.of(
                                        "type", "string",
                                        "description", "用戶密碼"
                                )
                        ),
                        "required", List.of("name", "password")
                )
        ));

        // 工具 4: 更新用戶
        tools.add(Map.of(
                "name", "update_user",
                "description", "更新用戶信息",
                "inputSchema", Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "id", Map.of(
                                        "type", "integer",
                                        "description", "用戶的 ID"
                                ),
                                "name", Map.of(
                                        "type", "string",
                                        "description", "新的用戶名稱"
                                ),
                                "password", Map.of(
                                        "type", "string",
                                        "description", "新的用戶密碼"
                                )
                        ),
                        "required", List.of("id", "name", "password")
                )
        ));

        // 工具 5: 刪除用戶
        tools.add(Map.of(
                "name", "delete_user",
                "description", "根據 ID 刪除用戶",
                "inputSchema", Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "id", Map.of(
                                        "type", "integer",
                                        "description", "要刪除的用戶 ID"
                                )
                        ),
                        "required", List.of("id")
                )
        ));

        return Map.of("tools", tools);
    }

    /**
     * 執行工具調用
     */
    public Map<String, Object> callTool(Map<String, Object> params) {
        String toolName = (String) params.get("name");
        @SuppressWarnings("unchecked")
        Map<String, Object> arguments = (Map<String, Object>) params.get("arguments");

        try {
            switch (toolName) {
                case "get_user":
                    return executeGetUser(arguments);
                case "list_users":
                    return executeListUsers();
                case "create_user":
                    return executeCreateUser(arguments);
                case "update_user":
                    return executeUpdateUser(arguments);
                case "delete_user":
                    return executeDeleteUser(arguments);
                default:
                    throw new IllegalArgumentException("未知的工具: " + toolName);
            }
        } catch (Exception e) {
            return Map.of(
                    "content", List.of(
                            Map.of(
                                    "type", "text",
                                    "text", "錯誤: " + e.getMessage()
                            )
                    ),
                    "isError", true
            );
        }
    }

    private Map<String, Object> executeGetUser(Map<String, Object> args) {
        Integer id = ((Number) args.get("id")).intValue();

        if (id == null || id < 1) {
            throw new IllegalArgumentException("無效的用戶 ID");
        }

        User user = userDao.getUserById(id);

        if (user == null) {
            return Map.of(
                    "content", List.of(
                            Map.of(
                                    "type", "text",
                                    "text", "找不到 ID 為 " + id + " 的用戶"
                            )
                    )
            );
        }

        String result = String.format(
                "用戶信息:\n- ID: %d\n- 名稱: %s\n- 密碼: %s",
                user.getId(), user.getName(), "******"
        );

        return Map.of(
                "content", List.of(
                        Map.of(
                                "type", "text",
                                "text", result
                        )
                )
        );
    }

    private Map<String, Object> executeListUsers() {
        List<User> users = userDao.findAllUsers();

        if (users.isEmpty()) {
            return Map.of(
                    "content", List.of(
                            Map.of(
                                    "type", "text",
                                    "text", "目前沒有任何用戶"
                            )
                    )
            );
        }

        StringBuilder result = new StringBuilder("用戶列表 (共 " + users.size() + " 個):\n\n");
        for (User user : users) {
            result.append(String.format("- ID: %d, 名稱: %s\n", user.getId(), user.getName()));
        }

        return Map.of(
                "content", List.of(
                        Map.of(
                                "type", "text",
                                "text", result.toString()
                        )
                )
        );
    }

    private Map<String, Object> executeCreateUser(Map<String, Object> args) {
        String name = (String) args.get("name");
        String password = (String) args.get("password");

        if (!StringUtils.hasText(name) || !StringUtils.hasText(password)) {
            throw new IllegalArgumentException("名稱和密碼不能為空");
        }

        User user = new User();
        user.setName(name);
        user.setPassword(password);

        int result = userDao.insertUser(user);

        if (result > 0) {
            return Map.of(
                    "content", List.of(
                            Map.of(
                                    "type", "text",
                                    "text", "✓ 成功創建用戶: " + name
                            )
                    )
            );
        } else {
            throw new RuntimeException("創建用戶失敗");
        }
    }

    private Map<String, Object> executeUpdateUser(Map<String, Object> args) {
        Integer id = ((Number) args.get("id")).intValue();
        String name = (String) args.get("name");
        String password = (String) args.get("password");

        if (id == null || id < 1) {
            throw new IllegalArgumentException("無效的用戶 ID");
        }

        if (!StringUtils.hasText(name) || !StringUtils.hasText(password)) {
            throw new IllegalArgumentException("名稱和密碼不能為空");
        }

        User user = userDao.getUserById(id);
        if (user == null) {
            throw new IllegalArgumentException("找不到 ID 為 " + id + " 的用戶");
        }

        user.setName(name);
        user.setPassword(password);

        int result = userDao.updUser(user);

        if (result > 0) {
            return Map.of(
                    "content", List.of(
                            Map.of(
                                    "type", "text",
                                    "text", "✓ 成功更新用戶 ID: " + id
                            )
                    )
            );
        } else {
            throw new RuntimeException("更新用戶失敗");
        }
    }

    private Map<String, Object> executeDeleteUser(Map<String, Object> args) {
        Integer id = ((Number) args.get("id")).intValue();

        if (id == null || id < 1) {
            throw new IllegalArgumentException("無效的用戶 ID");
        }

        int result = userDao.delUser(id);

        if (result > 0) {
            return Map.of(
                    "content", List.of(
                            Map.of(
                                    "type", "text",
                                    "text", "✓ 成功刪除用戶 ID: " + id
                            )
                    )
            );
        } else {
            throw new RuntimeException("刪除用戶失敗，可能用戶不存在");
        }
    }
}