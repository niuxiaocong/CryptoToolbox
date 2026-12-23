package com.cryptotoolbox.idea.ui;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Bottom status line with a colored state icon. Long errors wrap onto a second line.
 */
public class StatusView extends JComponent {
    public enum Kind {
        READY, BUSY, SUCCESS, WARN, ERROR
    }

    private Kind kind = Kind.READY;
    private String message = "准备就绪";

    public StatusView() {
        setOpaque(false);
    }

    public void setStatus(Kind kind, String message) {
        this.kind = kind == null ? Kind.READY : kind;
        this.message = message == null ? "" : message;
        setToolTipText(this.message);
        revalidate();
        repaint();
    }

    public Kind getKind() {
        return kind;
    }

    public String getMessage() {
        return message;
    }

    private Font font() {
        return Ui.font(Font.PLAIN, 13f);
    }

    private int iconSize() {
        return Ui.s(16);
    }

    private int gap() {
        return Ui.s(8);
    }

    private int lineGap() {
        return Ui.s(2);
    }

    private int topPad() {
        return Ui.s(4);
    }

    private int bottomPad() {
        return Ui.s(4);
    }

    private int availableTextWidth(int width) {
        return Math.max(Ui.s(20), width - iconSize() - gap());
    }

    private int preferredHeightForWidth(int width) {
        FontMetrics metrics = getFontMetrics(font());
        List<String> lines = wrap(message, metrics, availableTextWidth(width));
        int lineHeight = metrics.getHeight();
        return topPad() + bottomPad() + lines.size() * lineHeight + Math.max(0, lines.size() - 1) * lineGap();
    }

    @Override
    public Dimension getPreferredSize() {
        int width = 0;
        if (getParent() != null && getParent().getWidth() > 0) {
            java.awt.Insets insets = getParent().getInsets();
            width = getParent().getWidth() - insets.left - insets.right;
        }
        if (width <= 0) {
            width = Ui.s(640);
        }
        return new Dimension(0, preferredHeightForWidth(width));
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(0, Ui.s(26));
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    private static int maxPrefix(String text, FontMetrics metrics, int maxWidth) {
        int low = 0;
        int high = text.length();
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (metrics.stringWidth(text.substring(0, mid)) <= maxWidth) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }

    private static List<String> wrap(String text, FontMetrics metrics, int maxWidth) {
        List<String> lines = new ArrayList<>(2);
        String value = text == null ? "" : text;
        if (value.isEmpty()) {
            lines.add("");
            return lines;
        }
        if (metrics.stringWidth(value) <= maxWidth) {
            lines.add(value);
            return lines;
        }
        int cut = maxPrefix(value, metrics, maxWidth);
        if (cut <= 0) {
            lines.add(Ui.ellipsize(value, metrics, maxWidth));
            return lines;
        }
        // Prefer a natural break (space or punctuation) when it is close to the limit.
        int softBreak = -1;
        for (int i = cut - 1; i >= Math.max(0, cut - 14); i--) {
            char c = value.charAt(i);
            if (Character.isWhitespace(c) || c == '，' || c == '；' || c == '：' || c == '、' || c == ',' || c == ';') {
                softBreak = i;
                break;
            }
        }
        if (softBreak > 0) {
            cut = softBreak + (Character.isWhitespace(value.charAt(softBreak)) ? 1 : 0);
        }
        String first = value.substring(0, cut).stripTrailing();
        String rest = value.substring(cut).stripLeading();
        lines.add(first);
        if (!rest.isEmpty()) {
            lines.add(Ui.ellipsize(rest, metrics, maxWidth));
        }
        return lines;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Ui.prepare((Graphics2D) g.create());
        ToolboxColors.Palette colors = ToolboxColors.palette();
        Color iconColor;
        Color textColor;
        ToolboxIcons.Painter painter;
        switch (kind) {
            case ERROR:
                iconColor = colors.red;
                textColor = colors.red;
                painter = ToolboxIcons.errorCircle();
                break;
            case WARN:
                iconColor = colors.amber;
                textColor = colors.amber;
                painter = ToolboxIcons.warningCircle();
                break;
            case BUSY:
                iconColor = colors.accentHover;
                textColor = colors.textSecondary;
                painter = ToolboxIcons.infoCircle();
                break;
            case SUCCESS:
            case READY:
            default:
                iconColor = colors.green;
                textColor = colors.textSecondary;
                painter = ToolboxIcons.checkCircle();
                break;
        }

        int icon = iconSize();
        int top = topPad();
        Graphics2D iconGraphics = (Graphics2D) g2.create();
        iconGraphics.translate(0, top);
        painter.paint(iconGraphics, icon, iconColor);
        iconGraphics.dispose();

        Font font = font();
        g2.setFont(font);
        FontMetrics metrics = g2.getFontMetrics(font);
        List<String> lines = wrap(message, metrics, availableTextWidth(getWidth()));
        g2.setColor(textColor);
        int textX = icon + gap();
        int lineHeight = metrics.getHeight();
        for (int i = 0; i < lines.size(); i++) {
            int baseline = top + i * (lineHeight + lineGap()) + metrics.getAscent();
            g2.drawString(lines.get(i), textX, baseline);
        }
        g2.dispose();
    }
}
