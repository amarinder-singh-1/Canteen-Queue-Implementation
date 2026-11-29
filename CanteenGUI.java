import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Campus Canteen Pre-Order and Queue Management - GUI version (Java Swing).
 * This class is only the window. The whole application lives in CanteenApp.
 */
public class CanteenGUI extends JFrame {

    public CanteenGUI() {
        super("Campus Canteen");
        CanteenApp app = new CanteenApp();
        setContentPane(app);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                app.saveOnExit();
            }
        });
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1320, screen.width - 20), Math.min(860, screen.height - 50));
        setMinimumSize(new Dimension(1040, 680));
        setLocationRelativeTo(null);
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> new CanteenGUI().setVisible(true));
    }
}
