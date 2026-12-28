package com.filecombine.service;

import com.filecombine.model.CheckBoxTreeNode;
import com.filecombine.model.CheckState;
import com.filecombine.model.FileNodeData;

import javax.swing.tree.TreeNode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

public class FileCombinerService {

    private static final int BINARY_SNIFF_BYTES = 4096;

    public CombineResult combineCheckedFiles(CheckBoxTreeNode rootNode) {
        List<FileNodeData> checkedFiles = new ArrayList<>();
        collectCheckedFiles(rootNode, checkedFiles);

        StringBuilder sb = new StringBuilder();
        int processed = 0;
        int skipped = 0;

        for (int i = 0; i < checkedFiles.size(); i++) {
            FileNodeData fileData = checkedFiles.get(i);
            Path path = fileData.getFullPath();

            sb.append('#').append(fileData.getNormalizedPath()).append('\n');

            if (!Files.exists(path) || !Files.isReadable(path)) {
                sb.append("[ERROR: File tidak ditemukan atau tidak dapat dibaca]\n");
                skipped++;
            } else if (isBinaryFile(path)) {
                sb.append("[SKIPPED: File biner terdeteksi]\n");
                skipped++;
            } else {
                try {
                    String content = Files.readString(path, StandardCharsets.UTF_8);
                    sb.append(content);
                    if (!content.isEmpty() && !content.endsWith("\n")) {
                        sb.append('\n');
                    }
                    processed++;
                } catch (IOException e) {
                    sb.append("[ERROR: Gagal membaca file sebagai UTF-8 - ").append(e.getMessage()).append("]\n");
                    skipped++;
                }
            }

            // Jangan tambahkan separator "---" di akhir file terakhir
            if (i < checkedFiles.size() - 1) {
                sb.append("---\n");
            }
        }

        return new CombineResult(sb.toString(), processed, skipped);
    }

    private void collectCheckedFiles(CheckBoxTreeNode node, List<FileNodeData> result) {
        FileNodeData data = node.getData();
        if (!data.isDirectory() && data.getCheckState() == CheckState.CHECKED) {
            result.add(data);
        }
        Enumeration<TreeNode> children = node.children();
        while (children.hasMoreElements()) {
            collectCheckedFiles((CheckBoxTreeNode) children.nextElement(), result);
        }
    }

    private boolean isBinaryFile(Path path) {
        byte[] buffer = new byte[BINARY_SNIFF_BYTES];
        try (InputStream in = Files.newInputStream(path)) {
            int bytesRead = in.read(buffer);
            if (bytesRead <= 0) {
                return false;
            }
            for (int i = 0; i < bytesRead; i++) {
                if (buffer[i] == 0x00) {
                    return true;
                }
            }
            return false;
        } catch (IOException e) {
            return true;
        }
    }
}