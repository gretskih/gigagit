package ru.service;

import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.api.errors.JGitInternalException;
import org.eclipse.jgit.transport.CredentialsProvider;
import org.eclipse.jgit.transport.RefSpec;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;
import ru.config.GitProperties;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static ru.config.Strategy.CREDIT_CARD;

@Slf4j
@Service
public class CreditCardGitService {
    public static final String DEVELOP = "develop";
    public static final String TEMP = "temp";

    private final UsernamePasswordCredentialsProvider credentialsProviderSource;
    private final UsernamePasswordCredentialsProvider credentialsProviderStrategy;
    private final File workingDirSource;
    private final File workingDirStrategy;
    private final String sourceGitPath;
    private final String strategyGitPath;
    private final ExecutorService pool;

    public CreditCardGitService(GitProperties gitProperties) {
        var pair = gitProperties.getStrategy().get(CREDIT_CARD);
        workingDirSource = new File(Paths.get(TEMP, UUID.randomUUID().toString()).toAbsolutePath().toString());
        workingDirStrategy = new File(Paths.get(TEMP, UUID.randomUUID().toString()).toAbsolutePath().toString());
        credentialsProviderSource = new UsernamePasswordCredentialsProvider(pair.code().login(), pair.code().token());
        credentialsProviderStrategy = new UsernamePasswordCredentialsProvider(pair.binary().login(), pair.binary().token());
        sourceGitPath = pair.code().url();
        strategyGitPath = pair.binary().url();
        pool = Executors.newCachedThreadPool();
    }

    public synchronized Document getFile(String filePath, String branch) throws GitAPIException, IOException {
        cloneRepoSource();
        String text = "";
        try (Git git = Git.open(workingDirSource)) {
            checkoutBranch(branch, git, credentialsProviderSource);
            File file = new File(workingDirSource, filePath);
            text = Files.readString(file.toPath());
        }
        return Document.builder().text(text).metadata(Map.of("path", filePath, "branch", branch)).build();
    }

    public synchronized String crateBranch(String branchName) throws GitAPIException, IOException {
        cloneRepoSource();
        try (Git git = Git.open(workingDirSource)) {
            checkoutBranch(DEVELOP, git, credentialsProviderSource);
            pullFetch(git);

            if(isNull(branchName)) branchName = "feature/AI-" + Math.abs(new Random().nextInt(Integer.MAX_VALUE));
            git.branchCreate().setName(branchName).call();
            log.info("Created branch name: {}", branchName);
            return branchName;
        }
    }

    public synchronized void updateFileAndCommit(String branchName, String path, String content) throws GitAPIException, IOException {
        cloneRepoSource();
        try (Git git = Git.open(workingDirSource)) {
            updateOrCreateFile(branchName, path, content, git);
            git.commit().setAll(true).setMessage("Edited file " + path).call();
            log.info("Changes committed to branch: {}", branchName);
        }
    }

    public synchronized void pushChanges(String branchName) throws GitAPIException, IOException {
        try (Git git = Git.open(workingDirSource)) {
            git.push()
                    .setCredentialsProvider(credentialsProviderSource)
                    .setRemote("origin")
                    .setRefSpecs(new RefSpec(branchName + ":" + branchName))
                    .call();

            log.info("Changes pushed to branch: {}", branchName);
        }
    }

    public synchronized List<String> getFilesByPrefix(String prefix) throws IOException, GitAPIException {
        File srcDir = new File(workingDirSource, "src");
        if (!srcDir.exists()) {
            CompletableFuture.runAsync(() -> {
                try {
                    cloneRepoSource();
                } catch (GitAPIException e) {
                    log.warn(e.getMessage());
                }
            }, pool);
            return List.of("Searching files...");
        }
        return getFilesPaths(null).stream()
                .filter(file -> file.startsWith(prefix))
                .sorted()
                .limit(40)
                .toList();
    }

    public synchronized void updateStrategy() throws GitAPIException, IOException {
        cloneRepoStrategy();
        try (Git git = Git.open(workingDirStrategy)) {
            checkoutBranch("feature/strategy", git, credentialsProviderStrategy);
        }
        // TODO rest request to manager for replace binary
    }

    public synchronized List<String> getFilesPaths(String branch) throws IOException, GitAPIException {
        log.info("Getting paths files from branch: {}", branch);
        Path rootPath = workingDirSource.toPath();
        cloneRepoSource();
        checkoutBranch(nonNull(branch) ? branch : DEVELOP, Git.open(workingDirSource), credentialsProviderSource);
        try (var walk = Files.walk(rootPath)) {
            return walk.filter(Files::isRegularFile)
                    .map(rootPath::relativize)
                    .map(Path::toString)
                    .filter(file -> !file.startsWith("."))
                    .map(path -> path.replace(File.separator, "/"))
                    .toList();
        }
    }

    private void updateOrCreateFile(String branch, String path, String content, Git git) throws IOException, GitAPIException {
        checkoutBranch(branch, git, credentialsProviderSource);

        File file = new File(workingDirSource, path);
        Files.createDirectories(file.toPath().getParent());
        content = content.replace("\\r\\n", System.lineSeparator())
                .replace("\\n", System.lineSeparator());
        Files.writeString(file.toPath(), content);
        git.add().addFilepattern(".").call();
        log.info("File overwritten in path: {}", path);
        log.info("File content: {}", System.lineSeparator() + content);
    }

    private void checkoutBranch(String branchName, Git git, CredentialsProvider credentialsProvider) throws GitAPIException {
        if (git.branchList().call().stream().noneMatch(ref -> ref.getName().equals("refs/heads/" + branchName))) {
            git.branchCreate()
                    .setName(branchName)
                    .setStartPoint("origin/" + branchName)
                    .call();
        }
        git.checkout().setName(branchName).call();
        log.info("Checked out branch: {}", branchName);
    }

    private void pullFetch(Git git) {
        try {
            git.pull().setCredentialsProvider(credentialsProviderSource).call();
            git.fetch().setCredentialsProvider(credentialsProviderSource).call();
            log.info("Pulled and fetched successfully {}", git.getRepository().getDirectory());
        } catch (GitAPIException e) {
            log.warn(e.getMessage());
        }
    }

    private void cloneRepoSource() throws GitAPIException {
        File srcDir = new File(workingDirSource, "src");
        if (!srcDir.exists()) {
            try (var git = Git.cloneRepository()
                    .setURI(sourceGitPath)
                    .setCredentialsProvider(credentialsProviderSource)
                    .setDirectory(workingDirSource)
                    .call()) {
                log.info("Cloning repository from {}", sourceGitPath);
            } catch (JGitInternalException e) {
                log.warn(e.getMessage());
            }
            if (workingDirSource.exists()) {
                log.info("Repository cloned successfully from {}", sourceGitPath);
            }
        }
    }

    private void cloneRepoStrategy() throws GitAPIException {
        if (!workingDirStrategy.exists()) {
            try (var git = Git.cloneRepository()
                    .setURI(strategyGitPath)
                    .setCredentialsProvider(credentialsProviderStrategy)
                    .setDirectory(workingDirStrategy)
                    .call()) {
                if (workingDirStrategy.exists()) {
                    log.info("Repository cloned successfully from {}", strategyGitPath);
                }
            }
        }
    }
}
