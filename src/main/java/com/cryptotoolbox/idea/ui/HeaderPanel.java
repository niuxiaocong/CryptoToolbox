package com.cryptotoolbox.idea.ui;

import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

/**
 * Product header: shield logo, title, subtitle and settings button.
 */
public class HeaderPanel extends JPanel {
    private static final String TITLE = "Crypto Toolbox";
    private static final String SUBTITLE = "常用加解密工具，快速、便捷、安全";

    private final FlatButton settingsButton;

    public HeaderPanel(Runnable onSettings) {
        super(null);
        setOpaque(false);
        settingsButton = FlatButton.iconButton(ToolboxIcons.gear(), 21, 34, "设置", onSettings);
        settingsButton.getAccessibleContext().setAccessibleName("Crypto Toolbox 设置");
        add(settingsButton);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(Ui.s(480), Ui.s(88));
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(Ui.s(320), Ui.s(88));
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, Ui.s(88));
    }

    @Override
    public void doLayout() {
        int side = settingsButton.getPreferredSize().width;
        int x = getWidth() - Ui.s(16) - side;
        int y = (getHeight() - side) / 2;
        settingsButton.setBounds(x, y, side, side);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Ui.prepare((Graphics2D) g.create());
        ToolboxColors.Palette colors = ToolboxColors.palette();
        int width = getWidth();
        int height = getHeight();
        g2.setColor(colors.bg);
        g2.fillRect(0, 0, width, height);
        g2.setColor(colors.divider);
        g2.fillRect(0, height - 1, width, 1);

        int shieldW = Ui.s(50);
        int shieldH = Ui.s(56);
        int shieldX = Ui.s(28);
        int shieldY = (height - shieldH) / 2 - 1;
        ToolboxIcons.paintShieldLogo(g2, shieldX, shieldY, shieldW, shieldH);

        int textX = Ui.s(94);
        int maxTextWidth = Math.max(0, width - textX - Ui.s(64));
        Font titleFont = Ui.font(Font.BOLD, 22f);
        Font subtitleFont = Ui.font(Font.PLAIN, 13.5f);
        FontMetrics titleMetrics = g2.getFontMetrics(titleFont);
        FontMetrics subtitleMetrics = g2.getFontMetrics(subtitleFont);
        int gap = Ui.s(2);
        int totalHeight = titleMetrics.getHeight() + gap + subtitleMetrics.getHeight();
        int top = (height - totalHeight) / 2 - 1;

        g2.setFont(titleFont);
        g2.setColor(colors.text);
        g2.drawString(Ui.ellipsize(TITLE, titleMetrics, maxTextWidth), textX, top + titleMetrics.getAscent());

        g2.setFont(subtitleFont);
        g2.setColor(colors.textSecondary);
        int subtitleBaseline = top + titleMetrics.getHeight() + gap + subtitleMetrics.getAscent();
        g2.drawString(Ui.ellipsize(SUBTITLE, subtitleMetrics, maxTextWidth), textX, subtitleBaseline);
        g2.dispose();
    }
}
