package com.cryptotoolbox.idea.ui;

import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;

import javax.swing.JLabel;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Function;

/**
 * Small UI helpers shared by the custom-painted components.
 */
public final class Ui {
    private Ui() {
    }

    public static int s(int value) {
        return JBUI.scale(value);
    }

    public static Font font(int style, float size) {
        Font base = UIManager.getFont("Label.font");
        if (base == null) {
            base = UIUtil.getLabelFont();
        }
        return base.deriveFont(style, JBUI.scaleFontSize(size));
    }

    public static Font mono(int style, float size) {
        Font base = new Font("JetBrains Mono", style, 12);
        if (!"JetBrains Mono".equals(base.getFamily())) {
            base = new Font(Font.MONOSPACED, style, 12);
        }
        return base.deriveFont(style, JBUI.scaleFontSize(size));
    }

    public static Graphics2D prepare(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    public static void fillRound(Graphics2D g, float x, float y, float width, float height, float radius, Color color) {
        if (width <= 0 || height <= 0) {
            return;
        }
        g.setColor(color);
        float arc = Math.min(radius * 2f, Math.min(width, height));
        g.fill(new RoundRectangle2D.Float(x, y, width, height, arc, arc));
    }

    public static void outlineRound(Graphics2D g, float x, float y, float width, float height, float radius, Color color) {
        if (width <= 0 || height <= 0) {
            return;
        }
        g.setColor(color);
        float arc = Math.min(radius * 2f, Math.min(width, height));
        g.draw(new RoundRectangle2D.Float(x, y, width, height, arc, arc));
    }

    public static String ellipsize(String text, FontMetrics metrics, int maxWidth) {
        if (text == null) {
            return "";
        }
        if (maxWidth <= 0) {
            return "";
        }
        if (metrics.stringWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "…";
        int ellipsisWidth = metrics.stringWidth(ellipsis);
        if (ellipsisWidth >= maxWidth) {
            return "";
        }
        int low = 0;
        int high = text.length();
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (metrics.stringWidth(text.substring(0, mid)) + ellipsisWidth <= maxWidth) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return text.substring(0, low) + ellipsis;
    }

    /**
     * JLabel that resolves its foreground from the active palette on every paint.
     */
    public static final class ThemedLabel extends JLabel {
        private final Function<ToolboxColors.Palette, Color> colorFunction;

        public ThemedLabel(String text, int style, float size, Function<ToolboxColors.Palette, Color> colorFunction) {
            super(text);
            this.colorFunction = colorFunction;
            setOpaque(false);
            setFont(Ui.font(style, size));
            setForeground(colorFunction.apply(ToolboxColors.palette()));
        }

        @Override
        protected void paintComponent(Graphics g) {
            setForeground(colorFunction.apply(ToolboxColors.palette()));
            super.paintComponent(g);
        }
    }
}
