package com.cryptotoolbox.idea.ui;

import com.intellij.ui.components.JBScrollPane;

import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Rounded multi-line text container with placeholder, inner padding and an IDE-style scrollbar.
 */
public class TextAreaPanel extends JPanel {
    private final PlaceholderTextArea textArea;

    public TextAreaPanel(String placeholder, boolean editable, boolean monospace) {
        super(new BorderLayout());
        setOpaque(false);
        setBorder(new EmptyBorder(Ui.s(1), Ui.s(1), Ui.s(1), Ui.s(1)));

        textArea = new PlaceholderTextArea(placeholder, monospace);
        textArea.setEditable(editable);
        textArea.setFont(monospace ? Ui.mono(Font.PLAIN, 12.5f) : Ui.font(Font.PLAIN, 14f));
        textArea.setBorder(new EmptyBorder(Ui.s(11), Ui.s(13), Ui.s(11), Ui.s(13)));

        JBScrollPane scrollPane = new JBScrollPane(textArea);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setVerticalScrollBarPolicy(javax.swing.ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.getVerticalScrollBar().setUnitIncrement(Ui.s(18));
        scrollPane.getVerticalScrollBar().setOpaque(false);
        add(scrollPane, BorderLayout.CENTER);

        textArea.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                repaint();
            }
        });
        MouseAdapter hoverListener = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                repaint();
            }
        };
        addMouseListener(hoverListener);
        textArea.addMouseListener(hoverListener);
        scrollPane.addMouseListener(hoverListener);
    }

    public String getText() {
        return textArea.getText();
    }

    public void setText(String text) {
        textArea.setText(text == null ? "" : text);
        textArea.setCaretPosition(0);
        textArea.repaint();
    }

    public void setPlaceholder(String placeholder) {
        textArea.setPlaceholder(placeholder);
    }

    public JTextArea getTextArea() {
        return textArea;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(Ui.s(320), Ui.s(150));
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(Ui.s(120), Ui.s(72));
    }

    @Override
    protected void paintComponent(Graphics g) {
        ToolboxColors.Palette colors = ToolboxColors.palette();
        boolean focused = textArea.hasFocus();
        boolean hover = getMousePosition(true) != null;
        Graphics2D g2 = Ui.prepare((Graphics2D) g.create());
        Ui.fillRound(g2, 0, 0, getWidth(), getHeight(), Ui.s(8), colors.inputBg);
        Color outline = focused ? colors.accent : hover ? colors.borderStrong : colors.border;
        g2.setStroke(new BasicStroke(focused ? 1.4f : 1f));
        Ui.outlineRound(g2, 0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, Ui.s(8), outline);
        g2.dispose();
    }

    private static final class PlaceholderTextArea extends JTextArea {
        private String placeholder;
        private final boolean monospace;

        PlaceholderTextArea(String placeholder, boolean monospace) {
            this.placeholder = placeholder;
            this.monospace = monospace;
            setOpaque(false);
            setLineWrap(true);
            setWrapStyleWord(true);
            setTabSize(4);
            setFocusable(true);
        }

        void setPlaceholder(String placeholder) {
            this.placeholder = placeholder;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            ToolboxColors.Palette colors = ToolboxColors.palette();
            setForeground(colors.text);
            setCaretColor(colors.text);
            setSelectionColor(colors.selectionBg);
            setSelectedTextColor(colors.selectionText);
            setDisabledTextColor(colors.textMuted);
            super.paintComponent(g);

            if (getText() == null || getText().isEmpty()) {
                Graphics2D g2 = Ui.prepare((Graphics2D) g.create());
                // Monospace fonts may not contain CJK glyphs; draw the placeholder with the UI font.
                java.awt.Font placeholderFont = monospace ? Ui.font(Font.PLAIN, 13f) : getFont();
                g2.setFont(placeholderFont);
                FontMetrics metrics = g2.getFontMetrics(placeholderFont);
                java.awt.Insets insets = getInsets();
                int available = getWidth() - insets.left - insets.right;
                String shown = Ui.ellipsize(placeholder == null ? "" : placeholder, metrics, Math.max(0, available));
                int baseline = insets.top + metrics.getAscent();
                g2.setColor(colors.placeholder);
                g2.drawString(shown, insets.left, baseline);
                g2.dispose();
            }
        }
    }
}
