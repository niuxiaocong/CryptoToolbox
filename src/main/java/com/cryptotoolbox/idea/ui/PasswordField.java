package com.cryptotoolbox.idea.ui;

import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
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
 * Rounded password input with an inline eye toggle. Text is masked by default and the toggle
 * switches between bullets and plain text without changing the value.
 */
public class PasswordField extends JPanel {
    private final PlaceholderPasswordField field;
    private final FlatButton toggleButton;
    private boolean showText;
    private int preferredWidth = 260;

    public PasswordField(String placeholder) {
        super(null);
        setOpaque(false);
        field = new PlaceholderPasswordField(placeholder);
        field.setEchoChar('•');
        field.getAccessibleContext().setAccessibleName("密钥");
        toggleButton = FlatButton.iconButton(ToolboxIcons.eyeOff(), 17, 30, "显示密钥", this::toggleVisibility);
        toggleButton.setFocusable(false);
        add(field);
        add(toggleButton);

        FocusAdapter focusListener = new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                repaint();
            }
        };
        field.addFocusListener(focusListener);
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
        field.addMouseListener(hoverListener);
    }

    public String getText() {
        char[] password = field.getPassword();
        return password == null ? "" : new String(password);
    }

    public void setText(String text) {
        field.setText(text == null ? "" : text);
        field.setCaretPosition(0);
        repaint();
    }

    public JPasswordField getField() {
        return field;
    }

    public boolean isShowingText() {
        return showText;
    }

    public void setShowingText(boolean showText) {
        this.showText = showText;
        field.setEchoChar(showText ? (char) 0 : '•');
        toggleButton.setIconPainter(showText ? ToolboxIcons.eye() : ToolboxIcons.eyeOff());
        toggleButton.setToolTipText(showText ? "隐藏密钥" : "显示密钥");
        field.repaint();
    }

    private void toggleVisibility() {
        if (!isEnabled()) {
            return;
        }
        setShowingText(!showText);
        field.requestFocusInWindow();
    }

    public void setPlaceholder(String placeholder) {
        field.setPlaceholder(placeholder);
    }

    public void setPreferredWidth(int preferredWidth) {
        this.preferredWidth = preferredWidth;
        revalidate();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        field.setEnabled(enabled);
        toggleButton.setEnabled(enabled);
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(Ui.s(preferredWidth), Ui.s(34));
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(Ui.s(120), Ui.s(34));
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    public void doLayout() {
        int width = getWidth();
        int height = getHeight();
        field.setBounds(0, 0, width, height);
        int side = Ui.s(30);
        toggleButton.setBounds(width - Ui.s(34), (height - side) / 2, side, side);
    }

    @Override
    protected void paintComponent(Graphics g) {
        ToolboxColors.Palette colors = ToolboxColors.palette();
        boolean enabled = isEnabled();
        boolean focused = enabled && (field.hasFocus() || toggleButton.isFocusOwner());
        boolean hover = enabled && getMousePosition(true) != null;
        Graphics2D g2 = Ui.prepare((Graphics2D) g.create());
        Color bg = enabled ? colors.inputBg : colors.inputDisabledBg;
        Color outline = !enabled ? colors.border : focused ? colors.accent : hover ? colors.borderStrong : colors.border;
        Ui.fillRound(g2, 0, 0, getWidth(), getHeight(), Ui.s(6), bg);
        g2.setStroke(new BasicStroke(focused ? 1.4f : 1f));
        Ui.outlineRound(g2, 0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, Ui.s(6), outline);
        g2.dispose();
    }

    private static final class PlaceholderPasswordField extends JPasswordField {
        private String placeholder;

        PlaceholderPasswordField(String placeholder) {
            this.placeholder = placeholder;
            setOpaque(false);
            setFont(Ui.font(Font.PLAIN, 13.5f));
            setBorder(new EmptyBorder(Ui.s(8), Ui.s(12), Ui.s(8), Ui.s(40)));
        }

        void setPlaceholder(String placeholder) {
            this.placeholder = placeholder;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            ToolboxColors.Palette colors = ToolboxColors.palette();
            boolean enabled = isEnabled();
            setForeground(enabled ? colors.text : colors.textMuted);
            setCaretColor(colors.text);
            setSelectionColor(colors.selectionBg);
            setSelectedTextColor(colors.selectionText);
            setDisabledTextColor(colors.textMuted);
            super.paintComponent(g);

            char[] password = getPassword();
            if ((password == null || password.length == 0) && placeholder != null && !placeholder.isEmpty()) {
                Graphics2D g2 = Ui.prepare((Graphics2D) g.create());
                g2.setFont(getFont());
                FontMetrics metrics = g2.getFontMetrics(getFont());
                java.awt.Insets insets = getInsets();
                int available = getWidth() - insets.left - insets.right;
                int baseline = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
                g2.setColor(colors.placeholder);
                g2.drawString(Ui.ellipsize(placeholder, metrics, available), insets.left, baseline);
                g2.dispose();
            }
        }
    }
}
