import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Live queue for kitchen staff and admins: counters, the FIFO queue strip,
 * the order table and the start / ready / collected buttons.
 * This is where the full estimated time lives (students never see it).
 */
public class KitchenView extends JPanel implements CanteenApp.Refreshable {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final CanteenApp app;
    private final Kpi waiting, preparing, ready, queueTime;
    private final QueueStrip strip = new QueueStrip();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Token", "Customer", "Items", "Total", "Status", "Queue", "Est. Wait", "Placed"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final CardLayout tableCards = new CardLayout();
    private final JPanel tableHost = Ui.panel(tableCards);

    public KitchenView(CanteenApp app) {
        super(new BorderLayout(0, 16));
        setOpaque(false);
        this.app = app;

        waiting = new Kpi("Waiting", Icons.Kind.CLOCK, Theme::warn);
        preparing = new Kpi("Preparing", Icons.Kind.FLAME, () -> new Color(0xFF8A3D));
        ready = new Kpi("Ready for pickup", Icons.Kind.BOX, Theme::success);
        queueTime = new Kpi("Full estimated time", Icons.Kind.CLOCK, () -> Theme.accentA());
        JPanel kpis = Ui.panel(new GridLayout(1, 4, 6, 0));
        kpis.add(waiting);
        kpis.add(preparing);
        kpis.add(ready);
        kpis.add(queueTime);

        JPanel buttons = Ui.panel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.add(new Ui.Button("Start preparing next", Icons.Kind.PLAY, Ui.Button.Kind.PRIMARY, this::startNext).size(210, 44));
        buttons.add(new Ui.Button("Mark selected READY", Icons.Kind.CHECK, Ui.Button.Kind.SUCCESS, () -> changeSelected(true)).size(210, 44));
        buttons.add(new Ui.Button("Mark selected COLLECTED", Icons.Kind.BOX, Ui.Button.Kind.SECONDARY, () -> changeSelected(false)).size(240, 44));

        JPanel top = Ui.panel(new BorderLayout(0, 12));
        top.add(kpis, BorderLayout.NORTH);
        top.add(strip, BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        Ui.Scroll sc = Ui.styledTable(table, 4, 0);
        int[] widths = {90, 120, 320, 90, 130, 80, 110, 80};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        Ui.Card tableCard = new Ui.Card(26, 10);
        tableCard.setLayout(new BorderLayout());
        tableHost.add(sc, "table");
        tableHost.add(new EmptyState(), "empty");
        tableCard.add(tableHost, BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);
    }

    private static class EmptyState extends JComponent {
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            int w = getWidth(), h = getHeight();
            g.setColor(Theme.alpha(Theme.accentA(), 30));
            g.fillOval(w / 2 - 40, h / 2 - 78, 80, 80);
            Icons.paint(g, Icons.Kind.RECEIPT, w / 2.0 - 20, h / 2.0 - 58, 40, Theme.accentA());
            g.setFont(Theme.font(Font.BOLD, 16f));
            g.setColor(Theme.text());
            String a = "No orders yet";
            g.drawString(a, (w - g.getFontMetrics().stringWidth(a)) / 2, h / 2 + 30);
            g.setFont(Theme.font(Font.PLAIN, 13.5f));
            g.setColor(Theme.muted());
            String b = "Orders placed by students will appear here.";
            g.drawString(b, (w - g.getFontMetrics().stringWidth(b)) / 2, h / 2 + 54);
            g.dispose();
        }
    }

    /** FIFO queue drawn as a row of token chips. */
    private static class QueueStrip extends JComponent {
        private List<Order> queue = new ArrayList<>();

        QueueStrip() { setPreferredSize(new Dimension(100, 84)); }

        void setQueue(List<Order> q) { queue = q; repaint(); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            int w = getWidth(), h = getHeight() - 8;
            g.setColor(Theme.surface());
            g.fill(new RoundRectangle2D.Float(0, 0, w - 1, h, 22, 22));
            g.setColor(Theme.border());
            g.draw(new RoundRectangle2D.Float(0, 0, w - 1, h, 22, 22));
            g.setFont(Theme.font(Font.BOLD, 11.5f));
            g.setColor(Theme.muted());
            g.drawString("FIFO QUEUE  (first in, first out)", 20, 26);
            if (queue.isEmpty()) {
                g.setFont(Theme.font(Font.PLAIN, 14f));
                g.drawString("The queue is empty.", 20, 56);
                g.dispose();
                return;
            }
            int x = 20, cw = 92, ch = 32, y = 36, gap = 30;
            int fit = Math.max(1, (w - 40 - 80) / (cw + gap));
            for (int i = 0; i < queue.size(); i++) {
                if (i >= fit) {
                    g.setFont(Theme.font(Font.BOLD, 13f));
                    g.setColor(Theme.muted());
                    g.drawString("+" + (queue.size() - i) + " more", x, y + 21);
                    break;
                }
                Order o = queue.get(i);
                boolean prep = o.getStatus() == OrderStatus.PREPARING;
                RoundRectangle2D chip = new RoundRectangle2D.Float(x, y, cw, ch, ch, ch);
                if (prep) {
                    g.setPaint(new GradientPaint(x, y, Theme.accentA(), x + cw, y + ch, Theme.accentB()));
                    g.fill(chip);
                    Icons.paint(g, Icons.Kind.FLAME, x + 10, y + 8, 16, Color.WHITE);
                } else {
                    g.setColor(Theme.surface2());
                    g.fill(chip);
                    g.setColor(Theme.border());
                    g.draw(chip);
                }
                g.setFont(Theme.font(Font.BOLD, 14f));
                g.setColor(prep ? Color.WHITE : Theme.text());
                String t = "#" + o.getToken();
                g.drawString(t, x + (prep ? 32 : (cw - g.getFontMetrics().stringWidth(t)) / 2), y + 21);
                x += cw;
                if (i < queue.size() - 1) {
                    g.setColor(Theme.faint());
                    g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.drawLine(x + 7, y + ch / 2, x + gap - 9, y + ch / 2);
                    g.drawLine(x + gap - 14, y + ch / 2 - 5, x + gap - 9, y + ch / 2);
                    g.drawLine(x + gap - 14, y + ch / 2 + 5, x + gap - 9, y + ch / 2);
                    x += gap;
                }
            }
            g.dispose();
        }
    }

