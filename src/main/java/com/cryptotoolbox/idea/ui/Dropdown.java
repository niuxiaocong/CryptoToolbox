package com.cryptotoolbox.idea.ui;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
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
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;

/**
 * Compact flat select control with a styled popup. Supports mouse and keyboard selection.
 */
public class Dropdown<T> extends JComponent {
    private final List<T> items = new ArrayList<>();
    private int selectedIndex = -1;
    private IntConsumer onChange;
    private boolean hover;
    private JPopupMenu openPopup;

    public Dropdown(List<T> initialItems, T selected, IntConsumer onChange) {
        this.onChange = onChange;
        setOpaque(false);
        setFocusable(true);
        setFont(Ui.font(Font.PLAIN, 13.5f));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setItems(initialItems, selected);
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

    public void setOnChange(IntConsumer onChange) {
        this.onChange = onChange;
    }

    public void setItems(List<T> newItems, T preferred) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        int index = indexOf(preferred);
        selectedIndex = index >= 0 ? index : (items.isEmpty() ? -1 : 0);
        closePopup();
        revalidate();
        repaint();
    }

    public List<T> getItems() {
        return new ArrayList<>(items);
    }

    public T getSelectedItem() {
        return selectedIndex >= 0 && selectedIndex < items.size() ? items.get(selectedIndex) : null;
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void setSelectedItem(T value) {
        int index = indexOf(value);
        if (index >= 0) {
            setSelectedIndex(index);
        }
    }

    public void setSelectedIndex(int index) {
        if (items.isEmpty()) {
            selectedIndex = -1;
        } else {
            selectedIndex = Math.max(0, Math.min(index, items.size() - 1));
        }
        repaint();
    }

    private int indexOf(T value) {
        if (value == null) {
            return -1;
        }
        for (int i = 0; i < items.size(); i++) {
            if (Objects.equals(items.get(i), value)) {
                return i;
            }
        }
        // Be forgiving about label case and surrounding whitespace when restoring state.
        String target = String.valueOf(value).trim();
        for (int i = 0; i < items.size(); i++) {
            if (String.valueOf(items.get(i)).trim().equalsIgnoreCase(target)) {
                return i;
            }
        }
        return -1;
    }

    private void selectByUser(int newIndex) {
        if (newIndex < 0 || newIndex >= items.size() || newIndex == selectedIndex) {
            return;
        }
        selectedIndex = newIndex;
        repaint();
        if (onChange != null) {
            onChange.accept(selectedIndex);
        }
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics metrics = getFontMetrics(getFont());
        int maxText = 0;
        for (T item : items) {
            maxText = Math.max(maxText, metrics.stringWidth(String.valueOf(item)));
        }
        int width = Math.max(Ui.s(76), maxText + Ui.s(48));
        return new Dimension(width, Ui.s(34));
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
        boolean popupVisible = openPopup != null && openPopup.isVisible();
        Color background = enabled ? colors.inputBg : colors.inputDisabledBg;
        Color outline = !enabled ? colors.border
                : isFocusOwner() || popupVisible ? colors.accent : hover ? colors.borderStrong : colors.border;

        Ui.fillRound(g2, 0, 0, width, height, Ui.s(6), background);
        g2.setStroke(new BasicStroke(isFocusOwner() || popupVisible ? 1.4f : 1f));
        Ui.outlineRound(g2, 0.5f, 0.5f, width - 1f, height - 1f, Ui.s(6), outline);

        Font font = getFont();
        g2.setFont(font);
        FontMetrics metrics = g2.getFontMetrics(font);
        int textPadding = Ui.s(12);
        int chevronSpace = Ui.s(28);
        String text = getSelectedItem() == null ? "" : String.valueOf(getSelectedItem());
        String shown = Ui.ellipsize(text, metrics, Math.max(0, width - textPadding - chevronSpace));
        int baseline = (height - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(enabled ? colors.text : colors.textMuted);
        g2.drawString(shown, textPadding, baseline);

        int chevron = Ui.s(14);
        int cx = width - Ui.s(12) - chevron;
        int cy = (height - chevron) / 2;
        Graphics2D cg = (Graphics2D) g2.create();
        cg.translate(cx, cy);
        cg.setColor(enabled ? colors.textSecondary : colors.textMuted);
        cg.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D chevronPath = new Path2D.Double();
        chevronPath.moveTo(chevron * 0.22, chevron * 0.38);
        chevronPath.lineTo(chevron * 0.5, chevron * 0.66);
        chevronPath.lineTo(chevron * 0.78, chevron * 0.38);
        cg.draw(chevronPath);
        cg.dispose();
        g2.dispose();
    }

    private void installMouseHandling() {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled() || !SwingUtilities.isLeftMouseButton(e)) {
                    return;
                }
                requestFocusInWindow();
                if (openPopup != null && openPopup.isVisible()) {
                    closePopup();
                } else {
                    showPopup();
                }
                repaint();
            }
        });
    }

    private void installKeyboardHandling() {
        bindKey(KeyEvent.VK_DOWN, "selectNext", () -> selectByUser(selectedIndex + 1));
        bindKey(KeyEvent.VK_RIGHT, "selectNext", () -> selectByUser(selectedIndex + 1));
        bindKey(KeyEvent.VK_UP, "selectPrevious", () -> selectByUser(selectedIndex - 1));
        bindKey(KeyEvent.VK_LEFT, "selectPrevious", () -> selectByUser(selectedIndex - 1));
        bindKey(KeyEvent.VK_HOME, "selectFirst", () -> selectByUser(0));
        bindKey(KeyEvent.VK_END, "selectLast", () -> selectByUser(items.size() - 1));
    }

    private void bindKey(int keyCode, String name, Runnable action) {
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(keyCode, 0), name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isEnabled()) {
                    action.run();
                }
            }
        });
    }

    private void closePopup() {
        if (openPopup != null) {
            openPopup.setVisible(false);
        }
    }

    private void showPopup() {
        closePopup();
        if (items.isEmpty()) {
            return;
        }
        int popupWidth = Math.max(getWidth(), Ui.s(96));
        int itemHeight = Ui.s(30);
        int pad = Ui.s(4);
        StyledPopupMenu popup = new StyledPopupMenu();
        JPanel contentPanel = new JPanel();
        contentPanel.setOpaque(false);
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(pad, pad, pad, pad));

        for (int i = 0; i < items.size(); i++) {
            final int index = i;
            T value = items.get(i);
            PopupItem item = new PopupItem(String.valueOf(value), index == selectedIndex);
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
            item.addActionListener(e -> {
                closePopup();
                selectByUser(index);
            });
            contentPanel.add(item);
        }
        popup.setLayout(new BorderLayout());
        popup.add(contentPanel, BorderLayout.CENTER);
        popup.setPopupSize(new Dimension(popupWidth, pad * 2 + itemHeight * items.size()));
        popup.addPopupMenuListener(new PopupMenuListener() {
            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) {
            }

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {
                if (openPopup == popup) {
                    openPopup = null;
                }
                repaint();
            }

            @Override
            public void popupMenuCanceled(PopupMenuEvent e) {
                if (openPopup == popup) {
                    openPopup = null;
                }
                repaint();
            }
        });
        openPopup = popup;
        popup.show(this, 0, getHeight() + Ui.s(4));
        repaint();
    }

    private static final class StyledPopupMenu extends JPopupMenu {
        StyledPopupMenu() {
            setOpaque(false);
            setBorder(null);
            setBorderPainted(false);
            setFont(Ui.font(Font.PLAIN, 13.5f));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.prepare((Graphics2D) g.create());
            ToolboxColors.Palette colors = ToolboxColors.palette();
            Ui.fillRound(g2, 0, 0, getWidth(), getHeight(), Ui.s(8), colors.popupBg);
            g2.setStroke(new BasicStroke(1f));
            Ui.outlineRound(g2, 0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, Ui.s(8), colors.borderStrong);
            g2.dispose();
        }
    }

    private static final class PopupItem extends JMenuItem {
        private final boolean selectedItem;
        private boolean hovered;

        PopupItem(String text, boolean selectedItem) {
            super(text);
            this.selectedItem = selectedItem;
            setOpaque(false);
            setBorder(null);
            setBorderPainted(false);
            setFocusPainted(false);
            setFont(Ui.font(Font.PLAIN, 13.5f));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, Ui.s(30)));
            setPreferredSize(new Dimension(Ui.s(80), Ui.s(30)));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.prepare((Graphics2D) g.create());
            ToolboxColors.Palette colors = ToolboxColors.palette();
            int width = getWidth();
            int height = getHeight();
            boolean armed = hovered || getModel().isArmed();
            if (armed) {
                Ui.fillRound(g2, 0, 1, width, height - 2, Ui.s(5), colors.popupHover);
            }
            Font font = getFont();
            g2.setFont(font);
            FontMetrics metrics = g2.getFontMetrics(font);
            int baseline = (height - metrics.getHeight()) / 2 + metrics.getAscent();
            int textX = Ui.s(10);
            if (selectedItem) {
                int checkSize = Ui.s(14);
                Graphics2D cg = (Graphics2D) g2.create();
                cg.translate(Ui.s(8), (height - checkSize) / 2f);
                cg.setColor(colors.accentHover);
                cg.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D check = new Path2D.Double();
                check.moveTo(checkSize * 0.16, checkSize * 0.52);
                check.lineTo(checkSize * 0.42, checkSize * 0.78);
                check.lineTo(checkSize * 0.86, checkSize * 0.24);
                cg.draw(check);
                cg.dispose();
                textX = Ui.s(28);
            }
            String label = Ui.ellipsize(getText(), metrics, Math.max(0, width - textX - Ui.s(10)));
            g2.setColor(selectedItem ? colors.text : colors.textSecondary);
            g2.drawString(label, textX, baseline);
            g2.dispose();
        }
    }
}
