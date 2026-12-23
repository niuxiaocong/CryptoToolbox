package com.cryptotoolbox.idea.ui;

import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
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
 * Single-line rounded text field with placeholder and focus/hover outlines.
 */
public class RoundedTextField extends JTextField {
    private String placeholder;
    private int preferredWidth = 260;

    public RoundedTextField(String placeholder) {
        this.placeholder = placeholder;
        setOpaque(false);
        setFont(Ui.font(Font.PLAIN, 13.5f));
        setBorder(new EmptyBorder(Ui.s(8), Ui.s(12), Ui.s(8), Ui.s(12)));
        setCursor(Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR));
        addFocusListener(new FocusAdapter() {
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
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
        repaint();
    }

    public void setPreferredWidth(int preferredWidth) {
        this.preferredWidth = preferredWidth;
        revalidate();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(Math.max(size.width, Ui.s(preferredWidth)), Ui.s(34));
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(Ui.s(80), Ui.s(34));
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, Ui.s(34));
    }

    @Override
    protected void paintComponent(Graphics g) {
        ToolboxColors.Palette colors = ToolboxColors.palette();
        boolean enabled = isEnabled();
        boolean focused = hasFocus() && enabled;
        boolean hover = enabled && getMousePosition(true) != null;

        Graphics2D background = Ui.prepare((Graphics2D) g.create());
        Color bg = enabled ? colors.inputBg : colors.inputDisabledBg;
        Color outline = !enabled ? colors.border : focused ? colors.accent : hover ? colors.borderStrong : colors.border;
        Ui.fillRound(background, 0, 0, getWidth(), getHeight(), Ui.s(6), bg);
        background.setStroke(new BasicStroke(focused ? 1.4f : 1f));
        Ui.outlineRound(background, 0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, Ui.s(6), outline);
        background.dispose();

        setForeground(enabled ? colors.text : colors.textMuted);
        setCaretColor(colors.text);
        setSelectionColor(colors.selectionBg);
        setSelectedTextColor(colors.selectionText);
        setDisabledTextColor(colors.textMuted);
        super.paintComponent(g);

        if (getText() == null || getText().isEmpty()) {
            drawPlaceholder(g, colors);
        }
    }

    private void drawPlaceholder(Graphics g, ToolboxColors.Palette colors) {
        if (placeholder == null || placeholder.isEmpty()) {
            return;
        }
        Graphics2D g2 = Ui.prepare((Graphics2D) g.create());
        g2.setFont(getFont());
        FontMetrics metrics = g2.getFontMetrics(getFont());
        java.awt.Insets insets = getInsets();
        int available = getWidth() - insets.left - insets.right;
        String shown = Ui.ellipsize(placeholder, metrics, available);
        int baseline = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(colors.placeholder);
        g2.drawString(shown, insets.left, baseline);
        g2.dispose();
    }
}
