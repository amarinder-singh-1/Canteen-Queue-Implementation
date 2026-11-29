import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Admin page: exact stock numbers and prep times for every dish, stock updates,
 * and a form to add new dishes (with an optional photo).
 */
public class AdminView extends JPanel implements CanteenApp.Refreshable {

    private final CanteenApp app;
    private final JPanel list = Ui.panel(null);
    private final Ui.Label count = new Ui.Label("", Ui.Label.Style.H3);

    private Ui.Field nameField, categoryField, priceField, prepField, stockField;
    private JPanel catChips;
    private PhotoPick photoPick;
    private File chosenPhoto;

    public AdminView(CanteenApp app) {
        super(new BorderLayout(20, 0));
        setOpaque(false);
        this.app = app;

        // ---- left: all dishes with stock controls ----
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        JPanel holder = new Ui.ScrollPanel(new BorderLayout());
        holder.add(list, BorderLayout.NORTH);
        holder.setBorder(new EmptyBorder(0, 0, 10, 6));
        JPanel left = Ui.panel(new BorderLayout(0, 10));
        count.setBorder(new EmptyBorder(0, 4, 0, 0));
        left.add(count, BorderLayout.NORTH);
        left.add(new Ui.Scroll(holder), BorderLayout.CENTER);
        add(left, BorderLayout.CENTER);

        add(buildForm(), BorderLayout.EAST);
    }

    // =====================================================================
    //  Stock list
    // =====================================================================

