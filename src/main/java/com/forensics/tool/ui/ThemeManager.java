package com.forensics.tool.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.*;

/**
 * Switches the whole app between light and dark themes at runtime,
 * and applies a larger, portable default font across all components.
 */
public class ThemeManager {

    private static boolean darkMode = false;

    public static void applyLight() {
        darkMode = false;
        FlatLightLaf.setup();
        applyFont();
        refreshAllWindows();
    }

    public static void applyDark() {
        darkMode = true;
        FlatDarkLaf.setup();
        applyFont();
        refreshAllWindows();
    }

    public static void toggle() {
        if (darkMode) applyLight(); else applyDark();
    }

    public static boolean isDarkMode() {
        return darkMode;
    }

    private static void applyFont() {
        // SANS_SERIF is a logical font name - AWT maps it to whatever's
        // actually installed on the OS, unlike naming "Segoe UI" directly,
        // which doesn't exist on Linux.
        Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 15);
        UIManager.put("defaultFont", font);
    }

    private static void refreshAllWindows() {
        for (Window w : Window.getWindows()) {
            SwingUtilities.updateComponentTreeUI(w);
        }
    }
}