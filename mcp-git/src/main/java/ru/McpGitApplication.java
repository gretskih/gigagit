package ru;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@ConfigurationPropertiesScan
@SpringBootApplication
public class McpGitApplication {
    public static void main(String[] args) {
        SpringApplication.run(McpGitApplication.class, args);
    }
}
