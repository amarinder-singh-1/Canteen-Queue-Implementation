import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/** First screen: continue as a student, or open the staff sign-in (kitchen / admin). */
public class LoginView extends Ui.Backdrop {

    /** Rounded gradient app icon. */
    public static class LogoMark extends JComponent {
        private final int size;
        public LogoMark(int size) {
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            g.setPaint(new GradientPaint(0, 0, Theme.accentA(), size, size, Theme.accentB()));
            g.fill(new RoundRectangle2D.Float(0, 0, size - 1, size - 1, size * .32f, size * .32f));
            g.setColor(new Color(255, 255, 255, 50));
            g.fill(new Ellipse2D.Float(size * .45f, -size * .2f, size * .8f, size * .8f));
            Icons.paint(g, Icons.Kind.CHEF, size * .24, size * .24, size * .52, Color.WHITE);
            g.dispose();
        }
    }

    /** Text filled with the accent gradient. */
    public static class GradientText extends JComponent {
        private final String text;
        private final float size;
        public GradientText(String text, float size) {
            this.text = text;
            this.size = size;
            setFont(Theme.font(Font.BOLD, size));
            FontMetrics fm = getFontMetrics(getFont());
            setPreferredSize(new Dimension(fm.stringWidth(text) + 6, (int) (size * 1.25)));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int w = fm.stringWidth(text);
            g.setPaint(new GradientPaint(0, 0, Theme.accentA(), w, 0, Theme.accentB()));
            g.drawString(text, (getWidth() - w) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    private static final Object[][] FLOATERS = {
            {"Veg Biryani", .075, .24, -8.0, 190, 250},
            {"Veg Momos", .175, .70, 6.0, 160, 210},
            {"Veg Burger", .925, .24, 8.0, 190, 250},
            {"Mango Shake", .825, .70, -6.0, 160, 210},
    };

    private final CanteenApp app;
    private final java.util.Map<String, BufferedImage> photoCache = new java.util.HashMap<>();

    public LoginView(CanteenApp app) {
        super(new BorderLayout());
        this.app = app;

        JPanel top = Ui.panel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        top.setBorder(new EmptyBorder(22, 30, 0, 30));
        top.add(new Ui.ThemeSwitch());
        add(top, BorderLayout.NORTH);

        JPanel col = Ui.panel(null);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.add(center(new LogoMark(76)));
        col.add(Ui.gap(0, 18));
        col.add(center(new GradientText("Campus Canteen", 50)));
        col.add(Ui.gap(0, 4));
        col.add(center(new Ui.Label("Pre-order your meal. Skip the queue.", Ui.Label.Style.MUTED).size(17, false)));
        col.add(Ui.gap(0, 30));

        Ui.Card card = new Ui.Card(28, 30);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setMaximumSize(new Dimension(470, 400));
        card.setAlignmentX(CENTER_ALIGNMENT);
        card.add(left(new Ui.Label("Welcome", Ui.Label.Style.H2)));
        card.add(Ui.gap(0, 6));
        card.add(left(new Ui.Label("<html><div style='width:370px'>Browse the menu, place your order and collect it with your token when it is ready.</div></html>",
                Ui.Label.Style.MUTED)));
        card.add(Ui.gap(0, 22));
        Ui.Button student = new Ui.Button("Continue as Student", Icons.Kind.USER, Ui.Button.Kind.PRIMARY, app::enterStudent).size(380, 54);
        student.setAlignmentX(LEFT_ALIGNMENT);
        card.add(student);
        card.add(Ui.gap(0, 20));
        card.add(left(new Ui.Label("Canteen staff?", Ui.Label.Style.SMALL)));
        card.add(Ui.gap(0, 8));
        Ui.Button staff = new Ui.Button("Staff sign in", Icons.Kind.LOCK, Ui.Button.Kind.SECONDARY, this::staffSignIn).size(380, 46);
        staff.setAlignmentX(LEFT_ALIGNMENT);
        card.add(staff);
        col.add(card);

        JPanel wrap = Ui.panel(new GridBagLayout());
        wrap.add(col);
        add(wrap, BorderLayout.CENTER);

        JPanel foot = Ui.panel(new FlowLayout(FlowLayout.CENTER));
        foot.setBorder(new EmptyBorder(0, 0, 14, 0));
        foot.add(new Ui.Label("Campus Canteen  \u00B7  Pre-Order & Queue Management", Ui.Label.Style.SMALL));
        add(foot, BorderLayout.SOUTH);
    }

    private static JComponent center(JComponent c) {
        c.setAlignmentX(CENTER_ALIGNMENT);
        return c;
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        return c;
    }

    // ---------------- staff sign-in dialog ----------------

    private void staffSignIn() {
        Theme.Role[] sel = {Theme.Role.KITCHEN};
        Theme.Role[] result = {null};
        Ui.Modal[] m = new Ui.Modal[1];

        JPanel body = Ui.panel(new BorderLayout(0, 14));
        JPanel head = Ui.panel(new BorderLayout(0, 4));
        head.add(new Ui.Label("Staff sign in", Ui.Label.Style.H2), BorderLayout.NORTH);
        head.add(new Ui.Label("Restricted area for canteen staff.", Ui.Label.Style.MUTED), BorderLayout.CENTER);
        body.add(head, BorderLayout.NORTH);

        JPanel mid = Ui.panel(new GridLayout(0, 1, 0, 12));
        JPanel chips = Ui.panel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        Ui.Chip kitchenChip = new Ui.Chip("Kitchen", null);
        Ui.Chip adminChip = new Ui.Chip("Admin", null);
        kitchenChip.setSelected(true);
        kitchenChip.onClick(() -> { sel[0] = Theme.Role.KITCHEN; kitchenChip.setSelected(true); adminChip.setSelected(false); });
        adminChip.onClick(() -> { sel[0] = Theme.Role.ADMIN; kitchenChip.setSelected(false); adminChip.setSelected(true); });
        chips.add(kitchenChip);
        chips.add(adminChip);
        Ui.PassField pf = new Ui.PassField("Password");
        Ui.Label err = new Ui.Label(" ", Ui.Label.Style.SMALL);
        err.color(Theme.danger());
        mid.add(chips);
        mid.add(pf);
        body.add(mid, BorderLayout.CENTER);

        JPanel bottom = Ui.panel(new BorderLayout(0, 10));
        JPanel msgs = Ui.panel(new GridLayout(0, 1, 0, 2));
        msgs.add(err);
        if (CanteenApp.SHOW_DEMO_HINT) {
            msgs.add(new Ui.Label("Demo  \u2014  kitchen: " + CanteenApp.KITCHEN_PASSWORD + "   admin: " + CanteenApp.ADMIN_PASSWORD,
                    Ui.Label.Style.SMALL));
        }
        bottom.add(msgs, BorderLayout.NORTH);
        JPanel btns = Ui.panel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        Runnable submit = () -> {
            if (CanteenApp.checkPassword(sel[0], pf.getPassword())) {
                result[0] = sel[0];
                m[0].close();
            } else {
                err.setText("Wrong password. Try again.");
                pf.setText("");
            }
        };
        pf.addActionListener(e -> submit.run());
        btns.add(new Ui.Button("Cancel", null, Ui.Button.Kind.SECONDARY, () -> m[0].close()).size(100, 42));
        btns.add(new Ui.Button("Sign in", Icons.Kind.SHIELD, Ui.Button.Kind.PRIMARY, submit).size(130, 42));
        bottom.add(btns, BorderLayout.SOUTH);
        body.add(bottom, BorderLayout.SOUTH);

        m[0] = new Ui.Modal(this, body, 400);
        SwingUtilities.invokeLater(pf::requestFocusInWindow);
        m[0].show();
        if (result[0] != null) app.enterStaff(result[0]);
    }

    // ---------------- floating dish photos ----------------

    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        int w = getWidth(), h = getHeight();
        if (w < 1150 || h < 640) return;
        Graphics2D g = (Graphics2D) g0.create();
        Ui.hq(g);
        double dpi = Math.max(1.0, g.getTransform().getScaleX());
        for (int i = 0; i < FLOATERS.length; i++) {
            Object[] f = FLOATERS[i];
            MenuItem item = app.menu.findByName((String) f[0]);
            if (item == null) continue;
            int pw = (Integer) f[4], ph = (Integer) f[5];
            String key = f[0] + "@" + pw + "x" + ph + "@" + dpi;
            BufferedImage img = photoCache.get(key);
            if (img == null) {
                img = Ui.roundedPhoto(item, pw, ph, 30, false, 1.0, dpi);
                photoCache.put(key, img);
            }
            double bob = Math.sin(phase * 2.2 + i * 1.7) * 9;
            double cx = w * (Double) f[1], cy = h * (Double) f[2] + bob;
            AffineTransform old = g.getTransform();
            g.translate(cx, cy);
            g.rotate(Math.toRadians((Double) f[3]));
            for (int s = 9; s >= 1; s--) {
                g.setColor(new Color(0, 0, 0, Theme.isDark() ? 16 : 9));
                g.fill(new RoundRectangle2D.Float(-pw / 2f - s, -ph / 2f - s + 10, pw + 2 * s, ph + 2 * s, 30 + 2 * s, 30 + 2 * s));
            }
            g.drawImage(img, -pw / 2, -ph / 2, pw, ph, null);
            g.setColor(new Color(255, 255, 255, 70));
            g.draw(new RoundRectangle2D.Float(-pw / 2f, -ph / 2f, pw - 1, ph - 1, 30, 30));
            g.setTransform(old);
        }
        g.dispose();
    }
}
