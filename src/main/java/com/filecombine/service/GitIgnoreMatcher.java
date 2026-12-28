package com.filecombine.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class GitIgnoreMatcher {

    private record Rule(Pattern pattern, boolean negated, boolean directoryOnly) {}

    private final Path rootDir;
    private final List<Rule> rules = new ArrayList<>();

    public GitIgnoreMatcher(Path rootDir) {
        this.rootDir = rootDir.toAbsolutePath().normalize();
        loadDefaultRules();
        loadGitIgnoreFile(this.rootDir.resolve(".gitignore"));
    }

    private void loadDefaultRules() {
        // Selalu abaikan folder metadata .git jika respect .gitignore aktif
        rules.add(new Rule(compileGlob(".git", true, true), false, true));
    }

    private void loadGitIgnoreFile(Path gitIgnorePath) {
        if (!Files.exists(gitIgnorePath) || !Files.isReadable(gitIgnorePath)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(gitIgnorePath, StandardCharsets.UTF_8);
            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                boolean negated = false;
                if (line.startsWith("!")) {
                    negated = true;
                    line = line.substring(1).trim();
                }
                if (line.isEmpty()) {
                    continue;
                }
                boolean dirOnly = line.endsWith("/");
                if (dirOnly) {
                    line = line.substring(0, line.length() - 1);
                }
                boolean anchored = line.startsWith("/");
                if (anchored) {
                    line = line.substring(1);
                }
                Pattern pattern = compileGlob(line, anchored, dirOnly);
                rules.add(new Rule(pattern, negated, dirOnly));
            }
        } catch (IOException ignored) {
            // Jika .gitignore gagal dibaca, abaikan dengan aman
        }
    }

    public boolean isIgnored(Path path, boolean isDirectory) {
        Path normalized = path.toAbsolutePath().normalize();
        if (!normalized.startsWith(rootDir)) {
            return false;
        }
        String relPath = rootDir.relativize(normalized).toString().replace('\\', '/');
        if (relPath.isEmpty()) {
            return false;
        }

        boolean ignored = false;
        for (Rule rule : rules) {
            if (rule.directoryOnly && !isDirectory) {
                continue;
            }
            if (rule.pattern.matcher(relPath).matches()) {
                ignored = !rule.negated;
            }
        }
        return ignored;
    }

    private Pattern compileGlob(String glob, boolean anchored, boolean dirOnly) {
        StringBuilder regex = new StringBuilder();
        if (anchored || glob.contains("/")) {
            regex.append("^");
        } else {
            regex.append("(^|.*/)");
        }

        int i = 0;
        while (i < glob.length()) {
            char c = glob.charAt(i);
            if (c == '*') {
                if (i + 1 < glob.length() && glob.charAt(i + 1) == '*') {
                    regex.append(".*");
                    i += 2;
                    if (i < glob.length() && glob.charAt(i) == '/') {
                        regex.append("(/|$)");
                        i++;
                    }
                    continue;
                } else {
                    regex.append("[^/]*");
                }
            } else if (c == '?') {
                regex.append("[^/]");
            } else if (".+^${}()|[]\\".indexOf(c) != -1) {
                regex.append('\\').append(c);
            } else {
                regex.append(c);
            }
            i++;
        }

        if (dirOnly) {
            regex.append("(/.*)?$");
        } else {
            regex.append("(/.*)?$");
        }

        return Pattern.compile(regex.toString());
    }
}