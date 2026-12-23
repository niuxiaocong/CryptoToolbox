package com.cryptotoolbox.idea.ui;

import com.cryptotoolbox.idea.crypto.Algorithm;
import com.cryptotoolbox.idea.crypto.AsymmetricCrypto;
import com.cryptotoolbox.idea.crypto.CryptoEngine;
import com.cryptotoolbox.idea.crypto.CryptoException;
import com.cryptotoolbox.idea.crypto.CryptoService;
import com.cryptotoolbox.idea.crypto.KeyEncoding;
import com.cryptotoolbox.idea.crypto.RsaPadding;
import com.cryptotoolbox.idea.crypto.Sm2CipherMode;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.Application;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.HeadlessException;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.security.KeyPair;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Function;

/**
 * The complete Crypto Toolbox tool window content. All Swing components are created and mutated on the EDT;
 * heavyweight crypto operations run on a pooled thread and publish their result through invokeLater.
 */
public class CryptoToolboxPanel extends JPanel implements Disposable, Scrollable {
    private static final Logger LOG = Logger.getInstance(CryptoToolboxPanel.class);

    private final Project project;
    private ToolboxSettings settings;
    private final Map<Algorithm, AlgorithmUiState> states = new EnumMap<>(Algorithm.class);

    private final SidebarPanel sidebar;
    private final HeaderPanel header;
    private final JPanel mainHost;

    private Algorithm currentAlgorithm;
    private JPanel content;
    private long operationToken;
    private boolean disposed;
    private boolean busy;

    // Controls for the currently displayed algorithm.
    private Dropdown<String> modeDropdown;
    private Dropdown<String> paddingDropdown;
    private Dropdown<String> encodingDropdown;
    private Dropdown<String> outputDropdown;
    private Dropdown<String> rsaPaddingDropdown;
    private Dropdown<String> sm2ModeDropdown;
    private Dropdown<String> keySizeDropdown;
    private Dropdown<String> hmacAlgDropdown;
    private Ui.ThemedLabel ivFieldLabel;
    private PasswordField keyField;
    private RoundedTextField ivField;
    private SegmentedControl keySegmented;
    private TextAreaPanel keyArea;
    private TextAreaPanel inputArea;
    private TextAreaPanel outputArea;
    private FlatButton primaryButton;
    private FlatButton secondaryButton;
    private FlatButton keyGenButton;
    private StatusView statusView;

    private boolean keyAreaViewingPublic = true;

