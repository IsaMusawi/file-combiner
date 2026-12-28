package com.filecombine.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CombinedPreviewPane extends JScrollPane {

    public record FileSection(String path, int startOffset) {}

    private static final Pattern KEYWORDS = Pattern.compile(
            "\\b(public|private|protected|class|interface|record|enum|extends|implements|static|final|void|return|" +
            "if|else|for|while|do|switch|case|default|try|catch|finally|throw|throws|new|import|package|" +
            "boolean|int|long|double|float|char|byte|short|var|null|true|false|this|super|const|let|function)\\b"
    );
    private static final Pattern STRINGS = Pattern.compile("\"(\\\\.|[^\"\\\\])*\"");
    private static final Pattern LINE_COMMENTS = Pattern.compile("//.*$");

    private final JTextPane textPane;
    private final LineNumberGutter gutter;
    private final List<FileSection> sections = new ArrayList<>();
    private boolean darkTheme = true;

    public CombinedPreviewPane(Font monoFont) {
        textPane = new JTextPane();
        textPane.setEditable(false);
        textPane.setFont(monoFont);
        textPane.setBorder(new EmptyBorder(12, 14, 12, 14));

        gutter = new LineNumberGutter(textPane, monoFont);

        setViewportView(textPane);
        setRowHeaderView(gutter);
        setBorder(null);
        applyTheme(true);
    }

    public void setWordWrap(boolean wrap) {
        // JTextPane dengan wrapper viewport untuk mematikan/mengaktifkan wrap
        if (wrap) {
            setHorizontalScrollBarPolicy(HORIZONTAL_SCROLLBAR_NEVER);
        } else {
            setHorizontalScrollBarPolicy(HORIZONTAL_SCROLLBAR_AS_NEEDED);
        }
        revalidate();
        repaint();
    }

    public String getText() {
        return textPane.getText();
    }

    public List<FileSection> getSections() {
        return sections;
    }

    public void jumpToOffset(int offset) {
        try {
            textPane.setCaretPosition(Math.min(offset, textPane.getDocument().getLength()));
            Rectangle rect = textPane.modelToView2D(offset).getBounds();
            if (rect != null) {
                rect.height = getViewport().getExtentSize().height;
                textPane.scrollRectToVisible(rect);
            }
        } catch (BadLocationException ignored) {
        }
    }

    public void applyTheme(boolean dark) {
        this.darkTheme = dark;
        if (dark) {
            textPane.setBackground(new Color(0x181A20));
            textPane.setForeground(new Color(0xE2E8F0));
            textPane.setCaretColor(new Color(0x60A5FA));
        } else {
            textPane.setBackground(new Color(0xFFFFFF));
            textPane.setForeground(new Color(0x1E293B));
            textPane.setCaretColor(new Color(0x2563EB));
        }
        gutter.applyTheme(dark);
        // Re-render highlighting dengan warna tema terbaru jika sudah ada isi
        String current = textPane.getText();
        if (!current.isEmpty()) {
            setCombinedContent(current);
        }
    }

    public void clear() {
        sections.clear();
        textPane.setText("");
        gutter.repaint();
    }

    public void setCombinedContent(String content) {
        sections.clear();
        StyledDocument doc = new DefaultStyledDocument();

        Style defaultStyle = doc.addStyle("default", null);
        StyleConstants.setForeground(defaultStyle, darkTheme ? new Color(0xE2E8F0) : new Color(0x1E293B));

        Style headerStyle = doc.addStyle("header", null);
        StyleConstants.setForeground(headerStyle, darkTheme ? new Color(0x60A5FA) : new Color(0x1D4ED8));
        StyleConstants.setBackground(headerStyle, darkTheme ? new Color(0x1E293B) : new Color(0xEFF6FF));
        StyleConstants.setBold(headerStyle, true);

        Style sepStyle = doc.addStyle("sep", null);
        StyleConstants.setForeground(sepStyle, darkTheme ? new Color(0x475569) : new Color(0x94A3B8));
        StyleConstants.setBold(sepStyle, true);

        Style errorStyle = doc.addStyle("error", null);
        StyleConstants.setForeground(errorStyle, darkTheme ? new Color(0xF87171) : new Color(0xDC2626));
        StyleConstants.setItalic(errorStyle, true);

        Style skippedStyle = doc.addStyle("skipped", null);
        StyleConstants.setForeground(skippedStyle, darkTheme ? new Color(0xFBBF24) : new Color(0xD97706));
        StyleConstants.setItalic(skippedStyle, true);

        Style keywordStyle = doc.addStyle("keyword", null);
        StyleConstants.setForeground(keywordStyle, darkTheme ? new Color(0xC084FC) : new Color(0x7C3AED));

        Style stringStyle = doc.addStyle("string", null);
        StyleConstants.setForeground(stringStyle, darkTheme ? new Color(0x4ADE80) : new Color(0x15803D));

        Style commentStyle = doc.addStyle("comment", null);
        StyleConstants.setForeground(commentStyle, darkTheme ? new Color(0x64748B) : new Color(0x64748B));
        StyleConstants.setItalic(commentStyle, true);

        String[] lines = content.split("\n", -1);
        try {
            int offset = 0;
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i];
                String suffix = (i < lines.length - 1) ? "\n" : "";

                if (line.startsWith("#") && !line.startsWith("#!")) {
                    sections.add(new FileSection(line.substring(1), offset));
                    doc.insertString(offset, line + suffix, headerStyle);
                } else if (line.equals("---")) {
                    doc.insertString(offset, line + suffix, sepStyle);
                } else if (line.startsWith("[ERROR:")) {
                    doc.insertString(offset, line + suffix, errorStyle);
                } else if (line.startsWith("[SKIPPED:")) {
                    doc.insertString(offset, line + suffix, skippedStyle);
                } else {
                    doc.insertString(offset, line + suffix, defaultStyle);
                    highlightCodeLine(doc, offset, line, keywordStyle, stringStyle, commentStyle);
                }
                offset += line.length() + suffix.length();
            }
        } catch (BadLocationException ignored) {
        }

        textPane.setDocument(doc);
        textPane.setCaretPosition(0);
        gutter.revalidate();
        gutter.repaint();
    }

    private void highlightCodeLine(StyledDocument doc, int lineOffset, String line,
                                   Style keywordStyle, Style stringStyle, Style commentStyle) {
        Matcher kwMatcher = KEYWORDS.matcher(line);
        while (kwMatcher.find()) {
            doc.setCharacterAttributes(lineOffset + kwMatcher.start(), kwMatcher.end() - kwMatcher.start(), keywordStyle, false);
        }
        Matcher strMatcher = STRINGS.matcher(line);
        while (strMatcher.find()) {
            doc.setCharacterAttributes(lineOffset + strMatcher.start(), strMatcher.end() - strMatcher.start(), stringStyle, false);
        }
        Matcher cmtMatcher = LINE_COMMENTS.matcher(line);
        if (cmtMatcher.find()) {
            doc.setCharacterAttributes(lineOffset + cmtMatcher.start(), cmtMatcher.end() - cmtMatcher.start(), commentStyle, false);
        }
    }

    /**
     * Panel nomor baris di sisi kiri area preview.
     */
    private static class LineNumberGutter extends JComponent {
        private final JTextPane editor;
        private boolean darkTheme = true;

        LineNumberGutter(JTextPane editor, Font font) {
            this.editor = editor;
            setFont(font.deriveFont(Math.max(11f, font.getSize2D() - 1f)));
            setBorder(new EmptyBorder(12, 8, 12, 10));
        }

        void applyTheme(boolean dark) {
            this.darkTheme = dark;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            int lineCount = Math.max(1, editor.getDocument().getDefaultRootElement().getElementCount());
            int digits = String.valueOf(lineCount).length();
            int width = Math.max(40, getFontMetrics(getFont()).charWidth('0') * digits + 22);
            return new Dimension(width, editor.getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Background gutter
            g2.setColor(darkTheme ? new Color(0x13151A) : new Color(0xF1F5F9));
            g2.fillRect(0, 0, getWidth(), getHeight());

            // Garis pemisah tipis antara gutter dan kode
            g2.setColor(darkTheme ? new Color(0x2A2E37) : new Color(0xE2E8F0));
            g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());

            g2.setFont(getFont());
            g2.setColor(darkTheme ? new Color(0x64748B) : new Color(0x94A3B8));

            FontMetrics fm = g2.getFontMetrics();
            Element root = editor.getDocument().getDefaultRootElement();
            int lineCount = root.getElementCount();
            Rectangle clip = g2.getClipBounds();

            for (int i = 0; i < lineCount; i++) {
                Element lineElem = root.getElement(i);
                try {
                    Rectangle r = editor.modelToView2D(lineElem.getStartOffset()).getBounds();
                    if (r.y + r.height < clip.y) continue;
                    if (r.y > clip.y + clip.height) break;

                    String num = String.valueOf(i + 1);
                    int x = getWidth() - fm.stringWidth(num) - 10;
                    int y = r.y + fm.getAscent();
                    g2.drawString(num, x, y);
                } catch (BadLocationException ignored) {
                }
            }
            g2.dispose();
        }
    }
}