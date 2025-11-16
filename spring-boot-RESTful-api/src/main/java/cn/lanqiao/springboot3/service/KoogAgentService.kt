
package cn.lanqiao.springboot3.service

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet
import ai.koog.agents.core.tools.reflect.asTools
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.executor.ollama.client.OllamaClient
import ai.koog.prompt.llm.LLMCapability
import ai.koog.prompt.llm.LLMProvider
import ai.koog.prompt.llm.LLModel
import cn.lanqiao.springboot3.dao.UserDao
import cn.lanqiao.springboot3.entity.User
import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import jakarta.annotation.PostConstruct
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service

@Service
class KoogAgentService(
    private val userDao: UserDao,
) {

    @Value("\${koog.ollama.model}")
    private lateinit var ollamaModel: String

    @Value("\${koog.ollama.baseUrl:http://localhost:11434}")
    private lateinit var ollamaBaseUrl: String

    private lateinit var agent: AIAgent<String, String>
//    private lateinit var promptExecutor: PromptExecutor

    @PostConstruct
    fun init() {
        System.setProperty("io.ktor.client.engine", "io.ktor.client.engine.cio.CIO")

        val ollamaClient = OllamaClient(
            baseUrl = ollamaBaseUrl
        )

        // Create the prompt executor and register the Ollama client
        val promptExecutor = MultiLLMPromptExecutor(ollamaClient)
        // Create UserTools as a class-based tool
        val userTools = UserTools(userDao)

        // Create tool registry using builder pattern
        val toolRegistry = ToolRegistry {
            tools(userTools.asTools())
        }
        val llmModel = LLModel(
            provider = LLMProvider.Ollama,
            id = ollamaModel,
            capabilities = listOf(
                LLMCapability.Tools
            ),
            contextLength = 8192L,  // Default context length for most Ollama models
            maxOutputTokens = 4096L
        )
        // Create the AI agent using Spring-injected executor
        agent = AIAgent(
            promptExecutor = promptExecutor,
            llmModel = llmModel,
            systemPrompt = """
                You are a helpful database assistant powered by DeepSeek R1.
                You can manage users in the database using the following tools:
                - get_user(id: int): Retrieve a user by ID
                - list_users(): List all users
                - create_user(userName: string, password: string): Create a new user
                - update_user(id: int, userName: string, password: string): Update an existing user
                - delete_user(id: int): Delete a user
                
                Always provide clear, helpful responses. When using tools, explain what you're doing.
            """.trimIndent(),
            toolRegistry = toolRegistry
        )
    }

    suspend fun runAgent(userInput: String): String {
        return agent.run(userInput)
    }

    fun runAgentBlocking(userInput: String): String = runBlocking {
        runAgent(userInput)
    }
}

// Define tools as a class-based ToolSet
class UserTools(private val userDao: UserDao) : ToolSet {

    @Tool
    @LLMDescription("Retrieve a user by their ID")
    fun get_user(@LLMDescription("The user ID") id: Int): String {
        val user = userDao.getUserById(id)
        return if (user != null) {
            "Found user: ID=${user.id}, Username=${user.name}"
        } else {
            "User with ID $id not found"
        }
    }

    @Tool
    @LLMDescription("List all users in the database")
    fun list_users(): String {
        val users = userDao.findAllUsers()
        return if (users.isEmpty()) {
            "No users found in the database"
        } else {
            "Found ${users.size} users:\n" +
                    users.joinToString("\n") {
                        "- ID: ${it.id}, Username: ${it.name}"
                    }
        }
    }

    @Tool
    @LLMDescription("Create a new user")
    fun create_user(
        @LLMDescription("Username for the new user") userName: String,
        @LLMDescription("Password for the new user") password: String
    ): String {
        val user = User().apply {
            this.name = userName
            this.password = password
        }

        val result = userDao.insertUser(user)
        return if (result > 0) {
            "Successfully created user '$userName'"
        } else {
            "Failed to create user"
        }
    }

    @Tool
    @LLMDescription("Update an existing user")
    fun update_user(
        @LLMDescription("The user ID") id: Int,
        @LLMDescription("New username") userName: String?,
        @LLMDescription("New password") password: String?
    ): String {
        val user = User().apply {
            this.id = id
            this.name = userName
            this.password = password
        }

        val result = userDao.updUser(user)
        return if (result > 0) {
            "Successfully updated user ID $id"
        } else {
            "Failed to update user or user not found"
        }
    }

    @Tool
    @LLMDescription("Delete a user by ID")
    fun delete_user(@LLMDescription("The user ID") id: Int): String {
        val result = userDao.delUser(id)
        return if (result > 0) {
            "Successfully deleted user ID $id"
        } else {
            "Failed to delete user or user not found"
        }
    }
}