    private static class StockBar extends JComponent {
        private MenuItem item;
        StockBar(MenuItem item) { this.item = item; setPreferredSize(new Dimension(100, 22)); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            int stock = item.getStock();
            Color c = stock == 0 ? Theme.danger() : stock <= MenuItem.LOW_STOCK_LIMIT ? Theme.warn() : stock <= 15 ? Theme.info() : Theme.success();
            String label = stock == 0 ? "Sold out" : stock <= MenuItem.LOW_STOCK_LIMIT ? stock + " left (low)" : stock + " in stock";
            g.setFont(Theme.font(Font.BOLD, 12.5f));
            FontMetrics fm = g.getFontMetrics();
            int tw = fm.stringWidth(label) + 12;
            int bw = getWidth() - tw, y = (getHeight() - 8) / 2;
            g.setColor(Theme.alpha(Theme.text(), 18));
            g.fill(new RoundRectangle2D.Float(0, y, bw, 8, 8, 8));
            int fw = (int) (bw * Math.min(1.0, stock / 60.0));
            if (fw > 0) {
                g.setPaint(new GradientPaint(0, 0, c, bw, 0, Theme.mix(c, Color.WHITE, .25f)));
                g.fill(new RoundRectangle2D.Float(0, y, Math.max(8, fw), 8, 8, 8));
            }
            g.setColor(c);
            g.drawString(label, bw + 12, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    private class Thumb extends JComponent {
        private final MenuItem item;
        Thumb(MenuItem item) { this.item = item; setPreferredSize(new Dimension(64, 64)); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            double dpi = Math.max(1.0, g.getTransform().getScaleX());
            g.drawImage(Ui.roundedPhoto(item, 64, 64, 18, false, 1.0, dpi), 0, 0, 64, 64, null);
            g.dispose();
        }
    }

    private JPanel stockRow(MenuItem item) {
        Ui.Card row = new Ui.Card(22, 0).noShadow();
        row.setLayout(new BorderLayout(16, 0));
        row.setBorder(new EmptyBorder(Ui.SH + 12, Ui.SH + 14, Ui.SH + 12, Ui.SH + 14));
        row.add(new Thumb(item), BorderLayout.WEST);

        JPanel mid = Ui.panel(new GridLayout(3, 1, 0, 3));
        mid.add(new Ui.Label(item.getName(), Ui.Label.Style.H3));
        mid.add(new Ui.Label(item.getCategory() + "  \u00B7  " + Theme.money(item.getPrice()) + "  \u00B7  " + item.getPrepMinutes() + " min prep", Ui.Label.Style.MUTED).size(13, false));
        mid.add(new StockBar(item));
        row.add(mid, BorderLayout.CENTER);

        Ui.Stepper st = new Ui.Stepper(item.getStock(), 0, 999);
        Ui.Button upd = new Ui.Button("Save", Icons.Kind.CHECK, Ui.Button.Kind.PRIMARY, () -> updateStock(item, st.getValue())).size(84, 38);
        JPanel right = Ui.panel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        right.add(st);
        right.add(upd);
        row.add(right, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        row.setPreferredSize(new Dimension(100, 108));
        return row;
    }

    private void updateStock(MenuItem item, int newStock) {
        if (app.menu.updateStock(item.getId(), newStock)) {
            app.menu.save();
            app.log("Admin set stock of " + item.getName() + " to " + newStock + ".");
            app.toast("Stock of " + item.getName() + " set to " + newStock, Ui.Tone.SUCCESS);
            app.refreshAll();
        } else {
            Ui.notice(this, Ui.Tone.ERROR, "Cannot do that", "Could not update stock.");
        }
    }

    // =====================================================================
    //  Add-item form
    // =====================================================================

    /** Click-to-choose photo box with a preview. */
    private class PhotoPick extends Ui.Hoverable {
        private BufferedImage preview;

        PhotoPick() {
            setPreferredSize(new Dimension(100, 120));
            onClick(AdminView.this::choosePhoto);
        }

        void setPreview(BufferedImage img) { preview = img; repaint(); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.hq(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 18, 18);
            if (preview != null) {
                double sc = Math.max((double) w / preview.getWidth(), (double) h / preview.getHeight());
                int dw = (int) Math.round(preview.getWidth() * sc), dh = (int) Math.round(preview.getHeight() * sc);
                BufferedImage buf = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                Graphics2D b = buf.createGraphics();
                Ui.hq(b);
                b.drawImage(preview, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
                java.awt.geom.Area outside = new java.awt.geom.Area(new Rectangle(0, 0, w, h));
                outside.subtract(new java.awt.geom.Area(shape));
                b.setComposite(AlphaComposite.Clear);
                b.fill(outside);
                b.dispose();
                g.drawImage(buf, 0, 0, null);
                g.setColor(new Color(0, 0, 0, (int) (hover * 110)));
                g.fill(shape);
                if (hover > .05f) {
                    g.setFont(Theme.font(Font.BOLD, 13f));
                    g.setColor(Color.WHITE);
                    String s = "Change photo";
                    g.drawString(s, (w - g.getFontMetrics().stringWidth(s)) / 2, h / 2 + 5);
                }
            } else {
                g.setColor(Theme.mix(Theme.surface2(), Theme.text(), hover * .06f));
                g.fill(shape);
                g.setColor(Theme.accentA());
                g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{6f, 6f}, 0f));
                g.draw(shape);
                Icons.paint(g, Icons.Kind.IMAGE, w / 2.0 - 15, h / 2.0 - 30, 30, Theme.accentA());
                g.setFont(Theme.font(Font.BOLD, 13f));
                g.setColor(Theme.text());
                String s = "Choose a dish photo";
                g.drawString(s, (w - g.getFontMetrics().stringWidth(s)) / 2, h / 2 + 18);
                g.setFont(Theme.font(Font.PLAIN, 12f));
                g.setColor(Theme.muted());
                String s2 = "Optional \u00B7 JPG or PNG";
                g.drawString(s2, (w - g.getFontMetrics().stringWidth(s2)) / 2, h / 2 + 38);
            }
            g.dispose();
        }
    }

    private static JPanel labeled(String caption, JComponent field) {
        JPanel p = Ui.panel(new BorderLayout(0, 6));
        p.add(new Ui.Label(caption.toUpperCase(), Ui.Label.Style.CAPTION), BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private JComponent buildForm() {
        Ui.Card card = new Ui.Card(26, 22);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(left(new Ui.Label("Add a new dish", Ui.Label.Style.H2)));
        card.add(Ui.gap(0, 14));

        nameField = new Ui.Field("e.g. Paneer Wrap", null);
        categoryField = new Ui.Field("e.g. Snacks", null);
        priceField = new Ui.Field("Rs.", null);
        prepField = new Ui.Field("min", null);
        stockField = new Ui.Field("qty", null);
        card.add(left(labeled("Item name", nameField)));
        card.add(Ui.gap(0, 12));
        card.add(left(labeled("Category", categoryField)));
        card.add(Ui.gap(0, 8));
        catChips = Ui.panel(new GridLayout(0, 2, 6, 6));
        card.add(left(catChips));
        card.add(Ui.gap(0, 12));

        JPanel nums = Ui.panel(new GridLayout(1, 3, 10, 0));
        nums.add(labeled("Price", priceField));
        nums.add(labeled("Prep (min)", prepField));
        nums.add(labeled("Stock", stockField));
        card.add(left(nums));
        card.add(Ui.gap(0, 12));

        photoPick = new PhotoPick();
        card.add(left(labeled("Photo", photoPick)));
        card.add(Ui.gap(0, 16));
        Ui.Button add = new Ui.Button("Add item to menu", Icons.Kind.PLUS, Ui.Button.Kind.PRIMARY, this::addMenuItem).size(100, 50);
        add.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        card.add(left(add));

        JPanel holder = new Ui.ScrollPanel(new BorderLayout());
        holder.add(card, BorderLayout.NORTH);
        holder.setBorder(new EmptyBorder(0, 0, 8, 6));
        Ui.Scroll sc = new Ui.Scroll(holder);
        sc.setPreferredSize(new Dimension(370, 100));
        return sc;
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        return c;
    }

    private void choosePhoto() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Choose a dish photo");
        fc.setFileFilter(new FileNameExtensionFilter("Pictures (JPG, PNG)", "jpg", "jpeg", "png"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            BufferedImage img = ImageIO.read(fc.getSelectedFile());
            if (img == null) throw new IOException("not a picture");
            chosenPhoto = fc.getSelectedFile();
            photoPick.setPreview(img);
        } catch (IOException e) {
            Ui.notice(this, Ui.Tone.ERROR, "Cannot use that file", "Please choose a JPG or PNG picture.");
        }
    }

    private void addMenuItem() {
        String name = nameField.getText().trim();
        String category = categoryField.getText().trim();
        double price;
        int prep, stock;
        try {
            price = Double.parseDouble(priceField.getText().trim());
            prep = Integer.parseInt(prepField.getText().trim());
            stock = Integer.parseInt(stockField.getText().trim());
        } catch (NumberFormatException e) {
            Ui.notice(this, Ui.Tone.ERROR, "Check the numbers", "Price, prep time and stock must be valid numbers.");
            return;
        }
        if (name.isEmpty() || category.isEmpty() || name.contains("|") || category.contains("|")
                || price <= 0 || prep <= 0 || stock < 0) {
            Ui.notice(this, Ui.Tone.ERROR, "Missing details", "Please fill every field with valid values (price and prep time above 0).");
            return;
        }
        MenuItem item = app.menu.addItem(name, category, price, prep, stock);
        app.menu.save();
        if (chosenPhoto != null) {
            try {
                ImageStore.saveCustom(name, chosenPhoto);
            } catch (IOException e) {
                Ui.notice(this, Ui.Tone.WARN, "Photo not saved", e.getMessage());
            }
        }
        app.log("Admin added menu item #" + item.getId() + ": " + item.getName() + " (" + category + ") Rs."
                + String.format("%.2f", price) + ", stock " + stock + ".");
        app.toast(name + " added to the menu", Ui.Tone.SUCCESS);
        nameField.setText("");
        categoryField.setText("");
        priceField.setText("");
        prepField.setText("");
        stockField.setText("");
        chosenPhoto = null;
        photoPick.setPreview(null);
        app.refreshAll();
    }

    // =====================================================================
    //  Refresh
    // =====================================================================

    @Override public void refresh() {
        list.removeAll();
        int n = 0;
        for (MenuItem item : app.menu.getAllItems()) {
            list.add(stockRow(item));
            list.add(Ui.gap(0, 8));
            n++;
        }
        count.setText("Menu items (" + n + ")");

        catChips.removeAll();
        for (String c : app.menu.getCategories()) {
            Ui.Chip chip = new Ui.Chip(c, null);
            chip.onClick(() -> categoryField.setText(c));
            catChips.add(chip);
        }
        catChips.revalidate();
        list.revalidate();
        list.repaint();
        catChips.repaint();
    }
}
