package com.filecombine.ui;

import com.filecombine.model.CheckBoxTreeNode;
import com.filecombine.model.CheckState;
import com.filecombine.model.FileNodeData;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.tree.TreeCellRenderer;
import java.awt.*;

public class CheckBoxTreeCellRenderer extends JPanel implements TreeCellRenderer {

    private final JCheckBox checkBox = new JCheckBox();
    private final JLabel label = new JLabel();

    public CheckBoxTreeCellRenderer() {
        setLayout(new BorderLayout(6, 0));
        setBorder(new EmptyBorder(2, 4, 2, 8));
        setOpaque(false);

        checkBox.setOpaque(false);
        checkBox.setFocusPainted(false);

        label.setIconTextGap(6);
        add(checkBox, BorderLayout.WEST);
        add(label, BorderLayout.CENTER);
    }

    @Override
    public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected,
                                                  boolean expanded, boolean leaf, int row, boolean hasFocus) {
        if (value instanceof CheckBoxTreeNode node) {
            FileNodeData data = node.getData();
            String name = data.getDisplayName();
            label.setText(name);
            label.setFont(tree.getFont().deriveFont(data.isDirectory() ? Font.BOLD : Font.PLAIN));
            label.setIcon(new FileTypeIcon(name, data.isDirectory(), expanded));

            CheckState state = data.getCheckState();
            if (state == CheckState.INDETERMINATE) {
                checkBox.setSelected(true);
                checkBox.putClientProperty("JButton.selectedState", "indeterminate");
            } else {
                checkBox.putClientProperty("JButton.selectedState", null);
                checkBox.setSelected(state == CheckState.CHECKED);
            }

            if (selected) {
                label.setForeground(UIManager.getColor("Tree.selectionForeground"));
            } else {
                label.setForeground(UIManager.getColor("Tree.textForeground"));
            }
        }
        return this;
    }

    /**
     * Ikon vektor minimalis HiDPI-friendly berdasarkan ekstensi file/folder.
     */
    private static class FileTypeIcon implements Icon {
        private final String name;
        private final boolean isDir;
        private final boolean expanded;

        FileTypeIcon(String name, boolean isDir, boolean expanded) {
            this.name = name.toLowerCase();
            this.isDir = isDir;
            this.expanded = expanded;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (isDir) {
                g2.setColor(expanded ? new Color(0x60A5FA) : new Color(0x3B82F6));
                g2.fillRoundRect(x, y + 3, 7, 3, 2, 2);
                g2.fillRoundRect(x, y + 5, 14, 9, 3, 3);
            } else {
                Color accent = resolveColor(name);
                g2.setColor(accent);
                g2.fillRoundRect(x + 2, y + 2, 10, 12, 2, 2);
                g2.setColor(new Color(255, 255, 255, 180));
                g2.fillRect(x + 4, y + 5, 6, 1);
                g2.fillRect(x + 4, y + 8, 6, 1);
                g2.fillRect(x + 4, y + 11, 4, 1);
            }
            g2.dispose();
        }

        private Color resolveColor(String fileName) {
            if (fileName.endsWith(".java")) return new Color(0xF97316);
            if (fileName.endsWith(".xml") || fileName.endsWith(".html")) return new Color(0xEAB308);
            if (fileName.endsWith(".md") || fileName.endsWith(".txt")) return new Color(0x38BDF8);
            if (fileName.endsWith(".bat") || fileName.endsWith(".sh") || fileName.endsWith(".cmd")) return new Color(0x22C55E);
            if (fileName.endsWith(".json") || fileName.endsWith(".yml") || fileName.endsWith(".yaml")) return new Color(0xA855F7);
            if (fileName.endsWith(".gitignore")) return new Color(0xEF4444);
            return new Color(0x94A3B8);
        }

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }
    }
}