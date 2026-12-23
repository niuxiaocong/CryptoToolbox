package com.cryptotoolbox.idea.ui;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.IntConsumer;

/**
 * Small segmented switch, used to flip between viewing the public key and private key.
 */
public class SegmentedControl extends JComponent {
    private final String[] options;
    private int selectedIndex;
    private IntConsumer onChange;

    public SegmentedControl(String[] options, int selectedIndex, IntConsumer onChange) {
        this.options = options.clone();
        this.selectedIndex = Math.max(0, Math.min(selectedIndex, this.options.length - 1));
        this.onChange = onChange;
        setOpaque(false);
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled() || !javax.swing.SwingUtilities.isLeftMouseButton(e)) {
                    return;
                }
                requestFocusInWindow();
                int index = indexAt(e.getX());
                selectByUser(index);
            }
        });
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "prev");
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "next");
        getActionMap().put("prev", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                selectByUser(selectedIndex - 1);
            }
        });
        getActionMap().put("next", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                selectByUser(selectedIndex + 1);
            }
        });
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
    }

    @Override
    public javax.accessibility.AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) {
            accessibleContext = new AccessibleJComponent() {
            };
        }
        return accessibleContext;
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void setSelectedIndex(int index) {
        int clamped = Math.max(0, Math.min(index, options.length - 1));
        if (clamped != selectedIndex) {
            selectedIndex = clamped;
            repaint();
        }
    }

    private int segmentWidth() {
        FontMetrics metrics = getFontMetrics(Ui.font(Font.BOLD, 13f));
        int max = 0;
        for (String option : options) {
            max = Math.max(max, metrics.stringWidth(option));
        }
        return max + Ui.s(26);
    }

    private int indexAt(int x) {
        int pad = Ui.s(3);
        int segWidth = segmentWidth();
        for (int i = 0; i < options.length; i++) {
            int start = pad + i * segWidth;
            if (x >= start && x < start + segWidth) {
                return i;
            }
        }
        return -1;
    }

    private void selectByUser(int index) {
        if (index < 0 || index >= options.length || index == selectedIndex) {
            return;
        }
        selectedIndex = index;
        repaint();
        if (onChange != null) {
            onChange.accept(index);
        }
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(segmentWidth() * options.length + Ui.s(6), Ui.s(30));
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Ui.prepare((Graphics2D) g.create());
        ToolboxColors.Palette colors = ToolboxColors.palette();
        int width = getWidth();
        int height = getHeight();
        boolean enabled = isEnabled();
        Ui.fillRound(g2, 0, 0, width, height, Ui.s(7), colors.inputBg);
        g2.setStroke(new BasicStroke(isFocusOwner() ? 1.4f : 1f));
        Ui.outlineRound(g2, 0.5f, 0.5f, width - 1f, height - 1f, Ui.s(7),
                isFocusOwner() ? colors.accent : colors.border);

        int pad = Ui.s(3);
        int segWidth = segmentWidth();
        Font font = Ui.font(Font.BOLD, 13f);
        g2.setFont(font);
        FontMetrics metrics = g2.getFontMetrics(font);
        for (int i = 0; i < options.length; i++) {
            int x = pad + i * segWidth;
            int y = pad;
            int segHeight = height - pad * 2;
            boolean selected = i == selectedIndex;
            if (selected) {
                Ui.fillRound(g2, x, y, segWidth, segHeight, Ui.s(5), enabled ? colors.accent : colors.accentDisabled);
            }
            String text = Ui.ellipsize(options[i], metrics, segWidth - Ui.s(8));
            int textWidth = metrics.stringWidth(text);
            int baseline = y + (segHeight - metrics.getHeight()) / 2 + metrics.getAscent();
            g2.setColor(selected ? ToolboxColors.withAlpha(colors.onAccent, enabled ? 255 : 170)
                    : enabled ? colors.textSecondary : colors.textMuted);
            g2.drawString(text, x + (segWidth - textWidth) / 2, baseline);
        }
        g2.dispose();
    }
}
