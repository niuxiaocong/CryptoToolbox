package com.cryptotoolbox.idea.ui;

import com.cryptotoolbox.idea.crypto.Algorithm;
import com.cryptotoolbox.idea.crypto.CryptoEngine;
import com.cryptotoolbox.idea.crypto.KeyEncoding;
import com.cryptotoolbox.idea.crypto.RsaPadding;
import com.cryptotoolbox.idea.crypto.Sm2CipherMode;

import java.util.List;

/**
 * Per-algorithm form state. Kept in memory so switching sidebar entries preserves inputs and output.
 */
public final class AlgorithmUiState {
    // Symmetric
    public String mode = "CBC";
    public String padding = CryptoEngine.PAD_PKCS5;
    public String lastBlockPadding = CryptoEngine.PAD_PKCS5;
    public String keyText = "";
    public String ivText = "";
    public String keyEncoding = KeyEncoding.TEXT.getLabel();
    public String outputFormat = "Base64";
    public boolean keyVisible = false;

    // Shared input/output
    public String inputText = "";
    public String outputText = "";

    // RSA / SM2
    public int rsaKeyBits = 2048;
    public String rsaPadding = RsaPadding.PKCS1.getLabel();
    public String sm2Mode = Sm2CipherMode.C1C3C2.getLabel();
    public String publicKey = "";
    public String privateKey = "";
    public boolean viewingPublic = true;

    // HMAC
    public String hmacAlg = "HmacSHA256";

    public static AlgorithmUiState defaults(Algorithm algorithm, ToolboxSettings settings) {
        AlgorithmUiState state = new AlgorithmUiState();
        state.outputFormat = settings.defaultOutputFormat.getLabel();
        if (algorithm.isSymmetric()) {
            List<String> modes = CryptoEngine.supportedModes(algorithm);
            String mode = modes.contains(settings.defaultMode) ? settings.defaultMode
                    : modes.contains("CBC") ? "CBC" : modes.get(0);
            state.mode = mode;
            List<String> paddings = CryptoEngine.supportedPaddings(mode);
            if (ToolboxSettings.isBlockMode(mode)) {
                state.padding = paddings.contains(settings.defaultPadding)
                        ? settings.defaultPadding : CryptoEngine.PAD_PKCS5;
                state.lastBlockPadding = state.padding;
            } else {
                state.padding = CryptoEngine.PAD_NONE;
                state.lastBlockPadding = ToolboxSettings.isBlockPadding(settings.defaultPadding)
                        ? settings.defaultPadding : CryptoEngine.PAD_PKCS5;
            }
        }
        return state;
    }
}
