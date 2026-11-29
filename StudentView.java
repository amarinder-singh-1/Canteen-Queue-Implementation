import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything a student sees: the photo menu, the cart and order tracking.
 * Students never see stock numbers (only a "Only N left" tag when an item is almost gone),
 * time estimates, the kitchen queue, admin tools or analytics.
 */
public class StudentView extends Ui.Backdrop implements CanteenApp.Refreshable {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final CanteenApp app;
    private final Map<Integer, Integer> cart = new LinkedHashMap<>();   // item id -> quantity
    private final List<Integer> myTokens = new ArrayList<>();
    private String category = "All";
    private String query = "";

    private final CardLayout pages = new CardLayout();
    private final JPanel pageHost = Ui.panel(pages);
    private Ui.Chip navMenu, navTrack;

    // menu page
    private final JPanel chipRow = Ui.panel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private Ui.ScrollPanel grid;
    private final Map<Integer, MenuCard> cards = new LinkedHashMap<>();
    private Ui.Field searchField;

    // cart
    private JPanel cartList;
    private Ui.Label cartTotal, cartCount;
    private Ui.Field nameField;

    // track page
    private Ui.Field tokenField;
    private Ui.Button cancelBtn;
    private OrderStepper stepper;
    private Ui.Label statusTitle, statusSub;
    private JPanel receipt;
    private JPanel myOrdersList;

    public StudentView(CanteenApp app) {
        super(new BorderLayout());
        this.app = app;
        setBorder(new EmptyBorder(0, 0, 0, 0));
        add(buildTopBar(), BorderLayout.NORTH);

        JPanel content = Ui.panel(new BorderLayout());
        content.setBorder(new EmptyBorder(4, 24, 18, 24));
        pageHost.add(buildMenuPage(), "menu");
        pageHost.add(buildTrackPage(), "track");
        content.add(pageHost, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);
        showPage("menu");
    }

    // =====================================================================
    //  Top bar
    // =====================================================================