    public CryptoToolboxPanel(Project project) {
        super(new BorderLayout());
        this.project = project;
        this.settings = ToolboxSettings.load();
        this.currentAlgorithm = Algorithm.AES;
        setOpaque(false);
        setPreferredSize(new Dimension(Ui.s(780), Ui.s(640)));
        setMinimumSize(new Dimension(Ui.s(520), Ui.s(460)));

        header = new HeaderPanel(this::openSettings);
        sidebar = new SidebarPanel(Algorithm.values(), currentAlgorithm.ordinal(), this::onAlgorithmSelected);
        mainHost = new PalettePanel(new BorderLayout(), p -> p.mainBg);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(sidebar, BorderLayout.WEST);
        body.add(mainHost, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        installShortcuts();
        showAlgorithm(currentAlgorithm);
    }

    private AlgorithmUiState stateFor(Algorithm algorithm) {
        return states.computeIfAbsent(algorithm, a -> AlgorithmUiState.defaults(a, settings));
    }

    // ------------------------------------------------------------ navigation

    private void onAlgorithmSelected(int index) {
        Algorithm[] all = Algorithm.values();
        if (index < 0 || index >= all.length) {
            return;
        }
        Algorithm target = all[index];
        if (target == currentAlgorithm) {
            return;
        }
        saveCurrentState();
        Algorithm previous = currentAlgorithm;
        if (!settings.rememberState) {
            states.remove(previous);
        }
        // Invalidate pending background work from the previous algorithm.
        operationToken++;
        busy = false;
        currentAlgorithm = target;
        showAlgorithm(target);
    }

    private void showAlgorithm(Algorithm algorithm) {
        AlgorithmUiState state = stateFor(algorithm);
        resetControlReferences();

        JPanel panel = new PalettePanel(new GridBagLayout(), p -> p.mainBg);
        panel.setBorder(javax.swing.BorderFactory.createEmptyBorder(Ui.s(22), Ui.s(26), Ui.s(14), Ui.s(26)));
        content = panel;
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.weightx = 1;
        gc.anchor = GridBagConstraints.NORTHWEST;
        gc.insets = new Insets(0, 0, 0, 0);
        int row = 0;

        // Title
        Ui.ThemedLabel title = new Ui.ThemedLabel(algorithm.getTitle(), Font.BOLD, 22f, p -> p.text);
        gc.gridy = row++;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(0, 0, Ui.s(14), 0);
        panel.add(title, gc);

        // Options or an informative hint.
        JComponent options = buildOptions(algorithm);
        gc.gridy = row++;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weighty = 0;
        gc.insets = new Insets(0, 0, Ui.s(18), 0);
        panel.add(options, gc);

        // Asymmetric key section.
        if (algorithm.isAsymmetric()) {
            JPanel keyHeader = buildKeyHeader(algorithm);
            gc.gridy = row++;
            gc.fill = GridBagConstraints.HORIZONTAL;
            gc.weighty = 0;
            gc.insets = new Insets(0, 0, Ui.s(8), 0);
            panel.add(keyHeader, gc);

            keyArea = new TextAreaPanel("", true, true);
            keyArea.setPreferredSize(new Dimension(Ui.s(320), Ui.s(96)));
            keyArea.setMinimumSize(new Dimension(Ui.s(120), Ui.s(64)));
            gc.gridy = row++;
            gc.fill = GridBagConstraints.BOTH;
            gc.weighty = 0.24;
            gc.insets = new Insets(0, 0, Ui.s(16), 0);
            panel.add(keyArea, gc);
        }

        inputArea = new TextAreaPanel(inputPlaceholder(algorithm), true, false);
        outputArea = new TextAreaPanel(outputPlaceholder(algorithm), false, false);

        // Input header + area.
        JPanel inputHeader = sectionHeader("输入内容：", this::clearInput, "清空输入内容");
        gc.gridy = row++;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weighty = 0;
        gc.insets = new Insets(0, 0, Ui.s(8), 0);
        panel.add(inputHeader, gc);

        gc.gridy = row++;
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = algorithm.isAsymmetric() ? 0.38 : 0.5;
        gc.insets = new Insets(0, 0, Ui.s(16), 0);
        panel.add(inputArea, gc);

        // Actions.
        JPanel actions = buildActions(algorithm);
        gc.gridy = row++;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weighty = 0;
        gc.insets = new Insets(0, 0, Ui.s(18), 0);
        panel.add(actions, gc);

        // Output header + area.
        JPanel outputHeader = sectionHeader("输出结果：", this::clearOutput, "清空输出结果");
        gc.gridy = row++;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weighty = 0;
        gc.insets = new Insets(0, 0, Ui.s(8), 0);
        panel.add(outputHeader, gc);

        gc.gridy = row++;
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = algorithm.isAsymmetric() ? 0.38 : 0.5;
        gc.insets = new Insets(0, 0, Ui.s(12), 0);
        panel.add(outputArea, gc);

        // Status.
        statusView = new StatusView();
        gc.gridy = row;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weighty = 0;
        gc.insets = new Insets(Ui.s(2), 0, 0, 0);
        panel.add(statusView, gc);

        restoreState(algorithm, state);
        mainHost.removeAll();
        mainHost.add(panel, BorderLayout.CENTER);
        mainHost.revalidate();
        mainHost.repaint();
    }

    private void resetControlReferences() {
        modeDropdown = null;
        paddingDropdown = null;
        encodingDropdown = null;
        outputDropdown = null;
        rsaPaddingDropdown = null;
        sm2ModeDropdown = null;
        keySizeDropdown = null;
        hmacAlgDropdown = null;
        ivFieldLabel = null;
        keyField = null;
        ivField = null;
        keySegmented = null;
        keyArea = null;
        inputArea = null;
        outputArea = null;
        primaryButton = null;
        secondaryButton = null;
        keyGenButton = null;
        statusView = null;
    }

    // ------------------------------------------------------------ options builders

    private JComponent buildOptions(Algorithm algorithm) {
        switch (algorithm.getKind()) {
            case SYMMETRIC:
                return buildSymmetricOptions(algorithm);
            case ASYMMETRIC:
                return buildAsymmetricOptions(algorithm);
            case HMAC:
                return buildHmacOptions();
            case HASH:
                return buildHint(hashHint(algorithm));
            case CODEC:
            default:
                return buildHint(codecHint(algorithm));
        }
    }

    private JComponent buildSymmetricOptions(Algorithm algorithm) {
        AlgorithmUiState state = stateFor(algorithm);
        JPanel options = new JPanel(new WrapLayout(FlowLayout.LEFT, Ui.s(14), Ui.s(10)));
        options.setOpaque(false);

        modeDropdown = new Dropdown<>(CryptoEngine.supportedModes(algorithm), state.mode, index -> onModeChanged());
        modeDropdown.getAccessibleContext().setAccessibleName("分组模式");
        addOption(options, "模式：", modeDropdown);

        paddingDropdown = new Dropdown<>(CryptoEngine.supportedPaddings(state.mode), state.padding, index -> onPaddingChanged());
        paddingDropdown.getAccessibleContext().setAccessibleName("填充方式");
        addOption(options, "填充：", paddingDropdown);

        keyField = new PasswordField("请输入密钥");
        keyField.setPreferredWidth(240);
        keyField.setText(state.keyText);
        keyField.setShowingText(state.keyVisible);
        addOption(options, "密钥：", keyField);

        ivField = new RoundedTextField("");
        ivField.setPreferredWidth(256);
        ivField.setText(state.ivText);
        ivFieldLabel = addOption(options, "IV：", ivField);
        updateIvFieldForMode(state.mode);

        encodingDropdown = createEncodingDropdown(state.keyEncoding);
        encodingDropdown.setToolTipText("密钥与 IV 的输入编码；解密时同时用于解析密文");
        Ui.ThemedLabel encodingLabel = addOption(options, "编码：", encodingDropdown);
        encodingLabel.setToolTipText("密钥与 IV 的输入编码");
        encodingDropdown.getAccessibleContext().setAccessibleName("密钥与 IV 编码");

        outputDropdown = createOutputDropdown(state.outputFormat);
        outputDropdown.setToolTipText("加密结果的输出编码；解密时按该编码解析密文");
        addOption(options, "输出：", outputDropdown);
        outputDropdown.getAccessibleContext().setAccessibleName("输出格式");
        return options;
    }

    private JComponent buildAsymmetricOptions(Algorithm algorithm) {
        AlgorithmUiState state = stateFor(algorithm);
        JPanel options = new JPanel(new WrapLayout(FlowLayout.LEFT, Ui.s(14), Ui.s(10)));
        options.setOpaque(false);

        if (algorithm == Algorithm.RSA) {
            List<String> keySizes = List.of("1024 位", "2048 位", "3072 位", "4096 位");
            keySizeDropdown = new Dropdown<>(keySizes, state.rsaKeyBits + " 位", null);
            keySizeDropdown.setToolTipText("RSA 密钥长度，在点击“生成密钥对”时生效");
            keySizeDropdown.getAccessibleContext().setAccessibleName("RSA 密钥长度");
            addOption(options, "密钥长度：", keySizeDropdown);

            rsaPaddingDropdown = new Dropdown<>(
                    List.of(RsaPadding.PKCS1.getLabel(), RsaPadding.OAEP_SHA256.getLabel()),
                    state.rsaPadding, null);
            rsaPaddingDropdown.setToolTipText("PKCS#1 v1.5 或 OAEP（SHA-256 + MGF1-SHA-256）");
            rsaPaddingDropdown.getAccessibleContext().setAccessibleName("RSA 填充方式");
            addOption(options, "填充：", rsaPaddingDropdown);
        } else {
            Ui.ThemedLabel curveValue = new Ui.ThemedLabel("sm2p256v1 · 256 位", Font.PLAIN, 13.5f, p -> p.textSecondary);
            curveValue.setBorder(javax.swing.BorderFactory.createEmptyBorder(Ui.s(8), 0, Ui.s(8), 0));
            addOption(options, "曲线：", curveValue);

            sm2ModeDropdown = new Dropdown<>(
                    List.of(Sm2CipherMode.C1C3C2.getLabel(), Sm2CipherMode.C1C2C3.getLabel()),
                    state.sm2Mode, null);
            sm2ModeDropdown.setToolTipText("C1C3C2 为新标准顺序，C1C2C3 用于兼容旧系统");
            sm2ModeDropdown.getAccessibleContext().setAccessibleName("SM2 密文顺序");
            addOption(options, "密文顺序：", sm2ModeDropdown);
        }

        outputDropdown = createOutputDropdown(state.outputFormat);
        outputDropdown.setToolTipText("密文的输出编码；解密时按该编码解析密文");
        addOption(options, "输出：", outputDropdown);
        outputDropdown.getAccessibleContext().setAccessibleName("输出格式");
        return options;
    }

    private JComponent buildHmacOptions() {
        AlgorithmUiState state = stateFor(Algorithm.HMAC);
        JPanel options = new JPanel(new WrapLayout(FlowLayout.LEFT, Ui.s(14), Ui.s(10)));
        options.setOpaque(false);

        hmacAlgDropdown = new Dropdown<>(CryptoEngine.supportedHmacAlgorithms(), state.hmacAlg, null);
        hmacAlgDropdown.getAccessibleContext().setAccessibleName("HMAC 算法");
        addOption(options, "算法：", hmacAlgDropdown);

        keyField = new PasswordField("请输入 HMAC 密钥");
        keyField.setPreferredWidth(240);
        keyField.setText(state.keyText);
        keyField.setShowingText(state.keyVisible);
        addOption(options, "密钥：", keyField);

        encodingDropdown = createEncodingDropdown(state.keyEncoding);
        encodingDropdown.getAccessibleContext().setAccessibleName("密钥编码");
        Ui.ThemedLabel encodingLabel = addOption(options, "编码：", encodingDropdown);
        encodingLabel.setToolTipText("HMAC 密钥的输入编码");

        outputDropdown = createOutputDropdown(state.outputFormat);
        outputDropdown.getAccessibleContext().setAccessibleName("输出格式");
        addOption(options, "输出：", outputDropdown);
        return options;
    }

    private Dropdown<String> createEncodingDropdown(String selected) {
        List<String> options = new ArrayList<>();
        for (KeyEncoding encoding : KeyEncoding.values()) {
            options.add(encoding.getLabel());
        }
        return new Dropdown<>(options, selected, null);
    }

    private Dropdown<String> createOutputDropdown(String selected) {
        return new Dropdown<>(List.of("Base64", "HEX"), selected, null);
    }

    private JComponent buildHint(String text) {
        Ui.ThemedLabel hint = new Ui.ThemedLabel(text, Font.PLAIN, 13f, p -> p.textSecondary);
        hint.setBorder(javax.swing.BorderFactory.createEmptyBorder(Ui.s(2), 0, Ui.s(2), 0));
        return hint;
    }

    private Ui.ThemedLabel addOption(JPanel options, String labelText, JComponent control) {
        JPanel group = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        group.setOpaque(false);
        Ui.ThemedLabel label = new Ui.ThemedLabel(labelText, Font.PLAIN, 13.5f, p -> p.textSecondary);
        group.add(label);
        group.add(Box.createHorizontalStrut(Ui.s(2)));
        group.add(control);
        options.add(group);
        return label;
    }

    private JPanel buildKeyHeader(Algorithm algorithm) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        Ui.ThemedLabel label = new Ui.ThemedLabel("密钥：", Font.BOLD, 14f, p -> p.text);
        keySegmented = new SegmentedControl(new String[]{"公钥", "私钥"},
                keyAreaViewingPublic ? 0 : 1, this::onKeySegmentChanged);
        keySegmented.getAccessibleContext().setAccessibleName("切换查看公钥或私钥");
        left.add(label);
        left.add(Box.createHorizontalStrut(Ui.s(10)));
        left.add(keySegmented);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        FlatButton keyCopyButton = FlatButton.smallSecondary("复制", ToolboxIcons.copy(), this::copyCurrentKey);
        keyCopyButton.setToolTipText("复制当前显示的公钥或私钥");
        keyGenButton = FlatButton.smallSecondary("生成密钥对", ToolboxIcons.key(), this::generateKeyPair);
        keyGenButton.setToolTipText("生成新的 " + algorithm.getDisplayName() + " 密钥对");
        right.add(keyCopyButton);
        right.add(Box.createHorizontalStrut(Ui.s(8)));
        right.add(keyGenButton);

        row.add(left, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    private JPanel sectionHeader(String title, Runnable clearAction, String clearTooltip) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        Ui.ThemedLabel label = new Ui.ThemedLabel(title, Font.BOLD, 14f, p -> p.text);
        FlatButton clearButton = FlatButton.ghost("清空", ToolboxIcons.trash(), clearAction);
        clearButton.setToolTipText(clearTooltip);
        row.add(label, BorderLayout.WEST);
        row.add(clearButton, BorderLayout.EAST);
        return row;
    }

    private JPanel buildActions(Algorithm algorithm) {
        ActionSpec spec = actionSpec(algorithm);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);

        primaryButton = FlatButton.primary(spec.primaryLabel, spec.primaryIcon, this::runPrimary);
        primaryButton.setToolTipText(spec.primaryLabel + "（Ctrl+Enter）");
        actions.add(primaryButton);

        if (spec.hasSecondary) {
            actions.add(Box.createHorizontalStrut(Ui.s(12)));
            secondaryButton = FlatButton.secondary(spec.secondaryLabel, spec.secondaryIcon, this::runSecondary);
            secondaryButton.setToolTipText(spec.secondaryLabel);
            actions.add(secondaryButton);
        }
        actions.add(Box.createHorizontalStrut(Ui.s(14)));
        actions.add(new VerticalDivider(Ui.s(26)));
        actions.add(Box.createHorizontalStrut(Ui.s(14)));

        FlatButton copyButton = FlatButton.secondary("复制结果", ToolboxIcons.copy(), this::copyResult);
        copyButton.setToolTipText("复制输出结果到剪贴板");
        actions.add(copyButton);
        return actions;
    }

