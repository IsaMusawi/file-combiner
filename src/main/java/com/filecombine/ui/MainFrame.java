package com.filecombine.ui;

import com.filecombine.model.CheckBoxTreeNode;
import com.filecombine.model.CheckState;
import com.filecombine.model.FileNodeData;
import com.filecombine.service.CombineResult;
import com.filecombine.service.FileCombinerService;
import com.filecombine.service.FileScannerService;
import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

public class MainFrame extends JFrame {

    private final CheckBoxTreeNode rootNode;
    private final DefaultTreeModel treeModel;
    private final JTree fileTree;
    private final CombinedPreviewPane previewPane;
    private final JComboBox<String> jumpCombo;
    private final JLabel statusLabel;
    private final JLabel statsLabel;
    private final JCheckBox chkUseGitIgnore;
    private final JCheckBox chkWordWrap;
    private final JTextField searchField;

    private final FileScannerService scannerService = new FileScannerService();
    private final FileCombinerService combinerService = new FileCombinerService();
    private final List<Path> loadedRoots = new ArrayList<>();
    private boolean darkTheme = true;
    private int lastIgnoredCount = 0;

    public MainFrame() {
        super("File Combine Studio");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1240, 760);
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(null);

        FileNodeData rootData = new FileNodeData("Workspace", Path.of("."), null, true, CheckState.UNCHECKED);
        rootNode = new CheckBoxTreeNode(rootData);
        treeModel = new DefaultTreeModel(rootNode);

        fileTree = new JTree(treeModel);
        fileTree.setRootVisible(false);
        fileTree.setShowsRootHandles(true);
        fileTree.setCellRenderer(new CheckBoxTreeCellRenderer());
        fileTree.setRowHeight(28);
        fileTree.setBorder(new EmptyBorder(6, 6, 6, 6));
        setupTreeInteraction();

        previewPane = new CombinedPreviewPane(resolveMonoFont(13));

        jumpCombo = new JComboBox<>();
        jumpCombo.setPrototypeDisplayValue("src/main/java/example/FileName.java");
        jumpCombo.putClientProperty(FlatClientProperties.STYLE, "arc: 7; font: -1");
        jumpCombo.addActionListener(e -> {
            int idx = jumpCombo.getSelectedIndex();
            if (idx >= 0 && idx < previewPane.getSections().size()) {
                previewPane.jumpToOffset(previewPane.getSections().get(idx).startOffset());
            }
        });

        chkUseGitIgnore = new JCheckBox("Respect .gitignore", true);
        chkUseGitIgnore.putClientProperty(FlatClientProperties.STYLE, "font: -1");
        chkUseGitIgnore.setToolTipText("Otomatis abaikan file/folder sesuai aturan .gitignore");
        chkUseGitIgnore.addActionListener(e -> reloadExistingFolders());

        chkWordWrap = new JCheckBox("Word Wrap", false);
        chkWordWrap.putClientProperty(FlatClientProperties.STYLE, "font: -1");
        chkWordWrap.addActionListener(e -> previewPane.setWordWrap(chkWordWrap.isSelected()));

        searchField = new JTextField();
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari & sorot nama file...");
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        searchField.putClientProperty(FlatClientProperties.STYLE, "arc: 999; margin: 3,10,3,10");
        setupSearchFilter();

        statusLabel = new JLabel("Siap. Tambahkan folder atau file untuk memulai.");
        statsLabel = new JLabel("0 file dipilih • 0.0 KB");

