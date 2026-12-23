package com.cryptotoolbox.idea.ui;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;

/**
 * Left-aligned flow layout that wraps option controls onto new rows and recalculates its height
 * when the panel width changes. This keeps the controls usable both in a narrow docked tool window
 * and in a wide floating window.
 */
public class WrapLayout extends FlowLayout {
    private int lastLaidOutWidth = -1;

    public WrapLayout(int align, int hgap, int vgap) {
        super(align, hgap, vgap);
    }

    @Override
    public Dimension preferredLayoutSize(Container target) {
        synchronized (target.getTreeLock()) {
            Insets insets = target.getInsets();
            int width = target.getWidth();
            if (width <= 0) {
                width = Ui.s(720);
            }
            int available = Math.max(Ui.s(160), width - insets.left - insets.right);
            Dimension wrapped = wrapSize(target, available, insets);
            // Do not let the option row dictate the column width in GridBagLayout; the height is
            // recalculated for the real width once the parent lays this panel out.
            return new Dimension(0, wrapped.height);
        }
    }

    @Override
    public Dimension minimumLayoutSize(Container target) {
        return preferredLayoutSize(target);
    }

    private Dimension wrapSize(Container target, int available, Insets insets) {
        int hgap = getHgap();
        int vgap = getVgap();
        int x = 0;
        int y = 0;
        int rowHeight = 0;
        int rowWidth = 0;
        int maxRowWidth = 0;
        int countInRow = 0;
        int visible = 0;
        for (Component comp : target.getComponents()) {
            if (!comp.isVisible()) {
                continue;
            }
            Dimension size = comp.getPreferredSize();
            if (countInRow > 0 && x + size.width > available) {
                maxRowWidth = Math.max(maxRowWidth, rowWidth);
                x = 0;
                y += rowHeight + vgap;
                rowHeight = 0;
                rowWidth = 0;
                countInRow = 0;
            }
            x += size.width + hgap;
            rowWidth += size.width + (countInRow > 0 ? hgap : 0);
            rowHeight = Math.max(rowHeight, size.height);
            countInRow++;
            visible++;
        }
        if (visible > 0) {
            maxRowWidth = Math.max(maxRowWidth, rowWidth);
        }
        int height = visible == 0 ? 0 : y + rowHeight;
        return new Dimension(maxRowWidth + insets.left + insets.right, height + insets.top + insets.bottom);
    }

    @Override
    public void layoutContainer(Container target) {
        synchronized (target.getTreeLock()) {
            Insets insets = target.getInsets();
            int width = target.getWidth();
            int available = width - insets.left - insets.right;
            if (available <= 0) {
                return;
            }
            int hgap = getHgap();
            int vgap = getVgap();
            int x = insets.left;
            int y = insets.top;
            int rowHeight = 0;
            int countInRow = 0;
            int visible = 0;
            int right = width - insets.right;
            for (Component comp : target.getComponents()) {
                if (!comp.isVisible()) {
                    continue;
                }
                Dimension size = comp.getPreferredSize();
                if (countInRow > 0 && x + size.width > right) {
                    x = insets.left;
                    y += rowHeight + vgap;
                    rowHeight = 0;
                    countInRow = 0;
                }
                comp.setBounds(x, y, size.width, size.height);
                x += size.width + hgap;
                rowHeight = Math.max(rowHeight, size.height);
                countInRow++;
                visible++;
            }
            if (visible == 0) {
                return;
            }
            int usedHeight = y + rowHeight + insets.bottom;
            int currentWidth = width;
            if (currentWidth != lastLaidOutWidth) {
                lastLaidOutWidth = currentWidth;
                int preferredHeight = preferredLayoutSize(target).height;
                if (usedHeight != preferredHeight || target.getHeight() != preferredHeight) {
                    SwingUtilities.invokeLater(() -> {
                        if (target.getWidth() == currentWidth) {
                            JComponent parent = (JComponent) target.getParent();
                            if (parent != null) {
                                parent.revalidate();
                            }
                            target.revalidate();
                        }
                    });
                }
            }
        }
    }
}
