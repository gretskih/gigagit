package ru.mcp;

import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.TextResourceContents;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.api.errors.RefAlreadyExistsException;
import org.springaicommunity.mcp.annotation.McpComplete;
import org.springaicommunity.mcp.annotation.McpResource;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;
import ru.service.CreditCardGitService;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Slf4j
@Component
@AllArgsConstructor
public class CreditCardGitMcp {
    private final CreditCardGitService creditCardGitService;

    @McpResource(
            uri = "file://{path}",
            name = "credit-card-get-source-file-from-git",
            description = "Получить исходный файл из ветки репозитория 'develop'."
    )
    public McpSchema.ReadResourceResult loadFile(String path) {
        String decodedPath = URLDecoder.decode(path, StandardCharsets.UTF_8);
        log.info("Path to load: {}", decodedPath);
        try {
            var doc = creditCardGitService.getFile(decodedPath, null);
            return new McpSchema.ReadResourceResult(List.of(
                    new TextResourceContents(decodedPath, "text/x-java-source", doc.getText(), createMetadata(doc))
            ));
        } catch (Exception e) {
            log.error("Failed to load file: {}", e.getMessage(), e);
            throw new RuntimeException(e);
        }
    }

    private Map<String, Object> createMetadata(Document doc) {
        Map<String, Object> metadata = doc.getMetadata();
        metadata.putAll(Map.of(
                "size", doc.getText() != null ? doc.getText().length() : 0,
                "lines", doc.getText() != null ? doc.getText().split("\n").length : 0
        ));
        return metadata;
    }

    @SneakyThrows
    @McpComplete(uri = "file://{path}")
    public List<String> completePath(String path) {
        return creditCardGitService.getFilesByPrefix(path);
    }

    @McpTool(
            name = "credit-card-get-files-paths",
            description = "Возвращает список относительных путей до файлов в текущей ветке репозитория."
    )
    public List<String> getFilesPaths(@McpToolParam String branch) {
        try {
            return creditCardGitService.getFilesPaths(branch);
        } catch (Exception e) {
            log.error("Failed to get files paths: {}", e.getMessage(), e);
            throw new RuntimeException(e);
        }
    }

    @McpTool(
            name = "credit-card-get-source-file-from-git",
            description =
                    "Возвращает содержимое файла из удаленного Git-репозитория. " +
                            "Клонирует/обновляет репозиторий, переключается на указанную ветку и читает указанный файл."
    )
    public String getFile(@McpToolParam String path, @McpToolParam String branch) {
        String decodedPath = URLDecoder.decode(path, StandardCharsets.UTF_8);
        log.info("Get file from path: {}", decodedPath);
        try {
            var doc = creditCardGitService.getFile(decodedPath, branch);
            return doc.getText();
        } catch (Exception e) {
            log.error("Failed to load document: {}", e.getMessage(), e);
            throw new RuntimeException(e);
        }
    }

    @McpTool(
            name = "credit-card-create-branch",
            description =
                    "Создает новую Git-ветку с указанным именем, ответвляясь от текущей ветки develop. " +
                            "Возвращает полное имя созданной ветки."
    )
    public String createBranch(@McpToolParam(required = false) String name) {
        try {
            return creditCardGitService.crateBranch(name);
        } catch (RefAlreadyExistsException e) {
            log.warn("Branch already exists: {}", name);
            String branchName = "feature/AI-" + Math.abs(new Random().nextInt(Integer.MAX_VALUE));
            try {
                return creditCardGitService.crateBranch(branchName);
            } catch (GitAPIException | IOException ex) {
                log.error("Failed to create branch: {}", e.getMessage(), e);
                throw new RuntimeException(ex);
            }
        } catch (Exception e) {
            log.error("Failed to create branch: {}", e.getMessage(), e);
            throw new RuntimeException(e);
        }
    }

    @McpTool(
            name = "credit-card-update-and-commit",
            description =
                    "Обновляет содержимое указанного файла в заданной " +
                            "ветке или сохраняет в новый и создает коммит с сообщением 'Edited file <путь>'."
    )
    public void overwriteFile(@McpToolParam String branch, @McpToolParam String path, @McpToolParam String content) {
        try {
            creditCardGitService.updateFileAndCommit(branch, path, content);
        } catch (Exception e) {
            log.error("Failed to update source file: {}", e.getMessage(), e);
            throw new RuntimeException(e);
        }
    }

    @McpTool(
            name = "credit-card-push-changes",
            description =
                    "Выполняет git push origin <branch> для указанной ветки. " +
                            "Отправляет все локальные коммиты в удаленный репозиторий."
    )
    public void pushChanges(@McpToolParam String branch) {
        try {
            creditCardGitService.pushChanges(branch);
        } catch (Exception e) {
            log.error("Failed to push changes: {}", e.getMessage(), e);
            throw new RuntimeException(e);
        }
    }

    @McpTool(
            name = "credit-card-update-strategy",
            description =
                    "Загружает актуальную версию стратегии .so из Git-репозитория " +
                            "(ветка feature/strategy) и отправляет ее " +
                            "в сервис исполнения стратегий для обновления."
    )
    public void updateStrategy() {
        try {
            creditCardGitService.updateStrategy();
        } catch (Exception e) {
            log.error("Failed to update strategy: {}", e.getMessage(), e);
            throw new RuntimeException(e);
        }
    }
}
