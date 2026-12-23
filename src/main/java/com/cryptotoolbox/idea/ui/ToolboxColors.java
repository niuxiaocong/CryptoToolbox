package com.cryptotoolbox.idea.ui;

import com.intellij.ui.JBColor;

import java.awt.Color;

/**
 * Theme-aware palette. Colors are resolved on every paint so the tool window follows the IDE theme.
 */
public final class ToolboxColors {
    private ToolboxColors() {
    }

    public static final class Palette {
        public final Color bg;
        public final Color sidebarBg;
        public final Color mainBg;
        public final Color surface;
        public final Color surfaceHover;
        public final Color inputBg;
        public final Color inputDisabledBg;
        public final Color border;
        public final Color borderStrong;
        public final Color divider;
        public final Color text;
        public final Color textSecondary;
        public final Color textMuted;
        public final Color sidebarText;
        public final Color sidebarHover;
        public final Color sidebarSelectedBg;
        public final Color sidebarSelectedText;
        public final Color accent;
        public final Color accentHover;
        public final Color accentPressed;
        public final Color accentDisabled;
        public final Color onAccent;
        public final Color green;
        public final Color red;
        public final Color amber;
        public final Color placeholder;
        public final Color selectionBg;
        public final Color selectionText;
        public final Color popupBg;
        public final Color popupHover;
        public final Color secondaryButtonBg;
        public final Color secondaryButtonHover;
        public final Color secondaryButtonPressed;
        public final Color focusRing;

        Palette(int bg, int sidebarBg, int mainBg, int surface, int surfaceHover, int inputBg,
                int inputDisabledBg, int border, int borderStrong, int divider, int text,
                int textSecondary, int textMuted, int sidebarText, int sidebarHover,
                int sidebarSelectedBg, int sidebarSelectedText, int accent, int accentHover,
                int accentPressed, int accentDisabled, int onAccent, int green, int red, int amber,
                int placeholder, int selectionBg, int selectionText, int popupBg, int popupHover,
                int secondaryButtonBg, int secondaryButtonHover, int secondaryButtonPressed,
                int focusRing) {
            this.bg = new Color(bg);
            this.sidebarBg = new Color(sidebarBg);
            this.mainBg = new Color(mainBg);
            this.surface = new Color(surface);
            this.surfaceHover = new Color(surfaceHover);
            this.inputBg = new Color(inputBg);
            this.inputDisabledBg = new Color(inputDisabledBg);
            this.border = new Color(border);
            this.borderStrong = new Color(borderStrong);
            this.divider = new Color(divider);
            this.text = new Color(text);
            this.textSecondary = new Color(textSecondary);
            this.textMuted = new Color(textMuted);
            this.sidebarText = new Color(sidebarText);
            this.sidebarHover = new Color(sidebarHover);
            this.sidebarSelectedBg = new Color(sidebarSelectedBg);
            this.sidebarSelectedText = new Color(sidebarSelectedText);
            this.accent = new Color(accent);
            this.accentHover = new Color(accentHover);
            this.accentPressed = new Color(accentPressed);
            this.accentDisabled = new Color(accentDisabled);
            this.onAccent = new Color(onAccent);
            this.green = new Color(green);
            this.red = new Color(red);
            this.amber = new Color(amber);
            this.placeholder = new Color(placeholder);
            this.selectionBg = new Color(selectionBg);
            this.selectionText = new Color(selectionText);
            this.popupBg = new Color(popupBg);
            this.popupHover = new Color(popupHover);
            this.secondaryButtonBg = new Color(secondaryButtonBg);
            this.secondaryButtonHover = new Color(secondaryButtonHover);
            this.secondaryButtonPressed = new Color(secondaryButtonPressed);
            this.focusRing = new Color(focusRing);
        }
    }

    private static final Palette DARK = new Palette(
            0x1E1F22, // bg
            0x1A1B1F, // sidebarBg
            0x222328, // mainBg
            0x25272C, // surface
            0x30333A, // surfaceHover
            0x25272C, // inputBg
            0x202226, // inputDisabledBg
            0x3B3E45, // border
            0x545862, // borderStrong
            0x303238, // divider
            0xECEEF2, // text
            0xA7ACB7, // textSecondary
            0x808691, // textMuted
            0xB6BBC5, // sidebarText
            0x24262C, // sidebarHover
            0x305FAE, // sidebarSelectedBg
            0xFFFFFF, // sidebarSelectedText
            0x3D7BF5, // accent
            0x4C88F8, // accentHover
            0x3169DD, // accentPressed
            0x39496A, // accentDisabled
            0xFFFFFF, // onAccent
            0x4CC879, // green
            0xF3616F, // red
            0xE6B450, // amber
            0x707682, // placeholder
            0x2E5FA9, // selectionBg
            0xFFFFFF, // selectionText
            0x26282E, // popupBg
            0x343943, // popupHover
            0x25272C, // secondaryButtonBg
            0x2E3239, // secondaryButtonHover
            0x1F2227, // secondaryButtonPressed
            0x7BA8FF  // focusRing
    );

    private static final Palette LIGHT = new Palette(
            0xF7F8FA, 0xEEF0F4, 0xFFFFFF, 0xF3F5F8, 0xE7ECF3, 0xFFFFFF, 0xF1F3F6,
            0xD4DAE3, 0xB8C0CE, 0xE0E5ED, 0x1F2329, 0x5B6472, 0x8A93A2, 0x4D5666,
            0xE3E8F0, 0x2F6CE5, 0xFFFFFF, 0x3574F0, 0x4A83F3, 0x2B63D6, 0xA9C2F5,
            0xFFFFFF, 0x2DA44E, 0xD1242F, 0xB7791F, 0x9AA2AF, 0xCFE0FF, 0x1F2329,
            0xFFFFFF, 0xEEF2F8, 0xFFFFFF, 0xF2F5F9, 0xE8EDF5, 0x6B9BF5
    );

    public static Palette palette() {
        return JBColor.isBright() ? LIGHT : DARK;
    }

    public static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, alpha)));
    }
}