    private ActionSpec actionSpec(Algorithm algorithm) {
        switch (algorithm.getKind()) {
            case SYMMETRIC:
            case ASYMMETRIC:
                return new ActionSpec("加密", ToolboxIcons.lock(), "解密", ToolboxIcons.unlock(), true);
            case CODEC:
                if (algorithm == Algorithm.URL_DECODE) {
                    return new ActionSpec("解码", ToolboxIcons.unlock(), "编码", ToolboxIcons.lock(), true);
                }
                return new ActionSpec("编码", ToolboxIcons.lock(), "解码", ToolboxIcons.unlock(), true);
            case HASH:
            case HMAC:
            default:
                return new ActionSpec("计算", ToolboxIcons.sparkle(), "", null, false);
        }
    }

    private String hashHint(Algorithm algorithm) {
        switch (algorithm) {
            case MD5:
                return "不可逆摘要 · 输出 128 位十六进制（32 字符）· 文本按 UTF-8 编码";
            case SHA1:
                return "不可逆摘要 · 输出 160 位十六进制（40 字符）· 文本按 UTF-8 编码";
            case SM3:
                return "国密摘要 · 输出 256 位十六进制（64 字符）· 文本按 UTF-8 编码";
            case SHA256:
            default:
                return "不可逆摘要 · 输出 256 位十六进制（64 字符）· 文本按 UTF-8 编码";
        }
    }

