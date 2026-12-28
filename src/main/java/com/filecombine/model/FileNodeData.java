
package com.filecombine.model;

import java.nio.file.Path;

public class FileNodeData {
    private final String displayName;
    private final Path fullPath;
    private final String normalizedPath;
    private final boolean directory;
    private CheckState checkState;

    public FileNodeData(String displayName, Path fullPath, Path baseRoot, boolean directory, CheckState checkState) {
        this.displayName = displayName;
        this.fullPath = fullPath.toAbsolutePath().normalize();
        this.directory = directory;
        this.checkState = checkState;

        if (baseRoot != null) {
            Path rel = baseRoot.toAbsolutePath().normalize().relativize(this.fullPath);
            this.normalizedPath = normalizeSeparators(rel.toString());
        } else {
            this.normalizedPath = normalizeSeparators(this.fullPath.toString());
        }
    }

    public static String normalizeSeparators(String path) {
        return path.replace('\\', '/');
    }

    public String getDisplayName() {
        return displayName;
    }

    public Path getFullPath() {
        return fullPath;
    }

    public String getNormalizedPath() {
        return normalizedPath;
    }

    public boolean isDirectory() {
        return directory;
    }

    public CheckState getCheckState() {
        return checkState;
    }

    public void setCheckState(CheckState checkState) {
        this.checkState = checkState;
    }

    @Override
    public String toString() {
        return displayName;
    }
}