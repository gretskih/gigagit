package ru.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

@Data
@ConfigurationProperties(prefix = "git")
public class GitProperties {
    private final Map<Strategy, Pair> strategy;

    public record Pair(Repository code, Repository binary) {}
    public record Repository(String url, String login, String token) {}
}
