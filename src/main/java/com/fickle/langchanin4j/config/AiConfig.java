package com.fickle.langchanin4j.config;

import com.fickle.langchanin4j.service.ToolsService;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.McpTransport;
import dev.langchain4j.mcp.client.transport.stdio.StdioMcpTransport;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.*;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.util.List;
import java.util.spi.ToolProvider;

/**
 * @author Administrator
 * @date 2026/1/20
 * @apiNote 大模型上下文配置
 */
@Configuration
public class AiConfig {
    public interface Assistant {

        String chat(String message);

        /**
         * 流式响应
         *
         * @param message 用户输入，方法是一个参数时没有使用@UserMessage修饰，默认是@UserMessage
         * @return 流式输出
         */
        TokenStream stream(String message);
    }

    @Bean
    public Assistant assistant(ChatModel chatModel,
                               StreamingChatModel streamingChatModel) {
        ChatMemory chatMemory = MessageWindowChatMemory.withMaxMessages(100);

        // 为Assistant创建动态代理，chat时将对话内容存储到ChatMemory，下次对话时再从ChatMemory取出上下文放入新对话
        return AiServices.builder(Assistant.class)
                .chatModel(chatModel)
                .streamingChatModel(streamingChatModel)
                .chatMemory(chatMemory)
                .build();
    }

    public interface AssistantUnique {

        String chat(@MemoryId int memoryId, @UserMessage String message);

        /**
         * 流式响应
         *
         * @param memoryId 会话标识
         * @param message  用户输入
         * @return 流式响应
         */
        TokenStream stream(@MemoryId int memoryId, @UserMessage String message);

        /**
         * 通过@SystemMessage定义系统提示词，并使用@V将传入变量嵌入提示词中{{}}修饰的部分
         *
         * @param memoryId    会话标识
         * @param message     用户输入
         * @param currentDate 将此数据嵌入到系统提示词
         * @return 流式响应
         */
        @SystemMessage("""
                你是一个航空公司的客户聊天支持代理。请以友好、乐于助人且愉快的方式来回复。
                您正在通过在线聊天系统与客户互动。
                在提供有关预定或取消预定的消息之前，你必须始终从用户输入获取以下信息：预定号、客户姓名。
                请讲中文。
                今天的日期是{{current_date}}
                """)
        TokenStream stream(@MemoryId int memoryId, @UserMessage String message, @V("current_date") String currentDate);
    }

    @Bean
    public AssistantUnique assistantUnique(ChatModel chatModel,
                                           StreamingChatModel streamingChatModel) {

        // 为AssistantUnique创建动态代理，chat时将对话内容存储到ChatMemory，下次对话时再从ChatMemory取出上下文放入新对话
        return AiServices.builder(AssistantUnique.class)
                .chatModel(chatModel)
                .streamingChatModel(streamingChatModel)
                // 使用构造器为每个对话创建上下文
                .chatMemoryProvider(memoryId ->
                        MessageWindowChatMemory.builder()
                                .id(memoryId)
                                .maxMessages(100)
                                .build()
                )
                .build();
    }

    @Bean
    @ConditionalOnBean(PersistentChatMemoryStore.class)
    public AssistantUnique assistantUniqueStore(ChatModel chatModel,
                                                StreamingChatModel streamingChatModel,
                                                PersistentChatMemoryStore store) {

        ChatMemoryProvider chatMemoryProvider = memoryId ->
                MessageWindowChatMemory.builder()
                        .id(memoryId)
                        .maxMessages(100)
                        // 添加对话持久化
                        .chatMemoryStore(store)
                        .build();

        // 为AssistantUnique创建动态代理，chat时将对话内容存储到ChatMemory，下次对话时再从ChatMemory取出上下文放入新对话
        return AiServices.builder(AssistantUnique.class)
                .chatModel(chatModel)
                .streamingChatModel(streamingChatModel)
                // 使用构造器为每个上下文创建
                .chatMemoryProvider(chatMemoryProvider)
                .build();
    }

