package com.repkhata.ui;

import javafx.scene.control.Label;
import javafx.scene.text.Font;

import java.io.InputStream;

/**
 * Helper for rendering Google Material Symbols Rounded icons via bundled ligature font.
 */
public final class IconUtil {
    private static String symbolFontFamily = "Material Symbols Rounded";
    private static boolean initialized = false;

    private IconUtil() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        try (InputStream in = IconUtil.class.getResourceAsStream("/fonts/MaterialSymbolsRounded.ttf")) {
            if (in != null) {
                Font loaded = Font.loadFont(in, 24);
                if (loaded != null && loaded.getFamily() != null) {
                    symbolFontFamily = loaded.getFamily();
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static Label icon(String ligature, double size, String colorHex) {
        init();
        Label lbl = new Label(ligature);
        lbl.setFont(Font.font(symbolFontFamily, size));
        lbl.setStyle("-fx-text-fill: " + colorHex + ";");
        lbl.setMinSize(Label.USE_PREF_SIZE, Label.USE_PREF_SIZE);
        return lbl;
    }
}
