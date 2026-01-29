package ru.config;

import chat.giga.springai.GigaChatOptions;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

@Data
@ConfigurationProperties(prefix = "gigachat")
public class ChatProperties {
    private boolean enabled = true;
    private Map<Chat, GigaChatOptions> options = new HashMap<>();

    public static enum Chat {
        GIT_WORK_FLOW, GENERIC
    }
}
