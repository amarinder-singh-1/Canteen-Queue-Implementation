import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.util.function.Supplier;

/** A small statistic card: caption, big value, one line of detail and a coloured icon. */
public class Kpi extends Ui.Card {
    private final Ui.Label value;
    private final Ui.Label sub;

    public Kpi(String title, Icons.Kind icon, Supplier<Color> tone) {
        super(22, 16);
        setLayout(new BorderLayout(0, 4));
        setBorder(new EmptyBorder(Ui.SH + 16, Ui.SH + 18, Ui.SH + 16, Ui.SH + 18));

        JPanel head = Ui.panel(new BorderLayout());
        head.add(new Ui.Label(title.toUpperCase(), Ui.Label.Style.CAPTION), BorderLayout.CENTER);
        JComponent disc = new JComponent() {
            { setPreferredSize(new Dimension(36, 36)); }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Ui.hq(g);
                Color c = tone.get();
                g.setColor(Theme.alpha(c, 36));
                g.fill(new Ellipse2D.Float(0, 0, 35, 35));
                Icons.paint(g, icon, 8, 8, 20, c);
                g.dispose();
            }
        };
        head.add(disc, BorderLayout.EAST);
        add(head, BorderLayout.NORTH);

        value = new Ui.Label("0", Ui.Label.Style.H1);
        value.setFont(Theme.font(Font.BOLD, 32f));
        add(value, BorderLayout.CENTER);
        sub = new Ui.Label(" ", Ui.Label.Style.SMALL);
        add(sub, BorderLayout.SOUTH);
    }

    public void set(String v, String detail) {
        value.setText(v);
        value.setFont(Theme.font(Font.BOLD, v.length() > 11 ? 20f : v.length() > 8 ? 25f : 32f));
        sub.setText(detail);
    }
}
