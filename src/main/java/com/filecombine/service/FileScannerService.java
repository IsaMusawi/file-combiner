package com.filecombine.service;

import com.filecombine.model.CheckBoxTreeNode;
import com.filecombine.model.CheckState;
import com.filecombine.model.FileNodeData;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class FileScannerService {

    public record ScanResult(CheckBoxTreeNode rootNode, int ignoredCount) {}

    public ScanResult scanPath(Path path, boolean checkByDefault, boolean useGitIgnore) throws IOException {
        Path normalized = path.toAbsolutePath().normalize();
        boolean isDir = Files.isDirectory(normalized);
        String label = normalized.getFileName() != null ? normalized.getFileName().toString() : normalized.toString();
        Path baseRoot = isDir ? normalized.getParent() : null;

        FileNodeData rootData = new FileNodeData(
                label,
                normalized,
                baseRoot,
                isDir,
                checkByDefault ? CheckState.CHECKED : CheckState.UNCHECKED
        );
        CheckBoxTreeNode rootNode = new CheckBoxTreeNode(rootData);
        AtomicInteger ignoredCounter = new AtomicInteger(0);

        if (isDir) {
            GitIgnoreMatcher matcher = useGitIgnore ? new GitIgnoreMatcher(normalized) : null;
            scanDirectoryRecursive(normalized, baseRoot != null ? baseRoot : normalized,
                    rootNode, checkByDefault, matcher, ignoredCounter);
        }
        return new ScanResult(rootNode, ignoredCounter.get());
    }

    private void scanDirectoryRecursive(Path dir, Path baseRoot, CheckBoxTreeNode parentNode,
                                        boolean checkByDefault, GitIgnoreMatcher matcher,
                                        AtomicInteger ignoredCounter) throws IOException {
        List<Path> entries = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path entry : stream) {
                entries.add(entry);
            }
        }

        entries.sort(Comparator
                .comparing((Path p) -> !Files.isDirectory(p))
                .thenComparing(p -> p.getFileName().toString().toLowerCase()));

        for (Path entry : entries) {
            boolean isDir = Files.isDirectory(entry);
            if (matcher != null && matcher.isIgnored(entry, isDir)) {
                ignoredCounter.incrementAndGet();
                continue;
            }

            String name = entry.getFileName() != null ? entry.getFileName().toString() : entry.toString();
            FileNodeData data = new FileNodeData(
                    name,
                    entry,
                    baseRoot,
                    isDir,
                    checkByDefault ? CheckState.CHECKED : CheckState.UNCHECKED
            );
            CheckBoxTreeNode node = new CheckBoxTreeNode(data);
            parentNode.add(node);

            if (isDir) {
                try {
                    scanDirectoryRecursive(entry, baseRoot, node, checkByDefault, matcher, ignoredCounter);
                } catch (IOException ignored) {
                    // Folder tidak dapat dibaca; lewati dengan aman
                }
            }
        }
    }
}