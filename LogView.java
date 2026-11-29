import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Admin page that shows the activity log (what the system did after every click). */
public class LogView extends JPanel {
    public LogView(CanteenApp app) {
        super(new BorderLayout());
        setOpaque(false);
        Ui.Card card = new Ui.Card(26, 20);
        card.setLayout(new BorderLayout(0, 12));
        card.add(new Ui.Label("Activity Log (what the system just did)", Ui.Label.Style.H3), BorderLayout.NORTH);
        Ui.Scroll sc = new Ui.Scroll(app.logArea);
        card.add(sc, BorderLayout.CENTER);
        setBorder(new EmptyBorder(0, 0, 8, 0));
        add(card, BorderLayout.CENTER);
    }
}
