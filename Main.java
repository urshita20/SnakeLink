import javax.swing.*;
import java.awt.Taskbar;

// Program starts here: sets the look, the dock/taskbar icon, and opens the Launcher screen.
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) { }
            try {
                Taskbar.getTaskbar().setIconImage(AppIcon.create(256));   // not supported everywhere
            } catch (Exception ignored) { }
            new Launcher();
        });
    }
}
