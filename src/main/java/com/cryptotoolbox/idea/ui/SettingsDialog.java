package com.cryptotoolbox.idea.ui;

import com.cryptotoolbox.idea.crypto.OutputFormat;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

/**
 * Settings dialog opened from the header gear button.
 */
public class SettingsDialog extends DialogWrapper {
    private final Dropdown<OutputFormat> outputDropdown;
    private final Dropdown<String> modeDropdown;
    private final Dropdown<String> paddingDropdown;
    private final JCheckBox rememberCheckBox;

    public SettingsDialog(Project project, ToolboxSettings current) {
        super(project, true);
        setTitle("Crypto Toolbox 设置");
        setOKButtonText("保存");
        setCancelButtonText("取消");

        outputDropdown = new Dropdown<>(List.of(OutputFormat.BASE64, OutputFormat.HEX),
                current.defaultOutputFormat, null);
        modeDropdown = new Dropdown<>(ToolboxSettings.DEFAULT_MODE_OPTIONS, current.defaultMode, null);
        paddingDropdown = new Dropdown<>(ToolboxSettings.DEFAULT_PADDING_OPTIONS, current.defaultPadding, null);
        rememberCheckBox = new JCheckBox("切换算法时保留已输入的内容和参数");
        rememberCheckBox.setOpaque(false);
        rememberCheckBox.setFont(Ui.font(Font.PLAIN, 13.5f));
        rememberCheckBox.setSelected(current.rememberState);
        rememberCheckBox.setFocusable(true);
        init();
    }

    @Override
    protected JComponent createCenterPanel() {
        ToolboxColors.Palette colors = ToolboxColors.palette();
        JPanel root = new JPanel(new GridBagLayout());
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(Ui.s(8), Ui.s(8), Ui.s(10), Ui.s(8)));

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 0;
        gc.gridwidth = 2;
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        gc.insets = new Insets(0, 0, Ui.s(14), 0);
        Ui.ThemedLabel intro = new Ui.ThemedLabel(
                "<html>以下默认值用于首次打开某个算法时。<br>默认输出格式会立即应用到所有算法。</html>",
                Font.PLAIN, 13f, p -> p.textSecondary);
        root.add(intro, gc);

        gc.gridwidth = 1;
        gc.gridy++;
        addRow(root, gc, "默认输出格式", outputDropdown);
        gc.gridy++;
        addRow(root, gc, "默认对称模式", modeDropdown);
        gc.gridy++;
        addRow(root, gc, "默认填充方式", paddingDropdown);

        gc.gridy++;
        gc.gridx = 0;
        gc.gridwidth = 2;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(Ui.s(4), 0, Ui.s(8), 0);
        rememberCheckBox.setForeground(colors.text);
        root.add(rememberCheckBox, gc);

        gc.gridy++;
        gc.insets = new Insets(0, 0, Ui.s(14), 0);
        Ui.ThemedLabel hint = new Ui.ThemedLabel(
                "<html>流模式（CFB / OFB / CTR）固定使用 NoPadding；<br>关闭“保留内容”后，切换算法会清空之前算法的输入与密钥。</html>",
                Font.PLAIN, 12.5f, p -> p.textMuted);
        root.add(hint, gc);

        gc.gridy++;
        gc.insets = new Insets(Ui.s(4), 0, 0, 0);
        Ui.ThemedLabel footer = new Ui.ThemedLabel("Crypto Toolbox 1.0.0 · 所有运算均在本机完成",
                Font.PLAIN, 12f, p -> p.textMuted);
        root.add(footer, gc);
        return root;
    }

    private static void addRow(JPanel root, GridBagConstraints gc, String labelText, JComponent control) {
        gc.gridx = 0;
        gc.gridwidth = 1;
        gc.weightx = 0;
        gc.fill = GridBagConstraints.NONE;
        gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(0, 0, Ui.s(12), Ui.s(18));
        Ui.ThemedLabel label = new Ui.ThemedLabel(labelText + "：", Font.PLAIN, 13.5f, p -> p.text);
        root.add(label, gc);

        gc.gridx = 1;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(0, 0, Ui.s(12), 0);
        root.add(control, gc);
    }

    public ToolboxSettings getResult() {
        ToolboxSettings result = new ToolboxSettings();
        result.defaultOutputFormat = outputDropdown.getSelectedItem() == null
                ? OutputFormat.BASE64 : outputDropdown.getSelectedItem();
        result.defaultMode = ToolboxSettings.sanitizeMode(modeDropdown.getSelectedItem());
        result.defaultPadding = ToolboxSettings.sanitizePadding(paddingDropdown.getSelectedItem());
        result.rememberState = rememberCheckBox.isSelected();
        return result;
    }

    @Override
    public JComponent getPreferredFocusedComponent() {
        return outputDropdown;
    }
}
