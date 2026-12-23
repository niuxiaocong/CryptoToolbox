package com.cryptotoolbox.idea.ui;

import com.cryptotoolbox.idea.crypto.CryptoEngine;
import com.cryptotoolbox.idea.crypto.OutputFormat;
import com.intellij.ide.util.PropertiesComponent;

import java.util.List;

/**
 * Persisted user preferences, stored in the IDE configuration directory.
 */
public final class ToolboxSettings {
    private static final String PREFIX = "cryptotoolbox.settings.";
    private static final String KEY_OUTPUT_FORMAT = PREFIX + "defaultOutputFormat";
    private static final String KEY_DEFAULT_MODE = PREFIX + "defaultMode";
    private static final String KEY_DEFAULT_PADDING = PREFIX + "defaultPadding";
    private static final String KEY_REMEMBER_STATE = PREFIX + "rememberState";

    public static final List<String> DEFAULT_MODE_OPTIONS = List.of("CBC", "ECB", "CFB", "OFB", "CTR");
    public static final List<String> DEFAULT_PADDING_OPTIONS =
            List.of(CryptoEngine.PAD_PKCS5, CryptoEngine.PAD_PKCS7, CryptoEngine.PAD_ZERO, CryptoEngine.PAD_NONE);

    public OutputFormat defaultOutputFormat = OutputFormat.BASE64;
    public String defaultMode = "CBC";
    public String defaultPadding = CryptoEngine.PAD_PKCS5;
    public boolean rememberState = true;

    public static ToolboxSettings load() {
        ToolboxSettings settings = new ToolboxSettings();
        try {
            PropertiesComponent properties = PropertiesComponent.getInstance();
            settings.defaultOutputFormat = OutputFormat.fromLabelOrDefault(
                    properties.getValue(KEY_OUTPUT_FORMAT, OutputFormat.BASE64.getLabel()), OutputFormat.BASE64);
            settings.rememberState = properties.getBoolean(KEY_REMEMBER_STATE, true);
            settings.defaultMode = sanitizeMode(properties.getValue(KEY_DEFAULT_MODE, "CBC"));
            settings.defaultPadding = sanitizePadding(properties.getValue(KEY_DEFAULT_PADDING, CryptoEngine.PAD_PKCS5));
        } catch (Throwable ignored) {
            // Headless or very early startup: fall back to defaults.
        }
        return settings;
    }

    public void save() {
        try {
            PropertiesComponent properties = PropertiesComponent.getInstance();
            properties.setValue(KEY_OUTPUT_FORMAT, defaultOutputFormat.getLabel());
            properties.setValue(KEY_DEFAULT_MODE, defaultMode);
            properties.setValue(KEY_DEFAULT_PADDING, defaultPadding);
            properties.setValue(KEY_REMEMBER_STATE, Boolean.toString(rememberState));
        } catch (Throwable ignored) {
            // Ignore persistence failures; the in-memory settings still apply.
        }
    }

    public ToolboxSettings copy() {
        ToolboxSettings copy = new ToolboxSettings();
        copy.defaultOutputFormat = defaultOutputFormat;
        copy.defaultMode = defaultMode;
        copy.defaultPadding = defaultPadding;
        copy.rememberState = rememberState;
        return copy;
    }

    public static String sanitizeMode(String mode) {
        if (mode != null) {
            for (String option : DEFAULT_MODE_OPTIONS) {
                if (option.equalsIgnoreCase(mode.trim())) {
                    return option;
                }
            }
        }
        return "CBC";
    }

    public static String sanitizePadding(String padding) {
        if (padding != null) {
            for (String option : DEFAULT_PADDING_OPTIONS) {
                if (option.equalsIgnoreCase(padding.trim())) {
                    return option;
                }
            }
        }
        return CryptoEngine.PAD_PKCS5;
    }

    public static boolean isBlockMode(String mode) {
        return CryptoEngine.MODE_CBC.equals(mode) || CryptoEngine.MODE_ECB.equals(mode);
    }

    public static boolean isBlockPadding(String padding) {
        return CryptoEngine.PAD_PKCS5.equals(padding) || CryptoEngine.PAD_PKCS7.equals(padding)
                || CryptoEngine.PAD_ZERO.equals(padding);
    }
}