    private String codecHint(Algorithm algorithm) {
        if (algorithm == Algorithm.BASE64) {
            return "标准 Base64（RFC 4648）· 文本按 UTF-8 编码 · 解码时忽略空白并自动补全填充";
        }
        return "表单 URL 编码 · 文本按 UTF-8 编码 · 空格编码为 +，百分号转义格式为 %XX";
    }

    private String inputPlaceholder(Algorithm algorithm) {
        switch (algorithm.getKind()) {
            case SYMMETRIC:
            case ASYMMETRIC:
                return "请输入要加密或解密的内容...";
            case HASH:
                return "请输入要计算摘要的内容...";
            case HMAC:
                return "请输入要计算 HMAC 的内容...";
            case CODEC:
            default:
                return "请输入要编码或解码的内容...";
        }
    }

    private String outputPlaceholder(Algorithm algorithm) {
        switch (algorithm.getKind()) {
            case SYMMETRIC:
            case ASYMMETRIC:
                return "这里将显示加密或解密后的结果...";
            case HASH:
            case HMAC:
                return "这里将显示计算后的结果...";
            case CODEC:
            default:
                return "这里将显示编码或解码后的结果...";
        }
    }

    private String keyPlaceholder(Algorithm algorithm, boolean publicKey) {
        if (algorithm == Algorithm.RSA) {
            return publicKey ? "粘贴 RSA 公钥（PEM / Base64），加密时使用..."
                    : "粘贴 RSA 私钥（PKCS#8 / PKCS#1，PEM / Base64），解密时使用...";
        }
        return publicKey ? "粘贴 SM2 公钥（PEM / Base64 / 04||X||Y），加密时使用..."
                : "粘贴 SM2 私钥（PKCS#8 / SEC1，PEM / Base64 / 32 字节），解密时使用...";
    }

    // ------------------------------------------------------------ state restore / save

    private void restoreState(Algorithm algorithm, AlgorithmUiState state) {
        inputArea.setText(state.inputText);
        outputArea.setText(state.outputText);
        switch (algorithm.getKind()) {
            case SYMMETRIC:
                modeDropdown.setSelectedItem(state.mode);
                paddingDropdown.setItems(CryptoEngine.supportedPaddings(state.mode), state.padding);
                encodingDropdown.setSelectedItem(state.keyEncoding);
                outputDropdown.setSelectedItem(state.outputFormat);
                keyField.setText(state.keyText);
                keyField.setShowingText(state.keyVisible);
                ivField.setText(state.ivText);
                updateIvFieldForMode(state.mode);
                break;
            case ASYMMETRIC:
                if (algorithm == Algorithm.RSA) {
                    if (keySizeDropdown != null) {
                        keySizeDropdown.setSelectedItem(state.rsaKeyBits + " 位");
                    }
                    if (rsaPaddingDropdown != null) {
                        rsaPaddingDropdown.setSelectedItem(state.rsaPadding);
                    }
                } else if (sm2ModeDropdown != null) {
                    sm2ModeDropdown.setSelectedItem(state.sm2Mode);
                }
                if (outputDropdown != null) {
                    outputDropdown.setSelectedItem(state.outputFormat);
                }
                keyAreaViewingPublic = state.viewingPublic;
                keySegmented.setSelectedIndex(keyAreaViewingPublic ? 0 : 1);
                keyArea.setText(keyAreaViewingPublic ? state.publicKey : state.privateKey);
                keyArea.setPlaceholder(keyPlaceholder(algorithm, keyAreaViewingPublic));
                break;
            case HMAC:
                hmacAlgDropdown.setSelectedItem(state.hmacAlg);
                encodingDropdown.setSelectedItem(state.keyEncoding);
                outputDropdown.setSelectedItem(state.outputFormat);
                keyField.setText(state.keyText);
                keyField.setShowingText(state.keyVisible);
                break;
            case HASH:
            case CODEC:
            default:
                break;
        }
        statusView.setStatus(StatusView.Kind.READY, "准备就绪");
    }

