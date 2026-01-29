package ru.config;

import lombok.AllArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static ru.config.ChatProperties.Chat.GENERIC;
import static ru.config.ChatProperties.Chat.GIT_WORK_FLOW;

@AllArgsConstructor
@Configuration
@ConditionalOnProperty(value = "gigachat.enabled", havingValue = "true")
public class ChatClientConfig {
    private final ChatProperties chatProperties;

    @Bean("gitChatClient")
    public ChatClient gitChatClient(ChatClient.Builder chatClientBuilder, SyncMcpToolCallbackProvider toolCallbackProvider) {
        return chatClientBuilder
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .defaultSystem("Ты - эксперт в разработке на Java. Ты должен работать с Git при помощи инструментов.")
                .defaultToolCallbacks(toolCallbackProvider.getToolCallbacks())
                .defaultOptions(chatProperties.getOptions().get(GIT_WORK_FLOW))
                .build();
    }

    @Bean("genericChatClient")
    public ChatClient genericChatClient(ChatClient.Builder chatClientBuilder) {
        return chatClientBuilder
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .defaultSystem("Ты - эксперт по всем вопросам.")
                .defaultOptions(chatProperties.getOptions().get(GENERIC))
                .build();
    }
}
