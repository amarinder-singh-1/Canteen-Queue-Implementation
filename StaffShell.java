import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Staff area. Same window, completely different look and tools from the student side:
 * a sidebar with the pages for the signed-in role.
 *   Kitchen role : Live Queue only
 *   Admin role   : Live Queue, Menu & Stock, Analytics, Activity Log
 */
public class StaffShell extends Ui.Backdrop implements CanteenApp.Refreshable {

    private static class Sidebar extends JPanel {
        Sidebar() { super(null); setOpaque(false); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setColor(Theme.alpha(Theme.surface(), Theme.isDark() ? 235 : 245));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Theme.border());
            g.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
            g.dispose();
        }
    }

    private final CanteenApp app;
    private final CardLayout pages = new CardLayout();
    private final JPanel pageHost = Ui.panel(pages);
    private final Map<String, Ui.NavItem> navs = new LinkedHashMap<>();
    private final Map<String, CanteenApp.Refreshable> views = new LinkedHashMap<>();
    private final Map<String, String[]> titles = new LinkedHashMap<>();
    private final Ui.Label title = new Ui.Label("", Ui.Label.Style.H1);
    private final Ui.Label subtitle = new Ui.Label("", Ui.Label.Style.MUTED);
    private final Ui.Badge roleBadge = new Ui.Badge("ADMIN", null);
    private final Ui.Label who = new Ui.Label("", Ui.Label.Style.SMALL);
    private Theme.Role role = Theme.Role.ADMIN;
    private String current = "kitchen";

    public StaffShell(CanteenApp app) {
        super(new BorderLayout());
        this.app = app;

        titles.put("kitchen", new String[]{"Live Queue", "Run the kitchen: the FIFO queue, order status and the full estimated time."});
        titles.put("menu", new String[]{"Menu & Stock", "Add dishes, update today's stock and set photos."});
        titles.put("analytics", new String[]{"Sales Analytics", "Today's orders, revenue and best sellers. Start a new day to reset the graphs."});
        titles.put("log", new String[]{"Activity Log", "A running record of what the system did."});

        KitchenView kitchen = new KitchenView(app);
        AdminView admin = new AdminView(app);
        AnalyticsView analytics = new AnalyticsView(app);
        LogView log = new LogView(app);
        addPage("kitchen", "Live Queue", Icons.Kind.FLAME, kitchen, kitchen);
        addPage("menu", "Menu & Stock", Icons.Kind.BOX, admin, admin);
        addPage("analytics", "Analytics", Icons.Kind.CHART, analytics, analytics);
        addPage("log", "Activity Log", Icons.Kind.LOG, log, null);

        add(buildSidebar(), BorderLayout.WEST);

        JPanel main = Ui.panel(new BorderLayout(0, 14));
        main.setBorder(new EmptyBorder(26, 30, 18, 30));
        JPanel head = Ui.panel(new GridLayout(2, 1, 0, 2));
        head.add(title);
        head.add(subtitle);
        main.add(head, BorderLayout.NORTH);
        main.add(pageHost, BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);
    }

    private void addPage(String key, String label, Icons.Kind icon, JComponent page, CanteenApp.Refreshable r) {
        pageHost.add(page, key);
        navs.put(key, new Ui.NavItem(label, icon, () -> go(key)));
        if (r != null) views.put(key, r);
    }

    private JPanel buildSidebar() {
        Sidebar sb = new Sidebar();
        sb.setLayout(new BoxLayout(sb, BoxLayout.Y_AXIS));
        sb.setBorder(new EmptyBorder(24, 18, 20, 18));
        sb.setPreferredSize(new Dimension(268, 100));

        JPanel brand = Ui.panel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.add(new LoginView.LogoMark(44));
        JPanel names = Ui.panel(new GridLayout(2, 1, 0, 2));
        names.add(new Ui.Label("Campus Canteen", Ui.Label.Style.H3));
        JPanel bw = Ui.panel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bw.add(roleBadge);
        names.add(bw);
        brand.add(names);
        brand.setAlignmentX(LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        sb.add(brand);
        sb.add(Ui.gap(0, 28));
        Ui.Label cap = new Ui.Label("WORKSPACE", Ui.Label.Style.CAPTION);
        cap.setBorder(new EmptyBorder(0, 6, 0, 0));
        cap.setAlignmentX(LEFT_ALIGNMENT);
        sb.add(cap);
        sb.add(Ui.gap(0, 8));
        for (Ui.NavItem n : navs.values()) {
            n.setAlignmentX(LEFT_ALIGNMENT);
            sb.add(n);
            sb.add(Ui.gap(0, 4));
        }
        sb.add(Box.createVerticalGlue());

        JPanel sw = Ui.panel(new BorderLayout());
        sw.add(new Ui.Label("Appearance", Ui.Label.Style.MUTED), BorderLayout.WEST);
        sw.add(new Ui.ThemeSwitch(), BorderLayout.EAST);
        sw.setAlignmentX(LEFT_ALIGNMENT);
        sw.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        sw.setBorder(new EmptyBorder(0, 6, 0, 0));
        sb.add(sw);
        sb.add(Ui.gap(0, 14));
        Ui.Button out = new Ui.Button("Sign out", Icons.Kind.LOGOUT, Ui.Button.Kind.SECONDARY, app::signOut).size(100, 44);
        out.setAlignmentX(LEFT_ALIGNMENT);
        out.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        sb.add(out);
        sb.add(Ui.gap(0, 10));
        who.setAlignmentX(LEFT_ALIGNMENT);
        who.setBorder(new EmptyBorder(0, 6, 0, 0));
        sb.add(who);
        return sb;
    }

    /** Called when someone signs in: shows only the pages that role is allowed to use. */
    public void setRole(Theme.Role r) {
        role = r;
        boolean admin = r == Theme.Role.ADMIN;
        roleBadge.set(admin ? "ADMIN" : "KITCHEN", Theme.accentA());
        who.setText(admin ? "Signed in as Administrator" : "Signed in as Kitchen staff");
        for (Map.Entry<String, Ui.NavItem> e : navs.entrySet()) {
            e.getValue().setVisible(admin || e.getKey().equals("kitchen"));
        }
        go("kitchen");
    }

    private void go(String key) {
        if (role != Theme.Role.ADMIN && !key.equals("kitchen")) return; // kitchen staff cannot open admin pages
        current = key;
        for (Map.Entry<String, Ui.NavItem> e : navs.entrySet()) e.getValue().setSelected(e.getKey().equals(key));
        title.setText(titles.get(key)[0]);
        subtitle.setText(titles.get(key)[1]);
        pages.show(pageHost, key);
        CanteenApp.Refreshable r = views.get(key);
        if (r != null) r.refresh();
    }

    @Override public void refresh() {
        CanteenApp.Refreshable r = views.get(current);
        for (CanteenApp.Refreshable v : views.values()) v.refresh();
        if (r == null) repaint();
    }
}
