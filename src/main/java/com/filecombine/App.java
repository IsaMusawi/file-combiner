
package com.filecombine;

import com.filecombine.ui.MainFrame;
import com.formdev.flatlaf.FlatDarkLaf;

import javax.swing.*;

public class App {
    public static void main(String[] args) {
        // Aktifkan dukungan HiDPI otomatis
        System.setProperty("sun.java2d.uiScale.enabled", "true");

        SwingUtilities.invokeLater(() -> {
            FlatDarkLaf.setup();
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}