    private void saveCurrentState() {
        if (currentAlgorithm == null || content == null) {
            return;
        }
        Algorithm algorithm = currentAlgorithm;
        AlgorithmUiState state = stateFor(algorithm);
        if (inputArea != null) {
            state.inputText = inputArea.getText();
        }
        if (outputArea != null) {
            state.outputText = outputArea.getText();
        }
        switch (algorithm.getKind()) {
            case SYMMETRIC:
                if (modeDropdown != null && modeDropdown.getSelectedItem() != null) {
                    state.mode = modeDropdown.getSelectedItem();
                }
                if (paddingDropdown != null && paddingDropdown.getSelectedItem() != null) {
                    state.padding = paddingDropdown.getSelectedItem();
                }
                if (keyField != null) {
                    state.keyText = keyField.getText();
                    state.keyVisible = keyField.isShowingText();
                }
                if (ivField != null) {
                    state.ivText = ivField.getText();
                }
                if (encodingDropdown != null && encodingDropdown.getSelectedItem() != null) {
                    state.keyEncoding = encodingDropdown.getSelectedItem();
                }
                if (outputDropdown != null && outputDropdown.getSelectedItem() != null) {
                    state.outputFormat = outputDropdown.getSelectedItem();
                }
                break;
            case ASYMMETRIC:
                if (keyArea != null) {
                    if (keyAreaViewingPublic) {
                        state.publicKey = keyArea.getText();
                    } else {
                        state.privateKey = keyArea.getText();
                    }
                }
                state.viewingPublic = keyAreaViewingPublic;
                if (algorithm == Algorithm.RSA) {
                    if (keySizeDropdown != null && keySizeDropdown.getSelectedItem() != null) {
                        state.rsaKeyBits = parseKeyBits(keySizeDropdown.getSelectedItem());
                    }
                    if (rsaPaddingDropdown != null && rsaPaddingDropdown.getSelectedItem() != null) {
                        state.rsaPadding = rsaPaddingDropdown.getSelectedItem();
                    }
                } else if (sm2ModeDropdown != null && sm2ModeDropdown.getSelectedItem() != null) {
                    state.sm2Mode = sm2ModeDropdown.getSelectedItem();
                }
                if (outputDropdown != null && outputDropdown.getSelectedItem() != null) {
                    state.outputFormat = outputDropdown.getSelectedItem();
                }
                break;
            case HMAC:
                if (hmacAlgDropdown != null && hmacAlgDropdown.getSelectedItem() != null) {
                    state.hmacAlg = hmacAlgDropdown.getSelectedItem();
                }
                if (keyField != null) {
                    state.keyText = keyField.getText();
                    state.keyVisible = keyField.isShowingText();
                }
                if (encodingDropdown != null && encodingDropdown.getSelectedItem() != null) {
                    state.keyEncoding = encodingDropdown.getSelectedItem();
                }
                if (outputDropdown != null && outputDropdown.getSelectedItem() != null) {
                    state.outputFormat = outputDropdown.getSelectedItem();
                }
                break;
            case HASH:
            case CODEC:
            default:
                break;
        }
    }

    private static int parseKeyBits(String label) {
        if (label == null) {
            return 2048;
        }
        try {
            int bits = Integer.parseInt(label.replace("位", "").trim());
            return bits == 1024 || bits == 2048 || bits == 3072 || bits == 4096 ? bits : 2048;
        } catch (NumberFormatException e) {
            return 2048;
        }
    }

    // ------------------------------------------------------------ dynamic option callbacks

    private void onModeChanged() {
        if (modeDropdown == null || paddingDropdown == null || currentAlgorithm == null || !currentAlgorithm.isSymmetric()) {
            return;
        }
        AlgorithmUiState state = stateFor(currentAlgorithm);
        String newMode = modeDropdown.getSelectedItem();
        if (newMode == null) {
            return;
        }
        String previousPadding = paddingDropdown.getSelectedItem();
        boolean previousWasBlock = ToolboxSettings.isBlockMode(state.mode);
        if (ToolboxSettings.isBlockMode(newMode)) {
            String preferred = previousWasBlock && previousPadding != null ? previousPadding : state.lastBlockPadding;
            paddingDropdown.setItems(CryptoEngine.supportedPaddings(newMode), preferred);
            String selected = paddingDropdown.getSelectedItem();
            state.lastBlockPadding = selected == null ? CryptoEngine.PAD_PKCS5 : selected;
        } else {
            paddingDropdown.setItems(CryptoEngine.supportedPaddings(newMode), CryptoEngine.PAD_NONE);
        }
        state.mode = newMode;
        state.padding = paddingDropdown.getSelectedItem();
        updateIvFieldForMode(newMode);
    }

    private void onPaddingChanged() {
        if (paddingDropdown == null || currentAlgorithm == null || !currentAlgorithm.isSymmetric()) {
            return;
        }
        String padding = paddingDropdown.getSelectedItem();
        if (padding == null) {
            return;
        }
        AlgorithmUiState state = stateFor(currentAlgorithm);
        state.padding = padding;
        if (ToolboxSettings.isBlockMode(state.mode)) {
            state.lastBlockPadding = padding;
        }
    }

    private void updateIvFieldForMode(String mode) {
        if (ivField == null || currentAlgorithm == null) {
            return;
        }
        boolean ecb = CryptoEngine.MODE_ECB.equals(mode);
        String label = CryptoEngine.ivLabel(mode);
        if (ivFieldLabel != null) {
            ivFieldLabel.setText(label + "：");
        }
        ivField.setEnabled(!ecb);
        if (ecb) {
            ivField.setPlaceholder("ECB 模式无需 IV");
            ivField.setToolTipText("ECB 模式不使用 IV");
        } else {
            int length = CryptoEngine.ivLength(currentAlgorithm, mode);
            ivField.setPlaceholder("留空自动生成 " + label + " 并拼接在密文前");
            ivField.setToolTipText(label + " 长度 " + length + " 字节：留空时加密会随机生成并拼接在密文前，解密时自动从密文前读取");
        }
        ivField.repaint();
    }