    // ---------------- actions ----------------

    private void startNext() {
        try {
            Order o = app.kitchen.startNext();
            app.log("Kitchen started token " + o.getToken() + " (" + o.getCustomerName() + "): " + o.itemSummary());
            app.toast("Started order #" + o.getToken(), Ui.Tone.SUCCESS);
            app.refreshAll();
        } catch (InvalidOrderException ex) {
            Ui.notice(this, Ui.Tone.WARN, "Cannot do that", ex.getMessage());
        }
    }

    private void changeSelected(boolean markReady) {
        int row = table.getSelectedRow();
        if (row < 0) {
            app.toast("Select an order in the table first.", Ui.Tone.WARN);
            return;
        }
        int token = (Integer) model.getValueAt(table.convertRowIndexToModel(row), 0);
        try {
            if (markReady) {
                app.kitchen.markReady(token);
                app.log("Token " + token + " is READY for pickup.");
                app.toast("Order #" + token + " is ready for pickup", Ui.Tone.SUCCESS);
            } else {
                app.kitchen.markCollected(token);
                app.log("Token " + token + " COLLECTED by the student.");
                app.toast("Order #" + token + " collected", Ui.Tone.INFO);
            }
            app.refreshAll();
        } catch (InvalidOrderException ex) {
            Ui.notice(this, Ui.Tone.ERROR, "Cannot do that", ex.getMessage());
        }
    }

    private static int statusRank(OrderStatus s) {
        switch (s) {
            case PREPARING: return 0;
            case PLACED: return 1;
            case READY: return 2;
            case COLLECTED: return 3;
            default: return 4;
        }
    }

    // ---------------- refresh ----------------

    @Override public void refresh() {
        int selToken = -1;
        int sr = table.getSelectedRow();
        if (sr >= 0) selToken = (Integer) model.getValueAt(sr, 0);

        List<Order> list = new ArrayList<>();
        for (Order o : app.orders.getAllOrders()) {
            boolean active = o.getStatus() == OrderStatus.PLACED || o.getStatus() == OrderStatus.PREPARING
                    || o.getStatus() == OrderStatus.READY;
            if (active || !app.analytics.isClosed(o)) list.add(o);   // old, finished orders of a closed day are hidden
        }
        list.sort(Comparator.comparingInt((Order o) -> statusRank(o.getStatus())).thenComparingInt(Order::getToken));

        model.setRowCount(0);
        for (Order o : list) {
            boolean inQueue = o.getStatus() == OrderStatus.PLACED || o.getStatus() == OrderStatus.PREPARING;
            model.addRow(new Object[]{o.getToken(), o.getCustomerName(), o.itemSummary(), Theme.money(o.getTotal()),
                    o.getStatus().name(),
                    inQueue ? String.valueOf(app.orders.getQueuePosition(o)) : "-",
                    inQueue ? "~" + app.orders.getEstimatedWaitMinutes(o) + " min" : "-",
                    o.getPlacedAt().format(TIME)});
            if (o.getToken() == selToken) table.setRowSelectionInterval(model.getRowCount() - 1, model.getRowCount() - 1);
        }
        tableCards.show(tableHost, list.isEmpty() ? "empty" : "table");

        List<Order> queue = app.orders.getQueueSnapshot();
        strip.setQueue(queue);
        int w = 0, p = 0, r = 0, total = 0;
        for (Order o : app.orders.getAllOrders()) {
            if (o.getStatus() == OrderStatus.PLACED) w++;
            else if (o.getStatus() == OrderStatus.PREPARING) p++;
            else if (o.getStatus() == OrderStatus.READY) r++;
        }
        for (Order o : queue) total += o.getPrepMinutes();
        waiting.set(String.valueOf(w), w == 1 ? "order in the queue" : "orders in the queue");
        preparing.set(String.valueOf(p), "being cooked now");
        ready.set(String.valueOf(r), "waiting for collection");
        queueTime.set(queue.isEmpty() ? "0 min" : "~" + total + " min", "to clear all queued orders");
        repaint();
    }
}
