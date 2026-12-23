package com.cryptotoolbox.idea.ui;

import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

/**
 * Flat, rounded button with three visual variants used across the toolbox.
 */
public class FlatButton extends JButton {
    public enum Variant {
        PRIMARY, SECONDARY, GHOST
    }

    private final Variant variant;
    private ToolboxIcons.Painter iconPainter;
    private final int iconSize;
    private final int horizontalPadding;
    private final int fixedHeight;
    private final int minWidth;
    private final boolean iconOnly;

    public FlatButton(String text, Variant variant, ToolboxIcons.Painter iconPainter, int iconSize,
                      int horizontalPadding, int height, int minWidth, boolean bold, boolean iconOnly,
                      Runnable action) {
        super(text == null ? "" : text);
        this.variant = variant;
        this.iconPainter = iconPainter;
        this.iconSize = iconSize;
        this.horizontalPadding = horizontalPadding;
        this.fixedHeight = height;
        this.minWidth = minWidth;
        this.iconOnly = iconOnly;
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setFocusable(true);
        setBorder(null);
        setFont(Ui.font(bold ? Font.BOLD : Font.PLAIN, bold ? 14f : 13.5f));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (action != null) {
            addActionListener(e -> action.run());
        }
        if (iconOnly) {
            getAccessibleContext().setAccessibleName(getToolTipText());
        }
    }

    public static FlatButton primary(String text, ToolboxIcons.Painter icon, Runnable action) {
        return new FlatButton(text, Variant.PRIMARY, icon, 17, 22, 38, 116, true, false, action);
    }

    public static FlatButton secondary(String text, ToolboxIcons.Painter icon, Runnable action) {
        return new FlatButton(text, Variant.SECONDARY, icon, 17, 22, 38, 116, true, false, action);
    }

    public static FlatButton smallSecondary(String text, ToolboxIcons.Painter icon, Runnable action) {
        return new FlatButton(text, Variant.SECONDARY, icon, 14, 11, 30, 0, false, false, action);
    }

    public static FlatButton ghost(String text, ToolboxIcons.Painter icon, Runnable action) {
        return new FlatButton(text, Variant.GHOST, icon, 15, 9, 28, 0, false, false, action);
    }

    public static FlatButton iconButton(ToolboxIcons.Painter icon, int iconSize, int buttonSize, String tooltip, Runnable action) {
        FlatButton button = new FlatButton("", Variant.GHOST, icon, iconSize, 0, buttonSize, 0, false, true, action);
        button.setToolTipText(tooltip);
        button.getAccessibleContext().setAccessibleName(tooltip);
        return button;
    }

    public void setText(String text) {
        super.setText(text == null ? "" : text);
        revalidate();
        repaint();
    }

    public void setIconPainter(ToolboxIcons.Painter painter) {
        this.iconPainter = painter;
        repaint();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setCursor(enabled ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        if (iconOnly) {
            int side = Ui.s(fixedHeight);
            return new Dimension(side, side);
        }
        FontMetrics metrics = getFontMetrics(getFont());
        int textWidth = getText() == null || getText().isEmpty() ? 0 : metrics.stringWidth(getText());
        int iconWidth = iconPainter != null ? Ui.s(iconSize) : 0;
        int gap = iconPainter != null && textWidth > 0 ? Ui.s(8) : 0;
        int width = Ui.s(horizontalPadding) * 2 + iconWidth + gap + textWidth;
        width = Math.max(width, Ui.s(minWidth));
        return new Dimension(width, Ui.s(fixedHeight));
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
        boolean enabled = isEnabled();
        boolean hover = getModel().isRollover() && enabled;
        boolean pressed = getModel().isPressed() && enabled;
        int width = getWidth();
        int height = getHeight();
        float radius = Ui.s(7);

        Color background = null;
        Color foreground;
        Color border = null;
        switch (variant) {
            case PRIMARY:
                background = !enabled ? colors.accentDisabled
                        : pressed ? colors.accentPressed : hover ? colors.accentHover : colors.accent;
                foreground = enabled ? colors.onAccent : ToolboxColors.withAlpha(colors.onAccent, 170);
                break;
            case SECONDARY:
                background = pressed ? colors.secondaryButtonPressed
                        : hover ? colors.secondaryButtonHover : colors.secondaryButtonBg;
                border = hover || pressed ? colors.borderStrong : colors.border;
                foreground = enabled ? colors.text : colors.textMuted;
                break;
            case GHOST:
            default:
                if (pressed) {
                    background = colors.surfaceHover;
                } else if (hover) {
                    background = colors.sidebarHover;
                }
                foreground = !enabled ? colors.textMuted
                        : hover || pressed ? colors.text : colors.textSecondary;
                break;
        }

        if (background != null) {
            Ui.fillRound(g2, 0, 0, width, height, radius, background);
        }
        if (border != null) {
            g2.setStroke(new BasicStroke(1f));
            Ui.outlineRound(g2, 0.5f, 0.5f, width - 1f, height - 1f, radius, border);
        }

        if (iconOnly) {
            int px = Ui.s(iconSize);
            if (iconPainter != null) {
                Graphics2D iconGraphics = (Graphics2D) g2.create();
                iconGraphics.translate((width - px) / 2f, (height - px) / 2f);
                iconPainter.paint(iconGraphics, px, foreground);
                iconGraphics.dispose();
            }
            g2.dispose();
            return;
        }

        String text = getText() == null ? "" : getText();
        FontMetrics metrics = g2.getFontMetrics(getFont());
        int textWidth = text.isEmpty() ? 0 : metrics.stringWidth(text);
        int iconWidth = iconPainter != null ? Ui.s(iconSize) : 0;
        int gap = iconPainter != null && textWidth > 0 ? Ui.s(8) : 0;
        int contentWidth = iconWidth + gap + textWidth;
        int startX = (width - contentWidth) / 2;
        if (iconPainter != null) {
            Graphics2D iconGraphics = (Graphics2D) g2.create();
            iconGraphics.translate(startX, (height - iconWidth) / 2f);
            iconPainter.paint(iconGraphics, iconWidth, foreground);
            iconGraphics.dispose();
        }
        if (textWidth > 0) {
            g2.setFont(getFont());
            g2.setColor(foreground);
            int baseline = (height - metrics.getHeight()) / 2 + metrics.getAscent();
            g2.drawString(text, startX + iconWidth + gap, baseline);
        }
        g2.dispose();
    }
}
