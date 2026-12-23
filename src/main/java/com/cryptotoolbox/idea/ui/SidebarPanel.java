package com.cryptotoolbox.idea.ui;

import com.cryptotoolbox.idea.crypto.Algorithm;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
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
 * Left navigation list: icons + labels with a rounded selection pill, matching the reference design.
 */
public class SidebarPanel extends JComponent {
    private static final int TOP_PAD = 10;
    private static final int BOTTOM_PAD = 10;
    private static final int SIDE_MARGIN = 10;
    private static final int MIN_ITEM_HEIGHT = 26;
    private static final int MAX_ITEM_HEIGHT = 46;
    private static final int ITEM_HEIGHT_BASE = 46;
    private static final int ITEM_GAP = 4;

    private final Algorithm[] algorithms;
    private int selectedIndex;
    private int hoverIndex = -1;
    private IntConsumer onSelect;

    public SidebarPanel(Algorithm[] algorithms, int selectedIndex, IntConsumer onSelect) {
        this.algorithms = algorithms.clone();
        this.selectedIndex = Math.max(0, Math.min(selectedIndex, this.algorithms.length - 1));
        this.onSelect = onSelect;
        setOpaque(false);
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        getAccessibleContext().setAccessibleName("加解密算法列表");
        installMouseHandling();
        installKeyboardHandling();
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

    public void setOnSelect(IntConsumer onSelect) {
        this.onSelect = onSelect;
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void setSelectedIndex(int index) {
        int clamped = Math.max(0, Math.min(index, algorithms.length - 1));
        if (clamped != selectedIndex) {
            selectedIndex = clamped;
            repaint();
        }
    }

    private void userSelect(int index) {
        if (index < 0 || index >= algorithms.length || index == selectedIndex) {
            return;
        }
        selectedIndex = index;
        repaint();
        if (onSelect != null) {
            onSelect.accept(index);
        }
    }

    private int itemHeight() {
        int available = getHeight() - Ui.s(TOP_PAD) - Ui.s(BOTTOM_PAD);
        if (available <= 0) {
            return Ui.s(ITEM_HEIGHT_BASE);
        }
        int perItem = available / Math.max(1, algorithms.length);
        return Math.max(Ui.s(MIN_ITEM_HEIGHT), Math.min(Ui.s(MAX_ITEM_HEIGHT), perItem));
    }

    private int indexAt(int y) {
        int top = Ui.s(TOP_PAD);
        int height = itemHeight();
        if (y < top || height <= 0) {
            return -1;
        }
        int index = (y - top) / height;
        return index >= 0 && index < algorithms.length ? index : -1;
    }

    private void installMouseHandling() {
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int index = indexAt(e.getY());
                if (index != hoverIndex) {
                    hoverIndex = index;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (hoverIndex != -1) {
                    hoverIndex = -1;
                    repaint();
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (javax.swing.SwingUtilities.isLeftMouseButton(e)) {
                    int index = indexAt(e.getY());
                    if (index >= 0) {
                        userSelect(index);
                    }
                }
            }
        };
        addMouseListener(adapter);
        addMouseMotionListener(adapter);
    }

    private void installKeyboardHandling() {
        bindKey(KeyEvent.VK_DOWN, "next", () -> userSelect(selectedIndex + 1));
        bindKey(KeyEvent.VK_UP, "prev", () -> userSelect(selectedIndex - 1));
        bindKey(KeyEvent.VK_HOME, "first", () -> userSelect(0));
        bindKey(KeyEvent.VK_END, "last", () -> userSelect(algorithms.length - 1));
    }

    private void bindKey(int keyCode, String name, Runnable action) {
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(keyCode, 0), name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        int index = indexAt(event.getY());
        if (index >= 0) {
            return algorithms[index].getTitle();
        }
        return null;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(Ui.s(188), Ui.s(660));
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(Ui.s(188), Ui.s(380));
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Ui.s(188), Integer.MAX_VALUE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Ui.prepare((Graphics2D) g.create());
        ToolboxColors.Palette colors = ToolboxColors.palette();
        int width = getWidth();
        int height = getHeight();
        g2.setColor(colors.sidebarBg);
        g2.fillRect(0, 0, width, height);
        g2.setColor(colors.divider);
        g2.fillRect(width - 1, 0, 1, height);

        int itemHeight = itemHeight();
        int top = Ui.s(TOP_PAD);
        int margin = Ui.s(SIDE_MARGIN);
        int itemWidth = width - margin * 2 - 1;
        int gap = Ui.s(ITEM_GAP);
        int pillHeight = Math.max(Ui.s(22), itemHeight - gap);
        int iconSize = Ui.s(19);
        int iconX = margin + Ui.s(14);
        int textX = margin + Ui.s(46);
        Font font = Ui.font(Font.PLAIN, 14f);

        for (int i = 0; i < algorithms.length; i++) {
            int pillY = top + i * itemHeight + gap / 2;
            if (pillY >= height) {
                break;
            }
            Algorithm algorithm = algorithms[i];
            boolean selected = i == selectedIndex;
            boolean hovered = i == hoverIndex;
            if (selected) {
                Ui.fillRound(g2, margin, pillY, itemWidth, pillHeight, Ui.s(8), colors.sidebarSelectedBg);
            } else if (hovered) {
                Ui.fillRound(g2, margin, pillY, itemWidth, pillHeight, Ui.s(8), colors.sidebarHover);
            }
            if (selected && isFocusOwner()) {
                g2.setStroke(new java.awt.BasicStroke(1f));
                Ui.outlineRound(g2, margin + 1.5f, pillY + 1.5f, itemWidth - 3f, pillHeight - 3f,
                        Math.max(2f, Ui.s(8) - 1.5f), ToolboxColors.withAlpha(colors.focusRing, 190));
            }

            java.awt.Color textColor = selected ? colors.sidebarSelectedText : colors.sidebarText;
            java.awt.Color iconColor = selected ? colors.sidebarSelectedText
                    : hovered ? colors.text : colors.sidebarText;
            java.awt.Color cutout = selected ? colors.sidebarSelectedBg : hovered ? colors.sidebarHover : colors.sidebarBg;
            int iconY = pillY + (pillHeight - iconSize) / 2;
            ToolboxIcons.paintSidebar(g2, algorithm.getIconKind(), iconX, iconY, iconSize, iconColor, cutout);

            g2.setFont(font);
            FontMetrics metrics = g2.getFontMetrics(font);
            String label = Ui.ellipsize(algorithm.getDisplayName(), metrics, Math.max(0, width - margin - textX - Ui.s(6)));
            int baseline = pillY + (pillHeight - metrics.getHeight()) / 2 + metrics.getAscent();
            g2.setColor(textColor);
            g2.drawString(label, textX, baseline);
        }
        g2.dispose();
    }
}
