package bloodchain;

import javax.swing.*;

public final class App {
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                try {
                    UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
                } catch (Exception ignored) {
                    // the default look and feel is fine too
                }
                UIManager.put("OptionPane.background", Theme.CARD);
                UIManager.put("Panel.background", Theme.CARD);
                UIManager.put("OptionPane.messageFont", Theme.font(13));
                UIManager.put("OptionPane.buttonFont", Theme.bold(12));
                UIManager.put("Button.background", Theme.CARD);
                if (ConnectDialog.open()) new MainFrame().setVisible(true);
                else System.exit(0);
            }
        });
    }
}
