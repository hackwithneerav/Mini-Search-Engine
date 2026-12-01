import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Entry point of the Mini Search Engine application. */
public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { }
        SwingUtilities.invokeLater(() -> new SearchGUI().setVisible(true));
    }
}