        initLayout();
    }

    private Font resolveMonoFont(int size) {
        String[] candidates = {"JetBrains Mono", "Cascadia Code", "Fira Code", "Consolas", Font.MONOSPACED};
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        String[] available = ge.getAvailableFontFamilyNames();
        for (String c : candidates) {
            for (String a : available) {
                if (a.equalsIgnoreCase(c)) {
                    return new Font(a, Font.PLAIN, size);
                }
            }
        }
        return new Font(Font.MONOSPACED, Font.PLAIN, size);
    }

    private void initLayout() {
        JPanel rootPanel = new JPanel(new BorderLayout(0, 0));
        rootPanel.add(createHeaderToolbar(), BorderLayout.NORTH);

        Color cardBorderColor = UIManager.getColor("Component.borderColor");

        // Helper border: garis tipis di luar + padding lega di dalam
        var cardBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(cardBorderColor, 1, false),
                new EmptyBorder(14, 16, 14, 16)
        );

        // ============================================================
        // Panel Kiri: File Explorer Card
        // ============================================================
        JPanel treeCard = new JPanel(new BorderLayout(0, 12));
        treeCard.setBorder(cardBorder);
        treeCard.putClientProperty(FlatClientProperties.STYLE,
                "background: darken($Panel.background, 2%)");

        JPanel treeHeader = new JPanel(new BorderLayout(0, 10));
        treeHeader.setOpaque(false);

        JPanel treeTopRow = new JPanel(new BorderLayout(8, 0));
        treeTopRow.setOpaque(false);

        JLabel treeTitle = new JLabel("File Explorer");
        treeTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +2");

        JPanel treeActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        treeActions.setOpaque(false);
        JButton btnTreeExpand = createSmallButton("Expand", "Buka folder terpilih");
        btnTreeExpand.addActionListener(e -> expandSelectedOrAll(true));
        JButton btnTreeCollapse = createSmallButton("Collapse", "Tutup folder terpilih");
        btnTreeCollapse.addActionListener(e -> expandSelectedOrAll(false));
        treeActions.add(btnTreeExpand);
        treeActions.add(btnTreeCollapse);

        treeTopRow.add(treeTitle, BorderLayout.WEST);
        treeTopRow.add(treeActions, BorderLayout.EAST);

        JPanel treeFilterRow = new JPanel(new BorderLayout(0, 8));
        treeFilterRow.setOpaque(false);
        searchField.putClientProperty(FlatClientProperties.STYLE, "arc: 8; margin: 5,10,5,10");
        treeFilterRow.add(searchField, BorderLayout.NORTH);
        treeFilterRow.add(chkUseGitIgnore, BorderLayout.SOUTH);

        treeHeader.add(treeTopRow, BorderLayout.NORTH);
        treeHeader.add(treeFilterRow, BorderLayout.SOUTH);

        JScrollPane treeScroll = new JScrollPane(fileTree);
        treeScroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(cardBorderColor, 1, false),
                new EmptyBorder(4, 2, 4, 2)
        ));

        treeCard.add(treeHeader, BorderLayout.NORTH);
        treeCard.add(treeScroll, BorderLayout.CENTER);

        // ============================================================
        // Panel Kanan: Preview Output Gabungan Card
        // ============================================================
        JPanel previewCard = new JPanel(new BorderLayout(0, 12));
        previewCard.setBorder(cardBorder);
        previewCard.putClientProperty(FlatClientProperties.STYLE,
                "background: darken($Panel.background, 2%)");

        JPanel previewHeader = new JPanel(new BorderLayout(12, 0));
        previewHeader.setOpaque(false);

        JLabel previewTitle = new JLabel("Preview Output Gabungan");
        previewTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +2");

        JPanel previewActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        previewActions.setOpaque(false);

        JLabel jumpLabel = new JLabel("Jump:");
        jumpLabel.putClientProperty(FlatClientProperties.STYLE, "font: -1; foreground: $Label.disabledForeground");

        jumpCombo.setPreferredSize(new Dimension(200, 28));
        jumpCombo.putClientProperty(FlatClientProperties.STYLE, "arc: 8; font: -1");

        JButton btnCopy = createSmallButton("Copy", "Salin seluruh output ke clipboard");
        btnCopy.addActionListener(e -> copyPreviewToClipboard(btnCopy));

        previewActions.add(jumpLabel);
        previewActions.add(jumpCombo);
        previewActions.add(Box.createHorizontalStrut(4));
        previewActions.add(chkWordWrap);
        previewActions.add(Box.createHorizontalStrut(4));
        previewActions.add(btnCopy);

        previewHeader.add(previewTitle, BorderLayout.WEST);
        previewHeader.add(previewActions, BorderLayout.EAST);

        previewPane.setBorder(BorderFactory.createLineBorder(cardBorderColor, 1, false));

        previewCard.add(previewHeader, BorderLayout.NORTH);
        previewCard.add(previewPane, BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, treeCard, previewCard);
        splitPane.setDividerLocation(360);
        splitPane.setResizeWeight(0.30);
        splitPane.setDividerSize(12);
        splitPane.setBorder(new EmptyBorder(12, 12, 12, 12));

        rootPanel.add(splitPane, BorderLayout.CENTER);
        rootPanel.add(createStatusBar(), BorderLayout.SOUTH);

        setContentPane(rootPanel);
    }

    private JPanel createHeaderToolbar() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor("Component.borderColor")),
                new EmptyBorder(10, 16, 10, 16)
        ));

        JPanel leftGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JLabel appTitle = new JLabel("File Combine");
        appTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +3");
        JLabel appBadge = new JLabel("Studio");
        appBadge.putClientProperty(FlatClientProperties.STYLE,
                "font: bold -1; foreground: #60A5FA; background: fade(#2563EB, 20%); border: 2,6,2,6");
        appBadge.setOpaque(true);

        JButton btnAddFolder = createActionButton("+ Add Folder", "arc: 8");
        btnAddFolder.addActionListener(e -> addFolderOrFiles(JFileChooser.DIRECTORIES_ONLY));

        JButton btnAddFile = createActionButton("+ Add File", "arc: 8");
        btnAddFile.addActionListener(e -> addFolderOrFiles(JFileChooser.FILES_ONLY));

        JButton btnReset = createActionButton("Reset", "arc: 8");
        btnReset.addActionListener(e -> resetAll());

        JButton btnExpandAll = createActionButton("Expand All", "arc: 8");
        btnExpandAll.addActionListener(e -> setAllExpanded(true));

        JButton btnCollapseAll = createActionButton("Collapse All", "arc: 8");
        btnCollapseAll.addActionListener(e -> setAllExpanded(false));

        leftGroup.add(appTitle);
        leftGroup.add(appBadge);
        leftGroup.add(Box.createHorizontalStrut(10));
        leftGroup.add(btnAddFolder);
        leftGroup.add(btnAddFile);
        leftGroup.add(btnReset);
        leftGroup.add(Box.createHorizontalStrut(4));
        leftGroup.add(btnExpandAll);
        leftGroup.add(btnCollapseAll);

        JPanel rightGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

        JButton btnGenerate = new JButton("Generate Output");
        btnGenerate.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_ROUND_RECT);
        btnGenerate.putClientProperty(FlatClientProperties.STYLE,
                "background: #2563EB; hoverBackground: #1D4ED8; foreground: #FFFFFF; font: bold; borderWidth: 0; focusWidth: 0; margin: 6,16,6,16");
        btnGenerate.addActionListener(e -> generatePreview());

        JButton btnSave = createActionButton("Save...", "arc: 8; font: bold");
        btnSave.addActionListener(e -> savePreview());

        JButton btnTheme = createActionButton(darkTheme ? "Light Mode" : "Dark Mode", "arc: 8");
        btnTheme.addActionListener(e -> toggleTheme(btnTheme));

        rightGroup.add(btnGenerate);
        rightGroup.add(btnSave);
        rightGroup.add(Box.createHorizontalStrut(4));
        rightGroup.add(btnTheme);

        header.add(leftGroup, BorderLayout.WEST);
        header.add(rightGroup, BorderLayout.EAST);
        return header;
    }

    private JPanel createStatusBar() {
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UIManager.getColor("Component.borderColor")),
                new EmptyBorder(6, 16, 6, 16)
        ));
        statusLabel.putClientProperty(FlatClientProperties.STYLE, "font: -1");
        statsLabel.putClientProperty(FlatClientProperties.STYLE, "font: bold -1; foreground: #60A5FA");
        statusBar.add(statusLabel, BorderLayout.WEST);
        statusBar.add(statsLabel, BorderLayout.EAST);
        return statusBar;
    }

    private JButton createSmallButton(String text, String tooltip) {
        JButton btn = new JButton(text);
        btn.setToolTipText(tooltip);
        btn.putClientProperty(FlatClientProperties.STYLE, "arc: 7; font: -1; margin: 3,10,3,10");
        return btn;
    }

    private JButton createActionButton(String text, String style) {
        JButton btn = new JButton(text);
        btn.putClientProperty(FlatClientProperties.STYLE, style + "; margin: 5,12,5,12");
        return btn;
    }

    private void setupSearchFilter() {
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            private void findAndSelect() {
                String query = searchField.getText().trim().toLowerCase();
                if (query.isEmpty()) {
                    fileTree.clearSelection();
                    return;
                }
                TreePath match = findFirstMatchingPath(new TreePath(rootNode), query);
                if (match != null) {
                    fileTree.setSelectionPath(match);
                    fileTree.scrollPathToVisible(match);
                }
            }

            @Override public void insertUpdate(DocumentEvent e) { findAndSelect(); }
            @Override public void removeUpdate(DocumentEvent e) { findAndSelect(); }
            @Override public void changedUpdate(DocumentEvent e) { findAndSelect(); }
        });
    }

    private TreePath findFirstMatchingPath(TreePath parent, String query) {
        TreeNode node = (TreeNode) parent.getLastPathComponent();
        if (node instanceof CheckBoxTreeNode cb && parent.getPathCount() > 1) {
            if (cb.getData().getDisplayName().toLowerCase().contains(query)) {
                return parent;
            }
        }
        Enumeration<? extends TreeNode> children = node.children();
        while (children.hasMoreElements()) {
            TreePath result = findFirstMatchingPath(parent.pathByAddingChild(children.nextElement()), query);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    private void setupTreeInteraction() {
        JPopupMenu contextMenu = new JPopupMenu();
        JMenuItem miExpand = new JMenuItem("Expand Subtree");
        miExpand.addActionListener(e -> expandSelectedOrAll(true));
        JMenuItem miCollapse = new JMenuItem("Collapse Subtree");
        miCollapse.addActionListener(e -> expandSelectedOrAll(false));
        contextMenu.add(miExpand);
        contextMenu.add(miCollapse);

        fileTree.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    TreePath path = fileTree.getPathForLocation(e.getX(), e.getY());
                    if (path != null) {
                        fileTree.setSelectionPath(path);
                        contextMenu.show(fileTree, e.getX(), e.getY());
                    }
                    return;
                }
                handleCheckBoxClick(e);
            }
        });
    }

    private void handleCheckBoxClick(MouseEvent e) {
        TreePath path = fileTree.getPathForLocation(e.getX(), e.getY());
        if (path == null) {
            return;
        }
        Rectangle rowBounds = fileTree.getPathBounds(path);
        if (rowBounds == null) {
            return;
        }
        int relativeX = e.getX() - rowBounds.x;
        if (relativeX >= 0 && relativeX <= 28) {
            CheckBoxTreeNode node = (CheckBoxTreeNode) path.getLastPathComponent();
            CheckState nextState = (node.getCheckState() == CheckState.CHECKED)
                    ? CheckState.UNCHECKED
                    : CheckState.CHECKED;
            node.setCheckStateWithPropagation(nextState);
            fileTree.repaint();
            updateStatsLabel();
        }
    }

    private void addFolderOrFiles(int selectionMode) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(selectionMode);
        chooser.setMultiSelectionEnabled(true);
        chooser.setDialogTitle(selectionMode == JFileChooser.DIRECTORIES_ONLY ? "Pilih Folder" : "Pilih File");

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File[] selected = chooser.getSelectedFiles();
        if (selected == null || selected.length == 0) {
            return;
        }

        List<Path> paths = new ArrayList<>();
        for (File f : selected) {
            Path p = f.toPath().toAbsolutePath().normalize();
            loadedRoots.add(p);
            paths.add(p);
        }
        scanPathsAsync(paths, false);
    }

    private void reloadExistingFolders() {
        if (!loadedRoots.isEmpty()) {
            scanPathsAsync(new ArrayList<>(loadedRoots), true);
        }
    }

    private void scanPathsAsync(List<Path> paths, boolean clearBefore) {
        boolean useGitIgnore = chkUseGitIgnore.isSelected();
        statusLabel.setText("Memindai " + paths.size() + " item" + (useGitIgnore ? " (filter .gitignore aktif)..." : "..."));

        new SwingWorker<Void, FileScannerService.ScanResult>() {
            @Override
            protected Void doInBackground() {
                for (Path p : paths) {
                    try {
                        publish(scannerService.scanPath(p, true, useGitIgnore));
                    } catch (IOException ex) {
                        SwingUtilities.invokeLater(() -> statusLabel.setText(
                                "Gagal memindai: " + p.getFileName() + " (" + ex.getMessage() + ")"));
                    }
                }
                return null;
            }

            @Override
            protected void process(List<FileScannerService.ScanResult> chunks) {
                if (clearBefore) {
                    rootNode.removeAllChildren();
                    lastIgnoredCount = 0;
                }
                for (FileScannerService.ScanResult res : chunks) {
                    rootNode.add(res.rootNode());
                    lastIgnoredCount += res.ignoredCount();
                }
                treeModel.reload();
                setAllExpanded(true);
            }

            @Override
            protected void done() {
                updateStatsLabel();
                String ignoreNote = useGitIgnore ? (" • " + lastIgnoredCount + " item diabaikan .gitignore") : "";
                statusLabel.setText("Pemindaian selesai" + ignoreNote + ". Klik Generate Output untuk menggabungkan.");
            }
        }.execute();
    }

    private void resetAll() {
        loadedRoots.clear();
        lastIgnoredCount = 0;
        rootNode.removeAllChildren();
        treeModel.reload();
        previewPane.clear();
        jumpCombo.removeAllItems();
        searchField.setText("");
        updateStatsLabel();
        statusLabel.setText("Workspace dan preview telah dibersihkan.");
    }

    private void updateStatsLabel() {
        long[] stats = new long[2]; // [0]=count, [1]=bytes
        collectCheckedStats(rootNode, stats);
        String sizeText = stats[1] < 1024 * 1024
                ? String.format("%.1f KB", stats[1] / 1024.0)
                : String.format("%.2f MB", stats[1] / (1024.0 * 1024.0));
        statsLabel.setText(stats[0] + " file dipilih • " + sizeText);
    }

    private void collectCheckedStats(CheckBoxTreeNode node, long[] stats) {
        FileNodeData data = node.getData();
        if (!data.isDirectory() && data.getCheckState() == CheckState.CHECKED) {
            stats[0]++;
            try {
                stats[1] += Files.size(data.getFullPath());
            } catch (IOException ignored) {
            }
        }
        Enumeration<TreeNode> children = node.children();
        while (children.hasMoreElements()) {
            collectCheckedStats((CheckBoxTreeNode) children.nextElement(), stats);
        }
    }

    private void setAllExpanded(boolean expand) {
        expandNodeRecursive(new TreePath(rootNode), expand);
    }

    private void expandSelectedOrAll(boolean expand) {
        TreePath selected = fileTree.getSelectionPath();
        expandNodeRecursive(selected == null ? new TreePath(rootNode) : selected, expand);
    }

    private void expandNodeRecursive(TreePath parent, boolean expand) {
        TreeNode node = (TreeNode) parent.getLastPathComponent();
        Enumeration<? extends TreeNode> children = node.children();
        while (children.hasMoreElements()) {
            TreeNode child = children.nextElement();
            TreePath path = parent.pathByAddingChild(child);
            if (!child.isLeaf()) {
                expandNodeRecursive(path, expand);
            }
        }
        if (expand) {
            fileTree.expandPath(parent);
        } else if (parent.getPathCount() > 1) {
            fileTree.collapsePath(parent);
        }
    }

    private void generatePreview() {
        statusLabel.setText("Menggabungkan file yang dicentang...");
        new SwingWorker<CombineResult, Void>() {
            @Override
            protected CombineResult doInBackground() {
                return combinerService.combineCheckedFiles(rootNode);
            }

            @Override
            protected void done() {
                try {
                    CombineResult result = get();
                    SwingUtilities.invokeLater(() -> {
                        previewPane.setCombinedContent(result.content());
                        jumpCombo.removeAllItems();
                        for (CombinedPreviewPane.FileSection sec : previewPane.getSections()) {
                            jumpCombo.addItem(sec.path());
                        }
                        statusLabel.setText(String.format(
                                "Selesai: %d file teks digabung, %d dilewati/biner/error.",
                                result.processedCount(), result.binaryOrSkippedCount()));
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> statusLabel.setText(
                            "Gagal menggabungkan file: " + ex.getMessage()));
                }
            }
        }.execute();
    }

    private void copyPreviewToClipboard(JButton btnCopy) {
        String content = previewPane.getText();
        if (content.isEmpty()) {
            statusLabel.setText("Preview masih kosong, tidak ada yang disalin.");
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(content), null);
        statusLabel.setText("Output gabungan berhasil disalin ke clipboard.");
        btnCopy.setText("Copied ✓");
        Timer timer = new Timer(1500, e -> btnCopy.setText("Copy"));
        timer.setRepeats(false);
        timer.start();
    }

    private void savePreview() {
        String content = previewPane.getText();
        if (content.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Preview masih kosong. Klik Generate Output terlebih dahulu.",
                    "Informasi", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Hasil Gabungan");
        chooser.setSelectedFile(new File("combined_output.txt"));
        chooser.setFileFilter(new FileNameExtensionFilter("Text / Markdown (*.txt, *.md)", "txt", "md"));

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File target = chooser.getSelectedFile();
        String name = target.getName().toLowerCase();
        if (!name.endsWith(".txt") && !name.endsWith(".md")) {
            target = new File(target.getAbsolutePath() + ".txt");
        }

        try {
            Files.writeString(target.toPath(), content, StandardCharsets.UTF_8);
            statusLabel.setText("Berhasil disimpan ke: " + FileNodeData.normalizeSeparators(target.getAbsolutePath()));
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Gagal menyimpan file: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void toggleTheme(JButton btnTheme) {
        try {
            darkTheme = !darkTheme;
            if (darkTheme) {
                UIManager.setLookAndFeel(new FlatDarkLaf());
                btnTheme.setText("Light Mode");
            } else {
                UIManager.setLookAndFeel(new FlatLightLaf());
                btnTheme.setText("Dark Mode");
            }
            FlatLaf.updateUI();
            previewPane.applyTheme(darkTheme);
        } catch (UnsupportedLookAndFeelException ex) {
            statusLabel.setText("Gagal mengganti tema: " + ex.getMessage());
        }
    }
}