    private JPanel buildTopBar() {
        JPanel bar = Ui.panel(new BorderLayout());
        bar.setBorder(new EmptyBorder(16, 30, 8, 30));

        JPanel brand = Ui.panel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.add(new LoginView.LogoMark(42));
        JPanel names = Ui.panel(new GridLayout(2, 1, 0, 0));
        names.add(new Ui.Label("Campus Canteen", Ui.Label.Style.H3));
        names.add(new Ui.Label("Student ordering", Ui.Label.Style.SMALL));
        brand.add(names);
        bar.add(brand, BorderLayout.WEST);

        JPanel nav = Ui.panel(new FlowLayout(FlowLayout.CENTER, 8, 6));
        navMenu = new Ui.Chip("Menu", () -> showPage("menu"));
        navTrack = new Ui.Chip("My Orders", () -> showPage("track"));
        nav.add(navMenu);
        nav.add(navTrack);
        bar.add(nav, BorderLayout.CENTER);

        JPanel right = Ui.panel(new FlowLayout(FlowLayout.RIGHT, 12, 3));
        right.add(new Ui.ThemeSwitch());
        right.add(new Ui.Button("Sign out", Icons.Kind.LOGOUT, Ui.Button.Kind.SECONDARY, app::signOut).size(122, 38));
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void showPage(String name) {
        pages.show(pageHost, name);
        navMenu.setSelected(name.equals("menu"));
        navTrack.setSelected(name.equals("track"));
    }

    // =====================================================================
    //  Menu page
    // =====================================================================

    /** Banner at the top of the menu. */
    private class Hero extends JComponent {
        Hero() { setPreferredSize(new Dimension(100, 150)); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            int w = getWidth(), h = getHeight() - 8;
            RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, w - 1, h, 28, 28);
            g.setPaint(new GradientPaint(0, 0, Theme.accentA(), w, h, Theme.accentB()));
            g.fill(shape);
            g.setClip(shape);
            g.setColor(new Color(255, 255, 255, 34));
            g.fill(new Ellipse2D.Float(w * .52f, -h * .9f, h * 2.1f, h * 2.1f));
            g.setColor(new Color(255, 255, 255, 22));
            g.fill(new Ellipse2D.Float(w * .30f, h * .45f, h * 1.3f, h * 1.3f));
            g.setClip(null);
            g.setColor(Color.WHITE);
            g.setFont(Theme.font(Font.BOLD, 30f));
            g.drawString("What are you craving today?", 34, 62);
            g.setFont(Theme.font(Font.PLAIN, 15f));
            g.setColor(new Color(255, 255, 255, 215));
            g.drawString("Pre-order, skip the queue and collect it with your token.", 34, 92);
            // three round dish photos on the right
            String[] names = {"Veg Thali", "Veg Burger", "Mango Shake"};
            double dpi = Math.max(1.0, g.getTransform().getScaleX());
            int d = 104;
            for (int i = 0; i < names.length; i++) {
                MenuItem it = app.menu.findByName(names[i]);
                if (it == null) continue;
                int x = w - 40 - d - (names.length - 1 - i) * 82, y = (h - d) / 2;
                BufferedImage img = Ui.roundedPhoto(it, d, d, d, false, 1.0, dpi);
                g.setColor(new Color(0, 0, 0, 40));
                g.fill(new Ellipse2D.Float(x - 2, y + 6, d + 4, d + 4));
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Float(x - 4, y - 4, d + 8, d + 8));
                g.drawImage(img, x, y, d, d, null);
            }
            g.dispose();
        }
    }

    private JPanel buildMenuPage() {
        JPanel page = Ui.panel(new BorderLayout(20, 0));

        JPanel left = Ui.panel(new BorderLayout(0, 12));
        JPanel head = Ui.panel(new BorderLayout(0, 14));
        head.add(new Hero(), BorderLayout.NORTH);
        JPanel filters = Ui.panel(new BorderLayout(14, 0));
        filters.add(chipRow, BorderLayout.CENTER);
        searchField = new Ui.Field("Search dishes", Icons.Kind.SEARCH);
        searchField.setPreferredSize(new Dimension(270, 46));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            private void changed() { query = searchField.getText().trim().toLowerCase(); applyFilter(); }
            @Override public void insertUpdate(DocumentEvent e) { changed(); }
            @Override public void removeUpdate(DocumentEvent e) { changed(); }
            @Override public void changedUpdate(DocumentEvent e) { changed(); }
        });
        filters.add(searchField, BorderLayout.EAST);
        head.add(filters, BorderLayout.CENTER);
        left.add(head, BorderLayout.NORTH);

        grid = new Ui.ScrollPanel(new Ui.WrapGrid(252, 316, 18));
        grid.setBorder(new EmptyBorder(4, 0, 12, 6));
        left.add(new Ui.Scroll(grid), BorderLayout.CENTER);

        page.add(left, BorderLayout.CENTER);
        page.add(buildCartPanel(), BorderLayout.EAST);
        return page;
    }

    private void applyFilter() {
        grid.removeAll();
        for (MenuItem item : app.menu.getAllItems()) {
            if (!category.equals("All") && !item.getCategory().equalsIgnoreCase(category)) continue;
            if (!query.isEmpty() && !item.getName().toLowerCase().contains(query)) continue;
            MenuCard c = cards.get(item.getId());
            if (c != null) grid.add(c);
        }
        grid.revalidate();
        grid.repaint();
    }

    private void rebuildChips() {
        chipRow.removeAll();
        List<String> cats = new ArrayList<>();
        cats.add("All");
        cats.addAll(app.menu.getCategories());
        if (!cats.contains(category)) category = "All";
        for (String c : cats) {
            Ui.Chip chip = new Ui.Chip(c, null);
            chip.setSelected(c.equals(category));
            chip.onClick(() -> { category = c; rebuildChips(); applyFilter(); });
            chipRow.add(chip);
        }
        chipRow.revalidate();
        chipRow.repaint();
    }

    // ---------------- one dish card ----------------

    private class MenuCard extends Ui.Card {
        private final MenuItem item;
        private final Photo photo;
        private final Ui.Button addBtn, delBtn;
        private float hv, target;
        private final Timer anim;

        MenuCard(MenuItem item) {
            super(24, 0);
            this.item = item;
            setLayout(new BorderLayout());
            photo = new Photo();
            photo.setPreferredSize(new Dimension(10, 168));
            add(photo, BorderLayout.CENTER);

            JPanel info = Ui.panel(new BorderLayout(0, 12));
            info.setBorder(new EmptyBorder(14, 16, 16, 16));
            JPanel row = Ui.panel(new BorderLayout(8, 0));
            row.add(new Ui.Label(item.getName(), Ui.Label.Style.H3), BorderLayout.CENTER);
            row.add(new Ui.Label(Theme.money(item.getPrice()), Ui.Label.Style.ACCENT).size(16, true), BorderLayout.EAST);
            info.add(row, BorderLayout.NORTH);

            addBtn = new Ui.Button("Add to Cart", Icons.Kind.CART, Ui.Button.Kind.PRIMARY, () -> addToCart(item)).size(100, 42);
            delBtn = new Ui.Button(null, Icons.Kind.TRASH, Ui.Button.Kind.DANGER, () -> removeFromCart(item)).size(46, 42);
            JPanel btns = Ui.panel(new GridBagLayout());
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(0, 0, 0, 8);
            btns.add(addBtn, c);
            c.gridx = 1; c.weightx = 0; c.insets = new Insets(0, 0, 0, 0);
            btns.add(delBtn, c);
            info.add(btns, BorderLayout.SOUTH);
            add(info, BorderLayout.SOUTH);

            anim = new Timer(15, e -> {
                hv += (target - hv) * .3f;
                if (Math.abs(target - hv) < .02f) { hv = target; ((Timer) e.getSource()).stop(); }
                photo.zoom = 1 + .07 * hv;
                photo.repaint();
                setGlow(hv);
            });
            Ui.hoverTree(this, on -> { target = on ? 1 : 0; anim.start(); });
            update();
        }

        void update() {
            int inCart = cart.getOrDefault(item.getId(), 0);
            boolean sold = !item.isAvailable();
            addBtn.setEnabled(!sold);
            addBtn.setText(sold ? "Sold out" : "Add to Cart");
            delBtn.setEnabled(inCart > 0);
            photo.repaint();
        }

        private class Photo extends JComponent {
            double zoom = 1;

            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Ui.hq(g);
                int w = getWidth(), h = getHeight();
                double dpi = Math.max(1.0, g.getTransform().getScaleX());
                g.drawImage(Ui.roundedPhoto(item, w, h, 24, true, zoom, dpi), 0, 0, w, h, null);
                boolean sold = !item.isAvailable();
                if (sold) {
                    g.setColor(new Color(0, 0, 0, 150));
                    g.fillRect(0, 0, w, h);
                }
                g.setPaint(new GradientPaint(0, h - 56, new Color(0, 0, 0, 0), 0, h, new Color(0, 0, 0, 110)));
                g.fillRect(0, h - 56, w, 56);
                Ui.pill(g, item.getCategory(), 12, 12, new Color(0, 0, 0, 120), Color.WHITE);
                if (sold) {
                    int pw = Ui.pill(g, "SOLD OUT", 0, -100, Color.WHITE, Color.BLACK);
                    Ui.pill(g, "SOLD OUT", (w - pw) / 2, h / 2 - 12, new Color(255, 255, 255, 235), new Color(0x20, 0x20, 0x28));
                } else if (item.isLowStock()) {
                    String t = "Only " + item.getStock() + " left";
                    g.setFont(Theme.font(Font.BOLD, 11.5f));
                    int pw = g.getFontMetrics().stringWidth(t) + 20;
                    Ui.pill(g, t, w - pw - 12, 12, new Color(0xFFB52E), new Color(0x3A2500));
                }
                int q = cart.getOrDefault(item.getId(), 0);
                if (q > 0) {
                    g.setFont(Theme.font(Font.BOLD, 11.5f));
                    Ui.pill(g, q + " in cart", 12, h - 36, Theme.accentA(), Color.WHITE);
                }
                g.dispose();
            }
        }
    }

    private void addToCart(MenuItem item) {
        if (!item.isAvailable()) {
            app.toast(item.getName() + " is sold out.", Ui.Tone.WARN);
            return;
        }
        int already = cart.getOrDefault(item.getId(), 0);
        if (already + 1 > item.getStock()) {
            app.toast("That is all we have of " + item.getName() + " today.", Ui.Tone.WARN);
            return;
        }
        cart.put(item.getId(), already + 1);
        app.toast("Added " + item.getName() + " to your cart", Ui.Tone.SUCCESS);
        refreshCart();
        updateCards();
    }

    private void removeFromCart(MenuItem item) {
        if (cart.remove(item.getId()) != null) {
            app.toast("Removed " + item.getName() + " from your cart", Ui.Tone.INFO);
            refreshCart();
            updateCards();
        }
    }

    private void updateCards() {
        for (MenuCard c : cards.values()) c.update();
    }

    // =====================================================================
    //  Cart
    // =====================================================================

    private Ui.Card buildCartPanel() {
        Ui.Card card = new Ui.Card(26, 18);
        card.setLayout(new BorderLayout(0, 12));
        card.setPreferredSize(new Dimension(392, 100));

        JPanel head = Ui.panel(new BorderLayout());
        head.add(new Ui.Label("Your cart", Ui.Label.Style.H2), BorderLayout.WEST);
        cartCount = new Ui.Label("0 items", Ui.Label.Style.MUTED);
        JPanel cr = Ui.panel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        cr.add(cartCount);
        cr.add(new Ui.Button("Clear", null, Ui.Button.Kind.GHOST, () -> {
            if (!cart.isEmpty()) { cart.clear(); refreshCart(); updateCards(); }
        }).size(64, 32));
        head.add(cr, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        cartList = Ui.panel(null);
        cartList.setLayout(new BoxLayout(cartList, BoxLayout.Y_AXIS));
        JPanel top = new Ui.ScrollPanel(new BorderLayout());
        top.add(cartList, BorderLayout.NORTH);
        card.add(new Ui.Scroll(top), BorderLayout.CENTER);

        JPanel foot = Ui.panel(new BorderLayout(0, 12));
        nameField = new Ui.Field("Your name (optional)", Icons.Kind.USER);
        foot.add(nameField, BorderLayout.NORTH);
        JPanel total = Ui.panel(new BorderLayout());
        total.add(new Ui.Label("Total", Ui.Label.Style.MUTED).size(15, false), BorderLayout.WEST);
        cartTotal = new Ui.Label(Theme.money(0), Ui.Label.Style.H2);
        total.add(cartTotal, BorderLayout.EAST);
        foot.add(total, BorderLayout.CENTER);
        foot.add(new Ui.Button("Place Order", Icons.Kind.CHECK, Ui.Button.Kind.PRIMARY, this::placeOrder).size(100, 54), BorderLayout.SOUTH);
        card.add(foot, BorderLayout.SOUTH);
        return card;
    }

    private class EmptyCart extends JComponent {
        EmptyCart() { setPreferredSize(new Dimension(100, 220)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 220)); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            int w = getWidth();
            g.setColor(Theme.alpha(Theme.accentA(), 30));
            g.fill(new Ellipse2D.Float(w / 2f - 42, 40, 84, 84));
            Icons.paint(g, Icons.Kind.CART, w / 2.0 - 22, 62, 44, Theme.accentA());
            g.setFont(Theme.font(Font.BOLD, 15f));
            g.setColor(Theme.text());
            String a = "Your cart is empty";
            g.drawString(a, (w - g.getFontMetrics().stringWidth(a)) / 2, 160);
            g.setFont(Theme.font(Font.PLAIN, 13f));
            g.setColor(Theme.muted());
            String b = "Add something tasty from the menu";
            g.drawString(b, (w - g.getFontMetrics().stringWidth(b)) / 2, 184);
            g.dispose();
        }
    }

    private class Thumb extends JComponent {
        private final MenuItem item;
        Thumb(MenuItem item, int s) { this.item = item; setPreferredSize(new Dimension(s, s)); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            double dpi = Math.max(1.0, g.getTransform().getScaleX());
            g.drawImage(Ui.roundedPhoto(item, getWidth(), getHeight(), 16, false, 1.0, dpi), 0, 0, getWidth(), getHeight(), null);
            g.dispose();
        }
    }

    private void refreshCart() {
        // keep the cart valid if stock dropped meanwhile
        List<Integer> drop = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
            MenuItem it = app.menu.getItem(e.getKey());
            if (it == null || it.getStock() <= 0) drop.add(e.getKey());
            else if (e.getValue() > it.getStock()) e.setValue(it.getStock());
        }
        for (Integer id : drop) cart.remove(id);

        cartList.removeAll();
        double total = 0;
        int count = 0;
        if (cart.isEmpty()) {
            cartList.add(new EmptyCart());
        } else {
            for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
                MenuItem item = app.menu.getItem(e.getKey());
                int qty = e.getValue();
                total += item.getPrice() * qty;
                count += qty;
                cartList.add(cartRow(item, qty));
                cartList.add(Ui.gap(0, 8));
            }
        }
        cartTotal.setText(Theme.money(total));
        cartCount.setText(count + (count == 1 ? " item" : " items"));
        cartList.revalidate();
        cartList.repaint();
    }

    private JPanel cartRow(MenuItem item, int qty) {
        Ui.Card row = new Ui.Card(18, 0).alt().noShadow();
        row.setLayout(new BorderLayout(10, 0));
        row.setBorder(new EmptyBorder(Ui.SH + 8, Ui.SH + 8, Ui.SH + 8, Ui.SH + 8));
        row.add(new Thumb(item, 52), BorderLayout.WEST);
        JPanel mid = Ui.panel(new GridLayout(2, 1, 0, 2));
        mid.add(new Ui.Label(item.getName(), Ui.Label.Style.BOLD));
        mid.add(new Ui.Label(Theme.money(item.getPrice() * qty), Ui.Label.Style.ACCENT).size(13, true));
        row.add(mid, BorderLayout.CENTER);
        JPanel right = Ui.panel(new FlowLayout(FlowLayout.RIGHT, 4, 10));
        Ui.Stepper st = new Ui.Stepper(qty, 1, Math.max(1, item.getStock()));
        st.onChange(() -> SwingUtilities.invokeLater(() -> {
            cart.put(item.getId(), st.getValue());
            refreshCart();
            updateCards();
        }));
        right.add(st);
        row.add(right, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        row.setPreferredSize(new Dimension(100, 84));
        return row;
    }

    private void placeOrder() {
        if (cart.isEmpty()) {
            app.toast("Your cart is empty. Add items from the menu first.", Ui.Tone.WARN);
            return;
        }
        try {
            Order order = app.orders.placeOrder(nameField.getText(), new LinkedHashMap<>(cart));
            cart.clear();
            nameField.setText("");
            myTokens.add(0, order.getToken());
            app.log("Order " + order.getToken() + " placed by " + order.getCustomerName() + " ("
                    + order.itemSummary() + "), Rs." + String.format("%.2f", order.getTotal())
                    + ". Queue position " + app.orders.getQueuePosition(order)
                    + ", wait ~" + app.orders.getEstimatedWaitMinutes(order) + " min.");
            app.refreshAll();
            boolean track = confirmationDialog(order);
            if (track) {
                tokenField.setText(String.valueOf(order.getToken()));
                showOrder(order);
                showPage("track");
            }
        } catch (InvalidOrderException ex) {
            Ui.notice(this, Ui.Tone.ERROR, "Cannot place order", ex.getMessage());
            app.refreshAll();
        }
    }

    private boolean confirmationDialog(Order order) {
        boolean[] track = {false};
        Ui.Modal[] m = new Ui.Modal[1];
        JPanel body = Ui.panel(new BorderLayout(0, 6));
        JPanel top = Ui.panel(null);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        Ui.Label t1 = new Ui.Label("Order confirmed!", Ui.Label.Style.H2);
        t1.setAlignmentX(CENTER_ALIGNMENT);
        Ui.Label t2 = new Ui.Label("Your pickup token", Ui.Label.Style.MUTED);
        t2.setAlignmentX(CENTER_ALIGNMENT);
        LoginView.GradientText tok = new LoginView.GradientText("#" + order.getToken(), 68);
        tok.setAlignmentX(CENTER_ALIGNMENT);
        Ui.Label t3 = new Ui.Label("<html><div style='text-align:center;width:300px'>Keep this token. Show it at the counter when your order is ready, "
                + "and follow its progress under My Orders.</div></html>", Ui.Label.Style.MUTED);
        t3.setAlignmentX(CENTER_ALIGNMENT);
        top.add(t1);
        top.add(Ui.gap(0, 4));
        top.add(t2);
        top.add(Ui.gap(0, 10));
        top.add(tok);
        top.add(Ui.gap(0, 10));
        top.add(t3);
        body.add(top, BorderLayout.CENTER);
        JPanel btns = Ui.panel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        btns.setBorder(new EmptyBorder(18, 0, 0, 0));
        btns.add(new Ui.Button("Close", null, Ui.Button.Kind.SECONDARY, () -> m[0].close()).size(110, 44));
        btns.add(new Ui.Button("Track my order", Icons.Kind.RECEIPT, Ui.Button.Kind.PRIMARY, () -> { track[0] = true; m[0].close(); }).size(170, 44));
        body.add(btns, BorderLayout.SOUTH);
        m[0] = new Ui.Modal(this, body, 400);
        m[0].show();
        return track[0];
    }

    // =====================================================================
    //  Track page
    // =====================================================================

    /** Four-step progress line: Placed > Preparing > Ready > Collected. */
    private static class OrderStepper extends JComponent {
        private static final String[] NAMES = {"Placed", "Preparing", "Ready", "Collected"};
        private static final Icons.Kind[] ICONS = {Icons.Kind.RECEIPT, Icons.Kind.FLAME, Icons.Kind.BOX, Icons.Kind.CHECK};
        private OrderStatus status;
        private float pulse;
        private Timer timer;

        OrderStepper() { setPreferredSize(new Dimension(100, 128)); }

        void setStatus(OrderStatus s) { status = s; repaint(); }

        @Override public void addNotify() {
            super.addNotify();
            timer = new Timer(40, e -> { pulse += .09f; if (status != null && status != OrderStatus.CANCELLED) repaint(); });
            timer.start();
        }

        @Override public void removeNotify() {
            if (timer != null) timer.stop();
            super.removeNotify();
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            int w = getWidth();
            if (status == null) {
                g.setFont(Theme.font(Font.PLAIN, 14f));
                g.setColor(Theme.muted());
                String s = "Enter your token above to see the progress of your order.";
                g.drawString(s, (w - g.getFontMetrics().stringWidth(s)) / 2, 64);
                g.dispose();
                return;
            }
            boolean cancelled = status == OrderStatus.CANCELLED;
            int cur = cancelled ? -1 : status.ordinal() > 3 ? 3 : status.ordinal();
            int pad = 70, y = 40, r = 22;
            int step = (w - 2 * pad) / 3;
            for (int i = 0; i < 3; i++) {
                int x1 = pad + i * step + r, x2 = pad + (i + 1) * step - r;
                g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(i < cur ? Theme.success() : Theme.border());
                g.drawLine(x1, y, x2, y);
            }
            for (int i = 0; i < 4; i++) {
                int cx = pad + i * step;
                boolean done = i < cur || (cur == 3 && i == 3);
                boolean active = i == cur && cur != 3;
                if (active) {
                    float p = (float) (Math.sin(pulse) * .5 + .5);
                    g.setColor(Theme.alpha(Theme.accentA(), (int) (30 + 50 * (1 - p))));
                    float rr = r + 6 + 8 * p;
                    g.fill(new Ellipse2D.Float(cx - rr, y - rr, 2 * rr, 2 * rr));
                }
                if (done) {
                    g.setColor(Theme.success());
                    g.fill(new Ellipse2D.Float(cx - r, y - r, 2 * r, 2 * r));
                    Icons.paint(g, Icons.Kind.CHECK, cx - 11, y - 11, 22, Color.WHITE);
                } else if (active) {
                    g.setPaint(new GradientPaint(cx - r, y - r, Theme.accentA(), cx + r, y + r, Theme.accentB()));
                    g.fill(new Ellipse2D.Float(cx - r, y - r, 2 * r, 2 * r));
                    Icons.paint(g, ICONS[i], cx - 11, y - 11, 22, Color.WHITE);
                } else {
                    g.setColor(Theme.surface2());
                    g.fill(new Ellipse2D.Float(cx - r, y - r, 2 * r, 2 * r));
                    g.setColor(Theme.border());
                    g.setStroke(new BasicStroke(2f));
                    g.draw(new Ellipse2D.Float(cx - r, y - r, 2 * r, 2 * r));
                    Icons.paint(g, ICONS[i], cx - 11, y - 11, 22, Theme.faint());
                }
                g.setFont(Theme.font(Font.BOLD, 13f));
                g.setColor(done || active ? Theme.text() : Theme.faint());
                g.drawString(NAMES[i], cx - g.getFontMetrics().stringWidth(NAMES[i]) / 2, y + r + 24);
            }
            if (cancelled) {
                g.setColor(Theme.alpha(Theme.danger(), 28));
                g.fill(new RoundRectangle2D.Float(pad - 20, y - 24, w - 2 * pad + 40, 48, 24, 24));
                g.setFont(Theme.font(Font.BOLD, 14f));
                g.setColor(Theme.danger());
                String s = "Order cancelled. The items went back to stock.";
                g.drawString(s, (w - g.getFontMetrics().stringWidth(s)) / 2, y + 5);
            }
            g.dispose();
        }
    }

    private JPanel buildTrackPage() {
        JPanel page = Ui.panel(new BorderLayout(20, 0));

        // ---- left column: tracker + receipt ----
        JPanel colInner = Ui.panel(null);
        colInner.setLayout(new BoxLayout(colInner, BoxLayout.Y_AXIS));

        Ui.Card tracker = new Ui.Card(26, 22);
        tracker.setLayout(new BorderLayout(0, 14));
        tracker.add(new Ui.Label("Track your order", Ui.Label.Style.H2), BorderLayout.NORTH);
        JPanel mid = Ui.panel(new BorderLayout(0, 10));
        JPanel row = Ui.panel(new GridBagLayout());
        tokenField = new Ui.Field("Token number, e.g. 101", Icons.Kind.RECEIPT);
        tokenField.addActionListener(e -> checkStatus());
        cancelBtn = new Ui.Button("Cancel order", Icons.Kind.CLOSE, Ui.Button.Kind.DANGER, this::cancelOrder).size(150, 46);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(0, 0, 0, 10);
        row.add(tokenField, c);
        c.gridx = 1; c.weightx = 0; c.insets = new Insets(0, 0, 0, 10);
        row.add(new Ui.Button("Track", Icons.Kind.SEARCH, Ui.Button.Kind.PRIMARY, this::checkStatus).size(110, 46), c);
        c.gridx = 2; c.insets = new Insets(0, 0, 0, 0);
        row.add(cancelBtn, c);
        mid.add(row, BorderLayout.NORTH);
        stepper = new OrderStepper();
        mid.add(stepper, BorderLayout.CENTER);
        JPanel msg = Ui.panel(new GridLayout(2, 1, 0, 2));
        statusTitle = new Ui.Label(" ", Ui.Label.Style.H3);
        statusSub = new Ui.Label(" ", Ui.Label.Style.MUTED);
        msg.add(statusTitle);
        msg.add(statusSub);
        mid.add(msg, BorderLayout.SOUTH);
        tracker.add(mid, BorderLayout.CENTER);
        tracker.setAlignmentX(LEFT_ALIGNMENT);
        colInner.add(tracker);
        colInner.add(Ui.gap(0, 16));

        Ui.Card rc = new Ui.Card(26, 22);
        rc.setLayout(new BorderLayout(0, 12));
        rc.add(new Ui.Label("Order details", Ui.Label.Style.H3), BorderLayout.NORTH);
        receipt = Ui.panel(new GridBagLayout());
        rc.add(receipt, BorderLayout.CENTER);
        rc.setAlignmentX(LEFT_ALIGNMENT);
        colInner.add(rc);

        JPanel colHolder = new Ui.ScrollPanel(new BorderLayout());
        colHolder.add(colInner, BorderLayout.NORTH);
        colHolder.setBorder(new EmptyBorder(0, 0, 12, 6));
        page.add(new Ui.Scroll(colHolder), BorderLayout.CENTER);

        // ---- right column: orders placed in this session ----
        Ui.Card mine = new Ui.Card(26, 22);
        mine.setLayout(new BorderLayout(0, 12));
        mine.setPreferredSize(new Dimension(350, 100));
        mine.add(new Ui.Label("My orders", Ui.Label.Style.H2), BorderLayout.NORTH);
        myOrdersList = Ui.panel(null);
        myOrdersList.setLayout(new BoxLayout(myOrdersList, BoxLayout.Y_AXIS));
        JPanel holder = new Ui.ScrollPanel(new BorderLayout());
        holder.add(myOrdersList, BorderLayout.NORTH);
        mine.add(new Ui.Scroll(holder), BorderLayout.CENTER);
        page.add(mine, BorderLayout.EAST);
        return page;
    }

    /** One clickable row in "My orders". */
    private class TokenRow extends Ui.Hoverable {
        private final Order order;
        TokenRow(Order o) {
            order = o;
            setPreferredSize(new Dimension(100, 62));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
            onClick(() -> { tokenField.setText(String.valueOf(order.getToken())); showOrder(order); });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            int w = getWidth(), h = getHeight();
            g.setColor(Theme.mix(Theme.surface2(), Theme.text(), hover * .06f));
            g.fill(new RoundRectangle2D.Float(0, 2, w - 1, h - 5, 18, 18));
            g.setFont(Theme.font(Font.BOLD, 17f));
            g.setColor(Theme.accentA());
            g.drawString("#" + order.getToken(), 16, 28);
            g.setFont(Theme.font(Font.PLAIN, 12.5f));
            g.setColor(Theme.muted());
            g.drawString(order.getPlacedAt().format(TIME) + "  \u00B7  " + Theme.money(order.getTotal()), 16, 47);
            Color c = Theme.statusColor(order.getStatus());
            String s = order.getStatus().name().charAt(0) + order.getStatus().name().substring(1).toLowerCase();
            g.setFont(Theme.font(Font.BOLD, 11.5f));
            int pw = g.getFontMetrics().stringWidth(s) + 20;
            Ui.pill(g, s, w - pw - 12, (h - 24) / 2, Theme.alpha(c, 40), c);
            g.dispose();
        }
    }

    private void refreshMyOrders() {
        myOrdersList.removeAll();
        if (myTokens.isEmpty()) {
            Ui.Label l = new Ui.Label("<html><div style='width:210px'>Orders you place in this session will show up here.</div></html>", Ui.Label.Style.MUTED);
            l.setBorder(new EmptyBorder(4, 2, 0, 2));
            myOrdersList.add(l);
        } else {
            for (Integer t : myTokens) {
                Order o = app.orders.getOrder(t);
                if (o == null) continue;
                myOrdersList.add(new TokenRow(o));
                myOrdersList.add(Ui.gap(0, 8));
            }
        }
        myOrdersList.revalidate();
        myOrdersList.repaint();
    }

    private Integer parseToken() {
        try {
            return Integer.parseInt(tokenField.getText().trim().replace("#", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void checkStatus() {
        Integer token = parseToken();
        if (token == null) {
            app.toast("Enter a valid token number (for example 101).", Ui.Tone.WARN);
            return;
        }
        Order order = app.orders.getOrder(token);
        if (order == null) {
            showOrder(null);
            statusTitle.setText("No order found");
            statusSub.setText("There is no order with token " + token + ".");
            return;
        }
        showOrder(order);
    }

    private void cancelOrder() {
        Integer token = parseToken();
        if (token == null) {
            app.toast("Enter a valid token number (for example 101).", Ui.Tone.WARN);
            return;
        }
        if (!Ui.confirm(this, "Cancel order #" + token + "?", "The items will go back to stock. This cannot be undone.", "Cancel order", true)) {
            return;
        }
        try {
            app.orders.cancelOrder(token);
            app.log("Order " + token + " cancelled by the student. Items returned to stock.");
            app.refreshAll();
            app.toast("Order #" + token + " cancelled", Ui.Tone.INFO);
        } catch (InvalidOrderException ex) {
            Ui.notice(this, Ui.Tone.ERROR, "Cannot cancel", ex.getMessage());
        }
    }

    private void showOrder(Order o) {
        receipt.removeAll();
        if (o == null) {
            stepper.setStatus(null);
            statusTitle.setText(" ");
            statusSub.setText(" ");
            cancelBtn.setEnabled(false);
            receipt.add(new Ui.Label("Nothing to show yet.", Ui.Label.Style.MUTED));
            receipt.revalidate();
            receipt.repaint();
            return;
        }
        stepper.setStatus(o.getStatus());
        cancelBtn.setEnabled(o.getStatus() == OrderStatus.PLACED);
        Color col = Theme.statusColor(o.getStatus());
        switch (o.getStatus()) {
            case PLACED:
                statusTitle.setText("Order received");
                statusSub.setText("You are in the queue. The kitchen will start on it shortly.");
                break;
            case PREPARING:
                statusTitle.setText("Being prepared");
                statusSub.setText("Our kitchen is cooking your order right now.");
                break;
            case READY:
                statusTitle.setText("Ready for pickup!");
                statusSub.setText("Head to the counter and show your token.");
                break;
            case COLLECTED:
                statusTitle.setText("Collected. Enjoy your meal!");
                statusSub.setText("Thanks for ordering with Campus Canteen.");
                break;
            default:
                statusTitle.setText("Order cancelled");
                statusSub.setText("The items went back to stock.");
                break;
        }
        statusTitle.color(col);

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0; c.gridx = 0; c.gridwidth = 3; c.anchor = GridBagConstraints.WEST; c.insets = new Insets(0, 0, 10, 0);
        receipt.add(new Ui.Label("Token #" + o.getToken() + "  \u00B7  " + o.getCustomerName() + "  \u00B7  placed at "
                + o.getPlacedAt().format(TIME), Ui.Label.Style.MUTED), c);
        int y = 1;
        for (OrderLine l : o.getLines()) {
            c = new GridBagConstraints();
            c.gridy = y++; c.insets = new Insets(5, 0, 5, 0);
            c.gridx = 0; c.weightx = 1; c.anchor = GridBagConstraints.WEST; c.fill = GridBagConstraints.HORIZONTAL;
            receipt.add(new Ui.Label(l.getItem().getName(), Ui.Label.Style.BODY), c);
            c.gridx = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE; c.insets = new Insets(5, 20, 5, 20);
            receipt.add(new Ui.Label("x" + l.getQuantity(), Ui.Label.Style.MUTED), c);
            c.gridx = 2; c.anchor = GridBagConstraints.EAST; c.insets = new Insets(5, 0, 5, 0);
            receipt.add(new Ui.Label(Theme.money(l.getSubtotal()), Ui.Label.Style.BOLD), c);
        }
        c = new GridBagConstraints();
        c.gridy = y; c.gridx = 0; c.weightx = 1; c.anchor = GridBagConstraints.WEST; c.insets = new Insets(14, 0, 0, 0);
        receipt.add(new Ui.Label("Total", Ui.Label.Style.H3), c);
        c.gridx = 1; c.weightx = 0; c.gridwidth = 2; c.anchor = GridBagConstraints.EAST;
        receipt.add(new Ui.Label(Theme.money(o.getTotal()), Ui.Label.Style.H2).color(Theme.accentA()), c);
        receipt.revalidate();
        receipt.repaint();
    }

    // =====================================================================
    //  Refresh / reset
    // =====================================================================

    /** Starts a fresh student session (called when someone enters as a student). */
    public void reset() {
        cart.clear();
        myTokens.clear();
        category = "All";
        query = "";
        searchField.setText("");
        nameField.setText("");
        tokenField.setText("");
        showOrder(null);
        statusTitle.color(null);
        showPage("menu");
    }

    @Override public void refresh() {
        for (MenuItem item : app.menu.getAllItems()) {
            if (!cards.containsKey(item.getId())) cards.put(item.getId(), new MenuCard(item));
        }
        rebuildChips();
        applyFilter();
        refreshCart();
        updateCards();
        refreshMyOrders();
        Integer t = parseToken();
        if (t != null && app.orders.getOrder(t) != null) showOrder(app.orders.getOrder(t));
    }
}