    private void onKeySegmentChanged(int index) {
        if (currentAlgorithm == null || !currentAlgorithm.isAsymmetric() || keyArea == null) {
            return;
        }
        boolean showPublic = index == 0;
        if (keyAreaViewingPublic == showPublic) {
            return;
        }
        AlgorithmUiState state = stateFor(currentAlgorithm);
        String currentText = keyArea.getText();
        if (keyAreaViewingPublic) {
            state.publicKey = currentText;
        } else {
            state.privateKey = currentText;
        }
        keyAreaViewingPublic = showPublic;
        state.viewingPublic = showPublic;
        keyArea.setText(showPublic ? state.publicKey : state.privateKey);
        keyArea.setPlaceholder(keyPlaceholder(currentAlgorithm, showPublic));
    }

    // ------------------------------------------------------------ actions

    private void installShortcuts() {
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK), "crypto.runPrimary");
        getActionMap().put("crypto.runPrimary", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                runPrimary();
            }
        });
    }

    private void runPrimary() {
        if (busy) {
            return;
        }
        runOperation(true);
    }

    private void runSecondary() {
        if (busy) {
            return;
        }
        runOperation(false);
    }

    private void runOperation(boolean primary) {
        if (busy || currentAlgorithm == null || inputArea == null) {
            return;
        }
        saveCurrentState();
        Algorithm algorithm = currentAlgorithm;
        AlgorithmUiState state = stateFor(algorithm);
        String input = state.inputText == null ? "" : state.inputText;
        if (input.trim().isEmpty()) {
            missingInput(algorithm);
            return;
        }

        boolean decodeAction = false;
        if (algorithm.getKind() == Algorithm.Kind.CODEC) {
            decodeAction = algorithm == Algorithm.URL_DECODE ? primary : !primary;
        }

        final boolean decode = decodeAction;
        String busyText;
        Callable<TaskResult> callable;
        switch (algorithm.getKind()) {
            case SYMMETRIC: {
                final boolean encrypt = primary;
                final boolean autoIv = !CryptoEngine.MODE_ECB.equals(state.mode)
                        && (state.ivText == null || state.ivText.isEmpty());
                final String ivLabel = CryptoEngine.ivLabel(state.mode);
                busyText = encrypt ? "正在加密…" : "正在解密…";
                callable = () -> {
                    if (encrypt) {
                        String result = CryptoService.symmetricEncrypt(algorithm, state.mode, state.padding,
                                state.keyText, state.keyEncoding, state.ivText, input, state.outputFormat);
                        String message = "加密成功 · 已输出 " + result.length() + " 个字符（" + state.outputFormat + "）";
                        if (autoIv) {
                            message += " · 已自动生成 " + ivLabel + " 并拼接在密文前";
                        }
                        return new TaskResult(result, message);
                    }
                    String result = CryptoService.symmetricDecrypt(algorithm, state.mode, state.padding,
                            state.keyText, state.keyEncoding, state.ivText, input, state.outputFormat);
                    return new TaskResult(result, "解密成功 · 已恢复 " + result.length() + " 个字符");
                };
                break;
            }
            case ASYMMETRIC: {
                final boolean encrypt = primary;
                busyText = encrypt ? "正在加密…" : "正在解密…";
                callable = () -> {
                    String result;
                    if (algorithm == Algorithm.RSA) {
                        result = encrypt
                                ? CryptoService.rsaEncrypt(input, state.publicKey, state.rsaPadding, state.outputFormat)
                                : CryptoService.rsaDecrypt(input, state.privateKey, state.rsaPadding, state.outputFormat);
                    } else {
                        result = encrypt
                                ? CryptoService.sm2Encrypt(input, state.publicKey, state.sm2Mode, state.outputFormat)
                                : CryptoService.sm2Decrypt(input, state.privateKey, state.sm2Mode, state.outputFormat);
                    }
                    String label = algorithm.getDisplayName();
                    if (encrypt) {
                        return new TaskResult(result, label + " 加密成功 · 已输出 " + result.length()
                                + " 个字符（" + state.outputFormat + "）");
                    }
                    return new TaskResult(result, label + " 解密成功 · 已恢复 " + result.length() + " 个字符");
                };
                break;
            }
            case HASH: {
                busyText = "正在计算摘要…";
                callable = () -> {
                    String result = CryptoService.digest(algorithm, input);
                    return new TaskResult(result, algorithm.getDisplayName() + " 摘要计算完成 · 输出 "
                            + result.length() + " 个十六进制字符（HEX）");
                };
                break;
            }
            case HMAC: {
                busyText = "正在计算 HMAC…";
                callable = () -> {
                    String result = CryptoService.hmac(state.hmacAlg, state.keyText, state.keyEncoding,
                            input, state.outputFormat);
                    return new TaskResult(result, state.hmacAlg + " 计算完成 · 输出 " + result.length()
                            + " 个字符（" + state.outputFormat + "）");
                };
                break;
            }
            case CODEC:
            default: {
                busyText = decode ? "正在解码…" : "正在编码…";
                callable = () -> {
                    String result;
                    if (algorithm == Algorithm.BASE64) {
                        result = decode ? CryptoService.base64Decode(input) : CryptoService.base64Encode(input);
                        return new TaskResult(result, (decode ? "Base64 解码成功" : "Base64 编码成功")
                                + " · 输出 " + result.length() + " 个字符");
                    }
                    result = decode ? CryptoService.urlDecode(input) : CryptoService.urlEncode(input);
                    return new TaskResult(result, (decode ? "URL 解码成功" : "URL 编码成功")
                            + " · 输出 " + result.length() + " 个字符");
                };
                break;
            }
        }

        executeAsync(algorithm, busyText, callable);
    }

    private void executeAsync(Algorithm algorithm, String busyText, Callable<TaskResult> callable) {
        busy = true;
        setActionButtonsEnabled(false);
        if (statusView != null) {
            statusView.setStatus(StatusView.Kind.BUSY, busyText);
        }
        final long token = ++operationToken;
        Runnable worker = () -> {
            try {
                TaskResult result = callable.call();
                SwingUtilities.invokeLater(() -> completeOperation(token, algorithm, result));
            } catch (CryptoException e) {
                SwingUtilities.invokeLater(() -> failOperation(token, algorithm, e.getMessage()));
            } catch (Throwable t) {
                LOG.warn("Crypto Toolbox operation failed", t);
                SwingUtilities.invokeLater(() -> failOperation(token, algorithm, "操作失败，请检查输入内容和参数后重试"));
            }
        };
        runInBackground(worker);
    }

    private void completeOperation(long token, Algorithm algorithm, TaskResult result) {
        if (disposed || token != operationToken || algorithm != currentAlgorithm) {
            return;
        }
        busy = false;
        setActionButtonsEnabled(true);
        if (outputArea != null) {
            outputArea.setText(result.output);
        }
        stateFor(algorithm).outputText = result.output;
        if (statusView != null) {
            statusView.setStatus(StatusView.Kind.SUCCESS, result.successMessage);
        }
    }

    private void failOperation(long token, Algorithm algorithm, String message) {
        if (disposed || token != operationToken || algorithm != currentAlgorithm) {
            return;
        }
        busy = false;
        setActionButtonsEnabled(true);
        if (outputArea != null) {
            outputArea.setText("");
        }
        stateFor(algorithm).outputText = "";
        if (statusView != null) {
            statusView.setStatus(StatusView.Kind.ERROR, message == null || message.isEmpty()
                    ? "操作失败，请检查输入内容和参数" : message);
        }
    }

    private void generateKeyPair() {
        if (busy || currentAlgorithm == null || !currentAlgorithm.isAsymmetric() || keyArea == null) {
            return;
        }
        saveCurrentState();
        final Algorithm algorithm = currentAlgorithm;
        final int keyBits = algorithm == Algorithm.RSA ? parseKeyBits(stateFor(algorithm).rsaKeyBits + " 位") : 256;
        busy = true;
        setActionButtonsEnabled(false);
        if (statusView != null) {
            statusView.setStatus(StatusView.Kind.BUSY, "正在生成 " + algorithm.getDisplayName() + " 密钥对…");
        }
        final long token = ++operationToken;
        Runnable worker = () -> {
            try {
                KeyPair pair = algorithm == Algorithm.RSA
                        ? AsymmetricCrypto.generateRsaKeyPair(keyBits)
                        : AsymmetricCrypto.generateSm2KeyPair();
                KeyGenResult result = new KeyGenResult(AsymmetricCrypto.encodePublicKey(pair.getPublic()),
                        AsymmetricCrypto.encodePrivateKey(pair.getPrivate()));
                SwingUtilities.invokeLater(() -> completeKeyGeneration(token, algorithm, result));
            } catch (CryptoException e) {
                SwingUtilities.invokeLater(() -> failKeyGeneration(token, algorithm, e.getMessage()));
            } catch (Throwable t) {
                LOG.warn("Crypto Toolbox key generation failed", t);
                SwingUtilities.invokeLater(() -> failKeyGeneration(token, algorithm, "密钥对生成失败，请稍后重试"));
            }
        };
        runInBackground(worker);
    }

    private void completeKeyGeneration(long token, Algorithm algorithm, KeyGenResult result) {
        if (disposed || token != operationToken || algorithm != currentAlgorithm) {
            return;
        }
        busy = false;
        setActionButtonsEnabled(true);
        AlgorithmUiState state = stateFor(algorithm);
        state.publicKey = result.publicKey;
        state.privateKey = result.privateKey;
        state.viewingPublic = true;
        keyAreaViewingPublic = true;
        if (keySegmented != null) {
            keySegmented.setSelectedIndex(0);
        }
        if (keyArea != null) {
            keyArea.setText(result.publicKey);
            keyArea.setPlaceholder(keyPlaceholder(algorithm, true));
        }
        if (statusView != null) {
            statusView.setStatus(StatusView.Kind.SUCCESS, "密钥对已生成 · 已填入公钥，切换到“私钥”可查看并复制");
        }
    }

    private void failKeyGeneration(long token, Algorithm algorithm, String message) {
        if (disposed || token != operationToken || algorithm != currentAlgorithm) {
            return;
        }
        busy = false;
        setActionButtonsEnabled(true);
        if (statusView != null) {
            statusView.setStatus(StatusView.Kind.ERROR, message == null || message.isEmpty()
                    ? "密钥对生成失败" : message);
        }
    }

    private void setActionButtonsEnabled(boolean enabled) {
        if (primaryButton != null) {
            primaryButton.setEnabled(enabled);
        }
        if (secondaryButton != null) {
            secondaryButton.setEnabled(enabled);
        }
        if (keyGenButton != null) {
            keyGenButton.setEnabled(enabled);
        }
    }

    private void runInBackground(Runnable worker) {
        Application application = ApplicationManager.getApplication();
        if (application != null) {
            application.executeOnPooledThread(worker);
        } else {
            Thread thread = new Thread(worker, "CryptoToolbox-Worker");
            thread.setDaemon(true);
            thread.start();
        }
    }

    private void missingInput(Algorithm algorithm) {
        String message;
        switch (algorithm.getKind()) {
            case SYMMETRIC:
            case ASYMMETRIC:
                message = "请输入要加密或解密的内容";
                break;
            case HASH:
                message = "请输入要计算摘要的内容";
                break;
            case HMAC:
                message = "请输入要计算 HMAC 的内容";
                break;
            case CODEC:
            default:
                message = "请输入要编码或解码的内容";
                break;
        }
        if (statusView != null) {
            statusView.setStatus(StatusView.Kind.ERROR, message);
        }
        if (inputArea != null) {
            inputArea.getTextArea().requestFocusInWindow();
        }
    }

    private void clearInput() {
        if (inputArea == null) {
            return;
        }
        inputArea.setText("");
        if (currentAlgorithm != null) {
            stateFor(currentAlgorithm).inputText = "";
        }
        if (statusView != null) {
            statusView.setStatus(StatusView.Kind.READY, "准备就绪");
        }
        inputArea.getTextArea().requestFocusInWindow();
    }

    private void clearOutput() {
        if (outputArea == null) {
            return;
        }
        outputArea.setText("");
        if (currentAlgorithm != null) {
            stateFor(currentAlgorithm).outputText = "";
        }
        if (statusView != null) {
            statusView.setStatus(StatusView.Kind.READY, "准备就绪");
        }
    }

    private void copyResult() {
        if (outputArea == null) {
            return;
        }
        String text = outputArea.getText();
        if (text == null || text.isEmpty()) {
            if (statusView != null && statusView.getKind() != StatusView.Kind.ERROR) {
                statusView.setStatus(StatusView.Kind.WARN, "暂无可复制的结果");
            }
            return;
        }
        copyToClipboard(text, "已复制到剪贴板");
    }

    private void copyCurrentKey() {
        if (currentAlgorithm == null || !currentAlgorithm.isAsymmetric() || keyArea == null) {
            return;
        }
        saveCurrentState();
        AlgorithmUiState state = stateFor(currentAlgorithm);
        String text = keyAreaViewingPublic ? state.publicKey : state.privateKey;
        String label = keyAreaViewingPublic ? "公钥" : "私钥";
        if (text == null || text.isEmpty()) {
            if (statusView != null && statusView.getKind() != StatusView.Kind.ERROR) {
                statusView.setStatus(StatusView.Kind.WARN, "暂无可复制的" + label);
            }
            return;
        }
        copyToClipboard(text, label + "已复制到剪贴板");
    }

    private void copyToClipboard(String text, String successMessage) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
            if (statusView != null) {
                statusView.setStatus(StatusView.Kind.SUCCESS, successMessage);
            }
        } catch (IllegalStateException | HeadlessException e) {
            if (statusView != null) {
                statusView.setStatus(StatusView.Kind.ERROR, "复制失败：剪贴板暂时不可用，请重试");
            }
        }
    }

    private void openSettings() {
        if (busy) {
            if (statusView != null) {
                statusView.setStatus(StatusView.Kind.WARN, "请等待当前操作完成后再修改设置");
            }
            return;
        }
        saveCurrentState();
        SettingsDialog dialog = new SettingsDialog(project, settings);
        if (!dialog.showAndGet()) {
            return;
        }
        ToolboxSettings updated = dialog.getResult();
        boolean outputChanged = updated.defaultOutputFormat != settings.defaultOutputFormat;
        settings = updated;
        settings.save();
        if (outputChanged) {
            for (AlgorithmUiState state : states.values()) {
                state.outputFormat = settings.defaultOutputFormat.getLabel();
            }
            if (outputDropdown != null) {
                outputDropdown.setSelectedItem(settings.defaultOutputFormat.getLabel());
            }
        }
        if (!settings.rememberState && currentAlgorithm != null) {
            Algorithm keep = currentAlgorithm;
            states.keySet().removeIf(algorithm -> algorithm != keep);
        }
        if (statusView != null) {
            statusView.setStatus(StatusView.Kind.READY, "设置已保存");
        }
    }

    @Override
    public void dispose() {
        disposed = true;
        operationToken++;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Ui.prepare((Graphics2D) g.create());
        g2.setColor(ToolboxColors.palette().bg);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }

    // Scrollable: when the IDE puts the tool window content into a viewport, always fit its bounds
    // instead of requesting the component's preferred height (keeps content visible on small screens).
    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return Ui.s(24);
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return Math.max(Ui.s(40), (orientation == SwingConstants.HORIZONTAL ? visibleRect.width : visibleRect.height) - Ui.s(40));
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return true;
    }

    // ------------------------------------------------------------ small helpers

    private static final class TaskResult {
        final String output;
        final String successMessage;

        TaskResult(String output, String successMessage) {
            this.output = output;
            this.successMessage = successMessage;
        }
    }

    private static final class KeyGenResult {
        final String publicKey;
        final String privateKey;

        KeyGenResult(String publicKey, String privateKey) {
            this.publicKey = publicKey;
            this.privateKey = privateKey;
        }
    }

    private static final class ActionSpec {
        final String primaryLabel;
        final ToolboxIcons.Painter primaryIcon;
        final String secondaryLabel;
        final ToolboxIcons.Painter secondaryIcon;
        final boolean hasSecondary;

        ActionSpec(String primaryLabel, ToolboxIcons.Painter primaryIcon, String secondaryLabel,
                   ToolboxIcons.Painter secondaryIcon, boolean hasSecondary) {
            this.primaryLabel = primaryLabel;
            this.primaryIcon = primaryIcon;
            this.secondaryLabel = secondaryLabel;
            this.secondaryIcon = secondaryIcon;
            this.hasSecondary = hasSecondary;
        }
    }

    private static final class PalettePanel extends JPanel {
        private final Function<ToolboxColors.Palette, Color> backgroundFunction;

        PalettePanel(LayoutManager layout, Function<ToolboxColors.Palette, Color> backgroundFunction) {
            super(layout);
            this.backgroundFunction = backgroundFunction;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(backgroundFunction.apply(ToolboxColors.palette()));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }

    private static final class VerticalDivider extends JComponent {
        VerticalDivider(int height) {
            setPreferredSize(new Dimension(1, height));
            setMinimumSize(new Dimension(1, height));
            setMaximumSize(new Dimension(1, height));
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(ToolboxColors.palette().border);
            g.fillRect(0, 0, 1, getHeight());
        }
    }
}