    @Bean
    public AssistantUnique assistantUniqueStoreFunctionCall(ChatModel chatModel,
                                                            StreamingChatModel streamingChatModel,
                                                            ToolsService toolsService,
                                                            PersistentChatMemoryStore store) {
        ChatMemoryProvider chatMemoryProvider = memoryId ->
                MessageWindowChatMemory.builder()
                        .id(memoryId)
                        .maxMessages(100)
                        // 添加对话持久化
                        .chatMemoryStore(store)
                        .build();

        // 为AssistantUnique创建动态代理，chat时将对话内容存储到ChatMemory，下次对话时再从ChatMemory取出上下文放入新对话
        return AiServices.builder(AssistantUnique.class)
                .chatModel(chatModel)
                .streamingChatModel(streamingChatModel)
                // 添加FunctionCall的服务
                .tools(toolsService)
                // 使用构造器为每个对话创建上下文
                .chatMemoryProvider(chatMemoryProvider)
                .build();
    }

    @Bean
    public EmbeddingStore<TextSegment> embeddingStore() {
        return new InMemoryEmbeddingStore<>();
    }

    @Bean
    public AssistantUnique assistantUniqueStoreFunctionCallEmbedding(ChatModel chatModel,
                                                                     StreamingChatModel streamingChatModel,
                                                                     ToolsService toolsService,
                                                                     PersistentChatMemoryStore store,
                                                                     EmbeddingStore<TextSegment> embeddingStore,
                                                                     EmbeddingModel embeddingModel) {
        ChatMemoryProvider chatMemoryProvider = memoryId ->
                MessageWindowChatMemory.builder()
                        .id(memoryId)
                        .maxMessages(100)
                        // 添加对话持久化
                        .chatMemoryStore(store)
                        .build();

        ContentRetriever contentRetriever = EmbeddingStoreContentRetriever.builder()
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStore)
                .maxResults(5) // 取结果的 top 5
                .minScore(0.6) // 取结果相关性得分大于0.6的
                .build();

        // 为AssistantUnique创建动态代理，chat时将对话内容存储到ChatMemory，下次对话时再从ChatMemory取出上下文放入新对话
        return AiServices.builder(AssistantUnique.class)
                .chatModel(chatModel)
                .streamingChatModel(streamingChatModel)
                // 添加FunctionCall的服务
                .tools(toolsService)
                // 使用构造器为每个对话创建上下文
                .chatMemoryProvider(chatMemoryProvider)
                // 添加内容检索
                .contentRetriever(contentRetriever)
                .build();
    }

    @Bean
    public AssistantUnique assistantUniqueStoreFunctionCallEmbeddingMcp(ChatModel chatModel,
                                                                     StreamingChatModel streamingChatModel,
                                                                     ToolsService toolsService,
                                                                     PersistentChatMemoryStore store,
                                                                     EmbeddingStore<TextSegment> embeddingStore,
                                                                     EmbeddingModel embeddingModel) {
        ChatMemoryProvider chatMemoryProvider = memoryId ->
                MessageWindowChatMemory.builder()
                        .id(memoryId)
                        .maxMessages(100)
                        // 添加对话持久化
                        .chatMemoryStore(store)
                        .build();

        ContentRetriever contentRetriever = EmbeddingStoreContentRetriever.builder()
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStore)
                .maxResults(5) // 取结果的 top 5
                .minScore(0.6) // 取结果相关性得分大于0.6的
                .build();

        // 添加MCP
        McpToolProvider toolProvider = null;

        try(McpTransport transport = StdioMcpTransport.builder()
                .command(List.of("cmd",
                        "/c",
                        "npx",
                        "-y",
                        "@modelcontextprotocol/server-everything@0.6.2"))
                .logEvents(true) // only if you want to see the traffic in the log
                .build();
            McpClient client = DefaultMcpClient.builder()
                    .transport(transport)
                    .build()){

            toolProvider = McpToolProvider.builder()
                    .mcpClients(List.of(client))
                    .build();
        } catch (Exception e){
            e.printStackTrace();
        }


        // 为AssistantUnique创建动态代理，chat时将对话内容存储到ChatMemory，下次对话时再从ChatMemory取出上下文放入新对话
        return AiServices.builder(AssistantUnique.class)
                .chatModel(chatModel)
                .streamingChatModel(streamingChatModel)
                // 添加FunctionCall的服务
                .tools(toolsService,toolProvider)
                // 使用构造器为每个对话创建上下文
                .chatMemoryProvider(chatMemoryProvider)
                // 添加内容检索
                .contentRetriever(contentRetriever)
                .build();
    }

}
