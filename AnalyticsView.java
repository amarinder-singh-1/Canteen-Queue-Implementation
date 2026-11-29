import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Sales analytics for the current day: counters, item bar chart, category donut,
 * status counts and the text report. "Start new day" saves today's report and resets everything to zero.
 */
public class AnalyticsView extends JPanel implements CanteenApp.Refreshable {

    private static final Color[] PALETTE = {
            new Color(0x7B6CFF), new Color(0x2EC6FF), new Color(0xFF8A3D),
            new Color(0x2FD37B), new Color(0xFF4E7A), new Color(0xFFB62E)};

    private final CanteenApp app;
    private final Kpi orders, revenue, average, best;
    private final Ui.Label dayLabel = new Ui.Label("", Ui.Label.Style.BOLD);
    private final BarChart bars = new BarChart();
    private final DonutChart donut = new DonutChart();
    private final JPanel statusRow = Ui.panel(new FlowLayout(FlowLayout.LEFT, 10, 0));
    private final JTextArea report = new Ui.TextArea();

    public AnalyticsView(CanteenApp app) {
        super(new BorderLayout());
        setOpaque(false);
        this.app = app;

        orders = new Kpi("Orders today", Icons.Kind.RECEIPT, () -> Theme.accentA());
        revenue = new Kpi("Revenue", Icons.Kind.CHART, Theme::success);
        average = new Kpi("Average order", Icons.Kind.CART, Theme::info);
        best = new Kpi("Best seller", Icons.Kind.FLAME, () -> new Color(0xFF8A3D));

        JPanel body = Ui.panel(null);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        // toolbar
        JPanel bar = Ui.panel(new BorderLayout());
        bar.add(dayLabel, BorderLayout.WEST);
        JPanel btns = Ui.panel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.add(new Ui.Button("Refresh", Icons.Kind.REFRESH, Ui.Button.Kind.SECONDARY, () -> { app.refreshAll(); bars.play(); }).size(120, 42));
        btns.add(new Ui.Button("Export report", Icons.Kind.DOWNLOAD, Ui.Button.Kind.SECONDARY, this::export).size(150, 42));
        btns.add(new Ui.Button("Start new day", Icons.Kind.RESET, Ui.Button.Kind.PRIMARY, this::startNewDay).size(160, 42));
        bar.add(btns, BorderLayout.EAST);
        bar.setAlignmentX(LEFT_ALIGNMENT);
        bar.setBorder(new EmptyBorder(0, 4, 8, 6));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        body.add(bar);

        JPanel kpis = Ui.panel(new GridLayout(1, 4, 6, 0));
        kpis.add(orders);
        kpis.add(revenue);
        kpis.add(average);
        kpis.add(best);
        kpis.setAlignmentX(LEFT_ALIGNMENT);
        kpis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        body.add(kpis);
        body.add(Ui.gap(0, 10));

        Ui.Card barCard = new Ui.Card(26, 20);
        barCard.setLayout(new BorderLayout(0, 8));
        barCard.add(new Ui.Label("Items sold (top 8)", Ui.Label.Style.H3), BorderLayout.NORTH);
        barCard.add(bars, BorderLayout.CENTER);
        Ui.Card donutCard = new Ui.Card(26, 20);
        donutCard.setLayout(new BorderLayout(0, 8));
        donutCard.add(new Ui.Label("Revenue by category", Ui.Label.Style.H3), BorderLayout.NORTH);
        donutCard.add(donut, BorderLayout.CENTER);
        donutCard.setPreferredSize(new Dimension(400, 100));
        JPanel charts = Ui.panel(new BorderLayout(6, 0));
        charts.add(barCard, BorderLayout.CENTER);
        charts.add(donutCard, BorderLayout.EAST);
        charts.setPreferredSize(new Dimension(100, 350));
        charts.setAlignmentX(LEFT_ALIGNMENT);
        charts.setMaximumSize(new Dimension(Integer.MAX_VALUE, 350));
        body.add(charts);
        body.add(Ui.gap(0, 10));

        Ui.Card statusCard = new Ui.Card(26, 16);
        statusCard.setLayout(new BorderLayout(14, 0));
        statusCard.add(new Ui.Label("Order status", Ui.Label.Style.H3), BorderLayout.WEST);
        statusCard.add(statusRow, BorderLayout.CENTER);
        statusCard.setAlignmentX(LEFT_ALIGNMENT);
        statusCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        body.add(statusCard);
        body.add(Ui.gap(0, 10));

        Ui.Card reportCard = new Ui.Card(26, 18);
        reportCard.setLayout(new BorderLayout(0, 8));
        reportCard.add(new Ui.Label("Daily sales report", Ui.Label.Style.H3), BorderLayout.NORTH);
        Ui.Scroll rs = new Ui.Scroll(report);
        rs.setPreferredSize(new Dimension(100, 270));
        reportCard.add(rs, BorderLayout.CENTER);
        reportCard.setAlignmentX(LEFT_ALIGNMENT);
        reportCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 330));
        body.add(reportCard);

        JPanel holder = new Ui.ScrollPanel(new BorderLayout());
        holder.add(body, BorderLayout.NORTH);
        holder.setBorder(new EmptyBorder(0, 0, 10, 6));
        add(new Ui.Scroll(holder), BorderLayout.CENTER);
    }

    // ---------------- actions ----------------

    private void export() {
        app.analytics.exportToFile("sales_report.txt");
        app.log("Sales report exported to sales_report.txt");
        app.toast("Report saved to sales_report.txt", Ui.Tone.SUCCESS);
    }

    private void startNewDay() {
        boolean ok = Ui.confirm(this, "Start a new day?",
                "Today's report is saved in the reports folder and every graph and counter starts again from zero. "
                        + "Orders still in the kitchen stay in the queue.", "Start new day", false);
        if (!ok) return;
        File f = app.analytics.startNewDay();
        app.log("Admin started a new day. Previous report " + (f != null ? "saved to " + f.getPath() : "could not be saved") + ".");
        app.toast(f != null ? "New day started. Report saved." : "New day started.", Ui.Tone.SUCCESS);
        app.refreshAll();
        bars.play();
    }

    // ---------------- charts ----------------

    private class BarChart extends JComponent {
        private float prog = 1f;
        private Timer timer;

        BarChart() { setPreferredSize(new Dimension(300, 250)); }

        void play() {
            prog = 0f;
            if (timer != null) timer.stop();
            timer = new Timer(16, e -> {
                prog += (1.02f - prog) * .12f;
                if (prog >= .995f) { prog = 1f; ((Timer) e.getSource()).stop(); }
                repaint();
            });
            timer.start();
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            int w = getWidth(), h = getHeight();
            Map<String, Integer> data = app.analytics.getItemsSold();
            if (data.isEmpty()) {
                Icons.paint(g, Icons.Kind.CHART, w / 2.0 - 20, h / 2.0 - 50, 40, Theme.faint());
                g.setFont(Theme.font(Font.BOLD, 15f));
                g.setColor(Theme.text());
                String a = "No sales yet today";
                g.drawString(a, (w - g.getFontMetrics().stringWidth(a)) / 2, h / 2 + 22);
                g.setFont(Theme.font(Font.PLAIN, 13f));
                g.setColor(Theme.muted());
                String b = "Bars appear as soon as orders come in.";
                g.drawString(b, (w - g.getFontMetrics().stringWidth(b)) / 2, h / 2 + 44);
                g.dispose();
                return;
            }
            int count = Math.min(8, data.size());
            int labelW = 140, valueW = 40;
            int barMax = Math.max(20, w - labelW - valueW - 10);
            int rowH = Math.max(24, Math.min(40, h / count));
            int max = data.values().iterator().next();
            int i = 0;
            for (Map.Entry<String, Integer> e : data.entrySet()) {
                if (i >= count) break;
                int y = i * rowH;
                g.setFont(Theme.font(Font.PLAIN, 13.5f));
                FontMetrics fm = g.getFontMetrics();
                String label = e.getKey();
                while (label.length() > 3 && fm.stringWidth(label) > labelW - 10) label = label.substring(0, label.length() - 1);
                g.setColor(Theme.muted());
                g.drawString(label, 0, y + (rowH + fm.getAscent() - fm.getDescent()) / 2);
                int len = Math.max(8, (int) ((double) e.getValue() / max * barMax * prog));
                Color c = Theme.mix(Theme.accentA(), Theme.accentB(), count == 1 ? 0 : i / (float) (count - 1));
                g.setColor(Theme.alpha(Theme.text(), 14));
                g.fill(new RoundRectangle2D.Float(labelW, y + 7, barMax, rowH - 14, rowH - 14, rowH - 14));
                g.setPaint(new GradientPaint(labelW, 0, c, labelW + len, 0, Theme.mix(c, Color.WHITE, .22f)));
                g.fill(new RoundRectangle2D.Float(labelW, y + 7, len, rowH - 14, rowH - 14, rowH - 14));
                g.setFont(Theme.font(Font.BOLD, 13.5f));
                g.setColor(Theme.text());
                g.drawString(String.valueOf(e.getValue()), labelW + barMax + 12, y + (rowH + fm.getAscent() - fm.getDescent()) / 2);
                i++;
            }
            g.dispose();
        }
    }

    private class DonutChart extends JComponent {
        DonutChart() { setPreferredSize(new Dimension(300, 250)); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            int w = getWidth(), h = getHeight();
            Map<String, Double> data = app.analytics.getCategoryRevenue();
            double total = 0;
            for (double v : data.values()) total += v;
            int d = Math.min(h - 70, w / 2 + 10);
            d = Math.max(110, Math.min(d, 190));
            int cx = 14, cy = (h - d) / 2;
            float thick = 26f;
            g.setStroke(new BasicStroke(thick, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            if (total <= 0) {
                g.setColor(Theme.alpha(Theme.text(), 18));
                g.draw(new Ellipse2D.Float(cx + thick / 2, cy + thick / 2, d - thick, d - thick));
            } else {
                double start = 90;
                int i = 0;
                for (Map.Entry<String, Double> e : data.entrySet()) {
                    double ext = -360.0 * e.getValue() / total;
                    g.setColor(PALETTE[i % PALETTE.length]);
                    g.draw(new Arc2D.Double(cx + thick / 2, cy + thick / 2, d - thick, d - thick, start, ext + (data.size() > 1 ? 1.5 : 0), Arc2D.OPEN));
                    start += ext;
                    i++;
                }
            }
            g.setFont(Theme.font(Font.BOLD, 20f));
            g.setColor(Theme.text());
            String t = Theme.money(total);
            g.drawString(t, cx + (d - g.getFontMetrics().stringWidth(t)) / 2, cy + d / 2 + 2);
            g.setFont(Theme.font(Font.PLAIN, 12f));
            g.setColor(Theme.muted());
            String s = "revenue";
            g.drawString(s, cx + (d - g.getFontMetrics().stringWidth(s)) / 2, cy + d / 2 + 20);

            int lx = cx + d + 26, ly = Math.max(10, (h - data.size() * 34) / 2);
            if (data.isEmpty()) {
                g.setFont(Theme.font(Font.PLAIN, 13.5f));
                g.setColor(Theme.muted());
                g.drawString("No sales yet", lx, h / 2 + 5);
            }
            int i = 0;
            for (Map.Entry<String, Double> e : data.entrySet()) {
                int y = ly + i * 34;
                g.setColor(PALETTE[i % PALETTE.length]);
                g.fill(new RoundRectangle2D.Float(lx, y + 4, 12, 12, 5, 5));
                g.setFont(Theme.font(Font.BOLD, 13.5f));
                g.setColor(Theme.text());
                g.drawString(e.getKey(), lx + 22, y + 15);
                g.setFont(Theme.font(Font.PLAIN, 12.5f));
                g.setColor(Theme.muted());
                g.drawString(Theme.money(e.getValue()) + "  \u00B7  " + Math.round(e.getValue() / total * 100) + "%", lx + 22, y + 31);
                i++;
            }
            g.dispose();
        }
    }

    // ---------------- refresh ----------------

    @Override public void refresh() {
        SalesAnalytics a = app.analytics;
        dayLabel.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH))
                + "   \u00B7   tracking since " + a.getDayStart().format(DateTimeFormatter.ofPattern("HH:mm")));
        int valid = a.getValidOrderCount();
        orders.set(String.valueOf(a.getTotalOrderCount()), a.getStatusCount(OrderStatus.CANCELLED) + " cancelled");
        revenue.set(Theme.money(a.getRevenue()), "excluding cancelled orders");
        average.set(valid == 0 ? Theme.money(0) : Theme.money(a.getAverageOrderValue()), "per valid order");
        Map<String, Integer> sold = a.getItemsSold();
        if (sold.isEmpty()) {
            best.set("-", "no sales yet");
        } else {
            Map.Entry<String, Integer> top = sold.entrySet().iterator().next();
            best.set(top.getKey(), top.getValue() + " sold");
        }

        statusRow.removeAll();
        OrderStatus[] all = {OrderStatus.PLACED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.COLLECTED, OrderStatus.CANCELLED};
        String[] names = {"Waiting", "Preparing", "Ready", "Collected", "Cancelled"};
        for (int i = 0; i < all.length; i++) {
            statusRow.add(new Ui.Badge(names[i] + "  " + a.getStatusCount(all[i]), Theme.statusColor(all[i])));
        }
        statusRow.revalidate();
        statusRow.repaint();

        report.setText(a.buildReport());
        report.setCaretPosition(0);
        bars.repaint();
        donut.repaint();
    }
}
