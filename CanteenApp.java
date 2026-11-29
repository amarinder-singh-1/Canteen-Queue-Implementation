import javax.swing.*;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * The whole application as one panel: it owns the core logic objects, the three screens
 * (login, student, staff), the toast layer and the activity log. CanteenGUI just puts it in a window.
 */
public class CanteenApp extends JLayeredPane {

    public interface Refreshable { void refresh(); }

    // Demo credentials (shown as a hint on the staff sign-in dialog; set SHOW_DEMO_HINT = false to hide)
    public static final String ADMIN_PASSWORD = "admin123";
    public static final String KITCHEN_PASSWORD = "kitchen123";
    public static final boolean SHOW_DEMO_HINT = true;

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    // ---- core logic objects (same classes as the terminal version) ----
    final MenuManager menu;
    final OrderManager orders;
    final KitchenManager kitchen;
    final SalesAnalytics analytics;

    // ---- shared UI ----
    final JTextArea logArea = new Ui.TextArea();
    private final CardLayout cards = new CardLayout();
    private final JPanel host = Ui.panel(cards);
    private final Ui.Toast toast = new Ui.Toast();
    private final List<Refreshable> views = new ArrayList<>();
    private final LoginView login;
    private final StudentView student;
    private final StaffShell staff;

    public CanteenApp() {
        menu = new MenuManager("menu.txt");
        orders = new OrderManager(menu);
        kitchen = new KitchenManager(orders);
        analytics = new SalesAnalytics(orders);

        login = new LoginView(this);
        student = new StudentView(this);
        staff = new StaffShell(this);
        views.add(student);
        views.add(staff);

        host.add(login, "login");
        host.add(student, "student");
        host.add(staff, "staff");
        add(host, JLayeredPane.DEFAULT_LAYER);
        add(toast, JLayeredPane.POPUP_LAYER);

        Theme.addListener(this::repaint);
        log("System started. Menu loaded (" + menu.getAllItems().size() + " items). No orders yet.");
        showLogin();
    }

    @Override public void doLayout() {
        host.setBounds(0, 0, getWidth(), getHeight());
        toast.setBounds(0, 0, getWidth(), getHeight());
    }

    @Override public Dimension getPreferredSize() { return new Dimension(1320, 860); }

    // ---------------- navigation ----------------

    public void showLogin() {
        Theme.setRole(Theme.Role.STUDENT);
        login.animate(true);
        cards.show(host, "login");
        repaint();
    }

    public void enterStudent() {
        Theme.setRole(Theme.Role.STUDENT);
        login.animate(false);
        student.reset();
        cards.show(host, "student");
        log("Student session started.");
        refreshAll();
        repaint();
    }

    public void enterStaff(Theme.Role role) {
        Theme.setRole(role);
        login.animate(false);
        staff.setRole(role);
        cards.show(host, "staff");
        log(role == Theme.Role.ADMIN ? "Admin signed in." : "Kitchen staff signed in.");
        refreshAll();
        repaint();
    }

    public void signOut() {
        log("Signed out.");
        showLogin();
    }

    public static boolean checkPassword(Theme.Role role, char[] pw) {
        String expected = role == Theme.Role.ADMIN ? ADMIN_PASSWORD : KITCHEN_PASSWORD;
        return new String(pw).equals(expected);
    }

    // ---------------- shared services ----------------

    public void refreshAll() {
        for (Refreshable r : views) r.refresh();
    }

    public void log(String msg) {
        logArea.append("[" + LocalTime.now().format(TIME_FMT) + "] " + msg + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    public void toast(String msg, Ui.Tone tone) {
        toast.show(msg, tone);
    }

    public void saveOnExit() {
        menu.save();
        analytics.exportToFile("sales_report.txt");
    }
}
